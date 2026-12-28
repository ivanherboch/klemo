package com.ivanherboch.klemo

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.home.ChildHomeViewModel
import com.ivanherboch.klemo.feature.lesson.LessonViewModel
import com.ivanherboch.klemo.feature.parent.ParentDoor
import com.ivanherboch.klemo.feature.rest.PlayPlace
import com.ivanherboch.klemo.feature.rest.PlayTimeViewModel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** La vraie activité quittée, redessinée ou retrouvée : l'enfant garde son jeu, et l'Espace parents se referme derrière l'adulte. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h760dp-mdpi")
class RetourDansKlemoTest {
    private val app = ApplicationProvider.getApplicationContext<KlemoApp>()

    init {
        Settings.Global.putFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    @get:Rule
    val rule = createAndroidComposeRule<KlemoActivity>()

    private val scenario get() = rule.activityRule.scenario

    @Before
    fun aChildInCp() = runBlocking {
        val id = app.container.profiles.create("Lina", "avatar_renard", leftHanded = false)
        app.container.settings.setSchoolLevel(id, SchoolLevel.CP)
        app.container.settings.setActiveProfileId(id)
        await(described("Jouer tout de suite"))
    }

    @After
    fun leave() = app.container.scope.cancel()

    private fun described(text: String) = hasContentDescription(text, substring = true)

    /** Le tout premier écran attend le chargement de l'application entière : sept secondes sur une machine libre, davantage quand quatre séries de tests tournent. */
    private fun await(matcher: SemanticsMatcher) =
        rule.waitUntil("à l'écran : ${matcher.description}", 60_000L) { rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    private inline fun <reified T : ViewModel> vm(): T {
        lateinit var found: T
        scenario.onActivity { found = ViewModelProvider(it, KlemoViewModels.Factory)[T::class.java] }
        return found
    }

    // ---- L'enfant ----

    /** Taille d'affichage changée, clavier branché : Android refait l'écran, l'enfant garde son exercice. */
    @Test
    fun aRedrawnScreenKeepsTheGame() {
        rule.runOnUiThread { vm<ChildHomeViewModel>().openDirectMode(SessionMode.LETTERS) }
        await(described("exercices réussis sur"))
        val session = vm<StepSessionViewModel>().state.value.session!!
        scenario.recreate()
        await(described("exercices réussis sur"))
        rule.waitForIdle()
        assertEquals(session.queue, vm<StepSessionViewModel>().state.value.session!!.queue)

        val changes = app.packageManager.getActivityInfo(ComponentName(app, KlemoActivity::class.java), 0).configChanges
        for (change in listOf(ActivityInfo.CONFIG_DENSITY, ActivityInfo.CONFIG_FONT_SCALE, ActivityInfo.CONFIG_KEYBOARD, ActivityInfo.CONFIG_NAVIGATION, ActivityInfo.CONFIG_LOCALE)) {
            assertTrue("$change ne refait même plus l'écran", changes and change != 0)
        }
    }

    @Test
    fun aRedrawnLessonKeepsItsPage() {
        rule.runOnUiThread { vm<ChildHomeViewModel>().openLessons(SessionMode.SYLLABLES) }
        await(described("Syllabe ma."))
        val other = vm<LessonViewModel>().state.value!!.lesson.let { com.ivanherboch.klemo.content.Lessons.at(it.mode, it.step, it.number + 1) }
        rule.runOnUiThread { vm<LessonViewModel>().selectLesson(other) }
        rule.waitUntil { vm<LessonViewModel>().state.value?.lesson == other }
        scenario.recreate()
        rule.waitForIdle()
        assertEquals(other, vm<LessonViewModel>().state.value!!.lesson)
    }

    /** Après la fête, « leçon suivante » : c'est de nouveau un jeu commencé, et Léo ne s'endort pas au milieu. */
    @Test
    fun theLessonAfterThePartyIsNotInterrupted() {
        val home = vm<ChildHomeViewModel>()
        val play = vm<PlayTimeViewModel>()
        rule.runOnUiThread { home.openLessons(SessionMode.SYLLABLES) }
        await(described("Syllabe ma."))
        assertEquals(PlayPlace.GAME, play.place)
        rule.runOnUiThread { home.playLesson(com.ivanherboch.klemo.content.LessonKey(1, 0)) }
        await(described("exercices réussis sur"))
        // Rien ne reste à faire : la fête commence.
        rule.runOnUiThread { vm<StepSessionViewModel>().startSessionForTest(SessionMode.SYLLABLES, emptyList()) }
        rule.waitUntil { play.place == PlayPlace.PAGE }
        rule.runOnUiThread {
            vm<StepSessionViewModel>().closeAll()
            home.nextLesson()
        }
        await(described("Syllabe "))
        rule.waitForIdle()
        assertEquals(PlayPlace.GAME, play.place)

        // Léo va dormir quand même (les parents l'ont décidé) : la leçon se range avec le reste.
        val lesson = vm<LessonViewModel>()
        rule.runOnUiThread { lesson.close() }
        rule.waitUntil { lesson.state.value == null }
        assertNull(lesson.state.value)
    }

    // ---- Les parents ----

    private fun openParents() {
        await(described("Espace parents"))
        rule.onNode(described("Espace parents")).performClick()
        await(hasText("Tapez ", substring = true))
        val code = ParentGate.codes.first { rule.onAllNodesWithText("Tapez ${it.words}").fetchSemanticsNodes().isNotEmpty() }
        for (digit in code.digits) rule.onNode(described("$digit")).performClick()
        await(hasText("Où en est Lina"))
    }

    private fun away(ms: Long) {
        scenario.moveToState(Lifecycle.State.CREATED)
        SystemClock.setCurrentTimeMillis(SystemClock.uptimeMillis() + ms)
        scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    private fun parentsAreOpen() = rule.onAllNodes(hasText("Où en est Lina")).fetchSemanticsNodes().isNotEmpty()

    /** L'adulte répond à un message et revient ; plus tard, il verrouille la tablette et la pose. */
    @Test
    fun theParentAreaClosesBehindTheAdult() {
        openParents()
        away(ParentDoor.SHORT_LEAVE_MS / 2)
        assertTrue("parti un instant", parentsAreOpen())

        val screen = shadowOf(app.getSystemService(Context.POWER_SERVICE) as PowerManager)
        screen.turnScreenOn(false)
        away(100L)
        screen.turnScreenOn(true)
        await(described("Jouer tout de suite"))
        assertFalse(parentsAreOpen())
    }

    /** Choisir un fichier prend du temps, et c'est Klémo qui l'a demandé. */
    @Test
    fun aDetourAskedByKlemoIsWaitedFor() {
        openParents()
        scenario.onActivity { com.ivanherboch.klemo.data.ApkInstaller.openUrlInBrowser(it, "https://github.com") }
        away(ParentDoor.SHORT_LEAVE_MS * 4)
        assertTrue(parentsAreOpen())
        away(ParentDoor.SHORT_LEAVE_MS * 4)
        await(described("Jouer tout de suite"))
        assertFalse("le détour ne vaut qu'une fois", parentsAreOpen())
    }

    /** L'heure, comptée à part : même le sélecteur de fichiers laissé ouvert finit par refermer l'Espace parents. */
    @Test
    fun theDoorCountsTheAbsence() {
        var now = 1_000L
        val door = ParentDoor { now }
        assertFalse(door.closedMeanwhile())
        fun closedAfter(ms: Long, screenOff: Boolean = false, detour: Boolean = false): Boolean {
            if (detour) door.onDetour()
            door.onLeft(screenOff)
            now += ms
            return door.closedMeanwhile().also { door.onBack() }
        }
        assertFalse(closedAfter(ParentDoor.SHORT_LEAVE_MS - 1))
        assertTrue(closedAfter(ParentDoor.SHORT_LEAVE_MS))
        assertTrue(closedAfter(0L, screenOff = true))
        assertFalse(closedAfter(ParentDoor.DETOUR_MS - 1, detour = true))
        assertTrue(closedAfter(ParentDoor.DETOUR_MS, detour = true))
        assertFalse(closedAfter(0L))
    }
}

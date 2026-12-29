package com.ivanherboch.klemo

import android.content.Context
import android.graphics.RenderNode
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Step1Content
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.Spoken
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.HomeActions
import com.ivanherboch.klemo.feature.rest.PlayTimeState
import com.ivanherboch.klemo.feature.rest.RestActions
import com.ivanherboch.klemo.feature.rest.RestScreen
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.sway
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowSensor
import org.robolectric.shadows.ShadowView

/** Ce qui bouge ne doit rien coûter à ce qui ne bouge pas : ni dessin refait, ni image demandée pour rien, ni doigt qu'on attend. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
class FluiditeTest {
    @get:Rule val rule = createComposeRule()

    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L, unlockedUpToStep = 3)
    private val home = ChildHomeState(loaded = true, profiles = listOf(lina), activeProfile = lina, settings = KlemoSettings(activeProfileId = 1L))
    private val slide = Exercise.SyllableSlideBlend("s", Step1Content.syllables.first())

    private var backgrounds = 0

    /** Regarde [FRAMES] images de [content], [after] millisecondes après son arrivée : combien sont redessinées. Le fond de l'écran, lui, ne doit jamais l'être. */
    private fun redrawn(after: Long = 2_000L, content: @Composable () -> Unit): Int {
        rule.mainClock.autoAdvance = false
        rule.prepare(Device.PHONE) { Box(Modifier.fillMaxSize().drawBehind { backgrounds++ }) { ChildZone(content = content) } }
        rule.mainClock.advanceTimeBy(after)
        val view = (rule.onAllNodes(isRoot()).fetchSemanticsNodes().first().root as ViewRootForTest).view
        val shadow = Shadow.extract<ShadowView>(view)
        // Les calques ne servent que sur une toile matérielle, comme sur l'appareil.
        val node = RenderNode("fluidite").apply { setPosition(0, 0, view.width, view.height) }
        fun draw() {
            view.draw(node.beginRecording(view.width, view.height))
            node.endRecording()
        }
        rule.runOnUiThread { draw() }
        assertTrue("le fond se dessine au moins une fois", backgrounds > 0)
        backgrounds = 0
        var frames = 0
        repeat(FRAMES) {
            rule.runOnUiThread { shadow.clearWasInvalidated() }
            rule.mainClock.advanceTimeByFrame()
            rule.runOnUiThread {
                if (shadow.wasInvalidated()) {
                    frames++
                    draw()
                }
            }
        }
        assertEquals("fond redessiné", 0, backgrounds)
        return frames
    }

    private fun atRest(frames: Int) = assertTrue("$frames images redessinées sur $FRAMES", frames in 1..FRAMES / 2)

    @Composable
    private fun Game(session: ExerciseSessionState) = StepExerciseScreen(StepUiState(session = session), session, ExerciseActions())

    @Test
    fun homeRestsBetweenSlowMotions() = atRest(redrawn(after = 900L) { ChildHomeScreen(home, HomeActions()) })

    /** L'enfant penche l'appareil, et l'eau de la flèche s'en va d'un côté : elle seule se redessine, le reste de l'accueil jamais. */
    @Test
    fun waterMovesWithoutRedrawingTheHome() {
        val sensors = shadowOf(ApplicationProvider.getApplicationContext<Context>().getSystemService(Context.SENSOR_SERVICE) as SensorManager)
        val gravity = ShadowSensor.newInstance(Sensor.TYPE_ACCELEROMETER)
        sensors.addSensor(gravity)
        fun tilt(right: Float, frames: Int) = repeat(frames) {
            rule.runOnUiThread { sensors.sendSensorEventToListeners(SensorEventBuilder.newBuilder().setSensor(gravity).setValues(floatArrayOf(-right, 6.436f, 7.404f)).build()) }
            rule.mainClock.advanceTimeByFrame()
        }
        rule.mainClock.autoAdvance = false
        rule.prepare(Device.PHONE) { ChildZone { ChildHomeScreen(home, HomeActions()) } }
        rule.mainClock.advanceTimeBy(1_900L)
        assertTrue("l'accueil écoute l'accéléromètre", sensors.listeners.any())
        tilt(right = 0f, frames = 5)
        assertEquals("rien n'est recomposé", emptyList<String>(), redone { tilt(right = 3f, frames = 60) })
    }

    @Test
    fun sleepingLeoLeavesHisRoomAlone() = atRest(redrawn { RestScreen(PlayTimeState(loaded = true, resting = true, nightDone = 0.4f), RestActions()) })

    @Test
    fun partyRedrawsOnlyWhatFlies() {
        assertTrue(redrawn { Game(ExerciseSessionState(SessionMode.GUIDED, listOf(slide), totalPlanned = 1, index = 1)) } > 0)
    }

    @Test
    fun letterSticksToTheFinger() {
        rule.mainClock.autoAdvance = false
        rule.prepare(Device.PHONE) { ChildZone { Game(ExerciseSessionState(SessionMode.SYLLABLES, listOf(slide), totalPlanned = 1)) } }
        rule.mainClock.advanceTimeBy(2_000L)
        fun letter() = rule.onAllNodes(hasContentDescription("Glisse", substring = true)).fetchSemanticsNodes().single().boundsInRoot
        fun move(px: Float) {
            rule.onRoot().performTouchInput { moveBy(Offset(px, 0f)) }
            rule.mainClock.advanceTimeByFrame()
        }
        val start = letter().center
        rule.onRoot().performTouchInput { down(start) }
        // Le début du geste sert à le reconnaître : la zone enfant tolère un doigt qui tremble.
        repeat(8) { move(20f) }
        val before = letter().left
        assertTrue("la lettre est partie", before > start.x - letter().width / 2f)
        repeat(5) { i ->
            move(24f)
            assertEquals("à l'image ${i + 1}", before + 24f * (i + 1), letter().left, 1f)
        }
    }

    /** Les fonctions de Klémo que Compose refait pendant [change]. */
    @OptIn(InternalComposeTracingApi::class)
    private fun redone(change: () -> Unit): List<String> {
        val seen = mutableListOf<String>()
        var looking = true
        Composer.setTracer(object : CompositionTracer {
            override fun isTraceInProgress() = looking
            override fun traceEventStart(key: Int, dirty1: Int, dirty2: Int, info: String) { seen += info }
            override fun traceEventEnd() = Unit
        })
        rule.runOnUiThread {
            change()
            // Compose le fait à l'image suivante ; ici, l'horloge arrêtée ne l'y pousse pas toujours.
            Snapshot.sendApplyNotifications()
        }
        repeat(2) { rule.mainClock.advanceTimeByFrame() }
        looking = false
        return seen.filter { "ivanherboch.klemo" in it }.map { it.substringBefore(" (").substringAfterLast("klemo.") }
    }

    private fun assertUntouched(redone: List<String>, vararg parts: String) =
        assertEquals("refait pour rien", emptyList<String>(), redone.filter { name -> parts.any { it in name } })

    /** Léo parle sans cesse : une phrase ne refait que lui, et une photo nommée, que cette photo. */
    @Test
    fun leoTalksWithoutRedoingTheGame() {
        val words = listOf("lapin", "maison", "sac")
        val session = ExerciseSessionState(SessionMode.LETTERS, listOf(Exercise.LetterPictureMatch("p", "l", true, "lapin", words)), totalPlanned = 6)
        val spoken = mutableStateOf(Spoken())
        val actions = ExerciseActions()
        rule.mainClock.autoAdvance = false
        rule.prepare(Device.PHONE) { ChildZone { StepExerciseScreen(StepUiState(session = session), session, actions, spoken) } }
        rule.mainClock.advanceTimeBy(2_000L)
        redone { }
        val talking = redone { spoken.value = Spoken(speaking = true) }
        assertTrue("Léo ouvre la bouche", talking.any { "GameLeo" in it })
        assertUntouched(talking, "ExerciseBody", "LeoStage", "PhotoChoice", "ProgressPath", "ChildScreen")
        val naming = redone { spoken.value = Spoken(speaking = true, named = "sac") }
        assertEquals("la photo nommée, et elle seule", 1, naming.count { it == "feature.exercise.PhotoChoiceCard" })
        assertUntouched(naming, "ExerciseBody", "GameLeo", "ProgressPath")
        redone { spoken.value = Spoken() }
        val pointed = redone { spoken.value = Spoken(pointed = true) }
        assertTrue("Une main montre Léo", pointed.any { "HandHint" in it })
        assertUntouched(pointed, "ExerciseBody", "LeoStage", "PhotoChoiceCard", "ProgressPath", "ChildScreen")
    }

    @Test
    fun leoTalksWithoutRedoingTheHome() {
        val speaking = mutableStateOf(false)
        val actions = HomeActions()
        rule.mainClock.autoAdvance = false
        rule.prepare(Device.PHONE) { ChildZone { ChildHomeScreen(home, actions, speaking = speaking) } }
        rule.mainClock.advanceTimeBy(2_000L)
        redone { }
        val talking = redone { speaking.value = true }
        assertTrue("Léo ouvre la bouche", talking.any { "PlayfulLeo" in it })
        assertUntouched(talking, "MenuTopBar", "HeroPlayButton", "HomeDoors", "Scenery")
    }

    @Test
    fun swayGoesAndComesBack() {
        assertEquals(listOf(0f, 1f, 0f, 1f), listOf(0L, 100L, 200L, 300L).map { it.sway(100) })
        assertEquals(50L.sway(100), 150L.sway(100), 0.001f)
        assertTrue((0L..400L).all { it.sway(100) in 0f..1f })
    }

    @Test
    fun gameLeftBeforeItIsReadyNeverOpens() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val behind = StandardTestDispatcher(testScheduler)
            val vm = StepSessionViewModel(FakeProfiles(), FakeProgress(), FakeSettings(), FakeVoice(), SLATE, work = behind)
            backgroundScope.launch { vm.state.collect {} }
            vm.startSession(SessionMode.GUIDED, step = 1)
            assertNull("la séance se compose encore", vm.state.value.session)
            vm.closeAll()
            testScheduler.runCurrent()
            assertNull("l'enfant est déjà reparti", vm.state.value.session)
            vm.startSession(SessionMode.GUIDED, step = 1)
            testScheduler.runCurrent()
            assertNotNull(vm.state.value.session)
            vm.closeAll()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private companion object {
        const val FRAMES = 60
    }
}

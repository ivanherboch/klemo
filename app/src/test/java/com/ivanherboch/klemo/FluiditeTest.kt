package com.ivanherboch.klemo

import android.graphics.RenderNode
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Step1Content
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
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
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowView

/** Ce qui bouge ne doit rien coûter à ce qui ne bouge pas : ni dessin refait, ni image demandée pour rien, ni doigt qu'on attend. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
class FluiditeTest {
    @get:Rule val rule = createComposeRule()

    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L, unlockedUpToStep = 3)
    private val home = ChildHomeState(loaded = true, profiles = listOf(lina), activeProfile = lina, settings = KlemoSettings(activeProfileId = 1L), offlineFrenchAvailable = true)
    private val slide = Exercise.SyllableSlideBlend("s", Step1Content.syllables.first())

    private var backgrounds = 0

    /** Regarde [FRAMES] images de [content] : combien sont redessinées. Le fond de l'écran, lui, ne doit jamais l'être. */
    private fun redrawn(content: @Composable () -> Unit): Int {
        rule.mainClock.autoAdvance = false
        rule.prepare(Device.PHONE) { Box(Modifier.fillMaxSize().drawBehind { backgrounds++ }) { ChildZone(content = content) } }
        rule.mainClock.advanceTimeBy(2_000L)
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
    fun homeRestsBetweenSlowMotions() = atRest(redrawn { ChildHomeScreen(home, HomeActions()) })

    @Test
    fun sleepingLeoLeavesHisRoomAlone() = atRest(redrawn { RestScreen(PlayTimeState(loaded = true, resting = true, nightDone = 0.4f), RestActions({}, {}, {}, {})) })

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
            val vm = StepSessionViewModel(S1FakeProfiles(), S1FakeProgress(), S1FakeSettings(), S1RecordingVoice(), SLATE, work = behind)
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

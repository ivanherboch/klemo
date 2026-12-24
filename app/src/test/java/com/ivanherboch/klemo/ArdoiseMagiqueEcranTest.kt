package com.ivanherboch.klemo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.SlateReading
import com.ivanherboch.klemo.content.guess
import com.ivanherboch.klemo.content.nameToWrite
import com.ivanherboch.klemo.feature.home.AlphabetActions
import com.ivanherboch.klemo.feature.home.AlphabetPage
import com.ivanherboch.klemo.feature.home.AlphabetScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.slate.SlateActions
import com.ivanherboch.klemo.feature.slate.SlateScreen
import com.ivanherboch.klemo.feature.slate.SlateUiState
import com.ivanherboch.klemo.ui.SlateInk
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

private const val PAD = "Ardoise magique : écris une lettre avec ton doigt"
private const val ERASER = "Effacer l'ardoise"

/** L'ardoise magique sous un vrai doigt, puis ses captures. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
class ArdoiseMagiqueEcranTest {
    @get:Rule val rule = createComposeRule()

    private val pauses = mutableListOf<Ink>()
    private val log = mutableListOf<String>()
    private var state by mutableStateOf(SlateUiState(name = nameToWrite("Lina")))
    private val ink = SlateInk()
    private val actions = SlateActions(
        onBack = { log += "retour" },
        onAsk = { log += "Léo ${it.size}" },
        onWriting = { log += "doigt" },
        onPause = { pauses += it },
        onErase = { log += "gomme" },
        onRestartName = { log += "encore" },
    )

    private fun open(device: Device = Device.PHONE, start: SlateUiState = state) {
        state = start
        rule.prepare(device) { SlateScreen(state, actions, ink) }
        rule.waitForIdle()
    }

    /** Écrit [strokes], qui vont de 0 à 1, au milieu de l'ardoise. */
    private fun write(strokes: Ink, share: Float = 0.8f) = rule.onNodeWithContentDescription(PAD).performTouchInput {
        val side = minOf(width, height) * share
        fun place(x: Float, y: Float) = Offset((width - side) / 2 + x * side, (height - side) / 2 + y * side)
        for (stroke in strokes) {
            down(place(stroke.first().x, stroke.first().y))
            stroke.drop(1).forEach { moveTo(place(it.x, it.y)) }
            up()
        }
    }

    // ---- Les gestes ----

    @Test
    fun theSlateOpensFromTheTracingPage() {
        val home = ChildHomeState(loaded = true, openAlphabet = true, alphabetPage = AlphabetPage.TRACING, alphabetLetter = AlphabetContent.byLetter.getValue("b"))
        rule.prepare(Device.PHONE) { AlphabetScreen(home, AlphabetActions(onOpenSlate = { log += "ardoise" })) }
        rule.onNodeWithContentDescription("L'ardoise magique : écrire sans modèle, et Léo lit").performClick()
        rule.runOnIdle { assertEquals(listOf("ardoise"), log) }
    }

    @Test
    fun whatTheFingerWritesIsWhatLeoReads() {
        open()
        val letter = handwritten("a")
        write(letter)
        rule.runOnIdle {
            assertEquals("Un doigt levé après chaque trait", letter.size, pauses.size)
            assertEquals(letter.size, pauses.last().size)
            assertEquals(seen("a"), SLATE_READER.guess(pauses.last()).reading)
        }
    }

    @Test
    fun theInkStaysUnderTheFinger() {
        open()
        rule.onNodeWithContentDescription(PAD).performTouchInput {
            down(Offset(width * 0.3f, height * 0.3f))
            moveTo(Offset(width * 0.7f, height * 0.6f))
            up()
        }
        rule.runOnIdle {
            val (start, end) = pauses.single().single().let { it.first() to it.last() }
            assertEquals(0.3f, start.x, 0.01f)
            assertEquals(0.7f, end.x, 0.01f)
            assertTrue("La même unité dans les deux sens", abs(end.y - start.y) > 0.3f)
        }
    }

    @Test
    fun aRestingHandLeavesNoMark() {
        open()
        rule.onNodeWithContentDescription(PAD).performTouchInput {
            down(0, Offset(width * 0.9f, height * 0.9f))
            down(1, Offset(width * 0.3f, height * 0.2f))
            repeat(10) { moveBy(1, Offset(0f, 12.dp.toPx())) }
            up(1)
            advanceEventTime(600)
            up(0)
        }
        rule.runOnIdle { assertEquals(1, pauses.last().size) }
    }

    @Test
    fun theEraserComesWithTheInkAndCleansEverything() {
        open()
        rule.onAllNodes(hasClickAction()).assertCountEquals(3)
        write(handwritten("t"))
        rule.waitForIdle()
        rule.onNodeWithContentDescription(ERASER).performClick()
        rule.runOnIdle {
            assertTrue(ink.isEmpty)
            assertEquals("gomme", log.last())
        }
        rule.onAllNodes(hasClickAction()).assertCountEquals(3)
    }

    @Test
    fun leoIsGivenWhatIsWritten() {
        open()
        write(handwritten("t"))
        rule.onNodeWithContentDescription("Léo le renardeau, touche pour réécouter").performClick()
        rule.onNodeWithContentDescription("Réécouter").performClick()
        rule.runOnIdle { assertEquals(listOf("Léo 2", "Léo 2"), log.filter { it.startsWith("Léo") }) }
    }

    @Test
    fun aLetterThatIsReadLeavesTheSlate() {
        open()
        write(handwritten("l"))
        rule.runOnIdle { state = state.copy(written = listOf(pauses.last()), page = state.page + 1) }
        rule.waitForIdle()
        rule.runOnIdle { assertTrue(ink.isEmpty) }
    }

    @Test
    fun theFinishedNameCanBeWrittenAgain() {
        open(start = SlateUiState(name = nameToWrite("Lina"), written = "lina".map { handwritten("$it") }))
        rule.onNodeWithContentDescription("Écrire encore ton prénom").performClick()
        rule.runOnIdle { assertEquals(listOf("encore"), log) }
    }

    // ---- Les captures ----

    private fun named(name: String, written: String = "") = SlateUiState(name = nameToWrite(name), written = written.map { handwritten("$it") })

    @Test fun shotStart() = open().also { rule.capture("slate_start_phone") }

    @Test
    fun shotWriting() {
        open(start = named("Lina", "l"))
        write(handwritten("i"))
        rule.capture("slate_writing_phone")
    }

    @Test
    fun shotRead() {
        open(start = named("Lina", "li"))
        write(handwritten("r"))
        rule.runOnIdle { state = state.copy(read = seen("r"), speaking = true) }
        rule.capture("slate_read_phone")
    }

    @Test
    fun shotDigitShapeAndTwins() {
        open(start = named("Lina", "li"))
        write(handwritten("4"))
        rule.runOnIdle { state = state.copy(read = seen("4"), speaking = true) }
        rule.capture("slate_digit_phone")
        rule.runOnIdle { state = state.copy(read = null, speaking = false, page = 1) }
        write(handwritten("△"))
        rule.runOnIdle { state = state.copy(read = seen("△")) }
        rule.capture("slate_shape_phone")
        rule.runOnIdle { state = state.copy(read = null, page = 2) }
        write(handwritten("○"))
        rule.runOnIdle { state = state.copy(read = seen("o", twin = "○")) }
        rule.capture("slate_twins_phone")
    }

    @Test
    fun shotDrawing() {
        open(start = named("Lina", "li"))
        write(INK_SAMPLES.last { it.sign == "-" }.ink)
        rule.runOnIdle { state = state.copy(read = SlateReading.Drawing) }
        rule.capture("slate_drawing_phone")
    }

    @Test fun shotDone() = open(start = named("Lina", "lina")).also { rule.capture("slate_done_phone") }

    @Test
    fun shotModel() {
        rule.mainClock.autoAdvance = false
        open(start = named("Lina", "li").copy(shows = 1))
        rule.mainClock.advanceTimeBy(1_400)
        rule.capture("slate_model_phone")
    }

    @Test
    fun shotFlight() {
        rule.mainClock.autoAdvance = false
        open(start = named("Lina", "li"))
        write(handwritten("n"))
        rule.mainClock.advanceTimeByFrame()
        state = state.copy(written = state.written + listOf(pauses.last()), page = 1)
        rule.mainClock.advanceTimeBy(380)
        rule.capture("slate_flight_phone")
    }

    @Test
    @Config(qualifiers = SMALL)
    fun shotLongNameSmall() {
        open(start = named("Maximilienne", "max"))
        write(handwritten("i"))
        rule.capture("slate_long_name_small")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun shotLandscape() {
        open(Device.LANDSCAPE, named("Zoé", "zo"))
        write(handwritten("é"))
        rule.capture("slate_writing_landscape")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun shotTablet() {
        open(Device.TABLET, named("Lina", "li"))
        write(handwritten("r"))
        rule.runOnIdle { state = state.copy(read = seen("r"), speaking = true) }
        rule.capture("slate_read_tab_s11_land")
    }

    @Test
    @Config(qualifiers = TABLET_PORT)
    fun shotTabletPort() {
        open(Device.TABLET_PORT, named("Lina", "li"))
        write(handwritten("n"))
        rule.capture("slate_writing_tab_s11_port")
    }
}

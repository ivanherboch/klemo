package com.ivanherboch.klemo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.guess
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.SlateState
import com.ivanherboch.klemo.feature.exercise.Spoken
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** L'ardoise des exercices sous un vrai doigt, puis ses captures. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
class EcritureEcranTest {
    @get:Rule val rule = createComposeRule()

    private val written = mutableListOf<Ink>()
    private val asked = mutableListOf<Ink>()
    private var repeats = 0
    private var fingers = 0
    private var active = 0
    private var state by mutableStateOf(StepUiState())
    private val spoken = mutableStateOf(Spoken())
    private val actions = ExerciseActions(onWriting = { fingers++ }, onWritten = { written += it }, onAskToRead = { asked += it }, onRepeat = { repeats++ }, onChildActivity = { active++ })

    private val letter = Exercise.WriteSign("w", inkSign("b"), Skill.WRITE_LETTER, "Écris la lettre bé !", "Regarde, j'écris la lettre bé.", "C'est la lettre bé.", shown = true)
    private val shape = letter.copy(sign = inkSign("△"), written = Skill.DRAW_SHAPE)
    private val number = letter.copy(sign = inkSign("4"), written = Skill.WRITE_NUMBER, stage = Face.Group(4, Countable.APPLE))

    private fun ui(ex: Exercise.WriteSign, slate: SlateState = SlateState(), solved: Boolean = false) = StepUiState(
        session = ExerciseSessionState(
            SessionMode.GUIDED, listOf(ex), totalPlanned = 6,
            feedback = if (solved) FeedbackKind.CORRECT else FeedbackKind.NONE,
        ),
        slate = slate,
    )

    private fun open(start: StepUiState, device: Device = Device.PHONE) {
        state = start
        rule.prepare(device) { StepExerciseScreen(state, state.session!!, actions, spoken) }
        rule.waitForIdle()
    }

    private fun write(strokes: Ink) = rule.onNodeWithContentDescription("Ardoise : écris avec ton doigt").performTouchInput {
        val side = minOf(width, height) * 0.7f
        fun place(x: Float, y: Float) = Offset((width - side) / 2 + x * side, (height - side) / 2 + y * side)
        for (stroke in strokes) {
            down(place(stroke.first().x, stroke.first().y))
            stroke.drop(1).forEach { moveTo(place(it.x, it.y)) }
            up()
        }
    }

    // ---- Les gestes ----

    @Test
    fun whatIsWrittenReachesLeo() {
        open(ui(letter))
        write(LetterStrokes.strokesFor("b"))
        rule.runOnIdle {
            val strokes = LetterStrokes.strokesFor("b").size
            assertEquals("Un doigt posé par trait", strokes, fingers)
            assertEquals("Tout ce qui est écrit, à chaque pause", (1..strokes).toList(), written.map { it.size })
            assertEquals(seen("b"), SLATE_READER.guess(written.last(), inkSign("b")).reading)
        }
    }

    /** Ardoise vide, Léo répète ; dès qu'il y a de l'encre, le toucher le fait lire. */
    @Test
    fun touchingLeoMakesHimReadWhatIsWritten() {
        open(ui(letter))
        fun touchLeo() = rule.onNodeWithContentDescription("Léo le renardeau, touche pour réécouter").performClick()
        touchLeo()
        rule.runOnIdle { assertEquals(1 to 0, repeats to asked.size) }
        write(LetterStrokes.strokesFor("b"))
        touchLeo()
        rule.runOnIdle {
            assertEquals(1 to 1, repeats to asked.size)
            assertEquals(LetterStrokes.strokesFor("b").size, asked.single().size)
        }
    }

    @Test
    fun theSlateWaitsForLeo() {
        spoken.value = Spoken(listening = true)
        open(ui(letter))
        write(LetterStrokes.strokesFor("b"))
        rule.runOnIdle { assertTrue("Léo parle encore", written.isEmpty() && fingers == 0) }
        rule.runOnIdle { spoken.value = Spoken() }
        write(LetterStrokes.strokesFor("l"))
        rule.runOnIdle { assertEquals("Rien de ce qui précède n'est resté", 1, written.last().size) }
    }

    /** Un long trait n'est pas coupé quand Léo reprend la parole, et le doigt qui glisse dit que l'enfant est là. */
    @Test
    fun aLongStrokeIsNeverCut() {
        open(ui(shape))
        val pad = rule.onNodeWithContentDescription("Ardoise : écris avec ton doigt")
        pad.performTouchInput { down(Offset(width * 0.2f, height * 0.2f)); moveTo(Offset(width * 0.8f, height * 0.2f)) }
        val before = rule.runOnIdle { active }
        pad.performTouchInput { repeat(20) { moveTo(Offset(width * 0.8f, height * (0.2f + it * 0.02f)), delayMillis = 100L) } }
        rule.runOnIdle {
            assertTrue("deux secondes de trait", active - before in 4..12)
            spoken.value = Spoken(listening = true)
        }
        pad.performTouchInput { moveTo(Offset(width * 0.2f, height * 0.8f)) }
        rule.runOnIdle { spoken.value = Spoken() }
        pad.performTouchInput { moveTo(Offset(width * 0.2f, height * 0.3f)); up() }
        rule.runOnIdle {
            assertEquals("Un seul doigt posé, un seul trait", 1 to 1, fingers to written.single().size)
            assertTrue("jusqu'au bout", written.single().single().last().y < written.single().single().maxOf { it.y })
        }
    }

    /** Léo remontre : la page est neuve, l'enfant recommence. */
    @Test
    fun aNewPageErasesTheInk() {
        open(ui(letter))
        write(LetterStrokes.strokesFor("l"))
        rule.runOnIdle { state = ui(letter, SlateState(page = 1, shows = 1, misses = 1)) }
        write(LetterStrokes.strokesFor("l"))
        rule.runOnIdle { assertEquals(1, written.last().size) }
    }

    // ---- Les captures ----

    private fun then(next: StepUiState) = rule.runOnIdle { state = next }

    /** Léo a fini d'écrire ; son tracé ne s'est pas encore effacé. */
    private fun captureModel(name: String, next: StepUiState) {
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread {
            state = next
            spoken.value = Spoken(listening = true)
            Snapshot.sendApplyNotifications()
        }
        rule.mainClock.advanceTimeBy(MODEL_DRAWN_MS)
        rule.capture(name)
        spoken.value = Spoken()
        rule.mainClock.autoAdvance = true
    }

    /** Un même écran, à travers toute une séance d'écriture. */
    @Test
    fun shotPhone() {
        open(ui(letter))
        write(handwritten("b"))
        rule.capture("write_letter_ink_phone")
        then(ui(letter, SlateState(read = true), solved = true))
        rule.capture("write_letter_read_phone")
        captureModel("write_letter_model_phone", ui(letter, SlateState(page = 1, shows = 1)))
        then(ui(letter, SlateState(page = 2, shows = 2, misses = 2)))
        write(handwritten("l"))
        rule.capture("write_letter_follow_phone")
        captureModel("write_shape_model_phone", ui(shape.copy(id = "s"), SlateState(page = 3, shows = 3)))
        then(ui(number.copy(id = "n"), SlateState(page = 4)))
        write(handwritten("4"))
        rule.capture("write_number_phone")
    }

    @Test @Config(qualifiers = SMALL)
    fun shotSmall() {
        open(ui(number))
        write(handwritten("4"))
        rule.capture("write_number_small")
    }

    @Test @Config(qualifiers = LANDSCAPE)
    fun shotLandscape() {
        open(ui(number), Device.LANDSCAPE)
        write(handwritten("4"))
        rule.capture("write_number_landscape")
        captureModel("write_shape_model_landscape", ui(shape.copy(id = "s"), SlateState(page = 1, shows = 1)))
    }

    @Test @Config(qualifiers = TABLET)
    fun shotTablet() {
        open(ui(number), Device.TABLET)
        write(handwritten("4"))
        rule.capture("write_number_tab_s11_land")
        captureModel("write_letter_model_tab_s11_land", ui(letter, SlateState(page = 1, shows = 1)))
    }

    @Test @Config(qualifiers = TABLET_PORT)
    fun shotTabletPort() {
        open(ui(number), Device.TABLET_PORT)
        write(handwritten("4"))
        rule.capture("write_number_tab_s11_port")
    }

    private companion object {
        const val MODEL_DRAWN_MS = 2_600L
    }
}

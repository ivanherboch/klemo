package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.Spread
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.Spoken
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.ui.ChildZone
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Captures des réponses qui attendent que Léo ait fini de parler. */
@RunWith(AndroidJUnit4::class)
class AdaptationScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun listening(
        name: String,
        exercise: Exercise,
        device: Device,
        mode: SessionMode,
        named: String? = null,
        change: ExerciseSessionState.() -> ExerciseSessionState = { this },
    ) = rule.shoot(name, device) {
        val session = ExerciseSessionState(mode, listOf(exercise), totalPlanned = 6).change()
        val state = StepUiState(session = session, level = SchoolLevel.MOYENNE)
        ChildZone { Box(Modifier.fillMaxSize()) { StepExerciseScreen(state, session, ExerciseActions(), rememberUpdatedState(Spoken(speaking = true, listening = true, named = named))) } }
    }

    private val letters = Exercise.LetterListenChoose("l", "m", listOf("m", "a", "s"))
    private val howMany = Exercise.PickCard(
        "p", Skill.QUANTITY, "Combien ?", "Quatre.", listOf(Face.Group(4), Face.Group(2)), right = 0, stage = Face.Group(4, Countable.PEAR, Spread.LOOSE, seed = 3),
    )

    @Test @Config(qualifiers = PHONE)
    fun lettersPhone() = listening("listen_letters_phone", letters, Device.PHONE, SessionMode.LETTERS)

    @Test @Config(qualifiers = PHONE)
    fun namedPicturePhone() = listening(
        "listen_named_phone", Exercise.LetterPictureMatch("i", "a", true, "avion", listOf("avion", "lapin", "olive")), Device.PHONE, SessionMode.LETTERS, named = "lapin",
    )

    @Test @Config(qualifiers = LANDSCAPE)
    fun drumLandscape() = listening("listen_drum_landscape", Exercise.SyllableDrum("d", "pantalon"), Device.LANDSCAPE, SessionMode.EARS)

    @Test @Config(qualifiers = TABLET)
    fun cardsTablet() = listening("listen_cards_tab_s11_land", howMany, Device.TABLET, SessionMode.NUMBERS)

    @Test @Config(qualifiers = PHONE)
    fun tracePhone() = listening("listen_trace_phone", Exercise.LetterTrace("t", "a"), Device.PHONE, SessionMode.LETTERS)

    @Test @Config(qualifiers = PHONE)
    fun tilesPhone() = listening("listen_tiles_phone", Exercise.WordBuildSyllables("w", "lama", listOf("ma", "la", "si")), Device.PHONE, SessionMode.WORDS)

    /** La réponse montrée reste bien visible pendant que Léo l'explique. */
    @Test @Config(qualifiers = PHONE)
    fun shownAnswerPhone() = listening("listen_answer_phone", letters, Device.PHONE, SessionMode.LETTERS) {
        copy(attemptsOnCurrent = 3, revealCorrect = true, feedback = FeedbackKind.SHOW_ANSWER, triedWrongIds = setOf("a", "s"), eliminatedIds = setOf("a"))
    }
}

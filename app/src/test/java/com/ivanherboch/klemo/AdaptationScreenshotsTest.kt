package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.Spread
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ProgressCard
import com.ivanherboch.klemo.ui.ChildZone
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Captures des réponses qui attendent que Léo ait fini de parler, et de ce que les parents voient des savoir-faire. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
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
        val state = StepUiState(session = session, level = SchoolLevel.MOYENNE, speaking = true, listening = true, highlightedWordId = named)
        ChildZone { Box(Modifier.fillMaxSize()) { StepExerciseScreen(state, session, ExerciseActions()) } }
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

    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L)

    private fun parents(name: String, device: Device, skills: List<SkillState>, fontScale: Float = 1f) = rule.shoot(name, device) {
        val settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to SchoolLevel.MOYENNE))
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            Box(Modifier.padding(16.dp)) {
                ProgressCard(ParentAreaState(listOf(lina), lina, settings, masteredSoundsCount = 3, wordsReadCount = 4, skills = skills), {}, {})
            }
        }
    }

    private fun state(skill: Skill, difficulty: Difficulty, streak: Int = 0) = SkillState(skill, difficulty, streak)

    private val some = listOf(
        state(Skill.LETTER, Difficulty.HARD, streak = 3),
        state(Skill.FIRST_SOUND, Difficulty.EASY),
        state(Skill.COUNT_SYLLABLES, Difficulty.NORMAL, streak = 1),
        state(Skill.QUANTITY, Difficulty.HARD, streak = 3),
        state(Skill.COMPARE, Difficulty.NORMAL),
        state(Skill.PLACE, Difficulty.EASY),
        state(Skill.THINGS, Difficulty.HARD),
    )

    @Test @Config(qualifiers = PHONE)
    fun skillsPhone() = parents("parents_skills_phone", Device.PHONE, some)

    @Test @Config(qualifiers = PHONE)
    fun skillsLargeFontPhone() = parents("parents_skills_large_phone", Device.PHONE, some, fontScale = 1.5f)

    @Test @Config(qualifiers = PHONE)
    fun noSkillYetPhone() = parents("parents_skills_none_phone", Device.PHONE, emptyList())

    @Test @Config(qualifiers = TABLET)
    fun skillsTablet() = parents("parents_skills_tab_s11_land", Device.TABLET, some)
}

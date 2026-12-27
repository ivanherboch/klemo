package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.ChildSettings
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.SlateState
import com.ivanherboch.klemo.feature.exercise.Spoken
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.parent.PaceCard
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.LocalLeftHanded
import com.ivanherboch.klemo.ui.LocalReadingComfort
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Les repères et le confort : la main gauche, le modèle qui reste en petit, l'écoute qui se voit, les lettres espacées. */
@RunWith(AndroidJUnit4::class)
class ConfortEcranTest {
    @get:Rule val rule = createComposeRule()

    private var spoken by mutableStateOf(Spoken())
    private val chosen = mutableListOf<String>()

    private fun show(
        device: Device, ex: Exercise, level: SchoolLevel = SchoolLevel.MOYENNE, style: LetterStyle = LetterStyle.SCRIPT, slate: SlateState = SlateState(), leftHanded: Boolean = false, comfort: Boolean = false,
    ) = rule.prepare(device) {
        CompositionLocalProvider(LocalLeftHanded provides leftHanded, LocalReadingComfort provides comfort) {
            ChildZone {
                Box(Modifier.fillMaxSize()) {
                    val session = ExerciseSessionState(SessionMode.GUIDED, listOf(ex), totalPlanned = 6)
                    val now = rememberSpoken()
                    StepExerciseScreen(StepUiState(letterStyle = style, session = session, level = level, slate = slate), session, ExerciseActions(onChoiceSelected = { chosen += it }), now)
                }
            }
        }
    }

    @Composable
    private fun rememberSpoken() = rememberUpdatedState(spoken)

    private fun game(skill: Skill, level: SchoolLevel, difficulty: Difficulty = Difficulty.NORMAL): Exercise = StepGenerator.buildSession(
        1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(5), Lessons.at(SessionMode.SYLLABLES, 1, 3), Lessons.at(SessionMode.WORDS, 1, 2),
        level = level, firstName = "Lina", skills = allSkillsAt(difficulty), programme = setOf(skill),
    ).last { it.practises == skill }

    // ---- « Ma main gauche est ici » ----

    private val side = game(Skill.LEFT_RIGHT, SchoolLevel.GRANDE)

    private fun shootSide(name: String, device: Device, leftHanded: Boolean = false) {
        show(device, side, SchoolLevel.GRANDE, leftHanded = leftHanded)
        rule.onNodeWithContentDescription("Ta main gauche", substring = true).fetchSemanticsNode()
        rule.capture(name)
    }

    @Test @Config(qualifiers = PHONE) fun leftHandPhone() = shootSide("left_hand_phone", Device.PHONE)
    @Test @Config(qualifiers = LANDSCAPE) fun leftHandLandscape() = shootSide("left_hand_landscape", Device.LANDSCAPE)
    @Test @Config(qualifiers = TABLET) fun leftHandTablet() = shootSide("left_hand_tab_s11_land", Device.TABLET)

    /** Le plus difficile se fait sans repère. */
    @Test @Config(qualifiers = PHONE)
    fun atTheHardestTheHandIsGone() {
        show(Device.PHONE, game(Skill.LEFT_RIGHT, SchoolLevel.GRANDE, Difficulty.HARD), SchoolLevel.GRANDE)
        assertEquals(0, rule.onAllNodesWithContentDescription("Ta main gauche", substring = true).fetchSemanticsNodes().size)
    }

    // ---- Le modèle reste en petit ----

    private val letter = Exercise.WriteSign("w", inkSign("b"), Skill.WRITE_LETTER, "Écris la lettre bé !", "Regarde, j'écris la lettre bé.", "C'est la lettre bé.", shown = true)

    private fun shootModel(name: String, device: Device, leftHanded: Boolean = false, style: LetterStyle = LetterStyle.SCRIPT) {
        rule.mainClock.autoAdvance = false
        show(device, letter, slate = SlateState(page = 1, shows = 1), leftHanded = leftHanded, style = style)
        rule.mainClock.advanceTimeBy(9_000L)
        rule.capture(name)
    }

    @Test @Config(qualifiers = PHONE) fun smallModelPhone() = shootModel("write_letter_small_model_phone", Device.PHONE)
    @Test @Config(qualifiers = LANDSCAPE) fun smallModelLeftHanded() = shootModel("write_letter_small_model_left_landscape", Device.LANDSCAPE, leftHanded = true, style = LetterStyle.CURSIVE)
    @Test @Config(qualifiers = TABLET) fun smallModelTablet() = shootModel("write_letter_small_model_tab_s11_land", Device.TABLET)

    // ---- L'écoute se voit ----

    private val letters = Exercise.LetterListenChoose("e", "m", listOf("m", "a", "s"))

    /** Touchée pendant que Léo parle, une carte bouge à peine : aucune réponse ne part. Dès qu'il a fini, la même touche répond. */
    @Test @Config(qualifiers = PHONE)
    fun aCardTouchedTooEarlyOnlyWiggles() {
        spoken = Spoken(speaking = true, listening = true)
        show(Device.PHONE, letters)
        fun card() = rule.onAllNodesWithContentDescription("Son m").onFirst()
        rule.mainClock.autoAdvance = false
        card().performTouchInput { click() }
        rule.mainClock.advanceTimeBy(150L)
        rule.capture("listening_early_touch_phone")
        assertEquals(emptyList<String>(), chosen)
        rule.mainClock.autoAdvance = true
        rule.runOnIdle { spoken = Spoken() }
        card().performTouchInput { click() }
        rule.runOnIdle { assertEquals(1, chosen.size) }
    }

    /** L'enfant réfléchit depuis un moment : une main montre Léo, jamais une réponse. */
    @Test @Config(qualifiers = PHONE)
    fun theHandPointsAtLeo() {
        rule.mainClock.autoAdvance = false
        show(Device.PHONE, letters)
        rule.mainClock.advanceTimeBy(1_500L)
        rule.runOnUiThread { spoken = Spoken(pointed = true) }
        rule.mainClock.advanceTimeBy(900L)
        rule.capture("hand_points_at_leo_phone")
    }

    // ---- Confort de lecture ----

    private fun shootComfort(name: String, device: Device, ex: Exercise, style: LetterStyle = LetterStyle.SCRIPT) {
        show(device, ex, SchoolLevel.CP, style, comfort = true)
        rule.capture(name)
    }

    private val word = Exercise.WordMatchPicture("m", "pantalon", listOf("pantalon", "maison", "lapin"))

    @Test @Config(qualifiers = PHONE) fun comfortWordPhone() = shootComfort("comfort_word_phone", Device.PHONE, word)
    @Test @Config(qualifiers = LANDSCAPE) fun comfortWordLandscape() = shootComfort("comfort_word_landscape", Device.LANDSCAPE, word)
    @Test @Config(qualifiers = PHONE) fun comfortBuildPhone() = shootComfort("comfort_build_phone", Device.PHONE, Exercise.WordBuildSyllables("b", "pantalon", listOf("pan", "ta", "lon", "ma")))
    @Test @Config(qualifiers = PHONE) fun comfortSentencePhone() = shootComfort("comfort_sentence_phone", Device.PHONE, game(Skill.READ_SENTENCE, SchoolLevel.CP))

    // ---- « À son rythme », pour les parents ----

    @Test @Config(qualifiers = PHONE)
    fun paceCardPhone() {
        val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L)
        var his by mutableStateOf(ChildSettings())
        rule.prepare(Device.PHONE) {
            val family = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to SchoolLevel.CP), children = mapOf(1L to his))
            PaceCard(ParentAreaState(profiles = listOf(lina), activeProfile = lina, settings = family.forChild(1L)), ParentAreaActions(onSetReadingComfort = { his = his.copy(readingComfort = it) }))
        }
        rule.capture("pace_card_phone")
        rule.onAllNodes(hasClickAction()).onFirst().performTouchInput { click() }
        rule.waitForIdle()
        assertEquals(true, his.readingComfort)
        assertEquals("On prend son temps : l'autre réglage se retire", 1, rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
    }
}

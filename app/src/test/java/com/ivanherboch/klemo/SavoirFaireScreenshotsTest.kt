package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.ClassSounds
import com.ivanherboch.klemo.data.CustomProgramme
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.parent.ClassCard
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ProgrammeCard
import com.ivanherboch.klemo.feature.parent.UndoCard
import com.ivanherboch.klemo.ui.ChildZone
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Captures de la leçon et d'un jeu de chaque savoir-faire, et du programme que les parents composent. */
@RunWith(AndroidJUnit4::class)
class SavoirFaireScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    /** Chaque leçon et son jeu, l'un après l'autre sur le même écran. Les cartes sont les plus nombreuses de la classe : celles qui débordent, s'il y en a. */
    private fun everySkill(level: SchoolLevel, device: Device, suffix: String) {
        val games = level.skills.flatMap { skill ->
            val session = StepGenerator.buildSession(
                1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(3), level = level, firstName = "Alexandre", skills = allSkillsAt(Difficulty.HARD), programme = setOf(skill),
            )
            listOf("skill_${skill.id}_$suffix" to session.last { it.practises == skill }) + (session.first() as? Exercise.Look)?.let { "skill_${skill.id}_look_$suffix" to it }.let(::listOfNotNull)
        }
        var shown by mutableStateOf(games.first().second)
        rule.prepare(device) {
            ChildZone {
                Box(Modifier.fillMaxSize()) {
                    key(shown) {
                        // Les gestes sont montrés en cours de route.
                        val session = ExerciseSessionState(SessionMode.GUIDED, listOf(shown), totalPlanned = 6, assembledTiles = if (shown.skill == null) shown.expectedTiles?.take(3).orEmpty() else emptyList())
                        StepExerciseScreen(StepUiState(session = session, level = level), session, ExerciseActions())
                    }
                }
            }
        }
        for ((name, exercise) in games) {
            shown = exercise
            rule.capture(name)
        }
    }

    @Test @Config(qualifiers = PHONE)
    fun everySkillOfPetiteSection() = everySkill(SchoolLevel.PETITE, Device.PHONE, "ps_phone")

    @Test @Config(qualifiers = SMALL)
    fun everySkillSmall() = everySkill(SchoolLevel.CP, Device.PHONE, "small")

    @Test @Config(qualifiers = LANDSCAPE)
    fun everySkillLandscape() = everySkill(SchoolLevel.GRANDE, Device.LANDSCAPE, "landscape")

    @Test @Config(qualifiers = TABLET)
    fun everySkillTablet() = everySkill(SchoolLevel.MOYENNE, Device.TABLET, "tab_s11_land")

    /** Les questions du CP que l'on dessine à part : barres, objets revenus après une erreur, mois entier, frise, thermomètre, piste et carton une fois la réponse trouvée. */
    private fun schoolQuestions(device: Device, suffix: String) {
        fun ask(skill: Skill, level: Difficulty, which: (Exercise.PickCard) -> Boolean) = (0L..200L).asSequence().flatMap { seed ->
            StepGenerator.buildSession(1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(seed), level = SchoolLevel.CP, skills = allSkillsAt(level), programme = setOf(skill)).asSequence()
        }.filterIsInstance<Exercise.PickCard>().first { it.practises == skill && which(it) }
        fun ExerciseSessionState.solved() = copy(feedback = FeedbackKind.CORRECT)
        val bars = ask(Skill.PROBLEM, Difficulty.NORMAL) { (it.stage as? Face.Bars)?.rows?.size == 2 }
        val screens = listOf<Triple<String, Exercise.PickCard, ExerciseSessionState.() -> ExerciseSessionState>>(
            Triple("bars", bars) { this },
            Triple("bars_helped", bars) { copy(attemptsOnCurrent = 1) },
            Triple("fruits", ask(Skill.PROBLEM, Difficulty.EASY) { it.stage is Face.Mix }) { this },
            Triple("plates", ask(Skill.PROBLEM, Difficulty.NORMAL) { "assiettes est-ce" in it.question }) { this },
            Triple("month", ask(Skill.CALENDAR, Difficulty.HARD) { it.stage is Face.MonthGrid }) { this },
            Triple("timeline", ask(Skill.PAST, Difficulty.HARD) { (it.stage as? Face.Timeline)?.times?.size == 3 }) { this },
            Triple("thermometer", ask(Skill.WATER, Difficulty.HARD) { it.cards[0] is Face.Thermometer }) { this },
            Triple("tens", ask(Skill.COMPARE_NUMBERS, Difficulty.HARD) { "dizaines" in it.question }) { this },
            Triple("track_solved", ask(Skill.MOVE, Difficulty.HARD) { "Où arrive" in it.question }) { solved() },
            Triple("box_solved", ask(Skill.DECOMPOSE, Difficulty.NORMAL) { it.stage is Face.HiddenBox }) { solved() },
        )
        var shown by mutableStateOf(screens.first())
        rule.prepare(device) {
            ChildZone {
                Box(Modifier.fillMaxSize()) {
                    key(shown) {
                        val session = shown.third(ExerciseSessionState(SessionMode.GUIDED, listOf(shown.second), totalPlanned = 6))
                        StepExerciseScreen(StepUiState(session = session, level = SchoolLevel.CP), session, ExerciseActions())
                    }
                }
            }
        }
        for (screen in screens) {
            shown = screen
            rule.capture("school_${screen.first}_$suffix")
        }
    }

    @Test @Config(qualifiers = SMALL)
    fun schoolQuestionsSmall() = schoolQuestions(Device.PHONE, "small")

    @Test @Config(qualifiers = LANDSCAPE)
    fun schoolQuestionsLandscape() = schoolQuestions(Device.LANDSCAPE, "landscape")

    @Test @Config(qualifiers = TABLET)
    fun schoolQuestionsTablet() = schoolQuestions(Device.TABLET, "tab_s11_land")

    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L)

    private fun programme(name: String, device: Device, programme: CustomProgramme, open: String? = null) {
        val settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to SchoolLevel.MOYENNE), programmes = mapOf(1L to programme))
        rule.prepare(device) { Box(Modifier.padding(16.dp)) { ProgrammeCard(ParentAreaState(listOf(lina), lina, settings), null, {}, { _, _ -> }) } }
        open?.let { rule.onNode(hasText(it) and hasClickAction()).performClick() }
        rule.capture(name)
    }

    private val some = CustomProgramme(setOf(Skill.SHAPE, Skill.PATTERN, Skill.LETTER), active = true)

    @Test @Config(qualifiers = PHONE)
    fun classProgrammePhone() = programme("programme_class_phone", Device.PHONE, CustomProgramme())

    @Test @Config(qualifiers = PHONE)
    fun nothingChosenPhone() = programme("programme_empty_phone", Device.PHONE, CustomProgramme(active = true))

    @Test @Config(qualifiers = PHONE)
    fun chosenPhone() = programme("programme_chosen_phone", Device.PHONE, some, open = "Formes, tailles et motifs")

    /** Chercher une leçon parmi toutes celles de la classe. */
    @Test @Config(qualifiers = PHONE)
    fun searchedPhone() {
        programme("programme_open_phone", Device.PHONE, some)
        rule.onNode(hasSetTextAction()).performTextInput("lettre")
        rule.capture("programme_searched_phone")
    }

    private fun classBook(name: String, device: Device, sounds: ClassSounds) {
        val settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to SchoolLevel.CP), classSounds = sounds)
        rule.prepare(device) { Box(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) { ClassCard(ParentAreaState(listOf(lina), lina.copy(unlockedUpToStep = 4), settings), ParentAreaActions()) } }
        rule.onNode(hasText("Cahier de sons de la classe", substring = true) and hasClickAction()).performClick()
        rule.capture(name)
        rule.onNodeWithText("Voyelles").performScrollTo()
        rule.onNode(hasText("euill")).performScrollTo()
        rule.capture("${name}_sounds")
    }

    private val inClass = "a e i o u é l m r s t p ch ou on an".split(" ").toSet()

    @Test @Config(qualifiers = PHONE)
    fun classBookPhone() = classBook("class_book_phone", Device.PHONE, ClassSounds(inClass, active = true))

    @Test @Config(qualifiers = PHONE)
    fun classBookEmptyPhone() = classBook("class_book_empty_phone", Device.PHONE, ClassSounds())

    @Test @Config(qualifiers = TABLET)
    fun classBookTablet() = classBook("class_book_tab_s11_land", Device.TABLET, ClassSounds(inClass + setOf("p", "b"), active = true))

    @Test @Config(qualifiers = PHONE)
    fun adviceUndonePhone() = rule.shoot("programme_undo_phone", Device.PHONE) { Box(Modifier.padding(16.dp)) { UndoCard {} } }

    @Test @Config(qualifiers = TABLET)
    fun chosenTablet() = programme("programme_chosen_tab_s11_land", Device.TABLET, some, open = "Les nombres")
}

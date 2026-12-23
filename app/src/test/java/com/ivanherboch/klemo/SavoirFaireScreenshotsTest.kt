package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.skill
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.CustomProgramme
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ProgrammeCard
import com.ivanherboch.klemo.ui.ChildZone
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Captures de la leçon et d'un jeu de chaque savoir-faire, et du programme que les parents composent. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SavoirFaireScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    /** Chaque leçon et son jeu, l'un après l'autre sur le même écran. Les cartes sont les plus nombreuses de la classe : celles qui débordent, s'il y en a. */
    private fun everySkill(level: SchoolLevel, device: Device, suffix: String) {
        val games = level.skills.flatMap { skill ->
            val session = StepGenerator.buildSession(
                1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(3), level = level, firstName = "Alexandre", skills = allSkillsAt(Difficulty.HARD), programme = setOf(skill),
            )
            listOf("skill_${skill.id}_$suffix" to session.last()) + (session.first() as? Exercise.Look)?.let { "skill_${skill.id}_look_$suffix" to it }.let(::listOfNotNull)
        }
        var shown by mutableStateOf(games.first().second)
        rule.prepare(device) {
            ChildZone {
                Box(Modifier.fillMaxSize()) {
                    key(shown) {
                        // Les gestes sont montrés en cours de route.
                        val session = ExerciseSessionState(SessionMode.GUIDED, listOf(shown), totalPlanned = 6, assembledTiles = if (shown.skill == null) SessionEngine.expectedTiles(shown)?.take(3).orEmpty() else emptyList())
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

    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L)

    private fun programme(name: String, device: Device, programme: CustomProgramme, open: String? = null) {
        val settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to SchoolLevel.MOYENNE), programmes = mapOf(1L to programme))
        rule.prepare(device) { Box(Modifier.padding(16.dp)) { ProgrammeCard(ParentAreaState(listOf(lina), lina, settings), {}, { _, _ -> }) } }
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

    @Test @Config(qualifiers = TABLET)
    fun chosenTablet() = programme("programme_chosen_tab_s11_land", Device.TABLET, some, open = "Les nombres")
}

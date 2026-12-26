package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Model
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.nameToWrite
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.home.AlphabetActions
import com.ivanherboch.klemo.feature.home.AlphabetScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.slate.SlateActions
import com.ivanherboch.klemo.feature.slate.SlateScreen
import com.ivanherboch.klemo.feature.slate.SlateUiState
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.SlateInk
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Les écrans des leçons corrigées après l'audit des programmes : ceux que les autres captures ne montrent pas à coup sûr. */
@RunWith(AndroidJUnit4::class)
class AuditEcranTest {
    @get:Rule val rule = createComposeRule()

    /** Le premier jeu de [skill] qui remplit la condition, quel que soit le tirage. */
    private fun find(skill: Skill, level: SchoolLevel, wanted: (Exercise) -> Boolean): Exercise = Difficulty.entries.reversed().asSequence().flatMap { difficulty ->
        (0 until 80).asSequence().flatMap {
            StepGenerator.buildSession(1, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(it), level = level, firstName = "Lina", skills = allSkillsAt(difficulty), programme = setOf(skill)).filter { it.practises == skill }
        }
    }.first(wanted)

    private fun ask(skill: Skill, level: SchoolLevel, wanted: (Exercise.PickCard) -> Boolean) = find(skill, level) { it is Exercise.PickCard && wanted(it) }

    private fun picture(model: Model, level: SchoolLevel) = find(Skill.ASSEMBLY, level) { it is Exercise.Arrange && (it.board as? Board.Picture)?.model?.model == model }

    private fun screens(): List<Pair<String, Exercise>> = listOf(
        "camion" to picture(Model.TRUCK, SchoolLevel.GRANDE),
        "chateau" to picture(Model.CASTLE, SchoolLevel.GRANDE),
        "assemblages" to ask(Skill.ASSEMBLY, SchoolLevel.GRANDE) { ex -> ex.cards.any { (it as? Face.Assembly)?.model == Model.CASTLE } },
        "file" to ask(Skill.RANK, SchoolLevel.GRANDE) { "l'autre sens" in it.question && (it.stage as Face.Queue).wordIds.size == 6 },
        "devant" to ask(Skill.RANK, SchoolLevel.CP) { "sont devant" in it.question && (it.stage as Face.Queue).wordIds.size == 6 },
        "ecart" to ask(Skill.PROBLEM, SchoolLevel.GRANDE) { "de plus que Lina" in it.question },
        "lettre" to ask(Skill.LETTER, SchoolLevel.GRANDE) { "Où est la lettre" in it.question },
        "lettre_cursive" to ask(Skill.LETTER_TWINS, SchoolLevel.MOYENNE) { ex -> ex.cards.any { (it as? Face.Letter)?.writing?.name == "CURSIVE" } },
        "marseillaise" to ask(Skill.FRANCE, SchoolLevel.CP) { it.noise == Noise.MARSEILLAISE },
        "drapeau_couleur" to ask(Skill.FRANCE, SchoolLevel.CP) { "au milieu" in it.question },
        "cote_photos" to ask(Skill.LEFT_RIGHT, SchoolLevel.GRANDE) { it.stage is Face.Crowd },
        "cote_fleches" to ask(Skill.LEFT_RIGHT, SchoolLevel.GRANDE) { it.cards.first() is Face.Arrows },
        "robinet" to ask(Skill.WATER, SchoolLevel.PETITE) { "robinet" in it.question },
        "verre_vide" to ask(Skill.WATER, SchoolLevel.PETITE) { "Quel verre" in it.question },
        "yeux" to ask(Skill.SENSES, SchoolLevel.MOYENNE) { "ferme" in it.question },
        "arbre" to ask(Skill.PLANTS, SchoolLevel.PETITE) { ex -> ex.cards.any { (it as? Face.Plant)?.part?.ofTree == true } },
        "verbe" to ask(Skill.SENTENCE, SchoolLevel.CP) { "Quel mot est le verbe" in it.question },
        "adjectif" to ask(Skill.SENTENCE, SchoolLevel.CP) { "Quel mot est l'adjectif" in it.question },
        "accord" to ask(Skill.AGREEMENT, SchoolLevel.CP) { "déterminant" in it.question },
    )

    private fun shootAll(device: Device, suffix: String) {
        var shown by mutableStateOf<Exercise?>(null)
        val screens = screens()
        rule.prepare(device) {
            ChildZone {
                Box(Modifier.fillMaxSize()) {
                    shown?.let { ex -> key(ex) { ExerciseSessionState(SessionMode.GUIDED, listOf(ex), totalPlanned = 6).let { StepExerciseScreen(StepUiState(session = it), it, ExerciseActions()) } } }
                }
            }
        }
        for ((name, exercise) in screens) {
            shown = exercise
            rule.capture("audit_${name}_$suffix")
        }
    }

    @Test @Config(qualifiers = PHONE) fun correctedLessonsPhone() = shootAll(Device.PHONE, "phone")

    @Test @Config(qualifiers = SMALL) fun correctedLessonsSmall() = shootAll(Device.PHONE, "small")

    @Test @Config(qualifiers = TABLET) fun correctedLessonsTablet() = shootAll(Device.TABLET, "tab_land")

    /** Au CP, l'abécédaire se trace en cursive ; sur l'ardoise, le modèle aussi, sauf la majuscule. */
    @Test @Config(qualifiers = PHONE)
    fun cursiveAlphabetAndSlate() {
        var slate by mutableStateOf(false)
        val lina = ChildProfile(1L, "Lina", "avatar_chat", 1000L)
        val child = ChildHomeState(loaded = true, profiles = listOf(lina), activeProfile = lina, settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to SchoolLevel.CP)), openAlphabet = true, alphabetLetter = AlphabetContent.byLetter.getValue("b"))
        rule.prepare(Device.PHONE) {
            ChildZone { if (slate) SlateScreen(SlateUiState(name = nameToWrite("Lina"), cursive = true), SlateActions(), SlateInk()) else AlphabetScreen(child, AlphabetActions()) }
        }
        rule.capture("audit_abecedaire_cp_phone")
        slate = true
        rule.capture("audit_ardoise_cp_phone")
    }
}

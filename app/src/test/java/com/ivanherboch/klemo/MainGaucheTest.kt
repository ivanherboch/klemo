package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.home.AlphabetActions
import com.ivanherboch.klemo.feature.home.AlphabetScreen
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.HomeActions
import com.ivanherboch.klemo.feature.rest.PlayTimeState
import com.ivanherboch.klemo.feature.rest.RestActions
import com.ivanherboch.klemo.feature.rest.RestScreen
import com.ivanherboch.klemo.feature.slate.SlateActions
import com.ivanherboch.klemo.feature.slate.SlateScreen
import com.ivanherboch.klemo.feature.slate.SlateUiState
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.LocalLeftHanded
import com.ivanherboch.klemo.ui.Outside
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Les écrans d'un enfant gaucher : ce qu'il touche passe du côté de sa main, et tout se lit encore de gauche à droite. */
@RunWith(AndroidJUnit4::class)
class MainGaucheTest {
    @get:Rule
    val rule = createComposeRule()

    private var left by mutableStateOf(false)
    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L)
    private val home = ChildHomeState(loaded = true, profiles = listOf(lina), activeProfile = lina, settings = KlemoSettings(activeProfileId = 1L))

    private fun show(device: Device, content: @Composable () -> Unit) = rule.prepare(device) {
        CompositionLocalProvider(LocalLeftHanded provides left) { ChildZone { Box(Modifier.fillMaxSize()) { content() } } }
    }

    private val SemanticsNode.name: String
        get() = (config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }).joinToString()

    /** Ce que l'enfant touche pour répondre : ni le retour, ni Léo, ni ce qui s'écoute, comme les syllabes du mot à lire. */
    private fun answers(): List<Pair<String, Rect>> = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        .filter { SemanticsProperties.Disabled !in it.config && SemanticsActions.OnClick in it.config }
        .map { it.name to it.boundsInRoot }
        .filter { (name, _) -> name != "Retour" && "Léo" !in name && "écouter" !in name }

    private fun List<Pair<String, Rect>>.box() = Rect(minOf { it.second.left }, minOf { it.second.top }, maxOf { it.second.right }, maxOf { it.second.bottom })

    private fun answersChangeSides(level: SchoolLevel) {
        // Le mot et ses images, à relier, ne se retournent pas : on lit le mot d'abord, à gauche, et la main ne cache jamais rien de ce qui reste à lire.
        val games = level.skills.filter { it != Skill.WORD }.map { skill ->
            skill to StepGenerator.buildSession(1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(3), level = level, firstName = "Lina", skills = allSkillsAt(Difficulty.HARD), programme = setOf(skill)).last { it.practises == skill }
        }
        var shown by mutableStateOf(games.first().second)
        show(Device.LANDSCAPE) {
            key(shown) {
                val session = ExerciseSessionState(SessionMode.GUIDED, listOf(shown), totalPlanned = 6)
                StepExerciseScreen(StepUiState(session = session, level = level), session, ExerciseActions())
            }
        }
        var moved = 0
        for ((skill, exercise) in games) {
            shown = exercise
            left = false
            rule.waitForIdle()
            val width = rule.onRoot().fetchSemanticsNode().boundsInRoot.width
            val before = answers()
            if (before.isEmpty()) continue
            left = true
            rule.waitForIdle()
            val after = answers()
            assertEquals("$skill", before.map { it.first }.sorted(), after.map { it.first }.sorted())
            val from = before.box()
            val to = after.box()
            // Les réponses changent de côté toutes ensemble, sans changer d'ordre ni de taille.
            assertEquals("$skill : de $from à $to", width - from.right, to.left, SLACK)
            val places = after.toMutableList()
            for ((name, place) in before) {
                val same = places.firstOrNull { it.first == name && (it.second.translate(from.left - to.left, 0f)).closeTo(place) }
                assertTrue("$skill : « $name » n'est plus à sa place parmi les réponses", same != null)
                places -= same!!
            }
            if (to.left < from.left - SLACK) moved++
        }
        assertTrue("$level : $moved jeux ont changé de côté", moved >= 8)
    }

    private fun Rect.closeTo(other: Rect) = listOf(left - other.left, top - other.top, right - other.right, bottom - other.bottom).all { it in -SLACK..SLACK }

    @Test @Config(qualifiers = LANDSCAPE)
    fun answersOfPetiteSection() = answersChangeSides(SchoolLevel.PETITE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun answersOfMoyenneSection() = answersChangeSides(SchoolLevel.MOYENNE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun answersOfGrandeSection() = answersChangeSides(SchoolLevel.GRANDE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun answersOfCp() = answersChangeSides(SchoolLevel.CP)

    private fun centre(description: String) = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot.center.x

    /** La flèche qui quitte le jeu ne change jamais de coin : on la cherche toujours au même endroit, loin des réponses. */
    @Test @Config(qualifiers = PHONE)
    fun theWayOutNeverMoves() {
        show(Device.PHONE) { SlateScreen(SlateUiState(), SlateActions()) }
        val out = centre("Retour")
        assertTrue(out < centre("Réécouter"))
        left = true
        rule.waitForIdle()
        assertEquals(out, centre("Retour"))
        assertTrue(centre("Retour") < centre("Réécouter"))
        rule.capture("left_slate_phone")
    }

    private fun shootHome(name: String, device: Device, atGames: Boolean = false) {
        left = true
        show(device) { ChildHomeScreen(home.copy(atGames = atGames), HomeActions(), outside = Outside(Moment.SPRING)) }
        rule.capture(name)
    }

    @Test @Config(qualifiers = PHONE)
    fun homePhone() = shootHome("left_home_phone", Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun gamesPhone() = shootHome("left_games_phone", Device.PHONE, atGames = true)

    @Test @Config(qualifiers = TABLET)
    fun homeTablet() = shootHome("left_home_tab_s11_land", Device.TABLET)

    /** La lettre à tracer passe sous la main, sa photo reste visible de l'autre côté. */
    @Test @Config(qualifiers = LANDSCAPE)
    fun theLetterToTraceChangesSides() {
        val trace = "Trace la lettre a avec ton doigt, ou touche le point orange"
        val card = "Voyelle a, un avion. Touche pour écouter."
        show(Device.LANDSCAPE) { AlphabetScreen(home.copy(openAlphabet = true), AlphabetActions()) }
        assertTrue(centre(card) < centre(trace))
        left = true
        rule.waitForIdle()
        assertTrue(centre(trace) < centre(card))
        rule.capture("left_alphabet_landscape")
    }

    @Test @Config(qualifiers = LANDSCAPE)
    fun slateLandscape() {
        left = true
        show(Device.LANDSCAPE) { SlateScreen(SlateUiState(), SlateActions()) }
        rule.capture("left_slate_landscape")
    }

    @Test @Config(qualifiers = LANDSCAPE)
    fun restLandscape() {
        left = true
        show(Device.LANDSCAPE) { RestScreen(PlayTimeState(loaded = true, resting = true), RestActions()) }
        rule.capture("left_pause_landscape")
    }

    private companion object {
        /** Arrondis au pixel. */
        const val SLACK = 3f
    }
}

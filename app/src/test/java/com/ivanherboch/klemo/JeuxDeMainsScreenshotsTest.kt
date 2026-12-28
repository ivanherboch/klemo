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
import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Book
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.LeoPart
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.Ride
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.ui.ChildZone
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Captures des jeux de mains de chaque classe, et des bruits et des albums de la petite section. */
@RunWith(AndroidJUnit4::class)
class JeuxDeMainsScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun session(ex: Exercise, change: ExerciseSessionState.() -> ExerciseSessionState = { this }) =
        ExerciseSessionState(SessionMode.TOYS, listOf(ex), totalPlanned = 6).change()

    /** Tout est en place ; l'assiette et le gobelet se rendent encore. */
    private fun ExerciseSessionState.finished(): ExerciseSessionState = placing((current as Exercise.Arrange).goal).let { if (it.isSettled) it else SessionEngine.handOver(it).state }

    /** Un jeu de chaque sorte, le plus chargé de la classe. */
    private fun toysOf(level: SchoolLevel): List<Exercise.Arrange> = (0 until 120).flatMap { seed ->
        StepGenerator.buildSession(1, SessionMode.TOYS, 10, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina", skills = allSkillsAt(Difficulty.HARD))
    }.filterIsInstance<Exercise.Arrange>().sortedByDescending { it.pieces.size }.distinctBy { ex -> ex.practises to listOf(ex.board::class, (ex.board as? Board.Picture)?.spots, (ex.board as? Board.Wagon)?.ride) }

    private val toys by lazy { toysOf(SchoolLevel.PETITE) }

    /** Moyenne et grande section : chaque plateau à demi rempli, tel qu'on le voit le plus longtemps. */
    private fun laterGames(level: SchoolLevel): List<Pair<String, ExerciseSessionState>> = toysOf(level).filter { ex -> ex.board !is Board.Picture || ex.board.spots == 5 }.flatMap { ex ->
        val name = "toy_${level.id}_${ex.practises.id}" + if (ex.board is Board.Sorting && ex.practises == Skill.SHAPE) "_boxes" else ""
        listOf(name to session(ex), "${name}_begun" to session(ex) { placing(ex.goal / 2) }, "${name}_done" to session(ex) { finished() })
    }

    private fun games(): List<Pair<String, ExerciseSessionState>> = toys.flatMap { ex ->
        val ride = (ex.board as? Board.Wagon)?.ride?.takeIf { it != Ride.TRAIN }
        val name = "toy_${ex.practises.id}" + ride?.let { "_${it.name.lowercase()}" }.orEmpty()
        listOf(name to session(ex), "${name}_begun" to session(ex) { placing(ex.goal - 1) }, "${name}_done" to session(ex) { finished() })
    } + listOf(
        "toy_decompose_too_many" to session(hiding(2, total = 4)) { SessionEngine.place(SessionEngine.place(placing(2), 2, 2).state, 3, 3).state },
        "toy_leo" to session(Exercise.TouchLeo("t", LeoPart.EARS)),
        "toy_leo_help" to session(Exercise.TouchLeo("t", LeoPart.CHEEKS)) { copy(attemptsOnCurrent = 2, eliminatedIds = LeoPart.entries.map { it.name }.toSet() - setOf("CHEEKS", "PAWS")) },
        "toy_leo_found" to session(Exercise.TouchLeo("t", LeoPart.BELLY)) { copy(feedback = FeedbackKind.CORRECT) },
        "noise_game" to session(Exercise.PickCard("n", Skill.HEAR_NOISE, "?", "!", listOf(Noise.CLOCK, Noise.BELL).map { it.face }, right = 1, stage = Face.NoiseBox, noise = Noise.BELL)),
        "noise_game_objects" to session(Exercise.PickCard("n", Skill.HEAR_NOISE, "?", "!", listOf(Noise.XYLOPHONE, Noise.TELEPHONE, Noise.DRUM).map { it.face }, right = 1, stage = Face.NoiseBox, noise = Noise.TELEPHONE)),
        "noise_lesson" to session(Exercise.Look("l", Skill.HEAR_NOISE, Noise.INSTRUMENTS.map { it.face }, Noise.INSTRUMENTS.map { it.told }, "", Noise.INSTRUMENTS)),
    )

    private fun albums(): List<Pair<String, ExerciseSessionState>> = Book.entries.flatMap { book ->
        val name = "album_${book.name.lowercase()}"
        (0 until book.pages).map { "${name}_${it + 1}" to session(Exercise.Album("a", book)) { copy(page = it) } } +
            ("${name}_question" to session(Exercise.PickCard("q", Skill.STORY, "?", "!", (0 until book.pages).map { Face.Page(book, it) }, right = 0)))
    }

    private fun shootAll(screens: List<Pair<String, ExerciseSessionState>>, device: Device, suffix: String) {
        var shown by mutableStateOf(screens.first().second)
        rule.prepare(device) {
            ChildZone { Box(Modifier.fillMaxSize()) { key(shown) { StepExerciseScreen(StepUiState(session = shown, level = SchoolLevel.PETITE), shown, ExerciseActions()) } } }
        }
        for ((name, screen) in screens) {
            shown = screen
            rule.capture("${name}_$suffix")
        }
    }

    /** La fin d'une séance de la boîte à jouets : rien n'y a été appris par cœur, donc pas de carte à réécouter, ni de cadre vide à la place. */
    private fun party() = listOf("toy_end" to session(toys.first()) { copy(index = 1) })

    @Test @Config(qualifiers = PHONE)
    fun partyPhone() = shootAll(party(), Device.PHONE, "phone")

    @Test @Config(qualifiers = LANDSCAPE)
    fun partyLandscape() = shootAll(party(), Device.LANDSCAPE, "landscape")

    @Test @Config(qualifiers = TABLET)
    fun partyTablet() = shootAll(party(), Device.TABLET, "tab_s11_land")

    @Test @Config(qualifiers = PHONE)
    fun gamesPhone() = shootAll(games(), Device.PHONE, "phone")

    @Test @Config(qualifiers = SMALL)
    fun gamesSmall() = shootAll(games().filterNot { "_done" in it.first }, Device.PHONE, "small")

    @Test @Config(qualifiers = LANDSCAPE)
    fun gamesLandscape() = shootAll(games().filterNot { "_done" in it.first }, Device.LANDSCAPE, "landscape")

    @Test @Config(qualifiers = TABLET)
    fun gamesTablet() = shootAll(games().filterNot { "_done" in it.first }, Device.TABLET, "tab_s11_land")

    @Test @Config(qualifiers = TABLET_PORT)
    fun gamesTabletPortrait() = shootAll(games().filter { "_begun" in it.first || "leo_help" in it.first }, Device.TABLET_PORT, "tab_s11_port")

    @Test @Config(qualifiers = PHONE)
    fun moyenneSectionPhone() = shootAll(laterGames(SchoolLevel.MOYENNE), Device.PHONE, "phone")

    @Test @Config(qualifiers = PHONE)
    fun grandeSectionPhone() = shootAll(laterGames(SchoolLevel.GRANDE), Device.PHONE, "phone")

    @Test @Config(qualifiers = SMALL)
    fun grandeSectionSmall() = shootAll(laterGames(SchoolLevel.GRANDE).filter { "_begun" in it.first }, Device.PHONE, "small")

    @Test @Config(qualifiers = LANDSCAPE)
    fun grandeSectionLandscape() = shootAll(laterGames(SchoolLevel.GRANDE).filter { "_begun" in it.first }, Device.LANDSCAPE, "landscape")

    @Test @Config(qualifiers = TABLET)
    fun moyenneSectionTablet() = shootAll(laterGames(SchoolLevel.MOYENNE).filter { "_begun" in it.first }, Device.TABLET, "tab_s11_land")

    @Test @Config(qualifiers = TABLET_PORT)
    fun grandeSectionTabletPortrait() = shootAll(laterGames(SchoolLevel.GRANDE).filter { "_begun" in it.first }, Device.TABLET_PORT, "tab_s11_port")

    @Test @Config(qualifiers = PHONE)
    fun albumsPhone() = shootAll(albums(), Device.PHONE, "phone")

    @Test @Config(qualifiers = LANDSCAPE)
    fun albumsLandscape() = shootAll(albums().filter { "bath" in it.first }, Device.LANDSCAPE, "landscape")

    @Test @Config(qualifiers = TABLET)
    fun albumsTablet() = shootAll(albums().filter { "rain" in it.first }, Device.TABLET, "tab_s11_land")
}

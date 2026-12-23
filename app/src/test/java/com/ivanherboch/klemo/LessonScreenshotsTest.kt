package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.LessonCard
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.ChildSpace
import com.ivanherboch.klemo.feature.lesson.LessonActions
import com.ivanherboch.klemo.feature.lesson.LessonScreen
import com.ivanherboch.klemo.feature.lesson.LessonUiState
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Captures des leçons de syllabes et de mots, et des jeux qui les suivent. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class LessonScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    private enum class Device(val twoPane: Boolean = false, val compact: Boolean = false, val tablet: Boolean = false) {
        PHONE, LANDSCAPE(twoPane = true, compact = true), TABLET(twoPane = true, tablet = true), TABLET_PORT(tablet = true)
    }

    private fun shoot(name: String, device: Device, content: @Composable () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(
                LocalIsTwoPane provides device.twoPane,
                LocalCompactHeight provides device.compact,
                LocalIsTablet provides device.tablet,
            ) {
                KlemoTheme { ChildZone { Box(Modifier.fillMaxSize()) { content() } } }
            }
        }
        rule.waitForIdle()
        val dir = System.getenv("SHOT_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: File("build/screenshots")
        dir.mkdirs()
        rule.onRoot().captureRoboImage(File(dir, "$name.png"))
    }

    private fun lesson(
        name: String,
        mode: SessionMode,
        device: Device = Device.PHONE,
        step: Int = 1,
        number: Int = 0,
        page: Int = 0,
        change: LessonUiState.() -> LessonUiState = { this },
    ) = shoot(name, device) {
        LessonScreen(LessonUiState(Lessons.at(mode, step, number), page = page, done = (0 until number).toSet()).change(), LessonActions())
    }

    private fun game(name: String, exercise: Exercise, device: Device = Device.PHONE, change: ExerciseSessionState.() -> ExerciseSessionState = { this }) {
        val session = ExerciseSessionState(SessionMode.WORDS, listOf(exercise), totalPlanned = 6).change()
        shoot(name, device) { StepExerciseScreen(StepUiState(loaded = true, session = session), session, ExerciseActions()) }
    }

    private fun end(name: String, mode: SessionMode, device: Device = Device.PHONE) {
        val session = ExerciseSessionState(
            mode = mode,
            queue = emptyList(),
            lesson = Lessons.at(mode, 1, 0),
            totalPlanned = 6,
            completedOriginalIds = (0 until 6).map { "$it" }.toSet(),
            feedback = FeedbackKind.CORRECT,
        )
        shoot(name, device) { StepExerciseScreen(StepUiState(loaded = true, session = session), session, ExerciseActions()) }
    }

    private fun house(name: String, device: Device) = shoot(name, device) {
        ChildHomeScreen(
            state = ChildHomeState(loaded = true, space = ChildSpace.HOUSE),
            onOpenMenu = {},
            onSelectSpace = {},
            onBackToMenu = {},
            onRepeat = {},
            onQuickPlay = {},
            onOpenGame = {},
            onOpenLessons = {},
            onOpenRoom = {},
            onOpenAlphabet = {},
        )
    }

    private val findLama = Exercise.WordListenChoose("wl", "lama", listOf("velo", "lama"))
    private val readVelo = Exercise.WordMatchPicture("wm", "velo", listOf("velo", "papa"), readAloud = true)

    @Test @Config(qualifiers = PHONE)
    fun syllablePhone() = lesson("lesson_syllable_phone", SessionMode.SYLLABLES)

    @Test @Config(qualifiers = PHONE)
    fun syllableSpelledPhone() = lesson("lesson_syllable_spelled_phone", SessionMode.SYLLABLES, page = 1) { copy(spokenPiece = 0) }

    @Test @Config(qualifiers = PHONE)
    fun syllableWithoutPhotoPhone() {
        val (number, page) = lessonWithoutPhoto()
        lesson("lesson_syllable_no_photo_phone", SessionMode.SYLLABLES, step = 4, number = number, page = page)
    }

    @Test @Config(qualifiers = PHONE)
    fun syllableCursivePhone() = lesson("lesson_syllable_cursive_phone", SessionMode.SYLLABLES, step = 4, page = 1) { copy(letterStyle = LetterStyle.CURSIVE) }

    @Test @Config(qualifiers = PHONE)
    fun syllableLastPagePhone() = lesson("lesson_syllable_last_phone", SessionMode.SYLLABLES, page = 2)

    @Test @Config(qualifiers = PHONE)
    fun syllableGridPhone() = lesson("lesson_syllable_grid_phone", SessionMode.SYLLABLES, number = 3) { copy(choosing = true) }

    @Test @Config(qualifiers = PHONE)
    fun syllableGridStep2Phone() = lesson("lesson_syllable_grid_step2_phone", SessionMode.SYLLABLES, step = 2, number = 5) { copy(choosing = true) }

    @Test @Config(qualifiers = PHONE)
    fun wordPhone() = lesson("lesson_word_phone", SessionMode.WORDS, page = 1) { copy(spokenPiece = 0) }

    @Test @Config(qualifiers = PHONE)
    fun wordGridPhone() = lesson("lesson_word_grid_phone", SessionMode.WORDS, number = 2) { copy(choosing = true) }

    /** Le mot le plus long du catalogue : rien ne doit être coupé. */
    @Test @Config(qualifiers = PHONE)
    fun longestWordPhone() {
        val word = longestWord()
        val lesson = Lessons.roundOf(Lessons.at(SessionMode.WORDS, word.step, 0)).first { word in it.words }
        lesson("lesson_word_long_phone", SessionMode.WORDS, step = word.step, number = lesson.number, page = lesson.words.indexOf(word))
    }

    @Test @Config(qualifiers = PHONE)
    fun findLongestWordPhone() {
        val word = longestWord()
        game("game_find_long_word_phone", Exercise.WordListenChoose("wl", word.id, listOf("lama", word.id, "velo")))
    }

    @Test @Config(qualifiers = PHONE)
    fun longSyllablesPhone() {
        val lesson = Lessons.roundOf(Lessons.at(SessionMode.SYLLABLES, 2, 0)).maxBy { l -> l.syllables.sumOf { it.written.length } }
        lesson("lesson_syllable_long_phone", SessionMode.SYLLABLES, step = 2, number = lesson.number, page = 2)
    }

    @Test @Config(qualifiers = PHONE)
    fun fullestWordGridPhone() {
        val step = (1..Progression.LAST_STEP).maxBy { Lessons.count(SessionMode.WORDS, it) }
        lesson("lesson_word_grid_full_phone", SessionMode.WORDS, step = step, number = 4) { copy(choosing = true) }
    }

    @Test @Config(qualifiers = PHONE)
    fun readTogetherPhone() = shoot("game_read_together_phone", Device.PHONE) {
        val session = ExerciseSessionState(SessionMode.WORDS, listOf(readVelo), totalPlanned = 6)
        StepExerciseScreen(StepUiState(loaded = true, session = session, speaking = true, readingSyllableIndex = 1), session, ExerciseActions())
    }

    @Test @Config(qualifiers = PHONE)
    fun findWordPhone() = game("game_find_word_phone", findLama)

    @Test @Config(qualifiers = PHONE)
    fun findWordRevealedPhone() = game("game_find_word_revealed_phone", findLama) { copy(attemptsOnCurrent = 2, revealCorrect = true) }

    @Test @Config(qualifiers = PHONE)
    fun listenTwoSyllablesPhone() {
        val (ma, mi) = listOf("ma", "mi").map(StepContent.syllableByWritten::getValue)
        game("game_listen_two_phone", Exercise.SyllableListenChoose("sl", ma, listOf(mi, ma)))
    }

    @Test @Config(qualifiers = PHONE)
    fun buildWithoutTrapPhone() = game("game_build_two_tiles_phone", Exercise.WordBuildSyllables("wb", "lama", listOf("ma", "la")))

    @Test @Config(qualifiers = PHONE)
    fun syllablesEndPhone() = end("lesson_end_syllables_phone", SessionMode.SYLLABLES)

    @Test @Config(qualifiers = PHONE)
    fun wordsEndPhone() = end("lesson_end_words_phone", SessionMode.WORDS)

    @Test @Config(qualifiers = LANDSCAPE)
    fun syllableLandscape() = lesson("lesson_syllable_landscape", SessionMode.SYLLABLES, Device.LANDSCAPE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun syllableGridLandscape() = lesson("lesson_syllable_grid_landscape", SessionMode.SYLLABLES, Device.LANDSCAPE, step = 2, number = 5) { copy(choosing = true) }

    @Test @Config(qualifiers = LANDSCAPE)
    fun wordLandscape() = lesson("lesson_word_landscape", SessionMode.WORDS, Device.LANDSCAPE, page = 2)

    @Test @Config(qualifiers = LANDSCAPE)
    fun findWordLandscape() = game("game_find_word_landscape", findLama, Device.LANDSCAPE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun wordsEndLandscape() = end("lesson_end_words_landscape", SessionMode.WORDS, Device.LANDSCAPE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun houseLandscape() = house("child_home_house_landscape", Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun syllableTablet() = lesson("lesson_syllable_tab_s11_land", SessionMode.SYLLABLES, Device.TABLET)

    @Test @Config(qualifiers = TABLET)
    fun wordTablet() = lesson("lesson_word_tab_s11_land", SessionMode.WORDS, Device.TABLET, page = 1)

    @Test @Config(qualifiers = TABLET)
    fun syllableGridTablet() = lesson("lesson_syllable_grid_tab_s11_land", SessionMode.SYLLABLES, Device.TABLET, step = 2, number = 5) { copy(choosing = true) }

    @Test @Config(qualifiers = TABLET)
    fun findWordTablet() = game("game_find_word_tab_s11_land", findLama, Device.TABLET)

    @Test @Config(qualifiers = TABLET)
    fun houseTablet() = house("child_home_house_tab_s11_land", Device.TABLET)

    @Test @Config(qualifiers = TABLET_PORT)
    fun syllableTabletPortrait() = lesson("lesson_syllable_tab_s11_port", SessionMode.SYLLABLES, Device.TABLET_PORT)

    @Test @Config(qualifiers = TABLET_PORT)
    fun wordGridTabletPortrait() = lesson("lesson_word_grid_tab_s11_port", SessionMode.WORDS, Device.TABLET_PORT, number = 2) { copy(choosing = true) }

    @Test @Config(qualifiers = TABLET_PORT)
    fun houseTabletPortrait() = house("child_home_house_tab_s11_port", Device.TABLET_PORT)

    private fun longestWord(): WordEntry = WordCatalog.all.filter { it.step in 1..Progression.LAST_STEP }.maxBy { it.written.length }

    /** Première syllabe de l'étape 4 qu'aucune photo n'illustre : sa leçon et sa page. */
    private fun lessonWithoutPhoto(): Pair<Int, Int> {
        for (lesson in Lessons.roundOf(Lessons.at(SessionMode.SYLLABLES, 4, 0))) {
            val page = lesson.cards.indexOfFirst { it is LessonCard.Syllable && it.example == null }
            if (page >= 0) return lesson.number to page
        }
        error("Toutes les syllabes ont une photo")
    }

    private companion object {
        const val PHONE = "w360dp-h760dp-xxhdpi"
        const val LANDSCAPE = "w760dp-h360dp-land-xxhdpi"
        const val TABLET = "w1400dp-h876dp-land-xhdpi"
        const val TABLET_PORT = "w876dp-h1400dp-port-xhdpi"
    }
}

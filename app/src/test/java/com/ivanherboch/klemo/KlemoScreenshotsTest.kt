package com.ivanherboch.klemo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Step1Content
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.data.AppRelease
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.home.AlphabetActions
import com.ivanherboch.klemo.feature.home.AlphabetPage
import com.ivanherboch.klemo.feature.home.AlphabetScreen
import com.ivanherboch.klemo.feature.parent.AppMenuSheet
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.ChildSpace
import com.ivanherboch.klemo.feature.home.HOME_HINT_MS
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaContent
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.UpdateActions
import com.ivanherboch.klemo.feature.parent.ParentGateDialog
import com.ivanherboch.klemo.feature.home.RoomBookScreen
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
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

/** Captures Roborazzi de Klémo (téléphone, paysage, Galaxy Tab S11+, grande police, mains guides et protections enfant). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class KlemoScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun shotFile(name: String): File {
        val dir = System.getenv("SHOT_DIR")?.takeIf { it.isNotBlank() }?.let(::File)
            ?: File("build/screenshots")
        dir.mkdirs()
        return File(dir, "$name.png")
    }

    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L, unlockedUpToStep = 3)
    private val sacha = ChildProfile(2L, "Sacha", "avatar_lapin", 2000L, unlockedUpToStep = 1)

    private val sampleChild = ChildHomeState(
        loaded = true,
        profiles = listOf(lina, sacha),
        activeProfile = lina,
        settings = KlemoSettings(activeProfileId = 1L, letterStyle = LetterStyle.UPPERCASE),
        masteredGraphemes = setOf("a", "i", "l", "o", "r", "u", "m", "é", "s", "e", "f", "ou"),
        space = ChildSpace.MENU,
        offlineFrenchAvailable = true,
    )

    private fun alphabetAt(letter: String, page: AlphabetPage = AlphabetPage.LETTER) =
        sampleChild.copy(openAlphabet = true, alphabetPage = page, alphabetLetter = AlphabetContent.byLetter.getValue(letter))

    private val sampleRelease = AppRelease(
        version = "0.9.0",
        notes = listOf(
            "Nouveau logo renardeau Klémo en style Pixar 3D",
            "Touches de syllabes tactiles 3D et affichage optimisé Galaxy Tab S11+",
        ),
        apkUrl = "https://github.com/ivanherboch/klemo/releases/download/v0.9.0/Klemo-0.9.0.apk",
        htmlUrl = "https://github.com/ivanherboch/klemo/releases/tag/v0.9.0",
    )

    private val sampleParent = ParentAreaState(
        profiles = listOf(lina, sacha),
        activeProfile = lina,
        settings = KlemoSettings(activeProfileId = 1L, letterStyle = LetterStyle.UPPERCASE),
        masteredSoundsCount = 12,
        soundsToReviewCount = 2,
        wordsReadCount = 18,
        offlineFrenchAvailable = true,
        voiceName = "fr-fr-x-frc-local",
    )

    private fun render(
        isTwoPane: Boolean = false,
        compactHeight: Boolean = false,
        isTablet: Boolean = false,
        fontScale: Float = 1.0f,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale),
                LocalIsTwoPane provides isTwoPane,
                LocalCompactHeight provides compactHeight,
                LocalIsTablet provides isTablet,
            ) {
                KlemoTheme {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w580dp-h220dp-xxhdpi")
    fun iconPreview() {
        render {
            Row(
                Modifier.fillMaxSize().background(Color(0xFFFFFFFF)).padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Aperçu masque circulaire adaptatif (zoom 1.5x = zone visible 72/108dp).
                Box(Modifier.size(136.dp).clip(CircleShape)) {
                    Image(
                        painterResource(R.drawable.ic_launcher_background),
                        null,
                        Modifier.fillMaxSize().graphicsLayer(scaleX = 1.5f, scaleY = 1.5f),
                        contentScale = ContentScale.Crop,
                    )
                    Image(
                        painterResource(R.drawable.ic_launcher_foreground),
                        null,
                        Modifier.fillMaxSize().graphicsLayer(scaleX = 1.5f, scaleY = 1.5f),
                        contentScale = ContentScale.Crop,
                    )
                }
                // Aperçu squircle (Samsung One UI).
                Box(Modifier.size(136.dp).clip(RoundedCornerShape(34.dp))) {
                    Image(
                        painterResource(R.drawable.ic_launcher_background),
                        null,
                        Modifier.fillMaxSize().graphicsLayer(scaleX = 1.5f, scaleY = 1.5f),
                        contentScale = ContentScale.Crop,
                    )
                    Image(
                        painterResource(R.drawable.ic_launcher_foreground),
                        null,
                        Modifier.fillMaxSize().graphicsLayer(scaleX = 1.5f, scaleY = 1.5f),
                        contentScale = ContentScale.Crop,
                    )
                }
                // Aperçu écran de démarrage SplashScreen (cercle 2/3 sur fond #F1F4FB).
                Box(
                    Modifier.size(136.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFFF1F4FB)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(92.dp).clip(CircleShape)) {
                        Image(
                            painterResource(R.drawable.ic_launcher_foreground),
                            null,
                            Modifier.fillMaxSize().graphicsLayer(scaleX = 1.5f, scaleY = 1.5f),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }
            }
        }
        rule.onRoot().captureRoboImage(shotFile("icon_preview"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun childHomeMenuPhone() {
        render {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.MENU),
                hasUpdateAvailable = true,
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
        rule.onRoot().captureRoboImage(shotFile("child_home_menu_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun childHomeMenuMutedPhone() {
        render {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.MENU, mediaVolumeZero = true),
                hasUpdateAvailable = false,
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
        rule.onRoot().captureRoboImage(shotFile("child_home_menu_muted_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun childHomeHousePhone() {
        render {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.HOUSE),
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
        rule.onRoot().captureRoboImage(shotFile("child_home_house_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun appMenuSheetPhone() {
        render {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.MENU),
                hasUpdateAvailable = true,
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
            AppMenuSheet(
                state = sampleParent.copy(
                    updateStatus = "Version 0.9.0 disponible.",
                    updateRelease = sampleRelease,
                ),
                updates = UpdateActions(),
                onOpenParentArea = {},
                onClose = {},
            )
        }
        rule.onRoot().captureRoboImage(shotFile("app_menu_sheet_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun roomBookPhone() {
        render {
            RoomBookScreen(
                theme = ThemeId.ANIMAUX,
                state = sampleChild.copy(openRoom = ThemeId.ANIMAUX, roomIndex = 1), // morse (e muet !)
                onBack = {},
                onPrev = {},
                onNext = {},
                onSpeakWord = {},
                onRepeat = {},
                onSpeakSyllable = { _, _ -> },
                onSpeakWordBySyllables = {},
            )
        }
        rule.onRoot().captureRoboImage(shotFile("room_book_phone"))
    }

    @Test
    @Config(qualifiers = "w760dp-h360dp-land-xxhdpi")
    fun childHomeLandscapePhone() {
        render(isTwoPane = true, compactHeight = true) {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.MENU),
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
        rule.onRoot().captureRoboImage(shotFile("child_home_landscape_phone"))
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun childHomeTablet() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.MENU),
                hasUpdateAvailable = true,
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
        rule.onRoot().captureRoboImage(shotFile("child_home_tablet"))
    }

    // --- Galaxy Tab S11+ (16:10 AMOLED, paysage 1400×876dp et portrait 876×1400dp) ---

    @Test
    @Config(qualifiers = "w1400dp-h876dp-land-xhdpi")
    fun childHomeTabS11Land() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.MENU),
                hasUpdateAvailable = true,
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
        rule.onRoot().captureRoboImage(shotFile("child_home_tab_s11_land"))
    }

    @Test
    @Config(qualifiers = "w876dp-h1400dp-port-xhdpi")
    fun childHomeTabS11Port() {
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.MENU),
                hasUpdateAvailable = true,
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
        rule.onRoot().captureRoboImage(shotFile("child_home_tab_s11_port"))
    }

    @Test
    @Config(qualifiers = "w1400dp-h876dp-land-xhdpi")
    fun childHomeHouseTabS11Land() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.HOUSE),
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
        rule.onRoot().captureRoboImage(shotFile("child_home_house_tab_s11_land"))
    }

    @Test
    @Config(qualifiers = "w876dp-h1400dp-port-xhdpi")
    fun childHomeHouseTabS11Port() {
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.HOUSE),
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
        rule.onRoot().captureRoboImage(shotFile("child_home_house_tab_s11_port"))
    }

    @Test
    @Config(qualifiers = "w1400dp-h876dp-land-xhdpi")
    fun alphabetTabS11Land() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            AlphabetScreen(alphabetAt("b"), AlphabetActions())
        }
        rule.onRoot().captureRoboImage(shotFile("alphabet_tab_s11_land"))
    }

    @Test
    @Config(qualifiers = "w876dp-h1400dp-port-xhdpi")
    fun alphabetTabS11Port() {
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            AlphabetScreen(alphabetAt("b"), AlphabetActions())
        }
        rule.onRoot().captureRoboImage(shotFile("alphabet_tab_s11_port"))
    }

    @Test
    @Config(qualifiers = "w1400dp-h876dp-land-xhdpi")
    fun roomBookTabS11Land() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            RoomBookScreen(
                theme = ThemeId.ANIMAUX,
                state = sampleChild.copy(openRoom = ThemeId.ANIMAUX, roomIndex = 1),
                onBack = {},
                onPrev = {},
                onNext = {},
                onSpeakWord = {},
                onRepeat = {},
                onSpeakSyllable = { _, _ -> },
                onSpeakWordBySyllables = {},
            )
        }
        rule.onRoot().captureRoboImage(shotFile("room_book_tab_s11_land"))
    }

    @Test
    @Config(qualifiers = "w876dp-h1400dp-port-xhdpi")
    fun roomBookTabS11Port() {
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            RoomBookScreen(
                theme = ThemeId.ANIMAUX,
                state = sampleChild.copy(openRoom = ThemeId.ANIMAUX, roomIndex = 1),
                onBack = {},
                onPrev = {},
                onNext = {},
                onSpeakWord = {},
                onRepeat = {},
                onSpeakSyllable = { _, _ -> },
                onSpeakWordBySyllables = {},
            )
        }
        rule.onRoot().captureRoboImage(shotFile("room_book_tab_s11_port"))
    }

    @Test
    @Config(qualifiers = "w1400dp-h876dp-land-xhdpi")
    fun exerciseWordMatchTabS11Land() {
        val ex = Exercise.WordMatchPicture("wm_morse_s11_l", "morse", listOf("lama", "morse", "mur"))
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6, attemptsOnCurrent = 2)
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_word_match_tab_s11_land"))
    }

    @Test
    @Config(qualifiers = "w876dp-h1400dp-port-xhdpi")
    fun exerciseWordMatchTabS11Port() {
        val ex = Exercise.WordMatchPicture("wm_morse_s11_p", "morse", listOf("lama", "morse", "mur"))
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6, attemptsOnCurrent = 2)
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_word_match_tab_s11_port"))
    }

    @Test
    @Config(qualifiers = "w1400dp-h876dp-land-xhdpi")
    fun exerciseWordBuildTabS11Land() {
        val ex = Exercise.WordBuildSyllables(
            id = "wb_lama_s11",
            wordId = "lama",
            tilePool = listOf("ma", "la", "si", "ro"),
        )
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6)
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_word_build_tab_s11_land"))
    }

    @Test
    @Config(qualifiers = "w1400dp-h876dp-land-xhdpi")
    fun exerciseSyllableSlideTabS11Land() {
        val ex = Exercise.SyllableSlideBlend("s_mon_s11", StepContent.syllableByWritten.getValue("mon"))
        val sess = ExerciseSessionState(SessionMode.SYLLABLES, listOf(ex), index = 0, totalPlanned = 6)
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_syllable_slide_tab_s11_land"))
    }

    @Test
    @Config(qualifiers = "w876dp-h1400dp-port-xhdpi")
    fun exerciseTraceTabS11Port() {
        val ex = Exercise.LetterTrace("t_b_s11", "b")
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_trace_tab_s11_port"))
    }

    @Test
    @Config(qualifiers = "w1400dp-h876dp-land-xhdpi")
    fun parentAreaTabS11Land() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            ParentAreaContent(sampleParent, ParentAreaActions())
        }
        rule.onRoot().captureRoboImage(shotFile("parent_area_tab_s11_land"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun parentGatePhone() {
        render {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.MENU),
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
            ParentGateDialog(ParentGate.questions.first(), {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("parent_gate_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun parentAreaPhone() {
        render {
            ParentAreaContent(sampleParent, ParentAreaActions())
        }
        rule.onRoot().captureRoboImage(shotFile("parent_area_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun parentAreaLargeFont() {
        render(fontScale = 1.6f) {
            ParentAreaContent(sampleParent, ParentAreaActions())
        }
        rule.onRoot().captureRoboImage(shotFile("parent_area_large_font"))
    }

    private fun sampleStepUi(session: ExerciseSessionState): StepUiState {
        val now = 100L * SpacedReview.DAY_MS
        val states = mapOf(
            "a" to GraphemeState("a", successDays = 3, lastSuccessDay = 99L, masteredAt = now - 10_000L, nextReviewAt = now + 5 * SpacedReview.DAY_MS),
            "i" to GraphemeState("i", successDays = 3, lastSuccessDay = 99L, masteredAt = now - 10_000L, nextReviewAt = now + 5 * SpacedReview.DAY_MS),
            "l" to GraphemeState("l", successDays = 2, lastSuccessDay = 99L, masteredAt = 0L, nextReviewAt = now - 1_000L), // à revoir !
            "o" to GraphemeState("o", successDays = 1, lastSuccessDay = 99L, masteredAt = 0L, nextReviewAt = now + SpacedReview.DAY_MS),
        )
        return StepUiState(
            activeProfile = lina,
            letterStyle = LetterStyle.UPPERCASE,
            graphemeStates = states,
            speaking = false,
            mediaVolumeZero = false,
            session = session,
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun alphabetPhone() {
        render {
            AlphabetScreen(alphabetAt("b"), AlphabetActions())
        }
        rule.onRoot().captureRoboImage(shotFile("alphabet_phone"))
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun alphabetTablet() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            AlphabetScreen(alphabetAt("b"), AlphabetActions())
        }
        rule.onRoot().captureRoboImage(shotFile("alphabet_tablet"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseLetterTracePhone() {
        val ex = Exercise.LetterTrace("t_m", "m")
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_letter_trace_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseTraceAPhone() {
        val ex = Exercise.LetterTrace("t_a", "a")
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_trace_a_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseTraceBPhone() {
        val ex = Exercise.LetterTrace("t_b", "b")
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_trace_b_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseSyllableSlidePhone() {
        val ex = Exercise.SyllableSlideBlend("s_ma", StepContent.syllableByWritten.getValue("ma"))
        val sess = ExerciseSessionState(SessionMode.SYLLABLES, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_syllable_slide_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseSlideStep4Phone() {
        val ex = Exercise.SyllableSlideBlend("s_mon", StepContent.syllableByWritten.getValue("mon"))
        val sess = ExerciseSessionState(SessionMode.SYLLABLES, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_slide_step4_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseWordMatchPhone() {
        val ex = Exercise.WordMatchPicture("wm_morse", "morse", listOf("lama", "morse", "mur"))
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_word_match_phone"))
    }

    @Test
    @Config(qualifiers = "w760dp-h360dp-land-xxhdpi")
    fun exerciseWordMatchLandscape() {
        val ex = Exercise.WordMatchPicture("wm_morse", "morse", listOf("lama", "morse", "mur"))
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6)
        render(isTwoPane = true, compactHeight = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_word_match_landscape"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseLetterPicturePhone() {
        val ex = Exercise.LetterPictureMatch(
            id = "lp_l",
            graphemeId = "l",
            isInitial = true,
            correctWordId = "lapin",
            choiceWordIds = listOf("lapin", "maison", "sac"),
        )
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(
                state = sampleStepUi(sess).copy(speaking = true, highlightedWordId = "lapin"),
                session = sess,
                actions = ExerciseActions(),
            )
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_letter_picture_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseWordBuildPhone() {
        val ex = Exercise.WordBuildSyllables(
            id = "wb_lama",
            wordId = "lama",
            tilePool = listOf("ma", "la", "si", "ro"),
        )
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(
                state = sampleStepUi(sess),
                session = sess,
                actions = ExerciseActions(),
            )
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_word_build_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseCelebrationPhone() {
        val sess = ExerciseSessionState(
            mode = SessionMode.GUIDED,
            queue = emptyList(),
            index = 0,
            totalPlanned = 8,
            completedOriginalIds = setOf("g_0", "g_1", "g_2", "g_3", "g_4", "g_5", "g_6", "g_7"),
            practicedGraphemes = setOf("a", "i", "l", "o", "r", "m"),
            newlyMasteredGraphemes = setOf("l"),
            feedback = FeedbackKind.CORRECT,
        )
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_celebration_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseKlemoCelebrationPhone() {
        val sess = ExerciseSessionState(
            mode = SessionMode.GUIDED,
            queue = emptyList(),
            index = 0,
            totalPlanned = 10,
            completedOriginalIds = (0 until 10).map { "g_$it" }.toSet(),
            practicedGraphemes = setOf("k", "l", "é", "m", "o"),
            newlyMasteredGraphemes = setOf("k"),
            celebratedKlemo = true,
            feedback = FeedbackKind.CORRECT,
        )
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_klemo_celebration_phone"))
    }

    @Test
    @Config(qualifiers = "w760dp-h360dp-land-xxhdpi")
    fun exerciseWordBuildLandscape() {
        val ex = Exercise.WordBuildSyllables(
            id = "wb_lama_land",
            wordId = "lama",
            tilePool = listOf("ma", "la", "si", "ro"),
        )
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6)
        render(isTwoPane = true, compactHeight = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_word_build_landscape"))
    }

    @Test
    @Config(qualifiers = "w760dp-h360dp-land-xxhdpi")
    fun exerciseCelebrationLandscape() {
        val sess = ExerciseSessionState(
            mode = SessionMode.GUIDED,
            queue = emptyList(),
            index = 0,
            totalPlanned = 10,
            completedOriginalIds = (0 until 10).map { "g_$it" }.toSet(),
            practicedGraphemes = setOf("k", "l", "é", "m", "o"),
            newlyMasteredGraphemes = setOf("k"),
            celebratedKlemo = true,
            feedback = FeedbackKind.CORRECT,
        )
        render(isTwoPane = true, compactHeight = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_celebration_landscape"))
    }

    // ——— Aides visuelles et protections de la v0.10.0 ———

    private fun phoneHome(state: ChildHomeState = sampleChild) = render {
        ChildHomeScreen(
            state = state,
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

    private fun exercise(step: Int, session: ExerciseSessionState, fontScale: Float = 1f, landscape: Boolean = false) =
        render(isTwoPane = landscape, compactHeight = landscape, fontScale = fontScale) {
            ChildZone {
                StepExerciseScreen(sampleStepUi(session), session, ExerciseActions())
            }
        }

    private fun startedWordSession(): ExerciseSessionState {
        val ex = Exercise.WordBuildSyllables("wb1", "lama", listOf("ma", "la", "si", "ro"))
        return SessionEngine.start(SessionMode.WORDS, listOf(ex, ex.copy(id = "wb2"), ex.copy(id = "wb3")))
            .copy(completedOriginalIds = setOf("wb1"), index = 1)
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun childHomeHandPhone() {
        phoneHome()
        rule.mainClock.advanceTimeBy(HOME_HINT_MS + 500L)
        rule.onRoot().captureRoboImage(shotFile("child_home_hand_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun childHomeParentHelpPhone() {
        phoneHome()
        rule.onNodeWithContentDescription("Menu des parents").performClick()
        rule.onRoot().captureRoboImage(shotFile("child_home_parent_help_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun childHomeVoiceMissingPhone() {
        phoneHome(sampleChild.copy(offlineFrenchAvailable = false))
        rule.onRoot().captureRoboImage(shotFile("child_home_voice_missing_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun leaveSessionPhone() {
        exercise(1, startedWordSession())
        rule.onNodeWithContentDescription("Retour").performClick()
        rule.onRoot().captureRoboImage(shotFile("leave_session_phone"))
    }

    @Test
    @Config(qualifiers = "w760dp-h360dp-land-xxhdpi")
    fun leaveSessionLandscape() {
        exercise(1, startedWordSession(), landscape = true)
        rule.onNodeWithContentDescription("Retour").performClick()
        rule.onRoot().captureRoboImage(shotFile("leave_session_landscape"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseTraceHandPhone() {
        exercise(1, SessionEngine.start(SessionMode.LETTERS, listOf(Exercise.LetterTrace("t1", "a"))))
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(2_500L)
        rule.onRoot().captureRoboImage(shotFile("exercise_trace_hand_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseSlideHandPhone() {
        val ex = Exercise.SyllableSlideBlend("sl", StepContent.syllableByWritten.getValue("ma"))
        exercise(1, SessionEngine.start(SessionMode.SYLLABLES, listOf(ex)))
        rule.mainClock.advanceTimeBy(3_000L)
        rule.onRoot().captureRoboImage(shotFile("exercise_slide_hand_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseSuccessConfettiPhone() {
        val ex = Exercise.LetterListenChoose("e1", "m", listOf("m", "a", "s"))
        val done = SessionEngine.submitChoice(SessionEngine.start(SessionMode.LETTERS, listOf(ex)), "m").state
        rule.mainClock.autoAdvance = false
        exercise(1, done)
        rule.mainClock.advanceTimeBy(700L)
        rule.onRoot().captureRoboImage(shotFile("exercise_success_confetti_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseRevealPhone() {
        val ex = Exercise.WordOddOneOut("odd", "l", "pomme", listOf("lapin", "pomme", "lama"))
        var st = SessionEngine.start(SessionMode.WORDS, listOf(ex))
        for (wrong in listOf("lapin", "lama", "lama")) st = SessionEngine.submitChoice(st, wrong).state
        exercise(1, st)
        rule.onRoot().captureRoboImage(shotFile("exercise_reveal_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseWordBuildLargeFontPhone() {
        exercise(1, startedWordSession(), fontScale = 1.6f)
        rule.onRoot().captureRoboImage(shotFile("exercise_word_build_large_font_phone"))
    }

    @Test
    @Config(qualifiers = "w760dp-h360dp-land-xxhdpi")
    fun alphabetLandscape() {
        render(isTwoPane = true, compactHeight = true) { AlphabetScreen(alphabetAt("a"), AlphabetActions()) }
        rule.onRoot().captureRoboImage(shotFile("alphabet_landscape"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun alphabetAllLettersPhone() {
        render { AlphabetScreen(alphabetAt("b", AlphabetPage.ALL_LETTERS), AlphabetActions()) }
        rule.onRoot().captureRoboImage(shotFile("alphabet_all_letters_phone"))
    }

    @Test
    @Config(qualifiers = "w1400dp-h876dp-land-xhdpi")
    fun alphabetAllLettersTabS11Land() {
        render(isTwoPane = true, isTablet = true) { AlphabetScreen(alphabetAt("b", AlphabetPage.ALL_LETTERS), AlphabetActions()) }
        rule.onRoot().captureRoboImage(shotFile("alphabet_all_letters_tab_s11_land"))
    }

    private fun traceB(twoPane: Boolean, tablet: Boolean) {
        render(isTwoPane = twoPane, isTablet = tablet) {
            AlphabetScreen(alphabetAt("b", AlphabetPage.TRACING), AlphabetActions())
        }
        rule.onNodeWithContentDescription("Trace la lettre b avec ton doigt, ou touche le point orange").performTouchInput {
            for (stroke in LetterStrokes.strokesFor("b")) {
                down(Offset(stroke.first().x * width, stroke.first().y * height))
                stroke.forEach { moveTo(Offset(it.x * width, it.y * height)) }
                up()
            }
        }
        rule.waitForIdle()
    }

    /** Le doigt est encore posé, au milieu du ventre du B : l'encre s'arrête juste sous lui. */
    private fun traceBHalfway(twoPane: Boolean, tablet: Boolean) {
        render(isTwoPane = twoPane, isTablet = tablet) { AlphabetScreen(alphabetAt("b", AlphabetPage.TRACING), AlphabetActions()) }
        rule.onNodeWithContentDescription("Trace la lettre b avec ton doigt, ou touche le point orange").performTouchInput {
            val (upright, belly) = LetterStrokes.strokesFor("b")
            down(Offset(upright.first().x * width, upright.first().y * height))
            upright.forEach { moveTo(Offset(it.x * width, it.y * height)) }
            up()
            down(Offset(belly.first().x * width, belly.first().y * height))
            belly.take(belly.size / 2).forEach { moveTo(Offset(it.x * width, it.y * height)) }
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun alphabetTraceHalfwayPhone() {
        traceBHalfway(twoPane = false, tablet = false)
        rule.onRoot().captureRoboImage(shotFile("alphabet_trace_halfway_phone"))
    }

    @Test
    @Config(qualifiers = "w1400dp-h876dp-land-xhdpi")
    fun alphabetTraceHalfwayTabS11Land() {
        traceBHalfway(twoPane = true, tablet = true)
        rule.onRoot().captureRoboImage(shotFile("alphabet_trace_halfway_tab_s11_land"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun alphabetTraceDonePhone() {
        traceB(twoPane = false, tablet = false)
        rule.onRoot().captureRoboImage(shotFile("alphabet_trace_done_phone"))
    }

    @Test
    @Config(qualifiers = "w1400dp-h876dp-land-xhdpi")
    fun alphabetTraceDoneTabS11Land() {
        traceB(twoPane = true, tablet = true)
        rule.onRoot().captureRoboImage(shotFile("alphabet_trace_done_tab_s11_land"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun parentGateWrongPhone() {
        render { ParentGateDialog(ParentGate.questions.first(), {}, {}) }
        rule.onNodeWithText("Lundi").performClick()
        rule.onRoot().captureRoboImage(shotFile("parent_gate_wrong_phone"))
    }
}

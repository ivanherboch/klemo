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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Step1Content
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.data.AppRelease
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.AlphabetScreen
import com.ivanherboch.klemo.feature.AppMenuSheet
import com.ivanherboch.klemo.feature.ChildHomeScreen
import com.ivanherboch.klemo.feature.ChildHomeState
import com.ivanherboch.klemo.feature.ChildSpace
import com.ivanherboch.klemo.feature.ParentAreaContent
import com.ivanherboch.klemo.feature.ParentAreaState
import com.ivanherboch.klemo.feature.ParentGateDialog
import com.ivanherboch.klemo.feature.RoomBookScreen
import com.ivanherboch.klemo.feature.StepExerciseScreen
import com.ivanherboch.klemo.feature.StepHubScreen
import com.ivanherboch.klemo.feature.StepUiState
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Captures Roborazzi Klémo v0.7.0 (apprentissage par défaut en majuscules d'imprimerie A–Z, accueil ludique, menu GitHub, 6 portes, imagier, parents). */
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

    private val sampleRelease = AppRelease(
        version = "0.8.0",
        notes = listOf(
            "Nouveaux visuels photo Montessori pour les transports et la nature",
            "Améliorations de la synthèse vocale sur les syllabes complexes",
        ),
        apkUrl = "https://github.com/ivanherboch/klemo/releases/download/v0.8.0/Klemo-0.8.0.apk",
        htmlUrl = "https://github.com/ivanherboch/klemo/releases/tag/v0.8.0",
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
        fontScale: Float = 1.0f,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale),
                LocalIsTwoPane provides isTwoPane,
                LocalCompactHeight provides compactHeight,
            ) {
                KlemoTheme {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w420dp-h220dp-xxhdpi")
    fun iconPreview() {
        render {
            Row(
                Modifier.fillMaxSize().background(Color(0xFFF1F5F9)).padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(136.dp).clip(CircleShape)) {
                    Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize())
                }
                Box(Modifier.size(136.dp).clip(RoundedCornerShape(30.dp))) {
                    Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize())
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
                state = sampleChild.copy(space = ChildSpace.MENU, dueGraphemes = setOf("l")),
                hasUpdateAvailable = true,
                onOpenMenu = {},
                onSelectSpace = {},
                onBackToMenu = {},
                onRepeat = {},
                onQuickPlay = {},
                onStartDirectMode = {},
                onDoorClick = {},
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
                onStartDirectMode = {},
                onDoorClick = {},
                onOpenRoom = {},
                onOpenAlphabet = {},
            )
        }
        rule.onRoot().captureRoboImage(shotFile("child_home_menu_muted_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun childHomeDoorsPhone() {
        render {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.DOORS),
                onOpenMenu = {},
                onSelectSpace = {},
                onBackToMenu = {},
                onRepeat = {},
                onQuickPlay = {},
                onStartDirectMode = {},
                onDoorClick = {},
                onOpenRoom = {},
                onOpenAlphabet = {},
            )
        }
        rule.onRoot().captureRoboImage(shotFile("child_home_doors_phone"))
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
                onStartDirectMode = {},
                onDoorClick = {},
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
                onStartDirectMode = {},
                onDoorClick = {},
                onOpenRoom = {},
                onOpenAlphabet = {},
            )
            AppMenuSheet(
                state = sampleParent.copy(
                    updateStatus = "Version 0.8.0 disponible.",
                    updateRelease = sampleRelease,
                    updateUrl = sampleRelease.apkUrl,
                ),
                onCheckUpdates = {},
                onInstallOrDownload = {},
                onOpenGitHub = {},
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
                onStartDirectMode = {},
                onDoorClick = {},
                onOpenRoom = {},
                onOpenAlphabet = {},
            )
        }
        rule.onRoot().captureRoboImage(shotFile("child_home_landscape_phone"))
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun childHomeTablet() {
        render(isTwoPane = true, compactHeight = false) {
            ChildHomeScreen(
                state = sampleChild.copy(space = ChildSpace.MENU, dueGraphemes = setOf("l")),
                hasUpdateAvailable = true,
                onOpenMenu = {},
                onSelectSpace = {},
                onBackToMenu = {},
                onRepeat = {},
                onQuickPlay = {},
                onStartDirectMode = {},
                onDoorClick = {},
                onOpenRoom = {},
                onOpenAlphabet = {},
            )
        }
        rule.onRoot().captureRoboImage(shotFile("child_home_tablet"))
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
                onStartDirectMode = {},
                onDoorClick = {},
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
            ParentAreaContent(sampleParent, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("parent_area_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun parentAreaLargeFont() {
        render(fontScale = 1.6f) {
            ParentAreaContent(sampleParent, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("parent_area_large_font"))
    }

    private fun sampleStepUi(
        step: Int = 1,
        session: ExerciseSessionState? = null,
    ): StepUiState {
        val now = 100L * SpacedReview.DAY_MS
        val states = mapOf(
            "a" to GraphemeState("a", successDays = 3, lastSuccessDay = 99L, masteredAt = now - 10_000L, nextReviewAt = now + 5 * SpacedReview.DAY_MS),
            "i" to GraphemeState("i", successDays = 3, lastSuccessDay = 99L, masteredAt = now - 10_000L, nextReviewAt = now + 5 * SpacedReview.DAY_MS),
            "l" to GraphemeState("l", successDays = 2, lastSuccessDay = 99L, masteredAt = 0L, nextReviewAt = now - 1_000L), // à revoir !
            "o" to GraphemeState("o", successDays = 1, lastSuccessDay = 99L, masteredAt = 0L, nextReviewAt = now + SpacedReview.DAY_MS),
        )
        return StepUiState(
            step = step,
            activeProfile = lina,
            letterStyle = LetterStyle.UPPERCASE,
            sessionMinutes = 7,
            graphemeStates = states,
            speaking = false,
            mediaVolumeZero = false,
            session = session,
            nowMs = now,
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun alphabetPhone() {
        render {
            AlphabetScreen(sampleChild, {}, {}, {}, onPlayLetters = {}, initialLetter = "b")
        }
        rule.onRoot().captureRoboImage(shotFile("alphabet_phone"))
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun alphabetTablet() {
        render(isTwoPane = true, compactHeight = false) {
            AlphabetScreen(sampleChild, {}, {}, {}, onPlayLetters = {}, initialLetter = "b")
        }
        rule.onRoot().captureRoboImage(shotFile("alphabet_tablet"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun step1HubPhone() {
        render {
            StepHubScreen(sampleStepUi(step = 1), {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("step1_hub_phone"))
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun step1HubTablet() {
        render(isTwoPane = true, compactHeight = false) {
            StepHubScreen(sampleStepUi(step = 1), {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("step1_hub_tablet"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun step3HubPhone() {
        render {
            StepHubScreen(sampleStepUi(step = 3), {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("step3_hub_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun step6HubPhone() {
        render {
            StepHubScreen(sampleStepUi(step = 6), {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("step6_hub_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseLetterTracePhone() {
        val ex = Exercise.LetterTrace("t_m", "m")
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(1, sess), sess, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_letter_trace_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseTraceAPhone() {
        val ex = Exercise.LetterTrace("t_a", "a")
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(1, sess), sess, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_trace_a_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseTraceBPhone() {
        val ex = Exercise.LetterTrace("t_b", "b")
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(3, sess), sess, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_trace_b_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseSyllableSlidePhone() {
        val ex = Exercise.SyllableSlideBlend("s_ma", Step1Content.syllableByWritten.getValue("ma"))
        val sess = ExerciseSessionState(SessionMode.SYLLABLES, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(1, sess), sess, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_syllable_slide_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseSlideStep4Phone() {
        val ex = Exercise.SyllableSlideBlend("s_mon", StepContent.syllableByWritten.getValue("mon"))
        val sess = ExerciseSessionState(SessionMode.SYLLABLES, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(4, sess), sess, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_slide_step4_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun exerciseWordMatchPhone() {
        val ex = Exercise.WordMatchPicture("wm_morse", "morse", listOf("lama", "morse", "mur"))
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(1, sess), sess, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_word_match_phone"))
    }

    @Test
    @Config(qualifiers = "w760dp-h360dp-land-xxhdpi")
    fun exerciseWordMatchLandscape() {
        val ex = Exercise.WordMatchPicture("wm_morse", "morse", listOf("lama", "morse", "mur"))
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6)
        render(isTwoPane = true, compactHeight = true) {
            StepExerciseScreen(sampleStepUi(1, sess), sess, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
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
                state = sampleStepUi(1, sess).copy(speaking = true, highlightedWordId = "lapin"),
                session = sess,
                onExitToHub = {},
                onRepeat = {},
                onPlaySound = {},
                onPlaySyllable = {},
                onPlayWordHint = {},
                onChoiceSelected = {},
                onTileTapped = {},
                onRemoveSlot = {},
                onInteractiveCompleted = {},
                onNextExercise = {},
                onReplaySession = {},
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
                state = sampleStepUi(1, sess),
                session = sess,
                onExitToHub = {},
                onRepeat = {},
                onPlaySound = {},
                onPlaySyllable = {},
                onPlayWordHint = {},
                onChoiceSelected = {},
                onTileTapped = {},
                onRemoveSlot = {},
                onInteractiveCompleted = {},
                onNextExercise = {},
                onReplaySession = {},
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
            StepExerciseScreen(sampleStepUi(1, sess), sess, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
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
            StepExerciseScreen(sampleStepUi(3, sess), sess, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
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
            StepExerciseScreen(sampleStepUi(1, sess), sess, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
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
            StepExerciseScreen(sampleStepUi(3, sess), sess, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("exercise_celebration_landscape"))
    }
}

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.ParentCode
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.reportOf
import com.ivanherboch.klemo.data.AppRelease
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.home.AlphabetActions
import com.ivanherboch.klemo.feature.home.AlphabetScreen
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.HOME_HINT_MS
import com.ivanherboch.klemo.feature.home.HomeActions
import com.ivanherboch.klemo.feature.home.ImagierScreen
import com.ivanherboch.klemo.feature.home.RoomBookScreen
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaContent
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ParentGateDialog
import com.ivanherboch.klemo.feature.parent.ParentTab
import com.ivanherboch.klemo.feature.parent.ProfileEditorSheet
import com.ivanherboch.klemo.feature.parent.SoundKeys
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.Outside
import java.time.ZoneId
import com.ivanherboch.klemo.ui.LocalOutside
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Captures Roborazzi de Klémo (téléphone, paysage, Galaxy Tab S11+, grande police, mains guides et protections enfant). */
@RunWith(AndroidJUnit4::class)
class KlemoScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L, unlockedUpToStep = 3)
    private val sacha = ChildProfile(2L, "Sacha", "avatar_lapin", 2000L, unlockedUpToStep = 1)

    private val sampleChild = ChildHomeState(
        loaded = true,
        profiles = listOf(lina, sacha),
        activeProfile = lina,
        settings = KlemoSettings(activeProfileId = 1L, letterStyle = LetterStyle.UPPERCASE),
        masteredGraphemes = setOf("a", "i", "l", "o", "r", "u", "m", "é", "s", "e", "f", "ou"),
    )

    private fun alphabetAt(letter: String, all: Boolean = false) =
        sampleChild.copy(openAlphabet = true, allLetters = all, alphabetLetter = AlphabetContent.byLetter.getValue(letter))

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
        sounds = SoundKeys(known = listOf("A", "I", "L", "M", "O", "S"), learning = listOf("CH", "R"), due = listOf("L", "R")),
        wordsReadCount = 18,
    )

    private val sampleReport = reportOf(
        SchoolLevel.CP, listOf(SkillState(Skill.SYLLABLE), SkillState(Skill.LETTER, acquiredAt = 1L)).associateBy { it.skill }, emptyList(), emptySet(), nowMs = SpacedReview.DAY_MS, zone = ZoneId.of("Europe/Paris"),
    )

    @Composable
    private fun Home(state: ChildHomeState, parentNews: String? = null) = ChildHomeScreen(
        state = state,
        parentNews = parentNews,
        actions = HomeActions(),
        outside = Outside(Moment.SPRING),
    )

    @Composable
    private fun Imagier() = ImagierScreen(sampleChild.copy(openImagier = true), onBack = {}, onRepeat = {}, onPlay = {}, onOpenRoom = {})

    /** L'imagier ouvert sur le morse, qui finit par un « e » muet. */
    @Composable
    private fun RoomBook() = RoomBookScreen(
        theme = ThemeId.ANIMAUX,
        state = sampleChild.copy(openRoom = ThemeId.ANIMAUX, roomIndex = 1),
        onBack = {},
        onPrev = {},
        onNext = {},
        onSpeakWord = {},
        onRepeat = {},
        onSpeakSyllable = { _, _ -> },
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
                LocalOutside provides Outside(Moment.SPRING),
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
        rule.capture("icon_preview")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun childHomeMenuPhone() {
        render {
            Home(sampleChild, parentNews = "mise à jour disponible")
        }
        rule.capture("child_home_menu_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun childHomeMenuMutedPhone() {
        render {
            Home(sampleChild.copy(mediaVolumeZero = true))
        }
        rule.capture("child_home_menu_muted_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun childHomeHousePhone() {
        render {
            Imagier()
        }
        rule.capture("child_home_house_phone")
    }

    private fun parentArea(name: String, tab: ParentTab, state: ParentAreaState = sampleParent) {
        render { ParentAreaContent(state, ParentAreaActions(), tab, report = sampleReport) }
        rule.capture(name)
    }

    /** Une version à installer : dite en tête de la première page, et nulle part ailleurs. */
    @Test
    @Config(qualifiers = PHONE)
    fun parentAreaNoticesPhone() = parentArea("parent_area_notices_phone", ParentTab.CHILD, sampleParent.copy(updateRelease = sampleRelease))

    @Test
    @Config(qualifiers = PHONE)
    fun parentAreaLessonsPhone() = parentArea("parent_area_lessons_phone", ParentTab.LESSONS)

    @Test
    @Config(qualifiers = PHONE)
    fun parentAreaSettingsPhone() = parentArea("parent_area_settings_phone", ParentTab.SETTINGS)

    @Test
    @Config(qualifiers = PHONE)
    fun parentAreaRareNamePhone() = parentArea("parent_area_rare_name_phone", ParentTab.SETTINGS, sampleParent.copy(rareName = true, deviceSpeaksFrench = false))

    @Test
    @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun parentAreaUpdatePhone() =
        parentArea("parent_area_update_phone", ParentTab.SETTINGS, sampleParent.copy(updateStatus = "Version 0.9.0 disponible.", updateRelease = sampleRelease))

    @Test
    @Config(qualifiers = PHONE)
    fun roomBookPhone() {
        render {
            RoomBook()
        }
        rule.capture("room_book_phone")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun childHomeLandscapePhone() {
        render(isTwoPane = true, compactHeight = true) {
            Home(sampleChild)
        }
        rule.capture("child_home_landscape_phone")
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun childHomeTablet() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            Home(sampleChild, parentNews = "mise à jour disponible")
        }
        rule.capture("child_home_tablet")
    }

    // --- Galaxy Tab S11+ (16:10 AMOLED, paysage 1400×876dp et portrait 876×1400dp) ---

    @Test
    @Config(qualifiers = TABLET)
    fun childHomeTabS11Land() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            Home(sampleChild, parentNews = "mise à jour disponible")
        }
        rule.capture("child_home_tab_s11_land")
    }

    @Test
    @Config(qualifiers = TABLET_PORT)
    fun childHomeTabS11Port() {
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            Home(sampleChild, parentNews = "mise à jour disponible")
        }
        rule.capture("child_home_tab_s11_port")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun childHomeHouseTabS11Land() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            Imagier()
        }
        rule.capture("child_home_house_tab_s11_land")
    }

    @Test
    @Config(qualifiers = TABLET_PORT)
    fun childHomeHouseTabS11Port() {
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            Imagier()
        }
        rule.capture("child_home_house_tab_s11_port")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun alphabetTabS11Land() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            AlphabetScreen(alphabetAt("b"), AlphabetActions())
        }
        rule.capture("alphabet_tab_s11_land")
    }

    @Test
    @Config(qualifiers = TABLET_PORT)
    fun alphabetTabS11Port() {
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            AlphabetScreen(alphabetAt("b"), AlphabetActions())
        }
        rule.capture("alphabet_tab_s11_port")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun roomBookTabS11Land() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            RoomBook()
        }
        rule.capture("room_book_tab_s11_land")
    }

    @Test
    @Config(qualifiers = TABLET_PORT)
    fun roomBookTabS11Port() {
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            RoomBook()
        }
        rule.capture("room_book_tab_s11_port")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun exerciseWordMatchTabS11Land() {
        val ex = Exercise.WordMatchPicture("wm_morse_s11_l", "morse", listOf("lama", "morse", "mur"))
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6, attemptsOnCurrent = 2)
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.capture("exercise_word_match_tab_s11_land")
    }

    @Test
    @Config(qualifiers = TABLET_PORT)
    fun exerciseWordMatchTabS11Port() {
        val ex = Exercise.WordMatchPicture("wm_morse_s11_p", "morse", listOf("lama", "morse", "mur"))
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6, attemptsOnCurrent = 2)
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.capture("exercise_word_match_tab_s11_port")
    }

    @Test
    @Config(qualifiers = TABLET)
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
        rule.capture("exercise_word_build_tab_s11_land")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun exerciseSyllableSlideTabS11Land() {
        val ex = Exercise.SyllableSlideBlend("s_mon_s11", StepContent.syllableByWritten.getValue("mon"))
        val sess = ExerciseSessionState(SessionMode.SYLLABLES, listOf(ex), index = 0, totalPlanned = 6)
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.capture("exercise_syllable_slide_tab_s11_land")
    }

    @Test
    @Config(qualifiers = TABLET_PORT)
    fun exerciseTraceTabS11Port() {
        val ex = Exercise.LetterTrace("t_b_s11", "b")
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render(isTwoPane = false, compactHeight = false, isTablet = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.capture("exercise_trace_tab_s11_port")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun parentAreaTabS11Land() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            ParentAreaContent(sampleParent, ParentAreaActions(), report = sampleReport)
        }
        rule.capture("parent_area_tab_s11_land")
    }

    /** Téléphone couché : le nombre d'un côté, les touches de l'autre, sans rien faire défiler. */
    @Test
    @Config(qualifiers = LANDSCAPE)
    fun parentGateLandscape() {
        render(isTwoPane = true, compactHeight = true) { ParentGateDialog(ParentCode(42), {}, {}, note = "Pause jusqu'à 18 h 05") }
        for (digit in 1..9) rule.onNodeWithContentDescription("$digit").assertIsDisplayed()
        rule.onNodeWithText("Retour").assertIsDisplayed()
        rule.capture("parent_gate_landscape")
    }

    /** Le crayon d'un profil : la main de l'enfant se choisit sous sa classe. */
    @Test
    @Config(qualifiers = PHONE)
    fun leftHandedProfilePhone() {
        render {
            Home(sampleChild)
            ProfileEditorSheet(lina.copy(leftHanded = true), SchoolLevel.MOYENNE, onSave = { _, _, _, _ -> }, onClose = {})
        }
        rule.capture("profile_left_handed_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun parentGatePhone() {
        render {
            Home(sampleChild)
            ParentGateDialog(ParentCode(42), {}, {})
        }
        rule.capture("parent_gate_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun parentAreaPhone() {
        render {
            ParentAreaContent(sampleParent, ParentAreaActions(), report = sampleReport)
        }
        rule.capture("parent_area_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun parentAreaLargeFont() {
        render(fontScale = 1.6f) {
            ParentAreaContent(sampleParent, ParentAreaActions(), report = sampleReport)
        }
        rule.capture("parent_area_large_font")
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
    @Config(qualifiers = PHONE)
    fun alphabetPhone() {
        render {
            AlphabetScreen(alphabetAt("b"), AlphabetActions())
        }
        rule.capture("alphabet_phone")
    }

    /** Les mots-repères propres à l'alphabet : leur photo est nouvelle, et le mot commence bien par la lettre. */
    @Test
    @Config(qualifiers = PHONE)
    fun alphabetExamplesPhone() {
        var letter by mutableStateOf("e")
        render { AlphabetScreen(alphabetAt(letter), AlphabetActions()) }
        for (next in listOf("e", "q", "u", "w", "x", "y")) {
            letter = next
            rule.waitForIdle()
            rule.capture("alphabet_${next}_phone")
        }
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun alphabetTablet() {
        render(isTwoPane = true, compactHeight = false, isTablet = true) {
            AlphabetScreen(alphabetAt("b"), AlphabetActions())
        }
        rule.capture("alphabet_tablet")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun exerciseLetterTracePhone() {
        val ex = Exercise.LetterTrace("t_m", "m")
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.capture("exercise_letter_trace_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun exerciseTraceAPhone() {
        val ex = Exercise.LetterTrace("t_a", "a")
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.capture("exercise_trace_a_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun exerciseTraceBPhone() {
        val ex = Exercise.LetterTrace("t_b", "b")
        val sess = ExerciseSessionState(SessionMode.LETTERS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.capture("exercise_trace_b_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun exerciseSyllableSlidePhone() {
        val ex = Exercise.SyllableSlideBlend("s_ma", StepContent.syllableByWritten.getValue("ma"))
        val sess = ExerciseSessionState(SessionMode.SYLLABLES, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.capture("exercise_syllable_slide_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun exerciseSlideStep4Phone() {
        val ex = Exercise.SyllableSlideBlend("s_mon", StepContent.syllableByWritten.getValue("mon"))
        val sess = ExerciseSessionState(SessionMode.SYLLABLES, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.capture("exercise_slide_step4_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun exerciseWordMatchPhone() {
        val ex = Exercise.WordMatchPicture("wm_morse", "morse", listOf("lama", "morse", "mur"))
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6)
        render {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.capture("exercise_word_match_phone")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun exerciseWordMatchLandscape() {
        val ex = Exercise.WordMatchPicture("wm_morse", "morse", listOf("lama", "morse", "mur"))
        val sess = ExerciseSessionState(SessionMode.WORDS, listOf(ex), index = 0, totalPlanned = 6)
        render(isTwoPane = true, compactHeight = true) {
            StepExerciseScreen(sampleStepUi(sess), sess, ExerciseActions())
        }
        rule.capture("exercise_word_match_landscape")
    }

    @Test
    @Config(qualifiers = PHONE)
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
        rule.capture("exercise_letter_picture_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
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
        rule.capture("exercise_word_build_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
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
        rule.capture("exercise_celebration_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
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
        rule.capture("exercise_klemo_celebration_phone")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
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
        rule.capture("exercise_word_build_landscape")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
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
        rule.capture("exercise_celebration_landscape")
    }

    // ——— Aides visuelles et protections de la v0.10.0 ———

    private fun phoneHome(state: ChildHomeState = sampleChild) = render {
        Home(state)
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
    @Config(qualifiers = PHONE)
    fun childHomeHandPhone() {
        phoneHome()
        rule.mainClock.advanceTimeBy(HOME_HINT_MS + 500L)
        rule.capture("child_home_hand_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun leaveSessionPhone() {
        exercise(1, startedWordSession())
        rule.onNodeWithContentDescription("Retour").performClick()
        rule.capture("leave_session_phone")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun leaveSessionLandscape() {
        exercise(1, startedWordSession(), landscape = true)
        rule.onNodeWithContentDescription("Retour").performClick()
        rule.capture("leave_session_landscape")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun exerciseTraceHandPhone() {
        exercise(1, SessionEngine.start(SessionMode.LETTERS, listOf(Exercise.LetterTrace("t1", "a"))))
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(2_500L)
        rule.capture("exercise_trace_hand_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun exerciseSlideHandPhone() {
        val ex = Exercise.SyllableSlideBlend("sl", StepContent.syllableByWritten.getValue("ma"))
        exercise(1, SessionEngine.start(SessionMode.SYLLABLES, listOf(ex)))
        rule.mainClock.advanceTimeBy(3_000L)
        rule.capture("exercise_slide_hand_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun exerciseSuccessConfettiPhone() {
        val ex = Exercise.LetterListenChoose("e1", "m", listOf("m", "a", "s"))
        val done = SessionEngine.submitChoice(SessionEngine.start(SessionMode.LETTERS, listOf(ex)), "m").state
        rule.mainClock.autoAdvance = false
        exercise(1, done)
        rule.mainClock.advanceTimeBy(700L)
        rule.capture("exercise_success_confetti_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun exerciseRevealPhone() {
        val ex = Exercise.WordOddOneOut("odd", "l", "pomme", listOf("lapin", "pomme", "lama"))
        var st = SessionEngine.start(SessionMode.WORDS, listOf(ex))
        for (wrong in listOf("lapin", "lama", "lama")) st = SessionEngine.submitChoice(st, wrong).state
        exercise(1, st)
        rule.capture("exercise_reveal_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun exerciseWordBuildLargeFontPhone() {
        exercise(1, startedWordSession(), fontScale = 1.6f)
        rule.capture("exercise_word_build_large_font_phone")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun alphabetLandscape() {
        render(isTwoPane = true, compactHeight = true) { AlphabetScreen(alphabetAt("a"), AlphabetActions()) }
        rule.capture("alphabet_landscape")
    }

    /** La lettre la plus large, sur le plus petit téléphone : les trois écritures tiennent, et la touche « recommencer » laisse lire la lettre. */
    @Test
    @Config(qualifiers = SMALL)
    fun alphabetTraceDoneSmall() {
        render { AlphabetScreen(alphabetAt("m"), AlphabetActions()) }
        rule.onNodeWithContentDescription("Trace la lettre m avec ton doigt, ou touche le point orange").performTouchInput {
            for (stroke in LetterStrokes.strokesFor("m")) {
                down(Offset(stroke.first().x * width, stroke.first().y * height))
                stroke.forEach { moveTo(Offset(it.x * width, it.y * height)) }
                up()
            }
        }
        rule.capture("alphabet_trace_done_small")
    }

    /** Avant la moyenne section, la lettre se regarde et s'écoute, sans se tracer. */
    @Test
    @Config(qualifiers = PHONE)
    fun alphabetPetitePhone() {
        val petite = alphabetAt("b").let { it.copy(settings = it.settings.copy(schoolLevels = mapOf(1L to SchoolLevel.PETITE))) }
        render { AlphabetScreen(petite, AlphabetActions()) }
        rule.capture("alphabet_ps_phone")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun alphabetAllLettersPhone() {
        render { AlphabetScreen(alphabetAt("b", all = true), AlphabetActions()) }
        rule.capture("alphabet_all_letters_phone")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun alphabetAllLettersTabS11Land() {
        render(isTwoPane = true, isTablet = true) { AlphabetScreen(alphabetAt("b", all = true), AlphabetActions()) }
        rule.capture("alphabet_all_letters_tab_s11_land")
    }

    private fun traceB(twoPane: Boolean, tablet: Boolean) {
        render(isTwoPane = twoPane, isTablet = tablet) {
            AlphabetScreen(alphabetAt("b"), AlphabetActions())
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
        render(isTwoPane = twoPane, isTablet = tablet) { AlphabetScreen(alphabetAt("b"), AlphabetActions()) }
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
    @Config(qualifiers = PHONE)
    fun alphabetTraceHalfwayPhone() {
        traceBHalfway(twoPane = false, tablet = false)
        rule.capture("alphabet_trace_halfway_phone")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun alphabetTraceHalfwayTabS11Land() {
        traceBHalfway(twoPane = true, tablet = true)
        rule.capture("alphabet_trace_halfway_tab_s11_land")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun alphabetTraceDonePhone() {
        traceB(twoPane = false, tablet = false)
        rule.capture("alphabet_trace_done_phone")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun alphabetTraceDoneTabS11Land() {
        traceB(twoPane = true, tablet = true)
        rule.capture("alphabet_trace_done_tab_s11_land")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun parentGateWrongPhone() {
        render { ParentGateDialog(ParentCode(42), {}, {}) }
        for (digit in listOf("4", "3")) rule.onNodeWithContentDescription(digit).performClick()
        rule.capture("parent_gate_wrong_phone")
    }
}

package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.parent.FirstLaunchScreen
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaContent
import com.ivanherboch.klemo.feature.parent.ParentAreaState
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

/** Captures de la maternelle : accueil par classe, jeux d'oreille, et choix de la classe par les parents. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class NurseryScreenshotsTest {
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
            ) { KlemoTheme(content = content) }
        }
        rule.waitForIdle()
        val dir = System.getenv("SHOT_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: File("build/screenshots")
        dir.mkdirs()
        rule.onRoot().captureRoboImage(File(dir, "$name.png"))
    }

    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L)

    private fun home(name: String, level: SchoolLevel, device: Device) = shoot(name, device) {
        ChildZone {
            ChildHomeScreen(
                state = ChildHomeState(
                    loaded = true,
                    activeProfile = lina,
                    settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to level)),
                    offlineFrenchAvailable = true,
                ),
                onOpenMenu = {},
                onSelectSpace = {},
                onBackToMenu = {},
                onRepeat = {},
                onQuickPlay = {},
                onOpenEars = {},
                onOpenLessons = {},
                onOpenRoom = {},
                onOpenAlphabet = {},
            )
        }
    }

    private fun game(
        name: String,
        exercise: Exercise,
        device: Device,
        demo: Int? = null,
        change: ExerciseSessionState.() -> ExerciseSessionState = { this },
    ) {
        val session = ExerciseSessionState(SessionMode.EARS, listOf(exercise), totalPlanned = 6).change()
        val state = StepUiState(loaded = true, session = session, level = SchoolLevel.MOYENNE, readingSyllableIndex = demo, speaking = demo != null)
        shoot(name, device) { ChildZone { Box(Modifier.fillMaxSize()) { StepExerciseScreen(state, session, ExerciseActions()) } } }
    }

    private val drum = Exercise.SyllableDrum("d", "pantalon")
    private val count = Exercise.SyllableCount("c", "velo", listOf(1, 2, 3))
    private val robot = Exercise.RobotWord("r", "lapin", listOf("chat", "lapin", "pantalon"))

    private fun end(name: String, device: Device) = shoot(name, device) {
        val session = ExerciseSessionState(
            mode = SessionMode.EARS,
            queue = listOf(drum, count, robot),
            index = 3,
            totalPlanned = 3,
            completedOriginalIds = setOf("d", "c", "r"),
            feedback = FeedbackKind.CORRECT,
        )
        ChildZone {
            Box(Modifier.fillMaxSize()) {
                StepExerciseScreen(StepUiState(loaded = true, session = session, level = SchoolLevel.MOYENNE), session, ExerciseActions())
            }
        }
    }

    private fun parents(name: String, level: SchoolLevel, device: Device) = shoot(name, device) {
        val state = ParentAreaState(
            profiles = listOf(lina),
            activeProfile = lina,
            settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to level)),
            offlineFrenchAvailable = true,
        )
        ParentAreaContent(state, ParentAreaActions())
    }

    private fun firstLaunch(name: String, device: Device = Device.PHONE) = shoot(name, device) {
        Box(Modifier.fillMaxWidth()) { FirstLaunchScreen(offlineFrenchAvailable = true, {}, {}, { _, _, _ -> }) }
    }

    @Test @Config(qualifiers = PHONE)
    fun moyenneHomePhone() = home("home_ms_phone", SchoolLevel.MOYENNE, Device.PHONE)

    @Test @Config(qualifiers = SMALL)
    fun moyenneHomeSmallPhone() = home("home_ms_small", SchoolLevel.MOYENNE, Device.PHONE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun moyenneHomeLandscape() = home("home_ms_landscape", SchoolLevel.MOYENNE, Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun moyenneHomeTablet() = home("home_ms_tab_s11_land", SchoolLevel.MOYENNE, Device.TABLET)

    @Test @Config(qualifiers = TABLET_PORT)
    fun moyenneHomeTabletPortrait() = home("home_ms_tab_s11_port", SchoolLevel.MOYENNE, Device.TABLET_PORT)

    @Test @Config(qualifiers = PHONE)
    fun grandeHomePhone() = home("home_gs_phone", SchoolLevel.GRANDE, Device.PHONE)

    @Test @Config(qualifiers = TABLET)
    fun grandeHomeTablet() = home("home_gs_tab_s11_land", SchoolLevel.GRANDE, Device.TABLET)

    @Test @Config(qualifiers = PHONE)
    fun drumPhone() = game("ear_drum_phone", drum, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun drumDemoPhone() = game("ear_drum_demo_phone", drum, Device.PHONE, demo = 1)

    @Test @Config(qualifiers = PHONE)
    fun drumDonePhone() = game("ear_drum_done_phone", drum, Device.PHONE) {
        copy(assembledTiles = OralWords.syllables("pantalon"), feedback = FeedbackKind.CORRECT)
    }

    @Test @Config(qualifiers = SMALL)
    fun drumSmallPhone() = game("ear_drum_small", drum, Device.PHONE, demo = 2)

    @Test @Config(qualifiers = LANDSCAPE)
    fun drumLandscape() = game("ear_drum_landscape", drum, Device.LANDSCAPE, demo = 1)

    @Test @Config(qualifiers = TABLET)
    fun drumTablet() = game("ear_drum_tab_s11_land", drum, Device.TABLET, demo = 1)

    @Test @Config(qualifiers = PHONE)
    fun countPhone() = game("ear_count_phone", count, Device.PHONE)

    @Test @Config(qualifiers = SMALL)
    fun countSmallPhone() = game("ear_count_small", count, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun countRevealedPhone() = game("ear_count_revealed_phone", count, Device.PHONE) { copy(attemptsOnCurrent = 2, revealCorrect = true) }

    @Test @Config(qualifiers = LANDSCAPE)
    fun countLandscape() = game("ear_count_landscape", count, Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun countTablet() = game("ear_count_tab_s11_land", count, Device.TABLET)

    @Test @Config(qualifiers = PHONE)
    fun robotPhone() = game("ear_robot_phone", robot, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun endPhone() = end("ear_end_phone", Device.PHONE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun endLandscape() = end("ear_end_landscape", Device.LANDSCAPE)

    @Test @Config(qualifiers = "w360dp-h2600dp-xhdpi")
    fun parentsMoyenne() = parents("parents_ms", SchoolLevel.MOYENNE, Device.PHONE)

    @Test @Config(qualifiers = "w360dp-h2600dp-xhdpi")
    fun parentsCp() = parents("parents_cp", SchoolLevel.CP, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun firstLaunchPhone() = firstLaunch("first_launch_phone")

    @Test @Config(qualifiers = TABLET)
    fun firstLaunchTablet() = firstLaunch("first_launch_tab_s11_land", Device.TABLET)

    private companion object {
        const val PHONE = "w360dp-h760dp-xxhdpi"
        const val SMALL = "w320dp-h600dp-xhdpi"
        const val LANDSCAPE = "w760dp-h360dp-land-xxhdpi"
        const val TABLET = "w1400dp-h876dp-land-xhdpi"
        const val TABLET_PORT = "w876dp-h1400dp-port-xhdpi"
    }
}

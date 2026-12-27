package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Line
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.Tale
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.Spoken
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.HomeActions
import com.ivanherboch.klemo.feature.parent.FirstLaunchScreen
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaContent
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ParentTab
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.Outside
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Captures de la maternelle : accueil par classe, jeux d'oreille, et choix de la classe par les parents. */
@RunWith(AndroidJUnit4::class)
class NurseryScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun shoot(name: String, device: Device, content: @Composable () -> Unit) = rule.shoot(name, device, content = content)

    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L)

    private fun home(name: String, level: SchoolLevel, device: Device, outside: Outside = Outside(Moment.SPRING), atGames: Boolean = false, named: SessionMode? = null) = shoot(name, device) {
        ChildZone {
            ChildHomeScreen(
                state = ChildHomeState(
                    loaded = true,
                    activeProfile = lina,
                    settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to level)),
                    atGames = atGames,
                    namedGame = named,
                ),
                actions = HomeActions(),
                outside = outside,
            )
        }
    }

    /** Un glissement plus loin : les activités de la classe. */
    private fun games(name: String, level: SchoolLevel, device: Device, named: SessionMode? = null) = home(name, level, device, atGames = true, named = named)

    private fun game(
        name: String,
        exercise: Exercise,
        device: Device,
        demo: Int? = null,
        change: ExerciseSessionState.() -> ExerciseSessionState = { this },
    ) {
        val session = ExerciseSessionState(SessionMode.EARS, listOf(exercise), totalPlanned = 6).change()
        val state = StepUiState(session = session, level = SchoolLevel.MOYENNE)
        shoot(name, device) { ChildZone { Box(Modifier.fillMaxSize()) { StepExerciseScreen(state, session, ExerciseActions(), rememberUpdatedState(Spoken(speaking = demo != null, syllable = demo))) } } }
    }

    private val drum = Exercise.SyllableDrum("d", "pantalon")
    private val count = Exercise.SyllableCount("c", "velo", listOf(1, 2, 3))
    private val robot = Exercise.RobotWord("r", "lapin", listOf("chat", "lapin", "pantalon"))

    /** [after] : le temps écoulé depuis la fin de la séance, pour voir les bulles monter. */
    private fun end(name: String, device: Device, after: Long = 0L) {
        if (after > 0L) rule.mainClock.autoAdvance = false
        rule.prepare(device) { End() }
        rule.mainClock.advanceTimeBy(after)
        rule.capture(name)
    }

    @Composable
    private fun End() {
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
                StepExerciseScreen(StepUiState(session = session, level = SchoolLevel.MOYENNE), session, ExerciseActions())
            }
        }
    }

    @Test @Config(qualifiers = PHONE)
    fun endWithBubblesPhone() = end("ear_end_bubbles_phone", Device.PHONE, after = 6_000L)

    private fun parents(name: String, level: SchoolLevel, device: Device) = shoot(name, device) {
        val state = ParentAreaState(
            profiles = listOf(lina),
            activeProfile = lina,
            settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to level)),
        )
        ParentAreaContent(state, ParentAreaActions(), ParentTab.LESSONS)
    }

    private fun firstLaunch(name: String, device: Device = Device.PHONE) = shoot(name, device) {
        Box(Modifier.fillMaxWidth()) { FirstLaunchScreen { _, _, _, _, _ -> } }
    }

    /** Le haut-parleur : Léo dit « Les jeux d'oreille ! » et la carte se redresse. */
    @Test @Config(qualifiers = PHONE)
    fun gameNamedPhone() = games("home_ms_named_phone", SchoolLevel.MOYENNE, Device.PHONE, named = SessionMode.EARS)

    @Test @Config(qualifiers = PHONE)
    fun petiteHomePhone() = games("home_ps_phone", SchoolLevel.PETITE, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun moyenneHomePhone() = games("home_ms_phone", SchoolLevel.MOYENNE, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun cpHomePhone() = games("home_cp_phone", SchoolLevel.CP, Device.PHONE)

    @Test @Config(qualifiers = SMALL)
    fun cpHomeSmall() = games("home_cp_small", SchoolLevel.CP, Device.PHONE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun cpHomeLandscape() = games("home_cp_landscape", SchoolLevel.CP, Device.LANDSCAPE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun grandeHomeLandscape() = games("home_gs_landscape", SchoolLevel.GRANDE, Device.LANDSCAPE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun petiteHomeLandscape() = games("home_ps_landscape", SchoolLevel.PETITE, Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun petiteHomeTablet() = games("home_ps_tab_s11_land", SchoolLevel.PETITE, Device.TABLET)

    @Test @Config(qualifiers = TABLET_PORT)
    fun cpHomeTabletPortrait() = games("home_cp_tab_s11_port", SchoolLevel.CP, Device.TABLET_PORT)

    @Test @Config(qualifiers = PHONE)
    fun summerHome() = home("home_summer_phone", SchoolLevel.MOYENNE, Device.PHONE, outside = Outside(Moment.SUMMER))

    @Test @Config(qualifiers = PHONE)
    fun autumnHome() = home("home_autumn_phone", SchoolLevel.MOYENNE, Device.PHONE, outside = Outside(Moment.AUTUMN))

    @Test @Config(qualifiers = PHONE)
    fun winterHome() = home("home_winter_phone", SchoolLevel.MOYENNE, Device.PHONE, outside = Outside(Moment.WINTER))

    @Test @Config(qualifiers = PHONE)
    fun nightHome() = home("home_night_phone", SchoolLevel.MOYENNE, Device.PHONE, outside = Outside(Moment.SPRING, night = true))

    @Test @Config(qualifiers = TABLET)
    fun winterNightHomeTablet() = home("home_winter_night_tab_s11_land", SchoolLevel.GRANDE, Device.TABLET, outside = Outside(Moment.WINTER, night = true))

    @Test @Config(qualifiers = SMALL)
    fun moyenneHomeSmallPhone() = games("home_ms_small", SchoolLevel.MOYENNE, Device.PHONE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun moyenneHomeLandscape() = games("home_ms_landscape", SchoolLevel.MOYENNE, Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun moyenneHomeTablet() = games("home_ms_tab_s11_land", SchoolLevel.MOYENNE, Device.TABLET)

    @Test @Config(qualifiers = TABLET_PORT)
    fun moyenneHomeTabletPortrait() = games("home_ms_tab_s11_port", SchoolLevel.MOYENNE, Device.TABLET_PORT)

    @Test @Config(qualifiers = PHONE)
    fun grandeHomePhone() = games("home_gs_phone", SchoolLevel.GRANDE, Device.PHONE)

    @Test @Config(qualifiers = TABLET)
    fun grandeHomeTablet() = games("home_gs_tab_s11_land", SchoolLevel.GRANDE, Device.TABLET)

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

    private fun line(line: Line, where: String, device: Device) = game("line_${line.name.lowercase()}_$where", Exercise.LineTrace("l", line), device)

    @Test @Config(qualifiers = PHONE)
    fun dotsPhone() = line(Line.DOTS, "phone", Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun uprightLinesPhone() = line(Line.UPRIGHT, "phone", Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun flatLinesPhone() = line(Line.FLAT, "phone", Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun circlePhone() = line(Line.CIRCLE, "phone", Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun loopsPhone() = line(Line.LOOPS, "phone", Device.PHONE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun loopsLandscape() = line(Line.LOOPS, "landscape", Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun loopsTablet() = line(Line.LOOPS, "tab_s11_land", Device.TABLET)

    /** Le bain, en trois images. */
    @Test @Config(qualifiers = PHONE)
    fun bathPhone() = game("tale_bath_phone", Exercise.PickCard("b", Skill.SEQUENCE, "?", "!", List(3) { Face.Step(Tale.BATH, it) }, right = 0), Device.PHONE)

    @Test @Config(qualifiers = "w360dp-h2600dp-xhdpi")
    fun parentsPetite() = parents("parents_ps", SchoolLevel.PETITE, Device.PHONE)

    @Test @Config(qualifiers = "w360dp-h2600dp-xhdpi")
    fun parentsMoyenne() = parents("parents_ms", SchoolLevel.MOYENNE, Device.PHONE)

    @Test @Config(qualifiers = "w360dp-h2600dp-xhdpi")
    fun parentsCp() = parents("parents_cp", SchoolLevel.CP, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun firstLaunchPhone() = firstLaunch("first_launch_phone")

    @Test @Config(qualifiers = TABLET)
    fun firstLaunchTablet() = firstLaunch("first_launch_tab_s11_land", Device.TABLET)
}

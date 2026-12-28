package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.LongThing
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.Place
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.Spread
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.HomeActions
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.Outside
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Captures des jeux de nombres, de formes et du monde, et du prénom de l'enfant sur l'accueil. */
@RunWith(AndroidJUnit4::class)
class ProgrammeScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun game(name: String, exercise: Exercise, device: Device, mode: SessionMode = SessionMode.NUMBERS, change: ExerciseSessionState.() -> ExerciseSessionState = { this }) =
        rule.shoot(name, device) {
            val session = ExerciseSessionState(mode, listOf(exercise), totalPlanned = 6).change()
            ChildZone {
                Box(Modifier.fillMaxSize()) {
                    StepExerciseScreen(StepUiState(session = session, level = SchoolLevel.MOYENNE), session, ExerciseActions())
                }
            }
        }

    private fun home(name: String, childName: String, device: Device, style: LetterStyle = LetterStyle.UPPERCASE) =
        rule.shoot(name, device) {
            ChildZone {
                ChildHomeScreen(
                    state = ChildHomeState(
                        loaded = true,
                        activeProfile = ChildProfile(1L, childName, "avatar_renard", 1000L),
                        settings = KlemoSettings(activeProfileId = 1L, letterStyle = style, schoolLevels = mapOf(1L to SchoolLevel.MOYENNE)),
                    ),
                    actions = HomeActions(),
                    outside = Outside(Moment.SPRING),
                )
            }
        }

    private fun pick(cards: List<Face>, right: Int = 0, stage: Face? = null, answer: String = "Réponse.") = Exercise.PickCard("p", Skill.QUANTITY, "Question ?", answer, cards, right, stage)

    private val give = giving(Countable.APPLE, 3)
    private val find = pick(listOf(Face.Group(3, Countable.PEAR, Spread.LOOSE, seed = 5), Face.Group(6, Countable.PEAR, Spread.DICE)))
    private val findTen = pick(listOf(Face.Group(8, Countable.FISH, Spread.ROWS), Face.Group(9, Countable.FISH, Spread.LOOSE, seed = 2), Face.Group(10, Countable.FISH, Spread.DICE)))
    private val howMany = pick(listOf(Face.Group(4), Face.Group(2)), stage = Face.Group(4, Countable.PEAR, Spread.LOOSE, seed = 3))
    private val add = pick(listOf(Face.Digit(5), Face.Digit(6), Face.Digit(7)), right = 1, stage = Face.Group(5, Countable.APPLE, Spread.ROWS, added = 1))
    private val less = pick(listOf(Face.Digit(5), Face.Digit(6), Face.Digit(4)), right = 1, stage = Face.Group(8, Countable.MARBLE, Spread.ROWS, removed = 2))
    private val strip = pick(listOf(Face.Digit(8), Face.Digit(10), Face.Digit(7)), stage = Face.NumberStrip(listOf(7, 8, 9, 10), 1))
    private val forms = pick(
        listOf(Face.Figure(Form.TRIANGLE, Hue.RED, 20, 1), Face.Figure(Form.RECTANGLE, Hue.BLUE, 160, 2), Face.Figure(Form.DISC, Hue.YELLOW)),
        answer = "C'est un triangle : il a trois côtés.",
    )
    private val twoForms = pick(listOf(Face.Figure(Form.SQUARE, Hue.GREEN, 45), Face.Figure(Form.TRIANGLE, Hue.YELLOW, 0, 0)))
    private val pencils = pick(listOf(Face.Pencil(0.74f, Hue.BLUE), Face.Pencil(1f, Hue.RED), Face.Pencil(0.5f, Hue.GREEN)), right = 1)
    private val underTheCup = pick((1..2).map { Face.Group(it, Countable.MARBLE, Spread.ROWS) }, right = 1, stage = Face.HiddenBox(Countable.MARBLE, 1, cup = true))
        .copy(ending = Face.HiddenBox(Countable.MARBLE, 1, inside = 2, cup = true))
    private val otherLengths = listOf(LongThing.RIBBON, LongThing.SCARF, LongThing.CATERPILLAR).associateWith { kind ->
        pick(listOf(Face.Pencil(0.74f, Hue.BLUE, kind), Face.Pencil(1f, Hue.RED, kind), Face.Pencil(0.5f, Hue.GREEN, kind)), right = 1)
    }
    private val necklace = listOf(Hue.RED, Hue.BLUE).map { Face.Figure(Form.DISC, it) }.let { (a, b) -> pick(listOf(a, b), right = 1, stage = Face.Necklace(listOf(a, b, a, b, a, b), 5)) }
    private val table = pick(listOf(Place.ON, Place.UNDER, Place.BESIDE).map { Face.BallAt(it) })
    private val box = pick(listOf(Place.IN, Place.IN_FRONT, Place.BEHIND).map { Face.BallAt(it) })
    private val seasons = pick(listOf(Moment.SPRING, Moment.AUTUMN, Moment.WINTER).map { Face.Scene(it) })
    private val dayNight = pick(listOf(Moment.DAY, Moment.NIGHT).map { Face.Scene(it) }, right = 1, answer = "Il fait nuit.")
    private val summer = pick(listOf(Moment.SUMMER, Moment.WINTER).map { Face.Scene(it) })
    private val feathers = pick(listOf("poule", "mouton").map { Face.Photo(it) }, answer = "La poule a des plumes.")

    @Test @Config(qualifiers = PHONE)
    fun givePhone() = game("num_give_phone", give, Device.PHONE) { copy(placed = mapOf(1 to 0, 3 to 1)) }

    @Test @Config(qualifiers = SMALL)
    fun giveSmall() = game("num_give_small", giving(Countable.BANANA, 7), Device.PHONE) { copy(placed = mapOf(0 to 0, 4 to 1, 5 to 2, 8 to 3)) }

    @Test @Config(qualifiers = LANDSCAPE)
    fun giveLandscape() = game("num_give_landscape", give, Device.LANDSCAPE) { copy(placed = mapOf(2 to 0)) }

    @Test @Config(qualifiers = TABLET)
    fun giveTablet() = game("num_give_tab_s11_land", give, Device.TABLET) { copy(placed = mapOf(1 to 0, 3 to 1, 4 to 2), feedback = FeedbackKind.CORRECT) }

    @Test @Config(qualifiers = PHONE)
    fun findPhone() = game("num_find_phone", find, Device.PHONE)

    @Test @Config(qualifiers = SMALL)
    fun findTenSmall() = game("num_find_ten_small", findTen, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun howManyPhone() = game("num_howmany_phone", howMany, Device.PHONE)

    @Test @Config(qualifiers = LANDSCAPE)
    fun howManyLandscape() = game("num_howmany_landscape", howMany, Device.LANDSCAPE)

    @Test @Config(qualifiers = PHONE)
    fun addPhone() = game("num_add_phone", add, Device.PHONE)

    @Test @Config(qualifiers = TABLET)
    fun addTablet() = game("num_add_tab_s11_land", add, Device.TABLET)

    @Test @Config(qualifiers = SMALL)
    fun lessSmall() = game("num_less_small", less, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun stripPhone() = game("num_strip_phone", strip, Device.PHONE) { copy(attemptsOnCurrent = 3, revealCorrect = true) }

    @Test @Config(qualifiers = PHONE)
    fun formsPhone() = game("num_forms_phone", forms, Device.PHONE)

    @Test @Config(qualifiers = TABLET_PORT)
    fun formsTabletPortrait() = game("num_forms_tab_s11_port", twoForms, Device.TABLET_PORT)

    @Test @Config(qualifiers = PHONE)
    fun pencilsPhone() = game("num_pencils_phone", pencils, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun ribbonsPhone() = game("num_ribbons_phone", otherLengths.getValue(LongThing.RIBBON), Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun scarvesPhone() = game("num_scarves_phone", otherLengths.getValue(LongThing.SCARF), Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun caterpillarsPhone() = game("num_caterpillars_phone", otherLengths.getValue(LongThing.CATERPILLAR), Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun cupPhone() = game("num_cup_phone", underTheCup, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun cupSolvedPhone() = game("num_cup_solved_phone", underTheCup, Device.PHONE) { copy(feedback = FeedbackKind.CORRECT) }

    @Test @Config(qualifiers = LANDSCAPE)
    fun pencilsLandscape() = game("num_pencils_landscape", pencils, Device.LANDSCAPE)

    @Test @Config(qualifiers = PHONE)
    fun necklacePhone() = game("num_necklace_phone", necklace, Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun tablePhone() = game("world_table_phone", table, Device.PHONE, SessionMode.DISCOVER)

    @Test @Config(qualifiers = PHONE)
    fun boxPhone() = game("world_box_phone", box, Device.PHONE, SessionMode.DISCOVER)

    @Test @Config(qualifiers = PHONE)
    fun seasonsPhone() = game("world_seasons_phone", seasons, Device.PHONE, SessionMode.DISCOVER)

    @Test @Config(qualifiers = LANDSCAPE)
    fun summerLandscape() = game("world_summer_landscape", summer, Device.LANDSCAPE, SessionMode.DISCOVER)

    @Test @Config(qualifiers = PHONE)
    fun nightPhone() = game("world_night_phone", dayNight, Device.PHONE, SessionMode.DISCOVER) { copy(feedback = FeedbackKind.CORRECT) }

    @Test @Config(qualifiers = TABLET)
    fun feathersTablet() = game("world_feathers_tab_s11_land", feathers, Device.TABLET, SessionMode.DISCOVER)

    @Test @Config(qualifiers = PHONE)
    fun endPhone() = rule.shoot("world_end_phone", Device.PHONE) {
        val session = ExerciseSessionState(SessionMode.DISCOVER, listOf(feathers, dayNight, forms), index = 3, totalPlanned = 3, completedOriginalIds = setOf("a", "b", "c"))
        ChildZone {
            Box(Modifier.fillMaxSize()) {
                StepExerciseScreen(StepUiState(session = session, level = SchoolLevel.MOYENNE), session, ExerciseActions())
            }
        }
    }

    @Test @Config(qualifiers = SMALL)
    fun longNameSmall() = home("name_long_small", "Marie-Alexandrine", Device.PHONE)

    @Test @Config(qualifiers = PHONE)
    fun mediumNamePhone() = home("name_medium_phone", "Alexandre", Device.PHONE, LetterStyle.SCRIPT)

    @Test @Config(qualifiers = PHONE)
    fun cursiveNamePhone() = home("name_cursive_phone", "Gabriel", Device.PHONE, LetterStyle.CURSIVE)
}

package com.ivanherboch.klemo

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.HomeActions
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaContent
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ParentTab
import com.ivanherboch.klemo.feature.parent.UpdateActions
import com.ivanherboch.klemo.ui.Outside
import com.ivanherboch.klemo.ui.world
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** L'application à plat : chaque activité de la classe s'ouvre en une touche depuis l'accueil ; trois pages courtes pour les parents. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
class AccueilTest {
    @get:Rule
    val rule = createComposeRule()

    private val log = mutableListOf<String>()
    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L)

    /** Les cartes de l'accueil, dans l'ordre où elles sont rangées, et ce que chacune ouvre. */
    private val cards = listOf(
        "Les lettres" to "abécédaire",
        "Jouer avec les syllabes à l'oreille" to "EARS",
        "Apprendre les syllabes" to "leçon SYLLABLES",
        "Apprendre les mots" to "leçon WORDS",
        "L'ardoise magique" to "ardoise",
        "Jouer avec les nombres et les formes" to "NUMBERS",
        "La boîte à jouets" to "TOYS",
        "L'imagier" to "imagier",
    )

    private fun card(name: String) = hasContentDescription(name, substring = true) and hasClickAction()

    private fun open(level: SchoolLevel, device: Device = Device.PHONE) = rule.prepare(device) {
        ChildHomeScreen(
            state = ChildHomeState(loaded = true, activeProfile = lina, settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to level))),
            actions = HomeActions(
                onOpenGame = { log += it.name },
                onOpenLessons = { log += "leçon ${it.name}" },
                onOpenAlphabet = { log += "abécédaire" },
                onOpenSlate = { log += "ardoise" },
                onOpenImagier = { log += "imagier" },
            ),
            outside = Outside(Moment.SPRING),
        )
    }

    /** Une touche suffit pour chacune de [opened], et les autres cartes ne sont pas pour cette classe. */
    private fun assertOneTouchAway(level: SchoolLevel, vararg opened: String) {
        open(level)
        val (here, elsewhere) = cards.partition { it.second in opened }
        for ((name, _) in elsewhere) rule.onNode(card(name)).assertDoesNotExist()
        for ((name, _) in here) rule.onNode(card(name)).assertIsDisplayed().performClick()
        rule.runOnIdle { assertEquals(opened.toList(), log) }
    }

    @Test
    fun petiteSection() = assertOneTouchAway(SchoolLevel.PETITE, "abécédaire", "EARS", "NUMBERS", "TOYS", "imagier")

    @Test
    fun moyenneSection() = assertOneTouchAway(SchoolLevel.MOYENNE, "abécédaire", "EARS", "ardoise", "NUMBERS", "TOYS", "imagier")

    @Test
    fun grandeSection() = assertOneTouchAway(SchoolLevel.GRANDE, "abécédaire", "EARS", "leçon SYLLABLES", "ardoise", "NUMBERS", "TOYS", "imagier")

    @Test
    fun cp() = assertOneTouchAway(SchoolLevel.CP, "abécédaire", "leçon SYLLABLES", "leçon WORDS", "ardoise", "NUMBERS", "TOYS", "imagier")

    /** Sept cartes sans jamais défiler, et des touches bien plus grandes que le minimum d'Android (48 dp), même sur un petit téléphone. */
    @Test
    @Config(qualifiers = SMALL)
    fun theCardsStayBigOnASmallPhone() = assertBigCards(Device.PHONE, 76.dp)

    /** Près de deux centimètres (126 dp), la taille conseillée pour les jeunes enfants. */
    @Test
    @Config(qualifiers = PHONE)
    fun theCardsAreAsBigAsYoungFingersNeed() = assertBigCards(Device.PHONE, 110.dp)

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun theCardsStayBigWhenThePhoneLiesDown() = assertBigCards(Device.LANDSCAPE, 110.dp)

    private fun assertBigCards(device: Device, least: Dp) {
        open(SchoolLevel.CP, device)
        for ((name, _) in cards.filter { it.first != "Jouer avec les syllabes à l'oreille" }) {
            rule.onNode(card(name)).assertIsDisplayed().assertWidthIsAtLeast(least).assertHeightIsAtLeast(least)
        }
    }

    /** Les jeux de lettres et du monde s'ouvrent depuis ce qu'on y regarde, et la séance avec le bouton vert : tout le reste a sa carte. */
    @Test
    fun everyGameOfAClassKeepsItsPlace() {
        val elsewhere = setOf(SessionMode.GUIDED, SessionMode.LETTERS, SessionMode.DISCOVER)
        val placed = setOf(SessionMode.EARS, SessionMode.SYLLABLES, SessionMode.WORDS, SessionMode.NUMBERS, SessionMode.WRITING, SessionMode.TOYS)
        assertEquals(SessionMode.entries.toSet(), elsewhere + placed)
    }

    /** Une carte se reconnaît à sa couleur : jamais deux pareilles dans la même classe. */
    @Test
    fun noTwoCardsShareAColour() {
        for (level in SchoolLevel.entries) {
            val tiles = (level.modes - SessionMode.GUIDED).map { it.world.tile }
            assertEquals("$level", tiles.size, tiles.toSet().size)
        }
    }

    @Test
    fun theSceneryFollowsTheCalendarAndTheClock() {
        fun at(month: Int, hour: Int) = Outside.at(LocalDateTime.of(2026, month, 15, hour, 0))
        assertEquals(listOf(Moment.WINTER, Moment.SPRING, Moment.SUMMER, Moment.AUTUMN, Moment.WINTER), listOf(1, 4, 7, 10, 12).map { at(it, 12).season })
        assertTrue(at(4, 21).night && at(4, 6).night)
        assertFalse(at(4, 7).night || at(4, 19).night)
    }

    /** Une mise à jour connue se dit sur la première page ; un seul bouton mène aux réglages et la cherche. */
    @Test
    fun anUpdateIsAnnouncedOnceAndLeadsToTheSettings() {
        val state = ParentAreaState(profiles = listOf(lina), activeProfile = lina, settings = KlemoSettings(activeProfileId = 1L, updateAvailable = "99.0.0"))
        rule.prepare(Device.PHONE) {
            ParentAreaContent(state, ParentAreaActions(updates = UpdateActions(onCheck = { log += "recherche" })), ParentTab.CHILD, onTab = { log += it.name })
        }
        rule.onNodeWithText("Voix française absente").assertDoesNotExist()
        rule.onNodeWithText("Voir la mise à jour").performClick()
        rule.waitForIdle()
        assertEquals(listOf("SETTINGS", "recherche"), log)
    }
}

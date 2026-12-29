package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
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
import com.ivanherboch.klemo.feature.home.WhoPlaysOverlay
import com.ivanherboch.klemo.feature.parent.GATE_IDLE_MS
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaContent
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ParentTab
import com.ivanherboch.klemo.feature.parent.UpdateActions
import com.ivanherboch.klemo.feature.rest.Sibling
import com.ivanherboch.klemo.ui.ChildZone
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

/** L'accueil : la flèche verte seule, puis, à un glissement du doigt dans un sens ou dans l'autre, une carte par activité ; trois pages courtes pour les parents. */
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
        "Jouer avec les sons et les syllabes, à l'oreille" to "EARS",
        "Apprendre les syllabes" to "leçon SYLLABLES",
        "Apprendre les mots" to "leçon WORDS",
        "L'ardoise magique" to "ardoise",
        "Jouer avec les nombres et les formes" to "NUMBERS",
        "La boîte à jouets" to "TOYS",
        "L'imagier" to "imagier",
    )

    private fun card(name: String) = hasContentDescription(name, substring = true) and hasClickAction()

    private fun open(level: SchoolLevel, device: Device = Device.PHONE, atGames: Boolean = true) = rule.prepare(device) {
        ChildZone { ChildHomeScreen(
            state = ChildHomeState(loaded = true, activeProfile = lina, settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to level)), atGames = atGames),
            actions = HomeActions(
                onQuickPlay = { log += "jouer" },
                onTurnTo = { log += if (it) "activités" else "flèche" },
                onOpenGame = { log += it.name },
                onOpenLessons = { log += "leçon ${it.name}" },
                onOpenAlphabet = { log += "abécédaire" },
                onOpenSlate = { log += "ardoise" },
                onOpenImagier = { log += "imagier" },
            ),
            outside = Outside(Moment.SPRING),
        ) }
    }

    private val arrow = card("Jouer tout de suite avec Léo")

    /** Devant l'enfant, la flèche verte et rien d'autre à choisir. */
    private fun assertOnlyTheArrow() {
        rule.onNode(arrow).assertIsDisplayed()
        for ((name, _) in cards) rule.onNode(card(name)).assertDoesNotExist()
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
    fun theGreenArrowIsAloneOnTheHomeScreen() {
        open(SchoolLevel.CP, atGames = false)
        assertOnlyTheArrow()
        // Le cadenas, le prénom, « Réécouter », Léo, la flèche et le signe du bas : rien d'autre ne se touche.
        rule.onAllNodes(hasClickAction()).assertCountEquals(6)
        rule.onNode(arrow).performClick()
        rule.runOnIdle { assertEquals(listOf("jouer"), log) }
    }

    private val sacha = ChildProfile(2L, "Sacha", "avatar_lapin", 1000L)

    /** Le doigt reste sur le prénom : qui joue ? Un simple appui l'épelle toujours, et un enfant unique n'y trouve rien de caché. */
    @Test
    fun holdingTheNameAsksWhoPlays() {
        var family by mutableStateOf(listOf(lina, sacha))
        rule.prepare(Device.PHONE) {
            val state = ChildHomeState(loaded = true, profiles = family, activeProfile = lina, settings = KlemoSettings(activeProfileId = 1L))
            ChildZone { ChildHomeScreen(state, HomeActions(onNameTap = { log += "épeler" }, onNameHold = { log += "qui joue ?" }), outside = Outside(Moment.SPRING)) }
        }
        val name = rule.onNode(card("Ton prénom"))
        name.performTouchInput { longClick() }
        name.performClick()
        rule.runOnIdle { assertEquals(listOf("qui joue ?", "épeler"), log) }
        family = listOf(lina)
        name.performTouchInput { longClick() }
        rule.runOnIdle { assertEquals(false, "qui joue ?" in log.drop(2)) }
    }

    private val family = listOf(Sibling(lina, isResting = false), Sibling(sacha, isResting = true), Sibling(ChildProfile(3L, "Noé", "avatar_ours", 1000L), isResting = false))

    private fun whoPlays(name: String, device: Device, family: List<Sibling> = this.family) = rule.shoot(name, device) {
        ChildZone {
            Box(Modifier.fillMaxSize()) {
                ChildHomeScreen(ChildHomeState(loaded = true, profiles = family.map { it.child }, activeProfile = lina, settings = KlemoSettings(activeProfileId = 1L)), HomeActions(), outside = Outside(Moment.SPRING))
                WhoPlaysOverlay(family, active = 1L, onPick = {})
            }
        }
    }

    @Test
    fun whoPlaysPhone() = whoPlays("who_plays_phone", Device.PHONE)

    @Test @Config(qualifiers = SMALL)
    fun whoPlaysSmall() = whoPlays("who_plays_small", Device.PHONE, family.take(2))

    @Test @Config(qualifiers = LANDSCAPE)
    fun whoPlaysLandscape() = whoPlays("who_plays_landscape", Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun whoPlaysTablet() = whoPlays("who_plays_tab_s11_land", Device.TABLET)

    /** Un portrait suffit ; celui qui se repose ne répond pas ; à côté, on referme. */
    @Test
    fun aPortraitIsEnough() {
        val picked = mutableListOf<String?>()
        rule.prepare(Device.PHONE) { ChildZone { WhoPlaysOverlay(family, active = 1L, onPick = { picked += it?.child?.name }) } }
        rule.onNode(hasContentDescription("Sacha, Léo dort encore")).performClick()
        rule.onNode(card("Noé")).performClick()
        rule.onNode(card("Fermer, sans changer d'enfant")).performTouchInput { click(Offset(10f, 10f)) }
        rule.runOnIdle { assertEquals(listOf("Noé", null), picked) }
    }

    /** L'adulte a tapé le nombre, puis s'est éloigné : le choix ne reste pas ouvert devant l'enfant. */
    @Test
    fun theChoiceClosesByItself() {
        val picked = mutableListOf<String?>()
        rule.mainClock.autoAdvance = false
        rule.prepare(Device.PHONE) { ChildZone { WhoPlaysOverlay(family, active = 1L, onPick = { picked += it?.child?.name }) } }
        rule.mainClock.advanceTimeBy(GATE_IDLE_MS - 1_000L)
        assertEquals(emptyList<String?>(), picked)
        rule.mainClock.advanceTimeBy(2_000L)
        assertEquals(listOf(null), picked)
    }

    /** L'enfant glisse dans le sens qu'il veut : il trouve toujours les activités, puis la flèche verte. */
    @Test
    fun swipingEitherWayTurnsThePage() {
        open(SchoolLevel.CP, atGames = false)
        val swipes = listOf<TouchInjectionScope.() -> Unit>({ swipeLeft() }, { swipeRight() })
        for (there in swipes) for (back in swipes) {
            rule.onRoot().performTouchInput(there)
            rule.onNode(card("L'imagier")).assertIsDisplayed()
            rule.onNode(arrow).assertDoesNotExist()
            rule.onRoot().performTouchInput(back)
            assertOnlyTheArrow()
        }
        rule.runOnIdle { assertEquals(List(4) { listOf("activités", "flèche") }.flatten(), log) }
    }

    /** Les deux signes du bas se touchent aussi, et le bouton « retour » d'Android ramène à la flèche verte. */
    @Test
    fun theSignsTurnThePageToo() {
        open(SchoolLevel.CP, atGames = false)
        rule.onNode(card("Toutes les activités")).assertHeightIsAtLeast(48.dp).performClick()
        rule.onNode(card("La boîte à jouets")).assertIsDisplayed()
        rule.onNode(card("Revenir à la flèche verte")).performClick()
        assertOnlyTheArrow()
    }

    /** Un petit doigt glisse d'un demi-centimètre en appuyant : c'est toujours un appui, et la page ne bouge pas. */
    @Test
    fun aClumsyTapOnTheArrowStillPlays() {
        open(SchoolLevel.CP, atGames = false)
        rule.onNode(arrow).performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(4.dp.toPx(), 1.dp.toPx())) }
            up()
        }
        rule.runOnIdle { assertEquals(listOf("jouer"), log) }
        assertOnlyTheArrow()
    }

    /** La flèche verte est ce qu'il y a de plus grand à toucher, sur tous les écrans. */
    @Test
    @Config(qualifiers = SMALL)
    fun theArrowIsHugeOnASmallPhone() = assertHugeArrow(Device.PHONE, 150.dp)

    @Test
    @Config(qualifiers = PHONE)
    fun theArrowIsHuge() = assertHugeArrow(Device.PHONE, 196.dp)

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun theArrowIsHugeWhenThePhoneLiesDown() = assertHugeArrow(Device.LANDSCAPE, 150.dp)

    private fun assertHugeArrow(device: Device, least: Dp) {
        open(SchoolLevel.CP, device, atGames = false)
        rule.onNode(arrow).assertIsDisplayed().assertWidthIsAtLeast(least).assertHeightIsAtLeast(least)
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
    fun theCardsStayBigWhenThePhoneLiesDown() = assertBigCards(Device.LANDSCAPE, 104.dp)

    private fun assertBigCards(device: Device, least: Dp) {
        open(SchoolLevel.CP, device)
        for ((name, _) in cards.filter { it.first != "Jouer avec les sons et les syllabes, à l'oreille" }) {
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

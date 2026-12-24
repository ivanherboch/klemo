package com.ivanherboch.klemo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.ChildSpace
import com.ivanherboch.klemo.feature.home.HomeActions
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaContent
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ParentTab
import com.ivanherboch.klemo.feature.parent.UpdateActions
import com.ivanherboch.klemo.ui.Outside
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** L'application rangée : quatre mondes à l'accueil, le reste derrière les lettres ; trois pages courtes pour les parents. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
class AccueilTest {
    @get:Rule
    val rule = createComposeRule()

    private val log = mutableListOf<String>()
    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L)

    /** Touche chaque carte dans l'ordre de lecture et rend ce qu'elle a ouvert. */
    private fun opened(level: SchoolLevel, space: ChildSpace, vararg doors: String): List<String> {
        rule.prepare(Device.PHONE) {
            ChildHomeScreen(
                state = ChildHomeState(loaded = true, activeProfile = lina, settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to level)), space = space, offlineFrenchAvailable = true),
                actions = HomeActions(
                    onOpenGame = { log += it.name },
                    onOpenLessons = { log += "leçon ${it.name}" },
                    onOpenAlphabet = { log += "abécédaire" },
                    onOpenSlate = { log += "ardoise" },
                    onSelectSpace = { log += "page ${it.name}" },
                ),
                outside = Outside(Moment.SPRING),
            )
        }
        for (door in doors) rule.onNodeWithContentDescription(door, substring = true).assertIsDisplayed().performClick()
        rule.waitForIdle()
        return log
    }

    @Test
    fun moyenneSection() =
        assertEquals(listOf("page LETTERS", "ardoise", "page NUMBERS", "page HOUSE"), opened(SchoolLevel.MOYENNE, ChildSpace.MENU, "Les lettres et les sons", "L'ardoise magique", "Les nombres et la boîte à jouets", "L'imagier"))

    @Test
    fun cpHasTheSameFourCards() {
        assertEquals(4, opened(SchoolLevel.CP, ChildSpace.MENU, "Les lettres et les sons", "L'ardoise magique", "Les nombres et la boîte à jouets", "L'imagier").size)
        for (hidden in listOf("Apprendre les syllabes", "Apprendre les mots", "L'abécédaire")) rule.onNodeWithContentDescription(hidden).assertDoesNotExist()
    }

    /** Une seule carte pour les deux : l'accueil garde ses quatre cartes, et la boîte à jouets s'y voit. */
    @Test
    fun behindTheNumbersIsTheToyBox() =
        assertEquals(listOf("NUMBERS", "TOYS"), opened(SchoolLevel.GRANDE, ChildSpace.NUMBERS, "Jouer avec les nombres et les formes", "La boîte à jouets"))

    /** Les quatre mêmes places que dans les autres classes : avant d'écrire, on joue avec ses mains, et la boîte à jouets tient la place de l'ardoise. */
    @Test
    fun petiteSectionHasTheToyBox() {
        assertEquals(listOf("page LETTERS", "TOYS", "NUMBERS", "page HOUSE"), opened(SchoolLevel.PETITE, ChildSpace.MENU, "Les lettres et les sons", "La boîte à jouets", "Jouer avec les nombres", "L'imagier"))
        rule.onNodeWithContentDescription("L'ardoise magique").assertDoesNotExist()
    }

    @Test
    fun behindTheLettersOfPetiteSection() {
        assertEquals(listOf("abécédaire", "EARS"), opened(SchoolLevel.PETITE, ChildSpace.LETTERS, "L'abécédaire", "syllabes à l'oreille"))
        rule.onNodeWithContentDescription("Apprendre les syllabes").assertDoesNotExist()
    }

    @Test
    fun behindTheLettersOfGrandeSection() {
        assertEquals(listOf("abécédaire", "EARS", "leçon SYLLABLES"), opened(SchoolLevel.GRANDE, ChildSpace.LETTERS, "L'abécédaire", "syllabes à l'oreille", "Apprendre les syllabes"))
        rule.onNodeWithContentDescription("Apprendre les mots").assertDoesNotExist()
    }

    /** Rien ne se perd au rangement : chaque jeu de la classe s'ouvre depuis l'accueil, une étagère, l'abécédaire ou l'imagier. */
    @Test
    fun everyGameOfAClassKeepsItsPlace() {
        val elsewhere = setOf(SessionMode.GUIDED, SessionMode.LETTERS, SessionMode.DISCOVER)
        val placed = setOf(SessionMode.EARS, SessionMode.SYLLABLES, SessionMode.WORDS, SessionMode.NUMBERS, SessionMode.WRITING, SessionMode.TOYS)
        assertEquals(SessionMode.entries.toSet(), elsewhere + placed)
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
        val state = ParentAreaState(profiles = listOf(lina), activeProfile = lina, settings = KlemoSettings(activeProfileId = 1L, updateAvailable = "99.0.0"), offlineFrenchAvailable = true)
        rule.prepare(Device.PHONE) {
            ParentAreaContent(state, ParentAreaActions(updates = UpdateActions(onCheck = { log += "recherche" })), ParentTab.CHILD, onTab = { log += it.name })
        }
        rule.onNodeWithText("Voix française absente").assertDoesNotExist()
        rule.onNodeWithText("Voir la mise à jour").performClick()
        rule.waitForIdle()
        assertEquals(listOf("SETTINGS", "recherche"), log)
    }
}

package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.GameTrace
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.adviceFor
import com.ivanherboch.klemo.content.guide
import com.ivanherboch.klemo.content.reportOf
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.CustomProgramme
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaContent
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ParentTab
import com.ivanherboch.klemo.feature.parent.SkillDetails
import com.ivanherboch.klemo.feature.parent.SoundProgress
import com.ivanherboch.klemo.feature.parent.bilanText
import com.ivanherboch.klemo.feature.parent.homeIdeas
import com.ivanherboch.klemo.feature.parent.shown
import com.ivanherboch.klemo.ui.tied
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Le tableau de bord des parents et la fiche d'une compétence. */
@RunWith(AndroidJUnit4::class)
class CockpitScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    private val day = SpacedReview.DAY_MS
    private val now = 1_771_431_180_000L
    private val level = SchoolLevel.MOYENNE
    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L)
    private val sacha = ChildProfile(2L, "Sacha", "avatar_lapin", 1000L)
    private val a = Outcome.ALONE
    private val h = Outcome.HELPED
    private val s = Outcome.SHOWN

    private fun acquired(skill: Skill, ago: Long, stage: Int = 2) =
        SkillState(skill, Difficulty.HARD, 3, 0, now - 2 * day, List(8) { a }, successDays = 4, lastSuccessDay = SpacedReview.dayOf(now - 2 * day, ZoneId.of("Europe/Paris")), acquiredAt = now - ago * day, reviewStage = stage)

    private fun growing(skill: Skill, days: Int, difficulty: Difficulty, vararg recent: Outcome, ago: Long = 1) =
        SkillState(skill, difficulty, 1, 0, now - ago * day, recent.toList(), successDays = days, lastSuccessDay = 1L)

    private fun weak(skill: Skill, vararg recent: Outcome) = SkillState(skill, Difficulty.EASY, 0, 0, now - day, recent.toList())

    private val states = listOf(
        acquired(Skill.VOCABULARY, 24), acquired(Skill.COLORS, 1, stage = 1), acquired(Skill.SHAPE, 4), acquired(Skill.BODY, 12), acquired(Skill.LENGTH, 40, stage = 3),
        acquired(Skill.COUNT_SYLLABLES, 35, stage = 3), acquired(Skill.ANIMALS, 50, stage = 4),
        growing(Skill.QUANTITY, 2, Difficulty.HARD, a, a, h, a, a), growing(Skill.LETTER, 1, Difficulty.NORMAL, a, h, a), growing(Skill.FIRST_SOUND, 0, Difficulty.NORMAL, h),
        growing(Skill.TIME, 3, Difficulty.HARD, a, h, a, a, ago = 6), growing(Skill.PLACE, 1, Difficulty.NORMAL, a, a, ago = 9), growing(Skill.THINGS, 1, Difficulty.NORMAL, a),
        growing(Skill.DIGIT, 1, Difficulty.NORMAL, a, h, h, a, s, a, h, a), growing(Skill.EMOTIONS, 1, Difficulty.NORMAL, a, a),
        weak(Skill.COMPARE, h, s, s), weak(Skill.PATTERN, s, h, h, s),
        SkillState(Skill.TRACE_LETTER, lastPlayedAt = now - day), SkillState(Skill.COUNTING, lastPlayedAt = now - 3 * day),
    )

    private fun game(skill: Skill, outcome: Outcome?, item: String?, mistaken: String? = null, ago: Long, seconds: Int = 45) = GameTrace(level, skill, now - ago * day, seconds, outcome, item, mistaken)

    private val journal = listOf(
        game(Skill.DIGIT, h, "6", "9", 5), game(Skill.DIGIT, s, "9", "6", 3), game(Skill.DIGIT, h, "6", "9", 1), game(Skill.DIGIT, a, "3", ago = 4), game(Skill.DIGIT, a, "3", ago = 2),
        game(Skill.DIGIT, a, "1", ago = 4), game(Skill.DIGIT, a, "1", ago = 1), game(Skill.DIGIT, a, "5", ago = 3), game(Skill.DIGIT, a, "5", ago = 1),
    ) + listOf(6L to 14, 5L to 9, 3L to 17, 1L to 12, 0L to 8).flatMap { (ago, games) -> List(games) { game(Skill.QUANTITY, if (it % 4 == 3) h else a, null, ago = ago) } } +
        // Deux lettres qui se mélangeaient, et qui ne se mélangent plus.
        listOf(24 to h, 21 to h, 12 to a, 10 to a, 8 to a).flatMap { (ago, outcome) -> listOf("M" to "N", "N" to "M").map { (right, other) -> game(Skill.LETTER, outcome, right, other.takeIf { outcome == h }, ago.toLong()) } } +
        // Ce matin, vers neuf heures.
        List(6) { GameTrace(level, Skill.SHAPE, now - 8 * day / 24 + it * 60_000L, 45, a) }

    private fun settings(chosen: Set<Skill>) = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to level), programmes = if (chosen.isEmpty()) emptyMap() else mapOf(1L to CustomProgramme(chosen, active = true)))

    private fun state(states: List<SkillState>, chosen: Set<Skill> = emptySet(), profiles: List<ChildProfile> = listOf(lina)) = ParentAreaState(
        profiles = profiles, activeProfile = lina, settings = settings(chosen), advice = adviceFor(level, states, chosen),
        sounds = if (states.isEmpty()) SoundProgress() else SoundProgress(known = listOf("A", "I", "L"), learning = listOf("N"), due = listOf("L")), wordsReadCount = if (states.isEmpty()) 0 else 14,
    )

    private fun report(states: List<SkillState>, games: List<GameTrace> = journal, chosen: Set<Skill> = emptySet()): ChildReport =
        reportOf(level, states.associateBy { it.skill }, games, chosen, now, ZoneId.of("Europe/Paris"), lifted = if (games.isEmpty()) emptyList() else listOf(now - 3 * day, now - day / 6))

    private fun cockpit(name: String, device: Device, fontScale: Float = 1f, state: ParentAreaState = state(states), report: ChildReport = report(states)) = rule.shoot(name, device) {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) { ParentAreaContent(state, ParentAreaActions(), ParentTab.CHILD, report = report) }
    }

    /** Toute la page d'un coup : les fenêtres sont très hautes pour qu'on la voie jusqu'en bas. */
    @Test @Config(qualifiers = "w360dp-h4600dp-xhdpi")
    fun wholePhone() = cockpit("cockpit_phone", Device.PHONE)

    @Test @Config(qualifiers = SMALL)
    fun firstScreenSmall() = cockpit("cockpit_small", Device.PHONE)

    @Test @Config(qualifiers = "w360dp-h8000dp-hdpi")
    fun largeFontPhone() = cockpit("cockpit_large_phone", Device.PHONE, fontScale = 1.5f)

    @Test @Config(qualifiers = "w1400dp-h2300dp-land-hdpi")
    fun twoColumnsTablet() = cockpit("cockpit_tab_s11_land", Device.TABLET, state = state(states, profiles = listOf(lina, sacha)))

    @Test @Config(qualifiers = "w876dp-h4000dp-port-hdpi")
    fun wholeTabletPort() = cockpit("cockpit_tab_s11_port", Device.TABLET_PORT)

    @Test @Config(qualifiers = "w360dp-h2300dp-xhdpi")
    fun beforeTheFirstGame() = cockpit("cockpit_empty_phone", Device.PHONE, state = state(emptyList()), report = report(emptyList(), emptyList()))

    private fun details(name: String, skill: Skill, chosen: Set<Skill> = emptySet(), fontScale: Float = 1f) = rule.shoot(name, Device.PHONE) {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            Column(Modifier.padding(16.dp)) { SkillDetails(skill, report(states, chosen = chosen), chosen, replaces = chosen.isNotEmpty(), {}, {}) }
        }
    }

    @Test @Config(qualifiers = PHONE)
    fun mixedUpDigits() = details("skill_growing_phone", Skill.DIGIT)

    @Test @Config(qualifiers = "w360dp-h1700dp-xhdpi")
    fun mixedUpDigitsLargeFont() = details("skill_growing_large_phone", Skill.DIGIT, fontScale = 1.5f)

    @Test @Config(qualifiers = PHONE)
    fun whatResists() = details("skill_weak_phone", Skill.COMPARE)

    @Test @Config(qualifiers = PHONE)
    fun whatIsAcquired() = details("skill_acquired_phone", Skill.SHAPE)

    @Test @Config(qualifiers = PHONE)
    fun whatIsChosen() = details("skill_chosen_phone", Skill.COMPARE, chosen = setOf(Skill.COMPARE))

    @Test @Config(qualifiers = PHONE)
    fun aGesture() = details("skill_gesture_phone", Skill.TRACE_LETTER)

    @Test @Config(qualifiers = PHONE)
    fun neverPlayed() = details("skill_fresh_phone", Skill.SORT_SIZE)

    /** Un domaine déplié : le cap de la classe, puis ce que chaque compétence veut dire. */
    @Test @Config(qualifiers = PHONE)
    fun aDomainIsExplained() {
        rule.prepare(Device.PHONE) { ParentAreaContent(state(states), ParentAreaActions(), ParentTab.CHILD, report = report(states)) }
        rule.onNode(hasText(Skill.COMPARE.domain.label) and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText("D'ici la fin de la moyenne section : savoir que 5".tied(), substring = true)).assertExists()
        rule.onNode(hasText(Skill.COMPARE.guide.aim.tied(), substring = true) and hasText("À renforcer", substring = true)).performScrollTo()
        rule.waitForIdle()
        rule.capture("cockpit_domain_phone")
    }

    /** Le bilan part en texte, la fiche du ministère s'ouvre, et rien d'autre ne se déclenche. */
    @Test @Config(qualifiers = PHONE)
    fun theReportIsSharedInOneTap() {
        val log = mutableListOf<String>()
        val actions = ParentAreaActions(onShareReport = { log += it }, onReadSchoolGuide = { log += "fiche" })
        rule.prepare(Device.PHONE) { ParentAreaContent(state(states), actions, ParentTab.CHILD, report = report(states)) }
        rule.onNode(hasText("Envoyer le bilan") and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText("Lire la fiche du ministère") and hasClickAction()).performScrollTo().performClick()
        rule.runOnIdle { assertEquals(listOf(bilanText("Lina", report(states)), "fiche"), log) }
    }

    /** En petite section, on apprend le nom des lettres : le bloc ne parle pas de sons, et chaque lettre a sa case (« AGBILMOR » se lisait comme un mot). */
    @Test @Config(qualifiers = PHONE)
    fun eachLetterInItsBox() {
        val youngest = state(states).copy(
            settings = settings(emptySet()).copy(schoolLevels = mapOf(1L to SchoolLevel.PETITE)),
            sounds = SoundProgress(known = listOf("A", "B", "G"), learning = listOf("I", "L", "M", "O", "R"), due = listOf("G")),
        )
        rule.prepare(Device.PHONE) { ParentAreaContent(youngest, ParentAreaActions(), ParentTab.CHILD, report = report(states)) }
        rule.onNode(hasText("Lettres et sons")).assertDoesNotExist()
        rule.onNode(hasText("Lettres") and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText("une par une", substring = true)).performScrollTo().assertExists()
        rule.onNode(hasText("Une lettre est acquise", substring = true)).performScrollTo()
        rule.waitForIdle()
        rule.capture("cockpit_letters_ps_phone")
        val boxes = listOf("I", "L", "M", "O", "R").map { rule.onNode(hasText(it)).fetchSemanticsNode().boundsInRoot }.groupBy { it.top }.values
        for (row in boxes) for ((left, right) in row.zipWithNext()) assertTrue("deux lettres se touchent", right.left - left.right >= 12f)
    }

    /** Quand les parents ont choisi des leçons, revenir à toute la classe est à un appui, là où cela se voit. */
    @Test @Config(qualifiers = PHONE)
    fun theWholeClassIsOneTapAway() {
        val log = mutableListOf<Boolean>()
        val chosen = setOf(Skill.COMPARE, Skill.DIGIT)
        rule.prepare(Device.PHONE) { ParentAreaContent(state(states, chosen), ParentAreaActions(onSetProgrammeActive = { log += it }), ParentTab.CHILD, report = report(states, chosen = chosen)) }
        rule.onNode(hasText("Reprendre toute la classe") and hasClickAction()).performScrollTo()
        rule.waitForIdle()
        rule.capture("cockpit_chosen_phone")
        rule.onNode(hasText("Reprendre toute la classe") and hasClickAction()).performClick()
        rule.runOnIdle { assertEquals(listOf(false), log) }
    }

    /** Le choix de l'enfant, son prénom et sa classe sont là sur les trois pages. */
    @Test @Config(qualifiers = PHONE)
    fun theChildIsChosenOnEveryPage() {
        var tab by mutableStateOf(ParentTab.CHILD)
        val log = mutableListOf<Long>()
        val family = state(states, profiles = listOf(lina, sacha))
        rule.prepare(Device.PHONE) { ParentAreaContent(family, ParentAreaActions(onSelectProfile = { log += it }), tab, report = report(states)) }
        for (page in ParentTab.entries) {
            tab = page
            rule.onNode(hasText("Lina, moyenne section")).assertIsDisplayed()
            rule.onNode(hasText("Sacha") and isSelectable()).assertIsDisplayed().performClick()
        }
        rule.runOnIdle { assertEquals(List(3) { 2L }, log) }
    }

    @Test @Config(qualifiers = PHONE)
    fun anotherHomeIdeaIsOneTapAway() {
        val report = report(states)
        rule.prepare(Device.PHONE) { ParentAreaContent(state(states), ParentAreaActions(), ParentTab.CHILD, report = report) }
        val (first, second) = List(2) { report.homeIdeas.shown(it).first().text.tied() }
        rule.onNode(hasText(first, substring = true)).assertExists()
        rule.onNode(hasText("Une autre idée") and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText(second, substring = true)).assertExists()
    }

    /** Un domaine se déplie, une compétence s'ouvre, et la leçon se choisit : trois appuis, sans quitter la page. */
    @Test @Config(qualifiers = PHONE)
    fun fromTheDomainToTheLesson() {
        val followed = mutableListOf<Advice>()
        rule.prepare(Device.PHONE) { ParentAreaContent(state(states), ParentAreaActions(onFollowAdvice = { followed += it }), ParentTab.CHILD, report = report(states)) }
        rule.onNode(hasText(Skill.COMPARE.domain.label) and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText(Skill.DIGIT.label) and hasClickAction()).performScrollTo().performClick()
        rule.waitForIdle()
        rule.capture("skill_sheet_phone")
        rule.onNode(hasText("6 et 9 : 3 fois")).assertExists("ce qu'il confond se lit sans rien déplier")
        rule.onNode(hasText("Le détail de ses jeux") and hasClickAction()).performScrollTo().performClick()
        rule.waitForIdle()
        rule.capture("skill_sheet_details_phone")
        rule.onNode(hasText("Travailler cette leçon") and hasClickAction()).performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf<Advice>(Advice.Focus(listOf(Skill.DIGIT))), followed)
        rule.onNode(hasText("Travailler cette leçon")).assertDoesNotExist()
    }
}

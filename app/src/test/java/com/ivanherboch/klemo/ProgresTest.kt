package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Change
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Domain
import com.ivanherboch.klemo.content.GameTrace
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Position
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Step
import com.ivanherboch.klemo.content.reportOf
import com.ivanherboch.klemo.feature.parent.memory
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ce qui montre aux parents qu'un enfant avance : les étapes, la position dans un domaine, ce qui a changé, ce qui est retenu. */
class ProgresTest {
    private val day = SpacedReview.DAY_MS
    private val paris = ZoneId.of("Europe/Paris")
    private val now = 1_771_431_180_000L
    private val young = SchoolLevel.MOYENNE
    private val a = Outcome.ALONE
    private val h = Outcome.HELPED
    private val s = Outcome.SHOWN

    private fun report(states: List<SkillState>, games: List<GameTrace> = emptyList()): ChildReport = reportOf(young, states.associateBy { it.skill }, games, emptySet(), now, paris)

    private fun state(skill: Skill, difficulty: Difficulty = Difficulty.NORMAL, vararg recent: Outcome) = SkillState(skill, difficulty, lastPlayedAt = now - day, recent = recent.toList())

    private fun acquired(skill: Skill, ago: Long, checked: Long? = null) = SkillState(
        skill, Difficulty.HARD, 3, 0, now, List(8) { a }, successDays = 4,
        lastSuccessDay = SpacedReview.dayOf(now - (checked ?: ago) * day, paris), acquiredAt = now - ago * day, reviewStage = 1,
    )

    /** Des étapes que l'enfant a vraiment franchies : le vrai calcul de l'acquisition les remplit une à une, dans l'ordre. */
    @Test
    fun theStepsFillUpOneByOne() {
        var state = SkillState(Skill.DIGIT)
        val seen = mutableListOf<Set<Step>>()
        for (date in 0L..14L) for (hour in 0L..2L) {
            state = state.after(a, now + date * day + hour * 60_000L, paris)
            val steps = reportOf(young, mapOf(Skill.DIGIT to state), emptyList(), emptySet(), now + date * day, paris).skills.first { it.skill == Skill.DIGIT }.steps
            if (seen.lastOrNull() != steps) seen += steps
        }
        assertEquals(Step.entries.size, seen.last().size)
        assertTrue("$seen", seen.zipWithNext().all { (before, after) -> after.containsAll(before) })
        assertEquals("commencer, ce n'est pas réussir", setOf(Step.DISCOVERED), seen.first())
        fun steps(state: SkillState) = report(listOf(state)).skills.first { it.skill == state.skill }.steps
        assertEquals("un geste ne se juge pas", emptySet<Step>(), steps(state(Skill.TRACE_LETTER)))
        fun missed(vararg outcomes: Outcome) = steps(outcomes.fold(state) { missed, outcome -> missed.after(outcome, now + 20 * day, paris) })
        assertEquals("une étourderie n'efface rien", Step.entries.toSet(), missed(h))
        assertEquals("deux de suite : à vérifier de nouveau", Step.entries.toSet() - Step.REMEMBERED, missed(h, h))
        assertEquals("il a fallu simplifier : tout est à refaire", setOf(Step.DISCOVERED), missed(h, h, s, h))
    }

    @Test
    fun aDomainIsJudgedOnWhatWasWorkedOn() {
        fun position(vararg states: SkillState) = report(states.toList()).domains.first { it.domain == Domain.NUMBERS }.position
        val (one, two, three) = report(emptyList()).judged.map { it.skill }.filter { it.domain == Domain.NUMBERS }
        assertNull("rien", position())
        assertNull("une seule compétence ne dit rien d'un domaine", position(acquired(one, 5)))
        assertNull("trop peu de jeux", position(acquired(one, 5), state(two, recent = arrayOf(a, a))))
        assertEquals(Position.OFTEN, position(acquired(one, 5), state(two, recent = arrayOf(a, h, a, a))))
        assertEquals("presque tout réussit, mais une compétence résiste", Position.ON_THE_WAY, position(acquired(one, 5), acquired(two, 5), state(three, Difficulty.EASY, h, h, s)))
        assertEquals(Position.ON_THE_WAY, position(state(one, recent = arrayOf(a, h, h)), state(two, recent = arrayOf(a, h, a, a))))
        assertEquals(Position.NOT_YET, position(state(one, Difficulty.EASY, h, h, s), state(two, Difficulty.EASY, h, s, s)))
    }

    // ---- Ce qui a changé ----

    private fun game(ago: Number, outcome: Outcome, item: String? = null, mistaken: String? = null, skill: Skill = Skill.DIGIT) = GameTrace(young, skill, now - (ago.toDouble() * day).toLong(), 30, outcome, item, mistaken)

    private fun change(vararg games: GameTrace, state: SkillState = state(Skill.DIGIT, recent = arrayOf(a, a, a))) = report(listOf(state), games.toList()).changes.singleOrNull()

    @Test
    fun whatNoLongerGetsMixedUp() {
        val mixed = arrayOf(game(20, h, "6", "9"), game(18, h, "9", "6"))
        val sure = arrayOf(game(9, a, "6"), game(8, a, "6"), game(7, a, "6"), game(9, a, "9"), game(6, a, "9"), game(5, a, "9"))
        assertEquals(Change.Untangled(Skill.DIGIT, "6", "9", now - 5 * day), change(*mixed, *sure))
        assertNull("le 9 manque encore", change(*mixed, *sure.copyOf(4).requireNoNulls()))
        assertNull("une nouvelle erreur, et ce n'est plus vrai", change(*mixed, *sure, game(1, h, "9", "6"), game(1, h, "6", "9")))
    }

    /** Trois réussites le même jour peuvent n'être qu'un bon moment ; une seule erreur, un doigt qui glisse. */
    @Test
    fun whatIsNowKnownWithoutHelp() {
        val learned = change(game(9, h, "7"), game(8, s, "7"), game(4, a, "7"), game(3, a, "7"), game(2, a, "7"))
        assertEquals(Change.Recognised(Skill.DIGIT, listOf("7"), now - 2 * day), learned)
        assertNull("le même jour", change(game(9, h, "7"), game(8, s, "7"), game(2.02, a, "7"), game(2.01, a, "7"), game(2, a, "7")))
        assertNull("une seule erreur", change(game(9, h, "7"), game(4, a, "7"), game(3, a, "7"), game(2, a, "7")))
        assertNull("c'était il y a plus d'un mois", change(game(59, h, "7"), game(58, s, "7"), game(44, a, "7"), game(43, a, "7"), game(42, a, "7")))
    }

    @Test
    fun whatNeedsLessHelp() {
        val better = arrayOf(h, s, a, h, a, a, h, a).mapIndexed { index, outcome -> game(20 - index, outcome) }.toTypedArray()
        assertEquals(Change.Unaided(Skill.DIGIT, before = 1, now = 3, now - 13 * day), change(*better))
        assertNull("avec des jeux simplifiés, ce n'est pas comparable", change(*better, state = state(Skill.DIGIT, Difficulty.EASY, a, a, h, a)))
        assertNull("trop peu de jeux", change(*better.copyOf(7).requireNoNulls()))
        assertNull("toujours pareil", change(*Array(8) { game(20 - it, if (it % 2 == 0) a else h) }))
    }

    /** L'acquis passe avant le reste, une compétence ne se cite qu'une fois, et le plus récent vient en tête. */
    @Test
    fun changesAreSortedAndNeverRepeated() {
        val games = listOf(game(9, h, "7"), game(8, s, "7"), game(4, a, "7"), game(3, a, "7"), game(2, a, "7"))
        val changes = report(listOf(acquired(Skill.DIGIT, 3), acquired(Skill.SHAPE, 1), acquired(Skill.COLORS, 45)), games).changes
        assertEquals(listOf(Change.Acquired(Skill.SHAPE, now - day), Change.Acquired(Skill.DIGIT, now - 3 * day)), changes)
        assertEquals("une date mal réglée", emptyList<Change>(), report(listOf(acquired(Skill.SHAPE, -2))).changes)
    }

    // ---- Dans la durée ----

    @Test
    fun weeksAddUp() {
        val report = report(listOf(acquired(Skill.SHAPE, 0), acquired(Skill.DIGIT, 7), acquired(Skill.COLORS, 8), acquired(Skill.BODY, 200), state(Skill.COMPARE, recent = arrayOf(a))))
        assertEquals(listOf(1, 1, 1, 1, 1, 1, 3, 4), report.acquiredByWeek)
        assertEquals("une semaine vide montre le départ", listOf(0, 1, 2), report(listOf(acquired(Skill.SHAPE, 0), acquired(Skill.DIGIT, 9))).acquiredByWeek)
        assertEquals("une barre isolée ne dit rien", emptyList<Int>(), report(listOf(acquired(Skill.SHAPE, 6))).acquiredByWeek)
    }

    @Test
    fun whatIsRememberedIsCountedApart() {
        assertNull("rien n'a eu le temps de s'oublier", report(listOf(acquired(Skill.SHAPE, 3))).memory)
        assertNull("pas encore vérifié", report(listOf(acquired(Skill.SHAPE, 9))).memory)
        assertEquals("La compétence acquise il y a plus d'une semaine est toujours sue.", report(listOf(acquired(Skill.SHAPE, 20, checked = 12), acquired(Skill.DIGIT, 2))).memory)
        val some = report(listOf(acquired(Skill.SHAPE, 20, checked = 12), acquired(Skill.DIGIT, 9), acquired(Skill.COLORS, 30, checked = 2)))
        assertEquals("2 des 3 compétences acquises il y a plus d'une semaine sont toujours sues. Klémo vérifie les autres peu à peu.", some.memory)
    }
}

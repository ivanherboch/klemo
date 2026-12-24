package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Ease
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.adviceFor
import com.ivanherboch.klemo.content.practises
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.data.skillsFor
import com.ivanherboch.klemo.data.toProgress
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val NOW = 1_700_000_000_000L

/** Ce que l'enfant réussit très bien, ce qui résiste, le conseil aux parents, et la place faite à ce qui n'a jamais été travaillé. */
class SuiviTest {
    private fun played(skill: Skill, vararg outcomes: Outcome) = outcomes.fold(SkillState(skill)) { state, outcome -> state.after(outcome, NOW) }

    private fun strong(skill: Skill) = played(skill, *Array(12) { Outcome.ALONE }).also { assertEquals("$skill", Ease.STRONG, it.ease) }

    private fun weak(skill: Skill) = played(skill, Outcome.SHOWN, Outcome.SHOWN, Outcome.SHOWN).also { assertEquals("$skill", Ease.WEAK, it.ease) }

    private fun SchoolLevel.judged() = skills.filterNot { it.isGesture }

    @Test
    fun oneMistakeIsNotAWeakness() {
        assertEquals(Ease.GROWING, played(Skill.COLORS, Outcome.ALONE).ease)
        assertEquals(Ease.GROWING, played(Skill.COLORS, Outcome.ALONE, Outcome.HELPED, Outcome.ALONE).ease)
        assertEquals(Ease.WEAK, weak(Skill.COLORS).ease)
        // De nouvelles réussites effacent les anciennes difficultés.
        assertEquals(Ease.STRONG, (1..12).fold(weak(Skill.COLORS)) { state, _ -> state.after(Outcome.ALONE, NOW) }.ease)
    }

    @Test
    fun recentGamesAreKeptShortAndSurviveStorage() {
        val state = played(Skill.SHAPE, *Array(20) { if (it % 3 == 0) Outcome.HELPED else Outcome.ALONE }, Outcome.SHOWN)
        assertEquals(SkillState.MEMORY, state.recent.size)
        assertEquals(Outcome.SHOWN, state.recent.last())
        assertEquals(mapOf(Skill.SHAPE to state), listOf(state.toProgress(1L, SchoolLevel.MOYENNE)).skillsFor(SchoolLevel.MOYENNE))
    }

    @Test
    fun whatResistsIsAdvisedButNothingElse() {
        val level = SchoolLevel.MOYENNE
        assertNull(adviceFor(level, emptyList()))
        assertNull(adviceFor(level, listOf(strong(Skill.COLORS), played(Skill.SHAPE, Outcome.ALONE))))
        assertEquals(Advice.Focus(listOf(Skill.SHAPE)), adviceFor(level, listOf(strong(Skill.COLORS), weak(Skill.SHAPE))))
        // Un programme de quelques leçons se tient ; de dix, non.
        val many = level.judged().take(5)
        val focus = adviceFor(level, many.take(4).map(::weak) + level.judged().drop(5).take(6).map(::strong)) as Advice.Focus
        assertEquals(4, focus.skills.size)
    }

    @Test
    fun aClassAlmostAllDoneSuggestsTheNextOne() {
        val level = SchoolLevel.MOYENNE
        val half = level.judged().let { it.take((it.size + 1) / 2) }
        assertEquals(Advice.GoUp(SchoolLevel.GRANDE), adviceFor(level, half.map(::strong)))
        assertNull("il n'a pas encore vu la moitié de la classe", adviceFor(level, half.dropLast(2).map(::strong)))
        val struggling = half.drop(2).map(::strong) + half.take(2).map(::weak)
        assertTrue(adviceFor(level, struggling) is Advice.Focus)
        assertNull("après le CP, Klémo n'a pas d'autre classe", adviceFor(SchoolLevel.CP, SchoolLevel.CP.judged().map(::strong)))
    }

    @Test
    fun aClassTooHardSuggestsThePreviousOne() {
        val weak = { level: SchoolLevel -> level.judged().take(6).map(::weak) }
        assertEquals(Advice.GoDown(SchoolLevel.MOYENNE), adviceFor(SchoolLevel.GRANDE, weak(SchoolLevel.GRANDE)))
        assertTrue("avant la petite section, il n'y a rien", adviceFor(SchoolLevel.PETITE, weak(SchoolLevel.PETITE)) is Advice.Focus)
    }

    @Test
    fun chosenLessonsEndWhenTheyAreEasy() {
        val level = SchoolLevel.MOYENNE
        val chosen = setOf(Skill.COLORS, Skill.SHAPE)
        assertNull("les parents ont déjà choisi : pas d'autre conseil", adviceFor(level, listOf(weak(Skill.COLORS)), chosen))
        assertNull(adviceFor(level, listOf(strong(Skill.COLORS)), chosen))
        assertEquals(Advice.FullProgramme, adviceFor(level, chosen.map(::strong), chosen))
    }

    /** À chaque séance guidée, quelque chose de jamais travaillé, tant qu'il en reste. */
    @Test
    fun guidedSessionsAlwaysBringSomethingNew() {
        for (level in SchoolLevel.entries) repeat(12) { round ->
            val rng = Random(round)
            val met = level.skills.shuffled(rng).take(level.skills.size / 2)
            val book = SkillBook(met.associateWith { played(it, Outcome.ALONE, Outcome.ALONE) }, NOW)
            val session = guided(level, book, rng)
            assertTrue("$level, essai $round", session.any { it.practises !in met.toSet() })
        }
    }

    /** Quand beaucoup de choses résistent, on n'en ajoute pas : on reprend d'abord. */
    @Test
    fun anOverloadedChildReviewsFirst() {
        val level = SchoolLevel.MOYENNE
        val hard = level.judged().take(5)
        val book = SkillBook(hard.associateWith(::weak), NOW + SpacedReview.DAY_MS)
        assertTrue(book.isOverloaded)
        repeat(12) { round ->
            val session = guided(level, book, Random(round))
            assertTrue("essai $round", session.any { it.practises in hard })
        }
    }

    private fun guided(level: SchoolLevel, book: SkillBook, rng: Random): List<Exercise> = StepGenerator.buildSession(
        step = 1,
        mode = SessionMode.GUIDED,
        sessionMinutes = 5,
        graphemeStates = emptyMap(),
        nowMs = NOW,
        level = level,
        firstName = "Lina",
        skills = book,
        rng = rng,
    )

    @Test
    fun difficultyStillRulesTheGames() {
        // Le suivi s'ajoute au réglage automatique des jeux, il ne le remplace pas.
        assertEquals(Difficulty.EASY, weak(Skill.COLORS).difficulty)
        assertEquals(Difficulty.HARD, strong(Skill.COLORS).difficulty)
    }
}

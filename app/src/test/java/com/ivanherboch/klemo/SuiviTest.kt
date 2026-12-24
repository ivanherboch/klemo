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
import com.ivanherboch.klemo.content.buildsOn
import com.ivanherboch.klemo.content.practises
import com.ivanherboch.klemo.content.skill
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

    /** Trois jeux réussis du premier coup, trois jours de suite. */
    private fun mastered(from: SkillState) = (0 until 9).fold(from) { state, game -> state.after(Outcome.ALONE, NOW + (game / 3 - 2) * SpacedReview.DAY_MS) }

    private fun strong(skill: Skill) = mastered(SkillState(skill)).also { assertEquals("$skill", Ease.STRONG, it.ease) }

    private fun weak(skill: Skill) = played(skill, Outcome.SHOWN, Outcome.SHOWN, Outcome.SHOWN).also { assertEquals("$skill", Ease.WEAK, it.ease) }

    private fun SchoolLevel.judged() = skills.filterNot { it.isGesture }

    @Test
    fun oneMistakeIsNotAWeakness() {
        assertEquals(Ease.GROWING, played(Skill.COLORS, Outcome.ALONE).ease)
        assertEquals(Ease.GROWING, played(Skill.COLORS, Outcome.ALONE, Outcome.HELPED, Outcome.ALONE).ease)
        assertEquals(Ease.WEAK, weak(Skill.COLORS).ease)
        // De nouvelles réussites effacent les anciennes difficultés.
        assertEquals(Ease.STRONG, mastered(weak(Skill.COLORS)).ease)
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
        assertTrue("quatre leçons, bases comprises", focus.bases.isEmpty())
    }

    /** Ce qui résiste se travaille avec ce qu'il y a dessous, tant que ce n'est pas acquis. */
    @Test
    fun theStepBelowComesAlong() {
        val level = SchoolLevel.MOYENNE
        assertEquals(Skill.QUANTITY, Skill.COMPARE.buildsOn)
        assertEquals(Advice.Focus(listOf(Skill.COMPARE), listOf(Skill.QUANTITY)), adviceFor(level, listOf(weak(Skill.COMPARE), played(Skill.QUANTITY, Outcome.ALONE))))
        assertEquals("déjà acquise, elle n'est pas à refaire", Advice.Focus(listOf(Skill.COMPARE)), adviceFor(level, listOf(weak(Skill.COMPARE), strong(Skill.QUANTITY))))
        assertEquals("elle résiste aussi : une seule fois", Advice.Focus(listOf(Skill.QUANTITY, Skill.COMPARE)), adviceFor(level, listOf(weak(Skill.COMPARE), weak(Skill.QUANTITY))))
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

    /** Trois jours pour chaque savoir-faire, mais pas l'année entière pour la classe : à qui réussit tout, Klémo conseille la suivante en deux mois au plus, pour une classe de quatre-vingt-dix savoir-faire. */
    @Test
    fun aChildWhoManagesEverythingIsNotHeldBack() {
        val waits = listOf(SchoolLevel.PETITE, SchoolLevel.MOYENNE, SchoolLevel.GRANDE).associateWith { level ->
            val states = mutableMapOf<Skill, SkillState>()
            val rng = Random(1)
            (1..90).firstOrNull { day ->
                val now = NOW + day * SpacedReview.DAY_MS
                repeat(2) {
                    for (ex in guided(level, SkillBook(states, now), rng, now)) {
                        val state = states[ex.practises] ?: SkillState(ex.practises)
                        if (ex.practises.isGesture) states[ex.practises] = state.practised(now) else if (ex.skill != null) states[ex.practises] = state.after(Outcome.ALONE, now)
                    }
                }
                adviceFor(level, states.values) is Advice.GoUp
            }
        }
        assertTrue("Jours avant le conseil : $waits", waits.values.all { it != null && it <= 62 })
    }

    private fun guided(level: SchoolLevel, book: SkillBook, rng: Random, nowMs: Long = NOW): List<Exercise> = StepGenerator.buildSession(
        step = 1,
        mode = SessionMode.GUIDED,
        sessionMinutes = 5,
        graphemeStates = emptyMap(),
        nowMs = nowMs,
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

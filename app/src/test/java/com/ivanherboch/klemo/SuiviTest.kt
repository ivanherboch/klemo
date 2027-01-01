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
import com.ivanherboch.klemo.content.familiar
import com.ivanherboch.klemo.content.hasRoom
import com.ivanherboch.klemo.content.mostOpen
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.data.acquiredBefore
import com.ivanherboch.klemo.data.skillsFor
import com.ivanherboch.klemo.data.toProgress
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val NOW = 1_700_000_000_000L

/** Ce que l'enfant réussit très bien, ce qui résiste, le conseil aux parents, et la place faite à ce qui n'a jamais été travaillé. */
class SuiviTest {
    private fun played(skill: Skill, vararg outcomes: Outcome) = outcomes.fold(SkillState(skill)) { state, outcome -> state.after(outcome, NOW) }

    /** Trois jeux réussis du premier coup, trois jours de suite. */
    private fun mastered(from: SkillState) = (0 until 9).fold(from) { state, game -> state.after(Outcome.ALONE, NOW + (game / 3 - 2) * SpacedReview.DAY_MS) }

    /** Acquis, puis encore réussi du premier coup une semaine plus tard ; un geste, lui, se pratique. */
    private fun solid(skill: Skill) = if (skill.isGesture) SkillState(skill).practised(NOW) else strong(skill).after(Outcome.ALONE, NOW + 7 * SpacedReview.DAY_MS)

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

    /** Un professeur ne fait sauter une classe que si tout y est su, et l'est encore après une semaine. */
    @Test
    fun theNextClassWaitsUntilEverythingIsSolid() {
        val level = SchoolLevel.MOYENNE
        val all = level.skills.map(::solid)
        assertEquals(Advice.GoUp(SchoolLevel.GRANDE), adviceFor(level, all))
        for (skill in level.skills) assertNull("il manque $skill", adviceFor(level, all.filter { it.skill != skill }))

        fun with(state: SkillState) = adviceFor(level, all.filter { it.skill != state.skill } + state)
        assertNull("acquis, mais pas encore revu", with(strong(Skill.COLORS)))
        assertNull("revu trop tôt", with(strong(Skill.COLORS).after(Outcome.ALONE, NOW + 6 * SpacedReview.DAY_MS)))
        val slipped = solid(Skill.COLORS).after(Outcome.HELPED, NOW + 14 * SpacedReview.DAY_MS)
        assertEquals("une étourderie : il y en a toujours une quelque part", Advice.GoUp(SchoolLevel.GRANDE), with(slipped))
        val twice = slipped.after(Outcome.HELPED, NOW + 15 * SpacedReview.DAY_MS)
        assertNull("deux de suite : à vérifier d'abord", with(twice))
        assertEquals(Advice.GoUp(SchoolLevel.GRANDE), with(twice.after(Outcome.ALONE, NOW + 16 * SpacedReview.DAY_MS)))
        assertTrue(with(weak(Skill.COLORS)) is Advice.Focus)
        assertNull("après le CP, Klémo n'a pas d'autre classe", adviceFor(SchoolLevel.CP, SchoolLevel.CP.skills.map(::solid)))
    }

    /** Ce qui était acquis avant cette version compte : seule la vérification, une semaine après, reste à faire. */
    @Test
    fun savedProgressCountsTowardsTheNextClass() {
        val level = SchoolLevel.PETITE
        fun read(states: List<SkillState>) = states.map { it.toProgress(1L, level) }.skillsFor(level).values
        assertEquals(Advice.GoUp(SchoolLevel.MOYENNE), adviceFor(level, read(level.skills.map(::solid))))
        val before = read(level.skills.map { if (it.isGesture) solid(it) else strong(it) })
        assertTrue(before.all { it.isAcquired || it.skill.isGesture })
        assertNull(adviceFor(level, before))
        assertEquals(Advice.GoUp(SchoolLevel.MOYENNE), adviceFor(level, before.map { if (it.skill.isGesture) it else it.after(Outcome.ALONE, NOW + 7 * SpacedReview.DAY_MS) }))
    }

    @Test
    fun aClassTooHardSuggestsThePreviousOne() {
        val weak = { level: SchoolLevel, count: Int -> level.judged().take(count).map(::weak) }
        val third = (SchoolLevel.GRANDE.judged().size + 2) / 3
        assertEquals(Advice.GoDown(SchoolLevel.MOYENNE), adviceFor(SchoolLevel.GRANDE, weak(SchoolLevel.GRANDE, third)))
        assertTrue("il débute : on reprend d'abord les bases", adviceFor(SchoolLevel.GRANDE, weak(SchoolLevel.GRANDE, third - 1)) is Advice.Focus)
        assertTrue("avant la petite section, il n'y a rien", adviceFor(SchoolLevel.PETITE, weak(SchoolLevel.PETITE, 12)) is Advice.Focus)
    }

    @Test
    fun chosenLessonsEndWhenTheyAreEasy() {
        val level = SchoolLevel.MOYENNE
        val chosen = setOf(Skill.COLORS, Skill.SHAPE)
        assertNull("les parents ont déjà choisi : pas d'autre conseil", adviceFor(level, listOf(weak(Skill.COLORS)), chosen))
        assertNull(adviceFor(level, listOf(strong(Skill.COLORS)), chosen))
        assertEquals(Advice.FullProgramme, adviceFor(level, chosen.map(::strong), chosen))
    }

    /** Une leçon nouvelle s'il y a de la place et s'il réussit bien en ce moment ; aucune sinon. */
    @Test
    fun somethingNewOnlyWhenThereIsRoom() {
        for (level in SchoolLevel.entries) repeat(12) { round ->
            val rng = Random(round)
            val (open, unseen) = (level.judged() - level.familiar).shuffled(rng).let { it.take(level.mostOpen) to it.drop(level.mostOpen) }
            val held = (level.skills - unseen.toSet()).associateWith { if (it.isGesture) solid(it) else SkillState(it, lastPlayedAt = NOW, recent = List(4) { Outcome.ALONE }, successDays = 2) }
            fun isNew(book: SkillBook) = guided(level, book, Random(round), NOW + SpacedReview.DAY_MS).any { it.practises in unseen }
            assertTrue("$level, essai $round : il y a de la place", isNew(SkillBook(held, NOW + SpacedReview.DAY_MS)))
            assertFalse("$level, essai $round : trop de leçons en cours", isNew(SkillBook(held + open.associateWith { played(it, Outcome.ALONE) }, NOW + SpacedReview.DAY_MS)))
            for ((alone, expected) in listOf(7 to true, 6 to false)) {
                val latest = List(10) { if (it < alone) Outcome.ALONE else Outcome.HELPED }
                assertEquals("$level, essai $round : $alone sur 10", expected, isNew(SkillBook(held, NOW + SpacedReview.DAY_MS, latest = latest)))
            }
        }
    }

    /** Qui réussit presque tout a de la place pour deux leçons de plus ; neuf jeux ne suffisent pas pour le dire. */
    @Test
    fun aThrivingChildHasRoomForTwoMore() {
        for (level in SchoolLevel.entries) {
            fun book(open: Int, alone: Int, of: Int = 10) = SkillBook(
                (level.judged() - level.familiar).take(open).associateWith { played(it, Outcome.ALONE) }, NOW, latest = List(of) { if (it < alone) Outcome.ALONE else Outcome.HELPED },
            )
            for ((alone, more) in listOf(8 to 0, 9 to 2, 10 to 2)) {
                assertTrue("$level, $alone sur 10", book(level.mostOpen + more - 1, alone).hasRoom(level))
                assertFalse("$level, $alone sur 10 : plein", book(level.mostOpen + more, alone).hasRoom(level))
            }
            assertFalse("$level : neuf jeux seulement", book(level.mostOpen, 9, of = 9).hasRoom(level))
        }
    }

    /** Quand beaucoup de choses résistent, on n'en ajoute pas : on reprend d'abord. */
    @Test
    fun anOverloadedChildReviewsFirst() {
        val level = SchoolLevel.MOYENNE
        val hard = level.judged().take(level.mostOpen)
        val book = SkillBook(hard.associateWith(::weak), NOW + SpacedReview.DAY_MS)
        assertFalse(book.hasRoom(level))
        repeat(12) { round ->
            val session = guided(level, book, Random(round), NOW + SpacedReview.DAY_MS)
            assertTrue("essai $round", session.any { it.practises in hard })
        }
    }

    /** Ce qui était acquis dans la classe précédente se vérifie, sans petite leçon. */
    @Test
    fun whatWasAcquiredBeforeIsNotExplainedAgain() {
        val before = SchoolLevel.MOYENNE.skills.toSet()
        val rows = before.map { solid(it).toProgress(1L, SchoolLevel.MOYENNE) }
        assertEquals(before.filterNot { it.isGesture }.toSet(), rows.acquiredBefore(SchoolLevel.GRANDE))
        assertEquals("une classe plus tard ne dit rien de celle d'avant", emptySet<Skill>(), rows.acquiredBefore(SchoolLevel.MOYENNE))
        repeat(20) { seed ->
            val session = guided(SchoolLevel.GRANDE, SkillBook(before = rows.acquiredBefore(SchoolLevel.GRANDE)), Random(seed))
            assertTrue("essai $seed", session.filterIsInstance<Exercise.Look>().none { it.taught in rows.acquiredBefore(SchoolLevel.GRANDE) })
        }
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

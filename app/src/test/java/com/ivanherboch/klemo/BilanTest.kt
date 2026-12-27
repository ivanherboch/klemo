package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Confusion
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.GameTrace
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillReport
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Standing
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.buildsOn
import com.ivanherboch.klemo.content.hesitationsOf
import com.ivanherboch.klemo.content.reportOf
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.data.playedGame
import com.ivanherboch.klemo.data.toTraces
import com.ivanherboch.klemo.feature.parent.timesOfDay
import java.time.ZoneId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le journal des jeux et le bilan que les parents en lisent. */
class BilanTest {
    private val day = SpacedReview.DAY_MS
    private val paris = ZoneId.of("Europe/Paris")

    /** Un mercredi, à 17 h 13 à Paris. */
    private val now = 1_771_431_180_000L
    private val young = SchoolLevel.MOYENNE

    private fun trace(skill: Skill, outcome: Outcome?, item: String? = null, mistaken: String? = null, ago: Long = 0L, seconds: Int = 30, level: SchoolLevel = young) =
        GameTrace(level, skill, now - ago, seconds, outcome, item, mistaken)

    private fun report(states: List<SkillState> = emptyList(), games: List<GameTrace> = emptyList(), chosen: Set<Skill> = emptySet()) =
        reportOf(young, states.associateBy { it.skill }, games, chosen, now, paris)

    private fun state(skill: Skill, difficulty: Difficulty = Difficulty.NORMAL, playedAgo: Long = 0L, acquiredAgo: Long? = null, stage: Int = 0, vararg recent: Outcome) =
        SkillState(skill, difficulty, lastPlayedAt = now - playedAgo, recent = recent.toList(), acquiredAt = acquiredAgo?.let { now - it } ?: 0L, reviewStage = stage)

    private val weak = arrayOf(Outcome.SHOWN, Outcome.SHOWN)

    // ---- Ce que le journal retient ----

    private fun everyGame(): List<Exercise> = SchoolLevel.entries.flatMap { level ->
        level.modes.flatMap { mode ->
            (0 until 40).flatMap { seed ->
                StepGenerator.buildSession(
                    1 + seed % 3, mode, 10, emptyMap(), 0L, Random(seed), Lessons.at(SessionMode.SYLLABLES, 1, seed % 12), Lessons.at(SessionMode.WORDS, 1, seed % 12),
                    level = level, firstName = "Lina", skills = allSkillsAt(Difficulty.NORMAL),
                )
            }
        }
    }

    /** Un parent doit pouvoir lire « hésite encore : 6 » : jamais un identifiant, et jamais deux cartes du même nom. */
    @Test
    fun whatIsAskedHasANameParentsCanRead() {
        val named = mutableSetOf<Skill>()
        for (ex in everyGame()) {
            val item = ex.item ?: continue
            named += ex.skill!!
            assertTrue("« $item » dans $ex", item.isNotBlank() && '_' !in item && item == item.trim())
            val (right, choices) = ex.answers ?: continue
            if (ex is Exercise.LetterPictureMatch) continue
            assertEquals("$ex", item, ex.named(right))
            for (choice in choices - right) assertTrue("$choice porte le même nom que la bonne réponse : $ex", ex.named(choice) != item)
        }
        assertTrue("$named", named.containsAll(listOf(Skill.LETTER, Skill.QUANTITY, Skill.DIGIT, Skill.SHAPE, Skill.COLORS, Skill.VOCABULARY, Skill.TIME, Skill.SYLLABLE, Skill.WORD, Skill.BODY)))
        assertTrue("« Quel animal vole ? » n'apprend rien sur le mot « pigeon »", Skill.ANIMALS !in named)
    }

    @Test
    fun aGameSurvivesStorage() {
        val ex = Exercise.LetterListenChoose("e", "m", listOf("m", "n", "s"))
        val stored = playedGame(1L, SchoolLevel.GRANDE, ex, now, 24, Outcome.HELPED, firstWrong = "n")
        assertEquals(listOf(GameTrace(SchoolLevel.GRANDE, Skill.LETTER, now, 24, Outcome.HELPED, "M", "N")), listOf(stored).toTraces())
        val unjudged = playedGame(1L, SchoolLevel.GRANDE, ex, now, 24, outcome = null, firstWrong = "n")
        assertEquals("rien n'est jugé : rien n'est nommé", listOf(GameTrace(SchoolLevel.GRANDE, Skill.LETTER, now, 24)), listOf(unjudged).toTraces())
        assertEquals("un jeu disparu ne gêne pas", emptyList<GameTrace>(), listOf(stored.copy(skillId = "jeu disparu"), stored.copy(schoolLevel = "ce1")).toTraces())
    }

    // ---- Ce qui fait hésiter ----

    private fun tries(item: String, vararg outcomes: Outcome) = outcomes.mapIndexed { index, outcome -> trace(Skill.DIGIT, outcome, item, ago = (outcomes.size - index) * day) }

    @Test
    fun oneMistakeIsNotAHesitationAndTwoSuccessesEndIt() {
        val (alone, helped, shown) = Outcome.entries
        fun hesitates(vararg outcomes: Outcome) = tries("6", *outcomes).hesitationsOf() == mapOf(Skill.DIGIT to setOf("6"))
        assertTrue(!hesitates(helped))
        assertTrue(!hesitates(shown, alone))
        assertTrue(hesitates(helped, shown))
        assertTrue(hesitates(alone, helped, alone, helped))
        assertTrue("deux réussites de suite", !hesitates(helped, shown, alone, alone))
        assertTrue("c'est vieux", !hesitates(helped, shown, alone, alone, alone, helped))
    }

    @Test
    fun confusionsCountBothWaysAndFadeOnceSettled() {
        val (alone, helped) = Outcome.entries
        fun mixed(right: String, touched: String, ago: Long) = trace(Skill.DIGIT, helped, right, touched, ago = ago * day)
        val games = listOf(mixed("6", "9", 5), mixed("9", "6", 4), mixed("6", "9", 3), mixed("10", "1", 2)) + tries("3", alone, alone)
        val digit = SkillReport(Skill.DIGIT, state(Skill.DIGIT), games)
        assertEquals(listOf(Confusion("6", "9", 3)), digit.confusions)
        assertEquals(listOf("3"), digit.sure)
        assertEquals(listOf("6"), digit.shaky)
        val settled = games + listOf("6", "6", "9", "9").map { trace(Skill.DIGIT, alone, it) }
        assertEquals("il ne les confond plus", emptyList<Confusion>(), SkillReport(Skill.DIGIT, state(Skill.DIGIT), settled).confusions)
        assertEquals("« 9 » avant « 10 »", listOf("3", "6", "9", "10"), SkillReport(Skill.DIGIT, state(Skill.DIGIT), listOf("10", "9", "3", "6").flatMap { tries(it, alone, alone) }).sure)
    }

    // ---- Le bilan ----

    @Test
    fun everySkillOfTheClassHasItsPlace() {
        val report = report(
            listOf(
                state(Skill.SHAPE, Difficulty.HARD, acquiredAgo = 2 * day, stage = 1),
                state(Skill.COLORS, Difficulty.HARD, acquiredAgo = 40 * day, stage = 1),
                state(Skill.QUANTITY),
                state(Skill.COMPARE, Difficulty.EASY, recent = weak),
                state(Skill.TRACE_LETTER),
            ),
        )
        assertEquals(young.skills, report.skills.map { it.skill })
        val standing = report.skills.associate { it.skill to it.standing }
        assertEquals(Standing.ACQUIRED, standing[Skill.SHAPE])
        assertEquals(Standing.GROWING, standing[Skill.QUANTITY])
        assertEquals(Standing.WEAK, standing[Skill.COMPARE])
        assertEquals("un geste ne se juge pas", Standing.PRACTISED, standing[Skill.TRACE_LETTER])
        assertEquals(Standing.FRESH, standing[Skill.LENGTH])
        assertEquals("le mois dernier n'est plus une nouvelle", listOf(Skill.SHAPE), report.newlyAcquired.map { it.skill })
        assertTrue(report.judged.none { it.skill.isGesture })
    }

    /** Sept jours, aujourd'hui compris, à l'heure de la maison ; une minute commencée compte. */
    @Test
    fun theWeekIsCountedInLocalDays() {
        val hour = day / 24
        val games = listOf(
            trace(Skill.DIGIT, Outcome.ALONE, seconds = 50),
            trace(Skill.DIGIT, Outcome.HELPED, ago = 60_000L, seconds = 50),
            // Hier à 23 h 13, heure de Paris.
            trace(Skill.TRACE_LETTER, null, ago = 18 * hour, seconds = 61),
            trace(Skill.DIGIT, Outcome.ALONE, ago = 6 * day, seconds = 10),
            trace(Skill.DIGIT, Outcome.ALONE, ago = 7 * day, seconds = 900),
            // Dans une autre classe, c'était quand même lui qui jouait.
            trace(Skill.CALCULATE, Outcome.SHOWN, ago = 2 * day, seconds = 120, level = SchoolLevel.GRANDE),
        )
        val report = report(games = games)
        assertEquals(listOf(1, 0, 0, 0, 2, 2, 2), report.days.map { it.minutes })
        assertEquals(java.time.DayOfWeek.WEDNESDAY, report.days.last().date.dayOfWeek)
        assertEquals(4, report.daysPlayed)
        assertEquals(7, report.minutes)
        assertEquals(4 to 2, report.games to report.alone)
    }

    /** Aujourd'hui, partie par partie : dix minutes sans jouer en commencent une autre, et la veille n'y est pas. */
    @Test
    fun theDayIsToldMomentByMoment() {
        val minute = 60_000L
        val times = listOf(480L, 479L, 478L, 60L, 12L, 0L).map { trace(Skill.DIGIT, Outcome.ALONE, ago = it * minute, seconds = 60) } + trace(Skill.DIGIT, Outcome.ALONE, ago = day)
        val report = reportOf(young, emptyMap(), times, emptySet(), now, paris, lifted = listOf(now - 9 * day, now - 2 * day, now - minute, now))
        assertEquals(listOf("Matin : de 9 h 12 à 9 h 15.", "Après-midi : de 16 h 12 à 16 h 13, de 17 h 00 à 17 h 01, de 17 h 12 à 17 h 13."), report.timesOfDay)
        assertEquals(4, report.moments.size)
        assertEquals("ce qui date de plus d'une semaine s'oublie", 2 to 3, report.liftedToday to report.liftedThisWeek)
        assertEquals(emptyList<String>(), report(games = listOf(trace(Skill.DIGIT, Outcome.ALONE, ago = day))).timesOfDay)
    }

    @Test
    fun thePlanSaysWhatComesNextAndWhy() {
        val states = listOf(
            state(Skill.COMPARE, Difficulty.EASY, recent = weak),
            state(Skill.QUANTITY, playedAgo = 5 * day),
            state(Skill.PATTERN, playedAgo = 60_000L),
            state(Skill.SHAPE, Difficulty.HARD, playedAgo = 5 * day, acquiredAgo = 5 * day, stage = 2),
            state(Skill.TRACE_LETTER, playedAgo = 20 * day),
        )
        val plan = report(states).plan
        assertEquals("ce qui résiste, et la marche d'en dessous d'abord", listOf(Skill.QUANTITY, Skill.COMPARE), plan.again)
        assertEquals("ce qui est en cours, même joué aujourd'hui ; jamais un geste", listOf(Skill.PATTERN), plan.learning)
        assertEquals("ce qui est acquis et tient encore n'est pas à vérifier", emptyList<Skill>(), plan.check)
        assertTrue("${plan.fresh}", plan.fresh.isNotEmpty() && plan.fresh.none { fresh -> states.any { it.skill == fresh } })
        assertTrue("jamais une marche dont la précédente ne tient pas", plan.fresh.none { fresh -> fresh.buildsOn.let { it in young.skills && states.none { s -> s.skill == it && s.holds } } })
        val chosen = report(states, chosen = setOf(Skill.QUANTITY, Skill.LENGTH)).plan
        assertEquals("les parents ont choisi", listOf(listOf(Skill.QUANTITY), emptyList(), listOf(Skill.LENGTH)), listOf(chosen.again, chosen.learning, chosen.fresh))
        assertTrue(plan.hasRoom && chosen.hasRoom)
        val shaken = SkillState(Skill.COLORS, Difficulty.HARD, streak = 3, stumbles = 1, lastPlayedAt = now - day, acquiredAt = now - 9 * day)
        val stale = state(Skill.LENGTH, Difficulty.HARD, playedAgo = 9 * day, acquiredAgo = 9 * day)
        assertEquals("ce qui vacille, puis ce qu'il est temps de revoir", listOf(Skill.COLORS, Skill.LENGTH), report(states + stale + shaken).plan.check)
        val struggling = report(states, games = List(10) { trace(Skill.QUANTITY, if (it < 4) Outcome.HELPED else Outcome.ALONE, ago = day + it) }).plan
        assertFalse("six sur dix du premier coup : rien de nouveau pour l'instant", struggling.hasRoom)
    }

    @Test
    fun beforeTheFirstGameNothingIsInvented() {
        val empty = report()
        assertTrue(empty.skills.all { it.standing == Standing.FRESH })
        assertEquals(0 to 0, empty.games to empty.minutes)
        assertFalse("rien n'est encore noté : on ne dit pas « zéro minute »", empty.hasJournal)
        assertNull(empty.skills.first().state)
    }
}

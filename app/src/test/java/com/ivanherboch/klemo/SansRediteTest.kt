package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.LatelyAsked
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.NURSERY_VOWELS
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.QUIZZES
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionLength
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.lettersOfName
import com.ivanherboch.klemo.content.skills
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reposer la même question dix minutes après n'apprend rien : ce qui aide, c'est de la retrouver un autre jour, mêlée à d'autres. */
class SansRediteTest {
    private fun session(level: SchoolLevel, seed: Int, mode: SessionMode = SessionMode.GUIDED, skills: SkillBook = SkillBook(), minutes: Int = 10, programme: Set<Skill> = emptySet()): List<Exercise> =
        StepGenerator.buildSession(level.maxStep.coerceAtMost(2), mode, minutes, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina", skills = skills, programme = programme)
            .filter { it !is Exercise.Look && it !is Exercise.Album }

    /** Une comptine se redit une fois ; tout le reste ne se demande qu'une fois par séance. */
    private fun assertNothingTwice(where: String, games: List<Exercise>) {
        for (same in games.groupBy { it.asks }.values) assertTrue(same.size <= if (same.first().practises in RECITED) 2 else 1) { "$where : ${same.size} fois ${same.first()}" }
    }

    /** Le bouton vert et la boîte à jouets, pour un enfant qui arrive comme pour un enfant à l'aise. */
    @Test
    fun aSessionNeverAsksTheSameThingTwice() {
        for (level in SchoolLevel.entries) for (mode in listOf(SessionMode.GUIDED, SessionMode.TOYS)) for (seed in 0 until 40) for (book in listOf(SkillBook(), allSkillsAt(Difficulty.NORMAL))) {
            assertNothingTwice("$level, $mode", session(level, seed, mode, book))
        }
    }

    /** Seule, une leçon prend la moitié de la séance, guère plus ; ce que l'enfant connaît déjà fait le reste. */
    @Test
    fun aChosenLessonLeavesRoomForRevision() {
        for (level in SchoolLevel.entries) for (skill in level.skills - RECITED) for (minutes in listOf(5, 10)) {
            val games = session(level, seed = minutes, minutes = minutes, programme = setOf(skill))
            val mine = games.count { it.practises == skill }
            assertTrue("$level, $skill : $mine jeux sur ${games.size}", mine >= 2 && mine <= games.size / 2 + 1)
            assertEquals("$level, $skill ouvre la séance", skill, games.first { it !is Exercise.SyllableSlideBlend || skill == Skill.SYLLABLE }.practises)
        }
    }

    /** Le drapeau et La Marseillaise : la deuxième séance commence par ce que la première n'a pas demandé, et tout a été vu à la fin. */
    @Test
    fun theNextSessionAsksWhatTheFirstOneDidNot() {
        val all = QUIZZES.filter { it.skill == Skill.FRANCE }.map { it.question to it.answer }.toSet()
        for (seed in 0 until 20) {
            fun asked(before: Int) = session(SchoolLevel.CP, seed + before, skills = SkillBook(played = mapOf(Skill.FRANCE to before)), programme = setOf(Skill.FRANCE))
                .filterIsInstance<Exercise.PickCard>().filter { it.skill == Skill.FRANCE }.map { it.question to it.answer }
            val first = asked(before = 0)
            val second = asked(before = first.size)
            assertTrue("$first, puis $second", second.take(all.size - first.size).none { it in first })
            assertEquals(all, (first + second).toSet())
        }
    }

    /** Quand toutes ses lettres sont acquises, chacune ouvre une séance à son tour, même s'il en fait plusieurs le même jour. Le « h », muet, ne prend pas la place des autres. */
    @Test
    fun acquiredLettersTakeTurns() {
        for (level in SchoolLevel.entries - SchoolLevel.PETITE) for (mode in listOf(SessionMode.LETTERS, SessionMode.WRITING)) {
            var now = 100 * SpacedReview.DAY_MS
            val letters = if (level == SchoolLevel.MOYENNE) listOf("l", "i", "n", "a", "e", "o", "u") else Progression.stepOf(level.maxStep).graphemeIds
            val states = letters.associateWith { GraphemeState(it, successDays = 3, lastSuccessDay = 99L, masteredAt = now, srsStage = 3, nextReviewAt = now + 6 * SpacedReview.DAY_MS, lastReviewedAt = now) }.toMutableMap()
            val opened = List(letters.size) { seed ->
                now += 10 * 60_000L
                val session = StepGenerator.buildSession(level.maxStep, mode, 7, states, now, Random(seed), level = level, firstName = "Lina")
                session.first { it.targetGraphemeIds.size == 1 }.targetGraphemeIds.single().also { states[it] = SpacedReview.recordSuccess(states[it] ?: GraphemeState(it), now) }
            }
            // L'ardoise n'écrit que des lettres seules : ni « ou », ni « é ».
            val turns = if (mode == SessionMode.WRITING) letters.count { it in AlphabetContent.byLetter } else letters.size
            assertTrue("$level, $mode : $opened", opened.groupingBy { it }.eachCount().values.max() <= letters.size / turns + 2)
        }
    }

    /** Ce que retient l'enfant d'une séance dont il réussit tout, un jeu après l'autre. */
    private fun Map<Skill, SkillState>.after(session: List<Exercise>, level: SchoolLevel, now: Long) = session.foldIndexed(this) { index, all, ex ->
        all + (ex.practises to (all[ex.practises] ?: SkillState(ex.practises)).after(ex, level, Outcome.ALONE, now + index * 5_000L))
    }

    /** Un vrai enfant fait huit séances en dix minutes, et a déjà tout vu : chaque jeu attend que les autres aient eu leur tour, et les questions aussi. */
    @Test
    fun sessionsInARowShareNothing() {
        for (level in SchoolLevel.entries) for (seed in 0 until 5) {
            // Au CP, chaque séance fait lire une syllabe et un mot, mais pas les mêmes.
            val always = if (level == SchoolLevel.CP) setOf(Skill.SYLLABLE, Skill.WORD) else emptySet()
            var now = 100 * SpacedReview.DAY_MS + 9 * 3_600_000L
            var states = level.skills.associateWith { SkillState(it, Difficulty.HARD, streak = 3, lastPlayedAt = now - 1_000L * it.ordinal, successDays = 3, lastSuccessDay = 100, acquiredAt = now, reviewStage = 1) }
            val letters = (lettersOfName("Lina") + NURSERY_VOWELS + Progression.stepOf(1).graphemeIds).associateWith { GraphemeState(it, successDays = 3, lastSuccessDay = 100, masteredAt = now, srsStage = 3, nextReviewAt = now + 9 * SpacedReview.DAY_MS, lastReviewedAt = now) }
            val lately = LatelyAsked()
            val sessions = List(8) { n ->
                now += 75_000L
                StepGenerator.buildSession(1, SessionMode.GUIDED, 5, letters, now, Random(10 * seed + n), level = level, firstName = "Lina", skills = SkillBook(states, now), lately = lately)
                    .also { lately.add(it); states = states.after(it, level, now) }
            }
            // Rien ne revient tant qu'il reste autre chose ; en petite section, un jeu où l'on prend et pose, parce que chaque séance en a un.
            for ((before, next) in sessions.map { games -> games.map { it.practises }.toSet() - always }.zipWithNext()) {
                val needed = (before.size + next.size - level.skills.size).coerceAtLeast(0)
                assertTrue("$level, $seed : ${before intersect next}, pour $needed", (before intersect next).size <= if (level == SchoolLevel.PETITE) needed + 1 else needed)
            }
            val games = sessions.flatten().filter { it !is Exercise.Look && it !is Exercise.Album }
            val others = games.filter { it.practises !in always }
            assertTrue("$level : ${others.map { it.practises.id }}", others.map { it.practises }.toSet().size * 10 >= (level.skills - always - RECITED).size * 9)
            assertTrue("$level, $seed : une comptine déjà dite aujourd'hui attend demain", others.none { it.practises in RECITED })
            // Deux jeux qui se suivent ne se suivent pas à chaque tour : ce serait toujours la même séance.
            val pairs = sessions.flatMap { session -> session.filter { it !is Exercise.Look && it !is Exercise.Album }.map { it.practises }.zipWithNext().filter { (one, next) -> one != next } }
            val chained = pairs.size - pairs.toSet().size
            assertTrue("$level, $seed : $chained enchaînements déjà vus sur ${pairs.size}", chained * 5 <= pairs.size)
            val again = others.size - others.map { it.asks }.toSet().size
            assertTrue("$level, $seed : $again questions reposées sur ${others.size}", again * 20 <= others.size)
        }
    }

    /** Au CP, la syllabe à glisser et le mot à lire passent en revue toute la leçon, et pas toujours son premier. */
    @Test
    fun everySyllableAndWordOfTheLessonTakesATurn() {
        val syllables = Lessons.at(SessionMode.SYLLABLES, 1, 0)
        val words = Lessons.at(SessionMode.WORDS, 1, 0)
        val lately = LatelyAsked()
        val games = List(3) { seed ->
            StepGenerator.buildSession(1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(seed), syllables, words, SchoolLevel.CP, lately = lately).also(lately::add)
        }.flatten()
        assertEquals(syllables.syllables.toSet(), games.filterIsInstance<Exercise.SyllableSlideBlend>().map { it.syllable }.toSet())
        assertEquals(words.words.map { it.id }.toSet(), games.filterIsInstance<Exercise.WordMatchPicture>().map { it.wordId }.toSet())
    }

    /** Tant qu'il apprend ses lettres, plusieurs séances le même jour en travaillent trois, pas une seule, et pas toutes. */
    @Test
    fun severalSessionsADayAlternateThreeLetters() {
        for (level in SchoolLevel.entries - SchoolLevel.PETITE) {
            var now = 100 * SpacedReview.DAY_MS + 9 * 3_600_000L
            val states = mutableMapOf<String, GraphemeState>()
            val opened = List(9) { seed ->
                now += 75_000L
                val session = StepGenerator.buildSession(1, SessionMode.LETTERS, 5, states, now, Random(seed), level = level, firstName = "Lina")
                session.first { it.targetGraphemeIds.size == 1 }.targetGraphemeIds.single().also { states[it] = SpacedReview.recordSuccess(states[it] ?: GraphemeState(it), now) }
            }
            assertEquals("$level : $opened", List(3) { 3 }, opened.groupingBy { it }.eachCount().values.toList())
            assertTrue("$level : $opened", opened.zipWithNext().none { (one, next) -> one == next })
        }
    }

    /** Ses parents ont choisi une leçon : elle ne s'explique pas de nouveau à un enfant qui vient de la réussir, mais bien s'il a fallu l'aider. Et ce qu'il connaît prend plus de place. */
    @Test
    fun aChosenLessonIsNotExplainedAllDayLong() {
        val now = 100 * SpacedReview.DAY_MS + 9 * 3_600_000L
        val chosen = setOf(Skill.ONE_MORE, Skill.DECOMPOSE)
        fun next(outcome: Outcome, times: Int = 2) = StepGenerator.buildSession(
            1, SessionMode.GUIDED, 5, emptyMap(), now, Random(1), level = SchoolLevel.PETITE, programme = chosen,
            skills = SkillBook(chosen.associateWith { SkillState(it).after(outcome, now) }, now + 60_000L, today = chosen.associateWith { List(times) { outcome } }),
        )
        assertEquals("déjà réussie", emptyList<Skill>(), next(Outcome.ALONE).filterIsInstance<Exercise.Look>().map { it.practises }.filter { it in chosen })
        assertEquals("réussie une seule fois, peut-être par hasard", chosen, next(Outcome.ALONE, times = 1).filterIsInstance<Exercise.Look>().map { it.practises }.toSet() intersect chosen)
        assertEquals("il a fallu l'aider", chosen, next(Outcome.HELPED).filterIsInstance<Exercise.Look>().map { it.practises }.toSet())
        assertEquals(chosen, next(Outcome.ALONE).map { it.practises }.toSet() intersect chosen)
        assertEquals("la moitié de la séance : ce qu'il connaît déjà", SessionLength.YOUNG.games / 2, next(Outcome.ALONE).count { it !is Exercise.Look && it.practises !in chosen })
    }

    /** Au CP, lire une syllabe et un mot ouvre chaque séance : deux fois dans la journée suffisent, sauf s'il doit encore y revenir. La séance garde sa durée. */
    @Test
    fun readingAtCpLeavesRoomForTheRestOfTheDay() {
        val now = 100 * SpacedReview.DAY_MS + 9 * 3_600_000L
        val reading = setOf(Skill.SYLLABLE, Skill.WORD)
        fun session(times: Int, isDue: Boolean, seed: Int): List<Exercise> {
            val played = if (isDue) now - 10 * SpacedReview.DAY_MS else now - 60_000L
            val states = SchoolLevel.CP.skills.associateWith { SkillState(it, Difficulty.HARD, 3, lastPlayedAt = played, successDays = 3, acquiredAt = 1L, reviewStage = 1) }
            val book = SkillBook(states, now, today = reading.associateWith { List(times) { Outcome.ALONE } })
            return StepGenerator.buildSession(30, SessionMode.GUIDED, 7, emptyMap(), now, Random(seed), level = SchoolLevel.CP, skills = book)
        }
        repeat(8) { seed ->
            assertEquals("une fois déjà", reading, session(1, isDue = false, seed).mapNotNull { it.skill }.toSet() intersect reading)
            val third = session(2, isDue = false, seed)
            assertEquals("deux fois déjà", emptyList<Exercise>(), third.filter { it.skill in reading || it is Exercise.SyllableSlideBlend })
            assertEquals("la séance garde sa durée", SessionLength.SHORT.games, third.count { it !is Exercise.Look && it !is Exercise.Album })
            assertEquals("à revoir : il lit encore", reading, session(2, isDue = true, seed).mapNotNull { it.skill }.toSet() intersect reading)
        }
    }

    /** Une leçon choisie a de quoi varier. Celles qui varient leurs images plutôt que leurs mots, et les gestes, n'ont pas de liste de questions. */
    @Test
    fun everyListOfQuestionsLastsASession() {
        for (level in SchoolLevel.entries) for ((skill, quizzes) in QUIZZES.groupBy { it.skill }) if (skill in level.skills && skill !in SHARED) {
            val known = quizzes.count { it.from <= level }
            assertTrue("$level, $skill : $known questions", known >= if (level <= SchoolLevel.MOYENNE) 10 else 6)
        }
    }

    private companion object {
        val RECITED = setOf(Skill.COUNTING, Skill.WEEK, Skill.MONTHS)

        /** Leur liste ne fait qu'une partie de leurs jeux : [ToutesLesLeconsTest] compte le reste. */
        val SHARED = setOf(Skill.LIFE_CYCLE, Skill.MAKING, Skill.DAY_MOMENTS, Skill.PLANTS, Skill.BODY, Skill.ALPHABET, Skill.AGREEMENT, Skill.PUNCTUATION)
    }
}

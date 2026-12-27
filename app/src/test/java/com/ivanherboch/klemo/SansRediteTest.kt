package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.QUIZZES
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepGenerator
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
        for (same in games.groupBy { it.asks }.values) assertTrue("$where : ${same.size} fois ${same.first()}", same.size <= if (same.first().practises in RECITED) 2 else 1)
    }

    @Test
    fun aChosenLessonNeverAsksTheSameThingTwice() {
        for (level in SchoolLevel.entries) for (skill in level.skills) for ((book, seeds) in listOf(SkillBook() to (0 until 4), allSkillsAt(Difficulty.HARD) to (4 until 8))) for (seed in seeds) {
            assertNothingTwice("$level, $skill", session(level, seed, skills = book, programme = setOf(skill)))
        }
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
        for (level in SchoolLevel.entries - SchoolLevel.PETITE) for (mode in listOf(SessionMode.GUIDED, SessionMode.LETTERS, SessionMode.WRITING)) {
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

    /** Une leçon choisie a de quoi varier. Celles qui varient leurs images plutôt que leurs mots, et les gestes, n'ont pas de liste de questions. */
    @Test
    fun everyListOfQuestionsLastsASession() {
        for (level in SchoolLevel.entries) for ((skill, quizzes) in QUIZZES.groupBy { it.skill }) if (skill in level.skills && skill !in SHARED) {
            val known = quizzes.count { it.from <= level }
            assertTrue("$level, $skill : $known questions", known >= if (level == SchoolLevel.PETITE) 4 else 6)
        }
    }

    private companion object {
        val RECITED = setOf(Skill.COUNTING, Skill.WEEK, Skill.MONTHS)

        /** Leur liste ne fait qu'une partie de leurs jeux. */
        val SHARED = setOf(Skill.LIFE_CYCLE, Skill.MAKING, Skill.DAY_MOMENTS, Skill.SENSES, Skill.SAFETY, Skill.ALPHABET, Skill.AGREEMENT, Skill.PUNCTUATION)
    }
}

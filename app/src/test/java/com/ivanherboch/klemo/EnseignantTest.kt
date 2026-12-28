package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.GameTrace
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.JOURNAL_DAYS
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Reading
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.adviceFor
import com.ivanherboch.klemo.content.familiar
import com.ivanherboch.klemo.content.latestOutcomes
import com.ivanherboch.klemo.content.lessonToReview
import com.ivanherboch.klemo.content.mostOpen
import com.ivanherboch.klemo.content.openLessons
import com.ivanherboch.klemo.content.skills
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Des enfants simulés font chaque jour la vraie séance de « Jouer », dans les quatre classes. Klémo doit les suivre comme un enseignant particulier :
 * rappeler la dernière leçon, ne pas en ouvrir trop, ne rien oublier du programme, et n'annoncer la classe suivante que quand tout tient.
 */
class EnseignantTest {
    /** [chance] : combien de fois sur cent l'enfant réussit du premier coup. */
    private class Child(val level: SchoolLevel, val chance: Int, seed: Int) {
        val rng = Random(seed)
        val states = mutableMapOf<Skill, SkillState>()
        val sounds = mutableMapOf<String, GraphemeState>()
        val journal = mutableListOf<GameTrace>()
        val name = "$level, $chance %, enfant $seed"
        var now = 1_700_000_000_000L

        val book get() = SkillBook(states, now, latest = journal.latestOutcomes())
        val reading = Reading.at(level.maxStep)

        /** Il ne touche que la flèche verte : aucune leçon n'est jamais notée comme faite. */
        fun review(mode: SessionMode) = lessonToReview(mode, reading, emptyMap(), journal, sounds.values.filter { it.successDays > 0 }.map { it.graphemeId }.toSet(), rng)
        val judged = level.skills.filterNot { it.isGesture }

        /** La séance du jour, jouée jusqu'au bout. */
        fun play(): List<Exercise> {
            now += SpacedReview.DAY_MS
            journal.removeAll { it.playedAt < now - JOURNAL_DAYS * SpacedReview.DAY_MS }
            val book = book
            val session = StepGenerator.buildSession(
                level.maxStep, SessionMode.GUIDED, 7, sounds, now, rng, review(SessionMode.SYLLABLES), review(SessionMode.WORDS), level, "Lina", book, reading = reading,
            )
            for (ex in session) {
                val skill = ex.practises
                if (ex.skill == null && !skill.isGesture) continue
                val outcome = if (rng.nextInt(100) < chance) Outcome.ALONE else if (rng.nextInt(3) > 0) Outcome.HELPED else Outcome.SHOWN
                states[skill] = (states[skill] ?: SkillState(skill)).after(ex, level, outcome, now, book.isSoftened(skill))
                if (skill.isGesture) continue
                if (outcome == Outcome.ALONE) for (id in ex.targetGraphemeIds) sounds[id] = SpacedReview.recordSuccess(sounds[id] ?: GraphemeState(id), now)
                journal += GameTrace(level, skill, now, 30, outcome, ex.item)
            }
            return session
        }
    }

    private fun children(vararg chances: Int) = SchoolLevel.entries.flatMap { level -> chances.flatMap { chance -> List(3) { Child(level, chance, it) } } }

    @Test
    fun yesterdaysLessonComesBackAndNoGameIsRepeatedAtOnce() {
        var followed = 0
        var lessons = 0
        for (child in children(100, 85, 50)) {
            var yesterday = emptySet<Skill>()
            repeat(60) {
                val known = child.states.keys.toSet()
                val session = child.play().filter { it !is Exercise.Look }
                val games = session.mapNotNull { it.skill }
                assertTrue("${child.name} : deux fois de suite le même jeu dans $games", session.zipWithNext().none { (a, b) -> a.skill != null && a.skill == b.skill })
                lessons += yesterday.size
                followed += yesterday.count { it in games }
                yesterday = games.filter { it !in known && it !in child.level.familiar }.toSet()
            }
        }
        assertTrue("$followed leçons revues à la séance suivante, sur $lessons", followed * 10 >= lessons * 9)
    }

    /** Une leçon de plus seulement s'il y a de la place, et si l'enfant réussit assez en ce moment. */
    @Test
    fun lessonsAreNotPiledUp() {
        for (child in children(100, 85, 50)) {
            var fresh = 0
            repeat(60) {
                val book = SkillBook(child.states.toMap(), child.now + SpacedReview.DAY_MS, latest = child.journal.latestOutcomes())
                val known = child.states.keys.toSet()
                val new = child.play().mapNotNull { it.skill }.filter { it !in known && it !in child.level.familiar }.toSet()
                val room = if (book.isConfident) (book.mostOpen(child.level) - book.openLessons(child.level).size).coerceAtLeast(0) else 0
                assertTrue("${child.name} : $new, pour $room places", new.size <= room)
                fresh += new.size
            }
            if (child.chance == 50) assertTrue("${child.name} : $fresh nouveautés, alors qu'il peine", fresh < 30) else assertTrue("${child.name} : $fresh nouveautés seulement", fresh >= 20)
        }
    }

    /** Aller à son rythme n'est pas renoncer : tout le programme finit par être vu. */
    @Test
    fun theWholeProgrammeIsSeen() {
        for ((chance, days) in listOf(100 to 90, 85 to 130)) for (child in children(chance)) {
            repeat(days) { child.play() }
            assertEquals("${child.name}, après $days jours", emptyList<Skill>(), child.level.skills.filter { it !in child.states })
        }
    }

    /**
     * Rien n'est hors d'atteinte pour qui ne touche que la flèche verte, dans aucune classe. Jusqu'à la 0.67, « reconnaître une syllabe » et « reconnaître un mot » l'étaient :
     * toujours deux cartes, donc jamais une vraie réussite. Au CP, « reconnaître une lettre » l'était pour un enfant sur quatre, d'où huit enfants par classe : trois n'auraient rien vu.
     */
    @Test
    fun everythingCanBeAcquiredWithTheGreenArrowAlone() {
        for (level in SchoolLevel.entries) for (seed in 0 until 8) {
            val child = Child(level, 100, seed)
            fun missing() = child.judged.filter { child.states[it]?.isAcquired != true }
            var days = 0
            while (days++ < 200 && missing().isNotEmpty()) child.play()
            assertEquals(child.name, emptyList<Skill>(), missing())
        }
    }

    /** Jamais la classe suivante tant qu'un seul savoir-faire n'est pas solide ; et elle vient, pour qui réussit tout. */
    @Test
    fun theNextClassComesOnlyWhenAllIsSolid() {
        for (child in children(100, 85)) {
            val first = (1..300).firstOrNull {
                child.play()
                val advice = adviceFor(child.level, child.states.values)
                val solid = child.judged.all { child.states[it]?.isSolid() == true } && child.level.skills.all { it in child.states }
                if (child.level != SchoolLevel.CP) assertEquals("${child.name}, jour $it", solid, advice is Advice.GoUp)
                advice is Advice.GoUp
            }
            if (child.level == SchoolLevel.CP) assertNull(first) else if (child.chance == 100) assertTrue("${child.name} : jamais", first != null)
        }
    }
}

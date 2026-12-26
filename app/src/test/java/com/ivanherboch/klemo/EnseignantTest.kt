package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.GameTrace
import com.ivanherboch.klemo.content.Outcome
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
        val journal = mutableListOf<GameTrace>()
        val name = "$level, $chance %, enfant $seed"
        var now = 1_700_000_000_000L

        val book get() = SkillBook(states, now, latest = journal.latestOutcomes())
        val judged = level.skills.filterNot { it.isGesture }

        /** La séance du jour, jouée jusqu'au bout. */
        fun play(): List<Exercise> {
            now += SpacedReview.DAY_MS
            val session = StepGenerator.buildSession(1, SessionMode.GUIDED, 7, emptyMap(), now, rng, level = level, firstName = "Lina", skills = book)
            for (ex in session) {
                val state = states[ex.practises] ?: SkillState(ex.practises)
                if (ex.practises.isGesture) states[ex.practises] = state.practised(now)
                val skill = ex.skill ?: continue
                val outcome = if (rng.nextInt(100) < chance) Outcome.ALONE else if (rng.nextInt(3) > 0) Outcome.HELPED else Outcome.SHOWN
                states[skill] = state.after(outcome, now)
                journal += GameTrace(level, skill, now, 30, outcome)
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
                val room = if (book.isConfident) (child.level.mostOpen - book.openLessons(child.level).size).coerceAtLeast(0) else 0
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

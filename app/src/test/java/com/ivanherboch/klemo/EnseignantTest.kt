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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Des enfants simulés font chaque jour la vraie séance de « Jouer », dans les quatre classes. Klémo doit les suivre comme un enseignant particulier :
 * rappeler la dernière leçon, ne pas en ouvrir trop, ne rien oublier du programme, et n'annoncer la classe suivante que quand tout tient.
 */
class EnseignantTest {
    /** Une journée : la séance, et où en était l'enfant. [known] : ce qu'il avait déjà rencontré le matin ; [room] : combien de leçons il pouvait encore ouvrir. */
    private class Day(
        val games: List<Skill>,
        val isRepeated: Boolean,
        val known: Set<Skill>,
        val room: Int,
        val unseen: List<Skill>,
        val missing: List<Skill>,
        val isSolid: Boolean,
        val mayGoUp: Boolean,
    )

    /** [chance] : combien de fois sur cent l'enfant réussit du premier coup. */
    private class Child(val level: SchoolLevel, val chance: Int, seed: Int) {
        private val rng = Random(seed)
        private val states = mutableMapOf<Skill, SkillState>()
        private val sounds = mutableMapOf<String, GraphemeState>()
        private val journal = mutableListOf<GameTrace>()
        private val reading = Reading.at(level.maxStep)
        private val judged = level.skills.filterNot { it.isGesture }
        private val lived = mutableListOf<Day>()
        private var now = 1_700_000_000_000L
        val name = "$level, $chance %, enfant $seed"

        /** Ses [count] premiers jours. Ils ne se jouent qu'une fois : tous les tests relisent le même journal. */
        @Synchronized
        fun days(count: Int): List<Day> {
            while (lived.size < count) lived += play()
            return lived.take(count)
        }

        /** Le premier jour où [reached] est vrai, le dernier de ses [most] jours sinon. */
        fun firstDay(most: Int, reached: (Day) -> Boolean): Int = (1..most).first { it == most || reached(days(it).last()) }

        /** Il ne touche que la flèche verte : aucune leçon n'est jamais notée comme faite. */
        private fun review(mode: SessionMode) = lessonToReview(mode, reading, emptyMap(), journal, sounds.values.filter { it.successDays > 0 }.map { it.graphemeId }.toSet(), rng)

        /** La séance du jour, jouée jusqu'au bout. */
        private fun play(): Day {
            now += SpacedReview.DAY_MS
            val known = states.keys.toSet()
            val yesterday = SkillBook(states.toMap(), now, latest = journal.latestOutcomes())
            val room = if (yesterday.isConfident) (yesterday.mostOpen(level) - yesterday.openLessons(level).size).coerceAtLeast(0) else 0
            journal.removeAll { it.playedAt < now - JOURNAL_DAYS * SpacedReview.DAY_MS }
            val book = SkillBook(states, now, latest = journal.latestOutcomes())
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
            val games = session.filter { it !is Exercise.Look }
            return Day(
                games = games.mapNotNull { it.skill },
                isRepeated = games.zipWithNext().any { (a, b) -> a.skill != null && a.skill == b.skill },
                known = known,
                room = room,
                unseen = level.skills.filter { it !in states },
                missing = judged.filter { states[it]?.isAcquired != true },
                isSolid = judged.all { states[it]?.isSolid() == true } && level.skills.all { it in states },
                mayGoUp = adviceFor(level, states.values) is Advice.GoUp,
            )
        }

        /** Les leçons ouvertes ce jour-là : jamais rencontrées, et que sa classe ne suppose pas connues. */
        fun opened(day: Day): Set<Skill> = day.games.filter { it !in day.known && it !in level.familiar }.toSet()
    }

    /** Aucun enfant ne dépend d'un autre : ils jouent en même temps, un par cœur de la machine. */
    private fun forEachChild(vararg chances: Int, seeds: Int = 3, check: (Child) -> Unit) =
        SchoolLevel.entries.flatMap { level -> chances.flatMap { chance -> List(seeds) { CHILDREN.computeIfAbsent(Triple(level, chance, it)) { (_, _, seed) -> Child(level, chance, seed) } } } }
            .parallelStream().forEach(check)

    @Test
    fun yesterdaysLessonComesBackAndNoGameIsRepeatedAtOnce() {
        val followed = AtomicInteger()
        val lessons = AtomicInteger()
        forEachChild(100, 85, 50) { child ->
            for (day in child.days(60)) assertFalse("${child.name} : deux fois de suite le même jeu dans ${day.games}", day.isRepeated)
            for ((yesterday, today) in child.days(60).zipWithNext()) {
                val opened = child.opened(yesterday)
                lessons.addAndGet(opened.size)
                followed.addAndGet(opened.count { it in today.games })
            }
        }
        assertTrue("$followed leçons revues à la séance suivante, sur $lessons", followed.get() * 10 >= lessons.get() * 9)
    }

    /** Une leçon de plus seulement s'il y a de la place, et si l'enfant réussit assez en ce moment. */
    @Test
    fun lessonsAreNotPiledUp() = forEachChild(100, 85, 50) { child ->
        val days = child.days(60)
        for (day in days) assertTrue("${child.name} : ${child.opened(day)}, pour ${day.room} places", child.opened(day).size <= day.room)
        val fresh = days.sumOf { child.opened(it).size }
        if (child.chance == 50) assertTrue("${child.name} : $fresh nouveautés, alors qu'il peine", fresh < 30) else assertTrue("${child.name} : $fresh nouveautés seulement", fresh >= 20)
    }

    /** Aller à son rythme n'est pas renoncer : tout le programme finit par être vu. */
    @Test
    fun theWholeProgrammeIsSeen() = forEachChild(100, 85) { child ->
        val days = if (child.chance == 100) 90 else 130
        assertEquals("${child.name}, après $days jours", emptyList<Skill>(), child.days(days).last().unseen)
    }

    /**
     * Rien n'est hors d'atteinte pour qui ne touche que la flèche verte, dans aucune classe. Jusqu'à la 0.67, « reconnaître une syllabe » et « reconnaître un mot » l'étaient :
     * toujours deux cartes, donc jamais une vraie réussite. Au CP, « reconnaître une lettre » l'était pour un enfant sur quatre, d'où huit enfants par classe : trois n'auraient rien vu.
     */
    @Test
    fun everythingCanBeAcquiredWithTheGreenArrowAlone() = forEachChild(100, seeds = 8) { child ->
        val day = child.firstDay(200) { it.missing.isEmpty() }
        assertEquals("${child.name}, après $day jours", emptyList<Skill>(), child.days(day).last().missing)
    }

    /** Jamais la classe suivante tant qu'un seul savoir-faire n'est pas solide ; et elle vient, pour qui réussit tout. */
    @Test
    fun theNextClassComesOnlyWhenAllIsSolid() = forEachChild(100, 85) { child ->
        val days = child.days(child.firstDay(300) { it.mayGoUp })
        if (child.level == SchoolLevel.CP) assertFalse(child.name, days.last().mayGoUp)
        else {
            for ((i, day) in days.withIndex()) assertEquals("${child.name}, jour ${i + 1}", day.isSolid, day.mayGoUp)
            if (child.chance == 100) assertTrue("${child.name} : jamais", days.last().mayGoUp)
        }
    }

    private companion object {
        val CHILDREN = ConcurrentHashMap<Triple<SchoolLevel, Int, Int>, Child>()
    }
}

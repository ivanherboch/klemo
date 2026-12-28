package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.GameTrace
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.LessonCard
import com.ivanherboch.klemo.content.LessonPath
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.LessonsBefore057
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.Reading
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.daysAlone
import com.ivanherboch.klemo.content.lessonToReview
import com.ivanherboch.klemo.data.LessonTrack
import com.ivanherboch.klemo.data.LessonsDoneFormat
import com.ivanherboch.klemo.data.finishing
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Contenu des leçons, et promesse faite à l'enfant : la première fois, on ne lui demande que ce qu'il vient d'apprendre. */
class LessonsTest {
    private val steps = 1..Progression.LAST_STEP


    private fun play(lesson: Lesson, minutes: Int, seed: Int = 1): List<Exercise> = StepGenerator.buildSession(
        step = lesson.step,
        mode = lesson.mode,
        sessionMinutes = minutes,
        graphemeStates = emptyMap(),
        nowMs = 0L,
        rng = Random(seed),
        syllables = if (lesson.mode == SessionMode.SYLLABLES) lesson else Lessons.at(SessionMode.SYLLABLES, lesson.step, 0),
        words = if (lesson.mode == SessionMode.WORDS) lesson else Lessons.at(SessionMode.WORDS, lesson.step, 0),
    )

    @Test
    fun everySyllableIsTaughtOnceInSmallLessonsWithoutHomophones() {
        for (step in steps) {
            val lessons = Lessons.inStep(SessionMode.SYLLABLES, step)
            val taught = lessons.flatMap { it.syllables }.map { it.written }
            assertEquals("Étape $step", StepContent.syllablesByStep.getValue(step).map { it.written }.sorted(), taught.sorted())
            for (lesson in lessons) {
                val names = lesson.syllables.map { it.written }
                assertTrue("$names", names.size in 2..3)
                assertEquals("S'entendent pareil : $names", names.size, lesson.syllables.map { it.spoken.lowercase() }.toSet().size)
                val vowels = lesson.syllables.flatMap { it.graphemes }.toSet()
                assertFalse("« u » et « ou » ensemble : $names", "u" in vowels && "ou" in vowels)
            }
        }
    }

    @Test
    fun syllableExamplesReallyContainTheSyllable() {
        for (step in steps) {
            for (card in Lessons.inStep(SessionMode.SYLLABLES, step).flatMap { it.cards }) {
                val (syllable, example) = card as LessonCard.Syllable
                if (example == null) continue
                assertTrue("${syllable.written} absent de ${example.written}", example.graphemes.windowed(syllable.graphemes.size).any { it == syllable.graphemes })
                assertTrue("Pas de photo pour ${example.id}", example.pictureKey in PICTURE_RES)
            }
        }
    }

    @Test
    fun wordsOfALessonNeverLookAlike() {
        for (step in steps) {
            val lessons = Lessons.inStep(SessionMode.WORDS, step)
            for (lesson in lessons) {
                val names = lesson.words.map { it.written }
                assertTrue("$names", names.size in 2..3)
                assertEquals("Même première lettre : $names", names.size, lesson.words.map { it.initial }.toSet().size)
                for (word in lesson.words) assertTrue("Pas de photo pour ${word.id}", word.pictureKey in PICTURE_RES)
            }
            val taught = lessons.flatMap { it.words }.map { it.id }
            assertEquals("Mot en double à l'étape $step", taught.size, taught.toSet().size)
            assertEquals("Étape $step", WordCatalog.all.filter { it.step == step && it.id !in NOT_TAUGHT }.map { it.id }.sorted(), taught.sorted())
        }
    }

    /** Retour d'un enfant de 4 ans : « île », « or », « ami » dès la première question, c'était trop. */
    @Test
    fun firstWordsStartWithTheEasiest() {
        val words = Lessons.inStep(SessionMode.WORDS, 1).flatMap { it.words }.map { it.id }
        assertEquals(listOf("lama", "mur", "sol"), words.take(3))
        for (id in listOf("ile", "or")) assertFalse(id, id in words)
    }

    @Test
    fun aNewLessonOnlyAsksWhatWasJustTaughtWithTwoChoices() {
        for (step in steps) {
            for (minutes in listOf(5, 7, 10)) {
                for (lesson in Lessons.inStep(SessionMode.SYLLABLES, step)) {
                    val taught = lesson.syllables.toSet()
                    val games = play(lesson, minutes)
                    assertTrue("On fabrique avant de reconnaître", games.first() is Exercise.SyllableSlideBlend)
                    val asked = games.map { ex ->
                        when (ex) {
                            is Exercise.SyllableSlideBlend -> ex.syllable
                            is Exercise.SyllableListenChoose -> {
                                assertEquals(2, ex.choices.size)
                                assertTrue("$ex", taught.containsAll(ex.choices))
                                ex.target
                            }
                            else -> error("Trop difficile la première fois : $ex")
                        }
                    }
                    assertEquals("Une syllabe oubliée", taught, asked.toSet())
                }
                for (lesson in Lessons.inStep(SessionMode.WORDS, step)) {
                    val taught = lesson.words.map { it.id }.toSet()
                    val games = play(lesson, minutes)
                    for (ex in games) {
                        when (ex) {
                            is Exercise.WordMatchPicture -> {
                                assertTrue("Léo doit lire avec l'enfant", ex.readAloud)
                                assertEquals(2, ex.choiceWordIds.size)
                                assertTrue("$ex", taught.containsAll(ex.choiceWordIds))
                            }
                            is Exercise.WordListenChoose -> {
                                assertEquals(2, ex.choiceWordIds.size)
                                assertTrue("$ex", taught.containsAll(ex.choiceWordIds))
                            }
                            is Exercise.WordBuildSyllables ->
                                assertEquals("Morceau de trop : $ex", WordCatalog.byId.getValue(ex.wordId).syllables.map { it.lowercase() }.sorted(), ex.tilePool.sorted())
                            else -> error("Trop difficile la première fois : $ex")
                        }
                    }
                    assertEquals("Un mot oublié", taught, games.mapNotNull { it.targetWordId }.toSet())
                }
            }
        }
    }

    @Test
    fun aLessonDoneAgainIsALittleHarder() {
        for (step in steps) {
            for (mode in listOf(SessionMode.SYLLABLES, SessionMode.WORDS)) {
                val again = Lessons.at(mode, step, Lessons.ROUND)
                assertEquals(Lessons.at(mode, step, 0).cards, again.cards)
                assertFalse(again.isGentle)
                val games = play(again, minutes = 10)
                assertEquals(7, games.size)
                assertEquals("Identifiants en double", games.size, games.map { it.id }.toSet().size)
                val choices = games.mapNotNull { ex ->
                    when (ex) {
                        is Exercise.SyllableListenChoose -> ex.choices.size
                        is Exercise.WordMatchPicture -> ex.choiceWordIds.size
                        is Exercise.WordListenChoose -> ex.choiceWordIds.size
                        else -> null
                    }
                }
                assertTrue("$mode étape $step : $choices", choices.isNotEmpty() && choices.all { it == 3 })
            }
        }
    }

    /** Avec deux choix, il n'y a aucun piège à retirer : à la deuxième erreur, Léo montre la réponse sans prétendre en enlever un. */
    @Test
    fun withTwoChoicesTheAnswerIsShownAtTheSecondMistake() {
        val ex = Exercise.WordListenChoose("w", "lama", listOf("lama", "velo"))
        val once = SessionEngine.submitChoice(SessionEngine.start(SessionMode.WORDS, listOf(ex)), "velo")
        assertEquals(FeedbackKind.TRY_AGAIN, once.feedback)
        val twice = SessionEngine.submitChoice(once.state, "velo")
        assertEquals(FeedbackKind.SHOW_ANSWER, twice.feedback)
        assertTrue(twice.state.revealCorrect)
    }

    @Test
    fun readingWithLeoNeverCountsAsKnowingTheLetters() {
        assertTrue(Exercise.WordMatchPicture("a", "velo", listOf("velo", "lama"), readAloud = true).targetGraphemeIds.isEmpty())
        assertTrue(Exercise.WordMatchPicture("b", "lama", listOf("velo", "lama")).targetGraphemeIds.isNotEmpty())
    }

    private fun path(mode: SessionMode, step: Int, done: List<Int> = emptyList()) = LessonPath(mode, Reading.at(step), mapOf(step to done))

    /** Refaite, une leçon devient plus difficile, elle seule : un doigt de quatre ans peut ouvrir la dernière par hasard, et les suivantes restent des découvertes. */
    @Test
    fun eachLessonGrowsOnItsOwn() {
        val mode = SessionMode.SYLLABLES
        val size = Lessons.count(mode, 1)
        fun next(vararg done: Int) = path(mode, 1, done.toList()).next()

        assertEquals(0, next().number)
        assertEquals("À la suite de celle qui vient d'être faite", 5, next(4).number)
        assertEquals("Refaire la première ne fait pas tout refaire", 3, next(1, 2, Lessons.ROUND).number)
        val lastByAccident = next(size - 1)
        assertEquals(0, lastByAccident.number)
        assertTrue(lastByAccident.isGentle)
        val twice = path(mode, 1, listOf(0, 2)).lessons
        assertEquals("Celles déjà faites, et elles seules, sont un peu plus difficiles", listOf(0, 2), twice.filterNot { it.isGentle }.map { it.rank })
        assertEquals(listOf(Lessons.ROUND, 1, Lessons.ROUND + 2, 3), twice.take(4).map { it.number })
        assertFalse("Tout est fait : on recommence, en plus difficile", path(mode, 1, (0 until size).shuffled()).next().isGentle)
        assertEquals("Faite trois fois", 3 * Lessons.ROUND, path(mode, 1, listOf(0, Lessons.ROUND, 2 * Lessons.ROUND)).lessons.first().number)

        assertEquals(listOf(0, 1, 2), path(mode, 1).nearby(ahead = 3).map { it.rank })
        assertEquals(setOf(0, 7, 1, 2, 3), path(mode, 1, listOf(0, 7)).nearby(ahead = 3).map { it.rank }.toSet())
        assertTrue(path(mode, 1, (0 until size).toList()).nearby(ahead = 3).none { it.isGentle })
    }

    /** Qui ne touche que le bouton vert n'ouvre jamais une leçon : les suivantes viennent à lui dès qu'il en connaît les lettres. */
    @Test
    fun lessonsOpenWithTheirLetters() {
        fun nearby(mode: SessionMode, step: Int, vararg worked: String) = path(mode, step).nearby(ahead = 3, worked = worked.toSet())
        assertEquals("ra ri ro et ar or ir, mais pas mu mé", listOf(0, 1, 2, 3, 9), nearby(SessionMode.SYLLABLES, 1, "r", "a", "i", "o", "m").map { it.number })
        for (step in steps) for (mode in listOf(SessionMode.SYLLABLES, SessionMode.WORDS)) {
            assertEquals("$mode, étape $step", Lessons.count(mode, step), nearby(mode, step, *Progression.stepOf(step).audible.toTypedArray()).size)
        }
    }

    /**
     * La flèche verte ne finit jamais une leçon : c'est ce que l'enfant a lu du premier coup, deux jours différents, qui lui enlève les deux cartes et la voix de Léo.
     * Avant cela, et dans les autres leçons, rien ne change.
     */
    @Test
    fun whatIsReadAloneOnTwoDaysStopsBeingGentle() {
        val reading = Reading.at(3)
        val first = Lessons.at(SessionMode.WORDS, 3, 0)
        val word = first.words.first()
        fun trace(day: Int, outcome: Outcome = Outcome.ALONE, skill: Skill = Skill.WORD, item: String = word.written) = GameTrace(SchoolLevel.CP, skill, (100 + day) * SpacedReview.DAY_MS, 20, outcome, item)
        fun review(vararg journal: GameTrace) = LessonPath(SessionMode.WORDS, reading, emptyMap(), journal.toList().daysAlone(Skill.WORD)).lessons.filterNot { it.isGentle }.map { it.step to it.rank }
        assertEquals(emptyList<Pair<Int, Int>>(), review())
        assertEquals("le même jour", emptyList<Pair<Int, Int>>(), review(trace(1), trace(1)))
        assertEquals("aidé le second jour", emptyList<Pair<Int, Int>>(), review(trace(1), trace(2, Outcome.HELPED)))
        assertEquals("une syllabe qui s'écrit pareil n'est pas un mot lu", emptyList<Pair<Int, Int>>(), review(trace(1, skill = Skill.SYLLABLE), trace(2, skill = Skill.SYLLABLE)))
        val read = review(trace(1), trace(2))
        assertTrue("$read", (first.step to first.rank) in read)
        for ((step, rank) in read) assertTrue("$step, $rank", word.id in Lessons.at(SessionMode.WORDS, step, rank).words.map { it.id })

        val journal = listOf(trace(1), trace(2))
        for (seed in 0 until 60) {
            val lesson = lessonToReview(SessionMode.WORDS, reading, emptyMap(), journal, emptySet(), Random(seed))
            val game = StepGenerator.buildSession(3, SessionMode.GUIDED, 5, emptyMap(), 200 * SpacedReview.DAY_MS, Random(seed), words = lesson, level = SchoolLevel.CP, reading = reading)
                .filterIsInstance<Exercise.WordMatchPicture>().first()
            assertEquals("${lesson.number} : $game", lesson.isGentle, game.readAloud)
            assertEquals("${lesson.number} : $game", if (lesson.isGentle) 2 else 3, game.answers!!.second.size)
        }
    }

    /** L'écran du choix les montre toutes sans défiler. */
    @Test
    fun theChoiceStaysOnOneScreen() {
        for (step in steps) for (mode in listOf(SessionMode.SYLLABLES, SessionMode.WORDS)) assertTrue("$mode, étape $step : ${Lessons.count(mode, step)}", Lessons.count(mode, step) in 2..20)
        val all = LessonPath(SessionMode.SYLLABLES, Reading.withSounds(Progression.graphemes.map { it.id }.toSet()), emptyMap())
        assertTrue(all.lessons.size > 60)
        for (lesson in all.lessons) assertTrue(all.around(lesson, 20).let { it.size == 20 && lesson in it })
    }

    /** Les leçons faites avant la 0.57 le restent, rangées dans les étapes d'aujourd'hui. */
    @Test
    fun lessonsDoneBeforeAreStillDone() {
        fun words(vararg done: Pair<Int, List<Int>>) = LessonsBefore057.today(SessionMode.WORDS, done.toMap())
        fun List<Int>.names(step: Int) = map { number -> Lessons.at(SessionMode.WORDS, step, number).words.map { it.id } }
        assertTrue(words().isEmpty())
        assertEquals("lama, mur et sol", mapOf(1 to listOf(0)), words(1 to listOf(0)))
        // Étape 3 d'avant, tout entière : elle couvre les étapes 3, 4 et 5.
        val third = words(3 to (0 until 12).toList())
        for (step in 3..5) assertEquals("Étape $step", Lessons.count(SessionMode.WORDS, step), third.getValue(step).size)
        assertTrue(third.getValue(5).names(5).flatten().contains("table"))
        assertEquals("Faites deux fois", listOf(0, Lessons.ROUND), words(1 to listOf(0, 4)).getValue(1))
        val syllables = LessonsBefore057.today(SessionMode.SYLLABLES, (1..6).associateWith { (0 until 40).toList() })
        // Les syllabes des étapes 5 (« bra ») et 11 (« mail ») n'existaient pas.
        assertEquals(steps - 5 - 11, syllables.keys.sorted())
    }

    @Test
    fun lessonsDoneSurviveStorageAndDamage() {
        val syllables = LessonTrack(1L, SessionMode.SYLLABLES, 1)
        val done = mapOf(syllables to listOf(0, 4, 2), LessonTrack(12L, SessionMode.WORDS, 3) to listOf(15))
        assertEquals(done, LessonsDoneFormat.read(LessonsDoneFormat.write(done)))
        assertEquals("Refaite : elle redevient la plus récente", listOf(4, 2, 0), done.finishing(syllables, 0)[syllables])
        assertTrue(LessonsDoneFormat.read(null).isEmpty())
        assertTrue(LessonsDoneFormat.read("").isEmpty())
        assertEquals(
            mapOf(LessonTrack(1L, SessionMode.WORDS, 2) to listOf(3, 5)),
            LessonsDoneFormat.read("abc,1:WORDS=2,1:AUTRE:1=2,1:WORDS:2=3.x.-1.3.5,1:WORDS:x=1"),
        )
    }

    private companion object {
        /** Trop rares ou trop courts pour une leçon ; l'imagier et l'abécédaire les gardent. */
        val NOT_TAUGHT = setOf("morse", "os", "iris", "ile", "or", "xylophone")
    }
}

package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.LessonCard
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.LessonTrack
import com.ivanherboch.klemo.data.LessonsDoneFormat
import com.ivanherboch.klemo.data.finishing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Contenu des leçons, et promesse faite à l'enfant : au premier tour, on ne lui demande que ce qu'il vient d'apprendre. */
class LessonsTest {
    private val steps = 1..Progression.LAST_STEP

    private fun firstRound(mode: SessionMode, step: Int): List<Lesson> = Lessons.roundOf(Lessons.at(mode, step, 0))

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
            val lessons = firstRound(SessionMode.SYLLABLES, step)
            val taught = lessons.flatMap { it.syllables }.map { it.written }
            assertEquals("Étape $step", StepContent.syllablesByStep.getValue(step).map { it.written }.sorted(), taught.sorted())
            for (lesson in lessons) {
                val names = lesson.syllables.map { it.written }
                assertTrue("$names", names.size in 2..3)
                assertEquals("S'entendent pareil : $names", names.size, lesson.syllables.map { it.spoken.lowercase() }.toSet().size)
                val vowels = lesson.syllables.map { it.vowelId }.toSet()
                assertFalse("« u » et « ou » ensemble : $names", "u" in vowels && "ou" in vowels)
            }
        }
    }

    @Test
    fun syllableExamplesReallyContainTheSyllable() {
        for (step in steps) {
            for (card in firstRound(SessionMode.SYLLABLES, step).flatMap { it.cards }) {
                val (syllable, example) = card as LessonCard.Syllable
                if (example == null) continue
                val pair = listOf(syllable.consonantId, syllable.vowelId)
                assertTrue("${syllable.written} absent de ${example.written}", example.graphemes.windowed(2).any { it == pair })
                assertTrue("Pas de photo pour ${example.id}", example.pictureKey in PICTURE_RES)
            }
        }
    }

    @Test
    fun wordsOfALessonNeverLookAlike() {
        for (step in steps) {
            val lessons = firstRound(SessionMode.WORDS, step)
            for (lesson in lessons) {
                val names = lesson.words.map { it.written }
                assertTrue("$names", names.size in 2..3)
                assertEquals("Même première lettre : $names", names.size, lesson.words.map { it.initial }.toSet().size)
                for (word in lesson.words) assertTrue("Pas de photo pour ${word.id}", word.pictureKey in PICTURE_RES)
            }
            val taught = lessons.flatMap { it.words }.map { it.id }
            assertEquals("Mot en double à l'étape $step", taught.size, taught.toSet().size)
            if (step > 1) assertEquals("Étape $step", WordCatalog.all.filter { it.step == step }.map { it.id }.sorted(), taught.sorted())
        }
    }

    /** Retour d'un enfant de 4 ans : « île », « or », « ami » dès la première question, c'était trop. */
    @Test
    fun firstWordsStartWithTheEasiest() {
        val words = firstRound(SessionMode.WORDS, 1).flatMap { it.words }.map { it.id }
        assertEquals(listOf("lama", "mur", "sol"), words.take(3))
        for (id in listOf("ile", "or")) assertFalse(id, id in words)
    }

    @Test
    fun firstRoundOnlyAsksWhatWasJustTaughtWithTwoChoices() {
        for (step in steps) {
            for (minutes in listOf(5, 7, 10)) {
                for (lesson in firstRound(SessionMode.SYLLABLES, step)) {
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
                            else -> error("Trop difficile au premier tour : $ex")
                        }
                    }
                    assertEquals("Une syllabe oubliée", taught, asked.toSet())
                }
                for (lesson in firstRound(SessionMode.WORDS, step)) {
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
                            else -> error("Trop difficile au premier tour : $ex")
                        }
                    }
                    assertEquals("Un mot oublié", taught, games.mapNotNull { it.targetWordId }.toSet())
                }
            }
        }
    }

    @Test
    fun secondRoundIsALittleHarder() {
        for (step in steps) {
            for (mode in listOf(SessionMode.SYLLABLES, SessionMode.WORDS)) {
                val size = Lessons.count(mode, step)
                val again = Lessons.at(mode, step, size)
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

    /** Un doigt de quatre ans peut ouvrir la dernière leçon par hasard : les suivantes ne doivent pas devenir difficiles pour autant. */
    @Test
    fun difficultyOnlyRisesOnceEveryLessonIsDone() {
        val mode = SessionMode.SYLLABLES
        val size = Lessons.count(mode, 1)
        fun next(vararg done: Int) = Lessons.next(mode, 1, done.toList())

        assertEquals(0, next().number)
        assertEquals("À la suite de celle qui vient d'être faite", 5, next(4).number)
        assertEquals("Refaire la première ne fait pas tout refaire", 3, next(1, 2, 0).number)
        val lastByAccident = next(size - 1)
        assertEquals(0, lastByAccident.number)
        assertTrue(lastByAccident.isGentle)
        assertFalse("Tout est fait : second tour", Lessons.next(mode, 1, (0 until size).shuffled()).isGentle)

        assertEquals(listOf(0, 1, 2), Lessons.nearby(mode, 1, emptyList(), ahead = 3).map { it.number })
        assertEquals(setOf(0, 7, 1, 2, 3), Lessons.nearby(mode, 1, listOf(0, 7), ahead = 3).map { it.number }.toSet())
        assertTrue(Lessons.nearby(mode, 1, (0 until size).toList(), ahead = 3).none { it.isGentle })
    }

    /** Qui ne touche que le bouton vert n'ouvre jamais une leçon : les suivantes viennent à lui dès qu'il en connaît les lettres. */
    @Test
    fun lessonsOpenWithTheirLetters() {
        fun nearby(mode: SessionMode, step: Int, vararg worked: String) = Lessons.nearby(mode, step, emptyList(), ahead = 3, worked = worked.toSet())
        assertEquals("ra ri ro et ar or ir, mais pas mu mé", listOf(0, 1, 2, 3, 9), nearby(SessionMode.SYLLABLES, 1, "r", "a", "i", "o", "m").map { it.number })
        assertEquals("toutes ses lettres", Lessons.count(SessionMode.SYLLABLES, 1), nearby(SessionMode.SYLLABLES, 1, *Progression.stepOf(1).graphemeIds.toTypedArray()).size)
        for (step in 1..Progression.LAST_STEP) for (mode in listOf(SessionMode.SYLLABLES, SessionMode.WORDS)) {
            assertEquals("$mode, étape $step", Lessons.count(mode, step), nearby(mode, step, *Progression.stepOf(step).graphemeIds.toTypedArray()).size)
        }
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
}

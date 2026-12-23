package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.feature.exercise.sayAnswer
import com.ivanherboch.klemo.feature.exercise.sayCorrect
import com.ivanherboch.klemo.feature.exercise.sayFewerChoices
import com.ivanherboch.klemo.feature.exercise.sayPrompt
import com.ivanherboch.klemo.feature.exercise.sayTryAgain
import com.ivanherboch.klemo.voice.SpeechSequence
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Règles de l'école que l'application ne doit jamais contredire ; leurs sources sont dans `docs/audit-pedagogique.md`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PedagogieTest {
    private val steps = 1..Progression.LAST_STEP

    private val consonantNames: Set<String> =
        Progression.graphemes.filter { it.isConsonant }.map { it.spoken }.toSet() +
            AlphabetContent.letters.filter { Progression.graphemeById[it.letter]?.isConsonant == true && it.letter != "y" }.map { it.spokenName } +
            AlphabetContent.spelled.values

    private fun sessions(step: Int): List<Exercise> = SessionMode.entries.flatMap { mode ->
        (0 until 30).flatMap { seed ->
            fun lesson(of: SessionMode): Lesson = Lessons.at(of, step, seed % (2 * Lessons.count(of, step)))
            StepGenerator.buildSession(step, mode, 10, emptyMap(), 0L, Random(seed), lesson(SessionMode.SYLLABLES), lesson(SessionMode.WORDS))
        }
    }

    @Test
    fun consonantsAndVowelsAreToldApart() {
        val vowels = Progression.graphemes.filterNot { it.isConsonant }.map { it.id }.toSet()
        assertTrue(vowels.containsAll(listOf("a", "e", "i", "o", "u", "y", "é", "è", "ou", "on", "an", "in", "un", "oi", "eau", "oin", "ien", "ail", "er:e")))
        assertTrue(vowels.none { it in listOf("l", "m", "r", "s", "ch", "gn", "ph", "qu", "ss", "tt", "s:z", "c:s", "x", "w", "h") })
    }

    /** Guide de maternelle : « un élève qui ne connaît que le nom de la lettre r peinera à comprendre que RO fait ro et non èr-o ». */
    @Test
    fun aConsonantNameIsOnlySaidWhenNamingTheLetter() = runTest {
        for (step in steps) {
            for (ex in sessions(step).distinctBy { it.withoutId() }) {
                // « Vé » est aussi la première syllabe de « vélo » : seule compte la syllabe demandée.
                val asked = when (ex) {
                    is Exercise.LetterPictureMatch, is Exercise.WordOddOneOut -> null
                    is Exercise.SyllableSlideBlend -> ex.syllable.spoken
                    is Exercise.SyllableListenChoose -> ex.target.spoken
                    is Exercise.SyllableBuild -> ex.target.spoken
                    else -> continue
                }
                val voice = S1RecordingVoice()
                with(SpeechSequence(voice)) {
                    sayPrompt(ex, reminder = false, onHighlight = {}, onSyllable = {})
                    sayTryAgain(ex)
                    sayFewerChoices(ex)
                    sayAnswer(ex)
                    sayCorrect(ex) { "Bravo !" }
                }
                val said = voice.plays.map { it.first.spoken }
                assertTrue("Nom de lettre dans $ex : $said", said.none { it in consonantNames && it != asked })
            }
        }
    }

    private fun Exercise.withoutId(): String = toString().replace(id, "")

    @Test
    fun consonantsAreRecognisedThroughAWordThatStartsTheSame() {
        for (step in steps) {
            for (ex in sessions(step).filterIsInstance<Exercise.LetterPictureMatch>()) {
                val grapheme = Progression.graphemeById.getValue(ex.graphemeId)
                if (!grapheme.isConsonant) continue
                assertTrue("Consonne cachée au milieu d'un mot : $ex", ex.isInitial)
                val reference = ex.referenceWordId
                assertNotNull("Mot-repère absent : $ex", reference)
                assertEquals("$ex", grapheme.soundId, StepContent.wordInitialSoundId(reference!!))
                assertFalse("Le mot-repère donne la réponse : $ex", reference in ex.choiceWordIds)
            }
        }
        val l = sessions(1).filterIsInstance<Exercise.LetterPictureMatch>().filter { it.graphemeId == "l" }
        assertEquals("Le même repère que dans l'abécédaire", setOf("lapin"), l.map { it.referenceWordId }.toSet())
    }

    /** Programme de maternelle : mots « transparents (sans doubles consonnes ni lettres muettes) ». */
    @Test
    fun firstWordsAreTransparent() {
        for (lesson in Lessons.roundOf(Lessons.at(SessionMode.WORDS, 1, 0))) {
            for (word in lesson.words) {
                assertTrue("Lettre muette : ${word.written}", word.silentIndices.isEmpty())
                assertTrue("Plusieurs lettres pour un son : ${word.written}", word.graphemes.all { it.length == 1 })
            }
        }
    }
}

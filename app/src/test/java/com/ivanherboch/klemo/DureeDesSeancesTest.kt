package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionLength
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.feature.exercise.sayCorrect
import com.ivanherboch.klemo.feature.exercise.sayPrompt
import com.ivanherboch.klemo.voice.Lips
import com.ivanherboch.klemo.voice.SpeechSequence
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Combien de temps dure vraiment une séance : les phrases enregistrées, bout à bout, et le geste de l'enfant. */
@OptIn(ExperimentalCoroutinesApi::class)
class DureeDesSeancesTest {
    private val known = HashMap<String, Long>()
    private fun lasts(text: String) = known.getOrPut(text) { (RecordedVoice.recordings.speech(text)?.lips?.size ?: 40) * Lips.STEP_MS.toLong() }

    private inner class TimedVoice(private val scope: CoroutineScope) : Voice {
        override val engineInfo = MutableStateFlow(VoiceEngineInfo())
        override val speaking = MutableStateFlow(false)
        private var job: Job? = null
        private fun during(ms: Long) {
            job?.cancel()
            speaking.value = true
            job = scope.launch { delay(ms); speaking.value = false }
        }
        override fun prepare() = Unit
        override fun refreshStatus() = Unit
        override fun setSpeechRate(rate: Float) = Unit
        override var breathMs = 0L
        override fun say(text: String) = during(lasts(text))
        override fun play(noise: Noise) = during(2_500L)
        override fun stop() = Unit
    }

    /** Le temps de chercher et de répondre, d'après un vrai historique de petite section ; les plus grands lisent et calculent avant de toucher. */
    private fun hand(ex: Exercise, level: SchoolLevel): Long = when (ex) {
        is Exercise.LineTrace -> 7_000L
        is Exercise.LetterTrace, is Exercise.DigitTrace -> 8_000L
        is Exercise.WriteSign -> 9_000L
        is Exercise.SyllableDrum -> 3_000L
        is Exercise.Arrange -> 2_500L * ex.goal + 1_000L
        is Exercise.SyllableBuild -> 5_000L
        is Exercise.WordBuildSyllables -> 7_000L
        is Exercise.SyllableSlideBlend -> 4_000L
        is Exercise.Recite -> 9_000L
        is Exercise.Look -> 1_500L
        is Exercise.Album -> 2_000L * ex.book.pages
        else -> if (level <= SchoolLevel.MOYENNE) 2_500L else 5_000L
    }

    /** Une erreur de temps en temps, et l'écran qui change. */
    private val between = 1_500L

    /** « C'est parti ! », et la fête à la fin. */
    private val around = 12_000L

    private suspend fun TestScope.lasts(ex: Exercise, level: SchoolLevel): Long {
        val voice = TimedVoice(this)
        val speech = SpeechSequence(voice)
        val from = currentTime
        for (page in 0 until if (ex is Exercise.Album) ex.book.pages else 1) speech.sayPrompt(ex, false, {}, {}, {}, page)
        if (ex !is Exercise.Look && ex !is Exercise.Album) speech.sayCorrect(ex) { "Bravo !" }
        voice.awaitIdle()
        return currentTime - from + hand(ex, level) + between
    }

    /** Ce que l'Espace parents annonce est ce que l'enfant vit, à une demi-minute près. */
    @Test
    fun theLengthTheParentsReadIsTheRealOne() = runTest {
        val told = mutableListOf<String>()
        for (level in SchoolLevel.entries) for (length in SessionLength.of(level)) {
            val sessions = (0 until 4).flatMap { seed ->
                listOf(SkillBook(), allSkillsAt(Difficulty.NORMAL)).map { StepGenerator.buildSession(level.maxStep.coerceAtMost(2), SessionMode.GUIDED, length.stored, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina", skills = it) }
            }
            val minutes = sessions.sumOf { session -> around + session.sumOf { lasts(it, level) } } / 60_000f / sessions.size
            if (minutes !in length.minutes - 0.5f..length.minutes + 0.5f) told += "$level, ${length.games} jeux : $minutes minutes au lieu de ${length.minutes}"
        }
        assertEquals("", told.joinToString("\n"))
    }
}

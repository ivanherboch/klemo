package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.*
import com.ivanherboch.klemo.feature.exercise.*
import com.ivanherboch.klemo.voice.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** La voix de Léo a de quoi dire chaque phrase que l'application peut composer : une seule qui manque, et l'enfant entendrait une autre voix, ou rien. */
class ToutEstEnregistreTest {
    private val missing = ConcurrentHashMap<String, String>()

    /** Une voix qui ne parle pas, mais retient ce qui n'est pas enregistré. */
    private inner class Listener(val where: String) : Voice {
        override val engineInfo = MutableStateFlow(VoiceEngineInfo())
        override val speaking = MutableStateFlow(false)
        override val activeItemId = MutableStateFlow<String?>(null)
        override val lastSource = MutableStateFlow(VoiceSource.NONE)
        override val speechRate = MutableStateFlow(Voice.DEFAULT_SPEECH_RATE)
        override fun prepare() = Unit
        override fun refreshStatus() = Unit
        override fun setSpeechRate(rate: Float) = Unit
        override fun stop() = Unit
        override fun play(item: VoiceItem, mode: PlaybackMode) {
            if (mode == PlaybackMode.SPEECH && !RecordedVoice.recordings.has(item.spoken)) missing.putIfAbsent(item.spoken, where)
        }
    }

    private fun assertNothingIsMissing() = assertEquals("Il manque ces enregistrements", emptyMap<String, String>(), missing.toMap())

    /** Tout ce que Léo peut dire dans ce jeu : consigne, rappel, encouragements, corrections. */
    private suspend fun sayAll(ex: Exercise, voice: Voice, level: SchoolLevel) {
        val s = SpeechSequence(voice)
        val pages = if (ex is Exercise.Album) ex.book.pages else 1
        for (page in 0 until pages) for (reminder in listOf(false, true)) s.sayPrompt(ex, reminder, {}, {}, {}, page)
        s.sayTryAgain(ex); s.sayFewerChoices(ex); s.sayAnswer(ex)
        s.sayCorrect(ex) { "Bravo !" }
        when (ex) {
            is Exercise.Arrange -> {
                for (piece in ex.pieces.indices) for (spot in 0 until ex.board.spots) {
                    s.sayMisplaced(ex, piece, spot)
                    for (n in 1..ex.goal) {
                        val placed = buildMap { put(piece, spot); var k = 0; while (size < n) { val p = 100 + k++; put(p, if (ex.board.isShared) spot else k) } }
                        runCatching { ex.said(piece, placed) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { s.say(it) }
                    }
                }
            }
            is Exercise.WriteSign -> {
                s.sayMissed(ex, SlateReading.Drawing, true) {}
                s.sayMissed(ex, SlateReading.Sign(ex.sign, mirrored = true), false) {}
            }
            is Exercise.PickCard -> { ex.names.forEach { s.say(it) } }
            is Exercise.Recite -> ex.items.forEach { s.say(it) }
            is Exercise.SyllableDrum -> OralWords.syllables(ex.wordId).forEach { s.say(it) }
            else -> Unit
        }
        ex.targetWordId?.let { WordCatalog.byId[it] }?.let { w -> w.syllables.forEach { voice.speakWordTile(w, it, "x") } }
    }

    /** Le même jeu selon les progrès de l'enfant : mot lu par Léo ou non, modèle montré ou non. */
    private fun variants(ex: Exercise): List<Exercise> = when (ex) {
        is Exercise.WordMatchPicture -> listOf(ex.copy(readAloud = true), ex.copy(readAloud = false))
        is Exercise.WriteSign -> listOf(ex.copy(shown = true), ex.copy(shown = false))
        else -> listOf(ex)
    }

    @Test
    fun everyGameOfEveryClass() {
        val jobs = SchoolLevel.entries.flatMap { level -> level.skills.map { level to it } }
        jobs.parallelStream().forEach { (level, skill) ->
            runTest {
                val voice = Listener("${level.name}/${skill.name}")
                for (round in 0 until ROUNDS) for (difficulty in Difficulty.entries) for (step in 1..level.maxStep) {
                    val name = NAMES[(step + skill.ordinal) % NAMES.size]
                    StepGenerator.buildSession(step, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(step + 100 * skill.ordinal + 100_000 * round), level = level, firstName = name, skills = allSkillsAt(difficulty), programme = setOf(skill))
                        .flatMap(::variants).forEach { sayAll(it, voice, level) }
                }
            }
        }
        assertNothingIsMissing()
    }

    @Test
    fun everyLetterSyllableAndWord() {
        val voice = Listener("mots")
        VoiceCatalog.all.forEach { voice.speak(it) }
        AlphabetContent.letters.forEach { voice.speakInstruction(it.spokenExample); voice.speakInstruction(it.heard) }
        AlphabetContent.letters.filter { it.letter in AlphabetContent.heldSounds }.forEach { voice.speakInstruction(it.soundAndExample) }
        for (word in WordCatalog.all) {
            voice.speakInstruction(word.spokenWithArticle)
            word.syllables.forEach { voice.speakWordTile(word, it, "x") }
        }
        NAMES.filter { it.isNotEmpty() }.forEach { voice.speakInstruction("Bonjour $it !") }
        assertNothingIsMissing()
    }

    private companion object {
        /** Plusieurs tirages par savoir-faire : un seul laisse passer les phrases rares. */
        const val ROUNDS = 4
        val NAMES = listOf("Lina", "Hugo", "Zoé", "Tom", "")
    }
}

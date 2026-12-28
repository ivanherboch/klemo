package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.content.WordTileAudio
import com.ivanherboch.klemo.content.soundAlone
import kotlinx.coroutines.delay

/** Suite de phrases et de sons dits l'un après l'autre, sans que Léo ne se coupe la parole. */
class SpeechSequence(private val voice: Voice) {
    private var first = true

    /** Reçoit tout ce qui est dit, à mesure ; un bruit y a son nom, entre crochets. */
    var onSaid: (String) -> Unit = {}

    private fun speak(text: String) {
        onSaid(text)
        voice.say(text)
    }

    private suspend fun pauseBetween(ms: Long = SENTENCE_PAUSE_MS + voice.breathMs) {
        if (!first) {
            voice.awaitIdle()
            delay(ms)
        }
        first = false
    }

    suspend fun say(text: String) {
        pauseBetween()
        speak(text)
    }

    /** Le son d'une voyelle ; d'une consonne, Léo ne dit rien ([soundAlone]). */
    suspend fun saySound(graphemeId: String) {
        soundAlone(graphemeId)?.let { say(it) }
    }

    /** Le nom de la lettre, comme dans l'abécédaire : « aime », « i grec ». */
    suspend fun sayName(graphemeId: String) {
        nameOf(graphemeId)?.let { say(it) }
    }

    suspend fun saySyllable(syllable: SyllableOption) = say(syllable.spoken)

    suspend fun sayWordTile(wordId: String, tile: String) {
        WordTileAudio.heard(wordId, tile)?.let { say(it) }
    }

    /** Dit un mot avec son article, comme sur les images : « un lama ». */
    suspend fun sayWord(wordId: String) {
        WordCatalog.byId[wordId]?.let { say(it.spokenWithArticle) }
    }

    /**
     * Lit un mot syllabe par syllabe : « la », « ma ». Un mot d'une seule syllabe est dit en entier.
     * [onSyllable] reçoit la syllabe qu'on entend, puis `null`.
     */
    suspend fun readSyllables(word: WordEntry, onSyllable: (Int?) -> Unit) {
        try {
            for (index in word.heardPieces) {
                pauseBetween(SYLLABLE_PAUSE_MS)
                onSyllable(index)
                speak(if (word.heardPieces.size == 1) word.spokenWithArticle else word.spokenPiece(index))
                voice.awaitIdle()
            }
        } finally {
            onSyllable(null)
        }
    }

    /** Lit un mot syllabe par syllabe, puis en entier : [onPiece] reçoit la syllabe qu'on entend, puis [WHOLE], puis `null`. D'une seule syllabe, il se dit d'un coup. */
    suspend fun readWord(word: WordEntry, onPiece: (Int?) -> Unit) {
        try {
            if (word.heardPieces.size > 1) for (index in word.heardPieces) {
                onPiece(index)
                say(word.spokenPiece(index))
                pause(SYLLABLE_PAUSE_MS)
            }
            onPiece(WHOLE)
            say(word.spokenWithArticle)
            pause(SYLLABLE_PAUSE_MS)
        } finally {
            onPiece(null)
        }
    }

    /** Les syllabes d'un mot des jeux d'oreille, l'une après l'autre ; [onSyllable] reçoit la syllabe qu'on entend, puis `null`. */
    suspend fun sayOralSyllables(wordId: String, onSyllable: (Int?) -> Unit = {}) {
        try {
            OralWords.syllables(wordId).forEachIndexed { index, syllable ->
                pauseBetween(ROBOT_PAUSE_MS)
                onSyllable(index)
                speak(syllable)
                voice.awaitIdle()
            }
        } finally {
            onSyllable(null)
        }
    }

    /** Un bruit enregistré, à sa place dans ce que dit Léo. */
    suspend fun playNoise(noise: Noise) {
        pauseBetween()
        onSaid("[${noise.spoken}]")
        voice.play(noise)
    }

    /** Attend la fin de ce qui vient d'être dit. */
    suspend fun finish() = voice.awaitIdle()

    /** Finit ce qui vient d'être dit, au plus en [atMostMs], puis se tait [ms] : la suite se dit sans attendre davantage. */
    suspend fun pause(ms: Long = SENTENCE_PAUSE_MS, atMostMs: Long = Voice.LONGEST_SPEECH_MS) {
        voice.awaitIdle(atMostMs)
        delay(ms)
        first = true
    }

    /**
     * Visite guidée : illumine chaque photo pendant que son nom est prononcé, sans article. Dans « un avion »,
     * la liaison ferait entendre « navion », alors que l'enfant doit écouter le début du mot.
     */
    suspend fun tourPictures(wordIds: List<String>, onHighlight: (String?) -> Unit) =
        tour(wordIds.mapNotNull { id -> WordCatalog.byId[id]?.let { id to it.spoken } }, onHighlight)

    /** La même visite sur des cartes qui ne sont pas toutes des photos : [onHighlight] reçoit le numéro de la carte. [noises] : le bruit de chacune, juste après son nom. */
    suspend fun tourCards(names: List<String>, onHighlight: (String?) -> Unit, noises: List<Noise> = emptyList()) =
        tour(names.mapIndexed { index, name -> index.toString() to name }, onHighlight, noises)

    private suspend fun tour(stops: List<Pair<String, String>>, onHighlight: (String?) -> Unit, noises: List<Noise> = emptyList()) {
        try {
            stops.forEachIndexed { index, (id, name) ->
                pauseBetween(PICTURE_PAUSE_MS + voice.breathMs)
                onHighlight(id)
                speak(name)
                voice.awaitIdle()
                noises.getOrNull(index)?.let {
                    playNoise(it)
                    voice.awaitIdle()
                }
            }
        } finally {
            onHighlight(null)
        }
    }

    companion object {
        /** Le morceau qu'on entend, quand Léo dit la syllabe ou le mot en entier. */
        const val WHOLE = -1

        private const val SENTENCE_PAUSE_MS = 180L
        private const val PICTURE_PAUSE_MS = 150L
        private const val SYLLABLE_PAUSE_MS = 260L

        /** Assez long pour bien séparer les syllabes, assez court pour qu'un enfant les réunisse. */
        private const val ROBOT_PAUSE_MS = 320L
    }
}

package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.content.TileAudio
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.content.WordTileAudio
import kotlinx.coroutines.delay

/** Suite de phrases et de sons dits l'un après l'autre, sans que Léo ne se coupe la parole. */
internal class SpeechSequence(private val voice: Voice) {
    private var first = true

    private suspend fun pauseBetween(ms: Long = SENTENCE_PAUSE_MS) {
        if (!first) {
            voice.awaitIdle()
            delay(ms)
        }
        first = false
    }

    suspend fun say(text: String) {
        pauseBetween()
        voice.speakInstruction(text, "s_tts_${text.hashCode()}")
    }

    /**
     * Le son d'une voyelle. Une consonne n'a pas de son qu'on puisse dire seul : Léo ne dit rien,
     * car entendre « aime, a » avant « ma » ferait croire à l'enfant que M et A se lisent « aima ».
     */
    suspend fun saySound(graphemeId: String) {
        val def = Progression.graphemeById[graphemeId]?.takeUnless { it.isConsonant } ?: return
        pauseBetween()
        voice.speak(def.toVoiceItem("s_clip_$graphemeId"))
    }

    /** Le nom de la lettre, comme dans l'abécédaire : « aime », « i grec ». */
    suspend fun sayName(graphemeId: String) {
        if (graphemeId == Progression.SILENT_H) {
            pauseBetween()
            voice.speakInstruction(SILENT_H_SPOKEN, SILENT_H_ID)
            return
        }
        val def = Progression.graphemeById[graphemeId] ?: return
        pauseBetween()
        voice.speak(def.toNameItem("s_clip_$graphemeId"))
    }

    suspend fun saySyllable(syllable: SyllableOption) {
        pauseBetween()
        voice.speak(syllable.toVoiceItem(syllableVoiceId(syllable)))
    }

    suspend fun sayWordTile(wordId: String, tile: String) {
        when (val audio = WordTileAudio.of(wordId, tile)) {
            is TileAudio.Clip -> saySound(audio.graphemeId)
            is TileAudio.Tts -> say(audio.spoken)
        }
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
            word.syllables.forEachIndexed { index, syllable ->
                pauseBetween(SYLLABLE_PAUSE_MS)
                onSyllable(index)
                val id = "s_read_${word.id}_$index"
                if (word.syllables.size == 1) voice.speakInstruction(word.spokenWithArticle, id) else voice.speakWordTile(word, syllable, clipId = id)
                voice.awaitIdle()
            }
        } finally {
            onSyllable(null)
        }
    }

    /** Les syllabes d'un mot des jeux d'oreille, l'une après l'autre ; [onSyllable] reçoit la syllabe qu'on entend, puis `null`. */
    suspend fun sayOralSyllables(wordId: String, onSyllable: (Int?) -> Unit = {}) {
        try {
            OralWords.syllables(wordId).forEachIndexed { index, syllable ->
                pauseBetween(ROBOT_PAUSE_MS)
                onSyllable(index)
                voice.speakInstruction(syllable, "s_oral_${wordId}_$index")
                voice.awaitIdle()
            }
        } finally {
            onSyllable(null)
        }
    }

    /** Un bruit enregistré, à sa place dans ce que dit Léo. */
    suspend fun playNoise(noise: Noise) {
        pauseBetween()
        voice.play(noise)
    }

    /** Attend la fin de ce qui vient d'être dit. */
    suspend fun finish() = voice.awaitIdle()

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
                pauseBetween(PICTURE_PAUSE_MS)
                onHighlight(id)
                voice.speakInstruction(name, "s_tour_$id")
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
        const val SILENT_H_ID = "s_silent_h"
        private const val SENTENCE_PAUSE_MS = 180L
        private const val PICTURE_PAUSE_MS = 150L
        private const val SYLLABLE_PAUSE_MS = 260L

        /** Assez long pour bien séparer les syllabes, assez court pour qu'un enfant les réunisse. */
        private const val ROBOT_PAUSE_MS = 320L

        fun syllableVoiceId(syllable: SyllableOption): String = "s_syl_${syllable.written}"
    }
}

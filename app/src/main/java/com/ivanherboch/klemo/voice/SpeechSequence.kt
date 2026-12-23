package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.AlphabetContent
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

    suspend fun sayGrapheme(graphemeId: String) {
        if (graphemeId == Progression.SILENT_H) {
            pauseBetween()
            voice.speakInstruction(SILENT_H_SPOKEN, SILENT_H_ID)
            return
        }
        val def = Progression.graphemeById[graphemeId] ?: return
        pauseBetween()
        voice.speak(def.toVoiceItem("s_clip_$graphemeId"))
    }

    /** « La lettre… » appelle son nom, comme dans l'abécédaire : « i grec », là où [sayGrapheme] dirait le son « i ». */
    suspend fun sayLetterOrSound(graphemeId: String) {
        val letter = AlphabetContent.byLetter[graphemeId]
        if (letter == null || graphemeId == Progression.SILENT_H) return sayGrapheme(graphemeId)
        pauseBetween()
        voice.speak(letter.toVoiceItem("s_clip_$graphemeId"))
    }

    suspend fun saySyllable(syllable: SyllableOption) {
        pauseBetween()
        voice.speak(syllable.toVoiceItem(syllableVoiceId(syllable)))
    }

    suspend fun sayWordTile(wordId: String, tile: String) {
        when (val audio = WordTileAudio.of(wordId, tile)) {
            is TileAudio.Clip -> sayGrapheme(audio.graphemeId)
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

    /** Attend la fin de ce qui vient d'être dit. */
    suspend fun finish() = voice.awaitIdle()

    /** Visite guidée : illumine chaque photo pendant que son nom est prononcé. */
    suspend fun tourPictures(wordIds: List<String>, onHighlight: (String?) -> Unit) {
        try {
            for (wordId in wordIds) {
                val word = WordCatalog.byId[wordId] ?: continue
                pauseBetween(PICTURE_PAUSE_MS)
                onHighlight(wordId)
                voice.speakInstruction(word.spokenWithArticle, "s_tour_$wordId")
                voice.awaitIdle()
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

        fun syllableVoiceId(syllable: SyllableOption): String = "s_syl_${syllable.written}"
    }
}

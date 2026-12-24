package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.content.GraphemeDef
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.content.TileAudio
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.content.WordTileAudio

/** Le « h » n'a pas de son : Léo dit son nom et explique qu'il se tait. */
const val SILENT_H_SPOKEN = "hache, la lettre muette"

/** Fait dire [item] à Léo avec le texte vérifié du contenu pédagogique. */
fun Voice.speak(item: VoiceItem) = play(item, PlaybackMode.TTS_PLAIN, item.spoken)

/** Fait entendre un bruit enregistré ; jamais remplacé par la voix, qui donnerait la réponse. */
fun Voice.play(noise: Noise) =
    play(VoiceItem(id = "s_${noise.clipKey}", category = VoiceCategory.SOUND, written = noise.spoken, spoken = noise.spoken, clipKey = noise.clipKey), PlaybackMode.CLIP_ONLY)

/** [written] : ce que l'enfant voit quand il entend ce son, par défaut le graphème lui-même. */
fun GraphemeDef.toVoiceItem(id: String, written: String = display): VoiceItem =
    VoiceItem(id = id, category = VoiceCategory.SOUND, written = written, spoken = spoken, clipKey = soundId)

/**
 * Nom de ce qui est écrit : « aime » pour M, « deux aile » pour LL. Un groupe de lettres sans nom, comme « ch » ou « ou »,
 * est dit par son son.
 */
fun GraphemeDef.toNameItem(id: String): VoiceItem {
    val name = AlphabetContent.spelled[this.id] ?: AlphabetContent.byLetter[this.id]?.spokenName ?: spoken
    return toVoiceItem(id).copy(spoken = name)
}

fun AlphabetLetter.toVoiceItem(id: String): VoiceItem =
    VoiceItem(id = id, category = VoiceCategory.SOUND, written = letter, spoken = spokenName, clipKey = soundId)

fun SyllableOption.toVoiceItem(id: String): VoiceItem =
    VoiceItem(id = id, category = VoiceCategory.SYLLABLE, written = written, spoken = spoken)

fun WordEntry.toVoiceItem(id: String): VoiceItem =
    VoiceItem(id = id, category = VoiceCategory.WORD, written = written, spoken = spokenWithArticle)

/** Prononce un morceau de [word] comme il s'entend dans ce mot. */
fun Voice.speakWordTile(word: WordEntry, tile: String, clipId: String, ttsId: String = clipId) {
    when (val audio = WordTileAudio.of(word.id, tile)) {
        is TileAudio.Clip -> Progression.graphemeById[audio.graphemeId]?.let { speak(it.toVoiceItem(clipId, written = tile)) }
        is TileAudio.Tts -> speakInstruction(audio.spoken, ttsId)
    }
}

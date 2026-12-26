package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.GraphemeDef
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.content.WordTileAudio

/** Le « h » n'a pas de son : Léo dit son nom et explique qu'il se tait. */
const val SILENT_H_SPOKEN = "hache, la lettre muette"

/**
 * Nom de ce qui est écrit : « aime » pour M, « deux aile » pour LL. Un groupe de lettres sans nom, comme « ch » ou « ou »,
 * est dit par son son.
 */
val GraphemeDef.spokenName: String get() = AlphabetContent.spelled[id] ?: AlphabetContent.byLetter[id]?.spokenName ?: spoken

/** Prononce un morceau de [word] comme il s'entend dans ce mot. */
fun Voice.sayTile(word: WordEntry, tile: String) = say(WordTileAudio.of(word.id, tile).spoken)

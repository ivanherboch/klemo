package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.GraphemeDef
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.content.WordTileAudio

/** Le « h » n'a pas de son : Léo dit son nom et explique qu'il se tait. */
const val SILENT_H_SPOKEN = "hache, la lettre muette"

/**
 * Nom de ce qui est écrit : « aime » pour M, « deux aile » pour LL. Un groupe de lettres sans nom, comme « ch » ou « ou »,
 * est dit par son son.
 */
val GraphemeDef.spokenName: String get() = AlphabetContent.spelled[id] ?: AlphabetContent.byLetter[id]?.spokenName ?: spoken

/** Ce que Léo dit pour nommer le graphème [id], « h » compris. */
fun nameOf(id: String): String? = if (id == Progression.SILENT_H) SILENT_H_SPOKEN else Progression.graphemeById[id]?.spokenName

/** Le morceau de rang [index], comme il s'entend dans le mot : « zon » dans « maison », « nane » dans « banane ». */
fun WordEntry.spokenPiece(index: Int): String = WordTileAudio.piece(this, index)

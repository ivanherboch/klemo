package com.ivanherboch.klemo.voice

import java.util.zip.CRC32

/** Où se trouve un enregistrement dans le fichier de la voix, en octets, et son numéro dans la liste. */
internal data class Recording(val start: Int, val size: Int, val rank: Int = 0)

/** Une phrase prête à jouer : le son, et la forme des lèvres tout du long. */
internal class Speech(val sound: ByteArray, val lips: Lips)

/** Un morceau de phrase déjà enregistré, et le silence à laisser après lui. */
internal data class SpokenPiece(val recording: Recording, val pauseMs: Int)

/**
 * Tout ce que Léo dit, enregistré d'avance avec la voix [VOICE_NAME] (`scripts/voix/README.md` explique comment).
 *
 * Presque toutes les phrases sont enregistrées d'un bloc. Seules celles où des nombres varient sont assemblées, comme une annonce de gare :
 * « Quel signe va entre », « trente-huit », « et cinquante-deux ? ». [index] associe à chaque texte son enregistrement ; [read] le lit, et [tracks] sait
 * comment les lèvres y bougent.
 */
internal class Recordings(private val index: Map<String, Recording>, private val tracks: LipTracks, private val read: (Recording) -> ByteArray) {
    /** Vrai si [text] peut se dire en entier. */
    fun has(text: String): Boolean = cut(text) != null

    /** L'empreinte de ce qu'on entend pour [text] : elle change dès qu'un de ses enregistrements est refait. */
    fun print(text: String): Int? = cut(text)?.let { pieces -> CRC32().apply { pieces.forEach { update(read(it.recording)) } }.value.toInt() }

    /** [text] prêt à jouer, ou null s'il en manque un morceau. */
    fun speech(text: String): Speech? {
        val packets = mutableListOf<ByteArray>()
        var lips = byteArrayOf()
        for (piece in cut(text) ?: return null) {
            val sound = packetsOf(read(piece.recording))
            val pause = piece.pauseMs / OggOpus.PACKET_MS
            packets += sound
            repeat(pause) { packets += OggOpus.SILENCE }
            // Un pas des lèvres dure exactement un paquet : le son et la bouche ne peuvent pas se décaler.
            lips += tracks.read(piece.recording.rank, sound.size) + ByteArray(pause)
        }
        return Speech(OggOpus.file(packets), Lips(lips))
    }

    /** [text] coupé en aussi peu d'enregistrements que possible, de préférence là où il y a une virgule ou un point ; null s'il manque un mot. */
    fun cut(text: String): List<SpokenPiece>? {
        val words = wordsOf(text)
        if (words.isEmpty()) return null
        // best[i] : la meilleure façon de dire les mots à partir du i-ème.
        val best = arrayOfNulls<Way>(words.size + 1)
        best[words.size] = Way(0f, null, null)
        for (from in words.indices.reversed()) {
            val said = StringBuilder()
            for (to in from until words.size) {
                val word = words[to]
                val rest = best[to + 1]
                if (rest != null) {
                    val tone = word.tone(isLast = to == words.lastIndex)
                    find(said.toString() + word.text, tone)?.let { (recording, penalty) ->
                        val cost = 1f + penalty + rest.cost + if (word.mark == null && to < words.lastIndex) IN_ONE_BREATH else 0f
                        if (cost < (best[from]?.cost ?: Float.MAX_VALUE)) best[from] = Way(cost, SpokenPiece(recording, if (to == words.lastIndex) 0 else word.pauseMs), rest)
                    }
                }
                said.append(word.text).append(word.mark?.toString().orEmpty()).append(' ')
            }
        }
        return best[0]?.let { way -> generateSequence(way) { it.rest }.mapNotNull { it.piece }.toList() }
    }

    /** L'enregistrement de [said] dit sur le ton [tone], ou à défaut sur un autre. */
    private fun find(said: String, tone: Char): Pair<Recording, Float>? {
        index[said + tone]?.let { return it to 0f }
        return TONES.firstNotNullOfOrNull { index[said + it] }?.let { it to OTHER_TONE }
    }

    private class Way(val cost: Float, val piece: SpokenPiece?, val rest: Way?)

    /** Un mot et la ponctuation qui le suit. */
    private class Word(val text: String, val mark: Char?) {
        /** Au milieu d'une phrase, la voix reste en l'air, comme sur une virgule ; à la fin, elle retombe. */
        fun tone(isLast: Boolean): Char = when (mark) {
            null -> if (isLast) '.' else ','
            ':' -> ','
            else -> mark
        }

        val pauseMs: Int get() = when (mark) {
            null -> 0
            ',' -> 100
            ':' -> 200
            else -> 300
        }
    }

    companion object {
        /** Le nom de la voix qui a tout enregistré, montré aux parents. En changer remet le banc d'écoute à zéro. */
        const val VOICE_NAME = "Clara"

        /** Les textes, puis les sons bout à bout, dans `assets`. */
        const val INDEX_FILE = "voix/leo.txt"
        const val SOUNDS_FILE = "voix/leo.bin"

        /** Les textes où le contrôle automatique hésite, le plus douteux d'abord (`scripts/voix/douteux.py`) : le banc d'écoute les propose en premier. */
        const val DOUBTFUL_FILE = "voix/douteux.txt"

        private const val TONES = ".!,?"
        private const val OTHER_TONE = 0.3f

        /** Couper là où rien ne marque de pause s'entend un peu : à éviter si l'on peut couper ailleurs. */
        private const val IN_ONE_BREATH = 0.5f

        private const val MARKS = ".!?,:"

        /** « Où est la « Pomme » ? » devient « où », « est », « la », « pomme » suivi de « ? ». */
        private fun wordsOf(text: String): List<Word> {
            val words = mutableListOf<Word>()
            for (chunk in text.replace('…', '.').replace(';', ',').replace(QUOTES, " ").lowercase().split(' ')) {
                val word = chunk.trimEnd { it in MARKS }
                val mark = chunk.lastOrNull()?.takeIf { it in MARKS }
                when {
                    word.isNotEmpty() -> words += Word(word, mark)
                    mark != null && words.isNotEmpty() -> words[words.lastIndex] = Word(words.last().text, mark)
                }
            }
            return words
        }

        private val QUOTES = Regex("[«»\\u00A0\\u202F]")

        /** Une ligne par texte, « texte, tabulation, taille en octets » ; un texte sans taille se dit comme le précédent. */
        fun parseIndex(lines: Sequence<String>): Map<String, Recording> = buildMap(EXPECTED) {
            var last = Recording(0, 0, rank = -1)
            for (line in lines) {
                val tab = line.indexOf('\t')
                if (tab >= 0) last = Recording(last.start + last.size, line.substring(tab + 1).toInt(), last.rank + 1)
                put(if (tab >= 0) line.substring(0, tab) else line, last)
            }
        }

        private const val EXPECTED = 12_000

        /** Chaque paquet est précédé de sa taille : un octet, ou deux au-delà de 251. */
        fun packetsOf(bytes: ByteArray): List<ByteArray> = buildList {
            var at = 0
            while (at < bytes.size) {
                val first = bytes[at++].toInt() and 0xFF
                val size = if (first < LONG_PACKET) first else first + 4 * (bytes[at++].toInt() and 0xFF)
                add(bytes.copyOfRange(at, at + size))
                at += size
            }
        }

        private const val LONG_PACKET = 252
    }
}

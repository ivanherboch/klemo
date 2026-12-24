package com.ivanherboch.klemo.content

import java.text.Normalizer

/**
 * Une lettre du prénom à écrire : on la copie telle qu'elle est écrite ([shown], « é »), Léo la lit sans son accent ([letter], « e »).
 * [part] : son rang dans un prénom composé, 0 pour « Jean », 1 pour « Baptiste ».
 */
data class NameLetter(val letter: AlphabetLetter, val shown: String, val part: Int = 0)

/** Les lettres du prénom, dans l'ordre où on les écrit. Vide pour un prénom écrit dans un autre alphabet. */
fun nameToWrite(name: String): List<NameLetter> =
    Normalizer.normalize(name.lowercase().replace("œ", "oe").replace("æ", "ae"), Normalizer.Form.NFC).split('-', ' ').filter { it.isNotEmpty() }.flatMapIndexed { part, word ->
        word.mapNotNull { shown ->
            AlphabetContent.byLetter[Normalizer.normalize(shown.toString(), Normalizer.Form.NFD).take(1)]?.let { NameLetter(it, shown.toString(), part) }
        }
    }

/** Ce que Léo lit sur l'ardoise magique. */
sealed interface SlateReading {
    /** [mirrored] : elle regarde de l'autre côté, comme souvent à cet âge. */
    data class Letter(val letter: AlphabetLetter, val mirrored: Boolean = false) : SlateReading
    data class Digit(val digit: Int) : SlateReading

    /** Ni lettre ni chiffre : un dessin, plusieurs lettres à la fois. */
    data object Drawing : SlateReading

    /** Sans doute une lettre, mais laquelle ? Léo ne devine pas. */
    data object Unsure : SlateReading
}

/**
 * [settled] : Léo peut lire tout de suite. Sinon l'enfant n'a peut-être pas fini : un I devient un L, puis un E.
 */
data class SlateGuess(val reading: SlateReading, val settled: Boolean)

/**
 * Ce que Léo dit d'un tracé. Il se tait plutôt que de se tromper : dire « S » devant un Z apprendrait une erreur.
 * [expected] : la prochaine lettre du prénom ; sachant laquelle on essaie d'écrire, Léo la reconnaît même maladroite.
 */
fun InkReader.guess(ink: Ink, expected: AlphabetLetter? = null): SlateGuess {
    val straight = scores(ink)
    val best = straight.indices.maxBy { straight[it] }
    val hoped = expected?.let { InkReader.SIGNS.indexOf(it.letter) } ?: -1
    if (hoped >= 0 && straight[hoped] >= HOPED) {
        return SlateGuess(SlateReading.Letter(expected!!), settled = straight[hoped] >= CERTAIN)
    }
    val turned = scores(ink.mirrored())
    val isDigit = best in FIRST_DIGIT until InkReader.SIGNS.length
    // Un S à l'envers ressemble à un 2 : si on attend un S, c'en est un.
    if (hoped >= 0 && turned[hoped] >= CLEAR && (isDigit || straight[best] < CLEAR)) {
        return SlateGuess(SlateReading.Letter(expected!!, mirrored = true), settled = false)
    }
    if (best < InkReader.SIGNS.length && straight[best] >= CLEAR) {
        val sign = InkReader.SIGNS[best].toString()
        val reading = if (isDigit) SlateReading.Digit(sign.toInt()) else SlateReading.Letter(AlphabetContent.byLetter.getValue(sign))
        return SlateGuess(reading, settled = straight[best] >= CERTAIN && sign !in UNFINISHED)
    }
    val back = turned.indices.maxBy { turned[it] }
    val nothingElse = best == InkReader.SIGNS.length || straight[best] < 0.5f
    if (nothingElse && turned[back] >= CERTAIN && InkReader.SIGNS.getOrNull(back)?.toString() in ONE_WAY) {
        return SlateGuess(SlateReading.Letter(AlphabetContent.byLetter.getValue(InkReader.SIGNS[back].toString()), mirrored = true), settled = false)
    }
    return SlateGuess(if (best == InkReader.SIGNS.length) SlateReading.Drawing else SlateReading.Unsure, settled = false)
}

private const val FIRST_DIGIT = 26

/** Confiance qu'il faut à Léo : pour la lettre attendue, pour une autre, et pour lire sans attendre. Réglées avec `scripts/lecteur/evaluate.py`. */
private const val HOPED = 0.15f
private const val CLEAR = 0.6f
private const val CERTAIN = 0.85f

/** Avec un trait de plus, ces signes en deviennent un autre. */
private val UNFINISHED = setOf("c", "d", "f", "i", "l", "n", "o", "p", "t", "u", "v", "1", "3")

/** Les lettres qui ont un sens : retournées, elles ne s'écrivent plus pareil et n'en deviennent pas une autre. */
private val ONE_WAY = setOf("b", "c", "d", "e", "f", "g", "k", "n", "q", "r", "s")

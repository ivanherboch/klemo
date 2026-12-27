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

/** Ce qui s'écrit ou se dessine d'un geste sur l'ardoise, et que Léo sait reconnaître. */
sealed interface InkSign {
    data class Letter(val letter: AlphabetLetter) : InkSign
    data class Digit(val digit: Int) : InkSign
    data class Shape(val form: Form) : InkSign
}

/** « la lettre bé », « le chiffre trois », « un carré ». */
val InkSign.spoken: String
    get() = when (this) {
        is InkSign.Letter -> "la lettre ${letter.spokenName}"
        is InkSign.Digit -> "le chiffre ${numberWord(digit)}"
        is InkSign.Shape -> "un ${form.spoken}"
    }

/** Le modèle que Léo trace à la craie, dans [LetterStrokes]. */
val InkSign.model: String
    get() = when (this) {
        is InkSign.Letter -> letter.letter
        is InkSign.Digit -> digit.toString()
        is InkSign.Shape -> form.sign
    }

/** Sa place dans [InkReader.SIGNS] : un disque se trace comme un O, un rectangle a quatre côtés comme un carré. */
private val InkSign.rank: Int
    get() = InkReader.SIGNS.indexOf(
        when (this) {
            is InkSign.Letter -> letter.letter.single()
            is InkSign.Digit -> digit.digitToChar()
            is InkSign.Shape -> when (form) {
                Form.SQUARE, Form.RECTANGLE -> InkReader.SQUARE
                Form.TRIANGLE -> InkReader.TRIANGLE
                Form.DISC -> 'o'
            }
        },
    )

/** Ce que Léo lit sur l'ardoise magique. */
sealed interface SlateReading {
    /**
     * [mirrored] : le signe regarde de l'autre côté, comme souvent à cet âge.
     * [twin] : un autre signe qui s'écrit presque pareil. Léo nomme alors les deux, plutôt que de choisir au hasard.
     */
    data class Sign(val sign: InkSign, val mirrored: Boolean = false, val twin: InkSign? = null) : SlateReading

    /** Ni lettre, ni chiffre, ni forme : un dessin, plusieurs lettres à la fois. */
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
 * [expected] : ce que l'enfant essaie d'écrire, s'il suit une consigne ; Léo le reconnaît alors même maladroit.
 */
fun InkReader.guess(ink: Ink, expected: InkSign? = null): SlateGuess {
    val straight = scores(ink)
    val ranked = straight.indices.sortedByDescending { straight[it] }
    val (best, second) = ranked
    val hoped = expected?.rank ?: -1
    val turned by lazy(LazyThreadSafetyMode.NONE) { scores(ink.mirrored()) }
    // D'abord dans un miroir : un « b » écrit à la place d'un « d » lui ressemble assez pour être accepté, et l'enfant croirait l'avoir bien tourné.
    val sign = InkReader.SIGNS.getOrElse(hoped) { ' ' }
    if (sign in ONE_WAY && turned[hoped] >= CLEAR && turned[hoped] > straight[hoped] * if (sign in TWO_WAY_TWINS) TWIN_TURNED_MORE else TURNED_MORE) {
        return SlateGuess(SlateReading.Sign(expected!!, mirrored = true), settled = false)
    }
    if (hoped >= 0 && (straight[hoped] >= HOPED || (best to hoped) in SAME_DRAWING && straight[best] >= CLEAR)) {
        return SlateGuess(SlateReading.Sign(expected!!.fitting(ink)), settled = straight[hoped] >= CERTAIN)
    }
    // Un S à l'envers ressemble à un 2, un P à un 9 : si on attend un S, c'en est un.
    if (hoped >= 0 && turned[hoped] >= CLEAR && (straight[best] < CLEAR || (best to hoped) in TURNED)) {
        return SlateGuess(SlateReading.Sign(expected!!, mirrored = true), settled = false)
    }
    val none = InkReader.SIGNS.length
    if (best < none && second < none && straight[second] >= TWIN && straight[best] + straight[second] >= CLEAR) {
        return SlateGuess(SlateReading.Sign(signAt(best, ink), twin = signAt(second, ink)), settled = false)
    }
    if (best < none && straight[best] >= CLEAR) {
        val seen = InkReader.SIGNS[best]
        return SlateGuess(SlateReading.Sign(signAt(best, ink), twin = InkSign.Shape(Form.DISC).takeIf { seen == 'o' }), settled = straight[best] >= CERTAIN && seen !in UNFINISHED)
    }
    val back = turned.indices.maxBy { turned[it] }
    if ((best == none || straight[best] < 0.5f) && turned[back] >= CERTAIN && InkReader.SIGNS.getOrElse(back) { ' ' } in ONE_WAY) {
        return SlateGuess(SlateReading.Sign(signAt(back, ink), mirrored = true), settled = false)
    }
    return SlateGuess(if (best == none) SlateReading.Drawing else SlateReading.Unsure, settled = false)
}

private fun signAt(rank: Int, ink: Ink): InkSign = when (val sign = InkReader.SIGNS[rank]) {
    InkReader.SQUARE -> InkSign.Shape(if (ink.squareness() >= SQUARE_ENOUGH) Form.SQUARE else Form.RECTANGLE)
    InkReader.TRIANGLE -> InkSign.Shape(Form.TRIANGLE)
    in '1'..'9' -> InkSign.Digit(sign.digitToInt())
    else -> InkSign.Letter(AlphabetContent.byLetter.getValue(sign.toString()))
}

/** Un carré tout en longueur est un rectangle, un rectangle aux côtés pareils un carré : entre les deux, c'est ce que l'enfant a voulu faire. */
private fun InkSign.fitting(ink: Ink): InkSign = when (this) {
    InkSign.Shape(Form.SQUARE) -> if (ink.squareness() >= ALMOST_SQUARE) this else InkSign.Shape(Form.RECTANGLE)
    InkSign.Shape(Form.RECTANGLE) -> if (ink.squareness() <= TOO_SQUARE) this else InkSign.Shape(Form.SQUARE)
    else -> this
}

/** Confiance qu'il faut à Léo : pour le signe attendu, pour un autre, et pour lire sans attendre. Réglées avec `scripts/lecteur/evaluate.py`. */
private const val HOPED = 0.05f
private const val CLEAR = 0.5f
private const val CERTAIN = 0.85f

/** Combien de fois mieux un signe doit se lire dans un miroir pour qu'on le dise à l'envers ; un peu moins pour b, d, p et q, qui sont le même dessin tourné. */
private const val TURNED_MORE = 1.5f
private const val TWIN_TURNED_MORE = 1.2f
private const val TWO_WAY_TWINS = "bdpq"

/** Un deuxième signe presque aussi plausible : Léo nomme les deux, comme le S et le cinq, ou le I et le l minuscule. */
private const val TWIN = 0.15f

/** Rapport des côtés : pour nommer un carré, pour l'accepter quand on l'a demandé, et au-delà duquel un rectangle n'en est plus un. */
private const val SQUARE_ENOUGH = 0.78f
private const val ALMOST_SQUARE = 0.6f
private const val TOO_SQUARE = 0.9f

private fun pairs(vararg signs: String): Set<Pair<Int, Int>> = signs.map { InkReader.SIGNS.indexOf(it[0]) to InkReader.SIGNS.indexOf(it[1]) }.toSet()

/** Ce que Léo voit, puis ce qu'on attend : le même tracé dans une des écritures de l'école. */
private val SAME_DRAWING = pairs("il", "li", "i1", "l1", "1i", "1l", "s5", "5s", "z2", "2z", "g9", "q9", "9g", "9q", "gq", "qg", "b6", "6b")

/** Ce que Léo voit, puis ce qu'on attend, vu dans un miroir. */
private val TURNED = pairs("bd", "db", "pq", "qp", "9p", "2s", "s2", "sz", "zs", "5s", "s5")

/** Avec un trait de plus, ces signes en deviennent un autre. */
private const val UNFINISHED = "cdfhijlnoptuvxy137"

/** Les lettres qui ont un sens, au moins dans une des écritures de l'école : retournées, elles ne s'écrivent plus pareil. */
private const val ONE_WAY = "bdpqszcefgknrjl"

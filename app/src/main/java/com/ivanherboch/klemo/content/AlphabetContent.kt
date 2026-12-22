package com.ivanherboch.klemo.content

/**
 * Lettre de l'abécédaire parlant (A à Z) associée à son son principal,
 * un mot-repère photo Montessori et un repère anti-miroir si nécessaire (`b, d, p, q`).
 *
 * `soundId == null` uniquement pour le `h` muet.
 * Pur Kotlin, zéro dépendance Android.
 */
data class AlphabetLetter(
    val letter: String,
    val soundId: String?,
    val exampleWordId: String,
    val startsWithLetter: Boolean,
    val step: Int,
    val mirrorCue: String? = null,
)

/** Abécédaire complet de Klémo (les 26 lettres de `a` à `z`). */
object AlphabetContent {
    val letters: List<AlphabetLetter> = listOf(
        AlphabetLetter("a", "son_a", "avion", true, 1),
        AlphabetLetter("b", "son_b", "banane", true, 3, mirrorCue = "La grande barre d'abord, puis le ventre rond."),
        AlphabetLetter("c", "son_k", "canape", true, 3),
        AlphabetLetter("d", "son_d", "dent", true, 3, mirrorCue = "Le ventre est devant, la grande barre derrière."),
        AlphabetLetter("e", "son_e", "cheval", false, 2),
        AlphabetLetter("f", "son_f", "fraise", true, 2),
        AlphabetLetter("g", "son_g", "gateau", true, 3),
        AlphabetLetter("h", null, "herbe", false, 6),
        AlphabetLetter("i", "son_i", "ile", true, 1),
        AlphabetLetter("j", "son_j", "jupe", true, 2),
        AlphabetLetter("k", "son_k", "koala", true, 3),
        AlphabetLetter("l", "son_l", "lapin", true, 1),
        AlphabetLetter("m", "son_m", "maison", true, 1),
        AlphabetLetter("n", "son_n", "nappe", true, 2),
        AlphabetLetter("o", "son_o", "olive", true, 1),
        AlphabetLetter("p", "son_p", "pomme", true, 3, mirrorCue = "La barre descend à gauche, comme une patte qui penche."),
        AlphabetLetter("q", "son_k", "casque", false, 5, mirrorCue = "Le q a son bâton qui descend à droite, avec son ami u."),
        AlphabetLetter("r", "son_r", "robe", true, 1),
        AlphabetLetter("s", "son_s", "sac", true, 1),
        AlphabetLetter("t", "son_t", "table", true, 3),
        AlphabetLetter("u", "son_u", "jupe", false, 1),
        AlphabetLetter("v", "son_v", "vache", true, 2),
        AlphabetLetter("w", "son_w", "kiwi", false, 6),
        AlphabetLetter("x", "son_x", "taxi", false, 6),
        AlphabetLetter("y", "son_i", "stylo", false, 6),
        AlphabetLetter("z", "son_z", "zebre", true, 2),
    )

    val byLetter: Map<String, AlphabetLetter> = letters.associateBy { it.letter }
}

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
    val spokenName: String,
    val exampleWordId: String,
    val startsWithLetter: Boolean,
    val step: Int,
    val mirrorCue: String? = null,
)

/** Abécédaire complet de Klémo (les 26 lettres de `a` à `z`). */
object AlphabetContent {
    val letters: List<AlphabetLetter> = listOf(
        AlphabetLetter("a", "son_a", "a", "avion", true, 1),
        AlphabetLetter("b", "son_b", "bé", "banane", true, 3, mirrorCue = "La grande barre d'abord, puis le ventre rond."),
        AlphabetLetter("c", "son_k", "cé", "canape", true, 3),
        AlphabetLetter("d", "son_d", "dé", "dent", true, 3, mirrorCue = "Le ventre est devant, la grande barre derrière."),
        AlphabetLetter("e", "son_e", "euh", "cheval", false, 2),
        AlphabetLetter("f", "son_f", "effe", "fraise", true, 2),
        AlphabetLetter("g", "son_g", "gé", "gateau", true, 3),
        AlphabetLetter("h", null, "hache", "herbe", false, 6),
        AlphabetLetter("i", "son_i", "i", "ile", true, 1),
        AlphabetLetter("j", "son_j", "j'y", "jupe", true, 2),
        AlphabetLetter("k", "son_k", "cas", "koala", true, 3),
        AlphabetLetter("l", "son_l", "aile", "lapin", true, 1),
        AlphabetLetter("m", "son_m", "aime", "maison", true, 1),
        AlphabetLetter("n", "son_n", "ène", "nappe", true, 2),
        AlphabetLetter("o", "son_o", "eau", "olive", true, 1),
        AlphabetLetter("p", "son_p", "pé", "pomme", true, 3, mirrorCue = "La barre descend à gauche, comme une patte qui penche."),
        AlphabetLetter("q", "son_k", "ku", "casque", false, 5, mirrorCue = "Le rond est à gauche, le bâton descend à droite."),
        AlphabetLetter("r", "son_r", "air", "robe", true, 1),
        AlphabetLetter("s", "son_s", "aisse", "sac", true, 1),
        AlphabetLetter("t", "son_t", "thé", "table", true, 3),
        AlphabetLetter("u", "son_u", "u", "jupe", false, 1),
        AlphabetLetter("v", "son_v", "vé", "vache", true, 2),
        AlphabetLetter("w", "son_w", "double vé", "kiwi", false, 6),
        AlphabetLetter("x", "son_x", "ixe", "taxi", false, 6),
        AlphabetLetter("y", "son_i", "i grec", "stylo", false, 6),
        AlphabetLetter("z", "son_z", "zède", "zebre", true, 2),
    )

    val byLetter: Map<String, AlphabetLetter> = letters.associateBy { it.letter }
}

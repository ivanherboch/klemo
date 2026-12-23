package com.ivanherboch.klemo.content

/**
 * Lettre de l'abécédaire parlant (A à Z), associée à son son principal et à un mot-repère en photo.
 * [spokenName] est le nom de la lettre, jamais son son.
 *
 * `soundId == null` uniquement pour le `h` muet.
 * Pur Kotlin, zéro dépendance Android.
 */
data class AlphabetLetter(
    val letter: String,
    val soundId: String?,
    val spokenName: String,
    val exampleWordId: String,
    val step: Int,
)

/** Abécédaire complet de Klémo (les 26 lettres de `a` à `z`). */
object AlphabetContent {
    val letters: List<AlphabetLetter> = listOf(
        AlphabetLetter("a", "son_a", "a", "avion", 1),
        AlphabetLetter("b", "son_b", "bé", "banane", 3),
        AlphabetLetter("c", "son_k", "cé", "canape", 3),
        AlphabetLetter("d", "son_d", "dé", "dent", 3),
        AlphabetLetter("e", "son_e", "euh", "cheval", 2),
        AlphabetLetter("f", "son_f", "effe", "fraise", 2),
        AlphabetLetter("g", "son_g", "gé", "gateau", 3),
        AlphabetLetter("h", null, "hache", "herbe", 6),
        AlphabetLetter("i", "son_i", "i", "ile", 1),
        AlphabetLetter("j", "son_j", "j'y", "jupe", 2),
        AlphabetLetter("k", "son_k", "cas", "koala", 3),
        AlphabetLetter("l", "son_l", "aile", "lapin", 1),
        AlphabetLetter("m", "son_m", "aime", "maison", 1),
        AlphabetLetter("n", "son_n", "ène", "nappe", 2),
        AlphabetLetter("o", "son_o", "eau", "olive", 1),
        AlphabetLetter("p", "son_p", "pé", "pomme", 3),
        AlphabetLetter("q", "son_k", "cul", "casque", 5),
        AlphabetLetter("r", "son_r", "r", "robe", 1),
        AlphabetLetter("s", "son_s", "s", "sac", 1),
        AlphabetLetter("t", "son_t", "thé", "table", 3),
        AlphabetLetter("u", "son_u", "u", "jupe", 1),
        AlphabetLetter("v", "son_v", "vé", "vache", 2),
        AlphabetLetter("w", "son_w", "double vé", "kiwi", 6),
        AlphabetLetter("x", "son_x", "ixe", "taxi", 6),
        AlphabetLetter("y", "son_i", "i grec", "stylo", 6),
        AlphabetLetter("z", "son_z", "zède", "zebre", 2),
    )

    val byLetter: Map<String, AlphabetLetter> = letters.associateBy { it.letter }

    /** Consonnes écrites autrement qu'une lettre seule : Léo les épelle comme on les voit, « deux l », « p, h ». */
    val spelled: Map<String, String> = mapOf(
        "ll" to "deux aile",
        "mm" to "deux aime",
        "nn" to "deux ène",
        "pp" to "deux pé",
        "rr" to "deux r",
        "tt" to "deux thé",
        "ss" to "deux s",
        "ph" to "pé, hache",
        "ç" to "cé cédille",
        "c:s" to "cé",
        "w:v" to "double vé",
    )
}

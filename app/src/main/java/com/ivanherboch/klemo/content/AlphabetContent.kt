package com.ivanherboch.klemo.content

/**
 * Lettre de l'abécédaire parlant (A à Z), associée à son son principal et à un mot-repère en photo, qui commence toujours par elle.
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
) {
    /** « comme dans lapin » ; le H, muet, garde l'article qu'il laisse élider. */
    val spokenExample: String
        get() = if (soundId == null) "comme dans l'${WordCatalog.byId.getValue(exampleWordId).spoken}" else "comme dans ${WordCatalog.byId.getValue(exampleWordId).spoken}"
}

/** Abécédaire complet de Klémo (les 26 lettres de `a` à `z`). */
object AlphabetContent {
    val letters: List<AlphabetLetter> = listOf(
        AlphabetLetter("a", "son_a", "a", "avion"),
        AlphabetLetter("b", "son_b", "bé", "banane"),
        AlphabetLetter("c", "son_k", "cé", "canape"),
        AlphabetLetter("d", "son_d", "dé", "dent"),
        AlphabetLetter("e", "son_e", "euh", "escargot"),
        AlphabetLetter("f", "son_f", "effe", "fraise"),
        AlphabetLetter("g", "son_g", "gé", "gateau"),
        AlphabetLetter("h", null, "hache", "herbe"),
        AlphabetLetter("i", "son_i", "i", "ile"),
        AlphabetLetter("j", "son_j", "j'y", "jupe"),
        AlphabetLetter("k", "son_k", "cas", "koala"),
        AlphabetLetter("l", "son_l", "aile", "lapin"),
        AlphabetLetter("m", "son_m", "aime", "maison"),
        AlphabetLetter("n", "son_n", "ène", "nappe"),
        AlphabetLetter("o", "son_o", "eau", "olive"),
        AlphabetLetter("p", "son_p", "pé", "pomme"),
        AlphabetLetter("q", "son_k", "cul", "quille"),
        AlphabetLetter("r", "son_r", "r", "robe"),
        AlphabetLetter("s", "son_s", "s", "sac"),
        AlphabetLetter("t", "son_t", "thé", "table"),
        AlphabetLetter("u", "son_u", "u", "usine"),
        AlphabetLetter("v", "son_v", "vé", "vache"),
        AlphabetLetter("w", "son_w", "double vé", "wagon"),
        AlphabetLetter("x", "son_x", "ixe", "xylophone"),
        AlphabetLetter("y", "son_i", "i grec", "yaourt"),
        AlphabetLetter("z", "son_z", "zède", "zebre"),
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

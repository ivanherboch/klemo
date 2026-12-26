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

    /**
     * Le lien entre le nom et le son, à partir de la grande section : « Elle fait : sss, comme dans sac ».
     * Un son qui claque ne se dit pas seul (« be » n'est pas le son du B) : on ne l'entend que dans un mot. Une voyelle, elle, dit son nom.
     */
    val soundAndExample: String get() = AlphabetContent.heldSounds[letter]?.let { "Elle fait : $it, $spokenExample" } ?: spokenExample

    /** La même chose après une bonne réponse, en redisant le nom quand la lettre n'a pas de son à tenir. */
    val heard: String get() = if (letter in AlphabetContent.heldSounds) "$soundAndExample." else "C'est la lettre $spokenName, $spokenExample !"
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

    /**
     * « La valeur sonore des lettres, hormis les occlusives » : les sons que l'on peut prolonger, tels que la voix les tient.
     * V et J manquent : enregistrés seuls, ils ressemblaient trop à M et à CH. Mieux vaut un bon mot qu'un son faux.
     */
    val heldSounds: Map<String, String> = mapOf("f" to "fff", "l" to "lll", "m" to "mmm", "n" to "nnn", "r" to "rrr", "s" to "sss", "z" to "zzz")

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

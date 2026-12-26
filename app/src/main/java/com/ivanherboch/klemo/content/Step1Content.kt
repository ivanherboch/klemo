package com.ivanherboch.klemo.content

/** Contenu pédagogique vérifié à la main pour l'étape 1. */
object Step1Content {
    val vowels: List<String> = listOf("a", "i", "o", "u", "é")
    val consonants: List<String> = listOf("l", "r", "m", "s")

    /** Les 20 syllabes de l'étape 1 qui commencent par une consonne. « lo » se dit « lot » : lu tel quel, on entendrait « elle-oh ». */
    val syllables: List<SyllableOption> = listOf(
        SyllableOption("la", "la", "l", "a"),
        SyllableOption("li", "li", "l", "i"),
        SyllableOption("lo", "lot", "l", "o"),
        SyllableOption("lu", "lu", "l", "u"),
        SyllableOption("lé", "lé", "l", "é"),
        SyllableOption("ra", "ra", "r", "a"),
        SyllableOption("ri", "ri", "r", "i"),
        SyllableOption("ro", "rot", "r", "o"),
        SyllableOption("ru", "rue", "r", "u"),
        SyllableOption("ré", "ré", "r", "é"),
        SyllableOption("ma", "ma", "m", "a"),
        SyllableOption("mi", "mi", "m", "i"),
        SyllableOption("mo", "mot", "m", "o"),
        SyllableOption("mu", "mue", "m", "u"),
        SyllableOption("mé", "mé", "m", "é"),
        SyllableOption("sa", "sa", "s", "a"),
        SyllableOption("si", "si", "s", "i"),
        SyllableOption("so", "seau", "s", "o"),
        SyllableOption("su", "su", "s", "u"),
        SyllableOption("sé", "sé", "s", "é"),
    )

    /**
     * Celles qui commencent par une voyelle (attendu Éduscol, CP, période 1 : lire les deux tôt évite de lire « ro » pour `or`, ou « li » pour `il`).
     */
    val vcSyllables: List<SyllableOption> = listOf(
        SyllableOption("al", "alle", "a", "l"),
        SyllableOption("il", "il", "i", "l"),
        SyllableOption("ol", "olle", "o", "l"),
        SyllableOption("ar", "are", "a", "r"),
        SyllableOption("or", "or", "o", "r"),
        SyllableOption("ir", "ire", "i", "r"),
        SyllableOption("ur", "ure", "u", "r"),
        SyllableOption("os", "os", "o", "s"),
    )

    /** Ordre pédagogique progressif des 13 mots de l'étape 1 (CV simples 2 syllabes → fermées → 3 syllabes). */
    private val orderedStep1WordIds: List<String> = listOf(
        "ami", "lama", "ile", "mare", "rame", "rue", "or", "os", "mur", "sol",
        "iris", "morse", "salami",
    )

    val decodableWords: List<WordEntry> =
        orderedStep1WordIds.mapNotNull { WordCatalog.byId[it] }
            .filter { WordCatalog.isDecodableAt(it, 1) }

    /** Distracteurs de syllabes simples et sans confusion pour construire les mots de l'étape 1. */
    val syllableDistractors: List<String> = listOf(
        "la", "ma", "li", "mi", "sa", "si", "ra", "ri", "lo", "mo", "ro", "so", "lu", "mu", "ru", "su",
    )

    /** Associations son initial → mots vérifiés (les plus familiers à 4–5 ans en premier). */
    val initialSoundWords: Map<String, List<String>> = mapOf(
        "a" to listOf("avion", "ami"),
        "i" to listOf("ile", "iris"),
        "l" to listOf("lapin", "lit", "lampe", "livre", "lama", "langue"),
        "o" to listOf("oreille", "olive", "os", "or"),
        "r" to listOf("robe", "regle", "roue"),
        "m" to listOf("maison", "main", "mouton", "manteau", "mur", "morse"),
        "é" to listOf("etoile", "equerre"),
        "s" to listOf("sac", "stylo", "salami", "sol"),
    )

    /** Mots où l'on entend le son [y] (« u »). */
    val containsSoundWords: Map<String, List<String>> = mapOf(
        "u" to listOf("mur", "jupe", "jus", "pull"),
    )

    /** Mots sans lettre « u » ni son [y], pour les mauvaises réponses. */
    val noUSoundDistractors: List<String> = listOf(
        "chat", "pomme", "table", "bol", "banane", "chien",
        "lit", "sac", "poule", "vache", "robe", "lama",
    )

    /** Sons qui commencent au moins 4 mots, assez pour « Trouve l'intrus ». */
    val oddOneOutSounds: List<String> = listOf("l", "m", "s", "o")
}

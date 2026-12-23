package com.ivanherboch.klemo.content

/** Source audio résolue explicitement pour une tuile de construction de mot. */
sealed interface TileAudio {
    data class Clip(val graphemeId: String) : TileAudio
    data class Tts(val spoken: String) : TileAudio
}

/** Ce que Léo dit quand l'enfant touche un morceau de mot : règles vérifiées à la main, du cas le plus précis au plus général. */
object WordTileAudio {
    /** Surcharges contextuelles (mot, tuile) pour les syllabes dont le son change selon le mot. */
    private val contextualWordTileOverrides: Map<Pair<String, String>, TileAudio> = mapOf(
        ("wagon" to "wa") to TileAudio.Tts("va"),
        ("maison" to "son") to TileAudio.Tts("zon"),
        ("chaise" to "se") to TileAudio.Tts("zeu"),
        ("fraise" to "se") to TileAudio.Tts("zeu"),
        ("chemise" to "se") to TileAudio.Tts("zeu"),
        ("rose" to "se") to TileAudio.Tts("zeu"),
        ("rocher" to "cher") to TileAudio.Tts("chez"),
        ("cahier" to "hier") to TileAudio.Tts("yé"),
        ("fusee" to "sée") to TileAudio.Tts("zé"),
        ("bille" to "bil") to TileAudio.Tts("bille"),
        ("fille" to "fil") to TileAudio.Tts("fille"),
        ("papillon" to "pil") to TileAudio.Tts("pille"),
        ("famille" to "mil") to TileAudio.Tts("miille"),
    )

    /** Prononciations explicites TTS pour toutes les tuiles de mots absentes de [StepContent.syllableByWritten]. */
    private val wordTileSpoken: Map<String, String> = mapOf(
        "be" to "beu",
        "pe" to "peu",
        "te" to "teu",
        "ble" to "bleu",
        "bre" to "breu",
        "cle" to "cleu",
        "gle" to "gleu",
        "tre" to "treu",
        "vre" to "vreu",
        "gne" to "gneux",
        "her" to "air",
        "mor" to "more",
        "klé" to "clé",
        "ko" to "caux",
        "gâ" to "gars",
        "pê" to "paix",
        "zè" to "zaie",
        "frè" to "frais",
        "rêt" to "raie",
        "frai" to "frais",
        "chai" to "chais",
        "teau" to "tôt",
        "bleau" to "blot",
        "fro" to "frot",
        "vio" to "viot",
        "jau" to "jeau",
        "com" to "qu'on",
        "tem" to "temps",
        "tim" to "teint",
        "jam" to "gens",
        "lam" to "lent",
        "quer" to "quaire",
        "quet" to "quête",
        "ris" to "risse",
        "cas" to "casse",
        "bot" to "botte",
        "bros" to "brosse",
        "chaus" to "chaud",
        "trous" to "trousse",
        "nap" to "nappe",
        "pom" to "pomme",
        "gom" to "gomme",
        "col" to "colle",
        "py" to "pie",
        "sty" to "sthie",
        "cein" to "sain",
        "çon" to "son",
        "ran" to "rang",
        "gon" to "gond",
        "geon" to "jonc",
        "tron" to "tronc",
        "por" to "port",
        "gar" to "gare",
        "tail" to "taille",
        "leil" to "leille",
        "reil" to "reille",
        "feuil" to "feuille",
        "set" to "sept",
        "vion" to "vion",
        "mion" to "mion",
        "mie" to "mie",
        "val" to "val",
        "yak" to "yak",
        "pois" to "pois",
        "cher" to "chez",
        "hier" to "yé",
        "sée" to "zé",
        "bil" to "bille",
        "fil" to "fille",
        "pil" to "pille",
        "mil" to "miille",
    )

    /** Source audio vérifiée d'une tuile ; à défaut de règle, la synthèse lit la tuile telle quelle. */
    fun of(wordId: String?, tile: String): TileAudio = explicitRule(wordId, tile) ?: TileAudio.Tts(tile)

    /** Vrai si la tuile possède une règle audio explicite et vérifiée (sans repli TTS brut). */
    fun isExplicit(wordId: String?, tile: String): Boolean = explicitRule(wordId, tile) != null

    private fun explicitRule(wordId: String?, tile: String): TileAudio? {
        val lower = tile.lowercase()
        if (wordId != null) contextualWordTileOverrides[wordId to lower]?.let { return it }
        // Une voyelle accentuée seule joue le son pur : sans cela, la synthèse dirait « i accent circonflexe ».
        Progression.accentedVowelBase[lower]?.let { return TileAudio.Clip(it) }
        StepContent.syllableByWritten[lower]?.let { return TileAudio.Tts(it.spoken) }
        wordTileSpoken[lower]?.let { return TileAudio.Tts(it) }
        return if (lower in Progression.graphemeById) TileAudio.Clip(lower) else null
    }
}

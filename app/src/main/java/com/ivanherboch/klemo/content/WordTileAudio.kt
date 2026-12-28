package com.ivanherboch.klemo.content

/** Comment se dit un morceau de mot. */
sealed interface TileAudio {
    val spoken: String

    /** Le son d'un graphème, seul : « i » pour î. */
    data class Sound(val graphemeId: String) : TileAudio {
        override val spoken: String get() = Progression.graphemeById.getValue(graphemeId).spoken
    }

    /** Ce qu'il faut dire pour bien l'entendre : « zon » dans « maison ». */
    data class Said(override val spoken: String) : TileAudio
}

/** Ce que Léo dit quand l'enfant touche un morceau de mot : règles vérifiées à la main, du cas le plus précis au plus général. */
object WordTileAudio {
    /** Surcharges contextuelles (mot, tuile) pour les syllabes dont le son change selon le mot. */
    private val contextualWordTileOverrides: Map<Pair<String, String>, TileAudio> = mapOf(
        ("wagon" to "wa") to TileAudio.Said("va"),
        ("maison" to "son") to TileAudio.Said("zon"),
        ("rocher" to "cher") to TileAudio.Said("chez"),
        ("cahier" to "hier") to TileAudio.Said("yé"),
        ("fusee" to "sée") to TileAudio.Said("zé"),
    )

    /** Les deux derniers morceaux d'un mot qui finit par un « e » muet, dits d'un coup ([WordEntry.endsSilent]). */
    private val endings: Map<String, String> = mapOf(
        "chemise" to "mise", "etoile" to "toile", "farine" to "rine", "banane" to "nane", "girafe" to "raffe", "olive" to "live", "telephone" to "phone",
        "tempete" to "pète", "compote" to "pote", "chaussette" to "cette", "casquette" to "quette", "peinture" to "ture", "ceinture" to "ture", "voiture" to "ture", "equerre" to "quère",
        "fromage" to "mage", "orange" to "range", "montagne" to "tagne",
    )

    /** Ce que Léo dit du morceau de rang [index] quand il lit [word] : « nane » pour le « ne » de « banane », et le mot entier quand il n'a plus qu'un morceau à dire. */
    fun piece(word: WordEntry, index: Int): String = when {
        !word.endsSilent || index != word.syllables.lastIndex -> of(word.id, word.syllables[index]).spoken
        word.syllables.size == 2 -> word.spokenWithArticle
        else -> endings[word.id] ?: word.spokenWithArticle
    }

    /** Prononciations explicites pour toutes les tuiles de mots absentes de [StepContent.syllableByWritten]. */
    private val wordTileSpoken: Map<String, String> = mapOf(
        "her" to "air",
        "mor" to "more",
        "klé" to "clé",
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
        "vion" to "vion",
        "mion" to "mion",
        "mie" to "mie",
        "val" to "val",
        "yak" to "yak",
        "ko" to "caux",
        "bro" to "broc",
        "chau" to "chaud",
        "sset" to "sept",
        "pill" to "pille",
        "mille" to "miye",
        "cher" to "chez",
        "hier" to "yé",
        "sée" to "zé",
    )

    /** Source audio vérifiée d'une tuile ; à défaut de règle, la tuile se dit telle quelle. */
    fun of(wordId: String?, tile: String): TileAudio = explicitRule(wordId, tile) ?: TileAudio.Said(tile)

    /** Ce qu'on entend quand l'enfant touche la tuile ; nul pour une consonne seule ([soundAlone]) et pour une finale muette, « be » dans « robe ». */
    fun heard(wordId: String?, tile: String): String? {
        if (isSilent(wordId, tile.lowercase())) return null
        return when (val audio = of(wordId, tile)) {
            is TileAudio.Sound -> soundAlone(audio.graphemeId)
            is TileAudio.Said -> audio.spoken
        }
    }

    /** Les finales qui n'existent qu'à la fin d'un mot, avec un « e » muet : « ble », « pe », « gne ». « le » et « ne » se lisent aussi seuls. */
    private val silentEnds: Set<String> by lazy { WordCatalog.all.filter { it.endsSilent }.map { it.syllables.last().lowercase() }.toSet() - StepContent.syllableByWritten.keys }

    internal fun isSilent(wordId: String?, tile: String): Boolean {
        val syllables = WordCatalog.byId[wordId]?.takeIf { it.endsSilent }?.syllables.orEmpty()
        return tile in silentEnds || tile == syllables.lastOrNull()?.lowercase() && syllables.count { it.lowercase() == tile } == 1
    }

    /** Règle audio vérifiée de la tuile ; nulle si elle n'en a pas. */
    internal fun explicitRule(wordId: String?, tile: String): TileAudio? {
        val lower = tile.lowercase()
        if (wordId != null) contextualWordTileOverrides[wordId to lower]?.let { return it }
        // Une voyelle accentuée seule joue le son pur : sans cela, on entendrait « i accent circonflexe ».
        Progression.accentedVowelBase[lower]?.let { return TileAudio.Sound(it) }
        StepContent.syllableByWritten[lower]?.let { return TileAudio.Said(it.spoken) }
        wordTileSpoken[lower]?.let { return TileAudio.Said(it) }
        return if (lower in Progression.graphemeById) TileAudio.Sound(lower) else null
    }
}

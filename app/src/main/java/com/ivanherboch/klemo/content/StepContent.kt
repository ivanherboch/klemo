package com.ivanherboch.klemo.content

import kotlin.random.Random

/** Aperçus visuels propres à chaque porte (1 à 6) sur le hub de l'étape. */
data class StepPreview(
    val letterId: String,
    val slideConsonant: String,
    val slideVowel: String,
    val wordId: String,
)

/** Source audio résolue explicitement pour une tuile de construction de mot. */
sealed interface TileAudio {
    data class Clip(val graphemeId: String) : TileAudio
    data class Tts(val spoken: String) : TileAudio
}

/**
 * Contenu pédagogique complet et vérifié pour les 6 étapes (portes 1 à 6) de Klémo.
 * Pur Kotlin, zéro dépendance Android.
 */
object StepContent {
    private val previews: Map<Int, StepPreview> = mapOf(
        1 to StepPreview("a", "m", "a", "lama"),
        2 to StepPreview("ou", "ch", "ou", "vache"),
        3 to StepPreview("k", "p", "ou", "klemo"),
        4 to StepPreview("on", "m", "on", "mouton"),
        5 to StepPreview("ai", "m", "ai", "maison"),
        6 to StepPreview("gn", "p", "ain", "papillon"),
    )

    fun previewForStep(step: Int): StepPreview = previews[step] ?: previews.getValue(1)

    /** Syllabes CV vérifiées par étape (chaque `consonantId` et `vowelId` appartient à `Progression.graphemeById`). */
    val syllablesByStep: Map<Int, List<SyllableOption>> = mapOf(
        1 to Step1Content.syllables + Step1Content.vcSyllables,
        2 to listOf(
            SyllableOption("fa", "fa", "f", "a"),
            SyllableOption("fi", "fi", "f", "i"),
            SyllableOption("fo", "faux", "f", "o"),
            SyllableOption("fu", "fût", "f", "u"),
            SyllableOption("fé", "fée", "f", "é"),
            SyllableOption("fe", "feu", "f", "e"),
            SyllableOption("fou", "fou", "f", "ou"),
            SyllableOption("va", "va", "v", "a"),
            SyllableOption("vi", "vie", "v", "i"),
            SyllableOption("vo", "veau", "v", "o"),
            SyllableOption("vu", "vu", "v", "u"),
            SyllableOption("vé", "vé", "v", "é"),
            SyllableOption("ve", "vœu", "v", "e"),
            SyllableOption("vou", "vous", "v", "ou"),
            SyllableOption("na", "na", "n", "a"),
            SyllableOption("ni", "ni", "n", "i"),
            SyllableOption("no", "no", "n", "o"),
            SyllableOption("nu", "nu", "n", "u"),
            SyllableOption("né", "né", "n", "é"),
            SyllableOption("ne", "nœud", "n", "e"),
            SyllableOption("nou", "nous", "n", "ou"),
            SyllableOption("cha", "cha", "ch", "a"),
            SyllableOption("chi", "chi", "ch", "i"),
            SyllableOption("cho", "chaud", "ch", "o"),
            SyllableOption("chu", "chue", "ch", "u"),
            SyllableOption("ché", "chez", "ch", "é"),
            SyllableOption("che", "cheu", "ch", "e"),
            SyllableOption("chou", "chou", "ch", "ou"),
            SyllableOption("ja", "ja", "j", "a"),
            SyllableOption("ji", "j'y", "j", "i"),
            SyllableOption("jo", "jeau", "j", "o"),
            SyllableOption("ju", "jus", "j", "u"),
            SyllableOption("jé", "j'ai", "j", "é"),
            SyllableOption("je", "jeu", "j", "e"),
            SyllableOption("jou", "joue", "j", "ou"),
            SyllableOption("za", "za", "z", "a"),
            SyllableOption("zi", "zi", "z", "i"),
            SyllableOption("zu", "zu", "z", "u"),
            SyllableOption("zé", "zé", "z", "é"),
            SyllableOption("zou", "zou", "z", "ou"),
            SyllableOption("lou", "loup", "l", "ou"),
            SyllableOption("mou", "mou", "m", "ou"),
            SyllableOption("rou", "roue", "r", "ou"),
            SyllableOption("sou", "sou", "s", "ou"),
            SyllableOption("le", "le", "l", "e"),
            SyllableOption("me", "meuh", "m", "e"),
            SyllableOption("re", "reu", "r", "e"),
            SyllableOption("se", "ceux", "s", "e"),
            // Syllabes inverses / fermées en « ou » (ours, four, poule, boule)
            SyllableOption("our", "oure", "ou", "r"),
            SyllableOption("oul", "oule", "ou", "l"),
            SyllableOption("ouf", "ouffe", "ou", "f"),
        ),
        3 to listOf(
            SyllableOption("pa", "pas", "p", "a"),
            SyllableOption("pi", "pie", "p", "i"),
            SyllableOption("po", "pot", "p", "o"),
            SyllableOption("pu", "pu", "p", "u"),
            SyllableOption("pé", "pé", "p", "é"),
            SyllableOption("pè", "paix", "p", "è"),
            SyllableOption("pou", "pou", "p", "ou"),
            SyllableOption("ta", "ta", "t", "a"),
            SyllableOption("ti", "t'y", "t", "i"),
            SyllableOption("to", "tôt", "t", "o"),
            SyllableOption("tu", "tu", "t", "u"),
            SyllableOption("té", "thé", "t", "é"),
            SyllableOption("tè", "taie", "t", "è"),
            SyllableOption("tou", "tout", "t", "ou"),
            SyllableOption("da", "da", "d", "a"),
            SyllableOption("di", "dis", "d", "i"),
            SyllableOption("do", "d'eau", "d", "o"),
            SyllableOption("du", "du", "d", "u"),
            SyllableOption("dé", "dé", "d", "é"),
            SyllableOption("dè", "dais", "d", "è"),
            SyllableOption("dou", "doux", "d", "ou"),
            SyllableOption("ba", "bas", "b", "a"),
            SyllableOption("bi", "bi", "b", "i"),
            SyllableOption("bo", "beau", "b", "o"),
            SyllableOption("bu", "bu", "b", "u"),
            SyllableOption("bé", "bé", "b", "é"),
            SyllableOption("bè", "baie", "b", "è"),
            SyllableOption("bou", "bout", "b", "ou"),
            // c et g durs uniquement (jamais ce/ci ni ge/gi à l'étape 3)
            SyllableOption("ca", "cas", "c", "a"),
            SyllableOption("cu", "ku", "c", "u"),
            SyllableOption("cou", "cou", "c", "ou"),
            SyllableOption("ka", "cas", "k", "a"),
            SyllableOption("ki", "qui", "k", "i"),
            SyllableOption("kou", "cou", "k", "ou"),
            SyllableOption("ga", "gars", "g", "a"),
            SyllableOption("gu", "gu", "g", "u"),
            SyllableOption("gou", "goût", "g", "ou"),
            SyllableOption("lè", "lait", "l", "è"),
            SyllableOption("mè", "mais", "m", "è"),
            SyllableOption("rè", "raie", "r", "è"),
            SyllableOption("sè", "sais", "s", "è"),
            SyllableOption("tê", "taie", "t", "ê"),
        ),
        4 to listOf(
            SyllableOption("mon", "mon", "m", "on"),
            SyllableOption("ton", "ton", "t", "on"),
            SyllableOption("bon", "bon", "b", "on"),
            SyllableOption("pon", "pont", "p", "on"),
            SyllableOption("lon", "long", "l", "on"),
            SyllableOption("son", "son", "s", "on"),
            SyllableOption("ron", "rond", "r", "on"),
            SyllableOption("roi", "roi", "r", "oi"),
            SyllableOption("moi", "moi", "m", "oi"),
            SyllableOption("poi", "poids", "p", "oi"),
            SyllableOption("voi", "voix", "v", "oi"),
            SyllableOption("foi", "foi", "f", "oi"),
            SyllableOption("loi", "loi", "l", "oi"),
            SyllableOption("toi", "toi", "t", "oi"),
            SyllableOption("man", "ment", "m", "an"),
            SyllableOption("pan", "pan", "p", "an"),
            SyllableOption("ban", "ban", "b", "an"),
            SyllableOption("tan", "temps", "t", "an"),
            SyllableOption("van", "vent", "v", "an"),
            SyllableOption("lan", "lent", "l", "an"),
            SyllableOption("pau", "pot", "p", "au"),
            SyllableOption("bau", "beau", "b", "au"),
            SyllableOption("mau", "mot", "m", "au"),
            SyllableOption("sau", "seau", "s", "au"),
            SyllableOption("fau", "faux", "f", "au"),
            SyllableOption("pin", "pin", "p", "in"),
            SyllableOption("lin", "lin", "l", "in"),
            SyllableOption("fin", "fin", "f", "in"),
            SyllableOption("min", "main", "m", "in"),
            SyllableOption("vin", "vin", "v", "in"),
            SyllableOption("ven", "vent", "v", "en"),
            SyllableOption("den", "dent", "d", "en"),
            SyllableOption("men", "ment", "m", "en"),
            SyllableOption("ten", "temps", "t", "en"),
            SyllableOption("beau", "beau", "b", "eau"),
            SyllableOption("peau", "peau", "p", "eau"),
            SyllableOption("veau", "veau", "v", "eau"),
            SyllableOption("seau", "seau", "s", "eau"),
            SyllableOption("lun", "l'un", "l", "un"),
        ),
        5 to listOf(
            SyllableOption("qui", "qui", "qu", "i"),
            SyllableOption("que", "queue", "qu", "e"),
            SyllableOption("qua", "cas", "qu", "a"),
            SyllableOption("mai", "mais", "m", "ai"),
            SyllableOption("lai", "lait", "l", "ai"),
            SyllableOption("rai", "raie", "r", "ai"),
            SyllableOption("fai", "fait", "f", "ai"),
            SyllableOption("pai", "paix", "p", "ai"),
            SyllableOption("vai", "vais", "v", "ai"),
            SyllableOption("nei", "naît", "n", "ei"),
            SyllableOption("rei", "raie", "r", "ei"),
            SyllableOption("pei", "paix", "p", "ei"),
            SyllableOption("vei", "vais", "v", "ei"),
            SyllableOption("peu", "peu", "p", "eu"),
            SyllableOption("feu", "feu", "f", "eu"),
            SyllableOption("jeu", "jeu", "j", "eu"),
            SyllableOption("neu", "nœud", "n", "eu"),
            SyllableOption("veu", "vœu", "v", "eu"),
            SyllableOption("ça", "ça", "ç", "a"),
            SyllableOption("ço", "seau", "ç", "o"),
            SyllableOption("çu", "su", "ç", "u"),
            SyllableOption("ci", "si", "c:s", "i"),
            SyllableOption("ce", "ceux", "c:s", "e"),
            SyllableOption("gui", "gui", "gu", "i"),
            SyllableOption("gue", "gueux", "gu", "e"),
            SyllableOption("gi", "j'y", "g:j", "i"),
            SyllableOption("ge", "jeu", "g:j", "e"),
            SyllableOption("nez", "né", "n", "ez:e"),
            SyllableOption("let", "lait", "l", "et:è"),
            SyllableOption("net", "naît", "n", "et:è"),
        ),
        6 to listOf(
            SyllableOption("gna", "gna", "gn", "a"),
            SyllableOption("gni", "gni", "gn", "i"),
            SyllableOption("gno", "gneau", "gn", "o"),
            SyllableOption("gnon", "gnon", "gn", "on"),
            SyllableOption("pha", "fa", "ph", "a"),
            SyllableOption("phi", "fi", "ph", "i"),
            SyllableOption("pho", "faux", "ph", "o"),
            SyllableOption("phu", "fût", "ph", "u"),
            SyllableOption("pain", "pain", "p", "ain"),
            SyllableOption("main", "main", "m", "ain"),
            SyllableOption("bain", "bain", "b", "ain"),
            SyllableOption("nain", "nain", "n", "ain"),
            SyllableOption("pein", "pain", "p", "ein"),
            SyllableOption("tein", "teint", "t", "ein"),
            SyllableOption("foin", "foin", "f", "oin"),
            SyllableOption("coin", "coin", "c", "oin"),
            SyllableOption("loin", "loin", "l", "oin"),
            SyllableOption("soin", "soin", "s", "oin"),
            SyllableOption("bien", "bien", "b", "ien"),
            SyllableOption("rien", "rien", "r", "ien"),
            SyllableOption("lien", "lien", "l", "ien"),
            SyllableOption("tien", "tien", "t", "ien"),
            SyllableOption("chien", "chien", "ch", "ien"),
            SyllableOption("xi", "kssi", "x", "i"),
            SyllableOption("xa", "kssa", "x", "a"),
            SyllableOption("wi", "oui", "w", "i"),
            SyllableOption("wa", "oie", "w", "a"),
        ),
    )

    val allSyllables: List<SyllableOption> = syllablesByStep.values.flatten()

    val syllableByWritten: Map<String, SyllableOption> = allSyllables.associateBy { it.written.lowercase() }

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

    /** Voyelles accentuées isolées redirigées vers leur clip de son pur (évite « i accent circonflexe »). */
    private val singleAccentedVowelClips: Map<String, String> = mapOf(
        "î" to "i",
        "ï" to "i",
        "â" to "a",
        "à" to "a",
        "û" to "u",
        "ù" to "u",
        "ô" to "o",
    )

    /** Prononciations explicites TTS pour toutes les tuiles de mots absentes de [syllableByWritten]. */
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
        "gne" to "gneu",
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
        "sty" to "stie",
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

    private fun resolveExplicitWordTileAudio(wordId: String?, tile: String): TileAudio? {
        val lower = tile.lowercase()
        if (wordId != null) {
            contextualWordTileOverrides[wordId to lower]?.let { return it }
        }
        singleAccentedVowelClips[lower]?.let { return TileAudio.Clip(it) }
        syllableByWritten[lower]?.let { return TileAudio.Tts(it.spoken) }
        wordTileSpoken[lower]?.let { return TileAudio.Tts(it) }
        if (lower in Progression.graphemeById) return TileAudio.Clip(lower)
        return null
    }

    /** Vrai si la tuile possède une règle audio explicite et vérifiée (sans repli TTS brut). */
    fun hasExplicitTileAudio(wordId: String?, tile: String): Boolean =
        resolveExplicitWordTileAudio(wordId, tile) != null

    /** Retourne la source audio vérifiée pour une tuile de construction de mot. */
    fun audioForWordTile(wordId: String?, tile: String): TileAudio =
        resolveExplicitWordTileAudio(wordId, tile) ?: TileAudio.Tts(tile)

    /** Identifiant phonétique d'un jeton de mot (gère les variantes accentuées). */
    fun soundIdOf(token: String): String? {
        if (token.startsWith("~")) return null
        Progression.graphemeById[token]?.let { return it.soundId }
        return when (token) {
            "î", "ï" -> "son_i"
            "û", "ù" -> "son_u"
            "â", "à" -> "son_a"
            "ô" -> "son_o"
            "ë" -> "son_e"
            else -> null
        }
    }

    /** Ensemble de tous les sons prononcés dans un mot. */
    fun wordSoundIds(wordId: String): Set<String> {
        val w = WordCatalog.byId[wordId] ?: return emptySet()
        return w.graphemes.mapNotNull { soundIdOf(it) }.toSet()
    }

    /** Premier son prononcé d'un mot. */
    fun wordInitialSoundId(wordId: String): String? {
        val w = WordCatalog.byId[wordId] ?: return null
        val first = w.graphemes.firstOrNull { !it.startsWith("~") } ?: return null
        return soundIdOf(first)
    }

    /** Mots déchiffrables pour une étape donnée (ceux introduits à `step` en priorité). */
    fun decodableWordsForStep(step: Int): List<WordEntry> {
        if (step == 1) return Step1Content.decodableWords
        val exact = WordCatalog.all.filter { it.step == step && WordCatalog.isDecodableAt(it, step) }
        val earlier = WordCatalog.all.filter { it.step < step && WordCatalog.isDecodableAt(it, step) }
        return exact + earlier
    }

    /** Mots multi-syllabiques (2–3 syllabes privilégiées) pour la construction de mots d'une étape. */
    fun multiSyllableWordsForStep(step: Int): List<WordEntry> {
        if (step == 1) return Step1Content.multiSyllableWords
        val pool = decodableWordsForStep(step)
        val exact23 = pool.filter { it.step == step && it.syllables.size in 2..3 }
        if (exact23.size >= 4) return exact23
        val all23 = pool.filter { it.syllables.size in 2..3 }
        if (all23.isNotEmpty()) return all23
        return pool.filter { it.syllables.size >= 2 }
    }

    /** Pool de syllabes distractrices issues des mots déchiffrables jusqu'à `step`. */
    fun syllableDistractorsForStep(step: Int): List<String> {
        if (step == 1) return Step1Content.syllableDistractors
        val fromWords = decodableWordsForStep(step).flatMap { it.syllables }.map { it.lowercase() }
        val fromSyls = (1..step).flatMap { s -> syllablesByStep[s].orEmpty() }.map { it.written.lowercase() }
        return (fromWords + fromSyls).distinct()
    }

    /** Pools de sons initiaux disposant d'au moins 4 mots pour « Trouve l'intrus ». */
    val oddOneOutPools: Map<String, List<String>> by lazy {
        WordCatalog.all
            .mapNotNull { w -> wordInitialSoundId(w.id)?.let { sid -> sid to w.id } }
            .groupBy({ it.first }, { it.second })
            .filterValues { it.size >= 4 }
    }
}

/** Générateur pur Kotlin de séances progressives pour toutes les étapes (1 à 6). */
object StepGenerator {
    fun buildSession(
        step: Int,
        mode: SessionMode,
        sessionMinutes: Int,
        graphemeStates: Map<String, GraphemeState>,
        nowMs: Long,
        rng: Random = Random.Default,
    ): List<Exercise> {
        val safeStep = step.coerceIn(1, 6)
        val stepGids = Progression.stepOf(safeStep).graphemeIds
        val count = when (mode) {
            SessionMode.GUIDED -> when {
                sessionMinutes <= 5 -> 8
                sessionMinutes <= 7 -> 10
                else -> 12
            }
            else -> when {
                sessionMinutes <= 5 -> 5
                sessionMinutes <= 7 -> 6
                else -> 7
            }
        }

        val orderedGraphemes = prioritizeGraphemes(stepGids, graphemeStates, nowMs)
        val mastered = graphemeStates.values.filter { SpacedReview.isMastered(it) }.map { it.graphemeId }.toSet()
        val allowed = allowedStepGraphemes(safeStep, orderedGraphemes, graphemeStates)

        return when (mode) {
            SessionMode.LETTERS -> buildLettersSession(safeStep, orderedGraphemes, mastered, count, rng)
            SessionMode.SYLLABLES -> buildSyllablesSession(safeStep, orderedGraphemes, allowed, count, rng)
            SessionMode.WORDS -> buildWordsSession(safeStep, allowed, count, rng)
            SessionMode.REVIEW -> buildReviewSession(safeStep, orderedGraphemes, mastered, count, rng)
            SessionMode.GUIDED -> buildGuidedSession(safeStep, orderedGraphemes, mastered, allowed, count, rng)
        }
    }

    /**
     * Ensemble des graphèmes autorisés pour la micro-progression intra-étape :
     * étapes précédentes + graphèmes de l'étape déjà pratiqués (≥ 1 jour réussi ou maîtrisés)
     * + fenêtre active des 4 premiers graphèmes de `ordered` (à l'étape 1 vierge : `a, l, i, m`).
     */
    private fun allowedStepGraphemes(
        step: Int,
        ordered: List<String>,
        states: Map<String, GraphemeState>,
    ): Set<String> {
        val out = mutableSetOf<String>()
        Progression.graphemes.filter { it.step < step }.forEach { out.add(it.id) }
        Progression.stepOf(step).graphemeIds.forEach { gid ->
            val st = states[gid]
            if (st != null && (st.successDays >= 1 || SpacedReview.isMastered(st))) {
                out.add(gid)
            }
        }
        out.addAll(ordered.take(4))
        return out
    }

    private fun isMicroDecodable(word: WordEntry, step: Int, allowed: Set<String>): Boolean =
        word.graphemes.all { tok ->
            if (tok.startsWith("~")) return@all true
            val tokStep = Progression.graphemeStep(tok) ?: return@all false
            if (tokStep < step) return@all true
            if (tok in allowed) return@all true
            when (tok) {
                "î", "ï" -> "i" in allowed
                "â", "à" -> "a" in allowed
                "û", "ù" -> "u" in allowed
                "ô" -> "o" in allowed
                "ê" -> "è" in allowed || "ê" in allowed
                "ë" -> "e" in allowed
                else -> false
            }
        }

    private fun wordSimplicityScore(word: WordEntry): Int {
        val sylPenalty = (word.syllables.size - 2).coerceAtLeast(0) * 10
        val clusterPenalty = (word.graphemes.count { !it.startsWith("~") } - word.syllables.size).coerceAtLeast(0)
        return sylPenalty + clusterPenalty
    }

    /** Trie les mots de façon progressive : micro-déchiffrables d'abord, puis par paliers de simplicité. */
    private fun selectProgressiveWords(
        pool: List<WordEntry>,
        step: Int,
        allowed: Set<String>,
        rng: Random,
    ): List<WordEntry> {
        if (pool.isEmpty()) return pool
        val micro = pool.filter { isMicroDecodable(it, step, allowed) }
        val rest = pool.filterNot { it in micro }
        fun orderBySimplicity(list: List<WordEntry>): List<WordEntry> =
            list.groupBy { wordSimplicityScore(it) }
                .toSortedMap()
                .values
                .flatMap { it.shuffled(rng) }
        return if (micro.isNotEmpty()) {
            orderBySimplicity(micro) + orderBySimplicity(rest)
        } else {
            orderBySimplicity(pool)
        }
    }

    private fun prioritizeGraphemes(
        stepGids: List<String>,
        states: Map<String, GraphemeState>,
        nowMs: Long,
    ): List<String> {
        val due = mutableListOf<String>()
        val unmastered = mutableListOf<String>()
        val mastered = mutableListOf<String>()
        for (gid in stepGids) {
            val st = states[gid]
            when {
                st != null && SpacedReview.isDue(st, nowMs) -> due.add(gid)
                st != null && SpacedReview.isMastered(st) -> mastered.add(gid)
                else -> unmastered.add(gid)
            }
        }
        return due + unmastered + mastered
    }

    private fun isConfusablePair(a: String, b: String, mastered: Set<String>): Boolean {
        if (a in mastered && b in mastered) return false
        return CONFUSABLE_PAIRS.any { (x, y) -> (x == a && y == b) || (x == b && y == a) }
    }

    private fun audibleFallbackForSilentH(step: Int): String =
        Progression.stepOf(step).graphemeIds.firstOrNull { it != "h" } ?: "a"

    /**
     * Construit un QCM de graphèmes strictement sans ambiguïté auditive :
     * aucun distracteur ne partage le même `soundId` ni le même `display` que la cible ou un autre choix.
     */
    private fun pickLetterChoices(
        step: Int,
        target: String,
        mastered: Set<String>,
        total: Int,
        rng: Random,
    ): List<String> {
        val safeTarget = if (target == "h") audibleFallbackForSilentH(step) else target
        val targetDef = Progression.graphemeById[safeTarget] ?: return listOf(safeTarget)
        val stepGids = Progression.stepOf(step).graphemeIds
        val fallbackGids = Progression.graphemes.filter { it.step <= step && it.id != "h" }.map { it.id }

        val usedSounds = mutableSetOf(targetDef.soundId)
        val usedDisplays = mutableSetOf(targetDef.display.lowercase())
        val usedSpoken = mutableSetOf(targetDef.spoken.lowercase())
        val distractors = mutableListOf<String>()

        fun tryAddFrom(pool: List<String>) {
            for (cand in pool.shuffled(rng)) {
                if (distractors.size >= (total - 1).coerceAtLeast(1)) break
                if (cand == safeTarget || cand == "h") continue
                if (isConfusablePair(safeTarget, cand, mastered)) continue
                val def = Progression.graphemeById[cand] ?: continue
                if (def.soundId in usedSounds) continue
                if (def.display.lowercase() in usedDisplays) continue
                if (def.spoken.lowercase() in usedSpoken) continue
                usedSounds.add(def.soundId)
                usedDisplays.add(def.display.lowercase())
                usedSpoken.add(def.spoken.lowercase())
                distractors.add(cand)
            }
        }

        tryAddFrom(stepGids)
        if (distractors.size < total - 1) tryAddFrom(fallbackGids)
        return (listOf(safeTarget) + distractors).shuffled(rng)
    }

    /**
     * Construit un QCM de syllabes sans homophones :
     * chaque choix a une prononciation `spoken.lowercase()` unique.
     */
    private fun pickSyllableChoices(
        step: Int,
        target: SyllableOption,
        total: Int,
        rng: Random,
    ): List<SyllableOption> {
        val stepSyls = StepContent.syllablesByStep[step].orEmpty()
        val lowerSyls = (1 until step).flatMap { s -> StepContent.syllablesByStep[s].orEmpty() }
        val samePart = stepSyls.filter {
            it.written != target.written && (it.consonantId == target.consonantId || it.vowelId == target.vowelId)
        }.shuffled(rng)
        val restStep = stepSyls.filter { it.written != target.written && it !in samePart }.shuffled(rng)
        val restLower = lowerSyls.filter { it.written != target.written }.shuffled(rng)

        val usedSpoken = mutableSetOf(target.spoken.lowercase())
        val usedWritten = mutableSetOf(target.written.lowercase())
        val distractors = mutableListOf<SyllableOption>()

        for (cand in samePart + restStep + restLower) {
            if (distractors.size >= (total - 1).coerceAtLeast(1)) break
            val sp = cand.spoken.lowercase()
            val wr = cand.written.lowercase()
            if (sp in usedSpoken || wr in usedWritten) continue
            usedSpoken.add(sp)
            usedWritten.add(wr)
            distractors.add(cand)
        }
        return (listOf(target) + distractors).shuffled(rng)
    }

    private fun makeLetterListen(id: String, step: Int, gid: String, mastered: Set<String>, rng: Random): Exercise {
        val safeGid = if (gid == "h") audibleFallbackForSilentH(step) else gid
        return Exercise.LetterListenChoose(id, safeGid, pickLetterChoices(step, safeGid, mastered, total = 3, rng))
    }

    private fun makeLetterPicture(id: String, step: Int, gid: String, rng: Random): Exercise {
        if (gid == "h") {
            return Exercise.WordMatchPicture(id, "herbe", listOf("herbe", "lapin", "pomme").shuffled(rng))
        }
        if (step == 1) {
            if (gid == "u") {
                val correct = Step1Content.containsSoundWords.getValue("u").random(rng)
                val distractors = Step1Content.noUSoundDistractors
                    .filter { !Step1Content.wordContainsGrapheme(it, "u") }
                    .shuffled(rng)
                    .take(2)
                return Exercise.LetterPictureMatch(id, "u", false, correct, (listOf(correct) + distractors).shuffled(rng))
            }
            val candidates = Step1Content.initialSoundWords[gid] ?: Step1Content.initialSoundWords.getValue("l")
            val correct = candidates.random(rng)
            val otherPool = Step1Content.initialSoundWords
                .filterKeys { it != gid }
                .values.flatten()
                .distinct()
                .filter { cand ->
                    cand != correct &&
                        Step1Content.wordInitialSound(cand) != gid &&
                        cand in WordCatalog.byId
                }
                .shuffled(rng)
                .take(2)
            return Exercise.LetterPictureMatch(id, gid, true, correct, (listOf(correct) + otherPool).shuffled(rng))
        }

        val targetSound = Progression.graphemeById[gid]?.soundId
            ?: return makeLetterListen(id, step, gid, emptySet(), rng)

        // Priorise les mots commençant exactement par ce graphème (sinon contenant ce graphème).
        val initialMatches = WordCatalog.all.filter { w ->
            w.graphemes.firstOrNull { !it.startsWith("~") } == gid
        }
        if (initialMatches.isNotEmpty()) {
            val correct = initialMatches.random(rng).id
            val distractors = WordCatalog.all
                .filter { it.id != correct && StepContent.wordInitialSoundId(it.id) != targetSound }
                .shuffled(rng)
                .take(2)
                .map { it.id }
            return Exercise.LetterPictureMatch(id, gid, true, correct, (listOf(correct) + distractors).shuffled(rng))
        }

        val containsMatches = WordCatalog.all.filter { w -> gid in w.graphemes }
        if (containsMatches.isNotEmpty()) {
            val correct = containsMatches.random(rng).id
            val distractors = WordCatalog.all
                .filter { it.id != correct && targetSound !in StepContent.wordSoundIds(it.id) }
                .shuffled(rng)
                .take(2)
                .map { it.id }
            if (distractors.size == 2) {
                return Exercise.LetterPictureMatch(id, gid, false, correct, (listOf(correct) + distractors).shuffled(rng))
            }
        }
        return makeLetterListen(id, step, gid, emptySet(), rng)
    }

    private fun makeTraceOrAlternative(
        id: String,
        step: Int,
        gid: String,
        mastered: Set<String>,
        rng: Random,
    ): Exercise = if (LetterStrokes.isTraceable(gid)) {
        Exercise.LetterTrace(id, gid)
    } else {
        makeLetterListen(id, step, gid, mastered, rng)
    }

    private fun makeSyllableForGrapheme(
        step: Int,
        gid: String,
        used: Set<String>,
        rng: Random,
        allowed: Set<String>? = null,
    ): SyllableOption {
        val stepSyls = StepContent.syllablesByStep[step].orEmpty()
        if (allowed != null) {
            val allowedSyls = stepSyls.filter { it.consonantId in allowed && it.vowelId in allowed }
            val allowedMatchFresh = allowedSyls.filter { (it.consonantId == gid || it.vowelId == gid) && it.written !in used }
            if (allowedMatchFresh.isNotEmpty()) return allowedMatchFresh.random(rng)
            val allowedMatchAny = allowedSyls.filter { it.consonantId == gid || it.vowelId == gid }
            if (allowedMatchAny.isNotEmpty()) return allowedMatchAny.random(rng)
            val allowedFresh = allowedSyls.filter { it.written !in used }
            if (allowedFresh.isNotEmpty()) return allowedFresh.random(rng)
        }
        val matchingFresh = stepSyls.filter { (it.consonantId == gid || it.vowelId == gid) && it.written !in used }
        if (matchingFresh.isNotEmpty()) return matchingFresh.random(rng)
        val matchingAny = stepSyls.filter { it.consonantId == gid || it.vowelId == gid }
        if (matchingAny.isNotEmpty()) return matchingAny.random(rng)
        val freshStep = stepSyls.filter { it.written !in used }
        if (freshStep.isNotEmpty()) return freshStep.random(rng)
        return stepSyls.randomOrNull(rng) ?: Step1Content.syllables.random(rng)
    }

    private fun makeSyllableBuild(id: String, step: Int, syl: SyllableOption, rng: Random): Exercise.SyllableBuild {
        val stepSyls = StepContent.syllablesByStep[step].orEmpty()
        val consDisp = Progression.displayToken(syl.consonantId)
        val vowDisp = Progression.displayToken(syl.vowelId)
        val extraCons = stepSyls.map { Progression.displayToken(it.consonantId) }
            .filter { it != consDisp && it != vowDisp }
            .distinct()
            .randomOrNull(rng)
            ?: Step1Content.consonants.first { it != consDisp }
        val extraVowel = stepSyls.map { Progression.displayToken(it.vowelId) }
            .filter { it != vowDisp && it != consDisp && it != extraCons }
            .distinct()
            .randomOrNull(rng)
            ?: Step1Content.vowels.first { it != vowDisp }
        val pool = listOf(consDisp, vowDisp, extraCons, extraVowel).distinct().shuffled(rng)
        return Exercise.SyllableBuild(id, syl, pool)
    }

    private fun makeWordBuild(id: String, step: Int, word: WordEntry, rng: Random): Exercise.WordBuildSyllables {
        val needed = word.syllables.map { it.lowercase() }
        val neededSet = needed.toSet()
        val extraCount = (4 - needed.size).coerceAtLeast(1)
        val distractors = StepContent.syllableDistractorsForStep(step)
            .filter { it !in neededSet }
            .shuffled(rng)
            .take(extraCount)
        return Exercise.WordBuildSyllables(id, word.id, (needed + distractors).shuffled(rng))
    }

    private fun makeWordMatch(id: String, step: Int, word: WordEntry, rng: Random): Exercise.WordMatchPicture {
        val pool = StepContent.decodableWordsForStep(step)
        val distractors = pool
            .filter { it.id != word.id }
            .shuffled(rng)
            .distinctBy { it.id }
            .take(2)
            .map { it.id }
        return Exercise.WordMatchPicture(id, word.id, (listOf(word.id) + distractors).shuffled(rng))
    }

    private fun makeOddOneOut(id: String, step: Int, preferredGraphemeId: String?, rng: Random): Exercise.WordOddOneOut {
        val pools = StepContent.oddOneOutPools
        val preferredSound = preferredGraphemeId?.let { Progression.graphemeById[it]?.soundId }
        val stepSounds = Progression.stepOf(step).graphemeIds.mapNotNull { Progression.graphemeById[it]?.soundId }
        val soundId = when {
            step == 1 && preferredGraphemeId in Step1Content.oddOneOutSounds ->
                Progression.graphemeById.getValue(preferredGraphemeId!!).soundId
            step == 1 ->
                Progression.graphemeById.getValue(Step1Content.oddOneOutSounds.random(rng)).soundId
            preferredSound != null && preferredSound in pools -> preferredSound
            stepSounds.any { it in pools } -> stepSounds.filter { it in pools }.random(rng)
            else -> pools.keys.random(rng)
        }
        val same = pools.getValue(soundId).shuffled(rng).take(3)
        val odd = pools
            .filterKeys { it != soundId }
            .values.flatten()
            .distinct()
            .filter { StepContent.wordInitialSoundId(it) != soundId }
            .random(rng)
        val sharedGid = Progression.graphemes.firstOrNull { it.soundId == soundId && it.step <= step }?.id
            ?: Progression.graphemes.first { it.soundId == soundId }.id
        return Exercise.WordOddOneOut(id, sharedGid, odd, (same + odd).shuffled(rng))
    }

    private fun buildLettersSession(
        step: Int,
        ordered: List<String>,
        mastered: Set<String>,
        count: Int,
        rng: Random,
    ): List<Exercise> = (0 until count).map { i ->
        val gid = ordered[i % ordered.size]
        when (i % 3) {
            0 -> makeLetterListen("s${step}_l_listen_$i", step, gid, mastered, rng)
            1 -> makeLetterPicture("s${step}_l_pic_$i", step, gid, rng)
            else -> makeTraceOrAlternative("s${step}_l_trace_$i", step, gid, mastered, rng)
        }
    }

    private fun buildSyllablesSession(
        step: Int,
        ordered: List<String>,
        allowed: Set<String>,
        count: Int,
        rng: Random,
    ): List<Exercise> {
        val used = mutableSetOf<String>()
        return (0 until count).map { i ->
            val gid = ordered[i % ordered.size]
            val syl = makeSyllableForGrapheme(step, gid, used, rng, allowed)
            used.add(syl.written)
            when (i % 3) {
                0 -> Exercise.SyllableSlideBlend("s${step}_s_slide_$i", syl)
                1 -> Exercise.SyllableListenChoose("s${step}_s_listen_$i", syl, pickSyllableChoices(step, syl, total = 3, rng))
                else -> makeSyllableBuild("s${step}_s_build_$i", step, syl, rng)
            }
        }
    }

    private fun buildWordsSession(step: Int, allowed: Set<String>, count: Int, rng: Random): List<Exercise> {
        val decodablePool = selectProgressiveWords(StepContent.decodableWordsForStep(step), step, allowed, rng)
        val multiPool = selectProgressiveWords(StepContent.multiSyllableWordsForStep(step), step, allowed, rng)
        val klemo = WordCatalog.byId["klemo"]
        return (0 until count).map { i ->
            if (step == 3 && i == 0 && klemo != null) {
                makeWordMatch("s3_w_klemo", step, klemo, rng)
            } else {
                when (i % 3) {
                    0 -> makeWordMatch("s${step}_w_match_$i", step, decodablePool[i % decodablePool.size], rng)
                    1 -> makeWordBuild("s${step}_w_build_$i", step, multiPool[i % multiPool.size], rng)
                    else -> makeOddOneOut("s${step}_w_odd_$i", step, null, rng)
                }
            }
        }
    }

    private fun buildReviewSession(
        step: Int,
        ordered: List<String>,
        mastered: Set<String>,
        count: Int,
        rng: Random,
    ): List<Exercise> {
        val decodable = StepContent.decodableWordsForStep(step)
        val used = mutableSetOf<String>()
        return (0 until count).map { i ->
            val gid = ordered[i % ordered.size]
            val syl = makeSyllableForGrapheme(step, gid, used, rng)
            used.add(syl.written)
            val word = decodable.filter { gid in it.graphemes }.randomOrNull(rng) ?: decodable.random(rng)
            when (i % 4) {
                0 -> makeLetterListen("s${step}_r_listen_$i", step, gid, mastered, rng)
                1 -> makeLetterPicture("s${step}_r_pic_$i", step, gid, rng)
                2 -> Exercise.SyllableListenChoose("s${step}_r_syl_$i", syl, pickSyllableChoices(step, syl, total = 3, rng))
                else -> makeWordMatch("s${step}_r_word_$i", step, word, rng)
            }
        }
    }

    private fun buildGuidedSession(
        step: Int,
        ordered: List<String>,
        mastered: Set<String>,
        allowed: Set<String>,
        count: Int,
        rng: Random,
    ): List<Exercise> {
        val g0 = ordered[0]
        val g1 = ordered.getOrElse(1) { g0 }
        val g2 = ordered.getOrElse(2) { g0 }
        val used = mutableSetOf<String>()
        val s0 = makeSyllableForGrapheme(step, g0, used, rng, allowed).also { used.add(it.written) }
        val s1 = makeSyllableForGrapheme(step, g1, used, rng, allowed).also { used.add(it.written) }
        val s2 = makeSyllableForGrapheme(step, g2, used, rng, allowed).also { used.add(it.written) }
        val words = selectProgressiveWords(StepContent.decodableWordsForStep(step), step, allowed, rng)
        val multi = selectProgressiveWords(StepContent.multiSyllableWordsForStep(step), step, allowed, rng)
        val klemo = WordCatalog.byId["klemo"]

        val wordMatchFirst = if (step == 3 && klemo != null) klemo else words[0]
        val wordBuildFirst = if (step == 3 && klemo != null) klemo else multi[0]

        val core = listOf(
            makeLetterListen("s${step}_g_0", step, g0, mastered, rng),
            makeLetterPicture("s${step}_g_1", step, g0, rng),
            makeTraceOrAlternative("s${step}_g_2", step, g0, mastered, rng),
            Exercise.SyllableSlideBlend("s${step}_g_3", s0),
            Exercise.SyllableListenChoose("s${step}_g_4", s1, pickSyllableChoices(step, s1, total = 3, rng)),
            makeWordMatch("s${step}_g_5", step, wordMatchFirst, rng),
            makeWordBuild("s${step}_g_6", step, wordBuildFirst, rng),
            makeOddOneOut("s${step}_g_7", step, g0, rng),
            makeSyllableBuild("s${step}_g_8", step, s2, rng),
            makeLetterListen("s${step}_g_9", step, g1, mastered, rng),
            makeWordMatch("s${step}_g_10", step, words[1 % words.size], rng),
            makeTraceOrAlternative("s${step}_g_11", step, g1, mastered, rng),
        )
        return core.take(count)
    }
}

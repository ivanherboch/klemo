package com.ivanherboch.klemo.content

/** Aperçus visuels propres à chaque étape (1 à 6) sur les cartes du grand menu. */
data class StepPreview(
    val slideConsonant: String,
    val slideVowel: String,
    val wordId: String,
)

/**
 * Contenu pédagogique complet et vérifié pour les 6 étapes de Klémo.
 * Pur Kotlin, zéro dépendance Android.
 */
object StepContent {
    private val previews: Map<Int, StepPreview> = mapOf(
        1 to StepPreview("m", "a", "lama"),
        2 to StepPreview("ch", "ou", "vache"),
        3 to StepPreview("p", "ou", WordCatalog.KLEMO_ID),
        4 to StepPreview("m", "on", "mouton"),
        5 to StepPreview("m", "ai", "maison"),
        6 to StepPreview("p", "ain", "papillon"),
    )

    fun previewForStep(step: Int): StepPreview = previews[step] ?: previews.getValue(1)

    /** Syllabes vérifiées par étape (chaque `consonantId` et `vowelId` appartient à `Progression.graphemeById`). */
    val syllablesByStep: Map<Int, List<SyllableOption>> =
        mapOf(1 to Step1Content.syllables + Step1Content.vcSyllables) + LATER_STEP_SYLLABLES

    val allSyllables: List<SyllableOption> = syllablesByStep.values.flatten()

    val syllableByWritten: Map<String, SyllableOption> = allSyllables.associateBy { it.written.lowercase() }

    /** Identifiant phonétique d'un jeton de mot (gère les variantes accentuées). */
    fun soundIdOf(token: String): String? {
        if (token.startsWith("~")) return null
        return Progression.graphemeById[Progression.accentedVowelBase[token] ?: token]?.soundId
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

    /**
     * Mots qui commencent par le son du graphème [gid], le plus parlant d'abord : le mot-repère de l'abécédaire,
     * puis ceux qui s'écrivent avec la même lettre, enfin les autres.
     */
    fun wordsStartingLike(gid: String): List<String> {
        val soundId = Progression.graphemeById[gid]?.soundId ?: return emptyList()
        val sameSound = WordCatalog.themedWords.filter { wordInitialSoundId(it.id) == soundId }.sortedBy { it.step }.map { it.id }
        val sameSpelling = sameSound.filter { WordCatalog.byId.getValue(it).graphemes.first() == gid }
        val alphabet = listOfNotNull(AlphabetContent.byLetter[gid]?.exampleWordId).filter { it in sameSound }
        return (alphabet + sameSpelling + sameSound).distinct()
    }

    /** Mots déchiffrables pour une étape donnée (ceux introduits à `step` en priorité). */
    fun decodableWordsForStep(step: Int): List<WordEntry> {
        if (step == 1) return Step1Content.decodableWords
        val exact = WordCatalog.all.filter { it.step == step && WordCatalog.isDecodableAt(it, step) }
        val earlier = WordCatalog.all.filter { it.step < step && WordCatalog.isDecodableAt(it, step) }
        return exact + earlier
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

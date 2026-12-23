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

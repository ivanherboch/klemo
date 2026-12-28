package com.ivanherboch.klemo.content

/** Syllabes, mots et sons de chacune des étapes. */
object StepContent {
    /** Syllabes vérifiées par étape (chacun de leurs graphèmes appartient à `Progression.graphemeById`). */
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

    /** Pools de sons initiaux disposant d'au moins 4 mots pour « Trouve l'intrus ». */
    val oddOneOutPools: Map<String, List<String>> by lazy {
        WordCatalog.all
            .mapNotNull { w -> wordInitialSoundId(w.id)?.let { sid -> sid to w.id } }
            .groupBy({ it.first }, { it.second })
            .filterValues { it.size >= 4 }
    }
}

package com.ivanherboch.klemo.content

import java.text.Normalizer

/**
 * Classe de l'enfant. Elle décide de ce que Klémo lui propose, dans l'ordre des programmes : en maternelle, on écoute,
 * on nomme et on trace ; lire des mots s'apprend au CP.
 * [maxStep] : dernière étape de lecture que cette classe peut ouvrir.
 */
enum class SchoolLevel(val id: String, val label: String, val maxStep: Int, val modes: Set<SessionMode>) {
    MOYENNE("ms", "Moyenne section", 1, setOf(SessionMode.GUIDED, SessionMode.LETTERS, SessionMode.EARS, SessionMode.NUMBERS, SessionMode.DISCOVER)),
    GRANDE("gs", "Grande section", 2, SessionMode.entries.toSet() - SessionMode.WORDS),
    CP("cp", "CP", Progression.LAST_STEP, SessionMode.entries.toSet() - SessionMode.EARS),
    ;

    val isNursery: Boolean get() = this != CP

    companion object {
        fun of(id: String?): SchoolLevel? = entries.firstOrNull { it.id == id }

        /** Avant que le parent ne choisisse : la classe qui correspond aux étapes déjà ouvertes. */
        fun suggestedFor(unlockedStep: Int): SchoolLevel = entries.first { unlockedStep <= it.maxStep }
    }
}

/**
 * Lettres du prénom, sans accent ni répétition, dans l'ordre où l'enfant les écrit : les premières apprises en moyenne section.
 * Le Q n'a pas de clé à lui (il se lit « qu ») : il reste dans l'abécédaire.
 */
fun lettersOfName(name: String): List<String> =
    Normalizer.normalize(name.lowercase().replace("œ", "oe").replace("æ", "ae"), Normalizer.Form.NFD)
        .map { it.toString() }
        .filter { it in AlphabetContent.byLetter && it in Progression.graphemeById }
        .distinct()

/** Toutes les lettres du prénom, répétitions comprises, comme on l'épelle. */
fun spelledLetters(name: String): List<AlphabetLetter> =
    Normalizer.normalize(name.lowercase().replace("œ", "oe").replace("æ", "ae"), Normalizer.Form.NFD).mapNotNull { AlphabetContent.byLetter[it.toString()] }

/** Première lettre du prénom dans l'abécédaire ; le A pour un prénom écrit dans un autre alphabet. */
fun initialOfName(name: String): AlphabetLetter =
    Normalizer.normalize(name.lowercase(), Normalizer.Form.NFD).firstNotNullOfOrNull { AlphabetContent.byLetter[it.toString()] }
        ?: AlphabetContent.letters.first()

package com.ivanherboch.klemo.content

/**
 * Ce que l'enfant sait lire : les graphèmes et les lettres muettes qu'il a appris, et tout ce qui se déchiffre avec eux seuls. « Ne donner à lire que des mots déchiffrables »
 * (programme de français du CP) : rien d'autre ne lui est jamais donné à lire seul.
 */
class Reading private constructor(
    /** L'étape de Klémo où il en est, même si sa classe suit un autre ordre. */
    val step: Int,
    /** Les graphèmes qu'il travaille en ce moment. */
    val learning: List<String>,
    private val unlocked: Set<String>,
    /** Il suit le cahier de sons de sa classe, coché par ses parents, au lieu des étapes de Klémo. */
    val followsClass: Boolean,
) {
    /** Tous ces graphèmes et ces lettres muettes sont appris. */
    fun reads(tokens: Iterable<String>): Boolean = tokens.all { it in unlocked }

    fun reads(word: WordEntry): Boolean = (followsClass || word.step <= step) && reads(word.graphemes)

    fun reads(syllable: SyllableOption): Boolean = reads(syllable.graphemes)

    internal fun reads(sentence: Sentence): Boolean = (followsClass || sentence.step <= step) && reads(sentence.words.flatten())

    /** Les syllabes qu'il apprend : celles de son étape, ou toutes celles que sa classe a vues. */
    val syllables: List<SyllableOption> by lazy { if (followsClass) StepContent.allSyllables.filter(::reads) else StepContent.syllablesByStep.getValue(step) }

    /** Tous les mots qu'il sait lire. */
    val words: List<WordEntry> by lazy { WordCatalog.all.filter(::reads) }

    /** Les morceaux de mots et les syllabes qu'il sait lire. */
    val pieces: List<String> by lazy {
        val known = if (followsClass) syllables else (1..step).flatMap { StepContent.syllablesByStep.getValue(it) }
        (words.flatMap { it.syllables } + known.map { it.written }).map { it.lowercase() }.distinct()
    }

    internal val sentences: List<Sentence> by lazy { READ.filter(::reads) }
    internal val orders: List<Sentence> by lazy { ORDERED.filter(::reads) }

    /** Ceux de [items] dont il sait lire le mot, s'il y en a assez pour un jeu ; sinon tous : Léo les lit avec lui. */
    fun <T> preferring(items: List<T>, atLeast: Int, word: (T) -> WordEntry): List<T> = items.filter { reads(word(it)) }.takeIf { it.size >= atLeast } ?: items

    /** De quoi jouer sans jamais rien donner d'autre à lire : une voyelle et une consonne, une leçon de syllabes et une de mots, trois mots qui ne commencent pas pareil, et deux phrases. */
    private val isEnough: Boolean
        get() = learning.any { it.isConsonant } && learning.any { !it.isConsonant } && words.distinctBy { it.initial }.size >= 3 && sentences.size >= 2 && orders.size >= 2 &&
            listOf(SessionMode.SYLLABLES, SessionMode.WORDS).all { Lessons.readable(it, this).isNotEmpty() }

    companion object {
        /** À l'étape [step] de Klémo. */
        fun at(step: Int): Reading = Progression.safeStep(step).let { Reading(it, Progression.stepOf(it).graphemeIds, Progression.unlockedAt(it), followsClass = false) }

        /** Avec les graphèmes [studied] en classe, si peu nombreux soient-ils. */
        fun withSounds(studied: Set<String>, step: Int = 1): Reading =
            Reading(Progression.safeStep(step), Progression.graphemes.map { it.id }.filter { it in studied }, Progression.unlockedWith(studied), followsClass = true)

        /** Ce que Klémo fait lire : ce que la classe a [studied], dès qu'il y a de quoi jouer ; sinon, l'étape [step]. */
        fun of(studied: Set<String>, step: Int): Reading = if (studied.isEmpty()) at(step) else withSounds(studied, step).takeIf { it.isEnough } ?: at(step)

        /** Les graphèmes [studied] qui se confondent deux à deux : Klémo ne les oppose jamais dans un même jeu tant que l'enfant suit le cahier de sa classe. */
        fun confusedAmong(studied: Set<String>): List<Pair<String, String>> = CONFUSABLE_PAIRS.filter { (a, b) -> a in studied && b in studied }
    }
}

private val String.isConsonant: Boolean get() = Progression.graphemeById.getValue(this).isConsonant

/** Deux consonnes avant une voyelle, dans la même syllabe (« bra », « tri », « clou ») : elles se lisent après les syllabes simples, à l'étape [BLEND_STEP]. */
internal fun List<String>.hasBlend(): Boolean = zipWithNext().withIndex().any { (i, pair) -> pair.first in BEFORE_L_OR_R && pair.second in L_OR_R && i + 2 < size }

internal const val BLEND_STEP = 5
private val BEFORE_L_OR_R = setOf("p", "b", "t", "d", "c", "k", "g", "f", "v")
private val L_OR_R = setOf("l", "r")

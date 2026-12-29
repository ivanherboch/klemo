package com.ivanherboch.klemo.content

import kotlin.random.Random

/** Ce qu'il faut savoir de l'enfant pour composer un jeu : sa classe, son aisance dans chaque savoir-faire et son prénom. */
internal class GameSetup(val level: SchoolLevel, val rng: Random, val skills: SkillBook, val firstName: String = "") {
    /** Petite ou moyenne section. */
    val young = level <= SchoolLevel.MOYENNE

    /** Petite section : jusqu'à trois ou quatre, des différences qui sautent aux yeux, et ce que l'enfant vit chaque jour. */
    val youngest = level == SchoolLevel.PETITE

    /** « Écrire en capitales » en moyenne section ; « en cursive » en grande section, une fois sur deux tant qu'on apprend, puis toujours au CP. */
    fun cursive(skill: Skill): Boolean = level == SchoolLevel.CP || level == SchoolLevel.GRANDE && !skills.isEasy(skill) && rng.nextBoolean()

    /** Deux cartes en petite section ou si l'enfant bute ; trois à partir de la moyenne section, ou s'il est très à l'aise : avec deux, le hasard répond une fois sur deux. */
    fun cards(skill: Skill): Int = when (skills.difficulty(skill)) {
        Difficulty.EASY -> 2
        Difficulty.NORMAL -> if (youngest) 2 else 3
        Difficulty.HARD -> 3
    }

    /**
     * Les cartes sont mélangées : la bonne n'est jamais toujours à la même place. [name] : ce que Léo dit de chaque carte avant la question.
     * Ce que l'enfant confond n'est d'abord pas mis côte à côte ; quand il est très à l'aise, c'est au contraire ce qu'on lui fait distinguer.
     */
    fun <T> pick(
        id: String,
        skill: Skill,
        question: String,
        answer: String,
        right: T,
        wrong: List<T>,
        stage: Face? = null,
        count: Int = cards(skill),
        name: ((T) -> String)? = null,
        help: Face? = null,
        card: (T) -> Face,
    ): Exercise.PickCard {
        // Une seule fois par carte : certaines tirent au sort leur couleur ou leur position.
        val faces = (wrong + right).distinct().associateWith(card)
        val rightName = faces.getValue(right).nameIn(skill)
        fun isMixedUp(trap: T): Boolean = rightName != null && faces.getValue(trap).nameIn(skill)?.let { skills.mixesUp(skill, rightName, it) } == true
        val apart = skills.difficulty(skill) != Difficulty.HARD
        val all = (wrong.sortedBy { isMixedUp(it) == apart }.take(count - 1) + right).shuffled(rng)
        return Exercise.PickCard(id, skill, question, answer, all.map(faces::getValue), right = all.indexOf(right), stage = stage, names = name?.let(all::map).orEmpty(), help = help, isTwoSided = wrong.distinct().size == 1)
    }

    /** La bonne réponse et des pièges, tous montrés par leur photo. */
    fun photos(id: String, skill: Skill, question: String, answer: String, right: String, wrong: List<String>, stage: Face? = null, named: Boolean = false, count: Int = cards(skill)) =
        pick(id, skill, question, answer, right, wrong.shuffled(rng), stage, count, name = if (named) ::spoken else null) { Face.Photo(it) }

    /** En moyenne section, Léo écrit d'abord devant l'enfant ; ensuite, seulement la première fois. */
    fun write(id: String, skill: Skill, sign: InkSign, question: String, showing: String, answer: String, stage: Face? = null) =
        Exercise.WriteSign(id, sign, skill, question, showing, answer, shown = young || !skills.isKnown(skill), stage = stage, cursive = sign is InkSign.Letter && cursive(skill))

    private val drawn = mutableMapOf<Skill, Int>()

    /** Choisit une bonne réponse : une fois sur deux, parmi ce qui fait encore hésiter l'enfant ; sinon, chacune à son tour. [name] : son nom dans le journal, voir [Exercise.item]. */
    fun <T> draw(skill: Skill, from: Iterable<T>, name: (T) -> String): T {
        val all = from.toList()
        val shaky = all.filter { name(it) in skills.hesitationsIn(skill) }
        if (shaky.isNotEmpty() && rng.nextBoolean()) return shaky.random(rng)
        val turn = drawn.getOrPut(skill) { startOf(skill, all.size) }
        drawn[skill] = turn + 1
        return inTurn(skill, all).let { it[turn % it.size] }
    }

    /** De quoi varier un décor : rien n'y est demandé. */
    fun <T> deck(cards: List<T>) = Deck(cards, rng)

    /** Les questions de [skill], chacune à son tour, d'une séance à l'autre aussi : celle d'hier ne revient qu'après toutes les autres. */
    fun <T> deck(skill: Skill, cards: List<T>) = Turns(from = startOf(skill, cards.size)) { inTurn(skill, cards) }

    /** Toujours le même ordre pour un savoir-faire, sans quoi les tours ne se suivraient pas d'un jour à l'autre. */
    private fun <T> inTurn(skill: Skill, cards: List<T>): List<T> = cards.shuffled(Random(skill.id.hashCode()))

    private fun startOf(skill: Skill, size: Int): Int = skills.timesPlayed(skill) ?: rng.nextInt(size.coerceAtLeast(1))
}

/** Un paquet de cartes mélangées : rien ne revient tant qu'il en reste. */
internal class Deck<T>(private val cards: List<T>, private val rng: Random) {
    private val left = mutableListOf<T>()

    fun next(): T {
        if (left.isEmpty()) left += cards.shuffled(rng)
        return left.removeAt(0)
    }
}

/** Les mêmes choses à tour de rôle, sans fin. [all] n'est rangé que si l'on s'en sert : une séance ne touche qu'à quelques paquets sur trente. */
internal class Turns<T>(from: Int = 0, all: () -> List<T>) {
    constructor(items: List<T>) : this(all = { items })

    private val items by lazy(LazyThreadSafetyMode.NONE, all)
    private var at = from

    fun next(): T = items[at++ % items.size]
}

internal fun entry(wordId: String): WordEntry = WordCatalog.byId.getValue(wordId)

/** Le mot seul, sans article, comme on le dit quand on écoute ses sons. */
internal fun spoken(wordId: String): String = entry(wordId).spoken

internal fun String.capitalized(): String = replaceFirstChar { it.uppercase() }

/** « les pommes, les poires et les bananes ». */
internal fun List<String>.listed(): String = if (size < 2) joinToString() else "${dropLast(1).joinToString(", ")} et ${last()}"

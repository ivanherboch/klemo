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

    /** Deux cartes en petite et en moyenne section ou si l'enfant bute, trois ensuite ou s'il est très à l'aise. */
    fun cards(skill: Skill): Int = when (skills.difficulty(skill)) {
        Difficulty.EASY -> 2
        Difficulty.NORMAL -> if (young) 2 else 3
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
        card: (T) -> Face,
    ): Exercise.PickCard {
        // Une seule fois par carte : certaines tirent au sort leur couleur ou leur position.
        val faces = (wrong + right).distinct().associateWith(card)
        val rightName = faces.getValue(right).nameIn(skill)
        fun isMixedUp(trap: T): Boolean = rightName != null && faces.getValue(trap).nameIn(skill)?.let { skills.mixesUp(skill, rightName, it) } == true
        val apart = skills.difficulty(skill) != Difficulty.HARD
        val all = (wrong.sortedBy { isMixedUp(it) == apart }.take(count - 1) + right).shuffled(rng)
        return Exercise.PickCard(id, skill, question, answer, all.map(faces::getValue), right = all.indexOf(right), stage = stage, names = name?.let(all::map).orEmpty())
    }

    /** La bonne réponse et des pièges, tous montrés par leur photo. */
    fun photos(id: String, skill: Skill, question: String, answer: String, right: String, wrong: List<String>, stage: Face? = null, named: Boolean = false, count: Int = cards(skill)) =
        pick(id, skill, question, answer, right, wrong.shuffled(rng), stage, count, name = if (named) ::spoken else null) { Face.Photo(it) }

    /** En moyenne section, Léo écrit d'abord devant l'enfant ; ensuite, seulement la première fois. */
    fun write(id: String, skill: Skill, sign: InkSign, question: String, showing: String, answer: String, stage: Face? = null) =
        Exercise.WriteSign(id, sign, skill, question, showing, answer, shown = young || !skills.isKnown(skill), stage = stage, cursive = sign is InkSign.Letter && cursive(skill))

    /** Tire une bonne réponse au sort : une fois sur deux, parmi ce qui fait encore hésiter l'enfant. [name] : son nom dans le journal, voir [Exercise.item]. */
    fun <T> draw(skill: Skill, from: Iterable<T>, name: (T) -> String): T {
        val shaky = from.filter { name(it) in skills.hesitationsIn(skill) }
        return (if (shaky.isNotEmpty() && rng.nextBoolean()) shaky else from.toList()).random(rng)
    }

    fun <T> deck(cards: List<T>) = Deck(cards, rng)
}

/** Un paquet de cartes mélangées : rien ne revient tant qu'il en reste. */
internal class Deck<T>(private val cards: List<T>, private val rng: Random) {
    private val left = mutableListOf<T>()

    fun next(): T {
        if (left.isEmpty()) left += cards.shuffled(rng)
        return left.removeAt(0)
    }
}

/** Les mêmes choses à tour de rôle, sans fin. */
internal class Turns<T>(private val items: List<T>) {
    private var at = 0

    fun next(): T = items[at++ % items.size]
}

internal fun entry(wordId: String): WordEntry = WordCatalog.byId.getValue(wordId)

/** Le mot seul, sans article, comme on le dit quand on écoute ses sons. */
internal fun spoken(wordId: String): String = entry(wordId).spoken

internal fun String.capitalized(): String = replaceFirstChar { it.uppercase() }

/** « les pommes, les poires et les bananes ». */
internal fun List<String>.listed(): String = if (size < 2) joinToString() else "${dropLast(1).joinToString(", ")} et ${last()}"

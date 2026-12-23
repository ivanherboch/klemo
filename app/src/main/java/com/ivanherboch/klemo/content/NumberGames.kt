package com.ivanherboch.klemo.content

import kotlin.random.Random

/**
 * Jeux de nombres, de formes, de motifs et de longueurs, d'après le programme de maternelle.
 * Moyenne section : quantités jusqu'à six, deux cartes. Ensuite : jusqu'à dix, trois cartes, et les chiffres.
 * Un nombre est toujours dit avec ce que l'on compte (« trois pommes »), jamais comme le numéro d'un objet.
 * [skills] : chaque jeu se simplifie ou se corse selon l'enfant, sans jamais dépasser le plus grand nombre de sa classe.
 */
internal class NumberGames(private val level: SchoolLevel, private val rng: Random, private val skills: SkillBook) {
    private val young = level == SchoolLevel.MOYENNE
    private val most = if (young) 6 else 10
    private val thingsLeft = Countable.entries.shuffled(rng).toMutableList()
    private val figures = listOf<Pair<Skill, (String) -> Exercise>>(Skill.SHAPE to ::shape, Skill.PATTERN to ::necklace, Skill.LENGTH to ::pencils)
    private val figuresLeft = mutableListOf<Pair<Skill, (String) -> Exercise>>()

    /** Une séance commence par une collection à construire, où l'on ne peut pas se tromper. */
    fun session(count: Int, id: (Int) -> String): List<Exercise> = when (level) {
        SchoolLevel.MOYENNE -> listOf(
            give(id(0), 2..3), find(id(1), 1..3), figure(id(2)), compare(id(3)), figure(id(4)), howMany(id(5), 2..4), give(id(6), 4..6),
        )
        SchoolLevel.GRANDE -> listOf(
            give(id(0), 4..7), howMany(id(1), 3..6), figure(id(2)), addSome(id(3)), figure(id(4)), missingNumber(id(5)),
            skills.pick(listOf(Skill.QUANTITY to { find(id(6), 5..10) }, Skill.COMPARE to { compare(id(6)) }), rng)(),
        )
        SchoolLevel.CP -> listOf(
            howMany(id(0), 5..10), addSome(id(1)), figure(id(2)), missingNumber(id(3)), takeAway(id(4)), figure(id(5)), compare(id(6)),
        )
    }.take(count)

    /** Un seul jeu de nombres, au milieu d'une séance complète : ce qui a posé problème un autre jour, sinon au hasard. */
    fun number(id: String): Exercise = skills.pick(
        when (level) {
            SchoolLevel.MOYENNE -> listOf(
                Skill.QUANTITY to { give(id, 2..4) },
                Skill.QUANTITY to { find(id, 1..4) },
                Skill.COMPARE to { compare(id) },
                Skill.QUANTITY to { howMany(id, 2..4) },
            )
            SchoolLevel.GRANDE -> listOf(
                Skill.QUANTITY to { give(id, 4..7) },
                Skill.QUANTITY to { howMany(id, 3..8) },
                Skill.QUANTITY to { find(id, 3..8) },
                Skill.COMPARE to { compare(id) },
                Skill.CALCULATE to { addSome(id) },
                Skill.NUMBER_LINE to { missingNumber(id) },
            )
            SchoolLevel.CP -> listOf(
                Skill.QUANTITY to { howMany(id, 5..10) },
                Skill.CALCULATE to { addSome(id) },
                Skill.CALCULATE to { takeAway(id) },
                Skill.NUMBER_LINE to { missingNumber(id) },
            )
        } + skills.toRevisit(figures).map { (skill, game) -> skill to { game(id) } },
        rng,
    )()

    /** Une forme, un collier ou des crayons : jamais deux fois le même jeu avant d'avoir vu les trois. */
    fun figure(id: String): Exercise {
        if (figuresLeft.isEmpty()) figuresLeft += figures
        val game = skills.pick(figuresLeft, rng)
        figuresLeft.removeAll { it.second == game }
        return game(id)
    }

    // ---- Difficulté ----

    private fun cards(skill: Skill): Int = when (skills.difficulty(skill)) {
        Difficulty.EASY -> 2
        Difficulty.NORMAL -> if (young) 2 else 3
        Difficulty.HARD -> 3
    }

    /** Quantités de [normal] ; plus petites si l'enfant bute, les plus grandes de la classe s'il est à l'aise. */
    private fun amounts(normal: IntRange): IntRange = when (skills.difficulty(Skill.QUANTITY)) {
        Difficulty.EASY -> 1..if (young) 3 else 5
        Difficulty.NORMAL -> normal
        Difficulty.HARD -> most / 2..most
    }

    // ---- Quantités ----

    private fun thing(): Countable {
        if (thingsLeft.isEmpty()) thingsLeft += Countable.entries.shuffled(rng)
        return thingsLeft.removeAt(0)
    }

    private fun give(id: String, range: IntRange) = Exercise.GiveObjects(id, thing(), amounts(range).random(rng))

    private fun find(id: String, range: IntRange): Exercise {
        val thing = thing()
        val right = amounts(range).random(rng)
        return pick(
            id, Skill.QUANTITY, "Où vois-tu ${thing.amount(right)} ?", "${thing.amount(right).capitalized()} !", right, nearby(right, Skill.QUANTITY),
        ) { group(it, thing) }
    }

    /** Les réponses sont des constellations de dé en moyenne section, et tant que l'enfant de grande section bute ; des chiffres ensuite. */
    private fun howMany(id: String, range: IntRange): Exercise {
        val thing = thing()
        val right = amounts(range).random(rng)
        val dots = young || (level == SchoolLevel.GRANDE && skills.isEasy(Skill.QUANTITY))
        return pick(
            id, Skill.QUANTITY, "Combien y a-t-il de ${thing.many} ?", "Il y a ${thing.amount(right)}.", right, nearby(right, Skill.QUANTITY),
            stage = group(right, thing),
        ) { if (dots) Face.Group(it) else Face.Digit(it) }
    }

    private fun compare(id: String): Exercise {
        val thing = thing()
        val gap = when (skills.difficulty(Skill.COMPARE)) {
            Difficulty.EASY -> 3
            Difficulty.NORMAL -> if (young) 2 else 1
            Difficulty.HARD -> 1
        }
        val few = (1..most - gap).random(rng)
        val many = (few + gap..minOf(most, few + gap + 2)).random(rng)
        val most = rng.nextBoolean()
        val (right, wrong) = if (most) many to few else few to many
        val word = if (most) "plus" else "moins"
        return pick(
            id, Skill.COMPARE, "Où y a-t-il le $word de ${thing.many} ?", "${thing.amount(right).capitalized()}, c'est $word que ${numberWord(wrong)}.", right, listOf(wrong),
        ) { group(it, thing) }
    }

    /** « Trois pommes et encore une, cela fait quatre pommes » : un de plus en grande section (deux si c'est facile), jusqu'à trois au CP. */
    private fun addSome(id: String): Exercise {
        val thing = thing()
        val cp = level == SchoolLevel.CP
        val (start, added) = when (skills.difficulty(Skill.CALCULATE)) {
            Difficulty.EASY -> 1..3 to 1..1
            Difficulty.NORMAL -> if (cp) 2..7 to 1..3 else 2..5 to 1..1
            Difficulty.HARD -> if (cp) 4..7 to 2..3 else 3..7 to 1..2
        }.let { (starts, more) -> starts.random(rng) to more.random(rng) }
        val more = if (added == 1) thing.unit else numberWord(added)
        val story = "${thing.amount(start).capitalized()}, et encore $more"
        return pick(
            id, Skill.CALCULATE, "$story. Combien cela fait-il ?", "$story, cela fait ${thing.amount(start + added)}.",
            start + added, nearby(start + added, Skill.CALCULATE), stage = Face.Group(start, thing, Spread.ROWS, added = added), card = Face::Digit,
        )
    }

    private fun takeAway(id: String): Exercise {
        val thing = thing()
        val (removed, start) = when (skills.difficulty(Skill.CALCULATE)) {
            Difficulty.EASY -> 1..1 to 5
            Difficulty.NORMAL -> 1..2 to 8
            Difficulty.HARD -> 1..3 to 10
        }.let { (less, upTo) -> less.random(rng).let { it to (it + 2..upTo).random(rng) } }
        val less = if (removed == 1) thing.unit else numberWord(removed)
        val left = start - removed
        return pick(
            id, Skill.CALCULATE, "Il y avait ${thing.amount(start)}. J'en enlève $less. Combien en reste-t-il ?", "Il reste ${thing.amount(left)}.",
            left, nearby(left, Skill.CALCULATE), stage = Face.Group(start, thing, Spread.ROWS, removed = removed), card = Face::Digit,
        )
    }

    private fun missingNumber(id: String): Exercise {
        val first = when (skills.difficulty(Skill.NUMBER_LINE)) {
            Difficulty.EASY -> 1..2
            Difficulty.NORMAL -> 1..most - 3
            Difficulty.HARD -> 4..most - 3
        }.random(rng)
        val values = List(4) { first + it }
        val missing = (1..2).random(rng)
        val right = values[missing]
        return pick(
            id, Skill.NUMBER_LINE, "Quel nombre manque ?", values.joinToString(", ") { numberWord(it) }.capitalized() + ".", right,
            nearby(right, Skill.NUMBER_LINE), stage = Face.NumberStrip(values, missing), card = Face::Digit,
        )
    }

    private fun group(count: Int, thing: Countable) = Face.Group(count, thing, Spread.entries.random(rng), seed = rng.nextInt(1_000))

    /** Quantités voisines ; en moyenne section au-delà de trois, et dans un jeu simplifié, l'écart est d'au moins deux pour se voir sans compter. */
    private fun nearby(right: Int, skill: Skill): List<Int> {
        val gap = if ((young && right > 3) || skills.isEasy(skill)) 2 else 1
        return (1..most).filter { it != right && it in right - gap - 1..right + gap + 1 && (it <= right - gap || it >= right + gap) }
            .shuffled(rng).take(cards(skill) - 1)
    }

    // ---- Formes, motifs, longueurs ----

    /** Chaque carte a sa couleur et sa position : seule la forme compte. Simplifié, le jeu garde toutes les formes droites. */
    private fun shape(id: String): Exercise {
        val known = if (young) Form.entries - Form.RECTANGLE else Form.entries
        val right = known.random(rng)
        // Un carré est aussi un rectangle : on ne le propose pas comme un piège.
        val wrong = known.filter { it != right && !(right == Form.RECTANGLE && it == Form.SQUARE) }.shuffled(rng).take(cards(Skill.SHAPE) - 1)
        val paints = Hue.entries.shuffled(rng).iterator()
        val turns = if (skills.isEasy(Skill.SHAPE)) listOf(0) else listOf(0, 20, 45, 90, 160)
        return pick(id, Skill.SHAPE, "Où est le ${right.spoken} ?", right.explained, right, wrong) {
            Face.Figure(it, paints.next(), turn = turns.random(rng), variant = rng.nextInt(3))
        }
    }

    /** Moyenne section, ou jeu simplifié : deux perles qui alternent, à prolonger. Ensuite : un motif de trois, avec un trou à combler. */
    private fun necklace(id: String): Exercise {
        val difficulty = skills.difficulty(Skill.PATTERN)
        val alternating = difficulty == Difficulty.EASY || (young && difficulty == Difficulty.NORMAL)
        val prolong = young || alternating
        val (a, b, c) = Hue.entries.shuffled(rng).map { Face.Figure(Form.DISC, it) }
        val motif = if (alternating) listOf(a, b) else listOf(listOf(a, a, b), listOf(a, b, b), listOf(a, b, c)).random(rng)
        val beads = List(6) { motif[it % motif.size] }
        val missing = if (prolong) beads.lastIndex else (3..5).random(rng)
        val right = beads[missing]
        val names = beads.map { it.color.spoken }
        val question = if (prolong) "${names.dropLast(1).joinToString(", ").capitalized()}. Quelle perle vient après ?" else "Quelle perle manque au collier ?"
        val wrong = (if (alternating) motif else listOf(a, b, c)).filter { it != right }.take(cards(Skill.PATTERN) - 1)
        return pick(id, Skill.PATTERN, question, names.joinToString(", ").capitalized() + ".", right, wrong, stage = Face.Necklace(beads, missing)) { it }
    }

    private fun pencils(id: String): Exercise {
        val lengths = if (cards(Skill.LENGTH) == 2) listOf(1f, 0.5f) else listOf(1f, 0.74f, 0.5f)
        val longest = rng.nextBoolean()
        val right = if (longest) lengths.first() else lengths.last()
        val paints = Hue.entries.shuffled(rng).iterator()
        val name = "le crayon le plus ${if (longest) "long" else "court"}"
        return pick(id, Skill.LENGTH, "Où est $name ?", "C'est $name.", right, lengths - right) { Face.Pencil(it, paints.next()) }
    }

    private fun <T> pick(id: String, skill: Skill, question: String, answer: String, right: T, wrong: List<T>, stage: Face? = null, card: (T) -> Face): Exercise =
        pickCard(id, skill, question, answer, right, wrong, rng, stage, card)
}

/** Les cartes sont mélangées : la bonne n'est jamais toujours à la même place. */
internal fun <T> pickCard(
    id: String,
    skill: Skill,
    question: String,
    answer: String,
    right: T,
    wrong: List<T>,
    rng: Random,
    stage: Face? = null,
    card: (T) -> Face,
): Exercise.PickCard {
    val all = (wrong + right).shuffled(rng)
    return Exercise.PickCard(id, skill, question, answer, all.map(card), right = all.indexOf(right), stage = stage)
}

private fun String.capitalized(): String = replaceFirstChar { it.uppercase() }

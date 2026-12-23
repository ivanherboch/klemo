package com.ivanherboch.klemo.content

import kotlin.random.Random

/**
 * Jeux de nombres, de formes, de motifs et de longueurs, d'après le programme de maternelle.
 * Moyenne section : quantités jusqu'à six, deux cartes. Ensuite : jusqu'à dix, trois cartes, et les chiffres.
 * Un nombre est toujours dit avec ce que l'on compte (« trois pommes »), jamais comme le numéro d'un objet.
 */
internal class NumberGames(private val level: SchoolLevel, private val rng: Random) {
    private val young = level == SchoolLevel.MOYENNE
    private val cards = if (young) 2 else 3
    private val most = if (young) 6 else 10
    private val thingsLeft = Countable.entries.shuffled(rng).toMutableList()
    private val figuresLeft = mutableListOf<(String) -> Exercise>()

    /** Une séance commence par une collection à construire, où l'on ne peut pas se tromper. */
    fun session(count: Int, id: (Int) -> String): List<Exercise> = when (level) {
        SchoolLevel.MOYENNE -> listOf(
            give(id(0), 2..3), find(id(1), 1..3), figure(id(2)), compare(id(3)), figure(id(4)), howMany(id(5), 2..4), give(id(6), 4..6),
        )
        SchoolLevel.GRANDE -> listOf(
            give(id(0), 4..7), howMany(id(1), 3..6), figure(id(2)), addSome(id(3)), figure(id(4)), missingNumber(id(5)), find(id(6), 5..10),
        )
        SchoolLevel.CP -> listOf(
            howMany(id(0), 5..10), addSome(id(1)), figure(id(2)), missingNumber(id(3)), takeAway(id(4)), figure(id(5)), compare(id(6)),
        )
    }.take(count)

    /** Un seul jeu de nombres, au milieu d'une séance complète. */
    fun number(id: String): Exercise = when (level) {
        SchoolLevel.MOYENNE -> listOf({ give(id, 2..4) }, { find(id, 1..4) }, { compare(id) }, { howMany(id, 2..4) })
        SchoolLevel.GRANDE -> listOf({ give(id, 4..7) }, { howMany(id, 3..8) }, { find(id, 3..8) }, { compare(id) }, { addSome(id) }, { missingNumber(id) })
        SchoolLevel.CP -> listOf({ howMany(id, 5..10) }, { addSome(id) }, { takeAway(id) }, { missingNumber(id) })
    }.random(rng)()

    /** Une forme, un collier ou des crayons : jamais deux fois le même jeu avant d'avoir vu les trois. */
    fun figure(id: String): Exercise {
        if (figuresLeft.isEmpty()) figuresLeft += listOf<(String) -> Exercise>(::shape, ::necklace, ::pencils).shuffled(rng)
        return figuresLeft.removeAt(0)(id)
    }

    // ---- Quantités ----

    private fun thing(): Countable {
        if (thingsLeft.isEmpty()) thingsLeft += Countable.entries.shuffled(rng)
        return thingsLeft.removeAt(0)
    }

    private fun give(id: String, range: IntRange) = Exercise.GiveObjects(id, thing(), range.random(rng))

    private fun find(id: String, range: IntRange): Exercise {
        val thing = thing()
        val right = range.random(rng)
        return pick(id, "Où vois-tu ${thing.amount(right)} ?", "${thing.amount(right).capitalized()} !", right, nearby(right)) { group(it, thing) }
    }

    /** Les réponses sont des constellations de dé en moyenne section, des chiffres ensuite. */
    private fun howMany(id: String, range: IntRange): Exercise {
        val thing = thing()
        val right = range.random(rng)
        return pick(
            id, "Combien y a-t-il de ${thing.many} ?", "Il y a ${thing.amount(right)}.", right, nearby(right), stage = group(right, thing), card = ::answer,
        )
    }

    private fun compare(id: String): Exercise {
        val thing = thing()
        val gap = if (young) 2 else 1
        val few = (1..most - gap).random(rng)
        val many = (few + gap..minOf(most, few + gap + 2)).random(rng)
        val most = rng.nextBoolean()
        val (right, wrong) = if (most) many to few else few to many
        val word = if (most) "plus" else "moins"
        return pick(
            id, "Où y a-t-il le $word de ${thing.many} ?", "${thing.amount(right).capitalized()}, c'est $word que ${numberWord(wrong)}.", right, listOf(wrong),
        ) { group(it, thing) }
    }

    /** « Trois pommes et encore une, cela fait quatre pommes » : un de plus en grande section, jusqu'à trois au CP. */
    private fun addSome(id: String): Exercise {
        val thing = thing()
        val added = if (level == SchoolLevel.CP) (1..3).random(rng) else 1
        val start = (2..if (level == SchoolLevel.CP) 7 else 5).random(rng)
        val more = if (added == 1) thing.unit else numberWord(added)
        val story = "${thing.amount(start).capitalized()}, et encore $more"
        return pick(
            id, "$story. Combien cela fait-il ?", "$story, cela fait ${thing.amount(start + added)}.", start + added, nearby(start + added),
            stage = Face.Group(start, thing, Spread.ROWS, added = added), card = ::answer,
        )
    }

    private fun takeAway(id: String): Exercise {
        val thing = thing()
        val removed = (1..2).random(rng)
        val start = (removed + 2..8).random(rng)
        val less = if (removed == 1) thing.unit else numberWord(removed)
        val left = start - removed
        return pick(
            id, "Il y avait ${thing.amount(start)}. J'en enlève $less. Combien en reste-t-il ?", "Il reste ${thing.amount(left)}.", left, nearby(left),
            stage = Face.Group(start, thing, Spread.ROWS, removed = removed), card = ::answer,
        )
    }

    private fun missingNumber(id: String): Exercise {
        val first = (1..most - 3).random(rng)
        val values = List(4) { first + it }
        val missing = (1..2).random(rng)
        val right = values[missing]
        return pick(
            id, "Quel nombre manque ?", values.joinToString(", ") { numberWord(it) }.capitalized() + ".", right, nearby(right),
            stage = Face.NumberStrip(values, missing), card = { Face.Digit(it) },
        )
    }

    private fun group(count: Int, thing: Countable) = Face.Group(count, thing, Spread.entries.random(rng), seed = rng.nextInt(1_000))

    private fun answer(count: Int): Face = if (young) Face.Group(count) else Face.Digit(count)

    /** Quantités voisines ; en moyenne section, au-delà de trois, l'écart est d'au moins deux pour se voir sans compter. */
    private fun nearby(right: Int): List<Int> {
        val gap = if (young && right > 3) 2 else 1
        return (1..most).filter { it != right && it in right - gap - 1..right + gap + 1 && (it <= right - gap || it >= right + gap) }
            .shuffled(rng).take(cards - 1)
    }

    // ---- Formes, motifs, longueurs ----

    /** Chaque carte a sa couleur et sa position : seule la forme compte. */
    private fun shape(id: String): Exercise {
        val known = if (young) Form.entries - Form.RECTANGLE else Form.entries
        val right = known.random(rng)
        // Un carré est aussi un rectangle : on ne le propose pas comme un piège.
        val wrong = known.filter { it != right && !(right == Form.RECTANGLE && it == Form.SQUARE) }.shuffled(rng).take(cards - 1)
        val paints = Hue.entries.shuffled(rng).iterator()
        return pick(id, "Où est le ${right.spoken} ?", right.explained, right, wrong) {
            Face.Figure(it, paints.next(), turn = listOf(0, 20, 45, 90, 160).random(rng), variant = rng.nextInt(3))
        }
    }

    /** Moyenne section : deux perles qui alternent, à prolonger. Ensuite : un motif de trois, avec un trou à combler. */
    private fun necklace(id: String): Exercise {
        val (a, b, c) = Hue.entries.shuffled(rng).map { Face.Figure(Form.DISC, it) }
        val motif = if (young) listOf(a, b) else listOf(listOf(a, a, b), listOf(a, b, b), listOf(a, b, c)).random(rng)
        val beads = List(6) { motif[it % motif.size] }
        val missing = if (young) beads.lastIndex else (3..5).random(rng)
        val right = beads[missing]
        val names = beads.map { it.color.spoken }
        val question = if (young) "${names.dropLast(1).joinToString(", ").capitalized()}. Quelle perle vient après ?" else "Quelle perle manque au collier ?"
        val wrong = (listOf(a, b, c) - right).let { if (young) it.filter { bead -> bead in motif } else it }.take(cards - 1)
        return pick(id, question, names.joinToString(", ").capitalized() + ".", right, wrong, stage = Face.Necklace(beads, missing)) { it }
    }

    private fun pencils(id: String): Exercise {
        val lengths = if (young) listOf(1f, 0.5f) else listOf(1f, 0.74f, 0.5f)
        val longest = rng.nextBoolean()
        val right = if (longest) lengths.first() else lengths.last()
        val paints = Hue.entries.shuffled(rng).iterator()
        val name = "le crayon le plus ${if (longest) "long" else "court"}"
        return pick(id, "Où est $name ?", "C'est $name.", right, lengths - right) { Face.Pencil(it, paints.next()) }
    }

    private fun <T> pick(id: String, question: String, answer: String, right: T, wrong: List<T>, stage: Face? = null, card: (T) -> Face): Exercise =
        pickCard(id, question, answer, right, wrong, rng, stage, card)
}

/** Les cartes sont mélangées : la bonne n'est jamais toujours à la même place. */
internal fun <T> pickCard(
    id: String,
    question: String,
    answer: String,
    right: T,
    wrong: List<T>,
    rng: Random,
    stage: Face? = null,
    card: (T) -> Face,
): Exercise.PickCard {
    val all = (wrong + right).shuffled(rng)
    return Exercise.PickCard(id, question, answer, all.map(card), right = all.indexOf(right), stage = stage)
}

private fun String.capitalized(): String = replaceFirstChar { it.uppercase() }

package com.ivanherboch.klemo.content

/**
 * Jeux de nombres, de formes, de tailles et de motifs, d'après le programme de maternelle.
 * Petite section : jusqu'à trois, puis quatre. Moyenne section : jusqu'à six, deux cartes. Ensuite : jusqu'à dix, trois cartes.
 * Un nombre est toujours dit avec ce que l'on compte (« trois pommes »), jamais comme le numéro d'un objet.
 * Chaque jeu se simplifie ou se corse selon l'enfant, sans jamais dépasser le plus grand nombre de sa classe.
 */
internal class NumberGames(private val setup: GameSetup) {
    private val rng = setup.rng
    private val skills = setup.skills
    private val young = setup.young
    private val youngest = setup.youngest
    private val most = if (youngest) 4 else if (young) 6 else 10
    private val things = setup.deck(Countable.entries)

    /** Quatre pièces au plus en petite section. */
    private val knownModels = Model.entries.filter { !youngest || it.pieces <= 4 }
    private val models = setup.deck(knownModels)
    private val weights = setup.deck(WEIGHTS)
    private val animals = setup.deck(QUEUE_ANIMALS)

    /** Le rectangle attend la grande section. */
    private val known = if (young) Form.entries - Form.RECTANGLE else Form.entries
    private val shapes = setup.deck(known)

    // ---- Quantités ----

    /** « Donne-moi trois pommes » : il y en a deux de trop, et Léo s'arrête au compte. L'enfant donne celles qu'il veut, sans pouvoir se tromper. */
    fun give(id: String): Exercise {
        val thing = things.next()
        val count = amounts(Skill.QUANTITY).random(rng)
        val pieces = List(count + 2) { Piece(Face.Photo(thing.wordId), (0 until count).toSet()) }
        return Exercise.Arrange(id, Skill.GIVE, Board.Plate(thing, count), pieces, "Donne-moi ${thing.amount(count)} !", "${thing.amount(count).capitalized()}, merci !")
    }

    /** « Où vois-tu trois pommes ? » ou « Combien y a-t-il de pommes ? ». */
    fun quantity(id: String): Exercise = if (rng.nextBoolean()) find(id) else howMany(id)

    private fun find(id: String): Exercise {
        val thing = things.next()
        val right = setup.draw(Skill.QUANTITY, amounts(Skill.QUANTITY), Int::toString)
        return setup.pick(id, Skill.QUANTITY, "Où vois-tu ${thing.amount(right)} ?", "${thing.amount(right).capitalized()} !", right, nearby(right, Skill.QUANTITY)) { group(it, thing) }
    }

    private fun howMany(id: String): Exercise {
        val thing = things.next()
        val right = setup.draw(Skill.QUANTITY, amounts(Skill.QUANTITY), Int::toString)
        return setup.pick(
            id, Skill.QUANTITY, "Combien y a-t-il de ${thing.many} ?", "Il y a ${thing.amount(right)}.", right, nearby(right, Skill.QUANTITY), stage = group(right, thing), card = answers(Skill.QUANTITY),
        )
    }

    /** Autant de poires que de pommes : la quantité ne dépend ni de l'objet ni de la façon de le poser. Deux grandes cartes, et huit objets au plus, pour pouvoir les compter. */
    fun sameQuantity(id: String): Exercise {
        val thing = things.next()
        val other = Countable.entries.filter { it != thing }.random(rng)
        val right = setup.draw(Skill.SAME_QUANTITY, amounts(Skill.SAME_QUANTITY), Int::toString).coerceAtMost(8)
        return setup.pick(
            id, Skill.SAME_QUANTITY, "Où y a-t-il autant de ${other.many} que de ${thing.many} ?", "${thing.amount(right).capitalized()} et ${other.amount(right)} : il y en a autant.",
            right, nearby(right, Skill.SAME_QUANTITY), stage = group(right, thing), count = 2,
        ) { group(it, other) }
    }

    fun compare(id: String): Exercise {
        val thing = things.next()
        val (few, many) = if (youngest) farApart() else closeQuantities()
        val larger = rng.nextBoolean()
        val (right, wrong) = if (larger) many to few else few to many
        val word = if (larger) "plus" else "moins"
        return setup.pick(
            id, Skill.COMPARE, "Où y a-t-il le $word de ${thing.many} ?", "${thing.amount(right).capitalized()}, c'est $word ${if (wrong == 1) "qu'${thing.unit}" else "que ${numberWord(wrong)}"}.", right, listOf(wrong),
        ) { group(it, thing) }
    }

    private fun closeQuantities(): Pair<Int, Int> {
        val gap = when (skills.difficulty(Skill.COMPARE)) {
            Difficulty.EASY -> 3
            Difficulty.NORMAL -> if (young) 2 else 1
            Difficulty.HARD -> 1
        }
        val few = (1..most - gap).random(rng)
        return few to (few + gap..minOf(most, few + gap + 2)).random(rng)
    }

    /** Petite section : au moins deux fois plus d'un côté que de l'autre. Cela se voit sans compter, alors on dépasse quatre. */
    private fun farApart(): Pair<Int, Int> {
        val (few, times) = when (skills.difficulty(Skill.COMPARE)) {
            Difficulty.EASY -> 1..2 to 4
            Difficulty.NORMAL -> 1..2 to 3
            Difficulty.HARD -> 2..4 to 2
        }
        return few.random(rng).let { it to it * times }
    }

    /** Une collection et une boîte fermée : on connaît le tout, on cherche ce qui est caché. */
    fun decompose(id: String): Exercise {
        val thing = things.next()
        val total = when (skills.difficulty(Skill.DECOMPOSE)) {
            Difficulty.EASY -> if (youngest) 2..2 else 2..3
            Difficulty.NORMAL -> if (youngest) 2..3 else if (young) 3..5 else 4..7
            Difficulty.HARD -> most - 1..most
        }.random(rng)
        val hidden = (1..total - 1).random(rng)
        val seen = total - hidden
        return setup.pick(
            id, Skill.DECOMPOSE, "Il y a ${thing.amount(total)} en tout. Combien y en a-t-il dans la boîte ?", "${thing.amount(seen).capitalized()}, et ${thing.amount(hidden)}, cela fait ${thing.amount(total)}.",
            hidden, nearby(hidden, Skill.DECOMPOSE), stage = Face.HiddenBox(thing, seen), card = answers(Skill.DECOMPOSE),
        )
    }

    /** Un partage juste : autant dans chaque assiette. */
    fun share(id: String): Exercise {
        val thing = things.next()
        val each = when (skills.difficulty(Skill.SHARE)) {
            Difficulty.EASY -> 1..2
            Difficulty.NORMAL -> 2..3
            Difficulty.HARD -> if (young) 2..3 else 3..5
        }.random(rng)
        val wrong = listOf(listOf(each + 1, each - 1), listOf(each - 1, each + 1)).shuffled(rng)
        return setup.pick(
            id, Skill.SHARE, "Deux enfants se partagent ${thing.amount(each * 2)}. Où est-ce que le partage est juste ?", "${thing.amount(each).capitalized()} pour chacun : le partage est juste.",
            listOf(each, each), wrong,
        ) { Face.Shares(thing, it) }
    }

    // ---- Chiffres et suite des nombres ----

    fun digit(id: String): Exercise {
        val right = setup.draw(Skill.DIGIT, amounts(Skill.DIGIT), Int::toString)
        // Le 6 et le 9 se retournent l'un dans l'autre : pas ensemble.
        val wrong = (1..if (youngest) amounts(Skill.DIGIT).last else most).filter { it != right && it + right != 15 }.shuffled(rng)
        return setup.pick(id, Skill.DIGIT, "Où est écrit le nombre ${numberWord(right)} ?", "C'est le nombre ${numberWord(right)}.", right, wrong, card = Face::Digit)
    }

    fun traceDigit(id: String) = Exercise.DigitTrace(id, (1..minOf(most, 9)).random(rng))

    /** Compter, puis écrire le nombre : le chiffre garde ainsi son sens. Dix s'écrit avec deux chiffres : Léo n'en lit qu'un. */
    fun writeNumber(id: String): Exercise {
        val thing = things.next()
        val count = amounts(Skill.WRITE_NUMBER).random(rng).coerceAtMost(9)
        return setup.write(
            id, Skill.WRITE_NUMBER, InkSign.Digit(count), "Combien y a-t-il de ${thing.many} ? Écris le nombre !",
            "Il y a ${thing.amount(count)}. Regarde, j'écris le nombre ${numberWord(count)}.", "Il y a ${thing.amount(count)}.", stage = group(count, thing),
        )
    }

    /** La comptine jusqu'à six en petite section, jusqu'à douze en moyenne section ; ensuite jusqu'à trente, par morceaux, et à rebours. */
    fun counting(id: String): Exercise {
        val stretches = if (youngest) listOf(1..6) else if (young) listOf(1..6, 1..10, 1..12) else listOf(1..10, 11..20, 21..30, 10 downTo 1)
        val numbers = stretches.random(rng).toList()
        return Exercise.Recite(id, Skill.COUNTING, numbers.map(::numberWord), numbers.map { it.toString() })
    }

    /** Un de plus en moyenne section ; un de plus ou un de moins ensuite. */
    fun oneMore(id: String): Exercise = if (young || rng.nextBoolean()) {
        added(id, Skill.ONE_MORE, start = amounts(Skill.ONE_MORE).random(rng).coerceAtMost(most - 1), more = 1)
    } else {
        removed(id, Skill.ONE_MORE, start = amounts(Skill.ONE_MORE).random(rng).coerceAtLeast(2), less = 1)
    }

    /** « Trois pommes, et encore deux » : un ou deux de plus en grande section, trois si l'enfant est à l'aise ou au CP ; des soustractions au CP. */
    fun calculate(id: String): Exercise {
        val cp = setup.level == SchoolLevel.CP
        val difficulty = skills.difficulty(Skill.CALCULATE)
        if (cp && rng.nextBoolean()) {
            val less = (1..difficulty.ordinal + 1).random(rng)
            return removed(id, Skill.CALCULATE, start = (less + 2..listOf(5, 8, 10)[difficulty.ordinal]).random(rng), less = less)
        }
        val (start, more) = when (difficulty) {
            Difficulty.EASY -> 1..3 to 1..1
            Difficulty.NORMAL -> if (cp) 2..7 to 1..3 else 2..5 to 1..2
            Difficulty.HARD -> 4..7 to 2..3
        }
        return added(id, Skill.CALCULATE, start.random(rng), more.random(rng))
    }

    private fun added(id: String, skill: Skill, start: Int, more: Int): Exercise {
        val thing = things.next()
        val story = "${thing.amount(start).capitalized()}, et encore ${if (more == 1) thing.unit else numberWord(more)}"
        return setup.pick(
            id, skill, "$story. Combien cela fait-il ?", "$story, cela fait ${thing.amount(start + more)}.", start + more, nearby(start + more, skill),
            stage = Face.Group(start, thing, Spread.ROWS, added = more), card = answers(skill),
        )
    }

    private fun removed(id: String, skill: Skill, start: Int, less: Int): Exercise {
        val thing = things.next()
        val left = start - less
        return setup.pick(
            id, skill, "Il y avait ${thing.amount(start)}. J'en enlève ${if (less == 1) thing.unit else numberWord(less)}. Combien en reste-t-il ?", "Il reste ${thing.amount(left)}.",
            left, nearby(left, skill), stage = Face.Group(start, thing, Spread.ROWS, removed = less), card = answers(skill),
        )
    }

    fun missingNumber(id: String): Exercise {
        val first = when (skills.difficulty(Skill.NUMBER_LINE)) {
            Difficulty.EASY -> 1..2
            Difficulty.NORMAL -> 1..most - 3
            Difficulty.HARD -> most / 2 - 1..most - 3
        }.random(rng)
        val values = List(4) { first + it }
        val missing = (1..2).random(rng)
        val right = values[missing]
        return setup.pick(
            id, Skill.NUMBER_LINE, "Quel nombre manque ?", values.joinToString(", ") { numberWord(it) }.capitalized() + ".", right, nearby(right, Skill.NUMBER_LINE),
            stage = Face.NumberStrip(values, missing), card = Face::Digit,
        )
    }

    /** Une file d'animaux : trois ou quatre en moyenne section, jusqu'à cinq ensuite. */
    fun rank(id: String): Exercise {
        val length = when (skills.difficulty(Skill.RANK)) {
            Difficulty.EASY -> 3
            Difficulty.NORMAL -> if (young) 3 else 4
            Difficulty.HARD -> if (young) 4 else 5
        }
        val queue = List(length) { animals.next() }.distinct().let { found -> found + (QUEUE_ANIMALS - found.toSet()).shuffled(rng).take(length - found.size) }
        val rank = (1..length).random(rng)
        val right = queue[rank - 1]
        return setup.photos(
            id, Skill.RANK, "Le premier est près du drapeau. Qui est le ${rankWord(rank)} ?", "Le ${rankWord(rank)}, c'est ${entry(right).spokenWithThe}.", right, queue - right, stage = Face.Queue(queue),
        )
    }

    /** Une ou deux cases, comme aux petits chevaux ; on recule aussi quand l'enfant est à l'aise. */
    fun move(id: String): Exercise {
        val difficulty = skills.difficulty(Skill.MOVE)
        val steps = if (difficulty == Difficulty.EASY) 1 else (1..if (young || difficulty == Difficulty.NORMAL) 2 else 3).random(rng)
        val back = difficulty == Difficulty.HARD && rng.nextBoolean()
        val at = if (back) (steps + 1..most).random(rng) else (1..most - steps).random(rng)
        val arrival = if (back) at - steps else at + steps
        val cells = if (steps == 1) "une case" else "${numberWord(steps)} cases"
        return setup.pick(
            id, Skill.MOVE, "Le pion est sur la case ${numberWord(at)}. Il ${if (back) "recule" else "avance"} de $cells. Où arrive-t-il ?", "Il arrive sur la case ${numberWord(arrival)}.",
            arrival, (listOf(at) + nearby(arrival, Skill.MOVE)).distinct().filter { it != arrival }, stage = Face.Track(most, at), card = Face::Digit,
        )
    }

    // ---- Difficulté des quantités ----

    /** Petites quantités si l'enfant bute, les plus grandes de la classe s'il est à l'aise. */
    private fun amounts(skill: Skill): IntRange = when (skills.difficulty(skill)) {
        Difficulty.EASY -> 1..if (youngest) 2 else if (young) 3 else 5
        Difficulty.NORMAL -> if (youngest) 1..3 else if (young) 2..4 else 3..8
        Difficulty.HARD -> most / 2..most
    }

    /** Des constellations de dé jusqu'en moyenne section, et tant que l'enfant de grande section bute ; des chiffres ensuite. */
    private fun answers(skill: Skill): (Int) -> Face =
        if (young || (setup.level == SchoolLevel.GRANDE && skills.isEasy(skill))) { count -> Face.Group(count) } else Face::Digit

    private fun group(count: Int, thing: Countable) = Face.Group(count, thing, Spread.entries.random(rng), seed = rng.nextInt(1_000))

    /** Quantités voisines ; jusqu'en moyenne section au-delà de trois, et dans un jeu simplifié, l'écart est d'au moins deux pour se voir sans compter. */
    private fun nearby(right: Int, skill: Skill): List<Int> {
        val gap = if ((young && right > 3) || skills.isEasy(skill)) 2 else 1
        val far = (1..most).filter { it != right }.sortedBy { kotlin.math.abs(it - right) }
        return far.filter { it !in right - gap + 1..right + gap - 1 }.take(setup.cards(skill)).shuffled(rng)
    }

    // ---- Formes, motifs et tailles ----

    /**
     * Chaque carte a sa couleur et sa position : seule la forme compte. Simplifié, le jeu garde toutes les formes droites.
     * En petite section, on cherche la même forme qu'un modèle, sans avoir à connaître son nom.
     */
    fun shape(id: String): Exercise {
        val right = setup.draw(Skill.SHAPE, known, Form::spoken)
        // Un carré est aussi un rectangle : on ne le propose pas comme un piège.
        val wrong = known.filter { it != right && !(right == Form.RECTANGLE && it == Form.SQUARE) }.shuffled(rng)
        val paints = Hue.entries.shuffled(rng).iterator()
        val turns = if (skills.isEasy(Skill.SHAPE)) listOf(0) else listOf(0, 20, 45, 90, 160)
        val question = if (youngest) "Regarde cette forme. Où est la même ?" else "Où est le ${right.spoken} ?"
        val answer = if (youngest) "C'est la même forme : un ${right.spoken}." else right.explained
        val stage = if (youngest) Face.Figure(right, paints.next()) else null
        return setup.pick(id, Skill.SHAPE, question, answer, right, wrong, stage) {
            Face.Figure(it, paints.next(), turn = turns.random(rng), variant = rng.nextInt(3))
        }
    }

    /** Le carré, le triangle et le disque en moyenne section ; le rectangle ensuite. */
    fun drawShape(id: String): Exercise = shapes.next().let { form ->
        setup.write(id, Skill.DRAW_SHAPE, InkSign.Shape(form), "Dessine un ${form.spoken} !", "Regarde, je dessine un ${form.spoken}.", form.explained)
    }

    /** Simplifié : un autre assemblage saute aux yeux. À l'aise : les mêmes formes, où seules deux couleurs ont changé de place. */
    fun assembly(id: String): Exercise {
        val model = models.next()
        val colors = Hue.entries.shuffled(rng).let { hues -> List(model.pieces) { hues[it % hues.size] } }
        val right = Face.Assembly(model, colors)
        val swapped = listOf(1, 2).map { shift -> Face.Assembly(model, colors.drop(shift) + colors.take(shift)) }.filter { it != right }.distinct()
        val others = (knownModels - model).shuffled(rng).map { other -> Face.Assembly(other, List(other.pieces) { colors[it % colors.size] }) }
        val wrong = when (skills.difficulty(Skill.ASSEMBLY)) {
            Difficulty.EASY -> others
            Difficulty.NORMAL -> if (young) others else swapped.take(1) + others
            Difficulty.HARD -> if (youngest) others else swapped + others
        }
        return setup.pick(id, Skill.ASSEMBLY, "Où est le même assemblage ?", "C'est le même : les formes et les couleurs sont à la même place.", right, wrong, stage = right) { it }
    }

    /** Petite et moyenne section, ou jeu simplifié : deux perles qui alternent, à prolonger. Ensuite : un motif de trois, avec un trou à combler. */
    fun necklace(id: String): Exercise {
        val difficulty = skills.difficulty(Skill.PATTERN)
        val alternating = youngest || difficulty == Difficulty.EASY || (young && difficulty == Difficulty.NORMAL)
        val prolong = young || alternating
        val (a, b, c) = Hue.entries.shuffled(rng).map { Face.Figure(Form.DISC, it) }
        val motif = if (alternating) listOf(a, b) else listOf(listOf(a, a, b), listOf(a, b, b), listOf(a, b, c)).random(rng)
        val beads = List(6) { motif[it % motif.size] }
        val missing = if (prolong) beads.lastIndex else (3..5).random(rng)
        val right = beads[missing]
        val names = beads.map { it.color.spoken }
        val question = if (prolong) "${names.dropLast(1).joinToString(", ").capitalized()}. Quelle perle vient après ?" else "Quelle perle manque au collier ?"
        val wrong = (if (alternating) motif else listOf(a, b, c)).filter { it != right }
        return setup.pick(id, Skill.PATTERN, question, names.joinToString(", ").capitalized() + ".", right, wrong, stage = Face.Necklace(beads, missing)) { it }
    }

    fun pencils(id: String): Exercise {
        // Petite section : deux longueurs très différentes, toujours.
        val lengths = if (youngest || setup.cards(Skill.LENGTH) == 2) listOf(1f, 0.5f) else listOf(1f, 0.74f, 0.5f)
        val longest = rng.nextBoolean()
        val right = if (longest) lengths.first() else lengths.last()
        val paints = Hue.entries.shuffled(rng).iterator()
        val name = "le crayon le plus ${if (longest) "long" else "court"}"
        return setup.pick(id, Skill.LENGTH, "Où est $name ?", "C'est $name.", right, lengths - right) { Face.Pencil(it, paints.next()) }
    }

    /** Les mêmes crayons sur chaque carte ; une seule les range du plus court au plus long. */
    fun sortedPencils(id: String): Exercise {
        val lengths = if (young || skills.isEasy(Skill.SORT_SIZE)) listOf(0.4f, 0.7f, 1f) else listOf(0.4f, 0.6f, 0.8f, 1f)
        val right = lengths.zip(Hue.entries.shuffled(rng)) { length, color -> Face.Pencil(length, color) }
        val wrong = generateSequence { right.shuffled(rng) }.filter { it != right && it != right.reversed() }.distinct().take(2).toList()
        return setup.pick(
            id, Skill.SORT_SIZE, "Où les crayons sont-ils rangés du plus court au plus long ?", "Ils sont rangés du plus court au plus long, comme un escalier.", right, wrong,
        ) { Face.PencilRow(it) }
    }

    /** « La taille ne dit pas le poids » : c'est la balance qui répond. */
    fun weight(id: String): Exercise {
        val (heavy, light) = weights.next()
        val heavier = rng.nextBoolean()
        val answer = if (heavier) {
            "La balance descend du côté le plus lourd : c'est ${entry(heavy).spokenWithThe}."
        } else {
            "La balance monte du côté le plus léger : c'est ${entry(light).spokenWithThe}."
        }
        val (right, wrong) = if (heavier) heavy to light else light to heavy
        return setup.photos(
            id, Skill.WEIGHT, "Regarde la balance. Qu'est-ce qui est le plus ${if (heavier) "lourd" else "léger"} ?", answer, right, listOf(wrong), stage = Face.Balance(heavy, light, heavyOnLeft = rng.nextBoolean()),
        )
    }

    private companion object {
        /** Un objet lourd, puis un léger, que tout enfant a déjà portés. */
        val WEIGHTS = listOf("pomme" to "bille", "livre" to "gomme", "botte" to "chaussette", "banane" to "fraise", "sac" to "stylo", "rocher" to "feuille", "pain" to "olive")

        val QUEUE_ANIMALS = listOf("chien", "lapin", "vache", "mouton", "poule", "cheval", "girafe", "ours")
    }
}

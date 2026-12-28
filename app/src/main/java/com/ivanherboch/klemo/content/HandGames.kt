package com.ivanherboch.klemo.content

/**
 * Les jeux de mains : on prend, on pose, on trie, on range, on partage. « La manipulation s'effectue d'abord » : ils font travailler
 * les mêmes savoir-faire que les cartes à choisir, qui viennent ensuite.
 * Petite section : un encastrement, deux familles, une balle autour d'une table. Puis chaque classe a les siens, d'après ses attendus.
 */
internal class HandGames(private val setup: GameSetup, private val reading: ReadingGames) {
    private val rng = setup.rng
    private val skills = setup.skills
    private val young = setup.young
    private val youngest = setup.youngest
    private val models = setup.deck(Skill.ASSEMBLY, Model.of(setup.level))
    private val parts = setup.deck(Skill.BODY, LeoPart.entries)
    private val animals = setup.deck(TRAVELLERS)
    private val rides = setup.deck(Ride.entries)
    private val snacks = setup.deck(listOf(Countable.APPLE, Countable.PEAR, Countable.BANANA))
    private val tales = Tale.entries.groupBy { it.skill }.mapValues { (skill, tales) -> setup.deck(skill, tales) }

    fun of(skill: Skill, id: String): Exercise = when (skill) {
        Skill.SHAPE -> if (youngest || rng.nextBoolean()) puzzle(id) else shapeBoxes(id)
        Skill.ASSEMBLY -> picture(id)
        Skill.CATEGORY -> families(id)
        Skill.COLORS -> colours(id)
        Skill.PATTERN -> if (youngest) sameNecklace(id) else longerNecklace(id)
        Skill.PLACE -> ball(id)
        Skill.BODY -> Exercise.TouchLeo(id, parts.next())
        Skill.SEATS -> seats(id)
        Skill.SHARE -> share(id)
        Skill.DECOMPOSE -> cup(id)
        Skill.NUMBER_LINE -> strip(id)
        Skill.RANK -> rank(id)
        Skill.SORT_SIZE -> stairs(id)
        Skill.SEQUENCE, Skill.DAY_MOMENTS, Skill.LIFE_CYCLE, Skill.MAKING -> story(id, skill)
        Skill.ENVIRONMENT -> bins(id)
        Skill.SPELL -> reading.spell(id)
        Skill.ORDER_SENTENCE -> reading.orderSentence(id)
        else -> error("Pas de jeu de mains pour $skill")
    }

    private fun <T> bySkill(skill: Skill, easy: T, normal: T, hard: T): T = when (skills.difficulty(skill)) {
        Difficulty.EASY -> easy
        Difficulty.NORMAL -> normal
        Difficulty.HARD -> hard
    }

    // ---- Formes et assemblages ----

    /** « Choisir et orienter une pièce » : une planche à encastrement, de deux à quatre trous ; le rectangle vient en grande section. */
    private fun puzzle(id: String): Exercise {
        val known = SOUGHT_HOLES.keys.filter { !young || it != Form.RECTANGLE }.shuffled(rng)
        val forms = when {
            youngest -> bySkill(Skill.SHAPE, known.take(2), known, known + known.random(rng))
            young -> bySkill(Skill.SHAPE, known, known + known.random(rng), known + known.random(rng))
            else -> bySkill(Skill.SHAPE, known.take(3), known, known)
        }.shuffled(rng)
        val paints = Hue.entries.shuffled(rng)
        val pieces = forms.mapIndexed { index, form ->
            Piece(Face.Figure(form, paints[index]), forms.indices.filter { forms[it] == form }.toSet(), "le ${form.spoken}", SOUGHT_HOLES.getValue(form))
        }
        return Exercise.Arrange(id, Skill.SHAPE, Board.Holes(forms), pieces.shuffled(rng), "Mets chaque forme dans son trou !", "Chaque forme est dans son trou.")
    }

    /** « Trier des formes », sans regarder la couleur ; ni la taille ni la position en grande section. Un carré est aussi un rectangle : jamais les deux ensemble. */
    private fun shapeBoxes(id: String): Exercise {
        val sides = if (young) Form.SQUARE else listOf(Form.SQUARE, Form.RECTANGLE).random(rng)
        val forms = listOf(Form.DISC, Form.TRIANGLE, sides).shuffled(rng).take(if (young) bySkill(Skill.SHAPE, 2, 2, 3) else bySkill(Skill.SHAPE, 2, 3, 3))
        val pieces = forms.flatMapIndexed { spot, form ->
            List(if (forms.size == 2 && spot == 0) 3 else 2) {
                Piece(Face.Figure(form, Hue.entries.random(rng), turn = if (young) 0 else TURNS.random(rng), variant = rng.nextInt(3)), setOf(spot), "un ${form.spoken}", form.explained)
            }
        }
        val boxes = forms.map(Home::FormBox)
        return Exercise.Arrange(
            id, Skill.SHAPE, Board.Sorting(boxes), pieces.shuffled(rng), "Mets chaque forme dans la boîte où elle est dessinée !", "Tout est rangé : ${boxes.map { it.holds }.listed()}.",
        )
    }

    /** « Reproduire un modèle », jusqu'à quatre pièces, puis cinq, puis huit. À partir de la grande section, on ne voit plus que l'ombre de l'image, comme pour un tangram. */
    private fun picture(id: String): Exercise {
        var model = models.next()
        if (skills.isEasy(Skill.ASSEMBLY)) while (model.pieces > 3) model = models.next()
        val hues = Hue.entries.shuffled(rng)
        // Deux pièces pareilles ont la même couleur : l'une ou l'autre, c'est juste.
        val twins = model.parts.map { name -> model.parts.indices.filter { model.parts[it] == name } }
        val whole = Face.Assembly(model, model.parts.indices.map { hues[twins[it].first() % hues.size] })
        val pieces = model.parts.mapIndexed { index, name -> Piece(Face.Part(whole, index), twins[index].toSet(), name, "Voilà $name. Regarde bien le modèle !") }
        val plain = !young && !skills.isEasy(Skill.ASSEMBLY)
        return Exercise.Arrange(id, Skill.ASSEMBLY, Board.Picture(whole, plain), pieces.shuffled(rng), "Fabrique ${model.spoken}, comme sur le modèle !", "Tu as fabriqué ${model.spoken}.")
    }

    // ---- Ranger ----

    /** « Attribuer un objet à une catégorie » : deux familles, chacune chez elle ; trois à partir de la grande section. */
    private fun families(id: String): Exercise {
        val counts = when {
            youngest -> listOf(perHome(Skill.CATEGORY), 2)
            young -> bySkill(Skill.CATEGORY, listOf(2, 2), listOf(3, 2), listOf(3, 3))
            else -> bySkill(Skill.CATEGORY, listOf(3, 2), listOf(2, 2, 2), listOf(3, 2, 2))
        }
        val families = HOMES.entries.shuffled(rng).take(counts.size)
        val pieces = families.flatMapIndexed { spot, (family, home) ->
            family.wordIds.shuffled(rng).take(counts[spot]).map { word ->
                val name = entry(word).spokenWithThe
                Piece(Face.Photo(word), setOf(spot), "$name, ${home.inside}", "${name.capitalized()}, c'est ${family.one} : ${home.inside} !")
            }
        }
        val homes = families.map { it.value }
        val everything = homes.map { "${it.holds} ${it.inside}" }.listed()
        return Exercise.Arrange(id, Skill.CATEGORY, Board.Sorting(homes), pieces.shuffled(rng), "Range $everything !", "Tout est rangé : $everything.")
    }

    /** Trier par couleur, quelle que soit la forme. */
    private fun colours(id: String): Exercise {
        val hues = Hue.entries.shuffled(rng).take(2)
        val pieces = hues.flatMapIndexed { spot, hue ->
            val box = Home.PaintedBox(hue)
            (SOUGHT_HOLES.keys - Form.RECTANGLE).shuffled(rng).take(if (spot == 0) perHome(Skill.COLORS) else 2).map {
                Piece(Face.Figure(it, hue), setOf(spot), hue.spoken, "Cette forme est ${hue.feminine} : ${box.inside} !")
            }
        }
        val boxes = hues.map(Home::PaintedBox)
        return Exercise.Arrange(
            id, Skill.COLORS, Board.Sorting(boxes), pieces.shuffled(rng), "Range ${boxes.map { "${it.holds} ${it.inside}" }.listed()} !", "Tout est rangé : ${boxes.map { it.inside }.listed()}.",
        )
    }

    /** Trier les déchets : les emballages et les restes de repas ; le verre vient ensuite. */
    private fun bins(id: String): Exercise {
        val counts = if (young) bySkill(Skill.ENVIRONMENT, listOf(2, 2), listOf(3, 2), listOf(3, 2)) else bySkill(Skill.ENVIRONMENT, listOf(2, 2), listOf(2, 2, 1), listOf(3, 2, 1))
        val homes = listOf(Bin.YELLOW, Bin.BROWN, Bin.GREEN).take(counts.size)
        val pieces = homes.flatMapIndexed { spot, bin ->
            WASTE.getValue(bin).shuffled(rng).take(counts[spot]).map { (name, face) -> Piece(face, setOf(spot), "$name, ${bin.inside}", "${name.capitalized()} ? ${bin.inside.capitalized()}, on met ${bin.holds} !") }
        }
        val told = if (young) "La jaune, pour les emballages. La marron, pour les restes de repas." else homes.joinToString(" ") { "${it.inside.capitalized()}, on met ${it.holds}." }
        return Exercise.Arrange(
            id, Skill.ENVIRONMENT, Board.Sorting(homes), pieces.shuffled(rng), "Trie les déchets ! $told", "Tout est trié : on pourra s'en resservir.",
        )
    }

    /** Petite section : quatre choses à ranger, ou cinq quand l'enfant est à l'aise. */
    private fun perHome(skill: Skill) = bySkill(skill, 2, 2, 3)

    // ---- Suites ----

    /** « Recopier à l'identique un motif répétitif » : deux couleurs qui alternent. */
    private fun sameNecklace(id: String): Exercise {
        val (a, b) = Hue.entries.shuffled(rng)
        val model = List(bySkill(Skill.PATTERN, 4, 4, 6)) { if (it % 2 == 0) a else b }
        val pieces = model.map { hue -> bead(hue, model.indices.filter { model[it] == hue }) }
        val names = model.joinToString(", ") { it.spoken }
        return Exercise.Arrange(id, Skill.PATTERN, Board.Thread(model), pieces.shuffled(rng), "Regarde mon collier : $names. Fais le même !", "${names.capitalized()} : c'est le même collier.")
    }

    /**
     * « Prolonger l'amorce d'un motif répétitif » : le motif est enfilé deux fois, l'enfant continue. Deux perles qui alternent d'abord,
     * puis un motif de trois. Il y a plus de perles que de places : la dernière aussi se choisit.
     */
    private fun longerNecklace(id: String): Exercise {
        val (a, b, c) = Hue.entries.shuffled(rng)
        val alternating = listOf(a, b)
        val motif = if (young) bySkill(Skill.PATTERN, alternating, alternating, listOf(a, b, b)) else bySkill(Skill.PATTERN, alternating, listOf(listOf(a, a, b), listOf(a, b, b)).random(rng), listOf(a, b, c))
        val begun = motif.size * 2
        val board = Board.Thread(List(begun + if (skills.isEasy(Skill.PATTERN)) 2 else 3) { motif[it % motif.size] }, begun)
        val pieces = ((0 until board.spots).map(board::bead) + motif.distinct()).map { hue -> bead(hue, (0 until board.spots).filter { board.bead(it) == hue }) }
        val start = board.model.take(begun).joinToString(", ") { it.spoken }.capitalized()
        return Exercise.Arrange(
            id, Skill.PATTERN, board, pieces.shuffled(rng), "$start… Continue le collier !", board.model.joinToString(", ") { it.spoken }.capitalized() + ".",
        )
    }

    private fun bead(hue: Hue, fits: List<Int>) = Piece(Face.Figure(Form.DISC, hue), fits.toSet(), hue.spoken)

    /** « Ordonner des objets selon leur longueur » : l'escalier de crayons. */
    private fun stairs(id: String): Exercise {
        val steps = if (young) bySkill(Skill.SORT_SIZE, 3, 3, 4) else bySkill(Skill.SORT_SIZE, 3, 4, 5)
        val paints = Hue.entries.shuffled(rng)
        val pieces = List(steps) { step ->
            Piece(Face.Pencil(SHORTEST + (1f - SHORTEST) * step / (steps - 1), paints[step % paints.size]), setOf(step), sought = "Compare avec les autres : lequel dépasse ?")
        }
        return Exercise.Arrange(
            id, Skill.SORT_SIZE, Board.Stairs(steps), pieces.shuffled(rng), "Range les crayons du plus court au plus long !", "Du plus court au plus long : on dirait un escalier.",
        )
    }

    /** « Restituer la chronologie d'une histoire simple », d'une journée, d'une vie ou d'une fabrication : ses trois images, dans l'ordre. */
    private fun story(id: String, skill: Skill): Exercise {
        val tale = tales.getValue(skill).next()
        val pieces = tale.steps.mapIndexed { rank, step -> Piece(Face.Step(tale, rank), setOf(rank), step, "Toi, tu as pris $step.") }
        return Exercise.Arrange(id, skill, Board.Story(tale), pieces.shuffled(rng), "${tale.opening} Remets les images dans l'ordre !", tale.told)
    }

    // ---- Espace ----

    /** « Dans, sur, sous, devant, derrière, à côté » : ce n'est plus à regarder, c'est à faire. La boîte vient quand les mots de la table sont connus. */
    private fun ball(id: String): Exercise {
        val family = when {
            skills.isEasy(Skill.PLACE) || !skills.isKnown(Skill.PLACE) -> PlaceFamily.TABLE
            young -> listOf(PlaceFamily.TABLE, PlaceFamily.BOX).random(rng)
            else -> PlaceFamily.BOX
        }
        val places = Place.entries.filter { it.family == family }
        val right = places.random(rng)
        val order = "Mets la balle ${right.spoken} !"
        return Exercise.Arrange(id, Skill.PLACE, Board.Around(places), listOf(Piece(Face.Ball, setOf(places.indexOf(right)), sought = order)), order, "La balle est ${right.spoken}.")
    }

    // ---- Nombres ----

    /** « La situation du voyageur » : juste ce qu'il faut de voyageurs pour remplir le wagon, un par siège. Il en reste toujours sur le quai. */
    fun seats(id: String): Exercise {
        val seats = bySkill(Skill.SEATS, 2..2, 2..3, 3..4).random(rng)
        val ride = rides.next()
        val pieces = someAnimals(seats + LEFT_BEHIND).map { Piece(Face.Photo(it), (0 until seats).toSet()) }
        return Exercise.Arrange(
            id, Skill.SEATS, Board.Wagon(seats, ride), pieces, ride.asked, "${numberWord(seats).capitalized()} sièges, ${numberWord(seats)} voyageurs : ${ride.ready} ${ride.others}",
        )
    }

    /** « Décomposer » avec ses mains, avant la boîte fermée : l'enfant cache lui-même des billes sous un gobelet, et voit celles qui restent. */
    fun cup(id: String): Exercise.Arrange {
        val total = bySkill(Skill.DECOMPOSE, 2..3, 2..4, 3..4).random(rng)
        val hidden = (1 until total).random(rng)
        val thing = Countable.MARBLE
        val pieces = List(total) { Piece(Face.Photo(thing.wordId), (0 until hidden).toSet()) }
        return Exercise.Arrange(
            id, Skill.DECOMPOSE, Board.Cup(thing, hidden, total), pieces, "Voici ${thing.amount(total)}. Cache ${thing.amount(hidden)} sous le gobelet !",
            "${thing.amount(hidden).capitalized()} sous le gobelet, et ${thing.amount(total - hidden)} à côté : cela fait ${thing.amount(total)}.",
        )
    }

    /** « Distribuer des objets un à un » entre deux invités, et réajuster : une assiette qui a sa part n'en prend plus. */
    private fun share(id: String): Exercise {
        val each = (if (young) bySkill(Skill.SHARE, 2..2, 2..3, 3..3) else bySkill(Skill.SHARE, 2..2, 3..4, 4..5)).random(rng)
        val thing = snacks.next()
        val guests = someAnimals(2)
        val (one, other) = guests.map { entry(it).spokenWithThe }
        val pieces = List(each * 2) { Piece(Face.Photo(thing.wordId), setOf(0, 1), sought = "Il en faut autant pour chacun !") }
        return Exercise.Arrange(
            id, Skill.SHARE, Board.Share(guests, thing, each), pieces, "Partage les ${thing.many} entre $one et $other. Il en faut autant pour chacun !",
            "${thing.amount(each).capitalized()} pour $one, ${thing.amount(each)} pour $other : le partage est juste.",
        )
    }

    /** « Compléter une bande numérique lacunaire » : jusqu'à six en moyenne section, puis jusqu'à dix. Le premier nombre est toujours là, pour compter à partir de lui. */
    private fun strip(id: String): Exercise {
        val first = if (young) 1 else bySkill(Skill.NUMBER_LINE, 1..1, 1..5, 3..5).random(rng)
        val values = List(if (young && skills.isEasy(Skill.NUMBER_LINE)) 4 else 6) { first + it }
        val missing = (1..values.lastIndex).shuffled(rng).take(if (young) bySkill(Skill.NUMBER_LINE, 2, 2, 3) else bySkill(Skill.NUMBER_LINE, 2, 3, 4)).sorted()
        val pieces = missing.mapIndexed { spot, at -> numberWord(values[at]).let { Piece(Face.Digit(values[at]), setOf(spot), it, "Toi, tu as pris le nombre $it.") } }
        return Exercise.Arrange(
            id, Skill.NUMBER_LINE, Board.Strip(values, missing), pieces.shuffled(rng), "Des nombres sont tombés ! Remets chaque nombre à sa place.",
            values.joinToString(", ") { numberWord(it) }.capitalized() + ".",
        )
    }

    /** « Occuper un rang donné » : le premier siège est contre la locomotive. */
    private fun rank(id: String): Exercise {
        val board = Board.Ranks(if (young) bySkill(Skill.RANK, 3, 4, 5) else bySkill(Skill.RANK, 4, 5, 5))
        val rank = (1..board.seats).random(rng)
        val animal = animals.next()
        val name = entry(animal).spokenWithThe
        val piece = Piece(Face.Photo(animal), setOf(board.spotOf(rank)), sought = "On compte depuis la locomotive : ${(1..rank).joinToString(", ") { rankWord(it) }}.")
        return Exercise.Arrange(
            id, Skill.RANK, board, listOf(piece), "Le premier siège est contre la locomotive. Mets $name sur le ${rankWord(rank)} siège !", "${name.capitalized()} est sur le ${rankWord(rank)} siège.",
        )
    }

    /** [count] animaux différents, jamais toujours les mêmes. */
    private fun someAnimals(count: Int): List<String> {
        val found = List(count) { animals.next() }.distinct()
        return found + (TRAVELLERS - found.toSet()).shuffled(rng).take(count - found.size)
    }

    companion object {
        /** Ce qui se travaille avec les mains dans cette classe, et remplit sa boîte à jouets. */
        fun skillsOf(level: SchoolLevel): List<Skill> = if (level == SchoolLevel.PETITE) FIRST_SKILLS else LATER_SKILLS.filter { it in level.skills }

        private val FIRST_SKILLS = listOf(Skill.SHAPE, Skill.SEATS, Skill.BODY, Skill.ASSEMBLY, Skill.CATEGORY, Skill.COLORS, Skill.PATTERN, Skill.PLACE, Skill.DECOMPOSE)
        private val LATER_SKILLS = listOf(
            Skill.ASSEMBLY, Skill.SHARE, Skill.PATTERN, Skill.SEQUENCE, Skill.SHAPE, Skill.SORT_SIZE, Skill.NUMBER_LINE, Skill.CATEGORY, Skill.RANK, Skill.PLACE,
            Skill.SPELL, Skill.DAY_MOMENTS, Skill.LIFE_CYCLE, Skill.ENVIRONMENT, Skill.MAKING, Skill.ORDER_SENTENCE,
        )

        private const val LEFT_BEHIND = 2

        /** Le plus petit crayon, par rapport au plus grand. */
        private const val SHORTEST = 0.4f
        private val TURNS = listOf(0, 20, 45, 90, 160)
        private val TRAVELLERS = listOf("chien", "lapin", "vache", "mouton", "poule", "cheval", "ours", "chat")
        private val HOMES = mapOf(
            Family.ANIMALS to FamilyHome.MEADOW, Family.FRUITS to FamilyHome.BASKET, Family.CLOTHES to FamilyHome.WARDROBE, Family.VEHICLES to FamilyHome.GARAGE,
        )

        private val WASTE = mapOf(
            Bin.YELLOW to listOf(Sketch.PLASTIC_BOTTLE, Sketch.CAN, Sketch.CARTON, Sketch.NEWSPAPER).map { it.spoken to drawn(it) },
            Bin.BROWN to listOf(Sketch.PEEL.spoken to drawn(Sketch.PEEL), "un trognon de pomme" to Face.Step(Tale.APPLE, 2)),
            Bin.GREEN to listOf(Sketch.JAR.spoken to drawn(Sketch.JAR)),
        )

        private val SOUGHT_HOLES = mapOf(
            Form.DISC to "Cherche le trou tout rond !",
            Form.SQUARE to "Cherche le trou carré, avec ses quatre côtés !",
            Form.TRIANGLE to "Cherche le trou pointu, le triangle !",
            Form.RECTANGLE to "Cherche le trou tout en longueur, le rectangle !",
        )
    }
}

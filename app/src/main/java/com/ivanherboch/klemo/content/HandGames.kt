package com.ivanherboch.klemo.content

/**
 * Les jeux de mains de la petite section : avant quatre ans, on apprend en prenant, en posant, en triant et en montrant.
 * Ils font travailler les mêmes savoir-faire que les cartes à choisir, qui viennent ensuite.
 */
internal class HandGames(private val setup: GameSetup) {
    private val rng = setup.rng
    private val skills = setup.skills
    private val models = setup.deck(Model.entries.filter { it.pieces <= MOST_PIECES })
    private val parts = setup.deck(LeoPart.entries)
    private val travellers = setup.deck(TRAVELLERS)

    fun of(skill: Skill, id: String): Exercise = when (skill) {
        Skill.SHAPE -> puzzle(id)
        Skill.ASSEMBLY -> picture(id)
        Skill.CATEGORY -> families(id)
        Skill.COLORS -> colours(id)
        Skill.PATTERN -> thread(id)
        Skill.PLACE -> ball(id)
        Skill.BODY -> Exercise.TouchLeo(id, parts.next())
        Skill.SEATS -> seats(id)
        else -> error("Pas de jeu de mains pour $skill")
    }

    /** « Choisir et orienter une pièce » : une planche à encastrement, de deux trous puis trois ; quatre quand l'enfant est à l'aise. */
    private fun puzzle(id: String): Exercise {
        val known = SOUGHT_HOLES.keys.shuffled(rng)
        val forms = when (skills.difficulty(Skill.SHAPE)) {
            Difficulty.EASY -> known.take(2)
            Difficulty.NORMAL -> known
            Difficulty.HARD -> known + known.random(rng)
        }.shuffled(rng)
        val paints = Hue.entries.shuffled(rng)
        val pieces = forms.mapIndexed { index, form ->
            Piece(Face.Figure(form, paints[index]), forms.indices.filter { forms[it] == form }.toSet(), "le ${form.spoken}", SOUGHT_HOLES.getValue(form))
        }
        return Exercise.Arrange(id, Skill.SHAPE, Board.Holes(forms), pieces.shuffled(rng), "Mets chaque forme dans son trou !", "Chaque forme est dans son trou.")
    }

    /** « Des constructions de trois ou quatre pièces, d'après un modèle. » */
    private fun picture(id: String): Exercise {
        var model = models.next()
        if (skills.isEasy(Skill.ASSEMBLY)) while (model.pieces > 3) model = models.next()
        val whole = Face.Assembly(model, Hue.entries.shuffled(rng).take(model.pieces))
        val pieces = model.parts.mapIndexed { index, name -> Piece(Face.Part(whole, index), setOf(index), name, "Voilà $name. Regarde bien le modèle !") }
        return Exercise.Arrange(id, Skill.ASSEMBLY, Board.Picture(whole), pieces.shuffled(rng), "Fabrique ${model.spoken}, comme sur le modèle !", "Tu as fabriqué ${model.spoken}.")
    }

    /** « Attribuer un objet à une catégorie » : deux familles, chacune chez elle. */
    private fun families(id: String): Exercise {
        val homes = HOMES.entries.shuffled(rng).take(2)
        val pieces = homes.flatMapIndexed { spot, (family, home) ->
            family.wordIds.shuffled(rng).take(if (spot == 0) perHome(Skill.CATEGORY) else 2).map { word ->
                val name = entry(word).spokenWithThe
                Piece(Face.Photo(word), setOf(spot), "$name, ${home.inside}", "${name.capitalized()}, c'est ${family.one} : ${home.inside} !")
            }
        }
        val (one, other) = homes.map { it.value }
        return Exercise.Arrange(
            id, Skill.CATEGORY, Board.Sorting(listOf(one, other)), pieces.shuffled(rng), "Range ${one.holds} ${one.inside}, et ${other.holds} ${other.inside} !",
            "Tout est rangé : ${one.holds} ${one.inside}, ${other.holds} ${other.inside}.",
        )
    }

    /** Trier par couleur, quelle que soit la forme. */
    private fun colours(id: String): Exercise {
        val hues = Hue.entries.shuffled(rng).take(2)
        val pieces = hues.flatMapIndexed { spot, hue ->
            val box = Home.PaintedBox(hue)
            SOUGHT_HOLES.keys.shuffled(rng).take(if (spot == 0) perHome(Skill.COLORS) else 2).map {
                Piece(Face.Figure(it, hue), setOf(spot), hue.spoken, "Cette forme est ${hue.feminine} : ${box.inside} !")
            }
        }
        val (one, other) = hues.map(Home::PaintedBox)
        return Exercise.Arrange(
            id, Skill.COLORS, Board.Sorting(listOf(one, other)), pieces.shuffled(rng), "Range ${one.holds} ${one.inside}, et ${other.holds} ${other.inside} !",
            "Tout est rangé : ${one.inside}, et ${other.inside}.",
        )
    }

    /** Quatre choses à ranger, ou cinq quand l'enfant est à l'aise. */
    private fun perHome(skill: Skill) = if (skills.difficulty(skill) == Difficulty.HARD) 3 else 2

    /** « Recopier à l'identique un motif répétitif » : deux couleurs qui alternent. */
    private fun thread(id: String): Exercise {
        val (a, b) = Hue.entries.shuffled(rng)
        val model = List(if (skills.difficulty(Skill.PATTERN) == Difficulty.HARD) 6 else 4) { if (it % 2 == 0) a else b }
        val pieces = model.map { hue -> Piece(Face.Figure(Form.DISC, hue), model.indices.filter { model[it] == hue }.toSet(), hue.spoken) }
        val names = model.joinToString(", ") { it.spoken }
        return Exercise.Arrange(id, Skill.PATTERN, Board.Thread(model), pieces.shuffled(rng), "Regarde mon collier : $names. Fais le même !", "${names.capitalized()} : c'est le même collier.")
    }

    /** « Dans, sur, sous, à côté » : ce n'est plus à regarder, c'est à faire. */
    private fun ball(id: String): Exercise {
        val places = Place.entries.filter { it.family == PlaceFamily.TABLE }
        val right = places.random(rng)
        val order = "Mets la balle ${right.spoken} !"
        return Exercise.Arrange(id, Skill.PLACE, Board.Table(places), listOf(Piece(Face.Ball, setOf(places.indexOf(right)), sought = order)), order, "La balle est ${right.spoken}.")
    }

    /** « La situation du voyageur » : juste ce qu'il faut de voyageurs pour remplir le wagon, un par siège. Il en reste toujours sur le quai. */
    fun seats(id: String): Exercise {
        val seats = when (skills.difficulty(Skill.SEATS)) {
            Difficulty.EASY -> 2..2
            Difficulty.NORMAL -> 2..3
            Difficulty.HARD -> 3..4
        }.random(rng)
        val waiting = List(seats + LEFT_BEHIND) { travellers.next() }.distinct().let { it + (TRAVELLERS - it.toSet()).shuffled(rng).take(seats + LEFT_BEHIND - it.size) }
        val pieces = waiting.map { Piece(Face.Photo(it), (0 until seats).toSet()) }
        return Exercise.Arrange(
            id, Skill.SEATS, Board.Wagon(seats), pieces, "Le train va partir ! Mets un voyageur sur chaque siège.",
            "${numberWord(seats).capitalized()} sièges, ${numberWord(seats)} voyageurs : le train peut partir !",
        )
    }

    companion object {
        /** Ce qui se travaille d'abord avec les mains. */
        val SKILLS = listOf(Skill.SHAPE, Skill.SEATS, Skill.BODY, Skill.ASSEMBLY, Skill.CATEGORY, Skill.COLORS, Skill.PATTERN, Skill.PLACE)

        private const val MOST_PIECES = 4
        private const val LEFT_BEHIND = 2
        private val TRAVELLERS = listOf("chien", "lapin", "vache", "mouton", "poule", "cheval", "ours", "chat")
        private val HOMES = mapOf(
            Family.ANIMALS to FamilyHome.MEADOW, Family.FRUITS to FamilyHome.BASKET, Family.CLOTHES to FamilyHome.WARDROBE, Family.VEHICLES to FamilyHome.GARAGE,
        )

        /** Les trois premières formes ; le rectangle attend la grande section. */
        private val SOUGHT_HOLES = mapOf(
            Form.DISC to "Cherche le trou tout rond !",
            Form.SQUARE to "Cherche le trou carré, avec ses quatre côtés !",
            Form.TRIANGLE to "Cherche le trou pointu, le triangle !",
        )
    }
}

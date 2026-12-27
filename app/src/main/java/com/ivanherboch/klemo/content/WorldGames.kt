package com.ivanherboch.klemo.content

import kotlin.math.abs

/**
 * Jeux du monde : le vivant, le corps, les objets, les matières, l'espace et le temps, d'après le programme de maternelle.
 * Chaque réponse redit une phrase entière et vraie : l'enfant apprend aussi quand il s'est trompé.
 */
internal class WorldGames(private val setup: GameSetup) {
    private val rng = setup.rng
    private val young = setup.young
    private val youngest = setup.youngest
    private val factsLeft = FACTS.filter { it.from <= setup.level }.groupBy { it.skill }.mapValues { (skill, facts) -> setup.deck(skill, facts) }
    private val moments = setup.deck(Skill.TIME, MOMENTS.filter { if (youngest) it.from == SchoolLevel.PETITE else it.from in SchoolLevel.MOYENNE..setup.level })
    private val pairs = setup.deck(Skill.LEFT_RIGHT, PAIRS.flatMap { pair -> listOf(pair to Heading.LEFT, pair to Heading.RIGHT) })
    private val bodyParts = setup.deck(Skill.BODY, BODY_PARTS)
    private val tales = Tale.entries.filter { !youngest || it.daily }.groupBy { it.skill }.mapValues { (skill, tales) -> setup.deck(skill, tales) }

    /** Une question dont la réponse est une photo, tirée de [FACTS]. */
    fun fact(id: String, skill: Skill): Exercise = ask(id, factsLeft.getValue(skill).next())

    private fun ask(id: String, fact: Fact) = setup.photos(id, fact.skill, fact.question, fact.answer, fact.right, fact.wrong)

    /** Nommer les parties de son corps en petite section ; ensuite, dire à quoi elles servent, et qui est le plus jeune. */
    fun body(id: String): Exercise {
        if (!youngest) return fact(id, Skill.BODY)
        val part = bodyParts.next()
        return setup.photos(id, Skill.BODY, "Où est ${entry(part).spokenWithThe} ?", "C'est ${entry(part).spokenWithThe}.", part, SEEN_ALONE - part)
    }

    // ---- Espace ----

    /**
     * Autour de la table, comme dans la leçon, la première fois et dans un jeu simplifié. Ensuite : dans, devant et derrière la boîte, près et loin dès la petite section ;
     * en haut, en bas et entre deux arbres à partir de la moyenne.
     */
    fun place(id: String): Exercise {
        val families = if (setup.skills.isEasy(Skill.PLACE) || !setup.skills.isKnown(Skill.PLACE)) listOf(PlaceFamily.TABLE) else FIRST_PLACES + if (youngest) emptyList() else LATER_PLACES
        return ball(id, Skill.PLACE, families) { "La balle est ${it.spoken}." }
    }

    /** La balle, une flèche, ou deux photos côte à côte : toujours la gauche et la droite de l'enfant, face à l'écran. */
    fun leftRight(id: String): Exercise = when (rng.nextInt(3)) {
        0 -> ball(id, Skill.LEFT_RIGHT, listOf(PlaceFamily.SIDES)) { "La balle est ${it.spoken}, ${sideOf(if (it == Place.LEFT) Heading.LEFT else Heading.RIGHT)}." }
        1 -> {
            val side = setup.draw(Skill.LEFT_RIGHT, SIDES, Heading::spoken)
            sides(id, "Quelle flèche va ${side.spoken} ?", "Cette flèche va ${side.spoken}, ${sideOf(side)}.", side) { Face.Arrows(listOf(it)) }
        }
        else -> {
            val (pair, side) = pairs.next()
            val shown = pair.toList()
            fun at(side: Heading) = shown[SIDES.indexOf(side)]
            sides(
                id, "Voici ${shown.joinToString(" et ") { entry(it).spokenWithThe }}. Qui est ${side.spoken} ?", "${entry(at(side)).spokenWithThe.capitalized()} est ${side.spoken}, ${sideOf(side)}.", side,
                stage = Face.Crowd(shown),
            ) { Face.Photo(at(it)) }
        }
    }

    /** Ce qui est à gauche reste sur la carte de gauche : sinon, l'autre carte serait une bonne réponse aussi. */
    private fun sides(id: String, question: String, answer: String, right: Heading, stage: Face? = null, card: (Heading) -> Face) =
        Exercise.PickCard(id, Skill.LEFT_RIGHT, question, answer, SIDES.map(card), right = SIDES.indexOf(right), stage = stage, isTwoSided = true, showsLeftHand = showsLeftHand)

    /** Le repère de la classe, « ma main gauche est ici », tant que l'enfant n'est pas très à l'aise. */
    private val showsLeftHand get() = setup.skills.difficulty(Skill.LEFT_RIGHT) != Difficulty.HARD

    private fun sideOf(side: Heading) = "du côté de ta main ${if (side == Heading.LEFT) "gauche" else "droite"}"

    private fun ball(id: String, skill: Skill, families: List<PlaceFamily>, answer: (Place) -> String): Exercise {
        val right = setup.draw(skill, Place.entries.filter { it.family in families }, Place::spoken)
        val others = Place.entries.filter { it.family == right.family && it != right }.shuffled(rng)
        return setup.pick(id, skill, "Où la balle est-elle ${right.spoken} ?", answer(right), right, others) { Face.BallAt(it) }.copy(showsLeftHand = skill == Skill.LEFT_RIGHT && showsLeftHand)
    }

    /** Deux ou trois flèches, sur un quadrillage de trois cases de côté ; les autres cartes ne passent jamais par la maison. */
    fun path(id: String): Exercise {
        val length = if (setup.skills.difficulty(Skill.PATH) == Difficulty.HARD) 3 else 2
        val cells = (0..2).flatMap { x -> (0..2).map { y -> Cell(x, y) } }
        // Assez loin de la maison pour que le bon chemin soit aussi le plus court.
        val from = cells.filter { maxOf(it.x, 2 - it.x) + maxOf(it.y, 2 - it.y) >= length }.random(rng)
        val walks = walks(from, length).shuffled(rng)
        val right = walks.first { from.along(it).last().let { end -> abs(end.x - from.x) + abs(end.y - from.y) } == length }
        val home = from.along(right).last()
        val wrong = walks.filter { home !in from.along(it) }.sortedByDescending { (from.along(it) + from).distinct().size }
        return setup.pick(
            id, Skill.PATH, "Quelles flèches mènent le pion à la maison ?", "${right.joinToString(", ") { it.spoken }.capitalized()} : le pion arrive à la maison.", right, wrong, stage = Face.Board(from, home),
        ) { Face.Arrows(it) }
    }

    /** Toutes les promenades de [length] cases qui restent sur le quadrillage. */
    private fun walks(from: Cell, length: Int): List<List<Heading>> = if (length == 0) {
        listOf(emptyList())
    } else {
        Heading.entries.filter { (from + it).let { cell -> cell.x in 0..2 && cell.y in 0..2 } }.flatMap { first -> walks(from + first, length - 1).map { listOf(first) + it } }
    }

    fun landscape(id: String): Exercise {
        val right = setup.draw(Skill.LANDSCAPE, Landscape.entries, Landscape::label)
        return setup.pick(id, Skill.LANDSCAPE, if (rng.nextBoolean()) right.asked else right.guessed, right.explained, right, (Landscape.entries - right).shuffled(rng)) { Face.Land(it) }
    }

    // ---- Temps ----

    /** Le jour et la nuit, puis l'été et l'hiver, qui s'opposent franchement ; les quatre saisons à partir de la grande section. Une fois sur deux, ce que l'on fait à ce moment-là. */
    fun moment(id: String): Exercise {
        if (rng.nextBoolean()) return ask(id, moments.next())
        val families = when {
            youngest -> listOf(DAY_AND_NIGHT)
            !young && !setup.skills.isEasy(Skill.TIME) -> listOf(SEASONS)
            else -> listOf(DAY_AND_NIGHT, listOf(Moment.SUMMER, Moment.WINTER))
        }
        val right = setup.draw(Skill.TIME, families.flatten(), Moment::label)
        return setup.pick(id, Skill.TIME, right.asked, right.explained, right, (families.first { right in it } - right).shuffled(rng)) { Face.Scene(it) }
    }

    /** Le début ou la fin d'une petite histoire ; quand l'enfant est à l'aise, ce qui vient juste après une image. */
    fun sequence(id: String, skill: Skill = Skill.SEQUENCE): Exercise {
        val tale = tales.getValue(skill).next()
        val last = tale.steps.lastIndex
        if (setup.skills.difficulty(skill) == Difficulty.HARD && !youngest) {
            val shown = (0 until last).random(rng)
            return setup.pick(id, skill, "${tale.opening} Qu'est-ce qui vient juste après cette image ?", tale.told, shown + 1, (0..last) - (shown + 1) - shown, stage = Face.Step(tale, shown)) {
                Face.Step(tale, it)
            }
        }
        val first = rng.nextBoolean()
        val (right, wrong) = if (first) 0 to listOf(last, 1) else last to listOf(0, 1)
        return setup.pick(id, skill, "${tale.opening} Qu'est-ce qui vient en ${if (first) "premier" else "dernier"} ?", tale.told, right, wrong) { Face.Step(tale, it) }
    }

    fun week(id: String) = Exercise.Recite(id, Skill.WEEK, DAYS)

    fun months(id: String) = Exercise.Recite(id, Skill.MONTHS, MONTHS)

    // ---- Vivant et couleurs ----

    /** Les parties d'une plante, et ce qu'il lui faut pour pousser. */
    fun plant(id: String): Exercise {
        if (rng.nextInt(3) == 0) return fact(id, Skill.PLANTS)
        val ofTree = rng.nextBoolean()
        val known = PlantPart.entries.filter { it.ofTree == ofTree }.shuffled(rng)
        val right = known.first()
        return setup.pick(id, Skill.PLANTS, "Où ${if (right == PlantPart.BRANCHES) "sont" else "est"} ${right.spoken} ?", right.explained, right, known.drop(1)) { Face.Plant(it) }
    }

    /** Nommer une couleur, l'une des quatre plus franches en petite section ; à partir de la grande section, deviner aussi celle que donne un mélange. */
    fun color(id: String): Exercise {
        if (!young && !setup.skills.isEasy(Skill.COLORS) && rng.nextBoolean()) {
            val mix = MIXES.random(rng)
            return setup.photos(
                id, Skill.COLORS, "Je mélange du ${mix.first} et du ${mix.second}. Quelle couleur est-ce que j'obtiens ?", "Du ${mix.first} et du ${mix.second}, cela donne ${entry(mix.result).spokenWithThe}.",
                mix.result, COLOR_IDS - mix.result - mix.near,
            )
        }
        val known = if (youngest) COLOR_IDS.take(4) else COLOR_IDS
        val right = setup.draw(Skill.COLORS, known) { entry(it).written }
        return setup.photos(id, Skill.COLORS, "Où est ${entry(right).spokenWithArticle} ?", "C'est ${entry(right).spokenWithArticle}.", right, known - right)
    }

    private companion object {
        val FIRST_PLACES = listOf(PlaceFamily.TABLE, PlaceFamily.BOX, PlaceFamily.DISTANCE)
        val LATER_PLACES = listOf(PlaceFamily.HEIGHT, PlaceFamily.ROW)
        val SIDES = listOf(Heading.LEFT, Heading.RIGHT)
        val PAIRS = listOf("chat" to "lapin", "vache" to "mouton", "cheval" to "poule")
        val DAY_AND_NIGHT = listOf(Moment.DAY, Moment.NIGHT)
        val SEASONS = listOf(Moment.SPRING, Moment.SUMMER, Moment.AUTUMN, Moment.WINTER)

        /** Photos où l'on ne voit rien d'autre du corps : les seules à servir de piège. Sur celle du nez, il y a aussi une main et des oreilles. */
        val SEEN_ALONE = listOf("main", "jambe", "dent")
        val BODY_PARTS = SEEN_ALONE + listOf("oreille", "nez", "ventre", "tete")
    }
}

internal val DAYS = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")

internal val MONTHS = listOf("janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre")

/** Les cases traversées en suivant [moves], sans celle de départ. */
internal fun Cell.along(moves: List<Heading>): List<Cell> = moves.runningFold(this) { cell, move -> cell + move }.drop(1)

private val COLOR_IDS = listOf("rouge", "bleu", "jaune", "vert", "orange", "violet", "rose", "noir", "blanc", "brun", "gris")

/** Un mélange de peinture. [near] : couleurs trop proches du résultat pour servir de piège. */
private class Mix(val first: String, val second: String, val result: String, val near: Set<String> = emptySet())

private val MIXES = listOf(
    Mix("bleu", "jaune", "vert"),
    Mix("rouge", "jaune", "orange", setOf("rouge", "jaune")),
    Mix("bleu", "rouge", "violet", setOf("rose")),
    Mix("rouge", "blanc", "rose", setOf("rouge", "violet")),
    Mix("noir", "blanc", "gris", setOf("noir", "blanc")),
)

/** Une question, sa bonne image, et des images dont aucune ne conviendrait aussi. [from] : la première classe où elle se pose. */
internal class Fact(
    val skill: Skill,
    val question: String,
    val right: String,
    val answer: String,
    val wrong: List<String>,
    val from: SchoolLevel = SchoolLevel.PETITE,
)

private val FURRY = listOf("chien", "cheval", "lapin", "vache", "mouton")

/** Petite section : « le matin et le soir, le jour et la nuit », avec ce que l'on fait chaque jour. Ensuite, l'été et l'hiver, puis l'automne et le printemps. */
internal val MOMENTS: List<Fact> = listOf(
    Fact(Skill.TIME, "C'est la nuit. Qu'est-ce qu'on voit dans le ciel ?", "lune", "La nuit, on voit la lune dans le ciel.", listOf("soleil", "papillon")),
    Fact(Skill.TIME, "C'est le jour. Qu'est-ce qui brille dans le ciel ?", "soleil", "Le jour, le soleil brille dans le ciel.", listOf("lune", "etoile")),
    Fact(Skill.TIME, "C'est le soir. Qu'est-ce qu'on met pour dormir ?", "pyjama", "Le soir, on met son pyjama pour dormir.", listOf("manteau", "botte", "casquette")),
    Fact(Skill.TIME, "C'est le soir. Où est-ce qu'on va dormir ?", "lit", "Le soir, on va dormir dans son lit.", listOf("table", "voiture", "banc")),
    Fact(Skill.TIME, "C'est le matin. Qu'est-ce qu'on met pour aller à l'école ?", "pantalon", "Le matin, on s'habille : on met un pantalon.", listOf("pyjama", "nappe")),
    Fact(Skill.TIME, "C'est l'hiver, et il fait très froid. Qu'est-ce qu'on met pour sortir ?", "manteau", "En hiver, il fait froid : on met un manteau.", listOf("pyjama", "jupe"), SchoolLevel.MOYENNE),
    Fact(Skill.TIME, "C'est l'été, et le soleil tape fort. Qu'est-ce qu'on met pour sortir ?", "casquette", "En été, on met une casquette pour se protéger du soleil.", listOf("bonnet", "gant", "manteau"), SchoolLevel.MOYENNE),
    Fact(Skill.TIME, "C'est l'hiver, et tout est blanc. Qu'est-ce qui est tombé ?", "neige", "En hiver, il neige parfois : tout devient blanc.", listOf("feuille", "pomme"), SchoolLevel.MOYENNE),
    Fact(Skill.TIME, "C'est l'hiver, et il y a de la neige. Sur quoi est-ce qu'on glisse ?", "luge", "En hiver, on glisse sur la neige avec une luge.", listOf("velo", "bateau"), SchoolLevel.MOYENNE),
    Fact(Skill.TIME, "C'est l'automne. Qu'est-ce qui tombe des arbres ?", "feuille", "En automne, les feuilles tombent des arbres.", listOf("rocher", "chaussette"), SchoolLevel.GRANDE),
    Fact(Skill.TIME, "C'est le printemps. Qu'est-ce qui pousse dans le jardin ?", "iris", "Au printemps, les fleurs poussent dans le jardin.", listOf("rocher", "chaise"), SchoolLevel.GRANDE),
)

internal val FACTS: List<Fact> = listOf(
    Fact(Skill.ANIMALS, "Quel animal vole ?", "pigeon", "Le pigeon vole avec ses ailes.", FURRY, SchoolLevel.MOYENNE),
    Fact(Skill.ANIMALS, "Quel animal vole ?", "papillon", "Le papillon vole avec ses ailes.", FURRY, SchoolLevel.MOYENNE),
    Fact(Skill.ANIMALS, "Quel animal vit dans l'eau ?", "poisson", "Le poisson nage dans l'eau avec ses nageoires.", FURRY, SchoolLevel.MOYENNE),
    Fact(Skill.ANIMALS, "Quel animal a des nageoires ?", "poisson", "Le poisson a des nageoires pour nager.", FURRY),
    Fact(Skill.ANIMALS, "Quel animal a des ailes ?", "papillon", "Le papillon a des ailes.", FURRY),
    Fact(Skill.ANIMALS, "Quel animal a des plumes ?", "poule", "La poule a des plumes.", FURRY),
    Fact(Skill.ANIMALS, "Quel animal a un bec ?", "pigeon", "Le pigeon a un bec.", FURRY),
    Fact(Skill.ANIMALS, "Quel animal a un très long cou ?", "girafe", "La girafe a un très long cou.", listOf("chien", "ours", "lapin", "mouton")),
    Fact(Skill.ANIMALS, "Quel animal a des rayures ?", "zebre", "Le zèbre a des rayures.", listOf("chien", "ours", "vache", "cheval")),
    Fact(Skill.ANIMALS, "Quel animal nous donne du lait ?", "vache", "La vache nous donne du lait.", listOf("poule", "poisson", "papillon", "pigeon"), SchoolLevel.MOYENNE),
    Fact(Skill.ANIMALS, "Quel animal nous donne de la laine ?", "mouton", "Le mouton nous donne de la laine.", listOf("poule", "vache", "poisson", "cheval"), SchoolLevel.MOYENNE),
    Fact(Skill.ANIMALS, "Quel animal vit à la ferme ?", "vache", "La vache vit à la ferme.", listOf("girafe", "zebre", "koala", "ours"), SchoolLevel.MOYENNE),
    Fact(Skill.ANIMALS, "Quel animal pond des œufs ?", "poule", "La poule pond des œufs.", FURRY, SchoolLevel.MOYENNE),
    Fact(Skill.ANIMALS, "Quel animal a des écailles ?", "poisson", "Le poisson a des écailles.", FURRY),
    Fact(Skill.ANIMALS, "Quel animal grimpe aux arbres ?", "koala", "Le koala grimpe aux arbres.", listOf("vache", "cheval", "mouton", "poisson"), SchoolLevel.GRANDE),

    Fact(Skill.BODY, "Avec quoi est-ce qu'on attrape une balle ?", "main", "On attrape une balle avec les mains.", listOf("oreille", "dos", "ventre", "nez"), SchoolLevel.MOYENNE),
    Fact(Skill.BODY, "Avec quoi est-ce qu'on marche ?", "jambe", "On marche avec les jambes.", listOf("oreille", "main", "nez", "langue"), SchoolLevel.MOYENNE),
    Fact(Skill.BODY, "Qui est le plus jeune ?", "bebe", "Le bébé est le plus jeune.", listOf("papi", "garcon", "maman"), SchoolLevel.MOYENNE),
    Fact(Skill.BODY, "Qui est le plus vieux ?", "papi", "Papi est le plus vieux.", listOf("bebe", "garcon", "fille"), SchoolLevel.MOYENNE),
    Fact(Skill.BODY, "Qu'est-ce qui tient la tête ?", "cou", "Le cou tient la tête.", listOf("pouce", "jambe", "ventre"), SchoolLevel.MOYENNE),
    Fact(Skill.BODY, "Quel est le plus gros doigt de la main ?", "pouce", "Le pouce est le plus gros doigt de la main.", listOf("nez", "joue", "dent"), SchoolLevel.MOYENNE),
    Fact(Skill.BODY, "Qu'est-ce qui bat dans la poitrine ?", "coeur", "Le cœur bat dans la poitrine.", listOf("main", "oreille", "dent"), SchoolLevel.GRANDE),

    Fact(Skill.SENSES, "Avec quoi est-ce qu'on entend ?", "oreille", "On entend avec les oreilles.", listOf("main", "jambe", "dos", "ventre"), SchoolLevel.MOYENNE),
    Fact(Skill.SENSES, "Avec quoi est-ce qu'on sent les odeurs ?", "nez", "On sent les odeurs avec le nez.", listOf("main", "jambe", "dos", "oreille"), SchoolLevel.MOYENNE),
    Fact(Skill.SENSES, "Avec quoi est-ce qu'on goûte ?", "langue", "On goûte avec la langue.", listOf("main", "jambe", "dos", "oreille"), SchoolLevel.MOYENNE),
    Fact(Skill.SENSES, "Avec quoi est-ce qu'on sent si c'est doux ou si cela pique ?", "main", "On le sent avec la peau, surtout celle des mains : c'est le toucher.", listOf("oreille", "nez", "dent"), SchoolLevel.MOYENNE),
    Fact(Skill.SENSES, "Qu'est-ce que tu peux sentir avec ton nez ?", "iris", "Le nez sent le parfum de la fleur.", listOf("rocher", "table", "lune"), SchoolLevel.GRANDE),
    Fact(Skill.SENSES, "Qu'est-ce qui est doux quand on le touche ?", "mouton", "Le mouton est doux : il a de la laine.", listOf("rocher", "table", "velo"), SchoolLevel.MOYENNE),
    Fact(Skill.SENSES, "Qu'est-ce qui a un goût acide ?", "citron", "Le citron est acide : il pique la langue.", listOf("banane", "pain", "gateau"), SchoolLevel.GRANDE),

    Fact(Skill.HEALTH, "Qu'est-ce qu'on brosse après le repas ?", "dent", "On se brosse les dents après le repas.", listOf("oreille", "jambe", "dos", "main")),
    Fact(Skill.HEALTH, "C'est l'heure du goûter. Qu'est-ce qu'on peut croquer ?", "pomme", "On croque une pomme : les fruits sont bons pour la santé.", listOf("bille", "gomme", "colle")),
    Fact(Skill.HEALTH, "Qu'est-ce qu'on lave avant de manger ?", "main", "On se lave les mains avant de manger.", listOf("dos", "jambe", "oreille")),
    Fact(Skill.HEALTH, "Où est-ce qu'on se repose la nuit ?", "lit", "La nuit, on dort dans son lit pour grandir et être en forme.", listOf("table", "voiture", "banc")),
    Fact(Skill.HEALTH, "Qu'est-ce qu'on met sur la tête quand le soleil tape fort ?", "casquette", "La casquette protège la tête du soleil.", listOf("gant", "chaussette", "botte")),
    Fact(Skill.HEALTH, "Qu'est-ce qu'on peut manger tous les jours pour être en forme ?", "pomme", "Les fruits, comme la pomme, sont bons pour la santé.", listOf("gateau", "bille", "colle"), SchoolLevel.MOYENNE),
    Fact(Skill.HEALTH, "Qu'est-ce qui fait bouger tout le corps ?", "velo", "Faire du vélo, courir, sauter : bouger chaque jour, c'est bon pour le cœur.", listOf("telephone", "canape", "livre"), SchoolLevel.CP),
    Fact(Skill.HEALTH, "Qu'est-ce qu'on éteint bien avant d'aller dormir ?", "telephone", "On éteint les écrans bien avant de dormir : on dort mieux.", listOf("pyjama", "lit", "livre"), SchoolLevel.CP),
    Fact(Skill.HEALTH, "Qu'est-ce qu'on met pour ne pas avoir froid aux mains ?", "gant", "On met des gants pour ne pas avoir froid aux mains.", listOf("casquette", "botte", "jupe")),

    Fact(Skill.THINGS, "Qu'est-ce qu'on met quand il fait froid ?", "manteau", "On met un manteau quand il fait froid.", listOf("jupe", "casquette", "pyjama")),
    Fact(Skill.THINGS, "Qu'est-ce qu'on met pour dormir ?", "pyjama", "On met un pyjama pour dormir.", listOf("manteau", "casquette", "botte")),
    Fact(Skill.THINGS, "Qu'est-ce qu'on met aux pieds quand il pleut ?", "botte", "On met des bottes quand il pleut.", listOf("gant", "casquette", "pull")),
    Fact(Skill.THINGS, "Avec quoi est-ce qu'on se coiffe ?", "brosse", "On se coiffe avec une brosse.", listOf("stylo", "colle", "bille")),
    Fact(Skill.THINGS, "Avec quoi est-ce qu'on écrit ?", "stylo", "On écrit avec un stylo.", listOf("gomme", "brosse", "bille")),
    Fact(Skill.THINGS, "Qu'est-ce qui se mange ?", "pomme", "La pomme se mange.", listOf("bille", "gomme", "colle")),
    Fact(Skill.THINGS, "Qu'est-ce qui avance sur l'eau ?", "bateau", "Le bateau avance sur l'eau.", listOf("velo", "voiture", "camion")),
    Fact(Skill.THINGS, "Qu'est-ce qui vole dans le ciel ?", "avion", "L'avion vole dans le ciel.", listOf("velo", "train", "bateau")),
    Fact(Skill.THINGS, "Qu'est-ce qui roule sur des rails ?", "train", "Le train roule sur des rails.", listOf("velo", "voiture", "bus")),
    Fact(Skill.THINGS, "Qu'est-ce qui est vivant ?", "chat", "Le chat est vivant : il mange et il grandit.", listOf("voiture", "table", "livre"), SchoolLevel.GRANDE),
    Fact(Skill.THINGS, "Avec quoi est-ce qu'on mesure ?", "regle", "On mesure avec une règle.", listOf("gomme", "colle", "bille"), SchoolLevel.GRANDE),

    Fact(Skill.MATTER, "Qu'est-ce qui est liquide ?", "jus", "Le jus est liquide : il coule.", listOf("pain", "pomme", "fromage"), SchoolLevel.GRANDE),
    Fact(Skill.MATTER, "Qu'est-ce qui est en bois ?", "chaise", "La chaise est en bois.", listOf("pull", "bille", "chaussette")),
    Fact(Skill.MATTER, "Qu'est-ce qui est en laine ?", "pull", "Le pull est en laine : il tient chaud.", listOf("table", "bille", "livre")),
    Fact(Skill.MATTER, "Qu'est-ce qui est en papier ?", "livre", "Les pages du livre sont en papier.", listOf("chaise", "botte", "bille")),
    Fact(Skill.MATTER, "Qu'est-ce qui est en verre ?", "bille", "La bille est en verre.", listOf("pull", "chaise", "livre"), SchoolLevel.GRANDE),
    Fact(Skill.MATTER, "Qu'est-ce qui fond au soleil ?", "neige", "La neige fond au soleil : elle devient de l'eau.", listOf("rocher", "table", "pull")),
    Fact(Skill.MATTER, "Qu'est-ce qu'on verse dans un verre ?", "jus", "On verse le jus : il coule.", listOf("pomme", "pain", "chaussette")),
    Fact(Skill.MATTER, "Qu'est-ce que le vent fait voler ?", "feuille", "Le vent fait voler la feuille : c'est de l'air qui bouge.", listOf("rocher", "table", "camion")),

    Fact(Skill.SAFETY, "Qu'est-ce qui protège la tête à vélo ?", "casque", "Le casque protège la tête à vélo.", listOf("chaussette", "gant", "jupe"), SchoolLevel.MOYENNE),
    Fact(Skill.SAFETY, "Qu'est-ce qui brûle, et qu'on ne touche pas ?", "four", "Le four brûle : on ne le touche pas.", listOf("lit", "chaise", "livre"), SchoolLevel.MOYENNE),
    Fact(Skill.SAFETY, "Qu'est-ce qu'on ne met jamais dans la bouche ?", "bille", "On ne met jamais une bille dans la bouche : on peut s'étouffer.", listOf("pomme", "pain", "banane"), SchoolLevel.MOYENNE),
    Fact(Skill.SAFETY, "Où est-ce qu'on donne la main à un adulte ?", "rue", "Dans la rue, on donne la main à un adulte.", listOf("lit", "canape", "chaise"), SchoolLevel.MOYENNE),
    Fact(Skill.SAFETY, "De quoi est-ce qu'on ne s'approche jamais seul ?", "mare", "On ne s'approche jamais seul de l'eau.", listOf("livre", "table", "lit"), SchoolLevel.MOYENNE),

    Fact(Skill.PLANTS, "Qu'est-ce qui est une plante ?", "iris", "L'iris est une plante : c'est une fleur.", listOf("chat", "rocher", "velo")),
    Fact(Skill.PLANTS, "Qu'est-ce qui aide les plantes à pousser ?", "soleil", "Les plantes ont besoin de soleil et d'eau pour pousser.", listOf("voiture", "livre", "table"), SchoolLevel.MOYENNE),
    Fact(Skill.PLANTS, "Qu'est-ce qui pousse sur un arbre ?", "pomme", "La pomme pousse sur un pommier.", listOf("pain", "fromage", "bille"), SchoolLevel.MOYENNE),
    Fact(Skill.PLANTS, "Quel arbre reste vert en hiver ?", "sapin", "Le sapin reste vert en hiver.", listOf("iris", "feuille", "rocher"), SchoolLevel.GRANDE),
)

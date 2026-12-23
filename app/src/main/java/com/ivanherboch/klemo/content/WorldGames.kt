package com.ivanherboch.klemo.content

import kotlin.math.abs

/**
 * Jeux du monde : le vivant, le corps, les objets, les matières, l'espace et le temps, d'après le programme de maternelle.
 * Chaque réponse redit une phrase entière et vraie : l'enfant apprend aussi quand il s'est trompé.
 */
internal class WorldGames(private val setup: GameSetup) {
    private val rng = setup.rng
    private val young = setup.young
    private val factsLeft = FACTS.filter { !young || !it.later }.groupBy { it.skill }.mapValues { (_, facts) -> setup.deck(facts) }
    private val tales = setup.deck(Tale.entries)

    /** Une question dont la réponse est une photo, tirée de [FACTS]. */
    fun fact(id: String, skill: Skill): Exercise {
        val fact = factsLeft.getValue(skill).next()
        return setup.photos(id, skill, fact.question, fact.answer, fact.right, fact.wrong)
    }

    // ---- Espace ----

    /** Autour de la table en moyenne section et dans un jeu simplifié ; la boîte (dans, devant, derrière) vient en grande section. */
    fun place(id: String): Exercise {
        val family = if (young || setup.skills.isEasy(Skill.PLACE) || rng.nextBoolean()) PlaceFamily.TABLE else PlaceFamily.BOX
        return ball(id, Skill.PLACE, family) { "La balle est ${it.spoken}." }
    }

    fun leftRight(id: String): Exercise = ball(id, Skill.LEFT_RIGHT, PlaceFamily.SIDES) {
        "La balle est ${it.spoken}, du côté de ta main ${if (it == Place.LEFT) "gauche" else "droite"}."
    }

    private fun ball(id: String, skill: Skill, family: PlaceFamily, answer: (Place) -> String): Exercise {
        val places = Place.entries.filter { it.family == family }.shuffled(rng)
        val right = places.first()
        return setup.pick(id, skill, "Où la balle est-elle ${right.spoken} ?", answer(right), right, places.drop(1)) { Face.BallAt(it) }
    }

    /** Deux ou trois flèches, sur un quadrillage de trois cases de côté ; l'autre carte ne passe jamais par la maison. */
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
            id, Skill.PATH, "Quelles flèches mènent le pion à la maison ?", "${right.joinToString(", ") { it.spoken }.capitalized()} : le pion arrive à la maison.", right, wrong, stage = Face.Board(from, home), count = 2,
        ) { Face.Arrows(it) }
    }

    /** Toutes les promenades de [length] cases qui restent sur le quadrillage. */
    private fun walks(from: Cell, length: Int): List<List<Heading>> = if (length == 0) {
        listOf(emptyList())
    } else {
        Heading.entries.filter { (from + it).let { cell -> cell.x in 0..2 && cell.y in 0..2 } }.flatMap { first -> walks(from + first, length - 1).map { listOf(first) + it } }
    }

    fun landscape(id: String): Exercise {
        val (right, others) = Landscape.entries.shuffled(rng).let { it.first() to it.drop(1) }
        return setup.pick(id, Skill.LANDSCAPE, right.asked, right.explained, right, others) { Face.Land(it) }
    }

    // ---- Temps ----

    /** Le jour et la nuit, l'été et l'hiver, qui s'opposent franchement ; les quatre saisons à partir de la grande section. */
    fun moment(id: String): Exercise {
        val family = when {
            !young && !setup.skills.isEasy(Skill.TIME) -> SEASONS
            rng.nextBoolean() -> listOf(Moment.DAY, Moment.NIGHT)
            else -> listOf(Moment.SUMMER, Moment.WINTER)
        }.shuffled(rng)
        val right = family.first()
        return setup.pick(id, Skill.TIME, right.asked, right.explained, right, family.drop(1)) { Face.Scene(it) }
    }

    /** Le début ou la fin d'une petite histoire ; quand l'enfant est à l'aise, ce qui vient juste après une image. */
    fun sequence(id: String): Exercise {
        val tale = tales.next()
        val last = tale.steps.lastIndex
        if (setup.skills.difficulty(Skill.SEQUENCE) == Difficulty.HARD) {
            val shown = (0 until last).random(rng)
            return setup.pick(id, Skill.SEQUENCE, "${tale.opening} Qu'est-ce qui vient juste après cette image ?", tale.told, shown + 1, (0..last) - (shown + 1) - shown, stage = Face.Step(tale, shown)) {
                Face.Step(tale, it)
            }
        }
        val first = rng.nextBoolean()
        val (right, wrong) = if (first) 0 to listOf(last, 1) else last to listOf(0, 1)
        return setup.pick(id, Skill.SEQUENCE, "${tale.opening} Qu'est-ce qui vient en ${if (first) "premier" else "dernier"} ?", tale.told, right, wrong) { Face.Step(tale, it) }
    }

    fun week(id: String) = Exercise.Recite(id, Skill.WEEK, DAYS)

    fun months(id: String) = Exercise.Recite(id, Skill.MONTHS, MONTHS)

    // ---- Vivant et couleurs ----

    /** Les parties d'une plante, et ce qu'il lui faut pour pousser. */
    fun plant(id: String): Exercise {
        if (rng.nextInt(3) == 0) return fact(id, Skill.PLANTS)
        val known = PlantPart.entries.filter { !young || !it.later }.shuffled(rng)
        val right = known.first()
        return setup.pick(id, Skill.PLANTS, "Où est ${right.spoken} ?", right.explained, right, known.drop(1)) { Face.Plant(it) }
    }

    /** Nommer une couleur ; à partir de la grande section, deviner aussi celle que donne un mélange. */
    fun color(id: String): Exercise {
        if (!young && !setup.skills.isEasy(Skill.COLORS) && rng.nextBoolean()) {
            val mix = MIXES.random(rng)
            return setup.photos(
                id, Skill.COLORS, "Je mélange du ${mix.first} et du ${mix.second}. Quelle couleur est-ce que j'obtiens ?", "Du ${mix.first} et du ${mix.second}, cela donne ${entry(mix.result).spokenWithThe}.",
                mix.result, COLOR_IDS - mix.result - mix.near,
            )
        }
        val right = COLOR_IDS.random(rng)
        return setup.photos(id, Skill.COLORS, "Où est ${entry(right).spokenWithArticle} ?", "C'est ${entry(right).spokenWithArticle}.", right, COLOR_IDS - right)
    }

    private companion object {
        val SEASONS = listOf(Moment.SPRING, Moment.SUMMER, Moment.AUTUMN, Moment.WINTER)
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

/** Une question, sa bonne image, et des images dont aucune ne conviendrait aussi. [later] : à partir de la grande section. */
internal class Fact(
    val skill: Skill,
    val question: String,
    val right: String,
    val answer: String,
    val wrong: List<String>,
    val later: Boolean = false,
)

private val FURRY = listOf("chien", "cheval", "lapin", "vache", "mouton")

internal val FACTS: List<Fact> = listOf(
    Fact(Skill.ANIMALS, "Quel animal vole ?", "pigeon", "Le pigeon vole avec ses ailes.", FURRY),
    Fact(Skill.ANIMALS, "Quel animal vole ?", "papillon", "Le papillon vole avec ses ailes.", FURRY),
    Fact(Skill.ANIMALS, "Quel animal vit dans l'eau ?", "poisson", "Le poisson nage dans l'eau avec ses nageoires.", FURRY),
    Fact(Skill.ANIMALS, "Quel animal a des plumes ?", "poule", "La poule a des plumes.", FURRY),
    Fact(Skill.ANIMALS, "Quel animal a un bec ?", "pigeon", "Le pigeon a un bec.", FURRY),
    Fact(Skill.ANIMALS, "Quel animal a un très long cou ?", "girafe", "La girafe a un très long cou.", listOf("chien", "ours", "lapin", "mouton")),
    Fact(Skill.ANIMALS, "Quel animal a des rayures ?", "zebre", "Le zèbre a des rayures.", listOf("chien", "ours", "vache", "cheval")),
    Fact(Skill.ANIMALS, "Quel animal nous donne du lait ?", "vache", "La vache nous donne du lait.", listOf("poule", "poisson", "papillon", "pigeon")),
    Fact(Skill.ANIMALS, "Quel animal nous donne de la laine ?", "mouton", "Le mouton nous donne de la laine.", listOf("poule", "vache", "poisson", "cheval")),
    Fact(Skill.ANIMALS, "Quel animal vit à la ferme ?", "vache", "La vache vit à la ferme.", listOf("girafe", "zebre", "koala", "ours")),
    Fact(Skill.ANIMALS, "Quel animal pond des œufs ?", "poule", "La poule pond des œufs.", FURRY, later = true),
    Fact(Skill.ANIMALS, "Quel animal a des écailles ?", "poisson", "Le poisson a des écailles.", FURRY, later = true),
    Fact(Skill.ANIMALS, "Quel animal grimpe aux arbres ?", "koala", "Le koala grimpe aux arbres.", listOf("vache", "cheval", "mouton", "poisson"), later = true),

    Fact(Skill.BODY, "Avec quoi est-ce qu'on attrape une balle ?", "main", "On attrape une balle avec les mains.", listOf("oreille", "dos", "ventre", "nez")),
    Fact(Skill.BODY, "Avec quoi est-ce qu'on marche ?", "jambe", "On marche avec les jambes.", listOf("oreille", "main", "nez", "langue")),
    Fact(Skill.BODY, "Qui est le plus jeune ?", "bebe", "Le bébé est le plus jeune.", listOf("papi", "garcon", "maman")),
    Fact(Skill.BODY, "Qui est le plus vieux ?", "papi", "Papi est le plus vieux.", listOf("bebe", "garcon", "fille")),
    Fact(Skill.BODY, "Qu'est-ce qui tient la tête ?", "cou", "Le cou tient la tête.", listOf("pouce", "jambe", "ventre")),
    Fact(Skill.BODY, "Quel est le plus gros doigt de la main ?", "pouce", "Le pouce est le plus gros doigt de la main.", listOf("nez", "joue", "dent")),
    Fact(Skill.BODY, "Qu'est-ce qui bat dans la poitrine ?", "coeur", "Le cœur bat dans la poitrine.", listOf("main", "oreille", "dent"), later = true),

    Fact(Skill.SENSES, "Avec quoi est-ce qu'on entend ?", "oreille", "On entend avec les oreilles.", listOf("main", "jambe", "dos", "ventre")),
    Fact(Skill.SENSES, "Avec quoi est-ce qu'on sent les odeurs ?", "nez", "On sent les odeurs avec le nez.", listOf("main", "jambe", "dos", "oreille")),
    Fact(Skill.SENSES, "Avec quoi est-ce qu'on goûte ?", "langue", "On goûte avec la langue.", listOf("main", "jambe", "dos", "oreille")),
    Fact(Skill.SENSES, "Avec quoi est-ce qu'on touche ?", "main", "On touche avec les mains.", listOf("oreille", "nez", "dent")),
    Fact(Skill.SENSES, "Qu'est-ce que tu peux sentir avec ton nez ?", "iris", "Le nez sent le parfum de la fleur.", listOf("rocher", "table", "lune"), later = true),
    Fact(Skill.SENSES, "Qu'est-ce qui est doux quand on le touche ?", "mouton", "Le mouton est doux : il a de la laine.", listOf("rocher", "table", "velo")),
    Fact(Skill.SENSES, "Qu'est-ce qui a un goût acide ?", "citron", "Le citron est acide : il pique la langue.", listOf("banane", "pain", "gateau"), later = true),

    Fact(Skill.HEALTH, "Qu'est-ce qu'on brosse après le repas ?", "dent", "On se brosse les dents après le repas.", listOf("oreille", "jambe", "dos", "main")),
    Fact(Skill.HEALTH, "Qu'est-ce qu'on lave avant de manger ?", "main", "On se lave les mains avant de manger.", listOf("dos", "jambe", "oreille")),
    Fact(Skill.HEALTH, "Où est-ce qu'on se repose la nuit ?", "lit", "La nuit, on dort dans son lit pour grandir et être en forme.", listOf("table", "voiture", "banc")),
    Fact(Skill.HEALTH, "Qu'est-ce qu'on met sur la tête quand le soleil tape fort ?", "casquette", "La casquette protège la tête du soleil.", listOf("gant", "chaussette", "botte")),
    Fact(Skill.HEALTH, "Qu'est-ce qu'on peut manger tous les jours pour être en forme ?", "pomme", "Les fruits, comme la pomme, sont bons pour la santé.", listOf("gateau", "bille", "colle")),
    Fact(Skill.HEALTH, "Qu'est-ce qu'on met pour ne pas avoir froid aux mains ?", "gant", "On met des gants pour ne pas avoir froid aux mains.", listOf("casquette", "botte", "jupe")),

    Fact(Skill.THINGS, "Qu'est-ce qu'on met quand il fait froid ?", "manteau", "On met un manteau quand il fait froid.", listOf("jupe", "casquette", "pyjama")),
    Fact(Skill.THINGS, "Qu'est-ce qu'on met pour dormir ?", "pyjama", "On met un pyjama pour dormir.", listOf("manteau", "casquette", "botte")),
    Fact(Skill.THINGS, "Qu'est-ce qu'on met aux pieds quand il pleut ?", "botte", "On met des bottes quand il pleut.", listOf("gant", "casquette", "pull")),
    Fact(Skill.THINGS, "Avec quoi est-ce qu'on se coiffe ?", "brosse", "On se coiffe avec une brosse.", listOf("stylo", "colle", "bille")),
    Fact(Skill.THINGS, "Avec quoi est-ce qu'on écrit ?", "stylo", "On écrit avec un stylo.", listOf("gomme", "brosse", "bille")),
    Fact(Skill.THINGS, "Qu'est-ce qui se mange ?", "pomme", "La pomme se mange.", listOf("bille", "gomme", "colle")),
    Fact(Skill.THINGS, "Qu'est-ce qui flotte sur l'eau ?", "bateau", "Le bateau flotte sur l'eau.", listOf("velo", "voiture", "camion")),
    Fact(Skill.THINGS, "Qu'est-ce qui vole dans le ciel ?", "avion", "L'avion vole dans le ciel.", listOf("velo", "train", "bateau")),
    Fact(Skill.THINGS, "Qu'est-ce qui roule sur des rails ?", "train", "Le train roule sur des rails.", listOf("velo", "voiture", "bus")),
    Fact(Skill.THINGS, "Qu'est-ce qui est vivant ?", "chat", "Le chat est vivant : il mange et il grandit.", listOf("voiture", "table", "livre"), later = true),
    Fact(Skill.THINGS, "Avec quoi est-ce qu'on mesure ?", "regle", "On mesure avec une règle.", listOf("gomme", "colle", "bille"), later = true),

    Fact(Skill.MATTER, "Qu'est-ce qui est liquide ?", "jus", "Le jus est liquide : il coule.", listOf("pain", "pomme", "fromage"), later = true),
    Fact(Skill.MATTER, "Qu'est-ce qui est en bois ?", "chaise", "La chaise est en bois.", listOf("pull", "bille", "chaussette")),
    Fact(Skill.MATTER, "Qu'est-ce qui est en laine ?", "pull", "Le pull est en laine : il tient chaud.", listOf("table", "bille", "livre")),
    Fact(Skill.MATTER, "Qu'est-ce qui est en papier ?", "livre", "Les pages du livre sont en papier.", listOf("chaise", "botte", "bille")),
    Fact(Skill.MATTER, "Qu'est-ce qui est en verre ?", "bille", "La bille est en verre.", listOf("pull", "chaise", "livre"), later = true),
    Fact(Skill.MATTER, "Qu'est-ce qui fond au soleil ?", "neige", "La neige fond au soleil : elle devient de l'eau.", listOf("rocher", "table", "pull")),
    Fact(Skill.MATTER, "Qu'est-ce qui coule au fond de l'eau ?", "rocher", "Le rocher coule au fond de l'eau.", listOf("bateau", "feuille", "kayak"), later = true),

    Fact(Skill.SAFETY, "Qu'est-ce qui protège la tête à vélo ?", "casque", "Le casque protège la tête à vélo.", listOf("chaussette", "gant", "jupe")),
    Fact(Skill.SAFETY, "Qu'est-ce qui brûle, et qu'on ne touche pas ?", "four", "Le four brûle : on ne le touche pas.", listOf("lit", "chaise", "livre")),
    Fact(Skill.SAFETY, "Qu'est-ce qu'on ne met jamais dans la bouche ?", "bille", "On ne met jamais une bille dans la bouche : on peut s'étouffer.", listOf("pomme", "pain", "banane")),
    Fact(Skill.SAFETY, "Où est-ce qu'on donne la main à un adulte ?", "rue", "Dans la rue, on donne la main à un adulte.", listOf("lit", "canape", "chaise")),
    Fact(Skill.SAFETY, "De quoi est-ce qu'on ne s'approche jamais seul ?", "mare", "On ne s'approche jamais seul de l'eau.", listOf("livre", "table", "lit")),

    Fact(Skill.PLANTS, "Qu'est-ce qui est une plante ?", "iris", "L'iris est une plante : c'est une fleur.", listOf("chat", "rocher", "velo")),
    Fact(Skill.PLANTS, "Qu'est-ce qui aide les plantes à pousser ?", "soleil", "Les plantes ont besoin de soleil et d'eau pour pousser.", listOf("voiture", "livre", "table")),
    Fact(Skill.PLANTS, "Qu'est-ce qui pousse sur un arbre ?", "pomme", "La pomme pousse sur un pommier.", listOf("pain", "fromage", "bille")),
    Fact(Skill.PLANTS, "Quel arbre reste vert en hiver ?", "sapin", "Le sapin reste vert en hiver.", listOf("iris", "feuille", "rocher"), later = true),
)

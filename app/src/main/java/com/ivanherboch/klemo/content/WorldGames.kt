package com.ivanherboch.klemo.content

import kotlin.random.Random

/**
 * Jeux du monde : le vocabulaire, le vivant, le corps, les objets, l'espace et le temps, d'après le programme de maternelle.
 * Chaque réponse redit une phrase entière et vraie : l'enfant apprend aussi quand il s'est trompé.
 * [skills] : deux ou trois cartes selon l'enfant ; les questions, elles, restent celles de sa classe.
 */
internal class WorldGames(private val level: SchoolLevel, private val rng: Random, private val skills: SkillBook) {
    private val young = level == SchoolLevel.MOYENNE
    private val factsLeft = Topic.entries.associateWith { topic -> facts(topic).shuffled(rng).toMutableList() }

    fun session(count: Int, id: (Int) -> String): List<Exercise> = listOf(
        name(id(0)), fact(id(1), Topic.ANIMALS), place(id(2)), fact(id(3), Topic.BODY), moment(id(4)), fact(id(5), Topic.THINGS), fact(id(6), Topic.ANIMALS),
    ).take(count)

    /** Un seul jeu, au milieu d'une séance complète : ce qui a posé problème un autre jour, sinon au hasard. */
    fun any(id: String): Exercise = skills.pick(
        listOf(Skill.VOCABULARY to { name(id) }) + Topic.entries.map { it.skill to { fact(id, it) } } +
            listOf(Skill.PLACE to { place(id) }, Skill.TIME to { moment(id) }),
        rng,
    )()

    private fun cards(skill: Skill): Int = when (skills.difficulty(skill)) {
        Difficulty.EASY -> 2
        Difficulty.NORMAL -> if (young) 2 else 3
        Difficulty.HARD -> 3
    }

    /** Les trois images viennent de la même famille : c'est bien le mot que l'enfant reconnaît. */
    private fun name(id: String): Exercise {
        val family = WordCatalog.wordsByTheme(NAMED_THEMES.random(rng)).shuffled(rng).take(cards(Skill.VOCABULARY))
        val right = family.first()
        return pickCard(id, Skill.VOCABULARY, "Où vois-tu ${right.spokenWithArticle} ?", "C'est ${right.spokenWithArticle}.", right, family.drop(1), rng) { Face.Photo(it.id) }
    }

    private fun facts(topic: Topic) = FACTS.filter { it.topic == topic && (!young || !it.later) }

    private fun fact(id: String, topic: Topic): Exercise {
        val left = factsLeft.getValue(topic)
        if (left.isEmpty()) left += facts(topic).shuffled(rng)
        val fact = left.removeAt(0)
        return pickCard(id, topic.skill, fact.question, fact.answer, fact.right, fact.wrong.shuffled(rng).take(cards(topic.skill) - 1), rng) { Face.Photo(it) }
    }

    /** Autour de la table en moyenne section et dans un jeu simplifié ; la boîte (dans, devant, derrière) vient en grande section. */
    private fun place(id: String): Exercise {
        val onTable = young || skills.isEasy(Skill.PLACE) || rng.nextBoolean()
        val places = Place.entries.filter { it.onTable == onTable }.shuffled(rng).take(cards(Skill.PLACE))
        val right = places.first()
        return pickCard(id, Skill.PLACE, "Où la balle est-elle ${right.spoken} ?", "La balle est ${right.spoken}.", right, places.drop(1), rng) { Face.BallAt(it) }
    }

    /** Le jour et la nuit, l'été et l'hiver, qui s'opposent franchement ; les quatre saisons à partir de la grande section. */
    private fun moment(id: String): Exercise {
        val family = when {
            !young && !skills.isEasy(Skill.TIME) -> SEASONS
            rng.nextBoolean() -> listOf(Moment.DAY, Moment.NIGHT)
            else -> listOf(Moment.SUMMER, Moment.WINTER)
        }.shuffled(rng).take(cards(Skill.TIME))
        val right = family.first()
        return pickCard(id, Skill.TIME, right.asked, right.explained, right, family.drop(1), rng) { Face.Scene(it) }
    }

    private companion object {
        /** Familles dont chaque photo ne peut porter qu'un seul nom. */
        val NAMED_THEMES = listOf(ThemeId.ANIMAUX, ThemeId.NOURRITURE, ThemeId.VETEMENTS)
        val SEASONS = listOf(Moment.SPRING, Moment.SUMMER, Moment.AUTUMN, Moment.WINTER)
    }
}

internal enum class Topic(val skill: Skill) { ANIMALS(Skill.ANIMALS), BODY(Skill.BODY), THINGS(Skill.THINGS) }

/** Une question, sa bonne image, et des images dont aucune ne conviendrait aussi. [later] : à partir de la grande section. */
internal class Fact(
    val topic: Topic,
    val question: String,
    val right: String,
    val answer: String,
    val wrong: List<String>,
    val later: Boolean = false,
)

private val FURRY = listOf("chien", "cheval", "lapin", "vache", "mouton")

internal val FACTS: List<Fact> = listOf(
    Fact(Topic.ANIMALS, "Quel animal vole ?", "pigeon", "Le pigeon vole avec ses ailes.", FURRY),
    Fact(Topic.ANIMALS, "Quel animal vole ?", "papillon", "Le papillon vole avec ses ailes.", FURRY),
    Fact(Topic.ANIMALS, "Quel animal vit dans l'eau ?", "poisson", "Le poisson nage dans l'eau avec ses nageoires.", FURRY),
    Fact(Topic.ANIMALS, "Quel animal a des plumes ?", "poule", "La poule a des plumes.", FURRY),
    Fact(Topic.ANIMALS, "Quel animal a un bec ?", "pigeon", "Le pigeon a un bec.", FURRY),
    Fact(Topic.ANIMALS, "Quel animal a un très long cou ?", "girafe", "La girafe a un très long cou.", listOf("chien", "ours", "lapin", "mouton")),
    Fact(Topic.ANIMALS, "Quel animal a des rayures ?", "zebre", "Le zèbre a des rayures.", listOf("chien", "ours", "vache", "cheval")),
    Fact(Topic.ANIMALS, "Quel animal nous donne du lait ?", "vache", "La vache nous donne du lait.", listOf("poule", "poisson", "papillon", "pigeon")),
    Fact(Topic.ANIMALS, "Quel animal nous donne de la laine ?", "mouton", "Le mouton nous donne de la laine.", listOf("poule", "vache", "poisson", "cheval")),
    Fact(Topic.ANIMALS, "Quel animal vit à la ferme ?", "vache", "La vache vit à la ferme.", listOf("girafe", "zebre", "koala", "ours")),
    Fact(Topic.ANIMALS, "Quel animal pond des œufs ?", "poule", "La poule pond des œufs.", FURRY, later = true),
    Fact(Topic.ANIMALS, "Quel animal a des écailles ?", "poisson", "Le poisson a des écailles.", FURRY, later = true),
    Fact(Topic.ANIMALS, "Quel animal grimpe aux arbres ?", "koala", "Le koala grimpe aux arbres.", listOf("vache", "cheval", "mouton", "poisson"), later = true),

    Fact(Topic.BODY, "Avec quoi est-ce qu'on entend ?", "oreille", "On entend avec les oreilles.", listOf("main", "jambe", "dos", "ventre")),
    Fact(Topic.BODY, "Avec quoi est-ce qu'on sent les odeurs ?", "nez", "On sent les odeurs avec le nez.", listOf("main", "jambe", "dos", "oreille")),
    Fact(Topic.BODY, "Avec quoi est-ce qu'on goûte ?", "langue", "On goûte avec la langue.", listOf("main", "jambe", "dos", "oreille")),
    Fact(Topic.BODY, "Avec quoi est-ce qu'on attrape une balle ?", "main", "On attrape une balle avec les mains.", listOf("oreille", "dos", "ventre", "nez")),
    Fact(Topic.BODY, "Avec quoi est-ce qu'on marche ?", "jambe", "On marche avec les jambes.", listOf("oreille", "main", "nez", "langue")),
    Fact(Topic.BODY, "Qu'est-ce qu'on brosse après le repas ?", "dent", "On se brosse les dents après le repas.", listOf("oreille", "jambe", "dos", "main")),
    Fact(Topic.BODY, "Qui est le plus jeune ?", "bebe", "Le bébé est le plus jeune.", listOf("papi", "garcon", "maman")),
    Fact(Topic.BODY, "Qui est le plus vieux ?", "papi", "Papi est le plus vieux.", listOf("bebe", "garcon", "fille")),

    Fact(Topic.THINGS, "Qu'est-ce qu'on met quand il fait froid ?", "manteau", "On met un manteau quand il fait froid.", listOf("jupe", "casquette", "pyjama")),
    Fact(Topic.THINGS, "Qu'est-ce qu'on met pour dormir ?", "pyjama", "On met un pyjama pour dormir.", listOf("manteau", "casquette", "botte")),
    Fact(Topic.THINGS, "Qu'est-ce qu'on met aux pieds quand il pleut ?", "botte", "On met des bottes quand il pleut.", listOf("gant", "casquette", "pull")),
    Fact(Topic.THINGS, "Qu'est-ce qui protège la tête à vélo ?", "casque", "Le casque protège la tête à vélo.", listOf("chaussette", "gant", "jupe")),
    Fact(Topic.THINGS, "Avec quoi est-ce qu'on se coiffe ?", "brosse", "On se coiffe avec une brosse.", listOf("stylo", "colle", "bille")),
    Fact(Topic.THINGS, "Avec quoi est-ce qu'on écrit ?", "stylo", "On écrit avec un stylo.", listOf("gomme", "brosse", "bille")),
    Fact(Topic.THINGS, "Qu'est-ce qui se mange ?", "pomme", "La pomme se mange.", listOf("bille", "gomme", "colle")),
    Fact(Topic.THINGS, "Qu'est-ce qui flotte sur l'eau ?", "bateau", "Le bateau flotte sur l'eau.", listOf("velo", "voiture", "camion")),
    Fact(Topic.THINGS, "Qu'est-ce qui vole dans le ciel ?", "avion", "L'avion vole dans le ciel.", listOf("velo", "train", "bateau")),
    Fact(Topic.THINGS, "Qu'est-ce qui roule sur des rails ?", "train", "Le train roule sur des rails.", listOf("velo", "voiture", "bus")),
    Fact(Topic.THINGS, "Qu'est-ce qui brûle, et qu'on ne touche pas ?", "four", "Le four brûle : on ne le touche pas.", listOf("lit", "chaise", "livre")),
    Fact(Topic.THINGS, "Qu'est-ce qui est vivant ?", "chat", "Le chat est vivant : il mange et il grandit.", listOf("voiture", "table", "livre"), later = true),
    Fact(Topic.THINGS, "Avec quoi est-ce qu'on mesure ?", "regle", "On mesure avec une règle.", listOf("gomme", "colle", "bille"), later = true),
    Fact(Topic.THINGS, "Qu'est-ce qui est liquide ?", "jus", "Le jus est liquide : il coule.", listOf("pain", "pomme", "fromage"), later = true),
    Fact(Topic.THINGS, "Qu'est-ce qui est un fruit ?", "poire", "La poire est un fruit.", listOf("pain", "fromage", "gateau"), later = true),
)

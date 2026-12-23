package com.ivanherboch.klemo.content

/** Ce que montre une carte à toucher, ou la grande image d'une question. Rien n'y est jamais écrit, sauf les chiffres. */
sealed interface Face {
    data class Photo(val wordId: String) : Face

    /**
     * Une collection : [count] fois [thing], ou autant de jetons si [thing] est nul.
     * [added] objets de plus sont posés à part ; les [removed] derniers sont effacés à moitié.
     */
    data class Group(
        val count: Int,
        val thing: Countable? = null,
        val arrangement: Spread = Spread.DICE,
        val added: Int = 0,
        val removed: Int = 0,
        val seed: Int = 0,
    ) : Face

    data class Digit(val value: Int) : Face

    /** Un morceau de la bande numérique, où le nombre [missing] est à trouver. */
    data class NumberStrip(val values: List<Int>, val missing: Int) : Face

    data class Figure(val form: Form, val color: Hue, val turn: Int = 0, val variant: Int = 0) : Face

    /** Un crayon debout ; [length] de 0 à 1. Tous partent du même bas, pour que l'œil compare les longueurs. */
    data class Pencil(val length: Float, val color: Hue) : Face

    /** Un collier de perles, où la perle [missing] est à trouver. */
    data class Necklace(val beads: List<Figure>, val missing: Int) : Face
    data class BallAt(val place: Place) : Face
    data class Scene(val moment: Moment) : Face
}

/** Façon de poser une collection : la même quantité ne se présente pas toujours pareil. */
enum class Spread { DICE, ROWS, LOOSE }

/** Choses faciles à compter, dont la photo n'en montre qu'une : [one] « une pomme », [many] « pommes ». */
enum class Countable(val wordId: String, val one: String, val many: String) {
    APPLE("pomme", "une pomme", "pommes"),
    PEAR("poire", "une poire", "poires"),
    BUTTERFLY("papillon", "un papillon", "papillons"),
    BANANA("banane", "une banane", "bananes"),
    FISH("poisson", "un poisson", "poissons"),
    MARBLE("bille", "une bille", "billes"),
    ;

    /** « un » ou « une ». */
    val unit: String get() = one.substringBefore(' ')

    /** « une pomme », « trois pommes » : le nombre est toujours dit avec ce que l'on compte. */
    fun amount(count: Int): String = if (count == 1) one else "${numberWord(count)} $many"
}

private val NUMBER_WORDS = listOf("un", "deux", "trois", "quatre", "cinq", "six", "sept", "huit", "neuf", "dix")

fun numberWord(value: Int): String = NUMBER_WORDS[value - 1]

/** Couleurs franches, faciles à nommer. */
enum class Hue(val spoken: String) { RED("rouge"), BLUE("bleu"), YELLOW("jaune"), GREEN("vert") }

/** Formes de maternelle, avec le mot exact : « disque », et non « rond ». */
enum class Form(val spoken: String, val explained: String) {
    SQUARE("carré", "C'est un carré : ses quatre côtés sont pareils."),
    TRIANGLE("triangle", "C'est un triangle : il a trois côtés."),
    DISC("disque", "C'est un disque : il est tout rond."),
    RECTANGLE("rectangle", "C'est un rectangle : il a deux grands côtés et deux petits."),
}

/** Où est la balle. [onTable] : autour de la table, sinon autour de la boîte. */
enum class Place(val spoken: String, val onTable: Boolean) {
    ON("sur la table", true),
    UNDER("sous la table", true),
    BESIDE("à côté de la table", true),
    IN("dans la boîte", false),
    IN_FRONT("devant la boîte", false),
    BEHIND("derrière la boîte", false),
}

enum class Moment(val asked: String, val explained: String) {
    DAY("Où est-ce qu'il fait jour ?", "Il fait jour : le soleil brille."),
    NIGHT("Où est-ce qu'il fait nuit ?", "Il fait nuit : on voit la lune et les étoiles."),
    SPRING("Où est le printemps ?", "C'est le printemps : l'arbre est en fleurs."),
    SUMMER("Où est l'été ?", "C'est l'été : il fait chaud, l'arbre est tout vert."),
    AUTUMN("Où est l'automne ?", "C'est l'automne : les feuilles tombent."),
    WINTER("Où est l'hiver ?", "C'est l'hiver : il fait froid, il neige."),
}

package com.ivanherboch.klemo.content

/** Ce que montre une carte à toucher, ou la grande image d'une question. On n'y écrit que des chiffres, des lettres et le prénom de l'enfant. */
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

    // ---- Lettres ----

    data class Letter(val letter: String, val writing: Writing) : Face

    /** Une étiquette : le prénom de l'enfant ou, au CP, un mot. */
    data class Label(val text: String) : Face

    /** Les lettres d'un prénom, où la lettre [missing] est à trouver. */
    data class LetterStrip(val letters: List<String>, val missing: Int) : Face

    // ---- Nombres et grandeurs ----

    /** [visible] objets devant une boîte fermée qui cache les autres. */
    data class HiddenBox(val thing: Countable, val visible: Int) : Face

    /** Ce que chacun a reçu dans son assiette. */
    data class Shares(val thing: Countable, val plates: List<Int>) : Face

    /** Des animaux en file ; le premier est près du drapeau. */
    data class Queue(val wordIds: List<String>) : Face

    /** Une piste de cases numérotées à partir de un, avec un pion sur la case [at]. */
    data class Track(val cells: Int, val at: Int) : Face {
        /** Sept cases au plus autour du pion : assez pour avancer ou reculer de trois, et assez grandes pour se lire. */
        val shown: IntRange = (at - 3).coerceIn(1, maxOf(1, cells - 6)).let { it..minOf(cells, it + 6) }
    }

    /** Un assemblage de formes, une couleur par pièce. */
    data class Assembly(val model: Model, val colors: List<Hue>) : Face

    /** Des crayons côte à côte, rangés ou non ; voir [Pencil]. */
    data class PencilRow(val pencils: List<Pencil>) : Face

    /** Une balance à deux plateaux, qui penche du côté de [heavy]. */
    data class Balance(val heavy: String, val light: String, val heavyOnLeft: Boolean) : Face

    // ---- Espace, temps et monde ----

    /** L'image numéro [rank] d'une petite histoire en trois images. */
    data class Step(val tale: Tale, val rank: Int) : Face

    /** Un quadrillage de trois cases de côté, avec un pion et une maison. */
    data class Board(val from: Cell, val home: Cell) : Face
    data class Arrows(val moves: List<Heading>) : Face
    data class Land(val landscape: Landscape) : Face

    /** Une plante entière, dont seule la partie [part] est en couleurs. */
    data class Plant(val part: PlantPart) : Face
    data class Mood(val emotion: Emotion) : Face

    // ---- Jeux de mains, bruits et albums ----

    /** La pièce numéro [index] d'un assemblage, seule. */
    data class Part(val whole: Assembly, val index: Int) : Face
    data object Ball : Face
    data class Instrument(val kind: Sounding) : Face

    /** La boîte d'où sort un bruit à reconnaître. */
    data object NoiseBox : Face

    /** Une page d'un album de Léo. */
    data class Page(val book: Book, val number: Int) : Face
}

/** Les trois écritures que l'enfant rencontre à l'école. */
enum class Writing { CAPITAL, SCRIPT, CURSIVE }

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

private val NUMBER_WORDS = listOf(
    "un", "deux", "trois", "quatre", "cinq", "six", "sept", "huit", "neuf", "dix",
    "onze", "douze", "treize", "quatorze", "quinze", "seize", "dix-sept", "dix-huit", "dix-neuf", "vingt",
    "vingt et un", "vingt-deux", "vingt-trois", "vingt-quatre", "vingt-cinq", "vingt-six", "vingt-sept", "vingt-huit", "vingt-neuf", "trente",
)

fun numberWord(value: Int): String = NUMBER_WORDS[value - 1]

private val RANK_WORDS = listOf("premier", "deuxième", "troisième", "quatrième", "cinquième", "sixième")

fun rankWord(rank: Int): String = RANK_WORDS[rank - 1]

/** Couleurs franches, faciles à nommer. [feminine] : « une perle bleue ». */
enum class Hue(val spoken: String, val feminine: String) { RED("rouge", "rouge"), BLUE("bleu", "bleue"), YELLOW("jaune", "jaune"), GREEN("vert", "verte") }

/** Formes de maternelle, avec le mot exact : « disque », et non « rond ». [sign] : son contour, dans [LetterStrokes]. */
enum class Form(val spoken: String, val explained: String, val sign: String) {
    SQUARE("carré", "C'est un carré : ses quatre côtés sont pareils.", "□"),
    TRIANGLE("triangle", "C'est un triangle : il a trois côtés.", "△"),
    DISC("disque", "C'est un disque : il est tout rond.", "○"),
    RECTANGLE("rectangle", "C'est un rectangle : il a deux grands côtés et deux petits.", "▭"),
}

/** Où est la balle : autour de la table, dans et autour de la boîte, ou d'un côté de la boîte. */
enum class Place(val spoken: String, val family: PlaceFamily) {
    ON("sur la table", PlaceFamily.TABLE),
    UNDER("sous la table", PlaceFamily.TABLE),
    BESIDE("à côté de la table", PlaceFamily.TABLE),
    IN("dans la boîte", PlaceFamily.BOX),
    IN_FRONT("devant la boîte", PlaceFamily.BOX),
    BEHIND("derrière la boîte", PlaceFamily.BOX),
    LEFT("à gauche de la boîte", PlaceFamily.SIDES),
    RIGHT("à droite de la boîte", PlaceFamily.SIDES),
}

enum class PlaceFamily { TABLE, BOX, SIDES }

/** [label] : son nom dans le bilan des parents. */
enum class Moment(val label: String, val asked: String, val explained: String) {
    DAY("jour", "Où est-ce qu'il fait jour ?", "Il fait jour : le soleil brille."),
    NIGHT("nuit", "Où est-ce qu'il fait nuit ?", "Il fait nuit : on voit la lune et les étoiles."),
    SPRING("printemps", "Où est le printemps ?", "C'est le printemps : l'arbre est en fleurs."),
    SUMMER("été", "Où est l'été ?", "C'est l'été : il fait chaud, l'arbre est tout vert."),
    AUTUMN("automne", "Où est l'automne ?", "C'est l'automne : les feuilles tombent."),
    WINTER("hiver", "Où est l'hiver ?", "C'est l'hiver : il fait froid, il neige."),
}

/** Assemblages de formes, de trois à cinq pièces comme en maternelle. [parts] : le nom de chaque pièce, dans l'ordre où elles se superposent. */
enum class Model(val spoken: String, val parts: List<String>) {
    HOUSE("une maison", listOf("le mur", "le toit", "la porte")),
    BOAT("un bateau", listOf("la coque", "la grande voile", "la petite voile")),
    FIR("un sapin", listOf("le tronc", "les grandes branches", "les petites branches")),
    ROCKET("une fusée", listOf("le corps de la fusée", "la pointe", "le hublot", "le moteur")),
    ROBOT("un robot", listOf("la tête", "le corps", "une jambe", "une jambe", "l'antenne")),
    ;

    val pieces: Int get() = parts.size
}

/** Petites histoires en trois images : [steps] les nomme dans l'ordre. [daily] : ce que vit l'enfant, dès la petite section. */
enum class Tale(val opening: String, val steps: List<String>, val told: String, val daily: Boolean = false) {
    BATH("C'est l'heure du bain.", listOf("la baignoire vide", "l'eau qui coule", "le bain plein de mousse"), "D'abord la baignoire est vide, ensuite l'eau coule, et enfin le bain est prêt.", daily = true),
    FLOWER("Une fleur pousse.", listOf("la graine", "la tige", "la fleur"), "D'abord la graine, ensuite la tige, et enfin la fleur."),
    APPLE("On mange une pomme.", listOf("la pomme entière", "la pomme croquée", "le trognon"), "D'abord la pomme entière, ensuite la pomme croquée, et enfin le trognon.", daily = true),
    CANDLE("Une bougie brûle.", listOf("la grande bougie", "la bougie moyenne", "la petite bougie"), "D'abord la grande bougie. Elle fond, et à la fin elle est toute petite."),
    SNOWMAN("On fait un bonhomme de neige.", listOf("une boule", "deux boules", "le bonhomme fini"), "D'abord une boule, ensuite deux boules, et enfin le bonhomme fini.", daily = true),
}

data class Cell(val x: Int, val y: Int) {
    operator fun plus(heading: Heading) = Cell(x + heading.dx, y + heading.dy)
}

enum class Heading(val dx: Int, val dy: Int, val spoken: String) {
    UP(0, -1, "en haut"),
    DOWN(0, 1, "en bas"),
    LEFT(-1, 0, "à gauche"),
    RIGHT(1, 0, "à droite"),
}

/** [label] : son nom dans le bilan des parents. */
enum class Landscape(val label: String, val asked: String, val explained: String) {
    SEA("mer", "Où est la mer ?", "C'est la mer : il y a de l'eau, des vagues et du sable."),
    MOUNTAIN("montagne", "Où est la montagne ?", "C'est la montagne : elle est très haute, avec de la neige au sommet."),
    COUNTRY("campagne", "Où est la campagne ?", "C'est la campagne : il y a des champs, une ferme et des arbres."),
    CITY("ville", "Où est la ville ?", "C'est la ville : il y a des immeubles et des rues."),
}

/** [later] : à partir de la grande section. */
enum class PlantPart(val spoken: String, val explained: String, val later: Boolean = false) {
    FLOWER("la fleur", "La fleur donnera des graines."),
    LEAF("la feuille", "La feuille prend la lumière du soleil."),
    STEM("la tige", "La tige porte les feuilles et la fleur."),
    ROOT("la racine", "La racine boit l'eau dans la terre.", later = true),
}

/** [label] : son nom dans le bilan des parents. */
enum class Emotion(val label: String, val asked: String, val explained: String) {
    JOY("joie", "Qui est joyeux ?", "Il est joyeux : il sourit."),
    SADNESS("tristesse", "Qui est triste ?", "Il est triste : il pleure."),
    ANGER("colère", "Qui est en colère ?", "Il est en colère : il fronce les sourcils."),
    FEAR("peur", "Qui a peur ?", "Il a peur : il ouvre grand les yeux."),
}

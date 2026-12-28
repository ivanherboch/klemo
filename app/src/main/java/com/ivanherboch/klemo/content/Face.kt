package com.ivanherboch.klemo.content

/** Ce que montre une carte à toucher, ou la grande image d'une question. Avant le CP, on n'y écrit que des chiffres, des lettres, le prénom de l'enfant et ce qu'on lit au calendrier. */
sealed interface Face {
    data class Photo(val wordId: String) : Face

    /** Ce qui n'a pas de photo. */
    data class Drawing(val sketch: Sketch) : Face

    /** Plusieurs photos sur la même carte : ceux qui font quelque chose ensemble. */
    data class Crowd(val wordIds: List<String>) : Face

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

    /** Un crayon debout, ou une autre chose longue ; [length] de 0 à 1. Tous partent de la même ligne, pour que l'œil compare les longueurs. */
    data class Pencil(val length: Float, val color: Hue, val kind: LongThing = LongThing.PENCIL) : Face

    /** Un collier de perles, où la perle [missing] est à trouver ; un collier entier si elle est négative. */
    data class Necklace(val beads: List<Figure>, val missing: Int = -1) : Face
    data class BallAt(val place: Place) : Face
    data class Scene(val moment: Moment) : Face

    // ---- Lettres ----

    data class Letter(val letter: String, val writing: Writing) : Face

    /** Une étiquette : le prénom de l'enfant ou, au CP, un mot. */
    data class Label(val text: String) : Face

    /** Au CP : un mot, une phrase, un nombre en lettres ou un signe, écrits comme dans un livre. */
    data class Written(val text: String) : Face

    /** Les lettres d'un prénom ou de l'alphabet, ou les signes d'un calcul, où celui de la place [missing] est à trouver. */
    data class LetterStrip(val letters: List<String>, val missing: Int) : Face

    /** Un mot découpé en [count] morceaux, dont seul le morceau [at] est colorié, comme on code un son en classe. */
    data class SoundPlace(val count: Int, val at: Int) : Face

    // ---- Nombres et grandeurs ----

    /**
     * Au CP seulement : un problème en barres, sans un seul objet. Une barre est longue comme le nombre qu'elle porte, et celle que l'on cherche porte un « ? ».
     * [rows] : ce qui vaut autant, ou ce que l'on compare, l'un sous l'autre.
     */
    data class Bars(val rows: List<List<Bar>>) : Face

    /** Deux sortes de choses, chacune de son côté : combien il y en a de l'une, puis de l'autre. */
    data class Mix(val things: List<Pair<Countable, Int>>) : Face

    /** [visible] objets devant une boîte fermée qui cache les autres ; ouverte, il en sort les [inside] qu'elle cachait. [cup] : un gobelet, qui se lève. */
    data class HiddenBox(val thing: Countable, val visible: Int, val inside: Int = 0, val cup: Boolean = false) : Face

    /** Ce que chacun a reçu dans son assiette ; ou des paquets, tous pareils. */
    data class Shares(val thing: Countable, val plates: List<Int>) : Face

    /** Des animaux en file ; le premier est près du drapeau. */
    data class Queue(val wordIds: List<String>) : Face

    /** Une piste de cases numérotées à partir de un, avec un pion sur la case [at] ; il va jusqu'à la case [to], une case après l'autre. */
    data class Track(val cells: Int, val at: Int, val to: Int = at) : Face {
        /** Sept cases au plus autour du pion : assez pour avancer ou reculer de trois, et assez grandes pour se lire. */
        val shown: IntRange = (at - 3).coerceIn(1, maxOf(1, cells - 6)).let { it..minOf(cells, it + 6) }
    }

    /** Un assemblage de formes, une couleur par pièce. */
    data class Assembly(val model: Model, val colors: List<Hue>) : Face

    /** Des crayons côte à côte, rangés ou non ; voir [Pencil]. */
    data class PencilRow(val pencils: List<Pencil>) : Face

    /** Une balance à deux plateaux, qui penche du côté de [heavy] ; droite si les deux pèsent autant ([isEven]). */
    data class Balance(val heavy: String, val light: String, val heavyOnLeft: Boolean, val isEven: Boolean = false) : Face

    /** Des jetons en ligne après un drapeau, dont un seul, celui du rang [at], est rouge. */
    data class Ranked(val count: Int, val at: Int) : Face

    /** Des dés côte à côte. */
    data class Dice(val values: List<Int>) : Face

    /** Des barres de dix cubes et des cubes seuls. */
    data class Tens(val tens: Int, val units: Int) : Face

    /** Des pièces d'un et deux euros, et des billets. */
    data class Euros(val values: List<Int>) : Face

    /** Un crayon posé sur une règle graduée, et qui s'arrête à [centimetres]. */
    data class Ruler(val centimetres: Int) : Face

    /** Ce que des enfants ont choisi : un tableau de nombres, ou un graphique en barres si [bars]. */
    data class Chart(val things: List<Countable>, val counts: List<Int>, val bars: Boolean) : Face

    /** Un tableau à double entrée : une forme par ligne, une couleur par colonne, et une case à remplir. */
    data class Table(val forms: List<Form>, val hues: List<Hue>, val row: Int, val column: Int) : Face

    /** Trois points, sur une même ligne droite ou non. */
    data class Dots(val areAligned: Boolean, val turn: Int) : Face

    // ---- Espace, temps et monde ----

    /** L'image numéro [rank] d'une petite histoire en trois images. */
    data class Step(val tale: Tale, val rank: Int) : Face

    /** Un quadrillage de trois cases de côté, avec un pion et une maison. */
    data class Board(val from: Cell, val home: Cell) : Face
    data class Arrows(val moves: List<Heading>) : Face
    data class Land(val landscape: Landscape) : Face

    /** Une fleur ou un arbre en entier, dont seule la partie [part] est en couleurs. */
    data class Plant(val part: PlantPart) : Face
    data class Mood(val emotion: Emotion, val ofGirl: Boolean = false) : Face

    /** Une horloge à l'heure juste. */
    data class Clock(val hour: Int) : Face

    /** Une page de calendrier : un jour ou un mois. [tint] : la couleur de son bandeau, toujours la même pour le même jour. */
    data class DatePage(val text: String, val tint: Int) : Face

    /** Un mois entier, semaine par semaine à partir du lundi : il a [days] jours, commence le jour [first] (lundi = 0), et la case du jour [marked] est colorée. */
    data class MonthGrid(val month: String, val days: Int, val first: Int, val marked: Int) : Face

    /** Une frise : le temps avance vers la droite. La case vide (`null`) est celle que l'on cherche. */
    data class Timeline(val times: List<Face?>) : Face

    /** Le plan d'une chambre, vue d'en haut, avec un pion près de l'un de ses meubles. */
    data class RoomPlan(val near: Furniture) : Face

    /** La carte du monde, dont un seul continent est en couleurs. */
    data class World(val continent: Continent) : Face

    /** La carte du monde, avec un repère : une épingle sur un pays, ou un bateau sur un océan. */
    data class OnMap(val spot: MapSpot) : Face

    data class Flag(val country: Country) : Face
    data class Thermometer(val heat: Heat) : Face

    /** Un pantin dont une seule articulation est entourée. */
    data class JointAt(val joint: Joint) : Face

    /** Une image dans un cadre, comme au musée. */
    data class Framed(val image: Face) : Face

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

/** Une barre aussi longue que [length], où l'on lit [shown] ; vide si [isGap] : c'est ce qui lui manque pour égaler celle d'à côté. */
data class Bar(val length: Int, val shown: String = length.toString(), val isGap: Boolean = false)

/** Les trois écritures que l'enfant rencontre à l'école. */
enum class Writing { CAPITAL, SCRIPT, CURSIVE }

/** Façon de poser une collection : la même quantité ne se présente pas toujours pareil. */
enum class Spread { DICE, ROWS, LOOSE }

/** Choses faciles à compter, dont la photo n'en montre qu'une : [one] « une pomme », [many] « pommes ». */
/** Ce dont on compare la longueur. [hangs] : on le suspend, et c'est le haut qui s'aligne ; sinon, il est posé, et c'est le bas. */
enum class LongThing(private val one: String, private val many: String, private val isFeminine: Boolean, val hangs: Boolean) {
    PENCIL("le crayon", "crayons", isFeminine = false, hangs = false),
    RIBBON("le ruban", "rubans", isFeminine = false, hangs = true),
    SCARF("l'écharpe", "écharpes", isFeminine = true, hangs = true),
    CATERPILLAR("la chenille", "chenilles", isFeminine = true, hangs = false),
    ;

    /** « le crayon le plus long », « la chenille la plus courte ». */
    fun named(longest: Boolean): String = if (isFeminine) "$one la plus ${if (longest) "longue" else "courte"}" else "$one le plus ${if (longest) "long" else "court"}"

    /** « le crayon bleu », « l'écharpe bleue ». */
    fun painted(hue: Hue): String = "$one ${if (isFeminine) hue.feminine else hue.spoken}"

    val sameAsked: String get() = "Où les deux $many ont-${if (isFeminine) "elles" else "ils"} la même longueur ?"
    val sameTold: String get() = if (isFeminine) "Elles ont la même longueur : aucune ne dépasse." else "Ils ont la même longueur : aucun ne dépasse."
}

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
    "onze", "douze", "treize", "quatorze", "quinze", "seize", "dix-sept", "dix-huit", "dix-neuf",
)
private val TEN_WORDS = listOf("vingt", "trente", "quarante", "cinquante", "soixante")

/** De un à cent, comme on le dit en France : « vingt et un », « soixante et onze », « quatre-vingt-dix-neuf ». */
fun numberWord(value: Int): String = when {
    value < 20 -> NUMBER_WORDS[value - 1]
    value == 100 -> "cent"
    value == 80 -> "quatre-vingts"
    value > 80 -> "quatre-vingt-${numberWord(value - 80)}"
    else -> {
        val tens = minOf(value / 10, 6)
        val rest = value - tens * 10
        val word = TEN_WORDS[tens - 2]
        if (rest == 0) word else if (rest == 1 || rest == 11) "$word et ${numberWord(rest)}" else "$word-${numberWord(rest)}"
    }
}

/** « premier », « neuvième », « vingtième ». */
fun rankWord(rank: Int): String = when (rank) {
    1 -> "premier"
    5 -> "cinquième"
    9 -> "neuvième"
    19 -> "dix-neuvième"
    else -> "${numberWord(rank).removeSuffix("e")}ième"
}

/** Couleurs franches, faciles à nommer. [feminine] : « une perle bleue ». */
enum class Hue(val spoken: String, val feminine: String) { RED("rouge", "rouge"), BLUE("bleu", "bleue"), YELLOW("jaune", "jaune"), GREEN("vert", "verte") }

/** Formes de maternelle, avec le mot exact : « disque », et non « rond ». [sign] : son contour, dans [LetterStrokes]. */
enum class Form(val spoken: String, val explained: String, val sign: String) {
    SQUARE("carré", "C'est un carré : ses quatre côtés sont pareils.", "□"),
    TRIANGLE("triangle", "C'est un triangle : il a trois côtés.", "△"),
    DISC("disque", "C'est un disque : il est tout rond.", "○"),
    RECTANGLE("rectangle", "C'est un rectangle : il a deux grands côtés et deux petits.", "▭"),
}

/** Où est la balle : autour de la table, dans et autour de la boîte, d'un côté de la boîte, en haut ou en bas de l'arbre, près ou loin de la maison, ou entre deux arbres. */
enum class Place(val spoken: String, val family: PlaceFamily) {
    ON("sur la table", PlaceFamily.TABLE),
    UNDER("sous la table", PlaceFamily.TABLE),
    BESIDE("à côté de la table", PlaceFamily.TABLE),
    IN("dans la boîte", PlaceFamily.BOX),
    IN_FRONT("devant la boîte", PlaceFamily.BOX),
    BEHIND("derrière la boîte", PlaceFamily.BOX),
    LEFT("à gauche de la boîte", PlaceFamily.SIDES),
    RIGHT("à droite de la boîte", PlaceFamily.SIDES),
    HIGH("en haut de l'arbre", PlaceFamily.HEIGHT),
    LOW("en bas de l'arbre", PlaceFamily.HEIGHT),
    NEAR("tout près de la maison", PlaceFamily.DISTANCE),
    FAR("loin de la maison", PlaceFamily.DISTANCE),
    BETWEEN("entre les deux arbres", PlaceFamily.ROW),
    OUTSIDE("à côté des deux arbres", PlaceFamily.ROW),
}

enum class PlaceFamily { TABLE, BOX, SIDES, HEIGHT, DISTANCE, ROW }

/** [label] : son nom dans le bilan des parents. */
enum class Moment(val label: String, val asked: String, val explained: String) {
    DAY("jour", "Où est-ce qu'il fait jour ?", "Il fait jour : le soleil brille."),
    NIGHT("nuit", "Où est-ce qu'il fait nuit ?", "Il fait nuit : on voit la lune et les étoiles."),
    MORNING("matin", "Où est le matin ?", "C'est le matin : le soleil se lève, et le coq chante."),
    NOON("midi", "Où est-ce qu'il est midi ?", "Il est midi : le soleil est tout en haut, et on va manger."),
    EVENING("soir", "Où est le soir ?", "C'est le soir : le ciel est orange, et les lampes s'allument."),
    SPRING("printemps", "Où est le printemps ?", "C'est le printemps : l'arbre est en fleurs."),
    SUMMER("été", "Où est l'été ?", "C'est l'été : il fait chaud, l'arbre est tout vert."),
    AUTUMN("automne", "Où est l'automne ?", "C'est l'automne : les feuilles tombent."),
    WINTER("hiver", "Où est l'hiver ?", "C'est l'hiver : il fait froid, il neige."),
}

/** Assemblages de formes : jusqu'à cinq pièces en moyenne section, jusqu'à huit en grande section. [parts] : le nom de chaque pièce, dans l'ordre où elles se superposent. */
enum class Model(val spoken: String, val parts: List<String>) {
    HOUSE("une maison", listOf("le mur", "le toit", "la porte")),
    BOAT("un bateau", listOf("la coque", "la grande voile", "la petite voile")),
    FIR("un sapin", listOf("le tronc", "les grandes branches", "les petites branches")),
    ROCKET("une fusée", listOf("le corps de la fusée", "la pointe", "le hublot", "le moteur")),
    ROBOT("un robot", listOf("la tête", "le corps", "une jambe", "une jambe", "l'antenne")),
    TRUCK("un camion", listOf("la remorque", "la cabine", "la fenêtre", "une roue", "une roue", "une roue")),
    CASTLE("un château", listOf("le mur", "une tour", "une tour", "un toit", "un toit", "la porte", "la fenêtre")),
    ;

    val pieces: Int get() = parts.size

    companion object {
        fun of(level: SchoolLevel): List<Model> = entries.filter {
            it.pieces <= when (level) {
                SchoolLevel.PETITE -> 4
                SchoolLevel.MOYENNE -> 5
                else -> 8
            }
        }
    }
}

/**
 * Petites histoires en trois images : [steps] les nomme dans l'ordre.
 * [skill] : ce qu'elles apprennent ; [pictures] : leurs images, si ce ne sont pas des dessins faits pour elles.
 */
enum class Tale(
    val opening: String,
    val steps: List<String>,
    val told: String,
    val skill: Skill = Skill.SEQUENCE,
    val pictures: List<Face> = emptyList(),
) {
    BATH("C'est l'heure du bain.", listOf("la baignoire vide", "l'eau qui coule", "le bain plein de mousse"), "D'abord la baignoire est vide, ensuite l'eau coule, et enfin le bain est prêt."),
    FLOWER("Une fleur pousse.", listOf("la graine", "la tige", "la fleur"), "D'abord la graine, ensuite la tige, et enfin la fleur."),
    APPLE("On mange une pomme.", listOf("la pomme entière", "la pomme croquée", "le trognon"), "D'abord la pomme entière, ensuite la pomme croquée, et enfin le trognon."),
    CANDLE("Une bougie brûle.", listOf("la grande bougie", "la bougie moyenne", "la petite bougie"), "D'abord la grande bougie. Elle fond, et à la fin elle est toute petite."),
    SNOWMAN("On fait un bonhomme de neige.", listOf("une boule", "deux boules", "le bonhomme fini"), "D'abord une boule, ensuite deux boules, et enfin le bonhomme fini."),

    DAY(
        "Voici une journée.", listOf("le matin", "le midi", "le soir"), "D'abord le matin, ensuite le midi, et enfin le soir.", skill = Skill.DAY_MOMENTS,
        pictures = listOf(Face.Scene(Moment.MORNING), Face.Scene(Moment.NOON), Face.Scene(Moment.EVENING)),
    ),
    BUTTERFLY(
        "Le papillon n'a pas toujours eu des ailes.", listOf("la chenille", "la chrysalide", "le papillon"), "D'abord la chenille, ensuite la chrysalide, et enfin le papillon.", skill = Skill.LIFE_CYCLE,
        pictures = listOf(Face.Drawing(Sketch.CATERPILLAR), Face.Drawing(Sketch.CHRYSALIS), Face.Photo("papillon")),
    ),
    HEN(
        "Une poule est née.", listOf("l'œuf", "le poussin", "la poule"), "D'abord l'œuf, ensuite le poussin, et enfin la poule.", skill = Skill.LIFE_CYCLE,
        pictures = listOf(Face.Drawing(Sketch.EGG), Face.Drawing(Sketch.CHICK), Face.Photo("poule")),
    ),
    GROWING_UP(
        "On grandit.", listOf("le bébé", "l'enfant", "l'adulte"), "D'abord on est un bébé, ensuite un enfant, et enfin un adulte.", skill = Skill.LIFE_CYCLE,
        pictures = listOf(Face.Photo("bebe"), Face.Photo("garcon"), Face.Photo("papa")),
    ),
    GROWING_OLD(
        "Les années passent.", listOf("la petite fille", "la maman", "la mamie"), "D'abord la petite fille, ensuite la maman, et enfin la mamie.", skill = Skill.LIFE_CYCLE,
        pictures = listOf(Face.Photo("fille"), Face.Photo("maman"), Face.Photo("mamie")),
    ),
    BREAD(
        "On fabrique du pain.", listOf("le blé", "la farine", "le pain"), "Le blé donne la farine, et avec la farine on fait le pain.", skill = Skill.MAKING,
        pictures = listOf(Face.Drawing(Sketch.WHEAT), Face.Photo("farine"), Face.Photo("pain")),
    ),
    BOOK(
        "On fabrique un livre.", listOf("le bois", "le papier", "le livre"), "Le bois donne le papier, et avec le papier on fait le livre.", skill = Skill.MAKING,
        pictures = listOf(Face.Drawing(Sketch.LOG), Face.Drawing(Sketch.PAPER_SHEET), Face.Photo("livre")),
    ),
    SWEATER(
        "On fabrique un pull.", listOf("le mouton", "la laine", "le pull"), "Le mouton donne la laine, et avec la laine on tricote le pull.", skill = Skill.MAKING,
        pictures = listOf(Face.Photo("mouton"), Face.Drawing(Sketch.WOOL), Face.Photo("pull")),
    ),
    CAKE(
        "On suit la recette du gâteau.", listOf("les œufs, la farine et le beurre", "la pâte", "le gâteau"), "D'abord on prépare les œufs, la farine et le beurre, ensuite on mélange la pâte, et enfin le gâteau est cuit.", skill = Skill.MAKING,
        pictures = listOf(Face.Drawing(Sketch.INGREDIENTS), Face.Drawing(Sketch.DOUGH), Face.Photo("gateau")),
    ),
    ;

    companion object {
        fun of(skill: Skill): List<Tale> = entries.filter { it.skill == skill }
    }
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

/** [label] : son nom dans le bilan des parents. [guessed] : la même question, sans le nommer, avec ce qu'on y voit ou ce qu'on y fait. */
enum class Landscape(val label: String, val asked: String, val guessed: String, val explained: String) {
    SEA("mer", "Où est la mer ?", "Où est-ce qu'on saute dans les vagues ?", "C'est la mer : il y a de l'eau, des vagues et du sable."),
    MOUNTAIN("montagne", "Où est la montagne ?", "Où est-ce qu'on fait du ski ?", "C'est la montagne : elle est très haute, avec de la neige au sommet."),
    COUNTRY("campagne", "Où est la campagne ?", "Où est-ce que le fermier a ses champs ?", "C'est la campagne : il y a des champs, une ferme et des arbres."),
    CITY("ville", "Où est la ville ?", "Où est-ce qu'il y a beaucoup de rues et d'immeubles ?", "C'est la ville : il y a des immeubles et des rues."),
}

/** « Racine, tige, feuille, fleur, tronc et branche », dès la petite section. [ofTree] : les parties d'un arbre, montrées sur un autre dessin que celles d'une fleur. */
enum class PlantPart(val spoken: String, val explained: String, val ofTree: Boolean = false) {
    FLOWER("la fleur", "La fleur donnera des graines."),
    LEAF("la feuille", "La feuille prend la lumière du soleil."),
    STEM("la tige", "La tige porte les feuilles et la fleur."),
    ROOT("la racine", "La racine boit l'eau dans la terre."),
    TRUNK("le tronc", "Le tronc porte toutes les branches de l'arbre.", ofTree = true),
    BRANCHES("les branches", "Les branches portent les feuilles.", ofTree = true),
    FOLIAGE("le feuillage", "Le feuillage, ce sont toutes les feuilles de l'arbre.", ofTree = true),
}

/**
 * Les six émotions du programme. [label] : son nom dans le bilan des parents ; [from] : la première classe où on la reconnaît.
 * [askedToo] : une autre façon de la demander ; [girl] : la réponse quand c'est une petite fille, pour celles dont on a dessiné les deux visages.
 */
enum class Emotion(val label: String, val asked: String, val explained: String, val from: SchoolLevel = SchoolLevel.PETITE, val askedToo: String? = null, val girl: String? = null) {
    JOY("joie", "Qui est joyeux ?", "Il est joyeux : il sourit.", askedToo = "Qui est content ?", girl = "Elle est joyeuse : elle sourit."),
    SADNESS("tristesse", "Qui est triste ?", "Il est triste : il pleure.", askedToo = "Qui est-ce qui pleure ?", girl = "Elle est triste : elle pleure."),
    ANGER("colère", "Qui est en colère ?", "Il est en colère : il fronce les sourcils.", askedToo = "Qui est fâché ?", girl = "Elle est en colère : elle fronce les sourcils."),
    FEAR("peur", "Qui a peur ?", "Il a peur : il ouvre grand les yeux.", SchoolLevel.GRANDE),
    SURPRISE("surprise", "Qui est surpris ?", "Il est surpris : sa bouche fait un rond.", SchoolLevel.CP),
    DISGUST("dégoût", "Qui est dégoûté ?", "Il est dégoûté : il plisse le nez et tire la langue.", SchoolLevel.CP),
}

/** Articulations du corps. */
enum class Joint(val spoken: String, val explained: String) {
    KNEE("le genou", "C'est le genou : il plie la jambe."),
    ELBOW("le coude", "C'est le coude : il plie le bras."),
    SHOULDER("l'épaule", "C'est l'épaule : elle fait tourner le bras."),
    ANKLE("la cheville", "C'est la cheville : elle fait bouger le pied."),
    WRIST("le poignet", "C'est le poignet : il fait bouger la main."),
    HIP("la hanche", "C'est la hanche : elle fait bouger toute la jambe."),
}

/** Meubles d'une chambre dessinée sur un plan. */
enum class Furniture(val wordId: String) { BED("lit"), TABLE("table"), SOFA("canape") }

enum class Continent(val spoken: String, val explained: String) {
    EUROPE("l'Europe", "C'est l'Europe : la France s'y trouve."),
    AFRICA("l'Afrique", "C'est l'Afrique : les girafes et les zèbres y vivent."),
    ASIA("l'Asie", "C'est l'Asie : c'est le plus grand des continents."),
    AMERICA("l'Amérique", "C'est l'Amérique : elle va presque d'un pôle à l'autre."),
    OCEANIA("l'Océanie", "C'est l'Océanie : les koalas y vivent."),
    ANTARCTICA("l'Antarctique", "C'est l'Antarctique : il est couvert de glace."),
}

/** Un repère à trouver sur la carte du monde ; [longitude] et [latitude] : où il est posé. */
enum class MapSpot(val spoken: String, val longitude: Int, val latitude: Int, val explained: String, val isOcean: Boolean = true) {
    FRANCE("la France", 2, 47, "La France est en Europe.", isOcean = false),
    BRAZIL("le Brésil", -52, -10, "Le Brésil est en Amérique.", isOcean = false),
    AUSTRALIA("l'Australie", 134, -25, "L'Australie est en Océanie.", isOcean = false),
    ATLANTIC("l'océan Atlantique", -38, 28, "L'océan Atlantique est entre l'Amérique et l'Europe."),
    PACIFIC("l'océan Pacifique", -142, 2, "L'océan Pacifique est le plus grand : il touche l'Amérique et l'Asie."),
    INDIAN("l'océan Indien", 76, -22, "L'océan Indien est entre l'Afrique et l'Océanie."),
}

/** Pays dont on compare les drapeaux. */
enum class Country(val spoken: String) { FRANCE("la France"), ITALY("l'Italie"), GERMANY("l'Allemagne"), SPAIN("l'Espagne"), JAPAN("le Japon") }

enum class Heat(val degrees: Int) { ICY(-5), ZERO(0), MILD(20), HOT(35) }

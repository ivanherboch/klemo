package com.ivanherboch.klemo.content

/**
 * Une pièce à prendre et à poser. [fits] : les places du plateau qui lui vont.
 * [said] : ce que Léo dit quand elle est posée ; [sought] : ce qu'il rappelle quand elle s'est trompée de place.
 */
data class Piece(val face: Face, val fits: Set<Int>, val said: String = "", val sought: String = "")

/** Ce sur quoi on pose des pièces. Chaque plateau a [spots] places, numérotées à partir de zéro. */
sealed interface Board {
    val spots: Int

    /** Une place peut recevoir toutes les pièces : une caisse où l'on range, et non un trou ou un siège. */
    val isShared: Boolean get() = false

    /** La place suivante s'impose : un simple appui sur la pièce l'y envoie, sans avoir à montrer où. */
    val goesOnItsOwn: Boolean get() = false

    /** Ce que l'enfant donne ou cache, un par un, jusqu'au nombre demandé. */
    val counted: Countable? get() = null

    /** C'est l'enfant qui dit qu'il a fini, avec la flèche verte ; d'ici là, ce qu'il a posé se reprend. */
    val isHandedOver: Boolean get() = counted != null

    /** L'enfant trouve en comparant la pièce à sa place : elles ont donc la même taille. Sinon, une pièce qui attend s'agrandit. */
    val isCompared: Boolean get() = false

    /** Ce que ce plateau fait faire, quels que soient l'ordre des places et les couleurs ; voir [Exercise.asks]. */
    val asks: Any get() = this

    /** Ce que Léo dit d'une place où la pièce n'allait pas. */
    fun wrongSpot(spot: Int): String = ""

    /** Une planche à encastrement : un trou par forme. */
    data class Holes(val forms: List<Form>) : Board {
        override val spots get() = forms.size
        override val isCompared get() = true
        override val asks: Any get() = forms.sorted()
        override fun wrongSpot(spot: Int) = "Ce trou, c'est un ${forms[spot].spoken}."
    }

    /**
     * Une image à fabriquer, avec son modèle : une place par pièce, dessinée en creux. [plain] : on ne voit que l'ombre de l'image entière,
     * comme dans un tangram, et l'enfant trouve seul où s'arrête chaque pièce.
     */
    data class Picture(val model: Face.Assembly, val plain: Boolean = false) : Board {
        override val spots get() = model.model.pieces
        override val isCompared get() = true
        override val asks: Any get() = model.model
    }

    /** Deux ou trois endroits où ranger. */
    data class Sorting(val homes: List<Home>) : Board {
        override val spots get() = homes.size
        override val isShared get() = true
        override val asks: Any get() = homes.toSet()
        override fun wrongSpot(spot: Int) = "${homes[spot].inside.capitalized()}, on range ${homes[spot].holds}."
    }

    /** Un wagon, un bus, un bateau ou un manège, et ses sièges : un voyageur sur chacun. */
    data class Wagon(val seats: Int, val ride: Ride = Ride.TRAIN) : Board {
        override val spots get() = seats
        override val goesOnItsOwn get() = true
    }

    /** Un collier à enfiler, perle après perle : à recopier d'après [model], ou à continuer quand ses [begun] premières perles y sont déjà. */
    data class Thread(val model: List<Hue>, val begun: Int = 0) : Board {
        override val spots get() = model.size - begun
        override val goesOnItsOwn get() = true
        override val isCompared get() = begun == 0

        fun bead(spot: Int): Hue = model[begun + spot]

        override fun wrongSpot(spot: Int) =
            if (begun == 0) "Regarde le modèle. Maintenant, c'est une perle ${model[spot].feminine}." else "Écoute : ${model.take(begun + spot).joinToString(", ") { it.spoken }}… Et après ?"
    }

    /** Une balle à poser autour de la table ou de la boîte. */
    data class Around(val places: List<Place>) : Board {
        override val spots get() = places.size
        override val isCompared get() = true
        override fun wrongSpot(spot: Int) = "Là, elle est ${places[spot].spoken}."
    }

    /**
     * L'assiette de Léo : on y met juste ce qu'il a demandé. Savoir s'arrêter à trois, c'est tout l'exercice : il y a donc de la place pour [SPARE] de trop,
     * et rien ne dit que le compte y est tant que l'enfant n'a pas décidé qu'il avait fini.
     */
    data class Plate(val thing: Countable, val count: Int) : Board {
        override val spots get() = count + SPARE
        override val goesOnItsOwn get() = true
        override val counted get() = thing

        companion object {
            const val SPARE = 2
        }
    }

    /**
     * Un gobelet, et des billes à cacher dessous. C'est l'enfant qui les cache : il sait donc combien il y en a, avant qu'une boîte fermée le lui demande.
     * [total] : toutes les billes ; celles qui restent se voient encore. Comme pour [Plate], elles y vont toutes, et c'est à lui de s'arrêter au bon nombre.
     */
    data class Cup(val thing: Countable, val count: Int, val total: Int) : Board {
        override val spots get() = total
        override val goesOnItsOwn get() = true
        override val counted get() = thing
    }

    /** Un goûter à partager : une assiette par invité, et [each] choses dans chacune. */
    data class Share(val guests: List<String>, val thing: Countable, val each: Int) : Board {
        override val spots get() = guests.size
        override val isShared get() = true
        override fun wrongSpot(spot: Int) = "${entry(guests[spot]).spokenWithThe.capitalized()} a déjà ${thing.amount(each)}."
    }

    /** Un train dont on compte les sièges depuis la locomotive, à droite. */
    data class Ranks(val seats: Int) : Board {
        override val spots get() = seats
        fun rankOf(spot: Int): Int = seats - spot
        fun spotOf(rank: Int): Int = seats - rank
        override fun wrongSpot(spot: Int) = "Là, c'est le ${rankWord(rankOf(spot))} siège."
    }

    /** Un escalier de crayons, du plus court au plus long. */
    data class Stairs(val steps: Int) : Board {
        override val spots get() = steps
        override val isCompared get() = true
        override fun wrongSpot(spot: Int) = when (spot) {
            0 -> "Ici, il faut le crayon le plus court."
            steps - 1 -> "Ici, il faut le crayon le plus long."
            else -> "Ici, il faut un crayon ni trop court, ni trop long."
        }
    }

    /** Une histoire en trois images à remettre dans l'ordre. */
    data class Story(val tale: Tale) : Board {
        override val spots get() = tale.steps.size
        override fun wrongSpot(spot: Int) = listOf("Ici, c'est le début de l'histoire.", "Ici, c'est le milieu de l'histoire.", "Ici, c'est la fin de l'histoire.")[spot]
    }

    /**
     * Des lettres ou des mots à remettre dans l'ordre, de gauche à droite. [spelled] : ce sont des lettres, et leur modèle est au-dessus,
     * avec l'image du mot [wordId] s'il en a une ; sinon, ce sont les mots d'une phrase que Léo a dite.
     */
    data class Line(val marks: List<String>, val spelled: Boolean, val wordId: String? = null) : Board {
        override val spots get() = marks.size
        override fun wrongSpot(spot: Int) =
            if (spelled) "Regarde le modèle : ici, c'est la lettre ${nameOf(marks[spot])}." else "Dis la phrase avec moi : ${marks.take(spot + 1).joinToString(" ").removeSuffix(".")}."
    }

    /** Un morceau de la bande numérique, où manquent les nombres des rangs [missing]. */
    data class Strip(val values: List<Int>, val missing: List<Int>) : Board {
        override val spots get() = missing.size
        override fun wrongSpot(spot: Int) = "Compte avec moi : ${values.take(missing[spot] + 1).joinToString(", ") { numberWord(it) }}."
    }
}

/** Ce qui part quand chaque siège a son voyageur. [asked], ce que Léo demande ; [ready], ce qui peut partir ; [others], un mot gentil pour ceux qui restent sur le quai. */
enum class Ride(val asked: String, val ready: String, val others: String) {
    TRAIN("Le train va partir ! Mets un voyageur sur chaque siège.", "le train peut partir !", "Les autres prendront le prochain train."),
    BUS("Le bus va partir ! Mets un voyageur sur chaque siège.", "le bus peut partir !", "Les autres prendront le prochain bus."),
    BOAT("Le bateau va partir ! Mets un voyageur sur chaque siège.", "le bateau peut partir !", "Les autres prendront le prochain bateau."),
    CAROUSEL("Le manège va tourner ! Mets un voyageur sur chaque siège.", "le manège peut tourner !", "Les autres feront le prochain tour."),
}

/** Poubelles de tri, de la même couleur partout en France. */
enum class Bin(override val inside: String, override val holds: String) : Home {
    YELLOW("dans la poubelle jaune", "les emballages et le papier"),
    GREEN("dans la poubelle verte", "le verre"),
    BROWN("dans la poubelle marron", "les restes de repas"),
}

/** Où l'on range. [inside] : « dans le pré » ; [holds] : « les animaux ». */
sealed interface Home {
    val inside: String
    val holds: String

    /** Une boîte peinte, pour les formes de sa couleur. */
    data class PaintedBox(val hue: Hue) : Home {
        override val inside get() = "dans la boîte ${hue.feminine}"
        override val holds get() = "les formes ${hue.feminine}s"
    }

    /** Une boîte marquée d'une forme, quelle que soit la couleur de ce qu'on y met. */
    data class FormBox(val form: Form) : Home {
        override val inside get() = "dans cette boîte"
        override val holds get() = "les ${form.spoken}s"
    }
}

/** Chaque famille a son endroit, que l'enfant reconnaît sans rien lire. */
enum class FamilyHome(override val inside: String, override val holds: String) : Home {
    MEADOW("dans le pré", "les animaux"),
    BASKET("dans le panier", "les fruits"),
    WARDROBE("dans l'armoire", "les vêtements"),
    GARAGE("dans le garage", "les véhicules"),
}

/** Les parties de Léo que l'enfant montre du doigt. [yours] : ce qu'il montre ensuite sur lui-même. */
enum class LeoPart(val spoken: String, val yours: String?) {
    EARS("mes oreilles", "tes oreilles"),
    EYES("mes yeux", "tes yeux"),
    NOSE("mon nez", "ton nez"),
    MOUTH("ma bouche", "ta bouche"),
    CHEEKS("mes joues", "tes joues"),
    BELLY("mon ventre", "ton ventre"),
    PAWS("mes pattes", null),
    ;

    private val isPlural: Boolean get() = spoken.startsWith("mes ")

    /** « Ce sont mes oreilles », « C'est mon nez ». */
    val shown: String get() = "${if (isPlural) "Ce sont" else "C'est"} $spoken"

    /** « Où sont mes oreilles ? » */
    val asked: String get() = "Où ${if (isPlural) "sont" else "est"} $spoken ?"
}

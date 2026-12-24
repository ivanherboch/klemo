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

    /** Ce que Léo dit d'une place où la pièce n'allait pas. */
    fun wrongSpot(spot: Int): String = ""

    /** Une planche à encastrement : un trou par forme. */
    data class Holes(val forms: List<Form>) : Board {
        override val spots get() = forms.size
        override fun wrongSpot(spot: Int) = "Ce trou, c'est un ${forms[spot].spoken}."
    }

    /** Une image à fabriquer, avec son modèle : une place par pièce, déjà dessinée en creux. */
    data class Picture(val model: Face.Assembly) : Board {
        override val spots get() = model.model.pieces
    }

    /** Deux endroits où ranger. */
    data class Sorting(val homes: List<Home>) : Board {
        override val spots get() = homes.size
        override val isShared get() = true
        override fun wrongSpot(spot: Int) = "${homes[spot].inside.capitalized()}, on range ${homes[spot].holds}."
    }

    /** Un wagon et ses sièges : un voyageur sur chacun. */
    data class Wagon(val seats: Int) : Board {
        override val spots get() = seats
        override val goesOnItsOwn get() = true
    }

    /** Un collier à recopier, perle après perle. */
    data class Thread(val model: List<Hue>) : Board {
        override val spots get() = model.size
        override val goesOnItsOwn get() = true
        override fun wrongSpot(spot: Int) = "Regarde le modèle. Maintenant, c'est une perle ${model[spot].feminine}."
    }

    /** La table : dessus, dessous, à côté. */
    data class Table(val places: List<Place>) : Board {
        override val spots get() = places.size
        override fun wrongSpot(spot: Int) = "Là, elle est ${places[spot].spoken}."
    }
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

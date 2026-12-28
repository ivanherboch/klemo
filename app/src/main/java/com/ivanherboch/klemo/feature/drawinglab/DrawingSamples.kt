package com.ivanherboch.klemo.feature.drawinglab

import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Bar
import com.ivanherboch.klemo.content.Bin
import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Cell
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FamilyHome
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Heading
import com.ivanherboch.klemo.content.Home
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Landscape
import com.ivanherboch.klemo.content.LongThing
import com.ivanherboch.klemo.content.Model
import com.ivanherboch.klemo.content.Piece
import com.ivanherboch.klemo.content.Place
import com.ivanherboch.klemo.content.Ride
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.Sketch
import com.ivanherboch.klemo.content.Spread
import com.ivanherboch.klemo.content.Tale
import com.ivanherboch.klemo.ui.images

// Les cartes et les plateaux que le jeu compose à chaque partie : un exemple de chaque sorte suffit pour les juger.

/** Une carte composée. [files] : ses images qu'on ne juge nulle part ailleurs. */
internal class SampleCard(val id: String, val name: String, val face: Face, val files: List<Int> = emptyList())

internal data class SampleBoard(val id: String, val name: String, val game: Exercise.Arrange, val files: List<Int> = emptyList())

private fun hues(count: Int) = List(count) { Hue.entries[it % Hue.entries.size] }

private fun beads(vararg hues: Hue, missing: Int = -1) = Face.Necklace(hues.map { Face.Figure(Form.DISC, it) }, missing)

private val CARTON = listOf(R.drawable.dessin_carton_open, R.drawable.dessin_carton_front)
private val CUP = listOf(R.drawable.dessin_cup)
private val FRUITS = listOf(Countable.APPLE, Countable.PEAR, Countable.BANANA)

internal val SAMPLE_CARDS: List<SampleCard> =
    Form.entries.map { SampleCard("forme_${it.name.lowercase()}", "un ${it.spoken}", Face.Figure(it, Hue.entries[it.ordinal])) } +
        Model.entries.map { SampleCard("modele_${it.name.lowercase()}", it.spoken, Face.Assembly(it, hues(it.pieces))) } +
        LongThing.entries.map { SampleCard("longueur_${it.name.lowercase()}", it.named(longest = true).substringBefore(" l"), Face.Pencil(1f, Hue.BLUE, it), Hue.entries.flatMap(it::images).distinct()) } +
        listOf(
            SampleCard("nombre_de", "un dé", Face.Dice(listOf(5))),
            SampleCard("nombre_deux_des", "deux dés", Face.Dice(listOf(3, 2))),
            SampleCard("nombre_billes", "cinq billes", Face.Group(5, Countable.MARBLE, Spread.LOOSE)),
            SampleCard("nombre_pommes", "quatre pommes", Face.Group(4, Countable.APPLE)),
            SampleCard("nombre_bande", "la bande des nombres", Face.NumberStrip(listOf(3, 4, 5, 6), missing = 2)),
            SampleCard("nombre_file", "la file jusqu'au drapeau", Face.Queue(listOf("chien", "lapin", "vache"))),
            SampleCard("nombre_piste", "la piste", Face.Track(10, 4, to = 6)),
            SampleCard("nombre_rang", "le quatrième jeton", Face.Ranked(10, 4)),
            SampleCard("nombre_dizaines", "deux dizaines et trois unités", Face.Tens(2, 3)),
            SampleCard("nombre_partage", "le partage", Face.Shares(Countable.APPLE, listOf(2, 2, 2))),
            SampleCard("nombre_boite", "des pommes et une boîte fermée", Face.HiddenBox(Countable.APPLE, 3), listOf(R.drawable.dessin_carton_closed)),
            SampleCard("nombre_boite_ouverte", "la boîte ouverte", Face.HiddenBox(Countable.APPLE, 3, inside = 5), CARTON),
            SampleCard("nombre_gobelet", "des billes et un gobelet", Face.HiddenBox(Countable.MARBLE, 2, cup = true), CUP),
            SampleCard("nombre_barres", "un problème en barres", Face.Bars(listOf(listOf(Bar(9)), listOf(Bar(5), Bar(4, "?"))))),
            SampleCard("mesure_euros", "des pièces et des billets", Face.Euros(listOf(20, 10, 5, 2, 1))),
            SampleCard("mesure_regle", "la règle", Face.Ruler(7)),
            SampleCard("mesure_balance", "la balance", Face.Balance("pomme", "bille", heavyOnLeft = true)),
            SampleCard("mesure_crayons", "trois crayons à comparer", Face.PencilRow(listOf(Face.Pencil(0.4f, Hue.RED), Face.Pencil(0.7f, Hue.BLUE), Face.Pencil(1f, Hue.GREEN)))),
            SampleCard("suite_collier", "le collier à finir", beads(Hue.RED, Hue.BLUE, Hue.RED, Hue.BLUE, Hue.RED, Hue.BLUE, missing = 5)),
            SampleCard("suite_tableau", "le tableau", Face.Table(listOf(Form.DISC, Form.SQUARE, Form.TRIANGLE), listOf(Hue.RED, Hue.BLUE, Hue.YELLOW), row = 1, column = 2)),
            SampleCard("suite_graphique", "le graphique", Face.Chart(FRUITS, listOf(4, 2, 6), bars = true)),
            SampleCard("suite_compte", "le tableau de fruits", Face.Chart(FRUITS, listOf(4, 2, 6), bars = false)),
            SampleCard("suite_points", "des points alignés", Face.Dots(areAligned = true, turn = 30)),
            SampleCard("chemin_plateau", "le pion et sa maison", Face.Board(Cell(0, 0), Cell(1, 1)), listOf(R.drawable.dessin_little_house)),
            SampleCard("chemin_fleches", "les flèches", Face.Arrows(listOf(Heading.RIGHT, Heading.DOWN))),
            SampleCard("temps_horloge", "dix heures", Face.Clock(10)),
            SampleCard("temps_page", "la page du jour", Face.DatePage("lundi", 0)),
            SampleCard("temps_mois", "le mois de décembre", Face.MonthGrid("décembre", 31, 0, 25)),
            SampleCard("temps_frise", "la frise", Face.Timeline(listOf(Face.Photo("papi"), Face.Photo("papa"), null))),
            SampleCard("image_cadre", "un tableau encadré", Face.Framed(Face.Land(Landscape.SEA))),
            SampleCard("mots_place", "la place du son", Face.SoundPlace(3, 1)),
        )

private fun game(board: Board, pieces: List<Piece>) = Exercise.Arrange("dessin", Skill.CATEGORY, board, pieces, "", "")

private fun photo(word: String, vararg spots: Int) = Piece(Face.Photo(word), spots.toSet())

private fun drawn(sketch: Sketch, spot: Int) = Piece(Face.Drawing(sketch), setOf(spot))

private fun sorted(vararg homes: Home, pieces: List<Piece>) = game(Board.Sorting(homes.toList()), pieces)

private fun around(vararg places: Place) = game(Board.Around(places.toList()), listOf(Piece(Face.Ball, setOf(0))))

private fun thread(model: List<Hue>) = game(Board.Thread(model), model.mapIndexed { spot, hue -> Piece(Face.Figure(Form.DISC, hue), setOf(spot)) })

private fun built(model: Model) = Face.Assembly(model, hues(model.pieces)).let { whole -> game(Board.Picture(whole), List(model.pieces) { Piece(Face.Part(whole, it), setOf(it)) }) }

private val TRAVELLERS = listOf("chien", "chat", "lapin")

internal val SAMPLE_BOARDS: List<SampleBoard> = listOf(
    SampleBoard("jouet_formes", "les trous des formes", game(Board.Holes(Form.entries), Form.entries.mapIndexed { spot, form -> Piece(Face.Figure(form, Hue.entries[spot]), setOf(spot)) })),
    SampleBoard("jouet_image", "l'image à fabriquer", built(Model.ROCKET)),
    SampleBoard(
        "jouet_pre_garage", "le pré et le garage",
        sorted(FamilyHome.MEADOW, FamilyHome.GARAGE, pieces = listOf(photo("vache", 0), photo("mouton", 0), photo("voiture", 1), photo("camion", 1))),
        listOf(R.drawable.dessin_fence, R.drawable.dessin_garage),
    ),
    SampleBoard(
        "jouet_panier_armoire", "le panier et l'armoire",
        sorted(FamilyHome.BASKET, FamilyHome.WARDROBE, pieces = listOf(photo("pomme", 0), photo("banane", 0), photo("robe", 1), photo("pull", 1))),
        listOf(R.drawable.dessin_basket_back, R.drawable.dessin_basket_front, R.drawable.dessin_wardrobe_back, R.drawable.dessin_wardrobe_front),
    ),
    SampleBoard(
        "jouet_poubelles", "les trois poubelles",
        sorted(Bin.YELLOW, Bin.GREEN, Bin.BROWN, pieces = listOf(drawn(Sketch.PLASTIC_BOTTLE, 0), drawn(Sketch.JAR, 1), drawn(Sketch.PEEL, 2))),
        listOf(
            R.drawable.dessin_bin_yellow_back, R.drawable.dessin_bin_yellow_front, R.drawable.dessin_bin_green_back, R.drawable.dessin_bin_green_front,
            R.drawable.dessin_bin_brown_back, R.drawable.dessin_bin_brown_front,
        ),
    ),
    SampleBoard(
        "jouet_boites_couleurs", "les boîtes de couleur",
        sorted(Home.PaintedBox(Hue.RED), Home.PaintedBox(Hue.BLUE), pieces = listOf(Piece(Face.Figure(Form.DISC, Hue.RED), setOf(0)), Piece(Face.Figure(Form.SQUARE, Hue.BLUE), setOf(1)))),
    ),
    SampleBoard(
        "jouet_boites_formes", "les boîtes des formes",
        sorted(Home.FormBox(Form.DISC), Home.FormBox(Form.TRIANGLE), pieces = listOf(Piece(Face.Figure(Form.DISC, Hue.GREEN), setOf(0)), Piece(Face.Figure(Form.TRIANGLE, Hue.YELLOW), setOf(1)))),
    ),
) + listOf(Ride.TRAIN to "le train", Ride.BUS to "le bus", Ride.BOAT to "le bateau", Ride.CAROUSEL to "le manège").map { (ride, name) ->
    SampleBoard("jouet_${ride.name.lowercase()}", name, game(Board.Wagon(3, ride), TRAVELLERS.map { photo(it, 0, 1, 2) }))
} + listOf(
    SampleBoard("jouet_collier", "le collier à recopier", thread(listOf(Hue.RED, Hue.BLUE, Hue.RED, Hue.BLUE))),
    SampleBoard("jouet_table", "autour de la table", around(Place.ON, Place.UNDER, Place.BESIDE), listOf(R.drawable.dessin_table_alone)),
    SampleBoard("jouet_carton", "autour du carton", around(Place.IN, Place.IN_FRONT, Place.BEHIND), CARTON),
    SampleBoard("jouet_plat", "le plat de Léo", game(Board.Plate(Countable.PEAR, 3), List(5) { photo("poire", 0, 1, 2, 3, 4) })),
    SampleBoard("jouet_gobelet", "le gobelet et les billes", game(Board.Cup(Countable.MARBLE, 2, 4), List(4) { photo("bille", 0, 1) }), CUP),
    SampleBoard("jouet_partage", "le goûter à partager", game(Board.Share(listOf("lapin", "poule"), Countable.APPLE, 2), List(4) { photo("pomme", 0, 1) })),
    SampleBoard("jouet_rangs", "le train à compter", game(Board.Ranks(4), listOf(photo("lapin", 1)))),
    SampleBoard("jouet_escalier", "l'escalier de crayons", game(Board.Stairs(4), List(4) { Piece(Face.Pencil(0.4f + 0.2f * it, Hue.entries[it]), setOf(it)) })),
    SampleBoard("jouet_histoire", "l'histoire en images", game(Board.Story(Tale.APPLE), List(3) { Piece(Face.Step(Tale.APPLE, it), setOf(it)) })),
    SampleBoard("jouet_nombres", "les nombres tombés", game(Board.Strip(listOf(4, 5, 6, 7, 8), listOf(2)), listOf(Piece(Face.Digit(6), setOf(0))))),
    SampleBoard("jouet_lettres", "le mot à écrire", game(Board.Line(listOf("L", "U", "N", "E"), spelled = true, wordId = "lune"), "LUNE".mapIndexed { spot, letter -> Piece(Face.Label("$letter"), setOf(spot)) })),
)

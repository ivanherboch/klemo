package com.ivanherboch.klemo.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Bin
import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FamilyHome
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Home
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Place
import com.ivanherboch.klemo.content.Ride
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import kotlin.math.PI
import kotlin.math.sin

// Les plateaux des jeux de mains : la planche à encastrement, le modèle à refaire, les caisses, le train, le collier, la table et la boîte,
// les assiettes, l'escalier de crayons, l'histoire en images, la bande des nombres, et les cases où l'on range des lettres ou des mots.

private val Ink = Color(0xFF22304F)
private val Waiting = Color(0xFF8A98BC)
private val Shadowed = Color(0xFFC3D0E8)

/** Un creux dans une planche : l'ombre tombe du bord haut. */
private fun DrawScope.hollow(path: Path, floor: Color, depth: Float) = clipPath(path) {
    drawPath(path, floor.deep(0.42f))
    translate(top = depth) { drawPath(path, floor) }
}

/**
 * Où sont les places d'un plateau, dans un rectangle de largeur 1 et de hauteur [height].
 * [spots] : là où l'on pose ; plusieurs pièces peuvent se partager une caisse, voir [landing].
 */
internal class BoardPlan(private val board: Board) {
    val height: Float = when (board) {
        is Board.Holes -> if (board.spots == 2) 0.56f else 0.94f
        is Board.Picture -> 1f
        is Board.Sorting -> HOME_HEIGHT * homeScale(board.spots)
        is Board.Wagon, is Board.Ranks -> 0.58f
        is Board.Thread -> if (board.begun == 0) 0.56f else 0.32f
        is Board.Around -> 0.98f
        is Board.Plate -> 0.6f
        is Board.Cup -> 0.6f
        is Board.Share -> 0.78f
        is Board.Stairs -> 0.86f
        is Board.Story -> 0.44f
        is Board.Strip -> 0.32f
        is Board.Line -> if (board.spelled) 0.6f else if (board.spots <= 3) 0.32f else 0.5f
    }

    val spots: List<Rect> = when (board) {
        is Board.Holes -> when (board.spots) {
            2 -> listOf(0.27f to 0.28f, 0.73f to 0.28f)
            3 -> listOf(0.27f to 0.25f, 0.73f to 0.25f, 0.5f to 0.68f)
            else -> listOf(0.27f to 0.25f, 0.73f to 0.25f, 0.27f to 0.69f, 0.73f to 0.69f)
        }.map { (x, y) -> square(x, y, 0.44f) }
        is Board.Picture -> partsOf(board.model.model).map { it.box }
        is Board.Sorting -> (HOME_WIDTH * homeScale(board.spots)).let { width -> List(board.spots) { Rect(it * (width + 0.02f), 0f, it * (width + 0.02f) + width, height) } }
        is Board.Wagon, is Board.Ranks -> seat().let { size -> List(board.spots) { square(0.05f + size * (it + 0.5f) + (0.68f - size * board.spots) / 2f, 0.43f - size / 2f, size) } }
        is Board.Thread -> beads(board).drop(board.begun)
        // Là où est la balle sur les cartes toutes faites : même table, même boîte.
        is Board.Around -> board.places.map { place ->
            when (place) {
                Place.ON -> square(0.391f, 0.3f, 0.25f)
                Place.UNDER -> square(0.391f, 0.65f, 0.25f)
                Place.IN -> square(0.476f, 0.425f, 0.25f)
                Place.IN_FRONT -> square(0.381f, 0.745f, 0.25f)
                Place.BEHIND -> square(0.808f, 0.365f, 0.25f)
                else -> square(0.871f, 0.637f, 0.25f)
            }
        }
        is Board.Plate -> helpings(board.spots)
        is Board.Cup -> List(board.spots) { val (x, y) = UNDER_THE_CUP[it]; square(CUP_HIDES + x, y, 0.14f) }
        is Board.Share -> List(board.spots) { Rect(it * 0.51f, 0f, it * 0.51f + 0.49f, height) }
        is Board.Stairs -> minOf(0.2f, 0.92f / board.steps).let { width -> List(board.steps) { Rect(Offset(0.5f + (it - board.steps / 2f) * width, 0.05f), Size(width, 0.66f)) } }
        is Board.Story -> List(board.spots) { square(0.17f + it * 0.33f, 0.16f, 0.3f) }
        is Board.Strip -> board.missing.map { cell(board, it) }
        is Board.Line -> if (board.spelled) letterCells(board.spots) else wordCells(board.spots)
    }

    /** Toutes les perles du collier, celles qui y sont déjà comprises. */
    fun beads(board: Board.Thread): List<Rect> = minOf(0.2f, 0.94f / board.model.size).let { bead ->
        List(board.model.size) { square(0.5f + (it - (board.model.size - 1) / 2f) * bead, if (board.begun == 0) 0.41f else 0.145f, bead) }
    }

    /** La case numéro [index] de la bande des nombres. */
    fun cell(board: Board.Strip, index: Int): Rect = minOf(0.2f, 0.93f / board.values.size).let { step ->
        Rect(Offset(0.5f + (index - board.values.size / 2f) * step + 0.006f, 0.05f), Size(step - 0.012f, 0.19f))
    }

    /** Une case par lettre, sous le modèle. */
    private fun letterCells(count: Int): List<Rect> = minOf(0.2f, 0.93f / count).let { step -> List(count) { Rect(Offset(0.5f + (it - count / 2f) * step + 0.006f, 0.33f), Size(step - 0.012f, 0.2f)) } }

    /** Une case par mot : trois sur une ligne, puis on continue dessous, comme dans un livre. */
    private fun wordCells(count: Int): List<Rect> {
        val columns = if (count == 4) 2 else minOf(count, 3)
        val width = 0.93f / columns
        return List(count) { Rect(Offset(0.035f + it % columns * width + 0.008f, 0.055f + it / columns * 0.2f), Size(width - 0.016f, 0.18f)) }
    }

    /** Les places d'un plat : une rangée jusqu'à trois, deux ensuite. */
    private fun helpings(count: Int): List<Rect> {
        // Des rangées de cinq au plus, comme les doigts d'une main : elles se comptent mieux.
        val columns = if (count <= 3) count else minOf(5, (count + 1) / 2)
        val rows = (count + columns - 1) / columns
        val size = minOf(0.3f, 0.86f / columns, 0.46f / rows)
        return List(count) { square(0.5f + (it % columns - (columns - 1) / 2f) * size, 0.285f + (it / columns - (rows - 1) / 2f) * size, size * 0.96f) }
    }

    /** Où s'arrête une pièce posée sur [spot], quand [before] autres y sont déjà. */
    fun landing(spot: Int, before: Int): Rect = when (board) {
        is Board.Sorting -> {
            val scale = homeScale(board.spots)
            // Le garage n'a rien devant lui : on y pose les objets par terre, et le troisième sous le toit.
            val (x, y) = (if (board.homes[spot] == FamilyHome.GARAGE) listOf(0.125f to 0.535f, 0.365f to 0.535f, 0.245f to 0.295f) else listOf(0.125f to 0.43f, 0.365f to 0.43f, 0.245f to 0.23f))[before % 3]
            square(spots[spot].left + x * scale, y * scale, 0.215f * scale)
        }
        // Comme sur un dé, pour que l'œil voie d'un coup que les deux parts sont pareilles.
        is Board.Share -> {
            val (x, y) = SERVED.getValue(board.each)[before % board.each]
            square(spots[spot].left + PLATE_X + x, PLATE_Y + y, if (board.each <= 2) 0.17f else 0.135f)
        }
        else -> spots[spot]
    }

    private fun seat() = minOf(0.24f, 0.68f / board.spots)
    private fun square(x: Float, y: Float, size: Float) = Rect(Offset(x, y), size / 2f)
}

private const val PLATE_X = 0.245f
private const val PLATE_Y = 0.52f

/** Où se posent les choses partagées, autour du milieu d'une assiette. */
private val SERVED: Map<Int, List<Pair<Float, Float>>> = run {
    val corners = listOf(-0.075f to -0.075f, 0.075f to 0.075f, 0.075f to -0.075f, -0.075f to 0.075f)
    mapOf(
        1 to listOf(0f to 0f), 2 to listOf(-0.088f to 0f, 0.088f to 0f), 3 to listOf(-0.072f to 0.06f, 0.072f to 0.06f, 0f to -0.075f), 4 to corners,
        5 to listOf(-0.085f to -0.085f, 0.085f to 0.085f, 0.085f to -0.085f, -0.085f to 0.085f, 0f to 0f),
    )
}

/** Trois endroits où ranger tiennent dans la largeur de deux. */
private fun homeScale(homes: Int): Float = if (homes == 2) 1f else (0.98f - 0.02f * (homes - 2)) / homes / HOME_WIDTH

/** Ce qui est derrière les pièces. [next] : la place qui attend une perle. */
@Composable
internal fun BoardBack(ex: Exercise.Arrange, plan: BoardPlan, next: Int?, modifier: Modifier) {
    when (val board = ex.board) {
        is Board.Strip -> StripBoard(board, plan, modifier)
        is Board.Share -> ShareBoard(board, plan, modifier)
        is Board.Line -> LineBoard(board, plan, modifier)
        else -> DrawnBack(board, plan, next, modifier)
    }
}

@Composable
private fun DrawnBack(board: Board, plan: BoardPlan, next: Int?, modifier: Modifier) = Canvas(modifier) {
    val sheet = Square(this, size.width, Offset.Zero)
    when (board) {
        is Board.Holes -> sheet.plank(plan) { board.forms.forEachIndexed { index, form -> hole(form, plan.spots[index]) } }
        is Board.Picture -> sheet.pattern(board)
        is Board.Sorting -> board.homes.forEachIndexed { index, home -> sheet.home(plan, index).homeBack(home) }
        is Board.Wagon, is Board.Ranks -> sheet.seats(plan, (board as? Board.Wagon)?.ride ?: Ride.TRAIN)
        is Board.Thread -> sheet.strings(board, plan, next)
        is Board.Around -> sheet.around(board, plan)
        is Board.Plate -> sheet.dish(plan)
        is Board.Cup -> sheet.mat(plan)
        is Board.Stairs -> sheet.stairs(plan)
        is Board.Story -> sheet.frames(plan)
        is Board.Share, is Board.Strip, is Board.Line -> Unit
    }
}

/** La feuille d'un des endroits où l'on range, à son échelle. */
private fun Square.home(plan: BoardPlan, index: Int) = Square(scope, side * homeScale(plan.spots.size), at(plan.spots[index].left, 0f))

/** Ce qui passe devant les pièces posées : le bord d'un panier, une barrière, le flanc du wagon. [filled] : les places déjà prises ; [done] : le jeu est fini, le gobelet se pose. */
@Composable
internal fun BoardFront(ex: Exercise.Arrange, plan: BoardPlan, filled: Collection<Int>, done: Boolean, modifier: Modifier) = Box(modifier) {
    if (ex.board is Board.Ranks || (ex.board as? Board.Wagon)?.ride == Ride.TRAIN) TrainSteam(x = 0.939f, y = 0.365f, Modifier.fillMaxSize())
    if (ex.board is Board.Cup) CupOverThings(covers = done, Modifier.fillMaxSize())
    Canvas(Modifier.fillMaxSize()) { boardFront(ex, plan, filled) }
}

private fun DrawScope.boardFront(ex: Exercise.Arrange, plan: BoardPlan, filled: Collection<Int>) {
    val sheet = Square(this, size.width, Offset.Zero)
    when (val board = ex.board) {
        is Board.Sorting -> board.homes.forEachIndexed { index, home -> sheet.home(plan, index).homeFront(home) }
        is Board.Wagon -> sheet.vehicle(board.ride)
        is Board.Ranks -> sheet.train()
        is Board.Around -> if (Place.IN in board.places) {
            // Une balle posée derrière la boîte est cachée par elle tout entière.
            val behind = board.places.indexOf(Place.BEHIND) in filled
            sheet.picture(if (behind) R.drawable.dessin_carton_open else R.drawable.dessin_carton_front)
            plan.spots[board.places.indexOf(Place.IN_FRONT)].let { sheet.ghost(Waiting, it.center, it.width * 0.44f, 0.01f) }
        }
        else -> Unit
    }
}

/** Un plateau fini, chaque pièce à sa place, tel qu'on le voit quand le jeu est réussi. */
@Composable
internal fun FinishedBoard(ex: Exercise.Arrange, modifier: Modifier = Modifier) = FitInside(modifier) {
    val plan = remember(ex) { BoardPlan(ex.board) }
    val placed = remember(ex) {
        ex.pieces.indices.take(ex.goal).fold(emptyMap<Int, Int>()) { placed, piece -> placed + (piece to ex.pieces[piece].fits.first { ex.isFree(it, placed) && ex.accepts(piece, it, placed) }) }
    }
    Box(Modifier.size(FINISHED, FINISHED * plan.height)) {
        BoardBack(ex, plan, next = null, Modifier.fillMaxSize())
        for ((piece, spot) in placed) {
            val at = plan.landing(spot, before = placed.count { it.key < piece && it.value == spot })
            Box(Modifier.offset(FINISHED * at.left, FINISHED * at.top).size(FINISHED * at.width, FINISHED * at.height)) { PieceArt(ex, piece, Modifier.fillMaxSize()) }
        }
        BoardFront(ex, plan, placed.values, done = true, Modifier.fillMaxSize())
    }
}

/** La largeur d'un plateau sur un téléphone. */
private val FINISHED = 340.dp

/** Une pièce à prendre : une photo ou une image est collée sur un carré de bois peint en blanc, sauf ce qui se donne et se partage, posé sur du blanc. */
@Composable
internal fun PieceArt(ex: Exercise.Arrange, piece: Int, modifier: Modifier) {
    val face = ex.pieces[piece].face
    when {
        ex.board is Board.Thread && face is Face.Figure -> Canvas(modifier) { marble(face.color.color, center, size.minDimension * 0.45f) }
        face is Face.Photo && (ex.board is Board.Plate || ex.board is Board.Share || ex.board is Board.Cup) -> FaceArt(face, modifier.clip(RoundedCornerShape(30)))
        face is Face.Digit || face is Face.Letter || face is Face.Written -> Box(modifier.padding(1.dp).numberTile(12.dp).padding(6.dp)) { FaceArt(face, Modifier.fillMaxSize()) }
        face is Face.Photo || face is Face.Step || face is Face.Drawing -> Box(modifier.padding(2.dp).card(shape = RoundedCornerShape(26), depth = 4.dp).padding(6.dp)) { FaceArt(face, Modifier.fillMaxSize()) }
        else -> FaceArt(face, modifier)
    }
}

// ---- Planche et modèle ----

private inline fun Square.plank(plan: BoardPlan, holes: Square.() -> Unit) {
    block(WoodLight, 0f, 0f, 1f, plan.height - 0.03f, corner = 0.07f, thick = 0.03f, shadow = true)
    // Les veines du bois.
    for ((y, sag) in listOf(0.09f to 0.03f, 0.31f to -0.02f, 0.52f to 0.03f, 0.74f to -0.03f)) {
        if (y < plan.height - 0.1f) curve(Wood, 0.04f to y, 0.5f to y + sag * 2f, 0.96f to y, 0.006f, alpha = 0.45f)
    }
    holes()
}

private fun Square.hole(form: Form, spot: Rect) {
    val outline = Square(scope, spot.width * side, at(spot.left, spot.top)).formOutline(form)
    scope.hollow(outline, WoodLight.deep(0.26f), 0.022f * side)
}

/** L'image à refaire, en creux ; le modèle en couleurs est dans le coin. */
private fun Square.pattern(board: Board.Picture) {
    val model = board.model
    block(Color.White, 0f, 0f, 1f, 0.97f, corner = 0.07f, thick = 0.025f, shadow = true)
    partsOf(model.model).forEachIndexed { index, part ->
        if (board.plain) {
            // Un trait de la même couleur comble l'espace entre les pièces : il ne reste qu'une seule ombre.
            val outline = part.outline(this)
            scope.drawPath(outline, Shadowed)
            scope.drawPath(outline, Shadowed, style = Stroke(0.03f * side, join = StrokeJoin.Round))
        } else {
            scope.hollow(part.outline(this), if (index % 2 == 0) Color(0xFFD5DEF0) else Color(0xFFC3D0E8), 0.012f * side)
        }
    }
    block(KlemoVowelBg, 0.03f, 0.03f, 0.235f, 0.235f, corner = 0.05f, thick = 0.012f)
    Square(scope, 0.2f * side, at(0.047f, 0.047f)).assembly(model)
}

// ---- Où l'on range ----

private const val HOME_WIDTH = 0.49f
private const val HOME_HEIGHT = 0.76f

/** Le côté des images d'un rangement : elles dépassent sa tuile à gauche et à droite. */
private const val HOME_PICTURE = 0.73f

private fun Square.homePicture(@DrawableRes res: Int) = picture(res, (HOME_WIDTH - HOME_PICTURE) / 2f, 0f, HOME_PICTURE)

private fun Square.homeBack(home: Home) {
    val path = Path().apply { addRoundRect(RoundRect(Rect(at(0f, 0f), Size(HOME_WIDTH * side, (HOME_HEIGHT - 0.03f) * side)), CornerRadius(0.06f * side))) }
    val paper = when (home) {
        FamilyHome.MEADOW -> SkyDay
        FamilyHome.GARAGE -> Color(0xFFDCE3EE)
        FamilyHome.WARDROBE -> Color(0xFFF6E3D3)
        FamilyHome.BASKET -> Color(0xFFFFF1CF)
        is Home.PaintedBox, is Home.FormBox, is Bin -> Color.White
    }
    scope.piece(path, paper, 0.02f * side)
    scope.clipPath(path) {
        when (home) {
            FamilyHome.MEADOW -> {
                sun(0.41f, 0.09f, 0.04f)
                cloud(0.13f, 0.1f, 0.5f)
                oval(Grass.lit(0.2f), 0.36f, 0.62f, 0.8f, 0.7f)
                oval(Grass, 0.12f, 0.7f, 0.9f, 0.72f)
            }
            FamilyHome.GARAGE -> homePicture(R.drawable.dessin_garage)
            FamilyHome.WARDROBE -> homePicture(R.drawable.dessin_wardrobe_back)
            FamilyHome.BASKET -> homePicture(R.drawable.dessin_basket_back)
            is Home.PaintedBox -> boxInside(home.hue.color)
            is Home.FormBox -> boxInside(Wood)
            Bin.YELLOW -> homePicture(R.drawable.dessin_bin_yellow_back)
            Bin.GREEN -> homePicture(R.drawable.dessin_bin_green_back)
            Bin.BROWN -> homePicture(R.drawable.dessin_bin_brown_back)
        }
    }
}

private fun Square.homeFront(home: Home) {
    when (home) {
        FamilyHome.MEADOW -> homePicture(R.drawable.dessin_fence)
        FamilyHome.GARAGE -> Unit
        FamilyHome.WARDROBE -> homePicture(R.drawable.dessin_wardrobe_front)
        FamilyHome.BASKET -> homePicture(R.drawable.dessin_basket_front)
        is Home.PaintedBox -> block(home.hue.color, 0.02f, 0.48f, 0.45f, 0.22f, corner = 0.03f, thick = 0.02f)
        is Home.FormBox -> {
            block(Wood, 0.02f, 0.48f, 0.45f, 0.22f, corner = 0.03f, thick = 0.02f)
            // La forme est peinte en blanc : sa couleur ne compte pas.
            scope.drawPath(Square(scope, 0.2f * side, at(0.145f, 0.488f)).formOutline(home.form), Color.White)
        }
        is Bin -> {
            homePicture(
                when (home) {
                    Bin.YELLOW -> R.drawable.dessin_bin_yellow_front
                    Bin.GREEN -> R.drawable.dessin_bin_green_front
                    Bin.BROWN -> R.drawable.dessin_bin_brown_front
                },
            )
            picture(home.emblem, 0.17f, 0.505f, 0.15f)
        }
    }
}

/** Ce qu'on y jette, dessiné sur le bac : la couleur seule ne suffit pas. */
@get:DrawableRes
private val Bin.emblem: Int
    get() = when (this) {
        Bin.YELLOW -> R.drawable.dessin_plastic_bottle
        Bin.GREEN -> R.drawable.dessin_jar
        Bin.BROWN -> R.drawable.dessin_peel
    }

private fun Square.boxInside(color: Color) = polygon(color.deep(0.45f), 0.05f to 0.3f, 0.44f to 0.3f, 0.47f to 0.5f, 0.02f to 0.5f)

// ---- Train ----

private fun Square.seats(plan: BoardPlan, ride: Ride) {
    when (ride) {
        Ride.TRAIN -> line(Color(0xFFB9C2D6), 0f to 0.565f, 1f to 0.565f, 0.016f)
        // Le bus : son toit, et les fenêtres derrière lesquelles on s'assied.
        Ride.BUS -> {
            line(Color(0xFF9AA6BD), 0f to 0.572f, 1f to 0.572f, 0.022f)
            block(Hue.GREEN.color, 0.02f, 0.09f, 0.95f, 0.4f, corner = 0.07f, thick = 0.018f)
            rect(SkyDay, 0.05f, 0.155f, 0.69f, 0.3f, corner = 0.03f)
        }
        Ride.BOAT -> Unit
        // Le toit rayé du manège, et son mât.
        Ride.CAROUSEL -> {
            block(Hue.RED.color, 0.83f, 0.08f, 0.045f, 0.4f, corner = 0.02f, thick = 0.01f)
            for (i in 0..5) rect(if (i % 2 == 0) Hue.RED.color else Color.White, 0.04f + i * 0.155f, 0.02f, 0.155f, 0.085f, corner = 0.02f)
        }
    }
    for (spot in plan.spots) {
        // Un dossier vide se voit bien : c'est lui qu'il faut remplir.
        block(Hue.YELLOW.color, spot.left + spot.width * 0.1f, spot.top + spot.height * 0.02f, spot.width * 0.8f, spot.height * 1.05f, corner = 0.05f, thick = 0.012f)
        rect(Hue.YELLOW.color.deep(0.12f), spot.left + spot.width * 0.2f, spot.top + spot.height * 0.14f, spot.width * 0.6f, spot.height * 0.7f, corner = 0.04f)
    }
}

private fun Square.train() {
    line(Ink, 0.7f to 0.47f, 0.8f to 0.47f, 0.02f)
    block(Hue.RED.color, 0.02f, 0.4f, 0.71f, 0.11f, corner = 0.04f, thick = 0.014f)
    line(Color.White, 0.06f to 0.455f, 0.69f to 0.455f, 0.012f, alpha = 0.8f)
    for (x in listOf(0.11f, 0.27f, 0.48f, 0.64f)) {
        circle(Ink, x, 0.525f, 0.042f)
        circle(Color(0xFFC9D2E4), x, 0.525f, 0.024f)
        circle(SunYellow, x, 0.525f, 0.012f)
    }
    Square(scope, 0.235f * side, at(0.765f, 0.34f)).locomotive()
}

/** Ce qui part : un wagon, un bus, un bateau ou un manège. Le voyageur est assis derrière. */
private fun Square.vehicle(ride: Ride) = when (ride) {
    Ride.TRAIN -> train()
    Ride.BUS -> bus()
    Ride.BOAT -> boat()
    Ride.CAROUSEL -> carousel()
}

/** Le bas du bus, devant les voyageurs : une bande blanche, la porte, un phare. */
private fun Square.bus() {
    block(Hue.GREEN.color, 0.02f, 0.38f, 0.95f, 0.14f, corner = 0.05f, thick = 0.018f)
    block(Color.White, 0.785f, 0.155f, 0.13f, 0.3f, corner = 0.025f, thick = 0f)
    for (x in listOf(0.797f, 0.854f)) rect(SkyDay, x, 0.17f, 0.049f, 0.27f, corner = 0.016f)
    line(Color.White, 0.06f to 0.44f, 0.72f to 0.44f, 0.022f, alpha = 0.9f)
    ball(SunYellow, 0.94f, 0.42f, 0.022f)
    for (x in listOf(0.2f, 0.8f)) wheel(x, 0.52f, 0.062f)
}

/** Une barque à la coque ronde, sur trois petites vagues. */
private fun Square.boat() {
    wedge(Hue.RED.color, 0.01f to 0.4f, 0.97f to 0.33f, 0.8f to 0.55f, 0.12f to 0.55f, corner = 0.06f, thick = 0.018f)
    line(Color.White, 0.06f to 0.425f, 0.89f to 0.385f, 0.02f, alpha = 0.9f)
    for (x in listOf(0.24f, 0.42f, 0.6f)) {
        circle(Color.White, x, 0.485f, 0.026f)
        circle(SkyDay, x, 0.485f, 0.017f)
    }
    // Le fanion, devant.
    line(Wood.deep(0.2f), 0.87f to 0.37f, 0.87f to 0.13f, 0.016f)
    polygon(SunYellow, 0.875f to 0.13f, 0.99f to 0.175f, 0.875f to 0.22f)
    for (i in 0..4) curve(Drops, i * 0.2f to 0.55f, i * 0.2f + 0.1f to 0.6f, i * 0.2f + 0.2f to 0.55f, 0.018f)
}

/** Le plancher rayé d'un manège, et son mât à droite. */
private fun Square.carousel() {
    block(Hue.YELLOW.color, 0.02f, 0.42f, 0.95f, 0.12f, corner = 0.06f, thick = 0.022f)
    for (i in 0..6) ball(if (i % 2 == 0) Hue.RED.color else Color.White, 0.09f + i * 0.135f, 0.48f, 0.026f)
}

private fun Square.wheel(x: Float, y: Float, radius: Float) {
    circle(Ink, x, y, radius)
    circle(Color(0xFFC9D2E4), x, y, radius * 0.56f)
    circle(SunYellow, x, y, radius * 0.28f)
}

// ---- Gobelet ----

/** Au milieu de quoi le gobelet se pose, et où il attend. */
private const val CUP_HIDES = 0.27f
private const val CUP_WAITS = 0.74f

/** Où vont les billes, d'après ce milieu : deux devant, deux derrière. Le gobelet les recouvre toutes. */
private val UNDER_THE_CUP = listOf(-0.07f to 0.43f, 0.07f to 0.43f, -0.07f to 0.29f, 0.07f to 0.29f)

/** Un plateau blanc, comme celui où l'on donne des pommes ; des pointillés y montrent où cacher. */
private fun Square.mat(plan: BoardPlan) {
    dish(plan)
    scope.drawRoundRect(
        Shadowed, at(CUP_HIDES - 0.148f, 0.21f), Size(0.296f * side, 0.305f * side), CornerRadius(0.06f * side),
        style = dashes(0.012f),
    )
}

/** Le gobelet retourné. Quand l'enfant a fini, il passe par-dessus les billes et les couvre : elles sont cachées, pas parties. */
@Composable
private fun CupOverThings(covers: Boolean, modifier: Modifier) {
    val animations = rememberAnimationsEnabled()
    val moved = animateFloatAsState(if (covers) 1f else 0f, if (animations) tween(CUP_MS, delayMillis = CUP_WAIT_MS) else snap(), label = "gobelet")
    Canvas(modifier) {
        val sheet = Square(this, size.width, Offset.Zero)
        val x = CUP_WAITS + (CUP_HIDES - CUP_WAITS) * moved.value
        // Il se lève pour passer au-dessus des billes, puis redescend.
        val lift = sin(moved.value * PI.toFloat()) * 0.2f
        sheet.picture(R.drawable.dessin_cup, x - 0.26f, 0.04f - lift, 0.52f)
    }
}

private const val CUP_MS = 800

/** La dernière bille arrive avant que le gobelet bouge. */
private const val CUP_WAIT_MS = 450

// ---- Collier ----

/** Le modèle au-dessus du fil à remplir ; ou un seul fil, dont le début est déjà enfilé. */
private fun Square.strings(board: Board.Thread, plan: BoardPlan, next: Int?) {
    val beads = plan.beads(board)
    val bead = beads[0].width
    val thread = beads[0].center.y
    if (board.begun == 0) {
        val top = 0.13f
        block(KlemoVowelBg, 0f, 0f, 1f, 0.26f, corner = 0.07f, thick = 0.018f)
        line(Waiting, 0.03f to top, 0.97f to top, 0.014f)
        board.model.forEachIndexed { index, hue -> ball(hue.color, beads[index].center.x, top, bead * 0.45f) }
    } else {
        block(KlemoVowelBg, 0f, 0f, 1f, plan.height - 0.03f, corner = 0.07f, thick = 0.018f)
    }
    line(Waiting, 0.03f to thread, 0.97f to thread, 0.014f)
    for (index in 0 until board.begun) ball(board.model[index].color, beads[index].center.x, thread, bead * 0.45f)
    plan.spots.forEachIndexed { index, spot ->
        circle(Color.White, spot.center.x, spot.center.y, bead * 0.44f)
        val color = if (index == next) KlemoBlue else Waiting
        ghost(color, spot.center, bead * 0.41f, if (index == next) 0.014f else 0.009f)
    }
}

private fun Square.ghost(color: Color, center: Offset, radius: Float, width: Float) = scope.drawCircle(color, radius * side, at(center.x, center.y), style = dashes(width))

/** Le trait pointillé d'une place à prendre. */
private fun Square.dashes(width: Float) = Stroke(width * side, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.03f * side, 0.036f * side)))

// ---- Table et boîte ----

private fun Square.around(board: Board.Around, plan: BoardPlan) {
    block(Color.White, 0f, 0f, 1f, 0.95f, corner = 0.07f, thick = 0.025f, shadow = true)
    fun ghosts(behind: Boolean) = plan.spots.forEachIndexed { index, spot -> if ((board.places[index] == Place.BEHIND) == behind) ghost(Waiting, spot.center, spot.width * 0.44f, 0.01f) }
    ghosts(behind = true)
    picture(if (Place.IN in board.places) R.drawable.dessin_carton_open else R.drawable.dessin_table_alone)
    ghosts(behind = false)
}

// ---- Assiettes ----

/** Un grand plat bleu pâle, blanc au milieu : les photos s'y fondent. */
private fun Square.dish(plan: BoardPlan) {
    block(KlemoVowelBg, 0f, 0f, 1f, plan.height - 0.03f, corner = 0.16f, thick = 0.028f, shadow = true)
    rect(Color.White, 0.04f, 0.035f, 0.92f, plan.height - 0.1f, corner = 0.13f)
}

@Composable
private fun ShareBoard(board: Board.Share, plan: BoardPlan, modifier: Modifier) {
    val guests = board.guests.map { rememberPhoto(checkNotNull(WordCatalog.byId.getValue(it).photo)) }
    Canvas(modifier) {
        val sheet = Square(this, size.width, Offset.Zero)
        guests.forEachIndexed { index, photo ->
            val x = plan.spots[index].left + PLATE_X
            with(sheet) {
                block(Color.White, x - 0.12f, 0.005f, 0.24f, 0.235f, corner = 0.07f, thick = 0.016f)
                val corner = at(x - 0.1f, 0.02f)
                scope.translate(corner.x, corner.y) { with(photo) { draw(Size(0.2f * side, 0.2f * side)) } }
                disc(KlemoVowelBg, x, PLATE_Y, 0.235f, thick = 0.02f, shadow = true)
                circle(Color.White, x, PLATE_Y, 0.198f)
            }
        }
    }
}

// ---- Escalier, histoire et bande des nombres ----

/** Une boîte à crayons : une rainure par crayon, et des barres de plus en plus hautes pour dire dans quel sens on range. */
private fun Square.stairs(plan: BoardPlan) = plank(plan) {
    plan.spots.forEachIndexed { index, spot ->
        val groove = Path().apply { addRoundRect(RoundRect(Rect(at(spot.center.x - spot.width * 0.34f, spot.top), at(spot.center.x + spot.width * 0.34f, spot.bottom + 0.01f)), CornerRadius(0.03f * side))) }
        scope.hollow(groove, WoodLight.deep(0.2f), 0.012f * side)
        val tall = 0.02f + 0.055f * index / (plan.spots.size - 1)
        rect(WoodDark, spot.center.x - 0.02f, 0.81f - tall, 0.04f, tall, corner = 0.01f)
    }
}

/** Trois cadres : un point, deux points, trois points, et le chemin de l'un à l'autre. */
private fun Square.frames(plan: BoardPlan) = plan.spots.forEachIndexed { index, spot ->
    val frame = Path().apply { addRoundRect(RoundRect(Rect(at(spot.left, spot.top), at(spot.right, spot.bottom)), CornerRadius(0.06f * side))) }
    scope.hollow(frame, Shadowed.lit(0.45f), 0.01f * side)
    val y = 0.37f
    for (dot in 0..index) circle(KlemoBlue, spot.center.x + (dot - index / 2f) * 0.045f, y, 0.017f)
    if (index < plan.spots.lastIndex) {
        val middle = spot.center.x + 0.165f
        line(Waiting, middle - 0.035f to y, middle + 0.035f to y, 0.012f)
        line(Waiting, middle + 0.015f to y - 0.02f, middle + 0.035f to y, 0.012f)
        line(Waiting, middle + 0.015f to y + 0.02f, middle + 0.035f to y, 0.012f)
    }
}

/** Des cases creuses où poser des lettres, sous leur modèle, ou des mots. */
@Composable
private fun LineBoard(board: Board.Line, plan: BoardPlan, modifier: Modifier) = BoxWithConstraints(modifier) {
    Canvas(Modifier.fillMaxSize()) {
        with(Square(this, size.width, Offset.Zero)) {
            plank(plan) {
                for (spot in plan.spots) {
                    val hole = Path().apply { addRoundRect(RoundRect(Rect(at(spot.left, spot.top), at(spot.right, spot.bottom)), CornerRadius(0.035f * side))) }
                    scope.hollow(hole, WoodLight.deep(0.24f), 0.012f * side)
                }
            }
        }
    }
    if (!board.spelled) return@BoxWithConstraints
    // Le modèle au-dessus des cases, à côté de l'image du mot s'il en a une.
    val photo = board.wordId
    Box(Modifier.offset(maxWidth * 0.035f, maxWidth * 0.045f).size(maxWidth * 0.93f, maxWidth * 0.25f).clip(RoundedCornerShape(18.dp)).background(Color.White))
    if (photo != null) FaceArt(Face.Photo(photo), Modifier.offset(maxWidth * 0.06f, maxWidth * 0.055f).size(maxWidth * 0.23f))
    val left = if (photo == null) 0.08f else 0.32f
    FittedLetter(board.marks.joinToString(""), LetterStyle.UPPERCASE, Modifier.offset(maxWidth * left, maxWidth * 0.06f).size(maxWidth * (0.94f - left), maxWidth * 0.22f))
}

/** La bande de la classe, où des cases sont vides. */
@Composable
private fun StripBoard(board: Board.Strip, plan: BoardPlan, modifier: Modifier) = BoxWithConstraints(modifier) {
    Canvas(Modifier.fillMaxSize()) {
        with(Square(this, size.width, Offset.Zero)) {
            plank(plan) {
                for (spot in plan.spots) {
                    val hole = Path().apply { addRoundRect(RoundRect(Rect(at(spot.left, spot.top), at(spot.right, spot.bottom)), CornerRadius(0.035f * side))) }
                    scope.hollow(hole, WoodLight.deep(0.24f), 0.012f * side)
                }
            }
        }
    }
    board.values.forEachIndexed { index, value ->
        if (index in board.missing) return@forEachIndexed
        val cell = plan.cell(board, index)
        Box(Modifier.offset(maxWidth * cell.left, maxWidth * cell.top).size(maxWidth * cell.width, maxWidth * cell.height).padding(1.dp).numberTile(12.dp).padding(6.dp)) {
            FittedLetter(value.toString(), LetterStyle.UPPERCASE, Modifier.fillMaxSize())
        }
    }
}

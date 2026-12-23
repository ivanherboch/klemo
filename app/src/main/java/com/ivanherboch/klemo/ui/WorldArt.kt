package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Emotion
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Heading
import com.ivanherboch.klemo.content.Landscape
import com.ivanherboch.klemo.content.Model
import com.ivanherboch.klemo.content.PlantPart
import com.ivanherboch.klemo.content.Tale
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import kotlin.math.ceil
import kotlin.math.sqrt

private val Red = Color(0xFFE4573D)
private val Blue = Color(0xFF2F62D9)
private val Leaf = Color(0xFF2FA36B)
private val Ink = Color(0xFF22304F)
private val Soil = Color(0xFFA9744A)
private val Stone = Color(0xFF8A97AD)

/** Ce qui n'est pas en couleurs dans le dessin d'une plante. */
private val Faint = Color(0xFFDDE2EA)

private fun Square.line(color: Color, from: Pair<Float, Float>, to: Pair<Float, Float>, width: Float) =
    scope.drawLine(color, at(from.first, from.second), at(to.first, to.second), strokeWidth = width * side, cap = StrokeCap.Round)

/** Une courbe de [from] à [to], tirée vers [pull]. */
private fun Square.curve(color: Color, from: Pair<Float, Float>, pull: Pair<Float, Float>, to: Pair<Float, Float>, width: Float) {
    val path = Path().apply {
        at(from.first, from.second).let { moveTo(it.x, it.y) }
        val middle = at(pull.first, pull.second)
        val end = at(to.first, to.second)
        quadraticTo(middle.x, middle.y, end.x, end.y)
    }
    scope.drawPath(path, color, style = Stroke(width * side, cap = StrokeCap.Round))
}

private fun Square.oval(color: Color, x: Float, y: Float, width: Float, height: Float) =
    scope.drawOval(color, at(x - width / 2f, y - height / 2f), Size(width * side, height * side))

// ---- Nombres ----

/** Des objets que l'on voit, et une boîte fermée qui en cache d'autres. */
@Composable
internal fun HiddenBoxArt(face: Face.HiddenBox, modifier: Modifier, paper: Color?) =
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        ThingsArt(face.visible, face.thing, Modifier.weight(1.2f).fillMaxHeight(), paper = paper)
        Canvas(Modifier.weight(1f).fillMaxHeight()) {
            inSquare {
                rect(Wood, 0.12f, 0.36f, 0.76f, 0.5f, corner = 0.04f)
                rect(WoodDark, 0.06f, 0.24f, 0.88f, 0.16f, corner = 0.04f)
                rect(WoodLight, 0.4f, 0.24f, 0.2f, 0.62f, corner = 0f)
            }
        }
    }

/** Une assiette par enfant, côte à côte ou l'une sous l'autre selon la carte. Tout a la même taille : seul le nombre distingue deux parts. */
@Composable
internal fun SharesArt(face: Face.Shares, modifier: Modifier) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val gap = 10.dp
    val upright = maxHeight > maxWidth
    val plate = if (upright) minOf(maxWidth, (maxHeight - gap) / 2) else minOf(maxHeight, (maxWidth - gap) / 2)
    fun perRow(count: Int) = ceil(sqrt(count.toFloat())).toInt()
    val widest = perRow(face.plates.max())
    val plates: @Composable () -> Unit = {
        for (count in face.plates) {
            Box(Modifier.size(plate).clip(CircleShape).background(KlemoVowelBg), contentAlignment = Alignment.Center) {
                if (count > 0) ThingsArt(count, face.thing, Modifier.size(plate * 0.74f * perRow(count) / widest), paper = KlemoVowelBg, perRow = perRow(count))
            }
        }
    }
    if (upright) Column(verticalArrangement = Arrangement.spacedBy(gap)) { plates() } else Row(horizontalArrangement = Arrangement.spacedBy(gap)) { plates() }
}

/** Des animaux en file derrière un drapeau, qui montre où l'on commence à compter. */
@Composable
internal fun QueueArt(face: Face.Queue, modifier: Modifier) {
    val photos = face.wordIds.mapNotNull { WordCatalog.byId[it]?.photo }.map { rememberPhoto(it) }
    Canvas(modifier) {
        val step = minOf(size.width / (photos.size + 0.7f), size.height)
        val left = (size.width - step * (photos.size + 0.7f)) / 2f
        val top = (size.height - step) / 2f
        translate(left, top) {
            inset(0f, 0f, size.width - step, size.height - step) {
                inSquare {
                    line(WoodDark, 0.16f to 0.12f, 0.16f to 0.94f, 0.06f)
                    polygon(Red, 0.2f to 0.14f, 0.62f to 0.29f, 0.2f to 0.44f)
                }
            }
        }
        drawLine(Faint, Offset(left, top + step * 0.97f), Offset(size.width - left, top + step * 0.97f), strokeWidth = step * 0.05f, cap = StrokeCap.Round)
        photos.forEachIndexed { index, photo ->
            translate(left + step * (index + 0.7f), top) { with(photo) { draw(Size(step * 0.94f, step * 0.94f)) } }
        }
    }
}

/** Une piste de cases numérotées et son pion. */
@Composable
internal fun TrackArt(face: Face.Track, modifier: Modifier) = FitInside(modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (cell in face.shown) {
            Box(Modifier.size(width = 52.dp, height = 116.dp)) {
                if (cell == face.at) Canvas(Modifier.size(52.dp).align(Alignment.TopCenter)) { inSquare { pawn(0.5f, 0.5f, 1f) } }
                Box(Modifier.size(52.dp).align(Alignment.BottomCenter).clip(RoundedCornerShape(12.dp)).background(KlemoVowelBg).padding(6.dp)) {
                    FittedLetter(cell.toString(), LetterStyle.UPPERCASE, Modifier.fillMaxSize())
                }
            }
        }
    }
}

/** Un pion de jeu, centré en ([x], [y]). */
private fun Square.pawn(x: Float, y: Float, scale: Float) {
    polygon(Red, x - 0.07f * scale to y - 0.06f * scale, x + 0.07f * scale to y - 0.06f * scale, x + 0.24f * scale to y + 0.4f * scale, x - 0.24f * scale to y + 0.4f * scale)
    circle(Red, x, y - 0.2f * scale, 0.19f * scale)
}

/** Une locomotive et [count] wagons, dont les [filled] premiers sont accrochés ; [marks] : le nombre écrit sur chacun, s'il y en a un. */
@Composable
fun TrainArt(count: Int, filled: Int, marks: List<String>, modifier: Modifier = Modifier) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    // Le nombre de rangées qui donne les plus grands wagons.
    fun wagon(columns: Int) = minOf(maxWidth / columns, maxHeight / ((count + columns) / columns))
    val columns = (1..count + 1).maxBy { wagon(it) }
    val cell = wagon(columns)
    val waiting = LocalKlemo.current.outlineStrong
    Column {
        for (row in (LOCOMOTIVE until count).chunked(columns)) {
            Row {
                for (index in row) Box(Modifier.size(cell).padding(cell * 0.05f), contentAlignment = Alignment.Center) {
                    val here = index < filled
                    Canvas(Modifier.fillMaxSize()) {
                        inSquare {
                            if (index == LOCOMOTIVE) {
                                locomotive()
                            } else if (here) {
                                rect(WAGONS[index % WAGONS.size], 0f, 0.1f, 1f, 0.68f, corner = 0.14f)
                                for (x in listOf(0.26f, 0.74f)) circle(Ink, x, 0.84f, 0.12f)
                            } else {
                                scope.drawRoundRect(
                                    waiting, at(0.03f, 0.13f), Size(0.94f * side, 0.62f * side), CornerRadius(0.14f * side),
                                    style = Stroke(0.03f * side, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.09f * side, 0.07f * side))),
                                )
                            }
                        }
                    }
                    val mark = marks.getOrNull(index)
                    if (here && mark != null) FittedLetter(mark, LetterStyle.UPPERCASE, Modifier.fillMaxSize(0.5f).offset(y = -cell * 0.05f), color = Color.White)
                }
            }
        }
    }
}

private const val LOCOMOTIVE = -1

private fun Square.locomotive() {
    rect(Ink, 0.66f, 0.12f, 0.12f, 0.3f, corner = 0.03f)
    rect(Blue, 0.3f, 0.36f, 0.7f, 0.42f, corner = 0.12f)
    rect(Red, 0f, 0.1f, 0.44f, 0.68f, corner = 0.08f)
    rect(Color.White, 0.09f, 0.2f, 0.25f, 0.22f, corner = 0.05f)
    for (x in listOf(0.2f, 0.52f, 0.8f)) circle(Ink, x, 0.84f, 0.12f)
}

/** Assez foncées pour qu'un nombre blanc s'y lise. */
private val WAGONS = listOf(Red, Blue, Leaf, Color(0xFF8A4FC7))

// ---- Formes et grandeurs ----

/** Chaque pièce a sa couleur, dans l'ordre de [Face.Assembly.colors]. */
internal fun Square.assembly(face: Face.Assembly) {
    fun color(piece: Int) = face.colors[piece].color
    when (face.model) {
        Model.HOUSE -> {
            rect(color(0), 0.2f, 0.46f, 0.6f, 0.44f)
            polygon(color(1), 0.12f to 0.44f, 0.5f to 0.1f, 0.88f to 0.44f)
            rect(color(2), 0.42f, 0.62f, 0.16f, 0.28f)
        }
        Model.BOAT -> {
            rect(color(0), 0.1f, 0.68f, 0.8f, 0.18f)
            polygon(color(1), 0.54f to 0.12f, 0.54f to 0.62f, 0.88f to 0.62f)
            polygon(color(2), 0.46f to 0.26f, 0.46f to 0.62f, 0.18f to 0.62f)
        }
        Model.FIR -> {
            rect(color(0), 0.42f, 0.74f, 0.16f, 0.18f)
            polygon(color(1), 0.5f to 0.34f, 0.86f to 0.74f, 0.14f to 0.74f)
            polygon(color(2), 0.5f to 0.08f, 0.76f to 0.4f, 0.24f to 0.4f)
        }
        Model.ROCKET -> {
            rect(color(0), 0.34f, 0.34f, 0.32f, 0.4f)
            polygon(color(1), 0.5f to 0.06f, 0.66f to 0.32f, 0.34f to 0.32f)
            circle(color(2), 0.5f, 0.5f, 0.09f)
            rect(color(3), 0.2f, 0.76f, 0.6f, 0.15f)
        }
        Model.ROBOT -> {
            rect(color(0), 0.34f, 0.2f, 0.32f, 0.24f)
            rect(color(1), 0.24f, 0.46f, 0.52f, 0.28f)
            rect(color(2), 0.28f, 0.76f, 0.14f, 0.18f)
            rect(color(3), 0.58f, 0.76f, 0.14f, 0.18f)
            circle(color(4), 0.5f, 0.11f, 0.07f)
        }
    }
}

/** Les mêmes crayons côte à côte, posés sur la même ligne. */
internal fun DrawScope.pencilRow(pencils: List<Face.Pencil>) {
    val step = minOf(size.width / pencils.size, size.height * 0.36f)
    val left = (size.width - step * pencils.size) / 2f
    pencils.forEachIndexed { index, pencil ->
        inset(left + step * index, 0f, size.width - left - step * (index + 1), 0f) { pencil(pencil) }
    }
}

/** Une balance à deux plateaux : le côté le plus lourd descend. */
@Composable
internal fun BalanceArt(face: Face.Balance, modifier: Modifier) {
    val (left, right) = (if (face.heavyOnLeft) face.heavy to face.light else face.light to face.heavy).toList()
        .map { rememberPhoto(checkNotNull(WordCatalog.byId.getValue(it).photo)) }
    Canvas(modifier) {
        inSquare {
            val low = 0.68f
            val high = 0.48f
            val (leftPlate, rightPlate) = if (face.heavyOnLeft) low to high else high to low
            polygon(Stone, 0.5f to 0.6f, 0.64f to 0.92f, 0.36f to 0.92f)
            line(Ink, 0.22f to leftPlate + 0.08f, 0.78f to rightPlate + 0.08f, 0.035f)
            for ((x, y, photo) in listOf(Triple(0.22f, leftPlate, left), Triple(0.78f, rightPlate, right))) {
                line(Ink, x to y, x to y + 0.08f, 0.03f)
                rect(Blue, x - 0.21f, y - 0.02f, 0.42f, 0.045f)
                val corner = at(x - 0.17f, y - 0.37f)
                scope.translate(corner.x, corner.y) { with(photo) { draw(Size(0.34f * side, 0.34f * side)) } }
            }
        }
    }
}

// ---- Petites histoires en images ----

private fun Square.ground() = rect(Soil, 0.06f, 0.72f, 0.88f, 0.2f, corner = 0.06f)

private fun Square.leaves(color: Color, x: Float, y: Float) {
    curveLeaf(color, x, y, toLeft = true)
    curveLeaf(color, x, y - 0.08f, toLeft = false)
}

private fun Square.curveLeaf(color: Color, x: Float, y: Float, toLeft: Boolean) {
    val direction = if (toLeft) -1f else 1f
    val path = Path().apply {
        val foot = at(x, y)
        val tip = at(x + 0.24f * direction, y - 0.12f)
        val above = at(x + 0.06f * direction, y - 0.2f)
        val below = at(x + 0.2f * direction, y + 0.04f)
        moveTo(foot.x, foot.y)
        quadraticTo(above.x, above.y, tip.x, tip.y)
        quadraticTo(below.x, below.y, foot.x, foot.y)
        close()
    }
    scope.drawPath(path, color)
}

private fun Square.blossom(petals: Color, heart: Color, x: Float, y: Float) {
    for ((dx, dy) in listOf(0f to -0.12f, 0.115f to -0.035f, 0.07f to 0.1f, -0.07f to 0.1f, -0.115f to -0.035f)) circle(petals, x + dx, y + dy, 0.085f)
    circle(heart, x, y, 0.075f)
}

private val Foam = Color(0xFFBBD6F6)

/** Un petit canard jaune, posé sur l'eau. */
private fun Square.duck(x: Float, y: Float) {
    oval(SunYellow, x, y, 0.2f, 0.12f)
    circle(SunYellow, x + 0.06f, y - 0.09f, 0.06f)
    circle(Ink, x + 0.075f, y - 0.1f, 0.012f)
    polygon(Color(0xFFF08A24), x + 0.11f to y - 0.11f, x + 0.17f to y - 0.08f, x + 0.11f to y - 0.06f)
}

internal fun Square.step(face: Face.Step) {
    when (face.tale) {
        Tale.BATH -> {
            // Le robinet, puis l'eau ou la mousse derrière le bord, enfin la baignoire.
            line(Stone, 0.86f to 0.62f, 0.86f to 0.24f, 0.05f)
            line(Stone, 0.86f to 0.24f, 0.7f to 0.24f, 0.05f)
            line(Stone, 0.7f to 0.24f, 0.7f to 0.31f, 0.05f)
            if (face.rank == 1) {
                line(Blue, 0.7f to 0.36f, 0.7f to 0.56f, 0.07f)
                for ((x, y) in listOf(0.6f to 0.5f, 0.8f to 0.5f, 0.56f to 0.43f)) circle(Blue, x, y, 0.02f)
            }
            if (face.rank == 2) {
                duck(0.3f, 0.45f)
                for ((x, radius) in listOf(0.16f to 0.06f, 0.27f to 0.075f, 0.4f to 0.065f, 0.52f to 0.085f, 0.66f to 0.07f, 0.79f to 0.06f)) circle(Foam, x, 0.55f, radius)
            }
            rect(Faint, 0.1f, 0.58f, 0.8f, 0.32f, corner = 0.14f)
            rect(Stone, 0.05f, 0.55f, 0.9f, 0.07f, corner = 0.035f)
            for (x in listOf(0.26f, 0.74f)) line(Stone, x to 0.9f, x to 0.94f, 0.06f)
        }
        Tale.FLOWER -> {
            ground()
            if (face.rank == 0) {
                oval(WoodLight, 0.5f, 0.82f, 0.16f, 0.1f)
            } else {
                line(Leaf, 0.5f to 0.72f, 0.5f to if (face.rank == 1) 0.44f else 0.34f, 0.035f)
                leaves(Leaf, 0.5f, 0.64f)
                if (face.rank == 2) blossom(Red, SunYellow, 0.5f, 0.24f)
            }
        }
        Tale.APPLE -> {
            line(WoodDark, 0.5f to 0.3f, 0.55f to 0.14f, 0.035f)
            if (face.rank == 2) {
                // Le trognon : le haut, le bas, et le milieu presque mangé.
                oval(Red, 0.5f, 0.32f, 0.36f, 0.12f)
                oval(Red, 0.5f, 0.84f, 0.3f, 0.11f)
                polygon(Color(0xFFFFF0CF), 0.38f to 0.34f, 0.62f to 0.34f, 0.55f to 0.58f, 0.6f to 0.82f, 0.4f to 0.82f, 0.45f to 0.58f)
                oval(WoodDark, 0.5f, 0.58f, 0.035f, 0.07f)
            } else {
                // Les trois coups de dents laissent voir le papier, quelle que soit sa couleur.
                val bites = Path().apply {
                    if (face.rank == 1) {
                        for ((x, y) in listOf(0.9f to 0.44f, 0.92f to 0.58f, 0.87f to 0.71f)) addOval(Rect(at(x, y), 0.15f * side), Path.Direction.Clockwise)
                    }
                }
                scope.clipPath(bites, ClipOp.Difference) {
                    circle(Red, 0.38f, 0.56f, 0.25f)
                    circle(Red, 0.62f, 0.56f, 0.25f)
                    oval(Red, 0.5f, 0.68f, 0.5f, 0.42f)
                }
                curveLeaf(Leaf, 0.53f, 0.22f, toLeft = false)
            }
        }
        Tale.CANDLE -> {
            val height = listOf(0.52f, 0.3f, 0.12f)[face.rank]
            rect(Stone, 0.22f, 0.84f, 0.56f, 0.08f, corner = 0.04f)
            rect(Blue, 0.39f, 0.84f - height, 0.22f, height)
            line(Ink, 0.5f to 0.84f - height, 0.5f to 0.8f - height, 0.02f)
            oval(Color(0xFFF08A24), 0.5f, 0.73f - height, 0.13f, 0.19f)
            oval(SunYellow, 0.5f, 0.76f - height, 0.07f, 0.1f)
        }
        Tale.SNOWMAN -> {
            rect(SkyDay, 0f, 0f, 1f, 1f, corner = 0.1f)
            rect(Color.White, 0f, 0.82f, 1f, 0.18f, corner = 0.06f)
            circle(Snow, 0.5f, 0.68f, 0.21f)
            if (face.rank >= 1) circle(Snow, 0.5f, 0.38f, 0.15f)
            if (face.rank == 2) {
                rect(Ink, 0.34f, 0.23f, 0.32f, 0.045f)
                rect(Ink, 0.4f, 0.08f, 0.2f, 0.17f)
                circle(Ink, 0.45f, 0.36f, 0.018f)
                circle(Ink, 0.55f, 0.36f, 0.018f)
                polygon(Color(0xFFF08A24), 0.5f to 0.39f, 0.5f to 0.43f, 0.62f to 0.42f)
                rect(Red, 0.38f, 0.49f, 0.24f, 0.05f, corner = 0.025f)
                for (y in listOf(0.63f, 0.73f)) circle(Ink, 0.5f, y, 0.02f)
            }
        }
    }
}

// ---- Espace ----

private const val BOARD_SIDE = 3

/** Un quadrillage, le pion au départ et la maison à l'arrivée. */
internal fun Square.board(face: Face.Board) {
    val cell = 0.96f / BOARD_SIDE
    fun left(index: Int) = 0.02f + cell * index
    for (x in 0 until BOARD_SIDE) for (y in 0 until BOARD_SIDE) rect(KlemoVowelBg, left(x) + 0.01f, left(y) + 0.01f, cell - 0.02f, cell - 0.02f, corner = 0.04f)
    pawn(left(face.from.x) + cell / 2f, left(face.from.y) + cell / 2f - 0.02f, scale = 0.3f)
    val x = left(face.home.x) + cell / 2f
    val y = left(face.home.y) + cell / 2f
    rect(SunYellow, x - 0.075f, y - 0.01f, 0.15f, 0.12f)
    polygon(Blue, x - 0.1f to y - 0.01f, x to y - 0.11f, x + 0.1f to y - 0.01f)
    rect(Ink, x - 0.022f, y + 0.04f, 0.044f, 0.07f)
}

/** Des flèches à suivre de gauche à droite. */
internal fun DrawScope.arrows(moves: List<Heading>) {
    val step = minOf(size.width / moves.size, size.height)
    val left = (size.width - step * moves.size) / 2f
    moves.forEachIndexed { index, heading ->
        inset(left + step * index, (size.height - step) / 2f, size.width - left - step * (index + 1), (size.height - step) / 2f) {
            inSquare {
                val (dx, dy) = heading.dx * 0.36f to heading.dy * 0.36f
                val tip = 0.5f + dx to 0.5f + dy
                line(Blue, 0.5f - dx to 0.5f - dy, tip, 0.13f)
                // Les deux branches de la pointe, de part et d'autre de la tige.
                line(Blue, 0.5f + dx * 0.25f - dy * 0.7f to 0.5f + dy * 0.25f - dx * 0.7f, tip, 0.13f)
                line(Blue, 0.5f + dx * 0.25f + dy * 0.7f to 0.5f + dy * 0.25f + dx * 0.7f, tip, 0.13f)
            }
        }
    }
}

internal fun Square.landscape(landscape: Landscape) {
    scope.drawRect(SkyDay)
    when (landscape) {
        Landscape.SEA -> {
            circle(SunYellow, 0.8f, 0.2f, 0.1f)
            rect(Color(0xFF3C8FD0), 0f, 0.44f, 1f, 0.4f, corner = 0f)
            for ((x, y) in listOf(0.12f to 0.56f, 0.52f to 0.62f, 0.22f to 0.7f)) {
                curve(Color.White, x to y, x + 0.07f to y - 0.06f, x + 0.14f to y, 0.018f)
                curve(Color.White, x + 0.14f to y, x + 0.21f to y - 0.06f, x + 0.28f to y, 0.018f)
            }
            polygon(Color(0xFFF2D6A0), 0f to 0.86f, 1f to 0.76f, 1f to 1f, 0f to 1f)
        }
        Landscape.MOUNTAIN -> {
            polygon(Color(0xFF9AA8BD), 0.4f to 0.8f, 0.74f to 0.26f, 1.06f to 0.8f)
            polygon(Color(0xFF7F8EA8), -0.06f to 0.8f, 0.36f to 0.12f, 0.78f to 0.8f)
            polygon(Color.White, 0.25f to 0.3f, 0.36f to 0.12f, 0.47f to 0.3f, 0.41f to 0.36f, 0.36f to 0.3f, 0.3f to 0.36f)
            polygon(Color.White, 0.66f to 0.39f, 0.74f to 0.26f, 0.82f to 0.39f, 0.74f to 0.43f)
            rect(Leaf, 0f, 0.78f, 1f, 0.22f, corner = 0f)
        }
        Landscape.COUNTRY -> {
            circle(SunYellow, 0.18f, 0.18f, 0.09f)
            oval(Color(0xFF7DBB6A), 0.2f, 0.72f, 0.9f, 0.5f)
            oval(Grass, 0.85f, 0.76f, 0.9f, 0.52f)
            rect(Color(0xFFF1CF63), 0f, 0.76f, 1f, 0.24f, corner = 0f)
            for (x in listOf(0.1f, 0.3f, 0.5f, 0.7f, 0.9f)) line(Color(0xFFD9AF3C), x to 0.8f, x - 0.05f to 0.97f, 0.02f)
            rect(Color(0xFFFFF3DC), 0.5f, 0.46f, 0.24f, 0.2f)
            polygon(Red, 0.46f to 0.47f, 0.62f to 0.34f, 0.78f to 0.47f)
            rect(WoodDark, 0.585f, 0.55f, 0.07f, 0.11f)
            rect(WoodDark, 0.275f, 0.5f, 0.04f, 0.16f)
            circle(Leaf, 0.295f, 0.43f, 0.11f)
        }
        Landscape.CITY -> {
            for ((x, top, wall) in listOf(Triple(0.04f, 0.34f, Color(0xFFE08B6B)), Triple(0.29f, 0.14f, Color(0xFF7F93B8)), Triple(0.54f, 0.42f, Color(0xFFF1CF63)), Triple(0.77f, 0.24f, Color(0xFF9CBFA7)))) {
                rect(wall, x, top, 0.21f, 0.82f - top, corner = 0.015f)
                var y = top + 0.06f
                while (y < 0.72f) {
                    rect(Color.White, x + 0.035f, y, 0.05f, 0.06f, corner = 0.008f)
                    rect(Color.White, x + 0.125f, y, 0.05f, 0.06f, corner = 0.008f)
                    y += 0.12f
                }
            }
            rect(Color(0xFF55607A), 0f, 0.82f, 1f, 0.18f, corner = 0f)
            for (x in listOf(0.06f, 0.38f, 0.7f)) rect(Color.White, x, 0.9f, 0.2f, 0.025f, corner = 0.01f)
        }
    }
}

// ---- Vivant et émotions ----

/** Toute la plante, mais seule la partie [part] est en couleurs. */
internal fun Square.plant(part: PlantPart) {
    fun tint(of: PlantPart, color: Color) = if (of == part) color else Faint
    val root = tint(PlantPart.ROOT, Soil)
    line(Color(0xFFC9D0DB), 0.08f to 0.68f, 0.92f to 0.68f, 0.015f)
    curve(root, 0.5f to 0.68f, 0.48f to 0.82f, 0.5f to 0.95f, 0.035f)
    curve(root, 0.5f to 0.72f, 0.36f to 0.76f, 0.3f to 0.9f, 0.03f)
    curve(root, 0.5f to 0.72f, 0.64f to 0.76f, 0.7f to 0.9f, 0.03f)
    line(tint(PlantPart.STEM, Leaf), 0.5f to 0.67f, 0.5f to 0.3f, 0.04f)
    leaves(tint(PlantPart.LEAF, Leaf), 0.5f, 0.58f)
    blossom(tint(PlantPart.FLOWER, Red), if (part == PlantPart.FLOWER) SunYellow else Color.White, 0.5f, 0.2f)
}

/** Le même visage partout : seuls les yeux, les sourcils et la bouche disent l'émotion. */
internal fun Square.mood(emotion: Emotion) {
    circle(Color(0xFFFFD25E), 0.5f, 0.5f, 0.44f)
    val eye = if (emotion == Emotion.FEAR) 0.085f else 0.05f
    if (emotion == Emotion.FEAR) for (x in listOf(0.34f, 0.66f)) circle(Color.White, x, 0.42f, 0.11f)
    for (x in listOf(0.34f, 0.66f)) circle(Ink, x, 0.42f, if (emotion == Emotion.FEAR) eye * 0.6f else eye)
    when (emotion) {
        Emotion.JOY -> {
            val mouth = Path().apply {
                at(0.28f, 0.58f).let { moveTo(it.x, it.y) }
                val low = at(0.5f, 0.92f)
                val end = at(0.72f, 0.58f)
                quadraticTo(low.x, low.y, end.x, end.y)
                close()
            }
            scope.drawPath(mouth, Ink)
        }
        Emotion.SADNESS -> {
            curve(Ink, 0.34f to 0.74f, 0.5f to 0.56f, 0.66f to 0.74f, 0.045f)
            line(Ink, 0.24f to 0.33f, 0.4f to 0.27f, 0.035f)
            line(Ink, 0.76f to 0.33f, 0.6f to 0.27f, 0.035f)
            oval(Blue, 0.29f, 0.58f, 0.075f, 0.13f)
        }
        Emotion.ANGER -> {
            line(Ink, 0.22f to 0.26f, 0.43f to 0.35f, 0.05f)
            line(Ink, 0.78f to 0.26f, 0.57f to 0.35f, 0.05f)
            line(Ink, 0.35f to 0.71f, 0.65f to 0.71f, 0.05f)
        }
        Emotion.FEAR -> {
            curve(Ink, 0.24f to 0.27f, 0.32f to 0.2f, 0.42f to 0.24f, 0.03f)
            curve(Ink, 0.76f to 0.27f, 0.68f to 0.2f, 0.58f to 0.24f, 0.03f)
            oval(Ink, 0.5f, 0.73f, 0.17f, 0.22f)
        }
    }
}

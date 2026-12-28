package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Heading
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Model
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay

private val Red = Hue.RED.color
private val Blue = Hue.BLUE.color
private val Leaf = Hue.GREEN.color
private val Ink = Color(0xFF22304F)
private val Faint = Color(0xFFDDE2EA)
// ---- Nombres ----

/** Des objets que l'on voit, et une boîte fermée qui en cache d'autres. Une fois la réponse connue, elle s'ouvre et on les voit sortir. */
@Composable
internal fun HiddenBoxArt(face: Face.HiddenBox, modifier: Modifier, paper: Color?) =
    if (face.cup) CupArt(face, modifier) else Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        ThingsArt(face.visible, face.thing, Modifier.weight(1.2f).fillMaxHeight(), paper = paper)
        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            if (face.inside == 0) Drawing(checkNotNull(face.image), Modifier.fillMaxSize()) else OpenBox(face, Modifier.aspectRatio(1f).fillMaxSize())
        }
    }

@Composable
private fun OpenBox(face: Face.HiddenBox, modifier: Modifier) = Box(modifier) {
    val animations = rememberAnimationsEnabled()
    val out = remember { Animatable(if (animations) 0f else 1f) }
    LaunchedEffect(Unit) { out.animateTo(1f, tween(COMES_OUT_MS)) }
    Drawing(R.drawable.dessin_carton_open, Modifier.fillMaxSize())
    ThingsArt(face.inside, face.thing, Modifier.align(Alignment.TopCenter).fillMaxWidth(0.62f).fillMaxHeight(0.48f).graphicsLayer { translationY = (1f - out.value) * size.height * 0.75f }, paper = null)
    // Le devant du carton cache ce qui n'est pas encore sorti.
    Drawing(R.drawable.dessin_carton_front, Modifier.fillMaxSize())
}

/** À gauche, les billes qui se voient ; à droite, le gobelet, qui se lève sur celles qu'il cachait. Une bille a la même taille des deux côtés. */
@Composable
private fun CupArt(face: Face.HiddenBox, modifier: Modifier) = Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
    val animations = rememberAnimationsEnabled()
    val up = remember { Animatable(if (animations) 0f else 1f) }
    if (face.inside > 0) LaunchedEffect(Unit) { up.animateTo(1f, tween(COMES_OUT_MS)) }
    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
        Box(Modifier.aspectRatio(CUP_RATIO)) { Marbles(face.visible, face.thing, Modifier.align(Alignment.BottomCenter)) }
    }
    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
        Box(Modifier.aspectRatio(CUP_RATIO)) {
            if (face.inside > 0) Marbles(face.inside, face.thing, Modifier.align(Alignment.BottomCenter))
            val lift = if (face.inside > 0) up.value else 0f
            Drawing(R.drawable.dessin_cup, Modifier.align(Alignment.BottomCenter).fillMaxWidth().aspectRatio(1f).graphicsLayer { translationY = -lift * size.height * 0.42f })
        }
    }
}

/** Trois billes au plus tiennent dans la largeur : une seule n'est donc pas plus grosse. */
@Composable
private fun Marbles(count: Int, thing: Countable, modifier: Modifier) = ThingsArt(count, thing, modifier.fillMaxWidth(count / 3f).aspectRatio(count.toFloat()), perRow = count)

/** De la place au-dessus du gobelet, pour qu'il se lève. */
private const val CUP_RATIO = 0.76f

private const val COMES_OUT_MS = 700

/** Une assiette par enfant, rangées selon la place. Tout a la même taille : seul le nombre distingue deux parts. */
@Composable
internal fun SharesArt(face: Face.Shares, modifier: Modifier) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val gap = 10.dp
    val count = face.plates.size
    // Le rangement qui donne les plus grandes assiettes.
    fun plate(columns: Int): Dp = ceil(count / columns.toFloat()).let { rows -> minOf((maxWidth - gap * (columns - 1)) / columns, (maxHeight - gap * (rows - 1)) / rows) }
    val columns = (count downTo 1).maxBy { plate(it) }
    val plate = plate(columns)
    fun perRow(count: Int) = ceil(sqrt(count.toFloat())).toInt()
    val widest = perRow(face.plates.max())
    Column(verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
        for (row in face.plates.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (served in row) Box(Modifier.size(plate).plate(), contentAlignment = Alignment.Center) {
                if (served > 0) ThingsArt(served, face.thing, Modifier.size(plate * 0.74f * perRow(served) / widest), paper = KlemoVowelBg, perRow = perRow(served))
            }
        }
    }
}

/** Une assiette bleu pâle, au bord marqué. */
private fun Modifier.plate(): Modifier = thick(CircleShape, 4.dp, edgeOf(KlemoVowelBg)).clip(CircleShape).background(KlemoVowelBg)
    .drawBehind { drawCircle(Color.White, size.minDimension * 0.44f, alpha = 0.65f, style = Stroke(size.minDimension * 0.025f)) }

/** Des animaux en file derrière un drapeau, qui montre où l'on commence à compter. */
@Composable
internal fun QueueArt(face: Face.Queue, modifier: Modifier) {
    val overlaid = remember { Paint().apply { blendMode = BlendMode.Multiply } }
    val photos = face.wordIds.mapNotNull { WordCatalog.byId[it]?.photo }.map { rememberPhoto(it) }
    Canvas(modifier) {
        val step = minOf(size.width / (photos.size + 0.7f), size.height)
        val left = (size.width - step * (photos.size + 0.7f)) / 2f
        val top = (size.height - step) / 2f
        translate(left, top) {
            inset(0f, 0f, size.width - step, size.height - step) {
                inSquare {
                    line(Wood.deep(0.2f), 0.16f to 0.1f, 0.16f to 0.95f, 0.06f)
                    wedge(Red, 0.19f to 0.1f, 0.66f to 0.27f, 0.19f to 0.44f)
                    ball(SunYellow, 0.16f, 0.09f, 0.055f)
                }
            }
        }
        drawLine(Faint, Offset(left, top + step * 0.97f), Offset(size.width - left, top + step * 0.97f), strokeWidth = step * 0.05f, cap = StrokeCap.Round)
        // Des animaux aussi grands que possible : dans la file, on se serre un peu. Le fond blanc des photos ne doit pas couper le voisin.
        val big = minOf(step * 1.2f, size.height)
        photos.forEachIndexed { index, photo ->
            translate(left + step * (index + 1.17f) - big / 2f, top + step * 0.97f - big * 0.95f) {
                drawContext.canvas.saveLayer(Rect(0f, 0f, big, big), overlaid)
                with(photo) { draw(Size(big, big)) }
                drawContext.canvas.restore()
            }
        }
    }
}

/** Une piste de cases numérotées et son pion, qui saute de case en case une fois la réponse connue. */
@Composable
internal fun TrackArt(face: Face.Track, modifier: Modifier) = FitInside(modifier) {
    val animations = rememberAnimationsEnabled()
    val pawn = remember(face.at) { Animatable(face.at.toFloat()) }
    LaunchedEffect(face) {
        if (!animations) pawn.snapTo(face.to.toFloat())
        val step = if (face.to < face.at) -1 else 1
        while (pawn.value != face.to.toFloat()) {
            pawn.animateTo(pawn.value + step, tween(HOP_MS))
            delay(HOP_REST_MS)
        }
    }
    Box(Modifier.height(116.dp)) {
        Row(Modifier.align(Alignment.BottomCenter), horizontalArrangement = Arrangement.spacedBy(CELL_GAP)) {
            for (cell in face.shown) Box(Modifier.size(CELL).numberTile(12.dp).padding(6.dp)) {
                FittedLetter(cell.toString(), LetterStyle.UPPERCASE, Modifier.fillMaxSize())
            }
        }
        Canvas(
            Modifier.size(CELL).graphicsLayer {
                translationX = (pawn.value - face.shown.first) * (CELL + CELL_GAP).toPx()
                translationY = -sin((pawn.value % 1f) * PI.toFloat()) * HOP.toPx()
            },
        ) { inSquare { pawn(0.5f, 0.5f, 1f) } }
    }
}

private val CELL = 52.dp
private val CELL_GAP = 6.dp
private val HOP = 14.dp
private const val HOP_MS = 260
private const val HOP_REST_MS = 120L

/** Un pion de jeu, centré en ([x], [y]). */
private fun Square.pawn(x: Float, y: Float, scale: Float) {
    oval(Ink, x, y + 0.41f * scale, 0.62f * scale, 0.12f * scale, alpha = 0.12f)
    wedge(
        Red, x - 0.09f * scale to y - 0.08f * scale, x + 0.09f * scale to y - 0.08f * scale, x + 0.25f * scale to y + 0.38f * scale, x - 0.25f * scale to y + 0.38f * scale,
        corner = 0.08f * scale, thick = 0.035f * scale,
    )
    ball(Red, x, y - 0.2f * scale, 0.2f * scale)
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
                                line(Ink, -0.1f to 0.68f, 0.1f to 0.68f, 0.05f)
                                block(WAGONS[index % WAGONS.size], 0.02f, 0.12f, 0.96f, 0.62f, corner = 0.12f, thick = 0.035f)
                                for (x in listOf(0.26f, 0.74f)) wheel(x)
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

internal fun Square.locomotive() {
    // La fumée, la cheminée, la chaudière, puis la cabine et sa fenêtre.
    circle(Faint, 0.8f, 0.05f, 0.055f)
    circle(Faint, 0.9f, 0f, 0.04f)
    block(Ink.lit(0.12f), 0.68f, 0.17f, 0.12f, 0.28f, corner = 0.02f, thick = 0f)
    block(SunYellow, 0.645f, 0.13f, 0.19f, 0.075f, corner = 0.03f, thick = 0.015f)
    block(Blue, 0.3f, 0.36f, 0.68f, 0.38f, corner = 0.12f, thick = 0.035f)
    line(SunYellow, 0.6f to 0.4f, 0.6f to 0.71f, 0.035f)
    ball(SunYellow, 0.95f, 0.52f, 0.055f)
    block(Red, 0.03f, 0.16f, 0.42f, 0.58f, corner = 0.05f, thick = 0.035f)
    block(Red.deep(0.2f), 0f, 0.08f, 0.48f, 0.1f, corner = 0.04f, thick = 0.02f)
    rect(Color.White, 0.11f, 0.26f, 0.25f, 0.23f, corner = 0.05f)
    rect(SkyDay, 0.14f, 0.29f, 0.19f, 0.17f, corner = 0.03f)
    for (x in listOf(0.2f, 0.52f, 0.8f)) wheel(x)
}

private fun Square.wheel(x: Float) {
    circle(Ink, x, 0.84f, 0.125f)
    circle(Color(0xFFC9D2E4), x, 0.84f, 0.07f)
    circle(SunYellow, x, 0.84f, 0.035f)
}

/** Assez foncées pour qu'un nombre blanc s'y lise. */
private val WAGONS = listOf(Red, Blue, Leaf, Color(0xFF8A4FC7))

// ---- Formes et grandeurs ----

/** Une pièce d'assemblage : la boîte qui l'entoure dans l'image, son épaisseur et son contour. */
internal class PartShape(val box: Rect, val thick: Float, val outline: Square.() -> Path)

private fun slab(x: Float, y: Float, width: Float, height: Float, thick: Float = 0.025f) = PartShape(Rect(x, y, x + width, y + height), thick) {
    Path().apply { addRoundRect(RoundRect(Rect(at(x, y), Size(width * side, height * side)), CornerRadius(0.03f * side))) }
}

private fun gable(vararg points: Pair<Float, Float>) = PartShape(
    Rect(points.minOf { it.first }, points.minOf { it.second }, points.maxOf { it.first }, points.maxOf { it.second }), 0.025f,
) { roundedPolygon(points.map { (x, y) -> at(x, y) }, 0.04f * side) }

private fun round(x: Float, y: Float, radius: Float, thick: Float) = PartShape(Rect(Offset(x, y), radius), thick) { Path().apply { addOval(Rect(at(x, y), radius * side)) } }

private val PARTS: Map<Model, List<PartShape>> = mapOf(
    Model.HOUSE to listOf(slab(0.2f, 0.46f, 0.6f, 0.44f), gable(0.12f to 0.44f, 0.5f to 0.1f, 0.88f to 0.44f), slab(0.42f, 0.62f, 0.16f, 0.28f, thick = 0f)),
    Model.BOAT to listOf(slab(0.1f, 0.68f, 0.8f, 0.18f), gable(0.54f to 0.12f, 0.54f to 0.62f, 0.88f to 0.62f), gable(0.46f to 0.26f, 0.46f to 0.62f, 0.18f to 0.62f)),
    Model.FIR to listOf(slab(0.42f, 0.74f, 0.16f, 0.18f), gable(0.5f to 0.34f, 0.86f to 0.74f, 0.14f to 0.74f), gable(0.5f to 0.08f, 0.76f to 0.4f, 0.24f to 0.4f)),
    Model.ROCKET to listOf(slab(0.34f, 0.34f, 0.32f, 0.4f), gable(0.5f to 0.06f, 0.66f to 0.32f, 0.34f to 0.32f), round(0.5f, 0.5f, 0.09f, thick = 0.012f), slab(0.2f, 0.76f, 0.6f, 0.15f)),
    Model.ROBOT to listOf(slab(0.34f, 0.2f, 0.32f, 0.24f), slab(0.24f, 0.46f, 0.52f, 0.28f), slab(0.28f, 0.76f, 0.14f, 0.18f), slab(0.58f, 0.76f, 0.14f, 0.18f), round(0.5f, 0.11f, 0.07f, thick = 0.025f)),
    Model.TRUCK to listOf(
        slab(0.41f, 0.24f, 0.54f, 0.46f), slab(0.06f, 0.38f, 0.32f, 0.32f), slab(0.12f, 0.44f, 0.16f, 0.13f, thick = 0.012f),
        round(0.22f, 0.74f, 0.1f, thick = 0.025f), round(0.54f, 0.74f, 0.1f, thick = 0.025f), round(0.82f, 0.74f, 0.1f, thick = 0.025f),
    ),
    Model.CASTLE to listOf(
        slab(0.05f, 0.5f, 0.66f, 0.42f), slab(0.33f, 0.36f, 0.2f, 0.56f), slab(0.72f, 0.36f, 0.2f, 0.56f), gable(0.43f to 0.08f, 0.56f to 0.36f, 0.3f to 0.36f), gable(0.82f to 0.08f, 0.95f to 0.36f, 0.69f to 0.36f),
        slab(0.11f, 0.68f, 0.16f, 0.24f, thick = 0f), round(0.625f, 0.64f, 0.055f, thick = 0.012f),
    ),
)

internal fun partsOf(model: Model): List<PartShape> = PARTS.getValue(model)

/** Chaque pièce a sa couleur, dans l'ordre de [Face.Assembly.colors]. */
internal fun Square.assembly(face: Face.Assembly) = partsOf(face.model).forEachIndexed { index, part -> part(part, face.colors[index].color) }

private fun Square.part(part: PartShape, color: Color) = scope.piece(part.outline(this), color, part.thick * side, shadow = false)

/** Une seule pièce, qui remplit la place qu'on lui donne sans se déformer. */
internal fun DrawScope.loosePart(face: Face.Part) {
    val part = partsOf(face.whole.model)[face.index]
    val side = minOf(size.width / part.box.width, size.height / part.box.height)
    Square(this, side, center - part.box.center * side).part(part, face.whole.colors[face.index].color)
}

/** Les mêmes crayons côte à côte, posés sur la même ligne. */
internal fun DrawScope.pencilRow(pencils: List<Face.Pencil>) {
    val step = minOf(size.width / pencils.size, size.height * 0.36f)
    val left = (size.width - step * pencils.size) / 2f
    pencils.forEachIndexed { index, pencil ->
        inset(left + step * index, 0f, size.width - left - step * (index + 1), 0f) { pencil(pencil) }
    }
}

/** Une balance à deux plateaux : le côté le plus lourd descend, et les plateaux sont à la même hauteur si tout pèse autant. */
@Composable
internal fun BalanceArt(face: Face.Balance, modifier: Modifier) {
    val (left, right) = (if (face.heavyOnLeft) face.heavy to face.light else face.light to face.heavy).toList()
        .map { rememberPhoto(checkNotNull(WordCatalog.byId.getValue(it).photo)) }
    Canvas(modifier) {
        inSquare {
            val low = 0.68f
            val high = 0.48f
            val (leftPlate, rightPlate) = if (face.isEven) 0.58f to 0.58f else if (face.heavyOnLeft) low to high else high to low
            oval(Ink, 0.5f, 0.945f, 0.5f, 0.05f, alpha = 0.10f)
            wedge(Wood, 0.5f to 0.6f, 0.65f to 0.92f, 0.35f to 0.92f)
            line(Blue.deep(0.3f), 0.22f to leftPlate + 0.09f, 0.78f to rightPlate + 0.09f, 0.04f)
            line(Blue, 0.22f to leftPlate + 0.08f, 0.78f to rightPlate + 0.08f, 0.04f)
            ball(SunYellow, 0.5f, 0.655f, 0.045f)
            for ((x, y, photo) in listOf(Triple(0.22f, leftPlate, left), Triple(0.78f, rightPlate, right))) {
                line(Blue.deep(0.3f), x to y, x to y + 0.08f, 0.035f)
                block(Red, x - 0.21f, y - 0.02f, 0.42f, 0.045f, corner = 0.022f, thick = 0.018f)
                val corner = at(x - 0.17f, y - 0.37f)
                scope.translate(corner.x, corner.y) { with(photo) { draw(Size(0.34f * side, 0.34f * side)) } }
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
    for (x in 0 until BOARD_SIDE) for (y in 0 until BOARD_SIDE) block(KlemoVowelBg, left(x) + 0.01f, left(y) + 0.005f, cell - 0.02f, cell - 0.03f, corner = 0.045f, thick = 0.014f)
    pawn(left(face.from.x) + cell / 2f, left(face.from.y) + cell / 2f - 0.02f, scale = 0.3f)
    picture(R.drawable.dessin_little_house, left(face.home.x) + cell * 0.12f, left(face.home.y) + cell * 0.07f, cell * 0.76f)
}

/** Des flèches à suivre de gauche à droite. */
internal fun DrawScope.arrows(moves: List<Heading>) {
    val step = minOf(size.width / moves.size, size.height)
    val left = (size.width - step * moves.size) / 2f
    moves.forEachIndexed { index, heading ->
        inset(left + step * index, (size.height - step) / 2f, size.width - left - step * (index + 1), (size.height - step) / 2f) {
            inSquare {
                fun arrow(color: Color, drop: Float) {
                    fun line(x: Float, y: Float, tip: Pair<Float, Float>) = line(color, x to y + drop, tip.first to tip.second + drop, 0.15f)
                    val (dx, dy) = heading.dx * 0.34f to heading.dy * 0.34f
                    val tip = 0.5f + dx to 0.48f + dy
                    line(0.5f - dx, 0.48f - dy, tip)
                    // Les deux branches de la pointe, de part et d'autre de la tige.
                    line(0.5f + dx * 0.2f - dy * 0.75f, 0.48f + dy * 0.2f - dx * 0.75f, tip)
                    line(0.5f + dx * 0.2f + dy * 0.75f, 0.48f + dy * 0.2f + dx * 0.75f, tip)
                }
                arrow(Blue.deep(0.36f), drop = 0.035f)
                arrow(Blue, drop = 0f)
            }
        }
    }
}

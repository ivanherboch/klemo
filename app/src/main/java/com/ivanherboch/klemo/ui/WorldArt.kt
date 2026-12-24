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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Emotion
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Heading
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Model
import com.ivanherboch.klemo.content.PlantPart
import com.ivanherboch.klemo.content.Tale
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import kotlin.math.ceil
import kotlin.math.sqrt

private val Red = Hue.RED.color
private val Blue = Hue.BLUE.color
private val Leaf = Hue.GREEN.color
private val Ink = Color(0xFF22304F)
private val Soil = Color(0xFFA9744A)

/** Ce qui n'est pas en couleurs dans le dessin d'une plante. */
private val Faint = Color(0xFFDDE2EA)

// ---- Nombres ----

/** Des objets que l'on voit, et une boîte fermée qui en cache d'autres. */
@Composable
internal fun HiddenBoxArt(face: Face.HiddenBox, modifier: Modifier, paper: Color?) =
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        ThingsArt(face.visible, face.thing, Modifier.weight(1.2f).fillMaxHeight(), paper = paper)
        Canvas(Modifier.weight(1f).fillMaxHeight()) {
            inSquare {
                oval(Ink, 0.5f, 0.88f, 0.86f, 0.08f, alpha = 0.10f)
                closedCarton(0.08f, 0.22f, 0.84f, 0.66f)
            }
        }
    }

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
                Box(Modifier.size(52.dp).align(Alignment.BottomCenter).numberTile(12.dp).padding(6.dp)) {
                    FittedLetter(cell.toString(), LetterStyle.UPPERCASE, Modifier.fillMaxSize())
                }
            }
        }
    }
}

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

// ---- Petites histoires en images ----

/** Un pot de terre, dont on voit l'intérieur comme en coupe. */
private fun Square.ground() {
    oval(Ink, 0.5f, 0.945f, 0.74f, 0.05f, alpha = 0.10f)
    block(Soil, 0.08f, 0.72f, 0.84f, 0.2f, corner = 0.06f, thick = 0.02f)
    rect(Grass, 0.08f, 0.72f, 0.84f, 0.045f, corner = 0.02f)
    for ((x, y) in listOf(0.2f to 0.83f, 0.34f to 0.88f, 0.67f to 0.86f, 0.8f to 0.82f)) circle(Soil.lit(0.3f), x, y, 0.012f)
}

private fun Square.leaves(color: Color, x: Float, y: Float) {
    curveLeaf(color, x, y, toLeft = true)
    curveLeaf(color, x, y - 0.08f, toLeft = false)
}

private fun Square.curveLeaf(color: Color, x: Float, y: Float, toLeft: Boolean) {
    val direction = if (toLeft) -1f else 1f
    val foot = at(x, y)
    val tip = at(x + 0.24f * direction, y - 0.12f)
    val above = at(x + 0.06f * direction, y - 0.2f)
    val below = at(x + 0.2f * direction, y + 0.04f)
    val whole = Path().apply {
        moveTo(foot.x, foot.y)
        quadraticTo(above.x, above.y, tip.x, tip.y)
        quadraticTo(below.x, below.y, foot.x, foot.y)
        close()
    }
    // La moitié basse est à l'ombre, le long de la nervure.
    val vein = at(x + 0.13f * direction, y - 0.09f)
    val shaded = Path().apply {
        moveTo(foot.x, foot.y)
        quadraticTo(vein.x, vein.y, tip.x, tip.y)
        quadraticTo(below.x, below.y, foot.x, foot.y)
        close()
    }
    scope.drawPath(whole, color.lit(0.12f))
    scope.drawPath(shaded, color.deep(0.12f))
}

private fun Square.blossom(petals: Color, heart: Color, x: Float, y: Float) {
    val around = listOf(0f to -0.12f, 0.115f to -0.035f, 0.07f to 0.1f, -0.07f to 0.1f, -0.115f to -0.035f)
    for ((dx, dy) in around) circle(petals.deep(0.2f), x + dx, y + dy + 0.012f, 0.088f)
    for ((dx, dy) in around) {
        circle(petals, x + dx, y + dy, 0.085f)
        circle(petals.lit(0.3f), x + dx * 1.12f - 0.012f, y + dy * 1.12f - 0.012f, 0.04f)
    }
    ball(heart, x, y, 0.075f)
}

internal val Foam = Color(0xFFCFE2FA)
internal val Water = Color(0xFF55A9EE)

/** Un petit canard jaune, posé sur l'eau. */
internal fun Square.duck(x: Float, y: Float) {
    polygon(SunYellow.deep(0.1f), x - 0.08f to y - 0.01f, x - 0.15f to y - 0.07f, x - 0.05f to y - 0.05f)
    oval(SunYellow, x, y, 0.21f, 0.13f)
    ball(SunYellow, x + 0.06f, y - 0.09f, 0.065f)
    oval(SunYellow.deep(0.14f), x - 0.02f, y + 0.005f, 0.09f, 0.05f)
    circle(Ink, x + 0.078f, y - 0.1f, 0.013f)
    polygon(Color(0xFFF08A24), x + 0.11f to y - 0.115f, x + 0.18f to y - 0.08f, x + 0.11f to y - 0.055f)
}

private fun Square.apple() {
    // Une moitié, puis l'autre en miroir : le creux du haut, la joue, et les deux petites bosses du bas.
    val skin = Path().apply {
        at(0.5f, 0.38f).let { moveTo(it.x, it.y) }
        for (side in listOf(1f, -1f)) {
            fun curve(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
                val (a, b, c) = Triple(at(0.5f + side * x1, y1), at(0.5f + side * x2, y2), at(0.5f + side * x3, y3))
                cubicTo(a.x, a.y, b.x, b.y, c.x, c.y)
            }
            if (side > 0f) {
                curve(0.08f, 0.31f, 0.36f, 0.28f, 0.37f, 0.54f)
                curve(0.38f, 0.74f, 0.2f, 0.95f, 0.1f, 0.92f)
                curve(0.06f, 0.91f, 0.04f, 0.9f, 0f, 0.9f)
            } else {
                curve(0.04f, 0.9f, 0.06f, 0.91f, 0.1f, 0.92f)
                curve(0.2f, 0.95f, 0.38f, 0.74f, 0.37f, 0.54f)
                curve(0.36f, 0.28f, 0.08f, 0.31f, 0f, 0.38f)
            }
        }
        close()
    }
    scope.drawPath(skin, Brush.radialGradient(0f to Red.lit(0.3f), 0.5f to Red, 1f to Red.deep(0.3f), center = at(0.34f, 0.46f), radius = 0.62f * side))
    scope.glint(at(0.28f, 0.48f), 0.24f * side)
    oval(Red.deep(0.5f), 0.5f, 0.385f, 0.15f, 0.045f)
}

internal fun Square.step(face: Face.Step) {
    when (face.tale) {
        Tale.BATH -> {
            val metal = Color(0xFFA9B6CC)
            // Le robinet, puis l'eau ou la mousse derrière le bord, enfin la baignoire.
            line(metal, 0.86f to 0.62f, 0.86f to 0.24f, 0.055f)
            line(metal, 0.86f to 0.24f, 0.7f to 0.24f, 0.055f)
            line(metal, 0.7f to 0.24f, 0.7f to 0.31f, 0.055f)
            line(Color.White, 0.845f to 0.56f, 0.845f to 0.27f, 0.012f, alpha = 0.7f)
            ball(Red, 0.86f, 0.17f, 0.045f)
            if (face.rank == 1) {
                line(Water, 0.7f to 0.36f, 0.7f to 0.56f, 0.075f)
                line(Color.White, 0.69f to 0.38f, 0.69f to 0.5f, 0.014f, alpha = 0.7f)
                for ((x, y) in listOf(0.6f to 0.5f, 0.8f to 0.5f, 0.56f to 0.43f)) circle(Water, x, y, 0.024f)
            }
            if (face.rank == 2) {
                duck(0.3f, 0.45f)
                for ((x, radius) in listOf(0.16f to 0.06f, 0.27f to 0.075f, 0.4f to 0.065f, 0.52f to 0.085f, 0.66f to 0.07f, 0.79f to 0.06f)) {
                    circle(Foam, x, 0.55f, radius)
                    circle(Color.White, x - radius * 0.3f, 0.55f - radius * 0.35f, radius * 0.28f, alpha = 0.9f)
                }
            }
            oval(Ink, 0.5f, 0.95f, 0.7f, 0.05f, alpha = 0.10f)
            for (x in listOf(0.26f, 0.74f)) ball(metal, x, 0.92f, 0.04f)
            block(Color(0xFFEDF2FA), 0.1f, 0.58f, 0.8f, 0.31f, corner = 0.15f, thick = 0.02f)
            block(Color(0xFF8FC1F2), 0.05f, 0.55f, 0.9f, 0.07f, corner = 0.035f, thick = 0.02f)
        }
        Tale.FLOWER -> {
            ground()
            if (face.rank == 0) {
                oval(WoodLight, 0.5f, 0.84f, 0.16f, 0.1f)
                oval(Color.White, 0.47f, 0.825f, 0.05f, 0.025f, alpha = 0.8f)
            } else {
                line(Leaf, 0.5f to 0.73f, 0.5f to if (face.rank == 1) 0.44f else 0.34f, 0.035f)
                leaves(Leaf, 0.5f, 0.64f)
                if (face.rank == 1) ball(Leaf.lit(0.2f), 0.5f, 0.42f, 0.045f)
                if (face.rank == 2) blossom(Red, SunYellow, 0.5f, 0.24f)
            }
        }
        Tale.APPLE -> {
            line(WoodDark, 0.5f to 0.38f, 0.55f to 0.16f, 0.035f)
            if (face.rank == 2) {
                // Le trognon : le haut, le bas, et le milieu presque mangé.
                oval(Red.deep(0.2f), 0.5f, 0.86f, 0.3f, 0.12f)
                oval(Red, 0.5f, 0.32f, 0.36f, 0.13f)
                oval(Red, 0.5f, 0.845f, 0.3f, 0.11f)
                polygon(Color(0xFFFFF0CF), 0.38f to 0.34f, 0.62f to 0.34f, 0.55f to 0.58f, 0.6f to 0.82f, 0.4f to 0.82f, 0.45f to 0.58f, corner = 0.06f)
                oval(WoodDark, 0.5f, 0.58f, 0.035f, 0.07f)
            } else {
                // Trois coups de dents : la chair pâle, puis le papier, quelle que soit sa couleur.
                val teeth = listOf(0.9f to 0.44f, 0.92f to 0.58f, 0.87f to 0.71f)
                fun bites(radius: Float) = Path().apply { if (face.rank == 1) for ((x, y) in teeth) addOval(Rect(at(x, y), radius * side)) }
                scope.clipPath(bites(0.13f), ClipOp.Difference) {
                    apple()
                    if (face.rank == 1) {
                        val flesh = Path().apply { for ((x, y) in teeth) addOval(Rect(at(x, y), 0.165f * side)) }
                        val skin = Path().apply { addOval(Rect(at(0.62f, 0.56f), 0.235f * side)) }
                        drawPath(Path.combine(PathOperation.Intersect, flesh, skin), Color(0xFFFFF0CF))
                    }
                }
                curveLeaf(Leaf, 0.53f, 0.24f, toLeft = false)
            }
        }
        Tale.CANDLE -> {
            val height = listOf(0.52f, 0.3f, 0.12f)[face.rank]
            val flame = 0.73f - height
            circle(SunYellow, 0.5f, flame, 0.17f, alpha = 0.18f)
            oval(Ink, 0.5f, 0.935f, 0.6f, 0.05f, alpha = 0.10f)
            block(Color(0xFF8FC1F2), 0.2f, 0.84f, 0.6f, 0.07f, corner = 0.035f)
            block(Color(0xFF8C7BE8), 0.39f, 0.85f - height, 0.22f, height, corner = 0.03f, thick = 0f)
            rect(Color.White, 0.42f, 0.87f - height, 0.025f, (height - 0.05f).coerceAtLeast(0.02f), corner = 0.012f, alpha = 0.45f)
            oval(Color(0xFFCFC6FF), 0.5f, 0.855f - height, 0.2f, 0.035f)
            line(Ink, 0.5f to 0.84f - height, 0.5f to 0.8f - height, 0.02f)
            drop(Color(0xFFF08A24), 0.5f, flame, 0.1f)
            drop(SunYellow, 0.5f, flame + 0.025f, 0.062f)
            drop(Color(0xFFFFF6D6), 0.5f, flame + 0.045f, 0.03f)
        }
        Tale.SNOWMAN -> {
            val frame = Path().apply { addRoundRect(RoundRect(Rect(at(0f, 0f), at(1f, 1f)), CornerRadius(0.1f * side))) }
            scope.clipPath(frame) {
                fade(Color(0xFF9DBBDA), Color(0xFFDCE8F4))
                for ((x, y) in listOf(0.14f to 0.16f, 0.84f to 0.12f, 0.1f to 0.5f, 0.9f to 0.46f, 0.76f to 0.3f, 0.24f to 0.34f)) circle(Color.White, x, y, 0.018f)
                hill(SnowField, 0.5f, 0.8f, 1.9f)
                ball(Snow, 0.5f, 0.68f, 0.21f, shadow = true)
                if (face.rank >= 1) ball(Snow, 0.5f, 0.38f, 0.15f)
                if (face.rank == 2) {
                    line(WoodDark, 0.31f to 0.62f, 0.16f to 0.5f, 0.022f)
                    line(WoodDark, 0.69f to 0.62f, 0.84f to 0.5f, 0.022f)
                    block(Ink, 0.4f, 0.08f, 0.2f, 0.17f, thick = 0f)
                    rect(Red, 0.4f, 0.185f, 0.2f, 0.035f, corner = 0f)
                    block(Ink, 0.33f, 0.225f, 0.34f, 0.045f, corner = 0.02f, thick = 0.01f)
                    circle(Ink, 0.45f, 0.36f, 0.018f)
                    circle(Ink, 0.55f, 0.36f, 0.018f)
                    polygon(Color(0xFFF08A24), 0.49f to 0.385f, 0.49f to 0.43f, 0.63f to 0.42f, corner = 0.01f)
                    block(Red, 0.37f, 0.49f, 0.26f, 0.055f, corner = 0.027f, thick = 0.012f)
                    block(Red, 0.55f, 0.51f, 0.06f, 0.15f, corner = 0.02f, thick = 0.012f)
                    for (y in listOf(0.64f, 0.74f)) circle(Ink, 0.48f, y, 0.02f)
                }
            }
        }
        // Les autres histoires ont déjà leurs images : voir [Tale.pictures].
        else -> Unit
    }
}

/** Une goutte ou une flamme, la pointe en haut. */
private fun Square.drop(color: Color, x: Float, y: Float, radius: Float) {
    val path = Path().apply {
        val top = at(x, y - radius * 1.5f)
        moveTo(top.x, top.y)
        cubicTo(at(x + radius * 0.35f, y).x, at(x, y - radius * 0.75f).y, at(x + radius, y).x, at(x, y - radius * 0.35f).y, at(x + radius, y).x, at(x, y + radius * 0.2f).y)
        cubicTo(at(x + radius, y).x, at(x, y + radius * 1.25f).y, at(x - radius, y).x, at(x, y + radius * 1.25f).y, at(x - radius, y).x, at(x, y + radius * 0.2f).y)
        cubicTo(at(x - radius, y).x, at(x, y - radius * 0.35f).y, at(x - radius * 0.35f, y).x, at(x, y - radius * 0.75f).y, top.x, top.y)
        close()
    }
    scope.drawPath(path, color)
}

// ---- Espace ----

private const val BOARD_SIDE = 3

/** Un quadrillage, le pion au départ et la maison à l'arrivée. */
internal fun Square.board(face: Face.Board) {
    val cell = 0.96f / BOARD_SIDE
    fun left(index: Int) = 0.02f + cell * index
    for (x in 0 until BOARD_SIDE) for (y in 0 until BOARD_SIDE) block(KlemoVowelBg, left(x) + 0.01f, left(y) + 0.005f, cell - 0.02f, cell - 0.03f, corner = 0.045f, thick = 0.014f)
    pawn(left(face.from.x) + cell / 2f, left(face.from.y) + cell / 2f - 0.02f, scale = 0.3f)
    cottage(left(face.home.x) + cell / 2f, left(face.home.y) + cell * 0.82f, 0.46f)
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

// ---- Vivant et émotions ----

/** Toute la plante, mais seule la partie [part] est en couleurs. */
internal fun Square.plant(part: PlantPart) {
    fun tint(of: PlantPart, color: Color) = if (of == part) color else Faint
    val root = tint(PlantPart.ROOT, Soil)
    line(Color(0xFFC9D0DB), 0.08f to 0.68f, 0.92f to 0.68f, 0.018f)
    curve(root, 0.5f to 0.68f, 0.48f to 0.82f, 0.5f to 0.95f, 0.035f)
    curve(root, 0.5f to 0.72f, 0.36f to 0.76f, 0.3f to 0.9f, 0.03f)
    curve(root, 0.5f to 0.72f, 0.64f to 0.76f, 0.7f to 0.9f, 0.03f)
    line(tint(PlantPart.STEM, Leaf), 0.5f to 0.67f, 0.5f to 0.3f, 0.04f)
    leaves(tint(PlantPart.LEAF, Leaf), 0.5f, 0.58f)
    blossom(tint(PlantPart.FLOWER, Red), if (part == PlantPart.FLOWER) SunYellow else Color.White, 0.5f, 0.2f)
}

/** Le même visage partout : seuls les yeux, les sourcils et la bouche disent l'émotion. */
internal fun Square.mood(emotion: Emotion) {
    disc(Color(0xFFFFCF4D), 0.5f, 0.485f, 0.44f, thick = 0.035f, shadow = true)
    for (x in listOf(0.2f, 0.8f)) oval(Color(0xFFFF9C6B), x, 0.57f, 0.14f, 0.09f, alpha = 0.45f)
    val wide = emotion == Emotion.FEAR || emotion == Emotion.SURPRISE
    for (x in listOf(0.34f, 0.66f)) {
        if (wide) circle(Color.White, x, 0.41f, 0.115f)
        if (emotion == Emotion.JOY) {
            curve(Ink, x - 0.075f to 0.44f, x to 0.32f, x + 0.075f to 0.44f, 0.045f)
        } else if (emotion == Emotion.DISGUST) {
            // Des yeux plissés, sous des sourcils froncés.
            curve(Ink, x - 0.075f to 0.42f, x to 0.46f, x + 0.075f to 0.42f, 0.04f)
        } else {
            oval(Ink, x, 0.42f, if (wide) 0.09f else 0.1f, if (wide) 0.1f else 0.13f)
            circle(Color.White, x + 0.014f, 0.395f, if (wide) 0.015f else 0.02f)
        }
    }
    when (emotion) {
        Emotion.JOY -> {
            val mouth = Path().apply {
                at(0.27f, 0.57f).let { moveTo(it.x, it.y) }
                at(0.5f, 0.61f).let { middle -> at(0.73f, 0.57f).let { quadraticTo(middle.x, middle.y, it.x, it.y) } }
                val (right, left) = at(0.7f, 0.86f) to at(0.3f, 0.86f)
                at(0.27f, 0.57f).let { cubicTo(right.x, right.y, left.x, left.y, it.x, it.y) }
                close()
            }
            scope.drawPath(mouth, Mouth)
            scope.clipPath(mouth) { oval(Color(0xFFF2706F), 0.5f, 0.8f, 0.26f, 0.16f) }
        }
        Emotion.SADNESS -> {
            curve(Ink, 0.36f to 0.74f, 0.5f to 0.6f, 0.64f to 0.74f, 0.045f)
            line(Ink, 0.24f to 0.32f, 0.39f to 0.25f, 0.035f)
            line(Ink, 0.76f to 0.32f, 0.61f to 0.25f, 0.035f)
            drop(Water, 0.27f, 0.6f, 0.05f)
            circle(Color.White, 0.255f, 0.6f, 0.012f, alpha = 0.9f)
        }
        Emotion.ANGER -> {
            line(Ink, 0.21f to 0.25f, 0.42f to 0.34f, 0.055f)
            line(Ink, 0.79f to 0.25f, 0.58f to 0.34f, 0.055f)
            curve(Ink, 0.36f to 0.73f, 0.5f to 0.65f, 0.64f to 0.73f, 0.05f)
        }
        Emotion.FEAR -> {
            curve(Ink, 0.22f to 0.27f, 0.31f to 0.17f, 0.42f to 0.22f, 0.032f)
            curve(Ink, 0.78f to 0.27f, 0.69f to 0.17f, 0.58f to 0.22f, 0.032f)
            // Il claque des dents : sa bouche ne ressemble pas au rond de la surprise.
            rect(Mouth, 0.33f, 0.64f, 0.34f, 0.15f, corner = 0.06f)
            rect(Color.White, 0.355f, 0.665f, 0.29f, 0.1f, corner = 0.035f)
            line(Mouth, 0.36f to 0.715f, 0.64f to 0.715f, 0.014f)
            for (x in listOf(0.43f, 0.5f, 0.57f)) line(Mouth, x to 0.67f, x to 0.76f, 0.014f)
            drop(Water, 0.84f, 0.36f, 0.045f)
        }
        Emotion.SURPRISE -> {
            for (x in listOf(0.34f, 0.66f)) curve(Ink, x - 0.09f to 0.25f, x to 0.13f, x + 0.09f to 0.25f, 0.034f)
            circle(Mouth, 0.5f, 0.71f, 0.075f)
        }
        Emotion.DISGUST -> {
            line(Ink, 0.24f to 0.3f, 0.42f to 0.35f, 0.04f)
            line(Ink, 0.76f to 0.3f, 0.58f to 0.35f, 0.04f)
            for (x in listOf(0.47f, 0.53f)) line(Ink.copy(alpha = 0.55f), x to 0.46f, x + (x - 0.5f) * 0.6f to 0.53f, 0.016f)
            // La langue sort d'une bouche tordue.
            block(Color(0xFFF2706F), 0.48f, 0.68f, 0.16f, 0.17f, corner = 0.08f, thick = 0.012f)
            line(Color(0xFFC94F55), 0.56f to 0.71f, 0.56f to 0.78f, 0.012f)
            curve(Ink, 0.33f to 0.7f, 0.42f to 0.6f, 0.52f to 0.68f, 0.045f)
            curve(Ink, 0.52f to 0.68f, 0.6f to 0.73f, 0.69f to 0.65f, 0.045f)
        }
    }
}

private val Mouth = Color(0xFF5B2333)

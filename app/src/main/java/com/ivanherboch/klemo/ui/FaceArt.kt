package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.LongThing
import com.ivanherboch.klemo.content.Spread
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.Writing
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.random.Random

internal val Hue.color: Color
    get() = when (this) {
        Hue.RED -> Color(0xFFE64A3F)
        Hue.BLUE -> Color(0xFF2F6BE0)
        Hue.YELLOW -> Color(0xFFFFC633)
        Hue.GREEN -> Color(0xFF33AB6D)
    }

private val Ink = Color(0xFF22304F)
internal val Wood = Color(0xFFD79A5B)
internal val WoodDark = Color(0xFFB87B3F)
internal val WoodLight = Color(0xFFF3D3A8)

/** Jeton à compter : bleu, pour ne pas le confondre avec le rond rouge d'une syllabe. */
private val Token = Color(0xFF2F6BE0)

/** Les boucles de la cursive prennent beaucoup de place : on agrandit la lettre, puis on la remonte, car sa ligne laisse plus de vide en haut qu'en bas. */
private fun GraphicsLayerScope.centerCursive() {
    scaleX = 1.2f
    scaleY = 1.2f
    translationY = -0.105f * size.height
}

/** Dessine une carte : une photo, un objet modelé en 3D (voir [image]) ou du bois peint (voir [piece]) ; [paper] teinte le fond blanc des photos. */
@Composable
fun FaceArt(face: Face, modifier: Modifier = Modifier, paper: Color? = null): Unit = when (face) {
    is Face.Photo -> WordCatalog.byId[face.wordId]?.photo?.let { Picture(it, modifier, paper = paper) } ?: Unit
    is Face.Group -> GroupArt(face, modifier, paper)
    is Face.Digit -> FittedLetter(face.value.toString(), LetterStyle.UPPERCASE, modifier)
    is Face.NumberStrip -> StripArt(face.values.map { it.toString() }, face.missing, modifier)
    is Face.Figure -> Canvas(modifier) { inSquare { figure(face) } }
    is Face.Pencil -> Canvas(modifier) { pencil(face) }
    is Face.Necklace -> NecklaceArt(face, modifier)
    is Face.BallAt, is Face.Scene, is Face.Land, is Face.Plant, is Face.Mood, is Face.Instrument, Face.Ball, Face.NoiseBox -> Drawing(checkNotNull(face.image), modifier)
    is Face.Drawing -> face.image?.let { Drawing(it, modifier) } ?: Canvas(modifier) { inSquare { sign(face.sketch) } }
    is Face.Step -> face.image?.let { Drawing(it, modifier) } ?: FaceArt(face.tale.pictures[face.rank], modifier, paper)
    is Face.Letter -> FittedLetter(face.letter, face.writing.style, if (face.writing == Writing.CURSIVE) modifier.graphicsLayer { centerCursive() } else modifier)
    is Face.Label -> FittedLetter(face.text, LetterStyle.UPPERCASE, modifier)
    is Face.LetterStrip -> StripArt(face.letters, face.missing, modifier)
    is Face.Bars -> BarsArt(face, modifier)
    is Face.Mix -> Row(modifier, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        for ((thing, count) in face.things) ThingsArt(count, thing, Modifier.weight(1f).fillMaxHeight(), paper = paper)
    }
    is Face.HiddenBox -> HiddenBoxArt(face, modifier, paper)
    is Face.Shares -> SharesArt(face, modifier)
    is Face.Queue -> QueueArt(face, modifier)
    is Face.Track -> TrackArt(face, modifier)
    is Face.Assembly -> Canvas(modifier) { inSquare { assembly(face) } }
    is Face.PencilRow -> Canvas(modifier) { pencilRow(face.pencils) }
    is Face.Balance -> BalanceArt(face, modifier)
    is Face.Board -> Canvas(modifier) { inSquare { board(face) } }
    is Face.Arrows -> Canvas(modifier) { arrows(face.moves) }
    is Face.Part -> Canvas(modifier) { loosePart(face) }
    is Face.Page -> Postcard(modifier) { inSquare { page(face.book, face.number) } }
    is Face.Crowd -> CrowdArt(face, modifier, paper)
    is Face.Written -> WrittenArt(face.text, modifier)
    is Face.SoundPlace -> SoundPlaceArt(face, modifier)
    is Face.Ranked -> RankedArt(face, modifier)
    is Face.Dice -> DiceArt(face, modifier)
    is Face.Tens -> TensArt(face, modifier)
    is Face.Euros -> EurosArt(face, modifier)
    is Face.Ruler -> RulerArt(face, modifier)
    is Face.Chart -> ChartArt(face, modifier)
    is Face.Table -> Canvas(modifier) { inSquare { table(face) } }
    is Face.Dots -> Canvas(modifier) { inSquare { dots(face) } }
    is Face.Clock -> ClockArt(face, modifier)
    is Face.DatePage -> DatePageArt(face, modifier)
    is Face.MonthGrid -> MonthGridArt(face, modifier)
    is Face.Timeline -> TimelineArt(face, modifier, paper)
    is Face.RoomPlan -> Canvas(modifier) { inSquare { roomPlan(face.near) } }
    is Face.World -> Canvas(modifier) { world(face.continent) }
    is Face.OnMap -> Canvas(modifier) { worldWith(face.spot) }
    is Face.Flag -> Canvas(modifier) { flag(face.country) }
    is Face.Thermometer -> ThermometerArt(face, modifier)
    is Face.JointAt -> Canvas(modifier) { inSquare { jointOf(face.joint) } }
    is Face.Framed -> FramedArt(face, modifier)
}

/** Un paysage carré aux coins arrondis, entier quelle que soit la forme de la carte. */
@Composable
private fun Postcard(modifier: Modifier, draw: DrawScope.() -> Unit) = Box(modifier, contentAlignment = Alignment.Center) {
    Canvas(Modifier.aspectRatio(1f).fillMaxSize().clip(RoundedCornerShape(20.dp)), draw)
}

private val Writing.style: LetterStyle
    get() = when (this) {
        Writing.CAPITAL -> LetterStyle.UPPERCASE
        Writing.SCRIPT -> LetterStyle.SCRIPT
        Writing.CURSIVE -> LetterStyle.CURSIVE
    }

// ---- Collections ----

/** Cases occupées d'une grille, et leur léger décalage quand les objets sont posés sans ordre. */
private class Spots(val columns: Int, val rows: Int, val centers: List<Offset>)

/** [wide], [tall] : la carte où poser les objets est bien plus large que haute, ou l'inverse ; la grille la suit, pour qu'ils restent assez grands pour être comptés. */
private fun spotsFor(count: Int, arrangement: Spread, seed: Int, wide: Boolean, tall: Boolean, perRow: Int): Spots {
    fun grid(columns: Int, rows: Int, cells: List<Pair<Int, Int>>) = Spots(columns, rows, cells.map { (x, y) -> Offset(x + 0.5f, y + 0.5f) })
    return when {
        arrangement == Spread.DICE && count <= 6 -> {
            val corners = listOf(0 to 0, 2 to 2, 2 to 0, 0 to 2)
            when (count) {
                1 -> grid(3, 3, listOf(1 to 1))
                2 -> grid(3, 3, corners.take(2))
                3 -> grid(3, 3, corners.take(2) + (1 to 1))
                4 -> grid(3, 3, corners)
                5 -> grid(3, 3, corners + (1 to 1))
                else -> grid(3, 3, corners + listOf(0 to 1, 2 to 1))
            }
        }
        arrangement == Spread.LOOSE -> {
            val side = if (count <= 5) 3 else 4
            val columns = if (tall) side - 1 else side
            val random = Random(seed)
            val cells = (0 until columns * side).shuffled(random).take(count)
            fun shift() = random.nextFloat() * 0.24f - 0.12f
            val centers = cells.map { Offset(it % columns + 0.5f + shift(), it / columns + 0.5f + shift()) }
            // Tout le groupe est ramené au milieu : seul l'ordre des objets est laissé au hasard.
            val middle = Offset((centers.minOf { it.x } + centers.maxOf { it.x }) / 2f, (centers.minOf { it.y } + centers.maxOf { it.y }) / 2f)
            Spots(columns, side, centers.map { it - middle + Offset(columns / 2f, side / 2f) })
        }
        // Au-delà de six, des rangées de cinq, comme les doigts des mains ; de quatre sur une carte carrée, pour rester bien visibles.
        else -> {
            val columns = if (perRow > 0) perRow else if (tall && count <= 8) minOf(count, 2) else if (count <= 3) count else if (count <= 6) ceil(count / 2f).toInt() else if (wide) 5 else 4
            grid(columns, ceil(count / columns.toFloat()).toInt(), List(count) { it % columns to it / columns })
        }
    }
}

/** [visible] : objets montrés, parmi ceux de la collection ; les autres gardent leur place, vide. [perRow] : objets par rangée, sinon selon la place. */
@Composable
fun ThingsArt(
    count: Int,
    thing: Countable?,
    modifier: Modifier = Modifier,
    arrangement: Spread = Spread.ROWS,
    seed: Int = 0,
    paper: Color? = null,
    faded: IntRange = IntRange.EMPTY,
    visible: IntRange = 0 until count,
    perRow: Int = 0,
) {
    val photo = thing?.let { WordCatalog.byId.getValue(it.wordId).photo }?.let { rememberPhoto(it) }
    val tint = remember(paper) { paper?.let { ColorFilter.tint(it, BlendMode.Modulate) } }
    Canvas(modifier) {
        val spots = spotsFor(count, arrangement, seed, wide = size.width > size.height * 1.4f, tall = size.height > size.width * 1.3f, perRow)
        val cell = minOf(size.width / spots.columns, size.height / spots.rows)
        val origin = Offset((size.width - cell * spots.columns) / 2f, (size.height - cell * spots.rows) / 2f)
        val item = cell * 0.9f
        spots.centers.forEachIndexed { index, center ->
            if (index !in visible) return@forEachIndexed
            val at = origin + center * cell
            val alpha = if (index in faded) 0.2f else 1f
            if (photo == null) {
                counter(Token, at, item / 2f, alpha)
            } else {
                translate(at.x - item / 2f, at.y - item / 2f) { with(photo) { draw(Size(item, item), alpha, tint) } }
            }
        }
    }
}

@Composable
private fun GroupArt(face: Face.Group, modifier: Modifier, paper: Color?) {
    val gone = if (face.removed > 0) face.count - face.removed until face.count else IntRange.EMPTY
    if (face.added == 0) {
        ThingsArt(face.count, face.thing, modifier, face.arrangement, face.seed, paper, faded = gone)
        return
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        ThingsArt(face.count, face.thing, Modifier.weight(1.7f).fillMaxHeight(), face.arrangement, paper = paper, faded = gone)
        // Ce qu'on ajoute attend à part, sur son propre papier.
        Box(Modifier.weight(1f).fillMaxHeight(0.8f).numberTile(24.dp).padding(8.dp)) {
            ThingsArt(face.added, face.thing, Modifier.fillMaxSize(), face.arrangement, paper = KlemoVowelBg)
        }
    }
}

/** Une petite tuile bleu pâle, épaisse, pour un nombre ou une lettre. */
internal fun Modifier.numberTile(corner: Dp): Modifier =
    RoundedCornerShape(corner).let { thick(it, 4.dp, edgeOf(KlemoVowelBg)).clip(it).background(faceOf(KlemoVowelBg)) }

/** Une rangée de nombres ou de lettres, où celui de la place [missing] est à trouver. */
@Composable
private fun StripArt(marks: List<String>, missing: Int, modifier: Modifier) = FitInside(modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        marks.forEachIndexed { index, mark ->
            val tile = Modifier.size(width = 60.dp, height = 72.dp)
            if (index == missing) {
                Box(tile.dashedSlot(LocalKlemo.current.outlineStrong, corner = 16.dp, width = 3.dp))
            } else {
                Box(tile.numberTile(16.dp).padding(8.dp)) {
                    FittedLetter(mark, LetterStyle.UPPERCASE, Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun NecklaceArt(face: Face.Necklace, modifier: Modifier) {
    val string = LocalKlemo.current.outline
    val gap = LocalKlemo.current.outlineStrong
    Canvas(modifier) {
        val step = minOf(size.width / face.beads.size, size.height)
        val left = (size.width - step * face.beads.size) / 2f
        val y = size.height / 2f
        drawLine(string, Offset(0f, y), Offset(size.width, y), strokeWidth = step * 0.07f, cap = StrokeCap.Round)
        face.beads.forEachIndexed { index, bead ->
            val center = Offset(left + step * (index + 0.5f), y)
            if (index == face.missing) {
                drawCircle(Color.White, step * 0.44f, center)
                drawCircle(gap, step * 0.39f, center, style = Stroke(step * 0.06f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(step * 0.16f, step * 0.14f))))
            } else {
                marble(bead.color.color, center, step * 0.45f)
            }
        }
    }
}

// ---- Formes et crayons ----

/** Le contour d'une forme, au milieu du carré. [variant] : triangles et rectangles ne se ressemblent pas tous, l'enfant apprend la forme, pas une image. */
internal fun Square.formOutline(form: Form, variant: Int = 0): Path {
    fun corners(vararg points: Pair<Float, Float>) = roundedPolygon(points.map { (x, y) -> at(x, y) }, radius = 0.055f * side)
    return when (form) {
        Form.DISC -> Path().apply { addOval(Rect(at(0.5f, 0.5f), 0.37f * side)) }
        Form.SQUARE -> corners(0.19f to 0.19f, 0.81f to 0.19f, 0.81f to 0.81f, 0.19f to 0.81f)
        Form.RECTANGLE -> {
            val half = listOf(0.16f, 0.2f, 0.23f)[variant]
            corners(0.09f to 0.5f - half, 0.91f to 0.5f - half, 0.91f to 0.5f + half, 0.09f to 0.5f + half)
        }
        Form.TRIANGLE -> when (variant) {
            0 -> corners(0.5f to 0.1f, 0.89f to 0.77f, 0.11f to 0.77f)
            1 -> corners(0.16f to 0.13f, 0.87f to 0.82f, 0.16f to 0.82f)
            else -> corners(0.28f to 0.19f, 0.95f to 0.74f, 0.08f to 0.74f)
        }
    }
}

/** La lumière, elle, ne tourne pas avec la forme. */
internal fun Square.figure(face: Face.Figure) {
    val thick = 0.05f * side
    scope.translate(top = -thick * 0.6f) { piece(formOutline(face.form, face.variant).turned(face.turn.toFloat(), at(0.5f, 0.5f)), face.color.color, thick) }
}

/** Une chose dont on compare la longueur : elle part du bas, ou pend depuis le haut. */
internal fun DrawScope.pencil(face: Face.Pencil) = when (face.kind) {
    LongThing.PENCIL -> colouredPencil(face)
    LongThing.RIBBON -> ribbon(face)
    LongThing.SCARF -> scarf(face)
    LongThing.CATERPILLAR -> caterpillar(face)
}

/** Une punaise en haut : ce qui pend part toujours d'elle. */
private fun DrawScope.pin(width: Float) {
    drawCircle(Color(0xFF8D98B2), width * 0.17f, Offset(size.width / 2f, width * 0.24f))
    drawCircle(Color.White, width * 0.06f, Offset(size.width / 2f - width * 0.05f, width * 0.19f))
}

/** Un ruban de satin, fendu en bas. */
private fun DrawScope.ribbon(face: Face.Pencil) {
    val width = minOf(size.width * 0.42f, size.height * 0.15f)
    val left = (size.width - width) / 2f
    val foot = size.height * face.length
    val color = face.color.color
    val band = Path().apply {
        moveTo(left, 0f)
        lineTo(left + width, 0f)
        lineTo(left + width, foot)
        lineTo(left + width / 2f, foot - width * 0.5f)
        lineTo(left, foot)
        close()
    }
    drawPath(band, Brush.horizontalGradient(listOf(color.lit(0.1f), color.lit(0.45f), color, color.deep(0.16f)), left, left + width))
    for (x in listOf(0.12f, 0.88f)) drawLine(color.deep(0.2f), Offset(left + width * x, 0f), Offset(left + width * x, foot - width * 0.22f), width * 0.035f)
    pin(width)
}

/** Une écharpe tricotée, avec ses rayures et ses franges. */
private fun DrawScope.scarf(face: Face.Pencil) {
    val width = minOf(size.width * 0.5f, size.height * 0.19f)
    val left = (size.width - width) / 2f
    val foot = size.height * face.length
    val fringe = width * 0.34f
    val color = face.color.color
    for (i in 0..5) {
        val x = left + width * (0.1f + i * 0.16f)
        drawLine(if (i % 2 == 0) color.deep(0.12f) else Color.White, Offset(x, foot - fringe * 1.2f), Offset(x, foot - width * 0.05f), width * 0.1f, StrokeCap.Round)
    }
    val wool = Path().apply { addRoundRect(RoundRect(Rect(left, 0f, left + width, foot - fringe), CornerRadius(width * 0.14f))) }
    drawPath(wool, Brush.horizontalGradient(listOf(color.lit(0.18f), color, color.deep(0.2f)), left, left + width))
    clipPath(wool) {
        var y = width * 0.62f
        while (y < foot) {
            drawRect(Color.White.copy(alpha = 0.92f), Offset(left, y), Size(width, width * 0.16f))
            drawRect(Color.White.copy(alpha = 0.92f), Offset(left, y + width * 0.26f), Size(width, width * 0.07f))
            y += width * 0.95f
        }
        // Les côtes du tricot.
        for (i in 1..5) drawLine(Ink.copy(alpha = 0.07f), Offset(left + width * i / 6f, 0f), Offset(left + width * i / 6f, foot), width * 0.03f)
    }
    pin(width)
}

/** Une chenille qui grimpe : des boules, et une tête qui sourit en haut. */
private fun DrawScope.caterpillar(face: Face.Pencil) {
    val head = minOf(size.width * 0.27f, size.height * 0.1f)
    val body = head * 0.86f
    val middle = size.width / 2f
    val top = size.height * (1f - face.length) + head * 1.35f
    val foot = size.height - body
    val rings = ((foot - top - head * 0.6f) / (body * 1.15f)).roundToInt().coerceAtLeast(1)
    val color = face.color.color
    for (i in 0..rings) {
        val y = foot + (top + head * 0.9f - foot) * i / rings
        for (side in listOf(-1, 1)) drawCircle(color.deep(0.35f), body * 0.2f, Offset(middle + side * body * 0.98f, y + body * 0.25f))
        marble(if (i % 2 == 0) color else color.lit(0.3f), Offset(middle, y), body)
    }
    for (side in listOf(-1, 1)) {
        drawLine(color.deep(0.4f), Offset(middle + side * head * 0.35f, top - head * 0.7f), Offset(middle + side * head * 0.62f, top - head * 1.18f), head * 0.12f, StrokeCap.Round)
        drawCircle(color.deep(0.4f), head * 0.15f, Offset(middle + side * head * 0.62f, top - head * 1.18f))
    }
    marble(color, Offset(middle, top), head)
    for (side in listOf(-1, 1)) {
        drawCircle(Color.White, head * 0.24f, Offset(middle + side * head * 0.36f, top - head * 0.12f))
        drawCircle(Ink, head * 0.13f, Offset(middle + side * head * 0.33f, top - head * 0.1f))
    }
    drawArc(Ink, 25f, 130f, false, Offset(middle - head * 0.34f, top - head * 0.14f), Size(head * 0.68f, head * 0.62f), style = Stroke(head * 0.1f, cap = StrokeCap.Round))
}

/** Un crayon de couleur à six pans, sa mine taillée et sa gomme rose. */
private fun DrawScope.colouredPencil(face: Face.Pencil) {
    val width = minOf(size.width * 0.46f, size.height * 0.17f)
    val left = (size.width - width) / 2f
    val top = size.height * (1f - face.length)
    val shoulder = top + width * 1.05f
    val color = face.color.color
    val foot = size.height
    val eraser = width * 0.42f
    val ring = width * 0.3f
    val wood = foot - eraser - ring
    fun x(share: Float) = left + width * share
    fun shape(vararg points: Pair<Float, Float>) = Path().apply {
        points.forEachIndexed { i, (px, py) -> if (i == 0) moveTo(px, py) else lineTo(px, py) }
        close()
    }
    // Le bois taillé, clair à gauche, et la mine.
    val tip = size.width / 2f
    val scallop = width * 0.2f
    drawPath(shape(tip to top, x(1f) to shoulder, x(1f) to shoulder + scallop, x(0f) to shoulder + scallop, x(0f) to shoulder), Brush.horizontalGradient(listOf(WoodLight.lit(0.35f), WoodLight, Wood), x(0f), x(1f)))
    val lead = 0.36f
    fun cone(share: Float) = top + (shoulder - top) * share
    drawPath(roundedPolygon(listOf(Offset(tip, top), Offset(tip + width * lead / 2f, cone(lead)), Offset(tip - width * lead / 2f, cone(lead))), width * 0.06f), color.deep(0.06f))
    // Trois pans, dont la peinture est festonnée par la taille.
    for ((i, tone) in listOf(color.lit(0.28f), color, color.deep(0.2f)).withIndex()) {
        val (from, to) = x(i / 3f) to x((i + 1) / 3f)
        val side = Path().apply {
            moveTo(from, shoulder)
            quadraticTo((from + to) / 2f, shoulder + scallop, to, shoulder)
            lineTo(to, wood)
            lineTo(from, wood)
            close()
        }
        drawPath(side, tone)
    }
    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFFFC3D0), Color(0xFFF58CA5)), x(0f), x(1f)), Offset(left, foot - eraser * 1.5f), Size(width, eraser * 1.5f), CornerRadius(width * 0.24f))
    drawRect(Brush.horizontalGradient(listOf(Color(0xFFF1F4FA), Color(0xFFB9C2D6), Color(0xFF97A2BB)), x(0f), x(1f)), Offset(left, wood), Size(width, ring))
    drawLine(Color(0xFF8D98B2), Offset(left, wood + ring / 2f), Offset(left + width, wood + ring / 2f), strokeWidth = ring * 0.12f)
}

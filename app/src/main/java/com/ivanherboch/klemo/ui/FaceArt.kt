package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.Place
import com.ivanherboch.klemo.content.PlaceFamily
import com.ivanherboch.klemo.content.Spread
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.Writing
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import kotlin.math.ceil
import kotlin.random.Random

internal val Hue.color: Color
    get() = when (this) {
        Hue.RED -> Color(0xFFE4573D)
        Hue.BLUE -> Color(0xFF2F62D9)
        Hue.YELLOW -> Color(0xFFFFC940)
        Hue.GREEN -> Color(0xFF2FA36B)
    }

internal val Wood = Color(0xFFD79A5B)
internal val WoodDark = Color(0xFFB87B3F)
internal val WoodLight = Color(0xFFF3D3A8)

/** Jeton à compter : bleu, pour ne pas le confondre avec le rond rouge d'une syllabe. */
private val Token = Color(0xFF2F62D9)

/** Dessine une carte, en aplats ; [paper] teinte le fond blanc des photos. */
@Composable
fun FaceArt(face: Face, modifier: Modifier = Modifier, paper: Color? = null) = when (face) {
    is Face.Photo -> WordCatalog.byId[face.wordId]?.photo?.let { Picture(it, modifier, paper = paper) } ?: Unit
    is Face.Group -> GroupArt(face, modifier, paper)
    is Face.Digit -> FittedLetter(face.value.toString(), LetterStyle.UPPERCASE, modifier)
    is Face.NumberStrip -> StripArt(face.values.map { it.toString() }, face.missing, modifier)
    is Face.Figure -> Canvas(modifier) { inSquare { figure(face) } }
    is Face.Pencil -> Canvas(modifier) { pencil(face) }
    is Face.Necklace -> NecklaceArt(face, modifier)
    is Face.BallAt -> Canvas(modifier) { inSquare { ballAt(face.place) } }
    is Face.Scene -> Postcard(modifier) { scene(face.moment) }
    // Les grandes boucles de la cursive prennent beaucoup de place : sans cela, un « a » y serait minuscule.
    is Face.Letter -> FittedLetter(face.letter, face.writing.style, if (face.writing == Writing.CURSIVE) modifier.scale(1.2f) else modifier)
    is Face.Label -> FittedLetter(face.text, LetterStyle.UPPERCASE, modifier)
    is Face.LetterStrip -> StripArt(face.letters, face.missing, modifier)
    is Face.HiddenBox -> HiddenBoxArt(face, modifier, paper)
    is Face.Shares -> SharesArt(face, modifier)
    is Face.Queue -> QueueArt(face, modifier)
    is Face.Track -> TrackArt(face, modifier)
    is Face.Assembly -> Canvas(modifier) { inSquare { assembly(face) } }
    is Face.PencilRow -> Canvas(modifier) { pencilRow(face.pencils) }
    is Face.Balance -> BalanceArt(face, modifier)
    is Face.Step -> Canvas(modifier) { inSquare { step(face) } }
    is Face.Board -> Canvas(modifier) { inSquare { board(face) } }
    is Face.Arrows -> Canvas(modifier) { arrows(face.moves) }
    is Face.Land -> Postcard(modifier) { inSquare { landscape(face.landscape) } }
    is Face.Plant -> Canvas(modifier) { inSquare { plant(face.part) } }
    is Face.Mood -> Canvas(modifier) { inSquare { mood(face.emotion) } }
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

private fun spotsFor(count: Int, arrangement: Spread, seed: Int, wide: Boolean, perRow: Int): Spots {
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
            val random = Random(seed)
            val cells = (0 until side * side).shuffled(random).take(count)
            fun shift() = random.nextFloat() * 0.24f - 0.12f
            val centers = cells.map { Offset(it % side + 0.5f + shift(), it / side + 0.5f + shift()) }
            // Tout le groupe est ramené au milieu : seul l'ordre des objets est laissé au hasard.
            val middle = Offset((centers.minOf { it.x } + centers.maxOf { it.x }) / 2f, (centers.minOf { it.y } + centers.maxOf { it.y }) / 2f)
            Spots(side, side, centers.map { it - middle + Offset(side / 2f, side / 2f) })
        }
        // Au-delà de six, des rangées de cinq, comme les doigts des mains ; de quatre sur une carte carrée, pour rester bien visibles.
        else -> {
            val columns = if (perRow > 0) perRow else if (count <= 3) count else if (count <= 6) ceil(count / 2f).toInt() else if (wide) 5 else 4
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
        val spots = spotsFor(count, arrangement, seed, wide = size.width > size.height * 1.4f, perRow)
        val cell = minOf(size.width / spots.columns, size.height / spots.rows)
        val origin = Offset((size.width - cell * spots.columns) / 2f, (size.height - cell * spots.rows) / 2f)
        val item = cell * 0.9f
        spots.centers.forEachIndexed { index, center ->
            if (index !in visible) return@forEachIndexed
            val at = origin + center * cell
            val alpha = if (index in faded) 0.2f else 1f
            if (photo == null) {
                drawCircle(Token, item / 2f, at, alpha = alpha)
            } else {
                translate(at.x - item / 2f, at.y - item / 2f) { with(photo) { draw(Size(item, item), alpha, tint) } }
            }
        }
    }
}

@Composable
private fun GroupArt(face: Face.Group, modifier: Modifier, paper: Color?) {
    if (face.added == 0) {
        val gone = if (face.removed > 0) face.count - face.removed until face.count else IntRange.EMPTY
        ThingsArt(face.count, face.thing, modifier, face.arrangement, face.seed, paper, faded = gone)
        return
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        ThingsArt(face.count, face.thing, Modifier.weight(1.7f).fillMaxHeight(), face.arrangement, paper = paper)
        // Ce qu'on ajoute attend à part, sur son propre papier.
        Box(Modifier.weight(1f).fillMaxHeight(0.8f).clip(RoundedCornerShape(24.dp)).background(KlemoVowelBg).padding(8.dp)) {
            ThingsArt(face.added, face.thing, Modifier.fillMaxSize(), face.arrangement, paper = KlemoVowelBg)
        }
    }
}

/** Une rangée de nombres ou de lettres, où celui de la place [missing] est à trouver. */
@Composable
private fun StripArt(marks: List<String>, missing: Int, modifier: Modifier) = FitInside(modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        marks.forEachIndexed { index, mark ->
            val tile = Modifier.size(width = 60.dp, height = 72.dp)
            if (index == missing) {
                Box(tile.dashedSlot(LocalKlemo.current.outlineStrong, corner = 16.dp, width = 3.dp))
            } else {
                Box(tile.clip(RoundedCornerShape(16.dp)).background(KlemoVowelBg).padding(8.dp)) {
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
        drawLine(string, Offset(0f, y), Offset(size.width, y), strokeWidth = step * 0.08f, cap = StrokeCap.Round)
        face.beads.forEachIndexed { index, bead ->
            val center = Offset(left + step * (index + 0.5f), y)
            if (index == face.missing) {
                drawCircle(Color.White, step * 0.44f, center)
                drawCircle(gap, step * 0.39f, center, style = Stroke(step * 0.06f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(step * 0.16f, step * 0.14f))))
            } else {
                drawCircle(bead.color.color, step * 0.42f, center)
            }
        }
    }
}

// ---- Formes et crayons ----

/** Dessine dans le plus grand carré centré ; [draw] y travaille de 0 à 1. */
internal inline fun DrawScope.inSquare(draw: Square.() -> Unit) {
    val side = size.minDimension
    Square(this, side, Offset((size.width - side) / 2f, (size.height - side) / 2f)).draw()
}

internal class Square(val scope: DrawScope, val side: Float, val origin: Offset) {
    fun at(x: Float, y: Float) = Offset(origin.x + x * side, origin.y + y * side)

    fun rect(color: Color, x: Float, y: Float, width: Float, height: Float, corner: Float = 0.02f) =
        scope.drawRoundRect(color, at(x, y), Size(width * side, height * side), CornerRadius(corner * side))

    fun circle(color: Color, x: Float, y: Float, radius: Float) = scope.drawCircle(color, radius * side, at(x, y))

    fun polygon(color: Color, vararg points: Pair<Float, Float>) {
        val path = Path().apply {
            points.forEachIndexed { index, (x, y) -> at(x, y).let { if (index == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
            close()
        }
        scope.drawPath(path, color)
        // Des sommets à peine adoucis : on doit pouvoir les compter.
        scope.drawPath(path, color, style = Stroke(0.025f * side, join = StrokeJoin.Round))
    }
}

/** Triangles et rectangles ne se ressemblent pas tous : l'enfant apprend la forme, pas une image. */
private fun Square.figure(face: Face.Figure) = scope.rotate(face.turn.toFloat(), at(0.5f, 0.5f)) {
    val color = face.color.color
    when (face.form) {
        Form.DISC -> circle(color, 0.5f, 0.5f, 0.36f)
        Form.SQUARE -> polygon(color, 0.2f to 0.2f, 0.8f to 0.2f, 0.8f to 0.8f, 0.2f to 0.8f)
        Form.RECTANGLE -> {
            val half = listOf(0.15f, 0.19f, 0.22f)[face.variant]
            polygon(color, 0.1f to 0.5f - half, 0.9f to 0.5f - half, 0.9f to 0.5f + half, 0.1f to 0.5f + half)
        }
        Form.TRIANGLE -> when (face.variant) {
            0 -> polygon(color, 0.5f to 0.12f, 0.87f to 0.76f, 0.13f to 0.76f)
            1 -> polygon(color, 0.18f to 0.16f, 0.84f to 0.8f, 0.18f to 0.8f)
            else -> polygon(color, 0.28f to 0.22f, 0.92f to 0.72f, 0.1f to 0.72f)
        }
    }
}

internal fun DrawScope.pencil(face: Face.Pencil) {
    val width = minOf(size.width * 0.42f, size.height * 0.16f)
    val left = (size.width - width) / 2f
    val top = size.height * (1f - face.length)
    val shoulder = top + width * 1.1f
    val color = face.color.color
    fun cone(from: Float, tint: Color) = drawPath(
        Path().apply {
            val half = width / 2f * (from - top) / (shoulder - top)
            moveTo(size.width / 2f, top)
            lineTo(size.width / 2f + half, from)
            lineTo(size.width / 2f - half, from)
            close()
        },
        tint,
    )
    cone(shoulder, WoodLight)
    cone(top + (shoulder - top) * 0.36f, color)
    drawRoundRect(color, Offset(left, shoulder), Size(width, size.height - shoulder), CornerRadius(width * 0.12f))
    drawRect(Color.White, Offset(left + width * 0.3f, shoulder), Size(width * 0.1f, size.height - shoulder), alpha = 0.45f)
}

// ---- Espace et temps ----

private fun Square.ball(x: Float, y: Float) {
    val radius = 0.125f
    circle(Color(0xFFE4573D), x, y, radius)
    val center = at(x, y)
    scope.clipRect(center.x - radius * side, center.y - 0.032f * side, center.x + radius * side, center.y + 0.032f * side) { circle(Color.White, x, y, radius) }
}

private fun Square.ballAt(place: Place) {
    when (place.family) {
        PlaceFamily.TABLE -> {
            rect(WoodDark, 0.16f, 0.46f, 0.07f, 0.44f)
            rect(WoodDark, 0.57f, 0.46f, 0.07f, 0.44f)
            rect(Wood, 0.08f, 0.4f, 0.64f, 0.09f, corner = 0.03f)
            when (place) {
                Place.ON -> ball(0.4f, 0.275f)
                Place.UNDER -> ball(0.4f, 0.775f)
                else -> ball(0.86f, 0.775f)
            }
        }
        PlaceFamily.BOX -> {
            if (place == Place.BEHIND) ball(0.82f, 0.5f)
            // Le fond de la boîte se voit au-dessus de la face avant : la balle peut être posée entre les deux.
            polygon(WoodDark, 0.24f to 0.34f, 0.76f to 0.34f, 0.8f to 0.5f, 0.2f to 0.5f)
            if (place == Place.IN) ball(0.5f, 0.4f)
            rect(Wood, 0.185f, 0.49f, 0.63f, 0.36f)
            if (place == Place.IN_FRONT) ball(0.42f, 0.79f)
        }
        // Une boîte étroite, bien au milieu : seul le côté change.
        PlaceFamily.SIDES -> {
            rect(Wood, 0.34f, 0.46f, 0.32f, 0.34f)
            rect(WoodDark, 0.31f, 0.4f, 0.38f, 0.09f)
            ball(if (place == Place.LEFT) 0.15f else 0.85f, 0.675f)
        }
    }
}

internal val SkyDay = Color(0xFFBFE3FA)
private val SkyNight = Color(0xFF2B3566)
internal val Grass = Color(0xFF8CCB78)
internal val Snow = Color(0xFFF2F7FC)
internal val SunYellow = Color(0xFFFFC940)

private fun DrawScope.scene(moment: Moment) = inSquare {
    fun ground(color: Color) = rect(color, 0f, 0.76f, 1f, 0.24f, corner = 0f)
    fun sun(x: Float, y: Float, radius: Float) = circle(SunYellow, x, y, radius)
    fun house() {
        rect(Color(0xFFFFF3DC), 0.3f, 0.52f, 0.4f, 0.28f)
        polygon(Color(0xFFE4573D), 0.24f to 0.53f, 0.5f to 0.32f, 0.76f to 0.53f)
        rect(WoodDark, 0.45f, 0.64f, 0.1f, 0.16f)
    }
    fun tree(crown: Color?) {
        rect(WoodDark, 0.46f, if (crown == null) 0.4f else 0.46f, 0.08f, if (crown == null) 0.44f else 0.38f)
        if (crown == null) {
            for ((x, y) in listOf(0.26f to 0.3f, 0.74f to 0.3f, 0.5f to 0.18f, 0.34f to 0.46f, 0.68f to 0.46f)) {
                scope.drawLine(WoodDark, at(0.5f, minOf(0.62f, y + 0.24f)), at(x, y), strokeWidth = 0.035f * side, cap = StrokeCap.Round)
            }
        } else {
            for ((x, y) in listOf(0.34f to 0.42f, 0.66f to 0.42f, 0.5f to 0.28f)) circle(crown, x, y, 0.19f)
        }
    }
    fun dots(color: Color, radius: Float, vararg points: Pair<Float, Float>) = points.forEach { (x, y) -> circle(color, x, y, radius) }

    when (moment) {
        Moment.DAY -> {
            scope.drawRect(SkyDay)
            sun(0.8f, 0.2f, 0.12f)
            ground(Grass)
            house()
        }
        Moment.NIGHT -> {
            scope.drawRect(SkyNight)
            circle(Color(0xFFFFF0BF), 0.78f, 0.22f, 0.12f)
            circle(SkyNight, 0.72f, 0.18f, 0.105f)
            dots(Color.White, 0.014f, 0.14f to 0.16f, 0.32f to 0.1f, 0.5f to 0.2f, 0.12f to 0.42f, 0.9f to 0.46f, 0.6f to 0.08f)
            ground(Color(0xFF3F5B57))
            house()
            rect(SunYellow, 0.34f, 0.58f, 0.08f, 0.08f)
        }
        Moment.SPRING -> {
            scope.drawRect(SkyDay)
            ground(Grass)
            tree(Color(0xFFF7B6CF))
            dots(Color.White, 0.022f, 0.3f to 0.36f, 0.42f to 0.46f, 0.52f to 0.24f, 0.62f to 0.36f, 0.72f to 0.46f, 0.4f to 0.28f)
            dots(Color(0xFFE4573D), 0.03f, 0.16f to 0.86f, 0.78f to 0.9f)
            dots(SunYellow, 0.03f, 0.3f to 0.92f, 0.9f to 0.83f)
        }
        Moment.SUMMER -> {
            scope.drawRect(SkyDay)
            sun(0.86f, 0.14f, 0.12f)
            ground(Grass)
            tree(Color(0xFF3F9E57))
        }
        Moment.AUTUMN -> {
            scope.drawRect(Color(0xFFDCE6EC))
            ground(Color(0xFFC9B07A))
            tree(Color(0xFFE88A34))
            dots(Color(0xFFD9622B), 0.028f, 0.16f to 0.62f, 0.8f to 0.68f, 0.24f to 0.86f, 0.4f to 0.92f, 0.66f to 0.88f, 0.84f to 0.92f)
            dots(SunYellow, 0.028f, 0.28f to 0.72f, 0.72f to 0.78f, 0.12f to 0.93f, 0.55f to 0.95f)
        }
        Moment.WINTER -> {
            scope.drawRect(Color(0xFFA9C3DC))
            ground(Color(0xFFDDE9F5))
            tree(null)
            dots(Snow, 0.022f, 0.14f to 0.14f, 0.36f to 0.08f, 0.62f to 0.1f, 0.86f to 0.2f, 0.1f to 0.44f, 0.88f to 0.5f, 0.2f to 0.64f, 0.78f to 0.66f, 0.5f to 0.06f)
        }
    }
}

/** Les nombres et les formes en petit, pour la carte de l'accueil : un dé et deux formes, au-dessous ou à côté. */
@Composable
fun NumbersArt(modifier: Modifier = Modifier) = FitInside(modifier) {
    val die: @Composable () -> Unit = {
        Box(Modifier.size(96.dp).clip(RoundedCornerShape(26.dp)).background(Color.White).padding(12.dp)) {
            ThingsArt(3, null, Modifier.fillMaxSize(), Spread.DICE)
        }
    }
    val forms: @Composable (Modifier) -> Unit = { m ->
        Canvas(m) {
            val row = size.width > size.height
            val half = if (row) Size(size.width / 2f, size.height) else Size(size.width, size.height / 2f)
            drawFigure(Face.Figure(Form.TRIANGLE, Hue.YELLOW), half)
            translate(if (row) half.width else 0f, if (row) 0f else half.height) { drawFigure(Face.Figure(Form.SQUARE, Hue.GREEN), half) }
        }
    }
    if (LocalIsTwoPane.current) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            die()
            forms(Modifier.size(width = 48.dp, height = 96.dp))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            die()
            forms(Modifier.size(width = 96.dp, height = 44.dp))
        }
    }
}

private fun DrawScope.drawFigure(face: Face.Figure, area: Size) {
    val side = area.minDimension * 1.2f
    Square(this, side, Offset((area.width - side) / 2f, (area.height - side) / 2f)).figure(face)
}

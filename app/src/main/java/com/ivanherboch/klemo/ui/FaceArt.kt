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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Hue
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
        Hue.RED -> Color(0xFFE64A3F)
        Hue.BLUE -> Color(0xFF2F6BE0)
        Hue.YELLOW -> Color(0xFFFFC633)
        Hue.GREEN -> Color(0xFF33AB6D)
    }

internal val Wood = Color(0xFFD79A5B)
internal val WoodDark = Color(0xFFB87B3F)
internal val WoodLight = Color(0xFFF3D3A8)

/** Jeton à compter : bleu, pour ne pas le confondre avec le rond rouge d'une syllabe. */
private val Token = Color(0xFF2F6BE0)

/** Dessine une carte, en jouets de bois peint (voir [piece]) ; [paper] teinte le fond blanc des photos. */
@Composable
fun FaceArt(face: Face, modifier: Modifier = Modifier, paper: Color? = null): Unit = when (face) {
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
    is Face.Step -> face.tale.pictures.getOrNull(face.rank)?.let { FaceArt(it, modifier, paper) } ?: Canvas(modifier) { inSquare { step(face) } }
    is Face.Board -> Canvas(modifier) { inSquare { board(face) } }
    is Face.Arrows -> Canvas(modifier) { arrows(face.moves) }
    is Face.Land -> Postcard(modifier) { inSquare { landscape(face.landscape) } }
    is Face.Plant -> Canvas(modifier) { inSquare { plant(face.part) } }
    is Face.Mood -> Canvas(modifier) { inSquare { mood(face.emotion) } }
    is Face.Part -> Canvas(modifier) { loosePart(face) }
    Face.Ball -> Canvas(modifier) { inSquare { stripedBall(0.5f, 0.48f, radius = 0.44f) } }
    is Face.Instrument -> InstrumentArt(face.kind, modifier)
    Face.NoiseBox -> Canvas(modifier) { inSquare { noiseBox() } }
    is Face.Page -> Postcard(modifier) { inSquare { page(face.book, face.number) } }
    is Face.Drawing -> Canvas(modifier) { inSquare { sketch(face.sketch) } }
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
    is Face.RoomPlan -> Canvas(modifier) { inSquare { roomPlan(face.near) } }
    is Face.World -> Canvas(modifier) { world(face.continent) }
    is Face.OnMap -> Canvas(modifier) { worldWith(face.spot) }
    is Face.Flag -> Canvas(modifier) { flag(face.country) }
    is Face.Thermometer -> Canvas(modifier) { inSquare { thermometer(face.heat) } }
    is Face.JointAt -> Canvas(modifier) { inSquare { puppet(face.joint) } }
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

/** Un crayon de couleur à six pans, sa mine taillée et sa gomme rose. */
internal fun DrawScope.pencil(face: Face.Pencil) {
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

// ---- Espace et temps ----

/** Une balle rouge à bande blanche. */
internal fun Square.stripedBall(x: Float, y: Float, radius: Float = 0.13f) {
    ball(Hue.RED.color, x, y, radius, shadow = true)
    val band = Path().apply {
        val (left, right) = at(x - radius * 0.97f, y - radius * 0.24f) to at(x + radius * 0.97f, y - radius * 0.24f)
        val sag = radius * side * 0.42f
        moveTo(left.x, left.y)
        quadraticTo(at(x, y).x, left.y + sag, right.x, right.y)
        lineTo(right.x, right.y + radius * side * 0.42f)
        quadraticTo(at(x, y).x, left.y + sag * 2.1f, left.x, left.y + radius * side * 0.42f)
        close()
    }
    val round = Path().apply { addOval(Rect(at(x, y), radius * side)) }
    scope.clipPath(round) { drawPath(band, Color.White, alpha = 0.94f) }
    scope.glint(at(x - radius * 0.38f, y - radius * 0.5f), radius * side)
}

private val Cardboard = Color(0xFFDDA468)

/** Une table de bois, un peu à gauche : il reste de la place à côté. [under] : ce qui est dessous, derrière ses pieds. */
internal inline fun Square.table(under: Square.() -> Unit = {}) {
    oval(Color(0xFF232A4D), 0.42f, 0.905f, 0.72f, 0.07f, alpha = 0.10f)
    under()
    for (x in listOf(0.14f, 0.6f)) block(WoodDark, x, 0.46f, 0.075f, 0.43f, thick = 0.012f)
    block(Wood, 0.05f, 0.38f, 0.7f, 0.075f, corner = 0.035f, thick = 0.035f)
    line(WoodLight, 0.14f to 0.41f, 0.42f to 0.41f, 0.012f, alpha = 0.8f)
}

private fun Square.ballAt(place: Place) {
    when (place.family) {
        PlaceFamily.TABLE -> {
            table { if (place == Place.UNDER) stripedBall(0.4f, 0.765f) }
            when (place) {
                Place.ON -> stripedBall(0.4f, 0.25f)
                Place.UNDER -> Unit
                else -> stripedBall(0.87f, 0.765f, radius = 0.12f)
            }
        }
        PlaceFamily.BOX -> {
            oval(Color(0xFF232A4D), 0.5f, 0.88f, 0.78f, 0.08f, alpha = 0.10f)
            if (place == Place.BEHIND) stripedBall(0.84f, 0.47f)
            openBoxBack()
            if (place == Place.IN) stripedBall(0.5f, 0.4f)
            openBoxFront()
            polygon(Cardboard.deep(0.1f), 0.815f to 0.49f, 0.76f to 0.32f, 0.86f to 0.36f, 0.925f to 0.53f, alpha = if (place == Place.BEHIND) 0f else 1f)
            if (place == Place.IN_FRONT) stripedBall(0.42f, 0.79f)
        }
        // Une boîte étroite, bien au milieu : seul le côté change.
        PlaceFamily.SIDES -> {
            oval(Color(0xFF232A4D), 0.5f, 0.83f, 0.42f, 0.06f, alpha = 0.10f)
            closedCarton(0.33f, 0.38f, 0.34f, 0.43f)
            stripedBall(if (place == Place.LEFT) 0.15f else 0.85f, 0.68f)
        }
        PlaceFamily.HEIGHT -> {
            oval(Grass, 0.5f, 0.91f, 0.94f, 0.13f)
            tree(0.46f, 0.92f, 1.16f, Color(0xFF3FA65E))
            if (place == Place.HIGH) stripedBall(0.46f, 0.23f, radius = 0.12f) else stripedBall(0.68f, 0.83f, radius = 0.12f)
        }
        // La maison ne bouge pas : seule la balle s'éloigne.
        PlaceFamily.DISTANCE -> {
            oval(Grass, 0.5f, 0.83f, 0.99f, 0.17f)
            cottage(0.22f, 0.84f, 0.78f)
            stripedBall(if (place == Place.NEAR) 0.52f else 0.9f, 0.77f, radius = 0.085f)
        }
        PlaceFamily.ROW -> {
            oval(Grass, 0.5f, 0.83f, 0.99f, 0.17f)
            for (x in listOf(0.18f, 0.61f)) tree(x, 0.84f, 0.56f, Color(0xFF3FA65E))
            stripedBall(if (place == Place.BETWEEN) 0.395f else 0.885f, 0.77f, radius = 0.09f)
        }
    }
}

/** Le fond de la boîte ouverte se voit au-dessus de sa face avant : la balle peut être posée entre les deux. */
internal fun Square.openBoxBack() = polygon(Cardboard.deep(0.42f), 0.24f to 0.32f, 0.76f to 0.32f, 0.815f to 0.5f, 0.185f to 0.5f)

/** La face avant et le rabat de gauche. */
internal fun Square.openBoxFront() {
    carton(0.185f, 0.48f, 0.63f, 0.38f)
    polygon(Cardboard.lit(0.16f), 0.185f to 0.49f, 0.24f to 0.32f, 0.14f to 0.36f, 0.075f to 0.53f)
}

/** La face avant d'un carton, avec sa petite étiquette. */
private fun Square.carton(x: Float, y: Float, width: Float, height: Float) {
    block(Cardboard, x, y, width, height, corner = 0.02f, thick = 0.02f)
    rect(Color.White, x + width * 0.62f, y + height * 0.58f, width * 0.24f, height * 0.22f, corner = 0.012f, alpha = 0.75f)
}

/** Un carton fermé par son ruban. */
internal fun Square.closedCarton(x: Float, y: Float, width: Float, height: Float) {
    val lid = height * 0.24f
    carton(x + width * 0.04f, y + lid * 0.8f, width * 0.92f, height - lid * 0.8f)
    block(Cardboard.lit(0.1f), x, y, width, lid, corner = 0.02f, thick = 0.018f)
    rect(WoodLight, x + width * 0.42f, y, width * 0.16f, height * 0.56f, corner = 0.008f)
}

/** Un gros dé de bois blanc, sur le trois. */
@Composable
fun DieArt(modifier: Modifier = Modifier) = Canvas(modifier) {
    inSquare {
        scope.rotate(-7f, at(0.5f, 0.5f)) {
            block(Color.White, 0.06f, 0.04f, 0.88f, 0.86f, corner = 0.24f, thick = 0.07f, shadow = true)
            for ((x, y) in listOf(0.28f to 0.25f, 0.5f to 0.47f, 0.72f to 0.69f)) {
                circle(Token.deep(0.3f), x, y, 0.1f)
                circle(Token, x + 0.006f, y + 0.012f, 0.09f)
            }
        }
    }
}

/** Les nombres et les formes en petit, pour la carte de l'accueil : un gros dé et deux formes, au-dessous ou à côté. */
@Composable
fun NumbersArt(modifier: Modifier = Modifier) = FitInside(modifier) {
    val forms: @Composable (Modifier) -> Unit = { m ->
        Canvas(m) {
            val row = size.width > size.height
            val half = if (row) Size(size.width / 2f, size.height) else Size(size.width, size.height / 2f)
            drawFigure(Face.Figure(Form.TRIANGLE, Hue.YELLOW, turn = -8), half)
            translate(if (row) half.width else 0f, if (row) 0f else half.height) { drawFigure(Face.Figure(Form.SQUARE, Hue.GREEN, turn = 9), half) }
        }
    }
    if (LocalIsTwoPane.current) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            DieArt(Modifier.size(104.dp))
            forms(Modifier.size(width = 52.dp, height = 104.dp))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            DieArt(Modifier.size(104.dp))
            forms(Modifier.size(width = 108.dp, height = 52.dp))
        }
    }
}

private fun DrawScope.drawFigure(face: Face.Figure, area: Size) {
    val side = area.minDimension * 1.2f
    Square(this, side, Offset((area.width - side) / 2f, (area.height - side) / 2f)).figure(face)
}

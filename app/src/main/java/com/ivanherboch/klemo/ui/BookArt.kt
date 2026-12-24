package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import com.ivanherboch.klemo.content.Book
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Tale

// Les albums de Léo : trois pages par histoire. Le héros est toujours le même, au milieu et bien visible ; le décor dit où il est.

private val Ink = Color(0xFF22304F)
private val Mud = Color(0xFF8A5A33)
private val Rainy = Color(0xFF7FA3C4)
private val Tiles = Color(0xFFCDEBF2)
private val Parquet = Color(0xFFE3BE8F)
private val Bedroom = Color(0xFFD9CFF6)
/** Un mur vert d'eau : la pomme s'y détache, entière ou en trognon. */
private val Kitchen = Color(0xFFBFE3D6)
private val Night = Color(0xFF27316B)
private val Moon = Color(0xFFFFF0BF)
private val Drops = Color(0xFF4B8FD6)

internal fun Square.page(book: Book, number: Int) = when (book) {
    Book.BATH -> listOf<Square.() -> Unit>({ dirty() }, { inTheBath() }, { dryAgain() })[number]()
    Book.BEDTIME -> listOf<Square.() -> Unit>({ pyjama() }, { teeth() }, { asleep() })[number]()
    Book.SNACK -> listOf<Square.() -> Unit>({ hungry() }, { bite() }, { core() })[number]()
    Book.RAIN -> listOf<Square.() -> Unit>({ atTheWindow() }, { umbrella() }, { puddle() })[number]()
}

/** Léo, dont le carré de dessin a pour coin ([x], [y]) et pour côté [size]. Son repère va de 0 à 240, voir `drawLeo`. */
private fun Square.leo(x: Float, y: Float, size: Float, eyesOpen: Float = 1f, mouthOpen: Float = 0f, cheering: Boolean = false, suit: Color? = null, boots: Color? = null) {
    val corner = at(x, y)
    val span = size * side
    scope.inset(corner.x, corner.y, scope.size.width - corner.x - span, scope.size.height - corner.y - span) { drawLeo(eyesOpen, mouthOpen, 0f, cheering, suit, boots) }
}

/** Un dessin plus petit, posé dans la page. */
private inline fun Square.within(x: Float, y: Float, size: Float, draw: Square.() -> Unit) = Square(scope, size * side, at(x, y)).draw()

// ---- Décors ----

private fun Square.room(wall: Color, floor: Color, line: Float = 0.76f) {
    fade(wall.lit(0.35f), wall)
    rect(floor, 0f, line, 1f, 1f - line, corner = 0f)
    rect(floor.deep(0.18f), 0f, line, 1f, 0.018f, corner = 0f)
}

/** Des carreaux de salle de bains. */
private fun Square.bathroom() {
    room(Tiles, Color(0xFFA9C9DA))
    for (i in 1..5) {
        line(Color.White, i / 6f to 0f, i / 6f to 0.75f, 0.008f, alpha = 0.8f)
        line(Color.White, 0f to i / 6f * 0.9f, 1f to i / 6f * 0.9f, 0.008f, alpha = 0.8f)
    }
}

/** Une fenêtre à quatre carreaux ; [view] dessine ce qu'on voit dehors, de 0 à 1 dans la vitre. */
private inline fun Square.window(x: Float, y: Float, size: Float, view: Square.() -> Unit) {
    block(Color.White, x - 0.025f, y - 0.025f, size + 0.05f, size + 0.05f, corner = 0.03f, thick = 0.015f)
    val glass = Rect(at(x, y), Size(size * side, size * side))
    scope.clipRect(glass.left, glass.top, glass.right, glass.bottom) { within(x, y, size, view) }
    line(Color.White, x + size / 2f to y, x + size / 2f to y + size, 0.02f)
    line(Color.White, x to y + size / 2f, x + size to y + size / 2f, 0.02f)
}

private fun Square.moonlight() {
    fade(Night, Night.lit(0.25f))
    val moon = Path.combine(
        PathOperation.Difference,
        Path().apply { addOval(Rect(at(0.55f, 0.4f), 0.26f * side)) },
        Path().apply { addOval(Rect(at(0.42f, 0.32f), 0.23f * side)) },
    )
    scope.drawPath(moon, Moon)
    for ((x, y) in listOf(0.16f to 0.2f, 0.86f to 0.16f, 0.24f to 0.78f, 0.84f to 0.82f)) circle(Color.White, x, y, 0.035f)
}

private fun Square.rain(from: Float, to: Float, slant: Float = 0.03f) {
    var row = 0
    var y = from
    while (y < to) {
        for (i in 0..6) {
            val x = i / 6.5f + if (row % 2 == 0) 0.02f else 0.09f
            line(Drops, x to y, x - slant to y + 0.055f, 0.012f, alpha = 0.7f)
        }
        y += 0.13f
        row++
    }
}

private fun Square.mudSpots(vararg spots: Triple<Float, Float, Float>) = spots.forEach { (x, y, radius) ->
    oval(Mud, x, y, radius * 2.3f, radius * 1.8f)
    circle(Mud, x + radius * 0.9f, y + radius * 0.7f, radius * 0.45f)
}

private fun Square.puddle(color: Color, x: Float, y: Float, width: Float) {
    oval(color.deep(0.14f), x, y + 0.008f, width, width * 0.2f)
    oval(color, x, y, width * 0.97f, width * 0.18f)
    oval(Color.White, x - width * 0.18f, y - width * 0.03f, width * 0.24f, width * 0.035f, alpha = 0.55f)
}

/** Un lapin en peluche, le doudou de Léo. */
private fun Square.softToy(x: Float, y: Float, scale: Float) {
    val fur = Color(0xFFB9CDF5)
    ball(fur.deep(0.06f), x, y + 0.115f * scale, 0.075f * scale)
    oval(Color.White, x, y + 0.12f * scale, 0.075f * scale, 0.09f * scale, alpha = 0.8f)
    for (dx in listOf(-0.05f, 0.05f)) oval(fur.deep(0.12f), x + dx * scale, y + 0.18f * scale, 0.07f * scale, 0.045f * scale)
    for (dx in listOf(-0.035f, 0.035f)) {
        oval(fur.deep(0.1f), x + dx * scale, y - 0.13f * scale, 0.045f * scale, 0.14f * scale)
        oval(Color(0xFFF7B9C6), x + dx * scale, y - 0.125f * scale, 0.02f * scale, 0.09f * scale)
    }
    ball(fur, x, y - 0.02f * scale, 0.085f * scale)
    for (dx in listOf(-0.03f, 0.03f)) circle(Ink, x + dx * scale, y - 0.03f * scale, 0.01f * scale)
    circle(Color(0xFFF2849B), x, y - 0.002f * scale, 0.012f * scale)
}

// ---- Le bain ----

private fun Square.dirty() {
    sky()
    sun(0.86f, 0.14f, 0.08f)
    cloud(0.2f, 0.16f, 0.8f)
    hill(Grass.lit(0.25f), 0.85f, 0.6f, 1.2f)
    hill(Grass, 0.35f, 0.68f, 1.8f)
    puddle(Mud, 0.2f, 0.9f, 0.34f)
    leo(0.17f, 0.17f, 0.72f)
    mudSpots(Triple(0.36f, 0.42f, 0.032f), Triple(0.7f, 0.53f, 0.028f), Triple(0.47f, 0.76f, 0.03f), Triple(0.6f, 0.8f, 0.022f), Triple(0.57f, 0.33f, 0.02f))
    stripedBall(0.87f, 0.85f, radius = 0.085f)
    for ((x, y) in listOf(0.09f to 0.83f, 0.3f to 0.83f)) circle(Mud, x, y, 0.014f)
}

private fun Square.inTheBath() {
    bathroom()
    leo(0.17f, 0.08f, 0.66f, mouthOpen = 1f, cheering = true)
    for ((x, y, radius) in listOf(Triple(0.16f, 0.62f, 0.06f), Triple(0.27f, 0.59f, 0.055f), Triple(0.72f, 0.6f, 0.06f), Triple(0.84f, 0.62f, 0.055f), Triple(0.38f, 0.63f, 0.05f), Triple(0.6f, 0.63f, 0.05f), Triple(0.49f, 0.65f, 0.05f))) {
        circle(Foam, x, y, radius)
        circle(Color.White, x - radius * 0.25f, y - radius * 0.3f, radius * 0.5f, alpha = 0.9f)
    }
    within(0.6f, 0.29f, 0.7f) { duck(0.32f, 0.45f) }
    for (x in listOf(0.24f, 0.76f)) ball(Color(0xFFA9B6CC), x, 0.93f, 0.04f)
    block(Color(0xFFEDF2FA), 0.09f, 0.66f, 0.82f, 0.26f, corner = 0.13f, thick = 0.02f)
    block(Color(0xFF8FC1F2), 0.04f, 0.63f, 0.92f, 0.065f, corner = 0.032f, thick = 0.018f)
    // Quelques bulles s'envolent.
    for ((x, y, radius) in listOf(Triple(0.12f, 0.36f, 0.035f), Triple(0.2f, 0.2f, 0.022f), Triple(0.88f, 0.24f, 0.03f), Triple(0.82f, 0.1f, 0.02f))) {
        circle(Color.White, x, y, radius, alpha = 0.45f)
        scope.drawCircle(Color.White, radius * side, at(x, y), alpha = 0.9f, style = Stroke(0.007f * side))
    }
}

private fun Square.dryAgain() {
    bathroom()
    oval(Color(0xFFF8A5CB), 0.5f, 0.89f, 0.66f, 0.13f)
    leo(0.14f, 0.14f, 0.74f)
    // La serviette fait le tour des épaules et se ferme devant.
    val towel = Hue.YELLOW.color
    wedge(towel, 0.4f to 0.585f, 0.62f to 0.585f, 0.71f to 0.83f, 0.31f to 0.83f, corner = 0.05f, thick = 0.014f)
    line(towel.deep(0.2f), 0.51f to 0.61f, 0.55f to 0.81f, 0.012f, alpha = 0.7f)
    for (y in listOf(0.76f, 0.79f)) line(Color.White, 0.36f to y, 0.66f to y, 0.012f, alpha = 0.85f)
    for ((x, y) in listOf(0.18f to 0.3f, 0.84f to 0.24f, 0.87f to 0.5f, 0.12f to 0.52f)) star(Color.White, x, y, 0.035f)
}

// ---- Le coucher ----

private fun Square.pyjama() {
    room(Bedroom, Parquet)
    window(0.63f, 0.09f, 0.28f) { moonlight() }
    oval(Color(0xFF8CC6F7), 0.46f, 0.9f, 0.7f, 0.13f)
    leo(0.09f, 0.17f, 0.74f, suit = Hue.BLUE.color)
    softToy(0.85f, 0.72f, 1.05f)
}

private fun Square.teeth() {
    bathroom()
    leo(0.1f, 0.14f, 0.76f, mouthOpen = 1f, suit = Hue.BLUE.color)
    // La brosse va de la patte à la bouche ; un peu de mousse.
    line(Hue.RED.color, 0.8f to 0.66f, 0.53f to 0.585f, 0.034f)
    line(Color.White, 0.8f to 0.655f, 0.62f to 0.605f, 0.008f, alpha = 0.7f)
    rect(Color.White, 0.5f, 0.535f, 0.055f, 0.045f, corner = 0.01f)
    ball(Color(0xFFE06F1F), 0.79f, 0.67f, 0.036f)
    for ((x, y, radius) in listOf(Triple(0.46f, 0.6f, 0.02f), Triple(0.43f, 0.57f, 0.013f), Triple(0.52f, 0.61f, 0.015f))) circle(Color.White, x, y, radius)
    // Le lavabo et le gobelet.
    block(Color.White, 0.68f, 0.82f, 0.36f, 0.24f, corner = 0.06f, thick = 0.02f)
    block(Hue.GREEN.color, 0.78f, 0.72f, 0.1f, 0.11f, corner = 0.02f, thick = 0.01f)
}

private fun Square.asleep() {
    fade(Color(0xFF6D74B8), Color(0xFF9AA0D8))
    rect(Color(0xFF8A6A5A), 0f, 0.84f, 1f, 0.16f, corner = 0f)
    window(0.68f, 0.06f, 0.25f) { moonlight() }
    leoInBed()
}

/** Léo sous sa couverture, son doudou à côté de lui. [eyesOpen] et [mouthOpen] : voir `drawLeo`. */
internal fun Square.leoInBed(eyesOpen: Float = 0f, mouthOpen: Float = 0f) {
    // La tête de lit, l'oreiller, Léo, puis la couverture par-dessus.
    block(Wood, 0.08f, 0.26f, 0.84f, 0.5f, corner = 0.12f, thick = 0.02f)
    oval(Color(0xFFDDE4F5), 0.47f, 0.52f, 0.72f, 0.3f)
    oval(Color.White, 0.47f, 0.505f, 0.7f, 0.28f)
    leo(0.17f, 0.2f, 0.6f, eyesOpen, mouthOpen, suit = Hue.BLUE.color)
    softToy(0.79f, 0.6f, 1.05f)
    block(Hue.GREEN.color, 0.05f, 0.62f, 0.9f, 0.31f, corner = 0.06f, thick = 0.02f)
    block(Hue.GREEN.color.lit(0.45f), 0.05f, 0.6f, 0.9f, 0.085f, corner = 0.04f, thick = 0.012f)
    for ((x, y) in listOf(0.17f to 0.77f, 0.36f to 0.85f, 0.55f to 0.76f, 0.73f to 0.85f, 0.87f to 0.76f)) star(Color.White, x, y, 0.03f)
    for (x in listOf(0.09f, 0.88f)) rect(WoodDark, x, 0.92f, 0.045f, 0.07f)
}

// ---- Le goûter ----

private fun Square.kitchen() {
    room(Kitchen, Parquet)
    block(Color(0xFF8CC6F7), 0.05f, 0.08f, 0.24f, 0.17f, corner = 0.03f, thick = 0.014f)
    circle(Color.White, 0.25f, 0.165f, 0.013f)
    window(0.71f, 0.07f, 0.22f) {
        sky()
        sun(0.6f, 0.45f, 0.18f)
    }
}

private fun Square.counterTop() {
    block(Wood, -0.03f, 0.74f, 1.06f, 0.07f, corner = 0.03f, thick = 0.02f)
    rect(WoodDark, 0f, 0.83f, 1f, 0.17f, corner = 0f)
    for (x in listOf(0.24f, 0.5f, 0.76f)) line(WoodDark.deep(0.2f), x to 0.85f, x to 1f, 0.01f, alpha = 0.6f)
}

private fun Square.apple(x: Float, y: Float, size: Float, eaten: Int) = within(x, y, size) { step(Face.Step(Tale.APPLE, eaten)) }

private fun Square.hungry() {
    kitchen()
    leo(0.1f, 0.12f, 0.74f)
    counterTop()
    oval(Color.White, 0.72f, 0.745f, 0.3f, 0.065f)
    oval(Color(0xFFD7E3F6), 0.72f, 0.742f, 0.2f, 0.036f)
    apple(0.61f, 0.53f, 0.22f, eaten = 0)
}

private fun Square.bite() {
    kitchen()
    leo(0.1f, 0.12f, 0.74f, mouthOpen = 1f, cheering = true)
    apple(0.52f, 0.44f, 0.24f, eaten = 1)
    counterTop()
    oval(Color.White, 0.74f, 0.745f, 0.28f, 0.06f)
    oval(Color(0xFFD7E3F6), 0.74f, 0.742f, 0.18f, 0.034f)
}

private fun Square.core() {
    kitchen()
    leo(0.03f, 0.18f, 0.68f)
    apple(0.71f, 0.4f, 0.2f, eaten = 2)
    // Une flèche de mouvement, et la poubelle ouverte.
    line(Ink, 0.81f to 0.61f, 0.81f to 0.655f, 0.012f, alpha = 0.35f)
    oval(Ink.lit(0.2f), 0.81f, 0.715f, 0.23f, 0.05f)
    wedge(Hue.GREEN.color, 0.69f to 0.72f, 0.93f to 0.72f, 0.9f to 0.94f, 0.72f to 0.94f, corner = 0.02f, thick = 0.014f)
    for (x in listOf(0.76f, 0.81f, 0.86f)) line(Hue.GREEN.color.deep(0.22f), x to 0.77f, x to 0.9f, 0.012f, alpha = 0.7f)
}

// ---- La pluie ----

private fun Square.atTheWindow() {
    room(Color(0xFFF6D2C2), Parquet)
    window(0.17f, 0.07f, 0.66f) {
        fade(Color(0xFF8FA9C4), Color(0xFFC3D3E2))
        cloud(0.3f, 0.2f, 1.5f, Color(0xFFE6EDF5))
        cloud(0.78f, 0.16f, 1.3f, Color(0xFFD5DFEA))
        hill(Color(0xFF7FB37C), 0.6f, 0.78f, 1.8f)
        rain(0.28f, 0.95f)
    }
    // Les rideaux.
    for ((x, tilt) in listOf(0.03f to 0.06f, 0.97f to -0.06f)) wedge(Hue.RED.color.lit(0.15f), x to 0.02f, x + tilt * 2.4f to 0.02f, x + tilt * 1.2f to 0.74f, x to 0.74f, corner = 0.02f, thick = 0.012f)
    leo(0.19f, 0.33f, 0.62f)
}

private fun Square.wetGarden() {
    fade(Color(0xFF9DB6CE), Color(0xFFD5E1EC))
    cloud(0.22f, 0.12f, 1.2f, Color(0xFFEDF2F8))
    cloud(0.8f, 0.1f, 1.1f, Color(0xFFDDE6F0))
    hill(Color(0xFF8CC58A), 0.85f, 0.62f, 1.3f)
    hill(Color(0xFF7AB878), 0.3f, 0.7f, 1.8f)
    rain(0.2f, 0.95f)
}

private fun Square.umbrella() {
    wetGarden()
    puddle(Rainy, 0.22f, 0.92f, 0.32f)
    leo(0.18f, 0.3f, 0.64f, boots = Hue.YELLOW.color)
    // Le manche passe devant l'épaule ; la toile couvre toute la tête.
    line(Wood.deep(0.2f), 0.76f to 0.2f, 0.72f to 0.79f, 0.022f)
    ball(Color(0xFFE06F1F), 0.727f, 0.72f, 0.038f)
    val top = at(0.52f, 0.06f)
    val dome = Path().apply {
        moveTo(at(0.06f, 0.35f).x, at(0.06f, 0.35f).y)
        cubicTo(at(0.1f, 0.16f).x, at(0.1f, 0.12f).y, at(0.32f, 0.06f).x, top.y, top.x, top.y)
        cubicTo(at(0.72f, 0.06f).x, top.y, at(0.94f, 0.12f).x, at(0.94f, 0.12f).y, at(0.98f, 0.35f).x, at(0.98f, 0.35f).y)
        // Le bord festonné.
        for (i in 3 downTo 0) {
            val end = at(0.06f + i * 0.23f, 0.35f)
            val pull = at(0.06f + (i + 0.5f) * 0.23f, 0.26f)
            quadraticTo(pull.x, pull.y, end.x, end.y)
        }
        close()
    }
    scope.piece(dome, Hue.RED.color, 0.012f * side, shadow = false)
    for (x in listOf(0.29f, 0.75f)) curve(Hue.RED.color.deep(0.24f), 0.52f to 0.07f, x to 0.12f, x to 0.3f, 0.01f, alpha = 0.7f)
    line(Wood.deep(0.2f), 0.52f to 0.02f, 0.52f to 0.06f, 0.022f)
}

private fun Square.puddle() {
    wetGarden()
    puddle(Rainy, 0.5f, 0.88f, 0.84f)
    leo(0.17f, 0.08f, 0.68f, mouthOpen = 1f, cheering = true, boots = Hue.YELLOW.color)
    // L'eau gicle de chaque côté.
    for ((x, y, radius) in listOf(Triple(0.21f, 0.72f, 0.02f), Triple(0.13f, 0.64f, 0.026f), Triple(0.27f, 0.62f, 0.014f), Triple(0.79f, 0.72f, 0.02f), Triple(0.87f, 0.64f, 0.026f), Triple(0.72f, 0.65f, 0.014f))) {
        circle(Drops, x, y, radius)
        circle(Color.White, x - radius * 0.3f, y - radius * 0.35f, radius * 0.35f, alpha = 0.8f)
    }
    for ((from, to) in listOf(0.36f to 0.2f, 0.64f to 0.8f)) {
        val arc = Path().apply {
            at(from, 0.86f).let { moveTo(it.x, it.y) }
            quadraticTo(at((from + to) / 2f, 0.74f).x, at(0f, 0.74f).y, at(to, 0.83f).x, at(0f, 0.83f).y)
        }
        scope.drawPath(arc, Color.White, alpha = 0.8f, style = Stroke(0.016f * side, cap = StrokeCap.Round))
    }
}

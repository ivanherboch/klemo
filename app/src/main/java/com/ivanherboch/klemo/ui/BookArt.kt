package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Book
import com.ivanherboch.klemo.content.Hue
import kotlin.math.cos
import kotlin.math.sin

// Les albums de Léo : trois pages par histoire. Le héros est toujours le même, au milieu et bien visible ; le décor dit où il est.

private val Ink = Color(0xFF22304F)
/** Le bout de la patte de Léo, quand elle tient quelque chose. */
private val Paw = Color(0xFF43302F)
private val Mud = Color(0xFF8A5A33)
private val Rainy = Color(0xFF7FA3C4)
private val Tiles = Color(0xFFCDEBF2)
private val Parquet = Color(0xFFE3BE8F)
private val Bedroom = Color(0xFFD9CFF6)
/** Un mur vert d'eau : la pomme s'y détache, entière ou en trognon. */
private val Kitchen = Color(0xFFBFE3D6)
private val Night = Color(0xFF27316B)
internal val Drops = Color(0xFF4B8FD6)
private val Foam = Color(0xFFCFE2FA)

internal fun Square.page(book: Book, number: Int) = when (book) {
    Book.BATH -> listOf<Square.() -> Unit>({ dirty() }, { inTheBath() }, { dryAgain() })[number]()
    Book.BEDTIME -> listOf<Square.() -> Unit>({ pyjama() }, { teeth() }, { asleep() })[number]()
    Book.SNACK -> listOf<Square.() -> Unit>({ hungry() }, { bite() }, { core() })[number]()
    Book.RAIN -> listOf<Square.() -> Unit>({ atTheWindow() }, { umbrella() }, { puddle() })[number]()
    Book.SCHOOL -> listOf<Square.() -> Unit>({ toSchool() }, { painting() }, { playground() })[number]()
    Book.SNOW -> listOf<Square.() -> Unit>({ warmClothes() }, { bigSnowball() }, { snowman() })[number]()
    Book.TIDY -> listOf<Square.() -> Unit>({ toysEverywhere() }, { intoTheBox() }, { allTidy() })[number]()
    Book.BIRTHDAY -> listOf<Square.() -> Unit>({ birthdayCake() }, { candlesOut() }, { present() })[number]()
}

/** Léo, dont le carré de dessin a pour coin ([x], [y]) et pour côté [size]. Son repère va de 0 à 240, voir `drawLeo`. */
private fun Square.leo(x: Float, y: Float, size: Float, eyesOpen: Float = 1f, mouthOpen: Float = 0f, cheering: Boolean = false, pyjamas: Boolean = false, boots: Boolean = false) {
    val corner = at(x, y)
    val span = size * side
    scope.inset(corner.x, corner.y, scope.size.width - corner.x - span, scope.size.height - corner.y - span) {
        drawLeo(eyesOpen, if (mouthOpen > 0f) wideMouth(mouthOpen) else null, cheering = cheering, pyjamas = pyjamas, boots = boots)
    }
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
    // La lune tient dans un carreau : la croisée ne la coupe pas.
    picture(R.drawable.ciel_lune, 0.57f, 0.07f, 0.36f)
    for ((x, y) in listOf(0.18f to 0.16f, 0.16f to 0.7f, 0.68f to 0.68f)) picture(R.drawable.ciel_etoile, x, y, 0.13f)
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
    picture(R.drawable.dessin_ball, 0.77f, 0.75f, 0.2f)
    for ((x, y) in listOf(0.09f to 0.83f, 0.3f to 0.83f)) circle(Mud, x, y, 0.014f)
}

private fun Square.inTheBath() {
    bathroom()
    leo(0.17f, 0.08f, 0.66f, mouthOpen = 1f, cheering = true)
    for ((x, y, radius) in listOf(Triple(0.16f, 0.62f, 0.06f), Triple(0.27f, 0.59f, 0.055f), Triple(0.72f, 0.6f, 0.06f), Triple(0.84f, 0.62f, 0.055f), Triple(0.38f, 0.63f, 0.05f), Triple(0.6f, 0.63f, 0.05f), Triple(0.49f, 0.65f, 0.05f))) {
        circle(Foam, x, y, radius)
        circle(Color.White, x - radius * 0.25f, y - radius * 0.3f, radius * 0.5f, alpha = 0.9f)
    }
    picture(R.drawable.dessin_duck, 0.7f, 0.46f, 0.22f)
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
    leo(0.09f, 0.17f, 0.74f, pyjamas = true)
    picture(R.drawable.dessin_night_toy, 0.7f, 0.57f, 0.32f)
}

private fun Square.teeth() {
    bathroom()
    leo(0.1f, 0.14f, 0.76f, mouthOpen = 1f, pyjamas = true)
    // La brosse va de la patte à la bouche ; un peu de mousse.
    line(Hue.RED.color, 0.8f to 0.66f, 0.53f to 0.585f, 0.034f)
    line(Color.White, 0.8f to 0.655f, 0.62f to 0.605f, 0.008f, alpha = 0.7f)
    rect(Color.White, 0.5f, 0.535f, 0.055f, 0.045f, corner = 0.01f)
    ball(Paw, 0.79f, 0.67f, 0.036f)
    for ((x, y, radius) in listOf(Triple(0.46f, 0.6f, 0.02f), Triple(0.43f, 0.57f, 0.013f), Triple(0.52f, 0.61f, 0.015f))) circle(Color.White, x, y, radius)
    // Le lavabo et le gobelet.
    block(Color.White, 0.68f, 0.82f, 0.36f, 0.24f, corner = 0.06f, thick = 0.02f)
    block(Hue.GREEN.color, 0.78f, 0.72f, 0.1f, 0.11f, corner = 0.02f, thick = 0.01f)
}

private fun Square.asleep() {
    fade(Color(0xFF6D74B8), Color(0xFF9AA0D8))
    rect(Color(0xFF8A6A5A), 0f, 0.84f, 1f, 0.16f, corner = 0f)
    window(0.7f, 0.05f, 0.24f) { moonlight() }
    within(0.06f, 0.13f, 0.86f) { leoInBed() }
}

/** Léo dans son lit, son doudou bordé à côté de lui. [eyesOpen] et [mouthOpen] : voir `drawLeo`. */
internal fun Square.leoInBed(eyesOpen: Float = 0f, mouthOpen: Float = 0f) {
    // La tête de lit et l'oreiller, Léo, puis la couette par-dessus.
    picture(R.drawable.dessin_night_bed_back)
    leo(0.15f, 0.1f, 0.62f, eyesOpen, mouthOpen, pyjamas = true)
    picture(R.drawable.dessin_night_bed_front)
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

private fun Square.hungry() {
    kitchen()
    leo(0.1f, 0.12f, 0.74f)
    counterTop()
    oval(Color.White, 0.72f, 0.745f, 0.3f, 0.065f)
    oval(Color(0xFFD7E3F6), 0.72f, 0.742f, 0.2f, 0.036f)
    picture(R.drawable.dessin_apple_0, 0.61f, 0.53f, 0.22f)
}

private fun Square.bite() {
    kitchen()
    leo(0.1f, 0.12f, 0.74f, mouthOpen = 1f, cheering = true)
    picture(R.drawable.dessin_apple_1, 0.52f, 0.44f, 0.24f)
    counterTop()
    oval(Color.White, 0.74f, 0.745f, 0.28f, 0.06f)
    oval(Color(0xFFD7E3F6), 0.74f, 0.742f, 0.18f, 0.034f)
}

private fun Square.core() {
    kitchen()
    leo(0.03f, 0.18f, 0.68f)
    picture(R.drawable.dessin_apple_2, 0.71f, 0.4f, 0.2f)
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
    leo(0.18f, 0.3f, 0.64f, boots = true)
    // Le manche passe devant l'épaule ; la toile couvre toute la tête.
    line(Wood.deep(0.2f), 0.76f to 0.2f, 0.72f to 0.79f, 0.022f)
    ball(Paw, 0.727f, 0.72f, 0.038f)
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
    leo(0.17f, 0.08f, 0.68f, mouthOpen = 1f, cheering = true, boots = true)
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

// ---- L'école ----

private fun Square.toSchool() {
    sky()
    sun(0.14f, 0.13f, 0.07f)
    cloud(0.42f, 0.12f, 0.7f)
    hill(Grass.lit(0.25f), 0.2f, 0.62f, 1.3f)
    hill(Grass, 0.7f, 0.68f, 1.8f)
    picture(R.drawable.dessin_school, 0.55f, 0.24f, 0.44f)
    // Le chemin mène à la porte.
    wedge(Color(0xFFF0DDB4), 0.73f to 0.64f, 0.82f to 0.64f, 0.8f to 1f, 0.36f to 1f, corner = 0.01f, thick = 0f)
    // Le sac dépasse de chaque côté du dos, et ses bretelles passent devant les épaules.
    block(Hue.RED.color, 0.2f, 0.56f, 0.4f, 0.27f, corner = 0.08f, thick = 0.016f)
    leo(0.03f, 0.22f, 0.72f)
    for (x in listOf(0.3f, 0.5f)) curve(Hue.RED.color.deep(0.12f), x to 0.63f, x + (if (x < 0.4f) -0.015f else 0.015f) to 0.72f, x to 0.8f, 0.03f)
}

/** La classe : un mur jaune pâle, et des dessins accrochés. */
private fun Square.classroom() {
    room(Color(0xFFFBE7B2), Parquet)
    for ((x, color) in listOf(0.06f to Hue.GREEN.color, 0.24f to Hue.BLUE.color)) {
        block(Color.White, x, 0.07f, 0.15f, 0.15f, corner = 0.01f, thick = 0.008f)
        circle(color, x + 0.075f, 0.145f, 0.042f)
    }
}

private fun Square.painting() {
    classroom()
    // Le chevalet et sa grande feuille.
    for ((from, to) in listOf(0.68f to 0.6f, 0.86f to 0.94f)) line(Wood.deep(0.15f), from to 0.2f, to to 0.95f, 0.028f)
    block(Color.White, 0.58f, 0.24f, 0.38f, 0.42f, corner = 0.015f, thick = 0.012f)
    block(Wood, 0.55f, 0.66f, 0.44f, 0.045f, corner = 0.02f, thick = 0.012f)
    for (i in 0 until 8) {
        val angle = Math.PI / 4 * i
        val (dx, dy) = cos(angle).toFloat() to sin(angle).toFloat()
        line(SunYellow, 0.77f + dx * 0.105f to 0.44f + dy * 0.105f, 0.77f + dx * 0.15f to 0.44f + dy * 0.15f, 0.022f)
    }
    circle(SunYellow, 0.77f, 0.44f, 0.08f)
    leo(-0.06f, 0.2f, 0.72f, mouthOpen = 0.6f)
    // Le pinceau va de la patte à la feuille.
    line(Hue.RED.color, 0.59f to 0.72f, 0.67f to 0.57f, 0.026f)
    line(Color(0xFFC9D2E4), 0.665f to 0.58f, 0.68f to 0.552f, 0.028f)
    line(SunYellow, 0.683f to 0.546f, 0.7f to 0.515f, 0.03f)
    ball(Paw, 0.597f, 0.7f, 0.036f)
}

private fun Square.playground() {
    sky()
    cloud(0.24f, 0.13f, 0.8f)
    hill(Grass.lit(0.15f), 0.5f, 0.6f, 2f)
    picture(R.drawable.dessin_school, 0f, 0.2f, 0.42f)
    rect(Color(0xFFEFD9B0), 0f, 0.74f, 1f, 0.26f, corner = 0f)
    rect(Color(0xFFD9BE8E), 0f, 0.74f, 1f, 0.014f, corner = 0f)
    leo(0.14f, 0.24f, 0.7f, mouthOpen = 1f, cheering = true)
    picture(R.drawable.dessin_ball, 0.7f, 0.04f, 0.26f)
    for (i in 0..1) curve(Color.White, 0.72f - i * 0.05f to 0.36f + i * 0.02f, 0.7f - i * 0.05f to 0.3f, 0.7f - i * 0.05f to 0.24f, 0.012f, alpha = 0.8f)
}

// ---- La neige ----

private fun Square.snowyGarden() {
    fade(Color(0xFF8FBCE6), Color(0xFFDDEEFA))
    hill(Color(0xFFEAF4FD), 0.85f, 0.6f, 1.3f)
    hill(Color(0xFFF7FBFF), 0.3f, 0.7f, 1.9f)
    for ((x, y, radius) in listOf(Triple(0.1f, 0.12f, 0.016f), Triple(0.3f, 0.06f, 0.012f), Triple(0.52f, 0.13f, 0.015f), Triple(0.74f, 0.07f, 0.013f), Triple(0.92f, 0.16f, 0.017f), Triple(0.05f, 0.4f, 0.014f), Triple(0.95f, 0.42f, 0.013f), Triple(0.86f, 0.3f, 0.011f))) {
        circle(Color.White, x, y, radius)
    }
}

/** Léo en bonnet et en écharpe : les mêmes vêtements sur les trois pages. */
private fun Square.leoInWinter(x: Float, y: Float, size: Float, mouthOpen: Float = 0f, cheering: Boolean = false) {
    leo(x, y, size, mouthOpen = mouthOpen, cheering = cheering)
    within(x, y, size) {
        val wool = Hue.BLUE.color
        // L'écharpe fait le tour du cou, un bout pend.
        block(Hue.RED.color, 0.52f, 0.62f, 0.105f, 0.2f, corner = 0.03f, thick = 0.012f)
        block(Hue.RED.color, 0.31f, 0.575f, 0.38f, 0.085f, corner = 0.042f, thick = 0.014f)
        for (dx in listOf(0.38f, 0.5f)) line(Color.White, dx to 0.585f, dx - 0.012f to 0.645f, 0.02f, alpha = 0.9f)
        line(Color.White, 0.53f to 0.75f, 0.615f to 0.75f, 0.018f, alpha = 0.9f)
        // Le bonnet et son pompon.
        val dome = Path().apply {
            at(0.27f, 0.215f).let { moveTo(it.x, it.y) }
            cubicTo(at(0.28f, 0f).x, at(0f, 0.045f).y, at(0.72f, 0f).x, at(0f, 0.045f).y, at(0.73f, 0f).x, at(0f, 0.215f).y)
            close()
        }
        scope.piece(dome, wool, 0.012f * side, shadow = false)
        ball(Color.White, 0.5f, 0.055f, 0.055f)
        block(Color(0xFFEAF1FF), 0.235f, 0.185f, 0.53f, 0.075f, corner = 0.036f, thick = 0.012f)
        for (i in 0..7) line(wool.lit(0.5f), 0.29f + i * 0.06f to 0.2f, 0.29f + i * 0.06f to 0.245f, 0.009f, alpha = 0.7f)
    }
}

private fun Square.warmClothes() {
    room(Color(0xFFC9E4DC), Parquet)
    window(0.66f, 0.08f, 0.27f) { snowyGarden() }
    oval(Hue.RED.color.lit(0.35f), 0.42f, 0.91f, 0.7f, 0.12f)
    leoInWinter(0.05f, 0.17f, 0.74f)
}

private fun Square.bigSnowball() {
    snowyGarden()
    leoInWinter(0f, 0.2f, 0.68f, mouthOpen = 0.6f)
    // La trace de la boule, puis la boule qu'il pousse.
    oval(Color(0xFFCFE0F0), 0.76f, 0.93f, 0.4f, 0.06f)
    ball(Color(0xFFF4F9FF), 0.76f, 0.74f, 0.2f)
    for ((dx, dy) in listOf(0.7f to 0.66f, 0.83f to 0.72f, 0.74f to 0.83f)) circle(Color(0xFFD6E6F5), dx, dy, 0.014f)
    ball(Paw, 0.585f, 0.72f, 0.036f)
}

private fun Square.snowman() {
    snowyGarden()
    leoInWinter(-0.05f, 0.24f, 0.66f, mouthOpen = 1f, cheering = true)
    oval(Color(0xFFCFE0F0), 0.77f, 0.94f, 0.36f, 0.06f)
    ball(Color(0xFFF4F9FF), 0.77f, 0.79f, 0.155f)
    ball(Color(0xFFF4F9FF), 0.77f, 0.55f, 0.115f)
    ball(Color(0xFFF4F9FF), 0.77f, 0.36f, 0.09f)
    for (side in listOf(-1, 1)) {
        line(WoodDark, 0.77f + side * 0.1f to 0.54f, 0.77f + side * 0.2f to 0.45f, 0.014f)
        circle(Ink, 0.77f + side * 0.032f, 0.345f, 0.012f)
    }
    polygon(Color(0xFFF08A24), 0.765f to 0.36f, 0.765f to 0.385f, 0.69f to 0.385f)
    curve(Ink, 0.735f to 0.405f, 0.77f to 0.43f, 0.805f to 0.405f, 0.009f)
    for (y in listOf(0.51f, 0.57f)) circle(Ink, 0.77f, y, 0.013f)
    block(Hue.RED.color, 0.69f, 0.43f, 0.16f, 0.04f, corner = 0.02f, thick = 0.008f)
    rect(Ink.lit(0.1f), 0.69f, 0.255f, 0.16f, 0.028f, corner = 0.012f)
    block(Ink.lit(0.1f), 0.715f, 0.15f, 0.11f, 0.115f, corner = 0.015f, thick = 0.006f)
    rect(Hue.RED.color, 0.715f, 0.225f, 0.11f, 0.028f, corner = 0f)
}

// ---- Les jouets à ranger ----

private fun Square.playroom() {
    room(Color(0xFFCFE3FB), Parquet)
    window(0.06f, 0.07f, 0.22f) {
        sky()
        cloud(0.5f, 0.5f, 1.6f)
    }
    oval(Color(0xFFBDE3C3), 0.5f, 0.9f, 0.96f, 0.16f)
}

/** La caisse à jouets, ce qu'elle contient, puis son devant qui le cache à moitié. */
private inline fun Square.toyBox(x: Float, y: Float, size: Float, inside: Square.() -> Unit) = within(x, y, size) {
    picture(R.drawable.dessin_carton_open)
    inside()
    picture(R.drawable.dessin_carton_front)
}

private fun Square.toysEverywhere() {
    playroom()
    leo(0.16f, 0.1f, 0.68f)
    picture(R.drawable.dessin_dinosaur, 0f, 0.55f, 0.27f)
    picture(R.drawable.dessin_ball, 0.77f, 0.56f, 0.2f)
    picture(R.drawable.dessin_drum, 0.7f, 0.76f, 0.24f)
    picture(R.drawable.dessin_solid_cube, 0.08f, 0.82f, 0.15f)
    picture(R.drawable.dessin_duck, 0.4f, 0.8f, 0.18f)
}

private fun Square.intoTheBox() {
    playroom()
    leo(0f, 0.16f, 0.68f)
    toyBox(0.55f, 0.46f, 0.46f) {
        picture(R.drawable.dessin_solid_cube, 0.24f, 0.2f, 0.26f)
        picture(R.drawable.dessin_duck, 0.48f, 0.12f, 0.34f)
    }
    // Le ballon descend dans la caisse.
    picture(R.drawable.dessin_ball, 0.6f, 0.2f, 0.2f)
    for (dx in listOf(0.64f, 0.7f, 0.76f)) line(Ink, dx to 0.13f, dx to 0.18f, 0.009f, alpha = 0.25f)
    picture(R.drawable.dessin_drum, 0.36f, 0.78f, 0.22f)
}

private fun Square.allTidy() {
    playroom()
    leo(-0.02f, 0.12f, 0.7f, mouthOpen = 1f, cheering = true)
    toyBox(0.5f, 0.42f, 0.52f) {
        picture(R.drawable.dessin_dinosaur, 0.12f, 0f, 0.46f)
        picture(R.drawable.dessin_ball, 0.52f, 0.13f, 0.3f)
        picture(R.drawable.dessin_solid_cube, 0.37f, 0.24f, 0.22f)
    }
    for ((x, y) in listOf(0.62f to 0.24f, 0.93f to 0.34f, 0.8f to 0.14f)) star(Color.White, x, y, 0.032f)
}

// ---- L'anniversaire ----

private fun Square.party() {
    room(Color(0xFFF9D0DD), Parquet)
    // Une guirlande de fanions.
    curve(Color.White, 0f to 0.05f, 0.5f to 0.17f, 1f to 0.05f, 0.009f)
    for (i in 0..6) {
        val x = 0.05f + i * 0.143f
        val y = 0.055f + 0.055f * (1f - ((x + 0.02f - 0.5f) / 0.5f).let { it * it })
        polygon(listOf(Hue.RED, Hue.YELLOW, Hue.BLUE, Hue.GREEN)[i % 4].color, x to y, x + 0.075f to y, x + 0.0375f to y + 0.085f)
    }
}

/** Un gâteau à la crème et ses trois bougies. */
private fun Square.cake(lit: Boolean) = within(0.55f, 0.36f, 0.4f) {
    oval(Color.White, 0.5f, 0.93f, 1.04f, 0.13f)
    oval(Color(0xFFD7E3F6), 0.5f, 0.92f, 0.92f, 0.09f)
    block(Color(0xFF8A5136), 0.1f, 0.56f, 0.8f, 0.34f, corner = 0.08f, thick = 0.03f)
    rect(Color(0xFFFFF4E2), 0.1f, 0.7f, 0.8f, 0.045f, corner = 0f)
    block(Color(0xFFFFF4E2), 0.07f, 0.5f, 0.86f, 0.12f, corner = 0.06f, thick = 0.02f)
    for (i in 0..5) ball(Hue.RED.color, 0.16f + i * 0.136f, 0.5f, 0.042f)
    for ((x, hue) in listOf(0.28f to Hue.BLUE, 0.5f to Hue.GREEN, 0.72f to Hue.YELLOW)) {
        block(hue.color, x - 0.026f, 0.28f, 0.052f, 0.2f, corner = 0.015f, thick = 0.008f)
        line(Ink, x to 0.28f, x to 0.245f, 0.012f)
        if (lit) {
            oval(SunYellow, x, 0.18f, 0.085f, 0.15f)
            oval(Color(0xFFFFF3C4), x, 0.2f, 0.042f, 0.08f)
        } else curve(Color.White, x + 0.01f to 0.23f, x + 0.07f to 0.16f, x + 0.03f to 0.08f, 0.024f, alpha = 0.85f)
    }
}

private fun Square.birthdayCake() {
    party()
    leo(-0.05f, 0.15f, 0.72f, mouthOpen = 1f, cheering = true)
    cake(lit = true)
    counterTop()
}

private fun Square.candlesOut() {
    party()
    leo(-0.05f, 0.15f, 0.72f, mouthOpen = 0.35f)
    // Le souffle va de la bouche aux bougies.
    for ((y, length) in listOf(0.5f to 0.13f, 0.535f to 0.17f, 0.57f to 0.12f)) line(Color.White, 0.42f to y, 0.42f + length to y - 0.02f, 0.014f, alpha = 0.9f)
    cake(lit = false)
    counterTop()
}

private fun Square.present() {
    party()
    leo(-0.03f, 0.16f, 0.7f, mouthOpen = 1f, cheering = true)
    picture(R.drawable.dessin_balloon, 0.72f, 0.12f, 0.28f)
    // La boîte ouverte : le dinosaure en sort, le couvercle est posé à côté.
    picture(R.drawable.dessin_dinosaur, 0.57f, 0.4f, 0.36f)
    block(Hue.BLUE.color, 0.56f, 0.68f, 0.36f, 0.25f, corner = 0.02f, thick = 0.02f)
    rect(SunYellow, 0.71f, 0.68f, 0.055f, 0.25f, corner = 0f)
    block(Hue.BLUE.color.lit(0.12f), 0.4f, 0.87f, 0.2f, 0.055f, corner = 0.015f, thick = 0.012f)
    rect(SunYellow, 0.485f, 0.87f, 0.03f, 0.055f, corner = 0f)
}

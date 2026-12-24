package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Landscape
import com.ivanherboch.klemo.content.Moment
import kotlin.math.cos
import kotlin.math.sin

// Les petites cartes postales : le jour et la nuit, les saisons, les paysages, et ce qui les compose.

private val SkyHigh = Color(0xFF9AD3F7)
internal val SkyDay = Color(0xFFD9F0FD)
internal val Grass = Color(0xFF8ED081)
internal val Snow = Color(0xFFF2F7FC)
/** La neige au sol, un peu bleue : elle se détache de la carte blanche. */
internal val SnowField = Color(0xFFE9F2FB)
internal val SunYellow = Color(0xFFFFC940)
private val Roof = Color(0xFFE8604F)

/** Un ciel de jour, plus clair vers l'horizon. */
internal fun Square.sky() = fade(SkyHigh, SkyDay)

internal fun Square.sun(x: Float, y: Float, radius: Float) {
    circle(SunYellow, x, y, radius * 1.7f, alpha = 0.18f)
    circle(SunYellow, x, y, radius * 1.32f, alpha = 0.28f)
    circle(Color(0xFFFFB52E), x, y, radius)
    circle(SunYellow, x - radius * 0.04f, y - radius * 0.05f, radius * 0.93f)
    circle(Color(0xFFFFDC7A), x - radius * 0.2f, y - radius * 0.22f, radius * 0.55f, alpha = 0.7f)
}

internal fun Square.cloud(x: Float, y: Float, scale: Float, color: Color = Color.White) {
    oval(color, x, y, 0.34f * scale, 0.09f * scale)
    circle(color, x - 0.07f * scale, y - 0.03f * scale, 0.055f * scale)
    circle(color, x + 0.03f * scale, y - 0.055f * scale, 0.075f * scale)
    circle(color, x + 0.11f * scale, y - 0.015f * scale, 0.045f * scale)
}

/** Une colline, de tout son long. */
internal fun Square.hill(color: Color, x: Float, y: Float, width: Float) {
    oval(color, x, y + 0.5f, width, 1f)
    oval(Color.White, x, y + 0.5f, width, 1f, alpha = 0.10f)
    oval(color, x, y + 0.52f, width, 1f)
}

/** Un arbre rond posé en [y] ; sans feuilles si [crown] est nul. */
internal fun Square.tree(x: Float, y: Float, scale: Float, crown: Color?) {
    val trunk = Color(0xFF9A6A3C)
    if (crown == null) {
        polygon(trunk, x - 0.05f * scale to y, x - 0.02f * scale to y - 0.72f * scale, x + 0.02f * scale to y - 0.72f * scale, x + 0.05f * scale to y)
        for ((dx, dy) in listOf(-0.24f to 0.6f, 0.24f to 0.58f, -0.17f to 0.4f, 0.19f to 0.38f)) {
            line(trunk, x to y - (dy - 0.22f) * scale, x + dx * scale to y - dy * scale, 0.036f * scale)
        }
        return
    }
    line(trunk, x to y, x to y - 0.34f * scale, 0.08f * scale)
    line(trunk.lit(0.25f), x - 0.018f * scale to y, x - 0.018f * scale to y - 0.3f * scale, 0.018f * scale)
    for ((dx, dy) in listOf(-0.16f to 0.4f, 0.17f to 0.4f, 0f to 0.55f, 0f to 0.36f)) circle(crown.deep(0.2f), x + dx * scale, y - dy * scale + 0.02f * scale, 0.185f * scale)
    for ((dx, dy) in listOf(-0.16f to 0.42f, 0.16f to 0.42f, 0f to 0.57f, 0f to 0.41f)) circle(crown, x + dx * scale, y - dy * scale, 0.175f * scale)
    for ((dx, dy, r) in listOf(Triple(-0.06f, 0.63f, 0.07f), Triple(-0.21f, 0.47f, 0.05f), Triple(0.1f, 0.48f, 0.05f))) circle(crown.lit(0.35f), x + dx * scale, y - dy * scale, r * scale, alpha = 0.75f)
}

/** Une petite maison posée en [y]. [glowing] : les fenêtres sont allumées. */
internal fun Square.cottage(x: Float, y: Float, scale: Float, glowing: Boolean = false, roof: Color = Roof) {
    val pane = if (glowing) SunYellow else Color(0xFF9AD3F7)
    val wall = if (glowing) Color(0xFFD9CDBE) else Color(0xFFFFF5E3)
    block(roof.deep(0.2f), x + 0.1f * scale, y - 0.47f * scale, 0.07f * scale, 0.16f * scale, corner = 0.01f, thick = 0f)
    rect(wall, x - 0.2f * scale, y - 0.28f * scale, 0.4f * scale, 0.28f * scale, corner = 0.015f)
    rect(wall.deep(0.1f), x - 0.2f * scale, y - 0.28f * scale, 0.4f * scale, 0.045f * scale, corner = 0f)
    wedge(roof, x - 0.27f * scale to y - 0.25f * scale, x to y - 0.49f * scale, x + 0.27f * scale to y - 0.25f * scale, corner = 0.03f * scale, thick = 0.02f * scale)
    rect(Color(0xFF9A6A3C), x - 0.05f * scale, y - 0.16f * scale, 0.1f * scale, 0.16f * scale, corner = 0.03f * scale)
    circle(SunYellow, x + 0.026f * scale, y - 0.075f * scale, 0.01f * scale)
    for (dx in listOf(-0.16f, 0.08f)) {
        rect(Color.White, x + dx * scale - 0.01f * scale, y - 0.19f * scale, 0.1f * scale, 0.1f * scale, corner = 0.015f * scale)
        rect(pane, x + dx * scale, y - 0.18f * scale, 0.08f * scale, 0.08f * scale, corner = 0.01f * scale)
    }
}

internal fun DrawScope.scene(moment: Moment) = inSquare {
    fun dots(color: Color, radius: Float, vararg points: Pair<Float, Float>) = points.forEach { (x, y) -> circle(color, x, y, radius) }
    fun flower(color: Color, x: Float, y: Float) {
        for ((dx, dy) in listOf(0f to -0.024f, 0.023f to -0.007f, 0.014f to 0.02f, -0.014f to 0.02f, -0.023f to -0.007f)) circle(color, x + dx, y + dy, 0.017f)
        circle(SunYellow, x, y, 0.014f)
    }

    when (moment) {
        Moment.DAY -> {
            sky()
            sun(0.8f, 0.2f, 0.11f)
            cloud(0.27f, 0.22f, 0.95f)
            hill(Grass.lit(0.25f), 0.85f, 0.62f, 1.1f)
            hill(Grass, 0.3f, 0.72f, 1.6f)
            cottage(0.46f, 0.84f, 1.05f)
            flower(Color.White, 0.14f, 0.88f)
            flower(Color(0xFFF7A8C4), 0.86f, 0.9f)
        }
        Moment.NIGHT -> {
            fade(Color(0xFF1F2859), Color(0xFF4A5599))
            // Un croissant de lune, dans son halo.
            circle(Color(0xFFFFF0BF), 0.78f, 0.22f, 0.19f, alpha = 0.12f)
            val moon = Path.combine(
                PathOperation.Difference,
                Path().apply { addOval(Rect(at(0.78f, 0.22f), 0.12f * side)) },
                Path().apply { addOval(Rect(at(0.72f, 0.18f), 0.105f * side)) },
            )
            scope.drawPath(moon, Color(0xFFFFF0BF))
            dots(Color.White, 0.014f, 0.14f to 0.16f, 0.32f to 0.1f, 0.5f to 0.2f, 0.12f to 0.42f, 0.9f to 0.46f, 0.58f to 0.07f)
            dots(Color.White.copy(alpha = 0.5f), 0.009f, 0.22f to 0.28f, 0.42f to 0.3f, 0.66f to 0.4f, 0.4f to 0.05f, 0.93f to 0.08f)
            hill(Color(0xFF3D5F6B), 0.85f, 0.64f, 1.1f)
            hill(Color(0xFF34525A), 0.3f, 0.73f, 1.6f)
            cottage(0.46f, 0.84f, 1.05f, glowing = true, roof = Color(0xFFB24E54))
        }
        Moment.MORNING -> {
            // Le soleil sort tout juste de derrière la colline, et le coq chante.
            fade(Color(0xFFBFE0F5), Color(0xFFFFE3C2))
            sun(0.76f, 0.5f, 0.13f)
            cloud(0.3f, 0.2f, 0.8f, Color(0xFFFFF6EE))
            hill(Grass.lit(0.3f), 0.85f, 0.58f, 1.1f)
            hill(Grass.lit(0.08f), 0.3f, 0.7f, 1.6f)
            cottage(0.28f, 0.82f, 0.8f)
            Square(scope, 0.34f * side, at(0.6f, 0.6f)).rooster()
        }
        Moment.NOON -> {
            sky()
            sun(0.5f, 0.17f, 0.12f)
            cloud(0.14f, 0.24f, 0.6f)
            cloud(0.87f, 0.3f, 0.6f)
            hill(Grass.lit(0.25f), 0.85f, 0.6f, 1.1f)
            hill(Grass, 0.3f, 0.7f, 1.6f)
            // La table est mise dehors.
            for (x in listOf(0.26f, 0.7f)) block(WoodDark, x, 0.7f, 0.045f, 0.22f, corner = 0.01f, thick = 0.008f)
            block(Wood, 0.18f, 0.66f, 0.64f, 0.06f, corner = 0.02f, thick = 0.018f)
            Square(scope, 0.3f * side, at(0.35f, 0.47f)).meal()
        }
        Moment.EVENING -> {
            // Le soleil se couche, et la maison s'allume.
            fade(Color(0xFF7E6BB5), Color(0xFFFFAE6B))
            cloud(0.68f, 0.18f, 0.8f, Color(0xFFE2A4B8))
            circle(Color(0xFFFFD98A), 0.17f, 0.55f, 0.19f, alpha = 0.3f)
            circle(Color(0xFFFF8A4C), 0.17f, 0.55f, 0.115f)
            hill(Color(0xFF6E8F6A), 0.12f, 0.58f, 1.1f)
            hill(Color(0xFF567A60), 0.72f, 0.7f, 1.6f)
            cottage(0.6f, 0.84f, 1.05f, glowing = true, roof = Color(0xFFC4554C))
        }
        Moment.SPRING -> {
            sky()
            cloud(0.2f, 0.18f, 0.8f)
            hill(Grass.lit(0.25f), 0.15f, 0.68f, 1.2f)
            hill(Grass, 0.7f, 0.76f, 1.6f)
            tree(0.5f, 0.86f, 1f, Color(0xFFF9B3CD))
            dots(Color.White, 0.016f, 0.34f to 0.42f, 0.45f to 0.5f, 0.52f to 0.24f, 0.63f to 0.38f, 0.7f to 0.47f, 0.41f to 0.3f)
            flower(Hue.RED.color, 0.16f, 0.88f)
            flower(Color(0xFFB08CF0), 0.3f, 0.94f)
            flower(Color.White, 0.76f, 0.92f)
            flower(Hue.RED.color, 0.9f, 0.86f)
        }
        Moment.SUMMER -> {
            sky()
            sun(0.84f, 0.17f, 0.12f)
            hill(Grass.lit(0.25f), 0.15f, 0.68f, 1.2f)
            hill(Grass, 0.7f, 0.76f, 1.6f)
            tree(0.44f, 0.86f, 1f, Color(0xFF3FA65E))
            dots(Hue.RED.color, 0.022f, 0.32f to 0.44f, 0.46f to 0.34f, 0.56f to 0.48f)
        }
        Moment.AUTUMN -> {
            fade(Color(0xFFC6D7E3), Color(0xFFF1EADF))
            cloud(0.78f, 0.16f, 0.8f, Color(0xFFEFF3F6))
            hill(Color(0xFFDCC48D), 0.15f, 0.68f, 1.2f)
            hill(Color(0xFFCBAE72), 0.7f, 0.76f, 1.6f)
            tree(0.5f, 0.86f, 1f, Color(0xFFEE8E36))
            for ((x, y, turn) in listOf(Triple(0.15f, 0.6f, 30f), Triple(0.83f, 0.66f, -40f), Triple(0.24f, 0.86f, 70f), Triple(0.38f, 0.93f, 10f), Triple(0.68f, 0.89f, -20f), Triple(0.86f, 0.92f, 50f), Triple(0.12f, 0.93f, -60f))) {
                leaf(if (turn > 20f) Color(0xFFD9622B) else Color(0xFFF2B632), x, y, 0.09f, turn)
            }
        }
        Moment.WINTER -> {
            fade(Color(0xFF9DBBDA), Color(0xFFDCE8F4))
            hill(Color(0xFFD9E7F5), 0.15f, 0.68f, 1.2f)
            hill(SnowField, 0.7f, 0.76f, 1.6f)
            tree(0.5f, 0.86f, 1f, null)
            for ((x, y) in listOf(0.26f to 0.24f, 0.74f to 0.26f, 0.5f to 0.13f)) circle(Color.White, x, y, 0.028f)
            dots(Color.White, 0.02f, 0.14f to 0.14f, 0.36f to 0.08f, 0.62f to 0.1f, 0.86f to 0.16f, 0.1f to 0.44f, 0.88f to 0.46f, 0.2f to 0.62f, 0.8f to 0.62f)
            dots(Color.White.copy(alpha = 0.7f), 0.012f, 0.24f to 0.36f, 0.72f to 0.4f, 0.06f to 0.28f, 0.94f to 0.32f, 0.34f to 0.5f, 0.64f to 0.54f)
        }
    }
}

/** Une feuille pointue, longue de [length], penchée de [turn] degrés. */
internal fun Square.leaf(color: Color, x: Float, y: Float, length: Float, turn: Float) = scope.rotate(turn, at(x, y)) {
    val (from, to) = at(x - length / 2f, y) to at(x + length / 2f, y)
    val half = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(at(x, y).x, at(x, y - length * 0.62f).y, to.x, to.y)
        quadraticTo(at(x, y).x, at(x, y + length * 0.62f).y, from.x, from.y)
        close()
    }
    drawPath(half, color)
    drawLine(color.deep(0.24f), from, to, strokeWidth = length * side * 0.07f, cap = StrokeCap.Round)
}

internal fun Square.landscape(landscape: Landscape) {
    sky()
    when (landscape) {
        Landscape.SEA -> {
            sun(0.8f, 0.2f, 0.1f)
            cloud(0.28f, 0.2f, 0.9f)
            fade(Color(0xFF4AA5E6), Color(0xFF2F83CE), from = 0.46f)
            // Un voilier au loin.
            polygon(Color.White, 0.36f to 0.3f, 0.36f to 0.47f, 0.48f to 0.47f)
            polygon(Color(0xFFFFE08A), 0.345f to 0.34f, 0.345f to 0.47f, 0.26f to 0.47f)
            polygon(Roof, 0.24f to 0.485f, 0.5f to 0.485f, 0.45f to 0.545f, 0.29f to 0.545f)
            for ((x, y) in listOf(0.08f to 0.62f, 0.56f to 0.6f, 0.3f to 0.71f)) {
                curve(Color.White, x to y, x + 0.07f to y - 0.05f, x + 0.14f to y, 0.016f, alpha = 0.85f)
                curve(Color.White, x + 0.14f to y, x + 0.21f to y - 0.05f, x + 0.28f to y, 0.016f, alpha = 0.85f)
            }
            hill(Color.White, 0.75f, 0.775f, 2.1f)
            hill(Color(0xFFF6DCA6), 0.75f, 0.8f, 2.1f)
            // Une étoile de mer et deux coquillages.
            star(Color(0xFFF2856D), 0.76f, 0.9f, 0.06f)
            circle(Color.White, 0.34f, 0.94f, 0.02f)
            circle(Color(0xFFF7B6CF), 0.44f, 0.91f, 0.018f)
        }
        Landscape.MOUNTAIN -> {
            cloud(0.82f, 0.16f, 0.7f)
            peak(0.76f, 0.24f, 0.4f, Color(0xFFA6B4CC))
            peak(0.35f, 0.1f, 0.5f, Color(0xFF8495B4))
            hill(Color(0xFF6DBB7A), 0.2f, 0.74f, 1.4f)
            hill(Color(0xFF4FA768), 0.85f, 0.8f, 1.5f)
            for ((x, y, scale) in listOf(Triple(0.13f, 0.84f, 1f), Triple(0.27f, 0.9f, 1.15f), Triple(0.72f, 0.9f, 1.1f), Triple(0.87f, 0.94f, 1.25f))) fir(x, y, scale)
        }
        Landscape.COUNTRY -> {
            sun(0.17f, 0.18f, 0.09f)
            cloud(0.7f, 0.18f, 0.85f)
            hill(Grass.lit(0.3f), 0.85f, 0.5f, 1.3f)
            hill(Grass, 0.12f, 0.58f, 1.2f)
            tree(0.24f, 0.7f, 0.62f, Color(0xFF3FA65E))
            cottage(0.64f, 0.72f, 0.66f)
            hill(Color(0xFFF3D36B), 0.5f, 0.74f, 2.4f)
            for (x in listOf(0.04f, 0.22f, 0.4f, 0.58f, 0.76f, 0.94f)) curve(Color(0xFFDDB242), 0.5f + (x - 0.5f) * 0.8f to 0.79f, x to 0.88f, 0.5f + (x - 0.5f) * 1.35f to 1f, 0.018f)
        }
        Landscape.CITY -> {
            cloud(0.86f, 0.12f, 0.6f)
            cloud(0.14f, 0.18f, 0.6f)
            for ((x, top, wall) in listOf(Triple(0.03f, 0.36f, Color(0xFFF09A76)), Triple(0.28f, 0.14f, Color(0xFF8AA0CC)), Triple(0.53f, 0.42f, Color(0xFFF6D46C)), Triple(0.77f, 0.24f, Color(0xFF8CCBA6)))) {
                rect(wall, x, top, 0.21f, 0.86f - top, corner = 0.025f)
                rect(wall.deep(0.16f), x + 0.165f, top + 0.01f, 0.045f, 0.85f - top, corner = 0.01f)
                rect(wall.deep(0.3f), x - 0.008f, top - 0.012f, 0.226f, 0.035f, corner = 0.012f)
                var y = top + 0.065f
                while (y < 0.7f) {
                    for (dx in listOf(0.03f, 0.1f)) rect(if ((y * 50 + dx * 90).toInt() % 3 == 0) SunYellow else Color(0xFFEAF6FF), x + dx, y, 0.045f, 0.065f, corner = 0.01f)
                    y += 0.115f
                }
            }
            for (x in listOf(0.26f, 0.755f)) tree(x, 0.84f, 0.3f, Color(0xFF3FA65E))
            rect(Color(0xFF5F6B88), 0f, 0.83f, 1f, 0.17f, corner = 0f)
            rect(Color(0xFFCBD3E2), 0f, 0.815f, 1f, 0.03f, corner = 0f)
            for (x in listOf(0.06f, 0.38f, 0.7f)) rect(Color.White, x, 0.925f, 0.2f, 0.022f, corner = 0.01f)
        }
    }
}

/** Une montagne enneigée, de sommet ([x], [top]) et de demi-largeur [half]. */
private fun Square.peak(x: Float, top: Float, half: Float, rock: Color) {
    val foot = 0.9f
    polygon(rock, x to top, x + half to foot, x - half to foot, corner = 0.05f)
    // Le versant à l'ombre.
    polygon(rock.deep(0.16f), x + 0.005f to top + 0.02f, x + half to foot, x + half * 0.1f to foot, x + 0.05f to top + 0.34f, corner = 0.02f)
    val cap = 0.17f
    fun edge(depth: Float) = half * depth / (foot - top)
    polygon(
        Color.White, x to top - 0.005f, x + edge(cap) to top + cap, x + edge(cap) * 0.45f to top + cap * 0.82f, x to top + cap * 1.25f, x - edge(cap) * 0.5f to top + cap * 0.85f, x - edge(cap) to top + cap,
        corner = 0.02f,
    )
}

private fun Square.fir(x: Float, y: Float, scale: Float) {
    val green = Color(0xFF2E8757)
    rect(Color(0xFF9A6A3C), x - 0.012f * scale, y - 0.04f * scale, 0.024f * scale, 0.05f * scale, corner = 0f)
    for ((drop, half) in listOf(0.03f to 0.07f, 0.09f to 0.055f, 0.145f to 0.04f)) {
        polygon(green.lit(drop), x to y - (drop + 0.09f) * scale, x + half * scale to y - drop * scale, x - half * scale to y - drop * scale, corner = 0.012f)
    }
}

/** Une étoile à cinq branches rondes. */
internal fun Square.star(color: Color, x: Float, y: Float, radius: Float) {
    for (i in 0 until 5) {
        val angle = Math.toRadians(-90.0 + 72 * i)
        line(color, x to y, x + radius * 0.75f * cos(angle).toFloat() to y + radius * 0.75f * sin(angle).toFloat(), radius * 0.62f)
    }
}

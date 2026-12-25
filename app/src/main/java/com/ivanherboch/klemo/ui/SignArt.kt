package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.ivanherboch.klemo.content.Sketch

/** Les signes : à plat et sans ombre, comme l'enfant les voit sur les flacons, les poteaux et les boutons. Tout le reste a son image, voir [image]. */
internal fun Square.sign(sketch: Sketch) = when (sketch) {
    Sketch.POISON_SIGN -> poisonSign()
    Sketch.FIRE_SIGN -> fireSign()
    Sketch.SHOCK_SIGN -> shockSign()
    Sketch.YES -> yes()
    Sketch.NO -> no()
    else -> error("$sketch a une image")
}

/** Le losange blanc bordé de rouge des produits dangereux. */
private inline fun Square.dangerSign(symbol: Square.() -> Unit) {
    wedge(Cherry, 0.5f to 0.01f, 0.97f to 0.48f, 0.5f to 0.95f, 0.03f to 0.48f, corner = 0.03f, thick = 0.022f)
    polygon(Color.White, 0.5f to 0.11f, 0.87f to 0.48f, 0.5f to 0.85f, 0.13f to 0.48f, corner = 0.02f)
    symbol()
}

private fun Square.poisonSign() = dangerSign {
    for (s in listOf(-1f, 1f)) {
        line(Midnight, 0.5f - s * 0.19f to 0.56f, 0.5f + s * 0.19f to 0.7f, 0.035f)
        for ((x, y) in listOf(-0.2f to 0.54f, -0.215f to 0.58f, 0.2f to 0.68f, 0.185f to 0.72f)) circle(Midnight, 0.5f + s * x, y, 0.024f)
    }
    circle(Midnight, 0.5f, 0.4f, 0.155f)
    rect(Midnight, 0.42f, 0.48f, 0.16f, 0.12f, corner = 0.03f)
    for (s in listOf(-1f, 1f)) circle(Color.White, 0.5f + s * 0.062f, 0.4f, 0.042f)
    polygon(Color.White, 0.5f to 0.44f, 0.525f to 0.49f, 0.475f to 0.49f, corner = 0.004f)
    for (x in listOf(0.465f, 0.5f, 0.535f)) line(Color.White, x to 0.54f, x to 0.585f, 0.009f)
}

private fun Square.fireSign() = dangerSign {
    shape(Midnight, 0.52f to 0.22f, 0.6f to 0.36f, 0.66f to 0.48f, 0.62f to 0.63f, 0.5f to 0.68f, 0.38f to 0.62f, 0.35f to 0.48f, 0.42f to 0.42f, 0.46f to 0.34f)
    flame(Color.White, 0.51f, 0.67f, 0.18f)
    line(Midnight, 0.36f to 0.735f, 0.64f to 0.735f, 0.03f)
}

/** Le triangle jaune du danger électrique. */
private fun Square.shockSign() {
    wedge(Midnight, 0.5f to 0.04f, 0.98f to 0.88f, 0.02f to 0.88f, corner = 0.06f, thick = 0.022f)
    polygon(Sunny, 0.5f to 0.15f, 0.88f to 0.82f, 0.12f to 0.82f, corner = 0.04f)
    polygon(Midnight, 0.55f to 0.29f, 0.38f to 0.58f, 0.49f to 0.57f, 0.44f to 0.77f, 0.63f to 0.49f, 0.51f to 0.5f, corner = 0.004f)
}

private fun Square.yes() {
    disc(Leafy, 0.5f, 0.48f, 0.42f, thick = 0.034f, shadow = true)
    trail(Color.White, 0.1f, 0.31f to 0.49f, 0.45f to 0.63f, 0.7f to 0.34f)
}

private fun Square.no() {
    disc(Cherry, 0.5f, 0.48f, 0.42f, thick = 0.034f, shadow = true)
    line(Color.White, 0.35f to 0.33f, 0.65f to 0.63f, 0.1f)
    line(Color.White, 0.65f to 0.33f, 0.35f to 0.63f, 0.1f)
}

/** Un trait qui passe par tous les [points], arrondi à chaque coude. */
private fun Square.trail(color: Color, width: Float, vararg points: Pair<Float, Float>) = points.toList().zipWithNext().forEach { (from, to) -> line(color, from, to, width) }

/** Une tache aux bords ronds, dont le contour passe par tous les [points]. */
private fun Square.shape(color: Color, vararg points: Pair<Float, Float>) {
    val spots = points.map { (x, y) -> at(x, y) }
    fun spot(index: Int): Offset = spots[(index + spots.size) % spots.size]
    val outline = Path().apply {
        moveTo(spots[0].x, spots[0].y)
        for (i in spots.indices) {
            val leaving = spot(i) + (spot(i + 1) - spot(i - 1)) / 6f
            val arriving = spot(i + 1) - (spot(i + 2) - spot(i)) / 6f
            cubicTo(leaving.x, leaving.y, arriving.x, arriving.y, spot(i + 1).x, spot(i + 1).y)
        }
        close()
    }
    scope.drawPath(outline, color)
}

/** Une flamme : une goutte la pointe en haut, haute de [height]. */
private fun Square.flame(color: Color, x: Float, y: Float, height: Float) = shape(
    color, x to y - height, x + height * 0.16f to y - height * 0.62f, x + height * 0.33f to y - height * 0.28f, x + height * 0.18f to y - height * 0.02f,
    x - height * 0.18f to y - height * 0.02f, x - height * 0.33f to y - height * 0.28f, x - height * 0.16f to y - height * 0.62f,
)

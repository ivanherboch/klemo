package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

// Les couleurs et les gestes communs aux dessins de `Sketch` : voir SketchArt.kt.

internal val Midnight = Color(0xFF22304F)
internal val Steel = Color(0xFFB7C3D8)
internal val SteelDark = Color(0xFF7F8CA8)
internal val Paper = Color(0xFFF3F6FD)
internal val PaperLine = Color(0xFFB9C6E2)
internal val Buttery = Color(0xFFFFEFC9)
internal val SkinTone = Color(0xFFFFD2AC)
internal val Tangerine = Color(0xFFF08A24)
internal val Grape = Color(0xFF8A4FC7)
internal val Rosy = Color(0xFFF78FB0)
internal val Cherry = Color(0xFFE64A3F)
internal val Ocean = Color(0xFF2F6BE0)
internal val Leafy = Color(0xFF33AB6D)
internal val Sunny = Color(0xFFFFC633)
internal val Pane = Color(0xFFBFE3FA)

/** L'ombre posée au sol. */
internal fun Square.floor(width: Float = 0.6f, y: Float = 0.93f, x: Float = 0.5f) = oval(Midnight, x, y, width, 0.06f, alpha = 0.10f)

/** Un œil rond et son reflet. */
internal fun Square.eye(x: Float, y: Float, radius: Float = 0.028f) {
    circle(Midnight, x, y, radius)
    circle(Color.White, x + radius * 0.3f, y - radius * 0.35f, radius * 0.34f)
}

/** Une courbe fermée et ronde qui passe par tous les [points]. */
internal fun Square.rounded(vararg points: Pair<Float, Float>): Path = Path().apply {
    val spots = points.map { (x, y) -> at(x, y) }
    fun spot(index: Int): Offset = spots[(index + spots.size) % spots.size]
    moveTo(spots[0].x, spots[0].y)
    for (i in spots.indices) {
        val leaving = spot(i) + (spot(i + 1) - spot(i - 1)) / 6f
        val arriving = spot(i + 1) - (spot(i + 2) - spot(i)) / 6f
        cubicTo(leaving.x, leaving.y, arriving.x, arriving.y, spot(i + 1).x, spot(i + 1).y)
    }
    close()
}

/** Une forme molle, plate ou épaisse de [thick]. */
internal fun Square.blob(color: Color, vararg points: Pair<Float, Float>, thick: Float = 0f) =
    if (thick == 0f) scope.drawPath(rounded(*points), color) else scope.piece(rounded(*points), color, thick * side, shadow = false)

/** Un trait qui passe par tous les [points], arrondi à chaque coude. */
internal fun Square.trail(color: Color, width: Float, vararg points: Pair<Float, Float>) = points.toList().zipWithNext().forEach { (from, to) -> line(color, from, to, width) }

/** Un arc de cercle, de [start] degrés (zéro à droite, dans le sens des aiguilles) sur [sweep] degrés. */
internal fun Square.arc(color: Color, x: Float, y: Float, radius: Float, start: Float, sweep: Float, width: Float) = Rect(at(x, y), radius * side).let {
    scope.drawArc(color, start, sweep, useCenter = false, topLeft = it.topLeft, size = it.size, style = Stroke(width * side, cap = StrokeCap.Round))
}

/** Le point à [degrees] (zéro en haut, dans le sens des aiguilles d'une montre) et à [radius] du centre ([x], [y]). */
internal fun around(x: Float, y: Float, radius: Float, degrees: Float): Pair<Float, Float> {
    val angle = Math.toRadians(degrees.toDouble())
    return x + radius * sin(angle).toFloat() to y - radius * cos(angle).toFloat()
}

/** Des nuages de vapeur ou une flamme : une goutte la pointe en haut, haute de [height]. */
internal fun Square.flame(color: Color, x: Float, y: Float, height: Float) = blob(
    color, x to y - height, x + height * 0.16f to y - height * 0.62f, x + height * 0.33f to y - height * 0.28f, x + height * 0.18f to y - height * 0.02f,
    x - height * 0.18f to y - height * 0.02f, x - height * 0.33f to y - height * 0.28f, x - height * 0.16f to y - height * 0.62f,
)

/** Une goutte d'eau. */
internal fun Square.droplet(x: Float, y: Float, height: Float, color: Color = Water) = flame(color, x, y, height)

/** Une feuille de papier, avec [lines] lignes d'écriture à partir de [from]. */
internal fun Square.sheet(x: Float = 0.18f, y: Float = 0.07f, width: Float = 0.64f, height: Float = 0.82f, lines: Int = 0, from: Float = 0.5f, ink: Color = PaperLine) {
    floor(width * 0.95f)
    block(Paper, x, y, width, height, corner = 0.035f, thick = 0.02f)
    for (i in 0 until lines) line(ink, x + 0.08f to from + i * 0.085f, x + width - (if (i % 2 == 0) 0.08f else 0.18f) to from + i * 0.085f, 0.022f)
}

/** Un cadran et ses deux aiguilles, à l'heure juste. */
internal fun Square.dial(x: Float, y: Float, radius: Float, hour: Int, rim: Color) {
    disc(rim, x, y, radius, thick = radius * 0.08f)
    circle(Color.White, x, y, radius * 0.82f)
    for (mark in 0 until 12) line(Midnight, around(x, y, radius * if (mark % 3 == 0) 0.62f else 0.68f, mark * 30f), around(x, y, radius * 0.73f, mark * 30f), radius * if (mark % 3 == 0) 0.07f else 0.04f)
    line(Midnight, x to y, around(x, y, radius * 0.6f, 0f), radius * 0.075f)
    line(Cherry, x to y, around(x, y, radius * 0.4f, hour * 30f), radius * 0.1f)
    circle(Midnight, x, y, radius * 0.09f)
}

/** Trois bandes de couleur, debout ou couchées. */
internal fun Square.stripes(colors: List<Color>, x: Float, y: Float, width: Float, height: Float, upright: Boolean) = colors.forEachIndexed { index, color ->
    if (upright) rect(color, x + width * index / colors.size, y, width / colors.size + 0.002f, height, corner = 0f) else rect(color, x, y + height * index / colors.size, width, height / colors.size + 0.002f, corner = 0f)
}

/** Un petit drapeau bleu, blanc, rouge sur sa hampe, dont le pied est en ([x], [y]). */
internal fun Square.frenchFlag(x: Float, y: Float, scale: Float = 1f) {
    line(SteelDark, x to y, x to y - 0.22f * scale, 0.014f * scale)
    stripes(listOf(Ocean, Color.White, Cherry), x + 0.007f * scale, y - 0.215f * scale, 0.17f * scale, 0.11f * scale, upright = true)
}

/** Un disque plein et un signe blanc. */
internal fun Square.badge(color: Color, x: Float = 0.5f, y: Float = 0.48f, radius: Float = 0.42f) = disc(color, x, y, radius, thick = radius * 0.08f, shadow = true)

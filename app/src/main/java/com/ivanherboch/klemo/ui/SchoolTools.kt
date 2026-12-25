package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

// Les couleurs et les gestes communs aux cartes d'école et aux signes : voir SchoolArt.kt et SignArt.kt.

internal val Midnight = Color(0xFF22304F)
internal val Steel = Color(0xFFB7C3D8)
internal val Paper = Color(0xFFF3F6FD)
internal val PaperLine = Color(0xFFB9C6E2)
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

/** Un arc de cercle, de [start] degrés (zéro à droite, dans le sens des aiguilles) sur [sweep] degrés. */
internal fun Square.arc(color: Color, x: Float, y: Float, radius: Float, start: Float, sweep: Float, width: Float) = Rect(at(x, y), radius * side).let {
    scope.drawArc(color, start, sweep, useCenter = false, topLeft = it.topLeft, size = it.size, style = Stroke(width * side, cap = StrokeCap.Round))
}

/** Le point à [degrees] (zéro en haut, dans le sens des aiguilles d'une montre) et à [radius] du centre ([x], [y]). */
internal fun around(x: Float, y: Float, radius: Float, degrees: Float): Pair<Float, Float> {
    val angle = Math.toRadians(degrees.toDouble())
    return x + radius * sin(angle).toFloat() to y - radius * cos(angle).toFloat()
}

/** Trois bandes de couleur, debout ou couchées. */
internal fun Square.stripes(colors: List<Color>, x: Float, y: Float, width: Float, height: Float, upright: Boolean) = colors.forEachIndexed { index, color ->
    if (upright) rect(color, x + width * index / colors.size, y, width / colors.size + 0.002f, height, corner = 0f) else rect(color, x, y + height * index / colors.size, width, height / colors.size + 0.002f, corner = 0f)
}

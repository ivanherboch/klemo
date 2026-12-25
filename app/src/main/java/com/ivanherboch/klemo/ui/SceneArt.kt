package com.ivanherboch.klemo.ui

import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin

// De quoi composer un paysage à plat : les pages des albums, la nuit de Léo et les prés du tri.

private val SkyHigh = Color(0xFF9AD3F7)
internal val SkyDay = Color(0xFFD9F0FD)
internal val Grass = Color(0xFF8ED081)
internal val SunYellow = Color(0xFFFFC940)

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

/** Une étoile à cinq branches rondes. */
internal fun Square.star(color: Color, x: Float, y: Float, radius: Float) {
    for (i in 0 until 5) {
        val angle = Math.toRadians(-90.0 + 72 * i)
        line(color, x to y, x + radius * 0.75f * cos(angle).toFloat() to y + radius * 0.75f * sin(angle).toFloat(), radius * 0.62f)
    }
}

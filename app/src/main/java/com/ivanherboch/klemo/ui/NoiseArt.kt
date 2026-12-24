package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Sounding
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Ce qui fait du bruit : les instruments de la classe, l'horloge, et la boîte d'où sort un bruit à reconnaître.

private val Gold = Color(0xFFFFC940)
private val Ink = Color(0xFF22304F)

@Composable
internal fun InstrumentArt(kind: Sounding, modifier: Modifier) = Box(modifier, contentAlignment = Alignment.Center) {
    when (kind) {
        Sounding.DRUM -> DrumPicture(Modifier.aspectRatio(1.2f).fillMaxSize())
        Sounding.BELL -> Canvas(Modifier.fillMaxSize()) { inSquare { bell() } }
        Sounding.MARACAS -> Canvas(Modifier.fillMaxSize()) { inSquare { maracas() } }
        Sounding.XYLOPHONE -> Canvas(Modifier.fillMaxSize()) { inSquare { xylophone() } }
        Sounding.CLOCK -> Canvas(Modifier.fillMaxSize()) { inSquare { clock() } }
    }
}

/** Une clochette dorée, un peu penchée, qu'on tient par son manche. */
private fun Square.bell() = scope.rotate(16f, at(0.5f, 0.5f)) {
    ball(Gold.deep(0.35f), 0.5f, 0.84f, 0.07f)
    block(Hue.RED.color, 0.45f, 0.05f, 0.1f, 0.28f, corner = 0.05f, thick = 0.015f)
    val cup = Path().apply {
        fun to(x: Float, y: Float) = at(x, y)
        to(0.5f, 0.27f).let { moveTo(it.x, it.y) }
        val right = listOf(to(0.68f, 0.27f), to(0.7f, 0.42f), to(0.72f, 0.58f), to(0.74f, 0.7f), to(0.82f, 0.74f), to(0.84f, 0.8f))
        cubicTo(right[0].x, right[0].y, right[1].x, right[1].y, right[2].x, right[2].y)
        cubicTo(right[3].x, right[3].y, right[4].x, right[4].y, right[5].x, right[5].y)
        to(0.16f, 0.8f).let { lineTo(it.x, it.y) }
        val left = listOf(to(0.18f, 0.74f), to(0.26f, 0.7f), to(0.28f, 0.58f), to(0.3f, 0.42f), to(0.32f, 0.27f), to(0.5f, 0.27f))
        cubicTo(left[0].x, left[0].y, left[1].x, left[1].y, left[2].x, left[2].y)
        cubicTo(left[3].x, left[3].y, left[4].x, left[4].y, left[5].x, left[5].y)
        close()
    }
    piece(cup, Gold, 0.022f * side, shadow = false)
    line(Color.White, 0.385f to 0.42f, 0.355f to 0.64f, 0.035f, alpha = 0.7f)
    line(Gold.deep(0.3f), 0.24f to 0.735f, 0.76f to 0.735f, 0.014f, alpha = 0.7f)
}

/** Deux maracas croisées, une rouge et une bleue. */
private fun Square.maracas() {
    fun one(color: Color, turn: Float) = scope.rotate(turn, at(0.5f, 0.6f)) {
        line(Wood.deep(0.2f), 0.5f to 0.52f, 0.5f to 0.93f, 0.065f)
        line(WoodLight, 0.49f to 0.52f, 0.49f to 0.92f, 0.02f)
        ball(color, 0.5f, 0.29f, 0.2f)
        for ((x, y) in listOf(0.39f to 0.33f, 0.5f to 0.37f, 0.61f to 0.33f, 0.445f to 0.24f, 0.565f to 0.24f)) circle(Color.White, x, y, 0.02f, alpha = 0.9f)
    }
    one(Hue.BLUE.color, 32f)
    one(Hue.RED.color, -32f)
}

/** Des lames de plus en plus courtes, sur deux barres de bois, et leur baguette. */
private fun Square.xylophone() {
    val bars = listOf(Hue.RED.color, Color(0xFFF08A24), Hue.YELLOW.color, Hue.GREEN.color, Hue.BLUE.color, Color(0xFF8A4FC7))
    line(WoodDark, 0.1f to 0.38f, 0.92f to 0.47f, 0.05f)
    line(WoodDark, 0.1f to 0.76f, 0.92f to 0.65f, 0.05f)
    bars.forEachIndexed { index, color ->
        val height = 0.62f - index * 0.07f
        val x = 0.07f + index * 0.148f
        block(color, x, 0.57f - height / 2f, 0.115f, height, corner = 0.04f, thick = 0.02f)
        for (y in listOf(0.57f - height * 0.33f, 0.57f + height * 0.33f)) circle(Color.White, x + 0.0575f, y, 0.016f, alpha = 0.9f)
    }
    line(Wood.deep(0.16f), 0.93f to 0.07f, 0.55f to 0.26f, 0.035f)
    ball(Hue.RED.color, 0.53f, 0.27f, 0.06f, shadow = true)
}

/** Une horloge ronde qui marque trois heures. */
private fun Square.clock() {
    disc(Hue.BLUE.color, 0.5f, 0.49f, 0.42f, thick = 0.03f, shadow = true)
    circle(Color.White, 0.5f, 0.49f, 0.33f)
    for (hour in 0 until 12) {
        val angle = Math.toRadians(hour * 30.0)
        fun on(radius: Float) = 0.5f + radius * sin(angle).toFloat() to 0.49f - radius * cos(angle).toFloat()
        line(Ink, on(if (hour % 3 == 0) 0.25f else 0.275f), on(0.29f), if (hour % 3 == 0) 0.026f else 0.016f)
    }
    line(Ink, 0.5f to 0.49f, 0.5f to 0.27f, 0.028f)
    line(Hue.RED.color, 0.5f to 0.49f, 0.66f to 0.49f, 0.036f)
    circle(Ink, 0.5f, 0.49f, 0.035f)
}

/** Une boîte mystère entrouverte, d'où s'échappent des notes : on entend, on ne voit pas. */
internal fun Square.noiseBox() {
    oval(Ink, 0.5f, 0.92f, 0.74f, 0.07f, alpha = 0.10f)
    polygon(Ink.lit(0.1f), 0.2f to 0.5f, 0.8f to 0.5f, 0.8f to 0.6f, 0.2f to 0.6f)
    scope.rotate(-38f, at(0.17f, 0.5f)) { block(Hue.BLUE.color.lit(0.12f), 0.15f, 0.44f, 0.7f, 0.09f, corner = 0.03f, thick = 0.02f) }
    note(Hue.RED.color, 0.45f, 0.45f, 1f)
    note(Hue.GREEN.color, 0.64f, 0.36f, 1.15f)
    note(Hue.YELLOW.color, 0.83f, 0.43f, 0.95f)
    block(Hue.BLUE.color, 0.18f, 0.56f, 0.64f, 0.34f, corner = 0.04f, thick = 0.03f)
    // Des petits trous en rond, comme sur un poste de radio.
    circle(Hue.BLUE.color.deep(0.22f), 0.5f, 0.72f, 0.125f)
    circle(Color.White, 0.5f, 0.72f, 0.018f)
    for ((ring, holes) in listOf(0.045f to 6, 0.088f to 12)) for (i in 0 until holes) {
        val angle = 2 * PI * i / holes
        circle(Color.White, 0.5f + ring * cos(angle).toFloat(), 0.72f + ring * sin(angle).toFloat(), 0.013f)
    }
}

/** Une note de musique dont la tête est en ([x], [y]). */
private fun Square.note(color: Color, x: Float, y: Float, scale: Float) {
    val stem = x + 0.034f * scale
    line(color, stem to y, stem to y - 0.16f * scale, 0.018f * scale)
    curve(color, stem to y - 0.16f * scale, stem + 0.075f * scale to y - 0.13f * scale, stem + 0.06f * scale to y - 0.05f * scale, 0.02f * scale)
    scope.rotate(-22f, at(x, y)) { oval(color, x, y, 0.09f * scale, 0.064f * scale) }
}

/** La boîte à jouets en petit, pour la carte de l'accueil : un coffre de bois d'où dépassent des pièces à prendre. */
@Composable
fun ToyBoxArt(modifier: Modifier = Modifier) = Canvas(modifier) {
    inSquare {
        oval(Ink, 0.5f, 0.93f, 0.86f, 0.07f, alpha = 0.12f)
        block(WoodDark, 0.12f, 0.4f, 0.76f, 0.2f, corner = 0.03f, thick = 0f)
        // Un triangle, une balle, un cube et des perles, posés en vrac.
        scope.rotate(-10f, at(0.27f, 0.35f)) { wedge(Hue.YELLOW.color, 0.27f to 0.12f, 0.44f to 0.5f, 0.1f to 0.5f, thick = 0.03f) }
        scope.rotate(12f, at(0.72f, 0.38f)) { block(Hue.GREEN.color, 0.6f, 0.2f, 0.27f, 0.32f, corner = 0.05f, thick = 0.03f) }
        stripedBall(0.5f, 0.32f, radius = 0.165f)
        block(Wood, 0.07f, 0.5f, 0.86f, 0.38f, corner = 0.06f, thick = 0.035f)
        line(WoodLight, 0.14f to 0.55f, 0.6f to 0.55f, 0.016f, alpha = 0.9f)
        for (y in listOf(0.665f, 0.775f)) line(Wood.deep(0.16f), 0.1f to y, 0.9f to y, 0.01f, alpha = 0.7f)
        // Une étoile peinte sur le devant.
        polygon(
            Color.White,
            *Array(10) { i ->
                val angle = PI * i / 5
                val radius = if (i % 2 == 0) 0.125f else 0.058f
                0.5f + radius * sin(angle).toFloat() to 0.715f - radius * cos(angle).toFloat()
            },
        )
    }
}

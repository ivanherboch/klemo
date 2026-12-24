package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

/** L'ardoise, et la craie quand Léo a lu la lettre. */
val SlateBoard = Color(0xFF2B3462)
val SlateGold = Color(0xFFFFC940)

private val EraserTip = Color(0xFFFFB3C7)

/** Un « a » à la craie et l'étincelle de Léo : on écrit, il lit. */
@Composable
fun SlateArt(modifier: Modifier = Modifier) = Canvas(modifier) {
    val unit = size.height
    val left = size.width / 2f - unit * 0.62f
    fun at(x: Float, y: Float) = Offset(left + x * unit, y * unit)
    val chalk = Stroke(unit * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val letter = Path().apply {
        fun go(x: Float, y: Float) = at(x, y).let { lineTo(it.x, it.y) }
        at(0.16f, 0.76f).let { moveTo(it.x, it.y) }
        go(0.39f, 0.25f)
        go(0.60f, 0.76f)
        at(0.25f, 0.58f).let { moveTo(it.x, it.y) }
        go(0.53f, 0.57f)
    }
    drawPath(letter, Color.White, style = chalk)
    drawSparkle(at(0.92f, 0.40f), unit * 0.21f)
    drawSparkle(at(1.13f, 0.69f), unit * 0.11f)
}

/** Étincelle à quatre branches. */
private fun DrawScope.drawSparkle(center: Offset, radius: Float) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, SlateGold)
    // Des branches un peu dodues, comme le reste du dessin.
    drawPath(path, SlateGold, style = Stroke(radius * 0.22f, join = StrokeJoin.Round))
}

/** Une gomme posée sur son trait effacé. */
@Composable
fun EraserArt(modifier: Modifier = Modifier) = Canvas(modifier) {
    val unit = size.minDimension
    val middle = Offset(size.width / 2f, size.height / 2f)
    val body = Size(unit * 0.74f, unit * 0.36f)
    val corner = CornerRadius(unit * 0.09f)
    rotate(-38f, pivot = middle) {
        val top = Offset(middle.x - body.width / 2f, middle.y - body.height / 2f - unit * 0.04f)
        drawRoundRect(EraserTip, top, body, corner)
        drawRoundRect(Color.White, top + Offset(body.width * 0.36f, 0f), Size(body.width * 0.64f, body.height), corner)
        drawRect(Color.White, top + Offset(body.width * 0.36f, 0f), Size(body.width * 0.2f, body.height))
    }
    val ground = middle.y + unit * 0.42f
    drawLine(Color.White, Offset(middle.x - unit * 0.30f, ground), Offset(middle.x + unit * 0.38f, ground), strokeWidth = unit * 0.07f, cap = StrokeCap.Round)
}

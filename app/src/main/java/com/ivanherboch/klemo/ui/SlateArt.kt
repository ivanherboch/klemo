package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.LetterStrokes

/** L'ardoise, et la craie quand Léo a lu la lettre. */
val SlateBoard = Color(0xFF2B3462)
val SlateGold = Color(0xFFFFC940)

private val EraserTip = Color(0xFFFFB3C7)

/** Une ardoise dans son cadre de bois ; [frame] : largeur du cadre. Le contenu se place à l'intérieur avec la même marge. */
fun Modifier.woodenSlate(frame: Dp, corner: Dp): Modifier = drawWithCache {
    val edge = frame.toPx()
    val radius = CornerRadius(corner.toPx())
    val inside = Size(size.width - 2 * edge, size.height - 2 * edge)
    val insideRadius = CornerRadius((corner.toPx() - edge * 0.7f).coerceAtLeast(edge * 0.4f))
    val wood = Brush.linearGradient(listOf(Wood.lit(0.34f), Wood.lit(0.08f), Wood), Offset.Zero, Offset(size.width, size.height))
    val board = Brush.linearGradient(listOf(SlateBoard.lit(0.10f), SlateBoard), Offset(edge, edge), Offset(size.width * 0.7f, size.height * 0.7f))
    onDrawBehind {
        drawRoundRect(Wood.deep(0.34f), Offset(0f, edge * 0.5f), size, radius)
        drawRoundRect(wood, Offset.Zero, size, radius)
        // Un filet de lumière en haut du cadre, puis l'ardoise creusée dedans.
        drawRoundRect(Color.White, Offset(edge * 0.12f, edge * 0.12f), Size(size.width - edge * 0.24f, size.height - edge * 0.24f), radius, alpha = 0.35f, style = Stroke(edge * 0.12f))
        drawRoundRect(Wood.deep(0.45f), Offset(edge, edge * 0.86f), inside, insideRadius)
        drawRoundRect(board, Offset(edge, edge), inside, insideRadius)
    }
}

/** La lettre [sign] à la craie et l'étincelle de Léo : on écrit, il lit. */
@Composable
private fun ChalkArt(sign: String, modifier: Modifier = Modifier) {
    val strokes = remember(sign) { LetterStrokes.strokesFor(sign) }
    Canvas(modifier) {
        val unit = minOf(size.height, size.width / CHALK_WIDTH)
        val left = (size.width - unit * CHALK_WIDTH) / 2f
        val top = (size.height - unit) / 2f
        fun at(x: Float, y: Float) = Offset(left + x * unit, top + y * unit)
        val chalk = Stroke(unit * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        for (stroke in strokes) {
            val line = Path().apply {
                stroke.forEachIndexed { i, point -> at(point.x * 0.78f, 0.11f + point.y * 0.78f).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
            }
            drawPath(line, Color.White, style = chalk)
        }
        drawSparkle(at(0.88f, 0.34f), unit * 0.20f)
        drawSparkle(at(1.05f, 0.64f), unit * 0.11f)
    }
}

/** Largeur du dessin, pour une hauteur de un. */
private const val CHALK_WIDTH = 1.2f

/** L'ardoise magique en petit, pour la carte de l'accueil : son cadre de bois, une lettre à la craie, et le crayon qui vient de l'écrire. */
@Composable
fun SlateArt(sign: String, modifier: Modifier = Modifier) = FitInside(modifier) {
    Box(Modifier.size(width = 150.dp, height = 128.dp)) {
        ChalkArt(sign, Modifier.size(width = 142.dp, height = 118.dp).woodenSlate(frame = 9.dp, corner = 20.dp).padding(17.dp))
        Canvas(Modifier.align(Alignment.BottomEnd).size(width = 34.dp, height = 74.dp).rotate(-32f)) { rotate(180f) { pencil(Face.Pencil(1f, Hue.RED)) } }
    }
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

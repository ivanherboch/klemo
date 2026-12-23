package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.StrokePoint
import kotlin.math.atan2

// Dessins de l'ardoise de tracé. Les points d'un trait vont de 0 à 1 dans chaque sens.

/** Barre droite de `b, d, p, q`, en vert : repère contre les lettres en miroir. */
internal val TracingStem = Color(0xFFBFEBD2)

/** Couloir de la lettre, à remplir du doigt. */
internal val TracingLane = Color(0xFFDFE7FB)
private val TracingDashes = Color(0xFF8FA9EC)
private val GroundLine = Color(0xFFC3CBE2)
private val FaintLine = Color(0xFFE6EAF5)
private val TargetOrange = Color(0xFFF07A24)

private fun DrawScope.at(point: StrokePoint) = Offset(point.x * size.width, point.y * size.height)

/** Lignes d'écriture scolaires très douces : ciel, médiane ou herbe, terre, et sous-sol si la lettre descend. */
internal fun DrawScope.drawWritingLines(uppercase: Boolean, hasDescender: Boolean) {
    fun line(height: Float, color: Color, width: Dp = 2.dp) {
        val y = size.height * height
        drawLine(color, Offset(24.dp.toPx(), y), Offset(size.width - 24.dp.toPx(), y), strokeWidth = width.toPx())
    }
    line(0.18f, FaintLine)
    if (uppercase) line(0.49f, FaintLine) else line(0.38f, FaintLine)
    line(0.80f, GroundLine, width = 3.dp)
    if (hasDescender) line(0.93f, FaintLine)
}

internal fun DrawScope.drawLetterStroke(points: List<StrokePoint>, color: Color, width: Dp, pathEffect: PathEffect? = null) {
    if (points.isEmpty()) return
    val path = Path().apply {
        val start = at(points.first())
        moveTo(start.x, start.y)
        points.drop(1).forEach { at(it).let { p -> lineTo(p.x, p.y) } }
        // Un point seul ne se verrait pas.
        if (points.size == 1) lineTo(start.x + 0.1f, start.y + 0.1f)
    }
    drawPath(path, color, style = Stroke(width.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pathEffect))
}

/** Trait à faire, en pointillés discrets. */
internal fun DrawScope.drawDashedStroke(points: List<StrokePoint>) = drawLetterStroke(
    points,
    TracingDashes,
    width = 3.5.dp,
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 10.dp.toPx())),
)

/** Point orange à suivre, avec une flèche blanche dans le sens du tracé. */
internal fun DrawScope.drawTarget(points: List<StrokePoint>, index: Int, pulse: Float, scale: Float) {
    val center = at(points[index])
    drawCircle(TargetOrange.copy(alpha = 0.2f), radius = 26.dp.toPx() * pulse * scale, center = center)
    drawCircle(TargetOrange, radius = 17.dp.toPx() * scale, center = center)

    val direction = at(points[(index + 2).coerceAtMost(points.lastIndex)]) - center
    if (direction.getDistance() <= 4f || points.size <= 3) {
        drawCircle(Color.White, radius = 5.5.dp.toPx(), center = center)
        return
    }
    rotate(degrees = Math.toDegrees(atan2(direction.y.toDouble(), direction.x.toDouble())).toFloat(), pivot = center) {
        val r = 6.dp.toPx()
        val arrow = Path().apply {
            moveTo(center.x - r * 0.6f, center.y - r)
            lineTo(center.x + r * 0.9f, center.y)
            lineTo(center.x - r * 0.6f, center.y + r)
        }
        drawPath(arrow, Color.White, style = Stroke(3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Main qui montre le geste, du point [index] jusqu'au bout du trait ; [progress] va de 0 à 1. */
internal fun DrawScope.drawGuidingHand(hand: VectorPainter, points: List<StrokePoint>, index: Int, progress: Float) {
    val along = index + (points.lastIndex - index) * progress
    val before = along.toInt().coerceIn(0, points.lastIndex)
    val tip = lerp(at(points[before]), at(points[(before + 1).coerceAtMost(points.lastIndex)]), along - before)
    val side = 72.dp.toPx()
    translate(tip.x - side * HAND_TIP_X, tip.y - side * HAND_TIP_Y) {
        with(hand) {
            scale(1.14f, 1.10f, pivot = Offset(side / 2f, side / 2f)) {
                draw(Size(side, side), colorFilter = ColorFilter.tint(HandHalo))
            }
            draw(Size(side, side), colorFilter = ColorFilter.tint(HandInk))
        }
    }
}

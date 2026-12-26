package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.ivanherboch.klemo.content.StrokeTrack
import kotlin.math.atan2

// Dessins de l'ardoise de tracé. Les points d'un trait vont de 0 à 1 dans chaque sens.

/** Couloir de la lettre, à remplir du doigt. */
internal val TracingLane = Color(0xFFDFE7FB)
private val TracingDashes = Color(0xFF8FA9EC)
private val GroundLine = Color(0xFFC3CBE2)
private val FaintLine = Color(0xFFE6EAF5)
private val TargetOrange = Color(0xFFF07A24)
private const val ARROW_LOOKS_AHEAD = 0.08f

private fun DrawScope.at(point: StrokePoint) = Offset(point.x * size.width, point.y * size.height)

/** Lignes d'écriture scolaires très douces : ciel, médiane et terre. */
internal fun DrawScope.drawWritingLines() {
    writingLine(0.18f, FaintLine)
    writingLine(0.49f, FaintLine)
    writingLine(0.80f, GroundLine, width = 3.dp)
}

/** La réglure d'un cahier : la ligne où l'on écrit, trois interlignes au-dessus pour les boucles, deux en dessous. */
internal fun DrawScope.drawNotebookLines(ground: Float, interline: Float) {
    for (rank in -2..3) {
        val height = ground - rank * interline
        if (rank != 0 && height in 0.05f..0.95f) writingLine(height, FaintLine)
    }
    writingLine(ground, GroundLine, width = 3.dp)
}

private fun DrawScope.writingLine(height: Float, color: Color, width: Dp = 2.dp) {
    val y = size.height * height
    drawLine(color, Offset(24.dp.toPx(), y), Offset(size.width - 24.dp.toPx(), y), strokeWidth = width.toPx())
}

/** Le trait entier. */
internal fun StrokeTrack.path(size: Size): Path = Path().also { it.follow(this, length, size) }

/** Le trait, de son départ jusqu'à [distance]. */
private fun Path.follow(track: StrokeTrack, distance: Float, size: Size) {
    fun Path.goTo(point: StrokePoint) = lineTo(point.x * size.width, point.y * size.height)
    val start = track.points.first()
    moveTo(start.x * size.width, start.y * size.height)
    for (i in 1 until track.passed(distance)) goTo(track.points[i])
    goTo(track.at(distance))
}

/** L'encre d'un trait en cours. [path] ressert d'une image à l'autre. */
internal fun DrawScope.drawInk(path: Path, track: StrokeTrack, distance: Float, color: Color, width: Dp) {
    path.rewind()
    path.follow(track, distance, size)
    drawStroke(path, color, width)
}

internal fun DrawScope.drawStroke(path: Path, color: Color, width: Dp, pathEffect: PathEffect? = null) =
    drawPath(path, color, style = Stroke(width.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pathEffect))

/** Trait à faire, en pointillés discrets. */
internal fun DrawScope.drawDashedStroke(path: Path) = drawStroke(
    path,
    TracingDashes,
    width = 3.5.dp,
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 10.dp.toPx())),
)

/** Point orange à suivre, à [distance] du départ, avec une flèche blanche dans le sens du tracé. */
internal fun DrawScope.drawTarget(track: StrokeTrack, distance: Float, pulse: Float, scale: Float) {
    val center = at(track.at(distance))
    drawCircle(TargetOrange.copy(alpha = 0.2f), radius = 26.dp.toPx() * pulse * scale, center = center)
    drawCircle(TargetOrange, radius = 17.dp.toPx() * scale, center = center)
    if (track.isDot) {
        drawCircle(Color.White, radius = 5.5.dp.toPx(), center = center)
        return
    }
    // La flèche regarde un peu plus loin sur le trait : elle tourne doucement dans les courbes.
    val from = distance.coerceIn(0f, (track.length - ARROW_LOOKS_AHEAD).coerceAtLeast(0f))
    val direction = at(track.at(from + ARROW_LOOKS_AHEAD)) - at(track.at(from))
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

/** Main qui montre le geste, à [distance] du départ : la gauche pour un gaucher. */
internal fun DrawScope.drawGuidingHand(hand: VectorPainter, track: StrokeTrack, distance: Float, leftHanded: Boolean) {
    val tip = at(track.at(distance))
    val side = 72.dp.toPx()
    val mirror = if (leftHanded) -1f else 1f
    val middle = Offset(side / 2f, side / 2f)
    translate(tip.x - side * handTipX(leftHanded), tip.y - side * HAND_TIP_Y) {
        with(hand) {
            scale(1.14f * mirror, 1.10f, middle) { draw(Size(side, side), colorFilter = ColorFilter.tint(HandHalo)) }
            scale(mirror, 1f, middle) { draw(Size(side, side), colorFilter = ColorFilter.tint(HandInk)) }
        }
    }
}

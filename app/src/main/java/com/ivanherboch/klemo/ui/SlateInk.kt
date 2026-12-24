package com.ivanherboch.klemo.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.StrokePoint
import com.ivanherboch.klemo.content.extent

/** L'encre de l'ardoise magique, en parts de sa largeur. Seul le dessin la lit : un doigt qui avance ne recompose rien. */
internal class SlateInk {
    private val lines = mutableStateListOf<InkLine>()

    val isEmpty: Boolean get() = lines.isEmpty()
    val strokes: Ink get() = lines.map { it.points.toList() }

    fun start(at: StrokePoint) = InkLine(at).also(lines::add)
    fun remove(line: InkLine) = lines.remove(line)
    fun clear() = lines.clear()

    fun draw(scope: DrawScope, color: Color) = with(scope) {
        withTransform({ scale(size.width, size.width, Offset.Zero) }) { for (line in lines) drawLine(line, color, slatePen(size) / size.width) }
    }

    private fun DrawScope.drawLine(line: InkLine, color: Color, width: Float) {
        // Lire [InkLine.count] fait redessiner à chaque point ajouté.
        if (line.count > 1) drawPath(line.path, color, style = pen(width))
        // La courbe s'arrête à mi-chemin du dernier point : ce bout droit rejoint le doigt.
        drawLine(color, line.end, line.points.last().offset(), strokeWidth = width, cap = StrokeCap.Round)
    }
}

/** Un trait lissé : la courbe passe à mi-chemin entre deux positions du doigt. */
internal class InkLine(first: StrokePoint) {
    val points = mutableListOf(first)
    val path = Path().apply { moveTo(first.x, first.y) }
    var end = first.offset()
        private set
    var count by mutableIntStateOf(1)
        private set

    fun add(point: StrokePoint) {
        val before = points.last().offset()
        points += point
        end = lerp(before, point.offset(), 0.5f)
        path.quadraticTo(before.x, before.y, end.x, end.y)
        count = points.size
    }
}

private fun StrokePoint.offset() = Offset(x, y)

private fun pen(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Épaisseur de la craie : en rapport avec l'ardoise, puis avec la case du prénom. */
private fun DrawScope.slatePen(slate: Size) = maxOf(slate.minDimension * 0.055f, 12.dp.toPx())
private const val BOX_PEN = 0.085f

/** Le même tracé, terminé : prêt à voyager de l'ardoise à sa case. */
internal class InkDrawing(ink: Ink) {
    private val paths = ink.map { points ->
        InkLine(points.first()).also { line -> points.drop(1).forEach(line::add) }.path.apply {
            // Un point posé se voit aussi.
            points.last().let { lineTo(it.x + DOT, it.y) }
        }
    }
    private val extent = ink.extent().coerceAtLeast(0.01f)
    private val middle = ink.flatten().let { all -> Offset((all.minOf { it.x } + all.maxOf { it.x }) / 2, (all.minOf { it.y } + all.maxOf { it.y }) / 2) }

    /** [travel] : 0 là où l'enfant a écrit, sur l'ardoise [slate] ; 1 rangé dans [box]. */
    fun draw(scope: DrawScope, slate: Rect, box: Rect, travel: Float, color: Color) = with(scope) {
        val zoom = lerp(slate.width, box.boxInk() / extent, travel)
        val center = lerp(slate.topLeft + middle * slate.width, box.center, travel)
        val width = lerp(slatePen(slate.size), box.minDimension * BOX_PEN, travel) / zoom
        withTransform({
            translate(center.x - middle.x * zoom, center.y - middle.y * zoom)
            scale(zoom, zoom, Offset.Zero)
        }) { for (path in paths) drawPath(path, color, style = pen(width)) }
    }

    fun drawIn(scope: DrawScope, box: Rect, color: Color) = draw(scope, box, box, travel = 1f, color)

    private fun Rect.boxInk() = minDimension * 0.62f

    private companion object {
        const val DOT = 0.0005f
    }
}

/** Un doigt écrit dès qu'il bouge un peu : une main posée à côté ne laisse pas de trace. */
private val WRITE_SLOP = 3.dp
private const val TAP_MS = 450L

/**
 * Écrire librement, au doigt ou au stylet. Dès que le stylet touche l'ardoise, il est seul à écrire.
 * [onLift] : plus aucun doigt sur l'ardoise.
 */
internal suspend fun PointerInputScope.writeFreely(ink: SlateInk, isOpen: () -> Boolean, onDown: () -> Unit, onLift: () -> Unit) {
    fun onSlate(position: Offset) = StrokePoint(position.x / size.width, position.y / size.width)
    awaitEachGesture {
        val downs = mutableMapOf<PointerId, PointerInputChange>()
        val lines = mutableMapOf<PointerId, InkLine>()
        val first = awaitFirstDown()
        if (!isOpen()) return@awaitEachGesture
        downs[first.id] = first
        onDown()
        do {
            val event = awaitPointerEvent()
            val withPen = event.changes.any { it.type == PointerType.Stylus }
            if (withPen) downs.keys.filter { downs.getValue(it).type != PointerType.Stylus }.forEach { hand -> lines.remove(hand)?.let(ink::remove) }
            for (change in event.changes) {
                val down = downs.getOrPut(change.id) { change }
                if (withPen && change.type != PointerType.Stylus) continue
                val moved = (change.position - down.position).getDistance() > WRITE_SLOP.toPx()
                if (change.pressed && (moved || change.id in lines)) {
                    val line = lines.getOrPut(change.id) { ink.start(onSlate(down.position)) }
                    for (past in change.historical) line.add(onSlate(past.position))
                    line.add(onSlate(change.position))
                    change.consume()
                } else if (!change.pressed && change.previousPressed && change.id !in lines && downs.size == 1 && change.uptimeMillis - down.uptimeMillis < TAP_MS) {
                    ink.start(onSlate(down.position))
                }
            }
        } while (event.changes.any { it.pressed })
        onLift()
    }
}

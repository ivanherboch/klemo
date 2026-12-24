package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Le temps que la dernière bulle s'envole ; ensuite, il n'y en a plus. */
private const val BUBBLES_MS = 15_000

/** La part de ce temps que chaque bulle met à monter, et celle d'un éclat. */
private const val RISE = 0.5f
private const val BURST = 0.02f

/** [x] : sa colonne, en part de la largeur. [radius] en dp. [start] : quand elle part. */
private class Bubble(val x: Float, val radius: Float, val start: Float, val tint: Color)

private val BUBBLES = listOf(0.16f, 0.72f, 0.42f, 0.88f, 0.26f, 0.6f, 0.1f, 0.8f, 0.5f, 0.32f, 0.68f, 0.18f).mapIndexed { i, x ->
    Bubble(x, radius = 24f + 5f * (i * 5 % 4), start = i * (1f - RISE) / 11f, tint = listOf(Color(0xFF8CC6F7), Color(0xFFF8A5CB), Color(0xFFB9A6F3), Color(0xFF74D0C8))[i % 4])
}

/**
 * Douze bulles de savon montent derrière [content], et l'enfant les fait éclater du doigt. Elles sont les mêmes à la fin de chaque séance,
 * ne rapportent rien et ne reviennent pas : un moment pour souffler, pas une raison de recommencer.
 * Les boutons gardent leurs appuis : une bulle ne reçoit que ceux dont personne n'a voulu. Sans animations, pas de bulles.
 */
@Composable
fun BubblePlay(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    if (!rememberAnimationsEnabled()) return Box(modifier, content = content)
    val time = remember { Animatable(0f) }
    val popped = remember { mutableStateMapOf<Int, Float>() }
    val fb = LocalFeedback.current
    LaunchedEffect(Unit) { time.animateTo(1f, tween(BUBBLES_MS, easing = LinearEasing)) }
    Box(
        modifier.pointerInput(Unit) {
            awaitEachGesture {
                val finger = awaitFirstDown().position
                val area = Size(size.width.toFloat(), size.height.toFloat())
                val hit = BUBBLES.indices.firstOrNull { i ->
                    // Un petit doigt vise large.
                    i !in popped && (BUBBLES[i].centerAt(time.value, area, 1.dp.toPx()) - finger).getDistance() < (BUBBLES[i].radius + 12f).dp.toPx()
                }
                if (hit != null) {
                    popped[hit] = time.value
                    fb?.key()
                }
            }
        },
    ) {
        Canvas(Modifier.matchParentSize()) {
            val now = time.value
            if (now >= 1f) return@Canvas
            BUBBLES.forEachIndexed { i, bubble ->
                val burst = popped[i]
                when {
                    burst == null -> bubble(bubble, now)
                    now - burst < BURST -> burst(bubble, burst, (now - burst) / BURST)
                }
            }
        }
        content()
    }
}

/** Elle monte tout droit ou presque, en se balançant, du dessous de l'écran jusqu'au-dessus. */
private fun Bubble.centerAt(now: Float, area: Size, dp: Float): Offset {
    val rise = (now - start) / RISE
    val travel = area.height + radius * dp * 4f
    return Offset(area.width * x + sin(rise * 3f * PI.toFloat() + x * 9f) * 14f * dp, area.height + radius * dp * 2f - rise * travel)
}

private fun DrawScope.bubble(bubble: Bubble, now: Float) {
    if (now < bubble.start || now > bubble.start + RISE) return
    val center = bubble.centerAt(now, size, 1.dp.toPx())
    val r = bubble.radius.dp.toPx()
    drawCircle(Brush.radialGradient(0.55f to Color.White.copy(alpha = 0.25f), 1f to bubble.tint.copy(alpha = 0.75f), center = center, radius = r), r, center)
    drawCircle(Color.White.copy(alpha = 0.9f), r, center, style = Stroke(r * 0.07f))
    val shine = Size(r * 1.3f, r * 1.3f)
    drawArc(Color.White, 195f, 55f, useCenter = false, topLeft = center - Offset(shine.width / 2f, shine.height / 2f), size = shine, style = Stroke(r * 0.15f, cap = StrokeCap.Round))
    drawCircle(Color.White, r * 0.08f, center + Offset(r * 0.42f, r * 0.42f))
}

/** Une couronne de gouttes qui s'écartent. */
private fun DrawScope.burst(bubble: Bubble, at: Float, t: Float) {
    val center = bubble.centerAt(at, size, 1.dp.toPx())
    val r = bubble.radius.dp.toPx()
    for (i in 0 until 9) {
        val angle = 2f * PI.toFloat() * i / 9f
        val away = r * (0.8f + 0.7f * t)
        drawCircle(bubble.tint.copy(alpha = 1f - t), r * 0.14f * (1f - 0.5f * t), center + Offset(cos(angle) * away, sin(angle) * away))
    }
}

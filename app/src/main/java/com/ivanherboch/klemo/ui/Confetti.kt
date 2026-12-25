package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val spin: Float,
    val color: Color,
    val round: Boolean,
)

private val CONFETTI_COLORS = listOf(
    Color(0xFFFFC940),
    Color(0xFFFF9C86),
    Color(0xFF8CC6F7),
    Color(0xFFB9A6F3),
    Color(0xFF3FAE73),
)

/**
 * Pluie de confettis brève et silencieuse, relancée quand [burstKey] change (null = aucune). [from] : d'où elle part, la bonne carte par exemple.
 * Ne reçoit aucun appui et n'apparaît pas si Android supprime les animations.
 */
@Composable
fun ConfettiBurst(
    burstKey: Any?,
    modifier: Modifier = Modifier,
    pieces: Int = 28,
    from: () -> Offset? = { null },
) {
    val animate = rememberAnimationsEnabled()
    if (!animate || burstKey == null) return
    val progress = remember(burstKey) { Animatable(0f) }
    val confetti = remember(burstKey) {
        val rnd = Random(burstKey.hashCode())
        List(pieces) {
            ConfettiPiece(
                angle = (-PI * (0.10 + 0.80 * rnd.nextDouble())).toFloat(),
                speed = 0.55f + 0.75f * rnd.nextFloat(),
                size = 7f + 7f * rnd.nextFloat(),
                spin = 360f * (rnd.nextFloat() * 2f - 1f),
                color = CONFETTI_COLORS[it % CONFETTI_COLORS.size],
                round = it % 3 == 0,
            )
        }
    }
    LaunchedEffect(burstKey) {
        progress.animateTo(1f, tween(1_500, easing = LinearEasing))
    }
    LivelyCanvas(modifier) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@LivelyCanvas
        val reach = size.minDimension * 0.75f
        val source = from() ?: Offset(size.width / 2f, size.height * 0.42f)
        val fade = ((1f - t) / 0.35f).coerceIn(0f, 1f)
        for (p in confetti) {
            // Lancer vers le haut puis chute : trajectoire en cloche.
            val x = source.x + cos(p.angle) * p.speed * reach * t
            val y = source.y + sin(p.angle) * p.speed * reach * t + 1.15f * reach * t * t
            val side = p.size.dp.toPx()
            val center = Offset(x, y)
            if (p.round) {
                drawCircle(p.color.copy(alpha = fade), radius = side / 2f, center = center)
            } else {
                rotate(degrees = p.spin * t, pivot = center) {
                    drawRoundRect(
                        color = p.color.copy(alpha = fade),
                        topLeft = Offset(x - side / 2f, y - side / 3f),
                        size = Size(side, side * 0.66f),
                        cornerRadius = CornerRadius(side * 0.2f),
                    )
                }
            }
        }
    }
}

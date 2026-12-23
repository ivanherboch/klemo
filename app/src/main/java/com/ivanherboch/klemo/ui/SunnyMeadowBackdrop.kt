package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.sin

/**
 * Décor illustré commun à toute la zone enfant (monde de Léo) : ciel dégradé doux, soleil chaleureux,
 * nuages blancs dodus et collines vert printemps. Les animations sont strictement désactivées si le
 * système les coupe (« Supprimer les animations »).
 */
@Composable
fun SunnyMeadowBackdrop(modifier: Modifier = Modifier) {
    val animate = rememberAnimationsEnabled()
    val driftPhase = if (animate) {
        val transition = rememberInfiniteTransition(label = "skyClouds")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "cloudPhase",
        ).value
    } else 0f

    Canvas(modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFFC2EAFF),
                0.42f to Color(0xFFEAF7FF),
                0.68f to Color(0xFFFFFCEB),
                1f to Color(0xFFDFF7D0),
            ),
        )

        val sunCenter = Offset(w * 0.88f, h * 0.08f)
        val sunBaseR = minOf(w, h) * 0.16f
        drawCircle(color = Color(0x44FFF3B0), radius = sunBaseR * 1.45f, center = sunCenter)
        drawCircle(color = Color(0x66FFE57F), radius = sunBaseR * 0.92f, center = sunCenter)
        drawCircle(color = Color(0x88FFE066), radius = sunBaseR * 0.56f, center = sunCenter)

        val shift = sin(driftPhase * 2f * PI.toFloat()) * (w * 0.025f)
        fun drawCloud(cx: Float, cy: Float, scale: Float, alpha: Float = 0.78f) {
            val col = Color.White.copy(alpha = alpha)
            val cw = 68f * scale
            val ch = 22f * scale
            drawRoundRect(
                color = col,
                topLeft = Offset(cx - cw / 2f, cy - ch * 0.35f),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(ch / 2f, ch / 2f),
            )
            drawCircle(color = col, radius = 16f * scale, center = Offset(cx - 18f * scale, cy - 6f * scale))
            drawCircle(color = col, radius = 22f * scale, center = Offset(cx + 2f * scale, cy - 12f * scale))
            drawCircle(color = col, radius = 14f * scale, center = Offset(cx + 22f * scale, cy - 5f * scale))
        }
        val cloudUnit = (minOf(w, h) / 360f).coerceIn(0.8f, 1.8f)
        drawCloud(w * 0.18f + shift, h * 0.16f, 1.05f * cloudUnit, 0.74f)
        drawCloud(w * 0.72f - shift * 0.8f, h * 0.24f, 0.88f * cloudUnit, 0.68f)
        drawCloud(w * 0.44f + shift * 0.5f, h * 0.11f, 0.65f * cloudUnit, 0.56f)

        val backHill = Path().apply {
            moveTo(0f, h * 0.76f)
            quadraticTo(w * 0.28f, h * 0.67f, w * 0.58f, h * 0.74f)
            quadraticTo(w * 0.84f, h * 0.79f, w, h * 0.71f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backHill, color = Color(0xFFC2F2B0))

        val frontHill = Path().apply {
            moveTo(0f, h * 0.82f)
            quadraticTo(w * 0.34f, h * 0.78f, w * 0.66f, h * 0.84f)
            quadraticTo(w * 0.86f, h * 0.88f, w, h * 0.80f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(frontHill, color = Color(0xFF9AE289))

        val flowers = listOf(
            Triple(0.08f, 0.86f, Color(0xFFFFFFFF)),
            Triple(0.22f, 0.92f, Color(0xFFFEF08A)),
            Triple(0.46f, 0.89f, Color(0xFFFFFFFF)),
            Triple(0.74f, 0.91f, Color(0xFFFEF08A)),
            Triple(0.91f, 0.85f, Color(0xFFFFFFFF)),
            Triple(0.32f, 0.78f, Color(0xFFFFFFFF)),
            Triple(0.84f, 0.77f, Color(0xFFFEF08A)),
        )
        val dotR = 3.5f * cloudUnit
        for ((fx, fy, col) in flowers) {
            drawCircle(color = col.copy(alpha = 0.85f), radius = dotR, center = Offset(w * fx, h * fy))
        }
    }
}

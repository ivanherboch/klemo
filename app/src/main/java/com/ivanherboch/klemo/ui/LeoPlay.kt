package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.launch

/** Les tours de Léo, l'un après l'autre, et ce qu'il dit en les faisant. */
enum class LeoTrick(val words: String, internal val durationMs: Int) {
    TICKLE("Hi hi hi, ça chatouille !", 1_100),
    HOP("Youpi ! Je saute !", 1_000),
    TWIRL("Regarde, je tourne !", 1_100),
    PEEK("Coucou, c'est moi !", 1_300),
}

/**
 * Léo est aussi un jouet : à chaque toucher, un autre tour, toujours dans le même ordre pour que l'enfant puisse l'attendre.
 * Rien à gagner. Sans animations, il parle seulement.
 */
@Composable
fun PlayfulLeo(mood: LeoMood, size: Dp, modifier: Modifier = Modifier, onTrick: (LeoTrick) -> Unit = {}) {
    var touches by remember { mutableIntStateOf(0) }
    val trick = LeoTrick.entries[(touches + LeoTrick.entries.size - 1) % LeoTrick.entries.size]
    val time = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val animated = rememberAnimationsEnabled()
    val fb = LocalFeedback.current
    LeoMascot(
        mood = if (time.isRunning) LeoMood.CELEBRATING else mood,
        size = size,
        modifier = modifier.graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, 0.95f)
            if (time.isRunning) perform(trick, time.value)
        },
        showsSuccess = false,
        contentDescription = "Léo le renardeau, touche pour jouer avec lui",
        onClick = {
            // Un tour se termine avant que le suivant commence.
            if (!time.isRunning) {
                val next = LeoTrick.entries[touches % LeoTrick.entries.size]
                touches++
                fb?.key()
                onTrick(next)
                if (animated) scope.launch {
                    time.snapTo(0f)
                    time.animateTo(1f, tween(next.durationMs, easing = LinearEasing))
                }
            }
        },
    )
}

/** Où en est le tour à l'instant [t], de 0 à 1 : il commence et finit toujours debout. */
private fun GraphicsLayerScope.perform(trick: LeoTrick, t: Float) {
    val height = size.height
    when (trick) {
        LeoTrick.TICKLE -> {
            rotationZ = 8f * sin(t * 9f * PI.toFloat()) * (1f - t)
            scaleY = 1f - 0.05f * (1f - t)
        }
        // Deux bonds, le second plus petit ; il s'écrase un peu en touchant le sol.
        LeoTrick.HOP -> {
            val second = t > 0.55f
            val p = if (second) (t - 0.55f) / 0.45f else t / 0.55f
            val up = 4f * p * (1f - p)
            translationY = -height * up * if (second) 0.12f else 0.24f
            val squash = 0.14f * (1f - (up * 4f).coerceAtMost(1f)) * if (t < 0.05f || t > 0.95f) 0f else 1f
            scaleY = 1f - squash
            scaleX = 1f + squash * 0.6f
        }
        LeoTrick.TWIRL -> {
            cameraDistance = 14f
            rotationY = 360f * FastOutSlowInEasing.transform(t)
            translationY = -height * 0.08f * sin(t * PI.toFloat())
        }
        // Il se cache dans l'herbe, puis surgit.
        LeoTrick.PEEK -> {
            val tall = when {
                t < 0.2f -> 1f - 0.5f * (t / 0.2f)
                t < 0.55f -> 0.5f + 0.03f * sin((t - 0.2f) * 40f)
                t < 0.72f -> 0.5f + 0.66f * FastOutSlowInEasing.transform((t - 0.55f) / 0.17f)
                else -> 1.16f - 0.16f * (t - 0.72f) / 0.28f
            }
            scaleY = tall
            scaleX = 1f + (1f - tall) * 0.18f
        }
    }
}

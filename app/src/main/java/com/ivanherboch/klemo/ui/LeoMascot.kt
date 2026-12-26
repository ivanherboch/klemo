package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.voice.LipShape
import com.ivanherboch.klemo.voice.Lips
import com.ivanherboch.klemo.voice.Playing
import kotlin.math.sin

/** Attitude de Léo le renardeau (animations brèves et douces, jamais bloquantes). */
enum class LeoMood {
    IDLE,
    LISTENING,
    SPEAKING,
    CELEBRATING,
}

private const val BLINK_EVERY_MS = 4_200

/** Ce qu'on entend en ce moment. À lire dans un dessin : Léo bouge avec le son sans que l'écran soit recomposé. */
internal val LocalPlaying = staticCompositionLocalOf<State<Playing?>> { mutableStateOf(null) }

/**
 * Mascotte Léo le petit renardeau, cliquable pour réécouter la consigne. Il cligne des yeux, ses lèvres prononcent ce qu'on entend,
 * il lève les bras quand l'enfant réussit. Si Android supprime les animations, il reste immobile, la bouche ouverte tant qu'il parle.
 */
@Composable
fun LeoMascot(
    mood: LeoMood = LeoMood.IDLE,
    size: Dp = 112.dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "Léo le renardeau, touche pour réécouter",
    onClick: (() -> Unit)? = null,
) {
    val time = rememberCalmTime()
    val stage = LocalStage.current
    val playing = LocalPlaying.current
    val mystery = LocalMystery.current

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }
    Box(
        modifier = (if (stage != null) Modifier.onGloballyPositioned { stage.leo = it.boundsInRoot() } else Modifier)
            .then(modifier)
            .size(size)
            .then(clickMod)
            .semantics { if (onClick != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().walks().leoPose(mood)) {
            val now = time?.value
            val cheering = mood == LeoMood.CELEBRATING
            val heard = playing.value
            val at = heard?.elapsedMs ?: 0L
            // Quand l'enfant a réussi, il garde les bras levés, même si le train siffle.
            val performance = heard?.noise?.takeUnless { cheering }?.let { Performance.of(it, mystery, at, still = now == null) }
            drawLeo(
                eyesOpen = now?.let(::eyesAt) ?: 1f,
                mouth = when {
                    performance != null -> performance.mouth
                    now == null -> mouthOf(LipShape.EH).takeIf { mood == LeoMood.SPEAKING }
                    else -> heard?.lips?.mouthAt(at)
                },
                wag = now?.let { if (cheering) -3f + 12f * it.sway(260) else -3f + 7f * it.sway(1_500) } ?: 0f,
                nod = performance?.nod ?: if (now == null) 0f else heard?.lips?.nodAt(at) ?: 0f,
                cheering = cheering,
                performance = performance,
            )
        }
    }
}

/** Léo se redresse et se penche selon son humeur, les pieds au sol. */
@Composable
private fun Modifier.leoPose(mood: LeoMood): Modifier {
    if (!rememberAnimationsEnabled()) return this
    val bouncy = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
    val scale by animateFloatAsState(
        when (mood) {
            LeoMood.CELEBRATING -> 1.08f
            LeoMood.SPEAKING -> 1.04f
            LeoMood.LISTENING -> 1.02f
            LeoMood.IDLE -> 1f
        },
        bouncy,
        label = "leoScale",
    )
    val tilt by animateFloatAsState(
        when (mood) {
            LeoMood.LISTENING -> -5f
            LeoMood.SPEAKING -> 2f
            LeoMood.CELEBRATING -> -4f
            LeoMood.IDLE -> 0f
        },
        bouncy,
        label = "leoTilt",
    )
    return graphicsLayer {
        transformOrigin = TransformOrigin(0.5f, 0.95f)
        scaleX = scale
        scaleY = scale
        rotationZ = tilt
    }
}

/** En parlant, il balance un peu la tête, sans se presser ; il la redresse pour finir. */
private fun Lips.nodAt(ms: Long): Float {
    val calm = (minOf(ms, size * Lips.STEP_MS - ms) / 350f).coerceIn(0f, 1f)
    return calm * (1.5f * sin(ms / 520f) + 0.7f * sin(ms / 231f))
}

/** Il cligne des yeux toutes les [BLINK_EVERY_MS]. */
private fun eyesAt(ms: Long): Float {
    val left = BLINK_EVERY_MS - ms % BLINK_EVERY_MS
    return when {
        left > 240 -> 1f
        left > 130 -> (left - 130) / 110f
        else -> 1f - left / 130f
    }
}

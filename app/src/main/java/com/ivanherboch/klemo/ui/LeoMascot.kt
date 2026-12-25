package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Attitude de Léo le renardeau (animations brèves et douces, jamais bloquantes). */
enum class LeoMood {
    IDLE,
    LISTENING,
    SPEAKING,
    CELEBRATING,
}

private const val BLINK_EVERY_MS = 4_200

/**
 * Mascotte Léo le petit renardeau, cliquable pour réécouter la consigne. Il cligne des yeux, sa bouche s'ouvre quand il
 * parle, il lève les bras quand l'enfant réussit ; immobile si Android supprime les animations.
 */
@Composable
fun LeoMascot(
    mood: LeoMood = LeoMood.IDLE,
    size: Dp = 112.dp,
    modifier: Modifier = Modifier,
    showsSuccess: Boolean = true,
    contentDescription: String = "Léo le renardeau, touche pour réécouter",
    onClick: (() -> Unit)? = null,
) {
    val time = rememberCalmTime()
    val stage = LocalStage.current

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
            drawLeo(
                eyesOpen = now?.let(::eyesAt) ?: 1f,
                mouthOpen = if (mood == LeoMood.SPEAKING) 1f - 0.7f * (now?.sway(170) ?: 0f) else 0f,
                wag = now?.let { if (cheering) -3f + 12f * it.sway(260) else -3f + 7f * it.sway(1_500) } ?: 0f,
                cheering = cheering,
            )
        }
        if (onClick != null && mood == LeoMood.CELEBRATING && showsSuccess) SuccessBadge(Modifier.align(Alignment.TopEnd).padding(2.dp))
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

/** Il cligne des yeux toutes les [BLINK_EVERY_MS]. */
private fun eyesAt(ms: Long): Float {
    val left = BLINK_EVERY_MS - ms % BLINK_EVERY_MS
    return when {
        left > 240 -> 1f
        left > 130 -> (left - 130) / 110f
        else -> 1f - left / 130f
    }
}

/** Une coche verte au coin de Léo : c'est réussi. */
@Composable
private fun SuccessBadge(modifier: Modifier) = Box(modifier.size(30.dp).clip(CircleShape).background(KlemoGreen), contentAlignment = Alignment.Center) {
    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
}

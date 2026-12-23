package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.icons.VolumeUp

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
    contentDescription: String = "Léo le renardeau, touche pour réécouter",
    showSpeakCue: Boolean? = null,
    onClick: (() -> Unit)? = null,
) {
    val life = if (rememberAnimationsEnabled()) rememberInfiniteTransition(label = "leo") else null
    val eyes = life?.let { blinking(it) }
    val mouth = life?.let { talking(it, mood == LeoMood.SPEAKING) }
    val tail = life?.let { wagging(it, quick = mood == LeoMood.CELEBRATING) }
    val speaking = mood == LeoMood.SPEAKING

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
        modifier = modifier
            .size(size)
            .then(clickMod)
            .semantics { if (onClick != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().leoPose(mood)) {
            drawLeo(
                eyesOpen = eyes?.value ?: 1f,
                mouthOpen = if (!speaking) 0f else mouth?.value ?: 1f,
                wag = tail?.value ?: 0f,
                cheering = mood == LeoMood.CELEBRATING,
            )
        }
        if (showSpeakCue ?: (onClick != null)) SpeakCue(mood, Modifier.align(Alignment.TopEnd).padding(2.dp))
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

@Composable
private fun blinking(life: InfiniteTransition): State<Float> = life.animateFloat(
    initialValue = 1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
        keyframes {
            durationMillis = BLINK_EVERY_MS
            1f at BLINK_EVERY_MS - 240
            0f at BLINK_EVERY_MS - 130
        },
    ),
    label = "leoBlink",
)

@Composable
private fun talking(life: InfiniteTransition, speaking: Boolean): State<Float> = life.animateFloat(
    initialValue = 1f,
    targetValue = if (speaking) 0.3f else 1f,
    animationSpec = infiniteRepeatable(tween(170), RepeatMode.Reverse),
    label = "leoMouth",
)

@Composable
private fun wagging(life: InfiniteTransition, quick: Boolean): State<Float> = life.animateFloat(
    initialValue = -3f,
    targetValue = if (quick) 9f else 4f,
    animationSpec = infiniteRepeatable(tween(if (quick) 260 else 1_500), RepeatMode.Reverse),
    label = "leoTail",
)

/** Pastille au coin de Léo : haut-parleur (« touche-moi pour réécouter »), ou coche verte quand c'est réussi. */
@Composable
private fun SpeakCue(mood: LeoMood, modifier: Modifier) {
    val success = mood == LeoMood.CELEBRATING
    Box(
        modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (success) KlemoGreen else KlemoBlue),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (success) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}

package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.ui.icons.VolumeUp

/** Attitude de Léo le renardeau (animations brèves et douces, jamais bloquantes). */
enum class LeoMood {
    IDLE,
    LISTENING,
    SPEAKING,
    CELEBRATING,
}

/** Mascotte Léo le petit renardeau, cliquable pour réécouter la consigne, avec pastille sonore explicite. */
@Composable
fun LeoMascot(
    mood: LeoMood = LeoMood.IDLE,
    size: Dp = 112.dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "Léo le renardeau, touche pour réécouter",
    showSpeakCue: Boolean? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalKlemo.current
    val animate = rememberAnimationsEnabled()
    val displayCue = showSpeakCue ?: (onClick != null)

    val targetScale = when (mood) {
        LeoMood.CELEBRATING -> 1.08f
        LeoMood.SPEAKING -> 1.06f
        LeoMood.LISTENING -> 1.02f
        LeoMood.IDLE -> 1f
    }
    val targetRot = when (mood) {
        LeoMood.LISTENING -> -5f
        LeoMood.SPEAKING -> 3f
        LeoMood.CELEBRATING -> -4f
        LeoMood.IDLE -> 0f
    }
    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "leoScale",
    )
    val animRot by animateFloatAsState(
        targetValue = targetRot,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "leoRot",
    )
    val badgePulse = if (animate && mood == LeoMood.SPEAKING) {
        val transition = rememberInfiniteTransition(label = "leoSpeakPulse")
        transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
            label = "leoBadgeScale",
        ).value
    } else 1.0f

    val scale = if (animate) animScale else 1f
    val rot = if (animate) animRot else 0f
    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
    } else Modifier

    Box(
        modifier = modifier
            .size(size)
            .then(clickMod)
            .semantics { if (onClick != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.leo_mascot),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = rot
                },
        )
        if (displayCue) {
            val isCelebrating = mood == LeoMood.CELEBRATING
            val isSpeaking = mood == LeoMood.SPEAKING
            val badgeBg = when {
                isCelebrating -> c.green
                isSpeaking -> c.blue
                else -> c.surface
            }
            val badgeBorder = when {
                isCelebrating || isSpeaking -> Color.White
                else -> c.blue
            }
            val badgeTint = when {
                isCelebrating || isSpeaking -> Color.White
                else -> c.blue
            }
            val badgeIcon = if (isCelebrating) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.VolumeUp
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(28.dp)
                    .graphicsLayer {
                        scaleX = badgePulse
                        scaleY = badgePulse
                    }
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(2.dp, badgeBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    badgeIcon,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

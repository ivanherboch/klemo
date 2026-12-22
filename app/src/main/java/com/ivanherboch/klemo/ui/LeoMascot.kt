package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.R

/** Attitude de Léo le renardeau (animations brèves et douces, jamais bloquantes). */
enum class LeoMood {
    IDLE,
    LISTENING,
    SPEAKING,
    CELEBRATING,
}

/** Mascotte Léo le petit renardeau, cliquable pour réécouter la consigne. */
@Composable
fun LeoMascot(
    mood: LeoMood = LeoMood.IDLE,
    size: Dp = 112.dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "Léo le renardeau, touche pour réécouter",
    onClick: (() -> Unit)? = null,
) {
    val animate = rememberAnimationsEnabled()
    val targetScale = when (mood) {
        LeoMood.CELEBRATING -> 1.08f
        LeoMood.SPEAKING -> 1.04f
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

    Image(
        painter = painterResource(R.drawable.leo_mascot),
        contentDescription = if (onClick != null) contentDescription else null,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rot
            }
            .then(clickMod)
            .semantics { if (onClick != null) this.contentDescription = contentDescription },
    )
}

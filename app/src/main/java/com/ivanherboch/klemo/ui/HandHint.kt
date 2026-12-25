package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.icons.TouchApp

/** Encre et liseré de la main qui montre le geste (lisible sur toutes les couleurs). */
internal val HandInk = Color(0xFF232A4D)
internal val HandHalo = Color.White

/** Position du bout de l'index d'une main droite dans l'icône, en fraction de sa taille ; voir [handTipX]. */
private const val HAND_TIP_X = 0.47f
internal const val HAND_TIP_Y = 0.18f

internal fun handTipX(leftHanded: Boolean): Float = if (leftHanded) 1f - HAND_TIP_X else HAND_TIP_X

/**
 * Main qui montre quoi faire, sans un mot : elle tapote sur place, ou glisse de [travel] vers la droite et de [travelDown] vers le bas.
 * C'est une main gauche pour un gaucher. Purement visuelle : elle ne reçoit aucun appui et TalkBack l'ignore.
 * Si Android supprime les animations, elle reste immobile sur la cible.
 */
@Composable
fun HandHint(
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
    travel: Dp = 0.dp,
    travelDown: Dp = 0.dp,
) {
    val animate = rememberAnimationsEnabled()
    val side = if (LocalLeftHanded.current) -1f else 1f
    val slides = travel != 0.dp || travelDown != 0.dp
    // Lu pendant le dessin seulement : la main bouge sans que l'écran soit recomposé à chaque image.
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "handHint")
        if (slides) {
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1_500, easing = LinearEasing), RepeatMode.Restart),
                label = "handSlide",
            )
        } else {
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "handTap",
            )
        }
    } else null

    Box(
        modifier
            .size(size)
            .graphicsLayer {
                val at = phase?.value ?: 0f
                if (slides) {
                    // Glisse, marque un temps à l'arrivée, puis s'efface avant de repartir.
                    val slide = (at / 0.7f).coerceAtMost(1f)
                    translationX = travel.toPx() * slide
                    translationY = travelDown.toPx() * slide
                    alpha = if (at > 0.85f) ((1f - at) / 0.15f).coerceIn(0f, 1f) else 1f
                } else {
                    translationY = -10.dp.toPx() * at
                    val s = 1f + 0.08f * at
                    scaleX = s
                    scaleY = s
                }
            },
    ) {
        // Liseré clair : la même main, un peu plus grande, dessous.
        Icon(
            Icons.Rounded.TouchApp,
            contentDescription = null,
            tint = HandHalo,
            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.16f * side; scaleY = 1.12f },
        )
        Icon(
            Icons.Rounded.TouchApp,
            contentDescription = null,
            tint = HandInk,
            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = side },
        )
    }
}

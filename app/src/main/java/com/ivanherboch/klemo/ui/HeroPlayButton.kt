package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** L'épaisseur du coussin au-dessus de l'herbe, en part de sa taille : elle règle son ombre. */
private const val DEPTH = 0.05f

/** Le temps que la flèche se pose sur l'écran, quand on y arrive. */
private const val ARRIVES_MS = 600

/**
 * La flèche verte de l'accueil, ce que l'enfant touche le plus : un gros coussin en peluche ([PlushArrow]), rond, qui montre de lui-même qu'on peut appuyer dessus.
 * [showHand] : l'enfant hésite, une main la montre.
 */
@Composable
fun HeroPlayButton(size: Dp, onClick: () -> Unit, showHand: Boolean = false) {
    val animations = rememberAnimationsEnabled()
    val arrival = remember { Animatable(if (animations) 0.88f else 1f) }
    LaunchedEffect(Unit) { arrival.animateTo(1f, tween(ARRIVES_MS, easing = EaseOutBack)) }
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    Box(Modifier.size(size)) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = arrival.value
                    scaleY = arrival.value
                }
                .thick(CircleShape, size * DEPTH) { Color.Transparent },
        ) {
            PlushArrow(source, Modifier.fillMaxSize())
            // Rond comme elle, et par-dessus : coupés au bord, ses poils auraient l'air rasés.
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .clickable(interactionSource = source, indication = null, role = Role.Button) {
                        fb?.key()
                        onClick()
                    }
                    .semantics { contentDescription = "Jouer tout de suite avec Léo" },
            )
        }
        if (showHand) {
            val side = if (LocalLeftHanded.current) -1 else 1
            HandHint(Modifier.align(Alignment.BottomCenter).offset(x = size * 0.24f * side, y = 26.dp), size = 72.dp)
        }
    }
}

package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Le temps que la flèche se pose sur l'écran, quand on y arrive. */
private const val ARRIVES_MS = 600

/**
 * La flèche verte de l'accueil, ce que l'enfant touche le plus : un gros pouf en peluche rempli d'eau ([PlushArrow]), qui s'enfonce sous le doigt.
 * Le jeu ne s'ouvre ([onClick]) qu'une fois l'appui vu : sinon l'écran change avant que le pouf ait bougé, et l'enfant ne voit pas ce qu'il a fait.
 * [showHand] : l'enfant hésite, une main la montre.
 */
@Composable
fun HeroPlayButton(size: Dp, onClick: () -> Unit, showHand: Boolean = false) {
    val animations = rememberAnimationsEnabled()
    val arrival = remember { Animatable(if (animations) 0.88f else 1f) }
    LaunchedEffect(Unit) { arrival.animateTo(1f, tween(ARRIVES_MS, easing = EaseOutBack)) }
    val fb = LocalFeedback.current
    val finger = remember { Finger() }
    var tapped by remember { mutableStateOf(false) }
    Box(Modifier.size(size)) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = arrival.value
                    scaleY = arrival.value
                },
        ) {
            PlushArrow(
                finger,
                Modifier.fillMaxSize(),
                tapped,
                onSeen = {
                    tapped = false
                    onClick()
                },
            )
            // Rond comme elle, et par-dessus : coupés au bord, ses poils auraient l'air rasés.
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .follow(finger)
                    .clickable(interactionSource = null, indication = null, role = Role.Button) {
                        // Le pouf vibre lui-même, au moment où il s'enfonce.
                        if (!tapped) fb?.tapSound()
                        tapped = true
                    }
                    .semantics { contentDescription = "Jouer tout de suite avec Léo" },
            )
        }
        if (showHand) {
            val side = if (LocalLeftHanded.current) -1 else 1
            HandHint(Modifier.align(Alignment.BottomCenter).offset(x = size * 0.24f * side, y = 26.dp - size * 0.1f), size = 72.dp)
        }
    }
}

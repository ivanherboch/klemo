package com.ivanherboch.klemo.feature.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.HeroPlayButton
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import kotlin.math.PI
import kotlin.math.sin

private val LeoGroundShadow = Color(0x221F3B57)

/**
 * Scène héros libre : Léo le renardeau directement dans le ciel ou le pré, et son gros bouton vert 3D « Jouer ».
 * [showHand] : une main montre où appuyer quand l'enfant hésite.
 */
@Composable
internal fun HeroStage(
    speaking: Boolean,
    showHand: Boolean,
    onLeoClick: () -> Unit,
    onQuickPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tablet = LocalIsTablet.current
    val playButton: @Composable (Dp, Modifier) -> Unit = { height, m ->
        HeroPlayButton(
            height = height,
            onClick = onQuickPlay,
            contentDescription = "Jouer tout de suite avec Léo",
            modifier = m,
            inviting = true,
            showHand = showHand,
        )
    }
    if (LocalIsTwoPane.current) {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(adaptive(phone = 18.dp, compact = 10.dp, tablet = 18.dp), Alignment.CenterVertically),
        ) {
            FloatingLeo(speaking, adaptive(phone = 184.dp, compact = 112.dp, tablet = 224.dp), onLeoClick)
            playButton(adaptive(phone = 92.dp, compact = 72.dp, tablet = 108.dp), Modifier.fillMaxWidth(0.96f))
        }
    } else {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 28.dp), Alignment.CenterHorizontally),
        ) {
            FloatingLeo(speaking, adaptive(phone = 124.dp, tablet = 152.dp), onLeoClick)
            playButton(adaptive(phone = 96.dp, tablet = 104.dp), if (tablet) Modifier.width(400.dp) else Modifier.weight(1f))
        }
    }
}

/** Léo flotte doucement au-dessus de son ombre. */
@Composable
private fun FloatingLeo(speaking: Boolean, size: Dp, onClick: () -> Unit) {
    val phase = if (rememberAnimationsEnabled()) {
        rememberInfiniteTransition(label = "leoFloat").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 2_400, easing = LinearEasing), RepeatMode.Restart),
            label = "leoBob",
        )
    } else {
        null
    }
    Box(Modifier.size(width = size, height = size + 8.dp), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier
                .padding(bottom = 2.dp)
                .size(width = size * 0.64f, height = 14.dp)
                .clip(CircleShape)
                .background(LeoGroundShadow),
        )
        LeoMascot(
            mood = if (speaking) LeoMood.SPEAKING else LeoMood.IDLE,
            size = size,
            showSpeakCue = false,
            onClick = onClick,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .graphicsLayer { if (phase != null) translationY = sin(phase.value * 2f * PI.toFloat()) * 3.dp.toPx() },
        )
    }
}

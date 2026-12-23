package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.HeroPlayButton
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.adaptive

/**
 * Léo le renardeau et son grand bouton vert « Jouer ».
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
    val leo: @Composable (Dp) -> Unit = { size ->
        LeoMascot(if (speaking) LeoMood.SPEAKING else LeoMood.IDLE, size, showSpeakCue = false, onClick = onLeoClick)
    }
    if (LocalIsTwoPane.current) {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(adaptive(phone = 18.dp, compact = 10.dp, tablet = 18.dp), Alignment.CenterVertically),
        ) {
            leo(adaptive(phone = 184.dp, compact = 112.dp, tablet = 240.dp))
            playButton(adaptive(phone = 92.dp, compact = 72.dp, tablet = 108.dp), Modifier.fillMaxWidth(0.96f))
        }
    } else {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 28.dp), Alignment.CenterHorizontally),
        ) {
            leo(adaptive(phone = 136.dp, tablet = 176.dp))
            playButton(adaptive(phone = 96.dp, tablet = 104.dp), if (tablet) Modifier.width(400.dp) else Modifier.weight(1f))
        }
    }
}

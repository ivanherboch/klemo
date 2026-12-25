package com.ivanherboch.klemo.feature.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.HeroPlayButton
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoVeil
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.forHand

/**
 * « Tu veux arrêter ? » sans un mot écrit : Léo le demande à voix haute, grand bouton vert pour continuer,
 * maison bleue pour sortir. Un doigt posé par mégarde sur « retour » ne fait plus perdre la séance.
 */
@Composable
internal fun LeaveSessionOverlay(
    speaking: Boolean,
    onStay: () -> Unit,
    onLeave: () -> Unit,
    onRepeat: () -> Unit,
) {
    val compact = LocalCompactHeight.current
    Box(
        Modifier
            .fillMaxSize()
            .background(KlemoVeil)
            // Le voile absorbe les appuis à côté des boutons.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(20.dp)
                .widthIn(max = adaptive(phone = 420.dp, tablet = 560.dp))
                .card(elevation = 12.dp, shape = RoundedCornerShape(adaptive(phone = 40.dp, tablet = 52.dp)))
                .padding(if (compact) 14.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 20.dp),
        ) {
            LeoMascot(
                mood = if (speaking) LeoMood.SPEAKING else LeoMood.IDLE,
                size = adaptive(phone = 136.dp, compact = 96.dp, tablet = 176.dp),
                onClick = onRepeat,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = forHand(Arrangement.spacedBy(18.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KlemoPillButton(
                    color = KlemoBlue,
                    onClick = onLeave,
                    modifier = Modifier.weight(0.7f),
                    height = if (compact) 64.dp else 76.dp,
                    icon = Icons.Rounded.Home,
                    iconSize = 40.dp,
                    contentDescription = "Arrêter et revenir au menu",
                )
                HeroPlayButton(
                    height = if (compact) 76.dp else 96.dp,
                    onClick = onStay,
                    modifier = Modifier.weight(1.3f),
                    contentDescription = "Continuer à jouer",
                    inviting = true,
                )
            }
        }
    }
}

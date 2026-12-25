package com.ivanherboch.klemo.feature.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.arrives
import com.ivanherboch.klemo.ui.forHand
import com.ivanherboch.klemo.ui.leoSize

/**
 * Léo et l'activité : côte à côte en paysage, l'activité du côté de la main ; l'un sous l'autre en portrait.
 * [fill] : l'activité prend toute la hauteur restante ; sinon elle garde sa taille naturelle.
 * Le `Modifier` reçu par [content] porte la place qui lui revient, et l'y amène quand le jeu change.
 */
@Composable
internal fun LeoStage(
    mood: LeoMood,
    onLeoClick: () -> Unit,
    modifier: Modifier = Modifier,
    sideGap: Dp = adaptive(phone = 20.dp, tablet = 28.dp),
    fill: Boolean = true,
    content: @Composable (Modifier) -> Unit,
) {
    if (LocalIsTwoPane.current) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = forHand(Arrangement.spacedBy(sideGap))) {
            LeoMascot(mood = mood, size = leoSize(), onClick = onLeoClick)
            content(Modifier.weight(1f).then(if (fill) Modifier.fillMaxHeight() else Modifier).arrives())
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(adaptive(phone = 14.dp, tablet = 24.dp))) {
            LeoMascot(mood = mood, size = leoSize(), onClick = onLeoClick)
            // Léo ne bouge pas d'un jeu à l'autre : ce qui ne prend pas toute la hauteur se place au milieu de ce qui reste.
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                content((if (fill) Modifier.fillMaxSize() else Modifier.fillMaxWidth()).arrives())
            }
        }
    }
}

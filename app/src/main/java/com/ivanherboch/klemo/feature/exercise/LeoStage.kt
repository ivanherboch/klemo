package com.ivanherboch.klemo.feature.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.ivanherboch.klemo.ui.forHand

/**
 * Léo et l'activité : côte à côte en paysage, l'activité du côté de la main ; l'un sous l'autre en portrait.
 * [fill] : l'activité prend toute la hauteur restante ; sinon elle garde sa taille naturelle.
 * Le `Modifier` reçu par [content] porte la place qui lui revient.
 */
@Composable
internal fun LeoStage(
    mood: LeoMood,
    onLeoClick: () -> Unit,
    sideLeo: Dp,
    topLeo: Dp,
    modifier: Modifier = Modifier,
    sideGap: Dp = adaptive(phone = 20.dp, tablet = 28.dp),
    topArrangement: Arrangement.Vertical = Arrangement.spacedBy(adaptive(phone = 14.dp, tablet = 20.dp)),
    fill: Boolean = true,
    content: @Composable (Modifier) -> Unit,
) {
    if (LocalIsTwoPane.current) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = forHand(Arrangement.spacedBy(sideGap))) {
            LeoMascot(mood = mood, size = sideLeo, onClick = onLeoClick)
            content(Modifier.weight(1f).then(if (fill) Modifier.fillMaxHeight() else Modifier))
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = topArrangement) {
            LeoMascot(mood = mood, size = topLeo, onClick = onLeoClick)
            content((if (fill) Modifier.weight(1f) else Modifier).fillMaxWidth())
        }
    }
}

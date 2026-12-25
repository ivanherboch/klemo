package com.ivanherboch.klemo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Cadre commun des écrans enfant : le pays de l'activité ([land]), zones sûres et marges adaptées à l'appareil, sans défilement.
 * [walk] : où en est Léo du chemin de la séance. [distant] : voir [LandBackdrop]. [overlay] se pose par-dessus tout l'écran (confettis, question de Léo).
 */
@Composable
internal fun ChildScreen(
    land: Land,
    gap: Dp,
    modifier: Modifier = Modifier,
    stage: Stage = remember { Stage() },
    walk: Walk? = null,
    distant: Boolean = false,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) = ChildScreen(gap, modifier, backdrop = { LandBackdrop(land, stage, walk, distant) }, horizontalAlignment, overlay) {
    CompositionLocalProvider(LocalStage provides stage, LocalWalk provides walk) { content() }
}

/** Le même cadre devant un autre décor : le paysage de l'accueil, la chambre de Léo. */
@Composable
internal fun ChildScreen(
    gap: Dp,
    modifier: Modifier = Modifier,
    backdrop: @Composable () -> Unit,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().then(modifier)) {
        backdrop()
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = adaptive(phone = 14.dp, tablet = 24.dp), vertical = adaptive(phone = 10.dp, compact = 6.dp, tablet = 14.dp))
                // Les touches du bas ont une épaisseur, qui déborde.
                .padding(bottom = KEY_DEPTH),
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = Arrangement.spacedBy(gap),
            content = content,
        )
        overlay()
    }
}

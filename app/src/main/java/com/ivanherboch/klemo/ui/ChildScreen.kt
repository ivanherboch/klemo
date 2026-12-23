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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Cadre commun des écrans enfant : décor de Léo, zones sûres et marges adaptées à l'appareil, sans défilement.
 * [overlay] se pose par-dessus tout l'écran (confettis, question de Léo).
 */
@Composable
fun ChildScreen(
    gap: Dp,
    modifier: Modifier = Modifier,
    verticalPadding: Dp = adaptive(phone = 10.dp, compact = 6.dp, tablet = 14.dp),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().then(modifier)) {
        SunnyMeadowBackdrop(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = adaptive(phone = 14.dp, tablet = 24.dp), vertical = verticalPadding),
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = Arrangement.spacedBy(gap),
            content = content,
        )
        overlay()
    }
}

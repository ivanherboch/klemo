package com.ivanherboch.klemo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints

/**
 * Compose [content] à sa taille naturelle, puis l'agrandit ou le réduit d'un bloc pour remplir la place disponible (bornée) :
 * sur le plus petit téléphone comme sur une tablette, rien n'est coupé ni renvoyé à la ligne.
 */
@Composable
fun FitInside(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Layout(
    content = { Box { content() } },
    modifier = modifier,
) { measurables, constraints ->
    val block = measurables.single().measure(Constraints())
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val fit = minOf(width / block.width.coerceAtLeast(1).toFloat(), height / block.height.coerceAtLeast(1).toFloat())
    layout(width, height) {
        block.placeWithLayer((width - block.width) / 2, (height - block.height) / 2) {
            scaleX = fit
            scaleY = fit
        }
    }
}

/** Comme [FitInside], pour un dessin qui se range de deux façons : [content] reçoit vrai si la place est plus large que haute. */
@Composable
fun FitEither(modifier: Modifier = Modifier, content: @Composable (wide: Boolean) -> Unit) = BoxWithConstraints(modifier) {
    val wide = maxWidth > maxHeight
    FitInside { content(wide) }
}

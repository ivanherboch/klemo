package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val PillShape = RoundedCornerShape(50)
val CardShape = RoundedCornerShape(KlemoRadius.Card)

/** Taille d'une touche sous le doigt : elle s'écrase un peu, comme une gomme. */
private const val SQUISHED = 0.94f

/** Épaisseur d'une carte que l'on regarde, et d'une touche que l'on enfonce. */
private val CARD_DEPTH = 4.dp
internal val KEY_DEPTH = 7.dp

/**
 * Carte posée sur le fond, aux coins très ronds, épaisse de [depth] : ce qui se touche est plus épais que ce qui se regarde.
 * [ring] entoure la carte pour signaler un état (juste, choisie, en cours) ; sans état, pas de bordure.
 * [elevation] : seulement pour ce qui flotte au-dessus de l'écran.
 */
fun Modifier.card(
    background: Color = Color.White,
    ring: Color? = null,
    ringWidth: Dp = 5.dp,
    elevation: Dp = 0.dp,
    shape: Shape = CardShape,
    depth: Dp = CARD_DEPTH,
): Modifier = shadow(elevation, shape)
    .then(if (elevation == 0.dp && depth > 0.dp) Modifier.thick(shape, depth, edgeOf(ring ?: background)) else Modifier)
    .clip(shape)
    .background(faceOf(background))
    .then(if (ring != null) Modifier.border(ringWidth, ring, shape) else Modifier)

/** Emplacement à remplir : un contour en pointillés, comme sur une feuille à découper. */
fun Modifier.dashedSlot(color: Color, corner: Dp, width: Dp = 4.dp): Modifier = drawBehind {
    val stroke = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2f, stroke / 2f),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(corner.toPx() - stroke / 2f),
        style = Stroke(stroke, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 11.dp.toPx()))),
    )
}

/** La touche s'écrase sous le doigt et reprend sa forme ; immobile si Android supprime les animations. */
@Composable
fun Modifier.squish(source: InteractionSource, enabled: Boolean = true): Modifier {
    val pressed by source.collectIsPressedAsState()
    if (!rememberAnimationsEnabled()) return this
    val scale by animateFloatAsState(
        if (pressed && enabled) SQUISHED else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "squish",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Grande touche de la zone enfant : une pièce épaisse qui s'écrase sous le doigt. [ring] : voir [card]. */
@Composable
fun ToyKey(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    ring: Color? = null,
    shape: Shape = CardShape,
    enabled: Boolean = true,
    rippleColor: Color = LocalKlemo.current.blue,
    contentPadding: Dp = 0.dp,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .squish(source, enabled)
            .card(color, ring, shape = shape, depth = KEY_DEPTH)
            .clickable(
                interactionSource = source,
                indication = ripple(color = rippleColor),
                enabled = enabled,
                role = Role.Button,
            ) {
                fb?.key()
                onClick()
            }
            .semantics { this.contentDescription = contentDescription }
            .padding(contentPadding),
        contentAlignment = contentAlignment,
        content = content,
    )
}

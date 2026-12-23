package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val PillShape = RoundedCornerShape(50)
val CardShape = RoundedCornerShape(KlemoRadius.Card)

/** Carte posée sur le décor : ombre douce, coins ronds, fond uni et bordure franche. */
fun Modifier.card(
    background: Color,
    borderColor: Color,
    borderWidth: Dp = 4.dp,
    elevation: Dp = 5.dp,
    shape: Shape = CardShape,
): Modifier = shadow(elevation, shape).clip(shape).background(background).border(borderWidth, borderColor, shape)

/** Tranche colorée qui dépasse de [depth] sous la face d'une touche-jouet. */
fun Modifier.toyEdge(depth: Dp, shape: Shape, color: Color, elevation: Dp = 0.dp): Modifier =
    padding(top = depth).shadow(elevation, shape).clip(shape).background(color)

/** Enfoncement d'une touche sous le doigt : ressort raide, ou immédiat si Android supprime les animations. */
@Composable
fun rememberSink(pressed: Boolean, depth: Dp): Dp {
    val target = if (pressed) depth else 0.dp
    val animated by animateDpAsState(target, spring(stiffness = Spring.StiffnessHigh), label = "sink")
    return if (rememberAnimationsEnabled()) animated else target
}

/**
 * Touche-jouet : une face claire posée sur une tranche colorée, qui s'enfonce de [depth] sous le doigt.
 * Elle occupe toute la place donnée par [modifier]. Avec une [depth] nulle, la touche est à plat et sans tranche.
 */
@Composable
fun ToyKey(
    contentDescription: String,
    edgeColor: Color,
    border: BorderStroke,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    face: Brush = SolidColor(Color.White),
    shape: Shape = CardShape,
    depth: Dp = 5.dp,
    enabled: Boolean = true,
    rippleColor: Color = LocalKlemo.current.blue,
    contentPadding: Dp = 0.dp,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val sink = rememberSink(pressed && enabled, depth)
    Box(modifier) {
        if (depth > 0.dp) {
            Box(Modifier.fillMaxSize().toyEdge(depth, shape, edgeColor, elevation = if (pressed) 1.dp else 4.dp))
        }
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = depth)
                .offset(y = sink)
                .clip(shape)
                .background(face)
                .border(border, shape)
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
}

package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

private val Glove = Color(0xFFFFC940)
private val GloveEdge = Color(0xFFC98600)

/** Les doigts de la main gauche posée à plat, vue de dessus : du petit doigt à l'index, où chacun commence, sa hauteur et son penchant. Le pouce est à droite. */
private val FINGERS = listOf(Triple(0.26f, 0.26f, -16f), Triple(0.38f, 0.33f, -6f), Triple(0.505f, 0.35f, 2f), Triple(0.625f, 0.31f, 10f))

/** La main gauche de l'enfant, comme il la voit posée sur la table : « la gauche, c'est de ce côté ». */
@Composable
internal fun LeftHand(modifier: Modifier = Modifier) =
    Canvas(modifier.card(shape = CircleShape, depth = KEY_DEPTH / 2).semantics { contentDescription = "Ta main gauche, de ce côté" }) {
        val hand = Path()
        for ((x, tall, lean) in FINGERS) hand.op(hand, finger(x, 0.56f, tall, 0.115f, lean), PathOperation.Union)
        hand.op(hand, finger(0.66f, 0.70f, 0.30f, 0.125f, 52f), PathOperation.Union)
        val side = size.minDimension
        val palm = Path().apply { addRoundRect(RoundRect(Rect(Offset(0.215f, 0.48f) * side, Size(0.465f, 0.33f) * side), CornerRadius(0.15f * side))) }
        hand.op(hand, palm, PathOperation.Union)
        drawPath(hand, Glove)
        drawPath(hand, GloveEdge, style = Stroke(side * 0.028f))
    }

/** Un doigt long de [tall], large de [wide], qui part de ([x], [y]) et penche de [lean] degrés ; en part du côté du dessin. */
private fun DrawScope.finger(x: Float, y: Float, tall: Float, wide: Float, lean: Float): Path {
    val side = size.minDimension
    val foot = Offset(x, y) * side
    val finger = Path().apply { addRoundRect(RoundRect(Rect(Offset(foot.x - wide * side / 2f, foot.y - tall * side), Size(wide * side, (tall + 0.06f) * side)), CornerRadius(wide * side / 2f))) }
    return finger.apply {
        transform(
            Matrix().apply {
                translate(foot.x, foot.y)
                rotateZ(lean)
                translate(-foot.x, -foot.y)
            },
        )
    }
}

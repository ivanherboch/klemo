package com.ivanherboch.klemo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Une touche de réponse est un jouet : un cadre de couleur, épais et bombé, autour d'un fond blanc un peu creusé.
// C'est le cadre qui parle à l'enfant : il change de couleur, s'enfonce quand ce n'est pas le moment et se relève quand c'est à lui.

/** Ce que dit le cadre d'une touche. [raised] : la touche dépasse, on peut la presser ; sinon elle est enfoncée. [veil] : son contenu s'efface d'autant. */
internal enum class Rim(val color: Color, val raised: Boolean = true, val veil: Float = 0f) {
    /** Léo parle encore : la touche attend, enfoncée, mais son contenu se voit bien. */
    WAITING(Color(0xFFD3DEF4), raised = false),

    /** C'est à l'enfant. */
    READY(Color(0xFF86AFF6)),

    /** Léo est en train de la nommer. */
    NAMED(Color(0xFFFF9838)),

    /** La bonne réponse. */
    FOUND(Color(0xFF1E9651)),

    /** Ce n'était pas elle : elle s'efface devant les autres. */
    ASIDE(Color(0xFFDCE4F3), raised = false, veil = 0.55f),

    /** Pas une réponse : l'étiquette du prénom, sur l'accueil. */
    NAME(Color(0xFFFFC233)),
}

/** De combien s'enfonce une touche, en part de son épaisseur. */
private const val SUNK = 0.72f

/** Le cadre [rim] et le fond blanc d'une touche. [check] : la coche pousse dans un coin du cadre, dont elle fait partie. À poser avant ce qui se touche et le contenu. */
@Composable
internal fun Modifier.framed(rim: Rim, corner: Dp = adaptive(phone = KlemoRadius.Card, tablet = 42.dp), width: Dp = rimWidth(), check: Boolean = false): Modifier {
    val still = !rememberAnimationsEnabled()
    fun <T> move(damping: Float): AnimationSpec<T> = if (still) snap() else spring(damping, Spring.StiffnessMediumLow)
    val color = animateColorAsState(rim.color, move(Spring.DampingRatioNoBouncy), label = "rim")
    val veil = animateFloatAsState(rim.veil, move(Spring.DampingRatioNoBouncy), label = "veil")
    val sunk = animateFloatAsState(if (rim.raised) 0f else SUNK, move(Spring.DampingRatioMediumBouncy), label = "sunk")
    val grown = animateFloatAsState(if (check) 1f else 0f, move(Spring.DampingRatioLowBouncy), label = "check")
    val shape = remember(corner) { RoundedCornerShape(corner) }
    val tab = adaptive(phone = 37.dp, compact = 34.dp, tablet = 52.dp)
    return thick(shape, KEY_DEPTH) { color.value.deep(0.34f) }
        .graphicsLayer {
            translationY = sunk.value * KEY_DEPTH.toPx()
            this.shape = shape
            clip = true
        }
        .drawWithCache {
            val line = 2.dp.toPx()
            val inset = width.toPx()
            // Sur une case basse, la coche rapetisse : elle ne touche jamais un mot long.
            val side = minOf(tab.toPx(), size.height * 0.29f)
            val edges = Rect(Offset.Zero, size)
            fun Rect.rounded(radius: Dp) = RoundRect(this, CornerRadius(radius.toPx()))
            // Le cadre se pose par-dessus : les coins d'une photo passent dessous.
            val ring = Path().apply {
                fillType = PathFillType.EvenOdd
                addRoundRect(edges.rounded(corner))
                addRoundRect(edges.deflate(inset).rounded(corner - width))
            }
            // L'ombre que le cadre fait en haut du fond, qu'on dirait creusé.
            val hollow = Path().apply {
                fillType = PathFillType.EvenOdd
                addRoundRect(edges.deflate(inset - line / 2f).rounded(corner - width))
                addRoundRect(edges.deflate(inset).let { Rect(it.left, it.top + line, it.right, it.bottom) }.rounded(corner - width))
            }
            val glow = shape.createOutline(Size(size.width - 2 * line, size.height - 2 * line), layoutDirection, this)
            val light = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.75f), 0.5f to Color.White.copy(alpha = 0f))
            onDrawWithContent {
                val tint = color.value
                val paint = Brush.verticalGradient(listOf(tint.lit(0.12f), tint))
                drawRect(Color.White)
                drawContent()
                if (veil.value > 0f) drawRect(Color.White, alpha = veil.value)
                drawPath(hollow, tint.deep(0.2f), alpha = 0.55f)
                drawPath(ring, paint)
                translate(line, line) { drawOutline(glow, light, style = Stroke(line)) }
                if (grown.value > 0.02f) checkTab(paint, Offset(size.width - inset, inset), side * grown.value, line)
            }
        }
}

/** Épaisseur du cadre d'une carte. */
@Composable
internal fun rimWidth(): Dp = adaptive(phone = 7.dp, compact = 6.dp, tablet = 10.dp)

/** La coche : le coin du cadre s'élargit, à partir de [corner], jusqu'à [side], avec des raccords arrondis. Rien ne flotte ni ne dépasse. */
private fun DrawScope.checkTab(paint: Brush, corner: Offset, side: Float, over: Float) {
    val (x, y) = corner
    val soft = side * 0.24f
    val round = side * 0.52f
    drawPath(
        Path().apply {
            moveTo(x - side - soft, y - over)
            lineTo(x + over, y - over)
            lineTo(x + over, y + side + soft)
            lineTo(x, y + side + soft)
            quadraticTo(x, y + side, x - soft, y + side)
            lineTo(x - side + round, y + side)
            quadraticTo(x - side, y + side, x - side, y + side - round)
            lineTo(x - side, y + soft)
            quadraticTo(x - side, y, x - side - soft, y)
            close()
        },
        paint,
    )
    fun at(u: Float, v: Float) = Offset(x + (u - 1f) * side, y + v * side)
    val mark = Path().apply {
        at(0.27f, 0.47f).let { moveTo(it.x, it.y) }
        at(0.44f, 0.63f).let { lineTo(it.x, it.y) }
        at(0.75f, 0.29f).let { lineTo(it.x, it.y) }
    }
    drawPath(mark, Color.White, style = Stroke(side * 0.115f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Une grande touche de réponse, dans son cadre [rim]. [check] : voir [framed]. */
@Composable
internal fun FramedKey(
    contentDescription: String,
    rim: Rim,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    check: Boolean = false,
    contentPadding: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .squish(source, enabled)
            .framed(rim, check = check)
            .clickable(source, ripple(color = LocalKlemo.current.blue), enabled = enabled, role = Role.Button) {
                fb?.key()
                onClick()
            }
            .semantics { this.contentDescription = contentDescription }
            .padding(rimWidth() + contentPadding),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.rhythm

// Quand Léo n'est pas à l'écran en entier, sa patte montre que c'est lui qui agit : il tape sur le grand tambour, il écrit à la craie. Et le train siffle.

/** Le bout de sa patte, et le bout de sa craie, dans son repère. Le bras est long : son épaule reste hors du cadre. */
private val PAW_TIP = Offset(20f, 28f)
private val CHALK_TIP = Offset(12f, 10f)
private val ELBOW = Offset(170f, 160f)

/**
 * Une patte de Léo, venue du côté de la main de l'enfant. Son bout, ou celui de la craie si elle en tient une ([chalk]), touche [tip].
 * [lifted] : elle est levée, de 0 à 1. [side] : le côté du dessin de Léo en entier, à la même échelle.
 */
internal fun DrawScope.drawPaw(tip: Offset, side: Float, leftHanded: Boolean, chalk: Boolean, lifted: Float = 0f) {
    val unit = side / LEO_SIDE
    val end = if (chalk) CHALK_TIP else PAW_TIP
    withTransform({
        translate(tip.x, tip.y)
        scale(if (leftHanded) -unit else unit, unit, Offset.Zero)
        translate(-end.x, -end.y)
    }) { rotate(12f * lifted, ELBOW) { piece(if (chalk) LeoPiece.CHALK_PAW else LeoPiece.PAW) } }
}

private const val FALL_MS = 90
private const val RISE_MS = 280

/** La patte de Léo sur le grand tambour : [lifted], levée ou non ; [there], arrivée ou repartie. De 0 à 1. */
@Stable
internal class DrumPaw(val lifted: Animatable<Float, AnimationVector1D>, val there: State<Float>)

/** Quand Léo montre, sa patte tape une fois par syllabe. [beat] : le numéro de celle qu'il dit, ou null quand c'est à l'enfant. */
@Composable
internal fun rememberDrumPaw(beat: Int?): DrumPaw {
    val animate = rememberAnimationsEnabled()
    val lifted = remember { Animatable(1f) }
    val there = animateFloatAsState(if (beat == null) 0f else 1f, if (animate) tween(220) else snap(), label = "leoPaw")
    LaunchedEffect(beat, animate) {
        if (beat == null || !animate) {
            lifted.snapTo(if (animate) 1f else 0f)
        } else {
            lifted.animateTo(0f, tween(FALL_MS, easing = FastOutLinearInEasing))
            lifted.animateTo(1f, tween(RISE_MS))
        }
    }
    return remember(there) { DrumPaw(lifted, there) }
}

/** Le grand tambour : sa peau rebondit sous les coups de [paw]. */
@Composable
internal fun LeoDrum(paw: DrumPaw, modifier: Modifier = Modifier) = DrumArt(
    modifier.graphicsLayer {
        transformOrigin = TransformOrigin(0.5f, 1f)
        scaleY = 1f - 0.03f * (1f - paw.lifted.value) * paw.there.value
    },
)

/** La patte elle-même, par-dessus un tambour de la même taille. Elle déborde : elle vient de derrière le bord de l'écran. */
@Composable
internal fun LeoDrumPaw(paw: DrumPaw, modifier: Modifier = Modifier) {
    val leftHanded = LocalLeftHanded.current
    LivelyCanvas(modifier) {
        val there = paw.there.value
        if (there == 0f) return@LivelyCanvas
        // Le tambour garde ses proportions au milieu de sa place, voir `Render`.
        val wide = minOf(size.width, size.height * DRUM_RATIO)
        val toHand = if (leftHanded) -1f else 1f
        val away = (1f - there) * 1.3f * wide
        val skin = Offset(size.width / 2f + toHand * (wide * 0.04f + away), size.height / 2f - wide / DRUM_RATIO * 0.19f + away)
        drawPaw(skin, side = wide * 1.35f, leftHanded, chalk = false, lifted = paw.lifted.value)
    }
}

private const val DRUM_RATIO = 7f / 6f

/** La vapeur d'une locomotive dont la cheminée s'ouvre en ([x], [y]), en parts de la largeur : une bouffée à chaque coup de sifflet. */
@Composable
internal fun TrainSteam(x: Float, y: Float, modifier: Modifier = Modifier) {
    val playing = LocalPlaying.current
    val time = rememberCalmTime()
    LivelyCanvas(modifier) {
        val heard = playing.value?.takeIf { it.noise == Noise.TRAIN } ?: return@LivelyCanvas
        val ms = if (time?.value == null) STILL_STEAM_MS else heard.elapsedMs
        val side = size.width
        for (beat in Noise.TRAIN.rhythm.beats) {
            val age = (ms - beat) / PUFF_MS
            if (age <= 0f || age >= 1f) continue
            val center = Offset(x - 0.10f * age * age, y - 0.21f * age) * side
            val radius = (0.02f + 0.045f * age) * side
            val alpha = (1.5f * (1f - age)).coerceAtMost(1f)
            for ((dx, dy, part) in PUFF) drawCircle(Steam, radius * part, center + Offset(dx, dy) * radius, alpha)
        }
    }
}

private const val PUFF_MS = 1_100f
private const val STILL_STEAM_MS = 900L
private val Steam = Color(0xFFFDFEFF)

/** Trois boules serrées font une bouffée. */
private val PUFF = listOf(Triple(0f, 0f, 1f), Triple(-0.85f, 0.35f, 0.7f), Triple(0.8f, 0.3f, 0.65f))

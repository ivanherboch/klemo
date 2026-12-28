package com.ivanherboch.klemo.ui

import android.graphics.Paint
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import com.ivanherboch.klemo.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.delay

/** La flèche en peluche, telle qu'elle est à l'instant [ms] de l'appui. */
internal class PlushFrame(val ms: Int, @DrawableRes val res: Int)

/** Au repos, puis pendant l'appui : les poils se couchent, fouettent et se calment. Rendues par `scripts/dessins/fleche.py`, d'où viennent leurs instants. */
internal val PLUSH_FRAMES = listOf(
    PlushFrame(0, R.drawable.plush_00),
    PlushFrame(60, R.drawable.plush_01),
    PlushFrame(120, R.drawable.plush_02),
    PlushFrame(180, R.drawable.plush_03),
    PlushFrame(250, R.drawable.plush_04),
    PlushFrame(340, R.drawable.plush_05),
    PlushFrame(375, R.drawable.plush_06),
    PlushFrame(410, R.drawable.plush_07),
    PlushFrame(450, R.drawable.plush_08),
    PlushFrame(510, R.drawable.plush_09),
    PlushFrame(580, R.drawable.plush_10),
    PlushFrame(660, R.drawable.plush_11),
    PlushFrame(760, R.drawable.plush_12),
)

/** L'appui : elle descend, reste au fond tant que le doigt est posé, puis remonte comme un ressort. */
private const val DOWN_MS = 200f
internal const val PLUSH_HELD_MS = 330f
internal const val PLUSH_END_MS = 1_000f
private const val SPRING = 6.0 * PI
private const val DAMPING = 0.40

/** Entre deux appuis qu'elle fait toute seule. */
internal const val PLUSH_REST_MS = 2_000L

/** La peluche déborde de sa place, le bout des poils surtout ; en entrant, elle se serre un peu. */
private const val FULL = 1.094f
private const val SHRINKS = 0.045f

/** Lit d'avance, hors du fil de l'écran, toutes ses images. */
internal fun preparePlush() {
    for (frame in PLUSH_FRAMES) Renders[frame.res]
}

private fun smooth(t: Float): Float = t.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

/** De combien elle est enfoncée à l'instant [ms] de l'appui : 0 au repos, 1 au fond, un peu moins que 0 quand elle rebondit. Le même ressort que dans ses images. */
internal fun plushDepth(ms: Float): Float {
    if (ms < PLUSH_HELD_MS) return smooth(ms / DOWN_MS)
    val s = (ms - PLUSH_HELD_MS) / 1_000.0
    val free = SPRING * sqrt(1.0 - DAMPING * DAMPING)
    val back = exp(-DAMPING * SPRING * s) * (cos(free * s) + DAMPING * SPRING / free * sin(free * s))
    return back.toFloat() * (1f - smooth((ms - 750f) / (PLUSH_END_MS - 750f)))
}

/**
 * Le pelage sous une brise légère. L'image est posée sur un filet dont chaque nœud est une touffe : le vent passe en vague, de gauche à droite, chaque touffe le suit à
 * sa façon et brille un peu plus quand elle se tourne vers la lumière. Une image toujours nette, là où un fondu entre deux pelages les brouillerait.
 */
private class PlushFur {
    private val temper = tempers()
    private val points = FloatArray(NODES * 2)
    private val shine = IntArray(NODES)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)

    /** Le caractère de chaque touffe, de -1 à 1, proche de celui de ses voisines : chacune pour soi, le bord du coussin serait bosselé. */
    private fun tempers(): FloatArray {
        val random = Random(3)
        val alone = FloatArray(NODES) { random.nextFloat() * 2f - 1f }
        return FloatArray(NODES) { node ->
            val near = (-1..1).flatMap { row -> (-1..1).map { node + row * (TUFTS + 1) + it } }.filter { it in alone.indices }
            near.sumOf { alone[it].toDouble() }.toFloat() / near.size * 1.8f
        }
    }

    /** Penche chaque touffe comme elle l'est à l'instant [ms], pour une image de [side] pixels de côté. */
    fun blow(ms: Long, side: Float) {
        val t = ms / 1_000.0
        val phase = 2 * PI * t / BREATH_S
        for (row in 0..TUFTS) for (column in 0..TUFTS) {
            val node = row * (TUFTS + 1) + column
            val x = column / TUFTS.toFloat()
            val y = row / TUFTS.toFloat()
            val across = 2.0 * x - 1.0
            val temper = temper[node]
            val gust = sin(phase - 2.6 * across - 1.2 * (2.0 * y - 1.0) + 0.7 * temper) * (0.62 + 0.38 * sin(2 * PI * t / GUST_S + 1.7 * across))
            val flutter = 0.16 * sin(3.3 * phase + 3.0 * temper - 5.0 * across)
            val lean = (gust + flutter).toFloat()
            points[2 * node] = (x + SWAY * lean) * side
            points[2 * node + 1] = (y + SWAY * 0.22f * lean) * side
            val light = (255 * (0.945f + 0.05f * lean)).roundToInt().coerceAtMost(255)
            shine[node] = (0xFF shl 24) or (light shl 16) or (light shl 8) or light
        }
    }

    /** La peluche à l'instant [push] de l'appui : l'image d'avant, et celle d'après qui apparaît par-dessus. */
    fun DrawScope.frames(push: Float) {
        val before = PLUSH_FRAMES.indexOfLast { it.ms <= push }
        // Après la dernière image, elle revient à la première.
        val next = PLUSH_FRAMES.getOrNull(before + 1)
        val from = PLUSH_FRAMES[before].ms
        val share = (push - from) / ((next?.ms?.toFloat() ?: PLUSH_END_MS) - from)
        frame(PLUSH_FRAMES[before], 1f)
        if (share > 0f) frame(next ?: PLUSH_FRAMES.first(), share)
    }

    private fun DrawScope.frame(frame: PlushFrame, alpha: Float) = drawIntoCanvas {
        paint.alpha = (255 * alpha).roundToInt().coerceIn(0, 255)
        it.nativeCanvas.drawBitmapMesh(Renders[frame.res].asAndroidBitmap(), TUFTS, TUFTS, points, 0, shine, 0, paint)
    }

    private companion object {
        /** Les touffes d'un bord à l'autre : assez petites pour ne pas bouger d'un bloc. */
        const val TUFTS = 44
        const val NODES = (TUFTS + 1) * (TUFTS + 1)

        /** De combien une touffe se penche, en part du côté de l'image. */
        const val SWAY = 0.0125f

        /** Une vague de brise, et le temps qu'elle met à forcir puis à retomber. */
        const val BREATH_S = 3.2
        const val GUST_S = 7.1
    }
}

/**
 * La flèche verte en peluche : ses poils ondulent sous la brise et, toutes les trois secondes, elle s'enfonce toute seule puis remonte, pour montrer le geste.
 * Sous le doigt ([source]), elle s'enfonce de la même façon et reste au fond tant qu'il est posé. Sans animations, elle ne bouge que sous le doigt, d'un coup.
 */
@Composable
internal fun PlushArrow(source: InteractionSource, modifier: Modifier = Modifier) {
    val animations = rememberAnimationsEnabled()
    val pressed by source.collectIsPressedAsState()
    val push = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(pressed, animations) {
        if (!animations) {
            push.floatValue = if (pressed) PLUSH_HELD_MS else 0f
            return@LaunchedEffect
        }
        if (pressed) {
            push.sinkFromHere()
            push.play(PLUSH_HELD_MS)
            return@LaunchedEffect
        }
        while (true) {
            if (push.floatValue > 0f) push.play(PLUSH_END_MS)
            push.floatValue = 0f
            delay(PLUSH_REST_MS)
            push.play(PLUSH_END_MS)
        }
    }
    val time = rememberCalmTime()
    val fur = remember { PlushFur() }
    LivelyCanvas(modifier) {
        val at = push.floatValue
        val side = size.minDimension * FULL
        fur.blow(time?.value ?: 0L, side)
        scale(1f - SHRINKS * plushDepth(at)) { translate((size.width - side) / 2f, (size.height - side) / 2f) { with(fur) { frames(at) } } }
    }
}

/** Le doigt la reprend en pleine remontée : elle redescend de là où elle est, sans sauter. */
private fun MutableFloatState.sinkFromHere() {
    if (floatValue <= PLUSH_HELD_MS) return
    val depth = plushDepth(floatValue)
    floatValue = (0..DOWN_MS.toInt() step 5).first { plushDepth(it.toFloat()) >= depth }.toFloat()
}

/** Fait avancer l'appui jusqu'à l'instant [end], au rythme de l'écran. */
private suspend fun MutableFloatState.play(end: Float) {
    val from = floatValue
    val start = withInfiniteAnimationFrameMillis { it }
    while (floatValue < end) floatValue = withInfiniteAnimationFrameMillis { (from + it - start).coerceAtMost(end) }
}

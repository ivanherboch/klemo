package com.ivanherboch.klemo.ui

import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import com.ivanherboch.klemo.R
import java.io.DataInputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** Le pouf en peluche au fil de son appui : au repos, qui se gonfle, s'écrase, reste au fond, remonte et se calme. Rendu par `scripts/dessins/fleche.py`. */
internal val PLUSH_FRAMES = listOf(
    R.drawable.plush_00,
    R.drawable.plush_01,
    R.drawable.plush_02,
    R.drawable.plush_03,
    R.drawable.plush_04,
    R.drawable.plush_05,
    R.drawable.plush_06,
    R.drawable.plush_07,
    R.drawable.plush_08,
    R.drawable.plush_09,
)

/** Au repos, tous ses poils penchés d'un côté, puis de l'autre. */
internal val PLUSH_WINDS = listOf(R.drawable.plush_10, R.drawable.plush_11)

/** Entre deux appuis qu'il fait tout seul. */
internal const val PLUSH_REST_MS = 1_900L

/** Le cadre des images autour du pouf, en part de sa place : il laisse de quoi s'élargir, et l'ombre. */
private const val FULL = 1.25f

/** Sans animations, le temps que le pouf enfoncé reste sous les yeux de l'enfant avant que le jeu s'ouvre. */
private const val STILL_MS = 350L

/** Le temps que la brise se taise quand le pouf bouge, puis revienne. */
private const val HUSH_MS = 220

/**
 * Le mouvement du pouf, calculé avec ses images (`res/raw/plush_motion.bin`) : de combien il est écrasé à chaque instant, et où glisse chaque point d'une image pour
 * rejoindre la suivante. Les deux se superposent alors poil sur poil, et le passage de l'une à l'autre ne se voit pas.
 */
internal class PlushMotion(input: DataInputStream) {
    /** Les cases du filet tendu sur chaque image. */
    val mesh = input.readShort().toInt()
    private val count = input.readShort().toInt()

    /** Jusqu'où aller quand le doigt reste posé, puis la fin de l'appui. */
    val heldMs = input.readShort().toFloat()
    val endMs = input.readShort().toFloat()

    /** L'instant de chaque image. */
    val moments = List(count) { input.readShort().toInt() }
    private val depths = FloatArray(endMs.toInt() / 10 + 1) { input.readShort() / 10_000f }
    private val slides = Array(count * 2 + PLUSH_WINDS.size) { FloatArray((mesh + 1) * (mesh + 1) * 2) { input.readShort() / 30_000f } }

    /** Quand le pouf rebondit au plus haut : on l'a vu s'écraser puis remonter, le jeu peut s'ouvrir sans faire attendre. */
    val seenMs = moments.filter { it > heldMs }.minBy { depth(it.toFloat()) }.toFloat()

    /** Vers où glisse chaque nœud de l'image [frame] pour rejoindre la suivante, ou celle d'avant. */
    fun toNext(frame: Int): FloatArray = slides[2 * frame]
    fun toPrevious(frame: Int): FloatArray = slides[2 * frame + 1]

    /** Vers où le vent couche chaque nœud de l'image du repos, pour rejoindre celle de [PLUSH_WINDS] de rang [wind]. */
    fun toWind(wind: Int): FloatArray = slides[2 * count + wind]

    /** De combien le pouf est écrasé à l'instant [ms] : 1 au fond, 0 au repos, moins que 0 quand il s'étire. */
    fun depth(ms: Float): Float {
        val at = (ms / 10f).coerceIn(0f, depths.lastIndex.toFloat())
        val before = at.toInt()
        val after = (before + 1).coerceAtMost(depths.lastIndex)
        return depths[before] + (depths[after] - depths[before]) * (at - before)
    }

    /** L'instant où il redescend et passe par l'écrasement [depth] : là que commence l'appui du doigt, sans prendre son élan. */
    fun sinkingAt(depth: Float): Float {
        val lowest = moments[1]
        return (lowest..heldMs.toInt() step 2).firstOrNull { depth(it.toFloat()) >= depth }?.toFloat() ?: heldMs
    }

    /** Où il en est entre l'image [frame] et la suivante, de 0 à 1 : à la mesure du chemin qu'il a fait, et non du temps passé. */
    fun share(frame: Int, ms: Float): Float {
        val from = moments[frame].toFloat()
        val to = moments.getOrNull(frame + 1)?.toFloat() ?: endMs
        val time = ((ms - from) / (to - from)).coerceIn(0f, 1f)
        val way = depth(to) - depth(from)
        return if (abs(way) < 0.15f) time * time * (3f - 2f * time) else ((depth(ms) - depth(from)) / way).coerceIn(0f, 1f)
    }
}

internal val plushMotion: PlushMotion by lazy { DataInputStream(Renders.raw(R.raw.plush_motion).buffered()).use(::PlushMotion) }

/** Lit d'avance, hors du fil de l'écran, toutes ses images et leur mouvement. */
internal fun preparePlush() {
    plushMotion
    for (frame in PLUSH_FRAMES + PLUSH_WINDS) Renders[frame]
}

/** Le passage d'une image à l'autre, serré autour du milieu : tant que les deux se mêlent, le pelage est flou. */
private fun swiftly(share: Float): Float = ((share - 0.25f) / 0.5f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

/** Dessine le pouf : chaque image est posée sur un filet, que le mouvement déforme. */
private class PlushPainter(private val motion: PlushMotion) {
    private val row = motion.mesh + 1
    private val points = FloatArray(row * row * 2)

    /** Ce qu'on voit de l'image à chaque nœud du filet. Le réglage du pinceau, lui, ne compte pas quand on dessine sur un filet. */
    private val veil = IntArray(row * row)
    private val leans = FloatArray(row * row)
    private val temper = Random(3).let { random -> FloatArray(row * row) { random.nextFloat() * 2f - 1f } }
    private val over = Paint(Paint.FILTER_BITMAP_FLAG)
    private val added = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) }

    /** Le pouf à l'instant [push] de son appui, ou au repos sous une brise de force [breeze] à l'instant [ms]. */
    fun DrawScope.plush(push: Float, breeze: Float, ms: Long, side: Float) = if (push > 0f && push < motion.endMs) pressed(push, side) else furInTheWind(breeze, ms, side)

    /**
     * Entre deux images de l'appui : celle d'avant s'en va pendant que celle d'après arrive. Elles s'additionnent sur un calque à part, chacune pour sa part, et les
     * deux parts font toujours un tout : l'une par-dessus l'autre, leur ombre foncerait à chaque passage.
     */
    private fun DrawScope.pressed(push: Float, side: Float) = drawIntoCanvas { canvas ->
        val before = motion.moments.indexOfLast { it <= push }
        val next = (before + 1) % motion.moments.size
        val share = motion.share(before, push)
        val shown = (255 * swiftly(share)).roundToInt()
        val layer = canvas.nativeCanvas.saveLayer(0f, 0f, side, side, null)
        slide(side) { node -> motion.toNext(before)[node] * share }
        veil.fill(seen(255 - shown))
        frame(PLUSH_FRAMES[before], added)
        slide(side) { node -> motion.toPrevious(next)[node] * (1f - share) }
        veil.fill(seen(shown))
        frame(PLUSH_FRAMES[next], added)
        canvas.nativeCanvas.restoreToCount(layer)
    }

    /**
     * La brise passe en vagues de gauche à droite et chaque touffe se penche à son tour. Elle glisse sans arrêt ; à mi-chemin, l'image où les poils sont vraiment
     * penchés, avec leur vrai reflet, vient la couvrir. Jamais toutes ensemble : à chaque instant, presque tout le pelage est net.
     */
    private fun DrawScope.furInTheWind(breeze: Float, ms: Long, side: Float) {
        blow(ms, breeze)
        veil.fill(seen(255))
        slide(side) { node -> bend(node) }
        frame(PLUSH_FRAMES.first(), over)
        if (breeze <= 0f) return
        for ((wind, image) in PLUSH_WINDS.withIndex()) {
            for (node in veil.indices) veil[node] = seen(if (windOver(node) == wind) (255 * bent(node)).roundToInt() else 0)
            // Déjà penchée dans cette image, la touffe revient d'autant qu'il lui manque.
            slide(side) { node -> bend(node) - motion.toWind(wind)[node] }
            frame(image, over)
        }
    }

    /** Le vent sous lequel plie la touffe [node], et de combien elle glisse, en largeur puis en hauteur. */
    private fun windOver(node: Int): Int = if (leans[node] < 0f) 0 else 1
    private fun bend(node: Int): Float = motion.toWind(windOver(node / 2))[node] * abs(leans[node / 2])

    /** Si la touffe [node] montre ses poils penchés : 0 non, 1 oui. Chacune a son propre seuil. */
    private fun bent(node: Int): Float = swiftly(abs(leans[node]) + 0.12f * temper[node])

    /** De combien chaque touffe est penchée à l'instant [ms], de -1 à 1. */
    private fun blow(ms: Long, breeze: Float) {
        if (breeze <= 0f) return leans.fill(0f)
        val t = ms / 1_000.0
        for (y in 0 until row) for (x in 0 until row) {
            val node = y * row + x
            val across = 2.0 * x / motion.mesh - 1.0
            val down = 2.0 * y / motion.mesh - 1.0
            val gust = sin(2 * PI * t / BREATH_S - 3.4 * across - 1.4 * down + 0.5 * temper[node])
            val swell = 0.80 + 0.20 * sin(2 * PI * t / GUST_S - 1.5 * across)
            val flutter = 0.18 * sin(2 * PI * t / FLUTTER_S - 7.0 * across + 2.0 * down + 1.5 * temper[node])
            leans[node] = (breeze * (gust * swell + flutter)).toFloat().coerceIn(-1f, 1f)
        }
    }

    private inline fun slide(side: Float, by: (Int) -> Float) {
        for (y in 0 until row) for (x in 0 until row) {
            val node = 2 * (y * row + x)
            points[node] = (x / motion.mesh.toFloat() + by(node)) * side
            points[node + 1] = (y / motion.mesh.toFloat() + by(node + 1)) * side
        }
    }

    /** Un nœud dont on voit [part] sur 255. */
    private fun seen(part: Int): Int = (part shl 24) or 0xFFFFFF

    private fun DrawScope.frame(@DrawableRes image: Int, paint: Paint) = drawIntoCanvas {
        it.nativeCanvas.drawBitmapMesh(Renders[image].asAndroidBitmap(), motion.mesh, motion.mesh, points, 0, veil, 0, paint)
    }

    private companion object {
        /** Une vague de brise, le temps qu'elle met à forcir puis à retomber, et un frisson plus vif. */
        const val BREATH_S = 2.8
        const val GUST_S = 7.3
        const val FLUTTER_S = 1.1
    }
}

/**
 * La flèche verte, sur son pouf en peluche. Ses poils ondulent sous la brise et, toutes les trois secondes, le pouf s'écrase tout seul puis remonte, pour montrer le
 * geste. Sous le doigt ([source]), il s'écrase de la même façon et reste au fond tant qu'il est posé. Sans animations, il ne bouge que sous le doigt, d'un coup.
 *
 * [tapped] : l'enfant a appuyé. Même d'une touche très brève, le pouf va jusqu'au fond et remonte, puis appelle [onSeen].
 */
@Composable
internal fun PlushArrow(source: InteractionSource, modifier: Modifier = Modifier, tapped: Boolean = false, onSeen: () -> Unit = {}) {
    val animations = rememberAnimationsEnabled()
    val touched by source.collectIsPressedAsState()
    // Une fois l'appui compté, d'autres touches ne le font pas recommencer : le jeu n'arriverait jamais.
    val held = touched && !tapped
    val seen by rememberUpdatedState(onSeen)
    val motion = plushMotion
    val push = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(held, tapped, animations) {
        if (!animations) {
            push.floatValue = if (held || tapped) motion.heldMs else 0f
            if (tapped) {
                delay(STILL_MS)
                seen()
            }
            return@LaunchedEffect
        }
        if (held || tapped) {
            // Il redescend de là où il est, sans sauter.
            if (push.floatValue !in motion.moments[1].toFloat()..motion.heldMs) push.floatValue = motion.sinkingAt(motion.depth(push.floatValue))
            push.play(motion.heldMs) { withFrameMillis(it) }
            if (tapped) {
                push.play(motion.seenMs) { withFrameMillis(it) }
                seen()
            }
            return@LaunchedEffect
        }
        while (true) {
            if (push.floatValue > 0f) push.play(motion.endMs) { withInfiniteAnimationFrameMillis(it) }
            push.floatValue = 0f
            delay(PLUSH_REST_MS)
            push.play(motion.endMs) { withInfiniteAnimationFrameMillis(it) }
        }
    }
    val breeze = remember { Animatable(if (animations) 1f else 0f) }
    LaunchedEffect(animations) {
        if (animations) snapshotFlow { push.floatValue > 0f }.collectLatest { moving -> breeze.animateTo(if (moving) 0f else 1f, tween(HUSH_MS)) } else breeze.snapTo(0f)
    }
    val time = rememberCalmTime()
    val painter = remember(motion) { PlushPainter(motion) }
    LivelyCanvas(modifier) {
        val side = size.minDimension * FULL
        translate((size.width - side) / 2f, (size.height - side) / 2f) {
            with(painter) { plush(push.floatValue, breeze.value, time?.value ?: 0L, side) }
        }
    }
}

/** Fait avancer l'appui jusqu'à l'instant [end], au rythme de l'écran ([frame]). */
private suspend inline fun MutableFloatState.play(end: Float, frame: ((Long) -> Float) -> Float) {
    val from = floatValue
    var start = -1L
    while (floatValue < end) {
        floatValue = frame { now ->
            if (start < 0L) start = now
            (from + now - start).coerceAtMost(end)
        }
    }
}

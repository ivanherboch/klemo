package com.ivanherboch.klemo.ui

import android.content.Context
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.View
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ivanherboch.klemo.R
import java.io.DataInputStream
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay

/** Le pouf en peluche, au repos. Rendu par `scripts/dessins/fleche.py`. */
internal val PLUSH_PICTURE = R.drawable.plush

/** Le cadre de l'image autour du pouf, en part de sa place : il laisse de quoi s'élargir, et l'ombre. */
internal const val PLUSH_FULL = 1.25f

/** La largeur du cadre, dans l'unité du dessin en 3D (`WINDOW` dans `fleche.py`). */
private const val FRAME = 2.76f

/** Même d'une touche très brève, le doigt pèse au moins ce temps, puis le jeu attend que l'eau soit remontée. */
internal const val PRESSED_MS = 280L
internal const val SPRINGS_BACK_MS = 240L

/** Sans animations, le temps que le pouf enfoncé reste sous les yeux de l'enfant avant que le jeu s'ouvre. */
private const val STILL_MS = 350L

/** D'où vient la lumière du dessin, vers la droite et vers le haut du pouf, et ce que la pente et les creux en changent. */
private const val LIGHT_RIGHT = -0.36f
private const val LIGHT_UP = 0.18f
private const val SLOPE_LIGHT = 0.65f
private const val HOLLOW_SHADE = 0.016f

/** Un blanc déjà clair ne peut s'éclairer que d'autant. */
private const val BRIGHTEST = 0.12f

/**
 * La forme du pouf, calculée avec son image (`res/raw/plush_shape.bin`) : un filet est tendu dessus, et pour chaque nœud on sait quel point du pouf on y voit.
 * On en tire d'avance ce que chaque onde de l'eau ([WaterBed]) y change : la hauteur, et la lumière.
 */
internal class PlushShape(input: DataInputStream) {
    /** Les cases du filet, de chaque côté. */
    val mesh = input.readShort().toInt()
    val nodes = (mesh + 1) * (mesh + 1)
    private val raw = FloatArray(nodes * 7) { input.readShort() / 10_000f }

    /** Où part chaque nœud quand l'eau monte d'une unité sous lui, en part du cadre : la toile gonfle tout droit devant elle, vers le haut sur le dessus et vers le dehors sur le flanc. */
    val wayRight = FloatArray(nodes) { raw[7 * it + 6] * raw[7 * it + 3] / FRAME }
    val wayDown = FloatArray(nodes) { -raw[7 * it + 6] * (raw[7 * it + 4] * SEEN_FRONT + raw[7 * it + 5] * SEEN_UP) / FRAME }

    private val waves = WaterBed().modes

    /** Onde après onde, puis nœud après nœud : la hauteur, et ce que la lumière y gagne ou y perd. */
    val rise = FloatArray(waves.size * nodes)
    val light = FloatArray(waves.size * nodes)

    init {
        val here = FloatArray(3)
        for ((i, wave) in waves.withIndex()) for (node in 0 until nodes) {
            wave.shape(raw[7 * node], raw[7 * node + 1], here)
            rise[i * nodes + node] = here[0]
            // La toile se tourne contre la pente ; un creux voit moins de ciel qu'une bosse (la courbure d'une onde vaut sa hauteur, fois k²).
            val lit = HOLLOW_SHADE * wave.k * wave.k * here[0] - SLOPE_LIGHT * (here[1] * LIGHT_RIGHT + here[2] * LIGHT_UP)
            light[i * nodes + node] = raw[7 * node + 6] * lit
        }
    }

    /** Le point du pouf que l'on voit en ([x], [y]), en part du cadre : là où le doigt se pose. */
    fun under(x: Float, y: Float): Offset {
        val column = (x * mesh).roundToInt().coerceIn(0, mesh)
        val line = (y * mesh).roundToInt().coerceIn(0, mesh)
        val node = line * (mesh + 1) + column
        return Offset(raw[7 * node], raw[7 * node + 1])
    }
}

internal val plushShape: PlushShape by lazy { DataInputStream(Renders.raw(R.raw.plush_shape).buffered()).use(::PlushShape) }

/** Lit d'avance, hors du fil de l'écran, son image et sa forme. */
internal fun preparePlush() {
    plushShape
    Renders[PLUSH_PICTURE]
}

/** Dessine le pouf : son image est posée sur le filet, que l'eau déplace et que la lumière éclaire autrement. */
private class PlushPainter(private val shape: PlushShape, private val water: WaterBed) {
    private val row = shape.mesh + 1
    private val points = FloatArray(shape.nodes * 2)
    private val heights = FloatArray(shape.nodes)
    private val lights = FloatArray(shape.nodes)
    private val tints = IntArray(shape.nodes)
    private val over = Paint(Paint.FILTER_BITMAP_FLAG)
    private val added = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) }

    fun DrawScope.plush(side: Float) {
        heights.fill(0f)
        lights.fill(0f)
        for ((i, wave) in water.modes.withIndex()) {
            val height = wave.height
            if (abs(height) < 1e-5f) continue
            val first = i * shape.nodes
            for (node in 0 until shape.nodes) {
                heights[node] += height * shape.rise[first + node]
                lights[node] += height * shape.light[first + node]
            }
        }
        for (node in 0 until shape.nodes) {
            points[2 * node] = (node % row / shape.mesh.toFloat() + heights[node] * shape.wayRight[node]) * side
            points[2 * node + 1] = (node / row / shape.mesh.toFloat() + heights[node] * shape.wayDown[node]) * side
        }
        // Une couleur posée sur le filet ne peut qu'assombrir. Ce qui s'éclaire est donc la même image, ajoutée une seconde fois pour une petite part.
        layer(side, over) { node -> 1f + lights[node].coerceIn(-0.4f, 0f) }
        if (lights.any { it > 1f / 255 }) layer(side, added) { node -> BRIGHTEST * (1f - exp(-lights[node].coerceAtLeast(0f) / BRIGHTEST)) }
    }

    private inline fun DrawScope.layer(side: Float, paint: Paint, part: (Int) -> Float) {
        for (node in 0 until shape.nodes) {
            val tint = (255 * part(node)).roundToInt()
            tints[node] = (0xFF shl 24) or (tint shl 16) or (tint shl 8) or tint
        }
        drawIntoCanvas { it.nativeCanvas.drawBitmapMesh(Renders[PLUSH_PICTURE].asAndroidBitmap(), shape.mesh, shape.mesh, points, 0, tints, 0, paint) }
    }
}

/** Le doigt sur le pouf. [at] : là où il s'est posé, dans la place du pouf ; nul si personne n'a touché l'écran, et que c'est TalkBack qui appuie. */
internal class Finger {
    var down by mutableStateOf(false)
    var at: Offset? = null
}

/** Suit le doigt dès qu'il se pose, sans rien lui prendre. Un bouton, lui, attend un dixième de seconde pour savoir si l'enfant ne fait pas glisser la page. */
internal fun Modifier.follow(finger: Finger) = pointerInput(finger) {
    awaitEachGesture {
        finger.at = awaitFirstDown(requireUnconsumed = false).position
        finger.down = true
        try {
            waitForUpOrCancellation()
        } finally {
            finger.down = false
        }
    }
}

/** Le pouf et son eau, le temps qu'il est à l'écran. */
private class PlushState(val shape: PlushShape) {
    val water = WaterBed()
    val painter = PlushPainter(shape, water)

    /** Compte les images où l'eau a bougé : le dessin ne se refait qu'à celles-là. */
    val moves = mutableIntStateOf(0)
    val wake = Channel<Unit>(Channel.CONFLATED)
    var pull = Pull.LEVEL
    var size = IntSize.Zero

    fun press(finger: Offset?) {
        val side = minOf(size.width, size.height) * PLUSH_FULL
        val at = finger?.takeIf { side > 0f }?.let { shape.under(0.5f + (it.x - size.width / 2f) / side, 0.5f + (it.y - size.height / 2f) / side) } ?: Offset.Zero
        water.touch(at.x, at.y)
        wake.trySend(Unit)
    }

    fun release() {
        water.letGo()
        wake.trySend(Unit)
    }

    /** Une nouvelle mesure de la gravité ; l'eau ne se réveille que si elle a de quoi bouger. */
    fun tilt(now: Pull) {
        pull = now
        if (water.isUnsettled(now)) wake.trySend(Unit)
    }

    /** Fait couler l'eau au rythme de l'écran, et s'arrête dès qu'elle est calme. */
    suspend fun flow() {
        var before = -1L
        while (true) {
            if (water.isCalm) {
                wake.receive()
                before = -1L
            }
            withFrameNanos { now ->
                water.flow(if (before < 0L) FRAME_S else (now - before) / 1e9f, pull)
                before = now
                moves.intValue++
            }
        }
    }

    fun settle() {
        water.settle()
        moves.intValue++
    }

    private companion object {
        const val FRAME_S = 1f / 60
    }
}

/**
 * La flèche verte, sur son pouf en peluche rempli d'eau. Rien n'y bouge sans raison : l'eau ne se met en mouvement que sous le doigt ([finger]), là où il se pose, ou
 * quand on penche ou secoue l'appareil. Puis elle se calme, et plus rien ne se redessine. Sans animations, le pouf s'enfonce d'un coup et l'appareil n'y change rien.
 *
 * [tapped] : l'enfant a appuyé. Même d'une touche très brève, le pouf s'enfonce et remonte, puis appelle [onSeen].
 */
@Composable
internal fun PlushArrow(finger: Finger, modifier: Modifier = Modifier, tapped: Boolean = false, onSeen: () -> Unit = {}) {
    val animations = rememberAnimationsEnabled()
    // Une fois l'appui compté, d'autres touches ne le font pas recommencer : le jeu n'arriverait jamais.
    val held = finger.down && !tapped
    val seen by rememberUpdatedState(onSeen)
    val state = remember { PlushState(plushShape) }
    if (animations) {
        LaunchedEffect(Unit) { state.flow() }
        ListenToGravity(state::tilt)
    }
    val downAt = remember { longArrayOf(-1L) }
    LaunchedEffect(held, tapped, animations) {
        if (!held && !tapped) {
            state.release()
            downAt[0] = -1L
            if (!animations) state.settle()
            return@LaunchedEffect
        }
        if (downAt[0] < 0L) {
            state.press(finger.at)
            if (!animations) state.settle()
            downAt[0] = withFrameMillis { it }
        }
        if (!tapped) return@LaunchedEffect
        if (animations) {
            delay(PRESSED_MS - (withFrameMillis { it } - downAt[0]))
            state.release()
            delay(SPRINGS_BACK_MS)
        } else {
            delay(STILL_MS)
        }
        finger.at = null
        seen()
    }
    LivelyCanvas(modifier.onSizeChanged { state.size = it }) {
        state.moves.intValue
        val side = size.minDimension * PLUSH_FULL
        translate((size.width - side) / 2f, (size.height - side) / 2f) { with(state.painter) { plush(side) } }
    }
}

/** Écoute l'accéléromètre tant que l'écran est sous les yeux de l'enfant. Il ne demande aucune autorisation, et rien n'est retenu : seule l'eau du pouf s'en sert. */
@Composable
private fun ListenToGravity(feel: (Pull) -> Unit) {
    val view = LocalView.current
    LifecycleResumeEffect(view) {
        val sensors = view.context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val ear = GravityEar(view, feel)
        sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sensors.registerListener(ear, it, SensorManager.SENSOR_DELAY_GAME) }
        onPauseOrDispose { sensors?.unregisterListener(ear) }
    }
}

private class GravityEar(private val view: View, private val feel: (Pull) -> Unit) : SensorEventListener {
    private var balance = Balance()
    private var turn = -1
    private var before = 0L

    override fun onSensorChanged(event: SensorEvent) {
        val now = view.display?.rotation ?: Surface.ROTATION_0
        // L'écran a tourné : ce qui était en bas est à présent sur le côté.
        if (now != turn) balance = Balance()
        turn = now
        val (x, y, z) = event.values
        val seconds = ((event.timestamp - before) / 1e9f).coerceIn(0f, 0.2f)
        before = event.timestamp
        // Le capteur ne tourne pas avec l'écran : ses axes sont ceux de l'appareil.
        when (now) {
            Surface.ROTATION_90 -> balance.feel(-y, x, z, seconds)
            Surface.ROTATION_180 -> balance.feel(-x, -y, z, seconds)
            Surface.ROTATION_270 -> balance.feel(y, -x, z, seconds)
            else -> balance.feel(x, y, z, seconds)
        }
        feel(balance.pull)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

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
import androidx.compose.ui.platform.LocalConfiguration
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
internal const val PRESSED_MS = 330L
internal const val SPRINGS_BACK_MS = 190L

/** Sans animations, le temps que le pouf enfoncé reste sous les yeux de l'enfant avant que le jeu s'ouvre. */
private const val STILL_MS = 350L

/** D'où vient la lumière du dessin, vers la droite et vers le haut du pouf, et ce que la pente et les creux en changent. */
private const val LIGHT_RIGHT = -0.36f
private const val LIGHT_UP = 0.18f
private const val SLOPE_LIGHT = 0.65f
private const val HOLLOW_SHADE = 0.016f

/** Quand l'eau s'en va d'un côté, la peluche glisse avec elle, un peu moins loin : elle est cousue au bord. */
private const val SKIN = 0.7f

/**
 * L'endroit visé est plus haut que celui que l'écran sent, en part du bouton : on vise avec le bout du doigt, et c'est la pulpe qui touche. Sans cela, toucher la flèche
 * enfoncerait le bord de devant, et chasserait toute l'eau derrière : le pouf aurait l'air de gonfler.
 */
private const val AIMS_ABOVE = 0.13f

/**
 * Ce que le dessin montre de l'eau qui se creuse, puis de celle qui monte : la toile cède facilement vers le bas, et se tend dès qu'elle gonfle. Vu d'aussi bas ([SEEN_UP]),
 * tout montrer replierait l'image sur elle-même quand on secoue l'appareil, et le pouf aurait l'air de gonfler quand on appuie.
 */
private const val SINKS = 0.7f
private const val SWELLS = 0.35f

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

    /**
     * Où part chaque nœud quand le coussin s'aplatit : il descend de sa hauteur, et s'écarte de moitié moins, pour garder le même volume d'eau. Sur les côtés, c'est à partir du
     * milieu. Derrière, la pente le retient : il s'étale vers nous.
     */
    val flatRight = FloatArray(nodes) { raw[7 * it + 6] * raw[7 * it] / 2 / FRAME }
    val flatDown = FloatArray(nodes) { raw[7 * it + 6] * (raw[7 * it + 2] * SEEN_UP + (BED_RADIUS - raw[7 * it + 1]) / 2 * SEEN_FRONT) / FRAME }

    private val waves = WaterBed().modes

    /** Onde après onde, puis nœud après nœud : la hauteur, et ce que la lumière y gagne ou y perd. */
    val rise = FloatArray(waves.size * nodes)
    val light = FloatArray(waves.size * nodes)

    /** Pour les ondes qui penchent seulement : de combien la peluche glisse avec l'eau, en part du cadre. */
    val glideRight = Array(waves.size) { if (waves[it].glide > 0f) FloatArray(nodes) else null }
    val glideDown = Array(waves.size) { if (waves[it].glide > 0f) FloatArray(nodes) else null }

    init {
        val here = FloatArray(3)
        for ((i, wave) in waves.withIndex()) for (node in 0 until nodes) {
            wave.shape(raw[7 * node], raw[7 * node + 1], here)
            rise[i * nodes + node] = here[0]
            // La toile se tourne contre la pente ; un creux voit moins de ciel qu'une bosse (la courbure d'une onde vaut sa hauteur, fois k²).
            val lit = HOLLOW_SHADE * wave.k * wave.k * here[0] - SLOPE_LIGHT * (here[1] * LIGHT_RIGHT + here[2] * LIGHT_UP)
            light[i * nodes + node] = raw[7 * node + 6] * lit
            val slides = raw[7 * node + 6] * SKIN * wave.glide / FRAME
            glideRight[i]?.set(node, slides * here[1])
            glideDown[i]?.set(node, -slides * here[2] * SEEN_FRONT)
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

/** Le filet, là où l'eau l'emmène, et la lumière qu'il reçoit. */
internal class PlushNet(private val shape: PlushShape, private val water: WaterBed) {
    private val row = shape.mesh + 1
    private val heights = FloatArray(shape.nodes)
    private val slidesRight = FloatArray(shape.nodes)
    private val slidesDown = FloatArray(shape.nodes)

    /** Pour chaque nœud, sa place en largeur puis en hauteur. */
    val points = FloatArray(shape.nodes * 2)
    val lights = FloatArray(shape.nodes)

    /** Tend le filet dans un cadre de [side] de côté. */
    fun follow(side: Float) {
        heights.fill(0f)
        lights.fill(0f)
        for (node in 0 until shape.nodes) {
            slidesRight[node] = water.squash * shape.flatRight[node]
            slidesDown[node] = water.squash * shape.flatDown[node]
        }
        for ((i, wave) in water.modes.withIndex()) {
            val height = wave.height
            if (abs(height) < 1e-5f) continue
            val first = i * shape.nodes
            for (node in 0 until shape.nodes) {
                heights[node] += height * shape.rise[first + node]
                lights[node] += height * shape.light[first + node]
            }
            val right = shape.glideRight[i] ?: continue
            val down = shape.glideDown[i] ?: continue
            for (node in 0 until shape.nodes) {
                slidesRight[node] += height * right[node]
                slidesDown[node] += height * down[node]
            }
        }
        for (node in 0 until shape.nodes) {
            val height = heights[node] * if (heights[node] < 0f) SINKS else SWELLS
            points[2 * node] = (node % row / shape.mesh.toFloat() + height * shape.wayRight[node] + slidesRight[node]) * side
            points[2 * node + 1] = (node / row / shape.mesh.toFloat() + height * shape.wayDown[node] + slidesDown[node]) * side
        }
    }
}

/** Dessine le pouf : son image est posée sur le filet, que l'eau déplace et que la lumière éclaire autrement. */
private class PlushPainter(private val shape: PlushShape, water: WaterBed) {
    private val net = PlushNet(shape, water)
    private val tints = IntArray(shape.nodes)
    private val over = Paint(Paint.FILTER_BITMAP_FLAG)
    private val added = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) }

    fun DrawScope.plush(side: Float) {
        net.follow(side)
        val lights = net.lights
        // Une couleur posée sur le filet ne peut qu'assombrir. Ce qui s'éclaire est donc la même image, ajoutée une seconde fois pour une petite part.
        layer(side, over) { node -> 1f + lights[node].coerceIn(-0.4f, 0f) }
        if (lights.any { it > 1f / 255 }) layer(side, added) { node -> BRIGHTEST * (1f - exp(-lights[node].coerceAtLeast(0f) / BRIGHTEST)) }
    }

    private inline fun DrawScope.layer(side: Float, paint: Paint, part: (Int) -> Float) {
        for (node in 0 until shape.nodes) {
            val tint = (255 * part(node)).roundToInt()
            tints[node] = (0xFF shl 24) or (tint shl 16) or (tint shl 8) or tint
        }
        drawIntoCanvas { it.nativeCanvas.drawBitmapMesh(Renders[PLUSH_PICTURE].asAndroidBitmap(), shape.mesh, shape.mesh, net.points, 0, tints, 0, paint) }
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
private class PlushState(val shape: PlushShape, private val feedback: Feedback?) {
    val water = WaterBed()
    val painter = PlushPainter(shape, water)

    /** Compte les images où l'eau a bougé : le dessin ne se refait qu'à celles-là. */
    val moves = mutableIntStateOf(0)
    val wake = Channel<Unit>(Channel.CONFLATED)

    /** Les mesures de l'accéléromètre depuis la dernière image, dans l'ordre. */
    private val pulls = ArrayList<Pull>()
    private var pull = Pull.LEVEL

    /**
     * L'appareil qui vibre se secoue lui-même : sans cela, l'eau répondrait à ses propres coups, sans fin. Le temps d'une vibration ([buzz]), l'accéléromètre n'est pas écouté,
     * et l'eau garde ce qu'il disait juste avant ([pullBefore]).
     */
    private var buzz = 0L
    private var deafUntil = 0L
    private var pullBefore = Pull.LEVEL
    private var knockedAt = -KNOCK_EVERY_NS
    var size = IntSize.Zero

    fun press(finger: Offset?) {
        val side = minOf(size.width, size.height) * PLUSH_FULL
        val at = finger?.takeIf { side > 0f }?.let { shape.under(0.5f + (it.x - size.width / 2f) / side, 0.5f + (it.y - size.height * (0.5f + AIMS_ABOVE)) / side) } ?: Offset.Zero
        water.touch(at.x, at.y)
        feedback?.cushionDown()
        turnDeaf(THUD_NS)
        wake.trySend(Unit)
    }

    fun release() {
        if (!water.pressed) return
        water.letGo()
        feedback?.cushionUp()
        turnDeaf(TICK_NS)
        wake.trySend(Unit)
    }

    private fun turnDeaf(ns: Long) {
        buzz = ns
        pullBefore = pull
    }

    /** Une nouvelle mesure de la gravité ; l'eau ne se réveille que si elle a de quoi bouger. [first] : on commence à l'écouter, l'eau est déjà posée là où elle doit être. */
    fun tilt(now: Pull, first: Boolean) {
        pull = now
        if (first) settle()
        if (!water.isUnsettled(now)) return
        if (pulls.size < MOST_PULLS) pulls += now
        wake.trySend(Unit)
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
                if (buzz > 0L) deafUntil = now + buzz
                buzz = 0L
                if (now < deafUntil) {
                    pulls.clear()
                    pulls += pullBefore
                }
                if (pulls.isEmpty()) pulls += pull
                water.flow(if (before < 0L) FRAME_S else (now - before) / 1e9f, *pulls.toTypedArray())
                pulls.clear()
                before = now
                moves.intValue++
                val knock = water.takeKnock()
                if (knock > 0f && now - knockedAt >= KNOCK_EVERY_NS) {
                    knockedAt = now
                    feedback?.slosh(knock)
                    turnDeaf(TICK_NS)
                }
            }
        }
    }

    fun settle() {
        water.settle(pull)
        moves.intValue++
    }

    private companion object {
        const val FRAME_S = 1f / 60

        /** Bien plus qu'il n'en arrive entre deux images. */
        const val MOST_PULLS = 24

        /** Plus rapprochées, deux touches n'en feraient qu'une, et bourdonneraient. */
        const val KNOCK_EVERY_NS = 110_000_000L

        /** Ce que durent les vibrations, un peu largement. */
        const val THUD_NS = 120_000_000L
        const val TICK_NS = 34_000_000L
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
    val feedback = LocalFeedback.current
    val state = remember(feedback) { PlushState(plushShape, feedback) }
    if (animations) {
        LaunchedEffect(state) { state.flow() }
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
private fun ListenToGravity(feel: (Pull, Boolean) -> Unit) {
    val view = LocalView.current
    val tablet = LocalConfiguration.current.smallestScreenWidthDp >= TABLET_DP
    LifecycleResumeEffect(view, tablet) {
        val sensors = view.context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val ear = GravityEar(view, Level(if (tablet) null else PHONE_HELD), feel)
        sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sensors.registerListener(ear, it, HEARS_EVERY_US) }
        onPauseOrDispose { sensors?.unregisterListener(ear) }
    }
}

/** Cent mesures par seconde : plus d'une par image, pour ne manquer aucune secousse. Android n'en demande l'autorisation qu'au-delà de deux cents. */
private const val HEARS_EVERY_US = 10_000

private const val TABLET_DP = 600

private class GravityEar(private val view: View, private val level: Level, private val feel: (Pull, Boolean) -> Unit) : SensorEventListener {
    private var turn = -1
    private var heardAt = 0L

    override fun onSensorChanged(event: SensorEvent) {
        val now = view.display?.rotation ?: Surface.ROTATION_0
        val (x, y, z) = event.values
        // Le capteur ne tourne pas avec l'écran : ses axes sont ceux de l'appareil.
        val (right, up) = when (now) {
            Surface.ROTATION_90 -> -y to x
            Surface.ROTATION_180 -> -x to -y
            Surface.ROTATION_270 -> y to -x
            else -> x to y
        }
        // L'écran vient de s'ouvrir ou de tourner : ce qui était en bas est à présent sur le côté.
        val fresh = now != turn
        val held = level.hear(up, z, (event.timestamp - heardAt) / 1e9f, fresh)
        feel(Pull.felt(right, up, z, held), fresh)
        turn = now
        heardAt = event.timestamp
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

package com.ivanherboch.klemo.feature.slate

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.CursiveStrokes
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.StrokePoint
import com.ivanherboch.klemo.content.StrokeTrack
import com.ivanherboch.klemo.ui.LivelyCanvas
import com.ivanherboch.klemo.ui.LocalLeftHanded
import com.ivanherboch.klemo.ui.SlateGold
import com.ivanherboch.klemo.ui.SlateInk
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.drawInk
import com.ivanherboch.klemo.ui.drawPaw
import com.ivanherboch.klemo.ui.drawStroke
import com.ivanherboch.klemo.ui.path
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import com.ivanherboch.klemo.ui.rememberIdle
import com.ivanherboch.klemo.ui.woodenSlate
import com.ivanherboch.klemo.ui.writeFreely
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val MODEL_STAYS_MS = 1_600L

/** Le doigt levé depuis ce temps, l'ardoise montre que Léo attend et va lire. */
private const val WAITING_SHOWS_MS = 400L

/**
 * L'ardoise où l'on écrit librement, au doigt.
 * [model] : ce que Léo y trace à la craie pâle, en capitale ou en [cursive] (voir [LetterStrokes] et [CursiveStrokes]), chaque fois que [shows] augmente ou quand l'enfant hésite depuis [hesitationMs].
 * Son tracé s'efface ensuite, sauf si [stays] : l'enfant peut alors repasser dessus. Avec [reminds], il reste en tout petit dans un coin, du côté que la main ne cache pas : l'enfant
 * y revient des yeux autant qu'il veut, sans avoir à redemander.
 * Dès que le doigt se lève, trois petits points de craie disent que Léo attend et va lire : ce n'est pas une panne, et l'enfant peut encore continuer.
 * [read] : Léo a lu, l'encre devient dorée. [open] : l'enfant peut écrire. [onPlaced] : où est la surface où l'on écrit, sans son cadre.
 */
@Composable
internal fun SlatePad(
    ink: SlateInk,
    description: String,
    model: String?,
    shows: Int,
    read: Boolean,
    onWriting: () -> Unit,
    onPause: (Ink) -> Unit,
    modifier: Modifier = Modifier,
    hesitationMs: Long? = null,
    hesitationKey: Any? = null,
    stays: Boolean = false,
    reminds: Boolean = false,
    cursive: Boolean = false,
    open: Boolean = true,
    onPlaced: (LayoutCoordinates) -> Unit = {},
) {
    var touching by remember { mutableStateOf(false) }
    val hesitating = hesitationMs != null && rememberIdle(Triple(model, hesitationKey, touching), hesitationMs, enabled = open && !touching && ink.isEmpty)
    val writing by rememberUpdatedState(onWriting)
    val paused by rememberUpdatedState(onPause)
    val isOpen by rememberUpdatedState(open)
    val frame = adaptive(phone = 12.dp, compact = 9.dp, tablet = 18.dp)
    Box(
        modifier
            .woodenSlate(frame, corner = adaptive(phone = 32.dp, compact = 24.dp, tablet = 44.dp))
            .padding(frame)
            .onGloballyPositioned(onPlaced)
            .semantics { contentDescription = description },
    ) {
        val showing = model != null && (stays || (!touching && ink.isEmpty))
        // Montré une fois, il se rappelle tant que la lettre n'est pas réussie.
        var seen by remember(model) { mutableStateOf(false) }
        if (shows > 0 || hesitating) LaunchedEffect(model) { seen = true }
        var faded by remember(model, shows) { mutableStateOf(false) }
        if (model != null && reminds && seen && !stays && !read && (faded || !showing)) Reminder(model, cursive, Modifier.align(if (LocalLeftHanded.current) Alignment.TopEnd else Alignment.TopStart))
        if (model != null && showing) Model(model, cursive, key = shows to hesitating, visible = shows > 0 || hesitating, stays = stays, onFaded = { faded = true })
        Spacer(
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .pointerInput(ink) {
                    try {
                        writeFreely(
                            ink,
                            // Fermée, l'ardoise n'accepte pas de nouveau trait ; celui qui est commencé va au bout.
                            isOpen = { isOpen },
                            onDown = {
                                touching = true
                                writing()
                            },
                            onLift = {
                                touching = false
                                paused(ink.strokes)
                            },
                        )
                    } finally {
                        touching = false
                    }
                }
                .graphicsLayer {}
                .drawBehind { ink.draw(this, if (read) SlateGold else Color.White) },
        )
        if (open && !touching && !read && !ink.isEmpty) AboutToRead(Modifier.align(Alignment.BottomCenter))
    }
}

/** Trois points de craie qui s'allument l'un après l'autre, jusqu'à la lecture. */
@Composable
private fun AboutToRead(modifier: Modifier) {
    val animate = rememberAnimationsEnabled()
    val waited = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(WAITING_SHOWS_MS)
        val left = (PatientReader.LONGEST_REST_MS - WAITING_SHOWS_MS).toInt()
        if (animate) waited.animateTo(1f, tween(left, easing = LinearEasing)) else {
            waited.snapTo(0.99f)
            delay(left.toLong())
            waited.snapTo(1f)
        }
    }
    LivelyCanvas(modifier.padding(bottom = adaptive(phone = 10.dp, tablet = 16.dp)).size(width = adaptive(phone = 56.dp, tablet = 84.dp), height = adaptive(phone = 10.dp, tablet = 15.dp))) {
        if (waited.value == 0f || waited.value == 1f) return@LivelyCanvas
        for (i in 0..2) {
            val lit = ((waited.value * 3f - i) * 2f).coerceIn(0f, 1f)
            drawCircle(Color.White, radius = size.height * (0.3f + 0.2f * lit), center = Offset(size.width * (0.2f + 0.3f * i), size.height / 2f), alpha = 0.25f + 0.55f * lit)
        }
    }
}

private fun tracksOf(sign: String, cursive: Boolean) = (if (cursive) CursiveStrokes.modelFor(sign).strokes else LetterStrokes.strokesFor(sign)).map(::StrokeTrack)

/** Le modèle de [sign], en petit : il se regarde, il ne se suit pas. */
@Composable
private fun Reminder(sign: String, cursive: Boolean, modifier: Modifier) {
    val tracks = remember(sign, cursive) { tracksOf(sign, cursive) }
    Canvas(modifier.padding(adaptive(phone = 8.dp, tablet = 14.dp)).size(adaptive(phone = 64.dp, compact = 56.dp, tablet = 96.dp))) {
        drawRoundRect(Color.White, alpha = 0.16f, cornerRadius = CornerRadius(size.minDimension * 0.24f))
        inset(size.minDimension * 0.1f) { for (track in tracks) drawStroke(track.path(size), Color.White, size.minDimension.toDp() * if (cursive) 0.07f else 0.1f) }
    }
}

/** Léo écrit [sign] trait après trait, à la craie pâle, puis le modèle s'efface ([onFaded]). */
@Composable
private fun Model(sign: String, cursive: Boolean, key: Any, visible: Boolean, stays: Boolean, onFaded: () -> Unit) {
    val animate = rememberAnimationsEnabled()
    val tracks = remember(sign, cursive) { tracksOf(sign, cursive) }
    val route = remember(tracks) { ChalkRoute(tracks) }
    val drawn = remember(tracks, key) { Animatable(0f) }
    val chalk = remember(tracks, key) { Animatable(if (visible) 1f else 0f) }
    LaunchedEffect(tracks, key) {
        if (!visible) return@LaunchedEffect
        if (animate) drawn.animateTo(route.length, tween((route.length * 900).toInt())) else drawn.snapTo(route.length)
        if (stays) return@LaunchedEffect
        delay(MODEL_STAYS_MS)
        if (animate) chalk.animateTo(0f, tween(600)) else chalk.snapTo(0f)
        onFaded()
    }
    // Sa patte tient la craie, puis se retire : on voit que c'est lui qui écrit. Elle passe derrière ses traits : la lettre se voit naître tout entière.
    val leftHanded = LocalLeftHanded.current
    val writes by remember(drawn) { derivedStateOf { drawn.value > 0f && drawn.value < route.length } }
    val paw = animateFloatAsState(if (writes) 1f else 0f, tween(180), label = "leoWrites")
    LivelyCanvas(Modifier.fillMaxSize().clipToBounds().graphicsLayer { alpha = paw.value }) {
        if (paw.value == 0f) return@LivelyCanvas
        val side = size.minDimension
        val (tip, lifted) = route.at(drawn.value)
        drawPaw(Offset((size.width - side) / 2f + tip.x * side, (size.height - side) / 2f + tip.y * side), side = side * 1.05f, leftHanded, chalk = true, lifted = 0.4f * lifted)
    }
    val path = remember { Path() }
    // Un seul calque pâle : les traits qui se croisent n'y paraissent pas plus clairs.
    Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = 0.34f * chalk.value }) {
        if (drawn.value == 0f) return@Canvas
        val side = size.minDimension
        inset((size.width - side) / 2f, (size.height - side) / 2f) {
            tracks.forEachIndexed { index, track ->
                val done = (drawn.value - route.starts[index]).coerceAtMost(track.length)
                if (done > 0f) drawInk(path, track, done, Color.White, width = if (cursive) 14.dp else 22.dp)
            }
        }
    }
}

/** Le chemin de la craie de Léo : ses traits l'un après l'autre et, entre deux, le temps de la porter au départ du suivant. */
private class ChalkRoute(private val tracks: List<StrokeTrack>) {
    /** Où commence chaque trait, le long du chemin. */
    val starts: List<Float> = tracks.indices.runningFold(0f) { start, index -> start + tracks[index].length + hop(index) }

    val length: Float get() = starts.last()

    private fun hop(index: Int): Float {
        val from = tracks[index].points.last()
        val to = tracks.getOrNull(index + 1)?.points?.first() ?: return 0f
        return 0.05f + 0.5f * hypot(to.x - from.x, to.y - from.y)
    }

    /** Où est la craie à cette [distance], et à quel point elle est levée, de 0 à 1. */
    fun at(distance: Float): Pair<StrokePoint, Float> {
        val index = starts.indexOfLast { it <= distance }.coerceIn(tracks.indices)
        val track = tracks[index]
        val beyond = distance - starts[index] - track.length
        val next = tracks.getOrNull(index + 1)
        if (beyond <= 0f || next == null) return track.at(distance - starts[index]) to 0f
        val part = (beyond / hop(index)).coerceIn(0f, 1f)
        val from = track.points.last()
        val to = next.points.first()
        return StrokePoint(from.x + (to.x - from.x) * part, from.y + (to.y - from.y) * part) to sin(part * PI.toFloat())
    }
}

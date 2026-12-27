package com.ivanherboch.klemo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.CursiveStrokes
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.Line
import com.ivanherboch.klemo.content.StrokePoint
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.icons.TouchApp
import kotlin.math.ceil
import kotlinx.coroutines.delay

/** Hésitation avant la première démonstration du geste, puis après un tracé commencé. */
private const val DEMO_FIRST_MS = 1_800L
private const val DEMO_AGAIN_MS = 4_000L
private const val DEMO_LOOPS = 3
private const val DEMO_HIDDEN = -1f

/** Vitesse de l'encre qui rattrape l'enfant, en largeurs d'ardoise par seconde : sous le doigt, puis après un simple appui. */
private const val INK_SPEED = 4f
private const val INK_SPEED_ALONE = 1.4f

/** Sous cet écart, l'encre est tout de suite sous le doigt ; au-delà, elle glisse jusqu'à lui. */
private const val INK_DIRECT = 0.06f

/** Un doigt trace dès qu'il bouge un peu ; s'il a bougé de moins de [TAP_SLOP], c'était aussi un appui. */
private val TRACE_SLOP = 3.dp
private val TAP_SLOP = 8.dp

/** Au-delà, un doigt immobile à côté d'un autre est une main posée, pas un appui. */
private const val RESTING_MS = 450L

/**
 * Ardoise de tracé tactile pour tout l'alphabet (A–Z), les digrammes et les chiffres ; [name] : « la lettre A », « le chiffre 7 ».
 * - [display] nul : une page sans ligne d'écriture ni modèle, pour les premiers traits et les ronds ; [scenery] y peint le paysage du trait.
 * - Guide géométrique issu directement de [LetterStrokes.strokesFor] (alignement parfait tracé/validation).
 * - L'encre suit le doigt en continu ([Tracing]) ; seul son calque est redessiné.
 * - En capitales, ou en minuscules [cursive] sur la réglure du cahier ; le petit modèle du coin ([showModel]) montre la lettre dans l'écriture [letterStyle].
 * - Flèche directionnelle dans le point orange pour montrer immédiatement le sens du tracé.
 * - Double interaction : glisser au doigt (tolérance 48 dp) OU toucher près du point orange (68 dp).
 * - Un geste ou un appui loin du point orange fait rebondir le repère sans valider la lettre par erreur.
 * - Tous les doigts comptent : une paume ou un pouce posé sur l'ardoise ne bloque plus le tracé.
 * - Si l'enfant hésite, une main montre le geste sur le trait à faire, puis s'efface.
 * - [enabled] faux : un doigt posé ne trace rien ; un tracé déjà commencé, lui, va jusqu'au bout.
 * - Respecte « Supprimer les animations ».
 */
@Composable
fun LetterTracingCanvas(
    graphemeId: String,
    display: String?,
    letterStyle: LetterStyle,
    completed: Boolean,
    onLetterCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    name: String = "la lettre $display",
    enabled: Boolean = true,
    scenery: Line? = null,
    showModel: Boolean = display != null,
    cursive: Boolean = false,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val animEnabled = rememberAnimationsEnabled()
    val model = remember(graphemeId, cursive) { if (cursive) CursiveStrokes.modelFor(graphemeId) else null }
    val tracing = remember(graphemeId, letterStyle, model) { Tracing(model?.strokes ?: LetterStrokes.strokesFor(graphemeId), done = completed) }
    // Les boucles de la cursive sont serrées : un trait plus fin les laisse ouvertes.
    val laneWidth = if (cursive) 28.dp else 36.dp
    val inkWidth = if (cursive) 14.dp else 22.dp

    var nudgeCount by remember(tracing) { mutableIntStateOf(0) }
    val nudgeScale = remember(tracing) { Animatable(1f) }
    var touching by remember(tracing) { mutableStateOf(false) }
    val demo = remember(tracing) { Animatable(DEMO_HIDDEN) }
    val hand = rememberVectorPainter(Icons.Rounded.TouchApp)
    val leftHanded = LocalLeftHanded.current

    val canStart by rememberUpdatedState(enabled)
    val inkColor = animateColorAsState(if (completed) c.green else c.blue, if (animEnabled) tween(280) else snap(), label = "inkColor")

    LaunchedEffect(tracing, completed) { if (completed) tracing.finish() }

    LaunchedEffect(tracing, animEnabled) {
        snapshotFlow { tracing.goal }.collect {
            if (!animEnabled) tracing.pour(Float.MAX_VALUE)
            if (tracing.ink >= tracing.goal) return@collect
            var before = withFrameNanos { it }
            while (tracing.ink < tracing.goal) {
                withFrameNanos { now ->
                    tracing.pour((now - before) / 1e9f * if (touching) INK_SPEED else INK_SPEED_ALONE)
                    before = now
                }
            }
        }
    }

    LaunchedEffect(tracing, tracing.stroke, touching, completed, enabled, animEnabled) {
        demo.snapTo(DEMO_HIDDEN)
        val track = tracing.active
        if (!animEnabled || !enabled || touching || completed || track == null) return@LaunchedEffect
        delay(if (tracing.goal > 0f) DEMO_AGAIN_MS else DEMO_FIRST_MS)
        val left = track.length - tracing.inkOn(tracing.stroke)
        repeat(DEMO_LOOPS) {
            demo.snapTo(0f)
            demo.animateTo(1f, tween((left * 1_300).toInt().coerceIn(700, 2_600)))
            delay(350L)
            demo.snapTo(DEMO_HIDDEN)
            delay(1_600L)
        }
    }

    LaunchedEffect(nudgeCount) {
        if (animEnabled && nudgeCount > 0) {
            nudgeScale.snapTo(1f)
            nudgeScale.animateTo(1.45f, tween(110))
            nudgeScale.animateTo(1f, tween(180))
        }
    }

    val time = if (completed) null else rememberCalmTime()

    fun announce(step: TraceStep) {
        when (step) {
            TraceStep.STROKE_DONE -> fb?.key()
            TraceStep.ALL_DONE -> {
                fb?.success()
                onLetterCompleted()
            }
            TraceStep.NOTHING, TraceStep.MOVED -> Unit
        }
    }

    Box(
        modifier
            .card(ring = c.green.takeIf { completed })
            .semantics {
                contentDescription = if (completed) {
                    "Tracé fini : $name"
                } else {
                    "Trace $name avec ton doigt, ou touche le point orange"
                }
            },
    ) {
        Spacer(
            Modifier
                .fillMaxSize()
                .pointerInput(tracing, completed) {
                    if (completed) return@pointerInput
                    traceWithFinger(
                        tracing = tracing,
                        canStart = { canStart },
                        onTouching = { touching = it },
                        onStep = ::announce,
                        onMissed = { nudgeCount++ },
                    )
                }
                // Le modèle ne change qu'entre deux traits : le doigt qui avance ne le redessine pas.
                .graphicsLayer {}
                .drawWithCache {
                    val paths = tracing.tracks.map { it.path(size) }
                    onDrawBehind {
                        if (scenery != null) drawScenery(scenery)
                        if (model != null) drawNotebookLines(model.ground, model.interline) else if (display != null) drawWritingLines()
                        for (path in paths) drawStroke(path, TracingLane, laneWidth)
                        if (!completed) paths.getOrNull(tracing.stroke)?.let { drawDashedStroke(it) }
                    }
                },
        )
        Spacer(
            Modifier
                .fillMaxSize()
                .graphicsLayer {}
                .drawWithCache {
                    val paths = tracing.tracks.map { it.path(size) }
                    val started = Path()
                    onDrawBehind {
                        tracing.tracks.forEachIndexed { i, track ->
                            val poured = tracing.inkOn(i)
                            if (poured >= track.length) {
                                drawStroke(paths[i], inkColor.value, inkWidth)
                            } else if (poured > 0f) {
                                drawInk(started, track, poured, inkColor.value, inkWidth)
                            }
                        }
                    }
                },
        )
        // Le point qui bat et la main ont leur propre calque : la lettre n'est pas redessinée à chaque image.
        if (!completed) {
            Canvas(Modifier.fillMaxSize().graphicsLayer {}) {
                val track = tracing.active ?: return@Canvas
                val tip = tracing.inkOn(tracing.stroke).coerceIn(0f, track.length)
                drawTarget(track, tip, pulse = if (touching) 1f else 1f + 0.32f * (time?.value?.sway(650) ?: 0f), scale = nudgeScale.value)
                if (demo.value >= 0f) drawGuidingHand(hand, track, tip + (track.length - tip) * demo.value, leftHanded)
            }
        }

        // Petit rappel de la lettre ou du digramme, dans le coin que la main ne cache pas. Ce n'est pas lui qu'on suit : le trait à repasser, lui, ne change pas de côté.
        if (display != null && showModel) Box(
            Modifier
                .align(if (leftHanded) Alignment.TopEnd else Alignment.TopStart)
                .padding(10.dp)
                .widthIn(min = 44.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(c.bg)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = formatForStyle(display, letterStyle),
                fontFamily = fontForStyle(letterStyle),
                fontSize = if (display.length >= 2) 22.sp else 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.text,
            )
        }
    }
}

/** Suit tous les doigts posés sur l'ardoise. [onMissed] : le geste ou l'appui était loin du trait. */
private suspend fun PointerInputScope.traceWithFinger(
    tracing: Tracing,
    canStart: () -> Boolean,
    onTouching: (Boolean) -> Unit,
    onStep: (TraceStep) -> Unit,
    onMissed: () -> Unit,
) {
    val tolerance = TraceTolerance(
        reach = 48.dp.toPx() / size.width,
        bridge = (72.dp.toPx() / size.width).coerceAtMost(0.2f),
        end = 24.dp.toPx() / size.width,
    )
    fun onSlate(position: Offset) = StrokePoint(position.x / size.width, position.y / size.height)

    /** Un geste rapide passe aussi par tous les points intermédiaires. */
    fun follow(from: Offset, to: Offset) {
        val steps = ceil((to - from).getDistance() / 8.dp.toPx()).toInt().coerceAtLeast(1)
        for (i in 1..steps) onStep(tracing.follow(onSlate(lerp(from, to, i.toFloat() / steps)), tolerance))
    }

    fun tap(position: Offset) {
        val track = tracing.active ?: return
        val target = track.at(tracing.inkOn(tracing.stroke).coerceAtLeast(0f))
        val away = position - Offset(target.x * size.width, target.y * size.height)
        // Appui dans le blanc : attire doucement le regard sur le point orange.
        if (away.getDistance() > 68.dp.toPx()) onMissed() else onStep(tracing.tap(tolerance))
    }

    awaitEachGesture {
        val downs = mutableMapOf<PointerId, PointerInputChange>()
        val last = mutableMapOf<PointerId, Offset>()
        val first = awaitFirstDown()
        if (!canStart()) return@awaitEachGesture
        val before = tracing.goal
        tracing.land(onSlate(first.position), tolerance)
        var dragged = false
        downs[first.id] = first
        onTouching(true)
        try {
            do {
                val event = awaitPointerEvent()
                for (change in event.changes) {
                    val down = downs.getOrPut(change.id) { change }
                    val travelled = (change.position - down.position).getDistance()
                    if (change.pressed) {
                        if (change.id !in last && travelled > TRACE_SLOP.toPx()) last[change.id] = down.position
                        var from = last[change.id] ?: continue
                        for (past in change.historical) from = past.position.also { follow(from, it) }
                        follow(from, change.position)
                        last[change.id] = change.position
                        if (travelled > TAP_SLOP.toPx()) dragged = true
                        change.consume()
                    } else if (change.previousPressed) {
                        // Une paume posée longtemps à côté d'un autre doigt n'est pas un appui.
                        val resting = downs.size > 1 && change.uptimeMillis - down.uptimeMillis > RESTING_MS
                        val lifted = if (change.id in last) tracing.lift(tolerance).also(onStep) else TraceStep.NOTHING
                        if (lifted == TraceStep.NOTHING && !dragged && travelled <= TAP_SLOP.toPx() && !resting) tap(change.position)
                    }
                }
                if (tracing.goal - tracing.ink <= INK_DIRECT) tracing.pour(INK_DIRECT)
            } while (event.changes.any { it.pressed })
            if (dragged && tracing.goal == before) onMissed()
        } finally {
            onTouching(false)
        }
    }
}

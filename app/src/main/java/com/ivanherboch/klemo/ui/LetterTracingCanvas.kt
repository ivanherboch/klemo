package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.icons.TouchApp
import kotlin.math.hypot
import kotlinx.coroutines.delay

/** Hésitation avant la première démonstration du geste, puis après un tracé commencé. */
private const val DEMO_FIRST_MS = 1_800L
private const val DEMO_AGAIN_MS = 4_000L
private const val DEMO_LOOPS = 3
private const val DEMO_HIDDEN = -1f

/** Au-delà, un doigt immobile à côté d'un autre est une main posée, pas un appui. */
private const val RESTING_MS = 450L

/**
 * Ardoise de tracé tactile pour tout l'alphabet (A–Z), les digrammes et les chiffres ; [name] : « la lettre A », « le chiffre 7 ».
 * - [display] nul : une page blanche, sans ligne d'écriture ni modèle, pour les premiers traits et les ronds.
 * - Guide géométrique issu directement de [LetterStrokes.strokesFor] (alignement parfait tracé/validation).
 * - Toujours en capitales, comme en maternelle ; le petit modèle du coin montre la lettre dans l'écriture [letterStyle].
 * - Flèche directionnelle dans le point orange pour montrer immédiatement le sens du tracé.
 * - Double interaction : glisser au doigt (tolérance 48 dp) OU toucher près du point orange (68 dp).
 * - Un appui loin du point orange fait rebondir le repère sans valider la lettre par erreur.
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
    onStrokeCompleted: () -> Unit,
    onLetterCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    name: String = "la lettre $display",
    enabled: Boolean = true,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val animEnabled = rememberAnimationsEnabled()
    val strokes = remember(graphemeId) { LetterStrokes.strokesFor(graphemeId) }

    var activeStrokeIdx by remember(graphemeId, letterStyle) { mutableIntStateOf(0) }
    var activePointIdx by remember(graphemeId, letterStyle) { mutableIntStateOf(0) }
    var nudgeCount by remember(graphemeId, letterStyle) { mutableIntStateOf(0) }
    val nudgeScale = remember(graphemeId, letterStyle) { Animatable(1f) }
    var touching by remember(graphemeId, letterStyle) { mutableStateOf(false) }
    val demo = remember(graphemeId, letterStyle) { Animatable(DEMO_HIDDEN) }
    val hand = rememberVectorPainter(Icons.Rounded.TouchApp)

    val canStart by rememberUpdatedState(enabled)

    LaunchedEffect(activeStrokeIdx, activePointIdx, touching, completed, enabled, animEnabled) {
        demo.snapTo(DEMO_HIDDEN)
        if (!animEnabled || !enabled || touching || completed || activeStrokeIdx >= strokes.size) return@LaunchedEffect
        val started = activeStrokeIdx > 0 || activePointIdx > 0
        delay(if (started) DEMO_AGAIN_MS else DEMO_FIRST_MS)
        val points = strokes[activeStrokeIdx].size - activePointIdx
        repeat(DEMO_LOOPS) {
            demo.snapTo(0f)
            demo.animateTo(1f, tween((points * 70).coerceIn(700, 2_600)))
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

    val pulse = if (animEnabled && !completed) {
        val transition = rememberInfiniteTransition(label = "tracePulse")
        transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.32f,
            animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
            label = "dotScale",
        )
    } else null

    val density = LocalDensity.current
    val tolerancePx = with(density) { 48.dp.toPx() }
    val tapTolerancePx = with(density) { 68.dp.toPx() }

    fun advanceTo(newStroke: Int, newPoint: Int) {
        if (completed) return
        if (newStroke >= strokes.size) {
            activeStrokeIdx = strokes.size
            activePointIdx = 0
            fb?.success()
            onLetterCompleted()
        } else {
            if (newStroke > activeStrokeIdx) {
                fb?.key()
                onStrokeCompleted()
            }
            activeStrokeIdx = newStroke
            activePointIdx = newPoint
        }
    }

    fun stepByDrag(pos: Offset, width: Float, height: Float) {
        if (completed || activeStrokeIdx >= strokes.size) return
        val pts = strokes[activeStrokeIdx]
        var idx = activePointIdx
        while (idx < pts.size && hypot(pos.x - pts[idx].x * width, pos.y - pts[idx].y * height) <= tolerancePx) idx++
        when {
            idx == activePointIdx -> Unit
            idx == pts.size -> advanceTo(activeStrokeIdx + 1, 0)
            else -> advanceTo(activeStrokeIdx, idx)
        }
    }

    fun stepByTapAt(pos: Offset, width: Float, height: Float) {
        if (completed || activeStrokeIdx >= strokes.size) return
        val pts = strokes[activeStrokeIdx]
        val curPt = pts[activePointIdx.coerceIn(0, pts.lastIndex)]
        val target = Offset(curPt.x * width, curPt.y * height)
        if (hypot(pos.x - target.x, pos.y - target.y) > tapTolerancePx) {
            // Appui dans le blanc : attire doucement le regard sur le point de départ orange.
            nudgeCount++
            return
        }
        if (pts.size <= 3) {
            // Ex. point sur le « i » : validé en un seul appui près de la cible.
            advanceTo(activeStrokeIdx + 1, 0)
            return
        }
        val step = (pts.size / 4).coerceAtLeast(1)
        val next = activePointIdx + step
        if (next >= pts.size - 1) {
            advanceTo(activeStrokeIdx + 1, 0)
        } else {
            advanceTo(activeStrokeIdx, next)
        }
    }

    val active = strokes.getOrNull(activeStrokeIdx).takeUnless { completed }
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
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(graphemeId, letterStyle, completed) {
                    if (completed) return@pointerInput
                    val slop = 8.dp.toPx()
                    awaitEachGesture {
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val downs = mutableMapOf<PointerId, PointerInputChange>()
                        val tracing = mutableSetOf<PointerId>()
                        val first = awaitFirstDown()
                        if (!canStart) return@awaitEachGesture
                        downs[first.id] = first
                        touching = true
                        try {
                            do {
                                val event = awaitPointerEvent()
                                for (change in event.changes) {
                                    val down = downs.getOrPut(change.id) { change }
                                    if (change.pressed) {
                                        if (change.id !in tracing && (change.position - down.position).getDistance() > slop) {
                                            tracing += change.id
                                            stepByDrag(down.position, w, h)
                                        }
                                        if (change.id in tracing) {
                                            // Points intermédiaires compris : un geste rapide ne saute aucun repère.
                                            for (past in change.historical) stepByDrag(past.position, w, h)
                                            stepByDrag(change.position, w, h)
                                            change.consume()
                                        }
                                    } else if (change.previousPressed && change.id !in tracing) {
                                        // Une paume posée longtemps à côté d'un autre doigt n'est pas un appui.
                                        val resting = downs.size > 1 && change.uptimeMillis - down.uptimeMillis > RESTING_MS
                                        if (!resting) stepByTapAt(change.position, w, h)
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            touching = false
                        }
                    }
                },
        ) {
            if (display != null) drawWritingLines()
            for (stroke in strokes) drawLetterStroke(stroke, TracingLane, width = 36.dp)
            if (active != null) drawDashedStroke(active)
            for (stroke in if (completed) strokes else strokes.take(activeStrokeIdx)) {
                drawLetterStroke(stroke, if (completed) c.green else c.blue, width = 22.dp)
            }
            if (active != null && activePointIdx > 0) drawLetterStroke(active.take(activePointIdx + 1), c.blue, width = 22.dp)
        }
        // Le point qui bat et la main ont leur propre calque : la lettre n'est pas redessinée à chaque image.
        if (active != null) {
            Canvas(Modifier.fillMaxSize().graphicsLayer {}) {
                val index = activePointIdx.coerceIn(0, active.lastIndex)
                drawTarget(active, index, pulse = pulse?.value ?: 1f, scale = nudgeScale.value)
                if (demo.value >= 0f) drawGuidingHand(hand, active, index, demo.value)
            }
        }

        // Petit modèle de la lettre ou du digramme dans le coin haut gauche
        if (display != null) Box(
            Modifier
                .align(Alignment.TopStart)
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

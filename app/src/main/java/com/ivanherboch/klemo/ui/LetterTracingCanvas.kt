package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.StrokePoint
import com.ivanherboch.klemo.data.LetterStyle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Ardoise de tracé tactile pour tout l'alphabet (A–Z) et les digrammes :
 * - Guide géométrique issu directement de [LetterStrokes.strokesFor] (alignement parfait tracé/validation).
 * - Repère anti-miroir visuel sur `b, d, p, q` (barre droite en vert d'eau doux, ventre en bleu ciel).
 * - Ligne de sous-sol discrète si la lettre descend (`g, j, p, q, y`).
 * - Flèche directionnelle dans le point orange pour montrer immédiatement le sens du tracé.
 * - Double interaction : glisser au doigt (tolérance 48 dp) OU toucher près du point orange (68 dp).
 * - Un appui loin du point orange fait rebondir le repère sans valider la lettre par erreur.
 * - Respecte « Supprimer les animations ».
 */
@Composable
fun LetterTracingCanvas(
    graphemeId: String,
    display: String,
    letterStyle: LetterStyle,
    completed: Boolean,
    onStrokeCompleted: () -> Unit,
    onLetterCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val animEnabled = rememberAnimationsEnabled()
    val uppercase = letterStyle == LetterStyle.UPPERCASE
    val strokes = remember(graphemeId, letterStyle) { LetterStrokes.strokesFor(graphemeId, uppercase) }
    val stemIdx = remember(graphemeId, letterStyle) { LetterStrokes.stemStrokeIndex(graphemeId, uppercase) }
    val hasDescender = remember(strokes) { strokes.any { s -> s.any { it.y > 0.83f } } }

    var activeStrokeIdx by remember(graphemeId, letterStyle) { mutableIntStateOf(0) }
    var activePointIdx by remember(graphemeId, letterStyle) { mutableIntStateOf(0) }
    var nudgeCount by remember(graphemeId, letterStyle) { mutableIntStateOf(0) }
    val nudgeScale = remember(graphemeId, letterStyle) { Animatable(1f) }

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
        ).value
    } else 1.0f

    val density = LocalDensity.current
    val tolerancePx = with(density) { 48.dp.toPx() }
    val tapTolerancePx = with(density) { 68.dp.toPx() }
    val shape = RoundedCornerShape(KlemoRadius.Card)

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
        var advanced = false
        while (idx < pts.size) {
            val target = Offset(pts[idx].x * width, pts[idx].y * height)
            val dist = hypot(pos.x - target.x, pos.y - target.y)
            if (dist <= tolerancePx) {
                idx++
                advanced = true
            } else {
                break
            }
        }
        if (advanced) {
            if (idx >= pts.size) {
                advanceTo(activeStrokeIdx + 1, 0)
            } else {
                advanceTo(activeStrokeIdx, idx)
            }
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

    Box(
        modifier
            .shadow(5.dp, shape)
            .clip(shape)
            .background(Color.White)
            .border(4.dp, if (completed) c.green else c.outline, shape)
            .semantics {
                contentDescription = if (completed) {
                    "Lettre $display tracée"
                } else {
                    "Trace la lettre $display avec ton doigt, ou touche le point orange"
                }
            },
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(graphemeId, letterStyle, completed) {
                    if (completed) return@pointerInput
                    detectTapGestures { offset ->
                        stepByTapAt(offset, size.width.toFloat(), size.height.toFloat())
                    }
                }
                .pointerInput(graphemeId, letterStyle, completed) {
                    if (completed) return@pointerInput
                    detectDragGestures(
                        onDragStart = { start -> stepByDrag(start, size.width.toFloat(), size.height.toFloat()) },
                        onDrag = { change, _ ->
                            change.consume()
                            stepByDrag(change.position, size.width.toFloat(), size.height.toFloat())
                        },
                    )
                },
        ) {
            val w = size.width
            val h = size.height

            // Lignes d'écriture scolaires très douces (ciel, médiane/herbe, terre, et sous-sol si jambage)
            drawLine(Color(0xFFE0F2FE), Offset(24.dp.toPx(), h * 0.18f), Offset(w - 24.dp.toPx(), h * 0.18f), strokeWidth = 2.dp.toPx())
            if (uppercase) {
                drawLine(Color(0xFFE2E8F0), Offset(24.dp.toPx(), h * 0.49f), Offset(w - 24.dp.toPx(), h * 0.49f), strokeWidth = 2.dp.toPx())
            } else {
                drawLine(Color(0xFFDCFCE7), Offset(24.dp.toPx(), h * 0.38f), Offset(w - 24.dp.toPx(), h * 0.38f), strokeWidth = 2.dp.toPx())
            }
            drawLine(Color(0xFFCBD5E1), Offset(24.dp.toPx(), h * 0.80f), Offset(w - 24.dp.toPx(), h * 0.80f), strokeWidth = 3.dp.toPx())
            if (hasDescender) {
                drawLine(Color(0xFFE2E8F0), Offset(24.dp.toPx(), h * 0.93f), Offset(w - 24.dp.toPx(), h * 0.93f), strokeWidth = 2.dp.toPx())
            }

            fun toPath(pts: List<StrokePoint>, limit: Int = pts.size): Path = Path().apply {
                val n = limit.coerceAtMost(pts.size)
                if (n <= 0) return@apply
                moveTo(pts[0].x * w, pts[0].y * h)
                for (i in 1 until n) {
                    lineTo(pts[i].x * w, pts[i].y * h)
                }
                if (n == 1) lineTo(pts[0].x * w + 0.1f, pts[0].y * h + 0.1f)
            }

            // 1. Chemin large très doux (barre droite vert d'eau sur b/d/p/q comme repère anti-miroir)
            strokes.forEachIndexed { idx, s ->
                val guideColor = if (stemIdx != null && idx == stemIdx) Color(0xFFCCFBF1) else Color(0xFFDCEEFF)
                drawPath(
                    path = toPath(s),
                    color = guideColor,
                    style = Stroke(width = 36.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // 2. Trait actif en pointillés discrets
            if (!completed && activeStrokeIdx < strokes.size) {
                drawPath(
                    path = toPath(strokes[activeStrokeIdx]),
                    color = Color(0xFF93C5FD),
                    style = Stroke(
                        width = 3.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 10.dp.toPx())),
                    ),
                )
            }

            // 3. Traits terminés (bleu profond ou vert une fois la lettre finie)
            val doneColor = if (completed) Color(0xFF237A36) else Color(0xFF0369A1)
            val doneCount = if (completed) strokes.size else activeStrokeIdx
            for (i in 0 until doneCount) {
                drawPath(
                    path = toPath(strokes[i]),
                    color = doneColor,
                    style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // 4. Progression sur le trait actif
            if (!completed && activeStrokeIdx < strokes.size && activePointIdx > 0) {
                drawPath(
                    path = toPath(strokes[activeStrokeIdx], activePointIdx + 1),
                    color = Color(0xFF0369A1),
                    style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // 5. Repère orange pulsant avec flèche directionnelle blanche
            if (!completed && activeStrokeIdx < strokes.size) {
                val pts = strokes[activeStrokeIdx]
                val curIdx = activePointIdx.coerceIn(0, pts.lastIndex)
                val nextPt = pts[curIdx]
                val center = Offset(nextPt.x * w, nextPt.y * h)
                val dotScale = nudgeScale.value
                drawCircle(Color(0x33FF9F1C), radius = 26.dp.toPx() * pulse * dotScale, center = center)
                drawCircle(Color(0xFFFF9F1C), radius = 17.dp.toPx() * dotScale, center = center)

                val lookAhead = pts[(curIdx + 2).coerceAtMost(pts.lastIndex)]
                val dx = (lookAhead.x - nextPt.x) * w
                val dy = (lookAhead.y - nextPt.y) * h
                if (hypot(dx, dy) > 4f && pts.size > 3) {
                    val angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                    rotate(degrees = angleDeg, pivot = center) {
                        val r = 6.dp.toPx()
                        val arrow = Path().apply {
                            moveTo(center.x - r * 0.6f, center.y - r)
                            lineTo(center.x + r * 0.9f, center.y)
                            lineTo(center.x - r * 0.6f, center.y + r)
                        }
                        drawPath(
                            arrow,
                            color = Color.White,
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                } else {
                    drawCircle(Color.White, radius = 5.5.dp.toPx(), center = center)
                }
            }
        }

        // Petit modèle de la lettre ou du digramme dans le coin haut gauche
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .widthIn(min = 48.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.bg)
                .border(2.dp, c.outline, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = formatForStyle(display, letterStyle),
                fontFamily = fontForStyle(letterStyle),
                fontSize = if (display.length >= 2) 22.sp else 26.sp,
                fontWeight = FontWeight.Bold,
                color = c.text,
            )
        }
    }
}

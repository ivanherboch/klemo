package com.ivanherboch.klemo.feature.slate

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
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
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.CursiveStrokes
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.StrokeTrack
import com.ivanherboch.klemo.ui.SlateGold
import com.ivanherboch.klemo.ui.SlateInk
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.drawInk
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import com.ivanherboch.klemo.ui.rememberIdle
import com.ivanherboch.klemo.ui.woodenSlate
import com.ivanherboch.klemo.ui.writeFreely
import kotlinx.coroutines.delay

private const val MODEL_STAYS_MS = 1_600L

/**
 * L'ardoise où l'on écrit librement, au doigt.
 * [model] : ce que Léo y trace à la craie pâle, en capitale ou en [cursive] (voir [LetterStrokes] et [CursiveStrokes]), chaque fois que [shows] augmente ou quand l'enfant hésite depuis [hesitationMs].
 * Son tracé s'efface ensuite, sauf si [stays] : l'enfant peut alors repasser dessus.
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
        if (model != null && (stays || (!touching && ink.isEmpty))) Model(model, cursive, key = shows to hesitating, visible = shows > 0 || hesitating, stays = stays)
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
    }
}

/** Léo écrit [sign] trait après trait, à la craie pâle, puis le modèle s'efface : l'enfant l'écrit de mémoire. */
@Composable
private fun Model(sign: String, cursive: Boolean, key: Any, visible: Boolean, stays: Boolean) {
    val animate = rememberAnimationsEnabled()
    val tracks = remember(sign, cursive) { (if (cursive) CursiveStrokes.modelFor(sign).strokes else LetterStrokes.strokesFor(sign)).map(::StrokeTrack) }
    val length = remember(tracks) { tracks.sumOf { it.length.toDouble() }.toFloat() }
    val drawn = remember(tracks, key) { Animatable(0f) }
    val chalk = remember(tracks, key) { Animatable(if (visible) 1f else 0f) }
    LaunchedEffect(tracks, key) {
        if (!visible) return@LaunchedEffect
        if (animate) drawn.animateTo(length, tween((length * 900).toInt())) else drawn.snapTo(length)
        if (stays) return@LaunchedEffect
        delay(MODEL_STAYS_MS)
        if (animate) chalk.animateTo(0f, tween(600)) else chalk.snapTo(0f)
    }
    val path = remember { Path() }
    // Un seul calque pâle : les traits qui se croisent n'y paraissent pas plus clairs.
    Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = 0.34f * chalk.value }) {
        if (drawn.value == 0f) return@Canvas
        val side = size.minDimension
        inset((size.width - side) / 2f, (size.height - side) / 2f) {
            var left = drawn.value
            for (track in tracks) {
                if (left <= 0f) break
                drawInk(path, track, left.coerceAtMost(track.length), Color.White, width = if (cursive) 14.dp else 22.dp)
                left -= track.length
            }
        }
    }
}

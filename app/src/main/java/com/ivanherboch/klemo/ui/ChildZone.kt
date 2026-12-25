package com.ivanherboch.klemo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.delay

/** Un doigt de 4 ans tremble et glisse : il faut un vrai mouvement pour que ce ne soit plus un appui. */
private const val TOUCH_SLOP_FACTOR = 2.5f

/** Les écrans enfant tiennent sans défilement : au-delà, les lettres sortiraient de leurs cartes. */
private const val MAX_CHILD_FONT_SCALE = 1.15f

/**
 * Réglages tactiles et visuels de la zone enfant :
 * - tolérance de mouvement agrandie, pour qu'un appui tremblant reste un appui ;
 * - police système plafonnée (les lettres y sont déjà très grandes). L'Espace parents n'est pas concerné.
 */
@Composable
fun ChildZone(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val capped = remember(density) {
        Density(density.density, density.fontScale.coerceAtMost(MAX_CHILD_FONT_SCALE))
    }
    CompositionLocalProvider(LocalDensity provides capped) {
        SlideTolerance(LocalViewConfiguration.current.touchSlop * TOUCH_SLOP_FACTOR, content)
    }
}

/** Dans [content], un doigt posé peut glisser de [slop] pixels : tant qu'il n'est pas allé plus loin, c'est un appui. */
@Composable
internal fun SlideTolerance(slop: Float, content: @Composable () -> Unit) {
    val base = LocalViewConfiguration.current
    val tolerant = remember(base, slop) {
        object : ViewConfiguration by base {
            override val touchSlop: Float get() = slop
        }
    }
    CompositionLocalProvider(LocalViewConfiguration provides tolerant, content = content)
}

/** Signale chaque doigt posé ou levé, et de temps en temps celui qui glisse si [moving], sans jamais prendre l'appui aux boutons. */
fun Modifier.onAnyTouch(moving: Boolean = false, onTouch: () -> Unit): Modifier = pointerInput(onTouch) {
    awaitPointerEventScope {
        var toldAt = 0L
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val now = event.changes.firstOrNull()?.uptimeMillis ?: continue
            if (event.changes.any { it.changedToDownIgnoreConsumed() || it.changedToUpIgnoreConsumed() } || (moving && now - toldAt >= SLIDE_MS)) {
                toldAt = now
                onTouch()
            }
        }
    }
}

/** Un doigt qui glisse envoie une centaine de signaux par seconde : quelques-uns suffisent. */
private const val SLIDE_MS = 250L

/** Vrai quand il ne s'est rien passé pendant [delayMs] ; repart de zéro dès que [key] change. */
@Composable
fun rememberIdle(key: Any?, delayMs: Long, enabled: Boolean = true): Boolean {
    var idle by remember(key, enabled) { mutableStateOf(false) }
    LaunchedEffect(key, enabled) {
        if (enabled) {
            delay(delayMs)
            idle = true
        }
    }
    return idle
}

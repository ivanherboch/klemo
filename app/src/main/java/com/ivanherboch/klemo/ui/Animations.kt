package com.ivanherboch.klemo.ui

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/** Faux si le système a désactivé les animations (« Supprimer les animations »). */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }.getOrDefault(true)
    }
}

/** Entre deux images d'un mouvement lent : une trentaine par seconde. */
private const val CALM_FRAME_MS = 28L

/**
 * Le temps qui passe, en millisecondes, pour ce qui bouge doucement et sans fin : la queue de Léo, le bouton vert qui respire. Une tablette affiche jusqu'à
 * cent vingt images par seconde ; ces mouvements-là n'en ont pas besoin, et l'appareil se repose entre deux.
 * À lire dans un dessin ou un calque, jamais pendant la composition. Nul si Android supprime les animations.
 */
@Composable
internal fun rememberCalmTime(): State<Long>? {
    if (!rememberAnimationsEnabled()) return null
    return produceState(0L) {
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) {
            delay(CALM_FRAME_MS)
            value = withInfiniteAnimationFrameMillis { it } - start
        }
    }
}

/** Un va-et-vient adouci, de 0 à 1 en [halfMs], puis de 1 à 0. */
internal fun Long.sway(halfMs: Int): Float {
    val at = this % (2L * halfMs) / halfMs.toFloat()
    return FastOutSlowInEasing.transform(if (at > 1f) 2f - at else at)
}

/** Un dessin animé, dans son propre calque : sans lui, tout l'écran autour serait redessiné à chaque image. */
@Composable
internal fun LivelyCanvas(modifier: Modifier = Modifier, onDraw: DrawScope.() -> Unit) = Canvas(modifier.graphicsLayer {}, onDraw)

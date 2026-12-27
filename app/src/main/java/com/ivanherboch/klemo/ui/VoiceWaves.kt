package com.ivanherboch.klemo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

/** Le temps qu'une onde met à s'éloigner, en millisecondes. */
private const val WAVE_MS = 1_500L
private const val WAVES = 3

/** La voix de Léo, comme on la dessine à l'école : de petites ondes qui partent de sa bouche, des deux côtés. Immobiles si Android supprime les animations. */
@Composable
internal fun VoiceWaves(modifier: Modifier = Modifier) {
    val time = rememberCalmTime()
    LivelyCanvas(modifier) {
        val mouth = Offset(size.width / 2f, size.height * 0.45f)
        val line = Stroke(size.width * 0.035f, cap = StrokeCap.Round)
        val gone = time?.value?.let { it % WAVE_MS / WAVE_MS.toFloat() } ?: 0.5f
        for (wave in 0 until WAVES) {
            val far = (gone + wave) / WAVES
            val radius = size.width * (0.44f + 0.22f * far)
            // Elle naît et s'efface doucement : rien ne clignote.
            val ink = Color.White.copy(alpha = 0.9f * (1f - far) * (far * 6f).coerceAtMost(1f))
            for (side in listOf(-28f, 152f)) drawArc(ink, side, 56f, useCenter = false, topLeft = mouth - Offset(radius, radius), size = Size(2f * radius, 2f * radius), style = line)
        }
    }
}

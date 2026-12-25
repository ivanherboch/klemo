package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.icons.Play

/** Le tour blanc du bouton et l'épaisseur de sa tranche, en part de sa hauteur. */
private const val RIM = 0.075f
private const val DEPTH = 0.055f

/** Le vert du galet : clair là où la lumière tombe, puis franc, puis le vert « jouer » de toute l'application au bord. */
private val PlayGreenLight = Color(0xFF5CC873)
private val PlayGreen = Color(0xFF2FA35A)

/** Une onde part du bouton, s'élargit et s'efface. */
private const val WAVE_MS = 3_200L

/**
 * La flèche verte, ce que l'enfant touche le plus : un galet vert dans son tour blanc, éclairé d'en haut, et une grosse flèche potelée. Rond quand il est aussi
 * large que haut, allongé sinon.
 * [inviting] : il « respire » et des ondes en partent doucement, c'est l'action à faire. [showHand] : la main le montre.
 */
@Composable
fun HeroPlayButton(
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Jouer tout de suite avec Léo",
    inviting: Boolean = false,
    showHand: Boolean = false,
) {
    val time = if (inviting) rememberCalmTime() else null
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    Box(modifier.height(height)) {
        if (inviting) LivelyCanvas(Modifier.fillMaxSize()) { waves(time?.value ?: (WAVE_MS / 3)) }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val breath = 1f + 0.025f * (time?.value?.sway(1_600) ?: 0f)
                    scaleX = breath
                    scaleY = breath
                }
                .squish(source)
                .thick(PillShape, height * DEPTH, KlemoPlayEdge)
                .clip(PillShape)
                .background(Color.White)
                .clickable(interactionSource = source, indication = ripple(color = Color.White), role = Role.Button) {
                    fb?.key()
                    onClick()
                }
                .semantics { this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) { pebble() }
            // L'ombre de la flèche, puis la flèche : elle est posée sur le galet.
            val arrow = Modifier.size(height * 0.66f)
            Icon(Icons.Rounded.Play, contentDescription = null, tint = KlemoGreen.deep(0.28f), modifier = arrow.offset(y = height * 0.022f))
            Icon(Icons.Rounded.Play, contentDescription = null, tint = Color.White, modifier = arrow)
        }
        if (showHand) {
            val side = if (LocalLeftHanded.current) -1 else 1
            HandHint(Modifier.align(Alignment.BottomCenter).offset(x = height * 0.24f * side, y = 26.dp), size = 72.dp)
        }
    }
}

/** Une forme aux bouts ronds, en retrait de [inset] (négatif, elle déborde) et relevée de [lift] par le bas. */
private fun DrawScope.pill(brush: Brush, inset: Float, lift: Float = 0f, alpha: Float = 1f, style: DrawStyle = Fill) {
    val box = Size(size.width - inset * 2, size.height - inset * 2 - lift)
    drawRoundRect(brush, Offset(inset, inset), box, CornerRadius(box.height / 2), alpha, style)
}

/** Le galet vert : sa tranche à l'ombre, sa face bombée, plus claire en haut à gauche, et un filet de lumière au bord. */
private fun DrawScope.pebble() {
    val rim = size.height * RIM
    val lip = size.height * 0.035f
    pill(SolidColor(KlemoGreen.deep(0.22f)), rim)
    val light = Offset(size.width * 0.38f, size.height * 0.24f)
    pill(Brush.radialGradient(0f to PlayGreenLight, 0.5f to PlayGreen, 1f to KlemoGreen, center = light, radius = size.width * 0.78f), rim, lip)
    val line = size.height * 0.014f
    pill(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.55f), 0.5f to Color.White.copy(alpha = 0f)), rim + line * 1.6f, lip, style = Stroke(line, cap = StrokeCap.Round))
}

/** Deux ondes blanches, l'une après l'autre. */
private fun DrawScope.waves(now: Long) {
    for (delay in listOf(0L, WAVE_MS / 2)) {
        val at = (now + delay) % WAVE_MS / WAVE_MS.toFloat()
        pill(SolidColor(Color.White), inset = -size.height * 0.15f * at, alpha = 0.5f * (1f - at))
    }
}

package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DrumBody = Color(0xFFE4573D)
private val DrumRim = Color(0xFFFFC940)
private val DrumSkin = Color(0xFFFFFFFF)

/** Le rond qui vaut une syllabe, sur le tambour comme sur les cartes à compter. */
val SyllableDot = Color(0xFFE4573D)

/** Le tambour des jeux d'oreille, en aplats. À dessiner dans un cadre un peu plus large que haut (6 pour 5). */
@Composable
fun DrumPicture(modifier: Modifier = Modifier) = Canvas(modifier) { drum() }

private fun DrawScope.drum() {
    val rim = size.height * 0.065f
    val skin = Size(size.width - rim, size.height * 0.42f)
    val top = Rect(Offset(rim / 2f, rim / 2f), skin)
    val drop = size.height - skin.height - rim
    val bottom = top.translate(0f, drop)

    fun sides() = Path().apply {
        moveTo(top.left, top.center.y)
        lineTo(bottom.left, bottom.center.y)
        arcTo(bottom, 180f, -180f, forceMoveTo = false)
        lineTo(top.right, top.center.y)
        close()
    }
    drawPath(sides(), DrumBody)

    // Cordes en zigzag, qui suivent l'arrondi du tambour.
    val cords = Path()
    val turns = 8
    for (i in 1 until turns) {
        val angle = PI * (1.0 - i.toDouble() / turns)
        val edge = if (i % 2 == 0) top else bottom
        val x = edge.center.x + (edge.width / 2f) * cos(angle).toFloat()
        val y = edge.center.y + (edge.height / 2f) * sin(angle).toFloat()
        if (i == 1) cords.moveTo(x, y) else cords.lineTo(x, y)
    }
    drawPath(cords, DrumSkin, style = Stroke(rim * 0.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    drawArc(DrumRim, 0f, 180f, useCenter = false, topLeft = bottom.topLeft, size = bottom.size, style = Stroke(rim))
    drawOval(DrumSkin, top.topLeft, top.size)
    drawOval(DrumRim, top.topLeft, top.size, style = Stroke(rim))
}

/** [count] ronds alignés : autant que de syllabes. */
@Composable
fun SyllableDots(count: Int, size: Dp, gap: Dp, modifier: Modifier = Modifier) = Row(
    modifier,
    horizontalArrangement = Arrangement.spacedBy(gap),
    verticalAlignment = Alignment.CenterVertically,
) {
    repeat(count) { Box(Modifier.size(size).clip(CircleShape).background(SyllableDot)) }
}

/** Le jeu en petit, pour la carte de l'accueil : deux ronds au-dessus du tambour. */
@Composable
fun DrumArt(modifier: Modifier = Modifier) = FitInside(modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SyllableDots(2, size = 22.dp, gap = 14.dp)
        DrumPicture(Modifier.size(width = 132.dp, height = 110.dp))
    }
}

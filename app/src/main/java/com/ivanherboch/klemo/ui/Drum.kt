package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DrumBody = Color(0xFFE64A3F)
private val DrumRim = Color(0xFFFFC940)

/** Le rond qui vaut une syllabe, sur le tambour comme sur les cartes à compter. */
val SyllableDot = Color(0xFFE64A3F)

/** Le tambour des jeux d'oreille, en bois peint et cerclé d'or. À dessiner dans un cadre un peu plus large que haut (6 pour 5). */
@Composable
fun DrumPicture(modifier: Modifier = Modifier) = Canvas(modifier) { drum() }

private fun DrawScope.drum() {
    val rim = size.height * 0.075f
    val foot = size.height * 0.03f
    val skin = Size(size.width - rim, size.height * 0.4f)
    val top = Rect(Offset(rim / 2f, rim / 2f), skin)
    val bottom = top.translate(0f, size.height - skin.height - rim - foot)

    fun Rect.hoop(color: Color, down: Float) = translate(0f, down).let { drawArc(color, 0f, 180f, useCenter = false, topLeft = it.topLeft, size = it.size, style = Stroke(rim, cap = StrokeCap.Round)) }

    // La caisse est un cylindre : claire à gauche, à l'ombre sur les bords.
    val sides = Path().apply {
        moveTo(top.left, top.center.y)
        lineTo(bottom.left, bottom.center.y)
        arcTo(bottom, 180f, -180f, forceMoveTo = false)
        lineTo(top.right, top.center.y)
        close()
    }
    drawPath(sides, Brush.horizontalGradient(0f to DrumBody.deep(0.16f), 0.28f to DrumBody.lit(0.2f), 0.6f to DrumBody, 1f to DrumBody.deep(0.28f), startX = top.left, endX = top.right))

    // Cordes en zigzag, qui suivent l'arrondi du tambour, et leurs anneaux dorés.
    val cords = Path()
    val rings = mutableListOf<Offset>()
    val turns = 8
    for (i in 1 until turns) {
        val angle = PI * (1.0 - i.toDouble() / turns)
        val edge = if (i % 2 == 0) top.translate(0f, rim * 0.9f) else bottom.translate(0f, -rim * 0.4f)
        val knot = Offset(edge.center.x + (edge.width / 2f) * cos(angle).toFloat(), edge.center.y + (edge.height / 2f) * sin(angle).toFloat())
        if (i == 1) cords.moveTo(knot.x, knot.y) else cords.lineTo(knot.x, knot.y)
        if (i % 2 == 1) rings += knot
    }
    val cord = Stroke(rim * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    translate(top = rim * 0.16f) { drawPath(cords, DrumBody.deep(0.4f), style = cord) }
    drawPath(cords, Color.White, style = cord)

    bottom.hoop(DrumRim.deep(0.28f), foot)
    bottom.hoop(DrumRim, 0f)
    for (knot in rings) marble(DrumRim, knot, rim * 0.42f, shadow = false)

    // La peau, un peu creuse, dans son cerclage.
    top.hoop(DrumRim.deep(0.28f), rim * 0.55f)
    drawOval(Brush.verticalGradient(listOf(Color(0xFFE9E3D6), Color(0xFFFFFDF8)), top.top, top.bottom), top.topLeft, top.size)
    drawOval(DrumRim, top.topLeft, top.size, style = Stroke(rim))
    drawArc(Color.White, 200f, 70f, useCenter = false, topLeft = top.topLeft - Offset(0f, rim * 0.16f), size = top.size, alpha = 0.75f, style = Stroke(rim * 0.2f, cap = StrokeCap.Round))
}

/** [count] ronds alignés : autant que de syllabes. */
@Composable
fun SyllableDots(count: Int, size: Dp, gap: Dp, modifier: Modifier = Modifier) = Row(
    modifier,
    horizontalArrangement = Arrangement.spacedBy(gap),
    verticalAlignment = Alignment.CenterVertically,
) {
    repeat(count) { Canvas(Modifier.size(size)) { marble(SyllableDot, center, this.size.minDimension / 2f) } }
}

/** Le jeu en petit, pour la carte de l'accueil : le tambour et ses deux baguettes. */
@Composable
fun DrumArt(modifier: Modifier = Modifier) = FitInside(modifier) {
    Box(Modifier.size(width = 148.dp, height = 144.dp)) {
        DrumPicture(Modifier.align(Alignment.BottomCenter).size(width = 136.dp, height = 113.dp))
        Canvas(Modifier.fillMaxSize()) {
            stick(from = Offset(size.width * 0.02f, size.height * 0.10f), to = Offset(size.width * 0.46f, size.height * 0.40f))
            stick(from = Offset(size.width * 0.98f, size.height * 0.02f), to = Offset(size.width * 0.60f, size.height * 0.36f))
        }
    }
}

/** Une baguette, de sa poignée [from] à sa boule [to]. */
private fun DrawScope.stick(from: Offset, to: Offset) {
    val width = size.width * 0.055f
    drawLine(Color(0xFF232A4D), from + Offset(0f, width * 0.9f), to + Offset(0f, width * 0.9f), width, StrokeCap.Round, alpha = 0.12f)
    drawLine(Wood.deep(0.16f), from, to, width, StrokeCap.Round)
    drawLine(WoodLight, from - Offset(0f, width * 0.2f), to - Offset(0f, width * 0.2f), width * 0.34f, StrokeCap.Round)
    marble(WoodLight, to, width * 1.15f, shadow = false)
}

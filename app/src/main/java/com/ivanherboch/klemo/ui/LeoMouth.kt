package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.ivanherboch.klemo.voice.LipShape
import com.ivanherboch.klemo.voice.Lips
import kotlin.math.exp

/**
 * La bouche de Léo à un instant. [half] : sa demi-largeur, dans le repère de Léo ; [open], [teeth] et [tongue] vont de 0 à 1 : la mâchoire descend,
 * les dents du haut se voient, la langue monte.
 */
internal data class Mouth(val half: Float, val open: Float, val teeth: Float = 0f, val tongue: Float = 0f)

/** La bouche grande ouverte de qui bâille ou croque, plus ou moins : [much], de 0 à 1. */
internal fun wideMouth(much: Float) = Mouth(half = 11f + 1.5f * much, open = 1.1f * much, tongue = 0.25f)

/** Ce que chaque forme demande à la bouche, et sa force : celle d'une consonne qui ferme les lèvres l'emporte sur les voyelles voisines. */
private class Pose(val mouth: Mouth, val force: Float)

private val POSES = LipShape.entries.map {
    when (it) {
        LipShape.REST -> Pose(Mouth(13f, 0f), 0.7f)
        LipShape.CLOSED -> Pose(Mouth(11.8f, 0f), 7f)
        LipShape.BITTEN -> Pose(Mouth(12.2f, 0.2f, teeth = 1f), 3f)
        LipShape.AH -> Pose(Mouth(13.4f, 1f, teeth = 0.3f, tongue = 0.25f), 1f)
        LipShape.EH -> Pose(Mouth(14.4f, 0.68f, teeth = 0.55f, tongue = 0.35f), 1f)
        LipShape.EE -> Pose(Mouth(15.6f, 0.34f, teeth = 0.9f, tongue = 0.4f), 1.1f)
        LipShape.AW -> Pose(Mouth(10f, 0.84f, tongue = 0.2f), 1.1f)
        LipShape.OH -> Pose(Mouth(7.6f, 0.68f, tongue = 0.1f), 1.3f)
        LipShape.OO -> Pose(Mouth(5.6f, 0.46f), 1.5f)
        LipShape.UH -> Pose(Mouth(8.8f, 0.5f, tongue = 0.2f), 1f)
        LipShape.SH -> Pose(Mouth(7.4f, 0.4f, teeth = 0.9f), 1.6f)
        LipShape.SS -> Pose(Mouth(14f, 0.26f, teeth = 1f), 0.9f)
        LipShape.TONGUE -> Pose(Mouth(12.6f, 0.42f, teeth = 0.4f, tongue = 1f), 0.5f)
        LipShape.THROAT -> Pose(Mouth(12.4f, 0.5f, teeth = 0.2f, tongue = 0.3f), 0.4f)
    }
}

internal fun mouthOf(shape: LipShape): Mouth = POSES[shape.ordinal].mouth

/** Les lèvres précèdent un peu le son, comme chez tout le monde. */
private const val LEAD_MS = 30L

/** Combien de temps chaque son déborde sur ses voisins : la bouche glisse de l'un à l'autre, sans à-coups. */
private const val BLEND_MS = 30f
private const val NEIGHBOURS = 4

/** La bouche à l'instant [ms] : un mélange de ce que demandent les sons d'avant, de maintenant et d'après, le plus proche comptant le plus. */
internal fun Lips.mouthAt(ms: Long): Mouth {
    val at = ms + LEAD_MS
    val here = (at / Lips.STEP_MS).toInt()
    var half = 0f
    var open = 0f
    var teeth = 0f
    var tongue = 0f
    var total = 0f
    for (step in here - NEIGHBOURS..here + NEIGHBOURS) {
        val pose = POSES[this[step].ordinal]
        val away = ((step + 0.5f) * Lips.STEP_MS - at) / BLEND_MS
        val weight = pose.force * exp(-away * away)
        half += weight * pose.mouth.half
        open += weight * pose.mouth.open
        teeth += weight * pose.mouth.teeth
        tongue += weight * pose.mouth.tongue
        total += weight
    }
    return Mouth(half / total, open / total, teeth / total, tongue / total)
}

private const val MIDDLE = 120f

/** Le bas du trait qui descend de la truffe, et les coins des lèvres au repos. */
private const val LIPS_TOP = 132.8f

/** En dessous, les lèvres se touchent : un filet sombre donnerait l'air de parler sans jamais fermer la bouche. */
private const val SHUT = 0.09f

private val Lip = Color(0xFF39222F)
private val Tongue = Color(0xFFF28382)
private val Teeth = Color(0xFFFFFBF4)
private val Inside = Brush.verticalGradient(listOf(Color(0xFF3A1521), Color(0xFF7A2A38)), startY = 134f, endY = 152f)

/**
 * Dessine [mouth] sous la truffe : les deux arcs de son sourire de renard au-dessus, la mâchoire en dessous. Fermée, elle se confond avec le sourire
 * du modèle en 3D, qui prend sa place dès que Léo se tait.
 */
internal fun DrawScope.drawMouth(mouth: Mouth) {
    val h = mouth.half
    val open = if (mouth.open < SHUT) 0f else mouth.open
    // Plus la bouche s'arrondit, moins ses deux arcs sont profonds ; plus elle s'ouvre, plus la lèvre du haut se tend.
    val arcs = 5.7f * (0.2f + 0.8f * ((h - 5f) / 8f).coerceIn(0f, 1.1f)) * (1f - 0.35f * open.coerceAtMost(1f))
    val corner = LIPS_TOP + 0.1f + 1.4f * open
    val upper = Path().apply {
        moveTo(MIDDLE - h, corner)
        arcsTo(h, corner, arcs)
    }
    if (open > 0f) {
        val jaw = Path().apply {
            addPath(upper)
            jawBack(h, corner, arcs, depth = 3.5f + 14.5f * open, round = ((open - SHUT) / 0.2f).coerceIn(0f, 1f))
        }
        val bottom = corner + 3.5f + 14.5f * open
        drawPath(jaw, Inside)
        clipPath(jaw) {
            val tall = 5.5f + 3f * open
            drawOval(Tongue, Offset(MIDDLE - h * 0.72f, bottom - tall * (0.75f + 0.75f * mouth.tongue)), Size(h * 1.44f, tall * 2f))
            if (mouth.teeth > 0.05f) drawPath(upper, Teeth, style = Stroke(2.8f + 5.2f * mouth.teeth, join = StrokeJoin.Round))
        }
        drawPath(jaw, Lip, style = Stroke(1.9f, join = StrokeJoin.Round))
    }
    drawPath(upper, Lip, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(Lip, Offset(MIDDLE, 124.2f), Offset(MIDDLE, LIPS_TOP), strokeWidth = 2.6f, cap = StrokeCap.Round)
}

/** Du coin gauche au coin droit, la lèvre du haut : deux arcs qui se rejoignent sous la truffe. */
private fun Path.arcsTo(h: Float, corner: Float, arcs: Float) {
    val low = LIPS_TOP + arcs
    cubicTo(MIDDLE - 0.885f * h, corner + 0.4f * arcs, MIDDLE - 0.81f * h, low, MIDDLE - 0.615f * h, low)
    cubicTo(MIDDLE - 0.44f * h, low, MIDDLE - 0.27f * h, LIPS_TOP + 0.48f * arcs, MIDDLE, LIPS_TOP)
    cubicTo(MIDDLE + 0.27f * h, LIPS_TOP + 0.48f * arcs, MIDDLE + 0.44f * h, low, MIDDLE + 0.615f * h, low)
    cubicTo(MIDDLE + 0.81f * h, low, MIDDLE + 0.885f * h, corner + 0.4f * arcs, MIDDLE + h, corner)
}

/**
 * Du coin droit au coin gauche, la mâchoire, [depth] plus bas que les coins. [round] : à 0, elle suit la lèvre du haut et la bouche est fermée ;
 * à 1, c'est un demi-ovale.
 */
private fun Path.jawBack(h: Float, corner: Float, arcs: Float, depth: Float, round: Float) {
    val low = LIPS_TOP + arcs
    fun mix(shut: Float, wide: Float) = shut + (wide - shut) * round
    fun y(shut: Float, part: Float) = mix(shut, corner + part * depth)
    for (side in listOf(1f, -1f)) {
        val points = listOf(
            mix(0.885f, 1f) * h to y(corner + 0.4f * arcs, 0.308f),
            mix(0.81f, 0.858f) * h to y(low, 0.599f),
            0.615f * h to y(low, 0.788f),
            0.44f * h to y(low, 0.925f),
            mix(0.27f, 0.223f) * h to y(LIPS_TOP + 0.48f * arcs, 1f),
            0f to y(LIPS_TOP, 1f),
        ).map { (x, y) -> MIDDLE + side * x to y }
        // À droite on descend vers le menton ; à gauche on remonte, par les mêmes points à rebours.
        val path = if (side > 0f) points else points.dropLast(1).reversed() + (MIDDLE - h to corner)
        for ((a, b, c) in path.chunked(3)) cubicTo(a.first, a.second, b.first, b.second, c.first, c.second)
    }
}

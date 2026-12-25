package com.ivanherboch.klemo.ui

import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import com.ivanherboch.klemo.R
import kotlin.math.sqrt

// Léo le renardeau : une peluche modelée en 3D (scripts/dessins/leo.py), éclairée d'en haut à gauche, et découpée en calques qui bougent chacun de leur côté.
// Repère de 240 × 240, comme les parties à toucher de LeoGames.kt.

private const val LEO_SIDE = 240f

/** Un calque de Léo et la place qu'il occupe dans son repère, telle que l'écrit `scripts/dessins/exporter.py`. */
internal enum class LeoPiece(@DrawableRes val res: Int, val x: Float, val y: Float, val width: Float, val height: Float) {
    TAIL(R.drawable.leo_queue, 128.64f, 113.76f, 104.88f, 126.24f),
    BODY(R.drawable.leo_corps, 61.44f, 129.12f, 117.60f, 107.52f),
    BODY_CHEERING(R.drawable.leo_corps_fete, 15.12f, 129.12f, 209.28f, 107.52f),
    BODY_PYJAMAS(R.drawable.leo_corps_pyjama, 62.16f, 133.68f, 115.68f, 102.96f),
    BOOTS(R.drawable.leo_bottes, 80.16f, 198.96f, 79.68f, 37.44f),
    HEAD(R.drawable.leo_tete, 31.68f, 16.08f, 177.60f, 140.64f),
    HEAD_EYELIDS(R.drawable.leo_tete_paupieres, 31.68f, 16.08f, 177.60f, 140.64f),
    EYES(R.drawable.leo_yeux, 72.24f, 79.44f, 95.52f, 36.00f),
    EYES_LAUGHING(R.drawable.leo_yeux_rient, 72.48f, 90.00f, 95.04f, 15.60f),
    EYES_ASLEEP(R.drawable.leo_yeux_dorment, 71.52f, 94.56f, 96.96f, 14.16f),
    SMILE(R.drawable.leo_sourire, 105.36f, 122.16f, 29.28f, 18.72f),
    MOUTH(R.drawable.leo_bouche, 106.80f, 130.08f, 26.40f, 18.72f),
}

// Les yeux grands ouverts : leurs centres, leur bas, leur hauteur et leur demi-largeur.
private val EYE_CENTERS = listOf(87f, 153f)
private const val EYES_BOTTOM = 115.5f
private const val EYE_HEIGHT = 37f
private const val EYE_HALF_WIDTH = 15.6f

private val Lash = Color(0xFF35232E)
private val GroundShade = Brush.radialGradient(listOf(Color(0x40202B3A), Color(0x00202B3A)), center = Offset.Zero, radius = 70f)

/** Lit d'avance, hors du fil de l'écran, tout ce qui compose Léo. */
internal fun prepareLeo() {
    for (piece in LeoPiece.entries) Renders[piece.res]
}

private fun DrawScope.piece(piece: LeoPiece) = render(Renders[piece.res], piece.x, piece.y, piece.width, piece.height)

/**
 * Dessine Léo sur toute la surface. [eyesOpen] et [mouthOpen] vont de 0 (fermé) à 1 (grand ouvert) ;
 * [wag] penche la queue, en degrés ; [cheering] : bras levés et yeux rieurs. [pyjamas] et [boots] : ce qu'il porte.
 */
internal fun DrawScope.drawLeo(eyesOpen: Float, mouthOpen: Float, wag: Float, cheering: Boolean, pyjamas: Boolean = false, boots: Boolean = false) {
    scale(size.minDimension / LEO_SIDE, pivot = Offset.Zero) {
        // Son ombre, écrasée au sol.
        withTransform({
            translate(122f, 231f)
            scale(1f, 0.13f, Offset.Zero)
        }) { drawCircle(GroundShade, radius = 70f, center = Offset.Zero) }
        rotate(wag, pivot = Offset(144f, 214f)) { piece(LeoPiece.TAIL) }
        piece(if (pyjamas) LeoPiece.BODY_PYJAMAS else if (cheering) LeoPiece.BODY_CHEERING else LeoPiece.BODY)
        if (boots) piece(LeoPiece.BOOTS)
        when {
            cheering -> face(LeoPiece.EYES_LAUGHING)
            eyesOpen < 0.05f -> face(LeoPiece.EYES_ASLEEP)
            eyesOpen < 1f -> drowsyFace(eyesOpen)
            else -> {
                piece(LeoPiece.HEAD)
                piece(LeoPiece.EYES)
            }
        }
        if (mouthOpen > 0.15f) {
            scale(1f, mouthOpen, pivot = Offset(120f, 132f)) { piece(LeoPiece.MOUTH) }
        } else {
            piece(LeoPiece.SMILE)
        }
    }
}

/** Une tête sans yeux ouverts, et le trait qui les remplace. */
private fun DrawScope.face(eyes: LeoPiece) {
    piece(LeoPiece.HEAD_EYELIDS)
    piece(eyes)
}

/**
 * Des yeux à demi fermés, ouverts de [open] : ils s'aplatissent vers le bas, et une paupière bombée couvre le reste.
 * Les cils tombent un peu vers les tempes : droits, ou penchés vers le museau, ils donneraient à Léo l'air fâché.
 */
private fun DrawScope.drowsyFace(open: Float) {
    piece(LeoPiece.HEAD_EYELIDS)
    val flat = 0.33f + 0.67f * open
    val lid = EYES_BOTTOM - EYE_HEIGHT * open
    val away = 1f - 2f * (EYES_BOTTOM - lid) / (EYE_HEIGHT * flat)
    val half = EYE_HALF_WIDTH * sqrt((1f - away * away).coerceAtLeast(0.3f)) + 1f
    val lashes = Path()
    val visible = Path()
    for ((x, temple) in EYE_CENTERS.zip(listOf(-1f, 1f))) {
        lashes.moveTo(x - temple * half, lid + 0.8f)
        lashes.quadraticTo(x, lid - 8f, x + temple * half, lid + 4.8f)
        visible.moveTo(x - temple * half, lid + 0.8f)
        visible.quadraticTo(x, lid - 8f, x + temple * half, lid + 4.8f)
        visible.lineTo(x + temple * 19f, lid + 4.8f)
        visible.lineTo(x + temple * 19f, EYES_BOTTOM + 8f)
        visible.lineTo(x - temple * 19f, EYES_BOTTOM + 8f)
        visible.lineTo(x - temple * 19f, lid + 0.8f)
        visible.close()
    }
    clipPath(visible) { scale(1f, flat, pivot = Offset(0f, EYES_BOTTOM)) { piece(LeoPiece.EYES) } }
    drawPath(lashes, Lash, style = Stroke(3.2f, cap = StrokeCap.Round))
}

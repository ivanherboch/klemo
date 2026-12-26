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

internal const val LEO_SIDE = 240f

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

    // Le musicien (scripts/dessins/musicien.py) : son corps sans bras, puis chaque patte avec ce qu'elle tient.
    BODY_ALONE(R.drawable.leo_corps_seul, 70.56f, 129.12f, 98.40f, 107.52f),
    LEFT_ARM(R.drawable.leo_bras_gauche, 61.68f, 149.52f, 35.04f, 53.76f),
    LISTENING_ARM(R.drawable.leo_ecoute, 143.28f, 65.28f, 78.48f, 115.92f),
    TRUMPET(R.drawable.leo_trompette, 64.80f, 116.40f, 162.72f, 73.92f),
    FLUTE(R.drawable.leo_flute, 59.52f, 130.32f, 120.96f, 78.00f),
    DRUM(R.drawable.leo_tambour, 80.64f, 172.08f, 78.72f, 61.92f),
    LEFT_STICK(R.drawable.leo_baguette_g, 51.60f, 151.20f, 63.36f, 34.80f),
    RIGHT_STICK(R.drawable.leo_baguette_d, 125.04f, 151.68f, 62.64f, 34.32f),
    BELL(R.drawable.leo_clochette, 143.04f, 127.20f, 79.92f, 61.44f),
    LEFT_MARACA(R.drawable.leo_maraca_g, 20.16f, 124.08f, 76.32f, 64.32f),
    RIGHT_MARACA(R.drawable.leo_maraca_d, 142.80f, 124.08f, 77.04f, 64.56f),
    WOOD_BLOCK(R.drawable.leo_bloc, 51.84f, 153.60f, 81.84f, 49.20f),
    MALLET(R.drawable.leo_maillet, 117.84f, 137.28f, 75.12f, 42.00f),
    PAW(R.drawable.leo_patte, 11.04f, 3.12f, 227.04f, 236.88f),
    CHALK_PAW(R.drawable.leo_patte_craie, 8.40f, 6.48f, 229.44f, 233.52f),
}

// Les yeux grands ouverts : leurs centres, leur bas, leur hauteur et leur demi-largeur.
private val EYE_CENTERS = listOf(87f, 153f)
private const val EYES_BOTTOM = 115.5f
private const val EYE_HEIGHT = 37f
private const val EYE_HALF_WIDTH = 15.6f

/** Là où la tête tourne. */
private val NECK = Offset(120f, 150f)

private val Lash = Color(0xFF35232E)
private val GroundShade = Brush.radialGradient(listOf(Color(0x40202B3A), Color(0x00202B3A)), center = Offset.Zero, radius = 70f)

/** Lit d'avance, hors du fil de l'écran, tout ce qui compose Léo. */
internal fun prepareLeo() {
    for (piece in LeoPiece.entries) Renders[piece.res]
}

internal fun DrawScope.piece(piece: LeoPiece) = render(Renders[piece.res], piece.x, piece.y, piece.width, piece.height)

/**
 * Dessine Léo sur toute la surface. [eyesOpen] va de 0 (fermés) à 1 (grands ouverts) ; [mouth] : sa bouche s'il parle ou bâille, sinon il sourit.
 * [wag] et [nod] penchent la queue et la tête, en degrés ; [cheering] : bras levés et yeux rieurs. [pyjamas] et [boots] : ce qu'il porte.
 * [performance] : l'instrument qu'il joue, ou sa patte à l'oreille.
 */
internal fun DrawScope.drawLeo(
    eyesOpen: Float,
    mouth: Mouth?,
    wag: Float = 0f,
    nod: Float = 0f,
    cheering: Boolean = false,
    pyjamas: Boolean = false,
    boots: Boolean = false,
    performance: Performance? = null,
) {
    scale(size.minDimension / LEO_SIDE, pivot = Offset.Zero) {
        // Son ombre, écrasée au sol.
        withTransform({
            translate(122f, 231f)
            scale(1f, 0.13f, Offset.Zero)
        }) { drawCircle(GroundShade, radius = 70f, center = Offset.Zero) }
        rotate(wag, pivot = Offset(144f, 214f)) { piece(LeoPiece.TAIL) }
        piece(
            when {
                performance != null -> LeoPiece.BODY_ALONE
                pyjamas -> LeoPiece.BODY_PYJAMAS
                cheering -> LeoPiece.BODY_CHEERING
                else -> LeoPiece.BODY
            },
        )
        if (boots) piece(LeoPiece.BOOTS)
        rotate(nod, pivot = NECK) {
            when {
                cheering -> face(LeoPiece.EYES_LAUGHING)
                eyesOpen < 0.05f -> face(LeoPiece.EYES_ASLEEP)
                eyesOpen < 1f -> drowsyFace(eyesOpen)
                else -> {
                    piece(LeoPiece.HEAD)
                    piece(LeoPiece.EYES)
                }
            }
            if (mouth != null) drawMouth(mouth) else piece(LeoPiece.SMILE)
        }
        performance?.draw(this)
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

package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

// Léo le renardeau : une peluche ronde, éclairée d'en haut à gauche, sans contour. Repère de 240 × 240, le même que ic_launcher_foreground.xml.

private const val LEO_SIDE = 240f

private val Coat = Color(0xFFF58634)
private val DarkCoat = Color(0xFFE06F1F)
private val Cream = Color(0xFFFFF1DE)
private val Night = Color(0xFF3A2A3F)
private val Collar = Color(0xFF2F62D9)
private val Key = Color(0xFFFFC940)
private val Cheek = Color(0xFFFF9C7A)
private val EarPink = Color(0xFFF7B29A)
private val Tongue = Color(0xFFF26D6D)

private fun shape(data: String): Path = PathParser().parsePathString(data).toPath()

private val SUIT_DOTS = listOf(94f to 176f, 146f to 176f, 90f to 198f, 108f to 206f, 132f to 206f, 150f to 198f, 101f to 188f, 139f to 188f)

/** Construit les formes de Léo d'avance, hors du fil de l'écran. */
internal fun prepareLeo() {
    LeoShapes.tail
}

/** Formes de Léo, construites une seule fois. */
private object LeoShapes {
    val tail = shape("M150 218C196 226 232 198 226 156C223 137 209 126 196 124C201 146 190 160 172 172C158 182 150 198 150 218Z")
    val tailTip = shape("M226 156C223 137 209 126 196 124C199 137 196.5 147 190 155.5C199 151.5 206 158 209 153C213 160 221 154 226 156Z")
    val body = shape("M120 142C92 142 78 170 78 196C78 216 88 226 104 226L136 226C152 226 162 216 162 196C162 170 148 142 120 142Z")
    val ears = shape(
        "M57 74C52 48 54 26 62 17C67 12 74 14 80 19C92 29 103 41 109 54Z" +
            "M183 74C188 48 186 26 178 17C173 12 166 14 160 19C148 29 137 41 131 54Z",
    )
    val earTips = shape(
        "M55.5 47C55 33 57 23 62 17C67 12 74 14 80 19C85 23.3 89.8 28 94 33C80 34 66 39 55.5 47Z" +
            "M184.5 47C185 33 183 23 178 17C173 12 166 14 160 19C155 23.3 150.2 28 146 33C160 34 174 39 184.5 47Z",
    )
    val collar = shape("M88 146C104 158 136 158 152 146L150 158C134 168 106 168 90 158Z")
    val head = shape("M120 40C76 40 44 64 44 98C44 130 80 153 120 153C160 153 196 130 196 98C196 64 164 40 120 40Z")
    val muzzle = shape("M44.3 102C66 92 102 98 120 124C138 98 174 92 195.7 102C193 132 158 153 120 153C82 153 47 132 44.3 102Z")
    val nose = shape("M110 118C110 113.5 130 113.5 130 118C130 123 123.5 128 120 128C116.5 128 110 123 110 118Z")
    val smile = shape("M106 133C108 139 117 139.5 120 134C123 139.5 132 139 134 133")
    val openMouth = shape("M109 134C113 131.5 127 131.5 131 134C131 142.5 126 147 120 147C114 147 109 142.5 109 134Z")
    val tongue = shape("M113.5 142.5C116 139.5 124 139.5 126.5 142.5C124.7 145.5 122.5 147 120 147C117.5 147 115.3 145.5 113.5 142.5Z")
    val happyEyes = shape("M79 101Q88 89 97 101M143 101Q152 89 161 101")
    val armsDown = shape("M86 172C77 181 75 190 81 199M154 172C163 181 165 190 159 199")
    val armsUp = shape("M88 176C68 172 54 160 50 146M152 176C172 172 186 160 190 146")
    val keyShaft = shape("M120 180L120 197M120 189L127 189M120 196L127 196")

    /** L'intérieur des oreilles, la mèche du front et la touffe du poitrail. */
    val earInsides = shape(
        "M66 66C62 50 62 36 66 29C78 34 90 44 97 56Z" +
            "M174 66C178 50 178 36 174 29C162 34 150 44 143 56Z",
    )
    val tuft = shape("M108 42C110 33 116 29 122 27C120 32 121 35 124 37C128 34 133 33 138 34C133 38 131 41 131 45C124 48 114 47 108 42Z")
    val chest = shape("M95 172C101 162 139 162 145 172C151 190 143 223 120 223C97 223 89 190 95 172Z")
    val whiskers = shape("M60 118L42 114M60 125L43 127M180 118L198 114M180 125L197 127")

    // Un éclairage par morceau, une fois pour toutes.
    val coatLight = Brush.radialGradient(0f to Coat.lit(0.26f), 0.55f to Coat, 1f to DarkCoat, center = Offset(92f, 62f), radius = 128f)
    val bodyLight = Brush.verticalGradient(listOf(DarkCoat.deep(0.08f), Coat, DarkCoat), startY = 150f, endY = 226f)
    val tailLight = Brush.linearGradient(listOf(Coat.lit(0.08f), DarkCoat.deep(0.12f)), Offset(214f, 130f), Offset(156f, 220f))
    val creamLight = Brush.verticalGradient(listOf(Color.White, Cream, Cream.deep(0.08f)), startY = 92f, endY = 156f)
    val cheekLight = listOf(70f, 170f).map { x -> Brush.radialGradient(listOf(Cheek.copy(alpha = 0.75f), Cheek.copy(alpha = 0f)), center = Offset(x, 123f), radius = 17f) }
}

/**
 * Dessine Léo sur toute la surface. [eyesOpen] et [mouthOpen] vont de 0 (fermé) à 1 (grand ouvert) ;
 * [wag] penche la queue, en degrés ; [cheering] : bras levés et yeux rieurs. [suit] : la couleur de son pyjama ; [boots] : celle de ses bottes.
 */
internal fun DrawScope.drawLeo(eyesOpen: Float, mouthOpen: Float, wag: Float, cheering: Boolean, suit: Color? = null, boots: Color? = null) {
    fun line(path: Path, color: Color, width: Float) =
        drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

    scale(size.minDimension / LEO_SIDE, pivot = Offset.Zero) {
        drawOval(Night, topLeft = Offset(66f, 223f), size = Size(124f, 14f), alpha = 0.12f)
        rotate(wag, pivot = Offset(152f, 216f)) {
            drawPath(LeoShapes.tail, LeoShapes.tailLight)
            drawPath(LeoShapes.tailTip, Cream)
        }
        drawPath(LeoShapes.body, LeoShapes.bodyLight)
        drawPath(LeoShapes.chest, Cream)
        if (suit != null) {
            drawPath(LeoShapes.body, Brush.verticalGradient(listOf(suit.lit(0.15f), suit, suit.deep(0.12f)), 150f, 226f))
            for ((x, y) in SUIT_DOTS) drawCircle(Color.White, 3.6f, Offset(x, y), alpha = 0.85f)
        }
        if (boots != null) for (x in listOf(99f, 141f)) {
            drawRoundRect(boots, Offset(x - 13f, 200f), Size(26f, 32f), CornerRadius(8f))
            drawRoundRect(boots.deep(0.2f), Offset(x - 16f, 222f), Size(32f, 12f), CornerRadius(6f))
            drawLine(Color.White, Offset(x - 9f, 206f), Offset(x + 9f, 206f), strokeWidth = 4f, cap = StrokeCap.Round, alpha = 0.8f)
        } else for (x in listOf(99f, 141f)) {
            drawLine(Night, Offset(x - 8f, 224.5f), Offset(x + 8f, 224.5f), strokeWidth = 16f, cap = StrokeCap.Round)
            for (toe in listOf(-4f, 4f)) drawLine(Color.White, Offset(x + toe, 226f), Offset(x + toe, 229f), strokeWidth = 2f, cap = StrokeCap.Round, alpha = 0.35f)
        }
        val arms = if (cheering) LeoShapes.armsUp else LeoShapes.armsDown
        line(arms, suit?.deep(0.1f) ?: DarkCoat, 14f)
        if (cheering) for (paw in listOf(Offset(50f, 146f), Offset(190f, 146f))) drawCircle(Night, 8.5f, paw)
        drawPath(LeoShapes.ears, Coat)
        drawPath(LeoShapes.earTips, Night)
        drawPath(LeoShapes.earInsides, EarPink)
        drawPath(LeoShapes.collar, Collar)
        drawPath(LeoShapes.tuft, Coat)
        drawPath(LeoShapes.head, LeoShapes.coatLight)
        drawPath(LeoShapes.muzzle, LeoShapes.creamLight)
        LeoShapes.cheekLight.forEachIndexed { i, light -> drawCircle(light, radius = 17f, center = Offset(if (i == 0) 70f else 170f, 123f)) }
        line(LeoShapes.whiskers, Night.copy(alpha = 0.28f), 2f)

        if (cheering) {
            line(LeoShapes.happyEyes, Night, 6f)
        } else {
            for (x in listOf(88f, 152f)) {
                scale(1f, eyesOpen.coerceAtLeast(0.12f), pivot = Offset(x, 99f)) {
                    drawOval(Night, topLeft = Offset(x - 9.5f, 86f), size = Size(19f, 24f))
                    drawCircle(Color.White, radius = 3.9f, center = Offset(x + 3f, 93f))
                    drawCircle(Color.White, radius = 1.9f, center = Offset(x - 3.4f, 103.5f), alpha = 0.8f)
                }
            }
        }
        drawPath(LeoShapes.nose, Night)
        drawOval(Color.White, topLeft = Offset(114f, 116.2f), size = Size(8f, 3f), alpha = 0.55f)
        if (mouthOpen > 0.15f) {
            scale(1f, mouthOpen, pivot = Offset(120f, 132f)) {
                drawPath(LeoShapes.openMouth, Night)
                drawPath(LeoShapes.tongue, Tongue)
            }
        } else {
            line(LeoShapes.smile, Night, 4f)
        }
        translate(top = 1.6f) {
            drawCircle(Key.deep(0.35f), radius = 8.5f, center = Offset(120f, 171f), style = Stroke(5f))
            line(LeoShapes.keyShaft, Key.deep(0.35f), 5f)
        }
        drawCircle(Key, radius = 8.5f, center = Offset(120f, 171f), style = Stroke(5f))
        line(LeoShapes.keyShaft, Key, 5f)
    }
}

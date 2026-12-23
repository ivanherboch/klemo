package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

// Léo le renardeau en papier découpé : des aplats, aucun contour. Repère de 240 × 240, le même que ic_launcher_foreground.xml.

private const val LEO_SIDE = 240f

private val Coat = Color(0xFFF58634)
private val DarkCoat = Color(0xFFE06F1F)
private val Cream = Color(0xFFFFF1DE)
private val Night = Color(0xFF3A2A3F)
private val Collar = Color(0xFF2F62D9)
private val Key = Color(0xFFFFC940)
private val Cheek = Color(0x8CFFB48A)
private val Tongue = Color(0xFFF26D6D)

private fun shape(data: String): Path = PathParser().parsePathString(data).toPath()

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
}

/**
 * Dessine Léo sur toute la surface. [eyesOpen] et [mouthOpen] vont de 0 (fermé) à 1 (grand ouvert) ;
 * [wag] penche la queue, en degrés ; [cheering] : bras levés et yeux rieurs.
 */
internal fun DrawScope.drawLeo(eyesOpen: Float, mouthOpen: Float, wag: Float, cheering: Boolean) {
    fun line(path: Path, color: Color, width: Float) =
        drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

    scale(size.minDimension / LEO_SIDE, pivot = Offset.Zero) {
        rotate(wag, pivot = Offset(152f, 216f)) {
            drawPath(LeoShapes.tail, DarkCoat)
            drawPath(LeoShapes.tailTip, Cream)
        }
        drawPath(LeoShapes.body, Coat)
        drawOval(Cream, topLeft = Offset(95f, 169f), size = Size(50f, 54f))
        for (x in listOf(99f, 141f)) {
            drawLine(Night, Offset(x - 7.5f, 224.5f), Offset(x + 7.5f, 224.5f), strokeWidth = 15f, cap = StrokeCap.Round)
        }
        line(if (cheering) LeoShapes.armsUp else LeoShapes.armsDown, DarkCoat, 14f)
        drawPath(LeoShapes.ears, Coat)
        drawPath(LeoShapes.earTips, Night)
        drawPath(LeoShapes.collar, Collar)
        drawPath(LeoShapes.head, Coat)
        drawPath(LeoShapes.muzzle, Cream)
        for (x in listOf(70f, 170f)) drawCircle(Cheek, radius = 9f, center = Offset(x, 122f))

        if (cheering) {
            line(LeoShapes.happyEyes, Night, 5.5f)
        } else {
            for (x in listOf(88f, 152f)) {
                scale(1f, eyesOpen.coerceAtLeast(0.12f), pivot = Offset(x, 99f)) {
                    drawOval(Night, topLeft = Offset(x - 7.5f, 88.5f), size = Size(15f, 19f))
                    drawCircle(Color.White, radius = 2.6f, center = Offset(x + 2.6f, 94f))
                }
            }
        }
        drawPath(LeoShapes.nose, Night)
        if (mouthOpen > 0.15f) {
            scale(1f, mouthOpen, pivot = Offset(120f, 132f)) {
                drawPath(LeoShapes.openMouth, Night)
                drawPath(LeoShapes.tongue, Tongue)
            }
        } else {
            line(LeoShapes.smile, Night, 4f)
        }
        drawCircle(Key, radius = 8.5f, center = Offset(120f, 171f), style = Stroke(5f))
        line(LeoShapes.keyShaft, Key, 5f)
    }
}

package com.ivanherboch.klemo.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Moment
import java.time.LocalDateTime

/** Ce que l'enfant voit aussi par la fenêtre : la saison, le jour ou la nuit. Rien à débloquer, rien n'est enregistré. */
@Immutable
data class Outside(val season: Moment, val night: Boolean = false) {
    companion object {
        fun at(now: LocalDateTime) = Outside(
            season = when (now.monthValue) {
                in 3..5 -> Moment.SPRING
                in 6..8 -> Moment.SUMMER
                in 9..11 -> Moment.AUTUMN
                else -> Moment.WINTER
            },
            night = now.hour !in 7..19,
        )
    }
}

/** Où Léo pose les pieds, en part de sa hauteur. */
private const val LEO_FEET = 0.93f

/** Le ciel (en haut, puis à l'horizon) et l'herbe (au loin, sous les pieds de Léo, puis en bas de l'écran). */
private class Palette(val high: Color, val low: Color, val far: Color, val near: Color, val foot: Color)

private fun paletteOf(outside: Outside): Palette {
    if (outside.night) {
        val snowy = outside.season == Moment.WINTER
        val field = if (snowy) Color(0xFF7F8FC0) else Color(0xFF4B7A78)
        return Palette(Color(0xFF232B5E), Color(0xFF5A66A8), field.deep(0.1f), field, field.lit(0.12f))
    }
    return when (outside.season) {
        Moment.SUMMER -> Palette(Color(0xFFA9DBFA), Color(0xFFE9F7FF), Color(0xFFCDEAAE), Color(0xFFB4DF95), Color(0xFFDCF1C8))
        Moment.AUTUMN -> Palette(Color(0xFFC5DCEB), Color(0xFFF7F1E4), Color(0xFFF1DDAE), Color(0xFFE7CB92), Color(0xFFF7EBCF))
        Moment.WINTER -> Palette(Color(0xFFB4CEE9), Color(0xFFEAF2FB), Color(0xFFE3EDF8), Color(0xFFF8FBFF), Color(0xFFE6EFFA))
        else -> Palette(Color(0xFFB2DFFA), Color(0xFFEFF9FF), Color(0xFFD5EFC0), Color(0xFFBFE6A8), Color(0xFFE2F4D4))
    }
}

/** Le paysage derrière l'accueil, à l'échelle de Léo : [leo] est la place qu'il occupe, et la colline passe sous ses pieds, quel que soit l'écran. */
internal fun Modifier.outside(outside: Outside, leo: () -> Rect): Modifier = drawWithCache {
    val colors = paletteOf(outside)
    val stage = leo()
    val line = if (stage.isEmpty) size.height * 0.3f else stage.top + stage.height * LEO_FEET
    val unit = if (stage.isEmpty) 100.dp.toPx() else stage.height * 0.74f
    val sky = Brush.verticalGradient(listOf(colors.high, colors.low), endY = line)
    val meadow = Brush.verticalGradient(listOf(colors.near, colors.foot), startY = line, endY = size.height)
    fun hill(from: Float, crest: Float, to: Float) = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, from)
        quadraticTo(size.width * 0.42f, crest * 2f - (from + to) / 2f, size.width, to)
        lineTo(size.width, size.height)
        close()
    }
    val far = hill(line - unit * 0.12f, line - unit * 0.3f, line - unit * 0.52f)
    val near = hill(line - unit * 0.06f, line - unit * 0.1f, line + unit * 0.16f)
    onDrawBehind {
        drawRect(sky)
        heaven(outside, line, unit)
        drawPath(far, colors.far)
        Square(this, unit, Offset(-unit * 0.16f, line - unit * 1.06f)).tree(0.5f, 0.94f, 1.3f, crownOf(outside))
        drawPath(near, meadow)
        touches(outside, line, unit)
    }
}

/** Le feuillage de la saison ; en hiver, l'arbre n'en a plus. */
private fun crownOf(outside: Outside): Color? = when (outside.season) {
    Moment.SPRING -> Color(0xFFF9B9D1)
    Moment.SUMMER -> Color(0xFF5DBB74)
    Moment.AUTUMN -> Color(0xFFF0A04E)
    else -> null
}?.let { if (outside.night) it.deep(0.45f) else it }

/** Le soleil et ses nuages, ou la lune et les étoiles. */
private fun DrawScope.heaven(outside: Outside, line: Float, unit: Float) {
    val sheet = Square(this, unit, Offset.Zero)
    val width = size.width / unit
    val top = line / unit
    if (outside.night) {
        val moon = Offset(width * 0.86f, top - 0.95f)
        sheet.circle(Color(0xFFFFF0BF), moon.x, moon.y, 0.3f, alpha = 0.12f)
        val crescent = Path.combine(
            PathOperation.Difference,
            Path().apply { addOval(Rect(sheet.at(moon.x, moon.y), 0.17f * unit)) },
            Path().apply { addOval(Rect(sheet.at(moon.x - 0.08f, moon.y - 0.05f), 0.15f * unit)) },
        )
        drawPath(crescent, Color(0xFFFFF0BF))
        for ((x, y) in listOf(0.05f to 0.3f, 0.19f to 0.12f, 0.36f to 0.42f, 0.6f to 0.14f, 0.7f to 0.5f, 0.93f to 0.34f, 0.8f to 0.08f)) sheet.circle(Color.White, width * x, top * y, 0.018f, alpha = 0.85f)
        return
    }
    val pale = if (outside.season == Moment.WINTER) 0.75f else 1f
    sheet.sun(width * 0.86f, top - 0.92f, 0.17f * pale)
    sheet.cloud(width * 0.72f, top - 1.3f, 1.7f)
    sheet.cloud(width * 0.3f, top - 1.5f, 1.2f)
}

/** Des fleurs au printemps et l'été, des feuilles à l'automne, des flocons l'hiver. */
private fun DrawScope.touches(outside: Outside, line: Float, unit: Float) {
    val sheet = Square(this, unit, Offset(0f, line))
    val width = size.width / unit
    val dim = if (outside.night) 0.55f else 1f
    when (outside.season) {
        Moment.AUTUMN -> for ((x, y, turn) in listOf(Triple(0.03f, 0.05f, 30f), Triple(0.45f, -0.03f, -40f), Triple(0.62f, 0.04f, 60f), Triple(0.95f, 0.2f, 15f))) {
            sheet.leaf((if (turn > 20f) Color(0xFFD9622B) else Color(0xFFEBA52A)).copy(alpha = dim), width * x, y, 0.13f, turn)
        }
        Moment.WINTER -> for ((x, y) in listOf(0.04f to -1.0f, 0.13f to -0.55f, 0.4f to -1.3f, 0.44f to -0.5f, 0.56f to -0.95f, 0.74f to -1.35f, 0.86f to -0.75f, 0.96f to -1.15f)) {
            sheet.circle(Color.White, width * x, y, 0.028f, alpha = 0.95f)
        }
        else -> for ((x, y, color) in listOf(Triple(0.035f, 0.04f, Color.White), Triple(0.44f, 0f, Color(0xFFF7A8C4)), Triple(0.6f, 0.05f, Color.White), Triple(0.955f, 0.2f, Color(0xFFB08CF0)))) {
            for ((dx, dy) in listOf(0f to -0.04f, 0.038f to -0.012f, 0.023f to 0.033f, -0.023f to 0.033f, -0.038f to -0.012f)) sheet.circle(color, width * x + dx, y + dy, 0.028f, alpha = dim)
            sheet.circle(SunYellow, width * x, y, 0.023f, alpha = dim)
        }
    }
}

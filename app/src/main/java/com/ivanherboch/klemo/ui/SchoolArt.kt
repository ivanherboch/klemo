package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Bar
import com.ivanherboch.klemo.content.Continent
import com.ivanherboch.klemo.content.Country
import com.ivanherboch.klemo.content.DAYS
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Furniture
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Joint
import com.ivanherboch.klemo.content.MapSpot
import com.ivanherboch.klemo.data.LetterStyle
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

// Le matériel de l'école : phrases, dés, dizaines, monnaie, règle, tableau et graphique, horloge, calendrier, plan et carte du monde.

private val Ink = Color(0xFF22304F)
private val Faint = Color(0xFFDDE2EA)

// ---- Lire ----

/** Plusieurs photos ensemble, sur la même carte. */
@Composable
internal fun CrowdArt(face: Face.Crowd, modifier: Modifier, paper: Color?) = Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
    for (wordId in face.wordIds) FaceArt(Face.Photo(wordId), Modifier.weight(1f).fillMaxHeight(), paper)
}

/** Un mot, un signe ou une phrase en script. Une phrase tient sur deux lignes quand la carte n'est pas assez longue, coupée entre deux mots. */
@Composable
internal fun WrittenArt(text: String, modifier: Modifier) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val roomy = LocalReadingComfort.current
    val oneLine = ' ' !in text || maxWidth / maxHeight > text.length * if (roomy) 0.43f else 0.34f
    val middle = text.indices.filter { text[it] == ' ' }.minByOrNull { abs(it - text.length / 2) }
    val lines = if (oneLine || middle == null) text else text.replaceRange(middle, middle + 1, "\n")
    BasicText(
        // Les mots s'écartent plus que les lettres : on voit où chacun commence.
        text = if (roomy) lines.replace(" ", "  ") else lines,
        style = TextStyle(color = LocalKlemo.current.text, fontFamily = fontForStyle(LetterStyle.SCRIPT), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, letterSpacing = letterSpacing(text, LetterStyle.SCRIPT)),
        maxLines = 2,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 64.sp, stepSize = 1.sp),
    )
}

/** Les morceaux d'un mot, comme on les code en classe : celui où l'on entend le son est colorié. */
@Composable
internal fun SoundPlaceArt(face: Face.SoundPlace, modifier: Modifier) = Canvas(modifier) {
    val step = minOf(size.width / face.count, size.height * 1.5f)
    val left = (size.width - step * face.count) / 2f
    val height = minOf(size.height * 0.8f, step * 0.72f)
    for (index in 0 until face.count) {
        val box = Rect(Offset(left + step * index + step * 0.05f, (size.height - height) / 2f), Size(step * 0.9f, height))
        val path = Path().apply { addRoundRect(RoundRect(box, CornerRadius(height * 0.22f))) }
        piece(path, if (index == face.at) Tangerine else Color.White, height * 0.09f, shadow = false)
        if (index != face.at) drawPath(path, PaperLine, style = Stroke(height * 0.045f))
    }
}

// ---- Compter ----

/** Un drapeau, puis des jetons : bleus, sauf un rouge. Au-delà de dix, une deuxième rangée ; un petit vide après chaque cinq aide l'œil. */
@Composable
internal fun RankedArt(face: Face.Ranked, modifier: Modifier) = Canvas(modifier) {
    val perRow = minOf(face.count, 10)
    val rows = ceil(face.count / perRow.toFloat()).toInt()
    val cell = minOf(size.width / (perRow + 1.6f), size.height / rows)
    val left = (size.width - cell * (perRow + 1.6f)) / 2f
    val top = (size.height - cell * rows) / 2f
    Square(this, cell, Offset(left, top)).apply {
        line(Wood.deep(0.2f), 0.22f to 0.1f, 0.22f to 0.95f, 0.07f)
        wedge(Cherry, 0.25f to 0.1f, 0.78f to 0.28f, 0.25f to 0.46f, thick = 0.03f)
    }
    for (index in 0 until face.count) {
        val column = index % perRow
        val center = Offset(left + cell * (column + 1.5f + if (column >= 5) 0.4f else 0f), top + cell * (index / perRow + 0.5f))
        counter(if (index + 1 == face.at) Cherry else Ocean, center, cell * 0.42f)
    }
}

private val PIPS = listOf(
    emptyList(), listOf(0.5f to 0.47f), listOf(0.27f to 0.24f, 0.73f to 0.7f), listOf(0.27f to 0.24f, 0.5f to 0.47f, 0.73f to 0.7f),
    listOf(0.27f to 0.24f, 0.73f to 0.24f, 0.27f to 0.7f, 0.73f to 0.7f), listOf(0.27f to 0.24f, 0.73f to 0.24f, 0.5f to 0.47f, 0.27f to 0.7f, 0.73f to 0.7f),
    listOf(0.27f to 0.22f, 0.73f to 0.22f, 0.27f to 0.47f, 0.73f to 0.47f, 0.27f to 0.72f, 0.73f to 0.72f),
)

@Composable
internal fun DiceArt(face: Face.Dice, modifier: Modifier) = Canvas(modifier) {
    val step = minOf(size.width / face.values.size, size.height)
    val left = (size.width - step * face.values.size) / 2f
    face.values.forEachIndexed { index, value ->
        Square(this, step, Offset(left + step * index, (size.height - step) / 2f)).apply {
            block(Paper, 0.07f, 0.05f, 0.86f, 0.84f, corner = 0.2f, thick = 0.05f)
            for ((x, y) in PIPS[value]) circle(Ocean, x, y, 0.085f)
        }
    }
}

/** Des barres de dix cubes, puis des cubes seuls : un cube a la même taille sur toutes les cartes. */
@Composable
internal fun TensArt(face: Face.Tens, modifier: Modifier) = FitInside(modifier) {
    val loose = ceil(face.units / 5f).toInt()
    val width = face.tens * 20 + loose * 20 + if (loose > 0 && face.tens > 0) 12 else 0
    Canvas(Modifier.size(width = maxOf(width, 130).dp, height = 172.dp)) {
        val cube = 16.dp.toPx()
        val gap = 20.dp.toPx()
        val left = (size.width - width.dp.toPx()) / 2f
        val bottom = size.height - 4.dp.toPx()
        fun cube(color: Color, x: Float, fromBottom: Int) {
            val corner = Offset(x, bottom - cube * (fromBottom + 1))
            drawRect(color, corner, Size(cube, cube))
            drawRect(color.lit(0.35f), corner, Size(cube, cube * 0.24f))
            drawRect(color.deep(0.4f), corner, Size(cube, cube), style = Stroke(1.dp.toPx()))
        }
        for (bar in 0 until face.tens) for (row in 0 until 10) cube(Ocean, left + bar * gap, row)
        val from = left + face.tens * gap + if (loose > 0 && face.tens > 0) 12.dp.toPx() else 0f
        for (unit in 0 until face.units) cube(Tangerine, from + unit / 5 * gap, unit % 5 * 2)
    }
}

private val LONGEST = 330.dp
private val SHORTEST = 38.dp

/** Des barres l'une sous l'autre, toutes à la même échelle : un nombre connu est plein, celui que l'on cherche est vide, et un écart se mesure d'un trait à l'autre. */
@Composable
internal fun BarsArt(face: Face.Bars, modifier: Modifier) = FitInside(modifier) {
    val longest = face.rows.maxOf { row -> row.sumOf { it.length } }
    Column(Modifier.width(LONGEST), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (row in face.rows) Row {
            val widths = barWidths(row.map { it.length }, LONGEST * row.sumOf { it.length } / longest)
            row.forEachIndexed { index, bar -> BarArt(bar, Modifier.size(width = widths[index], height = 54.dp).padding(end = if (index < row.lastIndex) 4.dp else 0.dp)) }
        }
    }
}

/** Des largeurs qui se partagent [total] comme les [lengths] ; la plus petite laisse encore lire son nombre. */
internal fun barWidths(lengths: List<Int>, total: Dp): List<Dp> {
    val room = maxOf(total, SHORTEST * lengths.size)
    val short = lengths.map { room * it / lengths.sum() < SHORTEST }
    val left = room - SHORTEST * short.count { it }
    val shared = lengths.filterIndexed { index, _ -> !short[index] }.sum()
    return lengths.mapIndexed { index, length -> if (short[index]) SHORTEST else left * length / shared }
}

@Composable
private fun BarArt(bar: Bar, modifier: Modifier) {
    val dashes = LocalKlemo.current.outlineStrong
    val look = when {
        bar.isGap -> modifier.drawBehind {
            val y = size.height * 0.9f
            for (x in listOf(0f, size.width)) drawLine(dashes, Offset(x, size.height * 0.72f), Offset(x, size.height), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            drawLine(dashes, Offset(0f, y), Offset(size.width, y), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }.padding(bottom = 12.dp)
        bar.shown == "?" -> modifier.dashedSlot(dashes, corner = 14.dp, width = 3.dp)
        else -> modifier.numberTile(14.dp)
    }
    Box(look.padding(horizontal = 4.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        if (bar.shown.isNotEmpty()) FittedLetter(bar.shown, LetterStyle.UPPERCASE, Modifier.fillMaxSize())
    }
}

/** Des pièces rondes et des billets, avec leur valeur ; les tailles et les couleurs rappellent les vrais. */
@Composable
internal fun EurosArt(face: Face.Euros, modifier: Modifier) = FitInside(modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        for (value in face.values) if (value <= 2) {
            Box(Modifier.size(if (value == 1) 58.dp else 66.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    inSquare {
                        val gold = Color(0xFFF0C04A)
                        disc(if (value == 1) gold else Steel, 0.5f, 0.48f, 0.46f, thick = 0.04f)
                        circle(if (value == 1) Color(0xFFE6EBF4) else gold.lit(0.2f), 0.5f, 0.48f, 0.33f)
                    }
                }
                FittedLetter(value.toString(), LetterStyle.UPPERCASE, Modifier.size(30.dp).offset(y = (-1).dp))
            }
        } else {
            val color = when (value) {
                5 -> Color(0xFFB9C3BE)
                10 -> Color(0xFFF0A090)
                50 -> Color(0xFFF0B45E)
                else -> Color(0xFF93B7EA)
            }
            Box(Modifier.size(width = 104.dp, height = 60.dp), contentAlignment = Alignment.CenterStart) {
                Canvas(Modifier.fillMaxSize()) {
                    with(Square(this, size.width, Offset.Zero)) {
                        block(color, 0f, 0f, 1f, 0.54f, corner = 0.04f, thick = 0.03f)
                        rect(Color.White, 0.05f, 0.05f, 0.9f, 0.44f, corner = 0.02f, alpha = 0.35f)
                        // Une arche de pont, comme sur les vrais billets.
                        for (x in listOf(0.66f, 0.82f)) arc(color.deep(0.4f), x, 0.42f, 0.075f, 180f, 180f, 0.02f)
                        line(color.deep(0.4f), 0.56f to 0.31f, 0.92f to 0.31f, 0.02f)
                    }
                }
                FittedLetter(value.toString(), LetterStyle.UPPERCASE, Modifier.padding(start = 10.dp).size(width = 42.dp, height = 40.dp))
            }
        }
    }
}

/** Un crayon couché au-dessus d'une règle : il part du zéro. */
@Composable
internal fun RulerArt(face: Face.Ruler, modifier: Modifier) = FitInside(modifier) {
    val unit = 34.dp
    val marks = maxOf(face.centimetres + 2, 8)
    Box(Modifier.size(width = unit * (marks + 1), height = 112.dp)) {
        val length = unit * face.centimetres
        Box(Modifier.offset(x = unit / 2).size(width = length, height = 46.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.requiredSize(width = 62.dp, height = length).rotate(90f)) { pencil(Face.Pencil(1f, Hue.RED)) }
        }
        Canvas(Modifier.fillMaxSize()) {
            val top = 50.dp.toPx()
            with(Square(this, 100.dp.toPx(), Offset(0f, top))) { block(Color(0xFFFFE08A), 0.02f, 0f, size.width / side - 0.04f, 0.54f, corner = 0.06f, thick = 0.03f) }
            for (half in 0..marks * 2) {
                val x = (unit / 2).toPx() + unit.toPx() * half / 2f
                drawLine(Ink, Offset(x, top + 3.dp.toPx()), Offset(x, top + (if (half % 2 == 0) 17.dp else 10.dp).toPx()), strokeWidth = (if (half % 2 == 0) 2.4.dp else 1.5.dp).toPx())
            }
        }
        for (mark in 0..marks) FittedLetter(mark.toString(), LetterStyle.UPPERCASE, Modifier.offset(x = unit * mark, y = 70.dp).size(unit, 26.dp).padding(horizontal = 2.dp))
    }
}

// ---- Ranger des données ----

private val BARS = listOf(Cherry, Leafy, Sunny)

/** Le même relevé en tableau, une ligne par fruit, ou en graphique, un carré par enfant. */
@Composable
internal fun ChartArt(face: Face.Chart, modifier: Modifier) = FitInside(modifier) {
    if (face.bars) {
        val cell = 24.dp
        val most = maxOf(face.counts.max(), 4)
        Row(Modifier.padding(6.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(horizontalAlignment = Alignment.End) {
                for (mark in most downTo 1) FittedLetter(mark.toString(), LetterStyle.UPPERCASE, Modifier.size(22.dp, cell).padding(1.dp))
                Box(Modifier.size(22.dp, 56.dp))
            }
            face.things.forEachIndexed { index, thing ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(width = 58.dp, height = cell * most)) {
                        val step = cell.toPx()
                        for (line in 0..most) drawLine(Faint, Offset(-3.dp.toPx(), step * line), Offset(size.width + 3.dp.toPx(), step * line), strokeWidth = 1.5.dp.toPx())
                        for (unit in 0 until face.counts[index]) {
                            with(Square(this, step, Offset((size.width - step * 1.5f) / 2f, size.height - step * (unit + 1)))) { block(BARS[index % BARS.size], 0f, 0.04f, 1.5f, 0.9f, corner = 0.12f, thick = 0.04f) }
                        }
                    }
                    ThingsArt(1, thing, Modifier.padding(top = 4.dp).size(52.dp))
                }
            }
        }
    } else {
        Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            face.things.forEachIndexed { index, thing ->
                Row(Modifier.numberTile(14.dp).padding(horizontal = 14.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    ThingsArt(1, thing, Modifier.size(56.dp), paper = KlemoVowelBg)
                    FittedLetter(face.counts[index].toString(), LetterStyle.UPPERCASE, Modifier.size(56.dp))
                }
            }
        }
    }
}

/** Des formes en lignes et des couleurs en colonnes ; dans la case à remplir, des pointillés. */
internal fun Square.table(face: Face.Table) {
    val lines = face.forms.size + 1
    val cell = 0.94f / lines
    fun Square.inCell(column: Int, row: Int, share: Float, draw: Square.() -> Unit) {
        val margin = cell * (1f - share) / 2f
        Square(scope, side * cell * share, at(0.03f + cell * column + margin, 0.03f + cell * row + margin)).draw()
    }
    for (row in 0 until lines) for (column in 0..face.hues.size) {
        if (row == 0 && column == 0) continue
        val isHead = row == 0 || column == 0
        val isGap = row == face.row + 1 && column == face.column + 1
        inCell(column, row, 0.94f) { rect(if (isHead) KlemoVowelBg else Color.White, 0f, 0f, 1f, 1f, corner = 0.14f) }
        when {
            row == 0 -> inCell(column, row, 0.62f) { circle(face.hues[column - 1].color, 0.5f, 0.5f, 0.5f) }
            column == 0 -> inCell(column, row, 0.86f) { scope.drawPath(formOutline(face.forms[row - 1]), Faint.deep(0.45f), style = Stroke(0.06f * side)) }
            isGap -> inCell(column, row, 0.8f) {
                scope.drawRoundRect(
                    Faint.deep(0.35f), at(0f, 0f), Size(side, side), CornerRadius(0.16f * side), style = Stroke(0.05f * side, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.14f * side, 0.1f * side))),
                )
            }
            else -> inCell(column, row, 0.86f) { figure(Face.Figure(face.forms[row - 1], face.hues[column - 1])) }
        }
    }
}

/** Trois points, et rien d'autre : c'est à l'œil de tracer la ligne. */
internal fun Square.dots(face: Face.Dots) {
    val angle = Math.toRadians(face.turn.toDouble())
    fun at(along: Float, across: Float) = 0.5f + along * cos(angle).toFloat() - across * sin(angle).toFloat() to 0.48f + along * sin(angle).toFloat() + across * cos(angle).toFloat()
    val points = if (face.areAligned) listOf(at(-0.37f, 0f), at(-0.03f, 0f), at(0.37f, 0f)) else listOf(at(-0.35f, 0.1f), at(0f, -0.2f), at(0.35f, 0.1f))
    for ((x, y) in points) ball(Ocean, x, y, 0.07f)
}

// ---- Le temps ----

/** Une horloge à l'heure juste, avec ses douze nombres. */
@Composable
internal fun ClockArt(face: Face.Clock, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val style = TextStyle(color = Ink, fontFamily = fontForStyle(LetterStyle.UPPERCASE), fontWeight = FontWeight.Bold)
    Canvas(modifier) {
        inSquare {
            disc(Ocean, 0.5f, 0.485f, 0.47f, thick = 0.028f)
            circle(Color.White, 0.5f, 0.485f, 0.405f)
            for (number in 1..12) {
                val (x, y) = around(0.5f, 0.485f, 0.325f, number * 30f)
                val text = measurer.measure(number.toString(), style.copy(fontSize = (0.095f * side).let { with(scope) { it.toSp() } }))
                scope.drawText(text, topLeft = at(x, y) - Offset(text.size.width / 2f, text.size.height / 2f))
            }
            line(Ink, 0.5f to 0.485f, around(0.5f, 0.485f, 0.255f, 0f), 0.032f)
            line(Cherry, 0.5f to 0.485f, around(0.5f, 0.485f, 0.165f, face.hour * 30f), 0.05f)
            circle(Ink, 0.5f, 0.485f, 0.038f)
        }
    }
}

private val PAGES = listOf(Cherry, Tangerine, Sunny, Leafy, Ocean, Grape, Rosy)

/** Une page d'éphéméride : le bandeau de couleur aide à se repérer avant de savoir lire. */
@Composable
internal fun DatePageArt(face: Face.DatePage, modifier: Modifier) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val height = minOf(maxHeight, maxWidth)
    Box(Modifier.fillMaxWidth().size(width = Dp.Unspecified, height = height)) {
        Canvas(Modifier.fillMaxSize()) {
            val color = PAGES[face.tint % PAGES.size]
            val sheet = Square(this, size.height, Offset.Zero)
            val width = size.width / size.height
            with(sheet) {
                block(Paper, 0f, 0.08f, width, 0.87f, corner = 0.07f, thick = 0.03f)
                block(color, 0f, 0.08f, width, 0.27f, corner = 0.07f, thick = 0f)
                for (x in listOf(width * 0.28f, width * 0.72f)) block(Steel, x - 0.022f, 0.01f, 0.044f, 0.16f, corner = 0.022f, thick = 0.008f)
            }
        }
        FittedLetter(
            face.text, LetterStyle.UPPERCASE, Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.6f).padding(horizontal = height * 0.05f, vertical = height * 0.08f),
            minSize = 8.sp, // « MERCREDI » sur la petite carte d'un petit téléphone.
        )
    }
}

private val DAY_CELL = 30.dp

/** Un mois entier, une semaine par ligne : les jours de la semaine en haut, une case colorée pour la date. */
@Composable
internal fun MonthGridArt(face: Face.MonthGrid, modifier: Modifier) = FitInside(modifier) {
    val sheet = RoundedCornerShape(16.dp)
    Column(Modifier.clip(sheet).background(Paper).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        FittedLetter(face.month, LetterStyle.UPPERCASE, Modifier.width(DAY_CELL * DAYS.size).height(DAY_CELL))
        Row { for (day in DAYS) DayCell(day.take(1), PAGES[DAYS.indexOf(day)].lit(0.45f)) }
        for (week in 0..(face.first + face.days - 1) / DAYS.size) Row {
            for (weekday in DAYS.indices) {
                val day = week * DAYS.size + weekday - face.first + 1
                DayCell(if (day in 1..face.days) "$day" else "", if (day == face.marked) Tangerine else Color.Transparent)
            }
        }
    }
}

@Composable
private fun DayCell(text: String, color: Color) = Box(Modifier.size(DAY_CELL).padding(1.5.dp).clip(RoundedCornerShape(7.dp)).background(color).padding(3.dp), contentAlignment = Alignment.Center) {
    if (text.isNotEmpty()) FittedLetter(text, LetterStyle.UPPERCASE, Modifier.fillMaxSize(), minSize = 8.sp)
}

/** Une flèche qui avance vers la droite, et une image à chaque moment ; la case vide attend la bonne. */
@Composable
internal fun TimelineArt(face: Face.Timeline, modifier: Modifier, paper: Color?) = FitInside(modifier) {
    val arrow = LocalKlemo.current.outlineStrong
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            for (time in face.times) if (time == null) Box(Modifier.size(MOMENT).dashedSlot(arrow, corner = 18.dp, width = 3.dp)) else FaceArt(time, Modifier.size(MOMENT), paper = paper)
        }
        Canvas(Modifier.width(MOMENT * face.times.size + 18.dp * (face.times.size - 1)).height(22.dp)) {
            val y = size.height / 2f
            val stroke = 5.dp.toPx()
            drawLine(arrow, Offset(stroke, y), Offset(size.width - stroke, y), stroke, StrokeCap.Round)
            for (side in listOf(-1, 1)) drawLine(arrow, Offset(size.width - stroke, y), Offset(size.width - y - stroke, y + side * (y - stroke / 2f)), stroke, StrokeCap.Round)
        }
    }
}

private val MOMENT = 96.dp

// ---- L'espace ----

/** Une chambre vue d'en haut : le lit, la table et le canapé, la porte et la fenêtre. */
internal fun Square.roomPlan(near: Furniture) {
    block(WoodLight.lit(0.35f), 0.03f, 0.03f, 0.94f, 0.92f, corner = 0.02f, thick = 0.015f)
    scope.drawRect(Ink.lit(0.2f), at(0.03f, 0.03f), Size(0.94f * side, 0.92f * side), style = Stroke(0.03f * side))
    line(Pane, 0.4f to 0.03f, 0.62f to 0.03f, 0.035f)
    line(WoodLight.lit(0.35f), 0.2f to 0.95f, 0.36f to 0.95f, 0.035f)
    line(WoodDark, 0.2f to 0.94f, 0.2f to 0.79f, 0.02f)
    picture(R.drawable.dessin_bed_from_above, 0f, 0.05f, 0.52f)
    picture(R.drawable.dessin_table_from_above, 0.47f, 0f, 0.48f)
    picture(R.drawable.dessin_sofa_from_above, 0.46f, 0.53f, 0.5f)
    val (x, y) = when (near) {
        Furniture.BED -> 0.49f to 0.5f
        Furniture.TABLE -> 0.78f to 0.43f
        Furniture.SOFA -> 0.42f to 0.78f
    }
    picture(R.drawable.dessin_ball, x - 0.075f, y - 0.075f, 0.15f)
}

/** Les contours des continents, en degrés : longitude, puis latitude. Simplifiés, mais à leur vraie place. */
private val LANDS: Map<Continent, List<List<Pair<Int, Int>>>> = mapOf(
    Continent.AMERICA to listOf(
        listOf(
            -168 to 66, -156 to 71, -128 to 70, -108 to 73, -85 to 73, -92 to 62, -94 to 58, -82 to 52, -78 to 61, -66 to 60, -56 to 52, -66 to 44, -75 to 37, -81 to 31, -80 to 25, -84 to 30, -97 to 27, -96 to 18,
            -88 to 21, -84 to 11, -78 to 8, -86 to 12, -105 to 20, -115 to 31, -124 to 40, -126 to 50, -140 to 60, -158 to 57,
        ),
        listOf(-55 to 82, -22 to 80, -22 to 70, -44 to 60, -54 to 68, -68 to 77),
        listOf(-78 to 8, -62 to 10, -50 to 1, -35 to -6, -39 to -16, -48 to -27, -58 to -37, -66 to -46, -69 to -54, -75 to -50, -72 to -32, -70 to -18, -81 to -5),
    ),
    Continent.AFRICA to listOf(
        listOf(-6 to 35, 10 to 37, 20 to 32, 32 to 31, 37 to 21, 43 to 12, 51 to 11, 41 to -3, 40 to -15, 34 to -25, 27 to -34, 18 to -34, 12 to -18, 13 to -6, 9 to 4, -5 to 5, -14 to 10, -17 to 16, -13 to 27),
        listOf(49 to -13, 50 to -17, 46 to -25, 44 to -20),
    ),
    Continent.EUROPE to listOf(
        listOf(
            -9 to 37, -1 to 37, 4 to 43, 10 to 43, 17 to 38, 14 to 45, 20 to 40, 24 to 36, 28 to 42, 40 to 46, 50 to 44, 55 to 52, 60 to 60, 66 to 69, 45 to 67, 27 to 71, 13 to 66, 5 to 60, 11 to 55, 2 to 50, -5 to 48,
            -1 to 44, -9 to 43,
        ),
        listOf(-6 to 50, 2 to 52, -3 to 59, -8 to 55),
        listOf(-24 to 65, -14 to 65, -18 to 63),
    ),
    Continent.ASIA to listOf(
        listOf(
            66 to 69, 60 to 60, 55 to 52, 50 to 44, 41 to 43, 28 to 40, 35 to 35, 36 to 29, 43 to 13, 55 to 17, 59 to 24, 50 to 30, 66 to 25, 73 to 18, 78 to 8, 82 to 16, 91 to 22, 98 to 10, 103 to 2, 105 to 10, 109 to 13,
            108 to 21, 121 to 30, 120 to 38, 127 to 35, 131 to 43, 142 to 53, 158 to 52, 163 to 60, 179 to 66, 176 to 70, 140 to 73, 105 to 77, 73 to 72,
        ),
        listOf(131 to 32, 140 to 35, 144 to 43, 138 to 38),
        listOf(95 to 5, 106 to -6, 114 to -8, 102 to -4),
        listOf(110 to 1, 118 to 6, 116 to -4),
    ),
    Continent.OCEANIA to listOf(
        listOf(114 to -22, 122 to -17, 131 to -12, 136 to -15, 142 to -11, 146 to -19, 153 to -27, 150 to -37, 140 to -38, 131 to -32, 116 to -35),
        listOf(131 to -1, 141 to -3, 150 to -10, 139 to -8),
        listOf(172 to -35, 178 to -38, 171 to -46, 167 to -45),
    ),
    Continent.ANTARCTICA to listOf(listOf(-178 to -78, -150 to -76, -100 to -73, -62 to -65, -58 to -76, -20 to -72, 30 to -69, 90 to -66, 140 to -66, 168 to -72, 178 to -78, 178 to -88, -178 to -88)),
)

/** Le planisphère : la mer en bleu, les terres en gris, et un seul continent en couleurs. */
internal fun DrawScope.world(continent: Continent) = planisphere { outline, height ->
    for (part in LANDS.getValue(continent)) {
        val path = outline(part)
        drawPath(path, Cherry)
        drawPath(path, Cherry.deep(0.3f), style = Stroke(height * 0.008f))
    }
}

/** Le même planisphère : une épingle rouge sur un pays, ou un bateau sur un océan. */
internal fun DrawScope.worldWith(spot: MapSpot) = planisphere { _, height ->
    val at = onMap(spot.longitude, spot.latitude)
    with(Square(this, height * 0.34f, at - Offset(height * 0.17f, height * 0.17f))) {
        if (!spot.isOcean) {
            polygon(Cherry, 0.5f to 0.5f, 0.33f to 0.14f, 0.67f to 0.14f)
            ball(Cherry, 0.5f, 0.1f, 0.24f)
            circle(Color.White, 0.5f, 0.1f, 0.09f)
        } else {
            polygon(Color.White, 0.52f to 0.1f, 0.52f to 0.58f, 0.86f to 0.58f)
            polygon(Sunny, 0.46f to 0.22f, 0.46f to 0.58f, 0.2f to 0.58f)
            polygon(Cherry, 0.08f to 0.64f, 0.92f to 0.64f, 0.74f to 0.92f, 0.26f to 0.92f)
        }
    }
}

/** Le cadre du planisphère, deux fois plus large que haut, au milieu de la carte. */
private fun DrawScope.mapFrame(): Rect {
    val width = minOf(size.width, size.height * 1.9f)
    return Rect(Offset((size.width - width) / 2f, (size.height - width / 1.9f) / 2f), Size(width, width / 1.9f))
}

private fun DrawScope.onMap(longitude: Int, latitude: Int): Offset = mapFrame().let { it.topLeft + Offset((longitude + 180) / 360f * it.width, (86 - latitude) / 176f * it.height) }

/** La mer et toutes les terres ; [mark] dessine par-dessus, avec de quoi tracer un contour et la hauteur de la carte. */
private fun DrawScope.planisphere(mark: DrawScope.(outline: (List<Pair<Int, Int>>) -> Path, height: Float) -> Unit) {
    val frame = mapFrame()
    val height = frame.height
    val sea = Path().apply { addRoundRect(RoundRect(frame, CornerRadius(height * 0.09f))) }
    drawPath(sea, Color(0xFFBFE0F8))
    val outline = { points: List<Pair<Int, Int>> -> roundedPolygon(points.map { (longitude, latitude) -> onMap(longitude, latitude) }, height * 0.012f) }
    clipPath(sea) {
        for (parts in LANDS.values) for (part in parts) drawPath(outline(part), Color(0xFFF7F4EA))
        mark(outline, height)
    }
}

// ---- Le monde et le corps ----

/** Un drapeau de trois sur deux, bordé d'un trait fin : son blanc se voit sur la carte. */
internal fun DrawScope.flag(country: Country) = inSquare {
    val (x, y, width, height) = listOf(0.05f, 0.2f, 0.9f, 0.6f)
    when (country) {
        Country.FRANCE -> stripes(listOf(Color(0xFF1F3FA8), Color.White, Color(0xFFE1323C)), x, y, width, height, upright = true)
        Country.ITALY -> stripes(listOf(Color(0xFF1F9A55), Color.White, Color(0xFFD8323C)), x, y, width, height, upright = true)
        Country.GERMANY -> stripes(listOf(Color(0xFF1C1C1C), Color(0xFFD9262E), Color(0xFFFFCE00)), x, y, width, height, upright = false)
        Country.SPAIN -> {
            rect(Color(0xFFC8202F), x, y, width, height, corner = 0f)
            rect(Color(0xFFFFC61E), x, y + height * 0.25f, width, height * 0.5f, corner = 0f)
        }
        Country.JAPAN -> {
            rect(Color.White, x, y, width, height, corner = 0f)
            circle(Color(0xFFD0142C), 0.5f, y + height / 2f, height * 0.3f)
        }
    }
    drawRect(PaperLine, at(x, y), Size(width * side, height * side), style = Stroke(0.012f * side))
}

/** Un thermomètre gradué de dix en dix : plus il fait chaud, plus le trait rouge monte. Le grand trait est le zéro. */
@Composable
internal fun ThermometerArt(face: Face.Thermometer, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val style = TextStyle(color = Ink, fontFamily = fontForStyle(LetterStyle.UPPERCASE), fontWeight = FontWeight.Bold)
    Canvas(modifier) {
        inSquare {
            floor(0.4f, 0.955f)
            block(Paper, 0.22f, 0.02f, 0.56f, 0.92f, corner = 0.1f, thick = 0.018f)
            rect(Color.White, 0.31f, 0.06f, 0.12f, 0.72f, corner = 0.06f)
            line(Cherry, 0.37f to heightOf(face.heat.degrees), 0.37f to 0.8f, 0.062f)
            ball(Cherry, 0.37f, 0.82f, 0.09f)
            for (degrees in -10..40 step 5) {
                val y = heightOf(degrees)
                val isTen = degrees % 10 == 0
                line(Ink, 0.455f to y, (if (degrees == 0) 0.56f else if (isTen) 0.52f else 0.495f) to y, if (degrees == 0) 0.02f else 0.011f)
                if (!isTen) continue
                val text = measurer.measure("$degrees".replace('-', '−'), style.copy(fontSize = (0.105f * side).let { with(scope) { it.toSp() } }))
                scope.drawText(text, topLeft = at(0.76f, y) - Offset(text.size.width.toFloat(), text.size.height / 2f))
            }
        }
    }
}

/** De −10 en bas à 40 en haut. */
private fun heightOf(degrees: Int): Float = 0.7f - (degrees + 10) * 0.0118f

/** Les articulations du garçon, sur son image. */
private val JOINTS = mapOf(
    Joint.SHOULDER to (0.4485f to 0.3810f), Joint.ELBOW to (0.3118f to 0.4117f), Joint.WRIST to (0.2769f to 0.2869f),
    Joint.HIP to (0.4863f to 0.6356f), Joint.KNEE to (0.4281f to 0.7720f), Joint.ANKLE to (0.4456f to 0.9035f),
)

/** Un garçon, un bras levé et une jambe pliée ; un anneau rouge entoure une seule de ses articulations. */
internal fun Square.jointOf(joint: Joint) {
    picture(R.drawable.dessin_boy)
    val (x, y) = JOINTS.getValue(joint)
    scope.drawCircle(Color.White, 0.1f * side, at(x, y), style = Stroke(0.04f * side))
    scope.drawCircle(Cherry, 0.1f * side, at(x, y), style = Stroke(0.026f * side))
}

/** Un tableau dans son cadre doré, comme au musée. */
@Composable
internal fun FramedArt(face: Face.Framed, modifier: Modifier) = Box(modifier, contentAlignment = Alignment.Center) {
    BoxWithConstraints(Modifier.aspectRatio(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
        val rim = maxWidth * 0.1f
        val gold = Color(0xFFE2B04A)
        Box(Modifier.fillMaxSize().thick(RoundedCornerShape(8.dp), rim * 0.24f, edgeOf(gold)).clip(RoundedCornerShape(8.dp)).background(gold).padding(rim * 0.42f).background(gold.deep(0.2f)).padding(rim * 0.24f).background(gold.lit(0.35f)).padding(rim * 0.3f).background(Color.White)) {
            FaceArt(face.image, Modifier.fillMaxSize().padding(if (face.image is Face.Land) 0.dp else rim * 0.4f))
        }
        for (corner in listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd)) Box(Modifier.align(corner).size(rim * 1.05f).clip(CircleShape).background(gold.lit(0.2f)))
    }
}

package com.ivanherboch.klemo.feature.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.LessonCard
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.FitInside
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive

/** La leçon en tout petit : ses syllabes ou ses photos, celle de la page en cours sur un papier de couleur. Elle ouvre le choix des leçons. */
@Composable
internal fun LessonKey(state: LessonUiState, onClick: () -> Unit, modifier: Modifier = Modifier) = BoxWithConstraints(modifier) {
    // Entre les deux gros boutons d'un petit téléphone, tout doit tenir sans être coupé.
    val tight = maxWidth < 180.dp
    val long = state.lesson.syllables.sumOf { it.written.length } > 6
    val fontSize = when {
        tight -> if (long) 11.sp else 14.sp
        long -> adaptive(phone = 14.sp, tablet = 20.sp)
        else -> adaptive(phone = 18.sp, tablet = 24.sp)
    }
    ToyKey(
        contentDescription = "Toutes les leçons",
        onClick = onClick,
        shape = PillShape,
        contentPadding = adaptive(phone = 7.dp, tablet = 9.dp),
        modifier = Modifier.height(adaptive(phone = 58.dp, tablet = 68.dp)),
    ) {
        Row(
            Modifier.padding(horizontal = if (tight) 2.dp else 6.dp),
            horizontalArrangement = Arrangement.spacedBy(if (tight) 2.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.lesson.cards.forEachIndexed { index, card ->
                val current = index == state.page
                Box(
                    Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (current) LocalKlemo.current.gold else Color.White)
                        .padding(horizontal = if (tight) 5.dp else 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    MiniCard(
                        card,
                        state.letterStyle,
                        photo = if (tight) 30.dp else adaptive(phone = 38.dp, tablet = 44.dp),
                        fontSize = fontSize,
                        paper = if (current) LocalKlemo.current.gold else null,
                    )
                }
            }
        }
    }
}

/** Toutes les leçons du tour : dorées quand elles sont faites, celle qui est ouverte est entourée. */
@Composable
internal fun LessonGrid(state: LessonUiState, onSelect: (Lesson) -> Unit, modifier: Modifier = Modifier) {
    val lessons = Lessons.roundOf(state.lesson)
    val gap = adaptive(phone = 10.dp, compact = 8.dp, tablet = 16.dp)
    val padding = adaptive(phone = 10.dp, compact = 6.dp, tablet = 16.dp)
    BoxWithConstraints(modifier) {
        val shape = remember(lessons, maxWidth, maxHeight, gap, padding) { bestShape(lessons, maxWidth, maxHeight, gap, padding) }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
            for (row in lessons.chunked(shape.columns)) {
                Row(
                    Modifier.weight(1f).fillMaxWidth(row.size.toFloat() / shape.columns),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    for (lesson in row) {
                        LessonTile(
                            lesson = lesson,
                            perLine = shape.perLine,
                            style = state.letterStyle,
                            done = lesson.number in state.done,
                            selected = lesson.number == state.lesson.number,
                            padding = padding,
                            onClick = { onSelect(lesson) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

/** Nombre de colonnes, et nombre de photos (ou de syllabes) sur une ligne dans chaque case. */
private class GridShape(val columns: Int, val perLine: Int)

/** La disposition qui montre les leçons le plus gros possible, sans défiler, sur cet écran-là. */
private fun bestShape(lessons: List<Lesson>, width: Dp, height: Dp, gap: Dp, padding: Dp): GridShape {
    val letters = lessons.maxOf { lesson -> lesson.syllables.sumOf { it.written.length } }
    fun contentSize(perLine: Int): Pair<Dp, Dp> = when {
        letters > 0 -> LETTER_WIDTH * letters + CARD_GAP * 2 to LINE_HEIGHT
        perLine == 2 -> PHOTO * 2 + CARD_GAP to PHOTO * 2 + CARD_GAP
        else -> PHOTO * 3 + CARD_GAP * 2 to PHOTO
    }
    fun scale(shape: GridShape): Float {
        val rows = (lessons.size + shape.columns - 1) / shape.columns
        val tileWidth = (width - gap * (shape.columns - 1)) / shape.columns
        val tileHeight = (height - gap * (rows - 1)) / rows
        if (tileHeight < MIN_TILE_HEIGHT) return 0f
        val (contentWidth, contentHeight) = contentSize(shape.perLine)
        return minOf((tileWidth - padding * 2) / contentWidth, (tileHeight - padding * 2) / contentHeight)
    }
    val perLines = if (letters > 0) listOf(3) else listOf(3, 2)
    return (1..MAX_COLUMNS).flatMap { columns -> perLines.map { GridShape(columns, it) } }.maxBy(::scale)
}

@Composable
private fun LessonTile(
    lesson: Lesson,
    perLine: Int,
    style: LetterStyle,
    done: Boolean,
    selected: Boolean,
    padding: Dp,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val c = LocalKlemo.current
    val paper = if (done) c.gold else Color.White
    val names = lesson.syllables.map { it.written } + lesson.words.map { it.spoken }
    ToyKey(
        contentDescription = "Leçon ${names.joinToString(", ")}" + if (done) ", déjà faite" else "",
        onClick = onClick,
        color = paper,
        ring = c.select.takeIf { selected },
        shape = RoundedCornerShape(adaptive(phone = 24.dp, compact = 20.dp, tablet = 32.dp)),
        contentPadding = padding,
        modifier = modifier.semantics { this.selected = selected },
    ) {
        FitInside(Modifier.fillMaxSize()) {
            // Une leçon de deux syllabes garde la largeur de trois : elle n'est pas écrite plus gros que ses voisines.
            Column(
                Modifier.widthIn(min = if (perLine == 3) MIN_CONTENT_WIDTH else 0.dp),
                verticalArrangement = Arrangement.spacedBy(CARD_GAP),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                for (line in lesson.cards.chunked(perLine)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP), verticalAlignment = Alignment.CenterVertically) {
                        for (card in line) MiniCard(card, style, photo = PHOTO, fontSize = 26.sp, paper = paper)
                    }
                }
            }
        }
    }
}

private val PHOTO = 52.dp
private val CARD_GAP = 8.dp
private val LETTER_WIDTH = 18.dp
private val LINE_HEIGHT = 34.dp
private val MIN_CONTENT_WIDTH = 132.dp
private val MIN_TILE_HEIGHT = 36.dp
private const val MAX_COLUMNS = 6

@Composable
private fun MiniCard(card: LessonCard, style: LetterStyle, photo: Dp, fontSize: TextUnit, paper: Color?) = when (card) {
    is LessonCard.Syllable -> LearningText(card.syllable.written, style, fontSize, maxLines = 1)
    is LessonCard.Word -> PICTURE_RES[card.word.pictureKey]?.let { Picture(it, Modifier.size(photo), paper = paper) } ?: Unit
}

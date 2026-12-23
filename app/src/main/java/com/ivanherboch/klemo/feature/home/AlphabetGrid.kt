package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.FittedLetter
import com.ivanherboch.klemo.ui.KlemoKeyBg
import com.ivanherboch.klemo.ui.KlemoKeyInk
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPeachBg
import com.ivanherboch.klemo.ui.KlemoSkyBg
import com.ivanherboch.klemo.ui.KlemoSkyBorder
import com.ivanherboch.klemo.ui.KlemoSkyInk
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.toyEdge

private val VowelBorder = Color(0xFF7DD3FC)

/** Les 26 lettres, en rangées de [rowSizes] tuiles : voyelles bleues, clés gagnées dorées, lettre choisie orange. */
@Composable
internal fun AlphabetGrid(
    selected: AlphabetLetter,
    masteredGraphemes: Set<String>,
    style: LetterStyle,
    rowSizes: List<Int>,
    onSelect: (AlphabetLetter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = remember(rowSizes) {
        val letters = AlphabetContent.letters.iterator()
        rowSizes.map { size -> List(size) { letters.next() } }
    }
    val columns = rowSizes.max()
    val gap = adaptive(phone = 8.dp, tablet = 12.dp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
        for (row in rows) {
            // Une rangée courte garde des tuiles de la même largeur que les autres, centrées.
            Row(
                Modifier.weight(1f).fillMaxWidth(row.size.toFloat() / columns),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                for (entry in row) {
                    LetterTile(
                        entry = entry,
                        style = style,
                        maxLetterSize = adaptive(phone = if (columns >= 7) 28.sp else 38.sp, tablet = 56.sp),
                        selected = entry.letter == selected.letter,
                        mastered = entry.letter in masteredGraphemes,
                        onClick = { onSelect(entry) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

private class LetterTileColors(val background: Color, val border: Color, val edge: Color, val ink: Color)

@Composable
private fun letterTileColors(selected: Boolean, mastered: Boolean, vowel: Boolean): LetterTileColors {
    val c = LocalKlemo.current
    return when {
        selected -> LetterTileColors(KlemoPeachBg, c.select, KlemoOrange.first, c.text)
        mastered -> LetterTileColors(KlemoKeyBg, c.gold, KlemoKeyInk, c.goldText)
        vowel -> LetterTileColors(KlemoSkyBg, VowelBorder, KlemoSkyBorder, KlemoSkyInk)
        else -> LetterTileColors(c.surface, c.outline, c.outline, c.text)
    }
}

@Composable
private fun LetterTile(
    entry: AlphabetLetter,
    style: LetterStyle,
    maxLetterSize: TextUnit,
    selected: Boolean,
    mastered: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = letterTileColors(selected, mastered, entry.isVowel)
    val shape = RoundedCornerShape(adaptive(phone = 16.dp, tablet = 20.dp))
    val depth = adaptive(phone = 4.dp, tablet = 5.dp)
    Box(modifier) {
        Box(Modifier.fillMaxSize().toyEdge(depth, shape, colors.edge))
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = depth)
                .clip(shape)
                .background(colors.background)
                .border(if (selected) 4.dp else 2.5.dp, colors.border, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    val kind = if (entry.isVowel) "Voyelle" else "Lettre"
                    contentDescription = if (mastered) "$kind ${entry.letter}, clé gagnée" else "$kind ${entry.letter}"
                    this.selected = selected
                },
            contentAlignment = Alignment.Center,
        ) {
            FittedLetter(entry.letter, style, Modifier.padding(vertical = 5.dp), maxSize = maxLetterSize, color = colors.ink)
        }
    }
}

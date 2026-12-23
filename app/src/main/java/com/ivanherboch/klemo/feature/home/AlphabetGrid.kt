package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.ivanherboch.klemo.ui.KlemoVowelBg
import com.ivanherboch.klemo.ui.KlemoVowelInk
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive

/** Les 26 lettres, en rangées de [rowSizes] tuiles : voyelles bleues, clés gagnées dorées, lettre choisie entourée. */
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
    val c = LocalKlemo.current
    val (paper, ink) = when {
        mastered -> c.gold to c.text
        entry.isVowel -> KlemoVowelBg to KlemoVowelInk
        else -> c.surface to c.text
    }
    val kind = if (entry.isVowel) "Voyelle" else "Lettre"
    ToyKey(
        contentDescription = if (mastered) "$kind ${entry.letter}, clé gagnée" else "$kind ${entry.letter}",
        onClick = onClick,
        color = paper,
        ring = c.select.takeIf { selected },
        shape = RoundedCornerShape(adaptive(phone = 22.dp, tablet = 30.dp)),
        modifier = modifier.semantics { this.selected = selected },
    ) {
        FittedLetter(entry.letter, style, Modifier.padding(vertical = 5.dp), maxSize = maxLetterSize, color = ink)
    }
}

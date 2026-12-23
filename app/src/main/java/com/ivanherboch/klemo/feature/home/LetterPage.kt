package com.ivanherboch.klemo.feature.home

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.FittedLetter
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.KlemoSkyBorder
import com.ivanherboch.klemo.ui.KlemoSkyInk
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.SpeakerBadge
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card

/**
 * Une lettre et la photo de son mot-repère, rien d'autre : toucher la carte n'importe où fait entendre
 * « bé, comme une banane », et la glisser tourne la page. Voyelles en bleu, comme dans la grille.
 */
@Composable
internal fun LetterPage(
    entry: AlphabetLetter,
    style: LetterStyle,
    onSpeak: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val word = WordCatalog.byId[entry.exampleWordId]
    val letter: @Composable (Modifier) -> Unit = { m ->
        FittedLetter(entry.letter, style, m, color = if (entry.isVowel) KlemoSkyInk else c.text)
    }
    val photo: @Composable (Modifier) -> Unit = { m ->
        word?.let { PICTURE_RES[it.pictureKey] }?.let { Picture(it, m) }
    }
    Box(
        modifier
            .swipePages(entry.letter, onPrev, onNext)
            .card(
                background = c.surface,
                borderColor = if (entry.isVowel) KlemoSkyBorder else c.outline,
                elevation = 6.dp,
                shape = RoundedCornerShape(adaptive(phone = KlemoRadius.Card, tablet = 30.dp)),
            )
            .clickable(role = Role.Button, onClick = onSpeak)
            .semantics(mergeDescendants = true) {
                val example = word?.let { ", ${it.spokenWithArticle}" }.orEmpty()
                contentDescription = "${if (entry.isVowel) "Voyelle" else "Lettre"} ${entry.letter}$example. Touche pour écouter."
            }
            .padding(adaptive(phone = 16.dp, compact = 10.dp, tablet = 26.dp)),
    ) {
        if (LocalIsTwoPane.current) {
            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 32.dp)),
            ) {
                letter(Modifier.weight(1f).fillMaxHeight())
                photo(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                letter(Modifier.weight(0.45f).fillMaxWidth())
                photo(Modifier.weight(0.55f).fillMaxWidth())
            }
        }
        SpeakerBadge(
            size = adaptive(phone = 34.dp, tablet = 40.dp),
            iconSize = adaptive(phone = 19.dp, tablet = 22.dp),
            borderWidth = 2.dp,
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

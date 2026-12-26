package com.ivanherboch.klemo.feature.lesson

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.LessonCard
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.feature.home.PhotoZone
import com.ivanherboch.klemo.feature.home.swipePages
import com.ivanherboch.klemo.feature.home.wordFontSize
import com.ivanherboch.klemo.ui.FitInside
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.SyllablePieces
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.voice.SpeechSequence

/** « M, A, ma ! » : les deux lettres se collent, et une photo montre un mot où l'on entend la syllabe. */
@Composable
internal fun SyllablePage(
    card: LessonCard.Syllable,
    pageKey: Any,
    state: LessonUiState,
    actions: LessonActions,
    onForward: () -> Unit,
    modifier: Modifier = Modifier,
) = LessonPaper(
    description = "Syllabe ${card.syllable.written}. Touche pour écouter.",
    pageKey = pageKey,
    actions = actions,
    onForward = onForward,
    modifier = modifier,
    main = { m ->
        FitInside(m) { SyllablePieces(card.syllable, state.letterStyle, spokenPiece = state.spokenPiece, onPiece = actions.onPiece) }
    },
    photo = card.example?.let { word -> { m -> PhotoZone(word, actions.onWord, m) } },
    mainShare = 0.46f,
)

/** Le mot sous sa photo, en touches-syllabes qui s'éclairent quand Léo les lit. */
@Composable
internal fun WordPage(
    word: WordEntry,
    pageKey: Any,
    state: LessonUiState,
    actions: LessonActions,
    onForward: () -> Unit,
    modifier: Modifier = Modifier,
) = LessonPaper(
    description = "Mot ${word.spokenWithArticle}. Touche pour écouter.",
    pageKey = pageKey,
    actions = actions,
    onForward = onForward,
    modifier = modifier,
    main = { m ->
        FitInside(m) {
            // Largeur minimale : un mot court n'est pas démesuré à côté d'un mot long, qui rétrécit pour tenir en entier.
            Box(Modifier.widthIn(min = adaptive(phone = 300.dp, tablet = 420.dp)), contentAlignment = Alignment.Center) {
                SyllableWordDisplay(
                    word = word,
                    style = state.letterStyle,
                    fontSize = wordFontSize(word),
                    showArticle = true,
                    highlightedSyllableIndex = state.spokenPiece?.takeIf { it >= 0 },
                    highlightAll = state.spokenPiece == SpeechSequence.WHOLE,
                    onSyllableTap = { index, _ -> actions.onPiece(index) },
                )
            }
        }
    },
    photo = { m -> PhotoZone(word, actions.onWord, m) },
    mainShare = 0.30f,
    photoFirst = true,
)

/** Carte blanche d'une page de leçon : la toucher n'importe où la fait relire en entier, la glisser tourne la page. */
@Composable
private fun LessonPaper(
    description: String,
    pageKey: Any,
    actions: LessonActions,
    onForward: () -> Unit,
    modifier: Modifier,
    main: @Composable (Modifier) -> Unit,
    photo: (@Composable (Modifier) -> Unit)?,
    /** Part de la hauteur laissée à [main] en portrait. */
    mainShare: Float,
    photoFirst: Boolean = false,
) {
    val paper = modifier
        .swipePages(pageKey, actions.onPrev, onForward)
        .card(shape = RoundedCornerShape(adaptive(phone = KlemoRadius.Card, tablet = 44.dp)))
        .clickable(role = Role.Button, onClick = actions.onRepeat)
        .semantics { contentDescription = description }
        .padding(adaptive(phone = 16.dp, compact = 10.dp, tablet = 26.dp))
    if (photo == null) {
        Box(paper, contentAlignment = Alignment.Center) { main(Modifier.fillMaxWidth().fillMaxHeight(adaptive(phone = 0.6f, compact = 0.86f, tablet = 0.6f))) }
    } else if (LocalIsTwoPane.current) {
        Row(
            paper,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 32.dp)),
        ) {
            photo(Modifier.weight(0.9f).fillMaxHeight())
            main(Modifier.weight(1.1f).fillMaxHeight(adaptive(phone = 0.8f, tablet = 0.7f)))
        }
    } else {
        Column(paper, verticalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 20.dp))) {
            if (photoFirst) photo(Modifier.weight(1f - mainShare).fillMaxWidth())
            main(Modifier.weight(mainShare).fillMaxWidth())
            if (!photoFirst) photo(Modifier.weight(1f - mainShare).fillMaxWidth())
        }
    }
}

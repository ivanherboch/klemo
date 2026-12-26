package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.FittedLetter
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.KlemoVowelInk
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LetterTracingCanvas
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PreloadPhotos
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.forHand

/** Part de la hauteur que prend au plus la lettre à tracer, en portrait. */
private const val TRACED_SHARE = 0.62f

/** En dessous, la grande lettre et les deux petites ne tiennent plus l'une sur l'autre. */
private val LOW_CARD = 120.dp

/**
 * Une lettre, tout entière sur une page : sa carte ([LetterCard]) et, dès la moyenne section ([traced]), la même à suivre du doigt.
 * En portrait, on trace dessous ; en paysage, du côté de la main de l'enfant : elle ne cache jamais la photo.
 * [cursive] : au CP, on la trace en cursive. [canTurn] : Léo a nommé la lettre, on peut la tracer ou passer à la suivante. [buttons] : la rangée du bas.
 */
@Composable
internal fun LetterPage(
    entry: AlphabetLetter,
    style: LetterStyle,
    traced: Boolean,
    cursive: Boolean,
    canTurn: Boolean,
    actions: AlphabetActions,
    modifier: Modifier = Modifier,
    buttons: @Composable () -> Unit,
) {
    PreloadPhotos(AlphabetContent.letters.run { neighbours(indexOf(entry)) }.map { it.exampleWordId })
    val gap = adaptive(phone = 12.dp, compact = 8.dp, tablet = 16.dp)
    val card: @Composable (Modifier) -> Unit = { LetterCard(entry, style, actions, it) }
    val toTrace: @Composable (Modifier) -> Unit = { LetterToTrace(entry, style, cursive, enabled = canTurn, actions, it) }
    if (traced && LocalIsTwoPane.current) {
        BoxWithConstraints(modifier) {
            val side = min(min(maxHeight, maxWidth / 2), 640.dp)
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = forHand(Arrangement.spacedBy(adaptive(phone = 16.dp, tablet = 24.dp)))) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
                    card(Modifier.weight(1f).fillMaxWidth())
                    buttons()
                }
                toTrace(Modifier.size(side))
            }
        }
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
        if (traced) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val side = min(min(maxWidth, maxHeight * TRACED_SHARE), 640.dp)
                Column(verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
                    card(Modifier.weight(1f).fillMaxWidth())
                    toTrace(Modifier.size(side))
                }
            }
        } else {
            card(Modifier.weight(1f).fillMaxWidth())
        }
        buttons()
    }
}

/**
 * La lettre dans ses trois écritures et la photo de son mot-repère : toucher la carte n'importe où fait entendre
 * « bé, comme dans banane », et la glisser tourne la page. Voyelles en bleu, comme dans la grille.
 */
@Composable
private fun LetterCard(entry: AlphabetLetter, style: LetterStyle, actions: AlphabetActions, modifier: Modifier) {
    val c = LocalKlemo.current
    val word = WordCatalog.byId[entry.exampleWordId]
    val big: @Composable (Modifier) -> Unit = { FittedLetter(entry.letter, style, it, color = if (entry.isVowel) KlemoVowelInk else c.text) }
    val photo: @Composable (Modifier) -> Unit = { m ->
        word?.photo?.let { Picture(it, m) }
    }
    BoxWithConstraints(
        modifier
            .swipePages(entry.letter, actions.onPrevLetter, actions.onNextLetter)
            .card(shape = RoundedCornerShape(adaptive(phone = KlemoRadius.Card, tablet = 44.dp)))
            .clickable(role = Role.Button, onClick = actions.onSpeakLetter)
            .semantics(mergeDescendants = true) {
                val example = word?.let { ", ${it.spokenWithArticle}" }.orEmpty()
                contentDescription = "${if (entry.isVowel) "Voyelle" else "Lettre"} ${entry.letter}$example. Touche pour écouter."
            }
            .padding(adaptive(phone = 16.dp, compact = 10.dp, tablet = 26.dp)),
    ) {
        // Sur le plus petit téléphone, les trois écritures tiennent sur une ligne : la grande lettre reste la plus grande.
        val low = maxHeight < LOW_CARD
        val letter: @Composable (Modifier) -> Unit = { m ->
            if (low) {
                Row(m, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    big(Modifier.weight(1f).fillMaxHeight())
                    OtherWritings(entry.letter, style, gap = 10.dp)
                }
            } else {
                Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
                    big(Modifier.weight(1f).fillMaxWidth())
                    OtherWritings(entry.letter, style, gap = adaptive(phone = 28.dp, tablet = 44.dp))
                }
            }
        }
        if (maxWidth > maxHeight) {
            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 32.dp)),
            ) {
                letter(Modifier.weight(if (low) 1.4f else 1f).fillMaxHeight())
                photo(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                letter(Modifier.weight(0.52f).fillMaxWidth())
                photo(Modifier.weight(0.48f).fillMaxWidth())
            }
        }
    }
}

/** La même lettre à suivre du doigt, dès que Léo l'a nommée ([enabled]). Une fois finie, une petite touche bleue l'efface pour recommencer. */
@Composable
private fun LetterToTrace(entry: AlphabetLetter, style: LetterStyle, cursive: Boolean, enabled: Boolean, actions: AlphabetActions, modifier: Modifier) {
    // Change à chaque nouvel essai : les traits déjà faits s'effacent.
    var attempt by remember(entry) { mutableIntStateOf(0) }
    var completed by remember(entry, attempt) { mutableStateOf(false) }
    Box(modifier) {
        key(entry, attempt) {
            LetterTracingCanvas(
                graphemeId = entry.letter,
                display = entry.letter,
                letterStyle = style,
                completed = completed,
                onLetterCompleted = {
                    completed = true
                    actions.onTraceCompleted()
                },
                modifier = Modifier.fillMaxSize(),
                enabled = enabled,
                // La carte montre déjà la lettre dans ses trois écritures.
                showModel = false,
                cursive = cursive,
            )
        }
        if (completed) {
            val key = adaptive(phone = 56.dp, tablet = 72.dp)
            KlemoPillButton(
                color = KlemoBlue,
                onClick = {
                    attempt++
                    actions.onSpeakLetter()
                },
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(key),
                height = key,
                icon = Icons.Rounded.Refresh,
                contentDescription = "Tracer encore",
            )
        }
    }
}

/** La même lettre dans les deux autres écritures de l'école, en petit : à voir, sans rien avoir à toucher. */
@Composable
private fun OtherWritings(letter: String, style: LetterStyle, gap: Dp) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        for (other in LetterStyle.entries - style) {
            LearningText(
                letter,
                other,
                adaptive(phone = 30.sp, compact = 24.sp, tablet = 44.sp),
                color = LocalKlemo.current.muted,
                weight = FontWeight.Medium,
            )
        }
    }
}

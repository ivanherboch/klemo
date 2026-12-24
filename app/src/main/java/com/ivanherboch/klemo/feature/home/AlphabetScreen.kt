package com.ivanherboch.klemo.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPencil
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.SlateArt
import com.ivanherboch.klemo.ui.SlateBoard
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.adaptive

private val VOWELS = setOf("a", "e", "i", "o", "u", "y")

internal val AlphabetLetter.isVowel: Boolean get() = letter in VOWELS

/** Tout ce que l'enfant peut faire dans l'abécédaire. */
@Immutable
class AlphabetActions(
    val onBack: () -> Unit = {},
    val onRepeat: () -> Unit = {},
    val onSpeakLetter: () -> Unit = {},
    val onPrevLetter: () -> Unit = {},
    val onNextLetter: () -> Unit = {},
    val onShowAllLetters: () -> Unit = {},
    val onSelectLetter: (AlphabetLetter) -> Unit = {},
    val onPlayLetters: () -> Unit = {},
    val onTrace: () -> Unit = {},
    val onTraceCompleted: () -> Unit = {},
    val onOpenSlate: () -> Unit = {},
)

/**
 * Abécédaire parlant (26 lettres, zéro texte d'interface, zéro défilement), une seule chose à la fois :
 * - une lettre en très grand avec sa photo, qui se tourne comme une page de l'imagier ([LetterPage]) ;
 * - derrière la touche « abc », le choix parmi les 26 lettres et le jeu des lettres ([AlphabetGrid]) ;
 * - derrière le crayon orange, le tracé sur un modèle ([AlphabetTracingPane]), puis l'ardoise magique, sans modèle.
 */
@Composable
fun AlphabetScreen(state: ChildHomeState, actions: AlphabetActions) {
    BackHandler(onBack = actions.onBack)
    val letter = state.alphabetLetter
    val style = state.letterStyle

    ChildScreen(background = World.LETTERS.page, gap = adaptive(phone = 12.dp, compact = 8.dp, tablet = 16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ChildBackButton(
                onClick = actions.onBack,
                contentDescription = if (state.alphabetPage == AlphabetPage.LETTER) "Retour au grand menu" else "Retour à la lettre",
            )
            when (state.alphabetPage) {
                AlphabetPage.LETTER -> AllLettersKey(style, actions.onShowAllLetters)
                AlphabetPage.ALL_LETTERS -> PlayPill("Jouer avec les lettres et leurs sons", actions.onPlayLetters)
                AlphabetPage.TRACING -> SlateKey(actions.onOpenSlate)
            }
            ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = actions.onRepeat)
        }

        val content = Modifier.weight(1f).fillMaxWidth()
        when (state.alphabetPage) {
            AlphabetPage.LETTER -> {
                LetterPage(letter, style, actions.onSpeakLetter, actions.onPrevLetter, actions.onNextLetter, content)
                PageButtons("Lettre précédente", "Lettre suivante", actions.onPrevLetter, actions.onNextLetter) {
                    KlemoPillButton(
                        color = KlemoPencil,
                        onClick = actions.onTrace,
                        modifier = Modifier.weight(0.8f),
                        height = adaptive(phone = 64.dp, tablet = 72.dp),
                        icon = Icons.Rounded.Edit,
                        iconSize = adaptive(phone = 32.dp, tablet = 38.dp),
                        contentDescription = "Tracer la lettre ${letter.letter}",
                    )
                }
            }
            AlphabetPage.ALL_LETTERS -> AlphabetGrid(
                selected = letter,
                masteredGraphemes = state.masteredGraphemes,
                style = style,
                rowSizes = when {
                    LocalIsTwoPane.current -> listOf(7, 7, 6, 6)
                    else -> adaptive(phone = listOf(4, 4, 4, 4, 4, 4, 2), tablet = listOf(5, 5, 5, 5, 3, 3))
                },
                onSelect = actions.onSelectLetter,
                modifier = content,
            )
            AlphabetPage.TRACING -> AlphabetTracingPane(
                letter = letter,
                style = style,
                speaking = state.speaking,
                onSpeak = actions.onSpeakLetter,
                onCompleted = actions.onTraceCompleted,
                onNextLetter = actions.onNextLetter,
                modifier = content,
            )
        }
    }
}

/** « Jouer », au milieu de la barre haute : on joue avec ce qu'on vient de regarder. */
@Composable
internal fun PlayPill(contentDescription: String, onClick: () -> Unit) = KlemoPillButton(
    color = KlemoGreen,
    onClick = onClick,
    modifier = Modifier.width(adaptive(phone = 124.dp, tablet = 156.dp)),
    height = adaptive(phone = 56.dp, tablet = 68.dp),
    icon = Icons.Rounded.PlayArrow,
    iconSize = adaptive(phone = 34.dp, tablet = 40.dp),
    contentDescription = contentDescription,
)

/** Petite ardoise noire et sa craie : elle ouvre l'ardoise magique, où l'on écrit sans modèle. */
@Composable
private fun SlateKey(onClick: () -> Unit) = ToyKey(
    contentDescription = "L'ardoise magique : écrire sans modèle, et Léo lit",
    onClick = onClick,
    modifier = Modifier.size(width = adaptive(phone = 124.dp, tablet = 156.dp), height = adaptive(phone = 58.dp, tablet = 68.dp)),
    color = SlateBoard,
    shape = PillShape,
    rippleColor = Color.White,
) {
    SlateArt(Modifier.fillMaxSize())
}

/** Touche « a b c » : elle ouvre le choix parmi toutes les lettres. */
@Composable
private fun AllLettersKey(style: LetterStyle, onClick: () -> Unit) {
    val c = LocalKlemo.current
    ToyKey(
        contentDescription = "Toutes les lettres",
        onClick = onClick,
        modifier = Modifier.size(width = adaptive(phone = 124.dp, tablet = 156.dp), height = adaptive(phone = 58.dp, tablet = 68.dp)),
        shape = PillShape,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((letter, color) in listOf("a" to c.text, "b" to KlemoBlue, "c" to KlemoOrange)) {
                LearningText(letter, style, adaptive(phone = 22.sp, tablet = 28.sp), color = color)
            }
        }
    }
}

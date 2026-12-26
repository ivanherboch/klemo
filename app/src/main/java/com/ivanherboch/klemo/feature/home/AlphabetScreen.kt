package com.ivanherboch.klemo.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.PlayPill
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.land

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
    val onTraceCompleted: () -> Unit = {},
)

/**
 * Abécédaire parlant (26 lettres, zéro texte d'interface, zéro défilement) :
 * - toute la lettre tient sur une page ([LetterPage]) : on l'écoute, on la regarde, on la suit du doigt, et la flèche verte mène à la suivante ;
 * - en haut, comme dans l'imagier, le bouton vert joue avec les lettres ;
 * - la touche « abc » montre les 26 lettres ([AlphabetGrid]), pour en choisir une.
 */
@Composable
fun AlphabetScreen(state: ChildHomeState, actions: AlphabetActions) {
    BackHandler(onBack = actions.onBack)
    val style = state.letterStyle

    ChildScreen(land = World.LETTERS.land(), distant = true, gap = adaptive(phone = 12.dp, compact = 8.dp, tablet = 16.dp)) {
        SpaceTopBar(state, actions.onBack, actions.onRepeat, backTo = if (state.allLetters) "Retour à la lettre" else "Retour au grand menu") {
            if (!state.allLetters) PlayPill("Jouer avec les lettres et leurs sons", actions.onPlayLetters)
        }
        val content = Modifier.weight(1f).fillMaxWidth()
        if (state.allLetters) {
            AlphabetGrid(
                selected = state.alphabetLetter,
                style = style,
                rowSizes = when {
                    LocalIsTwoPane.current -> listOf(7, 7, 6, 6)
                    else -> adaptive(phone = listOf(4, 4, 4, 4, 4, 4, 2), tablet = listOf(5, 5, 5, 5, 3, 3))
                },
                onSelect = actions.onSelectLetter,
                modifier = content,
            )
        } else {
            LetterPage(state.alphabetLetter, style, traced = state.writes, cursive = state.level == SchoolLevel.CP, canTurn = state.canTurn, actions, content) {
                NextButton(
                    "Lettre suivante",
                    actions.onNextLetter,
                    enabled = state.canTurn,
                    showHand = state.pointsNext,
                    side = { AllLettersKey(style, actions.onShowAllLetters) },
                )
            }
        }
    }
}

/** Touche « a b c » : elle ouvre le choix parmi toutes les lettres. */
@Composable
private fun RowScope.AllLettersKey(style: LetterStyle, onClick: () -> Unit) {
    val c = LocalKlemo.current
    ToyKey(
        contentDescription = "Toutes les lettres",
        onClick = onClick,
        modifier = Modifier.weight(0.5f).height(adaptive(phone = 64.dp, tablet = 72.dp)),
        shape = PillShape,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((letter, color) in listOf("a" to c.text, "b" to KlemoBlue, "c" to KlemoOrange)) {
                LearningText(letter, style, adaptive(phone = 22.sp, tablet = 28.sp), color = color)
            }
        }
    }
}

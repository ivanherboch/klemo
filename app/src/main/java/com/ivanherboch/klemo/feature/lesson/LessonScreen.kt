package com.ivanherboch.klemo.feature.lesson

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.LessonCard
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.feature.home.NextButton
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.forHand
import com.ivanherboch.klemo.ui.icons.Play
import com.ivanherboch.klemo.ui.land
import com.ivanherboch.klemo.ui.world

/** Tout ce que l'enfant peut faire dans une leçon. */
@Immutable
class LessonActions(
    val onBack: () -> Unit = {},
    val onRepeat: () -> Unit = {},
    val onPrev: () -> Unit = {},
    val onNext: () -> Unit = {},
    /** Dernière page vue : place aux jeux sur ce qui vient d'être appris. */
    val onPlay: () -> Unit = {},
    val onPiece: (Int) -> Unit = {},
    val onWord: () -> Unit = {},
    val onChoose: () -> Unit = {},
    val onSelect: (Lesson) -> Unit = {},
)

/**
 * Leçon de syllabes ou de mots (zéro texte d'interface, zéro défilement), sur le modèle de l'abécédaire :
 * - une syllabe ou un mot par page, que Léo lit morceau par morceau ;
 * - la flèche verte mène à la page suivante et devient, à la dernière, le bouton pour jouer ;
 * - derrière la touche du haut, le choix parmi toutes les leçons ([LessonGrid]).
 */
@Composable
fun LessonScreen(state: LessonUiState, actions: LessonActions) {
    BackHandler(onBack = actions.onBack)
    val syllables = state.lesson.mode == SessionMode.SYLLABLES
    ChildScreen(
        land = state.lesson.mode.world.land(),
        distant = true,
        gap = adaptive(phone = 12.dp, compact = 8.dp, tablet = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = forHand(Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)),
        ) {
            ChildBackButton(
                onClick = actions.onBack,
                contentDescription = if (state.choosing) "Retour à la leçon" else "Retour",
            )
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center) {
                if (!state.choosing) LessonKey(state, actions.onChoose, Modifier.widthIn(max = adaptive(phone = 220.dp, tablet = 320.dp)))
            }
            ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = actions.onRepeat)
        }

        val content = Modifier.weight(1f).fillMaxWidth()
        if (state.choosing) {
            LessonGrid(state, actions.onSelect, content)
            return@ChildScreen
        }
        val forward = if (state.isLastPage) actions.onPlay else actions.onNext
        val pageKey = state.lesson.number to state.page
        when (val card = state.card) {
            is LessonCard.Syllable -> SyllablePage(card, pageKey, state, actions, forward, content)
            is LessonCard.Word -> WordPage(card.word, pageKey, state, actions, forward, content)
        }
        NextButton(
            description = if (state.isLastPage) "Jouer avec ce que tu viens d'apprendre" else if (syllables) "Syllabe suivante" else "Mot suivant",
            onNext = forward,
            enabled = state.canTurn,
            showHand = state.pointsNext,
            icon = if (state.isLastPage) Icons.Rounded.Play else Icons.AutoMirrored.Rounded.ArrowForward,
        )
    }
}

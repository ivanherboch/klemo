package com.ivanherboch.klemo.feature.exercise

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.KlemoSuccessBg
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.arrives
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.forHand
import com.ivanherboch.klemo.ui.leoSize
import com.ivanherboch.klemo.ui.rememberFlash
import kotlinx.coroutines.delay

private const val TAPPED_SYLLABLE_MS = 700L

/** Durée d'une syllabe sous le « doigt de lecture ». */
private const val READING_FINGER_MS = 380L

/** « Lis le mot, puis touche l'image » : le mot écrit et les photos à choisir. */
@Composable
internal fun WordMatchLayout(
    ex: Exercise.WordMatchPicture,
    mood: LeoMood,
    session: ExerciseSessionState,
    style: LetterStyle,
    highlightedWordId: String?,
    readingSyllableIndex: Int?,
    actions: ExerciseActions,
    modifier: Modifier = Modifier,
) {
    val word = WordCatalog.byId[ex.wordId] ?: return
    val leo: @Composable () -> Unit = { LeoMascot(mood = mood, size = leoSize(), showsSuccess = false, onClick = actions.onRepeat) }
    val wordCard: @Composable () -> Unit = {
        WordToReadCard(
            modifier = Modifier.arrives(),
            word = word,
            key = ex.id,
            solved = session.isSettled,
            // Quand Léo lit avec l'enfant, et dès la première erreur quand il lit seul, les syllabes s'écoutent.
            syllablesSpeak = ex.readAloud || session.isSettled || session.attemptsOnCurrent >= 1,
            readingSyllableIndex = readingSyllableIndex,
            style = style,
            onPlayWord = { actions.onPlayWordHint(ex.wordId) },
            onPlaySyllable = { actions.onPlayWordSyllable(word.id, it) },
            onEncourageReading = actions.onEncourageReading,
        )
    }
    val photos: @Composable (Modifier) -> Unit = { m ->
        PhotoChoicesGrid(ex.choiceWordIds, correctId = ex.wordId, session, highlightedWordId, actions.onChoiceSelected, m)
    }

    if (LocalIsTwoPane.current) {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = forHand(Arrangement.spacedBy(adaptive(phone = 18.dp, tablet = 26.dp))),
        ) {
            Column(
                Modifier.weight(0.95f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 20.dp), Alignment.CenterVertically),
            ) {
                leo()
                wordCard()
            }
            photos(Modifier.weight(1.25f).fillMaxHeight().arrives())
        }
    } else {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(adaptive(phone = 14.dp, tablet = 20.dp), Alignment.CenterVertically),
        ) {
            leo()
            wordCard()
            photos(Modifier.weight(1f).fillMaxWidth().arrives())
        }
    }
}

/**
 * Le mot à lire. Tant que l'enfant n'a pas essayé, le toucher fait glisser un « doigt de lecture » silencieux de gauche
 * à droite ; ensuite ses syllabes se font entendre, puis le mot entier une fois la réponse connue.
 */
@Composable
private fun WordToReadCard(
    word: WordEntry,
    key: Any,
    solved: Boolean,
    syllablesSpeak: Boolean,
    readingSyllableIndex: Int?,
    style: LetterStyle,
    onPlayWord: () -> Unit,
    onPlaySyllable: (String) -> Unit,
    onEncourageReading: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val open = LocalAnswersOpen.current
    var highlighted by rememberFlash<Int>(key, TAPPED_SYLLABLE_MS, enabled = syllablesSpeak)
    var readingRun by remember(key) { mutableIntStateOf(0) }
    LaunchedEffect(key, readingRun) {
        if (readingRun > 0 && !syllablesSpeak) {
            for (index in word.syllables.indices) {
                highlighted = index
                delay(READING_FINGER_MS)
            }
            highlighted = null
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .card(if (solved) KlemoSuccessBg else Color.White, ring = c.green.takeIf { solved })
            .clickable(enabled = open && (!syllablesSpeak || solved), role = Role.Button) {
                if (solved) {
                    onPlayWord()
                } else {
                    readingRun++
                    onEncourageReading()
                }
            }
            .padding(
                horizontal = adaptive(phone = 16.dp, tablet = 24.dp),
                vertical = adaptive(phone = 20.dp, compact = 14.dp, tablet = 24.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        SyllableWordDisplay(
            word = word,
            style = style,
            fontSize = adaptive(phone = 44.sp, compact = 36.sp, tablet = 52.sp),
            showArcs = true,
            showArticle = true,
            revealToTalkBack = solved,
            highlightedSyllableIndex = readingSyllableIndex ?: highlighted,
            onSyllableTap = if (syllablesSpeak) {
                { index, syllable ->
                    if (open) {
                        highlighted = index
                        onPlaySyllable(syllable)
                    }
                }
            } else {
                null
            },
        )
    }
}

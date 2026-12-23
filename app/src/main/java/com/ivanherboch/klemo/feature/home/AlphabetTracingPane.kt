package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LetterTracingCanvas
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.adaptive

/** Ardoise de l'abécédaire : Léo dit la lettre, l'enfant la trace, puis recommence ou passe à la suivante. */
@Composable
internal fun AlphabetTracingPane(
    letter: AlphabetLetter,
    style: LetterStyle,
    speaking: Boolean,
    onSpeak: () -> Unit,
    onCompleted: () -> Unit,
    onNextLetter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fb = LocalFeedback.current
    val twoPane = LocalIsTwoPane.current
    // Change à chaque nouvel essai : les traits déjà faits s'effacent.
    var attempt by remember(letter) { mutableIntStateOf(0) }
    var completed by remember(letter, attempt) { mutableStateOf(false) }
    val slate: @Composable (Modifier) -> Unit = { m ->
        Box(m, contentAlignment = Alignment.Center) {
            key(letter, attempt) {
                LetterTracingCanvas(
                    graphemeId = letter.letter,
                    display = letter.letter,
                    letterStyle = style,
                    completed = completed,
                    // Un simple retour tactile entre deux traits : redire toute la lettre couperait l'élan.
                    onStrokeCompleted = { fb?.key() },
                    onLetterCompleted = {
                        completed = true
                        onCompleted()
                    },
                    modifier = Modifier
                        .widthIn(max = adaptive(phone = 460.dp, tablet = 640.dp))
                        .aspectRatio(1f, matchHeightConstraintsFirst = twoPane),
                )
            }
        }
    }
    val leoAndButtons: @Composable () -> Unit = {
        LeoMascot(
            mood = if (completed) LeoMood.CELEBRATING else if (speaking) LeoMood.SPEAKING else LeoMood.IDLE,
            size = if (twoPane) adaptive(phone = 124.dp, tablet = 168.dp) else adaptive(phone = 90.dp, tablet = 140.dp),
            onClick = onSpeak,
        )
        if (completed) {
            AfterTraceButtons(
                onReset = {
                    attempt++
                    onSpeak()
                },
                onNextLetter = onNextLetter,
            )
        }
    }

    if (twoPane) {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 18.dp, tablet = 28.dp)),
        ) {
            Column(
                Modifier.widthIn(min = adaptive(phone = 184.dp, tablet = 220.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                leoAndButtons()
            }
            slate(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 20.dp)),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                leoAndButtons()
            }
            slate(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

/** Une fois la lettre finie : refaire (bleu, petit) ou lettre suivante (vert, grand). */
@Composable
private fun AfterTraceButtons(onReset: () -> Unit, onNextLetter: () -> Unit) {
    val small = adaptive(phone = 64.dp, tablet = 74.dp)
    val big = adaptive(phone = 76.dp, tablet = 88.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 18.dp)),
    ) {
        KlemoPillButton(
            colors = KlemoBlue,
            onClick = onReset,
            modifier = Modifier.size(small),
            height = small,
            icon = Icons.Rounded.Refresh,
            contentDescription = "Tracer encore",
        )
        KlemoPillButton(
            colors = KlemoGreen,
            onClick = onNextLetter,
            modifier = Modifier.width(big * 1.4f),
            height = big,
            icon = Icons.AutoMirrored.Rounded.ArrowForward,
            iconSize = adaptive(phone = 42.dp, tablet = 48.dp),
            contentDescription = "Lettre suivante",
        )
    }
}

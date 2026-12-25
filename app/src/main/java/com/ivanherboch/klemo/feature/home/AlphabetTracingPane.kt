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
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LetterTracingCanvas
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.forHand

/** Tracé de l'abécédaire : Léo dit la lettre, l'enfant la trace ; la flèche verte mène à la suivante, et la touche bleue, une fois la lettre finie, la refait. */
@Composable
internal fun AlphabetTracingPane(
    letter: AlphabetLetter,
    style: LetterStyle,
    speaking: Boolean,
    canTurn: Boolean,
    onSpeak: () -> Unit,
    onCompleted: () -> Unit,
    onNextLetter: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
    val leo: @Composable () -> Unit = {
        LeoMascot(
            mood = if (completed) LeoMood.CELEBRATING else if (speaking) LeoMood.SPEAKING else LeoMood.IDLE,
            size = if (twoPane) adaptive(phone = 124.dp, tablet = 168.dp) else adaptive(phone = 90.dp, tablet = 140.dp),
            onClick = onSpeak,
        )
    }
    val buttons: @Composable (Modifier) -> Unit = { m ->
        val small = adaptive(phone = 64.dp, tablet = 74.dp)
        NextButton(
            "Lettre suivante",
            onNextLetter,
            m,
            enabled = canTurn,
            side = if (!completed) null else ({
                KlemoPillButton(
                    color = KlemoBlue,
                    onClick = {
                        attempt++
                        onSpeak()
                    },
                    modifier = Modifier.size(small),
                    height = small,
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Tracer encore",
                )
            }),
        )
    }

    if (twoPane) {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = forHand(Arrangement.spacedBy(adaptive(phone = 18.dp, tablet = 28.dp))),
        ) {
            Column(
                Modifier.width(adaptive(phone = 192.dp, tablet = 240.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                leo()
                buttons(Modifier)
            }
            slate(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 20.dp)),
        ) {
            leo()
            slate(Modifier.weight(1f).fillMaxWidth())
            buttons(Modifier)
        }
    }
}

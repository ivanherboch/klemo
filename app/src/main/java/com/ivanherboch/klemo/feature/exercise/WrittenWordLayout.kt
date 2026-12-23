package com.ivanherboch.klemo.feature.exercise

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.CheckBadge
import com.ivanherboch.klemo.ui.FitInside
import com.ivanherboch.klemo.ui.KlemoSuccessBg
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive

/** « Touche le mot : lama » : sa photo, et deux ou trois mots écrits l'un sous l'autre, une couleur par syllabe comme dans la leçon. */
@Composable
internal fun WrittenWordLayout(
    ex: Exercise.WordListenChoose,
    session: ExerciseSessionState,
    style: LetterStyle,
    onListen: () -> Unit,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val picture: @Composable () -> Unit = {
        WordCatalog.byId[ex.wordId]?.let { PICTURE_RES[it.pictureKey] }?.let { WordPictureCard(it, onListen) }
    }
    val words: @Composable (Modifier) -> Unit = { m ->
        Column(
            m.widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(adaptive(phone = 14.dp, compact = 10.dp, tablet = 22.dp), Alignment.CenterVertically),
        ) {
            for (word in ex.choiceWordIds.mapNotNull(WordCatalog.byId::get)) {
                // Sur un petit écran, les cartes se partagent la hauteur au lieu de déborder.
                val card = Modifier.weight(1f, fill = false).fillMaxWidth().height(adaptive(phone = 112.dp, compact = 78.dp, tablet = 148.dp))
                WrittenWordCard(word, ChoiceStatus(session, word.id, ex.wordId), style, onClick = { onChoice(word.id) }, modifier = card)
            }
        }
    }
    if (LocalIsTwoPane.current) {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 32.dp)),
        ) {
            Box(Modifier.weight(0.75f), contentAlignment = Alignment.Center) { picture() }
            words(Modifier.weight(1.25f))
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            picture()
            words(Modifier.weight(1f, fill = false).fillMaxWidth().padding(top = 12.dp))
        }
    }
}

@Composable
private fun WrittenWordCard(word: WordEntry, status: ChoiceStatus, style: LetterStyle, onClick: () -> Unit, modifier: Modifier) {
    val alpha by animateFloatAsState(status.targetAlpha, label = "wordAlpha")
    ToyKey(
        contentDescription = "Mot écrit : ${word.written}",
        color = if (status.highlighted) KlemoSuccessBg else Color.White,
        ring = LocalKlemo.current.green.takeIf { status.highlighted },
        enabled = !status.eliminated,
        onClick = onClick,
        modifier = modifier.alpha(alpha),
    ) {
        FitInside(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = adaptive(phone = 14.dp, compact = 8.dp, tablet = 20.dp))) {
            SyllableWordDisplay(word = word, style = style, fontSize = 46.sp)
        }
        if (status.highlighted) CheckBadge(Modifier.align(Alignment.TopEnd).padding(10.dp))
    }
}

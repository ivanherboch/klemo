package com.ivanherboch.klemo.feature.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoKeyBg
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.icons.VpnKey

/** Fin de séance : Léo fait la fête, les sons travaillés s'écoutent encore, puis on rentre ou on rejoue. */
@Composable
internal fun CelebrationContent(
    state: StepUiState,
    session: ExerciseSessionState,
    actions: ExerciseActions,
    modifier: Modifier = Modifier,
) {
    val fb = LocalFeedback.current
    LaunchedEffect(Unit) { fb?.party() }

    if (LocalIsTwoPane.current) {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 28.dp)),
        ) {
            Column(
                Modifier.weight(0.85f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                LeoMascot(mood = LeoMood.CELEBRATING, size = adaptive(phone = 148.dp, compact = 112.dp, tablet = 188.dp))
                if (session.celebratedKlemo) KlemoBanner(state.letterStyle)
            }
            Column(
                Modifier.weight(1.15f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
            ) {
                KeysCard(state, session, actions.onPlaySound)
                EndButtons(onHome = actions.onExit, onReplay = actions.onReplaySession)
            }
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            LeoMascot(
                mood = LeoMood.CELEBRATING,
                size = adaptive(phone = if (session.celebratedKlemo) 118.dp else 140.dp, tablet = 176.dp),
            )
            if (session.celebratedKlemo) KlemoBanner(state.letterStyle)
            KeysCard(state, session, actions.onPlaySound)
            EndButtons(onHome = actions.onExit, onReplay = actions.onReplaySession)
        }
    }
}

/** L'enfant a lu « Klémo » : le nom de l'application lui appartient. */
@Composable
private fun KlemoBanner(style: LetterStyle) {
    val word = WordCatalog.byId[WordCatalog.KLEMO_ID] ?: return
    Row(
        Modifier
            .fillMaxWidth()
            .card(KlemoKeyBg, LocalKlemo.current.gold)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Bravo, tu sais lire Klémo !" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
    ) {
        Picture(
            R.drawable.pic_klemo,
            Modifier
                .size(adaptive(phone = 68.dp, compact = 54.dp, tablet = 84.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .padding(4.dp),
        )
        SyllableWordDisplay(
            word = word,
            style = style,
            fontSize = adaptive(phone = 36.sp, compact = 28.sp, tablet = 44.sp),
            showArcs = true,
            showArticle = false,
        )
    }
}

/** Sons travaillés pendant la séance ; ceux qui sont maîtrisés brillent en or. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeysCard(state: StepUiState, session: ExerciseSessionState, onPlaySound: (String) -> Unit) {
    val c = LocalKlemo.current
    val practiced = session.practicedGraphemes.ifEmpty { session.newlyMasteredGraphemes }.sorted()
    val gap = adaptive(phone = 10.dp, tablet = 14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .card(Color.White, c.gold)
            .padding(adaptive(phone = 18.dp, compact = 12.dp, tablet = 24.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, compact = 8.dp, tablet = 16.dp)),
    ) {
        Icon(
            Icons.Rounded.VpnKey,
            contentDescription = null,
            tint = c.gold,
            modifier = Modifier.size(adaptive(phone = 44.dp, compact = 34.dp, tablet = 52.dp)),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            for (id in practiced) {
                val isNew = id in session.newlyMasteredGraphemes
                SoundBubble(
                    sound = Progression.graphemeById[id]?.display ?: Progression.displayToken(id),
                    isNew = isNew,
                    mastered = isNew || state.graphemeStates[id]?.let(SpacedReview::isMastered) == true,
                    style = state.letterStyle,
                    onClick = { onPlaySound(id) },
                )
            }
        }
    }
}

@Composable
private fun SoundBubble(sound: String, isNew: Boolean, mastered: Boolean, style: LetterStyle, onClick: () -> Unit) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val size = adaptive(phone = 58.dp, compact = 48.dp, tablet = 72.dp)
    Box(
        Modifier
            .widthIn(min = size)
            .height(size)
            .clip(CircleShape)
            .background(if (mastered) KlemoKeyBg else c.bg)
            .border(3.dp, if (mastered) c.gold else c.outline, CircleShape)
            .clickable(role = Role.Button) {
                fb?.key()
                onClick()
            }
            .padding(horizontal = adaptive(phone = 10.dp, tablet = 14.dp))
            .semantics {
                contentDescription = if (isNew) "Nouvelle clé gagnée : $sound, touche pour écouter" else "Son travaillé : $sound, touche pour écouter"
            },
        contentAlignment = Alignment.Center,
    ) {
        LearningText(
            text = sound,
            style = style,
            fontSize = when {
                sound.length >= 3 -> adaptive(phone = 18.sp, tablet = 22.sp)
                sound.length == 2 -> adaptive(phone = 22.sp, tablet = 28.sp)
                else -> adaptive(phone = 26.sp, tablet = 32.sp)
            },
            color = if (mastered) c.goldText else c.text,
        )
    }
}

@Composable
private fun EndButtons(onHome: () -> Unit, onReplay: () -> Unit) {
    val height = adaptive(phone = 78.dp, compact = 64.dp, tablet = 88.dp)
    Row(
        Modifier.widthIn(max = 720.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 14.dp, tablet = 20.dp)),
    ) {
        KlemoPillButton(
            colors = KlemoBlue,
            onClick = onHome,
            modifier = Modifier.weight(1f),
            height = height,
            icon = Icons.Rounded.Home,
            iconSize = adaptive(phone = 44.dp, compact = 36.dp, tablet = 44.dp),
            contentDescription = "Retour au grand menu",
        )
        KlemoPillButton(
            colors = KlemoGreen,
            onClick = onReplay,
            modifier = Modifier.weight(1f),
            height = height,
            icon = Icons.Rounded.PlayArrow,
            iconSize = adaptive(phone = 48.dp, compact = 38.dp, tablet = 48.dp),
            contentDescription = "Rejouer une séance",
        )
    }
}

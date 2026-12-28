package com.ivanherboch.klemo.feature.voicelab

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoSheet
import com.ivanherboch.klemo.ui.KlemoTextField
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.GraphicEq
import com.ivanherboch.klemo.ui.icons.ThumbDown
import com.ivanherboch.klemo.ui.icons.ThumbUp
import com.ivanherboch.klemo.ui.icons.VolumeOff
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.Flaw
import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.Verdict

/** Le mot cherché, et quels avis montrer. */
@Composable
internal fun SearchControls(state: VoiceLabState, actions: VoiceLabActions) {
    // Le champ garde ce qu'on tape : attendre la réponse du ViewModel ferait sauter le curseur.
    var query by remember { mutableStateOf(state.query) }
    Column {
        KlemoTextField(
            value = query,
            onValueChange = {
                query = it
                actions.onSearch(it)
            },
            label = "Une lettre, une syllabe ou un mot",
            modifier = Modifier.fillMaxWidth(),
        )
        ChipRow(ReviewFilter.entries, isSelected = { it == state.filter }, label = { it.label }, onSelect = actions.onSelectFilter)
        if (state.engineInfo.mediaVolumeZero) {
            KlemoButton("Remettre le son", actions.onUnmute, Modifier.fillMaxWidth(), accent = LocalKlemo.current.red, icon = Icons.AutoMirrored.Rounded.VolumeOff, variant = ButtonVariant.PRIMARY)
        }
    }
}

/** Tous les sons trouvés, un par ligne : toucher la ligne le fait entendre, le pouce le juge. */
@Composable
internal fun SearchResults(state: VoiceLabState, actions: VoiceLabActions, modifier: Modifier) {
    val found = remember(state.sounds, state.reviews, state.query, state.filter) { state.found }
    if (found.isEmpty()) {
        Box(modifier.padding(top = 24.dp), contentAlignment = Alignment.TopCenter) {
            Text(if (state.showsBad && state.counts.bad == 0) "Plus aucun son mauvais." else "Aucun son ne correspond.", color = LocalKlemo.current.muted, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
        return
    }
    LazyVerticalGrid(GridCells.Adaptive(300.dp), modifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        items(found, key = { it.id }) { SoundRow(it, state, actions) }
    }
}

@Composable
private fun SoundRow(sound: BenchSound, state: VoiceLabState, actions: VoiceLabActions) {
    val c = LocalKlemo.current
    val review = state.reviewOf(sound)
    val written = sound.written()
    val playing = state.playingId == sound.id
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).heightIn(min = 56.dp).clickable(onClickLabel = "écouter", role = Role.Button) { actions.onPlay(sound) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                if (playing) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = c.blueText,
                modifier = Modifier.size(24.dp),
            )
            Column {
                Text(written.joinToString(", "), color = c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                sound.expected()?.let { Caption("$it") }
                val old = state.outdated[sound.id]
                if (old != null) Caption("Refait depuis votre avis" + if (old.remark.isEmpty()) "" else " (${old.remark})")
                if (review.remark.isNotEmpty()) Caption(review.remark, color = c.redText)
            }
        }
        if (review.verdict == Verdict.BAD || review.remark.isNotEmpty()) {
            KlemoIconButton(Icons.Rounded.Edit, "Dire ce qui ne va pas dans ${written.first()}", { actions.onOpenRemark(sound) }, accent = c.blue)
        }
        KlemoIconButton(Icons.Rounded.ThumbDown, "${written.first()} : mauvais", { actions.onSetVerdict(sound, Verdict.BAD) }, accent = c.red, selected = review.verdict == Verdict.BAD)
        KlemoIconButton(Icons.Rounded.ThumbUp, "${written.first()} : bon", { actions.onSetVerdict(sound, Verdict.GOOD) }, accent = c.green, selected = review.verdict == Verdict.GOOD)
    }
}

/** Ce qui ne va pas dans un son : des reproches tout prêts, et quelques mots si besoin, gardés au fil de la frappe. */
@Composable
internal fun RemarkSheet(
    sound: BenchSound,
    review: ItemReview,
    onPlay: () -> Unit,
    onToggleFlaw: (Flaw) -> Unit,
    onComment: (String) -> Unit,
    onClose: () -> Unit,
) {
    val c = LocalKlemo.current
    var comment by remember(sound.id) { mutableStateOf(review.comment) }
    KlemoSheet(title = "Ce qui ne va pas dans « ${sound.written().first()} »", onClose = onClose) {
        sound.expected()?.let { Caption("Léo doit dire $it.") }
        ChipRow(Flaw.entries, isSelected = { it in review.flaws }, label = { it.label }, onSelect = onToggleFlaw, accent = { c.red })
        KlemoTextField(
            value = comment,
            onValueChange = {
                comment = it
                onComment(it)
            },
            label = "Avec vos mots",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        KlemoButton("Réécouter", onPlay, Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Rounded.VolumeUp)
    }
}

package com.ivanherboch.klemo.feature.voicelab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.InfoPill
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.KlemoTextField
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.icons.GraphicEq
import com.ivanherboch.klemo.ui.icons.RecordVoiceOver
import com.ivanherboch.klemo.ui.icons.RestartAlt
import com.ivanherboch.klemo.ui.icons.ThumbDown
import com.ivanherboch.klemo.ui.icons.ThumbUp
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.VoiceItem
import com.ivanherboch.klemo.voice.VoiceSource

/** Un son, une syllabe ou un mot à juger. [playing] : source entendue en ce moment, nulle si l'élément se tait. */
@Composable
internal fun VoiceItemCard(item: VoiceItem, review: ItemReview, playing: VoiceSource?, editing: Boolean, actions: VoiceLabActions) {
    val c = LocalKlemo.current
    val ring = when {
        playing != null -> c.select
        review.verdict == Verdict.GOOD -> c.green
        review.verdict == Verdict.BAD -> c.red
        else -> null
    }
    Column(
        Modifier
            .fillMaxWidth()
            .card(c.surface, ring, ringWidth = 3.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ItemHeading(item, playing, editing, onToggleEdit = { actions.onToggleEdit(item.id) })
        if (item.note.isNotBlank()) Caption(item.note)
        if (review.comment.isNotBlank() && !editing) Caption("Remarque : ${review.comment}", color = c.blueText)
        KlemoPillButton(
            label = "Écouter",
            color = KlemoBlue,
            onClick = { actions.onPlay(item) },
            modifier = Modifier.fillMaxWidth(),
            height = 50.dp,
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = "Écouter ${item.written}",
        )
        EqualRow {
            VerdictButton("Bon", Icons.Rounded.ThumbUp, c.green, chosen = review.verdict == Verdict.GOOD) {
                actions.onSetVerdict(item.id, Verdict.GOOD)
            }
            VerdictButton("Mauvais", Icons.Rounded.ThumbDown, c.red, chosen = review.verdict == Verdict.BAD) {
                actions.onSetVerdict(item.id, Verdict.BAD)
            }
        }
        if (editing) CommentEditor(item, review.comment, actions)
    }
}

/** Texte affiché en grand (`written`), catégorie et bouton de remarque. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemHeading(item: VoiceItem, playing: VoiceSource?, editing: Boolean, onToggleEdit: () -> Unit) {
    val c = LocalKlemo.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.written, color = c.text, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold)
            FlowRow(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                InfoPill(item.category.label)
                if (playing != null) InfoPill(playing.label, icon = Icons.Rounded.GraphicEq, accent = c.blue)
            }
        }
        KlemoIconButton(
            icon = Icons.Rounded.Edit,
            contentDescription = "Écrire une remarque sur ${item.written}",
            onClick = onToggleEdit,
            selected = editing,
            accent = c.blue,
        )
    }
}

@Composable
private fun RowScope.VerdictButton(label: String, icon: ImageVector, accent: Color, chosen: Boolean, onClick: () -> Unit) {
    KlemoButton(
        label = label,
        onClick = onClick,
        modifier = Modifier.weight(1f),
        accent = accent,
        variant = if (chosen) ButtonVariant.PRIMARY else ButtonVariant.OUTLINED,
        icon = icon,
    )
}

/** Remarque libre, enregistrée au fil de la frappe. */
@Composable
private fun CommentEditor(item: VoiceItem, initialComment: String, actions: VoiceLabActions) {
    var comment by remember(item.id) { mutableStateOf(initialComment) }
    KlemoTextField(
        value = comment,
        onValueChange = {
            comment = it
            actions.onUpdateComment(item.id, it)
        },
        label = "Ce qui ne va pas",
        modifier = Modifier.fillMaxWidth(),
    )
}

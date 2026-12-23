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
    val spoken = review.customSpoken ?: item.spoken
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
        ItemHeading(item, modified = spoken != item.spoken, playing, editing, onToggleEdit = { actions.onToggleEdit(item.id) })
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Envoyé au TTS : « $spoken »", color = c.text, style = MaterialTheme.typography.bodyMedium)
            if (!item.ipa.isNullOrBlank()) Caption("IPA : /${item.ipa}/")
            if (item.note.isNotBlank()) Caption(item.note)
            if (review.comment.isNotBlank() && !editing) Caption("Remarque : ${review.comment}", color = c.blueText)
        }
        ListenButtons(item, spoken, actions)
        if (item.variants.isNotEmpty() && !editing) VariantChips(item, spoken, actions)
        EqualRow {
            VerdictButton("Bon", Icons.Rounded.ThumbUp, c.green, chosen = review.verdict == Verdict.GOOD) {
                actions.onSetVerdict(item.id, Verdict.GOOD)
            }
            VerdictButton("Mauvais", Icons.Rounded.ThumbDown, c.red, chosen = review.verdict == Verdict.BAD) {
                actions.onSetVerdict(item.id, Verdict.BAD)
            }
        }
        if (editing) SpokenEditor(item, spoken, review.comment, actions)
    }
}

/** Texte affiché en grand (`written`), catégorie et bouton de correction. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemHeading(item: VoiceItem, modified: Boolean, playing: VoiceSource?, editing: Boolean, onToggleEdit: () -> Unit) {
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
                if (modified) InfoPill("spoken modifié", accent = c.gold)
                if (playing != null) InfoPill(playing.label, icon = Icons.Rounded.GraphicEq, accent = c.blue)
            }
        }
        KlemoIconButton(
            icon = Icons.Rounded.Edit,
            contentDescription = "Modifier la prononciation de ${item.written}",
            onClick = onToggleEdit,
            selected = editing,
            accent = c.blue,
        )
    }
}

/** Prononciations à comparer : un appui fait entendre la variante et la garde pour le bilan. */
@Composable
private fun VariantChips(item: VoiceItem, spoken: String, actions: VoiceLabActions) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Caption("Touchez pour comparer, puis laissez choisie la meilleure :")
        ChipRow(
            options = listOf(item.spoken) + item.variants,
            isSelected = { it == spoken },
            label = { it },
            onSelect = { variant ->
                actions.onUpdateSpoken(item.id, variant)
                actions.onPlay(item, PlaybackMode.TTS_PLAIN, variant)
            },
        )
    }
}

/** Boutons d'écoute : comparaison directe Clip / TTS / IPA pour les sons, voix de synthèse pour le reste. */
@Composable
private fun ListenButtons(item: VoiceItem, spoken: String, actions: VoiceLabActions) {
    val written = item.written
    EqualRow {
        if (item.clipKey != null) {
            ListenButton("Clip", KlemoBlue, Icons.Rounded.GraphicEq, "Écouter le clip de $written") {
                actions.onPlay(item, PlaybackMode.CLIP_ONLY, null)
            }
            ListenButton("TTS", KlemoOrange, Icons.AutoMirrored.Rounded.VolumeUp, "Écouter $written avec le TTS texte") {
                actions.onPlay(item, PlaybackMode.TTS_PLAIN, spoken)
            }
            ListenButton("IPA", KlemoGreen, Icons.Rounded.RecordVoiceOver, "Écouter $written avec SSML IPA") {
                actions.onPlay(item, PlaybackMode.TTS_SSML, spoken)
            }
        } else {
            ListenButton("Écouter (TTS)", KlemoBlue, Icons.AutoMirrored.Rounded.VolumeUp, "Écouter $written", maxSize = 16.sp) {
                actions.onPlay(item, PlaybackMode.TTS_PLAIN, spoken)
            }
            if (!item.ipa.isNullOrBlank()) {
                ListenButton("IPA", KlemoOrange, Icons.Rounded.RecordVoiceOver, "Écouter $written avec SSML IPA", weight = 0.55f) {
                    actions.onPlay(item, PlaybackMode.TTS_SSML, spoken)
                }
            }
        }
    }
}

@Composable
private fun RowScope.ListenButton(
    label: String,
    color: Color,
    icon: ImageVector,
    description: String,
    weight: Float = 1f,
    maxSize: TextUnit = 15.sp,
    onClick: () -> Unit,
) {
    KlemoPillButton(
        label = label,
        color = color,
        onClick = onClick,
        modifier = Modifier.weight(weight),
        height = 50.dp,
        maxSize = maxSize,
        icon = icon,
        contentDescription = description,
    )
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

/** Correction du texte envoyé à la voix et remarque libre, enregistrées au fil de la frappe. */
@Composable
private fun SpokenEditor(item: VoiceItem, initialSpoken: String, initialComment: String, actions: VoiceLabActions) {
    val c = LocalKlemo.current
    var spoken by remember(item.id) { mutableStateOf(initialSpoken) }
    var comment by remember(item.id) { mutableStateOf(initialComment) }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KlemoRadius.L))
            .background(c.surfaceSubtle)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Corriger la prononciation", color = c.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        KlemoTextField(
            value = spoken,
            onValueChange = {
                spoken = it
                actions.onUpdateSpoken(item.id, it)
            },
            label = "Texte prononcé (spoken)",
            modifier = Modifier.fillMaxWidth(),
        )
        KlemoTextField(
            value = comment,
            onValueChange = {
                comment = it
                actions.onUpdateComment(item.id, it)
            },
            label = "Remarque (facultatif)",
            modifier = Modifier.fillMaxWidth(),
        )
        EqualRow {
            KlemoButton(
                "Tester",
                onClick = {
                    actions.onUpdateSpoken(item.id, spoken)
                    actions.onPlay(item, PlaybackMode.TTS_PLAIN, spoken.ifBlank { item.spoken })
                },
                modifier = Modifier.weight(1f),
                accent = c.blue,
                variant = ButtonVariant.PRIMARY,
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
            )
            KlemoButton(
                "Défaut",
                onClick = {
                    spoken = item.spoken
                    actions.onUpdateSpoken(item.id, item.spoken)
                },
                modifier = Modifier.weight(1f),
                variant = ButtonVariant.OUTLINED,
                icon = Icons.Rounded.RestartAlt,
            )
        }
    }
}

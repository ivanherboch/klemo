package com.ivanherboch.klemo.feature.voicelab

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.InfoPill
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoCoral
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.MissingVoiceCard
import com.ivanherboch.klemo.ui.SpeechRateChips
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.icons.DeleteOutline
import com.ivanherboch.klemo.ui.icons.Hearing
import com.ivanherboch.klemo.ui.icons.RecordVoiceOver
import com.ivanherboch.klemo.ui.icons.Stop
import com.ivanherboch.klemo.ui.icons.ThumbDown
import com.ivanherboch.klemo.ui.icons.ThumbUp
import com.ivanherboch.klemo.ui.icons.VolumeOff
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceEngineInfo

/** En-tête : avancée des avis et voix détectée sur l'appareil. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HeaderCard(state: VoiceLabState, compact: Boolean, actions: VoiceLabActions) {
    val c = LocalKlemo.current
    val counts = state.globalCounts
    val info = state.engineInfo
    Column(
        Modifier
            .fillMaxWidth()
            .card(c.surface)
            .padding(if (compact) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (actions.onBack != null) {
                KlemoIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Retour à l'Espace parents", actions.onBack, accent = c.blue)
            } else {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (compact) 40.dp else 48.dp)
                        .clip(RoundedCornerShape(KlemoRadius.M))
                        .background(World.WORDS.tile),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "Klémo · Banc d'écoute",
                    color = c.text,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Caption(
                    if (state.page == LabPage.VOICES) "Quelle voix pour Léo ?"
                    else "Voix v${BuildConfig.VERSION_NAME} · ${counts.rated}/${counts.total} évalués",
                )
            }
            if (state.reviews.isNotEmpty()) {
                KlemoIconButton(Icons.Rounded.DeleteOutline, "Réinitialiser les avis", actions.onAskClear, accent = c.red)
            }
        }

        ChipRow(
            options = LabPage.entries,
            isSelected = { it == state.page },
            label = { it.label },
            onSelect = actions.onSelectPage,
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.page == LabPage.VOICES) return@Column

        // Résumé chiffré (toujours avec libellé + icône, jamais la couleur seule).
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            InfoPill("Bons : ${counts.good}", icon = Icons.Rounded.ThumbUp, accent = c.green)
            InfoPill("Mauvais : ${counts.bad}", icon = Icons.Rounded.ThumbDown, accent = c.red)
            InfoPill("À écouter : ${counts.unrated}", icon = Icons.Rounded.Hearing)
            if (info.talkBackActive) {
                InfoPill("TalkBack actif", icon = Icons.Rounded.RecordVoiceOver, accent = c.gold)
            }
        }

        Caption(
            when (info.offlineFrenchAvailable) {
                null -> "Détection de la voix française hors-ligne…"
                false -> "Aucune voix française hors-ligne détectée"
                true -> "Voix : ${info.voiceName ?: "française"} (${info.offlineFrenchVoicesCount} hors-ligne)"
            },
            color = c.text,
        )
        info.enginePackage?.let { Text("Moteur : $it", color = c.muted, style = MaterialTheme.typography.labelSmall) }
    }
}

/** Ce qui empêche d'entendre : volume coupé, voix française absente. */
@Composable
internal fun AlertsBlock(info: VoiceEngineInfo, actions: VoiceLabActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (info.mediaVolumeZero) MutedCard()
        if (info.offlineFrenchAvailable == false) {
            MissingVoiceCard(
                title = "Aucune voix française hors-ligne",
                text = "Les 10 clips audio embarqués restent lisibles. Installez une voix française locale pour tester les syllabes et les mots.",
                installLabel = "Installer une voix",
                onInstall = actions.onInstallVoice,
                onRefresh = actions.onRefreshStatus,
            )
        }
    }
}

@Composable
private fun MutedCard() {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.L)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.redRole.fill.copy(alpha = 0.14f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, tint = c.redText, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Le volume multimédia est à zéro",
                color = c.redText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Caption("Montez le volume du téléphone pour entendre les sons et les mots.", color = c.text)
        }
    }
}

/** Vitesse de la voix, lecture enchaînée et export du bilan. */
@Composable
internal fun ControlsCard(state: VoiceLabState, actions: VoiceLabActions) {
    val c = LocalKlemo.current
    Column(
        Modifier
            .fillMaxWidth()
            .card(c.surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Vitesse de la synthèse vocale", color = c.muted, style = MaterialTheme.typography.labelLarge)
        SpeechRateChips(state.speechRate, actions.onSetSpeechRate)
        EqualRow {
            KlemoPillButton(
                label = if (state.autoPlayRunning) "Arrêter" else "Tout lire",
                color = if (state.autoPlayRunning) KlemoCoral else KlemoBlue,
                onClick = actions.onTogglePlayAll,
                modifier = Modifier.weight(1f),
                height = 54.dp,
                icon = if (state.autoPlayRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            )
            KlemoPillButton(
                label = "Exporter",
                color = KlemoGreen,
                onClick = actions.onOpenExport,
                modifier = Modifier.weight(1f),
                height = 54.dp,
                icon = Icons.Rounded.Share,
            )
        }
        if (state.speaking && !state.autoPlayRunning) {
            KlemoButton(
                "Arrêter la lecture",
                onClick = actions.onStop,
                modifier = Modifier.fillMaxWidth(),
                accent = c.red,
                variant = ButtonVariant.OUTLINED,
                icon = Icons.Rounded.Stop,
            )
        }
    }
}

@Composable
internal fun FiltersBlock(state: VoiceLabState, actions: VoiceLabActions) {
    val c = LocalKlemo.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ChipRow(
            options = listOf(null) + VoiceCategory.entries,
            isSelected = { it == state.selectedCategory },
            label = { category ->
                if (category == null) "Tous (${state.allItems.size})"
                else "${category.label} (${state.allItems.count { it.category == category }})"
            },
            onSelect = actions.onSelectCategory,
            modifier = Modifier.fillMaxWidth(),
        )
        ChipRow(
            options = ReviewFilter.entries,
            isSelected = { it == state.selectedFilter },
            label = { it.label },
            onSelect = actions.onSelectFilter,
            modifier = Modifier.fillMaxWidth(),
            accent = {
                when (it) {
                    ReviewFilter.GOOD -> c.green
                    ReviewFilter.BAD -> c.red
                    else -> c.gold
                }
            },
        )
    }
}

package com.ivanherboch.klemo.feature.voicelab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoCoral
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.icons.Stop
import com.ivanherboch.klemo.voice.SampleKind
import com.ivanherboch.klemo.voice.SampleVoice
import com.ivanherboch.klemo.voice.VoiceSample
import com.ivanherboch.klemo.voice.VoiceSamples

/** Chaque voix garde sa couleur, de sa présentation jusqu'aux boutons de comparaison. */
private val SampleVoice.color: Color
    get() = when (this) {
        SampleVoice.CURRENT -> Color(0xFF55607D)
        SampleVoice.ESTELLE -> KlemoBlue
        SampleVoice.CLARA -> KlemoOrange
        SampleVoice.ALICE -> KlemoGreen
    }

/** Les voix proposées : écouter les phrases de Léo, puis garder sa préférée. */
@Composable
internal fun VoicesCard(state: VoiceLabState, actions: VoiceLabActions) {
    val c = LocalKlemo.current
    Column(
        Modifier
            .fillMaxWidth()
            .card(c.surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Caption("Trois voix de synthèse à comparer à celle d'aujourd'hui. Les jeux ne changent pas : votre préférence est seulement notée.")
        for (voice in SampleVoice.entries) {
            val listening = state.listening == voice
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(voice.label, color = c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Caption(voice.character)
                EqualRow {
                    KlemoPillButton(
                        label = if (listening) "Arrêter" else "Écouter",
                        color = if (listening) KlemoCoral else voice.color,
                        onClick = { actions.onListenTo(voice) },
                        modifier = Modifier.weight(1f),
                        height = 50.dp,
                        maxSize = 15.sp,
                        icon = if (listening) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (listening) "Arrêter la voix ${voice.label}" else "Écouter la voix ${voice.label}",
                    )
                    KlemoButton(
                        label = "Ma préférée",
                        onClick = { actions.onPrefer(voice) },
                        modifier = Modifier.weight(1f),
                        accent = c.gold,
                        variant = if (state.preferred == voice) ButtonVariant.PRIMARY else ButtonVariant.OUTLINED,
                        icon = Icons.Rounded.Star,
                    )
                }
            }
        }
        KlemoButton(
            "Envoyer mon avis",
            onClick = actions.onOpenExport,
            modifier = Modifier.fillMaxWidth(),
            accent = c.blue,
            variant = ButtonVariant.OUTLINED,
            icon = Icons.Rounded.Share,
        )
    }
}

/** Les mêmes phrases, lettres, syllabes et mots, un bouton par voix. */
internal fun LazyListScope.voiceSamples(state: VoiceLabState, actions: VoiceLabActions) {
    for (kind in SampleKind.entries) {
        item(key = kind.name) { SectionTitle(kind.label) }
        items(VoiceSamples.all.filter { it.kind == kind }, key = { it.id }) { sample ->
            SampleCard(sample, playing = SampleVoice.entries.firstOrNull { state.speaking && sample.saidBy(it).id == state.activeItemId }, actions)
        }
    }
}

@Composable
private fun SampleCard(sample: VoiceSample, playing: SampleVoice?, actions: VoiceLabActions) {
    val c = LocalKlemo.current
    Column(
        Modifier
            .fillMaxWidth()
            .card(c.surface, playing?.color, ringWidth = 3.dp)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(sample.written, color = c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        // En grande police, deux boutons par ligne : un nom coupé ne dirait plus quelle voix on écoute.
        for (row in SampleVoice.entries.chunked(if (LocalDensity.current.fontScale > 1.1f) 2 else 4)) {
            EqualRow {
                for (voice in row) {
                    KlemoPillButton(
                        label = voice.label,
                        color = voice.color,
                        onClick = { actions.onCompare(sample, voice) },
                        modifier = Modifier.weight(if (row.size == 4 && voice == SampleVoice.CURRENT) 1.25f else 1f),
                        height = 48.dp,
                        maxSize = 13.sp,
                        contentDescription = "Écouter « ${sample.written} » avec la voix ${voice.label}",
                    )
                }
            }
        }
    }
}

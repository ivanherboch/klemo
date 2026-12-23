package com.ivanherboch.klemo.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.icons.Download
import com.ivanherboch.klemo.voice.AndroidVoice

/** Alerte des parents : sans voix française installée, l'enfant n'entend ni les mots ni les consignes. */
@Composable
fun MissingVoiceCard(title: String, text: String, installLabel: String, onInstall: () -> Unit, onRefresh: () -> Unit) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.L)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.goldRole.fill.copy(alpha = 0.16f))
            .border(2.dp, c.goldRole.text, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Warning, contentDescription = null, tint = c.goldText, modifier = Modifier.size(24.dp))
            Text(title, color = c.goldText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        Caption(text, color = c.text)
        EqualRow {
            KlemoButton(installLabel, onInstall, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.PRIMARY, icon = Icons.Rounded.Download)
            KlemoButton("Revérifier", onRefresh, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Refresh)
        }
    }
}

/** Ouvre l'installation d'une voix française dans les réglages d'Android, ou dit pourquoi ce n'est pas possible. */
fun openFrenchVoiceInstaller(context: Context) {
    if (!AndroidVoice.openInstallFrenchVoice(context)) {
        Toast.makeText(context, "Impossible d'ouvrir les paramètres de synthèse vocale.", Toast.LENGTH_SHORT).show()
    }
}

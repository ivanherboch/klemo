package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.KlemoSheet
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.Download
import com.ivanherboch.klemo.ui.icons.SystemUpdate
import kotlin.math.roundToInt

/**
 * Menu des parents, ouvert par un appui long sur le cadenas de la barre haute :
 * - Alerte si aucune voix française n'est installée : sans elle, l'enfant n'entend aucune consigne.
 * - Recherche, téléchargement et installation directe de la dernière version depuis GitHub Releases.
 * - Accès protégé à l'Espace parents (question parentale).
 */
@Composable
fun AppMenuSheet(
    state: ParentAreaState,
    onCheckUpdates: () -> Unit,
    onInstallOrDownload: () -> Unit,
    onOpenGitHub: (String) -> Unit,
    onOpenParentArea: () -> Unit,
    onClose: () -> Unit,
) {
    KlemoSheet(title = "Menu", onClose = onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.offlineFrenchAvailable == false) {
                MenuCard("Voix française absente") {
                    val c = LocalKlemo.current
                    Text(
                        "Votre enfant n'entend pas les consignes. Ouvrez l'Espace parents, rubrique « Voix et séance », pour installer une voix française hors-ligne.",
                        color = c.redText,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            MenuCard("Mise à jour depuis GitHub") {
                GitHubUpdateCardContent(
                    state = state,
                    onCheckUpdates = onCheckUpdates,
                    onInstallOrDownload = onInstallOrDownload,
                    onOpenGitHub = onOpenGitHub,
                )
            }
            MenuCard("Espace parents") {
                val c = LocalKlemo.current
                Text(
                    "Profils, progression, style des lettres, voix, banc d'écoute et sauvegarde.",
                    color = c.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
                KlemoPillButton(
                    label = "Ouvrir l'Espace parents",
                    colors = KlemoBlue,
                    onClick = onOpenParentArea,
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp,
                    icon = Icons.Rounded.Lock,
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** Bloc réutilisable de mise à jour directe depuis le dépôt GitHub `ivanherboch/klemo`. */
@Composable
fun GitHubUpdateCardContent(
    state: ParentAreaState,
    onCheckUpdates: () -> Unit,
    onInstallOrDownload: () -> Unit,
    onOpenGitHub: (String) -> Unit,
) {
    val c = LocalKlemo.current
    Text(
        "Klémo v${BuildConfig.VERSION_NAME} · github.com/ivanherboch/klemo",
        color = c.muted,
        style = MaterialTheme.typography.bodySmall,
    )
    KlemoButton(
        label = if (state.checkingUpdate) "Vérification…" else "Vérifier les mises à jour",
        onClick = onCheckUpdates,
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.checkingUpdate && !state.downloadingUpdate,
        accent = c.blue,
        variant = if (state.updateRelease == null) ButtonVariant.PRIMARY else ButtonVariant.OUTLINED,
        filled = state.updateRelease == null,
        icon = Icons.Rounded.SystemUpdate,
    )
    state.updateStatus?.let { status ->
        Text(status, color = c.text, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
    state.updateRelease?.let { rel ->
        if (rel.notes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Nouveautés v${rel.version}",
                    color = c.text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                rel.notes.take(4).forEach { note ->
                    Text("• $note", color = c.muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (state.downloadingUpdate) {
            val pct = state.downloadProgress
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (pct != null) {
                    LinearProgressIndicator(
                        progress = { pct },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = c.green,
                        trackColor = c.surfaceSubtle,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        Text("${(pct * 100f).roundToInt()} %", color = c.greenText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = c.green,
                        trackColor = c.surfaceSubtle,
                    )
                }
            }
        } else {
            val ready = state.downloadedApkPath != null
            KlemoPillButton(
                label = if (ready) "Installer Klémo ${rel.version}" else "Mettre à jour (v${rel.version})",
                colors = KlemoGreen,
                onClick = onInstallOrDownload,
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp,
                icon = Icons.Rounded.Download,
            )
        }
    }
    KlemoButton(
        label = "Ouvrir le dépôt GitHub",
        onClick = { onOpenGitHub(state.updateRelease?.htmlUrl ?: AppUpdates.REPO_RELEASES_URL) },
        modifier = Modifier.fillMaxWidth(),
        accent = c.blue,
        variant = ButtonVariant.OUTLINED,
    )
}

@Composable
private fun MenuCard(title: String, content: @Composable () -> Unit) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.Card)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(2.dp, shape)
            .clip(shape)
            .background(c.surfaceSubtle)
            .border(2.dp, c.outline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            title,
            color = c.text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        content()
    }
}

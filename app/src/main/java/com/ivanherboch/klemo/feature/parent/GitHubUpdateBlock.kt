package com.ivanherboch.klemo.feature.parent

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.data.ApkInstaller
import com.ivanherboch.klemo.data.AppRelease
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.InstallLaunchResult
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.icons.Download
import com.ivanherboch.klemo.ui.icons.SystemUpdate
import java.io.File
import kotlin.math.roundToInt

/** Ce que les parents peuvent faire des mises à jour, depuis le menu comme depuis l'Espace parents. */
@Immutable
class UpdateActions(
    val onCheck: () -> Unit = {},
    val onInstallOrDownload: () -> Unit = {},
    val onOpenGitHub: (url: String) -> Unit = {},
)

/** Relie les mises à jour à l'installeur d'Android et au navigateur. */
@Composable
fun rememberUpdateActions(vm: ParentViewModel): UpdateActions {
    val context = LocalContext.current
    return remember(vm, context) {
        UpdateActions(
            onCheck = vm::checkForUpdates,
            onInstallOrDownload = { vm.downloadUpdate(context.cacheDir) { apk -> launchInstaller(context, vm, apk) } },
            onOpenGitHub = { url -> ApkInstaller.openUrlInBrowser(context, url) },
        )
    }
}

private fun launchInstaller(context: Context, vm: ParentViewModel, apk: File) {
    when (ApkInstaller.installApk(context, apk)) {
        InstallLaunchResult.Launched -> Unit
        InstallLaunchResult.NeedsPermission ->
            vm.setUpdateStatus("Autorisez l'installation depuis Klémo dans les paramètres, puis appuyez sur « Installer ».")
        InstallLaunchResult.Failed ->
            vm.setUpdateStatus("Impossible de lancer l'installeur. Ouvrez la page GitHub pour télécharger l'APK.")
    }
}

/** Mise à jour directe depuis le dépôt GitHub `ivanherboch/klemo` : version, recherche, nouveautés, installation. */
@Composable
fun GitHubUpdateBlock(state: ParentAreaState, actions: UpdateActions) {
    val c = LocalKlemo.current
    val release = state.updateRelease
    Caption("Klémo v${BuildConfig.VERSION_NAME} · github.com/ivanherboch/klemo")
    KlemoButton(
        label = if (state.checkingUpdate) "Vérification…" else "Vérifier les mises à jour",
        onClick = actions.onCheck,
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.checkingUpdate && !state.downloadingUpdate,
        accent = c.blue,
        variant = if (release == null) ButtonVariant.PRIMARY else ButtonVariant.OUTLINED,
        icon = Icons.Rounded.SystemUpdate,
    )
    state.updateStatus?.let { status ->
        Text(status, color = c.text, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
    if (release != null) {
        if (release.notes.isNotEmpty()) ReleaseNotes(release)
        if (state.downloadingUpdate) {
            DownloadProgress(state.downloadProgress)
        } else {
            val ready = state.downloadedApkPath != null
            KlemoPillButton(
                label = if (ready) "Installer Klémo ${release.version}" else "Mettre à jour (v${release.version})",
                colors = KlemoGreen,
                onClick = actions.onInstallOrDownload,
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp,
                icon = Icons.Rounded.Download,
            )
        }
    }
    KlemoButton(
        label = "Ouvrir le dépôt GitHub",
        onClick = { actions.onOpenGitHub(release?.htmlUrl ?: AppUpdates.REPO_RELEASES_URL) },
        modifier = Modifier.fillMaxWidth(),
        accent = c.blue,
        variant = ButtonVariant.OUTLINED,
    )
}

@Composable
private fun ReleaseNotes(release: AppRelease) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "Nouveautés v${release.version}",
            color = LocalKlemo.current.text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
        release.notes.take(MAX_NOTES).forEach { note -> Caption("• $note") }
    }
}

private const val MAX_NOTES = 4

/** Avancée du téléchargement ; barre indéterminée tant que GitHub n'a pas donné la taille du fichier. */
@Composable
private fun DownloadProgress(progress: Float?) {
    val c = LocalKlemo.current
    val bar = Modifier.fillMaxWidth().height(8.dp).clip(PillShape)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
        if (progress == null) {
            LinearProgressIndicator(modifier = bar, color = c.green, trackColor = c.surfaceSubtle)
        } else {
            LinearProgressIndicator(progress = { progress }, modifier = bar, color = c.green, trackColor = c.surfaceSubtle)
            Text(
                "${(progress * 100f).roundToInt()} %",
                color = c.greenText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

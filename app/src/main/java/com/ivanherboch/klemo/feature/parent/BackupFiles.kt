package com.ivanherboch.klemo.feature.parent

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.data.BackupFormatException
import com.ivanherboch.klemo.data.UserBackup
import kotlinx.coroutines.launch

private const val BACKUP_FILE_NAME = "klemo-sauvegarde.json"

/** Sauvegarde et restauration dans un fichier choisi par les parents. */
internal class BackupFiles(val export: () -> Unit, val import: () -> Unit)

/** Relie [backup] au sélecteur de fichiers d'Android ; [onMessage] reçoit le résultat, en clair. */
@Composable
internal fun rememberBackupFiles(backup: UserBackup, onMessage: (String) -> Unit): BackupFiles {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch { onMessage(exportTo(context, backup, uri)) }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { onMessage(importFrom(context, backup, uri)) }
    }
    return BackupFiles(
        export = { create.launch(BACKUP_FILE_NAME) },
        import = { open.launch(arrayOf("application/json", "*/*")) },
    )
}

private suspend fun exportTo(context: Context, backup: UserBackup, uri: Uri): String = runCatching {
    val json = backup.exportJson(BuildConfig.VERSION_NAME)
    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
}.fold(
    onSuccess = { "Sauvegarde enregistrée." },
    onFailure = { "Impossible d'enregistrer la sauvegarde." },
)

private suspend fun importFrom(context: Context, backup: UserBackup, uri: Uri): String = try {
    val json = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        ?: throw BackupFormatException("Impossible de lire ce fichier.")
    "Sauvegarde restaurée (${backup.importJson(json).summary()})."
} catch (e: BackupFormatException) {
    e.message ?: "Sauvegarde refusée."
} catch (_: Exception) {
    "Impossible d'importer ce fichier."
}

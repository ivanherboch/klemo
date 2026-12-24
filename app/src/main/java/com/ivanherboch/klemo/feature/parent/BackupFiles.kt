package com.ivanherboch.klemo.feature.parent

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.data.BackupFormatException
import com.ivanherboch.klemo.data.UserBackup
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BACKUP_FILE_NAME = "klemo-sauvegarde.json"

/** Plusieurs fois la plus grosse sauvegarde possible : au-delà, c'est une vidéo ou une photo choisie par erreur. */
internal const val MOST_BACKUP_BYTES = 10 * 1024 * 1024

/** Sauvegarde et restauration dans un fichier choisi par les parents. */
internal class BackupFiles(val export: () -> Unit, val import: () -> Unit)

/** Relie [backup] au sélecteur de fichiers d'Android ; [onMessage] reçoit le résultat, en clair. */
@Composable
internal fun rememberBackupFiles(backup: UserBackup, onMessage: (String) -> Unit): BackupFiles {
    val files = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch { onMessage(exportTo(backup) { files.openOutputStream(uri) }) }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { onMessage(importFrom(backup) { files.openInputStream(uri) }) }
    }
    return BackupFiles(
        export = { create.launch(BACKUP_FILE_NAME) },
        import = { open.launch(arrayOf("application/json", "*/*")) },
    )
}

/** Un fichier peut être loin, sur un réseau lent : l'écran ne l'attend pas. Commencé, il va au bout même si l'on change de page. */
private suspend fun inBackground(work: suspend () -> String): String = withContext(Dispatchers.IO + NonCancellable) { work() }

internal suspend fun exportTo(backup: UserBackup, open: () -> OutputStream?): String = inBackground {
    runCatching {
        val json = backup.exportJson(BuildConfig.VERSION_NAME)
        // Un fournisseur en panne peut ne rien ouvrir du tout, sans le dire.
        val file = open() ?: throw IOException("Aucun fichier ouvert")
        file.use { it.write(json.toByteArray(Charsets.UTF_8)) }
    }.fold(
        onSuccess = { "Sauvegarde enregistrée." },
        onFailure = { "Impossible d'enregistrer la sauvegarde." },
    )
}

internal suspend fun importFrom(backup: UserBackup, open: () -> InputStream?): String = inBackground {
    try {
        val file = open() ?: throw BackupFormatException("Impossible de lire ce fichier.")
        "Sauvegarde restaurée (${backup.importJson(file.use(::readBackup)).summary()})."
    } catch (e: BackupFormatException) {
        e.message ?: "Sauvegarde refusée."
    } catch (_: Exception) {
        "Impossible d'importer ce fichier."
    }
}

private fun readBackup(file: InputStream): String {
    val read = ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    while (true) {
        val count = file.read(buffer)
        if (count < 0) return read.toString(Charsets.UTF_8.name())
        read.write(buffer, 0, count)
        if (read.size() > MOST_BACKUP_BYTES) throw BackupFormatException("Ce fichier n'est pas une sauvegarde Klémo.")
    }
}

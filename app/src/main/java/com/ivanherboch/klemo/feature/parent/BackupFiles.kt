package com.ivanherboch.klemo.feature.parent

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.data.BackupFormatException
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.data.readUpTo
import com.ivanherboch.klemo.data.sync.SameChild
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BACKUP_FILE_NAME = "klemo-sauvegarde.json"

/** Plusieurs fois la plus grosse sauvegarde possible : au-delà, c'est une vidéo ou une photo choisie par erreur. */
internal const val MOST_BACKUP_BYTES = 10 * 1024 * 1024

/** Sauvegarde et restauration dans un fichier choisi par les parents. */
internal class BackupFiles(val export: () -> Unit, val import: () -> Unit)

/** « Est-ce le même enfant ? », posée pendant une importation. Sans réponse, rien n'est importé. */
internal class ChildQuestion {
    var asked by mutableStateOf<SameChild?>(null)
        private set
    private var answer: CompletableDeferred<Long?>? = null

    suspend fun ask(question: SameChild): Long? {
        val reply = CompletableDeferred<Long?>().also { answer = it }
        asked = question
        return try {
            reply.await()
        } finally {
            asked = null
        }
    }

    fun reply(twin: Long?) {
        answer?.complete(twin)
    }

    fun cancel() {
        answer?.completeExceptionally(BackupFormatException("Importation annulée : rien n'a changé."))
    }
}

/** Relie [backup] au sélecteur de fichiers d'Android ; [onMessage] reçoit le résultat, en clair. */
@Composable
internal fun rememberBackupFiles(backup: UserBackup, same: suspend (SameChild) -> Long?, onMessage: (String) -> Unit): BackupFiles {
    val files = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch { onMessage(exportTo(backup) { files.openOutputStream(uri) }) }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { onMessage(importFrom(backup, same) { files.openInputStream(uri) }) }
    }
    return BackupFiles(
        export = { create.launch(BACKUP_FILE_NAME) },
        import = { open.launch(arrayOf("application/json", "*/*")) },
    )
}

/** Un fichier peut être loin, sur un réseau lent : l'écran ne l'attend pas. Commencé, il va au bout même si l'on change de page. */
private suspend fun inBackground(work: suspend () -> String): String = withContext(Dispatchers.IO + NonCancellable) { work() }

internal suspend fun exportTo(backup: UserBackup, open: () -> OutputStream?): String =
    written(open, "Sauvegarde enregistrée.", "Impossible d'enregistrer la sauvegarde.") { backup.exportJson(BuildConfig.VERSION_NAME) }

/** Relie [history] au sélecteur de fichiers d'Android. En texte simple : un fichier de ce type s'ouvre et s'envoie de partout. */
@Composable
internal fun rememberHistoryFile(history: GameHistory, onMessage: (String) -> Unit): () -> Unit {
    val files = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) scope.launch { onMessage(exportTo(history) { files.openOutputStream(uri) }) }
    }
    return { create.launch("klemo-historique.txt") }
}

internal suspend fun exportTo(history: GameHistory, open: () -> OutputStream?): String =
    written(open, "Historique enregistré.", "Impossible d'enregistrer l'historique.") { history.export(BuildConfig.VERSION_NAME) }

/** Écrit [text] dans le fichier choisi, et dit si c'est fait. */
internal suspend fun written(open: () -> OutputStream?, done: String, failed: String, text: suspend () -> String): String = inBackground {
    runCatching {
        val bytes = text().toByteArray(Charsets.UTF_8)
        // Un fournisseur en panne peut ne rien ouvrir du tout, sans le dire.
        val file = open() ?: throw IOException("Aucun fichier ouvert")
        file.use { it.write(bytes) }
    }.fold(onSuccess = { done }, onFailure = { failed })
}

internal suspend fun importFrom(backup: UserBackup, same: suspend (SameChild) -> Long? = { null }, open: () -> InputStream?): String = inBackground {
    try {
        val file = open() ?: throw BackupFormatException("Impossible de lire ce fichier.")
        "Sauvegarde ajoutée (${backup.importJson(file.use { String(it.readUpTo(MOST_BACKUP_BYTES)) }, same = same).summary()})."
    } catch (e: BackupFormatException) {
        e.message ?: "Sauvegarde refusée."
    } catch (_: Exception) {
        "Impossible d'importer ce fichier."
    }
}

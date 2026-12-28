package com.ivanherboch.klemo.feature.devtools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.ivanherboch.klemo.feature.parent.Fold
import com.ivanherboch.klemo.feature.parent.written
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoSheet
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.ContentCopy
import com.ivanherboch.klemo.ui.icons.Download
import com.ivanherboch.klemo.ui.tied
import java.io.File
import kotlinx.coroutines.launch

/** Le bilan unique, prêt à partir. On l'ouvre depuis l'aide au développement comme depuis chaque outil : c'est toujours le même. */
@Composable
internal fun ReportSheet(vm: DevToolsViewModel, onMessage: (String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val report by produceState<DevReport?>(null, vm) { value = vm.report() }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        // Android a pu fermer Klémo pendant le choix du dossier : le bilan se prépare alors de nouveau.
        if (uri != null) scope.launch { onMessage(written({ context.contentResolver.openOutputStream(uri) }, "Bilan enregistré.", "Impossible d'enregistrer le bilan.") { (report ?: vm.report()).file }) }
    }
    ReportSheetContent(
        report = report,
        onShare = { ready -> scope.launch { context.share(ready, vm.toShare(ready)) } },
        onSave = { save.launch(REPORT_FILE_NAME) },
        onCopy = {
            context.copy(it)
            onMessage("Bilan copié.")
        },
        onClose = onClose,
    )
}

/** [report] : nul le temps de le préparer. */
@Composable
internal fun ReportSheetContent(report: DevReport?, onShare: (DevReport) -> Unit, onSave: () -> Unit, onCopy: (DevReport) -> Unit, onClose: () -> Unit) {
    val c = LocalKlemo.current
    KlemoSheet(title = "Envoyer le bilan", onClose = onClose) {
        Text((if (report == null) "Préparation du bilan…" else "À corriger : ${report.toFix}.").tied(), color = c.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Caption(
            if (report?.history == null) "Les sons, les dessins et les jeux signalés, avec la version de Klémo et le modèle de l'appareil. Ni le prénom ni les images n'y sont."
            else "Les sons, les dessins, les jeux signalés et l'historique, avec la version de Klémo et le modèle de l'appareil. Ni le prénom ni les images n'y sont, " +
                "mais les premières lettres travaillées sont celles du prénom : on pourrait le deviner. Donnez ce fichier seulement à qui vous voulez.",
        )
        Spacer(Modifier.height(12.dp))
        val ready = report != null
        KlemoButton("Partager", { report?.let(onShare) }, Modifier.fillMaxWidth(), enabled = ready, accent = c.green, variant = ButtonVariant.PRIMARY, icon = Icons.Rounded.Share)
        Spacer(Modifier.height(8.dp))
        EqualRow {
            KlemoButton("Télécharger", onSave, Modifier.weight(1f), enabled = ready, accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Download)
            KlemoButton("Copier", { report?.let(onCopy) }, Modifier.weight(1f), enabled = ready, accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.ContentCopy)
        }
        if (report == null) return@KlemoSheet
        if (report.history != null) {
            Spacer(Modifier.height(6.dp))
            Caption("« Copier » laisse l'historique de côté : il est trop long.")
        }
        Spacer(Modifier.height(10.dp))
        Fold("Voir le bilan") { Text(report.text.upTo(PREVIEW), color = c.text, style = MaterialTheme.typography.bodySmall) }
    }
}

/** De quoi reconnaître le bilan, sans dessiner d'un coup des centaines de lignes. */
private const val PREVIEW = 3_000

/** Android refuse, et ferme l'application, au-delà d'un million d'octets passés d'une application à l'autre. */
private const val MOST_TEXT = 100_000

internal fun String.upTo(most: Int): String = if (length <= most) this else take(most).substringBeforeLast('\n') + "\n…\nLa suite est dans le fichier."

private fun Context.copy(report: DevReport) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Bilan de Klémo", report.text.upTo(MOST_TEXT)))
}

/** Le fichier, et son texte pour les applications qui ne prennent pas les fichiers. */
private fun Context.share(report: DevReport, file: File?) {
    val share = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, "Bilan de Klémo").putExtra(Intent.EXTRA_TEXT, report.text.upTo(MOST_TEXT))
    if (file != null) share.putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(this, "$packageName.share", file)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    startActivity(Intent.createChooser(share, "Envoyer le bilan"))
}

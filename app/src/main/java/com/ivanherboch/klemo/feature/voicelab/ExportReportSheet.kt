package com.ivanherboch.klemo.feature.voicelab

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.KlemoSheet
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import com.ivanherboch.klemo.ui.icons.ContentCopy
import java.io.File

/** Bilan des avis, à copier ou à partager. */
@Composable
internal fun ExportReportSheet(report: String, onClose: () -> Unit) {
    val c = LocalKlemo.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(KlemoRadius.M)
    KlemoSheet(title = "Bilan d'écoute voix", onClose = onClose) {
        Text(
            "Partagez ou copiez ce rapport pour décider quels sons utiliseront des clips ou la synthèse vocale.",
            color = c.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        EqualRow {
            KlemoPillButton(
                label = "Partager",
                colors = KlemoBlue,
                onClick = { shareReport(context, report) },
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Share,
            )
            KlemoPillButton(
                label = "Copier",
                colors = KlemoGreen,
                onClick = { copyReport(context, report) },
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.ContentCopy,
            )
        }
        SectionTitle("Aperçu du rapport")
        SelectionContainer {
            Text(
                report,
                color = c.text,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.surfaceSubtle)
                    .border(1.dp, c.outline, shape)
                    .padding(12.dp),
            )
        }
    }
}

private fun copyReport(context: Context, report: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("Bilan voix Klémo", report))
    Toast.makeText(context, "Bilan copié dans le presse-papiers.", Toast.LENGTH_SHORT).show()
}

/** Partage le bilan en texte, avec le fichier `.md` joint quand il a pu être écrit. */
private fun shareReport(context: Context, report: String) {
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Klémo — Bilan d'écoute voix")
        putExtra(Intent.EXTRA_TEXT, report)
    }
    runCatching {
        val file = File(File(context.cacheDir, "share").apply { mkdirs() }, "klemo-bilan-voix.md")
        file.writeText(report)
        FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    }.onSuccess { uri ->
        share.putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(share, "Partager le bilan d'écoute"))
}

package com.ivanherboch.klemo.feature.bench

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.review.ReviewCounts
import com.ivanherboch.klemo.ui.CountBadge
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoTabs
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.DeleteOutline
import com.ivanherboch.klemo.ui.icons.ThumbDown

// Ce que le banc d'écoute et le banc des dessins ont en commun.

/** Le haut d'un banc : où on en est, les [things] mauvais en un appui, le bilan à envoyer. [thing] : « son » ou « dessin ». [searching] : la page « Chercher » est ouverte. */
@Composable
internal fun BenchHeader(
    title: String,
    thing: String,
    counts: ReviewCounts,
    searching: Boolean,
    onBack: () -> Unit,
    onShowBad: () -> Unit,
    onAskClear: () -> Unit,
    onOpenExport: () -> Unit,
) {
    val c = LocalKlemo.current
    // Le pouce rouge dit combien sont mauvais. Dans « Chercher », le choix « Mauvais » est déjà là.
    val showsThumb = counts.bad > 0 && !searching
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BenchTitle(
            title,
            subtitle = when {
                counts.total == 0 -> "Ouverture des ${thing}s…"
                counts.bad == 0 || showsThumb -> "${counts.rated} sur ${counts.total}"
                else -> "${counts.rated} sur ${counts.total}, ${counts.bad} mauvais"
            },
            onBack,
        ) {
            if (showsThumb) {
                Box {
                    KlemoIconButton(Icons.Rounded.ThumbDown, if (counts.bad == 1) "Voir le $thing mauvais" else "Voir les ${counts.bad} ${thing}s mauvais", onShowBad, accent = c.red)
                    CountBadge(counts.bad, Modifier.align(Alignment.TopEnd))
                }
            }
            if (searching && counts.rated > 0) KlemoIconButton(Icons.Rounded.DeleteOutline, "Effacer tous les avis", onAskClear, accent = c.red)
            KlemoIconButton(Icons.Rounded.Share, "Envoyer le bilan", onOpenExport, accent = c.green)
        }
        LinearProgressIndicator(
            progress = { if (counts.total == 0) 0f else counts.rated.toFloat() / counts.total },
            modifier = Modifier.fillMaxWidth(),
            color = c.green,
            trackColor = c.surfaceHi,
            drawStopIndicator = {},
        )
    }
}

/** Le retour, le nom de l'écran, et une ligne plus petite qui dit où l'on en est ; à droite, ses [actions]. Rien n'est coupé, même en grands caractères. */
@Composable
internal fun BenchTitle(title: String, subtitle: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    val c = LocalKlemo.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        KlemoIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Retour à l'Espace parents", onBack, accent = c.blue)
        Column(Modifier.weight(1f)) {
            val big = MaterialTheme.typography.titleMedium
            BasicText(
                title,
                style = big.copy(color = c.text, fontWeight = FontWeight.Bold),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = big.fontSize, stepSize = 0.5.sp),
                modifier = Modifier.semantics { heading() },
            )
            val small = MaterialTheme.typography.bodySmall
            BasicText(subtitle, style = small.copy(color = c.muted), maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = small.fontSize, stepSize = 0.5.sp))
        }
        actions()
    }
}

/** Les pages, avec ce qui reste à juger dans chacune ; nul pour la page « Chercher ». */
@Composable
internal fun <T> BenchTabs(pages: List<T>, page: T, onSelect: (T) -> Unit, label: (T) -> String, left: Map<T, Int?>, ready: Boolean) =
    KlemoTabs(pages, page, onSelect, label = label) { item, ink ->
        val count = left[item]
        when {
            count == null -> Icon(Icons.Rounded.Search, contentDescription = null, tint = ink)
            count == 0 && ready -> Icon(Icons.Rounded.Check, contentDescription = "Tout est jugé", tint = ink)
            else -> Text("$count", color = ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }

/** Le gros bouton vert : ce qu'on n'a pas marqué mauvais est bon. [next] : ce qu'on lit quand tout est mauvais. */
internal fun othersAreGoodLabel(total: Int, bad: Int, next: String): String = when (val good = total - bad) {
    0 -> next
    total -> "Tout est bon"
    1 -> "L'autre est bon"
    else -> "Les $good autres sont bons"
}

/** L'appareil, pour le bilan : ce qui cloche ne se voit parfois que sur l'un d'eux. */
internal fun deviceInfo() = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})"

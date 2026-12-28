package com.ivanherboch.klemo.feature.voicelab

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ivanherboch.klemo.ui.ConfirmDialog
import com.ivanherboch.klemo.ui.CountBadge
import com.ivanherboch.klemo.ui.EmptyState
import com.ivanherboch.klemo.ui.KeepScreenOn
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoTabs
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.DeleteOutline
import com.ivanherboch.klemo.ui.icons.ThumbDown
import com.ivanherboch.klemo.ui.icons.ThumbUp
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.Flaw
import com.ivanherboch.klemo.voice.Verdict

/** Tout ce qu'on peut faire au banc d'écoute. */
@Immutable
class VoiceLabActions(
    val onBack: () -> Unit = {},
    val onSelectPage: (LabPage) -> Unit = {},
    val onShowBad: () -> Unit = {},
    val onUnmute: () -> Unit = {},
    val onStartOrPause: () -> Unit = {},
    val onReplaySeries: () -> Unit = {},
    val onTouch: (BenchSound) -> Unit = {},
    val onValidate: () -> Unit = {},
    val onGoBack: () -> Unit = {},
    val onPlay: (BenchSound) -> Unit = {},
    val onSetVerdict: (BenchSound, Verdict) -> Unit = { _, _ -> },
    val onToggleFlaw: (BenchSound, Flaw) -> Unit = { _, _ -> },
    val onOpenRemark: (BenchSound) -> Unit = {},
    val onSearch: (String) -> Unit = {},
    val onSelectFilter: (ReviewFilter) -> Unit = {},
    val onOpenExport: () -> Unit = {},
    val onAskClear: () -> Unit = {},
)

/**
 * Banc d'écoute, réservé aux adultes : les sons s'enchaînent par séries, on ne touche que ceux qui ne vont pas, et le bilan dit lesquels refaire.
 */
@Composable
fun VoiceLabScreen(vm: VoiceLabViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val state by vm.state.collectAsStateWithLifecycle()
    var showExport by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var remarkOn by remember { mutableStateOf<BenchSound?>(null) }

    // Revérifie le volume multimédia au retour des réglages Android.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshVoiceStatus() }
    // La série s'arrête avec l'écran : sinon elle continuerait par-dessus les jeux de l'enfant.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.stop() }
    DisposableEffect(vm) { onDispose(vm::leave) }
    KeepScreenOn(state.running)

    VoiceLabContent(
        state = state,
        isTwoPane = LocalIsTwoPane.current,
        actions = remember(vm, onBack) {
            VoiceLabActions(
                onBack = onBack,
                onSelectPage = vm::setPage,
                onShowBad = vm::showBad,
                onUnmute = vm::unmute,
                onStartOrPause = vm::startOrPause,
                onReplaySeries = vm::replaySeries,
                onTouch = vm::touch,
                onValidate = vm::validate,
                onGoBack = vm::goBack,
                onPlay = vm::play,
                onSetVerdict = vm::setVerdict,
                onToggleFlaw = vm::toggleFlaw,
                onOpenRemark = { remarkOn = it },
                onSearch = vm::setQuery,
                onSelectFilter = vm::setFilter,
                onOpenExport = {
                    vm.stop()
                    showExport = true
                },
                onAskClear = { confirmClear = true },
            )
        },
    )

    remarkOn?.let { sound ->
        RemarkSheet(
            sound = sound,
            review = state.reviewOf(sound),
            onPlay = { vm.play(sound) },
            onToggleFlaw = { vm.toggleFlaw(sound, it) },
            onComment = { vm.setComment(sound, it) },
            onClose = { remarkOn = null },
        )
    }
    if (showExport) {
        ExportReportSheet(
            report = remember(state.reviews, state.engineInfo) { vm.buildReport(deviceInfo()) },
            onClose = { showExport = false },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = "Effacer tous les avis ?",
            text = "Les sons déjà jugés et les remarques seront oubliés : il faudra tout réécouter.",
            confirmLabel = "Tout effacer",
            onConfirm = {
                confirmClear = false
                vm.clearAllReviews()
            },
            onDismiss = { confirmClear = false },
        )
    }
}

private fun deviceInfo() =
    "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})"

/** Version sans état du banc d'écoute, directement testable sous Robolectric / Roborazzi. */
@Composable
fun VoiceLabContent(state: VoiceLabState, isTwoPane: Boolean, actions: VoiceLabActions) {
    Box(
        Modifier
            .fillMaxSize()
            .background(LocalKlemo.current.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (isTwoPane) {
            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.width(320.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Header(state, actions)
                    Tabs(state, actions)
                    when {
                        state.page == LabPage.SEARCH -> SearchControls(state, actions)
                        state.series != null -> {
                            SeriesHint(state, actions)
                            BadSounds(state, actions, Modifier.weight(1f))
                            SeriesButton(state, actions)
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) { Sounds(state, columns = 6, actions, Modifier.fillMaxSize()) }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Header(state, actions)
                Tabs(state, actions)
                if (state.page == LabPage.SEARCH) SearchControls(state, actions) else if (state.series != null) SeriesHint(state, actions)
                Sounds(state, columns = 3, actions, Modifier.weight(1f).fillMaxWidth())
                if (state.page != LabPage.SEARCH && state.series != null) {
                    if (state.askingWhy) BadSounds(state, actions, Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp / 5).dp))
                    SeriesButton(state, actions)
                }
            }
        }
    }
}

/** Ce qu'on juge : la série, la liste où chercher, ou plus rien. */
@Composable
private fun Sounds(state: VoiceLabState, columns: Int, actions: VoiceLabActions, modifier: Modifier) {
    val series = state.series
    when {
        state.sounds.isEmpty() -> Spacer(modifier)
        state.page == LabPage.SEARCH -> SearchResults(state, actions, modifier)
        series != null -> SeriesBoard(series, columns, state, actions.onTouch, modifier)
        else -> Box(modifier, contentAlignment = Alignment.Center) {
            val next = state.nextPage
            EmptyState(
                icon = Icons.Rounded.ThumbUp,
                title = "Tout est jugé ici",
                message = if (next != null) "Il reste des sons à écouter dans « ${next.label} »." else "Vous avez écouté tous les sons. Il ne reste qu'à envoyer le bilan.",
                actionLabel = if (next != null) "Continuer" else "Voir le bilan",
                onAction = { if (next != null) actions.onSelectPage(next) else actions.onOpenExport() },
            )
        }
    }
}

/** Le retour, l'avancée et le bilan, sur une seule ligne. */
@Composable
private fun Header(state: VoiceLabState, actions: VoiceLabActions) {
    val c = LocalKlemo.current
    val counts = state.counts
    // Le pouce rouge dit combien sont mauvais. Dans « Chercher », le choix « Mauvais » est déjà là.
    val showsThumb = counts.bad > 0 && state.page != LabPage.SEARCH
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KlemoIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Retour à l'Espace parents", actions.onBack, accent = c.blue)
            Column(Modifier.weight(1f)) {
                Text(
                    "Banc d'écoute",
                    color = c.text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.semantics { heading() },
                )
                val style = MaterialTheme.typography.bodySmall
                BasicText(
                    when {
                        state.sounds.isEmpty() -> "Ouverture des sons…"
                        counts.bad == 0 || showsThumb -> "${counts.rated} sur ${counts.total}"
                        else -> "${counts.rated} sur ${counts.total}, ${counts.bad} mauvais"
                    },
                    style = style.copy(color = c.muted),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
                )
            }
            if (showsThumb) {
                Box {
                    KlemoIconButton(Icons.Rounded.ThumbDown, if (counts.bad == 1) "Voir le son mauvais" else "Voir les ${counts.bad} sons mauvais", actions.onShowBad, accent = c.red)
                    CountBadge(counts.bad, Modifier.align(Alignment.TopEnd))
                }
            }
            if (state.page == LabPage.SEARCH && counts.rated > 0) {
                KlemoIconButton(Icons.Rounded.DeleteOutline, "Effacer tous les avis", actions.onAskClear, accent = c.red)
            }
            KlemoIconButton(Icons.Rounded.Share, "Envoyer le bilan", actions.onOpenExport, accent = c.green)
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

/** Les pages, avec ce qui reste à juger dans chacune. */
@Composable
private fun Tabs(state: VoiceLabState, actions: VoiceLabActions) {
    val left = remember(state.sounds, state.doubtful, state.reviews, state.outdated) { LabPage.entries.associateWith { state.left(it).size } }
    KlemoTabs(LabPage.entries, state.page, actions.onSelectPage, label = { it.label }) { page, ink ->
        val count = left.getValue(page)
        when {
            page == LabPage.SEARCH -> Icon(Icons.Rounded.Search, contentDescription = null, tint = ink)
            count == 0 && state.sounds.isNotEmpty() -> Icon(Icons.Rounded.Check, contentDescription = "Tout est jugé", tint = ink)
            else -> Text("$count", color = ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

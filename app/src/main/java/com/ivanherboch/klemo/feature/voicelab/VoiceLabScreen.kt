package com.ivanherboch.klemo.feature.voicelab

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ivanherboch.klemo.feature.bench.BenchHeader
import com.ivanherboch.klemo.feature.bench.BenchTabs
import com.ivanherboch.klemo.feature.bench.ExportReportSheet
import com.ivanherboch.klemo.feature.bench.RemarkSheet
import com.ivanherboch.klemo.feature.bench.ReviewFilter
import com.ivanherboch.klemo.feature.bench.ReviewRow
import com.ivanherboch.klemo.feature.bench.SearchControls
import com.ivanherboch.klemo.feature.bench.SearchResults
import com.ivanherboch.klemo.feature.bench.deviceInfo
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.Verdict
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ConfirmDialog
import com.ivanherboch.klemo.ui.EmptyState
import com.ivanherboch.klemo.ui.KeepScreenOn
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.GraphicEq
import com.ivanherboch.klemo.ui.icons.ThumbUp
import com.ivanherboch.klemo.ui.icons.VolumeOff
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.voice.BenchSound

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
            title = "Ce qui ne va pas dans « ${sound.written().first()} »",
            of = sound,
            review = state.reviewOf(sound),
            flaws = Flaw.OF_SOUND,
            onToggleFlaw = { vm.toggleFlaw(sound, it) },
            onComment = { vm.setComment(sound, it) },
            onClose = { remarkOn = null },
            top = { sound.expected()?.let { Caption("Léo doit dire $it.") } },
            bottom = {
                Spacer(Modifier.height(12.dp))
                KlemoButton("Réécouter", { vm.play(sound) }, Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Rounded.VolumeUp)
            },
        )
    }
    if (showExport) {
        ExportReportSheet(
            title = "Bilan d'écoute voix",
            purpose = "il dit quels sons sont à enregistrer de nouveau.",
            file = "klemo-bilan-voix.md",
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
                        state.page == LabPage.SEARCH -> Search(state, actions)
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
                if (state.page == LabPage.SEARCH) Search(state, actions) else if (state.series != null) SeriesHint(state, actions)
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
        state.page == LabPage.SEARCH -> Found(state, actions, modifier)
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

@Composable
private fun Header(state: VoiceLabState, actions: VoiceLabActions) = BenchHeader(
    title = "Banc d'écoute",
    thing = "son",
    counts = state.counts,
    searching = state.page == LabPage.SEARCH,
    onBack = actions.onBack,
    onShowBad = actions.onShowBad,
    onAskClear = actions.onAskClear,
    onOpenExport = actions.onOpenExport,
)

@Composable
private fun Tabs(state: VoiceLabState, actions: VoiceLabActions) = BenchTabs(
    pages = LabPage.entries,
    page = state.page,
    onSelect = actions.onSelectPage,
    label = { it.label },
    left = remember(state.sounds, state.doubtful, state.reviews, state.outdated) { LabPage.entries.associateWith { page -> state.left(page).size.takeIf { page != LabPage.SEARCH } } },
    ready = state.sounds.isNotEmpty(),
)

/** Le mot cherché, quels avis montrer, et le son à remettre s'il est coupé. */
@Composable
private fun Search(state: VoiceLabState, actions: VoiceLabActions) = Column {
    SearchControls(state.query, "Une lettre, une syllabe ou un mot", actions.onSearch, state.filter, actions.onSelectFilter)
    if (state.engineInfo.mediaVolumeZero) {
        KlemoButton("Remettre le son", actions.onUnmute, Modifier.fillMaxWidth(), accent = LocalKlemo.current.red, icon = Icons.AutoMirrored.Rounded.VolumeOff, variant = ButtonVariant.PRIMARY)
    }
}

/** Tous les sons trouvés : toucher une ligne fait entendre le son. */
@Composable
private fun Found(state: VoiceLabState, actions: VoiceLabActions, modifier: Modifier) {
    val found = remember(state.sounds, state.reviews, state.query, state.filter) { state.found }
    SearchResults(found, none = if (state.showsBad && state.counts.bad == 0) "Plus aucun son mauvais." else "Aucun son ne correspond.", modifier) { sound ->
        ReviewRow(
            names = sound.written(),
            hint = sound.expected()?.toString(),
            review = state.reviewOf(sound),
            outdated = state.outdated[sound.id],
            onOpenLabel = "écouter",
            onOpen = { actions.onPlay(sound) },
            onRemark = { actions.onOpenRemark(sound) },
            onSetVerdict = { actions.onSetVerdict(sound, it) },
        ) {
            Icon(
                if (state.playingId == sound.id) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = LocalKlemo.current.blueText,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

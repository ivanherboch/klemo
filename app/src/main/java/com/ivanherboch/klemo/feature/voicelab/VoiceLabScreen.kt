package com.ivanherboch.klemo.feature.voicelab

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ivanherboch.klemo.ui.ConfirmDialog
import com.ivanherboch.klemo.ui.EmptyState
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.Hearing
import com.ivanherboch.klemo.ui.openFrenchVoiceInstaller
import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.SampleVoice
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceItem
import com.ivanherboch.klemo.voice.VoiceSample

/** Tout ce qu'on peut faire au banc d'écoute ; sans [onBack], l'en-tête montre le logo à la place de la flèche. */
@Immutable
class VoiceLabActions(
    val onPlay: (item: VoiceItem, mode: PlaybackMode, spoken: String?) -> Unit = { _, _, _ -> },
    val onSelectPage: (LabPage) -> Unit = {},
    val onListenTo: (SampleVoice) -> Unit = {},
    val onPrefer: (SampleVoice) -> Unit = {},
    val onCompare: (VoiceSample, SampleVoice) -> Unit = { _, _ -> },
    val onTogglePlayAll: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onSelectCategory: (VoiceCategory?) -> Unit = {},
    val onSelectFilter: (ReviewFilter) -> Unit = {},
    val onSetVerdict: (itemId: String, verdict: Verdict) -> Unit = { _, _ -> },
    val onToggleEdit: (itemId: String) -> Unit = {},
    val onUpdateSpoken: (itemId: String, spoken: String) -> Unit = { _, _ -> },
    val onUpdateComment: (itemId: String, comment: String) -> Unit = { _, _ -> },
    val onSetSpeechRate: (Float) -> Unit = {},
    val onRefreshStatus: () -> Unit = {},
    val onInstallVoice: () -> Unit = {},
    val onOpenExport: () -> Unit = {},
    val onAskClear: () -> Unit = {},
    val onBack: (() -> Unit)? = null,
)

/**
 * Banc d'écoute, réservé aux adultes. Première page : comparer les voix proposées pour Léo. Seconde page : écouter chaque son, syllabe et mot,
 * de comparer les sources (clip embarqué, TTS texte, SSML/IPA), d'ajuster `spoken`, de noter
 * Bon / Mauvais et d'exporter le bilan complet.
 */
@Composable
fun VoiceLabScreen(vm: VoiceLabViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showExport by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    // Revérifie volume multimédia, TalkBack et voix FR au retour des réglages Android.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshVoiceStatus() }
    // « Tout écouter » s'arrête avec l'écran : sinon la liste continuerait par-dessus les jeux de l'enfant.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.stop() }
    DisposableEffect(vm) { onDispose { vm.stop() } }

    VoiceLabContent(
        state = state,
        isTwoPane = LocalIsTwoPane.current,
        compactHeight = LocalCompactHeight.current,
        actions = remember(vm, context, onBack) {
            VoiceLabActions(
                onPlay = vm::play,
                onSelectPage = vm::setPage,
                onListenTo = vm::listenTo,
                onPrefer = vm::prefer,
                onCompare = vm::compare,
                onTogglePlayAll = vm::startPlayAll,
                onStop = vm::stop,
                onSelectCategory = vm::setCategory,
                onSelectFilter = vm::setFilter,
                onSetVerdict = vm::setVerdict,
                onToggleEdit = vm::toggleEdit,
                onUpdateSpoken = vm::updateSpoken,
                onUpdateComment = vm::updateComment,
                onSetSpeechRate = vm::setSpeechRate,
                onRefreshStatus = vm::refreshVoiceStatus,
                onInstallVoice = { openFrenchVoiceInstaller(context) },
                onOpenExport = { showExport = true },
                onAskClear = { confirmClear = true },
                onBack = onBack,
            )
        },
    )

    if (showExport) {
        ExportReportSheet(
            report = remember(state.reviews, state.engineInfo, state.speechRate) { vm.buildReport(deviceInfo()) },
            onClose = { showExport = false },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = "Réinitialiser les avis ?",
            text = "Tous les verdicts (Bon / Mauvais), textes prononcés modifiés et remarques seront effacés.",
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
fun VoiceLabContent(state: VoiceLabState, isTwoPane: Boolean, compactHeight: Boolean, actions: VoiceLabActions) {
    Box(
        Modifier
            .fillMaxSize()
            .background(LocalKlemo.current.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (isTwoPane) TwoPaneLab(state, compactHeight, actions) else SinglePaneLab(state, actions)
    }
}

/** Réglages à gauche, éléments à droite. */
@Composable
private fun TwoPaneLab(state: VoiceLabState, compactHeight: Boolean, actions: VoiceLabActions) {
    Row(
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            Modifier
                .width(if (compactHeight) 300.dp else 360.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HeaderCard(state, compact = compactHeight, actions)
            AlertsBlock(state.engineInfo, actions)
            if (state.page == LabPage.VOICES) VoicesCard(state, actions) else ControlsCard(state, actions)
        }
        if (state.page == LabPage.VOICES) {
            LazyColumn(
                Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) { voiceSamples(state, actions) }
        } else Column(Modifier.weight(1f).fillMaxHeight()) {
            FiltersBlock(state, actions)
            Spacer(Modifier.height(8.dp))
            val visible = state.visibleItems
            if (visible.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    EmptyState(
                        icon = Icons.Rounded.Hearing,
                        title = EMPTY_TITLE,
                        message = "Changez de catégorie ou de filtre d'avis pour afficher les éléments.",
                    )
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    voiceItems(visible, state, actions)
                }
            }
        }
    }
}

/** Tout dans une seule liste défilante. */
@Composable
private fun SinglePaneLab(state: VoiceLabState, actions: VoiceLabActions) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") { HeaderCard(state, compact = false, actions) }
        item(key = "alerts") { AlertsBlock(state.engineInfo, actions) }
        if (state.page == LabPage.VOICES) {
            item(key = "voices") { VoicesCard(state, actions) }
            voiceSamples(state, actions)
            return@LazyColumn
        }
        item(key = "controls") { ControlsCard(state, actions) }
        item(key = "filters") { FiltersBlock(state, actions) }
        val visible = state.visibleItems
        if (visible.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Rounded.Hearing,
                    title = EMPTY_TITLE,
                    message = "Changez de catégorie ou de filtre d'avis pour afficher les sons, syllabes ou mots.",
                    actionLabel = "Tout afficher",
                    onAction = {
                        actions.onSelectCategory(null)
                        actions.onSelectFilter(ReviewFilter.ALL)
                    },
                )
            }
        } else {
            voiceItems(visible, state, actions)
        }
    }
}

private const val EMPTY_TITLE = "Aucun élément dans ce filtre"

private fun LazyListScope.voiceItems(visible: List<VoiceItem>, state: VoiceLabState, actions: VoiceLabActions) {
    items(visible, key = { it.id }) { item ->
        VoiceItemCard(
            item = item,
            review = state.reviews[item.id] ?: ItemReview(),
            playing = state.lastSource.takeIf { state.speaking && state.activeItemId == item.id },
            editing = state.editingItemId == item.id,
            actions = actions,
        )
    }
}

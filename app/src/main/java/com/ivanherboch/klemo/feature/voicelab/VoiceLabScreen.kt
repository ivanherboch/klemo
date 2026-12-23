package com.ivanherboch.klemo.feature.voicelab

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.ConfirmDialog
import com.ivanherboch.klemo.ui.EmptyState
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.InfoPill
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoChip
import com.ivanherboch.klemo.ui.KlemoCoral
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.KlemoSheet
import com.ivanherboch.klemo.ui.KlemoTextField
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import androidx.compose.material.icons.rounded.PlayArrow
import com.ivanherboch.klemo.ui.icons.ContentCopy
import com.ivanherboch.klemo.ui.icons.DeleteOutline
import com.ivanherboch.klemo.ui.icons.Download
import com.ivanherboch.klemo.ui.icons.GraphicEq
import com.ivanherboch.klemo.ui.icons.Hearing
import com.ivanherboch.klemo.ui.icons.RecordVoiceOver
import com.ivanherboch.klemo.ui.icons.RestartAlt
import com.ivanherboch.klemo.ui.icons.Stop
import com.ivanherboch.klemo.ui.icons.ThumbDown
import com.ivanherboch.klemo.ui.icons.ThumbUp
import com.ivanherboch.klemo.ui.icons.VolumeOff
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.voice.AndroidVoice
import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceItem
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.ivanherboch.klemo.voice.VoiceSource
import java.io.File
import java.util.Locale

/**
 * Écran développeur du prototype voix (étape 1) : permet d'écouter chaque son, syllabe et mot,
 * de comparer les sources (clip embarqué, TTS texte, SSML/IPA), d'ajuster `spoken`, de noter
 * Bon / Mauvais et d'exporter le bilan complet.
 */
@Composable
fun VoiceLabScreen(vm: VoiceLabViewModel, onBack: (() -> Unit)? = null) {
    if (onBack != null) BackHandler(onBack = onBack)
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isTwoPane = LocalIsTwoPane.current
    val compactHeight = LocalCompactHeight.current
    var showExport by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    // Revérifie volume multimédia, TalkBack et voix FR au retour des réglages Android.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        vm.refreshVoiceStatus()
    }

    val deviceInfo = remember {
        "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})"
    }

    VoiceLabContent(
        state = state,
        isTwoPane = isTwoPane,
        compactHeight = compactHeight,
        onPlay = { item, mode, override -> vm.play(item, mode, override) },
        onTogglePlayAll = { vm.startPlayAll() },
        onStop = { vm.stop() },
        onSelectCategory = { vm.setCategory(it) },
        onSelectFilter = { vm.setFilter(it) },
        onSetVerdict = { id, verdict -> vm.setVerdict(id, verdict) },
        onToggleEdit = { id -> vm.toggleEdit(id) },
        onUpdateSpoken = { id, text -> vm.updateSpoken(id, text) },
        onUpdateComment = { id, text -> vm.updateComment(id, text) },
        onSetSpeechRate = { vm.setSpeechRate(it) },
        onRefreshStatus = { vm.refreshVoiceStatus() },
        onInstallVoice = {
            if (!AndroidVoice.openInstallFrenchVoice(context)) {
                Toast.makeText(context, "Impossible d'ouvrir les paramètres de synthèse vocale.", Toast.LENGTH_SHORT).show()
            }
        },
        onOpenExport = { showExport = true },
        onAskClear = { confirmClear = true },
        onBack = onBack,
    )

    if (showExport) {
        val report = remember(state.reviews, state.engineInfo, state.speechRate) {
            vm.buildReport(deviceInfo)
        }
        ExportReportSheet(
            report = report,
            onCopy = {
                copyToClipboard(context, report)
                Toast.makeText(context, "Bilan copié dans le presse-papiers.", Toast.LENGTH_SHORT).show()
            },
            onShare = { shareReport(context, report) },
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

/** Version sans état du banc d'écoute, directement testable sous Robolectric / Roborazzi. */
@Composable
fun VoiceLabContent(
    state: VoiceLabState,
    isTwoPane: Boolean,
    compactHeight: Boolean,
    onPlay: (VoiceItem, PlaybackMode, String?) -> Unit,
    onTogglePlayAll: () -> Unit,
    onStop: () -> Unit,
    onSelectCategory: (VoiceCategory?) -> Unit,
    onSelectFilter: (ReviewFilter) -> Unit,
    onSetVerdict: (String, Verdict) -> Unit,
    onToggleEdit: (String) -> Unit,
    onUpdateSpoken: (String, String) -> Unit,
    onUpdateComment: (String, String) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onRefreshStatus: () -> Unit,
    onInstallVoice: () -> Unit,
    onOpenExport: () -> Unit,
    onAskClear: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val c = LocalKlemo.current
    Box(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (isTwoPane) {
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
                    HeaderCard(state, compact = compactHeight, onAskClear = onAskClear, onBack = onBack)
                    AlertsBlock(state.engineInfo, onInstallVoice, onRefreshStatus)
                    ControlsCard(
                        state = state,
                        onSetSpeechRate = onSetSpeechRate,
                        onTogglePlayAll = onTogglePlayAll,
                        onOpenExport = onOpenExport,
                        onStop = onStop,
                    )
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    FiltersBlock(state, onSelectCategory, onSelectFilter)
                    Spacer(Modifier.height(8.dp))
                    VoiceItemsList(
                        state = state,
                        onPlay = onPlay,
                        onSetVerdict = onSetVerdict,
                        onToggleEdit = onToggleEdit,
                        onUpdateSpoken = onUpdateSpoken,
                        onUpdateComment = onUpdateComment,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "header") {
                    HeaderCard(state, compact = false, onAskClear = onAskClear, onBack = onBack)
                }
                item(key = "alerts") {
                    AlertsBlock(state.engineInfo, onInstallVoice, onRefreshStatus)
                }
                item(key = "controls") {
                    ControlsCard(
                        state = state,
                        onSetSpeechRate = onSetSpeechRate,
                        onTogglePlayAll = onTogglePlayAll,
                        onOpenExport = onOpenExport,
                        onStop = onStop,
                    )
                }
                item(key = "filters") {
                    FiltersBlock(state, onSelectCategory, onSelectFilter)
                }
                val visible = state.visibleItems
                if (visible.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            icon = Icons.Rounded.Hearing,
                            title = "Aucun élément dans ce filtre",
                            message = "Changez de catégorie ou de filtre d'avis pour afficher les sons, syllabes ou mots.",
                            actionLabel = "Tout afficher",
                            onAction = {
                                onSelectCategory(null)
                                onSelectFilter(ReviewFilter.ALL)
                            },
                        )
                    }
                } else {
                    items(visible, key = { it.id }) { item ->
                        VoiceItemCard(
                            item = item,
                            review = state.reviews[item.id] ?: ItemReview(),
                            isActive = state.activeItemId == item.id && state.speaking,
                            activeSource = if (state.activeItemId == item.id) state.lastSource else VoiceSource.NONE,
                            editing = state.editingItemId == item.id,
                            onPlay = { mode, override -> onPlay(item, mode, override) },
                            onSetVerdict = { v -> onSetVerdict(item.id, v) },
                            onToggleEdit = { onToggleEdit(item.id) },
                            onUpdateSpoken = { text -> onUpdateSpoken(item.id, text) },
                            onUpdateComment = { text -> onUpdateComment(item.id, text) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeaderCard(state: VoiceLabState, compact: Boolean, onAskClear: () -> Unit, onBack: (() -> Unit)? = null) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.Card)
    val counts = state.globalCounts
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(4.dp, shape)
            .clip(shape)
            .background(c.surface)
            .border(4.dp, c.outline, shape)
            .padding(if (compact) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onBack != null) {
                KlemoIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Retour à l'Espace parents", onBack, accent = c.blue)
            } else {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (compact) 40.dp else 48.dp)
                        .clip(RoundedCornerShape(KlemoRadius.M))
                        .background(c.bg),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "Klémo · Banc d'écoute",
                    color = c.text,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    "Prototype voix v${BuildConfig.VERSION_NAME} · ${counts.rated}/${counts.total} évalués",
                    color = c.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (state.reviews.isNotEmpty()) {
                KlemoIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Réinitialiser les avis",
                    onClick = onAskClear,
                    accent = c.red,
                )
            }
        }

        // Résumé chiffré (toujours avec libellé + icône, jamais la couleur seule).
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            InfoPill("Bons : ${counts.good}", icon = Icons.Rounded.ThumbUp, accent = c.green)
            InfoPill("Mauvais : ${counts.bad}", icon = Icons.Rounded.ThumbDown, accent = c.red)
            InfoPill("À écouter : ${counts.unrated}", icon = Icons.Rounded.Hearing)
            if (state.engineInfo.talkBackActive) {
                InfoPill("TalkBack actif", icon = Icons.Rounded.RecordVoiceOver, accent = c.gold)
            }
        }

        val info = state.engineInfo
        val voiceLine = when (info.offlineFrenchAvailable) {
            null -> "Détection de la voix française hors-ligne…"
            false -> "Aucune voix française hors-ligne détectée"
            true -> "Voix : ${info.voiceName ?: "française"} (${info.offlineFrenchVoicesCount} hors-ligne)"
        }
        Text(voiceLine, color = c.text, style = MaterialTheme.typography.bodySmall)
        info.enginePackage?.let { pkg ->
            Text("Moteur : $pkg", color = c.muted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun AlertsBlock(
    info: VoiceEngineInfo,
    onInstallVoice: () -> Unit,
    onRefreshStatus: () -> Unit,
) {
    val c = LocalKlemo.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (info.mediaVolumeZero) {
            val shape = RoundedCornerShape(KlemoRadius.L)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.redRole.fill.copy(alpha = 0.14f))
                    .border(2.dp, c.redRole.text, shape)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, tint = c.redText, modifier = Modifier.size(28.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Le volume multimédia est à zéro",
                        color = c.redText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Montez le volume du téléphone pour entendre les sons et les mots.",
                        color = c.text,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (info.offlineFrenchAvailable == false) {
            val shape = RoundedCornerShape(KlemoRadius.L)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.goldRole.fill.copy(alpha = 0.16f))
                    .border(2.dp, c.goldRole.text, shape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = c.goldText, modifier = Modifier.size(24.dp))
                    Text(
                        "Aucune voix française hors-ligne",
                        color = c.goldText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    "Les 10 clips audio embarqués restent lisibles. Installez une voix française locale pour tester les syllabes et les mots.",
                    color = c.text,
                    style = MaterialTheme.typography.bodySmall,
                )
                EqualRow {
                    KlemoButton(
                        "Installer une voix",
                        onClick = onInstallVoice,
                        modifier = Modifier.weight(1f),
                        accent = c.blue,
                        filled = true,
                        icon = Icons.Rounded.Download,
                    )
                    KlemoButton(
                        "Revérifier",
                        onClick = onRefreshStatus,
                        modifier = Modifier.weight(1f),
                        accent = c.blue,
                        variant = ButtonVariant.OUTLINED,
                        icon = Icons.Rounded.Refresh,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlsCard(
    state: VoiceLabState,
    onSetSpeechRate: (Float) -> Unit,
    onTogglePlayAll: () -> Unit,
    onOpenExport: () -> Unit,
    onStop: () -> Unit,
) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.Card)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(3.dp, shape)
            .clip(shape)
            .background(c.surface)
            .border(3.dp, c.outline, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Vitesse de la synthèse vocale", color = c.muted, style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (rate in Voice.SPEECH_RATES) {
                val label = String.format(Locale.FRANCE, "%.2f×", rate)
                KlemoChip(
                    label = label,
                    selected = kotlin.math.abs(state.speechRate - rate) < 0.01f,
                    onClick = { onSetSpeechRate(rate) },
                    accent = c.blue,
                )
            }
        }

        EqualRow {
            KlemoPillButton(
                label = if (state.autoPlayRunning) "Arrêter" else "Tout lire",
                colors = if (state.autoPlayRunning) KlemoCoral else KlemoBlue,
                onClick = onTogglePlayAll,
                modifier = Modifier.weight(1f),
                height = 54.dp,
                icon = if (state.autoPlayRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            )
            KlemoPillButton(
                label = "Exporter",
                colors = KlemoGreen,
                onClick = onOpenExport,
                modifier = Modifier.weight(1f),
                height = 54.dp,
                icon = Icons.Rounded.Share,
            )
        }

        if (state.speaking && !state.autoPlayRunning) {
            KlemoButton(
                "Arrêter la lecture",
                onClick = onStop,
                modifier = Modifier.fillMaxWidth(),
                accent = c.red,
                variant = ButtonVariant.OUTLINED,
                icon = Icons.Rounded.Stop,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FiltersBlock(
    state: VoiceLabState,
    onSelectCategory: (VoiceCategory?) -> Unit,
    onSelectFilter: (ReviewFilter) -> Unit,
) {
    val c = LocalKlemo.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            KlemoChip(
                label = "Tous (${state.allItems.size})",
                selected = state.selectedCategory == null,
                onClick = { onSelectCategory(null) },
                accent = c.blue,
            )
            for (cat in VoiceCategory.entries) {
                val n = state.allItems.count { it.category == cat }
                KlemoChip(
                    label = "${cat.label} ($n)",
                    selected = state.selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    accent = c.blue,
                )
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (filter in ReviewFilter.entries) {
                KlemoChip(
                    label = filter.label,
                    selected = state.selectedFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    accent = when (filter) {
                        ReviewFilter.GOOD -> c.green
                        ReviewFilter.BAD -> c.red
                        else -> c.gold
                    },
                )
            }
        }
    }
}

@Composable
private fun VoiceItemsList(
    state: VoiceLabState,
    onPlay: (VoiceItem, PlaybackMode, String?) -> Unit,
    onSetVerdict: (String, Verdict) -> Unit,
    onToggleEdit: (String) -> Unit,
    onUpdateSpoken: (String, String) -> Unit,
    onUpdateComment: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = state.visibleItems
    if (visible.isEmpty()) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            EmptyState(
                icon = Icons.Rounded.Hearing,
                title = "Aucun élément dans ce filtre",
                message = "Changez de catégorie ou de filtre d'avis pour afficher les éléments.",
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(visible, key = { it.id }) { item ->
                VoiceItemCard(
                    item = item,
                    review = state.reviews[item.id] ?: ItemReview(),
                    isActive = state.activeItemId == item.id && state.speaking,
                    activeSource = if (state.activeItemId == item.id) state.lastSource else VoiceSource.NONE,
                    editing = state.editingItemId == item.id,
                    onPlay = { mode, override -> onPlay(item, mode, override) },
                    onSetVerdict = { v -> onSetVerdict(item.id, v) },
                    onToggleEdit = { onToggleEdit(item.id) },
                    onUpdateSpoken = { text -> onUpdateSpoken(item.id, text) },
                    onUpdateComment = { text -> onUpdateComment(item.id, text) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceItemCard(
    item: VoiceItem,
    review: ItemReview,
    isActive: Boolean,
    activeSource: VoiceSource,
    editing: Boolean,
    onPlay: (PlaybackMode, String?) -> Unit,
    onSetVerdict: (Verdict) -> Unit,
    onToggleEdit: () -> Unit,
    onUpdateSpoken: (String) -> Unit,
    onUpdateComment: (String) -> Unit,
) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.Card)
    val borderColor = when {
        isActive -> c.select
        review.verdict == Verdict.GOOD -> c.green
        review.verdict == Verdict.BAD -> c.red
        else -> c.outline
    }
    val effectiveSpoken = review.customSpoken ?: item.spoken
    val isModified = review.customSpoken != null && review.customSpoken != item.spoken

    Column(
        Modifier
            .fillMaxWidth()
            .shadow(if (isActive) 6.dp else 2.dp, shape)
            .clip(shape)
            .background(c.surface)
            .border(4.dp, borderColor, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // En-tête : texte affiché en grand (written) + catégorie + verdict courant.
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    item.written,
                    color = c.text,
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    InfoPill(item.category.label)
                    if (isModified) InfoPill("spoken modifié", accent = c.gold)
                    if (isActive) InfoPill(activeSource.label, icon = Icons.Rounded.GraphicEq, accent = c.blue)
                }
            }
            KlemoIconButton(
                icon = Icons.Rounded.Edit,
                contentDescription = "Modifier la prononciation de ${item.written}",
                onClick = onToggleEdit,
                selected = editing,
                accent = c.blue,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "Envoyé au TTS : « $effectiveSpoken »",
                color = c.text,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!item.ipa.isNullOrBlank()) {
                Text("IPA : /${item.ipa}/", color = c.muted, style = MaterialTheme.typography.bodySmall)
            }
            if (item.note.isNotBlank()) {
                Text(item.note, color = c.muted, style = MaterialTheme.typography.bodySmall)
            }
            if (review.comment.isNotBlank() && !editing) {
                Text("Remarque : ${review.comment}", color = c.blueText, style = MaterialTheme.typography.bodySmall)
            }
        }

        // Boutons d'écoute : comparaison directe Clip / TTS / IPA pour les sons.
        if (item.clipKey != null) {
            EqualRow {
                KlemoPillButton(
                    label = "Clip",
                    colors = KlemoBlue,
                    onClick = { onPlay(PlaybackMode.CLIP_ONLY, null) },
                    modifier = Modifier.weight(1f),
                    height = 50.dp,
                    maxSize = 15.sp,
                    icon = Icons.Rounded.GraphicEq,
                    contentDescription = "Écouter le clip de ${item.written}",
                )
                KlemoPillButton(
                    label = "TTS",
                    colors = KlemoOrange,
                    onClick = { onPlay(PlaybackMode.TTS_PLAIN, effectiveSpoken) },
                    modifier = Modifier.weight(1f),
                    height = 50.dp,
                    maxSize = 15.sp,
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Écouter ${item.written} avec le TTS texte",
                )
                KlemoPillButton(
                    label = "IPA",
                    colors = KlemoGreen,
                    onClick = { onPlay(PlaybackMode.TTS_SSML, effectiveSpoken) },
                    modifier = Modifier.weight(1f),
                    height = 50.dp,
                    maxSize = 15.sp,
                    icon = Icons.Rounded.RecordVoiceOver,
                    contentDescription = "Écouter ${item.written} avec SSML IPA",
                )
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KlemoPillButton(
                    label = "Écouter (TTS)",
                    colors = KlemoBlue,
                    onClick = { onPlay(PlaybackMode.TTS_PLAIN, effectiveSpoken) },
                    modifier = Modifier.weight(1f),
                    height = 50.dp,
                    maxSize = 16.sp,
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Écouter ${item.written}",
                )
                if (!item.ipa.isNullOrBlank()) {
                    KlemoPillButton(
                        label = "IPA",
                        colors = KlemoOrange,
                        onClick = { onPlay(PlaybackMode.TTS_SSML, effectiveSpoken) },
                        modifier = Modifier.weight(0.55f),
                        height = 50.dp,
                        maxSize = 15.sp,
                        icon = Icons.Rounded.RecordVoiceOver,
                        contentDescription = "Écouter ${item.written} avec SSML IPA",
                    )
                }
            }
        }

        // Boutons de verdict (icône + libellé explicite).
        EqualRow {
            KlemoButton(
                label = "Bon",
                onClick = { onSetVerdict(Verdict.GOOD) },
                modifier = Modifier.weight(1f),
                accent = c.green,
                filled = review.verdict == Verdict.GOOD,
                variant = if (review.verdict == Verdict.GOOD) ButtonVariant.PRIMARY else ButtonVariant.OUTLINED,
                icon = Icons.Rounded.ThumbUp,
            )
            KlemoButton(
                label = "Mauvais",
                onClick = { onSetVerdict(Verdict.BAD) },
                modifier = Modifier.weight(1f),
                accent = c.red,
                filled = review.verdict == Verdict.BAD,
                variant = if (review.verdict == Verdict.BAD) ButtonVariant.PRIMARY else ButtonVariant.OUTLINED,
                icon = Icons.Rounded.ThumbDown,
            )
        }

        if (editing) {
            SpokenEditor(
                item = item,
                initialSpoken = effectiveSpoken,
                initialComment = review.comment,
                onUpdateSpoken = onUpdateSpoken,
                onUpdateComment = onUpdateComment,
                onTest = { spoken -> onPlay(PlaybackMode.TTS_PLAIN, spoken) },
                onResetSpoken = { onUpdateSpoken(item.spoken) },
            )
        }
    }
}

@Composable
private fun SpokenEditor(
    item: VoiceItem,
    initialSpoken: String,
    initialComment: String,
    onUpdateSpoken: (String) -> Unit,
    onUpdateComment: (String) -> Unit,
    onTest: (String) -> Unit,
    onResetSpoken: () -> Unit,
) {
    val c = LocalKlemo.current
    var spokenDraft by remember(item.id) { mutableStateOf(initialSpoken) }
    var commentDraft by remember(item.id) { mutableStateOf(initialComment) }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KlemoRadius.L))
            .background(c.surfaceSubtle)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Corriger la prononciation", color = c.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        KlemoTextField(
            value = spokenDraft,
            onValueChange = {
                spokenDraft = it
                onUpdateSpoken(it)
            },
            label = "Texte prononcé (spoken)",
            modifier = Modifier.fillMaxWidth(),
        )
        KlemoTextField(
            value = commentDraft,
            onValueChange = {
                commentDraft = it
                onUpdateComment(it)
            },
            label = "Remarque (facultatif)",
            modifier = Modifier.fillMaxWidth(),
        )
        EqualRow {
            KlemoButton(
                "Tester",
                onClick = {
                    onUpdateSpoken(spokenDraft)
                    onTest(spokenDraft.ifBlank { item.spoken })
                },
                modifier = Modifier.weight(1f),
                accent = c.blue,
                filled = true,
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
            )
            KlemoButton(
                "Défaut",
                onClick = {
                    spokenDraft = item.spoken
                    onResetSpoken()
                },
                modifier = Modifier.weight(1f),
                variant = ButtonVariant.OUTLINED,
                icon = Icons.Rounded.RestartAlt,
            )
        }
    }
}

@Composable
private fun ExportReportSheet(
    report: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit,
) {
    val c = LocalKlemo.current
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
                onClick = onShare,
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Share,
            )
            KlemoPillButton(
                label = "Copier",
                colors = KlemoGreen,
                onClick = onCopy,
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
                    .clip(RoundedCornerShape(KlemoRadius.M))
                    .background(c.surfaceSubtle)
                    .border(1.dp, c.outline, RoundedCornerShape(KlemoRadius.M))
                    .padding(12.dp),
            )
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cb = context.getSystemService(ClipboardManager::class.java)
    cb?.setPrimaryClip(ClipData.newPlainText("Bilan voix Klémo", text))
}

private fun shareReport(context: Context, report: String) {
    val shareIntent = runCatching {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "klemo-bilan-voix.md")
        file.writeText(report)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Klémo — Bilan d'écoute voix")
            putExtra(Intent.EXTRA_TEXT, report)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }.getOrElse {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Klémo — Bilan d'écoute voix")
            putExtra(Intent.EXTRA_TEXT, report)
        }
    }
    context.startActivity(Intent.createChooser(shareIntent, "Partager le bilan d'écoute"))
}

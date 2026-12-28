package com.ivanherboch.klemo.feature.drawinglab

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ivanherboch.klemo.feature.bench.BenchHeader
import com.ivanherboch.klemo.feature.bench.BenchTabs
import com.ivanherboch.klemo.feature.bench.ExportReportSheet
import com.ivanherboch.klemo.feature.bench.ReviewFilter
import com.ivanherboch.klemo.feature.bench.ReviewRow
import com.ivanherboch.klemo.feature.bench.SearchControls
import com.ivanherboch.klemo.feature.bench.SearchResults
import com.ivanherboch.klemo.feature.bench.deviceInfo
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.Verdict
import com.ivanherboch.klemo.ui.ConfirmDialog
import com.ivanherboch.klemo.ui.EmptyState
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.ThumbUp

/** Tout ce qu'on peut faire au banc des dessins. */
@Immutable
class DrawingLabActions(
    val onBack: () -> Unit = {},
    val onSelectPage: (DrawingPage) -> Unit = {},
    val onShowBad: () -> Unit = {},
    val onTouch: (Drawing) -> Unit = {},
    val onEnlarge: (Drawing) -> Unit = {},
    val onValidate: () -> Unit = {},
    val onGoBack: () -> Unit = {},
    val onSetVerdict: (Drawing, Verdict) -> Unit = { _, _ -> },
    val onToggleFlaw: (Drawing, Flaw) -> Unit = { _, _ -> },
    val onSearch: (String) -> Unit = {},
    val onSelectFilter: (ReviewFilter) -> Unit = {},
    val onOpenExport: () -> Unit = {},
    val onAskClear: () -> Unit = {},
)

/** Banc des dessins, réservé aux adultes : douze dessins à la fois, on ne touche que ceux qui ne vont pas, et le bilan dit lesquels refaire. */
@Composable
fun DrawingLabScreen(vm: DrawingLabViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val state by vm.state.collectAsStateWithLifecycle()
    var showExport by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var enlarged by remember { mutableStateOf<Drawing?>(null) }
    DisposableEffect(vm) { onDispose(vm::leave) }

    DrawingLabContent(
        state = state,
        isTwoPane = LocalIsTwoPane.current,
        actions = remember(vm, onBack) {
            DrawingLabActions(
                onBack = onBack,
                onSelectPage = vm::setPage,
                onShowBad = vm::showBad,
                onTouch = vm::touch,
                onEnlarge = { enlarged = it },
                onValidate = vm::validate,
                onGoBack = vm::goBack,
                onSetVerdict = vm::setVerdict,
                onToggleFlaw = vm::toggleFlaw,
                onSearch = vm::setQuery,
                onSelectFilter = vm::setFilter,
                onOpenExport = { showExport = true },
                onAskClear = { confirmClear = true },
            )
        },
    )

    enlarged?.let { drawing ->
        LargeDrawing(
            drawing = drawing,
            review = state.reviewOf(drawing),
            onSetVerdict = { vm.setVerdict(drawing, it) },
            onToggleFlaw = { vm.toggleFlaw(drawing, it) },
            onComment = { vm.setComment(drawing, it) },
            onClose = { enlarged = null },
        )
    }
    if (showExport) {
        ExportReportSheet(
            title = "Bilan des dessins",
            purpose = "il dit quels dessins sont à refaire.",
            file = "klemo-bilan-dessins.md",
            report = remember(state.reviews) { vm.buildReport(deviceInfo()) },
            onClose = { showExport = false },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = "Effacer tous les avis ?",
            text = "Les dessins déjà jugés et les remarques seront oubliés : il faudra tout regarder de nouveau.",
            confirmLabel = "Tout effacer",
            onConfirm = {
                confirmClear = false
                vm.clearAllReviews()
            },
            onDismiss = { confirmClear = false },
        )
    }
}

/** Version sans état du banc des dessins, directement testable sous Robolectric / Roborazzi. */
@Composable
fun DrawingLabContent(state: DrawingLabState, isTwoPane: Boolean, actions: DrawingLabActions) {
    PrepareDrawings(state.following)
    Box(
        Modifier
            .fillMaxSize()
            .background(LocalKlemo.current.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (isTwoPane) {
            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.width(320.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Top(state, actions)
                    if (state.sheet.isNotEmpty() && state.page != DrawingPage.SEARCH) {
                        Spacer(Modifier.weight(1f))
                        SheetButtons(state, actions)
                    }
                }
                Drawings(state, columns = 4, actions, Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Top(state, actions)
                Drawings(state, columns = 3, actions, Modifier.weight(1f).fillMaxWidth())
                if (state.sheet.isNotEmpty() && state.page != DrawingPage.SEARCH) SheetButtons(state, actions)
            }
        }
    }
}

/** L'avancée, les pages, puis de quoi chercher, ou quoi faire. */
@Composable
private fun ColumnScope.Top(state: DrawingLabState, actions: DrawingLabActions) {
    BenchHeader(
        title = "Banc des dessins",
        thing = "dessin",
        counts = state.counts,
        searching = state.page == DrawingPage.SEARCH,
        onBack = actions.onBack,
        onShowBad = actions.onShowBad,
        onAskClear = actions.onAskClear,
        onOpenExport = actions.onOpenExport,
    )
    BenchTabs(
        pages = DrawingPage.entries,
        page = state.page,
        onSelect = actions.onSelectPage,
        label = { it.label },
        left = remember(state.drawings, state.reviews, state.outdated) { DrawingPage.entries.associateWith { page -> state.left(page).size.takeIf { page != DrawingPage.SEARCH } } },
        ready = state.drawings.isNotEmpty(),
    )
    if (state.page == DrawingPage.SEARCH) {
        SearchControls(state.query, "Ce que le dessin montre", actions.onSearch, state.filter, actions.onSelectFilter)
    } else if (state.sheet.isNotEmpty()) {
        WhatIsWrong(state, actions)
    }
}

/** Ce qu'on juge : la feuille, la liste où chercher, ou plus rien. */
@Composable
private fun Drawings(state: DrawingLabState, columns: Int, actions: DrawingLabActions, modifier: Modifier) {
    when {
        state.drawings.isEmpty() -> Spacer(modifier)
        state.page == DrawingPage.SEARCH -> Found(state, actions, modifier)
        state.sheet.isNotEmpty() -> DrawingSheet(state, columns, actions, modifier)
        else -> Box(modifier, contentAlignment = Alignment.Center) {
            val next = state.nextPage
            EmptyState(
                icon = Icons.Rounded.ThumbUp,
                title = "Tout est jugé ici",
                message = if (next != null) "Il reste des dessins à regarder dans « ${next.label} »." else "Vous avez regardé tous les dessins. Il ne reste qu'à envoyer le bilan.",
                actionLabel = if (next != null) "Continuer" else "Voir le bilan",
                onAction = { if (next != null) actions.onSelectPage(next) else actions.onOpenExport() },
            )
        }
    }
}

/** Tous les dessins trouvés : toucher une ligne montre le dessin en grand. */
@Composable
private fun Found(state: DrawingLabState, actions: DrawingLabActions, modifier: Modifier) {
    val found = remember(state.drawings, state.reviews, state.query, state.filter) { state.found }
    SearchResults(found, none = if (state.showsBad && state.counts.bad == 0) "Plus aucun dessin mauvais." else "Aucun dessin ne correspond.", modifier) { drawing ->
        ReviewRow(
            names = drawing.names,
            hint = drawing.about,
            review = state.reviewOf(drawing),
            outdated = state.outdated[drawing.id],
            onOpenLabel = "voir en grand",
            onOpen = { actions.onEnlarge(drawing) },
            onRemark = { actions.onEnlarge(drawing) },
            onSetVerdict = { actions.onSetVerdict(drawing, it) },
        ) { Thumbnail(drawing) }
    }
}

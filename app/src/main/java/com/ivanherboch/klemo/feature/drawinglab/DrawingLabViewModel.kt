package com.ivanherboch.klemo.feature.drawinglab

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.feature.bench.ReviewFilter
import com.ivanherboch.klemo.feature.bench.Wanted
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.Judged
import com.ivanherboch.klemo.review.ReviewCounts
import com.ivanherboch.klemo.review.ReviewStore
import com.ivanherboch.klemo.review.Verdict
import com.ivanherboch.klemo.review.appendVerdicts
import com.ivanherboch.klemo.review.judging
import com.ivanherboch.klemo.review.othersAreGood
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Assez de dessins pour avancer vite, assez peu pour que chacun se voie bien sur un téléphone, sans défiler. */
const val SHEET_SIZE = 12

/** Le temps de voir qu'une nouvelle feuille est arrivée. */
private const val TURN_MS = 600L

/** Ce que montre le banc des dessins. */
@Immutable
data class DrawingLabState(
    val page: DrawingPage = DrawingPage.WORDS,
    /** Vide le temps de relever les empreintes. */
    val drawings: List<Drawing> = emptyList(),
    /** Les avis qui valent encore, par [Drawing.id]. */
    val reviews: Map<String, ItemReview> = emptyMap(),
    /** Les avis d'avant, sur un dessin refait depuis : il est à revoir. */
    val outdated: Map<String, ItemReview> = emptyMap(),
    /** Les dessins à l'écran ; vide quand tout est jugé dans cette page. */
    val sheet: List<Drawing> = emptyList(),
    /** Le dernier marqué mauvais : on peut dire aussitôt ce qui ne va pas. */
    val pointed: Drawing? = null,
    val canGoBack: Boolean = false,
    val query: String = "",
    val filter: ReviewFilter = ReviewFilter.ALL,
) {
    /** Ce qu'on regarde : la liste des mauvais. */
    val showsBad: Boolean get() = page == DrawingPage.SEARCH && filter == ReviewFilter.BAD

    val counts: ReviewCounts get() = ReviewCounts.of(drawings, reviews)

    fun reviewOf(drawing: Drawing): ItemReview = reviews[drawing.id] ?: ItemReview()

    val badInSheet: Int get() = sheet.count { reviewOf(it).verdict == Verdict.BAD }

    /** Ce qui reste à juger dans [page], les dessins refaits d'abord. */
    fun left(page: DrawingPage): List<Drawing> = drawings.filter { it.page == page && reviewOf(it).verdict == Verdict.UNRATED }.sortedByDescending { it.id in outdated }

    /** Ce qu'on verra une fois cette feuille jugée : à lire d'avance. */
    val following: List<Drawing> get() = (left(page) - sheet.toSet()).take(SHEET_SIZE)

    /** La première page où il reste à juger, sinon null. */
    val nextPage: DrawingPage? get() = DrawingPage.entries.firstOrNull { left(it).isNotEmpty() }

    /** Les dessins de la page « Chercher ». */
    val found: List<Drawing> get() = Wanted(query, filter).let { wanted -> drawings.filter { wanted.fits(reviewOf(it).verdict, it.names) } }
}

private data class DrawingUiState(
    /** La page choisie ; sinon, la première où il reste à juger, puis les mauvais. */
    val page: DrawingPage? = null,
    /** La feuille entamée ; sinon, elle suit ce qui reste à juger. */
    val sheet: List<Drawing>? = null,
    val pointed: Drawing? = null,
    /** Ce qui était à l'écran avant cette feuille. */
    val previous: Pair<DrawingPage, List<Drawing>>? = null,
    val query: String = "",
    /** Le choix fait dans « Chercher » ; sinon, tous, ou les mauvais quand ils sont tout ce qui reste. */
    val filter: ReviewFilter? = null,
)

/** Le banc des dessins : une feuille de [SHEET_SIZE] dessins à la fois, on touche ceux qui ne vont pas, puis un seul appui dit que les autres sont bons. [work] : où relever leurs empreintes. */
class DrawingLabViewModel(
    private val store: ReviewStore,
    private val drawings: () -> List<Drawing>,
    private val work: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val ui = MutableStateFlow(DrawingUiState())
    private val bench = MutableStateFlow(emptyList<Drawing>())

    val state: StateFlow<DrawingLabState> = combine(ui, store.reviews, bench) { local, reviews, drawings ->
        val judged = Judged.of(drawings, reviews)
        val shown = DrawingLabState(drawings = drawings, reviews = judged.reviews, outdated = judged.outdated, canGoBack = local.previous != null, query = local.query)
        val onlyBadLeft = local.page == null && shown.nextPage == null && shown.counts.bad > 0
        val page = local.page ?: shown.nextPage ?: if (onlyBadLeft) DrawingPage.SEARCH else DrawingPage.WORDS
        shown.copy(
            page = page,
            filter = local.filter ?: if (onlyBadLeft) ReviewFilter.BAD else ReviewFilter.ALL,
            sheet = local.sheet ?: shown.left(page).take(SHEET_SIZE),
            pointed = local.pointed?.takeIf { shown.reviewOf(it).verdict == Verdict.BAD },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DrawingLabState())

    init {
        viewModelScope.launch { bench.value = withContext(work) { drawings() } }
    }

    /** On quitte le banc : en revenant, on repart de ce qui reste à faire. */
    fun leave() {
        ui.value = DrawingUiState()
    }

    fun setPage(page: DrawingPage) = ui.update { it.copy(page = page, sheet = null, pointed = null, previous = null) }

    /** Tous les dessins jugés mauvais, quelle que soit la page. */
    fun showBad() {
        setPage(DrawingPage.SEARCH)
        ui.update { it.copy(query = "", filter = ReviewFilter.BAD) }
    }

    fun setQuery(query: String) = ui.update { it.copy(page = DrawingPage.SEARCH, query = query) }

    fun setFilter(filter: ReviewFilter) = ui.update { it.copy(page = DrawingPage.SEARCH, filter = filter) }

    // ---- La feuille ----

    /** On touche un dessin de la feuille : il devient mauvais, ou ne l'est plus. */
    fun touch(drawing: Drawing) {
        val now = state.value
        if (drawing !in now.sheet) return
        // La feuille ne bouge plus sous le doigt.
        ui.update { it.copy(page = now.page, sheet = now.sheet, pointed = drawing) }
        change(drawing) { it.toggled(Verdict.BAD) }
    }

    private var turning: Job? = null

    /** Ce qui n'est pas marqué mauvais est bon ; la feuille suivante s'affiche aussitôt. Un double appui ne la valide pas à son tour : personne ne l'a encore vue. */
    fun validate() {
        if (turning?.isActive == true) return
        val now = state.value
        val sheet = now.sheet.ifEmpty { return }
        turning = viewModelScope.launch {
            store.update { it.othersAreGood(sheet) }
            val page = (listOf(now.page) + DrawingPage.entries).firstOrNull { (now.left(it) - sheet.toSet()).isNotEmpty() } ?: now.page
            ui.update { it.copy(page = page, sheet = null, pointed = null, previous = now.page to sheet) }
            delay(TURN_MS)
        }
    }

    /** Un doute après coup : la feuille d'avant revient, avec ses avis. */
    fun goBack() = ui.update { now -> now.previous?.let { (page, sheet) -> now.copy(page = page, sheet = sheet, pointed = null, previous = null) } ?: now }

    // ---- Un seul dessin ----

    fun setVerdict(drawing: Drawing, verdict: Verdict) = change(drawing) { it.toggled(verdict) }

    /** Un reproche suffit à le rendre mauvais. */
    fun toggleFlaw(drawing: Drawing, flaw: Flaw) = change(drawing) { review -> review.toggled(flaw).let { if (it.flaws.isEmpty()) it else it.copy(verdict = Verdict.BAD) } }

    fun setComment(drawing: Drawing, comment: String) = change(drawing) { it.copy(comment = comment) }

    private fun change(drawing: Drawing, change: (ItemReview) -> ItemReview) {
        val now = state.value
        // Juger ne fait changer ni la feuille ni la liste des mauvais sous le doigt.
        ui.update { it.copy(page = now.page, sheet = now.sheet.ifEmpty { null }, filter = if (now.showsBad) ReviewFilter.BAD else it.filter) }
        viewModelScope.launch { store.update { it.judging(drawing, change) } }
    }

    fun clearAllReviews() {
        viewModelScope.launch {
            store.update { emptyMap() }
            ui.value = DrawingUiState()
        }
    }

    fun buildReport(deviceInfo: String): String = drawingReport(state.value.drawings, state.value.reviews, deviceInfo, BuildConfig.VERSION_NAME)
}

/** Le bilan du banc des dessins, à envoyer. */
internal fun drawingReport(drawings: List<Drawing>, reviews: Map<String, ItemReview>, deviceInfo: String, appVersion: String): String = buildString {
    val counts = ReviewCounts.of(drawings, reviews)
    appendLine("# Klémo — Bilan des dessins (v$appVersion)")
    appendLine()
    appendLine("- **Appareil** : $deviceInfo")
    appendLine("- **Jugés** : ${counts.rated} dessins sur ${counts.total} (${counts.good} bons, ${counts.bad} mauvais)")
    appendVerdicts(drawings, reviews, unseen = "Pas encore vus" to "à regarder", list = { it.page.label }, name = { it.name }) { drawing ->
        "**${drawing.names.joinToString(", ")}** (`${drawing.id}`)${drawing.about?.let { " · $it" }.orEmpty()}"
    }
}

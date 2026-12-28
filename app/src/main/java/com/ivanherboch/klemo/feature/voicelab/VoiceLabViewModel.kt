package com.ivanherboch.klemo.feature.voicelab

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.Flaw
import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.Judged
import com.ivanherboch.klemo.voice.ReviewCounts
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceItem
import com.ivanherboch.klemo.voice.VoiceReport
import com.ivanherboch.klemo.voice.VoiceReviewStore
import java.text.Normalizer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Les pages du banc d'écoute : quatre lots à juger par séries, puis tous les sons, pour en retrouver un ou revoir un avis. */
enum class LabPage(val label: String, val category: VoiceCategory? = null) {
    FIRST("D'abord"),
    SOUNDS("Sons", VoiceCategory.SOUND),
    SYLLABLES("Syllabes", VoiceCategory.SYLLABLE),
    WORDS("Mots", VoiceCategory.WORD),
    SEARCH("Chercher"),
}

/** Quels avis montrer dans la page « Chercher ». */
enum class ReviewFilter(val label: String, val verdict: Verdict?) {
    ALL("Tous", null),
    BAD("Mauvais", Verdict.BAD),
    GOOD("Bons", Verdict.GOOD),
    UNRATED("À écouter", Verdict.UNRATED),
}

/** Des sons qui s'enchaînent, à juger ensemble : on touche ceux qui ne vont pas, puis un seul appui dit que les autres sont bons. */
@Immutable
data class Series(val sounds: List<BenchSound>, val heard: Set<String> = emptySet()) {
    val finished: Boolean get() = sounds.all { it.id in heard }

    companion object {
        /** Assez pour avancer vite, assez peu pour que tout tienne à l'écran et reste dans l'oreille. */
        const val SIZE = 18
    }
}

/** Ce que montre le banc d'écoute. */
@Immutable
data class VoiceLabState(
    val page: LabPage = LabPage.FIRST,
    /** Vide le temps d'ouvrir les enregistrements. */
    val sounds: List<BenchSound> = emptyList(),
    /** Les bruits, puis les sons où le contrôle automatique hésite, le plus douteux d'abord. */
    val doubtful: List<BenchSound> = emptyList(),
    /** Les avis qui valent encore, par [BenchSound.id]. */
    val reviews: Map<String, ItemReview> = emptyMap(),
    /** Les avis d'avant, sur un son refait depuis : il est à réécouter. */
    val outdated: Map<String, ItemReview> = emptyMap(),
    val engineInfo: VoiceEngineInfo = VoiceEngineInfo(),
    /** Ce qu'on entend en ce moment. */
    val playingId: String? = null,
    /** La série à l'écran, null quand tout est jugé dans cette page. */
    val series: Series? = null,
    val running: Boolean = false,
    val canGoBack: Boolean = false,
    val query: String = "",
    val filter: ReviewFilter = ReviewFilter.ALL,
) {
    /** Ce qu'on regarde : la liste des mauvais. */
    val showsBad: Boolean get() = page == LabPage.SEARCH && filter == ReviewFilter.BAD

    val counts: ReviewCounts get() = VoiceReport.counts(sounds, reviews)

    fun reviewOf(sound: BenchSound): ItemReview = reviews[sound.id] ?: ItemReview()

    /** Les sons de la série jugés mauvais. */
    val badInSeries: List<BenchSound> get() = series?.sounds.orEmpty().filter { reviewOf(it).verdict == Verdict.BAD }

    /** Ce qui reste à juger dans [page]. */
    fun left(page: LabPage): List<BenchSound> = when {
        page == LabPage.FIRST -> (sounds.filter { it.id in outdated } + doubtful).distinct()
        page.category != null -> sounds.filter { page.category in it }
        else -> emptyList()
    }.filter { reviewOf(it).verdict == Verdict.UNRATED }

    /** La première page où il reste à juger, sinon null. */
    val nextPage: LabPage? get() = LabPage.entries.firstOrNull { left(it).isNotEmpty() }

    /** Les sons de la page « Chercher » : « fe » trouve « fé ». */
    val found: List<BenchSound>
        get() {
            val wanted = plain(query)
            return sounds.filter { sound -> (filter.verdict == null || reviewOf(sound).verdict == filter.verdict) && (wanted.isEmpty() || sound.written().any { wanted in plain(it) }) }
        }

    /** Sans majuscules ni accents, pour chercher sans y penser. */
    private fun plain(text: String) = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).filter { it.isLetter() }
}

private data class LocalUiState(
    /** La page choisie ; sinon, la première où il reste à juger, puis les mauvais. */
    val page: LabPage? = null,
    val playedId: String? = null,
    val series: Series? = null,
    /** Ce qui était à l'écran avant cette série. */
    val previous: Pair<LabPage, Series>? = null,
    val running: Boolean = false,
    val query: String = "",
    /** Le choix fait dans « Chercher » ; sinon, tous, ou les mauvais quand ils sont tout ce qui reste. */
    val filter: ReviewFilter? = null,
)

/** Les enregistrements du banc, et ceux à faire écouter d'abord. */
private class Bench(val sounds: List<BenchSound> = emptyList(), val doubtful: List<BenchSound> = emptyList())

/**
 * Le banc d'écoute : juger vite les sons de la voix. [doubtful] : les textes à faire écouter d'abord ; [work] : où lire les enregistrements.
 * La vitesse est celle de toute l'application, choisie dans les réglages.
 */
class VoiceLabViewModel(
    private val voice: Voice,
    private val store: VoiceReviewStore,
    settings: SettingsRepository,
    private val doubtful: () -> List<String>,
    private val items: List<VoiceItem> = VoiceCatalog.all,
    private val work: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val ui = MutableStateFlow(LocalUiState())
    private val bench = MutableStateFlow(Bench())
    private val speechRate = settings.settings.map { it.forChild(it.activeProfileId).speechRate }.stateIn(viewModelScope, SharingStarted.Eagerly, Voice.DEFAULT_SPEECH_RATE)
    private var chain: Job? = null

    val state: StateFlow<VoiceLabState> = combine(ui, store.reviews, voice.engineInfo, voice.speaking, bench) { local, reviews, info, speaking, bench ->
        val judged = Judged.of(bench.sounds, reviews)
        val shown = VoiceLabState(
            sounds = bench.sounds,
            doubtful = bench.doubtful,
            reviews = judged.reviews,
            outdated = judged.outdated,
            engineInfo = info,
            playingId = local.playedId.takeIf { speaking },
            running = local.running,
            canGoBack = local.previous != null,
            query = local.query,
        )
        val onlyBadLeft = local.page == null && shown.nextPage == null && shown.counts.bad > 0
        val page = local.page ?: shown.nextPage ?: if (onlyBadLeft) LabPage.SEARCH else LabPage.FIRST
        val filter = local.filter ?: if (onlyBadLeft) ReviewFilter.BAD else ReviewFilter.ALL
        // Tant qu'on n'a rien écouté, la série suit les avis ; ensuite, elle ne bouge plus.
        shown.copy(page = page, filter = filter, series = local.series ?: seriesOf(shown.left(page)))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoiceLabState())

    init {
        voice.prepare()
        viewModelScope.launch {
            val ready = withContext(work) {
                val sounds = BenchSound.of(items, voice::print)
                val rank = doubtful().withIndex().associate { (rank, text) -> text to rank }
                fun BenchSound.rank() = items.firstNotNullOfOrNull { rank[it.spoken] }
                Bench(sounds, sounds.filter { it.noise != null } + sounds.filter { it.noise == null && it.rank() != null }.sortedBy { it.rank() })
            }
            // Un avis d'avant les empreintes porte sur le son d'aujourd'hui : on le note, pour savoir plus tard si ce son a été refait. Un bruit n'a d'empreinte que refait.
            val prints = ready.sounds.filter { it.noise == null }.flatMap { sound -> sound.items.map { it.id to sound.print } }.toMap()
            store.update { all -> all.mapValues { (id, review) -> if (review.sound == null) review.copy(sound = prints[id]) else review } }
            bench.value = ready
        }
    }

    /** On quitte le banc. En revenant, une série entamée attend où elle en était ; sinon, on repart de ce qui reste à faire. */
    fun leave() {
        stop()
        ui.update { if (it.series?.heard.isNullOrEmpty()) LocalUiState() else it }
    }

    fun refreshVoiceStatus() = voice.refreshStatus()

    fun unmute() = voice.unmute()

    fun setPage(page: LabPage) {
        stop()
        ui.update { it.copy(page = page, series = null, previous = null) }
    }

    /** Tous les sons jugés mauvais, quelle que soit la page. */
    fun showBad() {
        setPage(LabPage.SEARCH)
        ui.update { it.copy(query = "", filter = ReviewFilter.BAD) }
    }

    fun setQuery(query: String) = ui.update { it.copy(page = LabPage.SEARCH, query = query) }

    fun setFilter(filter: ReviewFilter) = ui.update { it.copy(page = LabPage.SEARCH, filter = filter) }

    // ---- La série ----

    /** Lance la série, la met en pause, ou la reprend où elle en était. */
    fun startOrPause() {
        val series = state.value.series ?: return
        when {
            ui.value.running -> stop()
            // Son coupé : rien ne s'entendrait, et tout passerait pour bon. L'écran propose de le remettre.
            !voice.engineInfo.value.mediaVolumeZero -> run(state.value.page, series)
        }
    }

    /** Rejoue toute la série ; les avis déjà donnés restent. */
    fun replaySeries() {
        val series = state.value.series ?: return
        if (!voice.engineInfo.value.mediaVolumeZero) run(state.value.page, series.copy(heard = emptySet()))
    }

    private fun run(page: LabPage, series: Series) {
        chain?.cancel()
        ui.update { it.copy(page = page, series = series, running = true) }
        chain = viewModelScope.launch {
            for (sound in series.sounds) {
                if (sound.id in ui.value.series?.heard.orEmpty()) continue
                delay(BREATH_MS)
                playNow(sound)
                voice.awaitIdle()
            }
            ui.update { it.copy(running = false) }
        }
    }

    /**
     * On touche un son de la série. Déjà entendu, il devient mauvais, ou ne l'est plus ; hors de l'enchaînement, il se fait aussi réentendre.
     * Pendant l'enchaînement, rien n'est coupé, et un son pas encore entendu attend son tour.
     */
    fun touch(sound: BenchSound) {
        val now = state.value
        val series = now.series ?: return
        if (sound.id in series.heard) setVerdict(sound, Verdict.BAD)
        if (ui.value.running) return
        ui.update { it.copy(page = now.page, series = series) }
        playNow(sound)
    }

    /** Ce qui n'est pas marqué mauvais est bon ; la série suivante démarre aussitôt. */
    fun validate() {
        val now = state.value
        val series = now.series?.takeIf { it.finished && !ui.value.running } ?: return
        viewModelScope.launch {
            store.update { all -> all + series.sounds.flatMap { sound -> changed(all, sound) { if (it.verdict == Verdict.BAD) it else ItemReview(Verdict.GOOD) } } }
            fun next(page: LabPage) = seriesOf(state.value.left(page) - series.sounds.toSet())
            val before = now.page to series
            ui.update { it.copy(previous = before) }
            val following = next(now.page)
            if (following != null) return@launch run(now.page, following)
            // Lot fini : le suivant s'affiche, et attend qu'on le lance.
            val page = LabPage.entries.firstOrNull { next(it) != null } ?: now.page
            ui.update { it.copy(page = page, series = next(page)) }
        }
    }

    /** Un doute après coup : la série d'avant revient, avec ses avis. */
    fun goBack() {
        val (page, series) = ui.value.previous ?: return
        stop()
        ui.update { it.copy(page = page, series = series, previous = null) }
    }

    private fun seriesOf(sounds: List<BenchSound>) = sounds.take(Series.SIZE).takeIf { it.isNotEmpty() }?.let(::Series)

    // ---- Un seul son ----

    fun play(sound: BenchSound) {
        stop()
        playNow(sound)
    }

    private fun playNow(sound: BenchSound) {
        ui.update { now -> now.copy(playedId = sound.id, series = now.series?.let { if (sound in it.sounds) it.copy(heard = it.heard + sound.id) else it }) }
        sound.noise?.let(voice::play) ?: voice.say(sound.spoken)
    }

    fun stop() {
        chain?.cancel()
        chain = null
        ui.update { now ->
            // Le son qu'on coupe n'a pas été entendu : l'enchaînement reprendra par lui.
            val cut = now.playedId.takeIf { now.running && voice.speaking.value }
            now.copy(running = false, series = now.series?.let { if (cut == null) it else it.copy(heard = it.heard - cut) })
        }
        voice.stop()
    }

    /** Le même avis une seconde fois le retire. */
    fun setVerdict(sound: BenchSound, verdict: Verdict) {
        // La liste des mauvais, ouverte d'elle-même, reste là : juger ne fait pas changer de page sous le doigt.
        if (state.value.showsBad) ui.update { it.copy(page = LabPage.SEARCH, filter = ReviewFilter.BAD) }
        change(sound) {
            val chosen = if (it.verdict == verdict) Verdict.UNRATED else verdict
            it.copy(verdict = chosen, flaws = if (chosen == Verdict.BAD) it.flaws else emptySet())
        }
    }

    fun toggleFlaw(sound: BenchSound, flaw: Flaw) = change(sound) { it.copy(flaws = if (flaw in it.flaws) it.flaws - flaw else it.flaws + flaw) }

    fun setComment(sound: BenchSound, comment: String) = change(sound) { it.copy(comment = comment) }

    private fun change(sound: BenchSound, change: (ItemReview) -> ItemReview) {
        viewModelScope.launch { store.update { all -> all + changed(all, sound, change) } }
    }

    /** Un même son, un même avis : il va à tout ce que cet enregistrement sert à dire. Un son refait se juge à neuf. */
    private fun changed(all: Map<String, ItemReview>, sound: BenchSound, change: (ItemReview) -> ItemReview): List<Pair<String, ItemReview>> {
        val known = sound.items.mapNotNull { all[it.id] }.filterNot(sound::isNewerThan)
        val review = change(known.firstOrNull { it.verdict == Verdict.BAD } ?: known.firstOrNull() ?: ItemReview()).copy(sound = sound.print)
        return sound.items.map { it.id to review }
    }

    fun clearAllReviews() {
        stop()
        viewModelScope.launch {
            store.update { emptyMap() }
            ui.value = LocalUiState()
        }
    }

    fun buildReport(deviceInfo: String): String = VoiceReport.formatMarkdown(
        sounds = state.value.sounds,
        reviews = state.value.reviews,
        engineInfo = voice.engineInfo.value,
        speechRate = speechRate.value,
        deviceInfo = deviceInfo,
        appVersion = BuildConfig.VERSION_NAME,
    )

    override fun onCleared() {
        stop()
        super.onCleared()
    }

    private companion object {
        /** Avant chaque son : le temps de toucher celui qu'on vient d'entendre. */
        const val BREATH_MS = 400L
    }
}

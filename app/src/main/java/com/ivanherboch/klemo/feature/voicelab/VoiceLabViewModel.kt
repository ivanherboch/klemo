package com.ivanherboch.klemo.feature.voicelab

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.ReviewCounts
import com.ivanherboch.klemo.voice.SampleVoice
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceItem
import com.ivanherboch.klemo.voice.VoiceReport
import com.ivanherboch.klemo.voice.VoiceReviewStore
import com.ivanherboch.klemo.voice.VoiceSample
import com.ivanherboch.klemo.voice.VoiceSamples
import com.ivanherboch.klemo.voice.VoiceSource
import com.ivanherboch.klemo.voice.preferredVoice
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Filtre par état d'évaluation dans le banc d'écoute. */
enum class ReviewFilter(val label: String) {
    ALL("Tous"),
    UNRATED("À écouter"),
    GOOD("Bons"),
    BAD("Mauvais"),

    /** Mots dont plusieurs prononciations sont proposées ([VoiceItem.variants]). */
    COMPARE("À comparer"),
}

/** Les deux pages du banc d'écoute : choisir une voix, ou corriger celle des jeux. */
enum class LabPage(val label: String) {
    VOICES("Nouvelles voix"),
    CATALOG("Voix actuelle"),
}

/** État immuable exposé à l'écran développeur d'écoute voix. */
@Immutable
data class VoiceLabState(
    val page: LabPage = LabPage.CATALOG,
    val selectedCategory: VoiceCategory? = null,
    val selectedFilter: ReviewFilter = ReviewFilter.ALL,
    val allItems: List<VoiceItem> = VoiceCatalog.all,
    val reviews: Map<String, ItemReview> = emptyMap(),
    val engineInfo: VoiceEngineInfo = VoiceEngineInfo(),
    val speaking: Boolean = false,
    val activeItemId: String? = null,
    val lastSource: VoiceSource = VoiceSource.NONE,
    val speechRate: Float = Voice.DEFAULT_SPEECH_RATE,
    val autoPlayRunning: Boolean = false,
    val editingItemId: String? = null,
    /** Voix dont les phrases s'enchaînent en ce moment. */
    val listening: SampleVoice? = null,
) {
    val preferred: SampleVoice? get() = reviews.preferredVoice()

    val visibleItems: List<VoiceItem>
        get() = allItems.filter { item ->
            val catOk = selectedCategory == null || item.category == selectedCategory
            val verdict = reviews[item.id]?.verdict ?: Verdict.UNRATED
            val filterOk = when (selectedFilter) {
                ReviewFilter.ALL -> true
                ReviewFilter.UNRATED -> verdict == Verdict.UNRATED
                ReviewFilter.GOOD -> verdict == Verdict.GOOD
                ReviewFilter.BAD -> verdict == Verdict.BAD
                ReviewFilter.COMPARE -> item.variants.isNotEmpty()
            }
            catOk && filterOk
        }

    val globalCounts: ReviewCounts
        get() = VoiceReport.counts(allItems, reviews)
}

private data class LocalUiState(
    val page: LabPage = LabPage.VOICES,
    val selectedCategory: VoiceCategory? = null,
    val selectedFilter: ReviewFilter = ReviewFilter.ALL,
    val autoPlayRunning: Boolean = false,
    val editingItemId: String? = null,
    val listening: SampleVoice? = null,
)

/**
 * ViewModel du banc d'écoute voix.
 * Reçoit uniquement les interfaces [Voice] et [VoiceReviewStore] (testable avec des faux).
 */
class VoiceLabViewModel(
    private val voice: Voice,
    private val store: VoiceReviewStore,
    private val items: List<VoiceItem> = VoiceCatalog.all,
) : ViewModel() {
    private val ui = MutableStateFlow(LocalUiState())
    private var playAllJob: Job? = null

    val state: StateFlow<VoiceLabState> = combine(
        ui,
        store.reviews,
        voice.engineInfo,
        combine(voice.speaking, voice.activeItemId, voice.lastSource, store.speechRate) { sp, act, src, rate ->
            PlaybackSnapshot(sp, act, src, rate)
        },
    ) { local, reviews, info, pb ->
        VoiceLabState(
            page = local.page,
            selectedCategory = local.selectedCategory,
            selectedFilter = local.selectedFilter,
            allItems = items,
            reviews = reviews,
            engineInfo = info,
            speaking = pb.speaking,
            activeItemId = pb.activeItemId,
            lastSource = pb.lastSource,
            speechRate = pb.speechRate,
            autoPlayRunning = local.autoPlayRunning,
            editingItemId = local.editingItemId,
            listening = local.listening,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoiceLabState(page = LabPage.VOICES, allItems = items))

    init {
        voice.prepare()
        viewModelScope.launch {
            store.speechRate.collect { rate ->
                voice.setSpeechRate(rate)
            }
        }
    }

    fun refreshVoiceStatus() {
        voice.refreshStatus()
    }

    fun setPage(page: LabPage) {
        stop()
        ui.update { it.copy(page = page) }
    }

    fun setCategory(category: VoiceCategory?) {
        stop()
        ui.update { it.copy(selectedCategory = category) }
    }

    fun setFilter(filter: ReviewFilter) {
        stop()
        ui.update { it.copy(selectedFilter = filter) }
    }

    fun toggleEdit(itemId: String) {
        ui.update { it.copy(editingItemId = if (it.editingItemId == itemId) null else itemId) }
    }

    fun play(item: VoiceItem, mode: PlaybackMode = PlaybackMode.AUTO, spokenOverride: String? = null) {
        cancelAutoPlay()
        playNow(item, mode, spokenOverride)
        updateReview(item.id) { it.copy(lastMode = mode) }
    }

    /** Lit avec la correction demandée, sinon celle déjà enregistrée, sinon le texte du catalogue. */
    private fun playNow(item: VoiceItem, mode: PlaybackMode, spokenOverride: String? = null) {
        val spoken = spokenOverride ?: store.reviews.value[item.id]?.customSpoken ?: item.spoken
        voice.setSpeechRate(store.speechRate.value)
        voice.play(item, mode, spoken)
    }

    fun startPlayAll() {
        if (ui.value.autoPlayRunning) {
            stop()
            return
        }
        val queue = state.value.visibleItems
        if (queue.isEmpty()) return
        playInTurn(queue, { it.copy(autoPlayRunning = true) }) { playNow(it, PlaybackMode.TTS_PLAIN) }
    }

    /** Lit [queue] sans s'arrêter ; [mark] dit à l'écran ce qui s'enchaîne. */
    private fun <T> playInTurn(queue: List<T>, mark: (LocalUiState) -> LocalUiState, playOne: (T) -> Unit) {
        cancelAutoPlay()
        ui.update(mark)
        playAllJob = viewModelScope.launch {
            for (item in queue) {
                playOne(item)
                voice.awaitIdle()
                delay(450)
            }
            ui.update { it.copy(autoPlayRunning = false, listening = null) }
        }
    }

    /** Fait dire [sample] par [by], pour comparer deux voix sur les mêmes mots. */
    fun compare(sample: VoiceSample, by: SampleVoice) {
        cancelAutoPlay()
        say(sample, by)
    }

    private fun say(sample: VoiceSample, by: SampleVoice) {
        val item = sample.saidBy(by)
        voice.setSpeechRate(store.speechRate.value)
        voice.play(item, if (item.clipKey == null) PlaybackMode.TTS_PLAIN else PlaybackMode.CLIP_ONLY)
    }

    /** Enchaîne les phrases de Léo dites par [by] ; un second appui l'arrête. */
    fun listenTo(by: SampleVoice) {
        if (ui.value.listening == by) stop() else playInTurn(VoiceSamples.phrases, { it.copy(listening = by) }) { say(it, by) }
    }

    /** Une seule voix préférée à la fois ; un second appui la retire. */
    fun prefer(chosen: SampleVoice) {
        viewModelScope.launch {
            for (other in SampleVoice.entries - chosen) {
                if (other.id in store.reviews.value) store.updateReview(other.id) { it.copy(verdict = Verdict.UNRATED) }
            }
            store.updateReview(chosen.id) { it.copy(verdict = if (it.verdict == Verdict.GOOD) Verdict.UNRATED else Verdict.GOOD) }
        }
    }

    fun stop() {
        cancelAutoPlay()
        voice.stop()
    }

    private fun cancelAutoPlay() {
        playAllJob?.cancel()
        playAllJob = null
        ui.update { it.copy(autoPlayRunning = false, listening = null) }
    }

    fun setVerdict(itemId: String, verdict: Verdict) {
        // Re-appuyer sur le même verdict le retire (retour à « À écouter »).
        updateReview(itemId) { it.copy(verdict = if (it.verdict == verdict) Verdict.UNRATED else verdict) }
    }

    fun updateSpoken(itemId: String, newSpoken: String) {
        val item = items.firstOrNull { it.id == itemId } ?: return
        val cleaned = newSpoken.trim()
        val stored = if (cleaned.isEmpty() || cleaned == item.spoken) null else cleaned
        updateReview(itemId) { it.copy(customSpoken = stored) }
    }

    fun updateComment(itemId: String, comment: String) {
        updateReview(itemId) { it.copy(comment = comment) }
    }

    private fun updateReview(itemId: String, change: (ItemReview) -> ItemReview) {
        viewModelScope.launch { store.updateReview(itemId, change) }
    }

    fun setSpeechRate(rate: Float) {
        voice.setSpeechRate(rate)
        viewModelScope.launch { store.setSpeechRate(rate) }
    }

    fun clearAllReviews() {
        stop()
        viewModelScope.launch {
            store.clearAll()
            ui.update { it.copy(editingItemId = null) }
        }
    }

    fun buildReport(deviceInfo: String): String = VoiceReport.formatMarkdown(
        items = items,
        reviews = store.reviews.value,
        engineInfo = voice.engineInfo.value,
        speechRate = store.speechRate.value,
        deviceInfo = deviceInfo,
        appVersion = BuildConfig.VERSION_NAME,
    )

    override fun onCleared() {
        cancelAutoPlay()
        voice.stop()
        super.onCleared()
    }
}

private data class PlaybackSnapshot(
    val speaking: Boolean,
    val activeItemId: String?,
    val lastSource: VoiceSource,
    val speechRate: Float,
)

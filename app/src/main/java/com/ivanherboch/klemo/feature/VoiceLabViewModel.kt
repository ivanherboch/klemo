package com.ivanherboch.klemo.feature

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.ReviewCounts
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceItem
import com.ivanherboch.klemo.voice.VoiceReport
import com.ivanherboch.klemo.voice.VoiceReviewStore
import com.ivanherboch.klemo.voice.VoiceSource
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
}

/** État immuable exposé à l'écran développeur d'écoute voix. */
@Immutable
data class VoiceLabState(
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
) {
    val visibleItems: List<VoiceItem>
        get() = allItems.filter { item ->
            val catOk = selectedCategory == null || item.category == selectedCategory
            val verdict = reviews[item.id]?.verdict ?: Verdict.UNRATED
            val filterOk = when (selectedFilter) {
                ReviewFilter.ALL -> true
                ReviewFilter.UNRATED -> verdict == Verdict.UNRATED
                ReviewFilter.GOOD -> verdict == Verdict.GOOD
                ReviewFilter.BAD -> verdict == Verdict.BAD
            }
            catOk && filterOk
        }

    val globalCounts: ReviewCounts
        get() = VoiceReport.counts(allItems, reviews)

    fun categoryCounts(category: VoiceCategory): ReviewCounts =
        VoiceReport.counts(allItems.filter { it.category == category }, reviews)
}

private data class LocalUiState(
    val selectedCategory: VoiceCategory? = null,
    val selectedFilter: ReviewFilter = ReviewFilter.ALL,
    val autoPlayRunning: Boolean = false,
    val editingItemId: String? = null,
)

/**
 * ViewModel du banc d'écoute voix (étape 1).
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
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoiceLabState(allItems = items))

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
        val effectiveSpoken = spokenOverride ?: store.reviews.value[item.id]?.customSpoken ?: item.spoken
        voice.setSpeechRate(store.speechRate.value)
        voice.play(item, mode, effectiveSpoken)
        viewModelScope.launch {
            val existing = store.reviews.value[item.id] ?: ItemReview()
            store.saveReview(item.id, existing.copy(lastMode = mode))
        }
    }

    fun startPlayAll() {
        if (ui.value.autoPlayRunning) {
            stop()
            return
        }
        val queue = state.value.visibleItems
        if (queue.isEmpty()) return
        cancelAutoPlay()
        ui.update { it.copy(autoPlayRunning = true) }
        playAllJob = viewModelScope.launch {
            try {
                for (item in queue) {
                    val existing = store.reviews.value[item.id]
                    val mode = if (item.clipKey != null) PlaybackMode.CLIP_ONLY else PlaybackMode.TTS_PLAIN
                    val spoken = existing?.customSpoken ?: item.spoken
                    voice.setSpeechRate(store.speechRate.value)
                    voice.play(item, mode, spoken)
                    voice.awaitIdle()
                    delay(450)
                }
            } finally {
                ui.update { it.copy(autoPlayRunning = false) }
            }
        }
    }

    fun stop() {
        cancelAutoPlay()
        voice.stop()
    }

    private fun cancelAutoPlay() {
        playAllJob?.cancel()
        playAllJob = null
        ui.update { it.copy(autoPlayRunning = false) }
    }

    fun setVerdict(itemId: String, verdict: Verdict) {
        viewModelScope.launch {
            val existing = store.reviews.value[itemId] ?: ItemReview()
            // Re-appuyer sur le même verdict le retire (retour à « À écouter »).
            val next = if (existing.verdict == verdict) Verdict.UNRATED else verdict
            store.saveReview(itemId, existing.copy(verdict = next))
        }
    }

    fun updateSpoken(itemId: String, newSpoken: String) {
        val item = items.firstOrNull { it.id == itemId } ?: return
        val cleaned = newSpoken.trim()
        val stored = if (cleaned.isEmpty() || cleaned == item.spoken) null else cleaned
        viewModelScope.launch {
            val existing = store.reviews.value[itemId] ?: ItemReview()
            store.saveReview(itemId, existing.copy(customSpoken = stored))
        }
    }

    fun updateComment(itemId: String, comment: String) {
        viewModelScope.launch {
            val existing = store.reviews.value[itemId] ?: ItemReview()
            store.saveReview(itemId, existing.copy(comment = comment))
        }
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

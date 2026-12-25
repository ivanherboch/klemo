package com.ivanherboch.klemo

import com.ivanherboch.klemo.feature.voicelab.ReviewFilter
import com.ivanherboch.klemo.feature.voicelab.VoiceLabViewModel
import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceItem
import com.ivanherboch.klemo.voice.VoiceReviewStore
import com.ivanherboch.klemo.voice.VoiceSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeVoice : Voice {
    private val _engineInfo = MutableStateFlow(VoiceEngineInfo())
    override val engineInfo: StateFlow<VoiceEngineInfo> = _engineInfo.asStateFlow()
    private val _speaking = MutableStateFlow(false)
    override val speaking: StateFlow<Boolean> = _speaking.asStateFlow()
    private val _activeItemId = MutableStateFlow<String?>(null)
    override val activeItemId: StateFlow<String?> = _activeItemId.asStateFlow()
    private val _lastSource = MutableStateFlow(VoiceSource.NONE)
    override val lastSource: StateFlow<VoiceSource> = _lastSource.asStateFlow()
    private val _speechRate = MutableStateFlow(Voice.DEFAULT_SPEECH_RATE)
    override val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    val played = mutableListOf<VoiceItem>()
    var stoppedCount = 0

    override fun prepare() = Unit
    override fun refreshStatus() = Unit
    override fun setSpeechRate(rate: Float) {
        _speechRate.value = rate
    }

    override fun play(item: VoiceItem, mode: PlaybackMode) {
        played.add(item)
        _activeItemId.value = item.id
        _lastSource.value = VoiceSource.RECORDED
        _speaking.value = false
    }

    override fun stop() {
        stoppedCount++
        _speaking.value = false
        _activeItemId.value = null
    }
}

internal class FakeReviewStore : VoiceReviewStore {
    private val _reviews = MutableStateFlow<Map<String, ItemReview>>(emptyMap())
    override val reviews: StateFlow<Map<String, ItemReview>> = _reviews.asStateFlow()
    private val _speechRate = MutableStateFlow(Voice.DEFAULT_SPEECH_RATE)
    override val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    /** Comme le vrai rangement, qui écrit en arrière-plan : ce qui vient d'être enregistré ne se relit pas tout de suite. */
    private var saved = emptyMap<String, ItemReview>()

    override suspend fun updateReview(id: String, change: (ItemReview) -> ItemReview) {
        saved = saved + (id to change(saved[id] ?: ItemReview()))
        yield()
        _reviews.value = saved
    }

    override suspend fun setSpeechRate(rate: Float) {
        _speechRate.value = rate
    }

    override suspend fun clearAll() {
        saved = emptyMap()
        _reviews.value = emptyMap()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceLabViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun verdictToggleWorks() = runTest {
        val voice = FakeVoice()
        val store = FakeReviewStore()
        val vm = VoiceLabViewModel(voice, store)
        val collector = backgroundScope.launch { vm.state.collect() }

        val sonA = VoiceCatalog.sounds.first()
        vm.play(sonA)
        advanceUntilIdle()
        assertEquals(listOf(sonA), voice.played)

        vm.setVerdict(sonA.id, Verdict.GOOD)
        advanceUntilIdle()
        assertEquals(Verdict.GOOD, vm.state.value.reviews[sonA.id]?.verdict)

        // Ré-appuyer sur le même verdict le retire.
        vm.setVerdict(sonA.id, Verdict.GOOD)
        advanceUntilIdle()
        assertEquals(Verdict.UNRATED, vm.state.value.reviews[sonA.id]?.verdict)

        vm.setVerdict(sonA.id, Verdict.BAD)
        advanceUntilIdle()
        assertEquals(Verdict.BAD, vm.state.value.reviews[sonA.id]?.verdict)
        collector.cancel()
    }

    @Test
    fun commentsFiltersPlayAllAndClear() = runTest {
        val voice = FakeVoice()
        val store = FakeReviewStore()
        val subset = listOf(VoiceCatalog.sounds[0], VoiceCatalog.sounds[1], VoiceCatalog.words[0])
        val vm = VoiceLabViewModel(voice, store, subset)
        val collector = backgroundScope.launch { vm.state.collect() }

        vm.setSpeechRate(0.70f)
        vm.updateComment("mot_klemo", "accent à vérifier")
        advanceUntilIdle()

        assertEquals(0.70f, voice.speechRate.value, 0.001f)
        assertEquals("accent à vérifier", vm.state.value.reviews["mot_klemo"]?.comment)

        // Filtrer par catégorie.
        vm.setCategory(VoiceCategory.SOUND)
        advanceUntilIdle()
        assertEquals(2, vm.state.value.visibleItems.size)

        // Lecture séquentielle de la liste filtrée.
        vm.startPlayAll()
        advanceTimeBy(1_500)
        advanceUntilIdle()
        assertEquals(subset.take(2), voice.played)
        assertFalse(vm.state.value.autoPlayRunning)

        // Filtre par verdict.
        vm.setVerdict("lettre_a", Verdict.BAD)
        vm.setFilter(ReviewFilter.BAD)
        advanceUntilIdle()
        assertEquals(listOf("lettre_a"), vm.state.value.visibleItems.map { it.id })

        // Réinitialisation complète.
        vm.clearAllReviews()
        advanceUntilIdle()
        assertTrue(vm.state.value.reviews.isEmpty())
        collector.cancel()
    }
}

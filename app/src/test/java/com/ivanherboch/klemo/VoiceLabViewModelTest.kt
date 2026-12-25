package com.ivanherboch.klemo

import com.ivanherboch.klemo.feature.voicelab.LabPage
import com.ivanherboch.klemo.feature.voicelab.ReviewFilter
import com.ivanherboch.klemo.feature.voicelab.VoiceLabState
import com.ivanherboch.klemo.feature.voicelab.VoiceLabViewModel
import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.SampleVoice
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceItem
import com.ivanherboch.klemo.voice.VoiceReviewStore
import com.ivanherboch.klemo.voice.VoiceSamples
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeVoice : Voice {
    private val _engineInfo = MutableStateFlow(VoiceEngineInfo(offlineFrenchAvailable = true, voiceName = "fr-test"))
    override val engineInfo: StateFlow<VoiceEngineInfo> = _engineInfo.asStateFlow()
    private val _speaking = MutableStateFlow(false)
    override val speaking: StateFlow<Boolean> = _speaking.asStateFlow()
    private val _activeItemId = MutableStateFlow<String?>(null)
    override val activeItemId: StateFlow<String?> = _activeItemId.asStateFlow()
    private val _lastSource = MutableStateFlow(VoiceSource.NONE)
    override val lastSource: StateFlow<VoiceSource> = _lastSource.asStateFlow()
    private val _speechRate = MutableStateFlow(Voice.DEFAULT_SPEECH_RATE)
    override val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    val played = mutableListOf<Triple<String, PlaybackMode, String>>()
    var stoppedCount = 0

    override fun prepare() = Unit
    override fun refreshStatus() = Unit
    override fun setSpeechRate(rate: Float) {
        _speechRate.value = rate
    }

    override fun play(item: VoiceItem, mode: PlaybackMode, spokenOverride: String?) {
        played.add(Triple(item.id, mode, spokenOverride ?: item.spoken))
        _activeItemId.value = item.id
        _lastSource.value = when (mode) {
            PlaybackMode.CLIP_ONLY -> VoiceSource.CLIP
            PlaybackMode.TTS_SSML -> VoiceSource.TTS_SSML
            else -> VoiceSource.TTS_PLAIN
        }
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
    fun playModesAndVerdictToggleWork() = runTest {
        val voice = FakeVoice()
        val store = FakeReviewStore()
        val vm = VoiceLabViewModel(voice, store)
        val collector = backgroundScope.launch { vm.state.collect() }

        val sonA = VoiceCatalog.sounds.first()
        vm.play(sonA, PlaybackMode.CLIP_ONLY)
        vm.play(sonA, PlaybackMode.TTS_PLAIN)
        vm.play(sonA, PlaybackMode.TTS_SSML)
        advanceUntilIdle()

        assertEquals(3, voice.played.size)
        assertEquals(PlaybackMode.CLIP_ONLY, voice.played[0].second)
        assertEquals(PlaybackMode.TTS_PLAIN, voice.played[1].second)
        assertEquals(PlaybackMode.TTS_SSML, voice.played[2].second)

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
    fun spokenEditAndFiltersAndPlayAllAndClear() = runTest {
        val voice = FakeVoice()
        val store = FakeReviewStore()
        val subset = listOf(VoiceCatalog.sounds[0], VoiceCatalog.sounds[1], VoiceCatalog.words[0])
        val vm = VoiceLabViewModel(voice, store, subset)
        val collector = backgroundScope.launch { vm.state.collect() }

        vm.setSpeechRate(0.70f)
        vm.updateSpoken("mot_klemo", "Klémo")
        vm.updateComment("mot_klemo", "accent à vérifier")
        advanceUntilIdle()

        assertEquals(0.70f, voice.speechRate.value, 0.001f)
        assertEquals("Klémo", vm.state.value.reviews["mot_klemo"]?.customSpoken)
        assertEquals("accent à vérifier", vm.state.value.reviews["mot_klemo"]?.comment)

        // Remettre le spoken par défaut efface customSpoken.
        vm.updateSpoken("mot_klemo", VoiceCatalog.words[0].spoken)
        advanceUntilIdle()
        assertNull(vm.state.value.reviews["mot_klemo"]?.customSpoken)

        // Filtrer par catégorie.
        vm.setCategory(VoiceCategory.SOUND)
        advanceUntilIdle()
        assertEquals(2, vm.state.value.visibleItems.size)

        // Lecture séquentielle de la liste filtrée.
        vm.startPlayAll()
        advanceTimeBy(1_500)
        advanceUntilIdle()
        assertEquals(2, voice.played.size)
        assertEquals(PlaybackMode.TTS_PLAIN, voice.played[0].second)
        assertFalse(vm.state.value.autoPlayRunning)

        // Filtre par verdict.
        vm.setVerdict("son_a", Verdict.BAD)
        vm.setFilter(ReviewFilter.BAD)
        advanceUntilIdle()
        assertEquals(listOf("son_a"), vm.state.value.visibleItems.map { it.id })

        // Réinitialisation complète.
        vm.clearAllReviews()
        advanceUntilIdle()
        assertTrue(vm.state.value.reviews.isEmpty())
        collector.cancel()
    }

    @Test
    fun compareFilterGathersTheWordsWithVariantsAndKeepsTheChosenOne() = runTest {
        val voice = FakeVoice()
        val store = FakeReviewStore()
        val vm = VoiceLabViewModel(voice, store)
        backgroundScope.launch { vm.state.collect() }
        vm.setFilter(ReviewFilter.COMPARE)
        advanceUntilIdle()
        assertEquals(setOf("mot_chaise", "mot_fraise", "mot_chemise", "mot_rose", "mot_tante"), vm.state.value.visibleItems.map { it.id }.toSet())

        val chaise = vm.state.value.visibleItems.single { it.id == "mot_chaise" }
        val variant = chaise.variants.first()
        vm.updateSpoken(chaise.id, variant)
        vm.play(chaise, PlaybackMode.TTS_PLAIN, variant)
        advanceUntilIdle()
        assertEquals(Triple(chaise.id, PlaybackMode.TTS_PLAIN, variant), voice.played.last())
        assertEquals(variant, store.reviews.value[chaise.id]?.customSpoken)
        assertTrue(vm.buildReport("test").contains(variant))
    }

    @Test
    fun theProposedVoicesAreComparedOnTheSameWords() = runTest {
        val voice = FakeVoice()
        val vm = VoiceLabViewModel(voice, FakeReviewStore())
        backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()
        assertEquals("On arrive sur les nouvelles voix", LabPage.VOICES, vm.state.value.page)

        val chaise = VoiceSamples.all.single { it.id == "mot_chaise" }
        vm.compare(chaise, SampleVoice.ESTELLE)
        vm.compare(chaise, SampleVoice.CURRENT)
        advanceUntilIdle()
        assertEquals(
            listOf(
                Triple("voix_estelle_mot_chaise", PlaybackMode.CLIP_ONLY, "la chaize"),
                Triple("voix_current_mot_chaise", PlaybackMode.TTS_PLAIN, "la chaize"),
            ),
            voice.played,
        )

        voice.played.clear()
        vm.listenTo(SampleVoice.CLARA)
        assertEquals(SampleVoice.CLARA, vm.awaitState().listening)
        advanceUntilIdle()
        assertEquals(VoiceSamples.phrases.map { "voix_clara_${it.id}" }, voice.played.map { it.first })
        assertNull("La présentation est finie", vm.state.value.listening)

        voice.played.clear()
        vm.listenTo(SampleVoice.ALICE)
        vm.awaitState()
        vm.listenTo(SampleVoice.ALICE)
        advanceUntilIdle()
        assertTrue("Un second appui arrête la voix", voice.played.size <= 1)
        assertNull(vm.state.value.listening)
    }

    /** Laisse l'écran se mettre à jour sans avancer jusqu'à la phrase suivante. */
    private fun VoiceLabViewModel.awaitState(): VoiceLabState {
        dispatcher.scheduler.runCurrent()
        return state.value
    }

    @Test
    fun onlyOneVoiceIsPreferredAndTheReportSaysWhich() = runTest {
        val store = FakeReviewStore()
        val vm = VoiceLabViewModel(FakeVoice(), store)
        backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()
        assertNull(vm.state.value.preferred)
        assertFalse(vm.buildReport("test").contains("Voix préférée"))

        vm.prefer(SampleVoice.CLARA)
        advanceUntilIdle()
        vm.prefer(SampleVoice.ESTELLE)
        advanceUntilIdle()
        assertEquals(SampleVoice.ESTELLE, vm.state.value.preferred)
        assertEquals(1, store.reviews.value.values.count { it.verdict == Verdict.GOOD })
        assertTrue(vm.buildReport("test").contains("**Voix préférée** : Estelle"))
        assertEquals("Une voix préférée n'est pas un mot jugé", 0, vm.state.value.globalCounts.rated)

        vm.prefer(SampleVoice.ESTELLE)
        advanceUntilIdle()
        assertNull("Un second appui retire le choix", vm.state.value.preferred)
    }
}

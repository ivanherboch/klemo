package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.feature.voicelab.LabPage
import com.ivanherboch.klemo.feature.voicelab.ReviewFilter
import com.ivanherboch.klemo.feature.voicelab.Series
import com.ivanherboch.klemo.feature.voicelab.VoiceLabViewModel
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.Flaw
import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceItem
import com.ivanherboch.klemo.voice.VoiceReviewStore
import com.ivanherboch.klemo.voice.take
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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

internal class FakeReviewStore(first: Map<String, ItemReview> = emptyMap()) : VoiceReviewStore {
    private val _reviews = MutableStateFlow(first)
    override val reviews: StateFlow<Map<String, ItemReview>> = _reviews.asStateFlow()

    /** Comme le vrai rangement, qui écrit en arrière-plan : ce qui vient d'être enregistré ne se relit pas tout de suite. */
    private var written = first

    override suspend fun update(change: (Map<String, ItemReview>) -> Map<String, ItemReview>) {
        written = change(written).filterValues { !it.isEmpty }
        yield()
        _reviews.value = written
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceLabViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val voice = FakeVoice()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.bench(
        store: FakeReviewStore = FakeReviewStore(),
        doubtful: List<String> = emptyList(),
        items: List<VoiceItem> = VoiceCatalog.all - VoiceCatalog.noises.toSet(),
    ): VoiceLabViewModel {
        voice.prints = { RecordedVoice.recordings.print(it) }
        val vm = VoiceLabViewModel(voice, store, FakeSettings(), { doubtful }, items, work = dispatcher)
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()
        return vm
    }

    private val VoiceLabViewModel.series get() = state.value.series!!
    private fun VoiceLabViewModel.verdicts() = series.sounds.map { state.value.reviewOf(it).verdict }

    /** Aucune machine n'a jugé les bruits : ils passent avant les sons douteux, et c'est le bruit qu'on entend, pas son nom. */
    @Test
    fun theNoisesComeFirst() = runTest {
        val vm = bench(doubtful = listOf("poids"), items = VoiceCatalog.all)
        assertEquals(LabPage.FIRST, vm.state.value.page)
        assertEquals(VoiceCatalog.noises.take(Series.SIZE), vm.series.sounds.map { it.items.single() })
        assertEquals("poids", vm.state.value.left(LabPage.FIRST).last().spoken)
        vm.play(vm.series.sounds.first())
        assertEquals(listOf("♪ DRUM"), voice.heard)
    }

    /** Le cœur du banc : un appui pour lancer, un par son mauvais, un pour dire que le reste est bon. */
    @Test
    fun aSeriesTakesTwoTapsPlusOnePerBadSound() = runTest {
        val vm = bench()
        vm.setPage(LabPage.SYLLABLES)
        advanceUntilIdle()
        val first = vm.series.sounds
        assertEquals(Series.SIZE, first.size)

        vm.startOrPause()
        advanceUntilIdle()
        assertEquals(first.map { it.spoken }, voice.heard)
        assertTrue(vm.series.finished)
        assertFalse(vm.state.value.running)

        vm.touch(first[4])
        advanceUntilIdle()
        assertEquals("On le réentend en le marquant", first[4].spoken, voice.heard.last())
        voice.heard.clear()
        vm.validate()
        advanceUntilIdle()
        val reviews = vm.state.value.reviews
        assertEquals(Verdict.BAD, reviews[first[4].id]?.verdict)
        (first - first[4]).forEach { assertEquals(Verdict.GOOD, reviews[it.id]?.verdict) }
        assertEquals("La suite démarre toute seule", vm.series.sounds.map { it.spoken }, voice.heard)
        assertTrue(vm.series.sounds.none { it in first })
    }

    /** Pendant l'enchaînement, un appui juge sans rien couper ; un son pas encore entendu ne se juge pas. */
    @Test
    fun aTapDuringTheSeriesDoesNotInterruptIt() = runTest {
        voice.holdsSpeech = true
        val vm = bench()
        vm.startOrPause()
        advanceTimeBy(1_000)
        val (first, second) = vm.series.sounds
        assertEquals(listOf(first.spoken), voice.heard)
        vm.touch(second)
        vm.touch(first)
        advanceTimeBy(1_000)
        assertEquals(listOf(first.spoken), voice.heard)
        assertEquals(listOf(Verdict.BAD, Verdict.UNRATED), vm.verdicts().take(2))
        assertTrue(vm.state.value.running)

        voice.speakingState.value = false
        advanceTimeBy(1_000)
        assertEquals(listOf(first.spoken, second.spoken), voice.heard)
        vm.stop()
        advanceUntilIdle()
    }

    /** Une pause coupe le son en cours : il se redira. Rien n'est validé tant que tout n'est pas entendu. */
    @Test
    fun aPauseResumesWithTheSoundItCut() = runTest {
        voice.holdsSpeech = true
        val vm = bench()
        vm.startOrPause()
        advanceTimeBy(1_000)
        voice.speakingState.value = false
        advanceTimeBy(1_000)
        val (first, second) = vm.series.sounds
        vm.startOrPause()
        voice.speakingState.value = false
        advanceUntilIdle()
        assertEquals(setOf(first.id), vm.series.heard)
        vm.validate()
        advanceUntilIdle()
        assertTrue(vm.state.value.reviews.isEmpty())

        voice.holdsSpeech = false
        voice.heard.clear()
        vm.startOrPause()
        advanceUntilIdle()
        assertEquals(second.spoken, voice.heard.first())
        assertEquals(Series.SIZE - 1, voice.heard.size)
        assertTrue(vm.series.finished)
    }

    /** Son coupé : la série ne démarre pas, sinon tout passerait pour bon sans être entendu. */
    @Test
    fun nothingPlaysWhileTheVolumeIsZero() = runTest {
        val vm = bench()
        voice.engineInfo.value = VoiceEngineInfo(mediaVolumeZero = true)
        vm.startOrPause()
        vm.replaySeries()
        advanceUntilIdle()
        assertTrue(voice.heard.isEmpty())
        assertFalse(vm.state.value.running)
    }

    /** Un regret après avoir validé : la série revient avec ses avis, et se corrige. */
    @Test
    fun thePreviousSeriesCanBeCorrected() = runTest {
        val vm = bench()
        vm.setPage(LabPage.WORDS)
        vm.startOrPause()
        advanceUntilIdle()
        val first = vm.series.sounds
        vm.validate()
        advanceUntilIdle()
        assertTrue(vm.state.value.canGoBack)
        vm.goBack()
        advanceUntilIdle()
        assertEquals(first, vm.series.sounds)
        assertTrue(vm.series.finished)
        assertFalse(vm.state.value.canGoBack)
        vm.touch(first[2])
        vm.validate()
        advanceUntilIdle()
        assertEquals(Verdict.BAD, vm.state.value.reviews[first[2].id]?.verdict)
        assertEquals(Series.SIZE - 1, vm.state.value.counts.good)
    }

    /** « so », « sau » et « seau » sont le même enregistrement : un seul avis, rangé pour chacun. */
    @Test
    fun oneReviewServesEveryWritingOfTheSound() = runTest {
        val store = FakeReviewStore()
        val vm = bench(store)
        val seau = vm.state.value.sounds.first { "seau" in it.written() }
        vm.setVerdict(seau, Verdict.GOOD)
        advanceUntilIdle()
        assertTrue(seau.items.size > 1)
        seau.items.forEach { assertEquals(Verdict.GOOD, store.reviews.value[it.id]?.verdict) }
        assertFalse(seau in vm.state.value.left(LabPage.SYLLABLES))
        assertEquals(1, vm.state.value.counts.rated)

        // Le même avis une seconde fois le retire.
        vm.setVerdict(seau, Verdict.GOOD)
        advanceUntilIdle()
        assertTrue(store.reviews.value.isEmpty())
    }

    /** Un avis d'avant la mise à jour reste ; quand le son est refait, lui seul revient, en premier, avec l'ancien reproche. */
    @Test
    fun aSoundRecordedAgainComesBackFirst() = runTest {
        val store = FakeReviewStore(mapOf("lettre_a" to ItemReview(Verdict.GOOD), "mot_chat" to ItemReview(Verdict.BAD, "trop long")))
        val vm = bench(store, doubtful = listOf("poids"))
        assertEquals(2, vm.state.value.counts.rated)
        assertEquals(listOf("poids"), vm.state.value.left(LabPage.FIRST).map { it.spoken })
        assertTrue("L'empreinte est notée", store.reviews.value.values.all { it.sound != null })

        voice.prints = { text -> if (text == "chat") 1 else RecordedVoice.recordings.print(text) }
        val later = VoiceLabViewModel(voice, store, FakeSettings(), { listOf("poids") }, work = dispatcher)
        backgroundScope.launch { later.state.collect {} }
        advanceUntilIdle()
        val again = later.series.sounds.first()
        assertEquals("chat", again.spoken)
        assertEquals("trop long", later.state.value.outdated[again.id]?.remark)
        assertEquals(1, later.state.value.counts.rated)
        later.setVerdict(again, Verdict.GOOD)
        advanceUntilIdle()
        assertEquals("Un son refait se juge à neuf", ItemReview(Verdict.GOOD, sound = 1), later.state.value.reviews[again.id])
        assertTrue(later.state.value.outdated.isEmpty())
    }

    /** Un bruit refait revient lui aussi, avec l'ancien reproche ; les autres gardent leur avis. */
    @Test
    fun aNoiseMadeAgainComesBackFirst() = runTest {
        val judged = VoiceCatalog.noises.associate { it.id to ItemReview(Verdict.GOOD) } + ("bruit_maracas" to ItemReview(Verdict.BAD, flaws = setOf(Flaw.OTHER_SOUND)))
        val store = FakeReviewStore(judged)
        val vm = bench(store, items = VoiceCatalog.all)
        val again = Noise.entries.filter { it.take != null }
        assertEquals(again, vm.state.value.left(LabPage.FIRST).map { it.noise })
        assertTrue(Noise.MARACAS in again)
        assertEquals("autre son", vm.state.value.outdated["bruit_maracas"]?.remark)
        assertEquals(VoiceCatalog.noises.size - again.size, vm.state.value.counts.rated)

        val maracas = vm.series.sounds.single { it.noise == Noise.MARACAS }
        vm.setVerdict(maracas, Verdict.GOOD)
        advanceUntilIdle()
        assertEquals(ItemReview(Verdict.GOOD, sound = Noise.MARACAS.take), store.reviews.value["bruit_maracas"])
        assertEquals(again - Noise.MARACAS, vm.state.value.left(LabPage.FIRST).map { it.noise })
    }

    /** Fini avec un lot, le suivant s'affiche et attend ; tout jugé, il n'y a plus de série. */
    @Test
    fun theNextPageOpensWhenOneIsDone() = runTest {
        val items = listOf(VoiceCatalog.sounds[0], VoiceCatalog.words[3], VoiceCatalog.words[4])
        val vm = bench(doubtful = listOf(items[1].spoken), items = items)
        assertEquals(LabPage.FIRST, vm.state.value.page)
        vm.startOrPause()
        advanceUntilIdle()
        vm.validate()
        advanceUntilIdle()
        assertEquals(LabPage.SOUNDS, vm.state.value.page)
        assertEquals(1, voice.heard.size)
        repeat(2) {
            vm.startOrPause()
            advanceUntilIdle()
            vm.validate()
            advanceUntilIdle()
        }
        assertEquals(items.size, vm.state.value.counts.good)
        assertNull(vm.state.value.series)
        assertNull(vm.state.value.nextPage)
    }

    /** Tout marquer mauvais dans la première page ne la fait pas changer sous le doigt. */
    @Test
    fun thePageStaysWhileJudging() = runTest {
        val vm = bench(doubtful = listOf("poids", "gneau"))
        vm.startOrPause()
        advanceUntilIdle()
        vm.series.sounds.forEach(vm::touch)
        advanceUntilIdle()
        assertEquals(LabPage.FIRST, vm.state.value.page)
        assertEquals(2, vm.state.value.badInSeries.size)
    }

    @Test
    fun remarksFiltersAndSearch() = runTest {
        val vm = bench()
        val seau = vm.state.value.sounds.first { "seau" in it.written() }
        vm.setVerdict(seau, Verdict.BAD)
        vm.toggleFlaw(seau, Flaw.CUT)
        vm.toggleFlaw(seau, Flaw.HEAVY_END)
        vm.toggleFlaw(seau, Flaw.CUT)
        vm.setComment(seau, "on entend « sou »")
        advanceUntilIdle()
        assertEquals("fin trop marquée, on entend « sou »", vm.state.value.reviewOf(seau).remark)

        vm.setPage(LabPage.SEARCH)
        vm.setFilter(ReviewFilter.BAD)
        advanceUntilIdle()
        assertEquals(listOf(seau), vm.state.value.found)
        vm.setFilter(ReviewFilter.ALL)
        vm.setQuery(" SEAU")
        advanceUntilIdle()
        assertTrue(seau in vm.state.value.found)
        vm.setQuery("FE")
        advanceUntilIdle()
        assertTrue("Sans accent, on trouve « fé »", vm.state.value.found.any { "fé" in it.written() })

        vm.clearAllReviews()
        advanceUntilIdle()
        assertTrue(vm.state.value.reviews.isEmpty())
    }

    /** Quand il ne reste que des mauvais, le banc s'ouvre sur eux ; le dernier réglé, tout est jugé. */
    @Test
    fun onlyBadSoundsLeftOpenTheirList() = runTest {
        val all = VoiceCatalog.all - VoiceCatalog.noises.toSet()
        val vm = bench(FakeReviewStore(all.associate { it.id to ItemReview(if (it.id == "syl_com" || it.id == "mot_chat") Verdict.BAD else Verdict.GOOD) }))
        assertTrue(vm.state.value.showsBad)
        assertEquals(setOf("com", "cha"), vm.state.value.found.map { it.written().first() }.toSet())
        assertEquals(2, vm.state.value.counts.left)

        // Retirer un avis, puis en donner un autre : la liste ne bouge pas.
        val (first, second) = vm.state.value.found
        vm.setVerdict(first, Verdict.BAD)
        advanceUntilIdle()
        assertTrue(vm.state.value.showsBad)
        assertEquals("À écouter, ou mauvais : les deux attendent", 2, vm.state.value.counts.left)
        for (sound in listOf(first, second)) vm.setVerdict(sound, Verdict.GOOD)
        advanceUntilIdle()
        assertTrue(vm.state.value.showsBad)
        assertTrue(vm.state.value.found.isEmpty())
        assertEquals(0, vm.state.value.counts.left)

        vm.leave()
        advanceUntilIdle()
        assertEquals(LabPage.FIRST, vm.state.value.page)
        assertNull(vm.state.value.series)
    }

    /** Le pouce rouge mène aux mauvais depuis n'importe quelle page ; en rouvrant le banc, on repart de ce qui reste à écouter, sauf si une série est entamée. */
    @Test
    fun badSoundsAreOneTapAwayAndReopeningStartsFromWhatIsLeft() = runTest {
        val vm = bench()
        val seau = vm.state.value.sounds.first { "seau" in it.written() }
        vm.setVerdict(seau, Verdict.BAD)
        vm.setPage(LabPage.SEARCH)
        vm.setQuery("ch")
        vm.setPage(LabPage.WORDS)
        vm.showBad()
        advanceUntilIdle()
        assertTrue(vm.state.value.showsBad)
        assertEquals("Le mot cherché avant ne cache rien", listOf(seau), vm.state.value.found)

        vm.leave()
        advanceUntilIdle()
        assertEquals(LabPage.SOUNDS, vm.state.value.page)
        vm.touch(vm.series.sounds.first())
        advanceUntilIdle()
        vm.leave()
        advanceUntilIdle()
        assertEquals(1, vm.series.heard.size)
    }

    /** Avant, « so » et « seau » se jugeaient à part : si l'un a été dit mauvais, le son est mauvais. */
    @Test
    fun oldReviewsOfTheSameSoundAgreeOnTheWorst() = runTest {
        val seau = BenchSound.of(VoiceCatalog.all, RecordedVoice.recordings::print).first { "seau" in it.written() }
        val (a, b) = seau.items
        val vm = bench(FakeReviewStore(mapOf(a.id to ItemReview(Verdict.GOOD), b.id to ItemReview(Verdict.BAD, "bof"))))
        assertEquals("bof", vm.state.value.reviewOf(seau).comment)
        assertEquals(1, vm.state.value.counts.bad)
        assertTrue(VoiceCategory.SYLLABLE in seau)
    }
}

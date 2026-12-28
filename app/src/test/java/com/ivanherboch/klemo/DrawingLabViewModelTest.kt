package com.ivanherboch.klemo

import com.ivanherboch.klemo.feature.bench.ReviewFilter
import com.ivanherboch.klemo.feature.drawinglab.Drawing
import com.ivanherboch.klemo.feature.drawinglab.DrawingLabViewModel
import com.ivanherboch.klemo.feature.drawinglab.DrawingPage
import com.ivanherboch.klemo.feature.drawinglab.SHEET_SIZE
import com.ivanherboch.klemo.feature.drawinglab.drawingReport
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.JudgedBench
import com.ivanherboch.klemo.review.Verdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Le banc des dessins, sans écran : une feuille à la fois, et un seul appui pour tout ce qui va. */
@OptIn(ExperimentalCoroutinesApi::class)
class DrawingLabViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = FakeReviewStore()

    /** Trente mots et cinq objets. */
    private val drawings = List(30) { Drawing("mot_$it", DrawingPage.WORDS, listOf("mot $it"), print = it) } + List(5) { Drawing("objet_$it", DrawingPage.THINGS, listOf("objet $it"), print = 100 + it) }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.bench(drawings: List<Drawing> = this@DrawingLabViewModelTest.drawings, store: FakeReviewStore = this@DrawingLabViewModelTest.store): DrawingLabViewModel {
        val vm = DrawingLabViewModel(store, { drawings }, work = dispatcher)
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()
        return vm
    }

    private val DrawingLabViewModel.now get() = state.value

    @Test
    fun oneTapPerBadDrawingThenOneForTheRest() = runTest {
        val vm = bench()
        val first = vm.now.sheet
        assertEquals(drawings.take(SHEET_SIZE), first)

        vm.touch(first[4])
        advanceUntilIdle()
        assertEquals("La feuille ne bouge pas sous le doigt", first, vm.now.sheet)
        assertEquals("On peut dire aussitôt ce qui ne va pas", first[4], vm.now.pointed)
        vm.toggleFlaw(first[4], Flaw.UGLY)
        vm.touch(first[7])
        advanceUntilIdle()
        assertEquals(2, vm.now.badInSheet)
        vm.touch(first[7])
        advanceUntilIdle()
        assertEquals("Un second appui se ravise", 1, vm.now.badInSheet)
        assertNull(vm.now.pointed)

        vm.validate()
        advanceUntilIdle()
        assertEquals(drawings.subList(12, 24), vm.now.sheet)
        assertEquals(11, vm.now.counts.good)
        assertEquals(ItemReview(Verdict.BAD, flaws = setOf(Flaw.UGLY), print = 4), store.reviews.value["mot_4"])
        assertEquals("Un mauvais reste à refaire", 35 - 11, vm.now.counts.left)
    }

    /** Le bouton est au même endroit d'une feuille à l'autre : un double appui validerait des dessins que personne n'a vus. */
    @Test
    fun aDoubleTapDoesNotJudgeTheNextSheet() = runTest {
        val vm = bench()
        vm.validate()
        runCurrent()
        assertEquals(drawings.subList(12, 24), vm.now.sheet)
        vm.validate()
        advanceUntilIdle()
        assertEquals(12, vm.now.counts.rated)
        vm.validate()
        advanceUntilIdle()
        assertEquals(24, vm.now.counts.rated)
    }

    @Test
    fun aDoubtBringsTheSheetBack() = runTest {
        val vm = bench()
        val first = vm.now.sheet
        assertFalse(vm.now.canGoBack)
        vm.validate()
        advanceUntilIdle()
        vm.goBack()
        advanceUntilIdle()
        assertEquals(first, vm.now.sheet)
        vm.touch(first[0])
        advanceUntilIdle()
        assertEquals(Verdict.BAD, vm.now.reviewOf(first[0]).verdict)
        vm.validate()
        advanceUntilIdle()
        assertEquals("On reprend où on en était", drawings.subList(12, 24), vm.now.sheet)
        assertEquals(1, vm.now.counts.bad)
    }

    /** Une page finie passe à la suivante ; tout fini, il ne reste que les mauvais, ou le bilan. */
    @Test
    fun theWholeBenchToTheEnd() = runTest {
        val vm = bench()
        repeat(3) {
            vm.validate()
            advanceUntilIdle()
        }
        assertEquals(DrawingPage.THINGS, vm.now.page)
        assertEquals(5, vm.now.sheet.size)
        vm.touch(vm.now.sheet[2])
        vm.validate()
        advanceUntilIdle()
        assertTrue(vm.now.sheet.isEmpty())
        assertNull(vm.now.nextPage)
        assertEquals(1, vm.now.counts.left)

        // En revenant, la liste des mauvais s'ouvre d'elle-même, et ne change pas de page quand on juge.
        vm.leave()
        advanceUntilIdle()
        assertTrue(vm.now.showsBad)
        assertEquals(listOf("objet_2"), vm.now.found.map { it.id })
        vm.setVerdict(vm.now.found.single(), Verdict.GOOD)
        advanceUntilIdle()
        assertTrue(vm.now.showsBad)
        assertTrue(vm.now.found.isEmpty())
        assertEquals(0, vm.now.counts.left)
    }

    /** Un dessin refait revient de lui-même, en premier, et son ancien avis ne compte plus. */
    @Test
    fun aRemadeDrawingComesBackFirst() = runTest {
        val vm = bench()
        vm.touch(vm.now.sheet[1])
        vm.validate()
        advanceUntilIdle()
        val remade = drawings.map { if (it.id == "mot_1") Drawing(it.id, it.page, it.names, print = 999) else it }
        val later = bench(remade)
        assertEquals("mot_1", later.now.sheet.first().id)
        assertEquals(setOf("mot_1"), later.now.outdated.keys)
        assertEquals("mot_12", later.now.sheet[1].id)
        later.validate()
        advanceUntilIdle()
        assertEquals(ItemReview(Verdict.GOOD, print = 999), store.reviews.value["mot_1"])
        assertTrue(later.now.outdated.isEmpty())
    }

    /** En grand, un reproche suffit à dire qu'il ne va pas ; une remarque sur un bon dessin se garde. */
    @Test
    fun sayingWhatIsWrong() = runTest {
        val vm = bench()
        val (first, second) = vm.now.sheet
        vm.toggleFlaw(first, Flaw.UNCLEAR)
        vm.setComment(second, "un peu pâle")
        advanceUntilIdle()
        assertEquals(ItemReview(Verdict.BAD, flaws = setOf(Flaw.UNCLEAR), print = 0), store.reviews.value["mot_0"])
        vm.validate()
        advanceUntilIdle()
        assertEquals(ItemReview(Verdict.GOOD, "un peu pâle", print = 1), store.reviews.value["mot_1"])
        val report = drawingReport(JudgedBench(vm.now.drawings, vm.now.reviews))
        assertTrue(report, report.contains("- **Jugés** : 12 dessins sur 35 (11 bons, 1 mauvais)"))
        assertTrue(report, report.contains("- [Mauvais] **mot 0** (`mot_0`) — pas clair"))
        assertTrue(report, report.contains("- [Bon] **mot 1** (`mot_1`) — un peu pâle"))
        assertTrue(report, report.contains("- Mots (10) : mot 2, mot 3"))
        assertTrue(report, report.contains("## Pas encore vus (23)\n- Mots (18) : mot 12"))
    }

    @Test
    fun searchingAndStartingOver() = runTest {
        val vm = bench()
        vm.setQuery("Objet")
        advanceUntilIdle()
        assertEquals(5, vm.now.found.size)
        vm.setVerdict(vm.now.found[3], Verdict.BAD)
        advanceUntilIdle()
        vm.setPage(DrawingPage.WORDS)
        vm.showBad()
        advanceUntilIdle()
        assertEquals("La recherche d'avant ne cache pas un mauvais", listOf("objet_3"), vm.now.found.map { it.id })
        assertEquals(ReviewFilter.BAD, vm.now.filter)
        vm.clearAllReviews()
        advanceUntilIdle()
        assertEquals(0, vm.now.counts.rated)
        assertEquals(DrawingPage.WORDS, vm.now.page)
    }
}

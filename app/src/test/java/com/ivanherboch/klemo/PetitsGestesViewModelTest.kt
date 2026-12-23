package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.feature.home.ChildHomeViewModel
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Séance et accueil face aux gestes réels d'un enfant de 4-5 ans : appuis répétés, hésitations, départs. */
@OptIn(ExperimentalCoroutinesApi::class)
class PetitsGestesViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val voice = S1RecordingVoice()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private val exercises = listOf(
        Exercise.LetterListenChoose("e1", "m", listOf("m", "a", "s")),
        Exercise.LetterListenChoose("e2", "a", listOf("m", "a", "s")),
        Exercise.LetterListenChoose("e3", "s", listOf("m", "a", "s")),
    )

    private fun TestScope.session(): StepSessionViewModel {
        val vm = StepSessionViewModel(S1FakeProfiles(), S1FakeProgress(), S1FakeSettings(), voice)
        backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()
        vm.startSessionForTest(SessionMode.LETTERS, exercises)
        testScheduler.runCurrent()
        return vm
    }

    private fun StepSessionViewModel.sessionNow() = state.value.session!!

    /** Un appui, puis la mise à jour de l'écran. */
    private fun TestScope.tap(vm: StepSessionViewModel, choice: String) {
        vm.onChoiceSelected(choice)
        testScheduler.runCurrent()
    }

    private fun spoken() = voice.plays.map { it.first.spoken }

    @Test
    fun tappingAgainAfterSuccessNeverDelaysTheNextExercise() = runTest {
        val vm = session()
        tap(vm, "m")
        val playsAfterSuccess = voice.plays.size
        // L'enfant ravi tape encore dix fois sur la bonne réponse.
        repeat(10) {
            tap(vm, "m")
        }
        assertEquals("« Bravo » ne doit pas être relancé", playsAfterSuccess, voice.plays.size)
        repeat(20) {
            if (vm.sessionNow().index == 0) {
                testScheduler.advanceTimeBy(300L)
                testScheduler.runCurrent()
                if (vm.sessionNow().index == 0) tap(vm, "m")
            }
        }
        assertEquals(1, vm.sessionNow().index)
        assertEquals("Un seul exercice réussi", 1, vm.sessionNow().progressCount)
    }

    @Test
    fun fingerStillTappingDoesNotAnswerTheNextExercise() = runTest {
        val vm = session()
        tap(vm, "m")
        while (vm.sessionNow().index == 0) {
            testScheduler.advanceTimeBy(50L)
            testScheduler.runCurrent()
        }
        tap(vm, "m")
        assertEquals("L'appui en trop ne compte pas comme une erreur", 0, vm.sessionNow().attemptsOnCurrent)
        testScheduler.advanceTimeBy(StepSessionViewModel.NEW_EXERCISE_LOCK_MS + 50L)
        testScheduler.runCurrent()
        tap(vm, "m")
        assertEquals("Un vrai appui, lui, compte", 1, vm.sessionNow().attemptsOnCurrent)
    }

    @Test
    fun doubleTapOnWrongChoiceCountsAsOneMistake() = runTest {
        val vm = session()
        tap(vm, "a")
        tap(vm, "a")
        testScheduler.advanceTimeBy(200L)
        tap(vm, "a")
        assertEquals(1, vm.sessionNow().attemptsOnCurrent)
        assertEquals(FeedbackKind.TRY_AGAIN, vm.sessionNow().feedback)
    }

    @Test
    fun shownAnswerContinuesWithoutAnyTap() = runTest {
        val vm = session()
        for (wrong in listOf("a", "s", "a")) {
            tap(vm, wrong)
            testScheduler.advanceTimeBy(StepSessionViewModel.MISTAKE_LOCK_MS + 50L)
            testScheduler.runCurrent()
        }
        assertTrue(vm.sessionNow().revealCorrect)
        assertEquals(0, vm.sessionNow().index)
        testScheduler.advanceTimeBy(15_000L)
        testScheduler.runCurrent()
        assertEquals("La séance doit repartir seule", 1, vm.sessionNow().index)
    }

    @Test
    fun remindersStopAfterTwoThenTheScreenMayRest() = runTest {
        val vm = session()
        vm.repeatCurrent()
        testScheduler.advanceTimeBy(1_000L)
        val once = voice.plays.size
        assertFalse(vm.state.value.resting)
        advanceUntilIdle()
        assertTrue("Léo doit relancer la consigne", voice.plays.size > once)
        assertEquals("Deux relances, pas une de plus", once * (1 + StepSessionViewModel.IDLE_REMINDERS), voice.plays.size)
        assertTrue(vm.state.value.resting)

        vm.onChildActivity()
        testScheduler.runCurrent()
        assertFalse("Un doigt sur l'écran réveille la séance", vm.state.value.resting)
    }

    @Test
    fun askingToLeavePausesTheSessionAndStayingResumesIt() = runTest {
        val vm = session()
        tap(vm, "m")
        vm.askLeave()
        testScheduler.advanceTimeBy(60_000L)
        testScheduler.runCurrent()
        assertEquals("Rien ne bouge pendant la question", 0, vm.sessionNow().index)
        assertTrue(spoken().any { "arrêter" in it })
        vm.stayInSession()
        testScheduler.runCurrent()
        assertEquals("La séance reprend à l'exercice suivant", 1, vm.sessionNow().index)
    }

    @Test
    fun returningToTheAppRepeatsTheInstruction() = runTest {
        val vm = session()
        vm.onAppPaused()
        val before = voice.plays.size
        advanceUntilIdle()
        assertEquals("Silence en arrière-plan", before, voice.plays.size)
        vm.onAppResumed()
        testScheduler.advanceTimeBy(1_000L)
        assertTrue("La consigne est redite au retour", voice.plays.size > before)
    }

    @Test
    fun returningDuringTheLeaveQuestionAsksItAgain() = runTest {
        val vm = session()
        vm.askLeave()
        testScheduler.runCurrent()
        vm.onAppPaused()
        val before = voice.plays.size
        vm.onAppResumed()
        testScheduler.advanceTimeBy(1_000L)
        assertTrue("Léo redit la question affichée, pas la consigne", spoken().drop(before).single().contains("arrêter"))
    }

    @Test
    fun homeGreetsOnceAndPointsToTheGreenButton() = runTest {
        val vm = ChildHomeViewModel(S1FakeProfiles(), S1FakeProgress(), S1FakeSettings(), voice)
        backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()
        vm.greet()
        vm.greet()
        advanceUntilIdle()
        assertEquals("Un seul bonjour par ouverture", 1, spoken().count { "Bonjour" in it })
        assertTrue(spoken().single().let { "Lina" in it && "bouton vert" in it })
    }
}

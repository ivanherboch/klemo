package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.home.ChildHomeViewModel
import com.ivanherboch.klemo.feature.lesson.LessonViewModel
import com.ivanherboch.klemo.voice.Again
import com.ivanherboch.klemo.voice.Echo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Toucher dix fois la même chose ne la fait pas bégayer : Léo finit ce qu'il dit, puis montre la suite. */
@OptIn(ExperimentalCoroutinesApi::class)
class RepetitionTest {
    private val dispatcher = StandardTestDispatcher()
    private val voice = S1RecordingVoice()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private fun said() = voice.plays.map { it.first.spoken }

    @Test
    fun echoSaysAThingThreeTimesThenMovesOn() {
        var now = 0L
        val echo = Echo { now }
        echo.said("g")
        assertEquals("pendant qu'il parle, rien ne se coupe", List(5) { Again.HUSH }, List(5) { echo.ask("g", speaking = true) })
        val answers = List(6) {
            now += 1_000L
            echo.ask("g", speaking = false)
        }
        assertEquals(listOf(Again.SAY, Again.SAY, Again.MOVE_ON, Again.HUSH, Again.HUSH, Again.HUSH), answers)
        assertEquals("autre chose se dit tout de suite", Again.SAY, echo.ask("h", speaking = true))
        echo.said("g")
        repeat(5) { echo.ask("g", speaking = false) }
        now += Echo.QUIET_MS
        assertEquals("après un moment sans y toucher, on recommence", Again.SAY, echo.ask("g", speaking = false))
    }

    private fun TestScope.home(): ChildHomeViewModel {
        val vm = ChildHomeViewModel(S1FakeProfiles(), S1FakeProgress(), S1FakeSettings(), voice, clockMs = { testScheduler.currentTime })
        backgroundScope.launch { vm.state.collect {} }
        runCurrent()
        return vm
    }

    private fun TestScope.leoFinishes() = repeat(6) {
        voice.speakingState.value = false
        advanceTimeBy(700L)
        runCurrent()
    }

    @Test
    fun tenTapsOnTheSameLetterDoNotStutter() = runTest(dispatcher) {
        val vm = home()
        voice.holdsSpeech = true
        vm.openAlphabet()
        vm.showLetter(AlphabetContent.byLetter.getValue("g"))
        runCurrent()
        voice.plays.clear()
        repeat(10) {
            vm.speakLetter()
            runCurrent()
        }
        assertEquals("Léo finit d'abord", emptyList<String>(), said())
        leoFinishes()
        voice.plays.clear()
        voice.holdsSpeech = false
        repeat(20) {
            vm.speakLetter()
            advanceTimeBy(1_000L)
            runCurrent()
        }
        val names = said().count { it == AlphabetContent.byLetter.getValue("g").spokenName }
        assertTrue("G dit $names fois : ${said()}", names <= 2)
        assertEquals(1, said().count { it == "Pour une autre lettre, touche la flèche verte !" })
        assertTrue("une main montre la flèche", vm.state.value.pointsNext)
        vm.nextLetter()
        runCurrent()
        assertFalse(vm.state.value.pointsNext)
    }

    /** La flèche verte attend que la lettre soit nommée : dix appuis ne font pas défiler dix lettres. */
    @Test
    fun theGreenArrowWaitsForTheName() = runTest(dispatcher) {
        val vm = home()
        voice.holdsSpeech = true
        vm.openAlphabet()
        runCurrent()
        leoFinishes()
        val first = vm.state.value.alphabetLetter
        assertTrue(vm.state.value.canTurn)
        repeat(10) {
            vm.nextLetter()
            runCurrent()
        }
        val letters = AlphabetContent.letters
        assertEquals(letters[letters.indexOf(first) + 1], vm.state.value.alphabetLetter)
        assertFalse(vm.state.value.canTurn)
        // Le nom suffit : le mot-repère peut encore se dire.
        voice.speakingState.value = false
        advanceTimeBy(700L)
        runCurrent()
        assertTrue(vm.state.value.canTurn)
        vm.nextLetter()
        runCurrent()
        assertEquals(letters[letters.indexOf(first) + 2], vm.state.value.alphabetLetter)
    }

    /** L'écran s'éteint pendant que Léo nomme la lettre ou l'image : au retour, la page se tourne. */
    @Test
    fun aPageLeftUnnamedCanStillTurn() = runTest(dispatcher) {
        val vm = home()
        voice.holdsSpeech = true
        fun leaveAndComeBack() {
            runCurrent()
            assertFalse(vm.state.value.canTurn)
            vm.onAppPaused()
            runCurrent()
            assertTrue(vm.state.value.canTurn)
        }
        vm.openAlphabet()
        leaveAndComeBack()
        val first = vm.state.value.alphabetLetter
        vm.nextLetter()
        runCurrent()
        assertNotEquals(first, vm.state.value.alphabetLetter)
        vm.openRoom(ThemeId.ANIMAUX)
        leaveAndComeBack()
    }

    @Test
    fun thePictureBookIsPacedToo() = runTest(dispatcher) {
        val vm = home()
        voice.holdsSpeech = true
        vm.openRoom(ThemeId.ANIMAUX)
        runCurrent()
        vm.nextWord()
        runCurrent()
        assertEquals("Léo nomme encore le premier", 0, vm.state.value.roomIndex)
        leoFinishes()
        vm.nextWord()
        runCurrent()
        assertEquals(1, vm.state.value.roomIndex)
        leoFinishes()
        voice.plays.clear()
        voice.holdsSpeech = false
        val word = vm.state.value.currentWord!!
        repeat(10) {
            vm.speakWord(word)
            advanceTimeBy(500L)
            runCurrent()
        }
        assertEquals(listOf(word.spokenWithArticle, word.spokenWithArticle, "Pour une autre image, touche la flèche verte !"), said())
    }

    @Test
    fun aLessonPageIsReadBeforeItTurns() = runTest(dispatcher) {
        val vm = LessonViewModel(S1FakeProfiles(), S1FakeSettings(), voice, clockMs = { testScheduler.currentTime })
        backgroundScope.launch { vm.state.collect {} }
        voice.holdsSpeech = true
        vm.open(SessionMode.SYLLABLES, 1)
        runCurrent()
        vm.nextPage()
        runCurrent()
        assertEquals(0, vm.state.value!!.page)
        assertFalse(vm.state.value!!.canTurn)
        repeat(3) { leoFinishes() }
        assertTrue(vm.state.value!!.canTurn)
        vm.nextPage()
        runCurrent()
        assertEquals(1, vm.state.value!!.page)
        vm.close()
    }

    /** Dans un exercice, redemander sans fin la consigne ou la syllabe ne la répète pas sans fin ; tracer ne redit plus la lettre à chaque trait. */
    @Test
    fun exercisesDoNotStutterEither() = runTest(dispatcher) {
        val vm = StepSessionViewModel(S1FakeProfiles(), S1FakeProgress(), S1FakeSettings(), voice, SLATE, clockMs = { testScheduler.currentTime })
        backgroundScope.launch { vm.state.collect {} }
        vm.startSessionForTest(SessionMode.LETTERS, listOf(Exercise.LetterTrace("t", "l")))
        runCurrent()
        repeat(10) {
            vm.playLetterName("l")
            advanceTimeBy(500L)
            runCurrent()
        }
        val name = said().first()
        assertEquals(listOf(name, name, name, "À toi de jouer !"), said())
        vm.closeAll()
    }
}

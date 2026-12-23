package com.ivanherboch.klemo

import kotlinx.coroutines.test.runCurrent
import com.ivanherboch.klemo.feature.home.ChildSpace
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.feature.home.AlphabetPage
import com.ivanherboch.klemo.feature.home.ChildHomeViewModel
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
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

    /** Le profil à peine créé, l'accueil s'affiche et veut dire bonjour : la bienvenue suffit. */
    @Test
    fun aNewChildIsWelcomedOnlyOnce() = runTest {
        val list = S1FakeProfiles().apply { list.value = emptyList() }
        val profiles = object : ProfileRepository by list {
            override suspend fun create(name: String, avatarId: String, nowMs: Long): Long {
                list.list.value = listOf(ChildProfile(1L, name, avatarId, nowMs))
                // La base rend la main un peu après avoir prévenu l'écran.
                delay(50)
                return 1L
            }
        }
        val vm = ChildHomeViewModel(profiles, S1FakeProgress(), S1FakeSettings(), voice)
        backgroundScope.launch {
            vm.state.first { it.profiles.isNotEmpty() }
            vm.greet()
        }
        vm.createFirstProfile("Lina", "avatar_renard", SchoolLevel.MOYENNE)
        advanceUntilIdle()
        assertTrue(spoken().toString(), spoken().single().startsWith("Bienvenue"))
    }

    /** Les parents changent d'enfant : Léo salue le nouveau, et l'abécédaire oublie la lettre du précédent. */
    @Test
    fun anotherChildIsGreetedAndGetsTheirOwnLetter() = runTest {
        val profiles = S1FakeProfiles().apply { list.value += ChildProfile(2L, "Tom", "avatar_ours", 2000L) }
        val settings = S1FakeSettings()
        val vm = home(profiles, settings)
        said(vm::greet)
        said(vm::openAlphabet)
        said(vm::nextLetter)
        said(vm::backInAlphabet)
        settings.setActiveProfileId(2L)
        advanceUntilIdle()
        assertTrue(said(vm::greet).single().startsWith("Bonjour Tom !"))
        assertEquals(emptyList<String>(), said(vm::greet))
        assertEquals("thé", said(vm::openAlphabet)[1])
    }

    private fun TestScope.home(profiles: S1FakeProfiles = S1FakeProfiles(), settings: S1FakeSettings = S1FakeSettings()): ChildHomeViewModel {
        val vm = ChildHomeViewModel(profiles, S1FakeProgress(), settings, voice)
        backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()
        return vm
    }

    /** Ce que Léo dit pendant [action], une fois qu'il a fini de parler. */
    private fun TestScope.said(action: () -> Unit): List<String> {
        val before = voice.plays.size
        action()
        advanceUntilIdle()
        return spoken().drop(before)
    }

    /** « Le prénom est un support privilégié » : l'abécédaire s'ouvre sur l'initiale, puis là où l'enfant s'était arrêté. */
    @Test
    fun alphabetOpensOnTheInitialOfTheFirstName() = runTest {
        val vm = home()
        assertEquals(listOf("Les lettres !", "aile", "comme dans lapin"), said(vm::openAlphabet))
        said(vm::nextLetter)
        said(vm::backInAlphabet)
        assertEquals("aime", said(vm::openAlphabet)[1])
    }

    /** Moyenne section : « nommer les lettres de son prénom ». */
    @Test
    fun touchingTheFirstNameSpellsIt() = runTest {
        val said = home().let { vm -> said(vm::spellName) }
        assertEquals(AlphabetContent.byLetter.let { a -> listOf("l", "i", "n", "a").map { a.getValue(it).spokenName } } + "Lina !", said)
    }

    /** Les jeux du monde partent de l'imagier et y ramènent. */
    @Test
    fun theWorldGameComesBackToTheImagier() = runTest {
        val vm = home()
        said { vm.selectSpace(ChildSpace.HOUSE) }
        said { vm.openDirectMode(SessionMode.DISCOVER) }
        assertEquals(listOf("Te voilà à l'imagier !"), said { vm.closeSession() })
        assertEquals(ChildSpace.HOUSE, vm.state.value.space)
    }

    @Test
    fun alphabetShowsAndSaysOneLetterAtATime() = runTest {
        val vm = home()
        said(vm::openAlphabet)
        assertEquals(listOf("a", "comme dans avion"), said { vm.showLetter(AlphabetContent.byLetter.getValue("a")) })
        assertEquals("a", vm.state.value.alphabetLetter.letter)
        assertEquals(listOf("bé", "comme dans banane"), said(vm::nextLetter))
        assertEquals("b", vm.state.value.alphabetLetter.letter)
        said(vm::prevLetter)
        assertEquals("Avant a, on retrouve z", listOf("zède", "comme dans zèbre"), said(vm::prevLetter))
        assertEquals("Après z, on retrouve a", listOf("a", "comme dans avion"), said(vm::nextLetter))
    }

    @Test
    fun tappingTheArrowQuicklySaysOnlyTheLastLetter() = runTest {
        val vm = home()
        said(vm::openAlphabet)
        said { vm.showLetter(AlphabetContent.byLetter.getValue("a")) }
        voice.speakingState.value = true
        repeat(3) { vm.nextLetter() }
        testScheduler.runCurrent()
        val before = voice.plays.size
        voice.speakingState.value = false
        advanceUntilIdle()
        assertEquals("d", vm.state.value.alphabetLetter.letter)
        assertEquals("Les mots de b et c ne reviennent pas", listOf("comme dans dent"), spoken().drop(before))
    }

    /** Apprendre, jouer, apprendre la suite : quitter un jeu commencé ramène à sa leçon, jamais plus loin d'un coup. */
    @Test
    fun aLessonLeadsToItsGameThenToTheNextLesson() = runTest {
        val vm = home()
        vm.openLessons(SessionMode.SYLLABLES)
        runCurrent()
        assertEquals(SessionMode.SYLLABLES, vm.state.value.openLessons)
        assertEquals("On n'interroge pas avant d'avoir appris", null, vm.state.value.openMode)
        val firstOpening = vm.state.value.sessionNonce

        vm.playLesson(4)
        runCurrent()
        assertEquals(SessionMode.SYLLABLES, vm.state.value.openMode)
        assertEquals(4, vm.state.value.lessonNumber)

        vm.closeSession(finished = false)
        runCurrent()
        assertEquals("Retour à la leçon", SessionMode.SYLLABLES to null, vm.state.value.openLessons to vm.state.value.openMode)
        assertTrue("La leçon s'ouvre de nouveau", vm.state.value.sessionNonce > firstOpening)

        vm.playLesson(4)
        vm.nextLesson()
        runCurrent()
        assertEquals("Leçon suivante", SessionMode.SYLLABLES to null, vm.state.value.openLessons to vm.state.value.openMode)

        vm.playLesson(5)
        vm.closeSession(finished = true)
        runCurrent()
        assertEquals("Fini : retour au grand menu", null to null, vm.state.value.openLessons to vm.state.value.openMode)
        assertEquals(ChildSpace.MENU, vm.state.value.space)
    }

    @Test
    fun alphabetBackGoesToTheLetterThenToTheMenuAndRemembersTheLetter() = runTest {
        val vm = home()
        said(vm::openAlphabet)
        assertEquals(listOf("Choisis une lettre !"), said(vm::showAllLetters))
        assertEquals(AlphabetPage.ALL_LETTERS, vm.state.value.alphabetPage)
        assertEquals(listOf("Choisis une lettre !"), said(vm::repeatInstruction))
        assertEquals(listOf("aime", "comme dans maison"), said { vm.showLetter(AlphabetContent.byLetter.getValue("m")) })
        assertEquals(AlphabetPage.LETTER, vm.state.value.alphabetPage)

        said(vm::traceLetter)
        assertEquals(listOf("Bravo ! Tu as tracé la lettre aime !"), said(vm::praiseTrace))
        said(vm::nextLetter)
        assertEquals("Sur l'ardoise, la flèche reste sur l'ardoise", AlphabetPage.TRACING, vm.state.value.alphabetPage)
        said(vm::backInAlphabet)
        assertEquals(AlphabetPage.LETTER, vm.state.value.alphabetPage)
        assertTrue(vm.state.value.openAlphabet)
        said(vm::backInAlphabet)
        assertFalse(vm.state.value.openAlphabet)

        said(vm::openAlphabet)
        assertEquals("L'abécédaire se rouvre où l'enfant s'était arrêté", "n", vm.state.value.alphabetLetter.letter)
    }

    @Test
    fun repeatInTheAlphabetSaysTheLetterThenWhatToDo() = runTest {
        val vm = home()
        said(vm::openAlphabet)
        val repeated = said(vm::repeatInstruction)
        assertEquals(listOf("aile", "comme dans lapin"), repeated.take(2))
        assertTrue(repeated.last().let { "flèche verte" in it && "crayon orange" in it })
        assertEquals(3, repeated.size)
    }

    @Test
    fun exercisesCallALetterByItsNameLikeTheAlphabet() = runTest {
        val vm = session()
        vm.startSessionForTest(SessionMode.LETTERS, listOf(Exercise.LetterListenChoose("y1", "y", listOf("y", "a", "s"))), step = 6)
        assertEquals(listOf("Touche la lettre", "i grec"), said(vm::repeatCurrent).take(2))
        for (letter in AlphabetContent.letters) {
            val grapheme = Progression.graphemeById[letter.letter] ?: continue
            if (letter.letter != "y") assertEquals("Nom de ${letter.letter}", letter.spokenName, grapheme.spoken)
        }
    }
}

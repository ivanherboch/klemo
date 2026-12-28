package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.LessonKey
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.familiar
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.SkillProgress
import com.ivanherboch.klemo.feature.exercise.Drumming
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.home.ChildHomeViewModel
import com.ivanherboch.klemo.ui.LeoTrick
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

/** Séance et accueil face aux gestes réels d'un enfant de 4-5 ans : appuis répétés, hésitations, départs. */
@OptIn(ExperimentalCoroutinesApi::class)
class PetitsGestesViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val voice = FakeVoice()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private val exercises = listOf(
        Exercise.LetterListenChoose("e1", "m", listOf("m", "a", "s")),
        Exercise.LetterListenChoose("e2", "a", listOf("m", "a", "s")),
        Exercise.LetterListenChoose("e3", "s", listOf("m", "a", "s")),
    )

    private val progress = FakeProgress()

    private fun TestScope.session(exercises: List<Exercise> = this@PetitsGestesViewModelTest.exercises): StepSessionViewModel {
        val vm = StepSessionViewModel(FakeProfiles(), progress, FakeSettings(), voice, SLATE)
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

    private fun spoken() = voice.heard.toList()

    @Test
    fun tappingAgainAfterSuccessNeverDelaysTheNextExercise() = runTest {
        val vm = session()
        tap(vm, "m")
        val playsAfterSuccess = voice.heard.size
        // L'enfant ravi tape encore dix fois sur la bonne réponse.
        repeat(10) {
            tap(vm, "m")
        }
        assertEquals("« Bravo » ne doit pas être relancé", playsAfterSuccess, voice.heard.size)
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

    // ---- Écouter d'abord ----

    /** Léo parle : chaque phrase dure jusqu'à [leoFinishes]. */
    private fun TestScope.leoSpeaks(action: () -> Unit) {
        voice.holdsSpeech = true
        action()
        testScheduler.runCurrent()
    }

    /** Léo va au bout de tout ce qu'il a à dire. */
    private fun TestScope.leoFinishes(vm: StepSessionViewModel) {
        repeat(30) {
            if (!vm.spoken.value.listening) return
            voice.speakingState.value = false
            testScheduler.advanceTimeBy(400L)
            testScheduler.runCurrent()
        }
        error("Léo ne finit jamais de parler")
    }

    @Test
    fun nothingCanBeChosenBeforeTheEndOfTheInstruction() = runTest {
        val vm = session()
        leoSpeaks(vm::repeatCurrent)
        assertTrue(vm.spoken.value.listening)
        tap(vm, "a")
        testScheduler.advanceTimeBy(1_000L)
        tap(vm, "m")
        assertEquals("Ni erreur ni réussite", 0 to FeedbackKind.NONE, vm.sessionNow().attemptsOnCurrent to vm.sessionNow().feedback)

        leoFinishes(vm)
        assertFalse(vm.spoken.value.listening)
        tap(vm, "m")
        assertEquals("Dès que Léo se tait, l'enfant répond", FeedbackKind.CORRECT, vm.sessionNow().feedback)
    }

    /** Vaut aussi pour l'exercice suivant et pour l'aide donnée après une erreur. */
    @Test
    fun everyInstructionAndEveryHintIsHeardToTheEnd() = runTest {
        val vm = session()
        leoSpeaks { vm.onChoiceSelected("a") }
        testScheduler.advanceTimeBy(StepSessionViewModel.MISTAKE_LOCK_MS * 2)
        tap(vm, "s")
        assertEquals("« Essaie encore » n'est pas fini", 1, vm.sessionNow().attemptsOnCurrent)
        leoFinishes(vm)
        tap(vm, "m")
        assertEquals(FeedbackKind.CORRECT, vm.sessionNow().feedback)
        while (vm.sessionNow().index == 0) {
            voice.speakingState.value = false
            testScheduler.advanceTimeBy(100L)
            testScheduler.runCurrent()
        }
        testScheduler.advanceTimeBy(StepSessionViewModel.NEW_EXERCISE_LOCK_MS * 2)
        tap(vm, "a")
        assertEquals("La nouvelle consigne n'est pas finie", FeedbackKind.NONE, vm.sessionNow().feedback)
        leoFinishes(vm)
        tap(vm, "a")
        assertEquals(FeedbackKind.CORRECT, vm.sessionNow().feedback)
    }

    @Test
    fun theDrumWaitsForLeoThenFollowsTheChildsOwnRhythm() = runTest {
        val vm = session(listOf(Exercise.SyllableDrum("d", "pantalon")))
        leoSpeaks(vm::repeatCurrent)
        vm.onNextTap()
        testScheduler.runCurrent()
        assertEquals("Léo montre d'abord", 0, vm.sessionNow().assembledTiles.size)
        leoFinishes(vm)
        vm.onNextTap()
        testScheduler.runCurrent()
        assertTrue("La syllabe frappée se fait entendre", vm.spoken.value.speaking)
        testScheduler.advanceTimeBy(Drumming.BEAT_MS + 1L)
        vm.onNextTap()
        testScheduler.runCurrent()
        assertEquals("Un coup n'attend pas la fin du précédent", 2, vm.sessionNow().assembledTiles.size)
    }

    /** Un coup de tambour après l'autre, tous les [every] ; puis le tambour se tait assez longtemps pour que Léo conclue. */
    private fun TestScope.drums(vm: StepSessionViewModel, beats: Int, every: Long) {
        repeat(beats) {
            vm.onNextTap()
            testScheduler.advanceTimeBy(every)
            testScheduler.runCurrent()
        }
        testScheduler.advanceTimeBy(Drumming.REST_MS - every + 1L)
        testScheduler.runCurrent()
    }

    private fun TestScope.drum(): StepSessionViewModel = session(listOf(Exercise.SyllableDrum("d", "pantalon"), Exercise.SyllableDrum("d2", "chapeau"))).also {
        testScheduler.advanceTimeBy(StepSessionViewModel.NEW_EXERCISE_LOCK_MS + 50L)
        testScheduler.runCurrent()
        voice.heard.clear()
    }

    /** C'est l'enfant qui s'arrête : au dernier coup, rien ne dit encore que c'est gagné. */
    @Test
    fun theDrumIsWonByStoppingInTime() = runTest {
        val vm = drum()
        repeat(3) {
            assertEquals(FeedbackKind.NONE, vm.sessionNow().feedback)
            vm.onNextTap()
            testScheduler.advanceTimeBy(500L)
            testScheduler.runCurrent()
        }
        assertEquals("Il pourrait encore taper", FeedbackKind.NONE, vm.sessionNow().feedback)
        testScheduler.advanceTimeBy(Drumming.REST_MS)
        testScheduler.runCurrent()
        assertEquals(FeedbackKind.CORRECT, vm.sessionNow().feedback)
        testScheduler.advanceTimeBy(500L)
        testScheduler.runCurrent()
        assertEquals(listOf("pan", "ta", "long", "pantalon", "Trois syllabes !"), spoken().take(5))
    }

    /** Un enfant de trois ans cherche ses mots : il finit quand il veut. */
    @Test
    fun theDrumWaitsForASlowChild() = runTest {
        val vm = drum()
        drums(vm, beats = 2, every = 800L)
        assertEquals("Deux coups sur trois : pas d'erreur", listOf(2, 0), vm.sessionNow().run { listOf(assembledTiles.size, attemptsOnCurrent) })
        drums(vm, beats = 1, every = 800L)
        assertEquals(FeedbackKind.CORRECT, vm.sessionNow().feedback)
    }

    /** Taper encore et encore ne fait jamais gagner, quelle que soit la vitesse ; à la troisième fois, Léo frappe le mot lui-même et la séance continue. */
    @Test
    fun tappingOverAndOverNeverWins() = runTest {
        for (every in listOf(60L, 130L, 200L, 300L, 600L)) {
            val vm = drum()
            for (attempt in 1..2) {
                // Il continue pendant que Léo lui parle.
                voice.holdsSpeech = true
                drums(vm, beats = 12, every)
                voice.holdsSpeech = false
                assertEquals("toutes les $every ms, essai $attempt", listOf(attempt, 0), vm.sessionNow().run { listOf(attemptsOnCurrent, assembledTiles.size) })
                assertEquals(FeedbackKind.TRY_AGAIN, vm.sessionNow().feedback)
                leoFinishes(vm)
                testScheduler.advanceTimeBy(StepSessionViewModel.MISTAKE_LOCK_MS)
                testScheduler.runCurrent()
                val said = spoken().takeLast(5)
                assertEquals("Léo refait le mot, puis lui laisse la place : $said", listOf("Écoute bien !", "pan", "ta", "long", "À toi !"), said)
                assertTrue(spoken()[spoken().size - 6] in listOf("Tu as tapé trop de fois.", "Doucement, avec la voix !"))
            }
            voice.holdsSpeech = true
            drums(vm, beats = 12, every)
            voice.holdsSpeech = false
            assertEquals(FeedbackKind.SHOW_ANSWER, vm.sessionNow().feedback)
            leoFinishes(vm)
            repeat(30) {
                testScheduler.advanceTimeBy(500L)
                testScheduler.runCurrent()
            }
            assertEquals("La séance continue", 1, vm.sessionNow().index)
        }
    }

    /** Même le bon nombre de coups, tapés en rafale, ne vaut rien : aucune syllabe ne s'y est entendue. */
    @Test
    fun aBurstIsNotCounting() = runTest {
        val vm = drum()
        // Au bout de 500 ms, trois coups se sont entendus, et trois se sont perdus.
        drums(vm, beats = 6, every = 100L)
        assertEquals(FeedbackKind.TRY_AGAIN, vm.sessionNow().feedback)
        leoFinishes(vm)
        assertEquals(1, spoken().count { it == "Doucement, avec la voix !" })
    }

    /** Quand Léo redit le mot, l'enfant le reprend lui aussi depuis le début. */
    @Test
    fun askingAgainStartsTheWordOver() = runTest {
        val vm = drum()
        drums(vm, beats = 2, every = 600L)
        leoSpeaks(vm::repeatCurrent)
        assertEquals(0, vm.sessionNow().assembledTiles.size)
        voice.holdsSpeech = false
        leoFinishes(vm)
        drums(vm, beats = 3, every = 600L)
        assertEquals(FeedbackKind.CORRECT, vm.sessionNow().feedback)
    }

    /** Le train de la comptine : un doigt pressé n'en saute pas un mot. */
    @Test
    fun theTrainWaitsForEachWord() = runTest {
        val week = listOf("lundi", "mardi", "mercredi")
        val vm = session(listOf(Exercise.Recite("w", Skill.WEEK, week, listOf("L", "M", "M"))))
        testScheduler.advanceTimeBy(StepSessionViewModel.NEW_EXERCISE_LOCK_MS + 50L)
        testScheduler.runCurrent()
        voice.holdsSpeech = true
        repeat(10) {
            vm.onNextTap()
            testScheduler.runCurrent()
        }
        assertEquals("« lundi » n'est pas fini", listOf("lundi"), vm.sessionNow().assembledTiles)
        voice.speakingState.value = false
        testScheduler.runCurrent()
        vm.onNextTap()
        testScheduler.runCurrent()
        assertEquals(listOf("lundi", "mardi"), vm.sessionNow().assembledTiles)
    }

    @Test
    fun touchingLeoWhileHeSpeaksDoesNotStartAllOver() = runTest {
        val vm = session()
        leoSpeaks(vm::repeatCurrent)
        val before = voice.heard.size
        vm.repeatCurrent()
        vm.playWordHint("lama")
        vm.encourageReading()
        testScheduler.runCurrent()
        assertEquals(before, voice.heard.size)
        leoFinishes(vm)
        vm.repeatCurrent()
        testScheduler.runCurrent()
        assertTrue(voice.heard.size > before)
    }

    /** Tablette sans voix : rien n'est dit, rien n'attend. Voix bloquée : la séance se rouvre quand même. */
    @Test
    fun aMissingOrStuckVoiceNeverBlocksTheChild() = runTest {
        val vm = session()
        vm.repeatCurrent()
        testScheduler.advanceTimeBy(500L)
        testScheduler.runCurrent()
        assertFalse(vm.spoken.value.listening)
        leoSpeaks(vm::repeatCurrent)
        voice.holdsSpeech = false
        testScheduler.advanceTimeBy(40_000L)
        testScheduler.runCurrent()
        assertFalse(vm.spoken.value.listening)
        tap(vm, "m")
        assertEquals(FeedbackKind.CORRECT, vm.sessionNow().feedback)
    }

    // ---- Une difficulté qui suit l'enfant ----

    private fun saved(skill: Skill) = progress.skills.value.singleOrNull { it.skillId == skill.id }

    @Test
    fun whatTheChildManagesIsRemembered() = runTest {
        val vm = session()
        tap(vm, "m")
        val playedAt = saved(Skill.LETTER)!!.lastPlayedAt
        val expected = SkillProgress(
            1L, SchoolLevel.CP.id, "letter", difficulty = 1, streak = 1, lastPlayedAt = playedAt, recent = "a", successDays = 1, lastSuccessDay = playedAt / SpacedReview.DAY_MS,
        )
        assertEquals(expected, saved(Skill.LETTER))
        while (vm.sessionNow().index == 0) testScheduler.advanceTimeBy(100L)
        for (wrong in listOf("m", "m", "s")) {
            testScheduler.advanceTimeBy(StepSessionViewModel.MISTAKE_LOCK_MS + 400L)
            tap(vm, wrong)
        }
        assertTrue(vm.sessionNow().revealCorrect)
        assertEquals("La réponse a été montrée : plus facile", 0, saved(Skill.LETTER)!!.difficulty)
        assertEquals("Dès cette séance", 2, (vm.sessionNow().queue[2] as Exercise.LetterListenChoose).choices.size)
    }

    @Test
    fun theNextSessionFollowsWhatWasSavedForThisClass() = runTest {
        fun choices(vm: StepSessionViewModel) = vm.sessionNow().queue.filterIsInstance<Exercise.LetterListenChoose>().map { it.choices.size }.toSet()
        val vm = session()
        progress.saveSkill(SkillProgress(1L, SchoolLevel.MOYENNE.id, "letter", difficulty = 0))
        vm.startSession(SessionMode.LETTERS, step = 1)
        testScheduler.runCurrent()
        assertEquals("Une autre classe ne compte pas", setOf(3), choices(vm))

        progress.saveSkill(SkillProgress(1L, SchoolLevel.CP.id, "letter", difficulty = 0))
        vm.startSession(SessionMode.LETTERS, step = 1)
        testScheduler.runCurrent()
        assertEquals(setOf(2), choices(vm))
    }

    // ---- Leçons, comptines et programme choisi ----

    private val petOrNot = Exercise.PickCard("q", Skill.ANIMALS, "Quel animal a des plumes ?", "La poule a des plumes.", listOf(Face.Photo("chien"), Face.Photo("poule")), right = 1)
    private val animals = Exercise.Look("r", Skill.ANIMALS, listOf(Face.Photo("poule"), Face.Photo("vache")), listOf("La poule a des plumes.", "La vache a des poils."), "Chaque animal a sa façon de vivre.")

    /** Regarder n'est pas réussir : ni « Bravo », ni progrès noté. L'enfant écoute tout, puis passe au jeu quand il veut. */
    @Test
    fun aLessonIsHeardThenLeadsStraightToItsGame() = runTest {
        val vm = session(listOf(animals, petOrNot))
        leoSpeaks(vm::repeatCurrent)
        vm.onInteractiveCompleted()
        testScheduler.advanceTimeBy(1_000L)
        assertEquals("Léo n'a pas fini", 0, vm.sessionNow().index)
        leoFinishes(vm)
        voice.heard.clear()
        vm.onInteractiveCompleted()
        testScheduler.runCurrent()
        assertEquals(1, vm.sessionNow().index)
        assertEquals("La question vient tout de suite", petOrNot.question, spoken().first())
        assertEquals(null, saved(Skill.ANIMALS))
    }

    /** Un geste ou une comptine n'a pas de mauvaise réponse : on retient qu'il a été pratiqué, jamais qu'il est difficile. */
    @Test
    fun gesturesAreOnlyDated() = runTest {
        val week = listOf("lundi", "mardi")
        val vm = session(listOf(Exercise.Recite("w", Skill.WEEK, week, listOf("L", "M")), petOrNot))
        repeat(week.size) {
            vm.onNextTap()
            testScheduler.runCurrent()
        }
        val kept = saved(Skill.WEEK)!!
        assertEquals(SkillProgress(1L, SchoolLevel.CP.id, "week", lastPlayedAt = kept.lastPlayedAt), kept)
        assertTrue(kept.lastPlayedAt > 0L)
    }

    /** Le programme des parents ne change que le bouton « Jouer » ; les autres jeux restent entiers. */
    @Test
    fun thePlayButtonFollowsTheParentsChoice() = runTest {
        val settings = FakeSettings()
        val vm = StepSessionViewModel(FakeProfiles(), progress, settings, voice, SLATE)
        backgroundScope.launch { vm.state.collect() }
        settings.updateProgramme(1L) { it.copy(skills = setOf(Skill.SHAPE), active = true) }
        advanceUntilIdle()
        fun played(mode: SessionMode): List<Skill> {
            vm.startSession(mode, step = 1)
            testScheduler.runCurrent()
            return vm.sessionNow().queue.map { it.practises }
        }
        val chosen = played(SessionMode.GUIDED)
        assertEquals("La séance s'ouvre sur la leçon choisie", Skill.SHAPE, chosen.first())
        assertTrue("Six jeux au plus, pour ne pas lasser : $chosen", chosen.count { it == Skill.SHAPE } in 6..7)
        assertTrue("Le reste révise ce qu'il connaît : $chosen", (chosen - Skill.SHAPE).all { it in SchoolLevel.CP.familiar })
        assertTrue(Skill.LETTER in played(SessionMode.LETTERS))
        settings.updateProgramme(1L) { it.copy(active = false) }
        advanceUntilIdle()
        assertTrue(played(SessionMode.GUIDED).toSet().size > 5)
    }

    @Test
    fun remindersStopAfterTwoThenTheScreenMayRest() = runTest {
        val vm = session()
        vm.repeatCurrent()
        testScheduler.advanceTimeBy(1_000L)
        val once = voice.heard.size
        assertFalse(vm.state.value.resting)
        advanceUntilIdle()
        assertTrue("Léo doit relancer la consigne", voice.heard.size > once)
        assertEquals("Deux relances, pas une de plus", once * (1 + StepSessionViewModel.IDLE_REMINDERS), voice.heard.size)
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
        val before = voice.heard.size
        advanceUntilIdle()
        assertEquals("Silence en arrière-plan", before, voice.heard.size)
        vm.onAppResumed()
        testScheduler.advanceTimeBy(1_000L)
        assertTrue("La consigne est redite au retour", voice.heard.size > before)
    }

    @Test
    fun returningDuringTheLeaveQuestionAsksItAgain() = runTest {
        val vm = session()
        vm.askLeave()
        testScheduler.runCurrent()
        vm.onAppPaused()
        val before = voice.heard.size
        vm.onAppResumed()
        testScheduler.advanceTimeBy(1_000L)
        assertTrue("Léo redit la question affichée, pas la consigne", spoken().drop(before).single().contains("arrêter"))
    }

    @Test
    fun homeGreetsOnceAndPointsToTheGreenButton() = runTest {
        val vm = ChildHomeViewModel(FakeProfiles(), FakeProgress(), FakeSettings(), voice)
        backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()
        vm.greet()
        vm.greet()
        advanceUntilIdle()
        assertEquals("Un seul bonjour par ouverture", 1, spoken().count { "Bonjour" in it })
        assertTrue(spoken().single().let { "Lina" in it && "bouton vert" in it })
    }

    /** Un prénom que la voix ne connaît pas : elle garde sa phrase et sa voix, sans le prénom. */
    @Test
    fun aRareNameIsLeftOutOfTheGreeting() = runTest {
        voice.unknownNames = setOf("Zorglub")
        val vm = home(FakeProfiles().apply { list.value = listOf(ChildProfile(1L, "Zorglub", "avatar_ours", 1000L)) })
        assertTrue(said(vm::greet).single().startsWith("Bonjour ! "))
        vm.createFirstProfile("Zorglub", "avatar_ours", SchoolLevel.MOYENNE, leftHanded = false)
        advanceUntilIdle()
        assertTrue(spoken().last().startsWith("Bienvenue dans Clémo ! "))
    }

    /** Le profil à peine créé, l'accueil s'affiche et veut dire bonjour : la bienvenue suffit. */
    @Test
    fun aNewChildIsWelcomedOnlyOnce() = runTest {
        val list = FakeProfiles().apply { list.value = emptyList() }
        val profiles = object : ProfileRepository by list {
            override suspend fun create(name: String, avatarId: String, leftHanded: Boolean, nowMs: Long): Long {
                list.list.value = listOf(ChildProfile(1L, name, avatarId, nowMs))
                // La base rend la main un peu après avoir prévenu l'écran.
                delay(50)
                return 1L
            }
        }
        val vm = ChildHomeViewModel(profiles, FakeProgress(), FakeSettings(), voice)
        backgroundScope.launch {
            vm.state.first { it.profiles.isNotEmpty() }
            vm.greet()
        }
        vm.createFirstProfile("Lina", "avatar_renard", SchoolLevel.MOYENNE, leftHanded = false)
        advanceUntilIdle()
        assertTrue(spoken().toString(), spoken().single().startsWith("Bienvenue"))
    }

    /** Les parents changent d'enfant : Léo salue le nouveau, et l'abécédaire oublie la lettre du précédent. */
    @Test
    fun anotherChildIsGreetedAndGetsTheirOwnLetter() = runTest {
        val profiles = FakeProfiles().apply { list.value += ChildProfile(2L, "Tom", "avatar_ours", 2000L) }
        val settings = FakeSettings()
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

    /** Réglages, jeux, banc d'écoute : la vitesse choisie par les parents vaut partout, sans que chaque écran ait à la rétablir. */
    @Test
    fun theChosenSpeedIsTheOnlyOne() = runTest {
        val settings = FakeSettings()
        home(settings = settings)
        settings.updateChild(1L) { it.copy(speechRate = 1.15f) }
        advanceUntilIdle()
        assertEquals(1.15f, voice.rate)
    }

    private fun TestScope.home(profiles: FakeProfiles = FakeProfiles(), settings: FakeSettings = FakeSettings()): ChildHomeViewModel {
        val vm = ChildHomeViewModel(profiles, FakeProgress(), settings, voice)
        backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()
        return vm
    }

    /** Ce que Léo dit pendant [action], une fois qu'il a fini de parler. */
    private fun TestScope.said(action: () -> Unit): List<String> {
        val before = voice.heard.size
        action()
        advanceUntilIdle()
        return spoken().drop(before)
    }

    /** « Le prénom est un support privilégié » : l'abécédaire s'ouvre sur l'initiale, puis là où l'enfant s'était arrêté. */
    @Test
    fun alphabetOpensOnTheInitialOfTheFirstName() = runTest {
        val vm = home()
        assertEquals(listOf("Les lettres !", "aile", "Elle fait : lll, comme dans lapin"), said(vm::openAlphabet))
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
        val invitation = listOf("Touche une image pour la regarder, ou le bouton vert pour jouer !")
        assertEquals(invitation, said(vm::openImagier))
        assertEquals(invitation, said(vm::repeatInstruction))
        said { vm.openDirectMode(SessionMode.DISCOVER) }
        assertEquals(listOf("Te voilà à l'imagier !"), said { vm.closeSession() })
        assertTrue(vm.state.value.openImagier)
        assertEquals(listOf("Te voilà au grand menu !"), said(vm::closeImagier))
        assertFalse(vm.state.value.openImagier)
    }

    /** L'enfant a glissé vers les activités : il y revient en les quittant. Klémo rouvert, ou rendu par un parent, c'est la flèche verte. */
    @Test
    fun theHomeRemembersItsPageOnlyWhileTheChildPlays() = runTest {
        val vm = home()
        assertFalse(vm.state.value.atGames)
        assertEquals(listOf("Appuie sur le gros bouton vert pour jouer !"), said(vm::repeatInstruction))
        assertEquals(listOf("Choisis une image !"), said { vm.turnHomeTo(true) })
        said(vm::openImagier)
        assertEquals(listOf("Te voilà au grand menu !"), said(vm::closeImagier))
        assertTrue(vm.state.value.atGames)
        assertEquals("Revenir à la flèche ne dit rien", emptyList<String>(), said { vm.turnHomeTo(false) })
        for (back in listOf(vm::onAppPaused, vm::greet)) {
            said { vm.turnHomeTo(true) }
            said(back)
            assertFalse(vm.state.value.atGames)
        }
    }

    /** Le haut-parleur, devant les cartes : Léo les nomme toutes, dans l'ordre où elles se suivent, et montre celle dont il parle. */
    @Test
    fun theSpeakerNamesEveryGameCardInOrder() = runTest {
        val vm = home()
        said { vm.turnHomeTo(true) }
        val shown = mutableListOf<SessionMode>()
        backgroundScope.launch { vm.state.collect { state -> state.namedGame?.let { if (it != shown.lastOrNull()) shown += it } } }
        val names = said(vm::repeatInstruction)
        assertEquals(
            listOf("Choisis une image !", "Les lettres et leurs sons !", "Les syllabes !", "Les mots !", "L'ardoise magique !", "Les nombres et les formes !", "La boîte à jouets !", "Le monde !"),
            names,
        )
        assertEquals(vm.state.value.games, shown)
        assertNull(vm.state.value.namedGame)
    }

    /** L'enfant touche une carte, ou revient à la flèche, avant la fin : Léo n'en nomme pas d'autre. */
    @Test
    fun choosingAGameStopsTheNames() = runTest {
        for (leave in listOf<(ChildHomeViewModel) -> Unit>({ it.openDirectMode(SessionMode.NUMBERS) }, { it.turnHomeTo(false) })) {
            val vm = home()
            said { vm.turnHomeTo(true) }
            val before = voice.heard.size
            vm.repeatInstruction()
            while (vm.state.value.namedGame == null) testScheduler.advanceTimeBy(100L)
            leave(vm)
            advanceUntilIdle()
            assertNull(vm.state.value.namedGame)
            assertTrue("Léo nomme encore les cartes", voice.heard.size - before <= 3)
        }
    }

    /** Tout s'ouvre depuis l'accueil, et tout y ramène en un seul retour. */
    @Test
    fun everythingComesStraightBackToTheMenu() = runTest {
        val vm = home()
        val menu = listOf("Te voilà au grand menu !")
        said(vm::openAlphabet)
        assertEquals(menu, said(vm::backInAlphabet))
        said { vm.openLessons(SessionMode.SYLLABLES) }
        assertEquals(menu, said(vm::closeLessons))
        said(vm::openSlate)
        assertEquals(menu, said(vm::closeSlate))
        for (game in listOf(SessionMode.EARS, SessionMode.NUMBERS, SessionMode.TOYS, SessionMode.GUIDED)) {
            said { vm.openDirectMode(game) }
            assertEquals(menu, said { vm.closeSession(finished = true) })
        }
    }

    /** Le jeu des lettres part de leur page et y ramène. */
    @Test
    fun theLetterGameComesBackToTheLetter() = runTest {
        val vm = home()
        said(vm::openAlphabet)
        said { vm.openDirectMode(SessionMode.LETTERS) }
        assertEquals(listOf("Te voilà à l'abécédaire !"), said { vm.closeSession() })
        assertTrue(vm.state.value.openAlphabet)
    }

    @Test
    fun touchingLeoMakesHimTalk() = runTest {
        val vm = home()
        for (trick in LeoTrick.entries) assertEquals(listOf(trick.words), said { vm.playWithLeo(trick) })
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
        assertEquals("Avant a, on retrouve z", listOf("zède", "Elle fait : zzz, comme dans zèbre"), said(vm::prevLetter))
        assertEquals("Après z, on retrouve a", listOf("a", "comme dans avion"), said(vm::nextLetter))
    }

    /** « Le nom des lettres et leur valeur sonore, hormis les occlusives », à partir de la grande section : le son se tient, « be » ne se dit jamais. */
    @Test
    fun theAlphabetSaysTheSoundThatLasts() = runTest {
        val settings = FakeSettings()
        val vm = home(settings = settings)
        said(vm::openAlphabet)
        val s = AlphabetContent.byLetter.getValue("s")
        for ((level, words) in mapOf(SchoolLevel.MOYENNE to "comme dans sac", SchoolLevel.GRANDE to "Elle fait : sss, comme dans sac")) {
            settings.setSchoolLevel(1L, level)
            advanceUntilIdle()
            assertEquals(level.name, listOf(s.spokenName, words), said { vm.showLetter(s) })
        }
        assertEquals(listOf("bé", "comme dans banane"), said { vm.showLetter(AlphabetContent.byLetter.getValue("b")) })
    }

    /** Une lettre se quitte quand Léo l'a nommée, et son mot ne revient pas après : trois appuis d'affilée n'en font qu'un. */
    @Test
    fun tappingTheArrowQuicklyTurnsOnePageAtATime() = runTest {
        val vm = home()
        said(vm::openAlphabet)
        said { vm.showLetter(AlphabetContent.byLetter.getValue("a")) }
        voice.holdsSpeech = true
        repeat(3) { vm.nextLetter() }
        testScheduler.runCurrent()
        assertEquals("b", vm.state.value.alphabetLetter.letter)
        voice.speakingState.value = false
        testScheduler.advanceTimeBy(400L)
        assertEquals("le nom est dit, le mot se dit encore", "comme dans banane", spoken().last())
        val before = voice.heard.size
        voice.holdsSpeech = false
        vm.nextLetter()
        voice.speakingState.value = false
        advanceUntilIdle()
        assertEquals("c", vm.state.value.alphabetLetter.letter)
        assertEquals(listOf("cé", "comme dans canapé"), spoken().drop(before))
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

        vm.playLesson(LessonKey(1, 4))
        runCurrent()
        assertEquals(SessionMode.SYLLABLES, vm.state.value.openMode)
        assertEquals(LessonKey(1, 4), vm.state.value.lesson)

        vm.closeSession(finished = false)
        runCurrent()
        assertEquals("Retour à la leçon", SessionMode.SYLLABLES to null, vm.state.value.openLessons to vm.state.value.openMode)
        assertTrue("La leçon s'ouvre de nouveau", vm.state.value.sessionNonce > firstOpening)

        vm.playLesson(LessonKey(1, 4))
        vm.nextLesson()
        runCurrent()
        assertEquals("Leçon suivante", SessionMode.SYLLABLES to null, vm.state.value.openLessons to vm.state.value.openMode)

        vm.playLesson(LessonKey(1, 5))
        vm.closeSession(finished = true)
        runCurrent()
        assertEquals("Fini : retour au grand menu", null to null, vm.state.value.openLessons to vm.state.value.openMode)
    }

    @Test
    fun alphabetBackGoesToTheLetterThenToTheMenuAndRemembersTheLetter() = runTest {
        val vm = home()
        said(vm::openAlphabet)
        assertEquals(listOf("Choisis une lettre !"), said(vm::showAllLetters))
        assertTrue(vm.state.value.allLetters)
        assertEquals(listOf("Choisis une lettre !"), said(vm::repeatInstruction))
        assertEquals(listOf("aime", "Elle fait : mmm, comme dans maison"), said { vm.showLetter(AlphabetContent.byLetter.getValue("m")) })
        assertFalse(vm.state.value.allLetters)

        assertEquals(listOf("Bravo ! Tu as tracé la lettre aime !"), said(vm::praiseTrace))
        said(vm::nextLetter)
        said(vm::showAllLetters)
        said(vm::backInAlphabet)
        assertTrue("Du choix, on revient à la lettre", vm.state.value.openAlphabet && !vm.state.value.allLetters)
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
        assertEquals(listOf("aile", "Elle fait : lll, comme dans lapin"), repeated.take(2))
        assertEquals("À toi de tracer, avec ton doigt ! Pour une autre lettre, touche la flèche verte !", repeated.last())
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

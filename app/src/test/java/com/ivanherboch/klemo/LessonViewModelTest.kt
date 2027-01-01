package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.LatelyAsked
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionLength
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.lettersOfName
import com.ivanherboch.klemo.content.remembered
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LessonTrack
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.lesson.LessonViewModel
import com.ivanherboch.klemo.voice.SpeechSequence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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

/** Ce que Léo dit et montre pendant une leçon, puis la séance qui la suit. */
@OptIn(ExperimentalCoroutinesApi::class)
class LessonViewModelTest {
    private val settings = FakeSettings()
    private val voice = FakeVoice()

    @Before fun setUp() { Dispatchers.setMain(StandardTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private val spoken: List<String> get() = voice.heard.toList()

    private fun TestScope.opened(mode: SessionMode): LessonViewModel {
        val vm = LessonViewModel(FakeProfiles(), settings, voice)
        backgroundScope.launch { vm.state.collect() }
        vm.open(mode, step = 1)
        advanceUntilIdle()
        return vm
    }

    @Test
    fun syllablePageSaysTheVowelThenTheSyllableThenAWord() = runTest {
        val vm = opened(SessionMode.SYLLABLES)
        assertEquals(listOf("On apprend des syllabes !", "a", "ma", "comme dans maman", "Touche la flèche verte !"), spoken)
        assertNull("Plus rien n'est éclairé une fois que Léo se tait", vm.state.value!!.spokenPiece)

        voice.heard.clear()
        repeat(2) {
            vm.nextPage()
            advanceUntilIdle()
        }
        assertTrue(vm.state.value!!.isLastPage)
        assertEquals("Maintenant, on joue ! Touche le bouton vert.", spoken.last())
        vm.nextPage()
        advanceUntilIdle()
        assertEquals("La dernière page ne déborde pas", 2, vm.state.value!!.page)
    }

    @Test
    fun wordPageReadsWholeThenSyllablesThenWhole() = runTest {
        val vm = opened(SessionMode.WORDS)
        vm.nextPage()
        voice.heard.clear()
        advanceUntilIdle()
        assertEquals(listOf("un mur"), spoken)

        vm.nextPage()
        vm.selectLesson(Lessons.at(SessionMode.WORDS, 1, 1))
        voice.heard.clear()
        advanceUntilIdle()
        assertEquals(listOf("du salami", "sa", "la", "mi", "du salami"), spoken.take(5))

        voice.heard.clear()
        vm.playPiece(1)
        advanceUntilIdle()
        assertEquals(listOf("la"), spoken)
    }

    @Test
    fun theSpokenPieceIsLitWhileLeoSpeaks() = runTest {
        val vm = opened(SessionMode.SYLLABLES)
        voice.holdsSpeech = true
        vm.playPiece(1)
        advanceTimeBy(5_000)
        assertEquals("Éclairé tant que Léo parle", 1, vm.state.value!!.spokenPiece)
        voice.speakingState.value = false
        runCurrent()
        assertNull(vm.state.value!!.spokenPiece)

        vm.repeat()
        val lit = mutableListOf<Int?>()
        repeat(2) {
            advanceTimeBy(1_000)
            lit += vm.state.value!!.spokenPiece
            voice.speakingState.value = false
        }
        assertEquals("A, puis la syllabe entière", listOf(1, SpeechSequence.WHOLE), lit)
    }

    /** Android ne dit pas toujours qu'il a fini de parler : au bout de six secondes sans nouvelle parole, la flèche verte s'allume. Une lecture qui avance n'est jamais coupée. */
    @Test
    fun aStuckVoiceNeverKeepsTheArrowShut() = runTest {
        val vm = opened(SessionMode.SYLLABLES)
        voice.holdsSpeech = true
        vm.nextPage()
        advanceTimeBy(5_500)
        assertFalse("Léo lit encore", vm.state.value!!.canTurn)
        voice.speakingState.value = false
        advanceTimeBy(5_000)
        assertFalse("Il a repris la parole : on l'attend de nouveau", vm.state.value!!.canTurn)
        advanceTimeBy(2_000)
        assertTrue(vm.state.value!!.canTurn)
    }

    @Test
    fun theNextLessonToLearnOpensFirst() = runTest {
        val track = LessonTrack(1L, SessionMode.SYLLABLES, 1)
        for (number in 0..3) settings.finishLesson(track, number)
        val vm = opened(SessionMode.SYLLABLES)
        assertEquals(4, vm.state.value!!.lesson.number)

        vm.chooseLesson()
        advanceUntilIdle()
        assertTrue(vm.state.value!!.choosing)
        vm.selectLesson(Lessons.at(SessionMode.SYLLABLES, 1, 1))
        advanceUntilIdle()
        assertFalse(vm.state.value!!.choosing)
        assertEquals("la", vm.state.value!!.lesson.syllables.first().written)
        assertFalse("Rien à refermer", vm.backToPage())
    }

    @Test
    fun playingALessonToTheEndRecordsIt() = runTest {
        val vm = StepSessionViewModel(FakeProfiles(), FakeProgress(), settings, voice, SLATE)
        backgroundScope.launch { vm.state.collect() }
        vm.startSession(SessionMode.WORDS, step = 1)
        advanceUntilIdle()
        assertEquals("On joue !", spoken.first())
        assertTrue("Léo lit lama avec l'enfant : $spoken", spoken.containsAll(listOf("la", "ma", "Touche la bonne image !")))
        var guard = 0
        while (vm.state.value.session?.finished == false && guard++ < 20) {
            val session = vm.state.value.session!!
            when (val ex = session.current!!) {
                is Exercise.WordBuildSyllables ->
                    WordCatalog.byId.getValue(ex.wordId).syllables.forEach { vm.onTileTapped(it) }
                else -> vm.onChoiceSelected(ex.targetWordId!!)
            }
            advanceUntilIdle()
        }
        assertTrue(vm.state.value.session!!.finished)
        assertEquals(listOf(0), settings.settings.value.lessonsDone[LessonTrack(1L, SessionMode.WORDS, 1)])
        assertTrue(spoken.last().contains("nouveaux mots"))
    }

    /** Un autre enfant joue après une pause : sa séance suit sa classe et son prénom, pas ceux de l'enfant d'avant. */
    @Test
    fun theSessionIsMadeForTheChildWhoPlaysNow() = runTest {
        val profiles = FakeProfiles().apply { list.value += ChildProfile(2L, "Tom", "avatar_ours", 2000L) }
        settings.setSchoolLevel(2L, SchoolLevel.MOYENNE)
        val vm = StepSessionViewModel(profiles, FakeProgress(), settings, voice, SLATE)
        val screen = backgroundScope.launch { vm.state.collect() }
        vm.startSession(SessionMode.LETTERS, step = 1)
        advanceUntilIdle()
        vm.closeAll()
        screen.cancel()
        advanceTimeBy(60_000)
        settings.setActiveProfileId(2L)

        backgroundScope.launch { vm.state.collect() }
        val expected = lettersOfName("Tom") + listOf("a", "e", "é", "i", "o", "u")
        // Les séances sont tirées au hasard : vingt suffisent pour voir toutes les lettres possibles.
        repeat(20) {
            vm.startSession(SessionMode.LETTERS, step = 1)
            advanceUntilIdle()
            val letters = vm.state.value.session!!.queue.flatMap { it.targetGraphemeIds }
            assertEquals("Ni du prénom Tom, ni une voyelle", emptyList<String>(), letters - expected.toSet())
        }
    }

    /** Klémo fermé puis rouvert, Léo sait encore ce qu'il vient de demander, et en retient d'autant plus que l'enfant est grand. */
    @Test
    fun leoRemembersHisQuestionsAfterKlemoCloses() = runTest {
        for (level in SchoolLevel.entries) {
            val settings = FakeSettings(KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to level)))
            suspend fun session(mode: SessionMode): List<Exercise> {
                val vm = StepSessionViewModel(FakeProfiles(), FakeProgress(), settings, voice, SLATE)
                val watching = backgroundScope.launch { vm.state.collect() }
                vm.startSession(mode, step = 1)
                advanceUntilIdle()
                watching.cancel()
                return vm.state.value.session!!.queue
            }
            val first = session(SessionMode.TOYS)
            val kept = LatelyAsked(settings.latelyAsked(1L))
            assertEquals("$level", emptyList<Exercise>(), first.filter { kept.rankOf(it) == null })
            repeat(if (level == SchoolLevel.PETITE) 8 else 2) { session(SessionMode.GUIDED) }
            val marks = settings.latelyAsked(1L)
            assertTrue("$level : ${marks.size}", marks.size <= level.remembered && marks.size == marks.toSet().size)
            if (level == SchoolLevel.PETITE) assertEquals(25, marks.size)
        }
        assertEquals(listOf(25, 80, 300, 300), SchoolLevel.entries.map { it.remembered })
    }

    /** Klémo reste ouvert ici pendant que l'enfant joue sur un autre appareil : Léo ne lui redemande pas ce qu'il y a demandé. */
    @Test
    fun leoLearnsWhatWasAskedOnAnotherDevice() = runTest {
        fun family() = FakeSettings(KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to SchoolLevel.MOYENNE)))
        val (here, there) = listOf(family(), family()).map { settings ->
            settings to StepSessionViewModel(FakeProfiles(), FakeProgress(), settings, voice, SLATE).also { vm -> backgroundScope.launch { vm.state.collect() } }
        }
        suspend fun play(on: Pair<FakeSettings, StepSessionViewModel>): List<String> {
            on.second.startSession(SessionMode.TOYS, step = 1)
            advanceUntilIdle()
            return on.first.latelyAsked(1L)
        }
        val mine = play(here)
        val theirs = play(there)
        here.first.setLatelyAsked(1L, mine - theirs.toSet() + theirs)
        val then = play(here)
        assertEquals("rien n'est oublié, d'un côté ni de l'autre", emptyList<String>(), (mine + theirs) - then.toSet())
        val known = LatelyAsked(listOf("a", "b", "c")).apply { meet(listOf("d", "a")) }
        assertEquals("ce qui vient d'être posé ailleurs est le plus récent", listOf("b", "c", "d", "a"), known.latest(10))
        known.meet(List(LatelyAsked.MOST) { "q$it" })
        assertEquals(LatelyAsked.MOST, known.latest(1_000).size)
    }

    /** La toute première séance après le lancement tient déjà compte des réglages et des progrès de l'enfant. */
    @Test
    fun theFirstSessionWaitsForTheChildsProgress() = runTest {
        settings.updateChild(1L) { it.copy(sessionMinutes = 10) }
        val vm = StepSessionViewModel(FakeProfiles(), FakeProgress(), settings, voice, SLATE)
        backgroundScope.launch { vm.state.collect() }
        vm.startSession(SessionMode.GUIDED, step = 1)
        advanceUntilIdle()
        // Une nouveauté apporte sa petite leçon en plus des jeux.
        assertEquals(SessionLength.USUAL.games, vm.state.value.session!!.queue.count { it !is Exercise.Look })
    }
}

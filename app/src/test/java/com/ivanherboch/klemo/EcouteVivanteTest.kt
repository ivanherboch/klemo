package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.data.ChildSettings
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.SkillProgress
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

/** Écouter Léo jusqu'au bout sans croire l'écran en panne, ni attendre pour rien. */
@OptIn(ExperimentalCoroutinesApi::class)
class EcouteVivanteTest {
    private val dispatcher = StandardTestDispatcher()
    private val voice = FakeVoice()
    private val progress = FakeProgress()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private fun letters(id: String, right: String = "m") = Exercise.LetterListenChoose(id, right, listOf("m", "a", "s"))

    private fun TestScope.play(
        vararg exercises: Exercise,
        level: SchoolLevel = SchoolLevel.CP,
        settings: ChildSettings = ChildSettings(),
    ): StepSessionViewModel {
        val family = KlemoSettings(activeProfileId = 1L, sessionMinutes = 5, schoolLevels = mapOf(1L to level), children = mapOf(1L to settings))
        val vm = StepSessionViewModel(FakeProfiles(), progress, FakeSettings(family), voice, SLATE)
        backgroundScope.launch { vm.state.collect() }
        backgroundScope.launch { vm.spoken.collect() }
        advanceUntilIdle()
        vm.startSessionForTest(SessionMode.LETTERS, exercises.toList())
        testScheduler.runCurrent()
        return vm
    }

    private fun TestScope.after(ms: Long) {
        testScheduler.advanceTimeBy(ms)
        testScheduler.runCurrent()
    }

    private fun known(skill: Skill, difficulty: Int = 1, stumbles: Int = 0) {
        progress.skills.value = listOf(SkillProgress(1L, SchoolLevel.CP.id, skill.id, difficulty = difficulty, stumbles = stumbles, lastPlayedAt = 1L, recent = "s"))
    }

    // ---- L'enfant réfléchit ----

    /** À 7 secondes, une main montre Léo sans un bruit ; à 12, Léo reparle. */
    @Test
    fun aSilentHandComesBeforeTheVoice() = runTest(dispatcher) {
        val vm = play(letters("e1"), letters("e2"))
        vm.repeatCurrent()
        after(6_500L)
        val once = voice.heard.size
        assertFalse("Il réfléchit : rien ne le dérange", vm.spoken.value.pointed)
        after(700L)
        assertTrue(vm.spoken.value.pointed)
        assertEquals("sans un bruit", once, voice.heard.size)
        after(5_000L)
        assertTrue("Léo redit sa question", voice.heard.size > once)
        assertFalse(vm.spoken.value.pointed)
        after(7_300L)
        assertTrue(vm.spoken.value.pointed)
        vm.onChildActivity()
        after(1L)
        assertFalse("Un doigt sur l'écran, et la main s'en va", vm.spoken.value.pointed)
    }

    /** Ailleurs que devant des cartes, une main montre déjà le geste : pas deux mains à l'écran. */
    @Test
    fun onlyOneHandAtATime() = runTest(dispatcher) {
        val vm = play(Exercise.SyllableDrum("d", "pantalon"), letters("e2"))
        vm.repeatCurrent()
        after(9_000L)
        assertFalse(vm.spoken.value.pointed)
    }

    // ---- Regarder avant de toucher, en petite section ----

    /** Le temps que les cartes restent fermées, une fois la question posée. */
    private fun TestScope.closedFor(level: SchoolLevel): Long {
        val vm = play(letters("e1"), letters("e2"), level = level)
        vm.repeatCurrent()
        after(0L)
        val asked = testScheduler.currentTime
        while (vm.spoken.value.listening) {
            after(10L)
            assertTrue("$level : les cartes ne s'ouvrent jamais", testScheduler.currentTime - asked < 20_000L)
        }
        return testScheduler.currentTime - asked
    }

    @Test
    fun theYoungestLooksBeforeTouching() = runTest(dispatcher) {
        assertEquals(StepSessionViewModel.LOOK_FIRST_MS, closedFor(SchoolLevel.PETITE) - closedFor(SchoolLevel.MOYENNE))
    }

    // ---- « Répondre sans attendre », pour les grands ----

    private fun TestScope.canAnswerWhileLeoAsks(ex: Exercise, level: SchoolLevel, settings: ChildSettings): Boolean {
        val vm = play(ex, letters("fin"), level = level, settings = settings)
        voice.holdsSpeech = true
        vm.repeatCurrent()
        after(400L)
        val open = !vm.spoken.value.listening
        voice.holdsSpeech = false
        voice.speakingState.value = false
        vm.closeAll()
        after(1L)
        return open
    }

    @Test
    fun aGrownChildMayAnswerBeforeTheEnd() = runTest(dispatcher) {
        val fast = ChildSettings(fastMode = true)
        val skill = letters("e1").practises
        assertFalse("Jamais joué : Léo explique d'abord", canAnswerWhileLeoAsks(letters("e1"), SchoolLevel.CP, fast))
        known(skill)
        assertFalse("Rien n'est demandé : on écoute, comme toujours", canAnswerWhileLeoAsks(letters("e1"), SchoolLevel.CP, ChildSettings()))
        assertTrue(canAnswerWhileLeoAsks(letters("e1"), SchoolLevel.CP, fast))
        assertFalse("« Confort de lecture » l'emporte", canAnswerWhileLeoAsks(letters("e1"), SchoolLevel.CP, fast.copy(readingComfort = true)))
        known(skill, difficulty = 0)
        assertFalse("Un jeu simplifié s'écoute", canAnswerWhileLeoAsks(letters("e1"), SchoolLevel.CP, fast))
        known(skill, stumbles = 1)
        assertFalse("Un faux pas aussi", canAnswerWhileLeoAsks(letters("e1"), SchoolLevel.CP, fast))
        for (young in listOf(SchoolLevel.PETITE, SchoolLevel.MOYENNE)) {
            progress.skills.value = listOf(SkillProgress(1L, young.id, skill.id, difficulty = 1, lastPlayedAt = 1L, recent = "s"))
            assertFalse("$young : on écoute jusqu'au bout", canAnswerWhileLeoAsks(letters("e1"), young, fast))
        }
    }

    /** Après une erreur, l'aide de Léo s'écoute toujours jusqu'au bout. */
    @Test
    fun aHintIsAlwaysHeardToTheEnd() = runTest(dispatcher) {
        known(letters("e1").practises)
        val vm = play(letters("e1"), letters("e2"), settings = ChildSettings(fastMode = true))
        voice.holdsSpeech = true
        vm.onChoiceSelected("a")
        after(2_000L)
        assertTrue(vm.spoken.value.listening)
        vm.onChoiceSelected("s")
        after(1L)
        assertEquals(1, vm.state.value.session!!.attemptsOnCurrent)
    }

    // ---- Ne pas renommer ce que l'enfant connaît ----

    @Test
    fun leoNamesEachPictureOnlyOnceInASession() = runTest(dispatcher) {
        val words = listOf("lama", "salami", "moto")
        val robots = listOf("lama", "moto").mapIndexed { i, word -> Exercise.RobotWord("r$i", word, words) }
        val vm = play(*robots.toTypedArray(), letters("fin"))
        vm.repeatCurrent()
        after(20L * 1_000L)
        val first = voice.heard.toList()
        assertTrue("$first", first.any { "lama" in it } && first.any { "salami" in it })
        vm.onChoiceSelected("lama")
        after(1L)
        voice.heard.clear()
        after(12_000L)
        assertEquals(1, vm.state.value.session!!.index)
        assertEquals("Réussi seul, images déjà nommées : Léo va droit au mot robot", emptyList<String>(), voice.heard.filter { "salami" in it })
        assertTrue("${voice.heard}", voice.heard.any { "robot" in it })
    }
}

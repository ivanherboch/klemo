package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.PlayedGame
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StepSessionViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun knowingAllNineSoundsOpensStep2AndTheyStayKnown() = runTest {
        val profiles = FakeProfiles()
        val progress = FakeProgress()
        val settings = FakeSettings()
        val voice = FakeVoice()

        val now = 100L * SpacedReview.DAY_MS
        // Les 8 premiers sons sont acquis, + 's' à 2 jours sur 3
        Progression.stepOf(1).graphemeIds.dropLast(1).forEach { gid ->
            progress.saveGrapheme(
                GraphemeProgress(
                    profileId = 1L,
                    graphemeId = gid,
                    successDays = 3,
                    lastSuccessDay = 98L,
                    masteredAt = 98L * SpacedReview.DAY_MS,
                    srsStage = 2,
                    nextReviewAt = 105L * SpacedReview.DAY_MS,
                    lastReviewedAt = 98L * SpacedReview.DAY_MS,
                ),
            )
        }
        progress.saveGrapheme(
            GraphemeProgress(
                profileId = 1L,
                graphemeId = "s",
                successDays = 2,
                lastSuccessDay = 99L,
                masteredAt = 0L,
                srsStage = 1,
                nextReviewAt = now - 1000L, // due !
                lastReviewedAt = 99L * SpacedReview.DAY_MS,
            ),
        )

        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE, clockMs = { now })
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        vm.startSession(SessionMode.LETTERS, step = 1)
        advanceUntilIdle()
        assertTrue("La voix doit jouer une consigne", voice.heard.isNotEmpty())
        val first = vm.state.value.session!!.current!!
        assertEquals(listOf("s"), first.targetGraphemeIds)

        // Réussit l'exercice sur 's' -> 3e jour -> son acquis -> l'étape 2 s'ouvre !
        vm.onChoiceSelected("s")
        advanceUntilIdle()
        assertEquals(2, profiles.list.value.first().unlockedUpToStep)
        val savedS = progress.graphemes.value.first { it.graphemeId == "s" }
        assertTrue("Le son 's' doit être acquis", savedS.masteredAt > 0L)

        // Même si l'enfant fait 3 erreurs plus tard sur un son acquis, masteredAt reste intact.
        val kept = SpacedReview.recordNeedsPractice(
            com.ivanherboch.klemo.content.GraphemeState("s", savedS.successDays, savedS.lastSuccessDay, savedS.masteredAt, savedS.srsStage, savedS.nextReviewAt, savedS.lastReviewedAt),
            now + SpacedReview.DAY_MS,
        )
        assertEquals(savedS.masteredAt, kept.masteredAt)
        collectJob.cancel()
    }

    /** Chaque jeu quitté entre une fois au journal : le temps passé, ce qu'il fallait trouver et ce que l'enfant a touché d'abord. */
    @Test
    fun everyGameEntersTheJournalOnce() = runTest {
        val profiles = FakeProfiles()
        val progress = FakeProgress()
        var now = 100L * SpacedReview.DAY_MS
        val vm = StepSessionViewModel(profiles, progress, FakeSettings(), FakeVoice(), SLATE, clockMs = { now })
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()
        vm.startSession(SessionMode.LETTERS, step = 1)
        advanceUntilIdle()
        val first = vm.state.value.session!!.current as Exercise.LetterListenChoose
        assertTrue("rien n'est écrit avant la fin du jeu", progress.games.value.isEmpty())

        now += 20_000L
        val wrong = first.choices.first { it != first.graphemeId }
        vm.onChoiceSelected(wrong)
        advanceUntilIdle()
        now += 5_000L
        vm.onChoiceSelected(first.graphemeId)
        advanceUntilIdle()
        // Une tablette oubliée sur la table ne compte pas une heure.
        now += 3_600_000L
        vm.closeAll()
        advanceUntilIdle()

        val (game, left) = progress.games.value.also { assertEquals(2, it.size) }
        assertEquals(PlayedGame(profileId = 1L, schoolLevel = vm.state.value.level.id, skillId = "letter", playedAt = game.playedAt, seconds = 25, outcome = "h", item = first.graphemeId.uppercase(), mistaken = wrong.uppercase()), game)
        assertEquals("quitté en route : du temps, mais rien de jugé", listOf("", "", ""), listOf(left.outcome, left.item, left.mistaken))
        assertEquals(180, left.seconds)
        vm.closeAll()
        advanceUntilIdle()
        assertEquals("fermer deux fois n'écrit rien", 2, progress.games.value.size)
        collectJob.cancel()
    }

    /** Les parents reviennent à une étape dont tous les sons sont acquis : une bonne réponse ne défait pas leur choix. */
    @Test
    fun theStepChosenByTheParentsHolds() = runTest {
        val profiles = FakeProfiles()
        profiles.list.value = listOf(ChildProfile(1L, "Lina", "avatar_renard", 1000L, unlockedUpToStep = 3))
        val progress = FakeProgress()
        for (step in 1..3) for (id in Progression.stepOf(step).graphemeIds) progress.saveGrapheme(GraphemeProgress(1L, id, successDays = 3, lastSuccessDay = 118L, masteredAt = 1L))
        val vm = StepSessionViewModel(profiles, progress, FakeSettings(), FakeVoice(), SLATE, clockMs = { 120L * SpacedReview.DAY_MS })
        backgroundScope.launch { vm.state.collect() }
        vm.startSession(SessionMode.LETTERS, step = 3)
        advanceUntilIdle()
        val ex = vm.state.value.session!!.current!!
        vm.onChoiceSelected(SessionEngine.choiceSpec(ex)!!.first)
        advanceUntilIdle()
        assertTrue("la réponse compte", progress.graphemes.value.any { it.lastSuccessDay == 120L })
        assertEquals(3, profiles.list.value.first().unlockedUpToStep)
    }

    @Test
    fun masteringAllStep3KeysUnlocksDoor4() = runTest {
        val profiles = FakeProfiles()
        profiles.list.value = listOf(ChildProfile(1L, "Lina", "avatar_renard", 1000L, unlockedUpToStep = 3))
        val progress = FakeProgress()
        val settings = FakeSettings()
        val voice = FakeVoice()
        val now = 120L * SpacedReview.DAY_MS

        val step3Gids = Progression.stepOf(3).graphemeIds
        val lastGid = step3Gids.last()
        step3Gids.dropLast(1).forEach { gid ->
            progress.saveGrapheme(
                GraphemeProgress(
                    profileId = 1L,
                    graphemeId = gid,
                    successDays = 3,
                    lastSuccessDay = 118L,
                    masteredAt = 118L * SpacedReview.DAY_MS,
                    srsStage = 2,
                    nextReviewAt = 125L * SpacedReview.DAY_MS,
                    lastReviewedAt = 118L * SpacedReview.DAY_MS,
                ),
            )
        }
        progress.saveGrapheme(
            GraphemeProgress(
                profileId = 1L,
                graphemeId = lastGid,
                successDays = 2,
                lastSuccessDay = 119L,
                masteredAt = 0L,
                srsStage = 1,
                nextReviewAt = now - 1000L,
                lastReviewedAt = 119L * SpacedReview.DAY_MS,
            ),
        )

        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE, clockMs = { now })
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        vm.startSession(SessionMode.LETTERS, step = 3)
        advanceUntilIdle()
        val first = vm.state.value.session!!.current!!
        assertTrue("Le dernier son dû de l'étape 3 ($lastGid) doit passer en premier", lastGid in first.targetGraphemeIds)

        vm.onChoiceSelected(lastGid)
        advanceUntilIdle()
        assertEquals(4, profiles.list.value.first().unlockedUpToStep)
        assertTrue(progress.graphemes.value.first { it.graphemeId == lastGid }.masteredAt > 0L)
        collectJob.cancel()
    }

    @Test
    fun silentHIsExplained() = runTest {
        val profiles = FakeProfiles()
        val progress = FakeProgress()
        val settings = FakeSettings()
        val voice = FakeVoice()
        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE)
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        vm.playLetterName("h")
        advanceUntilIdle()
        assertTrue("La voix doit expliquer le h muet", voice.heard.isNotEmpty())
        assertEquals("hache, la lettre muette", voice.heard.last())
        collectJob.cancel()
    }

    @Test
    fun contextualTileTapResolvesGraphemeAndWordOverrides() = runTest {
        val profiles = FakeProfiles()
        val progress = FakeProgress()
        val settings = FakeSettings()
        val voice = FakeVoice()
        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE)
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        // SyllableBuild : c de "ci" se pose en silence ; ni « cé » ni « s » ne se fondent dans « ci »
        val sylCi = StepContent.syllableByWritten.getValue("ci")
        vm.startSessionForTest(
            SessionMode.SYLLABLES,
            listOf(Exercise.SyllableBuild("sb_ci", sylCi, listOf("c", "i", "m", "a"))),
            step = 5,
        )
        voice.heard.clear()
        vm.onTileTapped("c")
        runCurrent()
        assertTrue("${voice.heard}", voice.heard.isEmpty())

        // SyllableBuild : ez de "nez" -> « hé »
        val sylNez = StepContent.syllableByWritten.getValue("nez")
        vm.startSessionForTest(
            SessionMode.SYLLABLES,
            listOf(Exercise.SyllableBuild("sb_nez", sylNez, listOf("n", "ez", "a", "m"))),
            step = 5,
        )
        vm.onTileTapped("ez")
        advanceUntilIdle()
        assertEquals("hé", voice.heard.last())

        // WordBuildSyllables : wa de "wagon" -> TTS "va"
        vm.startSessionForTest(
            SessionMode.WORDS,
            listOf(Exercise.WordBuildSyllables("wb_wagon", "wagon", listOf("wa", "gon", "ma", "la"))),
            step = 6,
        )
        vm.onTileTapped("wa")
        advanceUntilIdle()
        assertEquals("va", voice.heard.last())

        // WordBuildSyllables : î de "ile" -> « i »
        vm.startSessionForTest(
            SessionMode.WORDS,
            listOf(Exercise.WordBuildSyllables("wb_ile", "ile", listOf("î", "le", "ma", "la"))),
            step = 1,
        )
        vm.onTileTapped("î")
        advanceUntilIdle()
        assertEquals("i", voice.heard.last())
        collectJob.cancel()
    }

    @Test
    fun autoAdvanceWaitsForVoiceCompletion() = runTest {
        val profiles = FakeProfiles()
        val progress = FakeProgress()
        val settings = FakeSettings()
        val voice = FakeVoice()
        val now = 50L * SpacedReview.DAY_MS

        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE, clockMs = { now })
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        vm.startSession(SessionMode.LETTERS, step = 1)
        testScheduler.advanceTimeBy(500L)
        val first = vm.state.value.session!!.current!!
        val targetId = first.targetGraphemeIds.first()

        // Simule une voix encore en cours de lecture après la bonne réponse
        voice.speakingState.value = true
        vm.onChoiceSelected(targetId)
        testScheduler.advanceTimeBy(2_500L)
        assertEquals("L'exercice ne doit pas couper la voix en cours", 0, vm.state.value.session!!.index)

        // Une fois la voix terminée, l'exercice suivant démarre après un court repos (650 ms)
        voice.speakingState.value = false
        testScheduler.advanceTimeBy(1_000L)
        assertEquals(1, vm.state.value.session!!.index)
        collectJob.cancel()
    }

    @Test
    fun oddOneOutPromptNeverNamesTheLetter() = runTest {
        val profiles = FakeProfiles()
        val progress = FakeProgress()
        val settings = FakeSettings()
        val voice = FakeVoice()
        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE)
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        val ex = Exercise.WordOddOneOut("odd_l", "l", "pomme", listOf("lapin", "lit", "pomme"))
        vm.startSessionForTest(SessionMode.WORDS, listOf(ex), step = 1)
        vm.repeatCurrent()
        advanceUntilIdle()

        val spoken = voice.heard.toList()
        val expected = listOf("lapin", "lit", "pomme", "Deux mots commencent pareil.", "Touche l'image qui ne commence pas pareil !")
        assertTrue("Les mots sans article, puis la question : $spoken", spoken.windowed(expected.size).any { it == expected })
        assertFalse("« Lapin » ne commence pas par « aile »", "aile" in spoken)
        collectJob.cancel()
    }

    @Test
    fun wordMatchFirstMistakeScaffoldsFirstSyllableOnly() = runTest {
        val profiles = FakeProfiles()
        val progress = FakeProgress()
        val settings = FakeSettings()
        val voice = FakeVoice()
        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE)
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        val ex = Exercise.WordMatchPicture("wm_lama", "lama", listOf("lama", "ami", "ile"))
        vm.startSessionForTest(SessionMode.WORDS, listOf(ex), step = 1)
        vm.onChoiceSelected("ami")
        advanceUntilIdle()

        val spoken = voice.heard.toList()
        assertTrue("Doit donner la première syllabe 'la' : $spoken", spoken.any { it.equals("la", ignoreCase = true) })
        assertTrue("Ne doit pas révéler le mot entier 'lama' : $spoken", spoken.none { it.contains("lama", ignoreCase = true) })
        collectJob.cancel()
    }

    @Test
    fun playWordSyllableResolvesContextualOverride() = runTest {
        val profiles = FakeProfiles()
        val progress = FakeProgress()
        val settings = FakeSettings()
        val voice = FakeVoice()
        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE)
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        vm.playWordSyllable("maison", "son")
        advanceUntilIdle()
        assertEquals("zon", voice.heard.last())
        collectJob.cancel()
    }
}

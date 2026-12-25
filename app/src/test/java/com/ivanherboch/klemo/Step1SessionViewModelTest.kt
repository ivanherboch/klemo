package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Step1Content
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.CustomProgramme
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LessonTrack
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.PlayedGame
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.SkillProgress
import com.ivanherboch.klemo.data.WordProgress
import com.ivanherboch.klemo.data.finishing
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceItem
import com.ivanherboch.klemo.voice.VoiceSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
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

internal class S1FakeProfiles : ProfileRepository {
    val list = MutableStateFlow(listOf(ChildProfile(1L, "Lina", "avatar_renard", 1000L, unlockedUpToStep = 1)))
    override val profiles: Flow<List<ChildProfile>> = list
    override suspend fun create(name: String, avatarId: String, nowMs: Long): Long = 2L
    override suspend fun rename(id: Long, name: String, avatarId: String) = Unit
    override suspend fun setUnlockedStep(id: Long, step: Int) {
        list.value = list.value.map { if (it.id == id) it.copy(unlockedUpToStep = step) else it }
    }
    override suspend fun delete(id: Long) = Unit
}

internal class S1FakeProgress : ProgressRepository {
    val graphemes = MutableStateFlow<List<GraphemeProgress>>(emptyList())
    val words = MutableStateFlow<List<WordProgress>>(emptyList())
    override fun observeGraphemes(profileId: Long): Flow<List<GraphemeProgress>> =
        graphemes.map { l -> l.filter { it.profileId == profileId } }
    override fun observeWords(profileId: Long): Flow<List<WordProgress>> =
        words.map { l -> l.filter { it.profileId == profileId } }
    val skills = MutableStateFlow<List<SkillProgress>>(emptyList())
    val games = MutableStateFlow<List<PlayedGame>>(emptyList())
    override fun observeGames(profileId: Long, sinceMs: Long): Flow<List<PlayedGame>> = games.map { l -> l.filter { it.profileId == profileId && it.playedAt >= sinceMs } }
    override suspend fun saveGame(game: PlayedGame) { games.value += game }
    override fun observeSkills(profileId: Long): Flow<List<SkillProgress>> =
        skills.map { l -> l.filter { it.profileId == profileId } }
    override suspend fun saveSkill(progress: SkillProgress) {
        skills.value = skills.value.filterNot {
            it.profileId == progress.profileId && it.schoolLevel == progress.schoolLevel && it.skillId == progress.skillId
        } + progress
    }
    override suspend fun saveGrapheme(progress: GraphemeProgress) {
        graphemes.value = graphemes.value.filterNot {
            it.profileId == progress.profileId && it.graphemeId == progress.graphemeId
        } + progress
    }
    override suspend fun markWordRead(profileId: Long, wordId: String, nowMs: Long) {
        words.value = words.value + WordProgress(profileId, wordId, 1, nowMs)
    }
}

internal class S1FakeSettings : SettingsRepository {
    private val s = MutableStateFlow(KlemoSettings(activeProfileId = 1L, sessionMinutes = 5, schoolLevels = mapOf(1L to SchoolLevel.CP)))
    override val settings: StateFlow<KlemoSettings> = s
    override suspend fun setActiveProfileId(id: Long) { s.value = s.value.copy(activeProfileId = id) }
    override suspend fun setLetterStyle(style: LetterStyle) { s.value = s.value.copy(letterStyle = style) }
    override suspend fun setSpeechRate(rate: Float) { s.value = s.value.copy(speechRate = rate) }
    override suspend fun setSessionMinutes(minutes: Int) { s.value = s.value.copy(sessionMinutes = minutes) }
    override suspend fun setSoundEffectsEnabled(enabled: Boolean) = Unit
    override suspend fun setHapticsEnabled(enabled: Boolean) = Unit
    override suspend fun setUpdateAvailable(version: String) = Unit
    override suspend fun finishLesson(track: LessonTrack, number: Int) {
        s.value = s.value.copy(lessonsDone = s.value.lessonsDone.finishing(track, number))
    }
    override suspend fun setSchoolLevel(profileId: Long, level: SchoolLevel) {
        s.value = s.value.copy(schoolLevels = s.value.schoolLevels + (profileId to level))
    }
    override suspend fun updateProgramme(profileId: Long, change: (CustomProgramme) -> CustomProgramme) {
        s.value = s.value.copy(programmes = s.value.programmes + (profileId to change(s.value.programmes[profileId] ?: CustomProgramme())))
    }
    override suspend fun setPlayRule(rule: PlayRule) { s.value = s.value.copy(playRule = rule) }
    override suspend fun setIconSleeps(sleeps: Boolean) { s.value = s.value.copy(iconSleeps = sleeps) }
    override suspend fun setAdviceSeen(mark: String) { s.value = s.value.copy(adviceSeen = mark) }
    val playTimes = mutableMapOf<Long, PlayTime>()
    override suspend fun playTime(profileId: Long): PlayTime = playTimes[profileId] ?: PlayTime()
    override suspend fun setPlayTime(profileId: Long, time: PlayTime) { playTimes[profileId] = time }
}

internal class S1RecordingVoice : Voice {
    override val engineInfo: StateFlow<VoiceEngineInfo> =
        MutableStateFlow(VoiceEngineInfo()).asStateFlow()
    val speakingState = MutableStateFlow(false)
    override val speaking: StateFlow<Boolean> = speakingState.asStateFlow()
    override val activeItemId: StateFlow<String?> = MutableStateFlow<String?>(null).asStateFlow()
    override val lastSource: StateFlow<VoiceSource> = MutableStateFlow(VoiceSource.NONE).asStateFlow()
    override val speechRate: StateFlow<Float> = MutableStateFlow(0.85f).asStateFlow()
    val plays = mutableListOf<Pair<VoiceItem, PlaybackMode>>()

    /** Vrai : chaque phrase dure jusqu'à ce que le test remette [speakingState] à faux. */
    var holdsSpeech = false
    var unknownNames = emptySet<String>()
    override fun knows(name: String): Boolean = name !in unknownNames
    override fun prepare() = Unit
    override fun refreshStatus() = Unit
    override fun setSpeechRate(rate: Float) = Unit
    override fun play(item: VoiceItem, mode: PlaybackMode) {
        if (mode == PlaybackMode.SPEECH) RecordedVoice.check(item.spoken)
        plays.add(item to mode)
        if (holdsSpeech) speakingState.value = true
    }
    override fun stop() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class Step1SessionViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun masteringAll9KeysUnlocksDoor2AndNeverRevokesKey() = runTest {
        val profiles = S1FakeProfiles()
        val progress = S1FakeProgress()
        val settings = S1FakeSettings()
        val voice = S1RecordingVoice()

        val now = 100L * SpacedReview.DAY_MS
        // Pré-remplit les 8 premières clés maîtrisées + 's' à 2 jours sur 3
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
        assertTrue("La voix doit jouer une consigne", voice.plays.isNotEmpty())
        val first = vm.state.value.session!!.current!!
        assertEquals(listOf("s"), first.targetGraphemeIds)

        // Réussit l'exercice sur 's' -> 3e jour -> clé gagnée -> porte 2 débloquée !
        vm.onChoiceSelected("s")
        advanceUntilIdle()
        assertEquals(2, profiles.list.value.first().unlockedUpToStep)
        val savedS = progress.graphemes.value.first { it.graphemeId == "s" }
        assertTrue("La clé 's' doit être maîtrisée", savedS.masteredAt > 0L)

        // Même si l'enfant fait 3 erreurs plus tard sur une clé acquise, masteredAt reste intact.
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
        val profiles = S1FakeProfiles()
        val progress = S1FakeProgress()
        var now = 100L * SpacedReview.DAY_MS
        val vm = StepSessionViewModel(profiles, progress, S1FakeSettings(), S1RecordingVoice(), SLATE, clockMs = { now })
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

    /** Les parents reviennent à une étape dont toutes les clés sont gagnées : une bonne réponse ne défait pas leur choix. */
    @Test
    fun theStepChosenByTheParentsHolds() = runTest {
        val profiles = S1FakeProfiles()
        profiles.list.value = listOf(ChildProfile(1L, "Lina", "avatar_renard", 1000L, unlockedUpToStep = 3))
        val progress = S1FakeProgress()
        for (step in 1..3) for (id in Progression.stepOf(step).graphemeIds) progress.saveGrapheme(GraphemeProgress(1L, id, successDays = 3, lastSuccessDay = 118L, masteredAt = 1L))
        val vm = StepSessionViewModel(profiles, progress, S1FakeSettings(), S1RecordingVoice(), SLATE, clockMs = { 120L * SpacedReview.DAY_MS })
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
        val profiles = S1FakeProfiles()
        profiles.list.value = listOf(ChildProfile(1L, "Lina", "avatar_renard", 1000L, unlockedUpToStep = 3))
        val progress = S1FakeProgress()
        val settings = S1FakeSettings()
        val voice = S1RecordingVoice()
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
        assertTrue("La dernière clé due de l'étape 3 ($lastGid) doit passer en premier", lastGid in first.targetGraphemeIds)

        vm.onChoiceSelected(lastGid)
        advanceUntilIdle()
        assertEquals(4, profiles.list.value.first().unlockedUpToStep)
        assertTrue(progress.graphemes.value.first { it.graphemeId == lastGid }.masteredAt > 0L)
        collectJob.cancel()
    }

    @Test
    fun silentHPlaysTtsExplanationNotClipOnly() = runTest {
        val profiles = S1FakeProfiles()
        val progress = S1FakeProgress()
        val settings = S1FakeSettings()
        val voice = S1RecordingVoice()
        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE)
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        vm.playLetterName("h")
        advanceUntilIdle()
        assertTrue("La voix doit expliquer le h muet", voice.plays.isNotEmpty())
        val (item, mode) = voice.plays.last()
        assertEquals(PlaybackMode.SPEECH, mode)
        assertTrue("Le texte doit mentionner hache et la lettre muette : ${item.spoken}", item.spoken.contains("hache") && item.spoken.contains("muette"))
        collectJob.cancel()
    }

    @Test
    fun contextualTileTapResolvesGraphemeAndWordOverrides() = runTest {
        val profiles = S1FakeProfiles()
        val progress = S1FakeProgress()
        val settings = S1FakeSettings()
        val voice = S1RecordingVoice()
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
        voice.plays.clear()
        vm.onTileTapped("c")
        runCurrent()
        assertTrue("${voice.plays}", voice.plays.isEmpty())

        // SyllableBuild : ez de "nez" -> « hé »
        val sylNez = StepContent.syllableByWritten.getValue("nez")
        vm.startSessionForTest(
            SessionMode.SYLLABLES,
            listOf(Exercise.SyllableBuild("sb_nez", sylNez, listOf("n", "ez", "a", "m"))),
            step = 5,
        )
        vm.onTileTapped("ez")
        advanceUntilIdle()
        assertEquals(PlaybackMode.SPEECH, voice.plays.last().second)
        assertEquals("son_e_aigu", voice.plays.last().first.clipKey)
        assertEquals("hé", voice.plays.last().first.spoken)

        // WordBuildSyllables : wa de "wagon" -> TTS "va"
        vm.startSessionForTest(
            SessionMode.WORDS,
            listOf(Exercise.WordBuildSyllables("wb_wagon", "wagon", listOf("wa", "gon", "ma", "la"))),
            step = 6,
        )
        vm.onTileTapped("wa")
        advanceUntilIdle()
        assertEquals(PlaybackMode.SPEECH, voice.plays.last().second)
        assertEquals("va", voice.plays.last().first.spoken)

        // WordBuildSyllables : î de "ile" -> « i »
        vm.startSessionForTest(
            SessionMode.WORDS,
            listOf(Exercise.WordBuildSyllables("wb_ile", "ile", listOf("î", "le", "ma", "la"))),
            step = 1,
        )
        vm.onTileTapped("î")
        advanceUntilIdle()
        assertEquals(PlaybackMode.SPEECH, voice.plays.last().second)
        assertEquals("son_i", voice.plays.last().first.clipKey)
        assertEquals("i", voice.plays.last().first.spoken)
        collectJob.cancel()
    }

    @Test
    fun autoAdvanceWaitsForVoiceCompletion() = runTest {
        val profiles = S1FakeProfiles()
        val progress = S1FakeProgress()
        val settings = S1FakeSettings()
        val voice = S1RecordingVoice()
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
        val profiles = S1FakeProfiles()
        val progress = S1FakeProgress()
        val settings = S1FakeSettings()
        val voice = S1RecordingVoice()
        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE)
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        val ex = Exercise.WordOddOneOut("odd_l", "l", "pomme", listOf("lapin", "lit", "pomme"))
        vm.startSessionForTest(SessionMode.WORDS, listOf(ex), step = 1)
        vm.repeatCurrent()
        advanceUntilIdle()

        val spoken = voice.plays.map { it.first.spoken }
        val expected = listOf("lapin", "lit", "pomme", "Deux mots commencent pareil.", "Touche l'image qui ne commence pas pareil !")
        assertTrue("Les mots sans article, puis la question : $spoken", spoken.windowed(expected.size).any { it == expected })
        assertFalse("« Lapin » ne commence pas par « aile »", "aile" in spoken)
        collectJob.cancel()
    }

    @Test
    fun wordMatchFirstMistakeScaffoldsFirstSyllableOnly() = runTest {
        val profiles = S1FakeProfiles()
        val progress = S1FakeProgress()
        val settings = S1FakeSettings()
        val voice = S1RecordingVoice()
        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE)
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        val ex = Exercise.WordMatchPicture("wm_lama", "lama", listOf("lama", "ami", "ile"))
        vm.startSessionForTest(SessionMode.WORDS, listOf(ex), step = 1)
        vm.onChoiceSelected("ami")
        advanceUntilIdle()

        val spoken = voice.plays.map { it.first.spoken }
        assertTrue("Doit donner la première syllabe 'la' : $spoken", spoken.any { it.equals("la", ignoreCase = true) })
        assertTrue("Ne doit pas révéler le mot entier 'lama' : $spoken", spoken.none { it.contains("lama", ignoreCase = true) })
        collectJob.cancel()
    }

    @Test
    fun playWordSyllableResolvesContextualOverride() = runTest {
        val profiles = S1FakeProfiles()
        val progress = S1FakeProgress()
        val settings = S1FakeSettings()
        val voice = S1RecordingVoice()
        val vm = StepSessionViewModel(profiles, progress, settings, voice, SLATE)
        val collectJob = backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()

        vm.playWordSyllable("maison", "son")
        advanceUntilIdle()
        assertEquals(PlaybackMode.SPEECH, voice.plays.last().second)
        assertEquals("zon", voice.plays.last().first.spoken)
        collectJob.cancel()
    }
}

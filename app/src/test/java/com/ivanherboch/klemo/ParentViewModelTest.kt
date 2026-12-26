package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Standing
import com.ivanherboch.klemo.data.AppUpdates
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
import com.ivanherboch.klemo.feature.parent.ParentViewModel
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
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

private class FakeProfileRepo : ProfileRepository {
    private var nextId = 1L
    private val list = MutableStateFlow<List<ChildProfile>>(emptyList())
    override val profiles: Flow<List<ChildProfile>> = list
    override suspend fun create(name: String, avatarId: String, leftHanded: Boolean, nowMs: Long): Long {
        val id = nextId++
        list.value = list.value + ChildProfile(id, name, avatarId, nowMs, leftHanded = leftHanded)
        return id
    }
    override suspend fun edit(id: Long, name: String, avatarId: String, leftHanded: Boolean) {
        list.value = list.value.map { if (it.id == id) it.copy(name = name, avatarId = avatarId, leftHanded = leftHanded) else it }
    }
    override suspend fun setUnlockedStep(id: Long, step: Int) {
        list.value = list.value.map { if (it.id == id) it.copy(unlockedUpToStep = step) else it }
    }
    override suspend fun delete(id: Long) {
        list.value = list.value.filterNot { it.id == id }
    }
}

private class FakeProgressRepo : ProgressRepository {
    private val g = MutableStateFlow<List<GraphemeProgress>>(emptyList())
    private val w = MutableStateFlow<List<WordProgress>>(emptyList())
    override fun observeGraphemes(profileId: Long): Flow<List<GraphemeProgress>> = g.map { l -> l.filter { it.profileId == profileId } }
    override fun observeWords(profileId: Long): Flow<List<WordProgress>> = w.map { l -> l.filter { it.profileId == profileId } }
    val s = MutableStateFlow<List<SkillProgress>>(emptyList())
    val games = MutableStateFlow<List<PlayedGame>>(emptyList())
    override fun observeGames(profileId: Long, sinceMs: Long): Flow<List<PlayedGame>> = games.map { l -> l.filter { it.profileId == profileId && it.playedAt >= sinceMs } }
    override suspend fun saveGame(game: PlayedGame) { games.value += game }
    override fun observeSkills(profileId: Long): Flow<List<SkillProgress>> = s.map { l -> l.filter { it.profileId == profileId } }
    override suspend fun saveSkill(progress: SkillProgress) { s.value = s.value + progress }
    override suspend fun saveGrapheme(progress: GraphemeProgress) { g.value = g.value + progress }
    override suspend fun markWordRead(profileId: Long, wordId: String, nowMs: Long) {
        w.value = w.value + WordProgress(profileId, wordId, 1, nowMs)
    }
}

private class FakeSettingsRepo : SettingsRepository {
    private val s = MutableStateFlow(KlemoSettings())
    override val settings: Flow<KlemoSettings> = s
    override suspend fun setActiveProfileId(id: Long) { s.value = s.value.copy(activeProfileId = id) }
    override suspend fun setLetterStyle(style: LetterStyle) { s.value = s.value.copy(letterStyle = style) }
    override suspend fun setSpeechRate(rate: Float) { s.value = s.value.copy(speechRate = rate) }
    override suspend fun setSessionMinutes(minutes: Int) { s.value = s.value.copy(sessionMinutes = minutes) }
    override suspend fun setSoundEffectsEnabled(enabled: Boolean) { s.value = s.value.copy(soundEffectsEnabled = enabled) }
    override suspend fun setHapticsEnabled(enabled: Boolean) { s.value = s.value.copy(hapticsEnabled = enabled) }
    override suspend fun setUpdateAvailable(version: String) {
        s.value = s.value.copy(updateAvailable = version)
    }
    override suspend fun finishLesson(track: LessonTrack, number: Int) = Unit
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

private class DummyVoice : Voice {
    override val engineInfo: StateFlow<VoiceEngineInfo> = MutableStateFlow(VoiceEngineInfo()).asStateFlow()
    override val speaking: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()
    override val activeItemId: StateFlow<String?> = MutableStateFlow<String?>(null).asStateFlow()
    override val lastSource: StateFlow<VoiceSource> = MutableStateFlow(VoiceSource.NONE).asStateFlow()
    override val speechRate: StateFlow<Float> = MutableStateFlow(0.85f).asStateFlow()
    val spoken = mutableListOf<String>()
    override fun prepare() = Unit
    override fun refreshStatus() = Unit
    var rate = 0f
    override fun setSpeechRate(rate: Float) { this.rate = rate }
    override fun play(item: VoiceItem, mode: PlaybackMode) {
        spoken.add(item.spoken)
    }
    override fun stop() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class ParentViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun profileSettingsAndManualUpdateCheckWork() = runTest {
        val profiles = FakeProfileRepo()
        val progress = FakeProgressRepo()
        val settings = FakeSettingsRepo()
        val voice = DummyVoice()
        val updates = AppUpdates("0.2.0") {
            """{"tag_name":"v0.3.0","body":"","assets":[{"name":"Klemo-0.3.0.apk","browser_download_url":"https://x/k.apk"}]}"""
        }
        val vm = ParentViewModel(profiles, progress, settings, voice, updates)
        val job = backgroundScope.launch { vm.state.collect() }

        vm.addProfile("Lina", "avatar_renard", SchoolLevel.GRANDE, leftHanded = false)
        advanceUntilIdle()
        assertEquals("Lina", vm.state.value.activeProfile?.name)

        vm.setUnlockedStep(3)
        vm.setLetterStyle(LetterStyle.CURSIVE)
        vm.setSessionMinutes(10)
        vm.testVoice()
        vm.checkForUpdates()
        advanceUntilIdle()

        assertEquals(3, vm.state.value.activeProfile?.unlockedUpToStep)
        assertEquals(LetterStyle.CURSIVE, vm.state.value.settings.letterStyle)
        assertEquals(10, vm.state.value.settings.sessionMinutes)
        assertTrue(voice.spoken.isNotEmpty())
        assertEquals("Version 0.3.0 disponible.", vm.state.value.updateStatus)
        assertEquals("0.3.0", settings.settings.first().updateAvailable)

        // Le banc d'écoute a changé la vitesse pour ses essais : en sortir rend à Léo celle des parents.
        vm.setSpeechRate(1.15f)
        advanceUntilIdle()
        voice.setSpeechRate(0.7f)
        vm.restoreSpeechRate()
        assertEquals(1.15f, voice.rate)
        job.cancel()
    }

    private fun ParentViewModel.programme() = state.value.settings.programmeOf(state.value.activeProfile)

    /** Un conseil se signale une fois sur le cadenas, ne change rien de lui-même, et se suit d'un appui. */
    @Test
    fun adviceIsShownOnceAndOnlyParentsApplyIt() = runTest {
        val progress = FakeProgressRepo()
        val vm = ParentViewModel(FakeProfileRepo(), progress, FakeSettingsRepo(), DummyVoice(), AppUpdates("0.2.0") { "" })
        backgroundScope.launch { vm.state.collect() }
        vm.addProfile("Lina", "avatar_renard", SchoolLevel.MOYENNE, leftHanded = false)
        advanceUntilIdle()
        assertEquals(null, vm.state.value.news)

        progress.s.value = listOf(SkillProgress(1L, "ms", Skill.COMPARE.id, difficulty = 0, recent = "ss"))
        advanceUntilIdle()
        val advice = Advice.Focus(listOf(Skill.COMPARE))
        assertEquals(advice, vm.state.value.advice)
        assertEquals("un conseil à lire", vm.state.value.news)
        assertEquals("rien n'est appliqué sans les parents", emptySet<Skill>(), vm.programme())

        vm.markAdviceSeen()
        advanceUntilIdle()
        assertEquals("lu : plus de signal", null, vm.state.value.news)
        assertEquals("mais il reste dans l'espace parents", advice, vm.state.value.advice)

        vm.follow(advice)
        advanceUntilIdle()
        assertEquals(setOf(Skill.COMPARE), vm.programme())

        progress.s.value = listOf(SkillProgress(1L, "ms", Skill.COMPARE.id, difficulty = 2, recent = "aaaa", acquiredAt = 5L))
        advanceUntilIdle()
        assertEquals(Advice.FullProgramme, vm.state.value.advice)
        vm.follow(Advice.FullProgramme)
        advanceUntilIdle()
        assertEquals(emptySet<Skill>(), vm.programme())

        vm.follow(Advice.GoUp(SchoolLevel.GRANDE))
        vm.setPlayRule(PlayRule(playMinutes = 20))
        advanceUntilIdle()
        assertEquals(SchoolLevel.GRANDE, vm.state.value.settings.levelOf(vm.state.value.activeProfile))
        assertEquals(PlayRule(playMinutes = 20), vm.state.value.settings.playRule)
    }

    /** Les parents voient ce qui concerne la classe actuelle de l'enfant, et rien d'un jeu disparu. */
    @Test
    fun parentsSeeWhatIsAcquiredInTheCurrentClass() = runTest {
        val progress = FakeProgressRepo()
        val now = 100 * SpacedReview.DAY_MS
        val vm = ParentViewModel(FakeProfileRepo(), progress, FakeSettingsRepo(), DummyVoice(), AppUpdates("0.2.0") { "" }, clockMs = { now })
        backgroundScope.launch { vm.state.collect() }
        backgroundScope.launch { vm.report.collect() }
        vm.addProfile("Lina", "avatar_renard", SchoolLevel.MOYENNE, leftHanded = false)
        advanceUntilIdle()
        val child = vm.state.value.activeProfile!!.id
        val young = SchoolLevel.MOYENNE.id
        progress.saveSkill(SkillProgress(child, young, "shape", difficulty = 2, streak = 3))
        progress.saveSkill(SkillProgress(child, young, "letter", difficulty = 0))
        progress.saveSkill(SkillProgress(child, young, "jeu disparu"))
        progress.saveSkill(SkillProgress(child, SchoolLevel.GRANDE.id, "calculate"))
        progress.saveGame(PlayedGame(profileId = child, schoolLevel = young, skillId = "shape", playedAt = now - 1_000L, seconds = 40, outcome = "a", item = "carré"))
        progress.saveGame(PlayedGame(profileId = child, schoolLevel = young, skillId = "shape", playedAt = now - 70 * SpacedReview.DAY_MS, seconds = 40, outcome = "a", item = "rond"))
        progress.saveGame(PlayedGame(profileId = child + 1, schoolLevel = young, skillId = "shape", playedAt = now - 1_000L, seconds = 40, outcome = "a", item = "carré"))
        advanceUntilIdle()
        fun met() = vm.report.value!!.skills.filter { it.state != null }.associate { it.skill to it.standing }
        assertEquals(mapOf(Skill.LETTER to Standing.WEAK, Skill.SHAPE to Standing.ACQUIRED), met())
        assertEquals("ses jeux récents, et les siens seulement", 1, vm.report.value!!.games)
        assertEquals(1, vm.report.value!!.minutes)

        vm.setSchoolLevel(SchoolLevel.GRANDE)
        advanceUntilIdle()
        assertEquals(mapOf(Skill.CALCULATE to Standing.GROWING), met())
    }

    /** En grande section, l'étape 3 attend le CP : si les sons sont tous acquis, elle s'ouvre en y entrant, et une seule fois. */
    @Test
    fun aNewClassOpensTheStepItWasHoldingBack() = runTest {
        val progress = FakeProgressRepo()
        val vm = ParentViewModel(FakeProfileRepo(), progress, FakeSettingsRepo(), DummyVoice(), AppUpdates("0.2.0") { "" })
        backgroundScope.launch { vm.state.collect() }
        vm.addProfile("Lina", "avatar_renard", SchoolLevel.GRANDE, leftHanded = false)
        advanceUntilIdle()
        fun lina() = vm.state.value.activeProfile!!
        vm.setUnlockedStep(2)
        advanceUntilIdle()
        vm.setSchoolLevel(SchoolLevel.CP)
        advanceUntilIdle()
        assertEquals("il manque des sons", 2, lina().unlockedUpToStep)

        vm.setSchoolLevel(SchoolLevel.GRANDE)
        advanceUntilIdle()
        for (id in Progression.stepOf(2).graphemeIds) progress.saveGrapheme(GraphemeProgress(lina().id, id, successDays = 3, masteredAt = 1L))
        vm.editProfile(lina().id, "Lina", "avatar_renard", SchoolLevel.CP, leftHanded = false)
        advanceUntilIdle()
        assertEquals(3, lina().unlockedUpToStep)

        vm.setUnlockedStep(2)
        advanceUntilIdle()
        vm.editProfile(lina().id, "Lina-Rose", "avatar_renard", SchoolLevel.CP, leftHanded = false)
        advanceUntilIdle()
        assertEquals("le choix des parents tient", 2, lina().unlockedUpToStep)
    }

    /** Les leçons choisies restent notées quand on revient au programme de la classe, et chaque enfant a les siennes. */
    @Test
    fun parentsChooseTheLessonsOfEachChild() = runTest {
        val vm = ParentViewModel(FakeProfileRepo(), FakeProgressRepo(), FakeSettingsRepo(), DummyVoice(), AppUpdates("0.2.0") { "" })
        backgroundScope.launch { vm.state.collect() }
        vm.addProfile("Lina", "avatar_renard", SchoolLevel.MOYENNE, leftHanded = false)
        advanceUntilIdle()
        fun programme() = vm.state.value.settings.run { programmeOf(vm.state.value.activeProfile) }
        assertEquals("D'office : le programme de la classe", emptySet<Skill>(), programme())
        assertFalse(vm.state.value.hasChosenLessons)

        vm.setProgrammeActive(true)
        vm.chooseLessons(listOf(Skill.SHAPE, Skill.PATTERN, Skill.WEEK), true)
        vm.chooseLessons(listOf(Skill.PATTERN), false)
        advanceUntilIdle()
        assertEquals(setOf(Skill.SHAPE, Skill.WEEK), programme())
        vm.setProgrammeActive(false)
        advanceUntilIdle()
        assertEquals(emptySet<Skill>(), programme())
        assertTrue("mises de côté, une autre leçon les remplacerait : la fiche le dit", vm.state.value.hasChosenLessons)
        vm.setProgrammeActive(true)
        advanceUntilIdle()
        assertEquals("Rien n'est à refaire", setOf(Skill.SHAPE, Skill.WEEK), programme())

        val lina = vm.state.value.activeProfile!!.id
        vm.addProfile("Sacha", "avatar_lapin", SchoolLevel.GRANDE, leftHanded = false)
        advanceUntilIdle()
        assertTrue(vm.state.value.activeProfile!!.id != lina)
        assertEquals(emptySet<Skill>(), programme())
    }

    @Test
    fun downloadUpdateWorksAndReportsProgress() = runTest {
        val profiles = FakeProfileRepo()
        val progress = FakeProgressRepo()
        val settings = FakeSettingsRepo()
        val voice = DummyVoice()
        val updates = AppUpdates("0.4.1") {
            """{"tag_name":"v0.5.0","html_url":"https://github.com/ivanherboch/klemo/releases/tag/v0.5.0","body":"## Klémo 0.5.0\n- Grand menu graphique","assets":[{"name":"Klemo-0.5.0.apk","browser_download_url":"https://github.com/ivanherboch/klemo/releases/download/v0.5.0/Klemo-0.5.0.apk"}]}"""
        }
        val cacheDir = kotlin.io.path.createTempDirectory("klemo_dl_test").toFile()
        try {
            var downloadedCalled = false
            val vm = ParentViewModel(profiles, progress, settings, voice, updates) { _, dest, onProg ->
                downloadedCalled = true
                dest.parentFile?.mkdirs()
                onProg(50L, 100L)
                dest.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00))
                onProg(100L, 100L)
                dest
            }
            val job = backgroundScope.launch { vm.state.collect() }

            vm.checkForUpdates()
            advanceUntilIdle()
            assertEquals("0.5.0", vm.state.value.updateRelease?.version)

            var readyFile: java.io.File? = null
            vm.downloadUpdate(cacheDir) { readyFile = it }
            advanceUntilIdle()

            assertTrue(downloadedCalled)
            assertTrue(readyFile != null && readyFile!!.isFile)
            assertEquals(readyFile!!.absolutePath, vm.state.value.downloadedApkPath)
            assertEquals(1f, vm.state.value.downloadProgress)
            assertEquals("Klémo 0.5.0 téléchargé, prêt à installer.", vm.state.value.updateStatus)
            job.cancel()
        } finally {
            cacheDir.deleteRecursively()
        }
    }
}

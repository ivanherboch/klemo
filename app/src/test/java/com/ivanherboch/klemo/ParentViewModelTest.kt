package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Standing
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.PlayedGame
import com.ivanherboch.klemo.data.SkillProgress
import com.ivanherboch.klemo.feature.parent.ParentViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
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

@OptIn(ExperimentalCoroutinesApi::class)
@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class ParentViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun profileSettingsAndManualUpdateCheckWork() = runTest {
        val profiles = FakeProfiles(emptyList())
        val progress = FakeProgress()
        val settings = FakeSettings(KlemoSettings())
        val voice = FakeVoice()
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
        assertTrue(voice.heard.isNotEmpty())
        assertEquals("Version 0.3.0 disponible.", vm.state.value.updateStatus)
        assertEquals("0.3.0", settings.settings.first().updateAvailable)

        vm.setSpeechRate(1.15f)
        advanceUntilIdle()
        assertEquals(1.15f, settings.settings.first().children.getValue(vm.state.value.activeProfile!!.id).speechRate)
        job.cancel()
    }

    /** Deux enfants de deux classes : ce qu'on règle pour l'un ne change rien pour l'autre. */
    @Test
    fun everyChildHasItsOwnSettings() = runTest {
        val vm = ParentViewModel(FakeProfiles(emptyList()), FakeProgress(), FakeSettings(KlemoSettings()), FakeVoice(), AppUpdates("0.2.0") { error("pas d'internet") })
        backgroundScope.launch { vm.state.collect() }
        vm.addProfile("Lina", "avatar_renard", SchoolLevel.PETITE, leftHanded = false)
        advanceUntilIdle()
        val lina = vm.state.value.activeProfile!!.id
        val before = vm.state.value.settings
        vm.addProfile("Sacha", "avatar_ours", SchoolLevel.CP, leftHanded = false)
        advanceUntilIdle()
        vm.setLetterStyle(LetterStyle.CURSIVE)
        vm.setSessionMinutes(15)
        vm.setSpeechRate(1.15f)
        vm.setPlayRule(PlayRule(playMinutes = 20, restMinutes = PlayRule.UNTIL_TOMORROW))
        advanceUntilIdle()
        fun shown() = vm.state.value.settings.let { listOf(it.letterStyle, it.sessionMinutes, it.speechRate, it.playRule) }
        val sacha = shown()
        assertEquals(listOf(LetterStyle.CURSIVE, 15, 1.15f, PlayRule(20, PlayRule.UNTIL_TOMORROW)), sacha)

        val his = vm.state.value.activeProfile!!.id
        vm.watch(lina)
        advanceUntilIdle()
        assertEquals(before.let { listOf(it.letterStyle, it.sessionMinutes, it.speechRate, it.playRule) }, shown())
        vm.watch(his)
        advanceUntilIdle()
        assertEquals(sacha, shown())
    }

    /** Lire le suivi de l'un pendant la pause de l'autre ne doit pas rendre l'écran au premier venu : regarder, régler ou ajouter un enfant ne change jamais qui joue. */
    @Test
    fun lookingAtAChildDoesNotChangeWhoPlays() = runTest {
        val family = List(2) { ChildProfile(it + 1L, listOf("Lina", "Sacha")[it], "avatar_renard", it.toLong()) }
        val settings = FakeSettings(KlemoSettings(activeProfileId = 1L))
        val vm = ParentViewModel(FakeProfiles(family), FakeProgress(), settings, FakeVoice(), AppUpdates("0.2.0") { error("pas d'internet") })
        backgroundScope.launch { vm.state.collect() }
        fun names() = vm.state.value.run { activeProfile?.name to playing?.name }
        advanceUntilIdle()
        assertEquals("Lina" to "Lina", names())
        vm.watch(2L)
        advanceUntilIdle()
        vm.setSessionMinutes(15)
        advanceUntilIdle()
        assertEquals("Sacha" to "Lina", names())
        assertEquals("réglé pour Sacha seulement", listOf(null, 15), listOf(1L, 2L).map { settings.settings.value.children[it]?.sessionMinutes })
        vm.addProfile("Noé", "avatar_ours", SchoolLevel.PETITE, leftHanded = false)
        advanceUntilIdle()
        assertEquals("Noé" to "Lina", names())
        vm.watch(null)
        advanceUntilIdle()
        assertEquals("en partant", "Lina" to "Lina", names())
        assertEquals(1L, settings.settings.value.activeProfileId)

        vm.watch(2L)
        vm.playAs(2L)
        advanceUntilIdle()
        assertEquals("il faut le demander", "Sacha" to "Sacha", names())
        assertEquals(2L, settings.settings.value.activeProfileId)
    }

    /** « Confort de lecture » et « Répondre sans attendre » : éteints au départ, un enfant à la fois ; le confort l'emporte, et jamais avant la grande section. */
    @Test
    fun paceIsChosenForOneChild() = runTest {
        val vm = ParentViewModel(FakeProfiles(emptyList()), FakeProgress(), FakeSettings(KlemoSettings()), FakeVoice(), AppUpdates("0.2.0") { error("pas d'internet") })
        backgroundScope.launch { vm.state.collect() }
        vm.addProfile("Sacha", "avatar_ours", SchoolLevel.CP, leftHanded = false)
        advanceUntilIdle()
        fun now() = vm.state.value.settings
        assertEquals(false to false, now().readingComfort to now().fastMode)
        vm.setFastMode(true)
        advanceUntilIdle()
        assertEquals(listOf(false, false, true, true), SchoolLevel.entries.map(now()::isFast))
        vm.setReadingComfort(true)
        advanceUntilIdle()
        assertEquals("On prend son temps", listOf(false, false, false, false), SchoolLevel.entries.map(now()::isFast))
        vm.addProfile("Lina", "avatar_renard", SchoolLevel.PETITE, leftHanded = false)
        advanceUntilIdle()
        assertEquals("Rien ne change pour un autre enfant", false to false, now().readingComfort to now().fastMode)
    }

    /** Supprimer cache l'enfant, et un autre prend sa place ; le récupérer le ramène ; l'effacer est sans retour. */
    @Test
    fun aDeletedChildCanComeBack() = runTest {
        val vm = ParentViewModel(FakeProfiles(emptyList()), FakeProgress(), FakeSettings(KlemoSettings()), FakeVoice(), AppUpdates("0.2.0") { "" }, clockMs = { 5_000L })
        backgroundScope.launch { vm.state.collect() }
        vm.addProfile("Lina", "avatar_renard", SchoolLevel.MOYENNE, leftHanded = false)
        vm.addProfile("Sacha", "avatar_lapin", SchoolLevel.GRANDE, leftHanded = true)
        advanceUntilIdle()
        val sacha = vm.state.value.activeProfile!!
        assertEquals("Sacha", sacha.name)

        vm.deleteProfile(sacha.id)
        advanceUntilIdle()
        assertEquals("Lina", vm.state.value.activeProfile?.name)
        assertEquals(listOf(sacha.copy(deletedAt = 5_000L)), vm.state.value.deletedProfiles)

        vm.recoverProfile(sacha.id)
        advanceUntilIdle()
        assertEquals("il retrouve sa place et sa classe", sacha to SchoolLevel.GRANDE, vm.state.value.activeProfile to vm.state.value.settings.levelOf(sacha))
        assertEquals(emptyList<ChildProfile>(), vm.state.value.deletedProfiles)

        vm.deleteProfile(sacha.id)
        vm.eraseProfile(sacha.id)
        advanceUntilIdle()
        assertEquals(listOf("Lina") to emptyList<ChildProfile>(), vm.state.value.profiles.map { it.name } to vm.state.value.deletedProfiles)
    }

    private fun ParentViewModel.programme() = state.value.settings.programmeOf(state.value.activeProfile)

    /** Un conseil se signale une fois sur le cadenas, ne change rien de lui-même, et se suit d'un appui. */
    @Test
    fun adviceIsShownOnceAndOnlyParentsApplyIt() = runTest {
        val progress = FakeProgress()
        val vm = ParentViewModel(FakeProfiles(emptyList()), progress, FakeSettings(KlemoSettings()), FakeVoice(), AppUpdates("0.2.0") { "" })
        backgroundScope.launch { vm.state.collect() }
        vm.addProfile("Lina", "avatar_renard", SchoolLevel.MOYENNE, leftHanded = false)
        advanceUntilIdle()
        assertEquals(null, vm.state.value.news)

        progress.skills.value = listOf(SkillProgress(1L, "ms", Skill.COMPARE.id, difficulty = 0, recent = "ss"))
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

        progress.skills.value = listOf(SkillProgress(1L, "ms", Skill.COMPARE.id, difficulty = 2, recent = "aaaa", acquiredAt = 5L))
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
        val progress = FakeProgress()
        val now = 100 * SpacedReview.DAY_MS
        val vm = ParentViewModel(FakeProfiles(emptyList()), progress, FakeSettings(KlemoSettings()), FakeVoice(), AppUpdates("0.2.0") { "" }, clockMs = { now })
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
        val progress = FakeProgress()
        val vm = ParentViewModel(FakeProfiles(emptyList()), progress, FakeSettings(KlemoSettings()), FakeVoice(), AppUpdates("0.2.0") { "" })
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
        val vm = ParentViewModel(FakeProfiles(emptyList()), FakeProgress(), FakeSettings(KlemoSettings()), FakeVoice(), AppUpdates("0.2.0") { "" })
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
        val profiles = FakeProfiles(emptyList())
        val progress = FakeProgress()
        val settings = FakeSettings(KlemoSettings())
        val voice = FakeVoice()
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

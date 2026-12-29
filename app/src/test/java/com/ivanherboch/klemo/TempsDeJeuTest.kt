package com.ivanherboch.klemo

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Line
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.advisedPlay
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.ChildSettings
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.PlayTimesFormat
import com.ivanherboch.klemo.data.PlayTimesLeaveSettings
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.rest.PlayPlace
import com.ivanherboch.klemo.feature.rest.PlayTimeViewModel
import com.ivanherboch.klemo.feature.rest.RestNotice
import com.ivanherboch.klemo.feature.rest.TimeLeft
import java.io.File
import java.nio.file.Files
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val MINUTE = 60_000L
private const val HOUR = 60 * MINUTE
private val PARIS = ZoneId.of("Europe/Paris")

/** La limite de temps de jeu : annoncée, douce, et jamais au milieu d'un jeu ou d'une leçon. */
class TempsDeJeuTest {
    private val rule = PlayRule(playMinutes = 15, restMinutes = 60)
    private fun at(day: Int, hour: Int, minute: Int = 0) = ZonedDateTime.of(2026, 3, day, hour, minute, 0, 0, PARIS).toInstant().toEpochMilli()

    @Test
    fun aPauseLastsAsLongAsParentsDecide() {
        val from = at(10, 17, 30)
        assertEquals(from + HOUR, rule.restEnd(from, PARIS))
        val tomorrow = rule.copy(restMinutes = PlayRule.UNTIL_TOMORROW)
        assertEquals(at(11, 6), tomorrow.restEnd(from, PARIS))
        // Une nuit commencée après minuit finit le matin même.
        assertEquals(at(11, 6), tomorrow.restEnd(at(11, 0, 30), PARIS))
    }

    @Test
    fun timeAddsUpUntilARealBreak() {
        val start = at(10, 10)
        val played = PlayTime().played(9 * MINUTE, start)
        assertEquals(6 * MINUTE, played.leftMs(rule))
        // Fermer l'application ne remet rien à zéro…
        assertEquals(played, played.at(start + 20 * MINUTE, rule, PARIS))
        // … mais une vraie pause, prise tout seul, compte ; la journée, elle, continue.
        assertEquals(PlayTime(todayMs = 9 * MINUTE, todayAt = start), played.at(start + HOUR, rule, PARIS))
        assertEquals("le lendemain matin, tout recommence", PlayTime(), played.at(at(11, 6), rule, PARIS))
        assertEquals(PlayTime(), played.at(start, rule.copy(playMinutes = PlayRule.NO_LIMIT), PARIS))
    }

    /** Trois séances de dix minutes ne tiennent pas dans vingt minutes par jour : après la deuxième, Léo dort jusqu'au lendemain. */
    @Test
    fun aDayHasItsOwnLimit() {
        val nursery = SchoolLevel.PETITE.advisedPlay
        val start = at(10, 10)
        val once = PlayTime().played(10 * MINUTE, start).resting(start, nursery, PARIS)
        assertEquals("trois heures de pause", at(10, 13), once.restUntil)
        val again = once.at(at(10, 13), nursery, PARIS)
        assertFalse(again.isResting)
        assertEquals(10 * MINUTE, again.leftMs(nursery))
        val evening = at(10, 17)
        val twice = again.played(10 * MINUTE, evening).resting(evening, nursery, PARIS)
        assertEquals("la journée est finie", at(11, 6), twice.restUntil)
        assertEquals(PlayTime(), twice.at(at(11, 6), nursery, PARIS))
        // Parti de lui-même au milieu : la pause compte, mais il ne lui reste que la fin de sa journée.
        val short = again.played(6 * MINUTE, evening).at(at(10, 21), nursery, PARIS)
        assertEquals(4 * MINUTE, short.leftMs(nursery))
        // Pour quatre minutes, Léo ne se réveille pas.
        assertEquals(at(11, 6), again.played(6 * MINUTE, evening).resting(evening, nursery, PARIS).restUntil)
        // Jouer après minuit compte encore pour la veille.
        assertEquals(4 * MINUTE, short.at(at(11, 0, 30), nursery, PARIS).leftMs(nursery))
        assertEquals("sans limite pour la journée, seule la partie compte", 5 * MINUTE, again.played(10 * MINUTE, evening).leftMs(rule))
    }

    /** Plus l'enfant est petit, plus c'est court. Ce que ses parents ont choisi passe avant, sans limite cachée pour la journée. */
    @Test
    fun whatTheParentsChoseComesFirst() {
        val rules = SchoolLevel.entries.map { it.advisedPlay }
        assertEquals(rules.sortedBy { it.playMinutes }, rules)
        assertEquals(rules.sortedByDescending { it.restMinutes }, rules)
        for (advised in rules) {
            assertTrue("$advised", advised.playMinutes in PlayRule.PLAY_CHOICES && advised.restMinutes in PlayRule.REST_CHOICES && advised.dayMinutes in PlayRule.DAY_CHOICES)
        }
        fun ruleOf(his: ChildSettings?, family: PlayRule? = null) =
            KlemoSettings(schoolLevels = mapOf(1L to SchoolLevel.PETITE), familyPlay = family, children = if (his == null) emptyMap() else mapOf(1L to his)).forChild(1L).playRule
        assertEquals(SchoolLevel.PETITE.advisedPlay, ruleOf(null))
        assertEquals("un autre réglage n'y change rien", SchoolLevel.PETITE.advisedPlay, ruleOf(ChildSettings(sessionMinutes = 7)))
        assertEquals("choisi pour toute la famille, avant la 0.52", PlayRule(15, 60), ruleOf(null, family = PlayRule(15, 60)))
        assertEquals("choisi pour lui", PlayRule(20, 180), ruleOf(ChildSettings(playMinutes = 20)))
        assertEquals(PlayRule(20, 30, 45), ruleOf(ChildSettings(playMinutes = 20, restMinutes = 30, dayMinutes = 45), family = PlayRule(15, 60)))
        assertEquals("le total suit un jeu plus long", 30, SchoolLevel.PETITE.advisedPlay.playing(30).dayMinutes)
        assertEquals(20, SchoolLevel.PETITE.advisedPlay.playing(15).dayMinutes)
    }

    @Test
    fun movingTheClockDoesNotLockTheGameForDays() {
        val now = at(10, 10)
        val resting = PlayTime().resting(now, rule, PARIS)
        assertTrue(resting.at(now + 59 * MINUTE, rule, PARIS).isResting)
        assertFalse(resting.at(now + HOUR, rule, PARIS).isResting)
        val back = resting.at(now - 48 * HOUR, rule, PARIS)
        assertEquals(now - 47 * HOUR, back.restUntil)
        assertEquals(0.5f, resting.restDone(now + 30 * MINUTE), 0.001f)
    }

    /** Jusqu'à la 0.39.2, le temps de jeu était dans les réglages : la mise à jour ne réveille pas Léo, et ne touche pas au reste. */
    @Test
    fun aRestGoesOnAfterTheUpdate() = runTest {
        val folder = Files.createTempDirectory("klemo").toFile()
        val key = stringPreferencesKey("play_times")
        val other = stringPreferencesKey("letter_style")
        val before = PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder, "avant.preferences_pb") }
        before.edit { it[key] = "1:5.6.7.8"; it[other] = "script" }
        val after = PreferenceDataStoreFactory.create(migrations = listOf(PlayTimesLeaveSettings(before)), scope = backgroundScope) { File(folder, "apres.preferences_pb") }
        assertEquals(mapOf(1L to PlayTime(5L, 6L, 7L, 8L)), PlayTimesFormat.read(after.data.first()[key]))
        assertEquals("les réglages gardent le reste, et lui seul", preferencesOf(other to "script"), before.data.first())
    }

    @Test
    fun playTimesSurviveStorage() {
        val times = mapOf(1L to PlayTime(1L, 2L, 3L, 4L), 7L to PlayTime(900_000L, 1_700_000_000_000L, todayMs = 5L, todayAt = 6L))
        assertEquals(times, PlayTimesFormat.read(PlayTimesFormat.write(times)))
        assertEquals(emptyMap<Long, PlayTime>(), PlayTimesFormat.read(null))
        assertEquals(mapOf(2L to PlayTime(5L, 6L)), PlayTimesFormat.read("n'importe quoi,1:-3.0.0.0,2:5.6.0.0,3:1.2,4:1.2.3.4.5"))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TempsDeJeuViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val voice = FakeVoice()
    private val settings = FakeSettings(KlemoSettings(activeProfileId = 1L, familyPlay = PlayRule(playMinutes = 15, restMinutes = 60)))
    private var counting: Job? = null

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private fun said() = voice.heard.toList()

    /** L'enfant joue, et touche l'écran de temps en temps. */
    private fun TestScope.play(vm: PlayTimeViewModel, minutes: Double) {
        var left = (minutes * MINUTE).toLong()
        while (left > 0L) {
            vm.onTouch()
            val step = minOf(left, 20_000L)
            advanceTimeBy(step)
            left -= step
        }
        runCurrent()
    }

    private fun TestScope.open(profiles: FakeProfiles = FakeProfiles()): PlayTimeViewModel {
        val start = 1_700_000_000_000L
        val vm = PlayTimeViewModel(profiles, settings, voice, clockMs = { start + testScheduler.currentTime }, zone = PARIS)
        runCurrent()
        assertTrue(vm.state.value.loaded)
        counting = launch { vm.count() }
        runCurrent()
        return vm
    }

    private fun TestScope.close() {
        counting?.cancel()
        runCurrent()
    }

    @Test
    fun leoWarnsThenFallsAsleepAtHome() = runTest(dispatcher) {
        val vm = open()
        play(vm, 11.9)
        assertNull("rien n'est dit trop tôt", vm.state.value.notice)
        play(vm, 0.2)
        assertEquals(RestNotice.SOON, vm.state.value.notice)
        assertTrue(said().single(), said().single().startsWith("Je commence à avoir sommeil. Tu peux encore jouer un petit peu"))
        vm.acceptNotice()
        assertFalse(vm.state.value.resting)
        play(vm, 3.2)
        val state = vm.state.value
        assertTrue(state.resting && state.lampOn)
        assertTrue(said().last(), said().last().contains("Tu veux bien éteindre la lumière"))
        vm.lampOff()
        assertFalse(vm.state.value.lampOn)
        assertTrue(said().last(), said().last().contains("Quand la lune sera arrivée au soleil"))
        close()
    }

    /** Au milieu d'un jeu, le temps passé ne coupe rien : Léo l'a dit entre deux exercices, et il attend la fin. */
    @Test
    fun aGameIsNeverInterrupted() = runTest(dispatcher) {
        val vm = open()
        vm.onPlace(PlayPlace.GAME)
        play(vm, 11.0)
        assertFalse(vm.takeWarning())
        play(vm, 2.0)
        assertNull("pas de carte par-dessus le jeu", vm.state.value.notice)
        assertTrue(vm.takeWarning())
        assertFalse("une seule fois", vm.takeWarning())
        play(vm, 30.0)
        assertFalse(vm.state.value.resting)
        assertTrue(vm.isLastGame())
        assertFalse("il n'y a plus rien à ouvrir", vm.closeGame(last = true))
        assertTrue(vm.state.value.resting)
        close()
    }

    @Test
    fun theLastGameIsAnnouncedBeforeItStarts() = runTest(dispatcher) {
        val vm = open()
        play(vm, 11.0)
        var started = 0
        vm.startGame { started++ }
        assertEquals("il reste assez de temps", 1, started)
        play(vm, 1.2)
        vm.acceptNotice()
        vm.startGame { started++ }
        assertEquals("presque trois minutes : le temps d'une séance", 2, started)
        play(vm, 1.4)
        vm.startGame { started++ }
        assertEquals(RestNotice.LAST_GAME, vm.state.value.notice)
        assertEquals("Léo prévient d'abord", 2, started)
        vm.acceptNotice()
        assertEquals(3, started)
        assertTrue(vm.isLastGame())
        assertFalse(vm.closeGame(last = true))
        vm.startGame { started++ }
        assertEquals("pendant la pause, rien ne commence", 3, started)
        close()
    }

    /** Dix minutes de jeu en petite section : à mi-chemin, une nouvelle séance n'est pas encore la dernière. */
    @Test
    fun theLastGameIsNotAnnouncedHalfway() = runTest(dispatcher) {
        settings.setSchoolLevel(1L, SchoolLevel.PETITE)
        settings.setPlayRule(SchoolLevel.PETITE.advisedPlay)
        val vm = open()
        play(vm, 5.8)
        var started = 0
        vm.startGame { started++ }
        assertNull(vm.state.value.notice)
        play(vm, 1.4)
        vm.acceptNotice()
        play(vm, 1.0)
        vm.startGame { started++ }
        assertEquals("il reste près de deux minutes", 2, started)
        play(vm, 0.5)
        vm.startGame { started++ }
        assertEquals(RestNotice.LAST_GAME, vm.state.value.notice)
        close()
    }

    /** Le choix parmi toutes les leçons n'est pas un jeu : on s'y arrête à l'heure. La leçon elle-même va au bout. */
    @Test
    fun lookingAtAllTheLessonsIsNotAGame() = runTest(dispatcher) {
        val vm = open()
        play(vm, 12.2)
        vm.acceptNotice()
        play(vm, 1.4)
        var opened = 0
        vm.startGame { opened++ }
        assertEquals("ouvrir les leçons s'annonce comme un dernier jeu", RestNotice.LAST_GAME, vm.state.value.notice)
        vm.acceptNotice()
        vm.onPlace(PlayPlace.LESSON_MENU)
        vm.startGame { opened++ }
        assertNull("en choisir une autre ne le redit pas", vm.state.value.notice)
        assertEquals(2, opened)
        vm.onPlace(PlayPlace.GAME)
        play(vm, 10.0)
        assertFalse("la leçon commencée va au bout", vm.state.value.resting)
        vm.onPlace(PlayPlace.LESSON_MENU)
        advanceTimeBy(3_000L)
        assertTrue(vm.state.value.resting)
        vm.startGame { opened++ }
        assertEquals("pendant la pause, aucune leçon ne s'ouvre", 2, opened)
        close()
    }

    /** L'heure est passée : la leçon touchée ne s'ouvre pas, et Léo va dormir. */
    @Test
    fun aLessonChosenTooLateDoesNotOpen() = runTest(dispatcher) {
        val vm = open()
        play(vm, 12.2)
        vm.acceptNotice()
        vm.onPlace(PlayPlace.GAME)
        play(vm, 4.0)
        vm.onPlace(PlayPlace.LESSON_MENU)
        var opened = false
        vm.startGame { opened = true }
        assertFalse(opened)
        assertTrue(vm.state.value.resting)
        close()
    }

    /** Recommencer se propose tant qu'il reste quatre minutes, ou si les parents n'ont pas mis de limite. */
    @Test
    fun oneMoreGameNeedsFourMinutes() = runTest(dispatcher) {
        val vm = open()
        play(vm, 10.8)
        assertTrue(vm.hasTimeForMore())
        play(vm, 0.4)
        assertFalse(vm.hasTimeForMore())
        settings.setPlayRule(PlayRule(playMinutes = PlayRule.NO_LIMIT))
        runCurrent()
        assertTrue(vm.hasTimeForMore())
        close()
    }

    @Test
    fun aPageStopsWhenItIsTurned() = runTest(dispatcher) {
        val vm = open()
        vm.onPlace(PlayPlace.PAGE)
        play(vm, 12.2)
        vm.acceptNotice()
        repeat(36) {
            vm.onTouch()
            advanceTimeBy(5_000L)
        }
        assertFalse("il est encore sur sa page", vm.state.value.resting)
        var turned = false
        vm.turnPage { turned = true }
        assertFalse(turned)
        assertTrue(vm.state.value.resting)
        close()
    }

    /** Toucher l'écran sans arrêt ne repousse pas la pause sans fin. */
    @Test
    fun aRestlessFingerDoesNotPlayForever() = runTest(dispatcher) {
        val vm = open()
        vm.onPlace(PlayPlace.PAGE)
        play(vm, 12.2)
        vm.acceptNotice()
        repeat(8 * 60) {
            vm.onTouch()
            advanceTimeBy(1_000L)
        }
        assertTrue(vm.state.value.resting)
        close()
    }

    @Test
    fun theLimitIsRememberedAndTheSunWakesLeo() = runTest(dispatcher) {
        settings.playTimes[1L] = PlayTime(playedMs = 15 * MINUTE, lastAt = 1_700_000_000_000L - MINUTE)
        val vm = open()
        play(vm, 0.1)
        assertEquals("déjà joué tout à l'heure : Léo prévient quand même", RestNotice.SOON, vm.state.value.notice)
        vm.acceptNotice()
        play(vm, 1.7)
        assertTrue(vm.state.value.resting)
        assertTrue(settings.playTimes.getValue(1L).isResting)
        advanceTimeBy(30 * MINUTE)
        assertEquals(0.5f, vm.state.value.nightDone, 0.02f)
        val before = said().size
        advanceTimeBy(31 * MINUTE)
        assertFalse(vm.state.value.resting)
        assertEquals("aucun appel à revenir jouer", before, said().size)
        close()
    }

    @Test
    fun parentsCanLiftThePause() = runTest(dispatcher) {
        settings.playTimes[1L] = PlayTime(restFrom = 1_700_000_000_000L - MINUTE, restUntil = 1_700_000_000_000L + HOUR)
        val vm = open()
        assertTrue(vm.state.value.resting)
        assertFalse("la lampe est déjà éteinte", vm.state.value.lampOn)
        vm.letPlay()
        runCurrent()
        assertFalse(vm.state.value.resting)
        assertEquals("les autres appareils sauront quand", PlayTime(lastAt = 1_700_000_000_000L, todayAt = 1_700_000_000_000L), settings.playTimes.getValue(1L))
        vm.letPlay()
        runCurrent()
        assertEquals("une pause levée se note, une seule fois", mapOf(1L to listOf(1_700_000_000_000L)), settings.settings.value.pausesLifted)
        settings.setPlayRule(PlayRule(playMinutes = PlayRule.NO_LIMIT))
        runCurrent()
        play(vm, 60.0)
        assertNull(vm.state.value.notice)
        assertFalse(vm.state.value.resting)
        close()
    }

    /** Le relais entre frères et sœurs : celui dont Léo dort encore ne peut pas prendre la place, et personne n'échappe ainsi à sa propre pause. */
    @Test
    fun onlyAnAwakeChildTakesOver() = runTest(dispatcher) {
        val start = 1_700_000_000_000L
        val family = listOf("Lina", "Sacha", "Noé").mapIndexed { i, name -> ChildProfile(i + 1L, name, "avatar_renard", 1000L) }
        settings.playTimes[2L] = PlayTime(restFrom = start - MINUTE, restUntil = start + HOUR)
        val vm = open(FakeProfiles(family))
        play(vm, 3.0)
        assertEquals("ce que lit l'adulte avant de répondre", 12, vm.minutesLeft)
        vm.askWhoPlays()
        runCurrent()
        val asked = checkNotNull(vm.state.value.whoPlays)
        assertEquals(listOf(false, true, false), asked.map { it.isResting })
        vm.plays(asked[1])
        runCurrent()
        assertEquals("Sacha se repose", 1L, settings.settings.value.activeProfileId)
        assertNull("la question se referme", vm.state.value.whoPlays)
        vm.plays(asked[2])
        runCurrent()
        assertEquals(3L, settings.settings.value.activeProfileId)
        assertEquals("le temps de Lina est gardé", 3 * MINUTE, settings.playTimes.getValue(1L).playedMs)
        play(vm, 12.2)
        assertEquals("Noé a tout son temps", RestNotice.SOON, vm.state.value.notice)
        vm.acceptNotice()
        play(vm, 4.0)
        assertTrue(vm.state.value.resting)
        vm.askWhoPlays()
        runCurrent()
        assertNull("pendant la pause, il faut passer par les parents", vm.state.value.whoPlays)
        assertEquals(listOf("Lina"), vm.family().filter { !it.isResting }.map { it.child.name })
        close()
    }

    @Test
    fun anOnlyChildIsNeverAskedWhoPlays() = runTest(dispatcher) {
        val vm = open()
        vm.askWhoPlays()
        runCurrent()
        assertNull(vm.state.value.whoPlays)
        close()
    }

    /** Ce qui s'est passé sur un autre appareil : la pause suit l'enfant, le réveil aussi, et le compteur le plus récent l'emporte. */
    @Test
    fun anotherDeviceIsCaughtUp() = runTest(dispatcher) {
        val start = 1_700_000_000_000L
        val vm = open()
        play(vm, 2.0)
        val now = start + testScheduler.currentTime
        settings.playTimes[1L] = PlayTime(playedMs = 9 * MINUTE, lastAt = now - HOUR)
        vm.catchUp()
        runCurrent()
        assertEquals("plus ancien que ce qui vient d'être joué ici", 2 * MINUTE, settings.playTimes.getValue(1L).playedMs)
        settings.playTimes[1L] = PlayTime(restFrom = now - 1L, restUntil = now + HOUR)
        vm.catchUp()
        runCurrent()
        assertTrue("Léo dort déjà ailleurs", vm.state.value.resting)
        assertFalse(vm.state.value.lampOn)
        settings.playTimes[1L] = PlayTime(lastAt = now)
        vm.catchUp()
        runCurrent()
        assertFalse("réveillé ailleurs", vm.state.value.resting)
        close()
    }

    /** L'échange a lu les réglages juste avant que Léo ne s'endorme ici : sa pause ne s'efface pas. */
    @Test
    fun aPauseJustStartedIsNotLost() = runTest(dispatcher) {
        settings.playTimes[1L] = PlayTime(restFrom = 1_700_000_000_000L - MINUTE, restUntil = 1_700_000_000_000L + HOUR)
        val vm = open()
        settings.playTimes[1L] = PlayTime(playedMs = 14 * MINUTE, lastAt = 1_700_000_000_000L - 2 * MINUTE)
        vm.catchUp()
        runCurrent()
        assertTrue(vm.state.value.resting)
        assertTrue(settings.playTimes.getValue(1L).isResting)
        close()
    }

    /** Un appareil oublié sur la table ne compte pas. */
    @Test
    fun onlyRealPlayCounts() = runTest(dispatcher) {
        val vm = open()
        play(vm, 5.0)
        advanceTimeBy(40 * MINUTE)
        vm.onTouch()
        play(vm, 4.0)
        assertNull(vm.state.value.notice)
        close()
        assertTrue(settings.playTimes.getValue(1L).playedMs in 10 * MINUTE..12 * MINUTE)
    }

    @Test
    fun sleepingLeoAnswersAFewTimesThenKeepsQuiet() = runTest(dispatcher) {
        settings.playTimes[1L] = PlayTime(restFrom = 1_700_000_000_000L - MINUTE, restUntil = 1_700_000_000_000L + HOUR)
        val vm = open()
        repeat(12) { vm.askWhileAsleep() }
        assertEquals(3, said().size)
        assertTrue(said().all { it.startsWith("Chut ! Léo dort.") })
        close()
    }

    /** Un livre lu avec un parent ne prend rien sur le temps de jeu ; le reste, si. */
    @Test
    fun aBookReadTogetherDoesNotCount() = runTest(dispatcher) {
        val vm = open()
        vm.playTogether(true)
        vm.onPlace(PlayPlace.PAGE)
        vm.onShared(true)
        play(vm, 40.0)
        assertNull("Léo n'a pas sommeil", vm.state.value.notice)
        assertFalse(vm.state.value.resting)
        var turned = 0
        vm.turnPage { turned++ }
        assertEquals(1, turned)
        vm.onShared(false)
        vm.onPlace(PlayPlace.MENU)
        play(vm, 11.9)
        assertNull("les quarante minutes n'ont pas compté", vm.state.value.notice)
        play(vm, 0.2)
        assertEquals("un jeu, même à deux, compte", RestNotice.SOON, vm.state.value.notice)
        close()
    }

    /** Seul, l'enfant ne gagne rien à ouvrir un livre. */
    @Test
    fun aBookReadAloneCounts() = runTest(dispatcher) {
        val vm = open()
        vm.onPlace(PlayPlace.PAGE)
        vm.onShared(true)
        play(vm, 12.2)
        assertEquals(RestNotice.SOON, vm.state.value.notice)
        close()
    }

    /** À vingt minutes, puis toutes les dix, un petit mot pour l'adulte, qui s'en va tout seul. */
    @Test
    fun theAdultIsRemindedOfTheTime() = runTest(dispatcher) {
        val vm = open()
        vm.playTogether(true)
        vm.onShared(true)
        play(vm, 19.8)
        assertNull(vm.state.value.togetherMinutes)
        play(vm, 0.3)
        assertEquals(20, vm.state.value.togetherMinutes)
        play(vm, 0.4)
        assertNull(vm.state.value.togetherMinutes)
        play(vm, 9.6)
        assertEquals(30, vm.state.value.togetherMinutes)
        close()
    }

    /** Rien n'est retenu : une autre ouverture de Klémo, ou un autre enfant, et l'on joue seul. */
    @Test
    fun playingTogetherIsNeverRemembered() = runTest(dispatcher) {
        val family = FakeProfiles(List(2) { ChildProfile(it + 1L, "Enfant $it", "avatar_renard", it.toLong()) })
        fun opened() = PlayTimeViewModel(family, settings, voice, zone = PARIS).also { runCurrent() }
        val vm = opened()
        vm.playTogether(true)
        assertTrue(vm.isTogether)
        assertFalse(opened().isTogether)
        settings.setActiveProfileId(2L)
        runCurrent()
        assertFalse(vm.isTogether)
    }

    /** Un parent à côté laisse le temps de chercher : Léo attend deux fois et demie plus longtemps avant de répéter. */
    @Test
    fun leoIsPatientWhenAParentPlays() = runTest(dispatcher) {
        for (together in listOf(false, true)) {
            val time = object : TimeLeft {
                override fun takeWarning() = false
                override fun isLastGame() = false
                override fun hasTimeForMore() = true
                override val isTogether = together
            }
            val vm = StepSessionViewModel(FakeProfiles(), FakeProgress(), settings, voice, SLATE)
            val watching = launch { vm.state.collect {} }
            vm.startSession(SessionMode.GUIDED, 1, timeLeft = time)
            runCurrent()
            vm.startSessionForTest(SessionMode.LETTERS, listOf(Exercise.LineTrace("t", Line.LOOPS)))
            vm.repeatCurrent()
            advanceTimeBy(StepSessionViewModel.IDLE_DELAY_MS / 2)
            val before = said().size
            advanceTimeBy(StepSessionViewModel.IDLE_DELAY_MS)
            assertEquals(!together, said().size > before)
            advanceTimeBy(StepSessionViewModel.TOGETHER_DELAY_MS)
            assertTrue(said().size > before)
            vm.closeAll()
            watching.cancel()
        }
    }

    /** Dans une séance : dit une fois avant le jeu suivant ; à la fin, plus rien ne propose de rejouer. */
    @Test
    fun theSessionSaysItBetweenTwoGames() = runTest(dispatcher) {
        var warn = false
        val time = object : TimeLeft {
            override fun takeWarning() = warn.also { warn = false }
            override fun isLastGame() = true
            override fun hasTimeForMore() = true
            override val isTogether = false
        }
        val vm = StepSessionViewModel(FakeProfiles(), FakeProgress(), settings, voice, SLATE)
        val watching = launch { vm.state.collect {} }
        vm.startSession(SessionMode.GUIDED, 1, timeLeft = time)
        runCurrent()
        vm.startSessionForTest(SessionMode.LETTERS, List(2) { Exercise.LineTrace("t$it", Line.LOOPS) })
        voice.heard.clear()
        warn = true
        vm.onInteractiveCompleted()
        advanceTimeBy(5_000L)
        assertEquals(1, said().count { it.startsWith("Je commence à avoir sommeil. On finit ce jeu") })
        vm.onInteractiveCompleted()
        advanceTimeBy(5_000L)
        val session = vm.state.value.session!!
        assertTrue(session.finished && session.isLast)
        assertTrue(said().last(), said().last().contains("C'était le dernier jeu"))
        vm.closeAll()
        watching.cancel()
    }
}

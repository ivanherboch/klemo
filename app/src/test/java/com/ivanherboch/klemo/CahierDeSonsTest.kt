package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.CONFUSABLE_PAIRS
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.LessonPath
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.Reading
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.key
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.ClassSounds
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.SettingName
import com.ivanherboch.klemo.feature.parent.ParentViewModel
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Le cahier de sons de la classe : les parents cochent, Klémo suit, et quatre garde-fous évitent de perdre ou de troubler l'enfant. */
@OptIn(ExperimentalCoroutinesApi::class)
@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class CahierDeSonsTest {
    @Before fun setUp() { Dispatchers.setMain(StandardTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private val studied = "a e i o u é è ê l m r s t p n d b f v c g ch j ou on an in oi".split(" ").toSet()

    private fun TestScope.parents(level: SchoolLevel = SchoolLevel.CP): ParentViewModel {
        val vm = ParentViewModel(FakeProfiles(emptyList()), FakeProgress(), FakeSettings(KlemoSettings()), FakeVoice(), AppUpdates("0.2.0") { "" })
        backgroundScope.launch { vm.state.collect() }
        vm.addProfile("Sacha", "avatar_ours", level, leftHanded = false)
        advanceUntilIdle()
        return vm
    }

    private val ParentViewModel.reading get() = state.value.run { settings.readingOf(activeProfile) }

    // ---- Les quatre garde-fous ----

    /** Un : seulement ce qui se lit avec les sons cochés, tous, et rien de plus. */
    @Test
    fun onlyWhatTheClassHasStudiedIsRead() = runTest {
        val vm = parents()
        assertFalse("D'office : les étapes de Klémo", vm.reading.followsClass)
        vm.tickSounds(studied, true)
        advanceUntilIdle()
        val reading = vm.reading
        assertTrue(reading.followsClass)
        assertTrue(reading.words.isNotEmpty() && reading.words.all { word -> word.graphemes.all { it in studied || it.startsWith("~") || it in setOf("î", "à", "â", "û") } })
        assertTrue("« pantalon » a tous ses sons", reading.words.any { it.id == "pantalon" })
        vm.tickSounds(listOf("on"), false)
        advanceUntilIdle()
        assertTrue("Décoché : il ne se lit plus", vm.reading.words.none { it.id == "pantalon" })
        assertEquals("Le reste demeure", studied - "on", vm.state.value.settings.classSounds.studied)
    }

    /** Deux : deux sons qui se confondent, vus tous les deux en classe, ne s'opposent jamais dans un même jeu, même si Klémo les croit sus. */
    @Test
    fun soundsEasyToConfuseAreNeverOpposed() {
        val reading = Reading.withSounds(studied)
        val confused = Reading.confusedAmong(studied)
        assertTrue("$confused", confused.isNotEmpty() && confused.all { it in CONFUSABLE_PAIRS })
        val sure = studied.associateWith { GraphemeState(it, successDays = 3, masteredAt = 1L) }
        for (seed in 0 until 60) {
            val games = StepGenerator.buildSession(
                1, SessionMode.LETTERS, 10, sure, 0L, Random(seed), LessonPath(SessionMode.SYLLABLES, reading, emptyMap()).next(), LessonPath(SessionMode.WORDS, reading, emptyMap()).next(),
                level = SchoolLevel.CP, skills = allSkillsAt(Difficulty.HARD), reading = reading,
            )
            for (ex in games.filterIsInstance<Exercise.LetterListenChoose>()) for (other in ex.choices - ex.graphemeId) {
                assertTrue("${ex.graphemeId} contre $other", confused.none { setOf(it.first, it.second) == setOf(ex.graphemeId, other) })
            }
        }
    }

    /** Trois : il faut de quoi jouer. Tant que ce n'est pas le cas, l'étape de Klémo continue, et les coches restent. */
    @Test
    fun aHandfulOfSoundsIsNotEnoughYet() = runTest {
        val vm = parents()
        vm.tickSounds(listOf("a", "i", "o"), true)
        advanceUntilIdle()
        assertFalse(vm.reading.followsClass)
        assertEquals(setOf("a", "i", "o"), vm.state.value.settings.classSounds.studied)
        vm.tickSounds(studied, true)
        advanceUntilIdle()
        assertTrue(vm.reading.followsClass)
    }

    /** Quatre : on revient à l'étape de Klémo d'une touche, et l'on retrouve son cahier de même. */
    @Test
    fun goingBackToTheStepsForgetsNothing() = runTest {
        val vm = parents()
        vm.setUnlockedStep(4)
        vm.tickSounds(studied, true)
        advanceUntilIdle()
        vm.followClassSounds(false)
        advanceUntilIdle()
        assertFalse(vm.reading.followsClass)
        assertEquals(4, vm.reading.step)
        vm.followClassSounds(true)
        advanceUntilIdle()
        assertTrue(vm.reading.followsClass)
        assertEquals(studied, vm.state.value.settings.classSounds.studied)
        assertEquals("L'étape de Klémo n'a pas bougé", 4, vm.state.value.activeProfile!!.unlockedUpToStep)
    }

    // ---- À qui il sert, et où il va ----

    /** Avant d'apprendre à lire, il ne change rien ; et chaque enfant a le sien. */
    @Test
    fun itIsForOneChildWhoLearnsToRead() = runTest {
        val vm = parents()
        vm.tickSounds(studied, true)
        advanceUntilIdle()
        vm.setSchoolLevel(SchoolLevel.MOYENNE)
        advanceUntilIdle()
        assertFalse("En moyenne section, on ne lit pas encore", vm.reading.followsClass)
        vm.setSchoolLevel(SchoolLevel.CP)
        advanceUntilIdle()
        assertTrue("Rien n'est perdu", vm.reading.followsClass)
        vm.addProfile("Lina", "avatar_renard", SchoolLevel.CP, leftHanded = false)
        advanceUntilIdle()
        assertEquals(ClassSounds(), vm.state.value.settings.classSounds)
    }

    @Test
    fun itSurvivesStorageAndDamage() {
        val book = ClassSounds(setOf("a", "s:z", "ou", "er:e"), active = true)
        assertEquals(book, ClassSounds.of(book.written()))
        assertEquals(book.copy(active = false), ClassSounds.of(book.copy(active = false).written()))
        assertEquals("Un son que cette version ne connaît pas ne gêne pas les autres", ClassSounds(setOf("a"), active = true), ClassSounds.of("on.a.zz"))
        assertEquals(ClassSounds(), ClassSounds.of("n'importe quoi"))
        assertNull(ClassSounds.of(null))
    }

    /** Coché sur le téléphone, suivi sur la tablette. */
    @Test
    fun itFollowsTheChildFromOneDeviceToTheOther() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val drive = FakeDrive()
        val (phone, tablet) = listOf("telephone", "tablette").map { FamilyDevice(it, drive, scope, "0.57.0") }
        try {
            val sacha = phone.child("Sacha", 1_000L, SchoolLevel.CP)
            phone.line(SettingName.CLASSES_SOUNDS, sacha, ClassSounds(studied, active = true).written())
            phone.connect(2_000L)
            tablet.connect(3_000L)
            val his = tablet.db.profiles().all().single().id
            assertEquals("$his:${ClassSounds(studied, active = true).written()}", tablet.prefs.values[SettingName.CLASSES_SOUNDS])
        } finally {
            scope.cancel()
            listOf(phone, tablet).forEach { it.db.close() }
        }
    }

    /** Les leçons suivent le cahier : seulement celles qui se lisent, et une leçon entamée se retrouve. */
    @Test
    fun lessonsFollowTheClass() {
        val reading = Reading.withSounds(studied)
        for (mode in listOf(SessionMode.SYLLABLES, SessionMode.WORDS)) {
            val path = LessonPath(mode, reading, emptyMap())
            assertTrue("$mode : ${path.lessons.size}", path.lessons.size > 5)
            assertTrue(path.lessons.all { it.cards.size > 1 })
            val first = path.next()
            val then = LessonPath(mode, reading, mapOf(first.step to listOf(first.number))).next()
            assertTrue("Une autre leçon après la première", first.key != then.key)
            assertEquals("Elle s'ouvre avec ce que l'enfant sait lire", first.cards, Lessons.of(mode, first.key, reading).cards)
        }
    }

    // ---- Un conseil qui remplace les leçons choisies ----

    /** « Annuler » rend les leçons d'avant, tant qu'on n'a pas quitté l'Espace parents. */
    @Test
    fun followingAnAdviceCanBeUndone() = runTest {
        val vm = parents(SchoolLevel.MOYENNE)
        vm.setProgrammeActive(true)
        vm.chooseLessons(listOf(Skill.SHAPE, Skill.WEEK), true)
        advanceUntilIdle()
        val before = vm.state.value.settings.programmes
        assertFalse(vm.state.value.canUndoAdvice)
        vm.follow(Advice.Focus(listOf(Skill.PATTERN), emptyList()))
        advanceUntilIdle()
        assertEquals(setOf(Skill.PATTERN), vm.state.value.run { settings.programmeOf(activeProfile) })
        assertTrue(vm.state.value.canUndoAdvice)
        vm.undoAdvice()
        advanceUntilIdle()
        assertEquals(before, vm.state.value.settings.programmes)
        assertFalse(vm.state.value.canUndoAdvice)

        vm.follow(Advice.Focus(listOf(Skill.PATTERN), emptyList()))
        advanceUntilIdle()
        vm.leave()
        advanceUntilIdle()
        assertFalse("Sorti de l'Espace parents, c'est décidé", vm.state.value.canUndoAdvice)
    }
}

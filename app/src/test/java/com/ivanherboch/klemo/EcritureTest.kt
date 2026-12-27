package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.InkSign
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.StrokePoint
import com.ivanherboch.klemo.content.mirrored
import com.ivanherboch.klemo.content.model
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.feature.exercise.SlateState
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.slate.PatientReader
import kotlin.random.Random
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

private fun writing(sign: String, shown: Boolean = false, id: String = "w") = inkSign(sign).let { asked ->
    val skill = when (asked) {
        is InkSign.Letter -> Skill.WRITE_LETTER
        is InkSign.Digit -> Skill.WRITE_NUMBER
        is InkSign.Shape -> Skill.DRAW_SHAPE
    }
    Exercise.WriteSign(id, asked, skill, "Écris la lettre aile !", "Regarde, j'écris la lettre aile.", "C'est la lettre aile.", shown)
}

/** « Écris la lettre bé », « Dessine un carré » : Léo lit ce que l'enfant fait, sans jamais le juger. */
@OptIn(ExperimentalCoroutinesApi::class)
class EcritureTest {
    private val dispatcher = StandardTestDispatcher()
    private val voice = FakeVoice()
    private val progress = FakeProgress()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    // ---- Le programme ----

    private fun games(level: SchoolLevel, skill: Skill, met: Boolean = false, firstName: String = "Zoé-Lili"): List<Exercise.WriteSign> = (0 until 40).flatMap { seed ->
        StepGenerator.buildSession(
            3, SessionMode.GUIDED, 7, emptyMap(), 0L, Random(seed), level = level, firstName = firstName, programme = setOf(skill),
            skills = SkillBook(if (met) mapOf(skill to SkillState(skill).practised(1L)) else emptyMap()),
        ).filterIsInstance<Exercise.WriteSign>().filter { it.practises == skill }
    }

    /** Écrire commence à 4 ans, en moyenne section ; avant, on trace des points, des traits et des cercles. */
    @Test
    fun writingWaitsForMoyenneSection() {
        val writes = listOf(Skill.WRITE_LETTER, Skill.WRITE_NUMBER, Skill.DRAW_SHAPE)
        assertTrue(SchoolLevel.PETITE.skills.none { it in writes })
        for (level in SchoolLevel.entries - SchoolLevel.PETITE) assertTrue("$level", level.skills.containsAll(writes))
        assertFalse("Pas de séance d'écriture", SessionMode.WRITING in SchoolLevel.PETITE.modes)
        for (seed in 0 until 40) for (mode in SchoolLevel.PETITE.modes) {
            val session = StepGenerator.buildSession(1, mode, 7, emptyMap(), 0L, Random(seed), level = SchoolLevel.PETITE, firstName = "Lina")
            assertTrue("$mode : $session", session.none { it is Exercise.WriteSign })
        }
    }

    /** MS : « le triangle, le carré, le disque », les nombres jusqu'à six ; GS : le rectangle, les nombres jusqu'à dix. */
    @Test
    fun eachClassWritesWhatItLearns() {
        fun forms(level: SchoolLevel) = games(level, Skill.DRAW_SHAPE).map { (it.sign as InkSign.Shape).form }.toSet()
        fun digits(level: SchoolLevel) = games(level, Skill.WRITE_NUMBER).map { (it.sign as InkSign.Digit).digit }
        assertEquals(setOf(Form.SQUARE, Form.TRIANGLE, Form.DISC), forms(SchoolLevel.MOYENNE))
        assertEquals(Form.entries.toSet(), forms(SchoolLevel.GRANDE))
        assertTrue(digits(SchoolLevel.MOYENNE).all { it in 1..6 })
        assertTrue(digits(SchoolLevel.GRANDE).all { it in 1..9 })
        // Les lettres du prénom et les voyelles, comme pour le tracé ; « é » se trace, mais ne s'écrit pas encore.
        fun letters(firstName: String) = games(SchoolLevel.MOYENNE, Skill.WRITE_LETTER, firstName = firstName).map { (it.sign as InkSign.Letter).letter.letter }.toSet()
        assertTrue(letters("Zoé-Lili").let { it.containsAll(setOf("z", "o", "l")) && it.all { letter -> letter in setOf("z", "o", "l", "i", "e", "a", "u") } })
        assertTrue(letters("Al").let { it.containsAll(setOf("a", "l")) && it.size > 2 && it.all { letter -> letter in setOf("a", "l", "e", "i", "o", "u") } })
    }

    /** « Ne pas aborder l'écriture chiffrée des nombres avant d'en avoir installé le sens en termes de quantité » : on compte, puis on écrit combien. */
    @Test
    fun aNumberIsAlwaysWrittenForSomethingCounted() {
        for (ex in games(SchoolLevel.MOYENNE, Skill.WRITE_NUMBER)) {
            val group = ex.stage as Face.Group
            assertEquals(ex.sign, InkSign.Digit(group.count))
            assertTrue(ex.question, ex.question.startsWith("Combien y a-t-il de ") && ex.question.endsWith(" ? Écris le nombre !"))
            assertFalse("La question ne donne pas la réponse", ex.answer in ex.question)
        }
    }

    /** L'enseignant écrit « sous les yeux de ses élèves » : toujours en moyenne section, puis seulement la première fois. */
    @Test
    fun leoWritesFirst() {
        for (skill in listOf(Skill.WRITE_LETTER, Skill.WRITE_NUMBER, Skill.DRAW_SHAPE)) {
            assertTrue(games(SchoolLevel.MOYENNE, skill, met = true).all { it.shown })
            assertTrue(games(SchoolLevel.GRANDE, skill, met = false).all { it.shown })
            assertTrue(games(SchoolLevel.GRANDE, skill, met = true).none { it.shown })
        }
    }

    /** Une lettre se suit d'abord du doigt ; la fois d'après, elle s'écrit sans tracé à suivre. */
    @Test
    fun aLetterIsTracedThenWritten() {
        fun gestures(met: Map<Skill, SkillState>) = (0 until 20).flatMap { seed ->
            StepGenerator.buildSession(1, SessionMode.GUIDED, 7, emptyMap(), 0L, Random(seed), level = SchoolLevel.MOYENNE, firstName = "Lina", skills = SkillBook(met))
        }.map { it.practises }.filter { it == Skill.TRACE_LETTER || it == Skill.WRITE_LETTER }.toSet()

        val everythingElse = SchoolLevel.MOYENNE.skills.associateWith { SkillState(it).practised(1L) }
        assertEquals(setOf(Skill.TRACE_LETTER), gestures(everythingElse))
        assertEquals(setOf(Skill.WRITE_LETTER), gestures(everythingElse + (Skill.TRACE_LETTER to SkillState(Skill.TRACE_LETTER).practised(2L))))
    }

    /** Avec le seul bouton vert, on écrit ou on dessine presque à chaque séance, et une fois sur trois dans les plus courtes ; mais jamais toute la séance. */
    @Test
    fun writingComesBackOften() {
        val aDay = SpacedReview.DAY_MS
        for (level in SchoolLevel.entries - SchoolLevel.PETITE) for ((minutes, share) in listOf(5 to 0.33, 7 to 0.85, 10 to 0.85)) {
            var sessions = 0
            var withWriting = 0
            for (seed in 0 until 8) {
                val rng = Random(seed)
                val met = mutableMapOf<Skill, SkillState>()
                for (day in (1L..20L).map { it * aDay }) {
                    val games = StepGenerator.buildSession(1, SessionMode.GUIDED, minutes, emptyMap(), day, rng, level = level, firstName = "Lina", skills = SkillBook(met.toMap(), day))
                    for (ex in games) if (ex !is Exercise.Look) met[ex.practises] = SkillState(ex.practises).practised(day)
                    val written = games.count { it is Exercise.WriteSign }
                    assertTrue("$level : $written exercices d'écriture d'un coup", written <= 3)
                    sessions++
                    if (written > 0) withWriting++
                }
            }
            assertTrue("$level, $minutes min : $withWriting séances sur $sessions", withWriting >= sessions * share)
        }
    }

    /** Le bouton vert de l'ardoise : la même lettre suivie puis écrite, des formes et des nombres, rien d'autre. */
    @Test
    fun theSlateHasItsOwnSession() {
        for (level in SchoolLevel.entries - SchoolLevel.PETITE) for (seed in 0 until 20) {
            val games = StepGenerator.buildSession(1, SessionMode.WRITING, 7, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina")
            assertEquals((games[0] as Exercise.LetterTrace).graphemeId, ((games[1] as Exercise.WriteSign).sign as InkSign.Letter).letter.letter)
            assertEquals(setOf(Skill.TRACE_LETTER, Skill.WRITE_LETTER, Skill.DRAW_SHAPE, Skill.WRITE_NUMBER), games.map { it.practises }.toSet())
        }
    }

    // ---- Dans la séance ----

    private fun TestScope.session(vararg exercises: Exercise): StepSessionViewModel {
        val vm = StepSessionViewModel(FakeProfiles(), progress, FakeSettings(), voice, SLATE)
        backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()
        vm.startSessionForTest(SessionMode.GUIDED, exercises.toList())
        vm.repeatCurrent()
        advanceTimeBy(LEO_SPEAKS_MS)
        return vm
    }

    private val next = Exercise.LetterListenChoose("next", "m", listOf("m", "a", "s"))

    private fun StepSessionViewModel.sessionNow() = state.value.session!!

    /** L'enfant écrit, puis attend que Léo commence à répondre. */
    private fun TestScope.write(vm: StepSessionViewModel, ink: Ink) {
        val before = voice.heard.size
        vm.onWriting()
        vm.onWritten(ink)
        repeat((PatientReader.LONGEST_REST_MS / STEP_MS + 1).toInt()) { if (voice.heard.size == before) advanceTimeBy(STEP_MS) }
        testScheduler.runCurrent()
    }

    /** Léo finit ce qu'il disait, et remontre s'il le faut. */
    private fun TestScope.listen() = advanceTimeBy(LEO_SPEAKS_MS)

    private fun drawn(sign: String): Ink = LetterStrokes.strokesFor(sign)

    private fun spoken() = voice.heard.toList()

    @Test
    fun theRightSignIsCelebrated() = runTest {
        for (sign in listOf("a", "4", "□", "△", "○")) {
            val vm = session(writing(sign, id = "w$sign"), next)
            write(vm, drawn(sign))
            assertEquals(sign, FeedbackKind.CORRECT, vm.sessionNow().feedback)
            assertTrue("L'encre devient dorée", vm.state.value.slate.read)
            while (vm.sessionNow().index == 0) advanceTimeBy(STEP_MS)
            assertTrue("C'est la lettre aile." in spoken())
            assertEquals("next", vm.sessionNow().current?.id)
            assertEquals("Ardoise neuve", SlateState(), vm.state.value.slate)
        }
    }

    /** Un petit scripteur écrit comme il a appris : en capitales ou en minuscules, Léo reconnaît la lettre. */
    @Test
    fun aSmallLetterIsAsGoodAsACapital() = runTest {
        for (small in listOf("a", "b", "e", "m", "r")) {
            val ink = INK_SAMPLES.first { it.sign == small }.ink
            val vm = session(writing(small, id = "w$small"), next)
            write(vm, ink)
            assertEquals(small, FeedbackKind.CORRECT, vm.sessionNow().feedback)
        }
    }

    @Test
    fun anotherSignIsNamedThenLeoShowsHow() = runTest {
        val vm = session(writing("a"), next)
        write(vm, drawn("m"))
        listen()
        assertEquals(listOf("Je vois la lettre aime.", "Regarde, j'écris la lettre aile.", "À toi !"), spoken().takeLast(3))
        assertEquals(SlateState(page = 1, shows = 1, misses = 1), vm.state.value.slate)
        assertFalse("De mémoire d'abord", vm.state.value.slate.stays)
        assertFalse(vm.sessionNow().isSettled)

        write(vm, drawn("m"))
        listen()
        assertEquals("Repasse dessus avec ton doigt !", spoken().last())
        assertTrue("Le modèle reste sous le doigt", vm.state.value.slate.stays)

        write(vm, drawn("a"))
        assertEquals(FeedbackKind.CORRECT, vm.sessionNow().feedback)
    }

    /** Léo peut mal lire : après trois essais on avance, sans fête ni reproche, et sans rien noter contre l'enfant. */
    @Test
    fun afterThreeTriesTheSessionGoesOn() = runTest {
        val vm = session(writing("a"), next)
        repeat(2) {
            write(vm, drawn("m"))
            listen()
        }
        write(vm, drawn("m"))
        assertEquals("Merci, tu as bien essayé ! On recommencera un autre jour.", spoken().last())
        assertTrue(spoken().none { "Bravo" in it })
        assertFalse("L'encre ne devient pas dorée", vm.state.value.slate.read)
        listen()
        assertEquals("next", vm.sessionNow().current?.id)
        assertEquals("L'exercice ne revient pas", 0, vm.sessionNow().queue.count { it is Exercise.WriteSign && it.id != "w" })
        assertNull(writing("a").skill)
        assertTrue("Aucun son touché", progress.graphemes.value.isEmpty())
    }

    @Test
    fun aLetterTheWrongWayRoundIsShownOnceThenAccepted() = runTest {
        val vm = session(writing("r"), next)
        write(vm, drawn("r").mirrored())
        assertEquals("C'est bien la lettre r, mais de l'autre côté !", spoken().last())
        listen()
        assertFalse(vm.sessionNow().isSettled)
        write(vm, drawn("r").mirrored())
        assertEquals(FeedbackKind.CORRECT, vm.sessionNow().feedback)
    }

    @Test
    fun aLongRectangleIsNotASquare() = runTest {
        val vm = session(writing("□"), next)
        write(vm, listOf(listOf(0f to 0f, 1f to 0f, 1f to 0.35f, 0f to 0.35f, 0f to 0f).map { (x, y) -> StrokePoint(x, y) }))
        assertEquals("Je vois un rectangle.", spoken().last())
    }

    /** Lever le doigt n'est pas finir : le trait suivant arrive, Léo attend. */
    @Test
    fun leoWaitsWhileTheChildWrites() = runTest {
        val vm = session(writing("a"), next)
        val before = spoken().size
        for (strokes in 1..drawn("a").size) {
            vm.onWriting()
            vm.onWritten(drawn("a").take(strokes))
            advanceTimeBy(PatientReader.SHORT_REST_MS - 100)
        }
        assertEquals(before, spoken().size)
        while (spoken().size == before) advanceTimeBy(STEP_MS)
        assertEquals(FeedbackKind.CORRECT, vm.sessionNow().feedback)
    }

    /** L'enfant a fini et touche Léo : il n'attend pas. Sans encre, Léo répète sa consigne. */
    @Test
    fun touchingLeoReadsAtOnce() = runTest {
        val vm = session(writing("a"), next)
        val before = spoken().size
        vm.onAskToRead(drawn("a"))
        advanceTimeBy(100)
        assertEquals(FeedbackKind.CORRECT, vm.sessionNow().feedback)
        assertTrue(spoken().size > before)
    }

    @Test
    fun aDotOrACrumbIsNotAnAnswer() = runTest {
        val vm = session(writing("a"), next)
        write(vm, listOf(listOf(StrokePoint(0.5f, 0.5f), StrokePoint(0.51f, 0.5f))))
        assertEquals(SlateState(), vm.state.value.slate)
    }

    /** Tant que Léo parle, l'ardoise n'écoute pas. */
    @Test
    fun nothingIsReadWhileLeoSpeaks() = runTest {
        voice.holdsSpeech = true
        val vm = session(writing("a"), next)
        assertTrue(vm.spoken.value.listening)
        write(vm, drawn("a"))
        assertFalse(vm.sessionNow().isSettled)
        assertEquals(SlateState(), vm.state.value.slate)
    }

    @Test
    fun leoShowsFirstWhenTheClassNeedsIt() = runTest {
        val vm = session(writing("a", shown = true), next)
        assertEquals(1, vm.state.value.slate.shows)
        assertEquals("À toi !", spoken().last())
    }

    /** Un enfant qui hésite n'a rien demandé : Léo finit par écrire devant lui. */
    @Test
    fun aHesitantChildSeesTheModel() = runTest {
        val vm = session(writing("a"), next)
        assertEquals(0, vm.state.value.slate.shows)
        advanceTimeBy(StepSessionViewModel.IDLE_DELAY_MS + LEO_SPEAKS_MS)
        assertTrue(vm.state.value.slate.shows > 0)
        assertEquals("L'attente n'est pas une erreur", 0, vm.state.value.slate.misses)
    }

    // ---- Ce que Léo dit ----

    @Test
    fun theWordsAreThoseOfTheClass() {
        val shape = games(SchoolLevel.GRANDE, Skill.DRAW_SHAPE).first { it.sign == InkSign.Shape(Form.SQUARE) }
        assertEquals(listOf("Dessine un carré !", "Regarde, je dessine un carré.", "C'est un carré : ses quatre côtés sont pareils."), listOf(shape.question, shape.showing, shape.answer))
        val letter = games(SchoolLevel.MOYENNE, Skill.WRITE_LETTER).first { it.sign == inkSign("l") }
        assertEquals(listOf("Écris la lettre aile !", "Regarde, j'écris la lettre aile.", "C'est la lettre aile."), listOf(letter.question, letter.showing, letter.answer))
        assertTrue("Léo sait tout écrire", AlphabetContent.letters.all { LetterStrokes.isTraceable(InkSign.Letter(it).model) })
    }

    private companion object {
        const val STEP_MS = 50L

        /** De quoi dire trois phrases, sans atteindre la relance. */
        const val LEO_SPEAKS_MS = 2_000L
    }
}

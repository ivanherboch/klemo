package com.ivanherboch.klemo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.PastGame
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.KeepPictures
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.pastgames.PastGameSheet
import com.ivanherboch.klemo.feature.pastgames.PastGamesActions
import com.ivanherboch.klemo.feature.pastgames.PastGamesContent
import com.ivanherboch.klemo.feature.pastgames.PastGamesReport
import com.ivanherboch.klemo.feature.pastgames.PastGamesScreen
import com.ivanherboch.klemo.feature.pastgames.PastGamesState
import com.ivanherboch.klemo.feature.pastgames.PastGamesViewModel
import com.ivanherboch.klemo.feature.pastgames.result
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.tied
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Collections
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** « Derniers jeux » : ce que l'enfant a vu et ce qu'il a fait, à revoir, à signaler, et à envoyer sans son prénom. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DerniersJeuxTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val files = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private val profiles = FakeProfiles()
    private val settings = FakeSettings()
    private val lina get() = profiles.list.value.first()
    private var isKept = true
    private val folder get() = File(files.root, "historique")
    private val history by lazy {
        GameHistory(folder, scope, enabled = { isKept }) { UserBackup.Content(profiles.list.value, emptyList(), emptyList(), emptyList(), emptyList(), emptyMap()) }
    }

    @After
    fun close() = scope.cancel()

    private fun pictures() = folder.walk().filter { it.extension == "jpg" }.toList()

    // ---- Ce qui se garde ----

    /** La consigne entendue en entier, ce qui a été touché, la difficulté, et les deux images ; le dernier jeu d'abord. */
    @Test
    fun theLastGamesAreKeptAsTheChildSawThem() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var now = 1_000_000L
            val vm = StepSessionViewModel(profiles, FakeProgress(), settings, FakeVoice(), SLATE, clockMs = { now }, history = history)
            backgroundScope.launch { vm.state.collect {} }
            advanceUntilIdle()
            vm.startSession(SessionMode.LETTERS, step = 1)
            advanceUntilIdle()
            val session = vm.state.value.session!!
            val first = session.current as Exercise.LetterListenChoose
            val wrong = first.choices.first { it != first.graphemeId }
            vm.album(after = false)!!(byteArrayOf(1))
            now += 9_000L
            vm.repeatCurrent()
            advanceUntilIdle()
            vm.onChoiceSelected(wrong)
            advanceUntilIdle()
            // L'image arrive quand le jeu suivant est déjà là : elle reste avec le sien.
            val late = vm.album(after = true)!!
            vm.onChoiceSelected(first.graphemeId)
            advanceUntilIdle()
            late(byteArrayOf(2))
            now += 4_000L
            vm.closeAll()
            advanceUntilIdle()

            val (left, played) = history.games(lina).also { assertEquals(2, it.size) }
            assertEquals("Pas fini", left.result)
            assertEquals(emptyList<File>(), left.pictures)
            assertEquals(Skill.LETTER, played.skill)
            assertTrue(played.asked, Regex("Les lettres et leurs sons ! Touche la lettre \\p{L}+").matches(played.asked))
            assertEquals(Outcome.HELPED, played.outcome)
            assertEquals("Trouvé, après avoir touché « ${wrong.uppercase()} »", played.result)
            assertEquals(listOf(9, 1), listOf(played.seconds, played.again))
            assertNotNull(played.difficulty)
            assertEquals(first.toString(), played.game)
            assertEquals(listOf<Byte>(1, 2), played.pictures.map { it.readBytes().single() })

            isKept = false
            assertNull("éteint : aucune image", vm.album(after = false))
        } finally {
            Dispatchers.resetMain()
        }
    }

    /** « Ce que l'enfant écrit au doigt n'est jamais enregistré » : d'un tracé, seule la question se garde, tant que Léo la pose encore. */
    @Test
    fun handwritingIsNeverKept() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            for (at in 1L..2L) history.leaves(lina, ExerciseSessionState(SessionMode.GUIDED, listOf(LETTER)), 5, null, emptyMap(), at)
            val vm = StepSessionViewModel(profiles, FakeProgress(), settings, FakeVoice(), SLATE, clockMs = { 5L }, history = history)
            backgroundScope.launch { vm.state.collect {} }
            advanceUntilIdle()
            vm.startSessionForTest(SessionMode.WRITING, listOf(Exercise.LetterTrace("s1_0", "a"), LETTER))
            advanceUntilIdle()
            assertNull(vm.album(after = true))
            vm.album(after = false)!!(byteArrayOf(1))
            history.games(lina)
            assertEquals("Léo ne parle plus : l'enfant a peut-être commencé", emptyList<File>(), pictures())
            vm.repeatCurrent()
            assertTrue(vm.spoken.value.listening || run { runCurrent(); vm.spoken.value.listening })
            vm.album(after = false)!!(byteArrayOf(1))
            history.games(lina)
            assertEquals(1, pictures().size)
        } finally {
            Dispatchers.resetMain()
        }
    }

    /** Une image quand la question est posée, une autre quand la réponse est là ; rien d'un jeu qui passe trop vite, ni quand les parents n'ont rien demandé. */
    @Test @Config(qualifiers = PHONE)
    fun theScreenIsPhotographedQuietly() {
        var session by mutableStateOf(ExerciseSessionState(SessionMode.GUIDED, listOf(LETTER, LETTER.copy(id = "s1_1"), LETTER.copy(id = "s1_2"))))
        val taken = Collections.synchronizedList(mutableListOf<Pair<String, ByteArray>>())
        rule.mainClock.autoAdvance = false
        rule.setContent {
            Box(Modifier.fillMaxSize().background(if (session.isSettled) Color.Green else Color.Red))
            KeepPictures(session) { after -> session.current?.id?.takeIf { it != "s1_2" }?.let { game -> { jpeg -> taken += "$game $after" to jpeg } } }
        }
        fun wait(ms: Long, pictures: Int) {
            rule.mainClock.advanceTimeBy(ms)
            // La copie se fait sur un autre fil, et répond sur celui de l'écran.
            repeat(200) {
                if (taken.size >= pictures) return@repeat
                Thread.sleep(10)
                shadowOf(Looper.getMainLooper()).idle()
                rule.mainClock.advanceTimeByFrame()
            }
            assertEquals(pictures, taken.size)
        }
        wait(1_000, 0)
        wait(500, 1)
        session = session.copy(feedback = FeedbackKind.CORRECT)
        wait(1_000, 2)
        session = session.copy(feedback = FeedbackKind.NONE, index = 1)
        wait(600, 2)
        session = session.copy(index = 2)
        wait(3_000, 2)
        session = session.copy(index = 3)
        wait(3_000, 2)
        assertEquals(listOf("s1_0 false", "s1_0 true"), taken.map { it.first })
        val (question, answer) = taken.map { BitmapFactory.decodeByteArray(it.second, 0, it.second.size) }
        assertEquals("un petit côté de 480 points", 480, question.width)
        assertEquals("la forme de l'écran", 760f / 360f, question.height.toFloat() / question.width, 0.01f)
        val (red, green) = listOf(question, answer).map { Color(it.getPixel(200, 500)) }
        assertTrue("$red, $green", red.red > 0.9f && red.green < 0.1f && green.green > 0.9f && green.red < 0.1f)
    }

    /** Les images des derniers jeux seulement, et plus aucune une fois l'historique ou l'enfant effacé. */
    @Test
    fun picturesNeverPileUp() = runBlocking {
        val month = GameHistory.KEPT_DAYS * 24 * 3_600_000L
        fun play(at: Long) {
            history.leaves(lina, ExerciseSessionState(SessionMode.GUIDED, listOf(LETTER)), 5, null, emptyMap(), at, seen = at)
            history.picture(lina, at, after = false, byteArrayOf(1))
            history.picture(lina, at, after = true, byteArrayOf(2))
        }
        history.picture(lina, 0L, after = false, byteArrayOf(1))
        play(1L)
        assertEquals("sans fichier, rien à illustrer", 2, history.games(lina).single().pictures.size)
        for (at in 2L..GameHistory.MOST_GAMES + 10L) play(at)
        val games = history.games(lina)
        assertEquals(GameHistory.MOST_GAMES, games.size)
        assertTrue(games.all { it.pictures.size == 2 })
        assertEquals(2 * GameHistory.MOST_GAMES, pictures().size)
        assertFalse("les images ne partent pas", "jpg" in history.export("0.63.0", now = 5L))

        history.tidy(listOf(lina), now = month + 100L)
        assertEquals("trente jours au plus", 2 * 31, pictures().size)
        assertEquals(31, history.games(lina).size)
        history.tidy(listOf(lina), now = 2 * month)
        assertEquals(emptyList<File>(), pictures())
        assertTrue(history.isEmpty())

        play(3 * month)
        assertEquals(1, history.games(lina).size)
        history.forget(lina)
        assertEquals(emptyList<File>(), pictures())
        play(3 * month)
        history.tidy(emptyList(), now = 3 * month)
        assertEquals("effacé d'un autre appareil", emptyList<File>(), pictures())
        play(3 * month)
        history.games(lina)
        history.clear()
        assertFalse(folder.exists())
    }

    // ---- Ce que les parents en disent ----

    /** Un reproche et quelques mots se retrouvent en revenant, partent avec l'historique, et le prénom n'y est jamais. */
    @Test
    fun whatParentsSayIsKeptWithTheGame() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            for (at in listOf(10L, 20L)) history.leaves(lina, ExerciseSessionState(SessionMode.GUIDED, listOf(LETTER)), 5, Outcome.ALONE, emptyMap(), at, asked = "Où est écrit Lina ?")
            val vm = PastGamesViewModel(profiles, settings, history) { 30L }
            backgroundScope.launch { vm.state.collect {} }
            suspend fun open(): PastGamesState {
                vm.open()
                history.games(lina) // La lecture passe avant : l'historique ne fait qu'une chose à la fois.
                advanceUntilIdle()
                while (vm.state.value.games == null) advanceUntilIdle()
                return vm.state.value
            }
            val game = open().games!!.last()
            assertEquals("à l'écran, le prénom se lit", "Où est écrit Lina ?", game.asked)
            vm.toggleFlaw(game, Flaw.REPETITIVE)
            vm.toggleFlaw(game, Flaw.TOO_HARD)
            vm.toggleFlaw(game, Flaw.TOO_HARD)
            vm.setComment(game, "Lina a déjà eu ce jeu")
            advanceUntilIdle()
            vm.showOnlyFlagged(true)
            advanceUntilIdle()
            assertEquals(listOf(10L), vm.state.value.shown.map { it.at })
            val report = vm.buildReport("essai")
            assertFalse(report, "Lina" in report)
            assertTrue(report, "répétitif, {prénom} a déjà eu ce jeu" in report)
            vm.leave()

            val again = open()
            assertEquals(listOf(ItemReview(), ItemReview(comment = "Lina a déjà eu ce jeu", flaws = setOf(Flaw.REPETITIVE))), again.games!!.map { it.review })
            val file = history.export("0.63.0", now = 40L)
            assertTrue("REPETITIVE" in file)
            assertFalse("Lina" in file)

            // Tout retirer, c'est ne plus rien en dire.
            val flagged = again.flagged.single()
            vm.setComment(flagged, "")
            vm.toggleFlaw(flagged, Flaw.REPETITIVE)
            vm.leave()
            assertEquals(emptyList<PastGame>(), open().flagged)
        } finally {
            Dispatchers.resetMain()
        }
    }

    /** Un jeu signalé reste dans la liste, même quand cent vingt autres ont suivi. */
    @Test
    fun aFlaggedGameStaysInTheList() = runBlocking {
        fun play(at: Long) = history.leaves(lina, ExerciseSessionState(SessionMode.GUIDED, listOf(LETTER)), 5, null, emptyMap(), at)
        play(1L)
        history.says(lina, history.games(lina).single().copy(review = ItemReview(flaws = setOf(Flaw.CONFUSING))), now = 2L)
        for (at in 3L..GameHistory.MOST_GAMES + 3L) play(at)
        val games = history.games(lina)
        assertEquals(GameHistory.MOST_GAMES + 1, games.size)
        assertEquals(1L to setOf(Flaw.CONFUSING), games.last().let { it.at to it.review.flaws })
    }

    /** Le bilan donne la question exacte, et de quoi voir ce qui se répète. */
    @Test
    fun theReportHoldsTheExactQuestion() {
        val flagged = sample(1, Skill.COUNT_SYLLABLES).copy(review = ItemReview(flaws = setOf(Flaw.TOO_HARD, Flaw.CONFUSING), comment = "trop long"))
        val state = PastGamesState("Lina", SchoolLevel.PETITE, games = listOf(sample(3, Skill.COUNT_SYLLABLES), sample(2, Skill.LETTER), flagged))
        val report = PastGamesReport.of(state, "Tablette", "0.63.0", ZoneId.of("Europe/Paris"))
        for (line in listOf(
            "- **Classe** : Petite section",
            "## À corriger (1)",
            "- **Reproche** : trop dur, consigne confuse, trop long",
            "- **Consigne** : « ${flagged.asked} »",
            "- **Dans ces 3 jeux** : 2 fois ce savoir-faire, 2 fois cette consigne",
            "- **Jeu** : `${flagged.game}`",
            "- ${Skill.COUNT_SYLLABLES.label} (`count_syllables`) : 2 (2 HELPED)",
        )) assertTrue("$line\n---\n$report", line in report.lines())
    }

    // ---- L'écran ----

    private val noon = ZonedDateTime.of(2026, 12, 28, 12, 0, 0, 0, ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun sample(minutesAgo: Int, skill: Skill, asked: String = "Combien de syllabes dans pyjama ?") = PastGame(
        at = noon - minutesAgo * 60_000L, skill = skill, asked = asked, difficulty = Difficulty.EASY, outcome = Outcome.HELPED, isSettled = true, mistakes = 1,
        touched = listOf("2 syllabes"), seconds = 14, again = 1, reminders = 1, game = "SyllableCount(id=s1_$minutesAgo, wordId=pyjama, choices=[2, 3])",
    )

    /** Six vrais jeux de petite section, photographiés sur le même appareil, puis revus. */
    private fun revoir(name: String, device: Device, fontScale: Float = 1f, sheet: Boolean = true) {
        val skills = listOf(Skill.VOCABULARY, Skill.QUANTITY, Skill.COLORS, Skill.HEAR_NOISE, Skill.EMOTIONS, Skill.SHAPE).filter { it in SchoolLevel.PETITE.skills }
        val games = skills.mapIndexed { seed, skill ->
            StepGenerator.buildSession(1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(seed), level = SchoolLevel.PETITE, firstName = "Lina", programme = setOf(skill)).filterIsInstance<Exercise.PickCard>().first()
        }
        var shown by mutableStateOf<ExerciseSessionState?>(null)
        var state by mutableStateOf<PastGamesState?>(null)
        var open by mutableStateOf<PastGame?>(null)
        rule.prepare(device) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                shown?.let { session -> ChildZone { Box(Modifier.fillMaxSize()) { StepExerciseScreen(StepUiState(SchoolLevel.PETITE, session = session), session, ExerciseActions()) } } }
                state?.let { PastGamesContent(it, PastGamesActions(onOpen = { game -> open = game }), now = noon) }
                open?.let { PastGameSheet(it, onToggleFlaw = {}, onComment = {}, onClose = { open = null }) }
            }
        }
        val past = games.mapIndexed { i, game ->
            val question = ExerciseSessionState(SessionMode.GUIDED, listOf(game))
            val found = question.copy(feedback = FeedbackKind.CORRECT)
            sample(if (i < 4) 3 * i + 1 else 60 * 24, game.practises, game.question).copy(
                at = noon - (if (i < 4) 3 * i + 1 else 60 * 24 + i) * 60_000L,
                outcome = Outcome.entries[i % 3],
                touched = if (i % 3 == 0) emptyList() else listOf("un autre"),
                mistakes = i % 3,
                game = game.toString(),
                pictures = listOf(question, found).mapIndexed { rank, session ->
                    shown = session
                    File(files.root, "$i-$rank.jpg").also { it.writeBytes(photo()) }
                },
                review = if (i == 1) ItemReview(flaws = setOf(Flaw.REPETITIVE, Flaw.UNCLEAR_PICTURE)) else ItemReview(),
            )
        }
        shown = null
        state = PastGamesState("Lina", SchoolLevel.PETITE, games = past)
        rule.waitUntil(5_000) { rule.onAllNodes(hasText(games[0].question.tied(), substring = true)).fetchSemanticsNodes().isNotEmpty() }
        Thread.sleep(1_000) // Les images se lisent hors du fil de l'écran.
        rule.capture("past_games_$name")
        if (!sheet) return
        rule.onAllNodes(hasText(games[1].question.tied()) and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()
        Thread.sleep(1_000)
        rule.waitForIdle()
        rule.capture("past_game_$name")
        rule.onNodeWithText("Ce qui ne va pas").assertExists()
    }

    /** Ce que montre l'écran, comme le garde Klémo. */
    private fun photo(): ByteArray {
        rule.waitForIdle()
        val view = (rule.onAllNodes(isRoot()).fetchSemanticsNodes().first().root as ViewRootForTest).view
        val shrink = 480f / minOf(view.width, view.height)
        val image = Bitmap.createBitmap((view.width * shrink).toInt(), (view.height * shrink).toInt(), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(image).apply { scale(shrink, shrink) })
        return ByteArrayOutputStream().also { image.compress(Bitmap.CompressFormat.JPEG, 75, it) }.toByteArray()
    }

    @Test @Config(qualifiers = PHONE)
    fun phone() = revoir("phone", Device.PHONE)

    @Test @Config(qualifiers = SMALL)
    fun smallPhoneInBigLetters() = revoir("small_big", Device.PHONE, fontScale = 1.5f)

    @Test @Config(qualifiers = LANDSCAPE)
    fun lyingPhone() = revoir("landscape", Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun tablet() = revoir("tablet", Device.TABLET)

    /** Tant que les parents ne l'ont pas demandé, l'écran dit ce qui se garderait, et un appui suffit. */
    @Test @Config(qualifiers = PHONE)
    fun nothingIsShownUntilParentsAsk() {
        val vm = PastGamesViewModel(profiles, settings, history)
        rule.prepare(Device.PHONE) { PastGamesScreen(vm, onBack = {}) }
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Klémo ne garde pas encore les jeux")).fetchSemanticsNodes().isNotEmpty() }
        rule.capture("past_games_off_phone")
        rule.onNodeWithContentDescription("Envoyer le bilan").assertDoesNotExist()
        rule.onNodeWithText("Garder les prochains jeux").performClick()
        rule.waitForIdle()
        assertTrue(settings.settings.value.keepsHistory)
        rule.onNodeWithText("Aucun jeu pour l'instant").assertIsDisplayed()
    }

    /** Toucher le jeu, dire pourquoi, fermer : le bilan est prêt. */
    @Test @Config(qualifiers = PHONE)
    fun flagInTwoTouches() {
        history.leaves(lina, ExerciseSessionState(SessionMode.GUIDED, listOf(LETTER)), 5, Outcome.ALONE, emptyMap(), System.currentTimeMillis(), asked = "Touche la lettre o")
        val vm = PastGamesViewModel(profiles, settings, history)
        rule.prepare(Device.PHONE) { PastGamesScreen(vm, onBack = {}) }
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Touche la lettre o")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Touche la lettre o").performClick()
        rule.onNodeWithText("Consigne confuse").performScrollTo().performClick()
        rule.onNodeWithText("Avec vos mots").performScrollTo().performTextInput("o ou au ?")
        rule.onNodeWithContentDescription("Fermer").performClick()
        rule.waitForIdle()
        rule.capture("past_games_flagged_phone")
        rule.onNodeWithText("consigne confuse, o ou au ?".tied()).assertIsDisplayed()
        rule.onNodeWithText("Signalés").performClick()
        rule.onNodeWithContentDescription("Envoyer le bilan").performClick()
        rule.onNode(hasText("consigne confuse, o ou au ?", substring = true) and hasText("LetterListenChoose", substring = true)).assertExists()
        assertEquals("o ou au ?", runBlocking { history.games(lina).single().review.comment })
    }

    private companion object {
        val LETTER = Exercise.LetterListenChoose("s1_0", "a", listOf("a", "o"))
    }
}

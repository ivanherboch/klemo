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
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.GameWords
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.asWritten
import com.ivanherboch.klemo.content.inWords
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.content.told
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.PastGame
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.KeepPictures
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.parent.dateLabel
import com.ivanherboch.klemo.feature.pastgames.GamePage
import com.ivanherboch.klemo.feature.pastgames.PastGameSheet
import com.ivanherboch.klemo.feature.pastgames.PastGamesActions
import com.ivanherboch.klemo.feature.pastgames.PastGamesContent
import com.ivanherboch.klemo.feature.pastgames.PastGamesScreen
import com.ivanherboch.klemo.feature.pastgames.PastGamesState
import com.ivanherboch.klemo.feature.pastgames.PastGamesViewModel
import com.ivanherboch.klemo.feature.pastgames.gamesReport
import com.ivanherboch.klemo.feature.pastgames.moment
import com.ivanherboch.klemo.feature.pastgames.result
import com.ivanherboch.klemo.feature.pastgames.solution
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.Verdict
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.tied
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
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

/** Le banc des jeux : ce que l'enfant a vu et ce qu'il a fait, ce qui l'a gêné d'abord ; ses parents disent si c'est la faute du jeu, et l'envoient sans son prénom. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class BancDesJeuxTest {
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
            assertTrue(played.asked, Regex("Touche la lettre \\p{L}+").matches(played.asked))
            assertEquals(Outcome.HELPED, played.outcome)
            assertEquals("Trouvé, après avoir touché « ${wrong.uppercase()} »", played.result)
            assertEquals(GameWords(cards = first.choices.map { it.uppercase() }, right = first.graphemeId.uppercase()), played.words)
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
            vm.choose(GamePage.FLAGGED)
            advanceUntilIdle()
            assertEquals(listOf(10L), vm.state.value.shown.map { it.at })
            vm.leave()

            val again = open()
            assertEquals(listOf(ItemReview(), ItemReview(comment = "Lina a déjà eu ce jeu", flaws = setOf(Flaw.REPETITIVE))), again.games!!.map { it.review })
            val file = history.export("0.63.0", now = 40L)
            assertTrue("REPETITIVE" in file)
            assertFalse("Lina" in file)

            // Tout retirer, c'est ne plus rien en dire.
            val flagged = again.pages.getValue(GamePage.FLAGGED).single()
            vm.setComment(flagged, "")
            vm.toggleFlaw(flagged, Flaw.REPETITIVE)
            vm.leave()
            assertEquals(setOf(GamePage.ALL), open().pages.keys)
        } finally {
            Dispatchers.resetMain()
        }
    }

    /** Un jeu signalé reste dans la liste, même quand cent vingt autres ont suivi. */
    @Test
    fun aFlaggedGameStaysInTheList() = runBlocking {
        fun play(at: Long) = history.leaves(lina, ExerciseSessionState(SessionMode.GUIDED, listOf(LETTER)), 5, null, emptyMap(), at, asked = "Touche la lettre a")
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
        val hard = sample(3, Skill.COUNT_SYLLABLES).copy(outcome = Outcome.SHOWN, failures = 2, pictures = listOf(File("1-reponse.jpg")))
        val report = gamesReport(listOf(hard, sample(2, Skill.LETTER).copy(review = ItemReview(Verdict.GOOD)), flagged), ZoneId.of("Europe/Paris"))
        for (line in listOf(
            "## À corriger (1)",
            "- **Reproche** : trop dur, consigne confuse, trop long",
            "- **Avec leur image** : 1",
            "- **Trouvés bien faits** : 1",
            "- **Consigne** : « ${flagged.asked} »",
            "- **Cartes** : 2 syllabes, 3 syllabes",
            "- Bonne réponse : 3 syllabes.",
            "## Ce qui a gêné l'enfant, pas encore vérifié (1)",
            "- `count_syllables` « ${flagged.asked} » Bonne réponse : 3 syllabes. Léo a montré la réponse. Avant, l'enfant avait touché « 2 syllabes ». 14 secondes, consigne redemandée 1 fois, Léo a relancé 1 fois, raté 2 fois.",
            "- **Dans ces 3 jeux** : 2 fois ce savoir-faire, 2 fois cette consigne",
            "- **Jeu** : `${flagged.game}`",
            "- ${Skill.COUNT_SYLLABLES.label} (`count_syllables`) : 2 (1 HELPED, 1 SHOWN)",
        )) assertTrue("$line\n---\n$report", line in report.lines())
    }

    // ---- Ce qui est à vérifier ----

    /** Une simple erreur est normale. Ce que Léo a dû montrer, ce qui résiste deux fois et ce qui revient sans cesse se vérifie ; une fois jugé, c'est fini. */
    @Test
    fun onlyWhatReallyHinderedIsToCheck() = runBlocking {
        val day = 24 * 3_600_000L
        fun play(at: Long, letter: String, outcome: Outcome = Outcome.ALONE, mistakes: Int = 0, attention: Map<String, Any> = emptyMap(), picture: Boolean = true) {
            val game = Exercise.LetterListenChoose("s$at", letter, listOf(letter, "z"))
            history.leaves(lina, ExerciseSessionState(SessionMode.GUIDED, listOf(game), attemptsOnCurrent = mistakes), 5, outcome, attention, at, asked = "Touche la lettre $letter", seen = at)
            if (picture) history.picture(lina, at, after = true, byteArrayOf(1))
        }
        suspend fun toCheck() = history.games(lina).filter { it.isToCheck }.map { it.asked.last().lowercaseChar() }.reversed().joinToString("")
        val noon = 10 * day + day / 2
        play(noon, "a", Outcome.HELPED, mistakes = 1)
        play(noon + 1, "b", Outcome.SHOWN, mistakes = 2)
        play(noon + 2, "c", Outcome.SHOWN, mistakes = 2, picture = false)
        play(noon + 3, "d", attention = mapOf("again" to 1, "reminders" to 1))
        play(noon + 4, "e", attention = mapOf("early" to 3))
        play(noon + 5, "f")
        assertEquals("bde", toCheck())

        play(noon + 6, "f")
        play(noon + 7, "f")
        assertEquals("trois fois le même jour", "bdef", toCheck())
        play(noon + day, "f")
        play(noon + day + 1, "a", Outcome.HELPED, mistakes = 1)
        assertEquals("un autre jour, on recompte ; mais ce qui a déjà été raté se compte toujours", "bdefa", toCheck())
        assertEquals(listOf(1, 2), history.games(lina).first().run { listOf(times, failures) })

        val vm = PastGamesViewModel(profiles, settings, history) { noon + 2 * day }
        val shown = history.games(lina).first { it.asked.endsWith("b") }
        history.says(lina, shown.copy(review = ItemReview(Verdict.GOOD)), now = noon + 2 * day)
        assertEquals("defa", toCheck())
        assertEquals(PastGamesState(), vm.state.value)
    }

    /** Chaque carte de chaque jeu se dit en mots, dans les quatre classes ; et un jeu sur le prénom ne le dit pas. */
    @Test
    fun everyGameCanBeTold() = runBlocking {
        for (level in SchoolLevel.entries) for (difficulty in listOf(Difficulty.EASY, Difficulty.HARD)) for (skill in level.skills) for (seed in 0..3) {
            val games = StepGenerator.buildSession(level.maxStep, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(seed), level = level, firstName = "Anouk", skills = allSkillsAt(difficulty), programme = setOf(skill))
            for (game in games) {
                val words = game.inWords()
                for (word in words.cards + listOfNotNull(words.stage, words.right)) assertTrue("$word dans $game", word.isNotBlank() && '(' !in word && '@' !in word)
                val answers = game.answers ?: continue
                assertNotNull("$game", words.right)
                if (game !is Exercise.TouchLeo) assertEquals("$game", answers.second.size, words.cards.size)
                if (game !is Exercise.TouchLeo && game.item != null) assertTrue("$words dans $game", words.right in words.cards || game is Exercise.LetterPictureMatch)
            }
            for ((at, game) in games.withIndex()) if ("Anouk" in game.toString()) {
                history.leaves(lina.copy(name = "Anouk"), ExerciseSessionState(SessionMode.GUIDED, listOf(game)), 5, null, emptyMap(), at + 1L, asked = "Regarde.")
                assertEquals(GameWords(), history.games(lina).first().words)
            }
        }
    }

    /** La voix lit « chemize » et « la lettre gé » ; les parents, eux, lisent le français, même dans ce qui s'est joué avant. */
    @Test
    fun parentsReadRealSpelling() = runBlocking {
        val shirt = Exercise.PickCard("q", Skill.VOCABULARY, "Où vois-tu une chemize ?", "C'est une chemize.", listOf(Face.Photo("chemise"), Face.Photo("fraise")), right = 0)
        history.leaves(lina, ExerciseSessionState(SessionMode.GUIDED, listOf(shirt), triedWrongIds = setOf("1")), 5, Outcome.HELPED, emptyMap(), 1L, asked = shirt.question)
        val game = history.games(lina).single()
        assertEquals("Où vois-tu une chemise ?", game.asked)
        assertEquals(GameWords(cards = listOf("une chemise", "une fraise"), right = "une chemise"), game.words)
        assertEquals(listOf("une fraise"), game.touched)
        assertEquals("Touche la lettre G", "Touche la lettre gé".asWritten())
        assertEquals("Où est la lettre W ? Chaise, pull, Klémo.", "Où est la lettre double vé ? Chaize, pule, Clémo.".asWritten())
        assertEquals("Le reste ne bouge pas", "Range les animaux dans le pré !", "Range les animaux dans le pré !".asWritten())
        for (word in WordCatalog.byId.values) assertEquals(word.written, word.spoken.asWritten())
    }

    /** Joué avant la 0.63 : la question et la réponse se retrouvent dans l'exercice ; quand elles n'y sont pas, le jeu ne se montre pas. */
    @Test
    fun olderGamesSayTheirQuestion() = runBlocking {
        history.leaves(lina, ExerciseSessionState(SessionMode.GUIDED, listOf(LETTER)), 5, null, emptyMap(), 1L, asked = "Touche la lettre a")
        val file = history.games(lina).let { folder.listFiles()!!.single { it.isFile && it.name != "noms.txt" } }
        file.writeText(
            """
            {"leaves":1,"skill":"close_words","seconds":14,"outcome":"HELPED","settled":true,"mistakes":1,"wrong":["0"],"game":"PickCard(id=s1_0, skill=CLOSE_WORDS, question=Écoute bien. Où est la fille ?, answer=C'est la fille., cards=[Photo(wordId=bille), Photo(wordId=fille)], right=1, stage=null)"}
            {"leaves":2,"skill":"give","seconds":9,"settled":true,"mistakes":0,"wrong":[],"game":"Arrange(id=s1_1, arranged=GIVE, board=Plate(thing=BANANA, count=2), pieces=[], question=Donne-moi deux bananes !, answer=Deux bananes, merci !)"}
            {"leaves":3,"skill":"body","seconds":7,"outcome":"ALONE","settled":true,"mistakes":0,"wrong":[],"game":"TouchLeo(id=s1_3, part=EARS)"}
            """.trimIndent() + "\n",
        )
        val (give, girl) = history.games(lina).also { assertEquals(2, it.size) }
        assertEquals(listOf("Donne-moi deux bananes !", "Bonne réponse : Deux bananes, merci !."), listOf(give.asked, give.solution))
        assertEquals(listOf("Écoute bien. Où est la fille ?", "Bonne réponse : C'est la fille.", "Trouvé, après une erreur"), listOf(girl.asked, girl.solution, girl.result))
    }

    /** « Il y a trois jours » oblige à compter : chaque jour porte sa date. */
    @Test
    fun everyDayHasItsDate() {
        val today = LocalDate.of(2027, 1, 2)
        assertEquals(
            listOf("aujourd'hui, samedi 2 janvier", "hier, vendredi 1er janvier", "jeudi 31 décembre", "samedi 26 décembre"),
            listOf(today, today.minusDays(1), today.minusDays(2), today.minusDays(7)).map { dateLabel(it, today) },
        )
        val zone = ZoneId.of("Europe/Paris")
        assertEquals("1er janvier, 9 h 05", sample(0, Skill.LETTER).copy(at = ZonedDateTime.of(2027, 1, 1, 9, 5, 0, 0, zone).toInstant().toEpochMilli()).moment(zone))
    }

    // ---- L'écran ----

    private val noon = ZonedDateTime.of(2026, 12, 28, 12, 0, 0, 0, ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun sample(minutesAgo: Int, skill: Skill, asked: String = "Combien de syllabes dans pyjama ?") = PastGame(
        at = noon - minutesAgo * 60_000L, skill = skill, asked = asked, difficulty = Difficulty.EASY, outcome = Outcome.HELPED, isSettled = true, mistakes = 1,
        words = GameWords(cards = listOf("2 syllabes", "3 syllabes"), right = "3 syllabes"), touched = listOf("2 syllabes"), seconds = 14, again = 1, reminders = 1, game = "SyllableCount(id=s1_$minutesAgo, wordId=pyjama, choices=[2, 3])",
    )

    /** Six vrais jeux de petite section, photographiés sur le même appareil, puis revus. */
    private fun revoir(name: String, device: Device, fontScale: Float = 1f) {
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
                open?.let { PastGameSheet(it, hasNext = true, onToggleFlaw = {}, onComment = {}, onDone = {}, onClose = { open = null }) }
            }
        }
        val past = games.mapIndexed { i, game ->
            val question = ExerciseSessionState(SessionMode.GUIDED, listOf(game))
            val found = question.copy(feedback = FeedbackKind.CORRECT)
            sample(if (i < 4) 3 * i + 1 else 60 * 24, game.practises, game.question).copy(
                at = noon - (if (i < 4) 3 * i + 1 else 60 * 24 + i) * 60_000L,
                outcome = Outcome.entries[i % 3],
                words = game.inWords(),
                touched = if (i % 3 == 0) emptyList() else listOf(game.told(game.cards.indices.first { it != game.right }.toString())!!),
                again = i % 3 / 2, reminders = 0,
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
        state = PastGamesState("Lina", games = past, chosen = GamePage.ALL)
        rule.waitUntil(5_000) { rule.onAllNodes(hasText(games[0].question.tied(), substring = true)).fetchSemanticsNodes().isNotEmpty() }
        Thread.sleep(1_000) // Les images se lisent hors du fil de l'écran.
        rule.capture("past_games_$name")
        rule.onNodeWithText("Aujourd'hui, lundi 28 décembre").assertExists()
        rule.onNodeWithText("28\u00A0décembre, 11\u00A0h\u00A059").assertExists()
        state = PastGamesState("Lina", games = past)
        rule.waitForIdle()
        Thread.sleep(1_000)
        rule.capture("past_games_to_check_$name")
        rule.onNodeWithText("À vérifier (2)").assertExists()
        rule.onAllNodes(hasText(games[2].question.tied()) and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()
        Thread.sleep(1_000)
        rule.capture("past_game_to_check_$name")
        rule.onNodeWithText("Joué le 28\u00A0décembre, 11\u00A0h\u00A053.").assertExists()
        rule.onNodeWithText("Non, il est bien fait").assertExists()
        open = null
        state = PastGamesState("Lina", games = past, chosen = GamePage.ALL)
        rule.waitForIdle()
        rule.onAllNodes(hasText(games[1].question.tied()) and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()
        Thread.sleep(1_000)
        rule.waitForIdle()
        rule.capture("past_game_$name")
        rule.onNodeWithText("Ce jeu est-il mal fait ?").assertExists()
        rule.onNodeWithText("Jeu suivant").assertExists()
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
        rule.prepare(Device.PHONE) { PastGamesScreen(vm, onBack = {}, onSend = {}) }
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
        var sent = 0
        rule.prepare(Device.PHONE) { PastGamesScreen(vm, onBack = {}, onSend = { sent++ }) }
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Touche la lettre o")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Touche la lettre o").performClick()
        rule.onNodeWithText("Consigne confuse").performScrollTo().performClick()
        rule.onNodeWithText("Avec vos mots").performScrollTo().performTextInput("o ou au ?")
        rule.onNodeWithContentDescription("Fermer").performClick()
        rule.waitForIdle()
        rule.capture("past_games_flagged_phone")
        rule.onNodeWithText("consigne confuse, o ou au ?".tied()).assertIsDisplayed()
        rule.onNodeWithText("À corriger (1)").performClick()
        rule.onNodeWithContentDescription("Envoyer le bilan").performClick()
        rule.runOnIdle { assertEquals(1, sent) }
        assertEquals("o ou au ?", runBlocking { history.games(lina).single().review.comment })
    }

    /** De « À vérifier », on passe d'un jeu au suivant sans revenir à la liste ; quand il n'en reste plus, tout s'affiche. */
    @Test @Config(qualifiers = PHONE)
    fun oneAfterTheOther() {
        for ((at, letter) in listOf("a", "o", "i").withIndex()) {
            val now = System.currentTimeMillis() - at * 1_000L
            history.leaves(lina, ExerciseSessionState(SessionMode.GUIDED, listOf(LETTER.copy(graphemeId = letter)), attemptsOnCurrent = 2), 5, Outcome.SHOWN, emptyMap(), now, asked = "Touche la lettre ${AlphabetContent.byLetter.getValue(letter).spokenName}", seen = now)
            history.picture(lina, now, after = true, byteArrayOf(1))
        }
        val vm = PastGamesViewModel(profiles, settings, history)
        rule.prepare(Device.PHONE) { PastGamesScreen(vm, onBack = {}, onSend = {}) }
        fun shows(text: String) = rule.waitUntil(5_000) { rule.onAllNodes(hasText(text.tied())).fetchSemanticsNodes().isNotEmpty() }
        shows("À vérifier (3)")
        rule.onNodeWithText("Touche la lettre O").performClick()
        shows("Léo : « Touche la lettre O »")
        rule.onNodeWithText("Non, il est bien fait").performScrollTo().performClick()
        shows("Léo : « Touche la lettre I »")
        rule.onNodeWithText("Trop dur").performScrollTo().performClick()
        rule.onNodeWithText("Jeu suivant").performScrollTo().performClick()
        shows("Léo : « Touche la lettre A »")
        rule.onNodeWithText("Non, il est bien fait").performScrollTo().performClick()
        shows("Vérifié : bien fait")
        rule.onNodeWithText("À vérifier", substring = true).assertDoesNotExist()
        assertEquals(listOf(true, false, true), runBlocking { history.games(lina) }.sortedBy { it.asked }.map { it.review.verdict == Verdict.GOOD })
    }

    private companion object {
        val LETTER = Exercise.LetterListenChoose("s1_0", "a", listOf("a", "o"))
    }
}

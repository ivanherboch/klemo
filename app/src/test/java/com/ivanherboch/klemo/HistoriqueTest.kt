package com.ivanherboch.klemo

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.data.BackupFormatException
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.feature.exercise.Attention
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.parent.exportTo
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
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
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/** L'historique que les parents téléchargent : tout ce qui a été proposé, et pourquoi ; jamais le prénom, et jamais rien qui gêne un jeu. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class HistoriqueTest {
    @get:Rule
    val files = TemporaryFolder()
    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private val profiles = FakeProfiles()
    private val progress = FakeProgress()
    private val lina get() = profiles.list.value.first()
    private val folder get() = File(files.root, "historique")
    private var isKept = true
    private val history by lazy {
        GameHistory(folder, scope, enabled = { isKept }) { UserBackup.Content(profiles.list.value, progress.graphemes.value, progress.words.value, progress.skills.value, progress.games.value, mapOf("session_minutes" to 7)) }
    }

    @After
    fun close() = scope.cancel()

    private suspend fun exported() = JSONObject(history.export("0.49.0", now = 5L))

    /** Les fichiers des enfants, sans celui qui dit lequel est à qui. */
    private fun kept() = folder.listFiles().orEmpty().filter { it.name != "noms.txt" }
    private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
    private fun JSONObject.lines(child: Int = 0) = getJSONArray("proposed").getJSONObject(child).getJSONArray("lines").objects()

    /** Une vraie séance : son plan et la raison de chaque jeu, puis chaque exercice, avec ce que l'enfant a fait, et comment. */
    @Test
    fun everythingProposedIsThere() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var now = 100L * SpacedReview.DAY_MS
            val vm = StepSessionViewModel(profiles, progress, FakeSettings(), FakeVoice(), SLATE, clockMs = { now }, history = history)
            backgroundScope.launch { vm.state.collect {} }
            advanceUntilIdle()
            vm.startSession(SessionMode.LETTERS, step = 1)
            advanceUntilIdle()
            val session = vm.state.value.session!!
            val first = session.current as Exercise.LetterListenChoose
            val wrong = first.choices.first { it != first.graphemeId }
            // Rien pendant longtemps : Léo redonne deux fois la consigne, avant et après que l'enfant la redemande. Puis il se trompe.
            now += 9_000L
            repeat(3) { vm.onChildActivity() }
            vm.repeatCurrent()
            advanceUntilIdle()
            vm.onChoiceSelected(wrong)
            advanceUntilIdle()
            vm.onChoiceSelected(first.graphemeId)
            advanceUntilIdle()
            vm.closeAll()
            vm.closeAll()
            advanceUntilIdle()
            history.visited(lina, "GAME", 12, now)

            val file = exported()
            assertEquals(listOf(GameHistory.FORMAT, "0.49.0"), listOf(file.getString("format"), file.getString("appVersion")))
            assertEquals("le journal déjà connu en fait partie", progress.games.value.size, file.getJSONArray("games").length())
            assertEquals(1, file.getJSONArray("skills").length())
            val (opening, played, left, end, page) = file.lines().also { assertEquals(5, it.size) }
            assertEquals(listOf("LETTERS", vm.state.value.level.id, 5), listOf(opening.getString("mode"), opening.getString("level"), opening.getInt("minutes")))
            assertEquals(session.queue.map { it.id to it.practises.id }, opening.getJSONArray("plan").let { plan -> List(plan.length()) { plan.getJSONArray(it).run { getString(0) to getString(1) } } })
            assertEquals("jamais joué : c'est la raison donnée", "UNSEEN", opening.getJSONArray("plan").getJSONArray(0).getString(2))
            assertEquals(listOf(first.id, "letter", 9, "HELPED", true, 1), listOf("id", "skill", "seconds", "outcome", "settled", "mistakes").map(played::get))
            assertEquals(listOf(wrong), played.getJSONArray("wrong").let { all -> List(all.length(), all::getString) })
            assertEquals(first.toString(), played.getString("game"))
            assertEquals("il a réfléchi, réécouté, et Léo l'a relancé", listOf(9_000, 0, 1, 4), listOf("waitedMs", "early", "again", "reminders").map(played::get))
            assertEquals("quitté en route", listOf(session.queue[1].id, false), listOf(left.get("id"), left.get("settled")))
            assertFalse("il n'y a pas touché", left.has("waitedMs"))
            assertEquals(listOf(false, 1, session.queue.size), listOf("finished", "at", "of").map(end::get))
            assertEquals(listOf("GAME", 12), listOf("page", "seconds").map(page::get))
        } finally {
            Dispatchers.resetMain()
        }
    }

    /** D'une séance à la suivante, Léo se souvient de ce qu'il vient de demander. */
    @Test
    fun theNextSessionRemembersTheQuestions() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var now = 100L * SpacedReview.DAY_MS
            val vm = StepSessionViewModel(profiles, progress, FakeSettings(), FakeVoice(), SLATE, clockMs = { now })
            backgroundScope.launch { vm.state.collect {} }
            advanceUntilIdle()
            val asked = List(6) {
                now += 60_000L
                vm.startSession(SessionMode.NUMBERS, step = 1)
                advanceUntilIdle()
                vm.state.value.session!!.queue.filter { it.practises == Skill.QUANTITY || it.practises == Skill.GIVE }.map { it.asks }.also { vm.closeAll() }
            }.flatten()
            assertTrue("$asked", asked.size >= 6)
            assertEquals(asked, asked.distinct())
        } finally {
            Dispatchers.resetMain()
        }
    }

    /** Toucher avant la fin de la consigne se compte par doigt posé ; le temps de réflexion commence quand Léo se tait, même après une absence. */
    @Test
    fun attentionTellsHowTheChildPlays() {
        var now = 1_000L
        val attention = Attention { now }
        attention.starts()
        now += 200
        attention.touches()
        assertEquals("le doigt de l'exercice d'avant", 0, attention.told()["early"])
        now += 2_000
        repeat(3) { attention.touches().also { now += 250 } }
        now += 2_000
        attention.touches()
        assertEquals(2, attention.told()["early"])
        attention.isReady()
        now += 60_000
        attention.isBack()
        attention.isReady()
        now += 3_000
        repeat(2) { attention.touches().also { now += 1_000 } }
        attention.isBack()
        attention.isReady()
        attention.touches()
        assertEquals(listOf<Any?>(3_000L, 2, 0, 0), listOf("waitedMs", "early", "again", "reminders").map(attention.told()::get))
        attention.starts()
        assertEquals(listOf<Any?>(null, 0, 0, 0), listOf("waitedMs", "early", "again", "reminders").map(attention.told()::get))
    }

    /** Dans toutes les classes et toutes les leçons : ni le prénom, ni ses lettres une à une, ni rien d'illisible. */
    @Test
    fun theFirstNameIsNeverWritten() = runBlocking {
        val anouk = ChildProfile(1L, "Anouk", "avatar_renard", 1000L)
        profiles.list.value = listOf(anouk)
        val met = mutableSetOf<String>()
        for (level in SchoolLevel.entries) {
            var named = 0
            for (difficulty in listOf(null, Difficulty.HARD)) for ((seed, skill) in level.skills.withIndex()) {
                val book = difficulty?.let(::allSkillsAt) ?: SkillBook()
                val session = StepGenerator.buildSession(1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(seed), level = level, firstName = anouk.name, skills = book, programme = setOf(skill))
                history.opens(anouk, level, SessionEngine.start(SessionMode.GUIDED, session), book, emptyMap(), 0L)
                for (game in session) history.leaves(anouk, SessionEngine.start(SessionMode.GUIDED, listOf(game)), 5, null, emptyMap(), 0L)
                named += session.count { "Anouk" in it.toString() }
            }
            val file = exported()
            assertFalse("$level", Regex("anouk", RegexOption.IGNORE_CASE).containsMatchIn(file.toString()))
            assertEquals("Enfant 1", file.getJSONArray("profiles").getJSONObject(0).getString("name"))
            val games = file.lines().filter { it.has("game") }
            for (game in games.map { it.getString("game") }) {
                assertFalse(game, game.contains("a, n, o, u, k", ignoreCase = true))
                assertFalse("un objet sans nom : $game", Regex("@[0-9a-f]{4,}").containsMatchIn(game))
            }
            assertTrue("$level : aucun jeu ne cite le prénom, l'essai ne prouve rien", named > 0)
            assertEquals("$level : ceux-là, et seulement ceux-là, sont abrégés", named, games.count { "(id=" !in it.getString("game") })
            met += games.map { it.getString("skill") }
            history.forget(anouk)
        }
        assertEquals("tous les savoir-faire sont passés", emptySet<String>(), Skill.entries.map { it.id }.toSet() - met)
    }

    /** Un enfant effacé ne laisse rien, une ligne coupée ne fait pas perdre les autres, et le fichier ne grossit pas sans fin. */
    @Test
    fun theFileStaysSoundAndSmall() = runBlocking {
        val sacha = ChildProfile(2L, "Sacha", "avatar_ours", 2000L)
        profiles.list.value += sacha
        val session = SessionEngine.start(SessionMode.GUIDED, listOf(Exercise.LetterListenChoose("s1_0", "a", listOf("a", "o"))))
        history.leaves(lina, session, 5, null, emptyMap(), 1L)
        history.leaves(sacha, session, 5, null, emptyMap(), 2L)
        assertEquals(listOf(1L, 2L), exported().let { file -> listOf(0, 1).map { file.lines(it).single().getLong("leaves") } })

        fun fileOfLina() = kept().single { "\"leaves\":1," in it.readText() || "\"leaves\":7," in it.readText() }
        fileOfLina().appendText("{\"leaves\":3,\"ga\n")
        history.leaves(lina, session, 5, null, emptyMap(), 4L)
        assertEquals(listOf(1L, 4L), exported().lines().map { it.getLong("leaves") })

        history.forget(sacha)
        assertEquals(emptyList<JSONObject>(), exported().lines(child = 1))
        history.leaves(sacha, session, 5, null, emptyMap(), 5L)
        assertEquals(1, exported().lines(child = 1).size)
        history.tidy(listOf(lina), now = 6L)
        assertEquals(listOf(fileOfLina()), kept())

        val line = "{\"leaves\":6,\"game\":\"${"x".repeat(1_000)}\"}\n"
        val file = fileOfLina()
        file.writeText(line.repeat((GameHistory.MOST_BYTES / line.length).toInt()))
        history.leaves(lina, session, 5, null, emptyMap(), 7L)
        history.leaves(lina, session, 5, null, emptyMap(), 8L)
        val kept = exported().lines()
        assertEquals("les derniers restent", listOf(7L, 8L), kept.takeLast(2).map { it.getLong("leaves") })
        assertTrue("${kept.size} lignes", file.length() < GameHistory.MOST_BYTES * 2 / 3)
        assertEquals(listOf(file), kept())
    }

    private fun leaves(now: Long) = history.leaves(lina, SessionEngine.start(SessionMode.GUIDED, listOf(Exercise.LetterListenChoose("s1_0", "a", listOf("a", "o")))), 5, null, emptyMap(), now)

    /** Tant que les parents ne l'ont pas demandé, rien ne s'écrit, même quand ils exportent ou effacent. */
    @Test
    fun nothingIsKeptUnlessParentsAsk() = runBlocking {
        isKept = false
        leaves(1L)
        history.visited(lina, "imagier", 20L, 2L)
        assertEquals(emptyList<JSONObject>(), exported().lines())
        assertTrue(history.isEmpty())
        history.tidy(listOf(lina), now = 5L)
        history.clear()
        assertFalse("aucun fichier, aucun dossier", folder.exists())

        isKept = true
        leaves(3L)
        assertEquals(listOf(3L), exported().lines().map { it.getLong("leaves") })
        assertFalse(history.isEmpty())
        isKept = false
        leaves(4L)
        assertEquals("ce qui était gardé reste, jusqu'à ce qu'on l'efface", listOf(3L), exported().lines().map { it.getLong("leaves") })
        history.clear()
        assertTrue(history.isEmpty())
        assertFalse(folder.exists())
    }

    /** Une ligne ne reste pas plus de trente jours, et le nom du fichier ne dit pas quand l'enfant a été inscrit. */
    @Test
    fun whatIsKeptIsShortAndNameless() = runBlocking {
        // Le fichier d'une version plus ancienne portait la date de création du profil.
        folder.mkdirs()
        File(folder, "${lina.createdAt}.txt").writeText("{\"leaves\":10}\n{\"visited\":20}\n")
        leaves(30L)
        assertEquals(3, exported().lines().size)
        val file = kept().single()
        assertTrue(file.name, Regex("[0-9a-f-]{36}\\.txt").matches(file.name))

        val month = GameHistory.KEPT_DAYS * SpacedReview.DAY_MS
        history.tidy(listOf(lina), now = month + 20L)
        assertEquals(listOf("{\"visited\":20}"), file.readLines().take(1))
        history.tidy(listOf(lina), now = month + 31L)
        assertEquals(emptyList<File>(), kept())
        assertTrue(history.isEmpty())
    }

    /** Un disque plein ne se voit pas en plein jeu ; mais le téléchargement, lui, n'annonce que ce qui est écrit. */
    @Test
    fun aFullDiskDisturbsNothing() = runBlocking {
        folder.writeText("un fichier à la place du dossier : rien ne peut s'y écrire")
        history.leaves(lina, SessionEngine.start(SessionMode.GUIDED, listOf(Exercise.LetterListenChoose("s1_0", "a", listOf("a", "o")))), 5, null, emptyMap(), 1L)
        assertEquals(emptyList<JSONObject>(), exported().lines())

        val written = ByteArrayOutputStream()
        assertEquals("Historique enregistré.", exportTo(history) { written })
        assertEquals("Impossible d'enregistrer l'historique.", exportTo(history) { throw IOException("plus de place") })
        assertEquals("Impossible d'enregistrer l'historique.", exportTo(history) { null })
        // Importé par erreur, ce fichier n'est pas pris pour une sauvegarde.
        val refused = assertThrows(BackupFormatException::class.java) { UserBackup.decode(written.toString()) }
        assertEquals("Ce fichier n'est pas une sauvegarde Klémo.", refused.message)
    }
}

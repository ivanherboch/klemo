package com.ivanherboch.klemo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.data.BackupFormatException
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.feature.devtools.DevReport
import com.ivanherboch.klemo.feature.devtools.DevTool
import com.ivanherboch.klemo.feature.devtools.DevToolsActions
import com.ivanherboch.klemo.feature.devtools.DevToolsContent
import com.ivanherboch.klemo.feature.devtools.DevToolsState
import com.ivanherboch.klemo.feature.devtools.DevToolsViewModel
import com.ivanherboch.klemo.feature.devtools.ReportSheetContent
import com.ivanherboch.klemo.feature.devtools.toFix
import com.ivanherboch.klemo.feature.devtools.upTo
import com.ivanherboch.klemo.feature.drawinglab.Drawing
import com.ivanherboch.klemo.feature.drawinglab.DrawingPage
import com.ivanherboch.klemo.feature.parent.inSentence
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.JudgedBench
import com.ivanherboch.klemo.review.ReviewCounts
import com.ivanherboch.klemo.review.Verdict
import com.ivanherboch.klemo.ui.tied
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceItem
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** L'aide au développement : un menu qui tient sur un écran, et un seul bilan, où tout se retrouve sans le prénom. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AideAuDeveloppementTest {
    @get:Rule
    val rule = createComposeRule()

    @get:Rule
    val files = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private val profiles = FakeProfiles(listOf(ChildProfile(1L, "Lina", "avatar_renard", 1000L), ChildProfile(2L, "Tom", "avatar_renard", 2000L)))
    private val settings = FakeSettings()
    private val lina get() = profiles.list.value.first()
    private val history by lazy {
        GameHistory(File(files.root, "historique"), scope, enabled = { settings.settings.value.keepsHistory }) {
            UserBackup.Content(profiles.list.value, emptyList(), emptyList(), emptyList(), emptyList(), emptyMap())
        }
    }
    private val sounds = MutableStateFlow(
        JudgedBench(
            listOf("so", "sa", "si").map { BenchSound(listOf(VoiceItem("syl_$it", VoiceCategory.SYLLABLE, it, it)), it.hashCode()) },
            mapOf("syl_so" to ItemReview(Verdict.GOOD), "syl_sa" to ItemReview(Verdict.BAD, "Lina et Tom entendent za", setOf(Flaw.OTHER_SOUND))),
        ),
    )
    private val drawings = MutableStateFlow(JudgedBench(listOf("Pomme", "Poire").map { Drawing("mot_$it", DrawingPage.WORDS, listOf(it)) }, emptyMap()))
    private val outbox get() = File(files.root, "share")
    private val vm by lazy { DevToolsViewModel(profiles, settings, history, sounds, drawings, FakeVoice(), outbox, work = Dispatchers.Unconfined, clockMs = { 30L }) }

    @After
    fun close() = scope.cancel()

    private fun playAndFlag() {
        history.leaves(lina, ExerciseSessionState(SessionMode.GUIDED, listOf(LETTER)), 5, Outcome.ALONE, emptyMap(), 10L, asked = "Où est écrit Lina ?")
        runBlocking { history.says(lina, history.games(lina).single().copy(review = ItemReview(comment = "trop vite pour Lina, mais pas pour Tom", flaws = setOf(Flaw.TOO_HARD))), now = 20L) }
    }

    // ---- Le bilan ----

    /** Sons, dessins, jeux et historique : tout y est, le prénom n'y est nulle part, et le texte se lit sans l'historique. */
    @Test
    fun oneReportHoldsEverything() = runBlocking {
        settings.setKeepsHistory(true)
        playAndFlag()
        val report = vm.report()
        assertEquals("1 son, 1 jeu", report.toFix)
        for (line in listOf(
            "- **À corriger** : 1 son, 1 jeu",
            "- **Voix** : Clara, vitesse 0,85×",
            "- **Jugés** : 2 sons sur 3 (1 bons, 1 mauvais)",
            "- [Mauvais] **sa** (`syl_sa`) → « sa » — autre son, {prénom} et {prénom} entendent za",
            "- **Jugés** : 0 dessins sur 2 (0 bons, 0 mauvais)",
            "# Les jeux de l'enfant 1, ${settings.settings.value.levelOf(lina).inSentence}",
            "# Les jeux de l'enfant 2, ${settings.settings.value.levelOf(profiles.list.value[1]).inSentence}",
            "- **Reproche** : trop dur, trop vite pour {prénom}, mais pas pour {prénom}",
            "- **Consigne** : « Où est écrit {prénom} ? »",
        )) assertTrue("$line\n---\n${report.text}", line in report.text.lines())
        assertTrue("la version et l'appareil", report.text.startsWith("# Klémo — Bilan (v${BuildConfig.VERSION_NAME})") && "- **Appareil** : " in report.text)
        for (name in listOf("Lina", "Tom")) assertFalse(report.file, name in report.file)

        // `scripts/historique.py` prend la seule ligne qui commence par une accolade.
        assertTrue(report.text.lines().none { it.startsWith("{") })
        val past = JSONObject(report.file.lines().single { it.startsWith("{") })
        assertEquals("klemo-historique", past.getString("format"))
        assertEquals("TOO_HARD", past.getJSONArray("proposed").getJSONObject(0).getJSONArray("lines").getJSONObject(1).getJSONArray("flaws").getString(0))

        // Importé par erreur, il n'est pas pris pour une sauvegarde.
        assertThrows(BackupFormatException::class.java) { UserBackup.decode(report.file) }
        Unit
    }

    /** Sans l'accord des parents, l'historique n'y est pas, même s'il en reste de l'époque où il était allumé. */
    @Test
    fun theHistoryIsThereOnlyIfParentsKeepIt() = runBlocking {
        settings.setKeepsHistory(true)
        playAndFlag()
        settings.setKeepsHistory(false)
        val report = vm.report()
        assertNull(report.history)
        assertEquals(report.text, report.file)
        assertTrue(report.text, "L'historique des jeux est éteint." in report.text)
        assertTrue("ce que les parents ont signalé compte quand même", "- **Reproche** : trop dur" in report.text)
    }

    @Test
    fun whatIsToFixInWords() {
        assertEquals("rien pour l'instant", toFix(0, 0, 0))
        assertEquals("8 sons, 1 dessin, 2 jeux", toFix(8, 1, 2))
        assertEquals("ab\n…\nLa suite est dans le fichier.", "ab\ncd\nef".upTo(4))
        assertEquals("ab\ncd", "ab\ncd".upTo(5))
    }

    /** Le fichier partagé se retrouve d'une autre application, et part avec l'historique qu'on efface. */
    @Test
    fun clearingLeavesNoCopyBehind() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            /** L'historique se lit sur un autre fil : on lui laisse le temps de répondre. */
            fun until(what: String, seen: (DevToolsState) -> Boolean): DevToolsState {
                repeat(1_000) {
                    advanceUntilIdle()
                    if (seen(vm.state.value)) return vm.state.value
                    Thread.sleep(5)
                }
                throw AssertionError("$what : ${vm.state.value}")
            }
            backgroundScope.launch { vm.state.collect {} }
            settings.setKeepsHistory(true)
            playAndFlag()
            val report = vm.report()
            assertEquals(report.file, vm.toShare(report)!!.readText())
            vm.refresh()
            val full = DevToolsState("Lina", sounds.value.counts, drawings.value.counts, games = 1, flaggedGames = 1, keepsHistory = true, historyEmpty = false)
            until("tout est compté") { it == full }
            var done = false
            vm.clearHistory { done = true }
            until("tout est effacé") { done && it == full.copy(games = 0, flaggedGames = 0, historyEmpty = true) }
            assertFalse(outbox.exists())

            // Un disque plein : il reste le texte à partager.
            outbox.writeText("un fichier à la place du dossier")
            assertNull(vm.toShare(report))
        } finally {
            Dispatchers.resetMain()
        }
    }

    // ---- L'écran ----

    private val usual = DevToolsState("Lina", ReviewCounts(420, 412, 8), ReviewCounts(584, 0, 0), games = 38, gamesToCheck = 3, flaggedGames = 2, keepsHistory = true, historyEmpty = false)

    private fun menu(name: String, device: Device, state: DevToolsState = usual, fontScale: Float = 1f) {
        rule.prepare(device) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) { DevToolsContent(state, DevToolsActions()) }
        }
        rule.capture("dev_tools_$name")
    }

    @Test @Config(qualifiers = PHONE)
    fun phone() {
        menu("phone", Device.PHONE)
        rule.onNodeWithContentDescription("8 sons à revoir").assertExists()
        rule.onNodeWithContentDescription("584 dessins à revoir").assertExists()
        rule.onNodeWithText("412 bons, 8 mauvais").assertExists()
        rule.onNodeWithText("584 dessins, aucun jugé").assertExists()
        rule.onNodeWithText("3 jeux où Lina a buté").assertExists()
        rule.onNodeWithContentDescription("3 jeux à revoir").assertExists()
    }

    /** Tout est bon : plus de rond rouge. Et l'historique éteint se dit. */
    @Test @Config(qualifiers = PHONE)
    fun nothingLeftToDo() {
        menu("done_phone", Device.PHONE, DevToolsState("Lina", ReviewCounts(420, 420, 0), ReviewCounts(584, 583, 0), games = 0))
        rule.onNodeWithText("Les 420 sons sont bons").assertExists()
        rule.onNodeWithContentDescription("sons à revoir", substring = true).assertDoesNotExist()
        rule.onNodeWithContentDescription("Un dessin à revoir").assertExists()
        rule.onNodeWithText("L'historique est éteint").assertExists()
    }

    @Test @Config(qualifiers = SMALL)
    fun smallPhoneInBigLetters() = menu("small_big", Device.PHONE, fontScale = 1.5f)

    @Test @Config(qualifiers = LANDSCAPE)
    fun lyingPhone() = menu("landscape", Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun tablet() = menu("tablet", Device.TABLET)

    /** Chaque ligne ouvre son outil ; l'historique s'allume d'un appui et ne s'efface que s'il y a quelque chose. */
    @Test @Config(qualifiers = PHONE)
    fun everythingIsOneTouchAway() {
        val opened = mutableListOf<DevTool>()
        var sent = 0
        var cleared = 0
        var state by mutableStateOf(DevToolsState())
        val actions = DevToolsActions(onOpen = { opened += it }, onSend = { sent++ }, onSetKeepsHistory = { state = state.copy(keepsHistory = it) }, onClearHistory = { cleared++ })
        rule.prepare(Device.PHONE) { DevToolsContent(state, actions) }
        for (tool in listOf("Banc d'écoute", "Banc des dessins", "Banc des jeux", "Aider Léo à mieux lire")) rule.onNode(hasText(tool) and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText("Envoyer le bilan") and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText("Garder l'historique des jeux") and isToggleable()).performScrollTo().performClick()
        rule.runOnIdle {
            assertEquals(DevTool.entries, opened)
            assertEquals(1, sent)
            assertTrue(state.keepsHistory)
        }
        rule.onNode(hasText("Ce qu'il garde, comment l'effacer") and hasClickAction()).performScrollTo().performClick()
        rule.onNode(hasText("Rien à effacer") and hasClickAction()).assertIsNotEnabled()
        state = usual
        rule.onNode(hasText("Effacer l'historique") and hasClickAction()).performScrollTo().assertIsEnabled()
        rule.capture("dev_tools_history_phone")
        rule.onNode(hasText("Effacer l'historique") and hasClickAction()).performClick()
        rule.runOnIdle { assertEquals(1, cleared) }
    }

    private fun sheet(name: String, device: Device, report: DevReport?, fontScale: Float = 1f) {
        rule.prepare(device) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                DevToolsContent(usual, DevToolsActions())
                ReportSheetContent(report, onShare = {}, onSave = {}, onCopy = {}, onClose = {})
            }
        }
        rule.capture("dev_report_$name")
    }

    private fun sample() = runBlocking {
        settings.setKeepsHistory(true)
        playAndFlag()
        vm.report()
    }

    /** On peut lire ce qui part avant de l'envoyer. */
    @Test @Config(qualifiers = PHONE)
    fun reportOnAPhone() {
        sheet("phone", Device.PHONE, sample())
        rule.onNodeWithText("À corriger : 1 son, 1 jeu.".tied()).assertExists()
        rule.onNode(hasText("Voir le bilan") and hasClickAction()).performScrollTo().performClick()
        rule.onNodeWithText("- **À corriger** : 1 son, 1 jeu", substring = true).performScrollTo()
        rule.capture("dev_report_open_phone")
    }

    @Test @Config(qualifiers = SMALL)
    fun reportInBigLetters() = sheet("small_big", Device.PHONE, sample(), fontScale = 1.5f)

    @Test @Config(qualifiers = PHONE)
    fun nothingIsSentBeforeItIsReady() {
        sheet("preparing_phone", Device.PHONE, null)
        for (button in listOf("Partager", "Télécharger", "Copier")) rule.onNode(hasText(button) and hasClickAction()).assertIsNotEnabled()
    }

    private companion object {
        val LETTER = Exercise.LetterListenChoose("s1_0", "a", listOf("a", "o"))
    }
}

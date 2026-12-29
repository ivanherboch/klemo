package com.ivanherboch.klemo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.Line
import com.ivanherboch.klemo.content.ParentCode
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.feature.home.AlphabetActions
import com.ivanherboch.klemo.feature.home.AlphabetScreen
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.HOME_HINT_MS
import com.ivanherboch.klemo.feature.home.HomeActions
import com.ivanherboch.klemo.feature.parent.GATE_IDLE_MS
import com.ivanherboch.klemo.feature.parent.ParentGateDialog
import com.ivanherboch.klemo.ui.BubblePlay
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.ui.LeoTrick
import com.ivanherboch.klemo.ui.LetterTracingCanvas
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalOutside
import com.ivanherboch.klemo.ui.Outside
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.feature.exercise.Spoken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Gestes maladroits d'un enfant de 4-5 ans sur les vrais écrans : doigt qui glisse, paume posée, appuis au hasard. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h760dp-xxhdpi")
class PetitsGestesEcranTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(content: @Composable () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(
                LocalIsTwoPane provides false,
                LocalCompactHeight provides false,
                LocalIsTablet provides false,
                LocalOutside provides Outside(Moment.SPRING),
            ) {
                KlemoTheme { ChildZone { Box(Modifier.fillMaxSize()) { content() } } }
            }
        }
        rule.waitForIdle()
    }

    private fun node(description: String): SemanticsNodeInteraction = rule.onNodeWithContentDescription(description)

    private val log = mutableListOf<String>()

    @Composable
    private fun Home() = ChildHomeScreen(
        state = ChildHomeState(loaded = true, activeProfile = ChildProfile(1L, "Lina", "avatar_renard", 1000L)),
        actions = HomeActions(
            onQuickPlay = { log += "jouer" },
            onOpenGame = { log += it.name },
            onLeoTrick = { log += it.name },
            onNameTap = { log += "prénom" },
            onIdleReminder = { log += "relance" },
            onOpenParents = { log += "parents" },
        ),
    )

    @Composable
    private fun Session(session: ExerciseSessionState, listening: Boolean = false) = StepExerciseScreen(
        state = StepUiState(session = session),
        session = session,
        spoken = rememberUpdatedState(Spoken(listening = listening)),
        actions = ExerciseActions(
            onExit = { log += "sortie" },
            onChoiceSelected = { log += "choix:$it" },
            onTileTapped = { log += "tuile:$it" },
            onNextTap = { log += "coup" },
            onPiecePlaced = { piece, _ -> log += "pièce:$piece" },
            onRepeat = { log += "léo" },
            onInteractiveCompleted = { log += "fait" },
            onAskLeave = { log += "question" },
            onStay = { log += "reste" },
        ),
    )

    private val lama = Exercise.WordBuildSyllables("wb1", "lama", listOf("ma", "la", "si", "ro"))

    /** Un appui suffit : ni attente, ni mode d'emploi. */
    @Test
    fun oneTapOnTheLockGoesToTheParentsDoor() {
        show { Home() }
        node("Espace parents").performClick()
        rule.runOnIdle { assertEquals(listOf("parents"), log) }
    }

    /** Le prénom se voit, et se touche pour être épelé ; il ne change jamais d'enfant. */
    @Test
    fun theChildsNameIsOnTheHomeScreen() {
        show { Home() }
        rule.onNodeWithText("LINA").assertIsDisplayed()
        node("Ton prénom : Lina, touche pour entendre ses lettres").performClick()
        rule.runOnIdle { assertEquals(listOf("prénom"), log) }
    }

    /** Léo est un jouet : chaque toucher fait un autre tour, et il finit le sien avant d'en commencer un autre. */
    @Test
    fun touchingLeoMakesHimPlay() {
        rule.mainClock.autoAdvance = false
        show { Home() }
        val leo = node("Léo le renardeau, touche pour jouer avec lui")
        for (trick in LeoTrick.entries + LeoTrick.entries.first()) {
            log.clear()
            leo.performClick()
            rule.mainClock.advanceTimeBy(300L)
            repeat(3) { leo.performClick() }
            rule.mainClock.advanceTimeBy(2_000L)
            assertEquals(listOf(trick.name), log)
        }
    }

    /** Une bulle éclate sous le doigt, et n'enlève jamais son appui à un bouton. */
    @Test
    fun bubblesNeverStealATouch() {
        rule.mainClock.autoAdvance = false
        show { BubblePlay(Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize().testTag("bouton").clickable { log += "bouton" }) } }
        rule.mainClock.advanceTimeBy(3_000L)
        rule.onNodeWithTag("bouton").performClick()
        rule.mainClock.advanceTimeBy(100L)
        assertEquals(listOf("bouton"), log)
    }

    @Test
    fun hesitatingChildIsRemindedOnlyOnce() {
        show { Home() }
        rule.mainClock.advanceTimeBy(HOME_HINT_MS * 4)
        rule.waitForIdle()
        assertEquals(listOf("relance"), log)
    }

    // ---- La porte des parents ----

    @Composable
    private fun Gate() = ParentGateDialog(ParentCode(42), onSuccess = { log += "ouvert" }, onDismiss = { log += "fermé" }, onRefused = { log += "refusé" }, onMistake = { log += "faux" })

    private fun type(digits: String) = digits.forEach { node("$it").performClick() }

    @Test
    fun theDoorOpensOnTheSecondDigit() {
        show { Gate() }
        rule.onNodeWithText("Tapez quarante-deux").assertIsDisplayed()
        type("4")
        rule.runOnIdle { assertEquals(emptyList<String>(), log) }
        type("2")
        rule.runOnIdle { assertEquals(listOf("ouvert"), log) }
    }

    /** Un adulte qui rate une touche a droit à un autre nombre ; l'enfant qui tape au hasard est raccompagné à la deuxième erreur. */
    @Test
    fun twoWrongNumbersCloseTheDoor() {
        show { Gate() }
        type("24")
        rule.runOnIdle { assertEquals(listOf("faux"), log) }
        rule.onNodeWithText("Tapez quarante-deux").assertDoesNotExist()
        rule.onNodeWithText("Ce n'était pas le bon nombre. Essayez celui-ci.").assertIsDisplayed()
        // Jamais demandé : deux fois le même chiffre.
        type("11")
        rule.runOnIdle { assertEquals(listOf("faux", "faux", "refusé"), log) }
    }

    @Test
    fun aSlipIsForgiven() {
        show { Gate() }
        type("43")
        type(ParentGate.codes.first { rule.onAllNodesWithText("Tapez ${it.words}").fetchSemanticsNodes().isNotEmpty() }.digits)
        rule.runOnIdle { assertEquals(listOf("faux", "ouvert"), log) }
    }

    /** L'enfant a touché le cadenas et ne sait pas quoi faire : la porte se referme toute seule, mais pas pendant qu'on tape. */
    @Test
    fun theDoorClosesByItself() {
        rule.mainClock.autoAdvance = false
        show { Gate() }
        rule.mainClock.advanceTimeBy(GATE_IDLE_MS - 1_000L)
        type("4")
        rule.mainClock.advanceTimeBy(GATE_IDLE_MS - 1_000L)
        assertEquals(emptyList<String>(), log)
        rule.mainClock.advanceTimeBy(2_000L)
        assertEquals(listOf("fermé"), log)
    }

    @Test
    fun backDuringASessionAsksBeforeLeaving() {
        val started = SessionEngine.start(SessionMode.WORDS, listOf(lama, lama.copy(id = "wb2")))
            .copy(completedOriginalIds = setOf("wb1"), index = 1)
        show { Session(started) }
        node("Retour").performClick()
        node("Continuer à jouer").performClick()
        rule.runOnIdle { assertEquals(listOf("question", "reste"), log) }
        node("Retour").performClick()
        node("Arrêter et revenir au menu").performClick()
        rule.runOnIdle { assertEquals(listOf("question", "reste", "question", "sortie"), log) }
    }

    @Test
    fun backBeforeAnyAnswerLeavesDirectly() {
        show { Session(SessionEngine.start(SessionMode.WORDS, listOf(lama))) }
        node("Retour").performClick()
        rule.runOnIdle { assertEquals(listOf("sortie"), log) }
    }

    @Test
    fun shakyTapsAndUpwardDragsBothPlaceTheTile() {
        show { Session(SessionEngine.start(SessionMode.WORDS, listOf(lama))) }
        // Doigt qui glisse de 30 dp en appuyant : c'est un appui.
        node("Tuile la").performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(4.dp.toPx(), 3.dp.toPx())) }
            up()
        }
        rule.runOnIdle { assertEquals(listOf("tuile:la"), log) }
        // Tuile tirée vers les cases.
        node("Tuile ma").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, -12.dp.toPx())) }
            up()
        }
        rule.runOnIdle { assertEquals(listOf("tuile:la", "tuile:ma"), log) }
    }

    @Test
    fun slideStartedByTheChildFinishesAlone() {
        val ex = Exercise.SyllableSlideBlend("sl", StepContent.syllableByWritten.getValue("ma"))
        show { Session(SessionEngine.start(SessionMode.SYLLABLES, listOf(ex))) }
        node("Glisse m vers a").performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(8.dp.toPx(), 0f)) }
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf("fait"), log)
    }

    /** Tant que Léo parle, aucune réponse ne réagit ; ensuite, toutes. */
    private fun answersWaitForLeo(mode: SessionMode, ex: Exercise, expected: String, answer: () -> Unit) {
        var listening by mutableStateOf(true)
        show { Session(SessionEngine.start(mode, listOf(ex)), listening) }
        answer()
        rule.waitForIdle()
        assertEquals("Léo parle encore", emptyList<String>(), log)
        listening = false
        rule.waitForIdle()
        answer()
        rule.waitForIdle()
        assertEquals(listOf(expected), log)
    }

    @Test
    fun lettersWaitForLeo() = answersWaitForLeo(SessionMode.LETTERS, Exercise.LetterListenChoose("l", "m", listOf("m", "a", "s")), "choix:m") {
        node("Son m").performClick()
    }

    @Test
    fun picturesWaitForLeo() = answersWaitForLeo(SessionMode.EARS, Exercise.RobotWord("r", "lapin", listOf("chat", "lapin")), "choix:chat") {
        rule.onAllNodesWithContentDescription("Image à choisir")[0].performClick()
    }

    @Test
    fun tilesWaitForLeo() = answersWaitForLeo(SessionMode.WORDS, lama, "tuile:la") {
        node("Tuile la").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, -12.dp.toPx())) }
            up()
        }
    }

    @Test
    fun theDrumWaitsForLeo() = answersWaitForLeo(SessionMode.EARS, Exercise.SyllableDrum("d", "pantalon"), "coup") {
        node("Tambour : tape une fois par syllabe").performClick()
    }

    @Test
    fun theObjectsToGiveWaitForLeo() = answersWaitForLeo(SessionMode.NUMBERS, giving(Countable.APPLE, 3), "pièce:1") {
        rule.onAllNodesWithContentDescription("Donner une pomme")[1].performClick()
    }

    @Test
    fun slidingWaitsForLeo() = answersWaitForLeo(SessionMode.SYLLABLES, Exercise.SyllableSlideBlend("sl", StepContent.syllableByWritten.getValue("ma")), "fait") {
        node("Glisse m vers a").performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(8.dp.toPx(), 0f)) }
            up()
        }
    }

    @Test
    fun tracingWaitsForLeo() = answersWaitForLeo(SessionMode.LETTERS, Exercise.LetterTrace("t", "l"), "fait") {
        trace("Trace la lettre l avec ton doigt, ou touche le point orange", "l")
    }

    /** Le trait passe par tous les points de [sign], comme un doigt d'enfant appliqué. */
    private fun trace(description: String, sign: String) = node(description).performTouchInput {
        for (stroke in LetterStrokes.strokesFor(sign)) {
            down(Offset(stroke.first().x * width, stroke.first().y * height))
            stroke.forEach { moveTo(Offset(it.x * width, it.y * height)) }
            up()
        }
    }

    @Test
    fun aDigitIsTracedLikeALetterOnceLeoHasSpoken() = answersWaitForLeo(SessionMode.NUMBERS, Exercise.DigitTrace("t", 4), "fait") {
        trace("Trace le chiffre 4 avec ton doigt, ou touche le point orange", "4")
    }

    /** Petite section : les points, les traits, le rond et les boucles se tracent avec le même doigt, et rien d'autre à l'écran. */
    @Test
    fun linesAreTracedOnceLeoHasSpoken() = answersWaitForLeo(SessionMode.LETTERS, Exercise.LineTrace("t", Line.LOOPS), "fait") {
        trace("Trace des boucles avec ton doigt, ou touche le point orange", Line.LOOPS.sign)
    }

    @Test
    fun everyLineCanBeFinished() {
        for (line in Line.entries) assertTrue("$line", LetterStrokes.isTraceable(line.sign))
        show {
            LetterTracingCanvas(
                graphemeId = Line.DOTS.sign,
                display = null,
                name = Line.DOTS.spoken,
                letterStyle = LetterStyle.UPPERCASE,
                completed = false,
                onLetterCompleted = { log += "fini" },
                modifier = Modifier.size(320.dp).testTag("ardoise"),
            )
        }
        for (dot in LetterStrokes.strokesFor(Line.DOTS.sign)) {
            rule.onNodeWithTag("ardoise").performTouchInput { click(Offset(dot.first().x * width, dot.first().y * height)) }
        }
        assertEquals(listOf("fini"), log)
    }

    private val countToSix = Exercise.Recite("c", Skill.COUNTING, listOf("un", "deux", "trois", "quatre", "cinq", "six"), (1..6).map { it.toString() })

    @Test
    fun theTrainWaitsForLeo() = answersWaitForLeo(SessionMode.NUMBERS, countToSix, "coup") {
        node("Ajouter un wagon au train").performClick()
    }

    private val lesson = Exercise.Look("r", Skill.PLANTS, listOf(Face.Photo("feuille"), Face.Photo("sapin")), listOf("La feuille.", "Le sapin."), "Ce sont des plantes.")

    /** Une leçon n'a rien à trouver : seul le bouton vert fait avancer, et seulement quand Léo a tout dit. */
    @Test
    fun aLessonWaitsForLeoThenForTheGreenButton() = answersWaitForLeo(SessionMode.DISCOVER, lesson, "fait") {
        node("Exercice suivant").performClick()
    }

    @Test
    fun palmOnTheSlateDoesNotBlockTracing() {
        show {
            LetterTracingCanvas(
                graphemeId = "l",
                display = "l",
                letterStyle = LetterStyle.UPPERCASE,
                completed = false,
                onLetterCompleted = { log += "lettre" },
                modifier = Modifier.size(320.dp).testTag("ardoise"),
            )
        }
        rule.onNodeWithTag("ardoise").performTouchInput {
            // La paume se pose en premier et ne bouge plus.
            down(0, Offset(width * 0.95f, height * 0.95f))
            for (stroke in LetterStrokes.strokesFor("l")) {
                down(1, Offset(stroke.first().x * width, stroke.first().y * height))
                stroke.forEach { moveTo(1, Offset(it.x * width, it.y * height)) }
                up(1)
            }
            up(0)
        }
        rule.runOnIdle { assertEquals(listOf("lettre"), log) }
    }

    private fun showSlate(sign: String) = show {
        LetterTracingCanvas(
            graphemeId = sign,
            display = sign,
            letterStyle = LetterStyle.UPPERCASE,
            completed = false,
            onLetterCompleted = { log += "lettre" },
            modifier = Modifier.size(320.dp).testTag("ardoise"),
        )
    }

    /** Un grand geste ne laisse à l'écran que deux ou trois positions : l'encre passe quand même partout. */
    @Test
    fun aVeryFastFingerLeavesNoGap() {
        showSlate("t")
        rule.onNodeWithTag("ardoise").performTouchInput {
            for (stroke in LetterStrokes.strokesFor("t")) {
                down(Offset(stroke.first().x * width, stroke.first().y * height))
                moveTo(Offset(stroke.last().x * width, stroke.last().y * height))
                up()
            }
        }
        rule.runOnIdle { assertEquals(listOf("lettre"), log) }
    }

    @Test
    fun fourShakyTapsMakeAStrokeAndAFarFingerDoesNothing() {
        showSlate("i")
        val slate = rule.onNodeWithTag("ardoise")
        slate.performTouchInput {
            down(Offset(width * 0.1f, height * 0.7f))
            repeat(12) { moveBy(Offset(0f, -10.dp.toPx())) }
            up()
        }
        rule.runOnIdle { assertEquals(emptyList<String>(), log) }
        val points = LetterStrokes.strokesFor("i").first()
        for (quarter in 0..3) slate.performTouchInput {
            val spot = points[points.lastIndex * quarter / 4]
            down(Offset(spot.x * width, spot.y * height))
            moveBy(Offset(5.dp.toPx(), 0f))
            up()
        }
        rule.runOnIdle { assertEquals(listOf("lettre"), log) }
    }

    private fun showLetterB(canTurn: Boolean = true, level: SchoolLevel = SchoolLevel.MOYENNE) = show {
        AlphabetScreen(
            state = ChildHomeState(
                loaded = true,
                openAlphabet = true,
                activeProfile = ChildProfile(1L, "Lina", "avatar_renard", 1000L),
                settings = KlemoSettings(activeProfileId = 1L, schoolLevels = mapOf(1L to level)),
                alphabetLetter = AlphabetContent.byLetter.getValue("b"),
                canTurn = canTurn,
            ),
            actions = AlphabetActions(
                onSpeakLetter = { log += "écoute" },
                onPrevLetter = { log += "précédente" },
                onNextLetter = { log += "suivante" },
                onShowAllLetters = { log += "toutes" },
                onPlayLetters = { log += "jeu" },
                onTraceCompleted = { log += "tracée" },
            ),
        )
    }

    @Test
    fun alphabetCardSpeaksWhereverItIsTouched() {
        showLetterB()
        val card = node("Lettre b, une banane. Touche pour écouter.")
        for (spot in listOf(0.1f to 0.1f, 0.5f to 0.2f, 0.5f to 0.7f, 0.9f to 0.95f)) {
            card.performTouchInput { click(Offset(width * spot.first, height * spot.second)) }
        }
        rule.runOnIdle { assertEquals(List(4) { "écoute" }, log) }
    }

    @Test
    fun alphabetPageTurnsWithTheFingerOrTheGreenArrow() {
        showLetterB()
        val card = node("Lettre b, une banane. Touche pour écouter.")
        card.performTouchInput { swipeLeft() }
        card.performTouchInput { swipeRight() }
        node("Lettre suivante").performClick()
        rule.runOnIdle { assertEquals(listOf("suivante", "précédente", "suivante"), log) }
    }

    private val toTrace = "Trace la lettre b avec ton doigt, ou touche le point orange"

    private fun traceB() = node(toTrace).performTouchInput {
        for (stroke in LetterStrokes.strokesFor("b")) {
            down(Offset(stroke.first().x * width, stroke.first().y * height))
            stroke.forEach { moveTo(Offset(it.x * width, it.y * height)) }
            up()
        }
    }

    /** La lettre se trace sur sa propre page, sans rien ouvrir ; finie, elle peut s'effacer pour recommencer. */
    @Test
    fun aLetterIsTracedOnItsOwnPage() {
        showLetterB()
        traceB()
        node("Tracé fini : la lettre b").assertIsDisplayed()
        node("Tracer encore").performClick()
        node(toTrace).assertIsDisplayed()
        node("Jouer avec les lettres et leurs sons").performClick()
        rule.runOnIdle { assertEquals(listOf("tracée", "écoute", "jeu"), log) }
    }

    /** On écoute d'abord : le doigt trace quand Léo a nommé la lettre. */
    @Test
    fun tracingWaitsForTheNameOfTheLetter() {
        showLetterB(canTurn = false)
        traceB()
        node(toTrace).assertIsDisplayed()
        rule.runOnIdle { assertEquals(emptyList<String>(), log) }
    }

    /** Avant 4 ans, on regarde et on écoute les lettres : on ne les trace pas encore. */
    @Test
    fun petiteSectionDoesNotTraceLetters() {
        showLetterB(level = SchoolLevel.PETITE)
        node("Lettre b, une banane. Touche pour écouter.").assertIsDisplayed()
        rule.onNodeWithContentDescription(toTrace).assertDoesNotExist()
    }

    /** L'abécédaire avait plus de trente touches : une lettre, sa photo et cinq boutons suffisent. */
    @Test
    fun alphabetShowsOnlyAFewThingsToTouch() {
        showLetterB()
        rule.onAllNodes(hasClickAction()).assertCountEquals(6)
    }
}

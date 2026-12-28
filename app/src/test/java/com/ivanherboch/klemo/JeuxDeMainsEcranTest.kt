package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Book
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.LeoPart
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.Piece
import com.ivanherboch.klemo.content.Place
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.Spoken
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.ui.ChildZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** La boîte à jouets sous de petits doigts : glisser, toucher, lâcher à côté, poser la main. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
class JeuxDeMainsEcranTest {
    @get:Rule
    val rule = createComposeRule()

    private val log = mutableListOf<String>()
    private var session by mutableStateOf(ExerciseSessionState(SessionMode.TOYS, emptyList()))
    private var listening by mutableStateOf(false)

    private fun show(ex: Exercise, page: Int = 0) {
        session = ExerciseSessionState(SessionMode.TOYS, listOf(ex), totalPlanned = 4, page = page)
        rule.prepare(Device.PHONE) {
            ChildZone {
                Box(Modifier.fillMaxSize()) {
                    StepExerciseScreen(
                        StepUiState(session = session), session,
                        ExerciseActions(
                            onPiecePlaced = { piece, spot ->
                                log += "$piece>$spot"
                                session = SessionEngine.place(session, piece, spot).state
                            },
                            onPieceTaken = { session = SessionEngine.takeBack(session, it) },
                            onHandedOver = { session = SessionEngine.handOver(session).state },
                            onChoiceSelected = { log += it },
                            onPlayNoise = { log += it.name },
                            onPlayAnswer = { log += "nom" },
                            onRepeat = { log += "encore" },
                            onInteractiveCompleted = { log += "suite" },
                        ),
                        spoken = rememberUpdatedState(Spoken(listening = listening)),
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun node(description: String): SemanticsNodeInteraction = rule.onNodeWithContentDescription(description, substring = true)

    private fun centerOf(description: String): Offset = node(description).fetchSemanticsNode().boundsInRoot.center

    private fun touch(what: TouchInjectionScope.() -> Unit) {
        rule.onRoot().performTouchInput(what)
        rule.waitForIdle()
    }

    private fun TouchInjectionScope.slide(from: Offset, to: Offset, finger: Int = 0) {
        down(finger, from)
        for (step in 1..8) moveTo(finger, from + (to - from) * (step / 8f))
        up(finger)
    }

    private val holes = Exercise.Arrange(
        "h", Skill.SHAPE, Board.Holes(listOf(Form.DISC, Form.SQUARE)),
        listOf(Piece(Face.Figure(Form.SQUARE, Hue.RED), setOf(1), "le carré"), Piece(Face.Figure(Form.DISC, Hue.BLUE), setOf(0), "le rond")), "?", "!",
    )

    /** Le milieu de chaque trou : on touche une pièce, et les places se découvrent. */
    private fun spots(count: Int): List<Offset> {
        node("Pièce 1").performClick()
        rule.waitForIdle()
        return (1..count).map { centerOf("place $it") }
    }

    @Test
    fun aPieceSlidesIntoItsHole() {
        show(holes)
        val (disc, square) = spots(2)
        val (one, two) = listOf("Pièce 1", "Pièce 2").map(::centerOf)
        touch { slide(one, square) }
        assertEquals(listOf("0>1"), log)
        // Lâchée un peu à côté, elle tombe quand même dans son trou.
        touch { slide(two, disc + Offset(40f, 60f)) }
        assertEquals(listOf("0>1", "1>0"), log)
        node("Pièce 1").assertDoesNotExist()
    }

    /** Lâchée sur l'étagère ou à côté du plateau, la pièce revient : ce n'est pas une erreur, et rien n'est dit. */
    @Test
    fun aPieceDroppedElsewhereJustComesBack() {
        show(holes)
        val home = centerOf("Pièce 1")
        touch { slide(home, home + Offset(300f, 40f)) }
        touch { slide(home, Offset(5f, 5f)) }
        assertTrue("$log", log.isEmpty())
        node("Pièce 1").assertIsDisplayed()
    }

    @Test
    fun aPieceInTheWrongHoleComesBackToo() {
        show(holes)
        val disc = spots(2).first()
        val home = centerOf("Pièce 1")
        touch { slide(home, disc) }
        assertEquals(listOf("0>0"), log)
        assertEquals(1, session.attemptsOnCurrent)
        assertEquals("Elle est revenue à sa place", home, centerOf("Pièce 1"))
    }

    /** Qui ne sait pas glisser touche la pièce, puis le trou. */
    @Test
    fun twoTapsAreEnough() {
        show(holes)
        val square = spots(2)[1]
        touch { click(square) }
        assertEquals(listOf("0>1"), log)
    }

    /** Dans le train et sur le collier, la place s'impose : un seul appui. */
    @Test
    fun oneTapSendsATravellerToItsSeat() {
        show(Exercise.Arrange("w", Skill.SEATS, Board.Wagon(2), listOf("chien", "chat", "ours", "lapin").map { Piece(Face.Photo(it), setOf(0, 1)) }, "?", "!"))
        node("Pièce 3").performClick()
        rule.waitForIdle()
        node("Pièce 1").performClick()
        rule.waitForIdle()
        assertEquals(listOf("2>0", "0>1"), log)
        node("Pièce 2").performClick()
        assertEquals("Le train est plein", 2, log.size)
    }

    /** « Donne-moi trois poires » : ce sont les poires touchées qui partent dans l'assiette, et pas d'autres. */
    @Test
    fun theVeryObjectsTheChildTouchesAreGiven() {
        for (thing in Countable.entries) {
            log.clear()
            session = ExerciseSessionState(SessionMode.TOYS, listOf(giving(thing, 3)), totalPlanned = 4)
            if (thing == Countable.entries.first()) show(giving(thing, 3)) else rule.waitForIdle()
            fun waiting() = rule.onAllNodesWithContentDescription("Donner ${thing.one}").fetchSemanticsNodes().map { it.boundsInRoot.center }
            val before = waiting()
            assertEquals("Deux de trop", 5, before.size)
            touch { click(before[3]) }
            assertEquals("La quatrième est partie, les autres n'ont pas bougé", before - before[3], waiting())
            touch { slide(before[1], Offset(5f, 5f)) }
            touch { click(before[3]) }
            assertEquals("Lâchée ailleurs, elle revient ; et là où il n'y a plus rien, rien ne part", listOf("3>0"), log)
            touch { click(before[0]) }
            touch { click(before[4]) }
            assertEquals(listOf("3>0", "0>1", "4>2"), log)
            assertEquals("Trois : le compte y est, et rien ne le dit", FeedbackKind.NONE, session.feedback)
            touch { click(before[1]) }
            touch { click(before[2]) }
            assertEquals("Il y a de la place pour deux de trop", 5, session.placed.size)
        }
    }

    /** Savoir s'arrêter : la flèche verte n'est là que s'il y a quelque chose à donner, et elle seule donne. */
    @Test
    fun onlyTheGreenArrowHandsThePlateOver() {
        show(giving(Countable.APPLE, 2))
        val arrow = "J'ai fini"
        node(arrow).assertDoesNotExist()
        val apples = rule.onAllNodesWithContentDescription("Donner une pomme").fetchSemanticsNodes().map { it.boundsInRoot }
        rule.onAllNodesWithContentDescription("Donner une pomme")[0].performClick()
        rule.waitForIdle()
        assertEquals("Rien ne bouge quand la flèche arrive", apples.drop(1), rule.onAllNodesWithContentDescription("Donner une pomme").fetchSemanticsNodes().map { it.boundsInRoot })
        node("Léo").performClick()
        assertEquals("Toucher Léo redit la consigne, rien de plus", listOf("0>0", "encore"), log)
        node(arrow).performClick()
        rule.waitForIdle()
        assertEquals("Une seule : ce n'est pas assez, et elle reste là", FeedbackKind.TRY_AGAIN to 1, session.feedback to session.placed.size)
        rule.onAllNodesWithContentDescription("Donner une pomme")[0].performClick()
        rule.waitForIdle()
        node(arrow).performClick()
        rule.waitForIdle()
        assertEquals(FeedbackKind.CORRECT, session.feedback)
        node(arrow).assertDoesNotExist()
    }

    /** Au gobelet aussi : on peut cacher trop de billes, en reprendre, et c'est l'enfant qui dit qu'il a fini. Le gobelet ne se pose qu'alors. */
    @Test
    fun marblesAreHiddenUntilTheChildSaysSo() {
        show(hiding(2, total = 4))
        val arrow = "J'ai fini"
        fun left() = rule.onAllNodesWithContentDescription("Cacher une bille").fetchSemanticsNodes().size
        repeat(4) {
            rule.onAllNodesWithContentDescription("Cacher une bille")[0].performClick()
            rule.waitForIdle()
            assertEquals("Rien ne dit que le compte y est", FeedbackKind.NONE, session.feedback)
        }
        assertEquals(0, left())
        node(arrow).performClick()
        rule.waitForIdle()
        assertEquals("Tout cacher ne fait pas gagner", FeedbackKind.TRY_AGAIN to 4, session.feedback to session.placed.size)
        repeat(2) {
            rule.onAllNodesWithContentDescription("Reprendre une bille")[0].performClick()
            rule.waitForIdle()
        }
        assertEquals(2, left())
        node(arrow).performClick()
        rule.waitForIdle()
        assertEquals(FeedbackKind.CORRECT, session.feedback)
        node(arrow).assertDoesNotExist()
    }

    /** Une pomme de trop se reprend : touchée dans l'assiette, ou portée dehors, elle revient à sa place sur la table. */
    @Test
    fun anObjectGivenByMistakeComesBack() {
        show(giving(Countable.APPLE, 2))
        fun waiting() = rule.onAllNodesWithContentDescription("Donner une pomme").fetchSemanticsNodes().map { it.boundsInRoot.center }
        fun given() = rule.onAllNodesWithContentDescription("Reprendre une pomme").fetchSemanticsNodes().map { it.boundsInRoot.center }
        val before = waiting()
        for (apple in before.take(3)) touch { click(apple) }
        assertEquals(3, given().size)
        touch { click(given()[1]) }
        assertEquals("celle que l'on touche", listOf(1), listOf(0, 1, 2) - session.placed.keys)
        touch { slide(given()[0], before[3]) }
        assertEquals(1, given().size)
        // Assez loin pour que ce ne soit plus un appui.
        touch { slide(given().single(), given().single() + Offset(150f, 0f)) }
        assertEquals("Bougée dans l'assiette, elle y reste", 1, given().size)
        rule.onAllNodesWithContentDescription("Reprendre une pomme")[0].performClick()
        rule.waitForIdle()
        assertEquals(before, waiting())
        node("J'ai fini").assertDoesNotExist()
    }

    /** Le même geste que pour ranger : on peut aussi porter l'objet jusqu'au plat. */
    @Test
    fun anObjectCanBeCarriedToThePlate() {
        show(giving(Countable.PEAR, 2))
        val pears = rule.onAllNodesWithContentDescription("Donner une poire").fetchSemanticsNodes().map { it.boundsInRoot.center }
        // Le plat est juste au-dessus des poires.
        touch { slide(pears[2], Offset(width / 2f, pears.minOf { it.y } - 500f)) }
        assertEquals("celle que l'enfant porte, là où il la pose", listOf(2), session.placed.keys.toList())
    }

    /** Un partage : l'assiette pleine renvoie la pomme, l'autre la prend. */
    @Test
    fun sharingIsAdjustedOnTheTable() {
        show(Exercise.Arrange("s", Skill.SHARE, Board.Share(listOf("lapin", "poule"), Countable.APPLE, 1), List(2) { Piece(Face.Photo("pomme"), setOf(0, 1)) }, "?", "!"))
        val (one, other) = spots(2)
        touch { click(one) }
        val apple = centerOf("Pièce 2")
        touch { slide(apple, one) }
        assertEquals(listOf("0>0", "1>0"), log)
        assertEquals("Elle revient", apple, centerOf("Pièce 2"))
        touch { slide(apple, other) }
        assertEquals(FeedbackKind.CORRECT, session.feedback)
    }

    @Test
    fun beadsFollowTheModel() {
        val model = listOf(Hue.RED, Hue.BLUE, Hue.RED, Hue.BLUE)
        show(Exercise.Arrange("t", Skill.PATTERN, Board.Thread(model), model.map { hue -> Piece(Face.Figure(Form.DISC, hue), model.indices.filter { model[it] == hue }.toSet(), hue.spoken) }, "?", "!"))
        for (bead in listOf("Pièce 2", "Pièce 1", "Pièce 4")) {
            node(bead).performClick()
            rule.waitForIdle()
        }
        assertEquals("Un bleu trop tôt, puis rouge, bleu", listOf("1>0", "0>0", "3>1"), log)
        assertEquals(1, session.attemptsOnCurrent)
    }

    /** Il n'y a qu'une balle : on peut aussi montrer tout de suite où elle va. */
    @Test
    fun theBallGoesWhereTheChildPoints() {
        show(Exercise.Arrange("b", Skill.PLACE, Board.Around(listOf(Place.ON, Place.UNDER, Place.BESIDE)), listOf(Piece(Face.Ball, setOf(1))), "?", "!"))
        val under = centerOf("place 2")
        touch { click(under) }
        assertEquals(listOf("0>1"), log)
    }

    /** Une paume posée sur le plateau n'empêche pas de glisser, et ne pose rien. */
    @Test
    fun aRestingPalmDoesNotGetInTheWay() {
        show(holes)
        val square = spots(2)[1]
        val (one, two) = listOf("Pièce 1", "Pièce 2").map(::centerOf)
        touch {
            down(7, Offset(width * 0.9f, height * 0.97f))
            slide(one, square, finger = 1)
            up(7)
        }
        assertEquals(listOf("0>1"), log)
        // Deux doigts sur la même pièce : le premier la tient, l'autre ne compte pas.
        log.clear()
        touch {
            down(1, two)
            down(2, two + Offset(20f, 0f))
            moveTo(1, two - Offset(0f, 300f))
            up(2)
            moveTo(1, two + Offset(0f, 10f))
            up(1)
        }
        assertTrue("$log", log.isEmpty())
    }

    /** Tant que Léo parle, rien ne se prend. */
    @Test
    fun nothingMovesWhileLeoExplains() {
        show(holes)
        val square = spots(2)[1]
        listening = true
        rule.waitForIdle()
        val home = centerOf("Pièce 1")
        touch { slide(home, square) }
        node("Pièce 2").performClick()
        assertTrue("$log", log.isEmpty())
    }

    /** Avec TalkBack : on choisit la pièce, puis sa place, sans glisser. */
    @Test
    fun aBoardIsPlayableWithoutSight() {
        show(holes)
        node("Pièce 2 : le rond").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        node("place 1").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        assertEquals(listOf("1>0"), log)
    }

    @Test
    fun leosEarsAreHisRealEars() {
        show(Exercise.TouchLeo("t", LeoPart.EARS))
        val ear = centerOf("Léo : mes oreilles (2)")
        val nose = centerOf("Léo : mon nez")
        touch { click(nose) }
        touch { click(ear) }
        touch { click(Offset(ear.x, ear.y - 700f)) }
        assertEquals("À côté de lui, rien", listOf("NOSE", "EARS"), log)
    }

    @Test
    fun thePageIsToldAgainAndTheArrowTurnsIt() {
        show(Exercise.Album("a", Book.RAIN))
        node("Page 1").performClick()
        node("Tourner la page").performClick()
        assertEquals(listOf("encore", "suite"), log)
        session = session.copy(page = 2)
        rule.waitForIdle()
        node("Page 3").assertIsDisplayed()
        node("Exercice suivant").assertIsDisplayed()
    }

    @Test
    fun aNoiseIsHeardAgainByTouchingTheBox() {
        show(Exercise.PickCard("n", Skill.HEAR_NOISE, "?", "!", listOf(Noise.CLOCK, Noise.BELL).map { it.face }, right = 1, stage = Face.NoiseBox, noise = Noise.BELL))
        node("Réécouter le bruit").performClick()
        assertEquals(listOf("BELL"), log)
        session = ExerciseSessionState(SessionMode.EARS, listOf(Exercise.Look("l", Skill.HEAR_NOISE, Noise.INSTRUMENTS.map { it.face }, Noise.INSTRUMENTS.map { "${it.told}." }, "!", Noise.INSTRUMENTS)), totalPlanned = 4)
        rule.waitForIdle()
        node("Ce sont les maracas").performClick()
        assertEquals(listOf("BELL", "MARACAS"), log)
    }
}

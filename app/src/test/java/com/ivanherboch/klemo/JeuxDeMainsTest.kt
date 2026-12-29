package com.ivanherboch.klemo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Book
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Emotion
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Home
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Landscape
import com.ivanherboch.klemo.content.LeoPart
import com.ivanherboch.klemo.content.Model
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Piece
import com.ivanherboch.klemo.content.Place
import com.ivanherboch.klemo.content.PlaceFamily
import com.ivanherboch.klemo.content.Ride
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Sketch
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.feature.exercise.LEO_SPOTS
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.exercise.Tabletop
import com.ivanherboch.klemo.feature.exercise.leoPartAt
import com.ivanherboch.klemo.feature.exercise.sayPrompt
import com.ivanherboch.klemo.feature.exercise.sayTryAgain
import com.ivanherboch.klemo.feature.exercise.seenAt
import com.ivanherboch.klemo.ui.partsOf
import com.ivanherboch.klemo.voice.SpeechSequence
import com.ivanherboch.klemo.voice.sound
import java.io.File
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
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
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/** La boîte à jouets de chaque classe, les bruits et les albums de la petite section : ce qu'on y fait, où tombent les pièces, et ce que Léo en dit. */
@OptIn(ExperimentalCoroutinesApi::class)
class JeuxDeMainsTest {
    private fun toys(seed: Int, difficulty: Difficulty = Difficulty.NORMAL, level: SchoolLevel = SchoolLevel.PETITE) =
        StepGenerator.buildSession(1, SessionMode.TOYS, 10, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina", skills = allSkillsAt(difficulty))

    private val byDifficulty: Map<Difficulty, List<Exercise>> by lazy { Difficulty.entries.associateWith { difficulty -> (0 until 80).flatMap { toys(it, difficulty) } } }
    private val all: List<Exercise.Arrange> by lazy { byDifficulty.values.flatten().filterIsInstance<Exercise.Arrange>() }

    /** Les boîtes à jouets des classes suivantes. */
    private val later: Map<Pair<SchoolLevel, Difficulty>, List<Exercise.Arrange>> by lazy {
        (SchoolLevel.entries - SchoolLevel.PETITE).flatMap { level -> Difficulty.entries.map { level to it } }
            .associateWith { (level, difficulty) -> (0 until 60).flatMap { toys(it, difficulty, level) }.filterIsInstance<Exercise.Arrange>() }
    }
    private val everyClass: List<Exercise.Arrange> by lazy { all + later.values.flatten() + (1..10).map { giving(Countable.PEAR, it) } }

    private fun start(ex: Exercise) = ExerciseSessionState(SessionMode.TOYS, listOf(ex), totalPlanned = 1)

    /** Pose chaque pièce qui peut l'être, dans l'ordre où elles se présentent. */
    private fun solve(ex: Exercise.Arrange): List<ExerciseSessionState> {
        val states = mutableListOf(start(ex))
        while (states.last().feedback != FeedbackKind.CORRECT) {
            val now = states.last()
            val (piece, spot) = ex.pieces.indices.filter { it !in now.placed }.firstNotNullOf { piece -> ex.spotFor(piece, now.placed)?.let { piece to it } }
            val next = SessionEngine.place(now, piece, spot).state
            states += if (ex.board.isHandedOver && next.placed.size == ex.goal) SessionEngine.handOver(next).state else next
        }
        return states
    }

    // ---- Ce qu'on fait dans la boîte à jouets ----

    @Test
    fun theToyBoxIsOnlyForTheHands() {
        val games = byDifficulty.values.flatten().filterNot { it is Exercise.Look }
        assertTrue(games.all { it is Exercise.Arrange || it is Exercise.TouchLeo })
        assertEquals(setOf(Skill.SHAPE, Skill.SEATS, Skill.BODY, Skill.ASSEMBLY, Skill.CATEGORY, Skill.COLORS, Skill.PATTERN, Skill.PLACE, Skill.DECOMPOSE), games.map { it.practises }.toSet())
        for (seed in 0 until 40) for (difficulty in Difficulty.entries) {
            val played = toys(seed, difficulty).map { it.practises }
            assertEquals("Un jeu ne revient pas deux fois : $played", played.size, played.distinct().size)
        }
        val firstTime = StepGenerator.buildSession(1, SessionMode.TOYS, 10, emptyMap(), 0L, Random(1), level = SchoolLevel.PETITE, firstName = "Lina", skills = SkillBook())
        val firstNoises = (0 until 30).flatMap { StepGenerator.buildSession(1, SessionMode.EARS, 10, emptyMap(), 0L, Random(it), level = SchoolLevel.PETITE, firstName = "Lina", skills = SkillBook()) }
            .filterIsInstance<Exercise.PickCard>().filter { it.noise != null }
        assertTrue("Le premier jour, seulement les instruments de la leçon", firstNoises.isNotEmpty() && firstNoises.all { game -> game.cards.all { card -> Noise.INSTRUMENTS.any { it.face == card } } })
        assertTrue("Une leçon au plus le premier jour : $firstTime", firstTime.count { it is Exercise.Look } <= 1)
    }

    @Test
    fun everyBoardCanBeFinished() {
        for (ex in everyClass) {
            val states = solve(ex)
            verifyEquals(ex.goal, states.last().placed.size) { "$ex" }
            // Une perle de trop, dans un collier à continuer, peut n'aller nulle part.
            val useful = ex.pieces.filter { it.fits.isNotEmpty() }
            assertTrue(useful.size >= ex.goal && useful.all { piece -> piece.fits.all { it in 0 until ex.board.spots } }) { "$ex" }
            assertTrue(useful.size == ex.pieces.size || ex.board is Board.Thread) { "$ex" }
            assertTrue(ex.question.last() in ".!" && ex.answer.last() in ".!") { "$ex" }
        }
    }

    /** Avant 4 ans : trois formes, trois ou quatre pièces, deux familles, deux couleurs qui alternent, trois sièges « voire quatre ». */
    @Test
    fun theBoardsStayWithinTheProgramme() {
        fun boards(difficulty: Difficulty, skill: Skill) = byDifficulty.getValue(difficulty).filterIsInstance<Exercise.Arrange>().filter { it.practises == skill }
        assertEquals(listOf(setOf(2), setOf(3), setOf(4)), Difficulty.entries.map { d -> boards(d, Skill.SHAPE).map { it.board.spots }.toSet() })
        assertEquals(listOf(setOf(2), setOf(2, 3), setOf(3, 4)), Difficulty.entries.map { d -> boards(d, Skill.SEATS).map { it.board.spots }.toSet() })
        for (ex in all) when (val board = ex.board) {
            is Board.Holes -> assertTrue(board.forms.toSet().all { it in setOf(Form.DISC, Form.SQUARE, Form.TRIANGLE) }) { "$ex" }
            is Board.Picture -> assertTrue(board.spots in 3..4 && ex.pieces.size == board.spots) { "$ex" }
            is Board.Sorting -> assertTrue(board.homes.size == 2 && ex.pieces.size in 4..5 && ex.pieces.all { it.fits.size == 1 }) { "$ex" }
            is Board.Wagon -> assertTrue(ex.pieces.size == board.seats + 2 && ex.pieces.distinct().size == ex.pieces.size) { "Il en reste sur le quai : $ex" }
            is Board.Thread -> assertTrue(board.begun == 0 && board.model.toSet().size == 2 && board.model.zipWithNext().all { (a, b) -> a != b }) { "$ex" }
            is Board.Around -> verifyEquals(listOf(3, 1), listOf(board.spots, ex.pieces.size)) { "$ex" }
            is Board.Cup -> assertTrue(board.total in 2..4 && board.count in 1 until board.total && ex.pieces.size == board.total) { "Il en reste à côté : $ex" }
            else -> fail("Pas avant quatre ans : $ex")
        }
    }

    /**
     * À quatre ans : « jusqu'à cinq éléments », deux familles, l'amorce d'un motif à prolonger, « six gâteaux entre deux poupées », la bande
     * numérique et les rangs « jusqu'à six », un mot court à écrire sous son modèle, une journée et une vie à remettre dans l'ordre, et le tri
     * des déchets. À cinq ans : le rectangle, une silhouette pleine, des motifs de trois, les nombres jusqu'à dix, et ce qu'on fabrique.
     */
    @Test
    fun theToyBoxOfEachClassStaysWithinItsProgramme() {
        val worked = setOf(Skill.SHAPE, Skill.ASSEMBLY, Skill.CATEGORY, Skill.PATTERN, Skill.PLACE, Skill.SHARE, Skill.SEQUENCE, Skill.SORT_SIZE, Skill.NUMBER_LINE, Skill.RANK)
        val added = mapOf(
            SchoolLevel.MOYENNE to setOf(Skill.SPELL, Skill.DAY_MOMENTS, Skill.LIFE_CYCLE, Skill.ENVIRONMENT),
            SchoolLevel.GRANDE to setOf(Skill.SPELL, Skill.DAY_MOMENTS, Skill.LIFE_CYCLE, Skill.ENVIRONMENT, Skill.MAKING),
            SchoolLevel.CP to setOf(Skill.SPELL, Skill.DAY_MOMENTS, Skill.LIFE_CYCLE, Skill.ENVIRONMENT, Skill.MAKING, Skill.ORDER_SENTENCE),
        )
        for (level in SchoolLevel.entries - SchoolLevel.PETITE) {
            val young = level == SchoolLevel.MOYENNE
            val most = if (young) 6 else 10
            val games = Difficulty.entries.flatMap { later.getValue(level to it) }
            assertEquals("$level", worked + added.getValue(level), games.map { it.practises }.toSet())
            for (ex in games) {
                val where = "$level : $ex"
                when (val board = ex.board) {
                    is Board.Holes -> assertTrue(where, board.spots in 3..4 && (!young || Form.RECTANGLE !in board.forms))
                    is Board.Picture -> assertTrue(where, board.spots <= (if (young) 5 else 8) && (!young || !board.plain))
                    is Board.Sorting -> {
                        assertTrue(where, board.homes.size in 2..3 && ex.pieces.size in 4..7 && ex.pieces.all { it.fits.size == 1 })
                        val forms = board.homes.filterIsInstance<Home.FormBox>().map { it.form }
                        if (young) assertTrue(where, Form.RECTANGLE !in forms && (forms.isNotEmpty() || board.homes.size == 2))
                        assertFalse(Form.SQUARE in forms && Form.RECTANGLE in forms) { "Un carré est aussi un rectangle : $where" }
                    }
                    is Board.Thread -> {
                        val motif = board.model.take(board.begun / 2)
                        assertTrue(board.model.withIndex().all { (index, hue) -> hue == motif[index % motif.size] } && motif.size in 2..3) { "Deux fois le motif avant de continuer : $where" }
                        assertTrue(!young || motif.toSet().size == 2) { "Deux couleurs en moyenne section : $where" }
                        assertTrue(ex.pieces.size > ex.goal) { "La dernière perle aussi se choisit : $where" }
                    }
                    is Board.Around -> assertTrue(where, board.places.map { it.family }.distinct().single() in setOf(PlaceFamily.TABLE, PlaceFamily.BOX))
                    is Board.Share -> assertTrue(where, board.each * 2 in 4..most && ex.pieces.size == board.each * 2 && board.guests.toSet().size == 2)
                    is Board.Ranks -> assertTrue(where, board.seats in 3..5 && ex.pieces.size == 1)
                    is Board.Stairs -> assertTrue(where, board.steps in 3..(if (young) 4 else 5) && ex.pieces.map { (it.face as Face.Pencil).length }.toSet().size == board.steps)
                    is Board.Story -> assertEquals(where, 3, ex.pieces.size)
                    is Board.Strip -> assertTrue(where, board.values.last() <= most && 0 !in board.missing && ex.pieces.size == board.missing.size && (!young || board.values[0] == 1))
                    is Board.Line -> {
                        assertTrue(where, ex.pieces.size == board.spots && ex.pieces.all { it.fits.isNotEmpty() })
                        assertTrue(board.spelled || level == SchoolLevel.CP) { "Des phrases seulement au CP : $where" }
                        assertTrue(where, board.spots in 3..6)
                        assertTrue(!young || board.wordId == null || board.spots <= 4) { "Des mots de quatre lettres au plus en moyenne section : $where" }
                    }
                    is Board.Wagon, is Board.Plate, is Board.Cup -> fail(where)
                }
            }
        }
        fun boards(level: SchoolLevel) = Difficulty.entries.flatMap { later.getValue(level to it) }.map { it.board }
        assertEquals("Le CP révise la grande section", boards(SchoolLevel.GRANDE).map { it::class }.toSet(), boards(SchoolLevel.CP).map { it::class }.toSet())
        assertTrue("Les mots d'une phrase, au CP", boards(SchoolLevel.CP).any { it is Board.Line && !it.spelled })
        assertTrue("La boîte vient en grande section", boards(SchoolLevel.GRANDE).any { it is Board.Around && Place.BEHIND in it.places })
        assertTrue(boards(SchoolLevel.GRANDE).any { it is Board.Picture && it.plain })
    }

    /** Une forme se trie sans regarder sa couleur : une même boîte reçoit donc des couleurs différentes. */
    @Test
    fun theColourOfAFormDoesNotMatter() {
        val sorted = later.values.flatten().filter { ex -> (ex.board as? Board.Sorting)?.homes?.first() is Home.FormBox }
        assertTrue(sorted.isNotEmpty())
        for (ex in sorted) for (piece in ex.pieces) verifyEquals(((ex.board as Board.Sorting).homes[piece.fits.single()] as Home.FormBox).form, (piece.face as Face.Figure).form) { "$ex" }
        assertTrue(sorted.any { ex -> ex.pieces.groupBy { it.fits }.values.any { same -> same.map { (it.face as Face.Figure).color }.toSet().size > 1 } })
    }

    /** Faire monter des voyageurs, donner des pommes ou cacher des billes n'est pas noté ; le reste l'est comme les autres jeux. */
    @Test
    fun onlyGesturesAreNeverJudged() {
        for (ex in everyClass) verifyEquals(if (ex.board is Board.Wagon || ex.board is Board.Plate || ex.board is Board.Cup) null else ex.practises, ex.skill) { "$ex" }
    }

    /** Un partage se réajuste : une assiette qui a sa part n'en prend plus, et Léo dit pourquoi. */
    @Test
    fun aPlateThatHasItsShareTakesNoMore() {
        val ex = later.getValue(SchoolLevel.MOYENNE to Difficulty.EASY).first { it.board is Board.Share }
        val board = ex.board as Board.Share
        var state = start(ex)
        repeat(2) { state = SessionEngine.place(state, it, 0).state }
        assertEquals("${board.thing.amount(2)} pour ", ex.said(1, state.placed).substringBefore(" pour ") + " pour ")
        val tooMany = SessionEngine.place(state, 2, 0)
        assertEquals(listOf(FeedbackKind.TRY_AGAIN, 2), listOf(tooMany.feedback, tooMany.state.placed.size))
        assertTrue(board.wrongSpot(0), board.wrongSpot(0).endsWith("a déjà ${board.thing.amount(2)}."))
        assertEquals("Il ira dans l'autre assiette", 1, ex.spotFor(2, state.placed))
        for (piece in 2..3) state = SessionEngine.place(state, piece, 1).state
        assertEquals(FeedbackKind.CORRECT, state.feedback)
    }

    // ---- Poser une pièce ----

    private val holes = all.first { it.board is Board.Holes && it.board.spots == 3 }

    @Test
    fun aMisplacedPieceComesBackAndTheChildTriesAgain() {
        val piece = 0
        val right = holes.pieces[piece].fits.single()
        val wrong = (0 until 3).first { it != right }
        var state = start(holes)
        repeat(3) {
            val missed = SessionEngine.place(state, piece, wrong)
            assertEquals(FeedbackKind.TRY_AGAIN, missed.feedback)
            state = missed.state
            assertTrue("Rien n'est posé, rien n'est montré", state.placed.isEmpty() && !state.isSettled)
        }
        state = SessionEngine.place(state, piece, right).state
        assertEquals(mapOf(piece to right), state.placed)
        assertSame("Une pièce posée ne bouge plus", state, SessionEngine.place(state, piece, wrong).state)
        assertSame("Une place prise ne se dispute pas", state, SessionEngine.place(state, 1, right).state)
        assertSame(state, SessionEngine.place(state, 99, 0).state)
        assertSame(state, SessionEngine.place(state, 1, -1).state)
    }

    /** Quatre erreurs : Léo pose la pièce lui-même, l'enfant finit et on le fête ; mais il a fallu lui montrer. */
    @Test
    fun leoPlacesWhatResistsAndTheChildFinishes() {
        val wrong = (0 until 3).first { it != holes.pieces[0].fits.single() }
        var state = start(holes)
        repeat(4) { state = SessionEngine.place(state, 0, wrong).state }
        assertEquals("Sa place, et rien d'autre", mapOf(0 to holes.pieces[0].fits.single()), state.placed)
        assertTrue(state.placedByLeo && !state.isSettled && state.feedback == FeedbackKind.NONE)
        for (piece in 1..2) {
            val result = SessionEngine.place(state, piece, holes.pieces[piece].fits.single())
            state = result.state
            assertEquals(if (piece == 2) Outcome.SHOWN else null, result.outcome)
        }
        assertEquals("Il a fini lui-même", FeedbackKind.CORRECT, state.feedback)
    }

    /** La dernière pièce posée par Léo finit le jeu : la réponse est montrée, comme devant des cartes. Aucun plateau ne bloque un enfant qui se trompe toujours. */
    @Test
    fun noBoardEverBlocksTheChild() {
        for (ex in all.filterNot { it.board.isHandedOver }.distinctBy { it.board }) {
            var state = start(ex)
            var moves = 0
            while (!state.isSettled) {
                assertTrue(moves++ < 60) { "Bloqué : $ex" }
                val (piece, spot) = ex.pieces.indices.filter { it !in state.placed }.firstNotNullOfOrNull { piece ->
                    (0 until ex.board.spots).firstOrNull { ex.isFree(it, state.placed) && !ex.accepts(piece, it, state.placed) }?.let { piece to it }
                } ?: ex.pieces.indices.first { it !in state.placed && ex.wayFor(it, state.placed) != null }.let { it to ex.wayFor(it, state.placed)!!.second }
                state = SessionEngine.place(state, piece, spot).state
            }
            verifyEquals(ex.goal, state.placed.size) { "$ex" }
        }
    }

    @Test
    fun whatTheChildNeededIsRemembered() {
        fun outcome(mistakes: Int): Outcome? {
            var state = start(holes)
            val right = holes.pieces[0].fits.single()
            repeat(mistakes) { state = SessionEngine.place(state, 0, (0 until 3).first { it != right }).state }
            state = SessionEngine.place(state, 0, right).state
            state = SessionEngine.place(state, 1, holes.pieces[1].fits.single()).state
            return SessionEngine.place(state, 2, holes.pieces[2].fits.single()).outcome
        }
        assertEquals(listOf(Outcome.ALONE, Outcome.HELPED, Outcome.HELPED), listOf(0, 1, 3).map(::outcome))
    }

    /** Les perles s'enfilent dans l'ordre du modèle ; deux perles de la même couleur se valent. */
    @Test
    fun beadsGoOnOneAfterTheOther() {
        val ex = all.first { it.board is Board.Thread }
        val model = (ex.board as Board.Thread).model
        val first = ex.pieces.indices.filter { (ex.pieces[it].face as Face.Figure).color == model[0] }
        for (piece in first) {
            assertEquals(mapOf(piece to 0), SessionEngine.place(start(ex), piece, 0).state.placed)
            assertSame("Pas encore la troisième", start(ex).placed, SessionEngine.place(start(ex), piece, 2).state.placed)
        }
    }

    // ---- Où tombent les pièces ----

    private val screens = listOf(
        Triple(Size(288f, 360f), false, 16f), Triple(Size(328f, 560f), false, 16f), Triple(Size(660f, 1_100f), false, 28f),
        Triple(Size(592f, 270f), true, 12f), Triple(Size(500f, 240f), true, 12f), Triple(Size(980f, 740f), true, 28f),
    )

    private fun tabletops(test: (Exercise.Arrange, Tabletop, Size) -> Unit) {
        val boards = everyClass.distinctBy { ex -> listOf(ex.board::class, ex.board.spots, ex.pieces.size, (ex.board as? Board.Picture)?.model?.model, (ex.board as? Board.Around)?.places, (ex.board as? Board.Thread)?.begun) }
        assertTrue(boards.size > 40)
        for (ex in boards) for ((area, sideways, gap) in screens) for (left in listOf(false, true)) test(ex, Tabletop(ex, area, sideways, gap, left), area)
    }

    /** Tout tient à l'écran, rien ne se recouvre, et chaque pièce se prend par une case d'au moins 48 dp. */
    @Test
    fun everythingFitsAndEveryPieceIsEasyToTake() = tabletops { ex, top, area ->
        val where = "${ex.practises}, $area"
        val screen = Rect(Offset(-0.5f, -0.5f), Size(area.width + 1f, area.height + 1f))
        fun Rect.inside(other: Rect) = left >= other.left - 0.5f && this.top >= other.top - 0.5f && right <= other.right + 0.5f && bottom <= other.bottom + 0.5f
        assertTrue(top.board.inside(screen) && top.tray.inside(screen) && !top.board.overlaps(top.tray)) { "$where : le plateau déborde" }
        for (cell in top.homes) assertTrue(cell.inside(top.tray) && cell.width >= 48f && cell.height >= 48f) { "$where : ${ex.pieces.size} pièces, $cell" }
        for (a in top.homes.indices) for (b in 0 until a) assertTrue(!top.homes[a].deflate(0.5f).overlaps(top.homes[b].deflate(0.5f))) { "$where : deux pièces au même endroit" }
        for (piece in ex.pieces.indices) assertTrue(top.waiting[piece].inside(top.homes[piece])) { "$where : la pièce $piece déborde de sa case" }
        for (spot in top.spots) assertTrue(spot.inside(top.board)) { "$where : la place $spot sort du plateau" }
        for (spot in top.spots.indices) for (before in 0..2) assertTrue(top.landing(spot, before).inside(top.board)) { "$where : une pièce rangée dépasse" }
    }

    /** Les pièces attendent du côté de la main : à droite, ou à gauche pour un gaucher. En portrait, elles restent dessous. */
    @Test
    fun thePiecesWaitOnTheSideOfTheHand() {
        for (ex in everyClass) for ((area, sideways, gap) in screens) {
            val right = Tabletop(ex, area, sideways, gap)
            val left = Tabletop(ex, area, sideways, gap, leftHanded = true)
            if (!sideways) {
                assertEquals(right.board, left.board)
                assertEquals(right.tray, left.tray)
                continue
            }
            assertTrue(right.tray.left > right.board.right && left.tray.right < left.board.left) { "${ex.practises}, $area" }
            assertEquals("Même taille des deux côtés", right.board.width, left.board.width, 0.5f)
        }
    }

    /** Lâchée sur sa place, ou un peu à côté, une pièce y tombe ; lâchée sur l'étagère, elle y revient sans que ce soit une erreur. */
    @Test
    fun aPieceFallsWhereTheChildMeans() = tabletops { ex, top, area ->
        for (piece in ex.pieces.indices) {
            val spot = ex.spotFor(piece, emptyMap()) ?: continue
            val where = "${ex.practises}, pièce $piece, $area"
            val near = Offset(top.board.width, -top.board.width) * 0.035f
            for (at in listOf(top.spots[spot].center, top.spots[spot].center + near, top.spots[spot].center - near)) {
                val fallen = top.spotUnder(at, piece, emptyMap())
                assertTrue(fallen != null && fallen in ex.pieces[piece].fits) { "$where : tombée en $fallen" }
            }
            assertNull("$where : l'étagère n'est pas une réponse", top.spotUnder(top.tray.center, piece, emptyMap()))
            assertEquals(where, piece, top.pieceAt(top.waiting[piece].center, emptyMap()))
            assertNull("Une pièce posée ne se reprend pas", top.pieceAt(top.waiting[piece].center, mapOf(piece to spot)))
        }
    }

    /** Une pièce peut aussi se tromper de place : sans cela, il n'y aurait rien à apprendre. */
    @Test
    fun aWrongPlaceIsPossible() = tabletops { ex, top, area ->
        if (ex.board is Board.Holes || ex.board is Board.Sorting || ex.board is Board.Around || ex.board is Board.Ranks || ex.board is Board.Stairs || ex.board is Board.Story || ex.board is Board.Strip || ex.board is Board.Line) for (piece in ex.pieces.indices) {
            val wrong = (0 until ex.board.spots).first { it !in ex.pieces[piece].fits }
            verifyEquals(wrong, top.spotUnder(top.spots[wrong].center, piece, emptyMap())) { "${ex.practises}, $area" }
        }
    }

    @Test
    fun everyModelHasAsManyDrawingsAsNamedPieces() {
        for (model in Model.entries) {
            assertEquals("$model", model.pieces, partsOf(model).size)
            // Deux pièces du même nom ont la même taille : on peut mettre l'une ou l'autre.
            for (twins in model.parts.indices.groupBy { model.parts[it] }.values) assertEquals("$model", 1, twins.map { at -> partsOf(model)[at].box.size.let { (it.width * 1_000).roundToInt() to (it.height * 1_000).roundToInt() } }.toSet().size)
        }
    }

    // ---- Toucher Léo ----

    @Test
    fun everyPartOfLeoCanBeTouchedAndNoneHidesAnother() {
        for (part in LeoPart.entries) for (spot in LEO_SPOTS.getValue(part)) {
            val center = Offset(spot.x, spot.y)
            for (asked in LeoPart.entries) assertEquals("$part touché quand on demande $asked", part, leoPartAt(center, asked))
            assertEquals("Un peu à côté", part, leoPartAt(center + Offset(spot.radius * 1.2f, 0f), part))
        }
        val spots = LEO_SPOTS.flatMap { (part, spots) -> spots.map { part to it } }
        for ((a, one) in spots) for ((b, other) in spots) if (a != b) assertTrue("$a et $b se touchent", one.distanceTo(Offset(other.x, other.y)) > maxOf(one.radius, other.radius))
        assertNull("À côté de Léo, ce n'est pas une erreur", leoPartAt(Offset(10f, 10f), LeoPart.PAWS))
        assertNull("Sa queue non plus", leoPartAt(Offset(215f, 165f), LeoPart.BELLY))
    }

    // ---- Les bruits ----

    @Test
    fun noisesAreAllRecordedAndNeverMistakenForOneAnother() {
        assertEquals("Un fichier par bruit", Noise.entries.size, Noise.entries.map { it.sound }.toSet().size)
        for (difficulty in Difficulty.entries) {
            val games = (0 until 60).flatMap {
                StepGenerator.buildSession(1, SessionMode.EARS, 10, emptyMap(), 0L, Random(it), level = SchoolLevel.PETITE, firstName = "Lina", skills = allSkillsAt(difficulty))
            }.filterIsInstance<Exercise.PickCard>().filter { it.skill == Skill.HEAR_NOISE }
            assertEquals("Tous les bruits familiers reviennent", Noise.FAMILIAR.toSet(), games.mapNotNull { it.noise }.toSet())
            for (ex in games) {
                val heard = ex.noise!!
                val shown = ex.cards.map { card -> Noise.FAMILIAR.single { it.face == card } }
                verifyEquals(heard, shown[ex.right]) { "$ex" }
                assertTrue(shown.none { it != heard && heard.soundsLike(it) }) { "Un bruit qui ressemble : $ex" }
            }
        }
    }

    /** Fort ou doux, aigu ou grave, rapide ou lent, court ou long : une seule chose change, et les deux cartes disent les deux contraires. */
    @Test
    fun oneSoundQualityAtATime() {
        assertEquals(Noise.entries.toSet() - Noise.FAMILIAR.toSet() - setOf(Noise.USUAL, Noise.DRUM_USUAL, Noise.MARSEILLAISE, Noise.FRERE_JACQUES, Noise.CLAIR_DE_LUNE), Noise.CONTRASTS.flatMap { it.toList() }.toSet())
        for (level in SchoolLevel.entries.filter { Skill.NUANCE in it.skills }) {
            val games = (0 until 40).flatMap {
                StepGenerator.buildSession(1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(it), level = level, firstName = "Lina", skills = allSkillsAt(Difficulty.NORMAL), programme = setOf(Skill.NUANCE))
            }.filterIsInstance<Exercise.PickCard>().filter { it.skill == Skill.NUANCE }
            assertEquals("$level", Noise.CONTRASTS.flatMap { it.toList() }.toSet(), games.mapNotNull { it.noise }.toSet())
            for (ex in games) {
                val (one, other) = Noise.CONTRASTS.map { it.toList() }.single { ex.noise in it }
                verifyEquals(setOf(one.face, other.face), ex.cards.toSet()) { "$ex" }
                verifyEquals(one.instrument, other.instrument) { "Le même instrument : $ex" }
                verifyEquals(ex.noise!!.face, ex.cards[ex.right]) { "$ex" }
                verifyEquals(when (ex.noise) {
                    Noise.LOUD, Noise.SOFT -> Noise.USUAL
                    Noise.DRUM_LOUD, Noise.DRUM_SOFT -> Noise.DRUM_USUAL
                    else -> null
                }, ex.reference) { "Fort ou doux par rapport à quoi ? $ex" }
                assertTrue(ex.reference?.let { it.instrument == ex.noise!!.instrument } ?: true) { "Sur le même instrument : $ex" }
            }
        }
    }

    // ---- Les albums ----

    @Test
    fun albumsAreShortAndAskWhatTheyTold() {
        for (book in Book.entries) {
            assertEquals("$book", 3, book.pages)
            assertTrue("$book", book.told.all { page -> page.last() in ".!" && page.split(' ').size <= 16 } && book.questions.all { it.asked.endsWith("?") && it.page in 0 until book.pages })
        }
        val stories = (0 until 200).map { seed ->
            StepGenerator.buildSession(1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(seed), level = SchoolLevel.PETITE, firstName = "Lina", skills = allSkillsAt(Difficulty.NORMAL), programme = setOf(Skill.STORY))
        }
        for (session in stories) {
            val album = session.first() as Exercise.Album
            val question = session[1] as Exercise.PickCard
            assertTrue("La question porte sur l'album qu'on vient d'entendre : $question", question.cards.all { it is Face.Page && it.book == album.book })
        }
        assertEquals("Les huit albums reviennent", Book.entries.toSet(), stories.map { (it.first() as Exercise.Album).book }.toSet())
    }

    // ---- La séance ----

    private val dispatcher = StandardTestDispatcher()
    private val voice = FakeVoice()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private fun TestScope.play(vararg exercises: Exercise): StepSessionViewModel {
        val vm = StepSessionViewModel(FakeProfiles(), FakeProgress(), FakeSettings(), voice, SLATE)
        backgroundScope.launch { vm.state.collect() }
        advanceUntilIdle()
        vm.startSessionForTest(SessionMode.TOYS, exercises.toList())
        testScheduler.advanceTimeBy(5_000L)
        testScheduler.runCurrent()
        voice.heard.clear()
        return vm
    }

    private fun spoken() = voice.heard.toList()

    private val last = Exercise.LetterListenChoose("fin", "m", listOf("m", "a"))

    /** Un trou rond, un trou carré, et leurs deux pièces dans cet ordre. */
    private val twoHoles = Board.Holes(listOf(Form.DISC, Form.SQUARE)).let { board ->
        holes.copy(board = board, pieces = holes.pieces.map { it.copy(fits = setOf(board.forms.indexOf((it.face as Face.Figure).form))) }.filter { it.fits != setOf(-1) }.sortedBy { it.fits.first() })
    }

    /** Au gobelet, l'enfant cache lui-même les billes avant qu'on lui demande combien il y en a dessous. Les cacher ne se juge pas : seule la question compte. */
    @Test
    fun theChildHidesTheMarblesHimselfBeforeTheQuestion() {
        val seen = (0 until 40).flatMap { seed ->
            listOf(Difficulty.EASY, Difficulty.NORMAL).flatMap { difficulty ->
                StepGenerator.buildSession(1, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(seed), level = SchoolLevel.PETITE, firstName = "Lina", skills = allSkillsAt(difficulty), programme = setOf(Skill.DECOMPOSE))
                    .zipWithNext().filter { (it.first as? Exercise.Arrange)?.board is Board.Cup }
            }
        }
        assertTrue("À chaque séance où l'on décompose, pas seulement la première : ${seen.size}", seen.size >= 80)
        for ((hide, question) in seen) {
            hide as Exercise.Arrange
            val cup = hide.board as Board.Cup
            assertTrue("${cup.count} sur ${cup.total}", cup.count in 1 until cup.total && cup.total <= 4)
            assertEquals("Chaque bille peut aller dessous, et c'est à l'enfant de s'arrêter", listOf(cup.total, cup.total, cup.count), listOf(hide.pieces.size, cup.spots, hide.goal))
            var state = start(hide)
            for (piece in hide.pieces.indices) state = SessionEngine.place(state, piece, hide.spotFor(piece, state.placed)!!).state
            assertEquals("Tout cacher ne finit pas le jeu", FeedbackKind.NONE, state.feedback)
            assertEquals(FeedbackKind.TRY_AGAIN, SessionEngine.handOver(state).state.feedback)
            for (piece in cup.count until cup.total) state = SessionEngine.takeBack(state, piece)
            assertTrue(SessionEngine.handOver(state).solved)
            assertNull("Cacher ne se juge pas", hide.skill)
            assertEquals(Skill.DECOMPOSE, question.skill)
            val box = (question as Exercise.PickCard).stage as Face.HiddenBox
            assertTrue("La question porte sur le même gobelet", box.cup)
        }
    }

    /** Il a beaucoup essayé : Léo pose la pièce, dit ce que c'est, et l'enfant finit. */
    @Test
    fun leoShowsWhereThePieceGoesThenLetsTheChildFinish() = runTest(dispatcher) {
        val vm = play(twoHoles, last)
        repeat(3) {
            vm.onPiecePlaced(0, 1)
            testScheduler.advanceTimeBy(8_000L)
            testScheduler.runCurrent()
        }
        voice.heard.clear()
        vm.onPiecePlaced(0, 1)
        testScheduler.advanceTimeBy(4_000L)
        testScheduler.runCurrent()
        assertEquals(mapOf(0 to 0), vm.state.value.session!!.placed)
        assertEquals(listOf("Regarde la bonne réponse !", "le rond"), spoken().map { it.replace("disque", "rond") })
        vm.onPiecePlaced(1, 1)
        testScheduler.advanceTimeBy(300L)
        testScheduler.runCurrent()
        assertEquals(FeedbackKind.CORRECT, vm.state.value.session!!.feedback)
    }

    @Test
    fun leoNamesWhatIsPlacedAndSaysWhyAPieceComesBack() = runTest(dispatcher) {
        val ex = twoHoles
        val vm = play(ex, last)
        vm.onPiecePlaced(0, 1)
        testScheduler.advanceTimeBy(100L)
        testScheduler.runCurrent()
        assertEquals("Ce trou, c'est un carré.", spoken().first())
        testScheduler.advanceTimeBy(4_000L)
        assertEquals(listOf("Ce trou, c'est un carré.", "Cherche le trou tout rond !"), spoken())
        voice.heard.clear()
        vm.onPiecePlaced(0, 0)
        testScheduler.runCurrent()
        assertEquals(listOf("le rond"), spoken().map { it.replace("disque", "rond") })
        vm.onPiecePlaced(1, 1)
        testScheduler.advanceTimeBy(300L)
        testScheduler.runCurrent()
        assertEquals(FeedbackKind.CORRECT, vm.state.value.session!!.feedback)
        testScheduler.advanceTimeBy(2_000L)
        assertTrue("le carré" in spoken() && ex.answer in spoken()) { "$ex : ${spoken()}" }
        testScheduler.advanceTimeBy(10_000L)
        assertEquals("La suite vient toute seule", 1, vm.state.value.session!!.index)
    }

    @Test
    fun leoCountsTheTravellersAndTheTrainWhistles() = runTest(dispatcher) {
        val ex = all.first { it.board == Board.Wagon(2, Ride.TRAIN) }
        val vm = play(ex, last)
        vm.onPiecePlaced(3, 0)
        testScheduler.advanceTimeBy(1_000L)
        vm.onPiecePlaced(1, 1)
        testScheduler.advanceTimeBy(3_000L)
        assertEquals(listOf("un voyageur", "deux voyageurs"), spoken().filter { it.endsWith("voyageur") || it == "deux voyageurs" })
        assertTrue("♪ TRAIN" in voice.heard)
        assertEquals("Deux sièges, deux voyageurs : le train peut partir ! Les autres prendront le prochain train.", spoken().last { "sièges" in it })
    }

    /** « Donne-moi trois pommes » : Léo compte ce qui entre et ce qui sort, mais ne dit jamais que le compte y est. */
    @Test
    fun leoCountsThePlateAndWaitsForTheGreenArrow() = runTest(dispatcher) {
        val vm = play(giving(Countable.APPLE, 3), last)
        fun heard(act: () -> Unit): List<String> {
            voice.heard.clear()
            act()
            testScheduler.advanceTimeBy(6_000L)
            testScheduler.runCurrent()
            return spoken()
        }
        fun session() = vm.state.value.session!!
        assertEquals("la flèche vient d'apparaître : Léo dit à quoi elle sert", listOf("une pomme", "Quand tu as fini, touche la flèche verte !"), heard { vm.onPiecePlaced(0, 0) })
        assertEquals(listOf("deux pommes"), heard { vm.onPiecePlaced(1, 1) })
        assertEquals(listOf("une pomme"), heard { vm.onPieceTaken(0) })
        assertEquals("rien dans l'assiette, rien à dire", emptyList<String>(), heard { vm.onPieceTaken(1) })
        assertEquals("la flèche n'est plus là : rien ne se donne", emptyList<String>(), heard { vm.onHandedOver() })
        for ((spot, piece) in listOf(4, 3).withIndex()) heard { vm.onPiecePlaced(piece, spot) }

        assertEquals("il dit combien il y en a, puis ce qu'il voulait", listOf("deux pommes", "Essaie encore !", "Donne-moi trois pommes !"), heard { vm.onHandedOver() })
        assertEquals(setOf(4, 3), session().placed.keys)
        for ((spot, piece) in listOf(2 to 0, 3 to 1)) heard { vm.onPiecePlaced(piece, spot) }
        assertEquals("la deuxième fois, il compte avec l'enfant", listOf("une pomme", "deux pommes", "trois pommes", "quatre pommes", "Essaie encore !", "Donne-moi trois pommes !"), heard { vm.onHandedOver() })
        heard { vm.onHandedOver() }.let { assertEquals("la troisième, il montre", listOf("Regarde la bonne réponse !", "une pomme", "deux pommes", "trois pommes"), it.take(4)) }
        testScheduler.advanceTimeBy(6_000L)
        testScheduler.runCurrent()
        assertEquals("et la séance continue, sans y revenir", listOf(1, 2, 1), listOf(session().index, session().queue.size, session().progressCount))
    }

    /** Au gobelet, pareil : trop de billes ne gagnent pas ; Léo les compte, redemande, puis montre, et la question vient quand même. */
    @Test
    fun leoCountsTheHiddenMarbles() = runTest(dispatcher) {
        val vm = play(hiding(2, total = 4), last)
        fun heard(act: () -> Unit): List<String> {
            voice.heard.clear()
            act()
            testScheduler.advanceTimeBy(6_000L)
            testScheduler.runCurrent()
            return spoken()
        }
        for (piece in 0..2) heard { vm.onPiecePlaced(piece, piece) }
        assertEquals(listOf("trois billes", "Essaie encore !", "Voici quatre billes. Cache deux billes sous le gobelet !"), heard { vm.onHandedOver() })
        assertEquals("il les compte avec l'enfant", listOf("une bille", "deux billes", "trois billes"), heard { vm.onHandedOver() }.take(3))
        heard { vm.onHandedOver() }
        testScheduler.advanceTimeBy(6_000L)
        testScheduler.runCurrent()
        assertEquals("la séance continue", 1, vm.state.value.session!!.index)
    }

    /** Léo corrige l'assiette en touchant le moins possible à ce que l'enfant a fait. */
    @Test
    fun leoAdjustsThePlateOfTheChild() {
        fun shown(vararg pieces: Int): Set<Int> {
            var state = start(giving(Countable.PEAR, 3))
            pieces.forEachIndexed { spot, piece -> state = SessionEngine.place(state, piece, spot).state }
            repeat(2) { state = SessionEngine.handOver(state).state }
            assertEquals(FeedbackKind.TRY_AGAIN, state.feedback)
            val last = SessionEngine.handOver(state)
            assertEquals(FeedbackKind.SHOW_ANSWER, last.feedback)
            assertTrue("tout le monde a sa place : ${last.state.placed}", last.state.placed.values.toSet().size == 3)
            return last.state.placed.keys
        }
        assertEquals(setOf(4, 2, 0), shown(4, 2, 0, 1))
        assertEquals(setOf(4, 0, 1), shown(4))
        val done = SessionEngine.handOver(start(giving(Countable.PEAR, 3)))
        assertEquals("une assiette vide ne se donne pas", 0, done.state.attemptsOnCurrent)
    }

    @Test
    fun leoNamesWhatTheChildTouchedOnHim() = runTest(dispatcher) {
        val vm = play(Exercise.TouchLeo("t", LeoPart.EARS), last)
        vm.onChoiceSelected(LeoPart.NOSE.name)
        testScheduler.advanceTimeBy(4_000L)
        assertEquals("Ici, c'est mon nez.", spoken().first())
        voice.heard.clear()
        vm.onChoiceSelected(LeoPart.EARS.name)
        testScheduler.advanceTimeBy(4_000L)
        assertTrue("${spoken()}", "Ce sont mes oreilles. Et toi, montre tes oreilles !" in spoken())
    }

    /** L'album se tourne page à page, sans « Bravo » : il n'y avait rien à trouver. */
    @Test
    fun theGreenArrowTurnsThePagesThenGoesOn() = runTest(dispatcher) {
        val vm = play(Exercise.Album("a", Book.BATH), last)
        for (page in 1..2) {
            vm.onInteractiveCompleted()
            testScheduler.advanceTimeBy(4_000L)
            assertEquals(page, vm.state.value.session!!.page)
            assertTrue("$page : ${spoken()}", Book.BATH.told[page] in spoken().takeLast(2))
        }
        assertEquals("L'histoire finie passe à l'enfant et à l'adulte", "Et maintenant, raconte cette histoire à un grand !", spoken().last())
        voice.heard.clear()
        vm.onInteractiveCompleted()
        testScheduler.advanceTimeBy(4_000L)
        val now = vm.state.value.session!!
        assertEquals(listOf(1, 0), listOf(now.index, now.page))
        assertTrue("${spoken()}", spoken().none { "Bravo" in it })
    }

    /** Après une erreur, Léo dit ce que l'enfant a touché, sans le juger, puis ce que l'on cherche. Une carte qui répond pour l'image ne se nomme pas. */
    @Test
    fun leoSaysWhatWasTouched() = runTest(dispatcher) {
        fun seen(face: Face, skill: Skill = Skill.VOCABULARY) = Exercise.PickCard("n", skill, "?", "!", listOf(Face.Photo("sapin"), face), right = 0).seenAt("1")
        assertEquals("Là, c'est un lapin.", seen(Face.Photo("lapin")))
        assertEquals("Là, il y a deux pommes.", seen(Face.Group(2, Countable.APPLE)))
        assertEquals("Là, c'est un carré.", seen(Face.Figure(Form.SQUARE, Hue.RED)))
        assertEquals("Là, il est triste.", seen(Face.Mood(Emotion.SADNESS)))
        assertEquals("Là, il fait nuit.", seen(Face.Scene(Moment.NIGHT)))
        assertEquals("Là, c'est la mer.", seen(Face.Land(Landscape.SEA)))
        assertNull(seen(Noise.DRUM.face, Skill.HEAR_NOISE))
        assertNull(seen(Noise.LOUD.face, Skill.NUANCE))
        assertNull(seen(Face.Drawing(Sketch.NO)))

        var lit: String? = null
        SpeechSequence(voice).sayTryAgain(Exercise.PickCard("n", Skill.VOCABULARY, "Où est le sapin ?", "!", listOf(Face.Photo("sapin"), Face.Photo("lapin")), right = 0), "1") { lit = it ?: lit }
        assertEquals(listOf("Là, c'est un lapin.", "On cherche encore !", "Où est le sapin ?"), voice.heard)
        assertEquals("La carte s'allume pendant qu'il en parle", "1", lit)
    }

    /** « Fort » ou « doux » se comparent à un bruit ordinaire ; onze décibels les séparent, et les deux s'entendent. */
    @Test
    fun loudAndSoftAreHeardAgainstAnUsualSound() = runTest(dispatcher) {
        val game = Exercise.PickCard("n", Skill.NUANCE, "Est-il fort, ou doux ?", "C'est doux.", listOf(Noise.LOUD, Noise.SOFT).map { it.face }, right = 1, noise = Noise.SOFT, reference = Noise.USUAL)
        SpeechSequence(voice).sayPrompt(game, reminder = false, onHighlight = {}, onSyllable = {})
        assertEquals(listOf("Écoute d'abord ce son.", "♪ USUAL", "Écoute bien !", "♪ SOFT", "Est-il fort, ou doux ?"), voice.heard)

        fun peak(noise: Noise) = File("src/main/res/raw/noise_${noise.name.lowercase()}.wav").readBytes().drop(44).chunked(2) { (low, high) -> abs((high.toInt() shl 8) or (low.toInt() and 0xFF)) }.max()
        fun gap(a: Noise, b: Noise) = 20 * log10(peak(a).toDouble() / peak(b))
        for ((loud, soft) in listOf(Noise.LOUD to Noise.SOFT, Noise.DRUM_LOUD to Noise.DRUM_SOFT)) {
            assertEquals(11.0, gap(loud, soft), 1.0)
            assertEquals("Le bruit ordinaire est à mi-chemin", gap(loud, loud.reference!!), gap(soft.reference!!, soft), 1.0)
        }
    }

    /** Le bruit s'entend avant la question ; dans la leçon, juste après le nom de l'instrument. */
    @Test
    fun noisesAreHeardAtTheRightMoment() = runTest(dispatcher) {
        val lesson = Exercise.Look("l", Skill.HEAR_NOISE, Noise.INSTRUMENTS.map { it.face }, Noise.INSTRUMENTS.map { "${it.told}." }, "Écoute !", Noise.INSTRUMENTS)
        val game = Exercise.PickCard("n", Skill.HEAR_NOISE, "Qu'est-ce qui fait ce bruit ?", "C'est la cloche.", listOf(Noise.CLOCK, Noise.BELL).map { it.face }, right = 1, names = listOf("l'horloge", "la clochette"), stage = Face.NoiseBox, noise = Noise.BELL)
        with(SpeechSequence(voice)) {
            sayPrompt(lesson, reminder = false, onHighlight = {}, onSyllable = {})
            sayPrompt(game, reminder = false, onHighlight = {}, onSyllable = {})
        }
        assertEquals(
            listOf("C'est le tambour.", "♪ DRUM", "C'est la clochette.", "♪ BELL", "Ce sont les maracas.", "♪ MARACAS", "Écoute !", "Touche la flèche verte pour jouer !", "l'horloge", "la clochette", "Écoute bien !", "♪ BELL", "Qu'est-ce qui fait ce bruit ?"),
            voice.heard,
        )
    }

    /** « La manipulation s'effectue d'abord » : la première fois avec les mains, ensuite tantôt avec les mains, tantôt sur des cartes. Les jeux des plus petits, eux, ne reviennent pas. */
    @Test
    fun handsComeFirstInEveryClass() {
        for (level in SchoolLevel.entries - SchoolLevel.PETITE) {
            fun days(skills: SkillBook) = (0 until 40).flatMap { StepGenerator.buildSession(1, SessionMode.NUMBERS, 5, emptyMap(), 0L, Random(it), level = level, firstName = "Lina", skills = skills) }
                .filter { it.practises in setOf(Skill.SHAPE, Skill.PATTERN, Skill.SHARE, Skill.RANK) && it !is Exercise.Look }
            val first = days(SkillBook()).distinctBy { it.id to it.practises }
            val known = days(allSkillsAt(Difficulty.NORMAL))
            assertTrue("$level : ${first.size}", first.isNotEmpty() && first.count { it is Exercise.Arrange } > first.size / 2)
            assertTrue("$level : les deux ensuite", known.any { it is Exercise.Arrange } && known.any { it is Exercise.PickCard })
            for (mode in SessionMode.entries) for (seed in 0 until 10) {
                val session = StepGenerator.buildSession(1, mode, 5, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina", skills = allSkillsAt(Difficulty.HARD))
                assertTrue("$level, $mode", session.isNotEmpty() && session.none { it is Exercise.TouchLeo || it is Exercise.Album || it.practises in setOf(Skill.SEATS, Skill.HEAR_NOISE) })
            }
        }
    }

    /** Une boîte à jouets, à tout âge, ce n'est jamais une carte à choisir ; et un jeu n'y revient pas deux fois de suite. */
    @Test
    fun everyToyBoxIsOnlyForTheHands() {
        for (level in SchoolLevel.entries) for (seed in 0 until 40) {
            val games = toys(seed, level = level).filterNot { it is Exercise.Look }
            assertTrue("$level", games.all { it is Exercise.Arrange || it is Exercise.TouchLeo })
            assertTrue("$level : ${games.map { it.practises }}", games.zipWithNext().all { (a, b) -> a.practises != b.practises })
        }
    }

    /** Le rang se compte depuis la locomotive, et Léo recompte avec l'enfant qui s'est trompé de siège. */
    @Test
    fun leoCountsTheSeatsFromTheEngine() = runTest(dispatcher) {
        val board = Board.Ranks(4)
        val ex = Exercise.Arrange("r", Skill.RANK, board, listOf(Piece(Face.Photo("lapin"), setOf(board.spotOf(3)), sought = "On compte depuis la locomotive : premier, deuxième, troisième.")), "?", "Le lapin est sur le troisième siège.")
        assertEquals("Le premier est contre la locomotive, à droite", 3, board.spotOf(1))
        val vm = play(ex, last)
        vm.onPiecePlaced(0, 2)
        testScheduler.advanceTimeBy(6_000L)
        assertEquals(listOf("Là, c'est le deuxième siège.", "On compte depuis la locomotive : premier, deuxième, troisième."), spoken())
        vm.onPiecePlaced(0, 1)
        testScheduler.advanceTimeBy(6_000L)
        assertTrue("${spoken()}", ex.answer in spoken())
    }
}

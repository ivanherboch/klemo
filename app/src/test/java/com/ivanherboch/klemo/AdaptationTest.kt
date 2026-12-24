package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Piece
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.skill
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Un enfant pour qui tous les jeux ont la même difficulté. */
internal fun allSkillsAt(difficulty: Difficulty) = SkillBook(Skill.entries.associateWith { SkillState(it, difficulty) })

/** « Donne-moi trois pommes », avec deux pommes de trop. */
internal fun giving(thing: Countable, count: Int) = Exercise.Arrange(
    "g", Skill.GIVE, Board.Plate(thing, count), List(count + 2) { Piece(Face.Photo(thing.wordId), (0 until count).toSet()) },
    "Donne-moi ${thing.amount(count)} !", "${thing.amount(count)}, merci !",
)

/** La même séance, [count] pièces plus loin : chacune est à une place qui lui va. */
internal fun ExerciseSessionState.placing(count: Int): ExerciseSessionState {
    val ex = current as Exercise.Arrange
    var state = this
    while (state.placed.size < minOf(count, ex.goal)) {
        val (piece, spot) = ex.pieces.indices.filter { it !in state.placed }.firstNotNullOf { piece -> ex.spotFor(piece, state.placed)?.let { piece to it } }
        state = SessionEngine.place(state, piece, spot).state
    }
    return state
}

/** La difficulté qui suit l'enfant : quand elle change, et ce qu'elle change dans les jeux. */
class AdaptationTest {
    private val day = SpacedReview.DAY_MS

    private fun after(start: Difficulty, vararg outcomes: Outcome) =
        outcomes.fold(SkillState(Skill.QUANTITY, start)) { state, outcome -> state.after(outcome, nowMs = 5L) }

    // ---- Quand la difficulté change ----

    @Test
    fun aShownAnswerMakesTheGameEasierAtOnce() {
        assertEquals(Difficulty.NORMAL, after(Difficulty.HARD, Outcome.SHOWN).difficulty)
        assertEquals(Difficulty.EASY, after(Difficulty.NORMAL, Outcome.SHOWN).difficulty)
        assertEquals("Rien de plus simple", Difficulty.EASY, after(Difficulty.EASY, Outcome.SHOWN).difficulty)
        assertEquals(5L, after(Difficulty.NORMAL, Outcome.SHOWN).lastPlayedAt)
    }

    @Test
    fun oneHelpIsForgivenTwoInARowAreNot() {
        assertEquals(Difficulty.NORMAL, after(Difficulty.NORMAL, Outcome.HELPED, Outcome.ALONE, Outcome.HELPED).difficulty)
        assertEquals(Difficulty.EASY, after(Difficulty.NORMAL, Outcome.HELPED, Outcome.HELPED).difficulty)
    }

    @Test
    fun itTakesThreeFirstTrySuccessesInARowToGoUp() {
        val alone = Outcome.ALONE
        assertEquals(Difficulty.NORMAL, after(Difficulty.NORMAL, alone, alone).difficulty)
        assertEquals(Difficulty.HARD, after(Difficulty.NORMAL, alone, alone, alone).difficulty)
        assertEquals("Une aide interrompt la suite", Difficulty.NORMAL, after(Difficulty.NORMAL, alone, alone, Outcome.HELPED, alone).difficulty)
        assertEquals(Difficulty.HARD, after(Difficulty.HARD, *Array(10) { alone }).difficulty)
    }

    @Test
    fun acquiredMeansSeveralSuccessesAtTheHardestAndSurvivesOneHelp() {
        val alone = Outcome.ALONE
        assertFalse(after(Difficulty.NORMAL, alone, alone, alone).isAcquired)
        assertTrue(after(Difficulty.HARD, alone, alone, alone).isAcquired)
        assertTrue(after(Difficulty.HARD, alone, alone, alone, Outcome.HELPED).isAcquired)
        assertFalse(after(Difficulty.HARD, alone, alone, alone, Outcome.HELPED, Outcome.HELPED).isAcquired)
    }

    /** Ces identifiants sont dans la base et les sauvegardes des familles : en changer un effacerait ce que l'enfant a fait. */
    @Test
    fun savedNamesNeverChange() {
        val saved = "letter first_sound count_syllables join_syllables syllable word quantity compare calculate number_line shape pattern length vocabulary " +
            "animals body things place time " +
            "category close_words emotions story first_syllable change_syllables rhyme hear_sound first_name letter_twins trace_letter write_syllable write_word " +
            "give same_quantity digit trace_digit counting one_more decompose share rank move assembly sort_size weight sequence week months left_right path landscape " +
            "plants senses health matter safety colors " +
            "beat_syllables trace_lines " +
            "write_letter write_number draw_shape " +
            "hear_noise seats"
        assertEquals(saved.split(" ").toSet(), Skill.entries.map { it.id }.toSet())
        assertEquals(listOf("EASY", "NORMAL", "HARD"), Difficulty.entries.map { it.name })
        assertEquals("Des noms différents pour les parents", Skill.entries.size, Skill.entries.map { it.label }.distinct().size)
        assertNull(Skill.of("jeu disparu"))
    }

    // ---- Ce qui revient ----

    private fun session(level: SchoolLevel, seed: Int, book: SkillBook, mode: SessionMode = SessionMode.GUIDED, minutes: Int = 5) =
        StepGenerator.buildSession(1, mode, minutes, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina", skills = book)

    @Test
    fun whatWasHardComesBackAnotherDayInTheGreenButton() {
        val troubles = mapOf(
            SchoolLevel.MOYENNE to listOf(Skill.COMPARE, Skill.SHAPE, Skill.PATTERN, Skill.LENGTH, Skill.TIME, Skill.PLACE, Skill.ANIMALS),
            SchoolLevel.GRANDE to listOf(Skill.CALCULATE, Skill.NUMBER_LINE, Skill.SHAPE, Skill.JOIN_SYLLABLES, Skill.BODY, Skill.VOCABULARY),
            SchoolLevel.CP to listOf(Skill.CALCULATE, Skill.NUMBER_LINE),
        )
        for ((level, skills) in troubles) {
            for (skill in skills) {
                val hard = mapOf(skill to SkillState(skill, Difficulty.EASY, lastPlayedAt = 3 * day + 10))
                for (seed in 0 until 20) {
                    val tomorrow = session(level, seed, SkillBook(hard, nowMs = 4 * day))
                    assertEquals("$level, $skill : une seule fois par séance", 1, tomorrow.count { it.skill == skill })
                    val lesson = tomorrow[tomorrow.indexOfFirst { it.skill == skill } - 1]
                    assertTrue("$level, $skill : la petite leçon d'abord", lesson is Exercise.Look && lesson.taught == skill)
                }
                val sameDay = (0 until 20).count { seed -> session(level, seed, SkillBook(hard, nowMs = 3 * day + 20)).any { it.skill == skill } }
                assertTrue("$level, $skill : pas d'insistance le jour même", sameDay < 20)
            }
        }
        val sound = mapOf(Skill.FIRST_SOUND to SkillState(Skill.FIRST_SOUND, Difficulty.EASY, lastPlayedAt = 0L))
        assertTrue((0 until 20).all { seed -> session(SchoolLevel.MOYENNE, seed, SkillBook(sound, day), minutes = 7).any { it.skill == Skill.FIRST_SOUND } })
    }

    // ---- Ce que la difficulté change ----

    private fun played(level: SchoolLevel, difficulty: Difficulty): List<Exercise> = level.modes.flatMap { mode ->
        (0 until 60).flatMap { seed ->
            StepGenerator.buildSession(
                1, mode, 10, emptyMap(), 0L, Random(seed), Lessons.at(SessionMode.SYLLABLES, 1, seed % 12), Lessons.at(SessionMode.WORDS, 1, seed % 12),
                level = level, firstName = "Lina", skills = allSkillsAt(difficulty),
            )
        }
    }

    /** Sur Léo, tout se touche : ce n'est pas un choix entre des cartes. */
    private fun Exercise.choiceCount(): Int? = if (this is Exercise.TouchLeo) null else SessionEngine.choiceSpec(this)?.second?.size

    @Test
    fun anEasierGameNeverHasMoreThanTwoChoices() {
        for (level in SchoolLevel.entries) {
            for (ex in played(level, Difficulty.EASY)) {
                ex.choiceCount()?.let { assertEquals("$level : $ex", 2, it) }
                when (ex) {
                    is Exercise.WordMatchPicture -> assertTrue("Léo lit avec l'enfant : $ex", ex.readAloud)
                    is Exercise.WordBuildSyllables -> assertEquals("Que les syllabes du mot : $ex", WordCatalog.byId.getValue(ex.wordId).syllables.size, ex.tilePool.size)
                    is Exercise.SyllableBuild -> assertEquals("$ex", 3, ex.tilePool.size)
                    is Exercise.RobotWord -> assertEquals("$ex", 2, OralWords.count(ex.wordId))
                    is Exercise.Arrange -> if (ex.board is Board.Plate) assertTrue("$ex", ex.goal <= 5)
                    is Exercise.PickCard -> if (ex.skill == Skill.QUANTITY) {
                        val shown = (ex.stage ?: ex.cards[ex.right]) as Face.Group
                        val most = mapOf(SchoolLevel.PETITE to 2, SchoolLevel.MOYENNE to 3)[level] ?: 5
                        assertTrue("$level : $ex", shown.count <= most)
                    }
                    else -> Unit
                }
            }
        }
    }

    @Test
    fun aHarderGameNeverHasMoreThanThreeChoices() {
        for (level in SchoolLevel.entries) {
            val counts = played(level, Difficulty.HARD).mapNotNull { it.choiceCount() }
            assertEquals("$level", setOf(2, 3), counts.toSet())
        }
        val young = played(SchoolLevel.MOYENNE, Difficulty.HARD)
        assertTrue("Trois images quand deux ne suffisent plus", young.filter { it.skill == Skill.ANIMALS }.all { it.choiceCount() == 3 })
    }

    /** Un enfant qui n'a encore rien joué a la difficulté de sa classe. */
    @Test
    fun withoutAnyHistoryTheClassDecides() {
        for (skill in Skill.entries) assertEquals(Difficulty.NORMAL, SkillBook().difficulty(skill))
    }

    // ---- Pendant la séance ----

    private fun letters(id: String, right: String) = Exercise.LetterListenChoose(id, right, listOf("m", "a", "s"))
    private val velo = Exercise.SyllableCount("c", "velo", listOf(1, 2, 3))

    @Test
    fun afterAShownAnswerTheRestOfTheSessionGetsEasier() {
        var state = SessionEngine.start(SessionMode.GUIDED, listOf(letters("e1", "m"), velo, letters("e2", "a"), letters("e3", "s")))
        state = SessionEngine.submitChoice(state, "a").state
        state = SessionEngine.submitChoice(state, "a").state
        val shown = SessionEngine.submitChoice(state, "s")
        assertEquals(FeedbackKind.SHOW_ANSWER, shown.feedback)
        assertEquals(Outcome.SHOWN, shown.outcome)

        val queue = shown.state.queue
        assertEquals(listOf("e1", "c", "e2", "e1_retry", "e3"), queue.map { it.id })
        for (ex in queue.drop(2)) {
            val (right, choices) = SessionEngine.choiceSpec(ex)!!
            assertTrue("La bonne réponse et un seul piège : $ex", right in choices && choices.size == 2)
        }
        assertEquals("Un autre savoir-faire ne change pas", velo, queue[1])
        assertEquals("L'exercice à l'écran non plus", letters("e1", "m"), queue[0])
    }

    /** Repris juste après avoir été montré, l'exercice ne dit rien de ce que l'enfant sait faire seul. */
    @Test
    fun aRepeatedExerciseIsNotCountedTwice() {
        val retry = SessionEngine.start(SessionMode.LETTERS, listOf(letters("e1_retry", "m")))
        val solved = SessionEngine.submitChoice(retry, "m")
        assertTrue(solved.solved)
        assertNull(solved.outcome)
        val first = SessionEngine.start(SessionMode.LETTERS, listOf(letters("e1", "m")))
        assertEquals(Outcome.ALONE, SessionEngine.submitChoice(first, "m").outcome)
        val missed = SessionEngine.submitChoice(first, "a")
        assertNull("Pas fini", missed.outcome)
        assertEquals(Outcome.HELPED, SessionEngine.submitChoice(missed.state, "m").outcome)
    }

    /** Simplifier garde toujours un exercice faisable, quel que soit le jeu. */
    @Test
    fun everyGameCanBeShownThenRepeatedMoreSimply() {
        for (level in SchoolLevel.entries) {
            for (ex in played(level, Difficulty.HARD).distinctBy { it.toString().replace(it.id, "") }) {
                val spec = SessionEngine.choiceSpec(ex)
                val expected = SessionEngine.expectedTiles(ex)
                // Une pièce mal posée revient sur l'étagère, et l'on recommence autant qu'on veut : rien n'est montré d'office.
                if (ex.skill == null || ex is Exercise.Arrange) continue
                var state = SessionEngine.start(SessionMode.GUIDED, listOf(ex))
                repeat(3) {
                    if (state.revealCorrect) return@repeat
                    state = if (spec != null) {
                        SessionEngine.submitChoice(state, spec.second.first { it != spec.first && it !in state.eliminatedIds }).state
                    } else {
                        expected!!.reversed().fold(state) { s, tile -> if (s.attemptsOnCurrent > state.attemptsOnCurrent) s else SessionEngine.tapBuildTile(s, tile).state }
                    }
                }
                if (!state.revealCorrect) continue
                val retry = state.queue.last()
                assertEquals("${ex.id}_retry", retry.id)
                var again = SessionEngine.start(SessionMode.GUIDED, listOf(retry))
                val solved = if (spec != null) {
                    val (right, choices) = SessionEngine.choiceSpec(retry)!!
                    assertTrue("$retry", right in choices && choices.size == if (ex is Exercise.WordOddOneOut || ex is Exercise.TouchLeo) spec.second.size else 2)
                    SessionEngine.submitChoice(again, right).solved
                } else {
                    var done = false
                    for (tile in SessionEngine.expectedTiles(retry)!!) SessionEngine.tapBuildTile(again, tile).let { again = it.state; done = it.solved }
                    done
                }
                assertTrue("Impossible à réussir : $retry", solved)
            }
        }
    }
}

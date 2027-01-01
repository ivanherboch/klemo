package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Book
import com.ivanherboch.klemo.content.Confusion
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.GameSetup
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.Need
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
import com.ivanherboch.klemo.content.buildsOn
import com.ivanherboch.klemo.content.capitalized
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
    "g", Skill.GIVE, Board.Plate(thing, count), List(count + 2) { Piece(Face.Photo(thing.wordId), (0 until count + 2).toSet()) },
    "Donne-moi ${thing.amount(count)} !", "${thing.amount(count)}, merci !",
)

/** « Cache deux billes sous le gobelet ! » */
internal fun hiding(count: Int, total: Int) = Exercise.Arrange(
    "c", Skill.DECOMPOSE, Board.Cup(Countable.MARBLE, count, total), List(total) { Piece(Face.Photo(Countable.MARBLE.wordId), (0 until total).toSet()) },
    "Voici ${Countable.MARBLE.amount(total)}. Cache ${Countable.MARBLE.amount(count)} sous le gobelet !",
    "${Countable.MARBLE.amount(count).capitalized()} sous le gobelet, et ${Countable.MARBLE.amount(total - count)} à côté : cela fait ${Countable.MARBLE.amount(total)}.",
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
    fun acquiredMeansThreeDaysAtTheHardestAndSurvivesAbsentMindedness() {
        val alone = Outcome.ALONE
        assertFalse("dix réussites le même jour ne prouvent que ce jour-là", after(Difficulty.HARD, *Array(10) { alone }).isAcquired)
        assertFalse("trois jours, mais pas encore les jeux les plus difficiles", daily(Difficulty.NORMAL, alone, alone, alone).isAcquired)
        val acquired = daily(Difficulty.HARD, alone, alone, alone)
        assertTrue(acquired.isAcquired)
        for (slip in listOf(Outcome.HELPED, Outcome.SHOWN)) {
            val slipped = acquired.after(slip, nowMs = 9 * day)
            assertTrue("un faux pas isolé n'y change rien", slipped.isAcquired && slipped.difficulty == Difficulty.HARD)
            assertEquals("mais Klémo vérifie plus tôt", 10 * day, slipped.dueAt)
            assertEquals("avant tout ce qui n'est qu'en cours", Need.WAVERING, SkillBook(mapOf(Skill.QUANTITY to slipped), slipped.dueAt).need(Skill.QUANTITY))
            assertEquals("réussi à la vérification : oublié", 0, slipped.after(Outcome.ALONE, nowMs = 10 * day).stumbles)
            val twice = slipped.after(slip, nowMs = 10 * day)
            val third = twice.after(slip, nowMs = 11 * day)
            assertTrue("ni deux, ni trois", twice.isAcquired && third.isAcquired)
            assertEquals("Klémo y revient chaque jour", 12 * day, third.dueAt)
            val lost = third.after(slip, nowMs = 12 * day)
            assertFalse("quatre sur huit : cela se retravaille", lost.isAcquired)
            assertEquals("un cran plus facile", Difficulty.NORMAL, lost.difficulty)
            assertEquals("il faudra de nouveau trois jours", 0, lost.successDays)
        }
        val (a, h) = listOf(Outcome.ALONE, Outcome.HELPED)
        assertFalse("une fois sur deux, il ne le sait plus, même sans deux faux pas de suite", daily(Difficulty.HARD, a, a, a, h, a, h, a, h, a, h).isAcquired)
        assertTrue("une fois sur trois : étourdi, mais il sait", daily(Difficulty.HARD, a, a, a, h, a, a, h, a, a, h, a, a, h).isAcquired)
    }

    /** Ce qui n'est qu'en cours n'a pas droit à cette patience : deux aides de suite, et le jeu devient plus facile. */
    @Test
    fun whatIsNotAcquiredGetsEasierAfterTwoHelps() {
        val growing = daily(Difficulty.HARD, Outcome.ALONE, Outcome.ALONE, Outcome.HELPED, Outcome.HELPED)
        assertEquals(Difficulty.NORMAL, growing.difficulty)
        assertEquals(0, growing.successDays)
    }

    /** Une étourderie ne défait pas ce qui est solide, sinon aucune classe ne l'est jamais tout entière ; deux de suite, si, jusqu'à la réussite suivante. */
    @Test
    fun solidSurvivesOneSlipNotTwo() {
        val fresh = daily(Difficulty.HARD, Outcome.ALONE, Outcome.ALONE, Outcome.ALONE)
        assertFalse("pas encore revu une semaine après", fresh.isSolid())
        val solid = fresh.after(Outcome.ALONE, nowMs = 10 * day)
        assertTrue(solid.isSolid())
        val slipped = solid.after(Outcome.HELPED, nowMs = 12 * day)
        assertTrue("une étourderie", slipped.isSolid())
        val twice = slipped.after(Outcome.SHOWN, nowMs = 13 * day)
        assertFalse("deux de suite : à vérifier", twice.isSolid())
        assertTrue("su de nouveau", twice.after(Outcome.ALONE, nowMs = 14 * day).isSolid())
    }

    /** Un jeu par jour, à partir du premier. */
    private fun daily(start: Difficulty, vararg outcomes: Outcome) =
        outcomes.foldIndexed(SkillState(Skill.QUANTITY, start)) { index, state, outcome -> state.after(outcome, nowMs = (index + 1) * day) }

    /** Ce qui est acquis revient après 3 jours, puis 7, puis 14… à condition d'avoir vraiment attendu. */
    @Test
    fun whatIsAcquiredComesBackLessAndLessOften() {
        var state = daily(Difficulty.HARD, Outcome.ALONE, Outcome.ALONE, Outcome.ALONE)
        fun rest() = (state.dueAt - state.lastPlayedAt) / day
        val waits = mutableListOf(rest())
        repeat(5) { state = state.after(Outcome.ALONE, nowMs = state.dueAt); waits += rest() }
        assertEquals(listOf(3L, 7L, 14L, 30L, 60L, 60L), waits)
        state = daily(Difficulty.HARD, Outcome.ALONE, Outcome.ALONE, Outcome.ALONE)
        repeat(5) { state = state.after(Outcome.ALONE, nowMs = state.lastPlayedAt + 1_000L) }
        assertEquals("rejoué tout de suite, cela ne prouve rien de plus", 3L, rest())
    }

    /** Comme un enseignant : la leçon d'hier, la base de ce qui bloque, ce qui bloque, ce qui vacille, ce qui est en cours, ce qui reste à essayer, et enfin ce qui peut attendre. */
    @Test
    fun theOrderFollowsWhatTheChildNeeds() {
        val acquired = SkillState(Skill.SHAPE, Difficulty.HARD, streak = 3, lastPlayedAt = 7 * day, acquiredAt = 7 * day, reviewStage = 1)
        val growing = SkillState(Skill.PATTERN, lastPlayedAt = 8 * day, recent = List(3) { Outcome.ALONE })
        val yesterday = SkillState(Skill.CATEGORY, lastPlayedAt = 8 * day, recent = List(2) { Outcome.HELPED })
        val base = SkillState(Skill.QUANTITY, lastPlayedAt = 8 * day, recent = listOf(Outcome.ALONE))
        val weak = SkillState(Skill.COMPARE, Difficulty.EASY, lastPlayedAt = 8 * day, recent = List(3) { Outcome.SHOWN })
        val shaken = SkillState(Skill.COLORS, Difficulty.HARD, streak = 3, stumbles = 1, lastPlayedAt = 8 * day, acquiredAt = 2 * day)
        val states = listOf(acquired, growing, yesterday, base, weak, shaken).associateBy { it.skill }
        val order = listOf(Skill.CATEGORY, Skill.QUANTITY, Skill.COMPARE, Skill.COLORS, Skill.PATTERN, Skill.LENGTH, Skill.SHAPE)
        assertEquals(order, order.reversed().sortedWith(SkillBook(states, nowMs = 9 * day).byNeed))
        assertEquals(listOf(Need.RESTED, Need.UPKEEP), listOf(9L, 10L).map { SkillBook(states, nowMs = it * day).need(Skill.SHAPE) })
    }

    /** Chaque marche vient avant celle qui s'appuie sur elle, et aucune chaîne ne tourne en rond. */
    @Test
    fun everyStepLeadsSomewhere() {
        for (skill in Skill.entries) {
            val below = generateSequence(skill) { it.buildsOn }.take(Skill.entries.size + 1).toList()
            assertTrue("$skill tourne en rond", below.size <= Skill.entries.size)
            skill.buildsOn?.let { base -> assertTrue("$skill s'appuie sur $base, qui vient après", base.from <= skill.from) }
        }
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
            "hear_noise seats " +
            "sentence synonyms meanings word_family characters opposites nuance locate_sound writings spell alphabet agreement " +
            "read_sentence order_sentence punctuation problem groups doubles compare_numbers tens number_words tables money solids corners " +
            "measure data day_moments calendar duration past clock town plan globe young_animals animal_life life_cycle living joints food " +
            "tools making water experiments environment rules pictures france"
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

    /** Ce que l'enfant confond n'est d'abord jamais mis côte à côte ; à l'aise, c'est ce qu'on lui fait distinguer. */
    @Test
    fun confusionsArePartedFirstAndOpposedLater() {
        fun together(difficulty: Difficulty): List<Boolean> {
            val book = SkillBook(mapOf(Skill.DIGIT to SkillState(Skill.DIGIT, difficulty)), confusions = mapOf(Skill.DIGIT to listOf(Confusion("2", "5", 3))))
            return (0 until 60).flatMap { seed -> StepGenerator.buildSession(1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(seed), level = SchoolLevel.GRANDE, skills = book, programme = setOf(Skill.DIGIT)) }
                .filterIsInstance<Exercise.PickCard>().filter { it.skill == Skill.DIGIT && it.item in setOf("2", "5") }
                .map { ex -> ex.cards.containsAll(listOf(Face.Digit(2), Face.Digit(5))) }.also { assertTrue(it.size > 10) { "$difficulty : ${it.size} jeux" } }
        }
        for (difficulty in listOf(Difficulty.EASY, Difficulty.NORMAL)) assertTrue("$difficulty", together(difficulty).none { it })
        assertTrue(together(Difficulty.HARD).all { it })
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
    private fun Exercise.choiceCount(): Int? = if (this is Exercise.TouchLeo) null else this.answers?.second?.size

    @Test
    fun anEasierGameNeverHasMoreThanTwoChoices() {
        for (level in SchoolLevel.entries) {
            for (ex in played(level, Difficulty.EASY)) {
                ex.choiceCount()?.let { verifyEquals(2, it) { "$level : $ex" } }
                when (ex) {
                    is Exercise.WordMatchPicture -> assertTrue(ex.readAloud) { "Léo lit avec l'enfant : $ex" }
                    is Exercise.WordBuildSyllables -> verifyEquals(WordCatalog.byId.getValue(ex.wordId).syllables.size, ex.tilePool.size) { "Que les syllabes du mot : $ex" }
                    is Exercise.SyllableBuild -> verifyEquals(3, ex.tilePool.size) { "$ex" }
                    is Exercise.RobotWord -> verifyEquals(2, OralWords.count(ex.wordId)) { "$ex" }
                    is Exercise.Arrange -> (ex.board as? Board.Plate)?.let { assertTrue(it.count <= 5) { "$ex" } }
                    is Exercise.PickCard -> if (ex.skill == Skill.QUANTITY) {
                        val shown = (ex.stage ?: ex.cards[ex.right]) as Face.Group
                        val most = mapOf(SchoolLevel.PETITE to 2, SchoolLevel.MOYENNE to 3)[level] ?: 5
                        assertTrue(shown.count <= most) { "$level : $ex" }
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

    /** Une chance sur deux ne prouve rien : à partir de la moyenne section, deux cartes seulement quand la question n'a que deux réponses (la gauche ou la droite, oui ou non). */
    @Test
    fun twoCardsAreOnlyForQuestionsWithTwoAnswers() {
        for (level in SchoolLevel.entries - SchoolLevel.PETITE) for (difficulty in listOf(Difficulty.NORMAL, Difficulty.HARD)) {
            // La toute première séance de lecture, volontairement très douce, garde ses deux cartes ; elle ne compte pas vers l'acquis.
            val gentle = setOf(Exercise.SyllableListenChoose::class, Exercise.WordMatchPicture::class, Exercise.WordListenChoose::class)
            for (ex in played(level, difficulty)) if (ex.isCoinToss && !ex.isTwoSided) assertTrue(ex::class in gentle) { "$level, $difficulty : $ex" }
        }
    }

    /** Réussir avec deux cartes ramène à la difficulté de la classe, mais n'approche jamais de l'acquis. */
    @Test
    fun aCoinTossNeverCountsAsKnown() {
        fun lucky(start: Difficulty, times: Int) = (1..times).fold(SkillState(Skill.QUANTITY, start)) { state, n -> state.after(Outcome.ALONE, nowMs = n * day, byChance = true) }
        assertEquals(Difficulty.EASY, lucky(Difficulty.EASY, 2).difficulty)
        assertEquals("Il retrouve trois cartes", Difficulty.NORMAL, lucky(Difficulty.EASY, 3).difficulty)
        for (start in Difficulty.entries) lucky(start, 20).let {
            assertFalse("$start", it.isAcquired)
            assertEquals("$start", 0, it.successDays)
            assertTrue("$start : jamais au plus difficile par hasard", it.difficulty == start || it.difficulty == Difficulty.NORMAL)
        }
        val stumbled = SkillState(Skill.QUANTITY).after(Outcome.HELPED, nowMs = day)
        assertEquals("Le faux pas est oublié", 0, stumbled.after(Outcome.ALONE, nowMs = 2 * day, byChance = true).stumbles)
    }

    /** Il peine : ce où rien n'est encore gagné s'adoucit d'un cran, sans que sa vraie difficulté change ; ce qu'il a déjà réussi un autre jour, non. */
    @Test
    fun gamesSoftenWhileTheChildStruggles() {
        fun book(alone: Int, state: SkillState) = SkillBook(mapOf(state.skill to state), nowMs = 9 * day, latest = List(10) { if (it < alone) Outcome.ALONE else Outcome.HELPED })
        val missed = SkillState(Skill.QUANTITY).after(Outcome.HELPED, nowMs = 8 * day)
        assertEquals("un seul faux pas ne suffit pas à le noter plus facile", Difficulty.NORMAL, missed.difficulty)
        assertEquals("6 sur 10", Difficulty.EASY, book(6, missed).difficulty(Skill.QUANTITY))
        assertEquals("6 sur 10, au plus difficile", Difficulty.NORMAL, book(6, missed.copy(difficulty = Difficulty.HARD)).difficulty(Skill.QUANTITY))
        assertEquals("7 sur 10", Difficulty.NORMAL, book(7, missed).difficulty(Skill.QUANTITY))
        assertEquals("déjà réussi un autre jour", Difficulty.NORMAL, book(6, missed.copy(successDays = 1)).difficulty(Skill.QUANTITY))
        assertEquals("jamais joué : la leçon commence comme pour tous", Difficulty.NORMAL, book(6, missed).difficulty(Skill.COLORS))
        assertEquals("rien sous le plus facile", Difficulty.EASY, book(0, missed.copy(difficulty = Difficulty.EASY)).difficulty(Skill.QUANTITY))
        assertFalse("adouci n'est pas « à reprendre avec sa petite leçon »", book(6, missed).awaitsReview(Skill.QUANTITY))
    }

    /** Réussir vingt fois un jeu adouci ne prouve pas qu'il sait : même avec trois cartes, et même en petite section. */
    @Test
    fun aSoftenedGameNeverCountsAsKnown() {
        val game = Exercise.PickCard("q", Skill.QUANTITY, "Où est le trois ?", "C'est le trois.", listOf(Face.Digit(3), Face.Digit(1), Face.Digit(2)), right = 0)
        for (level in SchoolLevel.entries) {
            fun after(softened: Boolean) = (1..20).fold(SkillState(Skill.QUANTITY)) { state, n -> state.after(game, level, Outcome.ALONE, n * day, softened) }
            assertTrue("$level", after(softened = false).isAcquired)
            after(softened = true).let { assertFalse("$level", it.isAcquired); assertEquals("$level", 0, it.successDays) }
        }
    }

    /** Trois cartes : à la première erreur, il en reste deux, et la carte jamais essayée en fait toujours partie. */
    @Test
    fun theLastTrapIsTheOneNotYetTried() {
        val start = SessionEngine.start(SessionMode.LETTERS, listOf(letters("e1", "m")))
        for (wrong in listOf("a", "s")) {
            val left = SessionEngine.submitChoice(start, wrong).state
            val other = (setOf("a", "s") - wrong).single()
            assertFalse("Il reste un vrai choix", other in left.eliminatedIds)
        }
    }

    /** En petite section, ce que Léo a dû montrer revient à la séance suivante, sans l'ouvrir. */
    @Test
    fun whatWasShownComesBackInTheNextSession() {
        val shown = SkillState(Skill.SHAPE, lastPlayedAt = day, recent = listOf(Outcome.ALONE, Outcome.SHOWN))
        val twice = shown.copy(recent = listOf(Outcome.SHOWN, Outcome.SHOWN))
        assertEquals(listOf(Skill.SHAPE), SkillBook(mapOf(Skill.SHAPE to shown), 2 * day).toResume)
        assertEquals("Deux fois de suite : on n'insiste pas", emptyList<Skill>(), SkillBook(mapOf(Skill.SHAPE to twice), 2 * day).toResume)
        for (seed in 0 until 30) {
            val games = StepGenerator.buildSession(
                1, SessionMode.GUIDED, 5, emptyMap(), 2 * day, Random(seed), level = SchoolLevel.PETITE, firstName = "Lina", skills = SkillBook(mapOf(Skill.SHAPE to shown), 2 * day),
            ).filter { it !is Exercise.Look }
            assertTrue("${games.map { it.practises }}", games.drop(1).take(2).any { it.practises == Skill.SHAPE } && games.first().practises != Skill.SHAPE)
        }
    }

    /** Trop près de la fin pour revenir utilement : la question attend la séance suivante, au lieu de se répéter tout de suite. */
    @Test
    fun aRepeatNeedsRoomToBeUseful() {
        val spare = letters("autre", "a")
        fun afterAShownAnswer(rest: Int): List<String> {
            val queue = listOf(letters("e1", "m")) + List(rest) { velo.copy(id = "v$it") }
            var state = SessionEngine.start(SessionMode.GUIDED, queue, spares = mapOf(letters("e1", "m").practises to spare))
            for (wrong in listOf("a", "a", "s")) state = SessionEngine.submitChoice(state, wrong).state
            return state.queue.map { it.id }
        }
        assertEquals(listOf("e1", "v0", "v1"), afterAShownAnswer(2))
        assertEquals(listOf("e1", "v0", "v1", "e1_retry", "v2"), afterAShownAnswer(3))
    }

    /** Un enfant qui n'a encore rien joué a la difficulté de sa classe. */
    @Test
    fun withoutAnyHistoryTheClassDecides() {
        for (skill in Skill.entries) assertEquals(Difficulty.NORMAL, SkillBook().difficulty(skill))
    }

    /** Une fois sur deux, le jeu redemande ce qui fait hésiter ; sans hésitation, rien ne change au tirage. */
    @Test
    fun whatMakesHimHesitateComesBackMoreOften() {
        fun asked(book: SkillBook) = (0 until 400).map { seed -> GameSetup(SchoolLevel.GRANDE, Random(seed), book, "Lina").draw(Skill.DIGIT, 1..10, Int::toString) }
        val usual = asked(SkillBook())
        val hesitant = asked(SkillBook(hesitations = mapOf(Skill.DIGIT to setOf("6"))))
        assertTrue("${usual.count { it == 6 }}", usual.count { it == 6 } in 20..60)
        assertTrue("${hesitant.count { it == 6 }}", hesitant.count { it == 6 } in 180..260)
        assertEquals("les autres restent là", (1..10).toSet(), hesitant.toSet())
        assertEquals("dans un autre jeu, rien ne change", usual, asked(SkillBook(hesitations = mapOf(Skill.QUANTITY to setOf("6")))))
    }

    // ---- Pendant la séance ----

    /** Un jeu à trois cartes, dont la première est la bonne. */
    private fun game(id: String, skill: Skill) = listOf(
        Exercise.PickCard(id, skill, "Où ?", "Là.", listOf(Face.Digit(1), Face.Digit(2), Face.Digit(3)), right = 0),
    )

    private fun ExerciseSessionState.missed() = SessionEngine.submitChoice(SessionEngine.submitChoice(this, "1").state, "0").state
    private fun ExerciseSessionState.solved() = SessionEngine.submitChoice(this, "0").state

    @Test
    fun afterTwoStumblesSomethingEasyComesFirst() {
        val queue = game("a", Skill.DIGIT) + game("b", Skill.COMPARE) + game("c", Skill.RANK) + Exercise.LetterTrace("t", "l") + game("d", Skill.SHAPE)
        fun after(sure: Set<Skill>, first: (ExerciseSessionState) -> ExerciseSessionState): ExerciseSessionState {
            val one = SessionEngine.advance(first(SessionEngine.start(SessionMode.NUMBERS, queue, sure = sure)))
            return SessionEngine.advance(one.missed())
        }
        val relieved = after(setOf(Skill.SHAPE)) { it.missed() }
        assertEquals("un geste passe devant, et rien ne se perd", listOf("a", "b", "t", "c", "d"), relieved.queue.map { it.id })
        assertEquals(2, relieved.index)
        assertEquals("un seul faux pas ne change rien", queue, after(setOf(Skill.SHAPE)) { it.solved() }.queue)
        assertEquals("il souffle une fois, pas à chaque jeu", 0, relieved.stumblesInRow)
    }

    /** Sans rien de facile en réserve, le prochain jeu est allégé ; le réussir ne prouve alors rien de plus. */
    @Test
    fun withNothingEasyLeftTheNextGameIsLighter() {
        val queue = game("a", Skill.DIGIT) + game("b", Skill.COMPARE) + game("c", Skill.RANK)
        val one = SessionEngine.advance(SessionEngine.start(SessionMode.NUMBERS, queue).missed())
        val eased = SessionEngine.advance(one.missed())
        assertEquals("c", eased.current!!.id)
        assertEquals(2, (eased.current as Exercise.PickCard).cards.size)
        val right = eased.current!!.answers!!.first
        assertNull(SessionEngine.submitChoice(eased, right).outcome)
        val wrong = eased.current!!.answers!!.second.first { it != right }
        assertEquals("une aide, elle, compte", Outcome.HELPED, SessionEngine.submitChoice(SessionEngine.submitChoice(eased, wrong).state, right).outcome)
    }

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
            val (right, choices) = ex.answers!!
            assertTrue(right in choices && choices.size == 2) { "La bonne réponse et un seul piège : $ex" }
        }
        assertEquals("Un autre savoir-faire ne change pas", velo, queue[1])
        assertEquals("L'exercice à l'écran non plus", letters("e1", "m"), queue[0])
    }

    /** L'histoire, puis sa question : l'exercice repris attend que les deux soient passées. */
    @Test
    fun aRepeatedExerciseNeverComesBetweenAStoryAndItsGame() {
        val album = Exercise.Album("b", Book.entries.first())
        val question = Exercise.PickCard("q", Skill.STORY, "?", "!", listOf(Face.Page(album.book, 0), Face.Page(album.book, 1)), right = 0)
        fun queueAfterAShownAnswer(vararg rest: Exercise): List<String> {
            var state = SessionEngine.start(SessionMode.GUIDED, listOf(letters("e1", "m"), *rest))
            for (wrong in listOf("a", "a", "s")) state = SessionEngine.submitChoice(state, wrong).state
            assertTrue(state.revealCorrect)
            return state.queue.map { it.id }
        }
        assertEquals(listOf("e1", "c", "b", "q", "e1_retry", "e3"), queueAfterAShownAnswer(velo, album, question, letters("e3", "s")))
        assertEquals("après la question, il reprend sa place", listOf("e1", "b", "q", "e1_retry", "c"), queueAfterAShownAnswer(album, question, velo))
        assertEquals(listOf("e1", "b", "q", "e1_retry"), queueAfterAShownAnswer(album, question))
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
                val spec = ex.answers
                val expected = ex.expectedTiles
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
                    val (right, choices) = retry.answers!!
                    assertTrue("$retry", right in choices && choices.size == if (ex is Exercise.WordOddOneOut || ex is Exercise.TouchLeo) spec.second.size else 2)
                    SessionEngine.submitChoice(again, right).solved
                } else {
                    var done = false
                    for (tile in retry.expectedTiles!!) SessionEngine.tapBuildTile(again, tile).let { again = it.state; done = it.solved }
                    done
                }
                assertTrue("Impossible à réussir : $retry", solved)
            }
        }
    }
}

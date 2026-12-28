package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Domain
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.FACTS
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.PlaceFamily
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.content.spelledLetters
import com.ivanherboch.klemo.feature.exercise.sayAnswer
import com.ivanherboch.klemo.feature.exercise.sayCorrect
import com.ivanherboch.klemo.feature.exercise.sayPrompt
import com.ivanherboch.klemo.voice.SpeechSequence
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nombres, formes et monde : ce que le programme de maternelle demande, et ce qu'il demande d'éviter. */
@OptIn(ExperimentalCoroutinesApi::class)
class ProgrammeTest {
    private fun sessions(level: SchoolLevel, mode: SessionMode, difficulty: Difficulty = Difficulty.NORMAL): List<List<Exercise>> = (0 until 150).map { seed ->
        StepGenerator.buildSession(1, mode, 10, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina", skills = allSkillsAt(difficulty))
    }

    private fun picks(level: SchoolLevel, mode: SessionMode, difficulty: Difficulty = Difficulty.NORMAL) =
        sessions(level, mode, difficulty).flatten().filterIsInstance<Exercise.PickCard>()

    /** Les règles du programme valent pour tous les enfants, que les jeux se soient simplifiés ou corsés. */
    private fun allPicks(level: SchoolLevel, mode: SessionMode) = Difficulty.entries.flatMap { picks(level, mode, it) }

    private fun Exercise.PickCard.faces() = cards + listOfNotNull(stage)

    private fun mostIn(level: SchoolLevel) = when (level) {
        SchoolLevel.PETITE -> 4
        SchoolLevel.MOYENNE -> 6
        else -> 10
    }

    private val gameModes = listOf(SessionMode.NUMBERS, SessionMode.DISCOVER)

    /** Les photos se préparent pendant l'exercice d'avant : chaque mot annoncé doit en avoir une. */
    @Test
    fun everyPhotoPreparedInAdvanceExists() {
        val exercises = SessionMode.entries.flatMap { mode -> StepGenerator.buildSession(3, mode, 10, emptyMap(), 0L, Random(5)) }
        val words = exercises.flatMap { it.photoWordIds }
        assertTrue(words.isNotEmpty())
        assertEquals(emptyList<String>(), words.filter { WordCatalog.byId[it]?.photo == null })
    }

    @Test
    fun everyQuestionHasOneRightCardAmongDifferentOnes() {
        val onlyTwo = mutableSetOf<Skill>()
        for (level in SchoolLevel.entries) {
            for (mode in gameModes) {
                for (ex in picks(level, mode)) {
                    // « Plus que », « le plus lourd », « à gauche » : on compare toujours deux choses. Partout ailleurs, dès la moyenne section, deux cartes laisseraient le hasard répondre.
                    val two = level == SchoolLevel.PETITE || ex.skill in setOf(Skill.COMPARE, Skill.LEFT_RIGHT)
                    if (two) assertEquals("$ex", 2, ex.cards.size) else assertTrue("$ex", ex.cards.size in 2..3)
                    if (ex.cards.size == 2 && !two) onlyTwo += ex.skill
                }
                for (ex in allPicks(level, mode)) {
                    assertTrue("$ex", ex.right in ex.cards.indices)
                    assertEquals("Deux cartes pareilles : $ex", ex.cards.size, ex.cards.map { if (ex.skill == Skill.DATA) it else meaning(it) }.distinct().size)
                    assertTrue("$ex", ex.question.endsWith("?") && ex.answer.last() in ".!")
                }
            }
        }
        assertEquals("Deux cartes quand il n'y a que deux réponses possibles", emptySet<Skill>(), onlyTwo - setOf(
                Skill.SENTENCE, Skill.MEANINGS, Skill.LENGTH, Skill.WEIGHT, Skill.MEASURE, Skill.DURATION, Skill.DAY_MOMENTS, Skill.PLACE, Skill.TOWN, Skill.PAST, Skill.AGREEMENT, Skill.GLOBE,
                Skill.ANIMAL_LIFE, Skill.LIVING, Skill.WATER, Skill.EXPERIMENTS, Skill.ENVIRONMENT, Skill.SAFETY, Skill.RULES, Skill.FRANCE, Skill.SENSES, Skill.FOOD, Skill.TIME,
            ))
    }

    /** Ce qui distingue une carte d'une autre pour l'enfant : ni la couleur d'une forme, ni la façon de poser une collection. */
    private fun meaning(face: Face): Any = when (face) {
        is Face.Group -> face.count
        is Face.Figure -> if (face.form == Form.DISC) face.form to face.color else face.form
        is Face.Pencil -> face.length
        is Face.PencilRow -> face.pencils.map { it.length }
        else -> face
    }

    /** Petite section : jusqu'à quatre ; moyenne section : jusqu'à six ; grande section : jusqu'à dix. Le zéro n'est pas encore un nombre de choses. */
    @Test
    fun quantitiesStayWithinTheClass() {
        for (level in SchoolLevel.entries) {
            val most = mostIn(level)
            // Au CP, on lit et on écrit les nombres de zéro à cent (« zéro » animal devant, par exemple) ; on ne compte et ne partage que des collections de trente au plus.
            fun written(value: Int) = if (level == SchoolLevel.CP && value in 0..100) emptyList() else listOf(value)
            // En petite section, « ne pas se limiter aux petites collections » quand on compare d'un coup d'œil : voir PetiteSectionTest.
            val exercises = Difficulty.entries.flatMap { sessions(level, SessionMode.NUMBERS, it) + sessions(level, SessionMode.GUIDED, it) }.flatten()
                .filter { level != SchoolLevel.PETITE || it.practises != Skill.COMPARE }
            val counts = exercises.flatMap { ex ->
                when (ex) {
                    is Exercise.Arrange -> when (val board = ex.board) {
                        is Board.Plate -> listOf(board.count)
                        is Board.Wagon -> listOf(board.seats)
                        is Board.Cup -> listOf(board.total)
                        is Board.Share -> listOf(board.each * 2)
                        is Board.Ranks -> listOf(board.seats)
                        is Board.Strip -> board.values
                        else -> emptyList()
                    }
                    is Exercise.PickCard -> ex.faces().flatMap { face ->
                        when (face) {
                            is Face.Group -> listOf(face.count + face.added, face.count - face.removed)
                            is Face.Digit -> written(face.value)
                            is Face.NumberStrip -> face.values.flatMap(::written)
                            is Face.Track -> listOf(face.cells, face.at)
                            is Face.Mix -> listOf(face.things.sumOf { it.second })
                            is Face.Bars -> listOf(face.rows.maxOf { row -> row.sumOf { it.length } })
                            // Deux collections que l'on compare ne se comptent pas ensemble.
                            is Face.Shares -> if ("en plus" in ex.question) face.plates else listOf(face.plates.sum())
                            else -> emptyList()
                        }
                    }
                    else -> emptyList()
                }
            }
            assertTrue("$level : ${counts.min()}..${counts.max()}", counts.min() >= 1 && counts.max() <= if (level == SchoolLevel.CP) 30 else most)
        }
        val young = allPicks(SchoolLevel.MOYENNE, SessionMode.NUMBERS).flatMap { it.faces() }
        val withDigits = allPicks(SchoolLevel.MOYENNE, SessionMode.NUMBERS).filter { ex -> ex.faces().any { it is Face.Digit || it is Face.NumberStrip || it is Face.Track } }
        assertEquals("On compte des objets, jamais avec des chiffres seuls", setOf(Skill.DIGIT, Skill.NUMBER_LINE, Skill.MOVE), withDigits.map { it.skill }.toSet())
        assertTrue("Le rectangle vient en grande section", young.none { it is Face.Figure && it.form == Form.RECTANGLE })
    }

    /** La carte juste montre bien la quantité que dit la phrase. */
    @Test
    fun theRightCardShowsWhatLeoSays() {
        for (level in SchoolLevel.entries) {
            for (ex in allPicks(level, SessionMode.NUMBERS)) {
                if (ex.skill !in setOf(Skill.QUANTITY, Skill.COMPARE, Skill.CALCULATE, Skill.ONE_MORE, Skill.NUMBER_LINE)) continue
                val stage = ex.stage
                val count = when (val face = ex.cards[ex.right]) {
                    is Face.Group -> face.count
                    is Face.Digit -> face.value
                    else -> continue
                }
                when (stage) {
                    is Face.Group -> assertEquals("$ex", stage.count + stage.added - stage.removed, count)
                    is Face.NumberStrip -> assertEquals("$ex", stage.values[stage.missing], count)
                    else -> {
                        val others = ex.cards.filterIndexed { i, _ -> i != ex.right }.map { (it as Face.Group).count }
                        when {
                            "le plus de" in ex.question -> assertTrue("$ex", others.all { it < count })
                            "le moins de" in ex.question -> assertTrue("$ex", others.all { it > count })
                            else -> assertTrue("$ex", Countable.entries.any { ex.question == "Où vois-tu ${it.amount(count)} ?" })
                        }
                    }
                }
            }
        }
    }

    @Test
    fun necklacesAndPencilsHaveOnlyOneAnswer() {
        for (level in SchoolLevel.entries) {
            for (ex in allPicks(level, SessionMode.NUMBERS)) {
                (ex.stage as? Face.Necklace)?.takeIf { it.missing >= 0 }?.let { assertEquals("$ex", it.beads[it.missing], ex.cards[ex.right]) }
                if (ex.cards.first() is Face.Pencil) {
                    val lengths = ex.cards.map { (it as Face.Pencil).length }
                    assertEquals("$ex", if ("long" in ex.question) lengths.max() else lengths.min(), lengths[ex.right])
                    assertTrue("La couleur ne doit rien dire", ex.cards.distinctBy { (it as Face.Pencil).color }.size == ex.cards.size)
                }
                // Un carré est un rectangle particulier : le proposer comme erreur serait faux.
                if ("rectangle" in ex.question) assertTrue("$ex", ex.cards.none { it is Face.Figure && it.form == Form.SQUARE })
            }
        }
    }

    @Test
    fun factsUseKnownPicturesAndNeverHideASecondAnswer() {
        for (fact in FACTS) {
            assertTrue("${fact.question} : il faut deux pièges", fact.wrong.distinct().size >= 2)
            for (id in fact.wrong + fact.right) assertTrue("$id : pas de photo", WordCatalog.byId[id]?.pictureKey in PICTURE_RES)
            val alsoRight = FACTS.filter { it.question == fact.question }.map { it.right }
            assertTrue("${fact.question} : une autre bonne réponse parmi les pièges", fact.wrong.none { it in alsoRight })
        }
    }

    @Test
    fun theWorldFollowsTheClass() {
        val young = allPicks(SchoolLevel.MOYENNE, SessionMode.DISCOVER)
        val moments = young.flatMap { it.cards }.filterIsInstance<Face.Scene>().map { it.moment }.toSet()
        assertEquals("Les moments de la journée, l'été et l'hiver", setOf(Moment.DAY, Moment.NIGHT, Moment.MORNING, Moment.NOON, Moment.EVENING, Moment.SUMMER, Moment.WINTER), moments)
        fun places(level: SchoolLevel) = allPicks(level, SessionMode.DISCOVER).flatMap { it.cards }.filterIsInstance<Face.BallAt>().map { it.place.family }.toSet()
        val first = setOf(PlaceFamily.TABLE, PlaceFamily.BOX, PlaceFamily.DISTANCE)
        assertEquals("« Dans, dehors, à côté, au loin, tout près, devant, derrière »", first, places(SchoolLevel.PETITE))
        assertEquals("« Entre, plus haut, plus bas »", first + PlaceFamily.HEIGHT + PlaceFamily.ROW, places(SchoolLevel.MOYENNE))
        assertEquals("« Distinguer la gauche de la droite »", PlaceFamily.entries.toSet(), places(SchoolLevel.GRANDE))
        val later = FACTS.filter { it.from > SchoolLevel.MOYENNE }.map { it.question }
        assertTrue(young.none { it.question in later })
        assertTrue("Tout finit par être demandé au CP", FACTS.map { it.skill }.toSet().flatMap { skill ->
            (0 until 60).flatMap { StepGenerator.buildSession(1, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(it), level = SchoolLevel.CP, skills = allSkillsAt(Difficulty.NORMAL), programme = setOf(skill)) }.filter { it.practises == skill }
        }.filterIsInstance<Exercise.PickCard>().map { it.question }.containsAll(FACTS.map { it.question }))
    }

    /** « Un jeton et encore un jeton, cela fait deux jetons » : jamais « un, deux, trois » en pointant les objets. */
    @Test
    fun numbersAreAlwaysSaidWithWhatIsCounted() = runTest {
        val give = giving(Countable.APPLE, 3)
        var state = SessionEngine.start(SessionMode.NUMBERS, listOf(give))
        val said = listOf(4, 1, 2).mapIndexed { spot, apple ->
            val given = SessionEngine.place(state, apple, spot)
            assertFalse("Le compte y est, et rien ne le dit : c'est à l'enfant de s'arrêter", given.solved)
            state = given.state
            give.said(apple, state.placed)
        }
        assertEquals(listOf("une pomme", "deux pommes", "trois pommes"), said)
        assertEquals("Celles que l'enfant a prises, et pas d'autres", setOf(4, 1, 2), state.placed.keys)
        assertTrue(SessionEngine.handOver(state).solved)

        val voice = FakeVoice()
        with(SpeechSequence(voice)) {
            sayPrompt(give, reminder = false, onHighlight = {}, onSyllable = {})
            sayCorrect(give) { "Bravo !" }
        }
        assertEquals(listOf("Donne-moi trois pommes !", "Touche les pommes.", "trois pommes, merci !"), voice.heard.toList())
    }

    @Test
    fun aMistakeEndsWithTheWholeSentence() = runTest {
        val ex = Exercise.PickCard("p", Skill.ANIMALS, "Quel animal a des plumes ?", "La poule a des plumes.", listOf(Face.Photo("chien"), Face.Photo("poule")), right = 1)
        val first = SessionEngine.submitChoice(SessionEngine.start(SessionMode.DISCOVER, listOf(ex)), "0")
        assertEquals(FeedbackKind.TRY_AGAIN, first.feedback)
        val second = SessionEngine.submitChoice(first.state, "0")
        assertEquals("Avec deux cartes, la réponse est montrée tout de suite", FeedbackKind.SHOW_ANSWER, second.feedback)
        assertTrue(second.state.queue.size == 2 && second.state.practicedGraphemes.isEmpty())

        val voice = FakeVoice()
        with(SpeechSequence(voice)) { sayAnswer(ex) }
        assertEquals("La poule a des plumes.", voice.heard.last())
    }

    /** Le bouton vert touche à tout, dans toutes les classes et dès la séance la plus courte. */
    @Test
    fun theGreenButtonCoversEveryDomain() {
        for (level in SchoolLevel.entries) {
            for (minutes in listOf(5, 7, 10)) {
                for (seed in 0 until 20) {
                    val games = StepGenerator.buildSession(1, SessionMode.GUIDED, minutes, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina")
                    val domains = games.filter { it !is Exercise.Look }.map { it.practises.domain }.toSet()
                    assertTrue("$level, $minutes min : pas de nombres", domains.any { it == Domain.NUMBERS || it == Domain.SHAPES })
                    if (level.isNursery || minutes > 5) {
                        assertTrue("$level, $minutes min : pas de monde", domains.any { it in setOf(Domain.SPEECH, Domain.SPACE_TIME, Domain.WORLD) })
                    }
                    // En petite section, les lettres de son prénom ne sont qu'une découverte parmi d'autres.
                    if (level > SchoolLevel.PETITE) assertTrue("$level, $minutes min : pas de lettre", games.any { it.practises == Skill.LETTER })
                }
            }
        }
    }

    @Test
    fun theFirstNameIsSpelledLetterByLetter() {
        assertEquals(listOf("l", "e", "a"), spelledLetters("Léa").map { it.letter })
        assertEquals("Les lettres répétées aussi", listOf("a", "n", "n", "a"), spelledLetters("Anna").map { it.letter })
        assertEquals(listOf("z", "o", "e", "l", "i"), spelledLetters("Zoé-Li").map { it.letter })
    }
}

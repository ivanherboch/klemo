package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.FACTS
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.content.photoWordIds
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
import org.junit.Assert.assertNotNull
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
        for (level in SchoolLevel.entries) {
            for (mode in gameModes) {
                for (ex in picks(level, mode)) {
                    // « Plus que », « moins que » : on compare toujours deux collections.
                    val two = level == SchoolLevel.MOYENNE || "Où y a-t-il le" in ex.question
                    assertEquals("$ex", if (two) 2 else 3, ex.cards.size)
                }
                for (ex in allPicks(level, mode)) {
                    assertTrue("$ex", ex.right in ex.cards.indices)
                    assertEquals("Deux cartes pareilles : $ex", ex.cards.size, ex.cards.map(::meaning).distinct().size)
                    assertTrue("$ex", ex.question.endsWith("?") && ex.answer.last() in ".!")
                }
            }
        }
    }

    /** Ce qui distingue une carte d'une autre pour l'enfant : ni la couleur d'une forme, ni la façon de poser une collection. */
    private fun meaning(face: Face): Any = when (face) {
        is Face.Group -> face.count
        is Face.Figure -> if (face.form == Form.DISC) face.form to face.color else face.form
        is Face.Pencil -> face.length
        else -> face
    }

    /** Moyenne section : jusqu'à six ; grande section : jusqu'à dix. Le zéro n'est pas encore un nombre de choses. */
    @Test
    fun quantitiesStayWithinTheClass() {
        for (level in SchoolLevel.entries) {
            val most = if (level == SchoolLevel.MOYENNE) 6 else 10
            val exercises = Difficulty.entries.flatMap { sessions(level, SessionMode.NUMBERS, it) + sessions(level, SessionMode.GUIDED, it) }.flatten()
            val counts = exercises.flatMap { ex ->
                when (ex) {
                    is Exercise.GiveObjects -> listOf(ex.count)
                    is Exercise.PickCard -> ex.faces().flatMap { face ->
                        when (face) {
                            is Face.Group -> listOf(face.count + face.added, face.count - face.removed)
                            is Face.Digit -> listOf(face.value)
                            is Face.NumberStrip -> face.values
                            else -> emptyList()
                        }
                    }
                    else -> emptyList()
                }
            }
            assertTrue("$level : ${counts.min()}..${counts.max()}", counts.min() >= 1 && counts.max() <= most)
        }
        val young = allPicks(SchoolLevel.MOYENNE, SessionMode.NUMBERS).flatMap { it.faces() }
        assertTrue("Des quantités à voir avant les chiffres", young.none { it is Face.Digit || it is Face.NumberStrip })
        assertTrue("Le rectangle vient en grande section", young.none { it is Face.Figure && it.form == Form.RECTANGLE })
    }

    /** La carte juste montre bien la quantité que dit la phrase. */
    @Test
    fun theRightCardShowsWhatLeoSays() {
        for (level in SchoolLevel.entries) {
            for (ex in allPicks(level, SessionMode.NUMBERS)) {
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
                (ex.stage as? Face.Necklace)?.let { assertEquals("$ex", it.beads[it.missing], ex.cards[ex.right]) }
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
        assertEquals("Le jour et la nuit, l'été et l'hiver", setOf(Moment.DAY, Moment.NIGHT, Moment.SUMMER, Moment.WINTER), moments)
        assertTrue("La boîte attend la grande section", young.flatMap { it.cards }.none { it is Face.BallAt && !it.place.onTable })
        val later = FACTS.filter { it.later }.map { it.question }
        assertTrue(young.none { it.question in later })
        assertTrue("Tout finit par être demandé en grande section", picks(SchoolLevel.GRANDE, SessionMode.DISCOVER).map { it.question }.containsAll(FACTS.map { it.question }))
    }

    /** « Un jeton et encore un jeton, cela fait deux jetons » : jamais « un, deux, trois » en pointant les objets. */
    @Test
    fun numbersAreAlwaysSaidWithWhatIsCounted() = runTest {
        val give = Exercise.GiveObjects("g", Countable.APPLE, 3)
        assertEquals(listOf("une pomme", "deux pommes", "trois pommes"), SessionEngine.expectedTiles(give))
        var state = SessionEngine.start(SessionMode.NUMBERS, listOf(give))
        repeat(2) { state = SessionEngine.tapNext(state).also { assertFalse(it.solved) }.state }
        assertEquals("deux pommes", state.assembledTiles.last())
        assertTrue(SessionEngine.tapNext(state).solved)

        val voice = S1RecordingVoice()
        with(SpeechSequence(voice)) {
            sayPrompt(give, reminder = false, onHighlight = {}, onSyllable = {})
            sayCorrect(give) { "Bravo !" }
        }
        assertEquals(listOf("Donne-moi trois pommes !", "Touche les pommes.", "trois pommes, merci !"), voice.plays.map { it.first.spoken })
    }

    @Test
    fun aMistakeEndsWithTheWholeSentence() = runTest {
        val ex = Exercise.PickCard("p", Skill.ANIMALS, "Quel animal a des plumes ?", "La poule a des plumes.", listOf(Face.Photo("chien"), Face.Photo("poule")), right = 1)
        val first = SessionEngine.submitChoice(SessionEngine.start(SessionMode.DISCOVER, listOf(ex)), "0")
        assertEquals(FeedbackKind.TRY_AGAIN, first.feedback)
        val second = SessionEngine.submitChoice(first.state, "0")
        assertEquals("Avec deux cartes, la réponse est montrée tout de suite", FeedbackKind.SHOW_ANSWER, second.feedback)
        assertTrue(second.state.queue.size == 2 && second.state.practicedGraphemes.isEmpty())

        val voice = S1RecordingVoice()
        with(SpeechSequence(voice)) { sayAnswer(ex) }
        assertEquals("La poule a des plumes.", voice.plays.last().first.spoken)
    }

    /** Le bouton vert touche à tout, dans toutes les classes et dès la séance la plus courte. */
    @Test
    fun theGreenButtonCoversEveryDomain() {
        for (level in SchoolLevel.entries) {
            for (minutes in listOf(5, 7, 10)) {
                for (seed in 0 until 20) {
                    val games = StepGenerator.buildSession(1, SessionMode.GUIDED, minutes, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina")
                    val number = games.firstOrNull { it is Exercise.GiveObjects || (it as? Exercise.PickCard)?.isAboutNumbers() == true }
                    assertNotNull("$level, $minutes min : pas de nombres", number)
                    if (level.isNursery || minutes > 5) {
                        val world = games.firstOrNull { (it as? Exercise.PickCard)?.isAboutNumbers() == false }
                        assertNotNull("$level, $minutes min : pas de monde", world)
                    }
                    assertTrue("$level, $minutes min : pas de lettre", games.any { it is Exercise.LetterListenChoose })
                }
            }
        }
    }

    private fun Exercise.PickCard.isAboutNumbers() = cards.first().let { it is Face.Group || it is Face.Digit || it is Face.Figure || it is Face.Pencil }

    @Test
    fun theFirstNameIsSpelledLetterByLetter() {
        assertEquals(listOf("l", "e", "a"), spelledLetters("Léa").map { it.letter })
        assertEquals("Les lettres répétées aussi", listOf("a", "n", "n", "a"), spelledLetters("Anna").map { it.letter })
        assertEquals(listOf("z", "o", "e", "l", "i"), spelledLetters("Zoé-Li").map { it.letter })
    }
}

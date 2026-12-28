package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.CLOSE_WORDS
import com.ivanherboch.klemo.content.Cell
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Domain
import com.ivanherboch.klemo.content.Emotion
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.FAR_STARTS
import com.ivanherboch.klemo.content.FEELINGS
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Family
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.HEARD_IN
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.RHYMES
import com.ivanherboch.klemo.content.SAME_START
import com.ivanherboch.klemo.content.STORIES
import com.ivanherboch.klemo.content.SYLLABLE_CHANGES
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.Writing
import com.ivanherboch.klemo.content.along
import com.ivanherboch.klemo.content.looksLike
import com.ivanherboch.klemo.content.numberWord
import com.ivanherboch.klemo.content.rankWord
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.CustomProgramme
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.ProgrammesFormat
import com.ivanherboch.klemo.feature.exercise.sayAnswer
import com.ivanherboch.klemo.feature.exercise.sayCorrect
import com.ivanherboch.klemo.feature.exercise.sayPrompt
import com.ivanherboch.klemo.feature.parent.about
import com.ivanherboch.klemo.voice.SpeechSequence
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tous les savoir-faire du programme : chacun a sa leçon et ses jeux, dans les limites de la classe, et les parents peuvent choisir. */
@OptIn(ExperimentalCoroutinesApi::class)
class SavoirFaireTest {
    /** Les jeux de [skill] dans la séance que les parents obtiennent en ne choisissant que lui ; le reste est de la révision. */
    private fun only(skill: Skill, level: SchoolLevel, seed: Int, difficulty: Difficulty = Difficulty.NORMAL, minutes: Int = 10, firstName: String = "Lina") =
        StepGenerator.buildSession(1, SessionMode.GUIDED, minutes, emptyMap(), 0L, Random(seed), level = level, firstName = firstName, skills = allSkillsAt(difficulty), programme = setOf(skill))
            .filter { it.practises == skill || skill == Skill.WRITE_SYLLABLE && it is Exercise.SyllableSlideBlend }

    private fun picks(skill: Skill, level: SchoolLevel): List<Exercise.PickCard> =
        if (skill !in level.skills) emptyList() else Difficulty.entries.flatMap { difficulty -> (0 until 25).flatMap { only(skill, level, it, difficulty) } }.filterIsInstance<Exercise.PickCard>()

    private fun <T> Exercise.PickCard.right(): T = cards[right].let { @Suppress("UNCHECKED_CAST") (it as T) }

    private val levels = SchoolLevel.entries

    private fun mostIn(level: SchoolLevel) = when (level) {
        SchoolLevel.PETITE -> 4
        SchoolLevel.MOYENNE -> 6
        else -> 10
    }

    // ---- Exhaustivité ----

    @Test
    fun everySkillHasALessonThenGamesInEveryClass() {
        for (level in levels) for (skill in level.skills) for (difficulty in Difficulty.entries) for (seed in 0 until 4) {
            val session = only(skill, level, seed, difficulty)
            val where = "$level, $skill, $difficulty"
            assertTrue("$where : un seul savoir-faire", session.all { it.practises == skill || (skill == Skill.SYLLABLE || skill == Skill.WRITE_SYLLABLE) && it is Exercise.SyllableSlideBlend })
            val lesson = session.first()
            assertTrue("$where : on apprend avant de jouer", skill.isGesture || lesson is Exercise.Look || lesson is Exercise.SyllableSlideBlend || lesson is Exercise.Album)
            assertTrue("$where : au moins deux jeux", session.count { it !is Exercise.Look && it !is Exercise.Album } >= 2)
            assertEquals("$where : un geste n'est jamais jugé", skill.isGesture, session.none { it.skill != null })
            for (ex in session) {
                assertEquals("$where : photo absente", emptyList<String>(), ex.photoWordIds.filter { WordCatalog.byId[it]?.pictureKey !in PICTURE_RES })
                ex.answers?.let { (right, choices) ->
                    // Sur Léo, tout se touche : ce n'est pas un choix entre des cartes.
                    val cards = ex !is Exercise.TouchLeo
                    assertTrue("$where : $ex", right in choices && (choices.size in 2..3 || !cards) && choices.distinct().size == choices.size)
                    if (difficulty == Difficulty.EASY && cards) assertEquals("$where : $ex", 2, choices.size)
                }
                if (ex is Exercise.PickCard) {
                    assertEquals("$where : deux cartes pareilles", ex.cards.size, ex.cards.map { if (ex.skill == Skill.DATA) it else meaning(it) }.distinct().size)
                    assertTrue("$where : $ex", ex.question.endsWith("?") && ex.answer.last() in ".!" && (ex.names.isEmpty() || ex.names.size == ex.cards.size))
                }
                if (ex is Exercise.Look) assertTrue("$where : $ex", ex.cards.size in 1..4 && ex.names.size == ex.cards.size && ex.names.all { it.isNotBlank() } && ex.moral.last() in ".!")
            }
        }
    }

    private fun meaning(face: Face): Any = when (face) {
        is Face.Group -> face.count
        is Face.Figure -> if (face.form == Form.DISC) face.form to face.color else face.form
        is Face.Pencil -> face.length
        is Face.PencilRow -> face.pencils.map { it.length }
        else -> face
    }

    /** Les attendus de l'école : ce qui commence en petite et en moyenne section, puis ce qui attend la grande section et le CP. */
    @Test
    fun eachClassHasItsOwnSkills() {
        val grande = setOf(
            Skill.RHYME, Skill.HEAR_SOUND, Skill.SYLLABLE, Skill.WRITE_SYLLABLE, Skill.CALCULATE, Skill.MONTHS, Skill.LEFT_RIGHT, Skill.PATH, Skill.LANDSCAPE,
            Skill.CHARACTERS, Skill.LOCATE_SOUND, Skill.DOUBLES, Skill.COMPARE_NUMBERS, Skill.PAST, Skill.PLAN, Skill.GLOBE, Skill.LIVING, Skill.JOINTS, Skill.MAKING, Skill.PICTURES,
        )
        // « Les contraires » : le programme n'en parle qu'au cycle 2.
        val cp = setOf(
            Skill.WORD, Skill.WRITE_WORD, Skill.OPPOSITES, Skill.ALPHABET, Skill.AGREEMENT, Skill.READ_SENTENCE, Skill.ORDER_SENTENCE, Skill.PUNCTUATION,
            Skill.TENS, Skill.NUMBER_WORDS, Skill.TABLES, Skill.MONEY, Skill.CORNERS, Skill.MEASURE, Skill.DATA, Skill.CLOCK, Skill.FOOD, Skill.FRANCE,
        )
        val moyenne = setOf(
            Skill.COUNT_SYLLABLES, Skill.JOIN_SYLLABLES, Skill.FIRST_SYLLABLE, Skill.FIRST_SOUND, Skill.LETTER_TWINS, Skill.TRACE_LETTER, Skill.WRITE_LETTER, Skill.TRACE_DIGIT, Skill.WRITE_NUMBER,
            Skill.DRAW_SHAPE, Skill.SHARE,
            Skill.NUMBER_LINE, Skill.RANK, Skill.MOVE, Skill.SORT_SIZE, Skill.WEIGHT, Skill.WEEK, Skill.SENSES, Skill.SAFETY,
            Skill.SYNONYMS, Skill.MEANINGS, Skill.WORD_FAMILY, Skill.NUANCE, Skill.CHANGE_SYLLABLES, Skill.SPELL, Skill.GROUPS, Skill.SOLIDS, Skill.DAY_MOMENTS, Skill.CALENDAR, Skill.DURATION,
            Skill.ANIMAL_LIFE, Skill.LIFE_CYCLE, Skill.EXPERIMENTS, Skill.ENVIRONMENT, Skill.RULES,
        )
        // Remplacés ensuite par « Compter les syllabes », « Tracer les lettres », le premier son et « Donner la bonne quantité ».
        val petiteOnly = setOf(Skill.BEAT_SYLLABLES, Skill.HEAR_NOISE, Skill.TRACE_LINES, Skill.SEATS)
        assertEquals(Skill.entries.toSet() - moyenne - grande - cp, SchoolLevel.PETITE.skills.toSet())
        assertEquals(Skill.entries.toSet() - petiteOnly - grande - cp, SchoolLevel.MOYENNE.skills.toSet())
        assertEquals(Skill.entries.toSet() - petiteOnly - cp, SchoolLevel.GRANDE.skills.toSet())
        assertEquals(Skill.entries - petiteOnly, SchoolLevel.CP.skills)
        // Petite section : à l'oreille, reconnaître un bruit et « frapper les syllabes d'un mot dans ses mains », et rien d'autre.
        for (level in levels) for (domain in Domain.entries) {
            val least = if (level == SchoolLevel.PETITE) (if (domain == Domain.SOUNDS) 2 else 3) else 4
            assertTrue("$level : $domain", level.skills.count { it.domain == domain } >= least)
        }
    }

    /** Un programme déjà choisi n'ouvre jamais une leçon d'une classe suivante. */
    @Test
    fun theClassAlwaysLimitsTheProgramme() {
        val session = StepGenerator.buildSession(1, SessionMode.GUIDED, 7, emptyMap(), 0L, Random(1), level = SchoolLevel.MOYENNE, programme = setOf(Skill.WORD, Skill.RHYME, Skill.SHAPE))
        assertEquals(Skill.SHAPE, session.first().practises)
        assertTrue(session.count { it.practises == Skill.SHAPE } >= session.size / 2 && session.all { it.practises in SchoolLevel.MOYENNE.skills })
        val nothingLeft = StepGenerator.buildSession(1, SessionMode.GUIDED, 7, emptyMap(), 0L, Random(1), level = SchoolLevel.MOYENNE, programme = setOf(Skill.WORD))
        assertTrue("Rien de sa classe : le programme habituel", nothingLeft.any { it is Exercise.SyllableDrum })
    }

    // ---- Une nouveauté à la fois ----

    /** Avec le seul bouton vert, chaque savoir-faire de la classe finit par arriver, deux par séance au plus et toujours expliqués d'abord. */
    @Test
    fun theGreenButtonReachesEverySkillStepByStep() {
        for (level in levels) for (seed in 0 until 12) {
            val rng = Random(seed)
            val met = mutableMapOf<Skill, SkillState>()
            var sessions = 0
            while (!met.keys.containsAll(level.skills) && sessions < 200) {
                val now = (sessions + 1) * SpacedReview.DAY_MS
                val session = StepGenerator.buildSession(1, SessionMode.GUIDED, 7, emptyMap(), now, rng, level = level, firstName = "Lina", skills = SkillBook(met.toMap(), now))
                val fresh = session.filterIsInstance<Exercise.Look>().map { it.taught }
                assertTrue("$level : deux nouveautés au plus, ici $fresh", fresh.size <= 2)
                for ((i, ex) in session.withIndex()) if (ex is Exercise.Look) assertEquals("$level : le jeu suit sa leçon", ex.taught, session[i + 1].practises)
                for (ex in session) if (ex.skill != null || ex.practises.isGesture) met[ex.practises] = succeeded(met[ex.practises], ex, level, now)
                sessions++
            }
            assertEquals("$level : jamais rencontrés", emptySet<Skill>(), level.skills.toSet() - met.keys)
            assertTrue("$level : $sessions séances", sessions <= level.skills.size)
        }
    }

    /** « Qui est à gauche ? » : la carte de gauche montre ce qui est à gauche, sinon deux cartes seraient justes. */
    @Test
    fun leftStaysOnTheLeft() {
        val games = listOf(SchoolLevel.GRANDE, SchoolLevel.CP).flatMap { picks(Skill.LEFT_RIGHT, it) }.filter { ex -> ex.cards.none { it is Face.BallAt } }
        assertEquals(setOf("à gauche", "à droite"), games.map { if ("à gauche" in it.question) "à gauche" else "à droite" }.toSet())
        assertTrue(games.any { it.stage is Face.Crowd } && games.any { it.stage == null })
        for (ex in games) assertEquals("$ex", if ("à gauche" in ex.question) 0 else 1, ex.right)
        for (ex in games) (ex.stage as? Face.Crowd)?.let { stage -> assertEquals("$ex", stage.wordIds.map(Face::Photo), ex.cards) }
    }

    private fun succeeded(before: SkillState?, exercise: Exercise, level: SchoolLevel, now: Long) =
        (before ?: SkillState(exercise.practises)).after(exercise, level, Outcome.ALONE, now)

    /** Choisies en nombre, les leçons passent toutes, quelques-unes à la fois : les suivantes viennent quand celles-ci tiennent. */
    @Test
    fun aLongProgrammeIsWorkedThroughInTurns() {
        val chosen = SchoolLevel.MOYENNE.skills.filter { it.domain == Domain.NUMBERS }.toSet()
        val played = mutableMapOf<Skill, SkillState>()
        for (day in 0 until 10) {
            val now = (day + 1) * SpacedReview.DAY_MS
            val session = StepGenerator.buildSession(1, SessionMode.GUIDED, 7, emptyMap(), now, Random(day), level = SchoolLevel.MOYENNE, skills = SkillBook(played.toMap(), now), programme = chosen)
            val today = session.map { it.practises }.distinct()
            assertEquals("Peu de leçons à la fois", 4, today.size)
            for (skill in today) {
                val games = session.filter { it !is Exercise.Look && it.practises == skill }
                assertTrue("$skill : deux jeux au moins", games.size >= 2)
                played[skill] = succeeded(played[skill], games.first(), SchoolLevel.MOYENNE, now)
            }
        }
        assertEquals(chosen, played.keys)
    }

    // ---- Une seule bonne réponse, et elle est vraie ----

    @Test
    fun hiddenThingsAndEqualSharesAreRight() {
        for (level in levels) {
            val most = mostIn(level)
            for (ex in picks(Skill.DECOMPOSE, level)) {
                val box = ex.stage as Face.HiddenBox
                val hidden = ex.cards[ex.right].let { (it as? Face.Digit)?.value ?: (it as Face.Group).count }
                assertTrue("$ex", box.visible + hidden <= most && ex.question.startsWith("Il y a ${box.thing.amount(box.visible + hidden)} en tout"))
            }
            // À partir de la grande section, un partage peut laisser un reste : trop peu pour en redonner à chacun.
            val (even, rest) = picks(Skill.SHARE, level).partition { it.stage == null }
            assertEquals("$level", level >= SchoolLevel.GRANDE, rest.isNotEmpty())
            for (ex in rest) {
                val children = if (ex.question.startsWith("Trois")) 3 else 2
                val total = (ex.stage as Face.Group).count
                val left = ex.cards[ex.right].let { (it as? Face.Digit)?.value ?: (it as Face.Group).count }
                assertTrue("$ex", left in 1 until children && (total - left) % children == 0 && total <= if (level == SchoolLevel.CP) 30 else most)
            }
            for (ex in even) {
                val equal = ex.cards.map { (it as Face.Shares).plates }.map { it.distinct().size == 1 }
                assertEquals("$ex", listOf(ex.right), equal.indices.filter { equal[it] })
                assertEquals("Le même nombre à partager : $ex", 1, ex.cards.map { (it as Face.Shares).plates.sum() }.distinct().size)
                assertTrue("$ex", ex.cards.all { (it as Face.Shares).plates.sum() <= if (level == SchoolLevel.CP) 30 else most })
            }
            for (ex in picks(Skill.SAME_QUANTITY, level)) assertEquals("$ex", (ex.stage as Face.Group).count, ex.right<Face.Group>().count)
        }
    }

    @Test
    fun ranksMovesAndDigitsAreRight() {
        for (level in levels) {
            for (ex in picks(Skill.RANK, level)) {
                val queue = (ex.stage as? Face.Queue)?.wordIds
                if (queue == null) {
                    val file = ex.right<Face.Ranked>()
                    assertTrue("$ex", level >= SchoolLevel.GRANDE && "le ${rankWord(file.at)} jeton" in ex.question && file.count <= if (level == SchoolLevel.CP) 20 else 10)
                    continue
                }
                assertEquals("Chaque animal une seule fois", queue.size, queue.distinct().size)
                // Compter depuis l'autre bout, ou dire combien sont devant : voir AuditDesProgrammesTest.
                if ("l'autre sens" in ex.question || "sont devant" in ex.question) continue
                val rank = queue.indexOf(ex.right<Face.Photo>().wordId) + 1
                val names = listOfNotNull("le ${rankWord(rank)}", "le dernier".takeIf { rank == queue.size }, "l'avant-dernier".takeIf { rank == queue.size - 1 && level >= SchoolLevel.GRANDE })
                assertTrue("$ex", names.any { ex.question.endsWith("Qui est $it ?") })
            }
            for (ex in picks(Skill.MOVE, level)) {
                val track = ex.stage as Face.Track
                val arrival = ex.right<Face.Digit>().value
                if ("D'où est-il parti" in ex.question) {
                    assertTrue("$ex", level >= SchoolLevel.GRANDE && arrival in track.shown && track.at - arrival in 1..3 && "${numberWord(track.at)}. D'où" in ex.question && numberWord(arrival) in ex.answer)
                    val told = if (track.at - arrival == 1) "d'une case" else "de ${numberWord(track.at - arrival)} cases"
                    assertTrue("$ex", "avancé $told" in ex.question)
                    continue
                }
                val steps = arrival - track.at
                assertTrue("La case d'arrivée se voit : $ex", arrival in track.shown && track.at in track.shown)
                assertTrue("$ex", arrival in 1..track.cells && steps != 0 && steps in -3..3 && (steps > 0) == ("avance" in ex.question))
                assertTrue("$ex", numberWord(track.at) in ex.question && numberWord(arrival) in ex.answer)
                if (level == SchoolLevel.MOYENNE) assertTrue("Une ou deux cases, jusqu'à six : $ex", steps in -2..2 && track.cells == 6)
            }
            for (ex in picks(Skill.DIGIT, level)) {
                val values = ex.cards.map { (it as Face.Digit).value }
                assertFalse("6 et 9 se confondent : $ex", values[ex.right] in listOf(6, 9) && values.containsAll(listOf(6, 9)))
                assertTrue("$ex", values.max() <= if (level == SchoolLevel.CP) 100 else mostIn(level))
            }
        }
    }

    @Test
    fun shapesSizesAndWeightsAreRight() {
        for (level in levels) {
            for (ex in picks(Skill.ASSEMBLY, level)) assertEquals("$ex", listOf(ex.right), ex.cards.indices.filter { ex.cards[it] == ex.stage })
            for (ex in picks(Skill.SORT_SIZE, level)) {
                val rows = ex.cards.map { row -> (row as Face.PencilRow).pencils.map { it.length } }
                assertEquals("$ex", listOf(ex.right), rows.indices.filter { rows[it] == rows[it].sorted() })
            }
            for (ex in picks(Skill.WEIGHT, level)) {
                if (ex.stage == null) {
                    // Ranger trois masses, ou reconnaître une balance droite : à partir de la grande section.
                    assertTrue("$ex", level >= SchoolLevel.GRANDE)
                    (ex.cards[ex.right] as? Face.Balance)?.let { assertTrue("$ex", it.isEven && ex.cards.count { card -> (card as Face.Balance).isEven } == 1) }
                    continue
                }
                val balance = ex.stage as Face.Balance
                assertEquals("$ex", if ("lourd" in ex.question) balance.heavy else balance.light, ex.right<Face.Photo>().wordId)
            }
        }
    }

    @Test
    fun arrowsLeadToTheHouseOnlyOnce() {
        for (level in listOf(SchoolLevel.GRANDE, SchoolLevel.CP)) for (ex in picks(Skill.PATH, level)) {
            val board = ex.stage as Face.Board
            assertTrue("Pas déjà arrivé", board.from != board.home)
            for ((i, card) in ex.cards.withIndex()) {
                val cells = board.from.along((card as Face.Arrows).moves)
                assertTrue("Le pion reste sur le quadrillage : $ex", cells.all { it.x in 0..2 && it.y in 0..2 })
                assertEquals("$ex", i == ex.right, board.home in cells)
            }
            val moves = ex.right<Face.Arrows>().moves
            assertEquals(board.home, board.from.along(moves).last())
            assertEquals("Pas de détour : $ex", moves.size, kotlin.math.abs(board.home.x - board.from.x) + kotlin.math.abs(board.home.y - board.from.y))
        }
        assertEquals(listOf(Cell(1, 0), Cell(1, 1)), Cell(0, 0).along(listOf(com.ivanherboch.klemo.content.Heading.RIGHT, com.ivanherboch.klemo.content.Heading.DOWN)))
    }

    // ---- Mots et sons ----

    @Test
    fun everyWordListHasItsPictures() {
        val words = CLOSE_WORDS.flatten() + Family.entries.flatMap { it.wordIds } + SAME_START.values.flatten() + FAR_STARTS + RHYMES.values.flatten() + HEARD_IN.values.flatten() +
            STORIES.flatMap { it.wrong + it.right } + SYLLABLE_CHANGES.flatMap { listOfNotNull(it.start, it.right) + it.alsoClose }
        assertEquals(emptyList<String>(), words.filter { WordCatalog.byId[it]?.pictureKey !in PICTURE_RES })
        val families = Family.entries.flatMap { it.wordIds }
        assertEquals("Un mot n'a qu'une famille", families.size, families.distinct().size)
        for (story in STORIES) assertTrue(story.question, story.wrong.size >= 2 && story.right !in story.wrong)
        for (feeling in FEELINGS) assertTrue(feeling.scene, feeling.right !in feeling.wrong && feeling.wrong.size >= 2)
        assertEquals("Chaque émotion se devine", Emotion.entries.toSet(), FEELINGS.map { it.right }.toSet())
    }

    @Test
    fun soundGamesNeverHideASecondAnswer() {
        fun Exercise.PickCard.wordIds() = cards.map { (it as Face.Photo).wordId }
        for (level in listOf(SchoolLevel.GRANDE, SchoolLevel.CP)) for (ex in picks(Skill.RHYME, level)) {
            val family = RHYMES.values.single { (ex.stage as Face.Photo).wordId in it }
            assertEquals("$ex", listOf(ex.right), ex.wordIds().indices.filter { ex.wordIds()[it] in family })
            assertEquals("Léo nomme chaque image", ex.cards.size, ex.names.size)
        }
        for (level in levels) for (ex in picks(Skill.FIRST_SYLLABLE, level)) {
            val family = SAME_START.values.single { (ex.stage as Face.Photo).wordId in it }
            assertEquals("$ex", listOf(ex.right), ex.wordIds().indices.filter { ex.wordIds()[it] in family })
            assertEquals(ex.cards.size, ex.names.size)
        }
        for ((graphemeId, words) in HEARD_IN) {
            val sound = Progression.graphemeById.getValue(graphemeId).soundId
            for (word in words) {
                assertTrue("$word : on n'y entend pas $graphemeId", sound in StepContent.wordSoundIds(word))
                assertTrue("$word commence par $graphemeId : ce serait un autre jeu", StepContent.wordInitialSoundId(word) != sound)
            }
        }
    }

    // ---- Lettres ----

    @Test
    fun theFirstNameIsFoundAmongOthers() {
        for (level in listOf(SchoolLevel.PETITE, SchoolLevel.MOYENNE)) for (name in listOf("Lina", "Zoé", "Marie-Lou", "Al", "")) for (ex in (0 until 30).flatMap { only(Skill.FIRST_NAME, level, it, firstName = name) }.filterIsInstance<Exercise.PickCard>()) {
            val shown = name.ifEmpty { "Léo" }
            // Son nom, ou « son étiquette », comme en arrivant à l'école ; sans prénom, c'est celle de Léo.
            assertTrue("$ex", shown in ex.question || ex.question == if (name.isEmpty()) "Où est mon étiquette ?" else "Où est ton étiquette ?")
            assertTrue("$ex", shown in ex.answer)
            when (val stage = ex.stage) {
                is Face.LetterStrip -> assertEquals("$ex", stage.letters[stage.missing], ex.right<Face.Letter>().letter)
                else -> assertEquals("$ex", shown, ex.right<Face.Label>().text)
            }
        }
    }

    @Test
    fun lettersInAnotherWritingAreRarelyLookalikes() {
        for (level in levels) for (ex in picks(Skill.LETTER_TWINS, level)) {
            val right = ex.right<Face.Letter>()
            assertEquals((ex.stage as Face.Letter).letter, right.letter)
            // « Distinguer des lettres visuellement proches (b/d, c/e/o, p/q) » : une seule à la fois, et jamais en moyenne section.
            assertTrue("$ex", ex.cards.map { it as Face.Letter }.count { it != right && looksLike(it.letter, right.letter) } <= if (level >= SchoolLevel.GRANDE) 1 else 0)
            if (level == SchoolLevel.MOYENNE) assertEquals("On part de la capitale", Writing.CAPITAL, (ex.stage as Face.Letter).writing)
        }
    }

    /** Les chiffres se tracent d'un seul trait ou deux, sans saut, et tiennent sur l'ardoise. */
    @Test
    fun everyDigitCanBeTraced() {
        for (digit in 1..9) {
            assertTrue(LetterStrokes.isTraceable("$digit"))
            val strokes = LetterStrokes.strokesFor("$digit")
            assertTrue("$digit", strokes.size in 1..2)
            for (stroke in strokes) {
                assertTrue("$digit", stroke.all { it.x in 0.1f..0.9f && it.y in 0.1f..0.9f })
                for ((a, b) in stroke.zipWithNext()) assertTrue("$digit : le trait saute de $a à $b", kotlin.math.hypot(b.x - a.x, b.y - a.y) < 0.12f)
            }
        }
        val traced = (0 until 40).flatMap { only(Skill.TRACE_DIGIT, SchoolLevel.MOYENNE, it) }.map { (it as Exercise.DigitTrace).digit }.toSet()
        assertEquals("Moyenne section : jusqu'à six", (1..6).toSet(), traced)
    }

    // ---- Voix ----

    @Test
    fun reciteSaysTheNextItemAtEachTap() = runTest {
        val week = only(Skill.WEEK, SchoolLevel.MOYENNE, 1).first() as Exercise.Recite
        var state = SessionEngine.start(SessionMode.GUIDED, listOf(week))
        for (day in listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi")) {
            val tap = SessionEngine.tapNext(state)
            assertFalse(tap.solved)
            assertEquals(day, tap.state.assembledTiles.last())
            state = tap.state
        }
        assertTrue(SessionEngine.tapNext(state).solved)
        assertEquals(listOf("dimanche", "Et la semaine recommence !"), said { sayCorrect(week) { "Bravo !" } })
        assertEquals("vingt et un", numberWord(21))
        assertEquals("trente", numberWord(30))
    }

    @Test
    fun aLessonNamesEachCardThenSaysWhatToRemember() = runTest {
        val lesson = only(Skill.SAFETY, SchoolLevel.MOYENNE, 1).first() as Exercise.Look
        val shown = mutableListOf<String?>()
        assertEquals(lesson.names + lesson.moral + "Touche la flèche verte pour jouer !", said { sayPrompt(lesson, reminder = false, onHighlight = shown::add, onSyllable = {}) })
        assertEquals("Chaque carte s'allume à son tour", listOf("0", "1", "2", null), shown)
        assertEquals("Une relance va droit au but", listOf("Touche la flèche verte pour jouer !"), said { sayPrompt(lesson, reminder = true, onHighlight = {}, onSyllable = {}) })
    }

    /** Aucune phrase ne laisse passer un mot mal formé : « de avion », « le orange », deux espaces ou un article en double. */
    @Test
    fun sentencesAreWellFormed() = runTest {
        val broken = Regex("\\b(de|le|la|du|que) [aeiouhéèêœ](?!uit\\b|ui)\\w*|  | \\.|\\b(le le|la la|un un)\\b|l' ", RegexOption.IGNORE_CASE)
        // Un nombre se cite tel quel : « le double de un », « sur le un ».
        val allowed = Regex("la ou |(de|le|que) un[ .]|que un |un et un|haut|hanche|huit|hublot|onz|le a |du a ", RegexOption.IGNORE_CASE)
        val sentences = levels.flatMap { level ->
            level.skills.flatMap { skill -> (0 until 12).flatMap { only(skill, level, it, Difficulty.entries[it % 3]) } }
        }.flatMap { ex ->
            when (ex) {
                is Exercise.PickCard -> listOf(ex.question, ex.answer) + ex.names
                is Exercise.Look -> ex.names + ex.moral
                is Exercise.Album -> ex.book.told + ex.book.questions.flatMap { listOf(it.asked, it.answer) }
                is Exercise.Arrange -> listOf(ex.question, ex.answer) + ex.pieces.flatMap { listOf(it.said, it.sought) } + (0 until ex.board.spots).map(ex.board::wrongSpot)
                else -> said { sayPrompt(ex, reminder = false, onHighlight = {}, onSyllable = {}); sayAnswer(ex) }
            }
        }.distinct()
        assertTrue(sentences.size > 500)
        assertEquals(emptyList<String>(), sentences.filter { broken.containsMatchIn(it.replace(allowed, "x")) })
    }

    private suspend fun said(what: suspend SpeechSequence.() -> Unit): List<String> {
        val voice = FakeVoice()
        with(SpeechSequence(voice)) { what() }
        return voice.heard.toList()
    }

    // ---- Choix des parents ----

    @Test
    fun theProgrammeIsKeptOnOneLineAndIgnoresWhatItCannotRead() {
        val programmes = mapOf(1L to CustomProgramme(setOf(Skill.SHAPE, Skill.LETTER), active = true), 12L to CustomProgramme(setOf(Skill.WEEK)), 3L to CustomProgramme(active = true))
        assertEquals(programmes, ProgrammesFormat.read(ProgrammesFormat.write(programmes)))
        assertEquals("1:on:letter.shape", ProgrammesFormat.write(mapOf(1L to CustomProgramme(setOf(Skill.SHAPE, Skill.LETTER), true))))
        assertEquals(mapOf(2L to CustomProgramme(setOf(Skill.SHAPE), true)), ProgrammesFormat.read("x:on:shape,2:on:shape.jeu_disparu,5:on"))
        assertTrue(ProgrammesFormat.read(null).isEmpty())
    }

    @Test
    fun theClassProgrammeComesBackWithoutLosingTheChoice() {
        val child = ChildProfile(1L, "Lina", "avatar_renard", 0L)
        fun settings(programme: CustomProgramme, level: SchoolLevel = SchoolLevel.MOYENNE) = KlemoSettings(schoolLevels = mapOf(1L to level), programmes = mapOf(1L to programme))
        val chosen = setOf(Skill.SHAPE, Skill.RHYME)
        assertEquals("La rime attend la grande section", setOf(Skill.SHAPE), settings(CustomProgramme(chosen, true)).programmeOf(child))
        assertEquals(chosen, settings(CustomProgramme(chosen, true), SchoolLevel.GRANDE).programmeOf(child))
        assertEquals(emptySet<Skill>(), settings(CustomProgramme(chosen, false)).programmeOf(child))
        assertEquals(emptySet<Skill>(), settings(CustomProgramme(chosen, true)).programmeOf(child.copy(id = 2L)))
    }

    /** Le nom d'abord ; à défaut, le domaine et ce qu'on y apprend. */
    @Test
    fun parentsFindALesson() {
        val lessons = SchoolLevel.CP.skills
        assertEquals("Les accents ne comptent pas", listOf(Skill.READ_SENTENCE), lessons.about("LIRE une phrase"))
        assertTrue(lessons.about("lettre").let { found -> Skill.LETTER in found && found.all { "lettre" in it.label.lowercase() } })
        val domain = Domain.entries.first { domain -> lessons.none { domain.label.lowercase() in it.label.lowercase() } }
        assertTrue("À défaut, par le domaine : ${domain.label}", lessons.about(domain.label).containsAll(lessons.filter { it.domain == domain }))
        assertEquals(lessons, lessons.about(" "))
        assertEquals(emptyList<Skill>(), lessons.about("trampoline"))
    }
}

package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Domain
import com.ivanherboch.klemo.content.Emotion
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.FACTS
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.Line
import com.ivanherboch.klemo.content.MOMENTS
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.STORIES
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionLength
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.looksLike
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.SchoolLevelsFormat
import com.ivanherboch.klemo.feature.exercise.sayCorrect
import com.ivanherboch.klemo.feature.exercise.sayPrompt
import com.ivanherboch.klemo.voice.SpeechSequence
import kotlin.math.hypot
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La petite section : les objectifs « à aborder avant 4 ans » du programme, et rien de ce qu'il garde pour plus tard. */
@OptIn(ExperimentalCoroutinesApi::class)
class PetiteSectionTest {
    private val petite = SchoolLevel.PETITE

    private fun session(mode: SessionMode, seed: Int, difficulty: Difficulty = Difficulty.NORMAL, minutes: Int = 10, firstName: String = "Lina") =
        StepGenerator.buildSession(1, mode, minutes, emptyMap(), 0L, Random(seed), level = petite, firstName = firstName, skills = allSkillsAt(difficulty))

    /** Tout ce qu'un enfant de petite section peut rencontrer, qu'il bute ou qu'il soit à l'aise. */
    private val everything: List<Exercise> by lazy {
        petite.modes.flatMap { mode -> Difficulty.entries.flatMap { difficulty -> (0 until 80).flatMap { session(mode, it, difficulty) } } }
    }

    /** Quand les parents choisissent [skill] : de quoi voir toutes ses questions. */
    private fun chosen(skill: Skill) = (0 until 20).flatMap { StepGenerator.buildSession(1, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(it), level = petite, firstName = "Lina", skills = allSkillsAt(Difficulty.NORMAL), programme = setOf(skill)) }

    private fun picks(skill: Skill) = (everything + chosen(skill)).filterIsInstance<Exercise.PickCard>().filter { it.skill == skill }.also { assertTrue("$skill : aucun jeu", it.size > 10) }

    // ---- Ce qu'elle contient ----

    @Test
    fun onlyTheSkillsOfTheClassAreWorked() {
        assertEquals(petite.skills.toSet(), everything.map { it.practises }.toSet())
        assertEquals("Rien à lire, les mêmes jeux qu'en moyenne section, sans écrire", SchoolLevel.MOYENNE.modes - SessionMode.WRITING, petite.modes)
        assertTrue("La boîte à jouets est là dans toutes les classes", SchoolLevel.entries.all { SessionMode.TOYS in it.modes })
    }

    /** « Scander les syllabes » et reconnaître « les sons du quotidien » suffisent. Compter les syllabes, les réunir ou entendre un son vient à partir de 4 ans. */
    @Test
    fun earGamesBeatSyllablesOrTellNoisesAndCloseWordsApart() {
        val ears = (0 until 40).flatMap { session(SessionMode.EARS, it) }
        assertEquals(setOf(Skill.BEAT_SYLLABLES, Skill.HEAR_NOISE, Skill.CLOSE_WORDS), ears.map { it.practises }.toSet())
        assertTrue(everything.none { it is Exercise.SyllableCount || it is Exercise.RobotWord || it is Exercise.LetterPictureMatch || it is Exercise.WordOddOneOut })
    }

    /** « Reconnaitre et nommer certaines lettres de son prénom écrit en capitales » ; on trace des traits et des ronds, pas des lettres. */
    @Test
    fun lettersAreThoseOfTheFirstName() {
        fun asked(difficulty: Difficulty, name: String) = (0 until 60).flatMap { session(SessionMode.LETTERS, it, difficulty, firstName = name) }.filterIsInstance<Exercise.LetterListenChoose>()
        assertEquals("D'abord les trois premières", setOf("a", "l", "e"), asked(Difficulty.NORMAL, "Alexandre").map { it.graphemeId }.toSet())
        assertEquals("Puis toutes", "alexndr".map { it.toString() }.toSet(), asked(Difficulty.HARD, "Alexandre").map { it.graphemeId }.toSet())
        assertTrue("Un prénom écrit dans un autre alphabet", asked(Difficulty.NORMAL, "Миша").isNotEmpty())
        for (name in listOf("Lina", "Milo", "Emma", "Al", "Hugo")) for (difficulty in Difficulty.entries) for (ex in asked(difficulty, name)) {
            assertEquals("$ex", if (difficulty == Difficulty.HARD) 3 else 2, ex.choices.size)
            for (a in ex.choices) for (b in ex.choices) assertTrue("$a et $b se ressemblent : $ex", a == b || !looksLike(a, b))
        }
        assertTrue(everything.none { it is Exercise.LetterTrace || it is Exercise.DigitTrace })
    }

    // ---- Les nombres ----

    /** « Jusqu'à trois, voire quatre » : quatre attend que l'enfant soit à l'aise. */
    @Test
    fun numbersStopAtThreeThenFour() {
        fun counts(difficulty: Difficulty) = (0 until 200).flatMap { session(SessionMode.NUMBERS, it, difficulty) }.flatMap { ex ->
            when {
                ex is Exercise.Arrange && (ex.board is Board.Wagon || ex.board is Board.Plate) -> listOf(ex.goal)
                ex is Exercise.PickCard && ex.skill in setOf(Skill.QUANTITY, Skill.SAME_QUANTITY, Skill.DIGIT) -> listOf(ex.cards[ex.right]).map { (it as? Face.Digit)?.value ?: (it as Face.Group).count }
                else -> emptyList()
            }
        }.toSet()
        assertEquals(setOf(1, 2), counts(Difficulty.EASY))
        assertEquals(setOf(1, 2, 3), counts(Difficulty.NORMAL))
        assertEquals(setOf(2, 3, 4), counts(Difficulty.HARD))
        for (ex in picks(Skill.DECOMPOSE)) assertTrue("$ex", Regex("^Il y a (deux|trois|quatre) ").containsMatchIn(ex.question))
        for (ex in picks(Skill.ONE_MORE)) assertTrue("De un à deux, de deux à trois, de trois à quatre : $ex", (ex.stage as Face.Group).let { it.added == 1 && it.removed == 0 && it.count in 1..3 })
        for (ex in everything.filterIsInstance<Exercise.Recite>()) assertEquals("La comptine de un à six", listOf("un", "deux", "trois", "quatre", "cinq", "six"), ex.items)
    }

    /** « Comparer globalement (sans dénombrer) des collections dont les quantités diffèrent d'un facteur au moins égal à deux. » */
    @Test
    fun comparedQuantitiesAreAtLeastTwiceApart() {
        val games = picks(Skill.COMPARE)
        for (ex in games) {
            val (few, many) = ex.cards.map { (it as Face.Group).count }.sorted()
            assertTrue("$ex", many >= 2 * few && many <= 8)
        }
        assertTrue("« Ne pas se limiter aux petites collections »", games.any { ex -> ex.cards.any { (it as Face.Group).count >= 6 } })
    }

    // ---- Les formes et les tailles ----

    /** « Des objets de même forme qu'un objet donné » : reconnaître, avant de savoir nommer. */
    @Test
    fun aShapeIsMatchedWithAModelOfAnotherColour() {
        for (ex in picks(Skill.SHAPE)) {
            val model = ex.stage as Face.Figure
            val right = ex.cards[ex.right] as Face.Figure
            assertEquals("$ex", "Regarde cette forme. Où est la même ?", ex.question)
            assertTrue("$ex", right.form == model.form && right.color != model.color)
            assertEquals("$ex", listOf(ex.right), ex.cards.indices.filter { (ex.cards[it] as Face.Figure).form == model.form })
        }
    }

    @Test
    fun patternsAlternateAndSizesAreVeryDifferent() {
        for (ex in picks(Skill.PATTERN)) assertEquals("$ex", 2, (ex.stage as Face.Necklace).beads.distinct().size)
        for (ex in picks(Skill.LENGTH)) {
            // Deux crayons très différents, ou deux paires dont une seule de même longueur.
            val lengths = ex.cards.map { card -> (card as? Face.Pencil)?.let { listOf(it.length) } ?: (card as Face.PencilRow).pencils.map { it.length } }
            if (lengths.all { it.size == 1 }) assertEquals("$ex", setOf(1f, 0.5f), lengths.flatten().toSet())
            else assertEquals("$ex", listOf(ex.right), lengths.indices.filter { lengths[it].distinct().size == 1 })
        }
        for (ex in picks(Skill.ASSEMBLY)) for (card in ex.cards) assertTrue("Quatre pièces au plus : $ex", (card as Face.Assembly).model.pieces <= 4)
    }

    // ---- Le temps, les histoires et le monde ----

    @Test
    fun timeIsTheDayAndTheNight() {
        val scenes = picks(Skill.TIME).flatMap { it.cards }.filterIsInstance<Face.Scene>().map { it.moment }.toSet()
        assertEquals(setOf(Moment.DAY, Moment.NIGHT), scenes)
        for (ex in picks(Skill.SEQUENCE)) {
            assertTrue("Le début ou la fin, jamais « juste après » : $ex", ex.stage == null && ("premier" in ex.question || "dernier" in ex.question))
            assertTrue("Ce que l'enfant vit : $ex", ex.cards.all { (it as Face.Step).tale.daily })
        }
    }

    @Test
    fun storiesAndQuestionsAreAboutEverydayLife() {
        val told = (0 until 60).flatMap { StepGenerator.buildSession(1, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(it), level = petite, skills = allSkillsAt(Difficulty.NORMAL), programme = setOf(Skill.STORY)) }
            .filterIsInstance<Exercise.PickCard>().filter { ex -> ex.practises == Skill.STORY && ex.cards.none { it is Face.Page } }.map { it.question }.toSet()
        val known = STORIES.filter { it.from == petite }
        assertEquals(known.size, told.size)
        assertTrue(known.size >= 6 && known.all { story -> told.any { story.question in it } })
        val asked = everything.filterIsInstance<Exercise.PickCard>().map { it.question }.toSet()
        assertEquals("Une question d'une autre classe", emptySet<String>(), FACTS.filter { it.from > petite }.map { it.question }.toSet() intersect asked)
        assertEquals("Le visage dit l'émotion, on ne la devine pas", emptyList<String>(), picks(Skill.EMOTIONS).map { it.question }.filterNot { question -> Emotion.entries.any { it.asked == question } })
        assertTrue(picks(Skill.EMOTIONS).none { ex -> ex.cards.any { it == Face.Mood(Emotion.FEAR) } })
        val alone = setOf("main", "jambe", "dent")
        for (ex in picks(Skill.BODY)) assertTrue("Une autre photo montre aussi la réponse : $ex", ex.question.startsWith("Où est l") && ex.cards.filterIndexed { i, _ -> i != ex.right }.all { (it as Face.Photo).wordId in alone })
        assertEquals("Quatre couleurs franches", setOf("rouge", "bleu", "jaune", "vert"), picks(Skill.COLORS).flatMap { it.cards }.map { (it as Face.Photo).wordId }.toSet())
        for (skill in listOf(Skill.ANIMALS, Skill.HEALTH, Skill.THINGS, Skill.MATTER)) assertTrue("$skill : toujours la même question", FACTS.count { it.skill == skill && it.from == petite } >= 4)
        for (fact in MOMENTS) for (id in fact.wrong + fact.right) assertTrue("$id : pas de photo", WordCatalog.byId[id]?.pictureKey in PICTURE_RES && fact.right !in fact.wrong)
    }

    // ---- Les séances ----

    @Test
    fun sessionsAreShorterThanInGrandeSection() {
        fun games(level: SchoolLevel, mode: SessionMode, minutes: Int) =
            StepGenerator.buildSession(1, mode, minutes, emptyMap(), 0L, Random(4), level = level, firstName = "Lina", skills = allSkillsAt(Difficulty.NORMAL)).count { it !is Exercise.Look && it !is Exercise.Album && (it as? Exercise.Arrange)?.board !is Board.Cup }
        assertEquals("une seule longueur", List(3) { SessionLength.YOUNG.games }, listOf(5, 7, 10).map { games(petite, SessionMode.GUIDED, it) })
        for (mode in petite.modes) for (minutes in listOf(5, 7, 10)) assertTrue("$mode, $minutes min", games(petite, mode, minutes) < games(SchoolLevel.GRANDE, mode, minutes))
    }

    /** Dès la première séance : parler, écouter, compter et découvrir le monde, avec une seule nouveauté expliquée d'abord. */
    @Test
    fun theFirstSessionTouchesEverythingGently() {
        for (seed in 0 until 40) {
            val games = StepGenerator.buildSession(1, SessionMode.GUIDED, 5, emptyMap(), 0L, Random(seed), level = petite, firstName = "Lina", skills = SkillBook())
            assertEquals("Un mot à retrouver pour commencer", Skill.VOCABULARY, games.first().practises)
            assertTrue(games.any { it is Exercise.SyllableDrum })
            assertTrue(games.any { it.practises.domain in setOf(Domain.NUMBERS, Domain.SHAPES) })
            assertTrue(games.any { it.practises.domain in setOf(Domain.SPACE_TIME, Domain.WORLD) })
            assertTrue("Une seule nouveauté", games.count { it is Exercise.Look } <= 1)
        }
    }

    /** « Manipuler d'abord » : chaque séance du jour fait poser, donner ou toucher, le premier jour comme les suivants. */
    @Test
    fun everyDailySessionHasSomethingForTheHands() {
        val books = listOf(SkillBook()) + Difficulty.entries.map(::allSkillsAt)
        for (skills in books) for (minutes in listOf(3, 5, 7, 10)) for (seed in 0 until 150) {
            val games = StepGenerator.buildSession(1, SessionMode.GUIDED, minutes, emptyMap(), 0L, Random(seed), level = petite, firstName = "Lina", skills = skills)
            assertTrue("$minutes min, $seed : $games", games.any { it is Exercise.Arrange || it is Exercise.TouchLeo })
        }
    }

    // ---- Les premiers tracés ----

    /** « Traits verticaux, traits horizontaux, points, boucles et cercles », dans le sens de l'écriture. */
    @Test
    fun linesGoTheWayWritingDoes() {
        for (line in Line.entries) {
            assertTrue("$line : ce n'est pas un signe à lire", line.sign !in Progression.graphemeById)
            val strokes = LetterStrokes.strokesFor(line.sign)
            for (stroke in strokes) {
                assertTrue("$line sort de l'ardoise", stroke.all { it.x in 0.1f..0.9f && it.y in 0.1f..0.9f })
                for ((a, b) in stroke.zipWithNext()) assertTrue("$line : le trait saute de $a à $b", hypot(b.x - a.x, b.y - a.y) < 0.12f)
            }
        }
        fun strokes(line: Line) = LetterStrokes.strokesFor(line.sign)
        assertTrue("De haut en bas", strokes(Line.UPRIGHT).all { it.first().y < it.last().y && it.first().x == it.last().x })
        assertTrue("De gauche à droite", strokes(Line.FLAT).all { it.first().x < it.last().x && it.first().y == it.last().y })
        val circle = strokes(Line.CIRCLE).single()
        assertTrue("Le rond se ferme", hypot(circle.first().x - circle.last().x, circle.first().y - circle.last().y) < 0.01f)
        assertTrue("Il part du haut et tourne vers la gauche, comme le O", circle[5].x < circle.first().x && circle[5].y > circle.first().y)
        assertTrue("Les boucles avancent vers la droite", strokes(Line.LOOPS).single().let { it.last().x - it.first().x > 0.5f })
        assertEquals("Tous les tracés reviennent", Line.entries.toSet(), everything.filterIsInstance<Exercise.LineTrace>().map { it.line }.toSet())
    }

    @Test
    fun leoSaysWhatToTrace() = runTest {
        val voice = FakeVoice()
        val circle = Exercise.LineTrace("l", Line.CIRCLE)
        with(SpeechSequence(voice)) {
            sayPrompt(circle, reminder = false, onHighlight = {}, onSyllable = {})
            sayCorrect(circle) { "Bravo !" }
        }
        assertEquals(listOf("Trace un cercle, comme le soleil !", "Bravo !", "Tu as tracé un cercle."), voice.heard.toList())
    }

    // ---- Le choix des parents ----

    /** Un enfant dont la classe n'a jamais été choisie reste en moyenne section : la petite section ne s'impose jamais. */
    @Test
    fun petiteSectionIsAlwaysAChoice() {
        val child = ChildProfile(1L, "Lina", "avatar_renard", 0L)
        assertEquals(SchoolLevel.MOYENNE, KlemoSettings().levelOf(child))
        val levels = mapOf(1L to petite, 2L to SchoolLevel.CP)
        assertEquals("1:ps,2:cp", SchoolLevelsFormat.write(levels))
        assertEquals(levels, SchoolLevelsFormat.read("1:ps,2:cp"))
        assertEquals(petite, KlemoSettings(schoolLevels = levels).levelOf(child))
        assertEquals("L'ordre de l'école", listOf("ps", "ms", "gs", "cp"), SchoolLevel.entries.map { it.id })
    }
}

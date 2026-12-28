package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionLength
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.TileAudio
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordTileAudio
import com.ivanherboch.klemo.content.lettersOfName
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.SchoolLevelsFormat
import com.ivanherboch.klemo.feature.exercise.sayAnswer
import com.ivanherboch.klemo.feature.exercise.sayCorrect
import com.ivanherboch.klemo.feature.exercise.sayFewerChoices
import com.ivanherboch.klemo.feature.exercise.sayPrompt
import com.ivanherboch.klemo.feature.exercise.sayTryAgain
import com.ivanherboch.klemo.voice.SpeechSequence
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Règles de l'école que l'application ne doit jamais contredire ; leurs sources sont dans `docs/audit-pedagogique.md`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PedagogieTest {
    private val steps = 1..Progression.LAST_STEP

    private val consonantNames: Set<String> =
        Progression.graphemes.filter { it.isConsonant }.map { it.spoken }.toSet() +
            AlphabetContent.letters.filter { Progression.graphemeById[it.letter]?.isConsonant == true && it.letter != "y" }.map { it.spokenName } +
            AlphabetContent.spelled.values

    private fun sessions(step: Int): List<Exercise> = SessionMode.entries.flatMap { mode ->
        (0 until 45).flatMap { seed ->
            fun lesson(of: SessionMode): Lesson = Lessons.at(of, step, Lessons.count(of, step).let { seed % it + Lessons.ROUND * (seed / it % 2) })
            StepGenerator.buildSession(step, mode, 10, emptyMap(), 0L, Random(seed), lesson(SessionMode.SYLLABLES), lesson(SessionMode.WORDS), skills = allSkillsAt(Difficulty.entries[seed % 3]))
        }
    }

    @Test
    fun consonantsAndVowelsAreToldApart() {
        val vowels = Progression.graphemes.filterNot { it.isConsonant }.map { it.id }.toSet()
        assertTrue(vowels.containsAll(listOf("a", "e", "i", "o", "u", "y", "é", "è", "ou", "on", "an", "in", "un", "oi", "eau", "oin", "ien", "ail", "er:e")))
        assertTrue(vowels.none { it in listOf("l", "m", "r", "s", "ch", "gn", "ph", "qu", "ss", "tt", "s:z", "c:s", "x", "w", "h") })
    }

    /** Guide de maternelle : « un élève qui ne connaît que le nom de la lettre r peinera à comprendre que RO fait ro et non èr-o ». */
    @Test
    fun aConsonantNameIsOnlySaidWhenNamingTheLetter() = runTest {
        for (step in steps) {
            for (ex in sessions(step).distinctBy { it.withoutId() }) {
                // « Vé » est aussi la première syllabe de « vélo » : seule compte la syllabe demandée.
                val asked = when (ex) {
                    is Exercise.LetterPictureMatch, is Exercise.WordOddOneOut -> null
                    is Exercise.SyllableSlideBlend -> ex.syllable.spoken
                    is Exercise.SyllableListenChoose -> ex.target.spoken
                    is Exercise.SyllableBuild -> ex.target.spoken
                    else -> continue
                }
                val voice = FakeVoice()
                with(SpeechSequence(voice)) {
                    sayPrompt(ex, reminder = false, onHighlight = {}, onSyllable = {})
                    sayTryAgain(ex)
                    sayFewerChoices(ex)
                    sayAnswer(ex)
                    sayCorrect(ex) { "Bravo !" }
                }
                val said = voice.heard.toList()
                assertTrue("Nom de lettre dans $ex : $said", said.none { it in consonantNames && it != asked })
            }
        }
    }

    private fun Exercise.withoutId(): String = toString().replace(id, "")

    @Test
    fun consonantsAreRecognisedThroughAWordThatStartsTheSame() {
        for (step in steps) {
            for (ex in sessions(step).filterIsInstance<Exercise.LetterPictureMatch>()) {
                val grapheme = Progression.graphemeById.getValue(ex.graphemeId)
                if (!grapheme.isConsonant) continue
                val reference = ex.referenceWordId
                assertNotNull("Mot-repère absent : $ex", reference)
                assertEquals("$ex", grapheme.soundId, StepContent.wordInitialSoundId(reference!!))
                assertFalse("Le mot-repère donne la réponse : $ex", reference in ex.choiceWordIds)
            }
        }
        // Au milieu d'un mot aussi, une consonne se cherche à partir d'un mot-repère : Léo ne la dit jamais seule.
        assertTrue("Une consonne au milieu d'un mot", sessions(2).any { it is Exercise.LetterPictureMatch && !it.isInitial && Progression.graphemeById.getValue(it.graphemeId).isConsonant })
        val l = sessions(1).filterIsInstance<Exercise.LetterPictureMatch>().filter { it.graphemeId == "l" }
        assertEquals("Le même repère que dans l'abécédaire", setOf("lapin"), l.map { it.referenceWordId }.toSet())
    }

    /** Programme du cycle 2 : le professeur « ne donne à lire que des mots […] déchiffrables ». */
    @Test
    fun everyWordToReadOnlyHasLettersAlreadyTaught() {
        for (step in steps) {
            for (word in Lessons.inStep(SessionMode.WORDS, step).flatMap { it.words }) {
                assertTrue("Étape $step, ${word.written} : lettre pas encore apprise", WordCatalog.isDecodableAt(word, step))
            }
        }
    }

    // ---- Maternelle ----

    /** Tous les niveaux d'aisance : un jeu simplifié ou corsé reste dans le programme de la classe. */
    private fun nurserySessions(level: SchoolLevel, firstName: String = "Hugo"): List<List<Exercise>> =
        (1..level.maxStep).flatMap { step ->
            level.modes.flatMap { mode ->
                (0 until 60).map { seed ->
                    val skills = allSkillsAt(Difficulty.entries[seed % 3])
                    StepGenerator.buildSession(step, mode, 10, emptyMap(), 0L, Random(seed), level = level, firstName = firstName, skills = skills)
                }
            }
        }

    /** Lire des mots « est conduit au cours préparatoire » : la maternelle ne montre jamais un mot à lire, ni la petite et la moyenne section une syllabe. */
    @Test
    fun nurserySchoolNeverAsksToReadAWord() {
        for (level in SchoolLevel.entries.filter { it.isNursery }) {
            for (ex in nurserySessions(level).flatten()) {
                val reads = when (ex) {
                    is Exercise.WordMatchPicture, is Exercise.WordListenChoose, is Exercise.WordBuildSyllables -> true
                    is Exercise.SyllableSlideBlend, is Exercise.SyllableListenChoose, is Exercise.SyllableBuild -> level <= SchoolLevel.MOYENNE
                    else -> false
                }
                assertFalse("$level : $ex", reads)
            }
        }
    }

    /** Moyenne section : « nommer les lettres de son prénom », et la valeur sonore des seules voyelles. */
    @Test
    fun moyenneSectionUsesTheLettersOfTheFirstNameAndTheVowels() {
        val expected = setOf("h", "u", "g", "o", "a", "e", "i")
        val exercises = nurserySessions(SchoolLevel.MOYENNE).flatten()
        val named = exercises.mapNotNull { (it as? Exercise.LetterListenChoose)?.graphemeId ?: (it as? Exercise.LetterTrace)?.graphemeId }.toSet()
        assertEquals(expected, named)
        for (ex in exercises.filterIsInstance<Exercise.LetterPictureMatch>()) {
            assertFalse("Son d'une consonne trop tôt : $ex", Progression.graphemeById.getValue(ex.graphemeId).isConsonant)
            assertTrue("$ex", ex.choiceWordIds.size in 2..3)
        }
        assertEquals(listOf("h", "u", "g", "o"), lettersOfName("Hugo"))
        assertEquals(listOf("z", "o", "e", "l", "i"), lettersOfName("Zoé-Lili"))
        assertEquals(listOf("f", "r", "a", "n", "c", "o", "i", "s"), lettersOfName("François"))
        assertEquals("Prénom écrit autrement : les voyelles suffisent", emptyList<String>(), lettersOfName("Миша"))
    }

    /** Grande section : la valeur sonore des lettres « hormis les occlusives », que l'on ne peut pas faire durer. */
    @Test
    fun grandeSectionKeepsTheConsonantsThatLast() {
        val stops = setOf("p", "t", "k", "b", "d", "g", "c", "qu")
        val worked = nurserySessions(SchoolLevel.GRANDE).flatten().flatMap { it.targetGraphemeIds }.toSet()
        assertTrue("$worked", worked.none { it in stops })
        assertTrue(worked.containsAll(listOf("l", "m", "r", "s", "f", "ch")))
    }

    @Test
    fun everyNurserySessionTrainsTheEar() {
        for (level in listOf(SchoolLevel.MOYENNE, SchoolLevel.GRANDE)) {
            for (minutes in listOf(5, 7, 10)) {
                val games = StepGenerator.buildSession(1, SessionMode.GUIDED, minutes, emptyMap(), 0L, Random(3), level = level, firstName = "Lina")
                assertTrue("$level, $minutes min", games.count { it.isEarGame } >= 2)
                assertEquals("Ce que les parents lisent", SessionLength.of(level, minutes).games, games.count { it !is Exercise.Look })
                val drum = games.indexOfFirst { it is Exercise.SyllableDrum }
                assertEquals("On frappe le mot avant de le compter", games[drum].targetWordId, games[drum + 1].targetWordId)
            }
        }
    }

    /** Mots des jeux d'oreille : connus, illustrés, et avec le même nombre de syllabes dans toute la France. */
    @Test
    fun oralWordsAreClearForEveryAccent() {
        for ((count, ids) in OralWords.byCount) {
            for (id in ids) {
                val word = WordCatalog.byId.getValue(id)
                assertEquals("$id : syllabes dites", count, OralWords.syllables(id).size)
                assertEquals("$id : syllabes écrites", count, word.syllables.size)
                assertFalse("$id : le « e » final s'entend dans le sud", word.graphemes.last() == "~e")
                assertTrue("$id : pas de photo", word.pictureKey in PICTURE_RES)
            }
        }
    }

    /** « Le nom est travaillé sans déterminant » : « un vélo » aurait une syllabe de trop. Et rien n'est félicité avant d'avoir compté. */
    @Test
    fun earGamesSayTheWordAloneAndNeverGiveTheAnswer() = runTest {
        for (ex in nurserySessions(SchoolLevel.GRANDE).flatten().filter { it.isEarGame }.distinctBy { it.withoutId() }) {
            val word = WordCatalog.byId.getValue(ex.targetWordId!!)
            val voice = FakeVoice()
            with(SpeechSequence(voice)) { sayPrompt(ex, reminder = false, onHighlight = {}, onSyllable = {}) }
            val said = voice.heard.toList()
            assertFalse("$said", word.spokenWithArticle in said)
            if (ex is Exercise.SyllableCount) assertEquals(listOf("Combien de syllabes dans ${word.spoken} ?"), said)
            if (ex is Exercise.RobotWord) {
                assertEquals("Les syllabes, puis la consigne", OralWords.syllables(word.id), said.dropLast(1).takeLast(OralWords.count(word.id)))
            }
        }
    }

    @Test
    fun drumCountsWhatTheChildHears() {
        var state = SessionEngine.start(SessionMode.EARS, listOf(Exercise.SyllableDrum("d", "pantalon"), Exercise.SyllableCount("c", "pantalon", listOf(1, 3))))
        repeat(2) {
            val beat = SessionEngine.beat(state)
            assertFalse(beat.solved)
            state = beat.state
        }
        assertEquals(OralWords.syllables("pantalon").take(2), state.assembledTiles)
        assertEquals("Il manque un coup : Léo attend", state, SessionEngine.drumRests(state, hurried = false).state)
        val all = SessionEngine.beat(state)
        assertFalse("Le compte y est, mais c'est à l'enfant de s'arrêter", all.solved)
        val last = SessionEngine.drumRests(all.state, hurried = false)
        assertTrue(last.solved && last.recordSuccess)

        state = SessionEngine.advance(last.state)
        assertEquals("Le tambour ne répond qu'à son jeu", state, SessionEngine.beat(state).state)
        assertTrue(SessionEngine.submitChoice(state, "3").solved)
        assertTrue("Aucune lettre créditée à l'oreille", state.practicedGraphemes.isEmpty())
    }

    @Test
    fun aClassLimitsWhatIsOpenWithoutErasingIt() {
        val child = ChildProfile(1L, "Lina", "avatar_renard", 0L, unlockedUpToStep = 4)
        assertEquals("Déjà loin : le CP est proposé", SchoolLevel.CP, KlemoSettings().levelOf(child))
        assertEquals(SchoolLevel.MOYENNE, KlemoSettings().levelOf(child.copy(unlockedUpToStep = 1)))
        assertEquals(SchoolLevel.GRANDE, KlemoSettings().levelOf(child.copy(unlockedUpToStep = 2)))
        val chosen = KlemoSettings(schoolLevels = mapOf(1L to SchoolLevel.GRANDE))
        assertEquals(2, chosen.openStepOf(child))
        assertEquals("Rien n'est perdu en revenant au CP", 4, KlemoSettings(schoolLevels = mapOf(1L to SchoolLevel.CP)).openStepOf(child))

        val levels = mapOf(1L to SchoolLevel.MOYENNE, 12L to SchoolLevel.CP)
        assertEquals(levels, SchoolLevelsFormat.read(SchoolLevelsFormat.write(levels)))
        assertEquals(mapOf(3L to SchoolLevel.GRANDE), SchoolLevelsFormat.read("x:ms,2,3:gs,4:ce1,"))
        assertTrue(SchoolLevelsFormat.read(null).isEmpty())
    }

    /** Une syllabe que la voix ne reconnaît pas comme un mot est épelée : « stie » donnait « esse-té-i ». */
    @Test
    fun syllablesTheVoiceSpelledOutAreRewritten() {
        assertEquals(TileAudio.Said("sthie"), WordTileAudio.of("stylo", "sty"))
        assertEquals("ksie", StepContent.syllableByWritten.getValue("xi").spoken)
        assertEquals("gnie", StepContent.syllableByWritten.getValue("gni").spoken)
    }
}

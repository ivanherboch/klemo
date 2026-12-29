package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.LessonPath
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.ORDERED
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.READ
import com.ivanherboch.klemo.content.Reading
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.WordCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * « Ne donner à lire que des mots déchiffrables » : ce que l'enfant lit seul n'a jamais une lettre qu'il n'a pas apprise, à aucune étape, ni avec le cahier de sons
 * d'aucune classe. Seul un mot que Léo lit avec lui ([Exercise.WordMatchPicture.readAloud]) échappe à la règle : c'est un modèle, pas une lecture.
 */
class DecodabiliteTest {
    private val steps = 1..Progression.LAST_STEP

    /** Des débuts d'année comme on en voit en classe : les voyelles d'abord, ou les sons longs, ou un manuel qui ouvre vite les sons à deux lettres. */
    private val classes: List<Set<String>> = listOf(
        "a i o u é e l r s m f",
        "a i o u é l r m s ch ou v f n j e",
        "a i é o u e l s m r p t v n ou on oi ch d b",
        "a e i o u é è ê l m r s t p n d b f v c g ch ou on an in oi j z k ll tt ss s:z",
    ).map { it.split(" ").toSet() }

    private val readings: List<Reading> = steps.map(Reading::at) + classes.map { Reading.of(it, 1) } + Reading.of(Progression.graphemes.map { it.id }.toSet(), 1)

    private fun name(reading: Reading) = if (reading.followsClass) "Classe ${reading.learning}" else "Étape ${reading.step}"

    /** Tout ce que l'enfant doit lire seul dans ce jeu ; vide si Léo lit avec lui, ou s'il n'y a que des images. */
    private fun toRead(ex: Exercise): List<List<String>> {
        fun words(ids: List<String>) = ids.map { WordCatalog.byId.getValue(it).graphemes }
        fun sentence(text: String) = (READ + ORDERED).first { it.text == text }.words
        return when (ex) {
            is Exercise.SyllableSlideBlend -> listOf(ex.syllable.graphemes)
            is Exercise.SyllableListenChoose -> ex.choices.map { it.graphemes }
            is Exercise.SyllableBuild -> listOf(ex.target.graphemes)
            is Exercise.WordMatchPicture -> if (ex.readAloud) emptyList() else words(listOf(ex.wordId))
            is Exercise.WordListenChoose -> words(ex.choiceWordIds)
            is Exercise.WordBuildSyllables -> words(listOf(ex.wordId))
            is Exercise.PickCard -> when (ex.practises) {
                Skill.READ_SENTENCE -> sentence((ex.stage as Face.Written).text)
                else -> emptyList()
            }
            is Exercise.Arrange -> if (ex.practises == Skill.ORDER_SENTENCE) sentence(ex.answer) else emptyList()
            else -> emptyList()
        }
    }

    @Test
    fun nothingToReadAloneIsOutOfReach() {
        val alone = listOf(Skill.SYLLABLE, Skill.WRITE_SYLLABLE, Skill.WORD, Skill.WRITE_WORD, Skill.READ_SENTENCE, Skill.ORDER_SENTENCE)
        for (reading in readings) {
            val met = mutableSetOf<Skill>()
            for (seed in 0 until 12) for (difficulty in Difficulty.entries) for (skill in alone) {
                fun lesson(mode: SessionMode) = LessonPath(mode, reading, emptyMap()).lessons.random(Random(seed))
                val games = StepGenerator.buildSession(
                    reading.step, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(seed), lesson(SessionMode.SYLLABLES), lesson(SessionMode.WORDS),
                    level = SchoolLevel.CP, skills = allSkillsAt(difficulty), programme = setOf(skill), reading = reading,
                )
                for (ex in games) for (tokens in toRead(ex)) {
                    met += ex.practises
                    assertTrue(reading.reads(tokens)) { "${name(reading)} : $tokens dans $ex" }
                }
                // Les morceaux à poser se lisent aussi, même ceux qui sont là pour tromper.
                for (ex in games) for (tile in ex.tilePool) assertTrue(ex is Exercise.SyllableBuild || tile.lowercase() in reading.pieces) { "${name(reading)} : « $tile » dans $ex" }
            }
            assertEquals("${name(reading)} : chacun de ces jeux doit se jouer", alone.toSet(), met intersect alone.toSet())
        }
    }

    /** Les leçons à choisir, les syllabes et les phrases d'une étape ne montrent que ses lettres et celles d'avant. */
    @Test
    fun everyStepOnlyHasWhatWasTaught() {
        for (reading in readings) {
            for (syllable in reading.syllables) assertTrue("${name(reading)} : ${syllable.written}", reading.reads(syllable.graphemes))
            for (word in reading.words) assertTrue("${name(reading)} : ${word.written}", reading.reads(word.graphemes))
            for (sentence in reading.sentences + reading.orders) assertTrue("${name(reading)} : ${sentence.text}", sentence.words.all(reading::reads))
            assertTrue("${name(reading)} : ${reading.sentences.size} phrases", reading.sentences.size >= 2 && reading.orders.size >= 2)
            for (mode in listOf(SessionMode.SYLLABLES, SessionMode.WORDS)) for (lesson in Lessons.readable(mode, reading)) {
                for (tokens in lesson.syllables.map { it.graphemes } + lesson.words.map { it.graphemes }) assertTrue("${name(reading)} : $tokens", reading.reads(tokens))
            }
        }
        for (step in steps) assertEquals("Étape $step", StepContent.syllablesByStep.getValue(step), Reading.at(step).syllables)
        assertFalse("« c » de citron n'est pas le « c » de canapé", Reading.withSounds(setOf("c", "i", "~e")).reads(listOf("c:s", "i")))
    }

    /** Le chemin inverse : une étape ouverte, et la lettre qui lui manque ne se lit pas. */
    @Test
    fun aLetterNotTaughtYetStaysClosed() {
        assertFalse(Reading.at(1).reads(WordCatalog.byId.getValue("velo")))
        assertTrue(Reading.at(2).reads(WordCatalog.byId.getValue("velo")))
        assertFalse("« chaud » attend « au »", Reading.at(5).reads(listOf("ch", "au", "~d")))
        assertFalse("« bras » n'a que des lettres connues à l'étape 4, mais deux consonnes de suite", Reading.at(4).reads(WordCatalog.byId.getValue("bras")))
        assertTrue(Reading.at(5).reads(WordCatalog.byId.getValue("bras")))
    }

    /** Une classe où l'on n'a encore vu que quelques sons ne laisse pas l'enfant sans rien à lire : Klémo suit son étape en attendant. */
    @Test
    fun tooFewSoundsKeepTheStepOfKlemo() {
        for (few in listOf(emptySet(), setOf("a"), setOf("l", "m", "r"), setOf("a", "i", "o"), setOf("a", "l"))) {
            val reading = Reading.of(few, 3)
            assertFalse("$few", reading.followsClass)
            assertEquals(3, reading.step)
        }
        for (sounds in classes) assertTrue("$sounds", Reading.of(sounds, 1).followsClass)
    }

    /** Six étapes sont devenues douze : personne ne perd une lettre qu'il lisait déjà. */
    @Test
    fun theSixStepsOfBeforeOpenEverythingTheyOpened() {
        for ((index, sounds) in SIX_STEPS.withIndex()) {
            val now = Progression.unlockedAt(Progression.ofSix(index + 1))
            val before = SIX_STEPS.take(index + 1).flatten()
            assertTrue("Étape ${index + 1} d'avant : il manque ${before - now}", now.containsAll(before))
            assertEquals("Un appareil pas encore à jour relit la même étape", index + 1, Progression.toSix(Progression.ofSix(index + 1)))
        }
        assertEquals("Aucun son oublié", Progression.graphemes.map { it.id }.toSet(), SIX_STEPS.flatten().toSet())
        for (step in steps) assertTrue("Étape $step : un appareil pas encore à jour n'en montre jamais moins", Progression.ofSix(Progression.toSix(step)) >= step)
    }

    private companion object {
        /** Les étapes des versions 0.1 à 0.56, telles quelles. */
        val SIX_STEPS = listOf(
            listOf("a", "l", "i", "m", "o", "r", "u", "é", "s"),
            listOf("e", "f", "ou", "n", "ch", "v", "j", "z"),
            listOf("p", "t", "c", "è", "ê", "d", "k", "b", "g", "ll", "mm", "nn", "pp", "rr", "tt"),
            listOf("on", "om", "oi", "an", "am", "au", "in", "im", "en", "em", "eau", "un"),
            listOf("ss", "qu", "s:z", "ai", "ei", "eu", "œu", "c:s", "ç", "er:e", "ez:e", "et:è", "gu", "g:j", "ge", "e:è"),
            listOf("h", "gn", "y", "y:j", "ph", "ain", "ein", "ill", "ail", "eil", "eill", "euill", "oin", "ien", "x", "w", "w:v"),
        )
    }
}

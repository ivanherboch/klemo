package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Line
import com.ivanherboch.klemo.content.Model
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.PlantPart
import com.ivanherboch.klemo.content.QUIZZES
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.Writing
import com.ivanherboch.klemo.content.numberWord
import com.ivanherboch.klemo.content.skills
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Les règles relevées dans les programmes en vigueur (docs/audit-pedagogique.md) : une par test, pour que rien ne s'en écarte plus. */
class AuditDesProgrammesTest {
    private fun session(skill: Skill, level: SchoolLevel, seed: Int, difficulty: Difficulty = Difficulty.NORMAL) =
        StepGenerator.buildSession(1, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina", skills = allSkillsAt(difficulty), programme = setOf(skill)).filter { it.practises == skill }

    private inline fun <reified T : Exercise> games(skill: Skill, level: SchoolLevel, seeds: Int = 60): List<T> =
        Difficulty.entries.flatMap { difficulty -> (0 until seeds).flatMap { session(skill, level, it, difficulty) } }.filterIsInstance<T>()

    private fun picks(skill: Skill, level: SchoolLevel) = games<Exercise.PickCard>(skill, level)

    private fun Exercise.PickCard.number() = cards[right].let { (it as? Face.Digit)?.value ?: (it as Face.Group).count }

    // ---- Lettres et sons ----

    /** « Donner le nom de toutes les lettres dans les trois graphies », fin de grande section. */
    @Test
    fun grandeSectionNamesEveryLetterInThreeWritings() {
        val asked = picks(Skill.LETTER, SchoolLevel.GRANDE).filter { "Où est la lettre" in it.question }.map { it.cards[it.right] as Face.Letter }
        assertEquals(('a'..'z').map { "$it" }.toSet(), asked.map { it.letter.lowercase() }.toSet())
        assertEquals(Writing.entries.toSet(), asked.map { it.writing }.toSet())
    }

    /** « Leur valeur sonore, hormis les occlusives » : on tient le son de F, L, M, N, R, S et Z ; un son qui claque ne se dit jamais seul. */
    @Test
    fun onlySoundsThatCanBeHeldAreSaidAlone() {
        assertEquals(setOf("f", "l", "m", "n", "r", "s", "z"), AlphabetContent.heldSounds.keys)
        assertTrue("« ch » n'est pas une lettre, et la voix de Léo dit mal V, J et CH tout seuls", listOf("ch", "v", "j").none { it in AlphabetContent.heldSounds })
        for (letter in AlphabetContent.letters) assertEquals("« ${letter.letter} »", letter.letter in AlphabetContent.heldSounds, letter.heard.startsWith("Elle fait : "))
    }

    /** « Correspondance entre les capitales, les scriptes et les cursives » dès la moyenne section. */
    @Test
    fun cursiveIsReadFromMoyenneSection() {
        for (level in listOf(SchoolLevel.MOYENNE, SchoolLevel.GRANDE, SchoolLevel.CP)) {
            val seen = picks(Skill.LETTER_TWINS, level).flatMap { listOfNotNull(it.stage) + it.cards[it.right] }.filterIsInstance<Face.Letter>().map { it.writing }.toSet()
            assertEquals("$level", Writing.entries.toSet(), seen)
        }
    }

    /** « Permuter des syllabes » en moyenne section. */
    @Test
    fun syllablesAreSwapped() {
        assertTrue(picks(Skill.CHANGE_SYLLABLES, SchoolLevel.MOYENNE).any { "à l'envers" in it.question })
    }

    /** « Tracer des cercles » : le trait est un cercle ; le disque, une forme pleine. */
    @Test
    fun theLineIsACircle() = assertEquals("un cercle", Line.CIRCLE.spoken)

    // ---- Nombres ----

    /** Grande section : de deux en deux à partir de un ou de deux. CP : aussi à partir d'un autre nombre et à rebours ; de cinq en cinq, c'est au CE1. */
    @Test
    fun countingFollowsTheClass() {
        fun counted(level: SchoolLevel) = games<Exercise.Recite>(Skill.COUNTING, level).map { it.marks.map(String::toInt) }.toSet()
        val grande = counted(SchoolLevel.GRANDE)
        assertTrue((1..19 step 2).toList() in grande && (2..20 step 2).toList() in grande && (10 downTo 1).toList() in grande)
        assertTrue("jamais au-delà de trente", grande.flatten().max() <= 30)
        val cp = counted(SchoolLevel.CP)
        val steps = cp.map { it[1] - it[0] }.toSet()
        assertEquals(setOf(1, 2, 10, -1), steps)
        assertTrue("à rebours d'un autre nombre que dix", cp.any { it.first() > 10 && it[1] < it[0] })
    }

    /** « Une collection à partir d'une autre et de l'écart », avec des énoncés où « de plus » n'annonce pas une addition. */
    @Test
    fun moreDoesNotAlwaysMeanAdding() {
        val problems = picks(Skill.PROBLEM, SchoolLevel.GRANDE).filter { "de plus que Lina" in it.question }
        val (misleading, direct) = problems.partition { it.question.startsWith("Tom a") }
        assertTrue(misleading.isNotEmpty() && direct.isNotEmpty())
        for (ex in problems) {
            val shown = (ex.stage as Face.Group).count
            assertTrue(ex.question, if (ex in misleading) ex.number() < shown else ex.number() > shown)
            assertTrue("${ex.question} ${ex.answer}", numberWord(ex.number()) in ex.answer || ex.number() == 1)
        }
        assertTrue("pas en moyenne section", picks(Skill.PROBLEM, SchoolLevel.MOYENNE).none { "de plus que Lina" in it.question && "Combien de" in it.question && it.question.startsWith("Tom a") })
    }

    /** Un rang jusqu'à six dès la moyenne section ; ensuite, on change de sens ; au CP, on dit combien sont devant. */
    @Test
    fun ranksGoUpToSixThenTheOtherWay() {
        fun queues(level: SchoolLevel) = picks(Skill.RANK, level).filter { it.stage is Face.Queue }
        fun Exercise.PickCard.size() = (stage as Face.Queue).wordIds.size
        for (level in listOf(SchoolLevel.MOYENNE, SchoolLevel.GRANDE, SchoolLevel.CP)) assertEquals("$level", 6, queues(level).maxOf { it.size() })
        assertTrue(queues(SchoolLevel.MOYENNE).none { "l'autre sens" in it.question })
        val turned = queues(SchoolLevel.GRANDE).filter { "l'autre sens" in it.question }
        assertTrue(turned.isNotEmpty())
        val ranks = listOf("premier", "deuxième", "troisième", "quatrième", "cinquième", "sixième")
        for (ex in turned) {
            val fromTheEnd = (ex.stage as Face.Queue).wordIds.reversed().indexOf((ex.cards[ex.right] as Face.Photo).wordId)
            assertTrue(ex.question, ex.question.endsWith("Qui est le ${ranks[fromTheEnd]} ?"))
        }
        val before = queues(SchoolLevel.CP).filter { "sont devant" in it.question }
        assertTrue(before.isNotEmpty())
        for (ex in before) assertTrue("${ex.question} ${ex.answer}", ranks[ex.number()] in ex.answer && ex.cards.map { (it as Face.Digit).value }.all { it >= 0 })
    }

    /** « Assemblages de cinq formes au plus » en moyenne section, « de huit » en grande section. */
    @Test
    fun assembliesGrowWithTheClass() {
        fun most(level: SchoolLevel) = Model.of(level).maxOf { it.pieces }
        assertEquals(listOf(4, 5, 7, 7), SchoolLevel.entries.map(::most))
    }

    /** Au CP, on écrit les nombres en lettres jusqu'à cinquante, et on les lit jusqu'à cent. */
    @Test
    fun numberWordsAreWrittenToFiftyAndReadToAHundred() {
        val (reading, writing) = picks(Skill.NUMBER_WORDS, SchoolLevel.CP).partition { it.stage is Face.Written }
        fun most(games: List<Exercise.PickCard>) = games.maxOf { ex -> ((ex.stage as? Face.Digit) ?: ex.cards[ex.right] as Face.Digit).value }
        assertTrue("écrire jusqu'à ${most(writing)}", most(writing) in 40..50)
        assertTrue("lire jusqu'à ${most(reading)}", most(reading) in 80..100)
    }

    /** « Les symboles +, − et = » et les schémas en barres sont du CP ; le billet de cinquante euros aussi. Avant, on voit toujours les objets de l'histoire. */
    @Test
    fun signsAndBarsWaitForCp() {
        for (level in SchoolLevel.entries - SchoolLevel.CP) for (skill in level.skills) for (ex in picks(skill, level)) {
            val seen = ex.faces
            assertTrue("$level $ex", seen.none { it is Face.Bars || (it is Face.Euros && 50 in it.values) })
            assertTrue("$level $ex", seen.none { it is Face.Written && it.text in listOf("+", "−", "=") || it is Face.LetterStrip && it.letters.any { mark -> mark in listOf("+", "−", "=") } })
        }
    }

    /** Un problème de CP : on voit les objets, puis des barres, puis l'histoire seule. À la première erreur, les objets reviennent. */
    @Test
    fun barsReplaceTheObjectsAndGiveThemBackAfterAMistake() {
        for (ex in picks(Skill.PROBLEM, SchoolLevel.CP)) {
            val objects = ex.stageAfter(mistakes = 1, isSettled = false)
            assertTrue("$ex", objects is Face.Group || objects is Face.Shares || objects is Face.Mix)
            assertTrue("$ex", ex.stage === objects || ex.stage is Face.Bars || ex.stage is Face.Photo)
            assertEquals("$ex", ex.stage, ex.stageAfter(mistakes = 0, isSettled = false))
        }
        val bars = picks(Skill.PROBLEM, SchoolLevel.CP).mapNotNull { it.stage as? Face.Bars }
        assertTrue(bars.isNotEmpty())
        for (face in bars) {
            // « Combien d'assiettes » : ce que l'on cherche est le nombre de barres, pas une longueur.
            assertEquals("Un seul nombre se cherche : $face", 1, face.rows.flatten().count { it.shown == "?" || it.shown == "…" })
            for (bar in face.rows.flatten()) assertTrue("$face", bar.length > 0 && (bar.shown.toIntOrNull() ?: bar.length) == bar.length)
        }
    }

    // ---- Le monde ----

    /** Une plante à fleur ou un arbre, jamais un mélange des deux ; la racine dès la petite section. */
    @Test
    fun aPlantIsAFlowerOrATree() {
        for (level in SchoolLevel.entries) {
            val games = picks(Skill.PLANTS, level).map { ex -> ex.cards.filterIsInstance<Face.Plant>().map { it.part } }.filter { it.isNotEmpty() }
            for (parts in games) assertEquals("$level : $parts", 1, parts.map(PlantPart::ofTree).distinct().size)
            assertTrue("$level", games.any { PlantPart.ROOT in it } && games.any { PlantPart.TRUNK in it })
        }
    }

    /** L'EMC du CP : le drapeau et la Marseillaise ; ni Marianne, ni vote, ni devise. */
    @Test
    fun franceIsItsFlagAndItsSong() {
        val france = QUIZZES.filter { it.skill == Skill.FRANCE }
        assertTrue(france.any { it.noise == Noise.MARSEILLAISE } && france.any { it.right is Face.Flag })
        for (word in listOf("Marianne", "vote", "Tour Eiffel", "tour Eiffel", "devise")) assertFalse(word, QUIZZES.any { word in it.question || word in it.answer })
    }

    /** Une histoire de durée se compare en grande section ; en moyenne section, on dit seulement « long » ou « court ». */
    @Test
    fun durationsAreComparedFromGrandeSection() {
        val moyenne = QUIZZES.filter { it.skill == Skill.DURATION && it.from == SchoolLevel.MOYENNE }
        assertTrue(moyenne.count { "est-ce que c'est long ou court" in it.question } >= 3)
        assertTrue(moyenne.none { "plus longtemps" in it.question || "le plus long" in it.question })
    }
}

package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.HEARD_IN
import com.ivanherboch.klemo.content.MONTHS
import com.ivanherboch.klemo.content.ORDERED
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.QUIZZES
import com.ivanherboch.klemo.content.READ
import com.ivanherboch.klemo.content.SOUND_PLACES
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SPELLED
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.numberWord
import com.ivanherboch.klemo.content.skills
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Les leçons ajoutées pour couvrir le programme point par point : questions à images, phrases, et nombres du CP. Chacune n'a qu'une bonne réponse, et elle est vraie. */
class LeconsDuProgrammeTest {
    private fun picks(skill: Skill, level: SchoolLevel, seeds: Int = 60): List<Exercise.PickCard> = Difficulty.entries.flatMap { difficulty ->
        (0 until seeds).flatMap {
            StepGenerator.buildSession(1, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(it), level = level, firstName = "Lina", skills = allSkillsAt(difficulty), programme = setOf(skill))
        }
    }.filterIsInstance<Exercise.PickCard>().also { assertTrue("$level, $skill : aucun jeu", it.size > 40) }

    private fun Exercise.PickCard.number() = (cards[right] as Face.Digit).value

    // ---- Les questions à images ----

    @Test
    fun everyQuizHasOneRightCardWithItsPicture() {
        for (quiz in QUIZZES) {
            val where = "${quiz.skill} : ${quiz.question}"
            assertTrue("$where : il faut un piège, et aucune carte en double", quiz.wrong.isNotEmpty() && (quiz.wrong + quiz.right).distinct().size == quiz.wrong.size + 1)
            assertTrue(where, quiz.question.endsWith("?") && quiz.answer.last() in ".!" && quiz.answer.first().let { it.isUpperCase() || it == '«' })
            assertTrue("$where : ${quiz.names}", quiz.names.isEmpty() || quiz.names.size == quiz.wrong.size + 1 && quiz.names.all { it.isNotBlank() })
            assertTrue("$where : posée avant sa leçon", quiz.from in quiz.skill.from..quiz.skill.until)
            for (face in quiz.wrong + quiz.right + listOfNotNull(quiz.stage)) for (id in photos(face)) assertTrue("$where : pas de photo de $id", WordCatalog.byId[id]?.pictureKey in PICTURE_RES)
            assertNotEquals("$where : l'image du haut donne la réponse", quiz.stage, quiz.right)
            val alsoRight = QUIZZES.filter { it.question == quiz.question && it.stage == quiz.stage }.map { it.right }
            assertTrue("$where : une autre bonne réponse parmi les pièges", quiz.wrong.none { it in alsoRight })
        }
        assertEquals("Deux fois la même question", QUIZZES.size, QUIZZES.distinctBy { listOf(it.question, it.stage, it.right) }.size)
    }

    private fun photos(face: Face): List<String> = when (face) {
        is Face.Photo -> listOf(face.wordId)
        is Face.Crowd -> face.wordIds
        is Face.Framed -> photos(face.image)
        else -> emptyList()
    }

    /** « Aucune ne revient tant qu'il en reste » : encore faut-il qu'il y en ait assez, dès la première classe où la leçon arrive. */
    @Test
    fun aLessonNeverAsksTheSameThingAgainAndAgain() {
        for (level in SchoolLevel.entries) for ((skill, quizzes) in QUIZZES.groupBy { it.skill }) {
            if (skill !in level.skills) continue
            // Ces trois-là ont surtout d'autres jeux : des images à remettre dans l'ordre, ou le matin, le midi et le soir à reconnaître.
            val enough = if (skill in setOf(Skill.LIFE_CYCLE, Skill.MAKING, Skill.DAY_MOMENTS)) 2 else 3
            assertTrue("$level, $skill : ${quizzes.count { it.from <= level }} questions", quizzes.count { it.from <= level } >= enough)
        }
    }

    // ---- Les sons, les lettres et les phrases ----

    @Test
    fun soundsAreWhereLeoSaysTheyAre() {
        for ((word, sound, at) in SOUND_PLACES) {
            val syllables = OralWords.syllables(word)
            assertTrue("$word, $sound", at in syllables.indices && syllables.size >= 2)
            val soundId = Progression.graphemes.first { it.spoken == sound || it.display == sound }.soundId
            assertTrue("$word : on n'y entend pas « $sound »", soundId in StepContent.wordSoundIds(word))
            assertEquals("$word : « $sound » s'y entend deux fois", 1, WordCatalog.byId.getValue(word).graphemes.count { StepContent.soundIdOf(it) == soundId })
        }
        for (gid in HEARD_IN.keys.filter { Progression.graphemeById.getValue(it).isConsonant }) {
            val model = StepContent.wordsStartingLike(gid).first()
            assertTrue("$model sert de repère : il ne peut pas être la réponse", model !in HEARD_IN.getValue(gid) && WordCatalog.byId.getValue(model).pictureKey in PICTURE_RES)
        }
    }

    @Test
    fun sentencesCanBeReadAndPutBackInOrder() {
        for (sentence in READ + ORDERED) {
            assertTrue(sentence.text, sentence.text.first().isUpperCase() && sentence.text.endsWith(".") && sentence.words.size in 3..6 && sentence.step in 1..Progression.LAST_STEP)
        }
        for (sentence in ORDERED) assertEquals("${sentence.text} : deux mots pareils ne se rangent pas", sentence.words.size, sentence.words.distinct().size)
        for (sentence in READ) {
            assertEquals(sentence.text, 2, (sentence.wrong - sentence.right).distinct().size)
            for (face in sentence.wrong + sentence.right) for (id in photos(face)) assertTrue("${sentence.text} : $id", WordCatalog.byId[id]?.pictureKey in PICTURE_RES)
        }
        assertTrue("De quoi lire dès le début du CP", READ.count { it.step <= 3 } >= 3 && ORDERED.count { it.step <= 3 } >= 3)
        for (id in SPELLED) assertEquals("$id s'écrit sans accent", id, WordCatalog.byId.getValue(id).written)
    }

    // ---- Les nombres ----

    /** Chaque réponse est refaite ici à partir de ce que l'image montre. */
    @Test
    fun sumsAndMeasuresAreRight() {
        val cp = SchoolLevel.CP
        for (ex in picks(Skill.TENS, cp)) {
            val bars = (ex.stage ?: ex.cards[ex.right]) as Face.Tens
            val count = bars.tens * 10 + bars.units
            assertTrue("$ex", count in 10..99 && numberWord(count) in ex.answer && (ex.stage == null || ex.number() == count))
        }
        for (ex in picks(Skill.NUMBER_WORDS, cp)) {
            val (digits, words) = if (ex.stage is Face.Digit) ex.stage as Face.Digit to ex.cards[ex.right] as Face.Written else ex.cards[ex.right] as Face.Digit to ex.stage as Face.Written
            assertEquals("$ex", numberWord(digits.value), words.text)
        }
        for (ex in picks(Skill.TABLES, cp)) {
            val (first, sign, second, _, total) = (ex.stage as Face.LetterStrip).let { strip -> strip.letters.mapIndexed { i, text -> if (i == strip.missing) "${ex.number()}" else text } }
            assertEquals("$ex", total.toInt(), if (sign == "+") first.toInt() + second.toInt() else first.toInt() - second.toInt())
            assertTrue("$ex", total.toInt() in 1..20)
        }
        for (ex in picks(Skill.MONEY, cp)) {
            val euros = (ex.stage as? Face.Euros ?: ex.cards[ex.right] as Face.Euros).values
            assertTrue("$ex", euros.sum().let { numberWord(it) in ex.answer && (ex.stage !is Face.Euros || it == ex.number()) } && euros.all { it in listOf(1, 2, 5, 10, 20) } && euros.size <= 6)
        }
        for (ex in picks(Skill.MEASURE, cp)) (ex.stage as? Face.Ruler)?.let { assertEquals("$ex", it.centimetres, ex.number()) }
        for (ex in picks(Skill.DATA, cp)) {
            val chart = ex.stage as Face.Chart
            assertEquals("$ex", chart.counts.size, chart.counts.distinct().size)
            when (val right = ex.cards[ex.right]) {
                is Face.Digit -> assertTrue("$ex", right.value in chart.counts)
                else -> assertEquals("$ex", if ("le plus" in ex.question) chart.counts.max() else chart.counts.min(), chart.counts[chart.things.indexOfFirst { it.wordId == (right as Face.Photo).wordId }])
            }
        }
        for (ex in picks(Skill.CLOCK, cp)) assertTrue("$ex", ((ex.stage ?: ex.cards[ex.right]) as Face.Clock).hour.let { hour -> ex.stage == null || ex.number() == hour })
    }

    @Test
    fun problemsGroupsAndDoublesAreRight() {
        for (level in SchoolLevel.entries) {
            for (ex in picks(Skill.PROBLEM, level)) {
                val right = ex.cards[ex.right].let { (it as? Face.Digit)?.value ?: (it as Face.Group).count }
                val stage = ex.stage
                val expected = when {
                    stage is Face.Group -> stage.count + stage.added - stage.removed
                    "en plus" in ex.question -> (stage as Face.Shares).plates.let { it[0] - it[1] }
                    else -> (stage as Face.Shares).plates.sum()
                }
                assertEquals("$ex", expected, right)
            }
            if (Skill.GROUPS in level.skills) for (ex in picks(Skill.GROUPS, level)) {
                val plates = (ex.stage ?: ex.cards[ex.right]) as Face.Shares
                assertEquals("Des paquets tous pareils : $ex", 1, plates.plates.distinct().size)
                if (ex.stage != null) assertEquals("$ex", plates.plates.sum(), ex.cards[ex.right].let { (it as? Face.Digit)?.value ?: (it as Face.Group).count })
            }
            if (Skill.DOUBLES in level.skills) for (ex in picks(Skill.DOUBLES, level)) {
                val right = ex.number()
                if ("moitié" in ex.question) assertTrue("$ex", "moitié de ${numberWord(right * 2)} " in ex.question)
                else assertTrue("$ex", right % 2 == 0 && ex.question.startsWith(numberWord(right / 2).replaceFirstChar { it.uppercase() }) && right <= if (level == SchoolLevel.CP) 20 else 10)
            }
            if (Skill.COMPARE_NUMBERS in level.skills) for (ex in picks(Skill.COMPARE_NUMBERS, level)) {
                val strip = ex.stage as? Face.LetterStrip
                if (strip != null) {
                    val (a, b) = strip.letters[0].toInt() to strip.letters[2].toInt()
                    assertEquals("$ex", if (a < b) "<" else if (a > b) ">" else "=", (ex.cards[ex.right] as Face.Written).text)
                } else {
                    val values = ex.cards.map { (it as Face.Digit).value }
                    assertEquals("$ex", if ("grand" in ex.question) values.max() else values.min(), ex.number())
                }
            }
        }
    }

    /** Le calendrier : hier et demain dès la moyenne section, les mois en grande section, avant-hier et après-demain au CP. */
    @Test
    fun daysFollowOneAnother() {
        val days = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")
        val away = mapOf("avant-hier" to -2, "hier" to -1, "après-demain" to 2, "demain" to 1)
        for (level in listOf(SchoolLevel.MOYENNE, SchoolLevel.GRANDE, SchoolLevel.CP)) {
            val asked = picks(Skill.CALENDAR, level)
            for (ex in asked) {
                val right = (ex.cards[ex.right] as Face.DatePage).text
                val today = (ex.stage as? Face.DatePage)?.text
                if (today == null) assertTrue("$ex", right in MONTHS && level >= SchoolLevel.GRANDE)
                else assertEquals("$ex", days[(days.indexOf(today) + away.entries.first { " ${it.key} ?" in ex.question }.value).mod(7)], right)
                assertTrue("Léo lit chaque page, l'enfant n'a pas à lire : $ex", ex.names.size == ex.cards.size)
            }
            assertEquals("$level", level == SchoolLevel.CP, asked.any { "avant-hier" in it.question })
        }
    }
}

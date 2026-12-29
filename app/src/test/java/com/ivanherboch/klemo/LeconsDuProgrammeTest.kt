package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.HEARD
import com.ivanherboch.klemo.content.HEARD_IN
import com.ivanherboch.klemo.content.MOMENTS
import com.ivanherboch.klemo.content.MONTHS
import com.ivanherboch.klemo.content.ORDERED
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.QUIZZES
import com.ivanherboch.klemo.content.READ
import com.ivanherboch.klemo.content.SOUND_PLACES
import com.ivanherboch.klemo.content.SPELLED
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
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
    }.filterIsInstance<Exercise.PickCard>().filter { it.practises == skill }.also { assertTrue("$level, $skill : aucun jeu", it.size > 40) }

    private fun Exercise.PickCard.number() = (cards[right] as Face.Digit).value

    // ---- Les questions à images ----

    @Test
    fun everyQuizHasOneRightCardWithItsPicture() {
        for (quiz in QUIZZES + MOMENTS) {
            val where = "${quiz.skill} : ${quiz.question}"
            assertTrue(quiz.wrong.isNotEmpty() && (quiz.wrong + quiz.right).distinct().size == quiz.wrong.size + 1) { "$where : il faut un piège, et aucune carte en double" }
            assertTrue(where, quiz.question.endsWith("?") && quiz.answer.last() in ".!" && quiz.answer.first().let { it.isUpperCase() || it == '«' })
            assertTrue(quiz.names.isEmpty() || quiz.names.size == quiz.wrong.size + 1 && quiz.names.all { it.isNotBlank() }) { "$where : ${quiz.names}" }
            assertTrue(quiz.from in quiz.skill.from..quiz.skill.until) { "$where : posée avant sa leçon" }
            for (face in quiz.wrong + quiz.right + listOfNotNull(quiz.stage)) for (id in photos(face)) assertTrue(WordCatalog.byId[id]?.pictureKey in PICTURE_RES) { "$where : pas de photo de $id" }
            assertNotEquals("$where : l'image du haut donne la réponse", quiz.stage, quiz.right)
            val alsoRight = QUIZZES.filter { it.question == quiz.question && it.stage == quiz.stage && it.noise == quiz.noise }.map { it.right }
            assertTrue(quiz.wrong.none { it in alsoRight }) { "$where : une autre bonne réponse parmi les pièges" }
        }
        assertEquals("Deux fois la même question", QUIZZES.size, QUIZZES.distinctBy { listOf(it.question, it.stage, it.right, it.noise) }.size)
    }

    private fun photos(face: Face): List<String> = when (face) {
        is Face.Photo -> listOf(face.wordId)
        is Face.Crowd -> face.wordIds
        is Face.Framed -> photos(face.image)
        else -> emptyList()
    }

    // ---- Les sons, les lettres et les phrases ----

    @Test
    fun soundsAreWhereLeoSaysTheyAre() {
        for ((word, sound, at) in SOUND_PLACES) {
            val syllables = OralWords.syllables(word)
            assertTrue("$word, $sound", at in syllables.indices && syllables.size >= 2)
            // Une consonne se cherche comme au début d'un mot-repère, qui a sa photo et n'est pas la réponse.
            val model = WordCatalog.byId[sound]
            val soundId = if (model == null) Progression.graphemes.first { it.spoken == sound || it.display == sound }.soundId else StepContent.wordInitialSoundId(sound)!!
            assertTrue("$sound, repère de $word", model == null || model.pictureKey in PICTURE_RES && sound != word)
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
            assertTrue(count in 10..99 && numberWord(count) in ex.answer && (ex.stage == null || ex.number() == count)) { "$ex" }
        }
        for (ex in picks(Skill.NUMBER_WORDS, cp)) {
            val (digits, words) = if (ex.stage is Face.Digit) ex.stage as Face.Digit to ex.cards[ex.right] as Face.Written else ex.cards[ex.right] as Face.Digit to ex.stage as Face.Written
            verifyEquals(numberWord(digits.value), words.text) { "$ex" }
        }
        for (ex in picks(Skill.TABLES, cp)) {
            val (first, sign, second, _, total) = (ex.stage as Face.LetterStrip).let { strip -> strip.letters.mapIndexed { i, text -> if (i == strip.missing) "${ex.number()}" else text } }
            verifyEquals(total.toInt(), if (sign == "+") first.toInt() + second.toInt() else first.toInt() - second.toInt()) { "$ex" }
            assertTrue(total.toInt() in 1..100) { "$ex" }
        }
        for (ex in picks(Skill.MONEY, cp)) {
            val euros = (ex.stage as? Face.Euros ?: ex.cards[ex.right] as Face.Euros).values
            if ("me rend" in ex.question) {
                val price = euros.sum() - ex.number()
                assertTrue(price >= 1 && euros.size == 1 && (if (price == 1) "coûte un euro." else "coûte ${numberWord(price)} euros.") in ex.question && "billet de ${numberWord(euros.sum())} euros" in ex.question) { "$ex" }
                continue
            }
            assertTrue(euros.sum().let { numberWord(it) in ex.answer && (ex.stage !is Face.Euros || it == ex.number()) } && euros.all { it in listOf(1, 2, 5, 10, 20, 50) } && euros.size <= 6) { "$ex" }
        }
        for (ex in picks(Skill.MEASURE, cp)) (ex.stage as? Face.Ruler)?.let { verifyEquals(it.centimetres, ex.number()) { "$ex" } }
        for (ex in picks(Skill.DATA, cp)) {
            (ex.stage as? Face.Table)?.let { table ->
                verifyEquals(Face.Figure(table.forms[table.row], table.hues[table.column]), ex.cards[ex.right]) { "$ex" }
                assertTrue(table.forms.distinct().size == table.forms.size && table.hues.distinct().size == table.hues.size) { "$ex" }
            }
            val chart = ex.stage as? Face.Chart ?: continue
            verifyEquals(chart.counts.size, chart.counts.distinct().size) { "$ex" }
            when (val right = ex.cards[ex.right]) {
                is Face.Digit -> assertTrue(right.value in chart.counts) { "$ex" }
                else -> verifyEquals(if ("le plus" in ex.question) chart.counts.max() else chart.counts.min(), chart.counts[chart.things.indexOfFirst { it.wordId == (right as Face.Photo).wordId }]) { "$ex" }
            }
        }
        for (ex in picks(Skill.CLOCK, cp)) assertTrue(((ex.stage ?: ex.cards[ex.right]) as Face.Clock).hour.let { hour -> ex.stage == null || ex.number() == hour }) { "$ex" }
    }

    @Test
    fun problemsGroupsAndDoublesAreRight() {
        for (level in SchoolLevel.entries) {
            for (ex in picks(Skill.PROBLEM, level)) {
                val right = ex.cards[ex.right].let { (it as? Face.Digit)?.value ?: (it as Face.Group).count }
                // Au CP, des barres remplacent parfois les objets : ils reviennent après une erreur.
                val stage = ex.stageAfter(mistakes = 1, isSettled = false)
                val expected = when {
                    stage is Face.Mix -> stage.things.map { it.second }.let { (one, other) -> if ("en tout" in ex.question) one + other else other }
                    "Combien d'assiettes" in ex.question -> (stage as Face.Shares).plates.size
                    // Ce qui a changé entre le matin et le soir : ce qui attend à part, ou ce qui s'efface.
                    "Ce matin" in ex.question -> (stage as Face.Group).run { maxOf(added, removed) }
                    // Une collection et l'écart avec l'autre : voir AuditDesProgrammesTest.
                    "de plus que Lina" in ex.question -> continue
                    stage is Face.Group -> stage.count + stage.added - stage.removed
                    "en plus" in ex.question -> (stage as Face.Shares).plates.let { it[0] - it[1] }
                    else -> (stage as Face.Shares).plates.sum()
                }
                verifyEquals(expected, right) { "$ex" }
            }
            if (Skill.GROUPS in level.skills) for (ex in picks(Skill.GROUPS, level)) {
                val plates = (ex.stage ?: ex.cards[ex.right]) as Face.Shares
                verifyEquals(1, plates.plates.distinct().size) { "Des paquets tous pareils : $ex" }
                if (ex.stage != null) verifyEquals(plates.plates.sum(), ex.cards[ex.right].let { (it as? Face.Digit)?.value ?: (it as Face.Group).count }) { "$ex" }
            }
            if (Skill.DOUBLES in level.skills) for (ex in picks(Skill.DOUBLES, level)) {
                val right = ex.number()
                if ("moitié" in ex.question) assertTrue("moitié de ${numberWord(right * 2)} " in ex.question) { "$ex" }
                else assertTrue(right % 2 == 0 && ex.question.startsWith(numberWord(right / 2).replaceFirstChar { it.uppercase() }) && right <= if (level == SchoolLevel.CP) 20 else 10) { "$ex" }
            }
            if (Skill.COMPARE_NUMBERS in level.skills) for (ex in picks(Skill.COMPARE_NUMBERS, level)) {
                val strip = ex.stage as? Face.LetterStrip
                val rows = ex.cards.mapNotNull { (it as? Face.NumberStrip)?.values }
                if (rows.isNotEmpty()) {
                    val rising = "au plus grand" in ex.question
                    assertTrue(level == SchoolLevel.CP && rows.indices.all { i -> (rows[i] == if (rising) rows[i].sorted() else rows[i].sortedDescending()) == (i == ex.right) }) { "$ex" }
                } else if ("dizaines" in ex.question) {
                    val (below, above) = (ex.cards[ex.right] as Face.Written).text.split(" et ")
                    val number = (ex.stage as Face.LetterStrip).letters[2].toInt()
                    assertTrue(level == SchoolLevel.CP && number in below.toInt() + 1..<above.toInt() && above.toInt() == below.toInt() + 10) { "$ex" }
                } else if (strip != null) {
                    val (a, b) = strip.letters[0].toInt() to strip.letters[2].toInt()
                    verifyEquals(if (a < b) "<" else if (a > b) ">" else "=", (ex.cards[ex.right] as Face.Written).text) { "$ex" }
                } else {
                    val values = ex.cards.map { (it as Face.Digit).value }
                    verifyEquals(if ("grand" in ex.question) values.max() else values.min(), ex.number()) { "$ex" }
                }
            }
        }
    }

    /** Deux colliers faits pareil avec d'autres couleurs ; le collier qui recommence toujours pareil, parmi d'autres qui se trompent, attend aussi la grande section. */
    @Test
    fun necklacesOfTheSameKindAreFoundWhateverTheirColours() {
        fun rule(face: Face) = (face as Face.Necklace).beads.let { beads -> beads.joinToString("") { if (it == beads[0]) "A" else "B" } }
        for (level in SchoolLevel.entries) {
            val asked = picks(Skill.PATTERN, level)
            val twins = asked.filter { it.stage != null && it.cards.first() is Face.Necklace }
            for (ex in twins) {
                assertTrue(ex.cards.indices.all { (rule(ex.cards[it]) == rule(ex.stage!!)) == (it == ex.right) }) { "$ex" }
                assertTrue(ex.cards.all { card -> (card as Face.Necklace).beads.none { it in (ex.stage as Face.Necklace).beads } }) { "Aucune couleur du modèle : $ex" }
            }
            assertEquals("$level", level >= SchoolLevel.GRANDE, twins.isNotEmpty())
            val steady = asked.filter { it.stage == null && it.cards.first() is Face.Necklace }
            for (ex in steady) assertTrue(ex.cards.indices.all { (rule(ex.cards[it]) == "ABABAB") == (it == ex.right) }) { "$ex" }
            assertEquals("$level", level >= SchoolLevel.GRANDE, steady.isNotEmpty())
        }
    }

    /** « Qui n'est pas… », « qu'est-ce qu'on ne peut plus… » : avant la grande section, un enfant répond à la question sans la négation. Et il n'en retient pas une trop longue. */
    @Test
    fun questionsAreShortAndNeverNegativeBeforeTheLastYear() {
        val asked = QUIZZES.filter { it.from < SchoolLevel.GRANDE }.map { it.question } + MOMENTS.filter { it.from < SchoolLevel.GRANDE }.map { it.question } +
            listOf(SchoolLevel.PETITE, SchoolLevel.MOYENNE).flatMap { picks(Skill.CATEGORY, it) }.map { it.question }
        assertEquals(emptyList<String>(), asked.filter { Regex("(^| )(ne|n'\\p{L}+) ").containsMatchIn(it.replace("n'est-ce", "")) })
        assertEquals(emptyList<String>(), asked.filter { it.split(' ').size > 18 })
    }

    /** « Identifier un mot donné à l'oral dans une phrase » : le mot est dans la phrase, et aucune autre carte ne l'est. */
    @Test
    fun theWordIsReallyInTheSentence() {
        for ((sentence, word) in HEARD) assertTrue(sentence, " ${WordCatalog.byId.getValue(word).spoken}" in sentence && WordCatalog.byId.getValue(word).pictureKey in PICTURE_RES)
        for (level in SchoolLevel.entries) {
            val asked = picks(Skill.VOCABULARY, level).filter { "ai parlé" in it.question }
            assertTrue("$level", asked.isNotEmpty())
            for (ex in asked) verifyEquals(listOf(ex.right), ex.cards.indices.filter { " ${WordCatalog.byId.getValue((ex.cards[it] as Face.Photo).wordId).spoken}" in ex.question }) { "$ex" }
        }
    }

    /** Une lettre muette s'entend vraiment dans l'autre mot, et chaque mot d'une phrase est compté une fois. */
    @Test
    fun silentLettersAndWordCountsAreRight() {
        val silent = QUIZZES.filter { "n'entend pas" in it.question }
        assertEquals(5, silent.size)
        for (quiz in silent) {
            val letter = (quiz.right as Face.Letter).letter
            val word = (quiz.stage as Face.LetterStrip).letters.joinToString("")
            val relative = quiz.question.substringAfter("Écoute ").substringBefore(".")
            assertTrue(quiz.question, word.endsWith(letter) && relative.startsWith(word.dropLast(1) + letter))
        }
        for (quiz in QUIZZES.filter { "Combien de mots" in it.question }) {
            assertEquals(quiz.question, quiz.question.substringAfter(": ").substringBefore(".").split(" ").size, (quiz.right as Face.Group).count)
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
                val month = ex.stage as? Face.MonthGrid
                // Le premier du mois est un lundi quand [first] vaut zéro : de sept en sept, c'est toujours le même jour.
                if (month != null) verifyEquals(days[(month.first + month.marked - 1) % 7], right) { "$ex" }.also { assertTrue(level == SchoolLevel.CP && month.month in ex.question) { "$ex" } }
                else if (today == null) assertTrue(right in MONTHS && level >= SchoolLevel.GRANDE) { "$ex" }
                else verifyEquals(days[(days.indexOf(today) + away.entries.first { " ${it.key} ?" in ex.question }.value).mod(7)], right) { "$ex" }
                assertTrue(ex.names.size == ex.cards.size) { "Léo lit chaque page, l'enfant n'a pas à lire : $ex" }
            }
            assertEquals("$level", level == SchoolLevel.CP, asked.any { "avant-hier" in it.question })
        }
    }
}

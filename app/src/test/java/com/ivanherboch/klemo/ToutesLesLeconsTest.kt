package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.*
import com.ivanherboch.klemo.feature.exercise.*
import com.ivanherboch.klemo.voice.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Chaque leçon que les parents peuvent choisir, dans chaque classe, à chaque étape de lecture et aux trois difficultés. Ses séances se composent une seule fois ([seen]),
 * et toutes les règles s'y vérifient ensemble : une règle de plus ne coûte presque rien, une séance de plus profite à toutes. Un test qui parcourait les mêmes séances
 * de son côté doit devenir une règle ici.
 */
class ToutesLesLeconsTest {
    private enum class Rule { RECORDED, LESSON_FIRST, NOTHING_TWICE, ONE_ANSWER, PICTURES, TWO_CARDS, NO_SIGNS }

    /** Ce que le parcours a trouvé : par règle, ce qui l'enfreint ; et ce qui ne se juge qu'à la fin. */
    private class Seen {
        val broken = Rule.entries.associateWith { ConcurrentHashMap.newKeySet<String>() }
        val texts: MutableSet<String> = ConcurrentHashMap.newKeySet()
        val asked = ConcurrentHashMap<Pair<SchoolLevel, Skill>, Set<Any>>()

        inline fun check(rule: Rule, ok: Boolean, message: () -> String) {
            if (!ok) broken.getValue(rule) += message()
        }
    }

    private fun assertHolds(rule: Rule) {
        val broken = seen.broken.getValue(rule)
        assertTrue("${broken.size} fois, par exemple :\n${broken.sorted().take(8).joinToString("\n")}", broken.isEmpty())
    }

    /** Une seule phrase qui manque, et l'enfant entendrait une autre voix, ou rien. */
    @Test
    fun leoHasARecordingForEverythingHeMaySay() = assertHolds(Rule.RECORDED)

    /** On apprend, puis on joue deux fois au moins ; un geste n'est jamais jugé. */
    @Test
    fun everyLessonIsTaughtThenPlayed() = assertHolds(Rule.LESSON_FIRST)

    /** Une comptine se redit une fois ; tout le reste ne se demande qu'une fois par séance. */
    @Test
    fun aSessionNeverAsksTheSameThingTwice() = assertHolds(Rule.NOTHING_TWICE)

    /** Une seule bonne carte parmi des cartes différentes, une question et une réponse bien ponctuées ; deux cartes seulement quand le jeu est au plus facile. */
    @Test
    fun everyQuestionHasOneRightAnswer() = assertHolds(Rule.ONE_ANSWER)

    @Test
    fun everyPictureExists() = assertHolds(Rule.PICTURES)

    /** « Plus que », « le plus lourd », « à gauche » : on compare toujours deux choses. Partout ailleurs, dès la moyenne section, deux cartes laisseraient le hasard répondre. */
    @Test
    fun twoCardsOnlyWhenThereAreTwoAnswers() = assertHolds(Rule.TWO_CARDS)

    /** « Les symboles +, − et = » et les schémas en barres sont du CP ; le billet de cinquante euros aussi. Avant, on voit toujours les objets de l'histoire. */
    @Test
    fun signsAndBarsWaitForCp() = assertHolds(Rule.NO_SIGNS)

    /** Une leçon jugée revient jusqu'à quarante fois par mois : quel que soit son jeu, elle a au moins dix choses différentes à demander en petite et en moyenne section. */
    @Test
    fun everyLessonHasTenThingsToAsk() {
        for (level in listOf(SchoolLevel.PETITE, SchoolLevel.MOYENNE)) for (skill in level.skills.filter { !it.isGesture && it !in FEW }) {
            val asked = seen.asked.getValue(level to skill)
            assertTrue("$level, $skill : ${asked.size}", asked.size >= 10)
        }
    }

    /** Aucune phrase ne laisse passer un mot mal formé : « de avion », « le orange », deux espaces ou un article en double. */
    @Test
    fun sentencesAreWellFormed() {
        val broken = Regex("\\b(de|le|la|du|que) [aeiouhéèêœ](?!uit\\b|ui)\\w*|  | \\.|\\b(le le|la la|un un)\\b|l' ", RegexOption.IGNORE_CASE)
        // Un nombre se cite tel quel : « le double de un », « sur le un ».
        val allowed = Regex("la ou |(de|le|que) un[ .]|que un |un et un|haut|hanche|huit|hublot|onz|le a |du a ", RegexOption.IGNORE_CASE)
        assertTrue("${seen.texts.size} phrases", seen.texts.size > 2_000)
        assertEquals(emptyList<String>(), seen.texts.filter { broken.containsMatchIn(it.replace(allowed, "x")) })
    }

    private companion object {
        val NAMES = listOf("Lina", "Hugo", "Zoé", "Tom", "")

        /** Elles ne peuvent pas avoir dix questions : un seul prénom ; peu de lettres tant qu'on n'en connaît pas d'autres ; une piste de quelques cases. */
        val FEW = setOf(Skill.FIRST_NAME, Skill.LETTER, Skill.MOVE)

        /** Au plus facile, il n'y a partout que deux cartes ; ailleurs, seulement quand la question n'a que deux réponses. */
        val TWO_ANSWERS = setOf(
            Skill.SENTENCE, Skill.MEANINGS, Skill.LENGTH, Skill.WEIGHT, Skill.MEASURE, Skill.DURATION, Skill.DAY_MOMENTS, Skill.PLACE, Skill.TOWN, Skill.PAST, Skill.AGREEMENT, Skill.GLOBE,
            Skill.ANIMAL_LIFE, Skill.LIVING, Skill.WATER, Skill.EXPERIMENTS, Skill.ENVIRONMENT, Skill.SAFETY, Skill.RULES, Skill.FRANCE, Skill.SENSES, Skill.FOOD, Skill.TIME,
            Skill.HEAR_SOUND, Skill.LOCATE_SOUND, Skill.NUANCE, Skill.WRITINGS,
        )
        val SIGNS = listOf("+", "−", "=")

        val seen: Seen by lazy {
            Seen().also { seen -> SchoolLevel.entries.flatMap { level -> level.skills.map { level to it } }.parallelStream().forEach { (level, skill) -> seen.playAll(level, skill) } }
        }

        /** Soixante séances au moins par difficulté ; une sur quatre pour un enfant qui n'a encore rien joué. */
        private fun Seen.playAll(level: SchoolLevel, skill: Skill) = runTest {
            val told = mutableSetOf<Any>()
            val asked = mutableSetOf<Any>()
            for (round in 0 until 60 / level.maxStep) for (difficulty in Difficulty.entries) for (step in 1..level.maxStep) {
                val skills = if (round % 4 == 3 && difficulty == Difficulty.NORMAL) SkillBook() else allSkillsAt(difficulty)
                val session = StepGenerator.buildSession(
                    step, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(step + 100 * skill.ordinal + 100_000 * round),
                    level = level, firstName = NAMES[(step + skill.ordinal + round) % NAMES.size], skills = skills, programme = setOf(skill),
                )
                val where = "$level, $skill, $difficulty, étape $step"
                checkLesson(where, skill, difficulty, session)
                for (ex in session) {
                    checkGame(where, level, difficulty, ex)
                    if (told.add(ex.toSay())) ex.variants().forEach { sayAll(it, Listener(where)) }
                    if (difficulty == Difficulty.NORMAL && ex.practises == skill && ex !is Exercise.Look && ex !is Exercise.Album) asked += ex.asks
                }
            }
            this@playAll.asked[level to skill] = asked
        }

        private fun Seen.checkLesson(where: String, skill: Skill, difficulty: Difficulty, session: List<Exercise>) {
            val lesson = session.filter { it.practises == skill || skill == Skill.WRITE_SYLLABLE && it is Exercise.SyllableSlideBlend }
            val first = lesson.firstOrNull()
            check(Rule.LESSON_FIRST, skill.isGesture || first is Exercise.Look || first is Exercise.SyllableSlideBlend || first is Exercise.Album) { "$where : on apprend avant de jouer, pas $first" }
            check(Rule.LESSON_FIRST, lesson.count { it !is Exercise.Look && it !is Exercise.Album } >= 2) { "$where : moins de deux jeux" }
            check(Rule.LESSON_FIRST, skill.isGesture == lesson.none { it.skill != null }) { "$where : un geste n'est jamais jugé" }
            // Au plus facile, une leçon n'a parfois qu'une chose à demander, et elle se joue quand même deux fois.
            val most = if (difficulty == Difficulty.EASY) 2 else 1
            for (same in session.filter { it !is Exercise.Look && it !is Exercise.Album }.groupBy { it.asks }.values) {
                check(Rule.NOTHING_TWICE, same.size <= if (same.first().practises in RECITED) 2 else most) { "$where : ${same.size} fois ${same.first()}" }
            }
        }

        private fun Seen.checkGame(where: String, level: SchoolLevel, difficulty: Difficulty, ex: Exercise) {
            check(Rule.PICTURES, ex.photoWordIds.all { WordCatalog.byId[it]?.pictureKey in PICTURE_RES }) { "$where : $ex" }
            // Sur Léo, tout se touche : ce n'est pas un choix entre des cartes.
            if (ex !is Exercise.TouchLeo) ex.answers?.let { (right, choices) ->
                check(Rule.ONE_ANSWER, right in choices && choices.size in 2..3 && choices.distinct().size == choices.size) { "$where : $ex" }
                check(Rule.ONE_ANSWER, difficulty != Difficulty.EASY || choices.size == 2) { "$where, trop de cartes : $ex" }
            }
            if (ex is Exercise.Look) {
                check(Rule.ONE_ANSWER, ex.cards.size in 1..4 && ex.names.size == ex.cards.size && ex.names.all { it.isNotBlank() } && ex.moral.last() in ".!") { "$where : $ex" }
            }
            if (ex is Exercise.PickCard) {
                check(Rule.ONE_ANSWER, ex.cards.map { if (ex.skill == Skill.DATA) it else meaning(it) }.distinct().size == ex.cards.size) { "$where, deux cartes pareilles : $ex" }
                check(Rule.ONE_ANSWER, ex.question.endsWith("?") && ex.answer.last() in ".!" && (ex.names.isEmpty() || ex.names.size == ex.cards.size)) { "$where : $ex" }
                if (difficulty == Difficulty.NORMAL) {
                    val two = level == SchoolLevel.PETITE || ex.skill == Skill.COMPARE || ex.skill == Skill.LEFT_RIGHT
                    check(Rule.TWO_CARDS, if (two) ex.cards.size == 2 else ex.cards.size == 3 || ex.isTwoSided && ex.skill in TWO_ANSWERS) { "$where : $ex" }
                }
            }
            if (level != SchoolLevel.CP) for (face in ex.faces) {
                check(Rule.NO_SIGNS, face !is Face.Bars && !(face is Face.Euros && 50 in face.values)) { "$where : $ex" }
                check(Rule.NO_SIGNS, !(face is Face.Written && face.text in SIGNS) && !(face is Face.LetterStrip && face.letters.any { it in SIGNS })) { "$where : $ex" }
            }
        }

        /** Deux jeux qui font dire la même chose à Léo n'ont pas besoin d'être écoutés tous les deux : l'ordre des cartes n'y change rien. */
        private fun Exercise.toSay(): Any =
            if (this is Exercise.PickCard) listOf(question, answer, cards[right], cards.zip(names.ifEmpty { cards }).toSet(), stage, reference, noise) else withId("")

        /** Le même jeu selon les progrès de l'enfant : mot lu par Léo ou non, modèle montré ou non. */
        private fun Exercise.variants(): List<Exercise> = when (this) {
            is Exercise.WordMatchPicture -> listOf(copy(readAloud = true), copy(readAloud = false))
            is Exercise.WriteSign -> listOf(copy(shown = true), copy(shown = false))
            else -> listOf(this)
        }

        /** Une voix qui ne parle pas, mais retient ce qu'elle aurait dit, et ce qui n'est pas enregistré. */
        private fun Seen.Listener(where: String): Voice = SilentVoice { text ->
            if (texts.add(text)) check(Rule.RECORDED, RecordedVoice.recordings.has(text)) { "« $text » ($where)" }
        }

        /** Tout ce que Léo peut dire dans ce jeu : consigne, rappel, encouragements, corrections. */
        private suspend fun sayAll(ex: Exercise, voice: Voice) {
            val s = SpeechSequence(voice)
            val pages = if (ex is Exercise.Album) ex.book.pages else 1
            for (page in 0 until pages) for (reminder in listOf(false, true)) s.sayPrompt(ex, reminder, {}, {}, {}, page)
            s.sayTryAgain(ex); s.sayFewerChoices(ex); s.sayAnswer(ex)
            ex.answers?.let { (right, choices) -> for (choice in choices) if (choice != right) s.sayTryAgain(ex, choice) }
            s.sayCorrect(ex) { "Bravo !" }
            when (ex) {
                is Exercise.Arrange -> {
                    for (piece in ex.pieces.indices) for (spot in 0 until ex.board.spots) {
                        s.sayMisplaced(ex, piece, spot)
                        for (n in 1..(if (ex.board.isHandedOver) ex.board.spots else ex.goal)) {
                            val placed = buildMap { put(piece, spot); var k = 0; while (size < n) { val p = 100 + k++; put(p, if (ex.board.isShared) spot else k) } }
                            runCatching { ex.said(piece, placed) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { s.say(it) }
                        }
                    }
                }
                is Exercise.WriteSign -> {
                    s.sayMissed(ex, SlateReading.Drawing, true) {}
                    s.sayMissed(ex, SlateReading.Sign(ex.sign, mirrored = true), false) {}
                }
                is Exercise.PickCard -> ex.names.forEach { s.say(it) }
                is Exercise.Recite -> ex.items.forEach { s.say(it) }
                is Exercise.SyllableDrum -> OralWords.syllables(ex.wordId).forEach { s.say(it) }
                else -> Unit
            }
            ex.targetWordId?.let { WordCatalog.byId[it] }?.let { w -> w.syllables.indices.forEach { index -> voice.say(w.spokenPiece(index)) } }
        }
    }
}

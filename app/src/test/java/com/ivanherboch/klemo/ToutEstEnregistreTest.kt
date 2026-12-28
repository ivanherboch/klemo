package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.*
import com.ivanherboch.klemo.feature.exercise.*
import com.ivanherboch.klemo.voice.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** La voix de Léo a de quoi dire chaque phrase que l'application peut composer : une seule qui manque, et l'enfant entendrait une autre voix, ou rien. */
class ToutEstEnregistreTest {
    private val missing = ConcurrentHashMap<String, String>()

    /** Une voix qui ne parle pas, mais retient ce qui n'est pas enregistré. */
    private inner class Listener(val where: String) : Voice {
        override val engineInfo = MutableStateFlow(VoiceEngineInfo())
        override val speaking = MutableStateFlow(false)
        override fun prepare() = Unit
        override fun refreshStatus() = Unit
        override fun setSpeechRate(rate: Float) = Unit
        override var breathMs = 0L
        override fun stop() = Unit
        override fun play(noise: Noise) = Unit
        override fun say(text: String) {
            if (!RecordedVoice.recordings.has(text)) missing.putIfAbsent(text, where)
        }
    }

    private fun assertNothingIsMissing() = assertEquals("Il manque ces enregistrements", emptyMap<String, String>(), missing.toMap())

    /** Tout ce que Léo peut dire dans ce jeu : consigne, rappel, encouragements, corrections. */
    private suspend fun sayAll(ex: Exercise, voice: Voice, level: SchoolLevel) {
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
            is Exercise.PickCard -> { ex.names.forEach { s.say(it) } }
            is Exercise.Recite -> ex.items.forEach { s.say(it) }
            is Exercise.SyllableDrum -> OralWords.syllables(ex.wordId).forEach { s.say(it) }
            else -> Unit
        }
        ex.targetWordId?.let { WordCatalog.byId[it] }?.let { w -> w.syllables.indices.forEach { index -> voice.say(w.spokenPiece(index)) } }
    }

    /** Le même jeu selon les progrès de l'enfant : mot lu par Léo ou non, modèle montré ou non. */
    private fun variants(ex: Exercise): List<Exercise> = when (ex) {
        is Exercise.WordMatchPicture -> listOf(ex.copy(readAloud = true), ex.copy(readAloud = false))
        is Exercise.WriteSign -> listOf(ex.copy(shown = true), ex.copy(shown = false))
        else -> listOf(ex)
    }

    @Test
    fun everyGameOfEveryClass() {
        val jobs = SchoolLevel.entries.flatMap { level -> level.skills.map { level to it } }
        jobs.parallelStream().forEach { (level, skill) ->
            runTest {
                val voice = Listener("${level.name}/${skill.name}")
                for (round in 0 until ROUNDS) for (difficulty in Difficulty.entries) for (step in 1..level.maxStep) {
                    val name = NAMES[(step + skill.ordinal) % NAMES.size]
                    StepGenerator.buildSession(step, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(step + 100 * skill.ordinal + 100_000 * round), level = level, firstName = name, skills = allSkillsAt(difficulty), programme = setOf(skill))
                        .flatMap(::variants).forEach { sayAll(it, voice, level) }
                }
            }
        }
        assertNothingIsMissing()
    }

    @Test
    fun everyLetterSyllableAndWord() {
        val voice = Listener("mots")
        VoiceCatalog.all.filter { it.noise == null }.forEach { voice.say(it.spoken) }
        AlphabetContent.letters.forEach { voice.say(it.spokenExample); voice.say(it.heard) }
        AlphabetContent.letters.filter { it.letter in AlphabetContent.heldSounds }.forEach { voice.say(it.soundAndExample) }
        for (word in WordCatalog.all) {
            voice.say(word.spokenWithArticle)
            word.syllables.indices.forEach { voice.say(word.spokenPiece(it)) }
            word.syllables.forEach { tile -> WordTileAudio.heard(word.id, tile)?.let(voice::say) }
        }
        for (sentence in READ + ORDERED) voice.say(sentence.text)
        for (sentence in READ) voice.say("Lis avec moi : ${sentence.text} Quelle image va avec ?")
        for (sentence in ORDERED) {
            voice.say("Écoute : ${sentence.text} Remets les mots dans l'ordre !")
            // Chaque mot que l'enfant touche, et le début de la phrase que Léo redit avec lui.
            val marks = sentence.text.split(" ")
            marks.indices.forEach { voice.say(marks[it].removeSuffix(".")); voice.say(Board.Line(marks, spelled = false).wrongSpot(it)) }
        }
        NAMES.filter { it.isNotEmpty() }.forEach { voice.say("Bonjour $it !") }
        assertNothingIsMissing()
    }

    /** Tout ce que l'enfant peut toucher de travers, et que Léo nomme : les tirages ci-dessus n'en voient qu'une partie. */
    @Test
    fun everythingThatCanBeTouchedByMistake() {
        val voice = Listener("touché")
        val faces = (WordCatalog.all.map { it.id } + OralWords.all).distinct().map(Face::Photo) + Sketch.entries.map(Face::Drawing) + Form.entries.map { Face.Figure(it, Hue.RED) } +
            Emotion.entries.map(Face::Mood) + Moment.entries.map(Face::Scene) + Landscape.entries.map(Face::Land) + PlantPart.entries.map(Face::Plant) + Place.entries.map(Face::BallAt) + (0..100).map { Face.Digit(it) }
        for (face in faces) Exercise.PickCard("n", Skill.VOCABULARY, "", "", listOf(face, face), right = 0).seenAt("1")?.let(voice::say)
        assertNothingIsMissing()
    }

    /** Les questions toutes faites, une à une : un tirage en laisserait passer. */
    @Test
    fun everyQuestionWrittenInAdvance() {
        val voice = Listener("question")
        for (quiz in QUIZZES + MOMENTS) for (text in listOf(quiz.question, quiz.answer) + quiz.names) voice.say(text)
        for (emotion in Emotion.entries) for (text in listOfNotNull(emotion.asked, emotion.askedToo, emotion.explained, emotion.girl)) voice.say(text)
        for (count in 1..6) for (thing in Countable.entries) voice.say("Voici ${thing.amount(count)}. Où est écrit le nombre ${numberWord(count)} ?")
        assertNothingIsMissing()
    }

    /** Ce que Léo dit entre les jeux : la fin d'une séance, la fin d'un album, la pièce qu'il place lui-même. */
    @Test
    fun everyEndOfSession() {
        val voice = Listener("fin")
        for (level in SchoolLevel.entries) for (mode in SessionMode.entries) for (last in listOf(false, true)) {
            voice.say(celebrationPhrase(ExerciseSessionState(mode, emptyList(), isLast = last), level))
        }
        for (said in listOf("Regarde, elle va là !", "Regarde la bonne réponse !")) voice.say(said)
        assertNothingIsMissing()
    }

    private companion object {
        /** Plusieurs tirages par savoir-faire : un seul laisse passer les phrases rares. */
        const val ROUNDS = 4
        val NAMES = listOf("Lina", "Hugo", "Zoé", "Tom", "")
    }
}

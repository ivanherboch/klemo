package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.*
import com.ivanherboch.klemo.feature.exercise.*
import com.ivanherboch.klemo.voice.*
import org.junit.Assert.assertEquals
import org.junit.Test

/** La voix de Léo a de quoi dire tout ce qui se dit hors des séances, ou qu'un tirage laisserait passer ; ce qu'il dit pendant les jeux est dans [ToutesLesLeconsTest]. */
class ToutEstEnregistreTest {
    private val missing = mutableSetOf<String>()
    private val voice = SilentVoice { text -> if (!RecordedVoice.recordings.has(text)) missing += text }

    private fun assertNothingIsMissing() = assertEquals("Il manque ces enregistrements", emptySet<String>(), missing)

    @Test
    fun everyLetterSyllableAndWord() {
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
        val faces = (WordCatalog.all.map { it.id } + OralWords.all).distinct().map(Face::Photo) + Sketch.entries.map(Face::Drawing) + Form.entries.map { Face.Figure(it, Hue.RED) } +
            Emotion.entries.map(Face::Mood) + Moment.entries.map(Face::Scene) + Landscape.entries.map(Face::Land) + PlantPart.entries.map(Face::Plant) + Place.entries.map(Face::BallAt) + (0..100).map { Face.Digit(it) }
        for (face in faces) Exercise.PickCard("n", Skill.VOCABULARY, "", "", listOf(face, face), right = 0).seenAt("1")?.let(voice::say)
        assertNothingIsMissing()
    }

    /** Les questions toutes faites, une à une : un tirage en laisserait passer. */
    @Test
    fun everyQuestionWrittenInAdvance() {
        for (quiz in QUIZZES + MOMENTS) for (text in listOf(quiz.question, quiz.answer) + quiz.names) voice.say(text)
        for (emotion in Emotion.entries) for (text in listOfNotNull(emotion.asked, emotion.askedToo, emotion.explained, emotion.girl)) voice.say(text)
        for (count in 1..6) for (thing in Countable.entries) voice.say("Voici ${thing.amount(count)}. Où est écrit le nombre ${numberWord(count)} ?")
        assertNothingIsMissing()
    }

    /** Ce que Léo dit entre les jeux : la fin d'une séance, la fin d'un album, la pièce qu'il place lui-même. */
    @Test
    fun everyEndOfSession() {
        for (level in SchoolLevel.entries) for (mode in SessionMode.entries) for (last in listOf(false, true)) {
            voice.say(celebrationPhrase(ExerciseSessionState(mode, emptyList(), isLast = last), level))
        }
        for (said in listOf("Regarde, elle va là !", "Regarde la bonne réponse !")) voice.say(said)
        assertNothingIsMissing()
    }

    private companion object {
        val NAMES = listOf("Lina", "Hugo", "Zoé", "Tom", "")
    }
}

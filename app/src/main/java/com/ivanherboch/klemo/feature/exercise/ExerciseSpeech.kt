package com.ivanherboch.klemo.feature.exercise

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.content.TileAudio
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordTileAudio
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.voice.SILENT_H_SPOKEN
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.speak
import com.ivanherboch.klemo.voice.toVoiceItem
import kotlinx.coroutines.delay

/** Suite de phrases et de sons dits l'un après l'autre, sans que Léo ne se coupe la parole. */
internal class SpeechSequence(private val voice: Voice) {
    private var first = true

    private suspend fun pauseBetween(ms: Long = SENTENCE_PAUSE_MS) {
        if (!first) {
            voice.awaitIdle()
            delay(ms)
        }
        first = false
    }

    suspend fun say(text: String) {
        pauseBetween()
        voice.speakInstruction(text, "s_tts_${text.hashCode()}")
    }

    suspend fun sayGrapheme(graphemeId: String) {
        if (graphemeId == Progression.SILENT_H) {
            pauseBetween()
            voice.speakInstruction(SILENT_H_SPOKEN, SILENT_H_ID)
            return
        }
        val def = Progression.graphemeById[graphemeId] ?: return
        pauseBetween()
        voice.speak(def.toVoiceItem("s_clip_$graphemeId"))
    }

    /** « La lettre… » appelle son nom, comme dans l'abécédaire : « i grec », là où [sayGrapheme] dirait le son « i ». */
    suspend fun sayLetterOrSound(graphemeId: String) {
        val letter = AlphabetContent.byLetter[graphemeId]
        if (letter == null || graphemeId == Progression.SILENT_H) return sayGrapheme(graphemeId)
        pauseBetween()
        voice.speak(letter.toVoiceItem("s_clip_$graphemeId"))
    }

    suspend fun saySyllable(syllable: SyllableOption) {
        pauseBetween()
        voice.speak(syllable.toVoiceItem(syllableVoiceId(syllable)))
    }

    suspend fun sayWordTile(wordId: String, tile: String) {
        when (val audio = WordTileAudio.of(wordId, tile)) {
            is TileAudio.Clip -> sayGrapheme(audio.graphemeId)
            is TileAudio.Tts -> say(audio.spoken)
        }
    }

    /** Dit un mot avec son article, comme sur les images : « un lama ». */
    suspend fun sayWord(wordId: String) {
        WordCatalog.byId[wordId]?.let { say(it.spokenWithArticle) }
    }

    /** Visite guidée : illumine chaque photo pendant que son nom est prononcé. */
    suspend fun tourPictures(wordIds: List<String>, onHighlight: (String?) -> Unit) {
        try {
            for (wordId in wordIds) {
                val word = WordCatalog.byId[wordId] ?: continue
                pauseBetween(PICTURE_PAUSE_MS)
                onHighlight(wordId)
                voice.speakInstruction(word.spokenWithArticle, "s_tour_$wordId")
                voice.awaitIdle()
            }
        } finally {
            onHighlight(null)
        }
    }

    companion object {
        const val SILENT_H_ID = "s_silent_h"
        private const val SENTENCE_PAUSE_MS = 180L
        private const val PICTURE_PAUSE_MS = 150L

        fun syllableVoiceId(syllable: SyllableOption): String = "s_syl_${syllable.written}"
    }
}

private fun isSingleLetter(graphemeId: String): Boolean =
    Progression.graphemeById[graphemeId]?.isSingleLetter == true

/**
 * Consigne complète d'un exercice. Une relance ([reminder]) va droit à la question, sans renommer toutes les images.
 */
internal suspend fun SpeechSequence.sayPrompt(
    ex: Exercise,
    letterStyle: LetterStyle,
    reminder: Boolean,
    onHighlight: (String?) -> Unit,
) {
    when (ex) {
        is Exercise.LetterListenChoose -> {
            say(if (isSingleLetter(ex.graphemeId)) "Touche la lettre" else "Touche le son")
            sayLetterOrSound(ex.graphemeId)
        }
        is Exercise.LetterPictureMatch -> {
            // La question vient en dernier : c'est elle que l'enfant doit garder en tête.
            if (!reminder) tourPictures(ex.choiceWordIds, onHighlight)
            say(if (ex.isInitial) "Touche l'image qui commence par" else "Touche l'image où tu entends")
            sayGrapheme(ex.graphemeId)
        }
        is Exercise.LetterTrace -> {
            if (ex.graphemeId == Progression.SILENT_H) {
                say("Trace la lettre muette, hache !")
                return
            }
            say(if (isSingleLetter(ex.graphemeId)) "Trace la lettre" else "Trace le son")
            sayLetterOrSound(ex.graphemeId)
            // Les majuscules bâton ne se confondent pas en miroir : le repère n'aide qu'en script et en cursive.
            if (letterStyle != LetterStyle.UPPERCASE) Progression.graphemeById[ex.graphemeId]?.mirrorCue?.let { say(it) }
        }
        is Exercise.SyllableSlideBlend -> {
            say("Fais glisser la lettre orange !")
            sayGrapheme(ex.syllable.consonantId)
            sayGrapheme(ex.syllable.vowelId)
        }
        is Exercise.SyllableListenChoose -> {
            say("Touche")
            saySyllable(ex.target)
        }
        is Exercise.SyllableBuild -> {
            say("Touche les lettres pour fabriquer")
            saySyllable(ex.target)
        }
        is Exercise.WordBuildSyllables -> {
            say("Touche les morceaux pour fabriquer")
            WordCatalog.byId[ex.wordId]?.let { say(it.spoken) }
        }
        // Ne jamais lire le mot avant que l'enfant le déchiffre !
        is Exercise.WordMatchPicture -> say("Lis le mot, puis touche la bonne image !")
        is Exercise.WordOddOneOut -> {
            if (!reminder) {
                tourPictures(ex.choiceWordIds, onHighlight)
                val howMany = if (ex.choiceWordIds.size >= 4) "Trois" else "Deux"
                say("$howMany mots commencent par" + if (isSingleLetter(ex.sharedGraphemeId)) "" else " le son")
                sayGrapheme(ex.sharedGraphemeId)
            }
            say("Touche l'image qui ne commence pas par")
            sayGrapheme(ex.sharedGraphemeId)
        }
    }
}

/** 1re erreur : on encourage et on redonne juste ce qu'il faut réécouter. */
internal suspend fun SpeechSequence.sayTryAgain(ex: Exercise) {
    if (ex !is Exercise.WordMatchPicture) {
        say("Essaie encore !")
        sayCue(ex)
        return
    }
    val word = WordCatalog.byId[ex.wordId]
    if (word != null && word.syllables.size >= 2) {
        say("Essaie encore ! Écoute le début :")
        sayWordTile(word.id, word.syllables.first())
        say("Touche les syllabes pour écouter la suite !")
    } else {
        say("Essaie encore ! Regarde bien les lettres.")
    }
}

/** 2e erreur : l'enfant comprend pourquoi un choix vient de disparaître. */
internal suspend fun SpeechSequence.sayFewerChoices(ex: Exercise) {
    if (ex is Exercise.WordMatchPicture) {
        say("J'enlève une image. Touche chaque syllabe pour t'aider !")
    } else {
        say("J'enlève un piège. Essaie encore !")
        sayCue(ex)
    }
}

/** 3e erreur : Léo montre et dit la réponse. */
internal suspend fun SpeechSequence.sayAnswer(ex: Exercise) {
    say("Regarde la bonne réponse !")
    when (ex) {
        is Exercise.LetterListenChoose -> sayLetterOrSound(ex.graphemeId)
        is Exercise.LetterPictureMatch -> sayWord(ex.correctWordId)
        is Exercise.SyllableListenChoose -> saySyllable(ex.target)
        is Exercise.SyllableBuild -> saySyllable(ex.target)
        is Exercise.WordBuildSyllables -> sayWord(ex.wordId)
        is Exercise.WordMatchPicture -> sayWord(ex.wordId)
        is Exercise.WordOddOneOut -> sayWord(ex.oddWordId)
        is Exercise.LetterTrace, is Exercise.SyllableSlideBlend -> Unit
    }
}

/** Réussite : félicite puis redit ce qui vient d'être lu. [praise] n'est demandé que s'il est vraiment dit. */
internal suspend fun SpeechSequence.sayCorrect(ex: Exercise, praise: () -> String) {
    if (ex.targetWordId == WordCatalog.KLEMO_ID) {
        say("Incroyable ! Tu viens de lire Clémo, le nom de ton jeu !")
        return
    }
    if (ex is Exercise.SyllableSlideBlend) saySyllable(ex.syllable)
    say(praise())
    when (ex) {
        is Exercise.WordMatchPicture -> sayWord(ex.wordId)
        is Exercise.WordBuildSyllables -> sayWord(ex.wordId)
        is Exercise.LetterPictureMatch -> sayWord(ex.correctWordId)
        is Exercise.WordOddOneOut -> sayWord(ex.oddWordId)
        else -> Unit
    }
}

/** Rappel court de ce qu'il faut chercher, sans la consigne. */
private suspend fun SpeechSequence.sayCue(ex: Exercise) {
    when (ex) {
        is Exercise.LetterListenChoose -> sayLetterOrSound(ex.graphemeId)
        is Exercise.LetterPictureMatch -> sayGrapheme(ex.graphemeId)
        is Exercise.LetterTrace ->
            if (ex.graphemeId == Progression.SILENT_H) say(SILENT_H_SPOKEN) else sayLetterOrSound(ex.graphemeId)
        is Exercise.SyllableSlideBlend -> saySyllable(ex.syllable)
        is Exercise.SyllableListenChoose -> saySyllable(ex.target)
        is Exercise.SyllableBuild -> saySyllable(ex.target)
        is Exercise.WordBuildSyllables -> WordCatalog.byId[ex.wordId]?.let { say(it.spoken) }
        is Exercise.WordMatchPicture -> say("Lis doucement chaque syllabe.")
        is Exercise.WordOddOneOut -> {
            say("Cherche celui qui ne commence pas par")
            sayGrapheme(ex.sharedGraphemeId)
        }
    }
}

/** Phrase de fin de séance : le nom du jeu d'abord, puis les clés gagnées. */
internal fun celebrationPhrase(session: ExerciseSessionState): String {
    val newKeys = session.newlyMasteredGraphemes.size
    return when {
        session.celebratedKlemo -> "Bravo ! Tu sais lire Clémo, et tu as terminé ta séance !"
        newKeys > 1 -> "Bravo ! Tu as gagné $newKeys nouvelles clés dorées !"
        newKeys == 1 -> "Bravo ! Tu as gagné une nouvelle clé dorée !"
        else -> "Bravo ! Tu as terminé ta séance !"
    }
}

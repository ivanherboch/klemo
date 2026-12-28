package com.ivanherboch.klemo.feature.exercise

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.Sketch
import com.ivanherboch.klemo.content.entry
import com.ivanherboch.klemo.content.numberWord
import com.ivanherboch.klemo.voice.nameOf

/**
 * Ce que l'enfant vient de toucher, dit sans le juger : « Là, c'est un lapin. » Il compare tout seul avec ce que l'on cherche.
 * Nul quand la carte n'a pas de nom sûr, ou quand elle répond à la place de l'image (« fort », « oui ») : la nommer ferait croire que c'est juste.
 */
internal fun Exercise.seenAt(choiceId: String): String? = when (this) {
    is Exercise.LetterPictureMatch, is Exercise.WordMatchPicture, is Exercise.WordListenChoose, is Exercise.RobotWord -> itIs(entry(choiceId).spokenWithArticle)
    is Exercise.LetterListenChoose -> nameOf(choiceId)?.let(::itIs)
    is Exercise.SyllableListenChoose -> itIs(choices.first { it.id == choiceId }.spoken)
    is Exercise.PickCard -> if (skill in ANSWERS_FOR_THE_PICTURE || isTwoSided) null else cards.getOrNull(choiceId.toInt())?.seen
    else -> null
}

/** Là, la carte dit ce qu'est l'image, ou le bruit : elle ne se décrit pas elle-même. */
private val ANSWERS_FOR_THE_PICTURE = setOf(Skill.NUANCE, Skill.HEAR_NOISE)

private fun itIs(name: String) = "Là, ${if (name.startsWith("des ") || name.startsWith("les ")) "ce sont" else "c'est"} $name."

private val Face.seen: String?
    get() = when (this) {
        is Face.Photo -> itIs(entry(wordId).spokenWithArticle)
        is Face.Drawing -> if (sketch == Sketch.YES || sketch == Sketch.NO) null else itIs(sketch.spoken)
        is Face.Digit -> itIs(if (value == 0) "zéro" else numberWord(value))
        is Face.Group -> if (count == 0) null else thing?.let { "Là, il y a ${it.amount(count)}." } ?: itIs(numberWord(count))
        is Face.Letter -> nameOf(letter)?.let(::itIs)
        is Face.Figure -> begins(form.explained)
        is Face.Mood -> begins(emotion.girl.takeIf { ofGirl } ?: emotion.explained)
        is Face.Scene -> begins(moment.explained)
        is Face.Land -> begins(landscape.explained)
        is Face.Plant -> itIs(part.spoken)
        is Face.BallAt -> "Là, elle est ${place.spoken}."
        else -> null
    }

/** « C'est un carré : ses quatre côtés sont pareils. » devient « Là, c'est un carré. » */
private fun begins(explained: String) = "Là, ${explained.substringBefore(" :").replaceFirstChar { it.lowercase() }}."

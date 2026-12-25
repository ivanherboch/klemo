package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.WordCatalog

/** Ce qu'on peut juger au banc d'écoute : chaque lettre, son, syllabe et mot, exactement comme l'enfant l'entend. */
object VoiceCatalog {
    /** Les 26 lettres par leur nom, puis les groupes de lettres : un seul de ceux qui s'entendent pareil. */
    val sounds: List<VoiceItem> = (
        AlphabetContent.letters.map { it.toVoiceItem("lettre_${it.letter}") } +
            Progression.graphemes.map { it.toNameItem("son_${it.id}").copy(note = "étape ${it.step}") }
        ).distinctBy { it.spoken }

    val syllables: List<VoiceItem> = StepContent.syllableByWritten.values.map { it.toVoiceItem("syl_${it.written}") }

    val words: List<VoiceItem> = (WordCatalog.all + WordCatalog.alphabetWords).map { word ->
        VoiceItem(id = "mot_${word.id}", category = VoiceCategory.WORD, written = word.written, spoken = word.spoken, note = "étape ${word.step} · ${word.theme.label}")
    }

    val all: List<VoiceItem> = sounds + syllables + words
}

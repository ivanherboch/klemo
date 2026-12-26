package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.WordCatalog

/** Les trois listes du banc d'écoute. */
enum class VoiceCategory(val label: String) {
    SOUND("Lettres et sons"),
    SYLLABLE("Syllabes"),
    WORD("Mots"),
}

/**
 * Ce qu'on écoute et qu'on juge au banc d'écoute. [written] (ce qui est affiché) et [spoken] (ce que Léo dit) sont séparés : « lo » se dit « lot », « pull » se dit « pule ».
 * [id] range l'avis donné : il ne change jamais.
 */
data class VoiceItem(
    val id: String,
    val category: VoiceCategory,
    val written: String,
    val spoken: String,
    val note: String = "",
)

/** Ce qu'on peut juger au banc d'écoute : chaque lettre, son, syllabe et mot, exactement comme l'enfant l'entend. */
object VoiceCatalog {
    /** Les 26 lettres par leur nom, puis les groupes de lettres : un seul de ceux qui s'entendent pareil. */
    val sounds: List<VoiceItem> = (
        AlphabetContent.letters.map { VoiceItem("lettre_${it.letter}", VoiceCategory.SOUND, it.letter, it.spokenName) } +
            Progression.graphemes.map { VoiceItem("son_${it.id}", VoiceCategory.SOUND, it.display, it.spokenName, note = "étape ${it.step}") }
        ).distinctBy { it.spoken }

    val syllables: List<VoiceItem> = StepContent.syllableByWritten.values.map { VoiceItem("syl_${it.written}", VoiceCategory.SYLLABLE, it.written, it.spoken) }

    val words: List<VoiceItem> = (WordCatalog.all + WordCatalog.alphabetWords).map { word ->
        VoiceItem("mot_${word.id}", VoiceCategory.WORD, word.written, word.spoken, note = "étape ${word.step} · ${word.theme.label}")
    }

    val all: List<VoiceItem> = sounds + syllables + words
}

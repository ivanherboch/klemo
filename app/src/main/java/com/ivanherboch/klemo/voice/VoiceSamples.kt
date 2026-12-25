package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.WordCatalog

/**
 * Voix proposées pour Léo, à comparer dans le banc d'écoute. [folder] : dossier de leurs enregistrements, dans `assets/voix` ;
 * sans lui, c'est la synthèse vocale de l'appareil. Les jeux n'utilisent que cette dernière.
 */
enum class SampleVoice(val label: String, val character: String, private val folder: String?) {
    CURRENT("Actuelle", "La voix de l'appareil, celle des jeux aujourd'hui.", null),
    ESTELLE("Estelle", "Naturelle, comme une voix de tous les jours.", "estelle"),
    CLARA("Clara", "Gaie et vive.", "clara"),
    ALICE("Alice", "Calme et posée.", "alice"),
    ;

    /** Identifiant sous lequel la préférence des parents est gardée avec les autres avis. */
    val id: String = "voix_${name.lowercase()}"

    fun clipOf(sample: VoiceSample): String? = folder?.let { "$SAMPLE_FOLDER$it/${sample.id}" }
}

enum class SampleKind(val label: String, internal val category: VoiceCategory) {
    PHRASE("Phrases", VoiceCategory.WORD),
    LETTER("Lettres", VoiceCategory.SOUND),
    SYLLABLE("Syllabes", VoiceCategory.SYLLABLE),
    WORD("Mots", VoiceCategory.WORD),
}

/** Ce que toutes les voix disent. [spoken] : texte envoyé à la synthèse vocale de l'appareil, comme dans les jeux. */
data class VoiceSample(val id: String, val kind: SampleKind, val written: String, val spoken: String = written) {
    fun saidBy(voice: SampleVoice) =
        VoiceItem(id = "${voice.id}_$id", category = kind.category, written = written, spoken = spoken, clipKey = voice.clipOf(this))
}

object VoiceSamples {
    val all: List<VoiceSample> = listOf(
        phrase("fleche", "Touche la flèche verte pour jouer !"),
        phrase("lapin", "Touche l'image qui commence comme lapin."),
        phrase("encore", "Essaie encore ! Regarde bien les lettres."),
        phrase("bravo", "Bravo ! Tu as gagné une nouvelle clé dorée !"),
        phrase("syllabes", "Combien de syllabes dans papillon ?"),
        phrase("histoire", "C'est le soir. Léo met son pyjama."),
        phrase("nuit", "Léo se couche avec son doudou. Bonne nuit, Léo !"),
        phrase("accent", "Voilà la lettre e, avec un accent aigu, comme dans bébé."),
        letter("A"),
        letter("M"),
        letter("R"),
        letter("S"),
        syllable("la", "la"),
        syllable("mo", "mot"),
        syllable("ri", "ri"),
        syllable("che", "cheu"),
        syllable("pan", "pan"),
        syllable("klé", "clé", id = "cle"),
        word("chaise"),
        word("fraise"),
        word("chemise"),
        word("rose"),
        word("tante"),
        word("stylo"),
        word("papillon"),
    )

    val phrases: List<VoiceSample> = all.filter { it.kind == SampleKind.PHRASE }

    private fun phrase(id: String, text: String) = VoiceSample("phrase_$id", SampleKind.PHRASE, text)

    private fun letter(letter: String) =
        VoiceSample("lettre_${letter.lowercase()}", SampleKind.LETTER, "la lettre $letter", "la lettre ${AlphabetContent.byLetter.getValue(letter.lowercase()).spokenName}")

    private fun syllable(written: String, spoken: String, id: String = written) = VoiceSample("syllabe_$id", SampleKind.SYLLABLE, written, spoken)

    private fun word(id: String) = WordCatalog.byId.getValue(id).let {
        VoiceSample("mot_$id", SampleKind.WORD, it.spokenWithThe.replace(it.spoken, it.written), it.spokenWithThe)
    }
}

/** La voix que les parents préfèrent, s'ils en ont choisi une. */
fun Map<String, ItemReview>.preferredVoice(): SampleVoice? = SampleVoice.entries.firstOrNull { this[it.id]?.verdict == Verdict.GOOD }

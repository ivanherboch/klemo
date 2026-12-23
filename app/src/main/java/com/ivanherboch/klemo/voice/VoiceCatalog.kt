package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.WordCatalog

/**
 * Catalogue du banc d'écoute développeur (accessible depuis l'Espace parents) :
 * les 35 sons purs (clips embarqués), les 20 syllabes de test avec corrections validées
 * (`lo → lot`, `che → cheu`, `klé → clé`), et les 151 mots du catalogue (dont `Klémo → Clémo`).
 */
object VoiceCatalog {
    private val soundTtsSpoken: Map<String, String> = mapOf(
        // Voyelles (15)
        "son_a" to "a",
        "son_i" to "i",
        "son_o" to "eau",
        "son_u" to "u",
        "son_e_aigu" to "hé",
        "son_e" to "euh",
        "son_ou" to "où",
        "son_e_grave" to "haie",
        "son_eu" to "eux",
        "son_on" to "on",
        "son_an" to "an",
        "son_in" to "hein",
        "son_un" to "un",
        "son_oi" to "oie",
        "son_oin" to "ouin",
        // Consonnes & complexes (20)
        "son_l" to "aile",
        "son_m" to "aime",
        "son_r" to "air",
        "son_s" to "ès",
        "son_f" to "effe",
        "son_n" to "ène",
        "son_ch" to "cheu",
        "son_v" to "vé",
        "son_j" to "j'y",
        "son_z" to "zède",
        "son_p" to "pé",
        "son_t" to "thé",
        "son_d" to "dé",
        "son_b" to "bé",
        "son_k" to "cas",
        "son_g" to "gé",
        "son_gn" to "gneu",
        "son_ill" to "yeux",
        "son_w" to "double vé",
        "son_x" to "ixe",
    )

    val sounds: List<VoiceItem> = Progression.soundIds.map { soundId ->
        val sampleGrapheme = Progression.graphemes.first { it.soundId == soundId }
        val forms = Progression.graphemes.filter { it.soundId == soundId }.map { it.display }.distinct().joinToString(", ")
        VoiceItem(
            id = soundId,
            category = VoiceCategory.SOUND,
            written = sampleGrapheme.display,
            spoken = soundTtsSpoken[soundId] ?: sampleGrapheme.display,
            ipa = sampleGrapheme.ipa.ifBlank { null },
            clipKey = soundId,
            note = "graphèmes : $forms (étape ${sampleGrapheme.step})",
        )
    }

    val syllables: List<VoiceItem> = listOf(
        VoiceItem("syl_la", VoiceCategory.SYLLABLE, "la", "la", note = "étape 1"),
        VoiceItem("syl_li", VoiceCategory.SYLLABLE, "li", "li", note = "étape 1"),
        VoiceItem("syl_lo", VoiceCategory.SYLLABLE, "lo", "lot", note = "étape 1 — corrigé v0.1.0"),
        VoiceItem("syl_lu", VoiceCategory.SYLLABLE, "lu", "lu", note = "étape 1"),
        VoiceItem("syl_ma", VoiceCategory.SYLLABLE, "ma", "ma", note = "étape 1"),
        VoiceItem("syl_mi", VoiceCategory.SYLLABLE, "mi", "mi", note = "étape 1"),
        VoiceItem("syl_ra", VoiceCategory.SYLLABLE, "ra", "ra", note = "étape 1"),
        VoiceItem("syl_ri", VoiceCategory.SYLLABLE, "ri", "ri", note = "étape 1"),
        VoiceItem("syl_sa", VoiceCategory.SYLLABLE, "sa", "sa", note = "étape 1"),
        VoiceItem("syl_su", VoiceCategory.SYLLABLE, "su", "su", note = "étape 1"),
        VoiceItem("syl_re_aigu", VoiceCategory.SYLLABLE, "ré", "ré", note = "étape 1 — é"),
        VoiceItem("syl_fa", VoiceCategory.SYLLABLE, "fa", "fa", note = "étape 2"),
        VoiceItem("syl_va", VoiceCategory.SYLLABLE, "va", "va", note = "étape 2"),
        VoiceItem("syl_no", VoiceCategory.SYLLABLE, "no", "no", note = "étape 2"),
        VoiceItem("syl_cha", VoiceCategory.SYLLABLE, "cha", "cha", note = "étape 2 — ch"),
        VoiceItem("syl_che", VoiceCategory.SYLLABLE, "che", "cheu", note = "étape 2 — corrigé v0.1.0"),
        VoiceItem("syl_kle", VoiceCategory.SYLLABLE, "klé", "clé", ipa = "kle", note = "étape 3 — Klémo"),
        VoiceItem("syl_pou", VoiceCategory.SYLLABLE, "pou", "pou", note = "étape 2/3 — ou"),
        VoiceItem("syl_mon", VoiceCategory.SYLLABLE, "mon", "mon", note = "étape 4 — on"),
        VoiceItem("syl_pan", VoiceCategory.SYLLABLE, "pan", "pan", note = "étape 4 — an"),
    )

    val words: List<VoiceItem> = WordCatalog.all.map { w ->
        VoiceItem(
            id = "mot_${w.id}",
            category = VoiceCategory.WORD,
            written = w.written,
            spoken = w.spoken,
            ipa = if (w.id == WordCatalog.KLEMO_ID) "klemo" else null,
            note = "étape ${w.step} · ${w.theme.label}${if (w.spoken != w.written) " · spoken ajusté" else ""}",
        )
    }

    val all: List<VoiceItem> = sounds + syllables + words
}

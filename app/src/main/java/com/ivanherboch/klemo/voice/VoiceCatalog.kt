package com.ivanherboch.klemo.voice

/**
 * Catalogue du prototype voix de l'étape 1 : 10 sons, 20 syllabes et 20 mots (50 éléments).
 * Aucun mot ne dépend d'Android : vérifié par VoiceCatalogTest.
 */
object VoiceCatalog {
    val sounds: List<VoiceItem> = listOf(
        VoiceItem("son_a", VoiceCategory.SOUND, "a", "a", ipa = "a", clipKey = "son_a", note = "voyelle ouverte"),
        VoiceItem("son_i", VoiceCategory.SOUND, "i", "i", ipa = "i", clipKey = "son_i", note = "voyelle fermée"),
        VoiceItem("son_e_aigu", VoiceCategory.SOUND, "é", "é", ipa = "e", clipKey = "son_e_aigu", note = "piège TTS fréquent : « é accent aigu »"),
        VoiceItem("son_l", VoiceCategory.SOUND, "l", "lll", ipa = "l", clipKey = "son_l", note = "consonne continue — pas « elle »"),
        VoiceItem("son_m", VoiceCategory.SOUND, "m", "mmm", ipa = "m", clipKey = "son_m", note = "consonne continue — pas « aime »"),
        VoiceItem("son_r", VoiceCategory.SOUND, "r", "rrr", ipa = "ʁ", clipKey = "son_r", note = "consonne continue — pas « air »"),
        VoiceItem("son_s", VoiceCategory.SOUND, "s", "sss", ipa = "s", clipKey = "son_s", note = "consonne continue — pas « esse »"),
        VoiceItem("son_ch", VoiceCategory.SOUND, "ch", "chhh", ipa = "ʃ", clipKey = "son_ch", note = "digramme continu"),
        VoiceItem("son_p", VoiceCategory.SOUND, "p", "puh", ipa = "p", clipKey = "son_p", note = "occlusive — clip /pə/ minimal, pas « pé »"),
        VoiceItem("son_ou", VoiceCategory.SOUND, "ou", "ou", ipa = "u", clipKey = "son_ou", note = "digramme voyelle"),
    )

    val syllables: List<VoiceItem> = listOf(
        VoiceItem("syl_la", VoiceCategory.SYLLABLE, "la", "la", note = "étape 1"),
        VoiceItem("syl_li", VoiceCategory.SYLLABLE, "li", "li", note = "étape 1"),
        VoiceItem("syl_lo", VoiceCategory.SYLLABLE, "lo", "lo", note = "étape 1"),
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
        VoiceItem("syl_che", VoiceCategory.SYLLABLE, "che", "che", note = "étape 2 — e"),
        VoiceItem("syl_kle", VoiceCategory.SYLLABLE, "klé", "clé", ipa = "kle", note = "étape 3 — première syllabe de Klémo"),
        VoiceItem("syl_pou", VoiceCategory.SYLLABLE, "pou", "pou", note = "étape 3 — ou"),
        VoiceItem("syl_mon", VoiceCategory.SYLLABLE, "mon", "mon", note = "étape 4 — on"),
        VoiceItem("syl_pan", VoiceCategory.SYLLABLE, "pan", "pan", note = "étape 4 — an"),
    )

    val words: List<VoiceItem> = listOf(
        VoiceItem("mot_klemo", VoiceCategory.WORD, "Klémo", "Clémo", ipa = "klemo", note = "nom de l'application [klemo] — à vérifier à l'oreille"),
        VoiceItem("mot_ami", VoiceCategory.WORD, "ami", "ami", note = "étape 1"),
        VoiceItem("mot_lama", VoiceCategory.WORD, "lama", "lama", note = "étape 1"),
        VoiceItem("mot_mur", VoiceCategory.WORD, "mur", "mur", note = "étape 1"),
        VoiceItem("mot_salami", VoiceCategory.WORD, "salami", "salami", note = "étape 1"),
        VoiceItem("mot_lune", VoiceCategory.WORD, "lune", "lune", note = "étape 2 — e final muet"),
        VoiceItem("mot_vache", VoiceCategory.WORD, "vache", "vache", note = "étape 2 — ch + e muet"),
        VoiceItem("mot_cheval", VoiceCategory.WORD, "cheval", "cheval", note = "étape 2"),
        VoiceItem("mot_farine", VoiceCategory.WORD, "farine", "farine", note = "étape 2"),
        VoiceItem("mot_moto", VoiceCategory.WORD, "moto", "moto", note = "étape 3"),
        VoiceItem("mot_robe", VoiceCategory.WORD, "robe", "robe", note = "étape 3 — e muet"),
        VoiceItem("mot_poule", VoiceCategory.WORD, "poule", "poule", note = "étape 3 — ou"),
        VoiceItem("mot_canape", VoiceCategory.WORD, "canapé", "canapé", note = "étape 3 — c dur + é"),
        VoiceItem("mot_mouton", VoiceCategory.WORD, "mouton", "mouton", note = "étape 4 — ou + on"),
        VoiceItem("mot_lapin", VoiceCategory.WORD, "lapin", "lapin", note = "étape 4 — in"),
        VoiceItem("mot_roi", VoiceCategory.WORD, "roi", "roi", note = "étape 4 — oi"),
        VoiceItem("mot_bateau", VoiceCategory.WORD, "bateau", "bateau", note = "étape 4 — eau"),
        VoiceItem("mot_maison", VoiceCategory.WORD, "maison", "maison", note = "étape 5 — ai + s=[z]"),
        VoiceItem("mot_poisson", VoiceCategory.WORD, "poisson", "poisson", note = "étape 5 — oi + ss"),
        VoiceItem("mot_papillon", VoiceCategory.WORD, "papillon", "papillon", note = "étape 6 — ill"),
    )

    val all: List<VoiceItem> = sounds + syllables + words
}

package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.R

/**
 * Liaison explicite entre chaque identifiant de son (`clipKey`) et sa ressource `res/raw`.
 * Garantit que R8 (`isShrinkResources = true`) conserve les 35 clips de sons purs.
 */
val CLIP_RES: Map<String, Int> = mapOf(
    "son_a" to R.raw.clip_son_a,
    "son_an" to R.raw.clip_son_an,
    "son_b" to R.raw.clip_son_b,
    "son_ch" to R.raw.clip_son_ch,
    "son_d" to R.raw.clip_son_d,
    "son_e" to R.raw.clip_son_e,
    "son_e_aigu" to R.raw.clip_son_e_aigu,
    "son_e_grave" to R.raw.clip_son_e_grave,
    "son_eu" to R.raw.clip_son_eu,
    "son_f" to R.raw.clip_son_f,
    "son_g" to R.raw.clip_son_g,
    "son_gn" to R.raw.clip_son_gn,
    "son_i" to R.raw.clip_son_i,
    "son_ill" to R.raw.clip_son_ill,
    "son_in" to R.raw.clip_son_in,
    "son_j" to R.raw.clip_son_j,
    "son_k" to R.raw.clip_son_k,
    "son_l" to R.raw.clip_son_l,
    "son_m" to R.raw.clip_son_m,
    "son_n" to R.raw.clip_son_n,
    "son_o" to R.raw.clip_son_o,
    "son_oi" to R.raw.clip_son_oi,
    "son_oin" to R.raw.clip_son_oin,
    "son_on" to R.raw.clip_son_on,
    "son_ou" to R.raw.clip_son_ou,
    "son_p" to R.raw.clip_son_p,
    "son_r" to R.raw.clip_son_r,
    "son_s" to R.raw.clip_son_s,
    "son_t" to R.raw.clip_son_t,
    "son_u" to R.raw.clip_son_u,
    "son_un" to R.raw.clip_son_un,
    "son_v" to R.raw.clip_son_v,
    "son_w" to R.raw.clip_son_w,
    "son_x" to R.raw.clip_son_x,
    "son_z" to R.raw.clip_son_z,
)

/** Dossier, dans `assets`, des voix à comparer ([SampleVoice]) : leurs enregistrements s'y lisent sans passer par `res/raw`. */
internal const val SAMPLE_FOLDER = "voix/"

/** De même pour les bruits à reconnaître en petite section, fabriqués par `scripts/gen_noises.py`. */
val NOISE_RES: Map<String, Int> = mapOf(
    "noise_drum" to R.raw.noise_drum,
    "noise_bell" to R.raw.noise_bell,
    "noise_maracas" to R.raw.noise_maracas,
    "noise_xylophone" to R.raw.noise_xylophone,
    "noise_telephone" to R.raw.noise_telephone,
    "noise_clock" to R.raw.noise_clock,
    "noise_train" to R.raw.noise_train,
    "noise_car" to R.raw.noise_car,
    "noise_loud" to R.raw.noise_loud,
    "noise_soft" to R.raw.noise_soft,
    "noise_high" to R.raw.noise_high,
    "noise_low" to R.raw.noise_low,
    "noise_quick" to R.raw.noise_quick,
    "noise_slow" to R.raw.noise_slow,
    "noise_brief" to R.raw.noise_brief,
    "noise_held" to R.raw.noise_held,
)

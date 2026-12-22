package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.R

/**
 * Liaison explicite entre chaque [VoiceItem.clipKey] et sa ressource `res/raw`.
 * Garantit que R8 (`isShrinkResources = true`) conserve les 10 clips audio embarqués.
 */
val CLIP_RES: Map<String, Int> = mapOf(
    "son_a" to R.raw.clip_son_a,
    "son_i" to R.raw.clip_son_i,
    "son_e_aigu" to R.raw.clip_son_e_aigu,
    "son_l" to R.raw.clip_son_l,
    "son_m" to R.raw.clip_son_m,
    "son_r" to R.raw.clip_son_r,
    "son_s" to R.raw.clip_son_s,
    "son_ch" to R.raw.clip_son_ch,
    "son_p" to R.raw.clip_son_p,
    "son_ou" to R.raw.clip_son_ou,
)

package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.R

/**
 * Les bruits à reconnaître en petite section et les deux airs du CP, fabriqués par `scripts/gen_noises.py`, et leur ressource `res/raw`.
 * Cette liaison explicite garantit que R8 (`isShrinkResources = true`) les conserve.
 */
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
    "noise_marseillaise" to R.raw.noise_marseillaise,
    "noise_frere_jacques" to R.raw.noise_frere_jacques,
)

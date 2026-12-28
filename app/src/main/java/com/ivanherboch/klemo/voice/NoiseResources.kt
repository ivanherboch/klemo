package com.ivanherboch.klemo.voice

import androidx.annotation.RawRes
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Noise

/**
 * Le son de chaque bruit à reconnaître, en petite section, et des trois airs du CP ; voir `scripts/vrais_bruits.py` et `scripts/gen_noises.py`.
 * Nommés un par un : R8 (`isShrinkResources = true`) les garde, et un bruit sans son ne se compile pas.
 */
@get:RawRes
val Noise.sound: Int
    get() = when (this) {
        Noise.DRUM -> R.raw.noise_drum
        Noise.BELL -> R.raw.noise_bell
        Noise.MARACAS -> R.raw.noise_maracas
        Noise.XYLOPHONE -> R.raw.noise_xylophone
        Noise.TELEPHONE -> R.raw.noise_telephone
        Noise.CLOCK -> R.raw.noise_clock
        Noise.TRAIN -> R.raw.noise_train
        Noise.CAR -> R.raw.noise_car
        Noise.DOG -> R.raw.noise_dog
        Noise.CAT -> R.raw.noise_cat
        Noise.COW -> R.raw.noise_cow
        Noise.ROOSTER -> R.raw.noise_rooster
        Noise.LOUD -> R.raw.noise_loud
        Noise.SOFT -> R.raw.noise_soft
        Noise.HIGH -> R.raw.noise_high
        Noise.LOW -> R.raw.noise_low
        Noise.QUICK -> R.raw.noise_quick
        Noise.SLOW -> R.raw.noise_slow
        Noise.BRIEF -> R.raw.noise_brief
        Noise.HELD -> R.raw.noise_held
        Noise.USUAL -> R.raw.noise_usual
        Noise.DRUM_LOUD -> R.raw.noise_drum_loud
        Noise.DRUM_SOFT -> R.raw.noise_drum_soft
        Noise.TRUMPET_HIGH -> R.raw.noise_trumpet_high
        Noise.TRUMPET_LOW -> R.raw.noise_trumpet_low
        Noise.DRUM_QUICK -> R.raw.noise_drum_quick
        Noise.DRUM_SLOW -> R.raw.noise_drum_slow
        Noise.TRUMPET_BRIEF -> R.raw.noise_trumpet_brief
        Noise.TRUMPET_HELD -> R.raw.noise_trumpet_held
        Noise.DRUM_USUAL -> R.raw.noise_drum_usual
        Noise.MARSEILLAISE -> R.raw.noise_marseillaise
        Noise.FRERE_JACQUES -> R.raw.noise_frere_jacques
        Noise.CLAIR_DE_LUNE -> R.raw.noise_clair_de_lune
    }

/** Ce qui change quand un bruit déjà jugé au banc d'écoute est refait : il y revient en premier, et l'avis d'avant ne vaut plus. Nul tant qu'il n'a jamais été refait. */
val Noise.take: Int?
    get() = when (this) {
        Noise.MARACAS, Noise.CAR, Noise.CAT, Noise.TRUMPET_HIGH, Noise.TRUMPET_LOW, Noise.TRUMPET_BRIEF, Noise.TRUMPET_HELD, Noise.DRUM_USUAL -> 2
        else -> null
    }

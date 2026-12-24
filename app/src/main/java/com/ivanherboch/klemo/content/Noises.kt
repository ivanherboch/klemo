package com.ivanherboch.klemo.content

/**
 * Un bruit que l'enfant connaît, joué par un son enregistré dans l'application (`scripts/gen_noises.py`).
 * [spoken] : ce qui le fait ; [face] : son image. [kin] : ceux qui se ressemblent à l'oreille ne se proposent jamais ensemble.
 */
enum class Noise(val spoken: String, val face: Face, private val kin: Kin) {
    DRUM("le tambour", Face.Instrument(Sounding.DRUM), Kin.KNOCKS),
    BELL("la clochette", Face.Instrument(Sounding.BELL), Kin.RINGS),
    MARACAS("les maracas", Face.Instrument(Sounding.MARACAS), Kin.RATTLES),
    XYLOPHONE("le xylophone", Face.Instrument(Sounding.XYLOPHONE), Kin.RINGS),
    TELEPHONE("le téléphone", Face.Photo("telephone"), Kin.RINGS),
    CLOCK("l'horloge", Face.Instrument(Sounding.CLOCK), Kin.KNOCKS),
    TRAIN("le train", Face.Photo("train"), Kin.HOOTS),
    CAR("la voiture", Face.Photo("voiture"), Kin.HOOTS),
    ;

    /** Nom du son, dans `res/raw`. */
    val clipKey: String get() = "noise_${name.lowercase()}"

    /** « C'est le tambour », « Ce sont les maracas ». */
    val told: String get() = "${if (spoken.startsWith("les ")) "Ce sont" else "C'est"} $spoken"

    fun soundsLike(other: Noise): Boolean = kin == other.kin

    private enum class Kin { KNOCKS, RINGS, RATTLES, HOOTS }

    companion object {
        val INSTRUMENTS = listOf(DRUM, BELL, MARACAS)
    }
}

/** Ce qui fait du bruit et n'a pas de photo : dessiné comme un jouet. */
enum class Sounding { DRUM, BELL, MARACAS, XYLOPHONE, CLOCK }

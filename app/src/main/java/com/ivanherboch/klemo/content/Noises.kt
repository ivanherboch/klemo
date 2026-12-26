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

    // Des sons sans objet, à comparer deux à deux : voir [CONTRASTS].
    LOUD("fort", Face.Drawing(Sketch.LOUD), Kin.NUANCES),
    SOFT("doux", Face.Drawing(Sketch.SOFT), Kin.NUANCES),
    HIGH("aigu", Face.Drawing(Sketch.HIGH), Kin.NUANCES),
    LOW("grave", Face.Drawing(Sketch.LOW), Kin.NUANCES),
    QUICK("rapide", Face.Drawing(Sketch.QUICK), Kin.NUANCES),
    SLOW("lent", Face.Drawing(Sketch.SLOW), Kin.NUANCES),
    BRIEF("court", Face.Drawing(Sketch.BRIEF), Kin.NUANCES),
    HELD("long", Face.Drawing(Sketch.HELD), Kin.NUANCES),

    // Deux airs, au CP.
    MARSEILLAISE("La Marseillaise", Face.Drawing(Sketch.ANTHEM), Kin.TUNES),
    FRERE_JACQUES("Frère Jacques", Face.Drawing(Sketch.SONG_SHEET), Kin.TUNES),
    ;

    /** Nom du son, dans `res/raw`. */
    val clipKey: String get() = "noise_${name.lowercase()}"

    /** « C'est le tambour », « Ce sont les maracas », « C'est fort ». */
    val told: String get() = "${if (spoken.startsWith("les ")) "Ce sont" else "C'est"} $spoken"

    fun soundsLike(other: Noise): Boolean = kin == other.kin

    private enum class Kin { KNOCKS, RINGS, RATTLES, HOOTS, NUANCES, TUNES }

    companion object {
        /** Les bruits de tous les jours. */
        val FAMILIAR = entries.filter { it.kin != Kin.NUANCES && it.kin != Kin.TUNES }
        val INSTRUMENTS = listOf(DRUM, BELL, MARACAS)

        /** « Fort ou doux, aigu ou grave, lent ou rapide, bref ou tenu ». */
        val CONTRASTS = listOf(LOUD to SOFT, HIGH to LOW, QUICK to SLOW, BRIEF to HELD)
    }
}

/** Ce qui fait du bruit et n'a pas de photo : dessiné comme un jouet. */
enum class Sounding { DRUM, BELL, MARACAS, XYLOPHONE, CLOCK }

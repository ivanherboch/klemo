package com.ivanherboch.klemo.content

/**
 * Un bruit que l'enfant connaît, joué par un son de l'application : un vrai enregistrement pour ceux de tous les jours, le tambour et la trompette (`scripts/vrais_bruits.py`), fabriqué pour les autres (`scripts/gen_noises.py`).
 * [spoken] : ce qui le fait ; [face] : son image. [kin] : ceux qui se ressemblent à l'oreille ne se proposent jamais ensemble.
 */
enum class Noise(val spoken: String, val face: Face, private val kin: Kin? = null) {
    DRUM("le tambour", Face.Instrument(Sounding.DRUM), Kin.KNOCKS),
    BELL("la clochette", Face.Instrument(Sounding.BELL), Kin.RINGS),
    MARACAS("les maracas", Face.Instrument(Sounding.MARACAS), Kin.RATTLES),
    XYLOPHONE("le xylophone", Face.Instrument(Sounding.XYLOPHONE), Kin.RINGS),
    TELEPHONE("le téléphone", Face.Photo("telephone"), Kin.RINGS),
    CLOCK("l'horloge", Face.Instrument(Sounding.CLOCK), Kin.KNOCKS),
    TRAIN("le train", Face.Photo("train"), Kin.HOOTS),
    CAR("la voiture", Face.Photo("voiture"), Kin.HOOTS),
    DOG("le chien", Face.Photo("chien")),
    CAT("le chat", Face.Photo("chat")),
    COW("la vache", Face.Photo("vache")),
    ROOSTER("le coq", Face.Drawing(Sketch.ROOSTER)),

    // Des sons sans objet, à comparer deux à deux : voir [CONTRASTS].
    LOUD("fort", Face.Drawing(Sketch.LOUD), Kin.NUANCES),
    SOFT("doux", Face.Drawing(Sketch.SOFT), Kin.NUANCES),
    HIGH("aigu", Face.Drawing(Sketch.HIGH), Kin.NUANCES),
    LOW("grave", Face.Drawing(Sketch.LOW), Kin.NUANCES),
    QUICK("rapide", Face.Drawing(Sketch.QUICK), Kin.NUANCES),
    SLOW("lent", Face.Drawing(Sketch.SLOW), Kin.NUANCES),
    BRIEF("court", Face.Drawing(Sketch.BRIEF), Kin.NUANCES),
    HELD("long", Face.Drawing(Sketch.HELD), Kin.NUANCES),

    /** Ni fort ni doux : on l'entend avant l'un des deux, pour comparer. Jamais une réponse. */
    USUAL("ordinaire", Face.Instrument(Sounding.WOOD_BLOCK), Kin.REFERENCE),

    // Les mêmes contraires sur un autre instrument : l'enfant juge la force, la hauteur, la vitesse ou la durée, pas le bois ni la flûte.
    DRUM_LOUD("fort", Face.Drawing(Sketch.LOUD), Kin.NUANCES),
    DRUM_SOFT("doux", Face.Drawing(Sketch.SOFT), Kin.NUANCES),
    TRUMPET_HIGH("aigu", Face.Drawing(Sketch.HIGH), Kin.NUANCES),
    TRUMPET_LOW("grave", Face.Drawing(Sketch.LOW), Kin.NUANCES),
    DRUM_QUICK("rapide", Face.Drawing(Sketch.QUICK), Kin.NUANCES),
    DRUM_SLOW("lent", Face.Drawing(Sketch.SLOW), Kin.NUANCES),
    TRUMPET_BRIEF("court", Face.Drawing(Sketch.BRIEF), Kin.NUANCES),
    TRUMPET_HELD("long", Face.Drawing(Sketch.HELD), Kin.NUANCES),
    DRUM_USUAL("ordinaire", Face.Instrument(Sounding.DRUM), Kin.REFERENCE),

    // Trois airs, au CP.
    MARSEILLAISE("La Marseillaise", Face.Drawing(Sketch.ANTHEM), Kin.TUNES),
    FRERE_JACQUES("Frère Jacques", Face.Drawing(Sketch.SONG_SHEET), Kin.TUNES),
    CLAIR_DE_LUNE("Au clair de la lune", Face.Drawing(Sketch.SONG_SHEET), Kin.TUNES),
    ;

    /** « C'est le tambour », « Ce sont les maracas », « C'est fort ». */
    val told: String get() = "${if (spoken.startsWith("les ")) "Ce sont" else "C'est"} $spoken"

    fun soundsLike(other: Noise): Boolean = this == other || kin != null && kin == other.kin

    /** Ce que l'on entend avant lui, sur le même instrument, pour savoir s'il est fort ou doux. */
    val reference: Noise?
        get() = when (this) {
            LOUD, SOFT -> USUAL
            DRUM_LOUD, DRUM_SOFT -> DRUM_USUAL
            else -> null
        }

    /** L'instrument sur lequel Léo le joue, ou null s'il ne sait que l'écouter. */
    val instrument: Sounding?
        get() = when (this) {
            DRUM, DRUM_LOUD, DRUM_SOFT, DRUM_QUICK, DRUM_SLOW, DRUM_USUAL -> Sounding.DRUM
            BELL -> Sounding.BELL
            MARACAS -> Sounding.MARACAS
            LOUD, SOFT, QUICK, SLOW, USUAL -> Sounding.WOOD_BLOCK
            HIGH, LOW, BRIEF, HELD -> Sounding.FLUTE
            MARSEILLAISE, FRERE_JACQUES, CLAIR_DE_LUNE, TRUMPET_HIGH, TRUMPET_LOW, TRUMPET_BRIEF, TRUMPET_HELD -> Sounding.TRUMPET
            XYLOPHONE, TELEPHONE, CLOCK, TRAIN, CAR, DOG, CAT, COW, ROOSTER -> null
        }

    private enum class Kin { KNOCKS, RINGS, RATTLES, HOOTS, NUANCES, REFERENCE, TUNES }

    companion object {
        /** Les bruits de tous les jours. */
        val FAMILIAR = listOf(DRUM, BELL, MARACAS, XYLOPHONE, TELEPHONE, CLOCK, TRAIN, CAR, DOG, CAT, COW, ROOSTER)
        val INSTRUMENTS = listOf(DRUM, BELL, MARACAS)

        /** « Fort ou doux, aigu ou grave, lent ou rapide, bref ou tenu ». */
        val CONTRASTS = listOf(LOUD to SOFT, HIGH to LOW, QUICK to SLOW, BRIEF to HELD, DRUM_LOUD to DRUM_SOFT, TRUMPET_HIGH to TRUMPET_LOW, DRUM_QUICK to DRUM_SLOW, TRUMPET_BRIEF to TRUMPET_HELD)
    }
}

/** Ce qui fait du bruit et n'a pas de photo : dessiné comme un jouet. */
enum class Sounding { DRUM, BELL, MARACAS, XYLOPHONE, CLOCK, WOOD_BLOCK, FLUTE, TRUMPET }

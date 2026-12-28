package com.ivanherboch.klemo.content

/**
 * Les coups et les notes d'un bruit, en millisecondes depuis son début, tels que les jouent `scripts/vrais_bruits.py` et `scripts/gen_noises.py` : Léo bouge avec eux.
 * [holdMs] : combien de temps chaque note est tenue ; sinon, jusqu'à la suivante.
 */
class Rhythm internal constructor(val beats: List<Int>, private val holdMs: Int? = null) {
    /** Le numéro de la dernière note commencée à l'instant [ms], ou -1. */
    fun last(ms: Long): Int = beats.indexOfLast { it <= ms }

    /** Quand la note [index] s'arrête. */
    fun end(index: Int): Int = beats[index] + (holdMs ?: minOf(LONGEST_NOTE_MS, (beats.getOrNull(index + 1) ?: Int.MAX_VALUE) - beats[index]))

    companion object {
        /** La dernière note d'un air, tenue sur quatre temps. */
        private const val LONGEST_NOTE_MS = 1_750
    }
}

/** Des coups réguliers : [count] fois toutes les [every] ms. */
private fun steady(count: Int, every: Int, first: Int = 0) = List(count) { first + it * every }

/** Les notes d'un air, dont on donne la durée en temps ; [pace] : temps par minute. */
private fun tune(pace: Int, vararg lengths: Double) = Rhythm(lengths.runningFold(0.0) { start, length -> start + length }.dropLast(1).map { (it * 60_000 / pace).toInt() })

private val RHYTHMS: Map<Noise, Rhythm> = Noise.entries.associateWith {
    when (it) {
        Noise.DRUM -> Rhythm(listOf(0, 400, 800, 1_000, 1_200))
        Noise.BELL -> Rhythm(listOf(0, 160, 750, 910))
        Noise.MARACAS -> Rhythm(listOf(60, 380, 690, 980, 1_300, 1_610, 1_930))
        Noise.XYLOPHONE -> Rhythm(steady(8, 150) + 1_350)
        Noise.TELEPHONE -> Rhythm(steady(4, 180) + steady(4, 180, first = 1_050))
        Noise.CLOCK -> Rhythm(steady(5, 420))
        Noise.TRAIN -> Rhythm(listOf(0, 180, 400, 550, 750, 960, 1_260))
        Noise.CAR -> Rhythm(listOf(0, 400, 2_300))
        // Les cris ne se jouent pas : Léo les écoute, et penche la tête à chacun.
        Noise.DOG -> Rhythm(listOf(100, 500, 1_200, 1_600))
        Noise.CAT -> Rhythm(listOf(100, 1_500))
        Noise.COW, Noise.ROOSTER -> Rhythm(listOf(0))
        Noise.LOUD, Noise.SOFT, Noise.USUAL, Noise.DRUM_LOUD, Noise.DRUM_SOFT, Noise.DRUM_USUAL -> Rhythm(steady(4, 400))
        Noise.HIGH, Noise.LOW -> Rhythm(steady(3, 650), holdMs = 450)
        Noise.TRUMPET_HIGH, Noise.TRUMPET_LOW -> Rhythm(steady(3, 650), holdMs = 500)
        Noise.QUICK, Noise.DRUM_QUICK -> Rhythm(steady(14, 130))
        Noise.SLOW, Noise.DRUM_SLOW -> Rhythm(steady(3, 850))
        Noise.BRIEF -> Rhythm(listOf(0), holdMs = 140)
        Noise.TRUMPET_BRIEF -> Rhythm(listOf(0), holdMs = 200)
        Noise.HELD, Noise.TRUMPET_HELD -> Rhythm(listOf(0), holdMs = 1_800)
        Noise.MARSEILLAISE -> tune(122, .25, .75, .25, 1.0, 1.0, 1.0, 1.0, 1.5, .5, .75, .25, .75, .25, 1.0, 2.0, .75, .25, 1.75)
        Noise.FRERE_JACQUES -> tune(134, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 2.0, 1.0, 1.0, 2.0)
        Noise.CLAIR_DE_LUNE -> tune(134, 1.0, 1.0, 1.0, 1.0, 2.0, 2.0, 1.0, 1.0, 1.0, 1.0, 4.0)
    }
}

val Noise.rhythm: Rhythm get() = RHYTHMS.getValue(this)

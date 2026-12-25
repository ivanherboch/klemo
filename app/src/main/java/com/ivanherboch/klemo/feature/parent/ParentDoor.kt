package com.ivanherboch.klemo.feature.parent

import android.os.SystemClock

/**
 * Referme l'Espace parents derrière l'adulte qui quitte Klémo : sinon, l'enfant qui rallume la tablette y entrerait sans rien taper.
 * Écran éteint, c'est immédiat ; un saut dans une autre application laisse [SHORT_LEAVE_MS] ; choisir un fichier ou installer une voix, à la demande
 * de Klémo ([onDetour]), laisse [DETOUR_MS].
 */
class ParentDoor(private val clockMs: () -> Long = SystemClock::elapsedRealtime) {
    private var detour = false
    private var closesAt = Long.MAX_VALUE

    /** Klémo ouvre lui-même un autre écran d'Android : l'adulte va revenir. */
    fun onDetour() {
        detour = true
    }

    fun onLeft(screenOff: Boolean) {
        closesAt = clockMs() + when {
            detour -> DETOUR_MS
            screenOff -> 0L
            else -> SHORT_LEAVE_MS
        }
    }

    /** Vrai s'il faut de nouveau taper un nombre : l'absence a trop duré. */
    fun closedMeanwhile(): Boolean = clockMs() >= closesAt

    /** L'adulte est de nouveau devant l'écran. */
    fun onBack() {
        detour = false
        closesAt = Long.MAX_VALUE
    }

    companion object {
        const val SHORT_LEAVE_MS = 30_000L
        const val DETOUR_MS = 600_000L
    }
}

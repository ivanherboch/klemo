package com.ivanherboch.klemo.feature.exercise

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Le rythme de l'enfant sur le tambour : quels coups s'entendent, et quand il s'est arrêté. [onRest] reçoit vrai s'il a tapé en rafale. */
internal class Drumming(private val scope: CoroutineScope, private val onRest: (hurried: Boolean) -> Unit) {
    private var sounding: Job? = null
    private var resting: Job? = null
    private var hurried = false

    /** Un coup de tambour. Faux s'il suit le précédent de si près qu'aucune syllabe ne s'entendrait : il ne compte pas, et ce qui est fait en rafale ne gagne jamais. */
    fun isHeard(): Boolean {
        resting?.cancel()
        resting = scope.launch {
            delay(REST_MS)
            onRest(hurried)
        }
        if (sounding?.isActive == true) {
            hurried = true
            return false
        }
        sounding = scope.launch { delay(BEAT_MS) }
        return true
    }

    /** Le mot se reprend depuis le début. */
    fun startsOver() {
        resting?.cancel()
        hurried = false
    }

    companion object {
        /** Deux coups plus rapprochés ne laissent pas entendre une syllabe. */
        const val BEAT_MS = 250L

        /** Le tambour se tait : l'enfant a fini. Assez long pour qu'un coup de trop arrive avant. */
        const val REST_MS = 900L
    }
}

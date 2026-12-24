package com.ivanherboch.klemo.voice

/** Ce que Léo fait quand l'enfant touche encore la même chose. */
enum class Again {
    /** Il la dit. */
    SAY,

    /** Il l'a assez dite : il montre plutôt la suite, une fois. */
    MOVE_ON,

    /** Il se tait : il est en train de la dire, ou il vient de montrer la suite. */
    HUSH,
}

/**
 * Un doigt qui tape dix fois au même endroit n'entend pas « gé, gé, gé, gé » : une chose commencée se dit jusqu'au bout, elle se réécoute [MOST_TIMES] fois
 * en tout, puis Léo montre où continuer. Après [QUIET_MS] sans la toucher, ou dès qu'autre chose se dit, tout recommence.
 */
class Echo(private val clockMs: () -> Long = System::currentTimeMillis) {
    private var last: Any? = null
    private var times = 0
    private var touchedAt = 0L

    /** L'écran vient de dire [what] de lui-même : cela compte pour une fois. */
    fun said(what: Any) {
        last = what
        times = 1
        touchedAt = clockMs()
    }

    /** L'enfant touche [what] ; [speaking] : Léo n'a pas fini de parler. Ce qu'il disait d'autre s'arrête. */
    fun ask(what: Any, speaking: Boolean): Again {
        val now = clockMs()
        val quiet = now - touchedAt >= QUIET_MS
        touchedAt = now
        if (what == last && speaking) return Again.HUSH
        if (what != last || quiet) {
            last = what
            times = 1
            return Again.SAY
        }
        times++
        return when {
            times <= MOST_TIMES -> Again.SAY
            times == MOST_TIMES + 1 -> Again.MOVE_ON
            else -> Again.HUSH
        }
    }

    /** Léo est encore en train de dire [what]. */
    fun isSaying(what: Any, speaking: Boolean): Boolean = speaking && what == last

    fun forget() {
        last = null
    }

    companion object {
        const val MOST_TIMES = 3
        const val QUIET_MS = 8_000L
    }
}

package com.ivanherboch.klemo.feature.exercise

/** Pour `GameHistory` : comment l'enfant vit l'exercice en cours, ce que son résultat ne dit pas. */
internal class Attention(private val clockMs: () -> Long) {
    private var readyAt: Long? = null
    private var earlyAt: Long? = null
    private var waited: Long? = null
    private var early = 0
    private var again = 0
    private var reminders = 0
    private var words = emptyList<String>()

    /** La consigne, d'un bout à l'autre : « Un lama, une vache. Touche… ». */
    val asked: String
        get() = words.zipWithNext { said, next ->
            val pause = when {
                said.last() in ".!?:" -> " "
                next.first().isUpperCase() -> ". "
                said.first().isUpperCase() -> " "
                else -> ", "
            }
            pause + next
        }.joinToString("", prefix = words.firstOrNull().orEmpty())

    /** Un autre exercice arrive à l'écran. */
    fun starts() {
        readyAt = null
        // Le doigt encore posé sur l'exercice d'avant ne compte pas.
        earlyAt = clockMs()
        waited = null
        early = 0
        again = 0
        reminders = 0
        words = emptyList()
    }

    /** Léo donne la consigne : ce qu'il dit, à mesure. Redite, elle ne compte que si elle va plus loin que la première fois. */
    fun isAsked(): (String) -> Unit {
        var heard = emptyList<String>()
        return { text ->
            if (text.isNotEmpty()) heard = heard + text
            if (heard.size > words.size) words = heard
        }
    }

    /** Léo a fini la consigne : l'enfant peut répondre. */
    fun isReady() {
        if (readyAt == null) readyAt = clockMs()
    }

    /** De retour après une absence, il réécoute la consigne : elle ne compte pas dans le temps de réflexion. */
    fun isBack() {
        if (waited == null) readyAt = null
    }

    /** Son doigt touche l'écran, ou y glisse : trop tôt si Léo parle encore, sinon il a fini de réfléchir. */
    fun touches() {
        val now = clockMs()
        val ready = readyAt
        when {
            ready == null -> {
                if (earlyAt.let { it == null || now - it > ONE_TOUCH_MS }) early++
                earlyAt = now
            }
            waited == null -> waited = now - ready
        }
    }

    /** Il redemande la consigne. */
    fun asksAgain() {
        again++
    }

    /** Il ne faisait rien : Léo a redonné la consigne de lui-même. */
    fun isReminded() {
        reminders++
    }

    /** Sans temps de réflexion s'il n'a rien touché. */
    fun told(): Map<String, Any> = mapOf("early" to early, "again" to again, "reminders" to reminders) + waited?.let { mapOf("waitedMs" to it) }.orEmpty()

    private companion object {
        /** Un doigt qui glisse ou qui tapote ne compte qu'une fois. */
        const val ONE_TOUCH_MS = 500L
    }
}

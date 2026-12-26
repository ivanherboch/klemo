package com.ivanherboch.klemo.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Ce que Léo dit sur un écran : une seule chose à la fois, et jamais « gé, gé, gé, gé » ([Echo]). Chaque écran qui parle a la sienne.
 * [onHush] : ce qui s'éteint quand Léo passe à autre chose (la syllabe éclairée, la main qui montre la suite…).
 */
class Talk(
    private val voice: Voice,
    private val scope: CoroutineScope,
    clockMs: () -> Long = System::currentTimeMillis,
    private val onHush: () -> Unit = {},
) {
    private val echo = Echo(clockMs)
    private var job: Job? = null

    /** Léo n'a pas fini. */
    val isBusy: Boolean get() = job?.isActive == true || voice.speaking.value

    /** Dit [text], à la place de ce que Léo disait. */
    fun say(text: String) {
        hush()
        voice.say(text)
    }

    /** Enchaîne plusieurs paroles, à la place de ce que Léo disait. [prepare] : ce que l'écran change d'abord, une fois l'ancien éteint. */
    fun tell(prepare: () -> Unit = {}, words: suspend SpeechSequence.() -> Unit) {
        hush()
        prepare()
        job = scope.launch { SpeechSequence(voice).words() }
    }

    /** Léo n'enchaîne plus rien ; le mot commencé se finit. */
    fun hush() {
        job?.cancel()
        job = null
        onHush()
    }

    /** Léo se tait aussitôt. */
    fun stop() {
        hush()
        voice.stop()
    }

    /** Attend que Léo ait tout dit. */
    suspend fun awaitEnd() {
        job?.join()
        voice.awaitIdle()
    }

    // ---- L'enfant touche encore la même chose ----

    /** L'écran vient de dire [what] de lui-même : cela compte pour une fois. */
    fun said(what: Any) = echo.said(what)

    fun isSaying(what: Any): Boolean = echo.isSaying(what, isBusy)

    /** L'enfant touche encore [what] : commencé, Léo le finit ; dit plusieurs fois, il montre plutôt la suite ([moveOn]), puis se tait. */
    fun again(what: Any, moveOn: () -> Unit = {}, say: () -> Unit) = when (echo.ask(what, isBusy)) {
        Again.SAY -> say()
        Again.MOVE_ON -> moveOn()
        Again.HUSH -> Unit
    }

    /** Tout peut se redire. */
    fun forget() = echo.forget()

    /** L'enfant appuie sur le haut-parleur alors que le son de l'appareil est coupé : il revient, tout doux. Faux s'il ne l'était pas. */
    fun unmute(): Boolean {
        if (!voice.engineInfo.value.mediaVolumeZero) return false
        voice.unmute()
        echo.forget()
        return true
    }
}

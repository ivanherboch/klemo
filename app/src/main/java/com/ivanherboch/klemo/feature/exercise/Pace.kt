package com.ivanherboch.klemo.feature.exercise

import com.ivanherboch.klemo.voice.Talk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Le rythme d'une séance : quand l'écran accepte un appui, quand Léo redonne la consigne, et quand on passe à la suite. */
internal class Pace(private val scope: CoroutineScope, private val talk: Talk, private val patienceMs: () -> Long) {
    private val rests = MutableStateFlow(false)
    private val points = MutableStateFlow(false)

    /** Vrai quand l'enfant n'a plus rien touché malgré les relances : l'écran peut alors s'éteindre. */
    val resting: StateFlow<Boolean> = rests

    /** Vrai un peu avant que Léo ne reparle : l'écran montre d'abord, sans un bruit, qu'on peut le faire répéter. */
    val pointing: StateFlow<Boolean> = points

    /** Vrai juste après une erreur ou un changement d'écran : un double appui ne compte pas. */
    var isLocked = false
        private set

    private var lockJob: Job? = null
    private var idleJob: Job? = null
    private var moveJob: Job? = null

    /** Redonne la consigne ; faux s'il n'y a plus rien à attendre de l'enfant. Nul tant qu'aucune relance n'est prévue. */
    private var remind: (() -> Boolean)? = null

    fun lock(ms: Long) {
        lockJob?.cancel()
        isLocked = true
        lockJob = scope.launch {
            delay(ms)
            isLocked = false
        }
    }

    /** Si l'enfant ne fait rien pendant [patienceMs], Léo redonne la consigne, [StepSessionViewModel.IDLE_REMINDERS] fois au plus. */
    fun remindIfIdle(again: () -> Boolean) {
        idleJob?.cancel()
        remind = again
        rests.value = false
        points.value = false
        idleJob = scope.launch {
            repeat(StepSessionViewModel.IDLE_REMINDERS) {
                waitInSilence()
                points.value = false
                if (!again()) return@launch
            }
            waitInSilence()
            rests.value = true
        }
    }

    private suspend fun waitInSilence() {
        talk.awaitEnd()
        delay(patienceMs() - StepSessionViewModel.HAND_BEFORE_VOICE_MS)
        points.value = true
        delay(StepSessionViewModel.HAND_BEFORE_VOICE_MS)
    }

    /** L'enfant touche l'écran : la relance repart de zéro. */
    fun isTouched() {
        remind?.let(::remindIfIdle)
    }

    /** L'application n'est plus à l'écran : la relance attend le prochain appui, ou la prochaine consigne. */
    fun sleep() {
        idleJob?.cancel()
        points.value = false
    }

    fun stopReminding() {
        idleJob?.cancel()
        remind = null
        rests.value = false
        points.value = false
    }

    /** Passe à la suite quand la voix a fini de parler, puis après [pauseMs]. */
    fun moveOnAfterSpeech(pauseMs: Long, move: () -> Unit) {
        moveJob?.cancel()
        moveJob = scope.launch {
            talk.awaitEnd()
            delay(pauseMs)
            move()
        }
    }

    /** L'enfant passe lui-même à la suite. */
    fun isMoving() {
        moveJob?.cancel()
    }

    fun cancel() {
        stopReminding()
        moveJob?.cancel()
        lockJob?.cancel()
        isLocked = false
    }
}

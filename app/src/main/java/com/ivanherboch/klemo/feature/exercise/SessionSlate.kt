package com.ivanherboch.klemo.feature.exercise

import androidx.compose.runtime.Immutable
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.InkSign
import com.ivanherboch.klemo.content.SlateReading
import com.ivanherboch.klemo.feature.slate.PatientReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** L'ardoise d'un exercice où l'on écrit. */
@Immutable
data class SlateState(
    /** Change chaque fois qu'elle s'efface. */
    val page: Int = 0,
    /** Change chaque fois que Léo y écrit le modèle ; zéro tant qu'il n'a rien montré. */
    val shows: Int = 0,
    /** Essais que Léo n'a pas reconnus. */
    val misses: Int = 0,
    /** Léo a reconnu ce qu'il attendait : l'encre devient dorée. */
    val read: Boolean = false,
) {
    /** Le modèle reste sous le doigt. */
    val stays: Boolean get() = misses >= MISSES_BEFORE_FOLLOWING

    companion object {
        /** Une fois de mémoire, une fois en repassant sur le modèle, puis on passe à la suite. */
        const val MISSES_BEFORE_FOLLOWING = 2
        const val MOST_MISSES = 3
    }
}

/** L'ardoise d'un exercice où l'on écrit : ce qu'on y voit ([state]), et la lecture de Léo, qui attend que l'enfant ait fini. */
internal class SessionSlate(private val reader: PatientReader, private val scope: CoroutineScope) {
    private val shown = MutableStateFlow(SlateState())
    val state: StateFlow<SlateState> = shown
    private var readJob: Job? = null

    /** Le lecteur se prépare pendant que Léo parle. */
    fun prepare() {
        scope.launch { reader.prepare() }
    }

    /** Un doigt se pose : l'enfant n'a pas fini, Léo attend. */
    fun waits() {
        readJob?.cancel()
    }

    /** Le doigt se lève : si l'enfant ne reprend pas, Léo lit. */
    fun read(ink: Ink, sign: InkSign, onRead: (SlateReading) -> Unit) {
        readJob?.cancel()
        readJob = scope.launch { onRead(reader.read(ink, sign)) }
    }

    /** L'enfant touche Léo pour qu'il lise sans attendre. */
    fun readNow(ink: Ink, sign: InkSign, onRead: (SlateReading) -> Unit) {
        readJob?.cancel()
        readJob = scope.launch { onRead(reader.readNow(ink, sign)) }
    }

    /** Vrai si Léo reconnaît [sign] : l'encre devient dorée. À l'envers, il remontre une fois ; ensuite, il accepte. */
    fun accepts(reading: SlateReading, sign: InkSign): Boolean {
        val seen = reading as? SlateReading.Sign
        if (seen?.sign != sign || seen.mirrored && shown.value.misses == 0) return false
        shown.update { it.copy(read = true) }
        return true
    }

    /** L'ardoise s'efface, et Léo y écrit le modèle : plus rien à lire. */
    fun showModel(misses: Int = shown.value.misses) {
        readJob?.cancel()
        shown.update { it.copy(page = it.page + 1, shows = it.shows + 1, misses = misses) }
    }

    fun clear() {
        readJob?.cancel()
        shown.value = SlateState()
    }
}

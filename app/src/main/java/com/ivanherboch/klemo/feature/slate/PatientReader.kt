package com.ivanherboch.klemo.feature.slate

import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.InkReader
import com.ivanherboch.klemo.content.InkSign
import com.ivanherboch.klemo.content.SlateReading
import com.ivanherboch.klemo.content.extent
import com.ivanherboch.klemo.content.guess
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Léo laisse l'enfant finir, puis lit. Le même sur l'ardoise magique et dans les exercices ; le modèle n'est chargé qu'une fois, au premier besoin. */
class PatientReader(private val background: CoroutineContext = Dispatchers.Default, load: () -> InkReader) {
    private val reader by lazy(load)

    /** Charge le modèle d'avance, pendant que Léo parle. */
    suspend fun prepare() {
        withContext(background) { reader }
    }

    /** Lit tout de suite. */
    suspend fun readNow(ink: Ink, expected: InkSign?): SlateReading = withContext(background) { reader.guess(ink, expected) }.reading

    /** Le doigt vient de se lever : lit quand l'enfant a sans doute fini. À annuler dès qu'un doigt se repose. */
    suspend fun read(ink: Ink, expected: InkSign?): SlateReading {
        delay(SHORT_REST_MS)
        val guess = withContext(background) { reader.guess(ink, expected) }
        val rest = when {
            guess.settled -> SHORT_REST_MS
            // On attendait un L et on voit un I : la suite arrive sans doute.
            expected != null && (guess.reading as? SlateReading.Sign)?.sign != expected -> LONGEST_REST_MS
            else -> LONG_REST_MS
        }
        delay(rest - SHORT_REST_MS)
        return guess.reading
    }

    companion object {
        /** Un petit enfant s'arrête souvent entre deux traits : Léo n'attend peu que devant un signe bien fini. */
        const val SHORT_REST_MS = 900L
        const val LONG_REST_MS = 2_400L
        const val LONGEST_REST_MS = 4_000L
    }
}

/** En parts de la largeur de l'ardoise : un point posé n'est pas une lettre. */
private const val TOO_SMALL = 0.08f

/** L'enfant a vraiment écrit quelque chose. */
internal val Ink.isWritten: Boolean get() = extent() >= TOO_SMALL

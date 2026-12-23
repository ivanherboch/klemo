package com.ivanherboch.klemo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.ivanherboch.klemo.content.WordEntry
import kotlinx.coroutines.delay

/** Éclairage bref : la valeur s'efface toute seule après [holdMs]. Repart de zéro quand [key] change. */
@Composable
fun <T : Any> rememberFlash(key: Any?, holdMs: Long, enabled: Boolean = true): MutableState<T?> {
    val flash = remember(key) { mutableStateOf<T?>(null) }
    LaunchedEffect(flash, flash.value, enabled) {
        if (enabled && flash.value != null) {
            delay(holdMs)
            flash.value = null
        }
    }
    return flash
}

/** Syllabe à illuminer dans un mot : d'abord celle que Léo lit, puis celle que l'enfant touche, puis l'onde de découverte. */
@Stable
class SyllableSpotlight internal constructor(tapped: MutableState<Int?>, reading: State<Int?>) {
    internal var tapped by tapped
    internal var wave by mutableStateOf<Int?>(null)
    private val reading by reading

    val index: Int? get() = reading?.takeIf { it >= 0 } ?: tapped ?: wave

    /** Léo lit le mot entier : toutes les syllabes s'illuminent ensemble. */
    val wholeWord: Boolean get() = reading?.let { it < 0 } == true

    fun tap(index: Int) {
        wave = null
        tapped = index
    }

    fun stopWave() {
        wave = null
    }
}

/**
 * Éclairage des syllabes de [word]. Après [waveDelayMs], une onde silencieuse les parcourt une fois pour montrer que
 * chacune se touche ; [discover] la désactive quand les syllabes ne répondent pas.
 */
@Composable
fun rememberSyllableSpotlight(
    word: WordEntry?,
    key: Any?,
    readingIndex: Int?,
    holdMs: Long,
    waveDelayMs: Long,
    discover: Boolean,
): SyllableSpotlight {
    val tapped = rememberFlash<Int>(key, holdMs)
    val reading = rememberUpdatedState(readingIndex)
    val spotlight = remember(key) { SyllableSpotlight(tapped, reading) }
    val animations = rememberAnimationsEnabled()
    LaunchedEffect(key, animations) {
        if (animations && discover && word != null && word.syllables.size >= 2 && readingIndex == null) {
            delay(waveDelayMs)
            for (index in word.syllables.indices) {
                if (spotlight.tapped != null) break
                spotlight.wave = index
                delay(WAVE_STEP_MS)
            }
            spotlight.wave = null
        }
    }
    return spotlight
}

private const val WAVE_STEP_MS = 260L

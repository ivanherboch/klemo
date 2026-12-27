package com.ivanherboch.klemo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.ivanherboch.klemo.content.StrokePoint
import com.ivanherboch.klemo.content.StrokeTrack

/** Ce qu'un geste vient de faire. */
internal enum class TraceStep { NOTHING, MOVED, STROKE_DONE, ALL_DONE }

/** Les tolérances d'un doigt d'enfant, en parts de l'ardoise. [reach] : écart accepté ; [bridge] : morceau raté que l'on peut rattraper ; [end] : fin de trait donnée. */
internal class TraceTolerance(val reach: Float, val bridge: Float, val end: Float)

/**
 * Où en est un tracé. [goal] est l'endroit atteint par l'enfant ; [ink], l'encre dessinée, le rejoint en glissant.
 * Les deux se comptent en distance depuis le début du premier trait. Seul le dessin les lit : un doigt qui avance ne recompose rien.
 */
internal class Tracing(strokes: List<List<StrokePoint>>, done: Boolean) {
    val tracks = strokes.map(::StrokeTrack)
    private val starts = tracks.runningFold(0f) { sum, track -> sum + track.length }

    var stroke by mutableIntStateOf(if (done) tracks.size else 0)
        private set
    private var reached by mutableFloatStateOf(0f)
    var ink by mutableFloatStateOf(if (done) starts.last() else 0f)
        private set

    val goal: Float get() = starts[stroke] + reached
    val active: StrokeTrack? get() = tracks.getOrNull(stroke)

    /** Encre déjà posée sur un trait ; négative tant qu'il n'est pas commencé. */
    fun inkOn(index: Int): Float = ink - starts[index]

    /** Le doigt se pose : levé au bas d'un « p », il peut repartir du haut, là où la lettre continue, sans remonter la jambe. Ailleurs, il reprend où il s'est arrêté. */
    fun land(finger: StrokePoint, tolerance: TraceTolerance) {
        active?.resume(reached, finger, tolerance.reach)?.let { reached = it }
    }

    /** Le doigt glisse. */
    fun follow(finger: StrokePoint, tolerance: TraceTolerance): TraceStep {
        val track = active ?: return TraceStep.NOTHING
        val distance = track.follow(reached, finger, tolerance.reach, tolerance.bridge) ?: return TraceStep.NOTHING
        return moveTo(distance, tolerance.end)
    }

    /** Le doigt se lève juste avant le bout : le trait commencé se finit tout seul. */
    fun lift(tolerance: TraceTolerance): TraceStep = if (reached > 0f) moveTo(reached, tolerance.reach) else TraceStep.NOTHING

    /** Un appui près du point orange fait un quart du trait. */
    fun tap(tolerance: TraceTolerance): TraceStep = active?.let { moveTo(reached + it.length / TAPS, tolerance.end) } ?: TraceStep.NOTHING

    fun finish() {
        stroke = tracks.size
        reached = 0f
    }

    private fun moveTo(distance: Float, end: Float): TraceStep {
        val track = active ?: return TraceStep.NOTHING
        if (track.length - distance > end) {
            if (distance <= reached) return TraceStep.NOTHING
            reached = distance
            return TraceStep.MOVED
        }
        stroke++
        reached = 0f
        return if (stroke == tracks.size) TraceStep.ALL_DONE else TraceStep.STROKE_DONE
    }

    /** L'encre avance d'au plus [step] vers l'enfant. */
    fun pour(step: Float) {
        ink = minOf(goal, ink + step)
    }

    private companion object {
        const val TAPS = 4
    }
}

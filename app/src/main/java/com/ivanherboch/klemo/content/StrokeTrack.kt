package com.ivanherboch.klemo.content

import kotlin.math.hypot

/**
 * Un trait mesuré en distance parcourue, de 0 à [length] : l'encre y suit le doigt en continu, sans sauter de repère en repère.
 * Les distances sont en parts de l'ardoise, qui est carrée : 1 = toute sa largeur.
 *
 * Pur Kotlin, zéro dépendance Android.
 */
class StrokeTrack(val points: List<StrokePoint>) {
    /** Distance du départ à chaque point. */
    private val marks = FloatArray(points.size).also { marks ->
        for (i in 1 until points.size) marks[i] = marks[i - 1] + gap(points[i - 1], points[i])
    }

    val length: Float = marks.last()

    /** Un point à toucher, pas un trait à suivre. */
    val isDot: Boolean = length < DOT_LENGTH

    /** Nombre de points du trait déjà passés à cette [distance]. */
    fun passed(distance: Float): Int = marks.count { it <= distance }

    fun at(distance: Float): StrokePoint {
        val next = marks.indexOfFirst { it > distance }
        if (next < 0) return points.last()
        if (next == 0) return points.first()
        return between(next, ((distance - marks[next - 1]) / (marks[next] - marks[next - 1])))
    }

    /**
     * Où en est l'encre, partie de [from], quand le doigt est en [finger] : au plus près de lui, jamais en arrière. Nul si le doigt est à plus de [reach] du trait.
     * On avance sans quitter le trait, dont aucun morceau franchi n'est à plus de [bridge] du doigt : ni raccourci à travers une boucle, ni départ à l'envers.
     */
    fun follow(from: Float, finger: StrokePoint, reach: Float, bridge: Float): Float? {
        var best = from
        var bestGap = gap(at(from), finger)
        if (bestGap > bridge) return null
        var closing = true
        for (next in passed(from).coerceAtLeast(1) until points.size) {
            val (distance, away) = nearest(next, from, finger)
            // Plus loin sur le trait, il faut être nettement plus près : un doigt qui tremble ne saute pas de l'autre côté d'un angle.
            if (away < bestGap - (if (closing) SAME else CLEARLY_CLOSER)) {
                best = distance
                bestGap = away
                closing = true
            } else if (away > bestGap + SAME) {
                closing = false
            }
            if (gap(points[next], finger) > bridge) break
        }
        return best.takeIf { bestGap <= reach }
    }

    /**
     * Les demi-tours où le crayon revient sur ses pas, comme sur la jambe d'un « p » ou d'un « h » : du demi-tour à l'endroit où il quitte le chemin de l'aller.
     * Les plus courts n'y sont pas : personne ne lève le doigt pour si peu.
     */
    private val returns: List<ClosedFloatingPointRange<Float>> by lazy(LazyThreadSafetyMode.NONE) {
        (1 until points.lastIndex).filter(::isTurn).mapNotNull { turn ->
            val at = marks[turn]
            val back = generateSequence(STEP) { it + STEP }.takeWhile { it <= at && at + it <= length && gap(at(at - it), at(at + it)) <= SAME_PATH }.lastOrNull() ?: 0f
            (at..at + back).takeIf { back >= WORTH_LIFTING }
        }
    }

    private fun isTurn(i: Int): Boolean {
        val (a, b, c) = Triple(points[i - 1], points[i], points[i + 1])
        return (b.x - a.x) * (c.x - b.x) + (b.y - a.y) * (c.y - b.y) < -0.9f * gap(a, b) * gap(b, c)
    }

    /** Le crayon, levé à un demi-tour (à [reach] près), se repose en [finger], là où il quitterait le chemin déjà tracé : il y reprend. Nul sinon. */
    fun resume(from: Float, finger: StrokePoint, reach: Float): Float? =
        returns.firstOrNull { from >= it.start - reach && from < it.endInclusive && gap(at(it.endInclusive), finger) <= reach }?.endInclusive

    /** Le point le plus proche du doigt sur le segment qui arrive en [next], après [from] : sa distance sur le trait, et son écart avec le doigt. */
    private fun nearest(next: Int, from: Float, finger: StrokePoint): Pair<Float, Float> {
        val a = points[next - 1]
        val b = points[next]
        val size = marks[next] - marks[next - 1]
        if (size == 0f) return marks[next] to gap(b, finger)
        val along = ((finger.x - a.x) * (b.x - a.x) + (finger.y - a.y) * (b.y - a.y)) / size
        val distance = (marks[next - 1] + along).coerceIn(maxOf(from, marks[next - 1]), marks[next])
        return distance to gap(between(next, (distance - marks[next - 1]) / size), finger)
    }

    private fun between(next: Int, share: Float): StrokePoint {
        val a = points[next - 1]
        val b = points[next]
        return StrokePoint(a.x + (b.x - a.x) * share, a.y + (b.y - a.y) * share)
    }

    private fun gap(a: StrokePoint, b: StrokePoint): Float = hypot(a.x - b.x, a.y - b.y)

    private companion object {
        const val DOT_LENGTH = 0.02f
        const val SAME = 0.0001f
        const val CLEARLY_CLOSER = 0.03f
        const val STEP = 0.01f
        const val SAME_PATH = 0.012f
        const val WORTH_LIFTING = 0.1f
    }
}

package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.CursiveStrokes
import com.ivanherboch.klemo.content.StrokePoint
import com.ivanherboch.klemo.content.StrokeTrack
import com.ivanherboch.klemo.ui.TraceStep
import com.ivanherboch.klemo.ui.TraceTolerance
import com.ivanherboch.klemo.ui.Tracing
import kotlin.math.hypot
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** La cursive sur un cahier Séyès : chaque lettre à sa hauteur, et un doigt d'enfant qui tourne trop tôt, trop tard, ou se lève en route. */
class CursiveSeyesTest {
    private val slate = 340f
    private val tolerance = TraceTolerance(reach = 48f / slate, bridge = (72f / slate).coerceAtMost(0.2f), end = 24f / slate)

    private fun strokes(letter: String) = CursiveStrokes.modelFor(letter).strokes
    private fun gap(a: StrokePoint, b: StrokePoint) = hypot(a.x - b.x, a.y - b.y)
    private fun StrokeTrack.walk(from: Float = 0f, to: Float = length) = generateSequence(from) { it + 2f / slate }.takeWhile { it < to }.map(::at).toList() + at(to)

    /** Hauteur du corps de la lettre, sans son point ni son accent, en interlignes au-dessus et en dessous de la ligne. */
    private fun heights(letter: String): Pair<Float, Float> = CursiveStrokes.modelFor(letter).let { model ->
        val body = model.strokes.first()
        (model.ground - body.minOf { it.y }) / model.interline to (body.maxOf { it.y } - model.ground) / model.interline
    }

    /** Programme et livrets du CP : trois interlignes pour les boucles, deux pour « d » et « t » (« on remonte jusqu'au deuxième interligne »), un pour les autres. */
    @Test
    fun everyLetterHasItsHeightOnTheNotebook() {
        for (letter in 'a'..'z') {
            val (above, below) = heights("$letter")
            val up = if (letter in "bfhkl") 3 else if (letter in "dt") 2 else 1
            val down = if (letter in "fgjpqyz") 2 else 0
            assertEquals("« $letter » au-dessus : $above", up, above.roundToInt())
            assertTrue("« $letter » touche sa ligne : $above", above in up - 0.15f..up + 0.15f)
            assertEquals("« $letter » en dessous : $below", down, below.roundToInt())
        }
    }

    /** Le « o » se ferme, puis finit par sa petite boucle, qui repart en haut à droite. */
    @Test
    fun theRoundOEndsWithItsLittleLoop() {
        val model = CursiveStrokes.modelFor("o")
        val path = model.strokes.single()
        val closing = path.indices.last { gap(path[it], path.first()) < 0.03f }
        val loop = path.drop(closing)
        assertTrue("Elle passe par la gauche", loop.minOf { it.x } < path.first().x - 0.1f)
        assertTrue("Elle reste en haut du rond", loop.maxOf { it.y } < model.ground - model.interline * 0.5f)
        assertEquals("Elle finit à droite", path.maxOf { it.x }, path.last().x, 0.0001f)
        assertTrue(model.ground - path.last().y > model.interline * 0.8f)
        for (pair in listOf("ou", "on")) assertEquals("« $pair » s'écrit sans lever le crayon", 1, strokes(pair).size)
    }

    private fun turns(track: StrokeTrack): List<StrokePoint> = track.points.windowed(3).filter { (a, b, c) ->
        (b.x - a.x) * (c.x - b.x) + (b.y - a.y) * (c.y - b.y) < -0.5f * gap(a, b) * gap(b, c)
    }.map { it[1] }

    /** À un demi-tour, un doigt repart souvent un peu avant le bout, ou un peu après : la lettre continue. */
    @Test
    fun aFingerThatTurnsTooEarlyOrTooLateGoesOn() {
        for (letter in ('a'..'z').map { "$it" }) for (off in listOf(-24f, -12f, 12f, 24f)) {
            val tracing = Tracing(strokes(letter), done = false)
            for (track in tracing.tracks) {
                val turns = turns(track)
                val path = track.walk().mapNotNull { point ->
                    val turn = turns.minByOrNull { gap(it, point) }
                    val close = turn?.let { gap(it, point) } ?: 1f
                    when {
                        turn == null || off < 0 && close > -off / slate || off > 0 && close > 2f / slate -> point
                        // Trop tôt : le bout n'est jamais touché. Trop tard : le doigt continue tout droit, puis revient.
                        off < 0 -> null
                        else -> StrokePoint(turn.x, turn.y + off / slate)
                    }
                }
                for (finger in path) if (tracing.active === track) tracing.follow(finger, tolerance)
                if (tracing.active === track) tracing.lift(tolerance)
                assertFalse("« $letter », demi-tour à $off dp : trait non fini", tracing.active === track)
            }
        }
    }

    /** Un doigt qui se lève au milieu d'une boucle reprend où il en était. */
    @Test
    fun aFingerLiftedHalfwayResumesWhereItWas() {
        for (letter in listOf("e", "f", "k", "l", "z", "o", "g")) {
            val tracing = Tracing(strokes(letter), done = false)
            val track = tracing.tracks.first()
            for (part in 1..3) {
                for (finger in track.walk(track.length * (part - 1) / 4, track.length * part / 4)) tracing.follow(finger, tolerance)
                val reached = tracing.goal
                assertEquals(TraceStep.NOTHING, tracing.lift(tolerance))
                tracing.land(track.at(reached), tolerance)
                assertEquals("« $letter » : rien n'est perdu", reached, tracing.goal, 0.0001f)
            }
            track.walk(track.length * 3 / 4).forEach { if (tracing.active === track) tracing.follow(it, tolerance) }
            assertFalse("« $letter »", tracing.active === track)
        }
    }

    /** La jambe du « p » descend ; à l'école, on peut lever le crayon et repartir du haut. Pas avant d'être arrivé en bas. */
    @Test
    fun aLegIsNotClimbedAgainWhenThePencilIsLifted() {
        for (letter in listOf("p", "h", "k", "m", "n")) {
            val track = StrokeTrack(strokes(letter).first())
            val bottom = turns(track).first()
            val down = generateSequence(0f) { it + 0.005f }.first { gap(track.at(it), bottom) < 0.006f }
            val again = generateSequence(down) { it + 0.01f }.takeWhile { it < track.length }.firstNotNullOfOrNull { track.resume(down, track.at(it), 0.02f) }
            assertNotNull("« $letter » : on repart plus haut", again)
            assertTrue(track.at(again!!).y < bottom.y - 0.05f)
            assertNull("« $letter » : la jambe d'abord", track.resume(down * 0.5f, track.at(again), 0.02f))
        }
        assertNull("Dans un rond, rien à reprendre", StrokeTrack(strokes("o").first()).run { resume(length / 2, at(length * 0.8f), tolerance.reach) })
    }

    /** Ni à l'envers, ni en coupant à travers une boucle. */
    @Test
    fun neitherBackwardsNorAcrossALoop() {
        for (letter in listOf("e", "f", "k", "z", "l", "o")) {
            val backwards = Tracing(strokes(letter), done = false)
            val track = backwards.tracks.first()
            for (finger in track.walk().reversed().dropLast((track.length * slate / 8).toInt())) backwards.follow(finger, tolerance)
            // Remonter la jambe d'un « f » ressemble à monter sa boucle : l'encre avance un peu, puis attend.
            assertTrue("« $letter » à l'envers : ${(100 * backwards.goal / track.length).toInt()} %", backwards.active === track && backwards.goal < track.length * 0.5f)
        }
        for (letter in listOf("f", "k", "l", "h", "b")) {
            val tracing = Tracing(strokes(letter), done = false)
            val track = tracing.tracks.first()
            // Du bas de l'élan droit au croisement, puis à la fin : sans monter dans la boucle.
            val crossing = track.points.first().let { StrokePoint(it.x + 0.12f, it.y - 0.12f) }
            for (i in 0..60) tracing.follow(StrokePoint(track.points.first().x + (crossing.x - track.points.first().x) * i / 60, track.points.first().y + (crossing.y - track.points.first().y) * i / 60), tolerance)
            for (i in 0..60) tracing.follow(StrokePoint(crossing.x + (track.points.last().x - crossing.x) * i / 60, crossing.y + (track.points.last().y - crossing.y) * i / 60), tolerance)
            assertTrue("« $letter » sans sa boucle : ${(100 * tracing.goal / track.length).toInt()} %", tracing.active === track && tracing.goal < track.length * 0.5f)
        }
    }
}

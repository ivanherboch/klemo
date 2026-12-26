package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.CursiveStrokes
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.Line
import com.ivanherboch.klemo.content.StrokePoint
import com.ivanherboch.klemo.content.StrokeTrack
import com.ivanherboch.klemo.ui.TraceStep
import com.ivanherboch.klemo.ui.TraceTolerance
import com.ivanherboch.klemo.ui.Tracing
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** L'encre suit le doigt en continu : ni saut, ni avance, ni blocage, pour tout ce qui se trace. */
class TraceFluideTest {
    private val signs = ('a'..'z').map { "$it" } + listOf("é", "è", "ê", "ç", "ou", "ch", "on", "gn")
    private val models = (signs + (1..9).map { "$it" } + Line.entries.map { it.sign }).associateWith(LetterStrokes::strokesFor) +
        (signs + listOf("ss", "ll", "qu", "ph")).associate { "$it cursif" to CursiveStrokes.modelFor(it).strokes }

    private val String.isCursive get() = endsWith("cursif")

    /** Petit téléphone, téléphone, tablette : la largeur de l'ardoise, en dp. */
    private val slates = listOf(280f, 340f, 620f)

    /** Les mêmes tolérances que l'ardoise, pour une largeur en dp. */
    private fun tolerance(slate: Float) = TraceTolerance(reach = 48f / slate, bridge = (72f / slate).coerceAtMost(0.2f), end = 24f / slate)

    private fun gap(a: StrokePoint, b: StrokePoint) = hypot(a.x - b.x, a.y - b.y)

    /** Le chemin d'un doigt qui suit le trait de [step] en [step]. */
    private fun StrokeTrack.walk(step: Float) = generateSequence(0f) { it + step }.takeWhile { it < length }.map(::at).toList() + at(length)

    /** Le doigt parcourt [path] ; rend le plus grand bond de l'encre et l'état du tracé. */
    private fun Tracing.run(path: List<StrokePoint>, slate: Float, check: (StrokePoint) -> Unit = {}): Pair<Float, TraceStep> {
        var jump = 0f
        for (finger in path) {
            val before = goal
            val step = follow(finger, tolerance(slate))
            jump = maxOf(jump, goal - before)
            if (step == TraceStep.STROKE_DONE || step == TraceStep.ALL_DONE) return jump to step
            check(finger)
        }
        return jump to lift(tolerance(slate))
    }

    @Test
    fun inkStaysUnderACarefulFinger() {
        for (slate in slates) for ((sign, strokes) in models) {
            val tracing = Tracing(strokes, done = false)
            val steps = tracing.tracks.mapIndexed { i, track ->
                val (jump, step) = tracing.run(track.walk(2f / slate), slate) { finger ->
                    val tip = track.at(tracing.goal - tracing.tracks.take(i).map { it.length }.sum())
                    assertTrue("« $sign », trait $i, ardoise $slate : l'encre est à ${gap(tip, finger) * slate} dp du doigt", gap(tip, finger) * slate < if (sign.isCursive) 9f else 4f)
                }
                assertTrue("« $sign », trait $i, ardoise $slate : bond de ${jump * slate} dp", jump * slate <= 27f)
                step
            }
            assertEquals("« $sign », ardoise $slate", List(steps.size - 1) { TraceStep.STROKE_DONE } + TraceStep.ALL_DONE, steps)
        }
    }

    /** Un doigt de quatre ans : il s'écarte de 22 dp du trait, par vagues. La cursive vient en grande section, sur des lettres plus petites : 14 dp. Au-delà, l'encre attend, et l'enfant repart du point orange. */
    @Test
    fun aShakyFingerFinishesEveryLetter() {
        for (slate in slates) for ((sign, strokes) in models) for (seed in 0 until 5) {
            val rng = Random(seed)
            val wobble = (if (sign.isCursive) 14f else 22f) / slate
            val tracing = Tracing(strokes, done = false)
            for (track in tracing.tracks) {
                val phase = rng.nextFloat() * 6f
                val path = track.walk(3f / slate).mapIndexed { i, p -> StrokePoint(p.x + wobble * sin(phase + i / 7f), p.y + wobble * cos(phase * 2 + i / 9f)) }
                val (_, step) = tracing.run(path, slate)
                assertTrue("« $sign », ardoise $slate, doigt $seed : trait non fini", step == TraceStep.STROKE_DONE || step == TraceStep.ALL_DONE)
            }
            assertNull(tracing.active)
        }
    }

    /** Il se lève un peu trop tôt : le trait commencé se finit tout seul. S'il se lève au milieu, rien n'est donné. */
    @Test
    fun liftingJustBeforeTheEndFinishesTheStroke() {
        val slate = 340f
        for ((missing, expected) in listOf(40f to TraceStep.STROKE_DONE, 90f to TraceStep.NOTHING)) {
            val tracing = Tracing(LetterStrokes.strokesFor("t"), done = false)
            val path = tracing.tracks.first().walk(2f / slate)
            assertEquals("$missing dp avant la fin", expected, tracing.run(path.dropLast((missing / 2).toInt()), slate).second)
        }
    }

    @Test
    fun theWrongWayRoundDoesNotCount() {
        val slate = 340f
        for (sign in listOf("o", "c", Line.CIRCLE.sign)) {
            val tracing = Tracing(LetterStrokes.strokesFor(sign), done = false)
            val track = tracing.tracks.first()
            for (finger in track.walk(2f / slate).reversed().dropLast((track.length * slate / 4).toInt())) tracing.follow(finger, tolerance(slate))
            assertTrue("« $sign » à l'envers : ${tracing.goal * slate} dp d'encre", tracing.goal * slate < 60f)
            assertTrue(tracing.active === track)
        }
    }

    @Test
    fun aFarFingerNeverMovesTheInkAndNothingGoesBack() {
        val track = StrokeTrack(LetterStrokes.strokesFor("i").first())
        val t = tolerance(340f)
        assertNull(track.follow(0f, StrokePoint(0.1f, 0.2f), t.reach, t.bridge))
        assertNull("Le bas du trait avant le haut", track.follow(0f, track.at(track.length * 0.8f), t.reach, t.bridge))
        assertEquals("Le doigt qui remonte ne retire rien", 0.3f, track.follow(0.3f, track.at(0.2f), t.reach, t.bridge)!!, 0.0001f)
    }

    /** L'encre dessinée rejoint l'enfant sans le dépasser. */
    @Test
    fun inkGlidesToTheChild() {
        val tracing = Tracing(LetterStrokes.strokesFor("l"), done = false)
        assertEquals(TraceStep.MOVED, tracing.tap(tolerance(340f)))
        assertEquals(0f, tracing.ink)
        tracing.pour(0.05f)
        assertEquals(0.05f, tracing.ink, 0.0001f)
        repeat(20) { tracing.pour(0.05f) }
        assertEquals(tracing.goal, tracing.ink)
        repeat(3) { tracing.tap(tolerance(340f)) }
        assertNull("Quatre appuis font un trait", tracing.active)
    }

    /** Aucun angle visible dans un rond, une boucle ou le ventre d'une lettre. */
    @Test
    fun curvesLookRound() {
        for (sign in listOf("o", "c", "s", "3", "8", Line.CIRCLE.sign, Line.LOOPS.sign)) {
            val points = LetterStrokes.strokesFor(sign).first()
            val turns = points.zipWithNext { a, b -> Math.toDegrees(atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())) }
                .zipWithNext { a, b -> abs((b - a + 540) % 360 - 180) }
            // Le « 3 » et le « 8 » ont un creux ou un croisement : une seule cassure franche, et c'est la leur.
            val sharp = turns.count { it > 12 }
            assertTrue("« $sign » : $sharp cassures, jusqu'à ${turns.max()}°", sharp <= if (sign == "3") 1 else 0)
        }
    }
}

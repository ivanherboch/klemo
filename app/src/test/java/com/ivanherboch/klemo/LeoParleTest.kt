package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.rhythm
import com.ivanherboch.klemo.ui.Performance
import com.ivanherboch.klemo.ui.hit
import com.ivanherboch.klemo.ui.mouthAt
import com.ivanherboch.klemo.voice.LipShape
import com.ivanherboch.klemo.voice.Lips
import com.ivanherboch.klemo.voice.Recordings
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ce que Léo dit et ce qu'il joue se voit : ses lèvres suivent la voix, ses pattes suivent la musique. */
class LeoParleTest {
    // ---- Les lèvres ----

    /** Un son sans ses lèvres, ou des lèvres décalées d'un son, et Léo articulerait autre chose que ce qu'il dit. */
    @Test
    fun everyRecordingHasItsLips() {
        val all = RecordedVoice.index.values.distinct().sortedBy { it.rank }
        assertEquals("Un son, une piste", all.size, RecordedVoice.tracks.count)
        for (recording in all) {
            val packets = Recordings.packetsOf(RecordedVoice.sounds.copyOfRange(recording.start, recording.start + recording.size)).size
            // Lue plus loin que le son, la piste n'a plus rien à dire ; lue juste, elle parle.
            val steps = RecordedVoice.tracks.read(recording.rank, packets + 40)
            assertTrue("La piste ${recording.rank} dépasse son enregistrement", steps.drop(packets).all { it.toInt() == 0 })
            assertTrue("La piste ${recording.rank} est muette", steps.count { it.toInt() != 0 } >= 3)
        }
    }

    /** Les formes d'une phrase, l'une après l'autre, sans les répétitions. */
    private fun shapes(text: String): List<LipShape> {
        val lips = RecordedVoice.recordings.speech(text)!!.lips
        return (0 until lips.size).map { lips[it] }.fold(emptyList()) { seen, shape -> if (seen.lastOrNull() == shape) seen else seen + shape }
    }

    private fun assertInOrder(text: String, vararg expected: LipShape) {
        val seen = shapes(text)
        var at = 0
        for (shape in seen) if (at < expected.size && shape == expected[at]) at++
        assertEquals("« $text » se dit avec ${expected.toList()}, pas $seen", expected.size, at)
    }

    @Test
    fun theLipsSayTheWord() {
        assertInOrder("maman.", LipShape.CLOSED, LipShape.AH, LipShape.CLOSED, LipShape.AH)
        assertInOrder("papa.", LipShape.CLOSED, LipShape.AH, LipShape.CLOSED, LipShape.AH)
        assertInOrder("moto.", LipShape.CLOSED, LipShape.OH, LipShape.TONGUE, LipShape.OH)
        assertInOrder("chat.", LipShape.SH, LipShape.AH)
        assertInOrder("Bravo !", LipShape.CLOSED, LipShape.AH, LipShape.BITTEN, LipShape.OH)
    }

    /** La bouche est fermée avant la voix, sur un « m », et après ; ouverte sur un « a ». */
    @Test
    fun theMouthOpensAndCloses() {
        val lips = RecordedVoice.recordings.speech("maman.")!!.lips
        val open = (0L..lips.size * Lips.STEP_MS + 200L step 10).map { lips.mouthAt(it).open }
        assertEquals("Avant de parler", 0f, open.first(), 0.01f)
        assertEquals("Après avoir parlé", 0f, open.last(), 0.01f)
        assertTrue("Grande ouverte sur le « a »", open.max() > 0.7f)
        assertTrue("Aucun saut d'une image à l'autre", open.zipWithNext { a, b -> abs(a - b) }.max() < 0.45f)
        val first = open.indexOfFirst { it > 0.3f }
        val closed = open.withIndex().drop(first).first { it.value < 0.1f }.index
        assertTrue("Elle se rouvre après le deuxième « m »", open.drop(closed).any { it > 0.4f })
    }

    @Test
    fun anUnrecordedNameIsSpelledByTheLips() {
        val lips = Lips.spelling("Mohamed")
        val seen = (0 until lips.size).map { lips[it] }.distinct()
        assertEquals(LipShape.CLOSED, lips[0])
        assertTrue(seen.containsAll(listOf(LipShape.AH, LipShape.TONGUE)))
        assertEquals("Hors du mot, la bouche est au repos", LipShape.REST, lips[lips.size])
    }

    // ---- La musique ----

    private class Wav(val samples: ShortArray, val rate: Int) {
        val ms get() = samples.size * 1_000L / rate
        fun loudness(fromMs: Int, toMs: Int): Double {
            val part = samples.slice((fromMs.coerceAtLeast(0) * rate / 1_000).coerceAtMost(samples.size) until (toMs.coerceAtLeast(0) * rate / 1_000).coerceAtMost(samples.size))
            return if (part.isEmpty()) 0.0 else part.sumOf { abs(it.toDouble()) } / part.size
        }
    }

    private fun wavOf(noise: Noise): Wav {
        val bytes = ByteBuffer.wrap(File("src/main/res/raw/noise_${noise.name.lowercase()}.wav").readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals("Un seul canal, sur 16 bits", 1 to 16, bytes.getShort(22).toInt() to bytes.getShort(34).toInt())
        var at = 12
        while (String(ByteArray(4) { bytes.get(at + it) }) != "data") at += 8 + bytes.getInt(at + 4)
        return Wav(ShortArray(bytes.getInt(at + 4) / 2) { bytes.getShort(at + 8 + 2 * it) }, bytes.getInt(24))
    }

    /** Le geste tombe quand le coup s'entend : chaque note commence bien là où le bruit repart. */
    @Test
    fun theBeatsAreInTheSound() {
        for (noise in Noise.entries) {
            val wav = wavOf(noise)
            val beats = noise.rhythm.beats
            assertTrue("$noise : dans l'ordre", beats.zipWithNext().all { (a, b) -> a < b })
            assertTrue("$noise : la dernière note est dans le son", beats.last() < wav.ms)
            for (beat in beats) {
                val after = wav.loudness(beat, beat + 70)
                assertTrue("$noise : rien ne s'entend à $beat ms", after > 60)
                val before = wav.loudness(beat - 30, beat)
                val settled = wav.loudness(beat + 5, beat + 50)
                if (noise in STRUCK) assertTrue("$noise : pas de coup à $beat ms ($before puis $settled)", settled > 1.25 * before)
            }
        }
    }

    @Test
    fun theStickIsDownOnTheBeat() {
        val rhythm = Noise.DRUM.rhythm
        for (beat in rhythm.beats) assertEquals(1f, rhythm.hit(beat.toLong()), 0.001f)
        assertEquals("Entre deux coups, elle est levée", 0f, rhythm.hit(250), 0.001f)
    }

    /** Tout ce que Léo joue se voit ; dans une devinette, il écoute, sinon l'enfant n'aurait qu'à regarder. */
    @Test
    fun leoShowsWhatHePlaysButNeverTheAnswer() {
        val played = Noise.entries.filter { it.instrument != null }
        assertTrue(played.containsAll(Noise.INSTRUMENTS + listOf(Noise.LOUD, Noise.SOFT, Noise.QUICK, Noise.SLOW, Noise.HIGH, Noise.LOW, Noise.BRIEF, Noise.HELD, Noise.MARSEILLAISE, Noise.FRERE_JACQUES, Noise.CLAIR_DE_LUNE)))
        for (noise in Noise.entries) {
            assertEquals(noise.instrument, Performance.of(noise, mystery = false, 0L, still = false)?.instrument)
            val riddle = Performance.of(noise, mystery = true, 0L, still = false)
            assertNotNull("$noise : il écoute", riddle)
            assertNull("$noise : il ne montre rien", riddle!!.instrument)
        }
    }

    @Test
    fun onlyRiddlesHideTheInstrument() {
        val heard = SchoolLevel.entries.flatMap { level ->
            (0 until 25).flatMap { seed ->
                listOf(SessionMode.GUIDED, SessionMode.EARS, SessionMode.DISCOVER).flatMap { mode ->
                    StepGenerator.buildSession(1, mode, 10, emptyMap(), 0L, Random(seed), level = level, skills = allSkillsAt(Difficulty.HARD))
                }
            }
        }.filterIsInstance<Exercise.PickCard>().filter { it.noise != null }
        assertTrue(heard.any { it.practises == Skill.HEAR_NOISE } && heard.any { it.practises != Skill.HEAR_NOISE })
        for (ex in heard) {
            val expected = if (ex.practises == Skill.HEAR_NOISE) Face.NoiseBox else Face.Instrument(ex.noise!!.instrument!!)
            assertEquals("${ex.practises} : ${ex.question}", expected, ex.stage)
        }
    }

    private companion object {
        /** Ceux dont chaque note est un coup net : les autres se fondent d'une note à l'autre. */
        val STRUCK = setOf(Noise.DRUM, Noise.BELL, Noise.CLOCK, Noise.LOUD, Noise.SOFT, Noise.QUICK, Noise.SLOW)
    }
}

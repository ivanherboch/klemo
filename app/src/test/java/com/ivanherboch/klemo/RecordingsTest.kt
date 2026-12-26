package com.ivanherboch.klemo

import com.ivanherboch.klemo.voice.LipTracks
import com.ivanherboch.klemo.voice.OggOpus
import com.ivanherboch.klemo.voice.Recording
import com.ivanherboch.klemo.voice.Recordings
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Comment une phrase retrouve son enregistrement, ou s'assemble à partir de plusieurs. */
class RecordingsTest {
    private val lines = listOf(
        "bravo !\t10", "bravo.\t10", "touche,\t10", "touche le,\t10", "le chat.\t10", "le,\t10", "chat.\t10", "chat ?\t10",
        "léa !\t10", "lea !", "combien font,\t10", "deux,\t10", "et trois ?\t10", "un, deux.\t10",
    ).map { it.replace(" !", "!").replace(" ?", "?") }
    private val index = Recordings.parseIndex(lines.asSequence())
    private val recordings = Recordings(index, LipTracks(byteArrayOf())) { byteArrayOf(3, 1, 2, 3) }

    private fun said(text: String): List<String>? =
        recordings.cut(text)?.map { piece -> index.entries.first { it.value == piece.recording }.key }

    @Test
    fun aWholeSentenceComesFirst() {
        assertEquals(listOf("bravo!"), said("Bravo !"))
        assertEquals(listOf("un, deux."), said("Un, deux."))
        assertEquals("Des guillemets et une majuscule ne changent rien", listOf("chat?"), said("« Chat » ?"))
    }

    @Test
    fun otherwiseThePiecesAreFewAndCutWhereTheVoiceRests() {
        assertEquals(listOf("touche,", "le chat."), said("Touche le chat."))
        assertEquals(listOf("combien font,", "deux,", "et trois?"), said("Combien font deux et trois ?"))
        assertEquals("Sur un autre ton, plutôt que rien", listOf("chat."), said("Chat !"))
        assertEquals(listOf(300, 0), recordings.cut("Bravo ! Chat.")!!.map { it.pauseMs })
        assertEquals("Un nombre au milieu s'enchaîne", listOf(0, 0, 0), recordings.cut("Combien font deux et trois ?")!!.map { it.pauseMs })
    }

    @Test
    fun anUnknownWordIsNotSkipped() {
        assertNull(said("Bravo Zorglub !"))
        assertFalse(recordings.has(""))
        assertNull(recordings.speech("Zorglub !"))
    }

    @Test
    fun aNameWithoutItsAccentIsTheSameRecording() {
        assertEquals(index.getValue("léa!"), index.getValue("lea!"))
        assertEquals("Les tailles s'ajoutent", Recording(90, 10, rank = 9), index.getValue("combien font,"))
    }

    @Test
    fun longPacketsKeepTheirSize() {
        val long = ByteArray(300) { it.toByte() }
        val packed = byteArrayOf(2, 7, 8, (252 + 300 % 4).toByte(), ((300 - 252 - 300 % 4) / 4).toByte()) + long
        val packets = Recordings.packetsOf(packed)
        assertArrayEquals(byteArrayOf(7, 8), packets[0])
        assertArrayEquals(long, packets[1])
        assertEquals(2, packets.size)
    }

    /** Les pages d'un fichier Ogg : numérotées, la dernière marquée comme telle, et tous les sons comptés. */
    @Test
    fun theFileIsWellFormed() {
        val file = OggOpus.file(List(120) { OggOpus.SILENCE })
        val starts = (0..file.size - 4).filter { file.decodeToString(it, it + 4) == "OggS" }
        assertEquals("Deux pages d'en-tête, puis 50 paquets par page", 5, starts.size)
        assertEquals((0..4).toList(), starts.map { file[it + 18].toInt() })
        assertEquals(listOf(2, 0, 0, 0, 4), starts.map { file[it + 5].toInt() })
        val samples = (0 until 8).sumOf { (file[starts.last() + 6 + it].toLong() and 0xFF) shl (8 * it) }
        assertEquals(120L * 960, samples)
        assertTrue("La taille du fichier", file.size < 120 * 5 + 300)
    }
}

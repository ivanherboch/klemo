package com.ivanherboch.klemo

import com.ivanherboch.klemo.voice.LipTracks
import com.ivanherboch.klemo.voice.Recordings
import java.io.File
import org.junit.Assert.assertTrue

/** Les vrais enregistrements, lus sans Android : chaque test où Léo parle vérifie au passage qu'elle a de quoi le dire. */
internal object RecordedVoice {
    private val folder = File("src/main/assets")
    val index = File(folder, Recordings.INDEX_FILE).useLines { Recordings.parseIndex(it) }
    val sounds: ByteArray by lazy { File(folder, Recordings.SOUNDS_FILE).readBytes() }
    val tracks by lazy { LipTracks(File(folder, LipTracks.FILE).readBytes()) }
    val doubtful by lazy { File(folder, Recordings.DOUBTFUL_FILE).readLines() }
    val recordings by lazy { Recordings(index, tracks) { sounds.copyOfRange(it.start, it.start + it.size) } }

    fun check(text: String) = assertTrue("${Recordings.VOICE_NAME} n'a pas enregistré « $text »", recordings.has(text))
}

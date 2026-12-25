package com.ivanherboch.klemo

import android.content.Context
import android.media.MediaPlayer
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.voice.AndroidVoice
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.SampleKind
import com.ivanherboch.klemo.voice.SampleVoice
import com.ivanherboch.klemo.voice.VoiceSamples
import com.ivanherboch.klemo.voice.VoiceSource
import java.io.File
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowMediaPlayer

/** Les voix proposées pour Léo : chacune dit exactement la même chose que les autres, et chaque enregistrement est bien là. */
@RunWith(AndroidJUnit4::class)
class VoiceSamplesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val newVoices = SampleVoice.entries - SampleVoice.CURRENT

    @Test
    fun everyNewVoiceSaysEverySample() {
        assertEquals(3, newVoices.size)
        val expected = newVoices.flatMap { voice -> VoiceSamples.all.map { checkNotNull(voice.clipOf(it)) } }
        val files = File("src/main/assets/voix").walk().filter { it.isFile }.map { "voix/${it.parentFile.name}/${it.nameWithoutExtension}" }
        assertEquals(expected.sorted(), files.sorted().toList())
        for (clip in expected) {
            val sound = context.assets.open("$clip.ogg").use { it.readBytes() }
            assertEquals("$clip n'est pas un son Ogg", "OggS", String(sound, 0, 4, Charsets.US_ASCII))
            assertTrue("$clip est presque vide", sound.size > 1_000)
        }
    }

    @Test
    fun theCurrentVoiceSpeaksAsInTheGames() {
        assertEquals(VoiceSamples.all.size, VoiceSamples.all.distinctBy { it.id }.size)
        assertTrue(VoiceSamples.all.all { SampleVoice.CURRENT.clipOf(it) == null })
        assertEquals(SampleKind.entries, VoiceSamples.all.map { it.kind }.distinct())
        val spoken = VoiceSamples.all.associate { it.written to it.spoken }
        assertEquals("la chaize", spoken["la chaise"])
        assertEquals("la lettre aime", spoken["la lettre M"])
        assertEquals("cheu", spoken["che"])
    }

    /** L'enregistrement est joué tel quel, même sans voix française installée, et sa fin est annoncée. */
    @Test
    fun aRecordedVoiceNeedsNoEngine() {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(800, 0) }
        var player: MediaPlayer? = null
        ShadowMediaPlayer.setCreateListener { created, _ -> player = created }
        val voice = AndroidVoice(context)
        val looper = shadowOf(Looper.getMainLooper())

        voice.play(VoiceSamples.all.last().saidBy(SampleVoice.ESTELLE), PlaybackMode.CLIP_ONLY)
        assertTrue(voice.speaking.value)
        assertEquals(VoiceSource.CLIP, voice.lastSource.value)
        assertEquals("voix_estelle_mot_papillon", voice.activeItemId.value)
        assertTrue(checkNotNull(player).isPlaying)

        looper.idleFor(Duration.ofSeconds(1))
        assertFalse(voice.speaking.value)
        assertNull(voice.activeItemId.value)
        voice.close()
    }
}

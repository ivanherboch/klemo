package com.ivanherboch.klemo

import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceReportTest {
    @Test
    fun reportComputesCountsAndHighlightsFlaggedItems() {
        val reviews = mapOf(
            "son_a" to ItemReview(verdict = Verdict.GOOD, lastMode = PlaybackMode.CLIP_ONLY),
            "son_r" to ItemReview(verdict = Verdict.BAD, comment = "un peu court", lastMode = PlaybackMode.CLIP_ONLY),
            "mot_klemo" to ItemReview(verdict = Verdict.GOOD, customSpoken = "Klé-mo", lastMode = PlaybackMode.TTS_PLAIN),
        )
        val counts = VoiceReport.counts(VoiceCatalog.all, reviews)
        assertEquals(206, counts.total)
        assertEquals(2, counts.good)
        assertEquals(1, counts.bad)
        assertEquals(203, counts.unrated)

        val md = VoiceReport.formatMarkdown(
            items = VoiceCatalog.all,
            reviews = reviews,
            engineInfo = VoiceEngineInfo(
                offlineFrenchAvailable = true,
                voiceName = "fr-fr-x-frc-local",
                enginePackage = "com.google.android.tts",
                offlineFrenchVoicesCount = 6,
                mediaVolumeZero = false,
                talkBackActive = false,
            ),
            speechRate = 0.85f,
            deviceInfo = "Test Device",
            appVersion = "9.8.7",
        )
        assertTrue("Le bilan doit nommer la version écoutée", md.startsWith("# Klémo — Bilan d'écoute voix (v9.8.7)"))
        assertTrue(md.contains("## Points à corriger (2)"))
        assertTrue(md.contains("**r** (`son_r`, Sons)"))
        assertTrue(md.contains("note : un peu court"))
        assertTrue(md.contains("Klé-mo"))
        assertTrue(md.contains("fr-fr-x-frc-local"))
        assertTrue(md.contains("0,85×"))
    }
}

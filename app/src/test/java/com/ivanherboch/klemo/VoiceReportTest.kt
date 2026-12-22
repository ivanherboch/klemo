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

/** Vérifie les compteurs et la mise en évidence des corrections dans le bilan exportable. */
class VoiceReportTest {
    @Test
    fun reportComputesCountsAndHighlightsFlaggedItems() {
        val reviews = mapOf(
            "son_a" to ItemReview(verdict = Verdict.GOOD, lastMode = PlaybackMode.CLIP_ONLY),
            "son_r" to ItemReview(verdict = Verdict.BAD, comment = "un peu court", lastMode = PlaybackMode.CLIP_ONLY),
            "mot_klemo" to ItemReview(verdict = Verdict.GOOD, customSpoken = "Klé-mo", lastMode = PlaybackMode.TTS_PLAIN),
        )
        val counts = VoiceReport.counts(VoiceCatalog.all, reviews)
        assertEquals(50, counts.total)
        assertEquals(2, counts.good)
        assertEquals(1, counts.bad)
        assertEquals(47, counts.unrated)

        val md = VoiceReport.formatMarkdown(
            items = VoiceCatalog.all,
            reviews = reviews,
            engineInfo = VoiceEngineInfo(
                offlineFrenchAvailable = true,
                voiceName = "fr-fr-x-frb-local",
                enginePackage = "com.google.android.tts",
                offlineFrenchVoicesCount = 2,
                mediaVolumeZero = false,
                talkBackActive = false,
            ),
            speechRate = 0.85f,
            deviceInfo = "Test Device",
        )
        assertTrue(md.contains("## Points à corriger (2)"))
        assertTrue(md.contains("**r** (`son_r`, Sons)"))
        assertTrue(md.contains("note : un peu court"))
        assertTrue(md.contains("Klé-mo"))
        assertTrue(md.contains("modifié depuis « Clémo »"))
        assertTrue(md.contains("fr-fr-x-frb-local"))
        assertTrue(md.contains("0,85×"))
    }
}

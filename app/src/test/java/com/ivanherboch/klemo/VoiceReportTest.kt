package com.ivanherboch.klemo

import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceReportTest {
    @Test
    fun reportComputesCountsAndHighlightsFlaggedItems() {
        val reviews = mapOf(
            "lettre_a" to ItemReview(Verdict.GOOD),
            "lettre_e" to ItemReview(Verdict.BAD, comment = "on entend è"),
            "mot_klemo" to ItemReview(Verdict.GOOD, comment = "un peu court"),
        )
        val counts = VoiceReport.counts(VoiceCatalog.all, reviews)
        assertEquals(VoiceCatalog.all.size, counts.total)
        assertEquals(2, counts.good)
        assertEquals(1, counts.bad)
        assertEquals(VoiceCatalog.all.size - 3, counts.unrated)

        val md = VoiceReport.formatMarkdown(
            items = VoiceCatalog.all,
            reviews = reviews,
            engineInfo = VoiceEngineInfo(),
            speechRate = 0.85f,
            deviceInfo = "Test Device",
            appVersion = "9.8.7",
        )
        assertTrue("Le bilan doit nommer la version écoutée", md.startsWith("# Klémo — Bilan d'écoute voix (v9.8.7)"))
        assertTrue("Le bilan doit nommer la voix", md.contains("Clara, vitesse 0,85×"))
        assertTrue(md.contains("## Points à corriger (2)"))
        assertTrue(md.contains("- [Mauvais] **e** (`lettre_e`, Lettres et sons) → « euh » — on entend è"))
        assertTrue(md.contains("- [Bon] **Klémo** (`mot_klemo`, Mots) → « Clémo » — un peu court"))
        assertFalse("Rien ne parle plus de l'ancienne voix", md.contains("TTS"))
    }
}

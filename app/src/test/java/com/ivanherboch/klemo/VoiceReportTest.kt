package com.ivanherboch.klemo

import com.ivanherboch.klemo.review.DataStoreReviewStore
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.ReviewCounts
import com.ivanherboch.klemo.review.Verdict
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceItem
import com.ivanherboch.klemo.voice.VoiceReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Le bilan qu'on envoie, et ce qui en est gardé sur l'appareil. */
@RunWith(RobolectricTestRunner::class)
class VoiceReportTest {
    private fun report(sounds: List<BenchSound>, reviews: Map<String, ItemReview>) =
        VoiceReport.formatMarkdown(sounds, reviews, VoiceEngineInfo(), speechRate = 0.85f, deviceInfo = "Test Device", appVersion = "9.8.7")

    @Test
    fun whatIsWrongComesFirst() {
        val sounds = BenchSound.of(VoiceCatalog.all, RecordedVoice.recordings::print)
        val reviews = mapOf(
            "lettre_a" to ItemReview(Verdict.GOOD),
            "lettre_e" to ItemReview(Verdict.BAD, comment = "on entend è", flaws = setOf(Flaw.HEAVY_END, Flaw.OTHER_SOUND)),
            "mot_klemo" to ItemReview(Verdict.GOOD, comment = "un peu court"),
        )
        val counts = ReviewCounts.of(sounds, reviews)
        assertEquals(sounds.size, counts.total)
        assertEquals(2, counts.good)
        assertEquals(1, counts.bad)
        assertEquals(sounds.size - 3, counts.unrated)

        val md = report(sounds, reviews)
        assertTrue("Le bilan doit nommer la version écoutée", md.startsWith("# Klémo — Bilan d'écoute voix (v9.8.7)"))
        assertTrue("Le bilan doit nommer la voix", md.contains("Clara, vitesse 0,85×"))
        assertTrue(md.contains("## À corriger (2)"))
        assertTrue(md, md.contains("(`lettre_e`, «\u00A0euh\u00A0», nom de la lettre) → « euh » — autre son, fin trop marquée, on entend è"))
        assertTrue(md, md.contains("- [Bon] **Klémo** (`mot_klemo`) → « Clémo » — un peu court"))
        assertTrue(md, md.contains("- Lettres et sons (1) : a"))
        assertTrue("Ce qui n'est pas écouté tient en une ligne par liste : $md", md.length < 1_500)
    }

    @Test
    fun aFewSoundsLeftAreNamed() {
        val sounds = listOf("so", "sa").map { BenchSound(listOf(VoiceItem("syl_$it", VoiceCategory.SYLLABLE, it, it)), it.hashCode()) }
        val md = report(sounds, mapOf("syl_so" to ItemReview(Verdict.GOOD)))
        assertTrue(md, md.contains("## Bons (1)\n- Syllabes (1) : so"))
        assertTrue(md, md.contains("## Pas encore écoutés (1)\n- Syllabes (1) : sa"))
        assertTrue(md, md.contains("Rien pour l'instant."))
    }

    /** Les avis déjà donnés se relisent après la mise à jour, et ce qui s'y ajoute se garde. */
    @Test
    fun reviewsSurviveTheUpdate() {
        val old = """{"lettre_a":{"verdict":"GOOD"},"syl_so":{"verdict":"BAD","comment":"trop court"}}"""
        val read = DataStoreReviewStore.decodeReviews(old)
        assertEquals(mapOf("lettre_a" to ItemReview(Verdict.GOOD), "syl_so" to ItemReview(Verdict.BAD, "trop court")), read)

        val full = read + ("mot_seau" to ItemReview(Verdict.BAD, "", setOf(Flaw.CUT, Flaw.UNNATURAL), print = -12))
        assertEquals(full, DataStoreReviewStore.decodeReviews(DataStoreReviewStore.encodeReviews(full)))
        assertFalse(DataStoreReviewStore.encodeReviews(read).contains("sound"))
    }
}

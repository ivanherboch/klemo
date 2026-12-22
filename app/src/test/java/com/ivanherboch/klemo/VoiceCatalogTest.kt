package com.ivanherboch.klemo

import com.ivanherboch.klemo.voice.CLIP_RES
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Vérifie l'intégrité du catalogue vocal de l'étape 1 et la génération SSML. */
class VoiceCatalogTest {
    @Test
    fun catalogCountsAndUniqueness() {
        assertEquals(10, VoiceCatalog.sounds.size)
        assertEquals(20, VoiceCatalog.syllables.size)
        assertEquals(20, VoiceCatalog.words.size)
        assertEquals(50, VoiceCatalog.all.size)

        val ids = VoiceCatalog.all.map { it.id }
        assertEquals("Les identifiants doivent être uniques", ids.size, ids.toSet().size)

        for (item in VoiceCatalog.all) {
            assertTrue("written vide pour ${item.id}", item.written.isNotBlank())
            assertTrue("spoken vide pour ${item.id}", item.spoken.isNotBlank())
        }
        assertTrue("Klémo doit figurer dans les mots", VoiceCatalog.words.any { it.written == "Klémo" })
        assertTrue("Tous les sons doivent avoir un IPA", VoiceCatalog.sounds.all { !it.ipa.isNullOrBlank() })
        assertTrue("Les sons doivent être de catégorie SOUND", VoiceCatalog.sounds.all { it.category == VoiceCategory.SOUND })
    }

    @Test
    fun clipResourcesMatchCatalogBijectively() {
        val catalogClipKeys = VoiceCatalog.all.mapNotNull { it.clipKey }.toSet()
        assertEquals(10, catalogClipKeys.size)
        assertEquals("CLIP_RES doit correspondre exactement aux clipKey du catalogue", catalogClipKeys, CLIP_RES.keys)
        for ((key, resId) in CLIP_RES) {
            assertTrue("Ressource invalide pour $key", resId != 0)
        }
    }

    @Test
    fun buildSsmlEscapesXmlCharacters() {
        val ssml = Voice.buildSsml("k<l>e&m\"o", "Klémo & 'amis'")
        assertFalse(ssml.contains("k<l>"))
        assertTrue(ssml.contains("""ph="k&lt;l&gt;e&amp;m&quot;o""""))
        assertTrue(ssml.contains("Klémo &amp; &apos;amis&apos;"))
        assertTrue(ssml.startsWith("<speak>") && ssml.endsWith("</speak>"))
    }
}

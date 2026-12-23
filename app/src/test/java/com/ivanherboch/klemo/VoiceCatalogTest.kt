package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.voice.CLIP_RES
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Vérifie l'intégrité du catalogue vocal (35 sons, 20 syllabes, 151 mots) et la génération SSML. */
class VoiceCatalogTest {
    @Test
    fun catalogCountsAndUniqueness() {
        assertEquals(35, VoiceCatalog.sounds.size)
        assertEquals(20, VoiceCatalog.syllables.size)
        assertEquals(151, VoiceCatalog.words.size)
        assertEquals(206, VoiceCatalog.all.size)

        val ids = VoiceCatalog.all.map { it.id }
        assertEquals("Les identifiants doivent être uniques", ids.size, ids.toSet().size)

        for (item in VoiceCatalog.all) {
            assertTrue("written vide pour ${item.id}", item.written.isNotBlank())
            assertTrue("spoken vide pour ${item.id}", item.spoken.isNotBlank())
        }
        assertTrue("Klémo doit figurer dans les mots", VoiceCatalog.words.any { it.written == "Klémo" && it.spoken == "Clémo" })
        assertTrue("pull doit se prononcer à la française (pule)", VoiceCatalog.words.any { it.id == "mot_pull" && it.spoken == "pule" })
        assertTrue("Les sons doivent être de catégorie SOUND", VoiceCatalog.sounds.all { it.category == VoiceCategory.SOUND })

        val riskySoundTokens = setOf("è", "é", "eu", "in", "ch", "gn", "y", "w", "c", "g")
        for (sound in VoiceCatalog.sounds) {
            assertFalse("spoken TTS risqué pour ${sound.id} : ${sound.spoken}", sound.spoken in riskySoundTokens)
        }
        val soundSpoken = VoiceCatalog.sounds.associate { it.id to it.spoken }
        assertEquals("hé", soundSpoken["son_e_aigu"])
        assertEquals("haie", soundSpoken["son_e_grave"])
        assertEquals("eux", soundSpoken["son_eu"])
        assertEquals("hein", soundSpoken["son_in"])
        assertEquals("aile", soundSpoken["son_l"])
        assertEquals("aime", soundSpoken["son_m"])
        assertEquals("r", soundSpoken["son_r"])
        assertEquals("s", soundSpoken["son_s"])
        assertEquals("effe", soundSpoken["son_f"])
        assertEquals("ène", soundSpoken["son_n"])
        assertEquals("cheu", soundSpoken["son_ch"])
        assertEquals("vé", soundSpoken["son_v"])
        assertEquals("j'y", soundSpoken["son_j"])
        assertEquals("zède", soundSpoken["son_z"])
        assertEquals("pé", soundSpoken["son_p"])
        assertEquals("thé", soundSpoken["son_t"])
        assertEquals("dé", soundSpoken["son_d"])
        assertEquals("bé", soundSpoken["son_b"])
        assertEquals("cé", soundSpoken["son_k"])
        assertEquals("gé", soundSpoken["son_g"])
        assertEquals("gneux", soundSpoken["son_gn"])
        assertEquals("i grec", soundSpoken["son_ill"])
        assertEquals("double vé", soundSpoken["son_w"])
        assertEquals("ixe", soundSpoken["son_x"])
    }

    /**
     * Mots jugés au banc d'écoute sur un Galaxy S24+ : tels quels, la voix avale leur consonne finale ;
     * écrits avec « eu », leur « e » s'entend trop. Le banc d'écoute propose des écritures à comparer.
     */
    @Test
    fun wordsWithADifficultFinalConsonantOfferVariantsToCompare() {
        val expected = mapOf("chaise" to "chaize", "fraise" to "fraize", "chemise" to "chemize", "rose" to "roze", "tante" to "tante.")
        for ((id, spoken) in expected) {
            assertEquals(spoken, WordCatalog.byId.getValue(id).spoken)
            val item = VoiceCatalog.words.single { it.id == "mot_$id" }
            assertEquals(spoken, item.spoken)
            assertFalse("$id : le « e » ajouté est trop marqué", item.spoken.endsWith("eu"))
            assertEquals("$id : variantes en double", item.variants.size + 1, (item.variants + item.spoken).toSet().size)
            assertTrue("$id : pas assez de variantes", item.variants.size >= 4)
        }
        assertEquals(expected.keys.map { "mot_$it" }.toSet(), VoiceCatalog.all.filter { it.variants.isNotEmpty() }.map { it.id }.toSet())
        assertEquals("une chaize", WordCatalog.byId.getValue("chaise").spokenWithArticle)
        assertEquals("« os » est bien dit tel quel", "os", WordCatalog.byId.getValue("os").spoken)
    }

    @Test
    fun clipResourcesMatchCatalogBijectively() {
        val catalogClipKeys = VoiceCatalog.all.mapNotNull { it.clipKey }.toSet()
        assertEquals(35, catalogClipKeys.size)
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

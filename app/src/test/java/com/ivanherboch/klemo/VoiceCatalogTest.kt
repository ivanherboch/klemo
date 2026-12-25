package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.toNameItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ce que le banc d'écoute propose de juger : toutes les lettres, tous les sons, syllabes et mots, tels que l'enfant les entend. */
class VoiceCatalogTest {
    @Test
    fun everyLetterSoundSyllableAndWordCanBeJudged() {
        val offered = VoiceCatalog.all.map { it.spoken }.toSet()
        AlphabetContent.letters.forEach { assertTrue("lettre ${it.letter}", it.spokenName in offered) }
        Progression.graphemes.forEach { assertTrue("son ${it.id}", it.toNameItem("x").spoken in offered) }
        StepContent.syllableByWritten.values.forEach { assertTrue("syllabe ${it.written}", it.spoken in offered) }
        assertEquals((WordCatalog.all + WordCatalog.alphabetWords).map { it.spoken }, VoiceCatalog.words.map { it.spoken })
        assertEquals("Le même son deux fois", VoiceCatalog.sounds.size, VoiceCatalog.sounds.map { it.spoken }.toSet().size)
        VoiceCatalog.all.forEach { RecordedVoice.check(it.spoken) }

        val ids = VoiceCatalog.all.map { it.id }
        assertEquals("Les identifiants doivent être uniques", ids.size, ids.toSet().size)

        for (item in VoiceCatalog.all) {
            assertTrue("written vide pour ${item.id}", item.written.isNotBlank())
            assertTrue("spoken vide pour ${item.id}", item.spoken.isNotBlank())
        }
        assertTrue("Klémo doit figurer dans les mots", VoiceCatalog.words.any { it.written == "Klémo" && it.spoken == "Clémo" })
        assertTrue("pull doit se prononcer à la française (pule)", VoiceCatalog.words.any { it.id == "mot_pull" && it.spoken == "pule" })
        assertTrue("Les sons doivent être de catégorie SOUND", VoiceCatalog.sounds.all { it.category == VoiceCategory.SOUND })
    }

    /** Le « e » final de ces mots, jugé trop marqué sur un Galaxy S24+, ne se rallonge pas. */
    @Test
    fun finalConsonantsAreNotDraggedOut() {
        for (id in listOf("chaise", "fraise", "chemise", "rose", "tante")) {
            assertFalse("$id : le « e » ajouté est trop marqué", VoiceCatalog.words.single { it.id == "mot_$id" }.spoken.endsWith("eu"))
        }
        assertEquals("une chaize", WordCatalog.byId.getValue("chaise").spokenWithArticle)
    }
}

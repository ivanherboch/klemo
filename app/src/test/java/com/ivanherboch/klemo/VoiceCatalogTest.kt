package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.Expected
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.spokenName
import java.io.File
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
        Progression.graphemes.forEach { assertTrue("son ${it.id}", it.spokenName in offered) }
        StepContent.syllableByWritten.values.forEach { assertTrue("syllabe ${it.written}", it.spoken in offered) }
        assertEquals(WordCatalog.everyWord.map { it.spoken }, VoiceCatalog.words.map { it.spoken })
        assertEquals("Le même son deux fois", VoiceCatalog.sounds.size, VoiceCatalog.sounds.map { it.spoken }.toSet().size)
        VoiceCatalog.all.filter { it.noise == null }.forEach { RecordedVoice.check(it.spoken) }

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

    /** « ll » se dit « deux l », pas « l » : chaque lettre et chaque son disent ce qu'on doit entendre, et deux cases qui montrent la même lettre ne se confondent pas. */
    @Test
    fun everySoundSaysWhatMustBeHeard() {
        val expected = VoiceCatalog.sounds.associate { it.id to it.expected!! }
        for ((id, said) in expected) assertTrue("$id : $said", said.said.isNotBlank() && Regex("nom de la lettre|épelé|comme dans .+").matches(said.why))
        assertEquals("Deux sons différents s'annoncent pareil", expected.size, expected.values.toSet().size)
        assertEquals(Expected("deux l", "épelé"), expected["son_ll"])
        assertEquals(Expected("p, h", "épelé"), expected["son_ph"])
        assertEquals(Expected("c cédille", "nom de la lettre"), expected["son_ç"])
        assertEquals(Expected("i grec", "nom de la lettre"), expected["lettre_y"])
        assertEquals(Expected("yeu", "comme dans bille"), expected["son_ill"])
        assertEquals(Expected("esse", "nom de la lettre"), expected["lettre_s"])
        assertEquals(Expected("zeu", "comme dans rose"), expected["son_s:z"])
        assertEquals("«\u00A0zeu\u00A0», comme dans rose", "${expected["son_s:z"]}")
        assertEquals("Les syllabes qu'on pourrait lire autrement", setOf("gu", "gui", "gna", "gno", "gnon", "wa", "wi", "xa", "xi", "os", "mail") + setOf("com", "bom", "tim", "sim", "lam", "jam", "tem", "rem", "den", "men", "ten", "ven"), VoiceCatalog.syllables.filter { it.expected != null }.map { it.written }.toSet())
    }

    /** Ce que dit chaque son du banc et le nom de son enregistrement, un par ligne, pour `scripts/voix/douteux.py` : BANC=/un/fichier. */
    @Test
    fun writeTheListForTheAutomaticCheck() {
        val file = System.getenv("BANC") ?: return
        File(file).writeText(benchSounds.filter { it.noise == null }.joinToString("\n") { sound -> sound.spoken + "\t" + RecordedVoice.index.entries.first { it.value == RecordedVoice.recordings.cut(sound.spoken)!!.single().recording }.key })
    }

    private val benchSounds = BenchSound.of(VoiceCatalog.all, RecordedVoice.recordings::print)

    /** Un enregistrement ne se juge qu'une fois : « so », « sau » et « seau » ne font qu'un. */
    @Test
    fun theSameSoundIsJudgedOnlyOnce() {
        assertTrue(benchSounds.size < VoiceCatalog.all.size)
        assertEquals("Rien ne se perd", VoiceCatalog.all.toSet(), benchSounds.flatMap { it.items }.toSet())
        val spoken = benchSounds.filter { it.noise == null }
        assertEquals("Un son, une empreinte", spoken.size, spoken.mapNotNull { it.print }.toSet().size)
        assertEquals(listOf("so", "sau", "seau", "ço"), benchSounds.single { it.spoken == "seau" }.written())
        val chat = benchSounds.single { "chat" in it.written() }
        assertEquals("Dans les mots, le mot d'abord", listOf("chat", "cha"), chat.written(VoiceCategory.WORD))
        assertEquals(listOf("cha", "chat"), chat.written(VoiceCategory.SYLLABLE))
    }

    /** La liste des sons douteux est refaite avec `scripts/voix/douteux.py` : chacun doit encore exister. */
    @Test
    fun everyDoubtfulSoundIsInTheBench() {
        val doubtful = RecordedVoice.doubtful
        assertTrue(doubtful.isNotEmpty())
        assertEquals(doubtful.size, doubtful.toSet().size)
        doubtful.forEach { text -> assertTrue("« $text » n'est pas au banc d'écoute", benchSounds.any { sound -> sound.spoken == text }) }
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

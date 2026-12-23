package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AVATAR_IDS
import com.ivanherboch.klemo.content.AVATAR_RES
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.CONFUSABLE_PAIRS
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.ROOM_RES
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.voice.CLIP_RES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests d'intégrité complets du contenu pédagogique (étape 4). */
class ContentIntegrityTest {
    @Test
    fun all26LettersAndKeyGraphemesAreCovered() {
        val letters = mutableSetOf<Char>()
        for (w in WordCatalog.all) {
            for (ch in w.written.lowercase()) {
                if (ch in 'a'..'z') letters.add(ch)
            }
        }
        val missing = ('a'..'z').filter { it !in letters }
        assertTrue("Lettres manquantes dans le lexique : $missing", missing.isEmpty())

        for (step in Progression.steps) {
            for (gid in step.graphemeIds) {
                assertNotNull("Graphème inconnu $gid à l'étape ${step.number}", Progression.graphemeById[gid])
            }
        }
    }

    @Test
    fun allWordsReconstructAndRespectDecodableRule() {
        assertEquals(150, WordCatalog.themedWords.size)
        assertEquals(151, WordCatalog.all.size)
        assertEquals(13, WordCatalog.all.count { it.step == 1 })

        val ids = WordCatalog.all.map { it.id }
        assertEquals("Identifiants de mots dupliqués", ids.size, ids.toSet().size)
        val writtens = WordCatalog.all.map { it.written.lowercase() }
        assertEquals("Mots écrits dupliqués", writtens.size, writtens.toSet().size)

        for (w in WordCatalog.all) {
            assertEquals("Syllabes != written pour ${w.written}", w.written.lowercase(), w.syllables.joinToString("").lowercase())
            val gJoin = w.graphemes.joinToString("") { Progression.displayToken(it) }.lowercase()
            assertEquals("Graphèmes != written pour ${w.written}", w.written.lowercase(), gJoin)
            assertTrue("Mot non déchiffrable à l'étape ${w.step} : ${w.written}", WordCatalog.isDecodableAt(w, w.step))
            assertTrue("Article ou spoken vide pour ${w.written}", w.spoken.isNotBlank())
        }

        val klemo = WordCatalog.byId.getValue("klemo")
        assertEquals("Klémo", klemo.written)
        assertEquals("Clémo", klemo.spoken)
        assertEquals(3, klemo.step)
        assertTrue(WordCatalog.isDecodableAt(klemo, 3))
    }

    @Test
    fun confusablePairsAreNeverBackToBackInSameStep() {
        for ((a, b) in CONFUSABLE_PAIRS) {
            val ga = Progression.graphemeById[a] ?: continue
            val gb = Progression.graphemeById[b] ?: continue
            if (ga.step == gb.step) {
                val gap = kotlin.math.abs(ga.orderInStep - gb.orderInStep)
                assertTrue("Paire proche ($a, $b) trop rapprochée à l'étape ${ga.step} (écart=$gap)", gap >= 2)
            }
        }
    }

    @Test
    fun everyPictureRoomAvatarAndSoundClipExistsBijectively() {
        val picKeys = WordCatalog.all.map { it.pictureKey }.toSet()
        assertEquals("PICTURE_RES doit correspondre exactement au catalogue", picKeys, PICTURE_RES.keys)
        assertEquals("ROOM_RES doit couvrir les 10 pièces", ThemeId.entries.toSet(), ROOM_RES.keys)
        assertEquals("AVATAR_RES doit couvrir tous les avatars", AVATAR_IDS.toSet(), AVATAR_RES.keys)
        assertEquals(6, AVATAR_IDS.size)

        val soundKeys = Progression.soundIds.toSet()
        assertEquals("CLIP_RES doit couvrir exactement tous les sons purs", soundKeys, CLIP_RES.keys)
        assertEquals(35, CLIP_RES.size)
        assertTrue(CLIP_RES.values.all { it != 0 })
    }

    @Test
    fun alphabetAndStrokesAreCompleteAndValid() {
        val letters = AlphabetContent.letters
        assertEquals(26, letters.size)
        assertEquals(('a'..'z').map { it.toString() }, letters.map { it.letter })
        assertEquals(26, letters.map { it.letter }.toSet().size)

        for (item in letters) {
            assertNotNull("Mot-repère absent pour ${item.letter} : ${item.exampleWordId}", WordCatalog.byId[item.exampleWordId])
            assertTrue("spokenName vide pour ${item.letter}", item.spokenName.isNotBlank())
            if (item.letter == "h") {
                assertNull("La lettre muette h ne doit pas avoir de soundId", item.soundId)
            } else {
                assertNotNull("soundId manquant pour ${item.letter}", item.soundId)
                assertTrue("soundId ${item.soundId} absent de CLIP_RES", item.soundId in CLIP_RES)
            }
            if (item.letter in listOf("b", "d", "p", "q")) {
                assertNotNull("Repère anti-miroir manquant pour ${item.letter}", item.mirrorCue)
            }
        }
        assertEquals("air", AlphabetContent.byLetter.getValue("r").spokenName)
        assertEquals("ès", AlphabetContent.byLetter.getValue("s").spokenName)
        assertEquals("cé", AlphabetContent.byLetter.getValue("c").spokenName)
        assertEquals("cul", AlphabetContent.byLetter.getValue("q").spokenName)
        assertEquals("double vé", AlphabetContent.byLetter.getValue("w").spokenName)
        assertEquals("i grec", AlphabetContent.byLetter.getValue("y").spokenName)
        assertEquals("ixe", AlphabetContent.byLetter.getValue("x").spokenName)
        assertEquals("zède", AlphabetContent.byLetter.getValue("z").spokenName)

        for (g in Progression.graphemes) {
            assertTrue("spoken vide pour le graphème ${g.id}", g.spoken.isNotBlank())
        }
        assertEquals("aille", Progression.graphemeById.getValue("ail").spoken)
        assertEquals("eille", Progression.graphemeById.getValue("eil").spoken)
        assertEquals("euille", Progression.graphemeById.getValue("euill").spoken)
        assertEquals("hien", Progression.graphemeById.getValue("ien").spoken)

        val traceableChars = ('a'..'z').map { it.toString() } + listOf("é", "è", "ê", "ç")
        for (ch in traceableChars) {
            assertTrue("Lettre non traçable : $ch", LetterStrokes.isTraceable(ch))
            for (upper in listOf(false, true)) {
                val strokes = LetterStrokes.strokesFor(ch, uppercase = upper)
                assertTrue("Aucun tracé pour $ch (upper=$upper)", strokes.isNotEmpty())
                for (s in strokes) {
                    assertTrue("Tracé trop court pour $ch (upper=$upper)", s.size >= 2)
                    for (pt in s) {
                        assertTrue("x hors [0,1] pour $ch (upper=$upper) : ${pt.x}", pt.x in 0f..1f)
                        assertTrue("y hors [0,1] pour $ch (upper=$upper) : ${pt.y}", pt.y in 0f..1f)
                    }
                }
            }
        }
        for (digraph in listOf("ou", "ch", "on", "gn")) {
            val upperStrokes = LetterStrokes.strokesFor(digraph, uppercase = true)
            assertTrue("Aucun tracé capitale pour digramme $digraph", upperStrokes.size >= 2)
            for (s in upperStrokes) {
                for (pt in s) {
                    assertTrue("x hors [0,1] pour $digraph : ${pt.x}", pt.x in 0f..1f)
                    assertTrue("y hors [0,1] pour $digraph : ${pt.y}", pt.y in 0f..1f)
                }
            }
        }
        for (mirror in listOf("b", "d", "p", "q")) {
            assertNotNull("stemStrokeIndex manquant pour $mirror", LetterStrokes.stemStrokeIndex(mirror))
            assertNull("stemStrokeIndex doit être null en majuscules pour $mirror", LetterStrokes.stemStrokeIndex(mirror, uppercase = true))
        }
        assertEquals(com.ivanherboch.klemo.data.LetterStyle.UPPERCASE, com.ivanherboch.klemo.data.LetterStyle.of(null))
        assertEquals(com.ivanherboch.klemo.data.LetterStyle.UPPERCASE, com.ivanherboch.klemo.data.KlemoSettings().letterStyle)
    }
}

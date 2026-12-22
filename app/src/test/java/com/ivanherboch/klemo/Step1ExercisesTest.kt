package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Step1Content
import com.ivanherboch.klemo.content.Step1Generator
import com.ivanherboch.klemo.content.WordCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Tests JVM purs du contenu, du générateur et du moteur d'étayage de l'étape 1. */
class Step1ExercisesTest {
    @Test
    fun strokesAndSyllablesAreValid() {
        assertEquals(9, Step1Content.graphemeIds.size)
        for (gid in Step1Content.graphemeIds) {
            val strokes = Step1Content.strokesFor(gid)
            assertTrue("Aucun tracé pour $gid", strokes.isNotEmpty())
            for (s in strokes) {
                assertTrue("Tracé trop court pour $gid", s.size >= 2)
                for (pt in s) {
                    assertTrue("Point x hors [0,1] pour $gid : ${pt.x}", pt.x in 0f..1f)
                    assertTrue("Point y hors [0,1] pour $gid : ${pt.y}", pt.y in 0f..1f)
                }
            }
        }

        assertEquals(20, Step1Content.syllables.size)
        for (syl in Step1Content.syllables) {
            assertEquals(syl.written, syl.consonantId + syl.vowelId)
            assertTrue(syl.spoken.isNotBlank())
        }
        assertEquals("lot", Step1Content.syllableByWritten.getValue("lo").spoken)
        assertEquals("mot", Step1Content.syllableByWritten.getValue("mo").spoken)
        assertEquals("seau", Step1Content.syllableByWritten.getValue("so").spoken)

        for (wid in Step1Content.noUSoundDistractors) {
            assertFalse("Distracteur sans u contient u : $wid", Step1Content.wordContainsGrapheme(wid, "u"))
        }
    }

    @Test
    fun generatorRespectsDecodableRuleAndAntiConfusionAcrossModes() {
        val rng = Random(42)
        val now = 10L * SpacedReview.DAY_MS
        for (mode in SessionMode.entries) {
            for (minutes in listOf(5, 7, 10)) {
                val list = Step1Generator.buildSession(mode, minutes, emptyMap(), now, rng)
                assertTrue("Séance vide pour $mode/$minutes", list.isNotEmpty())
                for (ex in list) {
                    when (ex) {
                        is Exercise.LetterListenChoose -> {
                            assertTrue(ex.choices.size in 2..4)
                            assertEquals(ex.choices.size, ex.choices.toSet().size)
                            assertTrue(ex.graphemeId in ex.choices)
                        }
                        is Exercise.LetterPictureMatch -> {
                            assertTrue(ex.choiceWordIds.size in 2..4)
                            assertEquals(ex.choiceWordIds.size, ex.choiceWordIds.toSet().size)
                            assertTrue(ex.correctWordId in ex.choiceWordIds)
                            for (wid in ex.choiceWordIds) {
                                if (wid == ex.correctWordId) {
                                    if (ex.isInitial) {
                                        assertEquals("Cible $wid != ${ex.graphemeId}", ex.graphemeId, Step1Content.wordInitialSound(wid))
                                    } else {
                                        assertTrue("Cible $wid ne contient pas ${ex.graphemeId}", Step1Content.wordContainsGrapheme(wid, ex.graphemeId))
                                    }
                                } else {
                                    if (ex.isInitial) {
                                        assertFalse("Distracteur $wid commence aussi par ${ex.graphemeId}", Step1Content.wordInitialSound(wid) == ex.graphemeId)
                                    } else {
                                        assertFalse("Distracteur $wid contient aussi ${ex.graphemeId}", Step1Content.wordContainsGrapheme(wid, ex.graphemeId))
                                    }
                                }
                            }
                        }
                        is Exercise.SyllableListenChoose -> {
                            assertTrue(ex.choices.size in 2..4)
                            assertEquals(ex.choices.size, ex.choices.map { it.written }.toSet().size)
                            assertTrue(ex.choices.any { it.written == ex.target.written })
                        }
                        is Exercise.WordMatchPicture -> {
                            val w = WordCatalog.byId.getValue(ex.wordId)
                            assertTrue("Mot non déchiffrable étape 1 : ${w.written}", WordCatalog.isDecodableAt(w, 1))
                            assertTrue(ex.choiceWordIds.size in 2..4)
                            assertTrue(ex.wordId in ex.choiceWordIds)
                        }
                        is Exercise.WordBuildSyllables -> {
                            val w = WordCatalog.byId.getValue(ex.wordId)
                            assertTrue("Mot non déchiffrable étape 1 : ${w.written}", WordCatalog.isDecodableAt(w, 1))
                            assertTrue(ex.tilePool.size >= w.syllables.size)
                        }
                        is Exercise.WordOddOneOut -> {
                            assertEquals(4, ex.choiceWordIds.size)
                            assertEquals(4, ex.choiceWordIds.toSet().size)
                            assertTrue(ex.oddWordId in ex.choiceWordIds)
                            val sameCount = ex.choiceWordIds.count { it != ex.oddWordId && Step1Content.wordInitialSound(it) == ex.sharedGraphemeId }
                            assertEquals(3, sameCount)
                            assertFalse(Step1Content.wordInitialSound(ex.oddWordId) == ex.sharedGraphemeId)
                        }
                        is Exercise.LetterTrace, is Exercise.SyllableSlideBlend, is Exercise.SyllableBuild -> Unit
                    }
                }
            }
        }
    }

    @Test
    fun dueGraphemesArePrioritizedInGuidedAndReviewSessions() {
        val now = 20L * SpacedReview.DAY_MS
        val states = mapOf(
            "s" to GraphemeState("s", successDays = 1, lastSuccessDay = 10, srsStage = 0, nextReviewAt = now - 1000L),
        )
        val guided = Step1Generator.buildSession(SessionMode.GUIDED, 7, states, now, Random(1))
        assertTrue("Le son à revoir 's' doit apparaître en premier", "s" in guided.first().targetGraphemeIds)

        val review = Step1Generator.buildSession(SessionMode.REVIEW, 5, states, now, Random(1))
        assertTrue("Le son à revoir 's' doit apparaître en premier en révision", "s" in review.first().targetGraphemeIds)
    }

    @Test
    fun threeMistakeScaffoldingAndRetryQueueWork() {
        val ex = Exercise.LetterListenChoose("e1", "m", listOf("m", "a", "s"))
        val other = Exercise.LetterTrace("e2", "a")
        var state = SessionEngine.start(SessionMode.LETTERS, listOf(ex, other))

        // 1re erreur : réessayer (tous les choix restent, mais 'a' est mémorisé comme essayé)
        val r1 = SessionEngine.submitChoice(state, "a")
        state = r1.state
        assertEquals(FeedbackKind.TRY_AGAIN, r1.feedback)
        assertFalse(r1.solved)
        assertFalse(r1.needsPractice)
        assertTrue(state.eliminatedIds.isEmpty())
        assertEquals(setOf("a"), state.triedWrongIds)

        // 2e erreur : moins de choix (ramène à 2 choix : m + 1 seul distracteur)
        val r2 = SessionEngine.submitChoice(state, "a")
        state = r2.state
        assertEquals(FeedbackKind.FEWER_CHOICES, r2.feedback)
        assertEquals(setOf("a"), state.eliminatedIds)
        assertEquals(2, ex.choices.count { it !in state.eliminatedIds })

        // 3e erreur : montre la réponse + replanifie un rappel + needsPractice
        val r3 = SessionEngine.submitChoice(state, "s")
        state = r3.state
        assertEquals(FeedbackKind.SHOW_ANSWER, r3.feedback)
        assertTrue(state.revealCorrect)
        assertTrue(r3.needsPractice)
        assertTrue("m" in state.needsPracticeGraphemes)
        assertEquals(setOf("a", "s"), state.triedWrongIds)
        assertEquals(3, state.queue.size)
        assertTrue(state.queue.last().id.endsWith("_retry"))

        // Toucher la bonne réponse après révélation avance sans accorder de réussite SRS
        val rReveal = SessionEngine.submitChoice(state, "m")
        assertTrue(rReveal.solved)
        assertFalse(rReveal.recordSuccess)

        // Passer à l'exercice suivant remet triedWrongIds à vide
        val advanced = SessionEngine.advance(rReveal.state)
        assertTrue(advanced.triedWrongIds.isEmpty())
        assertTrue(advanced.lastWrongTiles.isEmpty())
    }

    @Test
    fun buildTileAssemblyUndoAndInteractiveCompletionWork() {
        val word = WordCatalog.byId.getValue("lama")
        val exBuild = Exercise.WordBuildSyllables("wb1", word.id, listOf("ma", "la", "si", "ro"))
        var st = SessionEngine.start(SessionMode.WORDS, listOf(exBuild))

        // Placement + annulation
        st = SessionEngine.tapBuildTile(st, "ma").state
        assertEquals(listOf("ma"), st.assembledTiles)
        st = SessionEngine.removeBuildSlot(st, 0)
        assertTrue(st.assembledTiles.isEmpty())

        // Mauvais ordre : mémorise lastWrongTiles brièvement tout en vidant assembledTiles
        st = SessionEngine.tapBuildTile(st, "ma").state
        val wrong = SessionEngine.tapBuildTile(st, "la")
        assertEquals(FeedbackKind.TRY_AGAIN, wrong.feedback)
        assertTrue(wrong.state.assembledTiles.isEmpty())
        assertEquals(listOf("ma", "la"), wrong.state.lastWrongTiles)
        st = wrong.state

        // Bonne construction : la + ma (efface lastWrongTiles)
        st = SessionEngine.tapBuildTile(st, "la").state
        assertTrue(st.lastWrongTiles.isEmpty())
        val done = SessionEngine.tapBuildTile(st, "ma")
        assertTrue(done.solved)
        assertTrue(done.recordSuccess)
        assertEquals(FeedbackKind.CORRECT, done.feedback)
        assertTrue(done.state.lastWrongTiles.isEmpty())

        // Exercice interactif (tracé / glisser-fusionner)
        val tr = SessionEngine.start(SessionMode.LETTERS, listOf(Exercise.LetterTrace("t1", "a")))
        val trRes = SessionEngine.completeInteractive(tr)
        assertTrue(trRes.solved)
        assertTrue(trRes.recordSuccess)
        assertEquals(1, trRes.state.progressCount)
    }
}

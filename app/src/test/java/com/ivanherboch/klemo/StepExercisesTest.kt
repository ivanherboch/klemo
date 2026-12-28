package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Step1Content
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.TileAudio
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordTileAudio
import com.ivanherboch.klemo.content.model
import com.ivanherboch.klemo.voice.spokenPiece
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Tests JVM purs du contenu, du générateur (étapes 1 à 6) et du moteur d'étayage. */
class StepExercisesTest {
    @Test
    fun strokesAndSyllablesAreValid() {
        assertEquals(9, Progression.stepOf(1).graphemeIds.size)
        for (gid in Progression.stepOf(1).graphemeIds) {
            val strokes = LetterStrokes.strokesFor(gid)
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
            assertEquals(syl.written, syl.graphemes.joinToString(""))
            assertTrue(syl.spoken.isNotBlank())
        }
        assertEquals("lot", StepContent.syllableByWritten.getValue("lo").spoken)
        assertEquals("mot", StepContent.syllableByWritten.getValue("mo").spoken)
        assertEquals("seau", StepContent.syllableByWritten.getValue("so").spoken)

        for (wid in Step1Content.noUSoundDistractors) {
            assertFalse("On entend « u » dans $wid", "son_u" in StepContent.wordSoundIds(wid))
        }
        for (wid in Step1Content.containsSoundWords.getValue("u")) {
            assertTrue("On n'entend pas « u » dans $wid", "son_u" in StepContent.wordSoundIds(wid))
        }
    }

    @Test
    fun allSixStepsRespectDecodableRuleAndAntiAmbiguityAcrossModes() {
        val rng = Random(42)
        val now = 10L * SpacedReview.DAY_MS
        for (step in 1..6) {
            for (mode in SessionMode.entries) {
                for (minutes in listOf(5, 7, 10)) {
                    val list = StepGenerator.buildSession(step, mode, minutes, emptyMap(), now, rng)
                    assertTrue("Séance vide pour étape $step/$mode/$minutes", list.isNotEmpty())
                    for (ex in list) {
                        when (ex) {
                            is Exercise.LetterListenChoose -> {
                                assertTrue("Choix hors 2..4 (étape $step): ${ex.choices}", ex.choices.size in 2..4)
                                assertEquals("Choix dupliqués (étape $step)", ex.choices.size, ex.choices.toSet().size)
                                assertTrue(ex.graphemeId in ex.choices)
                                assertNotEquals("h muet ne doit pas être en écoute audio", "h", ex.graphemeId)
                                assertFalse("h muet ne doit pas être un distracteur audio", "h" in ex.choices)
                                val sounds = ex.choices.mapNotNull { Progression.graphemeById[it]?.soundId }
                                assertEquals("Sons dupliqués dans LetterListenChoose (étape $step) : ${ex.choices}", ex.choices.size, sounds.toSet().size)
                                val displays = ex.choices.mapNotNull { Progression.graphemeById[it]?.display?.lowercase() }
                                assertEquals("Graphies dupliquées dans LetterListenChoose (étape $step) : ${ex.choices}", ex.choices.size, displays.toSet().size)
                                val spokens = ex.choices.mapNotNull { Progression.graphemeById[it]?.spoken?.lowercase() }
                                assertEquals("Prononciations dupliquées dans LetterListenChoose (étape $step) : ${ex.choices}", ex.choices.size, spokens.toSet().size)
                            }
                            is Exercise.LetterPictureMatch -> {
                                assertNotEquals("h muet ne doit pas être en association son/image", "h", ex.graphemeId)
                                val targetSound = Progression.graphemeById.getValue(ex.graphemeId).soundId
                                assertTrue(ex.choiceWordIds.size in 2..4)
                                assertEquals(ex.choiceWordIds.size, ex.choiceWordIds.toSet().size)
                                assertTrue(ex.correctWordId in ex.choiceWordIds)
                                for (wid in ex.choiceWordIds) {
                                    if (wid == ex.correctWordId) {
                                        if (ex.isInitial) {
                                            assertEquals("Cible $wid != $targetSound (étape $step)", targetSound, StepContent.wordInitialSoundId(wid))
                                        } else {
                                            assertTrue("Cible $wid ne contient pas $targetSound (étape $step)", targetSound in StepContent.wordSoundIds(wid))
                                        }
                                    } else {
                                        if (ex.isInitial) {
                                            assertFalse("Distracteur $wid commence aussi par $targetSound (étape $step)", StepContent.wordInitialSoundId(wid) == targetSound)
                                        } else {
                                            assertFalse("Distracteur $wid contient aussi $targetSound (étape $step)", targetSound in StepContent.wordSoundIds(wid))
                                        }
                                    }
                                }
                            }
                            is Exercise.LetterTrace -> {
                                assertTrue("Lettre non traçable (étape $step) : ${ex.graphemeId}", LetterStrokes.isTraceable(ex.graphemeId))
                            }
                            is Exercise.SyllableListenChoose -> {
                                assertTrue(ex.choices.size in 2..4)
                                assertEquals(ex.choices.size, ex.choices.map { it.written }.toSet().size)
                                assertEquals(
                                    "Homophones TTS dans SyllableListenChoose (étape $step) : ${ex.choices.map { "${it.written}(${it.spoken})" }}",
                                    ex.choices.size,
                                    ex.choices.map { it.spoken.lowercase() }.toSet().size,
                                )
                                assertTrue(ex.choices.any { it.written == ex.target.written })
                            }
                            is Exercise.WordMatchPicture -> {
                                val w = WordCatalog.byId.getValue(ex.wordId)
                                assertTrue("Mot à lire seul non déchiffrable étape $step : ${w.written}", ex.readAloud || WordCatalog.isDecodableAt(w, step))
                                assertTrue(ex.choiceWordIds.size in 2..3)
                                assertTrue(ex.wordId in ex.choiceWordIds)
                            }
                            is Exercise.WordListenChoose -> {
                                assertTrue(ex.choiceWordIds.size in 2..3)
                                assertTrue(ex.wordId in ex.choiceWordIds)
                                assertEquals("Mots trop ressemblants : $ex", ex.choiceWordIds.size, ex.choiceWordIds.map { WordCatalog.byId.getValue(it).initial }.toSet().size)
                            }
                            is Exercise.Look -> assertEquals("Chaque carte a son nom : $ex", ex.cards.size, ex.names.size)
                            is Exercise.Recite -> assertTrue("$ex", ex.items.size in 6..12 && ex.items.none { it != it.lowercase() })
                            is Exercise.DigitTrace -> assertTrue("$ex", LetterStrokes.isTraceable(ex.digit.toString()))
                            is Exercise.LineTrace -> assertTrue("$ex", LetterStrokes.isTraceable(ex.line.sign))
                            is Exercise.WriteSign -> assertTrue("Léo ne sait pas l'écrire : $ex", LetterStrokes.isTraceable(ex.sign.model))
                            is Exercise.WordBuildSyllables -> {
                                val w = WordCatalog.byId.getValue(ex.wordId)
                                assertTrue(ex.tilePool.size >= w.syllables.size)
                            }
                            is Exercise.WordOddOneOut -> {
                                assertEquals("Trois images au plus pour un enfant de 4-5 ans", 3, ex.choiceWordIds.size)
                                assertEquals(3, ex.choiceWordIds.toSet().size)
                                assertTrue(ex.oddWordId in ex.choiceWordIds)
                                val sharedSound = Progression.graphemeById[ex.sharedGraphemeId]?.soundId ?: ex.sharedGraphemeId
                                val sameCount = ex.choiceWordIds.count { it != ex.oddWordId && StepContent.wordInitialSoundId(it) == sharedSound }
                                assertEquals("Intrus invalide (étape $step) : $ex", 2, sameCount)
                                assertFalse("L'intrus partage le son $sharedSound (étape $step)", StepContent.wordInitialSoundId(ex.oddWordId) == sharedSound)
                            }
                            is Exercise.SyllableCount -> assertTrue("$ex", OralWords.count(ex.wordId) in ex.choices && ex.choices.toSet().size == 3)
                            is Exercise.RobotWord -> assertTrue("$ex", ex.wordId in ex.choiceWordIds && ex.choiceWordIds.toSet().size == 3)
                            is Exercise.SyllableSlideBlend, is Exercise.SyllableBuild, is Exercise.SyllableDrum -> Unit
                            is Exercise.PickCard -> assertTrue("$ex", ex.cards.size in 2..3 && ex.right in ex.cards.indices)
                            is Exercise.Arrange -> assertTrue("$ex", ex.pieces.all { piece -> piece.fits.isNotEmpty() || ex.pieces.size > ex.goal })
                            is Exercise.TouchLeo, is Exercise.Album -> fail("$ex : seulement avant quatre ans")
                        }
                    }
                }
            }
        }
    }

    @Test
    fun step3IncludesKlemoMilestoneAndEngineFlagsCelebration() {
        val now = 10L * SpacedReview.DAY_MS
        for (mode in listOf(SessionMode.GUIDED, SessionMode.WORDS)) {
            val session = StepGenerator.buildSession(3, mode, 7, emptyMap(), now, Random(7))
            val hasKlemo = session.any { ex ->
                ex.targetWordId == WordCatalog.KLEMO_ID
            }
            assertTrue("Le mot Klémo doit être présent à l'étape 3 en mode $mode", hasKlemo)
        }

        val klemoEx = Exercise.WordMatchPicture("wm_klemo", "klemo", listOf("klemo", "lama", "moto"))
        val st = SessionEngine.start(SessionMode.WORDS, listOf(klemoEx))
        val res = SessionEngine.submitChoice(st, "klemo")
        assertTrue(res.solved)
        assertTrue("celebratedKlemo doit être vrai après lecture de Klémo", res.state.celebratedKlemo)
    }

    @Test
    fun dueGraphemesArePrioritizedInGuidedAndLettersSessions() {
        val now = 20L * SpacedReview.DAY_MS
        val states = mapOf(
            "s" to GraphemeState("s", successDays = 1, lastSuccessDay = 10, srsStage = 0, nextReviewAt = now - 1000L),
        )
        val guided = StepGenerator.buildSession(1, SessionMode.GUIDED, 7, states, now, Random(1))
        assertTrue("Le son à revoir 's' doit apparaître en premier", "s" in guided.first().targetGraphemeIds)

        val letters = StepGenerator.buildSession(1, SessionMode.LETTERS, 5, states, now, Random(1))
        assertTrue("Le son à revoir 's' doit apparaître en premier dans Lettres", "s" in letters.first().targetGraphemeIds)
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
        // La carte touchée par erreur a dit non ; dans le jeu d'après, plus rien ne s'en souvient.
        assertEquals("s", rReveal.state.lastWrongId)
        assertNull(advanced.lastWrongId)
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

        // Une première syllabe juste reste en place après une erreur sur la suite
        val partly = SessionEngine.tapBuildTile(SessionEngine.tapBuildTile(st, "la").state, "si")
        assertEquals(FeedbackKind.FEWER_CHOICES, partly.feedback)
        assertEquals(listOf("la"), partly.state.assembledTiles)
        assertEquals(listOf("la", "si"), partly.state.lastWrongTiles)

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

    @Test
    fun everySyllableAndWordPieceIsSaidOnPurpose() {
        val bannedSpoken = setOf(
            "gnu", "guet", "dos", "vi", "chu", "fu", "ca", "ka", "ku",
            "gi", "ji", "se", "me", "ru", "mu", "be", "her", "ksa", "ksi", "kssa", "kssi", "gni", "gneu", "stie",
        )
        for (syl in StepContent.allSyllables) {
            assertFalse(
                "Syllabe ${syl.written} a un spoken risqué : ${syl.spoken}",
                syl.spoken.lowercase() in bannedSpoken,
            )
        }
        assertFalse("gnu ne doit plus être proposé", StepContent.allSyllables.any { it.written == "gnu" })
        assertTrue("gnon doit remplacer gnu", StepContent.syllableByWritten.containsKey("gnon"))
        assertEquals("cul", StepContent.syllableByWritten.getValue("cu").spoken)

        // Chaque tuile de chaque mot multi-syllabique du catalogue doit avoir une résolution audio explicite
        for (word in WordCatalog.all.filter { it.syllables.size >= 2 }) {
            for (tile in word.syllables) {
                if (!WordTileAudio.isSilent(word.id, tile.lowercase())) assertNotNull("Tuile sans audio explicite : word=${word.id}, tile=$tile", WordTileAudio.explicitRule(word.id, tile))
            }
        }

        // Surcharges contextuelles et tuiles problématiques
        assertEquals(TileAudio.Said("va"), WordTileAudio.of("wagon", "wa"))
        assertEquals(TileAudio.Said("zon"), WordTileAudio.of("maison", "son"))
        assertNull("Une finale muette ne se dit pas seule", WordTileAudio.heard("chaise", "se"))
        assertEquals("La même, seule, est une syllabe", StepContent.syllableByWritten.getValue("se").spoken, WordTileAudio.heard("lama", "se"))
        assertEquals(TileAudio.Said("chez"), WordTileAudio.of("rocher", "cher"))
        assertEquals(TileAudio.Said("yé"), WordTileAudio.of("cahier", "hier"))
        assertEquals(TileAudio.Said("zé"), WordTileAudio.of("fusee", "sée"))
        assertEquals(TileAudio.Sound("i"), WordTileAudio.of("ile", "î"))
        assertEquals(TileAudio.Said("air"), WordTileAudio.of("herbe", "her"))
        assertNull(WordTileAudio.heard("jambe", "be"))
        assertNull("Même quand elle n'est pas dans le mot", WordTileAudio.heard("lama", "be"))
        assertEquals(listOf("bas", "nane"), WordCatalog.byId.getValue("banane").let { word -> word.heardPieces.map(word::spokenPiece) })
        assertEquals("Un mot dont il ne reste qu'un morceau à dire se dit en entier", listOf("une robe"), WordCatalog.byId.getValue("robe").let { word -> word.heardPieces.map(word::spokenPiece) })
    }

    @Test
    fun vcSyllablesAndLetterOrderAreKept() {
        // 8 syllabes VC présentes à l'étape 1 sans modifier Step1Content.syllables (20 CV)
        assertEquals(20, Step1Content.syllables.size)
        assertEquals(8, Step1Content.vcSyllables.size)
        val step1Syls = StepContent.syllablesByStep.getValue(1)
        for (vc in Step1Content.vcSyllables) {
            assertEquals(vc.written, vc.graphemes.joinToString(""))
            assertTrue("Syllabe VC ${vc.written} absente de l'étape 1", step1Syls.any { it.written == vc.written })
        }

        // Syllabes fermées en ou ajoutées à l'étape 2
        val step2Syls = StepContent.syllablesByStep.getValue(2).map { it.written }.toSet()
        for (ou in listOf("our", "oul", "ouf")) {
            assertTrue("Syllabe $ou absente de l'étape 2", ou in step2Syls)
        }

        // Ordre étape 1 : a, l, i, m en tête, s toujours dernier
        assertEquals(listOf("a", "l", "i", "m", "o", "r", "u", "é", "s"), Progression.stepOf(1).graphemeIds)
    }
}

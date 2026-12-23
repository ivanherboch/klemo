package com.ivanherboch.klemo.feature

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.content.TileAudio
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class StepUiState(
    val step: Int = 1,
    val activeProfile: ChildProfile? = null,
    val letterStyle: LetterStyle = LetterStyle.UPPERCASE,
    val sessionMinutes: Int = 7,
    val graphemeStates: Map<String, GraphemeState> = emptyMap(),
    val speaking: Boolean = false,
    val mediaVolumeZero: Boolean = false,
    val session: ExerciseSessionState? = null,
    val highlightedWordId: String? = null,
    val nowMs: Long = 0L,
) {
    val stepGraphemeIds: List<String>
        get() = Progression.stepOf(step.coerceIn(1, 6)).graphemeIds

    val masteredCount: Int
        get() = stepGraphemeIds.count { gid ->
            graphemeStates[gid]?.let { SpacedReview.isMastered(it) } == true
        }

    val hasDueReview: Boolean
        get() = stepGraphemeIds.any { gid ->
            graphemeStates[gid]?.let { SpacedReview.isDue(it, nowMs) } == true
        }
}

/**
 * ViewModel unifié des 6 portes (étapes 1 à 6) :
 * - Enchaîne voix TTS (consigne) puis clips audio purs (`clip_son_*`) sans jamais se couper.
 * - Gère la lettre muette `h` (jamais associée à `clip_son_e`).
 * - Annonce les repères anti-miroir (`b, d, p, qu`) et célèbre la lecture de « Klémo » à la porte 3.
 * - Met en surbrillance chaque photo lorsqu'elle est nommée pendant la consigne.
 * - Attend la fin complète de la voix avant d'avancer automatiquement.
 * - Persiste la révision espacée (`SpacedReview`) sans jamais retirer une clé déjà gagnée.
 * - Débloque automatiquement la porte suivante dès que toutes les clés de la porte en cours sont gagnées.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class StepSessionViewModel(
    private val profileRepo: ProfileRepository,
    private val progressRepo: ProgressRepository,
    private val settingsRepo: SettingsRepository,
    private val voice: Voice,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {
    private val stepFlow = MutableStateFlow(1)
    private val sessionFlow = MutableStateFlow<ExerciseSessionState?>(null)
    private val highlightedWordIdFlow = MutableStateFlow<String?>(null)
    private var speechJob: Job? = null
    private var advanceJob: Job? = null

    private val activeProfileFlow = combine(profileRepo.profiles, settingsRepo.settings) { profiles, settings ->
        (profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull()) to settings
    }

    private val graphemesFlow = activeProfileFlow.flatMapLatest { (active, _) ->
        if (active == null) flowOf(emptyList()) else progressRepo.observeGraphemes(active.id)
    }

    val state: StateFlow<StepUiState> = combine(
        combine(activeProfileFlow, stepFlow) { pair, st -> pair to st },
        graphemesFlow,
        combine(sessionFlow, highlightedWordIdFlow) { s, h -> s to h },
        combine(voice.speaking, voice.engineInfo) { sp, info -> sp to info },
    ) { (pair, step), gs, (session, highlightedWordId), (speaking, info) ->
        val (active, settings) = pair
        val map = gs.associate {
            it.graphemeId to GraphemeState(
                graphemeId = it.graphemeId,
                successDays = it.successDays,
                lastSuccessDay = it.lastSuccessDay,
                masteredAt = it.masteredAt,
                srsStage = it.srsStage,
                nextReviewAt = it.nextReviewAt,
                lastReviewedAt = it.lastReviewedAt,
            )
        }
        StepUiState(
            step = step,
            activeProfile = active,
            letterStyle = settings.letterStyle,
            sessionMinutes = settings.sessionMinutes,
            graphemeStates = map,
            speaking = speaking,
            mediaVolumeZero = info.mediaVolumeZero,
            session = session,
            highlightedWordId = highlightedWordId,
            nowMs = clockMs(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StepUiState())

    fun openHub(step: Int = 1) {
        val safeStep = step.coerceIn(1, 6)
        cancelTimers()
        stepFlow.value = safeStep
        sessionFlow.value = null
        val msg = if (safeStep == 3) {
            "La porte de Clémo ! Touche un son, ou appuie sur lecture !"
        } else {
            "Porte $safeStep ! Touche un son, ou appuie sur lecture !"
        }
        speakInstruction(msg)
    }

    fun startSession(mode: SessionMode, step: Int = stepFlow.value) {
        val safeStep = step.coerceIn(1, 6)
        cancelTimers()
        stepFlow.value = safeStep
        val s = state.value
        val now = clockMs()
        val exercises = StepGenerator.buildSession(safeStep, mode, s.sessionMinutes, s.graphemeStates, now)
        if (exercises.isEmpty()) return
        val started = SessionEngine.start(mode, exercises)
        sessionFlow.value = started
        promptExercise(started.current)
    }

    internal fun startSessionForTest(mode: SessionMode, exercises: List<Exercise>, step: Int = 1) {
        cancelTimers()
        stepFlow.value = step.coerceIn(1, 6)
        sessionFlow.value = SessionEngine.start(mode, exercises)
    }

    fun exitSessionToHub() {
        cancelTimers()
        sessionFlow.value = null
        speakInstruction("Te voilà aux clés !")
    }

    fun closeAll() {
        cancelTimers()
        sessionFlow.value = null
        voice.stop()
    }

    fun repeatCurrent() {
        val sess = sessionFlow.value
        if (sess == null) {
            speakInstruction("Appuie sur le bouton vert pour jouer, ou touche une lettre !")
        } else if (sess.finished) {
            speakCelebration(sess)
        } else {
            promptExercise(sess.current)
        }
    }

    fun playGraphemeSound(gid: String) {
        cancelSpeech()
        if (gid == "h") {
            voice.speakInstruction("hache, la lettre muette", "s_silent_h")
            return
        }
        val def = Progression.graphemeById[gid] ?: return
        voice.play(
            VoiceItem(
                id = "s_sound_$gid",
                category = VoiceCategory.SOUND,
                written = def.display,
                spoken = def.spoken,
                clipKey = def.soundId,
            ),
            mode = PlaybackMode.TTS_PLAIN,
            spokenOverride = def.spoken,
        )
    }

    /** Joue le son pur du graphème suivi de son mot-repère (utile pour distinguer `y`/`y:j`, `w`/`w:v`, `c:s`, `g:j`, `s:z`). */
    fun playGraphemeWithExample(gid: String) {
        if (gid == "h") {
            speakSequence { sayTts("hache, la lettre muette, comme dans l'herbe") }
            return
        }
        val def = Progression.graphemeById[gid] ?: return
        val example = WordCatalog.byId[def.exampleWordId]
        speakSequence {
            sayClip(gid)
            if (example != null) {
                sayTts("comme dans ${example.spokenWithArticle}", pauseMs = 160L)
            }
        }
    }

    /** Prononce une syllabe précise à l'intérieur d'un mot en respectant les règles contextuelles vérifiées. */
    fun playWordSyllable(wordId: String, syllable: String) {
        val lower = syllable.lowercase()
        when (val audio = StepContent.audioForWordTile(wordId, syllable)) {
            is TileAudio.Clip -> playGraphemeSound(audio.graphemeId)
            is TileAudio.Tts -> {
                cancelSpeech()
                voice.speakInstruction(audio.spoken, "s_wsyl_${wordId}_$lower")
            }
        }
    }

    fun playSyllable(syl: SyllableOption) {
        cancelSpeech()
        voice.play(
            VoiceItem(
                id = "s_syl_${syl.written}",
                category = VoiceCategory.SYLLABLE,
                written = syl.written,
                spoken = syl.spoken,
            ),
            mode = PlaybackMode.TTS_PLAIN,
            spokenOverride = syl.spoken,
        )
    }

    fun playWordHint(wordId: String) {
        val w = WordCatalog.byId[wordId] ?: return
        cancelSpeech()
        voice.play(
            VoiceItem(
                id = "s_word_${w.id}",
                category = VoiceCategory.WORD,
                written = w.written,
                spoken = w.spokenWithArticle,
            ),
            mode = PlaybackMode.TTS_PLAIN,
            spokenOverride = w.spokenWithArticle,
        )
    }

    fun onChoiceSelected(choiceId: String) {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        highlightedWordIdFlow.value = null
        val res = SessionEngine.submitChoice(cur, choiceId)
        sessionFlow.value = res.state
        handleAttemptResult(ex, res.solved, res.recordSuccess, res.needsPractice, res.feedback)
    }

    fun onTileTapped(tile: String) {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        val res = SessionEngine.tapBuildTile(cur, tile)
        sessionFlow.value = res.state
        if (res.feedback == FeedbackKind.NONE) {
            val lower = tile.lowercase()
            if (ex is Exercise.SyllableBuild) {
                val consDisp = Progression.displayToken(ex.target.consonantId).lowercase()
                val vowDisp = Progression.displayToken(ex.target.vowelId).lowercase()
                val targetGid = when (lower) {
                    consDisp -> ex.target.consonantId
                    vowDisp -> ex.target.vowelId
                    in Progression.graphemeById -> lower
                    else -> Progression.graphemes.firstOrNull { it.display.lowercase() == lower }?.id
                }
                if (targetGid != null) {
                    playGraphemeSound(targetGid)
                } else {
                    cancelSpeech()
                    voice.speakInstruction(tile, "s_tile_$lower")
                }
                return
            }
            when (val audio = StepContent.audioForWordTile(ex.targetWordId, tile)) {
                is TileAudio.Clip -> playGraphemeSound(audio.graphemeId)
                is TileAudio.Tts -> {
                    cancelSpeech()
                    voice.speakInstruction(audio.spoken, "s_tile_$lower")
                }
            }
            return
        }
        handleAttemptResult(ex, res.solved, res.recordSuccess, res.needsPractice, res.feedback)
    }

    fun onRemoveSlot(slotIndex: Int) {
        val cur = sessionFlow.value ?: return
        sessionFlow.value = SessionEngine.removeBuildSlot(cur, slotIndex)
    }

    fun onInteractiveCompleted() {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        val res = SessionEngine.completeInteractive(cur)
        sessionFlow.value = res.state
        handleAttemptResult(ex, res.solved, res.recordSuccess, res.needsPractice, res.feedback)
    }

    fun nextExercise() {
        advanceJob?.cancel()
        highlightedWordIdFlow.value = null
        val cur = sessionFlow.value ?: return
        val next = SessionEngine.advance(cur)
        sessionFlow.value = next
        if (next.finished) {
            speakCelebration(next)
        } else {
            promptExercise(next.current)
        }
    }

    private fun handleAttemptResult(
        ex: Exercise,
        solved: Boolean,
        recordSuccess: Boolean,
        needsPractice: Boolean,
        feedback: FeedbackKind,
    ) {
        val profile = state.value.activeProfile
        val currentStep = stepFlow.value.coerceIn(1, 6)
        val now = clockMs()
        val epochDay = now / SpacedReview.DAY_MS

        if (recordSuccess && profile != null) {
            viewModelScope.launch {
                val newlyMastered = mutableSetOf<String>()
                for (gid in ex.targetGraphemeIds.distinct()) {
                    val old = state.value.graphemeStates[gid] ?: GraphemeState(gid)
                    val next = SpacedReview.recordSuccess(old, now, epochDay)
                    progressRepo.saveGrapheme(
                        GraphemeProgress(
                            profileId = profile.id,
                            graphemeId = gid,
                            successDays = next.successDays,
                            lastSuccessDay = next.lastSuccessDay,
                            masteredAt = next.masteredAt,
                            srsStage = next.srsStage,
                            nextReviewAt = next.nextReviewAt,
                            lastReviewedAt = next.lastReviewedAt,
                        ),
                    )
                    if (old.masteredAt == 0L && next.masteredAt > 0L) {
                        newlyMastered.add(gid)
                    }
                }
                if (newlyMastered.isNotEmpty()) {
                    sessionFlow.value = sessionFlow.value?.let { SessionEngine.markNewlyMastered(it, newlyMastered) }
                }
                ex.targetWordId?.let { wid ->
                    progressRepo.markWordRead(profile.id, wid, now)
                }
                // Débloque automatiquement la porte suivante quand toutes les clés de la porte en cours sont gagnées.
                val stepGids = Progression.stepOf(currentStep).graphemeIds
                val allMastered = stepGids.all { gid ->
                    gid in newlyMastered || state.value.graphemeStates[gid]?.let { SpacedReview.isMastered(it) } == true
                }
                if (allMastered && currentStep < 6 && profile.unlockedUpToStep < currentStep + 1) {
                    profileRepo.setUnlockedStep(profile.id, currentStep + 1)
                }
            }
        } else if (needsPractice && profile != null) {
            viewModelScope.launch {
                for (gid in ex.targetGraphemeIds.distinct()) {
                    val old = state.value.graphemeStates[gid] ?: GraphemeState(gid)
                    val next = SpacedReview.recordNeedsPractice(old, now)
                    progressRepo.saveGrapheme(
                        GraphemeProgress(
                            profileId = profile.id,
                            graphemeId = gid,
                            successDays = next.successDays,
                            lastSuccessDay = next.lastSuccessDay,
                            masteredAt = next.masteredAt, // une clé gagnée n'est jamais reprise !
                            srsStage = next.srsStage,
                            nextReviewAt = next.nextReviewAt,
                            lastReviewedAt = next.lastReviewedAt,
                        ),
                    )
                }
            }
        }

        when (feedback) {
            FeedbackKind.CORRECT -> {
                speakAfterCorrect(ex)
                if (solved) {
                    val speech = speechJob
                    advanceJob?.cancel()
                    advanceJob = viewModelScope.launch {
                        speech?.join()
                        voice.awaitIdle()
                        delay(650L)
                        nextExercise()
                    }
                }
            }
            FeedbackKind.TRY_AGAIN -> {
                speakSequence {
                    if (ex is Exercise.WordMatchPicture) {
                        val w = WordCatalog.byId[ex.wordId]
                        if (w != null && w.syllables.size >= 2) {
                            sayTts("Essaie encore ! Écoute la première syllabe :")
                            sayWordTile(w.id, w.syllables.first())
                            sayTts("Maintenant lis la suite !")
                        } else {
                            sayTts("Essaie encore ! Regarde bien les lettres.")
                        }
                    } else {
                        sayTts("Essaie encore !")
                        playExerciseCueOnly(ex)
                    }
                }
            }
            FeedbackKind.FEWER_CHOICES -> {
                speakSequence {
                    if (ex is Exercise.WordMatchPicture) {
                        sayTts("J'enlève une image. Touche chaque syllabe pour t'aider !")
                    } else {
                        sayTts("J'enlève un piège. Essaie encore !")
                        playExerciseCueOnly(ex)
                    }
                }
            }
            FeedbackKind.SHOW_ANSWER -> {
                speakSequence {
                    sayTts("Voici la bonne réponse !")
                    playAnswerReveal(ex)
                }
            }
            FeedbackKind.NONE -> Unit
        }
    }

    private fun promptExercise(ex: Exercise?) {
        if (ex == null) return
        speakSequence {
            when (ex) {
                is Exercise.LetterListenChoose -> {
                    val isSingle = Progression.graphemeById[ex.graphemeId]?.isSingleLetter == true
                    sayTts(if (isSingle) "Touche la lettre" else "Touche le son")
                    sayClip(ex.graphemeId)
                }
                is Exercise.LetterPictureMatch -> {
                    val isSingle = Progression.graphemeById[ex.graphemeId]?.isSingleLetter == true
                    sayTts(if (isSingle) "Trouve un mot avec la lettre" else "Trouve le son")
                    sayClip(ex.graphemeId)
                    tourPictures(ex.choiceWordIds) { highlightedWordIdFlow.value = it }
                }
                is Exercise.LetterTrace -> {
                    if (ex.graphemeId == "h") {
                        sayTts("Trace la lettre muette, hache !")
                    } else {
                        val isSingle = Progression.graphemeById[ex.graphemeId]?.isSingleLetter == true
                        val cue = if (state.value.letterStyle != LetterStyle.UPPERCASE) {
                            Progression.graphemeById[ex.graphemeId]?.mirrorCue
                        } else null
                        sayTts(if (isSingle) "Trace la lettre" else "Trace le son")
                        sayClip(ex.graphemeId)
                        if (cue != null) sayTts(cue)
                    }
                }
                is Exercise.SyllableSlideBlend -> {
                    sayTts("Glisse pour lire !")
                    sayClip(ex.syllable.consonantId)
                    sayClip(ex.syllable.vowelId)
                }
                is Exercise.SyllableListenChoose -> {
                    sayTts("Touche")
                    saySyllable(ex.target)
                }
                is Exercise.SyllableBuild -> {
                    sayTts("Fabrique")
                    saySyllable(ex.target)
                }
                is Exercise.WordBuildSyllables -> {
                    val w = WordCatalog.byId[ex.wordId]
                    sayTts("Fabrique le mot")
                    if (w != null) sayTts(w.spoken)
                }
                is Exercise.WordMatchPicture -> {
                    // Ne jamais lire le mot avant que l'enfant le déchiffre !
                    sayTts("Lis le mot et touche l'image !")
                }
                is Exercise.WordOddOneOut -> {
                    val isSingle = Progression.graphemeById[ex.sharedGraphemeId]?.isSingleLetter == true
                    tourPictures(ex.choiceWordIds) { highlightedWordIdFlow.value = it }
                    sayTts(if (isSingle) "Trois mots commencent par" else "Trois mots commencent par le son")
                    sayClip(ex.sharedGraphemeId)
                    sayTts("Trouve celui qui ne commence pas par")
                    sayClip(ex.sharedGraphemeId)
                }
            }
        }
    }

    private suspend fun SequenceScope.playExerciseCueOnly(ex: Exercise) {
        when (ex) {
            is Exercise.LetterListenChoose -> sayClip(ex.graphemeId)
            is Exercise.LetterPictureMatch -> sayClip(ex.graphemeId)
            is Exercise.LetterTrace -> {
                if (ex.graphemeId == "h") sayTts("hache, la lettre muette")
                else sayClip(ex.graphemeId)
            }
            is Exercise.SyllableSlideBlend -> saySyllable(ex.syllable)
            is Exercise.SyllableListenChoose -> saySyllable(ex.target)
            is Exercise.SyllableBuild -> saySyllable(ex.target)
            is Exercise.WordBuildSyllables -> WordCatalog.byId[ex.wordId]?.let { sayTts(it.spoken) }
            is Exercise.WordMatchPicture -> sayTts("Lis doucement chaque syllabe.")
            is Exercise.WordOddOneOut -> {
                sayTts("Cherche celui qui ne commence pas par")
                sayClip(ex.sharedGraphemeId)
            }
        }
    }

    private suspend fun SequenceScope.playAnswerReveal(ex: Exercise) {
        when (ex) {
            is Exercise.LetterListenChoose -> sayClip(ex.graphemeId)
            is Exercise.LetterPictureMatch -> WordCatalog.byId[ex.correctWordId]?.let { sayTts(it.spokenWithArticle) }
            is Exercise.SyllableListenChoose -> saySyllable(ex.target)
            is Exercise.SyllableBuild -> saySyllable(ex.target)
            is Exercise.WordBuildSyllables -> WordCatalog.byId[ex.wordId]?.let { sayTts(it.spokenWithArticle) }
            is Exercise.WordMatchPicture -> WordCatalog.byId[ex.wordId]?.let { sayTts(it.spokenWithArticle) }
            is Exercise.WordOddOneOut -> WordCatalog.byId[ex.oddWordId]?.let { sayTts(it.spokenWithArticle) }
            else -> Unit
        }
    }

    private fun speakAfterCorrect(ex: Exercise) {
        speakSequence {
            if (ex.targetWordId == "klemo") {
                sayTts("Incroyable ! Tu viens de lire Clémo, le nom de ton jeu !")
                return@speakSequence
            }
            when (ex) {
                is Exercise.SyllableSlideBlend -> {
                    saySyllable(ex.syllable)
                    sayTts("Bravo !")
                }
                is Exercise.WordMatchPicture -> {
                    val w = WordCatalog.byId[ex.wordId]
                    sayTts("Bravo !")
                    if (w != null) sayTts(w.spokenWithArticle)
                }
                is Exercise.WordBuildSyllables -> {
                    val w = WordCatalog.byId[ex.wordId]
                    sayTts("Bravo !")
                    if (w != null) sayTts(w.spokenWithArticle)
                }
                is Exercise.LetterPictureMatch -> {
                    val w = WordCatalog.byId[ex.correctWordId]
                    sayTts("Bravo !")
                    if (w != null) sayTts(w.spokenWithArticle)
                }
                is Exercise.WordOddOneOut -> {
                    val w = WordCatalog.byId[ex.oddWordId]
                    sayTts("Bravo !")
                    if (w != null) sayTts(w.spokenWithArticle)
                }
                else -> sayTts("Bravo !")
            }
        }
    }

    private fun speakCelebration(sess: ExerciseSessionState) {
        val countNew = sess.newlyMasteredGraphemes.size
        val msg = when {
            sess.celebratedKlemo -> "Bravo ! Tu sais lire Clémo, et tu as terminé ta séance !"
            countNew > 1 -> "Bravo ! Tu as gagné $countNew nouvelles clés dorées !"
            countNew == 1 -> "Bravo ! Tu as gagné une nouvelle clé dorée !"
            else -> "Bravo ! Tu as terminé ta séance !"
        }
        speakInstruction(msg)
    }

    private fun speakInstruction(text: String) {
        speakSequence { sayTts(text) }
    }

    private fun speakSequence(block: suspend SequenceScope.() -> Unit) {
        speechJob?.cancel()
        highlightedWordIdFlow.value = null
        speechJob = viewModelScope.launch {
            SequenceScope(voice).block()
        }
    }

    private fun cancelSpeech() {
        speechJob?.cancel()
        speechJob = null
        highlightedWordIdFlow.value = null
    }

    private fun cancelTimers() {
        cancelSpeech()
        advanceJob?.cancel()
        advanceJob = null
    }

    private class SequenceScope(private val voice: Voice) {
        private var first = true

        private suspend fun pauseBetween(ms: Long = 180L) {
            if (!first) {
                voice.awaitIdle()
                delay(ms)
            }
            first = false
        }

        suspend fun sayTts(text: String, pauseMs: Long = 180L) {
            pauseBetween(pauseMs)
            voice.speakInstruction(text, "s_tts_${text.hashCode()}")
        }

        suspend fun sayClip(graphemeId: String) {
            if (graphemeId == "h") {
                pauseBetween()
                voice.speakInstruction("hache, la lettre muette", "s_silent_h")
                return
            }
            val def = Progression.graphemeById[graphemeId] ?: return
            pauseBetween()
            voice.play(
                VoiceItem(
                    id = "s_clip_$graphemeId",
                    category = VoiceCategory.SOUND,
                    written = def.display,
                    spoken = def.spoken,
                    clipKey = def.soundId,
                ),
                mode = PlaybackMode.TTS_PLAIN,
                spokenOverride = def.spoken,
            )
        }

        suspend fun saySyllable(syl: SyllableOption) {
            pauseBetween()
            voice.play(
                VoiceItem(
                    id = "s_syl_${syl.written}",
                    category = VoiceCategory.SYLLABLE,
                    written = syl.written,
                    spoken = syl.spoken,
                ),
                mode = PlaybackMode.TTS_PLAIN,
                spokenOverride = syl.spoken,
            )
        }

        suspend fun sayWordTile(wordId: String, tile: String) {
            when (val audio = StepContent.audioForWordTile(wordId, tile)) {
                is TileAudio.Clip -> sayClip(audio.graphemeId)
                is TileAudio.Tts -> sayTts(audio.spoken)
            }
        }

        /** Visite guidée : illumine chaque photo brièvement pendant que son nom est prononcé. */
        suspend fun tourPictures(wordIds: List<String>, onHighlight: (String?) -> Unit) {
            try {
                for (wid in wordIds) {
                    val word = WordCatalog.byId[wid] ?: continue
                    pauseBetween(150L)
                    onHighlight(wid)
                    voice.speakInstruction(word.spokenWithArticle, "s_tour_$wid")
                    voice.awaitIdle()
                }
            } finally {
                onHighlight(null)
            }
        }
    }
}

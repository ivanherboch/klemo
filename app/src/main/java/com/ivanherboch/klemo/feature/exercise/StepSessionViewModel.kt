package com.ivanherboch.klemo.feature.exercise

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.AttemptResult
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.content.TileAudio
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordTileAudio
import com.ivanherboch.klemo.content.hasLessons
import com.ivanherboch.klemo.content.isEarGame
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.LessonTrack
import com.ivanherboch.klemo.data.LessonsDone
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.data.observeForActive
import com.ivanherboch.klemo.data.toProgress
import com.ivanherboch.klemo.data.toState
import com.ivanherboch.klemo.voice.SILENT_H_SPOKEN
import com.ivanherboch.klemo.voice.SpeechSequence
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.speak
import com.ivanherboch.klemo.voice.toNameItem
import com.ivanherboch.klemo.voice.toVoiceItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class StepUiState(
    /** Vrai une fois l'enfant, ses réglages et sa progression lus : une séance composée avant l'ignorerait. */
    val loaded: Boolean = false,
    val step: Int = 1,
    val activeProfile: ChildProfile? = null,
    val level: SchoolLevel = SchoolLevel.CP,
    val letterStyle: LetterStyle = LetterStyle.UPPERCASE,
    val sessionMinutes: Int = 7,
    val lessonsDone: LessonsDone = emptyMap(),
    val graphemeStates: Map<String, GraphemeState> = emptyMap(),
    val speaking: Boolean = false,
    val mediaVolumeZero: Boolean = false,
    val session: ExerciseSessionState? = null,
    val highlightedWordId: String? = null,
    /** Syllabe que Léo est en train de lire dans le mot affiché. */
    val readingSyllableIndex: Int? = null,
    /** Vrai quand l'enfant n'a plus rien touché malgré les relances : l'écran peut alors s'éteindre. */
    val resting: Boolean = false,
    val nowMs: Long = 0L,
)

/**
 * ViewModel unifié des 6 étapes :
 * - Enchaîne voix TTS (consigne) puis sons de lettres/graphèmes sans jamais se couper.
 * - Gère la lettre muette `h` (jamais associée à `clip_son_e`).
 * - Annonce les repères anti-miroir (`b, d, p, qu`) et célèbre la lecture de « Klémo » à l'étape 3.
 * - Met en surbrillance chaque photo lorsqu'elle est nommée pendant la consigne.
 * - Attend la fin complète de la voix avant d'avancer automatiquement.
 * - Tolère les gestes des tout-petits : double-tap ignoré, « Bravo » jamais relancé, et l'écran suivant
 *   n'accepte aucun appui pendant un court instant.
 * - Relance doucement la consigne si l'enfant ne fait rien ([IDLE_REMINDERS] fois au plus).
 * - Ne laisse jamais l'enfant bloqué : après une réponse montrée, la séance continue toute seule.
 * - Persiste la révision espacée (`SpacedReview`) sans jamais retirer une clé déjà gagnée.
 * - Débloque automatiquement l'étape suivante dès que toutes les clés de l'étape en cours sont gagnées.
 */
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
    private val readingSyllableFlow = MutableStateFlow<Int?>(null)
    private val restingFlow = MutableStateFlow(false)
    private var startJob: Job? = null
    private var speechJob: Job? = null
    private var advanceJob: Job? = null
    private var idleJob: Job? = null
    private var lockJob: Job? = null
    private var remindersArmed = false
    private var inputLocked = false
    private var appPaused = false

    /** Vrai tant que la question « Tu veux arrêter ? » est à l'écran. */
    private var askingLeave = false
    private var praiseIndex = 0

    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)

    val state: StateFlow<StepUiState> = combine(
        combine(activeProfile, stepFlow) { profile, step -> profile to step },
        activeProfile.observeForActive(progressRepo::observeGraphemes),
        combine(sessionFlow, highlightedWordIdFlow, readingSyllableFlow, restingFlow, ::SessionView),
        combine(voice.speaking, voice.engineInfo) { speaking, info -> speaking to info },
    ) { (profile, step), graphemes, view, (speaking, info) ->
        StepUiState(
            loaded = true,
            step = step,
            activeProfile = profile.active,
            level = profile.level,
            letterStyle = profile.settings.letterStyle,
            sessionMinutes = profile.settings.sessionMinutes,
            lessonsDone = profile.settings.lessonsDone,
            graphemeStates = graphemes.associate { it.graphemeId to it.toState() },
            speaking = speaking,
            mediaVolumeZero = info.mediaVolumeZero,
            session = view.session,
            highlightedWordId = view.highlightedWordId,
            readingSyllableIndex = view.readingSyllableIndex,
            resting = view.resting,
            nowMs = clockMs(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StepUiState())

    // ---- Vie de la séance ----

    /** [lessonNumber] : la leçon que l'enfant vient d'apprendre, pour les syllabes et les mots. */
    fun startSession(mode: SessionMode, step: Int = stepFlow.value, lessonNumber: Int = 0) {
        val safeStep = Progression.safeStep(step)
        cancelTimers()
        stepFlow.value = safeStep
        startJob = viewModelScope.launch {
            val s = state.first { it.loaded }
            val lesson = if (mode.hasLessons) Lessons.at(mode, safeStep, lessonNumber) else null
            fun lessonFor(kind: SessionMode) = lesson?.takeIf { it.mode == kind } ?: lessonToReview(kind, safeStep, s)
            val exercises = StepGenerator.buildSession(
                step = safeStep,
                mode = mode,
                sessionMinutes = s.sessionMinutes,
                graphemeStates = s.graphemeStates,
                nowMs = clockMs(),
                syllables = lessonFor(SessionMode.SYLLABLES),
                words = lessonFor(SessionMode.WORDS),
                level = s.level,
                firstName = s.activeProfile?.name.orEmpty(),
            )
            val started = SessionEngine.start(mode, exercises, lesson)
            sessionFlow.value = started
            val intro = when {
                mode == SessionMode.GUIDED -> "C'est parti !"
                lesson != null -> "On joue !"
                else -> "${mode.spokenTitle} !"
            }
            promptExercise(started.current, intro = intro)
        }
    }

    /** Hors leçon, on pioche parmi les leçons déjà faites et les suivantes toutes proches : les séances varient sans rien montrer de trop loin. */
    private fun lessonToReview(mode: SessionMode, step: Int, s: StepUiState): Lesson {
        val done = s.activeProfile?.let { s.lessonsDone[LessonTrack(it.id, mode, step)] }.orEmpty()
        return Lessons.nearby(mode, step, done, ahead = NEARBY_LESSONS).random()
    }

    internal fun startSessionForTest(mode: SessionMode, exercises: List<Exercise>, step: Int = 1) {
        cancelTimers()
        stepFlow.value = Progression.safeStep(step)
        sessionFlow.value = SessionEngine.start(mode, exercises)
    }

    fun closeAll() {
        startJob?.cancel()
        cancelTimers()
        appPaused = false
        askingLeave = false
        sessionFlow.value = null
        voice.stop()
    }

    /** L'application passe à l'arrière-plan : Léo se tait et attend. */
    fun onAppPaused() {
        if (sessionFlow.value == null) return
        appPaused = true
        idleJob?.cancel()
        cancelSpeech()
        voice.stop()
    }

    /** Retour dans l'application : Léo redonne la consigne en cours. */
    fun onAppResumed() {
        if (!appPaused) return
        appPaused = false
        val sess = sessionFlow.value ?: return
        if (askingLeave) {
            askLeave()
            return
        }
        // Une réponse trouvée ou montrée avance déjà toute seule vers l'exercice suivant.
        if (sess.finished || !sess.isSettled) repeatCurrent()
    }

    /** L'enfant touche l'écran : la relance repart de zéro. */
    fun onChildActivity() {
        if (remindersArmed) armIdleReminders()
    }

    /** L'enfant a touché « retour » en pleine séance : Léo demande avant de quitter. */
    fun askLeave() {
        cancelTimers()
        askingLeave = true
        speakInstruction("Tu veux arrêter ? Touche la maison. Pour continuer, touche le bouton vert !")
    }

    /** L'enfant préfère continuer : on reprend exactement là où il en était. */
    fun stayInSession() {
        askingLeave = false
        val sess = sessionFlow.value ?: return
        if (!sess.finished && sess.isSettled) advance() else repeatCurrent()
    }

    // ---- Réponses de l'enfant ----

    fun onChoiceSelected(choiceId: String) {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        // Appuis répétés : ni double erreur, ni « Bravo » relancé en boucle.
        if (inputLocked || cur.feedback == FeedbackKind.CORRECT) return
        val result = SessionEngine.submitChoice(cur, choiceId)
        if (cur.revealCorrect && !result.solved) return
        highlightedWordIdFlow.value = null
        applyResult(ex, result)
    }

    fun onTileTapped(tile: String) {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        if (inputLocked || cur.isSettled) return
        val result = SessionEngine.tapBuildTile(cur, tile)
        if (result.feedback != FeedbackKind.NONE) {
            applyResult(ex, result)
            return
        }
        // Le mot n'est pas encore complet : l'enfant entend simplement le morceau qu'il vient de poser.
        sessionFlow.value = result.state
        val tileId = "s_tile_${tile.lowercase()}"
        if (ex is Exercise.SyllableBuild) {
            val graphemeId = graphemeOfTile(ex.target, tile.lowercase())
            if (graphemeId != null) playSyllablePiece(graphemeId) else speakNow(tile, tileId)
        } else {
            playTile(ex.targetWordId, tile, tileId)
        }
    }

    /** Coup de tambour ou objet donné : Léo dit la syllabe frappée ou la quantité atteinte (« deux pommes ») ; à la fin, il conclut. */
    fun onNextTap() {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        if (inputLocked || cur.isSettled) return
        val result = SessionEngine.tapNext(cur)
        if (result.solved) {
            applyResult(ex, result)
        } else {
            sessionFlow.value = result.state
            val taps = result.state.assembledTiles
            taps.lastOrNull()?.let { speakNow(it, "s_tap_${ex.id}_${taps.size}") }
        }
    }

    fun onRemoveSlot(slotIndex: Int) {
        val cur = sessionFlow.value ?: return
        sessionFlow.value = SessionEngine.removeBuildSlot(cur, slotIndex)
    }

    fun onInteractiveCompleted() {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        if (cur.feedback == FeedbackKind.CORRECT) return
        applyResult(ex, SessionEngine.completeInteractive(cur))
    }

    /** Bouton « suivant » : un double appui ne saute jamais un exercice. */
    fun nextExercise() {
        if (inputLocked) return
        advance()
    }

    /** Une même tuile peut écrire plusieurs graphèmes : ceux de la syllabe cherchée passent d'abord. */
    private fun graphemeOfTile(target: SyllableOption, tile: String): String? = when (tile) {
        Progression.displayToken(target.consonantId).lowercase() -> target.consonantId
        Progression.displayToken(target.vowelId).lowercase() -> target.vowelId
        in Progression.graphemeById -> tile
        else -> Progression.graphemes.firstOrNull { it.display.lowercase() == tile }?.id
    }

    private fun applyResult(ex: Exercise, result: AttemptResult) {
        sessionFlow.value = result.state
        val profile = state.value.activeProfile
        when {
            profile == null -> Unit
            result.recordSuccess -> recordSuccess(ex, profile)
            result.needsPractice -> recordNeedsPractice(ex, profile)
        }
        react(ex, result)
    }

    /** Ce que Léo dit et ce que l'écran accepte après une réponse. */
    private fun react(ex: Exercise, result: AttemptResult) {
        when (result.feedback) {
            FeedbackKind.CORRECT -> {
                stopReminders()
                speakSequence { sayCorrect(ex, praise = ::nextPraise) }
                if (result.solved) advanceAfterSpeech(CORRECT_PAUSE_MS)
            }
            FeedbackKind.TRY_AGAIN -> {
                lockInput(MISTAKE_LOCK_MS)
                speakSequence { sayTryAgain(ex) }
            }
            FeedbackKind.FEWER_CHOICES -> {
                lockInput(MISTAKE_LOCK_MS)
                speakSequence { sayFewerChoices(ex) }
            }
            FeedbackKind.SHOW_ANSWER -> {
                lockInput(MISTAKE_LOCK_MS)
                stopReminders()
                speakSequence { sayAnswer(ex) }
                advanceAfterSpeech(REVEAL_PAUSE_MS)
            }
            FeedbackKind.NONE -> Unit
        }
    }

    // ---- Progression enregistrée ----

    private fun recordSuccess(ex: Exercise, profile: ChildProfile) {
        val step = stepFlow.value
        val now = clockMs()
        viewModelScope.launch {
            val newlyMastered = mutableSetOf<String>()
            for (graphemeId in ex.targetGraphemeIds.distinct()) {
                val old = graphemeState(graphemeId)
                val next = SpacedReview.recordSuccess(old, now, epochDay = now / SpacedReview.DAY_MS)
                progressRepo.saveGrapheme(next.toProgress(profile.id))
                if (!SpacedReview.isMastered(old) && SpacedReview.isMastered(next)) newlyMastered += graphemeId
            }
            if (newlyMastered.isNotEmpty()) {
                sessionFlow.value = sessionFlow.value?.let { SessionEngine.markNewlyMastered(it, newlyMastered) }
            }
            ex.targetWordId?.let { progressRepo.markWordRead(profile.id, it, now) }
            unlockNextStepIfReady(step, profile, newlyMastered)
        }
    }

    /** L'étape suivante s'ouvre toute seule quand toutes les clés de l'étape en cours sont gagnées, sans dépasser la classe de l'enfant. */
    private suspend fun unlockNextStepIfReady(step: Int, profile: ChildProfile, newlyMastered: Set<String>) {
        if (step >= state.value.level.maxStep || profile.unlockedUpToStep > step) return
        val allMastered = Progression.stepOf(step).graphemeIds.all {
            it in newlyMastered || SpacedReview.isMastered(graphemeState(it))
        }
        if (allMastered) profileRepo.setUnlockedStep(profile.id, step + 1)
    }

    /** Planifie un rappel ; une clé gagnée n'est jamais reprise. */
    private fun recordNeedsPractice(ex: Exercise, profile: ChildProfile) {
        val now = clockMs()
        viewModelScope.launch {
            for (graphemeId in ex.targetGraphemeIds.distinct()) {
                progressRepo.saveGrapheme(
                    SpacedReview.recordNeedsPractice(graphemeState(graphemeId), now).toProgress(profile.id),
                )
            }
        }
    }

    private fun graphemeState(graphemeId: String): GraphemeState =
        state.value.graphemeStates[graphemeId] ?: GraphemeState(graphemeId)

    private fun saveLessonDone(lesson: Lesson) {
        val profileId = state.value.activeProfile?.id ?: return
        viewModelScope.launch { settingsRepo.finishLesson(LessonTrack(profileId, lesson.mode, lesson.step), lesson.number) }
    }

    // ---- Enchaînement, verrous et relances ----

    private fun advance() {
        advanceJob?.cancel()
        highlightedWordIdFlow.value = null
        val cur = sessionFlow.value ?: return
        val next = SessionEngine.advance(cur)
        sessionFlow.value = next
        // Le doigt encore posé sur l'ancien écran ne doit pas répondre au nouveau.
        lockInput(NEW_EXERCISE_LOCK_MS)
        if (next.finished) {
            stopReminders()
            next.lesson?.let(::saveLessonDone)
            speakInstruction(celebrationPhrase(next, state.value.level))
        } else {
            promptExercise(next.current)
        }
    }

    /** Passe à la suite quand la voix a fini de parler, puis après [pauseMs]. */
    private fun advanceAfterSpeech(pauseMs: Long) {
        val speech = speechJob
        advanceJob?.cancel()
        advanceJob = viewModelScope.launch {
            awaitSilenceThen(pauseMs, speech)
            advance()
        }
    }

    private fun lockInput(ms: Long) {
        lockJob?.cancel()
        inputLocked = true
        lockJob = viewModelScope.launch {
            delay(ms)
            inputLocked = false
        }
    }

    private fun armIdleReminders() {
        idleJob?.cancel()
        remindersArmed = true
        restingFlow.value = false
        idleJob = viewModelScope.launch {
            repeat(IDLE_REMINDERS) {
                awaitSilenceThen(IDLE_DELAY_MS, speechJob)
                val sess = sessionFlow.value ?: return@launch
                if (sess.finished || sess.isSettled) return@launch
                promptExercise(sess.current, reminder = true)
            }
            awaitSilenceThen(IDLE_DELAY_MS, speechJob)
            restingFlow.value = true
        }
    }

    private suspend fun awaitSilenceThen(ms: Long, speech: Job?) {
        speech?.join()
        voice.awaitIdle()
        delay(ms)
    }

    private fun stopReminders() {
        idleJob?.cancel()
        idleJob = null
        remindersArmed = false
        restingFlow.value = false
    }

    private fun cancelTimers() {
        cancelSpeech()
        stopReminders()
        advanceJob?.cancel()
        advanceJob = null
        lockJob?.cancel()
        inputLocked = false
    }

    // ---- Voix ----

    /** Appui sur le mot avant toute erreur : encourage à lire sans jamais donner la réponse. */
    fun encourageReading() {
        speakInstruction("À toi de lire ! Suis les lettres avec ton doigt.")
    }

    fun repeatCurrent() {
        if (voice.engineInfo.value.mediaVolumeZero) voice.unmute()
        val sess = sessionFlow.value
        when {
            sess == null -> speakInstruction("Appuie sur le bouton vert pour jouer !")
            sess.finished -> speakInstruction(celebrationPhrase(sess, state.value.level))
            else -> promptExercise(sess.current)
        }
    }

    /** Le nom de la lettre : pendant qu'on la trace, ou sur une clé gagnée. */
    fun playLetterName(gid: String) {
        cancelSpeech()
        if (gid == Progression.SILENT_H) {
            voice.speakInstruction(SILENT_H_SPOKEN, SpeechSequence.SILENT_H_ID)
        } else {
            Progression.graphemeById[gid]?.let { voice.speak(it.toNameItem("s_sound_$gid")) }
        }
    }

    /** Un morceau de syllabe qu'on déplace : la voyelle se fait entendre, la consonne attend la syllabe entière. */
    fun playSyllablePiece(gid: String) {
        cancelSpeech()
        Progression.graphemeById[gid]?.takeUnless { it.isConsonant }?.let { voice.speak(it.toVoiceItem("s_sound_$gid")) }
    }

    /** Prononce une syllabe précise à l'intérieur d'un mot en respectant les règles contextuelles vérifiées. */
    fun playWordSyllable(wordId: String, syllable: String) {
        playTile(wordId, syllable, ttsId = "s_wsyl_${wordId}_${syllable.lowercase()}")
    }

    fun playSyllable(syl: SyllableOption) {
        cancelSpeech()
        voice.speak(syl.toVoiceItem(SpeechSequence.syllableVoiceId(syl)))
    }

    /** Fin de séance : une carte trouvée se réécoute, avec sa phrase. */
    fun playAnswer(answer: String) = speakNow(answer, "s_answer_${answer.hashCode()}")

    /** Dans les jeux d'oreille, le mot est dit sans article : « un » compterait pour une syllabe de plus. */
    fun playWordHint(wordId: String) {
        val word = WordCatalog.byId[wordId] ?: return
        val session = sessionFlow.value
        val item = word.toVoiceItem("s_word_${word.id}")
        cancelSpeech()
        voice.speak(if (session?.mode == SessionMode.EARS || session?.current?.isEarGame == true) item.copy(spoken = word.spoken) else item)
    }

    private fun playTile(wordId: String?, tile: String, ttsId: String) {
        when (val audio = WordTileAudio.of(wordId, tile)) {
            is TileAudio.Clip -> playSyllablePiece(audio.graphemeId)
            is TileAudio.Tts -> speakNow(audio.spoken, ttsId)
        }
    }

    private fun speakNow(text: String, id: String) {
        cancelSpeech()
        voice.speakInstruction(text, id)
    }

    /** Donne la consigne. [intro] n'est dite qu'au début de la séance. */
    private fun promptExercise(ex: Exercise?, intro: String? = null, reminder: Boolean = false) {
        if (ex == null) return
        speakSequence {
            if (intro != null) say(intro)
            sayPrompt(
                ex,
                reminder,
                onHighlight = { highlightedWordIdFlow.value = it },
                onSyllable = { readingSyllableFlow.value = it },
            )
        }
        if (!reminder && !appPaused) armIdleReminders()
    }

    private fun nextPraise(): String = PRAISES[praiseIndex++ % PRAISES.size]

    private fun speakInstruction(text: String) {
        speakSequence { say(text) }
    }

    private fun speakSequence(block: suspend SpeechSequence.() -> Unit) {
        cancelSpeech()
        if (appPaused) return
        speechJob = viewModelScope.launch { SpeechSequence(voice).block() }
    }

    private fun cancelSpeech() {
        speechJob?.cancel()
        speechJob = null
        highlightedWordIdFlow.value = null
        readingSyllableFlow.value = null
    }

    /** Ce que la séance change à l'écran. */
    private class SessionView(
        val session: ExerciseSessionState?,
        val highlightedWordId: String?,
        val readingSyllableIndex: Int?,
        val resting: Boolean,
    )

    companion object {
        /** Silence toléré avant que Léo ne redonne la consigne. */
        const val IDLE_DELAY_MS = 12_000L

        /** Nombre maximal de relances : Léo aide, il n'insiste pas. */
        const val IDLE_REMINDERS = 2

        /** Après une erreur, laisse le temps d'écouter et absorbe les doubles appuis. */
        const val MISTAKE_LOCK_MS = 700L

        /** Au changement d'écran, ignore le doigt encore en train de taper. */
        const val NEW_EXERCISE_LOCK_MS = 450L

        /** Temps pour savourer la réussite avant de passer à la suite. */
        private const val CORRECT_PAUSE_MS = 650L

        /** Temps pour regarder la réponse montrée avant de passer à la suite. */
        const val REVEAL_PAUSE_MS = 2_500L

        /** Leçons à venir que la séance « Jouer » peut déjà faire découvrir. */
        private const val NEARBY_LESSONS = 3

        private val PRAISES = listOf("Bravo !", "Super !", "Bien joué !", "Génial !")
    }
}

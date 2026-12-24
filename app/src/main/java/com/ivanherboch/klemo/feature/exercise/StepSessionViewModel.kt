package com.ivanherboch.klemo.feature.exercise

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.AttemptResult
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.JOURNAL_DAYS
import com.ivanherboch.klemo.content.LeoPart
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SlateReading
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.content.TileAudio
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordTileAudio
import com.ivanherboch.klemo.content.hasLessons
import com.ivanherboch.klemo.content.hesitationsOf
import com.ivanherboch.klemo.content.isEarGame
import com.ivanherboch.klemo.content.practises
import com.ivanherboch.klemo.content.skill
import com.ivanherboch.klemo.data.ActiveProfile
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.LessonTrack
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.data.hasKeysOf
import com.ivanherboch.klemo.data.observeForActive
import com.ivanherboch.klemo.data.playedGame
import com.ivanherboch.klemo.data.skillsFor
import com.ivanherboch.klemo.data.toProgress
import com.ivanherboch.klemo.data.toStates
import com.ivanherboch.klemo.data.toTraces
import com.ivanherboch.klemo.feature.rest.TimeLeft
import com.ivanherboch.klemo.feature.slate.PatientReader
import com.ivanherboch.klemo.feature.slate.isWritten
import com.ivanherboch.klemo.voice.Again
import com.ivanherboch.klemo.voice.Echo
import com.ivanherboch.klemo.voice.SILENT_H_SPOKEN
import com.ivanherboch.klemo.voice.SpeechSequence
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.play
import com.ivanherboch.klemo.voice.speak
import com.ivanherboch.klemo.voice.toNameItem
import com.ivanherboch.klemo.voice.toVoiceItem
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class StepUiState(
    val activeProfile: ChildProfile? = null,
    val level: SchoolLevel = SchoolLevel.CP,
    val letterStyle: LetterStyle = LetterStyle.UPPERCASE,
    val graphemeStates: Map<String, GraphemeState> = emptyMap(),
    val speaking: Boolean = false,
    /** Vrai tant que Léo donne une consigne ou une aide : les réponses attendent qu'il ait fini. */
    val listening: Boolean = false,
    val mediaVolumeZero: Boolean = false,
    val session: ExerciseSessionState? = null,
    val highlightedWordId: String? = null,
    /** Syllabe que Léo est en train de lire dans le mot affiché. */
    val readingSyllableIndex: Int? = null,
    val slate: SlateState = SlateState(),
    /** Vrai quand l'enfant n'a plus rien touché malgré les relances : l'écran peut alors s'éteindre. */
    val resting: Boolean = false,
)

/** L'ardoise d'un exercice où l'on écrit. */
@Immutable
data class SlateState(
    /** Change chaque fois qu'elle s'efface. */
    val page: Int = 0,
    /** Change chaque fois que Léo y écrit le modèle ; zéro tant qu'il n'a rien montré. */
    val shows: Int = 0,
    /** Essais que Léo n'a pas reconnus. */
    val misses: Int = 0,
    /** Léo a reconnu ce qu'il attendait : l'encre devient dorée. */
    val read: Boolean = false,
) {
    /** Le modèle reste sous le doigt. */
    val stays: Boolean get() = misses >= MISSES_BEFORE_FOLLOWING

    companion object {
        /** Une fois de mémoire, une fois en repassant sur le modèle, puis on passe à la suite. */
        const val MISSES_BEFORE_FOLLOWING = 2
        const val MOST_MISSES = 3
    }
}

/**
 * ViewModel unifié des 6 étapes :
 * - Enchaîne voix TTS (consigne) puis sons de lettres/graphèmes sans jamais se couper.
 * - Gère la lettre muette `h` (jamais associée à `clip_son_e`).
 * - Annonce les repères anti-miroir (`b, d, p, qu`) et célèbre la lecture de « Klémo » à l'étape 3.
 * - Met en surbrillance chaque photo lorsqu'elle est nommée pendant la consigne.
 * - Attend la fin complète de la voix avant d'avancer automatiquement.
 * - N'accepte aucune réponse tant que la consigne n'est pas finie : l'enfant écoute d'abord, puis choisit.
 * - Tolère les gestes des tout-petits : double-tap ignoré, « Bravo » jamais relancé, et l'écran suivant
 *   n'accepte aucun appui pendant un court instant.
 * - Relance doucement la consigne si l'enfant ne fait rien ([IDLE_REMINDERS] fois au plus).
 * - Ne laisse jamais l'enfant bloqué : après une réponse montrée, la séance continue toute seule.
 * - Persiste la révision espacée (`SpacedReview`) sans jamais retirer une clé déjà gagnée.
 * - Suit chaque savoir-faire ([Skill]) pour que les jeux suivants se simplifient ou se corsent.
 * - Débloque automatiquement l'étape suivante dès que toutes les clés de l'étape en cours sont gagnées.
 */
class StepSessionViewModel(
    private val profileRepo: ProfileRepository,
    private val progressRepo: ProgressRepository,
    private val settingsRepo: SettingsRepository,
    private val voice: Voice,
    private val reader: PatientReader,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    /** Où se compose une séance : dans l'application, hors du fil de l'écran. */
    private val work: CoroutineContext = EmptyCoroutineContext,
) : ViewModel() {
    private val sessionFlow = MutableStateFlow<ExerciseSessionState?>(null)
    private val highlightedWordIdFlow = MutableStateFlow<String?>(null)
    private val readingSyllableFlow = MutableStateFlow<Int?>(null)
    private val restingFlow = MutableStateFlow(false)
    private val slateFlow = MutableStateFlow(SlateState())

    /** Léo donne une consigne, une question ou une aide. Un petit son que l'enfant déclenche lui-même n'en est pas une. */
    private val listeningFlow = MutableStateFlow(false)
    private var startJob: Job? = null

    /** L'ouverture de l'écran à laquelle répond la séance en cours. */
    private var opened: Int? = null
    private var speechJob: Job? = null
    private var advanceJob: Job? = null
    private var idleJob: Job? = null
    private var lockJob: Job? = null
    private var readJob: Job? = null
    private var remindersArmed = false
    private var inputLocked = false
    private var appPaused = false

    /** Vrai tant que la question « Tu veux arrêter ? » est à l'écran. */
    private var askingLeave = false
    private var praiseIndex = 0

    /** Le temps de jeu, demandé entre deux exercices ; nul s'il n'est pas compté. */
    private var timeLeft: TimeLeft? = null
    private val echo = Echo(clockMs)

    /** Étape de la séance en cours. */
    private var step = 1

    /** Savoir-faire de l'enfant qui joue, tenus à jour pendant la séance, et sa classe au moment où elle a été composée. */
    private var skills: Map<Skill, SkillState> = emptyMap()
    private var skillsLevel = SchoolLevel.CP

    /** Pour le journal : l'enfant qui joue, depuis quand l'exercice est à l'écran, et comment il s'est fini. */
    private var playerId: Long? = null
    private var shownAt = 0L
    private var outcome: Outcome? = null

    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)
    private val graphemeStates = activeProfile.observeForActive(progressRepo::observeGraphemes).map { it.toStates() }

    val state: StateFlow<StepUiState> = combine(
        activeProfile,
        graphemeStates,
        combine(sessionFlow, highlightedWordIdFlow, readingSyllableFlow, restingFlow, slateFlow, ::SessionView),
        combine(voice.speaking, listeningFlow, voice.engineInfo, ::Triple),
    ) { profile, graphemes, view, (speaking, listening, info) ->
        StepUiState(
            activeProfile = profile.active,
            level = profile.level,
            letterStyle = profile.settings.letterStyle,
            graphemeStates = graphemes,
            speaking = speaking,
            listening = listening,
            mediaVolumeZero = info.mediaVolumeZero,
            session = view.session,
            highlightedWordId = view.highlightedWordId,
            readingSyllableIndex = view.readingSyllableIndex,
            slate = view.slate,
            resting = view.resting,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StepUiState())

    // ---- Vie de la séance ----

    /**
     * [lessonNumber] : la leçon que l'enfant vient d'apprendre, pour les syllabes et les mots.
     * [opening] change à chaque ouverture de l'écran : s'il est déjà connu, Android n'a fait que redessiner l'écran en plein jeu, et la séance continue.
     */
    fun startSession(mode: SessionMode, step: Int, lessonNumber: Int = 0, timeLeft: TimeLeft? = null, opening: Int? = null) {
        if (opening != null && opening == opened) return
        opened = opening ?: opened
        val safeStep = Progression.safeStep(step)
        cancelTimers()
        this.timeLeft = timeLeft
        this.step = safeStep
        startJob = viewModelScope.launch {
            // Relus à la source : [state] peut encore porter l'enfant de la séance d'avant, avec sa classe et ses progrès.
            val child = activeProfile.first()
            val now = clockMs()
            skillsLevel = child.level
            playerId = child.active?.id
            val since = now - JOURNAL_DAYS * SpacedReview.DAY_MS
            val games = activeProfile.observeForActive { progressRepo.observeGames(it, since) }.first()
            skills = activeProfile.observeForActive(progressRepo::observeSkills).first().skillsFor(child.level)
            val lesson = if (mode.hasLessons) Lessons.at(mode, safeStep, lessonNumber) else null
            val sounds = graphemeStates.first()
            val book = skills
            val exercises = withContext(work) {
                fun lessonFor(kind: SessionMode) = lesson?.takeIf { it.mode == kind } ?: lessonToReview(kind, safeStep, child)
                val hesitations = games.toTraces().filter { it.level == child.level && it.playedAt <= now }.hesitationsOf()
                StepGenerator.buildSession(
                    step = safeStep,
                    mode = mode,
                    sessionMinutes = child.settings.sessionMinutes,
                    graphemeStates = sounds,
                    nowMs = now,
                    syllables = lessonFor(SessionMode.SYLLABLES),
                    words = lessonFor(SessionMode.WORDS),
                    level = child.level,
                    firstName = child.active?.name.orEmpty(),
                    skills = SkillBook(book, now, hesitations),
                    programme = child.programme,
                )
            }
            val started = SessionEngine.start(mode, exercises, lesson, sure = skills.values.filter { it.isAcquired }.map { it.skill }.toSet())
            freshSlate()
            shownAt = clockMs()
            outcome = null
            sessionFlow.value = started
            // Le lecteur se prépare pendant que Léo parle, s'il doit servir.
            if (exercises.any { it is Exercise.WriteSign }) launch { reader.prepare() }
            val intro = when {
                mode == SessionMode.GUIDED -> "C'est parti !"
                lesson != null -> "On joue !"
                else -> "${mode.spokenTitle} !"
            }
            promptExercise(started.current, intro = listOfNotNull(intro, started.current?.let(::novelty)).joinToString(" "))
        }
    }

    /** Hors leçon, on pioche parmi les leçons déjà faites et les suivantes toutes proches : les séances varient sans rien montrer de trop loin. */
    private fun lessonToReview(mode: SessionMode, step: Int, child: ActiveProfile): Lesson {
        val done = child.active?.let { child.settings.lessonsDone[LessonTrack(it.id, mode, step)] }.orEmpty()
        return Lessons.nearby(mode, step, done, ahead = NEARBY_LESSONS).random()
    }

    internal fun startSessionForTest(mode: SessionMode, exercises: List<Exercise>, step: Int = 1) {
        cancelTimers()
        this.step = Progression.safeStep(step)
        freshSlate()
        sessionFlow.value = SessionEngine.start(mode, exercises)
    }

    fun closeAll() {
        opened = null
        startJob?.cancel()
        writeInJournal()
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
        shownAt = clockMs()
        val sess = sessionFlow.value ?: return
        if (askingLeave) {
            askLeave()
            return
        }
        // Une réponse trouvée ou montrée avance déjà toute seule vers l'exercice suivant.
        if (sess.finished || !sess.isSettled) sayAgain()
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
        if (!sess.finished && sess.isSettled) advance() else sayAgain()
    }

    // ---- Réponses de l'enfant ----

    fun onChoiceSelected(choiceId: String) {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        // Appuis répétés : ni double erreur, ni « Bravo » relancé en boucle.
        if (answersClosed || cur.feedback == FeedbackKind.CORRECT) return
        val result = SessionEngine.submitChoice(cur, choiceId)
        if (cur.revealCorrect && !result.solved) return
        highlightedWordIdFlow.value = null
        // Sur Léo, l'enfant apprend aussi le nom de ce qu'il a touché à la place.
        val touched = if (ex is Exercise.TouchLeo && !result.solved) "Ici, ${LeoPart.valueOf(choiceId).shown.replaceFirstChar { it.lowercase() }}." else null
        applyResult(ex, result, touched)
    }

    /** Une pièce posée sur le plateau : Léo la nomme, ou dit pourquoi elle revient. */
    fun onPiecePlaced(piece: Int, spot: Int) {
        val cur = sessionFlow.value ?: return
        val ex = cur.current as? Exercise.Arrange ?: return
        if (answersClosed || cur.isSettled) return
        val result = SessionEngine.place(cur, piece, spot)
        when {
            result.state === cur -> return
            result.feedback == FeedbackKind.TRY_AGAIN -> {
                sessionFlow.value = result.state
                lockInput(MISTAKE_LOCK_MS)
                speakSequence(listen = true) { sayMisplaced(ex, piece, spot) }
            }
            result.solved -> applyResult(ex, result, ex.said(piece, result.state.placed))
            else -> {
                sessionFlow.value = result.state
                ex.said(piece, result.state.placed).takeIf { it.isNotEmpty() }?.let { speakNow(it, "s_piece_${ex.id}_$piece") }
            }
        }
    }

    fun onTileTapped(tile: String) {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        if (answersClosed || cur.isSettled) return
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
            if (graphemeId != null) sayPiece(graphemeId) else speakNow(tile, tileId)
        } else {
            playTile(ex.targetWordId, tile, tileId)
        }
    }

    /** Coup de tambour, objet donné ou wagon ajouté : Léo dit la syllabe frappée, la quantité atteinte (« deux pommes ») ou le jour suivant ; à la fin, il conclut. */
    fun onNextTap() {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        if (answersClosed || cur.isSettled) return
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
        if (answersClosed) return
        val cur = sessionFlow.value ?: return
        sessionFlow.value = SessionEngine.removeBuildSlot(cur, slotIndex)
    }

    fun onInteractiveCompleted() {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        if (cur.feedback == FeedbackKind.CORRECT) return
        if (ex is Exercise.Album && cur.page < ex.book.pages - 1) {
            if (answersClosed) return
            val turned = SessionEngine.turnPage(cur)
            sessionFlow.value = turned
            speakSequence(listen = true) { sayPage(ex, turned.page) }
            return
        }
        val result = SessionEngine.completeInteractive(cur)
        if (ex is Exercise.Look || ex is Exercise.Album) {
            // Rien n'était à trouver : pas de « Bravo », le jeu suit tout de suite.
            if (answersClosed) return
            sessionFlow.value = result.state
            advance()
        } else {
            applyResult(ex, result)
        }
    }

    /** Un doigt se pose sur l'ardoise : l'enfant n'a pas fini, Léo attend. */
    fun onWriting() {
        readJob?.cancel()
    }

    /** Le doigt se lève : si l'enfant ne reprend pas, Léo lit. */
    fun onWritten(ink: Ink) {
        val ex = sessionFlow.value?.current as? Exercise.WriteSign ?: return
        if (answersClosed || !ink.isWritten) return
        readJob?.cancel()
        readJob = viewModelScope.launch { onRead(ex, reader.read(ink, ex.sign)) }
    }

    private fun onRead(ex: Exercise.WriteSign, reading: SlateReading) {
        val cur = sessionFlow.value ?: return
        if (cur.current?.id != ex.id || cur.isSettled) return
        val slate = slateFlow.value
        val seen = reading as? SlateReading.Sign
        // À l'envers, Léo remontre une fois ; ensuite, il accepte.
        if (seen?.sign == ex.sign && (!seen.mirrored || slate.misses > 0)) {
            slateFlow.value = slate.copy(read = true)
            onInteractiveCompleted()
            return
        }
        val misses = slate.misses + 1
        lockInput(MISTAKE_LOCK_MS)
        if (misses < SlateState.MOST_MISSES) {
            speakSequence(listen = true) { sayMissed(ex, reading, follow = misses >= SlateState.MISSES_BEFORE_FOLLOWING) { showModel(misses) } }
            armIdleReminders()
        } else {
            stopReminders()
            sessionFlow.value = SessionEngine.leaveInteractive(cur)
            state.value.activeProfile?.let { recordSkill(ex, Outcome.HELPED, it) }
            speakSequence(listen = true) { sayGoodTry() }
            advanceAfterSpeech(CORRECT_PAUSE_MS)
        }
    }

    /** L'ardoise s'efface, et Léo y écrit le modèle : plus rien à lire. */
    private fun showModel(misses: Int = slateFlow.value.misses) {
        readJob?.cancel()
        slateFlow.update { it.copy(page = it.page + 1, shows = it.shows + 1, misses = misses) }
    }

    /** Bouton « suivant » : un double appui ne saute jamais un exercice. */
    fun nextExercise() {
        if (answersClosed) return
        advance()
    }

    /** Une même tuile peut écrire plusieurs graphèmes : ceux de la syllabe cherchée passent d'abord. */
    private fun graphemeOfTile(target: SyllableOption, tile: String): String? = when (tile) {
        Progression.displayToken(target.consonantId).lowercase() -> target.consonantId
        Progression.displayToken(target.vowelId).lowercase() -> target.vowelId
        in Progression.graphemeById -> tile
        else -> Progression.graphemes.firstOrNull { it.display.lowercase() == tile }?.id
    }

    /** [first] : ce que Léo dit d'abord de ce que l'enfant vient de toucher. */
    private fun applyResult(ex: Exercise, result: AttemptResult, first: String? = null) {
        sessionFlow.value = result.state
        val profile = state.value.activeProfile
        when {
            profile == null -> Unit
            result.recordSuccess -> recordSuccess(ex, profile)
            result.needsPractice -> recordNeedsPractice(ex, profile)
        }
        val outcome = result.outcome
        if (profile != null && outcome != null) recordSkill(ex, outcome, profile)
        react(ex, result, first?.takeIf { it.isNotEmpty() })
    }

    /** Ce que Léo dit et ce que l'écran accepte après une réponse. */
    private fun react(ex: Exercise, result: AttemptResult, first: String?) {
        when (result.feedback) {
            FeedbackKind.CORRECT -> {
                stopReminders()
                speakSequence {
                    first?.let { say(it) }
                    sayCorrect(ex, praise = ::nextPraise)
                }
                if (result.solved) advanceAfterSpeech(CORRECT_PAUSE_MS)
            }
            FeedbackKind.TRY_AGAIN -> {
                lockInput(MISTAKE_LOCK_MS)
                speakSequence(listen = true) {
                    first?.let { say(it) }
                    sayTryAgain(ex)
                }
            }
            FeedbackKind.FEWER_CHOICES -> {
                lockInput(MISTAKE_LOCK_MS)
                speakSequence(listen = true) {
                    first?.let { say(it) }
                    sayFewerChoices(ex)
                }
            }
            FeedbackKind.SHOW_ANSWER -> {
                lockInput(MISTAKE_LOCK_MS)
                stopReminders()
                speakSequence(listen = true) { sayAnswer(ex) }
                advanceAfterSpeech(REVEAL_PAUSE_MS)
            }
            FeedbackKind.NONE -> Unit
        }
    }

    // ---- Progression enregistrée ----

    private fun recordSuccess(ex: Exercise, profile: ChildProfile) {
        val step = this.step
        val now = clockMs()
        viewModelScope.launch {
            val newlyMastered = mutableSetOf<String>()
            for (graphemeId in ex.targetGraphemeIds.distinct()) {
                val old = graphemeState(graphemeId)
                val next = SpacedReview.recordSuccess(old, now)
                progressRepo.saveGrapheme(next.toProgress(profile.id))
                if (!SpacedReview.isMastered(old) && SpacedReview.isMastered(next)) newlyMastered += graphemeId
            }
            if (newlyMastered.isNotEmpty()) {
                sessionFlow.value = sessionFlow.value?.let { SessionEngine.markNewlyMastered(it, newlyMastered) }
            }
            ex.targetWordId?.let { progressRepo.markWordRead(profile.id, it, now) }
            if (newlyMastered.isNotEmpty()) unlockNextStepIfReady(step, profile)
        }
    }

    /**
     * L'étape suivante s'ouvre toute seule quand l'enfant gagne la dernière clé de l'étape en cours, sans dépasser sa classe. À ce moment-là seulement :
     * si les parents reviennent ensuite à une étape déjà finie, c'est leur choix, et un jeu réussi ne le défait pas.
     */
    private suspend fun unlockNextStepIfReady(step: Int, profile: ChildProfile) {
        if (step >= state.value.level.maxStep || profile.unlockedUpToStep > step) return
        if (progressRepo.observeGraphemes(profile.id).first().hasKeysOf(step)) profileRepo.setUnlockedStep(profile.id, step + 1)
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

    /** Tenu à jour tout de suite en mémoire : deux jeux du même savoir-faire peuvent se suivre. D'un geste, on ne retient que la date. */
    private fun recordSkill(ex: Exercise, outcome: Outcome, profile: ChildProfile) {
        val skill = ex.practises
        if (ex.skill == null && !skill.isGesture) return
        if (!skill.isGesture) this.outcome = outcome
        val before = skills[skill] ?: SkillState(skill)
        val next = if (skill.isGesture) before.practised(clockMs()) else before.after(outcome, clockMs())
        skills = skills + (skill to next)
        viewModelScope.launch { progressRepo.saveSkill(next.toProgress(profile.id, skillsLevel)) }
    }

    /** L'exercice quitte l'écran : il entre au journal, avec le temps passé dessus. Un appareil oublié sur la table ne compte pas des heures. */
    private fun writeInJournal() {
        val session = sessionFlow.value ?: return
        val ex = session.current ?: return
        val profileId = playerId ?: return
        val now = clockMs()
        val seconds = ((now - shownAt) / 1_000L).coerceIn(0L, MOST_SECONDS)
        val game = playedGame(profileId, skillsLevel, ex, now, seconds.toInt(), outcome, session.triedWrongIds.firstOrNull())
        shownAt = now
        outcome = null
        viewModelScope.launch { progressRepo.saveGame(game) }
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
        writeInJournal()
        val moved = SessionEngine.advance(cur)
        val next = if (moved.finished) moved.copy(isLast = timeLeft?.isLastGame() == true) else moved
        freshSlate()
        sessionFlow.value = next
        // Le doigt encore posé sur l'ancien écran ne doit pas répondre au nouveau.
        lockInput(NEW_EXERCISE_LOCK_MS)
        if (next.finished) {
            stopReminders()
            next.lesson?.let(::saveLessonDone)
            speakInstruction(celebrationPhrase(next, state.value.level))
        } else {
            promptExercise(next.current, intro = if (timeLeft?.takeWarning() == true) SLEEPY else next.current?.let(::novelty))
        }
    }

    /** Ce que Léo montre pour la première fois s'annonce : l'enfant sait qu'il n'a pas à le connaître. */
    private fun novelty(ex: Exercise): String? = "Voilà quelque chose de nouveau !".takeIf { ex is Exercise.Look && ex.practises !in skills }

    /** Passe à la suite quand la voix a fini de parler, puis après [pauseMs]. */
    private fun advanceAfterSpeech(pauseMs: Long) {
        val speech = speechJob
        advanceJob?.cancel()
        advanceJob = viewModelScope.launch {
            awaitSilenceThen(pauseMs, speech)
            advance()
        }
    }

    /** L'enfant ne peut pas encore répondre : Léo parle, ou l'écran vient de changer. */
    private val answersClosed: Boolean get() = inputLocked || listeningFlow.value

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

    private fun freshSlate() {
        readJob?.cancel()
        slateFlow.value = SlateState()
    }

    private fun cancelTimers() {
        cancelSpeech()
        readJob?.cancel()
        stopReminders()
        advanceJob?.cancel()
        advanceJob = null
        lockJob?.cancel()
        inputLocked = false
    }

    // ---- Voix ----

    /** Appui sur le mot avant toute erreur : encourage à lire sans jamais donner la réponse. */
    fun encourageReading() {
        if (listeningFlow.value) return
        speakSequence(listen = true) { say("À toi de lire ! Suis les lettres avec ton doigt.") }
    }

    /** L'enfant touche Léo ou « Réécouter ». Une consigne déjà en train d'être dite ne repart pas de zéro, sauf si le son était coupé. */
    fun repeatCurrent() {
        if (voice.engineInfo.value.mediaVolumeZero) {
            voice.unmute()
            echo.forget()
        } else if (listeningFlow.value) {
            return
        }
        val sess = sessionFlow.value
        again("prompt_${sess?.current?.id}_${sess?.page}") { sayAgain() }
    }

    /**
     * L'enfant touche encore [what] : dit plusieurs fois, Léo montre plutôt la suite, puis se tait ([Echo]). Les coups et les pièces qui font avancer le jeu,
     * eux, s'entendent toujours.
     */
    private inline fun again(what: Any, say: () -> Unit) {
        when (echo.ask(what, speaking = speechJob?.isActive == true || voice.speaking.value)) {
            Again.SAY -> say()
            Again.MOVE_ON -> {
                val sess = sessionFlow.value
                val current = sess?.current
                speakInstruction(
                    when {
                        sess?.finished == true -> if (state.value.level.isNursery || sess.isLast) "Touche la maison !" else "Touche le bouton vert !"
                        current is Exercise.Look || current is Exercise.Album -> "Touche la flèche verte !"
                        else -> "À toi de jouer !"
                    },
                )
            }
            Again.HUSH -> Unit
        }
    }

    private fun sayAgain() {
        val sess = sessionFlow.value
        when {
            sess == null -> speakInstruction("Appuie sur le bouton vert pour jouer !")
            sess.finished -> speakInstruction(celebrationPhrase(sess, state.value.level))
            else -> promptExercise(sess.current)
        }
    }

    /** Une clé gagnée, à la fin de la séance : le nom de la lettre. */
    fun playLetterName(gid: String) = playAgain("letter_$gid") {
        if (gid == Progression.SILENT_H) {
            voice.speakInstruction(SILENT_H_SPOKEN, SpeechSequence.SILENT_H_ID)
        } else {
            Progression.graphemeById[gid]?.let { voice.speak(it.toNameItem("s_sound_$gid")) }
        }
    }

    /** Un morceau de syllabe que l'enfant touche : la voyelle se fait entendre, la consonne attend la syllabe entière. */
    fun playSyllablePiece(gid: String) = playAgain("piece_$gid") { sayPiece(gid) }

    private fun sayPiece(gid: String) = playAside {
        Progression.graphemeById[gid]?.takeUnless { it.isConsonant }?.let { voice.speak(it.toVoiceItem("s_sound_$gid")) }
    }

    /** Prononce une syllabe précise à l'intérieur d'un mot en respectant les règles contextuelles vérifiées. */
    fun playWordSyllable(wordId: String, syllable: String) {
        val id = "s_wsyl_${wordId}_${syllable.lowercase()}"
        playAgain(id) { playTile(wordId, syllable, ttsId = id) }
    }

    fun playSyllable(syl: SyllableOption) {
        val id = SpeechSequence.syllableVoiceId(syl)
        playAgain(id) { voice.speak(syl.toVoiceItem(id)) }
    }

    /** Un instrument touché dans la petite leçon, ou la boîte à bruits. */
    fun playNoise(noise: Noise) = playAgain(noise) { voice.play(noise) }

    /** Une carte trouvée ou montrée, avec sa phrase. */
    fun playAnswer(answer: String) = playAgain(answer) { voice.speakInstruction(answer, "s_answer_${answer.hashCode()}") }

    /** Dans les jeux d'oreille, le mot est dit sans article : « un » compterait pour une syllabe de plus. */
    fun playWordHint(wordId: String) {
        val word = WordCatalog.byId[wordId] ?: return
        val session = sessionFlow.value
        val item = word.toVoiceItem("s_word_${word.id}")
        playAgain(item.id) {
            voice.speak(if (session?.mode == SessionMode.EARS || session?.current?.isEarGame == true) item.copy(spoken = word.spoken) else item)
        }
    }

    private fun playTile(wordId: String?, tile: String, ttsId: String) {
        when (val audio = WordTileAudio.of(wordId, tile)) {
            is TileAudio.Clip -> sayPiece(audio.graphemeId)
            is TileAudio.Tts -> speakNow(audio.spoken, ttsId)
        }
    }

    private fun speakNow(text: String, id: String) = playAside { voice.speakInstruction(text, id) }

    /** Un petit son demandé par l'enfant : il remplace ce que Léo disait, mais ne coupe jamais une consigne. */
    private inline fun playAside(sound: () -> Unit) {
        if (listeningFlow.value) return
        cancelSpeech()
        sound()
    }

    /** Un son que l'enfant redemande, sans pouvoir le faire bégayer. */
    private inline fun playAgain(what: Any, sound: () -> Unit) {
        if (listeningFlow.value) return
        again(what) {
            cancelSpeech()
            sound()
        }
    }

    /** Donne la consigne. [intro] est dite avant, une seule fois : le début de la séance, une nouveauté, ou Léo qui a sommeil. */
    private fun promptExercise(ex: Exercise?, intro: String? = null, reminder: Boolean = false) {
        if (ex == null) return
        speakSequence(listen = true) {
            if (intro != null) say(intro)
            sayPrompt(
                ex,
                reminder,
                onHighlight = { highlightedWordIdFlow.value = it },
                onSyllable = { readingSyllableFlow.value = it },
                onShow = ::showModel,
                page = sessionFlow.value?.page ?: 0,
            )
        }
        if (!reminder) echo.said("prompt_${ex.id}_${sessionFlow.value?.page}")
        if (!reminder && !appPaused) armIdleReminders()
    }

    private fun nextPraise(): String = PRAISES[praiseIndex++ % PRAISES.size]

    private fun speakInstruction(text: String) {
        speakSequence { say(text) }
    }

    /** [listen] : l'enfant ne peut répondre qu'une fois tout dit. */
    private fun speakSequence(listen: Boolean = false, block: suspend SpeechSequence.() -> Unit) {
        cancelSpeech()
        if (appPaused) return
        listeningFlow.value = listen
        speechJob = viewModelScope.launch {
            with(SpeechSequence(voice)) {
                block()
                if (listen) finish()
            }
            listeningFlow.value = false
        }
    }

    private fun cancelSpeech() {
        speechJob?.cancel()
        speechJob = null
        listeningFlow.value = false
        highlightedWordIdFlow.value = null
        readingSyllableFlow.value = null
    }

    /** Ce que la séance change à l'écran. */
    private class SessionView(
        val session: ExerciseSessionState?,
        val highlightedWordId: String?,
        val readingSyllableIndex: Int?,
        val resting: Boolean,
        val slate: SlateState,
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

        /** Un exercice, même long, ne prend pas plus de trois minutes. */
        private const val MOST_SECONDS = 180L

        private const val SLEEPY = "Je commence à avoir sommeil. On finit ce jeu, et après, je fais dodo !"
        private val PRAISES = listOf("Bravo !", "Super !", "Bien joué !", "Génial !")
    }
}

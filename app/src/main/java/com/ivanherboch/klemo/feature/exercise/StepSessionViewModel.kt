package com.ivanherboch.klemo.feature.exercise

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.AttemptResult
import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.LeoPart
import com.ivanherboch.klemo.content.LessonKey
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SlateReading
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.content.SyllablePiece
import com.ivanherboch.klemo.content.isDrawn
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.feature.rest.TimeLeft
import com.ivanherboch.klemo.feature.slate.PatientReader
import com.ivanherboch.klemo.feature.slate.isWritten
import com.ivanherboch.klemo.voice.SpeechSequence
import com.ivanherboch.klemo.voice.Talk
import com.ivanherboch.klemo.voice.Voice
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Le jeu à l'écran ; ce que Léo en dit est à part, dans [Spoken]. */
@Immutable
data class StepUiState(
    val level: SchoolLevel = SchoolLevel.CP,
    val letterStyle: LetterStyle = LetterStyle.UPPERCASE,
    val mediaVolumeZero: Boolean = false,
    val session: ExerciseSessionState? = null,
    val slate: SlateState = SlateState(),
    /** Vrai quand l'enfant n'a plus rien touché malgré les relances : l'écran peut alors s'éteindre. */
    val resting: Boolean = false,
)

/**
 * Une séance de jeux, de la première consigne à la fête. Les règles du jeu sont dans [SessionEngine] ; ici, on les relie à la voix et à l'écran :
 * - Enchaîne phrases, noms de lettres et sons sans jamais se couper, et éclaire chaque photo lorsqu'elle est nommée.
 * - N'accepte aucune réponse tant que la consigne n'est pas finie : l'enfant écoute d'abord, puis choisit. Seule exception, demandée par les parents d'un grand :
 *   dans un jeu qu'il connaît déjà ([canAnswerEarly]).
 * - Ne laisse jamais l'enfant bloqué : après une réponse trouvée ou montrée, la séance continue toute seule, quand Léo a fini de parler.
 *
 * [SessionOpening] prépare la séance, [Player] retient ce que l'enfant apprend, [Pace] tient les délais et les relances, [SessionSlate] l'ardoise, et [AskedSounds] les petits
 * sons que l'enfant demande.
 */
class StepSessionViewModel(
    profileRepo: ProfileRepository,
    progressRepo: ProgressRepository,
    settingsRepo: SettingsRepository,
    voice: Voice,
    reader: PatientReader,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    /** Où se compose une séance : dans l'application, hors du fil de l'écran. */
    work: CoroutineContext = EmptyCoroutineContext,
    history: GameHistory? = null,
) : ViewModel() {
    private val sessionFlow = MutableStateFlow<ExerciseSessionState?>(null)

    /** Ce que Léo dit ; la voix, elle, sait s'il parle. [Spoken.listening] : une consigne ou une aide, pas un petit son que l'enfant déclenche lui-même. */
    private val said = MutableStateFlow(Spoken())
    private var startJob: Job? = null

    /** L'ouverture de l'écran à laquelle répond la séance en cours. */
    private var opened: Int? = null
    private var appPaused = false

    /** Vrai tant que la question « Tu veux arrêter ? » est à l'écran. */
    private var askingLeave = false
    private var praiseIndex = 0

    /** Les images que Léo a déjà nommées dans cette séance, et les savoir-faire que l'enfant y a déjà réussis seul : pas besoin de tout redire. */
    private val named = mutableSetOf<String>()
    private val managed = mutableSetOf<Skill>()

    /** Le jeu où Léo a déjà dit comment donner son assiette. */
    private var toldToFinish: String? = null

    /** Le temps de jeu, demandé entre deux exercices ; nul s'il n'est pas compté. */
    private var timeLeft: TimeLeft? = null

    private val fanfare = Fanfare(clockMs)
    private var startedAt = 0L

    /** Quand Léo passe à autre chose, la photo ou la syllabe éclairée s'éteint, et les réponses peuvent s'ouvrir. */
    private val talk = Talk(voice, viewModelScope, clockMs, onHush = { said.value = Spoken() })

    private val pace = Pace(viewModelScope, talk) { if (timeLeft?.isTogether == true) TOGETHER_DELAY_MS else IDLE_DELAY_MS }
    private val slate = SessionSlate(reader, viewModelScope)
    private val drumming = Drumming(viewModelScope, ::onDrumRests)
    private val attention = Attention(clockMs)
    private val sessions = SessionOpening(profileRepo, progressRepo, settingsRepo, viewModelScope, clockMs, work, history)

    /** Ce que l'enfant fait dire en touchant une lettre, une syllabe, un mot ou une carte. */
    val sounds = AskedSounds(voice, talk, isListening = { said.value.listening }, moveOn = { tell(whatNext()) })

    /** L'enfant de la séance en cours. */
    private var player: Player? = null

    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)

    val state: StateFlow<StepUiState> = combine(
        activeProfile,
        sessionFlow,
        slate.state,
        pace.resting,
        voice.engineInfo,
    ) { profile, session, slate, resting, info ->
        StepUiState(profile.level, profile.settings.letterStyle, info.mediaVolumeZero, session, slate, resting)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StepUiState())

    val spoken: StateFlow<Spoken> = combine(said, voice.speaking, pace.pointing) { now, speaking, pointing ->
        // Ailleurs, la main montre déjà le geste à faire ; devant des cartes, elle ne montre jamais la réponse, seulement Léo.
        now.copy(speaking = speaking, pointed = pointing && sessionFlow.value?.current?.answers != null)
    }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Spoken())

    // ---- Vie de la séance ----

    /**
     * [lesson] : la leçon que l'enfant vient d'apprendre, pour les syllabes et les mots.
     * [opening] change à chaque ouverture de l'écran : s'il est déjà connu, Android n'a fait que redessiner l'écran en plein jeu, et la séance continue.
     */
    fun startSession(mode: SessionMode, step: Int, lesson: LessonKey = LessonKey(step, 0), timeLeft: TimeLeft? = null, opening: Int? = null) {
        if (opening != null && opening == opened) return
        opened = opening ?: opened
        val safeStep = Progression.safeStep(step)
        cancelTimers()
        this.timeLeft = timeLeft
        startJob = viewModelScope.launch {
            // Relus à la source : [state] peut encore porter l'enfant de la séance d'avant.
            val (player, started) = sessions.open(activeProfile.first(), mode, safeStep, lesson)
            slate.clear()
            player.isBack()
            this@StepSessionViewModel.player = player
            sessionFlow.value = started
            startedAt = clockMs()
            named.clear()
            managed.clear()
            attention.starts()
            if (started.queue.any { it is Exercise.WriteSign }) slate.prepare()
            val intro = when {
                mode == SessionMode.GUIDED -> "C'est parti !"
                started.lesson != null -> "On joue !"
                else -> "${mode.spokenTitle} !"
            }
            promptExercise(started.current, intro = listOfNotNull(intro, started.current?.let(::novelty)).joinToString(" "))
        }
    }

    internal fun startSessionForTest(mode: SessionMode, exercises: List<Exercise>, step: Int = 1) {
        cancelTimers()
        viewModelScope.launch { player = sessions.seat(activeProfile.first(), Progression.safeStep(step)) }
        slate.clear()
        sessionFlow.value = SessionEngine.start(mode, exercises)
    }

    fun closeAll() {
        opened = null
        startJob?.cancel()
        writeInJournal()
        sessionFlow.value?.let { if (!it.finished) player?.ends(it) }
        cancelTimers()
        appPaused = false
        askingLeave = false
        sessionFlow.value = null
        talk.stop()
    }

    /** L'application passe à l'arrière-plan : Léo se tait et attend. */
    fun onAppPaused() {
        if (sessionFlow.value == null) return
        appPaused = true
        pace.sleep()
        talk.stop()
    }

    /** Retour dans l'application : Léo redonne la consigne en cours. */
    fun onAppResumed() {
        if (!appPaused) return
        appPaused = false
        player?.isBack()
        attention.isBack()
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
        attention.touches()
        pace.isTouched()
    }

    /** L'enfant a touché « retour » en pleine séance : Léo demande avant de quitter. */
    fun askLeave() {
        cancelTimers()
        askingLeave = true
        tell("Tu veux arrêter ? Touche la maison. Pour continuer, touche le bouton vert !")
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
        said.update { it.copy(named = null) }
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
                pace.lock(MISTAKE_LOCK_MS)
                speakSequence(listen = true) { sayMisplaced(ex, piece, spot) }
            }
            result.solved -> applyResult(ex, result, ex.said(piece, result.state.placed))
            result.feedback == FeedbackKind.SHOW_ANSWER -> applyResult(ex, result)
            result.state.attemptsOnCurrent > cur.attemptsOnCurrent -> showPiece(ex, result.state, before = cur.placed.keys)
            else -> {
                sessionFlow.value = result.state
                val said = ex.said(piece, result.state.placed)
                if (ex.board.isHandedOver && toldToFinish != ex.id) {
                    // La flèche verte vient d'apparaître : Léo dit à quoi elle sert, une fois.
                    toldToFinish = ex.id
                    tell(said, WHEN_DONE)
                } else if (said.isNotEmpty()) {
                    sounds.textOnce(said)
                }
            }
        }
    }

    /** L'enfant a beaucoup essayé : Léo pose la pièce lui-même et dit ce que c'est ; à l'enfant de finir. */
    private fun showPiece(ex: Exercise.Arrange, shown: ExerciseSessionState, before: Set<Int>) {
        sessionFlow.value = shown
        pace.lock(MISTAKE_LOCK_MS)
        speakSequence(listen = true) {
            say(if (ex.board is Board.Picture) "Regarde, elle va là !" else "Regarde la bonne réponse !")
            for (piece in shown.placed.keys - before) ex.said(piece, shown.placed).takeIf { it.isNotEmpty() }?.let { say(it) }
        }
    }

    /** L'enfant reprend dans l'assiette ce qu'il y avait mis : Léo dit combien il en reste. */
    fun onPieceTaken(piece: Int) {
        val cur = sessionFlow.value ?: return
        val ex = cur.current as? Exercise.Arrange ?: return
        if (answersClosed) return
        val next = SessionEngine.takeBack(cur, piece)
        if (next === cur) return
        sessionFlow.value = next
        ex.said(piece, next.placed).takeIf { it.isNotEmpty() }?.let(sounds::textOnce)
    }

    /** « J'ai fini » : la flèche verte, et elle seule, donne l'assiette à Léo. */
    fun onHandedOver() {
        val cur = sessionFlow.value ?: return
        val ex = cur.current as? Exercise.Arrange ?: return
        if (answersClosed) return
        val result = SessionEngine.handOver(cur)
        if (result.state !== cur) applyResult(ex, result)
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
        if (ex is Exercise.SyllableBuild) {
            sounds.pieceOnce(pieceOfTile(ex.target, tile.lowercase()))
        } else {
            sounds.tileOnce(ex.targetWordId, tile)
        }
    }

    /** Coup de tambour ou wagon ajouté : Léo dit la syllabe frappée, ou le jour suivant ; à la fin, il conclut. */
    fun onNextTap() {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        if (answersClosed || cur.isSettled) return
        if (ex is Exercise.SyllableDrum) return onBeat(ex, cur)
        // La comptine avance au pas de la voix : un doigt pressé n'en saute pas un mot.
        if (talk.isBusy) return
        val result = SessionEngine.tapNext(cur)
        if (result.solved) {
            applyResult(ex, result)
        } else {
            sessionFlow.value = result.state
            result.state.assembledTiles.lastOrNull()?.let(sounds::textOnce)
        }
    }

    private fun onBeat(ex: Exercise.SyllableDrum, cur: ExerciseSessionState) {
        if (!drumming.isHeard()) return
        val result = SessionEngine.beat(cur)
        if (result.feedback == FeedbackKind.NONE) {
            sessionFlow.value = result.state
            sounds.textOnce(result.state.assembledTiles.last())
        } else {
            drumming.startsOver()
            applyResult(ex, result, first = "Tu as tapé trop de fois.")
        }
    }

    /** L'enfant s'est arrêté de taper. S'il manque des coups, Léo attend la suite. */
    private fun onDrumRests(hurried: Boolean) {
        val cur = sessionFlow.value ?: return
        val ex = cur.current ?: return
        if (answersClosed) return
        val result = SessionEngine.drumRests(cur, hurried)
        if (result.state === cur) return
        drumming.startsOver()
        applyResult(ex, result, first = if (hurried) "Doucement, avec la voix !" else null)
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
        if (ex.isOnlyHeard) {
            // Rien n'était à trouver : pas de « Bravo », le jeu suit tout de suite.
            if (answersClosed) return
            sessionFlow.value = result.state
            advance()
        } else {
            applyResult(ex, result)
        }
    }

    /** Un doigt se pose sur l'ardoise : l'enfant n'a pas fini, Léo attend. */
    fun onWriting() = slate.waits()

    /** Le doigt se lève : si l'enfant ne reprend pas, Léo lit. */
    fun onWritten(ink: Ink) {
        val ex = sessionFlow.value?.current as? Exercise.WriteSign ?: return
        if (answersClosed || !ink.isWritten) return
        slate.read(ink, ex.sign) { onRead(ex, it) }
    }

    /** L'enfant a écrit et touche Léo : Léo lit tout de suite, au lieu de répéter la consigne. */
    fun onAskToRead(ink: Ink) {
        val ex = sessionFlow.value?.current as? Exercise.WriteSign ?: return
        if (answersClosed || !ink.isWritten) return repeatCurrent()
        slate.readNow(ink, ex.sign) { onRead(ex, it) }
    }

    private fun onRead(ex: Exercise.WriteSign, reading: SlateReading) {
        val cur = sessionFlow.value ?: return
        if (cur.current?.id != ex.id || cur.isSettled) return
        if (slate.accepts(reading, ex.sign)) return onInteractiveCompleted()
        val misses = slate.state.value.misses + 1
        pace.lock(MISTAKE_LOCK_MS)
        if (misses < SlateState.MOST_MISSES) {
            speakSequence(listen = true) { sayMissed(ex, reading, follow = misses >= SlateState.MISSES_BEFORE_FOLLOWING) { slate.showModel(misses) } }
            remindIfIdle()
        } else {
            pace.stopReminding()
            sessionFlow.value = SessionEngine.leaveInteractive(cur)
            player?.practised(ex, Outcome.HELPED)
            speakSequence(listen = true) { sayGoodTry() }
            pace.moveOnAfterSpeech(CORRECT_PAUSE_MS, ::advance)
        }
    }

    /** Bouton « suivant » : un double appui ne saute jamais un exercice. */
    fun nextExercise() {
        if (answersClosed) return
        advance()
    }

    /** Une même tuile peut s'entendre de plusieurs façons : comme dans la syllabe cherchée d'abord. */
    private fun pieceOfTile(target: SyllableOption, tile: String): SyllablePiece =
        (listOf(target) + StepContent.allSyllables).firstNotNullOf { syllable -> syllable.pieces.firstOrNull { it.text.lowercase() == tile } }

    /** [first] : ce que Léo dit d'abord de ce que l'enfant vient de toucher. */
    private fun applyResult(ex: Exercise, result: AttemptResult, first: String? = null) {
        sessionFlow.value = result.state
        when {
            result.recordSuccess -> player?.succeeded(ex)
            result.needsPractice -> player?.needsPractice(ex)
        }
        result.outcome?.let { player?.practised(ex, it) }
        if (result.outcome == Outcome.ALONE) managed += ex.practises
        react(ex, result, first?.takeIf { it.isNotEmpty() })
    }

    /** Ce que Léo dit et ce que l'écran accepte après une réponse. */
    private fun react(ex: Exercise, result: AttemptResult, first: String?) {
        when (result.feedback) {
            FeedbackKind.CORRECT -> {
                pace.stopReminding()
                speakSequence {
                    first?.let { say(it) }
                    sayCorrect(ex, praise = ::nextPraise)
                }
                if (result.solved) pace.moveOnAfterSpeech(CORRECT_PAUSE_MS, ::advance)
            }
            FeedbackKind.TRY_AGAIN -> {
                pace.lock(MISTAKE_LOCK_MS)
                speakSequence(listen = true) {
                    first?.let { say(it) }
                    (ex as? Exercise.Arrange)?.board?.counted?.let { sayHowMany(it, result.state.placed.size, slowly = result.state.attemptsOnCurrent > 1) }
                    sayTryAgain(ex, result.state.lastWrongId, ::showSyllable) { card -> said.update { it.copy(named = card) } }
                }
            }
            FeedbackKind.FEWER_CHOICES -> {
                pace.lock(MISTAKE_LOCK_MS)
                speakSequence(listen = true) {
                    first?.let { say(it) }
                    sayFewerChoices(ex)
                }
            }
            FeedbackKind.SHOW_ANSWER -> {
                pace.lock(MISTAKE_LOCK_MS)
                pace.stopReminding()
                speakSequence(listen = true) { sayAnswer(ex, onSyllable = ::showSyllable) }
                pace.moveOnAfterSpeech(REVEAL_PAUSE_MS, ::advance)
            }
            FeedbackKind.NONE -> Unit
        }
    }

    /** L'exercice quitte l'écran. */
    private fun writeInJournal() {
        sessionFlow.value?.let { player?.leaves(it, attention) }
    }

    /**
     * Où ranger une image du jeu à l'écran ([after] : la réponse est là), pour que les parents le revoient ; nul s'ils ne l'ont pas demandé.
     * Ce que l'enfant écrit ou dessine au doigt ne se garde jamais : de ces jeux, il ne reste que la question, tant que Léo la pose encore.
     */
    internal suspend fun album(after: Boolean): ((jpeg: ByteArray) -> Unit)? {
        val isDrawn = sessionFlow.value?.current?.isDrawn == true
        if (isDrawn && after) return null
        val keep = player?.album(after) ?: return null
        return if (isDrawn) { jpeg -> if (said.value.listening) keep(jpeg) } else keep
    }

    // ---- Enchaînement, verrous et relances ----

    private fun advance() {
        pace.isMoving()
        said.update { it.copy(named = null) }
        val cur = sessionFlow.value ?: return
        writeInJournal()
        val moved = SessionEngine.advance(cur)
        val next = if (moved.finished) ended(moved) else moved
        slate.clear()
        sessionFlow.value = next
        attention.starts()
        // Le doigt encore posé sur l'ancien écran ne doit pas répondre au nouveau.
        pace.lock(NEW_EXERCISE_LOCK_MS)
        if (next.finished) {
            pace.stopReminding()
            next.lesson?.let { player?.finished(it) }
            player?.ends(next)
            tell(celebrationPhrase(next, level))
        } else {
            promptExercise(next.current, intro = if (timeLeft?.takeWarning() == true) SLEEPY else next.current?.let(::novelty))
        }
    }

    /** Ce que la fin de la séance propose et fait entendre. */
    private fun ended(session: ExerciseSessionState) = session.copy(
        isLast = timeLeft?.isLastGame() == true,
        hasTime = timeLeft?.hasTimeForMore() != false,
        fanfare = fanfare.sounds(player?.id ?: 0L, level, lastedMs = clockMs() - startedAt),
    )

    /** Ce que Léo montre pour la première fois s'annonce : l'enfant sait qu'il n'a pas à le connaître. */
    private fun novelty(ex: Exercise): String? = "Voilà quelque chose de nouveau !".takeIf { ex is Exercise.Look && ex.practises !in player?.skills.orEmpty() }

    private val level: SchoolLevel get() = player?.level ?: state.value.level

    /** L'enfant ne peut pas encore répondre : Léo parle, ou l'écran vient de changer. */
    private val answersClosed: Boolean get() = pace.isLocked || said.value.listening

    private fun cancelTimers() {
        talk.hush()
        slate.waits()
        drumming.startsOver()
        pace.cancel()
    }

    /**
     * L'enfant peut répondre pendant que Léo pose sa question : un grand dont les parents l'ont demandé ([KlemoSettings.isFast]), dans un jeu à cartes qu'il a déjà réussi
     * et où il n'a pas trébuché. Jamais pour une nouveauté, ni quand Léo l'aide.
     */
    private fun canAnswerEarly(ex: Exercise): Boolean {
        val known = player?.takeIf { it.isFast }?.skills?.get(ex.practises) ?: return false
        return ex.answers != null && known.difficulty != Difficulty.EASY && known.stumbles == 0
    }

    /** Léo ne renomme pas des images qu'il a déjà nommées. Quand il parle comme un robot, les images se devinent : une fois le jeu compris, il va droit au mot. */
    private fun knowsPictures(ex: Exercise): Boolean = when (ex) {
        is Exercise.RobotWord -> ex.practises in managed || named.containsAll(ex.choiceWordIds)
        is Exercise.LetterPictureMatch -> named.containsAll(ex.choiceWordIds)
        is Exercise.WordOddOneOut -> named.containsAll(ex.choiceWordIds)
        is Exercise.PickCard -> named.containsAll(ex.names)
        else -> false
    }

    // ---- Voix ----

    /** Appui sur le mot avant toute erreur : encourage à lire sans jamais donner la réponse. */
    fun encourageReading() {
        if (said.value.listening) return
        speakSequence(listen = true) { say("À toi de lire ! Suis les lettres avec ton doigt.") }
    }

    /** L'enfant touche Léo ou « Réécouter ». Une consigne déjà en train d'être dite ne repart pas de zéro, sauf si le son était coupé. */
    fun repeatCurrent() {
        if (!talk.unmute() && said.value.listening) return
        attention.asksAgain()
        val sess = sessionFlow.value
        talk.again("prompt_${sess?.current?.id}_${sess?.page}", moveOn = { tell(whatNext()) }) { sayAgain() }
    }

    /** Ce que Léo montre à l'enfant qui touche encore la même chose. */
    private fun whatNext(): String {
        val sess = sessionFlow.value
        val current = sess?.current
        return when {
            sess?.finished == true -> if (sess.canGoOn(level)) "Touche le bouton vert !" else "Touche la maison !"
            current?.isOnlyHeard == true -> "Touche la flèche verte !"
            else -> "À toi de jouer !"
        }
    }

    private fun sayAgain() {
        val sess = sessionFlow.value
        when {
            sess == null -> tell("Appuie sur le bouton vert pour jouer !")
            sess.finished -> tell(celebrationPhrase(sess, level))
            else -> promptExercise(sess.current)
        }
    }

    /** Un mot touché : seul dans les jeux d'oreille, avec son article ailleurs. */
    fun playWordHint(wordId: String) {
        val session = sessionFlow.value
        sounds.word(wordId, alone = session?.mode == SessionMode.EARS || session?.current?.isEarGame == true)
    }

    /** Donne la consigne. [intro] est dite avant, une seule fois : le début de la séance, une nouveauté, ou Léo qui a sommeil. */
    private fun promptExercise(ex: Exercise?, intro: String? = null, reminder: Boolean = false) {
        if (ex == null) return
        if (reminder) attention.isReminded()
        // Léo refait tout le mot : l'enfant aussi.
        drumming.startsOver()
        sessionFlow.update { it?.let(SessionEngine::forgetBeats) }
        val early = canAnswerEarly(ex)
        if (early) attention.isReady()
        speakSequence(listen = !early) {
            if (intro != null) say(intro)
            if (!reminder) onSaid = attention.isAsked()
            sayPrompt(
                ex,
                reminder,
                onHighlight = { word ->
                    if (word != null) named += (ex as? Exercise.PickCard)?.names?.getOrNull(word.toInt()) ?: word
                    said.update { it.copy(named = word) }
                },
                onSyllable = ::showSyllable,
                onShow = slate::showModel,
                page = sessionFlow.value?.page ?: 0,
                skipTour = reminder || knowsPictures(ex),
            )
            if (reminder && (ex as? Exercise.Arrange)?.board?.isHandedOver == true && sessionFlow.value?.placed?.isNotEmpty() == true) say(WHEN_DONE)
        }
        if (!reminder) talk.said("prompt_${ex.id}_${sessionFlow.value?.page}")
        if (!reminder && !appPaused) remindIfIdle()
    }

    private fun remindIfIdle() = pace.remindIfIdle {
        val sess = sessionFlow.value
        val waits = sess != null && !sess.finished && !sess.isSettled
        if (waits) promptExercise(sess?.current, reminder = true)
        waits
    }

    /** La syllabe que Léo est en train de dire ; sur le tambour, sa patte la frappe. */
    private fun showSyllable(index: Int?) = said.update { it.copy(syllable = index) }

    private fun nextPraise(): String = PRAISES[praiseIndex++ % PRAISES.size]

    private fun tell(vararg texts: String) {
        speakSequence { texts.forEach { say(it) } }
    }

    /** [listen] : l'enfant ne peut répondre qu'une fois tout dit. */
    private fun speakSequence(listen: Boolean = false, block: suspend SpeechSequence.() -> Unit) {
        if (appPaused) return talk.hush()
        talk.tell(prepare = { said.value = Spoken(listening = listen) }) {
            block()
            if (listen) {
                finish()
                attention.isReady()
                if (looksFirst) delay(LOOK_FIRST_MS)
            }
            said.update { it.copy(listening = false) }
        }
    }

    /** À trois ans, le doigt part avant l'œil : les cartes s'ouvrent un instant après la question. */
    private val looksFirst: Boolean get() = level == SchoolLevel.PETITE && sessionFlow.value?.let { !it.isSettled && it.current?.answers != null } == true

    companion object {
        /** Silence toléré avant que Léo ne redonne la consigne. */
        const val IDLE_DELAY_MS = 12_000L

        /** D'abord une main qui montre Léo, sans un bruit : l'enfant qui réfléchit n'est pas dérangé. La voix vient seulement ensuite. */
        const val HAND_BEFORE_VOICE_MS = 5_000L

        /** Le temps de regarder les cartes, en petite section. */
        const val LOOK_FIRST_MS = 600L

        /** À deux, l'adulte et l'enfant se parlent : Léo attend plus longtemps avant de s'en mêler. */
        const val TOGETHER_DELAY_MS = 30_000L

        /** Nombre maximal de relances : Léo aide, il n'insiste pas. */
        const val IDLE_REMINDERS = 2

        /** Après une erreur, laisse le temps d'écouter et absorbe les doubles appuis. */
        const val MISTAKE_LOCK_MS = 700L

        /** Au changement d'écran, ignore le doigt encore en train de taper. */
        const val NEW_EXERCISE_LOCK_MS = 300L

        /** Temps pour savourer la réussite avant de passer à la suite. */
        private const val CORRECT_PAUSE_MS = 650L

        /** Temps pour regarder la réponse montrée avant de passer à la suite. */
        const val REVEAL_PAUSE_MS = 2_500L

        private const val SLEEPY = "Je commence à avoir sommeil. On finit ce jeu, et après, je fais dodo !"
        private val PRAISES = listOf("Bravo !", "Super !", "Bien joué !", "Génial !")
    }
}

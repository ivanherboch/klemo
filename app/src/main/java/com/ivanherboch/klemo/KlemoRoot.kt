package com.ivanherboch.klemo

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.ParentQuestion
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.hasLessons
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.home.AlphabetActions
import com.ivanherboch.klemo.feature.home.AlphabetScreen
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.ChildHomeViewModel
import com.ivanherboch.klemo.feature.home.RoomBookScreen
import com.ivanherboch.klemo.feature.lesson.LessonActions
import com.ivanherboch.klemo.feature.lesson.LessonScreen
import com.ivanherboch.klemo.feature.lesson.LessonViewModel
import com.ivanherboch.klemo.feature.parent.AppMenuSheet
import com.ivanherboch.klemo.feature.parent.FirstLaunchScreen
import com.ivanherboch.klemo.feature.parent.ParentAreaScreen
import com.ivanherboch.klemo.feature.parent.ParentGateDialog
import com.ivanherboch.klemo.feature.parent.ParentViewModel
import com.ivanherboch.klemo.feature.parent.rememberUpdateActions
import com.ivanherboch.klemo.feature.slate.SlateActions
import com.ivanherboch.klemo.feature.slate.SlateScreen
import com.ivanherboch.klemo.feature.slate.SlateViewModel
import com.ivanherboch.klemo.feature.voicelab.VoiceLabScreen
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.Feedback
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.openFrenchVoiceInstaller
import com.ivanherboch.klemo.ui.world

private enum class RootScreen { CHILD, PARENT, VOICE_LAB }

/** Aiguillage de l'application : premier lancement, zone enfant, et espaces des parents derrière la question parentale. */
@Composable
fun KlemoRoot(container: AppContainer) {
    val childVm: ChildHomeViewModel = viewModel(factory = KlemoViewModels.Factory)
    val childState by childVm.state.collectAsStateWithLifecycle()
    val parentVm: ParentViewModel = viewModel(factory = KlemoViewModels.Factory)
    val parentState by parentVm.state.collectAsStateWithLifecycle()
    val updates = rememberUpdateActions(parentVm)

    var screen by remember { mutableStateOf(RootScreen.CHILD) }
    var showAppMenu by remember { mutableStateOf(false) }
    var parentQuestion by remember { mutableStateOf<ParentQuestion?>(null) }

    FeedbackSettings(container.feedback, childState.settings)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { childVm.refreshVoiceStatus() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { childVm.onAppPaused() }

    val inChildZone = childState.loaded && childState.profiles.isNotEmpty() && screen == RootScreen.CHILD
    SystemBars(hidden = inChildZone)
    LaunchedEffect(inChildZone) {
        if (inChildZone) childVm.greet()
    }

    Box(Modifier.fillMaxSize()) {
        when {
            !childState.loaded -> {
                Box(Modifier.fillMaxSize().background(World.HOME.page))
                LeoMascot(size = 168.dp, modifier = Modifier.align(Alignment.Center))
            }
            childState.profiles.isEmpty() -> {
                val context = LocalContext.current
                FirstLaunchScreen(
                    offlineFrenchAvailable = childState.offlineFrenchAvailable,
                    onInstallVoice = { openFrenchVoiceInstaller(context) },
                    onRefreshVoice = childVm::refreshVoiceStatus,
                    onCreateProfile = childVm::createFirstProfile,
                )
            }
            screen == RootScreen.VOICE_LAB -> VoiceLabScreen(
                vm = viewModel(factory = KlemoViewModels.Factory),
                onBack = {
                    parentVm.restoreSpeechRate()
                    screen = RootScreen.PARENT
                },
            )
            screen == RootScreen.PARENT -> ParentAreaScreen(
                vm = parentVm,
                backup = container.backup,
                updates = updates,
                onBack = { screen = RootScreen.CHILD },
                onOpenVoiceLab = { screen = RootScreen.VOICE_LAB },
            )
            else -> ChildRoot(
                vm = childVm,
                state = childState,
                hasUpdateAvailable = parentState.updateRelease != null ||
                    AppUpdates.isNewer(childState.settings.updateAvailable, container.updates.currentVersion),
                onOpenMenu = { parentQuestion = ParentGate.pick() },
                onIdleReminder = {
                    // Un parent est peut-être en train de lire la question : Léo se tait.
                    if (parentQuestion == null && !showAppMenu) childVm.remindPlay()
                },
            )
        }

        if (showAppMenu) {
            AppMenuSheet(
                state = parentState,
                updates = updates,
                onOpenParentArea = {
                    showAppMenu = false
                    screen = RootScreen.PARENT
                },
                onClose = { showAppMenu = false },
            )
        }
        parentQuestion?.let { question ->
            ParentGateDialog(
                question = question,
                onSuccess = {
                    parentQuestion = null
                    showAppMenu = true
                },
                onDismiss = { parentQuestion = null },
            )
        }
    }
}

/** Zone enfant : une séance, une leçon, l'abécédaire, une pièce de l'imagier, ou à défaut le grand menu. */
@Composable
private fun ChildRoot(
    vm: ChildHomeViewModel,
    state: ChildHomeState,
    hasUpdateAvailable: Boolean,
    onOpenMenu: () -> Unit,
    onIdleReminder: () -> Unit,
) {
    val openMode = state.openMode
    val openLessons = state.openLessons
    val openRoom = state.openRoom
    when {
        openMode != null -> SessionRoot(
            mode = openMode,
            step = state.openStep,
            lessonNumber = state.lessonNumber,
            nonce = state.sessionNonce,
            onClose = vm::closeSession,
            onNextLesson = vm::nextLesson,
        )
        openLessons != null -> LessonRoot(openLessons, state.openStep, state.sessionNonce, onBack = vm::closeLessons, onPlay = vm::playLesson)
        state.openSlate -> SlateRoot(
            letter = state.letterForSlate,
            onBack = vm::closeSlate,
            // Venu d'une lettre, on n'écrit qu'elle.
            onPlay = if (state.openAlphabet) null else ({ vm.openDirectMode(SessionMode.WRITING) }),
        )
        state.openAlphabet -> ChildZone {
            AlphabetScreen(
                state = state,
                actions = remember(vm) {
                    AlphabetActions(
                        onBack = vm::backInAlphabet,
                        onRepeat = vm::repeatInstruction,
                        onSpeakLetter = vm::speakLetter,
                        onPrevLetter = vm::prevLetter,
                        onNextLetter = vm::nextLetter,
                        onShowAllLetters = vm::showAllLetters,
                        onSelectLetter = vm::showLetter,
                        onPlayLetters = { vm.openDirectMode(SessionMode.LETTERS) },
                        onTrace = vm::traceLetter,
                        onTraceCompleted = vm::praiseTrace,
                        onOpenSlate = vm::openSlate,
                    )
                },
            )
        }
        openRoom != null -> ChildZone {
            RoomBookScreen(
                theme = openRoom,
                state = state,
                onBack = vm::closeRoom,
                onPrev = vm::prevWord,
                onNext = vm::nextWord,
                onSpeakWord = vm::speakWord,
                onRepeat = vm::repeatInstruction,
                onSpeakSyllable = vm::speakWordSyllable,
                onSpeakWordBySyllables = vm::speakWordBySyllables,
            )
        }
        else -> ChildZone {
            ChildHomeScreen(
                state = state,
                hasUpdateAvailable = hasUpdateAvailable,
                onOpenMenu = onOpenMenu,
                onSelectSpace = vm::selectSpace,
                onBackToMenu = vm::backToMenu,
                onRepeat = vm::repeatInstruction,
                onQuickPlay = vm::quickPlay,
                onOpenGame = vm::openDirectMode,
                onOpenLessons = vm::openLessons,
                onOpenRoom = vm::openRoom,
                onOpenAlphabet = vm::openAlphabet,
                onOpenSlate = vm::openSlate,
                onNameTap = vm::spellName,
                onParentLockTap = vm::sayParentsOnly,
                onIdleReminder = onIdleReminder,
            )
        }
    }
}

/** L'ardoise magique, neuve à chaque ouverture : pour écrire [letter], ou son prénom si elle est nulle. */
@Composable
private fun SlateRoot(letter: AlphabetLetter?, onBack: () -> Unit, onPlay: (() -> Unit)?) {
    val vm: SlateViewModel = viewModel(factory = KlemoViewModels.Factory)
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.open(letter) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.close() }
    val leave by rememberUpdatedState(onBack)
    val play by rememberUpdatedState(onPlay)
    val actions = remember(vm, onPlay == null) {
        SlateActions(
            onBack = {
                vm.close()
                leave()
            },
            onPlay = if (onPlay == null) null else ({
                vm.close()
                play?.invoke()
            }),
            onAsk = vm::ask,
            onWriting = vm::onWriting,
            onPause = vm::onPause,
            onErase = vm::erase,
            onRestartName = vm::restartName,
        )
    }
    ChildZone { SlateScreen(state, actions) }
}

/** Leçon de syllabes ou de mots ; [nonce] change à chaque ouverture, pour reprendre à la première leçon pas encore faite. */
@Composable
private fun LessonRoot(mode: SessionMode, step: Int, nonce: Int, onBack: () -> Unit, onPlay: (lessonNumber: Int) -> Unit) {
    val vm: LessonViewModel = viewModel(factory = KlemoViewModels.Factory)
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(nonce, step, mode) { vm.open(mode, step) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.onAppPaused() }

    val open = state
    if (open == null) {
        Box(Modifier.fillMaxSize().background(mode.world.page))
        return
    }
    val lessonNumber = open.lesson.number
    val actions = remember(vm, lessonNumber, onBack, onPlay) {
        LessonActions(
            onBack = {
                if (!vm.backToPage()) {
                    vm.close()
                    onBack()
                }
            },
            onRepeat = vm::repeat,
            onPrev = vm::prevPage,
            onNext = vm::nextPage,
            onPlay = {
                vm.close()
                onPlay(lessonNumber)
            },
            onPiece = vm::playPiece,
            onWord = vm::playWord,
            onChoose = vm::chooseLesson,
            onSelect = vm::selectLesson,
        )
    }
    ChildZone { LessonScreen(open, actions) }
}

/**
 * Séance d'exercices ; [nonce] change à chaque ouverture, pour repartir d'une séance neuve.
 * Après une leçon, « continuer » n'en rejoue pas une au hasard : [onNextLesson] apprend d'abord la suite.
 */
@Composable
private fun SessionRoot(
    mode: SessionMode,
    step: Int,
    lessonNumber: Int,
    nonce: Int,
    onClose: (finished: Boolean) -> Unit,
    onNextLesson: () -> Unit,
) {
    val vm: StepSessionViewModel = viewModel(factory = KlemoViewModels.Factory)
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(nonce, step, mode) { vm.startSession(mode, step, lessonNumber) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.onAppPaused() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { vm.onAppResumed() }

    val session = state.session
    KeepScreenOn(session != null && !session.finished && !state.resting)
    if (session == null) {
        Box(Modifier.fillMaxSize().background(mode.world.page))
        return
    }
    val actions = remember(vm, mode, step, onClose, onNextLesson) {
        ExerciseActions(
            onExit = {
                val finished = vm.state.value.session?.finished == true
                vm.closeAll()
                onClose(finished)
            },
            onRepeat = vm::repeatCurrent,
            onPlayLetterName = vm::playLetterName,
            onPlaySyllablePiece = vm::playSyllablePiece,
            onPlaySyllable = vm::playSyllable,
            onPlayWordHint = vm::playWordHint,
            onPlayWordSyllable = vm::playWordSyllable,
            onChoiceSelected = vm::onChoiceSelected,
            onTileTapped = vm::onTileTapped,
            onRemoveSlot = vm::onRemoveSlot,
            onNextTap = vm::onNextTap,
            onPlayAnswer = vm::playAnswer,
            onInteractiveCompleted = vm::onInteractiveCompleted,
            onWriting = vm::onWriting,
            onWritten = vm::onWritten,
            onNextExercise = vm::nextExercise,
            onReplaySession = {
                if (mode.hasLessons) {
                    vm.closeAll()
                    onNextLesson()
                } else {
                    vm.startSession(mode, step)
                }
            },
            onEncourageReading = vm::encourageReading,
            onChildActivity = vm::onChildActivity,
            onAskLeave = vm::askLeave,
            onStay = vm::stayInSession,
        )
    }
    ChildZone { StepExerciseScreen(state, session, actions) }
}

/** Applique les réglages des parents aux sons et aux vibrations. */
@Composable
private fun FeedbackSettings(feedback: Feedback, settings: KlemoSettings) {
    LaunchedEffect(settings.hapticsEnabled) {
        feedback.hapticsEnabled = settings.hapticsEnabled
    }
    LaunchedEffect(settings.soundEffectsEnabled) {
        feedback.soundsEnabled = settings.soundEffectsEnabled
        feedback.prepareSounds()
    }
}

/** Barres Android cachées en zone enfant (un balayage depuis le bord les rappelle), visibles pour les parents. */
@Composable
private fun SystemBars(hidden: Boolean) {
    val view = LocalView.current
    val window = LocalActivity.current?.window ?: return
    LaunchedEffect(hidden) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hidden) controller.hide(WindowInsetsCompat.Type.systemBars()) else controller.show(WindowInsetsCompat.Type.systemBars())
    }
}

/** Garde l'écran allumé tant que l'enfant joue : il écoute et réfléchit souvent sans toucher l'écran. */
@Composable
private fun KeepScreenOn(active: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, active) {
        view.keepScreenOn = active
        onDispose { view.keepScreenOn = false }
    }
}

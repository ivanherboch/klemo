package com.ivanherboch.klemo

import android.graphics.Color as AColor
import android.media.AudioManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.ParentQuestion
import com.ivanherboch.klemo.data.ApkInstaller
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.InstallLaunchResult
import com.ivanherboch.klemo.feature.home.AlphabetScreen
import com.ivanherboch.klemo.feature.parent.AppMenuSheet
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeViewModel
import com.ivanherboch.klemo.feature.parent.FirstLaunchScreen
import com.ivanherboch.klemo.feature.parent.ParentAreaScreen
import com.ivanherboch.klemo.feature.parent.ParentGateDialog
import com.ivanherboch.klemo.feature.parent.ParentViewModel
import com.ivanherboch.klemo.feature.home.RoomBookScreen
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.voicelab.VoiceLabScreen
import com.ivanherboch.klemo.feature.voicelab.VoiceLabViewModel
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.SunnyMeadowBackdrop
import com.ivanherboch.klemo.ui.isCompactHeight
import com.ivanherboch.klemo.ui.isTablet
import com.ivanherboch.klemo.ui.isTwoPane
import com.ivanherboch.klemo.voice.AndroidVoice

private enum class RootScreen {
    CHILD,
    PARENT,
    VOICE_LAB,
}

private enum class GateDestination {
    APP_MENU,
    PARENT_AREA,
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

/** Activité principale de Klémo. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Les touches de volume règlent toujours la voix de Léo, jamais la sonnerie.
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT),
        )
        val app = application as KlemoApp
        setContent {
            KlemoTheme {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val twoPane = isTwoPane(maxWidth, maxHeight)
                    val compactH = isCompactHeight(maxHeight)
                    val tablet = isTablet(maxWidth, maxHeight)
                    CompositionLocalProvider(
                        LocalIsTwoPane provides twoPane,
                        LocalCompactHeight provides compactH,
                        LocalIsTablet provides tablet,
                        LocalFeedback provides app.feedback,
                    ) {
                        val context = LocalContext.current
                        val childVm: ChildHomeViewModel = viewModel(factory = KlemoViewModels.Factory)
                        val childState by childVm.state.collectAsStateWithLifecycle()
                        val parentVm: ParentViewModel = viewModel(factory = KlemoViewModels.Factory)
                        val parentState by parentVm.state.collectAsStateWithLifecycle()

                        var screen by remember { mutableStateOf(RootScreen.CHILD) }
                        var showAppMenu by remember { mutableStateOf(false) }
                        var pendingGate by remember { mutableStateOf<Pair<ParentQuestion, GateDestination>?>(null) }

                        val hasUpdateAvailable = parentState.updateRelease != null ||
                            AppUpdates.isNewer(childState.settings.updateAvailable, app.container.updates.currentVersion)

                        val launchInstaller: (java.io.File) -> Unit = { file ->
                            when (ApkInstaller.installApk(context, file)) {
                                InstallLaunchResult.Launched -> Unit
                                InstallLaunchResult.NeedsPermission ->
                                    parentVm.setUpdateStatus("Autorisez l'installation depuis Klémo dans les paramètres, puis appuyez sur « Installer ».")
                                InstallLaunchResult.Failed ->
                                    parentVm.setUpdateStatus("Impossible de lancer l'installeur. Ouvrez la page GitHub pour télécharger l'APK.")
                            }
                        }
                        val onInstallOrDownloadUpdate: () -> Unit = {
                            parentVm.downloadUpdate(context.cacheDir, launchInstaller)
                        }

                        LaunchedEffect(childState.settings.hapticsEnabled) {
                            app.feedback.hapticsEnabled = childState.settings.hapticsEnabled
                        }
                        LaunchedEffect(childState.settings.soundEffectsEnabled) {
                            app.feedback.soundsEnabled = childState.settings.soundEffectsEnabled
                            app.feedback.prepareSounds()
                        }
                        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                            childVm.refreshVoiceStatus()
                        }
                        LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                            childVm.onAppPaused()
                        }

                        val inChildZone = childState.loaded && childState.profiles.isNotEmpty() && screen == RootScreen.CHILD
                        SystemBars(hidden = inChildZone)
                        LaunchedEffect(inChildZone) {
                            if (inChildZone) childVm.greet()
                        }

                        Box(Modifier.fillMaxSize()) {
                            when {
                                !childState.loaded -> {
                                    SunnyMeadowBackdrop(Modifier.fillMaxSize())
                                    LeoMascot(size = 168.dp, modifier = Modifier.align(Alignment.Center))
                                }
                                childState.profiles.isEmpty() -> FirstLaunchScreen(
                                    offlineFrenchAvailable = childState.offlineFrenchAvailable,
                                    onInstallVoice = {
                                        if (!AndroidVoice.openInstallFrenchVoice(context)) {
                                            Toast.makeText(context, "Impossible d'ouvrir les paramètres de synthèse vocale.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onRefreshVoice = { childVm.refreshVoiceStatus() },
                                    onCreateProfile = { name, avatar -> childVm.createFirstProfile(name, avatar) },
                                )
                                screen == RootScreen.VOICE_LAB -> {
                                    val labVm: VoiceLabViewModel = viewModel(factory = KlemoViewModels.Factory)
                                    VoiceLabScreen(labVm, onBack = { screen = RootScreen.PARENT })
                                }
                                screen == RootScreen.PARENT -> ParentAreaScreen(
                                    state = parentState,
                                    backup = app.container.backup,
                                    onBack = { screen = RootScreen.CHILD },
                                    onOpenVoiceLab = { screen = RootScreen.VOICE_LAB },
                                    onSelectProfile = { parentVm.selectProfile(it) },
                                    onAddProfile = { n, a -> parentVm.addProfile(n, a) },
                                    onRenameProfile = { id, n, a -> parentVm.renameProfile(id, n, a) },
                                    onDeleteProfile = { parentVm.deleteProfile(it) },
                                    onSetUnlockedStep = { parentVm.setUnlockedStep(it) },
                                    onSetLetterStyle = { parentVm.setLetterStyle(it) },
                                    onSetSpeechRate = { parentVm.setSpeechRate(it) },
                                    onSetSessionMinutes = { parentVm.setSessionMinutes(it) },
                                    onSetSoundEffects = { parentVm.setSoundEffectsEnabled(it) },
                                    onSetHaptics = { parentVm.setHapticsEnabled(it) },
                                    onTestVoice = { parentVm.testVoice() },
                                    onRefreshVoice = { parentVm.refreshVoiceStatus() },
                                    onBackupMessage = { parentVm.setBackupMessage(it) },
                                    onCheckUpdates = { parentVm.checkForUpdates() },
                                    onInstallOrDownloadUpdate = onInstallOrDownloadUpdate,
                                )
                                childState.openMode != null -> {
                                    val openMode = childState.openMode!!
                                    val targetStep = childState.openStep
                                    val stepVm: StepSessionViewModel = viewModel(factory = KlemoViewModels.Factory)
                                    val stepState by stepVm.state.collectAsStateWithLifecycle()
                                    LaunchedEffect(childState.sessionNonce, targetStep, openMode) {
                                        stepVm.startSession(openMode, targetStep)
                                    }
                                    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { stepVm.onAppPaused() }
                                    LifecycleEventEffect(Lifecycle.Event.ON_START) { stepVm.onAppResumed() }
                                    val activeSession = stepState.session
                                    KeepScreenOn(activeSession != null && !activeSession.finished && !stepState.resting)
                                    if (activeSession != null) {
                                        ChildZone {
                                            StepExerciseScreen(
                                                state = stepState,
                                                session = activeSession,
                                                actions = remember(stepVm, childVm, openMode, targetStep) {
                                                    ExerciseActions(
                                                        onExit = {
                                                            stepVm.closeAll()
                                                            childVm.closeSession()
                                                        },
                                                        onRepeat = stepVm::repeatCurrent,
                                                        onPlaySound = stepVm::playGraphemeSound,
                                                        onPlaySyllable = stepVm::playSyllable,
                                                        onPlayWordHint = stepVm::playWordHint,
                                                        onPlayWordSyllable = stepVm::playWordSyllable,
                                                        onChoiceSelected = stepVm::onChoiceSelected,
                                                        onTileTapped = stepVm::onTileTapped,
                                                        onRemoveSlot = stepVm::onRemoveSlot,
                                                        onInteractiveCompleted = stepVm::onInteractiveCompleted,
                                                        onNextExercise = stepVm::nextExercise,
                                                        onReplaySession = { stepVm.startSession(openMode, targetStep) },
                                                        onEncourageReading = stepVm::encourageReading,
                                                        onChildActivity = stepVm::onChildActivity,
                                                        onAskLeave = stepVm::askLeave,
                                                        onStay = stepVm::stayInSession,
                                                    )
                                                },
                                            )
                                        }
                                    } else {
                                        SunnyMeadowBackdrop(Modifier.fillMaxSize())
                                    }
                                }
                                childState.openAlphabet -> ChildZone {
                                    AlphabetScreen(
                                        state = childState,
                                        onBack = { childVm.closeAlphabet() },
                                        onRepeat = { childVm.repeatInstruction() },
                                        onSpeakLetter = { childVm.speakAlphabetLetter(it) },
                                        onPlayLetters = { childVm.openDirectMode(com.ivanherboch.klemo.content.SessionMode.LETTERS) },
                                        onSpeakSyllable = { w, syl -> childVm.speakWordSyllable(w, syl) },
                                        onSpeakWordBySyllables = { childVm.speakWordBySyllables(it) },
                                        onTraceCompleted = { childVm.praiseTrace(it) },
                                    )
                                }
                                childState.openRoom != null -> ChildZone {
                                    RoomBookScreen(
                                        theme = childState.openRoom!!,
                                        state = childState,
                                        onBack = { childVm.closeRoom() },
                                        onPrev = { childVm.prevWord() },
                                        onNext = { childVm.nextWord() },
                                        onSpeakWord = { childVm.speakWord(it) },
                                        onRepeat = { childVm.repeatInstruction() },
                                        onSpeakSyllable = { w, syl -> childVm.speakWordSyllable(w, syl) },
                                        onSpeakWordBySyllables = { childVm.speakWordBySyllables(it) },
                                    )
                                }
                                else -> ChildZone {
                                    ChildHomeScreen(
                                        state = childState,
                                        hasUpdateAvailable = hasUpdateAvailable,
                                        onOpenMenu = { pendingGate = ParentGate.pick() to GateDestination.APP_MENU },
                                        onSelectSpace = { childVm.selectSpace(it) },
                                        onBackToMenu = { childVm.backToMenu() },
                                        onRepeat = { childVm.repeatInstruction() },
                                        onQuickPlay = { childVm.quickPlay() },
                                        onStartDirectMode = { childVm.openDirectMode(it) },
                                        onOpenRoom = { childVm.openRoom(it) },
                                        onOpenAlphabet = { childVm.openAlphabet() },
                                        onParentLockTap = { childVm.sayParentsOnly() },
                                        onIdleReminder = {
                                            // Un parent est peut-être en train de lire la question : Léo se tait.
                                            if (pendingGate == null && !showAppMenu) childVm.remindPlay()
                                        },
                                    )
                                }
                            }

                            if (showAppMenu) {
                                AppMenuSheet(
                                    state = parentState,
                                    onCheckUpdates = { parentVm.checkForUpdates() },
                                    onInstallOrDownload = onInstallOrDownloadUpdate,
                                    onOpenGitHub = { url -> ApkInstaller.openUrlInBrowser(context, url) },
                                    onOpenParentArea = {
                                        showAppMenu = false
                                        screen = RootScreen.PARENT
                                    },
                                    onClose = { showAppMenu = false },
                                )
                            }

                            pendingGate?.let { (q, dest) ->
                                ParentGateDialog(
                                    question = q,
                                    onSuccess = {
                                        pendingGate = null
                                        when (dest) {
                                            GateDestination.APP_MENU -> showAppMenu = true
                                            GateDestination.PARENT_AREA -> screen = RootScreen.PARENT
                                        }
                                    },
                                    onDismiss = { pendingGate = null },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            (application as KlemoApp).container.release()
        }
        super.onDestroy()
    }
}

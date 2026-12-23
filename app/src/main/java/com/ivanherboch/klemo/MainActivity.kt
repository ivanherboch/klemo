package com.ivanherboch.klemo

import android.graphics.Color as AColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.ParentQuestion
import com.ivanherboch.klemo.data.ApkInstaller
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.InstallLaunchResult
import com.ivanherboch.klemo.feature.AlphabetScreen
import com.ivanherboch.klemo.feature.AppMenuSheet
import com.ivanherboch.klemo.feature.ChildHomeScreen
import com.ivanherboch.klemo.feature.ChildHomeViewModel
import com.ivanherboch.klemo.feature.FirstLaunchScreen
import com.ivanherboch.klemo.feature.ParentAreaScreen
import com.ivanherboch.klemo.feature.ParentGateDialog
import com.ivanherboch.klemo.feature.ParentViewModel
import com.ivanherboch.klemo.feature.RoomBookScreen
import com.ivanherboch.klemo.feature.StepExerciseScreen
import com.ivanherboch.klemo.feature.StepHubScreen
import com.ivanherboch.klemo.feature.StepSessionViewModel
import com.ivanherboch.klemo.feature.VoiceLabScreen
import com.ivanherboch.klemo.feature.VoiceLabViewModel
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.ui.LoadingState
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.isCompactHeight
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

/** Activité principale de Klémo. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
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
                    CompositionLocalProvider(
                        LocalIsTwoPane provides twoPane,
                        LocalCompactHeight provides compactH,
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
                        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                            childVm.refreshVoiceStatus()
                        }

                        Box(Modifier.fillMaxSize()) {
                            when {
                                !childState.loaded -> LoadingState("Chargement de Klémo…")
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
                                childState.openAlphabet -> AlphabetScreen(
                                    state = childState,
                                    onBack = { childVm.closeAlphabet() },
                                    onRepeat = { childVm.repeatInstruction() },
                                    onSpeakLetter = { childVm.speakAlphabetLetter(it) },
                                    onPlayLetters = { childVm.openDirectMode(com.ivanherboch.klemo.content.SessionMode.LETTERS) },
                                    onSpeakSyllable = { w, syl -> childVm.speakWordSyllable(w, syl) },
                                )
                                childState.openStep != null -> {
                                    val targetStep = childState.openStep!!
                                    val directMode = childState.directMode
                                    val stepVm: StepSessionViewModel = viewModel(factory = KlemoViewModels.Factory)
                                    val stepState by stepVm.state.collectAsStateWithLifecycle()
                                    LaunchedEffect(targetStep, directMode) {
                                        if (directMode != null) {
                                            stepVm.startSession(directMode, targetStep)
                                        } else {
                                            stepVm.openHub(targetStep)
                                        }
                                    }
                                    val activeSession = stepState.session
                                    if (activeSession != null) {
                                        StepExerciseScreen(
                                            state = stepState,
                                            session = activeSession,
                                            onExitToHub = {
                                                if (directMode != null) {
                                                    stepVm.closeAll()
                                                    childVm.closeStep()
                                                } else {
                                                    stepVm.exitSessionToHub()
                                                }
                                            },
                                            onRepeat = { stepVm.repeatCurrent() },
                                            onPlaySound = { stepVm.playGraphemeSound(it) },
                                            onPlaySyllable = { stepVm.playSyllable(it) },
                                            onPlayWordHint = { stepVm.playWordHint(it) },
                                            onChoiceSelected = { stepVm.onChoiceSelected(it) },
                                            onTileTapped = { stepVm.onTileTapped(it) },
                                            onRemoveSlot = { stepVm.onRemoveSlot(it) },
                                            onInteractiveCompleted = { stepVm.onInteractiveCompleted() },
                                            onNextExercise = { stepVm.nextExercise() },
                                            onReplaySession = { stepVm.startSession(activeSession.mode, targetStep) },
                                            onPlayWordSyllable = { wid, syl -> stepVm.playWordSyllable(wid, syl) },
                                        )
                                    } else {
                                        StepHubScreen(
                                            state = stepState,
                                            onBack = {
                                                stepVm.closeAll()
                                                childVm.closeStep()
                                            },
                                            onRepeat = { stepVm.repeatCurrent() },
                                            onPlaySound = { stepVm.playGraphemeWithExample(it) },
                                            onStartMode = { stepVm.startSession(it, targetStep) },
                                        )
                                    }
                                }
                                childState.openRoom != null -> RoomBookScreen(
                                    theme = childState.openRoom!!,
                                    state = childState,
                                    onBack = { childVm.closeRoom() },
                                    onPrev = { childVm.prevWord() },
                                    onNext = { childVm.nextWord() },
                                    onSpeakWord = { childVm.speakWord(it) },
                                    onRepeat = { childVm.repeatInstruction() },
                                    onSpeakSyllable = { w, syl -> childVm.speakWordSyllable(w, syl) },
                                )
                                else -> ChildHomeScreen(
                                    state = childState,
                                    hasUpdateAvailable = hasUpdateAvailable,
                                    onOpenMenu = { pendingGate = ParentGate.pick() to GateDestination.APP_MENU },
                                    onSelectSpace = { childVm.selectSpace(it) },
                                    onBackToMenu = { childVm.backToMenu() },
                                    onRepeat = { childVm.repeatInstruction() },
                                    onQuickPlay = { childVm.quickPlay() },
                                    onStartDirectMode = { childVm.openDirectMode(it) },
                                    onDoorClick = { childVm.onDoorClicked(it) },
                                    onOpenRoom = { childVm.openRoom(it) },
                                    onOpenAlphabet = { childVm.openAlphabet() },
                                )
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

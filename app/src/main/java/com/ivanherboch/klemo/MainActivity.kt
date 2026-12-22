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
import com.ivanherboch.klemo.feature.ChildHomeScreen
import com.ivanherboch.klemo.feature.ChildHomeViewModel
import com.ivanherboch.klemo.feature.FirstLaunchScreen
import com.ivanherboch.klemo.feature.ParentAreaScreen
import com.ivanherboch.klemo.feature.ParentGateDialog
import com.ivanherboch.klemo.feature.ParentViewModel
import com.ivanherboch.klemo.feature.RoomBookScreen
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

/** Activité principale de Klémo (squelette v0.2.0). */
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

                        var screen by remember { mutableStateOf(RootScreen.CHILD) }
                        var gateQuestion by remember { mutableStateOf<ParentQuestion?>(null) }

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
                                screen == RootScreen.PARENT -> {
                                    val parentVm: ParentViewModel = viewModel(factory = KlemoViewModels.Factory)
                                    val parentState by parentVm.state.collectAsStateWithLifecycle()
                                    ParentAreaScreen(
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
                                    )
                                }
                                childState.openRoom != null -> RoomBookScreen(
                                    theme = childState.openRoom!!,
                                    state = childState,
                                    onBack = { childVm.closeRoom() },
                                    onPrev = { childVm.prevWord() },
                                    onNext = { childVm.nextWord() },
                                    onSpeakWord = { childVm.speakWord(it) },
                                    onRepeat = { childVm.repeatInstruction() },
                                )
                                else -> ChildHomeScreen(
                                    state = childState,
                                    onSelectSpace = { childVm.selectSpace(it) },
                                    onRepeat = { childVm.repeatInstruction() },
                                    onDoorClick = { childVm.onDoorClicked(it) },
                                    onOpenRoom = { childVm.openRoom(it) },
                                    onParentGateRequested = { gateQuestion = ParentGate.pick() },
                                    onCycleProfile = {
                                        val list = childState.profiles
                                        if (list.size > 1) {
                                            val idx = list.indexOfFirst { it.id == childState.activeProfile?.id }
                                            childVm.selectProfile(list[(idx + 1) % list.size].id)
                                        }
                                    },
                                )
                            }

                            gateQuestion?.let { q ->
                                ParentGateDialog(
                                    question = q,
                                    onSuccess = {
                                        gateQuestion = null
                                        screen = RootScreen.PARENT
                                    },
                                    onDismiss = { gateQuestion = null },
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

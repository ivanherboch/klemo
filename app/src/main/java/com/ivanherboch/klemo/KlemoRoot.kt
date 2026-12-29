package com.ivanherboch.klemo

import android.os.PowerManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.LessonKey
import com.ivanherboch.klemo.content.ParentCode
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.hasLessons
import com.ivanherboch.klemo.content.key
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.sync.SyncState
import com.ivanherboch.klemo.feature.devtools.DevToolsScreen
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.KeepPictures
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.home.AlphabetActions
import com.ivanherboch.klemo.feature.home.AlphabetScreen
import com.ivanherboch.klemo.feature.home.ChildHomeScreen
import com.ivanherboch.klemo.feature.home.ChildHomeState
import com.ivanherboch.klemo.feature.home.ChildHomeViewModel
import com.ivanherboch.klemo.feature.home.HomeActions
import com.ivanherboch.klemo.feature.home.ImagierScreen
import com.ivanherboch.klemo.feature.home.RoomBookScreen
import com.ivanherboch.klemo.feature.home.WhoPlaysOverlay
import com.ivanherboch.klemo.feature.lesson.LessonActions
import com.ivanherboch.klemo.feature.lesson.LessonScreen
import com.ivanherboch.klemo.feature.lesson.LessonViewModel
import com.ivanherboch.klemo.feature.parent.FirstLaunchScreen
import com.ivanherboch.klemo.feature.parent.ParentAreaScreen
import com.ivanherboch.klemo.feature.parent.ParentDoor
import com.ivanherboch.klemo.feature.parent.ParentGateDialog
import com.ivanherboch.klemo.feature.parent.ParentTab
import com.ivanherboch.klemo.feature.parent.ParentViewModel
import com.ivanherboch.klemo.feature.parent.rememberSyncActions
import com.ivanherboch.klemo.feature.parent.rememberUpdateActions
import com.ivanherboch.klemo.feature.rest.PlayPlace
import com.ivanherboch.klemo.feature.rest.PlayTimeViewModel
import com.ivanherboch.klemo.feature.rest.RestActions
import com.ivanherboch.klemo.feature.rest.RestNoticeOverlay
import com.ivanherboch.klemo.feature.rest.RestScreen
import com.ivanherboch.klemo.feature.rest.TimeLeft
import com.ivanherboch.klemo.feature.rest.TogetherReminder
import com.ivanherboch.klemo.feature.rest.clockTime
import com.ivanherboch.klemo.feature.slate.SlateActions
import com.ivanherboch.klemo.feature.slate.SlateScreen
import com.ivanherboch.klemo.feature.slate.SlateViewModel
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.Feedback
import com.ivanherboch.klemo.ui.KeepScreenOn
import com.ivanherboch.klemo.ui.KlemoPage
import com.ivanherboch.klemo.ui.LandBackdrop
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LocalLeftHanded
import com.ivanherboch.klemo.ui.LocalPlaying
import com.ivanherboch.klemo.ui.LocalReadingComfort
import com.ivanherboch.klemo.ui.Stage
import com.ivanherboch.klemo.ui.land
import com.ivanherboch.klemo.ui.onAnyTouch
import com.ivanherboch.klemo.ui.world
import kotlinx.coroutines.awaitCancellation

private enum class RootScreen { CHILD, PARENT, DEV_TOOLS }

/** Ce que le nombre à taper va ouvrir. */
private enum class Gate(val place: String) { PARENTS("Espace parents"), WHO_PLAYS("Changer d'enfant") }

private data class GateQuestion(val gate: Gate, val code: ParentCode, val note: String?)

/** Aiguillage de l'application : premier lancement, zone enfant, et espaces des parents derrière la question parentale. [onReady] : il y a un vrai écran à montrer. */
@Composable
fun KlemoRoot(container: AppContainer, onReady: () -> Unit = {}) {
    val childVm: ChildHomeViewModel = viewModel(factory = KlemoViewModels.Factory)
    val childState by childVm.state.collectAsStateWithLifecycle()
    val parentVm: ParentViewModel = viewModel(factory = KlemoViewModels.Factory)
    val parentState by parentVm.state.collectAsStateWithLifecycle()
    val updates = rememberUpdateActions(parentVm)
    val playVm: PlayTimeViewModel = viewModel(factory = KlemoViewModels.Factory)
    val play by playVm.state.collectAsStateWithLifecycle()

    var screen by remember { mutableStateOf(RootScreen.CHILD) }
    var parentTab by remember { mutableStateOf(ParentTab.CHILD) }
    // En revenant de l'aide au développement, les parents retrouvent la page comme ils l'ont laissée : dépliée, à la même hauteur.
    val parentPlace = rememberSaveableStateHolder()
    var question by remember { mutableStateOf<GateQuestion?>(null) }
    var mistakes by rememberSaveable { mutableIntStateOf(0) }
    val ask = { gate: Gate, note: String? -> question = GateQuestion(gate, ParentGate.first(mistakes), note) }

    val sync by container.sync.state.collectAsStateWithLifecycle(SyncState())
    val received by container.sync.received.collectAsStateWithLifecycle()

    FeedbackSettings(container.feedback, childState.settings)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { childVm.refreshVoiceStatus() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        childVm.onAppPaused()
        playVm.playTogether(false)
    }
    CloseBehindParents(container.parentDoor) { screen = RootScreen.CHILD }

    val loaded = childState.loaded && play.loaded
    LaunchedEffect(loaded) { if (loaded) onReady() }
    val inChildZone = loaded && childState.profiles.isNotEmpty() && screen == RootScreen.CHILD
    SystemBars(hidden = inChildZone)
    LaunchedEffect(inChildZone) {
        if (inChildZone) {
            if (play.resting) playVm.greetAsleep() else childVm.greet()
        }
    }
    CountPlayTime(playVm, active = inChildZone && question == null)
    if (play.resting) PutEverythingAway(childVm)
    if (loaded) childState.activeProfile?.let { KeepHistory(container.history, it, page = if (screen != RootScreen.CHILD) "PARENTS" else if (play.resting) "REST" else childState.page) }
    val nothingOpen = inChildZone && question == null && (play.resting || childState.place == PlayPlace.MENU)
    val playing = inChildZone && !play.resting && childState.place == PlayPlace.GAME
    SideEffect {
        container.launcherIcon.busy = !nothingOpen
        container.sync.playing.value = playing
    }
    // Un choix des parents ou une pause vient peut-être d'être enregistré.
    LaunchedEffect(screen, play.resting) { container.sync.exchange() }
    LaunchedEffect(received) { playVm.catchUp() }
    // Les parents ont pu regarder la page d'un autre enfant : l'accueil retrouve celui qui joue.
    LaunchedEffect(screen) { if (screen == RootScreen.CHILD) parentVm.watch(null) }

    // Les écrans de l'enfant se rangent pour sa main et pour ses yeux ; ceux des parents ne changent pas.
    CompositionLocalProvider(
        LocalLeftHanded provides (childState.activeProfile?.leftHanded == true),
        LocalReadingComfort provides childState.settings.readingComfort,
        LocalPlaying provides container.voice.playing.collectAsStateWithLifecycle(),
    ) {
        Box(Modifier.fillMaxSize()) {
            when {
                !loaded -> {
                    Box(Modifier.fillMaxSize().background(KlemoPage))
                    LeoMascot(size = 168.dp, modifier = Modifier.align(Alignment.Center))
                }
                childState.profiles.isEmpty() -> FirstLaunchScreen(onCreateProfile = childVm::createFirstProfile, sync = sync, syncActions = rememberSyncActions(container.sync))
                screen == RootScreen.DEV_TOOLS -> DevToolsScreen(onBack = { screen = RootScreen.PARENT })
                screen == RootScreen.PARENT -> parentPlace.SaveableStateProvider(RootScreen.PARENT) {
                    val siblings = rememberSiblings(playVm, childState, play.resting)
                    ParentAreaScreen(
                        vm = parentVm,
                        backup = container.backup,
                        updates = updates,
                        sync = container.sync,
                        syncState = sync,
                        restUntilMs = play.restUntilMs.takeIf { play.resting },
                        siblings = siblings,
                        // Léo dort encore pour lui : les parents restent dans leur espace, où ils voient jusqu'à quand.
                        onPlayAs = {
                            parentVm.playAs(it.id)
                            if (it in siblings) screen = RootScreen.CHILD
                        },
                        onLetPlay = playVm::letPlay,
                        together = play.together,
                        onPlayTogether = {
                            playVm.playTogether(it)
                            if (it) screen = RootScreen.CHILD
                        },
                        tab = parentTab,
                        onTab = { parentTab = it },
                        onBack = { screen = RootScreen.CHILD },
                        onOpenDevTools = { screen = RootScreen.DEV_TOOLS },
                    )
                }
                play.resting -> ChildZone {
                    RestScreen(
                        state = play,
                        actions = remember(playVm, childVm) {
                            RestActions(
                                onLampOff = playVm::lampOff,
                                onAsk = playVm::askWhileAsleep,
                                onOpenParents = { ask(Gate.PARENTS, "Pause jusqu'à ${clockTime(play.restUntilMs)}") },
                            )
                        },
                    )
                }
                else -> Box(Modifier.fillMaxSize().onAnyTouch(moving = true, onTouch = playVm::onTouch)) {
                    ChildRoot(
                        vm = childVm,
                        playVm = playVm,
                        state = childState,
                        parentNews = listOfNotNull(parentState.news, sync.news).joinToString(", ").ifEmpty { null },
                        onOpenParents = { ask(Gate.PARENTS, null) },
                        onChangeChild = { ask(Gate.WHO_PLAYS, playVm.minutesLeft?.let { timeLeft(childState.activeProfile?.name.orEmpty(), it) }) },
                        onIdleReminder = {
                            // Un parent est peut-être à la porte de son espace, ou Léo en train de prévenir : il ne dit rien d'autre.
                            if (question == null && play.notice == null) childVm.remindPlay()
                        },
                    )
                    play.togetherMinutes?.let { TogetherReminder(it, Modifier.align(Alignment.BottomStart)) }
                    play.whoPlays?.let { ChildZone { WhoPlaysOverlay(it, childState.activeProfile?.id, onPick = playVm::plays) } }
                    play.notice?.let { ChildZone { RestNoticeOverlay(it, onAccept = playVm::acceptNotice, onRepeat = playVm::repeatNotice) } }
                }
            }

            question?.let { (gate, code, note) ->
                ParentGateDialog(
                    first = code,
                    onSuccess = {
                        question = null
                        mistakes = 0
                        when (gate) {
                            Gate.PARENTS -> {
                                parentTab = ParentTab.CHILD
                                parentPlace.removeState(RootScreen.PARENT)
                                screen = RootScreen.PARENT
                            }
                            Gate.WHO_PLAYS -> playVm.askWhoPlays()
                        }
                    },
                    onDismiss = { question = null },
                    onRefused = {
                        question = null
                        childVm.sayParentsOnly()
                    },
                    note = note,
                    place = gate.place,
                    onMistake = { mistakes++ },
                )
            }
        }
    }
}

/** Un enfant qui n'a presque plus de temps demande volontiers le profil d'un autre : l'adulte le voit avant de répondre. */
private fun timeLeft(name: String, minutes: Int): String = when (minutes) {
    0 -> "Le temps de jeu de $name est fini."
    1 -> "Il reste moins d'une minute de jeu à $name."
    else -> "Il reste $minutes min de jeu à $name."
}

/** Les autres enfants pour qui Léo ne dort pas : ils peuvent prendre l'écran, si les parents le veulent. */
@Composable
private fun rememberSiblings(vm: PlayTimeViewModel, state: ChildHomeState, resting: Boolean): List<ChildProfile> {
    val siblings by produceState(emptyList(), state.profiles, state.activeProfile?.id, resting) {
        value = vm.family().filter { !it.isResting && it.child.id != state.activeProfile?.id }.map { it.child }
    }
    return siblings
}

/** Où en est l'enfant : rien de commencé, une page ouverte, ou un jeu. */
private val ChildHomeState.place: PlayPlace
    get() = when {
        openMode != null || openLessons != null -> PlayPlace.GAME
        openSlate || openAlphabet || openRoom != null -> PlayPlace.PAGE
        else -> PlayPlace.MENU
    }

/** La page ouverte, telle que l'historique la nomme. */
private val ChildHomeState.page: String
    get() = when {
        openMode != null -> "GAME"
        openLessons != null -> "LESSONS"
        openSlate -> "SLATE"
        openAlphabet -> "ALPHABET"
        openRoom != null -> "ROOM"
        openImagier -> "IMAGIER"
        else -> "HOME"
    }

/** Provisoire ; voir [GameHistory]. */
@Composable
private fun KeepHistory(history: GameHistory, child: ChildProfile, page: String) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(history, child.id, page, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val from = System.currentTimeMillis()
            try {
                awaitCancellation()
            } finally {
                val now = System.currentTimeMillis()
                history.visited(child, page, (now - from) / 1_000L, now)
            }
        }
    }
}

/** Compte le temps de jeu, seulement quand l'enfant a l'écran devant lui. */
@Composable
private fun CountPlayTime(vm: PlayTimeViewModel, active: Boolean) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(vm, active, owner) {
        if (active) owner.repeatOnLifecycle(Lifecycle.State.RESUMED) { vm.count() }
    }
}

/** L'adulte s'est absenté trop longtemps : [onClose] ramène à la zone enfant avant que l'écran ne se montre. */
@Composable
private fun CloseBehindParents(door: ParentDoor, onClose: () -> Unit) {
    val power = LocalContext.current.getSystemService(PowerManager::class.java)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { door.onLeft(screenOff = !power.isInteractive) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { if (door.closedMeanwhile()) onClose() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { door.onBack() }
}

/** Léo dort : ce qui était ouvert se range et se tait, et l'accueil attendra l'enfant au réveil. */
@Composable
private fun PutEverythingAway(childVm: ChildHomeViewModel) {
    val sessionVm: StepSessionViewModel = viewModel(factory = KlemoViewModels.Factory)
    val lessonVm: LessonViewModel = viewModel(factory = KlemoViewModels.Factory)
    val slateVm: SlateViewModel = viewModel(factory = KlemoViewModels.Factory)
    LaunchedEffect(Unit) {
        if (childVm.state.value.openMode != null) sessionVm.closeAll()
        lessonVm.close()
        if (childVm.state.value.openSlate) slateVm.close()
        childVm.putAway()
    }
}

/**
 * Zone enfant : une séance, une leçon, l'ardoise, l'abécédaire, l'imagier ou une de ses familles, ou à défaut le grand menu.
 * [playVm] décide si le temps de jeu permet de commencer un jeu ou de tourner une page ; un jeu commencé, lui, va toujours au bout.
 */
@Composable
private fun ChildRoot(
    vm: ChildHomeViewModel,
    playVm: PlayTimeViewModel,
    state: ChildHomeState,
    parentNews: String?,
    onOpenParents: () -> Unit,
    onChangeChild: () -> Unit,
    onIdleReminder: () -> Unit,
) {
    val openMode = state.openMode
    val openLessons = state.openLessons
    val openRoom = state.openRoom
    // À chaque ouverture aussi : après la fête d'un jeu, la leçon suivante est de nouveau un jeu commencé, qui va au bout.
    LaunchedEffect(state.place, state.sessionNonce) { playVm.onPlace(state.place) }
    LaunchedEffect(state.sessionNonce, openMode, openRoom) { playVm.onShared(openRoom != null || openMode == SessionMode.EARS && state.level == SchoolLevel.CP) }
    when {
        openMode != null -> SessionRoot(
            mode = openMode,
            step = state.openStep,
            lesson = state.lesson,
            nonce = state.sessionNonce,
            timeLeft = playVm,
            onAlbum = { playVm.onShared(it) },
            onFinished = { playVm.onPlace(if (it) PlayPlace.PAGE else PlayPlace.GAME) },
            onClose = { finished, last -> if (playVm.closeGame(last)) vm.closeSession(finished) },
            onContinue = playVm::startGame,
            onNextLesson = vm::nextLesson,
        )
        openLessons != null -> LessonRoot(
            openLessons,
            state.openStep,
            state.sessionNonce,
            onChoosing = { playVm.onPlace(if (it) PlayPlace.LESSON_MENU else PlayPlace.GAME) },
            onChosen = playVm::startGame,
            onBack = { if (playVm.closeGame(last = false)) vm.closeLessons() },
            onPlay = vm::playLesson,
        )
        state.openSlate -> SlateRoot(
            onBack = { playVm.turnPage(vm::closeSlate) },
            onPlay = { playVm.startGame { vm.openDirectMode(SessionMode.WRITING) } },
        )
        state.openAlphabet -> ChildZone {
            AlphabetScreen(
                state = state,
                actions = remember(vm, playVm) {
                    AlphabetActions(
                        onBack = { playVm.turnPage(vm::backInAlphabet) },
                        onRepeat = vm::repeatInstruction,
                        onSpeakLetter = vm::speakLetter,
                        onPrevLetter = vm::prevLetter,
                        onNextLetter = { playVm.turnPage(vm::nextLetter) },
                        onShowAllLetters = vm::showAllLetters,
                        onSelectLetter = vm::showLetter,
                        onPlayLetters = { playVm.startGame { vm.openDirectMode(SessionMode.LETTERS) } },
                        onTraceCompleted = vm::praiseTrace,
                    )
                },
            )
        }
        openRoom != null -> ChildZone {
            RoomBookScreen(
                theme = openRoom,
                state = state,
                onBack = { playVm.turnPage(vm::closeRoom) },
                onPrev = vm::prevWord,
                onNext = { playVm.turnPage(vm::nextWord) },
                onSpeakWord = vm::speakWord,
                onRepeat = vm::repeatInstruction,
                onSpeakSyllable = vm::speakWordSyllable,
            )
        }
        state.openImagier -> ChildZone {
            ImagierScreen(
                state = state,
                onBack = vm::closeImagier,
                onRepeat = vm::repeatInstruction,
                onPlay = { playVm.startGame { vm.openDirectMode(SessionMode.DISCOVER) } },
                onOpenRoom = vm::openRoom,
            )
        }
        else -> {
            val openParents by rememberUpdatedState(onOpenParents)
            val changeChild by rememberUpdatedState(onChangeChild)
            val remind by rememberUpdatedState(onIdleReminder)
            // Les mêmes tant que l'accueil est là : l'écran n'a rien à refaire quand quelque chose change autour de lui.
            val actions = remember(vm, playVm) {
                HomeActions(
                    onQuickPlay = { playVm.startGame(vm::quickPlay) },
                    onOpenGame = { mode -> playVm.startGame { vm.openDirectMode(mode) } },
                    onOpenLessons = { mode -> playVm.startGame { vm.openLessons(mode) } },
                    onOpenAlphabet = vm::openAlphabet,
                    onOpenSlate = vm::openSlate,
                    onOpenImagier = vm::openImagier,
                    onTurnTo = vm::turnHomeTo,
                    onRepeat = vm::repeatInstruction,
                    onLeoTrick = vm::playWithLeo,
                    onNameTap = vm::spellName,
                    onNameHold = { changeChild() },
                    onIdleReminder = { remind() },
                    onOpenParents = { openParents() },
                )
            }
            ChildZone { ChildHomeScreen(state, actions, parentNews, vm.speaking.collectAsStateWithLifecycle()) }
        }
    }
}

/** L'ardoise magique, neuve à chaque ouverture. */
@Composable
private fun SlateRoot(onBack: () -> Unit, onPlay: () -> Unit) {
    val vm: SlateViewModel = viewModel(factory = KlemoViewModels.Factory)
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.open() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.close() }
    val leave by rememberUpdatedState(onBack)
    val play by rememberUpdatedState(onPlay)
    val actions = remember(vm) {
        SlateActions(
            onBack = {
                vm.close()
                leave()
            },
            onPlay = {
                vm.close()
                play()
            },
            onAsk = vm::ask,
            onWriting = vm::onWriting,
            onPause = vm::onPause,
            onErase = vm::erase,
            onRestartName = vm::restartName,
        )
    }
    ChildZone { SlateScreen(state, actions) }
}

/**
 * Leçon de syllabes ou de mots ; [nonce] change à chaque ouverture, pour reprendre à la première leçon pas encore faite.
 * [onChoosing] : l'enfant regarde toutes les leçons, et rien n'est commencé ; [onChosen] vérifie qu'il reste du temps pour celle qu'il touche.
 */
@Composable
private fun LessonRoot(
    mode: SessionMode,
    step: Int,
    nonce: Int,
    onChoosing: (Boolean) -> Unit,
    onChosen: (begin: () -> Unit) -> Unit,
    onBack: () -> Unit,
    onPlay: (LessonKey) -> Unit,
) {
    val vm: LessonViewModel = viewModel(factory = KlemoViewModels.Factory)
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(nonce, step, mode) { vm.open(mode, step, opening = nonce) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.onAppPaused() }

    val open = state
    if (open == null) {
        LandBackdrop(mode.world.land(), remember { Stage() }, distant = true)
        return
    }
    LaunchedEffect(open.choosing, nonce) { onChoosing(open.choosing) }
    val lesson = open.lesson.key
    val choose by rememberUpdatedState(onChosen)
    val back by rememberUpdatedState(onBack)
    val play by rememberUpdatedState(onPlay)
    val actions = remember(vm, lesson) {
        LessonActions(
            onBack = {
                if (!vm.backToPage()) {
                    vm.close()
                    back()
                }
            },
            onRepeat = vm::repeat,
            onPrev = vm::prevPage,
            onNext = vm::nextPage,
            onPlay = {
                vm.close()
                play(lesson)
            },
            onPiece = vm::playPiece,
            onWord = vm::playWord,
            onChoose = vm::chooseLesson,
            onSelect = { chosen -> choose { vm.selectLesson(chosen) } },
        )
    }
    ChildZone { LessonScreen(open, actions) }
}

/**
 * Séance d'exercices ; [nonce] change à chaque ouverture, pour repartir d'une séance neuve.
 * Après une leçon, « continuer » n'en rejoue pas une au hasard : [onNextLesson] apprend d'abord la suite.
 * [timeLeft] prévient l'enfant entre deux exercices ; [onAlbum] : un petit livre s'ouvre, ou se ferme ; [onFinished] : la fête commence, ou une autre séance ; [onContinue] vérifie qu'il reste du temps pour une autre séance.
 */
@Composable
private fun SessionRoot(
    mode: SessionMode,
    step: Int,
    lesson: LessonKey,
    nonce: Int,
    timeLeft: TimeLeft,
    onAlbum: (Boolean) -> Unit,
    onFinished: (Boolean) -> Unit,
    onClose: (finished: Boolean, last: Boolean) -> Unit,
    onContinue: (begin: () -> Unit) -> Unit,
    onNextLesson: () -> Unit,
) {
    val vm: StepSessionViewModel = viewModel(factory = KlemoViewModels.Factory)
    val state by vm.state.collectAsStateWithLifecycle()
    val spoken = vm.spoken.collectAsStateWithLifecycle()
    LaunchedEffect(nonce, step, mode) { vm.startSession(mode, step, lesson, timeLeft, opening = nonce) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.onAppPaused() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { vm.onAppResumed() }

    val session = state.session
    KeepScreenOn(session != null && !session.finished && !state.resting)
    if (session == null) {
        LandBackdrop(mode.world.land(), remember { Stage() })
        return
    }
    LaunchedEffect(session.finished) { onFinished(session.finished) }
    KeepPictures(session, vm::album)
    if (session.current is Exercise.Album) DisposableEffect(Unit) {
        onAlbum(true)
        onDispose { onAlbum(false) }
    }
    val close by rememberUpdatedState(onClose)
    val goOn by rememberUpdatedState(onContinue)
    val nextLesson by rememberUpdatedState(onNextLesson)
    val actions = remember(vm, mode, step) {
        ExerciseActions(
            onExit = {
                val left = vm.state.value.session
                vm.closeAll()
                close(left?.finished == true, left?.isLast == true)
            },
            onRepeat = vm::repeatCurrent,
            onPlayLetterName = vm.sounds::letterName,
            onPlaySyllablePiece = vm.sounds::syllablePiece,
            onPlaySyllable = vm.sounds::syllable,
            onPlayWordHint = vm::playWordHint,
            onPlayWordSyllable = vm.sounds::wordSyllable,
            onChoiceSelected = vm::onChoiceSelected,
            onTileTapped = vm::onTileTapped,
            onRemoveSlot = vm::onRemoveSlot,
            onNextTap = vm::onNextTap,
            onPlayAnswer = vm.sounds::answer,
            onPlayNoise = vm.sounds::noise,
            onPiecePlaced = vm::onPiecePlaced,
            onPieceTaken = vm::onPieceTaken,
            onHandedOver = vm::onHandedOver,
            onInteractiveCompleted = vm::onInteractiveCompleted,
            onWriting = vm::onWriting,
            onWritten = vm::onWritten,
            onAskToRead = vm::onAskToRead,
            onNextExercise = vm::nextExercise,
            onReplaySession = {
                goOn {
                    if (mode.hasLessons) {
                        vm.closeAll()
                        nextLesson()
                    } else {
                        vm.startSession(mode, step, timeLeft = timeLeft)
                    }
                }
            },
            onEncourageReading = vm::encourageReading,
            onChildActivity = vm::onChildActivity,
            onAskLeave = vm::askLeave,
            onStay = vm::stayInSession,
        )
    }
    ChildZone { StepExerciseScreen(state, session, actions, spoken) }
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

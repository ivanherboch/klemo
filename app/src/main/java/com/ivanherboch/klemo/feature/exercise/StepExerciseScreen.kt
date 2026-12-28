package com.ivanherboch.klemo.feature.exercise

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.content.SyllablePiece
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.ConfettiBurst
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.Land
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.PreloadDrawings
import com.ivanherboch.klemo.ui.PreloadPhotos
import com.ivanherboch.klemo.ui.Stage
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.arrives
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.land
import com.ivanherboch.klemo.ui.lit
import com.ivanherboch.klemo.ui.onAnyTouch
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import com.ivanherboch.klemo.ui.rememberIdle
import com.ivanherboch.klemo.ui.rememberWalk
import com.ivanherboch.klemo.ui.world
import kotlinx.coroutines.flow.map

/** Tout ce que l'enfant peut faire pendant une séance. */
@Immutable
class ExerciseActions(
    val onExit: () -> Unit = {},
    val onRepeat: () -> Unit = {},
    val onPlayLetterName: (String) -> Unit = {},
    val onPlaySyllablePiece: (SyllablePiece) -> Unit = {},
    val onPlaySyllable: (SyllableOption) -> Unit = {},
    val onPlayWordHint: (String) -> Unit = {},
    /** Syllabe touchée dans un mot : identifiant du mot, puis syllabe. */
    val onPlayWordSyllable: (String, String) -> Unit = { _, _ -> },
    val onChoiceSelected: (String) -> Unit = {},
    val onTileTapped: (String) -> Unit = {},
    val onRemoveSlot: (Int) -> Unit = {},
    /** Coup de tambour, objet donné à Léo ou wagon ajouté au train. */
    val onNextTap: () -> Unit = {},
    val onPlayAnswer: (String) -> Unit = {},
    val onPlayNoise: (Noise) -> Unit = {},
    /** Une pièce posée sur une place du plateau. */
    val onPiecePlaced: (piece: Int, spot: Int) -> Unit = { _, _ -> },
    /** Reprise dans l'assiette, avant de la donner. */
    val onPieceTaken: (piece: Int) -> Unit = {},
    val onHandedOver: () -> Unit = {},
    val onInteractiveCompleted: () -> Unit = {},
    /** Un doigt se pose sur l'ardoise, puis se lève : ce qui est écrit à ce moment-là. */
    val onWriting: () -> Unit = {},
    val onWritten: (Ink) -> Unit = {},
    /** Il a écrit, et touche Léo pour qu'il lise sans attendre. */
    val onAskToRead: (Ink) -> Unit = {},
    val onNextExercise: () -> Unit = {},
    val onReplaySession: () -> Unit = {},
    val onEncourageReading: () -> Unit = {},
    /** Un doigt s'est posé quelque part, ou y glisse : l'enfant est bien là. */
    val onChildActivity: () -> Unit = {},
    val onAskLeave: () -> Unit = {},
    val onStay: () -> Unit = {},
)

/**
 * L'écran de tous les jeux : aucun texte à lire, rien à faire défiler.
 * Léo se promène dans le pays du jeu choisi ([Land]), les cartes blanches sont posées devant lui ; mise en page tablette/paysage dédiée.
 * Un appui sur « retour » en pleine séance demande d'abord confirmation, en images et à voix haute.
 */
@Composable
fun StepExerciseScreen(
    state: StepUiState,
    session: ExerciseSessionState,
    actions: ExerciseActions,
    spoken: State<Spoken> = remember { mutableStateOf(Spoken()) },
) = WhileLeoSpeaks(session, spoken) {
    // Gardée si Android redessine l'écran : Léo repose alors sa question, et les deux boutons doivent être là.
    var askingLeave by rememberSaveable { mutableStateOf(false) }
    val requestExit: () -> Unit = {
        val started = session.progressCount > 0 || session.attemptsOnCurrent > 0
        if (session.finished || !started) {
            actions.onExit()
        } else {
            askingLeave = true
            actions.onAskLeave()
        }
    }
    val stay: () -> Unit = {
        askingLeave = false
        actions.onStay()
    }
    BackHandler { if (askingLeave) stay() else requestExit() }
    FeedbackVibration(session)
    val upcoming = session.queue.getOrNull(session.index + 1)
    PreloadPhotos(upcoming?.photoWordIds.orEmpty())
    PreloadDrawings(upcoming?.faces.orEmpty())
    val stage = remember { Stage() }
    LaunchedEffect(session.index) { stage.found = null }
    val walk = rememberWalk(session.index, rememberMistakeShake(session))
    val content = Modifier.widthIn(max = 1320.dp).fillMaxWidth()

    ChildScreen(
        land = session.mode.world.land(),
        gap = adaptive(phone = 10.dp, compact = 6.dp, tablet = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.onAnyTouch(moving = true, onTouch = actions.onChildActivity),
        stage = stage,
        walk = walk,
        overlay = {
            ConfettiBurst(
                burstKey = when {
                    session.finished -> "finished"
                    session.feedback == FeedbackKind.CORRECT -> session.index
                    else -> null
                },
                modifier = Modifier.fillMaxSize(),
                pieces = if (session.finished) 60 else 22,
                from = { stage.found },
            )
            if (askingLeave) {
                LeaveSessionOverlay(onStay = stay, onLeave = actions.onExit, onRepeat = actions.onAskLeave)
            }
        },
    ) {
        // Barre haute fixe : retour discret · chemin de la séance · Réécouter
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 10.dp, tablet = 18.dp)),
        ) {
            ChildBackButton(onClick = requestExit, contentDescription = "Retour")
            ProgressPath(
                done = if (session.finished) session.totalPlanned else session.progressCount,
                total = session.totalPlanned.coerceAtLeast(1),
                modifier = Modifier.weight(1f),
            )
            ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = actions.onRepeat)
        }

        val exercise = session.current
        if (session.finished) {
            CelebrationContent(state, session, actions, Modifier.weight(1f).then(content))
        } else if (exercise != null) {
            Box(Modifier.weight(1f).then(content), contentAlignment = Alignment.Center) {
                ExerciseBody(exercise, state, session, actions, Modifier.fillMaxSize())
            }

            // Bouton « Suivant » uniquement après une petite leçon ou une page d'album, que l'enfant quitte quand il veut, et quand la réponse est
            // révélée après 3 essais (la séance continue alors de toute façon toute seule une fois la voix terminée).
            val looking = exercise.isOnlyHeard
            if (exercise is Exercise.Arrange && exercise.board.isHandedOver) {
                HandOverButton(session, actions)
            } else if (looking || session.isShown) {
                NextButton(
                    onClick = if (looking) actions.onInteractiveCompleted else actions.onNextExercise,
                    contentDescription = if (exercise is Exercise.Album && session.page < exercise.book.pages - 1) "Tourner la page" else "Exercice suivant",
                )
            }
        }
    }
}

private val ExerciseSessionState.isShown: Boolean get() = revealCorrect && feedback == FeedbackKind.SHOW_ANSWER

/** La flèche verte du bas de l'écran. */
@Composable
private fun NextButton(onClick: () -> Unit, contentDescription: String) = KlemoPillButton(
    color = KlemoGreen,
    onClick = onClick,
    enabled = LocalAnswersOpen.current,
    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
    height = adaptive(phone = 72.dp, tablet = 82.dp),
    icon = Icons.AutoMirrored.Rounded.ArrowForward,
    iconSize = 42.dp,
    contentDescription = contentDescription,
)

/**
 * « J'ai fini » : la même flèche verte, dès qu'il y a quelque chose dans l'assiette. Sa place est gardée d'avance, pour que rien ne bouge sous le doigt.
 * Si l'enfant s'arrête sans savoir quoi faire, une main la montre, tant qu'il ne l'a pas touchée.
 */
@Composable
private fun HandOverButton(session: ExerciseSessionState, actions: ExerciseActions) = Box(Modifier.height(adaptive(phone = 72.dp, tablet = 82.dp)), contentAlignment = Alignment.Center) {
    if (session.placed.isEmpty() || session.feedback == FeedbackKind.CORRECT) return@Box
    NextButton(if (session.isShown) actions.onNextExercise else actions.onHandedOver, if (session.isShown) "Exercice suivant" else "J'ai fini")
    val waits = LocalAnswersOpen.current && !LocalLeoSpeaks.current && session.attemptsOnCurrent == 0
    if (rememberIdle(session.placed, SHOW_ARROW_MS, enabled = waits)) HandHint(Modifier.align(Alignment.Center).offset(y = 22.dp), size = 72.dp)
}

/** Silence devant l'assiette avant que la main ne montre la flèche verte. */
private const val SHOW_ARROW_MS = 4_000L

/** Vibration douce lors d'une erreur ou d'une réussite. */
@Composable
private fun FeedbackVibration(session: ExerciseSessionState) {
    val fb = LocalFeedback.current
    LaunchedEffect(session.index, session.attemptsOnCurrent, session.feedback) {
        if (session.isMistake) fb?.error() else if (session.feedback == FeedbackKind.CORRECT) fb?.success()
    }
}

/** Une pièce, un tracé ou un mot raté : ce que l'enfant a en main, et cela seul, fait doucement « non ». Une carte touchée à tort le fait elle-même. */
@Composable
private fun rememberMistakeShake(session: ExerciseSessionState): State<Float> {
    val animations = rememberAnimationsEnabled()
    val shake = remember { Animatable(0f) }
    LaunchedEffect(session.index, session.attemptsOnCurrent) {
        if (animations && session.isMistake && session.lastWrongId == null) {
            for (target in listOf(-10f, 10f, -6f, 6f, 0f)) shake.animateTo(target, tween(60))
        } else {
            shake.snapTo(0f)
        }
    }
    return shake.asState()
}

/** Chemin de la séance : il se remplit de vert jusqu'à l'étoile, qui devient dorée à la fin. Un point par jeu qui reste. */
@Composable
private fun ProgressPath(done: Int, total: Int, modifier: Modifier = Modifier) {
    val c = LocalKlemo.current
    val reached = animateFloatAsState(done / total.toFloat(), tween(if (rememberAnimationsEnabled()) 600 else 0), label = "progress")
    val thick = adaptive(phone = 22.dp, tablet = 28.dp)
    val star = adaptive(phone = 40.dp, tablet = 50.dp)
    Box(
        modifier
            .padding(horizontal = 4.dp)
            .height(star)
            .semantics { contentDescription = "$done exercices réussis sur $total" },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Canvas(Modifier.padding(end = star * 0.4f).fillMaxWidth().height(thick).card(shape = PillShape)) {
            val inset = size.height * 0.2f
            val tall = size.height - 2 * inset
            val path = size.width - star.toPx() * 0.6f - inset
            for (index in done until total) drawCircle(c.outline, tall * 0.2f, Offset(inset + path * (index + 0.5f) / total, size.height / 2f))
            if (reached.value > 0f) {
                val filled = Size(maxOf(tall, path * reached.value), tall)
                drawRoundRect(Brush.verticalGradient(listOf(c.green.lit(0.3f), c.green)), Offset(inset, inset), filled, CornerRadius(tall / 2f))
            }
        }
        Icon(
            Icons.Rounded.Star,
            contentDescription = null,
            tint = if (done >= total) c.text else c.gold.lit(0.3f),
            modifier = Modifier.size(star).card(if (done >= total) c.gold else Color.White, shape = CircleShape).padding(star * 0.14f),
        )
    }
}

/** Mise en page propre à chaque type d'exercice. */
@Composable
private fun ExerciseBody(
    ex: Exercise,
    state: StepUiState,
    session: ExerciseSessionState,
    actions: ExerciseActions,
    modifier: Modifier = Modifier,
) {
    val solved = session.feedback == FeedbackKind.CORRECT
    val style = state.letterStyle

    @Composable
    fun PictureChoices(choiceWordIds: List<String>, correctId: String) = PictureChoiceLayout(
        choiceWordIds = choiceWordIds,
        correctId = correctId,
        session = session,
        onLeoClick = actions.onRepeat,
        onChoice = actions.onChoiceSelected,
        modifier = modifier,
    )

    when (ex) {
        is Exercise.LetterListenChoose -> TextChoiceLayout(
            choices = ex.choices.map(::letterChoice),
            correctId = ex.graphemeId,
            session = session,
            style = style,
            cardHeight = adaptive(phone = 150.dp, tablet = 230.dp),
            onLeoClick = actions.onRepeat,
            onChoice = actions.onChoiceSelected,
            modifier = modifier,
        )
        is Exercise.SyllableListenChoose -> TextChoiceLayout(
            choices = ex.choices.map(::syllableChoice),
            correctId = ex.target.id,
            session = session,
            style = style,
            cardHeight = adaptive(phone = 150.dp, tablet = 230.dp),
            onLeoClick = actions.onRepeat,
            onChoice = actions.onChoiceSelected,
            modifier = modifier,
        )
        is Exercise.LetterPictureMatch -> PictureChoices(ex.choiceWordIds, ex.correctWordId)
        is Exercise.WordOddOneOut -> PictureChoices(ex.choiceWordIds, ex.oddWordId)
        is Exercise.LetterTrace -> TraceLayout(
            sign = ex.graphemeId,
            name = "la lettre ${Progression.graphemeById[ex.graphemeId]?.display ?: ex.graphemeId}",
            cursive = ex.cursive,
            completed = solved,
            style = style,
            onLeoClick = actions.onRepeat,
            onLetterCompleted = actions.onInteractiveCompleted,
            modifier = modifier,
        )
        is Exercise.DigitTrace -> TraceLayout(
            sign = ex.digit.toString(),
            name = "le chiffre ${ex.digit}",
            completed = solved,
            style = style,
            onLeoClick = actions.onRepeat,
            onLetterCompleted = actions.onInteractiveCompleted,
            modifier = modifier,
        )
        is Exercise.LineTrace -> TraceLayout(
            sign = ex.line.sign,
            name = ex.line.spoken,
            completed = solved,
            style = style,
            onLeoClick = actions.onRepeat,
            onLetterCompleted = actions.onInteractiveCompleted,
            modifier = modifier,
            display = null,
            scenery = ex.line,
        )
        is Exercise.WriteSign -> WriteLayout(ex, state.slate, solved, actions.onRepeat, actions.onWriting, actions.onWritten, actions.onAskToRead, modifier)
        is Exercise.SyllableSlideBlend -> SlideBlendLayout(
            ex = ex,
            blended = solved,
            style = style,
            onLeoClick = actions.onRepeat,
            onPlayPiece = actions.onPlaySyllablePiece,
            onBlended = actions.onInteractiveCompleted,
            modifier = modifier,
        )
        is Exercise.SyllableBuild -> BuildLayout(
            word = null,
            expected = ex.expectedTiles.orEmpty(),
            pool = ex.tilePool,
            session = session,
            style = style,
            onListen = { actions.onPlaySyllable(ex.target) },
            onTileTap = actions.onTileTapped,
            onRemoveSlot = actions.onRemoveSlot,
            onPlayWordSyllable = actions.onPlayWordSyllable,
            modifier = modifier,
        )
        is Exercise.WordBuildSyllables -> BuildLayout(
            word = WordCatalog.byId[ex.wordId],
            expected = ex.expectedTiles.orEmpty(),
            pool = ex.tilePool,
            session = session,
            style = style,
            onListen = { actions.onPlayWordHint(ex.wordId) },
            onTileTap = actions.onTileTapped,
            onRemoveSlot = actions.onRemoveSlot,
            onPlayWordSyllable = actions.onPlayWordSyllable,
            modifier = modifier,
        )
        is Exercise.WordMatchPicture -> WordMatchLayout(
            ex = ex,
            session = session,
            style = style,
            actions = actions,
            modifier = modifier,
        )
        is Exercise.WordListenChoose -> WrittenWordLayout(
            ex = ex,
            session = session,
            style = style,
            onListen = { actions.onPlayWordHint(ex.wordId) },
            onChoice = actions.onChoiceSelected,
            modifier = modifier.arrives(),
        )
        is Exercise.SyllableDrum -> DrumLayout(
            ex = ex,
            session = session,
            onListen = { actions.onPlayWordHint(ex.wordId) },
            onBeat = actions.onNextTap,
            modifier = modifier.arrives(),
        )
        is Exercise.SyllableCount -> SyllableCountLayout(
            ex = ex,
            session = session,
            onListen = { actions.onPlayWordHint(ex.wordId) },
            onChoice = actions.onChoiceSelected,
            modifier = modifier.arrives(),
        )
        is Exercise.RobotWord -> PictureChoices(ex.choiceWordIds, ex.wordId)
        is Exercise.PickCard -> PickCardLayout(ex, session, actions.onRepeat, actions.onChoiceSelected, modifier, actions.onPlayNoise)
        is Exercise.Look -> LookLayout(ex, actions.onRepeat, actions.onPlayAnswer, modifier, actions.onPlayNoise)
        is Exercise.Arrange -> ArrangeLayout(ex, session, actions.onRepeat, actions.onPiecePlaced, actions.onPieceTaken, modifier)
        is Exercise.TouchLeo -> TouchLeoLayout(ex, session, actions.onChoiceSelected, modifier)
        is Exercise.Album -> AlbumLayout(ex, session.page, actions.onRepeat, modifier)
        is Exercise.Recite -> ReciteLayout(ex, session, actions.onRepeat, actions.onNextTap, modifier)
    }
}

/** Plus le son s'écrit long, plus il est petit : il tient toujours dans sa carte. */
private fun letterChoice(graphemeId: String): TextChoice {
    val text = Progression.graphemeById[graphemeId]?.display ?: Progression.displayToken(graphemeId)
    val fontSize = when (text.length) {
        0, 1 -> 64
        2 -> 48
        3 -> 40
        else -> 32
    }
    return TextChoice(graphemeId, text, description = "Son $text", fontSize = fontSize)
}

private fun syllableChoice(syllable: SyllableOption): TextChoice {
    val fontSize = when (syllable.written.length) {
        0, 1, 2 -> 48
        3 -> 38
        else -> 32
    }
    return TextChoice(syllable.id, syllable.written, description = "Syllabe ${syllable.spoken}", fontSize = fontSize)
}

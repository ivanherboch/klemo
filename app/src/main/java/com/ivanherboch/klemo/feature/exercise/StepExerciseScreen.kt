package com.ivanherboch.klemo.feature.exercise

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.ConfettiBurst
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.HeroPlayButton
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LetterTracingCanvas
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SunnyMeadowBackdrop
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.formatForStyle
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey
import com.ivanherboch.klemo.ui.onAnyTouch
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import com.ivanherboch.klemo.ui.rememberIdle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Hésitation devant un exercice à geste avant que la main ne montre le mouvement. */
private const val GESTURE_HINT_MS = 2_500L

/** Un petit glissement de tuile (doigt qui tremble) compte comme un appui. */
private val TILE_TAP_SLACK = 56.dp

/**
 * Écran d'exercice unifié pour les 6 étapes (zéro texte d'interface, zéro défilement).
 * Monde ensoleillé de Léo, cartes-jouets 3D, doigt de lecture et mise en page tablette/paysage dédiée.
 * Un appui sur « retour » en pleine séance demande d'abord confirmation, en images et à voix haute.
 */
@Composable
fun StepExerciseScreen(
    state: StepUiState,
    session: ExerciseSessionState,
    onExit: () -> Unit,
    onRepeat: () -> Unit,
    onPlaySound: (String) -> Unit,
    onPlaySyllable: (SyllableOption) -> Unit,
    onPlayWordHint: (String) -> Unit,
    onChoiceSelected: (String) -> Unit,
    onTileTapped: (String) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onInteractiveCompleted: () -> Unit,
    onNextExercise: () -> Unit,
    onReplaySession: () -> Unit,
    onPlayWordSyllable: (String, String) -> Unit = { _, _ -> },
    onChildActivity: () -> Unit = {},
    onAskLeave: () -> Unit = {},
    onStay: () -> Unit = {},
    onEncourageReading: () -> Unit = {},
) {
    var askingLeave by remember { mutableStateOf(false) }
    val requestExit: () -> Unit = {
        val started = session.progressCount > 0 || session.attemptsOnCurrent > 0
        if (session.finished || !started) {
            onExit()
        } else {
            askingLeave = true
            onAskLeave()
        }
    }
    val stay: () -> Unit = {
        askingLeave = false
        onStay()
    }
    BackHandler { if (askingLeave) stay() else requestExit() }
    val compact = LocalCompactHeight.current
    val tablet = LocalIsTablet.current
    val fb = LocalFeedback.current
    val animEnabled = rememberAnimationsEnabled()

    // Vibration douce lors d'une erreur ou d'une réussite
    LaunchedEffect(session.index, session.attemptsOnCurrent, session.feedback) {
        when (session.feedback) {
            FeedbackKind.TRY_AGAIN, FeedbackKind.FEWER_CHOICES -> fb?.error()
            FeedbackKind.CORRECT -> fb?.success()
            else -> Unit
        }
    }

    // Secousse horizontale discrète en cas de tentative incorrecte (respecte « Supprimer les animations »)
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(session.index, session.attemptsOnCurrent) {
        if (animEnabled && (session.feedback == FeedbackKind.TRY_AGAIN || session.feedback == FeedbackKind.FEWER_CHOICES)) {
            for (target in listOf(-12f, 12f, -8f, 8f, 0f)) {
                shakeX.animateTo(target, tween(45))
            }
        } else {
            shakeX.snapTo(0f)
        }
    }

    // Chaque nouvel exercice arrive par la droite : l'enfant voit que la question a changé.
    val enter = remember(session.index) { Animatable(if (animEnabled) 0f else 1f) }
    LaunchedEffect(session.index) { enter.animateTo(1f, tween(280)) }

    Box(Modifier.fillMaxSize().onAnyTouch(onChildActivity)) {
        SunnyMeadowBackdrop(Modifier.fillMaxSize())

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = if (tablet) 24.dp else 14.dp, vertical = if (compact) 6.dp else if (tablet) 14.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else if (tablet) 14.dp else 10.dp),
        ) {
            // Barre haute fixe : retour discret · barre de segments · Réécouter
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (tablet) 18.dp else 10.dp),
            ) {
                ChildBackButton(
                    onClick = requestExit,
                    contentDescription = "Retour",
                )
                ProgressSegments(
                    done = if (session.finished) session.totalPlanned else session.progressCount,
                    total = session.totalPlanned.coerceAtLeast(1),
                    modifier = Modifier.weight(1f),
                )
                ChildRepeatButton(
                    mediaVolumeZero = state.mediaVolumeZero,
                    onRepeat = onRepeat,
                )
            }

            if (session.finished) {
                CelebrationContent(
                    state = state,
                    session = session,
                    onHome = onExit,
                    onReplay = onReplaySession,
                    onPlaySound = onPlaySound,
                    modifier = Modifier.weight(1f).widthIn(max = 1120.dp).fillMaxWidth(),
                )
            } else {
                val ex = session.current ?: return@Column
                Box(
                    Modifier
                        .weight(1f)
                        .widthIn(max = 1120.dp)
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationX = shakeX.value + (1f - enter.value) * 48.dp.toPx()
                            alpha = enter.value
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    ExerciseBody(
                        ex = ex,
                        state = state,
                        session = session,
                        onRepeat = onRepeat,
                        onPlaySound = onPlaySound,
                        onPlaySyllable = onPlaySyllable,
                        onPlayWordHint = onPlayWordHint,
                        onPlayWordSyllable = onPlayWordSyllable,
                        onChoiceSelected = onChoiceSelected,
                        onTileTapped = onTileTapped,
                        onRemoveSlot = onRemoveSlot,
                        onInteractiveCompleted = onInteractiveCompleted,
                        onEncourageReading = onEncourageReading,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Bouton « Suivant » uniquement quand la réponse est révélée après 3 essais
                // (la séance continue de toute façon toute seule une fois la voix terminée).
                if (session.revealCorrect && session.feedback == FeedbackKind.SHOW_ANSWER) {
                    KlemoPillButton(
                        label = "",
                        colors = KlemoGreen,
                        onClick = onNextExercise,
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                        height = if (tablet) 82.dp else 72.dp,
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        iconSize = 42.dp,
                        contentDescription = "Exercice suivant",
                    )
                }
            }
        }

        ConfettiBurst(
            burstKey = when {
                session.finished -> "finished"
                session.feedback == FeedbackKind.CORRECT -> session.index
                else -> null
            },
            modifier = Modifier.fillMaxSize(),
            pieces = if (session.finished) 60 else 26,
        )

        if (askingLeave) {
            LeaveSessionOverlay(
                speaking = state.speaking,
                onStay = stay,
                onLeave = onExit,
                onRepeat = onAskLeave,
            )
        }
    }
}

/**
 * « Tu veux arrêter ? » sans un mot écrit : Léo le demande à voix haute, grand bouton vert pour continuer,
 * maison bleue pour sortir. Un doigt posé par mégarde sur « retour » ne fait plus perdre la séance.
 */
@Composable
private fun LeaveSessionOverlay(
    speaking: Boolean,
    onStay: () -> Unit,
    onLeave: () -> Unit,
    onRepeat: () -> Unit,
) {
    val c = LocalKlemo.current
    val compact = LocalCompactHeight.current
    val tablet = LocalIsTablet.current
    val shape = RoundedCornerShape(KlemoRadius.Card)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x991F3B57))
            // Le voile absorbe les appuis à côté des boutons.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(20.dp)
                .widthIn(max = if (tablet) 560.dp else 420.dp)
                .shadow(12.dp, shape)
                .clip(shape)
                .background(Color.White)
                .border(4.dp, c.outline, shape)
                .padding(if (compact) 14.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 20.dp),
        ) {
            LeoMascot(
                mood = if (speaking) LeoMood.SPEAKING else LeoMood.IDLE,
                size = if (compact) 96.dp else if (tablet) 176.dp else 136.dp,
                onClick = onRepeat,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KlemoPillButton(
                    label = "",
                    colors = KlemoBlue,
                    onClick = onLeave,
                    modifier = Modifier.weight(0.7f),
                    height = if (compact) 64.dp else 76.dp,
                    icon = Icons.Rounded.Home,
                    iconSize = 40.dp,
                    contentDescription = "Arrêter et revenir au grand menu",
                )
                HeroPlayButton(
                    height = if (compact) 76.dp else 96.dp,
                    onClick = onStay,
                    modifier = Modifier.weight(1.3f),
                    contentDescription = "Continuer à jouer",
                    inviting = true,
                )
            }
        }
    }
}

/** Chemin de la séance : les étapes se remplissent en vert jusqu'à l'étoile, qui s'allume à la fin. */
@Composable
private fun ProgressSegments(done: Int, total: Int, modifier: Modifier = Modifier) {
    val tablet = LocalIsTablet.current
    val arrived = done >= total
    Row(
        modifier
            .padding(horizontal = 4.dp)
            .semantics { contentDescription = "$done exercices réussis sur $total" },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { idx ->
            val filled = idx < done
            Box(
                Modifier
                    .weight(1f)
                    .height(if (tablet) 16.dp else 14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (filled) Color(0xFF237A36) else Color.White)
                    .border(1.5.dp, if (filled) Color(0xFF237A36) else Color(0xFF9CC9F0), RoundedCornerShape(50)),
            )
        }
        Icon(
            Icons.Rounded.Star,
            contentDescription = null,
            tint = if (arrived) Color(0xFFF59E0B) else Color(0xFF9CC9F0),
            modifier = Modifier.size(if (tablet) 38.dp else 30.dp),
        )
    }
}

@Composable
private fun ExerciseBody(
    ex: Exercise,
    state: StepUiState,
    session: ExerciseSessionState,
    onRepeat: () -> Unit,
    onPlaySound: (String) -> Unit,
    onPlaySyllable: (SyllableOption) -> Unit,
    onPlayWordHint: (String) -> Unit,
    onPlayWordSyllable: (String, String) -> Unit,
    onChoiceSelected: (String) -> Unit,
    onTileTapped: (String) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onInteractiveCompleted: () -> Unit,
    onEncourageReading: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mood = when (session.feedback) {
        FeedbackKind.CORRECT -> LeoMood.CELEBRATING
        FeedbackKind.TRY_AGAIN, FeedbackKind.FEWER_CHOICES -> LeoMood.IDLE
        else -> if (state.speaking) LeoMood.SPEAKING else LeoMood.IDLE
    }
    val style = state.letterStyle

    when (ex) {
        is Exercise.LetterListenChoose -> LetterChoiceLayout(
            mood = mood,
            choices = ex.choices,
            correctId = ex.graphemeId,
            session = session,
            style = style,
            onLeoClick = onRepeat,
            onChoice = onChoiceSelected,
            modifier = modifier,
        )
        is Exercise.LetterPictureMatch -> PictureChoiceLayout(
            mood = mood,
            choiceWordIds = ex.choiceWordIds,
            correctId = ex.correctWordId,
            session = session,
            highlightedWordId = state.highlightedWordId,
            onLeoClick = onRepeat,
            onChoice = onChoiceSelected,
            revealLabels = session.feedback == FeedbackKind.CORRECT || session.revealCorrect,
            modifier = modifier,
        )
        is Exercise.LetterTrace -> TraceLayout(
            ex = ex,
            mood = mood,
            completed = session.feedback == FeedbackKind.CORRECT,
            style = style,
            onLeoClick = onRepeat,
            onStrokeCompleted = { onPlaySound(ex.graphemeId) },
            onLetterCompleted = onInteractiveCompleted,
            modifier = modifier,
        )
        is Exercise.SyllableSlideBlend -> SlideBlendLayout(
            ex = ex,
            mood = mood,
            blended = session.feedback == FeedbackKind.CORRECT,
            style = style,
            onLeoClick = onRepeat,
            onPlaySound = onPlaySound,
            onBlended = onInteractiveCompleted,
            modifier = modifier,
        )
        is Exercise.SyllableListenChoose -> SyllableChoiceLayout(
            mood = mood,
            choices = ex.choices,
            correctId = ex.target.id,
            session = session,
            style = style,
            onLeoClick = onRepeat,
            onChoice = onChoiceSelected,
            modifier = modifier,
        )
        is Exercise.SyllableBuild -> BuildLayout(
            mood = mood,
            pictureWordId = null,
            expected = SessionEngine.expectedTiles(ex).orEmpty(),
            pool = ex.tilePool,
            session = session,
            style = style,
            isSyllableWord = false,
            onLeoClick = { onPlaySyllable(ex.target) },
            onTileTap = onTileTapped,
            onRemoveSlot = onRemoveSlot,
            onPlayWordSyllable = onPlayWordSyllable,
            modifier = modifier,
        )
        is Exercise.WordBuildSyllables -> BuildLayout(
            mood = mood,
            pictureWordId = ex.wordId,
            expected = SessionEngine.expectedTiles(ex).orEmpty(),
            pool = ex.tilePool,
            session = session,
            style = style,
            isSyllableWord = true,
            onLeoClick = { onPlayWordHint(ex.wordId) },
            onTileTap = onTileTapped,
            onRemoveSlot = onRemoveSlot,
            onPlayWordSyllable = onPlayWordSyllable,
            modifier = modifier,
        )
        is Exercise.WordMatchPicture -> WordMatchPictureLayout(
            mood = mood,
            ex = ex,
            session = session,
            style = style,
            highlightedWordId = state.highlightedWordId,
            onLeoClick = onRepeat,
            onChoice = onChoiceSelected,
            onPlayWordHint = { onPlayWordHint(ex.wordId) },
            onPlayWordSyllable = onPlayWordSyllable,
            onEncourageReading = onEncourageReading,
            modifier = modifier,
        )
        is Exercise.WordOddOneOut -> PictureChoiceLayout(
            mood = mood,
            choiceWordIds = ex.choiceWordIds,
            correctId = ex.oddWordId,
            session = session,
            highlightedWordId = state.highlightedWordId,
            onLeoClick = onRepeat,
            onChoice = onChoiceSelected,
            revealLabels = session.feedback == FeedbackKind.CORRECT || session.revealCorrect,
            modifier = modifier,
        )
    }
}

@Composable
private fun LetterChoiceLayout(
    mood: LeoMood,
    choices: List<String>,
    correctId: String,
    session: ExerciseSessionState,
    style: LetterStyle,
    onLeoClick: () -> Unit,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val twoPane = LocalIsTwoPane.current
    val tablet = LocalIsTablet.current
    val gap = if (tablet) 20.dp else 12.dp
    val content: @Composable (Modifier) -> Unit = { m ->
        Row(m, horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            choices.forEach { gid ->
                val eliminated = gid in session.eliminatedIds
                val isCorrect = gid == correctId
                val highlighted = isCorrect && (session.feedback == FeedbackKind.CORRECT || session.revealCorrect)
                val rawDisp = Progression.graphemeById[gid]?.display ?: Progression.displayToken(gid)
                val baseFont = when {
                    rawDisp.length >= 4 -> 32
                    rawDisp.length == 3 -> 38
                    rawDisp.length == 2 -> 44
                    else -> 54
                }
                ChoiceTextCard(
                    text = formatForStyle(rawDisp, style),
                    style = style,
                    highlighted = highlighted,
                    triedWrong = gid in session.triedWrongIds && !isCorrect,
                    eliminated = eliminated,
                    contentDescription = "Son $rawDisp",
                    onClick = { onChoice(gid) },
                    modifier = Modifier.weight(1f).height(if (tablet) 200.dp else if (twoPane) 150.dp else 136.dp),
                    fontSize = if (tablet) baseFont + 14 else baseFont,
                )
            }
        }
    }
    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (tablet) 28.dp else 20.dp)) {
            LeoMascot(mood = mood, size = if (tablet) 172.dp else 132.dp, onClick = onLeoClick)
            content(Modifier.weight(1f))
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            LeoMascot(mood = mood, size = if (tablet) 172.dp else 128.dp, onClick = onLeoClick)
            content(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SyllableChoiceLayout(
    mood: LeoMood,
    choices: List<SyllableOption>,
    correctId: String,
    session: ExerciseSessionState,
    style: LetterStyle,
    onLeoClick: () -> Unit,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val twoPane = LocalIsTwoPane.current
    val tablet = LocalIsTablet.current
    val gap = if (tablet) 20.dp else 12.dp
    val content: @Composable (Modifier) -> Unit = { m ->
        Row(m, horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            choices.forEach { syl ->
                val eliminated = syl.id in session.eliminatedIds
                val isCorrect = syl.id == correctId
                val highlighted = isCorrect && (session.feedback == FeedbackKind.CORRECT || session.revealCorrect)
                val baseFont = when {
                    syl.written.length >= 4 -> 32
                    syl.written.length == 3 -> 38
                    else -> 48
                }
                ChoiceTextCard(
                    text = formatForStyle(syl.written, style),
                    style = style,
                    highlighted = highlighted,
                    triedWrong = syl.id in session.triedWrongIds && !isCorrect,
                    eliminated = eliminated,
                    contentDescription = "Syllabe ${syl.spoken}",
                    onClick = { onChoice(syl.id) },
                    modifier = Modifier.weight(1f).height(if (tablet) 200.dp else if (twoPane) 144.dp else 128.dp),
                    fontSize = if (tablet) baseFont + 14 else baseFont,
                )
            }
        }
    }
    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (tablet) 28.dp else 20.dp)) {
            LeoMascot(mood = mood, size = if (tablet) 172.dp else 132.dp, onClick = onLeoClick)
            content(Modifier.weight(1f))
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            LeoMascot(mood = mood, size = if (tablet) 172.dp else 128.dp, onClick = onLeoClick)
            content(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ChoiceTextCard(
    text: String,
    style: LetterStyle,
    highlighted: Boolean,
    triedWrong: Boolean,
    eliminated: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: Int = 48,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val animEnabled = rememberAnimationsEnabled()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val targetAlpha = when {
        eliminated -> 0f
        triedWrong && !highlighted -> 0.45f
        else -> 1f
    }
    val alpha by animateFloatAsState(targetAlpha, label = "choiceAlpha")
    val shape = RoundedCornerShape(KlemoRadius.Card)
    val depth = if (eliminated || triedWrong) 0.dp else 5.dp
    val targetSink = if (pressed && !eliminated) depth else 0.dp
    val sink by animateDpAsState(targetSink, spring(stiffness = Spring.StiffnessHigh), label = "choiceSink")
    val effectiveSink = if (animEnabled) sink else targetSink
    val borderColor = when {
        highlighted -> c.green
        triedWrong -> c.outline.copy(alpha = 0.55f)
        else -> c.outline
    }
    val edgeColor = when {
        highlighted -> Color(0xFF15803D)
        else -> Color(0xFF8FBCE6)
    }
    Box(modifier.alpha(alpha)) {
        if (depth > 0.dp) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = depth)
                    .shadow(if (pressed) 1.dp else 4.dp, shape)
                    .clip(shape)
                    .background(edgeColor),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = depth)
                .offset(y = effectiveSink)
                .clip(shape)
                .background(if (highlighted) Color(0xFFDCFCE7) else Color.White)
                .border(if (highlighted) 5.dp else 3.5.dp, borderColor, shape)
                .clickable(
                    interactionSource = source,
                    indication = ripple(color = c.blue),
                    enabled = !eliminated,
                    role = Role.Button,
                ) {
                    fb?.key()
                    onClick()
                }
                .semantics { this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                fontFamily = fontForStyle(style),
                fontSize = fontSize.sp,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) Color(0xFF14532D) else c.text,
            )
            if (highlighted) {
                CheckBadge(Modifier.align(Alignment.TopEnd).padding(8.dp))
            }
        }
    }
}

@Composable
private fun PictureChoiceLayout(
    mood: LeoMood,
    choiceWordIds: List<String>,
    correctId: String,
    session: ExerciseSessionState,
    highlightedWordId: String?,
    onLeoClick: () -> Unit,
    onChoice: (String) -> Unit,
    revealLabels: Boolean,
    modifier: Modifier = Modifier,
) {
    val twoPane = LocalIsTwoPane.current
    val tablet = LocalIsTablet.current
    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (tablet) 24.dp else 16.dp)) {
            LeoMascot(mood = mood, size = if (tablet) 160.dp else 120.dp, onClick = onLeoClick)
            PhotoChoicesGrid(
                choiceWordIds = choiceWordIds,
                correctId = correctId,
                session = session,
                highlightedWordId = highlightedWordId,
                revealLabels = revealLabels,
                twoPane = true,
                onChoice = onChoice,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (tablet) 20.dp else 14.dp)) {
            LeoMascot(mood = mood, size = if (tablet) 152.dp else 104.dp, onClick = onLeoClick)
            PhotoChoicesGrid(
                choiceWordIds = choiceWordIds,
                correctId = correctId,
                session = session,
                highlightedWordId = highlightedWordId,
                revealLabels = revealLabels,
                twoPane = false,
                onChoice = onChoice,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

/**
 * Grille réactive des choix photo sans jamais rogner ni déborder :
 * - 4 images : 2×2.
 * - 3 images en portrait : pyramide 2 + 1 dimensionnée selon min(largeur, hauteur).
 * - 3 images en paysage/tablette : 1 ligne de 3 grandes cartes carrées bornées par la hauteur disponible.
 */
@Composable
private fun PhotoChoicesGrid(
    choiceWordIds: List<String>,
    correctId: String,
    session: ExerciseSessionState,
    highlightedWordId: String?,
    revealLabels: Boolean,
    twoPane: Boolean,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tablet = LocalIsTablet.current
    val gap = if (tablet) 18.dp else 12.dp
    val solvedOrReveal = session.feedback == FeedbackKind.CORRECT || session.revealCorrect
    when {
        choiceWordIds.size == 4 -> {
            Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (wid in choiceWordIds.take(2)) {
                        PhotoChoiceCard(
                            wordId = wid,
                            highlighted = wid == correctId && solvedOrReveal,
                            spokenHighlight = wid == highlightedWordId,
                            triedWrong = wid in session.triedWrongIds && wid != correctId,
                            eliminated = wid in session.eliminatedIds,
                            revealLabel = revealLabels,
                            onClick = { onChoice(wid) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (wid in choiceWordIds.drop(2)) {
                        PhotoChoiceCard(
                            wordId = wid,
                            highlighted = wid == correctId && solvedOrReveal,
                            spokenHighlight = wid == highlightedWordId,
                            triedWrong = wid in session.triedWrongIds && wid != correctId,
                            eliminated = wid in session.eliminatedIds,
                            revealLabel = revealLabels,
                            onClick = { onChoice(wid) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
        choiceWordIds.size == 3 && !twoPane -> {
            BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
                val byW = (maxWidth - gap) / 2f
                val byH = if (maxHeight.value.isFinite()) (maxHeight - gap) / 2f else byW
                val cardSize = minOf(byW, byH).coerceAtLeast(96.dp)
                Column(
                    verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (wid in choiceWordIds.take(2)) {
                            PhotoChoiceCard(
                                wordId = wid,
                                highlighted = wid == correctId && solvedOrReveal,
                                spokenHighlight = wid == highlightedWordId,
                                triedWrong = wid in session.triedWrongIds && wid != correctId,
                                eliminated = wid in session.eliminatedIds,
                                revealLabel = revealLabels,
                                onClick = { onChoice(wid) },
                                modifier = Modifier.size(cardSize),
                            )
                        }
                    }
                    val third = choiceWordIds[2]
                    PhotoChoiceCard(
                        wordId = third,
                        highlighted = third == correctId && solvedOrReveal,
                        spokenHighlight = third == highlightedWordId,
                        triedWrong = third in session.triedWrongIds && third != correctId,
                        eliminated = third in session.eliminatedIds,
                        revealLabel = revealLabels,
                        onClick = { onChoice(third) },
                        modifier = Modifier.size(cardSize),
                    )
                }
            }
        }
        else -> {
            BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
                val count = choiceWordIds.size.coerceAtLeast(1)
                val byW = (maxWidth - gap * (count - 1)) / count.toFloat()
                val byH = if (maxHeight.value.isFinite()) maxHeight else byW
                val cardSize = minOf(byW, byH).coerceAtLeast(100.dp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    choiceWordIds.forEach { wid ->
                        PhotoChoiceCard(
                            wordId = wid,
                            highlighted = wid == correctId && solvedOrReveal,
                            spokenHighlight = wid == highlightedWordId,
                            triedWrong = wid in session.triedWrongIds && wid != correctId,
                            eliminated = wid in session.eliminatedIds,
                            revealLabel = revealLabels,
                            onClick = { onChoice(wid) },
                            modifier = Modifier.size(cardSize),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoChoiceCard(
    wordId: String,
    highlighted: Boolean,
    spokenHighlight: Boolean,
    triedWrong: Boolean,
    eliminated: Boolean,
    revealLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val animEnabled = rememberAnimationsEnabled()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val targetAlpha = when {
        eliminated -> 0f
        triedWrong && !highlighted -> 0.45f
        else -> 1f
    }
    val alpha by animateFloatAsState(targetAlpha, label = "photoAlpha")
    val targetScale = if (animEnabled && spokenHighlight && !eliminated && !highlighted) 1.04f else 1f
    val scale by animateFloatAsState(targetScale, label = "photoScale")
    val word = WordCatalog.byId[wordId]
    val picRes = word?.let { PICTURE_RES[it.pictureKey] }
    val shape = RoundedCornerShape(KlemoRadius.Card)
    val depth = if (eliminated || triedWrong) 0.dp else 5.dp
    val targetSink = if (pressed && !eliminated) depth else 0.dp
    val sink by animateDpAsState(targetSink, spring(stiffness = Spring.StiffnessHigh), label = "photoSink")
    val effectiveSink = if (animEnabled) sink else targetSink

    val borderColor = when {
        highlighted -> c.green
        spokenHighlight && !eliminated -> c.select
        triedWrong -> c.outline.copy(alpha = 0.55f)
        else -> c.outline
    }
    val edgeColor = when {
        highlighted -> Color(0xFF15803D)
        spokenHighlight && !eliminated -> Color(0xFFC2410C)
        else -> Color(0xFF8FBCE6)
    }
    val borderWidth = if (highlighted || (spokenHighlight && !eliminated)) 5.dp else 3.5.dp

    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(alpha),
    ) {
        if (depth > 0.dp) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = depth)
                    .shadow(if (pressed) 1.dp else 4.dp, shape)
                    .clip(shape)
                    .background(edgeColor),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = depth)
                .offset(y = effectiveSink)
                .clip(shape)
                .background(Color.White)
                .border(borderWidth, borderColor, shape)
                .clickable(
                    interactionSource = source,
                    indication = ripple(color = c.blue),
                    enabled = !eliminated,
                    role = Role.Button,
                ) {
                    fb?.key()
                    onClick()
                }
                .semantics {
                    contentDescription = if (revealLabel && word != null) word.spokenWithArticle else "Image à choisir"
                }
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (picRes != null) {
                Image(
                    painterResource(picRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(0.92f),
                )
            }
            if (highlighted) {
                CheckBadge(Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

@Composable
private fun TraceLayout(
    ex: Exercise.LetterTrace,
    mood: LeoMood,
    completed: Boolean,
    style: LetterStyle,
    onLeoClick: () -> Unit,
    onStrokeCompleted: () -> Unit,
    onLetterCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val twoPane = LocalIsTwoPane.current
    val tablet = LocalIsTablet.current
    val def = Progression.graphemeById[ex.graphemeId]
    val display = def?.display ?: ex.graphemeId

    val canvasBox: @Composable (Modifier) -> Unit = { m ->
        Box(m, contentAlignment = Alignment.Center) {
            LetterTracingCanvas(
                graphemeId = ex.graphemeId,
                display = display,
                letterStyle = style,
                completed = completed,
                onStrokeCompleted = onStrokeCompleted,
                onLetterCompleted = onLetterCompleted,
                modifier = Modifier
                    .widthIn(max = if (tablet) 620.dp else 460.dp)
                    .aspectRatio(1f, matchHeightConstraintsFirst = twoPane),
            )
        }
    }

    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (tablet) 28.dp else 20.dp)) {
            LeoMascot(mood = mood, size = if (tablet) 172.dp else 128.dp, onClick = onLeoClick)
            canvasBox(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (tablet) 20.dp else 14.dp)) {
            LeoMascot(mood = mood, size = if (tablet) 152.dp else 96.dp, onClick = onLeoClick)
            canvasBox(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun SlideBlendLayout(
    ex: Exercise.SyllableSlideBlend,
    mood: LeoMood,
    blended: Boolean,
    style: LetterStyle,
    onLeoClick: () -> Unit,
    onPlaySound: (String) -> Unit,
    onBlended: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val animEnabled = rememberAnimationsEnabled()
    val twoPane = LocalIsTwoPane.current
    val tablet = LocalIsTablet.current
    val syl = ex.syllable
    var dragPx by remember(ex.id) { mutableFloatStateOf(0f) }
    var triggered by remember(ex.id) { mutableStateOf(blended) }
    var autoSliding by remember(ex.id) { mutableStateOf(false) }
    var dragging by remember(ex.id) { mutableStateOf(false) }
    var slideStart by remember(ex.id) { mutableFloatStateOf(0f) }
    val showHand = rememberIdle(ex.id to dragging, GESTURE_HINT_MS, enabled = !triggered && !autoSliding && !dragging)
    val slideFraction = remember(ex.id) { Animatable(0f) }
    val density = LocalDensity.current

    fun triggerBlend() {
        if (!triggered) {
            triggered = true
            fb?.success()
            onBlended()
        }
    }

    fun startAutoSlide() {
        if (!triggered && !autoSliding) {
            autoSliding = true
        }
    }

    LaunchedEffect(ex.id, autoSliding) {
        if (autoSliding && !triggered) {
            // Un glissement commencé se termine tout seul, depuis l'endroit où le doigt a lâché.
            slideFraction.snapTo(slideStart)
            if (slideStart == 0f) onPlaySound(syl.consonantId)
            slideFraction.animateTo(1f, tween(if (animEnabled) 560 else 0))
            triggerBlend()
        }
    }

    val trackCard: @Composable (Modifier) -> Unit = { m ->
        val cardShape = RoundedCornerShape(KlemoRadius.Card)
        Box(
            m
                .shadow(5.dp, cardShape)
                .clip(cardShape)
                .background(if (blended) Color(0xFFDCFCE7) else Color.White)
                .border(4.dp, if (blended) c.green else c.outline, cardShape)
                .then(
                    if (blended) Modifier.clickable(role = Role.Button) { onLeoClick() }
                    else Modifier,
                )
                .padding(if (tablet) 28.dp else 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (blended) {
                val consDisp = Progression.displayToken(syl.consonantId)
                val vowDisp = Progression.displayToken(syl.vowelId)
                val doneSize = when {
                    tablet && syl.written.length >= 4 -> 76.sp
                    tablet -> 96.sp
                    syl.written.length >= 4 -> 64.sp
                    else -> 80.sp
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            formatForStyle(consDisp, style),
                            fontFamily = fontForStyle(style),
                            fontSize = doneSize,
                            fontWeight = FontWeight.Bold,
                            color = c.text,
                        )
                        Text(
                            formatForStyle(vowDisp, style),
                            fontFamily = fontForStyle(style),
                            fontSize = doneSize,
                            fontWeight = FontWeight.Bold,
                            color = c.blue,
                        )
                    }
                    Canvas(Modifier.width(if (tablet) 190.dp else 150.dp).height(18.dp)) {
                        val stroke = 5.dp.toPx()
                        val path = Path().apply {
                            moveTo(stroke, stroke)
                            quadraticTo(size.width / 2f, size.height * 1.4f, size.width - stroke, stroke)
                        }
                        drawPath(path, Color(0xFF237A36), style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    CheckBadge()
                }
            } else {
                val tileHeight = if (tablet) 118.dp else 96.dp
                BoxWithConstraints(Modifier.fillMaxWidth().height(if (tablet) 144.dp else 120.dp), contentAlignment = Alignment.CenterStart) {
                    val consDisp = Progression.displayToken(syl.consonantId)
                    val vowDisp = Progression.displayToken(syl.vowelId)
                    val consFontSize = when {
                        consDisp.length >= 3 -> if (tablet) 44.sp else 34.sp
                        consDisp.length == 2 -> if (tablet) 52.sp else 42.sp
                        else -> if (tablet) 64.sp else 54.sp
                    }
                    val vowFontSize = when {
                        vowDisp.length >= 3 -> if (tablet) 44.sp else 34.sp
                        vowDisp.length == 2 -> if (tablet) 52.sp else 42.sp
                        else -> if (tablet) 64.sp else 54.sp
                    }
                    val tileWidth = when {
                        tablet && (consDisp.length >= 3 || vowDisp.length >= 3) -> 142.dp
                        tablet -> 118.dp
                        consDisp.length >= 3 || vowDisp.length >= 3 -> 114.dp
                        else -> 96.dp
                    }
                    val maxTravelPx = with(density) { (maxWidth - tileWidth - 16.dp).toPx().coerceAtLeast(1f) }
                    val targetOffsetPx = when {
                        triggered -> maxTravelPx
                        autoSliding -> maxTravelPx * slideFraction.value
                        else -> dragPx.coerceIn(0f, maxTravelPx)
                    }
                    val finishSlide: () -> Unit = {
                        dragging = false
                        if (!triggered && !autoSliding) {
                            slideStart = (dragPx / maxTravelPx).coerceIn(0f, 1f)
                            startAutoSlide()
                        }
                    }
                    val animatedOffset by animateDpAsState(
                        targetValue = with(density) { targetOffsetPx.toDp() },
                        animationSpec = if (animEnabled && !autoSliding) spring() else tween(0),
                        label = "slideOffset",
                    )

                    // Rail de guidage ludique avec chevrons
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 48.dp)
                            .height(if (tablet) 20.dp else 16.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFDCEEFF))
                            .clickable(role = Role.Button) { startAutoSlide() },
                    )
                    Row(
                        Modifier.align(Alignment.Center).clickable { startAutoSlide() },
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(3) { idx ->
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8).copy(alpha = 0.45f + idx * 0.25f),
                                modifier = Modifier.size(if (tablet) 34.dp else 28.dp),
                            )
                        }
                    }

                    // Voyelle cible à droite (touchable pour lancer le glissement animé)
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .widthIn(min = tileWidth)
                            .height(tileHeight)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFDBEAFE))
                            .border(4.dp, Color(0xFF0369A1), RoundedCornerShape(22.dp))
                            .clickable(role = Role.Button) { startAutoSlide() }
                            .padding(horizontal = 12.dp)
                            .semantics { contentDescription = "Son $vowDisp, touche pour fusionner" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            formatForStyle(vowDisp, style),
                            fontFamily = fontForStyle(style),
                            fontSize = vowFontSize,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0369A1),
                            maxLines = 1,
                        )
                    }

                    // Consonne glissable (auto-fusion dès 78 % sans devoir relever le doigt ; tap = animation)
                    Box(
                        Modifier
                            .offset { IntOffset(animatedOffset.roundToPx(), 0) }
                            .widthIn(min = tileWidth)
                            .height(tileHeight)
                            .shadow(5.dp, RoundedCornerShape(22.dp))
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFFF9F1C))
                            .border(4.dp, Color(0xFFC2410C), RoundedCornerShape(22.dp))
                            .pointerInput(ex.id) {
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        if (!triggered && !autoSliding) {
                                            dragging = true
                                            onPlaySound(syl.consonantId)
                                        }
                                    },
                                    onDragCancel = finishSlide,
                                    onDragEnd = finishSlide,
                                    onHorizontalDrag = { change, amount ->
                                        if (!autoSliding && !triggered) {
                                            change.consume()
                                            dragPx = (dragPx + amount).coerceIn(0f, maxTravelPx)
                                            if (dragPx >= maxTravelPx * 0.78f) {
                                                triggerBlend()
                                            }
                                        }
                                    },
                                )
                            }
                            .clickable(role = Role.Button) { startAutoSlide() }
                            .padding(horizontal = 12.dp)
                            .semantics { contentDescription = "Glisse $consDisp vers $vowDisp" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            formatForStyle(consDisp, style),
                            fontFamily = fontForStyle(style),
                            fontSize = consFontSize,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                    if (showHand) {
                        HandHint(
                            Modifier.align(Alignment.BottomStart).offset(x = tileWidth / 2, y = 14.dp),
                            size = if (tablet) 76.dp else 64.dp,
                            travel = with(density) { maxTravelPx.toDp() },
                        )
                    }
                }
            }
        }
    }

    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (tablet) 28.dp else 20.dp)) {
            LeoMascot(mood = mood, size = if (tablet) 172.dp else 128.dp, onClick = onLeoClick)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                trackCard(Modifier.widthIn(max = if (tablet) 780.dp else 640.dp).fillMaxWidth().height(if (tablet) 250.dp else 210.dp))
            }
        }
    } else {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (tablet) 32.dp else 24.dp, Alignment.CenterVertically),
        ) {
            LeoMascot(mood = mood, size = if (tablet) 172.dp else 128.dp, onClick = onLeoClick)
            trackCard(Modifier.widthIn(max = if (tablet) 780.dp else 640.dp).fillMaxWidth().height(if (tablet) 250.dp else 210.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildLayout(
    mood: LeoMood,
    pictureWordId: String?,
    expected: List<String>,
    pool: List<String>,
    session: ExerciseSessionState,
    style: LetterStyle,
    isSyllableWord: Boolean,
    onLeoClick: () -> Unit,
    onTileTap: (String) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onPlayWordSyllable: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val twoPane = LocalIsTwoPane.current
    val compact = LocalCompactHeight.current
    val tablet = LocalIsTablet.current
    val animEnabled = rememberAnimationsEnabled()
    val density = LocalDensity.current
    val isSolved = session.feedback == FeedbackKind.CORRECT || session.revealCorrect
    val word = pictureWordId?.let { WordCatalog.byId[it] }
    val picRes = word?.let { PICTURE_RES[it.pictureKey] }

    var showingWrong by remember(session.index, session.attemptsOnCurrent) { mutableStateOf(false) }
    LaunchedEffect(session.index, session.attemptsOnCurrent, session.feedback) {
        val hasWrongFeedback = session.feedback == FeedbackKind.TRY_AGAIN || session.feedback == FeedbackKind.FEWER_CHOICES
        if (hasWrongFeedback && session.lastWrongTiles.isNotEmpty()) {
            showingWrong = true
            delay(700L)
            showingWrong = false
        } else {
            showingWrong = false
        }
    }
    val displayedTiles = if (showingWrong) session.lastWrongTiles else session.assembledTiles

    val activeSlotPulse = if (animEnabled && !isSolved && !showingWrong) {
        val transition = rememberInfiniteTransition(label = "slotPulse")
        transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
            label = "slotDotAlpha",
        ).value
    } else 0.75f

    val usedCounts = remember(displayedTiles) {
        displayedTiles.groupingBy { it.lowercase() }.eachCount().toMutableMap()
    }
    val dragThresholdPx = with(density) { 48.dp.toPx() }
    val tapSlackPx = with(density) { TILE_TAP_SLACK.toPx() }

    var highlightedSolvedSyl by remember(session.index) { mutableStateOf<Int?>(null) }
    LaunchedEffect(highlightedSolvedSyl) {
        if (highlightedSolvedSyl != null) {
            delay(700L)
            highlightedSolvedSyl = null
        }
    }

    val mediaCard: @Composable () -> Unit = {
        if (picRes != null) {
            val cardSize = when {
                compact -> 156.dp
                tablet -> 256.dp
                twoPane -> 208.dp
                else -> 184.dp
            }
            Box(
                Modifier
                    .size(cardSize)
                    .shadow(5.dp, RoundedCornerShape(KlemoRadius.Card))
                    .clip(RoundedCornerShape(KlemoRadius.Card))
                    .background(Color.White)
                    .border(4.dp, c.outline, RoundedCornerShape(KlemoRadius.Card))
                    .clickable(role = Role.Button) {
                        fb?.key()
                        onLeoClick()
                    }
                    .semantics { contentDescription = "Touche pour réécouter le mot" }
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painterResource(picRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(0.90f),
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(if (tablet) 36.dp else 30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE0F2FE))
                        .border(1.5.dp, Color(0xFF38BDF8), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = c.blueText, modifier = Modifier.size(if (tablet) 20.dp else 18.dp))
                }
            }
        } else {
            LeoMascot(mood = mood, size = if (compact) 112.dp else if (tablet) 168.dp else 124.dp, onClick = onLeoClick)
        }
    }

    val slotsRow: @Composable () -> Unit = {
        val slotFontSize = when {
            tablet && isSyllableWord && expected.size >= 4 -> 30.sp
            tablet && isSyllableWord && expected.size == 3 -> 36.sp
            tablet && isSyllableWord -> 42.sp
            tablet -> 46.sp
            isSyllableWord && expected.size >= 4 -> 22.sp
            isSyllableWord && expected.size == 3 -> 28.sp
            isSyllableWord -> 34.sp
            else -> 42.sp
        }
        val slotHeight = when {
            compact -> 68.dp
            tablet -> 104.dp
            else -> 82.dp
        }
        val slotRowModifier = if (expected.size >= 3) Modifier.fillMaxWidth() else Modifier
        Row(
            slotRowModifier,
            horizontalArrangement = Arrangement.spacedBy(if (expected.size >= 4) 8.dp else if (tablet) 18.dp else 12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(expected.size) { idx ->
                val placed = displayedTiles.getOrNull(idx)
                val isNextEmpty = idx == displayedTiles.size && !isSolved && !showingWrong
                val shape = RoundedCornerShape(if (tablet) 24.dp else 20.dp)
                val bgColor = when {
                    isSolved -> Color(0xFFDCFCE7)
                    showingWrong && placed != null -> Color(0xFFFFF7ED)
                    placed != null -> Color.White
                    isNextEmpty -> Color(0xFFFFFBEB)
                    else -> Color(0xFFDCEEFF)
                }
                val borderColor = when {
                    isSolved -> c.green
                    showingWrong && placed != null -> c.select
                    placed != null -> c.blue
                    isNextEmpty -> c.select
                    else -> c.outline
                }
                val slotSizeMod = if (expected.size >= 3) {
                    Modifier.weight(1f).widthIn(max = if (tablet) 148.dp else 108.dp).height(slotHeight)
                } else {
                    Modifier.widthIn(min = if (tablet) (if (isSyllableWord) 136.dp else 112.dp) else if (isSyllableWord) 104.dp else 86.dp).height(slotHeight)
                }
                Box(
                    slotSizeMod
                        .clip(shape)
                        .background(bgColor)
                        .border(width = 3.5.dp, color = borderColor, shape = shape)
                        .clickable(enabled = placed != null && !isSolved && !showingWrong, role = Role.Button) { onRemoveSlot(idx) }
                        .padding(horizontal = 8.dp)
                        .semantics {
                            contentDescription = if (placed != null) "Case ${idx + 1} : $placed. Touche pour retirer." else "Case ${idx + 1} vide"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (placed != null) {
                        Text(
                            formatForStyle(placed, style),
                            fontFamily = fontForStyle(style),
                            fontSize = slotFontSize,
                            fontWeight = FontWeight.Bold,
                            color = if (isSolved) Color(0xFF14532D) else c.text,
                            maxLines = 1,
                        )
                    } else if (isNextEmpty) {
                        Box(
                            Modifier
                                .width(if (tablet) 36.dp else 28.dp)
                                .height(if (tablet) 8.dp else 6.dp)
                                .alpha(activeSlotPulse)
                                .clip(RoundedCornerShape(50))
                                .background(c.select),
                        )
                    }
                }
            }
        }
    }

    val bottomArea: @Composable () -> Unit = {
        if (isSolved && isSyllableWord && word != null) {
            val shape = RoundedCornerShape(KlemoRadius.Card)
            Row(
                Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, shape)
                    .clip(shape)
                    .background(Color(0xFFDCFCE7))
                    .border(4.dp, c.green, shape)
                    .padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            ) {
                SyllableWordDisplay(
                    word = word,
                    style = style,
                    fontSize = if (compact) 30.sp else if (tablet) 44.sp else 38.sp,
                    showArcs = true,
                    showArticle = true,
                    highlightedSyllableIndex = highlightedSolvedSyl,
                    onSyllableTap = { idx, syl ->
                        highlightedSolvedSyl = idx
                        onPlayWordSyllable(word.id, syl)
                    },
                )
                CheckBadge()
            }
        } else {
            val tileHeight = when {
                compact -> 64.dp
                tablet -> 88.dp
                else -> 74.dp
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(if (tablet) 16.dp else 12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(if (tablet) 14.dp else 10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val remainingUsed = usedCounts.toMutableMap()
                pool.forEachIndexed { idx, rawTile ->
                    val key = rawTile.lowercase()
                    val alreadyUsed = (remainingUsed[key] ?: 0) > 0
                    if (alreadyUsed) {
                        remainingUsed[key] = (remainingUsed[key] ?: 1) - 1
                    }
                    val eliminated = rawTile in session.eliminatedIds
                    val enabled = !alreadyUsed && !eliminated && !isSolved
                    val shape = RoundedCornerShape(if (tablet) 24.dp else 20.dp)
                    val tileFontSize = when {
                        tablet && isSyllableWord && rawTile.length >= 5 -> 30.sp
                        tablet && isSyllableWord && rawTile.length == 4 -> 34.sp
                        tablet && isSyllableWord -> 40.sp
                        tablet -> 42.sp
                        isSyllableWord && rawTile.length >= 5 -> 24.sp
                        isSyllableWord && rawTile.length == 4 -> 28.sp
                        isSyllableWord -> if (compact) 28.sp else 32.sp
                        rawTile.length >= 3 -> 32.sp
                        rawTile.length == 2 -> 36.sp
                        else -> if (compact) 36.sp else 42.sp
                    }
                    val depth = if (enabled) 5.dp else 0.dp
                    val minTileW = when {
                        tablet && isSyllableWord -> 112.dp
                        tablet -> 94.dp
                        isSyllableWord -> 88.dp
                        else -> 76.dp
                    }
                    var dragOffset by remember(session.index, idx, rawTile) { mutableStateOf(Offset.Zero) }
                    Box(
                        Modifier
                            .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
                            .widthIn(min = minTileW)
                            .height(tileHeight)
                            .alpha(if (eliminated) 0f else if (alreadyUsed) 0.28f else 1f),
                    ) {
                        if (depth > 0.dp) {
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .padding(top = depth)
                                    .shadow(3.dp, shape)
                                    .clip(shape)
                                    .background(Color(0xFFC2410C)),
                            )
                        }
                        Box(
                            Modifier
                                .height(tileHeight - depth)
                                .widthIn(min = minTileW)
                                .clip(shape)
                                .background(Color.White)
                                .border(3.5.dp, if (enabled) c.select else c.outline, shape)
                                .pointerInput(session.index, idx, rawTile, enabled) {
                                    if (!enabled) return@pointerInput
                                    detectDragGestures(
                                        onDragCancel = { dragOffset = Offset.Zero },
                                        onDragEnd = {
                                            if (dragOffset.y <= -dragThresholdPx || dragOffset.getDistance() <= tapSlackPx) {
                                                fb?.key()
                                                onTileTap(rawTile)
                                            }
                                            dragOffset = Offset.Zero
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount
                                        },
                                    )
                                }
                                .clickable(enabled = enabled, role = Role.Button) {
                                    fb?.key()
                                    onTileTap(rawTile)
                                }
                                .padding(horizontal = if (tablet) 18.dp else 14.dp)
                                .semantics { contentDescription = "Tuile $rawTile" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                formatForStyle(rawTile, style),
                                fontFamily = fontForStyle(style),
                                fontSize = tileFontSize,
                                fontWeight = FontWeight.Bold,
                                color = c.text,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }

    if (twoPane) {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (tablet) 28.dp else 20.dp),
        ) {
            Box(Modifier.weight(0.75f), contentAlignment = Alignment.Center) {
                mediaCard()
            }
            Column(
                Modifier.weight(1.25f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 16.dp else if (tablet) 32.dp else 26.dp, Alignment.CenterVertically),
            ) {
                slotsRow()
                bottomArea()
            }
        }
    } else {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            mediaCard()
            slotsRow()
            bottomArea()
        }
    }
}

@Composable
private fun WordMatchPictureLayout(
    mood: LeoMood,
    ex: Exercise.WordMatchPicture,
    session: ExerciseSessionState,
    style: LetterStyle,
    highlightedWordId: String?,
    onLeoClick: () -> Unit,
    onChoice: (String) -> Unit,
    onPlayWordHint: () -> Unit,
    onPlayWordSyllable: (String, String) -> Unit,
    onEncourageReading: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val twoPane = LocalIsTwoPane.current
    val compact = LocalCompactHeight.current
    val tablet = LocalIsTablet.current
    val word = WordCatalog.byId[ex.wordId] ?: return
    val revealOrSolved = session.feedback == FeedbackKind.CORRECT || session.revealCorrect
    // Dès la première erreur, Léo propose d'écouter les syllabes : elles répondent aussitôt.
    val allowSyllableTap = revealOrSolved || session.attemptsOnCurrent >= 1

    // « Doigt de lecture » visuel silencieux de gauche à droite au toucher avant déblocage vocal
    var readingFingerRun by remember(ex.id) { mutableStateOf(0) }
    var highlightedSyl by remember(ex.id) { mutableStateOf<Int?>(null) }

    LaunchedEffect(ex.id, readingFingerRun) {
        if (readingFingerRun > 0 && !allowSyllableTap) {
            for (idx in word.syllables.indices) {
                highlightedSyl = idx
                delay(380L)
            }
            highlightedSyl = null
        }
    }
    LaunchedEffect(highlightedSyl, allowSyllableTap) {
        if (allowSyllableTap && highlightedSyl != null) {
            delay(700L)
            highlightedSyl = null
        }
    }

    val wordCard: @Composable (Modifier) -> Unit = { m ->
        val shape = RoundedCornerShape(KlemoRadius.Card)
        Box(
            m
                .shadow(5.dp, shape)
                .clip(shape)
                .background(if (revealOrSolved) Color(0xFFDCFCE7) else Color.White)
                .border(4.dp, if (revealOrSolved) c.green else c.outline, shape)
                .clickable(
                    enabled = !allowSyllableTap || revealOrSolved,
                    role = Role.Button,
                ) {
                    if (revealOrSolved) {
                        onPlayWordHint()
                    } else if (!allowSyllableTap) {
                        readingFingerRun++
                        onEncourageReading()
                    }
                }
                .padding(horizontal = if (tablet) 24.dp else 16.dp, vertical = if (compact) 14.dp else if (tablet) 24.dp else 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            SyllableWordDisplay(
                word = word,
                style = style,
                fontSize = if (compact) 36.sp else if (tablet) 52.sp else 44.sp,
                showArcs = true,
                showArticle = true,
                revealToTalkBack = revealOrSolved,
                highlightedSyllableIndex = highlightedSyl,
                onSyllableTap = if (allowSyllableTap) {
                    { idx, syl ->
                        highlightedSyl = idx
                        onPlayWordSyllable(word.id, syl)
                    }
                } else null,
            )
        }
    }

    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (tablet) 26.dp else 18.dp)) {
            Column(
                Modifier.weight(0.95f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (tablet) 20.dp else 12.dp, Alignment.CenterVertically),
            ) {
                LeoMascot(mood = mood, size = if (compact) 84.dp else if (tablet) 150.dp else 118.dp, showSpeakCue = false, onClick = onLeoClick)
                wordCard(Modifier.fillMaxWidth())
            }
            PhotoChoicesGrid(
                choiceWordIds = ex.choiceWordIds,
                correctId = ex.wordId,
                session = session,
                highlightedWordId = highlightedWordId,
                revealLabels = revealOrSolved,
                twoPane = true,
                onChoice = onChoice,
                modifier = Modifier.weight(1.25f).fillMaxHeight(),
            )
        }
    } else {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (tablet) 20.dp else 14.dp, Alignment.CenterVertically),
        ) {
            LeoMascot(mood = mood, size = if (tablet) 150.dp else 90.dp, showSpeakCue = false, onClick = onLeoClick)
            wordCard(Modifier.fillMaxWidth())
            PhotoChoicesGrid(
                choiceWordIds = ex.choiceWordIds,
                correctId = ex.wordId,
                session = session,
                highlightedWordId = highlightedWordId,
                revealLabels = revealOrSolved,
                twoPane = false,
                onChoice = onChoice,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CelebrationContent(
    state: StepUiState,
    session: ExerciseSessionState,
    onHome: () -> Unit,
    onReplay: () -> Unit,
    onPlaySound: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val twoPane = LocalIsTwoPane.current
    val compact = LocalCompactHeight.current
    val tablet = LocalIsTablet.current
    val shape = RoundedCornerShape(KlemoRadius.Card)
    val practiced = session.practicedGraphemes.ifEmpty { session.newlyMasteredGraphemes }.sorted()
    LaunchedEffect(Unit) { fb?.party() }

    val klemoBanner: @Composable () -> Unit = {
        if (session.celebratedKlemo) {
            val klemoWord = WordCatalog.byId["klemo"]
            if (klemoWord != null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .shadow(5.dp, shape)
                        .clip(shape)
                        .background(Color(0xFFFEF3C7))
                        .border(4.dp, c.gold, shape)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Bravo, tu sais lire Klémo !"
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                ) {
                    Image(
                        painterResource(R.drawable.pic_klemo),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (compact) 54.dp else if (tablet) 84.dp else 68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(4.dp),
                    )
                    SyllableWordDisplay(
                        word = klemoWord,
                        style = state.letterStyle,
                        fontSize = if (compact) 28.sp else if (tablet) 44.sp else 36.sp,
                        showArcs = true,
                        showArticle = false,
                    )
                }
            }
        }
    }

    val keysCard: @Composable () -> Unit = {
        Column(
            Modifier
                .fillMaxWidth()
                .shadow(5.dp, shape)
                .clip(shape)
                .background(Color.White)
                .border(4.dp, c.gold, shape)
                .padding(if (compact) 12.dp else if (tablet) 24.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else if (tablet) 16.dp else 12.dp),
        ) {
            Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = c.gold, modifier = Modifier.size(if (compact) 34.dp else if (tablet) 52.dp else 44.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(if (tablet) 14.dp else 10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(if (tablet) 14.dp else 10.dp),
            ) {
                for (gid in practiced) {
                    val isNew = gid in session.newlyMasteredGraphemes
                    val mastered = isNew || state.graphemeStates[gid]?.let { SpacedReview.isMastered(it) } == true
                    val disp = Progression.graphemeById[gid]?.display ?: Progression.displayToken(gid)
                    val bubbleSize = when {
                        compact -> 48.dp
                        tablet -> 72.dp
                        else -> 58.dp
                    }
                    Box(
                        Modifier
                            .widthIn(min = bubbleSize)
                            .height(bubbleSize)
                            .clip(CircleShape)
                            .background(if (mastered) Color(0xFFFEF3C7) else c.bg)
                            .border(3.dp, if (mastered) c.gold else c.outline, CircleShape)
                            .clickable(role = Role.Button) {
                                fb?.key()
                                onPlaySound(gid)
                            }
                            .padding(horizontal = if (tablet) 14.dp else 10.dp)
                            .semantics {
                                contentDescription = if (isNew) "Nouvelle clé gagnée : $disp, touche pour écouter" else "Son travaillé : $disp, touche pour écouter"
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            formatForStyle(disp, state.letterStyle),
                            fontFamily = fontForStyle(state.letterStyle),
                            fontSize = when {
                                tablet && disp.length >= 3 -> 22.sp
                                tablet && disp.length == 2 -> 28.sp
                                tablet -> 32.sp
                                disp.length >= 3 -> 18.sp
                                disp.length == 2 -> 22.sp
                                else -> 26.sp
                            },
                            fontWeight = FontWeight.Bold,
                            color = if (mastered) c.goldText else c.text,
                        )
                    }
                }
            }
        }
    }

    val actionButtons: @Composable () -> Unit = {
        Row(
            Modifier.widthIn(max = 720.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (tablet) 20.dp else 14.dp),
        ) {
            KlemoPillButton(
                label = "",
                colors = KlemoBlue,
                onClick = onHome,
                modifier = Modifier.weight(1f),
                height = if (compact) 64.dp else if (tablet) 88.dp else 78.dp,
                icon = Icons.Rounded.Home,
                iconSize = if (compact) 36.dp else 44.dp,
                contentDescription = "Retour au grand menu",
            )
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onReplay,
                modifier = Modifier.weight(1f),
                height = if (compact) 64.dp else if (tablet) 88.dp else 78.dp,
                icon = Icons.Rounded.PlayArrow,
                iconSize = if (compact) 38.dp else 48.dp,
                contentDescription = "Rejouer une séance",
            )
        }
    }

    if (twoPane) {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (tablet) 28.dp else 20.dp),
        ) {
            Column(
                Modifier.weight(0.85f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                LeoMascot(mood = LeoMood.CELEBRATING, size = if (compact) 112.dp else if (tablet) 188.dp else 148.dp)
                klemoBanner()
            }
            Column(
                Modifier.weight(1.15f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
            ) {
                keysCard()
                actionButtons()
            }
        }
    } else {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            LeoMascot(mood = LeoMood.CELEBRATING, size = if (tablet) 176.dp else if (session.celebratedKlemo) 118.dp else 140.dp)
            klemoBanner()
            keysCard()
            actionButtons()
        }
    }
}

@Composable
private fun CheckBadge(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0xFF237A36))
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

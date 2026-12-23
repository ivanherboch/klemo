package com.ivanherboch.klemo.feature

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
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LetterTracingCanvas
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SunnyMeadowBackdrop
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.formatForStyle
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Écran d'exercice unifié pour les 6 portes (zéro texte d'interface, zéro défilement).
 * Monde ensoleillé de Léo, cartes-jouets 3D, doigt de lecture et mise en page paysage dédiée.
 */
@Composable
fun StepExerciseScreen(
    state: StepUiState,
    session: ExerciseSessionState,
    onExitToHub: () -> Unit,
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
) {
    BackHandler(onBack = onExitToHub)
    val compact = LocalCompactHeight.current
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

    Box(Modifier.fillMaxSize()) {
        SunnyMeadowBackdrop(Modifier.fillMaxSize())

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
        ) {
            // Barre haute fixe : retour discret (64 dp) · barre de segments · Réécouter (64 dp)
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ChildBackButton(
                    onClick = onExitToHub,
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
                    onHome = onExitToHub,
                    onReplay = onReplaySession,
                    onPlaySound = onPlaySound,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            } else {
                val ex = session.current ?: return@Column
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer { translationX = shakeX.value },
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
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Bouton « Suivant » uniquement quand la réponse est révélée après 3 essais
                // (sur bonne réponse, l'enchaînement attend la fin de la voix sans faire sauter l'écran).
                if (session.revealCorrect && session.feedback == FeedbackKind.SHOW_ANSWER) {
                    KlemoPillButton(
                        label = "",
                        colors = KlemoGreen,
                        onClick = onNextExercise,
                        modifier = Modifier.fillMaxWidth(),
                        height = 64.dp,
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        iconSize = 36.dp,
                        contentDescription = "Exercice suivant",
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressSegments(done: Int, total: Int, modifier: Modifier = Modifier) {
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
                    .height(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (filled) Color(0xFF237A36) else Color(0xFFCFE4F8)),
            )
        }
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
    val content: @Composable (Modifier) -> Unit = { m ->
        Row(m, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            choices.forEach { gid ->
                val eliminated = gid in session.eliminatedIds
                val isCorrect = gid == correctId
                val highlighted = isCorrect && (session.feedback == FeedbackKind.CORRECT || session.revealCorrect)
                val rawDisp = Progression.graphemeById[gid]?.display ?: Progression.displayToken(gid)
                val choiceFontSize = when {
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
                    modifier = Modifier.weight(1f).height(if (twoPane) 150.dp else 136.dp),
                    fontSize = choiceFontSize,
                )
            }
        }
    }
    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LeoMascot(mood = mood, size = 132.dp, onClick = onLeoClick)
            content(Modifier.weight(1f))
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            LeoMascot(mood = mood, size = 128.dp, onClick = onLeoClick)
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
    val content: @Composable (Modifier) -> Unit = { m ->
        Row(m, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            choices.forEach { syl ->
                val eliminated = syl.id in session.eliminatedIds
                val isCorrect = syl.id == correctId
                val highlighted = isCorrect && (session.feedback == FeedbackKind.CORRECT || session.revealCorrect)
                val sylFontSize = when {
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
                    modifier = Modifier.weight(1f).height(if (twoPane) 144.dp else 128.dp),
                    fontSize = sylFontSize,
                )
            }
        }
    }
    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LeoMascot(mood = mood, size = 132.dp, onClick = onLeoClick)
            content(Modifier.weight(1f))
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            LeoMascot(mood = mood, size = 128.dp, onClick = onLeoClick)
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
    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LeoMascot(mood = mood, size = 120.dp, onClick = onLeoClick)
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
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LeoMascot(mood = mood, size = 104.dp, onClick = onLeoClick)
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
 * Grille réactive des choix photo :
 * - 4 images : 2×2.
 * - 3 images en portrait : pyramide 2 + 1 pour des photos nettement plus grandes (~156 dp).
 * - 3 images en paysage/tablette : 1 ligne de 3 grandes cartes.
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
    val solvedOrReveal = session.feedback == FeedbackKind.CORRECT || session.revealCorrect
    when {
        choiceWordIds.size == 4 -> {
            Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
            Column(
                modifier,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (wid in choiceWordIds.take(2)) {
                        PhotoChoiceCard(
                            wordId = wid,
                            highlighted = wid == correctId && solvedOrReveal,
                            spokenHighlight = wid == highlightedWordId,
                            triedWrong = wid in session.triedWrongIds && wid != correctId,
                            eliminated = wid in session.eliminatedIds,
                            revealLabel = revealLabels,
                            onClick = { onChoice(wid) },
                            modifier = Modifier.weight(1f).aspectRatio(1f),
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
                    modifier = Modifier.fillMaxWidth(0.485f).aspectRatio(1f),
                )
            }
        }
        else -> {
            Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                choiceWordIds.forEach { wid ->
                    PhotoChoiceCard(
                        wordId = wid,
                        highlighted = wid == correctId && solvedOrReveal,
                        spokenHighlight = wid == highlightedWordId,
                        triedWrong = wid in session.triedWrongIds && wid != correctId,
                        eliminated = wid in session.eliminatedIds,
                        revealLabel = revealLabels,
                        onClick = { onChoice(wid) },
                        modifier = Modifier.weight(1f).aspectRatio(0.95f),
                    )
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
    val def = Progression.graphemeById[ex.graphemeId]
    val display = def?.display ?: ex.graphemeId

    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LeoMascot(mood = mood, size = 128.dp, onClick = onLeoClick)
            LetterTracingCanvas(
                graphemeId = ex.graphemeId,
                display = display,
                letterStyle = style,
                completed = completed,
                onStrokeCompleted = onStrokeCompleted,
                onLetterCompleted = onLetterCompleted,
                modifier = Modifier.weight(1f).fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true),
            )
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LeoMascot(mood = mood, size = 96.dp, onClick = onLeoClick)
            LetterTracingCanvas(
                graphemeId = ex.graphemeId,
                display = display,
                letterStyle = style,
                completed = completed,
                onStrokeCompleted = onStrokeCompleted,
                onLetterCompleted = onLetterCompleted,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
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
    val syl = ex.syllable
    var dragPx by remember(ex.id) { mutableFloatStateOf(0f) }
    var triggered by remember(ex.id) { mutableStateOf(blended) }
    var autoSliding by remember(ex.id) { mutableStateOf(false) }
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
            onPlaySound(syl.consonantId)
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
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (blended) {
                val consDisp = Progression.displayToken(syl.consonantId)
                val vowDisp = Progression.displayToken(syl.vowelId)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            formatForStyle(consDisp, style),
                            fontFamily = fontForStyle(style),
                            fontSize = if (syl.written.length >= 4) 64.sp else 80.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.text,
                        )
                        Text(
                            formatForStyle(vowDisp, style),
                            fontFamily = fontForStyle(style),
                            fontSize = if (syl.written.length >= 4) 64.sp else 80.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.blue,
                        )
                    }
                    Canvas(Modifier.width(150.dp).height(18.dp)) {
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
                BoxWithConstraints(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.CenterStart) {
                    val consDisp = Progression.displayToken(syl.consonantId)
                    val vowDisp = Progression.displayToken(syl.vowelId)
                    val consFontSize = when {
                        consDisp.length >= 3 -> 34.sp
                        consDisp.length == 2 -> 42.sp
                        else -> 54.sp
                    }
                    val vowFontSize = when {
                        vowDisp.length >= 3 -> 34.sp
                        vowDisp.length == 2 -> 42.sp
                        else -> 54.sp
                    }
                    val tileWidth = if (consDisp.length >= 3 || vowDisp.length >= 3) 114.dp else 96.dp
                    val tileHeight = 96.dp
                    val maxTravelPx = with(density) { (maxWidth - tileWidth - 16.dp).toPx().coerceAtLeast(1f) }
                    val targetOffsetPx = when {
                        triggered -> maxTravelPx
                        autoSliding -> maxTravelPx * slideFraction.value
                        else -> dragPx.coerceIn(0f, maxTravelPx)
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
                            .height(16.dp)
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
                                modifier = Modifier.size(28.dp),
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
                            .padding(horizontal = 10.dp)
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
                                            onPlaySound(syl.consonantId)
                                        }
                                    },
                                    onDragEnd = {
                                        if (!triggered) {
                                            if (dragPx >= maxTravelPx * 0.45f) triggerBlend()
                                            else dragPx = 0f
                                        }
                                    },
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
                            .padding(horizontal = 10.dp)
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
                }
            }
        }
    }

    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LeoMascot(mood = mood, size = 128.dp, onClick = onLeoClick)
            trackCard(Modifier.weight(1f).height(210.dp))
        }
    } else {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        ) {
            LeoMascot(mood = mood, size = 128.dp, onClick = onLeoClick)
            trackCard(Modifier.fillMaxWidth().height(210.dp))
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
    val animEnabled = rememberAnimationsEnabled()
    val density = LocalDensity.current
    val isSolved = session.feedback == FeedbackKind.CORRECT || session.revealCorrect
    val word = pictureWordId?.let { WordCatalog.byId[it] }
    val picRes = word?.let { PICTURE_RES[it.pictureKey] }

    var showingWrong by remember(session.index, session.attemptsOnCurrent) { mutableStateOf(false) }
    LaunchedEffect(session.index, session.attemptsOnCurrent, session.feedback) {
        val hasWrongFeedback = session.feedback == FeedbackKind.TRY_AGAIN || session.feedback == FeedbackKind.FEWER_CHOICES
        if (hasWrongFeedback && session.assembledTiles.isEmpty() && session.lastWrongTiles.isNotEmpty()) {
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
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE0F2FE))
                        .border(1.5.dp, Color(0xFF38BDF8), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = c.blueText, modifier = Modifier.size(18.dp))
                }
            }
        } else {
            LeoMascot(mood = mood, size = if (compact) 112.dp else 124.dp, onClick = onLeoClick)
        }
    }

    val slotsRow: @Composable () -> Unit = {
        val slotFontSize = when {
            isSyllableWord && expected.size >= 4 -> 22.sp
            isSyllableWord && expected.size == 3 -> 28.sp
            isSyllableWord -> 34.sp
            else -> 42.sp
        }
        val slotHeight = if (compact) 68.dp else 82.dp
        val slotRowModifier = if (expected.size >= 3) Modifier.fillMaxWidth() else Modifier
        Row(
            slotRowModifier,
            horizontalArrangement = Arrangement.spacedBy(if (expected.size >= 4) 8.dp else 12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(expected.size) { idx ->
                val placed = displayedTiles.getOrNull(idx)
                val isNextEmpty = idx == displayedTiles.size && !isSolved && !showingWrong
                val shape = RoundedCornerShape(20.dp)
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
                    Modifier.weight(1f).widthIn(max = 108.dp).height(slotHeight)
                } else {
                    Modifier.widthIn(min = if (isSyllableWord) 104.dp else 86.dp).height(slotHeight)
                }
                Box(
                    slotSizeMod
                        .clip(shape)
                        .background(bgColor)
                        .border(width = 3.5.dp, color = borderColor, shape = shape)
                        .clickable(enabled = placed != null && !isSolved && !showingWrong, role = Role.Button) { onRemoveSlot(idx) }
                        .padding(horizontal = 6.dp)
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
                                .width(28.dp)
                                .height(6.dp)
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
                    fontSize = if (compact) 30.sp else 38.sp,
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
            val tileHeight = if (compact) 64.dp else 74.dp
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    val shape = RoundedCornerShape(20.dp)
                    val tileFontSize = when {
                        isSyllableWord && rawTile.length >= 5 -> 24.sp
                        isSyllableWord && rawTile.length == 4 -> 28.sp
                        isSyllableWord -> if (compact) 28.sp else 32.sp
                        rawTile.length >= 3 -> 32.sp
                        rawTile.length == 2 -> 36.sp
                        else -> if (compact) 36.sp else 42.sp
                    }
                    val depth = if (enabled) 5.dp else 0.dp
                    var dragOffset by remember(session.index, idx, rawTile) { mutableStateOf(Offset.Zero) }
                    Box(
                        Modifier
                            .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
                            .widthIn(min = if (isSyllableWord) 88.dp else 76.dp)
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
                                .widthIn(min = if (isSyllableWord) 88.dp else 76.dp)
                                .clip(shape)
                                .background(Color.White)
                                .border(3.5.dp, if (enabled) c.select else c.outline, shape)
                                .pointerInput(session.index, idx, rawTile, enabled) {
                                    if (!enabled) return@pointerInput
                                    detectDragGestures(
                                        onDragCancel = { dragOffset = Offset.Zero },
                                        onDragEnd = {
                                            if (dragOffset.y <= -dragThresholdPx) {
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
                                .padding(horizontal = 14.dp)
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
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(Modifier.weight(0.75f), contentAlignment = Alignment.Center) {
                mediaCard()
            }
            Column(
                Modifier.weight(1.25f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 16.dp else 26.dp, Alignment.CenterVertically),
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
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val twoPane = LocalIsTwoPane.current
    val compact = LocalCompactHeight.current
    val word = WordCatalog.byId[ex.wordId] ?: return
    val revealOrSolved = session.feedback == FeedbackKind.CORRECT || session.revealCorrect
    val allowSyllableTap = revealOrSolved || session.attemptsOnCurrent >= 2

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
                    }
                }
                .padding(horizontal = 16.dp, vertical = if (compact) 14.dp else 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            SyllableWordDisplay(
                word = word,
                style = style,
                fontSize = if (compact) 36.sp else 46.sp,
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
            if (allowSyllableTap && !revealOrSolved) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFEF3C7))
                        .border(1.5.dp, Color(0xFFF59E0B), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(
                Modifier.weight(0.95f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                LeoMascot(mood = mood, size = if (compact) 84.dp else 118.dp, showSpeakCue = false, onClick = onLeoClick)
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
                modifier = Modifier.weight(1.25f),
            )
        }
    } else {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            LeoMascot(mood = mood, size = 90.dp, showSpeakCue = false, onClick = onLeoClick)
            wordCard(Modifier.fillMaxWidth())
            PhotoChoicesGrid(
                choiceWordIds = ex.choiceWordIds,
                correctId = ex.wordId,
                session = session,
                highlightedWordId = highlightedWordId,
                revealLabels = revealOrSolved,
                twoPane = false,
                onChoice = onChoice,
                modifier = Modifier.fillMaxWidth(),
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
    val shape = RoundedCornerShape(KlemoRadius.Card)
    val practiced = session.practicedGraphemes.ifEmpty { session.newlyMasteredGraphemes }.sorted()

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
                            .size(if (compact) 54.dp else 68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(4.dp),
                    )
                    SyllableWordDisplay(
                        word = klemoWord,
                        style = state.letterStyle,
                        fontSize = if (compact) 28.sp else 36.sp,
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
                .padding(if (compact) 12.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        ) {
            Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = c.gold, modifier = Modifier.size(if (compact) 34.dp else 44.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (gid in practiced) {
                    val isNew = gid in session.newlyMasteredGraphemes
                    val mastered = isNew || state.graphemeStates[gid]?.let { SpacedReview.isMastered(it) } == true
                    val disp = Progression.graphemeById[gid]?.display ?: Progression.displayToken(gid)
                    val bubbleSize = if (compact) 48.dp else 58.dp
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
                            .padding(horizontal = 10.dp)
                            .semantics {
                                contentDescription = if (isNew) "Nouvelle clé gagnée : $disp, touche pour écouter" else "Son travaillé : $disp, touche pour écouter"
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            formatForStyle(disp, state.letterStyle),
                            fontFamily = fontForStyle(state.letterStyle),
                            fontSize = if (disp.length >= 3) 18.sp else if (disp.length == 2) 22.sp else 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (mastered) c.goldText else c.text,
                        )
                    }
                }
            }
        }
    }

    val actionButtons: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            KlemoPillButton(
                label = "",
                colors = KlemoBlue,
                onClick = onHome,
                modifier = Modifier.weight(1f),
                height = if (compact) 58.dp else 68.dp,
                icon = Icons.Rounded.Home,
                contentDescription = "Retour aux premières clés",
            )
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onReplay,
                modifier = Modifier.weight(1f),
                height = if (compact) 58.dp else 68.dp,
                icon = Icons.Rounded.PlayArrow,
                contentDescription = "Rejouer une séance",
            )
        }
    }

    if (twoPane) {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(
                Modifier.weight(0.85f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                LeoMascot(mood = LeoMood.CELEBRATING, size = if (compact) 112.dp else 148.dp)
                klemoBanner()
            }
            Column(
                Modifier.weight(1.15f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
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
            LeoMascot(mood = LeoMood.CELEBRATING, size = if (session.celebratedKlemo) 118.dp else 140.dp)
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

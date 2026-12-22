package com.ivanherboch.klemo.feature

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LetterTracingCanvas
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.formatForStyle
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import kotlin.math.roundToInt

/**
 * Écran d'exercice unique de l'étape 1 (zéro texte d'interface, zéro défilement).
 * Affiche les 9 types d'activités ainsi que l'écran de célébration de fin de séance.
 */
@Composable
fun Step1ExerciseScreen(
    state: Step1UiState,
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
) {
    BackHandler(onBack = onExitToHub)
    val c = LocalKlemo.current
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

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Barre haute fixe : retour (64 dp) · barre de segments · Réécouter (64 dp)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KlemoPillButton(
                label = "",
                colors = KlemoOrange,
                onClick = onExitToHub,
                modifier = Modifier.size(64.dp),
                height = 64.dp,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Retour aux premières clés",
            )
            ProgressSegments(
                done = if (session.finished) session.totalPlanned else session.progressCount,
                total = session.totalPlanned.coerceAtLeast(1),
                modifier = Modifier.weight(1f),
            )
            KlemoPillButton(
                label = "",
                colors = KlemoBlue,
                onClick = onRepeat,
                modifier = Modifier.size(64.dp),
                height = 64.dp,
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Réécouter",
            )
        }

        if (state.mediaVolumeZero) {
            VolumeZeroStrip()
        }

        if (session.finished) {
            CelebrationContent(
                state = state,
                session = session,
                onHome = onExitToHub,
                onReplay = onReplaySession,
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
                    onChoiceSelected = onChoiceSelected,
                    onTileTapped = onTileTapped,
                    onRemoveSlot = onRemoveSlot,
                    onInteractiveCompleted = onInteractiveCompleted,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Bouton « Suivant » immédiat dès que l'exercice est réussi ou que la réponse est montrée
            if (session.feedback == FeedbackKind.CORRECT || session.revealCorrect) {
                KlemoPillButton(
                    label = "",
                    colors = KlemoGreen,
                    onClick = onNextExercise,
                    modifier = Modifier.fillMaxWidth(),
                    height = 64.dp,
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Exercice suivant",
                )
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
    state: Step1UiState,
    session: ExerciseSessionState,
    onRepeat: () -> Unit,
    onPlaySound: (String) -> Unit,
    onPlaySyllable: (SyllableOption) -> Unit,
    onPlayWordHint: (String) -> Unit,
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
            modifier = modifier,
        )
        is Exercise.WordMatchPicture -> WordMatchPictureLayout(
            ex = ex,
            session = session,
            style = style,
            onChoice = onChoiceSelected,
            onWordHintIfSolved = {
                if (session.feedback == FeedbackKind.CORRECT || session.revealCorrect) {
                    onPlayWordHint(ex.wordId)
                }
            },
            modifier = modifier,
        )
        is Exercise.WordOddOneOut -> PictureChoiceLayout(
            mood = mood,
            choiceWordIds = ex.choiceWordIds,
            correctId = ex.oddWordId,
            session = session,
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
                ChoiceTextCard(
                    text = formatForStyle(gid, style),
                    style = style,
                    highlighted = highlighted,
                    eliminated = eliminated,
                    contentDescription = "Lettre $gid",
                    onClick = { onChoice(gid) },
                    modifier = Modifier.weight(1f).height(if (twoPane) 150.dp else 136.dp),
                    fontSize = 54,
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
                ChoiceTextCard(
                    text = formatForStyle(syl.written, style),
                    style = style,
                    highlighted = highlighted,
                    eliminated = eliminated,
                    contentDescription = "Syllabe ${syl.spoken}",
                    onClick = { onChoice(syl.id) },
                    modifier = Modifier.weight(1f).height(if (twoPane) 144.dp else 128.dp),
                    fontSize = 48,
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
    eliminated: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: Int = 48,
) {
    val c = LocalKlemo.current
    val alpha by animateFloatAsState(if (eliminated) 0f else 1f, label = "choiceAlpha")
    val shape = RoundedCornerShape(KlemoRadius.Card)
    Box(
        modifier
            .alpha(alpha)
            .shadow(if (eliminated) 0.dp else 5.dp, shape)
            .clip(shape)
            .background(if (highlighted) Color(0xFFDCFCE7) else Color.White)
            .border(if (highlighted) 5.dp else 4.dp, if (highlighted) c.green else c.outline, shape)
            .clickable(enabled = !eliminated, role = Role.Button, onClick = onClick)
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

@Composable
private fun PictureChoiceLayout(
    mood: LeoMood,
    choiceWordIds: List<String>,
    correctId: String,
    session: ExerciseSessionState,
    onLeoClick: () -> Unit,
    onChoice: (String) -> Unit,
    revealLabels: Boolean,
    modifier: Modifier = Modifier,
) {
    val twoPane = LocalIsTwoPane.current
    val grid: @Composable (Modifier) -> Unit = { m ->
        if (choiceWordIds.size == 4) {
            Column(m, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (wid in choiceWordIds.take(2)) {
                        PhotoChoiceCard(
                            wordId = wid,
                            highlighted = wid == correctId && (session.feedback == FeedbackKind.CORRECT || session.revealCorrect),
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
                            highlighted = wid == correctId && (session.feedback == FeedbackKind.CORRECT || session.revealCorrect),
                            eliminated = wid in session.eliminatedIds,
                            revealLabel = revealLabels,
                            onClick = { onChoice(wid) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        } else {
            Row(m, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                choiceWordIds.forEach { wid ->
                    PhotoChoiceCard(
                        wordId = wid,
                        highlighted = wid == correctId && (session.feedback == FeedbackKind.CORRECT || session.revealCorrect),
                        eliminated = wid in session.eliminatedIds,
                        revealLabel = revealLabels,
                        onClick = { onChoice(wid) },
                        modifier = Modifier.weight(1f).aspectRatio(0.95f),
                    )
                }
            }
        }
    }

    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LeoMascot(mood = mood, size = 120.dp, onClick = onLeoClick)
            grid(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LeoMascot(mood = mood, size = 104.dp, onClick = onLeoClick)
            grid(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun PhotoChoiceCard(
    wordId: String,
    highlighted: Boolean,
    eliminated: Boolean,
    revealLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val alpha by animateFloatAsState(if (eliminated) 0f else 1f, label = "photoAlpha")
    val word = WordCatalog.byId[wordId]
    val picRes = word?.let { PICTURE_RES[it.pictureKey] }
    val shape = RoundedCornerShape(KlemoRadius.Card)

    Box(
        modifier
            .alpha(alpha)
            .shadow(if (eliminated) 0.dp else 5.dp, shape)
            .clip(shape)
            .background(Color.White)
            .border(if (highlighted) 5.dp else 4.dp, if (highlighted) c.green else c.outline, shape)
            .clickable(enabled = !eliminated, role = Role.Button, onClick = onClick)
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
    val density = LocalDensity.current

    fun triggerBlend() {
        if (!triggered) {
            triggered = true
            fb?.success()
            onBlended()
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
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (blended) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        formatForStyle(syl.written, style),
                        fontFamily = fontForStyle(style),
                        fontSize = 84.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14532D),
                    )
                    Canvas(Modifier.width(140.dp).height(18.dp)) {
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
                    val tileSize = 96.dp
                    val maxTravelPx = with(density) { (maxWidth - tileSize - 16.dp).toPx().coerceAtLeast(1f) }
                    val targetOffsetPx = if (triggered) maxTravelPx else dragPx.coerceIn(0f, maxTravelPx)
                    val animatedOffset by animateDpAsState(
                        targetValue = with(density) { targetOffsetPx.toDp() },
                        animationSpec = if (animEnabled) spring() else tween(0),
                        label = "slideOffset",
                    )

                    // Rail de guidage horizontal
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 48.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFDCEEFF))
                            .clickable(role = Role.Button) { triggerBlend() },
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF60A5FA),
                        modifier = Modifier.align(Alignment.Center).size(38.dp).clickable { triggerBlend() },
                    )

                    // Voyelle cible à droite (touchable pour fusionner sans glisser)
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .size(tileSize)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFDBEAFE))
                            .border(4.dp, Color(0xFF0369A1), RoundedCornerShape(22.dp))
                            .clickable(role = Role.Button) { triggerBlend() }
                            .semantics { contentDescription = "Voyelle ${syl.vowelId}, touche pour fusionner" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            formatForStyle(syl.vowelId, style),
                            fontFamily = fontForStyle(style),
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0369A1),
                        )
                    }

                    // Consonne glissable (ou simple tap pour fusionner)
                    Box(
                        Modifier
                            .offset { IntOffset(animatedOffset.roundToPx(), 0) }
                            .size(tileSize)
                            .shadow(5.dp, RoundedCornerShape(22.dp))
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFFF9F1C))
                            .border(4.dp, Color(0xFFC2410C), RoundedCornerShape(22.dp))
                            .pointerInput(ex.id) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (dragPx >= maxTravelPx * 0.55f) triggerBlend()
                                        else dragPx = 0f
                                    },
                                    onHorizontalDrag = { change, amount ->
                                        change.consume()
                                        dragPx = (dragPx + amount).coerceIn(0f, maxTravelPx)
                                    },
                                )
                            }
                            .clickable(role = Role.Button) {
                                onPlaySound(syl.consonantId)
                                triggerBlend()
                            }
                            .semantics { contentDescription = "Glisse la lettre ${syl.consonantId} vers ${syl.vowelId}" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            formatForStyle(syl.consonantId, style),
                            fontFamily = fontForStyle(style),
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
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
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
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
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val compact = LocalCompactHeight.current
    val isSolved = session.feedback == FeedbackKind.CORRECT || session.revealCorrect
    val word = pictureWordId?.let { WordCatalog.byId[it] }
    val picRes = word?.let { PICTURE_RES[it.pictureKey] }

    // Compte combien d'occurrences de chaque tuile sont déjà posées pour griser proprement celles utilisées
    val usedCounts = remember(session.assembledTiles) {
        session.assembledTiles.groupingBy { it.lowercase() }.eachCount().toMutableMap()
    }

    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        if (picRes != null) {
            Box(
                Modifier
                    .size(if (compact) 110.dp else 184.dp)
                    .shadow(4.dp, RoundedCornerShape(KlemoRadius.Card))
                    .clip(RoundedCornerShape(KlemoRadius.Card))
                    .background(Color.White)
                    .border(4.dp, c.outline, RoundedCornerShape(KlemoRadius.Card))
                    .clickable(role = Role.Button, onClick = onLeoClick)
                    .semantics { contentDescription = "Touche pour réécouter le mot" }
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(picRes), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize(0.92f))
            }
        } else {
            LeoMascot(mood = mood, size = if (compact) 84.dp else 118.dp, onClick = onLeoClick)
        }

        // Emplacements cibles (toucher une case remplie la retire)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(expected.size) { idx ->
                val placed = session.assembledTiles.getOrNull(idx)
                val shape = RoundedCornerShape(20.dp)
                Box(
                    Modifier
                        .size(width = if (isSyllableWord) 108.dp else 88.dp, height = 84.dp)
                        .clip(shape)
                        .background(
                            when {
                                isSolved -> Color(0xFFDCFCE7)
                                placed != null -> Color.White
                                else -> Color(0xFFDCEEFF)
                            },
                        )
                        .border(
                            width = 4.dp,
                            color = when {
                                isSolved -> c.green
                                placed != null -> c.blue
                                else -> c.outline
                            },
                            shape = shape,
                        )
                        .clickable(enabled = placed != null && !isSolved, role = Role.Button) { onRemoveSlot(idx) }
                        .semantics {
                            contentDescription = if (placed != null) "Case ${idx + 1} : $placed. Touche pour retirer." else "Case ${idx + 1} vide"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (placed != null) {
                        Text(
                            formatForStyle(placed, style),
                            fontFamily = fontForStyle(style),
                            fontSize = if (isSyllableWord) 36.sp else 46.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSolved) Color(0xFF14532D) else c.text,
                        )
                    }
                }
            }
        }

        // Réserve de tuiles tactiles (≥ 72 dp de haut)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val remainingUsed = usedCounts.toMutableMap()
            pool.forEach { rawTile ->
                val key = rawTile.lowercase()
                val alreadyUsed = (remainingUsed[key] ?: 0) > 0
                if (alreadyUsed) {
                    remainingUsed[key] = (remainingUsed[key] ?: 1) - 1
                }
                val eliminated = rawTile in session.eliminatedIds
                val enabled = !alreadyUsed && !eliminated && !isSolved
                val shape = RoundedCornerShape(20.dp)
                Box(
                    Modifier
                        .size(width = if (isSyllableWord) 104.dp else 78.dp, height = 74.dp)
                        .alpha(if (eliminated) 0f else if (alreadyUsed) 0.28f else 1f)
                        .shadow(if (enabled) 4.dp else 0.dp, shape)
                        .clip(shape)
                        .background(Color.White)
                        .border(4.dp, if (enabled) c.select else c.outline, shape)
                        .clickable(enabled = enabled, role = Role.Button) { onTileTap(rawTile) }
                        .semantics { contentDescription = "Tuile $rawTile" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        formatForStyle(rawTile, style),
                        fontFamily = fontForStyle(style),
                        fontSize = if (isSyllableWord) 32.sp else 42.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.text,
                    )
                }
            }
        }
    }
}

@Composable
private fun WordMatchPictureLayout(
    ex: Exercise.WordMatchPicture,
    session: ExerciseSessionState,
    style: LetterStyle,
    onChoice: (String) -> Unit,
    onWordHintIfSolved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val twoPane = LocalIsTwoPane.current
    val word = WordCatalog.byId[ex.wordId] ?: return
    val revealOrSolved = session.feedback == FeedbackKind.CORRECT || session.revealCorrect

    val wordCard: @Composable (Modifier) -> Unit = { m ->
        val shape = RoundedCornerShape(KlemoRadius.Card)
        Box(
            m
                .shadow(5.dp, shape)
                .clip(shape)
                .background(if (revealOrSolved) Color(0xFFDCFCE7) else Color.White)
                .border(4.dp, if (revealOrSolved) c.green else c.outline, shape)
                .clickable(enabled = revealOrSolved, role = Role.Button, onClick = onWordHintIfSolved)
                .padding(horizontal = 18.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            SyllableWordDisplay(
                word = word,
                style = style,
                fontSize = 48.sp,
                showArcs = true,
                showArticle = true,
                revealToTalkBack = revealOrSolved,
            )
        }
    }

    val photos: @Composable (Modifier) -> Unit = { m ->
        Row(m, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ex.choiceWordIds.forEach { wid ->
                PhotoChoiceCard(
                    wordId = wid,
                    highlighted = wid == ex.wordId && revealOrSolved,
                    eliminated = wid in session.eliminatedIds,
                    revealLabel = revealOrSolved,
                    onClick = { onChoice(wid) },
                    modifier = Modifier.weight(1f).aspectRatio(0.95f),
                )
            }
        }
    }

    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            wordCard(Modifier.weight(0.95f).fillMaxHeight(0.75f))
            photos(Modifier.weight(1.25f))
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            wordCard(Modifier.fillMaxWidth())
            photos(Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CelebrationContent(
    state: Step1UiState,
    session: ExerciseSessionState,
    onHome: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.Card)

    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        LeoMascot(mood = LeoMood.CELEBRATING, size = 140.dp)

        // Trousseau visuel des clés travaillées pendant la séance
        val practiced = session.practicedGraphemes.ifEmpty { session.newlyMasteredGraphemes }.sorted()
        Column(
            Modifier
                .fillMaxWidth()
                .shadow(5.dp, shape)
                .clip(shape)
                .background(Color.White)
                .border(4.dp, c.gold, shape)
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = c.gold, modifier = Modifier.size(44.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (gid in practiced) {
                    val isNew = gid in session.newlyMasteredGraphemes
                    val mastered = isNew || state.graphemeStates[gid]?.let { SpacedReview.isMastered(it) } == true
                    Box(
                        Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(if (mastered) Color(0xFFFEF3C7) else c.bg)
                            .border(3.dp, if (mastered) c.gold else c.outline, CircleShape)
                            .semantics {
                                contentDescription = if (isNew) "Nouvelle clé gagnée : $gid" else "Son travaillé : $gid"
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            formatForStyle(gid, state.letterStyle),
                            fontFamily = fontForStyle(state.letterStyle),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (mastered) c.goldText else c.text,
                        )
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            KlemoPillButton(
                label = "",
                colors = KlemoBlue,
                onClick = onHome,
                modifier = Modifier.weight(1f),
                height = 68.dp,
                icon = Icons.Rounded.Home,
                contentDescription = "Retour aux premières clés",
            )
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onReplay,
                modifier = Modifier.weight(1f),
                height = 68.dp,
                icon = Icons.Rounded.PlayArrow,
                contentDescription = "Rejouer une séance",
            )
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

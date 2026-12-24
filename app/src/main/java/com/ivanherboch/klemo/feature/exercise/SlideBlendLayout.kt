package com.ivanherboch.klemo.feature.exercise

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.CheckBadge
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoConsonant
import com.ivanherboch.klemo.ui.KEY_DEPTH
import com.ivanherboch.klemo.ui.KlemoSpeakBg
import com.ivanherboch.klemo.ui.KlemoSuccessBg
import com.ivanherboch.klemo.ui.KlemoVowelBg
import com.ivanherboch.klemo.ui.KlemoVowelInk
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import com.ivanherboch.klemo.ui.rememberIdle

/** Hésitation devant un exercice à geste avant que la main ne montre le mouvement. */
private const val GESTURE_HINT_MS = 2_500L

/** Part du chemin à partir de laquelle les deux sons fusionnent, sans devoir relever le doigt. */
private const val BLEND_AT = 0.78f

private const val AUTO_SLIDE_MS = 560

/** Glissement de la consonne vers la voyelle : par le doigt, ou tout seul après un appui ou un geste interrompu. */
@Stable
private class SlideState {
    /** Position du doigt, en pixels depuis la gauche du chemin. */
    var dragPx by mutableFloatStateOf(0f)
    var dragging by mutableStateOf(false)
    var merged by mutableStateOf(false)

    /** Le glissement se termine tout seul, depuis [autoStart] (fraction du chemin déjà parcourue). */
    var autoSliding by mutableStateOf(false)
        private set
    var autoStart = 0f
        private set
    val auto = Animatable(0f)

    val waiting: Boolean get() = !merged && !autoSliding

    fun slideAlone(from: Float = 0f) {
        if (!waiting) return
        autoStart = from
        autoSliding = true
    }
}

/** « Fais glisser la lettre orange ! » : la consonne rejoint la voyelle et la syllabe apparaît. */
@Composable
internal fun SlideBlendLayout(
    ex: Exercise.SyllableSlideBlend,
    mood: LeoMood,
    blended: Boolean,
    style: LetterStyle,
    onLeoClick: () -> Unit,
    onPlayPiece: (String) -> Unit,
    onBlended: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val animations = rememberAnimationsEnabled()
    val slide = remember(ex.id) { SlideState().apply { merged = blended } }

    fun merge() {
        if (slide.merged) return
        slide.merged = true
        fb?.success()
        onBlended()
    }

    LaunchedEffect(ex.id, slide.autoSliding) {
        if (slide.autoSliding && !slide.merged) {
            // Un glissement commencé se termine tout seul, depuis l'endroit où le doigt a lâché.
            slide.auto.snapTo(slide.autoStart)
            if (slide.autoStart == 0f) onPlayPiece(ex.syllable.consonantId)
            slide.auto.animateTo(1f, tween(if (animations) AUTO_SLIDE_MS else 0))
            merge()
        }
    }

    LeoStage(
        mood = mood,
        onLeoClick = onLeoClick,
        sideLeo = adaptive(phone = 128.dp, tablet = 172.dp),
        topLeo = adaptive(phone = 128.dp, tablet = 172.dp),
        topArrangement = Arrangement.spacedBy(adaptive(phone = 24.dp, tablet = 32.dp), Alignment.CenterVertically),
        fill = false,
        modifier = modifier,
    ) { m ->
        Box(m, contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .widthIn(max = adaptive(phone = 640.dp, tablet = 780.dp))
                    .fillMaxWidth()
                    .height(adaptive(phone = 210.dp, tablet = 250.dp))
                    .answer(LocalAnswersOpen.current || blended)
                    .card(if (blended) KlemoSuccessBg else Color.White, ring = c.green.takeIf { blended })
                    .then(if (blended) Modifier.clickable(role = Role.Button) { onLeoClick() } else Modifier)
                    .padding(adaptive(phone = 20.dp, tablet = 28.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (blended) {
                    BlendedSyllable(ex.syllable, style)
                } else {
                    SlideTrack(ex, slide, style, onPlayPiece, onMerge = ::merge)
                }
            }
        }
    }
}

/** Les deux sons réunis, reliés par un arc : la syllabe est lue. */
@Composable
private fun BlendedSyllable(syllable: SyllableOption, style: LetterStyle) {
    val c = LocalKlemo.current
    val fontSize = if (syllable.written.length >= 4) adaptive(phone = 64.sp, tablet = 76.sp) else adaptive(phone = 80.sp, tablet = 96.sp)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LearningText(Progression.displayToken(syllable.consonantId), style, fontSize)
            LearningText(Progression.displayToken(syllable.vowelId), style, fontSize, color = c.blue)
        }
        Canvas(Modifier.width(adaptive(phone = 150.dp, tablet = 190.dp)).height(18.dp)) {
            val stroke = 5.dp.toPx()
            val path = Path().apply {
                moveTo(stroke, stroke)
                quadraticTo(size.width / 2f, size.height * 1.4f, size.width - stroke, stroke)
            }
            drawPath(path, c.green, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        CheckBadge()
    }
}

/** Chemin fléché entre la consonne à glisser et la voyelle ; un simple appui n'importe où lance le glissement. */
@Composable
private fun SlideTrack(
    ex: Exercise.SyllableSlideBlend,
    slide: SlideState,
    style: LetterStyle,
    onPlayPiece: (String) -> Unit,
    onMerge: () -> Unit,
) {
    val open = LocalAnswersOpen.current
    val canStart by rememberUpdatedState(open)
    val density = LocalDensity.current
    val animations = rememberAnimationsEnabled()
    val consonant = Progression.displayToken(ex.syllable.consonantId)
    val vowel = Progression.displayToken(ex.syllable.vowelId)
    val tileHeight = adaptive(phone = 96.dp, tablet = 118.dp)
    val tileWidth = if (consonant.length >= 3 || vowel.length >= 3) adaptive(phone = 114.dp, tablet = 142.dp) else adaptive(phone = 96.dp, tablet = 118.dp)
    val showHand = rememberIdle(ex.id to slide.dragging, GESTURE_HINT_MS, enabled = open && slide.waiting && !slide.dragging)

    BoxWithConstraints(
        Modifier.fillMaxWidth().height(adaptive(phone = 120.dp, tablet = 144.dp)),
        contentAlignment = Alignment.CenterStart,
    ) {
        val travelPx = with(density) { (maxWidth - tileWidth - 16.dp).toPx().coerceAtLeast(1f) }
        val targetPx = when {
            slide.merged -> travelPx
            slide.autoSliding -> travelPx * slide.auto.value
            else -> slide.dragPx.coerceIn(0f, travelPx)
        }
        val offset by animateDpAsState(
            targetValue = with(density) { targetPx.toDp() },
            animationSpec = if (animations && !slide.autoSliding) spring() else tween(0),
            label = "slideOffset",
        )
        val finishSlide: () -> Unit = {
            if (slide.dragging) {
                slide.dragging = false
                slide.slideAlone(from = (slide.dragPx / travelPx).coerceIn(0f, 1f))
            }
        }

        // Rail de guidage avec ses flèches
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 48.dp)
                .height(adaptive(phone = 16.dp, tablet = 20.dp))
                .clip(PillShape)
                .background(KlemoSpeakBg)
                .clickable(enabled = open, role = Role.Button) { slide.slideAlone() },
        )
        Row(
            Modifier.align(Alignment.Center).clickable(enabled = open) { slide.slideAlone() },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { index ->
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = KlemoBlue.copy(alpha = 0.35f + index * 0.3f),
                    modifier = Modifier.size(adaptive(phone = 28.dp, tablet = 34.dp)),
                )
            }
        }

        SoundTile(
            text = vowel,
            style = style,
            ink = KlemoVowelInk,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .widthIn(min = tileWidth)
                .height(tileHeight)
                .card(KlemoVowelBg, shape = SoundTileShape)
                .clickable(enabled = open, role = Role.Button) { slide.slideAlone() }
                .padding(horizontal = 12.dp)
                .semantics { contentDescription = "Son $vowel, touche pour fusionner" },
        )

        SoundTile(
            text = consonant,
            style = style,
            ink = Color.White,
            modifier = Modifier
                .offset { IntOffset(offset.roundToPx(), 0) }
                .widthIn(min = tileWidth)
                .height(tileHeight)
                .card(KlemoConsonant, shape = SoundTileShape, depth = KEY_DEPTH)
                .pointerInput(ex.id) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            if (canStart && slide.waiting) {
                                slide.dragging = true
                                onPlayPiece(ex.syllable.consonantId)
                            }
                        },
                        onDragCancel = finishSlide,
                        onDragEnd = finishSlide,
                        onHorizontalDrag = { change, amount ->
                            if (slide.dragging && slide.waiting) {
                                change.consume()
                                slide.dragPx = (slide.dragPx + amount).coerceIn(0f, travelPx)
                                if (slide.dragPx >= travelPx * BLEND_AT) onMerge()
                            }
                        },
                    )
                }
                .clickable(enabled = open, role = Role.Button) { slide.slideAlone() }
                .padding(horizontal = 12.dp)
                .semantics { contentDescription = "Glisse $consonant vers $vowel" },
        )
        if (showHand) {
            HandHint(
                Modifier.align(Alignment.BottomStart).offset(x = tileWidth / 2, y = 14.dp),
                size = adaptive(phone = 64.dp, tablet = 76.dp),
                travel = with(density) { travelPx.toDp() },
            )
        }
    }
}

private val SoundTileShape = RoundedCornerShape(28.dp)

@Composable
private fun SoundTile(text: String, style: LetterStyle, ink: Color, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        val fontSize = when {
            text.length >= 3 -> adaptive(phone = 34.sp, tablet = 44.sp)
            text.length == 2 -> adaptive(phone = 42.sp, tablet = 52.sp)
            else -> adaptive(phone = 54.sp, tablet = 64.sp)
        }
        LearningText(text, style, fontSize, color = ink, maxLines = 1)
    }
}

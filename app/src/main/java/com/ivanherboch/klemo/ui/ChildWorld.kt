package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.icons.VolumeOff
import com.ivanherboch.klemo.ui.icons.VolumeUp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Décor illustré commun à toute la zone enfant (monde de Léo) : ciel dégradé doux, soleil chaleureux,
 * nuages blancs dodus et collines vert printemps. Les animations sont strictement désactivées si le
 * système les coupe (« Supprimer les animations »).
 */
@Composable
fun SunnyMeadowBackdrop(modifier: Modifier = Modifier) {
    val animate = rememberAnimationsEnabled()
    val driftPhase = if (animate) {
        val transition = rememberInfiniteTransition(label = "skyClouds")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "cloudPhase",
        ).value
    } else 0f

    Canvas(modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFFC2EAFF),
                0.42f to Color(0xFFEAF7FF),
                0.68f to Color(0xFFFFFCEB),
                1f to Color(0xFFDFF7D0),
            ),
        )

        val sunCenter = Offset(w * 0.88f, h * 0.08f)
        val sunBaseR = minOf(w, h) * 0.16f
        drawCircle(color = Color(0x44FFF3B0), radius = sunBaseR * 1.45f, center = sunCenter)
        drawCircle(color = Color(0x66FFE57F), radius = sunBaseR * 0.92f, center = sunCenter)
        drawCircle(color = Color(0x88FFE066), radius = sunBaseR * 0.56f, center = sunCenter)

        val shift = sin(driftPhase * 2f * PI.toFloat()) * (w * 0.025f)
        fun drawCloud(cx: Float, cy: Float, scale: Float, alpha: Float = 0.78f) {
            val col = Color.White.copy(alpha = alpha)
            val cw = 68f * scale
            val ch = 22f * scale
            drawRoundRect(
                color = col,
                topLeft = Offset(cx - cw / 2f, cy - ch * 0.35f),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(ch / 2f, ch / 2f),
            )
            drawCircle(color = col, radius = 16f * scale, center = Offset(cx - 18f * scale, cy - 6f * scale))
            drawCircle(color = col, radius = 22f * scale, center = Offset(cx + 2f * scale, cy - 12f * scale))
            drawCircle(color = col, radius = 14f * scale, center = Offset(cx + 22f * scale, cy - 5f * scale))
        }
        val cloudUnit = (minOf(w, h) / 360f).coerceIn(0.8f, 1.8f)
        drawCloud(w * 0.18f + shift, h * 0.16f, 1.05f * cloudUnit, 0.74f)
        drawCloud(w * 0.72f - shift * 0.8f, h * 0.24f, 0.88f * cloudUnit, 0.68f)
        drawCloud(w * 0.44f + shift * 0.5f, h * 0.11f, 0.65f * cloudUnit, 0.56f)

        val backHill = Path().apply {
            moveTo(0f, h * 0.76f)
            quadraticTo(w * 0.28f, h * 0.67f, w * 0.58f, h * 0.74f)
            quadraticTo(w * 0.84f, h * 0.79f, w, h * 0.71f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backHill, color = Color(0xFFC2F2B0))

        val frontHill = Path().apply {
            moveTo(0f, h * 0.82f)
            quadraticTo(w * 0.34f, h * 0.78f, w * 0.66f, h * 0.84f)
            quadraticTo(w * 0.86f, h * 0.88f, w, h * 0.80f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(frontHill, color = Color(0xFF9AE289))

        val flowers = listOf(
            Triple(0.08f, 0.86f, Color(0xFFFFFFFF)),
            Triple(0.22f, 0.92f, Color(0xFFFEF08A)),
            Triple(0.46f, 0.89f, Color(0xFFFFFFFF)),
            Triple(0.74f, 0.91f, Color(0xFFFEF08A)),
            Triple(0.91f, 0.85f, Color(0xFFFFFFFF)),
            Triple(0.32f, 0.78f, Color(0xFFFFFFFF)),
            Triple(0.84f, 0.77f, Color(0xFFFEF08A)),
        )
        val dotR = 3.5f * cloudUnit
        for ((fx, fy, col) in flowers) {
            drawCircle(color = col.copy(alpha = 0.85f), radius = dotR, center = Offset(w * fx, h * fy))
        }
    }
}

/** Gros bouton « Réécouter » (64 dp, 72 dp sur tablette) commun à toute la zone enfant ; passe en corail muet si le volume média est à 0. */
@Composable
fun ChildRepeatButton(
    mediaVolumeZero: Boolean,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tablet = LocalIsTablet.current
    val btnSize = if (tablet) 72.dp else 64.dp
    KlemoPillButton(
        label = "",
        colors = if (mediaVolumeZero) KlemoCoral else KlemoBlue,
        onClick = onRepeat,
        modifier = modifier.size(btnSize),
        height = btnSize,
        icon = if (mediaVolumeZero) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
        iconSize = if (tablet) 38.dp else 34.dp,
        contentDescription = if (mediaVolumeZero) {
            "Le volume du téléphone est à zéro, touche pour réécouter"
        } else {
            "Réécouter"
        },
    )
}

/**
 * Scène héros libre : Léo le renardeau directement dans le ciel/pré + gros bouton vert 3D Jouer.
 * [showHand] : une main montre où appuyer quand l'enfant hésite.
 */
@Composable
fun HeroLeoPlayStage(
    speaking: Boolean,
    stacked: Boolean,
    compact: Boolean,
    onLeoClick: () -> Unit,
    onQuickPlay: () -> Unit,
    modifier: Modifier = Modifier,
    leoSizeOverride: Dp? = null,
    playHeightOverride: Dp? = null,
    playContentDescription: String = "Jouer tout de suite avec Léo",
    showHand: Boolean = false,
) {
    val tablet = LocalIsTablet.current
    val animate = rememberAnimationsEnabled()
    val bobOffsetY = if (animate) {
        val transition = rememberInfiniteTransition(label = "leoFloat")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "leoBob",
        ).value.let { phase -> sin(phase * 2f * PI.toFloat()) * 3f }
    } else 0f

    val leoSize = leoSizeOverride ?: when {
        compact -> 112.dp
        tablet && stacked -> 224.dp
        tablet -> 152.dp
        stacked -> 184.dp
        else -> 124.dp
    }
    val playHeight = playHeightOverride ?: when {
        compact -> 72.dp
        tablet && stacked -> 108.dp
        tablet -> 104.dp
        stacked -> 92.dp
        else -> 96.dp
    }

    val leoNode: @Composable () -> Unit = {
        Box(
            Modifier.size(width = leoSize, height = leoSize + 8.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                Modifier
                    .padding(bottom = 2.dp)
                    .size(width = leoSize * 0.64f, height = 14.dp)
                    .clip(CircleShape)
                    .background(Color(0x221F3B57)),
            )
            LeoMascot(
                mood = if (speaking) LeoMood.SPEAKING else LeoMood.IDLE,
                size = leoSize,
                showSpeakCue = false,
                onClick = onLeoClick,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer { translationY = bobOffsetY.dp.toPx() },
            )
        }
    }

    if (stacked) {
        Column(
            modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 18.dp, Alignment.CenterVertically),
        ) {
            leoNode()
            HeroPlayButton(
                height = playHeight,
                onClick = onQuickPlay,
                contentDescription = playContentDescription,
                modifier = Modifier.fillMaxWidth(0.96f),
                inviting = true,
                showHand = showHand,
            )
        }
    } else {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (tablet) 28.dp else 12.dp, Alignment.CenterHorizontally),
        ) {
            leoNode()
            HeroPlayButton(
                height = playHeight,
                onClick = onQuickPlay,
                contentDescription = playContentDescription,
                modifier = if (tablet) Modifier.width(400.dp) else Modifier.weight(1f),
                inviting = true,
                showHand = showHand,
            )
        }
    }
}

/**
 * Gros bouton pilule vert 3D brillant avec triangle Play et petite étoile dorée.
 * [inviting] : il « respire » doucement, c'est l'action à faire. [showHand] : la main le montre.
 */
@Composable
fun HeroPlayButton(
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Jouer tout de suite avec Léo",
    inviting: Boolean = false,
    showHand: Boolean = false,
) {
    val fb = LocalFeedback.current
    val animations = rememberAnimationsEnabled()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = 7.dp
    val targetSink = if (pressed) depth else 0.dp
    val sink by animateDpAsState(
        targetValue = targetSink,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "heroPlaySink",
    )
    val effectiveSink = if (animations) sink else targetSink
    val pill = RoundedCornerShape(50)
    val breath = if (animations && inviting) {
        rememberInfiniteTransition(label = "playBreath").animateFloat(
            initialValue = 1f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(1_100), RepeatMode.Reverse),
            label = "playBreathScale",
        )
    } else null

    Box(
        modifier
            .height(height)
            .graphicsLayer {
                val s = if (pressed) 1f else breath?.value ?: 1f
                scaleX = s
                scaleY = s
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = depth)
                .shadow(4.dp, pill)
                .clip(pill)
                .background(KlemoGreen.second),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(height - depth)
                .offset(y = effectiveSink)
                .clip(pill)
                .background(KlemoGreen.first)
                .clickable(
                    interactionSource = source,
                    indication = ripple(color = Color.White),
                    role = Role.Button,
                ) {
                    fb?.key()
                    onClick()
                }
                .semantics { this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 18.dp, vertical = 5.dp)
                    .fillMaxWidth()
                    .height((height - depth) * 0.34f)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.22f)),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (height <= 60.dp) 38.dp else height * 0.62f),
                )
                Icon(
                    Icons.Rounded.Star,
                    contentDescription = null,
                    tint = Color(0xFFFDE047),
                    modifier = Modifier.size(if (height <= 60.dp) 20.dp else height * 0.32f),
                )
            }
        }
        if (showHand) {
            HandHint(
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(x = 26.dp, y = 30.dp),
                size = 64.dp,
            )
        }
    }
}

/** Carte-jouet 3D tactile : coins 28 dp, dégradé lumineux, reflet haut et tranche basse de 6–7 dp qui s'enfonce. */
@Composable
fun PlayfulToyCard(
    topBg: Color,
    bottomBg: Color,
    borderColor: Color,
    edgeColor: Color,
    contentDescription: String,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeDot: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tablet = LocalIsTablet.current
    val fb = LocalFeedback.current
    val animations = rememberAnimationsEnabled()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = when {
        compact -> 6.dp
        tablet -> 8.dp
        else -> 7.dp
    }
    val targetSink = if (pressed) depth else 0.dp
    val sink by animateDpAsState(
        targetValue = targetSink,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "toyCardSink",
    )
    val effectiveSink = if (animations) sink else targetSink
    val shape = RoundedCornerShape(if (tablet) 32.dp else 28.dp)

    Box(modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = depth)
                .shadow(if (pressed) 1.dp else 4.dp, shape)
                .clip(shape)
                .background(edgeColor),
        )
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = depth)
                .offset(y = effectiveSink)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(topBg, bottomBg)))
                .border(if (tablet) 3.5.dp else 3.dp, borderColor, shape)
                .clickable(
                    interactionSource = source,
                    indication = ripple(color = Color.White),
                    role = Role.Button,
                ) {
                    fb?.key()
                    onClick()
                }
                .semantics { this.contentDescription = contentDescription },
        ) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .height(if (tablet) 18.dp else 14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.50f)),
            )
            content()
            if (badgeDot) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF9F1C))
                        .border(2.dp, Color.White, CircleShape),
                )
            }
        }
    }
}

/** Deux petits blocs-wagons collés ensemble (sans aucune flèche mathématique sèche). */
@Composable
fun SyllableWagonsBadge(
    left: String,
    right: String,
    style: LetterStyle,
    compact: Boolean,
) {
    val tablet = LocalIsTablet.current && !compact
    val textSize = when {
        compact && (left.length >= 2 || right.length >= 2) -> 18.sp
        compact -> 22.sp
        tablet && (left.length >= 2 || right.length >= 2) -> 28.sp
        tablet -> 34.sp
        left.length >= 2 || right.length >= 2 -> 22.sp
        else -> 26.sp
    }
    Row(
        Modifier
            .shadow(2.dp, RoundedCornerShape(if (tablet) 18.dp else 14.dp))
            .clip(RoundedCornerShape(if (tablet) 18.dp else 14.dp))
            .background(Color.White)
            .border(if (tablet) 2.5.dp else 2.dp, Color(0xFF34D399), RoundedCornerShape(if (tablet) 18.dp else 14.dp))
            .padding(horizontal = if (tablet) 6.dp else 4.dp, vertical = if (tablet) 6.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (tablet) 5.dp else 3.dp),
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                .background(Color(0xFFDBEAFE))
                .padding(horizontal = if (compact) 8.dp else if (tablet) 16.dp else 11.dp, vertical = if (compact) 3.dp else if (tablet) 6.dp else 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                formatForStyle(left, style),
                fontFamily = fontForStyle(style),
                fontSize = textSize,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E3A8A),
                maxLines = 1,
            )
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 12.dp, bottomEnd = 12.dp))
                .background(Color(0xFFFEF3C7))
                .padding(horizontal = if (compact) 8.dp else if (tablet) 16.dp else 11.dp, vertical = if (compact) 3.dp else if (tablet) 6.dp else 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                formatForStyle(right, style),
                fontFamily = fontForStyle(style),
                fontSize = textSize,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF78350F),
                maxLines = 1,
            )
        }
    }
}

/** Capsule blanche affichant le mot-aperçu syllabé en deux teintes contrastées. */
@Composable
fun WordCapsuleBadge(
    syllables: List<String>,
    style: LetterStyle,
    compact: Boolean,
) {
    val tablet = LocalIsTablet.current && !compact
    Row(
        Modifier
            .shadow(2.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .border(if (tablet) 2.5.dp else 2.dp, Color(0xFFFB923C), RoundedCornerShape(50))
            .padding(horizontal = if (compact) 10.dp else if (tablet) 20.dp else 14.dp, vertical = if (compact) 4.dp else if (tablet) 8.dp else 6.dp),
        horizontalArrangement = Arrangement.spacedBy(if (tablet) 5.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        syllables.forEachIndexed { idx, s ->
            Text(
                formatForStyle(s, style),
                fontFamily = fontForStyle(style),
                fontSize = when {
                    compact -> 18.sp
                    tablet && syllables.size >= 3 -> 26.sp
                    tablet -> 30.sp
                    syllables.size >= 3 -> 19.sp
                    else -> 23.sp
                },
                fontWeight = FontWeight.Bold,
                color = if (idx % 2 == 0) Color(0xFF1F3B57) else Color(0xFF0369A1),
                maxLines = 1,
            )
        }
    }
}

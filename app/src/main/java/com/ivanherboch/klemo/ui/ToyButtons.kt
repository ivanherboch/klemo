package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.ui.icons.VolumeOff
import com.ivanherboch.klemo.ui.icons.VolumeUp

/**
 * Bouton pilule 3D Klémo (repris de KidButton dans ChessDuck) : face colorée sur une tranche basse
 * plus sombre de 6 dp ; la face s'enfonce à l'appui avec un ressort raide (instantané si les
 * animations sont désactivées dans Android). Contenu blanc, retour haptique.
 */
@Composable
fun KlemoPillButton(
    colors: Pair<Color, Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    enabled: Boolean = true,
    height: Dp = 54.dp,
    maxSize: TextUnit = 17.sp,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    iconRotation: Float = 0f,
    iconSize: Dp = if (label.isEmpty()) 34.dp else 22.dp,
) {
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = 6.dp
    val sink = rememberSink(pressed && enabled, depth)
    val face = if (enabled) colors.first else KlemoPillDisabledFace
    val edge = if (enabled) colors.second else KlemoPillDisabledEdge
    val ink = if (enabled) Color.White else KlemoPillDisabledInk
    Box(modifier.heightIn(min = height).height(height)) {
        Box(Modifier.fillMaxSize().toyEdge(depth, PillShape, edge))
        Box(
            Modifier
                .fillMaxWidth()
                .height(height - depth)
                .offset(y = sink)
                .clip(PillShape)
                .background(face)
                .clickable(
                    interactionSource = source,
                    indication = ripple(color = Color.White),
                    enabled = enabled,
                    role = Role.Button,
                ) { fb?.key(); onClick() }
                .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
                .padding(horizontal = if (label.isEmpty()) 6.dp else 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (icon != null) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(iconSize).graphicsLayer { rotationZ = iconRotation },
                    )
                }
                if (label.isNotEmpty()) {
                    AutoText(
                        label,
                        color = ink,
                        maxSize = maxSize,
                        minSize = 12.sp,
                        weight = FontWeight.Bold,
                        align = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(start = if (icon != null) 6.dp else 0.dp),
                    )
                }
            }
        }
    }
}

/**
 * Bouton retour discret de la zone enfant (64 dp) : cercle blanc à bordure douce,
 * volontairement en retrait visuel pour éviter les sorties accidentelles en plein jeu.
 */
@Composable
fun ChildBackButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    Box(
        modifier
            .size(adaptive(phone = 64.dp, tablet = 72.dp))
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(c.surface)
            .border(adaptive(phone = 2.5.dp, tablet = 3.dp), c.outlineStrong, CircleShape)
            .clickable(role = Role.Button, indication = ripple(bounded = true), interactionSource = null) {
                fb?.key()
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = c.muted,
            modifier = Modifier.size(adaptive(phone = 30.dp, tablet = 34.dp)),
        )
    }
}

/** Gros bouton « Réécouter » (64 dp, 72 dp sur tablette) commun à toute la zone enfant ; passe en corail muet si le volume média est à 0. */
@Composable
fun ChildRepeatButton(
    mediaVolumeZero: Boolean,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val btnSize = adaptive(phone = 64.dp, tablet = 72.dp)
    KlemoPillButton(
        colors = if (mediaVolumeZero) KlemoCoral else KlemoBlue,
        onClick = onRepeat,
        modifier = modifier.size(btnSize),
        height = btnSize,
        icon = if (mediaVolumeZero) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
        iconSize = adaptive(phone = 34.dp, tablet = 38.dp),
        contentDescription = if (mediaVolumeZero) {
            "Le volume du téléphone est à zéro, touche pour réécouter"
        } else {
            "Réécouter"
        },
    )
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
    val sink = rememberSink(pressed, depth)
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
        Box(Modifier.fillMaxSize().toyEdge(depth, PillShape, KlemoGreen.second, elevation = 4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(height - depth)
                .offset(y = sink)
                .clip(PillShape)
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
                    .clip(PillShape)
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

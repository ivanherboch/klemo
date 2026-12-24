package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

/** Bouton pilule : une touche épaisse et une grosse icône blanche, ou un libellé pour les parents. Il s'écrase sous le doigt. */
@Composable
fun KlemoPillButton(
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    enabled: Boolean = true,
    height: Dp = 54.dp,
    maxSize: TextUnit = 17.sp,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    iconSize: Dp = if (label.isEmpty()) 34.dp else 22.dp,
) {
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    val ink = if (enabled) Color.White else KlemoPillDisabledInk
    Row(
        modifier
            .height(height)
            .squish(source, enabled)
            .then(if (enabled) Modifier.thick(PillShape, if (height < 60.dp) 4.dp else KEY_DEPTH, edgeOf(color)) else Modifier)
            .clip(PillShape)
            .background(faceOf(if (enabled) color else KlemoPillDisabledFace))
            .clickable(
                interactionSource = source,
                indication = ripple(color = Color.White),
                enabled = enabled,
                role = Role.Button,
            ) {
                fb?.key()
                onClick()
            }
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .padding(horizontal = if (label.isEmpty()) 6.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(iconSize))
        if (label.isNotEmpty()) {
            AutoText(
                label,
                color = ink,
                maxSize = maxSize,
                minSize = 12.sp,
                weight = FontWeight.SemiBold,
                align = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.padding(start = if (icon != null) 6.dp else 0.dp),
            )
        }
    }
}

/**
 * Bouton retour de la zone enfant (64 dp) : cercle blanc sans couleur vive,
 * volontairement en retrait pour éviter les sorties accidentelles en plein jeu.
 */
@Composable
fun ChildBackButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    ToyKey(
        contentDescription = contentDescription,
        onClick = onClick,
        shape = CircleShape,
        modifier = modifier.size(adaptive(phone = 64.dp, tablet = 72.dp)),
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = LocalKlemo.current.text,
            modifier = Modifier.size(adaptive(phone = 32.dp, tablet = 36.dp)),
        )
    }
}

/** « Jouer », au milieu de la barre haute : on joue avec ce qu'on vient de regarder. */
@Composable
fun PlayPill(contentDescription: String, onClick: () -> Unit) = KlemoPillButton(
    color = KlemoGreen,
    onClick = onClick,
    modifier = Modifier.width(adaptive(phone = 124.dp, tablet = 156.dp)),
    height = adaptive(phone = 56.dp, tablet = 68.dp),
    icon = Icons.Rounded.PlayArrow,
    iconSize = adaptive(phone = 34.dp, tablet = 40.dp),
    contentDescription = contentDescription,
)

/** Gros bouton « Réécouter » (64 dp, 72 dp sur tablette) commun à toute la zone enfant ; passe en corail muet si le volume média est à 0. */
@Composable
fun ChildRepeatButton(
    mediaVolumeZero: Boolean,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val btnSize = adaptive(phone = 64.dp, tablet = 72.dp)
    KlemoPillButton(
        color = if (mediaVolumeZero) KlemoCoral else KlemoBlue,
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
 * Le grand bouton vert « Jouer » : la plus grosse touche de l'écran, un triangle blanc et rien d'autre.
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
    val breath = if (rememberAnimationsEnabled() && inviting) {
        rememberInfiniteTransition(label = "playBreath").animateFloat(
            initialValue = 1f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(tween(1_100), RepeatMode.Reverse),
            label = "playBreathScale",
        )
    } else {
        null
    }
    Box(modifier.height(height)) {
        ToyKey(
            contentDescription = contentDescription,
            onClick = onClick,
            color = KlemoGreen,
            shape = PillShape,
            rippleColor = Color.White,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = breath?.value ?: 1f
                scaleY = breath?.value ?: 1f
            },
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(height * 0.72f),
            )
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

package com.ivanherboch.klemo.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.AVATAR_RES
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.adaptive
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Durée d'appui sur le cadenas : naturelle pour un adulte, trop longue pour un appui d'enfant. */
internal const val PARENT_HOLD_MS = 2_000L

/** Temps d'affichage du mode d'emploi du cadenas après un appui court. */
private const val PARENT_HELP_MS = 4_000L

private val UpdateDot = Color(0xFF22C55E)

/** Barre de l'accueil : cadenas des parents · qui joue · Réécouter. */
@Composable
internal fun MenuTopBar(
    state: ChildHomeState,
    hasUpdateAvailable: Boolean,
    onOpenMenu: () -> Unit,
    onParentLockTap: () -> Unit,
    onRepeat: () -> Unit,
) {
    var lockTaps by remember { mutableIntStateOf(0) }
    var showParentHelp by remember { mutableStateOf(false) }
    LaunchedEffect(lockTaps) {
        if (lockTaps > 0) {
            showParentHelp = true
            delay(PARENT_HELP_MS)
            showParentHelp = false
        }
    }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ParentLockButton(
            hasUpdateAvailable = hasUpdateAvailable,
            onShortTap = {
                lockTaps++
                onParentLockTap()
            },
            onOpen = onOpenMenu,
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            IdentityPill(
                profile = state.activeProfile,
                parentMessage = when {
                    showParentHelp -> "Parents : gardez le doigt sur le cadenas"
                    state.offlineFrenchAvailable == false -> "Parents : voix française à installer"
                    else -> null
                },
            )
        }
        ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = onRepeat)
    }
}

/**
 * Identité statique légère : ne change jamais de profil au simple tap enfant.
 * [parentMessage], écrit, la remplace quand il faut dire quelque chose à l'adulte.
 */
@Composable
private fun IdentityPill(profile: ChildProfile?, parentMessage: String?) {
    val c = LocalKlemo.current
    Row(
        Modifier
            .clip(PillShape)
            .background(Color.White.copy(alpha = 0.90f))
            .border(adaptive(phone = 2.dp, tablet = 2.5.dp), c.outline.copy(alpha = 0.8f), PillShape)
            .padding(horizontal = adaptive(phone = 12.dp, tablet = 16.dp), vertical = adaptive(phone = 6.dp, tablet = 8.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (parentMessage != null) {
            Text(
                parentMessage,
                color = c.text,
                fontSize = adaptive(phone = 14.sp, tablet = 18.sp),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            return@Row
        }
        val avatar = profile?.let { AVATAR_RES[it.avatarId] }
        if (avatar != null) {
            Image(
                painterResource(avatar),
                contentDescription = profile.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(adaptive(phone = 32.dp, tablet = 40.dp))
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.5.dp, c.outline, CircleShape),
            )
            Spacer(Modifier.width(adaptive(phone = 6.dp, tablet = 10.dp)))
        }
        Text(
            "Klémo",
            color = c.text,
            fontSize = adaptive(phone = 20.sp, tablet = 24.sp),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/**
 * Cadenas des parents (mise à jour directe GitHub + Espace parents) : il faut le garder appuyé
 * [PARENT_HOLD_MS] ; un anneau se remplit pendant l'appui. TalkBack l'ouvre par un double appui, sans maintien
 * (la question écrite protège toujours l'entrée).
 */
@Composable
private fun ParentLockButton(hasUpdateAvailable: Boolean, onShortTap: () -> Unit, onOpen: () -> Unit) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val currentShortTap by rememberUpdatedState(onShortTap)
    val currentOpen by rememberUpdatedState(onOpen)
    var holding by remember { mutableStateOf(false) }
    val ring = remember { Animatable(0f) }
    LaunchedEffect(holding) {
        if (holding) ring.animateTo(1f, tween(PARENT_HOLD_MS.toInt(), easing = LinearEasing)) else ring.snapTo(0f)
    }
    Box(
        Modifier
            .size(adaptive(phone = 52.dp, tablet = 58.dp))
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.88f))
            .border(adaptive(phone = 2.dp, tablet = 2.5.dp), c.outline, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    holding = true
                    var ended = false
                    var tapped = false
                    // Le délai fait foi, pas l'anneau : couper les animations n'ouvre pas le cadenas.
                    withTimeoutOrNull(PARENT_HOLD_MS) {
                        tapped = waitForUpOrCancellation() != null
                        ended = true
                    }
                    holding = false
                    if (!ended) {
                        fb?.key()
                        currentOpen()
                    } else if (tapped) {
                        currentShortTap()
                    }
                }
            }
            .semantics {
                role = Role.Button
                contentDescription = if (hasUpdateAvailable) "Menu des parents, mise à jour disponible" else "Menu des parents"
                onClick(label = "Ouvrir") {
                    currentOpen()
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(3.dp)) {
            if (ring.value > 0f) {
                drawArc(
                    color = c.blue,
                    startAngle = -90f,
                    sweepAngle = 360f * ring.value,
                    useCenter = false,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.muted, modifier = Modifier.size(adaptive(phone = 24.dp, tablet = 28.dp)))
        if (hasUpdateAvailable) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(adaptive(phone = 12.dp, tablet = 14.dp))
                    .clip(CircleShape)
                    .background(UpdateDot)
                    .border(2.dp, Color.White, CircleShape),
            )
        }
    }
}

/** Barre de la maison : retour · la même image que la carte touchée sur l'accueil, l'enfant sait où il est · Réécouter. */
@Composable
internal fun HouseTopBar(state: ChildHomeState, onBack: () -> Unit, onRepeat: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 10.dp, tablet = 16.dp)),
    ) {
        ChildBackButton(onClick = onBack, contentDescription = "Retour au grand menu")
        Picture(
            R.drawable.menu_house,
            Modifier.weight(1f).height(adaptive(phone = 68.dp, tablet = 84.dp)),
            contentDescription = "La maison des dix pièces",
        )
        ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = onRepeat)
    }
}

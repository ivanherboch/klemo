package com.ivanherboch.klemo.feature

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AVATAR_RES
import com.ivanherboch.klemo.content.ROOM_RES
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.ui.DOOR_COLORS
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.icons.DoorFront
import com.ivanherboch.klemo.ui.icons.VolumeOff
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Écran principal de la zone enfant :
 * - Aucun texte d'interface (seuls « Klémo », les prénoms et le contenu d'apprentissage apparaissent).
 * - Gros bouton « Réécouter » (≥ 64 dp) toujours en haut à droite.
 * - Cadenas Espace parents en haut à gauche : appui maintenu de 3 secondes avec anneau de progression.
 * - Deux espaces simples : Parcours des 6 portes et Maison des 10 pièces.
 */
@Composable
fun ChildHomeScreen(
    state: ChildHomeState,
    onSelectSpace: (ChildSpace) -> Unit,
    onRepeat: () -> Unit,
    onDoorClick: (Int) -> Unit,
    onOpenRoom: (ThemeId) -> Unit,
    onParentGateRequested: () -> Unit,
    onCycleProfile: () -> Unit,
) {
    val c = LocalKlemo.current
    val twoPane = LocalIsTwoPane.current

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Barre supérieure fixe : cadenas 3 s (gauche) · Klémo + avatar + clés (centre) · Réécouter ≥ 64 dp (droite)
        ChildTopBar(
            state = state,
            onRepeat = onRepeat,
            onParentGateRequested = onParentGateRequested,
            onCycleProfile = onCycleProfile,
        )

        // Alerte visuelle si le volume multimédia est à zéro (icône explicite, sans texte à lire).
        if (state.mediaVolumeZero) {
            VolumeZeroStrip()
        }

        if (twoPane) {
            Row(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.width(190.dp).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    LeoMascot(
                        mood = if (state.speaking) LeoMood.SPEAKING else LeoMood.IDLE,
                        size = 132.dp,
                        onClick = onRepeat,
                    )
                    SpaceSwitcher(state.space, onSelectSpace, vertical = true)
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = state.space,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "childSpace",
                    ) { sp ->
                        when (sp) {
                            ChildSpace.DOORS -> DoorsSpace(state, onDoorClick)
                            ChildSpace.HOUSE -> HouseSpace(state, onOpenRoom)
                        }
                    }
                }
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = state.space,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "childSpace",
                ) { sp ->
                    when (sp) {
                        ChildSpace.DOORS -> DoorsSpace(state, onDoorClick, showLeo = true, onLeoClick = onRepeat)
                        ChildSpace.HOUSE -> HouseSpace(state, onOpenRoom)
                    }
                }
            }
            SpaceSwitcher(state.space, onSelectSpace, vertical = false)
        }
    }
}

@Composable
private fun ChildTopBar(
    state: ChildHomeState,
    onRepeat: () -> Unit,
    onParentGateRequested: () -> Unit,
    onCycleProfile: () -> Unit,
) {
    val c = LocalKlemo.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ParentHoldButton(onUnlocked = onParentGateRequested)

        // Identité : « Klémo » (seule exception de texte) + trousseau doré + avatar enfant.
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(50))
                .background(c.surface)
                .border(3.dp, c.outline, RoundedCornerShape(50))
                .clickable(enabled = state.profiles.size > 1, role = Role.Button) { onCycleProfile() }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            state.activeProfile?.let { p ->
                AVATAR_RES[p.avatarId]?.let { res ->
                    Image(
                        painterResource(res),
                        contentDescription = p.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.5.dp, c.outline, CircleShape),
                    )
                    Spacer(Modifier.width(6.dp))
                }
            }
            Text(
                "Klémo",
                color = c.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(8.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(c.goldRole.fill.copy(alpha = 0.18f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .semantics(mergeDescendants = true) { contentDescription = "${state.totalKeys} clés gagnées" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = c.gold, modifier = Modifier.size(18.dp))
                Text("${state.totalKeys}", color = c.goldText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Grand bouton « Réécouter » (toujours ≥ 64 dp au même endroit).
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
}

/** Cadenas discret : un appui maintenu de 3 secondes remplit l'anneau puis ouvre la question parentale. */
@Composable
private fun ParentHoldButton(onUnlocked: () -> Unit) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val scope = rememberCoroutineScope()
    var holding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(holding) {
        if (!holding) {
            progress = 0f
            return@LaunchedEffect
        }
        val durationMs = 3_000L
        val stepMs = 40L
        var elapsed = 0L
        while (holding && elapsed < durationMs) {
            delay(stepMs)
            elapsed += stepMs
            progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
        }
        if (holding && progress >= 1f) {
            holding = false
            progress = 0f
            fb?.success()
            onUnlocked()
        }
    }

    Box(
        Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(c.surface)
            .border(2.dp, c.outlineStrong, CircleShape)
            .semantics { contentDescription = "Espace parents : maintenir appuyé trois secondes" }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        tryAwaitRelease()
                        holding = false
                    },
                )
            }
            .clickable(role = Role.Button, interactionSource = remember { MutableInteractionSource() }, indication = null) {
                scope.launch { /* appui court ignoré volontairement */ }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (progress > 0f) {
            Canvas(Modifier.fillMaxSize().padding(3.dp)) {
                drawArc(
                    color = c.gold,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.muted, modifier = Modifier.size(24.dp))
    }
}

@Composable
internal fun VolumeZeroStrip() {
    val c = LocalKlemo.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KlemoRadius.L))
            .background(c.redRole.fill.copy(alpha = 0.16f))
            .border(3.dp, c.red, RoundedCornerShape(KlemoRadius.L))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics { contentDescription = "Le volume du téléphone est à zéro" },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, tint = c.redText, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun SpaceSwitcher(
    current: ChildSpace,
    onSelect: (ChildSpace) -> Unit,
    vertical: Boolean,
) {
    if (vertical) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KlemoPillButton(
                label = "",
                colors = if (current == ChildSpace.DOORS) KlemoOrange else KlemoBlue,
                onClick = { onSelect(ChildSpace.DOORS) },
                modifier = Modifier.fillMaxWidth(),
                height = 66.dp,
                icon = Icons.Rounded.DoorFront,
                contentDescription = "Les six portes des clés",
            )
            KlemoPillButton(
                label = "",
                colors = if (current == ChildSpace.HOUSE) KlemoOrange else KlemoBlue,
                onClick = { onSelect(ChildSpace.HOUSE) },
                modifier = Modifier.fillMaxWidth(),
                height = 66.dp,
                icon = Icons.Rounded.Home,
                contentDescription = "La maison des dix pièces",
            )
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KlemoPillButton(
                label = "",
                colors = if (current == ChildSpace.DOORS) KlemoOrange else KlemoBlue,
                onClick = { onSelect(ChildSpace.DOORS) },
                modifier = Modifier.weight(1f),
                height = 64.dp,
                icon = Icons.Rounded.DoorFront,
                contentDescription = "Les six portes des clés",
            )
            KlemoPillButton(
                label = "",
                colors = if (current == ChildSpace.HOUSE) KlemoOrange else KlemoBlue,
                onClick = { onSelect(ChildSpace.HOUSE) },
                modifier = Modifier.weight(1f),
                height = 64.dp,
                icon = Icons.Rounded.Home,
                contentDescription = "La maison des dix pièces",
            )
        }
    }
}

@Composable
private fun DoorsSpace(
    state: ChildHomeState,
    onDoorClick: (Int) -> Unit,
    showLeo: Boolean = false,
    onLeoClick: () -> Unit = {},
) {
    val c = LocalKlemo.current
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showLeo) {
            LeoMascot(
                mood = if (state.speaking) LeoMood.SPEAKING else LeoMood.IDLE,
                size = 112.dp,
                onClick = onLeoClick,
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (showLeo) 2 else 3),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items((1..6).toList(), key = { it }) { step ->
                val unlocked = step <= state.unlockedStep
                val (done, total) = state.keysForStep(step)
                val colors = DOOR_COLORS[(step - 1) % DOOR_COLORS.size]
                DoorCard(
                    step = step,
                    unlocked = unlocked,
                    keysEarned = done,
                    keysTotal = total,
                    faceColor = colors.first,
                    edgeColor = colors.second,
                    onClick = { onDoorClick(step) },
                )
            }
        }
    }
}

@Composable
private fun DoorCard(
    step: Int,
    unlocked: Boolean,
    keysEarned: Int,
    keysTotal: Int,
    faceColor: Color,
    edgeColor: Color,
    onClick: () -> Unit,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(topStart = 42.dp, topEnd = 42.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    val bg = if (unlocked) faceColor else Color(0xFFDCEAF6)
    val border = if (unlocked) edgeColor else Color(0xFF9CC9F0)
    val ink = if (unlocked) Color.White else c.muted

    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.95f)
            .shadow(if (pressed) 1.dp else 5.dp, shape)
            .clip(shape)
            .background(bg)
            .border(4.dp, border, shape)
            .clickable(interactionSource = source, indication = null, role = Role.Button) {
                fb?.key()
                onClick()
            }
            .semantics {
                contentDescription = if (unlocked) "Porte $step, $keysEarned clés sur $keysTotal" else "Porte $step fermée"
            }
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (unlocked) Icons.Rounded.VpnKey else Icons.Rounded.Lock,
                contentDescription = null,
                tint = if (unlocked) Color(0xFFFDE047) else c.muted,
                modifier = Modifier.size(30.dp),
            )
            Text(
                "$step",
                color = ink,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
            )
            if (step == 3 && unlocked) {
                Text(
                    "Klémo",
                    color = Color(0xFFFEF08A),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            // Compteur visuel : icône clé + X/Y (aucune phrase)
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (unlocked) Color(0x33000000) else Color(0x66FFFFFF))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("$keysEarned/$keysTotal", color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        // Poignée ronde pour que chaque carte se lise clairement comme une porte
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(if (unlocked) Color(0xFFFDE047) else Color(0xFF9CC9F0)),
        )
    }
}

@Composable
private fun HouseSpace(
    state: ChildHomeState,
    onOpenRoom: (ThemeId) -> Unit,
) {
    val c = LocalKlemo.current
    val twoPane = LocalIsTwoPane.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (twoPane) 5 else 2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(ThemeId.entries, key = { it.id }) { theme ->
            val rc = ROOM_COLORS.getValue(theme)
            val pic = ROOM_RES[theme]
            val (decodable, total) = state.decodableInRoom(theme)
            val shape = RoundedCornerShape(KlemoRadius.Card)
            Column(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.05f)
                    .shadow(4.dp, shape)
                    .clip(shape)
                    .background(c.surface)
                    .border(4.dp, rc.border, shape)
                    .clickable(role = Role.Button) { onOpenRoom(theme) }
                    .semantics { contentDescription = "${theme.spokenRoom}, $decodable mots lisibles sur $total" }
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(KlemoRadius.L))
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    if (pic != null) {
                        Image(
                            painterResource(pic),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(0.92f),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(rc.bg)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = rc.ink, modifier = Modifier.size(16.dp))
                    Text("$decodable/$total", color = rc.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

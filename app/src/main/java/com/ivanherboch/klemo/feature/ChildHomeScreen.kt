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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AVATAR_RES
import com.ivanherboch.klemo.content.ROOM_RES
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.ui.ChildProgressBar
import com.ivanherboch.klemo.ui.DOOR_COLORS
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.formatForStyle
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
 * - Bouton vert Lecture direct pour jouer en 1 tap avec Léo.
 * - Deux espaces simples sans défilement sur les portes : Parcours des 6 portes et Maison des 10 pièces (+ Abécédaire).
 */
@Composable
fun ChildHomeScreen(
    state: ChildHomeState,
    onSelectSpace: (ChildSpace) -> Unit,
    onRepeat: () -> Unit,
    onQuickPlay: () -> Unit,
    onDoorClick: (Int) -> Unit,
    onOpenRoom: (ThemeId) -> Unit,
    onOpenAlphabet: () -> Unit,
    onParentGateRequested: () -> Unit,
) {
    val c = LocalKlemo.current
    val twoPane = LocalIsTwoPane.current
    val compact = LocalCompactHeight.current

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
    ) {
        // Barre supérieure fixe : cadenas 3 s (gauche) · Klémo + avatar + clés (centre) · Réécouter ≥ 64 dp (droite)
        ChildTopBar(
            state = state,
            onRepeat = onRepeat,
            onParentGateRequested = onParentGateRequested,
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
                    Modifier.width(192.dp).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    LeoMascot(
                        mood = if (state.speaking) LeoMood.SPEAKING else LeoMood.IDLE,
                        size = if (compact) 80.dp else 132.dp,
                        onClick = onRepeat,
                    )
                    KlemoPillButton(
                        label = "",
                        colors = KlemoGreen,
                        onClick = onQuickPlay,
                        modifier = Modifier.fillMaxWidth(),
                        height = if (compact) 54.dp else 66.dp,
                        icon = Icons.Rounded.PlayArrow,
                        iconSize = if (compact) 32.dp else 40.dp,
                        contentDescription = "Jouer tout de suite avec Léo",
                    )
                    SpaceSwitcher(
                        current = state.space,
                        onSelect = onSelectSpace,
                        vertical = !compact,
                        buttonHeight = if (compact) 54.dp else 64.dp,
                    )
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = state.space,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "childSpace",
                    ) { sp ->
                        when (sp) {
                            ChildSpace.DOORS -> DoorsSpace(state, onDoorClick, compact = compact)
                            ChildSpace.HOUSE -> HouseSpace(state, onOpenRoom, onOpenAlphabet)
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
                        ChildSpace.DOORS -> DoorsSpace(
                            state = state,
                            onDoorClick = onDoorClick,
                            showQuickPlayBanner = true,
                            onLeoClick = onRepeat,
                            onQuickPlay = onQuickPlay,
                        )
                        ChildSpace.HOUSE -> HouseSpace(state, onOpenRoom, onOpenAlphabet)
                    }
                }
            }
            SpaceSwitcher(state.space, onSelectSpace, vertical = false, buttonHeight = 64.dp)
        }
    }
}

@Composable
private fun ChildTopBar(
    state: ChildHomeState,
    onRepeat: () -> Unit,
    onParentGateRequested: () -> Unit,
) {
    val c = LocalKlemo.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ParentHoldButton(onUnlocked = onParentGateRequested)

        // Identité statique : ne change jamais de profil au simple tap enfant.
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(50))
                .background(c.surface)
                .border(3.dp, c.outline, RoundedCornerShape(50))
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
            if (state.totalKeys > 0) {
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
    buttonHeight: Dp = 64.dp,
) {
    if (vertical) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SpaceTabButton(
                active = current == ChildSpace.DOORS,
                icon = Icons.Rounded.VpnKey,
                contentDescription = "Les six portes des clés",
                activeColors = KlemoOrange,
                height = buttonHeight,
                onClick = { onSelect(ChildSpace.DOORS) },
                modifier = Modifier.fillMaxWidth(),
            )
            SpaceTabButton(
                active = current == ChildSpace.HOUSE,
                icon = Icons.Rounded.Home,
                contentDescription = "La maison des dix pièces",
                activeColors = KlemoBlue,
                height = buttonHeight,
                onClick = { onSelect(ChildSpace.HOUSE) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SpaceTabButton(
                active = current == ChildSpace.DOORS,
                icon = Icons.Rounded.VpnKey,
                contentDescription = "Les six portes des clés",
                activeColors = KlemoOrange,
                height = buttonHeight,
                onClick = { onSelect(ChildSpace.DOORS) },
                modifier = Modifier.weight(1f),
            )
            SpaceTabButton(
                active = current == ChildSpace.HOUSE,
                icon = Icons.Rounded.Home,
                contentDescription = "La maison des dix pièces",
                activeColors = KlemoBlue,
                height = buttonHeight,
                onClick = { onSelect(ChildSpace.HOUSE) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Onglet d'espace distinguant clairement l'état actif (relief 3D, fond plein coloré,
 * icône blanche plus grande + point indicateur) de l'état inactif (fond blanc plat, bordure).
 */
@Composable
private fun SpaceTabButton(
    active: Boolean,
    icon: ImageVector,
    contentDescription: String,
    activeColors: Pair<Color, Color>,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val pill = RoundedCornerShape(50)

    if (active) {
        val depth = 6.dp
        val sink = if (pressed) depth else 0.dp
        Box(modifier.height(height)) {
            Box(Modifier.fillMaxSize().padding(top = depth).clip(pill).background(activeColors.second))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(height - depth)
                    .offset(y = sink)
                    .clip(pill)
                    .background(activeColors.first)
                    .clickable(interactionSource = source, indication = null, role = Role.Tab) {
                        fb?.key()
                        onClick()
                    }
                    .semantics {
                        this.contentDescription = contentDescription
                        this.selected = true
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White))
                }
            }
        }
    } else {
        Box(
            modifier
                .height(height)
                .clip(pill)
                .background(c.surface)
                .border(3.dp, c.outlineStrong, pill)
                .clickable(interactionSource = source, indication = null, role = Role.Tab) {
                    fb?.key()
                    onClick()
                }
                .semantics {
                    this.contentDescription = contentDescription
                    this.selected = false
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = c.blue, modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
private fun QuickPlayBanner(
    speaking: Boolean,
    onLeoClick: () -> Unit,
    onQuickPlay: () -> Unit,
) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.Card)
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(4.dp, shape)
            .clip(shape)
            .background(c.surface)
            .border(3.dp, Color(0xFF4ADE80), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LeoMascot(
            mood = if (speaking) LeoMood.SPEAKING else LeoMood.IDLE,
            size = 78.dp,
            onClick = onLeoClick,
        )
        KlemoPillButton(
            label = "",
            colors = KlemoGreen,
            onClick = onQuickPlay,
            modifier = Modifier.weight(1f),
            height = 64.dp,
            icon = Icons.Rounded.PlayArrow,
            iconSize = 40.dp,
            contentDescription = "Jouer tout de suite avec Léo",
        )
    }
}

@Composable
private fun DoorsSpace(
    state: ChildHomeState,
    onDoorClick: (Int) -> Unit,
    showQuickPlayBanner: Boolean = false,
    onLeoClick: () -> Unit = {},
    onQuickPlay: () -> Unit = {},
    compact: Boolean = false,
) {
    val twoPane = LocalIsTwoPane.current
    val currentDoor = (1..6).firstOrNull { step ->
        step <= state.unlockedStep && state.keysForStep(step).let { (done, total) -> done < total }
    } ?: 1
    val cols = if (twoPane) 3 else 2
    val rows = (1..6).chunked(cols)

    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
    ) {
        if (showQuickPlayBanner) {
            QuickPlayBanner(
                speaking = state.speaking,
                onLeoClick = onLeoClick,
                onQuickPlay = onQuickPlay,
            )
        }
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        ) {
            for (rowSteps in rows) {
                Row(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (step in rowSteps) {
                        val unlocked = step <= state.unlockedStep
                        val (done, total) = state.keysForStep(step)
                        val colors = DOOR_COLORS[(step - 1) % DOOR_COLORS.size]
                        DoorCard(
                            step = step,
                            unlocked = unlocked,
                            isCurrentDoor = step == currentDoor && unlocked,
                            keysEarned = done,
                            keysTotal = total,
                            faceColor = colors.first,
                            edgeColor = colors.second,
                            compact = compact,
                            onClick = { onDoorClick(step) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DoorCard(
    step: Int,
    unlocked: Boolean,
    isCurrentDoor: Boolean,
    keysEarned: Int,
    keysTotal: Int,
    faceColor: Color,
    edgeColor: Color,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    val bg = if (unlocked) faceColor else Color(0xFFDCEAF6)
    val borderColor = when {
        isCurrentDoor -> Color(0xFFFDE047)
        unlocked -> edgeColor
        else -> Color(0xFF9CC9F0)
    }
    val borderWidth = if (isCurrentDoor) 5.dp else 3.5.dp
    val ink = if (unlocked) Color.White else c.muted

    Box(
        modifier
            .shadow(if (pressed) 1.dp else 4.dp, shape)
            .clip(shape)
            .background(bg)
            .border(borderWidth, borderColor, shape)
            .clickable(interactionSource = source, indication = null, role = Role.Button) {
                fb?.key()
                onClick()
            }
            .semantics {
                contentDescription = if (unlocked) "Porte $step, $keysEarned clés sur $keysTotal" else "Porte $step fermée"
            }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp, Alignment.CenterVertically),
        ) {
            Icon(
                imageVector = if (unlocked) Icons.Rounded.VpnKey else Icons.Rounded.Lock,
                contentDescription = null,
                tint = if (unlocked) Color(0xFFFDE047) else c.muted,
                modifier = Modifier.size(if (unlocked) 26.dp else 24.dp),
            )
            Text(
                "$step",
                color = ink,
                fontSize = if (compact) 28.sp else 34.sp,
                fontWeight = FontWeight.Bold,
            )
            if (step == 3 && unlocked && !compact) {
                Text(
                    "Klémo",
                    color = Color(0xFFFEF08A),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            // Barre visuelle douce uniquement sur les portes débloquées (zéro fraction chiffrée)
            if (unlocked) {
                ChildProgressBar(
                    progress = keysEarned.toFloat() / keysTotal.coerceAtLeast(1),
                    fillColor = Color(0xFFFDE047),
                    trackColor = Color(0x40000000),
                    modifier = Modifier.fillMaxWidth(0.68f),
                    height = 8.dp,
                )
            }
        }
        // Poignée ronde pour que chaque carte se lise clairement comme une porte
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp)
                .size(9.dp)
                .clip(CircleShape)
                .background(if (unlocked) Color(0xFFFDE047) else Color(0xFF9CC9F0)),
        )
    }
}

@Composable
private fun HouseSpace(
    state: ChildHomeState,
    onOpenRoom: (ThemeId) -> Unit,
    onOpenAlphabet: () -> Unit,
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
        item(key = "alphabet_banner", span = { GridItemSpan(maxLineSpan) }) {
            AlphabetBannerCard(
                style = state.letterStyle,
                height = if (twoPane) 80.dp else 74.dp,
                onClick = onOpenAlphabet,
            )
        }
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
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = rc.ink, modifier = Modifier.size(16.dp))
                    ChildProgressBar(
                        progress = decodable.toFloat() / total.coerceAtLeast(1),
                        fillColor = rc.border,
                        trackColor = rc.bg,
                        modifier = Modifier.weight(1f),
                        height = 9.dp,
                    )
                }
            }
        }
    }
}

/** Bannière visuelle ouvrant l'abécédaire parlant (A–Z) depuis la Maison. */
@Composable
private fun AlphabetBannerCard(
    style: com.ivanherboch.klemo.data.LetterStyle,
    height: Dp,
    onClick: () -> Unit,
) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.Card)
    val tiles = listOf(
        "a" to (Color(0xFFDBEAFE) to Color(0xFF1E3A8A)),
        "b" to (Color(0xFFDCFCE7) to Color(0xFF14532D)),
        "c" to (Color(0xFFFEF3C7) to Color(0xFF78350F)),
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(height)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(c.surface)
            .border(4.dp, c.outline, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Ouvrir l'abécédaire des vingt-six lettres" }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tiles.forEach { (ch, pair) ->
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(pair.first)
                        .border(2.dp, pair.second.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        formatForStyle(ch, style),
                        fontFamily = fontForStyle(style),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = pair.second,
                    )
                }
            }
            Text(
                "…",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = c.muted,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFEDD5))
                    .border(2.dp, Color(0xFFFB923C), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    formatForStyle("z", style),
                    fontFamily = fontForStyle(style),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF7C2D12),
                )
            }
        }
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color(0xFFE0F2FE)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = c.blue, modifier = Modifier.size(24.dp))
        }
    }
}

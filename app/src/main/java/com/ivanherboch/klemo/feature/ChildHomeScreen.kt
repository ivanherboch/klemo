package com.ivanherboch.klemo.feature

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.AVATAR_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.ROOM_RES
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildProgressBar
import com.ivanherboch.klemo.ui.DOOR_COLORS
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoCoral
import com.ivanherboch.klemo.ui.KlemoGreen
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
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import kotlin.math.PI
import kotlin.math.sin

/**
 * Écran principal de la zone enfant :
 * - Aucun texte d'interface (seuls « Klémo », les prénoms et le contenu d'apprentissage apparaissent).
 * - Décor ensoleillé illustré (ciel pastel, nuages doux, soleil chaleureux, collines vert printemps).
 * - Léo le renardeau libre en héros avec son grand bouton vert 3D « Jouer ».
 * - 4 énormes cartes-jouets 3D illustrées (Lettres, Syllabes, Mots, Maison), sans défilement.
 * - Bouton doré des 6 portes et menu discret (☰) dans la barre haute.
 * - Gros bouton « Réécouter » (≥ 64 dp) toujours en haut à droite (passe en corail muet si volume = 0).
 */
@Composable
fun ChildHomeScreen(
    state: ChildHomeState,
    hasUpdateAvailable: Boolean = false,
    onOpenMenu: () -> Unit,
    onSelectSpace: (ChildSpace) -> Unit,
    onBackToMenu: () -> Unit,
    onRepeat: () -> Unit,
    onQuickPlay: () -> Unit,
    onStartDirectMode: (SessionMode) -> Unit,
    onDoorClick: (Int) -> Unit,
    onOpenRoom: (ThemeId) -> Unit,
    onOpenAlphabet: () -> Unit,
) {
    val twoPane = LocalIsTwoPane.current
    val compact = LocalCompactHeight.current

    if (state.space != ChildSpace.MENU) {
        BackHandler(onBack = onBackToMenu)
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
            when (state.space) {
                ChildSpace.MENU -> ChildMenuTopBar(
                    state = state,
                    hasUpdateAvailable = hasUpdateAvailable,
                    onOpenMenu = onOpenMenu,
                    onOpenDoors = { onSelectSpace(ChildSpace.DOORS) },
                    onRepeat = onRepeat,
                )
                ChildSpace.DOORS -> DoorsSubTopBar(
                    state = state,
                    onBack = onBackToMenu,
                    onRepeat = onRepeat,
                )
                ChildSpace.HOUSE -> HouseSubTopBar(
                    state = state,
                    onBack = onBackToMenu,
                    onRepeat = onRepeat,
                )
            }

            AnimatedContent(
                targetState = state.space,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "childSpace",
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { sp ->
                when (sp) {
                    ChildSpace.MENU -> if (twoPane) {
                        Row(
                            Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HeroLeoPlayStage(
                                speaking = state.speaking,
                                stacked = true,
                                compact = compact,
                                onLeoClick = onRepeat,
                                onQuickPlay = onQuickPlay,
                                modifier = Modifier
                                    .width(if (compact) 168.dp else 248.dp)
                                    .fillMaxHeight(),
                            )
                            PlayfulMenuGrid(
                                state = state,
                                compact = compact,
                                onOpenAlphabet = onOpenAlphabet,
                                onStartDirectMode = onStartDirectMode,
                                onOpenHouse = { onSelectSpace(ChildSpace.HOUSE) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    } else {
                        Column(
                            Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HeroLeoPlayStage(
                                speaking = state.speaking,
                                stacked = false,
                                compact = false,
                                onLeoClick = onRepeat,
                                onQuickPlay = onQuickPlay,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                            PlayfulMenuGrid(
                                state = state,
                                compact = false,
                                onOpenAlphabet = onOpenAlphabet,
                                onStartDirectMode = onStartDirectMode,
                                onOpenHouse = { onSelectSpace(ChildSpace.HOUSE) },
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                        }
                    }
                    ChildSpace.DOORS -> DoorsSpace(
                        state = state,
                        onDoorClick = onDoorClick,
                        compact = compact,
                    )
                    ChildSpace.HOUSE -> HouseSpace(
                        state = state,
                        onOpenRoom = onOpenRoom,
                    )
                }
            }
        }
    }
}

/**
 * Décor illustré du monde de Léo : ciel dégradé doux, soleil chaleureux, nuages blancs dodus
 * et collines vert printemps. Les animations sont strictement désactivées si le système les coupe.
 */
@Composable
private fun SunnyMeadowBackdrop(modifier: Modifier = Modifier) {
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

        // Dégradé vertical de ciel doux jusqu'à la lueur chaude de l'horizon.
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFFC2EAFF),
                0.42f to Color(0xFFEAF7FF),
                0.68f to Color(0xFFFFFCEB),
                1f to Color(0xFFDFF7D0),
            ),
        )

        // Soleil doux en haut à droite (halos translucides discrets derrière le bouton Réécouter).
        val sunCenter = Offset(w * 0.88f, h * 0.08f)
        val sunBaseR = minOf(w, h) * 0.16f
        drawCircle(color = Color(0x44FFF3B0), radius = sunBaseR * 1.45f, center = sunCenter)
        drawCircle(color = Color(0x66FFE57F), radius = sunBaseR * 0.92f, center = sunCenter)
        drawCircle(color = Color(0x88FFE066), radius = sunBaseR * 0.56f, center = sunCenter)

        // Nuages blancs dodus dans le tiers supérieur (glissement très lent, centrés à t = 0).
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

        // Colline arrière vert tendre.
        val backHill = Path().apply {
            moveTo(0f, h * 0.76f)
            quadraticTo(w * 0.28f, h * 0.67f, w * 0.58f, h * 0.74f)
            quadraticTo(w * 0.84f, h * 0.79f, w, h * 0.71f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backHill, color = Color(0xFFC2F2B0))

        // Colline avant vert printemps.
        val frontHill = Path().apply {
            moveTo(0f, h * 0.82f)
            quadraticTo(w * 0.34f, h * 0.78f, w * 0.66f, h * 0.84f)
            quadraticTo(w * 0.86f, h * 0.88f, w, h * 0.80f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(frontHill, color = Color(0xFF9AE289))

        // Quelques minuscules fleurs blanches/jaunes très douces posées sur les collines.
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

@Composable
private fun RepeatCornerButton(
    mediaVolumeZero: Boolean,
    onRepeat: () -> Unit,
) {
    KlemoPillButton(
        label = "",
        colors = if (mediaVolumeZero) KlemoCoral else KlemoBlue,
        onClick = onRepeat,
        modifier = Modifier.size(64.dp),
        height = 64.dp,
        icon = if (mediaVolumeZero) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
        contentDescription = if (mediaVolumeZero) {
            "Le volume du téléphone est à zéro, touche pour réécouter"
        } else {
            "Réécouter"
        },
    )
}

@Composable
private fun ChildMenuTopBar(
    state: ChildHomeState,
    hasUpdateAvailable: Boolean,
    onOpenMenu: () -> Unit,
    onOpenDoors: () -> Unit,
    onRepeat: () -> Unit,
) {
    val c = LocalKlemo.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MenuButton(
            hasUpdateAvailable = hasUpdateAvailable,
            onClick = onOpenMenu,
        )

        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            // Identité statique légère : ne change jamais de profil au simple tap enfant.
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.90f))
                    .border(2.dp, c.outline.copy(alpha = 0.8f), RoundedCornerShape(50))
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
                                .size(32.dp)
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
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }

            // Bouton doré des 6 portes et clés.
            DoorsPillButton(
                step = state.activeTargetStep,
                hasDueReview = state.dueGraphemes.isNotEmpty(),
                onClick = onOpenDoors,
            )
        }

        RepeatCornerButton(
            mediaVolumeZero = state.mediaVolumeZero,
            onRepeat = onRepeat,
        )
    }
}

/** Petit bouton doré 3D ludique ouvrant le parcours des 6 portes. */
@Composable
private fun DoorsPillButton(
    step: Int,
    hasDueReview: Boolean,
    onClick: () -> Unit,
) {
    val fb = LocalFeedback.current
    val animations = rememberAnimationsEnabled()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = 4.dp
    val targetSink = if (pressed) depth else 0.dp
    val sink by animateDpAsState(
        targetValue = targetSink,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "doorsPillSink",
    )
    val effectiveSink = if (animations) sink else targetSink
    val pill = RoundedCornerShape(50)

    Box(Modifier.height(50.dp)) {
        Box(
            Modifier
                .matchParentSize()
                .padding(top = depth)
                .clip(pill)
                .background(Color(0xFFD97706)),
        )
        Box(
            Modifier
                .height(50.dp - depth)
                .offset(y = effectiveSink)
                .clip(pill)
                .background(Color(0xFFFEF3C7))
                .border(2.5.dp, Color(0xFFF59E0B), pill)
                .clickable(
                    interactionSource = source,
                    indication = ripple(color = Color(0xFFF59E0B)),
                    role = Role.Button,
                ) {
                    fb?.key()
                    onClick()
                }
                .semantics(mergeDescendants = true) {
                    contentDescription = if (hasDueReview) {
                        "Les six portes des clés, porte $step, révision prête"
                    } else {
                        "Les six portes des clés, porte $step"
                    }
                }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    Icons.Rounded.VpnKey,
                    contentDescription = null,
                    tint = Color(0xFFB45309),
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    "$step",
                    color = Color(0xFF78350F),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
        if (hasDueReview) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF9F1C))
                    .border(2.dp, Color.White, CircleShape),
            )
        }
    }
}

/** Bouton menu discret ouvrant la feuille « Menu » (mise à jour directe GitHub + Espace parents). */
@Composable
private fun MenuButton(
    hasUpdateAvailable: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    Box(
        Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.88f))
            .border(2.dp, c.outline, CircleShape)
            .clickable(role = Role.Button) {
                fb?.key()
                onClick()
            }
            .semantics {
                contentDescription = if (hasUpdateAvailable) "Menu, mise à jour disponible" else "Menu"
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Menu, contentDescription = null, tint = c.muted, modifier = Modifier.size(26.dp))
        if (hasUpdateAvailable) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF22C55E))
                    .border(2.dp, Color.White, CircleShape),
            )
        }
    }
}

@Composable
private fun DoorsSubTopBar(
    state: ChildHomeState,
    onBack: () -> Unit,
    onRepeat: () -> Unit,
) {
    val c = LocalKlemo.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ChildBackButton(onClick = onBack, contentDescription = "Retour au grand menu")
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(50))
                .background(c.surface.copy(alpha = 0.94f))
                .border(3.dp, Color(0xFFFBBF24), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics(mergeDescendants = true) { contentDescription = "${state.unlockedStep} portes ouvertes sur 6" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = c.gold, modifier = Modifier.size(22.dp))
            (1..6).forEach { step ->
                val open = step <= state.unlockedStep
                val (done, total) = state.keysForStep(step)
                val complete = done >= total && total > 0
                Box(
                    Modifier
                        .size(if (step == state.activeTargetStep) 14.dp else 10.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                complete -> Color(0xFF22C55E)
                                open -> Color(0xFFF59E0B)
                                else -> Color(0xFFD5E8F7)
                            },
                        ),
                )
            }
        }
        RepeatCornerButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = onRepeat)
    }
}

@Composable
private fun HouseSubTopBar(
    state: ChildHomeState,
    onBack: () -> Unit,
    onRepeat: () -> Unit,
) {
    val c = LocalKlemo.current
    val allWords = WordCatalog.all
    val decodableCount = remember(state.unlockedStep) {
        allWords.count { WordCatalog.isDecodableAt(it, state.unlockedStep) }
    }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ChildBackButton(onClick = onBack, contentDescription = "Retour au grand menu")
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(50))
                .background(c.surface.copy(alpha = 0.94f))
                .border(3.dp, Color(0xFF2DD4BF), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "La maison des dix pièces, $decodableCount mots lisibles"
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Home, contentDescription = null, tint = Color(0xFF0F766E), modifier = Modifier.size(24.dp))
            ChildProgressBar(
                progress = decodableCount.toFloat() / allWords.size.coerceAtLeast(1),
                fillColor = Color(0xFF14B8A6),
                trackColor = Color(0xFFCCFBF1),
                modifier = Modifier.weight(1f),
                height = 10.dp,
            )
        }
        RepeatCornerButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = onRepeat)
    }
}

/** Pastille corail compacte et douce affichée sur les écrans d'exercice quand le volume multimédia est à zéro. */
@Composable
internal fun VolumeZeroStrip() {
    val c = LocalKlemo.current
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .wrapContentWidth()
                .clip(RoundedCornerShape(50))
                .background(c.redRole.fill.copy(alpha = 0.14f))
                .border(2.dp, c.red.copy(alpha = 0.8f), RoundedCornerShape(50))
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .semantics { contentDescription = "Le volume du téléphone est à zéro" },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = null,
                tint = c.redText,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** Scène héros libre : Léo le renardeau directement dans le ciel/pré + son gros bouton vert 3D Jouer. */
@Composable
private fun HeroLeoPlayStage(
    speaking: Boolean,
    stacked: Boolean,
    compact: Boolean,
    onLeoClick: () -> Unit,
    onQuickPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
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

    val leoSize = when {
        compact -> 112.dp
        stacked -> 184.dp
        else -> 108.dp
    }
    val playHeight = when {
        compact -> 58.dp
        stacked -> 78.dp
        else -> 74.dp
    }

    val leoNode: @Composable () -> Unit = {
        Box(
            Modifier.size(width = leoSize, height = leoSize + 8.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            // Ombre douce ovale posée sous les pattes de Léo.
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
                modifier = Modifier.fillMaxWidth(0.92f),
            )
        }
    } else {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leoNode()
            HeroPlayButton(
                height = playHeight,
                onClick = onQuickPlay,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Gros bouton pilule vert 3D brillant avec triangle Play et petite étoile dorée. */
@Composable
private fun HeroPlayButton(
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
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

    Box(modifier.height(height)) {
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
                .semantics { contentDescription = "Jouer tout de suite avec Léo" },
            contentAlignment = Alignment.Center,
        ) {
            // Reflet brillant subtil sur la moitié haute de la pilule.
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
                    modifier = Modifier.size(if (height <= 60.dp) 38.dp else 46.dp),
                )
                Icon(
                    Icons.Rounded.Star,
                    contentDescription = null,
                    tint = Color(0xFFFDE047),
                    modifier = Modifier.size(if (height <= 60.dp) 20.dp else 24.dp),
                )
            }
        }
    }
}

/**
 * Grille 2 × 2 de 4 énormes cartes-jouets 3D illustrées (toujours 2 colonnes × 2 lignes, zéro défilement) :
 * 1. Lettres (abécédaire parlant & traçable + bouton jouer)
 * 2. Syllabes (train des wagons)
 * 3. Mots (livre magique)
 * 4. Maison (imagier des 10 pièces)
 */
@Composable
private fun PlayfulMenuGrid(
    state: ChildHomeState,
    compact: Boolean,
    onOpenAlphabet: () -> Unit,
    onStartDirectMode: (SessionMode) -> Unit,
    onOpenHouse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = state.letterStyle
    val targetStep = state.activeTargetStep
    val preview = StepContent.previewForStep(targetStep)
    val previewWord = WordCatalog.byId[preview.wordId]
    val gap = if (compact) 10.dp else 14.dp

    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        // Ligne 1 : Lettres · Syllabes
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            PlayfulMenuCard(
                topBg = Color(0xFFF2F9FF),
                bottomBg = Color(0xFFD6ECFF),
                borderColor = Color(0xFF38BDF8),
                edgeColor = Color(0xFF0284C7),
                contentDescription = "Les lettres et l'abécédaire",
                compact = compact,
                onClick = onOpenAlphabet,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                if (compact) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        Image(
                            painterResource(R.drawable.menu_letters),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(84.dp),
                        )
                        LetterCubesBadge(style = style, compact = true)
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Image(
                            painterResource(R.drawable.menu_letters),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.weight(1f).fillMaxWidth(0.84f),
                        )
                        Spacer(Modifier.height(4.dp))
                        LetterCubesBadge(style = style, compact = false)
                    }
                }
            }

            PlayfulMenuCard(
                topBg = Color(0xFFF2FFF6),
                bottomBg = Color(0xFFCCF7DA),
                borderColor = Color(0xFF34D399),
                edgeColor = Color(0xFF15803D),
                contentDescription = "Jouer avec les syllabes",
                compact = compact,
                onClick = { onStartDirectMode(SessionMode.SYLLABLES) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                val cDisp = Progression.displayToken(preview.slideConsonant)
                val vDisp = Progression.displayToken(preview.slideVowel)
                if (compact) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        Image(
                            painterResource(R.drawable.menu_syllables),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(92.dp),
                        )
                        SyllableWagonsBadge(left = cDisp, right = vDisp, style = style, compact = true)
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Image(
                            painterResource(R.drawable.menu_syllables),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.weight(1f).fillMaxWidth(0.90f),
                        )
                        Spacer(Modifier.height(4.dp))
                        SyllableWagonsBadge(left = cDisp, right = vDisp, style = style, compact = false)
                    }
                }
            }
        }

        // Ligne 2 : Mots · Maison (Imagier)
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            PlayfulMenuCard(
                topBg = Color(0xFFFFF9F0),
                bottomBg = Color(0xFFFFE4C2),
                borderColor = Color(0xFFFB923C),
                edgeColor = Color(0xFFC2410C),
                contentDescription = "Jouer avec les mots",
                compact = compact,
                onClick = { onStartDirectMode(SessionMode.WORDS) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                val syls = previewWord?.syllables?.take(3).orEmpty()
                if (compact) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        Image(
                            painterResource(R.drawable.menu_words),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(88.dp),
                        )
                        if (syls.isNotEmpty()) {
                            WordCapsuleBadge(syllables = syls, style = style, compact = true)
                        }
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Image(
                            painterResource(R.drawable.menu_words),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.weight(1f).fillMaxWidth(0.88f),
                        )
                        if (syls.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            WordCapsuleBadge(syllables = syls, style = style, compact = false)
                        }
                    }
                }
            }

            PlayfulMenuCard(
                topBg = Color(0xFFF0FDFA),
                bottomBg = Color(0xFFCCFBF1),
                borderColor = Color(0xFF2DD4BF),
                edgeColor = Color(0xFF0F766E),
                contentDescription = "La maison des dix pièces et l'imagier parlant",
                compact = compact,
                onClick = onOpenHouse,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Box(
                    Modifier.fillMaxSize().padding(if (compact) 8.dp else 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(R.drawable.menu_house),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(if (compact) 0.90f else 0.86f),
                    )
                }
            }
        }
    }
}

/** Carte-jouet 3D tactile : coins 28 dp, dégradé lumineux, reflet haut et tranche basse de 7 dp qui s'enfonce. */
@Composable
private fun PlayfulMenuCard(
    topBg: Color,
    bottomBg: Color,
    borderColor: Color,
    edgeColor: Color,
    contentDescription: String,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val fb = LocalFeedback.current
    val animations = rememberAnimationsEnabled()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = if (compact) 6.dp else 7.dp
    val targetSink = if (pressed) depth else 0.dp
    val sink by animateDpAsState(
        targetValue = targetSink,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "toyCardSink",
    )
    val effectiveSink = if (animations) sink else targetSink
    val shape = RoundedCornerShape(28.dp)

    Box(modifier) {
        // Tranche 3D basse épaisse.
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = depth)
                .shadow(if (pressed) 1.dp else 4.dp, shape)
                .clip(shape)
                .background(edgeColor),
        )
        // Face pastel bombée.
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = depth)
                .offset(y = effectiveSink)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(topBg, bottomBg)))
                .border(3.dp, borderColor, shape)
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
            // Léger éclat blanc sur le haut de la carte-jouet.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.50f)),
            )
            content()
        }
    }
}

@Composable
private fun LetterCubesBadge(style: LetterStyle, compact: Boolean) {
    val cubes = listOf(
        Triple("a", Color(0xFFDBEAFE) to Color(0xFF1E3A8A), -6f),
        Triple("b", Color(0xFFDCFCE7) to Color(0xFF14532D), 2f),
        Triple("c", Color(0xFFFEF3C7) to Color(0xFF78350F), 6f),
    )
    val cubeSize = if (compact) 30.dp else 36.dp
    val fontSize = if (compact) 18.sp else 21.sp
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cubes.forEach { (ch, pair, angle) ->
            Box(
                Modifier
                    .size(cubeSize)
                    .graphicsLayer { rotationZ = angle }
                    .shadow(2.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(pair.first)
                    .border(2.dp, pair.second.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    formatForStyle(ch, style),
                    fontFamily = fontForStyle(style),
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    color = pair.second,
                )
            }
        }
    }
}

/** Deux petits blocs-wagons collés ensemble (sans aucune flèche mathématique sèche). */
@Composable
private fun SyllableWagonsBadge(
    left: String,
    right: String,
    style: LetterStyle,
    compact: Boolean,
) {
    val textSize = when {
        compact && (left.length >= 2 || right.length >= 2) -> 18.sp
        compact -> 22.sp
        left.length >= 2 || right.length >= 2 -> 22.sp
        else -> 26.sp
    }
    Row(
        Modifier
            .shadow(2.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(2.dp, Color(0xFF34D399), RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                .background(Color(0xFFDBEAFE))
                .padding(horizontal = if (compact) 8.dp else 11.dp, vertical = if (compact) 3.dp else 4.dp),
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
                .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                .background(Color(0xFFFEF3C7))
                .padding(horizontal = if (compact) 8.dp else 11.dp, vertical = if (compact) 3.dp else 4.dp),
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
private fun WordCapsuleBadge(
    syllables: List<String>,
    style: LetterStyle,
    compact: Boolean,
) {
    Row(
        Modifier
            .shadow(2.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .border(2.dp, Color(0xFFFB923C), RoundedCornerShape(50))
            .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 4.dp else 6.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        syllables.forEachIndexed { idx, s ->
            Text(
                formatForStyle(s, style),
                fontFamily = fontForStyle(style),
                fontSize = when {
                    compact -> 18.sp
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

@Composable
private fun DoorsSpace(
    state: ChildHomeState,
    onDoorClick: (Int) -> Unit,
    compact: Boolean = false,
) {
    val twoPane = LocalIsTwoPane.current
    val currentDoor = state.activeTargetStep
    val cols = if (twoPane) 3 else 2
    val rows = (1..6).chunked(cols)

    Column(
        Modifier.fillMaxSize(),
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

package com.ivanherboch.klemo.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.ROOM_RES
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.HeroLeoPlayStage
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.PlayfulToyCard
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.SunnyMeadowBackdrop
import com.ivanherboch.klemo.ui.SyllableWagonsBadge
import com.ivanherboch.klemo.ui.WordCapsuleBadge
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.formatForStyle
import com.ivanherboch.klemo.ui.icons.VolumeOff
import com.ivanherboch.klemo.ui.onAnyTouch
import com.ivanherboch.klemo.ui.rememberIdle
import kotlinx.coroutines.delay

/** Durée d'appui sur le cadenas : naturelle pour un adulte, trop longue pour un appui d'enfant. */
internal const val PARENT_HOLD_MS = 2_000L

/** Hésitation sur l'accueil avant que la main et Léo ne montrent le bouton vert. */
internal const val HOME_HINT_MS = 9_000L

/**
 * Écran principal de la zone enfant :
 * - Aucun texte d'interface (seuls « Klémo », les prénoms et le contenu d'apprentissage apparaissent).
 * - Décor ensoleillé illustré (ciel pastel, nuages doux, soleil chaleureux, collines vert printemps).
 * - Léo le renardeau libre en héros avec son grand bouton vert 3D « Jouer ».
 * - 4 énormes cartes-jouets 3D illustrées (Lettres, Syllabes, Mots, Maison), sans défilement.
 * - Cadenas discret des parents : appui long puis question écrite. Un appui court ne fait que répondre
 *   « C'est pour les grands ! » et affiche brièvement le mode d'emploi, à l'écrit, pour l'adulte.
 * - Si l'enfant hésite, une main montre le bouton « Jouer » et Léo redit quoi faire, une seule fois.
 * - Gros bouton « Réécouter » (≥ 64 dp, 72 dp sur tablette) toujours en haut à droite.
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
    onOpenRoom: (ThemeId) -> Unit,
    onOpenAlphabet: () -> Unit,
    onParentLockTap: () -> Unit = {},
    onIdleReminder: () -> Unit = {},
) {
    var touches by remember { mutableIntStateOf(0) }
    var reminded by remember { mutableStateOf(false) }
    val showHand = rememberIdle(touches to state.speaking, HOME_HINT_MS, enabled = state.space == ChildSpace.MENU && !state.speaking)
    LaunchedEffect(showHand) {
        if (showHand && !reminded) {
            reminded = true
            onIdleReminder()
        }
    }
    // Une fois montrée, la main reste jusqu'au prochain appui, même pendant que Léo parle.
    var handShown by remember { mutableStateOf(false) }
    LaunchedEffect(showHand) { if (showHand) handShown = true }
    LaunchedEffect(touches) { handShown = false }
    val twoPane = LocalIsTwoPane.current
    val compact = LocalCompactHeight.current
    val tablet = LocalIsTablet.current
    val hPad = if (tablet) 24.dp else 14.dp
    val vPad = when {
        compact -> 6.dp
        tablet -> 14.dp
        else -> 10.dp
    }
    val vGap = when {
        compact -> 6.dp
        tablet -> 14.dp
        else -> 10.dp
    }

    if (state.space != ChildSpace.MENU) {
        BackHandler(onBack = onBackToMenu)
    }

    Box(Modifier.fillMaxSize().onAnyTouch { touches++ }) {
        SunnyMeadowBackdrop(Modifier.fillMaxSize())

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = hPad, vertical = vPad),
            verticalArrangement = Arrangement.spacedBy(vGap),
        ) {
            when (state.space) {
                ChildSpace.MENU -> ChildMenuTopBar(
                    state = state,
                    hasUpdateAvailable = hasUpdateAvailable,
                    tablet = tablet,
                    onOpenMenu = onOpenMenu,
                    onParentLockTap = onParentLockTap,
                    onRepeat = onRepeat,
                )
                ChildSpace.HOUSE -> HouseSubTopBar(
                    state = state,
                    tablet = tablet,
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
                                showHand = handShown,
                                modifier = Modifier
                                    .width(
                                        when {
                                            compact -> 180.dp
                                            tablet -> 320.dp
                                            else -> 248.dp
                                        },
                                    )
                                    .fillMaxHeight(),
                            )
                            PlayfulMenuGrid(
                                state = state,
                                compact = compact,
                                tablet = tablet,
                                onOpenAlphabet = onOpenAlphabet,
                                onStartDirectMode = onStartDirectMode,
                                onOpenHouse = { onSelectSpace(ChildSpace.HOUSE) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    } else {
                        Column(
                            Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(if (tablet) 18.dp else 12.dp),
                        ) {
                            HeroLeoPlayStage(
                                speaking = state.speaking,
                                stacked = false,
                                compact = false,
                                onLeoClick = onRepeat,
                                onQuickPlay = onQuickPlay,
                                showHand = handShown,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                            PlayfulMenuGrid(
                                state = state,
                                compact = false,
                                tablet = tablet,
                                onOpenAlphabet = onOpenAlphabet,
                                onStartDirectMode = onStartDirectMode,
                                onOpenHouse = { onSelectSpace(ChildSpace.HOUSE) },
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                        }
                    }
                    ChildSpace.HOUSE -> HouseSpace(
                        state = state,
                        tablet = tablet,
                        onOpenRoom = onOpenRoom,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChildMenuTopBar(
    state: ChildHomeState,
    hasUpdateAvailable: Boolean,
    tablet: Boolean,
    onOpenMenu: () -> Unit,
    onParentLockTap: () -> Unit,
    onRepeat: () -> Unit,
) {
    val c = LocalKlemo.current
    var lockTaps by remember { mutableIntStateOf(0) }
    var showParentHelp by remember { mutableStateOf(false) }
    LaunchedEffect(lockTaps) {
        if (lockTaps > 0) {
            showParentHelp = true
            delay(4_000L)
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
            tablet = tablet,
            onShortTap = {
                lockTaps++
                onParentLockTap()
            },
            onOpen = onOpenMenu,
        )

        Box(
            Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            // Identité statique légère : ne change jamais de profil au simple tap enfant.
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.90f))
                    .border(if (tablet) 2.5.dp else 2.dp, c.outline.copy(alpha = 0.8f), RoundedCornerShape(50))
                    .padding(horizontal = if (tablet) 16.dp else 12.dp, vertical = if (tablet) 8.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                val voiceMissing = state.offlineFrenchAvailable == false
                if (showParentHelp || voiceMissing) {
                    Text(
                        if (voiceMissing && !showParentHelp) "Parents : voix française à installer" else "Parents : gardez le doigt sur le cadenas",
                        color = c.text,
                        fontSize = if (tablet) 18.sp else 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                    return@Row
                }
                state.activeProfile?.let { p ->
                    AVATAR_RES[p.avatarId]?.let { res ->
                        Image(
                            painterResource(res),
                            contentDescription = p.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(if (tablet) 40.dp else 32.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.5.dp, c.outline, CircleShape),
                        )
                        Spacer(Modifier.width(if (tablet) 10.dp else 6.dp))
                    }
                }
                Text(
                    "Klémo",
                    color = c.text,
                    fontSize = if (tablet) 24.sp else 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        ChildRepeatButton(
            mediaVolumeZero = state.mediaVolumeZero,
            onRepeat = onRepeat,
        )
    }
}

/**
 * Cadenas des parents (mise à jour directe GitHub + Espace parents) : il faut le garder appuyé
 * [PARENT_HOLD_MS] ; un anneau se remplit pendant l'appui. TalkBack l'ouvre par un double appui, sans maintien
 * (la question écrite protège toujours l'entrée).
 */
@Composable
private fun ParentLockButton(
    hasUpdateAvailable: Boolean,
    tablet: Boolean,
    onShortTap: () -> Unit,
    onOpen: () -> Unit,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val currentShortTap by rememberUpdatedState(onShortTap)
    val currentOpen by rememberUpdatedState(onOpen)
    var holding by remember { mutableStateOf(false) }
    val ring = remember { Animatable(0f) }
    LaunchedEffect(holding) {
        if (holding) ring.animateTo(1f, tween(PARENT_HOLD_MS.toInt(), easing = LinearEasing)) else ring.snapTo(0f)
    }
    val btnSize = if (tablet) 58.dp else 52.dp
    Box(
        Modifier
            .size(btnSize)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.88f))
            .border(if (tablet) 2.5.dp else 2.dp, c.outline, CircleShape)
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
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.muted, modifier = Modifier.size(if (tablet) 28.dp else 24.dp))
        if (hasUpdateAvailable) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(if (tablet) 14.dp else 12.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF22C55E))
                    .border(2.dp, Color.White, CircleShape),
            )
        }
    }
}

@Composable
private fun HouseSubTopBar(
    state: ChildHomeState,
    tablet: Boolean,
    onBack: () -> Unit,
    onRepeat: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (tablet) 16.dp else 10.dp),
    ) {
        ChildBackButton(onClick = onBack, contentDescription = "Retour au grand menu")
        // La même image que la carte touchée sur l'accueil : l'enfant sait où il est.
        Image(
            painterResource(R.drawable.menu_house),
            contentDescription = "La maison des dix pièces",
            contentScale = ContentScale.Fit,
            modifier = Modifier.weight(1f).height(if (tablet) 84.dp else 68.dp),
        )
        ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = onRepeat)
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
    tablet: Boolean,
    onOpenAlphabet: () -> Unit,
    onStartDirectMode: (SessionMode) -> Unit,
    onOpenHouse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = state.letterStyle
    val targetStep = state.activeTargetStep
    val preview = StepContent.previewForStep(targetStep)
    val previewWord = WordCatalog.byId[preview.wordId]
    val gap = when {
        compact -> 10.dp
        tablet -> 20.dp
        else -> 14.dp
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        // Ligne 1 : Lettres · Syllabes
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            PlayfulToyCard(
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
                        LetterCubesBadge(style = style, compact = true, tablet = false)
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(vertical = if (tablet) 16.dp else 10.dp, horizontal = if (tablet) 14.dp else 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Image(
                            painterResource(R.drawable.menu_letters),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.weight(1f).fillMaxWidth(0.84f),
                        )
                        Spacer(Modifier.height(if (tablet) 8.dp else 4.dp))
                        LetterCubesBadge(style = style, compact = false, tablet = tablet)
                    }
                }
            }

            PlayfulToyCard(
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
                        Modifier.fillMaxSize().padding(vertical = if (tablet) 16.dp else 10.dp, horizontal = if (tablet) 14.dp else 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Image(
                            painterResource(R.drawable.menu_syllables),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.weight(1f).fillMaxWidth(0.90f),
                        )
                        Spacer(Modifier.height(if (tablet) 8.dp else 4.dp))
                        SyllableWagonsBadge(left = cDisp, right = vDisp, style = style, compact = false)
                    }
                }
            }
        }

        // Ligne 2 : Mots · Maison (Imagier)
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            PlayfulToyCard(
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
                        Modifier.fillMaxSize().padding(vertical = if (tablet) 16.dp else 10.dp, horizontal = if (tablet) 14.dp else 8.dp),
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
                            Spacer(Modifier.height(if (tablet) 8.dp else 4.dp))
                            WordCapsuleBadge(syllables = syls, style = style, compact = false)
                        }
                    }
                }
            }

            PlayfulToyCard(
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
                    Modifier.fillMaxSize().padding(if (compact) 8.dp else 12.dp),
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

@Composable
private fun LetterCubesBadge(style: LetterStyle, compact: Boolean, tablet: Boolean) {
    val cubes = listOf(
        Triple("a", Color(0xFFDBEAFE) to Color(0xFF1E3A8A), -6f),
        Triple("b", Color(0xFFDCFCE7) to Color(0xFF14532D), 2f),
        Triple("c", Color(0xFFFEF3C7) to Color(0xFF78350F), 6f),
    )
    val cubeSize = when {
        compact -> 30.dp
        tablet -> 48.dp
        else -> 36.dp
    }
    val fontSize = when {
        compact -> 18.sp
        tablet -> 28.sp
        else -> 21.sp
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else if (tablet) 10.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cubes.forEach { (ch, pair, angle) ->
            Box(
                Modifier
                    .size(cubeSize)
                    .graphicsLayer { rotationZ = angle }
                    .shadow(2.dp, RoundedCornerShape(if (tablet) 14.dp else 10.dp))
                    .clip(RoundedCornerShape(if (tablet) 14.dp else 10.dp))
                    .background(pair.first)
                    .border(2.dp, pair.second.copy(alpha = 0.35f), RoundedCornerShape(if (tablet) 14.dp else 10.dp)),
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

@Composable
private fun HouseSpace(
    state: ChildHomeState,
    tablet: Boolean,
    onOpenRoom: (ThemeId) -> Unit,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val twoPane = LocalIsTwoPane.current
    val cols = if (twoPane) 5 else 2
    val rows = ThemeId.entries.chunked(cols)
    val gap = when {
        tablet -> 16.dp
        twoPane -> 10.dp
        else -> 8.dp
    }
    val depth = if (tablet) 6.dp else 4.dp

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        for (rowThemes in rows) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                for (theme in rowThemes) {
                    val rc = ROOM_COLORS.getValue(theme)
                    val pic = ROOM_RES[theme]
                    val (decodable, total) = state.decodableInRoom(theme)
                    val shape = RoundedCornerShape(if (tablet) 26.dp else 22.dp)
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(top = depth)
                                .shadow(3.dp, shape)
                                .clip(shape)
                                .background(rc.border),
                        )
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(bottom = depth)
                                .clip(shape)
                                .background(c.surface)
                                .border(if (tablet) 3.5.dp else 3.dp, rc.border, shape)
                                .clickable(role = Role.Button) {
                                    fb?.key()
                                    onOpenRoom(theme)
                                }
                                .semantics { contentDescription = "${theme.spokenRoom}, $decodable mots lisibles sur $total" }
                                .padding(if (tablet) 10.dp else 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (pic != null) {
                                Image(
                                    painterResource(pic),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

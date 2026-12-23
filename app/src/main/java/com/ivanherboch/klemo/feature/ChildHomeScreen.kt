package com.ivanherboch.klemo.feature

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.DOOR_COLORS
import com.ivanherboch.klemo.ui.HeroLeoPlayStage
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalFeedback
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
import com.ivanherboch.klemo.ui.icons.VpnKey
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled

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

        ChildRepeatButton(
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
        ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = onRepeat)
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
    val cols = if (twoPane) 5 else 2
    val rows = ThemeId.entries.chunked(cols)
    val gap = if (twoPane) 10.dp else 8.dp
    val depth = 4.dp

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
                    val shape = RoundedCornerShape(22.dp)
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(top = depth)
                                .shadow(3.dp, shape)
                                .clip(shape)
                                .background(rc.border),
                        )
                        Column(
                            Modifier
                                .fillMaxSize()
                                .padding(bottom = depth)
                                .clip(shape)
                                .background(c.surface)
                                .border(3.dp, rc.border, shape)
                                .clickable(role = Role.Button) { onOpenRoom(theme) }
                                .semantics { contentDescription = "${theme.spokenRoom}, $decodable mots lisibles sur $total" }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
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
                            Spacer(Modifier.height(4.dp))
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = rc.ink, modifier = Modifier.size(14.dp))
                                ChildProgressBar(
                                    progress = decodable.toFloat() / total.coerceAtLeast(1),
                                    fillColor = rc.border,
                                    trackColor = rc.bg,
                                    modifier = Modifier.weight(1f),
                                    height = 7.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

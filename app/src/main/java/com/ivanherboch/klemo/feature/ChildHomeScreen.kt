package com.ivanherboch.klemo.feature

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AVATAR_RES
import com.ivanherboch.klemo.content.PICTURE_RES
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

/**
 * Écran principal de la zone enfant :
 * - Aucun texte d'interface (seuls « Klémo », les prénoms et le contenu d'apprentissage apparaissent).
 * - Gros bouton « Réécouter » (≥ 64 dp) toujours en haut à droite.
 * - Bouton Menu (☰) en haut à gauche sur le grand menu pour la mise à jour GitHub et l'Espace parents.
 * - Grand menu graphique en 6 grandes cartes (Abécédaire A–Z, Lettres, Syllabes, Mots, Imagier, 6 Portes)
 *   sans défilement en portrait, paysage et tablette.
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
    val c = LocalKlemo.current
    val twoPane = LocalIsTwoPane.current
    val compact = LocalCompactHeight.current

    if (state.space != ChildSpace.MENU) {
        BackHandler(onBack = onBackToMenu)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
    ) {
        when (state.space) {
            ChildSpace.MENU -> ChildMenuTopBar(
                state = state,
                hasUpdateAvailable = hasUpdateAvailable,
                onOpenMenu = onOpenMenu,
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

        // Alerte visuelle si le volume multimédia est à zéro (icône explicite, sans texte à lire).
        if (state.mediaVolumeZero) {
            VolumeZeroStrip()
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
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            Modifier.width(if (compact) 156.dp else 192.dp).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            LeoMascot(
                                mood = if (state.speaking) LeoMood.SPEAKING else LeoMood.IDLE,
                                size = if (compact) 96.dp else 156.dp,
                                onClick = onRepeat,
                            )
                            KlemoPillButton(
                                label = "",
                                colors = KlemoGreen,
                                onClick = onQuickPlay,
                                modifier = Modifier.fillMaxWidth(),
                                height = if (compact) 58.dp else 72.dp,
                                icon = Icons.Rounded.PlayArrow,
                                iconSize = if (compact) 36.dp else 44.dp,
                                contentDescription = "Jouer tout de suite avec Léo",
                            )
                        }
                        MainGraphicalMenuGrid(
                            state = state,
                            cols = 3,
                            compact = compact,
                            onOpenAlphabet = onOpenAlphabet,
                            onStartDirectMode = onStartDirectMode,
                            onOpenHouse = { onSelectSpace(ChildSpace.HOUSE) },
                            onOpenDoors = { onSelectSpace(ChildSpace.DOORS) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickPlayBanner(
                            speaking = state.speaking,
                            onLeoClick = onRepeat,
                            onQuickPlay = onQuickPlay,
                        )
                        MainGraphicalMenuGrid(
                            state = state,
                            cols = 2,
                            compact = false,
                            onOpenAlphabet = onOpenAlphabet,
                            onStartDirectMode = onStartDirectMode,
                            onOpenHouse = { onSelectSpace(ChildSpace.HOUSE) },
                            onOpenDoors = { onSelectSpace(ChildSpace.DOORS) },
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

@Composable
private fun ChildMenuTopBar(
    state: ChildHomeState,
    hasUpdateAvailable: Boolean,
    onOpenMenu: () -> Unit,
    onRepeat: () -> Unit,
) {
    val c = LocalKlemo.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MenuButton(
            hasUpdateAvailable = hasUpdateAvailable,
            onClick = onOpenMenu,
        )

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
            .size(56.dp)
            .clip(CircleShape)
            .background(c.surface)
            .border(2.dp, c.outlineStrong, CircleShape)
            .clickable(role = Role.Button) {
                fb?.key()
                onClick()
            }
            .semantics {
                contentDescription = if (hasUpdateAvailable) "Menu, mise à jour disponible" else "Menu"
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Menu, contentDescription = null, tint = c.text, modifier = Modifier.size(28.dp))
        if (hasUpdateAvailable) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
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
                .background(c.surface)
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
                .background(c.surface)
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
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LeoMascot(
            mood = if (speaking) LeoMood.SPEAKING else LeoMood.IDLE,
            size = 68.dp,
            onClick = onLeoClick,
        )
        KlemoPillButton(
            label = "",
            colors = KlemoGreen,
            onClick = onQuickPlay,
            modifier = Modifier.weight(1f),
            height = 58.dp,
            icon = Icons.Rounded.PlayArrow,
            iconSize = 38.dp,
            contentDescription = "Jouer tout de suite avec Léo",
        )
    }
}

/**
 * Grand menu graphique en 6 grandes cartes visuelles (zéro texte d'interface, zéro défilement) :
 * 1. Abécédaire A–Z   2. Lettres & Sons   3. Syllabes
 * 4. Mots              5. Imagier (Maison) 6. Parcours des 6 portes
 */
@Composable
private fun MainGraphicalMenuGrid(
    state: ChildHomeState,
    cols: Int,
    compact: Boolean,
    onOpenAlphabet: () -> Unit,
    onStartDirectMode: (SessionMode) -> Unit,
    onOpenHouse: () -> Unit,
    onOpenDoors: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = state.letterStyle
    val targetStep = state.activeTargetStep
    val preview = StepContent.previewForStep(targetStep)
    val previewWord = WordCatalog.byId[preview.wordId]
    val previewPic = previewWord?.let { PICTURE_RES[it.pictureKey] }
    val housePic = ROOM_RES[ThemeId.MAISON]
    val allWords = WordCatalog.all
    val decodableCount = remember(state.unlockedStep) {
        allWords.count { WordCatalog.isDecodableAt(it, state.unlockedStep) }
    }
    val totalGraphemes = Progression.graphemes.size.coerceAtLeast(1)
    val gap = if (compact) 8.dp else 12.dp

    val cards: List<@Composable (Modifier) -> Unit> = listOf(
        // 1. Abécédaire A–Z
        { mod ->
            GraphicalMenuCard(
                borderColor = Color(0xFF6366F1),
                bgColor = Color(0xFFEEF2FF),
                contentDescription = "Abécédaire des vingt-six lettres",
                compact = compact,
                onClick = onOpenAlphabet,
                modifier = mod,
            ) {
                AlphabetCardVisual(style = style, compact = compact)
            }
        },
        // 2. Lettres & Sons
        { mod ->
            GraphicalMenuCard(
                borderColor = Color(0xFF60A5FA),
                bgColor = Color(0xFFDBEAFE),
                contentDescription = "Jouer avec les lettres et leurs sons",
                compact = compact,
                onClick = { onStartDirectMode(SessionMode.LETTERS) },
                modifier = mod,
            ) {
                val letterSize = when {
                    compact && preview.letterId.length >= 2 -> 34.sp
                    compact -> 42.sp
                    preview.letterId.length >= 2 -> 46.sp
                    else -> 58.sp
                }
                Text(
                    formatForStyle(preview.letterId, style),
                    fontFamily = fontForStyle(style),
                    fontSize = letterSize,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E3A8A),
                )
                Icon(
                    Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = Color(0xFF0369A1),
                    modifier = Modifier.size(if (compact) 26.dp else 32.dp),
                )
            }
        },
        // 3. Syllabes
        { mod ->
            GraphicalMenuCard(
                borderColor = Color(0xFF4ADE80),
                bgColor = Color(0xFFDCFCE7),
                contentDescription = "Jouer avec les syllabes",
                compact = compact,
                onClick = { onStartDirectMode(SessionMode.SYLLABLES) },
                modifier = mod,
            ) {
                val cDisp = Progression.displayToken(preview.slideConsonant)
                val vDisp = Progression.displayToken(preview.slideVowel)
                val sylSize = when {
                    compact && (cDisp.length >= 2 || vDisp.length >= 2) -> 24.sp
                    compact -> 30.sp
                    cDisp.length >= 2 || vDisp.length >= 2 -> 28.sp
                    else -> 40.sp
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
                ) {
                    Text(
                        formatForStyle(cDisp, style),
                        fontFamily = fontForStyle(style),
                        fontSize = sylSize,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F3B57),
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF237A36),
                        modifier = Modifier.size(if (compact) 22.dp else 26.dp),
                    )
                    Text(
                        formatForStyle(vDisp, style),
                        fontFamily = fontForStyle(style),
                        fontSize = sylSize,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0369A1),
                    )
                }
            }
        },
        // 4. Mots
        { mod ->
            GraphicalMenuCard(
                borderColor = Color(0xFFFB923C),
                bgColor = Color(0xFFFFEDD5),
                contentDescription = "Jouer avec les mots",
                compact = compact,
                onClick = { onStartDirectMode(SessionMode.WORDS) },
                modifier = mod,
            ) {
                if (previewPic != null) {
                    Image(
                        painterResource(previewPic),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (compact) 52.dp else 68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(4.dp),
                    )
                }
                if (previewWord != null) {
                    val syls = previewWord.syllables.take(3)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        syls.forEachIndexed { idx, s ->
                            Text(
                                formatForStyle(s, style),
                                fontFamily = fontForStyle(style),
                                fontSize = if (compact || syls.size >= 3) 18.sp else 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (idx % 2 == 0) Color(0xFF1F3B57) else Color(0xFF0369A1),
                            )
                        }
                    }
                }
            }
        },
        // 5. Imagier (Maison des 10 pièces)
        { mod ->
            GraphicalMenuCard(
                borderColor = Color(0xFF2DD4BF),
                bgColor = Color(0xFFCCFBF1),
                contentDescription = "La maison des dix pièces et l'imagier parlant",
                compact = compact,
                onClick = onOpenHouse,
                modifier = mod,
            ) {
                if (housePic != null) {
                    Image(
                        painterResource(housePic),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (compact) 56.dp else 74.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(4.dp),
                    )
                }
                Row(
                    Modifier.fillMaxWidth(0.76f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = Color(0xFF0F766E), modifier = Modifier.size(18.dp))
                    ChildProgressBar(
                        progress = decodableCount.toFloat() / allWords.size.coerceAtLeast(1),
                        fillColor = Color(0xFF14B8A6),
                        trackColor = Color.White,
                        modifier = Modifier.weight(1f),
                        height = 9.dp,
                    )
                }
            }
        },
        // 6. Parcours des 6 portes
        { mod ->
            val hasDue = state.dueGraphemes.isNotEmpty()
            GraphicalMenuCard(
                borderColor = Color(0xFFFBBF24),
                bgColor = Color(0xFFFEF3C7),
                contentDescription = if (hasDue) "Les six portes des clés, révision prête" else "Les six portes des clés",
                badgeDot = hasDue,
                compact = compact,
                onClick = onOpenDoors,
                modifier = mod,
            ) {
                val doorPair = DOOR_COLORS[(targetStep - 1) % DOOR_COLORS.size]
                val doorShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
                Box(
                    Modifier
                        .size(width = if (compact) 48.dp else 62.dp, height = if (compact) 52.dp else 66.dp)
                        .clip(doorShape)
                        .background(doorPair.first)
                        .border(3.dp, doorPair.second, doorShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Rounded.VpnKey,
                            contentDescription = null,
                            tint = Color(0xFFFDE047),
                            modifier = Modifier.size(if (compact) 16.dp else 20.dp),
                        )
                        Text(
                            "$targetStep",
                            color = Color.White,
                            fontSize = if (compact) 18.sp else 24.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth(0.76f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                    ChildProgressBar(
                        progress = state.totalKeys.toFloat() / totalGraphemes,
                        fillColor = Color(0xFFF59E0B),
                        trackColor = Color.White,
                        modifier = Modifier.weight(1f),
                        height = 9.dp,
                    )
                }
            }
        },
    )

    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        cards.chunked(cols).forEach { rowCards ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                rowCards.forEach { card ->
                    card(Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun AlphabetCardVisual(style: LetterStyle, compact: Boolean) {
    val tiles = listOf(
        "a" to (Color(0xFFDBEAFE) to Color(0xFF1E3A8A)),
        "b" to (Color(0xFFDCFCE7) to Color(0xFF14532D)),
        "c" to (Color(0xFFFEF3C7) to Color(0xFF78350F)),
    )
    val tileSize = if (compact) 30.dp else 36.dp
    val fontSize = if (compact) 18.sp else 22.sp
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        tiles.forEach { (ch, pair) ->
            Box(
                Modifier
                    .size(tileSize)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pair.first)
                    .border(2.dp, pair.second.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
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
    Box(
        Modifier
            .size(if (compact) 28.dp else 34.dp)
            .clip(CircleShape)
            .background(Color(0xFF22C55E)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Edit,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(if (compact) 16.dp else 20.dp),
        )
    }
}

@Composable
private fun GraphicalMenuCard(
    borderColor: Color,
    bgColor: Color,
    contentDescription: String,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeDot: Boolean = false,
    content: @Composable () -> Unit,
) {
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(KlemoRadius.Card)

    Box(
        modifier
            .shadow(if (pressed) 1.dp else 4.dp, shape)
            .clip(shape)
            .background(Color.White)
            .border(4.dp, borderColor, shape)
            .clickable(interactionSource = source, indication = null, role = Role.Button) {
                fb?.key()
                onClick()
            }
            .semantics { this.contentDescription = contentDescription }
            .padding(if (compact) 7.dp else 10.dp),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(KlemoRadius.L))
                .background(bgColor),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp, Alignment.CenterVertically),
        ) {
            content()
        }
        if (badgeDot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF9F1C))
                    .border(2.dp, Color.White, CircleShape),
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

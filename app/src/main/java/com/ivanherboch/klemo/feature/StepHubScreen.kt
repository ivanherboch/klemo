package com.ivanherboch.klemo.feature

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildProgressBar
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.formatForStyle
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey

/**
 * Hub visuel unifié pour les 6 portes (étapes 1 à 6) : zéro texte d'interface, zéro défilement.
 * - Barre haute : retour discret · perles dorées (≤ 9 clés) ou barre douce (> 9 clés) · Réécouter.
 * - Trousseau adaptatif de tous les graphèmes de l'étape visible d'un coup d'œil.
 * - Gros bouton vert « Lecture » pour lancer la séance guidée.
 * - 4 cartes visuelles propres à l'étape (ex. « Klé mo » et la clé dorée sur la porte 3).
 */
@Composable
fun StepHubScreen(
    state: StepUiState,
    onBack: () -> Unit,
    onRepeat: () -> Unit,
    onPlaySound: (String) -> Unit,
    onStartMode: (SessionMode) -> Unit,
) {
    BackHandler(onBack = onBack)
    val c = LocalKlemo.current
    val twoPane = LocalIsTwoPane.current
    val stepGids = state.stepGraphemeIds

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Barre haute : retour discret (64 dp) · progression dorée · Réécouter (64 dp)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ChildBackButton(
                onClick = onBack,
                contentDescription = "Retour aux portes",
            )
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(c.surface)
                    .border(3.dp, c.gold, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Porte ${state.step} : ${state.masteredCount} clés gagnées sur ${stepGids.size}"
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = c.gold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(2.dp))
                if (stepGids.size <= 9) {
                    stepGids.forEach { gid ->
                        val mastered = state.graphemeStates[gid]?.let { SpacedReview.isMastered(it) } == true
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (mastered) c.gold else Color(0xFFDCEAF6)),
                        )
                    }
                } else {
                    ChildProgressBar(
                        progress = state.masteredCount.toFloat() / stepGids.size.coerceAtLeast(1),
                        fillColor = c.gold,
                        trackColor = Color(0xFFDCEAF6),
                        modifier = Modifier.width(128.dp),
                        height = 10.dp,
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

        if (state.mediaVolumeZero) {
            VolumeZeroStrip()
        }

        // Trousseau complet des graphèmes de l'étape sans aucun défilement horizontal.
        KeyRingGrid(state = state, twoPane = twoPane, onPlaySound = onPlaySound)

        if (twoPane) {
            Row(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeroPlayCard(
                    state = state,
                    onPlay = { onStartMode(SessionMode.GUIDED) },
                    onLeoClick = onRepeat,
                    stacked = true,
                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                )
                ActivityGrid(
                    state = state,
                    onStartMode = onStartMode,
                    modifier = Modifier.weight(1.25f).fillMaxHeight(),
                )
            }
        } else {
            HeroPlayCard(
                state = state,
                onPlay = { onStartMode(SessionMode.GUIDED) },
                onLeoClick = onRepeat,
                stacked = false,
                modifier = Modifier.fillMaxWidth(),
            )
            ActivityGrid(
                state = state,
                onStartMode = onStartMode,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

private fun balancedRows(items: List<String>, rowCount: Int): List<List<String>> {
    if (rowCount <= 1 || items.size <= 1) return listOf(items)
    val base = items.size / rowCount
    val rem = items.size % rowCount
    val out = mutableListOf<List<String>>()
    var idx = 0
    for (r in 0 until rowCount) {
        val len = base + if (r < rem) 1 else 0
        out.add(items.subList(idx, idx + len))
        idx += len
    }
    return out
}

@Composable
private fun KeyRingGrid(
    state: StepUiState,
    twoPane: Boolean,
    onPlaySound: (String) -> Unit,
) {
    val gids = state.stepGraphemeIds
    val rowCount = when {
        twoPane && gids.size <= 10 -> 1
        twoPane -> 2
        gids.size <= 12 -> 2
        else -> 3
    }
    val rows = balancedRows(gids, rowCount)
    val maxCols = rows.maxOfOrNull { it.size } ?: 5
    val tileHeight = when {
        rowCount >= 3 -> 48.dp
        maxCols >= 6 -> 52.dp
        else -> 58.dp
    }
    val gap = if (maxCols >= 6 || rowCount >= 3) 6.dp else 8.dp

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        for (row in rows) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            ) {
                for (gid in row) {
                    KeyRingTile(
                        gid = gid,
                        state = state,
                        height = tileHeight,
                        useWeight = maxCols >= 6 && row.size == maxCols && !twoPane,
                        onPlaySound = onPlaySound,
                        modifier = if (maxCols >= 6 && row.size == maxCols && !twoPane) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.width(if (twoPane && rowCount == 1) 58.dp else if (maxCols >= 6) 51.dp else 58.dp)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyRingTile(
    gid: String,
    state: StepUiState,
    height: Dp,
    useWeight: Boolean,
    onPlaySound: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val gs = state.graphemeStates[gid]
    val mastered = gs?.let { SpacedReview.isMastered(it) } == true
    val days = (gs?.successDays ?: 0).coerceIn(0, SpacedReview.MASTER_DAYS)
    val rawDisp = Progression.graphemeById[gid]?.display ?: Progression.displayToken(gid)
    val label = formatForStyle(rawDisp, state.letterStyle)
    val upper = state.letterStyle == com.ivanherboch.klemo.data.LetterStyle.UPPERCASE
    val fontSize = when {
        rawDisp.length >= 4 -> if (upper) 12.sp else 14.sp
        rawDisp.length == 3 -> if (upper) 15.sp else 17.sp
        rawDisp.length == 2 -> if (upper) 18.sp else 20.sp
        else -> if (height <= 50.dp) 21.sp else 24.sp
    }

    Column(
        modifier
            .height(height)
            .shadow(if (useWeight) 2.dp else 3.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(if (mastered) Color(0xFFFEF3C7) else c.surface)
            .border(if (height <= 50.dp) 2.5.dp else 3.dp, if (mastered) c.gold else c.outline, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button) { onPlaySound(gid) }
            .semantics(mergeDescendants = true) {
                contentDescription = when {
                    gid == "h" && mastered -> "Lettre muette h, clé gagnée"
                    gid == "h" -> "Lettre muette h"
                    mastered -> "Son $rawDisp, clé gagnée"
                    else -> "Son $rawDisp, $days jours sur 3"
                }
            }
            .padding(vertical = 3.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                label,
                fontFamily = fontForStyle(state.letterStyle),
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = if (mastered) c.goldText else c.text,
                maxLines = 1,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
            repeat(SpacedReview.MASTER_DAYS) { idx ->
                val filled = mastered || idx < days
                Box(
                    Modifier
                        .size(if (height <= 50.dp) 5.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (filled) c.gold else Color(0xFFDCEAF6)),
                )
            }
        }
    }
}

@Composable
private fun HeroPlayCard(
    state: StepUiState,
    onPlay: () -> Unit,
    onLeoClick: () -> Unit,
    stacked: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.Card)
    val base = modifier
        .shadow(5.dp, shape)
        .clip(shape)
        .background(c.surface)
        .border(4.dp, Color(0xFF4ADE80), shape)
        .padding(horizontal = 20.dp, vertical = 12.dp)

    if (stacked) {
        Column(
            base,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            LeoMascot(
                mood = if (state.speaking) LeoMood.SPEAKING else LeoMood.IDLE,
                size = 180.dp,
                onClick = onLeoClick,
            )
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onPlay,
                modifier = Modifier.fillMaxWidth(0.82f),
                height = 76.dp,
                icon = Icons.Rounded.PlayArrow,
                iconSize = 42.dp,
                contentDescription = "Lancer la séance guidée",
            )
        }
    } else {
        Row(
            base,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LeoMascot(
                mood = if (state.speaking) LeoMood.SPEAKING else LeoMood.IDLE,
                size = 82.dp,
                onClick = onLeoClick,
            )
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onPlay,
                modifier = Modifier.weight(1f),
                height = 66.dp,
                icon = Icons.Rounded.PlayArrow,
                iconSize = 40.dp,
                contentDescription = "Lancer la séance guidée",
            )
        }
    }
}

@Composable
private fun ActivityGrid(
    state: StepUiState,
    onStartMode: (SessionMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = state.letterStyle
    val preview = StepContent.previewForStep(state.step)
    val previewWord = WordCatalog.byId[preview.wordId]
    val previewPic = previewWord?.let { PICTURE_RES[it.pictureKey] }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActivityTile(
                borderColor = Color(0xFF60A5FA),
                bgColor = Color(0xFFDBEAFE),
                contentDescription = "Jouer avec les lettres et leurs sons",
                onClick = { onStartMode(SessionMode.LETTERS) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Text(
                    formatForStyle(preview.letterId, style),
                    fontFamily = fontForStyle(style),
                    fontSize = if (preview.letterId.length >= 2) 44.sp else 54.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E3A8A),
                )
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = Color(0xFF0369A1), modifier = Modifier.size(32.dp))
            }
            ActivityTile(
                borderColor = Color(0xFF4ADE80),
                bgColor = Color(0xFFDCFCE7),
                contentDescription = "Jouer avec les syllabes",
                onClick = { onStartMode(SessionMode.SYLLABLES) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                val cDisp = Progression.displayToken(preview.slideConsonant)
                val vDisp = Progression.displayToken(preview.slideVowel)
                val sylSize = if (cDisp.length >= 2 || vDisp.length >= 2) 28.sp else 38.sp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(formatForStyle(cDisp, style), fontFamily = fontForStyle(style), fontSize = sylSize, fontWeight = FontWeight.Bold, color = Color(0xFF1F3B57))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color(0xFF237A36), modifier = Modifier.size(24.dp))
                    Text(formatForStyle(vDisp, style), fontFamily = fontForStyle(style), fontSize = sylSize, fontWeight = FontWeight.Bold, color = Color(0xFF0369A1))
                }
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActivityTile(
                borderColor = Color(0xFFFB923C),
                bgColor = Color(0xFFFFEDD5),
                contentDescription = "Jouer avec les mots",
                onClick = { onStartMode(SessionMode.WORDS) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                if (previewPic != null) {
                    Image(
                        painterResource(previewPic),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(62.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(4.dp),
                    )
                }
                if (previewWord != null) {
                    val syls = previewWord.syllables.take(3)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        syls.forEachIndexed { idx, s ->
                            Text(
                                formatForStyle(s, style),
                                fontFamily = fontForStyle(style),
                                fontSize = if (syls.size >= 3) 18.sp else 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (idx % 2 == 0) Color(0xFF1F3B57) else Color(0xFF0369A1),
                            )
                        }
                    }
                }
            }
            ActivityTile(
                borderColor = Color(0xFFFBBF24),
                bgColor = Color(0xFFFEF3C7),
                contentDescription = if (state.hasDueReview) "Réviser les clés à revoir" else "Réviser les clés",
                badgeDot = state.hasDueReview,
                onClick = { onStartMode(SessionMode.REVIEW) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(48.dp))
                }
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF78350F), modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun ActivityTile(
    borderColor: Color,
    bgColor: Color,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeDot: Boolean = false,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(KlemoRadius.Card)
    Box(
        modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Color.White)
            .border(4.dp, borderColor, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(10.dp),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(KlemoRadius.L))
                .background(bgColor),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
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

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Step1Content
import com.ivanherboch.klemo.ui.ChildBackButton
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
 * Hub visuel de la porte 1 (« Premières clés ») : zéro texte d'interface, zéro défilement.
 * - Trousseau interactif des 9 sons (a, i, l, o, r, u, m, é, s) en grille 5+4 (ou 1 rangée sur tablette).
 * - Gros bouton vert « Lecture » pour lancer la séance guidée.
 * - 4 cartes visuelles : Lettres, Syllabes, Mots, Révision des clés.
 */
@Composable
fun Step1HubScreen(
    state: Step1UiState,
    onBack: () -> Unit,
    onRepeat: () -> Unit,
    onPlaySound: (String) -> Unit,
    onStartMode: (SessionMode) -> Unit,
) {
    BackHandler(onBack = onBack)
    val c = LocalKlemo.current
    val twoPane = LocalIsTwoPane.current

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Barre haute : retour discret (64 dp) · 9 perles dorées · Réécouter (64 dp)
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
                        contentDescription = "Porte 1 : ${state.masteredCount} clés gagnées sur 9"
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = c.gold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(2.dp))
                Step1Content.graphemeIds.forEach { gid ->
                    val mastered = state.graphemeStates[gid]?.let { SpacedReview.isMastered(it) } == true
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (mastered) c.gold else Color(0xFFDCEAF6)),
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

        // Trousseau complet des 9 sons visible d'un coup d'œil (sans scroll horizontal).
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

@Composable
private fun KeyRingGrid(
    state: Step1UiState,
    twoPane: Boolean,
    onPlaySound: (String) -> Unit,
) {
    if (twoPane) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            for (gid in Step1Content.graphemeIds) {
                KeyRingTile(gid = gid, state = state, onPlaySound = onPlaySound)
            }
        }
    } else {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                for (gid in Step1Content.graphemeIds.take(5)) {
                    KeyRingTile(gid = gid, state = state, onPlaySound = onPlaySound)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                for (gid in Step1Content.graphemeIds.drop(5)) {
                    KeyRingTile(gid = gid, state = state, onPlaySound = onPlaySound)
                }
            }
        }
    }
}

@Composable
private fun KeyRingTile(
    gid: String,
    state: Step1UiState,
    onPlaySound: (String) -> Unit,
) {
    val c = LocalKlemo.current
    val gs = state.graphemeStates[gid]
    val mastered = gs?.let { SpacedReview.isMastered(it) } == true
    val days = (gs?.successDays ?: 0).coerceIn(0, SpacedReview.MASTER_DAYS)
    val label = formatForStyle(gid, state.letterStyle)
    Column(
        Modifier
            .size(width = 58.dp, height = 60.dp)
            .shadow(3.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(if (mastered) Color(0xFFFEF3C7) else c.surface)
            .border(3.dp, if (mastered) c.gold else c.outline, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button) { onPlaySound(gid) }
            .semantics(mergeDescendants = true) {
                contentDescription = if (mastered) "Son $gid, clé gagnée" else "Son $gid, $days jours sur 3"
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                label,
                fontFamily = fontForStyle(state.letterStyle),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (mastered) c.goldText else c.text,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(SpacedReview.MASTER_DAYS) { idx ->
                val filled = mastered || idx < days
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (filled) c.gold else Color(0xFFDCEAF6)),
                )
            }
        }
    }
}

@Composable
private fun HeroPlayCard(
    state: Step1UiState,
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
        .padding(horizontal = 20.dp, vertical = 14.dp)

    if (stacked) {
        Column(
            base,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            LeoMascot(
                mood = if (state.speaking) LeoMood.SPEAKING else LeoMood.IDLE,
                size = 188.dp,
                onClick = onLeoClick,
            )
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onPlay,
                modifier = Modifier.fillMaxWidth(0.82f),
                height = 78.dp,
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
                size = 86.dp,
                onClick = onLeoClick,
            )
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onPlay,
                modifier = Modifier.weight(1f),
                height = 68.dp,
                icon = Icons.Rounded.PlayArrow,
                iconSize = 40.dp,
                contentDescription = "Lancer la séance guidée",
            )
        }
    }
}

@Composable
private fun ActivityGrid(
    state: Step1UiState,
    onStartMode: (SessionMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = state.letterStyle
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActivityTile(
                borderColor = Color(0xFF60A5FA),
                bgColor = Color(0xFFDBEAFE),
                inkColor = Color(0xFF1E3A8A),
                contentDescription = "Jouer avec les lettres et leurs sons",
                onClick = { onStartMode(SessionMode.LETTERS) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Text(
                    formatForStyle("a", style),
                    fontFamily = fontForStyle(style),
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E3A8A),
                )
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = Color(0xFF0369A1), modifier = Modifier.size(32.dp))
            }
            ActivityTile(
                borderColor = Color(0xFF4ADE80),
                bgColor = Color(0xFFDCFCE7),
                inkColor = Color(0xFF14532D),
                contentDescription = "Jouer avec les syllabes",
                onClick = { onStartMode(SessionMode.SYLLABLES) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(formatForStyle("m", style), fontFamily = fontForStyle(style), fontSize = 38.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1F3B57))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color(0xFF237A36), modifier = Modifier.size(28.dp))
                    Text(formatForStyle("a", style), fontFamily = fontForStyle(style), fontSize = 38.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0369A1))
                }
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActivityTile(
                borderColor = Color(0xFFFB923C),
                bgColor = Color(0xFFFFEDD5),
                inkColor = Color(0xFF7C2D12),
                contentDescription = "Jouer avec les mots",
                onClick = { onStartMode(SessionMode.WORDS) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Image(
                    painterResource(R.drawable.pic_lama),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(4.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(formatForStyle("la", style), fontFamily = fontForStyle(style), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1F3B57))
                    Text(formatForStyle("ma", style), fontFamily = fontForStyle(style), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0369A1))
                }
            }
            ActivityTile(
                borderColor = Color(0xFFFBBF24),
                bgColor = Color(0xFFFEF3C7),
                inkColor = Color(0xFF78350F),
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
    inkColor: Color,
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

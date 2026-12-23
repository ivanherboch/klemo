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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildProgressBar
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.HeroLeoPlayStage
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.PlayfulToyCard
import com.ivanherboch.klemo.ui.SunnyMeadowBackdrop
import com.ivanherboch.klemo.ui.SyllableWagonsBadge
import com.ivanherboch.klemo.ui.WordCapsuleBadge
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.formatForStyle
import com.ivanherboch.klemo.ui.icons.VpnKey

/**
 * Hub visuel unifié pour les 6 portes (étapes 1 à 6) : monde ensoleillé de Léo, zéro texte d'interface,
 * zéro défilement.
 * - Barre haute : retour discret · perles dorées (≤ 9 clés) ou barre douce (> 9 clés) · Réécouter.
 * - Trousseau adaptatif de tous les graphèmes de l'étape avec mini mot-repère sur les graphèmes
 *   contextuels ou homographes (`y`/`y:j`, `w`/`w:v`, `s:z`, `c:s`, `g:j`, `e:è`, `h`).
 * - Léo libre + gros bouton vert 3D brillant pour lancer la séance guidée.
 * - 4 cartes-jouets 3D cohérentes avec l'accueil (Lettres, Syllabes en wagons, Mots, Révision des clés).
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
    val compact = LocalCompactHeight.current
    val stepGids = state.stepGraphemeIds

    Box(Modifier.fillMaxSize()) {
        SunnyMeadowBackdrop(Modifier.fillMaxSize())

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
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
                        .background(c.surface.copy(alpha = 0.94f))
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
                ChildRepeatButton(
                    mediaVolumeZero = state.mediaVolumeZero,
                    onRepeat = onRepeat,
                )
            }

            // Trousseau complet des graphèmes de l'étape sans aucun défilement horizontal.
            KeyRingGrid(state = state, twoPane = twoPane, compact = compact, onPlaySound = onPlaySound)

            if (twoPane) {
                Row(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeroLeoPlayStage(
                        speaking = state.speaking,
                        stacked = true,
                        compact = compact,
                        onLeoClick = onRepeat,
                        onQuickPlay = { onStartMode(SessionMode.GUIDED) },
                        leoSizeOverride = if (compact) 104.dp else 172.dp,
                        playHeightOverride = if (compact) 56.dp else 74.dp,
                        playContentDescription = "Lancer la séance guidée",
                        modifier = Modifier
                            .width(if (compact) 164.dp else 236.dp)
                            .fillMaxHeight(),
                    )
                    ActivityGrid(
                        state = state,
                        compact = compact,
                        onStartMode = onStartMode,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            } else {
                HeroLeoPlayStage(
                    speaking = state.speaking,
                    stacked = false,
                    compact = false,
                    onLeoClick = onRepeat,
                    onQuickPlay = { onStartMode(SessionMode.GUIDED) },
                    leoSizeOverride = 94.dp,
                    playHeightOverride = 68.dp,
                    playContentDescription = "Lancer la séance guidée",
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                )
                ActivityGrid(
                    state = state,
                    compact = false,
                    onStartMode = onStartMode,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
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
    compact: Boolean,
    onPlaySound: (String) -> Unit,
) {
    val gids = state.stepGraphemeIds
    val displayCounts = remember(gids) {
        gids.groupingBy { (Progression.graphemeById[it]?.display ?: Progression.displayToken(it)).lowercase() }.eachCount()
    }
    val rowCount = when {
        twoPane && gids.size <= 10 -> 1
        twoPane -> 2
        gids.size <= 12 -> 2
        else -> 3
    }
    val rows = balancedRows(gids, rowCount)
    val maxCols = rows.maxOfOrNull { it.size } ?: 5
    val tileHeight = when {
        compact && rowCount >= 2 -> 42.dp
        rowCount >= 3 -> 52.dp
        maxCols >= 6 -> 54.dp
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
                    val rawDisp = (Progression.graphemeById[gid]?.display ?: Progression.displayToken(gid)).lowercase()
                    val showExampleBadge = ':' in gid ||
                        gid in setOf("y", "w", "h") ||
                        (displayCounts[rawDisp] ?: 0) > 1
                    KeyRingTile(
                        gid = gid,
                        state = state,
                        height = tileHeight,
                        useWeight = maxCols >= 6 && row.size == maxCols && !twoPane,
                        showExampleBadge = showExampleBadge,
                        onPlaySound = onPlaySound,
                        modifier = if (maxCols >= 6 && row.size == maxCols && !twoPane) {
                            Modifier.weight(1f)
                        } else {
                            val minW = when {
                                showExampleBadge -> 60.dp
                                twoPane && rowCount == 1 -> 58.dp
                                maxCols >= 6 -> 51.dp
                                else -> 58.dp
                            }
                            Modifier.width(minW)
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
    showExampleBadge: Boolean,
    onPlaySound: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val gs = state.graphemeStates[gid]
    val mastered = gs?.let { SpacedReview.isMastered(it) } == true
    val days = (gs?.successDays ?: 0).coerceIn(0, SpacedReview.MASTER_DAYS)
    val def = Progression.graphemeById[gid]
    val rawDisp = def?.display ?: Progression.displayToken(gid)
    val label = formatForStyle(rawDisp, state.letterStyle)
    val upper = state.letterStyle == LetterStyle.UPPERCASE
    val exampleWord = def?.exampleWordId?.let { WordCatalog.byId[it] }
    val examplePicRes = if (showExampleBadge) exampleWord?.let { PICTURE_RES[it.pictureKey] } else null
    val fontSize = when {
        rawDisp.length >= 4 -> if (upper) 12.sp else 14.sp
        rawDisp.length == 3 -> if (upper) 15.sp else 17.sp
        rawDisp.length == 2 -> if (upper) 18.sp else 20.sp
        examplePicRes != null -> 18.sp
        else -> if (height <= 50.dp) 21.sp else 24.sp
    }

    val tileShape = RoundedCornerShape(14.dp)
    Box(modifier.height(height)) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = 3.dp)
                .clip(tileShape)
                .background(if (mastered) Color(0xFFD97706) else Color(0xFF9CC9F0)),
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .clip(tileShape)
                .background(if (mastered) Color(0xFFFEF3C7) else c.surface)
                .border(if (height <= 50.dp) 2.dp else 2.5.dp, if (mastered) c.gold else c.outline, tileShape)
                .clickable(role = Role.Button) { onPlaySound(gid) }
                .semantics(mergeDescendants = true) {
                    val exLabel = exampleWord?.spokenWithArticle?.let { ", comme dans $it" }.orEmpty()
                    contentDescription = when {
                        gid == "h" && mastered -> "Lettre muette h$exLabel, clé gagnée"
                        gid == "h" -> "Lettre muette h$exLabel"
                        mastered -> "Son $rawDisp$exLabel, clé gagnée"
                        else -> "Son $rawDisp$exLabel, $days jours sur 3"
                    }
                }
                .padding(vertical = 3.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (useWeight) 2.dp else 3.dp),
            ) {
                Text(
                    label,
                    fontFamily = fontForStyle(state.letterStyle),
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    color = if (mastered) c.goldText else c.text,
                    maxLines = 1,
                )
                if (examplePicRes != null) {
                    Image(
                        painterResource(examplePicRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (height <= 46.dp) 15.dp else 18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White),
                    )
                }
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
}

@Composable
private fun ActivityGrid(
    state: StepUiState,
    compact: Boolean,
    onStartMode: (SessionMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = state.letterStyle
    val preview = StepContent.previewForStep(state.step)
    val previewWord = WordCatalog.byId[preview.wordId]
    val previewPic = previewWord?.let { PICTURE_RES[it.pictureKey] }
    val gap = if (compact) 10.dp else 12.dp

    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            PlayfulToyCard(
                topBg = Color(0xFFF2F9FF),
                bottomBg = Color(0xFFD6ECFF),
                borderColor = Color(0xFF38BDF8),
                edgeColor = Color(0xFF0284C7),
                contentDescription = "Jouer avec les lettres et leurs sons",
                compact = compact,
                onClick = { onStartMode(SessionMode.LETTERS) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                if (compact) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        Image(painterResource(R.drawable.menu_letters), null, contentScale = ContentScale.Fit, modifier = Modifier.size(64.dp))
                        StepLetterCubeBadge(preview.letterId, style, compact = true)
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Image(painterResource(R.drawable.menu_letters), null, contentScale = ContentScale.Fit, modifier = Modifier.weight(1f).fillMaxWidth(0.76f))
                        Spacer(Modifier.height(2.dp))
                        StepLetterCubeBadge(preview.letterId, style, compact = false)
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
                onClick = { onStartMode(SessionMode.SYLLABLES) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                val cDisp = Progression.displayToken(preview.slideConsonant)
                val vDisp = Progression.displayToken(preview.slideVowel)
                if (compact) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    ) {
                        Image(painterResource(R.drawable.menu_syllables), null, contentScale = ContentScale.Fit, modifier = Modifier.size(68.dp))
                        SyllableWagonsBadge(left = cDisp, right = vDisp, style = style, compact = true)
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Image(painterResource(R.drawable.menu_syllables), null, contentScale = ContentScale.Fit, modifier = Modifier.weight(1f).fillMaxWidth(0.84f))
                        Spacer(Modifier.height(2.dp))
                        SyllableWagonsBadge(left = cDisp, right = vDisp, style = style, compact = false)
                    }
                }
            }
        }

        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            PlayfulToyCard(
                topBg = Color(0xFFFFF9F0),
                bottomBg = Color(0xFFFFE4C2),
                borderColor = Color(0xFFFB923C),
                edgeColor = Color(0xFFC2410C),
                contentDescription = "Jouer avec les mots",
                compact = compact,
                onClick = { onStartMode(SessionMode.WORDS) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                val syls = previewWord?.syllables?.take(3).orEmpty()
                if (compact) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    ) {
                        if (previewPic != null) {
                            Image(
                                painterResource(previewPic),
                                null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(3.dp),
                            )
                        }
                        if (syls.isNotEmpty()) WordCapsuleBadge(syls, style, compact = true)
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        if (previewPic != null) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .padding(vertical = 2.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(painterResource(previewPic), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxHeight())
                            }
                        }
                        if (syls.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            WordCapsuleBadge(syls, style, compact = false)
                        }
                    }
                }
            }

            PlayfulToyCard(
                topBg = Color(0xFFFFFBEB),
                bottomBg = Color(0xFFFEF3C7),
                borderColor = Color(0xFFFBBF24),
                edgeColor = Color(0xFFD97706),
                contentDescription = if (state.hasDueReview) "Réviser les clés à revoir" else "Réviser les clés",
                badgeDot = state.hasDueReview,
                compact = compact,
                onClick = { onStartMode(SessionMode.REVIEW) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                if (compact) {
                    Row(
                        Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(44.dp))
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF78350F), modifier = Modifier.size(28.dp))
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                    ) {
                        Box(
                            Modifier
                                .size(66.dp)
                                .shadow(3.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(3.dp, Color(0xFFF59E0B), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(40.dp))
                        }
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF78350F), modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StepLetterCubeBadge(letterId: String, style: LetterStyle, compact: Boolean) {
    val label = formatForStyle(Progression.displayToken(letterId), style)
    val fontSize = when {
        compact && label.length >= 2 -> 18.sp
        compact -> 22.sp
        label.length >= 2 -> 21.sp
        else -> 25.sp
    }
    Box(
        Modifier
            .shadow(2.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(2.5.dp, Color(0xFF38BDF8), RoundedCornerShape(12.dp))
            .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 2.dp else 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontFamily = fontForStyle(style),
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1E3A8A),
            maxLines = 1,
        )
    }
}

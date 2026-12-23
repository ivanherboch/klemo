package com.ivanherboch.klemo.feature.home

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPencil
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LetterTracingCanvas
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SunnyMeadowBackdrop
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.formatForStyle
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import kotlinx.coroutines.delay

/**
 * Abécédaire parlant et tactile complet (26 lettres A–Z, zéro texte d'interface, zéro défilement) :
 * - Monde ensoleillé de Léo cohérent avec l'accueil.
 * - Mode grille : 26 lettres avec distinction visuelle voyelles/consonnes + carte mot-repère photo Montessori
 *   montrant la correspondance majuscule ↔ script et des touches-syllabes 3D parlantes.
 * - Mode tracé : ardoise carrée `LetterTracingCanvas` avec repère anti-miroir sur `b, d, p, q` en script/cursive.
 *   Lettre finie : Léo félicite, et la grande flèche verte mène à la lettre suivante.
 * - Une couleur, un sens : crayon orange pour tracer, vert pour jouer ou continuer, bleu pour écouter ou refaire.
 */
@Composable
fun AlphabetScreen(
    state: ChildHomeState,
    onBack: () -> Unit,
    onRepeat: () -> Unit,
    onSpeakLetter: (AlphabetLetter) -> Unit,
    onPlayLetters: (() -> Unit)? = null,
    onSpeakSyllable: ((WordEntry, String) -> Unit)? = null,
    onSpeakWordBySyllables: ((WordEntry) -> Unit)? = null,
    initialLetter: String = "a",
    onTraceCompleted: (AlphabetLetter) -> Unit = {},
) {
    val c = LocalKlemo.current
    val twoPane = LocalIsTwoPane.current
    val compact = LocalCompactHeight.current
    val tablet = LocalIsTablet.current

    var selectedLetter by remember(initialLetter) {
        mutableStateOf(AlphabetContent.byLetter[initialLetter] ?: AlphabetContent.letters.first())
    }
    var tracingMode by remember { mutableStateOf(false) }
    var traceCompleted by remember { mutableStateOf(false) }
    var traceSessionKey by remember { mutableStateOf(0) }

    BackHandler {
        if (tracingMode) {
            tracingMode = false
            traceCompleted = false
        } else {
            onBack()
        }
    }

    Box(Modifier.fillMaxSize()) {
        SunnyMeadowBackdrop(Modifier.fillMaxSize())

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = if (tablet) 24.dp else 14.dp, vertical = if (compact) 6.dp else if (tablet) 14.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else if (tablet) 16.dp else 10.dp),
        ) {
            // Barre haute : retour discret · bouton vert Jouer (ou pilule « a · b · c ») · Réécouter
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ChildBackButton(
                    onClick = {
                        if (tracingMode) {
                            tracingMode = false
                            traceCompleted = false
                        } else {
                            onBack()
                        }
                    },
                    contentDescription = if (tracingMode) "Retour à l'abécédaire" else "Retour au grand menu",
                )
                if (!tracingMode && onPlayLetters != null) {
                    KlemoPillButton(
                        label = "",
                        colors = KlemoGreen,
                        onClick = onPlayLetters,
                        modifier = Modifier.width(if (tablet) 156.dp else 124.dp),
                        height = if (tablet) 68.dp else 56.dp,
                        icon = Icons.Rounded.PlayArrow,
                        iconSize = if (tablet) 40.dp else 34.dp,
                        contentDescription = "Jouer avec les lettres et leurs sons",
                    )
                } else {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(c.surface)
                            .border(3.dp, c.outline, RoundedCornerShape(50))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .semantics(mergeDescendants = true) { contentDescription = "L'abécédaire des vingt-six lettres" },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (ch in listOf("a", "b", "c")) {
                            val color = when (ch) {
                                "a" -> c.blue
                                "b" -> c.green
                                else -> c.goldText
                            }
                            Text(
                                formatForStyle(ch, state.letterStyle),
                                fontFamily = fontForStyle(state.letterStyle),
                                fontSize = if (tablet) 24.sp else 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = color,
                            )
                        }
                    }
                }
                ChildRepeatButton(
                    mediaVolumeZero = state.mediaVolumeZero,
                    onRepeat = {
                        if (tracingMode) {
                            onSpeakLetter(selectedLetter)
                        } else {
                            onRepeat()
                        }
                    },
                )
            }

            if (tracingMode) {
                AlphabetTracingPane(
                    letter = selectedLetter,
                    style = state.letterStyle,
                    speaking = state.speaking,
                    completed = traceCompleted,
                    traceKey = traceSessionKey,
                    twoPane = twoPane,
                    tablet = tablet,
                    onSpeak = { onSpeakLetter(selectedLetter) },
                    onCompleted = {
                        traceCompleted = true
                        onTraceCompleted(selectedLetter)
                    },
                    onReset = {
                        traceCompleted = false
                        traceSessionKey++
                        onSpeakLetter(selectedLetter)
                    },
                    onNextLetter = {
                        val all = AlphabetContent.letters
                        val next = all[(all.indexOf(selectedLetter) + 1) % all.size]
                        selectedLetter = next
                        traceCompleted = false
                        traceSessionKey++
                        onSpeakLetter(next)
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            } else {
                val onPickLetter: (AlphabetLetter) -> Unit = { entry ->
                    selectedLetter = entry
                    onSpeakLetter(entry)
                }
                val onStartTrace: () -> Unit = {
                    traceCompleted = false
                    traceSessionKey++
                    tracingMode = true
                    onSpeakLetter(selectedLetter)
                }

                if (twoPane) {
                    Row(
                        Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (tablet) 22.dp else 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SelectedLetterCard(
                            entry = selectedLetter,
                            style = state.letterStyle,
                            stacked = true,
                            tablet = tablet,
                            readingSyllableIndex = state.readingSyllableIndex,
                            onSpeak = { onSpeakLetter(selectedLetter) },
                            onSpeakSyllable = onSpeakSyllable,
                            onSpeakWordBySyllables = onSpeakWordBySyllables,
                            onTrace = onStartTrace,
                            modifier = Modifier.weight(0.85f).fillMaxHeight(),
                        )
                        AlphabetGrid(
                            selected = selectedLetter,
                            masteredGraphemes = state.masteredGraphemes,
                            style = state.letterStyle,
                            tablet = tablet,
                            rowCounts = listOf(7, 7, 6, 6),
                            onSelect = onPickLetter,
                            modifier = Modifier.weight(1.35f).fillMaxHeight(),
                        )
                    }
                } else {
                    SelectedLetterCard(
                        entry = selectedLetter,
                        style = state.letterStyle,
                        stacked = false,
                        tablet = tablet,
                        readingSyllableIndex = state.readingSyllableIndex,
                        onSpeak = { onSpeakLetter(selectedLetter) },
                        onSpeakSyllable = onSpeakSyllable,
                        onSpeakWordBySyllables = onSpeakWordBySyllables,
                        onTrace = onStartTrace,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AlphabetGrid(
                        selected = selectedLetter,
                        masteredGraphemes = state.masteredGraphemes,
                        style = state.letterStyle,
                        tablet = tablet,
                        rowCounts = listOf(5, 5, 5, 5, 3, 3),
                        onSelect = onPickLetter,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private val VOWEL_LETTERS = setOf("a", "e", "i", "o", "u", "y")

@Composable
private fun SelectedLetterCard(
    entry: AlphabetLetter,
    style: LetterStyle,
    stacked: Boolean,
    tablet: Boolean,
    readingSyllableIndex: Int?,
    onSpeak: () -> Unit,
    onSpeakSyllable: ((WordEntry, String) -> Unit)?,
    onSpeakWordBySyllables: ((WordEntry) -> Unit)?,
    onTrace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val animEnabled = rememberAnimationsEnabled()
    val word = WordCatalog.byId[entry.exampleWordId]
    val picRes = word?.let { PICTURE_RES[it.pictureKey] }
    val stemIdx = LetterStrokes.stemStrokeIndex(entry.letter, uppercase = style == LetterStyle.UPPERCASE)
    val shape = RoundedCornerShape(if (tablet) 28.dp else KlemoRadius.Card)
    val isVowel = entry.letter in VOWEL_LETTERS
    var highlightedSyl by remember(entry.letter) { mutableStateOf<Int?>(null) }
    var discoverySyl by remember(entry.letter) { mutableStateOf<Int?>(null) }

    LaunchedEffect(highlightedSyl) {
        if (highlightedSyl != null) {
            delay(700L)
            highlightedSyl = null
        }
    }
    LaunchedEffect(entry.letter, animEnabled) {
        if (animEnabled && word != null && word.syllables.size >= 2 && readingSyllableIndex == null && onSpeakSyllable != null) {
            delay(400L)
            for (idx in word.syllables.indices) {
                if (readingSyllableIndex != null || highlightedSyl != null) break
                discoverySyl = idx
                delay(260L)
            }
            discoverySyl = null
        }
    }

    val activeSylIdx = readingSyllableIndex?.takeIf { it >= 0 } ?: highlightedSyl ?: discoverySyl
    val highlightAll = readingSyllableIndex == -1

    val companionText = if (style == LetterStyle.UPPERCASE) {
        entry.letter.lowercase()
    } else {
        entry.letter.uppercase()
    }
    val companionFont = if (style == LetterStyle.UPPERCASE) {
        fontForStyle(LetterStyle.SCRIPT)
    } else {
        fontForStyle(LetterStyle.UPPERCASE)
    }

    val letterBadge: @Composable () -> Unit = {
        Box(
            Modifier
                .width(
                    when {
                        tablet && stacked -> 168.dp
                        stacked -> 132.dp
                        tablet -> 108.dp
                        else -> 80.dp
                    },
                )
                .height(
                    when {
                        tablet && stacked -> 132.dp
                        stacked -> 112.dp
                        tablet -> 88.dp
                        else -> 68.dp
                    },
                )
                .clip(RoundedCornerShape(if (tablet) 24.dp else 20.dp))
                .background(if (isVowel) Color(0xFFDBEAFE) else Color(0xFFE0F2FE))
                .border(3.dp, if (isVowel) Color(0xFF38BDF8) else c.outline, RoundedCornerShape(if (tablet) 24.dp else 20.dp))
                .clickable(role = Role.Button, onClick = onSpeak)
                .semantics {
                    val kind = if (isVowel) "voyelle" else "lettre"
                    contentDescription = "$kind ${entry.letter}. Touche pour écouter."
                },
            contentAlignment = Alignment.Center,
        ) {
            if (stemIdx != null) {
                Box(
                    Modifier
                        .align(if (stemIdx == 0) Alignment.CenterStart else Alignment.CenterEnd)
                        .fillMaxHeight(0.76f)
                        .width(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF14B8A6)),
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(if (stacked) 6.dp else 4.dp),
            ) {
                Text(
                    formatForStyle(entry.letter, style),
                    fontFamily = fontForStyle(style),
                    fontSize = when {
                        tablet && stacked -> 66.sp
                        stacked -> 56.sp
                        tablet -> 46.sp
                        else -> 36.sp
                    },
                    fontWeight = FontWeight.Bold,
                    color = if (isVowel) Color(0xFF0C4A6E) else c.text,
                )
                Text(
                    companionText,
                    fontFamily = companionFont,
                    fontSize = when {
                        tablet && stacked -> 36.sp
                        stacked -> 30.sp
                        tablet -> 26.sp
                        else -> 20.sp
                    },
                    fontWeight = FontWeight.SemiBold,
                    color = c.blueText,
                    modifier = Modifier.padding(bottom = if (stacked) 8.dp else 4.dp),
                )
            }
        }
    }

    val photoBadge: @Composable () -> Unit = {
        if (word != null && picRes != null) {
            val picSize = when {
                tablet && stacked -> 200.dp
                stacked -> 128.dp
                tablet -> 104.dp
                else -> 74.dp
            }
            Box(
                Modifier
                    .size(picSize)
                    .clip(RoundedCornerShape(if (tablet) 20.dp else 14.dp))
                    .background(Color.White)
                    .border(2.dp, c.outline.copy(alpha = 0.7f), RoundedCornerShape(if (tablet) 20.dp else 14.dp))
                    .clickable(role = Role.Button) {
                        if (onSpeakWordBySyllables != null && word.syllables.size >= 2) {
                            onSpeakWordBySyllables(word)
                        } else {
                            onSpeak()
                        }
                    }
                    .padding(if (tablet) 8.dp else 4.dp)
                    .semantics { contentDescription = "${word.spokenWithArticle}, touche pour écouter" },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painterResource(picRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(if (stacked || tablet) 26.dp else 20.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE0F2FE)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = Color(0xFF0369A1),
                        modifier = Modifier.size(if (stacked || tablet) 16.dp else 13.dp),
                    )
                }
            }
        }
    }

    val syllableWord: @Composable () -> Unit = {
        if (word != null) {
            val wordFontSize = when {
                tablet && stacked -> if (word.syllables.size >= 3) 34.sp else 42.sp
                tablet -> 36.sp
                stacked -> if (word.syllables.size >= 3) 26.sp else 32.sp
                word.syllables.size >= 3 -> 22.sp
                else -> 26.sp
            }
            val sylTap: ((Int, String) -> Unit)? = onSpeakSyllable?.let { cb ->
                { idx, syl ->
                    discoverySyl = null
                    highlightedSyl = idx
                    cb(word, syl)
                }
            }
            SyllableWordDisplay(
                word = word,
                style = style,
                fontSize = wordFontSize,
                showArcs = true,
                showArticle = true,
                highlightedSyllableIndex = activeSylIdx,
                highlightAll = highlightAll,
                onSyllableTap = sylTap,
            )
        }
    }

    val base = modifier
        .shadow(5.dp, shape)
        .clip(shape)
        .background(c.surface)
        .border(4.dp, if (isVowel) Color(0xFF38BDF8) else c.outline, shape)
        .padding(
            horizontal = if (stacked || tablet) 18.dp else 10.dp,
            vertical = if (stacked || tablet) 14.dp else 10.dp,
        )

    if (stacked) {
        Column(
            base,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            letterBadge()
            photoBadge()
            syllableWord()
            KlemoPillButton(
                label = "",
                colors = KlemoPencil,
                onClick = onTrace,
                modifier = Modifier.fillMaxWidth(0.75f),
                height = if (tablet) 76.dp else 66.dp,
                icon = Icons.Rounded.Edit,
                iconSize = if (tablet) 38.dp else 34.dp,
                contentDescription = "Tracer la lettre ${entry.letter}",
            )
        }
    } else {
        Column(
            base,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (tablet) 12.dp else 8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                letterBadge()
                photoBadge()
                KlemoPillButton(
                    label = "",
                    colors = KlemoPencil,
                    onClick = onTrace,
                    modifier = Modifier.size(if (tablet) 70.dp else 58.dp),
                    height = if (tablet) 70.dp else 58.dp,
                    icon = Icons.Rounded.Edit,
                    iconSize = if (tablet) 34.dp else 28.dp,
                    contentDescription = "Tracer la lettre ${entry.letter}",
                )
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                syllableWord()
            }
        }
    }
}

@Composable
private fun AlphabetGrid(
    selected: AlphabetLetter,
    masteredGraphemes: Set<String>,
    style: LetterStyle,
    tablet: Boolean,
    rowCounts: List<Int>,
    onSelect: (AlphabetLetter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val rows = remember(rowCounts) {
        val out = mutableListOf<List<AlphabetLetter>>()
        var cursor = 0
        for (count in rowCounts) {
            out.add(AlphabetContent.letters.subList(cursor, (cursor + count).coerceAtMost(AlphabetContent.letters.size)))
            cursor += count
        }
        out
    }
    val gap = if (tablet) 12.dp else 8.dp
    val tileShape = RoundedCornerShape(if (tablet) 20.dp else 16.dp)

    Column(
        modifier,
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val maxInRow = rowCounts.maxOrNull() ?: 5
        for (row in rows) {
            Row(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val fraction = if (row.size < maxInRow) {
                    (row.size.toFloat() / maxInRow.toFloat()).coerceAtMost(1f)
                } else 1f
                Row(
                    Modifier.fillMaxWidth(fraction).fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    for (entry in row) {
                        val isSelected = entry.letter == selected.letter
                        val isMastered = entry.letter in masteredGraphemes
                        val isVowel = entry.letter in VOWEL_LETTERS
                        val bg = when {
                            isSelected -> Color(0xFFFFF7ED)
                            isMastered -> Color(0xFFFEF3C7)
                            isVowel -> Color(0xFFE0F2FE)
                            else -> c.surface
                        }
                        val borderColor = when {
                            isSelected -> c.select
                            isMastered -> c.gold
                            isVowel -> Color(0xFF7DD3FC)
                            else -> c.outline
                        }
                        val edgeColor = when {
                            isSelected -> Color(0xFFC2410C)
                            isMastered -> Color(0xFFD97706)
                            isVowel -> Color(0xFF38BDF8)
                            else -> Color(0xFF9CC9F0)
                        }
                        val borderWidth = if (isSelected) 4.dp else 2.5.dp
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .padding(top = if (tablet) 5.dp else 4.dp)
                                    .clip(tileShape)
                                    .background(edgeColor),
                            )
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .padding(bottom = if (tablet) 5.dp else 4.dp)
                                    .clip(tileShape)
                                    .background(bg)
                                    .border(borderWidth, borderColor, tileShape)
                                    .clickable(role = Role.Button) { onSelect(entry) }
                                    .semantics {
                                        val kind = if (isVowel) "Voyelle" else "Lettre"
                                        this.contentDescription = if (isMastered) {
                                            "$kind ${entry.letter}, clé gagnée"
                                        } else {
                                            "$kind ${entry.letter}"
                                        }
                                        this.selected = isSelected
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    formatForStyle(entry.letter, style),
                                    fontFamily = fontForStyle(style),
                                    fontSize = when {
                                        tablet -> 42.sp
                                        maxInRow >= 7 -> 26.sp
                                        else -> 28.sp
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isMastered && !isSelected -> c.goldText
                                        isVowel && !isSelected -> Color(0xFF0C4A6E)
                                        else -> c.text
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlphabetTracingPane(
    letter: AlphabetLetter,
    style: LetterStyle,
    speaking: Boolean,
    completed: Boolean,
    traceKey: Int,
    twoPane: Boolean,
    tablet: Boolean,
    onSpeak: () -> Unit,
    onCompleted: () -> Unit,
    onReset: () -> Unit,
    onNextLetter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fb = LocalFeedback.current
    val mood = when {
        completed -> LeoMood.CELEBRATING
        speaking -> LeoMood.SPEAKING
        else -> LeoMood.IDLE
    }
    val canvasBox: @Composable (Modifier) -> Unit = { m ->
        Box(m, contentAlignment = Alignment.Center) {
            androidx.compose.runtime.key(traceKey) {
                LetterTracingCanvas(
                    graphemeId = letter.letter,
                    display = letter.letter,
                    letterStyle = style,
                    completed = completed,
                    // Un simple retour tactile entre deux traits : redire toute la lettre couperait l'élan.
                    onStrokeCompleted = { fb?.key() },
                    onLetterCompleted = onCompleted,
                    modifier = Modifier
                        .widthIn(max = if (tablet) 640.dp else 460.dp)
                        .aspectRatio(1f, matchHeightConstraintsFirst = twoPane),
                )
            }
        }
    }
    // Une fois la lettre finie : refaire (bleu, petit) ou lettre suivante (vert, grand).
    val afterTrace: @Composable () -> Unit = {
        val small = if (tablet) 74.dp else 64.dp
        val big = if (tablet) 88.dp else 76.dp
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (tablet) 18.dp else 12.dp),
        ) {
            KlemoPillButton(
                label = "",
                colors = KlemoBlue,
                onClick = onReset,
                modifier = Modifier.size(small),
                height = small,
                icon = Icons.Rounded.Refresh,
                contentDescription = "Tracer encore",
            )
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onNextLetter,
                modifier = Modifier.width(big * 1.4f),
                height = big,
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                iconSize = if (tablet) 48.dp else 42.dp,
                contentDescription = "Lettre suivante",
            )
        }
    }
    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (tablet) 28.dp else 18.dp)) {
            Column(
                Modifier.widthIn(min = if (tablet) 220.dp else 184.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                LeoMascot(mood = mood, size = if (tablet) 168.dp else 124.dp, onClick = onSpeak)
                if (completed) afterTrace()
            }
            canvasBox(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (tablet) 20.dp else 12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LeoMascot(mood = mood, size = if (tablet) 140.dp else 90.dp, onClick = onSpeak)
                if (completed) afterTrace()
            }
            canvasBox(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

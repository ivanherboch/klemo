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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LetterTracingCanvas
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SunnyMeadowBackdrop
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.formatForStyle
import kotlinx.coroutines.delay

/**
 * Abécédaire parlant et tactile complet (26 lettres A–Z, zéro texte d'interface, zéro défilement) :
 * - Monde ensoleillé de Léo cohérent avec l'accueil.
 * - Mode grille : 26 lettres avec distinction visuelle voyelles/consonnes + carte mot-repère photo Montessori
 *   montrant la correspondance majuscule ↔ script et permettant d'écouter chaque syllabe au toucher.
 * - Mode tracé : ardoise plein écran `LetterTracingCanvas` avec repère anti-miroir sur `b, d, p, q` en script/cursive.
 */
@Composable
fun AlphabetScreen(
    state: ChildHomeState,
    onBack: () -> Unit,
    onRepeat: () -> Unit,
    onSpeakLetter: (AlphabetLetter) -> Unit,
    onPlayLetters: (() -> Unit)? = null,
    onSpeakSyllable: ((WordEntry, String) -> Unit)? = null,
    initialLetter: String = "a",
) {
    val c = LocalKlemo.current
    val twoPane = LocalIsTwoPane.current
    val compact = LocalCompactHeight.current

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
                .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        ) {
            // Barre haute : retour discret · bouton vert Jouer (ou pilule « a · b · c ») · Réécouter (64 dp)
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
                        modifier = Modifier.width(124.dp),
                        height = 56.dp,
                        icon = Icons.Rounded.PlayArrow,
                        iconSize = 34.dp,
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
                                fontSize = 20.sp,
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
                    onSpeak = { onSpeakLetter(selectedLetter) },
                    onCompleted = { traceCompleted = true },
                    onReset = {
                        traceCompleted = false
                        traceSessionKey++
                        onSpeakLetter(selectedLetter)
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
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SelectedLetterCard(
                            entry = selectedLetter,
                            style = state.letterStyle,
                            stacked = true,
                            onSpeak = { onSpeakLetter(selectedLetter) },
                            onSpeakSyllable = onSpeakSyllable,
                            onTrace = onStartTrace,
                            modifier = Modifier.weight(0.85f).fillMaxHeight(),
                        )
                        AlphabetGrid(
                            selected = selectedLetter,
                            masteredGraphemes = state.masteredGraphemes,
                            style = state.letterStyle,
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
                        onSpeak = { onSpeakLetter(selectedLetter) },
                        onSpeakSyllable = onSpeakSyllable,
                        onTrace = onStartTrace,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AlphabetGrid(
                        selected = selectedLetter,
                        masteredGraphemes = state.masteredGraphemes,
                        style = state.letterStyle,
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
    onSpeak: () -> Unit,
    onSpeakSyllable: ((WordEntry, String) -> Unit)?,
    onTrace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val word = WordCatalog.byId[entry.exampleWordId]
    val picRes = word?.let { PICTURE_RES[it.pictureKey] }
    val stemIdx = LetterStrokes.stemStrokeIndex(entry.letter, uppercase = style == LetterStyle.UPPERCASE)
    val shape = RoundedCornerShape(KlemoRadius.Card)
    val isVowel = entry.letter in VOWEL_LETTERS
    var highlightedSyl by remember(entry.letter) { mutableStateOf<Int?>(null) }
    androidx.compose.runtime.LaunchedEffect(highlightedSyl) {
        if (highlightedSyl != null) {
            delay(700L)
            highlightedSyl = null
        }
    }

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
                .width(if (stacked) 132.dp else 72.dp)
                .height(if (stacked) 112.dp else 64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (isVowel) Color(0xFFDBEAFE) else Color(0xFFE0F2FE))
                .border(3.dp, if (isVowel) Color(0xFF38BDF8) else c.outline, RoundedCornerShape(20.dp)),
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
                horizontalArrangement = Arrangement.spacedBy(if (stacked) 6.dp else 3.dp),
            ) {
                Text(
                    formatForStyle(entry.letter, style),
                    fontFamily = fontForStyle(style),
                    fontSize = if (stacked) 56.sp else 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isVowel) Color(0xFF0C4A6E) else c.text,
                )
                Text(
                    companionText,
                    fontFamily = companionFont,
                    fontSize = if (stacked) 30.sp else 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.blueText,
                    modifier = Modifier.padding(bottom = if (stacked) 8.dp else 4.dp),
                )
            }
        }
    }

    val wordPreview: @Composable () -> Unit = {
        if (word != null) {
            val wordFontSize = when {
                stacked -> 34.sp
                style == LetterStyle.UPPERCASE -> if (word.written.length >= 6) 16.sp else 19.sp
                else -> 21.sp
            }
            val sylTap: ((Int, String) -> Unit)? = onSpeakSyllable?.let { cb ->
                { idx, syl ->
                    highlightedSyl = idx
                    cb(word, syl)
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (picRes != null) {
                    Image(
                        painterResource(picRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (stacked) 128.dp else 68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(4.dp),
                    )
                }
                SyllableWordDisplay(
                    word = word,
                    style = style,
                    fontSize = wordFontSize,
                    showArcs = true,
                    showArticle = true,
                    highlightedSyllableIndex = highlightedSyl,
                    onSyllableTap = sylTap,
                )
            }
        }
    }

    val base = modifier
        .shadow(5.dp, shape)
        .clip(shape)
        .background(c.surface)
        .border(4.dp, if (isVowel) Color(0xFF38BDF8) else c.outline, shape)
        .clickable(role = Role.Button, onClick = onSpeak)
        .semantics {
            val wLabel = word?.spokenWithArticle.orEmpty()
            val kind = if (isVowel) "voyelle" else "lettre"
            contentDescription = "$kind ${entry.letter}, $wLabel. Touche pour écouter."
        }
        .padding(horizontal = if (stacked) 14.dp else 8.dp, vertical = 10.dp)

    if (stacked) {
        Column(
            base,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            letterBadge()
            wordPreview()
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onTrace,
                modifier = Modifier.fillMaxWidth(0.75f),
                height = 66.dp,
                icon = Icons.Rounded.Edit,
                iconSize = 34.dp,
                contentDescription = "Tracer la lettre ${entry.letter}",
            )
        }
    } else {
        Row(
            base,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            letterBadge()
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                wordPreview()
            }
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onTrace,
                modifier = Modifier.size(58.dp),
                height = 58.dp,
                icon = Icons.Rounded.Edit,
                iconSize = 28.dp,
                contentDescription = "Tracer la lettre ${entry.letter}",
            )
        }
    }
}

@Composable
private fun AlphabetGrid(
    selected: AlphabetLetter,
    masteredGraphemes: Set<String>,
    style: LetterStyle,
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

    Column(
        modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val maxInRow = rowCounts.maxOrNull() ?: 5
        for (row in rows) {
            Row(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val fraction = if (row.size < maxInRow) {
                    (row.size.toFloat() / maxInRow.toFloat()).coerceAtMost(1f)
                } else 1f
                Row(
                    Modifier.fillMaxWidth(fraction).fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (entry in row) {
                        val isSelected = entry.letter == selected.letter
                        val isMastered = entry.letter in masteredGraphemes
                        val isVowel = entry.letter in VOWEL_LETTERS
                        val tileShape = RoundedCornerShape(16.dp)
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
                                    .padding(top = 4.dp)
                                    .clip(tileShape)
                                    .background(edgeColor),
                            )
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .padding(bottom = 4.dp)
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
                                    fontSize = if (maxInRow >= 7) 26.sp else 28.sp,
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
    onSpeak: () -> Unit,
    onCompleted: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mood = when {
        completed -> LeoMood.CELEBRATING
        speaking -> LeoMood.SPEAKING
        else -> LeoMood.IDLE
    }
    if (twoPane) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                LeoMascot(mood = mood, size = 124.dp, onClick = onSpeak)
                KlemoPillButton(
                    label = "",
                    colors = KlemoGreen,
                    onClick = onReset,
                    modifier = Modifier.size(64.dp),
                    height = 64.dp,
                    icon = if (completed) Icons.Rounded.Check else Icons.Rounded.Refresh,
                    contentDescription = "Recommencer le tracé",
                )
            }
            androidx.compose.runtime.key(traceKey) {
                LetterTracingCanvas(
                    graphemeId = letter.letter,
                    display = letter.letter,
                    letterStyle = style,
                    completed = completed,
                    onStrokeCompleted = onSpeak,
                    onLetterCompleted = onCompleted,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LeoMascot(mood = mood, size = 90.dp, onClick = onSpeak)
                if (completed) {
                    KlemoPillButton(
                        label = "",
                        colors = KlemoGreen,
                        onClick = onReset,
                        modifier = Modifier.size(64.dp),
                        height = 64.dp,
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Tracer encore",
                    )
                }
            }
            androidx.compose.runtime.key(traceKey) {
                LetterTracingCanvas(
                    graphemeId = letter.letter,
                    display = letter.letter,
                    letterStyle = style,
                    completed = completed,
                    onStrokeCompleted = onSpeak,
                    onLetterCompleted = onCompleted,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
    }
}

package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.data.LetterStyle

// Touches-syllabes : bleu pâle et lilas en alternance, or pour la syllabe qu'on entend (contrastes vérifiés dans ContrastTest).
val SyllableKeyEvenBg = Color(0xFFDCE6FF)
val SyllableKeyEvenInk = Color(0xFF232A4D)
val SyllableKeyOddBg = Color(0xFFE9E1FF)
val SyllableKeyOddInk = Color(0xFF234CB0)
val SyllableKeySilent = Color(0xFF555E85)
val SyllableKeyActiveBg = Color(0xFFFFC940)
val SyllableKeyActiveInk = Color(0xFF232A4D)

/** Couleurs d'une touche-syllabe : elles alternent d'une syllabe à l'autre et changent quand la syllabe s'illumine. */
private class SyllableKeyColors(val bg: Color, val ink: Color, val silent: Color)

private fun syllableKeyColors(index: Int, highlighted: Boolean): SyllableKeyColors = when {
    highlighted -> SyllableKeyColors(SyllableKeyActiveBg, SyllableKeyActiveInk, SyllableKeyActiveInk.copy(alpha = 0.75f))
    index % 2 == 0 -> SyllableKeyColors(SyllableKeyEvenBg, SyllableKeyEvenInk, SyllableKeySilent)
    else -> SyllableKeyColors(SyllableKeyOddBg, SyllableKeyOddInk, SyllableKeySilent)
}

/** Lettres d'une syllabe : les muettes sont plus fines et plus pâles. [start] : position de la syllabe dans le mot. */
private fun WordEntry.annotatedSyllable(text: String, start: Int, ink: Color, silent: Color): AnnotatedString = buildAnnotatedString {
    text.forEachIndexed { i, letter ->
        val isSilent = start + i in silentIndices
        withStyle(SpanStyle(color = if (isSilent) silent else ink, fontWeight = if (isSilent) FontWeight.Normal else FontWeight.SemiBold)) {
            append(letter)
        }
    }
}

/**
 * Affiche un mot syllabé pour l'enfant :
 * - En lecture seule ([onSyllableTap] == null) : texte alterné à deux couleurs + arcs courbes sous chaque syllabe.
 * - En mode interactif ([onSyllableTap] != null) : chaque syllabe devient une touche parlante, un papier de couleur
 *   avec son arc, qui s'écrase sous le doigt et devient doré quand on l'entend.
 * - Supporte le « doigt de lecture » ([highlightedSyllableIndex]) et la mise en évidence globale ([highlightAll]).
 * - Lettres muettes plus fines et atténuées (jamais la couleur seule).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SyllableWordDisplay(
    word: WordEntry,
    style: LetterStyle,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 48.sp,
    showArcs: Boolean = true,
    showArticle: Boolean = false,
    revealToTalkBack: Boolean = true,
    highlightedSyllableIndex: Int? = null,
    highlightAll: Boolean = false,
    onSyllableTap: ((Int, String) -> Unit)? = null,
) {
    val c = LocalKlemo.current
    val interactive = onSyllableTap != null
    val compactKeys = fontSize < 28.sp
    val baseSize = when {
        style == LetterStyle.CURSIVE -> fontSize * 0.78f
        style == LetterStyle.UPPERCASE && fontSize >= 32.sp -> fontSize * 0.90f
        else -> fontSize
    }
    // Un long mot dont les lettres s'écartent rapetisse un peu, pour tenir encore sur sa ligne.
    val long = word.written.length >= if (LocalReadingComfort.current) 6 else 8
    val effectiveSize = if (long && (interactive || LocalReadingComfort.current)) baseSize * 0.84f else baseSize
    val description = when {
        !revealToTalkBack -> "Mot à lire : ${word.syllables.size} syllabe${if (word.syllables.size > 1) "s" else ""}"
        showArticle -> word.spokenWithArticle
        else -> word.spoken
    }

    FlowRow(
        modifier = if (interactive) modifier.semantics { contentDescription = description }
        else modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(if (interactive) (if (compactKeys) 6.dp else 10.dp) else 0.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(if (interactive) 8.dp else 0.dp, Alignment.CenterVertically),
    ) {
        if (showArticle && word.article.isNotEmpty()) {
            LearningText(
                text = if (word.article.endsWith("'")) word.article else "${word.article} ",
                style = style,
                fontSize = effectiveSize * if (interactive) 0.56f else 0.62f,
                weight = FontWeight.Medium,
                color = c.muted,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(end = if (interactive) 2.dp else 6.dp, bottom = if (interactive) 4.dp else 12.dp),
            )
        }
        var start = 0
        word.syllables.forEachIndexed { index, syllable ->
            // « nane » dans « ba-na-ne » : les deux morceaux s'éclairent ensemble.
            val withNext = word.endsSilent && index == word.syllables.lastIndex - 1 && highlightedSyllableIndex == index + 1
            val highlighted = highlightAll || highlightedSyllableIndex == index || withNext
            val displayed = formatForStyle(syllable, style)
            if (onSyllableTap != null) {
                val colors = syllableKeyColors(index, highlighted)
                SyllableKeyButton(
                    text = word.annotatedSyllable(displayed, start, colors.ink, colors.silent),
                    style = style,
                    fontSize = effectiveSize,
                    colors = colors,
                    highlighted = highlighted,
                    compact = compactKeys,
                    showArc = showArcs,
                    contentDescription = "Syllabe ${if (revealToTalkBack) syllable else index + 1}, touche pour écouter",
                    onClick = { onSyllableTap(index, syllable) },
                )
            } else {
                val color = if (index % 2 == 0) c.text else c.blue
                Column(
                    modifier = Modifier.width(IntrinsicSize.Max),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SyllableText(word.annotatedSyllable(displayed, start, color, c.muted), style, effectiveSize, lineHeight = 1.25f)
                    if (showArcs) {
                        SyllableArc(
                            color = color,
                            emphasized = highlighted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 3.dp)
                                .height(12.dp),
                        )
                    }
                }
            }
            start += syllable.length
        }
    }
}

@Composable
private fun SyllableText(text: AnnotatedString, style: LetterStyle, fontSize: TextUnit, lineHeight: Float, maxLines: Int = Int.MAX_VALUE) {
    Text(
        text = text,
        fontFamily = fontForStyle(style),
        fontSize = fontSize,
        lineHeight = fontSize * lineHeight,
        letterSpacing = letterSpacing(text, style, usual = if (style == LetterStyle.CURSIVE) 0.sp else 1.sp),
        maxLines = maxLines,
    )
}

@Composable
private fun SyllableKeyButton(
    text: AnnotatedString,
    style: LetterStyle,
    fontSize: TextUnit,
    colors: SyllableKeyColors,
    highlighted: Boolean,
    compact: Boolean,
    showArc: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    val scale by animateFloatAsState(
        if (rememberAnimationsEnabled() && highlighted) 1.07f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "sylScale",
    )
    val large = fontSize >= 44.sp
    Column(
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .squish(source)
            .width(IntrinsicSize.Max)
            .widthIn(min = if (compact) 48.dp else if (large) 72.dp else 58.dp)
            .card(colors.bg, shape = RoundedCornerShape(if (compact) 16.dp else 24.dp), depth = if (compact) 4.dp else KEY_DEPTH)
            .clickable(interactionSource = source, indication = ripple(color = colors.ink), role = Role.Button) {
                fb?.key()
                onClick()
            }
            .clearAndSetSemantics { this.contentDescription = contentDescription }
            .padding(
                horizontal = if (compact) 11.dp else if (large) 18.dp else 14.dp,
                vertical = if (compact) 6.dp else 10.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SyllableText(text, style, fontSize, lineHeight = 1.18f, maxLines = 1)
        if (showArc) {
            SyllableArc(
                color = colors.ink,
                emphasized = highlighted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 1.dp)
                    .height(if (compact) 7.dp else 10.dp),
            )
        }
    }
}

@Composable
private fun SyllableArc(
    color: Color,
    emphasized: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val strokePx = (if (emphasized) 4.dp else 2.8.dp).toPx()
        val insetX = strokePx / 2f
        val startY = strokePx / 2f
        val apexY = h - strokePx / 2f
        val controlY = 2f * apexY - startY
        val path = Path().apply {
            moveTo(insetX, startY)
            quadraticTo(w / 2f, controlY, w - insetX, startY)
        }
        drawPath(
            path = path,
            color = color.copy(alpha = if (emphasized) 1f else 0.85f),
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
    }
}

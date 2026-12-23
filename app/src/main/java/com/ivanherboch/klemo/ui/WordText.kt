package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.ivanherboch.klemo.ui.icons.VolumeUp

// Palette WCAG AA/AAA des touches-syllabes 3D parlantes.
val SyllableKeyEvenBg = Color(0xFFEBF6FF)
val SyllableKeyEvenBorder = Color(0xFF38BDF8)
val SyllableKeyEvenEdge = Color(0xFF0284C7)
val SyllableKeyEvenInk = Color(0xFF0C4A6E)

val SyllableKeyOddBg = Color(0xFFECFDF5)
val SyllableKeyOddBorder = Color(0xFF34D399)
val SyllableKeyOddEdge = Color(0xFF059669)
val SyllableKeyOddInk = Color(0xFF064E3B)
val SyllableKeyOddSilent = Color(0xFF3D6B5E)

val SyllableKeyActiveBg = Color(0xFFFEF08A)
val SyllableKeyActiveBorder = Color(0xFFF59E0B)
val SyllableKeyActiveEdge = Color(0xFFD97706)
val SyllableKeyActiveInk = Color(0xFF78350F)

/** Couleurs d'une touche-syllabe : elles alternent d'une syllabe à l'autre et changent quand la syllabe s'illumine. */
private class SyllableKeyColors(
    val bg: Color,
    val border: Color,
    val edge: Color,
    val ink: Color,
    val silent: Color,
    val accent: Color = edge,
)

@Composable
private fun syllableKeyColors(index: Int, highlighted: Boolean): SyllableKeyColors = when {
    highlighted -> SyllableKeyColors(
        bg = SyllableKeyActiveBg,
        border = SyllableKeyActiveBorder,
        edge = SyllableKeyActiveEdge,
        ink = SyllableKeyActiveInk,
        silent = SyllableKeyActiveInk.copy(alpha = 0.72f),
        accent = SyllableKeyActiveInk,
    )
    index % 2 == 0 -> SyllableKeyColors(
        bg = SyllableKeyEvenBg,
        border = SyllableKeyEvenBorder,
        edge = SyllableKeyEvenEdge,
        ink = SyllableKeyEvenInk,
        silent = LocalKlemo.current.muted,
    )
    else -> SyllableKeyColors(
        bg = SyllableKeyOddBg,
        border = SyllableKeyOddBorder,
        edge = SyllableKeyOddEdge,
        ink = SyllableKeyOddInk,
        silent = SyllableKeyOddSilent,
    )
}

/** Lettres d'une syllabe : les muettes sont plus fines et plus pâles. [start] : position de la syllabe dans le mot. */
private fun WordEntry.annotatedSyllable(text: String, start: Int, ink: Color, silent: Color): AnnotatedString = buildAnnotatedString {
    text.forEachIndexed { i, letter ->
        val isSilent = start + i in silentIndices
        withStyle(SpanStyle(color = if (isSilent) silent else ink, fontWeight = if (isSilent) FontWeight.Normal else FontWeight.Bold)) {
            append(letter)
        }
    }
}

/**
 * Affiche un mot syllabé pour l'enfant :
 * - En lecture seule ([onSyllableTap] == null) : texte alterné à deux couleurs + arcs courbes sous chaque syllabe.
 * - En mode interactif ([onSyllableTap] != null) : chaque syllabe devient une vraie **touche-jouet 3D parlante**
 *   avec tranche basse qui s'enfonce, reflet lumineux, micro-icône haut-parleur et arc intégré.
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
    val effectiveSize = if (interactive && word.written.length >= 8) baseSize * 0.84f else baseSize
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
            val highlighted = highlightAll || highlightedSyllableIndex == index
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
        letterSpacing = if (style == LetterStyle.CURSIVE) 0.sp else 1.sp,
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
    val pressed by source.collectIsPressedAsState()
    val depth = if (compact) 4.dp else 5.dp
    val corner = RoundedCornerShape(if (compact) 14.dp else 18.dp)
    val sink = rememberSink(pressed, depth)
    val scale by animateFloatAsState(
        if (rememberAnimationsEnabled() && highlighted && !pressed) 1.07f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "sylScale",
    )
    val large = fontSize >= 44.sp
    val speakerSize = if (compact) 11.dp else if (large) 16.dp else 13.dp
    val hPad = if (compact) 11.dp else if (large) 18.dp else 14.dp
    val minW = if (compact) 38.dp else if (large) 64.dp else 50.dp

    Box(
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .width(IntrinsicSize.Max)
            .widthIn(min = minW)
            .padding(bottom = depth),
    ) {
        // Tranche 3D basse
        Box(
            Modifier
                .matchParentSize()
                .offset(y = depth)
                .shadow(if (pressed) 1.dp else 3.dp, corner)
                .clip(corner)
                .background(colors.edge),
        )
        // Face interactive de la touche
        Box(
            Modifier
                .fillMaxWidth()
                .offset(y = sink)
                .clip(corner)
                .background(colors.bg)
                .border(if (highlighted) 3.dp else 2.5.dp, colors.border, corner)
                .clickable(
                    interactionSource = source,
                    indication = ripple(color = colors.accent),
                    role = Role.Button,
                ) {
                    fb?.key()
                    onClick()
                }
                .clearAndSetSemantics { this.contentDescription = contentDescription },
        ) {
            // Reflet brillant doux en haut
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .fillMaxWidth()
                    .height(if (compact) 5.dp else 8.dp)
                    .clip(PillShape)
                    .background(Color.White.copy(alpha = 0.55f)),
            )
            // Micro-icône haut-parleur signalant clairement que la syllabe parle
            Icon(
                Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = colors.accent.copy(alpha = if (highlighted) 1f else 0.78f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = if (compact) 3.dp else 4.dp, end = if (compact) 4.dp else 5.dp)
                    .size(speakerSize),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = hPad,
                        end = hPad,
                        top = if (compact) 11.dp else if (large) 18.dp else 15.dp,
                        bottom = if (compact) 4.dp else 6.dp,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SyllableText(text, style, fontSize, lineHeight = 1.18f, maxLines = 1)
                if (showArc) {
                    SyllableArc(
                        color = colors.accent,
                        emphasized = highlighted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 1.dp)
                            .height(if (compact) 7.dp else 10.dp),
                    )
                }
            }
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

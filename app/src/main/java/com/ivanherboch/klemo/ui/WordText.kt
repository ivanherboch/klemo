package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
    val family = fontForStyle(style)
    val interactive = onSyllableTap != null
    val compactKeys = fontSize < 28.sp
    val baseSize = when {
        style == LetterStyle.CURSIVE -> fontSize * 0.78f
        style == LetterStyle.UPPERCASE && fontSize >= 32.sp -> fontSize * 0.90f
        else -> fontSize
    }
    val effectiveSize = if (interactive && word.written.length >= 8) baseSize * 0.84f else baseSize
    val silentColor = c.muted
    val colorA = c.text
    val colorB = c.blue

    val spokenDescription = if (showArticle) word.spokenWithArticle else word.spoken
    val a11yDescription = if (revealToTalkBack) {
        spokenDescription
    } else {
        "Mot à lire : ${word.syllables.size} syllabe${if (word.syllables.size > 1) "s" else ""}"
    }

    val containerMod = if (!interactive) {
        modifier.clearAndSetSemantics { contentDescription = a11yDescription }
    } else {
        modifier.semantics { contentDescription = a11yDescription }
    }

    FlowRow(
        modifier = containerMod,
        horizontalArrangement = Arrangement.spacedBy(if (interactive) (if (compactKeys) 6.dp else 10.dp) else 0.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(if (interactive) 8.dp else 0.dp, Alignment.CenterVertically),
    ) {
        if (showArticle && word.article.isNotEmpty()) {
            val artText = if (word.article.endsWith("'")) word.article else "${word.article} "
            Text(
                text = formatForStyle(artText, style),
                fontFamily = family,
                fontSize = effectiveSize * if (interactive) 0.56f else 0.62f,
                fontWeight = FontWeight.Medium,
                color = c.muted,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(end = if (interactive) 2.dp else 6.dp, bottom = if (interactive) 4.dp else 12.dp),
            )
        }
        var offset = 0
        word.syllables.forEachIndexed { idx, syl ->
            val isEven = idx % 2 == 0
            val isHighlighted = highlightAll || highlightedSyllableIndex == idx
            val displayed = formatForStyle(syl, style)
            val startOffset = offset
            offset += syl.length

            if (interactive) {
                val bg = when {
                    isHighlighted -> SyllableKeyActiveBg
                    isEven -> SyllableKeyEvenBg
                    else -> SyllableKeyOddBg
                }
                val borderCol = when {
                    isHighlighted -> SyllableKeyActiveBorder
                    isEven -> SyllableKeyEvenBorder
                    else -> SyllableKeyOddBorder
                }
                val edgeCol = when {
                    isHighlighted -> SyllableKeyActiveEdge
                    isEven -> SyllableKeyEvenEdge
                    else -> SyllableKeyOddEdge
                }
                val inkCol = when {
                    isHighlighted -> SyllableKeyActiveInk
                    isEven -> SyllableKeyEvenInk
                    else -> SyllableKeyOddInk
                }
                val keySilentCol = when {
                    isHighlighted -> SyllableKeyActiveInk.copy(alpha = 0.72f)
                    isEven -> c.muted
                    else -> SyllableKeyOddSilent
                }
                val annotated = buildAnnotatedString {
                    for (i in displayed.indices) {
                        val isSilent = (startOffset + i) in word.silentIndices
                        pushStyle(
                            SpanStyle(
                                color = if (isSilent) keySilentCol else inkCol,
                                fontWeight = if (isSilent) FontWeight.Normal else FontWeight.Bold,
                            ),
                        )
                        append(displayed[i])
                        pop()
                    }
                }
                val sylDesc = if (revealToTalkBack) "Syllabe $syl, touche pour écouter" else "Syllabe ${idx + 1}, touche pour écouter"
                SyllableKeyButton(
                    annotated = annotated,
                    family = family,
                    fontSize = effectiveSize,
                    letterSpacing = if (style == LetterStyle.CURSIVE) 0.sp else 1.sp,
                    bg = bg,
                    borderColor = borderCol,
                    edgeColor = edgeCol,
                    accentColor = if (isHighlighted) SyllableKeyActiveInk else edgeCol,
                    isHighlighted = isHighlighted,
                    compact = compactKeys,
                    showArc = showArcs,
                    contentDescription = sylDesc,
                    onClick = { onSyllableTap!!(idx, syl) },
                )
            } else {
                val sylColor = if (isEven) colorA else colorB
                val annotated = buildAnnotatedString {
                    for (i in displayed.indices) {
                        val isSilent = (startOffset + i) in word.silentIndices
                        pushStyle(
                            SpanStyle(
                                color = if (isSilent) silentColor else sylColor,
                                fontWeight = if (isSilent) FontWeight.Normal else FontWeight.Bold,
                            ),
                        )
                        append(displayed[i])
                        pop()
                    }
                }
                Column(
                    modifier = Modifier.width(IntrinsicSize.Max),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = annotated,
                        fontFamily = family,
                        fontSize = effectiveSize,
                        lineHeight = effectiveSize * 1.25f,
                        letterSpacing = if (style == LetterStyle.CURSIVE) 0.sp else 1.sp,
                    )
                    if (showArcs) {
                        SyllableArc(
                            color = sylColor,
                            emphasized = isHighlighted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 3.dp)
                                .height(12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyllableKeyButton(
    annotated: androidx.compose.ui.text.AnnotatedString,
    family: androidx.compose.ui.text.font.FontFamily,
    fontSize: TextUnit,
    letterSpacing: TextUnit,
    bg: Color,
    borderColor: Color,
    edgeColor: Color,
    accentColor: Color,
    isHighlighted: Boolean,
    compact: Boolean,
    showArc: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val fb = LocalFeedback.current
    val animEnabled = rememberAnimationsEnabled()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = if (compact) 4.dp else 5.dp
    val corner = RoundedCornerShape(if (compact) 14.dp else 18.dp)
    val targetSink = if (pressed) depth else 0.dp
    val sink by animateDpAsState(targetSink, spring(stiffness = Spring.StiffnessHigh), label = "sylSink")
    val effectiveSink = if (animEnabled) sink else targetSink
    val targetScale = if (animEnabled && isHighlighted && !pressed) 1.07f else 1f
    val scale by animateFloatAsState(
        targetScale,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "sylScale",
    )
    val speakerSize = when {
        compact -> 11.dp
        fontSize >= 44.sp -> 16.dp
        else -> 13.dp
    }
    val hPad = if (compact) 11.dp else if (fontSize >= 44.sp) 18.dp else 14.dp
    val minW = if (compact) 38.dp else if (fontSize >= 44.sp) 64.dp else 50.dp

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
                .background(edgeColor),
        )
        // Face interactive de la touche
        Box(
            Modifier
                .fillMaxWidth()
                .offset(y = effectiveSink)
                .clip(corner)
                .background(bg)
                .border(if (isHighlighted) 3.dp else 2.5.dp, borderColor, corner)
                .clickable(
                    interactionSource = source,
                    indication = ripple(color = accentColor),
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
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.55f)),
            )
            // Micro-icône haut-parleur signalant clairement que la syllabe parle
            Icon(
                Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = accentColor.copy(alpha = if (isHighlighted) 1f else 0.78f),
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
                        top = if (compact) 11.dp else if (fontSize >= 44.sp) 18.dp else 15.dp,
                        bottom = if (compact) 4.dp else 6.dp,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = annotated,
                    fontFamily = family,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.18f,
                    letterSpacing = letterSpacing,
                    maxLines = 1,
                )
                if (showArc) {
                    SyllableArc(
                        color = accentColor,
                        emphasized = isHighlighted,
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

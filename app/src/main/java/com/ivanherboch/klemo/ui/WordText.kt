package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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

/**
 * Affiche un mot syllabé pour l'enfant :
 * - deux couleurs contrastées alternées par syllabe (`#1F3B57` et `#0369A1`),
 * - un arc courbe sous chaque syllabe (jamais la couleur seule),
 * - lettres muettes en gris (`#4A6785`) ET plus fines (`FontWeight.Normal`),
 * - supporte le « doigt de lecture » ([highlightedSyllableIndex]) et le toucher par syllabe ([onSyllableTap]),
 * - respecte le style choisi (majuscules, script, cursive scolaire Playwrite France).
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
    onSyllableTap: ((Int, String) -> Unit)? = null,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val family = fontForStyle(style)
    val effectiveSize = when {
        style == LetterStyle.CURSIVE -> fontSize * 0.78f
        style == LetterStyle.UPPERCASE && fontSize >= 32.sp -> fontSize * 0.90f
        else -> fontSize
    }
    val silentColor = c.muted
    val colorA = c.text
    val colorB = c.blue

    val spokenDescription = if (showArticle) word.spokenWithArticle else word.spoken
    val a11yDescription = if (revealToTalkBack) {
        spokenDescription
    } else {
        "Mot à lire : ${word.syllables.size} syllabe${if (word.syllables.size > 1) "s" else ""}"
    }

    val containerMod = if (onSyllableTap == null) {
        modifier.clearAndSetSemantics { contentDescription = a11yDescription }
    } else {
        modifier.semantics { contentDescription = a11yDescription }
    }

    FlowRow(
        modifier = containerMod,
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (showArticle && word.article.isNotEmpty()) {
            val artText = if (word.article.endsWith("'")) word.article else "${word.article} "
            Text(
                text = formatForStyle(artText, style),
                fontFamily = family,
                fontSize = effectiveSize * 0.62f,
                fontWeight = FontWeight.Medium,
                color = c.muted,
                modifier = Modifier.padding(end = 6.dp, bottom = 12.dp),
            )
        }
        var offset = 0
        word.syllables.forEachIndexed { idx, syl ->
            val sylColor = if (idx % 2 == 0) colorA else colorB
            val isHighlighted = highlightedSyllableIndex == idx
            val displayed = formatForStyle(syl, style)
            val startOffset = offset
            val annotated = buildAnnotatedString {
                for (i in displayed.indices) {
                    val isSilent = (startOffset + i) in word.silentIndices
                    val ch = displayed[i]
                    pushStyle(
                        SpanStyle(
                            color = if (isSilent) silentColor else sylColor,
                            fontWeight = if (isSilent) FontWeight.Normal else FontWeight.Bold,
                        ),
                    )
                    append(ch)
                    pop()
                }
            }
            offset += syl.length

            val pillShape = RoundedCornerShape(10.dp)
            var sylMod = Modifier
                .width(IntrinsicSize.Max)
                .clip(pillShape)
            if (isHighlighted) {
                sylMod = sylMod
                    .background(Color(0xFFFEF3C7))
                    .border(1.5.dp, Color(0xFFF59E0B), pillShape)
            }
            if (onSyllableTap != null) {
                val sylDesc = if (revealToTalkBack) "Syllabe $syl" else "Syllabe ${idx + 1}"
                sylMod = sylMod
                    .clickable(role = Role.Button) {
                        fb?.key()
                        onSyllableTap(idx, syl)
                    }
                    .clearAndSetSemantics { contentDescription = sylDesc }
            }

            Column(
                modifier = sylMod,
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
                        color = if (isHighlighted) Color(0xFFD97706) else sylColor,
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

@Composable
private fun SyllableArc(
    color: Color,
    emphasized: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val strokePx = (if (emphasized) 4.5.dp else 3.dp).toPx()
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

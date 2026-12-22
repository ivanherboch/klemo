package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
 * - respecte le style choisi (script, capitales, cursive scolaire Playwrite France).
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
) {
    val c = LocalKlemo.current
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

    FlowRow(
        modifier = modifier.clearAndSetSemantics { contentDescription = a11yDescription },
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
private fun SyllableArc(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val strokePx = 3.dp.toPx()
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
            color = color.copy(alpha = 0.85f),
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
    }
}

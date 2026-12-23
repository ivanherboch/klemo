package com.ivanherboch.klemo.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Taille minimale d'un texte dans l'application (labelSmall). */
val MIN_TEXT = 11.sp

/**
 * Texte qui s'adapte à la place disponible sans jamais descendre sous 11 sp :
 * au-delà, il passe à la ligne (jusqu'à [maxLines]) puis se termine par « … ».
 * Respecte l'échelle de police du système et utilise des chiffres tabulaires.
 */
@Composable
fun AutoText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKlemo.current.text,
    maxSize: TextUnit = 14.sp,
    minSize: TextUnit = 12.sp,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
) {
    val lo = if (minSize.value < MIN_TEXT.value) MIN_TEXT else minSize
    val hi = if (maxSize.value < lo.value) lo else maxSize
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontWeight = weight,
            textAlign = align,
            lineHeight = 1.25.em,
            fontFamily = LocalKlemoFont.current,
            fontFeatureSettings = TNUM,
        ),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = lo, maxFontSize = hi, stepSize = 0.5.sp),
    )
}

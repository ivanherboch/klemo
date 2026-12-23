package com.ivanherboch.klemo.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.icons.VolumeUp

/** Lettre, syllabe ou mot à lire, dans l'écriture choisie par les parents. */
@Composable
fun LearningText(
    text: String,
    style: LetterStyle,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = LocalKlemo.current.text,
    weight: FontWeight = FontWeight.SemiBold,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        formatForStyle(text, style),
        fontFamily = fontForStyle(style),
        fontSize = fontSize,
        fontWeight = weight,
        color = color,
        maxLines = maxLines,
        modifier = modifier,
    )
}

/** Lettre aussi grande que possible dans la place donnée par [modifier], jusqu'à [maxSize], sans jamais être coupée, même en cursive. */
@Composable
fun FittedLetter(
    letter: String,
    style: LetterStyle,
    modifier: Modifier = Modifier,
    maxSize: TextUnit = 400.sp,
    color: Color = LocalKlemo.current.text,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BasicText(
            text = formatForStyle(letter, style),
            style = TextStyle(color = color, fontFamily = fontForStyle(style), fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = maxSize, stepSize = 2.sp),
        )
    }
}

/**
 * Image d'apprentissage affichée en entier ; sa description est portée par la carte qui la contient.
 * [paper] : couleur de la carte. Toutes les photos sont prises sur fond blanc pur : multipliées par cette couleur,
 * elles semblent posées dessus, sans rectangle blanc.
 */
@Composable
fun Picture(@DrawableRes res: Int, modifier: Modifier = Modifier, contentDescription: String? = null, paper: Color? = null) {
    Image(
        painterResource(res),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        colorFilter = paper?.let { ColorFilter.tint(it, BlendMode.Modulate) },
        modifier = modifier,
    )
}

/** Pastille haut-parleur : ce qu'elle décore se fait entendre au toucher. */
@Composable
fun SpeakerBadge(
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(KlemoSpeakBg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = KlemoBlue, modifier = Modifier.size(iconSize))
    }
}

/** Coche verte posée sur la bonne réponse : jamais la couleur seule. */
@Composable
fun CheckBadge(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(KlemoGreen),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

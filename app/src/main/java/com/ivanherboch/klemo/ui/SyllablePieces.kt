package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.data.LetterStyle

private val JOINED = 3.dp
private val APART = 36.dp
private const val QUIET_ALPHA = 0.35f

/**
 * Une syllabe en deux morceaux, aux couleurs de « Fais glisser la lettre orange » : collés, ils se lisent ensemble ;
 * ils s'écartent quand Léo dit l'un des deux ([spokenPiece] vaut 0 ou 1), puis se recollent. La largeur totale ne change
 * jamais : dans [FitInside], rien ne saute. [onPiece] : le morceau touché, s'ils se touchent.
 */
@Composable
fun SyllablePieces(
    syllable: SyllableOption,
    style: LetterStyle,
    modifier: Modifier = Modifier,
    spokenPiece: Int? = null,
    onPiece: ((Int) -> Unit)? = null,
) {
    val animations = rememberAnimationsEnabled()
    val gap by animateDpAsState(
        if (spokenPiece == 0 || spokenPiece == 1) APART else JOINED,
        if (animations) spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow) else snap(),
        label = "syllableGap",
    )
    val texts = listOf(syllable.consonantId, syllable.vowelId).map(Progression::displayToken)
    Row(
        modifier.padding(horizontal = ((APART - gap) / 2).coerceAtLeast(0.dp)),
        horizontalArrangement = Arrangement.spacedBy(gap.coerceIn(0.dp, APART)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        texts.forEachIndexed { index, text ->
            val first = index == 0
            val alpha by animateFloatAsState(
                if (spokenPiece == null || spokenPiece < 0 || spokenPiece == index) 1f else QUIET_ALPHA,
                if (animations) spring() else snap(),
                label = "pieceAlpha",
            )
            val shape = RoundedCornerShape(
                topStart = if (first) 32.dp else 8.dp,
                bottomStart = if (first) 32.dp else 8.dp,
                topEnd = if (first) 8.dp else 32.dp,
                bottomEnd = if (first) 8.dp else 32.dp,
            )
            Box(
                Modifier
                    .graphicsLayer { this.alpha = alpha }
                    .widthIn(min = 112.dp)
                    .height(128.dp)
                    .thick(shape, KEY_DEPTH, edgeOf(if (first) KlemoConsonant else KlemoVowelBg))
                    .clip(shape)
                    .background(faceOf(if (first) KlemoConsonant else KlemoVowelBg))
                    .then(if (onPiece == null) Modifier else Modifier.clickable(role = Role.Button) { onPiece(index) })
                    .semantics { if (onPiece != null) contentDescription = "Son $text, touche pour écouter" }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                LearningText(
                    text,
                    style,
                    fontSize = when {
                        text.length >= 3 -> 58.sp
                        text.length == 2 -> 66.sp
                        else -> 78.sp
                    } * if (style == LetterStyle.CURSIVE) 0.78f else 1f,
                    color = if (first) LocalKlemo.current.text else KlemoVowelInk,
                    maxLines = 1,
                )
            }
        }
    }
}

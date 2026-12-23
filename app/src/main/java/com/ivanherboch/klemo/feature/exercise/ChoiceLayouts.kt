package com.ivanherboch.klemo.feature.exercise

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.CheckBadge
import com.ivanherboch.klemo.ui.KlemoColors
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoSuccessBg
import com.ivanherboch.klemo.ui.KlemoSuccessEdge
import com.ivanherboch.klemo.ui.KlemoSuccessInk
import com.ivanherboch.klemo.ui.KlemoToyEdge
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled

/** Un choix écrit : une lettre, un son ou une syllabe. */
internal data class TextChoice(val id: String, val text: String, val description: String, val fontSize: Int)

/** Ce que l'enfant voit d'un choix, selon ses essais. */
private class ChoiceStatus(session: ExerciseSessionState, id: String, correctId: String) {
    /** Bonne réponse trouvée ou montrée. */
    val highlighted = id == correctId && session.isSettled
    val eliminated = id in session.eliminatedIds
    val triedWrong = id in session.triedWrongIds && id != correctId

    val targetAlpha = when {
        eliminated -> 0f
        triedWrong -> 0.45f
        else -> 1f
    }

    /** Un choix écarté reste à plat : il n'invite plus à appuyer. */
    val depth = if (eliminated || triedWrong) 0.dp else 5.dp

    fun borderColor(colors: KlemoColors) = when {
        highlighted -> colors.green
        triedWrong -> colors.outline.copy(alpha = 0.55f)
        else -> colors.outline
    }
}

/** « Touche la lettre… » ou « Touche la syllabe… » : une rangée de grandes cartes écrites. */
@Composable
internal fun TextChoiceLayout(
    mood: LeoMood,
    choices: List<TextChoice>,
    correctId: String,
    session: ExerciseSessionState,
    style: LetterStyle,
    cardHeight: Dp,
    onLeoClick: () -> Unit,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extraSize = adaptive(phone = 0, tablet = 14)
    LeoStage(
        mood = mood,
        onLeoClick = onLeoClick,
        sideLeo = adaptive(phone = 132.dp, tablet = 172.dp),
        topLeo = adaptive(phone = 128.dp, tablet = 172.dp),
        topArrangement = Arrangement.SpaceEvenly,
        fill = false,
        modifier = modifier,
    ) { m ->
        Row(
            m,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 20.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            choices.forEach { choice ->
                ChoiceTextCard(
                    choice = choice,
                    status = ChoiceStatus(session, choice.id, correctId),
                    style = style,
                    fontSize = choice.fontSize + extraSize,
                    onClick = { onChoice(choice.id) },
                    modifier = Modifier.weight(1f).height(cardHeight),
                )
            }
        }
    }
}

@Composable
private fun ChoiceTextCard(
    choice: TextChoice,
    status: ChoiceStatus,
    style: LetterStyle,
    fontSize: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val alpha by animateFloatAsState(status.targetAlpha, label = "choiceAlpha")
    ToyKey(
        contentDescription = choice.description,
        edgeColor = if (status.highlighted) KlemoSuccessEdge else KlemoToyEdge,
        border = BorderStroke(if (status.highlighted) 5.dp else 3.5.dp, status.borderColor(c)),
        face = SolidColor(if (status.highlighted) KlemoSuccessBg else Color.White),
        depth = status.depth,
        enabled = !status.eliminated,
        onClick = onClick,
        modifier = modifier.alpha(alpha),
    ) {
        LearningText(choice.text, style, fontSize.sp, color = if (status.highlighted) KlemoSuccessInk else c.text)
        if (status.highlighted) CheckBadge(Modifier.align(Alignment.TopEnd).padding(8.dp))
    }
}

/** « Touche l'image… » : Léo et les photos à choisir. */
@Composable
internal fun PictureChoiceLayout(
    mood: LeoMood,
    choiceWordIds: List<String>,
    correctId: String,
    session: ExerciseSessionState,
    highlightedWordId: String?,
    onLeoClick: () -> Unit,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LeoStage(
        mood = mood,
        onLeoClick = onLeoClick,
        sideLeo = adaptive(phone = 120.dp, tablet = 160.dp),
        topLeo = adaptive(phone = 104.dp, tablet = 152.dp),
        sideGap = adaptive(phone = 16.dp, tablet = 24.dp),
        modifier = modifier,
    ) { m ->
        PhotoChoicesGrid(choiceWordIds, correctId, session, highlightedWordId, onChoice, m)
    }
}

/**
 * Grille réactive des choix photo sans jamais rogner ni déborder :
 * - 4 images : 2×2.
 * - 3 images en portrait : pyramide 2 + 1 dimensionnée selon min(largeur, hauteur).
 * - 3 images en paysage/tablette : 1 ligne de 3 grandes cartes carrées bornées par la hauteur disponible.
 */
@Composable
internal fun PhotoChoicesGrid(
    choiceWordIds: List<String>,
    correctId: String,
    session: ExerciseSessionState,
    highlightedWordId: String?,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = adaptive(phone = 12.dp, tablet = 18.dp)
    val photo: @Composable (String, Modifier) -> Unit = { wordId, m ->
        PhotoChoiceCard(
            wordId = wordId,
            status = ChoiceStatus(session, wordId, correctId),
            spokenHighlight = wordId == highlightedWordId,
            revealLabel = session.isSettled,
            onClick = { onChoice(wordId) },
            modifier = m,
        )
    }
    val columns = if (choiceWordIds.size == 3 && !LocalIsTwoPane.current) 2 else choiceWordIds.size.coerceAtLeast(1)
    if (choiceWordIds.size == 4) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
            for (row in choiceWordIds.chunked(2)) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (wordId in row) photo(wordId, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
        return
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val rows = choiceWordIds.chunked(columns)
        val byWidth = (maxWidth - gap * (columns - 1)) / columns
        val byHeight = if (constraints.hasBoundedHeight) (maxHeight - gap * (rows.size - 1)) / rows.size.coerceAtLeast(1) else byWidth
        val cardSize = minOf(byWidth, byHeight).coerceAtLeast(if (rows.size > 1) 96.dp else 100.dp)
        Column(
            verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            for (row in rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (wordId in row) photo(wordId, Modifier.size(cardSize))
                }
            }
        }
    }
}

/** Photo à toucher ; elle grossit un peu quand Léo la nomme. */
@Composable
private fun PhotoChoiceCard(
    wordId: String,
    status: ChoiceStatus,
    spokenHighlight: Boolean,
    revealLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val word = WordCatalog.byId[wordId]
    val named = spokenHighlight && !status.eliminated && !status.highlighted
    val alpha by animateFloatAsState(status.targetAlpha, label = "photoAlpha")
    val animations = rememberAnimationsEnabled()
    val scale by animateFloatAsState(if (named && animations) 1.04f else 1f, label = "photoScale")
    ToyKey(
        contentDescription = if (revealLabel && word != null) word.spokenWithArticle else "Image à choisir",
        edgeColor = when {
            status.highlighted -> KlemoSuccessEdge
            named -> KlemoOrange.first
            else -> KlemoToyEdge
        },
        border = BorderStroke(if (status.highlighted || named) 5.dp else 3.5.dp, if (named) c.select else status.borderColor(c)),
        depth = status.depth,
        enabled = !status.eliminated,
        contentPadding = 10.dp,
        onClick = onClick,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(alpha),
    ) {
        word?.let { PICTURE_RES[it.pictureKey] }?.let { Picture(it, Modifier.fillMaxSize(0.92f)) }
        if (status.highlighted) CheckBadge(Modifier.align(Alignment.TopEnd))
    }
}

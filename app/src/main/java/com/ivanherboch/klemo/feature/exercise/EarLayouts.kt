package com.ivanherboch.klemo.feature.exercise

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.ui.CheckBadge
import com.ivanherboch.klemo.ui.DrumPicture
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.KlemoSuccessBg
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SyllableDots
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.rememberIdle

/** Silence devant le tambour avant que la main ne montre où taper. */
private const val DRUM_HINT_MS = 2_500L

/** L'image du mot, entière et sans rien d'écrit, et ce qu'on en fait : côte à côte en paysage, l'une sous l'autre en portrait. */
@Composable
private fun EarStage(wordId: String, onListen: () -> Unit, modifier: Modifier, game: @Composable (Modifier) -> Unit) {
    val picture: @Composable () -> Unit = {
        WordCatalog.byId[wordId]?.let { PICTURE_RES[it.pictureKey] }?.let { WordPictureCard(it, onListen) }
    }
    if (LocalIsTwoPane.current) {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 32.dp)),
        ) {
            Box(Modifier.weight(0.75f), contentAlignment = Alignment.Center) { picture() }
            game(Modifier.weight(1.25f).fillMaxHeight())
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.padding(top = 6.dp)) { picture() }
            game(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

/**
 * Un tambour géant : chaque coup dit la syllabe suivante et ajoute un rond. Les ronds n'apparaissent qu'au fur et à mesure,
 * pour que l'enfant compte ce qu'il entend. [demoIndex] : syllabe que Léo est en train de montrer.
 */
@Composable
internal fun DrumLayout(
    ex: Exercise.SyllableDrum,
    session: ExerciseSessionState,
    demoIndex: Int?,
    speaking: Boolean,
    onListen: () -> Unit,
    onBeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val beats = session.assembledTiles.size
    val dots = if (session.isSettled) OralWords.count(ex.wordId) else maxOf(beats, (demoIndex ?: -1) + 1)
    val showHand = rememberIdle(ex.id to beats to speaking, DRUM_HINT_MS, enabled = !speaking && !session.isSettled)
    val dotSize = adaptive(phone = 34.dp, compact = 26.dp, tablet = 46.dp)
    EarStage(ex.wordId, onListen, modifier) { m ->
        Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(dotSize * 1.9f), contentAlignment = Alignment.Center) { SyllableDots(dots, dotSize, gap = dotSize * 0.6f) }
            Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
                ToyKey(
                    contentDescription = "Tambour : tape une fois par syllabe",
                    onClick = onBeat,
                    color = Color.Transparent,
                    shape = RoundedCornerShape(adaptive(phone = 48.dp, tablet = 72.dp)),
                    rippleColor = Color.White,
                    contentPadding = 6.dp,
                    modifier = Modifier
                        .widthIn(max = adaptive(phone = 340.dp, tablet = 520.dp))
                        .aspectRatio(1.2f, matchHeightConstraintsFirst = LocalIsTwoPane.current),
                ) {
                    DrumPicture(Modifier.fillMaxSize())
                    if (showHand) HandHint(size = adaptive(phone = 78.dp, tablet = 110.dp))
                }
            }
        }
    }
}

/** « Combien de syllabes ? » : on touche la carte qui a autant de ronds. */
@Composable
internal fun SyllableCountLayout(
    ex: Exercise.SyllableCount,
    session: ExerciseSessionState,
    onListen: () -> Unit,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) = EarStage(ex.wordId, onListen, modifier) { m ->
    Column(
        m.padding(vertical = adaptive(phone = 12.dp, compact = 4.dp, tablet = 24.dp)).widthIn(max = adaptive(phone = 460.dp, tablet = 620.dp)),
        verticalArrangement = Arrangement.spacedBy(adaptive(phone = 14.dp, compact = 8.dp, tablet = 22.dp), Alignment.CenterVertically),
    ) {
        for (count in ex.choices) {
            DotsCard(
                count = count,
                status = ChoiceStatus(session, count.toString(), OralWords.count(ex.wordId).toString()),
                onClick = { onChoice(count.toString()) },
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth().height(adaptive(phone = 116.dp, compact = 84.dp, tablet = 156.dp)),
            )
        }
    }
}

@Composable
private fun DotsCard(count: Int, status: ChoiceStatus, onClick: () -> Unit, modifier: Modifier) {
    val alpha by animateFloatAsState(status.targetAlpha, label = "dotsAlpha")
    ToyKey(
        contentDescription = if (count == 1) "1 syllabe" else "$count syllabes",
        color = if (status.highlighted) KlemoSuccessBg else Color.White,
        ring = LocalKlemo.current.green.takeIf { status.highlighted },
        enabled = !status.eliminated,
        onClick = onClick,
        modifier = modifier.alpha(alpha),
    ) {
        // Même taille de rond partout : seul leur nombre change d'une carte à l'autre.
        val dot = adaptive(phone = 46.dp, compact = 38.dp, tablet = 64.dp)
        SyllableDots(count, size = dot, gap = dot * 0.5f)
        if (status.highlighted) CheckBadge(Modifier.align(Alignment.TopEnd).padding(10.dp))
    }
}

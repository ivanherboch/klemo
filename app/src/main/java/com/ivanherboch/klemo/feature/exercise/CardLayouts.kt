package com.ivanherboch.klemo.feature.exercise

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.ui.CheckBadge
import com.ivanherboch.klemo.ui.FaceArt
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.KlemoSuccessBg
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.ThingsArt
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.rememberIdle

/** Silence devant les objets à donner avant que la main ne montre où toucher. */
private const val GIVE_HINT_MS = 2_500L

/** Une question de Léo et des cartes à toucher, avec une grande image à regarder s'il en faut une. */
@Composable
internal fun PickCardLayout(
    ex: Exercise.PickCard,
    mood: LeoMood,
    session: ExerciseSessionState,
    onListen: () -> Unit,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val card: @Composable (Int, Modifier) -> Unit = { index, m ->
        FaceCard(ex.cards[index], ChoiceStatus(session, index.toString(), ex.right.toString()), { onChoice(index.toString()) }, m)
    }
    val game: @Composable (Modifier) -> Unit = { m ->
        val stage = ex.stage
        when {
            stage != null -> StageAndCards(stage, ex.cards.size, m, card)
            // Des longueurs se comparent côte à côte, posées sur la même ligne.
            ex.cards.first() is Face.Pencil -> CardRow(ex.cards.size, Modifier.heightIn(max = adaptive(phone = 380.dp, tablet = 560.dp)).then(m), card)
            else -> ChoiceGrid(ex.cards.size, m, card)
        }
    }
    // Sur un téléphone couché, la grande image prend la place de Léo ; le haut-parleur reste en haut à droite.
    if (ex.stage != null && LocalCompactHeight.current) game(modifier) else PictureStage(mood, onListen, modifier, game)
}

/** La grande image, puis les cartes : côte à côte en paysage, l'une au-dessus des autres en portrait. */
@Composable
private fun StageAndCards(stage: Face, cards: Int, modifier: Modifier, card: @Composable (Int, Modifier) -> Unit) {
    val picture: @Composable (Modifier) -> Unit = { m ->
        Box(m.card()) { FaceArt(stage, Modifier.fillMaxSize().padding(adaptive(phone = 18.dp, compact = 16.dp, tablet = 36.dp))) }
    }
    val cardHeight = adaptive(phone = 132.dp, tablet = 210.dp)
    if (LocalIsTwoPane.current) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 28.dp))) {
            picture(Modifier.weight(1f).heightIn(max = adaptive(phone = 260.dp, tablet = 420.dp)).fillMaxHeight())
            CardRow(cards, Modifier.weight(1.1f).height(cardHeight), card)
        }
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(adaptive(phone = 16.dp, tablet = 28.dp))) {
            picture(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = adaptive(phone = 300.dp, tablet = 520.dp)).fillMaxHeight())
            CardRow(cards, Modifier.fillMaxWidth().height(cardHeight), card)
        }
    }
}

@Composable
private fun CardRow(count: Int, modifier: Modifier, card: @Composable (Int, Modifier) -> Unit) = Row(
    modifier,
    horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 20.dp)),
) {
    for (index in 0 until count) card(index, Modifier.weight(1f).fillMaxHeight())
}

@Composable
private fun FaceCard(face: Face, status: ChoiceStatus, onClick: () -> Unit, modifier: Modifier) {
    val alpha by animateFloatAsState(status.targetAlpha, label = "faceAlpha")
    val paper = if (status.highlighted) KlemoSuccessBg else Color.White
    ToyKey(
        contentDescription = "Carte à choisir",
        color = paper,
        ring = LocalKlemo.current.green.takeIf { status.highlighted },
        enabled = !status.eliminated,
        onClick = onClick,
        modifier = modifier.alpha(alpha),
    ) {
        FaceArt(face, Modifier.fillMaxSize().padding(adaptive(phone = 14.dp, tablet = 22.dp)), paper = paper)
        if (status.highlighted) CheckBadge(Modifier.align(Alignment.TopEnd).padding(4.dp))
    }
}

/** « Donne-moi trois pommes » : on touche les pommes d'en bas, une à une, et elles arrivent dans l'assiette de Léo. */
@Composable
internal fun GiveLayout(
    ex: Exercise.GiveObjects,
    mood: LeoMood,
    session: ExerciseSessionState,
    speaking: Boolean,
    onListen: () -> Unit,
    onGive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val given = if (session.isSettled) ex.count else session.assembledTiles.size
    val stock = ex.count + 2
    val showHand = rememberIdle(ex.id to given to speaking, GIVE_HINT_MS, enabled = !speaking && !session.isSettled)
    val inner = adaptive(phone = 14.dp, compact = 10.dp, tablet = 24.dp)

    @Composable
    fun Plate(m: Modifier) = Box(m.card(if (session.isSettled) KlemoSuccessBg else Color.White).padding(inner)) {
        val paper = if (session.isSettled) KlemoSuccessBg else Color.White
        ThingsArt(ex.count, ex.thing, Modifier.fillMaxSize(), paper = paper, visible = 0 until given)
        if (session.isSettled) CheckBadge(Modifier.align(Alignment.TopEnd))
    }

    @Composable
    fun Stock(m: Modifier) = ToyKey(
        contentDescription = "Donner ${ex.thing.one}",
        onClick = onGive,
        contentPadding = inner,
        modifier = m,
    ) {
        ThingsArt(stock, ex.thing, Modifier.fillMaxSize(), visible = given until stock)
        if (showHand) HandHint(size = adaptive(phone = 78.dp, tablet = 110.dp))
    }

    PictureStage(mood, onListen, modifier) { m ->
        val gap = Arrangement.spacedBy(adaptive(phone = 14.dp, compact = 12.dp, tablet = 24.dp))
        if (LocalIsTwoPane.current) {
            Row(Modifier.heightIn(max = 440.dp).then(m), horizontalArrangement = gap) {
                Plate(Modifier.weight(1f).fillMaxHeight())
                Stock(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.widthIn(max = 620.dp).then(m), verticalArrangement = gap) {
                Plate(Modifier.weight(0.8f).fillMaxWidth())
                Stock(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

package com.ivanherboch.klemo.feature.exercise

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.ui.CheckBadge
import com.ivanherboch.klemo.ui.FaceArt
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.KlemoSuccessBg
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.ThingsArt
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.TrainArt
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
    highlightedCard: String?,
    onListen: () -> Unit,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
    onNoise: (Noise) -> Unit = {},
) {
    val card: @Composable (Int, Modifier) -> Unit = { index, m ->
        val id = index.toString()
        FaceCard(ex.cards[index], choiceStatus(session, id, ex.right.toString()), named = id == highlightedCard, { onChoice(id) }, m)
    }
    val game: @Composable (Modifier) -> Unit = { m ->
        val stage = ex.stage
        when {
            stage != null -> StageAndCards(stage, ex.cards.size, m, ex.noise?.let { { onNoise(it) } }, card)
            // Des longueurs se comparent côte à côte, posées sur la même ligne.
            ex.cards.first() is Face.Pencil -> CardRow(ex.cards.size, Modifier.heightIn(max = adaptive(phone = 380.dp, tablet = 560.dp)).then(m), card)
            // Sur un téléphone couché, trois partages l'un sous l'autre seraient minuscules.
            ex.cards.first() is Face.Shares && LocalCompactHeight.current -> CardRow(ex.cards.size, m, card)
            ex.cards.first().isWide -> WideCards(ex.cards.size, m, card)
            else -> ChoiceGrid(ex.cards.size, m, card)
        }
    }
    // Sur un téléphone couché, la grande image prend la place de Léo ; le haut-parleur reste en haut à droite.
    if (ex.stage != null && LocalCompactHeight.current) game(modifier) else PictureStage(mood, onListen, modifier, game)
}

/** Une carte plus large que haute : mise au carré, elle deviendrait minuscule. */
private val Face.isWide: Boolean
    get() = this is Face.Label || this is Face.Shares || this is Face.Queue || this is Face.Track || this is Face.Necklace || this is Face.NumberStrip ||
        this is Face.HiddenBox || (this is Face.Group && added > 0)

/** Des cartes larges, l'une sous l'autre ; côte à côte sur un écran couché quand il n'y en a que deux. */
@Composable
private fun WideCards(count: Int, modifier: Modifier, card: @Composable (Int, Modifier) -> Unit) {
    val tallest = adaptive(phone = 190.dp, tablet = 260.dp)
    val gap = adaptive(phone = 12.dp, compact = 10.dp, tablet = 20.dp)
    if (LocalIsTwoPane.current && count == 2) {
        Box(modifier, contentAlignment = Alignment.Center) { CardRow(count, Modifier.heightIn(max = tallest).fillMaxHeight(), card) }
        return
    }
    Column(modifier.widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically)) {
        for (index in 0 until count) card(index, Modifier.weight(1f, fill = false).heightIn(max = tallest).fillMaxHeight().fillMaxWidth())
    }
}

/** La petite leçon : les cartes que Léo nomme une à une, et que l'enfant peut réécouter. */
@Composable
internal fun LookLayout(
    ex: Exercise.Look,
    mood: LeoMood,
    highlightedCard: String?,
    onListen: () -> Unit,
    onPlayName: (String) -> Unit,
    modifier: Modifier = Modifier,
    onNoise: (Noise) -> Unit = {},
) = PictureStage(mood, onListen, modifier) { m ->
    val card: @Composable (Int, Modifier) -> Unit = { index, cardModifier ->
        val named = highlightedCard == index.toString()
        ToyKey(
            contentDescription = "${ex.names[index]} Touche pour réécouter",
            ring = LocalKlemo.current.select.takeIf { named },
            enabled = LocalAnswersOpen.current,
            // Un instrument sonne ; le reste redit son nom.
            onClick = { ex.noises.getOrNull(index)?.let(onNoise) ?: onPlayName(ex.names[index]) },
            modifier = cardModifier.answer(LocalAnswersOpen.current || named),
        ) { FaceArt(ex.cards[index], Modifier.fillMaxSize().padding(adaptive(phone = 14.dp, tablet = 22.dp))) }
    }
    when {
        ex.cards.first() is Face.Pencil -> CardRow(ex.cards.size, Modifier.heightIn(max = adaptive(phone = 380.dp, tablet = 560.dp)).then(m), card)
        ex.cards.any { it.isWide } -> WideCards(ex.cards.size, m, card)
        ex.cards.size == 4 && LocalIsTwoPane.current -> CardRow(ex.cards.size, Modifier.heightIn(max = adaptive(phone = 170.dp, tablet = 260.dp)).then(m), card)
        else -> ChoiceGrid(ex.cards.size, m, card)
    }
}

/**
 * La grande image, puis les cartes : côte à côte en paysage, l'une au-dessus des autres en portrait, ou sur une tablette pour un long dessin.
 * [onStage] : ce que fait l'image quand on la touche, si elle fait quelque chose.
 */
@Composable
private fun StageAndCards(stage: Face, cards: Int, modifier: Modifier, onStage: (() -> Unit)?, card: @Composable (Int, Modifier) -> Unit) {
    val picture: @Composable (Modifier) -> Unit = { m ->
        val art: @Composable () -> Unit = { FaceArt(stage, Modifier.fillMaxSize().padding(adaptive(phone = 18.dp, compact = 16.dp, tablet = 36.dp))) }
        if (onStage == null) {
            Box(m.card()) { art() }
        } else {
            ToyKey("Réécouter le bruit", onStage, m.answer(), enabled = LocalAnswersOpen.current, contentPadding = 0.dp) { art() }
        }
    }
    val cardHeight = adaptive(phone = 132.dp, tablet = 210.dp)
    val sideways = LocalIsTwoPane.current
    val band = stage.isWide || stage is Face.LetterStrip
    if (sideways && !(band && LocalIsTablet.current)) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 28.dp))) {
            picture(Modifier.weight(1f).heightIn(max = adaptive(phone = 260.dp, tablet = 420.dp)).fillMaxHeight())
            CardRow(cards, Modifier.weight(1.1f).height(cardHeight), card)
        }
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(adaptive(phone = 16.dp, tablet = 28.dp), if (sideways) Alignment.CenterVertically else Alignment.Top)) {
            picture(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = adaptive(phone = 300.dp, tablet = if (sideways) 320.dp else 520.dp)).fillMaxHeight())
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
private fun FaceCard(face: Face, status: ChoiceStatus, named: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val c = LocalKlemo.current
    val paper = if (status.highlighted) KlemoSuccessBg else Color.White
    ToyKey(
        contentDescription = "Carte à choisir",
        color = paper,
        ring = if (status.highlighted) c.green else c.select.takeIf { named },
        enabled = status.enabled,
        onClick = onClick,
        modifier = modifier.answer(status, named),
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
        enabled = LocalAnswersOpen.current,
        contentPadding = inner,
        modifier = m.answer(),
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

/**
 * Réciter : le train est un seul grand bouton. Chaque appui accroche un wagon et dit la suite ; les wagons à venir sont en pointillés,
 * pour que l'enfant voie où la comptine s'arrête.
 */
@Composable
internal fun ReciteLayout(
    ex: Exercise.Recite,
    mood: LeoMood,
    session: ExerciseSessionState,
    speaking: Boolean,
    onListen: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val said = if (session.isSettled) ex.items.size else session.assembledTiles.size
    val showHand = rememberIdle(ex.id to said to speaking, GIVE_HINT_MS, enabled = !speaking && !session.isSettled)
    PictureStage(mood, onListen, modifier) { m ->
        ToyKey(
            contentDescription = "Ajouter un wagon au train",
            onClick = onNext,
            enabled = LocalAnswersOpen.current,
            contentPadding = adaptive(phone = 16.dp, compact = 12.dp, tablet = 28.dp),
            modifier = Modifier.widthIn(max = 900.dp).then(m).answer(),
        ) {
            TrainArt(ex.items.size, said, ex.marks, Modifier.fillMaxSize())
            if (showHand) HandHint(size = adaptive(phone = 78.dp, tablet = 110.dp))
        }
    }
}

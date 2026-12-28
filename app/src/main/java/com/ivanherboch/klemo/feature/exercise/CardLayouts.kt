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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.ui.FaceArt
import com.ivanherboch.klemo.ui.FramedKey
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.LeftHand
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalMystery
import com.ivanherboch.klemo.ui.Rim
import com.ivanherboch.klemo.ui.SoundingArt
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.TrainArt
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.arrives
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.forHand
import com.ivanherboch.klemo.ui.rememberIdle

/** Silence devant les objets à donner avant que la main ne montre où toucher. */
private const val GIVE_HINT_MS = 2_500L

/** Une question de Léo et des cartes à toucher, avec une grande image à regarder s'il en faut une. */
@Composable
internal fun PickCardLayout(
    ex: Exercise.PickCard,
    session: ExerciseSessionState,
    onListen: () -> Unit,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
    onNoise: (Noise) -> Unit = {},
) {
    val card: @Composable (Int, Modifier) -> Unit = { index, m ->
        val id = index.toString()
        FaceCard(ex.cards[index], choiceStatus(session, id, ex.right.toString()), named = id == LocalNamed.current, { onChoice(id) }, m)
    }
    val game: @Composable (Modifier) -> Unit = { m ->
        val stage = ex.stageAfter(session.attemptsOnCurrent, session.isSettled)
        when {
            stage != null -> StageAndCards(stage, ex.cards.size, m, ex.noise, onNoise, stacked = ex.cards.any { it.isStrip }, card)
            // Des longueurs se comparent côte à côte, posées sur la même ligne.
            ex.cards.first() is Face.Pencil -> CardRow(ex.cards.size, Modifier.heightIn(max = adaptive(phone = 380.dp, tablet = 560.dp)).then(m), card)
            // Sur un téléphone couché, trois partages ou trois planisphères l'un sous l'autre seraient minuscules.
            LocalCompactHeight.current && ex.cards.any { it.isWide } && ex.cards.none { it.isLong } -> CardRow(ex.cards.size, m, card)
            ex.cards.any { it.isWide } -> WideCards(ex.cards.size, m, card)
            else -> ChoiceGrid(ex.cards.size, m, card)
        }
    }
    // Sa main gauche, sous la carte de gauche et jamais dessus : elle dit où est la gauche, pas quoi répondre.
    val guided: @Composable (Modifier) -> Unit = if (!ex.showsLeftHand) game else { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(adaptive(phone = 10.dp, compact = 6.dp, tablet = 16.dp))) {
            game(Modifier.weight(1f).fillMaxWidth())
            LeftHand(Modifier.size(adaptive(phone = 68.dp, compact = 48.dp, tablet = 104.dp)))
        }
    }
    CompositionLocalProvider(LocalMystery provides (ex.stage == Face.NoiseBox)) {
        // Sur un téléphone couché, la grande image prend la place de Léo ; le haut-parleur reste en haut à droite.
        if (ex.stage != null && LocalCompactHeight.current) guided(modifier.arrives()) else PictureStage(onListen, modifier, guided)
    }
}

/** Une carte plus large que haute : mise au carré, elle deviendrait minuscule. */
private val Face.isWide: Boolean
    get() = isLong || this is Face.Bars || this is Face.Mix || this is Face.Shares || this is Face.HiddenBox || (this is Face.Group && added > 0) || this is Face.Crowd || this is Face.SoundPlace ||
        this is Face.Dice || this is Face.World || this is Face.OnMap

/** Une ligne de mots, de cases ou de perles : il lui faut toute la largeur, même sur un téléphone couché. */
private val Face.isLong: Boolean
    get() = this is Face.Label || this is Face.Queue || this is Face.Timeline || this is Face.Track || this is Face.Necklace || this is Face.NumberStrip || this is Face.LetterStrip || this is Face.Ranked ||
        this is Face.Ruler || (this is Face.Euros && values.size > 2) || (this is Face.Written && text.length > SHORT_WORD)

/** Sous une grande image, trois de ces cartes ne tiendraient pas côte à côte. */
private val Face.isStrip: Boolean
    get() = this is Face.Necklace || (this is Face.Crowd && wordIds.size > 1) || (this is Face.Written && text.length > SHORT_WORD)

/** Au-delà, un mot écrit serait minuscule sur une carte carrée. */
private const val SHORT_WORD = 3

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
    onListen: () -> Unit,
    onPlayName: (String) -> Unit,
    modifier: Modifier = Modifier,
    onNoise: (Noise) -> Unit = {},
) = PictureStage(onListen, modifier) { m ->
    val card: @Composable (Int, Modifier) -> Unit = { index, cardModifier ->
        val named = LocalNamed.current == index.toString()
        val open = LocalAnswersOpen.current
        val rim = if (named) Rim.NAMED else if (open) Rim.READY else Rim.WAITING
        FramedKey(
            contentDescription = "${ex.names[index]} Touche pour réécouter",
            rim = rim,
            enabled = open,
            // Un instrument sonne ; le reste redit son nom.
            onClick = { ex.noises.getOrNull(index)?.let(onNoise) ?: onPlayName(ex.names[index]) },
            modifier = cardModifier.stands(rim),
            contentPadding = adaptive(phone = 6.dp, tablet = 10.dp),
        ) { FaceArt(ex.cards[index], Modifier.fillMaxSize()) }
    }
    when {
        ex.cards.first() is Face.Pencil -> CardRow(ex.cards.size, Modifier.heightIn(max = adaptive(phone = 380.dp, tablet = 560.dp)).then(m), card)
        // La flèche verte prend déjà le bas d'un téléphone couché : côte à côte, tout reste grand.
        LocalCompactHeight.current && ex.cards.any { it.isWide } -> CardRow(ex.cards.size, Modifier.heightIn(max = 190.dp).then(m), card)
        ex.cards.any { it.isWide } -> WideCards(ex.cards.size, m, card)
        ex.cards.size == 4 && LocalIsTwoPane.current -> CardRow(ex.cards.size, Modifier.heightIn(max = adaptive(phone = 170.dp, tablet = 260.dp)).then(m), card)
        else -> ChoiceGrid(ex.cards.size, m, card)
    }
}

/**
 * La grande image, puis les cartes : côte à côte en paysage, l'une au-dessus des autres en portrait, ou sur une tablette pour un long dessin.
 * [noise] : ce qu'on entend en touchant l'image, s'il y a quelque chose à entendre. [stacked] : des cartes en longueur, l'une sous l'autre.
 */
@Composable
private fun StageAndCards(
    stage: Face,
    cards: Int,
    modifier: Modifier,
    noise: Noise?,
    onNoise: (Noise) -> Unit,
    stacked: Boolean = false,
    card: @Composable (Int, Modifier) -> Unit,
) {
    val picture: @Composable (Modifier) -> Unit = { m ->
        val inside = Modifier.fillMaxSize().padding(adaptive(phone = 14.dp, compact = 12.dp, tablet = 28.dp))
        if (noise == null) {
            Box(m.card()) { FaceArt(stage, inside) }
        } else {
            ToyKey("Réécouter le bruit", { onNoise(noise) }, m, enabled = LocalAnswersOpen.current, contentPadding = 0.dp) {
                // Les notes sortent de la boîte à bruits, ou de l'instrument quand Léo n'est pas là pour en jouer.
                SoundingArt(stage, noise, notes = LocalMystery.current || LocalCompactHeight.current, inside)
            }
        }
    }
    val cardHeight = adaptive(phone = 132.dp, tablet = 210.dp)
    val answers: @Composable (Modifier) -> Unit = { m ->
        if (stacked) {
            Column(m, verticalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, compact = 8.dp, tablet = 20.dp), Alignment.CenterVertically)) {
                for (index in 0 until cards) card(index, Modifier.weight(1f, fill = false).heightIn(max = adaptive(phone = 100.dp, tablet = 150.dp)).fillMaxHeight().fillMaxWidth())
            }
        } else {
            CardRow(cards, m.height(cardHeight), card)
        }
    }
    val sideways = LocalIsTwoPane.current
    val band = stage.isWide
    if (sideways && !(band && LocalIsTablet.current)) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = forHand(Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 28.dp)))) {
            picture(Modifier.weight(1f).heightIn(max = adaptive(phone = 260.dp, tablet = 420.dp)).fillMaxHeight())
            answers(Modifier.weight(1.1f))
        }
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(adaptive(phone = 16.dp, tablet = 28.dp), if (sideways) Alignment.CenterVertically else Alignment.Top)) {
            picture(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = adaptive(phone = 300.dp, tablet = if (sideways) 320.dp else 520.dp)).fillMaxHeight())
            answers(if (stacked) Modifier.fillMaxWidth().height(adaptive(phone = 94.dp, tablet = 116.dp) * cards) else Modifier.fillMaxWidth())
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
    AnswerKey(
        contentDescription = "Carte à choisir",
        status = status,
        onClick = onClick,
        modifier = modifier,
        named = named,
        // Une page de calendrier a déjà ses marges : son nom doit rester lisible.
        contentPadding = if (face is Face.DatePage) adaptive(phone = 3.dp, tablet = 6.dp) else adaptive(phone = 6.dp, tablet = 10.dp),
    ) { FaceArt(face, Modifier.fillMaxSize()) }
}

/**
 * Réciter : le train est un seul grand bouton. Chaque appui accroche un wagon et dit la suite ; les wagons à venir sont en pointillés,
 * pour que l'enfant voie où la comptine s'arrête.
 */
@Composable
internal fun ReciteLayout(
    ex: Exercise.Recite,
    session: ExerciseSessionState,
    onListen: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val said = if (session.isSettled) ex.items.size else session.assembledTiles.size
    val speaking = LocalLeoSpeaks.current
    val showHand = rememberIdle(ex.id to said to speaking, GIVE_HINT_MS, enabled = !speaking && !session.isSettled)
    PictureStage(onListen, modifier) { m ->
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

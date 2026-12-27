package com.ivanherboch.klemo.feature.exercise

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.FittedLetter
import com.ivanherboch.klemo.ui.FramedKey
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalStage
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.Rim
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import com.ivanherboch.klemo.ui.wideLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.launch

/** Un choix écrit : une lettre, un son ou une syllabe. */
internal data class TextChoice(val id: String, val text: String, val description: String, val fontSize: Int)

/** Une réponse qui attend : un peu pâle et plus petite, mais bien lisible, car Léo est en train d'en parler. */
private const val WAITING_ALPHA = 0.7f
private const val WAITING_SCALE = 0.94f

/** Ce que l'on touche pour répondre. En retrait tant que [ready] est faux, puis tout se redresse d'un coup : c'est au tour de l'enfant. */
@Composable
internal fun Modifier.answer(ready: Boolean = LocalAnswersOpen.current, targetAlpha: Float = 1f): Modifier {
    val animations = rememberAnimationsEnabled()
    val shownAlpha = animateFloatAsState(if (ready) targetAlpha else minOf(targetAlpha, WAITING_ALPHA), label = "answerAlpha")
    val scale = animateFloatAsState(
        if (ready || !animations) 1f else WAITING_SCALE,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "answerScale",
    )
    return wideLayer {
        alpha = shownAlpha.value
        scaleX = scale.value
        scaleY = scale.value
    }
}

@Composable
internal fun choiceStatus(session: ExerciseSessionState, id: String, correctId: String): ChoiceStatus {
    val open = LocalAnswersOpen.current
    // Le même tant que rien n'a changé pour lui : sa carte n'a alors rien à refaire.
    return remember(session, id, correctId, open) { ChoiceStatus(session, id, correctId, open) }
}

/** Ce que l'enfant voit d'un choix, selon ses essais, et s'il peut déjà le toucher. */
internal class ChoiceStatus(session: ExerciseSessionState, id: String, correctId: String, private val open: Boolean) {
    /** Bonne réponse trouvée ou montrée. */
    val highlighted = id == correctId && session.isSettled
    val eliminated = id in session.eliminatedIds
    val enabled = open && !eliminated

    /** Augmente à chaque fois que l'enfant touche ce choix à tort. */
    val refusals = if (session.lastWrongId == id) session.attemptsOnCurrent else 0

    /** Déjà essayé à tort, ou la bonne réponse est trouvée : il s'efface devant les autres. */
    private val aside = id != correctId && (session.isSettled || id in session.triedWrongIds)
    /** Elle attend que Léo ait fini : on ne peut pas encore la toucher. */
    val waiting = !open && !session.isSettled && !eliminated

    /** Le cadre de sa carte. [named] : Léo est en train de le nommer. */
    fun rim(named: Boolean): Rim = when {
        highlighted -> Rim.FOUND
        named -> Rim.NAMED
        aside -> Rim.ASIDE
        !open -> Rim.WAITING
        else -> Rim.READY
    }
}

/** Une carte à choisir, de toutes les questions de l'application. [named] : Léo est en train de la nommer, et elle s'avance le temps qu'il le dise. */
@Composable
internal fun AnswerKey(
    contentDescription: String,
    status: ChoiceStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    named: Boolean = false,
    contentPadding: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val rim = status.rim(named)
    FramedKey(
        contentDescription = contentDescription,
        rim = rim,
        onClick = onClick,
        modifier = modifier.stands(rim, gone = status.eliminated).reacts(status),
        enabled = status.enabled,
        check = status.highlighted,
        contentPadding = contentPadding,
        content = content,
    )
}

/** Une carte nommée s'avance, une carte qui attend recule ; [gone] : elle n'est plus là. */
@Composable
internal fun Modifier.stands(rim: Rim, gone: Boolean = false): Modifier {
    val animations = rememberAnimationsEnabled()
    val shown = animateFloatAsState(if (gone) 0f else 1f, label = "cardAlpha")
    val scale = animateFloatAsState(
        when {
            !animations -> 1f
            rim == Rim.NAMED -> 1.04f
            rim.raised -> 1f
            else -> 0.95f
        },
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "cardScale",
    )
    return wideLayer {
        alpha = shown.value
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** Sauts de la carte trouvée, petit bond de celle qu'on touche trop tôt, puis « non » de celle qui n'était pas la bonne. */
private const val JOY_MS = 760
private const val SHY_MS = 300
private val NO = listOf(-9f, 9f, -6f, 6f, 0f)

/**
 * C'est la carte touchée qui répond, et elle seule : la bonne saute de joie et la fête part d'elle ; une autre fait doucement « non ». Touchée pendant que Léo
 * parle encore, elle fait un tout petit bond : elle a senti le doigt, mais ce n'est pas le moment. Léo ne s'interrompt pas, et ce n'est pas une erreur.
 */
@Composable
private fun Modifier.reacts(status: ChoiceStatus): Modifier {
    val stage = LocalStage.current
    val placed = if (status.highlighted && stage != null) onGloballyPositioned { stage.found = it.boundsInRoot().center } else this
    if (!rememberAnimationsEnabled()) return placed
    val no = remember { Animatable(0f) }
    val joy = remember { Animatable(if (status.highlighted) 1f else 0f) }
    val shy = remember { Animatable(1f) }
    val touches = rememberCoroutineScope()
    LaunchedEffect(status.refusals) { if (status.refusals > 0) for (side in NO) no.animateTo(side, tween(65)) }
    LaunchedEffect(status.highlighted) { if (status.highlighted) joy.animateTo(1f, tween(JOY_MS, easing = LinearEasing)) else joy.snapTo(0f) }
    val early = if (status.waiting) placed.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            touches.launch {
                shy.snapTo(0f)
                shy.animateTo(1f, tween(SHY_MS, easing = LinearEasing))
            }
        }
    } else placed
    return early.graphicsLayer {
        val hop = abs(sin(joy.value * 2f * PI.toFloat())) * (1f - 0.55f * joy.value)
        translationX = no.value.dp.toPx()
        translationY = -hop * 16.dp.toPx() - sin(shy.value * PI.toFloat()) * 5.dp.toPx()
        rotationZ = no.value * 0.3f
        scaleX = 1f + 0.05f * hop
        scaleY = 1f + 0.05f * hop
    }
}

/** « Touche la lettre… » ou « Touche la syllabe… » : une rangée de grandes cartes écrites. */
@Composable
internal fun TextChoiceLayout(
    choices: List<TextChoice>,
    correctId: String,
    session: ExerciseSessionState,
    style: LetterStyle,
    cardHeight: Dp,
    onLeoClick: () -> Unit,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Deux choix seulement : la place gagnée profite aux lettres.
    val extraSize = adaptive(phone = 4, tablet = 22) + if (choices.size == 2) 18 else 0
    LeoStage(
        onLeoClick = onLeoClick,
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
                    status = choiceStatus(session, choice.id, correctId),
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
    AnswerKey(choice.description, status, onClick, modifier) {
        // Une syllabe large ou une grande écriture rapetisse plutôt que de passer sous le cadre.
        FittedLetter(choice.text, style, Modifier.padding(horizontal = 3.dp), maxSize = fontSize.sp)
    }
}

/** « Touche l'image… » : Léo et les photos à choisir. */
@Composable
internal fun PictureChoiceLayout(
    choiceWordIds: List<String>,
    correctId: String,
    session: ExerciseSessionState,
    onLeoClick: () -> Unit,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    PictureStage(onLeoClick, modifier) { m ->
        PhotoChoicesGrid(choiceWordIds, correctId, session, onChoice, m)
    }
}

/** Léo et de grandes images à toucher. */
@Composable
internal fun PictureStage(onLeoClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable (Modifier) -> Unit) = LeoStage(
    onLeoClick = onLeoClick,
    sideGap = adaptive(phone = 16.dp, tablet = 24.dp),
    modifier = modifier,
    content = content,
)

@Composable
internal fun PhotoChoicesGrid(
    choiceWordIds: List<String>,
    correctId: String,
    session: ExerciseSessionState,
    onChoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) = ChoiceGrid(choiceWordIds.size, modifier) { index, m ->
    val wordId = choiceWordIds[index]
    PhotoChoiceCard(
        wordId = wordId,
        status = choiceStatus(session, wordId, correctId),
        spokenHighlight = wordId == LocalNamed.current,
        revealLabel = session.isSettled,
        onClick = { onChoice(wordId) },
        modifier = m,
    )
}

/**
 * Grille réactive de [count] cartes carrées, sans jamais rogner ni déborder :
 * - 4 cartes : 2×2.
 * - 3 cartes en portrait : pyramide 2 + 1 dimensionnée selon min(largeur, hauteur).
 * - 3 cartes en paysage/tablette : 1 ligne de 3 grandes cartes carrées bornées par la hauteur disponible.
 */
@Composable
internal fun ChoiceGrid(count: Int, modifier: Modifier = Modifier, card: @Composable (Int, Modifier) -> Unit) {
    val gap = adaptive(phone = 12.dp, tablet = 18.dp)
    val columns = if (count == 3 && !LocalIsTwoPane.current) 2 else count.coerceAtLeast(1)
    if (count == 4) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
            for (row in (0 until count).chunked(2)) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (index in row) card(index, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
        return
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val rows = (0 until count).chunked(columns)
        val byWidth = (maxWidth - gap * (columns - 1)) / columns
        val byHeight = if (constraints.hasBoundedHeight) (maxHeight - gap * (rows.size - 1)) / rows.size.coerceAtLeast(1) else byWidth
        val cardSize = minOf(byWidth, byHeight).coerceAtLeast(if (rows.size > 1) 96.dp else 100.dp)
        Column(
            verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            for (row in rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (index in row) card(index, Modifier.size(cardSize))
                }
            }
        }
    }
}

/** Photo à toucher. */
@Composable
private fun PhotoChoiceCard(
    wordId: String,
    status: ChoiceStatus,
    spokenHighlight: Boolean,
    revealLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val word = WordCatalog.byId[wordId]
    AnswerKey(
        contentDescription = if (revealLabel && word != null) word.spokenWithArticle else "Image à choisir",
        status = status,
        onClick = onClick,
        named = spokenHighlight && !status.eliminated,
        contentPadding = adaptive(phone = 4.dp, tablet = 8.dp),
        modifier = modifier,
    ) {
        word?.photo?.let { Picture(it, Modifier.fillMaxSize()) }
    }
}

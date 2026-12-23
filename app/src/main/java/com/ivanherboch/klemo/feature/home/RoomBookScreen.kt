package com.ivanherboch.klemo.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoKeyBg
import com.ivanherboch.klemo.ui.KlemoKeyInk
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPeachBg
import com.ivanherboch.klemo.ui.KlemoPeachBorder
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.RoomColors
import com.ivanherboch.klemo.ui.SpeakerBadge
import com.ivanherboch.klemo.ui.SyllableKeyEvenBorder
import com.ivanherboch.klemo.ui.SyllableKeyOddBorder
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import com.ivanherboch.klemo.ui.rememberSink
import com.ivanherboch.klemo.ui.rememberSyllableSpotlight
import com.ivanherboch.klemo.ui.toyEdge
import com.ivanherboch.klemo.voice.speak
import kotlinx.coroutines.launch

private const val TAPPED_SYLLABLE_MS = 750L
private const val WAVE_DELAY_MS = 420L

/** Glissement du doigt à partir duquel la page se tourne. */
private val SWIPE_DISTANCE = 72.dp

/**
 * Imagier parlant d'une pièce : une seule carte à la fois (zéro défilement),
 * monde ensoleillé de Léo, touches-syllabes 3D parlantes clairement séparées de la photo,
 * onde silencieuse d'invitation, bouton ludique « lire syllabe par syllabe puis le mot entier »,
 * glisser gauche/droite ou flèches pour tourner les pages, badge clé dorée sur les mots déchiffrables.
 */
@Composable
fun RoomBookScreen(
    theme: ThemeId,
    state: ChildHomeState,
    onBack: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSpeakWord: (WordEntry) -> Unit,
    onRepeat: () -> Unit,
    onSpeakSyllable: ((WordEntry, String) -> Unit)? = null,
    onSpeakWordBySyllables: ((WordEntry) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    val word = state.currentWord ?: return
    val roomColors = ROOM_COLORS.getValue(theme)

    ChildScreen(
        gap = adaptive(phone = 12.dp, tablet = 16.dp),
        verticalPadding = adaptive(phone = 10.dp, tablet = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Barre haute : retour discret · avancée dans la pièce · Réécouter
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ChildBackButton(onClick = onBack, contentDescription = "Retour à la maison")
            RoomProgress(state.roomIndex, state.roomWords.size, roomColors)
            ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = onRepeat)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            WordPage(
                word = word,
                style = state.letterStyle,
                borderColor = roomColors.border,
                readingSyllableIndex = state.readingSyllableIndex,
                onPrev = onPrev,
                onNext = onNext,
                onSpeakWord = { onSpeakWord(word) },
                onSpeakSyllable = onSpeakSyllable?.let { speak -> { syllable -> speak(word, syllable) } },
                onSpeakBySyllables = onSpeakWordBySyllables?.let { speak -> { speak(word) } },
            )
            if (WordCatalog.isDecodableAt(word, state.unlockedStep)) KeyBadge(Modifier.align(Alignment.TopStart))
        }
        PageButtons(onPrev, onNext)
    }
}

/** Avancée dans les mots de la pièce, sans chiffre. */
@Composable
private fun RoomProgress(index: Int, count: Int, colors: RoomColors) {
    Row(
        Modifier
            .clip(PillShape)
            .background(LocalKlemo.current.surface.copy(alpha = 0.94f))
            .border(3.dp, colors.border, PillShape)
            .padding(horizontal = adaptive(phone = 14.dp, tablet = 20.dp), vertical = adaptive(phone = 10.dp, tablet = 12.dp))
            .semantics(mergeDescendants = true) { contentDescription = "Mot ${index + 1} sur $count" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChildProgressBar(
            progress = (index + 1).toFloat() / count.coerceAtLeast(1),
            fillColor = colors.border,
            trackColor = colors.bg,
            modifier = Modifier.width(adaptive(phone = 120.dp, tablet = 240.dp)),
            height = adaptive(phone = 10.dp, tablet = 12.dp),
        )
    }
}

/** Barre de progression douce ; dès la première page, l'enfant en voit un bout rempli. */
@Composable
private fun ChildProgressBar(
    progress: Float,
    fillColor: Color,
    trackColor: Color,
    height: Dp,
    modifier: Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val visualFill = if (clamped > 0f) clamped.coerceAtLeast(0.10f) else 0f
    Box(
        modifier
            .height(height)
            .clip(PillShape)
            .background(trackColor),
    ) {
        if (visualFill > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(visualFill)
                    .fillMaxSize()
                    .clip(PillShape)
                    .background(fillColor),
            )
        }
    }
}

/** Page de l'imagier : la photo, le mot en touches-syllabes et le bouton de lecture ; elle se tourne en glissant. */
@Composable
private fun WordPage(
    word: WordEntry,
    style: LetterStyle,
    borderColor: Color,
    readingSyllableIndex: Int?,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSpeakWord: () -> Unit,
    onSpeakSyllable: ((String) -> Unit)?,
    onSpeakBySyllables: (() -> Unit)?,
) {
    val animations = rememberAnimationsEnabled()
    val scope = rememberCoroutineScope()
    val bounce = remember(word.id) { Animatable(1f) }
    var dragX by remember(word.id) { mutableFloatStateOf(0f) }
    val spotlight = rememberSyllableSpotlight(
        word = word,
        key = word.id,
        readingIndex = readingSyllableIndex,
        holdMs = TAPPED_SYLLABLE_MS,
        waveDelayMs = WAVE_DELAY_MS,
        discover = onSpeakSyllable != null,
    )

    val page = Modifier
        .fillMaxSize()
        .graphicsLayer {
            scaleX = bounce.value
            scaleY = bounce.value
            translationX = dragX * 0.35f
        }
        .card(
            background = LocalKlemo.current.surface,
            borderColor = borderColor,
            elevation = 6.dp,
            shape = RoundedCornerShape(adaptive(phone = KlemoRadius.Card, tablet = 30.dp)),
        )
        .pointerInput(word.id) {
            detectHorizontalDragGestures(
                onDragCancel = { dragX = 0f },
                onDragEnd = {
                    when {
                        dragX <= -SWIPE_DISTANCE.toPx() -> onNext()
                        dragX >= SWIPE_DISTANCE.toPx() -> onPrev()
                    }
                    dragX = 0f
                },
                onHorizontalDrag = { change, amount ->
                    change.consume()
                    dragX += amount
                },
            )
        }
    val photo: @Composable (Modifier) -> Unit = { m ->
        PhotoZone(
            word = word,
            onClick = {
                onSpeakWord()
                if (animations) {
                    scope.launch {
                        bounce.snapTo(1f)
                        bounce.animateTo(1.035f, tween(90))
                        bounce.animateTo(1f, tween(130))
                    }
                }
            },
            modifier = m,
        )
    }
    val wordAndButton: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 18.dp)),
        ) {
            SyllableWordDisplay(
                word = word,
                style = style,
                fontSize = when {
                    word.syllables.size >= 4 -> adaptive(phone = 32.sp, tablet = 42.sp)
                    word.syllables.size == 3 -> adaptive(phone = 38.sp, tablet = 58.sp)
                    else -> adaptive(phone = 44.sp, tablet = 58.sp)
                },
                showArcs = true,
                showArticle = true,
                highlightedSyllableIndex = spotlight.index,
                highlightAll = spotlight.wholeWord,
                onSyllableTap = onSpeakSyllable?.let { speak ->
                    { index, syllable ->
                        spotlight.tap(index)
                        speak(syllable)
                    }
                },
            )
            if (word.syllables.size >= 2 && onSpeakBySyllables != null) {
                ReadBySyllablesButton(
                    syllableCount = word.syllables.size,
                    onClick = {
                        spotlight.stopWave()
                        onSpeakBySyllables()
                    },
                )
            }
        }
    }

    if (LocalIsTwoPane.current) {
        Row(
            page.padding(adaptive(phone = 20.dp, tablet = 28.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 24.dp, tablet = 32.dp)),
        ) {
            photo(Modifier.weight(1f).fillMaxHeight())
            Box(Modifier.weight(1.1f), contentAlignment = Alignment.Center) { wordAndButton() }
        }
    } else {
        Column(
            page.padding(adaptive(phone = 16.dp, tablet = 26.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            photo(Modifier.weight(1f).fillMaxWidth())
            Box(Modifier.padding(top = adaptive(phone = 14.dp, tablet = 22.dp), bottom = 4.dp)) { wordAndButton() }
        }
    }
}

/** Photo du mot : la toucher fait entendre le mot entier. */
@Composable
private fun PhotoZone(word: WordEntry, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(adaptive(phone = KlemoRadius.L, tablet = 22.dp)))
            .background(Color.White)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "${word.spokenWithArticle}, touche la photo pour écouter le mot entier" },
        contentAlignment = Alignment.Center,
    ) {
        PICTURE_RES[word.pictureKey]?.let { Picture(it, Modifier.fillMaxSize(0.90f)) }
        SpeakerBadge(
            size = adaptive(phone = 34.dp, tablet = 40.dp),
            iconSize = adaptive(phone = 19.dp, tablet = 22.dp),
            borderWidth = 2.dp,
            modifier = Modifier.align(Alignment.TopEnd).padding(adaptive(phone = 8.dp, tablet = 12.dp)),
        )
    }
}

/** Clé dorée sur les mots que l'enfant peut déjà lire tout seul. */
@Composable
private fun KeyBadge(modifier: Modifier) {
    Box(
        modifier
            .padding(adaptive(phone = 14.dp, tablet = 20.dp))
            .size(adaptive(phone = 38.dp, tablet = 46.dp))
            .card(KlemoKeyBg, LocalKlemo.current.gold, borderWidth = 2.dp, elevation = 2.dp, shape = CircleShape)
            .semantics { contentDescription = "Mot déchiffrable avec tes clés" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = KlemoKeyInk, modifier = Modifier.size(adaptive(phone = 22.dp, tablet = 26.dp)))
    }
}

/** Suivant : grand et vert, c'est le geste attendu. Précédent : plus petit et bleu. */
@Composable
private fun PageButtons(onPrev: () -> Unit, onNext: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 14.dp, tablet = 20.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KlemoPillButton(
            colors = KlemoBlue,
            onClick = onPrev,
            modifier = Modifier.weight(0.6f),
            height = adaptive(phone = 64.dp, tablet = 72.dp),
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            iconSize = adaptive(phone = 36.dp, tablet = 42.dp),
            contentDescription = "Mot précédent",
        )
        KlemoPillButton(
            colors = KlemoGreen,
            onClick = onNext,
            modifier = Modifier.weight(1.4f),
            height = adaptive(phone = 76.dp, tablet = 88.dp),
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            iconSize = adaptive(phone = 48.dp, tablet = 56.dp),
            contentDescription = "Mot suivant",
        )
    }
}

/** Bouton ludique sans texte déclenchant la lecture syllabe par syllabe puis du mot entier. */
@Composable
private fun ReadBySyllablesButton(syllableCount: Int, onClick: () -> Unit) {
    val fb = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = 4.dp
    val sink = rememberSink(pressed, depth)
    val height = adaptive(phone = 64.dp, tablet = 72.dp)
    Box(Modifier.height(height)) {
        Box(Modifier.matchParentSize().toyEdge(depth, PillShape, KlemoOrange.first, elevation = 2.dp))
        Row(
            Modifier
                .height(height - depth)
                .offset(y = sink)
                .clip(PillShape)
                .background(KlemoPeachBg)
                .border(2.5.dp, KlemoPeachBorder, PillShape)
                .clickable(interactionSource = source, indication = ripple(color = KlemoPeachBorder), role = Role.Button) {
                    fb?.key()
                    onClick()
                }
                .padding(horizontal = adaptive(phone = 24.dp, tablet = 28.dp))
                .semantics(mergeDescendants = true) { contentDescription = "Écouter syllabe par syllabe puis le mot entier" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 8.dp, tablet = 10.dp)),
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = KlemoOrange.first,
                modifier = Modifier.size(adaptive(phone = 32.dp, tablet = 36.dp)),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(syllableCount.coerceIn(2, 4)) { index ->
                    Box(
                        Modifier
                            .size(width = adaptive(phone = 22.dp, tablet = 26.dp), height = adaptive(phone = 14.dp, tablet = 16.dp))
                            .clip(PillShape)
                            .background(if (index % 2 == 0) SyllableKeyEvenBorder else SyllableKeyOddBorder),
                    )
                }
            }
        }
    }
}

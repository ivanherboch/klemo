package com.ivanherboch.klemo.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoKeyBg
import com.ivanherboch.klemo.ui.KlemoKeyInk
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.KlemoSpeakBg
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.PreloadPhotos
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.RoomColors
import com.ivanherboch.klemo.ui.SpeakerBadge
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import com.ivanherboch.klemo.ui.rememberSyllableSpotlight
import com.ivanherboch.klemo.voice.speak
import kotlinx.coroutines.launch

private const val TAPPED_SYLLABLE_MS = 750L
private const val WAVE_DELAY_MS = 420L

/**
 * Imagier parlant d'une pièce : une seule carte à la fois (zéro défilement), sur le fond coloré de la pièce,
 * touches-syllabes parlantes clairement séparées de la photo, onde silencieuse d'invitation,
 * bouton « lire syllabe par syllabe puis le mot entier », glisser gauche/droite ou flèches pour tourner les pages,
 * badge clé dorée sur les mots déchiffrables.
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
    val words = state.roomWords
    PreloadPhotos(words.neighbours(state.roomIndex).map { it.id })

    ChildScreen(
        background = roomColors.page,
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
            ChildBackButton(onClick = onBack, contentDescription = "Retour à l'imagier")
            RoomProgress(theme, state.roomIndex, words.size, roomColors)
            ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = onRepeat)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            WordPage(
                word = word,
                style = state.letterStyle,
                readingSyllableIndex = state.readingSyllableIndex,
                onPrev = onPrev,
                onNext = onNext,
                onSpeakWord = { onSpeakWord(word) },
                onSpeakSyllable = onSpeakSyllable?.let { speak -> { syllable -> speak(word, syllable) } },
                onSpeakBySyllables = onSpeakWordBySyllables?.let { speak -> { speak(word) } },
            )
            if (WordCatalog.isDecodableAt(word, state.unlockedStep)) KeyBadge(Modifier.align(Alignment.TopStart))
        }
        PageButtons("Mot précédent", "Mot suivant", onPrev, onNext)
    }
}

/** Nom de la catégorie, pour l'adulte, et avancée dans ses mots, sans chiffre. */
@Composable
private fun RoomProgress(theme: ThemeId, index: Int, count: Int, colors: RoomColors) {
    Column(
        Modifier
            .clip(PillShape)
            .background(LocalKlemo.current.surface)
            .padding(horizontal = adaptive(phone = 18.dp, tablet = 26.dp), vertical = adaptive(phone = 6.dp, tablet = 8.dp))
            .semantics(mergeDescendants = true) { contentDescription = "${theme.label}, mot ${index + 1} sur $count" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RoomName(theme, fontSize = adaptive(phone = 16.sp, tablet = 21.sp))
        ChildProgressBar(
            progress = (index + 1).toFloat() / count.coerceAtLeast(1),
            fillColor = colors.accent,
            trackColor = colors.page,
            modifier = Modifier.width(adaptive(phone = 116.dp, tablet = 220.dp)),
            height = adaptive(phone = 8.dp, tablet = 10.dp),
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
        .swipePages(word.id, onPrev, onNext)
        .graphicsLayer {
            scaleX = bounce.value
            scaleY = bounce.value
        }
        .card(shape = RoundedCornerShape(adaptive(phone = KlemoRadius.Card, tablet = 44.dp)))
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
                fontSize = wordFontSize(word),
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

/** Taille d'un mot en touches-syllabes sous sa photo : plus il a de syllabes, plus elles sont petites. */
@Composable
internal fun wordFontSize(word: WordEntry): TextUnit = when {
    word.syllables.size >= 4 -> adaptive(phone = 32.sp, tablet = 42.sp)
    word.syllables.size == 3 -> adaptive(phone = 38.sp, tablet = 58.sp)
    else -> adaptive(phone = 44.sp, tablet = 58.sp)
}

/** Photo du mot : la toucher fait entendre le mot entier. */
@Composable
internal fun PhotoZone(word: WordEntry, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(adaptive(phone = KlemoRadius.L, tablet = 22.dp)))
            .background(Color.White)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "${word.spokenWithArticle}, touche la photo pour écouter le mot entier" },
        contentAlignment = Alignment.Center,
    ) {
        word.photo?.let { Picture(it, Modifier.fillMaxSize(0.90f)) }
        SpeakerBadge(
            size = adaptive(phone = 40.dp, tablet = 48.dp),
            iconSize = adaptive(phone = 22.dp, tablet = 26.dp),
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

/** Clé dorée sur les mots que l'enfant peut déjà lire tout seul. */
@Composable
private fun KeyBadge(modifier: Modifier) {
    Box(
        modifier
            .padding(adaptive(phone = 16.dp, tablet = 26.dp))
            .size(adaptive(phone = 40.dp, tablet = 48.dp))
            .card(KlemoKeyBg, shape = CircleShape)
            .semantics { contentDescription = "Mot déchiffrable avec tes clés" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = KlemoKeyInk, modifier = Modifier.size(adaptive(phone = 22.dp, tablet = 26.dp)))
    }
}

/** Bouton sans texte : un haut-parleur et une gommette par syllabe ; lit syllabe par syllabe, puis le mot entier. */
@Composable
private fun ReadBySyllablesButton(syllableCount: Int, onClick: () -> Unit) {
    ToyKey(
        contentDescription = "Écouter syllabe par syllabe puis le mot entier",
        onClick = onClick,
        color = KlemoSpeakBg,
        shape = PillShape,
        modifier = Modifier.height(adaptive(phone = 64.dp, tablet = 74.dp)),
    ) {
        Row(
            Modifier.padding(horizontal = adaptive(phone = 24.dp, tablet = 30.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 14.dp)),
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = KlemoBlue,
                modifier = Modifier.size(adaptive(phone = 32.dp, tablet = 36.dp)),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(syllableCount.coerceIn(2, 4)) { index ->
                    Box(
                        Modifier
                            .size(adaptive(phone = 16.dp, tablet = 20.dp))
                            .clip(CircleShape)
                            .background(if (index % 2 == 0) LocalKlemo.current.text else KlemoBlue),
                    )
                }
            }
        }
    }
}

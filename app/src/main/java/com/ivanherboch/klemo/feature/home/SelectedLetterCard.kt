package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.KlemoPencil
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.KlemoSkyBg
import com.ivanherboch.klemo.ui.KlemoSkyBorder
import com.ivanherboch.klemo.ui.KlemoSkyInk
import com.ivanherboch.klemo.ui.KlemoVowelBg
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.SpeakerBadge
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.rememberSyllableSpotlight
import com.ivanherboch.klemo.voice.speak

private const val TAPPED_SYLLABLE_MS = 700L
private const val WAVE_DELAY_MS = 400L

/** Barre verticale qui rappelle de quel côté se trouve la hampe de b, d, p et q. */
private val StemMark = Color(0xFF14B8A6)

/**
 * Lettre choisie et son mot-repère : lettre à écouter, photo, syllabes parlantes et crayon pour la tracer.
 * [stacked] : tout l'un sous l'autre, en grand, à côté de la grille ; sinon une bande au-dessus d'elle.
 */
@Composable
internal fun SelectedLetterCard(
    entry: AlphabetLetter,
    style: LetterStyle,
    stacked: Boolean,
    readingSyllableIndex: Int?,
    onSpeak: () -> Unit,
    onSpeakSyllable: ((WordEntry, String) -> Unit)?,
    onSpeakWordBySyllables: ((WordEntry) -> Unit)?,
    onTrace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val word = WordCatalog.byId[entry.exampleWordId]
    val spotlight = rememberSyllableSpotlight(
        word = word,
        key = entry.letter,
        readingIndex = readingSyllableIndex,
        holdMs = TAPPED_SYLLABLE_MS,
        waveDelayMs = WAVE_DELAY_MS,
        discover = onSpeakSyllable != null,
    )
    val photo: @Composable () -> Unit = {
        if (word != null) {
            WordPhoto(word, stacked) {
                if (onSpeakWordBySyllables != null && word.syllables.size >= 2) onSpeakWordBySyllables(word) else onSpeak()
            }
        }
    }
    val syllables: @Composable () -> Unit = {
        if (word != null) {
            val long = word.syllables.size >= 3
            SyllableWordDisplay(
                word = word,
                style = style,
                fontSize = if (stacked) {
                    adaptive(phone = if (long) 26.sp else 32.sp, tablet = if (long) 34.sp else 42.sp)
                } else {
                    adaptive(phone = if (long) 22.sp else 26.sp, tablet = 36.sp)
                },
                showArcs = true,
                showArticle = true,
                highlightedSyllableIndex = spotlight.index,
                highlightAll = spotlight.wholeWord,
                onSyllableTap = onSpeakSyllable?.let { speak ->
                    { index, syllable ->
                        spotlight.tap(index)
                        speak(word, syllable)
                    }
                },
            )
        }
    }
    val pencil: @Composable (Dp, Dp, Modifier) -> Unit = { height, iconSize, m ->
        KlemoPillButton(
            colors = KlemoPencil,
            onClick = onTrace,
            modifier = m,
            height = height,
            icon = Icons.Rounded.Edit,
            iconSize = iconSize,
            contentDescription = "Tracer la lettre ${entry.letter}",
        )
    }

    Column(
        modifier
            .card(
                background = c.surface,
                borderColor = if (entry.isVowel) KlemoSkyBorder else c.outline,
                shape = RoundedCornerShape(adaptive(phone = KlemoRadius.Card, tablet = 28.dp)),
            )
            .padding(
                horizontal = adaptive(phone = if (stacked) 18.dp else 10.dp, tablet = 18.dp),
                vertical = adaptive(phone = if (stacked) 14.dp else 10.dp, tablet = 14.dp),
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (stacked) Arrangement.SpaceEvenly else Arrangement.spacedBy(adaptive(phone = 8.dp, tablet = 12.dp)),
    ) {
        if (stacked) {
            LetterBadge(entry, style, stacked = true, onSpeak = onSpeak)
            photo()
            syllables()
            pencil(adaptive(phone = 66.dp, tablet = 76.dp), adaptive(phone = 34.dp, tablet = 38.dp), Modifier.fillMaxWidth(0.75f))
        } else {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val pencilSize = adaptive(phone = 58.dp, tablet = 70.dp)
                LetterBadge(entry, style, stacked = false, onSpeak = onSpeak)
                photo()
                pencil(pencilSize, adaptive(phone = 28.dp, tablet = 34.dp), Modifier.size(pencilSize))
            }
            syllables()
        }
    }
}

/** La lettre dans l'écriture choisie et, plus petite, sa jumelle : majuscule à côté de la script, ou l'inverse. */
@Composable
private fun LetterBadge(entry: AlphabetLetter, style: LetterStyle, stacked: Boolean, onSpeak: () -> Unit) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(adaptive(phone = 20.dp, tablet = 24.dp))
    val twinStyle = if (style == LetterStyle.UPPERCASE) LetterStyle.SCRIPT else LetterStyle.UPPERCASE
    val stem = LetterStrokes.stemStrokeIndex(entry.letter, uppercase = style == LetterStyle.UPPERCASE)
    Box(
        Modifier
            .width(if (stacked) adaptive(phone = 132.dp, tablet = 168.dp) else adaptive(phone = 80.dp, tablet = 108.dp))
            .height(if (stacked) adaptive(phone = 112.dp, tablet = 132.dp) else adaptive(phone = 68.dp, tablet = 88.dp))
            .clip(shape)
            .background(if (entry.isVowel) KlemoVowelBg else KlemoSkyBg)
            .border(3.dp, if (entry.isVowel) KlemoSkyBorder else c.outline, shape)
            .clickable(role = Role.Button, onClick = onSpeak)
            .semantics {
                contentDescription = "${if (entry.isVowel) "voyelle" else "lettre"} ${entry.letter}. Touche pour écouter."
            },
        contentAlignment = Alignment.Center,
    ) {
        if (stem != null) {
            Box(
                Modifier
                    .align(if (stem == 0) Alignment.CenterStart else Alignment.CenterEnd)
                    .fillMaxHeight(0.76f)
                    .width(6.dp)
                    .clip(PillShape)
                    .background(StemMark),
            )
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(if (stacked) 6.dp else 4.dp),
        ) {
            LearningText(
                text = entry.letter,
                style = style,
                fontSize = if (stacked) adaptive(phone = 56.sp, tablet = 66.sp) else adaptive(phone = 36.sp, tablet = 46.sp),
                color = if (entry.isVowel) KlemoSkyInk else c.text,
            )
            LearningText(
                text = entry.letter,
                style = twinStyle,
                fontSize = if (stacked) adaptive(phone = 30.sp, tablet = 36.sp) else adaptive(phone = 20.sp, tablet = 26.sp),
                weight = FontWeight.SemiBold,
                color = c.blueText,
                modifier = Modifier.padding(bottom = if (stacked) 8.dp else 4.dp),
            )
        }
    }
}

@Composable
private fun WordPhoto(word: WordEntry, stacked: Boolean, onClick: () -> Unit) {
    val picture = PICTURE_RES[word.pictureKey] ?: return
    val shape = RoundedCornerShape(adaptive(phone = 14.dp, tablet = 20.dp))
    Box(
        Modifier
            .size(if (stacked) adaptive(phone = 128.dp, tablet = 200.dp) else adaptive(phone = 74.dp, tablet = 104.dp))
            .clip(shape)
            .background(Color.White)
            .border(2.dp, LocalKlemo.current.outline.copy(alpha = 0.7f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(adaptive(phone = 4.dp, tablet = 8.dp))
            .semantics { contentDescription = "${word.spokenWithArticle}, touche pour écouter" },
        contentAlignment = Alignment.Center,
    ) {
        Picture(picture, Modifier.fillMaxSize())
        SpeakerBadge(
            size = adaptive(phone = if (stacked) 26.dp else 20.dp, tablet = 26.dp),
            iconSize = adaptive(phone = if (stacked) 16.dp else 13.dp, tablet = 16.dp),
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

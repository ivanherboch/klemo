package com.ivanherboch.klemo.feature.voicelab

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoChip
import com.ivanherboch.klemo.ui.KlemoCoral
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.GraphicEq
import com.ivanherboch.klemo.ui.icons.Pause
import com.ivanherboch.klemo.ui.icons.ThumbDown
import com.ivanherboch.klemo.ui.icons.ThumbUp
import com.ivanherboch.klemo.ui.icons.VolumeOff
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.Flaw
import com.ivanherboch.klemo.voice.Verdict

private val GAP = 6.dp

/** Les sons de la série en [columns] colonnes, tous à l'écran et toujours à la même place : on peut toucher celui d'avant sans le chercher. */
@Composable
internal fun SeriesBoard(series: Series, columns: Int, state: VoiceLabState, onTouch: (BenchSound) -> Unit, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        val rows = Series.SIZE / columns
        val height = ((maxHeight - GAP * (rows - 1)) / rows).coerceAtMost(240.dp)
        Column(verticalArrangement = Arrangement.spacedBy(GAP)) {
            for (line in series.sounds.chunked(columns)) {
                Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
                    for (sound in line) SoundTile(sound, state, heard = sound.id in series.heard, onTouch, height, Modifier.weight(1f))
                    repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Un son de la série : pâle tant qu'on ne l'a pas entendu, bleu quand on l'entend, rouge quand il ne va pas. */
@Composable
private fun SoundTile(sound: BenchSound, state: VoiceLabState, heard: Boolean, onTouch: (BenchSound) -> Unit, height: Dp, modifier: Modifier) {
    val c = LocalKlemo.current
    val bad = state.reviewOf(sound).verdict == Verdict.BAD
    val playing = state.playingId == sound.id
    val written = sound.written(state.page.category)
    val expected = sound.expected(state.page.category)
    val density = LocalDensity.current
    val shape = RoundedCornerShape(KlemoRadius.M)
    val (fill, edge, ink) = when {
        bad -> Triple(c.redRole.fill.copy(alpha = 0.16f), c.redRole.fill, c.redText)
        playing -> Triple(c.blueRole.fill.copy(alpha = 0.16f), c.blueRole.fill, c.blueText)
        heard -> Triple(c.surface, c.outlineStrong, c.text)
        else -> Triple(Color.Transparent, c.outline, c.muted)
    }
    Box(
        modifier
            .height(height)
            .clip(shape)
            .background(fill)
            .border(if (bad || playing) 3.dp else 1.5.dp, edge, shape)
            // Pas de petite bulle sonore ici : elle couvrirait le son qu'on écoute.
            .clickable(onClickLabel = if (bad) "dire qu'il est bon" else "dire qu'il est mauvais", role = Role.Button) { onTouch(sound) }
            .semantics { stateDescription = listOfNotNull("mauvais".takeIf { bad }, if (playing) "en cours" else if (heard) "écouté" else "à écouter").joinToString(", ") }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Combien de petites lignes tiennent sous le mot. Ce que Léo doit dire passe avant tout : s'il n'y a pas la place, c'est le mot qui rapetisse.
            val usual = if (height > 120.dp) 40.sp else 26.sp
            fun linesUnder(size: TextUnit) = with(density) { ((height - 8.dp - size.toDp() * 1.2f) / (12.sp.toDp() * 1.3f)).toInt() }
            val biggest = if (expected == null || linesUnder(usual) > 0) usual else listOf(17.sp, 15.sp).firstOrNull { linesUnder(it) > 0 } ?: usual
            var lines = linesUnder(biggest)
            BasicText(
                written.first(),
                style = MaterialTheme.typography.titleLarge.copy(color = ink, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = biggest, stepSize = 1.sp),
            )
            val style = MaterialTheme.typography.labelSmall.copy(color = ink, textAlign = TextAlign.Center)
            @Composable
            fun Under(text: String, most: Int) {
                if (text.isEmpty() || lines < 1) return
                BasicText(
                    text,
                    style = style,
                    maxLines = lines.coerceAtMost(most),
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
                )
                lines -= most
            }
            val others = written.drop(1).joinToString(", ")
            if (expected != null) {
                Under(expected.quoted, 1)
                Under(expected.why, 2)
            }
            Under(if (sound.id in state.outdated) "refait" else if (expected == null || others.isEmpty()) others else "aussi $others", 1)
        }
        val icon = if (playing) Icons.Rounded.GraphicEq else if (bad) Icons.Rounded.ThumbDown else null
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.align(Alignment.TopEnd).size(16.dp))
    }
}

/** La série est finie et des sons sont marqués : il reste à dire ce qui ne va pas. */
internal val VoiceLabState.askingWhy: Boolean get() = !running && series?.finished == true && badInSeries.isNotEmpty()

/** Quoi faire maintenant, et de quoi revenir en arrière. */
@Composable
internal fun SeriesHint(state: VoiceLabState, actions: VoiceLabActions) {
    val series = state.series ?: return
    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            when {
                state.running -> "Touchez ce qui ne va pas, même un peu après."
                state.askingWhy -> "Dites ce qui ne va pas, si vous voulez."
                series.finished -> "Un doute ? Touchez un son pour le réentendre."
                series.heard.isNotEmpty() -> "En pause."
                series.sounds.any { it.expected(state.page.category) != null } -> "Dessous, ce que Léo doit dire. Touchez seulement ce qui ne va pas."
                else -> "Les sons s'enchaînent. Touchez seulement ceux qui ne vont pas."
            },
            color = LocalKlemo.current.text,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        when {
            series.finished && !state.running -> KlemoButton("Réécouter", actions.onReplaySeries)
            state.canGoBack -> KlemoButton("Série d'avant", actions.onGoBack)
        }
    }
}

/** Le seul gros bouton : écouter, attendre, puis dire que le reste est bon. */
@Composable
internal fun SeriesButton(state: VoiceLabState, actions: VoiceLabActions) {
    val series = state.series ?: return
    val good = series.sounds.size - state.badInSeries.size
    val (label, icon, color) = when {
        state.running -> Triple("Pause", Icons.Rounded.Pause, KlemoBlue)
        series.finished -> Triple(
            when {
                state.badInSeries.isEmpty() -> "Tout est bon"
                good == 0 -> "Série suivante"
                good == 1 -> "L'autre est bon"
                else -> "Les $good autres sont bons"
            },
            Icons.Rounded.ThumbUp,
            KlemoGreen,
        )
        state.engineInfo.mediaVolumeZero -> Triple("Remettre le son", Icons.AutoMirrored.Rounded.VolumeOff, KlemoCoral)
        series.heard.isNotEmpty() -> Triple("Continuer", Icons.Rounded.PlayArrow, KlemoBlue)
        else -> Triple(if (series.sounds.size == 1) "Écouter le son" else "Écouter les ${series.sounds.size} sons", Icons.Rounded.PlayArrow, KlemoBlue)
    }
    KlemoPillButton(
        label = label,
        color = color,
        onClick = when {
            state.running -> actions.onStartOrPause
            series.finished -> actions.onValidate
            state.engineInfo.mediaVolumeZero -> actions.onUnmute
            else -> actions.onStartOrPause
        },
        modifier = Modifier.fillMaxWidth(),
        icon = icon,
    )
}

/** Les sons marqués, chacun sur une ligne : le réentendre, et dire en un appui ce qui ne va pas. */
@Composable
internal fun BadSounds(state: VoiceLabState, actions: VoiceLabActions, modifier: Modifier) {
    val c = LocalKlemo.current
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        if (!state.askingWhy) return@Column
        for (sound in state.badInSeries) {
            val review = state.reviewOf(sound)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val written = sound.written(state.page.category).first()
                KlemoIconButton(Icons.AutoMirrored.Rounded.VolumeUp, "Réécouter $written", { actions.onPlay(sound) }, accent = c.blue)
                Text(written, color = c.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(56.dp))
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (flaw in Flaw.entries) KlemoChip(flaw.label, flaw in review.flaws, { actions.onToggleFlaw(sound, flaw) }, c.red)
                    KlemoIconButton(Icons.Rounded.Edit, "Écrire une remarque sur $written", { actions.onOpenRemark(sound) }, selected = review.comment.isNotBlank(), accent = c.blue)
                }
            }
        }
    }
}

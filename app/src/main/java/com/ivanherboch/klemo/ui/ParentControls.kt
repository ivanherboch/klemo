package com.ivanherboch.klemo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.voice.Voice
import java.util.Locale
import kotlin.math.abs

/** Pastille de filtre Material 3 : cible tactile 48 dp, état annoncé par TalkBack. */
@Composable
private fun KlemoChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accent: Color,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val r = c.role(accent)
    FilterChip(
        selected = selected,
        onClick = { fb?.key(); onClick() },
        label = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.semantics { stateDescription = if (selected) "sélectionné" else "non sélectionné" },
        shape = PillShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = c.surface,
            labelColor = c.text,
            selectedContainerColor = r.fill,
            selectedLabelColor = r.onFill,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = c.outlineStrong,
            selectedBorderColor = r.fill,
            borderWidth = 1.5.dp,
        ),
    )
}

/** Choix unique présenté en pastilles, qui passent à la ligne quand la place manque. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChipRow(
    options: Iterable<T>,
    isSelected: (T) -> Boolean,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    accent: (T) -> Color? = { null },
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (option in options) {
            KlemoChip(
                label = label(option),
                selected = isSelected(option),
                onClick = { onSelect(option) },
                accent = accent(option) ?: LocalKlemo.current.blue,
            )
        }
    }
}

/** Vitesses de lecture proposées aux parents. */
@Composable
fun SpeechRateChips(rate: Float, onSelect: (Float) -> Unit) {
    ChipRow(
        options = Voice.SPEECH_RATES,
        isSelected = { abs(rate - it) < 0.01f },
        label = { String.format(Locale.FRANCE, "%.2f×", it) },
        onSelect = onSelect,
    )
}

/** Rangée de boutons de largeur égale. */
@Composable
fun EqualRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Champ de saisie Material 3 sur une ligne, au style Klémo. */
@Composable
fun KlemoTextField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    val c = LocalKlemo.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label) },
        modifier = modifier,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = c.text,
            unfocusedTextColor = c.text,
            focusedBorderColor = c.blueRole.text,
            unfocusedBorderColor = c.outlineStrong,
            cursorColor = c.blueRole.text,
            focusedLabelColor = c.blueRole.text,
            unfocusedLabelColor = c.muted,
        ),
    )
}

/** Petit texte d'explication. */
@Composable
fun Caption(text: String, color: Color = LocalKlemo.current.muted) {
    Text(text, color = color, style = MaterialTheme.typography.bodySmall)
}

/** Intertitre d'une rubrique, annoncé comme tel par TalkBack. */
@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        color = LocalKlemo.current.muted,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp).semantics { heading() },
    )
}

/** Petite pastille d'information (ex. catégorie, badge « modifié »). */
@Composable
fun InfoPill(text: String, icon: ImageVector? = null, accent: Color? = null) {
    val c = LocalKlemo.current
    val r = c.role(accent)
    Row(
        Modifier
            .clip(RoundedCornerShape(KlemoRadius.L))
            .background(if (accent == null) c.surfaceHi else r.fill.copy(alpha = 0.14f))
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (accent == null) c.text else r.text,
                modifier = Modifier.padding(end = 4.dp).size(15.dp),
            )
        }
        Text(
            text,
            color = if (accent == null) c.text else r.text,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

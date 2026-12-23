package com.ivanherboch.klemo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/** Pastille de filtre Material 3 : cible tactile 48 dp, état annoncé par TalkBack. */
@Composable
fun KlemoChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LocalKlemo.current.blue,
    icon: ImageVector? = null,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val r = c.role(accent)
    FilterChip(
        selected = selected,
        onClick = { fb?.key(); onClick() },
        label = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier.semantics { stateDescription = if (selected) "sélectionné" else "non sélectionné" },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(18.dp)) } },
        shape = PillShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = c.surface,
            labelColor = c.text,
            iconColor = c.text,
            selectedContainerColor = r.fill,
            selectedLabelColor = r.onFill,
            selectedLeadingIconColor = r.onFill,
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

/** Rangée de boutons de largeur égale. */
@Composable
fun EqualRow(modifier: Modifier = Modifier, gap: Dp = 8.dp, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Couleurs des champs de saisie Klémo. */
@Composable
fun klemoTextFieldColors(): TextFieldColors {
    val c = LocalKlemo.current
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = c.text,
        unfocusedTextColor = c.text,
        errorTextColor = c.text,
        focusedBorderColor = c.blueRole.text,
        unfocusedBorderColor = c.outlineStrong,
        cursorColor = c.blueRole.text,
        focusedLabelColor = c.blueRole.text,
        unfocusedLabelColor = c.muted,
        focusedLeadingIconColor = c.muted,
        unfocusedLeadingIconColor = c.muted,
        focusedSupportingTextColor = c.muted,
        unfocusedSupportingTextColor = c.muted,
    )
}

/** Champ de saisie Material 3 sur une ligne, au style Klémo. */
@Composable
fun KlemoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        isError = isError,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = modifier,
        colors = klemoTextFieldColors(),
    )
}

/** Barre de progression visuelle douce pour remplacer les fractions chiffrées en zone enfant. */
@Composable
fun ChildProgressBar(
    progress: Float,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 9.dp,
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

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = LocalKlemo.current.muted,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier.padding(top = 12.dp, bottom = 4.dp).semantics { heading() },
    )
}

/** Petite pastille d'information (ex. catégorie, badge « modifié »). */
@Composable
fun InfoPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color? = null,
    description: String? = null,
) {
    val c = LocalKlemo.current
    val r = c.role(accent)
    Row(
        modifier
            .clip(RoundedCornerShape(KlemoRadius.L))
            .background(if (accent == null) c.surfaceHi else r.fill.copy(alpha = 0.14f))
            .semantics(mergeDescendants = true) { if (description != null) contentDescription = description }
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

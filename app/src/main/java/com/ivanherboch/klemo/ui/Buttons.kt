package com.ivanherboch.klemo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first

/** Variantes de bouton standard du design system. */
enum class ButtonVariant { PRIMARY, TONAL, OUTLINED, GHOST }

private data class ButtonColors(val bg: Color, val fg: Color, val border: Color?)

@Composable
private fun buttonColors(variant: ButtonVariant, accent: Color?, enabled: Boolean): ButtonColors {
    val c = LocalKlemo.current
    val r = c.role(accent)
    if (!enabled) {
        return ButtonColors(
            if (variant == ButtonVariant.GHOST) Color.Transparent else c.surfaceSubtle,
            c.muted,
            if (variant == ButtonVariant.OUTLINED) c.outline else null,
        )
    }
    return when (variant) {
        ButtonVariant.PRIMARY -> if (accent == null) ButtonColors(c.text, c.bg, null) else ButtonColors(r.fill, r.onFill, null)
        ButtonVariant.TONAL -> if (accent == null) ButtonColors(c.surfaceHi, c.text, null)
        else ButtonColors(r.fill.copy(alpha = 0.14f), r.text, null)
        ButtonVariant.OUTLINED -> ButtonColors(
            Color.Transparent,
            if (accent == null) c.text else r.text,
            if (accent == null) c.outlineStrong else r.text,
        )
        ButtonVariant.GHOST -> ButtonColors(Color.Transparent, if (accent == null) c.text else r.text, null)
    }
}

/**
 * Bouton texte (avec icône optionnelle) : cible tactile toujours ≥ 48 dp.
 * [filled] = variante PRIMARY, [accent] sans [filled] = TONAL, sinon TONAL neutre.
 */
@Composable
fun KlemoButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color? = null,
    filled: Boolean = false,
    height: Dp = 48.dp,
    icon: ImageVector? = null,
    variant: ButtonVariant? = null,
    contentDescription: String? = null,
) {
    val fb = LocalFeedback.current
    val v = variant ?: if (filled) ButtonVariant.PRIMARY else ButtonVariant.TONAL
    val col = buttonColors(v, accent, enabled)
    val shape = RoundedCornerShape(KlemoRadius.M)
    Row(
        modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = height)
            .clip(shape)
            .background(col.bg)
            .then(if (col.border != null) Modifier.border(BorderStroke(1.5.dp, col.border), shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, indication = ripple(), interactionSource = null) { fb?.key(); onClick() }
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAndLabel(icon, label, col.fg)
    }
}

/**
 * Icône puis libellé d'un [KlemoButton]. Si l'icône obligeait à couper un mot du libellé (grande police),
 * elle s'efface : le libellé reste entier et lisible.
 */
@Composable
private fun IconAndLabel(icon: ImageVector?, label: String, color: Color) {
    Layout(
        content = {
            if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            if (label.isNotEmpty()) {
                Text(
                    label,
                    color = color,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        },
    ) { ms, c ->
        val iconM = if (icon != null) ms.first() else null
        val textM = if (label.isNotEmpty()) ms.last() else null
        val gap = if (iconM != null && textM != null) 6.dp.roundToPx() else 0
        val showIcon = iconM != null && (
            textM == null || !c.hasBoundedWidth ||
                20.dp.roundToPx() + gap + textM.minIntrinsicWidth(Constraints.Infinity) <= c.maxWidth
            )
        val ip = if (showIcon) iconM!!.measure(Constraints()) else null
        val used = if (ip != null) ip.width + if (textM != null) gap else 0 else 0
        val tp = textM?.measure(
            Constraints(
                maxWidth = if (c.hasBoundedWidth) (c.maxWidth - used).coerceAtLeast(0) else Constraints.Infinity,
                maxHeight = c.maxHeight,
            ),
        )
        val w = (used + (tp?.width ?: 0)).coerceIn(c.minWidth, c.maxWidth)
        val h = maxOf(ip?.height ?: 0, tp?.height ?: 0).coerceIn(c.minHeight, c.maxHeight)
        layout(w, h) {
            val x0 = (w - used - (tp?.width ?: 0)) / 2
            ip?.placeRelative(x0, (h - ip.height) / 2)
            tp?.placeRelative(x0 + used, (h - tp.height) / 2)
        }
    }
}

/** Bouton-icône 48 × 48 dp avec info-bulle et description TalkBack. */
@Composable
fun KlemoIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color? = null,
    filled: Boolean = false,
    selected: Boolean? = null,
    badge: String? = null,
) = KlemoIconButtonImpl(rememberVectorPainter(icon), contentDescription, onClick, modifier, enabled, accent, filled, selected, badge)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KlemoIconButtonImpl(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    accent: Color?,
    filled: Boolean,
    selected: Boolean?,
    badge: String?,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val r = c.role(accent)
    val on = selected == true || filled
    val bg = when {
        !enabled -> c.surfaceSubtle
        on -> r.fill.takeIf { accent != null } ?: c.text
        selected == false -> c.surfaceHi
        accent != null -> r.fill.copy(alpha = 0.14f)
        else -> c.surfaceHi
    }
    val fg = when {
        !enabled -> c.muted.copy(alpha = 0.45f)
        on -> if (accent != null) r.onFill else c.bg
        selected == false -> c.text
        accent != null -> r.text
        else -> c.text
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(contentDescription) } },
        state = rememberTooltipState(),
    ) {
        Box(
            modifier
                .size(48.dp)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    indication = ripple(bounded = false, radius = 24.dp),
                    interactionSource = null,
                ) { fb?.key(); onClick() }
                .semantics {
                    this.contentDescription = contentDescription + (badge?.let { " ($it)" } ?: "")
                    if (selected != null) {
                        this.selected = selected
                        stateDescription = if (selected) "activé" else "désactivé"
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(KlemoRadius.M)).background(bg), contentAlignment = Alignment.Center) {
                Icon(painter, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
            }
            if (badge != null) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 1.dp, end = 1.dp)
                        .clip(CircleShape)
                        .background(r.fill.takeIf { accent != null } ?: c.text)
                        .padding(horizontal = 4.dp),
                ) {
                    Text(badge, color = if (accent != null) r.onFill else c.bg, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

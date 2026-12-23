package com.ivanherboch.klemo.ui

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Taille minimale d'un texte dans l'application (labelSmall). */
val MIN_TEXT = 11.sp

/**
 * Texte qui s'adapte à la place disponible sans jamais descendre sous 11 sp :
 * au-delà, il passe à la ligne (jusqu'à [maxLines]) puis se termine par « … ».
 * Respecte l'échelle de police du système et utilise des chiffres tabulaires.
 */
@Composable
fun AutoText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKlemo.current.text,
    maxSize: TextUnit = 14.sp,
    minSize: TextUnit = 12.sp,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
) {
    val lo = if (minSize.value < MIN_TEXT.value) MIN_TEXT else minSize
    val hi = if (maxSize.value < lo.value) lo else maxSize
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontWeight = weight,
            textAlign = align,
            lineHeight = 1.25.em,
            fontFamily = LocalKlemoFont.current,
            fontFeatureSettings = TNUM,
        ),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = lo, maxFontSize = hi, stepSize = 0.5.sp),
    )
}

/** Vrai si le système a désactivé les animations (« Supprimer les animations »). */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }.getOrDefault(true)
    }
}

/**
 * Bouton pilule 3D Klémo (repris de KidButton dans ChessDuck) : face colorée sur une tranche basse
 * plus sombre de 6 dp ; la face s'enfonce à l'appui avec un ressort raide (instantané si les
 * animations sont désactivées dans Android). Contenu blanc, retour haptique.
 */
@Composable
fun KlemoPillButton(
    label: String,
    colors: Pair<Color, Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    maxSize: TextUnit = 17.sp,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    iconRotation: Float = 0f,
    iconSize: Dp = if (label.isEmpty()) 34.dp else 22.dp,
) {
    val fb = LocalFeedback.current
    val animations = rememberAnimationsEnabled()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = 6.dp
    val targetSink = if (pressed && enabled) depth else 0.dp
    val sink by if (animations) {
        animateDpAsState(targetSink, spring(stiffness = Spring.StiffnessHigh), label = "pillSink")
    } else {
        animateDpAsState(targetSink, spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy), label = "pillSinkFlat")
    }
    val effectiveSink = if (animations) sink else targetSink
    val face = if (enabled) colors.first else KlemoPillDisabledFace
    val edge = if (enabled) colors.second else KlemoPillDisabledEdge
    val ink = if (enabled) Color.White else KlemoPillDisabledInk
    val pill = RoundedCornerShape(50)
    Box(modifier.heightIn(min = height).height(height)) {
        Box(Modifier.fillMaxSize().padding(top = depth).clip(pill).background(edge))
        Box(
            Modifier
                .fillMaxWidth()
                .height(height - depth)
                .offset(y = effectiveSink)
                .clip(pill)
                .background(face)
                .clickable(
                    interactionSource = source,
                    indication = ripple(color = Color.White),
                    enabled = enabled,
                    role = Role.Button,
                ) { fb?.key(); onClick() }
                .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
                .padding(horizontal = if (label.isEmpty()) 6.dp else 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (icon != null) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(iconSize).graphicsLayer { rotationZ = iconRotation },
                    )
                }
                if (label.isNotEmpty()) {
                    AutoText(
                        label,
                        color = ink,
                        maxSize = maxSize,
                        minSize = 12.sp,
                        weight = FontWeight.Bold,
                        align = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(start = if (icon != null) 6.dp else 0.dp),
                    )
                }
            }
        }
    }
}

/**
 * Bouton retour discret de la zone enfant (64 dp) : cercle blanc à bordure douce,
 * volontairement en retrait visuel pour éviter les sorties accidentelles en plein jeu.
 */
@Composable
fun ChildBackButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val tablet = LocalIsTablet.current
    val btnSize = if (tablet) 72.dp else 64.dp
    Box(
        modifier
            .size(btnSize)
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(c.surface)
            .border(if (tablet) 3.dp else 2.5.dp, c.outlineStrong, CircleShape)
            .clickable(role = Role.Button, indication = ripple(bounded = true), interactionSource = null) {
                fb?.key()
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = c.muted,
            modifier = Modifier.size(if (tablet) 34.dp else 30.dp),
        )
    }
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
    val pill = RoundedCornerShape(50)
    Box(
        modifier
            .height(height)
            .clip(pill)
            .background(trackColor),
    ) {
        if (visualFill > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(visualFill)
                    .fillMaxSize()
                    .clip(pill)
                    .background(fillColor),
            )
        }
    }
}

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
        shape = RoundedCornerShape(50),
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

enum class Tone { INFO, GOOD, BAD, NEUTRAL, GOLD }

@Composable
fun toneRole(tone: Tone): AccentRole {
    val c = LocalKlemo.current
    return when (tone) {
        Tone.INFO -> c.blueRole
        Tone.GOOD -> c.greenRole
        Tone.BAD -> c.redRole
        Tone.GOLD -> c.goldRole
        Tone.NEUTRAL -> AccentRole(c.muted, c.outlineStrong, c.bg)
    }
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

/** Boutons segmentés Material 3 au style Klémo (segment actif bleu). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KlemoSegmentedRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector?>? = null,
) {
    val c = LocalKlemo.current
    SingleChoiceSegmentedButtonRow(modifier) {
        options.forEachIndexed { i, label ->
            val icon = icons?.getOrNull(i)
            SegmentedButton(
                selected = selectedIndex == i,
                onClick = { onSelect(i) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                icon = if (icon != null) {
                    { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else {
                    { SegmentedButtonDefaults.Icon(selectedIndex == i) }
                },
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = c.blueRole.fill,
                    activeContentColor = c.blueRole.onFill,
                    activeBorderColor = c.outlineStrong,
                    inactiveContainerColor = c.surface,
                    inactiveContentColor = c.text,
                    inactiveBorderColor = c.outlineStrong,
                ),
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 2, textAlign = TextAlign.Center)
            }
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

package com.ivanherboch.klemo.feature.drawinglab

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.feature.bench.RemarkSheet
import com.ivanherboch.klemo.feature.bench.othersAreGoodLabel
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.Verdict
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoChip
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.ThumbDown
import com.ivanherboch.klemo.ui.icons.ThumbUp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val GAP = 6.dp

/** L'encre des noms : ils sont écrits sur du blanc, comme les cartes de l'enfant, même quand l'Espace parents est sombre. */
private val Ink = Color(0xFF22304F)

/** Les dessins de la feuille en [columns] colonnes, tous à l'écran : rien à faire défiler, et chacun garde sa place. */
@Composable
internal fun DrawingSheet(state: DrawingLabState, columns: Int, actions: DrawingLabActions, modifier: Modifier) = BoxWithConstraints(modifier) {
    val rows = SHEET_SIZE / columns
    val height = (maxHeight - GAP * (rows - 1)) / rows
    Column(verticalArrangement = Arrangement.spacedBy(GAP)) {
        for (line in state.sheet.chunked(columns)) {
            Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
                for (drawing in line) key(drawing.id) {
                    DrawingTile(drawing, bad = state.reviewOf(drawing).verdict == Verdict.BAD, remade = drawing.id in state.outdated, actions, Modifier.weight(1f).height(height))
                }
                repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Un dessin sur son papier blanc, et ce qu'il doit montrer. Un appui : il ne va pas, ou il va ; un appui long le montre en grand. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawingTile(drawing: Drawing, bad: Boolean, remade: Boolean, actions: DrawingLabActions, modifier: Modifier) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.M)
    Box(
        modifier
            .clip(shape)
            .background(Color.White)
            .border(if (bad) 4.dp else 1.5.dp, if (bad) c.redRole.fill else c.outline, shape)
            .combinedClickable(
                onClickLabel = if (bad) "dire qu'il est bon" else "dire qu'il est mauvais",
                onLongClickLabel = "voir en grand",
                onLongClick = { actions.onEnlarge(drawing) },
                role = Role.Button,
                onClick = { actions.onTouch(drawing) },
            )
            .semantics { stateDescription = listOfNotNull("mauvais".takeIf { bad }, "refait".takeIf { remade }).joinToString(", ").ifEmpty { "pas marqué" } },
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Art(drawing, large = false, Modifier.weight(1f).fillMaxWidth())
            val style = MaterialTheme.typography.labelMedium
            BasicText(
                drawing.name,
                style = style.copy(color = Ink, textAlign = TextAlign.Center),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
            )
        }
        if (bad) {
            Icon(
                Icons.Rounded.ThumbDown,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).background(c.redRole.fill, CircleShape).padding(5.dp),
            )
        } else if (remade) {
            Text("refait", color = c.blueRole.onFill, style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).background(c.blueRole.fill, CircleShape).padding(horizontal = 6.dp))
        }
    }
}

/** Le dessin seul, muet pour un lecteur d'écran : son nom est écrit à côté. */
@Composable
private fun Art(drawing: Drawing, large: Boolean, modifier: Modifier) = Box(modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) { drawing.art(Modifier.fillMaxSize(), large) }

/** Un dessin au début d'une ligne. */
@Composable
internal fun Thumbnail(drawing: Drawing) = Art(drawing, large = false, Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(3.dp))

/** Une ligne qui ne change pas de hauteur : quoi faire, puis, dès qu'un dessin est marqué, ce qu'on lui reproche. Rien ne bouge sous le doigt. */
@Composable
internal fun WhatIsWrong(state: DrawingLabState, actions: DrawingLabActions) = BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.CenterStart) {
    val c = LocalKlemo.current
    val pointed = state.pointed
    val style = MaterialTheme.typography.bodyMedium
    if (pointed == null) {
        FittedText("Touchez ce qui ne va pas. Un appui long le montre en grand.", style.copy(color = c.text))
        return@BoxWithConstraints
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FittedText("${pointed.name} :", style.copy(color = c.text, fontWeight = FontWeight.Bold), Modifier.weight(1f))
        // Les reproches se servent d'abord ; le nom, déjà écrit sous le dessin, prend le reste.
        Row(Modifier.widthIn(max = this@BoxWithConstraints.maxWidth - NAME_ROOM).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (flaw in Flaw.OF_DRAWING) KlemoChip(flaw.label, flaw in state.reviewOf(pointed).flaws, { actions.onToggleFlaw(pointed, flaw) }, c.red)
        }
    }
}

private val NAME_ROOM = 64.dp

/** Deux lignes au plus : les lettres rapetissent plutôt que de se couper. */
@Composable
private fun FittedText(text: String, style: TextStyle, modifier: Modifier = Modifier) = BasicText(
    text,
    style = style,
    maxLines = 2,
    overflow = TextOverflow.Ellipsis,
    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
    modifier = modifier,
)

/** Le seul gros bouton : le reste est bon, et la feuille suivante arrive. À côté, celle d'avant. */
@Composable
internal fun SheetButtons(state: DrawingLabState, actions: DrawingLabActions) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    if (state.canGoBack) KlemoIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Page d'avant", actions.onGoBack, accent = LocalKlemo.current.blue)
    KlemoPillButton(
        label = othersAreGoodLabel(state.sheet.size, state.badInSheet, next = "Page suivante"),
        color = KlemoGreen,
        onClick = actions.onValidate,
        modifier = Modifier.weight(1f),
        icon = Icons.Rounded.ThumbUp,
    )
}

/** Un dessin en grand, et tout ce qu'on peut en dire. */
@Composable
internal fun LargeDrawing(drawing: Drawing, review: ItemReview, onSetVerdict: (Verdict) -> Unit, onToggleFlaw: (Flaw) -> Unit, onComment: (String) -> Unit, onClose: () -> Unit) {
    val c = LocalKlemo.current
    RemarkSheet(
        title = drawing.names.joinToString(", "),
        of = drawing,
        review = review,
        flaws = Flaw.OF_DRAWING,
        onToggleFlaw = onToggleFlaw,
        onComment = onComment,
        onClose = onClose,
        top = {
            drawing.about?.let { Caption(it) }
            val tall = (LocalConfiguration.current.screenHeightDp * 0.38f).dp.coerceAtMost(360.dp)
            Art(drawing, large = true, Modifier.padding(vertical = 8.dp).fillMaxWidth().height(tall).clip(RoundedCornerShape(KlemoRadius.M)).background(Color.White).padding(12.dp))
            EqualRow {
                for ((verdict, label, icon) in listOf(Triple(Verdict.BAD, "Mauvais", Icons.Rounded.ThumbDown), Triple(Verdict.GOOD, "Bon", Icons.Rounded.ThumbUp))) {
                    KlemoButton(
                        label,
                        { onSetVerdict(verdict) },
                        Modifier.weight(1f).semantics { stateDescription = if (review.verdict == verdict) "choisi" else "pas choisi" },
                        accent = if (verdict == Verdict.BAD) c.red else c.green,
                        variant = if (review.verdict == verdict) ButtonVariant.PRIMARY else ButtonVariant.OUTLINED,
                        icon = icon,
                    )
                }
            }
        },
    )
}

/** Lit d'avance, hors du fil de l'écran, ce que montre la feuille suivante : elle s'affiche d'un coup. */
@Composable
internal fun PrepareDrawings(next: List<Drawing>) {
    val resources = LocalContext.current.resources
    LaunchedEffect(next.map { it.id }) {
        withContext(Dispatchers.Default) { for (drawing in next) drawing.prepare(resources) }
    }
}

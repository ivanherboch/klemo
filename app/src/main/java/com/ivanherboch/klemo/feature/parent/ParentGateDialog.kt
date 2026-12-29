package com.ivanherboch.klemo.feature.parent

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.ParentCode
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoVeil
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.tied
import kotlinx.coroutines.delay

/** Personne ne touche plus rien : la porte se referme, et le jeu reprend. */
internal const val GATE_IDLE_MS = 20_000L

/** Un adulte peut rater une touche une fois ; un enfant qui tape au hasard, lui, est vite raccompagné. */
private const val GATE_TRIES = 2

/**
 * Porte de l'Espace parents, ouverte d'un appui sur le cadenas : un nombre écrit en toutes lettres (jamais lu par la voix), à taper en deux touches.
 * Elle s'ouvre dès le dernier chiffre. Après [GATE_TRIES] erreurs, [onRefused] ; après [GATE_IDLE_MS] sans rien toucher, elle se referme toute seule.
 * [place] : ce que le nombre va ouvrir. [note] : ce que l'adulte vient peut-être seulement vérifier, comme l'heure du réveil de Léo.
 * La même question, plus longue, garde ce qui ne se rattrape pas ([title]). [onMistake] : chaque nombre faux, même si la question se referme ensuite sans réponse.
 */
@Composable
fun ParentGateDialog(
    first: ParentCode,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit,
    onRefused: () -> Unit = onDismiss,
    note: String? = null,
    title: String? = null,
    place: String = "Espace parents",
    onMistake: () -> Unit = {},
) {
    val c = LocalKlemo.current
    var code by remember(first) { mutableStateOf(first) }
    var typed by remember(first) { mutableStateOf("") }
    var mistakes by remember(first) { mutableStateOf(0) }
    BackHandler(onBack = onDismiss)
    LaunchedEffect(code, typed) {
        delay(GATE_IDLE_MS)
        onDismiss()
    }

    fun type(digit: Int) {
        val now = typed + digit
        when {
            now.length < code.digits.length -> typed = now
            now == code.digits -> onSuccess()
            else -> {
                onMistake()
                if (++mistakes >= GATE_TRIES) return onRefused()
                typed = ""
                code = ParentGate.pick(after = code)
            }
        }
    }

    val question: @Composable (Modifier) -> Unit = { m ->
        Column(m, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (title == null) Text(place, color = c.muted, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            else Text(title.tied(), color = c.redText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (note != null) Text(note.tied(), color = c.text, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Text("Tapez ${code.words}", color = c.text, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Row(Modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (index in code.digits.indices) Slot(typed.getOrNull(index))
            }
            if (mistakes > 0) Text("Ce n'était pas le bon nombre. Essayez celui-ci.", color = c.redText, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
    val keys: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in (1..9).chunked(3)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (digit in row) ToyKey(contentDescription = "$digit", onClick = { type(digit) }, modifier = Modifier.weight(1f).height(56.dp), color = c.surfaceSubtle, shape = RoundedCornerShape(18.dp)) {
                        Text("$digit", color = c.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    val back: @Composable () -> Unit = {
        KlemoButton(label = "Retour", onClick = onDismiss, modifier = Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Rounded.ArrowBack, variant = ButtonVariant.TONAL)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(KlemoVeil)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        val panel = Modifier
            .padding(20.dp)
            .widthIn(max = if (LocalCompactHeight.current) 620.dp else 360.dp)
            .card(c.surface, elevation = 12.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
        if (LocalCompactHeight.current) {
            Row(panel, horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    question(Modifier.fillMaxWidth())
                    back()
                }
                keys(Modifier.weight(1f))
            }
        } else {
            Column(panel, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                question(Modifier.fillMaxWidth())
                keys(Modifier.fillMaxWidth())
                back()
            }
        }
    }
}

/** Un chiffre tapé, ou sa place. */
@Composable
private fun Slot(digit: Char?) {
    val c = LocalKlemo.current
    Box(Modifier.size(44.dp).background(c.surfaceSubtle, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
        if (digit != null) Text("$digit", color = c.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

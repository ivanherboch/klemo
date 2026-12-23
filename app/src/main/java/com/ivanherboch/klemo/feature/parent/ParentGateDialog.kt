package com.ivanherboch.klemo.feature.parent

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.ParentQuestion
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo
import kotlinx.coroutines.delay

/** Temps de lecture du message avant que la porte ne se referme. */
internal const val WRONG_ANSWER_MS = 2_500L

/**
 * Porte parentale : question ÉCRITE uniquement (jamais lue par la voix) afin qu'un enfant
 * non-lecteur ne puisse pas entrer dans l'Espace parents. Une mauvaise réponse referme la porte :
 * taper au hasard sur tous les boutons ne l'ouvre donc jamais.
 */
@Composable
fun ParentGateDialog(
    question: ParentQuestion,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalKlemo.current
    var wrongAttempt by remember(question) { mutableStateOf(false) }
    BackHandler(onBack = onDismiss)
    LaunchedEffect(wrongAttempt) {
        if (wrongAttempt) {
            delay(WRONG_ANSWER_MS)
            onDismiss()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x661F3B57))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(KlemoRadius.Card)
        Column(
            Modifier
                .padding(20.dp)
                .widthIn(max = 420.dp)
                .shadow(16.dp, shape)
                .clip(shape)
                .background(c.surface)
                .border(4.dp, c.outline, shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Espace parents",
                color = c.muted,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                question.prompt,
                color = c.text,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            if (wrongAttempt) {
                Text(
                    "Ce n'est pas la bonne réponse. Gardez à nouveau le doigt sur le cadenas pour réessayer.",
                    color = c.redText,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                question.choices.forEachIndexed { idx, choice ->
                    KlemoButton(
                        label = choice,
                        onClick = {
                            if (idx == question.correctIndex) onSuccess()
                            else wrongAttempt = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !wrongAttempt,
                        accent = c.blue,
                        variant = ButtonVariant.OUTLINED,
                        height = 50.dp,
                    )
                }
            }
            KlemoButton(
                label = "Retour",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                variant = ButtonVariant.TONAL,
            )
        }
    }
}

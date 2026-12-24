package com.ivanherboch.klemo.feature.exercise

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Line
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LetterTracingCanvas
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.adaptive

/**
 * « Trace la lettre… », « Trace le chiffre… » : Léo et l'ardoise, la plus grande possible. [sign] : ce qu'il faut tracer ;
 * [display] : son modèle, nul pour un trait ; [scenery] : le trait dont le paysage remplace la page blanche.
 */
@Composable
internal fun TraceLayout(
    sign: String,
    name: String,
    mood: LeoMood,
    completed: Boolean,
    style: LetterStyle,
    onLeoClick: () -> Unit,
    onStrokeCompleted: () -> Unit,
    onLetterCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    display: String? = Progression.graphemeById[sign]?.display ?: sign,
    scenery: Line? = null,
) {
    val open = LocalAnswersOpen.current
    LeoStage(
        mood = mood,
        onLeoClick = onLeoClick,
        sideLeo = adaptive(phone = 128.dp, tablet = 172.dp),
        topLeo = adaptive(phone = 96.dp, tablet = 152.dp),
        modifier = modifier,
    ) { m ->
        Box(m, contentAlignment = Alignment.Center) {
            LetterTracingCanvas(
                graphemeId = sign,
                display = display,
                name = name,
                letterStyle = style,
                completed = completed,
                enabled = open,
                scenery = scenery,
                onStrokeCompleted = onStrokeCompleted,
                onLetterCompleted = onLetterCompleted,
                modifier = Modifier
                    .answer(open || completed)
                    .widthIn(max = adaptive(phone = 460.dp, tablet = 620.dp))
                    .aspectRatio(1f, matchHeightConstraintsFirst = LocalIsTwoPane.current),
            )
        }
    }
}

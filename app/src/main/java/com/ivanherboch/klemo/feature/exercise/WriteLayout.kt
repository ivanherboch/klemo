package com.ivanherboch.klemo.feature.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.model
import com.ivanherboch.klemo.feature.slate.SlatePad
import com.ivanherboch.klemo.ui.FaceArt
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.SlateInk
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.forHand

/**
 * « Écris la lettre… », « Dessine un carré » : Léo et une grande ardoise vide, avec au besoin les objets à compter.
 * Aucun bouton : Léo lit dès que l'enfant s'arrête. Pendant qu'il montre, l'ardoise reste bien visible.
 */
@Composable
internal fun WriteLayout(
    ex: Exercise.WriteSign,
    mood: LeoMood,
    slate: SlateState,
    solved: Boolean,
    onLeoClick: () -> Unit,
    onWriting: () -> Unit,
    onWritten: (Ink) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ink = remember(ex.id) { SlateInk() }
    LaunchedEffect(ex.id, slate.page) { ink.clear() }
    val open = LocalAnswersOpen.current && !solved
    val pad: @Composable (Modifier) -> Unit = { m ->
        SlatePad(
            ink = ink,
            description = "Ardoise : écris avec ton doigt",
            model = ex.sign.model,
            shows = slate.shows,
            read = slate.read,
            onWriting = onWriting,
            onPause = onWritten,
            modifier = m.answer(open || solved || slate.shows > 0),
            stays = slate.stays,
            open = open,
        )
    }
    val stage = ex.stage
    // Sur un téléphone couché, les objets à compter prennent la place de Léo ; le haut-parleur reste en haut à droite.
    if (stage != null && LocalCompactHeight.current) {
        Row(modifier, horizontalArrangement = forHand(Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 28.dp)))) {
            Things(stage, Modifier.weight(1f).fillMaxHeight())
            pad(Modifier.weight(1f).fillMaxHeight())
        }
        return
    }
    LeoStage(
        mood = mood,
        onLeoClick = onLeoClick,
        sideLeo = adaptive(phone = 128.dp, tablet = 172.dp),
        topLeo = adaptive(phone = 96.dp, tablet = 152.dp),
        modifier = modifier,
    ) { m ->
        val gap = Arrangement.spacedBy(adaptive(phone = 14.dp, tablet = 24.dp))
        when {
            stage == null -> pad(m)
            LocalIsTwoPane.current -> Row(m, horizontalArrangement = forHand(gap)) {
                Things(stage, Modifier.weight(1f).fillMaxHeight())
                pad(Modifier.weight(1f).fillMaxHeight())
            }
            else -> Column(m, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = gap) {
                Things(stage, Modifier.weight(0.75f).fillMaxWidth())
                pad(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Things(stage: Face, modifier: Modifier) =
    Box(modifier.card()) { FaceArt(stage, Modifier.fillMaxSize().padding(adaptive(phone = 14.dp, tablet = 32.dp))) }

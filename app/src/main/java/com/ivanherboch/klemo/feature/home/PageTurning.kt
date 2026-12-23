package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.adaptive

/** Les pages juste après et juste avant celle de rang [index], en tournant en rond : un seul geste peut les montrer. */
internal fun <T> List<T>.neighbours(index: Int): List<T> = listOf(this[(index + 1) % size], this[(index + size - 1) % size])

/** Glissement du doigt à partir duquel la page se tourne. */
private val SWIPE_DISTANCE = 72.dp

/** Page de l'imagier, de l'abécédaire ou d'une leçon : elle suit un peu le doigt, puis se tourne. [key] : ce que montre la page. */
@Composable
internal fun Modifier.swipePages(key: Any, onPrev: () -> Unit, onNext: () -> Unit): Modifier {
    var dragX by remember(key) { mutableFloatStateOf(0f) }
    val prev by rememberUpdatedState(onPrev)
    val next by rememberUpdatedState(onNext)
    return graphicsLayer { translationX = dragX * 0.35f }
        .pointerInput(key) {
            detectHorizontalDragGestures(
                onDragCancel = { dragX = 0f },
                onDragEnd = {
                    when {
                        dragX <= -SWIPE_DISTANCE.toPx() -> next()
                        dragX >= SWIPE_DISTANCE.toPx() -> prev()
                    }
                    dragX = 0f
                },
                onHorizontalDrag = { change, amount ->
                    change.consume()
                    dragX += amount
                },
            )
        }
}

/**
 * Suivant : grand et vert, c'est le geste attendu. Précédent : plus petit et bleu ; sans [showPrev], sa place reste vide
 * pour que le bouton vert ne bouge jamais. [middle] : une touche entre les deux. [nextIcon] remplace la flèche.
 */
@Composable
internal fun PageButtons(
    prevDescription: String,
    nextDescription: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    showPrev: Boolean = true,
    nextIcon: ImageVector? = null,
    middle: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 14.dp, tablet = 20.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showPrev) {
            KlemoPillButton(
                color = KlemoBlue,
                onClick = onPrev,
                modifier = Modifier.weight(0.6f),
                height = adaptive(phone = 64.dp, tablet = 72.dp),
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                iconSize = adaptive(phone = 36.dp, tablet = 42.dp),
                contentDescription = prevDescription,
            )
        } else {
            Spacer(Modifier.weight(0.6f))
        }
        middle()
        KlemoPillButton(
            color = KlemoGreen,
            onClick = onNext,
            modifier = Modifier.weight(1.4f),
            height = adaptive(phone = 76.dp, tablet = 88.dp),
            icon = nextIcon ?: Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            iconSize = adaptive(phone = 48.dp, tablet = 56.dp),
            contentDescription = nextDescription,
        )
    }
}

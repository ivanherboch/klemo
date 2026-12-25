package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.LocalLeftHanded
import com.ivanherboch.klemo.ui.adaptive

/** Les pages juste après et juste avant celle de rang [index], en tournant en rond : un seul geste peut les montrer. */
internal fun <T> List<T>.neighbours(index: Int): List<T> = listOf(this[(index + 1) % size], this[(index + size - 1) % size])

/** Glissement du doigt à partir duquel la page se tourne. */
private val SWIPE_DISTANCE = 72.dp

/**
 * Page de l'imagier, de l'abécédaire ou d'une leçon : elle suit un peu le doigt, puis se tourne. C'est aussi en la glissant qu'on revient en arrière.
 * [key] : ce que montre la page.
 */
@Composable
internal fun Modifier.swipePages(key: Any, onPrev: () -> Unit, onNext: () -> Unit): Modifier {
    var dragX by remember(key) { mutableFloatStateOf(0f) }
    val prev by rememberUpdatedState(onPrev)
    val next by rememberUpdatedState(onNext)
    return graphicsLayer { translationX = dragX * 0.35f }
        .semantics {
            customActions = listOf(CustomAccessibilityAction("Page précédente") { prev(); true }, CustomAccessibilityAction("Page suivante") { next(); true })
        }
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
 * La grande flèche verte, toujours à la même place : c'est elle que l'enfant cherche, elle mène à la suite. [enabled] : faux tant que Léo nomme la page.
 * [showHand] : une main la montre à l'enfant qui touche toujours la même chose. [side] : une touche plus petite, à sa gauche. [icon] remplace la flèche.
 */
@Composable
internal fun NextButton(
    description: String,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showHand: Boolean = false,
    icon: ImageVector = Icons.AutoMirrored.Rounded.ArrowForward,
    side: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier.widthIn(max = 720.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 14.dp, tablet = 20.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        side?.invoke(this)
        Box(Modifier.weight(1f)) {
            KlemoPillButton(
                color = KlemoGreen,
                onClick = onNext,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                height = adaptive(phone = 76.dp, tablet = 88.dp),
                icon = icon,
                iconSize = adaptive(phone = 48.dp, tablet = 56.dp),
                contentDescription = description,
            )
            if (showHand) HandHint(Modifier.align(Alignment.BottomCenter).offset(x = if (LocalLeftHanded.current) (-30).dp else 30.dp, y = 18.dp), size = 60.dp)
        }
    }
}

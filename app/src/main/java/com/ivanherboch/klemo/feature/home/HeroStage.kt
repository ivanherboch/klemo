package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.ivanherboch.klemo.ui.HeroPlayButton
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LeoTrick
import com.ivanherboch.klemo.ui.PlayfulLeo
import com.ivanherboch.klemo.ui.forHand

/** La taille de Léo et de sa flèche verte dans la place disponible : côte à côte quand elle est plus large que haute, l'un sous l'autre sinon. */
internal class HeroLayout(private val width: Dp, private val height: Dp) {
    val sideBySide = width > height
    val button = if (sideBySide) min(min(height * 0.7f, width * 0.32f), 340.dp) else min(min(width * 0.6f, height * 0.36f), 340.dp)
    val leo = if (sideBySide) min(min(height * 0.9f, width * 0.36f), 440.dp) else min(min(width * 0.74f, height * 0.44f), 440.dp)
    val gap = button * 0.2f

    /** Le haut de Léo : la colline passe sous ses pieds, même quand il n'est pas à l'écran. */
    val leoTop = if (sideBySide) (height - leo) / 2 else (height - leo - gap - button) / 2

    /** Son bord gauche. À côté de la flèche, il lui laisse la place du côté de la main qui joue. */
    fun leoLeft(leftHanded: Boolean): Dp = if (sideBySide) (width - leo - gap - button) / 2 + (if (leftHanded) gap + button else 0.dp) else (width - leo) / 2
}

/** Léo le renardeau et la grande flèche verte, seule chose à toucher pour jouer. [showHand] : une main la montre quand l'enfant hésite. */
@Composable
internal fun HeroStage(
    speaking: State<Boolean>,
    showHand: Boolean,
    onLeoTrick: (LeoTrick) -> Unit,
    onQuickPlay: () -> Unit,
    modifier: Modifier = Modifier,
) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val layout = HeroLayout(maxWidth, maxHeight)
    val leo: @Composable () -> Unit = { PlayfulLeo(if (speaking.value) LeoMood.SPEAKING else LeoMood.IDLE, layout.leo, onTrick = onLeoTrick) }
    val play: @Composable () -> Unit = { HeroPlayButton(layout.button, onQuickPlay, showHand) }
    if (layout.sideBySide) {
        // Le pouf est posé dans l'herbe, un peu devant Léo : son bord descend plus bas que ses pattes. Aligné sur elles, il serait sur la crête de la colline.
        Row(horizontalArrangement = forHand(Arrangement.spacedBy(layout.gap)), verticalAlignment = Alignment.Bottom) {
            leo()
            Box(Modifier.offset(y = layout.button * 0.08f)) { play() }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(layout.gap)) {
            leo()
            play()
        }
    }
}

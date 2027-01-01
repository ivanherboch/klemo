package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.ivanherboch.klemo.ui.HeroPlayButton
import com.ivanherboch.klemo.ui.LEO_FEET
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LeoTrick
import com.ivanherboch.klemo.ui.LocalLeftHanded
import com.ivanherboch.klemo.ui.PlayfulLeo

/** En part de Léo : ses oreilles, sous le bord de son image ; puis, sur un écran large, où est le milieu du pouf, à côté de ses pieds et un peu plus bas dans la pente. */
private const val EARS = 0.06f
private const val BESIDE = 1.02f
private const val DOWNHILL = 0.08f

/** Le pouf est couché dans l'herbe : il est moins haut que large. */
private const val POUF_TALL = 0.8f

/**
 * La place de Léo et de sa flèche verte. Léo est assis sur la crête de la colline, et le pouf est posé dans la pente qui descend vers nous : à côté de lui et
 * plus bas quand l'écran est plus large que haut, devant lui sinon. Plus haut, il serait devant les arbres, sans rien sous lui.
 */
internal class HeroLayout(private val width: Dp, private val height: Dp) {
    val sideBySide = width > height
    val leo = if (sideBySide) min(min(height * 0.74f, width * 0.36f), 440.dp) else min(min(width * 0.74f, height * 0.44f), 440.dp)
    val button = if (sideBySide) leo * 0.95f else min(min(width * 0.64f, height * 0.36f), 380.dp)

    /** De ses pieds au milieu du pouf. */
    private val down = if (sideBySide) leo * DOWNHILL else button * (0.2f + POUF_TALL / 2)

    /** Le haut de Léo : la colline passe sous ses pieds, même quand il n'est pas à l'écran. Des oreilles au bas du pouf, tout est au milieu de la place. */
    val leoTop = (height - leo * (LEO_FEET + EARS) - down - button * (POUF_TALL / 2)) / 2
    val buttonTop = leoTop + leo * LEO_FEET + down - button / 2

    private val together = leo / 2 + leo * BESIDE + button / 2

    /** Son bord gauche. À côté de la flèche, il lui laisse la place du côté de la main qui joue. */
    fun leoLeft(leftHanded: Boolean): Dp = place(leo, if (sideBySide) (width - together) / 2 else (width - leo) / 2, leftHanded)

    fun buttonLeft(leftHanded: Boolean): Dp = place(button, if (sideBySide) (width + together) / 2 - button else (width - button) / 2, leftHanded)

    private fun place(wide: Dp, left: Dp, leftHanded: Boolean) = if (leftHanded) width - left - wide else left
}

/** Léo le renardeau et la grande flèche verte, seule chose à toucher pour jouer. [showHand] : une main la montre quand l'enfant hésite. */
@Composable
internal fun HeroStage(
    speaking: State<Boolean>,
    showHand: Boolean,
    onLeoTrick: (LeoTrick) -> Unit,
    onQuickPlay: () -> Unit,
    modifier: Modifier = Modifier,
) = BoxWithConstraints(modifier) {
    val layout = HeroLayout(maxWidth, maxHeight)
    val leftHanded = LocalLeftHanded.current
    Box(Modifier.offset(layout.leoLeft(leftHanded), layout.leoTop)) { PlayfulLeo(if (speaking.value) LeoMood.SPEAKING else LeoMood.IDLE, layout.leo, onTrick = onLeoTrick) }
    Box(Modifier.offset(layout.buttonLeft(leftHanded), layout.buttonTop)) { HeroPlayButton(layout.button, onQuickPlay, showHand) }
}

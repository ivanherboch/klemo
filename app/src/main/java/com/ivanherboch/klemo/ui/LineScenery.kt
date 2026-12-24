package com.ivanherboch.klemo.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import com.ivanherboch.klemo.content.Line

// Le paysage derrière les premiers tracés : la neige qui tombe, la pluie, la route, le soleil, la laine du mouton.
// Il reste doux : ce qui compte est le chemin à suivre, et l'encre de l'enfant.

private val Winter = Color(0xFF9FC0E6)
private val RainSky = Color(0xFFAFC4DA)
private val Meadow = Color(0xFFD9F0CC)
private val Asphalt = Color(0xFFC3CBDA)

/** À la hauteur des trois traits couchés de `LetterStrokes`. */
private val FLAT_ROADS = listOf(0.26f, 0.5f, 0.74f)

internal fun DrawScope.drawScenery(line: Line) = clipRect {
    inSquare {
        when (line) {
            Line.DOTS -> {
                fade(Winter, Color(0xFFC9DDF3))
                hill(Color.White, 0.75f, 0.86f, 1.5f)
                hill(Color(0xFFF7FBFF), 0.2f, 0.9f, 1.4f)
                for ((x, y) in listOf(0.08f to 0.16f, 0.93f to 0.2f, 0.06f to 0.55f, 0.95f to 0.62f, 0.48f to 0.06f)) circle(Color.White, x, y, 0.014f)
            }
            Line.UPRIGHT -> {
                fade(RainSky, Color(0xFFCBD9E8))
                cloud(0.28f, 0.1f, 1.5f, Color(0xFFF1F5FA))
                cloud(0.74f, 0.08f, 1.6f, Color(0xFFE3EAF3))
                hill(Meadow, 0.5f, 0.93f, 2f)
            }
            Line.FLAT -> {
                fade(Meadow.lit(0.2f), Meadow)
                // Une route sous chaque trait.
                for (y in FLAT_ROADS) {
                    rect(Asphalt, 0f, y - 0.095f, 1f, 0.19f, corner = 0f)
                    for (edge in listOf(y - 0.088f, y + 0.078f)) rect(Color.White, 0f, edge, 1f, 0.01f, corner = 0f, alpha = 0.9f)
                }
            }
            Line.CIRCLE -> {
                fade(Color(0xFFCDE9FB), Color(0xFFF1FAFF))
                cloud(0.14f, 0.9f, 0.7f)
                cloud(0.88f, 0.1f, 0.6f)
                circle(SunYellow, 0.5f, 0.5f, 0.48f, alpha = 0.18f)
                circle(Color(0xFFFFE9A8), 0.5f, 0.5f, 0.34f)
            }
            Line.LOOPS -> {
                fade(Color(0xFFDDF0FC), Color(0xFFF5FBFF))
                hill(Meadow, 0.5f, 0.84f, 2f)
                sheep()
            }
        }
    }
}

/** Le mouton dont l'enfant fait la laine : le corps et la tête en transparence, les boucles passent devant. */
private fun Square.sheep() {
    val skin = Color(0xFF8C93AD)
    for (x in listOf(0.3f, 0.42f, 0.6f, 0.7f)) line(skin, x to 0.68f, x to 0.87f, 0.04f)
    oval(Color.White, 0.49f, 0.51f, 0.78f, 0.5f)
    oval(skin, 0.8f, 0.34f, 0.1f, 0.06f)
    oval(skin.lit(0.3f), 0.88f, 0.38f, 0.17f, 0.23f)
    circle(Color.White, 0.87f, 0.27f, 0.045f)
    circle(Color(0xFF232A4D), 0.9f, 0.36f, 0.014f)
    curve(Color(0xFF232A4D), 0.9f to 0.44f, 0.925f to 0.455f, 0.945f to 0.43f, 0.01f)
}

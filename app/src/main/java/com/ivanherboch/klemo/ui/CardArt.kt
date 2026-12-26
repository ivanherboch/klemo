package com.ivanherboch.klemo.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.data.LetterStyle

// Les objets des cartes de l'accueil, modelés en 3D (scripts/dessins/cartes.py). Les lettres sont écrites par-dessus, dans l'écriture de l'enfant.

/** Trois cubes de bois : un grand A, puis b et c plus petits, empilés de travers comme dans une chambre d'enfant. */
@Composable
internal fun CubesArt(style: LetterStyle, modifier: Modifier = Modifier) {
    @Composable
    fun Cube(@DrawableRes res: Int, letter: String, side: Dp, x: Dp, y: Dp, turn: Float, ink: Color) = Box(Modifier.offset(x, y).rotate(turn).size(side)) {
        Render(res, Modifier.fillMaxSize())
        // La face de devant, sous le dessus du cube.
        val margin = side * if (style == LetterStyle.CURSIVE) 0.17f else 0.23f
        FittedLetter(letter, style, Modifier.padding(start = margin, end = margin, top = margin + side * 0.09f, bottom = margin - side * 0.09f).fillMaxSize(), color = ink)
    }

    FitEither(modifier) { wide ->
        Box(if (wide) Modifier.size(width = 190.dp, height = 108.dp) else Modifier.size(width = 134.dp, height = 146.dp)) {
            Cube(R.drawable.carte_cube_corail, "c", 62.dp, x = if (wide) 128.dp else 12.dp, y = if (wide) 2.dp else 84.dp, turn = -6f, ink = Color.White)
            Cube(R.drawable.carte_cube_bleu, "b", 68.dp, x = if (wide) 86.dp else 66.dp, y = if (wide) 40.dp else 62.dp, turn = 8f, ink = Color.White)
            Cube(R.drawable.carte_cube_blanc, "a", 96.dp, x = 0.dp, y = 0.dp, turn = -5f, ink = LocalKlemo.current.text)
        }
    }
}

/** La consonne et la voyelle de l'étape, deux morceaux qui s'emboîtent. */
@Composable
internal fun PuzzleArt(left: String, right: String, style: LetterStyle, modifier: Modifier = Modifier) = FitInside(modifier) {
    Box(Modifier.size(width = 160.dp, height = 88.dp)) {
        Render(R.drawable.carte_syllabe, Modifier.fillMaxSize())
        val rise = if (style == LetterStyle.CURSIVE) 6.dp else 17.dp
        FittedLetter(left, style, Modifier.padding(start = 12.dp, end = 90.dp, top = rise + 2.dp, bottom = rise - 2.dp).fillMaxSize(), color = LocalKlemo.current.text)
        FittedLetter(right, style, Modifier.padding(start = 100.dp, end = 12.dp, top = rise + 2.dp, bottom = rise - 2.dp).fillMaxSize(), color = Color.White)
    }
}

/** L'ardoise magique : son cadre de bois, la lettre [sign] à la craie, et le crayon posé dans le coin. */
@Composable
internal fun SlateArt(sign: String, modifier: Modifier = Modifier) = FitInside(modifier) {
    Box(Modifier.size(width = 168.dp, height = 120.dp)) {
        Render(R.drawable.carte_ardoise, Modifier.fillMaxSize())
        ChalkArt(sign, Modifier.offset(x = 28.dp, y = 23.dp).size(width = 98.dp, height = 70.dp))
    }
}

/** Une oreille, et le son qui y entre. */
@Composable
internal fun EarArt(modifier: Modifier = Modifier) = Render(R.drawable.carte_oreille, modifier)

/** Le tambour sur lequel on frappe les syllabes, et ses deux baguettes. */
@Composable
internal fun DrumArt(modifier: Modifier = Modifier) = Render(R.drawable.carte_tambour, modifier)

/** « 1 2 3 » en gros chiffres, et trois formes au-dessous ; à côté seulement si la place est toute en longueur. */
@Composable
internal fun NumbersArt(modifier: Modifier = Modifier) = BoxWithConstraints(modifier) {
    val inLine = maxWidth > maxHeight * 2f
    FitInside {
        if (inLine) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Digits()
                Render(R.drawable.carte_triangle, Modifier.size(44.dp))
                Render(R.drawable.carte_rond, Modifier.size(42.dp))
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Digits()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Render(R.drawable.carte_carre, Modifier.size(38.dp))
                    Render(R.drawable.carte_triangle, Modifier.size(42.dp))
                    Render(R.drawable.carte_rond, Modifier.size(38.dp))
                }
            }
        }
    }
}

@Composable
private fun Digits() = Render(R.drawable.carte_chiffres, Modifier.size(width = 132.dp, height = 70.dp))

/** La boîte à jouets, d'où dépassent un ourson, un ballon et un cube. */
@Composable
internal fun ToyBoxArt(modifier: Modifier = Modifier) = Render(R.drawable.carte_coffre, modifier)

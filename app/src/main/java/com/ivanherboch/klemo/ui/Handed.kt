package com.ivanherboch.klemo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/** Vrai si l'enfant qui joue se sert de sa main gauche. */
val LocalLeftHanded = staticCompositionLocalOf { false }

/**
 * Range une ligne pour la main de l'enfant : ce qu'on regarde d'abord, puis ce qu'on touche, qui finit à droite pour un droitier et à gauche
 * pour un gaucher. Le bras ne passe ainsi jamais devant ce qu'il faut regarder.
 *
 * Jamais pour ce qui se lit : lettres, mots, nombres et pages vont de gauche à droite pour tout le monde, et le modèle d'écriture ne
 * passe jamais à droite : il inciterait un gaucher à commencer par là (Éduscol, « Les enfants gauchers », 2015).
 */
@Composable
@ReadOnlyComposable
fun forHand(arrangement: Arrangement.Horizontal): Arrangement.Horizontal = if (LocalLeftHanded.current) Mirrored(arrangement) else arrangement

private data class Mirrored(private val base: Arrangement.Horizontal) : Arrangement.Horizontal {
    override val spacing: Dp get() = base.spacing

    override fun Density.arrange(totalSize: Int, sizes: IntArray, layoutDirection: LayoutDirection, outPositions: IntArray) =
        with(base) { arrange(totalSize, sizes, if (layoutDirection == LayoutDirection.Ltr) LayoutDirection.Rtl else LayoutDirection.Ltr, outPositions) }
}

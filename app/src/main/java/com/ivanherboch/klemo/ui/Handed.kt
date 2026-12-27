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
 * Jamais pour ce qui se lit : lettres, mots, nombres et pages vont de gauche à droite pour tout le monde. L'écriture non plus : elle part de la gauche, et ce qui se
 * recopie reste de ce côté-là (Éduscol, « Les enfants gauchers », 2015) ; seul le petit rappel de la lettre passe en haut à droite, où sa main ne le cache pas.
 * Jamais non plus pour la flèche du retour : elle est en haut à gauche dans toutes les applications.
 */
@Composable
@ReadOnlyComposable
fun forHand(arrangement: Arrangement.Horizontal): Arrangement.Horizontal = if (LocalLeftHanded.current) Mirrored(arrangement) else arrangement

private data class Mirrored(private val base: Arrangement.Horizontal) : Arrangement.Horizontal {
    override val spacing: Dp get() = base.spacing

    override fun Density.arrange(totalSize: Int, sizes: IntArray, layoutDirection: LayoutDirection, outPositions: IntArray) =
        with(base) { arrange(totalSize, sizes, if (layoutDirection == LayoutDirection.Ltr) LayoutDirection.Rtl else LayoutDirection.Ltr, outPositions) }
}

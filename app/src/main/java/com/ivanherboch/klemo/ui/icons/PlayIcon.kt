package com.ivanherboch.klemo.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** « Jouer » : la flèche potelée du grand bouton vert, la même partout où l'enfant peut jouer. */
val Icons.Rounded.Play: ImageVector by lazy {
    ImageVector.Builder("Play", 24.dp, 24.dp, 24f, 24f).apply {
        val ink = SolidColor(Color.Black)
        // Un trait épais aux angles ronds autour du triangle : aucune pointe.
        path(fill = ink, stroke = ink, strokeLineWidth = 5f, strokeLineJoin = StrokeJoin.Round) {
            moveTo(9.2f, 7.6f)
            lineTo(16.6f, 12f)
            lineTo(9.2f, 16.4f)
            close()
        }
    }.build()
}

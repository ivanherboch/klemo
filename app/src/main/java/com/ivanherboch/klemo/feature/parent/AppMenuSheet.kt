package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoSheet
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.card

/**
 * Menu des parents, ouvert par un appui long sur le cadenas de la barre haute :
 * - Alerte si aucune voix française n'est installée : sans elle, l'enfant n'entend aucune consigne.
 * - Recherche, téléchargement et installation directe de la dernière version depuis GitHub Releases.
 * - Accès protégé à l'Espace parents (question parentale).
 */
@Composable
fun AppMenuSheet(state: ParentAreaState, updates: UpdateActions, onOpenParentArea: () -> Unit, onClose: () -> Unit) {
    KlemoSheet(title = "Menu", onClose = onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.offlineFrenchAvailable == false) {
                MenuCard("Voix française absente") {
                    Text(
                        "Votre enfant n'entend pas les consignes. Ouvrez l'Espace parents, rubrique « Voix et séance », pour installer une voix française hors-ligne.",
                        color = LocalKlemo.current.redText,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            MenuCard("Mise à jour depuis GitHub") { GitHubUpdateBlock(state, updates) }
            MenuCard("Espace parents") {
                Caption("Profils, progression, style des lettres, voix, banc d'écoute et sauvegarde.")
                KlemoPillButton(
                    label = "Ouvrir l'Espace parents",
                    colors = KlemoBlue,
                    onClick = onOpenParentArea,
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp,
                    icon = Icons.Rounded.Lock,
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun MenuCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalKlemo.current
    Column(
        Modifier
            .fillMaxWidth()
            .card(c.surfaceSubtle, c.outline, borderWidth = 2.dp, elevation = 2.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, color = c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        content()
    }
}

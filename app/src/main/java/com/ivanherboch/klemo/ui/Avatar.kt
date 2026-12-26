package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.PROFILE_PICTURE
import com.ivanherboch.klemo.content.PROFILE_PICTURES
import com.ivanherboch.klemo.content.ProfilePicture

/** Image de profil d'un enfant, en médaillon ; rien si elle n'existe pas. */
@Composable
fun Avatar(avatarId: String, size: Dp, modifier: Modifier = Modifier) {
    PROFILE_PICTURE[avatarId]?.let { Portrait(it, modifier.size(size)) }
}

/** Un personnage sur son fond de couleur. */
@Composable
private fun Portrait(who: ProfilePicture, modifier: Modifier) =
    Image(rememberPhoto(who.picture), contentDescription = null, modifier = modifier.clip(CircleShape).background(Color(who.paper)))

/** Une image par personnage, toutes visibles d'un coup. */
private const val PER_ROW = 5

/** Choix de l'image de profil d'un enfant. */
@Composable
fun AvatarPicker(selectedId: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) = BoxWithConstraints(modifier.fillMaxWidth()) {
    val gap = 8.dp
    val columns = if (maxWidth >= 520.dp) 2 * PER_ROW else PER_ROW
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        for (row in PROFILE_PICTURES.chunked(columns)) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (who in row) {
                    val isSelected = who.id == selectedId
                    Portrait(
                        who,
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            // L'anneau entoure le médaillon sans le recouvrir.
                            .border(3.dp, if (isSelected) LocalKlemo.current.select else Color.Transparent, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.RadioButton) { onSelect(who.id) }
                            .semantics {
                                selected = isSelected
                                contentDescription = who.label
                            },
                    )
                }
            }
        }
    }
}

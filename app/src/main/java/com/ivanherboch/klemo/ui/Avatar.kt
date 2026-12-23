package com.ivanherboch.klemo.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.AVATAR_IDS
import com.ivanherboch.klemo.content.AVATAR_RES

/** Compagnon d'un enfant, en médaillon ; rien si l'image n'existe pas. */
@Composable
fun Avatar(avatarId: String, size: Dp, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val picture = AVATAR_RES[avatarId] ?: return
    Image(
        painterResource(picture),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.5.dp, LocalKlemo.current.outline, CircleShape),
    )
}

/** Choix du compagnon d'un enfant. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvatarPicker(selectedId: String, onSelect: (String) -> Unit, size: Dp) {
    val c = LocalKlemo.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (id in AVATAR_IDS) {
            val picture = AVATAR_RES[id] ?: continue
            val isSelected = id == selectedId
            Box(
                Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(if (isSelected) 4.dp else 2.dp, if (isSelected) c.select else c.outline, CircleShape)
                    .clickable(role = Role.RadioButton) { onSelect(id) }
                    .semantics {
                        selected = isSelected
                        contentDescription = id.removePrefix("avatar_").replaceFirstChar { it.uppercase() }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(picture), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

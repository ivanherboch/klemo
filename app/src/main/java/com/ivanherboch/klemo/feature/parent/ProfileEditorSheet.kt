package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.PROFILE_PICTURES
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.ui.AvatarPicker
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoSheet
import com.ivanherboch.klemo.ui.KlemoTextField
import com.ivanherboch.klemo.ui.SectionTitle
import kotlinx.coroutines.flow.first

/** Création ([profile] nul) ou modification d'un profil enfant : prénom, classe, main et compagnon. */
@Composable
internal fun ProfileEditorSheet(
    profile: ChildProfile?,
    currentLevel: SchoolLevel?,
    onSave: (name: String, avatarId: String, level: SchoolLevel, leftHanded: Boolean) -> Unit,
    onClose: () -> Unit,
) {
    var name by remember(profile) { mutableStateOf(profile?.name.orEmpty()) }
    var avatarId by remember(profile) { mutableStateOf(profile?.avatarId ?: PROFILE_PICTURES.first().id) }
    var level by remember(profile) { mutableStateOf(currentLevel) }
    var leftHanded by remember(profile) { mutableStateOf(profile?.leftHanded ?: false) }
    KlemoSheet(title = if (profile == null) "Nouveau profil" else "Modifier le profil", onClose = onClose) {
        KlemoTextField(
            value = name,
            onValueChange = { name = it.take(MAX_NAME_LENGTH) },
            label = "Prénom de l'enfant",
            modifier = Modifier.fillMaxWidth(),
        )
        SectionTitle("Sa classe")
        SchoolLevelChoice(level, onSelect = { level = it })
        SectionTitle("Sa main pour dessiner")
        HandChoice(leftHanded, onSelect = { leftHanded = it })
        SectionTitle("Son image de profil")
        AvatarPicker(avatarId, onSelect = { avatarId = it })
        Spacer(Modifier.height(14.dp))
        KlemoPillButton(
            label = "Enregistrer",
            color = KlemoBlue,
            onClick = { level?.let { onSave(name, avatarId, it, leftHanded) } },
            enabled = name.isNotBlank() && level != null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

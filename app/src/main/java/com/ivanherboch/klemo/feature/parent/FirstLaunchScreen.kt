package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.AVATAR_IDS
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.ui.AvatarPicker
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoTextField
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.MissingVoiceCard
import com.ivanherboch.klemo.ui.card
import kotlinx.coroutines.flow.first

/** Longueur maximale d'un prénom : il doit tenir dans la barre haute de l'enfant. */
internal const val MAX_NAME_LENGTH = 20

/**
 * Premier lancement (parent) : vérifie la voix française hors-ligne et crée le premier profil enfant.
 */
@Composable
fun FirstLaunchScreen(
    offlineFrenchAvailable: Boolean?,
    onInstallVoice: () -> Unit,
    onRefreshVoice: () -> Unit,
    onCreateProfile: (name: String, avatarId: String, level: SchoolLevel) -> Unit,
) {
    val c = LocalKlemo.current
    var name by remember { mutableStateOf("") }
    var avatarId by remember { mutableStateOf(AVATAR_IDS.first()) }
    var level by remember { mutableStateOf(SchoolLevel.MOYENNE) }

    Box(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .card(c.surface)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LeoMascot(mood = LeoMood.CELEBRATING, size = 118.dp)
            Text(
                "Bienvenue dans Klémo",
                color = c.text,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                "Tout reste sur cet appareil : aucune publicité, aucun compte, aucun suivi. Créez le premier profil enfant pour commencer.",
                color = c.muted,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            if (offlineFrenchAvailable == false) {
                MissingVoiceCard(
                    title = "Voix française hors-ligne absente",
                    text = "Les sons en clips fonctionneront déjà, mais les mots et consignes demandent une voix française locale.",
                    installLabel = "Installer",
                    onInstall = onInstallVoice,
                    onRefresh = onRefreshVoice,
                )
            }
            KlemoTextField(
                value = name,
                onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                label = "Prénom de l'enfant",
                modifier = Modifier.fillMaxWidth(),
            )
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Sa classe", color = c.muted, style = MaterialTheme.typography.labelLarge)
                SchoolLevelChoice(level, onSelect = { level = it })
            }
            Text(
                "Choisissez un compagnon",
                color = c.muted,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            AvatarPicker(avatarId, onSelect = { avatarId = it }, size = 62.dp)
            KlemoPillButton(
                label = "Commencer",
                color = if (name.isNotBlank()) KlemoGreen else KlemoBlue,
                onClick = { onCreateProfile(name, avatarId, level) },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                height = 60.dp,
                icon = Icons.Rounded.PlayArrow,
            )
        }
    }
}

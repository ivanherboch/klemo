package com.ivanherboch.klemo.feature.parent

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.AVATAR_IDS
import com.ivanherboch.klemo.content.AVATAR_RES
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.KlemoTextField
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.Download
import com.ivanherboch.klemo.voice.AndroidVoice

/**
 * Premier lancement (parent) : vérifie la voix française hors-ligne et crée le premier profil enfant.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstLaunchScreen(
    offlineFrenchAvailable: Boolean?,
    onInstallVoice: () -> Unit,
    onRefreshVoice: () -> Unit,
    onCreateProfile: (name: String, avatarId: String) -> Unit,
) {
    val c = LocalKlemo.current
    var name by remember { mutableStateOf("") }
    var avatarId by remember { mutableStateOf(AVATAR_IDS.first()) }
    val shape = RoundedCornerShape(KlemoRadius.Card)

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
                .shadow(6.dp, shape)
                .clip(shape)
                .background(c.surface)
                .border(4.dp, c.outline, shape)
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
                val warnShape = RoundedCornerShape(KlemoRadius.L)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(warnShape)
                        .background(c.goldRole.fill.copy(alpha = 0.16f))
                        .border(2.dp, c.goldRole.text, warnShape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = c.goldText)
                        Text(
                            "Voix française hors-ligne absente",
                            color = c.goldText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        "Les sons en clips fonctionneront déjà, mais les mots et consignes demandent une voix française locale.",
                        color = c.text,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    EqualRow {
                        KlemoButton("Installer", onInstallVoice, Modifier.weight(1f), accent = c.blue, filled = true, icon = Icons.Rounded.Download)
                        KlemoButton("Revérifier", onRefreshVoice, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Refresh)
                    }
                }
            }

            KlemoTextField(
                value = name,
                onValueChange = { name = it.take(20) },
                label = "Prénom de l'enfant",
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                "Choisissez un compagnon",
                color = c.muted,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (id in AVATAR_IDS) {
                    val res = AVATAR_RES[id] ?: continue
                    val isSelected = id == avatarId
                    Box(
                        Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(if (isSelected) 4.dp else 2.dp, if (isSelected) c.select else c.outline, CircleShape)
                            .clickable(role = Role.RadioButton) { avatarId = id }
                            .semantics {
                                selected = isSelected
                                contentDescription = id.removePrefix("avatar_").replaceFirstChar { it.uppercase() }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painterResource(res),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            KlemoPillButton(
                label = "Commencer",
                colors = if (name.isNotBlank()) KlemoGreen else KlemoBlue,
                onClick = { onCreateProfile(name, avatarId) },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                height = 60.dp,
                icon = Icons.Rounded.PlayArrow,
            )
        }
    }
}

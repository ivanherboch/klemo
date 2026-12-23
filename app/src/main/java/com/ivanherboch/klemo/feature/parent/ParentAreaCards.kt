package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.Avatar
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.InfoPill
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import com.ivanherboch.klemo.ui.SpeechRateChips
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.icons.DeleteOutline
import com.ivanherboch.klemo.ui.icons.Download
import com.ivanherboch.klemo.ui.icons.Hearing
import com.ivanherboch.klemo.ui.icons.Upload
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey

private val SESSION_MINUTES = listOf(5, 7, 10)

/** Rubrique de l'Espace parents. */
@Composable
internal fun ParentCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalKlemo.current
    Column(
        Modifier
            .fillMaxWidth()
            .card(c.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            title,
            color = c.text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
internal fun ProfilesCard(state: ParentAreaState, actions: ParentAreaActions) {
    ParentCard("Profils enfants") {
        state.profiles.forEach { profile ->
            ProfileRow(
                profile = profile,
                active = profile.id == state.activeProfile?.id,
                onSelect = { actions.onSelectProfile(profile.id) },
                onEdit = { actions.onEditProfile(profile) },
                // Il reste toujours au moins un profil.
                onDelete = if (state.profiles.size > 1) ({ actions.onDeleteProfile(profile) }) else null,
            )
        }
        KlemoButton(
            "Ajouter un profil",
            actions.onAddProfile,
            Modifier.fillMaxWidth(),
            accent = LocalKlemo.current.blue,
            variant = ButtonVariant.OUTLINED,
            icon = Icons.Rounded.Add,
        )
    }
}

@Composable
private fun ProfileRow(profile: ChildProfile, active: Boolean, onSelect: () -> Unit, onEdit: () -> Unit, onDelete: (() -> Unit)?) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.L)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) c.blueRole.fill.copy(alpha = 0.12f) else c.surfaceSubtle)
            .then(if (active) Modifier.border(2.5.dp, c.blue, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onSelect)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Avatar(profile.avatarId, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(profile.name, color = c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Caption(if (active) "Profil actif · étape ${profile.unlockedUpToStep}" else "Étape ${profile.unlockedUpToStep}")
        }
        KlemoIconButton(Icons.Rounded.Edit, "Renommer ${profile.name}", onEdit)
        if (onDelete != null) KlemoIconButton(Icons.Rounded.DeleteOutline, "Supprimer ${profile.name}", onDelete, accent = c.red)
    }
}

/** Progression en mots simples et déblocage manuel des étapes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProgressCard(state: ParentAreaState, onSetUnlockedStep: (Int) -> Unit) {
    val c = LocalKlemo.current
    val unlockedStep = state.activeProfile?.unlockedUpToStep ?: 1
    ParentCard("Progression de ${state.activeProfile?.name ?: "l'enfant"}") {
        Caption("Aucun score ni classement : les clés gagnées restent toujours sur le trousseau.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            InfoPill("Clés gagnées : ${state.masteredSoundsCount}", icon = Icons.Rounded.VpnKey, accent = c.gold)
            InfoPill("Sons à revoir : ${state.soundsToReviewCount}", icon = Icons.Rounded.Hearing, accent = c.blue)
            InfoPill("Mots écoutés : ${state.wordsReadCount}", accent = c.green)
        }
        SectionTitle("Étapes débloquées manuellement")
        Caption("Étapes 1 et 2 : maternelle. Étapes 3 à 6 : CP, rien ne presse.")
        ChipRow(
            options = 1..Progression.LAST_STEP,
            isSelected = { it == unlockedStep },
            label = { "Étape $it" },
            onSelect = onSetUnlockedStep,
        )
    }
}

@Composable
internal fun LetterStyleCard(style: LetterStyle, onSelect: (LetterStyle) -> Unit) {
    ParentCard("Style des lettres") {
        Caption("Comme en classe : majuscules d'abord, script dès la moyenne section, cursive en grande section. On trace toujours en majuscules.")
        ChipRow(LetterStyle.entries, isSelected = { it == style }, label = { it.label }, onSelect = onSelect)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(KlemoRadius.L))
                .background(LocalKlemo.current.surfaceSubtle)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            SyllableWordDisplay(
                word = WordCatalog.byId.getValue("table"),
                style = style,
                fontSize = 40.sp,
                showArcs = true,
                showArticle = true,
            )
        }
    }
}

@Composable
internal fun VoiceAndSessionCard(state: ParentAreaState, actions: ParentAreaActions) {
    val c = LocalKlemo.current
    ParentCard("Voix et séance") {
        Caption(
            when (state.offlineFrenchAvailable) {
                true -> "Voix française hors-ligne : ${state.voiceName ?: "disponible"}"
                false -> "Aucune voix française hors-ligne installée."
                null -> "Vérification de la voix française…"
            },
            color = c.text,
        )
        if (state.offlineFrenchAvailable == false) {
            EqualRow {
                KlemoButton("Installer une voix", actions.onInstallVoice, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.PRIMARY, icon = Icons.Rounded.Download)
                KlemoButton("Revérifier", actions.onRefreshVoice, Modifier.weight(1f), variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Refresh)
            }
        }
        SectionTitle("Vitesse de lecture")
        SpeechRateChips(state.settings.speechRate, actions.onSetSpeechRate)
        EqualRow {
            KlemoButton("Tester la voix", actions.onTestVoice, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.PRIMARY, icon = Icons.AutoMirrored.Rounded.VolumeUp)
            KlemoButton("Banc d'écoute", actions.onOpenVoiceLab, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Hearing)
        }
        SectionTitle("Durée conseillée d'une séance")
        ChipRow(
            options = SESSION_MINUTES,
            isSelected = { it == state.settings.sessionMinutes },
            label = { "$it min" },
            onSelect = actions.onSetSessionMinutes,
        )
        ToggleRow("Effets sonores", state.settings.soundEffectsEnabled, actions.onSetSoundEffects)
        ToggleRow("Vibrations", state.settings.hapticsEnabled, actions.onSetHaptics)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = LocalKlemo.current.text, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Jouer sans sortir de l'application. */
@Composable
internal fun PlayAloneCard() {
    ParentCard("Laisser votre enfant jouer seul") {
        Text(
            "Avec l'épinglage d'application d'Android, votre enfant reste dans Klémo : activez-le dans les réglages de sécurité " +
                "de votre appareil, puis, dans les applications récentes, touchez l'icône de Klémo et choisissez « Épingler ».",
            color = LocalKlemo.current.text,
            style = MaterialTheme.typography.bodyMedium,
        )
        Caption("Pour revenir ici, gardez le doigt deux secondes sur le cadenas de l'accueil.")
    }
}

@Composable
internal fun BackupCard(message: String?, onExport: () -> Unit, onImport: () -> Unit) {
    val c = LocalKlemo.current
    ParentCard("Sauvegarde hors-ligne") {
        Caption("Exportez ou restaurez les profils et la progression dans un fichier JSON local.")
        EqualRow {
            KlemoButton("Exporter", onExport, Modifier.weight(1f), accent = c.green, variant = ButtonVariant.PRIMARY, icon = Icons.Rounded.Download)
            KlemoButton("Importer", onImport, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Upload)
        }
        if (message != null) Caption(message, color = c.blueText)
    }
}

@Composable
internal fun AboutCard() {
    ParentCard("À propos et licences") {
        Text(
            "Klémo v${BuildConfig.VERSION_NAME} — © Ivan Herboch, 2026.",
            color = LocalKlemo.current.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Caption("Confidentialité : aucune publicité, aucun compte, aucun suivi, aucun microphone. Toutes les données restent sur cet appareil.")
        Caption(
            "Licences :\n" +
                "• Outfit & Playwrite France Traditionnelle (SIL OFL 1.1)\n" +
                "• Imagier photographique Montessori (151 mots, 10 pièces, 6 avatars) & mascotte Léo : visuels originaux Klémo\n" +
                "• Voix provisoires : Piper SIWIS (CC BY 4.0)\n" +
                "• Icônes Material (Apache 2.0)",
        )
    }
}

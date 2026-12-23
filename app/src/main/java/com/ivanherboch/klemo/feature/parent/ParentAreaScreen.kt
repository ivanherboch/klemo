package com.ivanherboch.klemo.feature.parent

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.ivanherboch.klemo.data.ApkInstaller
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.content.AVATAR_IDS
import com.ivanherboch.klemo.content.AVATAR_RES
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.BackupFormatException
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.ConfirmDialog
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.InfoPill
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoChip
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.KlemoSheet
import com.ivanherboch.klemo.ui.KlemoTextField
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.icons.DeleteOutline
import com.ivanherboch.klemo.ui.icons.Download
import com.ivanherboch.klemo.ui.icons.Hearing
import com.ivanherboch.klemo.ui.icons.SystemUpdate
import com.ivanherboch.klemo.ui.icons.Upload
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey
import com.ivanherboch.klemo.voice.AndroidVoice
import com.ivanherboch.klemo.voice.Voice
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Espace parents (vouvoiement, calme, accessible) : profils, progression en mots simples,
 * déblocage manuel des étapes, réglages d'écriture et de voix, sauvegarde hors-ligne,
 * mise à jour manuelle et licences.
 */
@Composable
fun ParentAreaScreen(
    state: ParentAreaState,
    backup: UserBackup,
    onBack: () -> Unit,
    onOpenVoiceLab: () -> Unit,
    onSelectProfile: (Long) -> Unit,
    onAddProfile: (String, String) -> Unit,
    onRenameProfile: (Long, String, String) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onSetUnlockedStep: (Int) -> Unit,
    onSetLetterStyle: (LetterStyle) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onSetSessionMinutes: (Int) -> Unit,
    onSetSoundEffects: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    onRefreshVoice: () -> Unit,
    onBackupMessage: (String?) -> Unit,
    onCheckUpdates: () -> Unit,
    onInstallOrDownloadUpdate: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showProfileDialog by remember { mutableStateOf<ProfileEditorMode?>(null) }
    var deleteCandidate by remember { mutableStateOf<ChildProfile?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = backup.exportJson(BuildConfig.VERSION_NAME)
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                onBackupMessage("Sauvegarde enregistrée.")
            }.onFailure {
                onBackupMessage("Impossible d'enregistrer la sauvegarde.")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                    ?: throw BackupFormatException("Impossible de lire ce fichier.")
                val restored = backup.importJson(text)
                onBackupMessage("Sauvegarde restaurée (${restored.summary()}).")
            } catch (e: BackupFormatException) {
                onBackupMessage(e.message ?: "Sauvegarde refusée.")
            } catch (_: Exception) {
                onBackupMessage("Impossible d'importer ce fichier.")
            }
        }
    }

    ParentAreaContent(
        state = state,
        onBack = onBack,
        onOpenVoiceLab = onOpenVoiceLab,
        onSelectProfile = onSelectProfile,
        onOpenAddProfile = { showProfileDialog = ProfileEditorMode.Add },
        onOpenEditProfile = { p -> showProfileDialog = ProfileEditorMode.Edit(p) },
        onAskDeleteProfile = { p -> deleteCandidate = p },
        onSetUnlockedStep = onSetUnlockedStep,
        onSetLetterStyle = onSetLetterStyle,
        onSetSpeechRate = onSetSpeechRate,
        onSetSessionMinutes = onSetSessionMinutes,
        onSetSoundEffects = onSetSoundEffects,
        onSetHaptics = onSetHaptics,
        onTestVoice = onTestVoice,
        onInstallVoice = {
            if (!AndroidVoice.openInstallFrenchVoice(context)) {
                Toast.makeText(context, "Impossible d'ouvrir les paramètres de synthèse vocale.", Toast.LENGTH_SHORT).show()
            }
        },
        onRefreshVoice = onRefreshVoice,
        onExportBackup = { exportLauncher.launch("klemo-sauvegarde.json") },
        onImportBackup = { importLauncher.launch(arrayOf("application/json", "*/*")) },
        onCheckUpdates = onCheckUpdates,
        onInstallOrDownloadUpdate = onInstallOrDownloadUpdate,
        onOpenGitHubReleases = { url -> ApkInstaller.openUrlInBrowser(context, url) },
    )

    showProfileDialog?.let { mode ->
        ProfileEditorSheet(
            mode = mode,
            onSave = { name, avatar ->
                when (mode) {
                    ProfileEditorMode.Add -> onAddProfile(name, avatar)
                    is ProfileEditorMode.Edit -> onRenameProfile(mode.profile.id, name, avatar)
                }
                showProfileDialog = null
            },
            onClose = { showProfileDialog = null },
        )
    }

    deleteCandidate?.let { prof ->
        ConfirmDialog(
            title = "Supprimer le profil de ${prof.name} ?",
            text = "Sa progression sur cet appareil sera effacée définitivement.",
            confirmLabel = "Supprimer",
            onConfirm = {
                deleteCandidate = null
                onDeleteProfile(prof.id)
            },
            onDismiss = { deleteCandidate = null },
        )
    }
}

private sealed interface ProfileEditorMode {
    data object Add : ProfileEditorMode
    data class Edit(val profile: ChildProfile) : ProfileEditorMode
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentAreaContent(
    state: ParentAreaState,
    onBack: () -> Unit,
    onOpenVoiceLab: () -> Unit,
    onSelectProfile: (Long) -> Unit,
    onOpenAddProfile: () -> Unit,
    onOpenEditProfile: (ChildProfile) -> Unit,
    onAskDeleteProfile: (ChildProfile) -> Unit,
    onSetUnlockedStep: (Int) -> Unit,
    onSetLetterStyle: (LetterStyle) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onSetSessionMinutes: (Int) -> Unit,
    onSetSoundEffects: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    onInstallVoice: () -> Unit,
    onRefreshVoice: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onCheckUpdates: () -> Unit,
    onInstallOrDownloadUpdate: () -> Unit,
    onOpenGitHubReleases: (String) -> Unit = {},
) {
    val c = LocalKlemo.current
    Box(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        // En-tête
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KlemoIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Retour", onBack, accent = c.blue)
            Column(Modifier.weight(1f)) {
                Text(
                    "Espace parents",
                    color = c.text,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Text("Klémo v${BuildConfig.VERSION_NAME}", color = c.muted, style = MaterialTheme.typography.bodySmall)
            }
        }

        // Profils enfants
        ParentCard("Profils enfants") {
            state.profiles.forEach { p ->
                val isCurrent = p.id == state.activeProfile?.id
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(KlemoRadius.L))
                        .background(if (isCurrent) c.blueRole.fill.copy(alpha = 0.12f) else c.surfaceSubtle)
                        .border(if (isCurrent) 2.dp else 1.dp, if (isCurrent) c.blue else c.outline, RoundedCornerShape(KlemoRadius.L))
                        .clickable(role = Role.Button) { onSelectProfile(p.id) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AVATAR_RES[p.avatarId]?.let { res ->
                        Image(
                            painterResource(res),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.5.dp, c.outline, CircleShape),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(p.name, color = c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (isCurrent) "Profil actif · étape ${p.unlockedUpToStep}" else "Étape ${p.unlockedUpToStep}",
                            color = c.muted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    KlemoIconButton(Icons.Rounded.Edit, "Renommer ${p.name}", { onOpenEditProfile(p) })
                    if (state.profiles.size > 1) {
                        KlemoIconButton(Icons.Rounded.DeleteOutline, "Supprimer ${p.name}", { onAskDeleteProfile(p) }, accent = c.red)
                    }
                }
            }
            KlemoButton("Ajouter un profil", onOpenAddProfile, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Add)
        }

        // Progression en mots simples
        ParentCard("Progression de ${state.activeProfile?.name ?: "l'enfant"}") {
            Text(
                "Aucun score ni classement : les clés gagnées restent toujours sur le trousseau.",
                color = c.muted,
                style = MaterialTheme.typography.bodySmall,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoPill("Clés gagnées : ${state.masteredSoundsCount}", icon = Icons.Rounded.VpnKey, accent = c.gold)
                InfoPill("Sons à revoir : ${state.soundsToReviewCount}", icon = Icons.Rounded.Hearing, accent = c.blue)
                InfoPill("Mots écoutés : ${state.wordsReadCount}", accent = c.green)
            }
            SectionTitle("Étapes débloquées manuellement")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (step in 1..6) {
                    KlemoChip(
                        label = "Étape $step",
                        selected = (state.activeProfile?.unlockedUpToStep ?: 1) == step,
                        onClick = { onSetUnlockedStep(step) },
                        accent = c.blue,
                    )
                }
            }
        }

        // Écriture
        ParentCard("Style des lettres") {
            Text(
                "Conseillé pour débuter : les majuscules (lettres bâton), puis le script et enfin la cursive.",
                color = c.muted,
                style = MaterialTheme.typography.bodySmall,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (st in LetterStyle.entries) {
                    KlemoChip(
                        label = st.label,
                        selected = state.settings.letterStyle == st,
                        onClick = { onSetLetterStyle(st) },
                        accent = c.blue,
                    )
                }
            }
            val sampleWord = remember { WordCatalog.byId.getValue("table") }
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(KlemoRadius.L))
                    .background(c.surfaceSubtle)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                SyllableWordDisplay(word = sampleWord, style = state.settings.letterStyle, fontSize = 40.sp, showArcs = true, showArticle = true)
            }
        }

        // Voix et séance
        ParentCard("Voix et séance") {
            val voiceInfo = when (state.offlineFrenchAvailable) {
                true -> "Voix française hors-ligne : ${state.voiceName ?: "disponible"}"
                false -> "Aucune voix française hors-ligne installée."
                null -> "Vérification de la voix française…"
            }
            Text(voiceInfo, color = c.text, style = MaterialTheme.typography.bodySmall)
            if (state.offlineFrenchAvailable == false) {
                EqualRow {
                    KlemoButton("Installer une voix", onInstallVoice, Modifier.weight(1f), accent = c.blue, filled = true, icon = Icons.Rounded.Download)
                    KlemoButton("Revérifier", onRefreshVoice, Modifier.weight(1f), variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Refresh)
                }
            }
            SectionTitle("Vitesse de lecture")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (rate in Voice.SPEECH_RATES) {
                    KlemoChip(
                        label = String.format(Locale.FRANCE, "%.2f×", rate),
                        selected = kotlin.math.abs(state.settings.speechRate - rate) < 0.01f,
                        onClick = { onSetSpeechRate(rate) },
                        accent = c.blue,
                    )
                }
            }
            EqualRow {
                KlemoButton("Tester la voix", onTestVoice, Modifier.weight(1f), accent = c.blue, filled = true, icon = Icons.AutoMirrored.Rounded.VolumeUp)
                KlemoButton("Banc d'écoute", onOpenVoiceLab, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Hearing)
            }
            SectionTitle("Durée conseillée d'une séance")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (min in listOf(5, 7, 10)) {
                    KlemoChip(
                        label = "$min min",
                        selected = state.settings.sessionMinutes == min,
                        onClick = { onSetSessionMinutes(min) },
                        accent = c.blue,
                    )
                }
            }
            ToggleRow("Effets sonores", state.settings.soundEffectsEnabled, onSetSoundEffects)
            ToggleRow("Vibrations", state.settings.hapticsEnabled, onSetHaptics)
        }

        // Jouer sans sortir de l'application
        ParentCard("Laisser votre enfant jouer seul") {
            Text(
                "Avec l'épinglage d'application d'Android, votre enfant reste dans Klémo : activez-le dans les réglages de sécurité " +
                    "de votre appareil, puis, dans les applications récentes, touchez l'icône de Klémo et choisissez « Épingler ».",
                color = c.text,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Pour revenir ici, gardez le doigt deux secondes sur le cadenas de l'accueil.",
                color = c.muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        // Sauvegarde hors-ligne
        ParentCard("Sauvegarde hors-ligne") {
            Text(
                "Exportez ou restaurez les profils et la progression dans un fichier JSON local.",
                color = c.muted,
                style = MaterialTheme.typography.bodySmall,
            )
            EqualRow {
                KlemoButton("Exporter", onExportBackup, Modifier.weight(1f), accent = c.green, filled = true, icon = Icons.Rounded.Download)
                KlemoButton("Importer", onImportBackup, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Upload)
            }
            state.backupMessage?.let { msg ->
                Text(msg, color = c.blueText, style = MaterialTheme.typography.bodySmall)
            }
        }

        // Mises à jour
        ParentCard("Mises à jour") {
            GitHubUpdateCardContent(
                state = state,
                onCheckUpdates = onCheckUpdates,
                onInstallOrDownload = onInstallOrDownloadUpdate,
                onOpenGitHub = onOpenGitHubReleases,
            )
        }

        // À propos et licences
        ParentCard("À propos et licences") {
            Text("Klémo v${BuildConfig.VERSION_NAME} — © Ivan Herboch, 2026.", color = c.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Confidentialité : aucune publicité, aucun compte, aucun suivi, aucun microphone. Toutes les données restent sur cet appareil.",
                color = c.muted,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "Licences :\n• Fredoka & Playwrite France Moderne (SIL OFL 1.1)\n• Imagier photographique Montessori (151 mots, 10 pièces, 6 avatars) & mascotte Léo : visuels originaux Klémo\n• Voix provisoires : Piper SIWIS (CC BY 4.0)\n• Icônes Material (Apache 2.0)",
                color = c.muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ParentCard(title: String, content: @Composable () -> Unit) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.Card)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(3.dp, shape)
            .clip(shape)
            .background(c.surface)
            .border(3.dp, c.outline, shape)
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
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalKlemo.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = c.text, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileEditorSheet(
    mode: ProfileEditorMode,
    onSave: (String, String) -> Unit,
    onClose: () -> Unit,
) {
    val initialName = (mode as? ProfileEditorMode.Edit)?.profile?.name.orEmpty()
    val initialAvatar = (mode as? ProfileEditorMode.Edit)?.profile?.avatarId ?: AVATAR_IDS.first()
    var name by remember(mode) { mutableStateOf(initialName) }
    var avatarId by remember(mode) { mutableStateOf(initialAvatar) }
    val c = LocalKlemo.current

    KlemoSheet(
        title = if (mode is ProfileEditorMode.Add) "Nouveau profil" else "Modifier le profil",
        onClose = onClose,
    ) {
        KlemoTextField(
            value = name,
            onValueChange = { name = it.take(20) },
            label = "Prénom de l'enfant",
            modifier = Modifier.fillMaxWidth(),
        )
        SectionTitle("Compagnon")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (id in AVATAR_IDS) {
                val res = AVATAR_RES[id] ?: continue
                val isSelected = id == avatarId
                Box(
                    Modifier
                        .size(58.dp)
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
        Spacer(Modifier.height(14.dp))
        KlemoPillButton(
            label = "Enregistrer",
            colors = KlemoBlue,
            onClick = { onSave(name, avatarId) },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

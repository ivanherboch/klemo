package com.ivanherboch.klemo.feature.parent

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ConfirmDialog
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.openFrenchVoiceInstaller

/** Tout ce que les parents peuvent faire dans leur espace. */
@Immutable
class ParentAreaActions(
    val onBack: () -> Unit = {},
    val onSelectProfile: (Long) -> Unit = {},
    val onAddProfile: () -> Unit = {},
    val onEditProfile: (ChildProfile) -> Unit = {},
    val onDeleteProfile: (ChildProfile) -> Unit = {},
    val onSetSchoolLevel: (SchoolLevel) -> Unit = {},
    val onSetUnlockedStep: (Int) -> Unit = {},
    val onSetProgrammeActive: (Boolean) -> Unit = {},
    /** Leçons ajoutées au programme de l'enfant, ou enlevées. */
    val onChooseLessons: (Collection<Skill>, Boolean) -> Unit = { _, _ -> },
    val onSetLetterStyle: (LetterStyle) -> Unit = {},
    val onSetSpeechRate: (Float) -> Unit = {},
    val onSetSessionMinutes: (Int) -> Unit = {},
    val onSetSoundEffects: (Boolean) -> Unit = {},
    val onSetHaptics: (Boolean) -> Unit = {},
    val onTestVoice: () -> Unit = {},
    val onOpenVoiceLab: () -> Unit = {},
    val onInstallVoice: () -> Unit = {},
    val onRefreshVoice: () -> Unit = {},
    val onExportBackup: () -> Unit = {},
    val onImportBackup: () -> Unit = {},
    val updates: UpdateActions = UpdateActions(),
)

/** Profil en cours de modification ; [profile] nul pour en créer un. */
private data class ProfileEdit(val profile: ChildProfile?)

/**
 * Espace parents (vouvoiement, calme, accessible) : profils, classe de l'enfant, progression en mots simples, choix des leçons, réglages d'écriture et de voix, sauvegarde hors-ligne,
 * mise à jour manuelle et licences.
 */
@Composable
fun ParentAreaScreen(
    vm: ParentViewModel,
    backup: UserBackup,
    updates: UpdateActions,
    onBack: () -> Unit,
    onOpenVoiceLab: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val backupFiles = rememberBackupFiles(backup, onMessage = vm::setBackupMessage)
    var edit by remember { mutableStateOf<ProfileEdit?>(null) }
    var deleteCandidate by remember { mutableStateOf<ChildProfile?>(null) }

    ParentAreaContent(
        state = state,
        actions = ParentAreaActions(
            onBack = onBack,
            onSelectProfile = vm::selectProfile,
            onAddProfile = { edit = ProfileEdit(null) },
            onEditProfile = { edit = ProfileEdit(it) },
            onDeleteProfile = { deleteCandidate = it },
            onSetSchoolLevel = vm::setSchoolLevel,
            onSetUnlockedStep = vm::setUnlockedStep,
            onSetProgrammeActive = vm::setProgrammeActive,
            onChooseLessons = vm::chooseLessons,
            onSetLetterStyle = vm::setLetterStyle,
            onSetSpeechRate = vm::setSpeechRate,
            onSetSessionMinutes = vm::setSessionMinutes,
            onSetSoundEffects = vm::setSoundEffectsEnabled,
            onSetHaptics = vm::setHapticsEnabled,
            onTestVoice = vm::testVoice,
            onOpenVoiceLab = onOpenVoiceLab,
            onInstallVoice = { openFrenchVoiceInstaller(context) },
            onRefreshVoice = vm::refreshVoiceStatus,
            onExportBackup = backupFiles.export,
            onImportBackup = backupFiles.import,
            updates = updates,
        ),
    )

    edit?.let { (profile) ->
        ProfileEditorSheet(
            profile = profile,
            currentLevel = if (profile == null) SchoolLevel.MOYENNE else state.settings.levelOf(profile),
            onSave = { name, avatarId, level ->
                if (profile == null) vm.addProfile(name, avatarId, level) else vm.editProfile(profile.id, name, avatarId, level)
                edit = null
            },
            onClose = { edit = null },
        )
    }
    deleteCandidate?.let { profile ->
        ConfirmDialog(
            title = "Supprimer le profil de ${profile.name} ?",
            text = "Sa progression sur cet appareil sera effacée définitivement.",
            confirmLabel = "Supprimer",
            onConfirm = {
                deleteCandidate = null
                vm.deleteProfile(profile.id)
            },
            onDismiss = { deleteCandidate = null },
        )
    }
}

/** Version sans état de l'Espace parents, directement testable. */
@Composable
fun ParentAreaContent(state: ParentAreaState, actions: ParentAreaActions) {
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KlemoIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Retour", actions.onBack, accent = c.blue)
                Column(Modifier.weight(1f)) {
                    Text(
                        "Espace parents",
                        color = c.text,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Caption("Klémo v${BuildConfig.VERSION_NAME}")
                }
            }
            ProfilesCard(state, actions)
            ProgressCard(state, actions.onSetSchoolLevel, actions.onSetUnlockedStep)
            ProgrammeCard(state, actions.onSetProgrammeActive, actions.onChooseLessons)
            LetterStyleCard(state.settings.letterStyle, actions.onSetLetterStyle)
            VoiceAndSessionCard(state, actions)
            PlayTogetherCard(state.settings.levelOf(state.activeProfile))
            BackupCard(state.backupMessage, actions.onExportBackup, actions.onImportBackup)
            ParentCard("Mises à jour") { GitHubUpdateBlock(state, actions.updates) }
            AboutCard()
            Spacer(Modifier.height(16.dp))
        }
    }
}

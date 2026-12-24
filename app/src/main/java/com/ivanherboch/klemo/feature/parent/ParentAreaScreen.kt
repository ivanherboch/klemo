package com.ivanherboch.klemo.feature.parent

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.ConfirmDialog
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.SystemUpdate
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
    val onSetPlayRule: (PlayRule) -> Unit = {},
    val onSetIconSleeps: (Boolean) -> Unit = {},
    /** Suivre le conseil du moment. */
    val onFollowAdvice: (Advice) -> Unit = {},
    /** Réveiller Léo avant la fin de sa pause. */
    val onLetPlay: () -> Unit = {},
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

/** Les trois pages de l'Espace parents. */
enum class ParentTab(val label: String, internal val icon: ImageVector) {
    CHILD("Suivi", Icons.Rounded.Face),
    LESSONS("Leçons", Icons.AutoMirrored.Rounded.List),
    SETTINGS("Réglages", Icons.Rounded.Settings),
}

/**
 * Espace parents (vouvoiement, calme, accessible), en trois pages : le suivi (le tableau de bord et le conseil du moment), les leçons (classe, programme, écriture,
 * idées sans écran) et les réglages (temps de jeu, profils, voix, mise à jour, sauvegarde, licences). La page ouverte est gardée par l'appelant : on y revient en quittant le banc d'écoute.
 */
@Composable
fun ParentAreaScreen(
    vm: ParentViewModel,
    backup: UserBackup,
    updates: UpdateActions,
    /** Fin de la pause de Léo, s'il dort. */
    restUntilMs: Long?,
    onLetPlay: () -> Unit,
    tab: ParentTab,
    onTab: (ParentTab) -> Unit,
    onBack: () -> Unit,
    onOpenVoiceLab: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val state by vm.state.collectAsStateWithLifecycle()
    val report by vm.report.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val backupFiles = rememberBackupFiles(backup, onMessage = vm::setBackupMessage)
    var edit by remember { mutableStateOf<ProfileEdit?>(null) }
    // Le conseil est dans « Suivi » : le cadenas n'a plus à le signaler.
    LaunchedEffect(tab, state.advice) { if (tab == ParentTab.CHILD) vm.markAdviceSeen() }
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
            onSetPlayRule = vm::setPlayRule,
            onSetIconSleeps = vm::setIconSleeps,
            onFollowAdvice = vm::follow,
            onLetPlay = onLetPlay,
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
        tab = tab,
        onTab = onTab,
        restUntilMs = restUntilMs,
        report = report,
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
fun ParentAreaContent(
    state: ParentAreaState,
    actions: ParentAreaActions,
    tab: ParentTab = ParentTab.CHILD,
    onTab: (ParentTab) -> Unit = {},
    restUntilMs: Long? = null,
    /** Le tableau de bord de l'enfant ; nul tant qu'il n'est pas lu. */
    report: ChildReport? = null,
) {
    val c = LocalKlemo.current
    var opened by rememberSaveable { mutableStateOf<Skill?>(null) }
    BoxWithConstraints {
        val wide = tab == ParentTab.CHILD && maxWidth >= TWO_COLUMNS
        Column(
            Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val page = Modifier.widthIn(max = if (wide) 1_180.dp else 760.dp).fillMaxWidth().padding(horizontal = 16.dp)
            Column(page.padding(top = 12.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KlemoIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Retour", actions.onBack, accent = c.blue)
                    Text(
                        "Espace parents",
                        color = c.text,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                }
                TabRow(tab, onTab)
            }
            // Chaque page s'ouvre en haut.
            key(tab) {
                Column(
                    Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(page.padding(top = 2.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (tab) {
                            ParentTab.CHILD -> {
                                Notices(state, actions, openSettings = { onTab(ParentTab.SETTINGS) })
                                restUntilMs?.let { RestingCard(state.activeProfile?.name ?: "Votre enfant", it, actions.onLetPlay) }
                                if (state.profiles.size > 1) ChipRow(state.profiles, isSelected = { it.id == state.activeProfile?.id }, label = { it.name }, onSelect = { actions.onSelectProfile(it.id) })
                                Cockpit(state, report, actions.onFollowAdvice, onOpen = { opened = it }, wide = wide)
                            }
                            ParentTab.LESSONS -> {
                                ClassCard(state, actions.onSetSchoolLevel, actions.onSetUnlockedStep)
                                ProgrammeCard(state, actions.onSetProgrammeActive, actions.onChooseLessons)
                                LetterStyleCard(state.settings.letterStyle, actions.onSetLetterStyle)
                                PlayTogetherCard(state.settings.levelOf(state.activeProfile))
                            }
                            ParentTab.SETTINGS -> {
                                PlayTimeCard(state, actions)
                                ProfilesCard(state, actions)
                                VoiceCard(state, actions)
                                EffectsCard(state, actions)
                                ParentCard("Mise à jour") { GitHubUpdateBlock(state, actions.updates) }
                                BackupCard(state.backupMessage, actions.onExportBackup, actions.onImportBackup)
                                AboutCard()
                            }
                        }
                    }
                }
            }
        }
    }
    opened?.let { skill -> if (report != null) SkillSheet(skill, report, state.settings.programmeOf(state.activeProfile), state.hasChosenLessons, onOpen = { opened = it }, actions.onFollowAdvice, onClose = { opened = null }) }
}

/** Le tableau de bord : tout sur une colonne, ou les compétences à droite quand l'écran est assez large. */
@Composable
private fun Cockpit(state: ParentAreaState, report: ChildReport?, onFollow: (Advice) -> Unit, onOpen: (Skill) -> Unit, wide: Boolean) {
    if (report == null) return AdviceCard(state, onFollow)
    val overview = @Composable {
        OverviewCard(state.activeProfile?.name ?: "votre enfant", report, onOpen)
        AdviceCard(state, onFollow)
        WeekCard(report)
    }
    if (!wide) {
        overview()
        SkillsCard(state, report, onOpen)
        PlanCard(state, report)
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) { overview() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SkillsCard(state, report, onOpen)
            PlanCard(state, report)
        }
    }
}

private val TWO_COLUMNS = 900.dp

/** Ce qui demande une action, et seulement alors : une voix qui manque, une version plus récente. */
@Composable
private fun Notices(state: ParentAreaState, actions: ParentAreaActions, openSettings: () -> Unit) {
    val c = LocalKlemo.current
    if (state.offlineFrenchAvailable == false) {
        ParentCard("Voix française absente") {
            Text("Votre enfant n'entend pas les consignes.", color = c.redText, style = MaterialTheme.typography.bodyMedium)
            KlemoButton("Installer une voix", actions.onInstallVoice, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.PRIMARY)
        }
    }
    if (state.hasUpdate) {
        ParentCard("Nouvelle version de Klémo") {
            KlemoButton(
                "Voir la mise à jour",
                onClick = {
                    openSettings()
                    if (state.updateRelease == null) actions.updates.onCheck()
                },
                Modifier.fillMaxWidth(),
                accent = c.green,
                variant = ButtonVariant.PRIMARY,
                icon = Icons.Rounded.SystemUpdate,
            )
        }
    }
}

/** Trois onglets d'égale largeur, toujours en vue. */
@Composable
private fun TabRow(selected: ParentTab, onSelect: (ParentTab) -> Unit) {
    val c = LocalKlemo.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(KlemoRadius.L)).background(c.surfaceHi).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (tab in ParentTab.entries) {
            val on = tab == selected
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(KlemoRadius.M))
                    .background(if (on) c.blue else Color.Transparent)
                    .selectable(on, role = Role.Tab) { onSelect(tab) }
                    .heightIn(min = 52.dp)
                    .padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val ink = if (on) Color.White else c.text
                Icon(tab.icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
                // Trois mots sur une ligne, même avec la plus grande police d'Android.
                BasicText(
                    tab.label,
                    style = MaterialTheme.typography.labelLarge.copy(color = ink, textAlign = TextAlign.Center),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize, stepSize = 0.5.sp),
                )
            }
        }
    }
}

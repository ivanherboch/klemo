package com.ivanherboch.klemo.feature.parent

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.data.sync.OtherDevice
import com.ivanherboch.klemo.data.sync.SameChild
import com.ivanherboch.klemo.data.sync.Sync
import com.ivanherboch.klemo.data.sync.SyncState
import com.ivanherboch.klemo.review.BenchesLeft
import com.ivanherboch.klemo.ui.Avatar
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.ConfirmDialog
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoTabs
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.SystemUpdate
import com.ivanherboch.klemo.ui.openFrenchVoiceInstaller
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Tout ce que les parents peuvent faire dans leur espace. */
@Immutable
class ParentAreaActions(
    val onBack: () -> Unit = {},
    val onSelectProfile: (Long) -> Unit = {},
    val onAddProfile: () -> Unit = {},
    val onEditProfile: (ChildProfile) -> Unit = {},
    val onDeleteProfile: (ChildProfile) -> Unit = {},
    val onRecoverProfile: (ChildProfile) -> Unit = {},
    /** Effacer pour de bon un profil déjà supprimé. */
    val onEraseProfile: (ChildProfile) -> Unit = {},
    val onSetSchoolLevel: (SchoolLevel) -> Unit = {},
    val onSetUnlockedStep: (Int) -> Unit = {},
    /** Sons cochés dans le cahier de la classe, ou décochés ; puis suivre ce cahier, ou l'étape de Klémo. */
    val onTickSounds: (Collection<String>, Boolean) -> Unit = { _, _ -> },
    val onFollowClassSounds: (Boolean) -> Unit = {},
    val onSetProgrammeActive: (Boolean) -> Unit = {},
    /** Leçons ajoutées au programme de l'enfant, ou enlevées. */
    val onChooseLessons: (Collection<Skill>, Boolean) -> Unit = { _, _ -> },
    val onSetLetterStyle: (LetterStyle) -> Unit = {},
    val onSetSpeechRate: (Float) -> Unit = {},
    val onSetReadingComfort: (Boolean) -> Unit = {},
    val onSetFastMode: (Boolean) -> Unit = {},
    val onSetSessionMinutes: (Int) -> Unit = {},
    val onSetPlayRule: (PlayRule) -> Unit = {},
    val onSetIconSleeps: (Boolean) -> Unit = {},
    /** Suivre le conseil du moment ; et revenir aux leçons d'avant ce conseil. */
    val onFollowAdvice: (Advice) -> Unit = {},
    val onUndoAdvice: () -> Unit = {},
    /** Réveiller Léo avant la fin de sa pause. */
    /** Cet enfant prend l'écran, tout de suite. */
    val onPlayAs: (ChildProfile) -> Unit = {},
    val onLetPlay: () -> Unit = {},
    val onSetSoundEffects: (Boolean) -> Unit = {},
    val onSetHaptics: (Boolean) -> Unit = {},
    val onTestVoice: () -> Unit = {},
    val onOpenVoiceLab: () -> Unit = {},
    val onOpenDrawingLab: () -> Unit = {},
    val onOpenPastGames: () -> Unit = {},
    val onInstallVoice: () -> Unit = {},
    val onSayName: () -> Unit = {},
    val onExportBackup: () -> Unit = {},
    val onImportBackup: () -> Unit = {},
    val onSetKeepsHistory: (Boolean) -> Unit = {},
    val onDownloadHistory: () -> Unit = {},
    val onClearHistory: () -> Unit = {},
    val onOpenInkWorkshop: () -> Unit = {},
    /** Un parent s'installe à côté de l'enfant, ou s'en va. */
    val onPlayTogether: (Boolean) -> Unit = {},
    /** Envoyer le bilan en texte, là où les parents le choisissent. */
    val onShareReport: (String) -> Unit = {},
    val onReadSchoolGuide: () -> Unit = {},
    val onReadPrivacy: () -> Unit = {},
    val updates: UpdateActions = UpdateActions(),
    val sync: SyncActions = SyncActions(),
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
 * Espace parents (vouvoiement, calme, accessible), en trois pages : le suivi (le tableau de bord, expliqué en phrases, et de quoi aider à la maison), les leçons (classe, programme, écriture)
 * et les réglages (temps de jeu, profils, synchronisation, voix, mise à jour, sauvegarde, licences). La page ouverte est gardée par l'appelant : on y revient en quittant le banc d'écoute.
 */
@Composable
fun ParentAreaScreen(
    vm: ParentViewModel,
    backup: UserBackup,
    history: GameHistory,
    /** Ce qui reste à écouter ou à refaire au banc d'écoute. */
    benchesLeft: Flow<BenchesLeft>,
    updates: UpdateActions,
    sync: Sync,
    syncState: SyncState,
    /** Fin de la pause de Léo, s'il dort. */
    restUntilMs: Long?,
    siblings: List<ChildProfile>,
    onPlayAs: (ChildProfile) -> Unit,
    onLetPlay: () -> Unit,
    together: Boolean,
    onPlayTogether: (Boolean) -> Unit,
    tab: ParentTab,
    onTab: (ParentTab) -> Unit,
    onBack: () -> Unit,
    onOpenVoiceLab: () -> Unit,
    onOpenDrawingLab: () -> Unit,
    onOpenPastGames: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val state by vm.state.collectAsStateWithLifecycle()
    val report by vm.report.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val importing = remember { ChildQuestion() }
    DisposableEffect(importing) { onDispose(importing::cancel) }
    val backupFiles = rememberBackupFiles(backup, importing::ask, onMessage = vm::setBackupMessage)
    var historyMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val historyFile = rememberHistoryFile(history, onMessage = { historyMessage = it })
    val historyEmpty by produceState(true, tab, historyMessage) { value = history.isEmpty() }
    val waiting by produceState(BenchesLeft(), tab) { if (tab == ParentTab.SETTINGS) benchesLeft.collect { value = it } }
    var check by remember { mutableStateOf<AdultCheck?>(null) }
    var inWorkshop by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var later by remember { mutableStateOf<SameChild?>(null) }
    var edit by remember { mutableStateOf<ProfileEdit?>(null) }
    // Le conseil est dans « Suivi » : le cadenas n'a plus à le signaler.
    LaunchedEffect(tab, state.advice) { if (tab == ParentTab.CHILD) vm.markAdviceSeen() }
    var deleteCandidate by remember { mutableStateOf<ChildProfile?>(null) }
    var retireCandidate by remember { mutableStateOf<OtherDevice?>(null) }
    var replacing by remember { mutableStateOf<Advice.Focus?>(null) }
    DisposableEffect(vm) { onDispose(vm::leave) }

    if (inWorkshop) return InkWorkshopScreen(onClose = { inWorkshop = false }, onMessage = { historyMessage = it })
    ParentAreaContent(
        state = state,
        actions = ParentAreaActions(
            onBack = onBack,
            onSelectProfile = vm::selectProfile,
            onAddProfile = { edit = ProfileEdit(null) },
            onEditProfile = { edit = ProfileEdit(it) },
            onDeleteProfile = { deleteCandidate = it },
            onRecoverProfile = { vm.recoverProfile(it.id) },
            onEraseProfile = { child -> check = eraseCheck(child, everywhere = syncState.link.joined) { vm.eraseProfile(child.id) } },
            onSetSchoolLevel = vm::setSchoolLevel,
            onSetUnlockedStep = vm::setUnlockedStep,
            onTickSounds = vm::tickSounds,
            onFollowClassSounds = vm::followClassSounds,
            onSetProgrammeActive = vm::setProgrammeActive,
            onChooseLessons = vm::chooseLessons,
            onSetLetterStyle = vm::setLetterStyle,
            onSetSpeechRate = vm::setSpeechRate,
            onSetReadingComfort = vm::setReadingComfort,
            onSetFastMode = vm::setFastMode,
            onSetSessionMinutes = vm::setSessionMinutes,
            onSetPlayRule = { rule -> if (rule.isOn || !state.settings.playRule.isOn) vm.setPlayRule(rule) else check = noLimitCheck(state.settings.levelOf(state.activeProfile)) { vm.setPlayRule(rule) } },
            onSetIconSleeps = vm::setIconSleeps,
            onFollowAdvice = { advice -> if (advice is Advice.Focus && state.hasChosenLessons) replacing = advice else vm.follow(advice) },
            onUndoAdvice = vm::undoAdvice,
            onPlayAs = onPlayAs,
            onLetPlay = { check = letPlayCheck(onLetPlay) },
            onSetSoundEffects = vm::setSoundEffectsEnabled,
            onSetHaptics = vm::setHapticsEnabled,
            onTestVoice = vm::testVoice,
            onOpenVoiceLab = onOpenVoiceLab,
            onOpenDrawingLab = onOpenDrawingLab,
            onOpenPastGames = onOpenPastGames,
            onInstallVoice = { openFrenchVoiceInstaller(context) },
            onSayName = vm::sayName,
            onExportBackup = backupFiles.export,
            onImportBackup = backupFiles.import,
            onSetKeepsHistory = vm::setKeepsHistory,
            onDownloadHistory = historyFile,
            onClearHistory = {
                check = clearHistoryCheck {
                    scope.launch {
                        history.clear()
                        historyMessage = "Historique effacé."
                    }
                }
            },
            onOpenInkWorkshop = { inWorkshop = true },
            onPlayTogether = onPlayTogether,
            onShareReport = { shareReport(context, it) },
            onReadSchoolGuide = { openPage(context, SCHOOL_GUIDE, "Cherchez « Ce que votre enfant va apprendre » sur education.gouv.fr.") },
            onReadPrivacy = { openPage(context, PRIVACY, "La page est à l'adresse $PRIVACY") },
            updates = updates,
            sync = rememberSyncActions(sync, onAnswer = { later = null }, onRetire = { retireCandidate = it }),
        ),
        tab = tab,
        onTab = onTab,
        restUntilMs = restUntilMs,
        siblings = siblings,
        report = report,
        sync = syncState,
        history = HistoryState(historyEmpty, historyMessage),
        benchesLeft = waiting,
        together = together,
    )

    importing.asked?.let { SameChildDialog(it, laterLabel = "Annuler l'importation", onReply = importing::reply, onLater = importing::cancel) }
    syncState.question?.takeIf { it != later }?.let { SameChildDialog(it, laterLabel = "Plus tard", onReply = sync::reply, onLater = { later = it }) }
    edit?.let { (profile) ->
        ProfileEditorSheet(
            profile = profile,
            currentLevel = profile?.let(state.settings::levelOf),
            onSave = { name, avatarId, level, leftHanded ->
                if (profile == null) vm.addProfile(name, avatarId, level, leftHanded) else vm.editProfile(profile.id, name, avatarId, level, leftHanded)
                edit = null
            },
            onClose = { edit = null },
        )
    }
    deleteCandidate?.let { profile ->
        ConfirmDialog(
            title = "Supprimer le profil de ${profile.name} ?",
            text = "Vous pourrez le récupérer, avec tous ses progrès, pendant ${ChildProfile.KEPT_DAYS} jours : il attendra dans « Profils supprimés »." +
                if (syncState.link.joined) " Cela vaut pour tous vos appareils synchronisés." else "",
            confirmLabel = "Supprimer",
            onConfirm = {
                deleteCandidate = null
                vm.deleteProfile(profile.id)
            },
            onDismiss = { deleteCandidate = null },
        )
    }
    replacing?.let { advice ->
        ConfirmDialog(
            title = "Remplacer les leçons choisies ?",
            text = "« Jouer » fera travailler ${advice.skills.joinToString(" · ") { it.label }}, à la place des leçons que vous aviez choisies. Vous pourrez annuler juste après.",
            confirmLabel = "Remplacer",
            onConfirm = {
                replacing = null
                vm.follow(advice)
            },
            onDismiss = { replacing = null },
        )
    }
    check?.let { AdultCheckDialog(it, onDismiss = { check = null }) }
    retireCandidate?.let { device ->
        RetireDialog(
            device,
            onRetire = {
                retireCandidate = null
                sync.retire(device)
            },
            onDismiss = { retireCandidate = null },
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
    /** Pendant cette pause, les frères et sœurs qui peuvent jouer. */
    siblings: List<ChildProfile> = emptyList(),
    /** Le tableau de bord de l'enfant ; nul tant qu'il n'est pas lu. */
    report: ChildReport? = null,
    sync: SyncState = SyncState(),
    history: HistoryState = HistoryState(),
    /** Sons à écouter ou jugés mauvais, au banc d'écoute. */
    benchesLeft: BenchesLeft = BenchesLeft(),
    /** Un parent joue avec l'enfant en ce moment. */
    together: Boolean = false,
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
                    Column(Modifier.weight(1f)) {
                        Text("Espace parents", color = c.text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                        state.activeProfile?.let { Caption("${it.name}, ${state.settings.levelOf(it).inSentence}", color = c.text) }
                    }
                    state.activeProfile?.let { Avatar(it.avatarId, size = 44.dp) }
                }
                KlemoTabs(ParentTab.entries, tab, onTab, label = { it.label }) { item, ink -> Icon(item.icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp)) }
            }
            // Chaque page s'ouvre en haut.
            key(tab) {
                Column(
                    Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(page.padding(top = 2.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Le suivi, les leçons et les réglages sont ceux d'un enfant : on le choisit partout au même endroit.
                        if (state.profiles.size > 1) ChipRow(state.profiles, isSelected = { it.id == state.activeProfile?.id }, label = { it.name }, onSelect = { actions.onSelectProfile(it.id) })
                        if (state.canUndoAdvice && tab != ParentTab.SETTINGS) UndoCard(actions.onUndoAdvice)
                        when (tab) {
                            ParentTab.CHILD -> {
                                Notices(state, sync, actions, openSettings = { onTab(ParentTab.SETTINGS) })
                                restUntilMs?.let { RestingCard(state.activeProfile?.name ?: "Votre enfant", it, siblings, actions) }
                                Cockpit(state, report, actions, onOpen = { opened = it }, wide = wide)
                            }
                            ParentTab.LESSONS -> {
                                ClassCard(state, actions)
                                ProgrammeCard(state, report, actions.onSetProgrammeActive, actions.onChooseLessons)
                                LetterStyleCard(state.settings.letterStyle, actions.onSetLetterStyle)
                                PlayTogetherCard(state.settings.levelOf(state.activeProfile))
                            }
                            ParentTab.SETTINGS -> {
                                PlayTimeCard(state, actions, together)
                                ProfilesCard(state, actions)
                                SyncCard(sync, actions.sync, onUpdate = actions.updates.onCheck)
                                VoiceCard(state, actions)
                                PaceCard(state, actions)
                                EffectsCard(state, actions)
                                ParentCard("Mise à jour") { GitHubUpdateBlock(state, actions.updates) }
                                BackupCard(state.backupMessage, actions.onExportBackup, actions.onImportBackup)
                                HelpKlemoCard(state, history, benchesLeft, actions)
                                AboutCard(actions.onReadPrivacy)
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
private fun Cockpit(state: ParentAreaState, report: ChildReport?, actions: ParentAreaActions, onOpen: (Skill) -> Unit, wide: Boolean) {
    if (report == null) return AdviceCard(state, actions.onFollowAdvice)
    val name = state.activeProfile?.name ?: "votre enfant"
    // D'abord ce qui aide à agir : la journée, où il en est, ce qui se travaille, quoi faire ensemble. Le relevé complet vient après.
    val now = @Composable {
        TodayCard(report)
        OverviewCard(name, report, onOpen)
        AdviceCard(state, actions.onFollowAdvice)
        WorkCard(state, report, onOpen, actions.onFollowAdvice, onWholeClass = { actions.onSetProgrammeActive(false) })
        HomeCard(report)
    }
    val record = @Composable {
        WeekCard(report)
        SkillsCard(state, report, onOpen)
        BeyondCard(report.level, actions.onReadSchoolGuide, onShare = { actions.onShareReport(bilanText(name, report)) }.takeIf { report.skills.any { it.state != null } })
    }
    if (!wide) {
        now()
        record()
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) { now() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) { record() }
    }
}

private fun shareReport(context: Context, text: String) {
    val share = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, "Bilan Klémo").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(share, "Envoyer le bilan"))
}

/** Les fiches changent de fichier chaque année ; la page qui les présente, non. */
private const val SCHOOL_GUIDE = "https://www.education.gouv.fr/ce-que-votre-enfant-va-apprendre-l-ecole-506655"
private const val PRIVACY = "https://github.com/ivanherboch/klemo/blob/main/docs/confidentialite.md"

/** [otherwise] : comment trouver la page sans navigateur. */
private fun openPage(context: Context, address: String, otherwise: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, address.toUri())) }
        .onFailure { Toast.makeText(context, "Aucun navigateur sur cet appareil. $otherwise", Toast.LENGTH_LONG).show() }
}

private val TWO_COLUMNS = 900.dp

/** Ce qui demande une action, et seulement alors : une version plus récente, une synchronisation arrêtée. */
@Composable
private fun Notices(state: ParentAreaState, sync: SyncState, actions: ParentAreaActions, openSettings: () -> Unit) {
    val c = LocalKlemo.current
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
    if (sync.news != null) ParentCard("Synchronisation en attente") { KlemoButton("Voir pourquoi", openSettings, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.PRIMARY) }
}

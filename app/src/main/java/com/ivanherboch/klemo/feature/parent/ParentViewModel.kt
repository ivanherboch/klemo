package com.ivanherboch.klemo.feature.parent

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.JOURNAL_DAYS
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.adviceFor
import com.ivanherboch.klemo.content.reportOf
import com.ivanherboch.klemo.data.AppRelease
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.ChildSettings
import com.ivanherboch.klemo.data.ClassSounds
import com.ivanherboch.klemo.data.CustomProgramme
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.UpdateCheck
import com.ivanherboch.klemo.data.acquiredBefore
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.data.adviceMark
import com.ivanherboch.klemo.data.knowsStep
import com.ivanherboch.klemo.data.observeForActive
import com.ivanherboch.klemo.data.skillsFor
import com.ivanherboch.klemo.data.toState
import com.ivanherboch.klemo.data.toTraces
import com.ivanherboch.klemo.voice.Voice
import java.io.File
import java.time.ZoneId
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Les lettres et les sons de l'enfant, par leur nom : acquis, en cours, et à revoir maintenant. */
@Immutable
data class SoundProgress(val known: List<String> = emptyList(), val learning: List<String> = emptyList(), val due: List<String> = emptyList())

private fun List<GraphemeState>.letters(): List<String> = map { Progression.displayToken(it.graphemeId).uppercase() }.distinct().sorted()

@Immutable
data class ParentAreaState(
    val profiles: List<ChildProfile> = emptyList(),
    /** L'enfant dont les parents regardent la page. */
    val activeProfile: ChildProfile? = null,
    val settings: KlemoSettings = KlemoSettings(),
    val sounds: SoundProgress = SoundProgress(),
    val wordsReadCount: Int = 0,
    /** Le conseil du moment, tiré des savoir-faire de l'enfant. */
    val advice: Advice? = null,
    /** L'écran d'accueil du téléphone retire un raccourci dont l'icône change. */
    val homeDropsIcons: Boolean = false,
    /** Le prénom de l'enfant n'est pas enregistré : la voix de l'appareil le dit, si elle existe (nul tant qu'on ne sait pas). */
    val rareName: Boolean = false,
    val deviceSpeaksFrench: Boolean? = null,
    val mediaVolumeZero: Boolean = false,
    val checkingUpdate: Boolean = false,
    val updateStatus: String? = null,
    val updateRelease: AppRelease? = null,
    val downloadingUpdate: Boolean = false,
    val downloadProgress: Float? = null,
    val downloadedApkPath: String? = null,
    val backupMessage: String? = null,
    /** Supprimés depuis peu : les parents peuvent encore les récupérer. */
    val deletedProfiles: List<ChildProfile> = emptyList(),
    /** Les parents viennent de suivre un conseil qui a changé les leçons de cet enfant. */
    val canUndoAdvice: Boolean = false,
    /** Celui qui joue, et que l'accueil retrouvera. */
    val playing: ChildProfile? = activeProfile,
) {
    /** Trouvée à l'instant, ou lors d'une recherche passée et pas encore installée. */
    val hasUpdate: Boolean get() = updateRelease != null || AppUpdates.isNewer(settings.updateAvailable, BuildConfig.VERSION_NAME)

    /** L'icône de Klémo dort en même temps que Léo. */
    val iconSleeps: Boolean get() = settings.iconSleeps ?: !homeDropsIcons

    /** Les parents ont déjà choisi des leçons, suivies en ce moment ou gardées pour plus tard. */
    val hasChosenLessons: Boolean get() = settings.programmes[activeProfile?.id]?.skills?.isNotEmpty() == true

    /** Marque du conseil, voir [adviceMark]. */
    val adviceMark: String? get() = advice?.let { adviceMark(activeProfile?.id ?: return null, it) }

    /** Ce qui attend les parents derrière le cadenas ; nul s'il n'y a rien de neuf. */
    val news: String?
        get() = listOfNotNull(
            "mise à jour disponible".takeIf { hasUpdate },
            "un conseil à lire".takeIf { adviceMark != null && adviceMark !in settings.adviceSeen },
        ).joinToString(", ").ifEmpty { null }
}

/**
 * ViewModel de l'Espace parents : profils, progression en mots simples,
 * réglages, sauvegarde et mise à jour directe depuis GitHub Releases.
 */
class ParentViewModel(
    private val profileRepo: ProfileRepository,
    private val progressRepo: ProgressRepository,
    private val settingsRepo: SettingsRepository,
    private val voice: Voice,
    private val updates: AppUpdates,
    homeDropsIcons: () -> Boolean = { false },
    private val clockMs: () -> Long = System::currentTimeMillis,
    /** Où se calculent le conseil et le tableau de bord : dans l'application, hors du fil de l'écran. */
    work: CoroutineContext = EmptyCoroutineContext,
    private val apkDownloader: suspend (String, File, (Long, Long) -> Unit) -> File = { url, dest, onProg ->
        AppUpdates.downloadApk(url, dest, validateHost = true, onProgress = onProg)
    },
) : ViewModel() {
    private val dropsIcons by lazy(homeDropsIcons)
    private val extra = MutableStateFlow(ExtraState())

    /** L'enfant dont les parents regardent la page ; nul : celui qui joue. Regarder ne change jamais qui joue : sinon, la pause de l'un s'arrêtait en lisant le suivi de l'autre. */
    private val watched = MutableStateFlow<Long?>(null)

    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo, watched)

    val state: StateFlow<ParentAreaState> = combine(
        combine(activeProfile, profileRepo.deleted, ::Pair),
        activeProfile.observeForActive(progressRepo::observeGraphemes),
        combine(activeProfile.observeForActive(progressRepo::observeWords), activeProfile.observeForActive(progressRepo::observeSkills), ::Pair),
        voice.engineInfo,
        extra,
    ) { (profile, deleted), graphemes, (words, skills), info, ex ->
        val now = clockMs()
        val sounds = graphemes.map { it.toState() }
        val met = skills.skillsFor(profile.level).values
        ParentAreaState(
            profiles = profile.profiles,
            activeProfile = profile.active,
            playing = profile.playing,
            deletedProfiles = deleted,
            settings = profile.settings,
            sounds = SoundProgress(
                known = sounds.filter(SpacedReview::isMastered).letters(),
                learning = sounds.filterNot(SpacedReview::isMastered).letters(),
                due = sounds.filter { SpacedReview.isDue(it, now) }.letters(),
            ),
            wordsReadCount = words.count { it.readCount > 0 },
            advice = adviceFor(profile.level, met, profile.programme),
            homeDropsIcons = dropsIcons,
            rareName = profile.active?.let { !voice.knows(it.name) } == true,
            deviceSpeaksFrench = info.offlineFrenchAvailable,
            mediaVolumeZero = info.mediaVolumeZero,
            checkingUpdate = ex.checkingUpdate,
            updateStatus = ex.updateStatus,
            updateRelease = ex.updateRelease,
            downloadingUpdate = ex.downloadingUpdate,
            downloadProgress = ex.downloadProgress,
            downloadedApkPath = ex.downloadedApkPath,
            backupMessage = ex.backupMessage,
            canUndoAdvice = ex.replaced != null && ex.replaced.profileId == profile.active?.id,
        )
    }.flowOn(work).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ParentAreaState())

    /** Le tableau de bord ; nul tant qu'il n'est pas lu. À part de [state], que l'accueil de l'enfant suit aussi : il n'a pas à relire le journal. */
    val report: StateFlow<ChildReport?> = combine(
        activeProfile,
        activeProfile.observeForActive(progressRepo::observeSkills),
        activeProfile.observeForActive { progressRepo.observeGames(it, clockMs() - JOURNAL_DAYS * SpacedReview.DAY_MS) },
    ) { profile, skills, games ->
        reportOf(profile.level, skills.skillsFor(profile.level), games.toTraces(), profile.programme, clockMs(), ZoneId.systemDefault(), before = skills.acquiredBefore(profile.level), lifted = profile.settings.pausesLifted[profile.active?.id].orEmpty())
    }.flowOn(work).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ---- Profils ----

    /** Les parents regardent la page de cet enfant ; nul : ils quittent leur espace. */
    fun watch(id: Long?) {
        watched.value = id
    }

    /** Cet enfant prend l'écran. */
    fun playAs(id: Long) {
        viewModelScope.launch {
            settingsRepo.setActiveProfileId(id)
            watched.value = null
        }
    }

    fun addProfile(name: String, avatarId: String, level: SchoolLevel, leftHanded: Boolean) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = profileRepo.create(clean, avatarId, leftHanded)
            settingsRepo.setSchoolLevel(id, level)
            watched.value = id
        }
    }

    fun editProfile(id: Long, name: String, avatarId: String, level: SchoolLevel, leftHanded: Boolean) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            profileRepo.edit(id, clean, avatarId, leftHanded)
            changeLevel(id, level)
        }
    }

    fun deleteProfile(id: Long) {
        viewModelScope.launch { profileRepo.delete(id, clockMs()) }
    }

    fun recoverProfile(id: Long) {
        viewModelScope.launch { profileRepo.recover(id) }
    }

    /** Efface pour de bon un enfant déjà supprimé. */
    fun eraseProfile(id: Long) {
        viewModelScope.launch { profileRepo.erase(id) }
    }

    fun setSchoolLevel(level: SchoolLevel) {
        val active = state.value.activeProfile ?: return
        viewModelScope.launch { changeLevel(active.id, level) }
    }

    /**
     * La classe d'avant retenait l'enfant à sa dernière étape : si tous ses sons sont déjà acquis, la suivante s'ouvre. Cela ne se refait qu'en changeant
     * de classe : une étape choisie ensuite par les parents reste la leur.
     */
    private suspend fun changeLevel(profileId: Long, level: SchoolLevel) {
        val profile = state.value.profiles.firstOrNull { it.id == profileId }
        val before = state.value.settings.levelOf(profile)
        settingsRepo.setSchoolLevel(profileId, level)
        val step = profile?.unlockedUpToStep ?: return
        if (step == before.maxStep && step < level.maxStep && progressRepo.observeGraphemes(profileId).first().knowsStep(step)) profileRepo.setUnlockedStep(profileId, step + 1)
    }

    /** Vrai : « Jouer » suit les leçons choisies ; faux : le programme de la classe, sans oublier ce choix. */
    fun setProgrammeActive(active: Boolean) = updateProgramme { it.copy(active = active) }

    fun chooseLessons(skills: Collection<Skill>, chosen: Boolean) =
        updateProgramme { it.copy(skills = if (chosen) it.skills + skills else it.skills - skills.toSet()) }

    private fun updateProgramme(change: (CustomProgramme) -> CustomProgramme) {
        val active = state.value.activeProfile ?: return
        extra.update { it.copy(replaced = null) }
        viewModelScope.launch { settingsRepo.updateProgramme(active.id, change) }
    }

    /** Un conseil change les leçons choisies : on garde celles d'avant, le temps de pouvoir annuler. */
    private fun replaceProgramme(skills: Set<Skill>) {
        val active = state.value.activeProfile ?: return
        val before = state.value.settings.programmes[active.id] ?: CustomProgramme()
        updateProgramme { CustomProgramme(skills, active = true) }
        extra.update { it.copy(replaced = Replaced(active.id, before)) }
    }

    fun undoAdvice() {
        val replaced = extra.value.replaced ?: return
        if (replaced.profileId == state.value.activeProfile?.id) updateProgramme { replaced.programme }
    }

    /** Les parents quittent leur espace : ce qu'ils ont choisi est choisi. */
    fun leave() {
        extra.update { it.copy(replaced = null) }
    }

    // ---- Conseils ----

    fun markAdviceSeen() {
        val mark = state.value.adviceMark ?: return
        if (mark !in state.value.settings.adviceSeen) viewModelScope.launch { settingsRepo.setAdviceSeen(mark) }
    }

    fun follow(advice: Advice) = when (advice) {
        is Advice.Focus -> replaceProgramme((advice.skills + advice.bases).toSet())
        Advice.FullProgramme -> setProgrammeActive(false)
        is Advice.GoUp -> setSchoolLevel(advice.level)
        is Advice.GoDown -> setSchoolLevel(advice.level)
    }

    fun setUnlockedStep(step: Int) {
        val active = state.value.activeProfile ?: return
        viewModelScope.launch { profileRepo.setUnlockedStep(active.id, step) }
    }

    fun tickSounds(sounds: Collection<String>, studied: Boolean) = updateClassSounds { ClassSounds(if (studied) it.studied + sounds else it.studied - sounds.toSet(), active = true) }

    /** Faux : l'enfant suit l'étape de Klémo, sans oublier ce qui est coché. */
    fun followClassSounds(follow: Boolean) = updateClassSounds { it.copy(active = follow) }

    private fun updateClassSounds(change: (ClassSounds) -> ClassSounds) = updateChild { it.copy(classSounds = change(it.classSounds ?: ClassSounds())) }

    // ---- Réglages ----

    fun setLetterStyle(style: LetterStyle) = updateChild { it.copy(letterStyle = style) }

    fun setSpeechRate(rate: Float) = updateChild { it.copy(speechRate = rate) }

    fun setReadingComfort(comfort: Boolean) = updateChild { it.copy(readingComfort = comfort) }

    fun setFastMode(fast: Boolean) = updateChild { it.copy(fastMode = fast) }

    fun setSessionMinutes(minutes: Int) = updateChild { it.copy(sessionMinutes = minutes) }

    fun setPlayRule(rule: PlayRule) = updateChild { it.copy(playMinutes = rule.playMinutes, restMinutes = rule.restMinutes, dayMinutes = rule.dayMinutes) }

    /** Ces réglages sont ceux de l'enfant dont les parents regardent la page, et de lui seul. */
    private fun updateChild(change: (ChildSettings) -> ChildSettings) {
        val active = state.value.activeProfile ?: return
        viewModelScope.launch { settingsRepo.updateChild(active.id, change) }
    }

    fun setIconSleeps(sleeps: Boolean) {
        viewModelScope.launch { settingsRepo.setIconSleeps(sleeps) }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setSoundEffectsEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setHapticsEnabled(enabled) }
    }

    fun testVoice() = voice.say("Bonjour ! Je m'appelle Clémo. Bienvenue avec Léo le renardeau.")

    fun sayName() {
        val name = state.value.activeProfile?.name ?: return
        voice.say("$name !")
    }

    fun setBackupMessage(message: String?) {
        extra.update { it.copy(backupMessage = message) }
    }

    // ---- Mise à jour de l'application ----

    fun setUpdateStatus(message: String) {
        extra.update { it.copy(updateStatus = message) }
    }

    fun checkForUpdates() {
        if (extra.value.checkingUpdate || extra.value.downloadingUpdate) return
        extra.update { it.copy(checkingUpdate = true, updateStatus = null) }
        viewModelScope.launch {
            when (val result = updates.check()) {
                is UpdateCheck.Available -> {
                    settingsRepo.setUpdateAvailable(result.release.version)
                    extra.update { prev ->
                        val sameVersion = prev.updateRelease?.version == result.release.version
                        prev.copy(
                            checkingUpdate = false,
                            updateStatus = "Version ${result.release.version} disponible.",
                            updateRelease = result.release,
                            downloadedApkPath = if (sameVersion) prev.downloadedApkPath else null,
                            downloadProgress = if (sameVersion) prev.downloadProgress else null,
                        )
                    }
                }
                UpdateCheck.UpToDate -> {
                    settingsRepo.setUpdateAvailable("")
                    extra.update {
                        it.copy(
                            checkingUpdate = false,
                            updateStatus = "Klémo est à jour.",
                            updateRelease = null,
                            downloadProgress = null,
                            downloadedApkPath = null,
                        )
                    }
                }
                UpdateCheck.Offline -> extra.update {
                    it.copy(checkingUpdate = false, updateStatus = "Aucune connexion : impossible de vérifier pour le moment.")
                }
                UpdateCheck.Failed -> extra.update {
                    it.copy(checkingUpdate = false, updateStatus = "La vérification n'a pas abouti. Réessayez plus tard.")
                }
            }
        }
    }

    fun downloadUpdate(cacheDir: File, onReadyToInstall: (File) -> Unit) {
        if (extra.value.downloadingUpdate) return
        val rel = extra.value.updateRelease ?: return
        val fileName = "Klemo-${rel.version}.apk"
        val existing = extra.value.downloadedApkPath?.let(::File)
        if (existing != null && existing.name == fileName && AppUpdates.isValidApkFile(existing)) {
            onReadyToInstall(existing)
            return
        }
        val destFile = File(File(cacheDir, "updates"), fileName)
        extra.update {
            it.copy(
                downloadingUpdate = true,
                downloadProgress = null,
                downloadedApkPath = null,
                updateStatus = "Téléchargement de Klémo ${rel.version}…",
            )
        }
        viewModelScope.launch {
            runCatching {
                apkDownloader(rel.apkUrl, destFile) { done, total ->
                    val progress = if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else null
                    extra.update { it.copy(downloadProgress = progress) }
                }
            }.onSuccess { file ->
                extra.update {
                    it.copy(
                        downloadingUpdate = false,
                        downloadProgress = 1f,
                        downloadedApkPath = file.absolutePath,
                        updateStatus = "Klémo ${rel.version} téléchargé, prêt à installer.",
                    )
                }
                onReadyToInstall(file)
            }.onFailure {
                extra.update {
                    it.copy(
                        downloadingUpdate = false,
                        downloadProgress = null,
                        updateStatus = "Le téléchargement a échoué. Vous pouvez ouvrir la page GitHub.",
                    )
                }
            }
        }
    }

    private data class ExtraState(
        val checkingUpdate: Boolean = false,
        val updateStatus: String? = null,
        val updateRelease: AppRelease? = null,
        val downloadingUpdate: Boolean = false,
        val downloadProgress: Float? = null,
        val downloadedApkPath: String? = null,
        val backupMessage: String? = null,
        val replaced: Replaced? = null,
    )

    /** Les leçons choisies pour un enfant, avant qu'un conseil ne les change. */
    private data class Replaced(val profileId: Long, val programme: CustomProgramme)
}

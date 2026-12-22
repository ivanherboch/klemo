package com.ivanherboch.klemo.feature

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.data.AppRelease
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.UpdateCheck
import com.ivanherboch.klemo.voice.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

@Immutable
data class ParentAreaState(
    val profiles: List<ChildProfile> = emptyList(),
    val activeProfile: ChildProfile? = null,
    val settings: KlemoSettings = KlemoSettings(),
    val masteredSoundsCount: Int = 0,
    val soundsToReviewCount: Int = 0,
    val wordsReadCount: Int = 0,
    val offlineFrenchAvailable: Boolean? = null,
    val voiceName: String? = null,
    val mediaVolumeZero: Boolean = false,
    val checkingUpdate: Boolean = false,
    val updateStatus: String? = null,
    val updateUrl: String? = null,
    val updateRelease: AppRelease? = null,
    val downloadingUpdate: Boolean = false,
    val downloadProgress: Float? = null,
    val downloadedApkPath: String? = null,
    val backupMessage: String? = null,
)

/**
 * ViewModel de l'Espace parents et du menu principal : profils, progression en mots simples,
 * réglages, sauvegarde et mise à jour directe depuis GitHub Releases.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ParentViewModel(
    private val profileRepo: ProfileRepository,
    private val progressRepo: ProgressRepository,
    private val settingsRepo: SettingsRepository,
    private val voice: Voice,
    private val updates: AppUpdates,
    private val apkDownloader: suspend (String, File, (Long, Long) -> Unit) -> File = { url, dest, onProg ->
        AppUpdates.downloadApk(url, dest, validateHost = true, onProgress = onProg)
    },
) : ViewModel() {
    private val extra = MutableStateFlow(ExtraState())

    private val activeProfileFlow = combine(profileRepo.profiles, settingsRepo.settings) { profiles, s ->
        profiles to (profiles.firstOrNull { it.id == s.activeProfileId } ?: profiles.firstOrNull())
    }

    private val graphemesFlow = activeProfileFlow.flatMapLatest { (_, active) ->
        if (active == null) flowOf(emptyList()) else progressRepo.observeGraphemes(active.id)
    }

    private val wordsFlow = activeProfileFlow.flatMapLatest { (_, active) ->
        if (active == null) flowOf(emptyList()) else progressRepo.observeWords(active.id)
    }

    val state: StateFlow<ParentAreaState> = combine(
        activeProfileFlow,
        settingsRepo.settings,
        graphemesFlow,
        wordsFlow,
        combine(voice.engineInfo, extra) { info, ex -> info to ex },
    ) { (profiles, active), settings, gs, ws, (info, ex) ->
        val now = System.currentTimeMillis()
        val mastered = gs.count { it.masteredAt > 0L }
        val toReview = gs.count {
            SpacedReview.isDue(
                GraphemeState(
                    graphemeId = it.graphemeId,
                    successDays = it.successDays,
                    lastSuccessDay = it.lastSuccessDay,
                    masteredAt = it.masteredAt,
                    srsStage = it.srsStage,
                    nextReviewAt = it.nextReviewAt,
                    lastReviewedAt = it.lastReviewedAt,
                ),
                now,
            )
        }
        ParentAreaState(
            profiles = profiles,
            activeProfile = active,
            settings = settings,
            masteredSoundsCount = mastered,
            soundsToReviewCount = toReview,
            wordsReadCount = ws.count { it.readCount > 0 },
            offlineFrenchAvailable = info.offlineFrenchAvailable,
            voiceName = info.voiceName,
            mediaVolumeZero = info.mediaVolumeZero,
            checkingUpdate = ex.checkingUpdate,
            updateStatus = ex.updateStatus,
            updateUrl = ex.updateUrl,
            updateRelease = ex.updateRelease,
            downloadingUpdate = ex.downloadingUpdate,
            downloadProgress = ex.downloadProgress,
            downloadedApkPath = ex.downloadedApkPath,
            backupMessage = ex.backupMessage,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ParentAreaState())

    fun selectProfile(id: Long) {
        viewModelScope.launch { settingsRepo.setActiveProfileId(id) }
    }

    fun addProfile(name: String, avatarId: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = profileRepo.create(clean, avatarId)
            settingsRepo.setActiveProfileId(id)
        }
    }

    fun renameProfile(id: Long, name: String, avatarId: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { profileRepo.rename(id, clean, avatarId) }
    }

    fun deleteProfile(id: Long) {
        viewModelScope.launch { profileRepo.delete(id) }
    }

    fun setUnlockedStep(step: Int) {
        val active = state.value.activeProfile ?: return
        viewModelScope.launch { profileRepo.setUnlockedStep(active.id, step.coerceIn(1, 6)) }
    }

    fun setLetterStyle(style: LetterStyle) {
        viewModelScope.launch { settingsRepo.setLetterStyle(style) }
    }

    fun setSpeechRate(rate: Float) {
        voice.setSpeechRate(rate)
        viewModelScope.launch { settingsRepo.setSpeechRate(rate) }
    }

    fun setSessionMinutes(minutes: Int) {
        viewModelScope.launch { settingsRepo.setSessionMinutes(minutes) }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setSoundEffectsEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setHapticsEnabled(enabled) }
    }

    fun testVoice() {
        voice.setSpeechRate(state.value.settings.speechRate)
        voice.speakInstruction("Bonjour ! Je m'appelle Clémo. Bienvenue avec Léo le renardeau.", "parent_test")
    }

    fun refreshVoiceStatus() = voice.refreshStatus()

    fun setBackupMessage(message: String?) {
        extra.update { it.copy(backupMessage = message) }
    }

    fun setUpdateStatus(message: String) {
        extra.update { it.copy(updateStatus = message) }
    }

    fun checkForUpdates() {
        if (extra.value.checkingUpdate || extra.value.downloadingUpdate) return
        extra.update { it.copy(checkingUpdate = true, updateStatus = null) }
        viewModelScope.launch {
            val result = updates.check()
            val now = System.currentTimeMillis()
            when (result) {
                is UpdateCheck.Available -> {
                    settingsRepo.setUpdateCheck(now, result.release.version)
                    extra.update { prev ->
                        val sameVersion = prev.updateRelease?.version == result.release.version
                        prev.copy(
                            checkingUpdate = false,
                            updateStatus = "Version ${result.release.version} disponible.",
                            updateUrl = result.release.apkUrl,
                            updateRelease = result.release,
                            downloadedApkPath = if (sameVersion) prev.downloadedApkPath else null,
                            downloadProgress = if (sameVersion) prev.downloadProgress else null,
                        )
                    }
                }
                UpdateCheck.UpToDate -> {
                    settingsRepo.setUpdateCheck(now, "")
                    extra.update {
                        it.copy(
                            checkingUpdate = false,
                            updateStatus = "Klémo est à jour.",
                            updateUrl = null,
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
        val existing = extra.value.downloadedApkPath?.let(::File)
        if (existing != null && existing.name == "Klemo-${rel.version}.apk" && AppUpdates.isValidApkFile(existing)) {
            onReadyToInstall(existing)
            return
        }
        val destFile = File(File(cacheDir, "updates"), "Klemo-${rel.version}.apk")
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
        val updateUrl: String? = null,
        val updateRelease: AppRelease? = null,
        val downloadingUpdate: Boolean = false,
        val downloadProgress: Float? = null,
        val downloadedApkPath: String? = null,
        val backupMessage: String? = null,
    )
}

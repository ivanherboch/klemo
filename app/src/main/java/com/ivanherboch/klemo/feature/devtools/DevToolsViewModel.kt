package com.ivanherboch.klemo.feature.devtools

import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.PastGame
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.feature.drawinglab.Drawing
import com.ivanherboch.klemo.feature.parent.inSentence
import com.ivanherboch.klemo.review.JudgedBench
import com.ivanherboch.klemo.review.ReviewCounts
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.Recordings
import com.ivanherboch.klemo.voice.Voice
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ce qui attend l'adulte dans l'aide au développement. Un nombre est nul le temps de le compter. */
@Immutable
data class DevToolsState(
    val childName: String = "",
    val sounds: ReviewCounts? = null,
    val drawings: ReviewCounts? = null,
    /** Les derniers jeux de l'enfant actif, ceux qui l'ont gêné et que personne n'a encore regardés, et ceux que l'on trouve mal faits. */
    val games: Int? = null,
    val gamesToCheck: Int = 0,
    val flaggedGames: Int = 0,
    val keepsHistory: Boolean = false,
    /** Il n'y a rien à effacer. */
    val historyEmpty: Boolean = true,
)

/** L'aide au développement : où en est chaque outil, l'historique des jeux, et le seul bilan à envoyer. [outbox] : où se pose le bilan que l'on partage. */
class DevToolsViewModel(
    private val profileRepo: ProfileRepository,
    private val settingsRepo: SettingsRepository,
    private val history: GameHistory,
    private val soundBench: Flow<JudgedBench<BenchSound>>,
    private val drawingBench: Flow<JudgedBench<Drawing>>,
    private val voice: Voice,
    private val outbox: File,
    private val work: CoroutineDispatcher = Dispatchers.IO,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {
    private data class Kept(val games: List<PastGame>? = null, val nothing: Boolean = true)

    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)
    private val kept = MutableStateFlow(Kept())

    val state: StateFlow<DevToolsState> = combine(activeProfile, settingsRepo.settings, kept, counting(soundBench), counting(drawingBench)) { profile, settings, kept, sounds, drawings ->
        DevToolsState(profile.active?.name.orEmpty(), sounds, drawings, kept.games?.size, kept.games.orEmpty().count { it.isToCheck }, kept.games.orEmpty().count { it.isFlagged }, settings.keepsHistory, kept.nothing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DevToolsState())

    /** Compter prend un instant : le reste de l'écran ne l'attend pas. */
    private fun counting(bench: Flow<JudgedBench<*>>): Flow<ReviewCounts?> = bench.map { it.counts }.onStart<ReviewCounts?> { emit(null) }

    /** L'écran s'ouvre, ou l'on revient d'un outil : relit ce que l'enfant actif a joué. */
    fun refresh() {
        viewModelScope.launch { read() }
    }

    private suspend fun read() {
        kept.value = Kept(activeProfile.first().active?.let { history.games(it) }.orEmpty(), history.isEmpty())
    }

    fun setKeepsHistory(keeps: Boolean) {
        viewModelScope.launch { settingsRepo.setKeepsHistory(keeps) }
    }

    /** Efface l'historique, ses images, et la copie qu'un partage a pu laisser ici. */
    fun clearHistory(onDone: () -> Unit) {
        viewModelScope.launch {
            history.clear()
            withContext(work) { outbox.deleteRecursively() }
            read()
            onDone()
        }
    }

    suspend fun report(): DevReport {
        val settings = settingsRepo.settings.first()
        val children = profileRepo.profiles.first().map { PlayedGames(it.name, settings.levelOf(it).inSentence, history.games(it)) }
        val sounds = soundBench.first()
        val drawings = drawingBench.first()
        val now = clockMs()
        val about = buildList {
            add("Appareil" to "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
            add("Voix" to "${Recordings.VOICE_NAME}, vitesse ${String.format(Locale.FRANCE, "%.2f", settings.forChild(settings.activeProfileId).speechRate)}×")
            if (voice.engineInfo.value.talkBackActive) add("TalkBack" to "actif")
        }
        val past = if (settings.keepsHistory) history.export(BuildConfig.VERSION_NAME, now) else null
        return withContext(work) { DevReport.of(BuildConfig.VERSION_NAME, about, sounds, drawings, children, past, now) }
    }

    /** Pose le bilan là où une autre application pourra le prendre. Nul s'il n'a pas pu s'écrire : il reste à partager son texte. */
    suspend fun toShare(report: DevReport): File? = withContext(work) {
        runCatching { File(outbox.apply { mkdirs() }, REPORT_FILE_NAME).apply { writeText(report.file) } }.getOrNull()
    }
}

/** En texte simple : un fichier de ce type s'ouvre et s'envoie de partout. */
internal const val REPORT_FILE_NAME = "klemo-bilan.txt"

package com.ivanherboch.klemo

import android.app.Application
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivanherboch.klemo.content.InkReader
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.KlemoDatabase
import com.ivanherboch.klemo.data.Prefs
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.RoomProfileRepository
import com.ivanherboch.klemo.data.RoomProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.data.sync.DataStoreSyncMemory
import com.ivanherboch.klemo.data.sync.Household
import com.ivanherboch.klemo.data.sync.PicturePacks
import com.ivanherboch.klemo.data.sync.PlayServicesAccess
import com.ivanherboch.klemo.data.sync.Sync
import com.ivanherboch.klemo.feature.devtools.DevToolsViewModel
import com.ivanherboch.klemo.feature.drawinglab.Drawing
import com.ivanherboch.klemo.feature.drawinglab.DrawingCatalog
import com.ivanherboch.klemo.feature.drawinglab.DrawingLabViewModel
import com.ivanherboch.klemo.feature.drawinglab.fingerprint
import com.ivanherboch.klemo.feature.exercise.StepSessionViewModel
import com.ivanherboch.klemo.feature.home.ChildHomeViewModel
import com.ivanherboch.klemo.feature.lesson.LessonViewModel
import com.ivanherboch.klemo.feature.parent.ParentDoor
import com.ivanherboch.klemo.feature.parent.ParentViewModel
import com.ivanherboch.klemo.feature.pastgames.PastGamesViewModel
import com.ivanherboch.klemo.feature.rest.LauncherIcon
import com.ivanherboch.klemo.feature.rest.PlayTimeViewModel
import com.ivanherboch.klemo.feature.slate.PatientReader
import com.ivanherboch.klemo.feature.slate.SlateViewModel
import com.ivanherboch.klemo.feature.voicelab.VoiceLabViewModel
import com.ivanherboch.klemo.review.DataStoreReviewStore
import com.ivanherboch.klemo.review.Judgeable
import com.ivanherboch.klemo.review.Judged
import com.ivanherboch.klemo.review.JudgedBench
import com.ivanherboch.klemo.review.ReviewStore
import com.ivanherboch.klemo.review.SharedReviews
import com.ivanherboch.klemo.ui.Feedback
import com.ivanherboch.klemo.ui.Renders
import com.ivanherboch.klemo.ui.prepareLeo
import com.ivanherboch.klemo.ui.prepareOutside
import com.ivanherboch.klemo.ui.preparePlush
import com.ivanherboch.klemo.voice.AndroidVoice
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.Recordings
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceCatalog
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Conteneur de dépendances (injection manuelle, sans framework) : une seule instance de chaque service,
 * créée à la demande. Les ViewModels ne reçoivent que des interfaces.
 */
class AppContainer(context: Context, val scope: CoroutineScope) {
    private val appContext = context.applicationContext
    val db: KlemoDatabase by lazy { KlemoDatabase.create(appContext) }
    val prefs: Prefs by lazy { Prefs(appContext) }
    val settings: SettingsRepository get() = prefs
    private val syncMemory by lazy { DataStoreSyncMemory(appContext) }
    private val household by lazy { Household(db, prefs, syncMemory, SharedReviews { mapOf(soundShelf to reviewStore, DRAWING_SHELF to drawingReviewStore) }, history) }
    val profiles: ProfileRepository by lazy {
        RoomProfileRepository(db) {
            household.forget(it.createdAt)
            history.forget(it)
        }
    }
    val progress: ProgressRepository by lazy { RoomProgressRepository(db) }
    val backup: UserBackup by lazy { UserBackup(household) }
    val history: GameHistory by lazy {
        GameHistory(File(appContext.noBackupFilesDir, "historique"), scope, enabled = { settings.settings.first().keepsHistory }, onCleared = { household.forgetHistory(System.currentTimeMillis()) }) { household.content() }
    }

    /** Les mêmes progrès sur tous les appareils de la famille. */
    val sync: Sync by lazy {
        val device = Settings.Global.getString(appContext.contentResolver, Settings.Global.DEVICE_NAME)?.ifBlank { null } ?: Build.MODEL
        Sync(household, syncMemory, PlayServicesAccess(appContext), settings, device, BuildConfig.VERSION_NAME, scope, pictures = PicturePacks({ db.profiles().all() }, history))
    }
    val updates: AppUpdates by lazy {
        AppUpdates(runCatching { appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName }.getOrNull().orEmpty())
    }
    /** Le lecteur de l'ardoise magique, lu une seule fois. */
    val slateReader = PatientReader { InkReader(appContext.resources.openRawResource(R.raw.ink_reader).use { it.readBytes() }) }
    /** L'icône de Klémo sur l'écran d'accueil du téléphone, qui dort en même temps que Léo. */
    val launcherIcon: LauncherIcon by lazy { LauncherIcon(appContext, profiles, settings, scope) }
    /** Repose la question parentale à qui revient après une absence. */
    val parentDoor = ParentDoor()
    private val voiceLazy = lazy { AndroidVoice(appContext) }
    val voice: Voice get() = voiceLazy.value
    /** Les avis donnés sur une autre voix, rangés sous son nom, ne disent rien de celle-ci. */
    private val soundShelf = "reviews_${Recordings.VOICE_NAME.lowercase()}"
    val reviewStore: ReviewStore by lazy { DataStoreReviewStore(appContext, scope, soundShelf) }

    /** Ce que le banc d'écoute propose de juger en premier. */
    fun doubtfulSounds(): List<String> = appContext.assets.open(Recordings.DOUBTFUL_FILE).bufferedReader().use { it.readLines() }

    val drawingReviewStore: ReviewStore by lazy { DataStoreReviewStore(appContext, scope, DRAWING_SHELF) }

    /** Tous les dessins à juger. À demander hors du fil de l'écran : leurs empreintes se relèvent dans les fichiers. */
    val drawings: List<Drawing> by lazy { DrawingCatalog.of(appContext.resources::fingerprint) }

    /** Tout ce qui se juge aux deux bancs, et ce qu'on en a dit. */
    val soundBench: Flow<JudgedBench<BenchSound>> = benchOf({ reviewStore }) { BenchSound.of(VoiceCatalog.all, voice::print) }
    val drawingBench: Flow<JudgedBench<Drawing>> = benchOf({ drawingReviewStore }) { drawings }

    private fun <T : Judgeable> benchOf(store: () -> ReviewStore, things: () -> List<T>): Flow<JudgedBench<T>> = flow {
        val all = things()
        emitAll(store().saved.map { JudgedBench(all, Judged.of(all, it).reviews) })
    }.flowOn(Dispatchers.Default)

    /** Où se pose le bilan que l'on partage. Il n'y reste que le temps de l'envoyer : Klémo le retire au prochain démarrage. */
    val outbox = File(appContext.cacheDir, "share")

    private val feedbackLazy = lazy { Feedback(appContext) }
    val feedback: Feedback by feedbackLazy

    /**
     * Pendant que l'écran s'installe : ouvre la base et les réglages, que l'accueil attend, et prépare Léo et son paysage. Puis compose une séance pour rien : la première
     * charge tout le contenu, et le premier appui sur « Jouer » n'a pas à l'attendre.
     */
    fun warmUp() {
        scope.launch(Dispatchers.IO) {
            profiles.profiles.first()
            settings.settings.first()
            household.tidy(System.currentTimeMillis())
            history.tidy(db.profiles().all(), System.currentTimeMillis())
            outbox.deleteRecursively()
        }
        scope.launch { prepareOutside() }
        scope.launch {
            prepareLeo()
            preparePlush()
            StepGenerator.buildSession(step = 1, mode = SessionMode.GUIDED, sessionMinutes = 7, graphemeStates = emptyMap(), nowMs = System.currentTimeMillis())
        }
    }

    fun release() {
        if (voiceLazy.isInitialized()) voiceLazy.value.close()
        if (feedbackLazy.isInitialized()) feedbackLazy.value.close()
    }
}

private const val DRAWING_SHELF = "reviews_dessins"

class KlemoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Renders.open(resources)
    }

    val container by lazy { AppContainer(this, CoroutineScope(SupervisorJob() + Dispatchers.Default)) }
}

/** Fabrique unique des ViewModels de Klémo, alimentée par l'[AppContainer]. */
object KlemoViewModels {
    private fun CreationExtras.container(): AppContainer =
        (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KlemoApp).container

    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = container()
            ChildHomeViewModel(c.profiles, c.progress, c.settings, c.voice)
        }
        initializer {
            val c = container()
            ParentViewModel(c.profiles, c.progress, c.settings, c.voice, c.updates, homeDropsIcons = c.launcherIcon::homeDropsIcons, work = Dispatchers.Default)
        }
        initializer {
            val c = container()
            VoiceLabViewModel(c.voice, c.reviewStore, c.settings, doubtful = c::doubtfulSounds)
        }
        initializer {
            val c = container()
            DrawingLabViewModel(c.drawingReviewStore, drawings = c::drawings)
        }
        initializer {
            val c = container()
            PastGamesViewModel(c.profiles, c.settings, c.history)
        }
        initializer {
            val c = container()
            DevToolsViewModel(c.profiles, c.settings, c.history, c.soundBench, c.drawingBench, c.voice, c.outbox)
        }
        initializer {
            val c = container()
            StepSessionViewModel(c.profiles, c.progress, c.settings, c.voice, c.slateReader, work = Dispatchers.Default, history = c.history)
        }
        initializer {
            val c = container()
            LessonViewModel(c.profiles, c.settings, c.voice)
        }
        initializer {
            val c = container()
            SlateViewModel(c.profiles, c.settings, c.voice, c.slateReader)
        }
        initializer {
            val c = container()
            PlayTimeViewModel(c.profiles, c.settings, c.voice)
        }
    }
}

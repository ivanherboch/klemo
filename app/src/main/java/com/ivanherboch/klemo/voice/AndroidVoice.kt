package com.ivanherboch.klemo.voice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaDataSource
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import java.io.Closeable
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.util.concurrent.FutureTask
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Implémentation Android de [Voice] :
 * - Tout ce que Léo dit est enregistré d'avance avec la voix Alice ([Recordings]) et joué par [MediaPlayer], comme les bruits de `res/raw`.
 * - La synthèse vocale de l'appareil, strictement hors-ligne, ne démarre que pour ce qu'Alice n'a pas enregistré : un prénom rare.
 * - Quand TalkBack est actif, la voix pédagogique reste active mais démarre après un court délai
 *   (250 ms) avec focus audio transitoire (`MAY_DUCK`) pour ne pas parler par-dessus le lecteur d'écran.
 * - Détecte en continu le volume multimédia à zéro et l'état de TalkBack.
 *
 * Tout se passe sur le fil principal : le moteur vocal répond sur le sien, ses réponses y sont ramenées.
 */
class AndroidVoice(context: Context) : Voice, Closeable {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val a11y = appContext.getSystemService(AccessibilityManager::class.java)
    private val audioManager = appContext.getSystemService(AudioManager::class.java)

    /** Se lit en arrière-plan dès l'ouverture : le bonjour de Léo n'a pas à l'attendre. */
    private val recordings = FutureTask { appContext.assets.openRecordings() }.also { thread(name = "enregistrements", block = it::run) }

    private val _engineInfo = MutableStateFlow(readEnvironment())
    override val engineInfo: StateFlow<VoiceEngineInfo> = _engineInfo.asStateFlow()

    private val _speaking = MutableStateFlow(false)
    override val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    private val _activeItemId = MutableStateFlow<String?>(null)
    override val activeItemId: StateFlow<String?> = _activeItemId.asStateFlow()

    private val _lastSource = MutableStateFlow(VoiceSource.NONE)
    override val lastSource: StateFlow<VoiceSource> = _lastSource.asStateFlow()

    private val _speechRate = MutableStateFlow(Voice.DEFAULT_SPEECH_RATE)
    override val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val audioAttrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val focusRequest: AudioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(audioAttrs)
        .setOnAudioFocusChangeListener { }
        .build()

    /** Numéro de la lecture en cours : une réponse qui en porte un autre arrive trop tard et ne compte plus. */
    private var current = 0
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var pendingTts: Pair<Int, String>? = null
    private var delayedStart: Runnable? = null

    /** La dernière phrase redonnée à un moteur neuf : une seule fois, pour ne pas tourner en rond. */
    private var retried = 0
    private var volumeReceiverRegistered = false

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshEnvironmentOnly()
        }
    }

    private val listener = object : UtteranceProgressListener() {
        private fun finished(id: String?) {
            mainHandler.post { if (id == current.toString()) finishPlayback() }
        }
        override fun onStart(id: String?) = Unit
        override fun onDone(id: String?) = finished(id)
        @Deprecated("Remplacé par onError(String, Int)", ReplaceWith("finished(id)"))
        override fun onError(id: String?) = finished(id)
        override fun onError(id: String?, errorCode: Int) = finished(id)
        override fun onStop(id: String?, interrupted: Boolean) = finished(id)
    }

    init {
        registerVolumeReceiver()
    }

    private fun registerVolumeReceiver() {
        if (volumeReceiverRegistered) return
        runCatching {
            val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
            ContextCompat.registerReceiver(appContext, volumeReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            volumeReceiverRegistered = true
        }
    }

    private fun readEnvironment(existing: VoiceEngineInfo = VoiceEngineInfo()): VoiceEngineInfo {
        val vol = runCatching { audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrNull()
        val tb = runCatching { a11y?.isTouchExplorationEnabled == true }.getOrDefault(false)
        return existing.copy(
            mediaVolumeZero = vol == 0,
            talkBackActive = tb,
        )
    }

    private fun refreshEnvironmentOnly() {
        _engineInfo.update { readEnvironment(it) }
    }

    override fun prepare() {
        registerVolumeReceiver()
        refreshEnvironmentOnly()
    }

    private fun startEngine() {
        if (_engineInfo.value.offlineFrenchAvailable == false) shutdownEngine()
        if (tts == null) {
            tts = runCatching {
                TextToSpeech(appContext, ::onInit).also { it.setOnUtteranceProgressListener(listener) }
            }.getOrElse {
                onInit(TextToSpeech.ERROR)
                null
            }
        }
    }

    /** Ferme le moteur vocal ; ses voix redeviennent inconnues jusqu'à la réponse du prochain. */
    private fun shutdownEngine() {
        runCatching { tts?.shutdown() }
        tts = null
        _engineInfo.update { it.copy(offlineFrenchAvailable = null, voiceName = null) }
    }

    private fun restartEngine() {
        shutdownEngine()
        startEngine()
    }

    override fun refreshStatus() {
        refreshEnvironmentOnly()
        val engine = tts
        when {
            // Personne n'en a eu besoin jusqu'ici.
            engine == null && _engineInfo.value.offlineFrenchAvailable == null -> Unit
            engine == null || _engineInfo.value.offlineFrenchAvailable == false -> startEngine()
            // Le moteur démarre encore : lui demander ses voix maintenant ferait croire qu'il n'en a pas.
            _engineInfo.value.offlineFrenchAvailable == null -> Unit
            // Il ne répond plus : Android l'a arrêté ou mis à jour. Ses voix sont toujours là, c'est lui qu'il faut relancer.
            runCatching { engine.voices }.getOrNull() == null -> restartEngine()
            else -> inspectVoices(engine)
        }
    }

    /** Réponse du moteur vocal ; sans moteur sur l'appareil, elle arrive avant même que [tts] ne soit connu. */
    private fun onInit(status: Int) {
        val engine = tts?.takeIf { status == TextToSpeech.SUCCESS }
        if (engine == null) {
            _engineInfo.update { it.copy(offlineFrenchAvailable = false) }
        } else {
            inspectVoices(engine)
        }
        val (token, spoken) = pendingTts ?: return
        pendingTts = null
        when {
            token != current -> Unit
            engine != null && _engineInfo.value.offlineFrenchAvailable == true -> speakWithEngine(engine, token, spoken)
            else -> finishPlayback()
        }
    }

    private fun inspectVoices(engine: TextToSpeech) {
        // Certains moteurs lèvent une exception en listant leurs voix : traité comme aucune voix disponible.
        val offlineFr = runCatching { engine.voices }.getOrNull().orEmpty()
            .filter { it.locale.language == "fr" && !it.isNetworkConnectionRequired && "notInstalled" !in it.features }
            .sortedWith(compareBy({ it.locale.country != "FR" }, { -it.quality }))
        val selected = offlineFr.firstOrNull()
        if (selected != null) {
            runCatching { engine.voice = selected }
        }
        _engineInfo.update { readEnvironment(it.copy(offlineFrenchAvailable = selected != null, voiceName = selected?.name)) }
    }

    override fun knows(name: String): Boolean = recordings.get().has("$name !")

    override fun unmute() {
        val am = audioManager ?: return
        runCatching {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val gentle = (max * UNMUTE_FRACTION).toInt().coerceAtLeast(1)
            // Affiche aussi le curseur Android : l'adulte voit ce qui change et peut ajuster.
            am.setStreamVolume(AudioManager.STREAM_MUSIC, gentle, AudioManager.FLAG_SHOW_UI)
        }
        refreshEnvironmentOnly()
    }

    override fun setSpeechRate(rate: Float) {
        _speechRate.value = rate.coerceIn(0.5f, 1.5f)
    }

    override fun play(item: VoiceItem, mode: PlaybackMode) {
        stopInternal()
        refreshEnvironmentOnly()
        val token = current
        val start: () -> Unit
        when (mode) {
            PlaybackMode.NOISE -> {
                val noise = NOISE_RES[item.clipKey]
                _lastSource.value = if (noise != null) VoiceSource.NOISE else VoiceSource.NONE
                if (noise == null) return
                start = { playNoise(token, noise) }
            }
            PlaybackMode.SPEECH -> {
                val sound = recordings.get().sound(item.spoken)
                _lastSource.value = if (sound != null) VoiceSource.ALICE else VoiceSource.DEVICE
                start = { if (sound != null) playSpeech(token, sound, item.spoken) else startTts(token, item.spoken) }
            }
        }
        _activeItemId.value = item.id
        _speaking.value = true

        if (_engineInfo.value.talkBackActive) {
            // Laisse TalkBack finir l'amorce de son annonce sans couper la voix pédagogique.
            val delayed = Runnable { if (token == current) start() }
            delayedStart = delayed
            mainHandler.postDelayed(delayed, TALKBACK_DELAY_MS)
        } else {
            start()
        }
    }

    private fun playNoise(token: Int, noise: Int) = playWith(token, onFailure = ::finishPlayback) { player ->
        appContext.resources.openRawResourceFd(noise).use { player.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
    }

    /** Si l'appareil ne sait pas lire l'enregistrement, sa propre voix prend le relais : l'enfant entend toujours la consigne. */
    private fun playSpeech(token: Int, sound: ByteArray, spoken: String) =
        playWith(token, speed = _speechRate.value / Voice.DEFAULT_SPEECH_RATE, onFailure = { startTts(token, spoken) }) { it.setDataSource(SoundInMemory(sound)) }

    private fun playWith(token: Int, speed: Float = 1f, onFailure: () -> Unit, open: (MediaPlayer) -> Unit) {
        val failed = {
            if (token == current) {
                releasePlayer()
                onFailure()
            }
        }
        requestFocus()
        try {
            val player = MediaPlayer()
            mediaPlayer = player
            player.setAudioAttributes(audioAttrs)
            open(player)
            player.setOnCompletionListener {
                if (token == current) finishPlayback()
            }
            player.setOnErrorListener { _, _, _ ->
                failed()
                true
            }
            player.prepare()
            // Plus lent ou plus vite, la voix garde sa hauteur ; un appareil qui ne sait pas le faire parle à la vitesse normale.
            if (speed != 1f) runCatching { player.playbackParams = PlaybackParams().setSpeed(speed) }
            player.start()
        } catch (_: Exception) {
            failed()
        }
    }

    private fun startTts(token: Int, spoken: String) {
        val engine = tts
        val ready = _engineInfo.value.offlineFrenchAvailable
        if (ready == false) {
            finishPlayback()
            return
        }
        if (engine == null || ready == null) {
            pendingTts = token to spoken
            if (engine == null) startEngine()
        } else {
            speakWithEngine(engine, token, spoken)
        }
    }

    private fun speakWithEngine(engine: TextToSpeech, token: Int, spoken: String) {
        requestFocus()
        runCatching { engine.setSpeechRate(_speechRate.value) }
        val result = runCatching {
            engine.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, token.toString())
        }.getOrDefault(TextToSpeech.ERROR)
        when {
            result != TextToSpeech.ERROR -> Unit
            retried == token -> finishPlayback()
            else -> {
                // Android arrête parfois le moteur vocal sans prévenir : un neuf dira la phrase.
                retried = token
                pendingTts = token to spoken
                restartEngine()
            }
        }
    }

    private fun requestFocus() {
        runCatching { audioManager?.requestAudioFocus(focusRequest) }
    }

    private fun abandonFocus() {
        runCatching { audioManager?.abandonAudioFocusRequest(focusRequest) }
    }

    private fun finishPlayback() {
        releasePlayer()
        abandonFocus()
        _speaking.value = false
        _activeItemId.value = null
    }

    private fun releasePlayer() {
        val p = mediaPlayer
        mediaPlayer = null
        if (p != null) {
            runCatching { if (p.isPlaying) p.stop() }
            runCatching { p.release() }
        }
    }

    private fun stopInternal() {
        delayedStart?.let { mainHandler.removeCallbacks(it) }
        delayedStart = null
        pendingTts = null
        current++
        releasePlayer()
        runCatching { tts?.stop() }
        abandonFocus()
        _speaking.value = false
        _activeItemId.value = null
    }

    override fun stop() = stopInternal()

    override fun close() {
        stopInternal()
        if (volumeReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(volumeReceiver) }
            volumeReceiverRegistered = false
        }
        shutdownEngine()
    }

    companion object {
        private const val TALKBACK_DELAY_MS = 250L

        /** Volume rétabli depuis le bouton corail : audible, sans surprendre. */
        private const val UNMUTE_FRACTION = 0.4f

        /** Ouvre l'écran Android d'installation d'une voix TTS (repli sur les réglages de synthèse). */
        fun openInstallFrenchVoice(context: Context): Boolean {
            val install = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(install) }.isSuccess) return true
            val settings = Intent("com.android.settings.TTS_SETTINGS")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching { context.startActivity(settings) }.isSuccess
        }
    }
}

/** Les enregistrements d'Alice : la liste des textes se lit une fois, les sons à la demande, dans le fichier resté dans l'APK. */
private fun AssetManager.openRecordings(): Recordings {
    val index = open(Recordings.INDEX_FILE).bufferedReader().useLines(Recordings::parseIndex)
    val sounds = openFd(Recordings.SOUNDS_FILE)
    val channel = FileInputStream(sounds.fileDescriptor).channel
    return Recordings(index) { recording ->
        val bytes = ByteBuffer.allocate(recording.size)
        while (bytes.hasRemaining()) if (channel.read(bytes, sounds.startOffset + recording.start + bytes.position()) < 0) break
        bytes.array()
    }
}

/** Un son déjà en mémoire, que le lecteur d'Android lit comme un fichier. */
private class SoundInMemory(private val bytes: ByteArray) : MediaDataSource() {
    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (position >= bytes.size) return -1
        val count = minOf(size.toLong(), bytes.size - position).toInt()
        bytes.copyInto(buffer, offset, position.toInt(), position.toInt() + count)
        return count
    }

    override fun getSize(): Long = bytes.size.toLong()

    override fun close() = Unit
}

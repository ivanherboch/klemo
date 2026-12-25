package com.ivanherboch.klemo.voice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import java.io.Closeable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Implémentation Android de [Voice] :
 * - Clips embarqués (`res/raw`, et `assets/voix` pour les voix à comparer) joués par [MediaPlayer].
 * - Synthèse vocale Android strictement hors-ligne (voix française locale uniquement).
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
    private var pendingTts: Triple<Int, VoiceItem, String>? = null
    private var pendingTtsMode: PlaybackMode = PlaybackMode.TTS_PLAIN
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
        _engineInfo.update { it.copy(offlineFrenchAvailable = null, voiceName = null, offlineFrenchVoicesCount = 0) }
    }

    private fun restartEngine() {
        shutdownEngine()
        prepare()
    }

    override fun refreshStatus() {
        refreshEnvironmentOnly()
        val engine = tts
        when {
            engine == null || _engineInfo.value.offlineFrenchAvailable == false -> prepare()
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
            _engineInfo.update { it.copy(offlineFrenchAvailable = false, enginePackage = runCatching { tts?.defaultEngine }.getOrNull()) }
        } else {
            inspectVoices(engine)
        }
        val (token, item, spoken) = pendingTts ?: return
        pendingTts = null
        when {
            token != current -> Unit
            engine != null && _engineInfo.value.offlineFrenchAvailable == true -> speakWithEngine(engine, token, item, spoken, pendingTtsMode)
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
        val enginePkg = runCatching { engine.defaultEngine }.getOrNull()
        _engineInfo.update {
            readEnvironment(
                it.copy(
                    offlineFrenchAvailable = selected != null,
                    voiceName = selected?.name,
                    enginePackage = enginePkg,
                    offlineFrenchVoicesCount = offlineFr.size,
                ),
            )
        }
    }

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

    override fun play(item: VoiceItem, mode: PlaybackMode, spokenOverride: String?) {
        stopInternal()
        refreshEnvironmentOnly()
        val token = current
        val effectiveSpoken = spokenOverride?.takeIf { it.isNotBlank() } ?: item.spoken
        val clip = item.clipKey?.let(::clipNamed)

        val targetSource = when (mode) {
            PlaybackMode.AUTO -> if (clip != null) VoiceSource.CLIP else VoiceSource.TTS_PLAIN
            PlaybackMode.CLIP_ONLY -> if (clip != null) VoiceSource.CLIP else VoiceSource.NONE
            PlaybackMode.TTS_PLAIN -> VoiceSource.TTS_PLAIN
            PlaybackMode.TTS_SSML -> if (!item.ipa.isNullOrBlank()) VoiceSource.TTS_SSML else VoiceSource.TTS_PLAIN
        }

        if (targetSource == VoiceSource.NONE) {
            _lastSource.value = VoiceSource.NONE
            return
        }

        _activeItemId.value = item.id
        _lastSource.value = targetSource
        _speaking.value = true

        val startAction = Runnable {
            if (token != current) return@Runnable
            when (targetSource) {
                VoiceSource.CLIP -> playClip(token, clip!!)
                VoiceSource.TTS_PLAIN -> startTts(token, item, effectiveSpoken, PlaybackMode.TTS_PLAIN)
                VoiceSource.TTS_SSML -> startTts(token, item, effectiveSpoken, PlaybackMode.TTS_SSML)
                VoiceSource.NONE -> finishPlayback()
            }
        }

        if (_engineInfo.value.talkBackActive) {
            // Laisse TalkBack finir l'amorce de son annonce sans couper la voix pédagogique.
            delayedStart = startAction
            mainHandler.postDelayed(startAction, TALKBACK_DELAY_MS)
        } else {
            startAction.run()
        }
    }

    /** De quoi ouvrir le clip [key], ou null s'il n'existe pas. */
    private fun clipNamed(key: String): (() -> AssetFileDescriptor?)? {
        val resId = CLIP_RES[key] ?: NOISE_RES[key]
        return when {
            resId != null -> { -> appContext.resources.openRawResourceFd(resId) }
            key.startsWith(SAMPLE_FOLDER) -> { -> appContext.assets.openFd("$key.ogg") }
            else -> null
        }
    }

    private fun playClip(token: Int, open: () -> AssetFileDescriptor?) {
        requestFocus()
        try {
            val afd = open() ?: run {
                finishPlayback()
                return
            }
            val player = MediaPlayer()
            mediaPlayer = player
            player.setAudioAttributes(audioAttrs)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            player.setOnCompletionListener {
                if (token == current) finishPlayback()
            }
            player.setOnErrorListener { _, _, _ ->
                if (token == current) finishPlayback()
                true
            }
            player.prepare()
            player.start()
        } catch (_: Exception) {
            if (token == current) finishPlayback()
        }
    }

    private fun startTts(token: Int, item: VoiceItem, spoken: String, mode: PlaybackMode) {
        val engine = tts
        val ready = _engineInfo.value.offlineFrenchAvailable
        if (ready == false) {
            finishPlayback()
            return
        }
        if (engine == null || ready == null) {
            pendingTts = Triple(token, item, spoken)
            pendingTtsMode = mode
            prepare()
        } else {
            speakWithEngine(engine, token, item, spoken, mode)
        }
    }

    private fun speakWithEngine(
        engine: TextToSpeech,
        token: Int,
        item: VoiceItem,
        spoken: String,
        mode: PlaybackMode,
    ) {
        requestFocus()
        runCatching { engine.setSpeechRate(_speechRate.value) }
        val payload = if (mode == PlaybackMode.TTS_SSML && !item.ipa.isNullOrBlank()) {
            Voice.buildSsml(item.ipa, spoken)
        } else {
            spoken
        }
        val result = runCatching {
            engine.speak(payload, TextToSpeech.QUEUE_FLUSH, null, token.toString())
        }.getOrDefault(TextToSpeech.ERROR)
        when {
            result != TextToSpeech.ERROR -> Unit
            retried == token -> finishPlayback()
            else -> {
                // Android arrête parfois le moteur vocal sans prévenir : un neuf dira la phrase, sinon Léo resterait muet jusqu'à la fin de la séance.
                retried = token
                pendingTts = Triple(token, item, spoken)
                pendingTtsMode = mode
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

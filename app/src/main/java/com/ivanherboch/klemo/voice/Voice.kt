package com.ivanherboch.klemo.voice

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Catégorie d'élément écouté dans Klémo. */
enum class VoiceCategory(val label: String) {
    SOUND("Lettres et sons"),
    SYLLABLE("Syllabes"),
    WORD("Mots"),
}

/** Ce qu'on demande d'entendre. */
enum class PlaybackMode {
    /** Léo dit [VoiceItem.spoken]. */
    SPEECH,

    /** Un bruit enregistré, [VoiceItem.clipKey] : jamais remplacé par la voix, qui donnerait la réponse. */
    NOISE,
}

/** D'où vient ce qu'on entend. */
enum class VoiceSource(val label: String) {
    RECORDED(Recordings.VOICE_NAME),
    DEVICE("Voix de l'appareil"),
    NOISE("Bruit enregistré"),
    NONE("Aucun"),
}

/**
 * Élément vocal de Klémo. [written] (ce qui est affiché) et [spoken] (ce que Léo dit) sont séparés : « lo » se dit « lot », « pull » se dit « pule ».
 * [spoken] sert aussi à retrouver l'enregistrement.
 */
data class VoiceItem(
    val id: String,
    val category: VoiceCategory,
    val written: String,
    val spoken: String,
    val clipKey: String? = null,
    val note: String = "",
)

/** Le son de l'appareil, et sa propre voix, qui ne sert plus qu'aux prénoms jamais enregistrés. */
data class VoiceEngineInfo(
    /** Voix française hors-ligne disponible : null tant qu'on n'en a pas eu besoin, ou que le moteur n'a pas répondu. */
    val offlineFrenchAvailable: Boolean? = null,
    val voiceName: String? = null,
    val mediaVolumeZero: Boolean = false,
    val talkBackActive: Boolean = false,
)

/** La voix de Léo (sans dépendance Android) : ses phrases, enregistrées d'avance ([Recordings]), et les bruits à reconnaître. */
interface Voice {
    val engineInfo: StateFlow<VoiceEngineInfo>
    val speaking: StateFlow<Boolean>
    val activeItemId: StateFlow<String?>
    val lastSource: StateFlow<VoiceSource>
    val speechRate: StateFlow<Float>

    /** Prépare la voix sans rien prononcer. */
    fun prepare()

    /** Revérifie le volume multimédia, TalkBack et, si elle sert, la voix de l'appareil. */
    fun refreshStatus()

    /** Vrai si le prénom [name] est enregistré ; sinon, c'est la voix de l'appareil qui le dit. */
    fun knows(name: String): Boolean = true

    /** Règle la vitesse de parole ; à [DEFAULT_SPEECH_RATE], elle parle comme elle a été enregistrée. */
    fun setSpeechRate(rate: Float)

    fun play(item: VoiceItem, mode: PlaybackMode = PlaybackMode.SPEECH)

    /** Interrompt immédiatement toute lecture en cours (voix, bruit ou attente TalkBack). */
    fun stop()

    /** Remet un volume doux quand le son du média est à zéro (appui sur le bouton corail). Sans effet par défaut. */
    fun unmute() = Unit

    /** Dit [text]. */
    fun speakInstruction(text: String, id: String = "instruction") = play(VoiceItem(id = id, category = VoiceCategory.WORD, written = text, spoken = text))

    /** Attend la fin de la lecture en cours, au plus [atMostMs] par sécurité. */
    suspend fun awaitIdle(atMostMs: Long = 15_000L) {
        withTimeoutOrNull(atMostMs) { speaking.first { !it } }
    }

    companion object {
        const val DEFAULT_SPEECH_RATE = 0.85f
        val SPEECH_RATES = listOf(0.70f, 0.85f, 1.00f, 1.15f)
    }
}

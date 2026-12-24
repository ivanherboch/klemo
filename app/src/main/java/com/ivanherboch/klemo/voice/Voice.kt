package com.ivanherboch.klemo.voice

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Catégorie d'élément écouté dans Klémo. */
enum class VoiceCategory(val label: String) {
    SOUND("Sons"),
    SYLLABLE("Syllabes"),
    WORD("Mots"),
}

/** Mode de lecture demandé (permet de comparer clip, TTS texte et SSML/IPA). */
enum class PlaybackMode(val label: String) {
    /** Clip embarqué s'il existe, sinon TTS texte. */
    AUTO("Auto"),
    /** Force le clip embarqué (aucun repli TTS). */
    CLIP_ONLY("Clip"),
    /** Force la synthèse vocale Android sur le texte [VoiceItem.spoken]. */
    TTS_PLAIN("TTS"),
    /** Force la synthèse vocale Android avec balises SSML/IPA si [VoiceItem.ipa] est renseigné. */
    TTS_SSML("SSML/IPA"),
}

/** Source audio réellement utilisée pour la dernière lecture. */
enum class VoiceSource(val label: String) {
    CLIP("Clip embarqué"),
    TTS_PLAIN("TTS texte"),
    TTS_SSML("TTS SSML/IPA"),
    NONE("Aucun"),
}

/**
 * Élément vocal de Klémo. [written] (ce qui est affiché) et [spoken] (ce qui est envoyé au TTS)
 * sont stockés séparément pour corriger la prononciation sans altérer l'orthographe.
 */
data class VoiceItem(
    val id: String,
    val category: VoiceCategory,
    val written: String,
    val spoken: String,
    val ipa: String? = null,
    val clipKey: String? = null,
    val note: String = "",
    /** Autres textes à essayer d'un appui dans le banc d'écoute, quand aucun n'a encore convaincu à l'oreille. */
    val variants: List<String> = emptyList(),
)

/** État du moteur vocal et de l'environnement sonore de l'appareil. */
data class VoiceEngineInfo(
    /** Voix française hors-ligne disponible : null tant que le moteur n'a pas répondu. */
    val offlineFrenchAvailable: Boolean? = null,
    val voiceName: String? = null,
    val enginePackage: String? = null,
    val offlineFrenchVoicesCount: Int = 0,
    val mediaVolumeZero: Boolean = false,
    val talkBackActive: Boolean = false,
)

/**
 * Interface unique de lecture vocale de Klémo (sans dépendance Android).
 * Combine deux sources : clip audio embarqué (prioritaire en mode [PlaybackMode.AUTO]) ou TTS hors-ligne.
 */
interface Voice {
    val engineInfo: StateFlow<VoiceEngineInfo>
    val speaking: StateFlow<Boolean>
    val activeItemId: StateFlow<String?>
    val lastSource: StateFlow<VoiceSource>
    val speechRate: StateFlow<Float>

    /** Démarre le moteur vocal et met à jour [engineInfo] sans rien prononcer. */
    fun prepare()

    /** Revérifie l'état du volume multimédia, de TalkBack et des voix installées. */
    fun refreshStatus()

    /** Règle la vitesse de parole TTS (0,85 par défaut : légèrement ralenti pour les enfants). */
    fun setSpeechRate(rate: Float)

    /** Lit [item] selon [mode]. [spokenOverride] permet de tester une correction sans modifier le catalogue. */
    fun play(
        item: VoiceItem,
        mode: PlaybackMode = PlaybackMode.AUTO,
        spokenOverride: String? = null,
    )

    /** Interrompt immédiatement toute lecture en cours (clip, TTS ou attente TalkBack). */
    fun stop()

    /** Remet un volume doux quand le son du média est à zéro (appui sur le bouton corail). Sans effet par défaut. */
    fun unmute() = Unit

    /** Lit une consigne ou un mot libre par synthèse vocale hors-ligne (sans clip). */
    fun speakInstruction(text: String, id: String = "instruction") {
        play(VoiceItem(id = id, category = VoiceCategory.WORD, written = text, spoken = text), PlaybackMode.TTS_PLAIN, text)
    }

    /** Attend la fin de la lecture en cours, au plus [atMostMs] par sécurité. */
    suspend fun awaitIdle(atMostMs: Long = 15_000L) {
        withTimeoutOrNull(atMostMs) { speaking.first { !it } }
    }

    companion object {
        const val DEFAULT_SPEECH_RATE = 0.85f
        val SPEECH_RATES = listOf(0.70f, 0.85f, 1.00f, 1.15f)

        /** Échappe les caractères spéciaux XML pour intégration sûre dans un document SSML. */
        fun escapeXml(text: String): String = buildString(text.length + 8) {
            for (ch in text) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")
                    else -> append(ch)
                }
            }
        }

        /** Construit une balise SSML `<phoneme alphabet="ipa">` compatible avec les moteurs qui la gèrent. */
        fun buildSsml(ipa: String, fallbackText: String): String =
            """<speak><phoneme alphabet="ipa" ph="${escapeXml(ipa)}">${escapeXml(fallbackText)}</phoneme></speak>"""
    }
}

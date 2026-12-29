package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.Noise
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Le son de l'appareil, et sa propre voix, qui ne sert plus qu'aux prénoms jamais enregistrés. */
data class VoiceEngineInfo(
    /** Voix française hors-ligne disponible : null tant qu'on n'en a pas eu besoin, ou que le moteur n'a pas répondu. */
    val offlineFrenchAvailable: Boolean? = null,
    val voiceName: String? = null,
    val mediaVolumeZero: Boolean = false,
    val talkBackActive: Boolean = false,
)

/** Ce qu'on entend en ce moment, une phrase ou un bruit, et où on en est : de quoi faire bouger Léo en même temps que le son. */
class Playing(val lips: Lips? = null, val noise: Noise? = null, private val clock: () -> Long) {
    /** Le temps écoulé dans le son, en millisecondes. */
    val elapsedMs: Long get() = clock()
}

/** La voix de Léo (sans dépendance Android) : ses phrases, enregistrées d'avance ([Recordings]), et les bruits à reconnaître. */
interface Voice {
    val engineInfo: StateFlow<VoiceEngineInfo>
    val speaking: StateFlow<Boolean>

    /** Ce qui s'entend vraiment, du premier au dernier instant du son ; [speaking], lui, est vrai dès qu'on l'a demandé. */
    val playing: StateFlow<Playing?> get() = SILENCE

    /** Prépare la voix sans rien prononcer. */
    fun prepare()

    /** Revérifie le volume multimédia, TalkBack et, si elle sert, la voix de l'appareil. */
    fun refreshStatus()

    /** Vrai si le prénom [name] est enregistré ; sinon, c'est la voix de l'appareil qui le dit. */
    fun knows(name: String): Boolean = true

    /** L'empreinte de l'enregistrement de [text] : elle change quand il est refait. Null s'il n'y en a pas. */
    fun print(text: String): Int? = null

    /** Règle la vitesse de parole ; à [DEFAULT_SPEECH_RATE], elle parle comme elle a été enregistrée. */
    fun setSpeechRate(rate: Float)

    /** Le silence que Léo ajoute entre deux phrases, pour l'enfant qui a besoin de plus de temps ([COMFORT_BREATH_MS]). Pas entre les syllabes : elles doivent se fondre. */
    var breathMs: Long

    /** Dit [text] à la place de ce qu'on entendait. C'est aussi ce texte qui retrouve l'enregistrement. */
    fun say(text: String)

    /** Fait entendre [noise] à la place de ce qu'on entendait. Jamais remplacé par la voix, qui donnerait la réponse. */
    fun play(noise: Noise)

    /** Interrompt immédiatement toute lecture en cours (voix, bruit ou attente TalkBack). */
    fun stop()

    /** Remet un volume doux quand le son du média est à zéro (appui sur le bouton corail). Sans effet par défaut. */
    fun unmute() = Unit

    /** Attend la fin de la lecture en cours, au plus [atMostMs] par sécurité. */
    suspend fun awaitIdle(atMostMs: Long = LONGEST_SPEECH_MS) {
        if (speaking.value) withTimeoutOrNull(atMostMs) { speaking.first { !it } }
    }

    companion object {
        private val SILENCE = MutableStateFlow<Playing?>(null)

        /** Aucune phrase de Léo ne dure plus longtemps. */
        const val LONGEST_SPEECH_MS = 15_000L
        const val COMFORT_BREATH_MS = 300L
        const val DEFAULT_SPEECH_RATE = 0.85f
        val SPEECH_RATES = listOf(0.70f, 0.85f, 1.00f, 1.15f)
    }
}

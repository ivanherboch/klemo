package com.ivanherboch.klemo.feature.slate

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.InkSign
import com.ivanherboch.klemo.content.NameLetter
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SlateReading
import com.ivanherboch.klemo.content.nameToWrite
import com.ivanherboch.klemo.content.spoken
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.voice.Again
import com.ivanherboch.klemo.voice.Echo
import com.ivanherboch.klemo.voice.Voice
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class SlateUiState(
    /** Les lettres du prénom, une par case ; ou la seule lettre venue de l'abécédaire ([single]). */
    val name: List<NameLetter> = emptyList(),
    val single: Boolean = false,
    /** L'écriture de l'enfant, dans les premières cases. */
    val written: List<Ink> = emptyList(),
    /** Ce que Léo vient de lire ; nul dès que l'enfant réécrit. */
    val read: SlateReading? = null,
    /** Change chaque fois que l'encre s'en va : Léo l'a lue, ou l'ardoise est à refaire. */
    val page: Int = 0,
    /** Change chaque fois que Léo montre comment s'écrit la prochaine lettre. */
    val shows: Int = 0,
    val speaking: Boolean = false,
    val mediaVolumeZero: Boolean = false,
) {
    /** La prochaine lettre du prénom. */
    val next: NameLetter? get() = name.getOrNull(written.size)
    val nextSign: InkSign? get() = next?.let { InkSign.Letter(it.letter) }
    val nameDone: Boolean get() = name.isNotEmpty() && next == null
}

/**
 * L'ardoise magique : l'enfant écrit une lettre ou un chiffre, ou dessine une forme, sans modèle dessous ni bouton à toucher, et Léo lit dès qu'il s'arrête.
 * Les lettres de son prénom vont se ranger dans leurs cases, de gauche à droite. Rien n'est jamais « faux », et rien n'est enregistré.
 */
class SlateViewModel(
    profileRepo: ProfileRepository,
    settingsRepo: SettingsRepository,
    private val voice: Voice,
    private val reader: PatientReader,
    clockMs: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val echo = Echo(clockMs)
    private val slate = MutableStateFlow(SlateUiState())
    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)
    private var firstName = ""
    private var job: Job? = null

    /** La case dont la lettre a déjà été écrite à l'envers : la deuxième fois, on l'accepte. */
    private var turnedAt = -1

    val state: StateFlow<SlateUiState> = combine(slate, voice.speaking, voice.engineInfo) { slate, speaking, info ->
        slate.copy(speaking = speaking, mediaVolumeZero = info.mediaVolumeZero)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SlateUiState())

    /** [letter] : celle que l'enfant vient de suivre du doigt, à écrire sans modèle. Sinon, il écrit son prénom. */
    fun open(letter: AlphabetLetter? = null) = replaceJob {
        val profile = activeProfile.first()
        firstName = profile.active?.name?.trim().orEmpty()
        turnedAt = -1
        // Le programme demande de copier son prénom à partir de 4 ans : avant, on écrit ce qu'on veut.
        val name = when {
            profile.level == SchoolLevel.PETITE -> emptyList()
            letter != null -> listOf(NameLetter(letter, letter.letter))
            else -> nameToWrite(firstName)
        }
        val single = letter != null && name.isNotEmpty()
        slate.update { SlateUiState(name = name, single = single, page = it.page) }
        val first = slate.value.next?.letter?.spokenName
        say(
            "L'ardoise magique ! " + when {
                single -> "À toi d'écrire la lettre $first !"
                first == null -> INVITATION
                else -> "$INVITATION Pour ton prénom, commence par la lettre $first !"
            },
        )
        // Le lecteur se prépare pendant que Léo parle.
        reader.prepare()
    }

    /** L'application passe à l'arrière-plan : Léo se tait. */
    fun close() {
        job?.cancel()
        voice.stop()
    }

    // ---- L'enfant écrit ----

    /** Un doigt se pose : Léo attend. S'il était en train de lire, c'est que la lettre n'était pas finie. */
    fun onWriting() {
        job?.cancel()
        if (slate.value.read != null) {
            voice.stop()
            slate.update { it.copy(read = null) }
        }
    }

    /** Le doigt se lève : si l'enfant ne reprend pas, Léo lit. */
    fun onPause(ink: Ink) {
        if (ink.isWritten) replaceJob { read(reader.read(ink, slate.value.nextSign), ink) }
    }

    /** L'enfant touche Léo ou le haut-parleur : Léo lit ce qui est écrit, ou montre la prochaine lettre du prénom. */
    fun ask(ink: Ink) {
        if (voice.engineInfo.value.mediaVolumeZero) {
            voice.unmute()
            echo.forget()
        }
        when (echo.ask(slate.value.nextSign to ink.isWritten, speaking = job?.isActive == true || voice.speaking.value)) {
            Again.SAY -> readOrShow(ink)
            Again.MOVE_ON -> replaceJob { say(if (ink.isWritten) "Touche la gomme, et écris autre chose !" else "À toi d'écrire, avec ton doigt !") }
            Again.HUSH -> Unit
        }
    }

    private fun readOrShow(ink: Ink) {
        replaceJob {
            if (ink.isWritten) return@replaceJob read(reader.readNow(ink, slate.value.nextSign), ink)
            val next = slate.value.next
            slate.update { it.copy(read = null, shows = it.shows + 1) }
            say(if (next == null) INVITATION else (if (slate.value.single) "Écris" else "Pour ton prénom, écris") + " la lettre ${next.letter.spokenName}. Ou une autre lettre, et je la lis !")
        }
    }

    fun erase() {
        onWriting()
        voice.stop()
    }

    /** Le prénom est fini, ou la lettre : l'enfant veut l'écrire encore. */
    fun restartName() {
        slate.update { it.copy(written = emptyList(), read = null) }
        turnedAt = -1
        replaceJob { slate.value.next?.let { say("On recommence ! " + (if (slate.value.single) "Écris" else "D'abord,") + " la lettre ${it.letter.spokenName}.") } }
    }

    // ---- Léo lit ----

    private suspend fun read(reading: SlateReading, ink: Ink) {
        slate.update { it.copy(read = reading) }
        when (reading) {
            is SlateReading.Sign -> if (reading.sign == slate.value.nextSign) writeName(reading, ink) else {
                tell(naming(reading))
                clean()
            }
            // Un dessin ne s'efface pas tout seul.
            SlateReading.Drawing -> say("C'est joli ! Mais ça, je ne sais pas le lire. Touche la gomme, et écris une grande lettre !")
            SlateReading.Unsure -> {
                val next = slate.value.next
                tell("Je n'arrive pas à la lire. " + if (next == null) "Recommence, en grand !" else "Regarde, la lettre ${next.letter.spokenName} s'écrit comme ça !")
                clean(show = next != null)
            }
        }
    }

    private fun naming(reading: SlateReading.Sign): String {
        val sign = reading.sign
        val twin = reading.twin
        return when {
            twin != null -> "C'est ${sign.spoken}, ou bien ${twin.spoken} : ils se ressemblent !"
            sign is InkSign.Letter -> "C'est ${sign.spoken}, ${sign.letter.spokenExample} !" + if (reading.mirrored) " $OTHER_WAY" else ""
            sign is InkSign.Shape -> sign.form.explained
            else -> "C'est ${sign.spoken} !"
        }
    }

    /** La lettre attendue rejoint sa case. */
    private suspend fun writeName(reading: SlateReading.Sign, ink: Ink) {
        val spoken = "C'est ${reading.sign.spoken}"
        val box = slate.value.written.size
        if (reading.mirrored && turnedAt != box) {
            turnedAt = box
            tell("$spoken ! $OTHER_WAY Regarde la mienne !")
            clean(show = true)
            return
        }
        tell("$spoken !")
        slate.update { it.copy(written = it.written + listOf(ink), read = null, page = it.page + 1) }
        delay(FLIGHT_MS)
        val next = slate.value.next
        say(
            when {
                next != null -> "Maintenant, la lettre ${next.letter.spokenName} !"
                slate.value.single -> "Bravo ! Tu l'as écrite sans modèle !"
                else -> "Bravo ! Tu as écrit ton prénom : $firstName !"
            },
        )
    }

    private fun clean(show: Boolean = false) = slate.update { it.copy(page = it.page + 1, shows = if (show) it.shows + 1 else it.shows) }

    private fun say(text: String) = voice.speakInstruction(text, "slate")

    /** Dit la phrase jusqu'au bout. */
    private suspend fun tell(text: String) {
        say(text)
        voice.awaitIdle()
        delay(AFTER_SPEECH_MS)
    }

    private fun replaceJob(block: suspend () -> Unit) {
        job?.cancel()
        job = viewModelScope.launch { block() }
    }

    companion object {
        /** Le temps que la lettre rejoigne sa case. */
        const val FLIGHT_MS = 700L
        private const val AFTER_SPEECH_MS = 250L

        private const val INVITATION = "Écris une lettre, ou dessine une forme : je la reconnais !"
        private const val OTHER_WAY = "Mais elle regarde de l'autre côté."
    }
}

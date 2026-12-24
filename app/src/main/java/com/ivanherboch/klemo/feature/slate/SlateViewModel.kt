package com.ivanherboch.klemo.feature.slate

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.InkReader
import com.ivanherboch.klemo.content.NameLetter
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SlateReading
import com.ivanherboch.klemo.content.extent
import com.ivanherboch.klemo.content.guess
import com.ivanherboch.klemo.content.nameToWrite
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.voice.Voice
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext

@Immutable
data class SlateUiState(
    /** Les lettres du prénom, une par case. */
    val name: List<NameLetter> = emptyList(),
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
    val nameDone: Boolean get() = name.isNotEmpty() && next == null
}

/**
 * L'ardoise magique : l'enfant écrit une lettre, sans modèle dessous ni bouton à toucher, et Léo la lit dès qu'il s'arrête.
 * Les lettres de son prénom vont se ranger dans leurs cases, de gauche à droite. Rien n'est jamais « faux », et rien n'est enregistré.
 */
class SlateViewModel(
    profileRepo: ProfileRepository,
    settingsRepo: SettingsRepository,
    private val voice: Voice,
    private val background: CoroutineContext = Dispatchers.Default,
    loadReader: () -> InkReader,
) : ViewModel() {
    private val reader by lazy(loadReader)
    private val slate = MutableStateFlow(SlateUiState())
    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)
    private var firstName = ""
    private var job: Job? = null

    /** La case dont la lettre a déjà été écrite à l'envers : la deuxième fois, on l'accepte. */
    private var turnedAt = -1

    val state: StateFlow<SlateUiState> = combine(slate, voice.speaking, voice.engineInfo) { slate, speaking, info ->
        slate.copy(speaking = speaking, mediaVolumeZero = info.mediaVolumeZero)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SlateUiState())

    fun open() = replaceJob {
        val profile = activeProfile.first()
        firstName = profile.active?.name?.trim().orEmpty()
        turnedAt = -1
        // Le programme demande de copier son prénom à partir de 4 ans : avant, on écrit ce qu'on veut.
        val name = if (profile.level == SchoolLevel.PETITE) emptyList() else nameToWrite(firstName)
        slate.update { SlateUiState(name = name, page = it.page) }
        val first = slate.value.next
        say("L'ardoise magique ! Écris une lettre, et je la lis." + first?.let { " Pour ton prénom, commence par la lettre ${it.letter.spokenName} !" }.orEmpty())
        // Le lecteur se prépare pendant que Léo parle.
        withContext(background) { reader }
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
        if (ink.extent() < TOO_SMALL) return
        replaceJob {
            delay(SHORT_REST_MS)
            val hoped = slate.value.next?.letter
            val guess = withContext(background) { reader.guess(ink, hoped) }
            val rest = when {
                guess.settled -> SHORT_REST_MS
                // On attendait un L et on voit un I : la suite arrive sans doute.
                hoped != null && (guess.reading as? SlateReading.Letter)?.letter != hoped -> LONGEST_REST_MS
                else -> LONG_REST_MS
            }
            delay(rest - SHORT_REST_MS)
            read(guess.reading, ink)
        }
    }

    /** L'enfant touche Léo ou le haut-parleur : Léo lit ce qui est écrit, ou montre la prochaine lettre du prénom. */
    fun ask(ink: Ink) {
        if (voice.engineInfo.value.mediaVolumeZero) voice.unmute()
        replaceJob {
            if (ink.extent() >= TOO_SMALL) return@replaceJob read(withContext(background) { reader.guess(ink, slate.value.next?.letter) }.reading, ink)
            val next = slate.value.next
            slate.update { it.copy(read = null, shows = it.shows + 1) }
            say(if (next == null) "Écris une lettre, et je la lis !" else "Pour ton prénom, écris la lettre ${next.letter.spokenName}. Ou une autre lettre, et je la lis !")
        }
    }

    fun erase() {
        onWriting()
        voice.stop()
    }

    /** Le prénom est fini : l'enfant veut l'écrire encore. */
    fun restartName() {
        slate.update { it.copy(written = emptyList(), read = null) }
        turnedAt = -1
        replaceJob { slate.value.next?.let { say("On recommence ! D'abord, la lettre ${it.letter.spokenName}.") } }
    }

    // ---- Léo lit ----

    private suspend fun read(reading: SlateReading, ink: Ink) {
        slate.update { it.copy(read = reading) }
        when (reading) {
            is SlateReading.Letter -> readLetter(reading, ink)
            is SlateReading.Digit -> {
                tell("C'est le chiffre ${reading.digit} !")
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

    private suspend fun readLetter(reading: SlateReading.Letter, ink: Ink) {
        val spoken = "C'est la lettre ${reading.letter.spokenName}"
        val box = slate.value.written.size
        when {
            reading.letter != slate.value.next?.letter -> {
                tell("$spoken, ${reading.letter.spokenExample} !" + if (reading.mirrored) " $OTHER_WAY" else "")
                clean()
            }
            reading.mirrored && turnedAt != box -> {
                turnedAt = box
                tell("$spoken ! $OTHER_WAY Regarde la mienne !")
                clean(show = true)
            }
            else -> {
                tell("$spoken !")
                slate.update { it.copy(written = it.written + listOf(ink), read = null, page = it.page + 1) }
                delay(FLIGHT_MS)
                val next = slate.value.next
                say(if (next == null) "Bravo ! Tu as écrit ton prénom : $firstName !" else "Maintenant, la lettre ${next.letter.spokenName} !")
            }
        }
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
        /** Un petit enfant s'arrête souvent entre deux traits : Léo n'attend peu que devant une lettre bien finie. */
        const val SHORT_REST_MS = 900L
        const val LONG_REST_MS = 2_400L
        const val LONGEST_REST_MS = 4_000L

        /** Le temps que la lettre rejoigne sa case. */
        const val FLIGHT_MS = 700L
        private const val AFTER_SPEECH_MS = 250L

        /** En parts de la largeur de l'ardoise : un point posé n'est pas une lettre. */
        private const val TOO_SMALL = 0.08f

        private const val OTHER_WAY = "Mais elle regarde de l'autre côté."
    }
}

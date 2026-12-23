package com.ivanherboch.klemo.feature

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.voice.PlaybackMode
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Écrans principaux de la zone enfant : grand menu graphique, parcours des 6 portes et maison des 10 pièces. */
enum class ChildSpace {
    MENU,
    DOORS,
    HOUSE,
}

@Immutable
data class ChildHomeState(
    val loaded: Boolean = false,
    val profiles: List<ChildProfile> = emptyList(),
    val activeProfile: ChildProfile? = null,
    val settings: KlemoSettings = KlemoSettings(),
    val masteredGraphemes: Set<String> = emptySet(),
    val dueGraphemes: Set<String> = emptySet(),
    val space: ChildSpace = ChildSpace.MENU,
    val openRoom: ThemeId? = null,
    val openStep: Int? = null,
    val openAlphabet: Boolean = false,
    val directMode: SessionMode? = null,
    val roomIndex: Int = 0,
    val speaking: Boolean = false,
    val mediaVolumeZero: Boolean = false,
    val offlineFrenchAvailable: Boolean? = null,
) {
    val letterStyle: LetterStyle get() = settings.letterStyle
    val unlockedStep: Int get() = activeProfile?.unlockedUpToStep ?: 1
    val totalKeys: Int get() = masteredGraphemes.size
    val roomWords: List<WordEntry> get() = openRoom?.let { WordCatalog.wordsByTheme(it) }.orEmpty()
    val currentWord: WordEntry? get() = roomWords.getOrNull(roomIndex)

    val activeTargetStep: Int
        get() = (1..6).firstOrNull { step ->
            step <= unlockedStep && keysForStep(step).let { (done, total) -> done < total }
        } ?: unlockedStep.coerceIn(1, 6)

    fun keysForStep(step: Int): Pair<Int, Int> {
        val ids = Progression.stepOf(step).graphemeIds
        return ids.count { it in masteredGraphemes } to ids.size
    }

    fun decodableInRoom(theme: ThemeId): Pair<Int, Int> {
        val words = WordCatalog.wordsByTheme(theme)
        return words.count { WordCatalog.isDecodableAt(it, unlockedStep) } to words.size
    }
}

/**
 * ViewModel de la zone enfant : grand menu graphique (6 cartes), parcours des 6 portes,
 * maison des 10 pièces, abécédaire, imagier parlant et voix.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ChildHomeViewModel(
    private val profileRepo: ProfileRepository,
    private val progressRepo: ProgressRepository,
    private val settingsRepo: SettingsRepository,
    private val voice: Voice,
) : ViewModel() {
    private val nav = MutableStateFlow(NavState())
    private var speechJob: Job? = null

    private val activeProfileFlow = combine(profileRepo.profiles, settingsRepo.settings) { profiles, settings ->
        profiles to (profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull())
    }

    private val graphemesFlow = activeProfileFlow.flatMapLatest { (_, active) ->
        if (active == null) flowOf(emptyList()) else progressRepo.observeGraphemes(active.id)
    }

    val state: StateFlow<ChildHomeState> = combine(
        combine(activeProfileFlow, settingsRepo.settings, graphemesFlow) { (profiles, active), settings, gs ->
            Triple(profiles to active, settings, gs)
        },
        nav,
        combine(voice.speaking, voice.engineInfo) { sp, info -> sp to info },
    ) { (pair, settings, gs), n, (speaking, info) ->
        val (profiles, active) = pair
        val now = System.currentTimeMillis()
        val mastered = gs.filter { it.masteredAt > 0L }.map { it.graphemeId }.toSet()
        val due = gs.filter {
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
        }.map { it.graphemeId }.toSet()
        ChildHomeState(
            loaded = true,
            profiles = profiles,
            activeProfile = active,
            settings = settings,
            masteredGraphemes = mastered,
            dueGraphemes = due,
            space = n.space,
            openRoom = n.openRoom,
            openStep = n.openStep,
            openAlphabet = n.openAlphabet,
            directMode = n.directMode,
            roomIndex = n.roomIndex,
            speaking = speaking,
            mediaVolumeZero = info.mediaVolumeZero,
            offlineFrenchAvailable = info.offlineFrenchAvailable,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChildHomeState())

    init {
        voice.prepare()
        viewModelScope.launch {
            settingsRepo.settings.collect { s ->
                voice.setSpeechRate(s.speechRate)
            }
        }
    }

    fun refreshVoiceStatus() = voice.refreshStatus()

    fun selectSpace(space: ChildSpace) {
        nav.value = nav.value.copy(space = space, openRoom = null, openAlphabet = false, roomIndex = 0)
        val msg = when (space) {
            ChildSpace.MENU -> "Appuie sur jouer avec Léo, ou choisis un grand jeu !"
            ChildSpace.DOORS -> "Les six portes des clés ! Touche une porte ouverte."
            ChildSpace.HOUSE -> "La maison des mots ! Touche une pièce pour ouvrir son imagier."
        }
        voice.speakInstruction(msg, "space_${space.name}")
    }

    fun backToMenu() {
        speechJob?.cancel()
        nav.value = nav.value.copy(space = ChildSpace.MENU, openRoom = null, openAlphabet = false, roomIndex = 0)
        voice.speakInstruction("Te voilà au grand menu !", "back_menu")
    }

    fun repeatInstruction() {
        val s = state.value
        val word = s.currentWord
        when {
            s.openAlphabet -> voice.speakInstruction("Touche une lettre pour l'écouter, le crayon vert pour la tracer, ou le bouton vert pour jouer !", "repeat_alphabet")
            s.openRoom != null && word != null -> speakWord(word)
            s.space == ChildSpace.MENU -> {
                val name = s.activeProfile?.name?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                voice.speakInstruction("Bonjour$name ! Appuie sur jouer avec Léo, ou choisis un grand jeu !", "repeat_menu")
            }
            s.space == ChildSpace.DOORS -> voice.speakInstruction("Voici les six portes ! Touche une porte ouverte pour jouer.", "repeat_doors")
            else -> voice.speakInstruction("La maison des mots ! Touche une pièce.", "repeat_house")
        }
    }

    /** Ouvre directement un mode de jeu (Lettres, Syllabes, Mots ou Guidé) sur la porte active. */
    fun openDirectMode(mode: SessionMode) {
        nav.value = nav.value.copy(
            openStep = state.value.activeTargetStep,
            openRoom = null,
            openAlphabet = false,
            directMode = mode,
        )
    }

    /** Lance directement la séance guidée de la porte active depuis l'accueil en un seul appui. */
    fun quickPlay() = openDirectMode(SessionMode.GUIDED)

    fun onDoorClicked(step: Int) {
        val s = state.value
        if (step > s.unlockedStep) {
            voice.speakInstruction("Cette porte est encore fermée. Gagne les clés de la porte d'avant.", "door_locked_$step")
            return
        }
        nav.value = nav.value.copy(openStep = step.coerceIn(1, 6), openRoom = null, openAlphabet = false, directMode = null)
    }

    fun closeStep() {
        nav.value = nav.value.copy(openStep = null, directMode = null)
        val msg = if (nav.value.space == ChildSpace.DOORS) "Te voilà aux portes !" else "Te voilà au grand menu !"
        voice.speakInstruction(msg, "step_close")
    }

    fun openAlphabet() {
        nav.value = nav.value.copy(openAlphabet = true, openRoom = null, openStep = null)
        voice.speakInstruction("L'abécédaire ! Touche une lettre pour l'écouter, le crayon vert pour la tracer, ou le bouton vert pour jouer !", "alphabet_open")
    }

    fun closeAlphabet() {
        speechJob?.cancel()
        nav.value = nav.value.copy(openAlphabet = false)
        voice.speakInstruction("Te voilà au grand menu !", "alphabet_close")
    }

    fun speakAlphabetLetter(letter: AlphabetLetter) {
        speechJob?.cancel()
        val example = WordCatalog.byId[letter.exampleWordId]
        speechJob = viewModelScope.launch {
            if (letter.soundId == null) {
                val phrase = when {
                    example?.id == "herbe" -> "hache, la lettre muette, comme dans l'herbe"
                    example != null -> "hache, la lettre muette, comme dans ${example.spokenWithArticle}"
                    else -> "hache, la lettre muette"
                }
                voice.speakInstruction(phrase, "alpha_h")
                return@launch
            }
            voice.play(
                VoiceItem(
                    id = "alpha_sound_${letter.letter}",
                    category = VoiceCategory.SOUND,
                    written = letter.letter,
                    spoken = letter.spokenName,
                    clipKey = letter.soundId,
                ),
                mode = PlaybackMode.TTS_PLAIN,
                spokenOverride = letter.spokenName,
            )
            if (example != null) {
                voice.awaitIdle()
                delay(180L)
                val prefix = if (letter.startsWithLetter) "comme" else "comme dans"
                voice.speakInstruction("$prefix ${example.spokenWithArticle}", "alpha_ex_${letter.letter}")
            }
        }
    }

    fun openRoom(theme: ThemeId) {
        nav.value = nav.value.copy(space = ChildSpace.HOUSE, openRoom = theme, openAlphabet = false, roomIndex = 0)
        val first = WordCatalog.wordsByTheme(theme).firstOrNull()
        val intro = if (first != null) "${theme.spokenRoom} ! ${first.spokenWithArticle}." else theme.spokenRoom
        voice.speakInstruction(intro, "room_${theme.id}")
    }

    fun closeRoom() {
        nav.value = nav.value.copy(space = ChildSpace.HOUSE, openRoom = null, roomIndex = 0)
        voice.speakInstruction("Te voilà à la maison !", "room_close")
    }

    fun prevWord() {
        val words = state.value.roomWords
        if (words.isEmpty()) return
        val nextIdx = (nav.value.roomIndex - 1 + words.size) % words.size
        nav.value = nav.value.copy(roomIndex = nextIdx)
        speakWord(words[nextIdx])
    }

    fun nextWord() {
        val words = state.value.roomWords
        if (words.isEmpty()) return
        val nextIdx = (nav.value.roomIndex + 1) % words.size
        nav.value = nav.value.copy(roomIndex = nextIdx)
        speakWord(words[nextIdx])
    }

    fun speakWord(word: WordEntry) {
        voice.speakInstruction(word.spokenWithArticle, "word_${word.id}")
        val profileId = state.value.activeProfile?.id ?: return
        viewModelScope.launch {
            progressRepo.markWordRead(profileId, word.id)
        }
    }

    /** Prononce une syllabe isolée d'un mot dans l'abécédaire ou l'imagier en respectant le contexte phonétique. */
    fun speakWordSyllable(word: WordEntry, syllable: String) {
        speechJob?.cancel()
        val lower = syllable.lowercase()
        when (val audio = com.ivanherboch.klemo.content.StepContent.audioForWordTile(word.id, syllable)) {
            is com.ivanherboch.klemo.content.TileAudio.Clip -> {
                val def = Progression.graphemeById[audio.graphemeId] ?: return
                voice.play(
                    VoiceItem(
                        id = "syl_clip_${word.id}_$lower",
                        category = VoiceCategory.SOUND,
                        written = syllable,
                        spoken = def.spoken,
                        clipKey = def.soundId,
                    ),
                    mode = PlaybackMode.TTS_PLAIN,
                    spokenOverride = def.spoken,
                )
            }
            is com.ivanherboch.klemo.content.TileAudio.Tts -> {
                voice.speakInstruction(audio.spoken, "syl_${word.id}_$lower")
            }
        }
    }

    fun selectProfile(profileId: Long) {
        viewModelScope.launch {
            settingsRepo.setActiveProfileId(profileId)
            val profile = state.value.profiles.firstOrNull { it.id == profileId }
            if (profile != null) {
                voice.speakInstruction("Bonjour ${profile.name} !", "hello_${profile.id}")
            }
        }
    }

    fun createFirstProfile(name: String, avatarId: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = profileRepo.create(clean, avatarId)
            settingsRepo.setActiveProfileId(id)
            voice.speakInstruction("Bienvenue dans Clémo, $clean !", "welcome")
        }
    }

    private data class NavState(
        val space: ChildSpace = ChildSpace.MENU,
        val openRoom: ThemeId? = null,
        val openStep: Int? = null,
        val openAlphabet: Boolean = false,
        val directMode: SessionMode? = null,
        val roomIndex: Int = 0,
    )
}

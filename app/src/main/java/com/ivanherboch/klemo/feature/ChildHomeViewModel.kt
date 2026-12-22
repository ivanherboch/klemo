package com.ivanherboch.klemo.feature

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.Progression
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
import com.ivanherboch.klemo.voice.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Les deux espaces simples de l'accueil enfant (option validée). */
enum class ChildSpace {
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
    val space: ChildSpace = ChildSpace.DOORS,
    val openRoom: ThemeId? = null,
    val openStep: Int? = null,
    val autoStartGuided: Boolean = false,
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
 * ViewModel de la zone enfant : profils, deux espaces (6 portes / 10 pièces), imagier parlant et voix.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ChildHomeViewModel(
    private val profileRepo: ProfileRepository,
    private val progressRepo: ProgressRepository,
    private val settingsRepo: SettingsRepository,
    private val voice: Voice,
) : ViewModel() {
    private val nav = MutableStateFlow(NavState())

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
            autoStartGuided = n.autoStartGuided,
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
        nav.value = nav.value.copy(space = space, openRoom = null, roomIndex = 0)
        val msg = when (space) {
            ChildSpace.DOORS -> "Appuie sur lecture pour jouer, ou choisis une porte !"
            ChildSpace.HOUSE -> "La maison des mots ! Touche une pièce."
        }
        voice.speakInstruction(msg, "space_${space.name}")
    }

    fun repeatInstruction() {
        val s = state.value
        val word = s.currentWord
        if (s.openRoom != null && word != null) {
            speakWord(word)
        } else if (s.space == ChildSpace.DOORS) {
            val name = s.activeProfile?.name?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
            voice.speakInstruction("Bonjour$name ! Appuie sur lecture pour jouer, ou choisis une porte !", "repeat_doors")
        } else {
            voice.speakInstruction("La maison des mots ! Touche une pièce.", "repeat_house")
        }
    }

    /** Lance directement la séance guidée de l'étape 1 depuis l'accueil en un seul appui. */
    fun quickPlay() {
        nav.value = nav.value.copy(openStep = 1, openRoom = null, autoStartGuided = true)
    }

    fun onDoorClicked(step: Int) {
        val s = state.value
        if (step > s.unlockedStep) {
            voice.speakInstruction("Cette porte est encore fermée. Gagne les clés de la porte d'avant.", "door_locked_$step")
            return
        }
        if (step == 1) {
            nav.value = nav.value.copy(openStep = 1, openRoom = null, autoStartGuided = false)
            return
        }
        val def = Progression.stepOf(step)
        val special = if (step == 3) " C'est la porte de Klémo !" else ""
        voice.speakInstruction("Porte $step. ${def.title}.$special Ces jeux arrivent bientôt ! Entraîne-toi dans la porte un.", "door_$step")
    }

    fun closeStep() {
        nav.value = nav.value.copy(openStep = null, autoStartGuided = false)
        voice.speakInstruction("Te voilà aux portes !", "step_close")
    }

    fun openRoom(theme: ThemeId) {
        nav.value = nav.value.copy(openRoom = theme, roomIndex = 0)
        val first = WordCatalog.wordsByTheme(theme).firstOrNull()
        val intro = if (first != null) "${theme.spokenRoom} ! ${first.spokenWithArticle}." else theme.spokenRoom
        voice.speakInstruction(intro, "room_${theme.id}")
    }

    fun closeRoom() {
        nav.value = nav.value.copy(openRoom = null, roomIndex = 0)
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
            voice.speakInstruction("Bienvenue dans Klémo, $clean !", "welcome")
        }
    }

    private data class NavState(
        val space: ChildSpace = ChildSpace.DOORS,
        val openRoom: ThemeId? = null,
        val openStep: Int? = null,
        val autoStartGuided: Boolean = false,
        val roomIndex: Int = 0,
    )
}

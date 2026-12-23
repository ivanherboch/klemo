package com.ivanherboch.klemo.feature

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.TileAudio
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

/** Écrans principaux de la zone enfant : grand menu graphique et maison des 10 pièces. */
enum class ChildSpace {
    MENU,
    HOUSE,
}

@Immutable
data class ChildHomeState(
    val loaded: Boolean = false,
    val profiles: List<ChildProfile> = emptyList(),
    val activeProfile: ChildProfile? = null,
    val settings: KlemoSettings = KlemoSettings(),
    val masteredGraphemes: Set<String> = emptySet(),
    val space: ChildSpace = ChildSpace.MENU,
    val openRoom: ThemeId? = null,
    val openMode: SessionMode? = null,
    val openStep: Int = 1,
    val sessionNonce: Int = 0,
    val openAlphabet: Boolean = false,
    val roomIndex: Int = 0,
    val readingSyllableIndex: Int? = null,
    val speaking: Boolean = false,
    val mediaVolumeZero: Boolean = false,
    val offlineFrenchAvailable: Boolean? = null,
) {
    val letterStyle: LetterStyle get() = settings.letterStyle
    val unlockedStep: Int get() = activeProfile?.unlockedUpToStep ?: 1
    val roomWords: List<WordEntry> get() = openRoom?.let { WordCatalog.wordsByTheme(it) }.orEmpty()
    val currentWord: WordEntry? get() = roomWords.getOrNull(roomIndex)

    val activeTargetStep: Int
        get() = (1..6).firstOrNull { step ->
            val ids = Progression.stepOf(step).graphemeIds
            step <= unlockedStep && ids.count { it in masteredGraphemes } < ids.size
        } ?: unlockedStep.coerceIn(1, 6)

    fun decodableInRoom(theme: ThemeId): Pair<Int, Int> {
        val words = WordCatalog.wordsByTheme(theme)
        return words.count { WordCatalog.isDecodableAt(it, unlockedStep) } to words.size
    }
}

/**
 * ViewModel de la zone enfant : grand menu graphique (4 cartes),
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
    private val readingSyllableIndex = MutableStateFlow<Int?>(null)
    private var speechJob: Job? = null
    private var greeted = false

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
        combine(nav, readingSyllableIndex) { n, rsi -> n to rsi },
        combine(voice.speaking, voice.engineInfo) { sp, info -> sp to info },
    ) { (pair, settings, gs), (n, rsi), (speaking, info) ->
        val (profiles, active) = pair
        val mastered = gs.filter { it.masteredAt > 0L }.map { it.graphemeId }.toSet()
        ChildHomeState(
            loaded = true,
            profiles = profiles,
            activeProfile = active,
            settings = settings,
            masteredGraphemes = mastered,
            space = n.space,
            openRoom = n.openRoom,
            openMode = n.openMode,
            openStep = n.openStep,
            sessionNonce = n.sessionNonce,
            openAlphabet = n.openAlphabet,
            roomIndex = n.roomIndex,
            readingSyllableIndex = rsi,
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

    /** Accueille l'enfant à voix haute dès l'ouverture : sans cela, un non-lecteur ne sait pas quoi faire. */
    fun greet() {
        if (greeted) return
        greeted = true
        voice.speakInstruction("Bonjour${spokenFirstName()} ! $PLAY_INVITATION", "greet")
    }

    /** L'enfant hésite sur l'accueil : Léo lui montre une fois le bouton vert. */
    fun remindPlay() {
        voice.speakInstruction(PLAY_INVITATION, "remind_play")
    }

    /** Appui court sur le cadenas : réponse claire pour l'enfant, sans rien ouvrir. */
    fun sayParentsOnly() {
        voice.speakInstruction("Ça, c'est pour les grands !", "parents_only")
    }

    /** Félicite l'enfant quand sa lettre est tracée dans l'abécédaire. */
    fun praiseTrace(letter: AlphabetLetter) {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        voice.speakInstruction("Bravo ! Tu as tracé la lettre ${letter.spokenName} !", "trace_done_${letter.letter}")
    }

    /** L'application passe à l'arrière-plan : la voix s'arrête. */
    fun onAppPaused() {
        speechJob?.cancel()
        voice.stop()
    }

    private fun spokenFirstName(): String =
        state.value.activeProfile?.name?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()

    fun selectSpace(space: ChildSpace) {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        nav.value = nav.value.copy(space = space, openRoom = null, openAlphabet = false, roomIndex = 0)
        val msg = when (space) {
            ChildSpace.MENU -> PLAY_INVITATION
            ChildSpace.HOUSE -> "La maison des mots ! Touche une image."
        }
        voice.speakInstruction(msg, "space_${space.name}")
    }

    fun backToMenu() {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        nav.value = nav.value.copy(space = ChildSpace.MENU, openRoom = null, openAlphabet = false, roomIndex = 0)
        voice.speakInstruction("Te voilà au grand menu !", "back_menu")
    }

    fun repeatInstruction() {
        if (voice.engineInfo.value.mediaVolumeZero) voice.unmute()
        val s = state.value
        val word = s.currentWord
        when {
            s.openAlphabet -> voice.speakInstruction("Touche une lettre pour l'écouter. Pour la dessiner, touche le crayon orange !", "repeat_alphabet")
            s.openRoom != null && word != null -> speakWord(word)
            s.space == ChildSpace.MENU ->
                voice.speakInstruction("$PLAY_INVITATION Ou choisis une image !", "repeat_menu")
            else -> voice.speakInstruction("La maison des mots ! Touche une image.", "repeat_house")
        }
    }

    /** Ouvre directement un mode de jeu (Lettres, Syllabes, Mots ou Guidé) sur l'étape active. */
    fun openDirectMode(mode: SessionMode) {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        nav.value = nav.value.copy(
            openMode = mode,
            openStep = state.value.activeTargetStep,
            sessionNonce = nav.value.sessionNonce + 1,
            openRoom = null,
        )
    }

    /** Lance directement la séance guidée de l'étape active depuis l'accueil en un seul appui. */
    fun quickPlay() = openDirectMode(SessionMode.GUIDED)

    fun closeSession() {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        val returningToAlphabet = nav.value.openAlphabet
        nav.value = nav.value.copy(openMode = null)
        val msg = if (returningToAlphabet) "Te voilà à l'abécédaire !" else "Te voilà au grand menu !"
        voice.speakInstruction(msg, "session_close")
    }

    fun openAlphabet() {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        nav.value = nav.value.copy(openAlphabet = true, openRoom = null, openMode = null)
        voice.speakInstruction("Les lettres ! Touche une lettre pour l'écouter.", "alphabet_open")
    }

    fun closeAlphabet() {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        nav.value = nav.value.copy(openAlphabet = false)
        voice.speakInstruction("Te voilà au grand menu !", "alphabet_close")
    }

    fun speakAlphabetLetter(letter: AlphabetLetter) {
        speechJob?.cancel()
        readingSyllableIndex.value = null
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
        speechJob?.cancel()
        readingSyllableIndex.value = null
        nav.value = nav.value.copy(space = ChildSpace.HOUSE, openRoom = theme, openAlphabet = false, roomIndex = 0)
        val first = WordCatalog.wordsByTheme(theme).firstOrNull()
        val intro = if (first != null) "${theme.spokenRoom} ! ${first.spokenWithArticle}." else theme.spokenRoom
        voice.speakInstruction(intro, "room_${theme.id}")
    }

    fun closeRoom() {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        nav.value = nav.value.copy(space = ChildSpace.HOUSE, openRoom = null, roomIndex = 0)
        voice.speakInstruction("Te voilà à la maison !", "room_close")
    }

    fun prevWord() {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        val words = state.value.roomWords
        if (words.isEmpty()) return
        val nextIdx = (nav.value.roomIndex - 1 + words.size) % words.size
        nav.value = nav.value.copy(roomIndex = nextIdx)
        speakWord(words[nextIdx])
    }

    fun nextWord() {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        val words = state.value.roomWords
        if (words.isEmpty()) return
        val nextIdx = (nav.value.roomIndex + 1) % words.size
        nav.value = nav.value.copy(roomIndex = nextIdx)
        speakWord(words[nextIdx])
    }

    fun speakWord(word: WordEntry) {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        voice.speakInstruction(word.spokenWithArticle, "word_${word.id}")
        val profileId = state.value.activeProfile?.id ?: return
        viewModelScope.launch {
            progressRepo.markWordRead(profileId, word.id)
        }
    }

    /** Lit chaque syllabe du mot en illuminant sa touche, puis lit le mot entier. */
    fun speakWordBySyllables(word: WordEntry) {
        speechJob?.cancel()
        val profileId = state.value.activeProfile?.id
        speechJob = viewModelScope.launch {
            try {
                word.syllables.forEachIndexed { idx, syl ->
                    readingSyllableIndex.value = idx
                    when (val audio = StepContent.audioForWordTile(word.id, syl)) {
                        is TileAudio.Clip -> {
                            val def = Progression.graphemeById[audio.graphemeId]
                            if (def != null) {
                                voice.play(
                                    VoiceItem(
                                        id = "syl_seq_${word.id}_$idx",
                                        category = VoiceCategory.SOUND,
                                        written = syl,
                                        spoken = def.spoken,
                                        clipKey = def.soundId,
                                    ),
                                    mode = PlaybackMode.TTS_PLAIN,
                                    spokenOverride = def.spoken,
                                )
                            }
                        }
                        is TileAudio.Tts -> {
                            voice.speakInstruction(audio.spoken, "syl_seq_${word.id}_$idx")
                        }
                    }
                    voice.awaitIdle()
                    delay(260L)
                }
                readingSyllableIndex.value = -1
                voice.speakInstruction(word.spokenWithArticle, "word_seq_${word.id}")
                voice.awaitIdle()
                delay(300L)
                if (profileId != null) {
                    progressRepo.markWordRead(profileId, word.id)
                }
            } finally {
                readingSyllableIndex.value = null
            }
        }
    }

    /** Prononce une syllabe isolée d'un mot dans l'abécédaire ou l'imagier en respectant le contexte phonétique. */
    fun speakWordSyllable(word: WordEntry, syllable: String) {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        val lower = syllable.lowercase()
        when (val audio = StepContent.audioForWordTile(word.id, syllable)) {
            is TileAudio.Clip -> {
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
            is TileAudio.Tts -> {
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
            greeted = true
            voice.speakInstruction("Bienvenue dans Clémo, $clean ! $PLAY_INVITATION", "welcome")
        }
    }

    private data class NavState(
        val space: ChildSpace = ChildSpace.MENU,
        val openRoom: ThemeId? = null,
        val openMode: SessionMode? = null,
        val openStep: Int = 1,
        val sessionNonce: Int = 0,
        val openAlphabet: Boolean = false,
        val roomIndex: Int = 0,
    )

    private companion object {
        /** Une seule action à retenir, désignée par sa couleur et sa taille. */
        const val PLAY_INVITATION = "Appuie sur le gros bouton vert pour jouer !"
    }
}

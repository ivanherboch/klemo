package com.ivanherboch.klemo.feature.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.AlphabetLetter
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.content.initialOfName
import com.ivanherboch.klemo.content.spelledLetters
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.data.masteredIds
import com.ivanherboch.klemo.data.observeForActive
import com.ivanherboch.klemo.ui.LeoTrick
import com.ivanherboch.klemo.voice.Again
import com.ivanherboch.klemo.voice.Echo
import com.ivanherboch.klemo.voice.SILENT_H_SPOKEN
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.speak
import com.ivanherboch.klemo.voice.speakWordTile
import com.ivanherboch.klemo.voice.toVoiceItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ChildHomeState(
    val loaded: Boolean = false,
    val profiles: List<ChildProfile> = emptyList(),
    val activeProfile: ChildProfile? = null,
    val settings: KlemoSettings = KlemoSettings(),
    val masteredGraphemes: Set<String> = emptySet(),
    /** Sur l'accueil, l'enfant a glissé vers les activités : il y revient en les quittant. Faux : la flèche verte. */
    val atGames: Boolean = false,
    /** La carte d'activité que Léo est en train de nommer. */
    val namedGame: SessionMode? = null,
    /** L'imagier et ses dix familles de mots ; [openRoom] : celle qu'on regarde. */
    val openImagier: Boolean = false,
    val openRoom: ThemeId? = null,
    val openMode: SessionMode? = null,
    val openStep: Int = 1,
    /** Leçons ouvertes (syllabes ou mots) ; elles attendent derrière la séance qui les fait pratiquer. */
    val openLessons: SessionMode? = null,
    val lessonNumber: Int = 0,
    /** Change à chaque ouverture d'une séance ou d'une leçon, pour repartir d'un écran neuf. */
    val sessionNonce: Int = 0,
    val openAlphabet: Boolean = false,
    /** Le choix parmi les 26 lettres, au lieu de la page d'une seule. */
    val allLetters: Boolean = false,
    val alphabetLetter: AlphabetLetter = AlphabetContent.letters.first(),
    val openSlate: Boolean = false,
    val roomIndex: Int = 0,
    val readingSyllableIndex: Int? = null,
    /** Faux tant que Léo n'a pas nommé la page qui vient de s'ouvrir : la flèche verte attend. */
    val canTurn: Boolean = true,
    /** L'enfant a déjà bien écouté cette page : une main lui montre la flèche verte. */
    val pointsNext: Boolean = false,
    val speaking: Boolean = false,
    val mediaVolumeZero: Boolean = false,
) {
    val letterStyle: LetterStyle get() = settings.letterStyle
    val level: SchoolLevel get() = settings.levelOf(activeProfile)
    val unlockedStep: Int get() = settings.openStepOf(activeProfile)
    val roomWords: List<WordEntry> get() = openRoom?.let { WordCatalog.wordsByTheme(it) }.orEmpty()
    val currentWord: WordEntry? get() = roomWords.getOrNull(roomIndex)

    /** Les activités de la classe, dans l'ordre de leurs cartes. */
    val games: List<SessionMode> get() = GAMES_IN_ORDER.filter { it in level.modes }

    /** L'écriture commence en moyenne section : avant 4 ans, on ne trace pas encore de lettres. */
    val writes: Boolean get() = SessionMode.WRITING in level.modes

    val activeTargetStep: Int
        get() = (1..Progression.LAST_STEP).firstOrNull { step ->
            val ids = Progression.stepOf(step).graphemeIds
            step <= unlockedStep && ids.count { it in masteredGraphemes } < ids.size
        } ?: Progression.safeStep(unlockedStep)
}

/** Du côté des mots, puis de l'écriture, des nombres et des mains, et enfin du monde : le même ordre dans toutes les classes. */
private val GAMES_IN_ORDER = listOf(
    SessionMode.LETTERS, SessionMode.EARS, SessionMode.SYLLABLES, SessionMode.WORDS,
    SessionMode.WRITING, SessionMode.NUMBERS, SessionMode.TOYS, SessionMode.DISCOVER,
)

/**
 * ViewModel de la zone enfant : ce qui est ouvert depuis l'accueil, l'abécédaire, l'imagier parlant et ses dix familles, et la voix.
 */
class ChildHomeViewModel(
    private val profileRepo: ProfileRepository,
    private val progressRepo: ProgressRepository,
    private val settingsRepo: SettingsRepository,
    private val voice: Voice,
    clockMs: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val nav = MutableStateFlow(NavState())
    private val readingSyllableIndex = MutableStateFlow<Int?>(null)

    /** Léo nomme la page qui vient de s'ouvrir. */
    private val naming = MutableStateFlow(false)
    private val pointsNext = MutableStateFlow(false)
    private val namedGame = MutableStateFlow<SessionMode?>(null)
    private val echo = Echo(clockMs)
    private var speechJob: Job? = null
    private var greeted = false

    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)

    val state: StateFlow<ChildHomeState> = combine(
        activeProfile,
        activeProfile.observeForActive(progressRepo::observeGraphemes).map { it.masteredIds() }.distinctUntilChanged(),
        combine(nav, readingSyllableIndex, naming, pointsNext, namedGame, ::PageView),
        combine(voice.speaking, voice.engineInfo) { speaking, info -> speaking to info },
    ) { profile, mastered, (n, reading, naming, pointsNext, namedGame), (speaking, info) ->
        ChildHomeState(
            loaded = true,
            profiles = profile.profiles,
            activeProfile = profile.active,
            settings = profile.settings,
            masteredGraphemes = mastered,
            atGames = n.atGames,
            namedGame = namedGame,
            openImagier = n.openImagier,
            openRoom = n.openRoom,
            openMode = n.openMode,
            openStep = n.openStep,
            openLessons = n.openLessons,
            lessonNumber = n.lessonNumber,
            sessionNonce = n.sessionNonce,
            openAlphabet = n.openAlphabet,
            allLetters = n.allLetters,
            alphabetLetter = n.alphabetLetter ?: initialOfName(profile.active?.name.orEmpty()),
            openSlate = n.openSlate,
            roomIndex = n.roomIndex,
            readingSyllableIndex = reading,
            canTurn = !naming,
            pointsNext = pointsNext,
            speaking = speaking,
            mediaVolumeZero = info.mediaVolumeZero,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChildHomeState())

    init {
        voice.prepare()
        viewModelScope.launch {
            settingsRepo.settings.collect { voice.setSpeechRate(it.speechRate) }
        }
        viewModelScope.launch { watchActiveChild() }
    }

    /** Un autre enfant prend la place : Léo lui dira bonjour, et l'abécédaire s'ouvrira sur sa propre initiale. */
    private suspend fun watchActiveChild() {
        var previous: Long? = null
        activeProfile.map { it.active?.id }.distinctUntilChanged().collect { id ->
            if (previous != null) {
                nav.update { it.copy(alphabetLetter = null, atGames = false) }
                // Sans plus aucun enfant, c'est le mot de bienvenue du prochain qui tiendra lieu de bonjour.
                greeted = id == null
            }
            previous = id
        }
    }

    // ---- Léo parle ----

    fun refreshVoiceStatus() = voice.refreshStatus()

    /** L'enfant arrive, ou un parent lui rend l'écran : la flèche verte l'attend. Chacun est accueilli une fois à voix haute, sans quoi un non-lecteur ne sait pas quoi faire. */
    fun greet() {
        backToTheArrow()
        if (greeted) return
        greeted = true
        val name = state.value.activeProfile?.name?.trim().orEmpty()
        voice.speakInstruction(if (sayable(name)) "Bonjour $name ! $PLAY_INVITATION" else "Bonjour ! $PLAY_INVITATION", "greet")
    }

    /** Un prénom jamais enregistré reste hors des phrases : l'accueil garde sa voix. */
    private fun sayable(name: String): Boolean = name.isNotEmpty() && voice.knows(name)

    /** L'enfant touche son prénom : Léo nomme ses lettres, dans l'ordre, puis le dit en entier. */
    fun spellName() {
        val name = state.value.activeProfile?.name?.trim()?.takeIf { it.isNotEmpty() } ?: return
        again("name") {
            hush()
            speechJob = viewModelScope.launch {
                for (letter in spelledLetters(name)) {
                    voice.speakInstruction(letter.spokenName, "name_${letter.letter}")
                    pauseAfterSpeech()
                }
                voice.speakInstruction("$name !", "name_whole")
            }
        }
    }

    /** L'enfant hésite sur l'accueil : Léo lui montre une fois la flèche verte. */
    fun remindPlay() {
        voice.speakInstruction(PLAY_INVITATION, "remind_play")
    }

    /** L'enfant a tapé au hasard à la porte des parents : réponse claire, sans rien ouvrir. */
    fun sayParentsOnly() = again("parents") { voice.speakInstruction("Ça, c'est pour les grands !", "parents_only") }

    /** L'enfant touche Léo sur l'accueil : il fait un tour, et le dit. */
    fun playWithLeo(trick: LeoTrick) {
        // Chaque tour a sa phrase, mais il la finit avant d'en commencer une autre.
        if (echo.isSaying("leo", voice.speaking.value)) return
        echo.said("leo")
        hush()
        voice.speakInstruction(trick.words, "leo_${trick.name}")
    }

    private fun backToTheArrow() = nav.update { it.copy(atGames = false) }

    /** L'application passe à l'arrière-plan : la voix s'arrête, la page qu'elle nommait peut se tourner, et l'accueil se rouvrira sur la flèche verte. */
    fun onAppPaused() {
        backToTheArrow()
        hush()
        voice.stop()
    }

    fun repeatInstruction() {
        if (voice.engineInfo.value.mediaVolumeZero) {
            voice.unmute()
            echo.forget()
        }
        val s = state.value
        val word = s.currentWord
        when {
            s.openAlphabet -> repeatAlphabet()
            s.openRoom != null && word != null -> speakWordBySyllables(word)
            s.openImagier -> again(IMAGIER_INVITATION) { voice.speakInstruction(IMAGIER_INVITATION, "repeat_imagier") }
            s.atGames -> nameGames()
            else -> again("menu") { voice.speakInstruction(PLAY_INVITATION, "repeat_menu") }
        }
    }

    /**
     * L'enfant touche encore [what] : commencé, Léo le finit ; dit plusieurs fois, il montre plutôt la suite ([moveOn]), puis se tait.
     * Un doigt qui tape sans s'arrêter ne fait donc jamais « gé, gé, gé, gé ».
     */
    private inline fun again(what: Any, moveOn: String? = null, say: () -> Unit) {
        when (echo.ask(what, speaking = speechJob?.isActive == true || voice.speaking.value)) {
            Again.SAY -> say()
            Again.MOVE_ON -> if (moveOn != null) {
                hush()
                pointsNext.value = true
                voice.speakInstruction(moveOn, "move_on")
            }
            Again.HUSH -> Unit
        }
    }

    /** Interrompt une lecture en plusieurs temps et éteint la syllabe illuminée. */
    private fun hush() {
        speechJob?.cancel()
        readingSyllableIndex.value = null
        naming.value = false
        pointsNext.value = false
        namedGame.value = null
    }

    // ---- Navigation ----

    /** L'accueil a tourné sa page : vers les activités ([games]), ou vers la flèche verte. */
    fun turnHomeTo(games: Boolean) {
        nav.update { it.copy(atGames = games) }
        if (games) {
            again("games") { voice.speakInstruction(CHOOSE_GAME, "games") }
        } else if (namedGame.value != null) {
            hush()
            voice.stop()
        }
    }

    /** Le haut-parleur, devant les cartes : Léo les nomme l'une après l'autre, et chacune se redresse à son tour. Toucher une carte l'ouvre sans attendre la fin. */
    private fun nameGames() = again("games_names") {
        hush()
        speechJob = viewModelScope.launch {
            voice.speakInstruction(CHOOSE_GAME, "games")
            pauseAfterSpeech()
            for (mode in state.value.games) {
                namedGame.value = mode
                voice.speakInstruction("${mode.spokenTitle} !", "game_${mode.name}")
                pauseAfterSpeech()
            }
            namedGame.value = null
        }
    }

    /** L'imagier s'ouvre sur ses dix familles de mots. */
    fun openImagier() {
        navigate { copy(openImagier = true) }
        echo.said(IMAGIER_INVITATION)
        voice.speakInstruction(IMAGIER_INVITATION, "imagier")
    }

    fun closeImagier() {
        navigate { copy(openImagier = false) }
        sayWhere()
    }

    /** Un écran se ferme : Léo dit où l'enfant se retrouve. */
    private fun sayWhere() {
        val where = nav.value
        val message = when {
            where.openAlphabet -> "Te voilà à l'abécédaire !"
            where.openImagier -> "Te voilà à l'imagier !"
            else -> "Te voilà au grand menu !"
        }
        voice.speakInstruction(message, "where")
    }

    /** Ouvre les leçons de syllabes ou de mots de l'étape active : on apprend d'abord, on joue ensuite. */
    fun openLessons(mode: SessionMode) {
        val step = state.value.activeTargetStep
        navigate { copy(openLessons = mode, openStep = step, sessionNonce = sessionNonce + 1, openRoom = null, openMode = null) }
    }

    fun closeLessons() {
        navigate { copy(openLessons = null) }
        sayWhere()
    }

    /** L'enfant a vu toute la leçon [number] : il joue avec ce qu'il vient d'apprendre. */
    fun playLesson(number: Int) {
        navigate { copy(openMode = openLessons, lessonNumber = number, sessionNonce = sessionNonce + 1) }
    }

    /** La séance est finie et l'enfant continue : la leçon suivante s'ouvre. */
    fun nextLesson() {
        navigate { copy(openMode = null, sessionNonce = sessionNonce + 1) }
    }

    /** Ouvre directement un jeu sans leçon (lettres, jeux d'oreille, nombres, monde ou séance guidée) sur l'étape active. */
    fun openDirectMode(mode: SessionMode) {
        val step = state.value.activeTargetStep
        navigate { copy(openMode = mode, openStep = step, sessionNonce = sessionNonce + 1, openRoom = null) }
    }

    /** Lance directement la séance guidée de l'étape active depuis l'accueil en un seul appui. */
    fun quickPlay() = openDirectMode(SessionMode.GUIDED)

    /** Quitter un jeu commencé ramène à sa leçon, qui parle d'elle-même ; une fois le jeu fini ([finished]), là d'où l'on était parti. */
    fun closeSession(finished: Boolean = false) {
        if (nav.value.openLessons != null && !finished) return nextLesson()
        navigate { copy(openMode = null, openLessons = null) }
        // L'ardoise parle d'elle-même en se rouvrant.
        if (!nav.value.openSlate) sayWhere()
    }

    fun openRoom(theme: ThemeId) {
        navigate { copy(openImagier = true, openRoom = theme, roomIndex = 0) }
        WordCatalog.wordsByTheme(theme).firstOrNull()?.let { nameWord(it, before = "${theme.spokenRoom} ! ") }
    }

    /** Léo va dormir : tout se range, sans un mot. La lettre regardée est gardée pour la prochaine fois. */
    fun putAway() = navigate { NavState(alphabetLetter = alphabetLetter, sessionNonce = sessionNonce) }

    fun closeRoom() {
        navigate { copy(openRoom = null, roomIndex = 0) }
        voice.speakInstruction("Touche une autre image !", "room_close")
    }

    fun prevWord() = turnPage(-1)

    fun nextWord() = turnPage(+1)

    /** L'imagier tourne en rond : après la dernière image revient la première. Une page se tourne quand Léo l'a nommée. */
    private fun turnPage(delta: Int) {
        if (naming.value) return
        val words = state.value.roomWords
        if (words.isEmpty()) return
        val index = (nav.value.roomIndex + delta + words.size) % words.size
        navigate { copy(roomIndex = index) }
        nameWord(words[index])
        markRead(words[index])
    }

    private fun navigate(change: NavState.() -> NavState) {
        hush()
        nav.update(change)
    }

    // ---- Abécédaire ----

    /** Ouvre l'abécédaire à la dernière lettre regardée, d'abord l'initiale du prénom, que Léo dit aussitôt. */
    fun openAlphabet() {
        val letter = state.value.alphabetLetter
        navigate { copy(openAlphabet = true, alphabetLetter = letter, allLetters = false) }
        nameLetter(before = "Les lettres !")
    }

    /** Depuis le choix des lettres, on revient à la lettre ; depuis la lettre, à l'accueil. */
    fun backInAlphabet() {
        if (nav.value.allLetters) {
            navigate { copy(allLetters = false) }
            return
        }
        navigate { copy(openAlphabet = false) }
        sayWhere()
    }

    fun speakLetter() = againLetter { sayLetter() }

    fun showLetter(letter: AlphabetLetter) {
        navigate { copy(alphabetLetter = letter, allLetters = false) }
        nameLetter()
    }

    fun showAllLetters() {
        navigate { copy(allLetters = true) }
        echo.said(CHOOSE_LETTER)
        voice.speakInstruction(CHOOSE_LETTER, "alphabet_all")
    }

    /** L'ardoise magique. Elle parle d'elle-même. */
    fun openSlate() = navigate { copy(openSlate = true) }

    fun closeSlate() {
        navigate { copy(openSlate = false) }
        sayWhere()
    }

    fun prevLetter() = turnLetter(-1)

    fun nextLetter() = turnLetter(+1)

    /** L'abécédaire tourne en rond, comme l'imagier. Une lettre se quitte quand Léo l'a nommée. */
    private fun turnLetter(delta: Int) {
        if (naming.value) return
        val letters = AlphabetContent.letters
        val index = letters.indexOf(shownLetter()) + delta
        navigate { copy(alphabetLetter = letters[(index + letters.size) % letters.size]) }
        nameLetter()
    }

    /** Félicite l'enfant quand sa lettre est tracée. */
    fun praiseTrace() {
        hush()
        val letter = shownLetter()
        voice.speakInstruction("Bravo ! Tu as tracé la lettre ${letter.spokenName} !", "trace_done_${letter.letter}")
    }

    private fun shownLetter(): AlphabetLetter = nav.value.alphabetLetter ?: state.value.alphabetLetter

    private fun repeatAlphabet() {
        if (nav.value.allLetters) return again(CHOOSE_LETTER) { voice.speakInstruction(CHOOSE_LETTER, "alphabet_all") }
        againLetter { sayLetter(after = if (state.value.writes) "$TRACE_LETTER $NEXT_LETTER" else NEXT_LETTER) }
    }

    private inline fun againLetter(say: () -> Unit) = again(shownLetter(), moveOn = NEXT_LETTER, say)

    /** La page s'ouvre : on n'en change pas avant que Léo ait dit le nom de la lettre. */
    private fun nameLetter(before: String? = null) {
        echo.said(shownLetter())
        sayLetter(before, opening = true)
    }

    /** Dit le nom de la lettre affichée puis son mot-repère, comme en classe : « bé », « comme dans banane » ; à partir de la grande section, le son aussi s'il se tient. */
    private fun sayLetter(before: String? = null, after: String? = null, opening: Boolean = false) {
        hush()
        naming.value = opening
        val letter = shownLetter()
        speechJob = viewModelScope.launch {
            if (before != null) {
                voice.speakInstruction(before, "alphabet_open")
                pauseAfterSpeech()
            }
            if (letter.soundId == null) {
                voice.speakInstruction("$SILENT_H_SPOKEN, ${letter.spokenExample}", "alpha_h")
                voice.awaitIdle(NAMING_MOST_MS)
                naming.value = false
            } else {
                voice.speak(letter.toVoiceItem("alpha_sound_${letter.letter}"))
                voice.awaitIdle(NAMING_MOST_MS)
                delay(EXAMPLE_PAUSE_MS)
                naming.value = false
                voice.speakInstruction(if (state.value.level >= SchoolLevel.GRANDE) letter.soundAndExample else letter.spokenExample, "alpha_ex_${letter.letter}")
            }
            if (after != null) {
                pauseAfterSpeech()
                voice.speakInstruction(after, "repeat_alphabet")
            }
        }
    }

    private suspend fun pauseAfterSpeech() {
        voice.awaitIdle()
        delay(EXAMPLE_PAUSE_MS)
    }

    // ---- Mots et syllabes de l'imagier ----

    fun speakWord(word: WordEntry) = again(word.id, NEXT_PICTURE) {
        hush()
        voice.speakInstruction(word.spokenWithArticle, "word_${word.id}")
        markRead(word)
    }

    /** La page s'ouvre : on n'en change pas avant que Léo ait dit son mot. */
    private fun nameWord(word: WordEntry, before: String = "") {
        echo.said(word.id)
        naming.value = true
        speechJob = viewModelScope.launch {
            voice.speakInstruction(before + word.spokenWithArticle, "word_${word.id}")
            voice.awaitIdle(NAMING_MOST_MS)
            naming.value = false
        }
    }

    private fun markRead(word: WordEntry) {
        val profileId = state.value.activeProfile?.id ?: return
        viewModelScope.launch { progressRepo.markWordRead(profileId, word.id) }
    }

    /** Bouton « Réécouter » de l'imagier : lit chaque syllabe du mot en illuminant sa touche, puis le mot entier. */
    private fun speakWordBySyllables(word: WordEntry) = again(word.id, NEXT_PICTURE) {
        hush()
        val profileId = state.value.activeProfile?.id
        speechJob = viewModelScope.launch {
            try {
                // D'une seule syllabe, le mot se dit d'un coup.
                if (word.syllables.size > 1) word.syllables.forEachIndexed { index, syllable ->
                    readingSyllableIndex.value = index
                    voice.speakWordTile(word, syllable, clipId = "syl_seq_${word.id}_$index")
                    voice.awaitIdle()
                    delay(SYLLABLE_PAUSE_MS)
                }
                readingSyllableIndex.value = WHOLE_WORD
                voice.speakInstruction(word.spokenWithArticle, "word_seq_${word.id}")
                voice.awaitIdle()
                delay(WHOLE_WORD_PAUSE_MS)
                if (profileId != null) progressRepo.markWordRead(profileId, word.id)
            } finally {
                readingSyllableIndex.value = null
            }
        }
    }

    /** Prononce une syllabe isolée d'un mot de l'imagier en respectant le contexte phonétique. */
    fun speakWordSyllable(word: WordEntry, syllable: String) = again(word.id to syllable, NEXT_PICTURE) {
        hush()
        val lower = syllable.lowercase()
        voice.speakWordTile(word, syllable, clipId = "syl_clip_${word.id}_$lower", ttsId = "syl_${word.id}_$lower")
    }

    fun createFirstProfile(name: String, avatarId: String, level: SchoolLevel, leftHanded: Boolean) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        // Dès le profil créé, l'accueil s'affiche : la bienvenue ne doit pas y être coupée par un second bonjour.
        greeted = true
        viewModelScope.launch {
            val id = profileRepo.create(clean, avatarId, leftHanded)
            settingsRepo.setSchoolLevel(id, level)
            settingsRepo.setActiveProfileId(id)
            voice.speakInstruction(if (sayable(clean)) "Bienvenue dans Clémo, $clean ! $PLAY_INVITATION" else "Bienvenue dans Clémo ! $PLAY_INVITATION", "welcome")
        }
    }

    /** Ce que la page ouverte change à l'écran. */
    private data class PageView(val nav: NavState, val readingSyllableIndex: Int?, val naming: Boolean, val pointsNext: Boolean, val namedGame: SessionMode?)

    private data class NavState(
        val atGames: Boolean = false,
        val openImagier: Boolean = false,
        val openRoom: ThemeId? = null,
        val openMode: SessionMode? = null,
        val openStep: Int = 1,
        val openLessons: SessionMode? = null,
        val lessonNumber: Int = 0,
        val sessionNonce: Int = 0,
        val openAlphabet: Boolean = false,
        val allLetters: Boolean = false,
        /** Dernière lettre regardée ; nulle au début, où l'abécédaire s'ouvre sur l'initiale de l'enfant. */
        val alphabetLetter: AlphabetLetter? = null,
        val openSlate: Boolean = false,
        val roomIndex: Int = 0,
    )

    companion object {
        /** Valeur de `readingSyllableIndex` quand Léo lit le mot entier : toutes les syllabes s'illuminent. */
        const val WHOLE_WORD = -1

        /** Une seule action à retenir, désignée par sa couleur et sa taille. */
        private const val PLAY_INVITATION = "Appuie sur le gros bouton vert pour jouer !"
        private const val IMAGIER_INVITATION = "Touche une image pour la regarder, ou le bouton vert pour jouer !"
        private const val CHOOSE_GAME = "Choisis une image !"
        private const val CHOOSE_LETTER = "Choisis une lettre !"
        private const val TRACE_LETTER = "À toi de tracer, avec ton doigt !"
        private const val NEXT_LETTER = "Pour une autre lettre, touche la flèche verte !"
        private const val NEXT_PICTURE = "Pour une autre image, touche la flèche verte !"

        /** Même si Android ne dit jamais que la voix a fini, la flèche verte n'attend pas plus longtemps. */
        private const val NAMING_MOST_MS = 5_000L
        private const val EXAMPLE_PAUSE_MS = 180L
        private const val SYLLABLE_PAUSE_MS = 260L
        private const val WHOLE_WORD_PAUSE_MS = 300L
    }
}

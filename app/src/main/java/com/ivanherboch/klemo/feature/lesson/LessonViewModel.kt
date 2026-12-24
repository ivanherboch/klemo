package com.ivanherboch.klemo.feature.lesson

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.LessonCard
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.data.LessonTrack
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.voice.Again
import com.ivanherboch.klemo.voice.Echo
import com.ivanherboch.klemo.voice.SpeechSequence
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.speakWordTile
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
data class LessonUiState(
    val lesson: Lesson,
    val page: Int = 0,
    /** Vrai pendant le choix parmi toutes les leçons. */
    val choosing: Boolean = false,
    /** Leçons déjà faites, dorées dans le choix. */
    val done: Set<Int> = emptySet(),
    val letterStyle: LetterStyle = LetterStyle.UPPERCASE,
    /** Morceau qu'on entend : son rang, ou [WHOLE] quand Léo dit la syllabe ou le mot en entier. */
    val spokenPiece: Int? = null,
    /** Faux tant que Léo n'a pas lu la syllabe ou le mot de la page qui vient de s'ouvrir : la flèche verte attend. */
    val canTurn: Boolean = true,
    /** L'enfant a déjà bien écouté cette page : une main lui montre la flèche verte. */
    val pointsNext: Boolean = false,
    val mediaVolumeZero: Boolean = false,
) {
    val card: LessonCard get() = lesson.cards[page]
    val isFirstPage: Boolean get() = page == 0
    val isLastPage: Boolean get() = page == lesson.cards.lastIndex

    companion object {
        const val WHOLE = -1
    }
}

/**
 * Leçons de syllabes et de mots : deux ou trois pages, une seule chose à la fois, que Léo lit en entier.
 * Rien à réussir ici ; à la dernière page, le bouton vert lance les jeux sur ce qui vient d'être appris.
 */
class LessonViewModel(
    profileRepo: ProfileRepository,
    settingsRepo: SettingsRepository,
    private val voice: Voice,
    clockMs: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val nav = MutableStateFlow<Nav?>(null)

    /** Léo lit la page qui vient de s'ouvrir. */
    private val reading = MutableStateFlow(false)
    private val pointsNext = MutableStateFlow(false)
    private val echo = Echo(clockMs)
    private val spokenPiece = MutableStateFlow<Int?>(null)
    private var openJob: Job? = null
    private var opened: Int? = null
    private var speechJob: Job? = null

    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)

    /** Nul tant que la leçon n'est pas ouverte. */
    val state: StateFlow<LessonUiState?> = combine(activeProfile, nav, spokenPiece, combine(reading, pointsNext, ::Pair), voice.engineInfo) { profile, nav, piece, (reading, pointsNext), info ->
        nav?.let {
            LessonUiState(
                lesson = it.lesson,
                page = it.page,
                choosing = it.choosing,
                done = it.done,
                letterStyle = profile.settings.letterStyle,
                spokenPiece = piece,
                canTurn = !reading,
                pointsNext = pointsNext,
                mediaVolumeZero = info.mediaVolumeZero,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Ouvre la prochaine leçon que l'enfant n'a pas encore faite. Un [opening] déjà connu : Android n'a fait que redessiner l'écran, l'enfant garde sa page. */
    fun open(mode: SessionMode, step: Int, opening: Int? = null) {
        if (opening != null && opening == opened) return
        close()
        opened = opening
        openJob = viewModelScope.launch {
            val profile = activeProfile.first()
            val done = profile.active?.let { profile.settings.lessonsDone[LessonTrack(it.id, mode, step)] }.orEmpty()
            nav.value = Nav(Lessons.next(mode, step, done), done = done.toSet())
            openPage(before = if (mode == SessionMode.SYLLABLES) "On apprend des syllabes !" else "On apprend des mots !")
        }
    }

    fun close() {
        opened = null
        openJob?.cancel()
        hush()
        nav.value = null
    }

    /** L'application passe à l'arrière-plan : Léo se tait. */
    fun onAppPaused() {
        hush()
        voice.stop()
    }

    // ---- Pages ----

    fun nextPage() = turn(+1)

    fun prevPage() = turn(-1)

    private fun turn(delta: Int) {
        val current = nav.value ?: return
        val page = current.page + delta
        if (reading.value || page !in current.lesson.cards.indices) return
        nav.value = current.copy(page = page)
        openPage()
    }

    fun chooseLesson() {
        nav.update { it?.copy(choosing = true) }
        echo.said(CHOOSE)
        speak { say(CHOOSE) }
    }

    fun selectLesson(lesson: Lesson) {
        nav.update { it?.copy(lesson = lesson, page = 0, choosing = false) }
        openPage()
    }

    /** Referme le choix des leçons ; faux s'il n'était pas ouvert. */
    fun backToPage(): Boolean {
        if (nav.value?.choosing != true) return false
        nav.update { it?.copy(choosing = false) }
        openPage()
        return true
    }

    // ---- Léo parle ----

    fun repeat() {
        if (voice.engineInfo.value.mediaVolumeZero) {
            voice.unmute()
            echo.forget()
        }
        if (nav.value?.choosing == true) again(CHOOSE) { speak { say(CHOOSE) } } else again(PAGE) { readPage() }
    }

    /** Commencé, Léo finit ; dit plusieurs fois, il montre la flèche verte, puis se tait ([Echo]). */
    private inline fun again(what: Any, say: () -> Unit) {
        when (echo.ask(what, speaking = speechJob?.isActive == true || voice.speaking.value)) {
            Again.SAY -> say()
            Again.MOVE_ON -> if (nav.value?.choosing != true) {
                speak { say(if (nav.value?.let { it.page == it.lesson.cards.lastIndex } == true) "Touche le bouton vert !" else "Touche la flèche verte !") }
                pointsNext.value = true
            }
            Again.HUSH -> Unit
        }
    }

    /** L'enfant touche un morceau : une lettre de la syllabe, ou une syllabe du mot. */
    fun playPiece(index: Int) {
        val card = currentCard() ?: return
        again(index) {
            speak {
                light(index) {
                    when (card) {
                        is LessonCard.Syllable -> sayPiece(if (index == 0) card.syllable.consonantId else card.syllable.vowelId)
                        is LessonCard.Word -> card.word.syllables.getOrNull(index)?.let { voice.speakWordTile(card.word, it, clipId = "s_piece_$index") }
                    }
                }
            }
        }
    }

    /** L'enfant touche la photo : le mot, en entier. */
    fun playWord() {
        when (val card = currentCard()) {
            is LessonCard.Syllable -> card.example?.let { again(WORD) { speak { say(it.spokenWithArticle) } } }
            is LessonCard.Word -> again(WORD) { speak { sayWhole(card.word) } }
            null -> Unit
        }
    }

    private fun currentCard(): LessonCard? = nav.value?.let { it.lesson.cards[it.page] }

    /** Une voyelle se fait entendre ; une consonne se présente par son nom, bien annoncé : « la lettre… aime ». */
    private suspend fun SpeechSequence.sayPiece(graphemeId: String) {
        val piece = Progression.graphemeById.getValue(graphemeId)
        if (!piece.isConsonant) return saySound(graphemeId)
        if (piece.display.length == 1) say("La lettre")
        sayName(graphemeId)
    }

    /** Une page s'ouvre : on n'en change pas avant que Léo l'ait lue. */
    private fun openPage(before: String? = null) {
        echo.said(PAGE)
        readPage(before, opening = true)
    }

    /** « A… ma ! comme dans maman » ou « un lama : la, ma, un lama », puis ce qu'il faut toucher. */
    private fun readPage(before: String? = null, opening: Boolean = false) {
        val current = nav.value ?: return
        val card = current.lesson.cards[current.page]
        speak(opening) {
            if (before != null) say(before)
            when (card) {
                is LessonCard.Syllable -> {
                    // La voyelle connue, puis la syllabe : l'enfant entend ce que la consonne ajoute, sans son nom.
                    listOf(card.syllable.consonantId, card.syllable.vowelId).forEachIndexed { index, id ->
                        if (!Progression.graphemeById.getValue(id).isConsonant) light(index) { saySound(id) }
                    }
                    light(LessonUiState.WHOLE) { saySyllable(card.syllable) }
                    reading.value = false
                    card.example?.let { say("comme dans ${it.spoken}") }
                }
                is LessonCard.Word -> {
                    sayWhole(card.word)
                    if (card.word.syllables.size > 1) {
                        readSyllables(card.word) { spokenPiece.value = it }
                        finish()
                        reading.value = false
                        sayWhole(card.word)
                    }
                }
            }
            reading.value = false
            when (current.page) {
                current.lesson.cards.lastIndex -> say("Maintenant, on joue ! Touche le bouton vert.")
                0 -> say("Touche la flèche verte !")
            }
        }
    }

    private suspend fun SpeechSequence.sayWhole(word: WordEntry) = light(LessonUiState.WHOLE) { sayWord(word.id) }

    /** Éclaire le morceau [piece] tant qu'on l'entend. */
    private suspend fun SpeechSequence.light(piece: Int, say: suspend () -> Unit) {
        finish()
        spokenPiece.value = piece
        say()
        finish()
        spokenPiece.value = null
    }

    private fun speak(opening: Boolean = false, block: suspend SpeechSequence.() -> Unit) {
        hush()
        reading.value = opening
        speechJob = viewModelScope.launch {
            // Même si Android ne dit jamais que la voix a fini, la flèche verte ne reste pas fermée.
            val patience = if (opening) launch { delay(READING_MOST_MS); reading.value = false } else null
            SpeechSequence(voice).block()
            patience?.cancel()
        }
    }

    private fun hush() {
        speechJob?.cancel()
        speechJob = null
        spokenPiece.value = null
        reading.value = false
        pointsNext.value = false
    }

    private data class Nav(val lesson: Lesson, val done: Set<Int>, val page: Int = 0, val choosing: Boolean = false)

    private companion object {
        const val CHOOSE = "Que veux-tu apprendre ?"
        const val READING_MOST_MS = 15_000L

        // Ce que l'enfant peut faire redire, voir [Echo] ; un morceau est désigné par son rang.
        const val PAGE = "page"
        const val WORD = "word"
    }
}

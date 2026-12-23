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
import com.ivanherboch.klemo.voice.SpeechSequence
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.speakWordTile
import kotlinx.coroutines.Job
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
) : ViewModel() {
    private val nav = MutableStateFlow<Nav?>(null)
    private val spokenPiece = MutableStateFlow<Int?>(null)
    private var openJob: Job? = null
    private var speechJob: Job? = null

    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)

    /** Nul tant que la leçon n'est pas ouverte. */
    val state: StateFlow<LessonUiState?> = combine(activeProfile, nav, spokenPiece, voice.engineInfo) { profile, nav, piece, info ->
        nav?.let {
            LessonUiState(
                lesson = it.lesson,
                page = it.page,
                choosing = it.choosing,
                done = it.done,
                letterStyle = profile.settings.letterStyle,
                spokenPiece = piece,
                mediaVolumeZero = info.mediaVolumeZero,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Ouvre la prochaine leçon que l'enfant n'a pas encore faite. */
    fun open(mode: SessionMode, step: Int) {
        close()
        openJob = viewModelScope.launch {
            val profile = activeProfile.first()
            val done = profile.active?.let { profile.settings.lessonsDone[LessonTrack(it.id, mode, step)] }.orEmpty()
            nav.value = Nav(Lessons.next(mode, step, done), done = done.toSet())
            readPage(before = if (mode == SessionMode.SYLLABLES) "On apprend des syllabes !" else "On apprend des mots !")
        }
    }

    fun close() {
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
        if (page !in current.lesson.cards.indices) return
        nav.value = current.copy(page = page)
        readPage()
    }

    fun chooseLesson() {
        nav.update { it?.copy(choosing = true) }
        speak { say(CHOOSE) }
    }

    fun selectLesson(lesson: Lesson) {
        nav.update { it?.copy(lesson = lesson, page = 0, choosing = false) }
        readPage()
    }

    /** Referme le choix des leçons ; faux s'il n'était pas ouvert. */
    fun backToPage(): Boolean {
        if (nav.value?.choosing != true) return false
        nav.update { it?.copy(choosing = false) }
        readPage()
        return true
    }

    // ---- Léo parle ----

    fun repeat() {
        if (voice.engineInfo.value.mediaVolumeZero) voice.unmute()
        if (nav.value?.choosing == true) speak { say(CHOOSE) } else readPage()
    }

    /** L'enfant touche un morceau : une lettre de la syllabe, ou une syllabe du mot. */
    fun playPiece(index: Int) {
        val card = currentCard() ?: return
        speak {
            light(index) {
                when (card) {
                    is LessonCard.Syllable -> sayPiece(if (index == 0) card.syllable.consonantId else card.syllable.vowelId)
                    is LessonCard.Word -> card.word.syllables.getOrNull(index)?.let { voice.speakWordTile(card.word, it, clipId = "s_piece_$index") }
                }
            }
        }
    }

    /** L'enfant touche la photo : le mot, en entier. */
    fun playWord() {
        when (val card = currentCard()) {
            is LessonCard.Syllable -> card.example?.let { speak { say(it.spokenWithArticle) } }
            is LessonCard.Word -> speak { sayWhole(card.word) }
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

    /** « A… ma ! comme dans maman » ou « un lama : la, ma, un lama », puis ce qu'il faut toucher. */
    private fun readPage(before: String? = null) {
        val current = nav.value ?: return
        val card = current.lesson.cards[current.page]
        speak {
            if (before != null) say(before)
            when (card) {
                is LessonCard.Syllable -> {
                    // La voyelle connue, puis la syllabe : l'enfant entend ce que la consonne ajoute, sans son nom.
                    listOf(card.syllable.consonantId, card.syllable.vowelId).forEachIndexed { index, id ->
                        if (!Progression.graphemeById.getValue(id).isConsonant) light(index) { saySound(id) }
                    }
                    light(LessonUiState.WHOLE) { saySyllable(card.syllable) }
                    card.example?.let { say("comme dans ${it.spoken}") }
                }
                is LessonCard.Word -> {
                    sayWhole(card.word)
                    if (card.word.syllables.size > 1) {
                        readSyllables(card.word) { spokenPiece.value = it }
                        sayWhole(card.word)
                    }
                }
            }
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

    private fun speak(block: suspend SpeechSequence.() -> Unit) {
        hush()
        speechJob = viewModelScope.launch { SpeechSequence(voice).block() }
    }

    private fun hush() {
        speechJob?.cancel()
        speechJob = null
        spokenPiece.value = null
    }

    private data class Nav(val lesson: Lesson, val done: Set<Int>, val page: Int = 0, val choosing: Boolean = false)

    private companion object {
        const val CHOOSE = "Que veux-tu apprendre ?"
    }
}

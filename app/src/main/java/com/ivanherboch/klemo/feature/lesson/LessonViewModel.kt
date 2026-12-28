package com.ivanherboch.klemo.feature.lesson

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.LessonCard
import com.ivanherboch.klemo.content.LessonPath
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.activeProfileFlow
import com.ivanherboch.klemo.data.of
import com.ivanherboch.klemo.voice.SpeechSequence
import com.ivanherboch.klemo.voice.Talk
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.spokenPiece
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
    /** Les leçons ouvertes à l'enfant : ce que montre le choix. */
    val lessons: List<Lesson> = listOf(lesson),
    val letterStyle: LetterStyle = LetterStyle.UPPERCASE,
    /** Morceau qu'on entend : son rang, ou [SpeechSequence.WHOLE] quand Léo dit la syllabe ou le mot en entier. */
    val spokenPiece: Int? = null,
    /** Faux tant que Léo n'a pas lu la syllabe ou le mot de la page qui vient de s'ouvrir : la flèche verte attend. */
    val canTurn: Boolean = true,
    /** L'enfant a déjà bien écouté cette page : une main lui montre la flèche verte. */
    val pointsNext: Boolean = false,
    val mediaVolumeZero: Boolean = false,
) {
    val card: LessonCard get() = lesson.cards[page]
    val isLastPage: Boolean get() = page == lesson.cards.lastIndex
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
    private val spokenPiece = MutableStateFlow<Int?>(null)
    private var openJob: Job? = null
    private var opened: Int? = null
    private var patience: Job? = null

    /** Quand Léo passe à autre chose, le morceau éclairé s'éteint et la page peut se tourner. */
    private val talk = Talk(voice, viewModelScope, clockMs, onHush = {
        spokenPiece.value = null
        reading.value = false
        patience?.cancel()
        pointsNext.value = false
    })

    private val activeProfile = activeProfileFlow(profileRepo, settingsRepo)

    /** Nul tant que la leçon n'est pas ouverte. */
    val state: StateFlow<LessonUiState?> = combine(activeProfile, nav, spokenPiece, combine(reading, pointsNext, ::Pair), voice.engineInfo) { profile, nav, piece, (reading, pointsNext), info ->
        nav?.let {
            LessonUiState(
                lesson = it.lesson,
                page = it.page,
                choosing = it.choosing,
                lessons = it.lessons,
                letterStyle = profile.settings.letterStyle,
                spokenPiece = piece,
                canTurn = !reading,
                pointsNext = pointsNext,
                mediaVolumeZero = info.mediaVolumeZero,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Ouvre, à l'étape [step], la prochaine leçon que l'enfant n'a pas encore faite. Un [opening] déjà connu : Android n'a fait que redessiner l'écran, l'enfant garde sa page. */
    fun open(mode: SessionMode, step: Int, opening: Int? = null) {
        if (opening != null && opening == opened) return
        close()
        opened = opening
        openJob = viewModelScope.launch {
            val profile = activeProfile.first()
            val path = LessonPath(mode, profile.settings.readingOf(profile.active, step), profile.settings.lessonsDone.of(profile.active?.id, mode))
            val next = path.next()
            nav.value = Nav(next, path.around(next, MOST_CHOICES))
            openPage(before = if (mode == SessionMode.SYLLABLES) "On apprend des syllabes !" else "On apprend des mots !")
        }
    }

    fun close() {
        opened = null
        openJob?.cancel()
        talk.hush()
        nav.value = null
    }

    /** L'application passe à l'arrière-plan : Léo se tait. */
    fun onAppPaused() {
        talk.stop()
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
        talk.said(CHOOSE)
        talk.say(CHOOSE)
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
        talk.unmute()
        if (nav.value?.choosing == true) again(CHOOSE) { talk.say(CHOOSE) } else again(PAGE) { readPage() }
    }

    /** L'enfant touche encore [what] : Léo le redit, puis montre la flèche verte, puis se tait ([Talk.again]). */
    private fun again(what: Any, say: () -> Unit) = talk.again(
        what,
        moveOn = {
            val open = nav.value
            if (open?.choosing != true) {
                talk.say(if (open != null && open.page == open.lesson.cards.lastIndex) "Touche le bouton vert !" else "Touche la flèche verte !")
                pointsNext.value = true
            }
        },
        say = say,
    )

    /** L'enfant touche un morceau : une lettre de la syllabe, ou une syllabe du mot. */
    fun playPiece(index: Int) {
        val card = currentCard() ?: return
        again(index) {
            talk.tell {
                light(index) {
                    when (card) {
                        is LessonCard.Syllable -> card.syllable.pieces[index].let { piece -> piece.alone?.let { say(it) } ?: piece.heard.forEach { sayLetter(it) } }
                        is LessonCard.Word -> say(card.word.spokenPiece(index))
                    }
                }
            }
        }
    }

    /** L'enfant touche la photo : le mot, en entier. */
    fun playWord() {
        when (val card = currentCard()) {
            is LessonCard.Syllable -> card.example?.let { again(WORD) { talk.say(it.spokenWithArticle) } }
            is LessonCard.Word -> again(WORD) { talk.tell { sayWhole(card.word) } }
            null -> Unit
        }
    }

    private fun currentCard(): LessonCard? = nav.value?.let { it.lesson.cards[it.page] }

    /** Une voyelle se fait entendre ; une consonne se présente par son nom, bien annoncé : « la lettre… aime ». */
    private suspend fun SpeechSequence.sayLetter(graphemeId: String) {
        val piece = Progression.graphemeById.getValue(graphemeId)
        if (!piece.isConsonant) return saySound(graphemeId)
        if (piece.display.length == 1) say("La lettre")
        sayName(graphemeId)
    }

    /** Une page s'ouvre : on n'en change pas avant que Léo l'ait lue. */
    private fun openPage(before: String? = null) {
        talk.said(PAGE)
        readPage(before, opening = true)
    }

    /** « A… ma ! comme dans maman » ou « un lama : la, ma, un lama », puis ce qu'il faut toucher. */
    private fun readPage(before: String? = null, opening: Boolean = false) {
        val current = nav.value ?: return
        val card = current.lesson.cards[current.page]
        talk.tell(prepare = { if (opening) startReading() }) {
            if (before != null) say(before)
            when (card) {
                is LessonCard.Syllable -> {
                    // La voyelle connue, puis la syllabe : l'enfant entend ce que la consonne ajoute, sans son nom.
                    card.syllable.pieces.forEachIndexed { index, piece -> piece.alone?.let { light(index) { say(it) } } }
                    light(SpeechSequence.WHOLE) { saySyllable(card.syllable) }
                    reading.value = false
                    card.example?.let { say("comme dans ${it.spoken}") }
                }
                is LessonCard.Word -> {
                    sayWhole(card.word)
                    if (card.word.heardPieces.size > 1) {
                        readSyllables(card.word) {
                            if (it != null) beHeard()
                            spokenPiece.value = it
                        }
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

    private suspend fun SpeechSequence.sayWhole(word: WordEntry) = light(SpeechSequence.WHOLE) { sayWord(word.id) }

    /** Éclaire le morceau [piece] tant qu'on l'entend. */
    private suspend fun SpeechSequence.light(piece: Int, say: suspend () -> Unit) {
        finish()
        beHeard()
        spokenPiece.value = piece
        say()
        finish()
        spokenPiece.value = null
    }

    /** La flèche verte attend la fin de la lecture, mais pas toujours : Android ne dit pas à coup sûr que la voix a fini. */
    private fun startReading() {
        reading.value = true
        beHeard()
    }

    /** Une parole commence, et aucune ne dure plus de [READING_MOST_MS] : au-delà, la voix est en panne. Ce n'est pas le temps qu'a l'enfant pour lire, qui n'est jamais compté. */
    private fun beHeard() {
        if (!reading.value) return
        patience?.cancel()
        patience = viewModelScope.launch {
            delay(READING_MOST_MS)
            reading.value = false
        }
    }

    private data class Nav(val lesson: Lesson, val lessons: List<Lesson>, val page: Int = 0, val choosing: Boolean = false)

    private companion object {
        const val CHOOSE = "Que veux-tu apprendre ?"
        const val READING_MOST_MS = 6_000L

        /** Assez pour toutes les leçons d'une étape, et l'écran les montre sans défiler. */
        const val MOST_CHOICES = 20

        // Ce que l'enfant peut faire redire, voir [Talk.again] ; un morceau est désigné par son rang.
        const val PAGE = "page"
        const val WORD = "word"
    }
}

package com.ivanherboch.klemo.content

/** Nature du retour pédagogique (non punitif). */
enum class FeedbackKind {
    NONE,
    TRY_AGAIN,
    FEWER_CHOICES,
    SHOW_ANSWER,
    CORRECT,
}

/** Résultat d'une tentative pour permettre au ViewModel de persister la révision espacée. */
data class AttemptResult(
    val state: ExerciseSessionState,
    val solved: Boolean = false,
    val recordSuccess: Boolean = false,
    val needsPractice: Boolean = false,
    val feedback: FeedbackKind = state.feedback,
) {
    /** Ce que cette réponse apprend sur l'enfant ; nul tant que l'exercice n'est pas fini. Un exercice repris ne compte pas deux fois. */
    val outcome: Outcome?
        get() = when {
            state.current?.isRetry == true -> null
            needsPractice -> Outcome.SHOWN
            !recordSuccess -> null
            // Allégé pour souffler, il était plus facile que ce que l'enfant sait déjà faire.
            state.attemptsOnCurrent == 0 -> Outcome.ALONE.takeUnless { state.current?.id == state.easedId }
            else -> Outcome.HELPED
        }
}

/** État immuable d'une séance d'exercices (aucune dépendance Android). */
data class ExerciseSessionState(
    val mode: SessionMode,
    val queue: List<Exercise>,
    /** Leçon apprise juste avant, que cette séance fait pratiquer ; nulle pour les autres séances. */
    val lesson: Lesson? = null,
    val index: Int = 0,
    val totalPlanned: Int = queue.size,
    val completedOriginalIds: Set<String> = emptySet(),
    val attemptsOnCurrent: Int = 0,
    val eliminatedIds: Set<String> = emptySet(),
    val triedWrongIds: Set<String> = emptySet(),
    /** Le dernier choix touché à tort : c'est lui qui fait « non ». */
    val lastWrongId: String? = null,
    val feedback: FeedbackKind = FeedbackKind.NONE,
    val revealCorrect: Boolean = false,
    val assembledTiles: List<String> = emptyList(),
    val lastWrongTiles: List<String> = emptyList(),
    /** Pièces déjà posées sur le plateau, dans l'ordre : le numéro de la pièce, puis celui de sa place. */
    val placed: Map<Int, Int> = emptyMap(),
    /** Page ouverte d'un album. */
    val page: Int = 0,
    val practicedGraphemes: Set<String> = emptySet(),
    val needsPracticeGraphemes: Set<String> = emptySet(),
    val newlyMasteredGraphemes: Set<String> = emptySet(),
    val celebratedKlemo: Boolean = false,
    /** Savoir-faire acquis de l'enfant : de quoi souffler après deux jeux difficiles. */
    val sure: Set<Skill> = emptySet(),
    /** Jeux de suite où il a fallu aider. */
    val stumblesInRow: Int = 0,
    /** Le jeu que la séance vient d'alléger. */
    val easedId: String? = null,
    /** Léo ira dormir après cette séance : à la fin, rien ne propose de rejouer. */
    val isLast: Boolean = false,
) {
    val current: Exercise? get() = queue.getOrNull(index)
    val finished: Boolean get() = index >= queue.size

    /** Réponse trouvée ou montrée : l'exercice en cours n'attend plus rien de l'enfant. */
    val isSettled: Boolean get() = feedback == FeedbackKind.CORRECT || revealCorrect

    /** L'enfant vient de se tromper et peut réessayer. */
    val isMistake: Boolean get() = feedback == FeedbackKind.TRY_AGAIN || feedback == FeedbackKind.FEWER_CHOICES
    val progressCount: Int get() = completedOriginalIds.size.coerceAtMost(totalPlanned)
}

/**
 * Moteur de séance pure Kotlin appliquant l'étayage bienveillant en 3 essais :
 * - 1re erreur : réécouter et réessayer ;
 * - 2e erreur : moins de choix (réduit à 2 choix pour un QCM, ou retire un distracteur en construction) ;
 *   s'il n'y a rien à retirer (2 choix dès le départ), la réponse est montrée tout de suite ;
 * - 3e erreur : montrer la réponse + replanifier l'exercice, en plus simple, plus tard dans la séance (sans jamais punir).
 */
object SessionEngine {

    fun start(mode: SessionMode, exercises: List<Exercise>, lesson: Lesson? = null, sure: Set<Skill> = emptySet()): ExerciseSessionState =
        ExerciseSessionState(mode = mode, queue = exercises, lesson = lesson, sure = sure)

    /** Tuiles attendues pour les exercices de construction, syllabes à frapper ou suite à réciter. */
    fun expectedTiles(ex: Exercise): List<String>? = when (ex) {
        is Exercise.SyllableBuild ->
            listOf(ex.target.consonantId, ex.target.vowelId).map { Progression.displayToken(it).lowercase() }
        is Exercise.WordBuildSyllables -> WordCatalog.byId.getValue(ex.wordId).syllables.map { it.lowercase() }
        is Exercise.SyllableDrum -> OralWords.syllables(ex.wordId)
        is Exercise.Recite -> ex.items
        else -> null
    }

    fun submitChoice(state: ExerciseSessionState, choiceId: String): AttemptResult {
        val ex = state.current ?: return AttemptResult(state)
        val (correctId, allChoices) = choiceSpec(ex) ?: return AttemptResult(state)
        return when {
            // Si la réponse vient déjà d'être révélée, toucher la bonne réponse permet simplement d'avancer.
            state.revealCorrect ->
                if (choiceId == correctId) AttemptResult(state.solvedBy(ex), solved = true)
                else AttemptResult(state, feedback = FeedbackKind.SHOW_ANSWER)
            state.feedback == FeedbackKind.CORRECT -> AttemptResult(state, solved = true)
            choiceId == correctId -> success(state, ex)
            else -> {
                val marked = state.copy(triedWrongIds = state.triedWrongIds + choiceId, lastWrongId = choiceId)
                mistake(state, ex, retry = marked, revealed = marked) {
                    // Ramène à 2 choix (la bonne réponse + 1 seul distracteur), en retirant d'abord celui qui vient d'être touché.
                    val wrong = allChoices.filter { it != correctId && it !in state.eliminatedIds }
                    wrong.sortedBy { it != choiceId }.take((wrong.size - 1).coerceAtLeast(0))
                }
            }
        }
    }

    fun tapBuildTile(state: ExerciseSessionState, tile: String): AttemptResult {
        val ex = state.current ?: return AttemptResult(state)
        val expected = expectedTiles(ex) ?: return AttemptResult(state)
        if (state.revealCorrect || state.feedback == FeedbackKind.CORRECT) return AttemptResult(state, solved = true)
        if (state.assembledTiles.size >= expected.size) return AttemptResult(state)

        val placed = state.assembledTiles + tile.lowercase()
        val assembled = state.copy(assembledTiles = placed, lastWrongTiles = emptyList())
        if (placed.size < expected.size) return AttemptResult(assembled.copy(feedback = FeedbackKind.NONE))
        if (placed == expected) return success(assembled, ex)

        // Les premières tuiles bien placées restent en place : l'enfant ne recommence que ce qui coince.
        val correctPrefix = placed.zip(expected).takeWhile { (got, wanted) -> got == wanted }.map { it.first }
        return mistake(
            state,
            ex,
            retry = state.copy(assembledTiles = correctPrefix, lastWrongTiles = placed),
            revealed = state.copy(assembledTiles = expected, lastWrongTiles = emptyList()),
        ) {
            listOfNotNull(tilePool(ex).firstOrNull { it.lowercase() !in expected && it !in state.eliminatedIds })
        }
    }

    /** Un coup de tambour ou un wagon de plus : la suite vient toujours, quel que soit l'endroit touché. */
    fun tapNext(state: ExerciseSessionState): AttemptResult {
        val ex = state.current?.takeIf { it is Exercise.SyllableDrum || it is Exercise.Recite } ?: return AttemptResult(state)
        val next = expectedTiles(ex)?.getOrNull(state.assembledTiles.size)
        return if (next == null) AttemptResult(state) else tapBuildTile(state, next)
    }

    /**
     * Pose la pièce [piece] sur la place [spot]. Mal posée, elle revient et l'enfant recommence autant qu'il veut : ici, rien n'est retiré ni
     * montré d'office, c'est l'écran qui aide de plus en plus.
     */
    fun place(state: ExerciseSessionState, piece: Int, spot: Int): AttemptResult {
        val ex = state.current as? Exercise.Arrange ?: return AttemptResult(state)
        if (state.isSettled || piece !in ex.pieces.indices || piece in state.placed || !ex.isFree(spot, state.placed)) return AttemptResult(state)
        if (!ex.accepts(piece, spot, state.placed)) return AttemptResult(state.copy(attemptsOnCurrent = state.attemptsOnCurrent + 1, feedback = FeedbackKind.TRY_AGAIN))
        val next = state.copy(placed = state.placed + (piece to spot), feedback = FeedbackKind.NONE)
        return if (next.placed.size == ex.goal) success(next, ex) else AttemptResult(next)
    }

    /** Tourne une page de l'album ; à la dernière, l'état ne change pas. */
    fun turnPage(state: ExerciseSessionState): ExerciseSessionState {
        val book = (state.current as? Exercise.Album)?.book ?: return state
        return state.copy(page = (state.page + 1).coerceAtMost(book.pages - 1))
    }

    fun removeBuildSlot(state: ExerciseSessionState, slotIndex: Int): ExerciseSessionState {
        if (state.revealCorrect || state.feedback == FeedbackKind.CORRECT) return state
        if (slotIndex !in state.assembledTiles.indices) return state
        return state.copy(
            assembledTiles = state.assembledTiles.filterIndexed { i, _ -> i != slotIndex },
            feedback = FeedbackKind.NONE,
        )
    }

    /** Fin d'une leçon ou d'un exercice à geste (tracé, glissement) : il ne connaît pas l'erreur. */
    fun completeInteractive(state: ExerciseSessionState): AttemptResult {
        val ex = state.current ?: return AttemptResult(state)
        return if (state.feedback == FeedbackKind.CORRECT) AttemptResult(state, solved = true) else success(state, ex)
    }

    /** L'enfant a essayé plusieurs fois d'écrire : on passe à la suite, sans fêter un signe que Léo n'a pas reconnu. */
    fun leaveInteractive(state: ExerciseSessionState): ExerciseSessionState =
        state.current?.let { state.copy(completedOriginalIds = state.completedOriginalIds + it.id) } ?: state

    fun markNewlyMastered(state: ExerciseSessionState, ids: Set<String>): ExerciseSessionState =
        state.copy(newlyMasteredGraphemes = state.newlyMasteredGraphemes + ids)

    fun advance(state: ExerciseSessionState): ExerciseSessionState {
        val ex = state.current
        val stumbles = when {
            ex?.skill == null || ex.isRetry -> state.stumblesInRow
            state.revealCorrect || state.attemptsOnCurrent > 0 -> state.stumblesInRow + 1
            else -> 0
        }
        return if (stumbles < STUMBLES_BEFORE_RELIEF) moveOn(state.copy(stumblesInRow = stumbles)) else moveOn(relieved(state.copy(stumblesInRow = 0)))
    }

    /**
     * Deux jeux difficiles de suite : l'enfant souffle. Un geste ou un jeu qu'il réussit passe devant, avec la leçon qui l'accompagne ; s'il n'en reste pas,
     * le prochain jeu n'a plus que deux choix.
     */
    private fun relieved(state: ExerciseSessionState): ExerciseSessionState {
        val done = state.queue.take(state.index + 1)
        val left = parts(state.queue.drop(state.index + 1))
        val easy = left.firstOrNull { part -> part.all { !it.isRetry && (it.skill == null || it.skill in state.sure) } }
        if (easy != null) return state.copy(queue = done + easy + (left - setOf(easy)).flatten())
        val next = left.flatten().firstOrNull { it.skill != null && !it.isRetry } ?: return state
        val eased = simplified(next)
        return if (eased == next) state else state.copy(queue = state.queue.map { if (it.id == next.id) eased else it }, easedId = next.id)
    }

    /** Une leçon, un album ou un mot à frapper ne se sépare pas du jeu qui suit. */
    private fun Exercise.leadsTo(next: Exercise): Boolean = skill == null && practises == next.practises

    private fun parts(queue: List<Exercise>): List<List<Exercise>> = queue.fold(emptyList()) { parts, ex ->
        if (parts.lastOrNull()?.last()?.leadsTo(ex) == true) parts.dropLast(1) + listOf(parts.last() + ex) else parts + listOf(listOf(ex))
    }

    private fun moveOn(state: ExerciseSessionState): ExerciseSessionState = state.copy(
        index = (state.index + 1).coerceAtMost(state.queue.size),
        attemptsOnCurrent = 0,
        eliminatedIds = emptySet(),
        triedWrongIds = emptySet(),
        lastWrongId = null,
        feedback = FeedbackKind.NONE,
        revealCorrect = false,
        assembledTiles = emptyList(),
        lastWrongTiles = emptyList(),
        placed = emptyMap(),
        page = 0,
    )

    /** Réponse correcte et liste complète des identifiants proposés pour les exercices à choix. */
    internal fun choiceSpec(ex: Exercise): Pair<String, List<String>>? = when (ex) {
        is Exercise.LetterListenChoose -> ex.graphemeId to ex.choices
        is Exercise.LetterPictureMatch -> ex.correctWordId to ex.choiceWordIds
        is Exercise.SyllableListenChoose -> ex.target.id to ex.choices.map { it.id }
        is Exercise.WordMatchPicture -> ex.wordId to ex.choiceWordIds
        is Exercise.WordListenChoose -> ex.wordId to ex.choiceWordIds
        is Exercise.WordOddOneOut -> ex.oddWordId to ex.choiceWordIds
        is Exercise.SyllableCount -> OralWords.count(ex.wordId).toString() to ex.choices.map { it.toString() }
        is Exercise.RobotWord -> ex.wordId to ex.choiceWordIds
        is Exercise.PickCard -> ex.right.toString() to ex.cards.indices.map { it.toString() }
        // Tout Léo se touche : après deux erreurs, il ne reste que deux ronds.
        is Exercise.TouchLeo -> ex.part.name to LeoPart.entries.map { it.name }
        else -> null
    }

    private fun tilePool(ex: Exercise): List<String> = when (ex) {
        is Exercise.SyllableBuild -> ex.tilePool
        is Exercise.WordBuildSyllables -> ex.tilePool
        else -> emptyList()
    }

    private fun ExerciseSessionState.solvedBy(ex: Exercise): ExerciseSessionState = copy(
        feedback = FeedbackKind.CORRECT,
        practicedGraphemes = practicedGraphemes + ex.targetGraphemeIds,
        celebratedKlemo = celebratedKlemo || ex.targetWordId == WordCatalog.KLEMO_ID,
    )

    /** Exercice réussi par l'enfant lui-même : il compte dans la séance et dans la révision espacée. */
    private fun success(state: ExerciseSessionState, ex: Exercise): AttemptResult {
        val solved = state.solvedBy(ex)
        return AttemptResult(
            solved.copy(completedOriginalIds = solved.completedOriginalIds + ex.id.removeSuffix(RETRY_SUFFIX)),
            solved = true,
            recordSuccess = true,
        )
    }

    /**
     * Les 3 paliers d'aide, communs à tous les exercices. [retry] : l'état où l'erreur est visible et l'enfant peut
     * recommencer ; [revealed] : l'état où la réponse est montrée ; [toEliminate] : les pièges à retirer au 2e palier.
     */
    private fun mistake(
        state: ExerciseSessionState,
        ex: Exercise,
        retry: ExerciseSessionState,
        revealed: ExerciseSessionState,
        toEliminate: () -> List<String>,
    ): AttemptResult {
        val attempts = state.attemptsOnCurrent + 1
        val traps = if (attempts == 2) toEliminate() else emptyList()
        return when {
            attempts == 1 -> AttemptResult(retry.copy(attemptsOnCurrent = attempts, feedback = FeedbackKind.TRY_AGAIN))
            traps.isNotEmpty() -> AttemptResult(
                retry.copy(
                    attemptsOnCurrent = attempts,
                    eliminatedIds = state.eliminatedIds + traps,
                    feedback = FeedbackKind.FEWER_CHOICES,
                ),
            )
            else -> AttemptResult(
                revealed.copy(
                    queue = easierQueue(state, ex, revealed.triedWrongIds),
                    attemptsOnCurrent = attempts,
                    revealCorrect = true,
                    feedback = FeedbackKind.SHOW_ANSWER,
                    practicedGraphemes = state.practicedGraphemes + ex.targetGraphemeIds,
                    needsPracticeGraphemes = state.needsPracticeGraphemes + ex.targetGraphemeIds,
                ),
                needsPractice = true,
            )
        }
    }

    /**
     * Léo a dû montrer la réponse : les jeux du même savoir-faire qui restent n'ont plus que deux choix, et le même exercice
     * revient trois écrans plus loin, une seule fois, sans le piège où l'enfant est tombé. Il ne se glisse pas entre une leçon ou un album et leur jeu.
     */
    private fun easierQueue(state: ExerciseSessionState, ex: Exercise, tried: Set<String>): List<Exercise> {
        val queue = state.queue.mapIndexedTo(mutableListOf()) { i, other ->
            if (i > state.index && ex.skill != null && other.skill == ex.skill) simplified(other) else other
        }
        if (ex.isRetry) return queue
        var place = (state.index + 3).coerceAtMost(queue.size)
        while (place < queue.size && queue[place - 1].leadsTo(queue[place])) place++
        queue.add(place, simplified(ex, avoid = tried).withId(ex.id + RETRY_SUFFIX))
        return queue
    }

    /** Un seul piège, si possible en dehors de [avoid] ; pour un mot à construire, seulement ses syllabes. */
    private fun simplified(ex: Exercise, avoid: Set<String> = emptySet()): Exercise {
        val (right, choices) = choiceSpec(ex)?.let { (correctId, all) -> setOf(correctId) to all }
            ?: (expectedTiles(ex).orEmpty().toSet() to tilePool(ex).map { it.lowercase() })
        val traps = if (ex is Exercise.WordBuildSyllables) emptyList() else choices.filter { it !in right }.sortedBy { it in avoid }.take(1)
        return ex.keeping(right + traps)
    }
}

private const val RETRY_SUFFIX = "_retry"
private const val STUMBLES_BEFORE_RELIEF = 2

/** L'exercice revient après avoir été montré. */
private val Exercise.isRetry: Boolean get() = id.endsWith(RETRY_SUFFIX)

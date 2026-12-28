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
    val celebratedKlemo: Boolean = false,
    /** Savoir-faire acquis de l'enfant : de quoi souffler après deux jeux difficiles. */
    val sure: Set<Skill> = emptySet(),
    /** Jeux de suite où il a fallu aider. */
    val stumblesInRow: Int = 0,
    /** Le jeu que la séance vient d'alléger. */
    val easedId: String? = null,
    /** Léo ira dormir après cette séance : à la fin, rien ne propose de rejouer. */
    val isLast: Boolean = false,
    /** Il reste assez de temps de jeu pour une autre séance entière. */
    val hasTime: Boolean = true,
    /** La fin s'entend : voir `Fanfare`. */
    val fanfare: Boolean = false,
    /** Une autre question de chaque savoir-faire, pour reprendre plus loin ce que Léo a dû montrer ; nul si c'est la même qui revient. Voir [StepGenerator.compose]. */
    val spares: Map<Skill, Exercise>? = null,
    /** Léo a posé lui-même une pièce que l'enfant n'arrivait pas à placer. */
    val placedByLeo: Boolean = false,
) {
    val current: Exercise? get() = queue.getOrNull(index)
    val finished: Boolean get() = index >= queue.size

    /** Réponse trouvée ou montrée : l'exercice en cours n'attend plus rien de l'enfant. */
    val isSettled: Boolean get() = feedback == FeedbackKind.CORRECT || revealCorrect

    /** L'enfant vient de se tromper et peut réessayer. */
    val isMistake: Boolean get() = feedback == FeedbackKind.TRY_AGAIN || feedback == FeedbackKind.FEWER_CHOICES
    val progressCount: Int get() = completedOriginalIds.size.coerceAtMost(totalPlanned)

    /** Une fois finie, la séance propose la suite s'il reste de quoi en finir une autre ; jamais en maternelle. */
    fun canGoOn(level: SchoolLevel): Boolean = !level.isNursery && !isLast && hasTime
}

/**
 * Moteur de séance pure Kotlin appliquant l'étayage bienveillant en 3 essais :
 * - 1re erreur : réécouter et réessayer ;
 * - 2e erreur : moins de choix (réduit à 2 choix pour un QCM, ou retire un distracteur en construction) ;
 *   s'il n'y a rien à retirer (2 choix dès le départ), ou si tous les pièges ont déjà été touchés, la réponse est montrée tout de suite :
 *   trouver la dernière carte qui reste n'apprend rien ;
 * - 3e erreur : montrer la réponse + replanifier l'exercice, en plus simple, plus tard dans la séance (sans jamais punir).
 */
object SessionEngine {

    fun start(mode: SessionMode, exercises: List<Exercise>, lesson: Lesson? = null, sure: Set<Skill> = emptySet(), spares: Map<Skill, Exercise>? = null): ExerciseSessionState =
        ExerciseSessionState(mode = mode, queue = exercises, lesson = lesson, sure = sure, spares = spares)

    fun submitChoice(state: ExerciseSessionState, choiceId: String): AttemptResult {
        val ex = state.current ?: return AttemptResult(state)
        val (correctId, allChoices) = ex.answers ?: return AttemptResult(state)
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
                    // Ramène à 2 choix : la bonne réponse et un piège qu'il n'a pas encore touché, s'il en reste un.
                    val wrong = allChoices.filter { it != correctId && it !in state.eliminatedIds }
                    val left = wrong.lastOrNull { it !in marked.triedWrongIds }
                    if (left == null) emptyList() else wrong - left
                }
            }
        }
    }

    fun tapBuildTile(state: ExerciseSessionState, tile: String): AttemptResult {
        val ex = state.current ?: return AttemptResult(state)
        val expected = ex.expectedTiles ?: return AttemptResult(state)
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
            listOfNotNull(ex.tilePool.firstOrNull { it.lowercase() !in expected && it !in state.eliminatedIds })
        }
    }

    /** Un wagon de plus : la suite vient toujours, quel que soit l'endroit touché. */
    fun tapNext(state: ExerciseSessionState): AttemptResult {
        val next = (state.current as? Exercise.Recite)?.expectedTiles?.getOrNull(state.assembledTiles.size)
        return if (next == null) AttemptResult(state) else tapBuildTile(state, next)
    }

    /** Un coup de tambour : la syllabe suivante. Un coup de trop, et tout est à refaire : savoir s'arrêter quand le mot est fini, c'est tout l'exercice. */
    fun beat(state: ExerciseSessionState): AttemptResult {
        val syllables = (state.current as? Exercise.SyllableDrum)?.expectedTiles ?: return AttemptResult(state)
        if (state.isSettled) return AttemptResult(state)
        val next = syllables.getOrNull(state.assembledTiles.size) ?: return missedBeats(state)
        return AttemptResult(state.copy(assembledTiles = state.assembledTiles + next, feedback = FeedbackKind.NONE))
    }

    /** Le tambour se tait. Le mot entier y est : c'est gagné, sauf si l'enfant a tapé en rafale ([hurried]). S'il manque des coups, rien ne presse : il finira. */
    fun drumRests(state: ExerciseSessionState, hurried: Boolean): AttemptResult {
        val ex = state.current as? Exercise.SyllableDrum ?: return AttemptResult(state)
        return when {
            state.isSettled || state.assembledTiles.isEmpty() -> AttemptResult(state)
            hurried -> missedBeats(state)
            state.assembledTiles.size < ex.expectedTiles.size -> AttemptResult(state)
            else -> success(state, ex)
        }
    }

    /** Léo recommence le mot depuis le début : les coups déjà donnés ne comptent plus. */
    fun forgetBeats(state: ExerciseSessionState): ExerciseSessionState =
        if (state.current is Exercise.SyllableDrum && !state.isSettled) state.copy(assembledTiles = emptyList()) else state

    /** L'enfant recommence ; à la troisième erreur, Léo frappe le mot lui-même et la séance continue. */
    private fun missedBeats(state: ExerciseSessionState): AttemptResult {
        val ex = state.current as Exercise.SyllableDrum
        val tried = state.copy(attemptsOnCurrent = state.attemptsOnCurrent + 1)
        if (tried.attemptsOnCurrent < TRIES) return AttemptResult(tried.copy(assembledTiles = emptyList(), feedback = FeedbackKind.TRY_AGAIN))
        return AttemptResult(
            tried.copy(assembledTiles = ex.expectedTiles, revealCorrect = true, feedback = FeedbackKind.SHOW_ANSWER, completedOriginalIds = state.completedOriginalIds + ex.id),
            needsPractice = true,
        )
    }

    /**
     * Pose la pièce [piece] sur la place [spot]. Mal posée, elle revient et l'enfant recommence ; l'écran l'aide de plus en plus. À partir de la quatrième erreur,
     * Léo pose lui-même la pièce qui résiste, et l'enfant finit : il n'est jamais bloqué, mais ce jeu-là reviendra.
     */
    fun place(state: ExerciseSessionState, piece: Int, spot: Int): AttemptResult {
        val ex = state.current as? Exercise.Arrange ?: return AttemptResult(state)
        if (state.isSettled || piece !in ex.pieces.indices || piece in state.placed || !ex.isFree(spot, state.placed)) return AttemptResult(state)
        if (!ex.accepts(piece, spot, state.placed)) {
            val missed = state.copy(attemptsOnCurrent = state.attemptsOnCurrent + 1, feedback = FeedbackKind.TRY_AGAIN)
            val way = ex.wayFor(piece, state.placed)?.takeIf { missed.attemptsOnCurrent >= PLACED_BY_LEO_AFTER } ?: return AttemptResult(missed)
            val shown = missed.copy(placed = state.placed + way, placedByLeo = true, feedback = FeedbackKind.NONE)
            if (shown.placed.size < ex.goal) return AttemptResult(shown)
            return AttemptResult(shown.copy(revealCorrect = true, feedback = FeedbackKind.SHOW_ANSWER, completedOriginalIds = state.completedOriginalIds + ex.id), needsPractice = true)
        }
        val next = state.copy(placed = state.placed + (piece to spot), feedback = FeedbackKind.NONE)
        if (ex.board.isHandedOver || next.placed.size < ex.goal) return AttemptResult(next)
        // Il a fini lui-même : on le fête, mais ce que Léo a posé ne compte pas pour lui.
        return success(next, ex).let { if (state.placedByLeo) it.copy(recordSuccess = false, needsPractice = true) else it }
    }

    /** L'enfant reprend la pièce [piece] dans l'assiette. */
    fun takeBack(state: ExerciseSessionState, piece: Int): ExerciseSessionState {
        val ex = state.current as? Exercise.Arrange ?: return state
        if (state.isSettled || !ex.board.isHandedOver || piece !in state.placed) return state
        return state.copy(placed = state.placed - piece, feedback = FeedbackKind.NONE)
    }

    /**
     * « J'ai fini » : l'enfant donne son assiette à Léo. Le compte n'y est pas : rien ne s'efface, il ajoute ou il reprend. À la troisième erreur,
     * Léo met lui-même ce qu'il faut, en touchant le moins possible à ce que l'enfant a fait, et la séance continue.
     */
    fun handOver(state: ExerciseSessionState): AttemptResult {
        val ex = state.current as? Exercise.Arrange ?: return AttemptResult(state)
        if (state.isSettled || !ex.board.isHandedOver || state.placed.isEmpty()) return AttemptResult(state)
        if (state.placed.size == ex.goal) return success(state, ex)
        val tried = state.copy(attemptsOnCurrent = state.attemptsOnCurrent + 1)
        if (tried.attemptsOnCurrent < TRIES) return AttemptResult(tried.copy(feedback = FeedbackKind.TRY_AGAIN))
        return AttemptResult(
            tried.copy(placed = rightAmount(ex, state.placed), revealCorrect = true, feedback = FeedbackKind.SHOW_ANSWER, completedOriginalIds = state.completedOriginalIds + ex.id),
            needsPractice = true,
        )
    }

    private fun rightAmount(ex: Exercise.Arrange, placed: Map<Int, Int>): Map<Int, Int> {
        var plate = placed.entries.take(ex.goal).associate { it.toPair() }
        for (piece in ex.pieces.indices) if (plate.size < ex.goal && piece !in plate) plate = plate + (piece to checkNotNull(ex.spotFor(piece, plate)))
        return plate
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
        placedByLeo = false,
        page = 0,
    )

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
     * Avec des [ExerciseSessionState.spares], c'est une autre question qui revient, et seulement si trois écrans l'en séparent : sinon, elle attend la séance suivante
     * ([SkillBook.toResume]).
     */
    private fun easierQueue(state: ExerciseSessionState, ex: Exercise, tried: Set<String>): List<Exercise> {
        val queue = state.queue.mapIndexedTo(mutableListOf()) { i, other ->
            if (i > state.index && ex.skill != null && other.skill == ex.skill) simplified(other) else other
        }
        if (ex.isRetry) return queue
        val spares = state.spares
        if (spares != null && queue.size - state.index - 1 < RETRY_AFTER) return queue
        var place = (state.index + RETRY_AFTER).coerceAtMost(queue.size)
        while (place < queue.size && queue[place - 1].leadsTo(queue[place])) place++
        queue.add(place, simplified(spares?.get(ex.skill) ?: ex, avoid = tried).withId(ex.id + RETRY_SUFFIX))
        return queue
    }

    /** Un seul piège, si possible en dehors de [avoid] ; pour un mot à construire, seulement ses syllabes. */
    private fun simplified(ex: Exercise, avoid: Set<String> = emptySet()): Exercise {
        val (right, choices) = ex.answers?.let { (correctId, all) -> setOf(correctId) to all }
            ?: (ex.expectedTiles.orEmpty().toSet() to ex.tilePool.map { it.lowercase() })
        val traps = if (ex is Exercise.WordBuildSyllables) emptyList() else choices.filter { it !in right }.sortedBy { it in avoid }.take(1)
        return ex.keeping(right + traps)
    }
}

private const val RETRY_SUFFIX = "_retry"
private const val STUMBLES_BEFORE_RELIEF = 2

/** Quand c'est l'enfant qui décide qu'il a fini : au troisième essai manqué, Léo le fait lui-même. */
private const val TRIES = 3

private const val PLACED_BY_LEO_AFTER = 4

/** Écrans entre une réponse montrée et sa reprise. */
private const val RETRY_AFTER = 3

/** L'exercice revient après avoir été montré. */
private val Exercise.isRetry: Boolean get() = id.endsWith(RETRY_SUFFIX)

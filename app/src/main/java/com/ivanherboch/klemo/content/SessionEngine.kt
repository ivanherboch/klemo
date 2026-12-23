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
    val solved: Boolean,
    val recordSuccess: Boolean,
    val needsPractice: Boolean,
    val feedback: FeedbackKind,
)

/** État immuable d'une séance d'exercices (aucune dépendance Android). */
data class ExerciseSessionState(
    val mode: SessionMode,
    val queue: List<Exercise>,
    val index: Int = 0,
    val totalPlanned: Int = queue.size,
    val completedOriginalIds: Set<String> = emptySet(),
    val attemptsOnCurrent: Int = 0,
    val eliminatedIds: Set<String> = emptySet(),
    val triedWrongIds: Set<String> = emptySet(),
    val feedback: FeedbackKind = FeedbackKind.NONE,
    val revealCorrect: Boolean = false,
    val assembledTiles: List<String> = emptyList(),
    val lastWrongTiles: List<String> = emptyList(),
    val practicedGraphemes: Set<String> = emptySet(),
    val needsPracticeGraphemes: Set<String> = emptySet(),
    val newlyMasteredGraphemes: Set<String> = emptySet(),
    val celebratedKlemo: Boolean = false,
) {
    val current: Exercise? get() = queue.getOrNull(index)
    val finished: Boolean get() = index >= queue.size
    val progressCount: Int get() = completedOriginalIds.size.coerceAtMost(totalPlanned)
}

/**
 * Moteur de séance pure Kotlin appliquant l'étayage bienveillant en 3 essais :
 * - 1re erreur : réécouter et réessayer ;
 * - 2e erreur : moins de choix (réduit à 2 choix pour un QCM, ou retire un distracteur en construction) ;
 * - 3e erreur : montrer la réponse + replanifier l'exercice plus tard dans la séance (sans jamais punir).
 */
object SessionEngine {
    fun start(mode: SessionMode, exercises: List<Exercise>): ExerciseSessionState =
        ExerciseSessionState(
            mode = mode,
            queue = exercises,
            index = 0,
            totalPlanned = exercises.size,
        )

    private fun baseIdOf(id: String): String = id.removeSuffix("_retry")

    private fun queueRetryLater(queue: List<Exercise>, index: Int, ex: Exercise): List<Exercise> {
        if (ex.id.endsWith("_retry")) return queue
        val retry = ex.withId("${ex.id}_retry")
        val targetPos = (index + 3).coerceAtMost(queue.size)
        return queue.toMutableList().apply { add(targetPos, retry) }
    }

    /** Réponse correcte et liste complète des identifiants proposés pour les exercices à choix. */
    private fun choiceSpec(ex: Exercise): Pair<String, List<String>>? = when (ex) {
        is Exercise.LetterListenChoose -> ex.graphemeId to ex.choices
        is Exercise.LetterPictureMatch -> ex.correctWordId to ex.choiceWordIds
        is Exercise.SyllableListenChoose -> ex.target.id to ex.choices.map { it.id }
        is Exercise.WordMatchPicture -> ex.wordId to ex.choiceWordIds
        is Exercise.WordOddOneOut -> ex.oddWordId to ex.choiceWordIds
        else -> null
    }

    /** Tuiles attendues pour les exercices de construction. */
    fun expectedTiles(ex: Exercise): List<String>? = when (ex) {
        is Exercise.SyllableBuild -> listOf(
            Progression.displayToken(ex.target.consonantId).lowercase(),
            Progression.displayToken(ex.target.vowelId).lowercase(),
        )
        is Exercise.WordBuildSyllables -> WordCatalog.byId.getValue(ex.wordId).syllables.map { it.lowercase() }
        else -> null
    }

    fun submitChoice(state: ExerciseSessionState, choiceId: String): AttemptResult {
        val ex = state.current ?: return AttemptResult(state, solved = false, recordSuccess = false, needsPractice = false, feedback = FeedbackKind.NONE)
        val (correctId, allChoices) = choiceSpec(ex)
            ?: return AttemptResult(state, solved = false, recordSuccess = false, needsPractice = false, feedback = state.feedback)

        // Si la réponse vient déjà d'être révélée, toucher la bonne réponse permet simplement d'avancer.
        if (state.revealCorrect) {
            return if (choiceId == correctId) {
                val next = state.copy(
                    feedback = FeedbackKind.CORRECT,
                    practicedGraphemes = state.practicedGraphemes + ex.targetGraphemeIds,
                    celebratedKlemo = state.celebratedKlemo || ex.targetWordId == "klemo",
                )
                AttemptResult(next, solved = true, recordSuccess = false, needsPractice = false, feedback = FeedbackKind.CORRECT)
            } else {
                AttemptResult(state, solved = false, recordSuccess = false, needsPractice = false, feedback = FeedbackKind.SHOW_ANSWER)
            }
        }

        if (state.feedback == FeedbackKind.CORRECT) {
            return AttemptResult(state, solved = true, recordSuccess = false, needsPractice = false, feedback = FeedbackKind.CORRECT)
        }

        if (choiceId == correctId) {
            val next = state.copy(
                completedOriginalIds = state.completedOriginalIds + baseIdOf(ex.id),
                feedback = FeedbackKind.CORRECT,
                practicedGraphemes = state.practicedGraphemes + ex.targetGraphemeIds,
                celebratedKlemo = state.celebratedKlemo || ex.targetWordId == "klemo",
            )
            return AttemptResult(next, solved = true, recordSuccess = true, needsPractice = false, feedback = FeedbackKind.CORRECT)
        }

        return applyMistake(state, ex, tappedChoiceId = choiceId, correctId = correctId, allChoices = allChoices)
    }

    fun tapBuildTile(state: ExerciseSessionState, tile: String): AttemptResult {
        val ex = state.current ?: return AttemptResult(state, false, false, false, FeedbackKind.NONE)
        val expected = expectedTiles(ex) ?: return AttemptResult(state, false, false, false, state.feedback)
        if (state.revealCorrect || state.feedback == FeedbackKind.CORRECT) {
            return AttemptResult(state, solved = true, recordSuccess = false, needsPractice = false, feedback = state.feedback)
        }
        if (state.assembledTiles.size >= expected.size) {
            return AttemptResult(state, false, false, false, state.feedback)
        }

        val updated = state.assembledTiles + tile.lowercase()
        if (updated.size < expected.size) {
            val next = state.copy(assembledTiles = updated, lastWrongTiles = emptyList(), feedback = FeedbackKind.NONE)
            return AttemptResult(next, solved = false, recordSuccess = false, needsPractice = false, feedback = FeedbackKind.NONE)
        }

        if (updated == expected) {
            val next = state.copy(
                assembledTiles = updated,
                lastWrongTiles = emptyList(),
                completedOriginalIds = state.completedOriginalIds + baseIdOf(ex.id),
                feedback = FeedbackKind.CORRECT,
                practicedGraphemes = state.practicedGraphemes + ex.targetGraphemeIds,
                celebratedKlemo = state.celebratedKlemo || ex.targetWordId == "klemo",
            )
            return AttemptResult(next, solved = true, recordSuccess = true, needsPractice = false, feedback = FeedbackKind.CORRECT)
        }

        // Construction incorrecte : on applique exactement les 3 paliers d'aide.
        val pool = when (ex) {
            is Exercise.SyllableBuild -> ex.tilePool
            is Exercise.WordBuildSyllables -> ex.tilePool
            else -> emptyList()
        }
        val wrongPool = pool.filter { it.lowercase() !in expected.toSet() && it !in state.eliminatedIds }
        // Les premières tuiles bien placées restent en place : l'enfant ne recommence que ce qui coince.
        val correctPrefix = updated.zip(expected).takeWhile { (placed, wanted) -> placed == wanted }.map { it.first }
        val nextAttempts = state.attemptsOnCurrent + 1
        return when (nextAttempts) {
            1 -> {
                val next = state.copy(
                    attemptsOnCurrent = 1,
                    assembledTiles = correctPrefix,
                    lastWrongTiles = updated,
                    feedback = FeedbackKind.TRY_AGAIN,
                )
                AttemptResult(next, solved = false, recordSuccess = false, needsPractice = false, feedback = FeedbackKind.TRY_AGAIN)
            }
            2 -> {
                val toEliminate = wrongPool.firstOrNull()?.let { setOf(it) } ?: emptySet()
                val next = state.copy(
                    attemptsOnCurrent = 2,
                    assembledTiles = correctPrefix,
                    lastWrongTiles = updated,
                    eliminatedIds = state.eliminatedIds + toEliminate,
                    feedback = FeedbackKind.FEWER_CHOICES,
                )
                AttemptResult(next, solved = false, recordSuccess = false, needsPractice = false, feedback = FeedbackKind.FEWER_CHOICES)
            }
            else -> {
                val newQueue = queueRetryLater(state.queue, state.index, ex)
                val next = state.copy(
                    queue = newQueue,
                    attemptsOnCurrent = nextAttempts,
                    assembledTiles = expected,
                    lastWrongTiles = emptyList(),
                    revealCorrect = true,
                    feedback = FeedbackKind.SHOW_ANSWER,
                    practicedGraphemes = state.practicedGraphemes + ex.targetGraphemeIds,
                    needsPracticeGraphemes = state.needsPracticeGraphemes + ex.targetGraphemeIds,
                )
                AttemptResult(next, solved = false, recordSuccess = false, needsPractice = true, feedback = FeedbackKind.SHOW_ANSWER)
            }
        }
    }

    fun removeBuildSlot(state: ExerciseSessionState, slotIndex: Int): ExerciseSessionState {
        if (state.revealCorrect || state.feedback == FeedbackKind.CORRECT) return state
        if (slotIndex !in state.assembledTiles.indices) return state
        return state.copy(
            assembledTiles = state.assembledTiles.toMutableList().apply { removeAt(slotIndex) },
            feedback = FeedbackKind.NONE,
        )
    }

    fun completeInteractive(state: ExerciseSessionState): AttemptResult {
        val ex = state.current ?: return AttemptResult(state, false, false, false, FeedbackKind.NONE)
        if (state.feedback == FeedbackKind.CORRECT) {
            return AttemptResult(state, solved = true, recordSuccess = false, needsPractice = false, feedback = FeedbackKind.CORRECT)
        }
        val next = state.copy(
            completedOriginalIds = state.completedOriginalIds + baseIdOf(ex.id),
            feedback = FeedbackKind.CORRECT,
            practicedGraphemes = state.practicedGraphemes + ex.targetGraphemeIds,
        )
        return AttemptResult(next, solved = true, recordSuccess = true, needsPractice = false, feedback = FeedbackKind.CORRECT)
    }

    fun markNewlyMastered(state: ExerciseSessionState, ids: Set<String>): ExerciseSessionState =
        if (ids.isEmpty()) state else state.copy(newlyMasteredGraphemes = state.newlyMasteredGraphemes + ids)

    fun advance(state: ExerciseSessionState): ExerciseSessionState = state.copy(
        index = (state.index + 1).coerceAtMost(state.queue.size),
        attemptsOnCurrent = 0,
        eliminatedIds = emptySet(),
        triedWrongIds = emptySet(),
        feedback = FeedbackKind.NONE,
        revealCorrect = false,
        assembledTiles = emptyList(),
        lastWrongTiles = emptyList(),
    )

    private fun applyMistake(
        state: ExerciseSessionState,
        ex: Exercise,
        tappedChoiceId: String,
        correctId: String,
        allChoices: List<String>,
    ): AttemptResult {
        val nextAttempts = state.attemptsOnCurrent + 1
        val updatedTried = state.triedWrongIds + tappedChoiceId
        return when (nextAttempts) {
            1 -> {
                val next = state.copy(
                    attemptsOnCurrent = 1,
                    triedWrongIds = updatedTried,
                    feedback = FeedbackKind.TRY_AGAIN,
                )
                AttemptResult(next, solved = false, recordSuccess = false, needsPractice = false, feedback = FeedbackKind.TRY_AGAIN)
            }
            2 -> {
                // Ramène à 2 choix (la bonne réponse + 1 seul distracteur).
                val remainingWrong = allChoices.filter { it != correctId && it !in state.eliminatedIds }
                val keepCount = 1
                val removeCount = (remainingWrong.size - keepCount).coerceAtLeast(0)
                val orderedToDrop = listOf(tappedChoiceId).filter { it in remainingWrong } +
                    remainingWrong.filter { it != tappedChoiceId }
                val newlyEliminated = orderedToDrop.take(removeCount).toSet()
                val next = state.copy(
                    attemptsOnCurrent = 2,
                    triedWrongIds = updatedTried,
                    eliminatedIds = state.eliminatedIds + newlyEliminated,
                    feedback = FeedbackKind.FEWER_CHOICES,
                )
                AttemptResult(next, solved = false, recordSuccess = false, needsPractice = false, feedback = FeedbackKind.FEWER_CHOICES)
            }
            else -> {
                val newQueue = queueRetryLater(state.queue, state.index, ex)
                val next = state.copy(
                    queue = newQueue,
                    attemptsOnCurrent = nextAttempts,
                    triedWrongIds = updatedTried,
                    revealCorrect = true,
                    feedback = FeedbackKind.SHOW_ANSWER,
                    practicedGraphemes = state.practicedGraphemes + ex.targetGraphemeIds,
                    needsPracticeGraphemes = state.needsPracticeGraphemes + ex.targetGraphemeIds,
                )
                AttemptResult(next, solved = false, recordSuccess = false, needsPractice = true, feedback = FeedbackKind.SHOW_ANSWER)
            }
        }
    }
}

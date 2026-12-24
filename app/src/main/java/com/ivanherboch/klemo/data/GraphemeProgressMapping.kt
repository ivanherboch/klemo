package com.ivanherboch.klemo.data

import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SpacedReview

/** Ligne enregistrée → état utilisé par la révision espacée. */
fun GraphemeProgress.toState(): GraphemeState = GraphemeState(
    graphemeId = graphemeId,
    successDays = successDays,
    lastSuccessDay = lastSuccessDay,
    masteredAt = masteredAt,
    srsStage = srsStage,
    nextReviewAt = nextReviewAt,
    lastReviewedAt = lastReviewedAt,
)

/** État de la révision espacée → ligne à enregistrer pour l'enfant [profileId]. */
fun GraphemeState.toProgress(profileId: Long): GraphemeProgress = GraphemeProgress(
    profileId = profileId,
    graphemeId = graphemeId,
    successDays = successDays,
    lastSuccessDay = lastSuccessDay,
    masteredAt = masteredAt,
    srsStage = srsStage,
    nextReviewAt = nextReviewAt,
    lastReviewedAt = lastReviewedAt,
)

/** Toutes les lignes d'un enfant → état de chaque son, par identifiant. */
fun List<GraphemeProgress>.toStates(): Map<String, GraphemeState> = associate { it.graphemeId to it.toState() }

/** Sons dont l'enfant a gagné la clé. */
fun List<GraphemeProgress>.masteredIds(): Set<String> = toStates().filterValues(SpacedReview::isMastered).keys

/** Toutes les clés de l'étape [step] sont gagnées. */
fun List<GraphemeProgress>.hasKeysOf(step: Int): Boolean = masteredIds().containsAll(Progression.stepOf(step).graphemeIds)

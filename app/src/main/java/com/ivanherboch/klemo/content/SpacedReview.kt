package com.ivanherboch.klemo.content

import java.time.Instant
import java.time.ZoneId

/**
 * Logique pure de révision espacée des graphèmes (sans dépendance Android).
 * Un son acquis ([GraphemeState.masteredAt] > 0) le reste TOUJOURS, même quand il a besoin d'être revu.
 */
data class GraphemeState(
    val graphemeId: String,
    val successDays: Int = 0,
    val lastSuccessDay: Long = 0L,
    val masteredAt: Long = 0L,
    val srsStage: Int = 0,
    val nextReviewAt: Long = 0L,
    val lastReviewedAt: Long = 0L,
)

object SpacedReview {
    const val DAY_MS: Long = 24L * 60L * 60L * 1000L
    const val WEEK_MS: Long = 7L * DAY_MS

    /** Nombre de jours distincts avec réussite nécessaires pour qu'un son soit acquis. */
    const val MASTER_DAYS: Int = 3

    /** Intervalles de révision espacée en jours. */
    val INTERVAL_DAYS: List<Int> = listOf(1, 3, 7, 14, 30, 60)

    /** Numéro du jour de l'instant [ms], à l'heure de la famille : chez elle, un autre jour commence à minuit, et non à l'heure de Greenwich. */
    fun dayOf(ms: Long, zone: ZoneId = ZoneId.systemDefault()): Long = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().toEpochDay()

    fun isMastered(state: GraphemeState): Boolean = state.masteredAt > 0L

    /** Un rappel plus lointain que le plus long délai vient d'une date mal réglée, corrigée depuis : il est temps aussi. */
    fun isDue(state: GraphemeState, nowMs: Long): Boolean =
        state.nextReviewAt > 0L && (state.nextReviewAt <= nowMs || state.nextReviewAt > nowMs + INTERVAL_DAYS.last() * DAY_MS)

    /** Enregistre une réussite à l'instant [nowMs] (jour [epochDay]). Un dernier jour « à venir », d'une date corrigée depuis, vaut aujourd'hui. */
    fun recordSuccess(old: GraphemeState, nowMs: Long, epochDay: Long = dayOf(nowMs)): GraphemeState {
        val newDay = epochDay > old.lastSuccessDay
        val days = if (newDay) old.successDays + 1 else old.successDays
        val mastered = if (old.masteredAt > 0L) old.masteredAt
        else if (days >= MASTER_DAYS) nowMs else 0L
        val nextStage = if (newDay) (old.srsStage + 1).coerceAtMost(INTERVAL_DAYS.lastIndex) else old.srsStage
        val interval = INTERVAL_DAYS[nextStage]
        return old.copy(
            successDays = days,
            lastSuccessDay = epochDay,
            masteredAt = mastered,
            srsStage = nextStage,
            nextReviewAt = nowMs + interval * DAY_MS,
            lastReviewedAt = nowMs,
        )
    }

    /** Enregistre un besoin de révision : planifie un rappel à J+1 sans jamais revenir sur ce qui est acquis. */
    fun recordNeedsPractice(old: GraphemeState, nowMs: Long): GraphemeState = old.copy(
        srsStage = 0,
        nextReviewAt = nowMs + DAY_MS,
        lastReviewedAt = nowMs,
    )
}

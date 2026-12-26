package com.ivanherboch.klemo.data

import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.GameTrace
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview

/** Savoir-faire déjà rencontrés dans la classe [level] ; une ligne d'un jeu qui n'existe plus est ignorée. */
fun List<SkillProgress>.skillsFor(level: SchoolLevel): Map<Skill, SkillState> = filter { it.schoolLevel == level.id }.mapNotNull { row ->
    val skill = Skill.of(row.skillId) ?: return@mapNotNull null
    val difficulty = Difficulty.entries.getOrElse(row.difficulty) { Difficulty.NORMAL }
    // Avant la 0.27.0, les jours de réussite n'étaient pas comptés : ce qui était acquis le reste, et Klémo le vérifiera.
    // Un jour de réussite déjà noté dit au contraire que la ligne est récente, et qu'il a fallu simplifier depuis : elle attend ses trois jours.
    val before = row.successDays == 0 && row.lastSuccessDay == 0L && row.acquiredAt == 0L &&
        difficulty == Difficulty.HARD && row.streak >= SkillState.STREAK_UP && !skill.isGesture
    skill to SkillState(
        skill, difficulty, row.streak, row.stumbles, row.lastPlayedAt, row.recent.mapNotNull(::outcomeOf),
        successDays = row.successDays,
        lastSuccessDay = row.lastSuccessDay,
        acquiredAt = if (before) row.lastPlayedAt.coerceAtLeast(1L) else row.acquiredAt,
        reviewStage = row.reviewStage.coerceIn(SpacedReview.INTERVAL_DAYS.indices),
    )
}.toMap()

/** Ce qui était acquis dans une classe d'avant [level] : la suivante ne repart pas de zéro. */
fun List<SkillProgress>.acquiredBefore(level: SchoolLevel): Set<Skill> =
    SchoolLevel.entries.filter { it < level }.flatMap { skillsFor(it).values }.filter { it.isAcquired }.map { it.skill }.toSet()

fun SkillState.toProgress(profileId: Long, level: SchoolLevel): SkillProgress = SkillProgress(
    profileId, level.id, skill.id, difficulty.ordinal, streak, stumbles, lastPlayedAt, recent.joinToString("") { it.sign.toString() }, successDays, lastSuccessDay, acquiredAt, reviewStage,
)

/** Le journal, sans les jeux ni les classes que cette version ne connaît pas. */
fun List<PlayedGame>.toTraces(): List<GameTrace> = mapNotNull { row ->
    GameTrace(
        level = SchoolLevel.of(row.schoolLevel) ?: return@mapNotNull null,
        skill = Skill.of(row.skillId) ?: return@mapNotNull null,
        playedAt = row.playedAt,
        seconds = row.seconds,
        outcome = row.outcome.firstOrNull()?.let(::outcomeOf),
        item = row.item.ifEmpty { null },
        mistaken = row.mistaken.ifEmpty { null },
    )
}

/** Les jeux déjà faits, sans les petites leçons ni les reprises ; un geste, lui, n'est jamais jugé. */
fun List<GameCount>.bySkill(): Map<Skill, Int> = mapNotNull { row -> Skill.of(row.skillId)?.let { it to if (it.isGesture) row.times else row.judged } }.toMap()

/** L'exercice [ex], tel qu'il entre au journal. [firstWrong] : la première carte touchée par erreur. */
fun playedGame(profileId: Long, level: SchoolLevel, ex: Exercise, playedAt: Long, seconds: Int, outcome: Outcome?, firstWrong: String?) = PlayedGame(
    profileId = profileId,
    schoolLevel = level.id,
    skillId = ex.practises.id,
    playedAt = playedAt,
    seconds = seconds,
    outcome = outcome?.sign?.toString().orEmpty(),
    item = ex.item.takeIf { outcome != null }.orEmpty(),
    mistaken = firstWrong?.takeIf { outcome != null }?.let(ex::named).orEmpty(),
)

/** Une lettre par jeu ; ce qui n'est pas lisible est ignoré. */
private val Outcome.sign: Char
    get() = when (this) {
        Outcome.ALONE -> 'a'
        Outcome.HELPED -> 'h'
        Outcome.SHOWN -> 's'
    }

private fun outcomeOf(sign: Char): Outcome? = Outcome.entries.firstOrNull { it.sign == sign }

package com.ivanherboch.klemo.content

import java.time.LocalDate
import java.time.ZoneId

// Ce qui montre qu'un enfant avance. Les sources et les indicateurs écartés sont dans docs/indicateurs-du-suivi.md.

/** Les étapes d'une compétence, de la première leçon à ce qui est retenu : dire ce qui reste à franchir aide plus qu'une jauge. */
enum class Step { DISCOVERED, CLASS_GAMES, HARDEST_GAMES, SEVERAL_DAYS, REMEMBERED }

/** Les étapes franchies. Rien n'y est deviné : chacune se lit dans ce que Klémo a retenu des jeux. */
internal fun SkillState.stepsDone(zone: ZoneId): Set<Step> = buildSet {
    add(Step.DISCOVERED)
    if (isAcquired || difficulty == Difficulty.HARD) add(Step.CLASS_GAMES)
    if (isAcquired || difficulty == Difficulty.HARD && streak >= SkillState.STREAK_UP) add(Step.HARDEST_GAMES)
    if (isAcquired || successDays >= SpacedReview.MASTER_DAYS) add(Step.SEVERAL_DAYS)
    if (isSolid(zone)) add(Step.REMEMBERED)
}

/** Où en est l'enfant dans un domaine, avec les trois positions que l'école emploie à la fin de la maternelle. */
enum class Position { OFTEN, ON_THE_WAY, NOT_YET }

/** Un domaine du programme. [skills] : ses compétences jugées, dans cette classe. */
class DomainReport(val domain: Domain, val skills: List<SkillReport>) {
    /** Assez travaillées pour en dire quelque chose. */
    private val worked = skills.filter { it.state != null && (it.standing == Standing.ACQUIRED || it.outcomes.size >= ENOUGH) }

    /** Combien de compétences ont été assez travaillées, et combien réussissent le plus souvent du premier coup. */
    val tried: Int = worked.size
    val succeeding: Int = worked.count { it.isSucceeding }

    /** Sur ce qui a été travaillé, et rien d'autre. Nul tant que deux compétences au moins n'ont pas assez servi : une seule ne dit rien d'un domaine. */
    val position: Position?
        get() {
            if (worked.size < 2) return null
            val weak = worked.count { it.standing == Standing.WEAK }
            return when {
                weak == 0 && succeeding * 3 >= worked.size * 2 -> Position.OFTEN
                weak * 2 > worked.size -> Position.NOT_YET
                else -> Position.ON_THE_WAY
            }
        }

    private companion object {
        const val ENOUGH = 3
    }
}

/** Acquis, ou réussi du premier coup au moins trois fois sur quatre avec les jeux de sa classe. */
private val SkillReport.isSucceeding: Boolean
    get() = standing == Standing.ACQUIRED ||
        standing == Standing.GROWING && state!!.difficulty != Difficulty.EASY && outcomes.size >= 3 && outcomes.takeLast(LAST).let { last -> last.count { it == Outcome.ALONE } * 4 >= last.size * 3 }

/** Ce que l'enfant sait faire et ne savait pas faire avant. [at] : quand cela s'est vu. */
sealed interface Change {
    val skill: Skill
    val at: Long

    data class Acquired(override val skill: Skill, override val at: Long) : Change

    /** Deux choses qu'il prenait l'une pour l'autre, et qu'il reconnaît maintenant. */
    data class Untangled(override val skill: Skill, val one: String, val other: String, override val at: Long) : Change

    /** Ce sur quoi il fallait l'aider, et qu'il reconnaît maintenant seul. */
    data class Recognised(override val skill: Skill, val items: List<String>, override val at: Long) : Change

    /** Réussis du premier coup, sur [LAST] jeux : au début du relevé, et maintenant. */
    data class Unaided(override val skill: Skill, val before: Int, val now: Int, override val at: Long) : Change
}

/**
 * Le changement le plus parlant de cette compétence pendant [period] ; nul s'il n'y en a pas. [games] : ses jeux, dont certains plus anciens.
 * Trois réussites sur deux jours au moins sont demandées : deux peuvent être un hasard.
 */
internal fun changeOf(skill: Skill, state: SkillState?, games: List<GameTrace>, period: LongRange, zone: ZoneId): Change? {
    if (state == null || skill.isGesture) return null
    if (state.isAcquired && state.acquiredAt in period) return Change.Acquired(skill, state.acquiredAt)
    val judged = games.filter { it.outcome != null }.sortedBy { it.playedAt }
    val byItem = judged.filter { it.item != null }.groupBy { it.item!! }
    val settled = byItem.mapNotNull { (item, tries) -> settledAt(tries, zone)?.let { item to it } }.toMap()
    fun isKnown(item: String) = item in settled || byItem[item]?.let { tries -> tries.size >= 2 && tries.all { it.outcome == Outcome.ALONE } } == true

    val mixed = judged.filter { it.item != null && it.mistaken != null && it.item != it.mistaken }.groupingBy { listOf(it.item!!, it.mistaken!!).sortedWith(NATURAL) }.eachCount()
    mixed.filter { (pair, times) -> times >= TROUBLES && pair.all(::isKnown) }.keys
        .map { (one, other) -> Change.Untangled(skill, one, other, maxOf(settled[one] ?: 0L, settled[other] ?: 0L)) }
        .filter { it.at in period }.maxByOrNull { it.at }?.let { return it }

    val learned = settled.filter { (item, at) -> at in period && byItem.getValue(item).count { it.outcome != Outcome.ALONE } >= TROUBLES }
    if (learned.isNotEmpty()) return Change.Recognised(skill, learned.keys.sortedWith(NATURAL), learned.values.max())

    if (judged.size < 2 * LAST || state.difficulty == Difficulty.EASY || judged.last().playedAt !in period) return null
    val (before, now) = listOf(judged.take(LAST), judged.takeLast(LAST)).map { some -> some.count { it.outcome == Outcome.ALONE } }
    return if (now >= LAST - 1 && now - before >= 2) Change.Unaided(skill, before, now, judged.last().playedAt) else null
}

/** Quand il a su sans aide ce qui le faisait hésiter : [SURE_TIMES] réussites depuis la dernière aide, sur deux jours au moins. Nul si ce n'est pas encore le cas, ou s'il l'a toujours su. */
private fun settledAt(tries: List<GameTrace>, zone: ZoneId): Long? {
    val lastTrouble = tries.indexOfLast { it.outcome != Outcome.ALONE }
    if (lastTrouble < 0) return null
    val since = tries.drop(lastTrouble + 1)
    return since.withIndex().firstOrNull { (index, game) -> index + 1 >= SURE_TIMES && SpacedReview.dayOf(game.playedAt, zone) != SpacedReview.dayOf(since.first().playedAt, zone) }?.value?.playedAt
}

/**
 * Combien de compétences étaient acquises à la fin de chacune des [WEEKS] dernières semaines, la dernière finissant aujourd'hui ; parmi celles qui le sont encore.
 * Une seule semaine vide montre d'où l'on part. Rien tant qu'il n'y a pas deux semaines à comparer : une barre isolée ne dit rien.
 */
internal fun acquiredByWeek(skills: List<SkillReport>, today: LocalDate, dayOf: (Long) -> LocalDate): List<Int> {
    val days = skills.mapNotNull { it.state }.filter { it.isAcquired }.map { dayOf(it.acquiredAt) }
    val weeks = (WEEKS - 1 downTo 0).map { ago -> days.count { it <= today.minusDays(7L * ago) } }
    return if (weeks[WEEKS - 2] == 0) emptyList() else weeks.drop((weeks.indexOfFirst { it > 0 } - 1).coerceAtLeast(0))
}

private const val WEEKS = 8
private const val TROUBLES = 2
private const val SURE_TIMES = 3

/** Les jeux que l'on compare, au début et à la fin. */
internal const val LAST = 4

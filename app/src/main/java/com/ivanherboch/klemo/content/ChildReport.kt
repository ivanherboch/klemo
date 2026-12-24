package com.ivanherboch.klemo.content

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Où en est l'enfant dans un savoir-faire, avec les mots des parents. Les gestes et les comptines se pratiquent : Klémo ne les juge pas. */
enum class Standing { ACQUIRED, GROWING, WEAK, FRESH, PRACTISED }

/** Tout ce que Klémo sait d'un enfant dans un savoir-faire. [state] nul : jamais travaillé dans cette classe. */
class SkillReport(val skill: Skill, val state: SkillState?, games: List<GameTrace>) {
    val standing: Standing = when {
        state == null -> Standing.FRESH
        skill.isGesture -> Standing.PRACTISED
        else -> when (state.ease) {
            Ease.STRONG -> Standing.ACQUIRED
            Ease.GROWING -> Standing.GROWING
            Ease.WEAK -> Standing.WEAK
        }
    }

    /** Ses derniers jeux jugés, du plus ancien au plus récent. */
    val outcomes: List<Outcome> = state?.recent.orEmpty()

    private val tries = games.triesByItem()

    /** Ce qui le fait encore hésiter, et ce qu'il reconnaît sans aide au moins deux fois de suite. */
    val shaky: List<String> = tries.filterValues(::isShaky).keys.sortedWith(NATURAL)
    val sure: List<String> = tries.filterValues { it.size >= 2 && it.takeLast(2).all { outcome -> outcome == Outcome.ALONE } }.keys.sortedWith(NATURAL)

    /** Ce qu'il a pris plusieurs fois l'un pour l'autre, tant que l'un des deux le fait hésiter. */
    val confusions: List<Confusion> = games.filter { it.item != null && it.mistaken != null && it.item != it.mistaken }
        .groupingBy { listOf(it.item!!, it.mistaken!!).sortedWith(NATURAL) }.eachCount()
        .filter { (pair, times) -> times >= 2 && pair.any { it !in sure } }
        .map { (pair, times) -> Confusion(pair[0], pair[1], times) }.sortedByDescending { it.times }.take(3)

    private companion object {
        /** « 9 » avant « 10 ». */
        val NATURAL: Comparator<String> = compareBy({ it.toIntOrNull() ?: Int.MAX_VALUE }, { it })
    }
}

/** Une journée de jeu. */
class DayOfPlay(val date: LocalDate, val minutes: Int)

/** Ce que « Jouer » va proposer : à reprendre, à revoir parce que le délai est passé, et à découvrir. */
class Plan(val again: List<Skill>, val due: List<Skill>, val fresh: List<Skill>) {
    val isEmpty: Boolean get() = again.isEmpty() && due.isEmpty() && fresh.isEmpty()
}

/** Le tableau de bord des parents. Klémo n'y compare l'enfant qu'à lui-même. */
class ChildReport(
    val level: SchoolLevel,
    /** Tous les savoir-faire de la classe, dans l'ordre du programme. */
    val skills: List<SkillReport>,
    /** Faux tant qu'aucun jeu n'est noté : ne pas dire « zéro minute » à qui a joué avant que le journal existe. */
    val hasJournal: Boolean,
    /** Les sept derniers jours, aujourd'hui compris. */
    val days: List<DayOfPlay>,
    /** Jeux jugés ces sept derniers jours, et réussis du premier coup. */
    val games: Int,
    val alone: Int,
    /** Acquis depuis moins d'un mois, le plus récent d'abord. */
    val newlyAcquired: List<SkillReport>,
    val plan: Plan,
    private val zone: ZoneId,
) {
    /** Ce que Klémo juge : les gestes et les comptines n'entrent pas dans le compte. */
    val judged: List<SkillReport> = skills.filterNot { it.skill.isGesture }
    val today: LocalDate get() = days.last().date

    fun dayOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    val minutes: Int get() = days.sumOf { it.minutes }
    val daysPlayed: Int get() = days.count { it.minutes > 0 }
}

/**
 * Le bilan d'un enfant de la classe [level]. [states] : ses savoir-faire dans cette classe ; [journal] : ses jeux des [JOURNAL_DAYS] derniers jours, toutes classes confondues ;
 * [chosen] : les leçons que ses parents ont choisies pour « Jouer », s'il y en a.
 */
fun reportOf(level: SchoolLevel, states: Map<Skill, SkillState>, journal: List<GameTrace>, chosen: Set<Skill>, nowMs: Long, zone: ZoneId): ChildReport {
    // Un jeu noté dans l'avenir vient d'une date mal réglée, corrigée depuis : on ne sait pas quand il a eu lieu.
    val past = journal.filter { it.playedAt <= nowMs }
    val games = past.filter { it.level == level }.groupBy { it.skill }
    val skills = level.skills.map { SkillReport(it, states[it], games[it].orEmpty()) }
    fun day(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    val today = day(nowMs)
    val week = past.groupBy { day(it.playedAt) }.filterKeys { it > today.minusDays(7) }
    return ChildReport(
        level = level,
        skills = skills,
        hasJournal = journal.isNotEmpty(),
        days = (6L downTo 0L).map { ago -> today.minusDays(ago) }.map { date -> DayOfPlay(date, minutesOf(week[date].orEmpty())) },
        games = week.values.sumOf { day -> day.count { it.outcome != null } },
        alone = week.values.sumOf { day -> day.count { it.outcome == Outcome.ALONE } },
        newlyAcquired = skills.filter { report -> report.state?.let { it.isAcquired && nowMs - it.acquiredAt in 0 until MONTH_MS } == true }.sortedByDescending { it.state!!.acquiredAt },
        plan = planOf(level, SkillBook(states, nowMs, zone = zone), states, chosen, nowMs),
        zone = zone,
    )
}

/** Une minute commencée compte : trois petits jeux ne font pas « zéro minute ». */
private fun minutesOf(games: List<GameTrace>): Int = (games.sumOf { it.seconds } + 59) / 60

private fun planOf(level: SchoolLevel, book: SkillBook, states: Map<Skill, SkillState>, chosen: Set<Skill>, nowMs: Long): Plan {
    val pool = level.skills.filter { chosen.isEmpty() || it in chosen }
    val again = pool.filter { states[it]?.ease == Ease.WEAK }
    return Plan(
        again = again.take(MOST_PLANNED),
        due = (pool - again.toSet()).filter { skill -> !skill.isGesture && states[skill]?.isDue(nowMs) == true }.sortedByDescending(book::urgency).take(MOST_PLANNED),
        // Des leçons choisies par les parents se travaillent toutes : rien n'y est à « découvrir » plus tard.
        fresh = pool.filter { it !in states && book.isReady(it) { base -> base in states || base !in level.skills } }.groupBy { it.domain }.values.map { it.first() }.take(MOST_PLANNED),
    )
}

private const val MOST_PLANNED = 3
private const val MONTH_MS = 30 * SpacedReview.DAY_MS

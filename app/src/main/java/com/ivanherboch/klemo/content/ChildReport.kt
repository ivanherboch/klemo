package com.ivanherboch.klemo.content

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Où en est l'enfant dans un savoir-faire, avec les mots des parents. Les gestes et les comptines se pratiquent : Klémo ne les juge pas. */
enum class Standing { ACQUIRED, GROWING, WEAK, FRESH, PRACTISED }

/** Tout ce que Klémo sait d'un enfant dans un savoir-faire. [state] nul : jamais travaillé dans cette classe. */
class SkillReport(val skill: Skill, val state: SkillState?, games: List<GameTrace>, zone: ZoneId = ZoneId.systemDefault()) {
    val standing: Standing = when {
        state == null -> Standing.FRESH
        skill.isGesture -> Standing.PRACTISED
        else -> when (state.ease) {
            Ease.STRONG -> Standing.ACQUIRED
            Ease.GROWING -> Standing.GROWING
            Ease.WEAK -> Standing.WEAK
        }
    }

    /** Les étapes déjà franchies vers une compétence retenue ; aucune pour ce qui n'est pas travaillé ou ne se juge pas. */
    val steps: Set<Step> = if (skill.isGesture) emptySet() else state?.stepsDone(zone).orEmpty()

    /** Ses derniers jeux jugés, du plus ancien au plus récent. */
    val outcomes: List<Outcome> = state?.recent.orEmpty()

    private val tries = games.triesByItem()

    /** Ce qui le fait encore hésiter, et ce qu'il reconnaît sans aide au moins deux fois de suite. */
    val shaky: List<String> = tries.filterValues(::isShaky).keys.sortedWith(NATURAL)
    val sure: List<String> = tries.filterValues(::isSure).keys.sortedWith(NATURAL)

    val confusions: List<Confusion> = games.confusions()
}

/** Une journée de jeu. */
class DayOfPlay(val date: LocalDate, val minutes: Int)

/** Des jeux qui se suivent, sans vraie interruption entre eux. */
class PlayMoment(val from: LocalTime, val to: LocalTime)

/**
 * Ce que « Jouer » prépare, dans l'ordre où Klémo le choisit ([SkillBook.byNeed]). [again] : ce qui résiste ; [learning] : ce qui est en cours et pas encore acquis ;
 * [check] : ce qui est acquis et qu'il est temps de vérifier ; [fresh] : les prochaines nouveautés, qui attendent s'il n'y a pas de place pour elles ([hasRoom]).
 */
class Plan(val again: List<Skill>, val learning: List<Skill>, val check: List<Skill>, val fresh: List<Skill>, val hasRoom: Boolean) {
    val isEmpty: Boolean get() = again.isEmpty() && learning.isEmpty() && check.isEmpty() && fresh.isEmpty()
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
    /** Ce qui a changé depuis moins d'un mois, le plus récent d'abord ; un changement par compétence. */
    val changes: List<Change>,
    val plan: Plan,
    /** Quand l'enfant a joué aujourd'hui. */
    val moments: List<PlayMoment>,
    /** Combien de fois Léo a été réveillé avant l'heure, aujourd'hui et ces sept derniers jours. */
    val liftedToday: Int,
    val liftedThisWeek: Int,
    private val zone: ZoneId,
) {
    /** Ce que Klémo juge : les gestes et les comptines n'entrent pas dans le compte. */
    val judged: List<SkillReport> = skills.filterNot { it.skill.isGesture }
    val today: LocalDate get() = days.last().date

    val domains: List<DomainReport> = Domain.entries.map { domain -> DomainReport(domain, judged.filter { it.skill.domain == domain }) }.filter { it.skills.isNotEmpty() }

    /** Les domaines où il réussit souvent, le plus fourni d'abord. */
    val strongDomains: List<DomainReport> = domains.filter { it.position == Position.OFTEN }.sortedByDescending { it.succeeding }

    /** Ce qui résiste, dans l'ordre où Klémo le reprend. */
    val resisting: List<SkillReport> = judged.filter { it.standing == Standing.WEAK }.sortedBy { report -> plan.again.indexOf(report.skill).let { if (it < 0) plan.again.size else it } }

    val acquired: List<SkillReport> = judged.filter { it.standing == Standing.ACQUIRED }

    /** Acquis depuis moins d'un mois. */
    val newlyAcquired: Int = changes.count { it is Change.Acquired }

    val acquiredByWeek: List<Int> get() = acquiredByWeek(judged, today, ::dayOf)

    /** Acquis depuis une semaine au moins : il y a eu le temps d'oublier. Et ceux qu'il savait encore après cette semaine. */
    val longAcquired: Int = acquired.count { dayOf(it.state!!.acquiredAt) <= today.minusDays(SkillState.SOLID_DAYS) }
    val remembered: Int = acquired.count { Step.REMEMBERED in it.steps }

    fun dayOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    val minutes: Int get() = days.sumOf { it.minutes }
    val daysPlayed: Int get() = days.count { it.minutes > 0 }
}

/**
 * Le bilan d'un enfant de la classe [level]. [states] : ses savoir-faire dans cette classe ; [journal] : ses jeux des [JOURNAL_DAYS] derniers jours, toutes classes confondues ;
 * [chosen] : les leçons que ses parents ont choisies pour « Jouer », s'il y en a ; [before] : ce qui était acquis dans une classe précédente ; [lifted] : quand ils ont levé une pause.
 */
fun reportOf(
    level: SchoolLevel,
    states: Map<Skill, SkillState>,
    journal: List<GameTrace>,
    chosen: Set<Skill>,
    nowMs: Long,
    zone: ZoneId,
    before: Set<Skill> = emptySet(),
    lifted: List<Long> = emptyList(),
): ChildReport {
    // Un jeu noté dans l'avenir vient d'une date mal réglée, corrigée depuis : on ne sait pas quand il a eu lieu.
    val past = journal.filter { it.playedAt <= nowMs }
    val games = past.filter { it.level == level }.groupBy { it.skill }
    val skills = level.skills.map { SkillReport(it, states[it], games[it].orEmpty(), zone) }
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
        changes = level.skills.mapNotNull { changeOf(it, states[it], games[it].orEmpty(), period = nowMs - MONTH_MS + 1..nowMs, zone) }.sortedByDescending { it.at },
        plan = planOf(level, SkillBook(states, nowMs, latest = past.filter { it.level == level }.latestOutcomes(), before = before, zone = zone), states, chosen),
        moments = momentsOf(week[today].orEmpty(), zone),
        liftedToday = lifted.count { day(it) == today },
        liftedThisWeek = lifted.count { day(it) in today.minusDays(6)..today },
        zone = zone,
    )
}

/** Un jeu se note quand il finit. */
private fun momentsOf(games: List<GameTrace>, zone: ZoneId): List<PlayMoment> {
    val spans = mutableListOf<LongRange>()
    for (game in games.sortedBy { it.playedAt }) {
        val from = game.playedAt - game.seconds * 1_000L
        val last = spans.lastOrNull()
        if (last != null && from - last.last < BREAK_MS) spans[spans.lastIndex] = last.first..game.playedAt else spans += from..game.playedAt
    }
    fun time(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalTime()
    return spans.map { PlayMoment(time(it.first), time(it.last)) }
}

/** Une minute commencée compte : trois petits jeux ne font pas « zéro minute ». */
private fun minutesOf(games: List<GameTrace>): Int = (games.sumOf { it.seconds } + 59) / 60

private fun planOf(level: SchoolLevel, book: SkillBook, states: Map<Skill, SkillState>, chosen: Set<Skill>): Plan {
    val pool = level.skills.filter { chosen.isEmpty() || it in chosen }
    val judged = pool.filter { it in states && !it.isGesture }.sortedWith(book.byNeed)
    val again = judged.filter { states[it]?.ease == Ease.WEAK || book.need(it) == Need.STRUGGLING }
    val (acquired, learning) = (judged - again.toSet()).partition { states[it]?.isAcquired == true }
    return Plan(
        again = again.take(MOST_PLANNED),
        learning = learning.take(MOST_LEARNING),
        check = acquired.filter { book.need(it) != Need.RESTED }.take(MOST_PLANNED),
        // Des leçons choisies par les parents se travaillent toutes : rien n'y est à « découvrir » plus tard.
        fresh = pool.filter { it !in states && book.isReady(it, level) }.groupBy { it.domain }.values.map { it.first() }.take(MOST_PLANNED),
        hasRoom = chosen.isNotEmpty() || book.hasRoom(level),
    )
}

private const val MOST_PLANNED = 3

/** Dix minutes sans jouer : le jeu suivant commence un autre moment. */
private const val BREAK_MS = 600_000L

/** Une leçon en cours de plus que le reste : c'est là que se passe l'essentiel. */
private const val MOST_LEARNING = 4
private const val MONTH_MS = 30 * SpacedReview.DAY_MS

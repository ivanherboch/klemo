package com.ivanherboch.klemo.data.sync

import com.ivanherboch.klemo.content.LatelyAsked
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.PlayedGame
import com.ivanherboch.klemo.data.SkillProgress
import com.ivanherboch.klemo.data.WordProgress
import com.ivanherboch.klemo.data.knowsStep
import com.ivanherboch.klemo.data.skillsFor
import com.ivanherboch.klemo.data.toProgress
import com.ivanherboch.klemo.data.toTraces

/** Un choix (un prénom, une classe, un réglage) et le moment où il a été fait : entre deux appareils, le plus récent l'emporte. */
data class Choice(val value: String, val at: Long) : Comparable<Choice> {
    override fun compareTo(other: Choice): Int = compareValuesBy(this, other, Choice::at, Choice::value)

    companion object {
        /** Fait avant que les appareils ne soient reliés : rien ne dit quand, et tout choix daté passe devant. */
        const val LONG_AGO = 0L
    }
}

/** Un jeu du journal, reconnaissable d'un appareil à l'autre : un enfant n'en finit jamais deux à la même milliseconde. */
data class GameKey(val playedAt: Long, val skillId: String)

/**
 * Tout ce qu'un appareil sait d'un enfant. Les lignes ne portent pas le numéro que l'appareil donne à l'enfant (`profileId` vaut zéro) : il change d'un appareil
 * à l'autre.
 */
data class SharedChild(
    val choices: Map<String, Choice> = emptyMap(),
    val sounds: Map<String, GraphemeProgress> = emptyMap(),
    val words: Map<String, WordProgress> = emptyMap(),
    /** Par classe et savoir-faire. */
    val skills: Map<Pair<String, String>, SkillProgress> = emptyMap(),
    val games: Map<GameKey, PlayedGame> = emptyMap(),
) {
    val name: String get() = choices[NAME]?.value.orEmpty()
    val avatarId: String get() = choices[AVATAR]?.value.orEmpty()

    /** Le moment où les parents l'ont supprimé ; zéro s'il est là, ou s'ils l'ont récupéré. */
    val deletedAt: Long get() = choices[DELETED]?.value?.toLongOrNull() ?: 0L

    companion object {
        const val NAME = "name"
        const val AVATAR = "avatar"
        const val LEFT_HANDED = "left_handed"
        /** L'étape de lecture, comptée sur six comme jusqu'à la 0.56, puis sur douze ; voir [readingStep]. */
        const val STEP = "step"
        const val STAGE = "stage"
        const val LEVEL = "level"
        const val PROGRAMME = "programme"
        const val LETTER_STYLE = "letter_style"
        const val SPEECH_RATE = "speech_rate"
        const val SESSION_MINUTES = "session_minutes"
        const val PLAY_MINUTES = "play_minutes"
        const val REST_MINUTES = "rest_minutes"
        const val DAY_MINUTES = "day_minutes"
        const val READING_COMFORT = "reading_comfort"
        const val FAST_MODE = "fast_mode"
        const val CLASS_SOUNDS = "class_sounds"

        /** Le dernier conseil lu par les parents. */
        const val ADVICE_SEEN = "advice_seen"

        /** Quand les parents ont levé la pause, sur un appareil ou un autre. */
        const val PAUSES_LIFTED = "pauses_lifted"

        /** Les dernières questions posées, de la plus ancienne à la plus récente. */
        const val LATELY_ASKED = "lately_asked"

        /** Suivi du mode et de l'étape : les leçons faites, de la plus ancienne à la plus récente ; jusqu'à la 0.56, puis depuis. */
        const val LESSONS = "lessons:"
        const val LEARNED = "learned:"

        /** Le temps joué depuis la dernière pause, et dans la journée, datés du dernier instant de jeu ; et la pause de Léo, vide s'il est réveillé. */
        const val PLAYED = "played"
        const val TODAY = "today"
        const val REST = "rest"

        /** Supprimé, et depuis quand ; vide si les parents l'ont récupéré. Absent tant que personne n'y a touché : une version qui ne la connaît pas la transmet. */
        const val DELETED = "deleted"
    }
}

/**
 * Ce qu'un appareil sait de la famille, de quoi l'additionner à ce que sait un autre ([with]). Un enfant y porte la date de création de son profil, à la milliseconde :
 * deux cousins du même prénom restent deux enfants, et un profil restauré sur un second appareil reste le même.
 */
data class Shared(
    val children: Map<Long, SharedChild> = emptyMap(),
    val settings: Map<String, Choice> = emptyMap(),
    /** Les profils qui n'existent plus : réunis à un autre, plus ancien, ou effacés pour de bon ([ERASED]). */
    val gone: Map<Long, Long> = emptyMap(),
    /** Le journal est plein, et a pu oublier ce qui est plus ancien ; zéro s'il est complet. */
    val since: Long = 0L,
) {
    /** Le profil où se trouve maintenant l'enfant [key] ; nul s'il a été effacé. */
    fun homeOf(key: Long): Long? {
        var home = key
        while (home in gone) home = gone.getValue(home)
        return home.takeIf { it != ERASED }
    }

    /**
     * Additionne les deux, sans rien perdre ni compter deux fois : dans un sens ou dans l'autre, une fois ou dix, le résultat est le même.
     */
    fun with(other: Shared): Shared {
        // Un enfant réuni à un autre sur un appareil et supprimé sur le second : ses progrès comptent plus que le ménage.
        val gone = join(gone, other.gone) { _, a, b -> if (a == ERASED || b == ERASED) maxOf(a, b) else minOf(a, b) }
        val all = copy(gone = gone, since = maxOf(since, other.since))
        val children = (children.entries + other.children.entries)
            .mapNotNull { (key, child) -> all.homeOf(key)?.let { it to if (it == key) child else child.copy(choices = child.choices - SharedChild.DELETED) } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, same) -> same.reduce { a, b -> a.with(b, all.since) } }
        return all.copy(children = children, settings = join(settings, other.settings) { _, a, b -> maxOf(a, b) })
    }

    /**
     * Le total, une fois appliqué ce que le temps et le hasard décident. Un enfant supprimé depuis trop longtemps s'efface, sauf s'il joue encore :
     * un appareil resté sur une ancienne version le montre toujours. Et si chaque appareil a supprimé l'enfant
     * que l'autre gardait, le dernier supprimé revient : Klémo ne reste jamais sans enfant. Chaque appareil arrive seul au même résultat.
     */
    fun settled(nowMs: Long): Shared {
        val last = children.entries.maxWithOrNull(compareBy({ it.value.deletedAt }, { it.key }))?.takeIf { children.values.all { child -> child.deletedAt != 0L } }
        val kept = if (last == null) children else children + (last.key to last.value.recovered(nowMs = 0L))
        val expired = kept.filterValues { it.deletedAt != 0L && ChildProfile.isExpired(maxOf(it.deletedAt, it.games.values.maxOfOrNull(PlayedGame::playedAt) ?: 0L), nowMs) }.keys
        return copy(children = kept - expired, gone = gone + expired.associateWith { ERASED })
    }

    companion object {
        const val ERASED = 0L

        /** Quand les parents ont effacé l'historique des jeux, sur un appareil : il s'efface alors sur tous. Voir [historyClearedAt]. */
        const val HISTORY_CLEARED = "history_cleared"
    }

    val historyClearedAt: Long get() = settings[HISTORY_CLEARED]?.value?.toLongOrNull() ?: 0L
}

/** Les parents le récupèrent, à [nowMs] ou juste après l'avoir supprimé si l'horloge de cet appareil retarde. */
internal fun SharedChild.recovered(nowMs: Long): SharedChild =
    if (deletedAt == 0L) this else copy(choices = choices + (SharedChild.DELETED to Choice("", choices.getValue(SharedChild.DELETED).later(nowMs))))

/** Le moment d'un choix qui remplace celui-ci : après lui, même si l'horloge de cet appareil retarde. */
internal fun Choice.later(nowMs: Long): Long = maxOf(nowMs, at + 1)

private fun SharedChild.with(other: SharedChild, since: Long): SharedChild {
    if (this == other) return this
    val sounds = join(sounds, other.sounds) { _, a, b -> sumSounds(a, b) }
    val here = Played(this, since)
    val there = Played(other, since)
    return SharedChild(
        choices = openingStep(join(choices, other.choices, ::newest), sounds, this.sounds, other.sounds),
        sounds = sounds,
        words = join(words, other.words) { _, a, b -> a.copy(readCount = maxOf(a.readCount, b.readCount), lastReadAt = maxOf(a.lastReadAt, b.lastReadAt)) },
        skills = join(skills, other.skills) { _, a, b -> sumSkills(a, b, here, there) },
        games = join(games, other.games) { _, a, _ -> a },
    )
}

private inline fun <K, V> join(a: Map<K, V>, b: Map<K, V>, both: (K, V, V) -> V): Map<K, V> {
    val sum = LinkedHashMap(a)
    for ((key, value) in b) sum[key] = sum[key]?.let { if (it == value) it else both(key, it, value) } ?: value
    return sum
}

private fun newest(key: String, a: Choice, b: Choice): Choice {
    val newer = maxOf(a, b)
    return when {
        key.startsWith(SharedChild.LESSONS) || key.startsWith(SharedChild.LEARNED) -> sumLists(a, b)
        key == SharedChild.LATELY_ASKED -> sumLists(a, b, most = LatelyAsked.MOST)
        key == SharedChild.PAUSES_LIFTED -> sumPauses(a, b)
        // Rien ne dit quelle étape est la plus récente : la plus haute est celle que l'enfant a atteinte.
        (key == SharedChild.STEP || key == SharedChild.STAGE) && minOf(a.at, b.at) == Choice.LONG_AGO -> {
            val highest = maxOf(a, b, compareBy { it.value.toIntOrNull() ?: 0 })
            if (highest.value == newer.value) newer else Choice(highest.value, newer.at + 1)
        }
        else -> newer
    }
}

/** Les leçons faites, ou les questions posées, de chaque côté ; celles du dernier qui a joué restent les plus récentes. */
private fun sumLists(a: Choice, b: Choice, most: Int = Int.MAX_VALUE): Choice {
    val (older, newer) = listOf(a, b).sortedWith(compareBy({ it.at }, { it.value.length }, { it.value }))
    val last = newer.value.split(".")
    return newer.copy(value = (older.value.split(".") - last.toSet() + last).filter { it.isNotEmpty() }.takeLast(most).joinToString("."))
}

/** Les pauses levées de chaque côté, dans la semaine de la dernière : on ne s'en souvient pas plus longtemps. */
private fun sumPauses(a: Choice, b: Choice): Choice {
    val times = "${a.value}.${b.value}".split(".").mapNotNull { it.toLongOrNull() }.distinct().sorted()
    return maxOf(a, b).copy(value = times.filter { times.last() - it < SpacedReview.WEEK_MS }.joinToString("."))
}

/** Un son revu des deux côtés. Autant de jours de réussite, mais pas le même dernier jour : chacun en a un que l'autre n'a pas vu. */
private fun sumSounds(a: GraphemeProgress, b: GraphemeProgress): GraphemeProgress {
    val last = maxOf(a, b, compareBy({ it.lastReviewedAt }, { it.srsStage }, { it.nextReviewAt }))
    val days = if (a.successDays == b.successDays && a.lastSuccessDay != b.lastSuccessDay && a.successDays > 0) a.successDays + 1 else maxOf(a.successDays, b.successDays)
    val mastered = listOf(a.masteredAt, b.masteredAt).filter { it > 0L }.minOrNull()
    return last.copy(
        successDays = days,
        lastSuccessDay = maxOf(a.lastSuccessDay, b.lastSuccessDay),
        masteredAt = mastered ?: if (days >= SpacedReview.MASTER_DAYS) last.lastReviewedAt else 0L,
    )
}

/** Une moitié des sons de l'étape acquise sur chaque appareil : ensemble, elle est finie, et la suivante s'ouvre comme pendant un jeu. */
private fun openingStep(choices: Map<String, Choice>, sounds: Map<String, GraphemeProgress>, a: Map<String, GraphemeProgress>, b: Map<String, GraphemeProgress>): Map<String, Choice> {
    val step = choices.readingStep() ?: return choices
    val level = SchoolLevel.of(choices[SharedChild.LEVEL]?.value) ?: SchoolLevel.suggestedFor(step)
    val finishedTogether = step < level.maxStep && sounds.values.toList().knowsStep(step) && !a.values.toList().knowsStep(step) && !b.values.toList().knowsStep(step)
    if (!finishedTogether) return choices
    val at = listOfNotNull(choices[SharedChild.STEP], choices[SharedChild.STAGE]).maxOf { it.at } + 1
    return choices + mapOf(SharedChild.STEP to "${Progression.toSix(step + 1)}", SharedChild.STAGE to "${step + 1}").mapValues { Choice(it.value, at) }
}

/** L'étape de lecture de l'enfant, comptée sur douze. Un appareil resté sur une version d'avant la 0.57 n'en change que l'ancienne, comptée sur six : la dernière qui a changé dit vrai. */
internal fun Map<String, Choice>.readingStep(): Int? {
    val old = this[SharedChild.STEP]
    val stage = this[SharedChild.STAGE]?.let { choice -> choice.value.toIntOrNull()?.let { Progression.safeStep(it) to choice.at } }
    if (stage != null && (old == null || stage.second >= old.at || old.value == "${Progression.toSix(stage.first)}")) return stage.first
    return old?.value?.toIntOrNull()?.let(Progression::ofSix)
}

/** Le journal d'un enfant sur un appareil, à partir du moment où les deux le connaissent. */
private class Played(child: SharedChild, private val since: Long) {
    private val games = child.games
    private val bySkill by lazy { games.values.groupBy { it.schoolLevel to it.skillId } }

    fun of(row: SkillProgress): List<PlayedGame> = bySkill[row.schoolLevel to row.skillId].orEmpty()

    /** Les jeux de [other] que celui-ci n'a pas vus. */
    fun missing(row: SkillProgress, other: Played): List<PlayedGame> = other.of(row).filter { it.playedAt > since && it.key !in games }
}

internal val PlayedGame.key: GameKey get() = GameKey(playedAt, skillId)

/**
 * Un savoir-faire travaillé des deux côtés. Le plus souvent, l'un a déjà tout vu : c'est lui. Sinon, on repart du plus ancien et on lui fait rejouer, dans l'ordre,
 * les jeux du journal qu'il n'a pas vus : c'est ce qu'un seul appareil aurait retenu.
 */
private fun sumSkills(a: SkillProgress, b: SkillProgress, playedA: Played, playedB: Played): SkillProgress {
    val missedByA = playedA.missing(a, playedB)
    val missedByB = playedB.missing(b, playedA)
    val early = minOf(a, b, OLDEST)
    val late = maxOf(a, b, OLDEST)
    // Ce qui vient d'avant le journal (0.27.0) n'y est pas : la ligne la plus récente a pu l'ignorer.
    val untold = early.lastPlayedAt > 0L && (if (early === a) playedA else playedB).of(early).isEmpty()
    return when {
        missedByA.isEmpty() && missedByB.isEmpty() -> late
        missedByB.isEmpty() && !(untold && early === a) -> b
        missedByA.isEmpty() && !(untold && early === b) -> a
        else -> {
            val both = early.replaying(if (early === a) missedByA else missedByB).let { it.copy(lastPlayedAt = maxOf(it.lastPlayedAt, late.lastPlayedAt)) }
            // Acquis avant que le journal ne commence : ses jeux ne suffisent pas à le prouver, mais il l'est.
            if (late.acquiredAt > 0L && both.acquiredAt == 0L) late else both
        }
    }
}

private val OLDEST = compareBy<SkillProgress>({ it.lastPlayedAt }, { it.acquiredAt }, { it.successDays }, { it.difficulty }, { it.streak }, { it.reviewStage }, { it.toString() })

private fun SkillProgress.replaying(missed: List<PlayedGame>): SkillProgress {
    // Un savoir-faire d'une version plus récente : on garde ce qui est écrit, sans savoir le rejouer.
    val level = SchoolLevel.of(schoolLevel) ?: return this
    val skill = Skill.of(skillId) ?: return this
    val before = listOf(this).skillsFor(level)[skill] ?: return this
    return missed.sortedBy { it.playedAt }.toTraces().fold(before) { state, game ->
        val outcome = game.outcome
        val next = when {
            outcome != null -> state.after(outcome, game.playedAt)
            skill.isGesture -> state.practised(game.playedAt)
            else -> state
        }
        // Un jeu plus ancien que le dernier connu ne fait pas reculer le calendrier.
        next.copy(lastPlayedAt = maxOf(next.lastPlayedAt, state.lastPlayedAt), lastSuccessDay = maxOf(next.lastSuccessDay, state.lastSuccessDay))
    }.toProgress(profileId = 0L, level)
}

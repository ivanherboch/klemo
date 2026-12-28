package com.ivanherboch.klemo.content

import java.time.ZoneId

/**
 * Un jeu terminé, tel que le journal s'en souvient. [outcome] nul : une leçon, un geste ou un exercice repris, où rien n'est jugé.
 * [item] : ce qu'il fallait reconnaître (« 6 », « triangle ») ; [mistaken] : ce que l'enfant a touché à la place, la première fois.
 */
data class GameTrace(
    val level: SchoolLevel,
    val skill: Skill,
    val playedAt: Long,
    val seconds: Int,
    val outcome: Outcome? = null,
    val item: String? = null,
    val mistaken: String? = null,
)

/** Deux choses que l'enfant prend l'une pour l'autre, dans un sens ou dans l'autre. */
data class Confusion(val one: String, val other: String, val times: Int) {
    fun pairs(a: String, b: String): Boolean = a == one && b == other || a == other && b == one
}

/** Au-delà, une hésitation ne dit plus rien de l'enfant d'aujourd'hui. */
const val JOURNAL_DAYS = 60

/**
 * Savoir-faire dont la bonne réponse porte un nom qui parle aux parents. Ailleurs, ce serait trompeur : « Quel animal vole ? » n'apprend rien sur le mot « pigeon »,
 * et une photo ne nomme ce que l'on cherche que dans [NAMED_BY_PHOTO].
 */
private val NAMED = setOf(
    Skill.EMOTIONS, Skill.HEAR_NOISE, Skill.LETTER_TWINS, Skill.QUANTITY, Skill.SAME_QUANTITY, Skill.DIGIT, Skill.SHAPE, Skill.TIME, Skill.PLACE, Skill.LEFT_RIGHT, Skill.LANDSCAPE, Skill.PLANTS,
)
private val NAMED_BY_PHOTO = setOf(Skill.VOCABULARY, Skill.CLOSE_WORDS, Skill.COLORS, Skill.HEAR_NOISE)

/** Le nom de cette carte dans un jeu de [skill] ; nul s'il ne dirait rien aux parents. */
internal fun Face.nameIn(skill: Skill): String? = name.takeIf { skill in if (this is Face.Photo) NAMED_BY_PHOTO else NAMED }

/** Ce que l'enfant a touché, en un mot, pour ses parents : à la différence de [Exercise.named], même quand cela ne se compare à rien. */
internal fun Exercise.told(choiceId: String): String? =
    named(choiceId) ?: WordCatalog.byId[choiceId]?.written ?: (this as? Exercise.PickCard)?.let { game -> choiceId.toIntOrNull()?.let { game.names.getOrNull(it) ?: game.cards.getOrNull(it)?.name } }

internal fun letterLabel(graphemeId: String) = Progression.displayToken(graphemeId).uppercase()

private val Face.name: String?
    get() = when (this) {
        is Face.Photo -> entry(wordId).written
        is Face.Digit -> value.toString()
        is Face.Group -> count.toString()
        is Face.Figure -> form.spoken
        is Face.Letter -> letterLabel(letter)
        is Face.Mood -> emotion.label
        is Face.Scene -> moment.label
        is Face.BallAt -> place.spoken
        is Face.Land -> landscape.label
        is Face.Plant -> part.spoken
        is Face.Instrument -> Noise.entries.firstOrNull { it.face == this }?.spoken?.substringAfter(' ')?.substringAfter('\'')
        else -> null
    }

/**
 * Dans chaque savoir-faire, ce qui fait encore hésiter l'enfant : au moins [SHAKY_TIMES] aides dans ses [LAST_TRIES] derniers essais, dont l'un des deux derniers.
 * Une seule erreur ne compte pas, et deux réussites de suite suffisent à l'oublier.
 */
fun List<GameTrace>.hesitationsOf(): Map<Skill, Set<String>> = groupBy { it.skill }.mapValues { (_, games) -> games.triesByItem().filterValues(::isShaky).keys }.filterValues { it.isNotEmpty() }

/** Dans chaque savoir-faire, ce que l'enfant prend l'un pour l'autre ; voir [confusions]. */
fun List<GameTrace>.confusionsOf(): Map<Skill, List<Confusion>> = groupBy { it.skill }.mapValues { (_, games) -> games.confusions() }.filterValues { it.isNotEmpty() }

/** Dans les jeux d'un même savoir-faire, ce qu'il a pris plusieurs fois l'un pour l'autre, tant qu'il ne reconnaît pas les deux sans aide. */
internal fun List<GameTrace>.confusions(): List<Confusion> {
    val sure = triesByItem().filterValues(::isSure).keys
    return filter { it.item != null && it.mistaken != null && it.item != it.mistaken }
        .groupingBy { listOf(it.item!!, it.mistaken!!).sortedWith(NATURAL) }.eachCount()
        .filter { (pair, times) -> times >= SHAKY_TIMES && pair.any { it !in sure } }
        .map { (pair, times) -> Confusion(pair[0], pair[1], times) }.sortedByDescending { it.times }.take(MOST_CONFUSIONS)
}

/** Comment se sont finis ses derniers jeux jugés, tous savoir-faire confondus. */
fun List<GameTrace>.latestOutcomes(): List<Outcome> = sortedBy { it.playedAt }.mapNotNull { it.outcome }.takeLast(SkillBook.LATEST_GAMES)

/** Combien de jeux de chaque savoir-faire il a réussis du premier coup aujourd'hui. */
fun List<GameTrace>.aloneToday(nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Map<Skill, Int> =
    filter { it.outcome == Outcome.ALONE && SpacedReview.dayOf(it.playedAt, zone) == SpacedReview.dayOf(nowMs, zone) }.groupingBy { it.skill }.eachCount()

/** « 9 » avant « 10 ». */
internal val NATURAL: Comparator<String> = compareBy({ it.toIntOrNull() ?: Int.MAX_VALUE }, { it })

/** Les issues de chaque chose à reconnaître, de la plus ancienne à la plus récente. */
internal fun List<GameTrace>.triesByItem(): Map<String, List<Outcome>> =
    filter { it.item != null && it.outcome != null }.sortedBy { it.playedAt }.groupBy({ it.item!! }, { it.outcome!! })

internal fun isShaky(tries: List<Outcome>): Boolean =
    tries.takeLast(LAST_TRIES).count { it != Outcome.ALONE } >= SHAKY_TIMES && tries.takeLast(2).any { it != Outcome.ALONE }

/** Reconnu sans aide au moins deux fois de suite. */
internal fun isSure(tries: List<Outcome>): Boolean = tries.size >= 2 && tries.takeLast(2).all { it == Outcome.ALONE }

private const val LAST_TRIES = 4
private const val MOST_CONFUSIONS = 3
private const val SHAKY_TIMES = 2

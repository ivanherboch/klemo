package com.ivanherboch.klemo.content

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
data class Confusion(val one: String, val other: String, val times: Int)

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

/** Ce que l'enfant devait reconnaître, en un mot ; nul quand il n'y a rien à nommer. */
val Exercise.item: String?
    get() = when (this) {
        is Exercise.LetterPictureMatch -> letterLabel(graphemeId)
        is Exercise.SyllableBuild -> target.written
        is Exercise.WordBuildSyllables -> entry(wordId).written
        else -> SessionEngine.choiceSpec(this)?.first?.let(::named)
    }

/** Le nom de la carte [choiceId], s'il se compare à [item]. */
fun Exercise.named(choiceId: String): String? = when (this) {
    is Exercise.LetterListenChoose -> letterLabel(choiceId)
    is Exercise.SyllableListenChoose -> choiceId
    is Exercise.WordMatchPicture, is Exercise.WordListenChoose -> entry(choiceId).written
    is Exercise.SyllableCount -> if (choiceId == "1") "1 syllabe" else "$choiceId syllabes"
    is Exercise.TouchLeo -> LeoPart.valueOf(choiceId).spoken.substringAfter(' ')
    is Exercise.PickCard -> cards.getOrNull(choiceId.toInt())?.takeIf { if (it is Face.Photo) skill in NAMED_BY_PHOTO else skill in NAMED }?.name
    else -> null
}

private fun letterLabel(graphemeId: String) = Progression.displayToken(graphemeId).uppercase()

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

/** Les issues de chaque chose à reconnaître, de la plus ancienne à la plus récente. */
internal fun List<GameTrace>.triesByItem(): Map<String, List<Outcome>> =
    filter { it.item != null && it.outcome != null }.sortedBy { it.playedAt }.groupBy({ it.item!! }, { it.outcome!! })

internal fun isShaky(tries: List<Outcome>): Boolean =
    tries.takeLast(LAST_TRIES).count { it != Outcome.ALONE } >= SHAKY_TIMES && tries.takeLast(2).any { it != Outcome.ALONE }

private const val LAST_TRIES = 4
private const val SHAKY_TIMES = 2

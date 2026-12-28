package com.ivanherboch.klemo.content

/** Un jeu en quelques mots, pour les parents qui le revoient : [stage], la grande image ; [cards], ce que l'enfant pouvait toucher ou poser ; [right], ce qu'il fallait trouver. */
data class GameWords(val stage: String? = null, val cards: List<String> = emptyList(), val right: String? = null)

fun Exercise.inWords() = GameWords(
    stage = (this as? Exercise.PickCard)?.stage?.inWords,
    cards = when (this) {
        is Exercise.Arrange -> pieces.map { it.face.inWords }.distinct()
        is Exercise.TouchLeo -> emptyList() // Tout Léo se touche.
        else -> answers?.second?.mapNotNull(::told) ?: tilePool
    },
    right = if (this is Exercise.Arrange) answer else answers?.first?.let(::told) ?: item,
)

/** Ce que l'enfant a touché : à la différence de [Exercise.named], même quand cela ne se compare à rien. */
internal fun Exercise.told(choiceId: String): String? =
    if (this is Exercise.PickCard) choiceId.toIntOrNull()?.let(cards::getOrNull)?.inWords else named(choiceId) ?: WordCatalog.byId[choiceId]?.written

/** Ce que montre une carte. */
internal val Face.inWords: String
    get() = when (this) {
        is Face.Photo -> entry(wordId).spokenWithArticle
        is Face.Drawing -> sketch.spoken
        is Face.Crowd -> wordIds.joinToString(" et ") { entry(it).spokenWithThe }
        is Face.Group -> some(count, thing) + (if (added > 0) ", et $added de plus" else "") + (if (removed > 0) ", dont $removed en moins" else "")
        is Face.Digit -> "$value"
        is Face.NumberStrip -> values.withGap(missing)
        is Face.Figure -> "un ${form.spoken} ${color.spoken}"
        is Face.Pencil -> kind.painted(color)
        is Face.Necklace -> "le collier ${beads.map { if (beads.distinctBy(Face.Figure::form).size > 1) "${it.form.spoken} ${it.color.spoken}" else it.color.spoken }.withGap(missing)}"
        is Face.BallAt -> "la balle ${place.spoken}"
        is Face.Scene -> moment.label
        is Face.Letter -> letterLabel(letter).let { if (writing == Writing.CAPITAL) it else it.lowercase() } + if (writing == Writing.CURSIVE) " en cursive" else ""
        is Face.Label -> "« $text »"
        is Face.Written -> "« $text »"
        is Face.LetterStrip -> letters.withGap(missing)
        is Face.SoundPlace -> "le ${rankWord(at + 1)} morceau sur $count"
        is Face.Bars -> "des barres : ${rows.joinToString(" ; ") { row -> row.joinToString(" et ") { it.shown } }}"
        is Face.Mix -> things.joinToString(" et ") { (thing, count) -> some(count, thing) }
        is Face.HiddenBox -> "${some(visible, thing)} et ${if (cup) "un gobelet" else "une boîte fermée"}"
        is Face.Shares -> "${thing.many} : ${plates.joinToString(", ")}"
        is Face.Queue -> "la file : ${wordIds.joinToString(", ") { entry(it).spokenWithThe }}"
        is Face.Track -> "le pion sur la case $at" + if (to == at) "" else ", jusqu'à la case $to"
        is Face.Assembly -> model.spoken
        is Face.PencilRow -> pencils.joinToString(", ") { it.inWords }
        is Face.Balance -> "la balance : ${entry(heavy).spokenWithThe} et ${entry(light).spokenWithThe}"
        is Face.Ranked -> "le ${rankWord(at)} jeton sur $count"
        is Face.Dice -> "${if (values.size == 1) "un dé" else "des dés"} : ${values.joinToString(" et ")}"
        is Face.Tens -> "$tens dizaines et $units unités"
        is Face.Euros -> values.joinToString(", ") { "$it €" }
        is Face.Ruler -> "$centimetres cm sur la règle"
        is Face.Chart -> things.zip(counts).joinToString(", ", prefix = if (bars) "le graphique : " else "le tableau : ") { (thing, count) -> "$count ${thing.many}" }
        is Face.Table -> "le tableau, à la case du ${forms[row].spoken} ${hues[column].spoken}"
        is Face.Dots -> if (areAligned) "trois points alignés" else "trois points pas alignés"
        is Face.Step -> tale.steps[rank]
        is Face.Board -> "le pion et sa maison"
        is Face.Arrows -> moves.joinToString(", ") { it.spoken }
        is Face.Land -> landscape.label
        is Face.Plant -> part.spoken
        is Face.Mood -> emotion.label
        is Face.Clock -> if (hour == 1) "1 heure" else "$hour heures"
        is Face.DatePage -> text
        is Face.MonthGrid -> "le $marked $month"
        is Face.Timeline -> "la frise : ${times.joinToString(", ") { it?.inWords ?: GAP }}"
        is Face.RoomPlan -> "le plan, avec le pion près de : ${entry(near.wordId).spokenWithThe}"
        is Face.World -> continent.spoken
        is Face.OnMap -> spot.spoken
        is Face.Flag -> "le drapeau : ${country.spoken}"
        is Face.Thermometer -> "${heat.degrees} degrés"
        is Face.JointAt -> joint.spoken
        is Face.Framed -> "${image.inWords}, dans un cadre"
        is Face.Part -> whole.model.parts[index]
        Face.Ball -> "la balle"
        is Face.Instrument -> Noise.entries.firstOrNull { it.face == this }?.spoken ?: "un instrument"
        Face.NoiseBox -> "la boîte à bruits"
        is Face.Page -> book.told[number].removeSuffix(".")
    }

/**
 * Ce que Léo dit, tel qu'on l'écrit : la voix lit « chemize » et « la lettre gé » pour bien prononcer, les parents lisent « chemise » et « la lettre G ».
 */
internal fun String.asWritten(): String = SPELLED_FOR_THE_VOICE.replace(this) { found ->
    val (letter, word) = found.destructured
    if (letter.isNotEmpty()) "lettre ${LETTERS.getValue(letter)}" else WORDS.getValue(word.lowercase()).let { if (word[0].isUpperCase()) it.capitalized() else it }
}

private val LETTERS: Map<String, String> by lazy { AlphabetContent.byLetter.values.associate { it.spokenName to it.letter.uppercase() } }
private val WORDS: Map<String, String> by lazy { WordCatalog.byId.values.filter { it.spoken != it.written }.associate { it.spoken.lowercase() to it.written } }

private val SPELLED_FOR_THE_VOICE: Regex by lazy {
    fun Set<String>.any() = sortedByDescending { it.length }.joinToString("|", transform = Regex::escape)
    Regex("(?<!\\p{L})(?:lettre (${LETTERS.keys.any()})|((?i:${WORDS.keys.any()})))(?!\\p{L})")
}

private const val GAP = "?"

private fun List<Any>.withGap(missing: Int): String = withIndex().joinToString(", ") { (i, it) -> if (i == missing) GAP else "$it" }

/** « trois pommes », « un jeton » ; rien du tout se dit aussi. */
private fun some(count: Int, thing: Countable?): String = when {
    count == 0 -> "rien"
    thing != null -> thing.amount(count)
    count == 1 -> "un jeton"
    else -> "${numberWord(count)} jetons"
}

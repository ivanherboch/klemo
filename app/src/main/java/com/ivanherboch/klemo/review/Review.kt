package com.ivanherboch.klemo.review

/** Avis donné à un banc : celui des sons, celui des dessins ou celui des jeux. */
enum class Verdict(val label: String) {
    UNRATED("Pas jugé"),
    GOOD("Bon"),
    BAD("Mauvais"),
}

/** Ce qu'on reproche le plus souvent : un appui, au lieu d'une phrase à écrire. */
enum class Flaw(val label: String) {
    // Un son
    OTHER_SOUND("Autre son"),
    CUT("Coupé"),
    HEAVY_END("Fin trop marquée"),
    UNNATURAL("Pas naturel"),

    // Un dessin ; une erreur peut aussi être dans un jeu
    UNCLEAR("Pas clair"),
    UGLY("Moche"),
    MISTAKE("Erreur"),

    // Un jeu
    TOO_HARD("Trop dur"),
    REPETITIVE("Répétitif"),
    UNCLEAR_PICTURE("Dessin pas clair"),
    CONFUSING("Consigne confuse"),
    ;

    companion object {
        val OF_SOUND = listOf(OTHER_SOUND, CUT, HEAVY_END, UNNATURAL)
        val OF_DRAWING = listOf(UNCLEAR, UGLY, MISTAKE)
        val OF_GAME = listOf(TOO_HARD, REPETITIVE, UNCLEAR_PICTURE, CONFUSING, MISTAKE)
    }
}

/** Avis sur un son ou un dessin. [print] : l'empreinte de ce qui a été jugé. */
data class ItemReview(
    val verdict: Verdict = Verdict.UNRATED,
    val comment: String = "",
    val flaws: Set<Flaw> = emptySet(),
    val print: Int? = null,
) {
    /** Les reproches, puis ce qui est écrit : « fin trop marquée, on entend è ». */
    val remark: String get() = (Flaw.entries.filter { it in flaws }.map { it.label.lowercase() } + comment.trim()).filter { it.isNotEmpty() }.joinToString(", ")

    val isEmpty: Boolean get() = verdict == Verdict.UNRATED && remark.isEmpty()

    /** Le même avis une seconde fois le retire. */
    fun toggled(verdict: Verdict): ItemReview {
        val chosen = if (this.verdict == verdict) Verdict.UNRATED else verdict
        return copy(verdict = chosen, flaws = if (chosen == Verdict.BAD) flaws else emptySet())
    }

    fun toggled(flaw: Flaw): ItemReview = copy(flaws = if (flaw in flaws) flaws - flaw else flaws + flaw)
}

/** Ce qu'on juge à un banc. */
interface Judgeable {
    val id: String

    /** Son empreinte : elle change quand il est refait. */
    val print: Int?

    /** Tout ce que son avis juge d'un coup. */
    val ids: List<String> get() = listOf(id)

    /** Il a été refait depuis [review], qui ne dit rien du nouveau. */
    fun isNewerThan(review: ItemReview): Boolean = review.print != print
}

/** Où en est un banc. */
data class ReviewCounts(val total: Int, val good: Int, val bad: Int) {
    val rated: Int get() = good + bad
    val unrated: Int get() = (total - rated).coerceAtLeast(0)

    /** Ce qui attend quelqu'un : à juger, ou à refaire. */
    val left: Int get() = unrated + bad

    companion object {
        fun of(things: List<Judgeable>, reviews: Map<String, ItemReview>): ReviewCounts {
            val verdicts = things.groupingBy { reviews[it.id]?.verdict }.eachCount()
            return ReviewCounts(total = things.size, good = verdicts[Verdict.GOOD] ?: 0, bad = verdicts[Verdict.BAD] ?: 0)
        }
    }
}

/** Les avis donnés, rangés par [Judgeable.id] : [reviews], ceux qui valent encore ; [outdated], ceux d'avant, sur ce qui a été refait depuis. */
class Judged private constructor(val reviews: Map<String, ItemReview>, val outdated: Map<String, ItemReview>) {
    companion object {
        fun of(things: List<Judgeable>, all: Map<String, ItemReview>): Judged {
            val valid = mutableMapOf<String, ItemReview>()
            val outdated = mutableMapOf<String, ItemReview>()
            for (thing in things) {
                val (old, current) = thing.ids.mapNotNull { all[it] }.partition(thing::isNewerThan)
                // Avant, on jugeait « so » et « seau » à part : le reproche l'emporte.
                val best = current.minByOrNull { listOf(Verdict.BAD, Verdict.GOOD, Verdict.UNRATED).indexOf(it.verdict) }
                if (best != null) valid[thing.id] = best else old.firstOrNull()?.let { outdated[thing.id] = it }
            }
            return Judged(valid, outdated)
        }
    }
}

/** Un banc : tout ce qu'on y juge, et les avis qui valent encore. */
class JudgedBench<out T : Judgeable>(val things: List<T>, val reviews: Map<String, ItemReview>) {
    val counts: ReviewCounts = ReviewCounts.of(things, reviews)

    /** Ce qui est à corriger : jugé mauvais, ou pas encore jugé mais avec une remarque. Ce qui est devenu bon ne l'est plus, même si l'ancien reproche est resté. */
    val flagged: List<T> = things.filter { thing -> reviews[thing.id].let { it != null && it.verdict != Verdict.GOOD && !it.isEmpty } }

    /** Le même, où chaque remarque passe par [how]. */
    fun saying(how: (String) -> String) = JudgedBench(things, reviews.mapValues { (_, review) -> review.copy(comment = how(review.comment)) })
}

/** Tous les avis, où celui de [thing] a changé. Il va à tout ce que [thing] juge d'un coup ; ce qui est refait se juge à neuf. */
fun Map<String, ItemReview>.judging(thing: Judgeable, change: (ItemReview) -> ItemReview): Map<String, ItemReview> {
    val known = thing.ids.mapNotNull(::get).filterNot(thing::isNewerThan)
    val review = change(known.firstOrNull { it.verdict == Verdict.BAD } ?: known.firstOrNull() ?: ItemReview()).copy(print = thing.print)
    return this + thing.ids.associateWith { review }
}

/** Ce qui n'est pas mauvais dans [things] est bon. */
fun Map<String, ItemReview>.othersAreGood(things: List<Judgeable>): Map<String, ItemReview> =
    things.fold(this) { all, thing -> all.judging(thing) { if (it.verdict == Verdict.BAD) it else it.copy(verdict = Verdict.GOOD, flaws = emptySet()) } }

/**
 * Ce banc dans le bilan : où il en est, ce qui est à refaire d'abord, [line] par [line], puis le reste, [name] après [name], en une ligne par [list].
 * [thing] : « son » ou « dessin ». [unseen] : le titre de ce qui n'est pas jugé, et ce qu'il reste à en faire.
 */
fun <T : Judgeable> JudgedBench<T>.verdicts(thing: String, unseen: Pair<String, String>, list: (T) -> String, name: (T) -> String, line: (T) -> String): String = buildString {
    appendLine("- **Jugés** : ${counts.rated} ${thing}s sur ${counts.total} (${counts.good} bons, ${counts.bad} mauvais)")
    if (counts.rated == 0 && flagged.isEmpty()) return@buildString
    appendLine()
    appendLine("## À corriger (${flagged.size})")
    if (flagged.isEmpty()) appendLine("Rien pour l'instant.")
    for (item in flagged) {
        val review = reviews.getValue(item.id)
        appendLine("- [${review.verdict.label}] ${line(item)}" + review.remark.let { if (it.isEmpty()) "" else " — $it" })
    }
    for (verdict in listOf(Verdict.GOOD, Verdict.UNRATED)) {
        val said = (things - flagged.toSet()).filter { (reviews[it.id]?.verdict ?: Verdict.UNRATED) == verdict }
        if (said.isEmpty()) continue
        appendLine()
        appendLine("## ${if (verdict == Verdict.GOOD) "Bons" else unseen.first} (${said.size})")
        for ((title, same) in said.groupBy(list)) {
            appendLine("- $title (${same.size}) : ${if (verdict == Verdict.UNRATED && same.size > MANY) unseen.second else same.joinToString(", ") { name(it) + reviews[it.id]?.remark.orEmpty().let { said -> if (said.isEmpty()) "" else " (« $said »)" } }}")
        }
    }
}

/** Au-delà, la liste de ce qui n'est pas jugé n'apprend rien : son nombre suffit. */
private const val MANY = 20

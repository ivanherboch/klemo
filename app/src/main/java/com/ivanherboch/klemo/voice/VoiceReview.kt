package com.ivanherboch.klemo.voice

import java.util.Locale

/** Avis donné sur un son au banc d'écoute. */
enum class Verdict(val label: String) {
    UNRATED("À écouter"),
    GOOD("Bon"),
    BAD("Mauvais"),
}

/** Ce qu'on reproche le plus souvent à un son : un appui, au lieu d'une phrase à écrire. */
enum class Flaw(val label: String) {
    OTHER_SOUND("Autre son"),
    CUT("Coupé"),
    HEAVY_END("Fin trop marquée"),
    UNNATURAL("Pas naturel"),
}

/** Avis sur un élément vocal. [sound] : l'empreinte de l'enregistrement jugé. */
data class ItemReview(
    val verdict: Verdict = Verdict.UNRATED,
    val comment: String = "",
    val flaws: Set<Flaw> = emptySet(),
    val sound: Int? = null,
) {
    /** Les reproches, puis ce qui est écrit : « fin trop marquée, on entend è ». */
    val remark: String get() = (Flaw.entries.filter { it in flaws }.map { it.label.lowercase() } + comment.trim()).filter { it.isNotEmpty() }.joinToString(", ")

    val isEmpty: Boolean get() = verdict == Verdict.UNRATED && remark.isEmpty()
}

/** Statistiques d'évaluation pour un ensemble d'éléments. */
data class ReviewCounts(
    val total: Int,
    val good: Int,
    val bad: Int,
) {
    val rated: Int get() = good + bad
    val unrated: Int get() = (total - rated).coerceAtLeast(0)

    /** Ce qui attend quelqu'un : à écouter, ou à refaire. */
    val left: Int get() = unrated + bad
}

/** Les avis donnés, rangés par [BenchSound.id] : [reviews], ceux qui valent encore ; [outdated], ceux d'avant, sur un son refait depuis. */
class Judged private constructor(val reviews: Map<String, ItemReview>, val outdated: Map<String, ItemReview>) {
    companion object {
        fun of(sounds: List<BenchSound>, all: Map<String, ItemReview>): Judged {
            val valid = mutableMapOf<String, ItemReview>()
            val outdated = mutableMapOf<String, ItemReview>()
            for (sound in sounds) {
                val (old, current) = sound.items.mapNotNull { all[it.id] }.partition(sound::isNewerThan)
                // Avant, on jugeait « so » et « seau » à part : le reproche l'emporte.
                val best = current.minByOrNull { listOf(Verdict.BAD, Verdict.GOOD, Verdict.UNRATED).indexOf(it.verdict) }
                if (best != null) valid[sound.id] = best else old.firstOrNull()?.let { outdated[sound.id] = it }
            }
            return Judged(valid, outdated)
        }
    }
}

/** Le bilan à envoyer (partage ou presse-papiers), sans dépendance Android : ce qui est à refaire d'abord, le reste en une ligne par liste. */
object VoiceReport {
    fun counts(sounds: List<BenchSound>, reviews: Map<String, ItemReview>): ReviewCounts {
        val verdicts = sounds.groupingBy { reviews[it.id]?.verdict }.eachCount()
        return ReviewCounts(total = sounds.size, good = verdicts[Verdict.GOOD] ?: 0, bad = verdicts[Verdict.BAD] ?: 0)
    }

    fun formatMarkdown(
        sounds: List<BenchSound>,
        reviews: Map<String, ItemReview>,
        engineInfo: VoiceEngineInfo,
        speechRate: Float,
        deviceInfo: String,
        appVersion: String,
    ): String = buildString {
        val global = counts(sounds, reviews)
        appendLine("# Klémo — Bilan d'écoute voix (v$appVersion)")
        appendLine()
        appendLine("- **Appareil** : $deviceInfo")
        appendLine("- **Voix** : ${Recordings.VOICE_NAME}, vitesse ${String.format(Locale.FRANCE, "%.2f", speechRate)}×")
        if (engineInfo.talkBackActive) appendLine("- **TalkBack** : actif")
        appendLine("- **Jugés** : ${global.rated} sons sur ${global.total} (${global.good} bons, ${global.bad} mauvais)")

        val flagged = sounds.filter { sound -> reviews[sound.id].let { it != null && (it.verdict == Verdict.BAD || it.remark.isNotEmpty()) } }
        appendLine()
        appendLine("## À corriger (${flagged.size})")
        if (flagged.isEmpty()) appendLine("Rien pour l'instant.")
        for (sound in flagged) {
            val review = reviews.getValue(sound.id)
            appendLine("- [${review.verdict.label}] **${sound.written().joinToString(", ")}** (`${sound.id}`${sound.expected()?.let { ", $it" }.orEmpty()}) → « ${sound.spoken} »" + review.remark.let { if (it.isEmpty()) "" else " — $it" })
        }

        for (verdict in listOf(Verdict.GOOD, Verdict.UNRATED)) {
            val said = (sounds - flagged.toSet()).filter { (reviews[it.id]?.verdict ?: Verdict.UNRATED) == verdict }
            if (said.isEmpty()) continue
            appendLine()
            appendLine("## ${if (verdict == Verdict.GOOD) "Bons" else "Pas encore écoutés"} (${said.size})")
            for ((category, list) in said.groupBy { it.items.first().category }) {
                appendLine("- ${category.label} (${list.size}) : ${if (verdict == Verdict.UNRATED && list.size > MANY) "à écouter" else list.joinToString(", ") { it.written().first() }}")
            }
        }
    }

    /** Au-delà, la liste de ce qui n'est pas écouté n'apprend rien : son nombre suffit. */
    private const val MANY = 20
}

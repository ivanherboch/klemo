package com.ivanherboch.klemo.voice

import java.util.Locale

/** Avis laissé lors de l'écoute sur téléphone. */
enum class Verdict(val label: String) {
    UNRATED("À écouter"),
    GOOD("Bon"),
    BAD("Mauvais"),
}

/** Avis des parents sur un élément vocal. */
data class ItemReview(val verdict: Verdict = Verdict.UNRATED, val comment: String = "")

/** Statistiques d'évaluation pour un ensemble d'éléments. */
data class ReviewCounts(
    val total: Int,
    val good: Int,
    val bad: Int,
) {
    val rated: Int get() = good + bad
    val unrated: Int get() = (total - rated).coerceAtLeast(0)
}

/** Formatage du bilan exportable (partage ou presse-papiers) sans dépendance Android. */
object VoiceReport {
    fun counts(items: List<VoiceItem>, reviews: Map<String, ItemReview>): ReviewCounts {
        var good = 0
        var bad = 0
        for (item in items) {
            when (reviews[item.id]?.verdict) {
                Verdict.GOOD -> good++
                Verdict.BAD -> bad++
                else -> Unit
            }
        }
        return ReviewCounts(total = items.size, good = good, bad = bad)
    }

    fun formatMarkdown(
        items: List<VoiceItem>,
        reviews: Map<String, ItemReview>,
        engineInfo: VoiceEngineInfo,
        speechRate: Float,
        deviceInfo: String,
        appVersion: String,
    ): String = buildString {
        val global = counts(items, reviews)
        appendLine("# Klémo — Bilan d'écoute voix (v$appVersion)")
        appendLine()
        appendLine("- **Appareil** : $deviceInfo")
        appendLine("- **Voix** : ${Recordings.VOICE_NAME}, vitesse ${String.format(Locale.FRANCE, "%.2f", speechRate)}×")
        engineInfo.voiceName?.let { appendLine("- **Voix de l'appareil, pour les prénoms rares** : $it") }
        appendLine("- **TalkBack actif** : ${if (engineInfo.talkBackActive) "oui" else "non"}")
        appendLine("- **Volume média à zéro** : ${if (engineInfo.mediaVolumeZero) "oui" else "non"}")
        appendLine("- **Progression** : ${global.rated}/${global.total} évalués (Bons : ${global.good}, Mauvais : ${global.bad}, À écouter : ${global.unrated})")
        appendLine()
        appendLine("## Résumé par catégorie")
        appendLine("| Catégorie | Total | Bons | Mauvais | À écouter |")
        appendLine("|---|---:|---:|---:|---:|")
        for (cat in VoiceCategory.entries) {
            val c = counts(items.filter { it.category == cat }, reviews)
            appendLine("| ${cat.label} | ${c.total} | ${c.good} | ${c.bad} | ${c.unrated} |")
        }

        val flagged = items.filter { item -> reviews[item.id].let { it != null && (it.verdict == Verdict.BAD || it.comment.isNotBlank()) } }
        if (flagged.isNotEmpty()) {
            appendLine()
            appendLine("## Points à corriger (${flagged.size})")
            for (item in flagged) appendLine(line(item, reviews, detailed = true))
        }

        appendLine()
        appendLine("## Liste complète")
        for (cat in VoiceCategory.entries) {
            appendLine()
            appendLine("### ${cat.label}")
            for (item in items.filter { it.category == cat }) appendLine(line(item, reviews, detailed = false))
        }
    }

    private fun line(item: VoiceItem, reviews: Map<String, ItemReview>, detailed: Boolean): String {
        val review = reviews[item.id] ?: ItemReview()
        val name = if (detailed) "**${item.written}** (`${item.id}`, ${item.category.label})" else item.written
        return "- [${review.verdict.label}] $name → « ${item.spoken} »" + review.comment.trim().let { if (it.isEmpty()) "" else " — $it" }
    }
}

package com.ivanherboch.klemo.voice

import java.util.Locale

/** Avis laissé lors de l'écoute sur téléphone. */
enum class Verdict(val label: String) {
    UNRATED("À écouter"),
    GOOD("Bon"),
    BAD("Mauvais"),
}

/** Avis et éventuelle correction de prononciation d'un élément vocal. */
data class ItemReview(
    val verdict: Verdict = Verdict.UNRATED,
    val customSpoken: String? = null,
    val comment: String = "",
    val lastMode: PlaybackMode? = null,
)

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
        appendLine("- **Moteur TTS** : ${engineInfo.enginePackage ?: "inconnu"}")
        appendLine("- **Voix FR hors-ligne** : ${engineInfo.voiceName ?: "aucune"} (${engineInfo.offlineFrenchVoicesCount})")
        appendLine("- **Vitesse TTS** : ${String.format(Locale.FRANCE, "%.2f", speechRate)}×")
        appendLine("- **TalkBack actif** : ${if (engineInfo.talkBackActive) "oui" else "non"}")
        appendLine("- **Volume média à zéro** : ${if (engineInfo.mediaVolumeZero) "oui" else "non"}")
        appendLine("- **Progression** : ${global.rated}/${global.total} évalués (Bons : ${global.good}, Mauvais : ${global.bad}, À écouter : ${global.unrated})")
        reviews.preferredVoice()?.let { appendLine("- **Voix préférée** : ${it.label}") }
        appendLine()
        appendLine("## Résumé par catégorie")
        appendLine("| Catégorie | Total | Bons | Mauvais | À écouter |")
        appendLine("|---|---:|---:|---:|---:|")
        for (cat in VoiceCategory.entries) {
            val c = counts(items.filter { it.category == cat }, reviews)
            appendLine("| ${cat.label} | ${c.total} | ${c.good} | ${c.bad} | ${c.unrated} |")
        }

        val flagged = items.filter { item ->
            val r = reviews[item.id]
            r != null && (r.verdict == Verdict.BAD || r.customSpoken != null || r.comment.isNotBlank())
        }
        if (flagged.isNotEmpty()) {
            appendLine()
            appendLine("## Points à corriger (${flagged.size})")
            for (item in flagged) {
                val r = reviews[item.id] ?: ItemReview()
                val spokenText = r.customSpoken ?: item.spoken
                val changed = if (r.customSpoken != null && r.customSpoken != item.spoken) {
                    " (modifié depuis « ${item.spoken} »)"
                } else ""
                val mode = r.lastMode?.let { " · mode : ${it.label}" } ?: ""
                val comment = r.comment.trim().takeIf { it.isNotEmpty() }?.let { " · note : $it" } ?: ""
                appendLine("- [${r.verdict.label}] **${item.written}** (`${item.id}`, ${item.category.label}) → spoken : « $spokenText »$changed$mode$comment")
            }
        }

        appendLine()
        appendLine("## Liste complète")
        for (cat in VoiceCategory.entries) {
            appendLine()
            appendLine("### ${cat.label}")
            for (item in items.filter { it.category == cat }) {
                val r = reviews[item.id] ?: ItemReview()
                val spokenText = r.customSpoken ?: item.spoken
                val modifiedTag = if (r.customSpoken != null && r.customSpoken != item.spoken) " [modifié]" else ""
                val modeTag = r.lastMode?.let { " (${it.label})" } ?: ""
                val commentTag = r.comment.trim().takeIf { it.isNotEmpty() }?.let { " — $it" } ?: ""
                appendLine("- [${r.verdict.label}] ${item.written} → « $spokenText »$modifiedTag$modeTag$commentTag")
            }
        }
    }
}

package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.ReviewCounts
import com.ivanherboch.klemo.review.appendVerdicts
import java.util.Locale

/** Le bilan du banc d'écoute, à envoyer (partage ou presse-papiers), sans dépendance Android. */
object VoiceReport {
    fun formatMarkdown(
        sounds: List<BenchSound>,
        reviews: Map<String, ItemReview>,
        engineInfo: VoiceEngineInfo,
        speechRate: Float,
        deviceInfo: String,
        appVersion: String,
    ): String = buildString {
        val global = ReviewCounts.of(sounds, reviews)
        appendLine("# Klémo — Bilan d'écoute voix (v$appVersion)")
        appendLine()
        appendLine("- **Appareil** : $deviceInfo")
        appendLine("- **Voix** : ${Recordings.VOICE_NAME}, vitesse ${String.format(Locale.FRANCE, "%.2f", speechRate)}×")
        if (engineInfo.talkBackActive) appendLine("- **TalkBack** : actif")
        appendLine("- **Jugés** : ${global.rated} sons sur ${global.total} (${global.good} bons, ${global.bad} mauvais)")
        appendVerdicts(sounds, reviews, unseen = "Pas encore écoutés" to "à écouter", list = { it.items.first().category.label }, name = { it.written().first() }) { sound ->
            "**${sound.written().joinToString(", ")}** (`${sound.id}`${sound.expected()?.let { ", $it" }.orEmpty()}) → « ${sound.spoken} »"
        }
    }
}

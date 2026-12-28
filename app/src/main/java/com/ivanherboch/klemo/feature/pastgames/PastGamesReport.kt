package com.ivanherboch.klemo.feature.pastgames

import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.data.PastGame
import com.ivanherboch.klemo.data.hiding
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** « Trouvé, après avoir touché « O » » : ce que l'enfant a fait, pour ses parents. */
internal val PastGame.result: String
    get() {
        val names = touched.joinToString(", ") { "« $it »" }
        val after = when {
            names.isNotEmpty() -> if (outcome == Outcome.SHOWN) ". Avant, l'enfant avait touché $names" else ", après avoir touché $names"
            mistakes == 1 -> ", après une erreur"
            mistakes > 1 -> ", après $mistakes erreurs"
            else -> ""
        }
        return when {
            isOnlyHeard -> "Une petite leçon : rien à trouver"
            outcome == Outcome.SHOWN -> "Léo a montré la réponse$after"
            !isSettled -> "Pas fini$after"
            outcome == Outcome.ALONE -> "Trouvé du premier coup"
            else -> (if (after.isEmpty()) "Fait" else "Trouvé") + after
        }
    }

/** « 12 secondes, consigne redemandée 2 fois. » */
internal val PastGame.manner: String
    get() = listOfNotNull(
        if (seconds == 1) "1 seconde" else "$seconds secondes",
        "consigne redemandée $again fois".takeIf { again > 0 },
        "Léo a relancé $reminders fois".takeIf { reminders > 0 },
        "$early appuis avant la fin de la consigne".takeIf { early > 1 },
    ).joinToString(", ", postfix = ".")

/** Le savoir-faire, en clair. */
internal val PastGame.title: String get() = skill?.label ?: "Un jeu retiré depuis"

/** Le bilan des jeux, à envoyer (partage ou presse-papiers) : ce qui ne va pas d'abord, avec la question exacte, puis ce qui a été joué. Jamais le prénom. */
internal object PastGamesReport {
    private val MOMENT = DateTimeFormatter.ofPattern("d MMMM, H 'h' mm", Locale.FRANCE)

    fun of(state: PastGamesState, device: String, appVersion: String, zone: ZoneId = ZoneId.systemDefault()): String = buildString {
        val games = state.games.orEmpty()
        fun moment(game: PastGame) = MOMENT.format(Instant.ofEpochMilli(game.at).atZone(zone))
        appendLine("# Klémo — Bilan des jeux (v$appVersion)")
        appendLine()
        appendLine("- **Appareil** : $device")
        appendLine("- **Classe** : ${state.level.label}")
        appendLine("- **Jeux revus** : ${games.size}" + if (games.isEmpty()) "" else ", du ${moment(games.last())} au ${moment(games.first())}")
        appendLine()
        appendLine("## À corriger (${state.flagged.size})")
        if (state.flagged.isEmpty()) appendLine("Rien pour l'instant.")
        for (game in state.flagged) {
            appendLine()
            appendLine("### ${game.title} (`${game.skill?.id}`), le ${moment(game)}")
            appendLine("- **Reproche** : ${game.review.remark}")
            if (game.asked.isNotEmpty()) appendLine("- **Consigne** : « ${game.asked} »")
            appendLine("- **Résultat** : ${game.result}. ${game.manner}")
            if (game.difficulty != null) appendLine("- **Difficulté** : ${game.difficulty}")
            appendLine("- **Dans ces ${games.size} jeux** : ${games.count { it.skill == game.skill }} fois ce savoir-faire, ${games.count { it.skill == game.skill && it.asked == game.asked }} fois cette consigne")
            appendLine("- **Jeu** : `${game.game}`")
        }
        if (games.isEmpty()) return@buildString
        appendLine()
        appendLine("## Tous les jeux, par savoir-faire")
        for ((_, same) in games.groupBy { it.skill }.toList().sortedByDescending { it.second.size }) {
            val ends = Outcome.entries.mapNotNull { how -> same.count { it.outcome == how }.takeIf { it > 0 }?.let { "$it ${how.name}" } }
            appendLine("- ${same.first().title} (`${same.first().skill?.id}`) : ${same.size}" + if (ends.isEmpty()) "" else ends.joinToString(", ", prefix = " (", postfix = ")"))
        }
    }.hiding(state.childName)
}

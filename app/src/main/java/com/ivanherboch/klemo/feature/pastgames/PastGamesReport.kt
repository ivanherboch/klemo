package com.ivanherboch.klemo.feature.pastgames

import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.data.PastGame
import com.ivanherboch.klemo.feature.parent.dayOfMonth
import com.ivanherboch.klemo.feature.rest.clockTime
import com.ivanherboch.klemo.review.Verdict
import java.time.Instant
import java.time.ZoneId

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
        "posé $times fois ce jour-là".takeIf { times > 1 },
        "raté $failures fois".takeIf { isMissed && failures > 1 },
    ).joinToString(", ", postfix = ".")

/** Le savoir-faire, en clair. */
internal val PastGame.title: String get() = skill?.label ?: "Un jeu retiré depuis"

/** « 28 décembre, 15 h 47 ». */
internal fun PastGame.moment(zone: ZoneId = ZoneId.systemDefault()): String = "${dayOfMonth(Instant.ofEpochMilli(at).atZone(zone).toLocalDate())}, ${clockTime(at, zone)}"

/** « Bonne réponse : une bille. » Une phrase entière garde son point ; nul s'il n'y avait rien à trouver. */
internal val PastGame.solution: String? get() = words.right?.let { "Bonne réponse : ${it.trimEnd('.')}." }

/** Dans le bilan, les derniers jeux d'un enfant, du plus récent au plus ancien : ce qui est mal fait d'abord, avec la question exacte, ce qui l'a gêné, puis tout ce qui a été joué. */
internal fun gamesReport(games: List<PastGame>, zone: ZoneId): String = buildString {
    if (games.isEmpty()) {
        appendLine("- **Jeux gardés** : aucun")
        return@buildString
    }
    val flagged = games.filter { it.isFlagged }
    val toCheck = games.filter { it.isToCheck }
    appendLine("- **Jeux gardés** : ${games.size}, du ${games.last().moment(zone)} au ${games.first().moment(zone)}")
    appendLine("- **Avec leur image** : ${games.count { it.pictures.isNotEmpty() }}")
    appendLine("- **Trouvés bien faits** : ${games.count { it.review.verdict == Verdict.GOOD }}")
    appendLine()
    appendLine("## À corriger (${flagged.size})")
    if (flagged.isEmpty()) appendLine("Rien pour l'instant.")
    for (game in flagged) {
        appendLine()
        appendLine("### ${game.title} (`${game.skill?.id}`), le ${game.moment(zone)}")
        appendLine("- **Reproche** : ${game.review.remark}")
        if (game.asked.isNotEmpty()) appendLine("- **Consigne** : « ${game.asked} »")
        game.words.stage?.let { appendLine("- **Grande image** : $it") }
        if (game.words.cards.isNotEmpty()) appendLine("- **Cartes** : ${game.words.cards.joinToString(", ")}")
        game.solution?.let { appendLine("- $it") }
        appendLine("- **Résultat** : ${game.result}. ${game.manner}")
        if (game.difficulty != null) appendLine("- **Difficulté** : ${game.difficulty}")
        appendLine("- **Dans ces ${games.size} jeux** : ${games.count { it.skill == game.skill }} fois ce savoir-faire, ${games.count { it.skill == game.skill && it.asked == game.asked }} fois cette consigne")
        appendLine("- **Jeu** : `${game.game}`")
    }
    if (toCheck.isNotEmpty()) {
        appendLine()
        appendLine("## Ce qui a gêné l'enfant, pas encore vérifié (${toCheck.size})")
        for (game in toCheck) appendLine("- `${game.skill?.id}` « ${game.asked} » ${listOfNotNull(game.solution, "${game.result}.", game.manner).joinToString(" ")}")
    }
    appendLine()
    appendLine("## Tous les jeux, par savoir-faire")
    for ((_, same) in games.groupBy { it.skill }.toList().sortedByDescending { it.second.size }) {
        val ends = Outcome.entries.mapNotNull { how -> same.count { it.outcome == how }.takeIf { it > 0 }?.let { "$it ${how.name}" } }
        appendLine("- ${same.first().title} (`${same.first().skill?.id}`) : ${same.size}" + if (ends.isEmpty()) "" else ends.joinToString(", ", prefix = " (", postfix = ")"))
    }
}

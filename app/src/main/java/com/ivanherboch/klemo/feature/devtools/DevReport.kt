package com.ivanherboch.klemo.feature.devtools

import com.ivanherboch.klemo.data.PastGame
import com.ivanherboch.klemo.data.hiding
import com.ivanherboch.klemo.feature.drawinglab.Drawing
import com.ivanherboch.klemo.feature.drawinglab.drawingReport
import com.ivanherboch.klemo.feature.pastgames.gamesReport
import com.ivanherboch.klemo.review.JudgedBench
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.soundReport
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Ce qu'un enfant a joué. [level] : sa classe, telle qu'elle s'écrit dans une phrase. */
class PlayedGames(val firstName: String, val level: String, val games: List<PastGame>)

/** Ce qui est à corriger, en une ligne : « 8 sons, 2 dessins, 1 jeu ». */
internal fun toFix(sounds: Int, drawings: Int, games: Int): String =
    listOf(sounds to "son", drawings to "dessin", games to "jeu").filter { it.first > 0 }.joinToString(", ") { (count, thing) -> counted(count, thing) }.ifEmpty { "rien pour l'instant" }

/** « 1 son », « 2 sons », « 2 jeux ». */
internal fun counted(count: Int, thing: String): String = "$count $thing" + if (count < 2) "" else if (thing.endsWith("eu")) "x" else "s"

/**
 * Le seul bilan de Klémo : ce que les parents ont dit des sons, des dessins et des jeux, et l'historique des jeux s'ils le gardent. Jamais le prénom, ni les images.
 * [text] se lit et se copie ; [history], trop long pour cela, n'est que dans le fichier ([file]).
 */
class DevReport(val toFix: String, val text: String, val history: String?) {
    /** `scripts/historique.py` y retrouve l'historique : la seule ligne qui commence par une accolade. */
    val file: String get() = if (history == null) text else "$text\n# L'historique des jeux\n\n$history\n"

    companion object {
        private val MOMENT = DateTimeFormatter.ofPattern("d MMMM yyyy, H 'h' mm", Locale.FRANCE)

        /** [about] : la version, l'appareil et la voix, ligne par ligne. [children] : dans l'ordre de l'historique, où ils portent le même numéro. */
        fun of(
            appVersion: String,
            about: List<Pair<String, String>>,
            sounds: JudgedBench<BenchSound>,
            drawings: JudgedBench<Drawing>,
            children: List<PlayedGames>,
            history: String?,
            now: Long,
            zone: ZoneId = ZoneId.systemDefault(),
        ): DevReport {
            val names = children.map { it.firstName }
            fun String.nameless() = names.fold(this) { text, name -> text.hiding(name) }
            val fix = toFix(sounds.flagged.size, drawings.flagged.size, children.sumOf { child -> child.games.count { it.isFlagged } })
            val text = buildString {
                appendLine("# Klémo — Bilan (v$appVersion)")
                appendLine()
                appendLine("- **Date** : ${MOMENT.format(Instant.ofEpochMilli(now).atZone(zone))}")
                for ((what, value) in about) appendLine("- **$what** : $value")
                appendLine("- **À corriger** : $fix")
                appendLine()
                appendLine("# Les sons")
                append(soundReport(sounds.saying { it.nameless() }))
                appendLine()
                appendLine("# Les dessins")
                append(drawingReport(drawings.saying { it.nameless() }))
                for ((i, child) in children.withIndex()) {
                    appendLine()
                    appendLine("# Les jeux de l'enfant ${i + 1}, ${child.level}")
                    append(gamesReport(child.games.map { it.copy(review = it.review.copy(comment = it.review.comment.nameless())) }, zone).hiding(child.firstName))
                }
                if (history == null) {
                    appendLine()
                    appendLine("L'historique des jeux est éteint.")
                }
            }
            return DevReport(fix, text, history)
        }
    }
}

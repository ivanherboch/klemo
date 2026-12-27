package com.ivanherboch.klemo.data

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.openLessons
import java.io.File
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Provisoire : toutes les parties jouées, dans un fichier que les parents enregistrent où ils veulent. L'analyser sert à rendre les jeux plus agréables et l'apprentissage meilleur
 * (`scripts/historique.py`).
 *
 * Le journal des jeux dit seulement ce qui a été joué, et s'il a fallu aider. Ici, une ligne par séance qui s'ouvre (son plan, et le besoin auquel répond chaque jeu), par exercice (sa
 * question, ses cartes, ce que l'enfant a fait, et s'il a attendu, touché trop tôt ou redemandé la consigne), par séance qui finit ou s'arrête en route, et par page visitée.
 *
 * Un fichier par enfant dans [folder], sur cet appareil seulement : ni la sauvegarde d'Android ni la synchronisation ne l'emportent. Le prénom n'y est jamais.
 * Rien de tout cela ne doit gêner un jeu : on écrit à part, et un disque plein ne se voit pas.
 *
 * Pour s'en passer : supprimer ce fichier, `HistoryCard`, `rememberHistoryFile` et ce que le compilateur réclame ensuite, puis le dossier sur les appareils.
 */
class GameHistory(private val folder: File, private val scope: CoroutineScope, private val content: suspend () -> UserBackup.Content) {
    @OptIn(ExperimentalCoroutinesApi::class)
    private val oneByOne = Dispatchers.IO.limitedParallelism(1)

    /** Une séance s'ouvre. [skills] : ce que l'enfant savait quand elle a été composée. */
    internal fun opens(child: ChildProfile, level: SchoolLevel, session: ExerciseSessionState, skills: SkillBook, about: Map<String, Any>, now: Long) = note(child) {
        JSONObject(about).put("opens", now).put("mode", session.mode.name).put("level", level.id)
            .put("lesson", session.lesson?.number)
            .put("confident", skills.isConfident)
            .put("open", JSONArray(skills.openLessons(level).map { it.id }))
            .put("plan", JSONArray(session.queue.map { JSONArray(listOf(it.id, it.practises.id, skills.need(it.practises).name, skills.difficulty(it.practises).name)) }))
    }

    /** L'exercice de [session] quitte l'écran, fini ou non. */
    fun leaves(child: ChildProfile, session: ExerciseSessionState, seconds: Int, outcome: Outcome?, attention: Map<String, Any>, now: Long) {
        val game = session.current ?: return
        note(child) {
            JSONObject(attention).put("leaves", now).put("id", game.id).put("skill", game.practises.id).put("seconds", seconds).put("outcome", outcome?.name)
                .put("settled", session.isSettled)
                .put("mistakes", session.attemptsOnCurrent)
                .put("wrong", JSONArray(session.triedWrongIds))
                .put("game", game.without(child.name))
        }
    }

    /** Une séance se termine ; ou l'enfant s'en va avant la fin, à l'exercice « at ». */
    fun ends(child: ChildProfile, session: ExerciseSessionState, now: Long) = note(child) {
        JSONObject().put("ends", now).put("finished", session.finished).put("at", session.index).put("of", session.queue.size)
    }

    /** L'enfant quitte une page de Klémo, ou Klémo tout court, après y avoir passé [seconds] secondes. */
    fun visited(child: ChildProfile, page: String, seconds: Long, now: Long) = note(child) {
        JSONObject().put("visited", now).put("page", page).put("seconds", seconds)
    }

    private fun note(child: ChildProfile, line: () -> JSONObject) {
        scope.launch(oneByOne) { runCatching { fileOf(child.createdAt).add("${line()}\n") } }
    }

    /**
     * Le fichier entier : les progrès, les réglages et le journal que l'appareil a déjà, sous la forme d'une sauvegarde sans prénom ; puis, enfant par enfant, ce qui a été proposé.
     */
    suspend fun export(appVersion: String, now: Long = System.currentTimeMillis()): String = withContext(oneByOne) {
        val all = content().present()
        val nameless = all.copy(profiles = all.profiles.mapIndexed { i, child -> child.copy(name = "Enfant ${i + 1}") })
        val proposed = all.profiles.map { child -> JSONObject().put("profileId", child.id).put("lines", JSONArray(linesOf(child))) }
        UserBackup.encode(nameless, appVersion, now).put("format", FORMAT).put("zone", ZoneId.systemDefault().id).put("proposed", JSONArray(proposed)).toString()
    }

    /** Une ligne coupée, parce que l'appareil s'est éteint, ne fait pas perdre les autres. */
    private fun linesOf(child: ChildProfile): List<JSONObject> =
        fileOf(child.createdAt).takeIf { it.exists() }?.readLines().orEmpty().mapNotNull { runCatching { JSONObject(it) }.getOrNull() }

    /** Un enfant effacé, reconnu par la date de création de son profil, ne laisse rien ici. */
    suspend fun forget(createdAt: Long) {
        withContext(oneByOne) { fileOf(createdAt).delete() }
    }

    /** Un enfant peut aussi avoir été effacé d'un autre appareil. */
    suspend fun keepOnly(children: Set<Long>) = withContext(oneByOne) {
        for (file in folder.listFiles().orEmpty()) if (file.nameWithoutExtension.toLongOrNull() !in children) file.delete()
    }

    private fun fileOf(createdAt: Long) = File(folder, "$createdAt.txt")

    private fun File.add(line: String) {
        folder.mkdirs()
        appendText(line)
        if (length() <= MOST_BYTES) return
        val lines = readLines()
        val shorter = File(folder, "$name.new")
        shorter.writeText(lines.drop(lines.size / 2).joinToString("\n", postfix = "\n"))
        shorter.renameTo(this)
    }

    companion object {
        const val FORMAT = "klemo-historique"

        /** Par enfant : plus d'un mois de jeu. Au-delà, la moitié la plus ancienne s'en va. */
        const val MOST_BYTES = 3L * 1024 * 1024
    }
}

/** L'exercice en entier. S'il cite le prénom de l'enfant, ou l'épelle, il n'en reste que la sorte et la question. */
private fun Exercise.without(firstName: String): String {
    val all = toString()
    val name = firstName.trim().ifEmpty { return all }
    val quoted = Regex("(?<!\\p{L})${Regex.escape(name)}(?!\\p{L})", RegexOption.IGNORE_CASE)
    if (!quoted.containsMatchIn(all)) return all
    val question = when (this) {
        is Exercise.PickCard -> question
        is Exercise.Arrange -> question
        is Exercise.WriteSign -> question
        else -> ""
    }
    return "${all.substringBefore('(')}(${question.replace(quoted, "…")})"
}

package com.ivanherboch.klemo.data

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.openLessons
import java.io.File
import java.time.ZoneId
import java.util.UUID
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
 * Rien ne s'écrit tant que les parents ne l'ont pas demandé ([enabled]). Un fichier par enfant dans [folder], sous un nom tiré au hasard, sur cet appareil seulement : ni la
 * sauvegarde d'Android ni la synchronisation ne l'emportent. Le prénom n'y est jamais, et chaque ligne s'efface au bout de [KEPT_DAYS] jours.
 * Rien de tout cela ne doit gêner un jeu : on écrit à part, et un disque plein ne se voit pas.
 *
 * Pour s'en passer : supprimer ce fichier, `HistoryState`, `rememberHistoryFile` et ce que le compilateur réclame ensuite, puis le dossier sur les appareils.
 */
class GameHistory(
    private val folder: File,
    private val scope: CoroutineScope,
    private val enabled: suspend () -> Boolean,
    private val content: suspend () -> UserBackup.Content,
) {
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
        scope.launch(oneByOne) { if (enabled()) runCatching { (fileOf(child) ?: newFileOf(child)).add("${line()}\n") } }
    }

    /**
     * Le fichier entier : les progrès, les réglages et le journal que l'appareil a déjà, sous la forme d'une sauvegarde sans prénom ; puis, enfant par enfant, ce qui a été proposé.
     */
    suspend fun export(appVersion: String, now: Long = System.currentTimeMillis()): String = withContext(oneByOne) {
        val all = content().present()
        dropOld(now)
        val nameless = all.copy(profiles = all.profiles.mapIndexed { i, child -> child.copy(name = "Enfant ${i + 1}") })
        val proposed = all.profiles.map { child -> JSONObject().put("profileId", child.id).put("lines", JSONArray(linesOf(child))) }
        UserBackup.encode(nameless, appVersion, now).put("format", FORMAT).put("zone", ZoneId.systemDefault().id).put("proposed", JSONArray(proposed)).toString()
    }

    /** Une ligne coupée, parce que l'appareil s'est éteint, ne fait pas perdre les autres. */
    private fun linesOf(child: ChildProfile): List<JSONObject> =
        fileOf(child)?.readLines().orEmpty().mapNotNull { runCatching { JSONObject(it) }.getOrNull() }

    /** Un enfant effacé ne laisse rien ici. */
    suspend fun forget(child: ChildProfile) {
        withContext(oneByOne) { fileOf(child)?.delete() }
    }

    /** Rien de trop vieux, et rien d'un enfant effacé d'un autre appareil. */
    suspend fun tidy(children: List<ChildProfile>, now: Long) = withContext(oneByOne) {
        if (!folder.exists()) return@withContext
        val mine = children.mapNotNull(::fileOf).toSet()
        for (file in folder.listFiles().orEmpty()) if (file != names && file !in mine) file.delete()
        dropOld(now)
    }

    /** Il y a quelque chose à télécharger ou à effacer. */
    suspend fun isEmpty(): Boolean = withContext(oneByOne) { files().isEmpty() }

    /** Efface tout, pour tous les enfants. */
    suspend fun clear() {
        withContext(oneByOne) { folder.deleteRecursively() }
    }

    /** Quel fichier est à quel enfant, par identifiant de profil. */
    private val names = File(folder, "noms.txt")

    private fun knownNames(): Map<Long, String> = ByChildFormat.read(if (names.exists()) names.readText() else null)

    private fun files(): List<File> = folder.listFiles().orEmpty().filter { it != names }

    /** Nul s'il n'y a rien de cet enfant. Avant la 0.52, le nom du fichier était la date de création de son profil : ce fichier-là prend un nouveau nom. */
    private fun fileOf(child: ChildProfile): File? {
        knownNames()[child.id]?.let { File(folder, "$it.txt") }?.takeIf { it.exists() }?.let { return it }
        val old = File(folder, "${child.createdAt}.txt").takeIf { it.exists() } ?: return null
        return newFileOf(child).also(old::renameTo)
    }

    /** Un nom tiré au hasard : il ne dit rien de l'enfant. */
    private fun newFileOf(child: ChildProfile): File {
        val name = UUID.randomUUID().toString()
        folder.mkdirs()
        names.writeText(ByChildFormat.write(knownNames().filterValues { File(folder, "$it.txt").exists() } + (child.id to name)))
        return File(folder, "$name.txt")
    }

    /** Les lignes se suivent dans l'ordre : tout ce qui précède la première assez récente s'en va. */
    private fun dropOld(now: Long) {
        val since = now - KEPT_DAYS * SpacedReview.DAY_MS
        fun String.isRecent() = runCatching { JSONObject(this) }.getOrNull()?.let { line -> MOMENTS.any { line.optLong(it) >= since } } == true
        for (file in files()) {
            if (file.useLines { it.firstOrNull()?.isRecent() } == true) continue
            val recent = file.readLines().dropWhile { !it.isRecent() }
            if (recent.isEmpty()) file.delete() else file.replaceWith(recent)
        }
    }

    private fun File.add(line: String) {
        folder.mkdirs()
        appendText(line)
        if (length() <= MOST_BYTES) return
        val lines = readLines()
        replaceWith(lines.drop(lines.size / 2))
    }

    private fun File.replaceWith(lines: List<String>) {
        val shorter = File(folder, "$name.new")
        shorter.writeText(lines.joinToString("\n", postfix = "\n"))
        shorter.renameTo(this)
    }

    companion object {
        const val FORMAT = "klemo-historique"

        const val KEPT_DAYS = 30

        /** Le moment d'une ligne, selon ce qu'elle raconte. */
        private val MOMENTS = listOf("opens", "leaves", "ends", "visited")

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

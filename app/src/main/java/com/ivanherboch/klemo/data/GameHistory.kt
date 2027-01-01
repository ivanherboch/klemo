package com.ivanherboch.klemo.data

import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.inWords
import com.ivanherboch.klemo.content.openLessons
import com.ivanherboch.klemo.content.told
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
 * Provisoire : toutes les parties jouées, pour le bilan que les parents envoient à qui ils veulent. L'analyser sert à rendre les jeux plus agréables et l'apprentissage meilleur
 * (`scripts/historique.py`).
 *
 * Le journal des jeux dit seulement ce qui a été joué, et s'il a fallu aider. Ici, une ligne par séance qui s'ouvre (son plan, et le besoin auquel répond chaque jeu), par exercice (sa
 * question, ses cartes, ce que l'enfant a fait, et s'il a attendu, touché trop tôt ou redemandé la consigne), par séance qui finit ou s'arrête en route, et par page visitée.
 * S'y ajoute ce que les parents disent d'un jeu en le revoyant ([games], [says]).
 *
 * Rien ne s'écrit tant que les parents ne l'ont pas demandé ([enabled]). Un fichier par enfant dans [folder], sous un nom tiré au hasard : la sauvegarde d'Android ne l'emporte pas,
 * et seuls les appareils que les parents ont reliés entre eux se le passent ([meet]). Le prénom n'y est jamais, et chaque ligne s'efface au bout de [KEPT_DAYS] jours.
 * À côté, un dossier du même nom garde l'image des derniers jeux ([picture]), et un autre celles qui viennent des autres appareils ([receives]). Le prénom peut s'y lire : elles ne
 * sont donc jamais dans [export].
 * Rien de tout cela ne doit gêner un jeu : on écrit à part, et un disque plein ne se voit pas.
 *
 * Pour s'en passer : supprimer ce fichier, `PastGame`, `feature/pastgames`, `KeepPictures`, ce qu'en dit `feature/devtools` et ce que le compilateur réclame ensuite, puis le
 * dossier sur les appareils.
 */
class GameHistory(
    private val folder: File,
    private val scope: CoroutineScope,
    private val enabled: suspend () -> Boolean,
    /** Les parents ont tout effacé : les autres appareils doivent l'apprendre. */
    private val onCleared: suspend () -> Unit = {},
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

    /** L'exercice de [session] quitte l'écran, fini ou non. [asked] : la consigne, telle que Léo l'a dite. [seen] : ce qui retrouve ses images, voir [picture]. */
    fun leaves(child: ChildProfile, session: ExerciseSessionState, seconds: Int, outcome: Outcome?, attention: Map<String, Any>, now: Long, asked: String = "", seen: Long = now) {
        val game = session.current ?: return
        note(child) {
            val whole = game.without(child.name)
            JSONObject(attention).put("leaves", now).put("id", game.id).put("skill", game.practises.id).put("seconds", seconds).put("outcome", outcome?.name)
                .put("settled", session.isSettled)
                .put("mistakes", session.attemptsOnCurrent)
                .put("wrong", JSONArray(session.triedWrongIds))
                .put("asked", asked.hiding(child.name))
                .put("seen", seen)
                .put("game", whole)
                // Les cartes d'un jeu sur le prénom de l'enfant le diraient.
                .apply { if (whole == game.toString()) putWords(game, session.triedWrongIds) }
        }
    }

    private fun JSONObject.putWords(game: Exercise, touched: Set<String>) {
        val words = game.inWords()
        put("touched", JSONArray(touched.mapNotNull(game::told))).put("stage", words.stage).put("cards", JSONArray(words.cards)).put("right", words.right).put("same", game.asks.toString().hashCode())
    }

    /** Une séance se termine ; ou l'enfant s'en va avant la fin, à l'exercice « at ». */
    fun ends(child: ChildProfile, session: ExerciseSessionState, now: Long) = note(child) {
        JSONObject().put("ends", now).put("finished", session.finished).put("at", session.index).put("of", session.queue.size)
    }

    /** L'enfant quitte une page de Klémo, ou Klémo tout court, après y avoir passé [seconds] secondes. */
    fun visited(child: ChildProfile, page: String, seconds: Long, now: Long) = note(child) {
        JSONObject().put("visited", now).put("page", page).put("seconds", seconds)
    }

    /** Les parents l'ont demandé : tout ce qui se joue se garde. */
    suspend fun isOn(): Boolean = enabled()

    /**
     * L'écran que l'enfant a devant lui, en petit : la question, ou la réponse une fois trouvée ou montrée ([after]). [seen] rattache l'image à son jeu.
     * Les séances ouvrent toujours le fichier avant : sans lui, il n'y a rien à illustrer.
     */
    fun picture(child: ChildProfile, seen: Long, after: Boolean, jpeg: ByteArray) {
        scope.launch(oneByOne) {
            if (enabled()) runCatching {
                val album = albumOf(fileOf(child) ?: return@launch)
                album.mkdirs()
                File(album, pictureName(seen, after)).writeBytes(jpeg)
                album.keepLatest()
            }
        }
    }

    /**
     * Les derniers jeux de [child], du plus récent au plus ancien ; et, plus loin encore, ceux que les parents ont signalés.
     * Un jeu dont on ne sait ni la question ni l'image n'apprend rien : il n'y est pas.
     */
    suspend fun games(child: ChildProfile): List<PastGame> = withContext(oneByOne) {
        val lines = linesOf(child)
        val albums = fileOf(child)?.let(::albumsOf).orEmpty()
        val said = lines.filter { it.has("says") }.associate { it.getLong("about") to reviewOf(it, child.name) }
        var plan = emptyMap<String, Difficulty?>()
        val seen = mutableMapOf<Int, List<PastGame>>()
        val games = lines.mapNotNull { line ->
            line.optJSONArray("plan")?.let { games -> plan = List(games.length(), games::getJSONArray).associate { game -> game.getString(0) to Difficulty.entries.firstOrNull { it.name == game.getString(3) } } }
            if (!line.has("leaves")) return@mapNotNull null
            val pictures = if (line.has("seen")) listOf(false, true).mapNotNull { after -> albums.map { File(it, pictureName(line.getLong("seen"), after)) }.firstOrNull { it.exists() } } else emptyList()
            val game = PastGame.of(line, child.name, plan[line.optString("id")], said[line.getLong("leaves")], pictures)
            if (game.asked.isEmpty() && pictures.isEmpty() && !game.isFlagged) return@mapNotNull null
            if (line.has("same")) game.counted(line.getInt("same"), seen) else game
        }
        games.asReversed().filterIndexed { rank, game -> rank < MOST_GAMES || game.isFlagged }
    }

    /** Le même, où l'on sait ce que cette question avait déjà donné. [before] : les jeux d'avant, d'après ce qu'ils demandaient. */
    private fun PastGame.counted(same: Int, before: MutableMap<Int, List<PastGame>>): PastGame {
        val all = before[same].orEmpty() + this
        before[same] = all
        return copy(times = all.count { SpacedReview.dayOf(it.at) == SpacedReview.dayOf(at) }, failures = all.count { it.isMissed })
    }

    /** Ce que les parents pensent de [game], à la place de ce qu'ils en disaient ; même s'ils ont éteint l'historique depuis. */
    fun says(child: ChildProfile, game: PastGame, now: Long) {
        scope.launch(oneByOne) { fileOf(child)?.let { file -> runCatching { file.add("${game.review.toLine(game, child.name, now)}\n") } } }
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
        val proposed = all.profiles.map { child -> JSONObject().put("profileId", child.id).put("lines", JSONArray(linesOf(child).onEach { it.hideAll(all.profiles) })) }
        UserBackup.encode(nameless, appVersion, now).put("format", FORMAT).put("zone", ZoneId.systemDefault().id).put("proposed", JSONArray(proposed)).toString()
    }

    /** Une remarque peut parler d'un frère ou d'une sœur. */
    private fun JSONObject.hideAll(children: List<ChildProfile>) {
        if (has("says")) put("comment", children.fold(optString("comment")) { text, child -> text.hiding(child.name) })
    }

    /** Une ligne coupée, parce que l'appareil s'est éteint, ne fait pas perdre les autres. */
    private fun linesOf(child: ChildProfile): List<JSONObject> =
        fileOf(child)?.readLines().orEmpty().mapNotNull { runCatching { JSONObject(it) }.getOrNull() }

    /**
     * Les lignes de [child], une fois ajoutées celles que d'autres appareils ont gardées de lui ([others]) : chacune une fois, dans l'ordre du temps. Rien de trop vieux, ni d'avant
     * [cleared], quand les parents ont tout effacé quelque part.
     */
    suspend fun meet(child: ChildProfile, others: List<String>, cleared: Long, now: Long): List<String> = withContext(oneByOne) {
        runCatching {
            val file = fileOf(child)
            val mine = file?.readLines().orEmpty()
            if (mine.isEmpty() && others.isEmpty()) return@withContext emptyList()
            val since = maxOf(cleared + 1, now - KEPT_DAYS * SpacedReview.DAY_MS)
            val all = (mine + others).distinct().mapNotNull { line -> momentOf(line)?.takeIf { it >= since }?.let { it to line } }.sortedBy { it.first }.map { it.second }
            var room = MOST_BYTES
            val kept = all.takeLastWhile { line -> (room - line.toByteArray().size - 1).also { room = it } >= 0 }
            if (kept != mine) {
                if (kept.isEmpty()) file?.deleteWithAlbums() else (file ?: newFileOf(child)).apply { replaceWith(kept); albumsOf(this).forEach { it.keepLatest(since) } }
            }
            kept
        }.getOrDefault(emptyList())
    }

    /** Les images prises sur cet appareil depuis [after], jeu par jeu, du plus ancien au plus récent : le moment de chacun, et ses fichiers. */
    suspend fun picturesSince(child: ChildProfile, after: Long): List<Pair<Long, List<File>>> = withContext(oneByOne) {
        val album = fileOf(child)?.let(::albumOf)
        album?.listFiles().orEmpty().filter { PICTURE_NAME.matches(it.name) }.groupBy { seenOf(it) }.toList().filter { it.first > after }.sortedBy { it.first }
    }

    /** Une image prise sur un autre appareil. [name] vient d'ailleurs : rien d'autre qu'un nom d'image ne s'écrit. */
    suspend fun receives(child: ChildProfile, name: String, jpeg: ByteArray) = withContext(oneByOne) {
        if (enabled() && PICTURE_NAME.matches(name)) runCatching {
            val album = receivedOf(fileOf(child) ?: return@withContext)
            album.mkdirs()
            File(album, name).writeBytes(jpeg)
            album.keepLatest()
        }
    }

    /** Un enfant effacé ne laisse rien ici. */
    suspend fun forget(child: ChildProfile) {
        withContext(oneByOne) { fileOf(child)?.deleteWithAlbums() }
    }

    /** Rien de trop vieux, et rien d'un enfant effacé d'un autre appareil. */
    suspend fun tidy(children: List<ChildProfile>, now: Long) = withContext(oneByOne) {
        if (!folder.exists()) return@withContext
        val mine = children.mapNotNull(::fileOf).flatMap { albumsOf(it) + it }.toSet()
        for (file in folder.listFiles().orEmpty()) if (file != names && file !in mine) file.deleteRecursively()
        dropOld(now)
    }

    /** Il y a quelque chose à effacer. */
    suspend fun isEmpty(): Boolean = withContext(oneByOne) { files().isEmpty() }

    /** Efface tout, pour tous les enfants. */
    suspend fun clear() {
        withContext(oneByOne) { folder.deleteRecursively() }
        onCleared()
    }

    /** Quel fichier est à quel enfant, par identifiant de profil. */
    private val names = File(folder, "noms.txt")

    private fun knownNames(): Map<Long, String> = ByChildFormat.read(if (names.exists()) names.readText() else null)

    private fun files(): List<File> = folder.listFiles().orEmpty().filter { it.isFile && it != names }

    /** Les images des derniers jeux de cet enfant, à côté de son fichier. */
    private fun albumOf(file: File) = File(folder, file.nameWithoutExtension)

    /** Celles qui viennent des autres appareils : à part, pour ne pas les leur renvoyer. */
    private fun receivedOf(file: File) = File(folder, "${file.nameWithoutExtension}-recues")

    private fun albumsOf(file: File) = listOf(albumOf(file), receivedOf(file))

    private fun pictureName(seen: Long, after: Boolean) = "$seen-${if (after) "reponse" else "question"}.jpg"

    private fun seenOf(picture: File): Long = picture.name.substringBefore('-').toLongOrNull() ?: 0L

    private fun File.deleteWithAlbums() {
        albumsOf(this).forEach(File::deleteRecursively)
        delete()
    }

    /** Dans un album : les images des derniers jeux, et aucune d'avant [since]. */
    private fun File.keepLatest(since: Long = 0L) {
        val bySeen = listFiles().orEmpty().groupBy(::seenOf)
        val kept = bySeen.keys.filter { it >= since }.sortedDescending().take(MOST_GAMES).toSet()
        for ((seen, files) in bySeen) if (seen !in kept) files.forEach(File::delete)
    }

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
        fun String.isRecent() = (momentOf(this) ?: Long.MIN_VALUE) >= since
        for (file in files()) {
            for (album in albumsOf(file)) album.keepLatest(since)
            if (file.useLines { it.firstOrNull()?.isRecent() } == true) continue
            val recent = file.readLines().dropWhile { !it.isRecent() }
            if (recent.isEmpty()) file.deleteWithAlbums() else file.replaceWith(recent)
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
        private val MOMENTS = listOf("opens", "leaves", "ends", "visited", "says")

        /** Nul pour une ligne coupée. */
        private fun momentOf(line: String): Long? = runCatching { JSONObject(line) }.getOrNull()?.let { read -> MOMENTS.firstOrNull(read::has)?.let(read::optLong) }

        /** Voir [pictureName]. */
        private val PICTURE_NAME = Regex("\\d{1,19}-(question|reponse)\\.jpg")

        /** Les jeux qu'on revoit, avec leurs images : une bonne journée de jeu, au rythme du premier historique réel. */
        const val MOST_GAMES = 120

        /** Par enfant : plus d'un mois de jeu. Au-delà, la moitié la plus ancienne s'en va. */
        const val MOST_BYTES = 3L * 1024 * 1024
    }
}

package com.ivanherboch.klemo.data.sync

import com.ivanherboch.klemo.data.BackupFormatException
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.data.readUpTo
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Ce fichier vient d'une version de Klémo que celle-ci ne sait pas lire. */
class TooRecentException : Exception()

/**
 * Le fichier que chaque appareil dépose dans le dossier commun, et que lui seul écrit : une sauvegarde ordinaire, avec en plus la date de chaque choix.
 * Compressé, il pèse quelques centaines de kilo-octets au plus. Le même contenu donne toujours les mêmes octets : rien n'est renvoyé pour rien.
 * [history] : les lignes de l'historique des jeux de chaque enfant, si les parents l'ont activé ; voir `GameHistory`.
 */
class SyncFile(val device: String, val appVersion: String, val shared: Shared, val history: Map<Long, List<String>> = emptyMap()) {
    fun write(): ByteArray {
        val rows = UserBackup.encode(shared.rows(), appVersion, now = 0L)
        val file = JSONObject().put("format", FORMAT).put("version", VERSION).put("device", device).put("appVersion", appVersion)
            .put("choices", shared.choicesJson()).put("since", shared.since).put("backup", rows)
        if (history.isNotEmpty()) file.put("history", JSONObject().apply { for ((key, lines) in history.toSortedMap()) put("$key", JSONArray(lines)) })
        val bytes = ByteArrayOutputStream()
        GZIPOutputStream(bytes).use { it.write(file.toString().toByteArray()) }
        return bytes.toByteArray()
    }

    companion object {
        const val PREFIX = "klemo-"
        const val FORMAT = "klemo-sync"

        /** Reste à 1, sinon les versions précédentes ne liraient plus ce fichier : ce qui est nouveau s'ajoute à côté, elles l'ignorent ou le transmettent (`AnciennesVersionsTest`). */
        const val VERSION = 1
        private const val MOST_BYTES = 50 * 1024 * 1024

        /** @throws TooRecentException si une version plus récente l'a écrit autrement ; [BackupFormatException] s'il est abîmé. */
        fun read(bytes: ByteArray, nowMs: Long): SyncFile = try {
            val file = JSONObject(unzipped(bytes))
            if (file.optString("format") != FORMAT) throw BackupFormatException("Ce fichier n'est pas de Klémo.")
            if (file.getInt("version") > VERSION || file.getJSONObject("backup").getInt("version") > UserBackup.VERSION) throw TooRecentException()
            val choices = readChoices(file.getJSONObject("choices"), latest = nowMs)
            // Les choix sont ceux du fichier, tels quels : le profil de la sauvegarde peut les avoir ramenés à ce que cette version connaît.
            val rows = UserBackup.decode(file.getJSONObject("backup")).byChild().mapValues { (key, rows) -> rows.copy(choices = choices.children[key]?.choices.orEmpty()) }
            // Absent d'avant la 0.73, ou si les parents ne le gardent pas.
            val history = file.optJSONObject("history")?.toMap { key -> getJSONArray(key).let { lines -> List(lines.length(), lines::getString) } }.orEmpty().mapKeys { it.key.toLong() }
            SyncFile(file.getString("device"), file.getString("appVersion"), choices.copy(children = rows, since = file.getLong("since")), history)
        } catch (_: JSONException) {
            throw BackupFormatException("Fichier illisible ou incomplet.")
        } catch (_: IOException) {
            throw BackupFormatException("Fichier illisible ou incomplet.")
        }

        private fun unzipped(bytes: ByteArray): String = GZIPInputStream(ByteArrayInputStream(bytes)).use { String(it.readUpTo(MOST_BYTES)) }
    }
}

/** Les lignes telles qu'une sauvegarde les écrit, où le numéro de l'enfant est sa clé. Toujours dans le même ordre. */
private fun Shared.rows(): UserBackup.Content {
    val all = children.entries.sortedBy { it.key }
    fun <T> of(rows: (Long, SharedChild) -> List<T>) = all.flatMap { (key, child) -> rows(key, child) }
    return UserBackup.Content(
        profiles = all.map { (key, child) -> child.profile(id = key, key) },
        graphemes = of { key, child -> child.sounds.values.sortedBy { it.graphemeId }.map { it.copy(profileId = key) } },
        words = of { key, child -> child.words.values.sortedBy { it.wordId }.map { it.copy(profileId = key) } },
        skills = of { key, child -> child.skills.values.sortedWith(compareBy({ it.schoolLevel }, { it.skillId })).map { it.copy(profileId = key) } },
        games = of { key, child -> child.games.values.sortedWith(compareBy({ it.playedAt }, { it.skillId })).map { it.copy(profileId = key) } },
        settings = emptyMap(),
    )
}

/** Les choix datés et les profils disparus, sans les progrès. */
internal fun Shared.choicesJson(): JSONObject {
    fun of(choices: Map<String, Choice>) = JSONObject().apply { for ((key, choice) in choices.toSortedMap()) put(key, JSONArray(listOf(choice.value, choice.at))) }
    return JSONObject()
        .put("children", JSONObject().apply { for ((key, child) in children.toSortedMap()) put("$key", of(child.choices)) })
        .put("settings", of(settings))
        .put("gone", JSONObject().apply { for ((key, home) in gone.toSortedMap()) put("$key", home) })
}

/** [latest] : un appareil dont l'horloge avance ne l'emporte pas sur tous les choix à venir. */
internal fun readChoices(json: JSONObject, latest: Long = Long.MAX_VALUE): Shared {
    fun read(choices: JSONObject) = choices.toMap { key -> getJSONArray(key).let { Choice(it.getString(0), it.getLong(1).coerceAtMost(latest)) } }
    return Shared(
        children = json.getJSONObject("children").toMap { SharedChild(choices = read(getJSONObject(it))) }.mapKeys { it.key.toLong() },
        settings = read(json.getJSONObject("settings")),
        gone = json.getJSONObject("gone").toMap { getLong(it) }.mapKeys { it.key.toLong() },
    )
}

internal inline fun <T> JSONObject.toMap(read: JSONObject.(String) -> T): Map<String, T> = keys().asSequence().associateWith { read(it) }

package com.ivanherboch.klemo

import java.util.zip.GZIPInputStream
import org.json.JSONArray
import org.json.JSONObject

/**
 * Ce que la 0.47, la première à synchroniser, comprend du fichier d'un autre appareil. **Ne jamais modifier ce fichier pour faire passer un test** : cette version est
 * installée dans des familles, elle ne changera plus. Si un fichier ne passe pas ici, il l'aurait bloquée.
 *
 * Il ne se sert d'aucune classe de l'application : elles, elles changent. Ce que la 0.47 ne connaît pas, elle l'ignore ou le transmet ; ici non plus, cela ne gêne pas.
 */
internal object Klemo047 {
    /** [choices] : par enfant, `nom → (valeur, date)`. [rows] : par sorte de ligne, ses colonnes dans l'ordre où elles sont lues ci-dessous. */
    data class Read(
        val device: String,
        val appVersion: String,
        val since: Long,
        val choices: Map<Long, Map<String, Pair<String, Long>>>,
        val settings: Map<String, Pair<String, Long>>,
        val gone: Map<Long, Long>,
        val rows: Map<String, List<List<Any>>>,
    )

    /** @throws AssertionError si la 0.47 n'aurait pas su lire ce fichier. */
    fun read(bytes: ByteArray): Read = try {
        val file = JSONObject(String(GZIPInputStream(bytes.inputStream()).readBytes()))
        val backup = file.getJSONObject("backup")
        check(file.optString("format") == "klemo-sync" && backup.optString("format") == "klemo-backup") { "ce fichier n'est plus de Klémo" }
        check(file.getInt("version") <= 1 && backup.getInt("version") == 1) { "la 0.47 demanderait une mise à jour" }
        val choices = file.getJSONObject("choices")
        Read(
            device = file.getString("device"),
            appVersion = file.getString("appVersion"),
            since = file.getLong("since"),
            choices = choices.getJSONObject("children").let { all -> all.keyed { choicesOf(all.getJSONObject(it)) } }.mapKeys { it.key.toLong() },
            settings = choicesOf(choices.getJSONObject("settings")),
            gone = choices.getJSONObject("gone").let { all -> all.keyed(all::getLong) }.mapKeys { it.key.toLong() },
            rows = mapOf(
                "profiles" to backup.rows("profiles") {
                    listOf(getLong("id"), getString("name"), getString("avatarId"), getLong("createdAt"), getInt("unlockedUpToStep"), optBoolean("leftHanded", false))
                },
                "graphemes" to backup.rows("graphemes") {
                    listOf(
                        getLong("profileId"), getString("graphemeId"), getInt("successDays"), getLong("lastSuccessDay"), getLong("masteredAt"), getInt("srsStage"),
                        getLong("nextReviewAt"), getLong("lastReviewedAt"),
                    )
                },
                "words" to backup.rows("words") { listOf(getLong("profileId"), getString("wordId"), getInt("readCount"), getLong("lastReadAt")) },
                "skills" to if (!backup.has("skills")) emptyList() else backup.rows("skills") {
                    listOf(
                        getLong("profileId"), getString("schoolLevel"), getString("skillId"), getInt("difficulty"), getInt("streak"), getInt("stumbles"), getLong("lastPlayedAt"),
                        optString("recent"), optInt("successDays"), optLong("lastSuccessDay"), optLong("acquiredAt"), optInt("reviewStage"),
                    )
                },
                "games" to backup.optJSONArray("games").each { all, i ->
                    val game = all.getJSONArray(i)
                    listOf(
                        game.getLong(0), game.getString(1), game.getString(2), game.getLong(3), game.getInt(4), game.getString(5), game.getString(6), game.getString(7),
                    )
                },
                "settings" to backup.getJSONObject("settings").let { all -> all.keyed { listOf(it, all.getJSONObject(it).setting()) } }.values.toList(),
            ),
        )
    } catch (e: Exception) {
        throw AssertionError("La 0.47 ne lirait pas ce fichier : ${e.message}. Ce qui est nouveau s'ajoute à côté de ce qu'elle connaît (docs/synchronisation.md).", e)
    }

    private fun choicesOf(all: JSONObject) = all.keyed { key -> all.getJSONArray(key).let { it.getString(0) to it.getLong(1) } }

    private fun JSONObject.setting(): Any = when (val type = getString("t")) {
        "b" -> getBoolean("v")
        "i" -> getInt("v")
        "l" -> getLong("v")
        "f" -> getDouble("v").toFloat()
        "d" -> getDouble("v")
        "s" -> getString("v")
        else -> error("réglage d'un type inconnu ($type)")
    }

    private fun <T> JSONObject.keyed(value: (String) -> T): Map<String, T> = keys().asSequence().associateWith(value)
    private fun JSONObject.rows(key: String, row: JSONObject.() -> List<Any>) = getJSONArray(key).each { all, i -> all.getJSONObject(i).row() }
    private fun <T> JSONArray?.each(item: (JSONArray, Int) -> T): List<T> = if (this == null) emptyList() else List(length()) { item(this, it) }
}

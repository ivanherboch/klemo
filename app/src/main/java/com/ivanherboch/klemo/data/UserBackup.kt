package com.ivanherboch.klemo.data

import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.data.sync.Choice
import com.ivanherboch.klemo.data.sync.Choices
import com.ivanherboch.klemo.data.sync.Household
import com.ivanherboch.klemo.data.sync.SameChild
import com.ivanherboch.klemo.data.sync.Shared
import com.ivanherboch.klemo.data.sync.reunited
import com.ivanherboch.klemo.data.sync.reviving
import com.ivanherboch.klemo.data.sync.sharedOf
import java.io.ByteArrayOutputStream
import java.io.InputStream
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Fichier de sauvegarde illisible ou d'un autre format : rien n'a été modifié. */
class BackupFormatException(message: String) : Exception(message)

/** Tout le contenu, sauf s'il dépasse [most] octets : ce n'est alors pas un fichier de Klémo, et il ne doit pas remplir la mémoire. */
internal fun InputStream.readUpTo(most: Int): ByteArray {
    val read = ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    while (true) {
        val count = read(buffer)
        if (count < 0) return read.toByteArray()
        read.write(buffer, 0, count)
        if (read.size() > most) throw BackupFormatException("Ce fichier n'est pas une sauvegarde Klémo.")
    }
}

/**
 * Sauvegarde hors-ligne complète en JSON (sans dépendance supplémentaire : `org.json`).
 * Contient les profils enfants, la progression des graphèmes, des mots et des savoir-faire, le journal des jeux, et les réglages typés.
 * L'import vérifie d'abord tout le fichier, puis l'additionne à ce que l'appareil sait déjà : rien ne s'efface, et importer deux fois ne compte pas double.
 */
class UserBackup(private val household: Household) {

    data class Content(
        val profiles: List<ChildProfile>,
        val graphemes: List<GraphemeProgress>,
        val words: List<WordProgress>,
        val skills: List<SkillProgress>,
        val games: List<PlayedGame>,
        val settings: Map<String, Any>,
    ) {
        /** Sans les enfants supprimés : le fichier est ce que les parents ont sous les yeux. Sans non plus ce que seuls leurs appareils se partagent. */
        fun present(): Content {
            val gone = profiles.filter { it.isDeleted }.map { it.id }.toSet()
            return copy(
                profiles = profiles.filterNot { it.id in gone },
                graphemes = graphemes.filterNot { it.profileId in gone },
                words = words.filterNot { it.profileId in gone },
                skills = skills.filterNot { it.profileId in gone },
                games = games.filterNot { it.profileId in gone },
                settings = settings - SettingName.ONLY_SHARED,
            )
        }

        fun summary(): String {
            fun s(n: Int) = if (n > 1) "s" else ""
            return "${profiles.size} profil${s(profiles.size)}, ${graphemes.size} son${s(graphemes.size)}, ${words.size} mot${s(words.size)}"
        }
    }

    suspend fun exportJson(appVersion: String, now: Long = System.currentTimeMillis()): String = encode(household.content().present(), appVersion, now).toString()

    /**
     * [same] : l'adulte dit si un enfant de l'appareil est l'un de ceux du fichier. Ses propres réglages restent ; ceux du fichier ne servent qu'à ce qu'il apporte.
     */
    suspend fun importJson(text: String, now: Long = System.currentTimeMillis(), same: suspend (SameChild) -> Long? = { null }): Content {
        val content = decode(text)
        val mine = household.shared(now)
        val theirs = sharedOf(content, playTimes = emptyMap(), Shared(), Choices(), now, firstAt = Choice.LONG_AGO).reviving(mine, now)
        household.add(listOf(theirs), now, gone = theirs.reunited(mine, same))
        return content
    }

    companion object {
        const val FORMAT = "klemo-backup"
        const val VERSION = 1

        fun encode(c: Content, appVersion: String, now: Long): JSONObject {
            val o = JSONObject()
            o.put("format", FORMAT).put("version", VERSION).put("appVersion", appVersion).put("exportedAt", now)
            o.put(
                "profiles",
                JSONArray(
                    c.profiles.map {
                        JSONObject()
                            .put("id", it.id)
                            .put("name", it.name)
                            .put("avatarId", it.avatarId)
                            .put("createdAt", it.createdAt)
                            // Une version d'avant la 0.57 compte six étapes.
                            .put("unlockedUpToStep", Progression.toSix(it.unlockedUpToStep))
                            .put("readingStep", it.unlockedUpToStep)
                            .put("leftHanded", it.leftHanded)
                    },
                ),
            )
            o.put(
                "graphemes",
                JSONArray(
                    c.graphemes.map {
                        JSONObject()
                            .put("profileId", it.profileId)
                            .put("graphemeId", it.graphemeId)
                            .put("successDays", it.successDays)
                            .put("lastSuccessDay", it.lastSuccessDay)
                            .put("masteredAt", it.masteredAt)
                            .put("srsStage", it.srsStage)
                            .put("nextReviewAt", it.nextReviewAt)
                            .put("lastReviewedAt", it.lastReviewedAt)
                    },
                ),
            )
            o.put(
                "words",
                JSONArray(
                    c.words.map {
                        JSONObject()
                            .put("profileId", it.profileId)
                            .put("wordId", it.wordId)
                            .put("readCount", it.readCount)
                            .put("lastReadAt", it.lastReadAt)
                    },
                ),
            )
            o.put(
                "skills",
                JSONArray(
                    c.skills.map {
                        JSONObject()
                            .put("profileId", it.profileId)
                            .put("schoolLevel", it.schoolLevel)
                            .put("skillId", it.skillId)
                            .put("difficulty", it.difficulty)
                            .put("streak", it.streak)
                            .put("stumbles", it.stumbles)
                            .put("lastPlayedAt", it.lastPlayedAt)
                            .put("recent", it.recent)
                            .put("successDays", it.successDays)
                            .put("lastSuccessDay", it.lastSuccessDay)
                            .put("acquiredAt", it.acquiredAt)
                            .put("reviewStage", it.reviewStage)
                    },
                ),
            )
            // Un an de jeux : une liste par jeu, sans répéter le nom des colonnes.
            o.put("games", JSONArray(c.games.map { JSONArray(listOf(it.profileId, it.schoolLevel, it.skillId, it.playedAt, it.seconds, it.outcome, it.item, it.mistaken)) }))
            val st = JSONObject()
            for ((k, v) in c.settings) {
                val (t, value: Any) = when (v) {
                    is Boolean -> "b" to v
                    is Int -> "i" to v
                    is Long -> "l" to v
                    is Float -> "f" to v.toDouble()
                    is Double -> "d" to v
                    is String -> "s" to v
                    else -> continue
                }
                st.put(k, JSONObject().put("t", t).put("v", value))
            }
            o.put("settings", st)
            return o
        }

        fun decode(text: String): Content = try {
            decode(JSONObject(text))
        } catch (_: JSONException) {
            throw BackupFormatException("Fichier de sauvegarde illisible ou incomplet : rien n'a été modifié.")
        }

        /** @throws JSONException s'il manque quelque chose. */
        internal fun decode(o: JSONObject): Content {
            if (o.optString("format") != FORMAT) {
                throw BackupFormatException("Ce fichier n'est pas une sauvegarde Klémo.")
            }
            val version = o.getInt("version")
            if (version < 1 || version > VERSION) {
                throw BackupFormatException("Cette sauvegarde vient d'une version plus récente de Klémo : mettez l'application à jour.")
            }
            return Content(
                profiles = objects(o, "profiles").map {
                    ChildProfile(
                        id = it.getLong("id"),
                        name = it.getString("name"),
                        avatarId = it.getString("avatarId"),
                        createdAt = it.getLong("createdAt"),
                        unlockedUpToStep = if (it.has("readingStep")) Progression.safeStep(it.getInt("readingStep")) else Progression.ofSix(it.getInt("unlockedUpToStep")),
                        // Absent des sauvegardes d'avant la 0.31.0.
                        leftHanded = it.optBoolean("leftHanded", false),
                    )
                },
                graphemes = objects(o, "graphemes").map {
                    GraphemeProgress(
                        profileId = it.getLong("profileId"),
                        graphemeId = it.getString("graphemeId"),
                        successDays = it.getInt("successDays"),
                        lastSuccessDay = it.getLong("lastSuccessDay"),
                        masteredAt = it.getLong("masteredAt"),
                        srsStage = it.getInt("srsStage"),
                        nextReviewAt = it.getLong("nextReviewAt"),
                        lastReviewedAt = it.getLong("lastReviewedAt"),
                    )
                },
                words = objects(o, "words").map {
                    WordProgress(
                        profileId = it.getLong("profileId"),
                        wordId = it.getString("wordId"),
                        readCount = it.getInt("readCount"),
                        lastReadAt = it.getLong("lastReadAt"),
                    )
                },
                // Absents d'une sauvegarde d'avant la 0.17.0 : chaque jeu repart alors de la difficulté de la classe.
                skills = if (!o.has("skills")) emptyList() else objects(o, "skills").map {
                    SkillProgress(
                        profileId = it.getLong("profileId"),
                        schoolLevel = it.getString("schoolLevel"),
                        skillId = it.getString("skillId"),
                        difficulty = it.getInt("difficulty"),
                        streak = it.getInt("streak"),
                        stumbles = it.getInt("stumbles"),
                        lastPlayedAt = it.getLong("lastPlayedAt"),
                        // Absent d'avant la 0.25.0.
                        recent = it.optString("recent"),
                        // Absents d'avant la 0.27.0.
                        successDays = it.optInt("successDays"),
                        lastSuccessDay = it.optLong("lastSuccessDay"),
                        acquiredAt = it.optLong("acquiredAt"),
                        reviewStage = it.optInt("reviewStage"),
                    )
                },
                games = o.optJSONArray("games").let { all -> List(all?.length() ?: 0) { all!!.getJSONArray(it) } }.map {
                    PlayedGame(
                        profileId = it.getLong(0),
                        schoolLevel = it.getString(1),
                        skillId = it.getString(2),
                        playedAt = it.getLong(3),
                        seconds = it.getInt(4),
                        outcome = it.getString(5),
                        item = it.getString(6),
                        mistaken = it.getString(7),
                    )
                },
                settings = o.getJSONObject("settings").let { st ->
                    st.keys().asSequence().associateWith { k ->
                        val e = st.getJSONObject(k)
                        when (val t = e.getString("t")) {
                            "b" -> e.getBoolean("v")
                            "i" -> e.getInt("v")
                            "l" -> e.getLong("v")
                            "f" -> e.getDouble("v").toFloat()
                            "d" -> e.getDouble("v")
                            "s" -> e.getString("v")
                            else -> throw BackupFormatException("Réglage « $k » d'un type inconnu ($t).")
                        }
                    }
                },
            )
        }

        private fun objects(o: JSONObject, key: String): List<JSONObject> {
            val a = o.getJSONArray(key)
            return (0 until a.length()).map { a.getJSONObject(it) }
        }
    }
}

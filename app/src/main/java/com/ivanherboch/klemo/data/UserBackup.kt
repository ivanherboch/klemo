package com.ivanherboch.klemo.data

import androidx.room.withTransaction
import com.ivanherboch.klemo.content.Progression
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Fichier de sauvegarde illisible ou d'un autre format : rien n'a été modifié. */
class BackupFormatException(message: String) : Exception(message)

/**
 * Sauvegarde hors-ligne complète en JSON (sans dépendance supplémentaire : `org.json`).
 * Contient les profils enfants, la progression des graphèmes, des mots et des savoir-faire, le journal des jeux, et les réglages typés.
 * L'import vérifie d'abord tout le fichier ; s'il est valide, il remplace tout ou rien : des réglages refusés annulent aussi les profils.
 */
class UserBackup(private val db: KlemoDatabase, private val prefs: SettingsBackup) {

    class Content(
        val profiles: List<ChildProfile>,
        val graphemes: List<GraphemeProgress>,
        val words: List<WordProgress>,
        val skills: List<SkillProgress>,
        val games: List<PlayedGame>,
        val settings: Map<String, Any>,
    ) {
        fun summary(): String {
            fun s(n: Int) = if (n > 1) "s" else ""
            return "${profiles.size} profil${s(profiles.size)}, ${graphemes.size} son${s(graphemes.size)}, ${words.size} mot${s(words.size)}"
        }
    }

    suspend fun exportJson(appVersion: String, now: Long = System.currentTimeMillis()): String {
        val content = Content(
            profiles = db.profiles().all(),
            graphemes = db.progress().allGraphemes(),
            words = db.progress().allWords(),
            skills = db.progress().allSkills(),
            games = db.progress().allGames(),
            settings = prefs.snapshot(),
        )
        return encode(content, appVersion, now)
    }

    suspend fun importJson(text: String): Content {
        val c = decode(text)
        db.withTransaction {
            val pd = db.progress()
            val prof = db.profiles()
            pd.clearGames()
            pd.clearSkills()
            pd.clearWords()
            pd.clearGraphemes()
            prof.clear()
            prof.insertAll(c.profiles)
            pd.insertGraphemes(c.graphemes)
            pd.insertWords(c.words)
            pd.insertSkills(c.skills)
            pd.insertGames(c.games)
            prefs.restore(c.settings)
        }
        return c
    }

    companion object {
        const val FORMAT = "klemo-backup"
        const val VERSION = 1

        fun encode(c: Content, appVersion: String, now: Long): String {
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
                            .put("unlockedUpToStep", it.unlockedUpToStep)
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
            return o.toString()
        }

        fun decode(text: String): Content = try {
            val o = JSONObject(text)
            if (o.optString("format") != FORMAT) {
                throw BackupFormatException("Ce fichier n'est pas une sauvegarde Klémo.")
            }
            val version = o.getInt("version")
            if (version < 1 || version > VERSION) {
                throw BackupFormatException("Cette sauvegarde vient d'une version plus récente de Klémo : mettez l'application à jour.")
            }
            Content(
                profiles = objects(o, "profiles").map {
                    ChildProfile(
                        id = it.getLong("id"),
                        name = it.getString("name"),
                        avatarId = it.getString("avatarId"),
                        createdAt = it.getLong("createdAt"),
                        unlockedUpToStep = Progression.safeStep(it.getInt("unlockedUpToStep")),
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
        } catch (e: BackupFormatException) {
            throw e
        } catch (_: JSONException) {
            throw BackupFormatException("Fichier de sauvegarde illisible ou incomplet : rien n'a été modifié.")
        }

        private fun objects(o: JSONObject, key: String): List<JSONObject> {
            val a = o.getJSONArray(key)
            return (0 until a.length()).map { a.getJSONObject(it) }
        }
    }
}

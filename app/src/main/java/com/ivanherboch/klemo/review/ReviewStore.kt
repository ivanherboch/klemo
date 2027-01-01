package com.ivanherboch.klemo.review

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ivanherboch.klemo.data.sturdyStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.json.JSONObject

/** Son nom date du premier banc, celui des sons. */
private val Context.reviewStore: DataStore<Preferences> by sturdyStore("klemo_voice_lab")

/** Les avis donnés à un banc, gardés sur l'appareil. */
interface ReviewStore {
    val reviews: StateFlow<Map<String, ItemReview>>

    /** Les mêmes, sans rien dire tant qu'ils ne sont pas lus. */
    val saved: Flow<Map<String, ItemReview>> get() = reviews

    /** [change] part toujours des derniers avis enregistrés : deux appuis rapides comptent tous les deux. Un avis vide n'est pas gardé. */
    suspend fun update(change: (Map<String, ItemReview>) -> Map<String, ItemReview>)
}

/** [shelf] : sous quel nom ranger les avis de ce banc. Il ne change jamais. */
class DataStoreReviewStore(private val context: Context, scope: CoroutineScope, shelf: String) : ReviewStore {
    private val reviewsKey = stringPreferencesKey(shelf)

    override val saved: Flow<Map<String, ItemReview>> = context.reviewStore.data.map { prefs -> decodeReviews(prefs[reviewsKey].orEmpty()) }

    override val reviews: StateFlow<Map<String, ItemReview>> = saved.stateIn(scope, SharingStarted.Eagerly, emptyMap())

    override suspend fun update(change: (Map<String, ItemReview>) -> Map<String, ItemReview>) {
        context.reviewStore.edit { prefs ->
            prefs[reviewsKey] = encodeReviews(change(decodeReviews(prefs[reviewsKey].orEmpty())).filterValues { !it.isEmpty })
        }
    }

    companion object {
        internal fun encodeReviews(map: Map<String, ItemReview>): String {
            val root = JSONObject()
            for ((id, r) in map) root.put(id, encode(r))
            return root.toString()
        }

        internal fun encode(r: ItemReview): JSONObject {
            val o = JSONObject()
            o.put("verdict", r.verdict.name)
            if (r.comment.isNotEmpty()) o.put("comment", r.comment)
            if (r.flaws.isNotEmpty()) o.put("flaws", r.flaws.joinToString(" ") { it.name })
            if (r.print != null) o.put("sound", r.print)
            return o
        }

        internal fun decode(o: JSONObject): ItemReview {
            val verdict = runCatching { Verdict.valueOf(o.optString("verdict")) }.getOrDefault(Verdict.UNRATED)
            val flaws = o.optString("flaws").split(' ').mapNotNull { name -> Flaw.entries.firstOrNull { it.name == name } }.toSet()
            return ItemReview(verdict, o.optString("comment", ""), flaws, if (o.has("sound")) o.getInt("sound") else null)
        }

        internal fun decodeReviews(json: String): Map<String, ItemReview> {
            if (json.isBlank()) return emptyMap()
            return runCatching {
                val root = JSONObject(json)
                val out = LinkedHashMap<String, ItemReview>()
                val keys = root.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    out[id] = decode(root.getJSONObject(id))
                }
                out
            }.getOrDefault(emptyMap())
        }
    }
}

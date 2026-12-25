package com.ivanherboch.klemo.voice

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ivanherboch.klemo.data.sturdyStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.json.JSONObject

private val Context.voiceLabStore: DataStore<Preferences> by sturdyStore("klemo_voice_lab")

/** Stockage local des avis et réglages du banc d'écoute voix (testable avec un faux). */
interface VoiceReviewStore {
    val reviews: StateFlow<Map<String, ItemReview>>
    val speechRate: StateFlow<Float>

    /** [change] part toujours du dernier avis enregistré : deux appuis rapides comptent tous les deux. */
    suspend fun updateReview(id: String, change: (ItemReview) -> ItemReview)
    suspend fun setSpeechRate(rate: Float)
    suspend fun clearAll()
}

/** Implémentation DataStore Preferences des avis du prototype voix. */
class DataStoreVoiceReviewStore(
    private val context: Context,
    scope: CoroutineScope,
) : VoiceReviewStore {
    /** Les avis donnés sur une autre voix, rangés sous son nom, ne disent rien de celle-ci. */
    private val reviewsKey = stringPreferencesKey("reviews_${Recordings.VOICE_NAME.lowercase()}")
    private val speechRateKey = floatPreferencesKey("speech_rate")

    override val reviews: StateFlow<Map<String, ItemReview>> =
        context.voiceLabStore.data
            .map { prefs -> decodeReviews(prefs[reviewsKey].orEmpty()) }
            .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    override val speechRate: StateFlow<Float> =
        context.voiceLabStore.data
            .map { prefs -> prefs[speechRateKey] ?: Voice.DEFAULT_SPEECH_RATE }
            .stateIn(scope, SharingStarted.Eagerly, Voice.DEFAULT_SPEECH_RATE)

    override suspend fun updateReview(id: String, change: (ItemReview) -> ItemReview) {
        context.voiceLabStore.edit { prefs ->
            val map = decodeReviews(prefs[reviewsKey].orEmpty()).toMutableMap()
            val review = change(map[id] ?: ItemReview())
            if (review.verdict == Verdict.UNRATED && review.comment.isBlank()) {
                map.remove(id)
            } else {
                map[id] = review
            }
            prefs[reviewsKey] = encodeReviews(map)
        }
    }

    override suspend fun setSpeechRate(rate: Float) {
        context.voiceLabStore.edit { prefs ->
            prefs[speechRateKey] = rate.coerceIn(0.5f, 1.5f)
        }
    }

    override suspend fun clearAll() {
        context.voiceLabStore.edit { prefs ->
            prefs.remove(reviewsKey)
        }
    }

    companion object {
        internal fun encodeReviews(map: Map<String, ItemReview>): String {
            val root = JSONObject()
            for ((id, r) in map) {
                val o = JSONObject()
                o.put("verdict", r.verdict.name)
                if (r.comment.isNotEmpty()) o.put("comment", r.comment)
                root.put(id, o)
            }
            return root.toString()
        }

        internal fun decodeReviews(json: String): Map<String, ItemReview> {
            if (json.isBlank()) return emptyMap()
            return runCatching {
                val root = JSONObject(json)
                val out = LinkedHashMap<String, ItemReview>()
                val keys = root.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val o = root.getJSONObject(id)
                    val verdict = runCatching { Verdict.valueOf(o.optString("verdict")) }.getOrDefault(Verdict.UNRATED)
                    val comment = o.optString("comment", "")
                    out[id] = ItemReview(verdict, comment)
                }
                out
            }.getOrDefault(emptyMap())
        }
    }
}

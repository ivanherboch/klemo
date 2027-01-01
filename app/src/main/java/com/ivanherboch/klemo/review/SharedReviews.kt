package com.ivanherboch.klemo.review

import kotlinx.coroutines.flow.first
import org.json.JSONException
import org.json.JSONObject

/**
 * Les avis donnés aux bancs, tels que la synchronisation les échange : un par un, pour que deux appareils qui jugent chacun leurs sons ne s'effacent rien.
 * [shelves] : chaque banc, sous le nom où il range les siens ; il ne change jamais.
 */
class SharedReviews(private val shelves: () -> Map<String, ReviewStore> = { emptyMap() }) {
    /** Chaque avis sous son nom : `review:reviews_dessins:chat`. */
    suspend fun read(): Map<String, String> = shelves().flatMap { (shelf, store) ->
        store.saved.first().map { (id, review) -> "$PREFIX$shelf:$id" to DataStoreReviewStore.encode(review).toString() }
    }.toMap()

    /** Ajoute ou remplace ces avis ; un avis vide a été retiré ailleurs. Un banc que cette version ne connaît pas est laissé de côté. */
    suspend fun write(changed: Map<String, String>) {
        for ((shelf, store) in shelves()) {
            val prefix = "$PREFIX$shelf:"
            val mine = changed.filterKeys { it.startsWith(prefix) }.mapKeys { it.key.removePrefix(prefix) }
            if (mine.isNotEmpty()) store.update { reviews -> reviews - mine.keys + mine.mapNotNull { (id, text) -> read(text)?.let { id to it } } }
        }
    }

    private fun read(text: String): ItemReview? = try {
        if (text.isEmpty()) null else DataStoreReviewStore.decode(JSONObject(text))
    } catch (_: JSONException) {
        null
    }

    companion object {
        const val PREFIX = "review:"
    }
}

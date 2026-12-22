package com.ivanherboch.klemo.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Dernière version publiée : numéro, nouveautés et lien de l'APK. */
data class AppRelease(val version: String, val notes: List<String>, val apkUrl: String)

/** Résultat d'une recherche de mise à jour lancée manuellement depuis l'Espace parents. */
sealed interface UpdateCheck {
    data class Available(val release: AppRelease) : UpdateCheck
    data object UpToDate : UpdateCheck
    data object Offline : UpdateCheck
    data object Failed : UpdateCheck
}

class UpdateHttpException(code: Int) : Exception("HTTP $code")

/**
 * Recherche de mise à jour sur GitHub Releases (seul appel réseau de Klémo, lancé uniquement
 * sur action manuelle depuis l'Espace parents). Sans identifiant ni donnée personnelle.
 */
class AppUpdates(
    val currentVersion: String,
    private val fetch: suspend () -> String = ::fetchLatestRelease,
) {
    suspend fun check(): UpdateCheck = try {
        val release = parseRelease(fetch())
        when {
            release == null -> UpdateCheck.Failed
            isNewer(release.version, currentVersion) -> UpdateCheck.Available(release)
            else -> UpdateCheck.UpToDate
        }
    } catch (_: IOException) {
        UpdateCheck.Offline
    } catch (_: Exception) {
        UpdateCheck.Failed
    }

    companion object {
        const val LATEST_URL = "https://api.github.com/repos/ivanherboch/klemo/releases/latest"

        fun isNewer(a: String, b: String): Boolean {
            fun parts(v: String) = v.trim().removePrefix("v").split('.').map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
            val x = parts(a)
            val y = parts(b)
            for (i in 0 until maxOf(x.size, y.size)) {
                val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
                if (d != 0) return d > 0
            }
            return false
        }

        fun parseRelease(json: String): AppRelease? {
            val o = JSONObject(json)
            val version = o.optString("tag_name").removePrefix("v").ifEmpty { return null }
            val assets = o.optJSONArray("assets")
            var apk: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name")
                    // Préfère l'APK numéroté `Klemo-X.Y.Z.apk` à la copie fixe `Klemo.apk`.
                    if (name.endsWith(".apk") && (apk == null || name != "Klemo.apk")) {
                        apk = a.optString("browser_download_url")
                    }
                }
            }
            val url = apk?.takeIf { it.isNotEmpty() } ?: o.optString("html_url").ifEmpty { return null }
            return AppRelease(version, notesOf(o.optString("body")), url)
        }

        fun notesOf(body: String): List<String> {
            val lines = body.lines()
            val start = lines.indexOfFirst { it.startsWith("## ") }
            if (start < 0) return emptyList()
            return lines.drop(start + 1).takeWhile { !it.startsWith("## ") }
                .map { it.trim() }.filter { it.startsWith("- ") }.map { it.removePrefix("- ").trim() }
        }
    }
}

private suspend fun fetchLatestRelease(): String = withContext(Dispatchers.IO) {
    val c = URL(AppUpdates.LATEST_URL).openConnection() as HttpURLConnection
    try {
        c.connectTimeout = 8_000
        c.readTimeout = 8_000
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "Klemo-Android")
        val code = c.responseCode
        if (code != HttpURLConnection.HTTP_OK) throw UpdateHttpException(code)
        c.inputStream.bufferedReader().use { it.readText() }
    } finally {
        c.disconnect()
    }
}

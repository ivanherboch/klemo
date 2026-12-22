package com.ivanherboch.klemo.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/** Dernière version publiée : numéro, nouveautés, lien de l'APK et page GitHub. */
data class AppRelease(
    val version: String,
    val notes: List<String>,
    val apkUrl: String,
    val htmlUrl: String = AppUpdates.REPO_RELEASES_URL,
)

/** Résultat d'une recherche de mise à jour lancée manuellement. */
sealed interface UpdateCheck {
    data class Available(val release: AppRelease) : UpdateCheck
    data object UpToDate : UpdateCheck
    data object Offline : UpdateCheck
    data object Failed : UpdateCheck
}

class UpdateHttpException(code: Int) : Exception("HTTP $code")

/**
 * Recherche et téléchargement de mise à jour sur GitHub Releases (seul appel réseau de Klémo,
 * lancé uniquement sur action manuelle). Sans identifiant ni donnée personnelle.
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
        const val REPO_URL = "https://github.com/ivanherboch/klemo"
        const val REPO_RELEASES_URL = "https://github.com/ivanherboch/klemo/releases"
        const val LATEST_URL = "https://api.github.com/repos/ivanherboch/klemo/releases/latest"

        private val ALLOWED_DOWNLOAD_HOSTS = setOf(
            "github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
            "github-releases.githubusercontent.com",
        )

        private val APK_ZIP_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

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

        fun isAllowedDownloadUrl(rawUrl: String): Boolean = runCatching {
            val uri = URI(rawUrl)
            uri.scheme?.equals("https", ignoreCase = true) == true &&
                uri.host?.lowercase() in ALLOWED_DOWNLOAD_HOSTS
        }.getOrDefault(false)

        fun isValidApkFile(file: File): Boolean {
            if (!file.isFile || file.length() < 4L) return false
            return runCatching {
                val header = ByteArray(4)
                val read = file.inputStream().use { it.read(header) }
                read == 4 && header.contentEquals(APK_ZIP_MAGIC)
            }.getOrDefault(false)
        }

        suspend fun downloadApk(
            url: String,
            destFile: File,
            validateHost: Boolean = true,
            onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
        ): File = withContext(Dispatchers.IO) {
            val dir = destFile.parentFile ?: throw IOException("Dossier de mise à jour invalide")
            dir.mkdirs()
            // Nettoie les anciens fichiers APK ou téléchargements incomplets.
            dir.listFiles()?.forEach { f ->
                if (f.isFile && (f.name.endsWith(".apk") || f.name.endsWith(".part"))) {
                    f.delete()
                }
            }

            var currentUrl = url
            var conn: HttpURLConnection? = null
            var redirects = 0
            try {
                while (true) {
                    if (validateHost && !isAllowedDownloadUrl(currentUrl)) {
                        throw IOException("Hôte de téléchargement non autorisé")
                    }
                    val next = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 10_000
                        readTimeout = 20_000
                        setRequestProperty("Accept", "application/octet-stream")
                        setRequestProperty("User-Agent", "Klemo-Android")
                    }
                    val code = next.responseCode
                    if (code in setOf(301, 302, 303, 307, 308)) {
                        val loc = next.getHeaderField("Location")
                        next.disconnect()
                        if (loc.isNullOrBlank() || redirects >= 5) {
                            throw IOException("Redirection de téléchargement invalide")
                        }
                        currentUrl = URL(URL(currentUrl), loc).toString()
                        redirects++
                        continue
                    }
                    if (code != HttpURLConnection.HTTP_OK) {
                        next.disconnect()
                        throw UpdateHttpException(code)
                    }
                    conn = next
                    break
                }

                val totalBytes = conn.contentLengthLong
                val partFile = File(dir, "${destFile.name}.part")
                var downloaded = 0L
                var lastReport = 0L
                try {
                    conn.inputStream.use { input ->
                        partFile.outputStream().use { output ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read < 0) break
                                output.write(buf, 0, read)
                                downloaded += read
                                if (downloaded - lastReport >= 32 * 1024L) {
                                    lastReport = downloaded
                                    onProgress(downloaded, totalBytes)
                                }
                            }
                        }
                    }
                    onProgress(downloaded, totalBytes)
                    if (!isValidApkFile(partFile)) {
                        partFile.delete()
                        throw IOException("Fichier APK invalide")
                    }
                    if (destFile.exists()) destFile.delete()
                    if (!partFile.renameTo(destFile)) {
                        partFile.copyTo(destFile, overwrite = true)
                        partFile.delete()
                    }
                    destFile
                } catch (e: Exception) {
                    partFile.delete()
                    throw e
                }
            } finally {
                conn?.disconnect()
            }
        }

        fun parseRelease(json: String): AppRelease? {
            val o = JSONObject(json)
            val version = o.optString("tag_name").removePrefix("v").ifEmpty { return null }
            val htmlUrl = o.optString("html_url").ifEmpty { REPO_RELEASES_URL }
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
            val url = apk?.takeIf { it.isNotEmpty() } ?: htmlUrl
            return AppRelease(version, notesOf(o.optString("body")), url, htmlUrl)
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

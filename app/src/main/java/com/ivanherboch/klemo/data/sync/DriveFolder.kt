package com.ivanherboch.klemo.data.sync

import com.ivanherboch.klemo.data.AppUpdates
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Un fichier du dossier commun ; [print] change avec son contenu. */
data class CommonFile(val id: String, val name: String, val print: String, val changedAt: Long)

/** Le dossier commun aux appareils d'une famille. */
interface CommonFolder {
    suspend fun list(): List<CommonFile>
    suspend fun read(file: CommonFile): ByteArray

    /** Remplace [old], ou crée le fichier. */
    suspend fun write(name: String, old: CommonFile?, bytes: ByteArray)

    suspend fun delete(id: String)

    /** L'adresse du compte ; nulle si Google ne la donne pas. */
    suspend fun owner(): String?
}

/** L'autorisation n'est plus bonne : il faut en redemander une. */
class StaleTokenException : Exception()

/**
 * Le dossier que Google Drive réserve à Klémo dans le compte des parents (`appDataFolder`) : Klémo n'y voit que ses propres fichiers, et aucune autre application ne les voit.
 * Voir https://developers.google.com/workspace/drive/api/guides/appdata.
 */
class DriveFolder(private val token: String, private val base: String = "https://www.googleapis.com") : CommonFolder {
    override suspend fun list(): List<CommonFile> {
        val fields = "files(id,name,md5Checksum,modifiedTime)"
        val files = JSONObject(String(call("GET", "/drive/v3/files?spaces=appDataFolder&pageSize=1000&fields=${encoded(fields)}"))).getJSONArray("files")
        return List(files.length()) { files.getJSONObject(it) }.map {
            CommonFile(it.getString("id"), it.getString("name"), it.optString("md5Checksum").ifEmpty { it.getString("modifiedTime") }, Instant.parse(it.getString("modifiedTime")).toEpochMilli())
        }
    }

    override suspend fun read(file: CommonFile): ByteArray = call("GET", "/drive/v3/files/${encoded(file.id)}?alt=media")

    override suspend fun write(name: String, old: CommonFile?, bytes: ByteArray) {
        if (old != null) {
            call("PATCH", "/upload/drive/v3/files/${encoded(old.id)}?uploadType=media&fields=id", bytes, "application/gzip")
            return
        }
        val about = JSONObject().put("name", name).put("parents", JSONArray(listOf("appDataFolder")))
        val parts = "--$EDGE\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$about\r\n--$EDGE\r\nContent-Type: application/gzip\r\n\r\n".toByteArray() + bytes + "\r\n--$EDGE--".toByteArray()
        call("POST", "/upload/drive/v3/files?uploadType=multipart&fields=id", parts, "multipart/related; boundary=$EDGE")
    }

    override suspend fun delete(id: String) {
        call("DELETE", "/drive/v3/files/${encoded(id)}")
    }

    override suspend fun owner(): String? =
        JSONObject(String(call("GET", "/drive/v3/about?fields=${encoded("user(emailAddress)")}"))).optJSONObject("user")?.optString("emailAddress")?.ifEmpty { null }

    private suspend fun call(method: String, path: String, body: ByteArray? = null, type: String? = null): ByteArray = withContext(Dispatchers.IO) {
        val conn = URL(base + path).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            // `PATCH` n'existe pas dans toutes les versions de Java ; Google accepte qu'on le demande ainsi.
            conn.requestMethod = if (method == "PATCH") "POST" else method
            if (method == "PATCH") conn.setRequestProperty("X-HTTP-Method-Override", method)
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("User-Agent", AppUpdates.USER_AGENT)
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", type)
                conn.setFixedLengthStreamingMode(body.size)
                conn.outputStream.use { it.write(body) }
            }
            val code = conn.responseCode
            if (code !in 200..299) throw refusal(code, conn.errorStream?.use { String(it.readBytes()) }.orEmpty())
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    /** Ce que veut dire un refus de Google : ses raisons sont écrites dans la réponse. */
    private fun refusal(code: Int, answer: String): Exception = when {
        code == HttpURLConnection.HTTP_UNAUTHORIZED -> StaleTokenException()
        "accessNotConfigured" in answer || "SERVICE_DISABLED" in answer -> SyncException(SyncProblem.NOT_DECLARED, "Drive $code")
        "storageQuotaExceeded" in answer -> SyncException(SyncProblem.DRIVE_FULL)
        "insufficientPermissions" in answer || "SCOPE_INSUFFICIENT" in answer -> SyncException(SyncProblem.RECONNECT, "Drive $code")
        // Google est débordé ou en panne, ou le fichier vient d'être retiré depuis un autre appareil : comme sans réseau, on réessaiera.
        code == 404 || code == 429 || code >= 500 || "ateLimitExceeded" in answer -> IOException("Drive $code")
        else -> SyncException(SyncProblem.OTHER, "Drive $code")
    }

    private fun encoded(text: String) = URLEncoder.encode(text, "UTF-8")

    private companion object {
        /** Sépare la fiche du fichier de son contenu. Compressé, il ne peut pas la contenir par hasard. */
        const val EDGE = "klemo-5f0c6b1e-7d1a-4c0e-9a53-2f8f1f6f7a11"
    }
}

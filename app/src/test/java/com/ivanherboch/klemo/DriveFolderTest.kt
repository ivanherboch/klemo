package com.ivanherboch.klemo

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.data.sync.CommonFile
import com.ivanherboch.klemo.data.sync.DriveFolder
import com.ivanherboch.klemo.data.sync.StaleTokenException
import com.ivanherboch.klemo.data.sync.SyncException
import com.ivanherboch.klemo.data.sync.SyncProblem
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketException
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Ce que Klémo demande à Google Drive, mot pour mot, joué contre un petit serveur local : le vrai demande un compte. */
@RunWith(AndroidJUnit4::class)
class DriveFolderTest {
    private class Request(val line: String, val headers: Map<String, String>, val body: ByteArray)

    private val server = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
    private val asked = mutableListOf<Request>()
    private var status = "200 OK"
    private var answer = "{}".toByteArray()
    private val drive = DriveFolder("jeton", "http://127.0.0.1:${server.localPort}")
    private val file = CommonFile("id 1", "klemo-a", "abc", 0L)

    @Before
    fun start() {
        thread(isDaemon = true) {
            try {
                while (true) server.accept().use { socket ->
                    asked += read(socket.getInputStream())
                    socket.getOutputStream().apply {
                        write("HTTP/1.1 $status\r\nContent-Length: ${answer.size}\r\nConnection: close\r\n\r\n".toByteArray() + answer)
                        flush()
                    }
                }
            } catch (_: SocketException) {
                // Serveur arrêté à la fin du test.
            }
        }
    }

    @After fun stop() = server.close()

    private fun read(input: InputStream): Request {
        fun line() = generateSequence { input.read().takeIf { it >= 0 && it != '\n'.code } }.map { it.toChar() }.joinToString("").trimEnd('\r')
        val first = line()
        val headers = generateSequence { line().ifEmpty { null } }.associate { it.substringBefore(": ").lowercase() to it.substringAfter(": ") }
        return Request(first, headers, ByteArray(headers["content-length"]?.toInt() ?: 0) { input.read().toByte() })
    }

    @Test
    fun ilNeListeQueSonDossierCache() = runBlocking {
        answer = """{"files":[{"id":"1","name":"klemo-a","md5Checksum":"abc","modifiedTime":"2026-12-26T10:00:00.000Z"}]}""".toByteArray()
        assertEquals(listOf(CommonFile("1", "klemo-a", "abc", 1_798_279_200_000L)), drive.list())
        val request = asked.single()
        assertTrue(request.line, request.line.startsWith("GET /drive/v3/files?spaces=appDataFolder&"))
        assertEquals("Bearer jeton", request.headers["authorization"])
        assertEquals("Klemo-Android", request.headers["user-agent"])
    }

    @Test
    fun ilLitUnFichierTelQuel() = runBlocking {
        answer = ByteArray(5_000) { it.toByte() }
        assertArrayEquals(answer, drive.read(file))
        assertEquals("GET /drive/v3/files/id+1?alt=media HTTP/1.1", asked.single().line)
    }

    /** Nouveau, le fichier naît dans le dossier caché ; ensuite, seul son contenu change. */
    @Test
    fun ilCreePuisRemplace() = runBlocking {
        val bytes = ByteArray(300) { (it * 7).toByte() }
        drive.write("klemo-b", old = null, bytes)
        drive.write("klemo-a", file, bytes)
        val (created, replaced) = asked
        assertEquals("POST /upload/drive/v3/files?uploadType=multipart&fields=id HTTP/1.1", created.line)
        val text = String(created.body, Charsets.ISO_8859_1)
        val edge = created.headers.getValue("content-type").substringAfter("boundary=")
        val parts = text.split("--$edge")
        assertEquals(listOf("", "--"), listOf(parts.first(), parts.last()))
        assertTrue(parts[1], parts[1].contains(""""parents":["appDataFolder"]""") && parts[1].contains(""""name":"klemo-b""""))
        assertArrayEquals(bytes, parts[2].substringAfter("\r\n\r\n").removeSuffix("\r\n").toByteArray(Charsets.ISO_8859_1))
        assertEquals("POST /upload/drive/v3/files/id+1?uploadType=media&fields=id HTTP/1.1", replaced.line)
        assertEquals("PATCH", replaced.headers["x-http-method-override"])
        assertArrayEquals(bytes, replaced.body)
    }

    @Test
    fun ilSupprimeUnFichier() = runBlocking {
        status = "204 No Content"
        answer = ByteArray(0)
        drive.delete("id 1")
        assertEquals("DELETE /drive/v3/files/id+1 HTTP/1.1", asked.single().line)
    }

    @Test
    fun ilRetrouveLAdresseDuCompte() = runBlocking {
        answer = """{"user":{"emailAddress":"parent@exemple.fr"}}""".toByteArray()
        assertEquals("parent@exemple.fr", drive.owner())
        answer = """{"user":{}}""".toByteArray()
        assertEquals(null, drive.owner())
    }

    @Test
    fun chaqueRefusDeGoogleAUnSens() = runBlocking {
        fun refused(code: String, body: String): Any? {
            status = code
            answer = body.toByteArray()
            return runCatching { runBlocking { drive.list() } }.exceptionOrNull().let { if (it is SyncException) it.problem else it?.javaClass }
        }
        assertEquals(StaleTokenException::class.java, refused("401 Unauthorized", "{}"))
        assertEquals(SyncProblem.NOT_DECLARED, refused("403 Forbidden", """{"error":{"errors":[{"reason":"accessNotConfigured"}]}}"""))
        assertEquals(SyncProblem.DRIVE_FULL, refused("403 Forbidden", """{"error":{"errors":[{"reason":"storageQuotaExceeded"}]}}"""))
        assertEquals(SyncProblem.RECONNECT, refused("403 Forbidden", """{"error":{"errors":[{"reason":"insufficientPermissions"}]}}"""))
        assertEquals("trop de demandes : on attend", IOException::class.java, refused("403 Forbidden", """{"error":{"errors":[{"reason":"userRateLimitExceeded"}]}}"""))
        assertEquals("Google en panne : on attend", IOException::class.java, refused("503 Service Unavailable", ""))
        assertEquals("retiré à l'instant par un autre appareil : on relira la liste", IOException::class.java, refused("404 Not Found", "{}"))
        assertEquals(SyncProblem.OTHER, refused("400 Bad Request", "{}"))
        assertFalse(asked.isEmpty())
    }
}

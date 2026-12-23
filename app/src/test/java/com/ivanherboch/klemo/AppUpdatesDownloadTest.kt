package com.ivanherboch.klemo

import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.UpdateHttpException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketException
import kotlin.concurrent.thread

/** Téléchargement de la mise à jour, joué contre un petit serveur local. */
class AppUpdatesDownloadTest {
    @get:Rule val tmp = TemporaryFolder()

    private val apk = byteArrayOf(0x50, 0x4B, 0x03, 0x04) + ByteArray(200_000) { it.toByte() }
    private val server = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
    private val base get() = "http://127.0.0.1:${server.localPort}"

    @Before fun startServer() {
        thread(isDaemon = true) {
            try {
                while (true) server.accept().use { socket ->
                    val lines = socket.getInputStream().bufferedReader().lineSequence().takeWhile { it.isNotEmpty() }.toList()
                    socket.getOutputStream().apply { write(responseTo(lines.first().split(' ')[1])); flush() }
                }
            } catch (_: SocketException) {
                // Serveur arrêté à la fin du test.
            }
        }
    }

    @After fun stopServer() = server.close()

    private fun responseTo(path: String): ByteArray = when (path) {
        "/ok.apk" -> http("200 OK", apk)
        "/page.apk" -> http("200 OK", "<html>erreur</html>".toByteArray())
        "/vers-ok" -> http("302 Found", location = "/ok.apk")
        "/boucle" -> http("302 Found", location = "/boucle")
        else -> http("404 Not Found")
    }

    private fun http(status: String, body: ByteArray = ByteArray(0), location: String? = null): ByteArray {
        val headers = listOfNotNull("HTTP/1.1 $status", "Content-Length: ${body.size}", "Connection: close", location?.let { "Location: $it" })
        return (headers.joinToString("\r\n") + "\r\n\r\n").toByteArray() + body
    }

    private fun dest() = File(tmp.root, "updates/Klemo-9.9.9.apk")

    private suspend fun download(path: String, onProgress: (Long, Long) -> Unit = { _, _ -> }) =
        AppUpdates.downloadApk("$base$path", dest(), validateHost = false, onProgress = onProgress)

    private suspend fun failureOf(path: String): Exception =
        try {
            download(path)
            fail("Le téléchargement de $path aurait dû échouer")
            error("inatteignable")
        } catch (e: IOException) {
            e
        } catch (e: UpdateHttpException) {
            e
        }

    private fun leftovers() = dest().parentFile?.listFiles().orEmpty().map { it.name }

    @Test fun redirectionPuisFichierCompletEtAnciensApkSupprimes() = runBlocking {
        val old = File(tmp.root, "updates/Klemo-0.0.1.apk").apply { parentFile!!.mkdirs(); writeText("ancien") }
        val progress = mutableListOf<Pair<Long, Long>>()
        val file = download("/vers-ok") { done, total -> progress += done to total }
        assertEquals(dest(), file)
        assertArrayEquals(apk, file.readBytes())
        assertFalse(old.exists())
        assertEquals(listOf("Klemo-9.9.9.apk"), leftovers())
        assertEquals(apk.size.toLong() to apk.size.toLong(), progress.last())
        assertTrue(progress.zipWithNext().all { (a, b) -> a.first <= b.first })
    }

    @Test fun unePageWebNeDevientJamaisUnApk() = runBlocking {
        assertEquals("Fichier APK invalide", failureOf("/page.apk").message)
        assertEquals(emptyList<String>(), leftovers())
    }

    @Test fun erreurHttpEtRedirectionSansFin() = runBlocking {
        assertEquals("HTTP 404", failureOf("/absent").message)
        assertEquals("Redirection de téléchargement invalide", failureOf("/boucle").message)
    }

    @Test fun unHoteInconnuEstRefuseAvantTouteConnexion() = runBlocking {
        val refused = runCatching { AppUpdates.downloadApk("$base/ok.apk", dest()) }.exceptionOrNull()
        assertEquals("Hôte de téléchargement non autorisé", refused?.message)
        assertEquals(emptyList<String>(), leftovers())
    }
}

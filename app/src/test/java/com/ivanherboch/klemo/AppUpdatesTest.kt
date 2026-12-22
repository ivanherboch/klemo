package com.ivanherboch.klemo

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.UpdateCheck
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AppUpdatesTest {
    @Test
    fun isNewerComparesSemverCorrectly() {
        assertTrue(AppUpdates.isNewer("0.2.0", "0.1.0"))
        assertTrue(AppUpdates.isNewer("v1.0.0", "0.9.9"))
        assertFalse(AppUpdates.isNewer("0.2.0", "0.2.0"))
        assertFalse(AppUpdates.isNewer("0.1.9", "0.2.0"))
    }

    @Test
    fun parseReleasePrefersVersionedApkAndExtractsNotes() {
        val json = """
            {
              "tag_name": "v0.3.0",
              "body": "## Klémo 0.3.0 — Étape 1\n- Première tranche jouable\n- Révisions espacées\n## Ancienne\n- Ignorée",
              "assets": [
                {"name": "Klemo.apk", "browser_download_url": "https://example.com/Klemo.apk"},
                {"name": "Klemo-0.3.0.apk", "browser_download_url": "https://example.com/Klemo-0.3.0.apk"}
              ]
            }
        """.trimIndent()
        val rel = AppUpdates.parseRelease(json)!!
        assertEquals("0.3.0", rel.version)
        assertEquals("https://example.com/Klemo-0.3.0.apk", rel.apkUrl)
        assertEquals(listOf("Première tranche jouable", "Révisions espacées"), rel.notes)
    }

    @Test
    fun checkHandlesAvailableUpToDateAndOffline() = runTest {
        val json = """{"tag_name":"v0.2.1","body":"","assets":[{"name":"Klemo-0.2.1.apk","browser_download_url":"https://x/a.apk"}]}"""
        val avail = AppUpdates("0.2.0") { json }.check()
        assertTrue(avail is UpdateCheck.Available)

        val same = AppUpdates("0.2.1") { json }.check()
        assertEquals(UpdateCheck.UpToDate, same)

        val offline = AppUpdates("0.2.0") { throw IOException("no net") }.check()
        assertEquals(UpdateCheck.Offline, offline)
    }
}

package com.ivanherboch.klemo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.data.BackupFormatException
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.KlemoDatabase
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.Prefs
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.data.WordProgress
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UserBackupTest {
    private lateinit var db: KlemoDatabase
    private lateinit var prefs: Prefs
    private lateinit var backup: UserBackup

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, KlemoDatabase::class.java).allowMainThreadQueries().build()
        prefs = Prefs(ctx)
        backup = UserBackup(db, prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roundTripAndCorruptRejectionKeepDataSafe() = runBlocking {
        val pid = db.profiles().insert(ChildProfile(id = 42L, name = "Sacha", avatarId = "avatar_lapin", createdAt = 500L, unlockedUpToStep = 3))
        db.progress().upsertGrapheme(GraphemeProgress(pid, "m", successDays = 3, lastSuccessDay = 5, masteredAt = 9_000L))
        db.progress().upsertWord(WordProgress(pid, "klemo", readCount = 1, lastReadAt = 9_500L))
        prefs.setLetterStyle(LetterStyle.CURSIVE)

        val json = backup.exportJson("0.2.0", now = 10_000L)

        // Altère la base avant ré-import.
        db.profiles().deleteById(pid)
        assertEquals(0, db.profiles().all().size)

        val restored = backup.importJson(json)
        assertEquals(1, restored.profiles.size)
        assertEquals("Sacha", db.profiles().all().single().name)
        assertEquals(3, db.profiles().all().single().unlockedUpToStep)
        assertEquals(1, db.progress().allGraphemes().size)
        assertEquals(1, db.progress().allWords().size)

        // Un fichier invalide doit échouer sans rien effacer.
        var threw = false
        try {
            backup.importJson("""{"format":"autre-app","version":1}""")
        } catch (_: BackupFormatException) {
            threw = true
        }
        assertEquals(true, threw)
        assertEquals(1, db.profiles().all().size)
    }
}

package com.ivanherboch.klemo

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.KlemoDatabase
import com.ivanherboch.klemo.data.WordProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class KlemoDatabaseTest {
    private lateinit var db: KlemoDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KlemoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun profileCascadeDeletesProgress() = runBlocking {
        val pid = db.profiles().insert(ChildProfile(name = "Lina", avatarId = "avatar_renard", createdAt = 1_000L, unlockedUpToStep = 2))
        db.progress().upsertGrapheme(GraphemeProgress(pid, "a", successDays = 3, lastSuccessDay = 10, masteredAt = 10_000L))
        db.progress().upsertWord(WordProgress(pid, "lama", readCount = 2, lastReadAt = 10_500L))

        assertEquals(1, db.progress().observeGraphemes(pid).first().size)
        assertEquals(1, db.progress().observeWords(pid).first().size)

        db.profiles().deleteById(pid)
        assertTrue(db.profiles().all().isEmpty())
        assertTrue(db.progress().allGraphemes().isEmpty())
        assertTrue(db.progress().allWords().isEmpty())
    }
}

package com.ivanherboch.klemo

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Ease
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.data.skillsFor
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.KlemoDatabase
import com.ivanherboch.klemo.data.SkillProgress
import com.ivanherboch.klemo.data.WordProgress
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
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
        db.progress().upsertSkill(SkillProgress(pid, "ms", "quantity", difficulty = 0))
        db.progress().upsertSkill(SkillProgress(pid, "ms", "quantity", difficulty = 2, streak = 3))
        assertEquals("Une ligne par classe et par savoir-faire", listOf(2), db.progress().observeSkills(pid).first().map { it.difficulty })

        assertEquals(1, db.progress().observeGraphemes(pid).first().size)
        assertEquals(1, db.progress().observeWords(pid).first().size)

        db.profiles().deleteById(pid)
        assertTrue(db.profiles().all().isEmpty())
        assertTrue(db.progress().allGraphemes().isEmpty())
        assertTrue(db.progress().allWords().isEmpty())
        assertTrue(db.progress().allSkills().isEmpty())
    }

    /** Une tablette qui passe de la 0.16.1 à la suite : rien de ce que l'enfant a fait ne disparaît. */
    @Test
    fun updatingFromTheFirstDatabaseKeepsEverything() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        createDatabase(context, version = 1)
        val updated = KlemoDatabase.create(context)
        try {
            assertEquals(listOf(ChildProfile(7L, "Tom", "avatar_ours", 1_000L, unlockedUpToStep = 4)), updated.profiles().all())
            assertEquals(listOf(GraphemeProgress(7L, "a", 3, 10L, 10_000L, 2, 12_000L, 11_000L)), updated.progress().allGraphemes())
            assertEquals(listOf(WordProgress(7L, "lama", 2, 10_500L)), updated.progress().allWords())
            assertTrue(updated.progress().allSkills().isEmpty())
            val skill = SkillProgress(7L, "ms", "shape", difficulty = 0, stumbles = 1, lastPlayedAt = 9L)
            updated.progress().upsertSkill(skill)
            assertEquals(listOf(skill), updated.progress().observeSkills(7L).first())
        } finally {
            updated.close()
        }
    }

    /** Depuis la 0.24.0 : ce que l'enfant a acquis reste, et le suivi des derniers jeux commence vide. */
    @Test
    fun updatingFromTheSecondDatabaseKeepsWhatIsAcquired() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        createDatabase(context, version = 2) {
            it.execSQL("INSERT INTO skill_progress (profileId, schoolLevel, skillId, difficulty, streak, stumbles, lastPlayedAt) VALUES (7, 'ms', 'shape', 2, 5, 0, 12000)")
        }
        val updated = KlemoDatabase.create(context)
        try {
            val skills = updated.progress().allSkills()
            assertEquals(listOf(SkillProgress(7L, "ms", "shape", difficulty = 2, streak = 5, lastPlayedAt = 12_000L)), skills)
            assertEquals(Ease.STRONG, skills.skillsFor(SchoolLevel.MOYENNE).getValue(Skill.SHAPE).ease)
        } finally {
            updated.close()
        }
    }

    /** La base telle que cette [version] l'a créée, d'après son schéma exporté ; [more] : ce que la famille y avait encore. */
    private fun createDatabase(context: Context, version: Int, more: (SQLiteDatabase) -> Unit = {}) {
        val schema = JSONObject(File("schemas/${KlemoDatabase::class.java.name}/$version.json").readText()).getJSONObject("database")
        val file = context.getDatabasePath("klemo.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            db.version = version
            db.execSQL("INSERT INTO child_profiles (id, name, avatarId, createdAt, unlockedUpToStep) VALUES (7, 'Tom', 'avatar_ours', 1000, 4)")
            db.execSQL(
                "INSERT INTO grapheme_progress (profileId, graphemeId, successDays, lastSuccessDay, masteredAt, srsStage, nextReviewAt, lastReviewedAt) " +
                    "VALUES (7, 'a', 3, 10, 10000, 2, 12000, 11000)",
            )
            db.execSQL("INSERT INTO word_progress (profileId, wordId, readCount, lastReadAt) VALUES (7, 'lama', 2, 10500)")
            more(db)
        }
    }
}

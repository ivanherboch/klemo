package com.ivanherboch.klemo

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Ease
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.KlemoDatabase
import com.ivanherboch.klemo.data.PlayedGame
import com.ivanherboch.klemo.data.RoomProfileRepository
import com.ivanherboch.klemo.data.RoomProgressRepository
import com.ivanherboch.klemo.data.SkillProgress
import com.ivanherboch.klemo.data.WordProgress
import com.ivanherboch.klemo.data.bySkill
import com.ivanherboch.klemo.data.skillsFor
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
        db.progress().insertGame(PlayedGame(profileId = pid, schoolLevel = "ms", skillId = "quantity", playedAt = 10_000L, seconds = 30, outcome = "h", item = "6", mistaken = "9"))
        assertEquals("Une ligne par classe et par savoir-faire", listOf(2), db.progress().observeSkills(pid).first().map { it.difficulty })

        assertEquals(1, db.progress().observeGraphemes(pid).first().size)
        assertEquals(1, db.progress().observeWords(pid).first().size)

        db.profiles().deleteById(pid)
        assertTrue(db.profiles().all().isEmpty())
        assertTrue(db.progress().allGraphemes().isEmpty())
        assertTrue(db.progress().allWords().isEmpty())
        assertTrue(db.progress().allSkills().isEmpty())
        assertTrue(db.progress().allGames().isEmpty())
    }

    /** Le journal garde les derniers jeux, comptés un à un : une tablette réglée deux ans trop tard ne lui fait rien oublier. */
    @Test
    fun theJournalForgetsByCountNotByDate() = runBlocking {
        val pid = db.profiles().insert(ChildProfile(name = "Lina", avatarId = "avatar_renard", createdAt = 1_000L))
        val day = SpacedReview.DAY_MS
        fun game(at: Long) = PlayedGame(profileId = pid, schoolLevel = "ms", skillId = "quantity", playedAt = at * day, seconds = 30)
        val repository = RoomProgressRepository(db)
        for (at in listOf(1L, 300L, 1_100L, 1_100L, 301L)) repository.saveGame(game(at))
        assertEquals(listOf(1L, 300L, 301L, 1_100L, 1_100L), db.progress().allGames().map { it.playedAt / day })
        assertEquals(listOf(301L, 1_100L, 1_100L), repository.observeGames(pid, 301 * day).first().map { it.playedAt / day })

        db.progress().forgetGames(keep = 3)
        assertEquals("les trois derniers notés", listOf(301L, 1_100L, 1_100L), db.progress().allGames().map { it.playedAt / day })
    }

    /** De quoi reprendre chaque leçon à la question suivante : les petites leçons et les reprises ne comptent pas, sauf pour un geste, qui n'est jamais jugé. */
    @Test
    fun theJournalCountsTheGamesOfEachSkill() = runBlocking {
        val pid = db.profiles().insert(ChildProfile(name = "Lina", avatarId = "avatar_renard", createdAt = 1_000L))
        val other = db.profiles().insert(ChildProfile(name = "Tom", avatarId = "avatar_renard", createdAt = 1_001L))
        val repository = RoomProgressRepository(db)
        fun game(profile: Long, skill: Skill, outcome: String) = PlayedGame(profileId = profile, schoolLevel = "ms", skillId = skill.id, playedAt = 1L, seconds = 30, outcome = outcome)
        for (outcome in listOf("", "alone", "helped", "")) repository.saveGame(game(pid, Skill.QUANTITY, outcome))
        repeat(3) { repository.saveGame(game(pid, Skill.TRACE_LINES, "")) }
        repository.saveGame(game(other, Skill.QUANTITY, "alone"))
        assertEquals(mapOf(Skill.QUANTITY to 2, Skill.TRACE_LINES to 3), repository.timesPlayed(pid).bySkill())
    }

    /** Depuis la 0.26.0 : ce qui était acquis l'est encore, et le journal commence vide. */
    @Test
    fun updatingFromTheThirdDatabaseKeepsWhatIsAcquired() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        createDatabase(context, version = 3) {
            it.execSQL("INSERT INTO skill_progress (profileId, schoolLevel, skillId, difficulty, streak, stumbles, lastPlayedAt, recent) VALUES (7, 'ms', 'shape', 2, 3, 0, 12000, 'aaa')")
            it.execSQL("INSERT INTO skill_progress (profileId, schoolLevel, skillId, difficulty, streak, stumbles, lastPlayedAt, recent) VALUES (7, 'ms', 'compare', 0, 0, 0, 12000, 'ss')")
        }
        val updated = KlemoDatabase.create(context)
        try {
            val skills = updated.progress().allSkills().skillsFor(SchoolLevel.MOYENNE)
            assertEquals(mapOf(Skill.SHAPE to Ease.STRONG, Skill.COMPARE to Ease.WEAK), skills.mapValues { it.value.ease })
            assertEquals(12_000L, skills.getValue(Skill.SHAPE).acquiredAt)
            assertTrue(updated.progress().allGames().isEmpty())
            updated.progress().insertGame(PlayedGame(profileId = 7L, schoolLevel = "ms", skillId = "shape", playedAt = 13_000L, seconds = 20))
            assertEquals(1, updated.progress().allGames().size)
        } finally {
            updated.close()
        }
    }

    /** Depuis la 0.30.0 : chaque enfant reste droitier jusqu'à ce que ses parents disent autre chose. */
    @Test
    fun updatingFromTheFourthDatabaseAsksNothing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        createDatabase(context, version = 4)
        val updated = KlemoDatabase.create(context)
        try {
            val tom = ChildProfile(7L, "Tom", "avatar_ours", 1_000L, unlockedUpToStep = 7)
            assertEquals(listOf(tom), updated.profiles().all())
            updated.profiles().edit(7L, "Tom", "avatar_ours", leftHanded = true)
            assertEquals(listOf(tom.copy(leftHanded = true)), updated.profiles().all())
        } finally {
            updated.close()
        }
    }

    /** Depuis la 0.47.0 : personne n'est supprimé, et personne n'est perdu. */
    @Test
    fun updatingFromTheFifthDatabaseHidesNobody() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        createDatabase(context, version = 5) { it.execSQL("UPDATE child_profiles SET leftHanded = 1") }
        val updated = KlemoDatabase.create(context)
        try {
            val repository = RoomProfileRepository(updated)
            val tom = ChildProfile(7L, "Tom", "avatar_ours", 1_000L, unlockedUpToStep = 7, leftHanded = true)
            assertEquals(listOf(tom), repository.profiles.first())
            assertEquals(emptyList<ChildProfile>(), repository.deleted.first())
        } finally {
            updated.close()
        }
    }

    /** Depuis la 0.56.0 : six étapes de lecture sont devenues douze, et l'enfant garde toutes les lettres qu'il lisait. */
    @Test
    fun updatingFromTheSixthDatabaseKeepsEveryLetter() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        createDatabase(context, version = 6) { base ->
            for (step in 1..6) base.execSQL("INSERT INTO child_profiles (id, name, avatarId, createdAt, unlockedUpToStep, leftHanded, deletedAt) VALUES (${10 + step}, 'E$step', 'avatar_ours', ${2000 + step}, $step, 0, 0)")
        }
        val updated = KlemoDatabase.create(context)
        try {
            val steps = updated.profiles().all().filter { it.id > 10 }.sortedBy { it.id }.map { it.unlockedUpToStep }
            assertEquals((1..6).map(Progression::ofSix), steps)
            assertEquals(listOf(1, 2, 5, 7, 9, 12), steps)
        } finally {
            updated.close()
        }
    }

    /** Une tablette qui passe de la 0.16.1 à la suite : rien de ce que l'enfant a fait ne disparaît. */
    @Test
    fun updatingFromTheFirstDatabaseKeepsEverything() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        createDatabase(context, version = 1)
        val updated = KlemoDatabase.create(context)
        try {
            assertEquals(listOf(ChildProfile(7L, "Tom", "avatar_ours", 1_000L, unlockedUpToStep = 7)), updated.profiles().all())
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

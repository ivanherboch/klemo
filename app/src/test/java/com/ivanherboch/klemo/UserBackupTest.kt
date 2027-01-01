package com.ivanherboch.klemo

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.data.BackupFormatException
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.ChildSettings
import com.ivanherboch.klemo.data.CustomProgramme
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.KlemoDatabase
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.data.PlayedGame
import com.ivanherboch.klemo.data.Prefs
import com.ivanherboch.klemo.data.SettingName
import com.ivanherboch.klemo.data.SettingsBackup
import com.ivanherboch.klemo.data.SkillProgress
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.data.WordProgress
import com.ivanherboch.klemo.data.sturdyStore
import com.ivanherboch.klemo.data.sync.Household
import com.ivanherboch.klemo.feature.parent.MOST_BACKUP_BYTES
import com.ivanherboch.klemo.feature.parent.exportTo
import com.ivanherboch.klemo.feature.parent.importFrom
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private val Context.brokenStore by sturdyStore("broken")

@RunWith(AndroidJUnit4::class)
class UserBackupTest {
    private lateinit var db: KlemoDatabase
    private lateinit var prefs: Prefs
    private lateinit var backup: UserBackup

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, KlemoDatabase::class.java).allowMainThreadQueries().build()
        prefs = Prefs(ctx)
        backup = UserBackup(Household(db, prefs, FakeSyncMemory("klemo-test")))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roundTripAndCorruptRejectionKeepDataSafe() = runBlocking {
        val pid = db.profiles().insert(ChildProfile(id = 42L, name = "Sacha", avatarId = "avatar_lapin", createdAt = 500L, unlockedUpToStep = 3, leftHanded = true))
        db.progress().upsertGrapheme(GraphemeProgress(pid, "m", successDays = 3, lastSuccessDay = 5, masteredAt = 9_000L))
        db.progress().upsertWord(WordProgress(pid, "klemo", readCount = 1, lastReadAt = 9_500L))
        val skill = SkillProgress(pid, "ms", "compare", difficulty = 0, streak = 2, stumbles = 1, lastPlayedAt = 9_800L, recent = "ahs", successDays = 2, lastSuccessDay = 4, acquiredAt = 9_700L, reviewStage = 1)
        db.progress().upsertSkill(skill)
        val games = listOf(
            PlayedGame(id = 1L, profileId = pid, schoolLevel = "ms", skillId = "digit", playedAt = 9_800L, seconds = 25, outcome = "h", item = "6", mistaken = "9"),
            PlayedGame(id = 2L, profileId = pid, schoolLevel = "ms", skillId = "trace_letter", playedAt = 9_900L, seconds = 60),
        )
        db.progress().insertGames(games)
        val programme = CustomProgramme(setOf(Skill.SHAPE, Skill.WEEK), active = true)
        prefs.updateProgramme(pid) { programme }
        val rule = PlayRule(playMinutes = 20, restMinutes = PlayRule.UNTIL_TOMORROW, dayMinutes = 45)
        val his = ChildSettings(LetterStyle.CURSIVE, 0.85f, 10, rule.playMinutes, rule.restMinutes, rule.dayMinutes, readingComfort = true, fastMode = false)
        prefs.updateChild(pid) { his }
        prefs.setPlayTime(pid, PlayTime(playedMs = 60_000L, lastAt = 9_900L))

        val json = backup.exportJson("0.2.0", now = 10_000L)

        // Altère la base avant ré-import.
        db.profiles().deleteById(pid)
        prefs.updateProgramme(pid) { CustomProgramme() }
        prefs.updateChild(pid) { ChildSettings() }
        assertEquals("rien de choisi pour lui : la famille", PlayRule(), prefs.settings.first().forChild(pid).playRule)
        assertEquals(0, db.profiles().all().size)

        val restored = backup.importJson(json)
        assertEquals(1, restored.profiles.size)
        assertEquals("Sacha", db.profiles().all().single().name)
        assertEquals(3, db.profiles().all().single().unlockedUpToStep)
        assertTrue("Sa main suit", db.profiles().all().single().leftHanded)
        assertEquals(1, db.progress().allGraphemes().size)
        assertEquals(1, db.progress().allWords().size)
        val back = db.profiles().all().single().id
        assertEquals(listOf(skill.copy(profileId = back)), db.progress().allSkills())
        assertEquals("Le journal suit l'enfant", games.map { it.copy(profileId = back) }, db.progress().allGames().mapIndexed { index, game -> game.copy(id = index + 1L) })
        // Les réglages sont communs à tous les tests : seul le programme de Sacha compte ici.
        assertEquals(programme, prefs.settings.first().programmes[back])
        assertEquals("Ses réglages suivent l'enfant", his, prefs.settings.first().children[back])
        assertEquals("et lui seul", PlayRule(), prefs.settings.first().playRule)
        assertEquals("Le temps déjà joué, non", PlayTime(), prefs.playTime(back))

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

    /** Les vrais réglages, relus et réécrits comme le fait un échange. L'historique et les questions posées passent entre les appareils d'une famille, jamais dans une sauvegarde. */
    @Test
    fun devicesShareMoreThanABackupHolds() = runBlocking {
        val sacha = db.profiles().insert(ChildProfile(name = "Sacha", avatarId = "avatar_lapin", createdAt = 500L))
        prefs.setSoundEffectsEnabled(false)
        prefs.setHapticsEnabled(false)
        prefs.setKeepsHistory(true)
        prefs.setAdviceSeen("$sacha:up")
        prefs.notePauseLifted(sacha, 1_000L)
        prefs.setLatelyAsked(sacha, listOf("1k", "zz9"))
        val shared = prefs.snapshot()
        assertEquals(listOf<Any?>(false, false, true, "$sacha:1k.zz9"), listOf(SettingName.SOUND_EFFECTS, SettingName.HAPTICS, SettingName.KEEPS_HISTORY, SettingName.LATELY_ASKED).map(shared::get))
        assertTrue("$shared", "$sacha:up" in shared[SettingName.ADVICE_SEEN].toString() && "$sacha:1000" in shared[SettingName.PAUSES_LIFTED].toString())

        val saved = JSONObject(backup.exportJson("0.73.0")).getJSONObject("settings")
        assertTrue(saved.has(SettingName.SOUND_EFFECTS) && saved.has(SettingName.PAUSES_LIFTED))
        for (name in SettingName.ONLY_SHARED) assertFalse(name, saved.has(name))

        prefs.restore(
            shared + mapOf(
                SettingName.SOUND_EFFECTS to true, SettingName.HAPTICS to true, SettingName.KEEPS_HISTORY to false, SettingName.ADVICE_SEEN to "$sacha:base",
                SettingName.PAUSES_LIFTED to "$sacha:1000.2000", SettingName.LATELY_ASKED to "$sacha:zz9.b2",
            ),
            prefs.playTimes(),
        )
        val now = prefs.settings.first()
        assertEquals(listOf(true, true, false), listOf(now.soundEffectsEnabled, now.hapticsEnabled, now.keepsHistory))
        assertEquals(setOf("$sacha:base"), now.adviceSeen)
        assertEquals(listOf(1_000L, 2_000L), now.pausesLifted[sacha])
        assertEquals(listOf("zz9", "b2"), prefs.latelyAsked(sacha))
    }

    /** Le conseil lu pour un enfant ne se signale pas de nouveau quand on passe de l'un à l'autre. */
    @Test
    fun theAdviceReadForEachChildIsRemembered() = runBlocking {
        prefs.setAdviceSeen("101:next")
        prefs.setAdviceSeen("102:up")
        prefs.setAdviceSeen("101:up")
        val seen = prefs.settings.first().adviceSeen
        assertTrue("$seen", "101:up" in seen && "102:up" in seen)
        assertFalse("$seen", "101:next" in seen)
    }

    /** Le stockage est plein : les réglages ne s'écrivent pas, et les enfants de l'appareil restent là. */
    @Test
    fun aRestoreThatFailsAtTheEndChangesNothing() = runBlocking {
        db.profiles().insert(ChildProfile(id = 42L, name = "Sacha", avatarId = "avatar_lapin", createdAt = 500L, unlockedUpToStep = 3))
        val json = backup.exportJson("0.27.0", now = 10_000L)
        db.profiles().deleteById(42L)
        db.profiles().insert(ChildProfile(id = 7L, name = "Lina", avatarId = "avatar_renard", createdAt = 600L))
        val full = object : SettingsBackup by prefs {
            override suspend fun restore(values: Map<String, Any>, playTimes: Map<Long, PlayTime>) = throw IOException("plus de place")
        }
        assertEquals("Impossible d'importer ce fichier.", importFrom(UserBackup(Household(db, full, FakeSyncMemory("klemo-test")))) { json.byteInputStream() })
        assertEquals(listOf("Lina"), db.profiles().all().map { it.name })
        assertEquals("Importation annulée : rien n'a changé.", importFrom(backup, same = { throw BackupFormatException("Importation annulée : rien n'a changé.") }) { json.byteInputStream() })
        assertEquals(listOf("Lina"), db.profiles().all().map { it.name })
        assertEquals("Sauvegarde ajoutée (1 profil, 0 son, 0 mot).", importFrom(backup) { json.byteInputStream() })
        assertEquals("Lina reste là", listOf("Sacha", "Lina"), db.profiles().all().sortedBy { it.createdAt }.map { it.name })
    }

    /** « Sauvegarde enregistrée. » n'est dit que si elle l'est ; et le fichier, peut-être lointain, ne fige pas l'écran. */
    @Test
    fun onlyAWrittenBackupIsAnnounced() = runBlocking {
        val screen = Thread.currentThread()
        val file = ByteArrayOutputStream()
        val said = exportTo(backup) {
            assertNotSame("pas sur le fil de l'écran", screen, Thread.currentThread())
            file
        }
        assertEquals("Sauvegarde enregistrée.", said)
        assertEquals("klemo-backup", JSONObject(file.toString()).getString("format"))
        assertEquals("Impossible d'enregistrer la sauvegarde.", exportTo(backup) { null })
        assertEquals("Impossible de lire ce fichier.", importFrom(backup) { null })
        assertEquals("Impossible d'importer ce fichier.", importFrom(backup) { throw IOException("réseau coupé") })
    }

    /** Une vidéo d'un gigaoctet touchée par erreur : refusée avant d'avoir rempli la mémoire. */
    @Test
    fun aHugeFileIsRefusedEarly() = runBlocking {
        var read = 0L
        val video = object : InputStream() {
            override fun read(): Int = 0
            override fun read(b: ByteArray, off: Int, len: Int): Int = len.also { read += it }
        }
        assertEquals("Ce fichier n'est pas une sauvegarde Klémo.", importFrom(backup) { video })
        assertTrue("lu : $read octets", read < MOST_BACKUP_BYTES + 100_000L)
    }

    /** Tablette éteinte en pleine écriture : les réglages repartent de zéro au lieu de fermer Klémo à chaque lancement. */
    @Test
    fun brokenSettingsStartAfresh() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.preferencesDataStoreFile("broken").apply { parentFile!!.mkdirs() }.writeBytes(ByteArray(64) { 0x7F })
        val key = intPreferencesKey("minutes")
        assertEquals(null, context.brokenStore.data.first()[key])
        context.brokenStore.edit { it[key] = 7 }
        assertEquals(7, context.brokenStore.data.first()[key])
    }

    /** Un fichier gardé avant la 0.25.0 ne dit rien des derniers jeux : ce qui est acquis le reste. */
    @Test
    fun aBackupFromBeforeTheFollowUpIsStillRead() = runBlocking {
        val pid = db.profiles().insert(ChildProfile(id = 42L, name = "Sacha", avatarId = "avatar_lapin", createdAt = 500L, unlockedUpToStep = 3))
        val skill = SkillProgress(pid, "ms", "compare", difficulty = 2, streak = 4)
        db.progress().upsertSkill(skill.copy(recent = "aaa"))
        val old = JSONObject(backup.exportJson("0.24.0", now = 10_000L)).apply {
            remove("games")
            val skills = getJSONArray("skills")
            for (i in 0 until skills.length()) for (key in listOf("recent", "successDays", "lastSuccessDay", "acquiredAt", "reviewStage")) skills.getJSONObject(i).remove(key)
        }

        db.profiles().deleteById(pid)
        backup.importJson(old.toString())
        assertEquals(listOf(skill.copy(profileId = db.profiles().all().single().id)), db.progress().allSkills())
        assertEquals(emptyList<PlayedGame>(), db.progress().allGames())
    }

    /** Un fichier gardé par des parents avant la 0.17.0 se restaure toujours ; il ne dit rien de la main de l'enfant. */
    @Test
    fun aBackupFromBeforeTheSkillsIsStillRead() = runBlocking {
        val pid = db.profiles().insert(ChildProfile(id = 42L, name = "Sacha", avatarId = "avatar_lapin", createdAt = 500L, unlockedUpToStep = 3))
        db.progress().upsertGrapheme(GraphemeProgress(pid, "m", successDays = 3, lastSuccessDay = 5, masteredAt = 9_000L))
        db.progress().upsertSkill(SkillProgress(pid, "ms", "compare", difficulty = 0))
        val old = JSONObject(backup.exportJson("0.16.1", now = 10_000L)).apply {
            remove("skills")
            getJSONArray("profiles").getJSONObject(0).remove("leftHanded")
        }.toString()

        db.profiles().deleteById(pid)
        backup.importJson(old)
        assertEquals("Sacha", db.profiles().all().single().name)
        assertFalse(db.profiles().all().single().leftHanded)
        assertEquals(1, db.progress().allGraphemes().size)
        assertEquals(emptyList<SkillProgress>(), db.progress().allSkills())
    }
}

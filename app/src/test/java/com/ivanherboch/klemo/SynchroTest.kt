package com.ivanherboch.klemo

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.LatelyAsked
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SpacedReview.DAY_MS
import com.ivanherboch.klemo.data.PlayedGame
import com.ivanherboch.klemo.data.SettingName
import com.ivanherboch.klemo.data.SkillProgress
import com.ivanherboch.klemo.data.sync.DataStoreSyncMemory
import com.ivanherboch.klemo.data.sync.GameStartedException
import com.ivanherboch.klemo.data.sync.OtherDevice
import com.ivanherboch.klemo.data.sync.PicturePacks
import com.ivanherboch.klemo.data.sync.PlayServicesAccess
import com.ivanherboch.klemo.data.sync.SameChild
import com.ivanherboch.klemo.data.sync.SharedChild
import com.ivanherboch.klemo.data.sync.SyncException
import com.ivanherboch.klemo.data.sync.SyncFile
import com.ivanherboch.klemo.data.sync.SyncLink
import com.ivanherboch.klemo.data.sync.SyncProblem
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.Verdict
import java.io.ByteArrayOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Les mêmes progrès sur tous les appareils d'une famille : rien ne se perd, rien ne compte deux fois, et l'enfant n'est jamais dérangé. */
@RunWith(AndroidJUnit4::class)
class SynchroTest {
    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private val drive = FakeDrive()
    private val opened = mutableListOf<FamilyDevice>()
    private fun device(name: String, version: String = "0.47.0", on: FakeDrive = drive) = FamilyDevice(name, on, scope, version).also { opened += it }

    @After
    fun close() {
        scope.cancel()
        opened.forEach { it.db.close() }
    }

    private suspend fun problemOf(device: FamilyDevice) = device.sync.state.first().problem

    // ---- Les progrès ----

    /** Un appareil neuf reçoit tout, et la suite se joue tantôt sur l'un, tantôt sur l'autre, comme sur un seul. */
    @Test
    fun deuxAppareilsQuiSeRelaientFontCommeUnSeul() = runBlocking {
        val phone = device("telephone")
        val tablet = device("tablette")
        val alone = device("seul", on = FakeDrive())
        val random = Random(1)
        val here = mapOf(phone to phone.child("Lina", T0), alone to alone.child("Lina", T0))
        phone.connect(T0 + 1)
        tablet.connect(T0 + 2)
        assertEquals(listOf("Lina"), tablet.names())
        val ids = here + (tablet to tablet.db.profiles().all().single().id)
        for (session in 1..40) {
            val player = if (random.nextBoolean()) phone else tablet
            val start = T0 + session * DAY_MS / 2
            player.meet(start)
            repeat(6) { game ->
                val at = start + (game + 1) * 60_000L
                val skill = SKILLS.random(random)
                val outcome = if (skill.isGesture) null else OUTCOMES.random(random)
                val sound = SOUNDS.random(random)
                for (device in listOf(player, alone)) device.plays(ids.getValue(device), skill, outcome, at, sound)
            }
            player.meet(start + 600_000L)
        }
        val end = T0 + 30 * DAY_MS
        for (device in listOf(phone, tablet, phone, alone)) device.meet(end)
        val expected = alone.knows().children.getValue(T0)
        for (device in listOf(phone, tablet)) {
            val child = device.knows().children.getValue(T0)
            assertEquals("${device.name} : savoir-faire", expected.skills, child.skills)
            assertEquals("${device.name} : sons", expected.sounds, child.sounds)
            assertEquals("${device.name} : journal", expected.games, child.games)
        }
    }

    /** Chacun de son côté, parfois plusieurs jours sans réseau : une fois tous passés, ils savent exactement la même chose, et aucun jeu n'a disparu. */
    @Test
    fun sansReseauToutSAdditionneEnsuite() = runBlocking {
        for (seed in 1..12) {
            val family = FakeDrive()
            val devices = List(3) { device("appareil$seed-$it", on = family) }
            val random = Random(seed)
            devices[0].child("Lina", T0)
            devices.forEach { it.connect(T0 + 1) }
            val played = HashMap<Skill, Int>()
            for (day in 1..12) {
                for ((index, device) in devices.withIndex()) {
                    device.online = random.nextInt(3) > 0
                    val start = T0 + day * DAY_MS + index * 7_200_000L
                    device.meet(start)
                    val id = device.db.profiles().all().single().id
                    repeat(random.nextInt(5)) { game ->
                        val skill = SKILLS.random(random)
                        played.merge(skill, 1, Int::plus)
                        device.plays(id, skill, if (skill.isGesture) null else OUTCOMES.random(random), start + (game + 1) * 60_000L, SOUNDS.random(random))
                    }
                    device.meet(start + 600_000L)
                }
            }
            val end = T0 + 20 * DAY_MS
            devices.forEach { it.online = true }
            repeat(3) { devices.forEach { it.meet(end) } }
            val first = devices[0].knows()
            for (other in devices.drop(1)) assertEquals("graine $seed, ${other.name}", first, other.knows())
            assertEquals("graine $seed", played.mapKeys { it.key.id }, first.children.getValue(T0).games.values.groupingBy { it.skillId }.eachCount())
            val sent = family.uploads
            devices.forEach { it.meet(end + 1) }
            assertEquals("graine $seed : plus rien à dire", sent, family.uploads)
        }
    }

    /** Deux jours de réussite sur l'un, un troisième sur l'autre, sans s'être vus : le son est acquis. */
    @Test
    fun lesJoursDeReussiteSAdditionnent() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.db.profiles().all().single().id }
        phone.plays(p, SKILLS.first(), Outcome.ALONE, T0 + DAY_MS, "m")
        phone.meet()
        tablet.meet(T0 + DAY_MS + 1)
        phone.plays(p, SKILLS.first(), Outcome.ALONE, T0 + 2 * DAY_MS, "m")
        tablet.plays(t, SKILLS.first(), Outcome.ALONE, T0 + 3 * DAY_MS, "m")
        phone.meet()
        tablet.meet()
        phone.meet(T0 + 3 * DAY_MS + 1)
        for (device in listOf(phone, tablet)) {
            val sound = device.db.progress().allGraphemes().single()
            assertEquals(3, sound.successDays)
            assertTrue("acquis sur ${device.name}", sound.masteredAt > 0L)
            assertEquals(3, device.db.progress().allSkills().single().successDays)
        }
    }

    /** Les derniers sons de l'étape, appris moitié ici, moitié là : l'étape suivante s'ouvre. */
    @Test
    fun uneEtapeFinieADeuxOuvreLaSuivante() = runBlocking {
        val (phone, tablet) = linked(SchoolLevel.CP)
        val sounds = Progression.stepOf(1).graphemeIds.toList()
        val half = sounds.size / 2
        for ((device, share) in listOf(phone to sounds.take(half), tablet to sounds.drop(half))) {
            val id = device.db.profiles().all().single().id
            for (day in 1..3) for (sound in share) device.plays(id, SKILLS.first(), Outcome.ALONE, T0 + day * DAY_MS + sounds.indexOf(sound) * 1_000L, sound, SchoolLevel.CP)
        }
        repeat(2) { listOf(phone, tablet).forEach { it.meet(T0 + 4 * DAY_MS) } }
        assertEquals(listOf(2, 2), listOf(phone, tablet).map { it.db.profiles().all().single().unlockedUpToStep })
    }

    /** Ce qui était acquis avant que le journal n'existe ne s'oublie pas parce que la tablette vient d'y jouer une fois. */
    @Test
    fun lesProgresDAvantLeJournalRestent() = runBlocking {
        val phone = device("telephone")
        val id = phone.child("Lina", T0)
        phone.db.progress().upsertSkill(SkillProgress(id, "ms", Skill.SHAPE.id, difficulty = 2, streak = 3, lastPlayedAt = T0 + 5, successDays = 4, lastSuccessDay = 3, acquiredAt = T0 + 4, reviewStage = 2))
        val tablet = device("tablette")
        val other = tablet.child("Lina", T0 + 100)
        tablet.plays(other, Skill.SHAPE, Outcome.ALONE, T0 + 9 * DAY_MS)
        phone.connect(T0 + 10 * DAY_MS)
        answering(tablet) { it.others.single().key }
        tablet.connect(T0 + 10 * DAY_MS)
        val row = tablet.db.progress().allSkills().single()
        assertEquals(T0 + 4, row.acquiredAt)
        assertEquals(T0 + 9 * DAY_MS, row.lastPlayedAt)
    }

    // ---- Les choix des parents ----

    @Test
    fun leDernierChoixDesParentsLEmporte() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.db.profiles().all().single().id }
        phone.db.profiles().edit(p, "Lina-Rose", "avatar_lapin", leftHanded = true)
        phone.line(SettingName.SCHOOL_LEVELS, p, "gs")
        phone.prefs.values[SettingName.PLAY_MINUTES] = 10
        phone.meet(T0 + 100)
        tablet.line(SettingName.SCHOOL_LEVELS, t, "cp")
        tablet.meet(T0 + 200)
        phone.meet(T0 + 300)
        for (device in listOf(phone, tablet)) {
            val child = device.db.profiles().all().single()
            assertEquals("Lina-Rose", child.name)
            assertTrue(child.leftHanded)
            assertEquals("${child.id}:cp", device.prefs.values[SettingName.SCHOOL_LEVELS])
            assertEquals(10, device.prefs.values[SettingName.PLAY_MINUTES])
        }
    }

    /** Une tablette neuve, aux réglages d'origine, n'efface pas ceux que les parents ont choisis sur le téléphone. */
    @Test
    fun lAppareilQuiArriveSuitLesReglagesDeLaFamille() = runBlocking {
        val phone = device("telephone")
        phone.child("Lina", T0)
        phone.prefs.values[SettingName.PLAY_MINUTES] = 10
        phone.connect(T0 + 1)
        val tablet = device("tablette")
        tablet.prefs.values[SettingName.PLAY_MINUTES] = 30
        tablet.prefs.values["sound_effects"] = false
        tablet.connect(T0 + DAY_MS)
        phone.meet(T0 + DAY_MS + 1)
        assertEquals(listOf(10, 10), listOf(phone, tablet).map { it.prefs.values[SettingName.PLAY_MINUTES] })
        assertEquals("le son suit aussi, depuis la 0.73", listOf<Any?>(false, false), listOf(phone, tablet).map { it.prefs.values[SettingName.SOUND_EFFECTS] })
    }

    @Test
    fun lesLeconsFaitesDesDeuxCotesRestentFaites() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.db.profiles().all().single().id }
        phone.prefs.values[SettingName.LESSONS_DONE] = "$p:SYLLABLES:1=0.1"
        tablet.prefs.values[SettingName.LESSONS_DONE] = "$t:SYLLABLES:1=2,$t:WORDS:1=0"
        phone.meet(T0 + 100)
        tablet.meet(T0 + 200)
        phone.meet(T0 + 300)
        assertEquals("$p:SYLLABLES:1=0.1.2,$p:WORDS:1=0", phone.prefs.values[SettingName.LESSONS_DONE])
        assertEquals("$t:SYLLABLES:1=0.1.2,$t:WORDS:1=0", tablet.prefs.values[SettingName.LESSONS_DONE].toString().split(",").sorted().joinToString(","))
    }

    /** Tout ce qui se règle passe d'un appareil à l'autre ; l'enfant qui joue, lui, reste celui de chaque appareil. */
    @Test
    fun tousLesReglagesDeLApplicationSuivent() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.onlyChild().id }
        phone.prefs.values += mapOf(SettingName.SOUND_EFFECTS to false, SettingName.HAPTICS to true, SettingName.KEEPS_HISTORY to true, SettingName.ACTIVE_PROFILE to p)
        phone.line(SettingName.ADVICE_SEEN, p, "up")
        phone.meet(T0 + 100)
        tablet.meet(T0 + 200)
        val shared = listOf(SettingName.SOUND_EFFECTS, SettingName.HAPTICS, SettingName.KEEPS_HISTORY, SettingName.ADVICE_SEEN)
        assertEquals(listOf<Any?>(false, true, true, "$t:up"), shared.map { tablet.prefs.values[it] })
        assertNull(tablet.prefs.values[SettingName.ACTIVE_PROFILE])
        tablet.prefs.values[SettingName.HAPTICS] = false
        tablet.line(SettingName.ADVICE_SEEN, t, "base")
        tablet.meet(T0 + 300)
        phone.meet(T0 + 400)
        assertEquals("le dernier choix", listOf<Any?>(false, false, true, "$p:base"), shared.map { phone.prefs.values[it] })
    }

    /** Une pause levée sur chaque appareil : deux, partout. Celles d'il y a plus d'une semaine s'oublient. */
    @Test
    fun lesPausesLeveesSAdditionnent() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.onlyChild().id }
        phone.line(SettingName.PAUSES_LIFTED, p, "$T0")
        phone.meet(T0 + 100)
        val later = T0 + 6 * DAY_MS
        tablet.line(SettingName.PAUSES_LIFTED, t, "$later")
        tablet.meet(later)
        phone.meet(later + 1)
        assertEquals("$p:$T0.$later", phone.prefs.values[SettingName.PAUSES_LIFTED])
        assertEquals("$t:$T0.$later", tablet.prefs.values[SettingName.PAUSES_LIFTED])
        val last = T0 + 8 * DAY_MS
        phone.line(SettingName.PAUSES_LIFTED, p, "$later.$last")
        phone.meet(last)
        tablet.meet(last + 1)
        assertEquals("$t:$later.$last", tablet.prefs.values[SettingName.PAUSES_LIFTED])
    }

    /** Une question posée sur un appareil est connue de l'autre : l'enfant ne l'y retrouve pas tout de suite. */
    @Test
    fun lesQuestionsPoseesSuivent() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.onlyChild().id }
        phone.line(SettingName.LATELY_ASKED, p, "a1.b2.c3")
        phone.meet(T0 + 100)
        tablet.line(SettingName.LATELY_ASKED, t, "d4.a1")
        tablet.meet(T0 + 200)
        phone.meet(T0 + 300)
        assertEquals("les dernières posées restent les plus récentes", "$p:b2.c3.d4.a1", phone.prefs.values[SettingName.LATELY_ASKED])
        assertEquals("$t:b2.c3.d4.a1", tablet.prefs.values[SettingName.LATELY_ASKED])
        phone.line(SettingName.LATELY_ASKED, p, List(LatelyAsked.MOST) { "q$it" }.joinToString("."))
        phone.meet(T0 + 400)
        tablet.meet(T0 + 500)
        assertEquals("sans grossir sans fin", LatelyAsked.MOST, tablet.prefs.values[SettingName.LATELY_ASKED].toString().split(".").size)
    }

    // ---- L'aide au développement ----

    /** Chacun juge ses sons sur son appareil : rien ne s'efface, le dernier avis l'emporte, et un avis retiré l'est partout. */
    @Test
    fun lesAvisDesBancsSAdditionnent() = runBlocking {
        val (phone, tablet) = linked()
        val bad = ItemReview(Verdict.BAD, "on entend « è »", setOf(Flaw.MISTAKE), print = 7)
        phone.sounds.update { mapOf("mot_chat" to bad, "lettre:a" to ItemReview(Verdict.GOOD, print = 1)) }
        tablet.drawings.update { mapOf("chat" to ItemReview(Verdict.GOOD)) }
        phone.meet(T0 + 100)
        tablet.sounds.update { mapOf("mot_chat" to ItemReview(Verdict.GOOD, print = 8)) }
        tablet.meet(T0 + 200)
        phone.meet(T0 + 300)
        for (device in listOf(phone, tablet)) {
            assertEquals(mapOf("mot_chat" to ItemReview(Verdict.GOOD, print = 8), "lettre:a" to ItemReview(Verdict.GOOD, print = 1)), device.sounds.reviews.value)
            assertEquals(mapOf("chat" to ItemReview(Verdict.GOOD)), device.drawings.reviews.value)
        }
        phone.sounds.update { it - "mot_chat" }
        phone.meet(T0 + 400)
        tablet.meet(T0 + 500)
        phone.meet(T0 + 600)
        for (device in listOf(phone, tablet)) assertEquals(setOf("lettre:a"), device.sounds.reviews.value.keys)
        tablet.sounds.update { it + ("mot_chat" to bad) }
        tablet.meet(T0 + 700)
        phone.meet(T0 + 800)
        assertEquals("jugé de nouveau", bad, phone.sounds.reviews.value["mot_chat"])
    }

    /** L'historique des jeux est le même partout, avec ses images et ce que les parents en disent. */
    @Test
    fun lHistoriqueDesJeuxSuit() = runBlocking {
        val (phone, tablet) = remembering()
        val (lina, there) = phone.onlyChild() to tablet.onlyChild()
        phone.remembers(lina, T0 + 100)
        phone.meet(T0 + 110)
        tablet.remembers(there, T0 + 120)
        tablet.meet(T0 + 130)
        phone.meet(T0 + 140)
        for (device in listOf(phone, tablet)) {
            val games = device.history.games(device.onlyChild())
            assertEquals(device.name, listOf(T0 + 120, T0 + 100), games.map { it.at })
            assertEquals(device.name, listOf("tablette", "tablette", "telephone", "telephone").zip(listOf(T0 + 120, T0 + 120, T0 + 100, T0 + 100)) { from, at -> "$from $at" }, games.flatMap { it.pictures }.map { it.readText().substringBeforeLast(" ") })
        }
        // Le jeu a été joué sur le téléphone ; l'adulte le signale sur la tablette.
        tablet.history.says(there, tablet.history.games(there).last().copy(review = ItemReview(flaws = setOf(Flaw.CONFUSING))), T0 + 150)
        tablet.history.games(there)
        tablet.meet(T0 + 160)
        phone.meet(T0 + 170)
        assertEquals(listOf(false, true), phone.history.games(lina).map { it.isFlagged })
        // Rien ne repart pour rien.
        tablet.meet(T0 + 180)
        drive.downloads = 0
        drive.uploads = 0
        repeat(2) { listOf(phone, tablet).forEach { it.meet(T0 + 200) } }
        assertEquals(0 to 0, drive.downloads to drive.uploads)
    }

    /** Éteint, l'historique n'écrit rien, ni ici ni dans le dossier commun. */
    @Test
    fun sansHistoriqueRienNePart() = runBlocking {
        val (phone, _) = linked()
        phone.remembers(phone.onlyChild(), T0 + 100)
        phone.meet(T0 + 110)
        assertEquals(setOf("klemo-telephone", "klemo-tablette"), drive.files.keys)
        assertEquals(emptyMap<Long, List<String>>(), SyncFile.read(drive.files.getValue("klemo-telephone").second, T0 + 200).history)
    }

    /** « Effacer l'historique » l'efface partout, même sur un appareil sans réseau ce jour-là, qui le croyait encore là. */
    @Test
    fun effacerLHistoriqueLEffacePartout() = runBlocking {
        val (phone, tablet) = remembering()
        phone.remembers(phone.onlyChild(), T0 + 100)
        phone.meet(T0 + 110)
        tablet.meet(T0 + 120)
        tablet.online = false
        tablet.remembers(tablet.onlyChild(), T0 + 130)
        phone.now = T0 + 140
        phone.history.clear()
        phone.meet(T0 + 150)
        assertEquals("ses images quittent le dossier commun", setOf("klemo-telephone", "klemo-tablette"), drive.files.keys)
        tablet.online = true
        tablet.meet(T0 + 160)
        phone.meet(T0 + 170)
        for (device in listOf(phone, tablet)) assertTrue(device.name, device.history.isEmpty())
        tablet.remembers(tablet.onlyChild(), T0 + 180)
        tablet.meet(T0 + 190)
        phone.meet(T0 + 200)
        assertEquals("ce qui se joue ensuite se garde", listOf(T0 + 180), phone.history.games(phone.onlyChild()).map { it.at })
    }

    /** Trente jours plus tard, un appareil resté dans un tiroir ne ramène rien ; et une image ne reste pas non plus dans le dossier commun. */
    @Test
    fun rienDeTropVieuxNeRevient() = runBlocking {
        val (phone, tablet) = remembering()
        phone.remembers(phone.onlyChild(), T0 + 100)
        phone.meet(T0 + 110)
        val later = T0 + 31 * DAY_MS
        tablet.meet(later)
        assertTrue(tablet.history.isEmpty())
        assertEquals(setOf("klemo-telephone", "klemo-tablette"), drive.files.keys)
    }

    /** Les images pèsent lourd : chacune ne part qu'une fois, et il n'en reste qu'un nombre raisonnable de paquets. */
    @Test
    fun lesImagesPartentParPaquets() = runBlocking {
        val (phone, tablet) = remembering()
        val lina = phone.onlyChild()
        fun packs() = drive.files.keys.filter { it.startsWith("images-klemo-telephone.") }
        val evenings = PicturePacks.MOST + 2
        for (evening in 1..evenings) {
            for (game in 1..2) phone.remembers(lina, T0 + evening * 1_000 + game)
            phone.meet(T0 + evening * 1_000 + 10)
        }
        assertEquals((3..evenings).map { "images-klemo-telephone.$T0.${T0 + it * 1_000 + 2}" }, packs().sorted())
        tablet.meet(T0 + 100_000)
        val games = tablet.history.games(tablet.onlyChild())
        assertEquals("tous les jeux arrivent", 2 * evenings, games.size)
        assertEquals("avec les dernières images", 2 * PicturePacks.MOST, games.count { it.pictures.size == 2 })

        // Retirer un appareil retire aussi ses images ; un enfant effacé ne laisse pas les siennes.
        tablet.remembers(tablet.onlyChild(), T0 + 100_001)
        tablet.meet(T0 + 100_002)
        phone.sync.retireNow(phone.link().devices.single().also { assertEquals("tablette", it.name) })
        assertEquals(emptyList<String>(), drive.files.keys.filter { "tablette" in it })
        phone.child("Sacha", T0 + 5)
        phone.db.profiles().deleteById(lina.id)
        phone.household.forget(T0)
        phone.meet(T0 + 100_003)
        assertEquals(listOf("klemo-telephone"), drive.files.keys.toList())
    }

    /** Si le réseau lâche pendant les images, les progrès sont déjà passés, rien n'inquiète les parents, et elles suivent la fois d'après. */
    @Test
    fun lesImagesNArretentPasLesProgres() = runBlocking {
        val (phone, tablet) = remembering()
        phone.remembers(phone.onlyChild(), T0 + 100)
        drive.breaksOn = "images-"
        phone.meet(T0 + 110)
        assertNull(problemOf(phone))
        drive.breaksOn = null
        phone.meet(T0 + 120)
        // Un paquet abîmé, puis un paquet qui voudrait écrire ailleurs.
        drive.put("images-klemo-casse.$T0.${T0 + 130}", ByteArray(50) { 7 })
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry("../../ailleurs.jpg"))
            zip.write(1)
        }
        drive.put("images-klemo-pirate.$T0.${T0 + 131}", bytes.toByteArray())
        drive.breaksOn = "images-"
        tablet.meet(T0 + 140)
        assertNull(problemOf(tablet))
        assertEquals("le jeu est là, sans son image", listOf(0), tablet.history.games(tablet.onlyChild()).map { it.pictures.size })
        drive.breaksOn = null
        tablet.meet(T0 + 150)
        assertNull(problemOf(tablet))
        assertEquals(listOf(2), tablet.history.games(tablet.onlyChild()).map { it.pictures.size })
        val cache = ApplicationProvider.getApplicationContext<Context>().cacheDir
        assertEquals(emptyList<String>(), cache.parentFile!!.walk().filter { it.name == "ailleurs.jpg" }.map { it.path }.toList())
    }

    // ---- La pause ----

    @Test
    fun laPauseSuitLEnfantDUnAppareilALAutre() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.db.profiles().all().single().id }
        val hour = 3_600_000L
        val rest = PlayTime(restFrom = T0 + hour, restUntil = T0 + 2 * hour)
        phone.prefs.times[p] = rest
        phone.meet(T0 + hour + 1)
        // Sans l'avoir vue, l'enfant joue encore deux minutes sur la tablette : la pause l'y rejoint quand même.
        tablet.prefs.times[t] = PlayTime(playedMs = 120_000L, lastAt = T0 + hour + 300_000L)
        tablet.meet(T0 + hour + 300_001L)
        assertEquals(rest, tablet.prefs.times[t])
        // Les parents réveillent Léo sur la tablette : il se réveille partout.
        val awake = PlayTime(lastAt = T0 + hour + 600_000L)
        tablet.prefs.times[t] = awake
        tablet.meet(T0 + hour + 600_001L)
        phone.meet(T0 + hour + 600_002L)
        assertEquals(awake, phone.prefs.times[p])
    }

    /** Une pause finie toute seule ne réveille pas Léo sur l'appareil où il vient de s'endormir. */
    @Test
    fun unePauseFinieNeLevePasLaSuivante() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.db.profiles().all().single().id }
        phone.prefs.times[p] = PlayTime(restFrom = T0 + 100, restUntil = T0 + 1_000)
        phone.meet(T0 + 101)
        tablet.meet(T0 + 102)
        val second = PlayTime(restFrom = T0 + 5_000, restUntil = T0 + 9_000)
        tablet.prefs.times[t] = second
        tablet.meet(T0 + 5_001)
        phone.prefs.times[p] = PlayTime()
        phone.meet(T0 + 6_000)
        tablet.meet(T0 + 6_001)
        assertEquals(second, phone.prefs.times[p])
        assertEquals(second, tablet.prefs.times[t])
    }

    /** Dix minutes sur le téléphone comptent dans le quart d'heure de la tablette. */
    @Test
    fun leTempsDejaJoueCompteAilleurs() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.db.profiles().all().single().id }
        phone.prefs.times[p] = PlayTime(playedMs = 600_000L, lastAt = T0 + 700_000L)
        phone.meet(T0 + 700_001L)
        tablet.meet(T0 + 700_002L)
        assertEquals(PlayTime(playedMs = 600_000L, lastAt = T0 + 700_000L), tablet.prefs.times[t])
    }

    /** Vingt minutes par jour, c'est tous appareils réunis, même pendant une pause ; et une pause levée par les parents rend la journée. */
    @Test
    fun laJourneeCompteAilleursAussi() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.db.profiles().all().single().id }
        val rest = PlayTime(restFrom = T0 + 700_000L, restUntil = T0 + 4_000_000L, todayMs = 600_000L, todayAt = T0 + 700_000L)
        phone.prefs.times[p] = rest
        phone.meet(T0 + 700_001L)
        tablet.meet(T0 + 700_002L)
        assertEquals(rest, tablet.prefs.times[t])
        val awake = PlayTime(lastAt = T0 + 900_000L, todayAt = T0 + 900_000L)
        tablet.prefs.times[t] = awake
        tablet.meet(T0 + 900_001L)
        phone.meet(T0 + 900_002L)
        assertEquals(awake, phone.prefs.times[p])
    }

    // ---- Les enfants ----

    /** Le même enfant, créé deux fois : les parents le disent, et ses progrès se réunissent sous le profil le plus ancien. */
    @Test
    fun lesParentsReunissentLeMemeEnfant() = runBlocking {
        val phone = device("telephone")
        val p = phone.child("Lina", T0)
        phone.plays(p, Skill.SHAPE, Outcome.ALONE, T0 + 1_000)
        phone.connect(T0 + 2_000)
        val tablet = device("tablette")
        val t = tablet.child("Lina", T0 - 500)
        tablet.db.profiles().setUnlockedStep(t, 3)
        tablet.prefs.values[SettingName.ACTIVE_PROFILE] = t
        tablet.plays(t, Skill.SHAPE, Outcome.ALONE, T0 + 3_000)
        tablet.plays(t, Skill.WEEK, Outcome.ALONE, T0 + 4_000)
        val asked = answering(tablet) { it.others.single().key }
        tablet.connect(T0 + 5_000)
        phone.meet(T0 + 6_000)
        tablet.meet(T0 + 7_000)
        assertEquals(listOf("Lina"), asked.map { it.mine.name })
        for ((device, id) in listOf(phone to p, tablet to t)) {
            val child = device.db.profiles().all().single()
            assertEquals("garde son numéro sur ${device.name}", id, child.id)
            assertEquals(T0 - 500, child.createdAt)
            assertEquals("la plus haute étape atteinte", 3, child.unlockedUpToStep)
            assertEquals(3, device.db.progress().allGames().size)
            assertEquals(listOf(Skill.SHAPE.id, Skill.WEEK.id).toSet(), device.db.progress().allSkills().map { it.skillId }.toSet())
        }
        assertEquals(phone.knows(), tablet.knows())
    }

    /** L'adulte touche encore « Se connecter » pendant que la question l'attend : elle reste, sinon l'échange attendrait une réponse que personne ne peut plus donner. */
    @Test
    fun uneQuestionResteJusquALaReponse() = runBlocking {
        val phone = device("telephone")
        phone.child("Lina", T0)
        phone.connect(T0 + 1)
        val tablet = device("tablette")
        tablet.child("Lina", T0 + 50)
        tablet.now = T0 + 100
        tablet.sync.connect()
        withTimeout(5_000) { tablet.sync.state.first { it.question != null } }
        tablet.sync.connect()
        assertNotNull(tablet.sync.state.first().question)
        tablet.sync.reply(null)
        withTimeout(5_000) { tablet.sync.state.first { it.link.joined && !it.working } }
        assertEquals(listOf("Lina", "Lina"), tablet.names())
        assertNull(tablet.sync.state.first().question)
    }

    /** Deux cousins du même prénom : les parents disent non, et ils restent deux. */
    @Test
    fun deuxCousinsDuMemePrenomRestentDeux() = runBlocking {
        val phone = device("telephone")
        phone.child("Sacha", T0)
        phone.connect(T0 + 1)
        val tablet = device("tablette")
        tablet.child("Sacha", T0 + 50)
        val asked = answering(tablet) { null }
        tablet.connect(T0 + 100)
        phone.meet(T0 + 200)
        assertEquals(1, asked.size)
        assertEquals(listOf("Sacha", "Sacha"), phone.names())
        assertEquals(listOf("Sacha", "Sacha"), tablet.names())
        tablet.meet(T0 + 300)
        assertEquals("la question ne revient pas", 1, asked.size)
    }

    /** Un enfant ajouté ensuite arrive tout seul sur l'autre appareil, sans question ; supprimé, il disparaît des deux. */
    @Test
    fun unEnfantAjouteOuSupprimeLEstPartout() = runBlocking {
        val (phone, tablet) = linked()
        val sacha = phone.child("Sacha", T0 + 500)
        phone.meet(T0 + 501)
        tablet.meet(T0 + 502)
        assertEquals(listOf("Lina", "Sacha"), tablet.names())
        val saved = phone.backup.exportJson("0.47.0")
        phone.profiles.delete(sacha, T0 + 550)
        phone.profiles.erase(sacha)
        phone.meet(T0 + 600)
        tablet.meet(T0 + 601)
        assertEquals(listOf("Lina"), tablet.names())
        // Effacé pour de bon : seule la sauvegarde le ramène, partout.
        tablet.backup.importJson(saved, now = T0 + 700)
        tablet.meet(T0 + 701)
        phone.meet(T0 + 702)
        assertEquals(listOf("Lina", "Sacha"), tablet.names())
        assertEquals(listOf("Lina", "Sacha"), phone.names())
    }

    // ---- Les versions ----

    /** Une leçon et une étape que l'ancienne version ne connaît pas la traversent sans s'abîmer. */
    @Test
    fun uneVersionAncienneTransmetCeQuElleNeConnaitPas() = runBlocking {
        val (new, old) = linked(SchoolLevel.CP)
        val id = new.db.profiles().all().single().id
        val future = SkillProgress(id, "ce1", "future.skill", difficulty = 2, streak = 1, lastPlayedAt = T0 + 5, recent = "a")
        new.db.progress().upsertSkill(future)
        new.db.progress().insertGames(listOf(PlayedGame(profileId = id, schoolLevel = "ce1", skillId = "future.skill", playedAt = T0 + 5, seconds = 9, outcome = "a")))
        new.line(SettingName.PROGRAMMES, id, "on:future.skill.shape")
        new.db.profiles().setUnlockedStep(id, 99)
        new.meet(T0 + 100)
        old.meet(T0 + 200)
        old.meet(T0 + 300)
        assertEquals("ce que l'ancienne sait faire", Progression.safeStep(99), old.db.profiles().all().single().unlockedUpToStep)
        val o = old.db.profiles().all().single().id
        old.plays(o, Skill.SHAPE, Outcome.ALONE, T0 + 400, level = SchoolLevel.CP)
        old.meet()
        // La nouvelle a tout perdu, et le retrouve chez l'ancienne.
        new.db.openHelper.writableDatabase.execSQL("DELETE FROM skill_progress")
        new.meet(T0 + 500)
        assertEquals(99, new.knows().children.getValue(T0).choices[SharedChild.STAGE]?.value?.toInt())
        assertTrue(new.db.progress().allSkills().any { it.copy(profileId = id) == future })
        assertEquals("$id:on:future.skill.shape", new.prefs.values[SettingName.PROGRAMMES])
        assertEquals(2, new.db.progress().allGames().size)
    }

    /** Un fichier que cette version ne sait pas lire : on le dit, on joue, et tout s'additionne après la mise à jour. */
    @Test
    fun unFormatTropRecentMetLesEchangesEnPauseSansRienPerdre() = runBlocking {
        val (phone, tablet) = linked()
        val t = tablet.db.profiles().all().single().id
        val file = drive.files.getValue("klemo-telephone").second
        val future = String(GZIPInputStream(file.inputStream()).readBytes()).replace("\"version\":1", "\"version\":2")
        drive.put("klemo-telephone", ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(future.toByteArray()) } }.toByteArray())
        tablet.plays(t, Skill.SHAPE, Outcome.ALONE, T0 + 1_000)
        tablet.meet()
        assertEquals(SyncProblem.TOO_OLD, problemOf(tablet))
        assertNotNull(tablet.sync.state.first().news)
        assertEquals(1, tablet.db.progress().allGames().size)
        // Il a des progrès que cet appareil n'a pas pu lire : il ne se retire pas.
        tablet.sync.retireNow(tablet.link().devices.single())
        assertEquals(listOf("telephone"), tablet.link().devices.map { it.name })
        assertTrue("klemo-telephone" in drive.files)
        // L'autre, plus récent, lit toujours l'ancien.
        phone.meet(T0 + 2_000)
        assertEquals(1, phone.db.progress().allGames().size)
        drive.put("klemo-telephone", file)
        tablet.meet(T0 + 3_000)
        assertEquals(null, problemOf(tablet))
    }

    @Test
    fun unAppareilPlusRecentAnnonceLaMiseAJour() = runBlocking {
        val phone = device("telephone", version = "0.48.0")
        phone.child("Lina", T0)
        phone.connect(T0 + 1)
        val tablet = device("tablette", version = "0.47.0")
        tablet.connect(T0 + 2)
        phone.meet(T0 + 3)
        assertEquals("0.48.0", tablet.settings.settings.value.updateAvailable)
        assertEquals("", phone.settings.settings.value.updateAvailable)
        assertEquals(listOf("telephone" to "0.48.0"), tablet.link().devices.map { it.name to it.version })
    }

    // ---- L'échange ----

    /** On ne télécharge que ce qui a changé, et on n'envoie rien si rien n'a bougé. */
    @Test
    fun rienNeVoyagePourRien() = runBlocking {
        val (phone, tablet) = linked()
        repeat(2) { listOf(phone, tablet).forEach { it.meet(T0 + 1_000) } }
        drive.downloads = 0
        drive.uploads = 0
        repeat(3) { listOf(phone, tablet).forEach { it.meet(T0 + 2_000 + it.hashCode() % 7) } }
        assertEquals(0 to 0, drive.downloads to drive.uploads)
    }

    /** Un fichier abîmé n'arrête pas les autres. */
    @Test
    fun unFichierAbimeNArretePasLesAutres() = runBlocking {
        val (phone, tablet) = linked()
        drive.put("klemo-casse", ByteArray(50) { 7 })
        drive.put("autre-chose", ByteArray(5))
        val p = phone.db.profiles().all().single().id
        phone.plays(p, Skill.SHAPE, Outcome.ALONE, T0 + 1_000)
        phone.meet()
        tablet.meet(T0 + 1_001)
        assertEquals(null, problemOf(tablet))
        assertEquals(1, tablet.db.progress().allGames().size)
    }

    @Test
    fun unJetonPerimeSeRenouvelleSansRienDemander() = runBlocking {
        val (phone, _) = linked()
        phone.stale = setOf("jeton-1")
        phone.meet(T0 + 1_000)
        assertEquals(listOf("jeton-1"), phone.google.forgotten)
        assertEquals(null, problemOf(phone))
        assertEquals(T0 + 1_000, phone.link().lastAt)
    }

    /** L'adulte répond à la question des heures plus tard : l'accord d'alors est périmé, et rien ne s'affiche. */
    @Test
    fun repondreLongtempsApresMarcheAussi() = runBlocking {
        val phone = device("telephone")
        phone.child("Lina", T0)
        phone.connect(T0 + 1)
        val tablet = device("tablette")
        tablet.child("Lina", T0 + 50)
        answering(tablet) { question ->
            tablet.stale = setOf("jeton-1")
            question.others.single().key
        }
        tablet.connect(T0 + 100)
        assertNull(problemOf(tablet))
        assertEquals(listOf("jeton-1"), tablet.google.forgotten)
        phone.meet(T0 + 200)
        assertEquals(phone.knows(), tablet.knows())
    }

    /** L'horloge de la tablette retarde d'une heure : ce que les parents y changent après coup l'emporte quand même. */
    @Test
    fun uneHorlogeEnRetardNAnnulePasLesChoix() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.db.profiles().all().single().id }
        phone.line(SettingName.SCHOOL_LEVELS, p, "gs")
        phone.meet(T0 + 7_200_000L)
        tablet.meet(T0 + 7_200_001L)
        tablet.line(SettingName.SCHOOL_LEVELS, t, "cp")
        tablet.meet(T0 + 3_600_000L)
        phone.meet(T0 + 7_200_002L)
        assertEquals("$p:cp", phone.prefs.values[SettingName.SCHOOL_LEVELS])
    }

    @Test
    fun chaquePanneSeDitSimplement() = runBlocking {
        val (phone, _) = linked()
        phone.online = false
        phone.meet(T0 + 1_000)
        assertEquals(SyncProblem.OFFLINE, problemOf(phone))
        assertNull("sans réseau, rien à demander aux parents", phone.sync.state.first().news)
        assertTrue("toujours connecté", phone.link().connected)
        phone.online = true
        phone.google.next = { throw SyncException(SyncProblem.RECONNECT) }
        phone.meet(T0 + 2_000)
        assertEquals(SyncProblem.RECONNECT, problemOf(phone))
        assertNotNull(phone.sync.state.first().news)
        phone.google.next = null
        phone.meet(T0 + 3_000)
        assertEquals(null, problemOf(phone))
    }

    /** Klémo pas encore déclaré chez Google : on l'apprend tout de suite, et rien d'autre ne change. */
    @Test
    fun tantQueKlemoNEstPasDeclareRienNeChange() = runBlocking {
        val phone = device("telephone")
        phone.child("Lina", T0)
        phone.google.next = { throw SyncException(SyncProblem.NOT_DECLARED, "Google 10") }
        phone.connect(T0 + 1)
        assertEquals(SyncProblem.NOT_DECLARED, problemOf(phone))
        assertFalse(phone.link().connected)
        assertTrue("on ne le propose plus comme si de rien n'était", phone.link().undeclared)
        assertEquals(listOf("Lina"), phone.names())
        // Une panne d'internet n'apprend rien de plus ; la déclaration faite, tout marche, et on l'oublie.
        phone.google.next = { throw SyncException(SyncProblem.OFFLINE) }
        phone.connect(T0 + 2)
        assertTrue(phone.link().undeclared)
        phone.google.next = null
        phone.connect(T0 + 3)
        assertEquals(null, problemOf(phone))
        assertTrue(phone.link().connected)
        assertFalse(phone.link().undeclared)
    }

    /** Ce qu'on règle pour un enfant le suit d'un appareil à l'autre, et ne touche pas à sa sœur. */
    @Test
    fun lesReglagesDeChaqueEnfantLeSuivent() = runBlocking {
        val (phone, tablet) = linked()
        val sacha = phone.child("Sacha", T0 + 50, SchoolLevel.CP)
        phone.line(SettingName.LETTER_STYLES, sacha, "cursive")
        phone.line(SettingName.PLAYS_MINUTES, sacha, "20")
        phone.meet(T0 + 100)
        tablet.meet(T0 + 200)
        val ids = tablet.db.profiles().all().associate { it.name to it.id }
        assertEquals("${ids["Sacha"]}:cursive", tablet.prefs.values[SettingName.LETTER_STYLES])
        assertEquals("${ids["Sacha"]}:20", tablet.prefs.values[SettingName.PLAYS_MINUTES])
        tablet.line(SettingName.LETTER_STYLES, ids.getValue("Lina"), "majuscule")
        tablet.prefs.values[SettingName.PLAYS_MINUTES] = "${ids["Sacha"]}:30"
        tablet.meet(T0 + 300)
        phone.meet(T0 + 400)
        assertEquals("$sacha:30", phone.prefs.values[SettingName.PLAYS_MINUTES])
        assertEquals(2, phone.prefs.values[SettingName.LETTER_STYLES].toString().split(",").size)
    }

    /** Ce qui arrive attend la fin du jeu en cours ; ce qui est déjà joué ici part sans attendre. */
    @Test
    fun unJeuCommenceNEstPasDerange() = runBlocking {
        val (phone, tablet) = linked()
        val (p, t) = listOf(phone, tablet).map { it.db.profiles().all().single().id }
        phone.plays(p, Skill.SHAPE, Outcome.ALONE, T0 + 1_000)
        phone.meet()
        tablet.sync.playing.value = true
        tablet.plays(t, Skill.WEEK, Outcome.ALONE, T0 + 1_500)
        val before = tablet.sync.received.value
        tablet.meet(T0 + 2_000)
        assertEquals("rien n'a bougé sous le jeu", listOf(Skill.WEEK.id), tablet.db.progress().allGames().map { it.skillId })
        phone.meet(T0 + 2_001)
        assertEquals("le jeu déjà fini est arrivé", 2, phone.db.progress().allGames().size)
        // Le jeu se ferme : l'échange se fait de lui-même.
        tablet.sync.playing.value = false
        withTimeout(10_000) { tablet.sync.received.first { it > before } }
        assertEquals(2, tablet.db.progress().allGames().size)
    }

    /** Un appareil si chargé qu'il ne voit passer ni le début ni la fin du jeu : ce qui attendait arrive quand même. */
    @Test
    fun unJeuFermeSurUnAppareilChargeEchangeQuandMeme() = runBlocking {
        val thread = Executors.newSingleThreadExecutor()
        val phone = device("telephone")
        val tablet = FamilyDevice("tablette", drive, CoroutineScope(thread.asCoroutineDispatcher() + scope.coroutineContext.job), "0.47.0").also { opened += it }
        val p = phone.child("Lina", T0)
        phone.connect(T0 + 1)
        tablet.connect(T0 + 2)
        phone.plays(p, Skill.SHAPE, Outcome.ALONE, T0 + 1_000)
        phone.meet()
        val before = tablet.sync.received.value
        val free = CountDownLatch(1)
        thread.execute { free.await() }
        tablet.sync.playing.value = true
        tablet.meet(T0 + 2_000)
        tablet.sync.playing.value = false
        free.countDown()
        withTimeout(10_000) { tablet.sync.received.first { it > before } }
        assertEquals(1, tablet.db.progress().allGames().size)
        thread.shutdown()
    }

    /** L'enfant touche « Jouer » pendant que l'addition s'écrit : elle s'annule tout entière. */
    @Test
    fun unJeuQuiCommencePendantLAdditionLAnnule() = runBlocking {
        val (phone, tablet) = linked()
        val p = phone.db.profiles().all().single().id
        phone.plays(p, Skill.SHAPE, Outcome.ALONE, T0 + 1_000)
        val before = tablet.knows()
        val thrown = runCatching { tablet.household.add(listOf(phone.knows()), T0 + 2_000, playing = { true }) }.exceptionOrNull()
        assertTrue("$thrown", thrown is GameStartedException)
        assertEquals(before, tablet.knows())
    }

    /** Arrêter garde tout ici, et l'autre appareil continue. Se reconnecter ne crée pas d'enfant en double. */
    @Test
    fun arreterPuisReprendre() = runBlocking {
        val (phone, tablet) = linked()
        tablet.sync.stop()
        withTimeout(10_000) { tablet.memory.link.first { !it.connected } }
        assertEquals(listOf("Lina"), tablet.names())
        val p = phone.db.profiles().all().single().id
        phone.plays(p, Skill.SHAPE, Outcome.ALONE, T0 + 1_000)
        phone.meet()
        tablet.meet(T0 + 2_000)
        assertEquals("plus rien n'arrive", 0, tablet.db.progress().allGames().size)
        tablet.connect(T0 + 3_000)
        assertEquals(listOf("Lina"), tablet.names())
        assertEquals(1, tablet.db.progress().allGames().size)
    }

    /** Une sauvegarde s'ajoute à ce que l'appareil sait ; l'importer deux fois ne compte pas double. */
    @Test
    fun uneSauvegardeSAjoute() = runBlocking {
        val phone = device("telephone")
        val p = phone.child("Lina", T0)
        phone.plays(p, Skill.SHAPE, Outcome.ALONE, T0 + 1_000, "m")
        phone.prefs.values[SettingName.PLAY_MINUTES] = 20
        phone.prefs.values[SettingName.REST_MINUTES] = 90
        val saved = phone.backup.exportJson("0.47.0")
        phone.plays(p, Skill.SHAPE, Outcome.ALONE, T0 + DAY_MS, "m")
        phone.child("Sacha", T0 + 5)
        val before = phone.knows()
        repeat(2) { phone.backup.importJson(saved, now = phone.now) }
        assertEquals(before, phone.knows())
        val tablet = device("tablette")
        tablet.child("Lina", T0 + 900)
        tablet.prefs.values[SettingName.REST_MINUTES] = 45
        val asked = mutableListOf<String>()
        tablet.backup.importJson(saved, now = T0 + 2 * DAY_MS) { asked += it.mine.name; it.others.single().key }
        assertEquals(listOf("Lina"), asked)
        assertEquals(listOf(T0), tablet.db.profiles().all().map { it.createdAt })
        assertEquals("un réglage jamais touché ici suit la sauvegarde, un réglage choisi ici reste", 20 to 45, tablet.prefs.values[SettingName.PLAY_MINUTES] to tablet.prefs.values[SettingName.REST_MINUTES])
        assertEquals(1, tablet.db.progress().allGames().size)
    }

    /** La vraie bibliothèque de Google, sur un appareil qui n'a pas ses services : une phrase claire, et rien d'autre ne change. */
    @Test
    fun sansServicesGoogleKlemoLeDit() = runBlocking {
        val google = PlayServicesAccess(ApplicationProvider.getApplicationContext())
        for (choose in listOf(true, false)) {
            val refusal = runCatching { withContext(Dispatchers.Default) { withTimeout(20_000) { google.ask("parent@exemple.fr", choose) } } }.exceptionOrNull()
            assertEquals("$refusal", SyncProblem.NO_GOOGLE, (refusal as? SyncException)?.problem)
        }
        assertNull("l'adulte est revenu en arrière", google.answer(null))
    }

    /** Ce que l'appareil retient vraiment, sur le disque : relu tel quel, et sans les progrès, qui sont dans la base. */
    @Test
    fun laMemoireDeLaSynchronisationSeRelit() = runBlocking {
        val (phone, _) = linked()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val memory = DataStoreSyncMemory(context)
        val link = SyncLink(connected = true, undeclared = true, account = "parent@exemple.fr", joined = true, lastAt = 7L, devices = listOf(OtherDevice("f", "Tablette « du salon »", "0.47.0", 5L)))
        memory.update { link }
        val total = phone.household.shared(T0 + 5).copy(gone = mapOf(5L to 3L, 9L to 0L))
        memory.remember(total, phone.memory.here())
        memory.setSeen(mapOf("id" to "abc"))
        val again = DataStoreSyncMemory(context)
        assertEquals(link, again.link.first())
        assertEquals(total.settings, again.known().settings)
        assertEquals(total.gone, again.known().gone)
        assertEquals(total.children.mapValues { it.value.choices }, again.known().children.mapValues { it.value.choices })
        assertEquals(phone.memory.here(), again.here())
        assertEquals(mapOf("id" to "abc"), again.seen())
        assertEquals("le même nom pour toujours", memory.fileName(), again.fileName())
        assertTrue(memory.fileName().startsWith("klemo-"))
        memory.update { SyncLink() }
        assertEquals(SyncLink(), again.link.first())
    }

    // ---- Petits outils ----

    /** Les mêmes, où les parents gardent l'historique des jeux. */
    private suspend fun remembering(): Pair<FamilyDevice, FamilyDevice> = linked().also { (phone, tablet) ->
        phone.prefs.values[SettingName.KEEPS_HISTORY] = true
        phone.meet(T0 + 10)
        tablet.meet(T0 + 20)
        assertTrue(tablet.history.isOn())
    }

    /** Un téléphone et une tablette déjà reliés, avec Lina. */
    private suspend fun linked(level: SchoolLevel = SchoolLevel.MOYENNE): Pair<FamilyDevice, FamilyDevice> {
        val phone = device("telephone")
        phone.child("Lina", T0, level)
        phone.connect(T0 + 1)
        val tablet = device("tablette")
        tablet.connect(T0 + 2)
        assertNotNull(tablet.db.profiles().all().singleOrNull())
        return phone to tablet
    }

    /** Les parents répondent aux questions de [device] ; rend celles qui ont été posées. */
    private fun answering(device: FamilyDevice, answer: (SameChild) -> Long?): List<SameChild> {
        val asked = mutableListOf<SameChild>()
        scope.launch {
            device.sync.state.collect { state ->
                val question = state.question ?: return@collect
                if (asked.lastOrNull() != question) asked += question
                device.sync.reply(answer(question))
            }
        }
        return asked
    }

    private companion object {
        const val T0 = 1_760_000_000_000L
        val SKILLS = listOf(Skill.SHAPE, Skill.WEEK, Skill.entries.first { it.isGesture }, Skill.DIGIT)
        val OUTCOMES = listOf(Outcome.ALONE, Outcome.ALONE, Outcome.ALONE, Outcome.HELPED, Outcome.SHOWN)
        val SOUNDS = listOf("a", "m", "l")
    }
}

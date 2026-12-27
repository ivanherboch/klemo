package com.ivanherboch.klemo

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SpacedReview.DAY_MS
import com.ivanherboch.klemo.data.sync.Choices
import com.ivanherboch.klemo.data.sync.SharedChild
import com.ivanherboch.klemo.data.sync.SyncProblem
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Un enfant supprimé par erreur revient avec tous ses progrès ; supprimé pour de bon, il ne revient nulle part. */
@RunWith(AndroidJUnit4::class)
class ProfilsSupprimesTest {
    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private val drive = FakeDrive()
    private val opened = mutableListOf<FamilyDevice>()
    private fun device(name: String, on: FakeDrive = drive) = FamilyDevice(name, on, scope).also { opened += it }

    @After
    fun close() {
        scope.cancel()
        opened.forEach { it.db.close() }
    }

    private suspend fun FamilyDevice.id(name: String) = db.profiles().all().single { it.name == name }.id
    private suspend fun FamilyDevice.delete(name: String, at: Long) = profiles.delete(id(name), at)
    private suspend fun FamilyDevice.recover(name: String) = profiles.recover(id(name))
    private suspend fun FamilyDevice.erase(name: String) = profiles.erase(id(name))
    private suspend fun FamilyDevice.gamesOf(name: String) = id(name).let { id -> db.progress().allGames().count { it.profileId == id } }

    /** Deux appareils reliés, qui connaissent Lina et Sacha. */
    private suspend fun family(on: FakeDrive = drive): Pair<FamilyDevice, FamilyDevice> {
        val phone = device("telephone", on)
        phone.child("Lina", T0)
        phone.child("Sacha", T0 + 10)
        val tablet = device("tablette", on)
        phone.connect(T0 + 100)
        tablet.connect(T0 + 200)
        assertEquals(listOf("Lina", "Sacha"), tablet.names())
        return phone to tablet
    }

    // ---- Un seul appareil ----

    @Test
    fun unProfilSupprimeAttendTrenteJours() = runBlocking {
        val phone = device("telephone")
        phone.child("Lina", T0)
        val sacha = phone.child("Sacha", T0 + 10)
        phone.plays(sacha, Skill.SHAPE, Outcome.ALONE, T0 + 1_000)
        phone.delete("Sacha", T0 + DAY_MS)
        assertEquals(listOf("Lina") to listOf("Sacha"), phone.names() to phone.deleted())
        assertEquals("ses progrès restent", 1, phone.gamesOf("Sacha"))
        assertEquals(30, phone.profiles.deleted.first().single().daysLeft(T0 + DAY_MS))
        assertEquals(1, phone.profiles.deleted.first().single().daysLeft(T0 + 31 * DAY_MS - 1))

        phone.household.tidy(T0 + 31 * DAY_MS - 1)
        phone.recover("Sacha")
        assertEquals(listOf("Lina", "Sacha") to emptyList<String>(), phone.names() to phone.deleted())
        assertEquals(sacha, phone.id("Sacha"))
        assertEquals(1, phone.gamesOf("Sacha"))

        phone.delete("Sacha", T0 + 2 * DAY_MS)
        phone.household.tidy(T0 + 32 * DAY_MS)
        assertEquals(listOf("Lina"), phone.db.profiles().all().map { it.name })
        assertEquals("rien ne traîne", 0, phone.db.progress().allGames().size)
    }

    /** Seul un profil déjà supprimé s'efface pour de bon : aucun raccourci ne saute l'étape où l'on peut revenir en arrière. */
    @Test
    fun onNEffaceQueCeQuiEstDejaSupprime() = runBlocking {
        val phone = device("telephone")
        phone.child("Lina", T0)
        phone.child("Sacha", T0 + 10)
        phone.erase("Sacha")
        assertEquals(listOf("Lina", "Sacha"), phone.names())
        phone.delete("Sacha", T0 + 100)
        phone.erase("Sacha")
        assertEquals(listOf("Lina"), phone.db.profiles().all().map { it.name })
    }

    /** Le fichier ne contient que ce que les parents voient ; et importer un ancien fichier ramène un enfant supprimé depuis. */
    @Test
    fun uneSauvegardeRameneUnEnfantSupprime() = runBlocking {
        val phone = device("telephone")
        phone.child("Lina", T0)
        val sacha = phone.child("Sacha", T0 + 10)
        phone.plays(sacha, Skill.SHAPE, Outcome.ALONE, T0 + 1_000)
        val before = phone.backup.exportJson("0.48.0")
        phone.plays(sacha, Skill.WEEK, Outcome.ALONE, T0 + 2_000)
        phone.delete("Sacha", T0 + 3_000)
        val after = phone.backup.exportJson("0.48.0")
        assertFalse("Sacha" in after || "\"shape\"" in after)
        phone.backup.importJson(after, now = T0 + 4_000)
        assertEquals("ce fichier ne parle pas de Sacha", listOf("Sacha"), phone.deleted())
        phone.backup.importJson(before, now = T0 + 5_000)
        assertEquals(listOf("Lina", "Sacha"), phone.names())
        assertEquals(sacha, phone.id("Sacha"))
        assertEquals("rien de ce qu'il a fait depuis ne manque", 2, phone.gamesOf("Sacha"))
    }

    // ---- Plusieurs appareils ----

    /** Supprimé sur le téléphone, récupéré sur la tablette : il revient partout, avec ce qu'il a fait des deux côtés. */
    @Test
    fun unEnfantSupprimeSeRecuperePartout() = runBlocking {
        val (phone, tablet) = family()
        phone.plays(phone.id("Sacha"), Skill.SHAPE, Outcome.ALONE, T0 + 1_000)
        // La tablette n'a pas encore appris la suppression : l'enfant y joue encore.
        tablet.plays(tablet.id("Sacha"), Skill.WEEK, Outcome.ALONE, T0 + 2_000)
        phone.delete("Sacha", T0 + 3_000)
        listOf(phone, tablet, phone).forEach { it.meet(T0 + 4_000) }
        for (device in listOf(phone, tablet)) assertEquals(listOf("Lina") to listOf("Sacha"), device.names() to device.deleted())

        tablet.recover("Sacha")
        listOf(tablet, phone).forEach { it.meet(T0 + 5_000) }
        for (device in listOf(phone, tablet)) {
            assertEquals(listOf("Lina", "Sacha") to emptyList<String>(), device.names() to device.deleted())
            assertEquals(2, device.gamesOf("Sacha"))
        }
        assertEquals(phone.knows(), tablet.knows())
        // Et il peut être supprimé de nouveau, même par un appareil dont l'horloge retarde.
        phone.delete("Sacha", T0 + 10)
        listOf(phone, tablet).forEach { it.meet(T0 + 6_000) }
        assertEquals(listOf("Sacha"), tablet.deleted())
    }

    @Test
    fun effacePourDeBonIlDisparaitPartout() = runBlocking {
        val (phone, tablet) = family()
        phone.delete("Sacha", T0 + 1_000)
        listOf(phone, tablet).forEach { it.meet(T0 + 2_000) }
        tablet.erase("Sacha")
        // Récupéré sans réseau sur le téléphone au même moment : effacer ne se rattrape pas, c'est ce que dit la question.
        phone.recover("Sacha")
        listOf(tablet, phone, tablet).forEach { it.meet(T0 + 3_000) }
        for (device in listOf(phone, tablet)) assertEquals(listOf("Lina"), device.db.profiles().all().map { it.name })
        assertEquals(phone.knows(), tablet.knows())
    }

    /** Un appareil resté éteint plus de trente jours n'efface pas l'enfant que l'autre a récupéré. */
    @Test
    fun unAppareilLongtempsEteintNEffacePasUnEnfantRecupere() = runBlocking {
        val (phone, tablet) = family()
        phone.delete("Sacha", T0 + 1_000)
        listOf(phone, tablet).forEach { it.meet(T0 + 2_000) }
        tablet.recover("Sacha")
        tablet.meet(T0 + 20 * DAY_MS)
        phone.household.tidy(T0 + 40 * DAY_MS)
        assertEquals("relié, il attend l'échange", listOf("Sacha"), phone.deleted())
        phone.meet(T0 + 40 * DAY_MS)
        assertEquals(listOf("Lina", "Sacha"), phone.names())
    }

    @Test
    fun apresTrenteJoursIlSEffacePartout() = runBlocking {
        val (phone, tablet) = family()
        phone.delete("Sacha", T0 + 1_000)
        listOf(phone, tablet).forEach { it.meet(T0 + 2_000) }
        listOf(phone, tablet).forEach { it.meet(T0 + 30 * DAY_MS) }
        assertEquals(listOf("Sacha"), tablet.deleted())
        listOf(tablet, phone).forEach { it.meet(T0 + 31 * DAY_MS) }
        for (device in listOf(phone, tablet)) assertEquals(listOf("Lina"), device.db.profiles().all().map { it.name })
    }

    /** La tablette, restée sur une version qui ne sait pas cacher un enfant, le laisse jouer : ses progrès ne s'effacent pas sous ses doigts. */
    @Test
    fun unEnfantQuiJoueEncoreNeSEffacePas() = runBlocking {
        val (phone, tablet) = family()
        phone.delete("Sacha", T0 + 1_000)
        tablet.plays(tablet.id("Sacha"), Skill.SHAPE, Outcome.ALONE, T0 + 20 * DAY_MS)
        listOf(tablet, phone).forEach { it.meet(T0 + 40 * DAY_MS) }
        assertEquals(listOf("Sacha"), phone.deleted())
        listOf(tablet, phone).forEach { it.meet(T0 + 50 * DAY_MS) }
        for (device in listOf(phone, tablet)) assertEquals(listOf("Lina"), device.db.profiles().all().map { it.name })
    }

    /** Chacun supprime, sans réseau, l'enfant que l'autre garde : Klémo n'en perd pas les deux, et les appareils sont d'accord sur celui qui revient. */
    @Test
    fun ilResteToujoursUnEnfant() = runBlocking {
        val (phone, tablet) = family()
        phone.delete("Sacha", T0 + 1_000)
        tablet.delete("Lina", T0 + 2_000)
        repeat(2) { listOf(phone, tablet).forEach { it.meet(T0 + 3_000) } }
        for (device in listOf(phone, tablet)) assertEquals(listOf("Lina") to listOf("Sacha"), device.names() to device.deleted())
        assertEquals(phone.knows(), tablet.knows())
    }

    /** Supprimé avant de relier l'appareil : cela ne regardait que lui, et l'enfant reste à la famille. */
    @Test
    fun uneSuppressionDAvantLaConnexionNeTouchePasLaFamille() = runBlocking {
        val phone = device("telephone")
        phone.child("Lina", T0)
        phone.child("Sacha", T0 + 10)
        phone.connect(T0 + 100)
        val copy = device("copie")
        copy.child("Lina", T0)
        copy.child("Sacha", T0 + 10)
        copy.delete("Sacha", T0 + 150)
        copy.connect(T0 + 200)
        phone.meet(T0 + 300)
        for (device in listOf(phone, copy)) assertEquals(listOf("Lina", "Sacha") to emptyList<String>(), device.names() to device.deleted())
    }

    /** « Est-ce le même enfant ? » ne propose jamais un enfant supprimé, ni d'un côté ni de l'autre. */
    @Test
    fun unEnfantSupprimeNeFaitPasPoserDeQuestion() = runBlocking {
        val phone = device("telephone")
        phone.child("Lina", T0)
        phone.child("Ancien", T0 + 10)
        phone.delete("Ancien", T0 + 50)
        phone.connect(T0 + 100)
        val tablet = device("tablette")
        tablet.child("Lina", T0)
        tablet.child("Essai", T0 + 20)
        tablet.connect(T0 + 200)
        assertNull(tablet.sync.state.first().question)
        assertEquals(listOf("Lina", "Essai") to listOf("Ancien"), tablet.names() to tablet.deleted())
    }

    /** Une version qui ne savait pas cacher un enfant supprimé transmet la suppression, et la suit après sa mise à jour, sans croire qu'on l'a récupéré. */
    @Test
    fun uneAncienneVersionTransmetLaSuppression() = runBlocking {
        val (phone, old) = family()
        phone.delete("Sacha", T0 + 1_000)
        phone.meet(T0 + 2_000)
        old.meet(T0 + 2_001)
        // Ce que la 0.47 en aurait fait : l'enfant est toujours là, et elle ne sait pas pourquoi l'autre en parle.
        val here = old.memory.here()
        old.recover("Sacha")
        old.memory.remember(old.memory.known(), Choices(here.children.mapValues { it.value - SharedChild.DELETED }, here.settings))
        old.plays(old.id("Sacha"), Skill.SHAPE, Outcome.ALONE, T0 + 3_000)
        old.meet(T0 + 4_000)
        assertEquals("sans attendre des nouvelles du téléphone", listOf("Sacha"), old.deleted())
        phone.meet(T0 + 4_001)
        assertEquals(listOf("Sacha"), phone.deleted())
        phone.recover("Sacha")
        phone.meet(T0 + 5_000)
        assertEquals("ce qu'il y a joué entre-temps est là", 1, phone.gamesOf("Sacha"))
    }

    /** Trois appareils suppriment et récupèrent au hasard, avec ou sans réseau : ils finissent toujours d'accord, avec au moins un enfant, sans rien perdre. */
    @Test
    fun auHasardIlsFinissentDAccord() = runBlocking {
        for (seed in 1..15) {
            val random = Random(seed)
            val family = FakeDrive()
            val devices = List(3) { device("appareil$seed-$it", family) }
            for ((index, name) in NAMES.withIndex()) devices[0].child(name, T0 + index)
            devices.forEach { it.connect(T0 + 100) }
            var played = 0
            for (step in 1..40) {
                val device = devices.random(random)
                val now = T0 + step * 3_600_000L
                device.online = random.nextInt(3) > 0
                val name = NAMES.random(random)
                when {
                    name in device.deleted() -> device.recover(name)
                    device.names().size > 1 -> device.delete(name, now)
                }
                device.names().random(random).let { device.plays(device.id(it), Skill.SHAPE, Outcome.ALONE, now + 1) }
                played++
                device.meet(now + 2)
            }
            devices.forEach { it.online = true }
            repeat(3) { devices.forEach { it.meet(T0 + 5 * DAY_MS) } }
            assertTrue("graine $seed", devices[0].names().isNotEmpty())
            for (other in devices.drop(1)) {
                assertEquals("graine $seed", devices[0].knows(), other.knows())
                assertEquals("graine $seed", devices[0].names() to devices[0].deleted(), other.names() to other.deleted())
            }
            assertEquals("graine $seed", NAMES.toSet(), (devices[0].names() + devices[0].deleted()).toSet())
            assertEquals("graine $seed", played, devices[0].db.progress().allGames().size)
            val sent = family.uploads
            devices.forEach { it.meet(T0 + 5 * DAY_MS + 1) }
            assertEquals("graine $seed : plus rien à dire", sent, family.uploads)
        }
    }

    // ---- Les appareils ----

    /** L'appareil retiré quitte la liste partout ; ce qu'il avait déposé sans que personne ne l'ait encore lu n'est pas perdu. */
    @Test
    fun retirerUnAppareilGardeSesProgres() = runBlocking {
        val (phone, tablet) = family()
        val third = device("ancienne")
        third.connect(T0 + 300)
        phone.meet(T0 + 400)
        tablet.meet(T0 + 401)
        third.plays(third.id("Lina"), Skill.SHAPE, Outcome.ALONE, T0 + 500)
        third.meet(T0 + 501)
        val old = phone.link().devices.single { it.name == "ancienne" }
        phone.now = T0 + 600
        phone.sync.retireNow(old)
        assertEquals(listOf("tablette"), phone.link().devices.map { it.name })
        assertEquals(1, phone.gamesOf("Lina"))
        tablet.meet(T0 + 700)
        assertEquals(listOf("telephone"), tablet.link().devices.map { it.name })
        assertEquals(1, tablet.gamesOf("Lina"))
        phone.meet(T0 + 701)
        tablet.sync.retireNow(old)
        assertNull("déjà retiré par le téléphone", tablet.sync.state.first().problem)
        assertEquals("il ne revient pas tout seul", listOf("tablette"), phone.link().devices.map { it.name })

        // Il servait encore : il revient à sa prochaine ouverture, sans rien compter deux fois.
        third.meet(T0 + 800)
        phone.meet(T0 + 801)
        assertEquals(setOf("tablette", "ancienne"), phone.link().devices.map { it.name }.toSet())
        assertEquals(1, phone.gamesOf("Lina"))
        assertEquals(phone.knows(), third.knows())
    }

    /** Sans réseau, rien n'est retiré à moitié : l'appareil reste dans la liste, et la carte dit pourquoi. */
    @Test
    fun retirerSansReseauNeChangeRien() = runBlocking {
        val (phone, tablet) = family()
        phone.meet(T0 + 300)
        phone.online = false
        phone.sync.retireNow(phone.link().devices.single())
        assertEquals(SyncProblem.OFFLINE, phone.sync.state.first().problem)
        assertEquals(1, phone.link().devices.size)
        assertEquals(2, drive.files.size)
        assertEquals("telephone", phone.sync.state.first().device)
        assertEquals("tablette", tablet.sync.state.first().device)
    }

    private companion object {
        const val T0 = 1_767_225_600_000L
        val NAMES = listOf("Lina", "Sacha", "Tom")
    }
}

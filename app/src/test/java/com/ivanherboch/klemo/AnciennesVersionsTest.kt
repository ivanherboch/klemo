package com.ivanherboch.klemo

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SpacedReview.DAY_MS
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.PlayedGame
import com.ivanherboch.klemo.data.SettingName
import com.ivanherboch.klemo.data.SkillProgress
import com.ivanherboch.klemo.data.WordProgress
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.Verdict
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Une famille ne met pas tous ses appareils à jour le même jour. Depuis la 0.47, chaque version doit donc rester lisible par les précédentes, et lire leurs fichiers :
 * mettre à jour est un conseil, jamais une condition pour partager. Rien ne se publie si un de ces tests échoue ; ce qu'il faut faire alors est dans
 * `docs/synchronisation.md`.
 */
@RunWith(AndroidJUnit4::class)
class AnciennesVersionsTest {
    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private val drive = FakeDrive()
    private val opened = mutableListOf<FamilyDevice>()
    private fun device(name: String) = FamilyDevice(name, drive, scope).also { opened += it }
    private fun fileOf(device: FamilyDevice) = drive.files.getValue("klemo-${device.name}").second

    /** Le fichier de la famille de [lives], écrit par l'application de cette version-là. Dans celui de la 0.48.0, un quatrième enfant, Tom, vient d'être supprimé ;
     * dans celui de la 0.73.0, tout se partage ([sharesAll]). */
    private fun writtenBy(version: String) = javaClass.getResourceAsStream("/synchro/famille-$version.gz")!!.readBytes()

    @After
    fun close() {
        scope.cancel()
        opened.forEach { it.db.close() }
    }

    /** La même famille, écrite par la 0.47.1 puis par cette version : la 0.47 y comprend exactement la même chose. */
    @Test
    fun la047ComprendLeFichierDAujourdhui() = runBlocking {
        val today = device("famille")
        today.lives()
        assertSameFor047(Klemo047.read(writtenBy("0.47.1")), Klemo047.read(fileOf(today)))
    }

    /** Depuis la 0.52, chaque enfant a ses réglages, plus nombreux depuis la 0.54 : la 0.47 les transmet sans les comprendre, et garde ceux de la famille. */
    @Test
    fun la047NEstPasTroubleeParLesReglagesDeChaqueEnfant() = runBlocking {
        val today = device("famille")
        today.lives()
        today.setsEachChild()
        assertSameFor047(Klemo047.read(writtenBy("0.47.1")), Klemo047.read(fileOf(today)))
    }

    /** Depuis la 0.73, tout se partage : la 0.47 n'en voit rien, et lit toujours ce qu'elle lisait. */
    @Test
    fun la047NEstPasTroubleeParToutCeQuiSePartage() = runBlocking {
        val today = device("famille")
        today.lives()
        today.sharesAll()
        assertSameFor047(Klemo047.read(writtenBy("0.47.1")), Klemo047.read(fileOf(today)))
    }

    /** Ce que la 0.73 a écrit se relit en entier : réglages de l'application, avis des bancs et historique des jeux. */
    @Test
    fun toutCeQueLa073PartageSeRelit() = runBlocking {
        drive.put("klemo-famille", writtenBy("0.73.0"))
        val today = device("neuf")
        today.connect(T0 + 6 * DAY_MS)
        val (lina, sacha) = listOf("Lina", "Sacha").map { name -> today.db.profiles().all().first { it.name == name } }
        assertEquals(EVERYWHERE, today.prefs.values.filterKeys { it in EVERYWHERE })
        assertEquals("${sacha.id}:up", today.prefs.values[SettingName.ADVICE_SEEN])
        assertEquals("${lina.id}:${T0 + 4 * DAY_MS}", today.prefs.values[SettingName.PAUSES_LIFTED])
        assertEquals("${lina.id}:1k.zz9", today.prefs.values[SettingName.LATELY_ASKED])
        assertEquals(JUDGED, today.sounds.reviews.value)
        assertEquals(JUDGED.keys, today.drawings.reviews.value.keys)
        assertEquals(listOf(T0 + 4 * DAY_MS + 1), today.history.games(lina).map { it.at })
    }

    /** Ne pas la changer non plus : le fichier de la 0.73 raconte la même. */
    private suspend fun FamilyDevice.sharesAll() {
        val (lina, sacha) = listOf("Lina", "Sacha").map { name -> db.profiles().all().first { it.name == name } }
        prefs.values += EVERYWHERE
        prefs.values[SettingName.ADVICE_SEEN] = "${sacha.id}:up"
        prefs.values[SettingName.PAUSES_LIFTED] = "${lina.id}:${T0 + 4 * DAY_MS}"
        prefs.values[SettingName.LATELY_ASKED] = "${lina.id}:1k.zz9"
        sounds.update { JUDGED }
        drawings.update { JUDGED }
        remembers(lina, T0 + 4 * DAY_MS + 1)
        meet(T0 + 5 * DAY_MS)
    }

    /** Ceux que la 0.52 a écrits se relisent, enfant par enfant. */
    @Test
    fun chaqueEnfantRetrouveSesReglages() = runBlocking {
        drive.put("klemo-famille", writtenBy("0.52.0"))
        val today = device("neuf")
        today.connect(T0 + 6 * DAY_MS)
        val id = today.db.profiles().all().associate { it.name to it.id }
        for ((name, his, hers) in EACH_CHILD) assertEquals(name, setOf("${id["Sacha"]}:$his", "${id["Lina"]}:$hers"), today.prefs.values[name].toString().split(",").toSet())
    }

    /** Les réglages de la 0.54 passent d'un appareil à l'autre. */
    @Test
    fun leRythmeDeChaqueEnfantSePartage() = runBlocking {
        device("famille").run { lives(); setsEachChild() }
        val other = device("neuf")
        other.connect(T0 + 6 * DAY_MS)
        val id = other.db.profiles().all().associate { it.name to it.id }
        for ((name, his, hers) in PACE) assertEquals(name, setOf("${id["Sacha"]}:$his", "${id["Lina"]}:$hers"), other.prefs.values[name].toString().split(",").toSet())
    }

    private suspend fun FamilyDevice.setsEachChild() {
        val (lina, sacha) = listOf("Lina", "Sacha").map { name -> db.profiles().all().first { it.name == name }.id }
        for ((name, his, hers) in EACH_CHILD + PACE) prefs.values[name] = "$sacha:$his,$lina:$hers"
        meet(T0 + 5 * DAY_MS)
    }

    /** Un appareil d'aujourd'hui relit les fichiers d'hier en entier, et les transmet sans rien perdre. */
    @Test
    fun aucunFichierDHierNePerdRien() = runBlocking {
        for ((version, deleted) in mapOf("0.47.1" to emptyList(), "0.48.0" to listOf("Tom"), "0.52.0" to emptyList(), "0.73.0" to emptyList())) {
            drive.files.clear()
            drive.put("klemo-famille", writtenBy(version))
            val today = device("neuf-$version")
            // Après le plus récent de ces fichiers : une date à venir serait ramenée à aujourd'hui.
            today.connect(T0 + 6 * DAY_MS)
            assertNull(version, today.sync.state.first().problem)
            assertEquals(version, listOf("Lina", "Sacha"), today.names())
            assertEquals(version, deleted, today.deleted())
            assertSameFor047(Klemo047.read(writtenBy(version)), Klemo047.read(fileOf(today)))
        }
    }

    /** Tout ce que la 0.47 lisait est là, à l'identique. Un choix qu'elle ne connaît pas peut s'y ajouter. */
    private fun assertSameFor047(then: Klemo047.Read, now: Klemo047.Read) {
        assertEquals("les enfants", then.choices.keys, now.choices.keys)
        for ((child, choices) in then.choices) assertEquals("les choix de l'enfant $child", choices, now.choices.getValue(child).filterKeys { it in choices })
        assertEquals("les réglages", then.settings, now.settings.filterKeys { it in then.settings })
        assertEquals("les profils disparus", then.gone, now.gone)
        assertEquals("le début du journal", then.since, now.since)
        for ((kind, rows) in then.rows) assertEquals(kind, rows, now.rows.getValue(kind))
    }

    /** Une famille qui se sert de tout ce que la 0.47 savait partager. Ne pas la changer : les fichiers d'hier racontent la même. */
    private suspend fun FamilyDevice.lives() {
        val lina = child("Lina", T0)
        val sacha = child("Sacha", T0 + 10, SchoolLevel.CP)
        val essai = child("Essai", T0 + 20)
        connect(T0 + 100)
        db.profiles().edit(sacha, "Sacha", "avatar_lapin", leftHanded = true)
        db.profiles().setUnlockedStep(sacha, 3)
        val progress = db.progress()
        progress.upsertSkill(
            SkillProgress(
                lina, "ms", "shape", difficulty = 2, streak = 3, stumbles = 1, lastPlayedAt = T0 + DAY_MS, recent = "sha", successDays = 3, lastSuccessDay = 20_371,
                acquiredAt = T0 + DAY_MS, reviewStage = 2,
            ),
        )
        progress.upsertSkill(SkillProgress(sacha, "cp", "week", lastPlayedAt = T0 + DAY_MS + 1_000, recent = "s"))
        progress.upsertGrapheme(
            GraphemeProgress(
                sacha, "m", successDays = 2, lastSuccessDay = 20_371, masteredAt = T0 + DAY_MS, srsStage = 1, nextReviewAt = T0 + 4 * DAY_MS, lastReviewedAt = T0 + DAY_MS,
            ),
        )
        progress.insertWords(listOf(WordProgress(sacha, "lama", readCount = 2, lastReadAt = T0 + DAY_MS)))
        progress.insertGames(
            listOf(
                PlayedGame(profileId = lina, schoolLevel = "ms", skillId = "shape", playedAt = T0 + DAY_MS, seconds = 20, outcome = "a"),
                PlayedGame(profileId = lina, schoolLevel = "ms", skillId = "digit", playedAt = T0 + 2 * DAY_MS, seconds = 31, outcome = "h", item = "6", mistaken = "9"),
                PlayedGame(profileId = sacha, schoolLevel = "cp", skillId = "week", playedAt = T0 + DAY_MS + 1_000, seconds = 12),
            ),
        )
        prefs.values += mapOf(
            SettingName.PROGRAMMES to "$lina:on:shape.week,$sacha:off:digit",
            SettingName.LESSONS_DONE to "$sacha:SYLLABLES:1=0.2,$sacha:WORDS:1=0",
            SettingName.LETTER_STYLE to "CURSIVE",
            SettingName.SPEECH_RATE to 0.85f,
            SettingName.SESSION_MINUTES to 10,
            SettingName.PLAY_MINUTES to 20,
            SettingName.REST_MINUTES to 60,
        )
        val evening = T0 + 2 * DAY_MS
        prefs.times[lina] = PlayTime(playedMs = 600_000L, lastAt = evening)
        prefs.times[sacha] = PlayTime(playedMs = 1_200_000L, lastAt = evening, restFrom = evening, restUntil = evening + 3_600_000L)
        profiles.delete(essai, evening)
        profiles.erase(essai)
        meet(evening + 1_000)
    }

    private companion object {
        const val T0 = 1_760_000_000_000L

        val EVERYWHERE = mapOf(SettingName.SOUND_EFFECTS to false, SettingName.HAPTICS to true, SettingName.KEEPS_HISTORY to true)
        val JUDGED = mapOf("chat" to ItemReview(Verdict.BAD, "on dirait un lapin", setOf(Flaw.MISTAKE), print = 12), "lune" to ItemReview(Verdict.GOOD, print = 3))

        /** Ce qui se règle pour chaque enfant : pour Sacha, puis pour Lina. */
        val EACH_CHILD = listOf(
            Triple(SettingName.LETTER_STYLES, "cursive", "script"), Triple(SettingName.SPEECH_RATES, "0.85", "1.15"), Triple(SettingName.SESSIONS_MINUTES, "10", "5"),
            Triple(SettingName.PLAYS_MINUTES, "30", "10"), Triple(SettingName.RESTS_MINUTES, "60", "120"),
        )

        /** Depuis la 0.54 : le confort de lecture, et répondre sans attendre. */
        val PACE = listOf(Triple(SettingName.READING_COMFORTS, "true", "false"), Triple(SettingName.FAST_MODES, "false", "true"))
    }
}

package com.ivanherboch.klemo

import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.KlemoDatabase
import com.ivanherboch.klemo.data.PlayedGame
import com.ivanherboch.klemo.data.RoomProfileRepository
import com.ivanherboch.klemo.data.RoomProgressRepository
import com.ivanherboch.klemo.data.SettingName
import com.ivanherboch.klemo.data.SettingsBackup
import com.ivanherboch.klemo.data.UserBackup
import com.ivanherboch.klemo.data.skillsFor
import com.ivanherboch.klemo.data.sync.Choices
import com.ivanherboch.klemo.data.sync.CommonFile
import com.ivanherboch.klemo.data.sync.CommonFolder
import com.ivanherboch.klemo.data.sync.GoogleAccess
import com.ivanherboch.klemo.data.sync.Household
import com.ivanherboch.klemo.data.sync.Permission
import com.ivanherboch.klemo.data.sync.PicturePacks
import com.ivanherboch.klemo.data.sync.Shared
import com.ivanherboch.klemo.data.sync.SharedChild
import com.ivanherboch.klemo.data.sync.StaleTokenException
import com.ivanherboch.klemo.data.sync.Sync
import com.ivanherboch.klemo.data.sync.SyncLink
import com.ivanherboch.klemo.data.sync.SyncMemory
import com.ivanherboch.klemo.data.toProgress
import com.ivanherboch.klemo.data.toState
import com.ivanherboch.klemo.review.SharedReviews
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout

/** Le dossier commun d'une famille, en mémoire. Il compte ce qui voyage. */
internal class FakeDrive {
    val files = LinkedHashMap<String, Pair<CommonFile, ByteArray>>()
    var clock = 0L
    var downloads = 0

    /** Le réseau lâche dès qu'il s'agit d'un fichier dont le nom commence ainsi. */
    var breaksOn: String? = null
    private fun carry(name: String) {
        if (breaksOn?.let(name::startsWith) == true) throw IOException("coupé")
    }
    var uploads = 0

    fun folder(online: () -> Boolean, stale: (String) -> Boolean, token: String) = object : CommonFolder {
        private fun reach() {
            if (!online()) throw IOException("avion")
            if (stale(token)) throw StaleTokenException()
        }

        override suspend fun list(): List<CommonFile> = reach().let { files.values.map { it.first } }
        override suspend fun read(file: CommonFile): ByteArray = reach().let { carry(file.name); downloads++; files.getValue(file.name).second }
        override suspend fun write(name: String, old: CommonFile?, bytes: ByteArray) {
            reach()
            carry(name)
            uploads++
            put(name, bytes)
        }
        override suspend fun delete(id: String) {
            reach()
            if (!files.values.removeAll { it.first.id == id }) throw IOException("404")
        }
        override suspend fun owner(): String? = reach().let { "parent@exemple.fr" }
    }

    fun put(name: String, bytes: ByteArray) {
        val print = MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }
        files[name] = CommonFile("id-$name", name, print, clock) to bytes
    }
}

/** Google, qui dit toujours oui. */
internal class FakeGoogle : GoogleAccess {
    /** Ce que répond Google à la prochaine demande, à la place de oui. */
    var next: (() -> Permission)? = null
    var token = "jeton-1"
    val forgotten = mutableListOf<String>()
    val asked = AtomicInteger()
    override suspend fun ask(account: String?, choose: Boolean): Permission {
        asked.incrementAndGet()
        return next?.invoke() ?: Permission.Granted(token)
    }
    override fun answer(data: Intent?): Permission.Granted? = data?.let { Permission.Granted(token) }
    override suspend fun forget(token: String) {
        forgotten += token
        this.token = "jeton-${forgotten.size + 1}"
    }
}

internal class FakeSyncMemory(private val file: String) : SyncMemory {
    override val link = MutableStateFlow(SyncLink())
    private var known = Shared()
    private var here = Choices()
    private var seen = emptyMap<String, String>()
    override suspend fun update(change: (SyncLink) -> SyncLink) { link.value = change(link.value) }
    override suspend fun known(): Shared = known
    override suspend fun here(): Choices = here
    override suspend fun remember(total: Shared, here: Choices) {
        // Seuls les choix se retiennent : les progrès sont dans la base.
        known = Shared(total.children.mapValues { SharedChild(it.value.choices) }, total.settings, total.gone)
        this.here = here
    }
    override suspend fun seen(): Map<String, String> = seen
    override suspend fun setSeen(files: Map<String, String>) { seen = files }
    override suspend fun fileName(): String = file
}

/** Les réglages d'un appareil : les vrais sont communs à tout le processus des tests. */
internal class FakeSettingsBackup : SettingsBackup {
    val values = LinkedHashMap<String, Any>()
    val times = LinkedHashMap<Long, PlayTime>()
    override suspend fun snapshot(): Map<String, Any> = values.toMap()
    override suspend fun playTimes(): Map<Long, PlayTime> = times.toMap()
    override suspend fun restore(values: Map<String, Any>, playTimes: Map<Long, PlayTime>) {
        this.values += values
        times.clear()
        times += playTimes
    }
}

/** Un téléphone ou une tablette, avec sa propre base et ses réglages, relié ou non au dossier commun [drive]. */
internal class FamilyDevice(val name: String, private val drive: FakeDrive, scope: CoroutineScope, version: String = "0.48.0") {
    val db: KlemoDatabase = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), KlemoDatabase::class.java).allowMainThreadQueries().build()
    val prefs = FakeSettingsBackup()
    val settings = FakeSettings()
    val memory = FakeSyncMemory("klemo-$name")
    val sounds = FakeReviewStore()
    val drawings = FakeReviewStore()
    val history: GameHistory = GameHistory(
        File(ApplicationProvider.getApplicationContext<Context>().cacheDir, "historique-$name-${System.nanoTime()}"), scope,
        enabled = { prefs.values[SettingName.KEEPS_HISTORY] == true }, onCleared = { household.forgetHistory(now) },
    ) { household.content() }
    val household: Household = Household(db, prefs, memory, SharedReviews { mapOf("reviews_clara" to sounds, "reviews_dessins" to drawings) }, history)
    val backup = UserBackup(household)
    val google = FakeGoogle()
    val profiles = RoomProfileRepository(db, onErased = { household.forget(it.createdAt) })
    private val progress = RoomProgressRepository(db)
    var online = true
    var stale = emptySet<String>()
    var now = 0L
    val sync = Sync(household, memory, google, settings, name, version, scope, clockMs = { now }, pictures = PicturePacks({ db.profiles().all() }, history), folder = { drive.folder({ online }, { it in stale }, it) })

    suspend fun child(name: String, createdAt: Long, level: SchoolLevel = SchoolLevel.MOYENNE): Long {
        val id = db.profiles().insert(ChildProfile(name = name, avatarId = "avatar_renard", createdAt = createdAt))
        line(SettingName.SCHOOL_LEVELS, id, level.id)
        return id
    }

    /** Un réglage par enfant, comme `Prefs` l'écrit. */
    fun line(setting: String, id: Long, value: String) {
        val others = (prefs.values[setting] as? String).orEmpty().split(",").filter { it.isNotEmpty() && it.substringBefore(":") != "$id" }
        prefs.values[setting] = (others + "$id:$value").joinToString(",")
    }

    suspend fun connect(at: Long = now) {
        now = at
        drive.clock = at
        val asked = google.asked.get()
        sync.connect()
        sync.exchangeNow()
        // La connexion a aussi demandé un échange, qui se fait à côté : il doit finir ici, sinon il daterait de la connexion ce que le test change ensuite.
        if (!link().connected || sync.playing.value) return
        withTimeout(10_000) { while (google.asked.get() < asked + 3) delay(1) }
        sync.exchangeNow()
    }

    suspend fun meet(at: Long = now) {
        now = at
        drive.clock = at
        sync.exchangeNow()
    }

    /** Un jeu, comme `Player` l'enregistre : le savoir-faire, le journal, et le son qu'il travaille. */
    suspend fun plays(id: Long, skill: Skill, outcome: Outcome?, at: Long, sound: String? = null, level: SchoolLevel = SchoolLevel.MOYENNE) {
        now = at
        val before = db.progress().allSkills().filter { it.profileId == id }.skillsFor(level)[skill] ?: SkillState(skill)
        progress.saveSkill((if (outcome == null) before.practised(at) else before.after(outcome, at)).toProgress(id, level))
        val sign = when (outcome) { Outcome.ALONE -> "a"; Outcome.HELPED -> "h"; Outcome.SHOWN -> "s"; null -> "" }
        progress.saveGame(PlayedGame(profileId = id, schoolLevel = level.id, skillId = skill.id, playedAt = at, seconds = 20, outcome = sign))
        if (sound != null) {
            val old = db.progress().allGraphemes().firstOrNull { it.profileId == id && it.graphemeId == sound }?.toState() ?: GraphemeProgress(id, sound).toState()
            progress.saveGrapheme((if (outcome == Outcome.ALONE) SpacedReview.recordSuccess(old, at) else SpacedReview.recordNeedsPractice(old, at)).toProgress(id))
        }
    }

    suspend fun onlyChild(): ChildProfile = db.profiles().all().single()

    /** Un jeu dans l'historique, avec ses deux images. */
    suspend fun remembers(child: ChildProfile, at: Long, pictured: Boolean = true) {
        history.leaves(child, SessionEngine.start(SessionMode.GUIDED, listOf(Exercise.LetterListenChoose("s1_0", "a", listOf("a", "o")))), 5, Outcome.ALONE, emptyMap(), at, asked = "Touche la lettre", seen = at)
        if (pictured) for (after in listOf(false, true)) history.picture(child, at, after, "$name $at $after".toByteArray())
        history.games(child) // L'historique ne fait qu'une chose à la fois : ce qui précède est écrit.
    }

    /** Ce que l'appareil sait, sans ce qui ne regarde que lui. */
    suspend fun knows(): Shared = household.shared(now).let { it.copy(gone = emptyMap()) }
    suspend fun names(): List<String> = profiles.profiles.first().map { it.name }
    suspend fun deleted(): List<String> = profiles.deleted.first().map { it.name }
    suspend fun link(): SyncLink = memory.link.first()
}

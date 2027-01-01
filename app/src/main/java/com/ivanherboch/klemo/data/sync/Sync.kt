package com.ivanherboch.klemo.data.sync

import android.content.Intent
import android.content.IntentSender
import androidx.compose.runtime.Immutable
import com.ivanherboch.klemo.data.AppUpdates
import com.ivanherboch.klemo.data.BackupFormatException
import com.ivanherboch.klemo.data.SettingsRepository
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Pourquoi l'échange n'a pas eu lieu. */
enum class SyncProblem {
    /** Pas de réseau, ou Google en panne : Klémo réessaiera tout seul. */
    OFFLINE,

    /** Les parents doivent redonner leur accord. */
    RECONNECT,

    /** Klémo n'est pas encore déclaré chez Google (docs/synchronisation.md). */
    NOT_DECLARED,

    /** Un appareil sans les services de Google. */
    NO_GOOGLE,
    DRIVE_FULL,

    /** Un autre appareil a une version de Klémo que celle-ci ne sait pas lire. */
    TOO_OLD,
    OTHER,
}

/** Un échange qui s'arrête. [detail] : ce que Google a répondu, pour comprendre une panne ; jamais rien de personnel. */
class SyncException(val problem: SyncProblem, val detail: String? = null) : Exception(detail)

@Immutable
data class SyncState(
    val link: SyncLink = SyncLink(),
    val working: Boolean = false,
    val problem: SyncProblem? = null,
    val detail: String? = null,
    /** Les parents doivent répondre avant le premier échange. */
    val question: SameChild? = null,
    /** Le nom de cet appareil, tel que les autres le voient. */
    val device: String = "",
) {
    /** Rien n'avancera sans les parents. */
    private val needsParents: Boolean get() = link.connected && (question != null || problem in setOf(SyncProblem.RECONNECT, SyncProblem.DRIVE_FULL, SyncProblem.TOO_OLD))

    /** Ce qui attend les parents derrière le cadenas. */
    val news: String? get() = "la synchronisation a besoin de vous".takeIf { needsParents }
}

/**
 * Les mêmes progrès sur tous les appareils de la famille. Chacun dépose son propre fichier dans un dossier caché du Google Drive des parents, et lit ceux des autres : personne
 * n'efface le travail de personne, et aucun n'a besoin que l'autre soit allumé.
 *
 * L'enfant n'en voit rien. Sans réseau, il joue comme d'habitude ; ce qui arrive d'un autre appareil attend la fin du jeu en cours ([playing]).
 * Tout se passe tant que Klémo est ouvert, et quand on le quitte : rien ne tourne en arrière-plan.
 */
class Sync(
    private val household: Household,
    private val memory: SyncMemory,
    private val google: GoogleAccess,
    private val settings: SettingsRepository,
    private val device: String,
    private val version: String,
    private val scope: CoroutineScope,
    private val clockMs: () -> Long = System::currentTimeMillis,
    /** Les images des derniers jeux ; nul : elles ne s'échangent pas. */
    private val pictures: PicturePacks? = null,
    private val folder: (token: String) -> CommonFolder = ::DriveFolder,
) {
    private val live = MutableStateFlow(SyncState(device = device))
    val state: Flow<SyncState> = combine(memory.link, live) { link, now -> now.copy(link = link) }

    private val arrivals = MutableStateFlow(0)

    /** Change quand quelque chose est arrivé d'un autre appareil. */
    val received: StateFlow<Int> = arrivals.asStateFlow()

    /** Un jeu est commencé : ce que l'enfant sait est aussi en mémoire, et rien ne doit changer dessous. */
    val playing = MutableStateFlow(false)

    /** Klémo est à l'écran : sans réseau, cela vaut la peine de réessayer. */
    @Volatile
    private var visible = false

    private val wanted = Channel<Unit>(Channel.CONFLATED)
    private val turn = Mutex()
    private var retry: Job? = null

    @Volatile
    private var answer: CompletableDeferred<Long?>? = null

    init {
        scope.launch { for (ask in wanted) exchangeNow() }
        scope.launch { playing.drop(1).collect { if (!it) exchange() } }
    }

    /** Échange dès que possible ; sans effet tant que les parents n'ont pas connecté leur compte. */
    fun exchange() {
        wanted.trySend(Unit)
    }

    /** Klémo s'ouvre ou se ferme : dans les deux cas, il a quelque chose à apprendre ou à dire. */
    fun onShown(shown: Boolean) {
        visible = shown
        exchange()
    }

    // ---- Ce que font les parents ----

    /** Rend l'écran de Google à ouvrir, où l'adulte choisit son compte ; nul si l'accord est déjà donné. */
    suspend fun connect(): IntentSender? {
        var screen: IntentSender? = null
        trying {
            when (val permission = google.ask(account = null, choose = true)) {
                is Permission.ToAsk -> screen = permission.screen
                is Permission.Granted -> welcome(permission.token)
            }
        }
        if (screen == null) exchange()
        return screen
    }

    /** L'adulte revient de l'écran de Google. */
    fun onAnswer(data: Intent?) {
        scope.launch {
            trying { google.answer(data)?.let { welcome(it.token) } }
            // Il a renoncé à se reconnecter : ce qui n'allait pas ne va toujours pas.
            exchange()
        }
    }

    private suspend fun welcome(token: String) {
        val owner = try {
            folder(token).owner()
        } catch (e: SyncException) {
            // L'adresse ne sert qu'à rappeler quel compte est connecté.
            if (e.problem == SyncProblem.NOT_DECLARED) throw e else null
        }
        val before = memory.link.first()
        // Un autre compte est un autre dossier : tout y est à réunir.
        if (before.connected && before.account != owner) forgetAll()
        memory.update { it.copy(connected = true, undeclared = false, account = owner) }
    }

    /** Est-ce le même enfant ? [twin] : sa clé sur l'autre appareil ; nul si c'en est un autre. */
    fun reply(twin: Long?) {
        answer?.complete(twin)
    }

    /** Cet appareil n'échange plus. Il garde tout ce qu'il sait, et les autres continuent. */
    fun stop() {
        answer?.completeExceptionally(StoppedException())
        scope.launch {
            turn.withLock {
                forgetAll()
                live.value = SyncState(device = device)
            }
        }
    }

    /**
     * Un appareil qui ne sert plus quitte la liste. Ce qu'il a partagé est d'abord relu, et reste. S'il sert encore, il redéposera son fichier et reviendra de lui-même.
     */
    fun retire(other: OtherDevice) {
        scope.launch { retireNow(other) }
    }

    internal suspend fun retireNow(other: OtherDevice) = turn.withLock {
        if (!memory.link.first().joined) return@withLock
        trying {
            val folder = meetAgain() ?: return@trying
            // Un autre appareil vient peut-être de le retirer.
            if (memory.link.first().devices.none { it.file == other.file }) return@trying
            val files = folder.list()
            val name = files.firstOrNull { it.id == other.file }?.name
            for (pack in files) if (name != null && pack.name.startsWith("${PicturePacks.PREFIX}$name.")) folder.delete(pack.id)
            folder.delete(other.file)
            memory.update { link -> link.copy(devices = link.devices.filterNot { it.file == other.file }) }
        }
    }

    private suspend fun forgetAll() {
        memory.update { SyncLink() }
        memory.remember(Shared(gone = memory.known().gone), Choices())
        memory.setSeen(emptyMap())
    }

    // ---- L'échange ----

    internal suspend fun exchangeNow() = turn.withLock {
        if (!memory.link.first().connected) return@withLock
        retry?.cancel()
        trying { meetAgain() }
        if (live.value.problem == SyncProblem.OFFLINE && visible) {
            retry = scope.launch {
                delay(RETRY_MS)
                if (visible) exchange()
            }
        }
    }

    private suspend fun meetAgain(): CommonFolder? = try {
        meet()
    } catch (_: StaleTokenException) {
        // L'adulte a répondu longtemps après : l'accord d'alors est périmé, on recommence avec un neuf.
        meet()
    }

    /** Dit que Klémo travaille, puis ce qui a manqué. Ne touche pas à une question : elle reste jusqu'à la réponse, même si l'adulte se reconnecte entre-temps ([askParents]). */
    private suspend fun trying(work: suspend () -> Unit) {
        live.update { it.copy(working = true) }
        val failure = try {
            work()
            null
        } catch (e: SyncException) {
            e
        } catch (_: IOException) {
            SyncException(SyncProblem.OFFLINE)
        } catch (_: StaleTokenException) {
            SyncException(SyncProblem.RECONNECT)
        } catch (_: StoppedException) {
            null
        } catch (_: GameStartedException) {
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SyncException(SyncProblem.OTHER, e.javaClass.simpleName)
        }
        if (failure?.problem == SyncProblem.NOT_DECLARED) memory.update { it.copy(undeclared = true) }
        live.update { it.copy(working = false, problem = failure?.problem, detail = failure?.detail) }
    }

    /** Rend le dossier commun une fois tout échangé ; nul si un jeu commencé a fait attendre ce qui arrive des autres. */
    private suspend fun meet(): CommonFolder? {
        val link = memory.link.first()
        // Pendant un jeu, cet appareil dit ce qu'il sait ; ce qui arrive des autres attendra. Le tout premier échange attend aussi.
        val busy = playing.value
        // L'échange retenu repart lui-même : sur un appareil très chargé, l'écoute de [playing] peut manquer un début et une fin trop rapprochés.
        if (busy) scope.launch { playing.first { !it }; exchange() }
        if (busy && !link.joined) return null
        val (folder, files) = open(link.account)
        val myName = memory.fileName()
        if (busy) {
            val mine = household.shared(clockMs())
            send(folder, files.firstOrNull { it.name == myName }, mine, household.meetHistory(mine, emptyList(), clockMs()))
            return null
        }
        val others = files.filter { it.name.startsWith(SyncFile.PREFIX) && it.name != myName }
        val seen = memory.seen()
        val news = others.filter { seen[it.id] != it.print }
        val unread = HashSet<String>()
        val read = LinkedHashMap<CommonFile, SyncFile>()
        for (file in news) {
            try {
                read[file] = SyncFile.read(folder.read(file), clockMs())
            } catch (_: TooRecentException) {
                unread += file.id
            } catch (_: BackupFormatException) {
                // Abîmé : son appareil le réécrira. D'ici là, les autres ne l'attendent pas.
            }
        }
        // Se réunir sans avoir tout lu ferait passer un enfant déjà connu pour un nouveau.
        if (!link.joined && unread.isNotEmpty()) throw SyncException(SyncProblem.TOO_OLD)
        val theirs = read.values.map { it.shared }
        val reunited = if (link.joined) emptyMap() else theirs.fold(Shared(), Shared::with).reunited(household.shared(clockMs()), ::askParents)

        val now = clockMs()
        // Au premier échange, les réglages de la famille priment sur ceux, souvent d'origine, de l'appareil qui arrive.
        val firstAt = if (link.joined || theirs.isEmpty()) now else Choice.LONG_AGO
        val total = household.add(theirs, now, firstAt, reunited, joining = !link.joined, playing = playing::value)
        val history = household.meetHistory(total, read.values.map { it.history }, now)
        val packs = files.filter { it.name.startsWith(PicturePacks.PREFIX) }.map { it.id }.toSet()
        memory.setSeen(others.filter { it.id !in unread }.associate { it.id to it.print } + seen.filterKeys { it in packs })
        val names = link.devices.associateBy { it.file }
        val devices = others.mapNotNull { file ->
            val name = read[file]?.let { OtherDevice(file.id, it.device, it.appVersion, file.changedAt) } ?: names[file.id]
            name?.copy(lastAt = file.changedAt)
        }
        memory.update { it.copy(joined = true, devices = devices) }
        if (theirs.isNotEmpty()) arrivals.update { it + 1 }
        tellNewVersion(devices)

        send(folder, files.firstOrNull { it.name == myName }, total, history)
        swapPictures(folder, files, myName, total)
        if (unread.isNotEmpty()) throw SyncException(SyncProblem.TOO_OLD)
        return folder
    }

    /** Dépose ce que cet appareil sait, si cela a changé. */
    private suspend fun send(folder: CommonFolder, mine: CommonFile?, total: Shared, history: Map<Long, List<String>>) {
        val bytes = SyncFile(device, version, total, history).write()
        if (mine?.print != printOf(bytes)) folder.write(memory.fileName(), mine, bytes)
        memory.update { it.copy(lastAt = clockMs()) }
    }

    /** Les images viennent en dernier : si le réseau lâche, le reste est déjà passé, et elles suivront à l'échange d'après. */
    private suspend fun swapPictures(folder: CommonFolder, files: List<CommonFile>, myName: String, total: Shared) {
        try {
            pictures?.swap(folder, files, myName, total, memory.seen(), clockMs()) { pack -> memory.setSeen(memory.seen() + (pack.id to pack.print)) }
        } catch (_: IOException) {
        }
    }

    /** Ouvre le dossier avec l'accord déjà donné. Un jeton périmé se renouvelle une fois, sans rien demander. */
    private suspend fun open(account: String?): Pair<CommonFolder, List<CommonFile>> {
        val token = token(account)
        return try {
            folder(token).let { it to it.list() }
        } catch (_: StaleTokenException) {
            google.forget(token)
            try {
                folder(token(account)).let { it to it.list() }
            } catch (_: StaleTokenException) {
                throw SyncException(SyncProblem.RECONNECT)
            }
        }
    }

    private suspend fun token(account: String?): String = when (val permission = google.ask(account, choose = false)) {
        is Permission.Granted -> permission.token
        is Permission.ToAsk -> throw SyncException(SyncProblem.RECONNECT)
    }

    private suspend fun askParents(question: SameChild): Long? {
        val reply = CompletableDeferred<Long?>()
        answer = reply
        live.update { it.copy(working = false, question = question) }
        return try {
            reply.await()
        } finally {
            answer = null
            live.update { it.copy(working = true, question = null) }
        }
    }

    /** Un autre appareil a une version plus récente : les parents la verront proposée ici, comme après une recherche. */
    private suspend fun tellNewVersion(devices: List<OtherDevice>) {
        val known = settings.settings.first().updateAvailable
        val newest = devices.map { it.version }.fold(version) { a, b -> if (AppUpdates.isNewer(b, a)) b else a }
        if (newest != version && AppUpdates.isNewer(newest, known)) settings.setUpdateAvailable(newest)
    }

    private fun printOf(bytes: ByteArray) = MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }

    /** Les parents ont arrêté la synchronisation pendant qu'une question les attendait. */
    private class StoppedException : Exception()

    internal companion object {
        const val RETRY_MS = 60_000L
    }
}

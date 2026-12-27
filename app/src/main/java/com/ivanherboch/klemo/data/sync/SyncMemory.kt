package com.ivanherboch.klemo.data.sync

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ivanherboch.klemo.data.sturdyStore
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/** Un autre appareil de la famille, et son fichier ([file]) dans le dossier commun. */
data class OtherDevice(val file: String, val name: String, val version: String, val lastAt: Long)

/** Le lien de cet appareil avec le dossier commun. */
data class SyncLink(
    /** Les parents ont connecté leur compte. */
    val connected: Boolean = false,
    /** Google a répondu qu'il ne connaît pas encore Klémo (docs/synchronisation.md) : inutile de proposer de se connecter comme si de rien n'était. */
    val undeclared: Boolean = false,
    /** Son adresse, si Google la donne. */
    val account: String? = null,
    /** Le premier échange a eu lieu : les enfants de cet appareil et ceux des autres sont réunis. */
    val joined: Boolean = false,
    val lastAt: Long = 0L,
    val devices: List<OtherDevice> = emptyList(),
)

/** Ce que la synchronisation retient d'une fois à l'autre. */
interface SyncMemory {
    val link: Flow<SyncLink>
    suspend fun update(change: (SyncLink) -> SyncLink)

    /** Les choix déjà datés, et les profils disparus. */
    suspend fun known(): Shared

    /** Ce que cet appareil en a fait : une version ancienne ne sait pas toujours les suivre tous. */
    suspend fun here(): Choices
    suspend fun remember(total: Shared, here: Choices)

    /** L'empreinte de chaque fichier déjà lu : on ne télécharge que ce qui a changé. */
    suspend fun seen(): Map<String, String>
    suspend fun setSeen(files: Map<String, String>)

    /** Le nom du fichier de cet appareil. */
    suspend fun fileName(): String
}

private val Context.syncStore: DataStore<Preferences> by sturdyStore("klemo_sync")

/** Rangé à part des réglages, et hors de la sauvegarde d'Android : restauré sur un autre appareil, il s'y ferait passer pour celui-ci. */
class DataStoreSyncMemory(private val context: Context) : SyncMemory {
    private val kConnected = booleanPreferencesKey("connected")
    private val kUndeclared = booleanPreferencesKey("undeclared")
    private val kAccount = stringPreferencesKey("account")
    private val kJoined = booleanPreferencesKey("joined")
    private val kLastAt = longPreferencesKey("last_at")
    private val kDevices = stringPreferencesKey("devices")
    private val kKnown = stringPreferencesKey("known")
    private val kHere = stringPreferencesKey("here")
    private val kSeen = stringPreferencesKey("seen")
    private val kFile = stringPreferencesKey("file")

    override val link: Flow<SyncLink> = context.syncStore.data.map { it.link() }

    private fun Preferences.link() = SyncLink(
        connected = this[kConnected] == true,
        undeclared = this[kUndeclared] == true,
        account = this[kAccount],
        joined = this[kJoined] == true,
        lastAt = this[kLastAt] ?: 0L,
        devices = this[kDevices]?.let { text ->
            val all = JSONArray(text)
            List(all.length()) { all.getJSONObject(it) }.map { OtherDevice(it.getString("file"), it.getString("name"), it.getString("version"), it.getLong("lastAt")) }
        }.orEmpty(),
    )

    override suspend fun update(change: (SyncLink) -> SyncLink) {
        context.syncStore.edit { p ->
            val new = change(p.link())
            p[kConnected] = new.connected
            p[kUndeclared] = new.undeclared
            if (new.account == null) p.remove(kAccount) else p[kAccount] = new.account
            p[kJoined] = new.joined
            p[kLastAt] = new.lastAt
            p[kDevices] = JSONArray(new.devices.map { JSONObject().put("file", it.file).put("name", it.name).put("version", it.version).put("lastAt", it.lastAt) }).toString()
        }
    }

    override suspend fun known(): Shared = context.syncStore.data.first()[kKnown]?.let { readChoices(JSONObject(it)) } ?: Shared()

    override suspend fun here(): Choices = context.syncStore.data.first()[kHere]?.let { text ->
        val json = JSONObject(text)
        val read: JSONObject.(String) -> Map<String, String> = { key -> getJSONObject(key).toMap { getString(it) } }
        Choices(json.getJSONObject("children").toMap(read).mapKeys { it.key.toLong() }, json.read("settings"))
    } ?: Choices()

    override suspend fun remember(total: Shared, here: Choices) {
        val children = JSONObject(here.children.entries.associate { (key, choices) -> "$key" to JSONObject(choices) })
        context.syncStore.edit {
            it[kKnown] = total.choicesJson().toString()
            it[kHere] = JSONObject().put("children", children).put("settings", JSONObject(here.settings)).toString()
        }
    }

    override suspend fun seen(): Map<String, String> = context.syncStore.data.first()[kSeen]?.let { JSONObject(it).toMap { name -> getString(name) } }.orEmpty()

    override suspend fun setSeen(files: Map<String, String>) {
        context.syncStore.edit { it[kSeen] = JSONObject(files).toString() }
    }

    override suspend fun fileName(): String {
        context.syncStore.edit { if (kFile !in it) it[kFile] = SyncFile.PREFIX + UUID.randomUUID() }
        return context.syncStore.data.first().getValue(kFile)
    }

    private fun <T> Preferences.getValue(key: Preferences.Key<T>): T = checkNotNull(this[key])
}

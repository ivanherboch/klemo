package com.ivanherboch.klemo.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ivanherboch.klemo.voice.Voice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.klemoSettingsStore: DataStore<Preferences> by preferencesDataStore(name = "klemo_settings")

/** Style d'affichage des lettres d'apprentissage (ordre pédagogique : majuscules bâton, script, cursive). */
enum class LetterStyle(val id: String, val label: String) {
    UPPERCASE("upper", "Majuscules"),
    SCRIPT("script", "Script"),
    CURSIVE("cursive", "Cursive"),
    ;

    companion object {
        fun of(id: String?): LetterStyle = entries.firstOrNull { it.id == id } ?: UPPERCASE
    }
}

/** Réglages globaux de l'application (persistés localement dans DataStore). */
@Immutable
data class KlemoSettings(
    val activeProfileId: Long = 0L,
    val letterStyle: LetterStyle = LetterStyle.UPPERCASE,
    val speechRate: Float = Voice.DEFAULT_SPEECH_RATE,
    val sessionMinutes: Int = 7,
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val lastUpdateCheck: Long = 0L,
    val updateAvailable: String = "",
)

/** Interface de réglages (testable avec un faux). */
interface SettingsRepository {
    val settings: Flow<KlemoSettings>
    suspend fun setActiveProfileId(id: Long)
    suspend fun setLetterStyle(style: LetterStyle)
    suspend fun setSpeechRate(rate: Float)
    suspend fun setSessionMinutes(minutes: Int)
    suspend fun setSoundEffectsEnabled(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setUpdateCheck(timestamp: Long, availableVersion: String)
}

/** Implémentation DataStore Preferences de [SettingsRepository] avec export/import pour la sauvegarde. */
class Prefs(private val context: Context) : SettingsRepository {
    private val kActiveProfile = longPreferencesKey("active_profile_id")
    private val kLetterStyle = stringPreferencesKey("letter_style")
    private val kSpeechRate = floatPreferencesKey("speech_rate")
    private val kSessionMinutes = intPreferencesKey("session_minutes")
    private val kSoundEffects = booleanPreferencesKey("sound_effects")
    private val kHaptics = booleanPreferencesKey("haptics_enabled")
    private val kLastUpdate = longPreferencesKey("last_update_check")
    private val kUpdateAvailable = stringPreferencesKey("update_available")

    override val settings: Flow<KlemoSettings> = context.klemoSettingsStore.data.map { p ->
        KlemoSettings(
            activeProfileId = p[kActiveProfile] ?: 0L,
            letterStyle = LetterStyle.of(p[kLetterStyle]),
            speechRate = p[kSpeechRate] ?: Voice.DEFAULT_SPEECH_RATE,
            sessionMinutes = p[kSessionMinutes] ?: 7,
            soundEffectsEnabled = p[kSoundEffects] ?: true,
            hapticsEnabled = p[kHaptics] ?: true,
            lastUpdateCheck = p[kLastUpdate] ?: 0L,
            updateAvailable = p[kUpdateAvailable].orEmpty(),
        )
    }

    override suspend fun setActiveProfileId(id: Long) {
        context.klemoSettingsStore.edit { it[kActiveProfile] = id }
    }

    override suspend fun setLetterStyle(style: LetterStyle) {
        context.klemoSettingsStore.edit { it[kLetterStyle] = style.id }
    }

    override suspend fun setSpeechRate(rate: Float) {
        context.klemoSettingsStore.edit { it[kSpeechRate] = rate.coerceIn(0.5f, 1.5f) }
    }

    override suspend fun setSessionMinutes(minutes: Int) {
        context.klemoSettingsStore.edit { it[kSessionMinutes] = minutes.coerceIn(3, 15) }
    }

    override suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.klemoSettingsStore.edit { it[kSoundEffects] = enabled }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        context.klemoSettingsStore.edit { it[kHaptics] = enabled }
    }

    override suspend fun setUpdateCheck(timestamp: Long, availableVersion: String) {
        context.klemoSettingsStore.edit {
            it[kLastUpdate] = timestamp
            it[kUpdateAvailable] = availableVersion
        }
    }

    /** Instantané typé des réglages pour `UserBackup`. */
    suspend fun snapshot(): Map<String, Any> {
        val p = context.klemoSettingsStore.data.first()
        val map = LinkedHashMap<String, Any>()
        p[kActiveProfile]?.let { map[kActiveProfile.name] = it }
        p[kLetterStyle]?.let { map[kLetterStyle.name] = it }
        p[kSpeechRate]?.let { map[kSpeechRate.name] = it }
        p[kSessionMinutes]?.let { map[kSessionMinutes.name] = it }
        p[kSoundEffects]?.let { map[kSoundEffects.name] = it }
        p[kHaptics]?.let { map[kHaptics.name] = it }
        return map
    }

    /** Restaure les réglages sauvegardés (en ignorant toute clé inconnue). */
    suspend fun restore(values: Map<String, Any>) {
        context.klemoSettingsStore.edit { p ->
            (values[kActiveProfile.name] as? Long)?.let { p[kActiveProfile] = it }
            (values[kLetterStyle.name] as? String)?.let { p[kLetterStyle] = it }
            (values[kSpeechRate.name] as? Float)?.let { p[kSpeechRate] = it.coerceIn(0.5f, 1.5f) }
            (values[kSessionMinutes.name] as? Int)?.let { p[kSessionMinutes] = it.coerceIn(3, 15) }
            (values[kSoundEffects.name] as? Boolean)?.let { p[kSoundEffects] = it }
            (values[kHaptics.name] as? Boolean)?.let { p[kHaptics] = it }
        }
    }
}

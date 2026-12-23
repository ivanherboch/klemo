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
import com.ivanherboch.klemo.content.SessionMode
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

/** Un parcours de leçons : un enfant, un mode (syllabes ou mots) et une étape. */
data class LessonTrack(val profileId: Long, val mode: SessionMode, val step: Int)

/** Leçons déjà faites, de la plus ancienne à la plus récente. */
typealias LessonsDone = Map<LessonTrack, List<Int>>

/** Ajoute la leçon [number], ou la remet en dernier si elle vient d'être refaite. */
fun LessonsDone.finishing(track: LessonTrack, number: Int): LessonsDone = this + (track to this[track].orEmpty() - number + number)

/** Leçons faites, sur une ligne : `1:SYLLABLES:1=0.1.2,1:WORDS:1=0`. Ce qui n'est pas lisible est ignoré. */
internal object LessonsDoneFormat {
    fun write(done: LessonsDone): String =
        done.entries.joinToString(",") { (track, numbers) -> "${track.profileId}:${track.mode.name}:${track.step}=${numbers.joinToString(".")}" }

    fun read(text: String?): LessonsDone = text.orEmpty().split(",").mapNotNull { entry ->
        val (key, value) = entry.split("=").takeIf { it.size == 2 } ?: return@mapNotNull null
        val (profile, mode, step) = key.split(":").takeIf { it.size == 3 } ?: return@mapNotNull null
        val track = LessonTrack(
            profileId = profile.toLongOrNull() ?: return@mapNotNull null,
            mode = SessionMode.entries.firstOrNull { it.name == mode } ?: return@mapNotNull null,
            step = step.toIntOrNull() ?: return@mapNotNull null,
        )
        track to value.split(".").mapNotNull { number -> number.toIntOrNull()?.takeIf { it >= 0 } }.distinct()
    }.toMap()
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
    val lessonsDone: LessonsDone = emptyMap(),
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

    /** L'enfant a terminé sa leçon numéro [number]. */
    suspend fun finishLesson(track: LessonTrack, number: Int)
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
    private val kLessonsDone = stringPreferencesKey("lessons_done")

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
            lessonsDone = LessonsDoneFormat.read(p[kLessonsDone]),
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

    override suspend fun finishLesson(track: LessonTrack, number: Int) {
        context.klemoSettingsStore.edit {
            it[kLessonsDone] = LessonsDoneFormat.write(LessonsDoneFormat.read(it[kLessonsDone]).finishing(track, number))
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
        p[kLessonsDone]?.let { map[kLessonsDone.name] = it }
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
            // Une sauvegarde d'avant la 0.13.0 n'a pas de leçons : celles de l'appareil ne correspondent plus aux profils restaurés.
            p[kLessonsDone] = (values[kLessonsDone.name] as? String).orEmpty()
        }
    }
}

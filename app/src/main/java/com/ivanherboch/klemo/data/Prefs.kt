package com.ivanherboch.klemo.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.voice.Voice
import kotlin.properties.ReadOnlyProperty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Un petit fichier de réglages. Abîmé (tablette éteinte en pleine écriture), il repart de zéro : sinon, Klémo se fermerait à chaque lancement, et il faudrait
 * effacer aussi les profils et la progression, rangés ailleurs.
 */
internal fun sturdyStore(
    name: String,
    migrations: (Context) -> List<DataMigration<Preferences>> = { emptyList() },
): ReadOnlyProperty<Context, DataStore<Preferences>> =
    preferencesDataStore(name, corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }, produceMigrations = migrations)

private val Context.klemoSettingsStore: DataStore<Preferences> by sturdyStore("klemo_settings")

/** Le temps de jeu, à part : il s'écrit toutes les quinze secondes pendant que l'enfant joue, et rien d'autre n'a à relire les réglages pour autant. */
private val Context.playTimesStore: DataStore<Preferences> by sturdyStore("klemo_play_times") { listOf(PlayTimesLeaveSettings(it.klemoSettingsStore)) }

private val kPlayTimes = stringPreferencesKey("play_times")

/** Jusqu'à la 0.39.2, le temps de jeu était dans les réglages : une pause commencée avant la mise à jour continue après. */
internal class PlayTimesLeaveSettings(private val settings: DataStore<Preferences>) : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences): Boolean = kPlayTimes in settings.data.first()

    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply { settings.data.first()[kPlayTimes]?.let { this[kPlayTimes] = it } }

    override suspend fun cleanUp() {
        settings.edit { it.remove(kPlayTimes) }
    }
}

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

/** Classe de chaque enfant, sur une ligne : `1:ms,2:cp`. Ce qui n'est pas lisible est ignoré. */
internal object SchoolLevelsFormat {
    fun write(levels: Map<Long, SchoolLevel>): String = levels.entries.joinToString(",") { (profileId, level) -> "$profileId:${level.id}" }

    fun read(text: String?): Map<Long, SchoolLevel> = text.orEmpty().split(",").mapNotNull { entry ->
        val (profile, level) = entry.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
        (profile.toLongOrNull() ?: return@mapNotNull null) to (SchoolLevel.of(level) ?: return@mapNotNull null)
    }.toMap()
}

/**
 * Leçons choisies par les parents pour le bouton « Jouer ». [active] faux : l'enfant suit le programme de sa classe, et le choix
 * est gardé pour plus tard.
 */
data class CustomProgramme(val skills: Set<Skill> = emptySet(), val active: Boolean = false)

/** Programme de chaque enfant, sur une ligne : `1:on:letter.digit,2:off:shape`. Ce qui n'est pas lisible est ignoré. */
internal object ProgrammesFormat {
    fun write(programmes: Map<Long, CustomProgramme>): String = programmes.entries.joinToString(",") { (profileId, programme) ->
        "$profileId:${if (programme.active) ON else OFF}:${programme.skills.sorted().joinToString(".") { it.id }}"
    }

    fun read(text: String?): Map<Long, CustomProgramme> = text.orEmpty().split(",").mapNotNull { entry ->
        val (profile, active, skills) = entry.split(":").takeIf { it.size == 3 } ?: return@mapNotNull null
        (profile.toLongOrNull() ?: return@mapNotNull null) to CustomProgramme(skills.split(".").mapNotNull(Skill::of).toSet(), active == ON)
    }.toMap()

    private const val ON = "on"
    private const val OFF = "off"
}

/** Temps de jeu de chaque enfant, sur une ligne : `1:joué.dernier.pause.fin`, en millisecondes. Ce qui n'est pas lisible est ignoré. */
internal object PlayTimesFormat {
    fun write(times: Map<Long, PlayTime>): String =
        times.entries.joinToString(",") { (profileId, t) -> "$profileId:${t.playedMs}.${t.lastAt}.${t.restFrom}.${t.restUntil}" }

    fun read(text: String?): Map<Long, PlayTime> = text.orEmpty().split(",").mapNotNull { entry ->
        val (profile, value) = entry.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
        val numbers = value.split(".").mapNotNull { number -> number.toLongOrNull()?.takeIf { it >= 0L } }.takeIf { it.size == 4 } ?: return@mapNotNull null
        (profile.toLongOrNull() ?: return@mapNotNull null) to PlayTime(numbers[0], numbers[1], numbers[2], numbers[3])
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
    val updateAvailable: String = "",
    val lessonsDone: LessonsDone = emptyMap(),
    /** Classes choisies par les parents, par identifiant de profil ; voir [levelOf]. */
    val schoolLevels: Map<Long, SchoolLevel> = emptyMap(),
    /** Leçons choisies par les parents, par identifiant de profil ; voir [programmeOf]. */
    val programmes: Map<Long, CustomProgramme> = emptyMap(),
    /** Durée de jeu avant la pause, et durée de la pause. */
    val playRule: PlayRule = PlayRule(),
    /** L'icône de Klémo dort pendant la pause ; nul : les parents n'ont rien choisi, et cela dépend de l'écran d'accueil du téléphone. */
    val iconSleeps: Boolean? = null,
    /** Dernier conseil lu par les parents ; voir [adviceMark]. */
    val adviceSeen: String = "",
) {
    /** Classe de l'enfant : celle choisie, sinon celle que suggèrent les étapes déjà ouvertes. */
    fun levelOf(profile: ChildProfile?): SchoolLevel =
        schoolLevels[profile?.id] ?: SchoolLevel.suggestedFor(profile?.unlockedUpToStep ?: 1)

    /** Dernière étape ouverte à l'enfant : sa classe la limite, sans rien effacer de ce qu'il avait déjà atteint. */
    fun openStepOf(profile: ChildProfile?): Int = (profile?.unlockedUpToStep ?: 1).coerceAtMost(levelOf(profile).maxStep)

    /** Savoir-faire que le bouton « Jouer » fait travailler, dans la limite de la classe ; vide : tout le programme de la classe. */
    fun programmeOf(profile: ChildProfile?): Set<Skill> {
        val programme = programmes[profile?.id]?.takeIf { it.active } ?: return emptySet()
        return programme.skills intersect levelOf(profile).skills.toSet()
    }
}

/** Un conseil déjà lu ne se signale plus sur le cadenas, tant que Klémo n'en a pas d'une autre sorte à donner. */
fun adviceMark(profileId: Long, advice: Advice): String = "$profileId:${advice.kind}"

/** Interface de réglages (testable avec un faux). */
interface SettingsRepository {
    val settings: Flow<KlemoSettings>
    suspend fun setActiveProfileId(id: Long)
    suspend fun setLetterStyle(style: LetterStyle)
    suspend fun setSpeechRate(rate: Float)
    suspend fun setSessionMinutes(minutes: Int)
    suspend fun setSoundEffectsEnabled(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
    /** Version à proposer aux parents ; vide si l'application est à jour. */
    suspend fun setUpdateAvailable(version: String)

    /** L'enfant a terminé sa leçon numéro [number]. */
    suspend fun finishLesson(track: LessonTrack, number: Int)
    suspend fun setSchoolLevel(profileId: Long, level: SchoolLevel)

    /** [change] part toujours du dernier programme enregistré : deux appuis rapides comptent tous les deux. */
    suspend fun updateProgramme(profileId: Long, change: (CustomProgramme) -> CustomProgramme)
    suspend fun setPlayRule(rule: PlayRule)
    suspend fun setIconSleeps(sleeps: Boolean)
    suspend fun setAdviceSeen(mark: String)

    /** Temps de jeu de l'enfant, à part des autres réglages : il change sans cesse pendant qu'il joue. */
    suspend fun playTime(profileId: Long): PlayTime
    suspend fun setPlayTime(profileId: Long, time: PlayTime)
}

/** Les réglages, tels qu'une sauvegarde les emporte et les remet. */
interface SettingsBackup {
    suspend fun snapshot(): Map<String, Any>
    suspend fun restore(values: Map<String, Any>)
}

/** Implémentation DataStore Preferences de [SettingsRepository] avec export/import pour la sauvegarde. */
class Prefs(private val context: Context) : SettingsRepository, SettingsBackup {
    private val kActiveProfile = longPreferencesKey("active_profile_id")
    private val kLetterStyle = stringPreferencesKey("letter_style")
    private val kSpeechRate = floatPreferencesKey("speech_rate")
    private val kSessionMinutes = intPreferencesKey("session_minutes")
    private val kSoundEffects = booleanPreferencesKey("sound_effects")
    private val kHaptics = booleanPreferencesKey("haptics_enabled")
    private val kUpdateAvailable = stringPreferencesKey("update_available")
    private val kLessonsDone = stringPreferencesKey("lessons_done")
    private val kSchoolLevels = stringPreferencesKey("school_levels")
    private val kProgrammes = stringPreferencesKey("programmes")
    private val kPlayMinutes = intPreferencesKey("play_minutes")
    private val kRestMinutes = intPreferencesKey("rest_minutes")
    private val kIconSleeps = booleanPreferencesKey("icon_sleeps")
    private val kAdviceSeen = stringPreferencesKey("advice_seen")

    override val settings: Flow<KlemoSettings> = context.klemoSettingsStore.data.map { p ->
        KlemoSettings(
            activeProfileId = p[kActiveProfile] ?: 0L,
            letterStyle = LetterStyle.of(p[kLetterStyle]),
            speechRate = p[kSpeechRate] ?: Voice.DEFAULT_SPEECH_RATE,
            sessionMinutes = p[kSessionMinutes] ?: 7,
            soundEffectsEnabled = p[kSoundEffects] ?: true,
            hapticsEnabled = p[kHaptics] ?: true,
            updateAvailable = p[kUpdateAvailable].orEmpty(),
            lessonsDone = LessonsDoneFormat.read(p[kLessonsDone]),
            schoolLevels = SchoolLevelsFormat.read(p[kSchoolLevels]),
            programmes = ProgrammesFormat.read(p[kProgrammes]),
            playRule = PlayRule(p[kPlayMinutes] ?: PlayRule.DEFAULT_PLAY, p[kRestMinutes] ?: PlayRule.DEFAULT_REST),
            iconSleeps = p[kIconSleeps],
            adviceSeen = p[kAdviceSeen].orEmpty(),
        )
    }.distinctUntilChanged()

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

    override suspend fun setUpdateAvailable(version: String) {
        context.klemoSettingsStore.edit { it[kUpdateAvailable] = version }
    }

    override suspend fun finishLesson(track: LessonTrack, number: Int) {
        context.klemoSettingsStore.edit {
            it[kLessonsDone] = LessonsDoneFormat.write(LessonsDoneFormat.read(it[kLessonsDone]).finishing(track, number))
        }
    }

    override suspend fun setSchoolLevel(profileId: Long, level: SchoolLevel) {
        context.klemoSettingsStore.edit {
            it[kSchoolLevels] = SchoolLevelsFormat.write(SchoolLevelsFormat.read(it[kSchoolLevels]) + (profileId to level))
        }
    }

    override suspend fun updateProgramme(profileId: Long, change: (CustomProgramme) -> CustomProgramme) {
        context.klemoSettingsStore.edit {
            val programmes = ProgrammesFormat.read(it[kProgrammes])
            it[kProgrammes] = ProgrammesFormat.write(programmes + (profileId to change(programmes[profileId] ?: CustomProgramme())))
        }
    }

    override suspend fun setPlayRule(rule: PlayRule) {
        context.klemoSettingsStore.edit {
            it[kPlayMinutes] = rule.playMinutes
            it[kRestMinutes] = rule.restMinutes
        }
    }

    override suspend fun setIconSleeps(sleeps: Boolean) {
        context.klemoSettingsStore.edit { it[kIconSleeps] = sleeps }
    }

    override suspend fun setAdviceSeen(mark: String) {
        context.klemoSettingsStore.edit { it[kAdviceSeen] = mark }
    }

    override suspend fun playTime(profileId: Long): PlayTime =
        PlayTimesFormat.read(context.playTimesStore.data.first()[kPlayTimes])[profileId] ?: PlayTime()

    override suspend fun setPlayTime(profileId: Long, time: PlayTime) {
        context.playTimesStore.edit { it[kPlayTimes] = PlayTimesFormat.write(PlayTimesFormat.read(it[kPlayTimes]) + (profileId to time)) }
    }

    /** Instantané typé des réglages pour `UserBackup` ; le temps de jeu du moment reste sur l'appareil. */
    override suspend fun snapshot(): Map<String, Any> {
        val p = context.klemoSettingsStore.data.first()
        val map = LinkedHashMap<String, Any>()
        p[kActiveProfile]?.let { map[kActiveProfile.name] = it }
        p[kLetterStyle]?.let { map[kLetterStyle.name] = it }
        p[kSpeechRate]?.let { map[kSpeechRate.name] = it }
        p[kSessionMinutes]?.let { map[kSessionMinutes.name] = it }
        p[kSoundEffects]?.let { map[kSoundEffects.name] = it }
        p[kHaptics]?.let { map[kHaptics.name] = it }
        p[kLessonsDone]?.let { map[kLessonsDone.name] = it }
        p[kSchoolLevels]?.let { map[kSchoolLevels.name] = it }
        p[kProgrammes]?.let { map[kProgrammes.name] = it }
        p[kPlayMinutes]?.let { map[kPlayMinutes.name] = it }
        p[kRestMinutes]?.let { map[kRestMinutes.name] = it }
        return map
    }

    /** Restaure les réglages sauvegardés (en ignorant toute clé inconnue). */
    override suspend fun restore(values: Map<String, Any>) {
        context.klemoSettingsStore.edit { p ->
            (values[kActiveProfile.name] as? Long)?.let { p[kActiveProfile] = it }
            (values[kLetterStyle.name] as? String)?.let { p[kLetterStyle] = it }
            (values[kSpeechRate.name] as? Float)?.let { p[kSpeechRate] = it.coerceIn(0.5f, 1.5f) }
            (values[kSessionMinutes.name] as? Int)?.let { p[kSessionMinutes] = it.coerceIn(3, 15) }
            (values[kSoundEffects.name] as? Boolean)?.let { p[kSoundEffects] = it }
            (values[kHaptics.name] as? Boolean)?.let { p[kHaptics] = it }
            // Une ancienne sauvegarde n'a ni leçons, ni classes, ni programmes : ceux de l'appareil ne correspondent plus aux profils restaurés.
            p[kLessonsDone] = (values[kLessonsDone.name] as? String).orEmpty()
            p[kSchoolLevels] = (values[kSchoolLevels.name] as? String).orEmpty()
            p[kProgrammes] = (values[kProgrammes.name] as? String).orEmpty()
            (values[kPlayMinutes.name] as? Int)?.takeIf { it in PlayRule.PLAY_CHOICES }?.let { p[kPlayMinutes] = it }
            (values[kRestMinutes.name] as? Int)?.takeIf { it in PlayRule.REST_CHOICES }?.let { p[kRestMinutes] = it }
            p.remove(kAdviceSeen)
        }
        context.playTimesStore.edit { it.clear() }
    }
}

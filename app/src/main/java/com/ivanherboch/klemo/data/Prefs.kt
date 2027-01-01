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
import com.ivanherboch.klemo.content.LatelyAsked
import com.ivanherboch.klemo.content.LessonsBefore057
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.Reading
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.advisedPlay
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

/** Les dernières questions posées à chaque enfant, à part aussi : elles changent à chaque séance. */
private val Context.latelyAskedStore: DataStore<Preferences> by sturdyStore("klemo_lately_asked")

private const val ASKED = "asked_"
private fun kLatelyAsked(profileId: Long) = stringPreferencesKey("$ASKED$profileId")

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

/** Celles d'un enfant dans un mode, étape par étape. */
fun LessonsDone.of(profileId: Long?, mode: SessionMode): Map<Int, List<Int>> = filterKeys { it.profileId == profileId && it.mode == mode }.mapKeys { it.key.step }

/** Celles d'avant la 0.57 ([before]), rangées comme aujourd'hui, puis les suivantes. */
private fun allLessons(before: LessonsDone, since: LessonsDone): LessonsDone {
    val old = before.keys.map { it.profileId to it.mode }.distinct().flatMap { (child, mode) ->
        LessonsBefore057.today(mode, before.of(child, mode)).map { (step, numbers) -> LessonTrack(child, mode, step) to numbers }
    }.toMap()
    return (old.keys + since.keys).associateWith { track -> since[track].orEmpty().let { old[track].orEmpty() - it.toSet() + it } }
}

/**
 * Le cahier de sons de la classe : les graphèmes que la maîtresse a déjà fait étudier, cochés par les parents. [active] faux : l'enfant suit les étapes de Klémo, et ce qui est coché
 * est gardé pour plus tard.
 */
data class ClassSounds(val studied: Set<String> = emptySet(), val active: Boolean = false) {
    /** Tel qu'on l'écrit : `on.a.l.s:z`. */
    internal fun written(): String = (listOf(if (active) ON else OFF) + studied.sorted()).joinToString(".")

    companion object {
        internal fun of(text: String?): ClassSounds? = text?.split(".")?.let { parts -> ClassSounds(parts.drop(1).filter { it in Progression.graphemeById }.toSet(), parts[0] == ON) }
        private const val ON = "on"
        private const val OFF = "off"
    }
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

/** Temps de jeu de chaque enfant, sur une ligne : `1:joué.dernier.pause.fin.journée.dernier`, en millisecondes ; jusqu'à la 0.54, sans la journée. Ce qui n'est pas lisible est ignoré. */
internal object PlayTimesFormat {
    fun write(times: Map<Long, PlayTime>): String =
        times.entries.joinToString(",") { (profileId, t) -> "$profileId:${t.playedMs}.${t.lastAt}.${t.restFrom}.${t.restUntil}.${t.todayMs}.${t.todayAt}" }

    fun read(text: String?): Map<Long, PlayTime> = text.orEmpty().split(",").mapNotNull { entry ->
        val (profile, value) = entry.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
        val numbers = value.split(".").mapNotNull { number -> number.toLongOrNull()?.takeIf { it >= 0L } }.takeIf { it.size == 4 || it.size == 6 } ?: return@mapNotNull null
        (profile.toLongOrNull() ?: return@mapNotNull null) to PlayTime(numbers[0], numbers[1], numbers[2], numbers[3], numbers.getOrElse(4) { 0L }, numbers.getOrElse(5) { 0L })
    }.toMap()
}

/** Ce que les parents ont réglé pour un enfant ; nul : ils n'ont rien choisi pour lui, et le réglage de la famille s'applique ([KlemoSettings]). */
@Immutable
data class ChildSettings(
    val letterStyle: LetterStyle? = null,
    val speechRate: Float? = null,
    val sessionMinutes: Int? = null,
    val playMinutes: Int? = null,
    val restMinutes: Int? = null,
    val dayMinutes: Int? = null,
    val readingComfort: Boolean? = null,
    val fastMode: Boolean? = null,
    val classSounds: ClassSounds? = null,
) {
    /** Tel qu'on l'écrit : une ligne par réglage, « 1:cursive,2:script ». */
    internal fun written(): Map<String, String?> = mapOf(
        SettingName.LETTER_STYLES to letterStyle?.id,
        SettingName.SPEECH_RATES to speechRate?.toString(),
        SettingName.SESSIONS_MINUTES to sessionMinutes?.toString(),
        SettingName.PLAYS_MINUTES to playMinutes?.toString(),
        SettingName.RESTS_MINUTES to restMinutes?.toString(),
        SettingName.DAYS_MINUTES to dayMinutes?.toString(),
        SettingName.READING_COMFORTS to readingComfort?.toString(),
        SettingName.FAST_MODES to fastMode?.toString(),
        SettingName.CLASSES_SOUNDS to classSounds?.written(),
    )

    companion object {
        /** [read] : la valeur écrite pour cet enfant sous ce nom. Ce qui n'a pas de sens ne compte pas. */
        internal fun of(read: (name: String) -> String?) = ChildSettings(
            letterStyle = LetterStyle.entries.firstOrNull { it.id == read(SettingName.LETTER_STYLES) },
            speechRate = read(SettingName.SPEECH_RATES)?.toFloatOrNull()?.takeIf { it in SPEECH_RATES },
            sessionMinutes = read(SettingName.SESSIONS_MINUTES)?.toIntOrNull()?.takeIf { it in SESSION_MINUTES },
            playMinutes = read(SettingName.PLAYS_MINUTES)?.toIntOrNull()?.takeIf { it in PlayRule.PLAY_CHOICES },
            restMinutes = read(SettingName.RESTS_MINUTES)?.toIntOrNull()?.takeIf { it in PlayRule.REST_CHOICES },
            dayMinutes = read(SettingName.DAYS_MINUTES)?.toIntOrNull()?.takeIf { it in PlayRule.DAY_CHOICES },
            readingComfort = read(SettingName.READING_COMFORTS)?.toBooleanStrictOrNull(),
            fastMode = read(SettingName.FAST_MODES)?.toBooleanStrictOrNull(),
            classSounds = ClassSounds.of(read(SettingName.CLASSES_SOUNDS)),
        )
    }
}

private val SPEECH_RATES = 0.5f..1.5f
private val SESSION_MINUTES = 3..15

/**
 * Réglages de l'application (persistés localement dans DataStore). L'écriture, la voix et les durées sont celles de la famille, d'avant que chaque enfant ait les siennes :
 * [forChild] donne celles d'un enfant.
 */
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
    /** Les durées de jeu et de pause choisies pour toute la famille, avant que chaque enfant ait les siennes ; nul : jamais choisies. */
    val familyPlay: PlayRule? = null,
    /** Durée de jeu avant la pause, durée de la pause et total de la journée ; ce que les parents n'ont pas choisi suit la classe ([advisedPlay]). */
    val playRule: PlayRule = familyPlay ?: PlayRule(),
    /** L'icône de Klémo dort pendant la pause ; nul : les parents n'ont rien choisi, et cela dépend de l'écran d'accueil du téléphone. */
    val iconSleeps: Boolean? = null,
    /** Dernier conseil lu par les parents, pour chaque enfant ; voir [adviceMark]. */
    val adviceSeen: Set<String> = emptySet(),
    /** Ce que les parents ont réglé pour chaque enfant, par identifiant de profil. */
    val children: Map<Long, ChildSettings> = emptyMap(),
    /** Les parents ont demandé à garder l'historique des jeux ; voir [GameHistory]. */
    val keepsHistory: Boolean = false,
    /** Quand les parents ont réveillé Léo avant l'heure, pour chaque enfant, ces derniers jours. */
    val pausesLifted: Map<Long, List<Long>> = emptyMap(),
    /** Pour un enfant que la lecture fatigue : lettres et mots plus espacés, silences plus longs, moins de mouvement. Demandé enfant par enfant. */
    val readingComfort: Boolean = false,
    /** Pour un enfant qui sait déjà : il peut répondre pendant que Léo pose la question. Demandé enfant par enfant ; voir [isFast]. */
    val fastMode: Boolean = false,
    /** Pour un enfant qui apprend à lire dans un autre ordre, à l'école : le cahier de sons de sa classe. Demandé enfant par enfant ; voir [readingOf]. */
    val classSounds: ClassSounds = ClassSounds(),
) {
    /** Les réglages, vus par cet enfant de cette classe ; à demander à ceux de la famille, jamais à ceux d'un autre enfant. */
    fun forChild(id: Long?, level: SchoolLevel? = schoolLevels[id]): KlemoSettings {
        val his = children[id] ?: ChildSettings()
        return copy(
            letterStyle = his.letterStyle ?: letterStyle,
            speechRate = his.speechRate ?: speechRate,
            sessionMinutes = his.sessionMinutes ?: sessionMinutes,
            playRule = playRuleOf(his, level?.advisedPlay ?: PlayRule()),
            readingComfort = his.readingComfort ?: false,
            fastMode = his.fastMode ?: false,
            classSounds = his.classSounds ?: ClassSounds(),
        )
    }

    /** Des parents qui ont choisi une durée de jeu ne trouvent pas une limite de plus pour la journée : elle ne vient qu'avec les durées conseillées, ou de leur main. */
    private fun playRuleOf(his: ChildSettings, advised: PlayRule): PlayRule {
        val usual = familyPlay ?: advised
        if (his.playMinutes == null && his.restMinutes == null && his.dayMinutes == null) return usual
        return PlayRule(his.playMinutes ?: usual.playMinutes, his.restMinutes ?: usual.restMinutes, his.dayMinutes ?: PlayRule.NO_LIMIT)
    }

    /** Répondre sans attendre : à partir de la grande section, et jamais avec le confort de lecture, qui demande l'inverse. */
    fun isFast(level: SchoolLevel): Boolean = fastMode && !readingComfort && level >= SchoolLevel.GRANDE

    /** Classe de l'enfant : celle choisie, sinon celle que suggèrent les étapes déjà ouvertes. */
    fun levelOf(profile: ChildProfile?): SchoolLevel =
        schoolLevels[profile?.id] ?: SchoolLevel.suggestedFor(profile?.unlockedUpToStep ?: 1)

    /** Dernière étape ouverte à l'enfant : sa classe la limite, sans rien effacer de ce qu'il avait déjà atteint. */
    fun openStepOf(profile: ChildProfile?): Int = (profile?.unlockedUpToStep ?: 1).coerceAtMost(levelOf(profile).maxStep)

    /** Ce que l'enfant sait lire : ce que sa classe a étudié, si ses parents l'ont coché ; sinon les étapes de Klémo, jusqu'à [step]. */
    fun readingOf(profile: ChildProfile?, step: Int = openStepOf(profile)): Reading =
        if (classSounds.active && levelOf(profile).learnsToRead) Reading.of(classSounds.studied, step) else Reading.at(step)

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

    /** Règle l'écriture, la voix ou les durées d'un enfant, et de lui seul. [change] part toujours du dernier réglage enregistré. */
    suspend fun updateChild(profileId: Long, change: (ChildSettings) -> ChildSettings)
    suspend fun setSoundEffectsEnabled(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
    /** Version à proposer aux parents ; vide si l'application est à jour. */
    suspend fun setUpdateAvailable(version: String)

    /** L'enfant a terminé sa leçon numéro [number]. */
    suspend fun finishLesson(track: LessonTrack, number: Int)
    suspend fun setSchoolLevel(profileId: Long, level: SchoolLevel)

    /** [change] part toujours du dernier programme enregistré : deux appuis rapides comptent tous les deux. */
    suspend fun updateProgramme(profileId: Long, change: (CustomProgramme) -> CustomProgramme)
    suspend fun setIconSleeps(sleeps: Boolean)

    /** Le conseil de cet enfant est lu ; [mark] : voir [adviceMark]. */
    suspend fun setAdviceSeen(mark: String)
    suspend fun setKeepsHistory(keeps: Boolean)

    /** Un parent réveille Léo avant l'heure. On s'en souvient une semaine. */
    suspend fun notePauseLifted(profileId: Long, nowMs: Long)

    /** Temps de jeu de l'enfant, à part des autres réglages : il change sans cesse pendant qu'il joue. */
    suspend fun playTime(profileId: Long): PlayTime
    suspend fun setPlayTime(profileId: Long, time: PlayTime)

    /** Ce que Léo a demandé à l'enfant ces dernières séances ; voir [LatelyAsked]. */
    suspend fun latelyAsked(profileId: Long): List<String>
    suspend fun setLatelyAsked(profileId: Long, questions: List<String>)
}

/** Les réglages qu'une sauvegarde emporte ou que deux appareils partagent, par leur nom : il ne change jamais. */
internal object SettingName {
    const val ACTIVE_PROFILE = "active_profile_id"
    const val LETTER_STYLE = "letter_style"
    const val SPEECH_RATE = "speech_rate"
    const val SESSION_MINUTES = "session_minutes"
    /** Jusqu'à la 0.56, sur six étapes : on ne l'écrit plus, voir [LESSONS_LEARNED]. */
    const val LESSONS_DONE = "lessons_done"
    const val LESSONS_LEARNED = "lessons_learned"
    const val SCHOOL_LEVELS = "school_levels"
    const val PROGRAMMES = "programmes"
    const val PLAY_MINUTES = "play_minutes"
    const val REST_MINUTES = "rest_minutes"

    // Les mêmes, enfant par enfant.
    const val LETTER_STYLES = "letter_styles"
    const val SPEECH_RATES = "speech_rates"
    const val SESSIONS_MINUTES = "child_session_minutes"
    const val PLAYS_MINUTES = "child_play_minutes"
    const val RESTS_MINUTES = "child_rest_minutes"
    const val DAYS_MINUTES = "child_day_minutes"
    const val READING_COMFORTS = "child_reading_comfort"
    const val FAST_MODES = "child_fast_mode"
    const val CLASSES_SOUNDS = "child_class_sounds"

    // Depuis la 0.73, d'un appareil à l'autre aussi.
    const val SOUND_EFFECTS = "sound_effects"
    const val HAPTICS = "haptics_enabled"
    const val KEEPS_HISTORY = "keeps_history"
    const val ADVICE_SEEN = "advice_seen"
    const val PAUSES_LIFTED = "pauses_lifted"
    const val LATELY_ASKED = "lately_asked"

    /** Ce que deux appareils partagent, mais qu'une sauvegarde n'emporte pas : elle peut servir à quelqu'un d'autre, qui n'a rien demandé. */
    val ONLY_SHARED = setOf(KEEPS_HISTORY, LATELY_ASKED)
}

/** Une valeur par enfant sur une même ligne : `1:cursive,2:script`. */
internal object ByChildFormat {
    fun write(values: Map<Long, String>): String = values.entries.joinToString(",") { (profileId, value) -> "$profileId:$value" }

    fun read(text: String?): Map<Long, String> =
        text.orEmpty().split(",").mapNotNull { entry -> entry.substringBefore(":", "").toLongOrNull()?.let { it to entry.substringAfter(":") } }.toMap()
}

/** Les réglages, tels qu'une sauvegarde ou un autre appareil les lit et les complète. */
interface SettingsBackup {
    suspend fun snapshot(): Map<String, Any>
    suspend fun playTimes(): Map<Long, PlayTime>

    /** Remplace les réglages donnés, et eux seuls ; une clé inconnue est ignorée. */
    suspend fun restore(values: Map<String, Any>, playTimes: Map<Long, PlayTime>)
}

/** Implémentation DataStore Preferences de [SettingsRepository] avec export/import pour la sauvegarde. */
class Prefs(private val context: Context) : SettingsRepository, SettingsBackup {
    private val kActiveProfile = longPreferencesKey(SettingName.ACTIVE_PROFILE)
    private val kLetterStyle = stringPreferencesKey(SettingName.LETTER_STYLE)
    private val kSpeechRate = floatPreferencesKey(SettingName.SPEECH_RATE)
    private val kSessionMinutes = intPreferencesKey(SettingName.SESSION_MINUTES)
    private val kSoundEffects = booleanPreferencesKey(SettingName.SOUND_EFFECTS)
    private val kHaptics = booleanPreferencesKey(SettingName.HAPTICS)
    private val kUpdateAvailable = stringPreferencesKey("update_available")
    private val kLessonsDone = stringPreferencesKey(SettingName.LESSONS_DONE)
    private val kLessonsLearned = stringPreferencesKey(SettingName.LESSONS_LEARNED)
    private val kSchoolLevels = stringPreferencesKey(SettingName.SCHOOL_LEVELS)
    private val kProgrammes = stringPreferencesKey(SettingName.PROGRAMMES)
    private val kPlayMinutes = intPreferencesKey(SettingName.PLAY_MINUTES)
    private val kRestMinutes = intPreferencesKey(SettingName.REST_MINUTES)
    private val kIconSleeps = booleanPreferencesKey("icon_sleeps")
    private val kAdviceSeen = stringPreferencesKey(SettingName.ADVICE_SEEN)
    private val kKeepsHistory = booleanPreferencesKey(SettingName.KEEPS_HISTORY)
    private val kPausesLifted = stringPreferencesKey(SettingName.PAUSES_LIFTED)
    private val kChildren = ChildSettings().written().keys.map(::stringPreferencesKey)

    override val settings: Flow<KlemoSettings> = context.klemoSettingsStore.data.map { p ->
        KlemoSettings(
            activeProfileId = p[kActiveProfile] ?: 0L,
            letterStyle = LetterStyle.of(p[kLetterStyle]),
            speechRate = p[kSpeechRate] ?: Voice.DEFAULT_SPEECH_RATE,
            sessionMinutes = p[kSessionMinutes] ?: 7,
            soundEffectsEnabled = p[kSoundEffects] ?: true,
            hapticsEnabled = p[kHaptics] ?: true,
            updateAvailable = p[kUpdateAvailable].orEmpty(),
            lessonsDone = allLessons(LessonsDoneFormat.read(p[kLessonsDone]), LessonsDoneFormat.read(p[kLessonsLearned])),
            schoolLevels = SchoolLevelsFormat.read(p[kSchoolLevels]),
            programmes = ProgrammesFormat.read(p[kProgrammes]),
            familyPlay = if (p[kPlayMinutes] == null && p[kRestMinutes] == null) null else PlayRule(p[kPlayMinutes] ?: PlayRule.DEFAULT_PLAY, p[kRestMinutes] ?: PlayRule.DEFAULT_REST),
            iconSleeps = p[kIconSleeps],
            adviceSeen = marksOf(p[kAdviceSeen]),
            children = childrenOf(p),
            keepsHistory = p[kKeepsHistory] ?: false,
            pausesLifted = liftedOf(p),
        )
    }.distinctUntilChanged()

    private fun childrenOf(p: Preferences): Map<Long, ChildSettings> {
        val lines = kChildren.associate { it.name to ByChildFormat.read(p[it]) }
        return lines.values.flatMap { it.keys }.distinct().associateWith { id -> ChildSettings.of { lines[it]?.get(id) } }
    }

    private fun liftedOf(p: Preferences): Map<Long, List<Long>> = ByChildFormat.read(p[kPausesLifted]).mapValues { (_, times) -> times.split(".").mapNotNull { it.toLongOrNull() } }

    private fun marksOf(text: String?): Set<String> = text.orEmpty().split(",").filter { it.isNotEmpty() }.toSet()

    override suspend fun setActiveProfileId(id: Long) {
        context.klemoSettingsStore.edit { it[kActiveProfile] = id }
    }

    override suspend fun updateChild(profileId: Long, change: (ChildSettings) -> ChildSettings) {
        context.klemoSettingsStore.edit { p ->
            val written = change(childrenOf(p)[profileId] ?: ChildSettings()).written()
            for (key in kChildren) {
                val others = ByChildFormat.read(p[key]) - profileId
                val his = written[key.name]
                p[key] = ByChildFormat.write(if (his == null) others else others + (profileId to his))
            }
        }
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
            it[kLessonsLearned] = LessonsDoneFormat.write(LessonsDoneFormat.read(it[kLessonsLearned]).finishing(track, number))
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

    override suspend fun setIconSleeps(sleeps: Boolean) {
        context.klemoSettingsStore.edit { it[kIconSleeps] = sleeps }
    }

    override suspend fun setAdviceSeen(mark: String) {
        // Un conseil par enfant : le dernier remplace le sien, jamais celui d'un autre.
        context.klemoSettingsStore.edit { p -> p[kAdviceSeen] = (marksOf(p[kAdviceSeen]).filterNot { it.substringBefore(":") == mark.substringBefore(":") } + mark).joinToString(",") }
    }

    override suspend fun setKeepsHistory(keeps: Boolean) {
        context.klemoSettingsStore.edit { it[kKeepsHistory] = keeps }
    }

    override suspend fun notePauseLifted(profileId: Long, nowMs: Long) {
        context.klemoSettingsStore.edit { p ->
            val all = liftedOf(p)
            val times = (all + (profileId to all[profileId].orEmpty() + nowMs)).mapValues { (_, times) -> times.filter { nowMs - it in 0 until SpacedReview.WEEK_MS } }
            p[kPausesLifted] = ByChildFormat.write(times.filterValues { it.isNotEmpty() }.mapValues { it.value.joinToString(".") })
        }
    }

    override suspend fun playTime(profileId: Long): PlayTime = playTimes()[profileId] ?: PlayTime()

    /** Une pause venue d'un autre appareil pendant que l'enfant jouait ici reste : il n'a pas fini de jouer, il ne l'a pas encore vue. */
    override suspend fun setPlayTime(profileId: Long, time: PlayTime) {
        context.playTimesStore.edit {
            val times = PlayTimesFormat.read(it[kPlayTimes])
            val unseen = !time.isResting && time.playedMs > 0L && (times[profileId]?.restUntil ?: 0L) > time.lastAt
            if (!unseen) it[kPlayTimes] = PlayTimesFormat.write(times + (profileId to time))
        }
    }

    override suspend fun latelyAsked(profileId: Long): List<String> = context.latelyAskedStore.data.first()[kLatelyAsked(profileId)].orEmpty().split(",").filter { it.isNotEmpty() }

    override suspend fun setLatelyAsked(profileId: Long, questions: List<String>) {
        context.latelyAskedStore.edit { it[kLatelyAsked(profileId)] = questions.joinToString(",") }
    }

    override suspend fun playTimes(): Map<Long, PlayTime> = PlayTimesFormat.read(context.playTimesStore.data.first()[kPlayTimes])

    /** Instantané typé des réglages ; le temps de jeu du moment est à part. */
    override suspend fun snapshot(): Map<String, Any> {
        val p = context.klemoSettingsStore.data.first()
        val saved = listOf(
            kActiveProfile, kLetterStyle, kSpeechRate, kSessionMinutes, kSoundEffects, kHaptics, kLessonsDone, kLessonsLearned, kSchoolLevels, kProgrammes, kPlayMinutes, kRestMinutes,
            kKeepsHistory, kAdviceSeen, kPausesLifted,
        ) + kChildren
        return saved.mapNotNull { key -> p[key]?.let { key.name to it } }.toMap() + (SettingName.LATELY_ASKED to ByChildFormat.write(allAsked()))
    }

    /** Les dernières questions posées à chaque enfant, séparées par des points : une seule ligne, comme les autres réglages. */
    private suspend fun allAsked(): Map<Long, String> = context.latelyAskedStore.data.first().asMap().entries.mapNotNull { (key, asked) ->
        key.name.removePrefix(ASKED).toLongOrNull()?.let { it to asked.toString().replace(',', '.') }
    }.sortedBy { it.first }.toMap()

    override suspend fun restore(values: Map<String, Any>, playTimes: Map<Long, PlayTime>) {
        context.klemoSettingsStore.edit { p ->
            (values[kActiveProfile.name] as? Long)?.let { p[kActiveProfile] = it }
            (values[kLetterStyle.name] as? String)?.let { p[kLetterStyle] = it }
            (values[kSpeechRate.name] as? Float)?.let { p[kSpeechRate] = it.coerceIn(SPEECH_RATES) }
            (values[kSessionMinutes.name] as? Int)?.let { p[kSessionMinutes] = it.coerceIn(SESSION_MINUTES) }
            (values[kLessonsDone.name] as? String)?.let { p[kLessonsDone] = it }
            (values[kLessonsLearned.name] as? String)?.let { p[kLessonsLearned] = it }
            (values[kSchoolLevels.name] as? String)?.let { p[kSchoolLevels] = it }
            (values[kProgrammes.name] as? String)?.let { p[kProgrammes] = it }
            (values[kPlayMinutes.name] as? Int)?.takeIf { it in PlayRule.PLAY_CHOICES }?.let { p[kPlayMinutes] = it }
            (values[kRestMinutes.name] as? Int)?.takeIf { it in PlayRule.REST_CHOICES }?.let { p[kRestMinutes] = it }
            (values[kSoundEffects.name] as? Boolean)?.let { p[kSoundEffects] = it }
            (values[kHaptics.name] as? Boolean)?.let { p[kHaptics] = it }
            (values[kKeepsHistory.name] as? Boolean)?.let { p[kKeepsHistory] = it }
            for (key in kChildren + kAdviceSeen + kPausesLifted) (values[key.name] as? String)?.let { p[key] = it }
        }
        (values[SettingName.LATELY_ASKED] as? String)?.let { asked ->
            context.latelyAskedStore.edit { for ((id, questions) in ByChildFormat.read(asked)) it[kLatelyAsked(id)] = questions.replace('.', ',') }
        }
        context.playTimesStore.edit { it[kPlayTimes] = PlayTimesFormat.write(playTimes) }
    }
}

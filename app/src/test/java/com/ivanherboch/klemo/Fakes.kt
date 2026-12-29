package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.ChildSettings
import com.ivanherboch.klemo.data.CustomProgramme
import com.ivanherboch.klemo.data.GameCount
import com.ivanherboch.klemo.data.GraphemeProgress
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LessonTrack
import com.ivanherboch.klemo.data.PlayedGame
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.SkillProgress
import com.ivanherboch.klemo.data.WordProgress
import com.ivanherboch.klemo.data.finishing
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

/** Les enfants, gardés en mémoire. Lina, 1re de la liste, en est à la première étape. */
internal class FakeProfiles(
    children: List<ChildProfile> = listOf(ChildProfile(1L, "Lina", "avatar_renard", 1000L, unlockedUpToStep = 1)),
) : ProfileRepository {
    val list = MutableStateFlow(children)
    override val profiles: Flow<List<ChildProfile>> = list.map { all -> all.filterNot { it.isDeleted } }
    override val deleted: Flow<List<ChildProfile>> = list.map { all -> all.filter { it.isDeleted } }
    override suspend fun create(name: String, avatarId: String, leftHanded: Boolean, nowMs: Long): Long {
        val id = (list.value.maxOfOrNull { it.id } ?: 0L) + 1
        list.value += ChildProfile(id, name, avatarId, nowMs, leftHanded = leftHanded)
        return id
    }
    override suspend fun edit(id: Long, name: String, avatarId: String, leftHanded: Boolean) =
        change(id) { it.copy(name = name, avatarId = avatarId, leftHanded = leftHanded) }
    override suspend fun setUnlockedStep(id: Long, step: Int) = change(id) { it.copy(unlockedUpToStep = step) }
    override suspend fun delete(id: Long, nowMs: Long) = change(id) { it.copy(deletedAt = nowMs) }
    override suspend fun recover(id: Long) = change(id) { it.copy(deletedAt = 0L) }
    override suspend fun erase(id: Long) { list.value = list.value.filterNot { it.id == id } }

    private fun change(id: Long, how: (ChildProfile) -> ChildProfile) {
        list.value = list.value.map { if (it.id == id) how(it) else it }
    }
}

/** Les progrès, gardés en mémoire. */
internal class FakeProgress : ProgressRepository {
    val graphemes = MutableStateFlow<List<GraphemeProgress>>(emptyList())
    val words = MutableStateFlow<List<WordProgress>>(emptyList())
    val skills = MutableStateFlow<List<SkillProgress>>(emptyList())
    val games = MutableStateFlow<List<PlayedGame>>(emptyList())
    override fun observeGraphemes(profileId: Long): Flow<List<GraphemeProgress>> = graphemes.map { l -> l.filter { it.profileId == profileId } }
    override fun observeWords(profileId: Long): Flow<List<WordProgress>> = words.map { l -> l.filter { it.profileId == profileId } }
    override fun observeSkills(profileId: Long): Flow<List<SkillProgress>> = skills.map { l -> l.filter { it.profileId == profileId } }
    override fun observeGames(profileId: Long, sinceMs: Long): Flow<List<PlayedGame>> = games.map { l -> l.filter { it.profileId == profileId && it.playedAt >= sinceMs } }
    override suspend fun timesPlayed(profileId: Long): List<GameCount> =
        games.value.filter { it.profileId == profileId }.groupBy { it.skillId }.map { (skill, played) -> GameCount(skill, played.count { it.outcome.isNotEmpty() }, played.size) }
    override suspend fun saveGame(game: PlayedGame) { games.value += game }
    override suspend fun saveSkill(progress: SkillProgress) {
        skills.value = skills.value.filterNot {
            it.profileId == progress.profileId && it.schoolLevel == progress.schoolLevel && it.skillId == progress.skillId
        } + progress
    }
    override suspend fun saveGrapheme(progress: GraphemeProgress) {
        graphemes.value = graphemes.value.filterNot { it.profileId == progress.profileId && it.graphemeId == progress.graphemeId } + progress
    }
    override suspend fun markWordRead(profileId: Long, wordId: String, nowMs: Long) { words.value += WordProgress(profileId, wordId, 1, nowMs) }
}

/** Les réglages, gardés en mémoire. L'enfant 1 joue, au CP. */
internal class FakeSettings(
    initial: KlemoSettings = KlemoSettings(activeProfileId = 1L, sessionMinutes = 5, schoolLevels = mapOf(1L to SchoolLevel.CP)),
) : SettingsRepository {
    private val s = MutableStateFlow(initial)
    override val settings: StateFlow<KlemoSettings> = s
    override suspend fun setActiveProfileId(id: Long) { s.value = s.value.copy(activeProfileId = id) }
    override suspend fun updateChild(profileId: Long, change: (ChildSettings) -> ChildSettings) {
        s.value = s.value.copy(children = s.value.children + (profileId to change(s.value.children[profileId] ?: ChildSettings())))
    }
    override suspend fun setSoundEffectsEnabled(enabled: Boolean) { s.value = s.value.copy(soundEffectsEnabled = enabled) }
    override suspend fun setHapticsEnabled(enabled: Boolean) { s.value = s.value.copy(hapticsEnabled = enabled) }
    override suspend fun setUpdateAvailable(version: String) { s.value = s.value.copy(updateAvailable = version) }
    override suspend fun finishLesson(track: LessonTrack, number: Int) { s.value = s.value.copy(lessonsDone = s.value.lessonsDone.finishing(track, number)) }
    override suspend fun setSchoolLevel(profileId: Long, level: SchoolLevel) { s.value = s.value.copy(schoolLevels = s.value.schoolLevels + (profileId to level)) }
    override suspend fun updateProgramme(profileId: Long, change: (CustomProgramme) -> CustomProgramme) {
        s.value = s.value.copy(programmes = s.value.programmes + (profileId to change(s.value.programmes[profileId] ?: CustomProgramme())))
    }
    override suspend fun setIconSleeps(sleeps: Boolean) { s.value = s.value.copy(iconSleeps = sleeps) }
    override suspend fun setAdviceSeen(mark: String) { s.value = s.value.copy(adviceSeen = s.value.adviceSeen + mark) }
    override suspend fun setKeepsHistory(keeps: Boolean) { s.value = s.value.copy(keepsHistory = keeps) }
    override suspend fun notePauseLifted(profileId: Long, nowMs: Long) {
        s.value = s.value.copy(pausesLifted = s.value.pausesLifted + (profileId to s.value.pausesLifted[profileId].orEmpty() + nowMs))
    }
    val playTimes = mutableMapOf<Long, PlayTime>()
    override suspend fun playTime(profileId: Long): PlayTime = playTimes[profileId] ?: PlayTime()
    override suspend fun setPlayTime(profileId: Long, time: PlayTime) { playTimes[profileId] = time }
    val asked = mutableMapOf<Long, List<String>>()
    override suspend fun latelyAsked(profileId: Long): List<String> = asked[profileId].orEmpty()
    override suspend fun setLatelyAsked(profileId: Long, questions: List<String>) { asked[profileId] = questions }
}

/** Le temps de jeu de l'enfant 1. */
internal suspend fun SettingsRepository.setPlayRule(rule: PlayRule) = updateChild(1L) { it.copy(playMinutes = rule.playMinutes, restMinutes = rule.restMinutes, dayMinutes = rule.dayMinutes) }

/** Léo sans haut-parleur : retient ce qu'il aurait dit, et vérifie que tout est enregistré. */
internal class FakeVoice : Voice {
    override val engineInfo = MutableStateFlow(VoiceEngineInfo())
    val speakingState = MutableStateFlow(false)
    override val speaking: StateFlow<Boolean> = speakingState

    /** Ce qu'on a entendu, dans l'ordre ; un bruit s'écrit « ♪ TRAIN ». */
    val heard = mutableListOf<String>()
    var rate = Voice.DEFAULT_SPEECH_RATE
        private set

    /** Vrai : chaque phrase dure jusqu'à ce que le test remette [speakingState] à faux. */
    var holdsSpeech = false
    var unknownNames = emptySet<String>()
    override fun knows(name: String): Boolean = name !in unknownNames

    /** L'empreinte de chaque son ; un test qui n'en parle pas n'a pas à lire les enregistrements. */
    var prints: (String) -> Int? = { null }
    override fun print(text: String): Int? = prints(text)
    override fun prepare() = Unit
    override fun refreshStatus() = Unit
    override fun setSpeechRate(rate: Float) { this.rate = rate }
    override var breathMs = 0L
    override fun say(text: String) {
        hear(text)
        // En dernier : un test qui attend la parole ne doit pas attendre sans fin.
        RecordedVoice.check(text)
    }
    override fun play(noise: Noise) = hear("♪ ${noise.name}")
    override fun stop() = Unit

    private fun hear(what: String) {
        heard += what
        if (holdsSpeech) speakingState.value = true
    }
}

/** Une voix qui ne parle pas et ne retient rien : [hear] reçoit chaque phrase. */
internal class SilentVoice(private val hear: (String) -> Unit) : Voice {
    override val engineInfo = MutableStateFlow(VoiceEngineInfo())
    override val speaking = MutableStateFlow(false)

    /** Aucun silence entre deux phrases : personne n'écoute, et les attendre, même pour de faux, prendrait le quart du temps. */
    override var breathMs = -60_000L
    override fun prepare() = Unit
    override fun refreshStatus() = Unit
    override fun setSpeechRate(rate: Float) = Unit
    override fun stop() = Unit
    override fun play(noise: Noise) = Unit
    override fun say(text: String) = hear(text)
}

package com.ivanherboch.klemo.feature.exercise

import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.JOURNAL_DAYS
import com.ivanherboch.klemo.content.LatelyAsked
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.LessonKey
import com.ivanherboch.klemo.content.LessonPath
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.Reading
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.content.aloneToday
import com.ivanherboch.klemo.content.confusionsOf
import com.ivanherboch.klemo.content.hasLessons
import com.ivanherboch.klemo.content.hesitationsOf
import com.ivanherboch.klemo.content.latestOutcomes
import com.ivanherboch.klemo.content.remembered
import com.ivanherboch.klemo.data.ActiveProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.SkillProgress
import com.ivanherboch.klemo.data.acquiredBefore
import com.ivanherboch.klemo.data.bySkill
import com.ivanherboch.klemo.data.of
import com.ivanherboch.klemo.data.skillsFor
import com.ivanherboch.klemo.data.toStates
import com.ivanherboch.klemo.data.toTraces
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Prépare une séance : ce que sait l'enfant se relit à la source, puis ses jeux se composent hors du fil de l'écran ([work]). */
internal class SessionOpening(
    private val profileRepo: ProfileRepository,
    private val progressRepo: ProgressRepository,
    private val settingsRepo: SettingsRepository,
    private val scope: CoroutineScope,
    private val clockMs: () -> Long,
    private val work: CoroutineContext,
    private val history: GameHistory?,
) {
    /** Pour chaque enfant, ce que Léo vient de lui demander, tant que Klémo reste ouvert ; une fois fermé, il s'en rappelle encore une partie ([remembered]). */
    private val lately = mutableMapOf<Long?, LatelyAsked>()

    /** [learnt] : la leçon que l'enfant vient d'apprendre, pour les syllabes et les mots. */
    suspend fun open(child: ActiveProfile, mode: SessionMode, step: Int, learnt: LessonKey): Pair<Player, ExerciseSessionState> {
        val now = clockMs()
        val rows = child.read(progressRepo::observeSkills)
        val player = seat(child, step, rows)
        val games = child.read { progressRepo.observeGames(it, now - JOURNAL_DAYS * SpacedReview.DAY_MS) }
        val played = child.active?.let { progressRepo.timesPlayed(it.id) }.orEmpty().bySkill()
        val asked = lately.getOrPut(child.active?.id) { LatelyAsked(child.active?.let { settingsRepo.latelyAsked(it.id) }.orEmpty()) }
        val (lesson, skills, composed) = withContext(work) {
            val reading = child.settings.readingOf(child.active, step)
            val lesson = if (mode.hasLessons) Lessons.of(mode, learnt, reading) else null
            val worked = player.sounds.values.filter { it.successDays > 0 }.map { it.graphemeId }.toSet()
            fun lessonFor(kind: SessionMode) = lesson?.takeIf { it.mode == kind } ?: lessonToReview(kind, reading, child, worked)
            val journal = games.toTraces().filter { it.level == child.level && it.playedAt <= now }
            val skills = SkillBook(player.skills, now, journal.hesitationsOf(), journal.confusionsOf(), journal.latestOutcomes(), rows.acquiredBefore(child.level), played = played, aloneToday = journal.aloneToday(now))
            val composed = StepGenerator.compose(
                step = step,
                mode = mode,
                sessionMinutes = child.settings.sessionMinutes,
                graphemeStates = player.sounds,
                nowMs = now,
                syllables = lessonFor(SessionMode.SYLLABLES),
                words = lessonFor(SessionMode.WORDS),
                level = child.level,
                firstName = child.active?.name.orEmpty(),
                skills = skills,
                programme = child.programme,
                lately = asked,
                reading = reading,
            )
            Triple(lesson, skills, composed)
        }
        asked.add(composed.exercises)
        child.active?.let { settingsRepo.setLatelyAsked(it.id, asked.latest(child.level.remembered)) }
        val session = SessionEngine.start(mode, composed.exercises, lesson, sure = player.skills.values.filter { it.isAcquired }.map { it.skill }.toSet(), spares = composed.spares)
        child.active?.let {
            val about = mapOf("step" to step, "minutes" to child.settings.sessionMinutes, "programme" to child.programme.joinToString { skill -> skill.id })
            history?.opens(it, child.level, session, skills, about, now)
        }
        return player to session
    }

    /** [child] s'assied pour jouer. */
    suspend fun seat(child: ActiveProfile, step: Int, rows: List<SkillProgress>? = null) = Player(
        child, step,
        skills = (rows ?: child.read(progressRepo::observeSkills)).skillsFor(child.level),
        sounds = child.read(progressRepo::observeGraphemes).toStates(),
        profileRepo, progressRepo, settingsRepo, scope, clockMs, history,
    )

    private suspend fun <T> ActiveProfile.read(query: (profileId: Long) -> Flow<List<T>>): List<T> = active?.let { query(it.id).first() }.orEmpty()

    /** Hors leçon, on pioche parmi les leçons déjà faites, les suivantes toutes proches et celles dont l'enfant connaît les lettres : les séances varient sans rien montrer de trop loin. */
    private fun lessonToReview(mode: SessionMode, reading: Reading, child: ActiveProfile, worked: Set<String>): Lesson =
        LessonPath(mode, reading, child.settings.lessonsDone.of(child.active?.id, mode)).nearby(ahead = NEARBY_LESSONS, worked).random()

    private companion object {
        /** Leçons à venir que la séance « Jouer » peut déjà faire découvrir. */
        const val NEARBY_LESSONS = 3
    }
}

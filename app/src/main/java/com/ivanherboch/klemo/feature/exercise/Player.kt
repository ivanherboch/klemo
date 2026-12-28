package com.ivanherboch.klemo.feature.exercise

import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.Lesson
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.data.ActiveProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.LessonTrack
import com.ivanherboch.klemo.data.ProfileRepository
import com.ivanherboch.klemo.data.ProgressRepository
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.data.knowsStep
import com.ivanherboch.klemo.data.playedGame
import com.ivanherboch.klemo.data.toProgress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * L'enfant qui joue, le même du début à la fin de la séance : sa classe, ce qu'il savait en s'asseyant ([skills], [sounds]) et ce qu'il apprend, enregistré à mesure.
 * Ce qu'il sait est tenu à jour en mémoire tout de suite : deux jeux du même savoir-faire peuvent se suivre.
 */
internal class Player(
    private val child: ActiveProfile,
    /** L'étape de lecture de la séance. */
    private val step: Int,
    skills: Map<Skill, SkillState>,
    sounds: Map<String, GraphemeState>,
    private val profileRepo: ProfileRepository,
    private val progressRepo: ProgressRepository,
    private val settingsRepo: SettingsRepository,
    private val scope: CoroutineScope,
    private val clockMs: () -> Long,
    private val history: GameHistory? = null,
) {
    val level: SchoolLevel = child.level
    var skills = skills
        private set
    var sounds = sounds
        private set
    val id: Long? = child.active?.id

    /** Ses parents le laissent répondre sans attendre la fin de la question. */
    val isFast: Boolean = child.settings.isFast(child.level)

    /** Pour le journal : depuis quand l'exercice est à l'écran, et comment il s'est fini. */
    private var shownAt = clockMs()

    /** Pour « Derniers jeux » : ce qui rattache ses images à l'exercice en cours. */
    private var seen = clockMs()
    private var outcome: Outcome? = null

    /** Un exercice réussi : ses sons et son mot. */
    fun succeeded(ex: Exercise) {
        val id = id ?: return
        val now = clockMs()
        val before = ex.targetGraphemeIds.distinct().map(::sound)
        val after = before.map { SpacedReview.recordSuccess(it, now) }
        remember(after)
        scope.launch {
            for (sound in after) progressRepo.saveGrapheme(sound.toProgress(id))
            ex.targetWordId?.let { progressRepo.markWordRead(id, it, now) }
            if (before.zip(after).any { (old, new) -> !SpacedReview.isMastered(old) && SpacedReview.isMastered(new) }) openNextStep(id)
        }
    }

    /** Un exercice où il a fallu montrer la réponse : ses sons reviendront. Un son acquis le reste. */
    fun needsPractice(ex: Exercise) {
        val id = id ?: return
        val now = clockMs()
        val after = ex.targetGraphemeIds.distinct().map { SpacedReview.recordNeedsPractice(sound(it), now) }
        remember(after)
        scope.launch { for (sound in after) progressRepo.saveGrapheme(sound.toProgress(id)) }
    }

    /** Le savoir-faire travaillé, seul ou avec de l'aide. D'un geste, on ne retient que la date. */
    fun practised(ex: Exercise, outcome: Outcome) {
        val id = id ?: return
        val skill = ex.practises
        if (ex.skill == null && !skill.isGesture) return
        if (!skill.isGesture) this.outcome = outcome
        val before = skills[skill] ?: SkillState(skill)
        // En petite section, deux cartes sont la règle ; ensuite, elles ne prouvent quelque chose que si la question n'a que deux réponses.
        val byChance = level != SchoolLevel.PETITE && ex.isCoinToss && (!ex.isTwoSided || before.difficulty == Difficulty.EASY)
        val next = if (skill.isGesture) before.practised(clockMs()) else before.after(outcome, clockMs(), byChance = byChance)
        skills = skills + (skill to next)
        scope.launch { progressRepo.saveSkill(next.toProgress(id, level)) }
    }

    /** L'enfant revient après une absence : elle ne compte pas dans le temps passé sur l'exercice. */
    fun isBack() {
        shownAt = clockMs()
    }

    /**
     * L'exercice de [session] quitte l'écran : il entre au journal, avec le temps passé dessus. Un appareil oublié sur la table ne compte pas des heures.
     */
    fun leaves(session: ExerciseSessionState, attention: Attention) {
        val id = id ?: return
        val ex = session.current ?: return
        val now = clockMs()
        val seconds = ((now - shownAt) / 1_000L).coerceIn(0L, MOST_SECONDS)
        val game = playedGame(id, level, ex, now, seconds.toInt(), outcome, session.triedWrongIds.firstOrNull())
        child.active?.let { history?.leaves(it, session, seconds.toInt(), outcome, attention.told(), now, attention.asked, seen) }
        shownAt = now
        seen = now
        outcome = null
        scope.launch { progressRepo.saveGame(game) }
    }

    /** Où ranger une image de l'exercice en cours ; voir [GameHistory.picture]. Nul si les parents n'ont pas activé l'historique. */
    suspend fun album(after: Boolean): ((jpeg: ByteArray) -> Unit)? {
        val game = seen
        val child = child.active ?: return null
        val history = history?.takeIf { it.isOn() } ?: return null
        return { jpeg -> history.picture(child, game, after, jpeg) }
    }

    /** [session] est finie, ou l'enfant s'en va. */
    fun ends(session: ExerciseSessionState) {
        child.active?.let { history?.ends(it, session, clockMs()) }
    }

    fun finished(lesson: Lesson) {
        val id = id ?: return
        scope.launch { settingsRepo.finishLesson(LessonTrack(id, lesson.mode, lesson.step), lesson.number) }
    }

    private fun sound(graphemeId: String) = sounds[graphemeId] ?: GraphemeState(graphemeId)

    private fun remember(changed: List<GraphemeState>) {
        sounds = sounds + changed.associateBy { it.graphemeId }
    }

    /**
     * L'étape suivante s'ouvre toute seule quand l'enfant acquiert le dernier son de l'étape en cours, sans dépasser sa classe. À ce moment-là seulement :
     * si les parents reviennent ensuite à une étape déjà finie, c'est leur choix, et un jeu réussi ne le défait pas.
     */
    private suspend fun openNextStep(id: Long) {
        if (step >= level.maxStep || (child.active?.unlockedUpToStep ?: 1) > step) return
        if (progressRepo.observeGraphemes(id).first().knowsStep(step)) profileRepo.setUnlockedStep(id, step + 1)
    }

    private companion object {
        /** Un exercice, même long, ne prend pas plus de trois minutes. */
        const val MOST_SECONDS = 180L
    }
}

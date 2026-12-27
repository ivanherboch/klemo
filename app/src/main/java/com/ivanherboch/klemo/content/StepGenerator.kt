package com.ivanherboch.klemo.content

import kotlin.random.Random

/** Générateur pur Kotlin de séances progressives, pour chaque classe et toutes les étapes (1 à 6). */
object StepGenerator {
    /**
     * [syllables] et [words] : les leçons que la séance fait pratiquer ; aucune syllabe et aucun mot ne vient d'ailleurs au premier tour.
     * [firstName] : en petite et en moyenne section, on commence par les lettres du prénom.
     * [skills] : ce que l'enfant réussit déjà, pour simplifier ou corser chaque jeu sans sortir de sa classe.
     * [programme] : savoir-faire choisis par les parents pour le bouton « Jouer » ; vide, il suit le programme de la classe.
     */
    fun buildSession(
        step: Int,
        mode: SessionMode,
        sessionMinutes: Int,
        graphemeStates: Map<String, GraphemeState>,
        nowMs: Long,
        rng: Random = Random.Default,
        syllables: Lesson = Lessons.at(SessionMode.SYLLABLES, step, 0),
        words: Lesson = Lessons.at(SessionMode.WORDS, step, 0),
        level: SchoolLevel = SchoolLevel.CP,
        firstName: String = "",
        skills: SkillBook = SkillBook(),
        programme: Set<Skill> = emptySet(),
    ): List<Exercise> {
        val safeStep = Progression.safeStep(step).coerceAtMost(level.maxStep)
        val mine = lettersOfName(firstName)
        val letters = when (level) {
            // « Certaines lettres de son prénom » : les trois premières, puis toutes quand l'enfant est à l'aise.
            SchoolLevel.PETITE -> mine.ifEmpty { NURSERY_VOWELS }.let { if (skills.difficulty(Skill.LETTER) == Difficulty.HARD) it else it.take(3) }
            SchoolLevel.MOYENNE -> (mine + NURSERY_VOWELS).distinct()
            else -> Progression.stepOf(safeStep).graphemeIds
        }
        val urgent = prioritizeGraphemes(letters, graphemeStates, nowMs)
        // Le « h » ne s'entend pas, donc ne s'acquiert jamais : il prendrait la première place à chaque séance. Il l'a de temps en temps, pour s'écrire.
        val silent = listOf(Progression.SILENT_H).filter { level > SchoolLevel.MOYENNE && it in urgent && rng.nextInt(urgent.size) > 0 }
        val setup = GameSetup(level, rng, skills, firstName)
        val soFar = SoFar(safeStep)
        val lessons = LessonGames(
            setup = setup,
            soFar = soFar,
            step = safeStep,
            ordered = urgent - silent + silent,
            mastered = graphemeStates.values.filter { SpacedReview.isMastered(it) }.map { it.graphemeId }.toSet(),
            syllableLesson = syllables,
            wordLesson = words,
        )
        val count = exerciseCount(mode, sessionMinutes, level)
        val plan = SessionPlan(setup, soFar, safeStep, lessons)
        val chosen = level.skills.filter { it in programme }
        return if (mode == SessionMode.GUIDED && chosen.isNotEmpty()) plan.programme(chosen, count) else plan.compose(mode, count)
    }

    /** Nombre de jeux, petites leçons non comprises. Une séance complète est plus courte en maternelle, et toutes le sont en petite section. */
    private fun exerciseCount(mode: SessionMode, sessionMinutes: Int, level: SchoolLevel): Int {
        val base = when {
            sessionMinutes <= 5 -> 5
            sessionMinutes <= 7 -> 6
            else -> 7
        }
        return when {
            level == SchoolLevel.PETITE -> if (mode == SessionMode.GUIDED) base else base - 1
            mode != SessionMode.GUIDED -> base
            level.isNursery -> base * 2 - 4
            else -> base * 2 - 2
        }
    }

    /**
     * Sons à revoir aujourd'hui d'abord, puis ceux qui restent à apprendre, l'un après l'autre ; enfin ceux qui sont acquis, chacun à son tour : sans cela, le premier ouvrirait
     * toutes les séances d'un enfant qui les connaît tous.
     */
    private fun prioritizeGraphemes(
        stepGids: List<String>,
        states: Map<String, GraphemeState>,
        nowMs: Long,
    ): List<String> = stepGids.sortedBy { gid ->
        val state = states[gid]
        when {
            state != null && SpacedReview.isDue(state, nowMs) -> 0L
            state != null && SpacedReview.isMastered(state) -> maxOf(2L, state.lastReviewedAt)
            else -> 1L
        }
    }
}

package com.ivanherboch.klemo.content

import kotlin.random.Random

/** Une séance, et en petite section une autre question de chacun de ses savoir-faire ; voir [ExerciseSessionState.spares]. */
class Composed(val exercises: List<Exercise>, val spares: Map<Skill, Exercise>?)

/** Générateur pur Kotlin de séances progressives, pour chaque classe et toutes les étapes de lecture. */
object StepGenerator {
    /**
     * [syllables] et [words] : les leçons que la séance fait pratiquer ; aucune syllabe et aucun mot ne vient d'ailleurs au premier tour.
     * [firstName] : en petite et en moyenne section, on commence par les lettres du prénom.
     * [skills] : ce que l'enfant réussit déjà, pour simplifier ou corser chaque jeu sans sortir de sa classe.
     * [programme] : savoir-faire choisis par les parents pour le bouton « Jouer » ; vide, il suit le programme de la classe.
     * [lately] : ce que les séances d'avant ont demandé.
     * [reading] : ce que l'enfant sait lire ; celles de l'étape [step], à moins qu'il suive le cahier de sons de sa classe.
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
        lately: LatelyAsked = LatelyAsked(),
        reading: Reading = Reading.at(step.coerceAtMost(level.maxStep)),
    ): List<Exercise> = compose(step, mode, sessionMinutes, graphemeStates, nowMs, rng, syllables, words, level, firstName, skills, programme, lately, reading).exercises

    /** La même, avec de quoi reprendre autrement ce qui n'aura pas été compris. */
    fun compose(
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
        lately: LatelyAsked = LatelyAsked(),
        reading: Reading = Reading.at(step.coerceAtMost(level.maxStep)),
    ): Composed {
        val safeStep = Progression.safeStep(step).coerceAtMost(level.maxStep)
        val mine = lettersOfName(firstName)
        val letters = when (level) {
            // « Certaines lettres de son prénom » : les trois premières, puis toutes quand l'enfant est à l'aise.
            SchoolLevel.PETITE -> mine.ifEmpty { NURSERY_VOWELS }.let { if (skills.difficulty(Skill.LETTER) == Difficulty.HARD) it else it.take(3) }
            SchoolLevel.MOYENNE -> (mine + NURSERY_VOWELS).distinct()
            else -> reading.learning
        }
        // À partir de la grande section, le « h » ne s'entend pas, donc ne s'acquiert jamais : il prendrait la première place à chaque séance. Il l'a de temps en temps, pour s'écrire.
        val silent = if (level > SchoolLevel.MOYENNE) letters.filter { it == Progression.SILENT_H } else emptyList()
        val waiting = waiting(letters - silent.toSet(), graphemeStates, nowMs)
        val urgent = inOrder(letters - silent.toSet(), waiting, graphemeStates)
        val setup = GameSetup(level, rng, skills, firstName)
        val soFar = SoFar(safeStep, lately, rituals = if (setup.youngest && rng.nextBoolean()) RITUALS else emptySet())
        val lessons = LessonGames(
            setup = setup,
            soFar = soFar,
            reading = reading,
            ordered = if (rng.nextInt(letters.size) == 0) silent + urgent else urgent + silent,
            isWaiting = waiting.isNotEmpty(),
            mastered = graphemeStates.values.filter { SpacedReview.isMastered(it) }.map { it.graphemeId }.toSet(),
            syllableLesson = syllables,
            wordLesson = words,
        )
        val count = SessionLength.of(level, sessionMinutes).let {
            when (mode) {
                SessionMode.GUIDED -> it.games
                // Une leçon n'a que deux ou trois syllabes, ou deux ou trois mots : plus longue, elle se répéterait.
                SessionMode.SYLLABLES, SessionMode.WORDS -> it.themed.coerceAtMost(LESSON_GAMES)
                else -> it.themed
            }
        }
        val plan = SessionPlan(setup, soFar, reading, lessons)
        val chosen = level.skills.filter { it in programme }
        val exercises = if (mode == SessionMode.GUIDED && chosen.isNotEmpty()) plan.programme(chosen, count) else plan.compose(mode, count)
        return Composed(exercises, spares = if (setup.youngest) plan.spares(exercises) else null)
    }

    /** Les lettres et les sons qui attendent aujourd'hui : ceux à revoir, puis ceux qu'il apprend et n'a pas encore travaillés. Une nouveauté à la fois, mais pas une seule de toute la journée. */
    private fun waiting(letters: List<String>, states: Map<String, GraphemeState>, nowMs: Long): List<String> {
        val (due, others) = letters.partition { states[it]?.let { state -> SpacedReview.isDue(state, nowMs) } == true }
        val learning = others.filter { states[it]?.let(SpacedReview::isMastered) != true }.take(LETTERS_AT_ONCE)
        return due + learning.filter { states[it]?.let { state -> SpacedReview.dayOf(state.lastReviewedAt) == SpacedReview.dayOf(nowMs) } != true }
    }

    /**
     * Celles qui attendent d'abord ; ensuite celles qu'il a déjà vues, chacune à son tour ; enfin les suivantes. Sans ces tours, la même ouvrirait toutes les séances
     * d'un enfant qui en fait dix par jour.
     */
    private fun inOrder(letters: List<String>, waiting: List<String>, states: Map<String, GraphemeState>): List<String> =
        waiting + (letters - waiting.toSet()).sortedBy { states[it]?.lastReviewedAt ?: Long.MAX_VALUE }

    private const val LETTERS_AT_ONCE = 3
    private const val LESSON_GAMES = 7
}

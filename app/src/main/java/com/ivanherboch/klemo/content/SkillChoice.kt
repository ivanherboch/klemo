package com.ivanherboch.klemo.content

/** Ce que la séance contient déjà : ses savoir-faire, ses questions, et le numéro de son prochain exercice. */
internal class SoFar(private val step: Int) {
    val used = mutableSetOf<Skill>()
    private val asked = mutableSetOf<Any>()
    private var position = 0

    fun id() = "s${step}_${position++}"

    /** La séance a déjà demandé exactement cela. */
    fun hasAsked(exercise: Exercise): Boolean = exercise.asks in asked

    /** Elle l'a demandé avec les mêmes mots, peut-être sur une autre image. */
    fun hasSaid(exercise: Exercise): Boolean = wordsOf(exercise) in asked

    fun <E : Exercise> remember(exercise: E): E = exercise.also {
        asked.add(it.asks)
        asked.add(wordsOf(it))
    }

    private fun wordsOf(exercise: Exercise): Any = if (exercise is Exercise.PickCard) exercise.question to exercise.answer else exercise.asks
}

/** Savoir-faire que Klémo propose d'emblée dans chaque classe ; les autres arrivent un par un, chacun avec sa petite leçon. */
internal val SchoolLevel.familiar: Set<Skill>
    get() = if (this == SchoolLevel.PETITE) setOf(
        Skill.VOCABULARY, Skill.BEAT_SYLLABLES, Skill.TRACE_LINES, Skill.GIVE, Skill.SEATS, Skill.SHAPE, Skill.LENGTH, Skill.TIME, Skill.ANIMALS, Skill.BODY, Skill.THINGS,
    ) else setOf(
        Skill.VOCABULARY, Skill.COUNT_SYLLABLES, Skill.JOIN_SYLLABLES, Skill.FIRST_SOUND, Skill.LETTER, Skill.TRACE_LETTER, Skill.QUANTITY, Skill.GIVE, Skill.COMPARE,
        Skill.SHAPE, Skill.DRAW_SHAPE, Skill.PATTERN, Skill.LENGTH, Skill.TIME, Skill.PLACE, Skill.ANIMALS, Skill.BODY, Skill.THINGS,
    ) + when (this) {
        SchoolLevel.PETITE, SchoolLevel.MOYENNE -> emptySet()
        SchoolLevel.GRANDE -> setOf(Skill.SYLLABLE, Skill.CALCULATE, Skill.NUMBER_LINE)
        SchoolLevel.CP -> setOf(Skill.SYLLABLE, Skill.WRITE_SYLLABLE, Skill.WORD, Skill.WRITE_WORD, Skill.CALCULATE, Skill.NUMBER_LINE)
    }

/** Un enseignant n'ouvre pas dix sujets à la fois : une leçon en cours laisse sa place quand elle tient. */
internal val SchoolLevel.mostOpen: Int get() = if (this == SchoolLevel.PETITE) 3 else 4

/** Les leçons en cours : les nouvelles qui ne tiennent pas encore, et ce que sa classe suppose connu mais qui lui résiste. */
internal fun SkillBook.openLessons(level: SchoolLevel): List<Skill> = level.skills.filter { isOpen(it) && (it !in level.familiar || isEasy(it)) }

/** Une nouveauté s'ajoute s'il reste de la place, et si l'enfant réussit assez en ce moment. [opened] : ce que la séance vient déjà d'ouvrir. */
internal fun SkillBook.hasRoom(level: SchoolLevel, opened: Int = 0): Boolean = isConfident && openLessons(level).size + opened < level.mostOpen

/** Ce que la séance fait travailler : une nouveauté s'il y a de la place, et ce que l'enfant a le plus besoin de reprendre, d'affermir ou de revoir. */
internal class SkillChoice(private val setup: GameSetup, private val soFar: SoFar) {
    private val level = setup.level
    private val skills = setup.skills
    private val rng = setup.rng
    private val used get() = soFar.used
    private var explainedAgain = false

    fun isMet(skill: Skill) = skill in level.familiar || skills.isKnown(skill) || skills.wasAcquiredBefore(skill)

    fun pool(vararg domains: Domain) = level.skills.filter { it.domain in domains }

    /** Parmi ce que l'enfant a déjà rencontré, ce dont il a le plus besoin aujourd'hui ; au hasard entre deux besoins égaux. */
    fun next(pool: List<Skill>): Skill {
        val met = pool.filter { isMet(it) || it in used }.ifEmpty { pool }
        return (met - used).ifEmpty { met }.shuffled(rng).minWith(skills.byNeed)
    }

    /** Le savoir-faire s'explique avant de se jouer : il est nouveau, ou il a posé problème un autre jour. Une seule reprise expliquée par séance : trop de leçons lasseraient. */
    fun isExplained(skill: Skill): Boolean = when {
        skill in used -> false
        !isMet(skill) -> true
        else -> skills.awaitsReview(skill) && !explainedAgain.also { explainedAgain = true }
    }

    /** Un savoir-faire de [pool] jamais travaillé, le premier de son domaine dont la marche d'en dessous tient ; nul s'il n'y en a plus, ou pas de place pour lui. */
    fun novelty(pool: List<Skill>): Skill? {
        if (!skills.hasRoom(level, opened = used.count { !isMet(it) && !it.isGesture })) return null
        val unseen = (pool - used).filterNot(::isMet)
        return unseen.filter { skills.isReady(it, level) }.ifEmpty { unseen }.groupBy { it.domain }.values.randomOrNull(rng)?.first()
    }

    /** Le moment de découverte : une nouveauté, sinon ce dont l'enfant a le plus besoin. */
    fun discovery(pool: List<Skill>): Skill = novelty(pool) ?: next(pool)

    /** Quelque chose bloque, vacille, ou vient d'être appris : cela passe avant tout le reste. */
    fun isPressing(pool: List<Skill>): Boolean = isDue(pool, upTo = Need.LEARNING)

    /** Il est temps de revenir à quelque chose que la séance n'a pas encore fait travailler. */
    fun isDue(pool: List<Skill>, upTo: Need = Need.UPKEEP): Boolean = (pool - used).any { isMet(it) && skills.need(it) <= upTo }
}

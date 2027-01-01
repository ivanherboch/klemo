package com.ivanherboch.klemo.content

/**
 * Les dernières questions posées à un enfant, de la plus ancienne à la plus récente. Il enchaîne parfois dix séances en un quart d'heure :
 * une question ne revient que quand toutes les autres de sa leçon ont servi. [before] : ce qu'on en avait gardé ([latest]) avant de fermer Klémo.
 */
class LatelyAsked(before: List<String> = emptyList()) {
    private val questions = LinkedHashSet(before)

    /** De quoi reconnaître les [count] dernières questions une autre fois, sans les garder en toutes lettres. */
    fun latest(count: Int): List<String> = questions.toList().takeLast(count)

    /** Un autre appareil a peut-être fait jouer l'enfant entre-temps : [others], ce qui est gardé maintenant, dans l'ordre. */
    fun meet(others: List<String>) {
        questions.removeAll(others.toSet())
        questions.addAll(others)
        trim()
    }

    /** Le rang de la question que pose [exercise], zéro pour la plus ancienne ; nul si elle n'a pas été posée. */
    internal fun rankOf(exercise: Exercise): Int? = if (questions.isEmpty()) null else exercise.mark.takeIf { it in questions }?.let(questions::indexOf)

    /** L'enfant joue [exercises]. */
    fun add(exercises: List<Exercise>) {
        val asked = exercises.map { it.mark }.toSet()
        questions.removeAll(asked)
        questions.addAll(asked)
        trim()
    }

    private fun trim() {
        while (questions.size > MOST) questions.remove(questions.first())
    }

    companion object {
        /** Une bonne heure de jeu. */
        const val MOST = 300
    }
}

/** Combien de questions Léo retient quand Klémo se ferme. En petite section, retrouver le lendemain une question de la veille rassure ; plus tard, on préfère du nouveau. */
val SchoolLevel.remembered: Int
    get() = when (this) {
        SchoolLevel.PETITE -> 25
        SchoolLevel.MOYENNE -> 80
        SchoolLevel.GRANDE, SchoolLevel.CP -> 300
    }

/** Ce qu'une question dit : les mêmes mots sur une autre image posent la même question. */
private val Exercise.words: Any get() = if (this is Exercise.PickCard) question to answer else asks

/** La même chose, en quelques lettres. */
private val Exercise.mark: String get() = words.toString().hashCode().toUInt().toString(radix = 36)

/** Une comptine se redit une fois, pas huit. */
internal val RECITED = setOf(Skill.COUNTING, Skill.WEEK, Skill.MONTHS)

/** À trois ans, on aime retrouver l'album, la comptine et le tambour de la dernière fois : une séance sur deux, ils peuvent revenir tels quels. */
internal val RITUALS = setOf(Skill.STORY, Skill.COUNTING, Skill.BEAT_SYLLABLES, Skill.HEAR_NOISE, Skill.SEATS)

/**
 * Ce que la séance contient déjà : ses savoir-faire, ses questions, et le numéro de son prochain exercice. [lately] : ce qu'ont demandé les séances d'avant.
 * [rituals] : ce qui peut se redire d'une séance à l'autre.
 */
internal class SoFar(private val step: Int, private val lately: LatelyAsked = LatelyAsked(), private val rituals: Set<Skill> = emptySet()) {
    val used = mutableSetOf<Skill>()
    private val asked = mutableSetOf<Any>()
    private val turns = mutableListOf<Skill>()
    private var position = 0

    /** Celui que la séance a fait le moins souvent, puis il y a le plus longtemps. */
    val byTurn: Comparator<Skill> = compareBy<Skill> { skill -> turns.count { it == skill } }.thenBy { turns.lastIndexOf(it) }

    /** [skill] reviendra à la fin de la séance : inutile de le reprendre d'ici là. */
    fun keepForLater(skill: Skill) {
        turns += skill
    }

    fun id() = "s${step}_${position++}"

    /** La séance a déjà demandé exactement cela. */
    fun hasAsked(exercise: Exercise): Boolean = exercise.asks in asked

    /** Elle l'a demandé avec les mêmes mots, peut-être sur une autre image. */
    fun hasSaid(exercise: Exercise): Boolean = exercise.words in asked

    /** Voir [LatelyAsked.rankOf]. */
    fun rankOf(exercise: Exercise): Int? = if (exercise.practises in rituals) null else lately.rankOf(exercise)

    fun <E : Exercise> remember(exercise: E): E = exercise.also {
        asked.add(it.asks)
        asked.add(it.words)
        turns += it.practises
    }
}

/** Savoir-faire que Klémo propose d'emblée dans chaque classe ; les autres arrivent un par un, chacun avec sa petite leçon. */
internal val SchoolLevel.familiar: Set<Skill> get() = FAMILIAR.getValue(this)

/** Fait une fois pour toutes : composer une séance le demande des milliers de fois. */
private val FAMILIAR: Map<SchoolLevel, Set<Skill>> = SchoolLevel.entries.associateWith { level ->
    if (level == SchoolLevel.PETITE) setOf(
        Skill.VOCABULARY, Skill.BEAT_SYLLABLES, Skill.TRACE_LINES, Skill.GIVE, Skill.SEATS, Skill.SHAPE, Skill.LENGTH, Skill.TIME, Skill.ANIMALS, Skill.BODY, Skill.THINGS,
    ) else setOf(
        Skill.VOCABULARY, Skill.COUNT_SYLLABLES, Skill.JOIN_SYLLABLES, Skill.FIRST_SOUND, Skill.LETTER, Skill.TRACE_LETTER, Skill.QUANTITY, Skill.GIVE, Skill.COMPARE,
        Skill.SHAPE, Skill.DRAW_SHAPE, Skill.PATTERN, Skill.LENGTH, Skill.TIME, Skill.PLACE, Skill.ANIMALS, Skill.BODY, Skill.THINGS,
    ) + when (level) {
        SchoolLevel.PETITE, SchoolLevel.MOYENNE -> emptySet()
        SchoolLevel.GRANDE -> setOf(Skill.SYLLABLE, Skill.CALCULATE, Skill.NUMBER_LINE)
        SchoolLevel.CP -> setOf(Skill.SYLLABLE, Skill.WRITE_SYLLABLE, Skill.WORD, Skill.WRITE_WORD, Skill.CALCULATE, Skill.NUMBER_LINE)
    }
}

/** Assez pour que deux tours ne se ressemblent pas, assez peu pour que rien n'attende longtemps. */
private const val TURNS_MIXED = 5

/**
 * Un enseignant n'ouvre pas dix sujets à la fois : une leçon en cours laisse sa place quand elle tient. La petite section, plus courte, est déjà vue en un mois avec trois ;
 * ailleurs, avec quatre, il en restait un cinquième à découvrir (simulateur, 0.74.0).
 */
internal val SchoolLevel.mostOpen: Int get() = if (this == SchoolLevel.PETITE) 3 else 6

/** Les leçons en cours : les nouvelles qui ne tiennent pas encore, et ce que sa classe suppose connu mais qui lui résiste. */
internal fun SkillBook.openLessons(level: SchoolLevel): List<Skill> = level.skills.filter { isOpen(it) && (it !in level.familiar || isResisting(it)) }

/** Deux leçons en cours de plus pour qui réussit presque tout : sinon, il refait surtout ce qu'il sait déjà. */
internal fun SkillBook.mostOpen(level: SchoolLevel): Int = level.mostOpen + if (isThriving) 2 else 0

/** Une nouveauté s'ajoute s'il reste de la place, et si l'enfant réussit assez en ce moment. [opened] : ce que la séance vient déjà d'ouvrir. */
internal fun SkillBook.hasRoom(level: SchoolLevel, opened: Int = 0): Boolean = isConfident && openLessons(level).size + opened < mostOpen(level)

/** Ce que la séance fait travailler : une nouveauté s'il y a de la place, et ce que l'enfant a le plus besoin de reprendre, d'affermir ou de revoir. */
internal class SkillChoice(private val setup: GameSetup, private val soFar: SoFar) {
    private val level = setup.level
    private val skills = setup.skills
    private val rng = setup.rng
    private val used get() = soFar.used
    private var explainedAgain = false

    fun isMet(skill: Skill) = skill in level.familiar || skills.isKnown(skill) || skills.wasAcquiredBefore(skill)

    fun pool(vararg domains: Domain) = level.skills.filter { it.domain in domains }

    /**
     * Parmi ce que l'enfant a déjà rencontré, ce dont il a le plus besoin aujourd'hui ; au hasard entre deux besoins égaux. Quand tout a servi, chacun revient à son tour.
     * Les jours où il joue beaucoup, plus rien ne presse : l'un des [TURNS_MIXED] qui attendent depuis le plus longtemps, sinon les mêmes jeux se suivraient dans le même ordre
     * à chaque tour ; et une comptine, toujours pareille, ne se récite pas deux fois.
     */
    fun next(pool: List<Skill>): Skill {
        val met = pool.filter { isMet(it) || it in used }.ifEmpty { pool }
        val left = (met - used).let { left -> left.filterNot { it in RECITED && skills.isPlayedToday(it) }.ifEmpty { left } }
        if (left.isEmpty()) return met.minWith(soFar.byTurn)
        val waiting = left.shuffled(rng).sortedWith(skills.byNeed)
        return if (skills.need(waiting.first()) != Need.RESTED) waiting.first() else waiting.take(TURNS_MIXED).random(rng)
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

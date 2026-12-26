package com.ivanherboch.klemo.content

/** Ce que la séance contient déjà : ses savoir-faire, et le numéro de son prochain exercice. */
internal class SoFar(private val step: Int) {
    val used = mutableSetOf<Skill>()
    private var position = 0

    fun id() = "s${step}_${position++}"
}

/** Savoir-faire que Klémo propose d'emblée dans chaque classe ; les autres arrivent un par un, chacun avec sa petite leçon. */
private val SchoolLevel.familiar: Set<Skill>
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

/** Ce que la séance fait travailler : du nouveau, ce qui a posé problème, ou ce qu'il est temps de revoir. */
internal class SkillChoice(private val setup: GameSetup, private val soFar: SoFar) {
    private val level = setup.level
    private val skills = setup.skills
    private val rng = setup.rng
    private val used get() = soFar.used
    private var reviewed = false

    fun isMet(skill: Skill) = skill in level.familiar || skills.isKnown(skill)

    fun pool(vararg domains: Domain) = level.skills.filter { it.domain in domains }

    /** Ce qui a posé problème un autre jour ; quand sa marche d'en dessous résiste aussi, c'est elle qu'on reprend d'abord. */
    private fun waiting(pool: List<Skill>): List<Skill> = pool.filter(skills::awaitsReview).let { due -> due.filter { it.buildsOn !in due } }

    /** Parmi ce que l'enfant a déjà rencontré : ce qui a posé problème un autre jour, sinon ce qu'il est le plus temps de revoir. */
    fun next(pool: List<Skill>): Skill {
        val met = pool.filter { isMet(it) || it in used }.ifEmpty { pool }
        val left = (met - used).ifEmpty { met }
        return waiting(left).ifEmpty { left.shuffled(rng).sortedByDescending(skills::urgency).take(((left.size + 2) / 3).coerceAtMost(4)) }.random(rng)
    }

    /** Le savoir-faire s'explique avant de se jouer : il est nouveau, ou il a posé problème un autre jour. Une reprise par séance, pas plus. */
    fun isExplained(skill: Skill): Boolean = when {
        skill in used -> false
        !isMet(skill) -> true
        else -> skills.awaitsReview(skill) && !reviewed.also { reviewed = true }
    }

    /**
     * Le moment de découverte : un savoir-faire de [pool] jamais travaillé, le premier de son domaine dont la marche d'en dessous tient. Ce qui a posé problème a sa propre place ([pending]) et
     * ne prend celle-ci que si trop de choses résistent ; quand tout est connu, c'est ce qui attend depuis le plus longtemps.
     */
    fun discovery(pool: List<Skill>): Skill {
        val left = pool - used
        val review = waiting(left).randomOrNull(rng)
        val unseen = left.filterNot(::isMet)
        val fresh = unseen.filter(::isReady).ifEmpty { unseen }.groupBy { it.domain }.values.randomOrNull(rng)?.first() ?: left.filter(::isUnplayed).randomOrNull(rng)
        return (if (skills.isOverloaded) review ?: fresh else fresh ?: review) ?: next(pool)
    }

    private fun isReady(skill: Skill) = skills.isReady(skill) { isMet(it) || it !in level.skills }

    fun isUnplayed(skill: Skill) = skills.lastPlayedAt(skill) == 0L

    /** Ce qui a posé problème un autre jour et que la séance n'a pas encore repris. */
    fun pending(pool: List<Skill>): Skill? = if (reviewed) null else waiting(pool - used).randomOrNull(rng)
}

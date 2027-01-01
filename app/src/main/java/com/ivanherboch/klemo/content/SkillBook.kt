package com.ivanherboch.klemo.content

import java.time.ZoneId
import java.util.EnumMap

/**
 * Ce qu'un enseignant particulier ferait d'un savoir-faire aujourd'hui, du plus pressé au moins pressé : rappeler la leçon de la dernière fois,
 * reprendre ce qui bloque et la marche d'en dessous, revérifier ce qui vacille, faire suivre les autres leçons en cours, essayer ce que sa classe suppose connu,
 * puis entretenir le reste.
 */
enum class Need { RECALL, STRUGGLING, WAVERING, LEARNING, UNSEEN, UPKEEP, RESTED }

/**
 * Ce que l'enfant sait déjà faire au moment de composer une séance ; un jeu jamais rencontré a la difficulté de sa classe.
 * [hesitations] : dans chaque savoir-faire, ce qui le fait encore hésiter (« 6 », « le triangle ») ; [confusions] : ce qu'il prend l'un pour l'autre.
 * [latest] : comment se sont finis ses derniers jeux, toutes leçons confondues ; [before] : ce qui était acquis dans une classe précédente.
 * [played] : combien de fois il a joué à chaque savoir-faire ; nul quand on ne le sait pas. [today] : comment se sont finis ses jeux d'aujourd'hui.
 */
class SkillBook(
    private val states: Map<Skill, SkillState> = emptyMap(),
    private val nowMs: Long = 0L,
    private val hesitations: Map<Skill, Set<String>> = emptyMap(),
    private val confusions: Map<Skill, List<Confusion>> = emptyMap(),
    private val latest: List<Outcome> = emptyList(),
    private val before: Set<Skill> = emptySet(),
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val played: Map<Skill, Int>? = null,
    private val today: Map<Skill, List<Outcome>> = emptyMap(),
) {
    /** Depuis combien de délais chacun attend, voir [SkillState.waited] : lu à chaque comparaison, et le calendrier est lent à consulter. */
    private val waited: Map<Skill, Double> by lazy { states.mapValuesTo(EnumMap(Skill::class.java)) { (_, state) -> state.waited(nowMs, zone) } }

    private val needs: Map<Skill, Need> by lazy { states.mapValuesTo(EnumMap(Skill::class.java)) { (skill, state) -> needOf(skill, state) } }

    private fun isDue(skill: Skill): Boolean = (waited[skill] ?: 0.0) >= 1.0

    /** Celle des jeux d'aujourd'hui : un cran de moins que ce qu'il a atteint quand il peine. */
    fun difficulty(skill: Skill): Difficulty = reached(skill).let { if (isSoftened(skill)) Difficulty.entries[it.ordinal - 1] else it }

    private fun reached(skill: Skill): Difficulty = states[skill]?.difficulty ?: Difficulty.NORMAL

    /**
     * Il peine en ce moment, et rien n'est encore gagné dans ce savoir-faire : ses jeux s'adoucissent sans attendre qu'il s'y trompe deux fois de suite.
     * Dès qu'il va mieux, ils reprennent leur difficulté, qui n'a pas changé.
     */
    fun isSoftened(skill: Skill): Boolean = !isConfident && !skill.isGesture && states[skill]?.let { !it.isAcquired && it.difficulty != Difficulty.EASY && it.streak == 0 && it.successDays == 0 } == true

    /** Klémo a dû lui simplifier ce savoir-faire. */
    fun isResisting(skill: Skill): Boolean = reached(skill) == Difficulty.EASY

    fun isEasy(skill: Skill): Boolean = difficulty(skill) == Difficulty.EASY

    fun isKnown(skill: Skill): Boolean = skill in states

    /** Acquis l'année d'avant : dans cette classe, on le vérifie sans le réexpliquer. */
    fun wasAcquiredBefore(skill: Skill): Boolean = skill in before

    /** La leçon tient ; voir [SkillState.holds]. */
    fun holds(skill: Skill): Boolean = states[skill]?.holds == true

    /** De quoi reprendre ses questions là où elles en étaient ; nul quand on ne le sait pas. */
    fun timesPlayed(skill: Skill): Int? = played?.let { it[skill] ?: 0 }

    fun lastPlayedAt(skill: Skill): Long = states[skill]?.lastPlayedAt ?: 0L

    fun isPlayedToday(skill: Skill): Boolean = states[skill]?.let { it.lastPlayedAt > 0 && SpacedReview.dayOf(it.lastPlayedAt, zone) == SpacedReview.dayOf(nowMs, zone) } == true

    fun hesitationsIn(skill: Skill): Set<String> = hesitations[skill].orEmpty()

    fun mixesUp(skill: Skill, one: String, other: String): Boolean = confusions[skill].orEmpty().any { it.pairs(one, other) }

    /** Ce qui a posé problème un autre jour, à reprendre avec sa petite leçon. */
    fun awaitsReview(skill: Skill): Boolean = isResisting(skill) && isDue(skill)

    /** Sa marche d'en dessous tient : il peut découvrir ce savoir-faire sans perdre pied. Une marche qui n'est pas dans cette classe est supposée franchie. */
    fun isReady(skill: Skill, level: SchoolLevel): Boolean = skill.buildsOn.let { base ->
        base == null || base !in level.skills || base in before || states[base]?.let { base.isGesture || it.holds } == true
    }

    fun need(skill: Skill): Need = needs[skill] ?: Need.UNSEEN

    private fun needOf(skill: Skill, state: SkillState): Need = when {
        !isDue(skill) -> Need.RESTED
        skill.isGesture -> Need.UPKEEP
        skill in shaky -> Need.STRUGGLING
        state.isAcquired -> if (state.stumbles > 0) Need.WAVERING else Need.UPKEEP
        state.recent.size <= FIRST_GAMES && !state.holds -> Need.RECALL
        state.difficulty == Difficulty.EASY -> Need.STRUGGLING
        state.holds -> Need.UPKEEP
        else -> Need.LEARNING
    }

    /**
     * Du plus pressé au moins pressé ; à besoin égal, la marche d'en dessous d'abord, puis ce qui attend depuis le plus longtemps au regard de son délai.
     * Les délais se comptent en jours : pour ce qu'il a déjà fait aujourd'hui, celui qui vient de servir passe après tous les autres.
     */
    val byNeed: Comparator<Skill> = compareBy(::need, ::waitsForItsBase).thenByDescending { waited[it] ?: 0.0 }.thenByDescending(::sinceLastPlayed)

    /** Le temps passé depuis le dernier jeu ; il compte double pour ce qui n'est pas acquis, qui revient ainsi deux fois plus souvent que le reste. */
    private fun sinceLastPlayed(skill: Skill): Long {
        val state = states[skill] ?: return 0L
        return (nowMs - state.lastPlayedAt) * if (skill.isGesture || state.isAcquired) 1 else 2
    }

    /** Combien de fois il y a joué aujourd'hui. */
    fun timesToday(skill: Skill): Int = today[skill].orEmpty().size

    /** Joué du premier coup aujourd'hui, la dernière fois et [times] fois au moins : sa petite leçon n'apprendrait plus rien. */
    fun succeededToday(skill: Skill, times: Int = 1): Boolean =
        (times == 1 || today[skill].orEmpty().count { it == Outcome.ALONE } >= times) && isPlayedToday(skill) && states[skill]?.recent?.lastOrNull() == Outcome.ALONE

    /**
     * Léo a dû montrer la réponse la dernière fois, et pour la première fois : à reprendre dès la séance suivante, le plus récent d'abord. S'il a fallu la montrer deux fois de suite,
     * insister découragerait : ce sera à son heure.
     */
    val toResume: List<Skill>
        get() = states.values.filter { !it.skill.isGesture && it.recent.lastOrNull() == Outcome.SHOWN && it.recent.dropLast(1).lastOrNull() != Outcome.SHOWN }
            .sortedByDescending { it.lastPlayedAt }.map { it.skill }

    /** Les deux bloquent, ou les deux sont à voir : on commence par celle du dessous, si elle se travaille encore. */
    private fun waitsForItsBase(skill: Skill): Boolean {
        val base = skill.buildsOn?.takeIf { it.until >= skill.from } ?: return false
        return need(skill).let { (it == Need.STRUGGLING || it == Need.UNSEEN) && need(base) == it }
    }

    /** Les marches pas encore acquises de ce qui résiste. */
    private val shaky: Set<Skill> by lazy { states.values.filter { it.ease == Ease.WEAK }.mapNotNull { it.skill.buildsOn }.filter { states[it]?.isAcquired != true }.toSet() }

    /** La leçon est en cours : ni acquise, ni réussie deux jours différents. Au bout de quelques jeux, elle laisse sa place : elle reviendra, mais n'empêche plus d'avancer. */
    fun isOpen(skill: Skill): Boolean = states[skill]?.let { !skill.isGesture && !it.holds && it.recent.size < SkillState.MEMORY } == true

    /** Il réussit assez, ces temps-ci, pour qu'une nouveauté ne le noie pas ; faute de jeux pour en juger, on lui fait confiance. */
    val isConfident: Boolean get() = latest.size < LATEST_GAMES || latest.count { it == Outcome.ALONE } * 10 >= latest.size * 7

    /** Il réussit presque tout : de quoi lui ouvrir plus de leçons. Dix jeux au moins pour le dire. */
    val isThriving: Boolean get() = latest.size >= LATEST_GAMES && latest.count { it == Outcome.ALONE } * 10 >= latest.size * 9

    companion object {
        /** Le jour de sa découverte, une leçon se joue une fois, puis une seconde plus loin dans la séance. */
        private const val FIRST_GAMES = 2

        /** Environ deux séances : de quoi dire s'il est en forme, sans remonter trop loin. */
        const val LATEST_GAMES = 10
    }
}

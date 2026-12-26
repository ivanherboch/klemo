package com.ivanherboch.klemo.content

import java.time.ZoneId

/** Un conseil aux parents, tiré de ce que l'enfant réussit ou non. Klémo ne l'applique jamais de lui-même. */
sealed interface Advice {
    /** [skills] : ce qui résiste, à travailler un moment avant le reste ; [bases] : ce sur quoi cela s'appuie et qui n'est pas encore acquis. */
    data class Focus(val skills: List<Skill>, val bases: List<Skill> = emptyList()) : Advice

    /** Les leçons choisies ne posent plus de problème : place au programme complet. */
    data object FullProgramme : Advice

    data class GoUp(val level: SchoolLevel) : Advice

    data class GoDown(val level: SchoolLevel) : Advice

    /** Pour ne signaler aux parents qu'un conseil d'une autre sorte que le dernier qu'ils ont lu. */
    val kind: String
        get() = when (this) {
            is Focus -> "focus"
            FullProgramme -> "full"
            // « up_ » : l'ancien conseil, donné trop tôt. Un parent qui l'a lu doit voir celui-ci.
            is GoUp -> "ready_${level.id}"
            is GoDown -> "down_${level.id}"
        }
}

/** Un programme de quelques leçons se tient ; de dix, non. */
private const val MOST_FOCUS = 4

/** En dessous, tout ne va pas mal : on renforce ces leçons au lieu de changer de classe. De même avant d'avoir vu le tiers de la classe : il débute. */
private const val WEAK_TO_GO_DOWN = 5

/**
 * Le conseil du moment pour un enfant de la classe [level], ou rien : un seul à la fois, et seulement quand il a assez joué.
 * [states] : ses savoir-faire dans cette classe ; [chosen] : les leçons que ses parents ont choisies pour « Jouer », s'il y en a.
 */
fun adviceFor(level: SchoolLevel, states: Collection<SkillState>, chosen: Set<Skill> = emptySet(), zone: ZoneId = ZoneId.systemDefault()): Advice? {
    val judged = level.skills.filterNot { it.isGesture }.toSet()
    val met = states.filter { it.skill in judged }
    val weak = met.filter { it.ease == Ease.WEAK }
    val above = SchoolLevel.entries.getOrNull(level.ordinal + 1)
    val below = SchoolLevel.entries.getOrNull(level.ordinal - 1)
    return when {
        // Tout, sans exception : ce qui manquerait ici lui manquerait plus encore l'année d'après.
        above != null && met.size == judged.size && met.all { it.isSolid(zone) } && states.map { it.skill }.containsAll(level.skills) -> Advice.GoUp(above)
        below != null && met.size * 3 >= judged.size && weak.size >= WEAK_TO_GO_DOWN && weak.size * 2 >= met.size -> Advice.GoDown(below)
        chosen.isNotEmpty() -> Advice.FullProgramme.takeIf {
            val worked = met.filter { it.skill in chosen }
            worked.isNotEmpty() && worked.size == (chosen intersect judged).size &&
                worked.all { it.ease == Ease.STRONG || it.ease == Ease.GROWING && it.recent.size >= SkillState.ENOUGH_GAMES }
        }
        weak.isNotEmpty() -> {
            val focus = weak.sortedByDescending { state -> state.recent.count { it != Outcome.ALONE } }.take(MOST_FOCUS).map { it.skill }.sorted()
            val unsure = met.filter { it.ease != Ease.STRONG }.map { it.skill }.toSet()
            Advice.Focus(focus, bases = focus.mapNotNull { it.buildsOn }.distinct().filter { it in unsure && it !in focus }.take(MOST_FOCUS - focus.size))
        }
        else -> null
    }
}

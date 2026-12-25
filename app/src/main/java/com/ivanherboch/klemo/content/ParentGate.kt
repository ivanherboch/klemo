package com.ivanherboch.klemo.content

import kotlin.random.Random

/**
 * Entrée de l'Espace parents : « Tapez quarante-deux », et l'adulte touche 4 puis 2.
 * Le nombre est écrit en lettres et ne doit JAMAIS être lu à voix haute : un enfant qui connaît ses chiffres ne sait pas encore lequel toucher.
 */
data class ParentCode(val number: Int) {
    val words: String get() = numberWord(number)
    val digits: String get() = number.toString()
}

object ParentGate {
    /** Deux chiffres différents, sans zéro ni « soixante-douze » : l'adulte les tape comme il les lit. */
    val codes: List<ParentCode> = (22..69).filter { it % 10 > 1 && it / 10 != it % 10 }.map(::ParentCode)

    /** Au hasard, mais jamais deux fois de suite le même. */
    fun pick(after: ParentCode? = null, random: Random = Random.Default): ParentCode = (codes - setOfNotNull(after)).random(random)
}

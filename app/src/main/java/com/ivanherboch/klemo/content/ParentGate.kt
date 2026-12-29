package com.ivanherboch.klemo.content

import kotlin.random.Random

/**
 * Entrée de l'Espace parents, et changement d'enfant : « Tapez quarante-deux », et l'adulte touche 4 puis 2.
 * Le nombre est écrit en lettres et ne doit JAMAIS être lu à voix haute : un enfant qui connaît ses chiffres ne sait pas encore lequel toucher.
 */
data class ParentCode(val number: Int) {
    val words: String get() = if (number < 100) numberWord(number) else "${numberWord(number / 100)} cent ${numberWord(number % 100)}"
    val digits: String get() = number.toString()
}

object ParentGate {
    /** Deux chiffres différents, sans zéro ni « soixante-douze » : l'adulte les tape comme il les lit. */
    val codes: List<ParentCode> = (22..69).filter { it % 10 > 1 && it / 10 != it % 10 }.map(::ParentCode)

    /** Trois chiffres différents, pour ce qui ne se rattrape pas : un enfant entré ici par chance n'en aura pas deux fois de suite. */
    val longCodes: List<ParentCode> = (2..9).flatMap { hundreds -> codes.filter { "$hundreds" !in it.digits }.map { ParentCode(hundreds * 100 + it.number) } }

    /** Au hasard, mais jamais deux fois de suite le même ; aussi long que [after]. */
    fun pick(after: ParentCode? = null, random: Random = Random.Default): ParentCode =
        ((if (after != null && after in longCodes) longCodes else codes) - setOfNotNull(after)).random(random)

    /**
     * La première question, après [mistakes] nombres faux depuis la dernière bonne réponse. Un enfant qui recommence sans cesse finirait par tomber juste :
     * à force d'erreurs, il lui faudrait trouver trois chiffres.
     */
    fun first(mistakes: Int, random: Random = Random.Default): ParentCode = if (mistakes < FORGIVEN) pick(random = random) else pickLong(random)

    private const val FORGIVEN = 2

    fun pickLong(random: Random = Random.Default): ParentCode = longCodes.random(random)
}

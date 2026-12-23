package com.ivanherboch.klemo.content

import kotlin.random.Random

/** Un savoir-faire travaillé par un ou plusieurs jeux. [label] : pour les parents ; [id] : enregistré, ne jamais le changer. */
enum class Skill(val id: String, val label: String) {
    LETTER("letter", "Reconnaître une lettre"),
    FIRST_SOUND("first_sound", "Entendre le début d'un mot"),
    COUNT_SYLLABLES("count_syllables", "Compter les syllabes"),
    JOIN_SYLLABLES("join_syllables", "Réunir des syllabes"),
    SYLLABLE("syllable", "Reconnaître une syllabe écrite"),
    WORD("word", "Reconnaître un mot écrit"),
    QUANTITY("quantity", "Reconnaître une quantité"),
    COMPARE("compare", "Comparer deux quantités"),
    CALCULATE("calculate", "Ajouter et enlever"),
    NUMBER_LINE("number_line", "Suivre la suite des nombres"),
    SHAPE("shape", "Reconnaître une forme"),
    PATTERN("pattern", "Continuer un collier"),
    LENGTH("length", "Comparer des longueurs"),
    VOCABULARY("vocabulary", "Associer un mot à son image"),
    ANIMALS("animals", "Connaître les animaux"),
    BODY("body", "Connaître le corps et la famille"),
    THINGS("things", "Savoir à quoi servent les objets"),
    PLACE("place", "Se repérer : sur, sous, à côté"),
    TIME("time", "Le jour, la nuit et les saisons"),
    ;

    companion object {
        private val byId = entries.associateBy { it.id }

        fun of(id: String): Skill? = byId[id]
    }
}

/**
 * Difficulté d'un jeu. [NORMAL] est ce que la classe de l'enfant propose ; les deux autres restent dans son programme :
 * moins de cartes et de petites quantités pour [EASY], plus de cartes et les plus grandes quantités de la classe pour [HARD].
 */
enum class Difficulty { EASY, NORMAL, HARD }

/** Comment un exercice s'est terminé : trouvé du premier coup, trouvé après une aide, ou montré par Léo. */
enum class Outcome { ALONE, HELPED, SHOWN }

/** Où en est un enfant dans un savoir-faire. [streak] : réussites du premier coup d'affilée à cette difficulté ; [stumbles] : aides d'affilée. */
data class SkillState(
    val skill: Skill,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val streak: Int = 0,
    val stumbles: Int = 0,
    val lastPlayedAt: Long = 0L,
) {
    /** Réussi plusieurs fois de suite à la plus grande difficulté de la classe ; une aide isolée ne remet rien en cause. */
    val isAcquired: Boolean get() = difficulty == Difficulty.HARD && streak >= STREAK_UP

    /**
     * Un jeu devient plus facile dès que Léo a dû montrer la réponse, ou après [STUMBLES_DOWN] aides d'affilée.
     * Il ne redevient plus difficile qu'après [STREAK_UP] réussites du premier coup d'affilée : une seule peut être due au hasard.
     */
    fun after(outcome: Outcome, nowMs: Long): SkillState {
        val played = copy(lastPlayedAt = nowMs)
        return when (outcome) {
            Outcome.ALONE -> if (streak + 1 >= STREAK_UP && difficulty != Difficulty.HARD) {
                played.moved(by = 1)
            } else {
                played.copy(streak = (streak + 1).coerceAtMost(STREAK_UP), stumbles = 0)
            }
            Outcome.HELPED -> if (stumbles + 1 >= STUMBLES_DOWN) {
                played.moved(by = -1)
            } else {
                played.copy(streak = if (isAcquired) streak else 0, stumbles = stumbles + 1)
            }
            Outcome.SHOWN -> played.moved(by = -1)
        }
    }

    private fun moved(by: Int): SkillState {
        val rank = (difficulty.ordinal + by).coerceIn(Difficulty.entries.indices)
        return copy(difficulty = Difficulty.entries[rank], streak = 0, stumbles = 0)
    }

    companion object {
        const val STREAK_UP = 3
        const val STUMBLES_DOWN = 2
    }
}

/** Ce que l'enfant sait déjà faire au moment de composer une séance ; un jeu jamais rencontré a la difficulté de sa classe. */
class SkillBook(private val states: Map<Skill, SkillState> = emptyMap(), private val nowMs: Long = 0L) {
    /** Ce qui coince encore, à reprendre une fois dans cette séance. */
    private val toRevisit = states.values.filter { it.difficulty == Difficulty.EASY && day(it.lastPlayedAt) < day(nowMs) }.map { it.skill }.toMutableSet()

    fun difficulty(skill: Skill): Difficulty = states[skill]?.difficulty ?: Difficulty.NORMAL

    fun isEasy(skill: Skill): Boolean = difficulty(skill) == Difficulty.EASY

    /** Ce savoir-faire attend d'être repris : vrai une seule fois, le jeu qui suit s'en charge. */
    fun revisit(skill: Skill): Boolean = toRevisit.remove(skill)

    /** Parmi [options], celles qui attendent d'être reprises. */
    fun <T> toRevisit(options: List<Pair<Skill, T>>): List<Pair<Skill, T>> = options.filter { it.first in toRevisit }

    /** Ce qui a posé problème un autre jour passe devant ; sinon, un jeu au hasard. */
    fun <T> pick(options: List<Pair<Skill, T>>, rng: Random): T {
        val (skill, game) = toRevisit(options).ifEmpty { options }.random(rng)
        toRevisit -= skill
        return game
    }

    private fun day(ms: Long) = ms / SpacedReview.DAY_MS
}

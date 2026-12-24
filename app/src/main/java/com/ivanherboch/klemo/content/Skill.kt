package com.ivanherboch.klemo.content

/** Grands domaines du programme de maternelle, dans l'ordre où les parents les lisent. */
enum class Domain(val label: String) {
    SPEECH("Parler et comprendre"),
    SOUNDS("Entendre les sons des mots"),
    READING("Lettres, lire et écrire"),
    NUMBERS("Les nombres"),
    SHAPES("Formes, tailles et motifs"),
    SPACE_TIME("Le temps et l'espace"),
    WORLD("Découvrir le monde"),
}

/**
 * Un savoir-faire du programme, avec sa petite leçon et ses jeux. Les attendus de chaque classe sont dans `docs/audit-pedagogique.md`.
 * [id] : enregistré, ne jamais le changer. [label] : pour les parents. [from] : première classe où il se travaille.
 * [until] : dernière classe, pour un geste de petite section qui laisse ensuite la place au jeu qui le prolonge.
 * [isGesture] : on trace, on écrit, on récite ou on donne, et rien n'y est jugé ; Klémo ne dit donc jamais qu'il est acquis.
 */
enum class Skill(
    val id: String,
    val label: String,
    val domain: Domain,
    val from: SchoolLevel = SchoolLevel.PETITE,
    val until: SchoolLevel = SchoolLevel.CP,
    val isGesture: Boolean = false,
) {
    VOCABULARY("vocabulary", "Associer un mot à son image", Domain.SPEECH),
    CATEGORY("category", "Ranger les mots par famille", Domain.SPEECH),
    CLOSE_WORDS("close_words", "Distinguer deux mots proches", Domain.SPEECH),
    EMOTIONS("emotions", "Reconnaître les émotions", Domain.SPEECH),
    STORY("story", "Comprendre une petite histoire", Domain.SPEECH),

    BEAT_SYLLABLES("beat_syllables", "Frapper les syllabes d'un mot", Domain.SOUNDS, until = SchoolLevel.PETITE, isGesture = true),
    HEAR_NOISE("hear_noise", "Reconnaître un bruit ou un instrument", Domain.SOUNDS, until = SchoolLevel.PETITE),
    COUNT_SYLLABLES("count_syllables", "Compter les syllabes", Domain.SOUNDS, SchoolLevel.MOYENNE),
    JOIN_SYLLABLES("join_syllables", "Réunir des syllabes", Domain.SOUNDS, SchoolLevel.MOYENNE),
    FIRST_SYLLABLE("first_syllable", "Entendre la même première syllabe", Domain.SOUNDS, SchoolLevel.MOYENNE),
    CHANGE_SYLLABLES("change_syllables", "Enlever ou changer une syllabe", Domain.SOUNDS, SchoolLevel.GRANDE),
    RHYME("rhyme", "Trouver une rime", Domain.SOUNDS, SchoolLevel.GRANDE),
    FIRST_SOUND("first_sound", "Entendre le début d'un mot", Domain.SOUNDS, SchoolLevel.MOYENNE),
    HEAR_SOUND("hear_sound", "Entendre un son dans un mot", Domain.SOUNDS, SchoolLevel.GRANDE),

    FIRST_NAME("first_name", "Reconnaître son prénom", Domain.READING),
    LETTER("letter", "Reconnaître une lettre", Domain.READING),
    LETTER_TWINS("letter_twins", "Relier une lettre dans plusieurs écritures", Domain.READING, SchoolLevel.MOYENNE),
    TRACE_LINES("trace_lines", "Tracer des traits, des ronds et des boucles", Domain.READING, until = SchoolLevel.PETITE, isGesture = true),
    TRACE_LETTER("trace_letter", "Tracer les lettres", Domain.READING, SchoolLevel.MOYENNE, isGesture = true),
    WRITE_LETTER("write_letter", "Écrire une lettre sans tracé à suivre", Domain.READING, SchoolLevel.MOYENNE, isGesture = true),
    SYLLABLE("syllable", "Reconnaître une syllabe écrite", Domain.READING, SchoolLevel.GRANDE),
    WRITE_SYLLABLE("write_syllable", "Écrire une syllabe", Domain.READING, SchoolLevel.GRANDE),
    WORD("word", "Reconnaître un mot écrit", Domain.READING, SchoolLevel.CP),
    WRITE_WORD("write_word", "Écrire un mot", Domain.READING, SchoolLevel.CP),

    QUANTITY("quantity", "Reconnaître une quantité", Domain.NUMBERS),
    GIVE("give", "Donner la bonne quantité", Domain.NUMBERS, isGesture = true),
    SEATS("seats", "Un voyageur pour chaque siège", Domain.NUMBERS, until = SchoolLevel.PETITE, isGesture = true),
    SAME_QUANTITY("same_quantity", "Trouver autant d'objets", Domain.NUMBERS),
    COMPARE("compare", "Comparer deux quantités", Domain.NUMBERS),
    DIGIT("digit", "Lire les chiffres", Domain.NUMBERS),
    TRACE_DIGIT("trace_digit", "Tracer les chiffres", Domain.NUMBERS, SchoolLevel.MOYENNE, isGesture = true),
    WRITE_NUMBER("write_number", "Écrire un nombre en chiffres", Domain.NUMBERS, SchoolLevel.MOYENNE, isGesture = true),
    COUNTING("counting", "Réciter les nombres", Domain.NUMBERS, isGesture = true),
    ONE_MORE("one_more", "Un de plus, un de moins", Domain.NUMBERS),
    DECOMPOSE("decompose", "Trouver ce qui est caché", Domain.NUMBERS),
    CALCULATE("calculate", "Ajouter et enlever", Domain.NUMBERS, SchoolLevel.GRANDE),
    SHARE("share", "Partager en parts égales", Domain.NUMBERS, SchoolLevel.MOYENNE),
    NUMBER_LINE("number_line", "Suivre la suite des nombres", Domain.NUMBERS, SchoolLevel.MOYENNE),
    RANK("rank", "Premier, deuxième, troisième", Domain.NUMBERS, SchoolLevel.MOYENNE),
    MOVE("move", "Avancer et reculer sur une piste", Domain.NUMBERS, SchoolLevel.MOYENNE),

    SHAPE("shape", "Reconnaître une forme", Domain.SHAPES),
    DRAW_SHAPE("draw_shape", "Dessiner une forme", Domain.SHAPES, SchoolLevel.MOYENNE, isGesture = true),
    ASSEMBLY("assembly", "Retrouver un assemblage de formes", Domain.SHAPES),
    PATTERN("pattern", "Continuer un collier", Domain.SHAPES),
    LENGTH("length", "Comparer des longueurs", Domain.SHAPES),
    SORT_SIZE("sort_size", "Ranger du plus court au plus long", Domain.SHAPES, SchoolLevel.MOYENNE),
    WEIGHT("weight", "Comparer lourd et léger", Domain.SHAPES, SchoolLevel.MOYENNE),

    TIME("time", "Le jour, la nuit et les saisons", Domain.SPACE_TIME),
    SEQUENCE("sequence", "Remettre une histoire dans l'ordre", Domain.SPACE_TIME),
    WEEK("week", "Réciter les jours de la semaine", Domain.SPACE_TIME, SchoolLevel.MOYENNE, isGesture = true),
    MONTHS("months", "Réciter les mois de l'année", Domain.SPACE_TIME, SchoolLevel.GRANDE, isGesture = true),
    PLACE("place", "Se repérer : sur, sous, à côté", Domain.SPACE_TIME),
    LEFT_RIGHT("left_right", "La gauche et la droite", Domain.SPACE_TIME, SchoolLevel.GRANDE),
    PATH("path", "Suivre un chemin avec des flèches", Domain.SPACE_TIME, SchoolLevel.GRANDE),
    LANDSCAPE("landscape", "Reconnaître un paysage", Domain.SPACE_TIME, SchoolLevel.GRANDE),

    ANIMALS("animals", "Connaître les animaux", Domain.WORLD),
    PLANTS("plants", "Connaître les plantes", Domain.WORLD),
    BODY("body", "Connaître le corps et la famille", Domain.WORLD),
    SENSES("senses", "Les cinq sens", Domain.WORLD, SchoolLevel.MOYENNE),
    HEALTH("health", "Prendre soin de soi", Domain.WORLD),
    THINGS("things", "Savoir à quoi servent les objets", Domain.WORLD),
    MATTER("matter", "Connaître les matières", Domain.WORLD),
    SAFETY("safety", "Éviter les dangers", Domain.WORLD, SchoolLevel.MOYENNE),
    COLORS("colors", "Connaître les couleurs", Domain.WORLD),
    ;

    companion object {
        private val byId = entries.associateBy { it.id }

        fun of(id: String): Skill? = byId[id]
    }
}

/** Tout ce qui se travaille dans une classe : ce que l'on y découvre, et ce que l'on y consolide des classes d'avant. */
val SchoolLevel.skills: List<Skill> get() = Skill.entries.filter { this in it.from..it.until }

/**
 * Difficulté d'un jeu. [NORMAL] est ce que la classe de l'enfant propose ; les deux autres restent dans son programme :
 * moins de cartes et de petites quantités pour [EASY], plus de cartes et les plus grandes quantités de la classe pour [HARD].
 */
enum class Difficulty { EASY, NORMAL, HARD }

/** Comment un exercice s'est terminé : trouvé du premier coup, trouvé après une aide, ou montré par Léo. */
enum class Outcome { ALONE, HELPED, SHOWN }

/** Comment l'enfant s'en sort dans un savoir-faire, quand il y a assez joué pour qu'on puisse le dire. Dit aux parents, jamais à l'enfant. */
enum class Ease { STRONG, GROWING, WEAK }

/**
 * Où en est un enfant dans un savoir-faire. [streak] : réussites du premier coup d'affilée à cette difficulté ; [stumbles] : aides d'affilée.
 * [recent] : comment se sont finis ses derniers jeux, du plus ancien au plus récent ; vide pour ce qui n'a pas été rejoué depuis la 0.25.0.
 */
data class SkillState(
    val skill: Skill,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val streak: Int = 0,
    val stumbles: Int = 0,
    val lastPlayedAt: Long = 0L,
    val recent: List<Outcome> = emptyList(),
) {
    /** Réussi plusieurs fois de suite à la plus grande difficulté de la classe ; une aide isolée ne remet rien en cause. */
    val isAcquired: Boolean get() = difficulty == Difficulty.HARD && streak >= STREAK_UP

    /**
     * Très bien réussi : presque toujours du premier coup, et jusqu'aux jeux les plus difficiles de la classe.
     * Difficile : même simplifié, et après plusieurs aides ; un seul faux pas ne veut rien dire.
     */
    val ease: Ease
        get() {
            val alone = recent.count { it == Outcome.ALONE }
            return when {
                isAcquired || difficulty == Difficulty.HARD && recent.size >= ENOUGH_GAMES && alone * 4 >= recent.size * 3 -> Ease.STRONG
                difficulty == Difficulty.EASY && (recent.isEmpty() || recent.size - alone >= STUMBLES_DOWN) -> Ease.WEAK
                else -> Ease.GROWING
            }
        }

    /**
     * Un jeu devient plus facile dès que Léo a dû montrer la réponse, ou après [STUMBLES_DOWN] aides d'affilée.
     * Il ne redevient plus difficile qu'après [STREAK_UP] réussites du premier coup d'affilée : une seule peut être due au hasard.
     */
    fun after(outcome: Outcome, nowMs: Long): SkillState {
        val played = copy(lastPlayedAt = nowMs, recent = (recent + outcome).takeLast(MEMORY))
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

    /** Un geste a été refait : rien n'y est jugé. */
    fun practised(nowMs: Long): SkillState = copy(lastPlayedAt = nowMs)

    private fun moved(by: Int): SkillState {
        val rank = (difficulty.ordinal + by).coerceIn(Difficulty.entries.indices)
        return copy(difficulty = Difficulty.entries[rank], streak = 0, stumbles = 0)
    }

    companion object {
        const val STREAK_UP = 3
        const val STUMBLES_DOWN = 2

        /** Jeux qu'il faut pour se prononcer, et jeux dont on se souvient : ce qui était difficile il y a un mois ne compte plus. */
        const val ENOUGH_GAMES = 4
        const val MEMORY = 8
    }
}

/** Ce que l'enfant sait déjà faire au moment de composer une séance ; un jeu jamais rencontré a la difficulté de sa classe. */
class SkillBook(private val states: Map<Skill, SkillState> = emptyMap(), private val nowMs: Long = 0L) {
    fun difficulty(skill: Skill): Difficulty = states[skill]?.difficulty ?: Difficulty.NORMAL

    fun isEasy(skill: Skill): Boolean = difficulty(skill) == Difficulty.EASY

    fun isKnown(skill: Skill): Boolean = skill in states

    fun lastPlayedAt(skill: Skill): Long = states[skill]?.lastPlayedAt ?: 0L

    /** Ce qui a posé problème un autre jour, à reprendre dans cette séance. */
    fun awaitsReview(skill: Skill): Boolean = isEasy(skill) && day(lastPlayedAt(skill)) < day(nowMs)

    /** Trop de choses résistent : on les consolide avant d'en ajouter. */
    val isOverloaded: Boolean get() = states.values.count { it.ease == Ease.WEAK } >= OVERLOAD

    /** Rien ne résiste, et plusieurs savoir-faire sont déjà très bien réussis : il peut découvrir plus vite. */
    val isThriving: Boolean get() = states.values.none { it.ease == Ease.WEAK } && states.values.count { it.ease == Ease.STRONG } >= THRIVE

    private fun day(ms: Long) = ms / SpacedReview.DAY_MS

    private companion object {
        const val OVERLOAD = 4
        const val THRIVE = 3
    }
}

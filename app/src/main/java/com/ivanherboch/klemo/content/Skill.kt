package com.ivanherboch.klemo.content

import java.time.ZoneId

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
    SENTENCE("sentence", "Comprendre qui fait quoi, quand et pourquoi", Domain.SPEECH),
    SYNONYMS("synonyms", "Deux mots pour la même chose", Domain.SPEECH, SchoolLevel.MOYENNE),
    MEANINGS("meanings", "Un mot, plusieurs sens", Domain.SPEECH, SchoolLevel.MOYENNE),
    WORD_FAMILY("word_family", "Deviner un mot grâce à un autre", Domain.SPEECH, SchoolLevel.MOYENNE),
    CHARACTERS("characters", "Les personnages des contes", Domain.SPEECH, SchoolLevel.GRANDE),
    OPPOSITES("opposites", "Trouver le contraire", Domain.SPEECH, SchoolLevel.CP),

    BEAT_SYLLABLES("beat_syllables", "Frapper les syllabes d'un mot", Domain.SOUNDS, until = SchoolLevel.PETITE, isGesture = true),
    HEAR_NOISE("hear_noise", "Reconnaître un bruit ou un instrument", Domain.SOUNDS, until = SchoolLevel.PETITE),
    NUANCE("nuance", "Fort ou doux, aigu ou grave, lent ou rapide", Domain.SOUNDS, SchoolLevel.MOYENNE),
    COUNT_SYLLABLES("count_syllables", "Compter les syllabes", Domain.SOUNDS, SchoolLevel.MOYENNE),
    JOIN_SYLLABLES("join_syllables", "Réunir des syllabes", Domain.SOUNDS, SchoolLevel.MOYENNE),
    FIRST_SYLLABLE("first_syllable", "Entendre la même première syllabe", Domain.SOUNDS, SchoolLevel.MOYENNE),
    CHANGE_SYLLABLES("change_syllables", "Enlever ou changer une syllabe", Domain.SOUNDS, SchoolLevel.MOYENNE),
    RHYME("rhyme", "Trouver une rime", Domain.SOUNDS, SchoolLevel.GRANDE),
    FIRST_SOUND("first_sound", "Entendre le début d'un mot", Domain.SOUNDS, SchoolLevel.MOYENNE),
    HEAR_SOUND("hear_sound", "Entendre un son dans un mot", Domain.SOUNDS, SchoolLevel.GRANDE),
    LOCATE_SOUND("locate_sound", "Situer un son dans un mot", Domain.SOUNDS, SchoolLevel.GRANDE),

    FIRST_NAME("first_name", "Reconnaître son prénom", Domain.READING),
    WRITINGS("writings", "Savoir à quoi sert un écrit", Domain.READING),
    LETTER("letter", "Reconnaître une lettre", Domain.READING),
    LETTER_TWINS("letter_twins", "Relier une lettre dans plusieurs écritures", Domain.READING, SchoolLevel.MOYENNE),
    TRACE_LINES("trace_lines", "Tracer des traits, des cercles et des boucles", Domain.READING, until = SchoolLevel.PETITE, isGesture = true),
    TRACE_LETTER("trace_letter", "Tracer les lettres", Domain.READING, SchoolLevel.MOYENNE, isGesture = true),
    WRITE_LETTER("write_letter", "Écrire une lettre sans tracé à suivre", Domain.READING, SchoolLevel.MOYENNE, isGesture = true),
    SPELL("spell", "Remettre les lettres d'un mot dans l'ordre", Domain.READING, SchoolLevel.MOYENNE),
    SYLLABLE("syllable", "Reconnaître une syllabe écrite", Domain.READING, SchoolLevel.GRANDE),
    WRITE_SYLLABLE("write_syllable", "Écrire une syllabe", Domain.READING, SchoolLevel.GRANDE),
    WORD("word", "Reconnaître un mot écrit", Domain.READING, SchoolLevel.CP),
    WRITE_WORD("write_word", "Écrire un mot", Domain.READING, SchoolLevel.CP),
    ALPHABET("alphabet", "L'ordre alphabétique et les accents", Domain.READING, SchoolLevel.CP),
    AGREEMENT("agreement", "Accorder les mots : un, une, des, je suis", Domain.READING, SchoolLevel.CP),
    READ_SENTENCE("read_sentence", "Lire une phrase", Domain.READING, SchoolLevel.CP),
    ORDER_SENTENCE("order_sentence", "Remettre les mots d'une phrase dans l'ordre", Domain.READING, SchoolLevel.CP),
    PUNCTUATION("punctuation", "La majuscule, le point et la question", Domain.READING, SchoolLevel.CP),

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
    PROBLEM("problem", "Résoudre un petit problème", Domain.NUMBERS),
    GROUPS("groups", "Compter par paquets", Domain.NUMBERS, SchoolLevel.MOYENNE),
    DOUBLES("doubles", "Les doubles et les moitiés", Domain.NUMBERS, SchoolLevel.GRANDE),
    COMPARE_NUMBERS("compare_numbers", "Comparer deux nombres écrits", Domain.NUMBERS, SchoolLevel.GRANDE),
    TENS("tens", "Les dizaines et les unités", Domain.NUMBERS, SchoolLevel.CP),
    NUMBER_WORDS("number_words", "Lire un nombre écrit en lettres", Domain.NUMBERS, SchoolLevel.CP),
    TABLES("tables", "Calculer avec +, − et =", Domain.NUMBERS, SchoolLevel.CP),
    MONEY("money", "Payer avec des euros", Domain.NUMBERS, SchoolLevel.CP),

    SHAPE("shape", "Reconnaître une forme", Domain.SHAPES),
    DRAW_SHAPE("draw_shape", "Dessiner une forme", Domain.SHAPES, SchoolLevel.MOYENNE, isGesture = true),
    ASSEMBLY("assembly", "Retrouver un assemblage de formes", Domain.SHAPES),
    PATTERN("pattern", "Continuer un collier", Domain.SHAPES),
    LENGTH("length", "Comparer des longueurs", Domain.SHAPES),
    SORT_SIZE("sort_size", "Ranger du plus court au plus long", Domain.SHAPES, SchoolLevel.MOYENNE),
    WEIGHT("weight", "Comparer lourd et léger", Domain.SHAPES, SchoolLevel.MOYENNE),
    SOLIDS("solids", "Reconnaître un cube, une boule, un cylindre", Domain.SHAPES, SchoolLevel.MOYENNE),
    CORNERS("corners", "Compter les côtés et les sommets", Domain.SHAPES, SchoolLevel.CP),
    MEASURE("measure", "Mesurer en centimètres", Domain.SHAPES, SchoolLevel.CP),
    DATA("data", "Lire un tableau ou un graphique", Domain.SHAPES, SchoolLevel.CP),

    TIME("time", "Le jour, la nuit et les saisons", Domain.SPACE_TIME),
    SEQUENCE("sequence", "Remettre une histoire dans l'ordre", Domain.SPACE_TIME),
    WEEK("week", "Réciter les jours de la semaine", Domain.SPACE_TIME, SchoolLevel.MOYENNE, isGesture = true),
    MONTHS("months", "Réciter les mois de l'année", Domain.SPACE_TIME, SchoolLevel.GRANDE, isGesture = true),
    DAY_MOMENTS("day_moments", "Le matin, le midi et le soir", Domain.SPACE_TIME, SchoolLevel.MOYENNE),
    CALENDAR("calendar", "Hier, aujourd'hui et demain", Domain.SPACE_TIME, SchoolLevel.MOYENNE),
    DURATION("duration", "Comparer des durées", Domain.SPACE_TIME, SchoolLevel.MOYENNE),
    PAST("past", "Autrefois et aujourd'hui", Domain.SPACE_TIME, SchoolLevel.GRANDE),
    CLOCK("clock", "Lire l'heure", Domain.SPACE_TIME, SchoolLevel.CP),
    PLACE("place", "Se repérer : sur, sous, à côté", Domain.SPACE_TIME),
    LEFT_RIGHT("left_right", "La gauche et la droite", Domain.SPACE_TIME, SchoolLevel.GRANDE),
    PATH("path", "Suivre un chemin avec des flèches", Domain.SPACE_TIME, SchoolLevel.GRANDE),
    LANDSCAPE("landscape", "Reconnaître un paysage", Domain.SPACE_TIME, SchoolLevel.GRANDE),
    TOWN("town", "L'école, le quartier et ses bâtiments", Domain.SPACE_TIME),
    PLAN("plan", "Lire un plan", Domain.SPACE_TIME, SchoolLevel.GRANDE),
    GLOBE("globe", "La Terre, les continents et la France", Domain.SPACE_TIME, SchoolLevel.GRANDE),

    ANIMALS("animals", "Connaître les animaux", Domain.WORLD),
    YOUNG_ANIMALS("young_animals", "Le petit, la femelle et le mâle", Domain.WORLD),
    ANIMAL_LIFE("animal_life", "Savoir comment vivent les animaux", Domain.WORLD, SchoolLevel.MOYENNE),
    LIFE_CYCLE("life_cycle", "Naître et grandir", Domain.WORLD, SchoolLevel.MOYENNE),
    PLANTS("plants", "Connaître les plantes", Domain.WORLD),
    LIVING("living", "Vivant ou non vivant", Domain.WORLD, SchoolLevel.GRANDE),
    BODY("body", "Connaître le corps et la famille", Domain.WORLD),
    JOINTS("joints", "Le genou, le coude, la cheville", Domain.WORLD, SchoolLevel.GRANDE),
    SENSES("senses", "Les cinq sens", Domain.WORLD, SchoolLevel.MOYENNE),
    HEALTH("health", "Prendre soin de soi", Domain.WORLD),
    FOOD("food", "Savoir d'où viennent les aliments", Domain.WORLD, SchoolLevel.CP),
    THINGS("things", "Savoir à quoi servent les objets", Domain.WORLD),
    TOOLS("tools", "Choisir le bon outil", Domain.WORLD),
    MAKING("making", "Fabriquer, étape par étape", Domain.WORLD, SchoolLevel.GRANDE),
    MATTER("matter", "Connaître les matières", Domain.WORLD),
    WATER("water", "L'eau, la glace et les mélanges", Domain.WORLD),
    EXPERIMENTS("experiments", "L'aimant, ce qui flotte et ce qui coule", Domain.WORLD, SchoolLevel.MOYENNE),
    ENVIRONMENT("environment", "Trier et ne pas gaspiller", Domain.WORLD, SchoolLevel.MOYENNE),
    SAFETY("safety", "Éviter les dangers", Domain.WORLD, SchoolLevel.MOYENNE),
    RULES("rules", "Vivre ensemble", Domain.WORLD, SchoolLevel.MOYENNE),
    COLORS("colors", "Connaître les couleurs", Domain.WORLD),
    PICTURES("pictures", "Portrait, paysage ou nature morte", Domain.WORLD, SchoolLevel.GRANDE),
    FRANCE("france", "Les symboles de la France", Domain.WORLD, SchoolLevel.CP),
    ;

    companion object {
        private val byId = entries.associateBy { it.id }

        fun of(id: String): Skill? = byId[id]
    }
}

/** Tout ce qui se travaille dans une classe : ce que l'on y découvre, et ce que l'on y consolide des classes d'avant. */
val SchoolLevel.skills: List<Skill> get() = SKILLS_OF.getValue(this)

/** Fait une fois pour toutes : composer une séance le demande des centaines de fois. */
private val SKILLS_OF = SchoolLevel.entries.associateWith { level -> Skill.entries.filter { level in it.from..it.until } }

/**
 * La marche d'en dessous : ce qu'il faut savoir faire pour que celui-ci ait un sens. On n'ajoute pas avant de savoir ce qui se cache dans un nombre,
 * et on ne lit pas une syllabe sans ses lettres. Une marche qui n'est pas au programme de la classe est supposée franchie.
 */
val Skill.buildsOn: Skill?
    get() = when (this) {
        Skill.CATEGORY, Skill.CLOSE_WORDS, Skill.STORY, Skill.SENTENCE, Skill.SYNONYMS, Skill.MEANINGS -> Skill.VOCABULARY
        Skill.WORD_FAMILY, Skill.OPPOSITES -> Skill.SYNONYMS
        Skill.CHARACTERS -> Skill.STORY
        Skill.COUNT_SYLLABLES -> Skill.BEAT_SYLLABLES
        // On entend les syllabes d'un mot avant d'en entendre les sons.
        Skill.JOIN_SYLLABLES, Skill.FIRST_SYLLABLE, Skill.FIRST_SOUND -> Skill.COUNT_SYLLABLES
        Skill.CHANGE_SYLLABLES -> Skill.JOIN_SYLLABLES
        Skill.RHYME -> Skill.FIRST_SYLLABLE
        Skill.HEAR_SOUND -> Skill.FIRST_SOUND
        Skill.LOCATE_SOUND -> Skill.HEAR_SOUND
        Skill.LETTER_TWINS, Skill.SYLLABLE, Skill.SPELL -> Skill.LETTER
        Skill.ALPHABET -> Skill.LETTER_TWINS
        Skill.WRITE_LETTER -> Skill.TRACE_LETTER
        Skill.WRITE_SYLLABLE, Skill.WORD -> Skill.SYLLABLE
        Skill.WRITE_WORD, Skill.AGREEMENT, Skill.READ_SENTENCE -> Skill.WORD
        Skill.ORDER_SENTENCE, Skill.PUNCTUATION -> Skill.READ_SENTENCE
        Skill.SAME_QUANTITY, Skill.COMPARE, Skill.DIGIT, Skill.ONE_MORE, Skill.RANK -> Skill.QUANTITY
        Skill.DECOMPOSE, Skill.PROBLEM -> Skill.ONE_MORE
        Skill.CALCULATE -> Skill.DECOMPOSE
        Skill.DOUBLES, Skill.TABLES -> Skill.CALCULATE
        Skill.SHARE, Skill.GROUPS -> Skill.SAME_QUANTITY
        Skill.WRITE_NUMBER, Skill.NUMBER_LINE, Skill.TENS -> Skill.DIGIT
        Skill.MOVE, Skill.COMPARE_NUMBERS -> Skill.NUMBER_LINE
        Skill.NUMBER_WORDS, Skill.MONEY -> Skill.TENS
        Skill.ASSEMBLY, Skill.DRAW_SHAPE, Skill.SOLIDS, Skill.CORNERS -> Skill.SHAPE
        Skill.SORT_SIZE, Skill.MEASURE -> Skill.LENGTH
        Skill.DATA -> Skill.COMPARE
        Skill.LEFT_RIGHT -> Skill.PLACE
        Skill.PATH -> Skill.LEFT_RIGHT
        Skill.PLAN -> Skill.PATH
        Skill.GLOBE -> Skill.LANDSCAPE
        Skill.DAY_MOMENTS -> Skill.TIME
        Skill.CLOCK -> Skill.DAY_MOMENTS
        Skill.MONTHS, Skill.CALENDAR -> Skill.WEEK
        Skill.PAST -> Skill.CALENDAR
        Skill.DURATION, Skill.LIFE_CYCLE -> Skill.SEQUENCE
        Skill.YOUNG_ANIMALS, Skill.ANIMAL_LIFE -> Skill.ANIMALS
        Skill.LIVING, Skill.FOOD -> Skill.ANIMAL_LIFE
        Skill.SENSES, Skill.HEALTH, Skill.JOINTS -> Skill.BODY
        Skill.TOOLS, Skill.ENVIRONMENT -> Skill.THINGS
        Skill.MAKING -> Skill.TOOLS
        Skill.WATER, Skill.EXPERIMENTS -> Skill.MATTER
        Skill.FRANCE -> Skill.GLOBE
        else -> null
    }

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
 * [successDays] : jours différents où il a réussi du premier coup, depuis le dernier jeu qu'il a fallu simplifier ; [lastSuccessDay] : le dernier d'entre eux.
 * [acquiredAt] : depuis quand c'est acquis, zéro si ce ne l'est pas ; [reviewStage] : rang, dans [SpacedReview.INTERVAL_DAYS], du délai avant de le vérifier.
 */
data class SkillState(
    val skill: Skill,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val streak: Int = 0,
    val stumbles: Int = 0,
    val lastPlayedAt: Long = 0L,
    val recent: List<Outcome> = emptyList(),
    val successDays: Int = 0,
    val lastSuccessDay: Long = 0L,
    val acquiredAt: Long = 0L,
    val reviewStage: Int = 0,
) {
    /**
     * Réussi plusieurs fois de suite à la plus grande difficulté de la classe, et du premier coup sur plusieurs jours : ce qu'on sait encore le surlendemain
     * est vraiment su. Seuls [MISSES_TO_LOSE] jeux manqués sur les [MEMORY] derniers le remettent en cause.
     */
    val isAcquired: Boolean get() = acquiredAt > 0L

    /**
     * Acquis, encore réussi du premier coup au moins [SOLID_DAYS] jours plus tard, et pas manqué deux fois de suite depuis : on peut bâtir dessus.
     * C'est ce que Klémo demande à toute une classe avant de proposer la suivante. Un faux pas isolé n'y change rien : sur toute une classe, il y en a toujours un quelque part.
     */
    fun isSolid(zone: ZoneId = ZoneId.systemDefault()): Boolean =
        isAcquired && stumbles < STUMBLES_DOWN && lastSuccessDay - SpacedReview.dayOf(acquiredAt, zone) >= SOLID_DAYS

    /** Réussi du premier coup deux jours différents : le lendemain aussi, il savait encore. */
    val holds: Boolean get() = isAcquired || successDays >= HOLD_DAYS

    /** Quand y revenir ; voir [restDays]. */
    val dueAt: Long get() = lastPlayedAt + restDays * SpacedReview.DAY_MS

    /** Le délai est écoulé, d'un jour du calendrier à l'autre. */
    fun isDue(nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean = waited(nowMs, zone) >= 1.0

    /** Le temps passé depuis le dernier jeu, rapporté au délai : 1 quand il est écoulé, 2 quand il l'est deux fois. */
    fun waited(nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Double =
        // Un dernier jeu « à venir » vient d'une date corrigée depuis : ne sachant pas quand c'était, on y revient.
        if (lastPlayedAt > nowMs) 1.0 else (SpacedReview.dayOf(nowMs, zone) - SpacedReview.dayOf(lastPlayedAt, zone)).toDouble() / restDays

    /**
     * Le délai avant d'y revenir : le lendemain tant que c'est neuf, un peu plus tard dès que cela tient, puis de plus en plus tard une fois acquis.
     * Ce qui n'avance pas après [MEMORY] jeux s'espace aussi : insister chaque jour décourage.
     */
    internal val restDays: Int
        get() = when {
            isAcquired -> SpacedReview.INTERVAL_DAYS[reviewStage]
            holds || recent.size >= MEMORY -> REST_DAYS
            else -> 1
        }

    /**
     * Très bien réussi : acquis. Difficile : même simplifié, et après plusieurs aides ; un seul faux pas ne veut rien dire.
     */
    val ease: Ease
        get() = when {
            isAcquired -> Ease.STRONG
            difficulty == Difficulty.EASY && (recent.isEmpty() || recent.count { it != Outcome.ALONE } >= STUMBLES_DOWN) -> Ease.WEAK
            else -> Ease.GROWING
        }

    /**
     * Un jeu devient plus facile dès que Léo a dû montrer la réponse, ou après [STUMBLES_DOWN] aides d'affilée. Ce qui était acquis a droit à l'étourderie :
     * Klémo le vérifie dès le lendemain, et ne le reprend qu'une fois manqué [MISSES_TO_LOSE] fois dans ses [MEMORY] derniers jeux.
     * Il ne redevient plus difficile qu'après [STREAK_UP] réussites du premier coup d'affilée : une seule peut être due au hasard.
     * [byChance] : il n'y avait que deux cartes au choix, là où il en faut trois. Une telle réussite ramène à la difficulté de la classe, mais n'approche pas de l'acquis.
     */
    fun after(outcome: Outcome, nowMs: Long, zone: ZoneId = ZoneId.systemDefault(), byChance: Boolean = false): SkillState {
        val played = copy(lastPlayedAt = nowMs, recent = (recent + outcome).takeLast(MEMORY))
        return when (outcome) {
            Outcome.ALONE -> if (byChance) played.guessed() else played.succeeded(nowMs, day = SpacedReview.dayOf(nowMs, zone), wasDue = isDue(nowMs, zone))
            Outcome.HELPED, Outcome.SHOWN -> when {
                isAcquired -> if (played.recent.count { it != Outcome.ALONE } >= MISSES_TO_LOSE) played.simplified() else played.copy(stumbles = stumbles + 1, reviewStage = 0)
                outcome == Outcome.SHOWN || stumbles + 1 >= STUMBLES_DOWN -> played.simplified()
                else -> played.copy(streak = 0, stumbles = stumbles + 1, reviewStage = 0)
            }
        }
    }

    /**
     * [exercise] vient de se finir par [outcome], dans la classe [level]. D'un geste, on ne retient que la date.
     * [isSoftened] : l'enfant peinait, et le jeu était un cran plus facile que sa difficulté ([SkillBook.isSoftened]) ; le réussir ne prouve rien non plus.
     */
    fun after(exercise: Exercise, level: SchoolLevel, outcome: Outcome, nowMs: Long, isSoftened: Boolean = false): SkillState =
        if (skill.isGesture) practised(nowMs) else after(outcome, nowMs, byChance = isSoftened || exercise.isLuckyIn(level, difficulty))

    /** Un dernier jour « à venir », d'une date mal réglée puis corrigée, vaut aujourd'hui : demain comptera de nouveau. */
    private fun succeeded(nowMs: Long, day: Long, wasDue: Boolean): SkillState {
        val won = copy(
            streak = (streak + 1).coerceAtMost(STREAK_UP),
            stumbles = 0,
            successDays = if (day > lastSuccessDay) successDays + 1 else successDays,
            lastSuccessDay = day,
        )
        return when {
            // Encore su après un délai : le suivant est plus long. Rejoué avant, cela ne prouve rien de plus.
            isAcquired -> if (wasDue) won.copy(reviewStage = (reviewStage + 1).coerceAtMost(SpacedReview.INTERVAL_DAYS.lastIndex)) else won
            won.streak < STREAK_UP -> won
            difficulty != Difficulty.HARD -> won.copy(difficulty = Difficulty.entries[difficulty.ordinal + 1], streak = 0)
            won.successDays >= SpacedReview.MASTER_DAYS -> won.copy(acquiredAt = nowMs, reviewStage = 1)
            else -> won
        }
    }

    /** Réussi avec deux cartes seulement : ni jour de réussite, ni passage au plus difficile. */
    private fun guessed(): SkillState = when {
        difficulty != Difficulty.EASY -> copy(stumbles = 0)
        streak + 1 < STREAK_UP -> copy(streak = streak + 1, stumbles = 0)
        else -> copy(difficulty = Difficulty.NORMAL, streak = 0, stumbles = 0)
    }

    /** Un geste a été refait : rien n'y est jugé. */
    fun practised(nowMs: Long): SkillState = copy(lastPlayedAt = nowMs)

    /** Un cran plus facile : il faudra de nouveau plusieurs jours de réussite pour dire que c'est acquis. */
    private fun simplified() =
        copy(difficulty = Difficulty.entries[(difficulty.ordinal - 1).coerceAtLeast(0)], streak = 0, stumbles = 0, successDays = 0, acquiredAt = 0L, reviewStage = 0)

    companion object {
        const val STREAK_UP = 3
        const val STUMBLES_DOWN = 2

        /** Jeux qu'il faut pour se prononcer sur des leçons choisies, et jeux dont on se souvient : ce qui était difficile il y a un mois ne compte plus. */
        const val ENOUGH_GAMES = 4
        const val MEMORY = 8

        /** Manqué la moitié du temps, un acquis ne l'est plus. Moins, ce n'est souvent que de l'étourderie : à deux de suite, huit acquis perdus sur dix étaient encore sus (simulateur, 0.74.0). */
        const val MISSES_TO_LOSE = 4

        /** Jours différents de réussite pour qu'une leçon tienne et laisse sa place à une autre, et délai avant d'y revenir. */
        private const val HOLD_DAYS = 2
        private const val REST_DAYS = 3

        /** Une semaine après l'avoir acquis, il doit le savoir encore. */
        const val SOLID_DAYS = 7L
    }
}

package com.ivanherboch.klemo.content

/** Modes d'activité jouables dans Klémo. */
enum class SessionMode(val spokenTitle: String) {
    GUIDED("Ta séance de lecture"),
    LETTERS("Les lettres et leurs sons"),
    SYLLABLES("Les syllabes"),
    WORDS("Les mots"),

    /** Jeux d'oreille : frapper, compter et réunir les syllabes d'un mot, sans rien lire. */
    EARS("Les jeux d'oreille"),

    /** Quantités, formes, motifs et longueurs. */
    NUMBERS("Les nombres et les formes"),

    /** Le vocabulaire, le vivant, le corps, les objets, l'espace et le temps. */
    DISCOVER("Le monde"),

    /** L'ardoise : écrire des lettres et des nombres, dessiner des formes. */
    WRITING("L'ardoise magique"),
}

/** Syllabe avec son texte affiché, sa prononciation TTS corrigée et les deux graphèmes qu'elle assemble. */
data class SyllableOption(
    val written: String,
    val spoken: String,
    val consonantId: String,
    val vowelId: String,
) {
    val id: String get() = written
}

/** Les types d'exercices de Klémo (sans dépendance Android). */
sealed interface Exercise {
    val id: String
    val targetGraphemeIds: List<String>
    val targetWordId: String?

    data class LetterListenChoose(
        override val id: String,
        val graphemeId: String,
        val choices: List<String>,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = listOf(graphemeId)
        override val targetWordId: String? = null
    }

    data class LetterPictureMatch(
        override val id: String,
        val graphemeId: String,
        val isInitial: Boolean,
        val correctWordId: String,
        val choiceWordIds: List<String>,
        /** Mot qui commence par le même son : « commence comme maison ». Absent pour une voyelle, que Léo dit seule. */
        val referenceWordId: String? = null,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = listOf(graphemeId)
        override val targetWordId: String? = null
    }

    data class LetterTrace(
        override val id: String,
        val graphemeId: String,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = listOf(graphemeId)
        override val targetWordId: String? = null
    }

    data class SyllableSlideBlend(
        override val id: String,
        val syllable: SyllableOption,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = listOf(syllable.consonantId, syllable.vowelId)
        override val targetWordId: String? = null
    }

    data class SyllableListenChoose(
        override val id: String,
        val target: SyllableOption,
        val choices: List<SyllableOption>,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = listOf(target.consonantId, target.vowelId)
        override val targetWordId: String? = null
    }

    data class SyllableBuild(
        override val id: String,
        val target: SyllableOption,
        val tilePool: List<String>,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = listOf(target.consonantId, target.vowelId)
        override val targetWordId: String? = null
    }

    data class WordBuildSyllables(
        override val id: String,
        val wordId: String,
        val tilePool: List<String>,
    ) : Exercise {
        override val targetGraphemeIds: List<String> get() = readGraphemesOf(wordId)
        override val targetWordId: String = wordId
    }

    /** [readAloud] : Léo lit les syllabes avec l'enfant, qui n'a plus qu'à les réunir ; aucune lettre n'est alors créditée. */
    data class WordMatchPicture(
        override val id: String,
        val wordId: String,
        val choiceWordIds: List<String>,
        val readAloud: Boolean = false,
    ) : Exercise {
        override val targetGraphemeIds: List<String> get() = if (readAloud) emptyList() else readGraphemesOf(wordId)
        override val targetWordId: String = wordId
    }

    /** Une image, le mot dit par Léo, et deux ou trois mots écrits : l'enfant reconnaît le bon sans tout déchiffrer. */
    data class WordListenChoose(
        override val id: String,
        val wordId: String,
        val choiceWordIds: List<String>,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = emptyList()
        override val targetWordId: String = wordId
    }

    data class WordOddOneOut(
        override val id: String,
        val sharedGraphemeId: String,
        val oddWordId: String,
        val choiceWordIds: List<String>,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = listOf(sharedGraphemeId)
        override val targetWordId: String? = null
    }

    /** Premiers tracés, avant les lettres. */
    data class LineTrace(
        override val id: String,
        val line: Line,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = emptyList()
        override val targetWordId: String? = null
    }

    /** Frapper les syllabes sur le tambour, une par une : impossible de se tromper. [practised] : en petite section, frapper suffit ; ensuite, c'est pour compter. */
    data class SyllableDrum(
        override val id: String,
        val wordId: String,
        val practised: Skill = Skill.COUNT_SYLLABLES,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = emptyList()
        override val targetWordId: String = wordId
    }

    /** « Combien de syllabes ? » : une carte par réponse, avec autant de ronds que de syllabes. */
    data class SyllableCount(
        override val id: String,
        val wordId: String,
        val choices: List<Int>,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = emptyList()
        override val targetWordId: String = wordId
    }

    /** Léo parle comme un robot, « mo, to » : l'enfant réunit les syllabes et touche l'image. */
    data class RobotWord(
        override val id: String,
        val wordId: String,
        val choiceWordIds: List<String>,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = emptyList()
        override val targetWordId: String = wordId
    }

    /**
     * Une question de Léo, avec une grande image ([stage]) s'il en faut une, et deux ou trois cartes dont une seule convient.
     * Tous les jeux de nombres, de formes et du monde passent par là : l'enfant n'a qu'un seul geste à connaître.
     * [answer] : la phrase entière, dite à la réussite comme à la correction.
     * [names] : ce que montrent les cartes, dit par Léo avant la question quand il faut écouter les mots ; vide sinon.
     */
    data class PickCard(
        override val id: String,
        val skill: Skill,
        val question: String,
        val answer: String,
        val cards: List<Face>,
        val right: Int,
        val stage: Face? = null,
        val names: List<String> = emptyList(),
    ) : Exercise {
        override val targetGraphemeIds: List<String> = emptyList()
        override val targetWordId: String? = null
    }

    /**
     * La petite leçon avant un jeu : Léo nomme chaque carte ([names]), puis dit ce qu'il faut retenir ([moral]).
     * Rien à trouver : l'enfant réécoute les cartes qu'il veut, puis touche la flèche verte.
     */
    data class Look(
        override val id: String,
        val taught: Skill,
        val cards: List<Face>,
        val names: List<String>,
        val moral: String,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = emptyList()
        override val targetWordId: String? = null
    }

    /** Réciter les nombres, les jours ou les mois : chaque appui ajoute un wagon et dit la suite. Impossible de se tromper. */
    data class Recite(
        override val id: String,
        val recited: Skill,
        val items: List<String>,
        /** Ce qui est écrit sur chaque wagon : un nombre en chiffres, ou rien. */
        val marks: List<String> = emptyList(),
    ) : Exercise {
        override val targetGraphemeIds: List<String> = emptyList()
        override val targetWordId: String? = null
    }

    data class DigitTrace(
        override val id: String,
        val digit: Int,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = emptyList()
        override val targetWordId: String? = null
    }

    /**
     * Écrire ou dessiner sur l'ardoise, sans tracé à suivre : Léo lit dès que l'enfant s'arrête. Il peut mal lire : rien n'est donc jugé.
     * [question] : ce qu'il faut écrire, ou compter puis écrire. [showing] : ce que dit Léo quand il l'écrit sous les yeux de l'enfant,
     * d'emblée si [shown], sinon seulement s'il hésite ou s'il n'y arrive pas. [answer] : ce qu'on retient, à la réussite.
     */
    data class WriteSign(
        override val id: String,
        val sign: InkSign,
        val written: Skill,
        val question: String,
        val showing: String,
        val answer: String,
        val shown: Boolean,
        val stage: Face? = null,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = emptyList()
        override val targetWordId: String? = null
    }

    /** « Donne-moi trois pommes » : chaque appui en donne une, et Léo s'arrête au compte. Impossible de se tromper. */
    data class GiveObjects(
        override val id: String,
        val thing: Countable,
        val count: Int,
    ) : Exercise {
        override val targetGraphemeIds: List<String> = emptyList()
        override val targetWordId: String? = null
    }
}

/** Jeu d'oreille : l'enfant écoute les syllabes d'un mot, dit sans article, et rien n'est écrit. */
val Exercise.isEarGame: Boolean get() = this is Exercise.SyllableDrum || this is Exercise.SyllableCount || this is Exercise.RobotWord

/** Savoir-faire que l'exercice fait travailler. */
val Exercise.practises: Skill
    get() = when (this) {
        is Exercise.LetterListenChoose -> Skill.LETTER
        is Exercise.LetterPictureMatch -> if (isInitial) Skill.FIRST_SOUND else Skill.HEAR_SOUND
        is Exercise.WordOddOneOut -> Skill.FIRST_SOUND
        is Exercise.LetterTrace -> Skill.TRACE_LETTER
        is Exercise.LineTrace -> Skill.TRACE_LINES
        is Exercise.SyllableDrum -> practised
        is Exercise.SyllableCount -> Skill.COUNT_SYLLABLES
        is Exercise.RobotWord -> Skill.JOIN_SYLLABLES
        is Exercise.SyllableSlideBlend, is Exercise.SyllableListenChoose -> Skill.SYLLABLE
        is Exercise.SyllableBuild -> Skill.WRITE_SYLLABLE
        is Exercise.WordMatchPicture, is Exercise.WordListenChoose -> Skill.WORD
        is Exercise.WordBuildSyllables -> Skill.WRITE_WORD
        is Exercise.PickCard -> skill
        is Exercise.Look -> taught
        is Exercise.Recite -> recited
        is Exercise.DigitTrace -> Skill.TRACE_DIGIT
        is Exercise.WriteSign -> written
        is Exercise.GiveObjects -> Skill.GIVE
    }

/** Savoir-faire que l'exercice met à l'épreuve ; nul pour une leçon ou un geste, que Klémo ne juge pas. */
val Exercise.skill: Skill?
    get() = when (this) {
        is Exercise.LineTrace, is Exercise.LetterTrace, is Exercise.DigitTrace, is Exercise.SyllableSlideBlend, is Exercise.SyllableDrum,
        is Exercise.WriteSign, is Exercise.GiveObjects, is Exercise.Recite, is Exercise.Look,
        -> null
        else -> practises
    }

/** Mots dont l'exercice montre la photo : elles se préparent pendant l'exercice d'avant. */
val Exercise.photoWordIds: List<String>
    get() = when (this) {
        is Exercise.LetterPictureMatch -> choiceWordIds
        is Exercise.WordBuildSyllables -> listOf(wordId)
        is Exercise.WordMatchPicture -> choiceWordIds
        is Exercise.WordListenChoose -> listOf(wordId)
        is Exercise.WordOddOneOut -> choiceWordIds
        is Exercise.SyllableDrum -> listOf(wordId)
        is Exercise.SyllableCount -> listOf(wordId)
        is Exercise.RobotWord -> choiceWordIds
        is Exercise.PickCard -> (cards + listOfNotNull(stage)).flatMap { it.photoWordIds }
        is Exercise.Look -> cards.flatMap { it.photoWordIds }
        is Exercise.GiveObjects -> listOf(thing.wordId)
        is Exercise.WriteSign -> stage?.photoWordIds.orEmpty()
        is Exercise.LetterListenChoose, is Exercise.LineTrace, is Exercise.LetterTrace, is Exercise.SyllableSlideBlend,
        is Exercise.SyllableListenChoose, is Exercise.SyllableBuild, is Exercise.Recite, is Exercise.DigitTrace,
        -> emptyList()
    }

private val Face.photoWordIds: List<String>
    get() = when (this) {
        is Face.Photo -> listOf(wordId)
        is Face.Group -> listOfNotNull(thing?.wordId)
        is Face.HiddenBox -> listOf(thing.wordId)
        is Face.Shares -> listOf(thing.wordId)
        is Face.Queue -> wordIds
        is Face.Balance -> listOf(heavy, light)
        else -> emptyList()
    }

/** Graphèmes entendus d'un mot (lettres muettes et accents secondaires exclus). */
private fun readGraphemesOf(wordId: String): List<String> =
    WordCatalog.byId.getValue(wordId).graphemes.filter { !it.startsWith("~") && it in Progression.graphemeById }

/**
 * Le même exercice avec les seuls choix [ids] (ou les seules tuiles), dans le même ordre. L'intrus garde ses trois images :
 * il en faut deux qui commencent pareil.
 */
internal fun Exercise.keeping(ids: Set<String>): Exercise = when (this) {
    is Exercise.LetterListenChoose -> copy(choices = choices.filter { it in ids })
    is Exercise.LetterPictureMatch -> copy(choiceWordIds = choiceWordIds.filter { it in ids })
    is Exercise.SyllableListenChoose -> copy(choices = choices.filter { it.id in ids })
    is Exercise.SyllableBuild -> copy(tilePool = tilePool.filter { it.lowercase() in ids })
    is Exercise.WordBuildSyllables -> copy(tilePool = tilePool.filter { it.lowercase() in ids })
    // Léo lit alors le mot avec l'enfant.
    is Exercise.WordMatchPicture -> copy(choiceWordIds = choiceWordIds.filter { it in ids }, readAloud = true)
    is Exercise.WordListenChoose -> copy(choiceWordIds = choiceWordIds.filter { it in ids })
    is Exercise.SyllableCount -> copy(choices = choices.filter { it.toString() in ids })
    is Exercise.RobotWord -> copy(choiceWordIds = choiceWordIds.filter { it in ids })
    is Exercise.PickCard -> {
        val kept = cards.indices.filter { it.toString() in ids }
        copy(cards = kept.map(cards::get), right = kept.indexOf(right), names = kept.mapNotNull(names::getOrNull))
    }
    is Exercise.WordOddOneOut, is Exercise.LineTrace, is Exercise.LetterTrace, is Exercise.DigitTrace, is Exercise.SyllableSlideBlend, is Exercise.SyllableDrum,
    is Exercise.WriteSign, is Exercise.GiveObjects, is Exercise.Recite, is Exercise.Look,
    -> this
}

/** Retourne une copie d'un exercice avec un nouvel identifiant (utilisé pour les rappels différés). */
fun Exercise.withId(newId: String): Exercise = when (this) {
    is Exercise.LetterListenChoose -> copy(id = newId)
    is Exercise.LetterPictureMatch -> copy(id = newId)
    is Exercise.LineTrace -> copy(id = newId)
    is Exercise.LetterTrace -> copy(id = newId)
    is Exercise.SyllableSlideBlend -> copy(id = newId)
    is Exercise.SyllableListenChoose -> copy(id = newId)
    is Exercise.SyllableBuild -> copy(id = newId)
    is Exercise.WordBuildSyllables -> copy(id = newId)
    is Exercise.WordMatchPicture -> copy(id = newId)
    is Exercise.WordListenChoose -> copy(id = newId)
    is Exercise.WordOddOneOut -> copy(id = newId)
    is Exercise.SyllableDrum -> copy(id = newId)
    is Exercise.SyllableCount -> copy(id = newId)
    is Exercise.RobotWord -> copy(id = newId)
    is Exercise.PickCard -> copy(id = newId)
    is Exercise.Look -> copy(id = newId)
    is Exercise.Recite -> copy(id = newId)
    is Exercise.DigitTrace -> copy(id = newId)
    is Exercise.WriteSign -> copy(id = newId)
    is Exercise.GiveObjects -> copy(id = newId)
}

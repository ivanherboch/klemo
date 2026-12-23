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

/** Les 15 types d'exercices de Klémo (sans dépendance Android). */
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

    /** Frapper les syllabes sur le tambour, une par une : impossible de se tromper. */
    data class SyllableDrum(
        override val id: String,
        val wordId: String,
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
     */
    data class PickCard(
        override val id: String,
        val question: String,
        val answer: String,
        val cards: List<Face>,
        val right: Int,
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
        is Exercise.PickCard -> (cards + listOfNotNull(stage)).mapNotNull { it.photoWordId }
        is Exercise.GiveObjects -> listOf(thing.wordId)
        is Exercise.LetterListenChoose, is Exercise.LetterTrace, is Exercise.SyllableSlideBlend,
        is Exercise.SyllableListenChoose, is Exercise.SyllableBuild,
        -> emptyList()
    }

private val Face.photoWordId: String?
    get() = when (this) {
        is Face.Photo -> wordId
        is Face.Group -> thing?.wordId
        else -> null
    }

/** Graphèmes entendus d'un mot (lettres muettes et accents secondaires exclus). */
private fun readGraphemesOf(wordId: String): List<String> =
    WordCatalog.byId.getValue(wordId).graphemes.filter { !it.startsWith("~") && it in Progression.graphemeById }

/** Retourne une copie d'un exercice avec un nouvel identifiant (utilisé pour les rappels différés). */
fun Exercise.withId(newId: String): Exercise = when (this) {
    is Exercise.LetterListenChoose -> copy(id = newId)
    is Exercise.LetterPictureMatch -> copy(id = newId)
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
    is Exercise.GiveObjects -> copy(id = newId)
}

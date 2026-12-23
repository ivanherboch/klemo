package com.ivanherboch.klemo.content

import kotlin.random.Random

/** Modes d'activité jouables à l'étape 1. */
enum class SessionMode(val spokenTitle: String) {
    GUIDED("Ta séance de lecture"),
    LETTERS("Les lettres et leurs sons"),
    SYLLABLES("Les syllabes"),
    WORDS("Les mots"),
    REVIEW("La révision des clés"),
}

/** Syllabe CV de l'étape 1 avec texte affiché et prononciation TTS corrigée. */
data class SyllableOption(
    val written: String,
    val spoken: String,
    val consonantId: String,
    val vowelId: String,
) {
    val id: String get() = written
}

/** Point normalisé (0..1) d'un tracé de lettre. */
data class StrokePoint(val x: Float, val y: Float)

/** Les 9 types d'exercices de la tranche complète étape 1 (sans dépendance Android). */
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
        override val targetGraphemeIds: List<String>
            get() = WordCatalog.byId.getValue(wordId).graphemes
                .filter { !it.startsWith("~") && it in Progression.graphemeById }
        override val targetWordId: String = wordId
    }

    data class WordMatchPicture(
        override val id: String,
        val wordId: String,
        val choiceWordIds: List<String>,
    ) : Exercise {
        override val targetGraphemeIds: List<String>
            get() = WordCatalog.byId.getValue(wordId).graphemes
                .filter { !it.startsWith("~") && it in Progression.graphemeById }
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
}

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
    is Exercise.WordOddOneOut -> copy(id = newId)
}

/** Contenu pédagogique vérifié à la main pour l'étape 1 (« Premières clés »). */
object Step1Content {
    val graphemeIds: List<String> = Progression.stepOf(1).graphemeIds // a, i, l, o, r, u, m, é, s
    val graphemeIdSet: Set<String> = graphemeIds.toSet()
    val vowels: List<String> = listOf("a", "i", "o", "u", "é")
    val consonants: List<String> = listOf("l", "r", "m", "s")

    /** Les 20 syllabes CV de l'étape 1 (avec corrections TTS pour éviter « lo → elle-oh », etc.). */
    val syllables: List<SyllableOption> = listOf(
        SyllableOption("la", "la", "l", "a"),
        SyllableOption("li", "li", "l", "i"),
        SyllableOption("lo", "lot", "l", "o"),
        SyllableOption("lu", "lu", "l", "u"),
        SyllableOption("lé", "lé", "l", "é"),
        SyllableOption("ra", "ra", "r", "a"),
        SyllableOption("ri", "ri", "r", "i"),
        SyllableOption("ro", "rot", "r", "o"),
        SyllableOption("ru", "rue", "r", "u"),
        SyllableOption("ré", "ré", "r", "é"),
        SyllableOption("ma", "ma", "m", "a"),
        SyllableOption("mi", "mi", "m", "i"),
        SyllableOption("mo", "mot", "m", "o"),
        SyllableOption("mu", "mue", "m", "u"),
        SyllableOption("mé", "mé", "m", "é"),
        SyllableOption("sa", "sa", "s", "a"),
        SyllableOption("si", "si", "s", "i"),
        SyllableOption("so", "seau", "s", "o"),
        SyllableOption("su", "su", "s", "u"),
        SyllableOption("sé", "sé", "s", "é"),
    )

    val syllableByWritten: Map<String, SyllableOption> = syllables.associateBy { it.written }

    /**
     * Syllabes inverses (VC) de l'étape 1 (attendu Éduscol CP période 1 : combiner CV et VC tôt
     * pour éviter la lecture inversée `or` → `ro` ou `il` → `li`). Séparées de [syllables] afin de
     * préserver les 20 syllabes CV de référence du `VoiceCatalog`.
     */
    val vcSyllables: List<SyllableOption> = listOf(
        SyllableOption("al", "alle", "a", "l"),
        SyllableOption("il", "il", "i", "l"),
        SyllableOption("ol", "olle", "o", "l"),
        SyllableOption("ar", "are", "a", "r"),
        SyllableOption("or", "or", "o", "r"),
        SyllableOption("ir", "ire", "i", "r"),
        SyllableOption("ur", "ure", "u", "r"),
        SyllableOption("os", "osse", "o", "s"),
    )

    /** Ordre pédagogique progressif des 13 mots de l'étape 1 (CV simples 2 syllabes → fermées → 3 syllabes). */
    private val orderedStep1WordIds: List<String> = listOf(
        "ami", "lama", "ile", "mare", "rame", "rue", "or", "os", "mur", "sol",
        "iris", "morse", "salami",
    )

    val decodableWords: List<WordEntry> =
        orderedStep1WordIds.mapNotNull { WordCatalog.byId[it] }
            .filter { WordCatalog.isDecodableAt(it, 1) }

    val multiSyllableWords: List<WordEntry> =
        decodableWords.filter { it.syllables.size >= 2 }

    /** Distracteurs de syllabes simples et sans confusion pour construire les mots de l'étape 1. */
    val syllableDistractors: List<String> = listOf(
        "la", "ma", "li", "mi", "sa", "si", "ra", "ri", "lo", "mo", "ro", "so", "lu", "mu", "ru", "su",
    )

    /** Associations son initial → mots vérifiés (les plus familiers à 4–5 ans en premier). */
    val initialSoundWords: Map<String, List<String>> = mapOf(
        "a" to listOf("avion", "ami"),
        "i" to listOf("ile", "iris"),
        "l" to listOf("lapin", "lit", "lampe", "livre", "lama", "langue"),
        "o" to listOf("oreille", "olive", "os", "or"),
        "r" to listOf("robe", "regle", "roue"),
        "m" to listOf("maison", "main", "mouton", "manteau", "mur", "morse"),
        "é" to listOf("etoile", "equerre"),
        "s" to listOf("sac", "stylo", "salami", "sol"),
    )

    /** Mots illustrés en photo Montessori contenant le son [y] (« u »). */
    val containsSoundWords: Map<String, List<String>> = mapOf(
        "u" to listOf("mur", "jupe", "jus", "pull"),
    )

    /** Distracteurs photo Montessori garantis sans lettre « u » ni son [y]. */
    val noUSoundDistractors: List<String> = listOf(
        "chat", "pomme", "table", "bol", "banane", "chien",
        "lit", "sac", "poule", "vache", "robe", "lama",
    )

    /** Sons disposant d'au moins 4 mots photo Montessori pour l'exercice « Trouve l'intrus ». */
    val oddOneOutSounds: List<String> = listOf("l", "m", "s", "o")

    /**
     * Retourne le graphème initial phonétique d'un mot (simplifié et exact pour le catalogue Klémo).
     * Utilisé par le générateur et les tests anti-ambiguïté.
     */
    fun wordInitialSound(wordId: String): String? {
        val w = WordCatalog.byId[wordId] ?: return null
        val first = w.graphemes.firstOrNull { !it.startsWith("~") } ?: return null
        return when (first) {
            "î" -> "i"
            "e:è" -> "è"
            "c:s" -> "s"
            "g:j" -> "j"
            "s:z" -> "z"
            "w:v" -> "v"
            else -> first
        }
    }

    /** Vrai si le mot contient le graphème (ou variante directe `î`/`i`, `u` prononcé [y]). */
    fun wordContainsGrapheme(wordId: String, gid: String): Boolean {
        val w = WordCatalog.byId[wordId] ?: return false
        if (gid == "u") {
            return w.graphemes.any { it == "u" }
        }
        return w.graphemes.any { tok ->
            !tok.startsWith("~") && (tok == gid || (gid == "i" && tok == "î"))
        }
    }

    /**
     * Trajectoires script scolaires lissées (coordonnées normalisées 0..1) déléguées à [LetterStrokes].
     */
    fun strokesFor(graphemeId: String): List<List<StrokePoint>> = LetterStrokes.strokesFor(graphemeId)
}

/** Générateur étape 1 (délègue au générateur multi-étapes [StepGenerator]). */
object Step1Generator {
    fun buildSession(
        mode: SessionMode,
        sessionMinutes: Int,
        graphemeStates: Map<String, GraphemeState>,
        nowMs: Long,
        rng: Random = Random.Default,
    ): List<Exercise> = StepGenerator.buildSession(1, mode, sessionMinutes, graphemeStates, nowMs, rng)
}

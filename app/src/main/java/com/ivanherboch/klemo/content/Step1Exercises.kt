package com.ivanherboch.klemo.content

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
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
                .filter { !it.startsWith("~") && it in Step1Content.graphemeIdSet }
        override val targetWordId: String = wordId
    }

    data class WordMatchPicture(
        override val id: String,
        val wordId: String,
        val choiceWordIds: List<String>,
    ) : Exercise {
        override val targetGraphemeIds: List<String>
            get() = WordCatalog.byId.getValue(wordId).graphemes
                .filter { !it.startsWith("~") && it in Step1Content.graphemeIdSet }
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
        SyllableOption("ru", "ru", "r", "u"),
        SyllableOption("ré", "ré", "r", "é"),
        SyllableOption("ma", "ma", "m", "a"),
        SyllableOption("mi", "mi", "m", "i"),
        SyllableOption("mo", "mot", "m", "o"),
        SyllableOption("mu", "mu", "m", "u"),
        SyllableOption("mé", "mé", "m", "é"),
        SyllableOption("sa", "sa", "s", "a"),
        SyllableOption("si", "si", "s", "i"),
        SyllableOption("so", "seau", "s", "o"),
        SyllableOption("su", "su", "s", "u"),
        SyllableOption("sé", "sé", "s", "é"),
    )

    val syllableByWritten: Map<String, SyllableOption> = syllables.associateBy { it.written }

    /** Mots de l'étape 1 dotés en priorité d'une vraie photo studio Montessori. */
    private val photoPriorityIds: List<String> = listOf(
        "lama", "morse", "mur", "sol", "salami", "os", "or",
        "ami", "iris", "ile", "mare", "rue", "rame",
    )

    val decodableWords: List<WordEntry> =
        photoPriorityIds.mapNotNull { WordCatalog.byId[it] }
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

    /** Générateur de points d'arc elliptique normalisé. */
    private fun arc(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        startDeg: Float,
        endDeg: Float,
        steps: Int = 14,
    ): List<StrokePoint> = (0..steps).map { i ->
        val t = startDeg + (endDeg - startDeg) * (i.toFloat() / steps)
        val rad = t * PI / 180.0
        StrokePoint(
            x = (cx + rx * cos(rad)).toFloat().coerceIn(0.08f, 0.92f),
            y = (cy + ry * sin(rad)).toFloat().coerceIn(0.08f, 0.92f),
        )
    }

    private fun line(x0: Float, y0: Float, x1: Float, y1: Float, steps: Int = 10): List<StrokePoint> =
        (0..steps).map { i ->
            val f = i.toFloat() / steps
            StrokePoint(x0 + (x1 - x0) * f, y0 + (y1 - y0) * f)
        }

    /**
     * Trajectoires script scolaires lissées (coordonnées normalisées 0..1) pour les 9 lettres
     * de l'étape 1. Le même tracé sert de guide visuel ET de validation du geste.
     */
    fun strokesFor(graphemeId: String): List<List<StrokePoint>> = when (graphemeId) {
        "a" -> listOf(
            // Rond anti-horaire + grande barre verticale droite
            arc(cx = 0.45f, cy = 0.58f, rx = 0.19f, ry = 0.21f, startDeg = -35f, endDeg = -395f, steps = 16),
            line(0.64f, 0.37f, 0.64f, 0.80f, steps = 10),
        )
        "i" -> listOf(
            // Petite barre verticale + point haut (3 points rapprochés pour glisser ou toucher)
            line(0.50f, 0.42f, 0.50f, 0.80f, steps = 10),
            listOf(StrokePoint(0.50f, 0.24f), StrokePoint(0.50f, 0.26f), StrokePoint(0.50f, 0.28f)),
        )
        "l" -> listOf(
            // Grande barre verticale descendante
            line(0.50f, 0.18f, 0.50f, 0.80f, steps = 14),
        )
        "o" -> listOf(
            // Rond complet anti-horaire depuis le haut
            arc(cx = 0.50f, cy = 0.55f, rx = 0.23f, ry = 0.24f, startDeg = -90f, endDeg = -450f, steps = 18),
        )
        "r" -> listOf(
            // Barre verticale + petit pont vers la droite
            line(0.38f, 0.38f, 0.38f, 0.80f, steps = 10),
            arc(cx = 0.54f, cy = 0.52f, rx = 0.16f, ry = 0.14f, startDeg = 180f, endDeg = 325f, steps = 10),
        )
        "u" -> listOf(
            // U arrondi + petite jambe droite
            line(0.31f, 0.38f, 0.31f, 0.62f, steps = 6) +
                arc(cx = 0.50f, cy = 0.62f, rx = 0.19f, ry = 0.18f, startDeg = 180f, endDeg = 0f, steps = 10).drop(1),
            line(0.69f, 0.38f, 0.69f, 0.80f, steps = 10),
        )
        "m" -> listOf(
            // Barre gauche + pont 1 + pont 2
            line(0.20f, 0.40f, 0.20f, 0.80f, steps = 9),
            arc(cx = 0.35f, cy = 0.53f, rx = 0.15f, ry = 0.13f, startDeg = 180f, endDeg = 360f, steps = 8) +
                line(0.50f, 0.53f, 0.50f, 0.80f, steps = 6).drop(1),
            arc(cx = 0.65f, cy = 0.53f, rx = 0.15f, ry = 0.13f, startDeg = 180f, endDeg = 360f, steps = 8) +
                line(0.80f, 0.53f, 0.80f, 0.80f, steps = 6).drop(1),
        )
        "é" -> listOf(
            // Barre horizontale vers la droite puis boucle anti-horaire + accent aigu
            line(0.30f, 0.58f, 0.70f, 0.58f, steps = 7) +
                arc(cx = 0.50f, cy = 0.58f, rx = 0.20f, ry = 0.20f, startDeg = 0f, endDeg = -315f, steps = 14).drop(1),
            line(0.60f, 0.20f, 0.46f, 0.33f, steps = 6),
        )
        "s" -> listOf(
            // Courbe S fluide haut-droite -> bas-gauche
            arc(cx = 0.50f, cy = 0.45f, rx = 0.16f, ry = 0.11f, startDeg = -25f, endDeg = -255f, steps = 9) +
                arc(cx = 0.50f, cy = 0.68f, rx = 0.17f, ry = 0.12f, startDeg = -75f, endDeg = 155f, steps = 9).drop(1),
        )
        else -> listOf(line(0.50f, 0.20f, 0.50f, 0.80f, steps = 10))
    }
}

/** Générateur pur Kotlin de séances progressives pour l'étape 1. */
object Step1Generator {
    private val photoFirstWords = listOf("lama", "morse", "mur", "sol", "salami", "os", "or")

    fun buildSession(
        mode: SessionMode,
        sessionMinutes: Int,
        graphemeStates: Map<String, GraphemeState>,
        nowMs: Long,
        rng: Random = Random.Default,
    ): List<Exercise> {
        val count = when (mode) {
            SessionMode.GUIDED -> when {
                sessionMinutes <= 5 -> 8
                sessionMinutes <= 7 -> 10
                else -> 12
            }
            else -> when {
                sessionMinutes <= 5 -> 5
                sessionMinutes <= 7 -> 6
                else -> 7
            }
        }

        val orderedGraphemes = prioritizeGraphemes(graphemeStates, nowMs)
        val mastered = graphemeStates.values.filter { SpacedReview.isMastered(it) }.map { it.graphemeId }.toSet()

        return when (mode) {
            SessionMode.LETTERS -> buildLettersSession(orderedGraphemes, mastered, count, rng)
            SessionMode.SYLLABLES -> buildSyllablesSession(orderedGraphemes, mastered, count, rng)
            SessionMode.WORDS -> buildWordsSession(count, rng)
            SessionMode.REVIEW -> buildReviewSession(orderedGraphemes, mastered, count, rng)
            SessionMode.GUIDED -> buildGuidedSession(orderedGraphemes, mastered, count, rng)
        }
    }

    private fun prioritizeGraphemes(states: Map<String, GraphemeState>, nowMs: Long): List<String> {
        val due = mutableListOf<String>()
        val unmastered = mutableListOf<String>()
        val mastered = mutableListOf<String>()
        for (gid in Step1Content.graphemeIds) {
            val st = states[gid]
            when {
                st != null && SpacedReview.isDue(st, nowMs) -> due.add(gid)
                st != null && SpacedReview.isMastered(st) -> mastered.add(gid)
                else -> unmastered.add(gid)
            }
        }
        return due + unmastered + mastered
    }

    private fun isConfusablePair(a: String, b: String, mastered: Set<String>): Boolean {
        if (a in mastered && b in mastered) return false
        return CONFUSABLE_PAIRS.any { (x, y) -> (x == a && y == b) || (x == b && y == a) }
    }

    private fun pickLetterChoices(target: String, mastered: Set<String>, total: Int, rng: Random): List<String> {
        val pool = Step1Content.graphemeIds
            .filter { it != target && !isConfusablePair(target, it, mastered) }
            .shuffled(rng)
        return (listOf(target) + pool.take((total - 1).coerceAtLeast(1))).shuffled(rng)
    }

    private fun pickSyllableChoices(target: SyllableOption, total: Int, rng: Random): List<SyllableOption> {
        val sameVowelOrCons = Step1Content.syllables.filter {
            it.written != target.written && (it.consonantId == target.consonantId || it.vowelId == target.vowelId)
        }.shuffled(rng)
        val rest = Step1Content.syllables.filter {
            it.written != target.written && it !in sameVowelOrCons
        }.shuffled(rng)
        val distractors = (sameVowelOrCons + rest).take((total - 1).coerceAtLeast(1))
        return (listOf(target) + distractors).shuffled(rng)
    }

    private fun makeLetterListen(id: String, gid: String, mastered: Set<String>, rng: Random) =
        Exercise.LetterListenChoose(id, gid, pickLetterChoices(gid, mastered, total = 3, rng))

    private fun makeLetterPicture(id: String, gid: String, rng: Random): Exercise.LetterPictureMatch {
        if (gid == "u") {
            val correct = Step1Content.containsSoundWords.getValue("u").random(rng)
            val distractors = Step1Content.noUSoundDistractors
                .filter { !Step1Content.wordContainsGrapheme(it, "u") }
                .shuffled(rng)
                .take(2)
            return Exercise.LetterPictureMatch(
                id = id,
                graphemeId = "u",
                isInitial = false,
                correctWordId = correct,
                choiceWordIds = (listOf(correct) + distractors).shuffled(rng),
            )
        }
        val candidates = Step1Content.initialSoundWords[gid] ?: Step1Content.initialSoundWords.getValue("l")
        val correct = candidates.random(rng)
        // Distracteurs issus d'autres sons avec des photos Montessori nettes.
        val otherPool = Step1Content.initialSoundWords
            .filterKeys { it != gid }
            .values.flatten()
            .distinct()
            .filter { cand ->
                cand != correct &&
                    Step1Content.wordInitialSound(cand) != gid &&
                    cand in WordCatalog.byId
            }
            .shuffled(rng)
            .take(2)
        return Exercise.LetterPictureMatch(
            id = id,
            graphemeId = gid,
            isInitial = true,
            correctWordId = correct,
            choiceWordIds = (listOf(correct) + otherPool).shuffled(rng),
        )
    }

    private fun makeSyllableForGrapheme(gid: String, rng: Random): SyllableOption {
        val matching = Step1Content.syllables.filter { it.consonantId == gid || it.vowelId == gid }
        return if (matching.isNotEmpty()) matching.random(rng) else Step1Content.syllables.random(rng)
    }

    private fun makeSyllableBuild(id: String, syl: SyllableOption, rng: Random): Exercise.SyllableBuild {
        val extraCons = Step1Content.consonants.filter { it != syl.consonantId }.random(rng)
        val extraVowel = Step1Content.vowels.filter { it != syl.vowelId }.random(rng)
        val pool = listOf(syl.consonantId, syl.vowelId, extraCons, extraVowel).distinct().shuffled(rng)
        return Exercise.SyllableBuild(id, syl, pool)
    }

    private fun makeWordBuild(id: String, word: WordEntry, rng: Random): Exercise.WordBuildSyllables {
        val needed = word.syllables.map { it.lowercase() }
        val neededSet = needed.toSet()
        val extraCount = (4 - needed.size).coerceAtLeast(1)
        val distractors = Step1Content.syllableDistractors
            .filter { it !in neededSet }
            .shuffled(rng)
            .take(extraCount)
        return Exercise.WordBuildSyllables(id, word.id, (needed + distractors).shuffled(rng))
    }

    private fun makeWordMatch(id: String, word: WordEntry, rng: Random): Exercise.WordMatchPicture {
        val others = Step1Content.decodableWords
            .filter { it.id != word.id }
            .sortedBy { if (it.id in photoFirstWords) 0 else 1 }
        val preferred = others.take(6).shuffled(rng)
        val distractors = (preferred + others.drop(6)).distinctBy { it.id }.take(2).map { it.id }
        return Exercise.WordMatchPicture(id, word.id, (listOf(word.id) + distractors).shuffled(rng))
    }

    private fun makeOddOneOut(id: String, preferredSound: String?, rng: Random): Exercise.WordOddOneOut {
        val sound = preferredSound?.takeIf { it in Step1Content.oddOneOutSounds }
            ?: Step1Content.oddOneOutSounds.random(rng)
        val same = Step1Content.initialSoundWords.getValue(sound)
            .filter { Step1Content.wordInitialSound(it) == sound }
            .shuffled(rng)
            .take(3)
        val odd = Step1Content.initialSoundWords
            .filterKeys { it != sound && it in Step1Content.oddOneOutSounds }
            .values.flatten()
            .filter { Step1Content.wordInitialSound(it) != sound }
            .random(rng)
        return Exercise.WordOddOneOut(id, sound, odd, (same + odd).shuffled(rng))
    }

    private fun buildLettersSession(
        ordered: List<String>,
        mastered: Set<String>,
        count: Int,
        rng: Random,
    ): List<Exercise> = (0 until count).map { i ->
        val gid = ordered[i % ordered.size]
        when (i % 3) {
            0 -> makeLetterListen("l_listen_$i", gid, mastered, rng)
            1 -> makeLetterPicture("l_pic_$i", gid, rng)
            else -> Exercise.LetterTrace("l_trace_$i", gid)
        }
    }

    private fun buildSyllablesSession(
        ordered: List<String>,
        mastered: Set<String>,
        count: Int,
        rng: Random,
    ): List<Exercise> {
        val used = mutableSetOf<String>()
        return (0 until count).map { i ->
            val gid = ordered[i % ordered.size]
            val candidates = Step1Content.syllables.filter {
                (it.consonantId == gid || it.vowelId == gid) && it.written !in used
            }
            val syl = if (candidates.isNotEmpty()) candidates.random(rng) else makeSyllableForGrapheme(gid, rng)
            used.add(syl.written)
            when (i % 3) {
                0 -> Exercise.SyllableSlideBlend("s_slide_$i", syl)
                1 -> Exercise.SyllableListenChoose("s_listen_$i", syl, pickSyllableChoices(syl, total = 3, rng))
                else -> makeSyllableBuild("s_build_$i", syl, rng)
            }
        }
    }

    private fun buildWordsSession(count: Int, rng: Random): List<Exercise> {
        val decodablePool = Step1Content.decodableWords.shuffled(rng)
        val multiPool = Step1Content.multiSyllableWords.shuffled(rng)
        return (0 until count).map { i ->
            when (i % 3) {
                0 -> makeWordMatch("w_match_$i", decodablePool[i % decodablePool.size], rng)
                1 -> makeWordBuild("w_build_$i", multiPool[i % multiPool.size], rng)
                else -> makeOddOneOut("w_odd_$i", null, rng)
            }
        }
    }

    private fun buildReviewSession(
        ordered: List<String>,
        mastered: Set<String>,
        count: Int,
        rng: Random,
    ): List<Exercise> = (0 until count).map { i ->
        val gid = ordered[i % ordered.size]
        val syl = makeSyllableForGrapheme(gid, rng)
        val word = Step1Content.decodableWords.filter { gid in it.graphemes }.randomOrNull(rng)
            ?: Step1Content.decodableWords.random(rng)
        when (i % 4) {
            0 -> makeLetterListen("r_listen_$i", gid, mastered, rng)
            1 -> makeLetterPicture("r_pic_$i", gid, rng)
            2 -> Exercise.SyllableListenChoose("r_syl_$i", syl, pickSyllableChoices(syl, total = 3, rng))
            else -> makeWordMatch("r_word_$i", word, rng)
        }
    }

    private fun buildGuidedSession(
        ordered: List<String>,
        mastered: Set<String>,
        count: Int,
        rng: Random,
    ): List<Exercise> {
        val g0 = ordered[0]
        val g1 = ordered.getOrElse(1) { g0 }
        val g2 = ordered.getOrElse(2) { g0 }
        val s0 = makeSyllableForGrapheme(g0, rng)
        val s1 = makeSyllableForGrapheme(g1, rng)
        val s2 = makeSyllableForGrapheme(g2, rng)
        val words = Step1Content.decodableWords.shuffled(rng)
        val multi = Step1Content.multiSyllableWords.shuffled(rng)

        val core = listOf(
            makeLetterListen("g_0", g0, mastered, rng),
            makeLetterPicture("g_1", g0, rng),
            Exercise.LetterTrace("g_2", g0),
            Exercise.SyllableSlideBlend("g_3", s0),
            Exercise.SyllableListenChoose("g_4", s1, pickSyllableChoices(s1, total = 3, rng)),
            makeWordMatch("g_5", words[0], rng),
            makeWordBuild("g_6", multi[0], rng),
            makeOddOneOut("g_7", g0, rng),
            makeSyllableBuild("g_8", s2, rng),
            makeLetterListen("g_9", g1, mastered, rng),
            makeWordMatch("g_10", words[1 % words.size], rng),
            Exercise.LetterTrace("g_11", g1),
        )
        return core.take(count)
    }
}

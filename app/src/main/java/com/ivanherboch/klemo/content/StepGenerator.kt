package com.ivanherboch.klemo.content

import kotlin.random.Random

/** Générateur pur Kotlin de séances progressives pour toutes les étapes (1 à 6). */
object StepGenerator {
    /** [syllables] et [words] : les leçons que la séance fait pratiquer ; aucune syllabe et aucun mot ne vient d'ailleurs au premier tour. */
    fun buildSession(
        step: Int,
        mode: SessionMode,
        sessionMinutes: Int,
        graphemeStates: Map<String, GraphemeState>,
        nowMs: Long,
        rng: Random = Random.Default,
        syllables: Lesson = Lessons.at(SessionMode.SYLLABLES, step, 0),
        words: Lesson = Lessons.at(SessionMode.WORDS, step, 0),
    ): List<Exercise> {
        val safeStep = Progression.safeStep(step)
        val composer = SessionComposer(
            step = safeStep,
            ordered = prioritizeGraphemes(Progression.stepOf(safeStep).graphemeIds, graphemeStates, nowMs),
            mastered = graphemeStates.values.filter { SpacedReview.isMastered(it) }.map { it.graphemeId }.toSet(),
            syllableLesson = syllables,
            wordLesson = words,
            rng = rng,
        )
        return composer.compose(mode, exerciseCount(mode, sessionMinutes))
    }

    private fun exerciseCount(mode: SessionMode, sessionMinutes: Int): Int {
        val guided = mode == SessionMode.GUIDED
        return when {
            sessionMinutes <= 5 -> if (guided) 8 else 5
            sessionMinutes <= 7 -> if (guided) 10 else 6
            else -> if (guided) 12 else 7
        }
    }

    /** Sons à revoir aujourd'hui d'abord, puis ceux qui restent à gagner, enfin les clés déjà gagnées. */
    private fun prioritizeGraphemes(
        stepGids: List<String>,
        states: Map<String, GraphemeState>,
        nowMs: Long,
    ): List<String> = stepGids.sortedBy { gid ->
        val state = states[gid]
        when {
            state != null && SpacedReview.isDue(state, nowMs) -> 0
            state != null && SpacedReview.isMastered(state) -> 2
            else -> 1
        }
    }
}

/**
 * Compose une séance pour une étape et un enfant donnés.
 * [ordered] : sons de l'étape, du plus urgent au moins urgent ; [mastered] : clés déjà gagnées ;
 * [syllableLesson] et [wordLesson] : ce que l'enfant vient d'apprendre, ou revoit.
 */
private class SessionComposer(
    private val step: Int,
    private val ordered: List<String>,
    private val mastered: Set<String>,
    private val syllableLesson: Lesson,
    private val wordLesson: Lesson,
    private val rng: Random,
) {
    private val stepSyllables = StepContent.syllablesByStep[step].orEmpty()

    fun compose(mode: SessionMode, count: Int): List<Exercise> = when (mode) {
        SessionMode.LETTERS -> letters(count)
        SessionMode.SYLLABLES -> syllables(count)
        SessionMode.WORDS -> words(count)
        SessionMode.GUIDED -> guided(count)
    }

    // ---- Séances ----

    private fun letters(count: Int): List<Exercise> = List(count) { i ->
        val gid = ordered[i % ordered.size]
        when (i % 3) {
            0 -> listenToLetter("s${step}_l_listen_$i", gid)
            1 -> matchLetterToPicture("s${step}_l_pic_$i", gid)
            else -> traceLetter("s${step}_l_trace_$i", gid)
        }
    }

    /** Premier tour : on fabrique chaque syllabe en la glissant, puis on la reconnaît. Ensuite, on la reconnaît et on l'écrit. */
    private fun syllables(count: Int): List<Exercise> {
        val learned = syllableLesson.syllables
        fun id(position: Int) = "s${step}_s_$position"
        if (!syllableLesson.isGentle) {
            // Avec deux syllabes, on inverse les jeux à chaque passage pour que chacune ait les deux.
            return List(count) { i ->
                val turn = if (learned.size % 2 == 0) i + i / learned.size else i
                val syllable = learned[i % learned.size]
                if (turn % 2 == 0) listenToSyllable(id(i), syllable) else buildSyllable(id(i), syllable)
            }
        }
        val slides = (count - learned.size).coerceIn(0, learned.size)
        val games = buildList {
            learned.forEachIndexed { i, syllable ->
                if (i < slides) add(syllable to true)
                add(syllable to false)
            }
            while (size < count) add(learned[size % learned.size] to false)
        }
        return games.take(count).mapIndexed { i, (syllable, slide) ->
            if (slide) Exercise.SyllableSlideBlend(id(i), syllable) else listenToSyllable(id(i), syllable)
        }
    }

    /**
     * Premier tour : retrouver l'image de chaque mot lu avec Léo, retrouver le mot écrit, puis remettre deux syllabes dans l'ordre.
     * Ensuite : lire seul les mots déchiffrables, avec plus de choix, et chercher un intrus.
     */
    private fun words(count: Int): List<Exercise> {
        val learned = wordLesson.words
        fun word(position: Int) = learned[position % learned.size]
        fun id(position: Int) = "s${step}_w_$position"
        if (!wordLesson.isGentle) {
            return List(count) { i ->
                when (i) {
                    0, 3 -> matchWordToPicture(id(i), word(i / 3))
                    1, 5 -> findWrittenWord(id(i), word(i / 2 + 1))
                    2, 6 -> buildWord(id(i), if (i == 2) word(2) else word(0))
                    else -> oddOneOut(id(i), preferredGid = null)
                }
            }
        }
        val games = List(count - 1) { i ->
            if (i / learned.size % 2 == 0) matchWordToPicture(id(i), word(i)) else findWrittenWord(id(i), word(i))
        }
        val last = learned.firstOrNull { it.syllables.size in 2..3 && it.syllables.distinct().size == it.syllables.size } ?: word(0)
        return games + buildWord(id(count - 1), last)
    }

    /** Séance complète : lettre, son, tracé, puis syllabes et mots tirés des leçons, du plus simple au plus complet. */
    private fun guided(count: Int): List<Exercise> {
        val g0 = ordered[0]
        val g1 = ordered.getOrElse(1) { g0 }
        val (s0, s1) = syllableLesson.syllables
        // À l'étape 3, l'enfant lit toujours le nom de son jeu.
        val star = if (step == 3) WordCatalog.byId[WordCatalog.KLEMO_ID] else null
        val w0 = star ?: wordLesson.words[0]
        val w1 = wordLesson.words.first { it.id != w0.id }
        fun id(position: Int) = "s${step}_g_$position"
        return listOf(
            listenToLetter(id(0), g0),
            matchLetterToPicture(id(1), g0),
            traceLetter(id(2), g0),
            Exercise.SyllableSlideBlend(id(3), s0),
            listenToSyllable(id(4), s0),
            matchWordToPicture(id(5), w0),
            findWrittenWord(id(6), w0),
            if (wordLesson.isGentle) Exercise.SyllableSlideBlend(id(7), s1) else oddOneOut(id(7), preferredGid = g0),
            if (syllableLesson.isGentle) listenToSyllable(id(8), s1) else buildSyllable(id(8), s1),
            listenToLetter(id(9), g1),
            matchWordToPicture(id(10), w1),
            traceLetter(id(11), g1),
        ).take(count)
    }

    // ---- Lettres ----

    private fun listenToLetter(id: String, gid: String, knownKeys: Set<String> = mastered): Exercise {
        // Le « h » ne s'entend pas : on propose à la place le premier son audible de l'étape.
        val audible = if (gid == Progression.SILENT_H) {
            Progression.stepOf(step).graphemeIds.firstOrNull { it != Progression.SILENT_H } ?: "a"
        } else gid
        return Exercise.LetterListenChoose(id, audible, letterChoices(audible, knownKeys))
    }

    /**
     * QCM de graphèmes strictement sans ambiguïté auditive : aucun distracteur ne partage le son, l'affichage
     * ou la prononciation de la cible ou d'un autre choix. Les sons proches attendent que l'enfant ait gagné les deux clés.
     */
    private fun letterChoices(target: String, knownKeys: Set<String>, total: Int = 3): List<String> {
        val targetDef = Progression.graphemeById[target] ?: return listOf(target)
        val kept = mutableListOf(targetDef)

        fun addFrom(pool: List<GraphemeDef>) {
            for (candidate in pool.shuffled(rng)) {
                if (kept.size >= total) break
                if (candidate.id == Progression.SILENT_H || isConfusable(target, candidate.id, knownKeys)) continue
                if (kept.none { it.soundsOrLooksLike(candidate) }) kept += candidate
            }
        }
        addFrom(Progression.stepOf(step).graphemeIds.mapNotNull { Progression.graphemeById[it] })
        if (kept.size < total) addFrom(Progression.graphemes.filter { it.step <= step && it.id != Progression.SILENT_H })
        return kept.map { it.id }.shuffled(rng)
    }

    private fun GraphemeDef.soundsOrLooksLike(other: GraphemeDef): Boolean =
        soundId == other.soundId ||
            display.equals(other.display, ignoreCase = true) ||
            spoken.equals(other.spoken, ignoreCase = true)

    private fun isConfusable(a: String, b: String, knownKeys: Set<String>): Boolean {
        if (a in knownKeys && b in knownKeys) return false
        return CONFUSABLE_PAIRS.any { (x, y) -> (x == a && y == b) || (x == b && y == a) }
    }

    private fun matchLetterToPicture(id: String, gid: String): Exercise = when {
        gid == Progression.SILENT_H ->
            Exercise.WordMatchPicture(id, "herbe", listOf("herbe", "lapin", "pomme").shuffled(rng))
        step == 1 -> firstStepPicture(id, gid)
        else -> laterStepPicture(id, gid) ?: listenToLetter(id, gid, knownKeys = emptySet())
    }

    /** Étape 1 : associations choisies à la main parmi les mots les plus familiers. */
    private fun firstStepPicture(id: String, gid: String): Exercise {
        if (gid == "u") {
            val correct = Step1Content.containsSoundWords.getValue("u").random(rng)
            val distractors = Step1Content.noUSoundDistractors
                .filter { !Step1Content.wordContainsGrapheme(it, "u") }
                .shuffled(rng)
                .take(2)
            return pictureMatch(id, gid, isInitial = false, correct, distractors)
        }
        val candidates = Step1Content.initialSoundWords[gid] ?: Step1Content.initialSoundWords.getValue("l")
        val (correct, reference) = targetAndReference(gid, candidates) ?: return listenToLetter(id, gid)
        val distractors = Step1Content.initialSoundWords
            .filterKeys { it != gid }
            .values.flatten()
            .distinct()
            .filter { it != correct && Step1Content.wordInitialSound(it) != gid && it in WordCatalog.byId }
            .shuffled(rng)
            .take(2)
        return pictureMatch(id, gid, isInitial = true, correct, distractors, reference)
    }

    /**
     * Mot à trouver parmi [candidates] et, pour une consonne, mot-repère qui commence pareil.
     * Nul si aucun autre mot ne commence par ce son.
     */
    private fun targetAndReference(gid: String, candidates: List<String>): Pair<String, String?>? {
        if (!Progression.graphemeById.getValue(gid).isConsonant) return candidates.random(rng) to null
        val alike = StepContent.wordsStartingLike(gid)
        val correct = (candidates - alike.take(1).toSet()).ifEmpty { candidates }.random(rng)
        return alike.firstOrNull { it != correct }?.let { correct to it }
    }

    /**
     * Étapes 2 à 6 : un mot qui commence par ce graphème, sinon un mot où s'entend cette voyelle.
     * Une consonne cachée au milieu d'un mot ne se demande pas : il faudrait la prononcer seule.
     */
    private fun laterStepPicture(id: String, gid: String): Exercise? {
        val targetSound = Progression.graphemeById[gid]?.soundId ?: return null
        fun twoOthers(correct: String, isDistinct: (WordEntry) -> Boolean): List<String> =
            WordCatalog.all.filter { it.id != correct && isDistinct(it) }.shuffled(rng).take(2).map { it.id }

        val startingWith = WordCatalog.all.filter { w -> w.graphemes.firstOrNull { !it.startsWith("~") } == gid }
        if (startingWith.isNotEmpty()) {
            val (correct, reference) = targetAndReference(gid, startingWith.map { it.id }) ?: return null
            val distractors = twoOthers(correct) { StepContent.wordInitialSoundId(it.id) != targetSound }
            return pictureMatch(id, gid, isInitial = true, correct, distractors, reference)
        }
        if (Progression.graphemeById.getValue(gid).isConsonant) return null
        val containing = WordCatalog.all.filter { w -> gid in w.graphemes }
        if (containing.isEmpty()) return null
        val correct = containing.random(rng).id
        val distractors = twoOthers(correct) { targetSound !in StepContent.wordSoundIds(it.id) }
        return if (distractors.size == 2) pictureMatch(id, gid, isInitial = false, correct, distractors) else null
    }

    private fun pictureMatch(id: String, gid: String, isInitial: Boolean, correct: String, distractors: List<String>, reference: String? = null) =
        Exercise.LetterPictureMatch(id, gid, isInitial, correct, (listOf(correct) + distractors).shuffled(rng), reference)

    private fun traceLetter(id: String, gid: String): Exercise =
        if (LetterStrokes.isTraceable(gid)) Exercise.LetterTrace(id, gid) else listenToLetter(id, gid)

    // ---- Syllabes ----

    /** Deux syllabes de la leçon au premier tour, trois ensuite ; jamais deux qui s'entendent pareil. */
    private fun listenToSyllable(id: String, target: SyllableOption): Exercise {
        val total = if (syllableLesson.isGentle) 2 else 3
        val kept = mutableListOf(target)
        for (candidate in syllableLesson.syllables.shuffled(rng) + stepSyllables.shuffled(rng)) {
            if (kept.size >= total) break
            if (kept.none { it.spoken.equals(candidate.spoken, ignoreCase = true) || it.written == candidate.written }) kept += candidate
        }
        return Exercise.SyllableListenChoose(id, target, kept.shuffled(rng))
    }

    private fun buildSyllable(id: String, target: SyllableOption): Exercise {
        val consonant = Progression.displayToken(target.consonantId)
        val vowel = Progression.displayToken(target.vowelId)
        val extraConsonant = stepSyllables.map { Progression.displayToken(it.consonantId) }
            .filter { it != consonant && it != vowel }
            .distinct()
            .randomOrNull(rng)
            ?: Step1Content.consonants.first { it != consonant }
        val extraVowel = stepSyllables.map { Progression.displayToken(it.vowelId) }
            .filter { it != vowel && it != consonant && it != extraConsonant }
            .distinct()
            .randomOrNull(rng)
            ?: Step1Content.vowels.first { it != vowel }
        return Exercise.SyllableBuild(id, target, listOf(consonant, vowel, extraConsonant, extraVowel).distinct().shuffled(rng))
    }

    // ---- Mots ----

    /** Léo lit avec l'enfant au premier tour, et plus tard encore si le mot contient des sons d'une étape à venir. */
    private fun matchWordToPicture(id: String, word: WordEntry): Exercise = Exercise.WordMatchPicture(
        id = id,
        wordId = word.id,
        choiceWordIds = wordChoices(word),
        readAloud = wordLesson.isGentle || !WordCatalog.isDecodableAt(word, step),
    )

    private fun findWrittenWord(id: String, word: WordEntry): Exercise = Exercise.WordListenChoose(id, word.id, wordChoices(word))

    /** Deux mots de la leçon au premier tour, trois ensuite ; tous commencent par une lettre différente. */
    private fun wordChoices(target: WordEntry): List<String> {
        val total = if (wordLesson.isGentle) 2 else 3
        val kept = mutableListOf(target)
        for (candidate in wordLesson.words.shuffled(rng) + Lessons.roundOf(wordLesson).flatMap { it.words }.shuffled(rng)) {
            if (kept.size >= total) break
            if (kept.none { it.initial == candidate.initial }) kept += candidate
        }
        return kept.map { it.id }.shuffled(rng)
    }

    /** Au premier tour, seulement les syllabes du mot, à remettre dans l'ordre. */
    private fun buildWord(id: String, word: WordEntry): Exercise {
        val needed = word.syllables.map { it.lowercase() }
        if (needed.size == 1) return findWrittenWord(id, word)
        val traps = if (wordLesson.isGentle) 0 else (4 - needed.size).coerceAtLeast(1)
        val distractors = StepContent.syllableDistractorsForStep(step).filter { it !in needed }.shuffled(rng).take(traps)
        return Exercise.WordBuildSyllables(id, word.id, (needed + distractors).shuffled(rng))
    }

    /** 2 mots semblables + 1 intrus : trois images, c'est ce qu'un enfant de 4–5 ans garde en mémoire. */
    private fun oddOneOut(id: String, preferredGid: String?): Exercise {
        val pools = StepContent.oddOneOutPools
        val soundId = sharedSound(preferredGid, pools.keys)
        val same = pools.getValue(soundId).shuffled(rng).take(2)
        val odd = pools
            .filterKeys { it != soundId }
            .values.flatten()
            .distinct()
            .filter { StepContent.wordInitialSoundId(it) != soundId }
            .random(rng)
        val spellings = Progression.graphemes.filter { it.soundId == soundId }
        val shared = spellings.firstOrNull { it.step <= step } ?: spellings.first()
        return Exercise.WordOddOneOut(id, shared.id, odd, (same + odd).shuffled(rng))
    }

    /** Son commun aux mots semblables : le son travaillé s'il a assez d'images, sinon un son de l'étape. */
    private fun sharedSound(preferredGid: String?, available: Set<String>): String {
        fun soundOf(gid: String) = Progression.graphemeById[gid]?.soundId
        if (step == 1) {
            val gid = preferredGid?.takeIf { it in Step1Content.oddOneOutSounds } ?: Step1Content.oddOneOutSounds.random(rng)
            return Progression.graphemeById.getValue(gid).soundId
        }
        preferredGid?.let(::soundOf)?.takeIf { it in available }?.let { return it }
        val ofThisStep = Progression.stepOf(step).graphemeIds.mapNotNull(::soundOf).filter { it in available }
        return ofThisStep.ifEmpty { available.toList() }.random(rng)
    }
}

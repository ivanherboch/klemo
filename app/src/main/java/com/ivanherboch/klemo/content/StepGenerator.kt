package com.ivanherboch.klemo.content

import kotlin.math.abs
import kotlin.random.Random

/** Générateur pur Kotlin de séances progressives, pour chaque classe et toutes les étapes (1 à 6). */
object StepGenerator {
    /**
     * [syllables] et [words] : les leçons que la séance fait pratiquer ; aucune syllabe et aucun mot ne vient d'ailleurs au premier tour.
     * [firstName] : en moyenne section, on commence par les lettres du prénom.
     * [skills] : ce que l'enfant réussit déjà, pour simplifier ou corser chaque jeu sans sortir de sa classe.
     */
    fun buildSession(
        step: Int,
        mode: SessionMode,
        sessionMinutes: Int,
        graphemeStates: Map<String, GraphemeState>,
        nowMs: Long,
        rng: Random = Random.Default,
        syllables: Lesson = Lessons.at(SessionMode.SYLLABLES, step, 0),
        words: Lesson = Lessons.at(SessionMode.WORDS, step, 0),
        level: SchoolLevel = SchoolLevel.CP,
        firstName: String = "",
        skills: SkillBook = SkillBook(),
    ): List<Exercise> {
        val safeStep = Progression.safeStep(step).coerceAtMost(level.maxStep)
        val letters = if (level == SchoolLevel.MOYENNE) (lettersOfName(firstName) + NURSERY_VOWELS).distinct() else Progression.stepOf(safeStep).graphemeIds
        val composer = SessionComposer(
            level = level,
            step = safeStep,
            ordered = prioritizeGraphemes(letters, graphemeStates, nowMs),
            mastered = graphemeStates.values.filter { SpacedReview.isMastered(it) }.map { it.graphemeId }.toSet(),
            syllableLesson = syllables,
            wordLesson = words,
            skills = skills,
            rng = rng,
        )
        return composer.compose(mode, exerciseCount(mode, sessionMinutes, level))
    }

    /** Une séance complète est plus courte en maternelle. */
    private fun exerciseCount(mode: SessionMode, sessionMinutes: Int, level: SchoolLevel): Int {
        val base = when {
            sessionMinutes <= 5 -> 5
            sessionMinutes <= 7 -> 6
            else -> 7
        }
        return when {
            mode != SessionMode.GUIDED -> base
            level.isNursery -> base * 2 - 4
            else -> base * 2 - 2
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

/** Les voyelles, seules lettres dont la moyenne section fait aussi entendre le son. */
private val NURSERY_VOWELS = listOf("a", "e", "i", "o", "u")

/** Voyelles que l'on entend bien au début d'un mot connu : avion, île, olive, étoile. */
private val VOWELS_AT_WORD_START = listOf("a", "i", "o", "é")

/**
 * Compose une séance pour une classe, une étape et un enfant donnés.
 * [ordered] : lettres et sons à travailler, du plus urgent au moins urgent ; [mastered] : clés déjà gagnées ;
 * [syllableLesson] et [wordLesson] : ce que l'enfant vient d'apprendre, ou revoit.
 */
private class SessionComposer(
    private val level: SchoolLevel,
    private val step: Int,
    private val ordered: List<String>,
    private val mastered: Set<String>,
    private val syllableLesson: Lesson,
    private val wordLesson: Lesson,
    private val skills: SkillBook,
    private val rng: Random,
) {
    private val stepSyllables = StepContent.syllablesByStep[step].orEmpty()

    /** Images à choisir : deux suffisent en moyenne section, trois ensuite, sauf si l'enfant bute ou est très à l'aise. */
    private fun pictures(skill: Skill): Int = when (skills.difficulty(skill)) {
        Difficulty.EASY -> 2
        Difficulty.NORMAL -> if (level == SchoolLevel.MOYENNE) 2 else 3
        Difficulty.HARD -> 3
    }

    /** Lettres, syllabes ou mots écrits à choisir : deux au premier tour d'une leçon, ou si l'enfant bute. */
    private fun written(skill: Skill, gentle: Boolean = false): Int = if (gentle || skills.isEasy(skill)) 2 else 3

    private val numbers = NumberGames(level, rng, skills)
    private val world = WorldGames(level, rng, skills)

    /** Mots des jeux d'oreille pas encore utilisés dans cette séance. */
    private val oralWordsLeft = OralWords.byCount.mapValues { (_, ids) -> ids.shuffled(rng).toMutableList() }

    fun compose(mode: SessionMode, count: Int): List<Exercise> = when (mode) {
        SessionMode.LETTERS -> if (level == SchoolLevel.MOYENNE) lettersOfMyName(count) else letters(count)
        SessionMode.SYLLABLES -> syllables(count)
        SessionMode.WORDS -> words(count)
        SessionMode.EARS -> ears(count)
        SessionMode.NUMBERS -> numbers.session(count) { "s${step}_n_$it" }
        SessionMode.DISCOVER -> world.session(count) { "s${step}_d_$it" }
        SessionMode.GUIDED -> when (level) {
            SchoolLevel.MOYENNE -> guidedMoyenne(count)
            SchoolLevel.GRANDE -> guidedGrande(count)
            SchoolLevel.CP -> guided(count)
        }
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

    /** Moyenne section : reconnaître une lettre, la tracer, puis écouter une voyelle au début d'un mot. */
    private fun lettersOfMyName(count: Int): List<Exercise> {
        val letters = fewLetters()
        val vowels = VOWELS_AT_WORD_START.shuffled(rng)
        return List(count) { i ->
            val turn = i / 3
            when (i % 3) {
                0 -> listenToLetter("s${step}_l_listen_$i", letters[turn % letters.size])
                1 -> traceLetter("s${step}_l_trace_$i", letters[turn % letters.size])
                else -> firstStepPicture("s${step}_l_pic_$i", vowels[turn % vowels.size])
            }
        }
    }

    /** La lettre la plus urgente d'abord, puis les autres dans le désordre : deux ou trois par séance, jamais toujours les mêmes. */
    private fun fewLetters(): List<String> = ordered.take(1) + ordered.drop(1).shuffled(rng)

    /**
     * Jeux d'oreille : on frappe un mot, on compte ses syllabes, puis on en réunit d'autres dites « en robot ».
     * La grande section cherche aussi l'intrus : le mot qui ne commence pas comme les autres.
     */
    private fun ears(count: Int): List<Exercise> {
        fun id(position: Int) = "s${step}_e_$position"
        val first = oralWord(2)
        val second = oralWord(anyCount())
        return listOf(
            Exercise.SyllableDrum(id(0), first),
            countSyllables(id(1), first),
            robotWord(id(2)),
            if (level == SchoolLevel.GRANDE) oddOneOut(id(3), preferredGid = null) else Exercise.SyllableDrum(id(3), second),
            countSyllables(id(4), second),
            robotWord(id(5)),
            if (level == SchoolLevel.GRANDE) oddOneOut(id(6), preferredGid = null) else Exercise.SyllableDrum(id(6), oralWord(anyCount())),
        ).take(count)
    }

    /** Séance de moyenne section : une lettre de son prénom, l'oreille, les nombres et le monde. Rien à lire. */
    private fun guidedMoyenne(count: Int): List<Exercise> {
        val letter = fewLetters().first()
        val word = oralWord(2)
        fun id(position: Int) = "s${step}_m_$position"
        return listOf(
            listenToLetter(id(0), letter),
            traceLetter(id(1), letter),
            Exercise.SyllableDrum(id(2), word),
            countSyllables(id(3), word),
            numbers.number(id(4)),
            world.any(id(5)),
            if (skills.revisit(Skill.FIRST_SOUND)) firstStepPicture(id(6), VOWELS_AT_WORD_START.random(rng)) else robotWord(id(6)),
            numbers.figure(id(7)),
            firstStepPicture(id(8), VOWELS_AT_WORD_START.random(rng)),
            world.any(id(9)),
        ).take(count)
    }

    /** Séance de grande section : une lettre et son son, l'oreille, les nombres, le monde, puis une syllabe fabriquée en faisant glisser la consonne. */
    private fun guidedGrande(count: Int): List<Exercise> {
        val g0 = ordered[0]
        val s0 = syllableLesson.syllables[0]
        val word = oralWord(anyCount())
        fun id(position: Int) = "s${step}_g_$position"
        return listOf(
            listenToLetter(id(0), g0),
            matchLetterToPicture(id(1), g0),
            Exercise.SyllableDrum(id(2), word),
            if (skills.revisit(Skill.JOIN_SYLLABLES)) robotWord(id(3)) else countSyllables(id(3), word),
            numbers.number(id(4)),
            world.any(id(5)),
            Exercise.SyllableSlideBlend(id(6), s0),
            listenToSyllable(id(7), s0),
            numbers.figure(id(8)),
            traceLetter(id(9), g0),
        ).take(count)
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

    /** Séance complète : lettre, son, tracé, puis syllabes et mots tirés des leçons, avec un jeu de nombres et un jeu du monde pour souffler. */
    private fun guided(count: Int): List<Exercise> {
        val g0 = ordered[0]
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
            numbers.number(id(5)),
            matchWordToPicture(id(6), w0),
            findWrittenWord(id(7), w0),
            world.any(id(8)),
            if (wordLesson.isGentle) Exercise.SyllableSlideBlend(id(9), s1) else oddOneOut(id(9), preferredGid = g0),
            if (syllableLesson.isGentle) listenToSyllable(id(10), s1) else buildSyllable(id(10), s1),
            matchWordToPicture(id(11), w1),
        ).take(count)
    }

    // ---- Lettres ----

    private fun listenToLetter(id: String, gid: String, knownKeys: Set<String> = mastered): Exercise {
        // Le « h » ne s'entend pas : on propose à la place le premier son audible de l'étape.
        // En moyenne section, on ne cherche que son nom : le H de « Hugo » se demande comme les autres.
        val audible = if (gid == Progression.SILENT_H && level != SchoolLevel.MOYENNE) {
            Progression.stepOf(step).graphemeIds.firstOrNull { it != Progression.SILENT_H } ?: "a"
        } else gid
        return Exercise.LetterListenChoose(id, audible, letterChoices(audible, knownKeys))
    }

    /**
     * QCM de graphèmes strictement sans ambiguïté auditive : aucun distracteur ne partage le son, l'affichage
     * ou la prononciation de la cible ou d'un autre choix. Les sons proches attendent que l'enfant ait gagné les deux clés.
     */
    private fun letterChoices(target: String, knownKeys: Set<String>): List<String> {
        val total = written(Skill.LETTER)
        val targetDef = Progression.graphemeById[target] ?: return listOf(target)
        val kept = mutableListOf(targetDef)

        fun addFrom(pool: List<GraphemeDef>) {
            for (candidate in pool.shuffled(rng)) {
                if (kept.size >= total) break
                if (candidate.id == Progression.SILENT_H || isConfusable(target, candidate.id, knownKeys)) continue
                if (kept.none { it.soundsOrLooksLike(candidate) }) kept += candidate
            }
        }
        addFrom(ordered.mapNotNull { Progression.graphemeById[it] })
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
                .take(if (skills.isEasy(Skill.FIRST_SOUND)) 1 else 2)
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
            .take(pictures(Skill.FIRST_SOUND) - 1)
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
        val traps = pictures(Skill.FIRST_SOUND) - 1
        fun others(correct: String, isDistinct: (WordEntry) -> Boolean): List<String> =
            WordCatalog.all.filter { it.id != correct && isDistinct(it) }.shuffled(rng).take(traps).map { it.id }

        val startingWith = WordCatalog.all.filter { w -> w.graphemes.firstOrNull { !it.startsWith("~") } == gid }
        if (startingWith.isNotEmpty()) {
            val (correct, reference) = targetAndReference(gid, startingWith.map { it.id }) ?: return null
            val distractors = others(correct) { StepContent.wordInitialSoundId(it.id) != targetSound }
            return pictureMatch(id, gid, isInitial = true, correct, distractors, reference)
        }
        if (Progression.graphemeById.getValue(gid).isConsonant) return null
        val containing = WordCatalog.all.filter { w -> gid in w.graphemes }
        if (containing.isEmpty()) return null
        val correct = containing.random(rng).id
        val distractors = others(correct) { targetSound !in StepContent.wordSoundIds(it.id) }
        return if (distractors.size == traps) pictureMatch(id, gid, isInitial = false, correct, distractors) else null
    }

    private fun pictureMatch(id: String, gid: String, isInitial: Boolean, correct: String, distractors: List<String>, reference: String? = null) =
        Exercise.LetterPictureMatch(id, gid, isInitial, correct, (listOf(correct) + distractors).shuffled(rng), reference)

    private fun traceLetter(id: String, gid: String): Exercise =
        if (LetterStrokes.isTraceable(gid)) Exercise.LetterTrace(id, gid) else listenToLetter(id, gid)

    // ---- Oreille ----

    private fun anyCount(): Int = OralWords.byCount.keys.random(rng)

    /** Un mot de [count] syllabes, encore jamais entendu dans la séance. */
    private fun oralWord(count: Int): String {
        val left = oralWordsLeft.getValue(count)
        return if (left.isEmpty()) OralWords.byCount.getValue(count).random(rng) else left.removeAt(0)
    }

    private fun countSyllables(id: String, wordId: String): Exercise {
        val right = OralWords.count(wordId)
        val easy = skills.isEasy(Skill.COUNT_SYLLABLES)
        // Simplifié : le nombre le plus éloigné, une syllabe contre trois.
        val others = (OralWords.byCount.keys - right).shuffled(rng).sortedByDescending { if (easy) abs(it - right) else 0 }
            .take(pictures(Skill.COUNT_SYLLABLES) - 1)
        return Exercise.SyllableCount(id, wordId, (others + right).sorted())
    }

    /** Deux ou trois syllabes à réunir (deux si l'enfant bute) ; aucune autre image ne commence par la même. */
    private fun robotWord(id: String): Exercise {
        val wordId = oralWord(if (skills.isEasy(Skill.JOIN_SYLLABLES)) 2 else (2..OralWords.maxCount).random(rng))
        fun start(of: String) = OralWords.syllables(of).first()
        val others = OralWords.all.filter { start(it) != start(wordId) }.shuffled(rng).take(pictures(Skill.JOIN_SYLLABLES) - 1)
        return Exercise.RobotWord(id, wordId, (others + wordId).shuffled(rng))
    }

    // ---- Syllabes ----

    /** Deux syllabes de la leçon au premier tour, trois ensuite si l'enfant ne bute pas ; jamais deux qui s'entendent pareil. */
    private fun listenToSyllable(id: String, target: SyllableOption): Exercise {
        val total = written(Skill.SYLLABLE, syllableLesson.isGentle)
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
        val traps = if (skills.isEasy(Skill.SYLLABLE)) listOf(extraConsonant) else listOf(extraConsonant, extraVowel)
        return Exercise.SyllableBuild(id, target, (listOf(consonant, vowel) + traps).distinct().shuffled(rng))
    }

    // ---- Mots ----

    /** Léo lit avec l'enfant au premier tour, et plus tard encore s'il bute ou si le mot contient des sons d'une étape à venir. */
    private fun matchWordToPicture(id: String, word: WordEntry): Exercise = Exercise.WordMatchPicture(
        id = id,
        wordId = word.id,
        choiceWordIds = wordChoices(word),
        readAloud = wordLesson.isGentle || skills.isEasy(Skill.WORD) || !WordCatalog.isDecodableAt(word, step),
    )

    private fun findWrittenWord(id: String, word: WordEntry): Exercise = Exercise.WordListenChoose(id, word.id, wordChoices(word))

    /** Deux mots de la leçon au premier tour, trois ensuite si l'enfant ne bute pas ; tous commencent par une lettre différente. */
    private fun wordChoices(target: WordEntry): List<String> {
        val total = written(Skill.WORD, wordLesson.isGentle)
        val kept = mutableListOf(target)
        for (candidate in wordLesson.words.shuffled(rng) + Lessons.roundOf(wordLesson).flatMap { it.words }.shuffled(rng)) {
            if (kept.size >= total) break
            if (kept.none { it.initial == candidate.initial }) kept += candidate
        }
        return kept.map { it.id }.shuffled(rng)
    }

    /** Au premier tour, ou si l'enfant bute, seulement les syllabes du mot, à remettre dans l'ordre. */
    private fun buildWord(id: String, word: WordEntry): Exercise {
        val needed = word.syllables.map { it.lowercase() }
        if (needed.size == 1) return findWrittenWord(id, word)
        val traps = if (wordLesson.isGentle || skills.isEasy(Skill.WORD)) 0 else (4 - needed.size).coerceAtLeast(1)
        val distractors = StepContent.syllableDistractorsForStep(step).filter { it !in needed }.shuffled(rng).take(traps)
        return Exercise.WordBuildSyllables(id, word.id, (needed + distractors).shuffled(rng))
    }

    /**
     * 2 mots semblables + 1 intrus : trois images, c'est ce qu'un enfant de 4–5 ans garde en mémoire.
     * Celui qui bute cherche d'abord, entre deux images, celle qui commence par une voyelle.
     */
    private fun oddOneOut(id: String, preferredGid: String?): Exercise {
        if (skills.isEasy(Skill.FIRST_SOUND)) return firstStepPicture(id, VOWELS_AT_WORD_START.random(rng))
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

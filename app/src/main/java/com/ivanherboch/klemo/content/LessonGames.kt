package com.ivanherboch.klemo.content

import kotlin.math.abs

/** Les voyelles, seules lettres dont la moyenne section fait aussi entendre le son. */
internal val NURSERY_VOWELS = listOf("a", "e", "i", "o", "u")

/** Voyelles que l'on entend bien au début d'un mot connu : avion, île, olive, étoile. */
private val VOWELS_AT_WORD_START = listOf("a", "i", "o", "é")

/**
 * Les jeux tirés des leçons de lecture : lettres, premiers sons, syllabes parlées puis écrites, mots.
 * [reading] : ce que l'enfant sait lire ; [ordered] : lettres et sons à travailler, du plus urgent au moins urgent ; [isWaiting] : l'un d'eux attend encore aujourd'hui ; [mastered] : ceux qui sont acquis ;
 * [syllableLesson] et [wordLesson] : ce que l'enfant vient d'apprendre, ou revoit.
 */
internal class LessonGames(
    private val setup: GameSetup,
    private val soFar: SoFar,
    private val reading: Reading,
    val ordered: List<String>,
    val isWaiting: Boolean,
    private val mastered: Set<String>,
    val syllableLesson: Lesson,
    val wordLesson: Lesson,
) {
    private val level = setup.level
    private val skills = setup.skills
    private val rng = setup.rng
    val letters = LetterGames(setup)

    /** La lettre la plus urgente d'abord, puis les autres dans le désordre : deux ou trois par séance, jamais toujours les mêmes. */
    val fewLetters = Turns(if (setup.young) ordered.take(1) + ordered.drop(1).shuffled(rng) else ordered)
    val tracedLetters = Turns(severalOf(ordered.filter(LetterStrokes::isTraceable)))

    /** Une lettre s'écrit seule sur l'ardoise : ni « ou », ni « é ». */
    val writtenLetters = Turns(severalOf(ordered.filter { it in AlphabetContent.byLetter }))
    private val vowels = setup.deck(VOWELS_AT_WORD_START)
    val syllablesInTurn = Turns(syllableLesson.syllables)
    val wordsInTurn = Turns(wordLesson.words)

    /** La syllabe et le mot de la séance : ceux de la leçon que Léo n'a pas demandés depuis le plus longtemps. */
    val syllable: SyllableOption by lazy { syllableLesson.syllables.minBy { soFar.rankOf(Exercise.SyllableSlideBlend("", it)) ?: NEVER } }
    val word: WordEntry by lazy { wordLesson.words.minBy { soFar.rankOf(matchWordToPicture(it)) ?: NEVER } }

    /** Mots des jeux d'oreille pas encore utilisés dans cette séance. */
    private val oralWords = OralWords.byCount.mapValues { (_, ids) -> setup.deck(ids) }

    private fun id() = soFar.id()

    /** Certaines étapes du CP n'ont qu'une lettre seule, « y » : plutôt que de la refaire deux fois, l'enfant en reprend d'autres, qu'il sait déjà lire. */
    private fun severalOf(own: List<String>): List<String> {
        if (own.size >= 2) return own
        val others = if (setup.young) NURSERY_VOWELS else Progression.stepOf(1).graphemeIds.filter { it in AlphabetContent.byLetter && it != Progression.SILENT_H && reading.reads(listOf(it)) }
        return (own + (others - own.toSet()).shuffled(rng)).ifEmpty { NURSERY_VOWELS }
    }

    /** Lettres, syllabes ou mots écrits à choisir : deux au premier tour d'une leçon ou si l'enfant bute, et d'abord deux en petite section. */
    private fun written(skill: Skill, gentle: Boolean = false): Int = when {
        gentle || skills.isEasy(skill) -> 2
        setup.youngest -> setup.cards(skill)
        else -> 3
    }

    // ---- Lettres ----

    fun listenToLetter(gid: String, known: Set<String> = mastered): Exercise {
        // Le « h » ne s'entend pas : on propose à la place le son audible le plus urgent.
        // Jusqu'en moyenne section, on ne cherche que son nom : le H de « Hugo » se demande comme les autres.
        val audible = if (gid == Progression.SILENT_H && !setup.young) {
            ordered.firstOrNull { it != Progression.SILENT_H } ?: "a"
        } else gid
        return Exercise.LetterListenChoose(id(), audible, letterChoices(audible, known), withSound = !setup.young)
    }

    /**
     * QCM de graphèmes strictement sans ambiguïté auditive : aucun distracteur ne partage le son, l'affichage
     * ou la prononciation de la cible ou d'un autre choix. Les sons proches attendent que l'enfant connaisse les deux.
     */
    private fun letterChoices(target: String, known: Set<String>): List<String> {
        val total = written(Skill.LETTER)
        val targetDef = Progression.graphemeById[target] ?: return listOf(target)
        val kept = mutableListOf(targetDef)

        fun addFrom(pool: List<GraphemeDef>) {
            for (candidate in pool.shuffled(rng)) {
                if (kept.size >= total) break
                if (candidate.id == Progression.SILENT_H || isConfusable(target, candidate.id, known)) continue
                // En petite section, deux lettres du prénom ne vont ensemble que si elles sont très différentes.
                if (setup.youngest && kept.any { looksLike(it.id, candidate.id) }) continue
                if (kept.none { it.soundsOrLooksLike(candidate) }) kept += candidate
            }
        }
        addFrom(ordered.mapNotNull { Progression.graphemeById[it] })
        if (kept.size < total) addFrom(Progression.graphemes.filter { reading.reads(listOf(it.id)) && it.id != Progression.SILENT_H })
        return kept.map { it.id }.shuffled(rng)
    }

    private fun GraphemeDef.soundsOrLooksLike(other: GraphemeDef): Boolean =
        soundId == other.soundId ||
            display.equals(other.display, ignoreCase = true) ||
            spoken.equals(other.spoken, ignoreCase = true)

    private fun isConfusable(a: String, b: String, known: Set<String>): Boolean {
        // Sa classe les a peut-être vues la même semaine : tant qu'il en suit le cahier, elles ne s'opposent jamais.
        if (a in known && b in known && !reading.followsClass) return false
        if (skills.difficulty(Skill.LETTER) != Difficulty.HARD && skills.mixesUp(Skill.LETTER, letterLabel(a), letterLabel(b))) return true
        return areClose(a, b)
    }

    fun matchLetterToPicture(gid: String): Exercise = when {
        gid == Progression.SILENT_H ->
            Exercise.WordMatchPicture(id(), "herbe", listOf("herbe", "lapin", "pomme").shuffled(rng))
        gid == "u" || gid in Step1Content.initialSoundWords -> firstStepPicture(gid)
        else -> laterStepPicture(gid) ?: listenToLetter(gid, known = emptySet())
    }

    /** Étape 1 : associations choisies à la main parmi les mots les plus familiers. */
    private fun firstStepPicture(gid: String): Exercise {
        if (gid == "u") {
            val correct = Step1Content.containsSoundWords.getValue("u").random(rng)
            val distractors = Step1Content.noUSoundDistractors
                .shuffled(rng)
                .take(if (skills.isEasy(Skill.FIRST_SOUND)) 1 else 2)
            return pictureMatch(gid, isInitial = false, correct, distractors)
        }
        val candidates = Step1Content.initialSoundWords[gid] ?: Step1Content.initialSoundWords.getValue("l")
        val (correct, reference) = targetAndReference(gid, candidates) ?: return listenToLetter(gid)
        val soundId = Progression.graphemeById[gid]?.soundId
        val distractors = Step1Content.initialSoundWords
            .filterKeys { it != gid }
            .values.flatten()
            .distinct()
            .filter { it != correct && StepContent.wordInitialSoundId(it) != soundId && it in WordCatalog.byId }
            .shuffled(rng)
            .take(setup.cards(Skill.FIRST_SOUND) - 1)
        return pictureMatch(gid, isInitial = true, correct, distractors, reference)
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
     * Étapes suivantes : un mot qui commence par ce graphème, sinon un mot où s'entend cette voyelle.
     * Une consonne cachée au milieu d'un mot ne se demande pas : il faudrait la prononcer seule.
     */
    private fun laterStepPicture(gid: String): Exercise? {
        val targetSound = Progression.graphemeById[gid]?.soundId ?: return null
        val traps = setup.cards(Skill.FIRST_SOUND) - 1
        fun others(correct: String, isDistinct: (WordEntry) -> Boolean): List<String> =
            WordCatalog.all.filter { it.id != correct && isDistinct(it) }.shuffled(rng).take(traps).map { it.id }

        val startingWith = WordCatalog.all.filter { w -> w.graphemes.firstOrNull { !it.startsWith("~") } == gid }
        if (startingWith.isNotEmpty()) {
            val (correct, reference) = targetAndReference(gid, startingWith.map { it.id }) ?: return null
            val distractors = others(correct) { StepContent.wordInitialSoundId(it.id) != targetSound }
            return pictureMatch(gid, isInitial = true, correct, distractors, reference)
        }
        if (Progression.graphemeById.getValue(gid).isConsonant) return null
        val containing = WordCatalog.all.filter { w -> gid in w.graphemes }
        if (containing.isEmpty()) return null
        val correct = containing.random(rng).id
        val distractors = others(correct) { targetSound !in StepContent.wordSoundIds(it.id) }
        return if (distractors.size == traps) pictureMatch(gid, isInitial = false, correct, distractors) else null
    }

    private fun pictureMatch(gid: String, isInitial: Boolean, correct: String, distractors: List<String>, reference: String? = null) =
        Exercise.LetterPictureMatch(id(), gid, isInitial, correct, (listOf(correct) + distractors).shuffled(rng), reference)

    fun traceLetter(gid: String): Exercise = if (LetterStrokes.isTraceable(gid)) {
        Exercise.LetterTrace(id(), gid, withSound = !setup.young, cursive = CursiveStrokes.has(gid) && setup.cursive(Skill.TRACE_LETTER))
    } else {
        listenToLetter(gid)
    }

    fun writeLetter(gid: String): Exercise = AlphabetContent.byLetter[gid]?.let { letters.write(id(), it) } ?: traceLetter(gid)

    /** En moyenne section, l'enfant suit le tracé un jour et écrit la lettre tout seul la fois d'après ; ensuite, il ne suit le tracé que la première fois. */
    fun traceOrWrite(gid: String): Exercise {
        val traced = skills.lastPlayedAt(Skill.TRACE_LETTER)
        val alone = if (level == SchoolLevel.MOYENNE) traced > skills.lastPlayedAt(Skill.WRITE_LETTER) else traced > 0L
        return if (alone) writeLetter(gid) else traceLetter(gid)
    }

    // ---- Premiers sons ----

    /** Une image qui commence par une voyelle, la première chose que l'on entend. */
    fun firstVowel(): Exercise {
        soFar.used += Skill.FIRST_SOUND
        return firstStepPicture(vowels.next())
    }

    /** Une voyelle en moyenne section ; ensuite, une image qui commence comme une autre, ou l'intrus. */
    fun firstSound(): Exercise = when {
        level == SchoolLevel.MOYENNE -> firstVowel()
        rng.nextBoolean() -> oddOneOut(preferredGid = null)
        else -> ordered.shuffled(rng).firstNotNullOfOrNull { gid -> (matchLetterToPicture(gid) as? Exercise.LetterPictureMatch)?.takeIf { it.isInitial } } ?: firstVowel()
    }

    /**
     * 2 mots semblables + 1 intrus : trois images, c'est ce qu'un enfant de 4–5 ans garde en mémoire.
     * Celui qui bute cherche d'abord, entre deux images, celle qui commence par une voyelle.
     */
    fun oddOneOut(preferredGid: String?): Exercise {
        if (skills.isEasy(Skill.FIRST_SOUND)) return firstVowel()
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
        val shared = spellings.firstOrNull { reading.reads(listOf(it.id)) } ?: spellings.first()
        return Exercise.WordOddOneOut(id(), shared.id, odd, (same + odd).shuffled(rng))
    }

    /** Son commun aux mots semblables : le son travaillé s'il a assez d'images, sinon un son de l'étape. */
    private fun sharedSound(preferredGid: String?, available: Set<String>): String {
        fun soundOf(gid: String) = Progression.graphemeById[gid]?.soundId
        if (reading.step == 1 && !reading.followsClass) {
            val gid = preferredGid?.takeIf { it in Step1Content.oddOneOutSounds } ?: Step1Content.oddOneOutSounds.random(rng)
            return Progression.graphemeById.getValue(gid).soundId
        }
        preferredGid?.let(::soundOf)?.takeIf { it in available }?.let { return it }
        val ofThisStep = reading.learning.mapNotNull(::soundOf).filter { it in available }
        return ofThisStep.ifEmpty { available.toList() }.random(rng)
    }

    // ---- Oreille ----

    fun anyCount(): Int = OralWords.byCount.keys.random(rng)

    /** Un mot de [count] syllabes, encore jamais entendu dans la séance. */
    fun oralWord(count: Int): String = oralWords.getValue(count).next()

    fun countSyllables(wordId: String): Exercise {
        val right = OralWords.count(wordId)
        val easy = skills.isEasy(Skill.COUNT_SYLLABLES)
        // Simplifié : le nombre le plus éloigné, une syllabe contre trois.
        val others = (OralWords.byCount.keys - right).shuffled(rng).sortedByDescending { if (easy) abs(it - right) else 0 }
            .take(setup.cards(Skill.COUNT_SYLLABLES) - 1)
        return Exercise.SyllableCount(id(), wordId, (others + right).sorted())
    }

    /** Deux ou trois syllabes à réunir (deux si l'enfant bute) ; aucune autre image ne commence par la même. */
    fun robotWord(): Exercise {
        val wordId = oralWord(if (skills.isEasy(Skill.JOIN_SYLLABLES)) 2 else (2..OralWords.maxCount).random(rng))
        fun start(of: String) = OralWords.syllables(of).first()
        val others = OralWords.all.filter { start(it) != start(wordId) }.shuffled(rng).take(setup.cards(Skill.JOIN_SYLLABLES) - 1)
        return Exercise.RobotWord(id(), wordId, (others + wordId).shuffled(rng))
    }

    // ---- Syllabes ----

    /** Deux syllabes de la leçon au premier tour, trois ensuite si l'enfant ne bute pas ; jamais deux qui s'entendent pareil. */
    fun listenToSyllable(target: SyllableOption): Exercise {
        val total = written(Skill.SYLLABLE, syllableLesson.isGentle)
        val kept = mutableListOf(target)
        for (candidate in syllableLesson.syllables.shuffled(rng) + reading.syllables.shuffled(rng)) {
            if (kept.size >= total) break
            if (kept.none { it.spoken.equals(candidate.spoken, ignoreCase = true) || it.written == candidate.written }) kept += candidate
        }
        return Exercise.SyllableListenChoose(id(), target, kept.shuffled(rng))
    }

    fun buildSyllable(target: SyllableOption): Exercise {
        val (consonant, vowel) = target.pieces.map { it.text }
        val extraConsonant = reading.syllables.map { it.pieces[0].text }
            .filter { it != consonant && it != vowel }
            .distinct()
            .randomOrNull(rng)
            ?: Step1Content.consonants.first { it != consonant }
        val extraVowel = reading.syllables.map { it.pieces[1].text }
            .filter { it != vowel && it != consonant && it != extraConsonant }
            .distinct()
            .randomOrNull(rng)
            ?: Step1Content.vowels.first { it != vowel }
        val traps = if (skills.isEasy(Skill.WRITE_SYLLABLE)) listOf(extraConsonant) else listOf(extraConsonant, extraVowel)
        return Exercise.SyllableBuild(id(), target, (listOf(consonant, vowel) + traps).distinct().shuffled(rng))
    }

    // ---- Mots ----

    /** Léo lit avec l'enfant la première fois, et plus tard encore s'il bute. Le reste du temps, il lit seul : le mot n'a que des lettres déjà apprises. */
    fun matchWordToPicture(word: WordEntry): Exercise = Exercise.WordMatchPicture(
        id = id(),
        wordId = word.id,
        choiceWordIds = wordChoices(word),
        readAloud = wordLesson.isGentle || skills.isEasy(Skill.WORD),
    )

    fun findWrittenWord(word: WordEntry): Exercise = Exercise.WordListenChoose(id(), word.id, wordChoices(word))

    /** Deux mots de la leçon au premier tour, trois ensuite si l'enfant ne bute pas ; tous commencent par une lettre différente. */
    private fun wordChoices(target: WordEntry): List<String> {
        val total = written(Skill.WORD, wordLesson.isGentle)
        val kept = mutableListOf(target)
        for (candidate in wordLesson.words.shuffled(rng) + otherWords.shuffled(rng)) {
            if (kept.size >= total) break
            if (kept.none { it.initial == candidate.initial }) kept += candidate
        }
        return kept.map { it.id }.shuffled(rng)
    }

    /** Les mots des autres leçons ouvertes à l'enfant. */
    private val otherWords: List<WordEntry> by lazy { Lessons.readable(SessionMode.WORDS, reading).flatMap { it.words } }

    /** Au premier tour, ou si l'enfant bute, seulement les syllabes du mot, à remettre dans l'ordre. */
    fun buildWord(word: WordEntry): Exercise {
        val needed = word.syllables.map { it.lowercase() }
        if (needed.size == 1) return findWrittenWord(word)
        val traps = if (wordLesson.isGentle || skills.isEasy(Skill.WRITE_WORD)) 0 else (4 - needed.size).coerceAtLeast(1)
        val distractors = reading.pieces.filter { it !in needed }.shuffled(rng).take(traps)
        return Exercise.WordBuildSyllables(id(), word.id, (needed + distractors).shuffled(rng))
    }

    /** Un mot à remettre en ordre : deux ou trois syllabes, toutes différentes. */
    fun isBuildable(word: WordEntry) = word.syllables.size in 2..3 && word.syllables.distinct().size == word.syllables.size

    /** Ceux de la leçon d'abord, puis d'autres qu'il sait lire : une leçon n'a parfois qu'un seul mot long, et le refaire deux fois de suite n'apprendrait rien. */
    private val longWords = Turns {
        val (mine, others) = listOf(wordLesson.words, otherWords).map { words -> words.filter(::isBuildable).shuffled(rng) }
        (mine + others).distinct().ifEmpty { wordLesson.words }
    }

    fun longWord(): WordEntry = longWords.next()

    private companion object {
        /** Avant le rang de tout ce qui a déjà été demandé. */
        const val NEVER = -1
    }
}

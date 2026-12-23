package com.ivanherboch.klemo.content

import kotlin.random.Random

/** Générateur pur Kotlin de séances progressives pour toutes les étapes (1 à 6). */
object StepGenerator {
    fun buildSession(
        step: Int,
        mode: SessionMode,
        sessionMinutes: Int,
        graphemeStates: Map<String, GraphemeState>,
        nowMs: Long,
        rng: Random = Random.Default,
    ): List<Exercise> {
        val safeStep = Progression.safeStep(step)
        val ordered = prioritizeGraphemes(Progression.stepOf(safeStep).graphemeIds, graphemeStates, nowMs)
        val composer = SessionComposer(
            step = safeStep,
            ordered = ordered,
            mastered = graphemeStates.values.filter { SpacedReview.isMastered(it) }.map { it.graphemeId }.toSet(),
            allowed = allowedGraphemes(safeStep, ordered, graphemeStates),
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

    /**
     * Ensemble des graphèmes autorisés pour la micro-progression intra-étape :
     * étapes précédentes + graphèmes de l'étape déjà pratiqués (≥ 1 jour réussi ou maîtrisés)
     * + fenêtre active des 4 premiers graphèmes de [ordered] (à l'étape 1 vierge : `a, l, i, m`).
     */
    private fun allowedGraphemes(
        step: Int,
        ordered: List<String>,
        states: Map<String, GraphemeState>,
    ): Set<String> = buildSet {
        Progression.graphemes.filter { it.step < step }.forEach { add(it.id) }
        Progression.stepOf(step).graphemeIds.forEach { gid ->
            val state = states[gid]
            if (state != null && (state.successDays >= 1 || SpacedReview.isMastered(state))) add(gid)
        }
        addAll(ordered.take(4))
    }
}

/**
 * Compose une séance pour une étape et un enfant donnés.
 * [ordered] : sons de l'étape, du plus urgent au moins urgent ; [mastered] : clés déjà gagnées ;
 * [allowed] : sons que l'enfant peut rencontrer sans être perdu.
 */
private class SessionComposer(
    private val step: Int,
    private val ordered: List<String>,
    private val mastered: Set<String>,
    private val allowed: Set<String>,
    private val rng: Random,
) {
    private val stepSyllables = StepContent.syllablesByStep[step].orEmpty()
    private val usedSyllables = mutableSetOf<String>()

    /** Mot-vedette de l'étape 3 : l'enfant y lit le nom de son jeu. */
    private val starWord: WordEntry? = if (step == 3) WordCatalog.byId[WordCatalog.KLEMO_ID] else null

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

    private fun syllables(count: Int): List<Exercise> = List(count) { i ->
        val syllable = nextSyllable(ordered[i % ordered.size])
        when (i % 3) {
            0 -> Exercise.SyllableSlideBlend("s${step}_s_slide_$i", syllable)
            1 -> listenToSyllable("s${step}_s_listen_$i", syllable)
            else -> buildSyllable("s${step}_s_build_$i", syllable)
        }
    }

    private fun words(count: Int): List<Exercise> {
        val readable = progressiveOrder(StepContent.decodableWordsForStep(step))
        val multiSyllable = progressiveOrder(StepContent.multiSyllableWordsForStep(step))
        return List(count) { i ->
            when {
                i == 0 && starWord != null -> matchWordToPicture("s3_w_klemo", starWord)
                i % 3 == 0 -> matchWordToPicture("s${step}_w_match_$i", readable[i % readable.size])
                i % 3 == 1 -> buildWord("s${step}_w_build_$i", multiSyllable[i % multiSyllable.size])
                else -> oddOneOut("s${step}_w_odd_$i", preferredGid = null)
            }
        }
    }

    /** Séance complète : lettre, son, tracé, syllabes puis mots, du plus simple au plus complet. */
    private fun guided(count: Int): List<Exercise> {
        val g0 = ordered[0]
        val g1 = ordered.getOrElse(1) { g0 }
        val g2 = ordered.getOrElse(2) { g0 }
        val (s0, s1, s2) = listOf(g0, g1, g2).map { nextSyllable(it) }
        val readable = progressiveOrder(StepContent.decodableWordsForStep(step))
        val multiSyllable = progressiveOrder(StepContent.multiSyllableWordsForStep(step))
        fun id(position: Int) = "s${step}_g_$position"
        return listOf(
            listenToLetter(id(0), g0),
            matchLetterToPicture(id(1), g0),
            traceLetter(id(2), g0),
            Exercise.SyllableSlideBlend(id(3), s0),
            listenToSyllable(id(4), s1),
            matchWordToPicture(id(5), starWord ?: readable[0]),
            buildWord(id(6), starWord ?: multiSyllable[0]),
            oddOneOut(id(7), preferredGid = g0),
            buildSyllable(id(8), s2),
            listenToLetter(id(9), g1),
            matchWordToPicture(id(10), readable[1 % readable.size]),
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
        val correct = candidates.random(rng)
        val distractors = Step1Content.initialSoundWords
            .filterKeys { it != gid }
            .values.flatten()
            .distinct()
            .filter { it != correct && Step1Content.wordInitialSound(it) != gid && it in WordCatalog.byId }
            .shuffled(rng)
            .take(2)
        return pictureMatch(id, gid, isInitial = true, correct, distractors)
    }

    /** Étapes 2 à 6 : un mot qui commence par ce graphème, sinon un mot qui le contient. */
    private fun laterStepPicture(id: String, gid: String): Exercise? {
        val targetSound = Progression.graphemeById[gid]?.soundId ?: return null
        fun twoOthers(correct: String, isDistinct: (WordEntry) -> Boolean): List<String> =
            WordCatalog.all.filter { it.id != correct && isDistinct(it) }.shuffled(rng).take(2).map { it.id }

        val startingWith = WordCatalog.all.filter { w -> w.graphemes.firstOrNull { !it.startsWith("~") } == gid }
        if (startingWith.isNotEmpty()) {
            val correct = startingWith.random(rng).id
            val distractors = twoOthers(correct) { StepContent.wordInitialSoundId(it.id) != targetSound }
            return pictureMatch(id, gid, isInitial = true, correct, distractors)
        }
        val containing = WordCatalog.all.filter { w -> gid in w.graphemes }
        if (containing.isEmpty()) return null
        val correct = containing.random(rng).id
        val distractors = twoOthers(correct) { targetSound !in StepContent.wordSoundIds(it.id) }
        return if (distractors.size == 2) pictureMatch(id, gid, isInitial = false, correct, distractors) else null
    }

    private fun pictureMatch(id: String, gid: String, isInitial: Boolean, correct: String, distractors: List<String>) =
        Exercise.LetterPictureMatch(id, gid, isInitial, correct, (listOf(correct) + distractors).shuffled(rng))

    private fun traceLetter(id: String, gid: String): Exercise =
        if (LetterStrokes.isTraceable(gid)) Exercise.LetterTrace(id, gid) else listenToLetter(id, gid)

    // ---- Syllabes ----

    /** Prochaine syllabe à travailler : avec ce son, faite de sons autorisés et pas encore vue, si possible. */
    private fun nextSyllable(gid: String): SyllableOption {
        val permitted = stepSyllables.filter { it.consonantId in allowed && it.vowelId in allowed }
        fun List<SyllableOption>.withSound() = filter { it.consonantId == gid || it.vowelId == gid }
        fun List<SyllableOption>.unseen() = filter { it.written !in usedSyllables }
        val pools = sequenceOf(
            permitted.withSound().unseen(),
            permitted.withSound(),
            permitted.unseen(),
            stepSyllables.withSound().unseen(),
            stepSyllables.withSound(),
            stepSyllables.unseen(),
            stepSyllables,
            Step1Content.syllables,
        )
        return pools.first { it.isNotEmpty() }.random(rng).also { usedSyllables += it.written }
    }

    /** QCM de syllabes sans homophones : d'abord celles qui partagent un son avec la cible, puis l'étape, puis les précédentes. */
    private fun listenToSyllable(id: String, target: SyllableOption, total: Int = 3): Exercise {
        val others = stepSyllables.filter { it.written != target.written }
        val sharing = others.filter { it.consonantId == target.consonantId || it.vowelId == target.vowelId }.shuffled(rng)
        val rest = others.filter { it !in sharing }.shuffled(rng)
        val earlier = (1 until step).flatMap { StepContent.syllablesByStep[it].orEmpty() }
            .filter { it.written != target.written }
            .shuffled(rng)
        val kept = mutableListOf(target)
        for (candidate in sharing + rest + earlier) {
            if (kept.size >= total) break
            val homophone = kept.any {
                it.spoken.equals(candidate.spoken, ignoreCase = true) || it.written.equals(candidate.written, ignoreCase = true)
            }
            if (!homophone) kept += candidate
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

    /** Trie les mots de façon progressive : micro-déchiffrables d'abord, puis par paliers de simplicité. */
    private fun progressiveOrder(pool: List<WordEntry>): List<WordEntry> {
        val (micro, rest) = pool.partition { isMicroDecodable(it) }
        return bySimplicity(micro) + bySimplicity(rest)
    }

    private fun bySimplicity(words: List<WordEntry>): List<WordEntry> =
        words.groupBy { simplicityScore(it) }.toSortedMap().values.flatMap { it.shuffled(rng) }

    /** 0 pour un mot de deux syllabes consonne-voyelle ; plus le score monte, plus le mot est long ou chargé. */
    private fun simplicityScore(word: WordEntry): Int {
        val lengthPenalty = (word.syllables.size - 2).coerceAtLeast(0) * 10
        val clusterPenalty = (word.graphemes.count { !it.startsWith("~") } - word.syllables.size).coerceAtLeast(0)
        return lengthPenalty + clusterPenalty
    }

    /** Vrai si l'enfant a déjà rencontré tous les sons du mot (étapes précédentes ou sons autorisés). */
    private fun isMicroDecodable(word: WordEntry): Boolean = word.graphemes.all { token ->
        if (token.startsWith("~")) return@all true
        val tokenStep = Progression.graphemeStep(token) ?: return@all false
        tokenStep < step || token in allowed ||
            Progression.accentedVowelBase[token] in allowed ||
            (token == "ê" && "è" in allowed)
    }

    private fun matchWordToPicture(id: String, word: WordEntry): Exercise {
        val distractors = StepContent.decodableWordsForStep(step)
            .filter { it.id != word.id }
            .shuffled(rng)
            .distinctBy { it.id }
            .take(2)
            .map { it.id }
        return Exercise.WordMatchPicture(id, word.id, (listOf(word.id) + distractors).shuffled(rng))
    }

    private fun buildWord(id: String, word: WordEntry): Exercise {
        val needed = word.syllables.map { it.lowercase() }
        val distractors = StepContent.syllableDistractorsForStep(step)
            .filter { it !in needed }
            .shuffled(rng)
            .take((4 - needed.size).coerceAtLeast(1))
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

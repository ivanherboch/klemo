package com.ivanherboch.klemo.content

import kotlin.math.abs
import kotlin.random.Random

/** Générateur pur Kotlin de séances progressives, pour chaque classe et toutes les étapes (1 à 6). */
object StepGenerator {
    /**
     * [syllables] et [words] : les leçons que la séance fait pratiquer ; aucune syllabe et aucun mot ne vient d'ailleurs au premier tour.
     * [firstName] : en petite et en moyenne section, on commence par les lettres du prénom.
     * [skills] : ce que l'enfant réussit déjà, pour simplifier ou corser chaque jeu sans sortir de sa classe.
     * [programme] : savoir-faire choisis par les parents pour le bouton « Jouer » ; vide, il suit le programme de la classe.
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
        programme: Set<Skill> = emptySet(),
    ): List<Exercise> {
        val safeStep = Progression.safeStep(step).coerceAtMost(level.maxStep)
        val mine = lettersOfName(firstName)
        val letters = when (level) {
            // « Certaines lettres de son prénom » : les trois premières, puis toutes quand l'enfant est à l'aise.
            SchoolLevel.PETITE -> mine.ifEmpty { NURSERY_VOWELS }.let { if (skills.difficulty(Skill.LETTER) == Difficulty.HARD) it else it.take(3) }
            SchoolLevel.MOYENNE -> (mine + NURSERY_VOWELS).distinct()
            else -> Progression.stepOf(safeStep).graphemeIds
        }
        val composer = SessionComposer(
            setup = GameSetup(level, rng, skills, firstName),
            step = safeStep,
            ordered = prioritizeGraphemes(letters, graphemeStates, nowMs),
            mastered = graphemeStates.values.filter { SpacedReview.isMastered(it) }.map { it.graphemeId }.toSet(),
            syllableLesson = syllables,
            wordLesson = words,
        )
        val count = exerciseCount(mode, sessionMinutes, level)
        val chosen = level.skills.filter { it in programme }
        return if (mode == SessionMode.GUIDED && chosen.isNotEmpty()) composer.programme(chosen, count) else composer.compose(mode, count)
    }

    /** Nombre de jeux, petites leçons non comprises. Une séance complète est plus courte en maternelle, et toutes le sont en petite section. */
    private fun exerciseCount(mode: SessionMode, sessionMinutes: Int, level: SchoolLevel): Int {
        val base = when {
            sessionMinutes <= 5 -> 5
            sessionMinutes <= 7 -> 6
            else -> 7
        }
        return when {
            level == SchoolLevel.PETITE -> if (mode == SessionMode.GUIDED) base else base - 1
            mode != SessionMode.GUIDED -> base
            level.isNursery -> base * 2 - 4
            else -> base * 2 - 2
        }
    }

    /** Sons à revoir aujourd'hui d'abord, puis ceux qui restent à apprendre, enfin ceux qui sont acquis. */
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

/** Savoir-faire que Klémo propose d'emblée dans chaque classe ; les autres arrivent un par un, chacun avec sa petite leçon. */
private val SchoolLevel.familiar: Set<Skill>
    get() = if (this == SchoolLevel.PETITE) setOf(
        Skill.VOCABULARY, Skill.BEAT_SYLLABLES, Skill.TRACE_LINES, Skill.GIVE, Skill.SEATS, Skill.SHAPE, Skill.LENGTH, Skill.TIME, Skill.ANIMALS, Skill.BODY, Skill.THINGS,
    ) else setOf(
        Skill.VOCABULARY, Skill.COUNT_SYLLABLES, Skill.JOIN_SYLLABLES, Skill.FIRST_SOUND, Skill.LETTER, Skill.TRACE_LETTER, Skill.QUANTITY, Skill.GIVE, Skill.COMPARE,
        Skill.SHAPE, Skill.DRAW_SHAPE, Skill.PATTERN, Skill.LENGTH, Skill.TIME, Skill.PLACE, Skill.ANIMALS, Skill.BODY, Skill.THINGS,
    ) + when (this) {
        SchoolLevel.PETITE, SchoolLevel.MOYENNE -> emptySet()
        SchoolLevel.GRANDE -> setOf(Skill.SYLLABLE, Skill.CALCULATE, Skill.NUMBER_LINE)
        SchoolLevel.CP -> setOf(Skill.SYLLABLE, Skill.WRITE_SYLLABLE, Skill.WORD, Skill.WRITE_WORD, Skill.CALCULATE, Skill.NUMBER_LINE)
    }

private val NUMBERS = arrayOf(Domain.NUMBERS, Domain.SHAPES)
private val WRITTEN = arrayOf(Domain.SOUNDS, Domain.READING)
private val WRITTEN_NUMBERS = setOf(Skill.DRAW_SHAPE, Skill.WRITE_NUMBER)
private val WORLD = arrayOf(Domain.SPEECH, Domain.SPACE_TIME, Domain.WORLD)

/** Programme des parents : au moins deux jeux par savoir-faire, sinon une seule réussite ne dirait rien. */
private const val GAMES_PER_SKILL = 2

/** Une comptine se redit une fois, pas huit. */
private val RECITED = setOf(Skill.COUNTING, Skill.WEEK, Skill.MONTHS)

/** Les mêmes choses à tour de rôle, sans fin. */
private class Turns<T>(private val items: List<T>) {
    private var at = 0

    fun next(): T = items[at++ % items.size]
}

/** Voyelles que l'on entend bien au début d'un mot connu : avion, île, olive, étoile. */
private val VOWELS_AT_WORD_START = listOf("a", "i", "o", "é")

/**
 * Compose une séance pour une classe, une étape et un enfant donnés.
 * [ordered] : lettres et sons à travailler, du plus urgent au moins urgent ; [mastered] : ceux qui sont acquis ;
 * [syllableLesson] et [wordLesson] : ce que l'enfant vient d'apprendre, ou revoit.
 */
private class SessionComposer(
    private val setup: GameSetup,
    private val step: Int,
    private val ordered: List<String>,
    private val mastered: Set<String>,
    private val syllableLesson: Lesson,
    private val wordLesson: Lesson,
) {
    private val level = setup.level
    private val skills = setup.skills
    private val rng = setup.rng
    private val stepSyllables = StepContent.syllablesByStep[step].orEmpty()

    private val speech = SpeechGames(setup)
    private val sounds = SoundGames(setup)
    private val letters = LetterGames(setup)
    private val numbers = NumberGames(setup)
    private val world = WorldGames(setup)
    private val looks = Looks(setup)
    private val schoolNumbers = SchoolNumbers(setup, numbers)
    private val reading = ReadingGames(setup, step)
    private val quizzes = QuizGames(setup)
    private val time = TimeGames(setup, quizzes)
    private val hands = HandGames(setup, reading)
    private val handSkills = HandGames.skillsOf(level)

    /** Dans la boîte à jouets, et une fois au moins par séance du jour, rien ne se joue sur des cartes. */
    private var onlyHands = false

    /** La lettre la plus urgente d'abord, puis les autres dans le désordre : deux ou trois par séance, jamais toujours les mêmes. */
    private val fewLetters = Turns(if (setup.young) ordered.take(1) + ordered.drop(1).shuffled(rng) else ordered)
    private val tracedLetters = Turns(ordered)

    /** Une lettre s'écrit seule sur l'ardoise : ni « ou », ni « é ». */
    private val writtenLetters = Turns(ordered.filter { it in AlphabetContent.byLetter }.ifEmpty { NURSERY_VOWELS })
    private val vowels = setup.deck(VOWELS_AT_WORD_START)
    private val lines = setup.deck(Line.entries)
    private val syllablesInTurn = Turns(syllableLesson.syllables)
    private val wordsInTurn = Turns(wordLesson.words)

    /** Mots des jeux d'oreille pas encore utilisés dans cette séance. */
    private val oralWords = OralWords.byCount.mapValues { (_, ids) -> setup.deck(ids) }

    /** Savoir-faire déjà au programme de cette séance. */
    private val used = mutableSetOf<Skill>()
    private var reviewed = false
    private var position = 0

    private fun id() = "s${step}_${position++}"

    /** Lettres, syllabes ou mots écrits à choisir : deux au premier tour d'une leçon ou si l'enfant bute, et d'abord deux en petite section. */
    private fun written(skill: Skill, gentle: Boolean = false): Int = when {
        gentle || skills.isEasy(skill) -> 2
        setup.youngest -> setup.cards(skill)
        else -> 3
    }

    fun compose(mode: SessionMode, count: Int): List<Exercise> = when (mode) {
        SessionMode.LETTERS -> letters(count)
        SessionMode.SYLLABLES -> syllables(count)
        SessionMode.WORDS -> words(count)
        SessionMode.EARS -> ears(count)
        SessionMode.NUMBERS -> numbers(count)
        SessionMode.DISCOVER -> world(count)
        SessionMode.WRITING -> writing(count)
        SessionMode.TOYS -> toys(count)
        SessionMode.GUIDED -> when (level) {
            SchoolLevel.PETITE -> guidedPetite(count)
            SchoolLevel.MOYENNE -> guidedMoyenne(count)
            SchoolLevel.GRANDE -> guidedGrande(count)
            SchoolLevel.CP -> guided(count)
        }
    }

    // ---- Un jeu et une leçon pour chaque savoir-faire ----

    /** Aucun savoir-faire ne peut rester sans jeu : le compilateur le vérifie ici, et `Looks` fait de même pour les leçons. */
    private fun game(skill: Skill): Exercise {
        val first = used.add(skill)
        // On prend et on pose d'abord. Les cartes à choisir viennent ensuite : quand le jeu revient dans la séance, et un autre jour, de temps en temps en petite section, une fois sur deux après.
        if (skill in handSkills && (onlyHands || first && (!skills.isKnown(skill) || rng.nextInt(4) >= if (setup.youngest) 1 else 2))) return hands.of(skill, id())
        return when (skill) {
            Skill.VOCABULARY -> speech.name(id())
            Skill.CATEGORY -> speech.category(id())
            Skill.CLOSE_WORDS -> speech.closeWords(id())
            Skill.EMOTIONS -> speech.emotion(id())
            Skill.STORY -> speech.story(id())
            Skill.SENTENCE, Skill.SYNONYMS, Skill.MEANINGS, Skill.WORD_FAMILY, Skill.CHARACTERS, Skill.OPPOSITES, Skill.WRITINGS, Skill.SOLIDS, Skill.DURATION, Skill.PAST, Skill.TOWN, Skill.PLAN, Skill.GLOBE,
            Skill.YOUNG_ANIMALS, Skill.ANIMAL_LIFE, Skill.LIVING, Skill.JOINTS, Skill.FOOD, Skill.TOOLS, Skill.WATER, Skill.EXPERIMENTS, Skill.ENVIRONMENT, Skill.RULES, Skill.PICTURES, Skill.FRANCE,
            -> quizzes.ask(id(), skill)
            Skill.LIFE_CYCLE, Skill.MAKING -> if (rng.nextInt(3) == 0) quizzes.ask(id(), skill) else world.sequence(id(), skill)
            Skill.BEAT_SYLLABLES -> Exercise.SyllableDrum(id(), oralWord((2..OralWords.maxCount).random(rng)), Skill.BEAT_SYLLABLES)
            Skill.HEAR_NOISE -> sounds.noise(id())
            Skill.NUANCE -> sounds.nuance(id())
            Skill.COUNT_SYLLABLES -> if (rng.nextInt(4) == 0) sounds.longestWord(id()) else countSyllables(oralWord(anyCount()))
            Skill.JOIN_SYLLABLES -> robotWord()
            Skill.FIRST_SYLLABLE -> sounds.firstSyllable(id())
            Skill.CHANGE_SYLLABLES -> sounds.changeSyllable(id())
            Skill.RHYME -> sounds.rhyme(id())
            Skill.FIRST_SOUND -> firstSound()
            Skill.HEAR_SOUND -> sounds.hearSound(id(), ordered)
            Skill.LOCATE_SOUND -> sounds.locateSound(id())
            Skill.FIRST_NAME -> letters.firstName(id())
            Skill.LETTER -> if (!setup.young && rng.nextBoolean()) letters.byName(id()) else listenToLetter(fewLetters.next())
            Skill.LETTER_TWINS -> letters.twins(id(), ordered)
            Skill.TRACE_LINES -> Exercise.LineTrace(id(), lines.next())
            Skill.TRACE_LETTER -> traceLetter(tracedLetters.next())
            Skill.WRITE_LETTER -> writeLetter(writtenLetters.next())
            Skill.SYLLABLE -> listenToSyllable(syllablesInTurn.next())
            Skill.WRITE_SYLLABLE -> buildSyllable(syllablesInTurn.next())
            Skill.WORD -> wordsInTurn.next().let { if (rng.nextBoolean()) matchWordToPicture(it) else findWrittenWord(it) }
            Skill.WRITE_WORD -> buildWord(longWord())
            Skill.SPELL -> reading.spell(id())
            Skill.ALPHABET -> if (rng.nextInt(4) == 0) quizzes.ask(id(), skill) else reading.alphabet(id())
            Skill.AGREEMENT -> if (rng.nextInt(3) == 0) quizzes.ask(id(), skill) else reading.agreement(id())
            Skill.READ_SENTENCE -> reading.readSentence(id())
            Skill.ORDER_SENTENCE -> reading.orderSentence(id())
            Skill.PUNCTUATION -> if (rng.nextBoolean()) quizzes.ask(id(), skill) else reading.punctuation(id())
            Skill.QUANTITY -> numbers.quantity(id())
            Skill.GIVE -> numbers.give(id())
            Skill.SEATS -> hands.seats(id())
            Skill.SAME_QUANTITY -> numbers.sameQuantity(id())
            Skill.COMPARE -> numbers.compare(id())
            Skill.DIGIT -> numbers.digit(id())
            Skill.TRACE_DIGIT -> numbers.traceDigit(id())
            Skill.WRITE_NUMBER -> numbers.writeNumber(id())
            Skill.COUNTING -> numbers.counting(id())
            Skill.ONE_MORE -> numbers.oneMore(id())
            Skill.DECOMPOSE -> numbers.decompose(id())
            Skill.CALCULATE -> numbers.calculate(id())
            Skill.SHARE -> numbers.share(id())
            Skill.NUMBER_LINE -> numbers.missingNumber(id())
            Skill.RANK -> numbers.rank(id())
            Skill.MOVE -> numbers.move(id())
            Skill.PROBLEM -> schoolNumbers.problem(id())
            Skill.GROUPS -> schoolNumbers.groups(id())
            Skill.DOUBLES -> schoolNumbers.doubles(id())
            Skill.COMPARE_NUMBERS -> schoolNumbers.compareNumbers(id())
            Skill.TENS -> schoolNumbers.tens(id())
            Skill.NUMBER_WORDS -> schoolNumbers.numberWords(id())
            Skill.TABLES -> schoolNumbers.tables(id())
            Skill.MONEY -> schoolNumbers.money(id())
            Skill.CORNERS -> schoolNumbers.corners(id())
            Skill.MEASURE -> schoolNumbers.measure(id())
            Skill.DATA -> schoolNumbers.data(id())
            Skill.SHAPE -> numbers.shape(id())
            Skill.DRAW_SHAPE -> numbers.drawShape(id())
            Skill.ASSEMBLY -> numbers.assembly(id())
            Skill.PATTERN -> numbers.necklace(id())
            Skill.LENGTH -> numbers.pencils(id())
            Skill.SORT_SIZE -> numbers.sortedPencils(id())
            Skill.WEIGHT -> numbers.weight(id())
            Skill.TIME -> world.moment(id())
            Skill.SEQUENCE -> world.sequence(id())
            Skill.WEEK -> world.week(id())
            Skill.MONTHS -> world.months(id())
            Skill.DAY_MOMENTS -> time.dayMoments(id())
            Skill.CALENDAR -> time.calendar(id())
            Skill.CLOCK -> time.clock(id())
            Skill.PLACE -> world.place(id())
            Skill.LEFT_RIGHT -> world.leftRight(id())
            Skill.PATH -> world.path(id())
            Skill.LANDSCAPE -> world.landscape(id())
            Skill.PLANTS -> world.plant(id())
            Skill.COLORS -> world.color(id())
            Skill.BODY -> world.body(id())
            Skill.ANIMALS, Skill.HEALTH, Skill.THINGS, Skill.MATTER -> world.fact(id(), skill)
            Skill.SENSES, Skill.SAFETY -> if (rng.nextBoolean()) quizzes.ask(id(), skill) else world.fact(id(), skill)
        }
    }

    /** Ce qui s'apprend sans pouvoir se tromper, avant le premier jeu. */
    private fun lesson(skill: Skill): Exercise? = when (skill) {
        Skill.SYLLABLE, Skill.WRITE_SYLLABLE -> Exercise.SyllableSlideBlend(id(), syllableLesson.syllables[0])
        else -> looks.of(skill, id())
    }

    /** Le jeu, précédé de sa leçon pour un savoir-faire nouveau, ou pour celui qui a posé problème un autre jour : une reprise par séance, pas plus. */
    private fun lessonAndGame(skill: Skill): List<Exercise> {
        if (setup.youngest && skill == Skill.STORY && (!isMet(skill) || rng.nextInt(3) > 0)) return album()
        val explained = when {
            skill in used -> false
            !isMet(skill) -> true
            else -> skills.awaitsReview(skill) && !reviewed.also { reviewed = true }
        }
        return listOfNotNull(if (explained) lesson(skill) else null, game(skill))
    }

    /** En petite section, un album de Léo apprend à écouter une histoire mieux qu'une leçon : la question vient après la dernière page. */
    private fun album(): List<Exercise> {
        used += Skill.STORY
        return speech.album(::id)
    }

    // ---- Ce que la séance fait travailler ----

    private fun isMet(skill: Skill) = skill in level.familiar || skills.isKnown(skill)

    private fun pool(vararg domains: Domain) = level.skills.filter { it.domain in domains }

    /** Ce qui a posé problème un autre jour ; quand sa marche d'en dessous résiste aussi, c'est elle qu'on reprend d'abord. */
    private fun waiting(pool: List<Skill>): List<Skill> = pool.filter(skills::awaitsReview).let { due -> due.filter { it.buildsOn !in due } }

    /** Parmi ce que l'enfant a déjà rencontré : ce qui a posé problème un autre jour, sinon ce qu'il est le plus temps de revoir. */
    private fun next(pool: List<Skill>): Skill {
        val met = pool.filter { isMet(it) || it in used }.ifEmpty { pool }
        val left = (met - used).ifEmpty { met }
        return waiting(left).ifEmpty { left.shuffled(rng).sortedByDescending(skills::urgency).take(((left.size + 2) / 3).coerceAtMost(4)) }.random(rng)
    }

    private fun turn(vararg domains: Domain): List<Exercise> = lessonAndGame(next(pool(*domains)))

    /**
     * Le moment de découverte : un savoir-faire de [pool] jamais travaillé, le premier de son domaine dont la marche d'en dessous tient. Ce qui a posé problème a sa propre place ([around]) et
     * ne prend celle-ci que si trop de choses résistent ; quand tout est connu, c'est ce qui attend depuis le plus longtemps.
     */
    private fun discovery(pool: List<Skill>): List<Exercise> {
        val left = pool - used
        val review = waiting(left).randomOrNull(rng)
        val unseen = left.filterNot(::isMet)
        val fresh = unseen.filter(::isReady).ifEmpty { unseen }.groupBy { it.domain }.values.randomOrNull(rng)?.first() ?: left.filter(::isUnplayed).randomOrNull(rng)
        return lessonAndGame((if (skills.isOverloaded) review ?: fresh else fresh ?: review) ?: next(pool))
    }

    private fun isReady(skill: Skill) = skills.isReady(skill) { isMet(it) || it !in level.skills }

    private fun isUnplayed(skill: Skill) = skills.lastPlayedAt(skill) == 0L

    /** Ce qui a posé problème un autre jour et que la séance n'a pas encore repris. */
    private fun pending(pool: List<Skill>): Skill? = if (reviewed) null else waiting(pool - used).randomOrNull(rng)

    /** La reprise du jour, quel que soit son domaine ; sinon le monde et, pour un enfant qui réussit très bien, une seconde découverte. */
    private fun around(): List<Exercise> {
        val review = pending(level.skills)
        return when {
            review != null -> lessonAndGame(review)
            skills.isThriving -> discovery(pool(*WORLD))
            else -> turn(*WORLD)
        }
    }

    /**
     * Programme choisi par les parents : deux ou trois jeux par savoir-faire, chacun précédé de sa leçon. S'ils sont nombreux,
     * chaque séance en prend quelques-uns, à tour de rôle : ceux qu'il est le plus temps de revoir.
     */
    fun programme(chosen: List<Skill>, count: Int): List<Exercise> {
        val today = chosen.shuffled(rng).sortedWith(compareBy({ !skills.awaitsReview(it) }, { -skills.urgency(it) })).take((count / GAMES_PER_SKILL).coerceAtLeast(1))
        return today.sorted().flatMapIndexed { index, skill ->
            val games = count / today.size + if (index < count % today.size) 1 else 0
            if (setup.youngest && skill == Skill.STORY) album() + List(games - 1) { game(skill) } else listOfNotNull(lesson(skill)) + List(if (skill in RECITED) minOf(games, GAMES_PER_SKILL) else games) { game(skill) }
        }
    }

    // ---- Séances ----

    /** Reconnaître une lettre, l'entendre, la tracer, puis l'écrire sans tracé à suivre ; et, à tour de rôle, le prénom et la même lettre dans une autre écriture. */
    private fun letters(count: Int): List<Exercise> {
        if (setup.youngest) return firstLetters(count)
        val moyenne = level == SchoolLevel.MOYENNE
        var heard = 0
        val hear = { if (moyenne) firstVowel() else matchLetterToPicture(ordered[heard++ % ordered.size]) }
        // La lettre à revoir passe la première ; les vingt-six viennent après elle.
        val find = { if (used.add(Skill.LETTER)) listenToLetter(fewLetters.next()) else game(Skill.LETTER) }
        val trace = { game(Skill.TRACE_LETTER) }
        val write = { game(Skill.WRITE_LETTER) }
        val games = Turns(if (moyenne) listOf(find, trace, write, hear) else listOf(find, hear, trace, write))
        val start = List(3) { games.next()() }
        return start + discovery(listOf(Skill.FIRST_NAME, Skill.LETTER_TWINS)) + List(count - 4) { games.next()() }
    }

    /** Petite section : son prénom ou une de ses lettres, le geste, et l'on recommence. */
    private fun firstLetters(count: Int): List<Exercise> {
        val start = discovery(listOf(Skill.FIRST_NAME, Skill.LETTER))
        val turns = Turns(listOf(Skill.TRACE_LINES, Skill.LETTER, Skill.FIRST_NAME).filter { isMet(it) || it in used })
        return start + List(count - 1) { game(turns.next()) }
    }

    /** Jeux d'oreille : on frappe un mot, on compte ses syllabes, puis on joue avec les sons. */
    private fun ears(count: Int): List<Exercise> {
        if (setup.youngest) return firstEars(count)
        return tapAndCount(oralWord(2)) + discovery(pool(Domain.SOUNDS)) + List(count - 3) { turn(Domain.SOUNDS) }.flatten()
    }

    /** Petite section : frapper un mot, puis reconnaître un bruit ou distinguer deux mots proches, et l'on recommence. */
    private fun firstEars(count: Int): List<Exercise> {
        val start = listOf(game(Skill.BEAT_SYLLABLES)) + discovery(listOf(Skill.HEAR_NOISE, Skill.CLOSE_WORDS))
        val turns = Turns(listOf(Skill.BEAT_SYLLABLES, Skill.HEAR_NOISE, Skill.CLOSE_WORDS).filter { isMet(it) || it in used })
        return start + List(count - 2) { game(turns.next()) }
    }

    /** La boîte à jouets : deux jeux déjà connus, une découverte, puis ceux qui n'ont pas encore servi. */
    private fun toys(count: Int): List<Exercise> {
        onlyHands = true
        val start = List(2) { lessonAndGame(next(handSkills)) }.flatten() + discovery(handSkills)
        val left = handSkills.filter { isMet(it) && it !in used }.shuffled(rng).sortedByDescending(skills::urgency)
        val turns = Turns(left + handSkills.filter { it in used }.shuffled(rng))
        return start + List(count - 3) { lessonAndGame(turns.next()) }.flatten()
    }

    /** Une séance de nombres commence par une collection à construire, où l'on ne peut pas se tromper ; nombres et formes alternent ensuite. */
    private fun numbers(count: Int): List<Exercise> {
        val first = game(if (level.isNursery) Skill.GIVE else Skill.QUANTITY)
        val turns = Turns(listOf(Domain.SHAPES, Domain.NUMBERS))
        return listOf(first) + turn(turns.next()) + discovery(pool(*NUMBERS)) + List(count - 3) { turn(turns.next()) }.flatten()
    }

    private fun world(count: Int): List<Exercise> {
        val turns = Turns(WORLD.toList())
        return List(2) { turn(turns.next()) }.flatten() + discovery(pool(*WORLD)) + List(count - 3) { turn(turns.next()) }.flatten()
    }

    /** Une séance d'ardoise : une lettre suivie du doigt puis écrite, une forme à dessiner, un nombre à écrire, et d'autres lettres. */
    private fun writing(count: Int): List<Exercise> {
        val letter = writtenLetters.next()
        used += setOf(Skill.TRACE_LETTER, Skill.WRITE_LETTER)
        val turns = Turns(listOf(Skill.DRAW_SHAPE, Skill.WRITE_NUMBER, Skill.WRITE_LETTER))
        return listOf(traceLetter(letter), writeLetter(letter)) + List(count - 2) { game(turns.next()) }
    }

    /**
     * Un jeu de nombres ou de formes : à écrire ou à dessiner si la séance n'a pas encore fait écrire ([writes]), à toucher sinon.
     * Les séances les plus courtes, sans lettre à écrire, alternent.
     */
    private fun numberGame(count: Int, writes: Boolean): List<Exercise> {
        val (written, touched) = pool(*NUMBERS).partition { it in WRITTEN_NUMBERS }
        val due = count > 6 || written.maxOf(skills::lastPlayedAt) < touched.maxOf(skills::lastPlayedAt)
        return lessonAndGame(next(if (due && !writes) written.filter(::isMet) else touched))
    }

    private fun tapAndCount(wordId: String): List<Exercise> {
        used += Skill.COUNT_SYLLABLES
        return listOf(Exercise.SyllableDrum(id(), wordId), countSyllables(wordId))
    }

    /** Séance de petite section, la plus courte : parler, écouter, les nombres, une découverte et le monde ; puis son prénom ou un tracé, et une forme. */
    private fun guidedPetite(count: Int): List<Exercise> {
        val talk = turn(Domain.SPEECH)
        val ear = turn(Domain.SOUNDS)
        val number = turn(*NUMBERS)
        // Si rien ne s'est encore pris ni posé, c'est le moment : toucher Léo, mettre la balle sous la table, ranger des couleurs.
        onlyHands = (talk + ear + number).none { it is Exercise.Arrange || it is Exercise.TouchLeo }
        val fits = { skill: Skill -> !onlyHands || skill in handSkills }
        val around = lessonAndGame(pending(level.skills.filter(fits)) ?: next(pool(Domain.SPACE_TIME, Domain.WORLD).filter(fits)))
        onlyHands = false
        val more = listOf(Domain.READING, Domain.SHAPES).take((count - 5).coerceAtLeast(0)).flatMap { turn(it) }
        return talk + ear + number + discovery(level.skills) + around + more
    }

    /** Séance de moyenne section : une lettre de son prénom, l'oreille, les nombres, une découverte et le monde. Rien à lire. */
    private fun guidedMoyenne(count: Int): List<Exercise> {
        val letter = fewLetters.next()
        used += setOf(Skill.LETTER, Skill.TRACE_LETTER, Skill.WRITE_LETTER)
        val ear = tapAndCount(oralWord(2))
        val trace = if (count > 6) listOf(traceOrWrite(letter)) else emptyList()
        val number = numberGame(count, writes = trace.any { it is Exercise.WriteSign })
        val around = around()
        val more = listOf(
            { turn(Domain.SHAPES) },
            { listOf(firstVowel()) },
            { turn(*WORLD) },
        ).take((count - 7).coerceAtLeast(0)).flatMap { it() }
        return listOf(listenToLetter(letter)) + trace + ear + number + discovery(level.skills) + around + more
    }

    /** Séance de grande section : une lettre, puis son son un jour et son écriture le lendemain, l'oreille, les nombres, une découverte, le monde, puis une syllabe fabriquée en faisant glisser la consonne. */
    private fun guidedGrande(count: Int): List<Exercise> {
        val letter = ordered[0]
        val syllable = syllableLesson.syllables[0]
        used += Skill.LETTER
        val ear = tapAndCount(oralWord(anyCount()))
        val heardLast = skills.lastPlayedAt(Skill.FIRST_SOUND) > maxOf(skills.lastPlayedAt(Skill.TRACE_LETTER), skills.lastPlayedAt(Skill.WRITE_LETTER))
        val letterAgain = when {
            count <= 6 -> emptyList()
            heardLast -> listOf(traceOrWrite(letter)).also { used += setOf(Skill.TRACE_LETTER, Skill.WRITE_LETTER) }
            else -> listOf(matchLetterToPicture(letter)).also { used += Skill.FIRST_SOUND }
        }
        val number = numberGame(count, writes = letterAgain.any { it is Exercise.WriteSign })
        val around = around()
        if (count > 8) used += Skill.SYLLABLE
        val found = discovery(level.skills)
        val more = listOf(
            { if (found.any { it is Exercise.SyllableSlideBlend }) turn(Domain.SHAPES) else listOf(Exercise.SyllableSlideBlend(id(), syllable)) },
            { listOf(listenToSyllable(syllable)) },
            { turn(Domain.SHAPES) },
        ).take((count - 7).coerceAtLeast(0)).flatMap { it() }
        // Un jour la lettre de l'étape, un jour l'une des vingt-six, si la première revient dans la séance : leur nom à toutes se sait avant le CP.
        val named = if (letterAgain.isNotEmpty() && rng.nextBoolean()) letters.byName(id()) else listenToLetter(letter)
        return listOf(named) + letterAgain + ear + number + found + around + more
    }

    /** Premier tour : on fabrique chaque syllabe en la glissant, puis on la reconnaît. Ensuite, on la reconnaît et on l'écrit. */
    private fun syllables(count: Int): List<Exercise> {
        val learned = syllableLesson.syllables
        if (!syllableLesson.isGentle) {
            // Avec deux syllabes, on inverse les jeux à chaque passage pour que chacune ait les deux.
            return List(count) { i ->
                val turn = if (learned.size % 2 == 0) i + i / learned.size else i
                val syllable = learned[i % learned.size]
                if (turn % 2 == 0) listenToSyllable(syllable) else buildSyllable(syllable)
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
        return games.take(count).map { (syllable, slide) -> if (slide) Exercise.SyllableSlideBlend(id(), syllable) else listenToSyllable(syllable) }
    }

    /**
     * Premier tour : retrouver l'image de chaque mot lu avec Léo, retrouver le mot écrit, puis remettre deux syllabes dans l'ordre.
     * Ensuite : lire seul les mots déchiffrables, avec plus de choix, et chercher un intrus.
     */
    private fun words(count: Int): List<Exercise> {
        val learned = wordLesson.words
        fun word(position: Int) = learned[position % learned.size]
        if (!wordLesson.isGentle) {
            return List(count) { i ->
                when (i) {
                    0, 3 -> matchWordToPicture(word(i / 3))
                    1, 5 -> findWrittenWord(word(i / 2 + 1))
                    2, 6 -> buildWord(if (i == 2) word(2) else word(0))
                    else -> oddOneOut(preferredGid = null)
                }
            }
        }
        val games = List(count - 1) { i ->
            if (i / learned.size % 2 == 0) matchWordToPicture(word(i)) else findWrittenWord(word(i))
        }
        return games + buildWord(learned.firstOrNull(::isBuildable) ?: word(0))
    }

    /** Un mot à remettre en ordre : deux ou trois syllabes, toutes différentes. */
    private fun isBuildable(word: WordEntry) = word.syllables.size in 2..3 && word.syllables.distinct().size == word.syllables.size

    private fun longWord(): WordEntry {
        val learned = wordLesson.words.filter(::isBuildable).ifEmpty { Lessons.roundOf(wordLesson).flatMap { it.words }.filter(::isBuildable) }
        return learned.ifEmpty { wordLesson.words }.random(rng)
    }

    /** Séance complète : lettre, son, tracé, puis syllabes et mots tirés des leçons, avec un jeu de nombres et un jeu du monde pour souffler. */
    private fun guided(count: Int): List<Exercise> {
        val g0 = ordered[0]
        val (s0, s1) = syllableLesson.syllables
        // À l'étape 3, l'enfant lit toujours le nom de son jeu.
        val star = if (step == 3) WordCatalog.byId[WordCatalog.KLEMO_ID] else null
        val w0 = star ?: wordLesson.words[0]
        val w1 = wordLesson.words.first { it.id != w0.id }
        used += setOf(Skill.LETTER, Skill.FIRST_SOUND, Skill.TRACE_LETTER, Skill.WRITE_LETTER, Skill.SYLLABLE, Skill.WORD)
        // Une seule nouveauté par séance : un jour les sons et les lettres, un jour les nombres, un jour le monde ; d'abord là où il reste un jeu jamais joué.
        val days = listOf(WRITTEN, NUMBERS, WORLD)
        val fresh = days.filter { !pool(*it).all(::isMet) }.ifEmpty { days.filter { pool(*it).any(::isUnplayed) } }
        val due = days.filter { pool(*it).any(skills::awaitsReview) }
        // La nouveauté laisse sa place à ce qui doit revenir : il reste d'autres domaines à découvrir.
        val news = (if (skills.isOverloaded) due else fresh.filter { it !in due }).ifEmpty { fresh }.ifEmpty { days }.random(rng)
        fun part(domains: Array<Domain>, usual: () -> List<Exercise>): List<Exercise> {
            val review = pending(pool(*domains))
            return when {
                domains === news && (review == null || rng.nextBoolean()) -> discovery(pool(*domains))
                review != null -> lessonAndGame(review)
                else -> usual()
            }
        }
        return listOf(
            { listOf(listenToLetter(g0)) },
            { part(WRITTEN) { listOf(matchLetterToPicture(g0)) } },
            { listOf(traceOrWrite(g0)) },
            { listOf(Exercise.SyllableSlideBlend(id(), s0)) },
            { listOf(listenToSyllable(s0)) },
            { part(NUMBERS) { turn(*NUMBERS) } },
            { listOf(matchWordToPicture(w0)) },
            { part(WORLD) { turn(*WORLD) } },
            { listOf(findWrittenWord(w0)) },
            { listOf(if (wordLesson.isGentle) Exercise.SyllableSlideBlend(id(), s1) else oddOneOut(preferredGid = g0)) },
            { listOf(if (syllableLesson.isGentle) listenToSyllable(s1) else buildSyllable(s1)) },
            { listOf(matchWordToPicture(w1)) },
        ).take(count).flatMap { it() }
    }

    // ---- Lettres ----

    private fun listenToLetter(gid: String, known: Set<String> = mastered): Exercise {
        // Le « h » ne s'entend pas : on propose à la place le premier son audible de l'étape.
        // Jusqu'en moyenne section, on ne cherche que son nom : le H de « Hugo » se demande comme les autres.
        val audible = if (gid == Progression.SILENT_H && !setup.young) {
            Progression.stepOf(step).graphemeIds.firstOrNull { it != Progression.SILENT_H } ?: "a"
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
        if (kept.size < total) addFrom(Progression.graphemes.filter { it.step <= step && it.id != Progression.SILENT_H })
        return kept.map { it.id }.shuffled(rng)
    }

    private fun GraphemeDef.soundsOrLooksLike(other: GraphemeDef): Boolean =
        soundId == other.soundId ||
            display.equals(other.display, ignoreCase = true) ||
            spoken.equals(other.spoken, ignoreCase = true)

    private fun isConfusable(a: String, b: String, known: Set<String>): Boolean {
        if (a in known && b in known) return false
        return CONFUSABLE_PAIRS.any { (x, y) -> (x == a && y == b) || (x == b && y == a) }
    }

    private fun matchLetterToPicture(gid: String): Exercise = when {
        gid == Progression.SILENT_H ->
            Exercise.WordMatchPicture(id(), "herbe", listOf("herbe", "lapin", "pomme").shuffled(rng))
        step == 1 -> firstStepPicture(gid)
        else -> laterStepPicture(gid) ?: listenToLetter(gid, known = emptySet())
    }

    /** Étape 1 : associations choisies à la main parmi les mots les plus familiers. */
    private fun firstStepPicture(gid: String): Exercise {
        if (gid == "u") {
            val correct = Step1Content.containsSoundWords.getValue("u").random(rng)
            val distractors = Step1Content.noUSoundDistractors
                .filter { !Step1Content.wordContainsGrapheme(it, "u") }
                .shuffled(rng)
                .take(if (skills.isEasy(Skill.FIRST_SOUND)) 1 else 2)
            return pictureMatch(gid, isInitial = false, correct, distractors)
        }
        val candidates = Step1Content.initialSoundWords[gid] ?: Step1Content.initialSoundWords.getValue("l")
        val (correct, reference) = targetAndReference(gid, candidates) ?: return listenToLetter(gid)
        val distractors = Step1Content.initialSoundWords
            .filterKeys { it != gid }
            .values.flatten()
            .distinct()
            .filter { it != correct && Step1Content.wordInitialSound(it) != gid && it in WordCatalog.byId }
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
     * Étapes 2 à 6 : un mot qui commence par ce graphème, sinon un mot où s'entend cette voyelle.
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

    private fun traceLetter(gid: String): Exercise = if (LetterStrokes.isTraceable(gid)) {
        Exercise.LetterTrace(id(), gid, withSound = !setup.young, cursive = CursiveStrokes.has(gid) && setup.cursive(Skill.TRACE_LETTER))
    } else {
        listenToLetter(gid)
    }

    private fun writeLetter(gid: String): Exercise = AlphabetContent.byLetter[gid]?.let { letters.write(id(), it) } ?: traceLetter(gid)

    /** En moyenne section, l'enfant suit le tracé un jour et écrit la lettre tout seul la fois d'après ; ensuite, il ne suit le tracé que la première fois. */
    private fun traceOrWrite(gid: String): Exercise {
        val traced = skills.lastPlayedAt(Skill.TRACE_LETTER)
        val alone = if (level == SchoolLevel.MOYENNE) traced > skills.lastPlayedAt(Skill.WRITE_LETTER) else traced > 0L
        return if (alone) writeLetter(gid) else traceLetter(gid)
    }

    // ---- Oreille ----

    private fun anyCount(): Int = OralWords.byCount.keys.random(rng)

    /** Un mot de [count] syllabes, encore jamais entendu dans la séance. */
    private fun oralWord(count: Int): String = oralWords.getValue(count).next()

    private fun countSyllables(wordId: String): Exercise {
        val right = OralWords.count(wordId)
        val easy = skills.isEasy(Skill.COUNT_SYLLABLES)
        // Simplifié : le nombre le plus éloigné, une syllabe contre trois.
        val others = (OralWords.byCount.keys - right).shuffled(rng).sortedByDescending { if (easy) abs(it - right) else 0 }
            .take(setup.cards(Skill.COUNT_SYLLABLES) - 1)
        return Exercise.SyllableCount(id(), wordId, (others + right).sorted())
    }

    /** Deux ou trois syllabes à réunir (deux si l'enfant bute) ; aucune autre image ne commence par la même. */
    private fun robotWord(): Exercise {
        val wordId = oralWord(if (skills.isEasy(Skill.JOIN_SYLLABLES)) 2 else (2..OralWords.maxCount).random(rng))
        fun start(of: String) = OralWords.syllables(of).first()
        val others = OralWords.all.filter { start(it) != start(wordId) }.shuffled(rng).take(setup.cards(Skill.JOIN_SYLLABLES) - 1)
        return Exercise.RobotWord(id(), wordId, (others + wordId).shuffled(rng))
    }

    // ---- Syllabes ----

    /** Deux syllabes de la leçon au premier tour, trois ensuite si l'enfant ne bute pas ; jamais deux qui s'entendent pareil. */
    private fun listenToSyllable(target: SyllableOption): Exercise {
        val total = written(Skill.SYLLABLE, syllableLesson.isGentle)
        val kept = mutableListOf(target)
        for (candidate in syllableLesson.syllables.shuffled(rng) + stepSyllables.shuffled(rng)) {
            if (kept.size >= total) break
            if (kept.none { it.spoken.equals(candidate.spoken, ignoreCase = true) || it.written == candidate.written }) kept += candidate
        }
        return Exercise.SyllableListenChoose(id(), target, kept.shuffled(rng))
    }

    private fun buildSyllable(target: SyllableOption): Exercise {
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
        val traps = if (skills.isEasy(Skill.WRITE_SYLLABLE)) listOf(extraConsonant) else listOf(extraConsonant, extraVowel)
        return Exercise.SyllableBuild(id(), target, (listOf(consonant, vowel) + traps).distinct().shuffled(rng))
    }

    // ---- Mots ----

    /** Léo lit avec l'enfant au premier tour, et plus tard encore s'il bute ou si le mot contient des sons d'une étape à venir. */
    private fun matchWordToPicture(word: WordEntry): Exercise = Exercise.WordMatchPicture(
        id = id(),
        wordId = word.id,
        choiceWordIds = wordChoices(word),
        readAloud = wordLesson.isGentle || skills.isEasy(Skill.WORD) || !WordCatalog.isDecodableAt(word, step),
    )

    private fun findWrittenWord(word: WordEntry): Exercise = Exercise.WordListenChoose(id(), word.id, wordChoices(word))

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
    private fun buildWord(word: WordEntry): Exercise {
        val needed = word.syllables.map { it.lowercase() }
        if (needed.size == 1) return findWrittenWord(word)
        val traps = if (wordLesson.isGentle || skills.isEasy(Skill.WRITE_WORD)) 0 else (4 - needed.size).coerceAtLeast(1)
        val distractors = StepContent.syllableDistractorsForStep(step).filter { it !in needed }.shuffled(rng).take(traps)
        return Exercise.WordBuildSyllables(id(), word.id, (needed + distractors).shuffled(rng))
    }

    /** Une image qui commence par une voyelle, la première chose que l'on entend. */
    private fun firstVowel(): Exercise {
        used += Skill.FIRST_SOUND
        return firstStepPicture(vowels.next())
    }

    /** Une voyelle en moyenne section ; ensuite, une image qui commence comme une autre, ou l'intrus. */
    private fun firstSound(): Exercise = when {
        level == SchoolLevel.MOYENNE -> firstVowel()
        rng.nextBoolean() -> oddOneOut(preferredGid = null)
        else -> ordered.shuffled(rng).firstNotNullOfOrNull { gid -> (matchLetterToPicture(gid) as? Exercise.LetterPictureMatch)?.takeIf { it.isInitial } } ?: firstVowel()
    }

    /**
     * 2 mots semblables + 1 intrus : trois images, c'est ce qu'un enfant de 4–5 ans garde en mémoire.
     * Celui qui bute cherche d'abord, entre deux images, celle qui commence par une voyelle.
     */
    private fun oddOneOut(preferredGid: String?): Exercise {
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
        val shared = spellings.firstOrNull { it.step <= step } ?: spellings.first()
        return Exercise.WordOddOneOut(id(), shared.id, odd, (same + odd).shuffled(rng))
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

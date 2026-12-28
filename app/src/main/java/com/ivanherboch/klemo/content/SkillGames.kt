package com.ivanherboch.klemo.content

/** Le jeu et la petite leçon de chaque savoir-faire. */
internal class SkillGames(private val setup: GameSetup, private val soFar: SoFar, reads: Reading, private val lessons: LessonGames, private val choice: SkillChoice) {
    private val skills = setup.skills
    private val rng = setup.rng

    private val speech = SpeechGames(setup)
    private val sounds = SoundGames(setup)
    private val letters = lessons.letters
    private val numbers = NumberGames(setup)
    private val world = WorldGames(setup)
    private val looks = Looks(setup)
    private val schoolNumbers = SchoolNumbers(setup, numbers)
    private val reading = ReadingGames(setup, reads)
    private val quizzes = QuizGames(setup)
    private val time = TimeGames(setup, quizzes)
    private val hands = HandGames(setup, reading)
    val handSkills = HandGames.skillsOf(setup.level)

    /** Dans la boîte à jouets, et une fois au moins par séance du jour, rien ne se joue sur des cartes. */
    var onlyHands = false

    private val lines = setup.deck(Skill.TRACE_LINES, Line.entries)

    private fun id() = soFar.id()

    /** Un jeu de [skill], avec une question que ni la séance ni les précédentes n'ont encore posée tant qu'il en reste. */
    fun of(skill: Skill): Exercise = unasked(skill) ?: make(skill)

    /**
     * Le même, ou rien si la séance a déjà posé toutes les questions de [skill]. Ensuite viennent celle des séances précédentes qui remonte le plus loin,
     * puis les mêmes mots sur une autre image.
     */
    fun unasked(skill: Skill): Exercise? {
        var oldest: Exercise? = null
        var reworded: Exercise? = null
        repeat(TRIES) {
            val game = make(skill)
            when {
                soFar.hasSaid(game) -> if (reworded == null && !soFar.hasAsked(game)) reworded = game
                else -> {
                    val rank = soFar.rankOf(game) ?: return soFar.remember(game)
                    if (oldest.let { it == null || rank < soFar.rankOf(it)!! }) oldest = game
                }
            }
        }
        return (oldest ?: reworded)?.let(soFar::remember)
    }

    /** Aucun savoir-faire ne peut rester sans jeu : le compilateur le vérifie ici, et `Looks` fait de même pour les leçons. */
    private fun make(skill: Skill): Exercise {
        val first = soFar.used.add(skill)
        // On prend et on pose d'abord. Les cartes à choisir viennent ensuite : quand le jeu revient dans la séance, et un autre jour, de temps en temps en petite section, une fois sur deux après.
        if (skill in handSkills && (onlyHands || first && skill != Skill.DECOMPOSE && (!skills.isKnown(skill) || rng.nextInt(4) >= if (setup.youngest) 1 else 2))) return hands.of(skill, id())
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
            Skill.BEAT_SYLLABLES -> Exercise.SyllableDrum(id(), lessons.oralWord((2..OralWords.maxCount).random(rng)), Skill.BEAT_SYLLABLES)
            Skill.HEAR_NOISE -> sounds.noise(id())
            Skill.NUANCE -> sounds.nuance(id())
            Skill.COUNT_SYLLABLES -> if (rng.nextInt(4) == 0) sounds.longestWord(id()) else lessons.countSyllables(lessons.oralWord(lessons.anyCount()))
            Skill.JOIN_SYLLABLES -> lessons.robotWord()
            Skill.FIRST_SYLLABLE -> sounds.firstSyllable(id())
            Skill.CHANGE_SYLLABLES -> sounds.changeSyllable(id())
            Skill.RHYME -> sounds.rhyme(id())
            Skill.FIRST_SOUND -> lessons.firstSound()
            Skill.HEAR_SOUND -> sounds.hearSound(id(), lessons.ordered)
            Skill.LOCATE_SOUND -> sounds.locateSound(id())
            Skill.FIRST_NAME -> letters.firstName(id())
            Skill.LETTER -> if (!setup.young && rng.nextBoolean()) letters.byName(id()) else lessons.listenToLetter(lessons.fewLetters.next())
            Skill.LETTER_TWINS -> letters.twins(id(), lessons.ordered)
            Skill.TRACE_LINES -> Exercise.LineTrace(id(), lines.next())
            Skill.TRACE_LETTER -> lessons.traceLetter(lessons.tracedLetters.next())
            Skill.WRITE_LETTER -> lessons.writeLetter(lessons.writtenLetters.next())
            Skill.SYLLABLE -> lessons.listenToSyllable(lessons.syllablesInTurn.next())
            Skill.WRITE_SYLLABLE -> lessons.buildSyllable(lessons.syllablesInTurn.next())
            Skill.WORD -> lessons.wordsInTurn.next().let { if (rng.nextBoolean()) lessons.matchWordToPicture(it) else lessons.findWrittenWord(it) }
            Skill.WRITE_WORD -> lessons.buildWord(lessons.longWord())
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
            Skill.LENGTH -> numbers.lengths(id())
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
    fun lesson(skill: Skill): Exercise? = when (skill) {
        Skill.SYLLABLE, Skill.WRITE_SYLLABLE -> Exercise.SyllableSlideBlend(id(), lessons.syllable)
        else -> looks.of(skill, id())
    }

    /** Le jeu, précédé de sa leçon pour un savoir-faire nouveau ou à reprendre ([SkillChoice.isExplained]). */
    fun withLesson(skill: Skill): List<Exercise> {
        if (setup.youngest && skill == Skill.STORY && (!choice.isMet(skill) || rng.nextInt(3) > 0)) return album()
        return listOfNotNull(if (choice.isExplained(skill)) lesson(skill) else null) + played(skill)
    }

    /** Un jeu de [skill]. En petite section, tant que « décomposer » n'est pas facile, l'enfant cache d'abord lui-même des billes sous un gobelet, puis la question porte sur elles. */
    fun played(skill: Skill): List<Exercise> {
        if (skill != Skill.DECOMPOSE || !setup.youngest || onlyHands || skills.difficulty(skill) == Difficulty.HARD) return listOf(of(skill))
        repeat(TRIES) {
            val hiding = hands.cup(id())
            val question = numbers.decompose(id(), hiding.board as Board.Cup)
            if (!soFar.hasSaid(question)) {
                soFar.used += skill
                return listOf(hiding, question).onEach(soFar::remember)
            }
        }
        return listOf(of(skill))
    }

    /** En petite section, un album de Léo apprend à écouter une histoire mieux qu'une leçon : la question vient après la dernière page. */
    fun album(): List<Exercise> {
        soFar.used += Skill.STORY
        return speech.album(soFar::id).onEach(soFar::remember)
    }

    private companion object {
        /** De quoi trouver une question nouvelle quand il en reste une ; au-delà, il n'y en a plus. */
        const val TRIES = 12
    }
}

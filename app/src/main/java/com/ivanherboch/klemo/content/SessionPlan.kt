package com.ivanherboch.klemo.content

private val NUMBERS = arrayOf(Domain.NUMBERS, Domain.SHAPES)
private val WRITTEN = arrayOf(Domain.SOUNDS, Domain.READING)
private val WRITTEN_NUMBERS = setOf(Skill.DRAW_SHAPE, Skill.WRITE_NUMBER)
private val WORLD = arrayOf(Domain.SPEECH, Domain.SPACE_TIME, Domain.WORLD)

/** Programme des parents : au moins deux jeux par savoir-faire, sinon une seule réussite ne dirait rien. */
private const val GAMES_PER_SKILL = 2

/** Une comptine se redit une fois, pas huit. */
private val RECITED = setOf(Skill.COUNTING, Skill.WEEK, Skill.MONTHS)

/** Les séances, une par activité, et celle du jour pour chaque classe. */
internal class SessionPlan(private val setup: GameSetup, private val soFar: SoFar, private val step: Int, private val lessons: LessonGames) {
    private val level = setup.level
    private val skills = setup.skills
    private val rng = setup.rng
    private val used get() = soFar.used
    private val choice = SkillChoice(setup, soFar)
    private val games = SkillGames(setup, soFar, step, lessons, choice)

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

    private fun id() = soFar.id()

    private fun game(skill: Skill) = games.of(skill)

    private fun pool(vararg domains: Domain) = choice.pool(*domains)

    private fun turn(vararg domains: Domain): List<Exercise> = games.withLesson(choice.next(pool(*domains)))

    /** Un moment de découverte. */
    private fun discovery(pool: List<Skill>): List<Exercise> = games.withLesson(choice.discovery(pool))

    /** La reprise du jour, quel que soit son domaine ; sinon le monde et, pour un enfant qui réussit très bien, une seconde découverte. */
    private fun around(): List<Exercise> {
        val review = choice.pending(level.skills)
        return when {
            review != null -> games.withLesson(review)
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
            val times = count / today.size + if (index < count % today.size) 1 else 0
            when {
                setup.youngest && skill == Skill.STORY -> games.album() + List(times - 1) { game(skill) }
                else -> listOfNotNull(games.lesson(skill)) + List(if (skill in RECITED) minOf(times, GAMES_PER_SKILL) else times) { game(skill) }
            }
        }
    }

    // ---- Séances ----

    /** Reconnaître une lettre, l'entendre, la tracer, puis l'écrire sans tracé à suivre ; et, à tour de rôle, le prénom et la même lettre dans une autre écriture. */
    private fun letters(count: Int): List<Exercise> {
        if (setup.youngest) return firstLetters(count)
        val moyenne = level == SchoolLevel.MOYENNE
        var heard = 0
        val hear = { if (moyenne) lessons.firstVowel() else lessons.matchLetterToPicture(lessons.ordered[heard++ % lessons.ordered.size]) }
        // La lettre à revoir passe la première ; les vingt-six viennent après elle.
        val find = { if (used.add(Skill.LETTER)) lessons.listenToLetter(lessons.fewLetters.next()) else game(Skill.LETTER) }
        val trace = { game(Skill.TRACE_LETTER) }
        val write = { game(Skill.WRITE_LETTER) }
        val turns = Turns(if (moyenne) listOf(find, trace, write, hear) else listOf(find, hear, trace, write))
        val start = List(3) { turns.next()() }
        return start + discovery(listOf(Skill.FIRST_NAME, Skill.LETTER_TWINS)) + List(count - 4) { turns.next()() }
    }

    /** Petite section : son prénom ou une de ses lettres, le geste, et l'on recommence. */
    private fun firstLetters(count: Int): List<Exercise> {
        val start = discovery(listOf(Skill.FIRST_NAME, Skill.LETTER))
        val turns = Turns(listOf(Skill.TRACE_LINES, Skill.LETTER, Skill.FIRST_NAME).filter { choice.isMet(it) || it in used })
        return start + List(count - 1) { game(turns.next()) }
    }

    /** Jeux d'oreille : on frappe un mot, on compte ses syllabes, puis on joue avec les sons. */
    private fun ears(count: Int): List<Exercise> {
        if (setup.youngest) return firstEars(count)
        return tapAndCount(lessons.oralWord(2)) + discovery(pool(Domain.SOUNDS)) + List(count - 3) { turn(Domain.SOUNDS) }.flatten()
    }

    /** Petite section : frapper un mot, puis reconnaître un bruit ou distinguer deux mots proches, et l'on recommence. */
    private fun firstEars(count: Int): List<Exercise> {
        val start = listOf(game(Skill.BEAT_SYLLABLES)) + discovery(listOf(Skill.HEAR_NOISE, Skill.CLOSE_WORDS))
        val turns = Turns(listOf(Skill.BEAT_SYLLABLES, Skill.HEAR_NOISE, Skill.CLOSE_WORDS).filter { choice.isMet(it) || it in used })
        return start + List(count - 2) { game(turns.next()) }
    }

    /** La boîte à jouets : deux jeux déjà connus, une découverte, puis ceux qui n'ont pas encore servi. */
    private fun toys(count: Int): List<Exercise> {
        games.onlyHands = true
        val start = List(2) { games.withLesson(choice.next(games.handSkills)) }.flatten() + discovery(games.handSkills)
        val left = games.handSkills.filter { choice.isMet(it) && it !in used }.shuffled(rng).sortedByDescending(skills::urgency)
        val turns = Turns(left + games.handSkills.filter { it in used }.shuffled(rng))
        return start + List(count - 3) { games.withLesson(turns.next()) }.flatten()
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
        val letter = lessons.writtenLetters.next()
        used += setOf(Skill.TRACE_LETTER, Skill.WRITE_LETTER)
        val turns = Turns(listOf(Skill.DRAW_SHAPE, Skill.WRITE_NUMBER, Skill.WRITE_LETTER))
        return listOf(lessons.traceLetter(letter), lessons.writeLetter(letter)) + List(count - 2) { game(turns.next()) }
    }

    /**
     * Un jeu de nombres ou de formes : à écrire ou à dessiner si la séance n'a pas encore fait écrire ([writes]), à toucher sinon.
     * Les séances les plus courtes, sans lettre à écrire, alternent.
     */
    private fun numberGame(count: Int, writes: Boolean): List<Exercise> {
        val (written, touched) = pool(*NUMBERS).partition { it in WRITTEN_NUMBERS }
        val due = count > 6 || written.maxOf(skills::lastPlayedAt) < touched.maxOf(skills::lastPlayedAt)
        return games.withLesson(choice.next(if (due && !writes) written.filter(choice::isMet) else touched))
    }

    private fun tapAndCount(wordId: String): List<Exercise> {
        used += Skill.COUNT_SYLLABLES
        return listOf(Exercise.SyllableDrum(id(), wordId), lessons.countSyllables(wordId))
    }

    /** Séance de petite section, la plus courte : parler, écouter, les nombres, une découverte et le monde ; puis son prénom ou un tracé, et une forme. */
    private fun guidedPetite(count: Int): List<Exercise> {
        val talk = turn(Domain.SPEECH)
        val ear = turn(Domain.SOUNDS)
        val number = turn(*NUMBERS)
        // Si rien ne s'est encore pris ni posé, c'est le moment : toucher Léo, mettre la balle sous la table, ranger des couleurs.
        games.onlyHands = (talk + ear + number).none { it is Exercise.Arrange || it is Exercise.TouchLeo }
        val fits = { skill: Skill -> !games.onlyHands || skill in games.handSkills }
        val around = games.withLesson(choice.pending(level.skills.filter(fits)) ?: choice.next(pool(Domain.SPACE_TIME, Domain.WORLD).filter(fits)))
        games.onlyHands = false
        val more = listOf(Domain.READING, Domain.SHAPES).take((count - 5).coerceAtLeast(0)).flatMap { turn(it) }
        return talk + ear + number + discovery(level.skills) + around + more
    }

    /** Séance de moyenne section : une lettre de son prénom, l'oreille, les nombres, une découverte et le monde. Rien à lire. */
    private fun guidedMoyenne(count: Int): List<Exercise> {
        val letter = lessons.fewLetters.next()
        used += setOf(Skill.LETTER, Skill.TRACE_LETTER, Skill.WRITE_LETTER)
        val ear = tapAndCount(lessons.oralWord(2))
        val trace = if (count > 6) listOf(lessons.traceOrWrite(letter)) else emptyList()
        val number = numberGame(count, writes = trace.any { it is Exercise.WriteSign })
        val around = around()
        val more = listOf(
            { turn(Domain.SHAPES) },
            { listOf(lessons.firstVowel()) },
            { turn(*WORLD) },
        ).take((count - 7).coerceAtLeast(0)).flatMap { it() }
        return listOf(lessons.listenToLetter(letter)) + trace + ear + number + discovery(level.skills) + around + more
    }

    /** Séance de grande section : une lettre, puis son son un jour et son écriture le lendemain, l'oreille, les nombres, une découverte, le monde, puis une syllabe fabriquée en faisant glisser la consonne. */
    private fun guidedGrande(count: Int): List<Exercise> {
        val letter = lessons.ordered[0]
        val syllable = lessons.syllableLesson.syllables[0]
        used += Skill.LETTER
        val ear = tapAndCount(lessons.oralWord(lessons.anyCount()))
        val heardLast = skills.lastPlayedAt(Skill.FIRST_SOUND) > maxOf(skills.lastPlayedAt(Skill.TRACE_LETTER), skills.lastPlayedAt(Skill.WRITE_LETTER))
        val letterAgain = when {
            count <= 6 -> emptyList()
            heardLast -> listOf(lessons.traceOrWrite(letter)).also { used += setOf(Skill.TRACE_LETTER, Skill.WRITE_LETTER) }
            else -> listOf(lessons.matchLetterToPicture(letter)).also { used += Skill.FIRST_SOUND }
        }
        val number = numberGame(count, writes = letterAgain.any { it is Exercise.WriteSign })
        val around = around()
        if (count > 8) used += Skill.SYLLABLE
        val found = discovery(level.skills)
        val more = listOf(
            { if (found.any { it is Exercise.SyllableSlideBlend }) turn(Domain.SHAPES) else listOf(Exercise.SyllableSlideBlend(id(), syllable)) },
            { listOf(lessons.listenToSyllable(syllable)) },
            { turn(Domain.SHAPES) },
        ).take((count - 7).coerceAtLeast(0)).flatMap { it() }
        // Un jour la lettre de l'étape, un jour l'une des vingt-six, si la première revient dans la séance : leur nom à toutes se sait avant le CP.
        val named = if (letterAgain.isNotEmpty() && rng.nextBoolean()) lessons.letters.byName(id()) else lessons.listenToLetter(letter)
        return listOf(named) + letterAgain + ear + number + found + around + more
    }

    /** Premier tour : on fabrique chaque syllabe en la glissant, puis on la reconnaît. Ensuite, on la reconnaît et on l'écrit. */
    private fun syllables(count: Int): List<Exercise> {
        val learned = lessons.syllableLesson.syllables
        if (!lessons.syllableLesson.isGentle) {
            // Avec deux syllabes, on inverse les jeux à chaque passage pour que chacune ait les deux.
            return List(count) { i ->
                val turn = if (learned.size % 2 == 0) i + i / learned.size else i
                val syllable = learned[i % learned.size]
                if (turn % 2 == 0) lessons.listenToSyllable(syllable) else lessons.buildSyllable(syllable)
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
        return games.take(count).map { (syllable, slide) -> if (slide) Exercise.SyllableSlideBlend(id(), syllable) else lessons.listenToSyllable(syllable) }
    }

    /**
     * Premier tour : retrouver l'image de chaque mot lu avec Léo, retrouver le mot écrit, puis remettre deux syllabes dans l'ordre.
     * Ensuite : lire seul les mots déchiffrables, avec plus de choix, et chercher un intrus.
     */
    private fun words(count: Int): List<Exercise> {
        val learned = lessons.wordLesson.words
        fun word(position: Int) = learned[position % learned.size]
        if (!lessons.wordLesson.isGentle) {
            return List(count) { i ->
                when (i) {
                    0, 3 -> lessons.matchWordToPicture(word(i / 3))
                    1, 5 -> lessons.findWrittenWord(word(i / 2 + 1))
                    2, 6 -> lessons.buildWord(if (i == 2) word(2) else word(0))
                    else -> lessons.oddOneOut(preferredGid = null)
                }
            }
        }
        val games = List(count - 1) { i ->
            if (i / learned.size % 2 == 0) lessons.matchWordToPicture(word(i)) else lessons.findWrittenWord(word(i))
        }
        return games + lessons.buildWord(learned.firstOrNull(lessons::isBuildable) ?: word(0))
    }

    /** Séance complète : lettre, son, tracé, puis syllabes et mots tirés des leçons, avec un jeu de nombres et un jeu du monde pour souffler. */
    private fun guided(count: Int): List<Exercise> {
        val g0 = lessons.ordered[0]
        val (s0, s1) = lessons.syllableLesson.syllables
        // À l'étape 3, l'enfant lit toujours le nom de son jeu.
        val star = if (step == 3) WordCatalog.byId[WordCatalog.KLEMO_ID] else null
        val w0 = star ?: lessons.wordLesson.words[0]
        val w1 = lessons.wordLesson.words.first { it.id != w0.id }
        used += setOf(Skill.LETTER, Skill.FIRST_SOUND, Skill.TRACE_LETTER, Skill.WRITE_LETTER, Skill.SYLLABLE, Skill.WORD)
        // Une seule nouveauté par séance : un jour les sons et les lettres, un jour les nombres, un jour le monde ; d'abord là où il reste un jeu jamais joué.
        val days = listOf(WRITTEN, NUMBERS, WORLD)
        val fresh = days.filter { !pool(*it).all(choice::isMet) }.ifEmpty { days.filter { pool(*it).any(choice::isUnplayed) } }
        val due = days.filter { pool(*it).any(skills::awaitsReview) }
        // La nouveauté laisse sa place à ce qui doit revenir : il reste d'autres domaines à découvrir.
        val news = (if (skills.isOverloaded) due else fresh.filter { it !in due }).ifEmpty { fresh }.ifEmpty { days }.random(rng)
        fun part(domains: Array<Domain>, usual: () -> List<Exercise>): List<Exercise> {
            val review = choice.pending(pool(*domains))
            return when {
                domains === news && (review == null || rng.nextBoolean()) -> discovery(pool(*domains))
                review != null -> games.withLesson(review)
                else -> usual()
            }
        }
        return listOf(
            { listOf(lessons.listenToLetter(g0)) },
            { part(WRITTEN) { listOf(lessons.matchLetterToPicture(g0)) } },
            { listOf(lessons.traceOrWrite(g0)) },
            { listOf(Exercise.SyllableSlideBlend(id(), s0)) },
            { listOf(lessons.listenToSyllable(s0)) },
            { part(NUMBERS) { turn(*NUMBERS) } },
            { listOf(lessons.matchWordToPicture(w0)) },
            { part(WORLD) { turn(*WORLD) } },
            { listOf(lessons.findWrittenWord(w0)) },
            { listOf(if (lessons.wordLesson.isGentle) Exercise.SyllableSlideBlend(id(), s1) else lessons.oddOneOut(preferredGid = g0)) },
            { listOf(if (lessons.syllableLesson.isGentle) lessons.listenToSyllable(s1) else lessons.buildSyllable(s1)) },
            { listOf(lessons.matchWordToPicture(w1)) },
        ).take(count).flatMap { it() }
    }
}

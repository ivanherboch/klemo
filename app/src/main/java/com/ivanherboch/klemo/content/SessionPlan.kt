package com.ivanherboch.klemo.content

private val NUMBERS = arrayOf(Domain.NUMBERS, Domain.SHAPES)
private val WRITTEN_NUMBERS = setOf(Skill.DRAW_SHAPE, Skill.WRITE_NUMBER)
private val WORLD = arrayOf(Domain.SPEECH, Domain.SPACE_TIME, Domain.WORLD)

/** Programme des parents : au moins deux jeux par savoir-faire, sinon une seule réussite ne dirait rien ; et six au plus, même s'il est seul : au-delà, on se lasse sans rien apprendre. */
private const val GAMES_PER_SKILL = 2
private const val MOST_GAMES_PER_SKILL = 6

/** Et peu de savoir-faire à la fois, si longue que soit la séance : les suivants viennent quand ceux-ci tiennent. */
private const val SKILLS_AT_ONCE = 4

/** Au CP, une syllabe et un mot se lisent à chaque séance ; au-delà, dans la même journée, il les refait sans rien y gagner. */
private const val READINGS_A_DAY = 2

/** Les séances, une par activité, et celle du jour pour chaque classe. */
internal class SessionPlan(private val setup: GameSetup, private val soFar: SoFar, reads: Reading, private val lessons: LessonGames) {
    private val level = setup.level
    private val skills = setup.skills
    private val rng = setup.rng
    private val used get() = soFar.used
    private val choice = SkillChoice(setup, soFar)
    private val games = SkillGames(setup, soFar, reads, lessons, choice)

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

    /** Un moment de découverte dans [pool], puis [rest] jeux : le dernier revient à la nouveauté, pour voir ce qu'il en reste. */
    private fun discoverThen(pool: List<Skill>, rest: Int, turn: () -> List<Exercise>): List<Exercise> {
        val fresh = choice.novelty(pool)
        val found = games.withLesson(fresh ?: choice.next(pool))
        val others = List(if (fresh.isWorthReplaying) rest - 1 else rest) { turn() }.flatten()
        return found + others + replay(fresh)
    }

    private val Skill?.isWorthReplaying: Boolean get() = this != null && this !in RECITED

    private fun replay(fresh: Skill?): List<Exercise> = if (fresh != null && fresh.isWorthReplaying) listOf(game(fresh)) else emptyList()

    /** Un tour d'un ou plusieurs domaines. */
    private class Turn(val domains: List<Domain>, val play: () -> List<Exercise>)

    /**
     * [turn], tant que son domaine attend quelque chose ; sinon, il a eu sa part aujourd'hui, et sa place va à ce que l'enfant n'a pas fait depuis le plus longtemps.
     * Sans cela, un domaine de deux jeux revient à chaque séance.
     */
    private fun play(turn: Turn): List<Exercise> =
        if (turn.domains.isEmpty() || choice.isDue(pool(*turn.domains.toTypedArray()))) turn.play() else games.withLesson(choice.next(level.skills))

    private fun turnOf(vararg domains: Domain) = Turn(domains.toList()) { turn(*domains) }

    /**
     * Comme un cours particulier : [start], que l'enfant connaît ; ce qu'il a le plus besoin de reprendre, quel que soit le domaine ; la nouveauté du jour, s'il y a de la place ;
     * un tour de chacun des [turns] ; [end], d'après ce qu'est la nouveauté ; et la nouveauté encore une fois. [count] : les jeux, sans leurs petites leçons.
     */
    private fun course(count: Int, start: List<Exercise>, turns: List<Turn>, end: (news: List<Exercise>) -> List<Exercise> = { emptyList() }): List<Exercise> {
        start.forEach(soFar::remember)
        // En petite section, ce que Léo a dû montrer revient dès la séance suivante, à la place du tour de son domaine s'il en a un.
        val shown = skills.toResume.firstOrNull { it in level.skills }.takeIf { setup.youngest }
        val resumed = shown?.let(games::withLesson).orEmpty()
        val fresh = choice.novelty(level.skills)
        val news = fresh?.let(games::withLesson).orEmpty()
        val open = turns - setOfNotNull(turns.firstOrNull { shown?.domain in it.domains })
        // La nouveauté revient à la place du tour de son domaine, si rien n'y attend.
        val (given, kept) = open.partition { fresh.isWorthReplaying && fresh?.domain in it.domains && !choice.isDue(choice.pool(*it.domains.toTypedArray()), upTo = Need.UNSEEN) }
        val around = kept.map(::play)
        val last = end(news)
        val left = count - given.size - listOf(start, resumed, news, around.flatten(), last).sumOf(::games)
        val missing = missing(resumed + news + around.flatten())
        val again = fresh.isWorthReplaying && (given.isNotEmpty() || left > 1 || left == 1 && missing.isEmpty() && !choice.isPressing(level.skills))
        if (again && fresh != null) soFar.keepForLater(fresh)
        val recalls = List((if (again && given.isEmpty()) left - 1 else left).coerceAtLeast(0)) { i ->
            when {
                i == 0 && missing.isNotEmpty() -> fill(missing)
                // Rien n'attend : plutôt une seconde nouveauté que de refaire ce qu'il sait. Deux suffisent.
                i == 1 && !choice.isDue(level.skills) -> discovery(level.skills)
                else -> games.withLesson(choice.next(level.skills))
            }
        }
        // On n'ouvre pas la séance sur ce qui bloque.
        val opening = start.ifEmpty { around.first() }
        val middle = if (start.isEmpty()) around.drop(1) else around
        return opening + resumed + recalls.take(1).flatten() + news + middle.flatten() + recalls.drop(1).flatten() + last + if (again) replay(fresh) else emptyList()
    }

    /** Une autre question de chaque savoir-faire de la séance : de quoi reprendre celle que Léo aura dû montrer. */
    fun spares(session: List<Exercise>): Map<Skill, Exercise> = session.mapNotNull { it.skill }.distinct().associateWith(::game).filter { (skill, game) -> game.skill == skill }

    /** Les jeux où l'enfant répond : une leçon, un album ou des billes à cacher ne font que préparer la question qui suit. */
    private fun games(exercises: List<Exercise>): Int = exercises.count { it !is Exercise.Look && it !is Exercise.Album && (it as? Exercise.Arrange)?.board !is Board.Cup }

    /**
     * Ce qui manque encore à une séance pour toucher à tout : en petite section, prendre et poser (toucher Léo, mettre la balle sous la table, ranger des couleurs) ;
     * et le monde, sauf si autre chose presse. Vide si rien ne manque.
     */
    private fun missing(games: List<Exercise>): List<Skill> {
        val world = if (setup.youngest) WORLD.toList() - Domain.SPEECH else WORLD.toList()
        val hands = setup.youngest && games.none { it is Exercise.Arrange || it is Exercise.TouchLeo }
        val away = games.none { it.practises.domain in world } && !choice.isPressing(level.skills)
        val pool = if (hands) this.games.handSkills else level.skills
        return when {
            away -> pool.filter { it.domain in world }
            hands -> pool
            else -> emptyList()
        }
    }

    private fun fill(missing: List<Skill>): List<Exercise> {
        games.onlyHands = setup.youngest && games.handSkills.containsAll(missing)
        return games.withLesson(choice.next(missing)).also { games.onlyHands = false }
    }

    /**
     * Programme choisi par les parents. S'il y a beaucoup de savoir-faire, chaque séance en prend quelques-uns : ceux dont l'enfant a le plus besoin, et les suivants dès qu'ils tiennent.
     * Chacun s'ouvre par sa leçon et un premier jeu, puis revient plus loin, avec d'autres questions. Quand il n'en a plus, ce que l'enfant connaît déjà
     * remplit la séance : mêler le nouveau et le connu vaut mieux que répéter le même jeu. S'il a déjà tout réussi aujourd'hui, ce connu prend plus de la moitié de la séance.
     */
    fun programme(chosen: List<Skill>, count: Int): List<Exercise> {
        val today = chosen.shuffled(rng).sortedWith(skills.byNeed).take((count / GAMES_PER_SKILL).coerceIn(1, SKILLS_AT_ONCE)).sorted()
        val openings = today.flatMap(::opening)
        val more = mutableListOf<Exercise>()
        val most = if (today.all(skills::succeededToday)) count / 2 else count
        // Une leçon prend la moitié de la séance, guère plus.
        for (turn in 2..minOf(MOST_GAMES_PER_SKILL, count / 2 + 1)) for (skill in today) if (today.size + more.size < most) {
            // Au moins deux jeux, même s'il faut redire la comptine ou remplir un second wagon avec d'autres voyageurs.
            val next = if (skill in RECITED) null else games.unasked(skill)
            if (next != null) more += next else if (turn == 2) more += game(skill)
        }
        return openings + spread(more.map(::listOf), revisions(today, count - today.size - more.size)).flatten()
    }

    /**
     * La leçon tant qu'elle ne tient pas, ou s'il faut la reprendre, puis un premier jeu ; en petite section, un album tient lieu de leçon.
     * Elle ne se redit pas à un enfant qui vient de réussir : il fait parfois dix séances le même jour.
     */
    private fun opening(skill: Skill): List<Exercise> {
        if (setup.youngest && skill == Skill.STORY) return games.album()
        val isExplained = when {
            skill.isGesture -> !skills.isKnown(skill)
            // Jusqu'en moyenne section, une réussite peut venir du hasard : il en faut deux.
            skills.succeededToday(skill, times = if (setup.young) 2 else 1) -> false
            else -> !skills.holds(skill) && !skills.wasAcquiredBefore(skill) || skills.awaitsReview(skill)
        }
        return listOfNotNull(if (isExplained) games.lesson(skill) else null) + games.played(skill)
    }

    /** Jusqu'à [count] jeux que l'enfant connaît déjà, un de chaque : ceux des domaines de [today] d'abord, puis les autres, d'après ce dont il a besoin. */
    private fun revisions(today: List<Skill>, count: Int): List<List<Exercise>> {
        val domains = today.map { it.domain }.toSet()
        val known = level.skills.filter { it !in today && it !in RECITED && choice.isMet(it) }.shuffled(rng).sortedWith(compareBy<Skill> { it.domain !in domains }.then(skills.byNeed))
        val found = mutableListOf<List<Exercise>>()
        do {
            val before = found.size
            for (skill in known) if (found.size < count) {
                val lesson = if (choice.isExplained(skill)) games.lesson(skill) else null
                games.unasked(skill)?.let { found += listOfNotNull(lesson, it) }
            }
        } while (found.size in before + 1 until count)
        return found
    }

    /** [first] et [then], mêlés régulièrement, sans changer leur ordre. */
    private fun <T> spread(first: List<T>, then: List<T>): List<T> = buildList {
        var (a, b) = 0 to 0
        while (a < first.size || b < then.size) if (b == then.size || a < first.size && a * then.size <= b * first.size) add(first[a++]) else add(then[b++])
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
        return tapAndCount(lessons.oralWord(2)) + discoverThen(pool(Domain.SOUNDS), count - 3) { turn(Domain.SOUNDS) }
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
        val start = List(2) { games.withLesson(choice.next(games.handSkills)) }.flatten()
        val turns by lazy {
            val left = games.handSkills.filter { choice.isMet(it) && it !in used }.shuffled(rng).sortedWith(skills.byNeed)
            Turns(left + games.handSkills.filter { it in used }.shuffled(rng))
        }
        // Le jeu suivant qui a encore quelque chose de nouveau à demander.
        fun another(): List<Exercise> {
            repeat(games.handSkills.size) {
                val skill = turns.next()
                val lesson = if (choice.isExplained(skill)) games.lesson(skill) else null
                games.unasked(skill)?.let { return listOfNotNull(lesson, it) }
            }
            return games.withLesson(turns.next())
        }
        return start + discoverThen(games.handSkills, count - 3, ::another)
    }

    /** Une séance de nombres commence par une collection à construire, où l'on ne peut pas se tromper ; nombres et formes alternent ensuite. */
    private fun numbers(count: Int): List<Exercise> {
        val first = game(if (level.isNursery) Skill.GIVE else Skill.QUANTITY)
        val turns = Turns(listOf(Domain.SHAPES, Domain.NUMBERS))
        return listOf(first) + turn(turns.next()) + discoverThen(pool(*NUMBERS), count - 3) { turn(turns.next()) }
    }

    private fun world(count: Int): List<Exercise> {
        val turns = Turns(WORLD.toList())
        return List(2) { turn(turns.next()) }.flatten() + discoverThen(pool(*WORLD), count - 3) { turn(turns.next()) }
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
     * Les séances les plus courtes, sans lettre à écrire, alternent ; et une fois par jour suffit.
     */
    private fun numberGame(count: Int, writes: Boolean): List<Exercise> {
        val (written, touched) = pool(*NUMBERS).partition { it in WRITTEN_NUMBERS }
        val due = choice.isDue(written) && (count > 6 || written.maxOf(skills::lastPlayedAt) < touched.maxOf(skills::lastPlayedAt))
        return games.withLesson(choice.next(if (due && !writes) written.filter(choice::isMet) else touched))
    }

    private fun tapAndCount(wordId: String): List<Exercise> {
        used += Skill.COUNT_SYLLABLES
        return listOf(Exercise.SyllableDrum(id(), wordId), lessons.countSyllables(wordId)).onEach(soFar::remember)
    }

    /** L'oreille : ce dont l'enfant a le plus besoin. Pour compter les syllabes, on frappe d'abord le mot. */
    private fun ear(count: () -> Int) = Turn(listOf(Domain.SOUNDS)) {
        val skill = choice.next(pool(Domain.SOUNDS))
        if (skill == Skill.COUNT_SYLLABLES && !choice.isExplained(skill)) tapAndCount(lessons.oralWord(count())) else games.withLesson(skill)
    }

    /** Séance de petite section, la plus courte : parler, écouter, les nombres et les formes. Puis son prénom ou un tracé, et une forme. */
    private fun guidedPetite(count: Int): List<Exercise> = course(
        count,
        start = emptyList(),
        turns = listOf(turnOf(Domain.SPEECH), turnOf(Domain.SOUNDS), turnOf(*NUMBERS)) + listOf(turnOf(Domain.READING)).take((count - 5).coerceAtLeast(0)),
    )

    /** Toutes ses lettres ont déjà eu leur tour aujourd'hui : les lettres et les syllabes reviennent comme le reste, sans ouvrir la séance. */
    private fun withoutLetter(count: Int, syllables: () -> Int): List<Exercise> =
        course(count, start = emptyList(), turns = listOf(ear(syllables), Turn(NUMBERS.toList()) { numberGame(count, writes = false) }, turnOf(Domain.READING)))

    /** Séance de moyenne section : une lettre de son prénom, l'oreille et les nombres. Rien à lire. */
    private fun guidedMoyenne(count: Int): List<Exercise> {
        if (!lessons.isWaiting) return withoutLetter(count) { 2 }
        val letter = lessons.fewLetters.next()
        used += setOf(Skill.LETTER, Skill.TRACE_LETTER, Skill.WRITE_LETTER)
        val trace = if (count > 6) listOf(lessons.traceOrWrite(letter)) else emptyList()
        return course(
            count,
            start = listOf(lessons.listenToLetter(letter)) + trace,
            turns = listOf(ear { 2 }, Turn(NUMBERS.toList()) { numberGame(count, writes = trace.any { it is Exercise.WriteSign }) }),
        )
    }

    /** Séance de grande section : une lettre, puis son son un jour et son écriture le lendemain, l'oreille et les nombres ; et, si elle est assez longue, une syllabe fabriquée en faisant glisser la consonne. */
    private fun guidedGrande(count: Int): List<Exercise> {
        if (!lessons.isWaiting) return withoutLetter(count, lessons::anyCount)
        val letter = lessons.ordered[0]
        val syllable = lessons.syllable
        val needsSound = skills.need(Skill.FIRST_SOUND) != Need.RESTED
        val needsSyllable = skills.need(Skill.SYLLABLE) != Need.RESTED
        used += Skill.LETTER
        val heardLast = skills.lastPlayedAt(Skill.FIRST_SOUND) > maxOf(skills.lastPlayedAt(Skill.TRACE_LETTER), skills.lastPlayedAt(Skill.WRITE_LETTER))
        val letterAgain = when {
            count <= 6 -> emptyList()
            heardLast -> listOf(lessons.traceOrWrite(letter)).also { used += setOf(Skill.TRACE_LETTER, Skill.WRITE_LETTER) }
            // Certaines lettres n'ouvrent aucun mot illustré : leur son se cherche alors dans le mot, et c'est ce jeu-là qui a eu son tour.
            needsSound -> listOf(lessons.matchLetterToPicture(letter)).also { games -> used += games.map { it.practises } + Skill.FIRST_SOUND }
            else -> emptyList()
        }
        if (count > 8) used += Skill.SYLLABLE
        // Un jour la lettre de l'étape, un jour l'une des vingt-six, si la première revient dans la séance : leur nom à toutes se sait avant le CP.
        val named = if (letterAgain.isNotEmpty() && rng.nextBoolean()) lessons.letters.byName(id()) else lessons.listenToLetter(letter)
        return course(
            count,
            start = listOf(named) + letterAgain,
            turns = listOf(ear(lessons::anyCount), Turn(NUMBERS.toList()) { numberGame(count, writes = letterAgain.any { it is Exercise.WriteSign }) }),
            end = { news ->
                listOfNotNull(
                    Exercise.SyllableSlideBlend(id(), syllable).takeIf { count > 7 && needsSyllable && news.none { it is Exercise.SyllableSlideBlend } },
                    if (count > 8 && needsSyllable) lessons.listenToSyllable(syllable) else null,
                )
            },
        )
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

    /**
     * Séance de CP : une lettre à reconnaître et à tracer, une syllabe à fabriquer puis à lire, un jeu de nombres, un mot à lire, un jeu d'oreille, un jeu d'un autre domaine, et le mot à retrouver.
     * Quand la syllabe ou le mot se lit déjà bien, un seul jeu suffit, puis plus aucun après [READINGS_A_DAY] dans la journée : la place revient à ce qu'il faut reprendre.
     * De même quand toutes ses lettres ont eu leur tour aujourd'hui.
     */
    private fun guided(count: Int): List<Exercise> {
        val g0 = lessons.ordered[0]
        val syllable = lessons.syllable
        val word = lessons.word
        used += setOf(Skill.LETTER, Skill.TRACE_LETTER, Skill.WRITE_LETTER, Skill.SYLLABLE, Skill.WORD)
        fun needs(skill: Skill) = skills.need(skill) != Need.RESTED
        fun isRead(skill: Skill) = needs(skill) || skills.timesToday(skill) < READINGS_A_DAY
        return course(
            count,
            start = listOfNotNull(
                // Lire des syllabes repousse le tour de chaque lettre : sans regarder aussi le savoir-faire, le jeu ne reviendrait plus, et « reconnaître une lettre » pourrait n'être jamais acquis.
                if (lessons.isWaiting || needs(Skill.LETTER)) lessons.listenToLetter(g0) else null,
                if (lessons.isWaiting) lessons.traceOrWrite(g0) else null,
                // Glisser pour réunir deux sons sert à qui apprend encore : quand la syllabe se lit bien, on la lit seulement.
                Exercise.SyllableSlideBlend(id(), syllable).takeIf { isRead(Skill.SYLLABLE) && (lessons.syllableLesson.isGentle || needs(Skill.SYLLABLE)) },
                if (isRead(Skill.SYLLABLE)) lessons.listenToSyllable(syllable) else null,
            ),
            turns = listOfNotNull(
                turnOf(*NUMBERS),
                if (isRead(Skill.WORD)) Turn(emptyList()) { listOf(soFar.remember(lessons.matchWordToPicture(word))) } else null,
                turnOf(Domain.SOUNDS),
                turnOf(*WORLD, Domain.READING),
            ),
            end = { if (count > 8 && needs(Skill.WORD)) listOf(lessons.findWrittenWord(word)) else emptyList() },
        )
    }
}

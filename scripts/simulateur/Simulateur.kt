package com.ivanherboch.klemo.simulateur

import com.ivanherboch.klemo.content.*
import java.io.File
import java.io.PrintWriter
import java.util.zip.GZIPOutputStream
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.exp
import kotlin.math.pow
import kotlin.random.Random

private val ZONE: ZoneId = ZoneId.systemDefault()

/** Comme `Prefs.DEFAULT_SESSION_MINUTES`, qui a besoin d'Android. */
private const val SESSION_MINUTES = 7

/** Ce que l'on garde des parties : un tableau des jeux, un des séances, un de l'état de chaque savoir-faire à quelques jours donnés, et ce que demande chaque question. */
private class Tables(folder: File) : AutoCloseable {
    private val games = table(folder, "jeux", "classe caractere tirage jour seance rang minute lecon difficulte cartes question issue secondes sait gagne besoin reprise acquis")
    private val sessions = table(folder, "seances", "classe caractere tirage jour seance prevus joues finie secondes confiant ouvertes conseil su")
    private val states = table(folder, "etats", "classe caractere tirage jour lecon geste jeux difficulte acquis tient solide maitrise conseil")
    private val questions = table(folder, "questions", "question lecon mal_faite enonce")
    private val told = HashSet<String>()

    private fun table(folder: File, name: String, columns: String) = PrintWriter(GZIPOutputStream(File(folder, "$name.tsv.gz").outputStream(), 1 shl 16).bufferedWriter()).apply { println(columns.replace(' ', '\t')) }
    private fun PrintWriter.row(child: Child, vararg cells: Any?) = line(listOf(child.level.id, child.trait.id, child.draw) + cells)
    private fun PrintWriter.line(cells: List<Any?>) = println(cells.joinToString("\t") {
        when (it) {
            null -> ""
            is Boolean -> if (it) "1" else "0"
            is Double -> "%.3f".format(Locale.ROOT, it)
            else -> it.toString().replace(Regex("[\t\n]"), " ")
        }
    })

    fun game(child: Child, vararg cells: Any?) = games.row(child, *cells)
    fun session(child: Child, vararg cells: Any?) = sessions.row(child, *cells)
    fun state(child: Child, vararg cells: Any?) = states.row(child, *cells)

    /** Dit une seule fois par question : un énoncé par jeu prendrait les trois quarts de la place. */
    fun question(key: String, skill: Skill, isBad: Boolean, wording: () -> String) {
        if (told.add(key)) questions.line(listOf(key, skill.id, isBad, wording()))
    }

    override fun close() = listOf(games, sessions, states, questions).forEach(PrintWriter::close)
}

/** Fait jouer [child] par la flèche verte, jour après jour, avec les vraies règles de l'application : choix des leçons, difficulté, erreurs, temps de jeu, acquis. */
private class Life(private val child: Child, private val tables: Tables, private val rules: Rules, private val hardness: Hardness) {
    private val trait = child.trait
    private val level = child.level
    private val rng = child.rng
    private val judged = level.skills.filterNot { it.isGesture }
    private val today = HashMap<Skill, Int>()
    private var sessions = 0
    private var failures = 0
    private var mood = 0.0

    fun live(days: Int) {
        for (day in 0 until days) {
            today.clear()
            // Comme l'application, qui n'en relit pas davantage.
            atTime(day, 0, 0).let { now -> child.journal.removeAll { it.playedAt < now - JOURNAL_DAYS * SpacedReview.DAY_MS } }
            mood = trait.mood * rng.gauss()
            if (day == 0 || rng.nextDouble() < trait.days) for (hour in hours()) moment(day, hour)
            if (day + 1 in SNAPSHOTS || (day + 1) % MONTH == 0 || day + 1 == days) snapshot(day + 1)
        }
    }

    private fun hours() = when (trait.moments) {
        1 -> listOf(17)
        2 -> listOf(10, 17)
        else -> listOf(8, 11, 14, 17, 20).take(trait.moments)
    }

    private fun atTime(day: Int, hour: Int, minute: Int) = START.plusDays(day.toLong()).atTime(hour, minute).atZone(ZONE).toInstant().toEpochMilli()

    /** Il ouvre l'application, et enchaîne les séances jusqu'à ce qu'il s'arrête, ou que Léo aille dormir. */
    private fun moment(day: Int, hour: Int) {
        val began = atTime(day, hour, rng.nextInt(50))
        // Klémo s'était fermé : Léo ne se rappelle qu'une partie de ses questions.
        child.lately = LatelyAsked(child.lately.latest(level.remembered))
        var now = began
        child.time = child.time.at(now, level.advisedPlay, ZONE)
        while (!child.time.isResting) {
            val (end, isFinished) = session(day, now, began)
            now = end
            if (child.time.leftMs(level.advisedPlay) < 60_000) child.time = child.time.resting(now, level.advisedPlay, ZONE)
            if (!isFinished || rng.nextDouble() > trait.goesOn) return
        }
    }

    /** Se prépare comme dans `SessionOpening`. */
    private fun session(day: Int, from: Long, began: Long): Pair<Long, Boolean> {
        val reading = Reading.at(child.step.coerceAtMost(level.maxStep))
        val worked = child.sounds.values.filter { it.successDays > 0 }.map { it.graphemeId }.toSet()
        val journal = child.journal.filter { it.playedAt <= from }
        val book = SkillBook(child.states, from, journal.hesitationsOf(), journal.confusionsOf(), journal.latestOutcomes(), zone = ZONE, played = HashMap(child.played), aloneToday = journal.aloneToday(from))
        fun lesson(kind: SessionMode) = lessonToReview(kind, reading, emptyMap(), journal, worked, rng)
        val composed = StepGenerator.compose(
            child.step, SessionMode.GUIDED, SESSION_MINUTES, child.sounds, from, rng, lesson(SessionMode.SYLLABLES), lesson(SessionMode.WORDS),
            level, child.firstName, book, lately = child.lately, reading = reading,
        )
        child.lately.add(composed.exercises)
        var state = SessionEngine.start(SessionMode.GUIDED, composed.exercises, null, child.states.values.filter { it.isAcquired }.map { it.skill }.toSet(), composed.spares)
        val number = ++sessions
        val taps = rng.nextDouble() < trait.taps
        failures = 0
        var now = from
        var games = 0
        while (!state.finished) {
            val ex = state.current!!
            val played = if (ex.skill == null) watch(state, ex, now) else play(state, ex, now, Sitting(day, number, began, taps, book))
            state = SessionEngine.advance(played.first)
            child.time = child.time.played(played.second * 1000L, now)
            now += played.second * 1000L
            if (ex.skill != null) games++
            if (!state.finished && rng.nextDouble() < trait.quits * (1 + failures)) break
        }
        tables.session(child, day + 1, number, composed.exercises.size, games, state.finished, (now - from) / 1000, book.isConfident, book.openLessons(level).size, adviceFor(level, child.states.values)?.kind, judged.count { child.mastery(it, now) > KNOWN } / judged.size.toDouble())
        return now to state.finished
    }

    private class Sitting(val day: Int, val number: Int, val began: Long, val taps: Boolean, val book: SkillBook)

    /** Une leçon, un geste ou une découverte : rien n'y est jugé, mais une leçon regardée aide. */
    private fun watch(before: ExerciseSessionState, ex: Exercise, now: Long): Pair<ExerciseSessionState, Int> {
        val skill = ex.practises
        if (ex is Exercise.Look) child.lesson(skill).let { it.isMet = true; it.learns(now, 0.35 * pace(skill)) }
        var state = before
        when {
            ex is Exercise.SyllableDrum -> while (!state.isSettled) {
                state = SessionEngine.beat(state).state
                if (state.assembledTiles.size == ex.expectedTiles.size) state = SessionEngine.drumRests(state, false).state
            }
            ex is Exercise.Arrange && ex.board is Board.Cup -> {
                for (piece in 0 until ex.goal) state = SessionEngine.place(state, piece, ex.spotFor(piece, state.placed)!!).state
                state = SessionEngine.handOver(state).state
            }
            else -> state = SessionEngine.completeInteractive(state).state
        }
        if (skill.isGesture) child.states += skill to (child.states[skill] ?: SkillState(skill)).practised(now)
        remember(ex, now, null, null)
        for (id in ex.targetGraphemeIds.distinct()) child.sounds += id to SpacedReview.recordSuccess(child.sounds[id] ?: GraphemeState(id), now)
        return state to ((if (ex is Exercise.Look) 9 else 11) * unevenness()).toInt().coerceIn(2, 120)
    }

    private fun play(before: ExerciseSessionState, ex: Exercise, now: Long, sitting: Sitting): Pair<ExerciseSessionState, Int> {
        val skill = ex.practises
        val key = skill.id + "|" + ex.asks
        val lesson = child.lesson(skill)
        val question = child.question(key)
        val difficulty = sitting.book.difficulty(skill)
        val minute = (now - sitting.began) / 60_000.0
        val (own, isBad) = hardness.ofQuestion(key)
        val isRetry = ex.id.endsWith("_retry")
        val again = today.merge(skill, 1, Int::plus)!! - 1

        val ease = child.ease(skill, now) + question.at(now) + mood - trait.fatigue * minute / 10 - if (lesson.isMet) 0.0 else trait.newness
        lesson.isMet = true
        val hard = hardness.of(level).getValue(skill) + own + 0.7 * (difficulty.ordinal - Difficulty.NORMAL.ordinal) - if (isRetry) 0.5 else 0.0
        val away = if (sitting.taps) 0.9 else (trait.lapse + trait.impulse + trait.upset * failures + trait.boredom * again.coerceAtMost(5)).coerceAtMost(0.85)
        val margin = ease - hard
        val knows = chance(margin)

        val answered = Answering(rng, before, ex, margin, away).run()
        val outcome = answered.outcome
        answered.result?.takeIf { it.recordSuccess || it.needsPractice }?.let { hear(ex, it.needsPractice, now) }

        // Comme dans `Player` : une difficulté changée entre-temps remet la série à zéro, et un jeu adouci ne prouve rien.
        val state = child.states[skill] ?: SkillState(skill)
        if (outcome != null) child.states += skill to state.after(ex, level, outcome, now, isSoftened = sitting.book.isSoftened(skill))

        // Il apprend le plus de ce qui est à sa portée sans être gagné d'avance, et peu quand il tape au hasard.
        val reach = if (rules.isFlat) 0.55 else 4 * knows * (1 - knows)
        // Et de moins en moins s'il y revient le même jour : mieux vaut trois jeux en trois jours que trois d'affilée.
        val gain = pace(skill) * (1 - away) * (0.08 + reach) / (1 + rules.crowding * again) * when (outcome) {
            Outcome.HELPED -> 1.1
            Outcome.SHOWN -> 0.7
            else -> 1.0
        }
        if (outcome == Outcome.ALONE) lesson.recalled(now)
        lesson.learns(now, 0.16 * gain)
        question.learns(now, 0.25 * gain)
        failures = if (outcome == Outcome.ALONE) 0 else failures + 1
        remember(ex, now, outcome, answered.firstWrong)

        val listening = if (level <= SchoolLevel.MOYENNE) 6 else 8
        val seconds = (listening + (3.0 + 2.5 * (1 - knows)) * trait.slowness * (if (sitting.taps) 0.3 else 1.0) * unevenness() + 3 * answered.state.attemptsOnCurrent).toInt().coerceIn(2, 180)
        tables.game(
            child, sitting.day + 1, sitting.number, answered.state.index, minute, skill.id, difficulty, ex.answers?.second?.size ?: 0, Integer.toUnsignedString(key.hashCode(), 36),
            outcome, seconds, knows, 0.16 * gain, sitting.book.need(skill), isRetry, state.isAcquired,
        )
        tables.question(Integer.toUnsignedString(key.hashCode(), 36), skill, isBad) { wording(ex) }
        return answered.state to seconds
    }

    private fun hear(ex: Exercise, needsPractice: Boolean, now: Long) {
        for (id in ex.targetGraphemeIds.distinct()) {
            val state = child.sounds[id] ?: GraphemeState(id)
            child.sounds += id to if (needsPractice) SpacedReview.recordNeedsPractice(state, now) else SpacedReview.recordSuccess(state, now)
        }
        if (child.step < level.maxStep && Progression.stepOf(child.step).audible.all { child.sounds[it]?.let(SpacedReview::isMastered) == true }) child.step++
    }

    private fun remember(ex: Exercise, now: Long, outcome: Outcome?, wrong: String?) {
        val skill = ex.practises
        child.played.merge(skill, 1, Int::plus)
        child.journal += GameTrace(level, skill, now, 10, outcome, ex.item.takeIf { outcome != null }, wrong?.takeIf { outcome != null }?.let(ex::named))
    }

    private fun wording(ex: Exercise) = when (ex) {
        is Exercise.PickCard -> "${ex.question} → ${ex.answer}"
        is Exercise.Arrange -> ex.question
        else -> "${ex::class.simpleName} ${ex.item.orEmpty()}"
    }.take(140)

    private fun pace(skill: Skill) = rules.learning * trait.learning * (trait.learningIn[skill.domain] ?: 1.0)
    private fun unevenness() = exp(0.35 * rng.gauss())

    private fun snapshot(day: Int) {
        val now = atTime(day, 7, 0)
        val advice = adviceFor(level, child.states.values)?.kind
        for (skill in level.skills) {
            val state = child.states[skill]
            tables.state(child, day, skill.id, skill.isGesture, child.played[skill] ?: 0, state?.difficulty, state?.isAcquired == true, state?.holds == true, state?.isSolid() == true, child.mastery(skill, now), advice)
        }
    }

    private companion object {
        val START: LocalDate = LocalDate.of(2026, 9, 1)
        val SNAPSHOTS = setOf(7, 14, 21)
        const val MONTH = 30

        /** Su : quatre fois sur cinq, sans compter l'inattention ni la chance. */
        const val KNOWN = 1.4
    }
}

/** L'enfant répond à [ex] : il sait, ou il touche au hasard. [margin] : son aisance moins la dureté du jeu ; [away] : la part des jeux où il n'y pense pas. */
private class Answering(private val rng: Random, var state: ExerciseSessionState, private val ex: Exercise, private val margin: Double, private val away: Double) {
    private val knows = chance(margin)
    var result: AttemptResult? = null
        private set
    var firstWrong: String? = null
        private set

    val outcome get() = result?.outcome

    fun run() = apply {
        val answers = ex.answers
        when {
            answers != null -> choose(answers.first, answers.second)
            ex is Exercise.Arrange -> arrange(ex)
            else -> build()
        }
    }

    private fun take(next: AttemptResult) {
        result = next
        state = next.state
    }

    /** Après une erreur, il a un peu plus de chances de trouver : Léo l'a aidé, et une carte est partie. */
    private fun findsAt(attempt: Int, help: Double) = rng.nextDouble() >= away && rng.nextDouble() < chance(margin + help * attempt)

    private fun choose(right: String, all: List<String>) {
        val seen = if (ex is Exercise.TouchLeo) 3 else all.size
        var attempt = 0
        while (outcome == null && !state.isSettled) {
            val left = all.filter { it !in state.eliminatedIds && it !in state.triedWrongIds }
            val wrong = left - right
            val isLucky = rng.nextInt(if (attempt == 0) seen else left.size) == 0
            val pick = if (findsAt(attempt++, 1.0) || wrong.isEmpty() || isLucky) right else wrong.random(rng)
            if (pick != right && firstWrong == null) firstWrong = pick
            take(SessionEngine.submitChoice(state, pick))
        }
    }

    private fun arrange(ex: Exercise.Arrange) {
        val isAway = rng.nextDouble() < away
        // Se tromper une fois sur l'ensemble : à chaque pièce, un peu moins de risque.
        val each = knows.pow(1.0 / ex.goal.coerceIn(1, 4))
        repeat(MOST_MOVES) {
            if (state.isSettled) return
            if (ex.board.isHandedOver) return@repeat handOver(ex)
            val left = ex.pieces.indices.filter { it !in state.placed }
            val piece = left.firstOrNull { ex.spotFor(it, state.placed) != null } ?: return
            val isRight = rng.nextDouble() < (if (isAway) 0.4 else each) + 0.2 * state.attemptsOnCurrent
            val misses = if (isRight) emptyList() else left.flatMap { other -> (0 until ex.board.spots).filter { ex.isFree(it, state.placed) && !ex.accepts(other, it, state.placed) }.map { other to it } }
            val (moved, spot) = misses.randomOrNull(rng) ?: (piece to ex.spotFor(piece, state.placed)!!)
            take(SessionEngine.place(state, moved, spot))
        }
    }

    /** « Donne-moi trois pommes » : il en pose quelques-unes, puis dit qu'il a fini. */
    private fun handOver(ex: Exercise.Arrange) {
        val isRight = rng.nextDouble() < (1 - away) * knows + 0.35 * state.attemptsOnCurrent
        val stop = if (isRight) ex.goal else (ex.goal + listOf(-1, 1).random(rng)).coerceIn(1, ex.pieces.size)
        while (state.placed.size > stop) state = SessionEngine.takeBack(state, state.placed.keys.last())
        while (state.placed.size < stop) {
            val piece = ex.pieces.indices.first { it !in state.placed }
            state = SessionEngine.place(state, piece, ex.spotFor(piece, state.placed)!!).state
        }
        take(SessionEngine.handOver(state))
    }

    /** Un mot à écrire, étiquette après étiquette. */
    private fun build() {
        val expected = ex.expectedTiles.orEmpty()
        var attempt = 0
        while (outcome == null && !state.isSettled && attempt < MOST_MOVES) {
            val needed = expected.drop(state.assembledTiles.size)
            val tiles = if (findsAt(attempt++, 0.8)) needed else ex.tilePool.map { it.lowercase() }.filter { it !in state.eliminatedIds }.shuffled(rng).take(needed.size)
            for (tile in tiles) if (!state.isSettled) take(SessionEngine.tapBuildTile(state, tile))
        }
    }

    private companion object {
        const val MOST_MOVES = 60
    }
}

/** Dossier de sortie, nombre de tirages, premier tirage, puis au choix : jours=<30>, enfants=<caractères>, durs=<fichier>, monde=<plat,lent,oubli,masse,marches,ecole>, parfait. */
fun main(args: Array<String>) {
    val folder = File(args[0]).apply { mkdirs() }
    val first = args[2].toInt()
    val options = args.drop(3)
    fun option(name: String) = options.firstOrNull { it.startsWith("$name=") }?.substringAfter('=')
    val rules = Rules(option("monde")?.split(',').orEmpty().toSet())
    val hardness = Hardness(option("durs")?.let { file -> File(file).readLines().filter { '\t' in it }.associate { it.substringBefore('\t') to it.substringAfter('\t').toDouble() } }.orEmpty())
    Tables(folder).use { tables ->
        fun lives(trait: Trait, level: SchoolLevel, draw: Int, days: Int) = Child(trait, level, draw, rules, hardness).also { Life(it, tables, rules, hardness).live(days) }
        if ("parfait" in options) {
            if (first == 0) for (level in SchoolLevel.entries) {
                val child = lives(PERFECT, level, 0, 150)
                val missing = level.skills.filter { !it.isGesture && child.states[it]?.isAcquired != true }
                println("${level.label} : ${if (missing.isEmpty()) "tout est acquis" else missing.joinToString(prefix = "pas acquis : ") { "${it.label} (${child.played[it] ?: 0} jeux)" }}")
            }
        } else for (level in SchoolLevel.entries) for (trait in TRAITS.filter { it.id in (option("enfants")?.split(',') ?: listOf(it.id)) }) for (draw in first until first + args[1].toInt()) lives(trait, level, draw, option("jours")?.toInt() ?: 30)
    }
}

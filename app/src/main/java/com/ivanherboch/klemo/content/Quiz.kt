package com.ivanherboch.klemo.content

/**
 * Une question, sa bonne carte, et des cartes dont aucune ne conviendrait aussi. [stage] : ce qu'il faut regarder avant de répondre.
 * [from] : la première classe où elle se pose. [names] : ce que Léo dit de la bonne carte, puis de chaque autre, quand l'image seule ne suffit pas.
 * [noise] : ce qu'il faut écouter avant de répondre.
 */
internal class Quiz(
    val skill: Skill,
    val question: String,
    val right: Face,
    val answer: String,
    val wrong: List<Face>,
    val stage: Face? = null,
    val from: SchoolLevel = skill.from,
    val names: List<String> = emptyList(),
    val noise: Noise? = null,
) {
    fun nameOf(face: Face): String = names[(listOf(right) + wrong).indexOf(face)]
}

/** Toutes les questions à images, dans l'ordre des domaines. Celles qui se fabriquent (nombres, heures, jours) sont dans leurs jeux. */
internal val QUIZZES: List<Quiz> by lazy { LANGUAGE_QUIZZES + SPACE_TIME_QUIZZES + WORLD_QUIZZES + SOLID_QUIZZES + FACTS }

private val QUIZZES_OF: Map<SchoolLevel, Map<Skill, List<Quiz>>> by lazy { SchoolLevel.entries.associateWith { level -> QUIZZES.filter { it.from <= level }.groupBy { it.skill } } }

/** Pose les questions de [QUIZZES] de la classe de l'enfant, chacune à son tour. */
internal class QuizGames(private val setup: GameSetup) {
    private val left = QUIZZES_OF.getValue(setup.level).mapValues { (skill, quizzes) -> setup.deck(skill, quizzes) }

    fun has(skill: Skill): Boolean = skill in left

    fun ask(id: String, skill: Skill): Exercise = ask(id, left.getValue(skill).next())

    fun ask(id: String, quiz: Quiz): Exercise {
        val name: ((Face) -> String)? = if (quiz.names.isEmpty()) null else quiz::nameOf
        return setup.pick(id, quiz.skill, quiz.question, quiz.answer, quiz.right, quiz.wrong.shuffled(setup.rng), quiz.stage ?: quiz.noise?.instrument?.let { Face.Instrument(it) }, name = name) { it }.copy(noise = quiz.noise)
    }
}

internal fun seen(wordId: String): Face = Face.Photo(wordId)

internal fun seen(vararg wordIds: String): List<Face> = wordIds.map { Face.Photo(it) }

internal fun drawn(sketch: Sketch): Face = Face.Drawing(sketch)

internal fun drawn(vararg sketches: Sketch): List<Face> = sketches.map { Face.Drawing(it) }

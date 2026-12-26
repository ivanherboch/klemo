package com.ivanherboch.klemo.content

/** Se repérer dans la journée, dans la semaine et dans l'année, puis lire l'heure juste au CP. */
internal class TimeGames(private val setup: GameSetup, private val quizzes: QuizGames) {
    private val rng = setup.rng
    private val events = setup.deck(Skill.CALENDAR, EVENTS)

    fun dayMoments(id: String): Exercise {
        if (rng.nextInt(3) == 0) return quizzes.ask(id, Skill.DAY_MOMENTS)
        val right = setup.draw(Skill.DAY_MOMENTS, DAY, Moment::label)
        return setup.pick(id, Skill.DAY_MOMENTS, right.asked, right.explained, right, (DAY - right).shuffled(rng)) { Face.Scene(it) }
    }

    /** Hier et demain ; à partir de la grande section, les fêtes et leur mois ; au CP, avant-hier et après-demain. Léo lit toujours les pages : on ne demande pas de les lire. */
    fun calendar(id: String): Exercise {
        if (!setup.young && rng.nextInt(3) == 0) return month(id)
        val today = rng.nextInt(DAYS.size)
        val far = setup.level == SchoolLevel.CP && rng.nextBoolean()
        val later = rng.nextBoolean()
        val shift = (if (far) 2 else 1) * if (later) 1 else -1
        fun day(away: Int) = (today + away).mod(DAYS.size)
        val right = day(shift)
        val word = if (later) (if (far) "après-demain" else "demain") else if (far) "avant-hier" else "hier"
        val question = "Aujourd'hui, c'est ${DAYS[today]}. Quel jour ${if (later) "est-ce que ce sera" else "est-ce que c'était"} $word ?"
        val answer = "Aujourd'hui, c'est ${DAYS[today]}. ${word.capitalized()}, ${if (later) "ce sera" else "c'était"} ${DAYS[right]}."
        return setup.pick(id, Skill.CALENDAR, question, answer, right, listOf(day(-shift), day(shift * 2 + shift)), dayPage(today), name = DAYS::get) { dayPage(it) }
    }

    private fun month(id: String): Exercise {
        val (event, right) = events.next()
        val wrong = MONTHS.indices.filter { kotlin.math.abs(it - right) in 2..10 }.shuffled(rng)
        return setup.pick(id, Skill.CALENDAR, "En quel mois $event ?", "C'est en ${MONTHS[right]}.", right, wrong, name = MONTHS::get) { monthPage(it) }
    }

    /** L'heure juste seulement : la petite aiguille montre l'heure. */
    fun clock(id: String): Exercise {
        val right = (1..12).random(rng)
        val gap = if (setup.skills.isEasy(Skill.CLOCK)) 4 else 1
        val wrong = (1..12).filter { it != right && minOf((it - right).mod(12), (right - it).mod(12)) >= gap }.shuffled(rng)
        val answer = "Il est ${hourWord(right)} : la petite aiguille est sur le ${numberWord(right)}."
        return if (rng.nextBoolean()) {
            setup.pick(id, Skill.CLOCK, "Où est-il ${hourWord(right)} ?", answer, right, wrong) { Face.Clock(it) }
        } else {
            setup.pick(id, Skill.CLOCK, "Quelle heure est-il ?", answer, right, wrong, Face.Clock(right), name = ::hourWord, card = Face::Digit)
        }
    }

    companion object {
        private val DAY = listOf(Moment.MORNING, Moment.NOON, Moment.EVENING)

        /** Ce que l'enfant fête ou vit chaque année, et le numéro du mois à partir de zéro. */
        val EVENTS = listOf("est-ce qu'on fête Noël" to 11, "est-ce qu'on fait la rentrée des classes" to 8, "est-ce que commence la nouvelle année" to 0, "est-ce que l'été commence" to 5, "est-ce qu'on voit le feu d'artifice de la fête nationale" to 6)
    }
}

internal fun dayPage(day: Int): Face = Face.DatePage(DAYS[day], day)

internal fun monthPage(month: Int): Face = Face.DatePage(MONTHS[month], month / 3)

/** « une heure », « trois heures », « midi ». */
internal fun hourWord(hour: Int): String = when (hour) {
    1 -> "une heure"
    12 -> "midi"
    else -> "${numberWord(hour)} heures"
}

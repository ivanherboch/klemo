package com.ivanherboch.klemo.content

/** Jeux d'étiquettes et de lettres : le prénom de l'enfant, et la même lettre dans plusieurs écritures. */
internal class LetterGames(private val setup: GameSetup) {
    private val rng = setup.rng

    /** Le prénom tel que l'école l'écrit au début, en capitales ; Léo prête le sien à un enfant qui n'en a pas encore. */
    private val name = setup.firstName.trim().ifEmpty { LEO }
    private val letters = spelledLetters(name).map { it.letter }

    fun firstName(id: String): Exercise = if (letters.size >= 3 && rng.nextBoolean()) missingLetter(id) else label(id)

    /** À l'aise, l'enfant ne peut plus se fier à la seule première lettre. */
    private fun label(id: String): Exercise {
        val others = OTHER_NAMES.filterNot { it.equals(name, ignoreCase = true) }.shuffled(rng)
        val alike = others.filter { initialOfName(it) == initialOfName(name) }
        val wrong = if (setup.skills.difficulty(Skill.FIRST_NAME) == Difficulty.HARD) (alike + others).distinct() else others - alike.toSet()
        return setup.pick(id, Skill.FIRST_NAME, "Où est écrit $name ?", "C'est écrit $name.", name, wrong) { Face.Label(it) }
    }

    private fun missingLetter(id: String): Exercise {
        val missing = letters.indices.random(rng)
        val right = letters[missing]
        val wrong = AlphabetContent.letters.map { it.letter }.filter { it !in letters && !looksLike(it, right) }.shuffled(rng)
        return setup.pick(
            id, Skill.FIRST_NAME, "Quelle lettre manque pour écrire $name ?", "Il manquait la lettre ${nameOf(right)}. C'est écrit $name.", right, wrong,
            stage = Face.LetterStrip(letters, missing),
        ) { Face.Letter(it, Writing.CAPITAL) }
    }

    /** La capitale et le script dès la moyenne section, la cursive ensuite. [worked] : les lettres de l'enfant, la plus urgente d'abord. */
    fun twins(id: String, worked: List<String>): Exercise {
        val right = worked.filter { it in AlphabetContent.byLetter }.ifEmpty { letters }.take(TWIN_LETTERS).random(rng)
        val writing = if (setup.young || setup.skills.isEasy(Skill.LETTER_TWINS) || rng.nextBoolean()) Writing.SCRIPT else Writing.CURSIVE
        val (alike, others) = AlphabetContent.letters.map { it.letter }.filter { it != right }.shuffled(rng).partition { looksLike(it, right) }
        // « Distinguer des lettres visuellement proches » : à partir de la grande section, et quand l'enfant est à l'aise.
        val wrong = if (!setup.young && setup.skills.difficulty(Skill.LETTER_TWINS) == Difficulty.HARD) alike.take(1) + others else others
        return setup.pick(
            id, Skill.LETTER_TWINS, "C'est la lettre ${nameOf(right)}. Où est-elle écrite autrement ?", "C'est aussi la lettre ${nameOf(right)}.", right, wrong,
            stage = Face.Letter(right, Writing.CAPITAL),
        ) { Face.Letter(it, writing) }
    }

    /** La lettre à écrire de mémoire, dans l'écriture que l'enfant veut. */
    fun write(id: String, letter: AlphabetLetter): Exercise = InkSign.Letter(letter).let { sign ->
        setup.write(id, Skill.WRITE_LETTER, sign, "Écris ${sign.spoken} !", "Regarde, j'écris ${sign.spoken}.", "C'est ${sign.spoken}.")
    }

    private companion object {
        const val LEO = "Léo"
        const val TWIN_LETTERS = 6

        /** Prénoms courts et variés, pour les étiquettes des copains. */
        val OTHER_NAMES = listOf(
            "Adam", "Alma", "Basile", "Chloé", "Diane", "Emma", "Félix", "Gaspard", "Hugo", "Inès", "Jade", "Karim", "Lina", "Lucas", "Mia",
            "Noah", "Nour", "Oscar", "Paul", "Rose", "Sami", "Sofia", "Tom", "Victor", "Yanis", "Zoé",
        )
    }
}

internal fun nameOf(letter: String): String = AlphabetContent.byLetter.getValue(letter).spokenName

/** Lettres que l'on confond à l'œil dans l'une des trois écritures. */
private val LOOKALIKES = listOf("bdpq", "ilj", "mnu", "ec", "gqy", "vwu", "ft", "oa", "kh", "zs", "er")

internal fun looksLike(a: String, b: String): Boolean = LOOKALIKES.any { a in it && b in it }

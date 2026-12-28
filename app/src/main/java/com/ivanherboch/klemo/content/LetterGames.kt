package com.ivanherboch.klemo.content

/** Jeux d'étiquettes et de lettres : le prénom de l'enfant, et la même lettre dans plusieurs écritures. */
internal class LetterGames(private val setup: GameSetup) {
    private val rng = setup.rng

    /** Le prénom tel que l'école l'écrit au début, en capitales ; Léo prête le sien à un enfant qui n'en a pas encore. */
    private val name = setup.firstName.trim().ifEmpty { LEO }
    private val letters = spelledLetters(name).map { it.letter }
    private val alphabet = AlphabetContent.letters.map { it.letter }
    private val named = setup.deck(Skill.LETTER, alphabet)
    private val twinned = setup.deck(Skill.LETTER_TWINS, alphabet)

    /** Chercher son nom, ou chercher son étiquette comme en arrivant à l'école : la même chose, demandée autrement. */
    private val searches = setup.deck(listOf("Où est écrit $name ?", if (setup.firstName.isBlank()) "Où est mon étiquette ?" else "Où est ton étiquette ?"))

    /** La lettre qui manque attend la moyenne section : en petite section, on reconnaît son étiquette d'un seul regard. */
    fun firstName(id: String): Exercise = if (letters.size >= 3 && !setup.youngest && rng.nextBoolean()) missingLetter(id) else label(id)

    /** À l'aise, l'enfant ne peut plus se fier à la seule première lettre. */
    private fun label(id: String): Exercise {
        val others = OTHER_NAMES.filterNot { it.equals(name, ignoreCase = true) }.shuffled(rng)
        val alike = others.filter { initialOfName(it) == initialOfName(name) }
        val wrong = if (setup.skills.difficulty(Skill.FIRST_NAME) == Difficulty.HARD) (alike + others).distinct() else others - alike.toSet()
        return setup.pick(id, Skill.FIRST_NAME, searches.next(), "C'est écrit $name.", name, wrong) { Face.Label(it) }
    }

    private fun missingLetter(id: String): Exercise {
        val missing = letters.indices.random(rng)
        val right = letters[missing]
        val wrong = alphabet.filter { it !in letters && !looksLike(it, right) }.shuffled(rng)
        return setup.pick(
            id, Skill.FIRST_NAME, "Quelle lettre manque pour écrire $name ?", "Il manquait la lettre ${nameOf(right)}. C'est écrit $name.", right, wrong,
            stage = Face.LetterStrip(letters, missing),
        ) { Face.Letter(it, Writing.CAPITAL) }
    }

    /**
     * « Nommer toutes les lettres de l'alphabet, dans les trois écritures » : à partir de la grande section, l'une des vingt-six au hasard.
     * B et D, P et Q, F et V s'apprennent d'abord séparément : ce n'est que quand l'enfant est très à l'aise que l'un des pièges ressemble à la lettre cherchée.
     */
    fun byName(id: String): Exercise {
        val right = named.next()
        val letter = AlphabetContent.byLetter.getValue(right)
        val alike = setup.skills.difficulty(Skill.LETTER) == Difficulty.HARD
        val writing = when (setup.skills.difficulty(Skill.LETTER)) {
            Difficulty.EASY -> Writing.CAPITAL
            Difficulty.NORMAL -> listOf(Writing.CAPITAL, Writing.SCRIPT).random(rng)
            Difficulty.HARD -> listOf(Writing.SCRIPT, Writing.CURSIVE).random(rng)
        }
        val sound = letter.soundId
        val wrong = traps(right, alike).filter { AlphabetContent.byLetter.getValue(it).soundId != sound }
        val heard = if (right in AlphabetContent.heldSounds) "C'est la lettre ${letter.spokenName}. ${letter.heard}" else letter.heard
        return setup.pick(id, Skill.LETTER, "Où est la lettre ${letter.spokenName} ?", heard, right, wrong) { Face.Letter(it, writing) }
    }

    /**
     * La même lettre dans une autre écriture : de la capitale vers le script ou la cursive en moyenne section, puis dans tous les sens.
     * [worked] : les lettres de l'enfant, la plus urgente d'abord ; à partir de la grande section, toutes les autres aussi.
     */
    fun twins(id: String, worked: List<String>): Exercise {
        val right = if (!setup.young && rng.nextBoolean()) twinned.next() else worked.filter { it in AlphabetContent.byLetter }.ifEmpty { letters }.take(TWIN_LETTERS).random(rng)
        val (shown, asked) = when {
            setup.skills.isEasy(Skill.LETTER_TWINS) -> Writing.CAPITAL to Writing.SCRIPT
            setup.young -> Writing.CAPITAL to listOf(Writing.SCRIPT, Writing.CURSIVE).random(rng)
            else -> Writing.entries.shuffled(rng).let { it[0] to it[1] }
        }
        // « Distinguer des lettres visuellement proches » : à partir de la grande section, et quand l'enfant est à l'aise.
        val wrong = traps(right, alike = !setup.young && setup.skills.difficulty(Skill.LETTER_TWINS) == Difficulty.HARD)
        return setup.pick(
            id, Skill.LETTER_TWINS, "C'est la lettre ${nameOf(right)}. Où est-elle écrite autrement ?", "C'est aussi la lettre ${nameOf(right)}.", right, wrong,
            stage = Face.Letter(right, shown),
        ) { Face.Letter(it, asked) }
    }

    /** Les autres lettres, dans le désordre ; [alike] : la première ressemble à [right], sinon aucune. */
    private fun traps(right: String, alike: Boolean): List<String> {
        val (close, others) = alphabet.filter { it != right }.shuffled(rng).partition { looksLike(it, right) || areClose(it, right) }
        return if (alike) close.take(1) + others else others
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

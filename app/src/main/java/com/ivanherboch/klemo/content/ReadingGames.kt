package com.ivanherboch.klemo.content

/**
 * Remettre des lettres ou des mots dans l'ordre, puis, au CP, lire et écrire de vraies phrases.
 * [reading] : ce que l'enfant sait lire. Une phrase qui en sort ne lui est jamais donnée.
 */
internal class ReadingGames(private val setup: GameSetup, private val reading: Reading) {
    private val rng = setup.rng
    private val skills = setup.skills
    private val young = setup.young
    private val words = setup.deck(Skill.SPELL, SPELLED.filter { if (young) it.length <= 4 else it.length >= 4 })
    private val sentences = setup.deck(Skill.READ_SENTENCE, reading.sentences)
    private val ordered = setup.deck(Skill.ORDER_SENTENCE, reading.orders)
    private val gendered = setup.deck(Skill.AGREEMENT, reading.preferring(WordCatalog.themedWords.filter { it.article in GENDERS && it.id in CLEAR_WORDS }, atLeast = 4) { it })

    /** Les mots à ranger comme dans le dictionnaire : trois au moins qui ne commencent pas pareil. */
    private val dictionary by lazy(LazyThreadSafetyMode.NONE) { CLEAR_WORDS.filter { reading.reads(entry(it)) }.takeIf { words -> words.distinctBy { it.first() }.size >= 3 } ?: CLEAR_WORDS }

    /** « Composer un mot en respectant l'ordre des lettres » : d'après un modèle ; en capitales d'abord, puis en script sous un modèle en capitales. */
    fun spell(id: String): Exercise {
        val name = setup.firstName.trim()
        val nameLetters = spelledLetters(name).map { it.letter }
        val ownName = nameLetters.size in 3..6 && rng.nextInt(3) == 0
        val word = if (ownName) null else words.next().let { if (skills.isEasy(Skill.SPELL)) SPELLED.filter { short -> short.length == if (young) 3 else 4 }.random(rng) else it }
        val letters = if (word == null) nameLetters else word.map { it.toString() }
        val said = word?.let(::spoken) ?: name
        val pieces = letters.map { letter -> Piece(Face.Letter(letter, if (young) Writing.CAPITAL else Writing.SCRIPT), letters.indices.filter { letters[it] == letter }.toSet(), nameOf(letter)) }
        return Exercise.Arrange(id, Skill.SPELL, Board.Line(letters, spelled = true, word), pieces.shuffled(rng), "Regarde le modèle, et écris $said avec les lettres !", "${letters.joinToString(", ") { nameOf(it) }} : c'est écrit $said.".capitalized())
    }

    /** Une phrase dite par Léo, à refaire avec ses mots : la majuscule montre le début, et le point montre la fin. */
    fun orderSentence(id: String): Exercise {
        val text = ordered.next().text
        val labels = text.split(" ")
        val pieces = labels.mapIndexed { spot, label -> Piece(Face.Written(label), setOf(spot), label.removeSuffix(".").lowercase(), "La phrase commence par une majuscule, et finit par un point.") }
        return Exercise.Arrange(id, Skill.ORDER_SENTENCE, Board.Line(labels, spelled = false), pieces.shuffled(rng), "Écoute : $text Remets les mots dans l'ordre !", text)
    }

    /** L'enfant lit seul ; s'il bute, Léo lit avec lui. Un piège change qui, l'autre change quoi : il faut lire jusqu'au bout. */
    fun readSentence(id: String): Exercise {
        val sentence = sentences.next()
        val question = if (!skills.isEasy(Skill.READ_SENTENCE)) "Lis la phrase. Quelle image va avec ?" else "Lis avec moi : ${sentence.text} Quelle image va avec ?"
        return setup.pick(id, Skill.READ_SENTENCE, question, sentence.text, sentence.right, sentence.wrong.shuffled(rng), Face.Written(sentence.text)) { it }
    }

    fun punctuation(id: String): Exercise {
        val right = ordered.next().text
        val wrong = listOf(right.replaceFirstChar { it.lowercase() }, right.removeSuffix("."))
        return setup.pick(
            id, Skill.PUNCTUATION, "Où la phrase commence-t-elle par une majuscule, et finit-elle par un point ?", "Une phrase commence par une majuscule, et finit par un point.", right, wrong.shuffled(rng),
        ) { Face.Written(it) }
    }

    /** « Un » ou « une » devant un nom ; un seul ou plusieurs, avec le s qu'on n'entend pas. */
    fun agreement(id: String): Exercise {
        if (rng.nextBoolean()) {
            val word = gendered.next()
            return setup.pick(
                id, Skill.AGREEMENT, "Quel déterminant met-on devant ${word.spoken} ?", "On dit ${word.spokenWithArticle} : c'est un nom ${if (word.article == "une") "féminin" else "masculin"}.", word.article, GENDERS - word.article, Face.Photo(word.id), name = { it },
            ) { Face.Written(it) }
        }
        val thing = reading.preferring(listOf(Countable.APPLE, Countable.PEAR, Countable.BANANA, Countable.MARBLE, Countable.FISH, Countable.BUTTERFLY), atLeast = 1) { entry(it.wordId) }.random(rng)
        val entry = entry(thing.wordId)
        val one = "${if (entry.article == "une") "la" else "le"} ${entry.written}"
        val many = "les ${entry.written}s"
        val several = rng.nextBoolean()
        return setup.pick(
            id, Skill.AGREEMENT, "Quelle étiquette va avec l'image ?", if (several) "Il y en a plusieurs : c'est le pluriel. On écrit un s à la fin." else "Il n'y en a ${if (entry.article == "un") "qu'un seul" else "qu'une seule"} : c'est le singulier. On n'écrit pas de s.",
            if (several) many else one, listOf(if (several) one else many), Face.Group(if (several) 3 else 1, thing, Spread.ROWS),
        ) { Face.Written(it) }
    }

    /** Une lettre qui manque dans l'alphabet ; puis le mot qui vient en premier, comme dans le dictionnaire. */
    fun alphabet(id: String): Exercise {
        val letters = AlphabetContent.letters.map { it.letter }
        if (skills.difficulty(Skill.ALPHABET) == Difficulty.HARD || (!skills.isEasy(Skill.ALPHABET) && rng.nextInt(3) == 0)) {
            val found = dictionary.shuffled(rng).distinctBy { it.first() }.take(3).sorted()
            val first = nameOf(found[0].first().toString())
            return setup.pick(
                id, Skill.ALPHABET, "Dans le dictionnaire, les mots sont rangés comme l'alphabet. Quel mot vient en premier ?", "C'est ${spoken(found[0])} : la lettre $first vient avant les autres.", found[0], found.drop(1), name = ::spoken,
            ) { Face.Written(entry(it).written) }
        }
        val start = rng.nextInt(if (skills.isEasy(Skill.ALPHABET)) 8 else letters.size - 3)
        val strip = letters.subList(start, start + 4)
        val missing = (1..3).random(rng)
        val right = strip[missing]
        val wrong = letters.filter { it !in strip && !looksLike(it, right) }.shuffled(rng)
        return setup.pick(
            id, Skill.ALPHABET, "Voici un morceau de l'alphabet. Quelle lettre manque ?", "${strip.joinToString(", ") { nameOf(it) }}.".capitalized(), right, wrong, Face.LetterStrip(strip, missing),
        ) { Face.Letter(it, Writing.CAPITAL) }
    }

    private companion object {
        val GENDERS = listOf("un", "une")
    }
}

/** Mots courts, sans accent, à écrire avec des lettres mobiles. */
internal val SPELLED = listOf("sac", "lit", "bol", "bus", "mur", "chat", "moto", "lune", "ours", "papa", "lapin", "sapin", "pomme", "train", "table")

/** Mots sans accent dont l'article et l'image ne laissent aucun doute, et qui ne commencent pas par une voyelle. */
internal val CLEAR_WORDS = listOf("chat", "vache", "cheval", "lapin", "mouton", "poule", "banane", "pomme", "poire", "robe", "maison", "table", "lampe", "voiture", "camion", "train", "bateau", "gomme", "livre", "sapin", "jupe", "dent", "rocher", "zebre")

/**
 * Une phrase, découpée en graphèmes comme les mots du lexique : `-` entre les graphèmes, `~` devant une lettre muette.
 * C'est ce découpage qui dit à qui elle se donne à lire.
 */
internal class Sentence(tokens: String, val right: Face = Face.Written(""), val wrong: List<Face> = emptyList()) {
    val words: List<List<String>> = tokens.split(" ").map { it.split("-") }
    val text: String = words.joinToString(" ") { word -> word.joinToString("") { Progression.displayToken(it) } }.capitalized() + "."
    val step: Int = maxOf(words.flatten().maxOf { checkNotNull(Progression.graphemeStep(it)) { "$tokens : $it" } }, if (words.any { it.hasBlend() }) BLEND_STEP else 1)
}

/** « Le lama a vu la lune » : le lama et la lune, ni la vache et la lune, ni le lama et le chou. */
private fun both(tokens: String, who: String, what: String, otherWho: String, otherWhat: String) =
    Sentence(tokens, Face.Crowd(listOf(who, what)), listOf(Face.Crowd(listOf(otherWho, what)), Face.Crowd(listOf(who, otherWhat))))

/** Chaque étape a les siennes, et celles d'avant restent. Dès l'étape 1, il y en a assez pour ne pas relire toujours la même. */
internal val READ: List<Sentence> by lazy {
    fun laughs(who: String) = Sentence("$who a r-i", Face.Mood(Emotion.JOY), listOf(Face.Mood(Emotion.SADNESS), Face.Mood(Emotion.ANGER)))
    fun hurts(who: String) = Sentence("$who a m-a-l", Face.Mood(Emotion.SADNESS), listOf(Face.Mood(Emotion.JOY), Face.Mood(Emotion.SURPRISE)))
    listOf(
        laughs("a-l-i"), hurts("l-é-o"), laughs("m-a-r-i-~e"), hurts("l-o-l-a"),
        both("m-a-m-i-~e a l-a r-a-m-~e", "mamie", "rame", "papi", "salami"),
        both("m-a-m-i-~e a s-a-l-i l-a r-u-~e", "mamie", "rue", "papi", "mare"),

        both("l-e l-a-m-a a v-u l-a l-u-n-~e", "lama", "lune", "vache", "chou"),
        both("l-a v-a-ch-~e a v-u l-e ch-ou", "vache", "chou", "cheval", "lune"),
        both("l-e ch-e-v-a-l a u-n-~e o-l-i-v-~e", "cheval", "olive", "lama", "chou"),
        both("m-a-m-i-~e a v-u l-e v-é-l-o", "mamie", "velo", "papi", "roue"),

        both("p-a-p-i a v-u l-a p-ou-l-~e", "papi", "poule", "papa", "vache"),
        both("p-a-p-a a u-n-~e m-o-t-o", "papa", "moto", "mamie", "velo"),
        both("l-e ch-a-~t a v-u l-e k-o-a-l-a", "chat", "koala", "vache", "lama"),

        both("p-a-p-a a u-n-~e b-a-n-a-n-~e", "papa", "banane", "bebe", "moto"),
        both("l-e b-é-b-é a u-n-~e m-o-t-o", "bebe", "moto", "papi", "banane"),
        both("m-a-m-i-~e a u-n-~e r-o-b-~e", "mamie", "robe", "papi", "jupe"),

        both("p-a-p-a l-i-~t l-e l-i-v-r-~e", "papa", "livre", "mamie", "gomme"),
        both("l-e z-è-b-r-~e a v-u l-a p-o-mm-~e", "zebre", "pomme", "cheval", "banane"),

        both("l-e l-a-p-in a v-u l-e s-a-p-in", "lapin", "sapin", "mouton", "bateau"),
        both("l-e m-ou-t-on a v-u l-e b-a-t-eau", "mouton", "bateau", "lapin", "sapin"),
        both("p-a-p-i a u-n-~e p-oi-r-~e", "papi", "poire", "mamie", "pomme"),

        both("m-a-m-an a un m-an-t-eau", "maman", "manteau", "papi", "bateau"),
        both("p-a-p-a a un g-an-~t", "papa", "gant", "maman", "pantalon"),

        both("m-a-m-i-~e a u-n-~e ch-ai-s:z-~e", "mamie", "chaise", "papi", "fraise"),
        both("l-a v-a-ch-~e a v-u l-e p-oi-ss-on", "vache", "poisson", "chat", "maison"),

        both("l-e g-a-r-ç-on a u-n-~e f-r-ai-s:z-~e", "garcon", "fraise", "fille", "chaise"),
        both("l-a g:j-i-r-a-f-~e a v-u l-e p-i-ge-on", "girafe", "pigeon", "vache", "rocher"),

        both("l-e ch-ien a v-u l-e t-r-ain", "chien", "train", "chat", "bus"),
        both("m-a-m-an c-ou-p-~e l-e p-ain", "maman", "pain", "papa", "gateau"),

        both("l-a f-ill-~e a u-n-~e b-ill-~e", "fille", "bille", "garcon", "fraise"),
        both("l-a f-ill-~e a v-u l-e p-a-p-ill-on", "fille", "papillon", "garcon", "soleil"),

        both("p-a-p-i a v-u l-e t-a-x-i", "papi", "taxi", "maman", "bus"),
    )
}

internal val ORDERED: List<Sentence> by lazy {
    listOf(
        "a-l-i a r-i", "l-o-l-a a l-u", "m-a-m-i-~e a r-a-m-é", "i-l a s-a-l-i l-a r-u-~e",
        "l-é-o a v-u l-a l-u-n-~e", "l-e l-a-m-a a r-i", "l-a v-a-ch-~e a r-i",
        "p-a-p-a r-é-p-a-r-~e l-a m-o-t-o", "l-e ch-a-~t a l-u",
        "l-e b-é-b-é a b-u", "m-a-m-i-~e a u-n-~e r-o-b-~e",
        "l-e z-è-b-r-~e c-ou-r-~t", "p-a-p-i l-i-~t l-e l-i-v-r-~e",
        "l-e l-a-p-in c-ou-r-~t v-i-t-~e", "l-e r-oi a u-n-~e v-oi-t-u-r-~e",
        "m-a-m-an l-a-v-~e l-e m-ou-t-on",
        "m-a-m-i-~e ai-m-~e l-a m-ai-s:z-on",
        "m-a-m-i-~e ai-m-~e l-a n-ei-g:j-~e", "l-a g:j-i-r-a-f-~e m-an-g:j-~e",
        "l-e ch-ien m-an-g:j-~e d-u p-ain",
        "l-a f-ill-~e a r-i", "l-e s-o-l-eil b-r-ill-~e",
        "l-e t-a-x-i r-ou-l-~e",
    ).map { Sentence(it) }
}

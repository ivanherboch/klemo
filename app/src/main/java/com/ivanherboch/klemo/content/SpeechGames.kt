package com.ivanherboch.klemo.content

/** Jeux du langage oral : le vocabulaire, les familles de mots, les mots proches, les émotions et les petites histoires. */
internal class SpeechGames(private val setup: GameSetup) {
    private val rng = setup.rng
    private val stories = setup.deck(Skill.STORY, STORIES.filter { it.from <= setup.level })
    private val feelings = setup.deck(Skill.EMOTIONS, FEELINGS.filter { it.right.from <= setup.level })
    private val books = setup.deck(Skill.STORY, Book.entries)
    private val heard = setup.deck(Skill.VOCABULARY, HEARD)

    /** Les trois images viennent de la même famille : c'est bien le mot que l'enfant reconnaît. */
    fun name(id: String): Exercise {
        // « Identifier un mot donné à l'oral dans une phrase » : une fois le jeu connu, le mot se cache parfois dans une phrase.
        if (setup.skills.isKnown(Skill.VOCABULARY) && !setup.skills.isEasy(Skill.VOCABULARY) && rng.nextInt(3) == 0) {
            val (sentence, word) = heard.next()
            val family = NAMED_THEMES.map { WordCatalog.wordsByTheme(it) }.first { words -> words.any { it.id == word } }.map { it.id }
            return setup.photos(id, Skill.VOCABULARY, "Écoute bien. $sentence De quoi est-ce que j'ai parlé ?", "J'ai parlé ${of(entry(word).spokenWithThe)}.", word, family.filter { it != word && it !in sentence })
        }
        val family = WordCatalog.wordsByTheme(NAMED_THEMES.random(rng)).filter { !setup.youngest || it.id !in RARE_WORDS }.shuffled(rng)
        return whereIs(id, Skill.VOCABULARY, family.first().id, family.drop(1).map { it.id })
    }

    /** D'abord « qu'est-ce qui est un animal ? » ; ensuite, à partir de la grande section, l'intrus de la famille : « qui n'est pas » se comprend tard. */
    fun category(id: String): Exercise {
        val (family, other) = Family.entries.shuffled(rng)
        val members = family.wordIds.shuffled(rng)
        val hard = setup.skills.difficulty(Skill.CATEGORY) == Difficulty.HARD
        val oddOne = !setup.young && (hard || !setup.skills.isEasy(Skill.CATEGORY) && rng.nextBoolean())
        if (oddOne) {
            val odd = other.wordIds.random(rng)
            val answer = "L'intrus, c'est ${entry(odd).spokenWithThe} : ce n'est pas ${family.one}."
            return setup.photos(id, Skill.CATEGORY, "Cherche l'intrus. Qu'est-ce qui n'est pas ${family.one} ?", answer, odd, members.take(2), count = 3)
        }
        val right = members.first()
        val wrong = (Family.entries - family).shuffled(rng).map { it.wordIds.random(rng) }
        return setup.photos(id, Skill.CATEGORY, "Qu'est-ce qui est ${family.one} ?", "${entry(right).spokenWithThe.capitalized()}, c'est ${family.one}.", right, wrong)
    }

    /** « Gâteau » ou « bateau » : un seul son change. */
    fun closeWords(id: String): Exercise {
        val (family, other) = CLOSE_WORDS.shuffled(rng)
        val (right, twin) = family.shuffled(rng)
        return setup.pick(id, Skill.CLOSE_WORDS, "Écoute bien. Où est ${entry(right).spokenWithThe} ?", "C'est ${entry(right).spokenWithThe}.", right, listOf(twin, (family - right - twin).firstOrNull() ?: other.random(rng))) {
            Face.Photo(it)
        }
    }

    /** Reconnaître un visage ; en grande section, ou à l'aise en moyenne section, deviner ce que ressent quelqu'un. */
    fun emotion(id: String): Exercise {
        val guess = (setup.skills.difficulty(Skill.EMOTIONS) == Difficulty.HARD && !setup.youngest) || (!setup.young && !setup.skills.isEasy(Skill.EMOTIONS) && rng.nextBoolean())
        if (guess) {
            val feeling = feelings.next()
            return setup.pick(id, Skill.EMOTIONS, "${feeling.scene} Montre son visage. Lequel est-ce ?", feeling.answer, feeling.right, feeling.wrong.filter { it.from <= setup.level }.shuffled(rng)) { Face.Mood(it) }
        }
        val known = Emotion.entries.filter { it.from <= setup.level }
        // Un autre enfant, et une autre façon de demander : à trois ans, trois visages connus par cœur n'apprennent plus rien.
        val ways = known.flatMap { emotion -> listOfNotNull(emotion.asked, emotion.askedToo).flatMap { asked -> (if (known.all { it.girl != null }) listOf(false, true) else listOf(false)).map { Triple(emotion, asked, it) } } }
        val (right, asked, ofGirl) = setup.draw(Skill.EMOTIONS, ways) { it.first.label }
        return setup.pick(id, Skill.EMOTIONS, asked, if (ofGirl) right.girl!! else right.explained, right, (known - right).shuffled(rng)) { Face.Mood(it, ofGirl) }
    }

    fun story(id: String): Exercise {
        val story = stories.next()
        return setup.photos(id, Skill.STORY, "Écoute l'histoire. ${story.told} ${story.question}", story.answer, story.right, story.wrong)
    }

    /** Un album de Léo, puis une question dont les réponses sont ses pages. */
    fun album(id: () -> String): List<Exercise> {
        val book = books.next()
        val question = book.questions.random(rng)
        val pages = (0 until book.pages).toList()
        return listOf(
            Exercise.Album(id(), book),
            setup.pick(id(), Skill.STORY, question.asked, question.answer, question.page, (pages - question.page).shuffled(rng)) { Face.Page(book, it) },
        )
    }

    private fun whereIs(id: String, skill: Skill, right: String, wrong: List<String>) =
        setup.photos(id, skill, "Où vois-tu ${entry(right).spokenWithArticle} ?", "C'est ${entry(right).spokenWithArticle}.", right, wrong)

    private companion object {
        /** Familles dont chaque photo ne peut porter qu'un seul nom. */
        val NAMED_THEMES = listOf(ThemeId.ANIMAUX, ThemeId.NOURRITURE, ThemeId.VETEMENTS)

        /** Des mots qu'un enfant de trois ans n'entend presque jamais. */
        val RARE_WORDS = setOf("salami")
    }
}

/** Familles de mots, sans aucune image qui pourrait aller dans deux d'entre elles. */
internal enum class Family(val one: String, val wordIds: List<String>) {
    ANIMALS("un animal", listOf("chat", "chien", "vache", "lapin", "mouton", "poule", "girafe", "ours")),
    FRUITS("un fruit", listOf("pomme", "poire", "banane", "fraise", "kiwi", "citron")),
    CLOTHES("un vêtement", listOf("robe", "pull", "manteau", "pantalon", "jupe", "chemise")),
    VEHICLES("un véhicule", listOf("velo", "moto", "bus", "voiture", "camion", "train")),
    FURNITURE("un meuble", listOf("table", "chaise", "lit", "canape")),
    SCHOOL("un objet de l'école", listOf("stylo", "gomme", "cahier", "trousse", "colle")),
}

/** Une phrase, et le mot qu'il faut y reconnaître. */
internal val HEARD: List<Pair<String, String>> = listOf(
    "Ce matin, maman a mangé une pomme." to "pomme",
    "Dans le jardin, un lapin court très vite." to "lapin",
    "Il fait froid : Zoé met son manteau." to "manteau",
    "Papa coupe le pain pour le goûter." to "pain",
    "La vache est couchée dans l'herbe." to "vache",
    "Tom a perdu une chaussette sous son lit." to "chaussette",
    "Regarde là-haut : une girafe mange des feuilles !" to "girafe",
    "Sami épluche sa banane tout seul." to "banane",
)

/** Mots qui se ressemblent à l'oreille et dont chacun a sa photo. */
internal val CLOSE_WORDS: List<List<String>> = listOf(
    listOf("gateau", "bateau", "manteau"),
    listOf("pain", "main", "train"),
    listOf("dent", "gant", "banc"),
    listOf("lapin", "sapin"),
    listOf("roue", "joue"),
    listOf("cou", "chou"),
    listOf("bille", "fille"),
    listOf("pomme", "gomme"),
    listOf("poire", "poule"),
    listOf("papa", "papi"),
)

/** Une petite scène, et ce que ressent la personne ; les pièges ne conviendraient à personne dans ce cas. */
internal class Feeling(val scene: String, val right: Emotion, val answer: String, val wrong: List<Emotion>)

internal val FEELINGS: List<Feeling> = listOf(
    Feeling("Tom a perdu son doudou.", Emotion.SADNESS, "Tom est triste : son doudou lui manque.", listOf(Emotion.JOY, Emotion.ANGER)),
    Feeling("C'est l'anniversaire de Lina.", Emotion.JOY, "Lina est joyeuse : c'est la fête.", listOf(Emotion.SADNESS, Emotion.ANGER, Emotion.FEAR)),
    Feeling("Zoé entend un gros orage dans la nuit.", Emotion.FEAR, "Zoé a peur du bruit de l'orage.", listOf(Emotion.JOY, Emotion.ANGER)),
    Feeling("Sami voit son frère casser exprès sa belle tour.", Emotion.ANGER, "Sami est en colère : ce n'est pas juste.", listOf(Emotion.JOY, Emotion.FEAR)),
    Feeling("Nour retrouve sa mamie après un long voyage.", Emotion.JOY, "Nour est joyeuse : sa mamie est là.", listOf(Emotion.SADNESS, Emotion.ANGER, Emotion.FEAR)),
    Feeling("Le copain de Léo déménage très loin.", Emotion.SADNESS, "Léo est triste : son copain va lui manquer.", listOf(Emotion.JOY, Emotion.FEAR)),
    Feeling("Lina ouvre une boîte, et un clown en sort d'un coup.", Emotion.SURPRISE, "Lina est surprise : elle ne s'y attendait pas.", listOf(Emotion.SADNESS, Emotion.DISGUST)),
    Feeling("Tom sent une odeur de poubelle.", Emotion.DISGUST, "Tom est dégoûté : cela sent très mauvais.", listOf(Emotion.JOY, Emotion.SURPRISE)),
)

/**
 * Deux phrases, une question, et la photo de la réponse. [from] : en petite section, ce que l'enfant vit chaque jour (le bain, le coucher) ;
 * en grande section, il faut deviner, ou ne pas se laisser prendre par un autre mot de l'histoire.
 */
internal class ShortStory(val told: String, val question: String, val right: String, val answer: String, val wrong: List<String>, val from: SchoolLevel = SchoolLevel.PETITE)

internal val STORIES: List<ShortStory> = listOf(
    ShortStory("C'est le soir. Lina met son pyjama, puis elle va au lit.", "Qu'est-ce que Lina met ?", "pyjama", "Lina met son pyjama.", listOf("manteau", "botte", "casquette")),
    ShortStory("Sami est dans son bain. Maman lui lave le dos.", "Qu'est-ce que maman lave ?", "dos", "Maman lave le dos de Sami.", listOf("nez", "oreille", "dent")),
    ShortStory("Tom a fini de manger. Il se brosse les dents.", "Qu'est-ce que Tom se brosse ?", "dent", "Tom se brosse les dents.", listOf("main", "oreille", "jambe")),
    ShortStory("Il pleut. Zoé met ses bottes, et elle saute dans l'eau.", "Qu'est-ce que Zoé met aux pieds ?", "botte", "Zoé met ses bottes.", listOf("gant", "casquette", "pull")),
    ShortStory("Le lapin a perdu quelque chose. Il cherche partout sa chaussette.", "Qu'est-ce que le lapin a perdu ?", "chaussette", "Le lapin a perdu sa chaussette.", listOf("chapeau", "gant", "robe")),
    ShortStory("Mamie prépare un gâteau. Sur le dessus, elle pose des fraises.", "Qu'est-ce que mamie pose sur le gâteau ?", "fraise", "Mamie pose des fraises sur le gâteau.", listOf("olive", "poisson", "fromage")),
    ShortStory("Il y a de l'orage. Le chat a peur, et il se cache sous la table.", "Où est-ce que le chat se cache ?", "table", "Le chat se cache sous la table.", listOf("lit", "canape", "voiture"), SchoolLevel.MOYENNE),
    ShortStory("Papa part au travail. Il fait beau, alors il prend son vélo.", "Comment est-ce que papa part au travail ?", "velo", "Papa part au travail à vélo.", listOf("bus", "voiture", "train"), SchoolLevel.MOYENNE),
    ShortStory("Le mouton se promène dans l'herbe. Il rencontre une vache, et ils jouent ensemble.", "Qui est-ce que le mouton rencontre ?", "vache", "Le mouton rencontre une vache.", listOf("poule", "cheval", "chien"), SchoolLevel.MOYENNE),
    ShortStory("Le bébé a faim. Maman lui donne une banane, et il sourit.", "Qu'est-ce que le bébé mange ?", "banane", "Le bébé mange une banane.", listOf("pomme", "pain", "citron")),
    ShortStory("La petite fille plante un sapin dans le jardin. Chaque jour, elle l'arrose.", "Qu'est-ce que la petite fille arrose ?", "sapin", "Elle arrose son sapin.", listOf("iris", "chou", "velo"), SchoolLevel.MOYENNE),
    ShortStory("Zoé dessine un soleil. Ensuite, elle dessine une maison.", "Qu'est-ce que Zoé dessine en premier ?", "soleil", "Zoé dessine d'abord un soleil.", listOf("maison", "bateau", "chat"), SchoolLevel.GRANDE),
    ShortStory("Tom met son manteau, son bonnet et ses gants. Il court dehors faire un bonhomme.", "Qu'est-ce qui est tombé du ciel ?", "neige", "C'est la neige : Tom va faire un bonhomme de neige.", listOf("soleil", "herbe", "rocher"), SchoolLevel.GRANDE),
    ShortStory("Le bus est en panne. Alors les enfants montent dans le train.", "Comment est-ce que les enfants voyagent ?", "train", "Les enfants voyagent en train : le bus est en panne.", listOf("bus", "avion", "velo"), SchoolLevel.GRANDE),
    ShortStory("Il fait nuit. Papa ferme les volets, et le bébé met son pyjama.", "Où est-ce que le bébé va maintenant ?", "lit", "Le bébé va dans son lit : c'est l'heure de dormir.", listOf("velo", "bus", "table"), SchoolLevel.GRANDE),
)

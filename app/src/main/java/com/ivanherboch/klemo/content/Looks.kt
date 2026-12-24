package com.ivanherboch.klemo.content

/**
 * La petite leçon de chaque savoir-faire : deux ou trois cartes que Léo nomme, puis une phrase à retenir.
 * À l'école, on montre et on explique avant de demander ; ici aussi.
 */
internal class Looks(private val setup: GameSetup) {
    private val young = setup.young

    /** Nul pour un geste (tracer, écrire, réciter, donner, faire monter dans le train) ou une syllabe à faire glisser : l'enfant apprend en le faisant. */
    fun of(skill: Skill, id: String): Exercise.Look? = when (skill) {
        Skill.VOCABULARY -> setup.rng.let { rng -> LOOK_THEMES.random(rng).shuffled(rng).take(3) }
            .let { words -> photos(id, skill, words, words.map { entry(it).spokenWithArticle }, "Écoute bien le nom de chaque image.") }
        Skill.CATEGORY -> photos(id, skill, listOf("chat", "vache", "poule"), listOf("un chat", "une vache", "une poule"), "Ce sont tous des animaux. Ils vont ensemble.")
        Skill.CLOSE_WORDS -> photos(id, skill, listOf("gateau", "bateau"), listOf("un gâteau", "un bateau"), "Gâteau, bateau : ces mots se ressemblent. Écoute bien le début.")
        Skill.EMOTIONS -> look(id, skill, "Le visage montre ce que l'on ressent.", Face.Mood(Emotion.JOY) to "Il est joyeux.", Face.Mood(Emotion.SADNESS) to "Il est triste.", Face.Mood(Emotion.ANGER) to "Il est en colère.")
        Skill.STORY -> photos(
            id, skill, listOf("lapin", "lit", "chaussette"), listOf("Le lapin cherche sa chaussette.", "Il regarde sous le lit.", "La voilà !"), "Une histoire, on l'écoute jusqu'au bout.",
        )

        Skill.HEAR_NOISE -> Noise.INSTRUMENTS.let { heard ->
            Exercise.Look(id, skill, heard.map { it.face }, heard.map { "${it.told}." }, "Chaque instrument a son bruit. Touche-les pour les faire sonner !", heard)
        }
        Skill.COUNT_SYLLABLES -> syllables(id, skill, listOf("chat", "moto", "pantalon")) { "${syllableAmount(it)}." }
        Skill.JOIN_SYLLABLES -> syllables(id, skill, listOf("lapin", "moto")) { "${spoken(it)} !" }
        Skill.FIRST_SYLLABLE -> photos(id, skill, listOf("lapin", "lama"), listOf("lapin", "lama"), "Lapin, lama : on entend « la » au début des deux mots.")
        Skill.CHANGE_SYLLABLES -> photos(id, skill, listOf("chapeau", "chat"), listOf("chapeau", "chat"), "Dans chapeau, si j'enlève « peau », il reste chat.")
        Skill.RHYME -> photos(id, skill, listOf("bateau", "chapeau"), listOf("bateau", "chapeau"), "Bateau, chapeau : on entend la même chose à la fin. Ces mots riment.")
        Skill.FIRST_SOUND -> photos(id, skill, listOf("avion", "ami"), listOf("avion", "ami"), "Avion, ami : on entend « a » au début des deux mots.")
        Skill.HEAR_SOUND -> photos(id, skill, listOf("mouton", "chou"), listOf("mouton", "chou"), "Dans mouton et dans chou, on entend « ou ».")

        Skill.FIRST_NAME -> setup.firstName.trim().ifEmpty { "Léo" }.let { look(id, skill, "Regarde bien sa première lettre.", Face.Label(it) to "C'est écrit $it.") }
        Skill.LETTER -> letters(id, skill, Writing.CAPITAL, "Chaque lettre a un nom.")
        Skill.LETTER_TWINS -> look(
            id, skill, "C'est toujours la lettre ${nameOf("a")} : elle a plusieurs habits.",
            *Writing.entries.filter { !young || it != Writing.CURSIVE }.map { Face.Letter("a", it) to WRITING_NAMES.getValue(it) }.toTypedArray(),
        )
        Skill.WORD -> look(id, skill, "Quand on sait lire les lettres, on peut lire le mot.", Face.Label("lama") to "lama", Face.Photo("lama") to "un lama")
        Skill.WRITE_WORD -> look(id, skill, "La, ma : lama. Pour écrire un mot, on met ses syllabes dans l'ordre.", Face.Label("la") to "la", Face.Label("ma") to "ma", Face.Photo("lama") to "un lama")

        Skill.QUANTITY -> look(id, skill, "Un, et encore un, cela fait deux. Et encore un, cela fait trois.", *(1..3).map { group(it) to Countable.APPLE.amount(it) }.toTypedArray())
        Skill.SAME_QUANTITY -> look(id, skill, "Trois pommes et trois poires : il y en a autant.", group(3) to "trois pommes", Face.Group(3, Countable.PEAR, Spread.ROWS) to "trois poires")
        Skill.COMPARE -> look(id, skill, "Cinq pommes, c'est plus que deux pommes.", group(5) to "cinq pommes", group(2) to "deux pommes")
        Skill.DIGIT -> look(id, skill, "Avec des chiffres, on écrit les nombres.", *(1..3).map { Face.Digit(it) to numberWord(it) }.toTypedArray())
        Skill.ONE_MORE -> look(id, skill, "Avec une pomme de plus, deux devient trois.", group(2) to "deux pommes", group(3) to "trois pommes")
        Skill.DECOMPOSE -> look(
            id, skill, "Deux billes, et une cachée, cela fait trois billes.",
            Face.Group(3, Countable.MARBLE, Spread.ROWS) to "Voici trois billes.", Face.HiddenBox(Countable.MARBLE, 2) to "J'en cache une dans la boîte.",
        )
        Skill.CALCULATE -> look(id, skill, "Ajouter, c'est en mettre plus. Enlever, c'est en avoir moins.", Face.Group(3, Countable.APPLE, Spread.ROWS, added = 1) to "Trois pommes, et encore une : quatre pommes.", Face.Group(3, Countable.APPLE, Spread.ROWS, removed = 1) to "Trois pommes, j'en enlève une : deux pommes.")
        Skill.SHARE -> look(id, skill, "Partager, c'est donner autant à chacun.", Face.Shares(Countable.APPLE, listOf(2, 2)) to "Deux et deux : c'est juste.", Face.Shares(Countable.APPLE, listOf(3, 1)) to "Trois et un : ce n'est pas juste.")
        Skill.NUMBER_LINE -> look(id, skill, "Après deux, il y a trois.", Face.NumberStrip(listOf(1, 2, 3), missing = -1) to "un, deux, trois")
        Skill.RANK -> look(id, skill, "On compte à partir du drapeau.", Face.Queue(listOf("chien", "lapin", "vache")) to "Le premier, c'est le chien. Le deuxième, c'est le lapin. Le troisième, c'est la vache.")
        Skill.MOVE -> look(id, skill, "Avancer d'une case, c'est aller sur la case d'après.", Face.Track(6, 2) to "Le pion est sur la case deux.", Face.Track(6, 3) to "Il avance d'une case : le voilà sur la case trois.")

        Skill.SHAPE -> if (setup.youngest) {
            look(id, skill, "Regarde la forme, pas la couleur.", Face.Figure(Form.TRIANGLE, Hue.RED) to "un triangle rouge", Face.Figure(Form.TRIANGLE, Hue.BLUE) to "un triangle bleu : c'est la même forme", Face.Figure(Form.DISC, Hue.RED) to "un disque : ce n'est pas la même forme")
        } else (Form.entries - setOfNotNull(Form.RECTANGLE.takeIf { young })).zip(Hue.entries) { form, hue -> Face.Figure(form, hue) to form.explained }
            .let { look(id, skill, "Une forme garde son nom, même quand elle tourne.", *it.toTypedArray()) }
        Skill.ASSEMBLY -> look(id, skill, "Avec des formes, on fabrique une image.", Face.Figure(Form.TRIANGLE, Hue.RED) to "un triangle", Face.Figure(Form.SQUARE, Hue.BLUE) to "un carré", Face.Assembly(Model.HOUSE, listOf(Hue.BLUE, Hue.RED, Hue.YELLOW)) to "une maison")
        Skill.PATTERN -> listOf(Hue.RED, Hue.BLUE).map { Face.Figure(Form.DISC, it) }.let { (a, b) ->
            look(id, skill, "Cela recommence toujours pareil.", Face.Necklace(listOf(a, b, a, b, a, b), missing = -1) to "rouge, bleu, rouge, bleu, rouge, bleu")
        }
        Skill.LENGTH -> look(id, skill, "Pour comparer, on pose les crayons sur la même ligne.", Face.Pencil(1f, Hue.RED) to "un crayon long", Face.Pencil(0.5f, Hue.BLUE) to "un crayon court")
        Skill.SORT_SIZE -> look(
            id, skill, "Le premier est le plus court, le dernier est le plus long.",
            Face.PencilRow(listOf(Face.Pencil(0.4f, Hue.RED), Face.Pencil(0.7f, Hue.BLUE), Face.Pencil(1f, Hue.GREEN))) to "Les crayons montent comme un escalier.",
        )
        Skill.WEIGHT -> look(id, skill, "Le plus lourd fait descendre la balance.", Face.Balance("pomme", "bille", heavyOnLeft = true) to "La pomme est plus lourde que la bille.")

        Skill.TIME -> if (young) {
            look(id, skill, "Après le jour vient la nuit.", Face.Scene(Moment.DAY) to Moment.DAY.explained, Face.Scene(Moment.NIGHT) to Moment.NIGHT.explained)
        } else {
            look(id, skill, "Quatre saisons, et l'année recommence.", *listOf(Moment.SPRING, Moment.SUMMER, Moment.AUTUMN, Moment.WINTER).map { Face.Scene(it) to it.explained }.toTypedArray())
        }
        Skill.SEQUENCE -> (if (setup.youngest) Tale.BATH else Tale.FLOWER).let { tale ->
            look(id, skill, tale.told, *tale.steps.mapIndexed { rank, name -> Face.Step(tale, rank) to name }.toTypedArray())
        }
        Skill.PLACE -> places(id, skill, PlaceFamily.TABLE, "Écoute bien le petit mot : sur, sous, à côté.")
        Skill.LEFT_RIGHT -> places(id, skill, PlaceFamily.SIDES, "Lève ta main gauche, puis ta main droite.")
        Skill.PATH -> look(id, skill, "Chaque flèche fait avancer le pion d'une case.", Face.Board(Cell(0, 0), Cell(1, 1)) to "Le pion veut aller à la maison.", Face.Arrows(listOf(Heading.RIGHT, Heading.DOWN)) to "Il va à droite, puis en bas.")
        Skill.LANDSCAPE -> look(id, skill, "Autour de nous, les paysages changent.", *Landscape.entries.map { Face.Land(it) to it.explained }.toTypedArray())

        Skill.ANIMALS -> photos(id, skill, listOf("poule", "poisson", "vache"), listOf("La poule a des plumes.", "Le poisson a des écailles.", "La vache a des poils."), "Chaque animal est fait pour vivre à sa façon.")
        Skill.PLANTS -> look(id, skill, "Une plante est vivante : elle boit et elle grandit.", *PlantPart.entries.filter { !young || !it.later }.map { Face.Plant(it) to it.explained }.toTypedArray())
        Skill.BODY -> photos(id, skill, listOf("main", "jambe", "ventre"), listOf("la main", "la jambe", "le ventre"), "Montre-les sur toi !")
        Skill.SENSES -> photos(id, skill, listOf("oreille", "nez", "langue", "main"), listOf("L'oreille entend.", "Le nez sent les odeurs.", "La langue goûte.", "La main touche."), "Et avec les yeux, tu vois !")
        Skill.HEALTH -> photos(id, skill, listOf("dent", "main", "lit"), listOf("On se brosse les dents.", "On se lave les mains.", "On dort bien."), "C'est comme cela qu'on prend soin de soi.")
        Skill.THINGS -> listOf("stylo" to "Le stylo sert à écrire.", "brosse" to "La brosse sert à se coiffer.", if (setup.youngest) "lit" to "Le lit sert à dormir." else "regle" to "La règle sert à mesurer.")
            .let { things -> photos(id, skill, things.map { it.first }, things.map { it.second }, "Chaque objet sert à quelque chose.") }
        Skill.MATTER -> photos(id, skill, listOf("chaise", "pull", "livre"), listOf("La chaise est en bois.", "Le pull est en laine.", "Le livre est en papier."), "Les objets sont faits de matières différentes.")
        Skill.SAFETY -> photos(id, skill, listOf("four", "rue", "casque"), listOf("Le four brûle : on ne touche pas.", "Dans la rue, on donne la main.", "À vélo, on met un casque."), "Pour rester en sécurité, on demande à un adulte.")
        Skill.COLORS -> photos(id, skill, listOf("rouge", "bleu", "jaune"), listOf("le rouge", "le bleu", "le jaune"), "Cherche ces couleurs autour de toi !")

        Skill.BEAT_SYLLABLES, Skill.TRACE_LINES, Skill.TRACE_LETTER, Skill.WRITE_LETTER, Skill.SYLLABLE, Skill.WRITE_SYLLABLE, Skill.GIVE, Skill.SEATS, Skill.TRACE_DIGIT, Skill.WRITE_NUMBER, Skill.DRAW_SHAPE, Skill.COUNTING, Skill.WEEK, Skill.MONTHS -> null
    }

    private fun look(id: String, skill: Skill, moral: String, vararg cards: Pair<Face, String>) = Exercise.Look(id, skill, cards.map { it.first }, cards.map { it.second }, moral)

    private fun photos(id: String, skill: Skill, wordIds: List<String>, names: List<String>, moral: String) = Exercise.Look(id, skill, wordIds.map { Face.Photo(it) }, names, moral)

    /** « Pan, ta, lon : trois syllabes. » */
    private fun syllables(id: String, skill: Skill, wordIds: List<String>, ending: (String) -> String) = photos(
        id, skill, wordIds, wordIds.map { "${OralWords.syllables(it).joinToString(", ")} : ${ending(it)}" }, "Un mot se coupe en morceaux, et les morceaux réunis refont le mot.",
    )

    private fun places(id: String, skill: Skill, family: PlaceFamily, moral: String) =
        look(id, skill, moral, *Place.entries.filter { it.family == family }.map { Face.BallAt(it) to "La balle est ${it.spoken}." }.toTypedArray())

    private fun letters(id: String, skill: Skill, writing: Writing, moral: String) =
        look(id, skill, moral, *lettersOfName(setup.firstName).ifEmpty { listOf("a", "i", "o") }.take(3).map { Face.Letter(it, writing) to nameOf(it) }.toTypedArray())

    private fun group(count: Int) = Face.Group(count, Countable.APPLE, Spread.ROWS)

    private companion object {
        val LOOK_THEMES = listOf(listOf("pomme", "banane", "fraise", "pain"), listOf("robe", "pull", "chapeau", "manteau"), listOf("girafe", "ours", "zebre", "koala"))
        val WRITING_NAMES = mapOf(Writing.CAPITAL to "en capitale", Writing.SCRIPT to "en script", Writing.CURSIVE to "en cursive")
    }
}

/** « Deux syllabes ». */
internal fun syllableAmount(wordId: String): String = when (OralWords.count(wordId)) {
    1 -> "une syllabe"
    2 -> "deux syllabes"
    else -> "trois syllabes"
}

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

        Skill.SENTENCE -> look(
            id, skill, "Il, c'est lui. Elle, c'est elle. Ils, c'est quand on est plusieurs.",
            seen("garcon") to "Il joue.", seen("fille") to "Elle joue.", Face.Crowd(listOf("garcon", "fille")) to "Ils jouent ensemble.",
        )
        Skill.SYNONYMS -> photos(id, skill, listOf("velo", "bateau"), listOf("un vélo, ou une bicyclette", "un bateau, ou un navire"), "Deux mots différents peuvent dire la même chose.")
        Skill.MEANINGS -> look(id, skill, "C'est le même mot, mais ce n'est pas la même chose. Écoute toute la phrase !", drawn(Sketch.MOUSE) to "La souris grignote du fromage.", drawn(Sketch.COMPUTER_MOUSE) to "On clique avec la souris.")
        Skill.WORD_FAMILY -> photos(id, skill, listOf("fromage", "camion"), listOf("fromage : on l'achète à la fromagerie", "camion : le camionneur le conduit"), "Dans un mot nouveau, on entend parfois un mot que l'on connaît.")
        Skill.CHARACTERS -> look(id, skill, "On les retrouve dans beaucoup de contes.", drawn(Sketch.WOLF) to "le loup, très méchant", drawn(Sketch.WITCH) to "la sorcière, sur son balai", drawn(Sketch.PRINCESS) to "la princesse, dans son château")
        Skill.OPPOSITES -> look(id, skill, "Plein et vide sont des contraires.", drawn(Sketch.GLASS_FULL) to "Le verre est plein.", drawn(Sketch.GLASS_EMPTY) to "Le verre est vide.")

        Skill.NUANCE -> Noise.CONTRASTS.random(setup.rng).toList().let { heard ->
            Exercise.Look(id, skill, heard.map { it.face }, heard.map { "${it.told}." }, "Touche les cartes, et compare les deux sons !", heard)
        }
        Skill.LOCATE_SOUND -> look(id, skill, "Mou, ton : on entend « ou » dans le premier morceau.", seen("mouton") to "mouton", Face.SoundPlace(2, 0) to "« ou » est au début.")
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
            *Writing.entries.map { Face.Letter("a", it) to WRITING_NAMES.getValue(it) }.toTypedArray(),
        )
        Skill.WRITINGS -> look(id, skill, "On écrit pour se souvenir, pour raconter ou pour envoyer des nouvelles.", drawn(Sketch.RECIPE) to "une recette, pour cuisiner", drawn(Sketch.LETTER) to "une lettre, pour donner des nouvelles", drawn(Sketch.STORY_BOOK) to "un livre, pour raconter une histoire")
        Skill.SPELL -> (if (young) Writing.CAPITAL else Writing.SCRIPT).let { writing ->
            look(id, skill, "Dans cet ordre-là, les lettres écrivent le mot lit.", *listOf("l", "i", "t").map { Face.Letter(it, writing) to nameOf(it) }.toTypedArray(), seen("lit") to "un lit")
        }
        Skill.ALPHABET -> look(id, skill, "Les lettres ont toujours le même ordre : c'est l'alphabet.", Face.LetterStrip(listOf("a", "b", "c", "d"), missing = -1) to "A, bé, cé, dé.")
        Skill.AGREEMENT -> look(id, skill, "Quand il y en a plusieurs, on écrit un s à la fin.", Face.Written("la pomme") to "la pomme", Face.Written("les pommes") to "les pommes")
        Skill.READ_SENTENCE -> look(id, skill, "On lit les mots l'un après l'autre, jusqu'au point.", Face.Written("Mamie a la rame.") to "Mamie a la rame.", Face.Crowd(listOf("mamie", "rame")) to "mamie, et la rame")
        Skill.ORDER_SENTENCE -> look(id, skill, "Le mot qui a une majuscule est le premier. Le mot suivi d'un point est le dernier.", Face.Written("Ali") to "Ali", Face.Written("a") to "a", Face.Written("ri.") to "ri")
        Skill.PUNCTUATION -> look(id, skill, "Une phrase commence par une majuscule, et finit par un point.", Face.Written("Lola a lu.") to "Lola a lu.")
        Skill.WORD -> look(id, skill, "Quand on sait lire les lettres, on peut lire le mot.", Face.Label("lama") to "lama", Face.Photo("lama") to "un lama")
        Skill.WRITE_WORD -> look(id, skill, "La, ma : lama. Pour écrire un mot, on met ses syllabes dans l'ordre.", Face.Label("la") to "la", Face.Label("ma") to "ma", Face.Photo("lama") to "un lama")

        Skill.QUANTITY -> look(id, skill, "Un, et encore un, cela fait deux. Et encore un, cela fait trois.", *(1..3).map { group(it) to Countable.APPLE.amount(it) }.toTypedArray())
        Skill.SAME_QUANTITY -> look(id, skill, "Trois pommes et trois poires : il y en a autant.", group(3) to "trois pommes", Face.Group(3, Countable.PEAR, Spread.ROWS) to "trois poires")
        Skill.COMPARE -> look(id, skill, "Cinq pommes, c'est plus que deux pommes.", group(5) to "cinq pommes", group(2) to "deux pommes")
        Skill.DIGIT -> look(id, skill, "Avec des chiffres, on écrit les nombres.", *(1..3).map { Face.Digit(it) to numberWord(it) }.toTypedArray())
        Skill.ONE_MORE -> look(id, skill, "Avec une pomme de plus, deux devient trois.", group(2) to "deux pommes", group(3) to "trois pommes")
        Skill.DECOMPOSE -> look(
            id, skill, "Deux billes, et une cachée, cela fait trois billes.",
            Face.Group(3, Countable.MARBLE, Spread.ROWS) to "Voici trois billes.", Face.HiddenBox(Countable.MARBLE, 2, cup = setup.youngest) to if (setup.youngest) "J'en cache une sous le gobelet." else "J'en cache une dans la boîte.",
        )
        Skill.CALCULATE -> look(id, skill, "Ajouter, c'est en mettre plus. Enlever, c'est en avoir moins.", Face.Group(3, Countable.APPLE, Spread.ROWS, added = 1) to "Trois pommes, et encore une : quatre pommes.", Face.Group(3, Countable.APPLE, Spread.ROWS, removed = 1) to "Trois pommes, j'en enlève une : deux pommes.")
        Skill.SHARE -> look(id, skill, "Partager, c'est donner autant à chacun.", Face.Shares(Countable.APPLE, listOf(2, 2)) to "Deux et deux : c'est juste.", Face.Shares(Countable.APPLE, listOf(3, 1)) to "Trois et un : ce n'est pas juste.")
        Skill.NUMBER_LINE -> look(id, skill, "Après deux, il y a trois.", Face.NumberStrip(listOf(1, 2, 3), missing = -1) to "un, deux, trois")
        Skill.RANK -> look(id, skill, "On compte à partir du drapeau.", Face.Queue(listOf("chien", "lapin", "vache")) to "Le premier, c'est le chien. Le deuxième, c'est le lapin. Le troisième, c'est la vache.")
        Skill.MOVE -> look(id, skill, "Avancer d'une case, c'est aller sur la case d'après.", Face.Track(6, 2) to "Le pion est sur la case deux.", Face.Track(6, 3) to "Il avance d'une case : le voilà sur la case trois.")

        Skill.PROBLEM -> look(id, skill, "Quand on en ajoute, il y en a plus.", group(2) to "Zoé a deux pommes.", Face.Group(2, Countable.APPLE, Spread.ROWS, added = 1) to "Elle en ajoute une : cela fait trois pommes.")
        Skill.GROUPS -> look(id, skill, "Deux assiettes de deux pommes, cela fait quatre pommes.", Face.Shares(Countable.APPLE, listOf(2, 2)) to "Deux assiettes, et deux pommes dans chaque assiette.")
        Skill.DOUBLES -> look(id, skill, "Le double, c'est deux fois le même nombre.", *(1..3).map { Face.Dice(listOf(it, it)) to "${numberWord(it)} et ${numberWord(it)}, cela fait ${numberWord(it * 2)}" }.toTypedArray())
        Skill.COMPARE_NUMBERS -> look(id, skill, "Le nombre qui vient après, quand on compte, est le plus grand.", Face.Digit(5) to "cinq", Face.Digit(8) to "Huit est plus grand que cinq.")
        Skill.TENS -> look(id, skill, "Vingt-trois, c'est deux dizaines et trois unités.", Face.Tens(1, 0) to "une dizaine : dix cubes", Face.Tens(0, 1) to "une unité : un seul cube", Face.Tens(2, 3) to "vingt-trois cubes")
        Skill.NUMBER_WORDS -> look(id, skill, "Un nombre s'écrit en chiffres ou en lettres.", *(1..3).map { Face.Written(numberWord(it)) to numberWord(it) }.toTypedArray())
        Skill.TABLES -> look(
            id, skill, "Le signe plus ajoute. Le signe moins enlève. Le signe égal montre le résultat.",
            Face.LetterStrip(listOf("2", "+", "1", "=", "3"), missing = -1) to "Deux plus un égale trois.", Face.LetterStrip(listOf("3", "−", "1", "=", "2"), missing = -1) to "Trois moins un égale deux.",
        )
        Skill.MONEY -> look(id, skill, "Pour payer, on ajoute les pièces et les billets.", Face.Euros(listOf(1)) to "un euro", Face.Euros(listOf(2)) to "deux euros", Face.Euros(listOf(5)) to "cinq euros", Face.Euros(listOf(10)) to "dix euros")

        Skill.SOLIDS -> if (setup.level == SchoolLevel.CP) {
            look(
                id, skill, "Le cube et le pavé ont des faces plates. La boule roule.",
                drawn(Sketch.SOLID_CUBE) to "un cube", drawn(Sketch.SOLID_BOX) to "un pavé", drawn(Sketch.SOLID_SPHERE) to "une boule", drawn(Sketch.SOLID_CYLINDER) to "un cylindre",
            )
        } else {
            look(id, skill, "La balle roule de tous les côtés. Le dé, lui, reste posé sur une face.", drawn(Sketch.DIE) to "Le dé est un cube.", Face.Ball to "La balle est une boule.", drawn(Sketch.CAN) to "La boîte de conserve est un cylindre.")
        }
        Skill.CORNERS -> look(id, skill, "Un sommet, c'est un coin. Un côté va d'un sommet à l'autre.", Face.Figure(Form.TRIANGLE, Hue.RED) to "Trois côtés, trois sommets.", Face.Figure(Form.SQUARE, Hue.BLUE) to "Quatre côtés, quatre sommets.")
        Skill.MEASURE -> look(id, skill, "On pose le crayon sur le zéro, et on lit le nombre au bout.", Face.Ruler(5) to "Ce crayon mesure cinq centimètres.")
        Skill.DATA -> listOf(Countable.APPLE, Countable.PEAR, Countable.BANANA).let { things ->
            look(id, skill, "Le tableau et le graphique disent la même chose.", Face.Chart(things, listOf(4, 2, 3), bars = false) to "Quatre enfants ont choisi la pomme.", Face.Chart(things, listOf(4, 2, 3), bars = true) to "La barre de la pomme monte jusqu'à quatre.")
        }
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
        Skill.DAY_MOMENTS -> look(id, skill, "Et après le soir vient la nuit.", *listOf(Moment.MORNING, Moment.NOON, Moment.EVENING).map { Face.Scene(it) to it.explained }.toTypedArray())
        Skill.CALENDAR -> look(id, skill, "Hier est déjà passé. Demain n'est pas encore là.", dayPage(0) to "Hier, c'était lundi.", dayPage(1) to "Aujourd'hui, c'est mardi.", dayPage(2) to "Demain, ce sera mercredi.")
        Skill.DURATION -> look(id, skill, "Certaines choses durent longtemps, et d'autres non.", seen("lit") to "Dormir, c'est long.", seen("nez") to "Éternuer, c'est très court.", drawn(Sketch.HOURGLASS) to "Le sablier mesure le temps qui passe.")
        Skill.PAST -> look(id, skill, "Autrefois, on ne vivait pas comme aujourd'hui.", drawn(Sketch.CARRIAGE) to "Autrefois, on voyageait en carrosse.", seen("voiture") to "Aujourd'hui, on voyage en voiture.")
        Skill.CLOCK -> look(id, skill, "Quand la grande aiguille est sur le douze, la petite montre l'heure.", *listOf(1, 3, 6).map { Face.Clock(it) to "Il est ${hourWord(it)}." }.toTypedArray())
        Skill.TOWN -> if (setup.youngest) {
            look(id, skill, "Dans l'école, chaque endroit sert à quelque chose.", seen("lit") to "Au dortoir, on se repose.", drawn(Sketch.CANTEEN) to "À la cantine, on mange.", Face.Ball to "Dans la cour, on joue.")
        } else look(id, skill, "Regarde bien les bâtiments de ton quartier !", drawn(Sketch.SCHOOL) to "l'école", drawn(Sketch.BAKERY) to "la boulangerie", drawn(Sketch.PHARMACY) to "la pharmacie, avec sa croix verte")
        Skill.PLAN -> look(id, skill, "Sur un plan, on voit tout d'en haut, comme un oiseau.", seen("table") to "une table", drawn(Sketch.TABLE_FROM_ABOVE) to "la même table, vue d'en haut")
        Skill.GLOBE -> look(id, skill, "Sur la carte du monde, on voit les mers et les continents.", drawn(Sketch.EARTH) to "La Terre est une boule.", Face.World(Continent.EUROPE) to "Voici l'Europe.", Face.Flag(Country.FRANCE) to "La France est en Europe.")
        Skill.PLACE -> places(id, skill, PlaceFamily.TABLE, "Écoute bien le petit mot : sur, sous, à côté.")
        Skill.LEFT_RIGHT -> places(id, skill, PlaceFamily.SIDES, "Lève ta main gauche, puis ta main droite.")
        Skill.PATH -> look(id, skill, "Chaque flèche fait avancer le pion d'une case.", Face.Board(Cell(0, 0), Cell(1, 1)) to "Le pion veut aller à la maison.", Face.Arrows(listOf(Heading.RIGHT, Heading.DOWN)) to "Il va à droite, puis en bas.")
        Skill.LANDSCAPE -> look(id, skill, "Autour de nous, les paysages changent.", *Landscape.entries.map { Face.Land(it) to it.explained }.toTypedArray())

        Skill.ANIMALS -> photos(id, skill, listOf("poule", "poisson", "vache"), listOf("La poule a des plumes.", "Le poisson a des écailles.", "La vache a des poils."), "Chaque animal est fait pour vivre à sa façon.")
        Skill.YOUNG_ANIMALS -> look(id, skill, "Le petit, la maman et le papa ont chacun leur nom.", drawn(Sketch.CHICK) to "le poussin", seen("poule") to "la poule, sa maman", drawn(Sketch.ROOSTER) to "le coq, son papa")
        Skill.ANIMAL_LIFE -> look(id, skill, "Chaque animal a sa façon de vivre.", seen("vache") to "La vache mange de l'herbe.", seen("chat") to "Le chat chasse la souris.", drawn(Sketch.SNAIL) to "L'escargot rampe.")
        Skill.LIFE_CYCLE, Skill.MAKING -> Tale.of(skill).first().let { tale -> look(id, skill, tale.told, *tale.steps.mapIndexed { rank, name -> Face.Step(tale, rank) to name }.toTypedArray()) }
        Skill.LIVING -> photos(id, skill, listOf("chat", "sapin", "rocher"), listOf("Le chat est vivant.", "Le sapin est vivant.", "Le rocher n'est pas vivant."), "Ce qui est vivant naît, grandit et meurt.")
        Skill.JOINTS -> look(id, skill, "Plie-les pour les sentir bouger !", *listOf(Joint.KNEE, Joint.ELBOW, Joint.SHOULDER).map { Face.JointAt(it) to it.explained }.toTypedArray())
        Skill.FOOD -> look(id, skill, "Presque tout ce que l'on mange vient des plantes ou des animaux.", drawn(Sketch.WHEAT) to "Le blé donne la farine.", seen("vache") to "La vache donne le lait.", seen("poule") to "La poule donne les œufs.")
        Skill.TOOLS -> look(id, skill, "Chaque outil a son travail.", drawn(Sketch.SCISSORS) to "Les ciseaux coupent.", drawn(Sketch.WATERING_CAN) to "L'arrosoir arrose.", drawn(Sketch.PAINTBRUSH) to "Le pinceau peint.")
        Skill.WATER -> look(id, skill, "C'est toujours de l'eau.", drawn(Sketch.ICE_CUBE) to "Quand il fait très froid, l'eau devient de la glace.", drawn(Sketch.PUDDLE) to "Quand il fait plus chaud, la glace fond.")
        Skill.EXPERIMENTS -> look(id, skill, "Pour savoir, on essaie !", drawn(Sketch.MAGNET) to "L'aimant attire le fer.", drawn(Sketch.CORK) to "Le bouchon flotte.", drawn(Sketch.SUGAR) to "Le sucre se dissout dans l'eau.")
        Skill.ENVIRONMENT -> look(id, skill, "On prend soin de la nature.", drawn(Sketch.TAP_OFF) to "On ferme le robinet.", drawn(Sketch.LAMP_OFF) to "On éteint la lampe.", drawn(Sketch.BIN) to "On jette à la poubelle.")
        Skill.RULES -> look(id, skill, "Les règles aident à bien vivre tous ensemble.", drawn(Sketch.RAISED_HAND) to "On lève la main pour parler.", drawn(Sketch.YES) to "Prêter, c'est bien.", drawn(Sketch.NO) to "Pousser, ce n'est pas bien.")
        Skill.PICTURES -> look(id, skill, "Les peintres peignent des gens, des endroits et des objets.", Face.Framed(seen("mamie")) to "un portrait : une personne", Face.Framed(Face.Land(Landscape.MOUNTAIN)) to "un paysage : un endroit", Face.Framed(seen("poire")) to "une nature morte : des objets ou des fruits")
        Skill.FRANCE -> look(id, skill, "Ce sont des symboles de la France.", drawn(Sketch.ANTHEM) to "La Marseillaise", Face.Flag(Country.FRANCE) to "le drapeau bleu, blanc, rouge").copy(noises = listOf(Noise.MARSEILLAISE))
        Skill.PLANTS -> look(id, skill, "Une plante est vivante : elle boit et elle grandit.", *PlantPart.entries.filter { !it.ofTree }.map { Face.Plant(it) to it.explained }.toTypedArray())
        Skill.BODY -> photos(id, skill, listOf("main", "jambe", "ventre"), listOf("la main", "la jambe", "le ventre"), "Montre-les sur toi !")
        Skill.SENSES -> look(
            id, skill, "Et avec toute la peau, tu sens si c'est doux, chaud ou froid !",
            drawn(Sketch.EYES) to "Les yeux voient.", seen("oreille") to "L'oreille entend.", seen("nez") to "Le nez sent les odeurs.", seen("langue") to "La langue goûte.",
        )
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

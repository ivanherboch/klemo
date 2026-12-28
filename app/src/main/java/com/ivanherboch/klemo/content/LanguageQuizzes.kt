package com.ivanherboch.klemo.content

private val MS = SchoolLevel.MOYENNE
private val GS = SchoolLevel.GRANDE

/** « Segmenter l'oral en mots » : aucune élision, pour que chaque mot se détache. */
private fun howManyWords(sentence: String, count: Int) = Quiz(
    Skill.SENTENCE, "Écoute : $sentence Combien de mots est-ce que tu entends ?", Face.Group(count), "${sentence.dropLast(1).split(" ").joinToString(", ").lowercase().capitalized()} : cela fait ${numberWord(count)} mots.",
    listOf(count - 1, count + 1, count + 2).filter { it > 1 }.map { Face.Group(it) }, from = GS,
)

/** « Identifier les noms, les verbes, les adjectifs » dans [sentence] : le mot juste, puis ce à quoi on le reconnaît. */
private fun whichWord(sentence: String, kind: String, sign: String, right: String, vararg wrong: String) = Quiz(
    Skill.SENTENCE, "$sentence ${kind.capitalized()} $sign. Quel mot est $kind ?", Face.Written(right), "« ${right.capitalized()} » : c'est $kind.", wrong.map { Face.Written(it) }, from = SchoolLevel.CP,
    names = listOf(right) + wrong,
)

private fun verb(sentence: String, who: String, right: String, vararg wrong: String) = whichWord(sentence, "le verbe", "dit ce que fait $who", right, *wrong)
private fun adjective(sentence: String, who: String, right: String, vararg wrong: String) = whichWord(sentence, "l'adjectif", "dit comment est $who", right, *wrong)
private fun noun(sentence: String, right: String, vararg wrong: String) = whichWord(sentence, "le nom", "sert à nommer un animal, une chose ou une personne", right, *wrong)

/** « Il », « elle », « ils » ; « ne… pas » ; ce qui va se passer et ce qui est déjà fait ; puis « parce que », « si », « avant de ». */
private val SENTENCES = listOf(
    Quiz(Skill.SENTENCE, "Elle joue. Qui est-ce qui joue ?", seen("fille"), "Elle joue : c'est la fille.", listOf(seen("garcon"), Face.Crowd(listOf("garcon", "fille")))),
    Quiz(Skill.SENTENCE, "Il chante. Qui est-ce qui chante ?", seen("garcon"), "Il chante : c'est le garçon.", listOf(seen("fille"), Face.Crowd(listOf("garcon", "fille")))),
    Quiz(Skill.SENTENCE, "Ils jouent tous les deux. Qui est-ce qui joue ?", Face.Crowd(listOf("garcon", "fille")), "Ils jouent tous les deux : le garçon et la fille.", seen("garcon", "fille")),
    Quiz(Skill.SENTENCE, "Le chat et le chien dorment ensemble. Où sont-ils ?", Face.Crowd(listOf("chat", "chien")), "Ils sont ensemble : le chat et le chien.", seen("chat", "chien")),
    Quiz(Skill.SENTENCE, "La balle n'est pas sous la table. Où est-elle ?", Face.BallAt(Place.ON), "Elle n'est pas dessous : elle est sur la table.", listOf(Face.BallAt(Place.UNDER)), from = GS),
    Quiz(Skill.SENTENCE, "Tom a mangé sa pomme. Laquelle est-ce ?", Face.Step(Tale.APPLE, 2), "Tom a mangé sa pomme : il reste le trognon.", listOf(Face.Step(Tale.APPLE, 0), Face.Step(Tale.APPLE, 1))),
    Quiz(Skill.SENTENCE, "Tom va manger sa pomme. Laquelle est-ce ?", Face.Step(Tale.APPLE, 0), "Tom va la manger : sa pomme est encore entière.", listOf(Face.Step(Tale.APPLE, 2), Face.Step(Tale.APPLE, 1))),
    Quiz(Skill.SENTENCE, "Zoé a fini son bonhomme de neige. Lequel est-ce ?", Face.Step(Tale.SNOWMAN, 2), "Il est fini : il a sa tête, son chapeau et son écharpe.", listOf(Face.Step(Tale.SNOWMAN, 0), Face.Step(Tale.SNOWMAN, 1))),
    Quiz(Skill.SENTENCE, "Zoé commence son bonhomme de neige. Lequel est-ce ?", Face.Step(Tale.SNOWMAN, 0), "Elle commence : il y a seulement une boule.", listOf(Face.Step(Tale.SNOWMAN, 2), Face.Step(Tale.SNOWMAN, 1))),
    Quiz(Skill.SENTENCE, "Le bébé dort dans son lit. Qui est-ce qui dort ?", seen("bebe"), "C'est le bébé qui dort.", seen("papa", "chat")),
    Quiz(Skill.SENTENCE, "La vache et le mouton mangent de l'herbe. Qu'est-ce qu'ils mangent ?", seen("herbe"), "Ils mangent de l'herbe, tous les deux.", seen("pain", "pomme")),
    Quiz(Skill.SENTENCE, "Lina met ses bottes, parce qu'il pleut. Qu'est-ce qu'elle met ?", seen("botte"), "Elle met ses bottes, parce qu'il pleut.", seen("gant", "bonnet")),
    Quiz(Skill.SENTENCE, "Tom a perdu son bonnet. Qu'est-ce qu'il cherche ?", seen("bonnet"), "Il cherche son bonnet : il l'a perdu.", seen("chaussette", "livre")),

    Quiz(Skill.SENTENCE, "Papa met son manteau parce qu'il fait froid. Quel temps fait-il dehors ?", Face.Scene(Moment.WINTER), "Il fait froid : c'est pour cela que papa met son manteau.", listOf(Face.Scene(Moment.SUMMER)), from = MS),
    Quiz(Skill.SENTENCE, "Lina ouvre son parapluie parce qu'il pleut. Qu'est-ce qui tombe du ciel ?", drawn(Sketch.RAIN), "C'est la pluie : Lina ouvre son parapluie.", seen("neige", "feuille"), from = MS),
    Quiz(Skill.SENTENCE, "C'est le chien qui a mangé le pain. Qui est-ce qui a mangé ?", seen("chien"), "C'est le chien qui a mangé le pain.", seen("chat", "poule"), from = MS),
    Quiz(Skill.SENTENCE, "La bougie a brûlé toute la nuit. Comment est-elle maintenant ?", Face.Step(Tale.CANDLE, 2), "Elle était grande. Maintenant, elle est toute petite.", listOf(Face.Step(Tale.CANDLE, 0)), from = MS),
    Quiz(Skill.SENTENCE, "Si j'étais cet animal, je nagerais dans la mer. Qui est-ce que je serais ?", seen("poisson"), "Je serais un poisson, et je nagerais dans la mer.", seen("vache", "chat", "cheval"), from = MS),

    Quiz(Skill.SENTENCE, "Mamie tricote un bonnet pour que Tom n'ait pas froid. Pour qui est le bonnet ?", seen("garcon"), "Le bonnet est pour Tom : il n'aura pas froid.", seen("mamie", "bebe"), from = GS),
    Quiz(Skill.SENTENCE, "La maison où dort le chien s'appelle une niche. Où est-ce que le chien dort ?", drawn(Sketch.KENNEL), "La niche, c'est la maison où dort le chien.", drawn(Sketch.NEST, Sketch.HIVE), from = GS),
    Quiz(Skill.SENTENCE, "Zoé saute comme un lapin. Quel animal est-ce qu'elle imite ?", seen("lapin"), "Elle saute comme un lapin : c'est le lapin qu'elle imite.", seen("chat", "vache"), from = GS),
    Quiz(Skill.SENTENCE, "S'il pleut, nous prendrons le bus. S'il fait beau, nous irons à vélo. Aujourd'hui, il pleut. Qu'est-ce que nous prenons ?", seen("bus"), "Il pleut : nous prenons le bus.", seen("velo", "train"), from = GS),
    Quiz(Skill.SENTENCE, "Quand il fera nuit, nous verrons les étoiles. Il ne fait pas encore nuit. Qu'est-ce que nous voyons ?", seen("soleil"), "Il fait encore jour : nous voyons le soleil.", seen("etoile", "lune"), from = GS),
    Quiz(
        Skill.SENTENCE, "Avant de monter dans le train, Lina achète un livre. Qu'est-ce qu'elle fait en premier ?", seen("livre"), "Elle achète d'abord un livre. Ensuite, elle monte dans le train.", listOf(seen("train")),
        from = GS, names = listOf("Elle achète un livre.", "Elle monte dans le train."),
    ),
    Quiz(Skill.SENTENCE, "Lina appelle papa. Il arrive en courant. Qui est-ce qui court ?", seen("papa"), "Il, c'est papa : c'est lui qui court.", seen("fille", "bebe"), from = GS),
    Quiz(Skill.SENTENCE, "Papi lit une histoire à Lina. Elle s'endort. Qui est-ce qui dort ?", seen("fille"), "Elle, c'est Lina : c'est elle qui dort.", seen("papi", "garcon"), from = GS),
    howManyWords("Papa dort.", 2),
    howManyWords("Le chat dort.", 3),
    howManyWords("Papa lit un livre.", 4),
    howManyWords("Le lapin mange une carotte.", 5),
    verb("Le chat noir dort.", "le chat", "dort", "chat", "noir"),
    verb("La petite fille saute.", "la fille", "saute", "petite", "fille"),
    verb("Le lapin blanc mange.", "le lapin", "mange", "lapin", "blanc"),
    verb("Le gros bébé rit.", "le bébé", "rit", "gros", "bébé"),
    verb("La fusée rouge vole.", "la fusée", "vole", "fusée", "rouge"),
    adjective("Le chat noir dort.", "le chat", "noir", "dort", "chat"),
    adjective("Le camion rouge roule.", "le camion", "rouge", "camion", "roule"),
    adjective("La grande girafe marche.", "la girafe", "grande", "girafe", "marche"),
    adjective("La neige froide tombe.", "la neige", "froide", "neige", "tombe"),
    adjective("Le petit garçon joue.", "le garçon", "petit", "garçon", "joue"),
    noun("Le vélo bleu roule.", "vélo", "bleu", "roule"),
    noun("La lune ronde brille.", "lune", "ronde", "brille"),
    noun("La poule rousse chante.", "poule", "rousse", "chante"),
    noun("Le grand sapin pousse.", "sapin", "grand", "pousse"),
    Quiz(
        Skill.SENTENCE, "Quel mot est un nom ? Un nom, cela sert à nommer un animal, une chose ou une personne. Lequel est-ce ?", Face.Written("lapin"), "Lapin est un nom : c'est le nom d'un animal.", listOf(Face.Written("sauter"), Face.Written("rapide")), from = SchoolLevel.CP,
        names = listOf("lapin", "sauter", "rapide"),
    ),
    Quiz(Skill.SENTENCE, "Le chat ne dort plus, mais le lapin dort encore. Qui est-ce qui dort ?", seen("lapin"), "Le lapin dort encore. Le chat, lui, est réveillé.", listOf(seen("chat")), from = GS),
)

private fun sameThing(question: String, right: Face, answer: String, wrong: List<Face>, from: SchoolLevel = MS) = Quiz(Skill.SYNONYMS, question, right, answer, wrong, from = from)

private val SYNONYMS = listOf(
    sameThing("Où est la bicyclette ?", seen("velo"), "Une bicyclette, c'est un vélo : les deux mots veulent dire la même chose.", seen("voiture", "train")),
    sameThing("Où est l'automobile ?", seen("voiture"), "Une automobile, c'est une voiture : les deux mots veulent dire la même chose.", seen("velo", "avion")),
    sameThing("Où est le navire ?", seen("bateau"), "Un navire, c'est un grand bateau.", seen("camion", "avion")),
    sameThing("Où est l'autocar ?", seen("bus"), "Un autocar, c'est comme un bus : il transporte beaucoup de monde.", seen("moto", "bateau")),
    sameThing("Où est le cartable ?", seen("sac"), "Un cartable, c'est un sac pour l'école.", seen("chapeau", "gomme")),
    sameThing("Qui est content ?", Face.Mood(Emotion.JOY), "Content ou joyeux, c'est la même chose.", listOf(Face.Mood(Emotion.SADNESS), Face.Mood(Emotion.ANGER))),
    sameThing("Qui est furieux ?", Face.Mood(Emotion.ANGER), "Furieux, cela veut dire très en colère.", listOf(Face.Mood(Emotion.JOY), Face.Mood(Emotion.SADNESS))),
    sameThing("Qui est malheureux ?", Face.Mood(Emotion.SADNESS), "Malheureux ou très triste, c'est la même chose.", listOf(Face.Mood(Emotion.JOY), Face.Mood(Emotion.ANGER))),
    sameThing("Où est le logis du chien ?", drawn(Sketch.KENNEL), "Un logis, c'est une maison : celle du chien s'appelle une niche.", drawn(Sketch.NEST, Sketch.HIVE)),
    sameThing("Où est le poupon ?", seen("bebe"), "Un poupon, c'est un bébé.", seen("papi", "garcon")),
    sameThing("Où est la demeure de Tom ?", seen("maison"), "Une demeure, c'est une maison où l'on habite.", seen("camion", "sapin"), GS),
    sameThing("Où est le chandail ?", seen("pull"), "Un chandail, c'est un pull bien chaud.", seen("jupe", "chapeau"), GS),
    sameThing("Où est le sofa ?", seen("canape"), "Un sofa, c'est un canapé.", seen("lit", "table"), GS),
    sameThing("Qui est effrayé ?", Face.Mood(Emotion.FEAR), "Effrayé, cela veut dire qu'il a très peur.", listOf(Face.Mood(Emotion.JOY), Face.Mood(Emotion.ANGER)), GS),
)

private fun meaning(question: String, right: Face, answer: String, wrong: Face, from: SchoolLevel = MS, names: List<String> = emptyList()) =
    Quiz(Skill.MEANINGS, question, right, answer, listOf(wrong), from = from, names = names)

/** Un même mot pour deux choses ; puis, en grande section, les expressions qu'il ne faut pas prendre au pied de la lettre. */
private val MEANINGS = listOf(
    meaning("Je mange une glace à la fraise. Où est cette glace ?", drawn(Sketch.ICE_CREAM), "C'est une glace qui se mange. L'autre glace est un miroir.", drawn(Sketch.MIRROR)),
    meaning("Je me regarde dans la glace. Où est cette glace ?", drawn(Sketch.MIRROR), "Cette glace-là, c'est un miroir. L'autre se mange.", drawn(Sketch.ICE_CREAM)),
    meaning("Je dessine sur une feuille. Où est cette feuille ?", drawn(Sketch.PAPER_SHEET), "C'est une feuille de papier. L'autre pousse sur un arbre.", seen("feuille")),
    meaning("Une feuille tombe de l'arbre. Où est cette feuille ?", seen("feuille"), "C'est la feuille d'un arbre. L'autre est en papier.", drawn(Sketch.PAPER_SHEET)),
    meaning("La souris grignote du fromage. Où est cette souris ?", drawn(Sketch.MOUSE), "Cette souris est un animal. L'autre sert à l'ordinateur.", drawn(Sketch.COMPUTER_MOUSE)),
    meaning("Papa clique avec la souris. Où est cette souris ?", drawn(Sketch.COMPUTER_MOUSE), "C'est la souris de l'ordinateur. L'autre est un animal.", drawn(Sketch.MOUSE)),
    meaning("Il manque une pièce au puzzle. Où est cette pièce ?", drawn(Sketch.PUZZLE_PIECE), "C'est une pièce de puzzle. L'autre sert à payer.", drawn(Sketch.COIN)),
    meaning("Je paye le pain avec une pièce. Où est cette pièce ?", drawn(Sketch.COIN), "C'est une pièce de monnaie. L'autre va dans un puzzle.", drawn(Sketch.PUZZLE_PIECE)),
    meaning("Tom se promène dans le bois. Où est ce bois ?", seen("foret"), "Ce bois-là, c'est une petite forêt. L'autre est une bûche.", drawn(Sketch.LOG)),
    meaning("Papa coupe du bois pour la cheminée. Où est ce bois ?", drawn(Sketch.LOG), "Ce bois-là, c'est une bûche. L'autre est une petite forêt.", seen("foret")),

    meaning("Tom a une faim de loup. Qu'est-ce qu'il veut ?", drawn(Sketch.MEAL), "Avoir une faim de loup, c'est avoir très faim.", drawn(Sketch.WOLF), GS, listOf("Il veut beaucoup manger.", "Il veut un loup.")),
    meaning("Lina dévore un livre. Qu'est-ce qu'elle fait ?", seen("livre"), "Dévorer un livre, c'est le lire très vite, parce qu'il est passionnant.", drawn(Sketch.MEAL), GS, listOf("Elle lit.", "Elle mange.")),
    meaning("Il pleut des cordes. Quel temps fait-il ?", drawn(Sketch.RAIN), "Il pleut des cordes, cela veut dire qu'il pleut très fort.", drawn(Sketch.ROPE), GS, listOf("Il pleut très fort.", "Des cordes tombent du ciel.")),
    meaning("Mamie a la main verte. Qu'est-ce qu'elle fait bien ?", drawn(Sketch.PLANT_POT), "Avoir la main verte, c'est savoir bien s'occuper des plantes.", seen("vert"), GS, listOf("Elle fait pousser les plantes.", "Elle peint sa main en vert.")),
    meaning("Sami est rouge de colère. Montre son visage. Lequel est-ce ?", Face.Mood(Emotion.ANGER), "Rouge de colère, cela veut dire très en colère.", Face.Mood(Emotion.JOY), GS),
    meaning("Nour a le cœur gros. Montre son visage. Lequel est-ce ?", Face.Mood(Emotion.SADNESS), "Avoir le cœur gros, c'est être triste.", Face.Mood(Emotion.JOY), GS),
)

private fun derived(question: String, right: String, answer: String, wrong: List<Face>, from: SchoolLevel = MS) = Quiz(Skill.WORD_FAMILY, question, seen(right), answer, wrong, from = from)

/** « La présence d'une lettre muette finale, à l'aide d'un mot de la même famille » : chaton fait entendre le t de chat. */
private fun silentLetter(word: String, relative: String): Quiz {
    val last = word.last().toString()
    return Quiz(
        Skill.WORD_FAMILY, "Quelle lettre est-ce qu'on n'entend pas à la fin de $word ? Écoute $relative. Quelle lettre est-ce ?", Face.Letter(last, Writing.CAPITAL), "C'est la lettre ${nameOf(last)} : on l'entend dans $relative.",
        listOf("t", "d", "s", "l").filter { it != last }.map { Face.Letter(it, Writing.CAPITAL) }, Face.LetterStrip(word.map { it.toString() }, missing = word.lastIndex), from = SchoolLevel.CP,
    )
}

/** Dans un mot nouveau, on entend souvent un mot que l'on connaît. */
private val WORD_FAMILIES = listOf(
    derived("Qu'est-ce qu'on trouve dans une animalerie ?", "lapin", "Dans animalerie, on entend animal : on y trouve des lapins, des chats et des poissons.", seen("livre", "pain")),
    derived("Qu'est-ce que conduit un camionneur ?", "camion", "Dans camionneur, on entend camion : il conduit un camion.", seen("velo", "avion")),
    derived("Qu'est-ce qu'on achète dans une fromagerie ?", "fromage", "Dans fromagerie, on entend fromage.", seen("banane", "livre")),
    derived("Qu'est-ce qu'une maisonnette ?", "maison", "Une maisonnette, c'est une petite maison.", seen("chaussette", "camion")),
    derived("Qu'est-ce qu'un ourson ?", "ours", "Un ourson, c'est un petit ours.", seen("chat", "lapin")),
    derived("Qu'est-ce qu'une fillette ?", "fille", "Une fillette, c'est une petite fille.", seen("garcon", "mamie")),
    derived("Que vend un poissonnier ?", "poisson", "Dans poissonnier, on entend poisson : il vend du poisson.", seen("pomme", "livre")),
    derived("Qu'est-ce qu'on accroche à un portemanteau ?", "manteau", "Dans portemanteau, on entend manteau.", seen("banane", "livre")),
    derived("Qu'est-ce qu'un girafon ?", "girafe", "Dans girafon, on entend girafe : c'est une petite girafe.", seen("vache", "poule")),
    derived("Qu'est-ce qui pousse sur un pommier ?", "pomme", "Dans pommier, on entend pomme : c'est l'arbre des pommes.", seen("fraise", "banane")),
    derived("Qu'est-ce qui pousse sur un bananier ?", "banane", "Dans bananier, on entend banane.", seen("pomme", "citron")),
    derived("Qu'est-ce qui pousse sur un citronnier ?", "citron", "Dans citronnier, on entend citron.", seen("poire", "fraise"), GS),
    derived("Qu'est-ce que soigne un dentiste ?", "dent", "Dans dentiste, on entend dent : il soigne les dents.", seen("oreille", "main"), GS),
    derived("Le jardin est enneigé. Qu'est-ce qui est tombé ?", "neige", "Dans enneigé, on entend neige : la neige est tombée partout.", seen("feuille", "pomme"), GS),
    derived("La journée est ensoleillée. Qu'est-ce qu'on voit dans le ciel ?", "soleil", "Dans ensoleillée, on entend soleil.", seen("lune", "etoile"), GS),
    silentLetter("chat", "chaton"),
    silentLetter("dent", "dentiste"),
    silentLetter("grand", "grandir"),
    silentLetter("bras", "brassard"),
    silentLetter("gros", "grossir"),
)

private fun whoIsIt(question: String, right: Sketch, answer: String, vararg wrong: Sketch) = Quiz(Skill.CHARACTERS, question, drawn(right), answer, wrong.map { drawn(it) })

private val CHARACTERS = listOf(
    whoIsIt("Il a de grandes dents et il souffle sur la maison des trois petits cochons. Qui est-ce ?", Sketch.WOLF, "C'est le loup, le grand méchant des contes.", Sketch.PRINCESS, Sketch.FAIRY),
    whoIsIt("Elle a une baguette magique et elle aide les enfants. Qui est-ce ?", Sketch.FAIRY, "C'est la fée : sa magie est gentille.", Sketch.WITCH, Sketch.WOLF),
    whoIsIt("Elle vole sur un balai et elle prépare des potions. Qui est-ce ?", Sketch.WITCH, "C'est la sorcière, avec son chapeau pointu.", Sketch.FAIRY, Sketch.PRINCESS),
    whoIsIt("Elle habite dans un château et elle porte une couronne. Qui est-ce ?", Sketch.PRINCESS, "C'est la princesse.", Sketch.WITCH, Sketch.FOX),
    whoIsIt("C'est un géant qui a toujours très faim. Qui est-ce ?", Sketch.OGRE, "C'est l'ogre, le géant qui dévore tout.", Sketch.FAIRY, Sketch.FOX),
    whoIsIt("Il est roux et très rusé : il joue des tours aux autres animaux. Qui est-ce ?", Sketch.FOX, "C'est le renard, le plus rusé de tous.", Sketch.WOLF, Sketch.OGRE),
    whoIsIt("Il crache du feu et il garde un trésor. Qui est-ce ?", Sketch.DRAGON, "C'est le dragon.", Sketch.FOX, Sketch.PRINCESS),
)

private fun opposite(told: String, stage: Face, right: Face, answer: String, vararg wrong: Face) = Quiz(Skill.OPPOSITES, "$told Où est le contraire ?", right, answer, wrong.toList(), stage)

private val OPPOSITES = listOf(
    opposite("Le verre est plein.", drawn(Sketch.GLASS_FULL), drawn(Sketch.GLASS_EMPTY), "Le contraire de plein, c'est vide.", drawn(Sketch.DOOR_OPEN), drawn(Sketch.LAMP_ON)),
    opposite("La porte est ouverte.", drawn(Sketch.DOOR_OPEN), drawn(Sketch.DOOR_SHUT), "Le contraire d'ouvert, c'est fermé.", drawn(Sketch.GLASS_FULL), drawn(Sketch.LAMP_ON)),
    opposite("La lampe est allumée.", drawn(Sketch.LAMP_ON), drawn(Sketch.LAMP_OFF), "Le contraire d'allumé, c'est éteint.", drawn(Sketch.DOOR_SHUT), drawn(Sketch.GLASS_FULL)),
    opposite("Le maillot est propre.", drawn(Sketch.SHIRT_CLEAN), drawn(Sketch.SHIRT_DIRTY), "Le contraire de propre, c'est sale.", drawn(Sketch.GLASS_EMPTY), drawn(Sketch.DOOR_SHUT)),
    opposite("Il fait jour.", Face.Scene(Moment.DAY), Face.Scene(Moment.NIGHT), "Le contraire du jour, c'est la nuit.", Face.Scene(Moment.SPRING), Face.Scene(Moment.AUTUMN)),
    opposite("Il est joyeux.", Face.Mood(Emotion.JOY), Face.Mood(Emotion.SADNESS), "Le contraire de joyeux, c'est triste.", Face.Mood(Emotion.SURPRISE), Face.Mood(Emotion.DISGUST)),
    opposite("La balle est en haut.", Face.BallAt(Place.HIGH), Face.BallAt(Place.LOW), "Le contraire de haut, c'est bas.", Face.BallAt(Place.ON), Face.BallAt(Place.NEAR)),
    opposite("La balle est loin.", Face.BallAt(Place.FAR), Face.BallAt(Place.NEAR), "Le contraire de loin, c'est près.", Face.BallAt(Place.HIGH), Face.BallAt(Place.ON)),
    opposite("L'escargot est lent.", drawn(Sketch.SNAIL), seen("fusee"), "La fusée est rapide : c'est le contraire de lent.", drawn(Sketch.CATERPILLAR), drawn(Sketch.NEST)),
)

private fun writing(question: String, right: Sketch, answer: String, vararg wrong: Sketch, from: SchoolLevel = SchoolLevel.PETITE) = Quiz(Skill.WRITINGS, question, drawn(right), answer, wrong.map { drawn(it) }, from = from)

private val WRITINGS = listOf(
    writing("On veut faire un gâteau. Qu'est-ce qu'on regarde ?", Sketch.RECIPE, "On suit la recette : elle dit comment faire le gâteau.", Sketch.LETTER, Sketch.SONG_SHEET),
    writing("On veut chanter ensemble. Qu'est-ce qu'on prend ?", Sketch.SONG_SHEET, "On prend la chanson, avec ses notes de musique.", Sketch.RECIPE, Sketch.LETTER),
    writing("On veut écouter une histoire avant de dormir. Qu'est-ce qu'on prend ?", Sketch.STORY_BOOK, "On prend un livre d'histoires.", Sketch.RECIPE, Sketch.LETTER),
    writing("Mamie habite loin. Qu'est-ce qu'on lui envoie ?", Sketch.LETTER, "On lui envoie une lettre, dans une enveloppe avec un timbre.", Sketch.RECIPE, Sketch.SONG_SHEET),
    writing("Quelqu'un nous a écrit. Qu'est-ce que le facteur nous apporte ?", Sketch.LETTER, "Le facteur apporte une lettre : on l'ouvre, et on la lit.", Sketch.RECIPE, Sketch.SONG_SHEET),
    writing("Papa fait un gâteau. Où est-ce qu'il lit combien d'œufs il faut ?", Sketch.RECIPE, "Il regarde la recette : elle dit combien d'œufs il faut.", Sketch.STORY_BOOK, Sketch.LETTER),
    writing("La maîtresse raconte une histoire. Qu'est-ce qu'elle ouvre ?", Sketch.STORY_BOOK, "Elle ouvre un livre d'histoires, et elle tourne les pages.", Sketch.LETTER, Sketch.SONG_SHEET),
    writing("Où est-ce qu'on voit des notes de musique ?", Sketch.SONG_SHEET, "Les notes de musique sont sur la chanson.", Sketch.RECIPE, Sketch.STORY_BOOK),
    writing("Tom écrit à papi, qui habite loin. Qu'est-ce qu'il écrit ?", Sketch.LETTER, "Tom écrit une lettre à papi.", Sketch.RECIPE, Sketch.SONG_SHEET),
    writing("Au restaurant, qu'est-ce qu'on lit pour choisir son repas ?", Sketch.MENU, "On lit le menu : il dit tout ce qu'on peut manger.", Sketch.LETTER, Sketch.CALENDAR, from = MS),
    writing("On va au magasin. Où est-ce qu'on écrit ce qu'il faut acheter ?", Sketch.SHOPPING_LIST, "On écrit une liste de courses.", Sketch.SONG_SHEET, Sketch.CALENDAR),
    writing("Quel jour sommes-nous ? Où est-ce qu'on regarde ?", Sketch.CALENDAR, "On regarde le calendrier.", Sketch.MENU, Sketch.RECIPE, from = MS),
    writing("On veut inviter tout le quartier à la fête de l'école. Qu'est-ce qu'on colle sur le mur ?", Sketch.POSTER, "On colle une affiche : tout le monde peut la lire.", Sketch.SHOPPING_LIST, Sketch.RECIPE, from = GS),
    writing("On veut savoir ce qui s'est passé hier dans le monde. Qu'est-ce qu'on lit ?", Sketch.NEWSPAPER, "On lit le journal : il donne des nouvelles.", Sketch.RECIPE, Sketch.SHOPPING_LIST, from = GS),
    writing("On veut savoir ce que mangent les lapins. Quel livre est-ce qu'on ouvre ?", Sketch.ENCYCLOPEDIA, "On ouvre un livre qui explique : c'est un documentaire.", Sketch.STORY_BOOK, Sketch.RECIPE, from = GS),
    Quiz(Skill.WRITINGS, "Où est la majuscule ?", Face.Letter("a", Writing.CAPITAL), "C'est la majuscule : on la met au début d'une phrase et d'un prénom.", listOf(Face.Letter("a", Writing.SCRIPT)), from = GS),
)

private fun accent(right: String, name: String, word: String, vararg wrong: String) =
    Quiz(Skill.ALPHABET, "Où est la lettre $name ?", Face.Written(right), "Voilà la lettre $name, comme dans $word.", wrong.map { Face.Written(it) })

private val ACCENTS = listOf(
    accent("é", "e, avec un accent aigu", "bébé", "è", "ê"),
    accent("è", "e, avec un accent grave", "zèbre", "é", "ê"),
    accent("ê", "e, avec un accent circonflexe", "tête", "é", "è"),
    accent("ç", "cé, avec une cédille", "garçon", "c", "s"),
)

private fun missingWord(question: String, sentence: String, answer: String, right: String, vararg wrong: String, stage: Face = Face.Written(sentence)) =
    Quiz(Skill.AGREEMENT, question, Face.Written(right), answer, wrong.map { Face.Written(it) }, stage, names = listOf(right) + wrong)

/** Être et avoir au présent, puis l'adjectif qui s'accorde avec son nom. */
private val AGREEMENTS = listOf(
    missingWord("Quel mot va après « je » ?", "Je … content.", "Je suis content : c'est le verbe être.", "suis", "sommes", "sont"),
    missingWord("Quel mot va après « nous » ?", "Nous … à l'école.", "Nous sommes à l'école : c'est le verbe être.", "sommes", "suis", "sont"),
    missingWord("Quel mot va après « tu » ?", "Tu … un vélo.", "Tu as un vélo : c'est le verbe avoir.", "as", "avons", "ont"),
    missingWord("Quel mot va après « ils » ?", "Ils … un chat.", "Ils ont un chat : c'est le verbe avoir.", "ont", "avons", "ai"),
    missingWord("Comment dit-on : une grand maison, ou une grande maison ?", "", "On dit : une grande maison. Maison est un nom féminin.", "grande", "grand", stage = seen("maison")),
    // Le verbe change avec celui dont on parle : des verbes où cela s'entend.
    missingWord("Comment dit-on : les chats dort, ou les chats dorment ?", "Les chats … ici.", "On dit : les chats dorment. Il y a plusieurs chats.", "dorment", "dort"),
    missingWord("Comment dit-on : papa lit, ou papa lisent ?", "Papa … un livre.", "On dit : papa lit. Papa est tout seul.", "lit", "lisent"),
    missingWord("Comment dit-on : les enfants va, ou les enfants vont ?", "Les enfants … à l'école.", "On dit : les enfants vont. Il y a plusieurs enfants.", "vont", "va"),
    missingWord("Comment dit-on : le lion a faim, ou le lion ont faim ?", "Le lion … faim.", "On dit : le lion a faim. Il y a un seul lion.", "a", "ont"),
    missingWord("Comment dit-on : nous chante, ou nous chantons ?", "Nous … ensemble.", "On dit : nous chantons. Avec « nous », on entend « on » à la fin.", "chantons", "chante"),
    missingWord("Comment dit-on : un petit lit, ou un petite lit ?", "", "On dit : un petit lit. Lit est un nom masculin.", "petit", "petite", stage = seen("lit")),
)

private fun kindOfSentence(question: String, right: String, answer: String, vararg wrong: String, spoken: Boolean = false) =
    Quiz(Skill.PUNCTUATION, question, Face.Written(right), answer, wrong.map { Face.Written(it) }, names = if (spoken) (listOf(right) + wrong).map { it.dropLast(1).trim() } else emptyList())

/** La question, l'ordre, la surprise et la négation. */
private val SENTENCE_KINDS = listOf(
    kindOfSentence("Cherche le point d'interrogation. Quelle phrase pose une question ?", "Tu joues ?", "Le point d'interrogation montre que c'est une question.", "Tu joues.", "Tu joues !"),
    kindOfSentence("Cherche le point d'exclamation. Quelle phrase montre la surprise ?", "Il neige !", "Le point d'exclamation montre la surprise, ou la joie.", "Il neige.", "Il neige ?"),
    kindOfSentence("Quelle phrase donne un ordre ?", "Viens ici !", "Viens ici : c'est un ordre.", "Il est ici.", "Tu viens ?", spoken = true),
    kindOfSentence("Quelle phrase dit le contraire de : il dort ?", "Il ne dort pas.", "Il ne dort pas : avec « ne » et « pas », on dit non.", "Il dort bien.", "Il a dormi.", spoken = true),
)

internal val LANGUAGE_QUIZZES: List<Quiz> = SENTENCES + SYNONYMS + MEANINGS + WORD_FAMILIES + CHARACTERS + OPPOSITES + WRITINGS + ACCENTS + AGREEMENTS + SENTENCE_KINDS

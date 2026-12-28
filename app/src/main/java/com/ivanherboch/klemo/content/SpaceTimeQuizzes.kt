package com.ivanherboch.klemo.content

private val MS = SchoolLevel.MOYENNE
private val GS = SchoolLevel.GRANDE
private val CP = SchoolLevel.CP

private val DAY_MOMENTS = listOf(
    Quiz(Skill.DAY_MOMENTS, "Il est midi. Où est-ce qu'on va ?", drawn(Sketch.MEAL), "À midi, on mange.", listOf(seen("lit")), names = listOf("à table", "au lit")),
    Quiz(Skill.DAY_MOMENTS, "C'est le matin. Qu'est-ce qui sonne pour nous réveiller ?", drawn(Sketch.ALARM_CLOCK), "Le matin, le réveil sonne.", listOf(drawn(Sketch.MEAL), seen("lune"))),
    Quiz(Skill.DAY_MOMENTS, "C'est la nuit. Qu'est-ce qu'on fait ?", seen("lit"), "La nuit, on dort.", listOf(drawn(Sketch.MEAL)), names = listOf("on dort", "on mange")),
    Quiz(Skill.DAY_MOMENTS, "C'est le matin, et on s'habille. Qu'est-ce qu'on enlève d'abord ?", seen("pyjama"), "Le matin, on enlève son pyjama, et on s'habille.", seen("manteau", "bonnet")),
    Quiz(Skill.DAY_MOMENTS, "C'est le matin. Où est-ce qu'on va, avec son sac ?", drawn(Sketch.SCHOOL), "Le matin, on va à l'école.", listOf(seen("lit")), names = listOf("à l'école", "au lit")),
    Quiz(Skill.DAY_MOMENTS, "C'est l'après-midi, et on a une petite faim. Qu'est-ce qu'on mange au goûter ?", seen("compote"), "L'après-midi, au goûter, on mange une compote ou un fruit.", seen("bille", "gomme")),
    Quiz(Skill.DAY_MOMENTS, "C'est le soir, et on va aller au lit. Qu'est-ce qu'on brosse ?", seen("dent"), "Le soir, on se brosse les dents avant de dormir.", seen("jambe", "oreille")),
)

/** Deux choses dont la durée se compare sans montre : l'une se compte en instants, l'autre en heures ou en années. */
private fun longer(right: Pair<String, String>, wrong: Pair<String, String>, answer: String) =
    Quiz(Skill.DURATION, "Qu'est-ce qui dure le plus longtemps ?", seen(right.first), answer, listOf(seen(wrong.first)), from = GS, names = listOf(right.second, wrong.second))

private fun shorter(right: Pair<String, String>, wrong: Pair<String, String>, answer: String) =
    Quiz(Skill.DURATION, "Qu'est-ce qui dure le moins longtemps ?", seen(right.first), answer, listOf(seen(wrong.first)), from = GS, names = listOf(right.second, wrong.second))

/** En moyenne section, on ne compare pas encore deux durées : on dit d'une seule qu'elle est longue ou courte. */
private fun lasts(what: String, stage: Face, isLong: Boolean, answer: String, from: SchoolLevel = MS) = Quiz(
    Skill.DURATION, "$what, est-ce que c'est long ou court ?", drawn(if (isLong) Sketch.HELD else Sketch.BRIEF), answer, listOf(drawn(if (isLong) Sketch.BRIEF else Sketch.HELD)), stage, from,
    if (isLong) listOf("long", "court") else listOf("court", "long"),
)

private fun howMany(what: String, right: Int, answer: String, vararg wrong: Int) = Quiz(Skill.DURATION, "Combien $what ?", Face.Digit(right), answer, wrong.map { Face.Digit(it) }, from = CP)

private val DURATIONS = listOf(
    lasts("Dormir toute la nuit", seen("lit"), true, "Dormir toute la nuit, c'est très long."),
    lasts("Éternuer", seen("nez"), false, "Éternuer, c'est très court : atchoum, et c'est fini."),
    lasts("Construire une maison", seen("maison"), true, "Construire une maison, c'est très long."),
    lasts("Se laver les mains", seen("main"), false, "Se laver les mains, c'est court."),
    lasts("Pour une petite graine, devenir un grand arbre", seen("sapin"), true, "Devenir un grand arbre, c'est très long : il faut des années.", GS),
    lasts("Croquer dans une pomme", seen("pomme"), false, "Croquer dans une pomme, c'est très court."),
    lasts("Pour un bébé, devenir grand", seen("bebe"), true, "Devenir grand, c'est très long : il faut des années."),
    lasts("Traverser la mer en bateau", seen("bateau"), true, "Traverser la mer en bateau, c'est très long."),
    lasts("Mettre son bonnet", seen("bonnet"), false, "Mettre son bonnet, c'est très court."),
    lasts("Souffler une bougie", Face.Step(Tale.CANDLE, 0), false, "Souffler une bougie, c'est très court : on souffle, et c'est fini."),
    Quiz(Skill.DURATION, "Le gâteau cuit dans le four. Pendant ce temps, Lina lit. Que fait Lina pendant que le gâteau cuit ?", seen("livre"), "Pendant que le gâteau cuit, Lina lit un livre.", listOf(Face.Ball, seen("lit")), from = GS, names = listOf("Elle lit.", "Elle joue.", "Elle dort.")),
    longer("lit" to "dormir toute la nuit", "main" to "se laver les mains", "Dormir toute la nuit, c'est très long. Se laver les mains, c'est court."),
    longer("gateau" to "préparer un gâteau", "pomme" to "croquer dans une pomme", "Préparer un gâteau, c'est plus long que croquer dans une pomme."),
    shorter("nez" to "éternuer", "lit" to "dormir toute la nuit", "Éternuer, c'est très court : atchoum, et c'est fini."),
    shorter("botte" to "mettre ses bottes", "maison" to "construire une maison", "Mettre ses bottes, c'est vite fait. Construire une maison, c'est très long."),
    Quiz(Skill.DURATION, "Quand tout le sable est tombé, c'est fini. Qu'est-ce que c'est ?", drawn(Sketch.HOURGLASS), "C'est un sablier : il montre combien de temps il reste.", drawn(Sketch.WATCH, Sketch.ALARM_CLOCK)),
    longer("sapin" to "devenir un grand arbre", "bebe" to "faire la sieste", "Un arbre met des années à grandir. La sieste ne dure qu'un moment."),
    shorter("dent" to "se brosser les dents", "train" to "faire un long voyage en train", "Se brosser les dents, c'est plus court qu'un long voyage."),
    howMany("de jours y a-t-il dans une semaine", 7, "Une semaine a sept jours, de lundi à dimanche.", 5, 12),
    howMany("de mois y a-t-il dans une année", 12, "Une année a douze mois, de janvier à décembre.", 7, 24),
    howMany("d'heures y a-t-il dans un jour entier, avec la nuit", 24, "Un jour entier a vingt-quatre heures.", 12, 7),
    Quiz(
        Skill.DURATION, "Une semaine, un mois ou une année : qu'est-ce qui dure le plus longtemps ?", Face.Written("une année"), "L'année dure le plus longtemps : elle a douze mois.", listOf(Face.Written("un mois"), Face.Written("une semaine")),
        from = CP, names = listOf("une année", "un mois", "une semaine"),
    ),
    Quiz(Skill.DURATION, "Qu'est-ce qu'on porte au poignet pour lire l'heure ?", drawn(Sketch.WATCH), "C'est une montre.", drawn(Sketch.HOURGLASS, Sketch.ALARM_CLOCK), from = GS),
)

private fun longAgo(question: String, right: Face, answer: String, vararg wrong: Face, from: SchoolLevel = GS) = Quiz(Skill.PAST, question, right, answer, wrong.toList(), from = from)

/** « Situer sur une frise » : ce qui vient avant est à gauche, ce qui vient après est à droite. */
private fun onTimeline(question: String, times: List<Face?>, right: Face, answer: String, vararg wrong: Face, from: SchoolLevel = CP) =
    Quiz(Skill.PAST, question, right, answer, wrong.toList(), stage = Face.Timeline(times), from = from)

private val PAST = listOf(
    onTimeline("Sur la frise, à gauche, c'est autrefois. Qu'est-ce qui va dans la case vide ?", listOf(null, seen("voiture")), drawn(Sketch.CARRIAGE), "Le carrosse vient avant la voiture : on voyageait comme cela autrefois.", seen("avion"), seen("bus")),
    onTimeline("Sur la frise, à droite, c'est aujourd'hui. Qu'est-ce qui va dans la case vide ?", listOf(drawn(Sketch.OLD_PHONE), null), drawn(Sketch.SMARTPHONE), "Le téléphone d'aujourd'hui vient après celui de papi et mamie.", drawn(Sketch.QUILL), drawn(Sketch.OIL_LAMP)),
    onTimeline("La frise va du plus ancien au plus récent. Qu'est-ce qui va dans la case vide ?", listOf(null, drawn(Sketch.CASTLE), drawn(Sketch.SCHOOL)), drawn(Sketch.DINOSAUR), "Les dinosaures vivaient bien avant les chevaliers, et bien avant ton école.", seen("fusee"), drawn(Sketch.SMARTPHONE)),
    onTimeline("Papi est né, puis papa. Qui va dans la case vide ?", listOf(seen("papi"), seen("papa"), null), seen("bebe"), "Le bébé est né après papa : il va à la fin de la frise.", seen("mamie"), seen("oncle")),
    longAgo("Autrefois, il n'y avait pas de voitures. Comment est-ce que le roi voyageait ?", drawn(Sketch.CARRIAGE), "Autrefois, le roi voyageait en carrosse, tiré par des chevaux.", seen("bus"), seen("avion")),
    longAgo("Autrefois, il n'y avait pas d'électricité. Avec quoi est-ce qu'on s'éclairait ?", drawn(Sketch.OIL_LAMP), "Autrefois, on s'éclairait avec une lampe à huile ou une bougie.", drawn(Sketch.LAMP_ON), drawn(Sketch.SMARTPHONE)),
    longAgo("Autrefois, avec quoi est-ce qu'on écrivait ?", drawn(Sketch.QUILL), "Autrefois, on écrivait avec une plume et de l'encre.", seen("feutre"), drawn(Sketch.SMARTPHONE)),
    longAgo("Quel téléphone est le plus ancien ?", drawn(Sketch.OLD_PHONE), "Ce téléphone est ancien : papi et mamie l'utilisaient.", drawn(Sketch.SMARTPHONE)),
    longAgo("Il vivait il y a très, très longtemps, bien avant les hommes. Qui est-ce ?", drawn(Sketch.DINOSAUR), "Les dinosaures vivaient bien avant nous. Il n'y en a plus aujourd'hui.", seen("vache"), seen("girafe")),
    longAgo("Où est-ce qu'habitaient les chevaliers ?", drawn(Sketch.CASTLE), "Les chevaliers habitaient dans un château fort.", drawn(Sketch.HOSPITAL), drawn(Sketch.SCHOOL)),
    longAgo("Papa, son papa, et son bébé. Qui est né en premier ?", seen("papi"), "Papi est né en premier : c'est le papa de papa.", seen("papa"), seen("bebe")),
    longAgo("La maman de maman, qui est-ce ?", seen("mamie"), "La maman de maman, c'est mamie.", seen("tante"), seen("fille"), from = CP),
    longAgo("Le frère de papa, qui est-ce ?", seen("oncle"), "Le frère de papa, c'est ton oncle.", seen("papi"), seen("bebe"), from = CP),
    longAgo("Qui sera grand plus tard, dans le futur ?", seen("bebe"), "Le bébé grandira : c'est lui qui sera grand plus tard.", seen("papi"), seen("mamie"), from = CP),
)

private fun place(question: String, right: Sketch, answer: String, vararg wrong: Sketch, from: SchoolLevel = SchoolLevel.MOYENNE) = Quiz(Skill.TOWN, question, drawn(right), answer, wrong.map { drawn(it) }, from = from)

/** « Explorer les différents lieux de l'école et leur associer des éléments caractéristiques ». */
private fun atSchool(question: String, right: Face, answer: String, vararg wrong: Face) = Quiz(Skill.TOWN, question, right, answer, wrong.toList())

private val TOWN = listOf(
    atSchool("À l'école, on se repose au dortoir. Qu'est-ce qu'on y trouve ?", seen("lit"), "Au dortoir, il y a de petits lits pour se reposer.", seen("four"), seen("voiture")),
    atSchool("À l'école, où est-ce qu'on mange à midi ?", drawn(Sketch.CANTEEN), "On mange à la cantine : il y a une assiette pour chacun.", seen("lit"), drawn(Sketch.TOILET)),
    atSchool("À l'école, on joue dehors, dans la cour. Qu'est-ce qu'on y trouve ?", Face.Ball, "Dans la cour, on joue au ballon.", seen("lit"), drawn(Sketch.MEAL)),
    atSchool("À l'école, où est-ce qu'on va faire pipi ?", drawn(Sketch.TOILET), "On va aux toilettes. Après, on se lave les mains.", drawn(Sketch.CANTEEN), seen("lit")),
    atSchool("À l'école, on écoute des histoires à la bibliothèque. Qu'est-ce qu'on y trouve ?", seen("livre"), "À la bibliothèque, il y a plein de livres.", drawn(Sketch.MEAL), Face.Ball),
    atSchool("À l'école, on peint dans la classe. Qu'est-ce qu'on y trouve ?", drawn(Sketch.PAINTBRUSH), "Dans la classe, il y a des pinceaux pour peindre.", seen("four"), seen("voiture")),
    atSchool("À l'école, on range ses affaires dans le couloir, en arrivant. Qu'est-ce qu'on y accroche ?", seen("manteau"), "Dans le couloir, chacun accroche son manteau.", seen("lit"), drawn(Sketch.MEAL)),
    atSchool("À l'école, on s'assoit tous ensemble pour écouter la maîtresse. Sur quoi est-ce qu'on s'assoit ?", seen("banc"), "On s'assoit sur les bancs, pour bien écouter.", seen("four"), seen("voiture")),
    atSchool("À l'école, avec quoi est-ce qu'on dessine ?", seen("feutre"), "On dessine avec des feutres.", seen("lit"), drawn(Sketch.MEAL)),
    atSchool("À l'école, où est-ce qu'on se lave les mains ?", drawn(Sketch.TAP_ON), "On se lave les mains au robinet, avec du savon.", seen("lit"), seen("livre")),
    atSchool("À l'école, sur quoi est-ce qu'on fait un dessin ?", drawn(Sketch.PAPER_SHEET), "On fait un dessin sur une feuille de papier.", seen("lit"), drawn(Sketch.MEAL)),
    place("Où est-ce qu'on achète du pain ?", Sketch.BAKERY, "On achète du pain à la boulangerie.", Sketch.PHARMACY, Sketch.SCHOOL),
    place("Où est-ce qu'on achète des médicaments ?", Sketch.PHARMACY, "On les achète à la pharmacie, avec sa croix verte.", Sketch.BAKERY, Sketch.SCHOOL),
    place("Où est-ce qu'on va pour apprendre ?", Sketch.SCHOOL, "On va à l'école pour apprendre.", Sketch.PHARMACY, Sketch.BAKERY),
    place("Où est-ce que les piétons traversent la rue ?", Sketch.CROSSWALK, "On traverse sur le passage piéton, en donnant la main.", Sketch.BAKERY, Sketch.RED_LIGHT),
    place("Le feu dit aux voitures de s'arrêter. Où est ce feu ?", Sketch.RED_LIGHT, "Au feu rouge, les voitures s'arrêtent.", Sketch.GREEN_LIGHT),
    place("Où est-ce qu'on emprunte des livres ?", Sketch.LIBRARY, "On emprunte des livres à la bibliothèque.", Sketch.POOL, Sketch.TOWN_HALL, from = GS),
    place("Où est-ce qu'on soigne les gens très malades ?", Sketch.HOSPITAL, "On les soigne à l'hôpital.", Sketch.LIBRARY, Sketch.POST_OFFICE, from = GS),
    place("Où est-ce que travaille le maire, ou la maire ?", Sketch.TOWN_HALL, "On travaille pour toute la ville à la mairie. Regarde son drapeau !", Sketch.POOL, Sketch.HOSPITAL, from = GS),
    place("Où est-ce qu'on apprend à nager ?", Sketch.POOL, "On apprend à nager à la piscine.", Sketch.LIBRARY, Sketch.TOWN_HALL, from = GS),
    place("Où est-ce qu'on envoie une lettre ou un paquet ?", Sketch.POST_OFFICE, "On les envoie à la poste.", Sketch.FIRE_STATION, Sketch.POOL, from = GS),
    place("Où sont les camions des pompiers ?", Sketch.FIRE_STATION, "Ils sont dans la caserne, prêts à partir.", Sketch.LIBRARY, Sketch.POST_OFFICE, from = GS),
)

private fun fromAbove(thing: String, stage: Face, right: Sketch, answer: String, vararg wrong: Sketch) =
    Quiz(Skill.PLAN, "Un oiseau vole au-dessus $thing. Qu'est-ce qu'il voit ?", drawn(right), answer, wrong.map { drawn(it) }, stage)

private fun compass(name: String, heading: Heading, told: String, vararg wrong: Heading) = Quiz(
    Skill.PLAN, "Sur une carte, le nord est en haut. Quelle flèche montre $name ?", Face.Arrows(listOf(heading)), told, wrong.map { Face.Arrows(listOf(it)) }, drawn(Sketch.COMPASS), from = CP,
)

private val PLANS = listOf(
    fromAbove("de la table", seen("table"), Sketch.TABLE_FROM_ABOVE, "D'en haut, on voit seulement le dessus de la table. Sur un plan, tout est dessiné comme cela.", Sketch.BED_FROM_ABOVE, Sketch.CAR_FROM_ABOVE),
    fromAbove("du lit", seen("lit"), Sketch.BED_FROM_ABOVE, "D'en haut, on voit l'oreiller et la couverture.", Sketch.TABLE_FROM_ABOVE, Sketch.CHAIR_FROM_ABOVE),
    fromAbove("de la voiture", seen("voiture"), Sketch.CAR_FROM_ABOVE, "D'en haut, on voit le toit de la voiture et ses vitres.", Sketch.HOUSE_FROM_ABOVE, Sketch.BED_FROM_ABOVE),
    fromAbove("de la maison", seen("maison"), Sketch.HOUSE_FROM_ABOVE, "D'en haut, on voit les deux côtés du toit et la cheminée.", Sketch.CAR_FROM_ABOVE, Sketch.CHAIR_FROM_ABOVE),
    fromAbove("de la chaise", seen("chaise"), Sketch.CHAIR_FROM_ABOVE, "D'en haut, on voit l'assise de la chaise et son dossier.", Sketch.HOUSE_FROM_ABOVE, Sketch.TABLE_FROM_ABOVE),
    *Furniture.entries.map { near ->
        val thing = entry(near.wordId).spokenWithThe
        Quiz(
            Skill.PLAN, "Voici le plan d'une chambre, vue d'en haut. Le pion est à côté de quel meuble ?", seen(near.wordId), "Le pion est à côté ${of(thing)} : d'en haut, on n'en voit que le dessus.",
            (Furniture.entries - near).map { seen(it.wordId) }, Face.RoomPlan(near),
        )
    }.toTypedArray(),
    compass("le nord", Heading.UP, "Le nord est en haut de la carte.", Heading.DOWN, Heading.LEFT),
    compass("le sud", Heading.DOWN, "Le sud est en bas de la carte.", Heading.UP, Heading.RIGHT),
    compass("l'est", Heading.RIGHT, "L'est est à droite de la carte.", Heading.LEFT, Heading.UP),
    compass("l'ouest", Heading.LEFT, "L'ouest est à gauche de la carte.", Heading.RIGHT, Heading.DOWN),
)

private fun continent(right: Continent, vararg wrong: Continent, from: SchoolLevel = GS) =
    Quiz(Skill.GLOBE, "Sur la carte du monde, où est ${right.spoken} ?", Face.World(right), right.explained, wrong.map { Face.World(it) }, from = from, names = (listOf(right) + wrong).map { it.spoken })

private fun onMap(right: MapSpot, vararg wrong: MapSpot, asked: String = "Le bateau est sur ${right.spoken}. Quelle carte est-ce ?") =
    Quiz(Skill.GLOBE, asked, Face.OnMap(right), right.explained, wrong.map { Face.OnMap(it) }, from = CP)

private val GLOBE = listOf(
    onMap(MapSpot.FRANCE, MapSpot.BRAZIL, MapSpot.AUSTRALIA, asked = "Sur la carte du monde, où est la France ?"),
    onMap(MapSpot.ATLANTIC, MapSpot.PACIFIC, MapSpot.INDIAN),
    onMap(MapSpot.PACIFIC, MapSpot.ATLANTIC, MapSpot.INDIAN),
    onMap(MapSpot.INDIAN, MapSpot.ATLANTIC, MapSpot.PACIFIC),
    Quiz(
        Skill.GLOBE, "La Terre tourne sur elle-même. Chez nous, il fait jour. Et de l'autre côté de la Terre, est-ce le jour ou la nuit ?", Face.Scene(Moment.NIGHT), "De l'autre côté, il fait nuit : le soleil n'éclaire qu'un côté de la Terre à la fois.",
        listOf(Face.Scene(Moment.DAY)), drawn(Sketch.EARTH), from = CP, names = listOf("la nuit", "le jour"),
    ),
    Quiz(Skill.GLOBE, "Voici la Terre. De quelle couleur est la mer ?", seen("bleu"), "La mer est en bleu : il y en a beaucoup plus que de terre.", seen("rouge", "jaune"), drawn(Sketch.EARTH)),
    Quiz(Skill.GLOBE, "Pour aller d'un pays à un autre par la mer, qu'est-ce qu'on prend ?", seen("bateau"), "Sur la mer, on voyage en bateau.", seen("velo", "train")),
    Quiz(Skill.GLOBE, "Pour aller dans un pays très loin, par le ciel, qu'est-ce qu'on prend ?", seen("avion"), "Dans le ciel, on voyage en avion : il passe au-dessus des mers.", seen("bus", "velo")),
    Quiz(Skill.GLOBE, "Où est la Terre ?", drawn(Sketch.EARTH), "C'est la Terre : elle est ronde comme une boule, et nous vivons dessus.", seen("soleil", "lune")),
    Quiz(Skill.GLOBE, "Dans quel pays est-ce que nous vivons ? Montre son drapeau. Lequel est-ce ?", Face.Flag(Country.FRANCE), "Nous vivons en France. Son drapeau est bleu, blanc, rouge.", listOf(Face.Flag(Country.JAPAN), Face.Flag(Country.SPAIN))),
    continent(Continent.EUROPE, Continent.AFRICA, Continent.AMERICA),
    continent(Continent.AFRICA, Continent.EUROPE, Continent.AMERICA),
    continent(Continent.ASIA, Continent.AMERICA, Continent.OCEANIA, from = CP),
    continent(Continent.AMERICA, Continent.ASIA, Continent.AFRICA, from = CP),
    continent(Continent.OCEANIA, Continent.EUROPE, Continent.AFRICA, from = CP),
    continent(Continent.ANTARCTICA, Continent.EUROPE, Continent.AMERICA, from = CP),
)

internal val SPACE_TIME_QUIZZES: List<Quiz> = DAY_MOMENTS + DURATIONS + PAST + TOWN + PLANS + GLOBE

private fun shapeOf(question: String, right: Sketch, answer: String, vararg wrong: Sketch, from: SchoolLevel = SchoolLevel.MOYENNE) = Quiz(Skill.SOLIDS, question, drawn(right), answer, wrong.map { drawn(it) }, from = from)

private fun print(thing: String, stage: Sketch, right: Form, answer: String, vararg wrong: Form) = Quiz(
    Skill.SOLIDS, "Je trempe $thing dans la peinture, et j'appuie sur la feuille. Quelle trace est-ce que je vois ?", Face.Figure(right, Hue.BLUE), answer, wrong.map { Face.Figure(it, Hue.BLUE) }, drawn(stage), from = GS,
)

/** Cube, boule, pyramide et cylindre en moyenne section ; le cône et les empreintes ensuite. En maternelle, ce sont des objets que l'on a eus en main ; on ne les dessine en perspective et sans décor qu'au CP. */
internal val SOLID_QUIZZES: List<Quiz> = listOf(
    Quiz(Skill.SOLIDS, "Qu'est-ce qui roule dans tous les sens ?", Face.Ball, "La balle roule dans tous les sens : c'est une boule.", drawn(Sketch.DIE, Sketch.GIFT)),
    Quiz(Skill.SOLIDS, "Qu'est-ce qui a la forme d'une boule ?", Face.Ball, "La balle est une boule.", drawn(Sketch.CAN, Sketch.BRICK)),
    shapeOf("Qu'est-ce qui a la forme d'un cube ?", Sketch.DIE, "Le dé est un cube : toutes ses faces sont des carrés.", Sketch.CAN, Sketch.PYRAMID),
    shapeOf("Qu'est-ce qui a la même forme que le dé ?", Sketch.GIFT, "Le cadeau aussi est un cube.", Sketch.CAN, Sketch.PYRAMID),
    shapeOf("Qu'est-ce qui est tout rond en haut et en bas, et qu'on peut faire rouler ?", Sketch.CAN, "C'est la boîte de conserve : on dit que c'est un cylindre.", Sketch.GIFT, Sketch.BRICK),
    shapeOf("Qu'est-ce qui finit par une pointe ?", Sketch.PYRAMID, "La pyramide finit par une pointe.", Sketch.DIE, Sketch.CAN),
    Quiz(Skill.SOLIDS, "Qu'est-ce qui a la même forme que la balle ?", seen("bille"), "La bille aussi est une boule : elle roule dans tous les sens.", drawn(Sketch.DIE, Sketch.CAN), Face.Ball),
    Quiz(Skill.SOLIDS, "Avec quoi est-ce qu'on peut faire une tour bien droite ?", drawn(Sketch.BRICK), "Avec des briques : elles sont plates, et elles tiennent l'une sur l'autre.", listOf(Face.Ball, drawn(Sketch.PYRAMID))),
    Quiz(Skill.SOLIDS, "Où est la pyramide ?", drawn(Sketch.PYRAMID), "C'est la pyramide : elle finit par une pointe.", listOf(Face.Ball, drawn(Sketch.DIE))),
    shapeOf("Qu'est-ce qui a la forme d'un cylindre ?", Sketch.CAN, "La boîte de conserve est un cylindre : elle est ronde en haut et en bas.", Sketch.DIE, Sketch.PYRAMID),
    print("un dé", Sketch.DIE, Form.SQUARE, "Le dé laisse un carré : toutes ses faces sont des carrés.", Form.DISC, Form.TRIANGLE),
    print("une boîte de conserve", Sketch.CAN, Form.DISC, "La boîte de conserve laisse un disque.", Form.SQUARE, Form.TRIANGLE),
    print("le grand côté de la brique", Sketch.BRICK, Form.RECTANGLE, "La brique laisse un rectangle.", Form.DISC, Form.TRIANGLE),
    shapeOf("Qu'est-ce qui a la forme d'un cône ?", Sketch.PARTY_HAT, "Le chapeau pointu est un cône : un disque en bas, une pointe en haut.", Sketch.DIE, Sketch.CAN, from = GS),
    shapeOf("Où est le cube ?", Sketch.SOLID_CUBE, "C'est un cube : il a six faces carrées.", Sketch.SOLID_CYLINDER, Sketch.SOLID_BOX, from = CP),
    shapeOf("Où est le cylindre ?", Sketch.SOLID_CYLINDER, "C'est un cylindre : il a deux disques, et il roule.", Sketch.SOLID_CONE, Sketch.SOLID_CUBE, from = CP),
    shapeOf("Où est le cône ?", Sketch.SOLID_CONE, "C'est un cône : il a un disque et une pointe.", Sketch.SOLID_SPHERE, Sketch.SOLID_CYLINDER, from = CP),
    shapeOf("Où est la boule ?", Sketch.SOLID_SPHERE, "C'est une boule : elle roule dans tous les sens.", Sketch.SOLID_CONE, Sketch.SOLID_CUBE, from = CP),
    shapeOf("Où est le pavé ?", Sketch.SOLID_BOX, "C'est un pavé : il a six faces, comme une brique.", Sketch.SOLID_SPHERE, Sketch.SOLID_CYLINDER, from = CP),
    Quiz(Skill.SOLIDS, "Combien de faces a un cube ?", Face.Digit(6), "Un cube a six faces, comme un dé.", listOf(Face.Digit(4), Face.Digit(8)), drawn(Sketch.SOLID_CUBE), from = CP),
)

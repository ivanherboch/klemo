package com.ivanherboch.klemo.content

private val MS = SchoolLevel.MOYENNE
private val GS = SchoolLevel.GRANDE
private val CP = SchoolLevel.CP

private fun young(parent: String, right: Sketch, answer: String, vararg wrong: Sketch) =
    Quiz(Skill.YOUNG_ANIMALS, "Qui est le petit ${of(entry(parent).spokenWithThe)} ?", drawn(right), answer, wrong.map { drawn(it) }, seen(parent))

private fun mother(parent: String, child: Sketch, question: String, answer: String, vararg wrong: String) =
    Quiz(Skill.YOUNG_ANIMALS, question, seen(parent), answer, seen(*wrong), drawn(child))

/** Le mot exact pour le petit, la femelle et le mâle. */
private val YOUNG_ANIMALS = listOf(
    young("chien", Sketch.PUPPY, "Le petit du chien, c'est le chiot. Sa maman, c'est la chienne.", Sketch.CHICK, Sketch.CALF),
    young("chat", Sketch.KITTEN, "Le petit du chat, c'est le chaton. Sa maman, c'est la chatte.", Sketch.CHICK, Sketch.LAMB),
    young("poule", Sketch.CHICK, "Le petit de la poule, c'est le poussin.", Sketch.KITTEN, Sketch.CALF),
    young("vache", Sketch.CALF, "Le petit de la vache, c'est le veau.", Sketch.CHICK, Sketch.KITTEN),
    young("mouton", Sketch.LAMB, "Le petit du mouton, c'est l'agneau. Sa maman, c'est la brebis.", Sketch.PUPPY, Sketch.CHICK),
    Quiz(Skill.YOUNG_ANIMALS, "La maman, c'est la poule. Qui est le papa du poussin ?", drawn(Sketch.ROOSTER), "Le papa du poussin, c'est le coq.", seen("chien", "mouton"), drawn(Sketch.CHICK)),
    Quiz(Skill.YOUNG_ANIMALS, "La maman, c'est la brebis. Qui est le papa de l'agneau ?", drawn(Sketch.RAM), "Le papa de l'agneau, c'est le bélier, avec ses grandes cornes.", seen("chien", "cheval"), drawn(Sketch.LAMB), from = MS),
    Quiz(Skill.YOUNG_ANIMALS, "Où est le porcelet, le petit du cochon ?", drawn(Sketch.PIGLET), "Le porcelet est le petit du cochon. Sa maman, c'est la truie.", drawn(Sketch.PUPPY, Sketch.CHICK)),
    mother("chien", Sketch.PUPPY, "Voici un chiot. Qui est sa maman ?", "La maman du chiot, c'est la chienne.", "poule", "vache"),
    mother("chat", Sketch.KITTEN, "Voici un chaton. Qui est sa maman ?", "La maman du chaton, c'est la chatte.", "poule", "mouton"),
    mother("poule", Sketch.CHICK, "Voici un poussin. Qui est sa maman ?", "La maman du poussin, c'est la poule.", "chat", "vache"),
    mother("vache", Sketch.CALF, "Voici un veau. Qui est sa maman ?", "La maman du veau, c'est la vache.", "poule", "chat"),
    mother("mouton", Sketch.LAMB, "Voici un agneau. Qui est sa maman ?", "La maman de l'agneau, c'est la brebis.", "chien", "poule"),
)

private fun life(question: String, right: Face, answer: String, wrong: List<Face>, from: SchoolLevel = MS) = Quiz(Skill.ANIMAL_LIFE, question, right, answer, wrong, from = from)

private val ANIMAL_LIFE = listOf(
    life("Que mange le lapin ?", drawn(Sketch.CARROT), "Le lapin mange des plantes, comme la carotte et l'herbe.", drawn(Sketch.MEAT, Sketch.MOUSE)),
    life("Que mange la vache ?", seen("herbe"), "La vache mange de l'herbe.", drawn(Sketch.MEAT, Sketch.MOUSE)),
    life("Que chasse le chat ?", drawn(Sketch.MOUSE), "Le chat chasse la souris : il mange de la viande.", listOf(seen("herbe"), drawn(Sketch.WHEAT))),
    life("Quel animal saute ?", seen("lapin"), "Le lapin saute avec ses grandes pattes arrière.", listOf(drawn(Sketch.SNAKE), seen("poisson"), drawn(Sketch.SNAIL))),
    life("Quel animal rampe ?", drawn(Sketch.SNAKE), "Le serpent rampe : il n'a pas de pattes.", seen("cheval", "pigeon", "chien")),
    life("Quel animal nage ?", seen("poisson"), "Le poisson nage avec ses nageoires.", listOf(seen("poule"), drawn(Sketch.SNAIL), seen("papillon"))),
    life("Quel animal sort d'un œuf ?", drawn(Sketch.CHICK), "Le poussin sort d'un œuf : la poule pond.", drawn(Sketch.PUPPY, Sketch.CALF)),
    life("Quel animal grandit dans le ventre de sa maman ?", drawn(Sketch.CALF), "Le veau grandit dans le ventre de la vache.", listOf(drawn(Sketch.CHICK))),
    life("Où est-ce que l'oiseau pond ses œufs ?", drawn(Sketch.NEST), "L'oiseau pond dans son nid.", drawn(Sketch.KENNEL, Sketch.HIVE)),
    life("Où est-ce que vivent les abeilles ?", drawn(Sketch.HIVE), "Les abeilles vivent dans une ruche.", drawn(Sketch.NEST, Sketch.KENNEL), GS),
    life("Avec quoi est-ce qu'un oiseau peut voler ? Quel animal en a aussi ?", seen("papillon"), "Un oiseau vole avec ses ailes. Le papillon en a aussi.", seen("cheval", "poisson"), GS),
    life("Où est-ce que vit le poisson ?", seen("mare"), "Le poisson vit dans l'eau : dans la mare, la rivière ou la mer.", seen("foret", "montagne")),
    life("Où est-ce que l'ours trouve à manger, et se cache ?", seen("foret"), "L'ours vit dans la forêt.", seen("rue", "maison"), GS),
    life("Quel animal porte sa maison sur son dos ?", drawn(Sketch.SNAIL), "L'escargot porte sa coquille sur son dos.", drawn(Sketch.SNAKE, Sketch.MOUSE)),
)

private val LIFE_CYCLE = listOf(
    Quiz(Skill.LIFE_CYCLE, "Qui est-ce qui deviendra un papillon ?", drawn(Sketch.CATERPILLAR), "La chenille deviendra un papillon.", drawn(Sketch.SNAIL, Sketch.CHICK)),
    Quiz(Skill.LIFE_CYCLE, "Qui est-ce qui deviendra un chat ?", drawn(Sketch.KITTEN), "Le chaton deviendra un chat.", drawn(Sketch.CHICK, Sketch.CATERPILLAR)),
    Quiz(Skill.LIFE_CYCLE, "Qui est-ce qui sort de l'œuf de la poule ?", drawn(Sketch.CHICK), "C'est le poussin : il casse la coquille avec son bec.", drawn(Sketch.CATERPILLAR, Sketch.KITTEN), drawn(Sketch.EGG)),
)

private fun living(question: String, right: Face, answer: String, wrong: List<Face>, from: SchoolLevel = GS) = Quiz(Skill.LIVING, question, right, answer, wrong, from = from)

private val LIVING = listOf(
    living("Qu'est-ce qui est vivant ?", seen("sapin"), "Le sapin est vivant : il naît, il grandit et il a besoin d'eau.", seen("rocher", "voiture", "table")),
    living("Qu'est-ce qui est vivant ?", seen("papillon"), "Le papillon est vivant : il mange, il grandit et il meurt un jour.", seen("velo", "livre", "bille")),
    living("Qu'est-ce qui n'est pas vivant ?", seen("rocher"), "Le rocher n'est pas vivant : il ne mange pas et il ne grandit pas.", seen("chat", "herbe", "pigeon")),
    living("Qu'est-ce qui n'est pas vivant ?", seen("voiture"), "La voiture roule, mais elle n'est pas vivante : elle ne grandit pas.", seen("chien", "sapin", "poisson")),
    living("Qu'est-ce qui a besoin de manger pour grandir ?", seen("bebe"), "Le bébé est vivant : il mange et il grandit.", seen("chaise", "lampe")),
    living("Lequel a été construit par un animal ?", drawn(Sketch.NEST), "C'est le nid : l'oiseau l'a construit. Le reste a été fabriqué par des hommes et des femmes.", listOf(drawn(Sketch.KENNEL), seen("maison"), seen("chaise")), CP),
    living("Qu'est-ce qui a besoin d'eau pour grandir ?", seen("iris"), "La fleur est vivante : sans eau, elle meurt.", seen("velo", "rocher")),
    living("Qu'est-ce qui peut avoir des petits ?", seen("chat"), "Le chat est vivant : il peut avoir des petits.", seen("voiture", "table")),
    living("Un robot parle et marche. Est-ce qu'il est vivant ?", drawn(Sketch.NO), "Non : un robot ne naît pas, et il ne grandit pas.", listOf(drawn(Sketch.YES)), CP),
)

private fun joint(question: String, right: Joint, answer: String, vararg wrong: Joint) = Quiz(Skill.JOINTS, question, Face.JointAt(right), answer, wrong.map { Face.JointAt(it) })

private val JOINTS = Joint.entries.map { right ->
    Quiz(Skill.JOINTS, "Où est ${right.spoken} ?", Face.JointAt(right), right.explained, (Joint.entries - right).map { Face.JointAt(it) })
} + listOf(
    Quiz(Skill.JOINTS, "Qu'est-ce qui est dur sous la peau, et qui nous tient debout ?", seen("os"), "Ce sont les os. Sans eux, nous serions tout mous.", seen("langue", "coeur"), from = CP),
    joint("Quand on s'accroupit, qu'est-ce qui plie ?", Joint.KNEE, "C'est le genou : on le plie pour s'accroupir.", Joint.WRIST, Joint.ELBOW),
    joint("Quand on porte sa cuillère à la bouche, qu'est-ce qui plie ?", Joint.ELBOW, "C'est le coude : on le plie pour manger.", Joint.KNEE, Joint.ANKLE),
    joint("Quand on fait au revoir, qu'est-ce qui fait bouger la main ?", Joint.WRIST, "C'est le poignet : il fait bouger la main.", Joint.KNEE, Joint.HIP),
    joint("Qu'est-ce qu'il y a entre la jambe et le pied ?", Joint.ANKLE, "C'est la cheville : elle est entre la jambe et le pied.", Joint.ELBOW, Joint.SHOULDER),
    joint("Sur quoi est-ce qu'on pose la lanière de son sac ?", Joint.SHOULDER, "On la pose sur l'épaule.", Joint.KNEE, Joint.ANKLE),
)

private fun food(question: String, right: Face, answer: String, wrong: List<Face>) = Quiz(Skill.FOOD, question, right, answer, wrong)

private val FOOD = listOf(
    food("D'où vient le lait ?", seen("vache"), "Le lait vient de la vache.", listOf(seen("poule"), drawn(Sketch.WHEAT))),
    food("D'où vient la farine ?", drawn(Sketch.WHEAT), "La farine vient du blé : on écrase ses grains.", seen("vache", "pomme")),
    food("Avec quoi est-ce qu'on fait le fromage ?", drawn(Sketch.MILK), "On fait le fromage avec du lait.", drawn(Sketch.EGG, Sketch.WHEAT)),
    food("Qui est-ce qui fabrique le miel ?", drawn(Sketch.BEE), "Les abeilles fabriquent le miel avec les fleurs.", listOf(seen("poule"), drawn(Sketch.SNAIL))),
    food("Qu'est-ce qui vient d'une plante ?", drawn(Sketch.CARROT), "La carotte est la racine d'une plante.", drawn(Sketch.EGG, Sketch.MEAT)),
    food("Qu'est-ce qui vient d'un animal ?", drawn(Sketch.EGG), "L'œuf vient de la poule : c'est un animal.", listOf(seen("pain"), drawn(Sketch.CARROT))),
    food("Avec quoi est-ce qu'on fait la compote ?", seen("pomme"), "On fait la compote avec des pommes cuites.", listOf(drawn(Sketch.MILK), seen("fromage"))),
    food("Qu'est-ce qui est un légume ?", drawn(Sketch.CARROT), "La carotte est un légume.", listOf(seen("fromage"), drawn(Sketch.MEAT))),
    food("Qu'est-ce qui est un produit laitier ?", seen("fromage"), "Le fromage est un produit laitier : il est fait avec du lait.", seen("pain", "pomme")),
    food("Qu'est-ce qui est un féculent ?", seen("pain"), "Le pain est un féculent, comme les pâtes et le riz.", listOf(seen("fraise"), drawn(Sketch.MEAT))),
    food("Qu'est-ce qui est une boisson ?", seen("jus"), "Le jus est une boisson. Mais la meilleure, c'est l'eau !", seen("pain", "fromage")),
    food("Qu'est-ce qui est une matière grasse ?", drawn(Sketch.BUTTER), "Le beurre est une matière grasse, comme l'huile.", listOf(seen("pomme"), drawn(Sketch.CARROT))),
    food("Qu'est-ce qui ne vient ni d'une plante, ni d'un animal ?", drawn(Sketch.SALT), "C'est le sel : on le trouve dans l'eau de mer. Il est minéral, comme l'eau.", listOf(drawn(Sketch.EGG), seen("pain"))),
    food("Qu'est-ce qu'on peut manger à tous les repas ?", drawn(Sketch.CARROT), "Des légumes et des fruits : on peut en manger à tous les repas. Le gâteau, c'est pour les fêtes.", listOf(seen("gateau"))),
)

private fun tool(question: String, right: Sketch, answer: String, vararg wrong: Sketch, from: SchoolLevel = SchoolLevel.PETITE) = Quiz(Skill.TOOLS, question, drawn(right), answer, wrong.map { drawn(it) }, from = from)

private val TOOLS = listOf(
    tool("Avec quoi est-ce qu'on coupe du papier ?", Sketch.SCISSORS, "On coupe avec des ciseaux.", Sketch.SPONGE, Sketch.PAINTBRUSH),
    tool("Avec quoi est-ce qu'on arrose les fleurs ?", Sketch.WATERING_CAN, "On arrose avec un arrosoir.", Sketch.SCISSORS, Sketch.BROOM),
    tool("Avec quoi est-ce qu'on fait de la peinture ?", Sketch.PAINTBRUSH, "On peint avec un pinceau.", Sketch.BROOM, Sketch.WATERING_CAN),
    tool("Avec quoi est-ce qu'on balaie par terre ?", Sketch.BROOM, "On balaie avec un balai.", Sketch.SCISSORS, Sketch.WATERING_CAN),
    tool("Avec quoi est-ce qu'on creuse dans le sable ?", Sketch.SHOVEL, "On creuse avec une pelle.", Sketch.SPONGE, Sketch.PAINTBRUSH),
    tool("Avec quoi est-ce qu'on essuie la table ?", Sketch.SPONGE, "On essuie avec une éponge.", Sketch.SCISSORS, Sketch.SHOVEL),
    tool("Avec quoi est-ce qu'on enfonce un clou ?", Sketch.HAMMER, "On tape sur le clou avec un marteau.", Sketch.SPONGE, Sketch.BROOM, from = MS),
    tool("Avec quoi est-ce qu'on ouvre une porte fermée ?", Sketch.KEY, "On ouvre la porte avec une clé.", Sketch.SPOON, Sketch.HAMMER),
    tool("Avec quoi est-ce qu'on mange la soupe ?", Sketch.SPOON, "On mange la soupe avec une cuillère.", Sketch.KEY, Sketch.SCISSORS),
    tool("Qu'est-ce qui tourne quand le vent souffle ?", Sketch.PINWHEEL, "Le moulin à vent tourne : c'est l'air qui le pousse.", Sketch.SCISSORS, Sketch.SPONGE),
    tool("Avec quoi est-ce qu'on éclaire la chambre ?", Sketch.LAMP_ON, "On éclaire la chambre avec une lampe.", Sketch.BROOM, Sketch.SPONGE),
    Quiz(Skill.TOOLS, "Avec quoi est-ce qu'on colle deux papiers ?", seen("colle"), "On les colle avec de la colle.", drawn(Sketch.SPOON, Sketch.BROOM)),
)

private val MAKING = listOf(
    Quiz(Skill.MAKING, "Avec quoi est-ce qu'on tricote un bonnet ?", drawn(Sketch.WOOL), "On tricote un bonnet avec de la laine.", drawn(Sketch.LOG, Sketch.NAIL), seen("bonnet")),
    Quiz(Skill.MAKING, "Avec quoi est-ce qu'on fabrique une table ?", drawn(Sketch.LOG), "On fabrique une table avec du bois.", drawn(Sketch.WOOL, Sketch.DOUGH), seen("table")),
    Quiz(Skill.MAKING, "Qu'est-ce qui existe dans la nature, sans que personne ne l'ait fabriqué ?", seen("rocher"), "Le rocher est naturel. Les autres ont été fabriqués.", seen("chaise", "velo"), from = CP),
    need("La nuit, on veut voir clair. Qu'est-ce qu'on a inventé pour cela ?", "lampe", "On a inventé la lampe pour voir clair la nuit.", "chaise", "stylo"),
    need("On veut parler à quelqu'un qui est très loin. Qu'est-ce qu'on a inventé pour cela ?", "telephone", "On a inventé le téléphone pour se parler de loin.", "table", "gomme"),
    need("On veut traverser la mer. Qu'est-ce qu'on a inventé pour cela ?", "bateau", "On a inventé le bateau pour aller sur la mer.", "velo", "luge"),
    Quiz(Skill.MAKING, "Qu'est-ce que les hommes ont fabriqué ?", seen("telephone"), "Le téléphone a été fabriqué. Le reste vient de la nature.", seen("montagne", "herbe"), from = CP),
)

/** On répond à un besoin : voir la nuit, parler de loin, traverser la mer. */
private fun need(question: String, right: String, answer: String, vararg wrong: String) = Quiz(Skill.MAKING, question, seen(right), answer, seen(*wrong), from = CP)

private fun warmth(heat: Heat): Face = Face.Thermometer(heat)

private fun water(question: String, right: Face, answer: String, wrong: List<Face>, stage: Face? = null, from: SchoolLevel = SchoolLevel.PETITE) = Quiz(Skill.WATER, question, right, answer, wrong, stage, from)

private val WATER = listOf(
    water("Qu'est-ce qui est très froid quand on le touche ?", drawn(Sketch.ICE_CUBE), "Le glaçon est très froid : c'est de l'eau gelée.", listOf(seen("pull"), drawn(Sketch.SPONGE))),
    water("Je mélange de la farine et de l'eau. Qu'est-ce que j'obtiens ?", drawn(Sketch.DOUGH), "La farine et l'eau font une pâte.", drawn(Sketch.CARROT, Sketch.EGG)),
    water("Je mets de l'eau au congélateur. Qu'est-ce que j'obtiens ?", drawn(Sketch.ICE_CUBE), "L'eau gèle : elle devient de la glace.", drawn(Sketch.RAIN, Sketch.PUDDLE)),
    water("Je laisse le glaçon au soleil. Qu'est-ce qu'il devient ?", drawn(Sketch.PUDDLE), "Le glaçon fond : il redevient de l'eau.", seen("neige", "rocher"), drawn(Sketch.ICE_CUBE)),
    water("Quel robinet laisse couler l'eau ?", drawn(Sketch.TAP_ON), "Ce robinet est ouvert : l'eau coule.", listOf(drawn(Sketch.TAP_OFF))),
    water("On a bu toute l'eau. Quel verre est-ce ?", drawn(Sketch.GLASS_EMPTY), "Ce verre est vide : il n'y a plus d'eau dedans.", listOf(drawn(Sketch.GLASS_FULL))),
    water("Il a plu. Qu'est-ce qu'on voit par terre ?", drawn(Sketch.PUDDLE), "La pluie a laissé une flaque d'eau.", listOf(drawn(Sketch.ICE_CUBE), seen("soleil"))),
    water("Où est la pluie ?", drawn(Sketch.RAIN), "La pluie, c'est de l'eau qui tombe des nuages.", listOf(seen("soleil"), drawn(Sketch.ICE_CUBE))),
    water("Tom sort du jardin tout mouillé. Qu'est-ce qui est tombé du ciel ?", drawn(Sketch.RAIN), "C'est la pluie : elle a mouillé Tom.", seen("feuille", "pomme")),
    water("On a fini de se laver. Quel robinet est bien fermé ?", drawn(Sketch.TAP_OFF), "Ce robinet est fermé : l'eau s'est arrêtée.", listOf(drawn(Sketch.TAP_ON))),
    water("La neige fond dans la main. Qu'est-ce qu'elle devient ?", drawn(Sketch.PUDDLE), "La neige fond : elle devient de l'eau.", seen("rocher", "herbe")),
    water("Dans quoi est-ce qu'on peut verser de l'eau ?", drawn(Sketch.GLASS_EMPTY), "On verse l'eau dans un verre, et on la boit.", seen("livre", "chaussette")),
    water("Qu'est-ce qui tombe des nuages quand il fait doux ?", drawn(Sketch.RAIN), "C'est la pluie : de l'eau liquide.", drawn(Sketch.ICE_CUBE, Sketch.PUDDLE), from = MS),
    water("Qu'est-ce qui tombe des nuages quand il fait très froid ?", seen("neige"), "C'est la neige : de l'eau gelée.", listOf(drawn(Sketch.RAIN)), from = MS),
    water("Dans la nature, l'eau est parfois liquide, et parfois solide. Où est l'eau solide ?", drawn(Sketch.GLACIER), "Le glacier est de l'eau solide, comme la neige et le givre.", drawn(Sketch.RAIN, Sketch.PUDDLE), from = GS),
    water("Dans la nature, l'eau est parfois liquide, et parfois solide. Où est l'eau liquide ?", seen("mare"), "L'eau de la mare est liquide, comme la pluie, la flaque et la mer.", listOf(drawn(Sketch.GLACIER), seen("neige")), from = GS),
    water("Quel thermomètre montre qu'il fait très chaud ?", warmth(Heat.HOT), "Il fait très chaud : le trait rouge monte à trente-cinq degrés.", listOf(warmth(Heat.ICY), warmth(Heat.MILD)), from = CP),
    water("Il gèle dehors. Quel thermomètre est-ce que je vois ?", warmth(Heat.ICY), "Il gèle : le trait rouge est sous le zéro.", listOf(warmth(Heat.HOT), warmth(Heat.MILD)), from = CP),
    water("Il fait vingt degrés. Quel thermomètre est-ce que je vois ?", warmth(Heat.MILD), "Vingt degrés : le trait rouge arrive en face du nombre vingt.", listOf(warmth(Heat.ZERO), warmth(Heat.HOT)), from = CP),
    water("À quelle température est-ce que l'eau gèle ? Quel thermomètre est-ce ?", warmth(Heat.ZERO), "L'eau gèle à zéro degré.", listOf(warmth(Heat.HOT), warmth(Heat.MILD)), drawn(Sketch.ICE_CUBE), from = CP),
)

private fun experiment(question: String, right: Face, answer: String, wrong: List<Face>, stage: Face? = null, from: SchoolLevel = MS) = Quiz(Skill.EXPERIMENTS, question, right, answer, wrong, stage, from)

/** Ce que l'on a essayé en classe : l'aimant, l'eau, la lumière, l'air. À refaire à la maison pour de vrai. */
private val EXPERIMENTS = listOf(
    experiment("Qu'est-ce que l'aimant attire ?", drawn(Sketch.NAIL), "L'aimant attire le clou, parce qu'il est en fer.", listOf(drawn(Sketch.CORK), seen("gomme"), seen("feuille")), drawn(Sketch.MAGNET)),
    experiment("Qu'est-ce que l'aimant n'attire pas ?", drawn(Sketch.CORK), "L'aimant n'attire pas le bouchon : il n'est pas en fer.", listOf(drawn(Sketch.NAIL)), drawn(Sketch.MAGNET), GS),
    experiment("À travers quoi est-ce qu'on peut voir ?", drawn(Sketch.WINDOW), "La vitre est transparente : on voit à travers.", listOf(drawn(Sketch.CARTON), seen("livre"))),
    experiment("Qu'est-ce qui disparaît quand on le remue dans l'eau ?", drawn(Sketch.SUGAR), "Le sucre se dissout dans l'eau : on ne le voit plus, mais l'eau est sucrée.", listOf(seen("bille"), drawn(Sketch.CORK))),
    experiment("Qu'est-ce qui boit l'eau quand on le pose dans une flaque ?", drawn(Sketch.SPONGE), "L'éponge absorbe l'eau.", listOf(seen("bille"), drawn(Sketch.SPOON))),
    experiment("À travers quoi est-ce qu'on ne peut pas voir ?", drawn(Sketch.CARTON), "Le carton n'est pas transparent : on ne voit pas à travers.", drawn(Sketch.WINDOW, Sketch.GLASS_EMPTY), from = GS),
    experiment("Qu'est-ce qui devient plus gros quand on souffle dedans ?", drawn(Sketch.BALLOON), "Le ballon se gonfle : on le remplit d'air.", listOf(drawn(Sketch.SPOON), seen("rocher"))),
    experiment("Qu'est-ce qui tourne quand on souffle dessus ?", drawn(Sketch.PINWHEEL), "Le moulin tourne quand on souffle dessus.", listOf(seen("rocher"), drawn(Sketch.SPOON))),
    experiment("Il fait nuit. Qu'est-ce qui nous éclaire dans la maison ?", drawn(Sketch.LAMP_ON), "La lampe allumée fait de la lumière.", listOf(drawn(Sketch.LAMP_OFF), drawn(Sketch.WINDOW))),
    experiment("Je mets un glaçon dans ma main bien chaude. Qu'est-ce qu'il devient ?", drawn(Sketch.PUDDLE), "La chaleur de la main fait fondre le glaçon : il devient de l'eau.", listOf(seen("rocher"), drawn(Sketch.SUGAR)), drawn(Sketch.ICE_CUBE)),
    experiment("Qu'est-ce qu'on peut plier sans le casser ?", drawn(Sketch.PAPER_SHEET), "Le papier se plie : on peut en faire un avion.", listOf(drawn(Sketch.SPOON), seen("bille"))),
    experiment("On lâche ces deux choses. Laquelle tombe tout doucement ?", seen("feuille"), "La feuille tombe doucement : elle est légère, et l'air la porte.", listOf(seen("rocher"))),
    experiment("Qu'est-ce qui flotte sur l'eau ?", drawn(Sketch.CORK), "Le bouchon de liège flotte.", listOf(drawn(Sketch.NAIL), seen("bille"), seen("rocher")), from = GS),
    experiment("Qu'est-ce qui coule au fond de l'eau ?", seen("bille"), "La bille est en verre : elle coule.", drawn(Sketch.CORK, Sketch.LOG), from = GS),
    experiment("Le petit clou est en fer. La grosse bûche est en bois. Laquelle de ces deux choses flotte ?", drawn(Sketch.LOG), "La bûche flotte, même si elle est lourde : elle est en bois. Le clou coule, même s'il est petit.", listOf(drawn(Sketch.NAIL)), from = GS),
    experiment("On ne le voit pas, mais il gonfle le ballon. Qu'est-ce qu'il fait tourner aussi ?", drawn(Sketch.PINWHEEL), "C'est l'air : il gonfle le ballon, et il fait tourner le moulin.", listOf(seen("rocher"), drawn(Sketch.NAIL)), drawn(Sketch.BALLOON), GS),
)

private fun green(question: String, right: Face, answer: String, wrong: List<Face>, from: SchoolLevel = MS, names: List<String> = emptyList()) = Quiz(Skill.ENVIRONMENT, question, right, answer, wrong, from = from, names = names)

private val ENVIRONMENT = listOf(
    green("Tom a fini de se laver les mains. Comment laisse-t-il le robinet ?", drawn(Sketch.TAP_OFF), "Il ferme le robinet : on ne gaspille pas l'eau.", listOf(drawn(Sketch.TAP_ON)), names = listOf("fermé", "ouvert")),
    green("On sort de la chambre. Comment laisse-t-on la lampe ?", drawn(Sketch.LAMP_OFF), "On éteint la lampe en sortant.", listOf(drawn(Sketch.LAMP_ON)), names = listOf("éteinte", "allumée")),
    green("Où est-ce qu'on jette un papier sale ?", drawn(Sketch.BIN), "On le jette à la poubelle, jamais par terre.", listOf(drawn(Sketch.LITTER)), names = listOf("à la poubelle", "par terre")),
    green("Quel dessin montre un endroit sale ?", drawn(Sketch.LITTER), "Des papiers par terre, c'est sale, et c'est mauvais pour les animaux.", listOf(drawn(Sketch.BIN))),
    green("Lina se brosse les dents. Pendant ce temps, comment laisse-t-elle le robinet ?", drawn(Sketch.TAP_OFF), "Elle le ferme pendant qu'elle se brosse les dents : l'eau est précieuse.", listOf(drawn(Sketch.TAP_ON)), names = listOf("fermé", "ouvert")),
    green("Il fait grand jour, et le soleil éclaire la chambre. Comment laisse-t-on la lampe ?", drawn(Sketch.LAMP_OFF), "On éteint la lampe : le soleil éclaire assez.", listOf(drawn(Sketch.LAMP_ON)), names = listOf("éteinte", "allumée")),
    green("La bouteille en plastique est vide. Où est-ce qu'on la met ?", drawn(Sketch.BIN), "On la met dans la poubelle du tri, jamais par terre.", listOf(drawn(Sketch.LITTER)), names = listOf("dans la poubelle", "par terre")),
    green("On a fini de jouer dehors, et il fait froid. Comment laisse-t-on la porte ?", drawn(Sketch.DOOR_SHUT), "On ferme la porte : la chaleur reste dans la maison.", listOf(drawn(Sketch.DOOR_OPEN)), names = listOf("fermée", "ouverte")),
    green("La peau de banane, où est-ce qu'on la jette ?", drawn(Sketch.BIN), "On la jette à la poubelle, ou au compost.", listOf(drawn(Sketch.LITTER)), names = listOf("à la poubelle", "par terre")),
    green("La fleur du jardin a soif. Qu'est-ce qu'on prend pour elle ?", drawn(Sketch.WATERING_CAN), "On prend l'arrosoir : une plante a besoin d'eau.", drawn(Sketch.SCISSORS, Sketch.BROOM)),
    green("Avec quoi est-ce qu'on peut faire de la terre pour le jardin ?", drawn(Sketch.PEEL), "Les épluchures deviennent de la terre : on les met au compost.", drawn(Sketch.PLASTIC_BOTTLE, Sketch.JAR), GS),
    green("Pour aller à l'école, qu'est-ce qui ne salit pas l'air ?", seen("velo"), "Le vélo ne salit pas l'air.", seen("voiture", "camion"), GS),
)

private fun rule(told: String, isGood: Boolean, answer: String, from: SchoolLevel = MS) = Quiz(
    Skill.RULES, "$told Est-ce que c'est bien ?", drawn(if (isGood) Sketch.YES else Sketch.NO), answer, listOf(drawn(if (isGood) Sketch.NO else Sketch.YES)), from = from,
    names = if (isGood) listOf("oui", "non") else listOf("non", "oui"),
)

private val RULES = listOf(
    rule("Tom pousse Lina pour passer devant.", false, "Non. Chacun attend son tour."),
    rule("Zoé prête son jouet à Sami.", true, "Oui. Prêter, cela fait plaisir à tout le monde."),
    rule("Sami se moque d'un enfant qui parle mal.", false, "Non. On ne se moque pas : on l'aide."),
    rule("Nour écoute la maîtresse quand elle parle.", true, "Oui. On écoute celui qui parle."),
    rule("Lina dit pardon, parce qu'elle a fait tomber son ami.", true, "Oui. Dire pardon aide à se réconcilier."),
    rule("Zoé range les jouets avec ses copains.", true, "Oui. Quand tout le monde range, c'est vite fini."),
    rule("Tom prend le vélo de Sami sans demander.", false, "Non. On demande d'abord, et on attend la réponse."),
    rule("Nour console un petit qui pleure.", true, "Oui. Un mot gentil, cela fait du bien."),
    rule("Sami crie très fort dans la classe.", false, "Non. Dans la classe, on parle doucement."),
    Quiz(Skill.RULES, "On veut parler en classe. Qu'est-ce qu'on fait d'abord ?", drawn(Sketch.RAISED_HAND), "On lève la main, et on attend son tour.", listOf(Face.Mood(Emotion.ANGER)), names = listOf("On lève la main.", "On crie.")),
    rule("Un grand embête un petit dans la cour. Tu vas le dire à un adulte.", true, "Oui. Demander de l'aide, c'est courageux.", GS),
    rule("Tom dit que les filles ne jouent pas au ballon.", false, "Non. Les filles et les garçons peuvent jouer à tout.", GS),
    Quiz(Skill.RULES, "La maison brûle. Qui est-ce qu'on appelle ?", drawn(Sketch.FIRE_STATION), "On appelle les pompiers.", drawn(Sketch.BAKERY, Sketch.LIBRARY), from = GS),
    rule("Tom arrache une page d'un livre de l'école.", false, "Non. Ce livre est à tout le monde : on en prend soin.", CP),
    rule("Sami frappe à la porte des toilettes avant d'entrer.", true, "Oui. Chacun a le droit d'être tranquille.", CP),
    rule("Lina part en vacances, et laisse son chat tout seul.", false, "Non. Un animal a besoin de nous chaque jour.", CP),
    rule("Un enfant n'a pas le droit d'aller à l'école.", false, "Non. Tous les enfants ont le droit d'aller à l'école.", CP),
    rule("On trouve un portefeuille, et on le garde.", false, "Non. On le rend, ou on le donne à un adulte.", CP),
)

private val PICTURES = listOf(
    Triple("un portrait", "C'est un portrait : on y voit une personne.", seen("fille", "garcon", "papi", "maman")),
    Triple("un paysage", "C'est un paysage : on y voit un endroit.", Landscape.entries.map { Face.Land(it) }),
    Triple("une nature morte", "C'est une nature morte : on y voit des objets ou des fruits, posés là.", seen("pomme", "poire", "banane", "citron")),
).let { kinds ->
    kinds.flatMap { (name, answer, images) ->
        images.mapIndexed { index, image -> Quiz(Skill.PICTURES, "Quel tableau est $name ?", Face.Framed(image), answer, (kinds.filter { it.first != name }).map { Face.Framed(it.third[index]) }) }
    }
}

private fun anthem(played: Noise, isAnthem: Boolean, answer: String) = Quiz(
    Skill.FRANCE, "Écoute cette musique. Est-ce que c'est La Marseillaise ?", drawn(if (isAnthem) Sketch.YES else Sketch.NO), answer, listOf(drawn(if (isAnthem) Sketch.NO else Sketch.YES)),
    names = if (isAnthem) listOf("oui", "non") else listOf("non", "oui"), noise = played,
)

private fun flagColor(question: String, right: String, answer: String, vararg wrong: String) = Quiz(Skill.FRANCE, question, seen(right), answer, seen(*wrong))

/** « Identifier le drapeau français ; reconnaitre La Marseillaise ». La devise s'apprend au CE1, Marianne et le 14 juillet au CM2. */
private val FRANCE = listOf(
    Quiz(Skill.FRANCE, "Où est le drapeau de la France ?", Face.Flag(Country.FRANCE), "Le drapeau de la France est bleu, blanc, rouge.", listOf(Face.Flag(Country.ITALY), Face.Flag(Country.GERMANY))),
    Quiz(Skill.FRANCE, "Quel drapeau est-ce qu'on voit devant la mairie et devant l'école ?", Face.Flag(Country.FRANCE), "On y voit le drapeau de la France : bleu, blanc, rouge.", listOf(Face.Flag(Country.SPAIN), Face.Flag(Country.JAPAN)), drawn(Sketch.TOWN_HALL)),
    Quiz(Skill.FRANCE, "C'est l'équipe de France qui joue. Quel drapeau est-ce qu'on agite pour elle ?", Face.Flag(Country.FRANCE), "Pour l'équipe de France, on agite le drapeau bleu, blanc, rouge.", listOf(Face.Flag(Country.ITALY), Face.Flag(Country.JAPAN))),
    flagColor("Quelle couleur n'est pas sur le drapeau de la France ?", "vert", "Il n'y a pas de vert sur le drapeau de la France : il est bleu, blanc, rouge.", "bleu", "rouge"),
    flagColor("Sur le drapeau de la France, quelle couleur est au milieu ?", "blanc", "Le blanc est au milieu, entre le bleu et le rouge.", "bleu", "rouge"),
    flagColor("Sur le drapeau de la France, quelle couleur vient en premier, tout à gauche ?", "bleu", "Le bleu vient en premier, puis le blanc, et enfin le rouge.", "blanc", "rouge"),
    anthem(Noise.MARSEILLAISE, true, "Oui, c'est La Marseillaise : la chanson de la France."),
    anthem(Noise.FRERE_JACQUES, false, "Non, c'est « Frère Jacques ». La Marseillaise, elle, est la chanson de la France."),
    anthem(Noise.CLAIR_DE_LUNE, false, "Non, c'est « Au clair de la lune ». La Marseillaise, elle, est la chanson de la France."),
)

/** La vue, que les photos de [FACTS] ne montrent pas. */
private val SENSES = listOf(
    Quiz(Skill.SENSES, "Avec quoi est-ce qu'on voit ?", drawn(Sketch.EYES), "On voit avec les yeux.", seen("oreille", "nez", "main"), from = MS),
    Quiz(Skill.SENSES, "Avec quoi est-ce qu'on sent si c'est doux ou si cela pique ?", drawn(Sketch.SKIN), "On le sent avec la peau, surtout celle des mains : c'est le toucher.", seen("oreille", "nez", "dent"), from = MS),
    Quiz(Skill.SENSES, "Qu'est-ce qui a un goût sucré ?", drawn(Sketch.HONEY), "Le miel est sucré : on le sent avec la langue.", listOf(drawn(Sketch.SALT), seen("rocher")), from = MS),
    Quiz(Skill.SENSES, "Qu'est-ce qui a un goût salé ?", drawn(Sketch.SALT), "Le sel est salé : on en met un tout petit peu.", listOf(seen("banane"), drawn(Sketch.HONEY)), from = MS),
    Quiz(Skill.SENSES, "Qu'est-ce qu'on peut écouter avec les oreilles ?", Face.Instrument(Sounding.DRUM), "On écoute le tambour : il fait du bruit quand on tape dessus.", seen("rocher", "iris"), from = MS),
    Quiz(Skill.SENSES, "Voici les yeux. Qu'est-ce qu'on ne peut plus faire quand on les ferme ?", drawn(Sketch.WINDOW), "Les yeux fermés, on ne voit plus. Mais on entend toujours !", listOf(seen("oreille")), drawn(Sketch.EYES), GS, listOf("regarder dehors", "entendre")),
)

/** Ce que la photo ne montre pas : les dessins des dangers, et le numéro qui sauve. Ils s'ajoutent à [FACTS]. */
private val SAFETY = listOf(
    Quiz(Skill.SAFETY, "Qu'est-ce qu'on prend seulement avec un adulte ?", drawn(Sketch.MEDICINE), "On ne prend jamais un médicament tout seul.", seen("pomme", "pain")),
    Quiz(Skill.SAFETY, "Où est-ce qu'il est très dangereux de mettre les doigts ?", drawn(Sketch.SOCKET), "Jamais les doigts dans une prise : c'est très dangereux.", seen("gant", "sac")),
    Quiz(Skill.SAFETY, "Qu'est-ce qui coupe, et qu'on laisse aux adultes ?", drawn(Sketch.KNIFE), "Le couteau pointu coupe : on le laisse aux adultes.", drawn(Sketch.SPOON, Sketch.SPONGE)),
    Quiz(Skill.SAFETY, "Où est-ce qu'on traverse la rue, en donnant la main ?", drawn(Sketch.CROSSWALK), "On traverse sur le passage piéton, en donnant la main.", seen("voiture", "bus")),
    Quiz(Skill.SAFETY, "Avec quoi est-ce qu'il est interdit de jouer, parce que cela fait du feu ?", drawn(Sketch.MATCHES), "On ne joue jamais avec les allumettes : cela brûle.", listOf(Face.Ball, seen("livre"))),
    Quiz(Skill.SAFETY, "Quel dessin veut dire : attention, poison ?", drawn(Sketch.POISON_SIGN), "La tête de mort veut dire poison : on ne touche pas, et on ne goûte pas.", drawn(Sketch.FIRE_SIGN, Sketch.SHOCK_SIGN), from = GS),
    Quiz(Skill.SAFETY, "Quel dessin veut dire : attention, cela peut prendre feu ?", drawn(Sketch.FIRE_SIGN), "La flamme veut dire que cela brûle très vite.", drawn(Sketch.POISON_SIGN, Sketch.SHOCK_SIGN), from = GS),
    Quiz(Skill.SAFETY, "Quel dessin veut dire : attention, électricité ?", drawn(Sketch.SHOCK_SIGN), "L'éclair veut dire électricité : on ne touche pas.", drawn(Sketch.POISON_SIGN, Sketch.FIRE_SIGN), from = GS),
    Quiz(Skill.SAFETY, "Quelqu'un est blessé, et aucun adulte ne peut aider. Qu'est-ce qu'on fait ?", drawn(Sketch.EMERGENCY_CALL), "On appelle le 112. On dit son nom, où l'on est, et ce qui se passe.", listOf(drawn(Sketch.MATCHES)), from = GS),
)

internal val WORLD_QUIZZES: List<Quiz> =
    YOUNG_ANIMALS + ANIMAL_LIFE + LIFE_CYCLE + LIVING + JOINTS + FOOD + TOOLS + MAKING + WATER + EXPERIMENTS + ENVIRONMENT + RULES + PICTURES + FRANCE + SENSES + SAFETY

/** « du chien », « de la poule », « de l'ours ». */
internal fun of(theThing: String): String = if (theThing.startsWith("le ")) "du ${theThing.drop(3)}" else "de $theThing"

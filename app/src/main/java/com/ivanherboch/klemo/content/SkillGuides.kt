package com.ivanherboch.klemo.content

/**
 * Un savoir-faire expliqué aux parents, sans jargon. [aim] : ce que l'enfant apprend, une phrase qui commence par un verbe ; [why] : à quoi cela sert ;
 * [home] : une idée de quelques minutes, sans écran. Sur le modèle des fiches « Ce que votre enfant va apprendre » du ministère (voir `docs/audit-pedagogique.md`).
 */
class SkillGuide(val aim: String, val why: String, val home: String)

/** Quand une idée « à la maison » tombe bien : aucune ne demande de s'asseoir pour travailler. */
enum class HomePlace(val label: String) {
    KITCHEN("À table ou en cuisine"),
    INSIDE("À la maison, en cinq minutes"),
    OUTSIDE("En sortie"),
}

val Skill.homePlace: HomePlace
    get() = when (this) {
        Skill.VOCABULARY, Skill.COUNT_SYLLABLES, Skill.QUANTITY, Skill.GIVE, Skill.SEATS, Skill.COMPARE, Skill.DECOMPOSE, Skill.SHARE, Skill.PROBLEM, Skill.TENS, Skill.PATTERN, Skill.WEIGHT,
        Skill.SOLIDS, Skill.WRITINGS, Skill.WRITE_LETTER, Skill.SENSES, Skill.HEALTH, Skill.FOOD, Skill.THINGS, Skill.MAKING, Skill.WATER, Skill.CLOCK, Skill.TIME,
        -> HomePlace.KITCHEN
        Skill.FIRST_SYLLABLE, Skill.LETTER, Skill.DIGIT, Skill.COUNTING, Skill.MONEY, Skill.SHAPE, Skill.LANDSCAPE, Skill.TOWN, Skill.ANIMALS, Skill.YOUNG_ANIMALS, Skill.PLANTS, Skill.LIVING,
        Skill.SAFETY, Skill.FRANCE, Skill.HEAR_SOUND, Skill.LENGTH,
        -> HomePlace.OUTSIDE
        else -> HomePlace.INSIDE
    }

val Skill.guide: SkillGuide
    get() = when (this) {
        // ---- Parler et comprendre ----
        Skill.VOCABULARY -> SkillGuide(
            "Retrouver l'image du mot qu'on entend, et apprendre des mots nouveaux.",
            "Plus un enfant connaît de mots, mieux il comprend ce qu'on lui dit, puis ce qu'il lira.",
            "Nommez ce que vous voyez et ce que vous faites, avec le mot précis : « la louche », « éplucher », « tiède ».",
        )
        Skill.CATEGORY -> SkillGuide(
            "Mettre ensemble les mots qui vont ensemble : les fruits, les vêtements, les animaux.",
            "Des mots rangés par famille se retiennent mieux et se retrouvent plus vite.",
            "En rangeant les courses ou le linge : « Qu'est-ce qui va ensemble ? Et ça, où le range-t-on ? »",
        )
        Skill.CLOSE_WORDS -> SkillGuide(
            "Ne pas confondre, à l'oreille, deux mots presque pareils comme « gâteau » et « bateau ».",
            "Bien entendre la différence aide à bien prononcer, puis à lire sans se tromper de lettre.",
            "Dites « poule », puis « boule », et faites montrer ou dessiner le bon mot.",
        )
        Skill.EMOTIONS -> SkillGuide(
            "Reconnaître une émotion, comme la joie, la tristesse ou la colère, sur un visage ou d'après ce qui arrive.",
            "Mettre un mot sur ce qu'on ressent aide à s'apaiser, et à comprendre les autres.",
            "En lisant une histoire, arrêtez-vous : « Comment se sent ce personnage ? À quoi le vois-tu ? »",
        )
        Skill.STORY -> SkillGuide(
            "Écouter une courte histoire, puis dire de qui elle parle et ce qui s'est passé.",
            "Comprendre une histoire qu'on écoute prépare à comprendre celles qu'on lira seul.",
            "Lisez une histoire, puis laissez votre enfant la raconter à son tour, avec les images.",
        )
        Skill.SENTENCE -> SkillGuide(
            "Comprendre toute une phrase : qui fait quoi, à quel moment, et pourquoi.",
            "De petits mots comme « elles », « avant » ou « parce que » changent tout le sens d'une phrase.",
            "Donnez une consigne en deux temps : « Avant de mettre ton manteau, range tes chaussons. »",
        )
        Skill.SYNONYMS -> SkillGuide(
            "Découvrir que deux mots différents peuvent dire la même chose : un vélo, une bicyclette.",
            "Connaître plusieurs mots pour une même chose permet de parler avec plus de précision.",
            "Quand votre enfant dit un mot, offrez-en un autre : « Oui, il est très grand, ce camion : il est immense ! »",
        )
        Skill.MEANINGS -> SkillGuide(
            "Comprendre qu'un même mot peut avoir plusieurs sens : la souris qui grignote, et celle de l'ordinateur.",
            "C'est toute la phrase qui donne le sens d'un mot : il faut l'écouter jusqu'au bout.",
            "Cherchez ensemble les deux sens de « glace », de « feuille » ou de « pièce ».",
        )
        Skill.WORD_FAMILY -> SkillGuide(
            "Deviner un mot nouveau grâce à un mot connu qu'on y entend : fromage, fromagerie.",
            "Cette astuce servira pendant toute l'école, pour comprendre les mots comme pour les écrire.",
            "Jouez aux familles de mots : dent, dentiste, dentifrice. Qui en trouve d'autres ?",
        )
        Skill.CHARACTERS -> SkillGuide(
            "Reconnaître le loup, la sorcière ou la princesse des contes, et ce qu'on attend de chacun.",
            "Connaître ces personnages aide à deviner la suite d'une histoire, et à en inventer.",
            "Lisez deux contes avec un loup, puis comparez : « Était-ce le même loup dans les deux ? »",
        )
        Skill.OPPOSITES -> SkillGuide(
            "Trouver le contraire d'un mot : plein et vide, par exemple.",
            "Chercher le contraire oblige à bien comprendre le mot de départ.",
            "À tour de rôle, l'un dit un mot et l'autre son contraire : chaud, lent, ouvert, dehors.",
        )

        // ---- Entendre les sons des mots ----
        Skill.BEAT_SYLLABLES -> SkillGuide(
            "Taper dans ses mains pour chaque morceau d'un mot : la-pin.",
            "Entendre les morceaux d'un mot est un premier pas vers la lecture.",
            "Frappez ensemble les prénoms de la famille, un coup par morceau.",
        )
        Skill.HEAR_NOISE -> SkillGuide(
            "Deviner, sans le voir, ce qui fait un bruit : un tambour, un train, un téléphone.",
            "Écouter avec attention s'apprend, et il en faudra pour distinguer les sons des mots.",
            "Les yeux fermés, faites deviner un bruit de la maison : l'eau, les clés, une porte.",
        )
        Skill.NUANCE -> SkillGuide(
            "Comparer deux sons : lequel est le plus fort, le plus aigu, le plus rapide ?",
            "Cette écoute plus fine sert en musique, et bientôt pour les sons des mots.",
            "Chantez une même comptine tout doucement, puis fort, puis très lentement.",
        )
        Skill.COUNT_SYLLABLES -> SkillGuide(
            "Dire combien de morceaux on entend dans un mot : trois dans « pan-ta-lon ».",
            "Découper les mots à l'oral prépare à les lire et à les écrire morceau par morceau.",
            "À table, comptez les morceaux des mots en les frappant : cho-co-lat, ra-dis, pain.",
        )
        Skill.JOIN_SYLLABLES -> SkillGuide(
            "Retrouver un mot qu'on entend en morceaux : « la… pin », c'est lapin.",
            "Lire, ce sera justement cela : assembler des morceaux pour en faire un mot.",
            "Parlez comme un robot, « Où est ton man-teau ? », et laissez deviner le mot.",
        )
        Skill.FIRST_SYLLABLE -> SkillGuide(
            "Entendre que « lapin » et « lama » commencent par le même morceau : « la ».",
            "Comparer le début des mots affine l'oreille, avant de passer aux lettres.",
            "En voiture, demandez : « Quels mots commencent comme maison ? »",
        )
        Skill.CHANGE_SYLLABLES -> SkillGuide(
            "Jouer avec les morceaux d'un mot : dans « chapeau », sans « peau », il reste « chat ».",
            "On découvre qu'un mot est fait de morceaux, qu'on peut enlever, ajouter ou échanger.",
            "Demandez : « Je dis camion. J'enlève ca. Que reste-t-il ? »",
        )
        Skill.RHYME -> SkillGuide(
            "Entendre que deux mots finissent pareil : bateau, chapeau.",
            "Les rimes apprennent à écouter la fin des mots, et pas seulement leur début.",
            "Arrêtez une comptine connue juste avant la rime, et laissez votre enfant la dire.",
        )
        Skill.FIRST_SOUND -> SkillGuide(
            "Entendre le tout premier son d'un mot : « a » dans avion.",
            "Il faut entendre les sons un par un pour pouvoir les relier aux lettres.",
            "Cherchez des mots qui commencent par le même son que son prénom.",
        )
        Skill.HEAR_SOUND -> SkillGuide(
            "Dire si l'on entend un son dans un mot : y a-t-il « ou » dans mouton ?",
            "Pour écrire un mot, on cherche d'abord les sons qu'on y entend.",
            "Choisissez un son le matin, « ou » par exemple, et cherchez-le dans les mots de la journée.",
        )
        Skill.LOCATE_SOUND -> SkillGuide(
            "Dire où l'on entend un son dans un mot : au début, au milieu ou à la fin.",
            "Pour écrire un mot, il faut savoir dans quel ordre viennent ses sons.",
            "Posez deux bols, un pour le début et un pour la fin : où va le jeton pour le « i » de souris ?",
        )

        // ---- Lettres, lire et écrire ----
        Skill.FIRST_NAME -> SkillGuide(
            "Retrouver son prénom écrit parmi d'autres, d'abord grâce à sa première lettre.",
            "C'est souvent le premier mot écrit qu'un enfant reconnaît, et il lui donne ses premières lettres.",
            "Écrivez son prénom en capitales sur ses dessins, devant votre enfant.",
        )
        Skill.WRITINGS -> SkillGuide(
            "Savoir à quoi sert un écrit : une recette pour cuisiner, une lettre pour donner des nouvelles.",
            "On a envie de lire et d'écrire quand on sait à quoi cela sert.",
            "Écrivez la liste de courses devant votre enfant, en disant tout haut ce que vous écrivez.",
        )
        Skill.LETTER -> SkillGuide(
            "Reconnaître une lettre parmi d'autres, et connaître son nom, puis le son qu'elle fait.",
            "Connaître les lettres et leurs sons est ce qui permettra d'apprendre à lire.",
            "Cherchez une lettre de son prénom sur les paquets, les panneaux et les livres.",
        )
        Skill.LETTER_TWINS -> SkillGuide(
            "Retrouver une même lettre en capitales, comme dans les livres, et en écriture attachée.",
            "À l'école et dans les livres, votre enfant rencontrera ces trois écritures.",
            "Écrivez un même mot en capitales, puis en lettres attachées, et reliez les lettres pareilles.",
        )
        Skill.TRACE_LINES -> SkillGuide(
            "Suivre du doigt des traits, des cercles et des boucles.",
            "Ces gestes préparent la main à l'écriture.",
            "Donnez un gros feutre ou un pinceau, et tracez ensemble de grands cercles.",
        )
        Skill.TRACE_LETTER -> SkillGuide(
            "Suivre du doigt le chemin d'une lettre, en partant du bon endroit.",
            "Un geste appris dans le bon sens devient ensuite rapide et facile.",
            "Refaites la même lettre au crayon sur une feuille : c'est là que l'écriture s'apprend vraiment.",
        )
        Skill.WRITE_LETTER -> SkillGuide(
            "Écrire une lettre de mémoire, sans modèle à suivre.",
            "Écrire une lettre aide aussi à la reconnaître quand on lit.",
            "Faites écrire la lettre dans la farine ou dans la buée d'une vitre, puis au crayon.",
        )
        Skill.SPELL -> SkillGuide(
            "Remettre les lettres d'un mot dans le bon ordre.",
            "On découvre que l'ordre des lettres compte : si on le change, ce n'est plus le même mot.",
            "Avec des lettres aimantées ou en papier, refaites un mot court à partir d'un modèle.",
        )
        Skill.SYLLABLE -> SkillGuide(
            "Lire une syllabe : m et a, cela fait « ma ».",
            "Quand on sait assembler deux lettres, on peut lire des mots qu'on n'a jamais vus.",
            "Écrivez « ma », « mi », « mo » sur des papiers. Piochez-en un, et lisez-le ensemble.",
        )
        Skill.WRITE_SYLLABLE -> SkillGuide(
            "Écrire une syllabe qu'on entend, en choisissant ses lettres.",
            "Lire et écrire s'apprennent ensemble : chacun aide l'autre.",
            "Dites une syllabe simple, « la » ou « ri », et laissez votre enfant l'écrire.",
        )
        Skill.WORD -> SkillGuide(
            "Lire un mot en entier, et retrouver son image.",
            "Un mot lu plusieurs fois finit par se reconnaître d'un coup d'œil.",
            "Faites lire un ou deux mots courts dans le livre du soir, puis continuez l'histoire vous-même.",
        )
        Skill.WRITE_WORD -> SkillGuide(
            "Écrire un mot en mettant ses syllabes dans l'ordre.",
            "Écrire un mot oblige à en écouter tous les sons.",
            "Demandez d'épeler un mot étudié en classe, puis de l'écrire sans le modèle.",
        )
        Skill.ALPHABET -> SkillGuide(
            "Connaître l'ordre des lettres, et reconnaître les accents.",
            "L'ordre des lettres sert à chercher un mot dans un dictionnaire.",
            "Rangez les prénoms de la famille dans l'ordre de l'alphabet.",
        )
        Skill.AGREEMENT -> SkillGuide(
            "Choisir entre « un », « une » et « des », et mettre un s quand il y en a plusieurs.",
            "Ce s ne s'entend pas : il faut y penser pour bien écrire.",
            "Écrivez « la pomme », puis « les pommes », et cherchez ensemble ce qui a changé.",
        )
        Skill.READ_SENTENCE -> SkillGuide(
            "Lire une phrase jusqu'au point, et comprendre ce qu'elle raconte.",
            "Lire, c'est comprendre : dire les mots à voix haute n'est que la première moitié.",
            "Laissez un petit mot à lire sur la table, avec des mots faciles : « Le lama a ri. »",
        )
        Skill.ORDER_SENTENCE -> SkillGuide(
            "Remettre des mots dans l'ordre pour en faire une phrase.",
            "On comprend comment une phrase est construite, avant d'en écrire soi-même.",
            "Écrivez une petite phrase, découpez ses mots, mélangez-les, puis reconstruisez-la.",
        )
        Skill.PUNCTUATION -> SkillGuide(
            "Voir qu'une phrase commence par une majuscule et finit par un point, ou un point d'interrogation.",
            "Ces signes disent où s'arrêter, et comment lire à voix haute.",
            "En lisant, faites montrer du doigt les majuscules et les points.",
        )

        // ---- Les nombres ----
        Skill.QUANTITY -> SkillGuide(
            "Dire combien il y a d'objets, en les comptant ou d'un coup d'œil.",
            "Comprendre ce que « trois » veut dire est plus utile que réciter les nombres très loin.",
            "Faites mettre la table : « Prends trois fourchettes. »",
        )
        Skill.GIVE -> SkillGuide(
            "Prendre exactement le nombre d'objets demandé.",
            "Il faut garder le nombre en tête, et savoir s'arrêter : c'est plus difficile que de compter.",
            "En cuisinant : « Donne-moi deux carottes. Et maintenant, encore une. »",
        )
        Skill.SEATS -> SkillGuide(
            "Apporter juste ce qu'il faut : un voyageur sur chaque siège, sans en oublier.",
            "C'est une première façon de se servir des nombres, avant même de bien compter.",
            "Demandez une serviette pour chaque personne, à rapporter en un seul voyage.",
        )
        Skill.SAME_QUANTITY -> SkillGuide(
            "Trouver où il y en a autant, même si les objets sont différents.",
            "Trois pommes ou trois poires, c'est toujours trois : le nombre ne dépend pas des objets.",
            "Construisez une tour, et demandez-en une autre avec autant de cubes.",
        )
        Skill.COMPARE -> SkillGuide(
            "Dire où il y en a le plus, et où il y en a le moins.",
            "Comparer donne du sens aux nombres, bien avant le calcul.",
            "Au goûter : « Qui a le plus de raisins ? Comment peut-on en être sûrs ? »",
        )
        Skill.DIGIT -> SkillGuide(
            "Lire un chiffre, et savoir quelle quantité il montre.",
            "Les chiffres permettent de garder un nombre et de le dire aux autres.",
            "Lisez ensemble les chiffres de l'ascenseur, des portes ou des pages d'un livre.",
        )
        Skill.TRACE_DIGIT -> SkillGuide(
            "Suivre du doigt le chemin d'un chiffre, en partant du bon endroit.",
            "Un chiffre tracé dans le bon sens s'écrit ensuite vite, sans y penser.",
            "Tracez un chiffre dans le dos de votre enfant : lequel est-ce ? Puis échangez.",
        )
        Skill.WRITE_NUMBER -> SkillGuide(
            "Compter des objets, puis écrire leur nombre en chiffres.",
            "Écrire un nombre, c'est garder la trace de ce qu'on a compté.",
            "Pendant un jeu, faites noter les points de chacun sur une feuille.",
        )
        Skill.COUNTING -> SkillGuide(
            "Dire les nombres dans l'ordre, sans en sauter.",
            "Cette suite se sait par cœur : elle sert ensuite à compter les objets.",
            "Comptez les marches de l'escalier, à voix haute.",
        )
        Skill.ONE_MORE -> SkillGuide(
            "Comprendre qu'avec un objet de plus, on passe au nombre suivant.",
            "C'est ainsi que tous les nombres se construisent.",
            "Mettez deux petites voitures dans une boîte, puis une autre : « Combien, sans regarder ? »",
        )
        Skill.DECOMPOSE -> SkillGuide(
            "Trouver combien d'objets sont cachés, quand on sait combien il y en a en tout.",
            "Savoir que 5, c'est 3 et encore 2, prépare directement au calcul.",
            "Montrez cinq pâtes, cachez-en quelques-unes dans votre main, et faites deviner combien.",
        )
        Skill.CALCULATE -> SkillGuide(
            "Trouver combien il y en a quand on en ajoute, ou quand on en enlève.",
            "On comprend d'abord avec des objets ; les signes + et − viennent après.",
            "Lancez deux dés, et cherchez combien cela fait en tout.",
        )
        Skill.SHARE -> SkillGuide(
            "Donner la même chose à chacun, et voir si un partage est juste.",
            "C'est la première idée de la division, bien avant ce mot.",
            "Faites partager des biscuits entre deux assiettes, puis vérifiez ensemble que c'est juste.",
        )
        Skill.NUMBER_LINE -> SkillGuide(
            "Savoir quel nombre vient juste avant ou juste après un autre.",
            "Se repérer dans la suite des nombres aide à les comparer et à calculer.",
            "Cachez un nombre du calendrier avec le doigt : « Lequel est-ce ? »",
        )
        Skill.RANK -> SkillGuide(
            "Trouver le premier, le deuxième, le troisième d'une file.",
            "Un nombre peut aussi dire une place, et pas seulement une quantité.",
            "En rangeant des petites voitures en file : « Laquelle est la troisième ? »",
        )
        Skill.MOVE -> SkillGuide(
            "Avancer ou reculer un pion du bon nombre de cases.",
            "Avancer, c'est déjà ajouter ; reculer, c'est déjà enlever.",
            "Jouez au jeu de l'oie ou aux petits chevaux.",
        )
        Skill.PROBLEM -> SkillGuide(
            "Répondre à une petite histoire : on en ajoute, on en enlève, combien y en a-t-il maintenant ?",
            "Résoudre un problème, c'est comprendre l'histoire avant de compter.",
            "Posez de vraies questions : « Nous sommes trois, et mamie arrive. Combien d'assiettes ? »",
        )
        Skill.GROUPS -> SkillGuide(
            "Compter des paquets pareils : deux assiettes de deux pommes, cela fait quatre.",
            "C'est le tout début de la multiplication.",
            "Rangez les chaussettes par deux, puis comptez les paires, et enfin les chaussettes.",
        )
        Skill.DOUBLES -> SkillGuide(
            "Savoir que deux et deux font quatre, et retrouver le double d'un nombre.",
            "Les doubles connus par cœur rendent les autres calculs plus faciles.",
            "Lancez deux dés : dès qu'ils sont pareils, on dit vite combien cela fait.",
        )
        Skill.COMPARE_NUMBERS -> SkillGuide(
            "Dire lequel de deux nombres écrits est le plus grand.",
            "On compare alors sans voir les objets : c'est un pas important.",
            "Jouez à la bataille avec les cartes de un à dix.",
        )
        Skill.TENS -> SkillGuide(
            "Voir que 23, c'est deux paquets de dix, et trois tout seuls.",
            "Toute notre façon d'écrire les nombres repose sur ces paquets de dix.",
            "Comptez un gros tas de pâtes en faisant des paquets de dix.",
        )
        Skill.NUMBER_WORDS -> SkillGuide(
            "Lire un nombre écrit en lettres : « douze », c'est 12.",
            "On écrit les nombres des deux façons, dans les livres comme dans les exercices.",
            "Écrivez des nombres en lettres sur des papiers, et retrouvez leur écriture en chiffres.",
        )
        Skill.TABLES -> SkillGuide(
            "Calculer une petite addition ou une soustraction, et trouver ce qui manque pour faire dix.",
            "Les calculs sus par cœur laissent l'esprit libre pour les problèmes.",
            "Posez trois calculs par jour, de vive voix : « Huit, et combien pour faire dix ? »",
        )
        Skill.MONEY -> SkillGuide(
            "Compter des euros, payer juste, et trouver la monnaie rendue.",
            "C'est du calcul qui sert pour de vrai.",
            "Jouez à la marchande, ou laissez votre enfant payer le pain avec des pièces.",
        )

        // ---- Formes, tailles et motifs ----
        Skill.SHAPE -> SkillGuide(
            "Reconnaître une forme, comme le triangle ou le carré, quelles que soient sa taille et sa couleur.",
            "Regarder une forme de près apprend à observer et à décrire.",
            "Cherchez ensemble des formes autour de vous : une fenêtre, une assiette, un panneau.",
        )
        Skill.DRAW_SHAPE -> SkillGuide(
            "Dessiner une forme : un rond, un carré, un triangle.",
            "Pour la dessiner, il faut bien voir ses côtés et ses coins, et guider sa main.",
            "Dessinez une maison ou un train rien qu'avec des formes.",
        )
        Skill.ASSEMBLY -> SkillGuide(
            "Refaire une image avec des formes, en les plaçant comme sur le modèle.",
            "On apprend à voir les pièces d'un tout, et la place de chacune.",
            "Faites un puzzle, ou copiez ensemble une construction en cubes.",
        )
        Skill.PATTERN -> SkillGuide(
            "Trouver ce qui se répète dans un collier, et le continuer : rouge, bleu, rouge, bleu…",
            "Chercher une règle qui se répète, c'est déjà faire des mathématiques.",
            "Commencez une suite avec des gommettes ou des pâtes, et demandez ce qui vient après.",
        )
        Skill.LENGTH -> SkillGuide(
            "Dire lequel de deux objets est le plus long ou le plus court.",
            "Pour comparer, il faut les aligner : c'est la base de toute mesure.",
            "Comparez deux écharpes ou deux bâtons, en les alignant d'un côté.",
        )
        Skill.SORT_SIZE -> SkillGuide(
            "Ranger des crayons du plus court au plus long.",
            "Ranger demande de comparer plusieurs objets entre eux, et pas seulement deux.",
            "Rangez les chaussures de la famille, de la plus petite à la plus grande.",
        )
        Skill.WEIGHT -> SkillGuide(
            "Dire lequel est le plus lourd, d'après la balance et non d'après la taille.",
            "Ce qui est gros n'est pas toujours lourd : il faut vérifier.",
            "Faites soupeser un coussin et une boîte de conserve : lequel est le plus lourd ?",
        )
        Skill.SOLIDS -> SkillGuide(
            "Reconnaître un cube, une boule ou un cylindre dans les objets de tous les jours.",
            "Tourner ces formes dans ses mains aide à comprendre l'espace.",
            "Dans la cuisine, cherchez ce qui roule et ce qui s'empile.",
        )
        Skill.CORNERS -> SkillGuide(
            "Compter les côtés et les sommets d'une figure, et voir si des points sont alignés.",
            "On reconnaît alors une figure à ce qui la définit, et plus seulement à son allure.",
            "Tracez un rectangle à la règle, puis comptez ensemble ses côtés et ses coins.",
        )
        Skill.MEASURE -> SkillGuide(
            "Lire une longueur sur une règle, en centimètres.",
            "Mesurer permet de comparer des objets qu'on ne peut pas mettre côte à côte.",
            "Mesurez un crayon, un livre, une main, en partant bien du zéro.",
        )
        Skill.DATA -> SkillGuide(
            "Lire un petit tableau ou un graphique : combien d'enfants ont choisi la pomme ?",
            "On en rencontre partout, et ils répondent d'un coup d'œil à une question.",
            "Notez la météo de la semaine dans un tableau, puis comptez les jours de soleil.",
        )

        // ---- Le temps et l'espace ----
        Skill.TIME -> SkillGuide(
            "Reconnaître le jour et la nuit, puis les saisons.",
            "Ces repères aident à comprendre le temps qui passe, et à savoir ce qui va arriver.",
            "Donnez des repères dans la journée : « Ce midi, nous avons mangé chez mamie. »",
        )
        Skill.SEQUENCE -> SkillGuide(
            "Mettre des images dans l'ordre : ce qui se passe avant, et ce qui vient après.",
            "Raconter dans l'ordre, c'est se faire comprendre.",
            "Le soir, racontez ensemble la journée : d'abord, ensuite, à la fin.",
        )
        Skill.WEEK -> SkillGuide(
            "Dire les sept jours de la semaine dans l'ordre.",
            "Ces repères aident à attendre, et à savoir ce qui est prévu.",
            "Chaque matin, dites ensemble quel jour on est, et ce que l'on fera.",
        )
        Skill.MONTHS -> SkillGuide(
            "Dire les douze mois de l'année dans l'ordre.",
            "Les mois aident à situer un anniversaire, des vacances ou une saison.",
            "Regardez un calendrier pour y trouver les anniversaires de la famille.",
        )
        Skill.DAY_MOMENTS -> SkillGuide(
            "Savoir ce que l'on fait le matin, le midi et le soir.",
            "Se repérer dans sa journée rassure, et aide à la raconter.",
            "Demandez : « C'est le soir. Qu'est-ce qu'on fait maintenant ? Et demain matin ? »",
        )
        Skill.CALENDAR -> SkillGuide(
            "Savoir quel jour c'était hier, et quel jour ce sera demain.",
            "« Hier » et « demain » changent chaque jour : c'est long à comprendre, et c'est normal.",
            "Barrez les jours sur un calendrier jusqu'à une fête que votre enfant attend.",
        )
        Skill.DURATION -> SkillGuide(
            "Dire ce qui dure longtemps, et ce qui va vite.",
            "Le temps ne se voit pas : on apprend à le sentir, puis à le mesurer.",
            "Mettez un minuteur : « En deux minutes, arrivons-nous à ranger les cubes ? »",
        )
        Skill.PAST -> SkillGuide(
            "Voir ce qui a changé entre autrefois et aujourd'hui.",
            "C'est une première idée de l'histoire.",
            "Regardez de vieilles photos de famille, et cherchez ce qui a changé.",
        )
        Skill.CLOCK -> SkillGuide(
            "Lire l'heure sur une horloge à aiguilles, quand il est une heure juste.",
            "Savoir l'heure aide à s'organiser sans demander à un adulte.",
            "Regardez l'horloge ensemble aux grands moments : « Il est midi, on mange. »",
        )
        Skill.PLACE -> SkillGuide(
            "Dire où se trouve un objet : sur, sous, à côté.",
            "Ces petits mots servent à se repérer, et à comprendre les consignes.",
            "Cachez un doudou, et guidez votre enfant seulement avec des mots : « sous le coussin ».",
        )
        Skill.LEFT_RIGHT -> SkillGuide(
            "Reconnaître sa gauche et sa droite.",
            "Cela sert à s'orienter, et à lire et écrire dans le bon sens.",
            "En mettant les chaussures ou les gants : « D'abord le pied gauche. »",
        )
        Skill.PATH -> SkillGuide(
            "Suivre un chemin indiqué par des flèches, case par case.",
            "On apprend à prévoir un déplacement avant de le faire.",
            "Posez des flèches en papier par terre, et suivez-les jusqu'à un trésor.",
        )
        Skill.LANDSCAPE -> SkillGuide(
            "Distinguer la mer, la montagne, la campagne et la ville.",
            "Ces mots ouvrent sur le monde, au-delà de ce que l'on voit chaque jour.",
            "En voyage ou dans un livre : « Où est-on ? À quoi le vois-tu ? »",
        )
        Skill.TOWN -> SkillGuide(
            "Savoir à quoi servent les lieux proches : la cantine, la boulangerie, la pharmacie.",
            "Connaître son quartier aide à s'y repérer.",
            "Sur le chemin de l'école, nommez les bâtiments et ce que l'on y fait.",
        )
        Skill.PLAN -> SkillGuide(
            "Reconnaître un objet ou un lieu vu d'en haut, comme sur un plan.",
            "Lire un plan demande d'imaginer un lieu d'un autre point de vue que le sien.",
            "Dessinez ensemble le plan de sa chambre : où est le lit ? et la porte ?",
        )
        Skill.GLOBE -> SkillGuide(
            "Découvrir la Terre, ses mers et ses continents, et y trouver la France.",
            "C'est une première image du monde entier.",
            "Sur une carte du monde, cherchez la France, puis un pays dont vous avez parlé.",
        )

        // ---- Découvrir le monde ----
        Skill.ANIMALS -> SkillGuide(
            "Nommer des animaux, et dire ce qu'ils ont : des plumes, des poils, des écailles.",
            "Observer, nommer et comparer : les sciences commencent ainsi.",
            "Dehors, observez une fourmi ou un oiseau : combien de pattes ? des ailes ?",
        )
        Skill.YOUNG_ANIMALS -> SkillGuide(
            "Nommer le petit, la femelle et le mâle : le poussin, la poule et le coq.",
            "On comprend que les animaux, eux aussi, naissent et grandissent.",
            "Dans un livre ou à la ferme, cherchez les petits et leurs parents.",
        )
        Skill.ANIMAL_LIFE -> SkillGuide(
            "Savoir ce que mangent les animaux, comment ils se déplacent et où ils vivent.",
            "On découvre que chaque animal a des besoins, et sa façon de vivre.",
            "Choisissez un animal, et cherchez ensemble : que mange-t-il ? où dort-il ?",
        )
        Skill.LIFE_CYCLE -> SkillGuide(
            "Mettre dans l'ordre les étapes d'une vie, de la naissance à l'âge adulte.",
            "Tout ce qui est vivant naît, grandit et change.",
            "Plantez une graine, et prenez-en soin ensemble jour après jour.",
        )
        Skill.PLANTS -> SkillGuide(
            "Nommer les parties d'une fleur et d'un arbre.",
            "Avoir le mot juste aide à mieux regarder.",
            "Au jardin ou au marché, cherchez une racine, une tige et une feuille.",
        )
        Skill.LIVING -> SkillGuide(
            "Dire ce qui est vivant et ce qui ne l'est pas, et pourquoi.",
            "Une voiture bouge, mais elle ne vit pas : il faut chercher ce qui naît, se nourrit et grandit.",
            "En promenade : « Cet arbre est-il vivant ? Et ce caillou ? »",
        )
        Skill.BODY -> SkillGuide(
            "Montrer et nommer les parties du corps, et les membres de la famille.",
            "Cela aide à parler de soi, et à dire où l'on a mal.",
            "Nommez les parties du corps pendant le bain.",
        )
        Skill.JOINTS -> SkillGuide(
            "Nommer ce qui se plie : le genou, le coude, la cheville.",
            "Mieux connaître son corps aide à mieux le faire bouger.",
            "Jouez à « Jacques a dit » : plie le coude, touche ta cheville.",
        )
        Skill.SENSES -> SkillGuide(
            "Relier les yeux, les oreilles, le nez, la langue et la peau à ce qu'ils font sentir.",
            "C'est avec ses cinq sens qu'on découvre le monde.",
            "Les yeux fermés, faites reconnaître un fruit au toucher, puis à l'odeur.",
        )
        Skill.HEALTH -> SkillGuide(
            "Connaître les bons gestes : se laver les mains, se brosser les dents, bien dormir.",
            "Quand on sait à quoi sert un geste, on le fait plus volontiers.",
            "Avant de manger, demandez : « Pourquoi se lave-t-on les mains ? »",
        )
        Skill.FOOD -> SkillGuide(
            "Savoir d'où vient ce que l'on mange : le lait, la farine, les œufs.",
            "Mieux connaître les aliments aide à bien se nourrir.",
            "En cuisinant, cherchez ce qui vient d'une plante, et ce qui vient d'un animal.",
        )
        Skill.THINGS -> SkillGuide(
            "Dire à quoi sert un objet : la brosse à se coiffer, le stylo à écrire.",
            "Expliquer à quoi sert un objet apprend à parler avec précision.",
            "Jouez aux devinettes : « C'est dans la cuisine, et cela sert à manger la soupe. »",
        )
        Skill.TOOLS -> SkillGuide(
            "Choisir ce qu'il faut pour couper, arroser, peindre ou balayer.",
            "Choisir le bon outil avant de commencer, c'est déjà prévoir ce que l'on va faire.",
            "Confiez de vrais outils à sa taille : une éponge, un petit arrosoir, des ciseaux à bouts ronds.",
        )
        Skill.MAKING -> SkillGuide(
            "Suivre les étapes d'une fabrication, et savoir avec quoi un objet est fait.",
            "Fabriquer demande de prévoir ce qui vient en premier.",
            "Suivez ensemble une recette ou un pliage, une étape après l'autre.",
        )
        Skill.MATTER -> SkillGuide(
            "Reconnaître de quoi un objet est fait : du bois, du papier, de la laine, du verre.",
            "La matière explique pourquoi un objet casse, se plie ou tient chaud.",
            "Touchez et comparez des objets : est-ce froid, lisse, mou, dur ?",
        )
        Skill.WATER -> SkillGuide(
            "Comprendre que la glace est de l'eau, et ce qui se passe quand on mélange.",
            "On apprend à prévoir ce qui va arriver, puis à le vérifier.",
            "Posez un glaçon dans un bol, et revenez voir plusieurs fois ce qu'il devient.",
        )
        Skill.EXPERIMENTS -> SkillGuide(
            "Prévoir ce qu'un aimant attire, ce qui flotte ou ce qui disparaît dans l'eau.",
            "« Je crois que… », puis on essaie : c'est ainsi que travaillent les scientifiques.",
            "Dans le bain, faites deviner ce qui va flotter, puis essayez.",
        )
        Skill.ENVIRONMENT -> SkillGuide(
            "Connaître les gestes qui évitent de gaspiller et de salir.",
            "De petits gestes compris tôt deviennent des habitudes.",
            "Confiez un rôle à votre enfant : éteindre la lumière, ou trier les emballages.",
        )
        Skill.SAFETY -> SkillGuide(
            "Reconnaître ce qui est dangereux, à la maison et dans la rue.",
            "Connaître un danger ne suffit pas à l'éviter : votre surveillance reste indispensable.",
            "Dans la rue, dites ce que vous faites : « Je m'arrête, je regarde, puis je traverse. »",
        )
        Skill.RULES -> SkillGuide(
            "Comprendre les règles de la vie à plusieurs : attendre son tour, prêter, demander la parole.",
            "Une règle que l'on comprend est plus facile à suivre.",
            "Jouez à un jeu de société : on attend son tour, et on apprend aussi à perdre.",
        )
        Skill.COLORS -> SkillGuide(
            "Reconnaître et nommer les couleurs.",
            "Les couleurs servent à décrire, à trier et à dessiner.",
            "Demandez : « Trouve-moi trois choses rouges dans la pièce. »",
        )
        Skill.PICTURES -> SkillGuide(
            "Distinguer un portrait, un paysage et une nature morte.",
            "Avoir les mots aide à parler d'une image, et de ce qu'elle fait ressentir.",
            "Devant une affiche ou un tableau : « Que vois-tu ? Qu'est-ce qui te plaît ? »",
        )
        Skill.FRANCE -> SkillGuide(
            "Reconnaître le drapeau, La Marseillaise et d'autres symboles de la France.",
            "Ils appartiennent à tous, et on les rencontre à l'école comme à la mairie.",
            "Cherchez le drapeau français en passant devant la mairie ou l'école.",
        )
    }

/**
 * Jusqu'où aller dans cette classe, quand cela change d'une classe à l'autre ; nul sinon. Les nombres viennent du programme de maternelle,
 * les exemples des fiches du ministère pour les parents.
 */
fun Skill.goalIn(level: SchoolLevel): String? = when (this) {
    Skill.STORY -> level.pick(
        "raconter ce que fait le personnage.", "raconter le début, la fin et les moments importants.",
        "redire une partie de l'histoire, et ce que ressentent les personnages.", "comprendre un texte lu par l'enseignant, puis lu seul.",
    )
    Skill.FIRST_SOUND -> level.pick(null, "commencer à connaître le son de certaines lettres.", "trouver le son « f » dans une liste de mots.", null)
    Skill.LETTER -> level.pick("quelques lettres de son prénom, en majuscules.", "de plus en plus de lettres, dans plusieurs écritures.", "le lien entre les lettres et leurs sons.", null)
    Skill.TRACE_LETTER -> level.pick(null, "les lettres capitales, en s'aidant d'un modèle.", "les premières lettres attachées, avec un adulte.", "les minuscules, en enchaînant plusieurs lettres sans lever le stylo.")
    Skill.QUANTITY, Skill.GIVE, Skill.SAME_QUANTITY -> level.pick("jusqu'à 3 ou 4 objets.", "jusqu'à 6 objets.", "jusqu'à 10 objets.", null)
    Skill.DIGIT -> level.pick("de 1 à 3, voire 4.", "de 1 à 6.", "de 1 à 10.", null)
    Skill.TRACE_DIGIT, Skill.WRITE_NUMBER -> level.pick(null, "de 1 à 6.", "de 1 à 10.", null)
    Skill.COUNTING -> level.pick("jusqu'à 6.", "jusqu'à 12.", "jusqu'à 30.", "jusqu'à 100.")
    Skill.DECOMPOSE -> level.pick("jusqu'à 3 ou 4 objets en tout.", "jusqu'à 6 objets en tout.", "jusqu'à 10 objets en tout.", null)
    Skill.PROBLEM -> level.pick(
        "« J'avais 2 peluches. J'en ai ajouté une. Combien en ai-je ? »", "« J'ai 5 voitures. J'en donne 2. Combien m'en reste-t-il ? »",
        "chercher combien il faut en ajouter ou en retirer pour avoir un nombre donné.", "expliquer son raisonnement, avec un dessin ou des objets.",
    )
    Skill.TENS -> level.pick(null, null, null, "lire 78, et dire qu'il y a 7 dizaines et 8 unités.")
    Skill.TABLES -> level.pick(null, null, null, "les tables d'addition, et un peu de calcul mental tous les jours.")
    Skill.CLOCK -> level.pick(null, null, null, "les heures justes : 8 h, 9 h.")
    Skill.SHAPE -> level.pick("rassembler des objets de même forme.", "utiliser les mots rond, carré, triangle, rectangle.", "regrouper des triangles de toutes tailles, même tournés.", "nommer et tracer un carré, un rectangle, un triangle.")
    Skill.PATTERN -> level.pick("reproduire et compléter un motif simple.", "continuer une suite qui se répète.", "inventer ses propres motifs.", null)
    Skill.WEIGHT -> level.pick(null, "comparer deux objets.", "dire « plus lourd que », « plus léger que » ou « du même poids que ».", null)
    Skill.TIME -> level.pick("le matin et le soir, le jour et la nuit.", "l'été et l'hiver.", "les quatre saisons.", null)
    Skill.PLACE -> level.pick(null, "dire où est un objet : devant, derrière, à côté, près, loin.", "décrire un parcours avec des mots de plus en plus précis.", null)
    else -> null
}

/** Où l'enfant va dans ce domaine, d'ici la fin de l'année : le résumé de la fiche du ministère pour sa classe. */
fun Domain.goalIn(level: SchoolLevel): String = when (this) {
    Domain.SPEECH -> level.pick(
        "apprendre des mots nouveaux, mieux construire ses phrases, et raconter ce que fait le personnage d'une histoire.",
        "parler avec des mots précis, et raconter une activité ou une histoire dans l'ordre.",
        "faire des phrases de plus en plus précises, et redire en partie une histoire et ce que ressentent ses personnages.",
        "enrichir son vocabulaire, et comprendre des textes lus par l'enseignant, puis lus seul.",
    )
    Domain.SOUNDS -> level.pick(
        "écouter et reconnaître des sons, et découper les mots en syllabes.",
        "jouer avec les syllabes, et commencer à connaître le son de certaines lettres.",
        "relier les lettres et les sons : trouver « f » dans une liste de mots, par exemple.",
        "bien entendre les sons étudiés en classe, pour les lire et les écrire.",
    )
    Domain.READING -> level.pick(
        "nommer quelques lettres de son prénom, et tracer des traits, des boucles et des cercles.",
        "reconnaître de plus en plus de lettres dans plusieurs écritures, et copier son prénom en capitales.",
        "comprendre le lien entre les lettres et les sons, et écrire son prénom en lettres attachées, sans modèle.",
        "lire à voix haute des syllabes, des mots, puis des phrases, et écrire quelques lignes.",
    )
    Domain.NUMBERS -> level.pick(
        "réciter les nombres jusqu'à 6, et compter ou donner jusqu'à 3 ou 4 objets.",
        "savoir que 5, c'est 3 et encore 2, dire premier et deuxième, et commencer à lire les chiffres.",
        "compter 10 objets et au-delà, comparer, et chercher combien il faut en ajouter ou en retirer.",
        "connaître les nombres jusqu'à 100, les tables d'addition et les doubles, et se servir des euros.",
    )
    Domain.SHAPES -> level.pick(
        "trier des objets selon leur forme, et compléter un motif qui se répète.",
        "nommer et trier des formes, comparer des longueurs et des poids, et continuer une suite qui se répète.",
        "décrire et regrouper des formes, inventer des motifs, et ranger des objets selon leur poids.",
        "nommer et tracer un carré, un rectangle et un triangle, et comparer des longueurs.",
    )
    Domain.SPACE_TIME -> level.pick(
        "reconnaître les moments de la journée, et ce qui se passe avant et après.",
        "se repérer dans la journée et dans la semaine, et dire où se trouve un objet.",
        "parler du passé et de l'avenir, nommer les mois et les saisons, et décrire un parcours.",
        "se repérer dans l'année et autour de l'école, et montrer la France sur une carte du monde.",
    )
    Domain.WORLD -> level.pick(
        "nommer des plantes, des animaux, quelques parties du corps, et des objets avec leur usage.",
        "connaître son corps et ses sens, les étapes de la vie, et quelques matières.",
        "comprendre les étapes de la vie d'une plante ou d'un animal, et nommer le genou, le coude ou la cheville.",
        "distinguer l'eau liquide et solide, connaître les règles de vie et d'hygiène, et reconnaître le drapeau français.",
    )
}

/** Ce qu'aucun jeu ne peut voir, et que la fiche du ministère attend aussi d'ici la fin de l'année : aux parents de l'observer. */
val SchoolLevel.unseen: List<String>
    get() = pick(
        listOf("Demander avec une phrase : « Je veux la voiture rouge. »", "Courir, sauter, grimper et lancer.", "Chanter ou réciter cinq comptines.", "Tracer des traits et des cercles sur une feuille."),
        listOf("Raconter une activité dans l'ordre.", "Copier son prénom en lettres capitales.", "Jouer à plusieurs en respectant les règles.", "Chanter huit comptines ou chansons."),
        listOf("Expliquer ce qu'un autre a fait.", "Écrire son prénom en lettres attachées, sans modèle.", "Bouger de nouvelles façons, y compris dans l'eau.", "Dire ce qui a plu dans un spectacle, et écouter l'avis des autres."),
        listOf("Lire à voix haute les phrases étudiées en classe.", "Copier trois ou quatre phrases sans erreur, de façon lisible.", "Expliquer comment on a résolu un problème.", "Courir, sauter, lancer, et jouer avec les autres."),
    )

private fun <T> SchoolLevel.pick(petite: T, moyenne: T, grande: T, cp: T): T = when (this) {
    SchoolLevel.PETITE -> petite
    SchoolLevel.MOYENNE -> moyenne
    SchoolLevel.GRANDE -> grande
    SchoolLevel.CP -> cp
}

# Audit pédagogique — Klémo et l'école française

Décembre 2026, version 0.39.0. Chaque leçon de la petite section au CP a été relue face aux programmes en vigueur, avec une question : **qu'est-ce qu'un enseignant pourrait nous reprocher ?** Ce qui s'écartait a été corrigé dans cette version.

## Verdict

- **Klémo suit les programmes en vigueur à la rentrée 2026**, classe par classe : 113 savoir-faire, chacun relié à un point du programme dans [le tableau point par point](programme-officiel.md).
- **28 écarts ont été corrigés.** Certains étaient de vraies erreurs de classe : compter de cinq en cinq au CP, comparer des durées en moyenne section, la devise et Marianne au CP. D'autres étaient des manques : la cursive, le nom des 26 lettres, le son des lettres, les problèmes où « de plus » ne veut pas dire « j'ajoute ».
- **Il reste des écarts que l'écran ne peut pas combler.** Ils sont listés [plus bas](#ce-quun-enseignant-pourrait-encore-nous-dire), sans les minimiser.

Parler, bouger, dessiner, manipuler de vrais objets et écrire sur un cahier restent la plus grande partie de l'école. **Aucune application ne couvre à elle seule le programme.** Cet audit est le nôtre : il n'a été relu par aucun enseignant ni validé par le ministère.

## Les textes en vigueur

| Classe | Texte | Ce que cela change |
|---|---|---|
| Petite, moyenne et grande sections | Programme de maternelle, BO n° 41 du 31 octobre 2024, modifié par le BO n° 19 du 7 mai 2026 | Objectifs « à aborder avant 4 ans », « à partir de 4 ans », « à partir de 5 ans » |
| CP, français et mathématiques | BO n° 41 du 31 octobre 2024 | Objectifs propres au CP, et non plus au cycle entier |
| CP, histoire et géographie | BO n° 22 du 28 mai 2026 | Remplace « Questionner le monde » |
| CP, sciences et technologie | BO n° 24 du 11 juin 2026 | Remplace « Questionner le monde », dès cette année au CP |
| CP, enseignement moral et civique | BO n° 24 du 13 juin 2024 | Un programme propre au CP |

Les pages citées sont celles imprimées au bas du programme de maternelle, ou de chaque programme du CP. Les bornes d'âge sont des repères, pas des barrières : le programme dit « à partir de 4 ans **ou dès que les apprentissages précédents ont pu être observés** ». C'est pourquoi un enfant retrouve aussi les savoir-faire des classes d'avant.

## Ce qui s'écartait, et ce qui a été corrigé

### Lettres, sons et écriture

| Ce que dit le programme | Avant | Maintenant |
|---|---|---|
| MS : « s'initier aux tracés de l'écriture cursive » ; GS : « mémoriser et automatiser le tracé des lettres en cursive et leur enchainement » (p. 18) | Seules les capitales se traçaient | **La cursive se trace au doigt**, sur la réglure du cahier : une fois sur deux en GS, toujours au CP. Un seul geste par lettre, sans lever le doigt ; les points et les accents à la fin ; deux lettres s'attachent (`ch`, `ou`). En MS, elle se lit seulement |
| GS : « Connaitre les différentes graphies d'une même lettre », « nommer toutes les lettres d'un mot écrit dans les trois graphies » (p. 14) | Surtout les lettres du prénom et des premières étapes | Les 26 lettres se nomment en capitale, en script et en cursive |
| GS : « Distinguer des lettres visuellement proches (b/d, c/e/o, p/q) » (p. 14) | Rarement | Quand l'enfant est très à l'aise, un des pièges ressemble à la lettre cherchée |
| MS : relier « les lettres majuscules et minuscules et les lettres cursives minuscules » (p. 13) | La cursive attendait la GS | Dès la MS |
| GS : « le nom des lettres et leur valeur sonore hormis les occlusives » (p. 14) | Le nom seulement, puis un mot | « Elle fait : sss, comme dans sac », pour F, L, M, N, R, S et Z. Jamais « be » ni « te » : ce ne sont pas des sons |
| MS : « Ajouter, supprimer, permuter, substituer » des syllabes (p. 13) | On enlevait, ajoutait, remplaçait, dans le désordre | On permute aussi : « pain », « la », à l'endroit, c'est « lapin ». On enlève et on ajoute d'abord, on remplace ensuite, on permute en dernier (0.58.0) |

### Nombres, problèmes et formes

| Ce que dit le programme | Avant | Maintenant |
|---|---|---|
| GS : « de deux en deux en partant de un et en partant de deux » (p. 41) | À partir de deux seulement | Les deux |
| CP : de un en un, de deux en deux, de dix en dix, à partir de n'importe quel nombre, et à rebours | De cinq en cinq, qui attend le CE1 | De cinq en cinq est retiré ; on part aussi de 12 ou de 21, et on recule depuis 20 ou 50 |
| CP : écrire les nombres en lettres jusqu'à cinquante, et les lire jusqu'à cent | Jusqu'à soixante-neuf | On écrit jusqu'à cinquante, on lit jusqu'à cent (0.58.0) |
| CP : des problèmes variés, et un schéma pour réfléchir (p. 9) | Des objets toujours montrés, qu'il suffisait de compter | Des barres, puis l'histoire seule ; les objets reviennent après une erreur. On cherche aussi l'état de départ, une partie, ou le nombre d'assiettes (0.58.0) |
| CP : encadrer un nombre, passer par la dizaine, s'aider des doubles (p. 4-8) | Absent ou rare | 90 < 98 < 100, 9 + 4, 6 + 7, 24 + 3, 37 − 2 (0.58.0) |
| GS : un énoncé « en discordance avec l'opération à effectuer » (p. 45) | « De plus » voulait toujours dire « j'ajoute » | « Tom a cinq billes. Il en a deux de plus que Lina. Combien de billes est-ce que Lina a ? » |
| GS : le rang dépend d'« un point de départ et un sens de parcours » (p. 41) | On comptait toujours depuis le drapeau | « Cette fois, on compte dans l'autre sens » |
| CP : dire combien sont avant un rang | Absent | « Combien d'animaux sont devant le chien ? » « Deux : c'est la troisième place. » |
| MS : un rang jusqu'à six | Quatre animaux | Six |
| MS : assemblages « jusqu'à cinq éléments » ; GS : « au maximum huit » (p. 47) | Cinq pièces au plus dans toutes les classes | Un camion en six pièces et un château en sept, à partir de la GS |
| PS : « boucles et cercles » (p. 17) ; le disque est une forme pleine | « Trace un rond » | « Trace un cercle » ; la forme pleine reste « un disque » |

### Temps, vivant, matière et citoyenneté

| Ce que dit le programme | Avant | Maintenant |
|---|---|---|
| MS : « percevoir que certaines durées sont stables », « long », « court », « pendant » ; GS : comparer des durées (p. 54) | On comparait des durées dès la MS | En MS : « Éternuer, est-ce que c'est long ou court ? ». La comparaison attend la GS |
| PS : « racine, tige, feuille, fleur, tronc et branche » (p. 59) | La racine attendait la GS ; ni tronc ni branches | Dès la PS, avec un second dessin : la fleur d'un côté, l'arbre de l'autre |
| PS : « plumes, poils et écailles » ; MS : des animaux « qui pondent des œufs » (p. 59) | En GS | À leur place |
| MS : « les yeux et la vue » (p. 60) ; la peau pour le toucher | Pas de question sur la vue ; « on touche avec les mains » | La vue a ses questions, et l'on sent avec la peau |
| GS : « flottabilité avec des objets pleins constitués d'une seule matière » (p. 61-62) | Un bateau, une clé : creux ou de plusieurs matières | Une bûche, un bouchon de liège, un clou, une bille. « La bûche flotte, même si elle est lourde » |
| GS : « différents états de l'eau (pluie, flaque, mer, glacier, neige, givre) » (p. 62) | La vapeur et la buée, qui viennent plus tard | L'eau solide et l'eau liquide dans la nature |
| CP, sciences : familles d'aliments, dont les matières grasses ; origine végétale, animale ou minérale | Ni matière grasse, ni origine minérale | Le beurre, le sel |
| CP, EMC : « identifier le drapeau français », « reconnaitre La Marseillaise » | Marianne, le coq, la devise, le 14 juillet, la tour Eiffel, le vote | Le drapeau et l'ordre de ses couleurs, et La Marseillaise à reconnaître à l'écoute parmi trois airs. Le reste vient plus tard, du CE1 au CM2 |
| CP, EMC : biens communs, intimité, soin des animaux | Peu présents | Trois situations de plus |

### Langue

| Ce que dit le programme | Avant | Maintenant |
|---|---|---|
| CP : « identifier le nom, le verbe, l'adjectif, le déterminant » | « Le mot qui dit ce que fait le chat », « le petit mot » | Les vrais mots, avec leur définition : « Le verbe dit ce que fait le chat » |
| CP : masculin et féminin, singulier et pluriel, « être » et « avoir » | L'accord sans le nommer | « Maison est un nom féminin », « c'est le pluriel », « c'est le verbe être » |
| GS : connecteurs « pour que », « où », « comme » (p. 9) | Absents | Trois phrases à comprendre |
| GS : dérivations (p. 8) | `chevauchée`, rare et irrégulier | `poissonnier` |

Ces règles sont verrouillées par `AuditDesProgrammesTest` : une modification qui s'en écarterait fait échouer la compilation.

## Ce qu'un enseignant pourrait encore nous dire

| La remarque | Notre réponse |
|---|---|
| **« L'écriture s'apprend au crayon. »** | C'est vrai. Le doigt apprend le trajet d'une lettre, pas la tenue du crayon, ni la taille, ni la pression. La cursive de Klémo prépare le cahier, elle ne le remplace pas. **Les mots entiers en cursive restent sur papier**, avec l'enseignant |
| **« Ma cursive n'est pas tout à fait celle-là. »** | Possible : chaque école a son modèle (le « s », le « r », le « z », les petits traits d'attaque). Le nôtre suit les hauteurs du cahier Séyès : trois interlignes pour les boucles (b, f, h, k, l), **deux pour « d » et « t »**, comme dans le livret du CP (« on remonte jusqu'au deuxième interligne »). Les lettres à boucle partent de la ligne, les autres de leur sommet, et le « o » finit par sa petite boucle. En cas de doute, le cahier a raison |
| **« Les solides en perspective n'ont pas leur place en maternelle. »** | Le programme l'écrit (p. 46). Klémo montre des cubes et des boules en relief, faute de pouvoir les mettre dans la main : c'est notre plus grand écart. Proposez d'abord un vrai cube et une vraie boule |
| **« Où est la manipulation ? »** | Glisser une image n'est pas tenir un objet. Klémo vient après les jetons, les perles et la balance, pas à leur place |
| **« Il faut faire parler l'enfant. »** | Klémo ne l'écoute pas. Produire une rime, raconter, reformuler, argumenter : tout cela se fait avec vous |
| **« Et le son de V et de J ? »** | La voix de Léo les prononce mal tout seuls. Ils ne s'entendent que dans un mot : « comme dans vache ». De même pour `ch`, qui n'est pas une lettre |
| **« À mon école, on ne présente pas les lettres dans cet ordre. »** | Klémo suit une progression courante, pas la méthode de la classe. L'abécédaire permet de travailler la lettre du moment, quel que soit l'ordre |
| **« Il est petit pour un écran. »** | Le ministère déconseille les écrans de 3 à 6 ans, sauf usage exceptionnel et accompagné. L'Espace parents le dit, et le temps de jeu est limité |

## Ce qui a été vérifié et n'a pas changé

- **Les nombres par classe** : 3 puis 4 en PS, 6 en MS, 10 en GS, 100 au CP. La comptine : 6, 12, 30.
- **Aucun signe +, − ou = en maternelle** : « il n'est pas fait appel aux symboles » (p. 43).
- **Comparer deux quantités** en PS avec un écart d'au moins le double ; les masses à partir de la MS.
- **Le mot juste** : « disque » et non « rond », « masse » entendue comme lourd et léger, « rectangle » à 5 ans.
- **Aucun mot à lire en maternelle** ; au CP, seulement des mots déchiffrables.
- **Les motifs, le partage, les paquets, les doubles, la monnaie, l'heure entière, le plan, les flèches**, le vocabulaire et les histoires.
- **Des consignes dites en entier** avant que l'enfant réponde, et une leçon avant le premier jeu.

## Le programme de maternelle, domaine par domaine

| Domaine du programme | Dans Klémo | Hors de l'écran |
|---|---|---|
| **Le langage** (oral et écrit) | Vocabulaire, familles de mots, émotions, histoires et personnages, qui fait quoi, à quoi sert un écrit, jeux d'oreille, prénom, lettres | Parler, raconter, écouter des histoires longues, les mots en cursive au crayon, les autres langues |
| **Les premiers outils mathématiques** | Nombres, petits problèmes, partages et paquets, formes et solides, longueurs, masses, colliers | Manipuler de vrais objets, soupeser, les motifs en gestes ou en sons |
| **Le temps et l'espace** | Moments de la journée, semaine, mois, hier et demain, durées, autrefois ; positions, chemins, plan, quartier, paysages, planisphère | Vivre une journée, se déplacer, faire une maquette |
| **Le vivant, la matière et les objets** | Animaux et petits, cycles de vie, plantes, corps et articulations, santé, sens, outils, matières, eau et glace, mélanges, ce qui flotte, dangers, tri | Élever, planter, transvaser, construire |
| **Les activités physiques** | Rien | Tout |
| **Les activités artistiques** | Bruits et nuances, couleurs, portrait ou paysage | Dessiner, chanter, danser, jouer, voir des œuvres |

L'Espace parents propose des idées pour la colonne de droite.

## Les savoir-faire d'avant la 0.28.0, un par un

Les 49 ajoutés ensuite sont dans [le tableau point par point](programme-officiel.md), avec la page du programme.

« PS » : dès la petite section, avec les objectifs « à aborder avant 4 ans ». « MS » : dès la moyenne section. « GS » : à partir de la grande section. « CP » : au CP seulement. Un enfant garde les savoir-faire des classes d'avant, sauf quatre de petite section, que d'autres remplacent. Les pages sont celles du programme de l'école maternelle.

**Parler et comprendre**

| Savoir-faire | Classe | Ce que dit le programme | Limite dans Klémo |
|---|---|---|---|
| Associer un mot à son image | PS | Enrichir le vocabulaire (p. 7-9) | Deux ou trois images de la même famille |
| Ranger les mots par famille | PS | « Attribuer un objet à une catégorie », « ranger des jeux familiers par catégorie » (p. 7), « trouver un intrus » (p. 8) | En PS, 4 ou 5 choses à ranger dans deux maisons ; l'intrus seulement à partir de la GS |
| Distinguer deux mots proches | PS | « Dire des comptines courtes comprenant des phonèmes proches » (p. 12-13) | `gâteau` et `bateau`, en images |
| Reconnaître les émotions | PS | « Les mots des émotions, des sentiments » (p. 8) | Le visage seulement en PS ; ce qu'on devine ensuite |
| Comprendre une petite histoire | PS | Des histoires proches de « la vie quotidienne (le bain, le coucher, etc.) », puis « les informations implicites » (p. 16) | En PS, le plus souvent un des huit albums de trois pages, puis une question ; deviner surtout en GS |

**Entendre les sons des mots**

| Savoir-faire | Classe | Ce que dit le programme | Limite dans Klémo |
|---|---|---|---|
| Frapper les syllabes d'un mot | PS seule | « Frapper les syllabes d'un mot dans ses mains » (p. 12) | Léo dit la syllabe à chaque coup ; on ne compte pas, mais il faut s'arrêter à la fin du mot : un coup de trop ou une rafale, et Léo refait le mot |
| Reconnaître un bruit ou un instrument | PS seule | « Discriminer et identifier des sons familiers » (p. 12), « reconnaitre, à l'écoute seulement, les sons du quotidien » (p. 32), « faire sonner quelques petits instruments » (p. 31) | Huit bruits enregistrés ; un vrai tambour vaut toujours mieux |
| Compter les syllabes | MS | « Dénombrer les syllabes de mots familiers » (p. 13) | Jamais de mot en « e » muet |
| Réunir des syllabes | MS | « Fusion » (p. 13) | — |
| Entendre la même première syllabe | MS | « Discriminer une syllabe » et classer (p. 13) | Pièges proches si l'enfant est à l'aise |
| Enlever ou changer une syllabe | MS | « Ajouter, supprimer, permuter, substituer » (p. 13) | Des mots de deux ou trois syllabes, tous en images |
| Trouver une rime | GS | « Repérer et produire des rimes » (p. 14) | Repérer seulement : l'écran ne peut pas écouter |
| Entendre le début d'un mot | MS | Son des lettres (p. 13-14) | Voyelles en MS ; sons qui durent et intrus en GS |
| Entendre un son dans un mot | GS | « Entendre, discriminer » des phonèmes (p. 14) | Voyelles seulement |

**Lettres, lire et écrire**

| Savoir-faire | Classe | Ce que dit le programme | Limite dans Klémo |
|---|---|---|---|
| Reconnaître son prénom | PS | « Retrouver l'étiquette de son prénom » (p. 13) | En capitales |
| Reconnaître une lettre | PS | « Certaines lettres de son prénom » avant 4 ans (p. 13), toutes à 5 ans (p. 14) | Trois lettres du prénom en PS ; prénom et voyelles en MS ; les 26, avec leur son quand il se tient, à partir de la GS |
| Relier une lettre dans plusieurs écritures | MS | Majuscules, minuscules et cursives dès 4 ans (p. 13), « les trois graphies » en GS (p. 14) | Une lettre à la fois, jamais un mot |
| Tracer des traits, des cercles et des boucles | PS seule | « Traits verticaux, traits horizontaux, points, boucles et cercles » (p. 17) | Au doigt ; le crayon et la peinture d'abord |
| Tracer les lettres | MS | Capitales, puis cursive (p. 18) | Capitales en MS ; cursive une fois sur deux en GS, toujours au CP ; au doigt |
| Écrire une lettre sans tracé à suivre | MS | « Tracer des lettres capitales » (p. 18) ; l'enseignant écrit « sous les yeux de ses élèves » (p. 17) | Léo écrit d'abord, en cursive aussi à partir de la GS ; capitale, script ou cursive acceptés ; jamais jugé |
| Écrire son prénom sans modèle dessous | MS | « Copier en lettres capitales son prénom » à partir de 4 ans (p. 18) | Sur l'ardoise magique ; modèle en capitales en MS, en cursive ensuite, sauf l'initiale |
| Reconnaître, puis écrire une syllabe | GS | Encoder des syllabes (p. 12 et 18) | Première étape en GS |
| Reconnaître, puis écrire un mot | CP | Programme du cycle 2, p. 4 | Mots déchiffrables seulement |

**Les nombres**

| Savoir-faire | Classe | Ce que dit le programme | Limite dans Klémo |
|---|---|---|---|
| Reconnaître, donner ; trouver autant | PS | Collections « jusqu'à trois, voire quatre » (p. 37), puis six (p. 39), puis dix (p. 40) | 3 puis 4 en PS, 6 en MS, 10 ensuite |
| Un voyageur pour chaque siège | PS seule | « La situation du voyageur » : « un voyageur sur chaque siège », sans siège vide ni voyageur en trop (p. 37) | 2 ou 3 sièges, 4 quand c'est facile, dans un train, un bus, un bateau ou un manège ; jamais noté |
| Comparer deux quantités | PS | « Un facteur au moins égal à deux », sans « se limiter aux petites collections » (p. 38) | En PS, toujours au moins le double, jusqu'à 8 objets |
| Lire les chiffres | PS | Représentation chiffrée (p. 38-40) | 3 puis 4 en PS, 6 en MS, 10 ensuite |
| Tracer les chiffres | MS | « Écrire en chiffres les nombres de un à six » (p. 39), puis à dix (p. 41) | 6 en MS, 9 ensuite |
| Écrire un nombre en chiffres | MS | « Représenter par une écriture chiffrée une quantité » (p. 39 et 41) | Toujours après avoir compté des objets ; 6 en MS, 9 ensuite |
| Réciter les nombres | PS | « De un à six » (p. 38), « à douze » (p. 39), « à trente » et à rebours (p. 41) | Les mêmes |
| Un de plus, un de moins | PS | Le nombre suivant (p. 37-40) | « De moins » en GS |
| Trouver ce qui est caché | PS | Parties et tout (p. 44) ; « deux, trois, voire quatre » avant 4 ans (p. 38) | Total de 4 en PS, 6 en MS, 10 ensuite. En PS, l'enfant cache d'abord lui-même des billes sous un gobelet et dit quand il a fini, puis la question porte sur elles |
| Ajouter et enlever | GS | Problèmes d'ajout et de retrait (p. 43-45) | Soustractions au CP |
| Partager en parts égales | MS | « Six gâteaux à partager équitablement entre deux poupées » (p. 45) | Entre deux |
| Suivre la suite des nombres | MS | Suite orale et bande numérique (p. 39-42) | 6 en MS, 10 ensuite |
| Premier, deuxième, troisième | MS | « Comprendre la notion de rang » (p. 42) | 6 animaux ; on change de sens à partir de la GS |
| Avancer et reculer sur une piste | MS | « D'une ou de deux unités » (p. 42) | 2 cases en MS, 3 ensuite |

**Formes, tailles et motifs**

| Savoir-faire | Classe | Ce que dit le programme | Limite dans Klémo |
|---|---|---|---|
| Reconnaître une forme | PS | « De même forme qu'un objet donné » avant 4 ans (p. 46) ; triangle, carré, disque ; rectangle à 5 ans (p. 47) | En PS, des formes à mettre dans leur trou (« encastrer des objets », p. 47), puis un modèle à retrouver |
| Dessiner une forme | MS | « Reproduire différents motifs (boucles, spirales, formes géométriques, etc.) » (p. 28) ; triangle, carré, disque, puis rectangle à 5 ans (p. 47) | Au doigt, après Léo ; un carré un peu de travers est accepté |
| Retrouver un assemblage de formes | PS | « Au plus quatre éléments », puis « au maximum cinq » (p. 47) | En PS, on pose 3 ou 4 pièces sur un modèle ; 5 en MS, jusqu'à 7 ensuite ; les solides s'assemblent en vrai |
| Continuer un collier | PS | « Recopier à l'identique » une « alternance » avant 4 ans (p. 49), « prolonger l'amorce d'un motif répétitif » (p. 50) | En PS, on enfile les perles du même collier, deux couleurs ; jamais de motif évolutif |
| Comparer des longueurs | PS | Des longueurs « très différentes » avant 4 ans (p. 48) | En PS, du simple au double ; des crayons, des rubans, des écharpes, des chenilles |
| Ranger du plus court au plus long | MS | « Ordonner des objets rectilignes » (p. 48) | 3 crayons en MS, 4 ensuite |
| Comparer lourd et léger | MS | « Comparer les masses de deux objets » (p. 48) | La balance répond, jamais la taille |

**Le temps et l'espace**

| Savoir-faire | Classe | Ce que dit le programme | Limite dans Klémo |
|---|---|---|---|
| Le jour, la nuit et les saisons | PS | « Le matin et le soir, le jour et la nuit » avant 4 ans (p. 52) ; été et hiver à 4 ans, saisons à 5 ans (p. 53) | Les mêmes |
| Remettre une histoire dans l'ordre | PS | « Le bain, le coucher » avant 4 ans, « restituer la chronologie des actions majeures » ensuite (p. 53) | En PS, ce qui vient en premier ou en dernier |
| Réciter les jours de la semaine | MS | « Nommer les jours de la semaine » (p. 52) | On récite, rien n'est jugé |
| Réciter les mois de l'année | GS | « Nommer la plupart des mois » (p. 53) | On récite, rien n'est jugé |
| Se repérer : sur, sous, à côté | PS | « Situer des objets entre eux » (p. 55) | En PS, on met la balle à sa place ; dans, devant, derrière en GS |
| La gauche et la droite | GS | « Distinguer la gauche de la droite » à 5 ans (p. 56) | Celles de l'enfant, face à l'écran |
| Suivre un chemin avec des flèches | GS | « Coder à l'aide de flèches le déplacement » (p. 57) | 2 ou 3 flèches |
| Reconnaître un paysage | GS | « La ville, la campagne, la mer, la montagne » (p. 57) | Les quatre |

**Découvrir le monde**

| Savoir-faire | Classe | Ce que dit le programme | Limite dans Klémo |
|---|---|---|---|
| Connaître les animaux, les plantes | PS | « Tête, bouche, bec, yeux, pattes, nageoires, ailes » ; « racine, tige, feuille, fleur » (p. 59) | Une fleur et un arbre, sur deux dessins |
| Connaître le corps et la famille | PS | « Nommer et représenter quelques parties du corps » (p. 59) | En PS, on montre celles de Léo, puis les siennes ; à quoi elles servent ensuite |
| Les cinq sens | MS | « Associer les yeux et la vue, le nez et l'odorat » (p. 60) | Dont la peau, pour le toucher |
| Prendre soin de soi | PS | « Règles d'hygiène corporelle » (p. 60) | — |
| Savoir à quoi servent les objets ; connaître les matières | PS | « Leur nom et leur fonction » ; papier, métal, bois (p. 61) | — |
| Éviter les dangers | MS | « Prendre en compte les risques » (p. 62) | Ne remplace pas la surveillance |
| Connaître les couleurs | PS | Décrire les « couleurs » d'un album avant 4 ans (p. 30) ; « mélanger du jaune avec du bleu » (p. 11) | Quatre couleurs franches en PS, à trier ; les mélanges en GS |

### Comment ils se travaillent

- **Une leçon avant le premier jeu.** Léo montre et nomme deux à quatre images ; rien n'est demandé. Pour les gestes (tracer, réciter, donner, faire glisser une syllabe), le geste est la leçon.
- **Une nouveauté par séance au plus, sauf si rien d'autre n'attend**, avec le bouton vert, jusqu'à ce que tout le programme de la classe ait été vu. Ce qui a posé problème revient avec sa leçon.
- **Vous pouvez choisir.** L'Espace parents permet de faire travailler certains savoir-faire à chaque séance ; ce que l'enfant connaît déjà la complète. Seuls ceux de la classe sont proposés, avec ceux des classes d'avant. **Nous conseillons le programme de la classe** : ne travailler que les lettres ou les nombres laisserait de côté le langage, que le programme place en premier.

### Comment Klémo choisit, séance après séance

Le bouton vert suit ce que ferait un enseignant particulier. Le Conseil scientifique de l'éducation nationale demande de « procéder par étapes précises, chacune devant être maîtrisée avant de passer à la suivante », et distingue le rappel, la démonstration, la pratique guidée, la pratique autonome et la révision [CSEN]. Barak Rosenshine, qui résume les études sur les enseignants les plus efficaces, conseille d'ouvrir chaque leçon par un rappel et de viser environ 80 % de réussite [Rosenshine].

| Un enseignant particulier… | Klémo |
|---|---|
| commence par rappeler la dernière leçon | la leçon nouvelle revient à la séance suivante, puis environ trois jours et une semaine après |
| reprend ce qui bloque, et la base en dessous | ce qui résiste passe devant, avec sa petite leçon ; la base passe avant si elle ne tient pas |
| n'ouvre pas dix sujets à la fois | trois leçons en cours au plus en petite section, six ensuite ; deux de plus pour un enfant qui réussit 9 jeux sur 10 |
| n'avance que sur du solide | une leçon attend que celle dont elle dépend soit réussie deux jours différents |
| montre, fait faire, puis vérifie | la leçon, un jeu, et un second plus loin dans la séance |
| garde l'enfant au bon niveau de défi | si moins de 7 jeux sur 10 ont réussi du premier coup, rien de nouveau, et ce qui n'est pas encore gagné devient un peu plus facile, le temps qu'il aille mieux |
| lit avec lui, puis le laisse lire | à la première leçon de syllabes ou de mots, deux cartes et la voix de Léo ; après deux jours de réussite, trois cartes, et il lit seul |
| travaille les confusions | ce que l'enfant confond est d'abord séparé, puis opposé quand il est à l'aise |
| ne s'alarme pas d'un faux pas | un acquis raté se revérifie le lendemain ; raté quatre fois sur les huit derniers jeux, il se retravaille |
| répète, mais un autre jour et autrement | jamais deux fois la même question dans une séance ; s'il en fait plusieurs le même jour, un jeu et une question attendent que les autres aient servi ; le lendemain, ce qui n'a pas servi passe d'abord ; une leçon choisie seule est mêlée à des révisions |
| ne refait pas ce qui est su | l'acquis revient de plus en plus rarement, et ce qui l'était dans la classe d'avant n'est plus expliqué ; au CP, lire une syllabe et un mot ne revient d'office que deux fois par jour |
| ne fait sauter une classe que si tout est su | la classe suivante n'est conseillée que si **toutes** les compétences sont acquises et encore réussies au moins une semaine après, sans deux faux pas de suite |

**Répéter aide quand c'est espacé.** Rosenshine conseille de réviser chaque semaine et chaque mois ; reposer la même question dix minutes après ne fait que redonner la réponse qu'on vient d'entendre. Les comptines, les jours et les mois font exception : on les redit une fois dans la séance.

**Demander autrement.** En petite et en moyenne section, une leçon revient souvent : elle a donc au moins dix questions différentes. Les mêmes nombres se cherchent seuls, avec des fruits, avec un dé ou avec un âge ; les émotions se lisent sur deux visages.

Les seuils (une semaine, trois ou six leçons, quatre ratés sur huit, 7 et 9 sur 10) sont nos choix, réglés sur des enfants simulés. Aucun texte officiel ne les donne, et ils ne prouvent pas ce qu'un enfant réel retiendra.

### Ce qui reste hors de l'écran, et pourquoi

| Dans le programme | Pourquoi pas dans Klémo | À faire à la maison |
|---|---|---|
| Parler, raconter, construire ses phrases (p. 6-11) | L'application n'écoute pas l'enfant | Raconter sa journée, une histoire du soir |
| Prendre les solides en main (p. 46-47) | Klémo aide à les reconnaître et à les relier à des objets, mais le programme écarte les dessins en perspective en maternelle (p. 46) | Cubes, boîtes, ballons |
| Écrire des mots en cursive, au crayon (p. 17-18) | Klémo en apprend le trajet, lettre par lettre ; la tenue du crayon et l'enchainement s'apprennent avec l'enseignant | Suivre le cahier de l'école |
| Motifs en sons ou en gestes (p. 49-50) | Ils se font avec le corps | « Tape, tape, saute », et on recommence |
| Mélanger, dissoudre, faire flotter, aimanter pour de vrai (p. 60-62) | Klémo demande ce qui va se passer, mais « manipuler » vient avant l'image | Cuisine, bain, jardin |
| Vivre la date, la durée, les trajets (p. 53-57) | Klémo en apprend les mots ; le reste se vit | Un calendrier, un sablier, le chemin de l'école |
| Activités physiques et artistiques (p. 21-34) | Elles demandent un corps et des mains | Parc, danse, peinture, chansons |

### Ce que les parents lisent

En novembre 2026, le ministère a publié pour chaque classe une fiche « Ce que votre enfant va apprendre et comment l'accompagner ». L'Espace parents suit le même plan : ce que l'enfant apprend, un exemple, une idée pour l'aider.

| Ce que disent les textes | Ce que fait Klémo |
|---|---|
| Dire ce que l'enfant sait faire « en des termes compréhensibles » (Eduscol, carnet de suivi) | Chaque compétence est expliquée en trois phrases sans jargon |
| Valoriser ses progrès par rapport à lui-même | Le bilan ne compare l'enfant qu'à lui-même, sur un mois |
| « Tracer des perspectives » | « Ce qui se travaille en ce moment » donne le prochain pas |
| Aider son enfant sans « refaire la classe après la classe » | Des idées de la vie courante, trois au plus, sans écran |
| Ne pas s'alarmer trop vite, mais s'interroger si l'enfant stagne longtemps | « C'est courant », puis le conseil d'en parler à l'école si rien ne change après plusieurs semaines |
| Le carnet de suivi sert d'échange entre l'école, les parents et l'enfant | Un bilan en texte simple, que les parents envoient s'ils le veulent |

Les repères de fin d'année et ce que les parents observent eux-mêmes sont résumés de ces fiches. Les phrases « à quoi cela sert » et une partie des idées à la maison sont de nous, dans le même esprit : aucun enseignant ne les a encore relues.

## Les nombres et le monde : ce que disent les textes, ce que fait Klémo

| Ce que disent les textes | Dans Klémo |
|---|---|
| « Constituer une collection d'un cardinal donné (jusqu'à six objets) » à 4 ans, « jusqu'à dix, voire au-delà » à 5 ans. [Programme, p. 40-41] | Jusqu'à 6 en moyenne section, jusqu'à 10 en grande section. L'enfant décide lui-même qu'il en a assez : l'assiette ne s'arrête pas au bon compte. |
| « Un jeton et encore un jeton, cela fait deux jetons », pour « éviter le numérotage ». [Programme, p. 37] | Quand l'enfant donne des pommes, Léo dit « une pomme… deux pommes… », jamais « un, deux, trois » en montrant chacune. |
| « Les représentations des nombres sont d'abord analogiques (constellations de points […]) et orales […] avant de prendre la forme de l'écriture chiffrée. » [Programme, p. 37] | Réponses en points de dé en moyenne section, en chiffres à partir de la grande section. Les chiffres ont leurs propres leçons dès la moyenne section, jusqu'à six. |
| « Une quantité est indépendante de la nature et de la position des objets. » [Programme, p. 37] | Les objets sont rangés, en vrac ou comme sur un dé. |
| Triangle, carré et disque à 4 ans ; rectangle à 5 ans. [Programme, p. 48] | La même répartition. Un carré n'est jamais proposé comme mauvaise réponse à « rectangle », car c'en est un. |
| Formes « présentées dans toutes les orientations ». [Programme, p. 48] | Un carré posé sur un sommet reste un carré ; les triangles changent d'allure. |
| « […] d'un disque (et non d'un rond). » [Programme, p. 36] | Léo dit « disque ». |
| « Différencier […] le jour et la nuit » avant 4 ans, « nommer l'hiver, l'été » à 4 ans, « nommer les saisons » à 5 ans. [Programme, p. 53-54] | Jour, nuit, été et hiver en moyenne section ; les quatre saisons ensuite. |
| « Savoir dire si un animal vole, marche, rampe, saute, grimpe, court ou nage » ; « associer les yeux et la vue, le nez et l'odorat ». [Programme, p. 60-61] | « Quel animal vole ? », « Avec quoi est-ce qu'on entend ? » |

## Ce que Klémo propose selon la classe

La classe se choisit dans l'Espace parents. Changer de classe n'efface rien.

| Classe | Ce que disent les textes | Dans Klémo |
|---|---|---|
| **Petite section** | Les objectifs « à aborder avant 4 ans » : « scander » et « frapper les syllabes d'un mot » [p. 12], des quantités « jusqu'à trois, voire quatre » [p. 37]. | Une boîte à jouets où l'on pose et range, des mots et de petits albums, son prénom, le tambour et les bruits, des traits et des cercles, les nombres jusqu'à 3 puis 4, les formes, le jour et la nuit, le monde. Deux images au choix, séances plus courtes. **Rien à lire.** |
| **Moyenne section** | « Nommer les lettres de son prénom et quelques lettres de mots connus » ; « à l'oral et sans support écrit, dénombrer les syllabes de mots familiers ». [Programme, p. 13] | Lettres du prénom et voyelles, dans les trois écritures, jeux d'oreille, nombres jusqu'à 6 et formes, une boîte à jouets pour partager, trier et ordonner, le monde. **Rien à lire.** |
| **Grande section** | Valeur sonore des lettres « hormis les occlusives » (`p`, `t`, `k`, `b`, `d`, `g`), intrus au début des mots, trois écritures. [Programme, p. 14] | La même chose, avec les 26 lettres, la cursive, les sons qui durent, l'intrus, les premières syllabes écrites et les nombres jusqu'à 10. Pas de mots à lire. |
| **CP** | « Il ne donne à lire que des mots […] déchiffrables. » [Programme du cycle 2, p. 4] | Syllabes, puis mots et phrases, en douze étapes ou dans l'ordre du cahier de sons de la classe : l'enfant ne lit seul que des sons déjà appris. Un jeu d'oreille dans chaque séance, et la cursive. Les nombres jusqu'à cent, le calcul, les mesures, la grammaire, les sciences et l'EMC du CP, en petites leçons. |

La maternelle sert à « préparer l'apprentissage de la lecture et de l'écriture qui est conduit au cours préparatoire » [Programme, p. 6]. Un enfant de 4 ou 5 ans qui ne lit pas de mots est donc **exactement là où l'école l'attend**.

## Les choix qui ne changent pas

Ils viennent des audits précédents ; le détail de chaque version est dans les [notes de version](release-notes.md).

- **Écouter avant de lire** : en maternelle, on frappe, on compte et on réunit des syllabes à l'oral. Lire des mots s'apprend au CP.
- **Le nom de la lettre n'est jamais collé à une syllabe** : « m, a, ma » se dirait « ème, a, ma », ce que le guide du ministère déconseille [Guide maternelle, p. 43]. On dit « commence comme lapin ».
- **Le mot-repère commence par la lettre**, et se dit sans liaison : « comme dans… avion ».
- **Une leçon avant le premier jeu**, peu de nouveautés à la fois, et les bases qui reviennent quand une leçon résiste.
- **Aucune note, aucun chrono, aucune comparaison.** « Acquis » se prouve sur trois jours différents. Les gestes et les comptines ne sont jamais jugés, et l'enfant ne voit rien de ce suivi.
- **Un temps de jeu limité**, d'après la classe : 10 à 15 minutes, puis une pause d'une à trois heures, et 20 à 25 minutes par jour au plus. La pause est préparée, et ne tombe jamais au milieu d'un jeu. Ces durées sont notre choix, pas un chiffre officiel ; les parents peuvent les changer.
- **Rien à gagner** : ni points, ni collection. L'application n'invite jamais à enchaîner.

## Limites

- **La petite section est l'âge où l'écran apporte le moins.** Le ministère le proscrit avant 3 ans et le déconseille de 3 à 6 ans, sauf usage exceptionnel avec un adulte. À 3 ans, manipuler, parler et bouger comptent bien plus que tout ce que Klémo peut proposer. Glisser une image du doigt n'est pas tenir un objet : une vraie boîte à formes, de vraies perles et un vrai tambour restent préférables.

- **Reconnaître n'est pas produire.** Presque tous les jeux demandent de toucher une image. Trouver une rime dans trois images est plus facile qu'en inventer une, ce que l'école demande aussi. L'écriture fait exception, avec l'ardoise magique et les exercices où l'on écrit.
- **Léo peut mal lire une lettre.** Il a appris sur des écritures d'adultes et des tracés déformés par calcul, pas sur des écritures d'enfants. Un adulte à côté reste le meilleur lecteur. Et le doigt sur un écran ne remplace ni le crayon ni le papier.

- **Le temps d'écran reste votre décision.** Même améliorée, l'application ne remplace ni les jeux, ni les livres, ni l'enseignant. À éviter : le matin avant l'école, pendant les repas, dans la chambre, avant de dormir.
- **Compter sur un écran ne remplace pas la manipulation**, que le programme place en premier : mettre la table ou distribuer des parts reste la meilleure leçon.
- **Le CP est couvert par de petites leçons, pas par un cours.** Klémo aide à reconnaître et à s'entrainer ; la lecture suivie, l'écriture cursive, les opérations posées et les vraies mesures restent en classe et sur le cahier.
- **Le son seul d'une consonne** s'entend pour F, L, M, N, R, S et Z. Il est fabriqué par la même voix de synthèse que le reste : un adulte le dit mieux.
- Les phrases ajoutées dans cette version ont été contrôlées par deux programmes d'écoute, pas par une personne, et aucun enfant ne les a encore essayées.
- **Aller au rythme de l'enfant a un prix.** Un enfant qui joue une fois par jour et hésite souvent peut ne pas voir tout le programme de grande section ou du CP en cinq mois. Nous préférons qu'il retienne ce qu'il a vu. Quand l'école change de classe, changez-la aussi dans Klémo, sans attendre son conseil.
- Cet audit ne remplace pas l'avis de l'enseignant, qui connaît la méthode de la classe et l'enfant.

## Sources

- [Programme de l'école maternelle](https://eduscol.education.gouv.fr/sites/default/files/document/programme-cycle-1-consolide-127565.pdf), [BO n° 41 du 31 octobre 2024](https://www.education.gouv.fr/bo/2024/Hebdo41/MENE2415135A) et [n° 19 du 7 mai 2026](https://www.education.gouv.fr/bo/2026/Hebdo19/MENE2608627A).
- [Guide « Pour préparer l'apprentissage de la lecture et de l'écriture à l'école maternelle »](https://eduscol.education.gouv.fr/sites/default/files/document/guide-pour-preparer-l-apprentissage-de-la-lecture-et-de-l-ecriture-l-ecole-maternelle-67698.pdf).
- [Ressource « Les activités phonologiques »](https://eduscol.education.gouv.fr/sites/default/files/document/ressc1section2partie2activitesphonologiques569598pdf-74055.pdf), maternelle.
- [« Bien grandir avec les écrans »](https://eduscol.education.gouv.fr/sites/default/files/document/flyerreperesnumerique-113379.pdf) et [la page du ministère](https://www.education.gouv.fr/bien-grandir-avec-les-ecrans-des-reperes-pour-chaque-age-451121).
- [Programme de français du cycle 2](https://www.education.gouv.fr/sites/default/files/document/Annexe%203%20%E2%80%93%20Programme%20de%20fran%C3%A7ais%20du%20cycle%202-403818.pdf).
- [Programme de mathématiques du cycle 2](https://www.education.gouv.fr/sites/default/files/document/Annexe%204%20%E2%80%93%20Programme%20de%20math%C3%A9matiques%20du%20cycle%202-403821.pdf).
- [Programme d'histoire et géographie du cycle 2](https://www.education.gouv.fr/sites/default/files/document/annexe-3-programme-d-histoire-geographie-cycle-2-516776.pdf), [BO n° 22 du 28 mai 2026](https://www.education.gouv.fr/bo/2026/Hebdo22/MENE2608631A).
- [Programme de sciences et technologie du cycle 2](https://www.education.gouv.fr/sites/default/files/document/bulletin-officiel-ndeg-24-du-11-juin-2026-519026.pdf), [BO n° 24 du 11 juin 2026](https://www.education.gouv.fr/bo/2026/Hebdo24/MENE2611650A).
- [Programme d'enseignement moral et civique](https://www.education.gouv.fr/sites/default/files/document/Bulletin%20officiel%20n%C2%B0%2024%20du%2013%20juin%202024-402177.pdf).
- [Guide « Pour enseigner la lecture et l'écriture au CP »](https://eduscol.education.gouv.fr/sites/default/files/document/guide-pour-enseigner-la-lecture-et-l-ecriture-au-cp-67854.pdf).
- [« L'enseignement explicite », synthèse du Conseil scientifique de l'éducation nationale](https://www.csen.education.gouv.fr/wp-content/uploads/2025/11/20f2cf04-ac73-4d53-8850-a30e3018301c-CSENSyntheseenseignement-expliciteweb.pdf), 2025.
- « Ce que votre enfant va apprendre et comment l'accompagner », fiches du ministère pour les parents, 17 novembre 2026 : [petite section](https://www.education.gouv.fr/sites/default/files/document/ce-que-votre-enfant-va-apprendre-en-petite-section-et-comment-l-accompagner-523215.pdf), [moyenne section](https://www.education.gouv.fr/sites/default/files/document/ce-que-votre-enfant-va-apprendre-en-moyenne-section-et-comment-l-accompagner-523212.pdf), [grande section](https://www.education.gouv.fr/sites/default/files/document/ce-que-votre-enfant-va-apprendre-en-grande-section-et-comment-l-accompagner-523209.pdf), [CP](https://www.education.gouv.fr/sites/default/files/document/ce-que-votre-enfant-va-apprendre-en-cp-et-comment-l-accompagner-523206.pdf).
- [« Évaluer à l'école maternelle : de l'observation instrumentée au carnet de suivi »](https://eduscol.education.fr/document/5640/download), Eduscol.
- [« La relation École-famille »](https://www.education.gouv.fr/sites/default/files/document/la-relation-cole-famille-l-aune-des-rapports-d-valuation-523341.pdf), Conseil d'évaluation de l'École, novembre 2026.
- [Barak Rosenshine, « Principles of Instruction »](https://www.aft.org/sites/default/files/Rosenshine.pdf), American Educator, 2012.

Ces règles sont vérifiées par `EnseignantTest`, `ExplicationsTest`, `SansRediteTest`, `SuiviTest`, `AdaptationTest`, `AuditDesProgrammesTest`, `CursiveTest`, `PedagogieTest`, `ProgrammeTest`, `SavoirFaireTest`, `PetiteSectionTest`, `LeconsDuProgrammeTest` et `ProgrammeOfficielTest`.

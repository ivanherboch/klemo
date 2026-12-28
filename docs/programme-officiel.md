# Klémo et le programme officiel, point par point

Chaque ligne est un point du programme de l'Éducation nationale, avec la page où il se trouve et la leçon de Klémo qui le travaille. Les formulations sont raccourcies ; le texte complet est dans les [sources](#sources).

**208 points, 187 travaillés dans Klémo, 21 entièrement hors de l'écran.** Beaucoup de points ne sont travaillés qu'en partie : la troisième colonne dit alors ce qui reste à faire en vrai.

« Hors de l'écran » veut dire que Klémo ne le fait pas, et pourquoi. **Aucune application ne remplace l'école** : parler, bouger, manipuler, chanter, écrire dans un cahier et lire un livre avec quelqu'un restent la plus grande partie du programme.

Un test (`ProgrammeOfficielTest`) relit ce tableau à chaque modification : chaque leçon citée doit exister et être proposée dans cette classe, et aucune leçon de l'application ne peut manquer ici.

## Petite section (« à aborder avant 4 ans »)


### Le langage oral et écrit

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Comprendre et mémoriser des mots ; les organiser en catégories et en réseaux | 7 | Associer un mot à son image · Ranger les mots par famille · Reconnaître les émotions · Connaître les couleurs |
| Diversifier les pronoms et les temps, faire des phrases de plus en plus complexes | 9 | Comprendre qui fait quoi, quand et pourquoi · Hors de l'écran : l'enfant comprend ces phrases dans Klémo, il les dit avec vous |
| Articuler les consonnes proches : t/k, f/s, m/n | 10 | Distinguer deux mots proches · Hors de l'écran : on les entend dans Klémo ; il faut parler à quelqu'un ; Klémo n'écoute pas l'enfant |
| Entrer en communication, dire ce qu'on fait et ce qu'on a fait, réciter un petit texte | 11 | Hors de l'écran : il faut parler à quelqu'un ; Klémo n'écoute pas l'enfant |
| Identifier les sons, à l'écoute | 12 | Reconnaître un bruit ou un instrument · Distinguer deux mots proches |
| Identifier un mot donné à l'oral dans une phrase | 12 | Associer un mot à son image |
| Scander les syllabes d'un mot | 12 | Frapper les syllabes d'un mot |
| Dire des comptines avec des sons proches | 12 | Distinguer deux mots proches · Hors de l'écran : il faut parler à quelqu'un ; Klémo n'écoute pas l'enfant |
| Reconnaitre et nommer certaines lettres de son prénom, retrouver son étiquette | 13 | Reconnaître son prénom · Reconnaître une lettre |
| Écouter des chants et des histoires en langue étrangère | 15 | Hors de l'écran : Klémo ne parle que français ; une chanson ou une histoire à la maison |
| Reconnaitre quelques écrits de la classe | 16 | Savoir à quoi sert un écrit |
| Reconnaitre un personnage, comprendre une histoire proche de sa vie | 16 | Comprendre une petite histoire |
| Guider son geste par le regard, se repérer sur le support pour tracer | 17 | Tracer des traits, des cercles et des boucles · Hors de l'écran : la peinture et le crayon d'abord |
| Percevoir que l'écrit encode l'oral, imiter les gestes d'écriture | 19 | Savoir à quoi sert un écrit · Reconnaître son prénom · Hors de l'écran : le geste s'apprend sur papier, avec l'enseignant |

### Les activités physiques et artistiques

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Lancer, courir, sauter, garder l'équilibre, danser, jouer ensemble | 22-25 | Hors de l'écran : il faut un corps, de la place et les autres |
| Dessiner, peindre, modeler, observer des œuvres | 27-30 | Tracer des traits, des cercles et des boucles · Connaître les couleurs · Hors de l'écran : il faut de vrais objets et des mains |
| Chanter, jouer avec sa voix et son corps, écouter de la musique | 31-32 | Reconnaître un bruit ou un instrument · Hors de l'écran : chanter et bouger se fait en vrai |
| Jouer un rôle, découvrir des spectacles | 33-34 | Hors de l'écran : il faut un corps, de la place et les autres |

### Les nombres, les formes, les longueurs et les motifs

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Comprendre qu'une quantité ne dépend ni des objets ni de leur place | 37 | Reconnaître une quantité · Trouver autant d'objets |
| Comprendre qu'ajouter un, c'est passer au nombre suivant | 37 | Un de plus, un de moins |
| Dénombrer et constituer une collection, jusqu'à trois, voire quatre | 37 | Reconnaître une quantité · Donner la bonne quantité · Un voyageur pour chaque siège |
| Comparer des quantités | 38 | Comparer deux quantités · Trouver autant d'objets |
| Composer et décomposer deux, trois, voire quatre | 38 | Trouver ce qui est caché |
| Associer une quantité, un nom et une écriture chiffrée | 38 | Lire les chiffres |
| Connaitre la comptine de un à six | 38 | Réciter les nombres |
| Trouver le tout ou une partie dans un petit problème | 44 | Résoudre un petit problème · Trouver ce qui est caché |
| Trier selon la forme, tourner une pièce pour la placer | 46 | Reconnaître une forme |
| Reproduire un assemblage de formes planes ou de solides | 46 | Retrouver un assemblage de formes · Hors de l'écran : les solides se manipulent en vrai |
| Comparer des longueurs très différentes | 48 | Comparer des longueurs |
| Reconnaitre et recopier un motif répétitif simple | 49 | Continuer un collier |

### Le temps et l'espace

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Reconnaitre les moments de la journée ; aborder les saisons | 51 | Le jour, la nuit et les saisons |
| Situer des évènements les uns par rapport aux autres | 53 | Remettre une histoire dans l'ordre |
| Attendre, repérer le début et la fin, connaitre quelques mots de durée | 54 | Remettre une histoire dans l'ordre · Hors de l'écran : la durée se vit : un sablier, « encore deux minutes » |
| Construire, orienter un objet, acquérir les premiers mots de l'espace | 55 | Retrouver un assemblage de formes · Se repérer : sur, sous, à côté |
| Réaliser et reproduire un parcours simple | 55-56 | Hors de l'écran : il faut un corps, de la place et les autres |
| Explorer les lieux de l'école et ce qu'on y fait | 57 | L'école, le quartier et ses bâtiments |

### Le vivant, la matière et les objets

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Nommer les parties des plantes et des animaux | 59 | Connaître les animaux · Connaître les plantes |
| Reconnaitre le mâle, la femelle, le jeune et l'adulte | 59 | Le petit, la femelle et le mâle |
| Soigner un élevage, une culture | 59 | Hors de l'écran : une graine et de l'eau à la maison |
| Nommer des parties du corps | 59 | Connaître le corps et la famille |
| Respecter quelques règles d'hygiène | 59 | Prendre soin de soi |
| Reconnaitre et comparer des matériaux usuels | 61 | Connaître les matières · Hors de l'écran : toucher, plier, déchirer se fait en vrai |
| Repérer ce qu'un outil fait à un matériau ; connaitre des objets et leur fonction | 61 | Choisir le bon outil · Savoir à quoi servent les objets |
| Fabriquer un objet, une construction | 61 | Hors de l'écran : il faut de vrais objets et des mains |
| Découvrir les liquides, l'effet de l'air, les mélanges, l'eau qui gèle et qui fond | 61-62 | Connaître les matières · Choisir le bon outil · L'eau, la glace et les mélanges · Hors de l'écran : transvaser et mélanger se fait en vrai |

## Moyenne section (« à partir de 4 ans »)


### Le langage oral et écrit

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Comprendre et mémoriser des mots ; les organiser en catégories et en réseaux | 8 | Associer un mot à son image · Ranger les mots par famille · Reconnaître les émotions · Deux mots pour la même chose · Un mot, plusieurs sens · Deviner un mot grâce à un autre · Connaître les couleurs |
| Diversifier les pronoms et les temps, faire des phrases de plus en plus complexes | 9 | Comprendre qui fait quoi, quand et pourquoi · Hors de l'écran : l'enfant comprend ces phrases dans Klémo, il les dit avec vous |
| Distinguer é/in, a/an, o/on ; articuler f/v, s/z, p/b | 10 | Distinguer deux mots proches · Hors de l'écran : il faut parler à quelqu'un ; Klémo n'écoute pas l'enfant |
| Dire ce qu'on va faire et comment, participer à un échange | 11 | Hors de l'écran : il faut parler à quelqu'un ; Klémo n'écoute pas l'enfant |
| Expérimenter différents sons avec sa voix ; discriminer des sons | 13 | Fort ou doux, aigu ou grave, lent ou rapide · Entendre le début d'un mot · Hors de l'écran : il faut parler à quelqu'un ; Klémo n'écoute pas l'enfant |
| Scander et manipuler les syllabes : ajouter, enlever, permuter, fusionner, remplacer | 13 | Compter les syllabes · Réunir des syllabes · Entendre la même première syllabe · Enlever ou changer une syllabe |
| Nommer les lettres de son prénom et de mots connus | 13 | Reconnaître une lettre · Reconnaître son prénom |
| Relier capitales, minuscules scriptes et cursives | 13 | Relier une lettre dans plusieurs écritures |
| Donner le son de quelques lettres | 13 | Reconnaître une lettre · Entendre le début d'un mot |
| Jouer dans une autre langue | 15 | Hors de l'écran : Klémo ne parle que français |
| Nommer différents écrits, savoir à quoi et à qui ils servent | 16 | Savoir à quoi sert un écrit |
| Identifier les personnages, comprendre une histoire à structure répétitive | 16 | Comprendre une petite histoire |
| Tracer des lettres capitales, s'initier à la cursive | 18 | Tracer les lettres · Écrire une lettre sans tracé à suivre · Relier une lettre dans plusieurs écritures · Hors de l'écran : la tenue du crayon se travaille sur papier ; à cet âge, la cursive se lit dans Klémo, elle ne s'y trace pas encore |
| Comprendre que l'écrit code des sons, dicter à l'adulte, écrire à partir d'un modèle | 19 | Remettre les lettres d'un mot dans l'ordre · Hors de l'écran : dicter un message demande un adulte |

### Les activités physiques et artistiques

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Courir, lancer, sauter, s'équilibrer, danser, jouer en équipe | 22-25 | Hors de l'écran : il faut un corps, de la place et les autres |
| Dessiner, reproduire des motifs graphiques | 27-28 | Dessiner une forme · Hors de l'écran : il faut de vrais objets et des mains |
| Composer, découvrir des œuvres et des images | 29-30 | Connaître les couleurs · Hors de l'écran : il faut de vrais objets et des mains |
| Chanter, produire des sons, écouter et décrire une musique | 31-32 | Fort ou doux, aigu ou grave, lent ou rapide · Hors de l'écran : chanter et jouer d'un instrument se fait en vrai |
| Exprimer des émotions, jouer un rôle, voir un spectacle | 33-34 | Reconnaître les émotions · Hors de l'écran : il faut un corps, de la place et les autres |

### Les nombres, les formes, les longueurs, les masses et les motifs

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Dénombrer et constituer une collection, jusqu'à six | 38-39 | Reconnaître une quantité · Donner la bonne quantité |
| Comprendre qu'ajouter un, c'est passer au nombre suivant | 38 | Un de plus, un de moins |
| Comparer des quantités | 39 | Comparer deux quantités · Trouver autant d'objets |
| Composer et décomposer les nombres jusqu'à six | 39 | Trouver ce qui est caché |
| Lire et écrire les chiffres de un à six | 39 | Lire les chiffres · Tracer les chiffres · Écrire un nombre en chiffres |
| Connaitre la comptine de un à douze | 39 | Réciter les nombres |
| Comprendre le rang ; se déplacer sur une bande numérique | 42 | Premier, deuxième, troisième · Avancer et reculer sur une piste · Suivre la suite des nombres |
| Trouver le tout ou une partie ; trouver la case d'arrivée | 44 | Résoudre un petit problème · Avancer et reculer sur une piste |
| Partager équitablement ; réunir des groupes égaux | 45 | Partager en parts égales · Compter par paquets |
| Reconnaitre cube, boule, pyramide, cylindre ; triangle, carré, disque | 47 | Reconnaître un cube, une boule, un cylindre · Reconnaître une forme · Dessiner une forme · Hors de l'écran : les solides se prennent d'abord en main |
| Reproduire un assemblage | 47 | Retrouver un assemblage de formes |
| Comparer et ranger des longueurs | 48 | Comparer des longueurs · Ranger du plus court au plus long |
| Comparer des masses | 48 | Comparer lourd et léger · Hors de l'écran : soupeser se fait en vrai |
| Mémoriser, reconnaitre et prolonger un motif répétitif | 50 | Continuer un collier · Hors de l'écran : les motifs en gestes ou en sons se font avec le corps |

### Le temps et l'espace

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Dire le moment de la journée ; connaitre l'été et l'hiver | 51 | Le matin, le midi et le soir · Le jour, la nuit et les saisons |
| Savoir que la semaine a sept jours, y placer des repères | 51 | Réciter les jours de la semaine · Hier, aujourd'hui et demain |
| Restituer la chronologie d'une histoire | 53 | Remettre une histoire dans l'ordre |
| Percevoir des durées stables, enrichir les mots de la durée | 54 | Comparer des durées |
| Situer des objets entre eux et par rapport à soi | 55 | Se repérer : sur, sous, à côté |
| Représenter un espace connu ou un déplacement | 56 | Hors de l'écran : une maquette, un dessin, un trajet à faire en vrai |
| Caractériser l'environnement proche de l'école | 57 | L'école, le quartier et ses bâtiments |

### Le vivant, la matière et les objets

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Reconnaitre les étapes d'un cycle de vie | 59 | Naître et grandir · Le petit, la femelle et le mâle |
| Connaitre les besoins des animaux et des plantes, les déplacements, les milieux | 59 | Savoir comment vivent les animaux · Connaître les animaux · Connaître les plantes · Hors de l'écran : élever et planter se fait en vrai |
| Nommer les parties du corps | 60 | Connaître le corps et la famille |
| Nommer les organes des sens | 60 | Les cinq sens |
| Connaitre des règles d'hygiène | 60 | Prendre soin de soi |
| Distinguer un objet de sa matière | 61 | Connaître les matières |
| Choisir un outil adapté | 61 | Choisir le bon outil · Savoir à quoi servent les objets |
| Fabriquer à partir d'un modèle | 61 | Hors de l'écran : il faut de vrais objets et des mains |
| Reproduire des gestes respectueux de l'environnement | 61 | Trier et ne pas gaspiller |
| Faire fondre la glace, dissoudre, sentir l'air, essayer un aimant | 61-62 | L'eau, la glace et les mélanges · L'aimant, ce qui flotte et ce qui coule · Hors de l'écran : l'expérience se fait en vrai ; Klémo aide à la prévoir et à s'en souvenir |
| Prendre en compte les risques de la maison et de la rue | 62 | Éviter les dangers · Hors de l'écran : ne remplace jamais la surveillance |
| Vivre ensemble : attendre son tour, respecter les règles | 4 | Vivre ensemble · Hors de l'écran : cela se vit surtout avec les autres |

## Grande section (« à partir de 5 ans »)


### Le langage oral et écrit

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Comprendre et mémoriser des mots ; les organiser en catégories et en réseaux | 8 | Associer un mot à son image · Ranger les mots par famille · Reconnaître les émotions · Deux mots pour la même chose · Un mot, plusieurs sens · Deviner un mot grâce à un autre |
| Pronoms, temps, phrases complexes | 9 | Comprendre qui fait quoi, quand et pourquoi · Hors de l'écran : l'enfant comprend ces phrases dans Klémo, il les dit avec vous |
| Prononcer ch/s, ch/j et les consonnes doubles | 10 | Distinguer deux mots proches · Hors de l'écran : il faut parler à quelqu'un ; Klémo n'écoute pas l'enfant |
| Décrire, reformuler, émettre une hypothèse | 11 | Hors de l'écran : il faut parler à quelqu'un ; Klémo n'écoute pas l'enfant |
| Augmenter sa mémoire auditive | 13 | Fort ou doux, aigu ou grave, lent ou rapide · Comprendre une petite histoire |
| Supprimer, ajouter, remplacer, fusionner des syllabes | 14 | Compter les syllabes · Réunir des syllabes · Entendre la même première syllabe · Enlever ou changer une syllabe |
| Repérer et produire des rimes | 14 | Trouver une rime · Hors de l'écran : produire une rime demande de parler |
| Entendre, discriminer et situer des sons | 14 | Entendre le début d'un mot · Entendre un son dans un mot · Situer un son dans un mot |
| Connaitre le nom des lettres et leurs différentes graphies | 14 | Reconnaître une lettre · Relier une lettre dans plusieurs écritures |
| Distinguer des lettres proches (b/d, c/e/o, p/q) | 14 | Relier une lettre dans plusieurs écritures |
| Connaitre la valeur sonore des lettres, sauf les occlusives | 14 | Reconnaître une lettre · Entendre le début d'un mot |
| Discriminer des mots proches | 14 | Distinguer deux mots proches |
| Différencier les types d'écrits | 16 | Savoir à quoi sert un écrit |
| Connaitre les personnages types, leurs émotions et leurs intentions | 17 | Les personnages des contes · Comprendre une petite histoire · Reconnaître les émotions |
| Tracer des lettres en cursive, les enchainer | 18 | Tracer les lettres · Écrire une lettre sans tracé à suivre · Hors de l'écran : Klémo fait suivre du doigt le trajet de chaque lettre en cursive ; la tenue du crayon et les mots entiers s'apprennent sur papier |
| Segmenter une phrase en mots, un mot en syllabes | 19 | Comprendre qui fait quoi, quand et pourquoi · Compter les syllabes |
| Encoder des syllabes et des mots transparents | 20 | Reconnaître une syllabe écrite · Écrire une syllabe · Remettre les lettres d'un mot dans l'ordre |

### Les activités physiques et artistiques

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Courir, nager, s'équilibrer, danser, coopérer | 22-25 | Hors de l'écran : il faut un corps, de la place et les autres |
| Dessiner, créer des motifs, composer | 27-29 | Dessiner une forme · Connaître les couleurs · Hors de l'écran : il faut de vrais objets et des mains |
| Différencier des images : portrait, paysage, nature morte | 30 | Portrait, paysage ou nature morte |
| Chanter, créer des sons, connaitre des œuvres | 31-33 | Fort ou doux, aigu ou grave, lent ou rapide · Hors de l'écran : les œuvres s'écoutent en entier, avec un adulte |
| Jouer un rôle, rencontrer des artistes | 34 | Hors de l'écran : il faut un corps, de la place et les autres |

### Les nombres, les formes, les longueurs, les masses et les motifs

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Dénombrer et constituer une collection, jusqu'à dix | 40 | Reconnaître une quantité · Donner la bonne quantité |
| Comparer des quantités et des nombres | 40 | Comparer deux quantités · Trouver autant d'objets · Comparer deux nombres écrits |
| Composer et décomposer les nombres jusqu'à dix | 40 | Trouver ce qui est caché · Les doubles et les moitiés |
| Parcourir la suite des nombres jusqu'à trente, à partir de n'importe lequel | 40 | Réciter les nombres · Suivre la suite des nombres |
| Lire et écrire les chiffres | 40 | Lire les chiffres · Tracer les chiffres · Écrire un nombre en chiffres |
| Comprendre et utiliser le rang, changer de point de départ ou de sens | 42 | Premier, deuxième, troisième |
| Trouver le tout ou une partie, à deux puis trois parties | 45 | Résoudre un petit problème · Ajouter et enlever |
| Trouver une collection à partir d'une autre et de l'écart, même quand l'énoncé dit « de plus » pour un nombre plus petit | 45 | Résoudre un petit problème |
| Trouver ce qui a été ajouté ou retiré | 45 | Résoudre un petit problème · Un de plus, un de moins |
| Trouver la case de départ ou d'arrivée | 45 | Avancer et reculer sur une piste |
| Réunir des groupes égaux, trouver la valeur d'une part | 45 | Compter par paquets · Partager en parts égales |
| Reconnaitre cube, pavé, boule, pyramides, cylindre, cône | 47 | Reconnaître un cube, une boule, un cylindre · Hors de l'écran : les solides se prennent d'abord en main |
| Reconnaitre et nommer carré, rectangle, triangle, disque | 47 | Reconnaître une forme · Dessiner une forme |
| Reproduire des assemblages plus grands | 47 | Retrouver un assemblage de formes |
| Comparer et ordonner des longueurs et des masses | 48 | Comparer des longueurs · Ranger du plus court au plus long · Comparer lourd et léger |
| Décrire la structure d'un motif, quels que soient ses éléments ; motifs évolutifs | 50 | Continuer un collier · Hors de l'écran : les motifs qui grandissent se construisent avec de vrais objets |

### Le temps et l'espace

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Situer un évènement dans la semaine, dire la date | 53 | Réciter les jours de la semaine · Hier, aujourd'hui et demain |
| Nommer les mois et les saisons | 53 | Réciter les mois de l'année · Le jour, la nuit et les saisons |
| Ordonner les étapes d'un processus ou d'un évènement | 53 | Remettre une histoire dans l'ordre · Le matin, le midi et le soir |
| Comparer des durées ; comprendre qu'il existe un temps long | 54 | Comparer des durées · Autrefois et aujourd'hui |
| Distinguer la gauche de la droite, situer des objets | 56 | La gauche et la droite · Se repérer : sur, sous, à côté |
| Reconnaitre quelques espaces sur un planisphère | 56 | La Terre, les continents et la France |
| Reproduire et représenter un parcours sur un plan | 57 | Suivre un chemin avec des flèches · Lire un plan |
| Reconnaitre des espaces familiers ou non | 57 | L'école, le quartier et ses bâtiments · Reconnaître un paysage |

### Le vivant, la matière et les objets

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Identifier ce qui est propre à une espèce, classer des animaux | 59 | Connaître les animaux · Connaître les plantes · Vivant ou non vivant |
| Reconnaitre les étapes de la vie, les besoins | 59 | Naître et grandir · Le petit, la femelle et le mâle · Savoir comment vivent les animaux |
| Nommer quelques articulations | 60 | Le genou, le coude, la cheville · Connaître le corps et la famille |
| Prendre soin de son corps | 60 | Prendre soin de soi · Les cinq sens |
| Associer une solution technique à une fonction | 61 | Choisir le bon outil · Savoir à quoi servent les objets · Connaître les matières |
| Fabriquer en suivant une recette ou une fiche | 61 | Fabriquer, étape par étape · Hors de l'écran : il faut de vrais objets et des mains |
| Explorer ce qui flotte et ce qui coule | 61 | L'aimant, ce qui flotte et ce qui coule · Hors de l'écran : l'expérience se fait dans une bassine |
| Nommer les états de l'eau, repérer l'air, dissoudre | 62 | L'eau, la glace et les mélanges · L'aimant, ce qui flotte et ce qui coule |
| Agir pour l'environnement, prendre en compte les risques | 62 | Trier et ne pas gaspiller · Éviter les dangers |
| Vivre ensemble | 4 | Vivre ensemble |

## CP (cycle 2, première année)


### Français

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Décoder : associer lettres et sons, lire des syllabes et des mots | 4-5 | Reconnaître une lettre · Reconnaître une syllabe écrite · Reconnaître un mot écrit · Entendre le début d'un mot · Entendre un son dans un mot · Situer un son dans un mot |
| Lire à voix haute avec aisance | 5 | Hors de l'écran : il faut parler à quelqu'un ; Klémo n'écoute pas l'enfant |
| Comprendre une phrase, un texte : de qui on parle, ce qui n'est pas dit | 5 | Lire une phrase · Comprendre qui fait quoi, quand et pourquoi · Comprendre une petite histoire · Hors de l'écran : les textes longs et les livres se lisent avec un adulte |
| Connaitre des personnages et des récits | 5 | Les personnages des contes · Hors de l'écran : les œuvres se lisent en entier, en classe ou le soir |
| Écrire en cursive, copier, écrire sous la dictée | 9 | Tracer les lettres · Écrire une lettre sans tracé à suivre · Écrire une syllabe · Écrire un mot · Hors de l'écran : le cahier reste indispensable |
| Rédiger une phrase | 9 | Remettre les mots d'une phrase dans l'ordre · Hors de l'écran : l'enfant range les mots ; inventer sa phrase se fait sur papier |
| Écouter, dire, échanger | 13 | Hors de l'écran : il faut parler à quelqu'un ; Klémo n'écoute pas l'enfant |
| Enrichir son vocabulaire ; synonymes, contraires, familles de mots, sens d'un mot | 16 | Deux mots pour la même chose · Trouver le contraire · Deviner un mot grâce à un autre · Un mot, plusieurs sens · Ranger les mots par famille |
| Adapter sa façon de parler (familier, courant) | 16 | Hors de l'écran : cela se remarque en parlant |
| Connaitre l'ordre alphabétique | 16 | L'ordre alphabétique et les accents |
| Connaitre les accents et la lettre muette à la fin d'un mot | 16 | L'ordre alphabétique et les accents · Deviner un mot grâce à un autre |
| Reconnaitre une phrase : majuscule, point, sens | 20 | La majuscule, le point et la question · Remettre les mots d'une phrase dans l'ordre |
| Reconnaitre une question, un ordre, une exclamation, une négation | 20 | La majuscule, le point et la question |
| Distinguer le nom, le verbe, l'adjectif | 20 | Comprendre qui fait quoi, quand et pourquoi |
| Masculin et féminin, singulier et pluriel, accord du verbe ; « être » et « avoir » | 20 | Accorder les mots : un, une, des, je suis |

### Mathématiques

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Dénombrer et comparer des collections ; suite des nombres jusqu'à cent | 4 | Reconnaître une quantité · Réciter les nombres · Suivre la suite des nombres · Lire un nombre écrit en lettres |
| Connaitre la valeur des chiffres : dizaines et unités | 4 | Les dizaines et les unités |
| Comparer, encadrer et ranger des nombres | 4 | Comparer deux nombres écrits · Suivre la suite des nombres |
| Repérer un rang, jusqu'à vingtième | 4-5 | Premier, deuxième, troisième |
| Comprendre l'addition, la soustraction et leurs symboles | 5 | Calculer avec +, − et = · Ajouter et enlever |
| Poser une addition en colonnes | 5 | Hors de l'écran : l'addition posée s'apprend sur le cahier |
| Approcher la multiplication | 5 | Compter par paquets |
| Connaitre les tables d'addition, les doubles et les moitiés | 6 | Calculer avec +, − et = · Les doubles et les moitiés |
| Calculer de tête : ajouter dix, compléter à la dizaine | 6-8 | Calculer avec +, − et = |
| Résoudre des problèmes en une ou deux étapes | 9 | Résoudre un petit problème · Partager en parts égales · Compter par paquets |
| Mesurer en centimètres et en mètres, comparer des longueurs | 25 | Mesurer en centimètres · Comparer des longueurs · Hors de l'écran : la règle en main, sur de vrais objets |
| Comparer des masses | 25 | Comparer lourd et léger |
| Payer et rendre la monnaie | 25-26 | Payer avec des euros |
| Lire l'heure entière | 26 | Lire l'heure |
| Reconnaitre les solides et leurs faces | 32 | Reconnaître un cube, une boule, un cylindre |
| Reconnaitre les figures planes ; compter côtés et sommets | 32 | Reconnaître une forme · Compter les côtés et les sommets |
| Repérer des alignements, tracer à la règle | 32 | Compter les côtés et les sommets · Hors de l'écran : tracer à la règle se fait sur papier |
| Se repérer, lire un plan, coder un déplacement | 33 | Se repérer : sur, sous, à côté · La gauche et la droite · Lire un plan · Suivre un chemin avec des flèches · Retrouver un assemblage de formes |
| Lire un tableau ou un diagramme en barres | 37 | Lire un tableau ou un graphique |

### Histoire et géographie (programme de la rentrée 2026)

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Comprendre le jour et la nuit, les saisons | 3 | Le jour, la nuit et les saisons · La Terre, les continents et la France |
| Se repérer dans le calendrier : jours, mois, année | 3 | Réciter les jours de la semaine · Réciter les mois de l'année · Hier, aujourd'hui et demain · Comparer des durées |
| Connaitre les instruments qui mesurent le temps | 3 | Lire l'heure · Comparer des durées |
| Situer hier, demain, les générations ; construire une frise | 3 | Hier, aujourd'hui et demain · Autrefois et aujourd'hui · Hors de l'écran : Klémo ne montre qu'une petite frise ; la vraie se construit en classe, avec les photos de la famille |
| Se repérer dans la classe, l'école et le quartier ; lire un plan | 6 | L'école, le quartier et ses bâtiments · Lire un plan |
| Reconnaitre des paysages | 6 | Reconnaître un paysage |
| Situer continents, océans et France sur un planisphère | 6 | La Terre, les continents et la France |
| Situer les lieux les plus peuplés du monde | 6 | Hors de l'écran : trop abstrait en images seules |

### Sciences et technologie (programme de la rentrée 2026)

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Reconnaitre l'eau solide et liquide ; lire un thermomètre | 6 | L'eau, la glace et les mélanges · Hors de l'écran : l'expérience se fait en vrai |
| Distinguer le vivant du non vivant | 8 | Vivant ou non vivant |
| Connaitre le développement et le milieu de vie des êtres vivants | 8 | Naître et grandir · Savoir comment vivent les animaux · Connaître les animaux · Connaître les plantes |
| Agir pour l'environnement | 8 | Trier et ne pas gaspiller |
| Connaitre l'origine et les familles d'aliments | 11 | Savoir d'où viennent les aliments |
| Connaitre les articulations et le mouvement | 11 | Le genou, le coude, la cheville · Connaître le corps et la famille |
| Prendre soin de soi : sommeil, activité, écrans, mains, dents | 11 | Prendre soin de soi |
| Savoir à quel besoin répond un objet, de quoi il est fait | 13 | Fabriquer, étape par étape · Choisir le bon outil · Savoir à quoi servent les objets · Connaître les matières · Hors de l'écran : il faut de vrais objets et des mains |

### Enseignement moral et civique, arts, langues et sport

| Ce que demande le programme | Page | Dans Klémo |
|---|---|---|
| Reconnaitre ses émotions et celles des autres | EMC | Reconnaître les émotions |
| Connaitre les règles, les biens communs, l'intimité, les droits, le soin des animaux | EMC | Vivre ensemble · Éviter les dangers |
| Identifier le drapeau français, reconnaitre La Marseillaise | EMC | Les symboles de la France |
| Arts plastiques, musique, éducation physique | cycle 2 | Portrait, paysage ou nature morte · Connaître les couleurs · Hors de l'écran : créer, chanter et bouger se fait en vrai |
| Langue vivante étrangère | cycle 2 | Hors de l'écran : Klémo ne parle que français |

## Sources

- [Programme du cycle 1 (petite, moyenne et grande sections)](https://eduscol.education.gouv.fr/sites/default/files/document/programme-cycle-1-consolide-127565.pdf)
- [Français, cycle 2](https://www.education.gouv.fr/sites/default/files/document/Annexe%203%20%E2%80%93%20Programme%20de%20fran%C3%A7ais%20du%20cycle%202-403818.pdf)
- [Mathématiques, cycle 2](https://www.education.gouv.fr/sites/default/files/document/Annexe%204%20%E2%80%93%20Programme%20de%20math%C3%A9matiques%20du%20cycle%202-403821.pdf)
- [Histoire et géographie, cycle 2, rentrée 2026](https://www.education.gouv.fr/sites/default/files/document/annexe-3-programme-d-histoire-geographie-cycle-2-516776.pdf)
- [Sciences et technologie, cycle 2, rentrée 2026](https://www.education.gouv.fr/sites/default/files/document/bulletin-officiel-ndeg-24-du-11-juin-2026-519026.pdf)
- [Enseignement moral et civique](https://www.education.gouv.fr/sites/default/files/document/Bulletin%20officiel%20n%C2%B0%2024%20du%2013%20juin%202024-402177.pdf)

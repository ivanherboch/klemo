# Audit pédagogique — Klémo et l'école française

Décembre 2026, version 0.28.0. L'application est comparée aux textes de l'Éducation nationale, pris sur ses sites officiels : programmes, guides pour les enseignants, ressources d'accompagnement et conseils aux familles sur les écrans.

## Verdict

**Klémo a une leçon et des jeux pour 113 savoir-faire, de la petite section au CP**, rangés en 7 domaines. Le programme a été relu objectif par objectif : [le tableau point par point](programme-officiel.md) dit, pour chacun, quelle leçon le travaille, ou pourquoi il reste hors de l'écran.

Parler, bouger, dessiner, manipuler et écrire en cursive n'y sont pas : cela demande une conversation, un corps, des mains et de vrais objets. **Aucune application ne couvre à elle seule le programme.**

**Ce que la 0.15.0 avait corrigé.** Le premier audit (0.14.0) corrigeait la façon de dire les lettres, mais il laissait passer trois écarts plus importants :

1. **Klémo faisait surtout lire, alors que la maternelle fait surtout écouter.** Frapper, compter et réunir des syllabes à l'oral manquait complètement.
2. **Tout était proposé à tout le monde.** Un enfant de 4 ans voyait des syllabes et des mots à lire, qui sont un travail de CP.
3. **L'application se présentait comme un jeu à faire seul.** Le ministère déconseille les écrans entre 3 et 6 ans, sauf usage exceptionnel, avec un adulte.

Les deux premiers sont corrigés. Le troisième dépend de la famille : l'Espace parents donne maintenant le conseil du ministère, et les séances de maternelle sont plus courtes.

## Le programme de maternelle, domaine par domaine

| Domaine du programme | Dans Klémo | Hors de l'écran |
|---|---|---|
| **Le langage** (oral et écrit) | Vocabulaire, familles de mots, émotions, histoires et personnages, qui fait quoi, à quoi sert un écrit, jeux d'oreille, prénom, lettres | Parler, raconter, écouter des histoires longues, la cursive, les autres langues |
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
| Ranger les mots par famille | PS | « Attribuer un objet à une catégorie », « ranger des jeux familiers par catégorie » (p. 7), « trouver un intrus » (p. 8) | En PS, 4 ou 5 choses à ranger dans deux maisons ; l'intrus surtout en GS |
| Distinguer deux mots proches | PS | « Dire des comptines courtes comprenant des phonèmes proches » (p. 12-13) | `gâteau` et `bateau`, en images |
| Reconnaître les émotions | PS | « Les mots des émotions, des sentiments » (p. 8) | Le visage seulement en PS ; ce qu'on devine ensuite |
| Comprendre une petite histoire | PS | Des histoires proches de « la vie quotidienne (le bain, le coucher, etc.) », puis « les informations implicites » (p. 16) | En PS, le plus souvent un album de trois pages, puis une question ; deviner surtout en GS |

**Entendre les sons des mots**

| Savoir-faire | Classe | Ce que dit le programme | Limite dans Klémo |
|---|---|---|---|
| Frapper les syllabes d'un mot | PS seule | « Frapper les syllabes d'un mot dans ses mains » (p. 12) | Léo dit la syllabe à chaque coup ; on ne compte pas |
| Reconnaître un bruit ou un instrument | PS seule | « Discriminer et identifier des sons familiers » (p. 12), « reconnaitre, à l'écoute seulement, les sons du quotidien » (p. 32), « faire sonner quelques petits instruments » (p. 31) | Huit bruits fabriqués par calcul ; un vrai tambour vaut mieux |
| Compter les syllabes | MS | « Dénombrer les syllabes de mots familiers » (p. 13) | Jamais de mot en « e » muet |
| Réunir des syllabes | MS | « Fusion » (p. 13) | — |
| Entendre la même première syllabe | MS | « Discriminer une syllabe » et classer (p. 13) | Pièges proches si l'enfant est à l'aise |
| Enlever ou changer une syllabe | GS | « Supprimer, ajouter, remplacer » (p. 14, dès 4 ans p. 13) | Gardé pour la GS, par prudence |
| Trouver une rime | GS | « Repérer et produire des rimes » (p. 14) | Repérer seulement : l'écran ne peut pas écouter |
| Entendre le début d'un mot | MS | Son des lettres (p. 13-14) | Voyelles en MS ; sons qui durent et intrus en GS |
| Entendre un son dans un mot | GS | « Entendre, discriminer » des phonèmes (p. 14) | Voyelles seulement |

**Lettres, lire et écrire**

| Savoir-faire | Classe | Ce que dit le programme | Limite dans Klémo |
|---|---|---|---|
| Reconnaître son prénom | PS | « Retrouver l'étiquette de son prénom » (p. 13) | En capitales |
| Reconnaître une lettre | PS | « Certaines lettres de son prénom » avant 4 ans, puis toutes (p. 13) | Trois lettres du prénom en PS ; prénom et voyelles en MS |
| Relier une lettre dans plusieurs écritures | MS | « Les trois graphies » en GS (p. 14) | Capitale et script en MS, cursive en GS |
| Tracer des traits, des ronds et des boucles | PS seule | « Traits verticaux, traits horizontaux, points, boucles et cercles » (p. 17) | Au doigt ; le crayon et la peinture d'abord |
| Tracer les lettres | MS | Capitales (p. 17) | La cursive reste sur papier |
| Écrire une lettre sans tracé à suivre | MS | « Tracer des lettres capitales » (p. 18) ; l'enseignant écrit « sous les yeux de ses élèves » (p. 17) | Léo écrit d'abord ; capitale, script ou cursive acceptés ; jamais jugé |
| Écrire son prénom sans modèle dessous | MS | « Copier en lettres capitales son prénom » à partir de 4 ans (p. 18) | Sur l'ardoise magique ; modèle en capitales |
| Reconnaître, puis écrire une syllabe | GS | Encoder des syllabes (p. 12 et 18) | Première étape en GS |
| Reconnaître, puis écrire un mot | CP | Programme du cycle 2, p. 4 | Mots déchiffrables seulement |

**Les nombres**

| Savoir-faire | Classe | Ce que dit le programme | Limite dans Klémo |
|---|---|---|---|
| Reconnaître, donner ; trouver autant | PS | Collections « jusqu'à trois, voire quatre » (p. 37), puis six (p. 39), puis dix (p. 40) | 3 puis 4 en PS, 6 en MS, 10 ensuite |
| Un voyageur pour chaque siège | PS seule | « La situation du voyageur » : « un voyageur sur chaque siège », sans siège vide ni voyageur en trop (p. 37) | 2 ou 3 sièges, 4 quand c'est facile ; jamais noté |
| Comparer deux quantités | PS | « Un facteur au moins égal à deux », sans « se limiter aux petites collections » (p. 38) | En PS, toujours au moins le double, jusqu'à 8 objets |
| Lire les chiffres | PS | Représentation chiffrée (p. 38-40) | 3 puis 4 en PS, 6 en MS, 10 ensuite |
| Tracer les chiffres | MS | « Écrire en chiffres les nombres de un à six » (p. 39), puis à dix (p. 41) | 6 en MS, 9 ensuite |
| Écrire un nombre en chiffres | MS | « Représenter par une écriture chiffrée une quantité » (p. 39 et 41) | Toujours après avoir compté des objets ; 6 en MS, 9 ensuite |
| Réciter les nombres | PS | « De un à six » (p. 38), « à douze » (p. 39), « à trente » et à rebours (p. 41) | Les mêmes |
| Un de plus, un de moins | PS | Le nombre suivant (p. 37-40) | « De moins » en GS |
| Trouver ce qui est caché | PS | Parties et tout (p. 44) ; « deux, trois, voire quatre » avant 4 ans (p. 38) | Total de 4 en PS, 6 en MS, 10 ensuite |
| Ajouter et enlever | GS | Problèmes d'ajout et de retrait (p. 43-45) | Soustractions au CP |
| Partager en parts égales | MS | « Six gâteaux à partager équitablement entre deux poupées » (p. 45) | Entre deux |
| Suivre la suite des nombres | MS | Suite orale et bande numérique (p. 39-42) | 6 en MS, 10 ensuite |
| Premier, deuxième, troisième | MS | « Comprendre la notion de rang » (p. 42) | 4 animaux en MS, 5 ensuite |
| Avancer et reculer sur une piste | MS | « D'une ou de deux unités » (p. 42) | 2 cases en MS, 3 ensuite |

**Formes, tailles et motifs**

| Savoir-faire | Classe | Ce que dit le programme | Limite dans Klémo |
|---|---|---|---|
| Reconnaître une forme | PS | « De même forme qu'un objet donné » avant 4 ans (p. 46) ; triangle, carré, disque ; rectangle à 5 ans (p. 47) | En PS, des formes à mettre dans leur trou (« encastrer des objets », p. 47), puis un modèle à retrouver |
| Dessiner une forme | MS | « Reproduire différents motifs (boucles, spirales, formes géométriques, etc.) » (p. 28) ; triangle, carré, disque, puis rectangle à 5 ans (p. 47) | Au doigt, après Léo ; un carré un peu de travers est accepté |
| Retrouver un assemblage de formes | PS | « Au plus quatre éléments », puis « au maximum cinq » (p. 47) | En PS, on pose 3 ou 4 pièces sur un modèle ; ensuite, on reconnaît, et assembler se fait en vrai |
| Continuer un collier | PS | « Recopier à l'identique » une « alternance » avant 4 ans (p. 49), « prolonger l'amorce d'un motif répétitif » (p. 50) | En PS, on enfile les perles du même collier, deux couleurs ; jamais de motif évolutif |
| Comparer des longueurs | PS | Des longueurs « très différentes » avant 4 ans (p. 48) | En PS, du simple au double |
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
| Connaître les animaux, les plantes | PS | « Tête, bouche, bec, yeux, pattes, nageoires, ailes » ; « racine, tige, feuille, fleur » (p. 59) | Le petit et l'adulte d'une espèce manquent : pas de photos |
| Connaître le corps et la famille | PS | « Nommer et représenter quelques parties du corps » (p. 59) | En PS, on montre celles de Léo, puis les siennes ; à quoi elles servent ensuite |
| Les cinq sens | MS | « Associer les yeux et la vue, le nez et l'odorat » (p. 60) | — |
| Prendre soin de soi | PS | « Règles d'hygiène corporelle » (p. 60) | — |
| Savoir à quoi servent les objets ; connaître les matières | PS | « Leur nom et leur fonction » ; papier, métal, bois (p. 61) | — |
| Éviter les dangers | MS | « Prendre en compte les risques » (p. 62) | Ne remplace pas la surveillance |
| Connaître les couleurs | PS | Décrire les « couleurs » d'un album avant 4 ans (p. 30) ; « mélanger du jaune avec du bleu » (p. 11) | Quatre couleurs franches en PS, à trier ; les mélanges en GS |

### Comment ils se travaillent

- **Une leçon avant le premier jeu.** Léo montre et nomme deux à quatre images ; rien n'est demandé. Pour les gestes (tracer, réciter, donner, faire glisser une syllabe), le geste est la leçon.
- **Une seule nouveauté par séance** avec le bouton vert, jusqu'à ce que tout le programme de la classe ait été vu. Ce qui a posé problème revient avec sa leçon.
- **Vous pouvez choisir.** L'Espace parents permet de limiter le bouton vert à certains savoir-faire. Seuls ceux de la classe sont proposés, avec ceux des classes d'avant. **Nous conseillons le programme de la classe** : ne travailler que les lettres ou les nombres laisserait de côté le langage, que le programme place en premier.

### Ce qui reste hors de l'écran, et pourquoi

| Dans le programme | Pourquoi pas dans Klémo | À faire à la maison |
|---|---|---|
| Parler, raconter, construire ses phrases (p. 6-11) | L'application n'écoute pas l'enfant | Raconter sa journée, une histoire du soir |
| Prendre les solides en main (p. 46-47) | Klémo aide à les reconnaître et à les relier à des objets, mais le programme écarte les dessins en perspective en maternelle (p. 46) | Cubes, boîtes, ballons |
| La cursive (p. 17-18) | Le geste s'apprend sur papier, avec l'enseignant | Suivre le cahier de l'école |
| Motifs en sons ou en gestes (p. 49-50) | Ils se font avec le corps | « Tape, tape, saute », et on recommence |
| Mélanger, dissoudre, faire flotter, aimanter pour de vrai (p. 60-62) | Klémo demande ce qui va se passer, mais « manipuler » vient avant l'image | Cuisine, bain, jardin |
| Vivre la date, la durée, les trajets (p. 53-57) | Klémo en apprend les mots ; le reste se vit | Un calendrier, un sablier, le chemin de l'école |
| Activités physiques et artistiques (p. 21-34) | Elles demandent un corps et des mains | Parc, danse, peinture, chansons |

## Les nombres et le monde : ce que disent les textes, ce que fait Klémo

| Ce que disent les textes | Dans Klémo |
|---|---|
| « Constituer une collection d'un cardinal donné (jusqu'à six objets) » à 4 ans, « jusqu'à dix, voire au-delà » à 5 ans. [Programme, p. 40-41] | Jusqu'à 6 en moyenne section, jusqu'à 10 en grande section. |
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
| **Petite section** | Les objectifs « à aborder avant 4 ans » : « scander » et « frapper les syllabes d'un mot » [p. 12], des quantités « jusqu'à trois, voire quatre » [p. 37]. | Une boîte à jouets où l'on pose et range, des mots et de petits albums, son prénom, le tambour et les bruits, des traits et des ronds, les nombres jusqu'à 3 puis 4, les formes, le jour et la nuit, le monde. Deux images au choix, séances plus courtes. **Rien à lire.** |
| **Moyenne section** | « Nommer les lettres de son prénom et quelques lettres de mots connus » ; « à l'oral et sans support écrit, dénombrer les syllabes de mots familiers ». [Programme, p. 13] | Lettres du prénom et voyelles, jeux d'oreille, nombres jusqu'à 6 et formes, une boîte à jouets pour partager, trier et ordonner, le monde. **Rien à lire.** |
| **Grande section** | Valeur sonore des lettres « hormis les occlusives » (`p`, `t`, `k`, `b`, `d`, `g`), intrus au début des mots, trois écritures. [Programme, p. 14] | La même chose, avec les sons qui durent, l'intrus, les premières syllabes écrites et les nombres jusqu'à 10. Pas de mots à lire. |
| **CP** | « Il ne donne à lire que des mots […] déchiffrables. » [Programme du cycle 2, p. 4] | Syllabes, puis mots, étape par étape. Les nombres et le monde y restent ceux de la grande section : une révision, pas le programme de mathématiques du CP. |

La maternelle sert à « préparer l'apprentissage de la lecture et de l'écriture qui est conduit au cours préparatoire » [Programme, p. 6]. Un enfant de 4 ou 5 ans qui ne lit pas de mots est donc **exactement là où l'école l'attend**.

## Ce qui change dans la 0.15.0

| Avant | Ce que demandent les textes | Maintenant |
|---|---|---|
| Aucun jeu sur les syllabes entendues. | « À 4 ou 5 ans, apparaissent l'identification et la segmentation en syllabes orales. » [Ressource, activités phonologiques] | Trois jeux d'oreille : le tambour (frapper), les ronds (compter), le robot (réunir des syllabes dites « de manière saccadée »). |
| — | « Lors des tâches portant sur les mots isolés, le nom est travaillé sans déterminant. » [Guide maternelle, p. 28] | Léo dit « vélo », pas « un vélo », qui aurait une syllabe de trop. |
| — | Le « e » final s'entend dans certaines régions. [Guide maternelle, p. 30] | Aucun mot à compter ne finit par un « e » muet : `chaise` a une ou deux syllabes selon l'accent. |
| L'abécédaire s'ouvrait sur A. | « Le prénom est un support privilégié. » [Guide maternelle, p. 41] | Il s'ouvre sur l'initiale de l'enfant. En moyenne section, les jeux commencent par les lettres de son prénom. |
| Les premiers mots (`papa`, `vélo`, `moto`) contenaient des lettres enseignées plus tard. | Des mots « déchiffrables » seulement. [Cycle 2, p. 4] | `lama`, `mur`, `sol`, `salami`… : toutes les lettres sont déjà vues. |
| 10 exercices par séance, puis un bouton pour recommencer. | Des séances courtes. [Ressource, activités phonologiques] | 8 exercices en maternelle, puis Léo dit « À bientôt ! ». |
| « Laisser votre enfant jouer seul ». | 3 à 6 ans : « Déconseillé et exceptionnel. Uniquement accompagné d'un adulte avec contenus éducatifs. » [Bien grandir avec les écrans] | « Jouer avec votre enfant », avec ce conseil et des idées pour refaire le jeu sans écran. |

## Ce que la 0.14.0 avait déjà corrigé

- Léo ne dit plus « ème, a, ma » : « un élève qui ne connaît que le nom de la lettre /r/ peinera à comprendre que RO fait /ro/ et non /èr-o/ ». [Guide maternelle, p. 43]
- « Commence comme lapin » remplace « commence par aile ». L'abécédaire dit « a, comme dans avion ». [Guide maternelle, p. 37-38]
- Chaque lettre est montrée dans les trois écritures ; l'ardoise montre des capitales. [Programme, p. 13 et 17]

## Ce qui était conforme et n'a pas changé

- Voyelles et consonnes longues d'abord ; `b`/`d`, `p`/`q`, `m`/`n`, `f`/`v` jamais opposées au début.
- Le vocabulaire, « prioritaire » en maternelle [Programme, p. 6] : l'imagier garde sa carte sur l'accueil, et son bouton vert lance des jeux de vocabulaire.
- Aucune note, aucun chrono, aucune comparaison ; la réponse est montrée après quelques essais.

## Ce que la 0.17.0 ajoute

- **La difficulté suit l'enfant, à l'intérieur de sa classe.** Un jeu simplifié ou plus difficile garde les limites des tableaux ci-dessus : jamais plus de 4 objets à compter en petite section, de 6 en moyenne section, de 10 ensuite, jamais un mot à lire en maternelle.
- **L'enfant écoute la consigne en entier avant de répondre.**
- Les parents voient ce qui est acquis et ce qui est en cours. Ces mots décrivent seulement les jeux de Klémo : ils ne remplacent pas l'évaluation de l'enseignant.

## Ce que la 0.18.0 ajoute

- **38 savoir-faire de plus** : de 19 à 57, tous avec une petite leçon, sauf les gestes et les syllabes écrites, qui s'apprennent en les faisant.
- **Un programme personnalisé** au choix des parents, dans les limites de la classe.

## Ce que la 0.19.0 ajoute

- **La petite section** : 31 savoir-faire, tous pris dans les objectifs « à aborder avant 4 ans ».
- **Deux gestes qui préparent la suite** : frapper les syllabes avant de les compter, tracer des traits et des ronds avant les lettres.
- **Des limites plus basses** : deux images au choix, trois quand tout est facile ; des écarts francs entre deux quantités ou deux longueurs ; des histoires du quotidien.
- **Ce qui attend 4 ans**, comme dans le programme : compter et réunir des syllabes, les cinq sens, lourd et léger, les jours de la semaine, tracer des lettres et des chiffres. Les dangers attendent aussi : le programme en parle surtout à partir de 5 ans.

## Ce que la 0.20.0 ajoute

- **Écrire, pas seulement repasser** : sur l'ardoise magique, l'enfant écrit une lettre sans modèle dessous et Léo la lit. Le programme demande de copier son prénom en capitales à partir de 4 ans [p. 18] : ses lettres restent visibles au-dessus de l'ardoise.
- **Aucune note** : un essai maladroit n'est jamais « faux ». Léo se tait dans le doute, ou montre comment la lettre s'écrit.
- **Une lettre à l'envers**, courante à cet âge, est montrée une fois dans le bon sens, puis acceptée.
- **En petite section**, pas de prénom à copier : l'enfant écrit ce qu'il veut.

## Ce que la 0.21.0 ajoute

- **Écrire dans les séances, plus seulement sur l'ardoise à part** : une lettre, un nombre ou une forme. Ces exercices prennent la place d'un tracé : la séance n'est pas plus longue.
- **Du modèle à la mémoire**, comme en classe : Léo écrit sous les yeux de l'enfant [p. 17], son tracé s'efface, puis l'enfant écrit seul. Une lettre se suit d'abord du doigt, et s'écrit sans tracé la fois d'après ; en grande section, son écriture alterne avec son son.
- **Un nombre s'écrit pour dire combien** : l'enfant compte des objets, puis écrit le chiffre. « Ne pas aborder l'écriture chiffrée des nombres avant d'en avoir installé le sens en termes de quantité » [p. 36].
- **Toutes les écritures sont reconnues**, car elles sont toutes au programme. Léo, lui, ne montre que des capitales : la cursive s'apprend avec l'enseignant.
- **Rien n'est jugé** : Léo dit ce qu'il voit, remontre, laisse repasser sur son tracé, puis remercie et passe à la suite. Aucun de ces essais ne compte comme une erreur dans l'Espace parents.
- **Rien de tout cela en petite section** : l'écriture commence à 4 ans.

## Ce que la 0.22.0 change

- **Les mêmes savoir-faire, mieux rangés** : quatre cartes à l'accueil. L'abécédaire, les syllabes à l'oreille, les syllabes écrites et les mots se retrouvent ensemble, comme dans le programme, où le nom des lettres et les sons des mots préparent la lecture.
- **On écrit plus souvent** : presque à chaque séance de sept minutes, et une fois sur trois dans les plus courtes, sans que la séance s'allonge.
- **Le paysage de l'accueil suit la saison et le jour ou la nuit**, qui sont au programme : de quoi en parler avec l'enfant.
- **Plaire sans retenir** : Léo répond quand on le touche et des bulles montent en fin de séance, mais rien ne se gagne, ne se perd ni ne s'accumule. Le ministère déconseille les écrans de 3 à 6 ans : l'application n'invite jamais à enchaîner.

## Ce que la 0.23.0 ajoute

La petite section demandait presque toujours de choisir entre deux images. Or le programme y parle surtout de prendre, poser, ranger et construire.

- **On manipule d'abord, on reconnaît ensuite.** Huit savoir-faire se font maintenant avec les mains : mettre les formes dans leur trou, asseoir les voyageurs, ranger par famille ou par couleur, fabriquer un sapin ou une maison, enfiler un collier, mettre la balle sous la table, montrer les oreilles de Léo. Les cartes à choisir reviennent de temps en temps.
- **Chaque séance guidée contient au moins un jeu de ce genre**, sans être plus longue.
- **Une erreur ne ferme rien** : la pièce revient, Léo dit pourquoi, et l'enfant recommence autant qu'il veut.
- **Deux savoir-faire de plus**, tous deux « à aborder avant 4 ans » : reconnaître un bruit [p. 12 et 32], et la « situation du voyageur » [p. 37].
- **Des albums plus souvent que des phrases** : trois pages que l'enfant tourne, sur « le bain, le coucher » [p. 16], le goûter et la pluie, puis une question sur ce qu'il vient d'entendre.
- **Les autres classes ne changent pas.**

## Ce que la 0.24.0 ajoute

« La manipulation s'effectue d'abord sur des objets du quotidien » [Programme, p. 36] : cela vaut aussi après 4 ans. La moyenne section, la grande section et le CP ont maintenant leur boîte à jouets. Dans les autres séances, ces savoir-faire se font avec les mains la première fois, puis une fois sur deux.

| Ce que dit le programme | Le jeu |
|---|---|
| À 4 ans, « six gâteaux à partager équitablement entre deux poupées » ; « distribuer des objets un à un ou deux à deux ». [p. 45] | Partager des fruits entre deux animaux : 4 ou 6 en moyenne section, jusqu'à 10 ensuite. |
| « Compléter une bande numérique lacunaire » ; « se déplacer pour occuper un rang donné dans une file ». [p. 42-43] | Replacer les nombres tombés, jusqu'à 6 puis jusqu'à 10. Mettre un animal sur le troisième siège, en comptant depuis la locomotive. |
| « Reproduire un modèle […] comportant jusqu'à cinq éléments » [p. 47], puis « des puzzles, des pavages, des tangrams » [p. 56]. | Fabriquer un sapin, une fusée ou un robot d'après un modèle. En grande section, seule l'ombre de l'image est visible. |
| « Trier et classer des formes géométriques », « indépendamment d'autres critères comme la couleur, la taille ». [p. 47] | Mettre chaque forme dans sa boîte, quelle que soit sa couleur. Le rectangle attend la grande section. |
| « Prolonger l'amorce d'un motif répétitif ». [p. 50] | Continuer un collier : deux perles qui alternent, puis des motifs de trois. |
| « Ordonner des objets rectilignes selon leur longueur (au maximum cinq) ». [p. 48] | Ranger 3 ou 4 crayons du plus court au plus long, 5 au plus en grande section. |
| « Restituer la chronologie des actions majeures d'une histoire simple ». [p. 53] | Remettre dans l'ordre les trois images d'une petite histoire. |
| « Ranger des jeux familiers par catégorie ». [p. 8] | Ranger deux familles, trois en grande section. |

- **« Donne-moi deux poires » était mal fait** : l'enfant touchait une poire et une autre partait. Le geste et ce qu'il produit correspondent maintenant.
- **Au CP, ces jeux sont ceux de la grande section** : une révision, pas le programme de mathématiques.
- **La boîte à jouets n'est pas une récompense** : elle est toujours ouverte, et rien n'y est compté.

## Ce que la 0.25.0 ajoute

Cette version ne change pas les contenus, mais le moment où ils arrivent et le temps passé devant l'écran.

- **Un temps de jeu limité par défaut** : 15 minutes, puis une heure de pause. Le ministère déconseille les écrans de 3 à 6 ans, sauf usage exceptionnel avec un adulte. Ces durées sont notre choix, pas un chiffre officiel : elles se règlent.
- **L'arrêt est préparé, jamais brutal** : Léo prévient, le jeu ou la leçon commencés vont au bout, l'enfant éteint lui-même la lampe. La lune qui avance vers le soleil montre le temps qui reste à qui ne lit pas l'heure.
- **La pause n'est ni une punition ni une attente à rejouer** : rien ne s'y gagne, rien ne sonne à la fin, et Léo invite à aller jouer à autre chose.
- **Du nouveau à chaque séance** : un savoir-faire jamais travaillé dans la classe, sa leçon d'abord. Ce qui a posé problème revient un autre jour. Si quatre savoir-faire ou plus résistent, on consolide avant d'ajouter.
- **Un suivi en mots, sans note** : « Réussit très bien » demande plusieurs jeux réussis seul, « À renforcer » plusieurs jeux où il a fallu aider. Une seule erreur ne compte pas. Les gestes et les comptines ne sont jamais jugés, et l'enfant ne voit rien de tout cela.
- **Des conseils, pas des décisions** : cibler quelques leçons, reprendre le programme complet, ou essayer une autre classe dans Klémo. Ces conseils viennent de quelques jeux sur un écran ; ils ne disent rien du niveau scolaire de l'enfant, et l'enseignant reste le bon interlocuteur.
- **Écouter plutôt qu'appuyer** : la flèche verte s'ouvre quand Léo a nommé la page, et Léo cesse de répéter ce qu'il vient de dire trois fois.

## Ce que la 0.27.0 ajoute

Cette version ne change pas les contenus, mais la façon de dire ce qui est su et l'ordre dans lequel les leçons reviennent.

- **« Acquis » se prouve dans la durée** : réussi du premier coup trois jours différents, jusqu'aux jeux les plus difficiles de la classe. Dix réussites le même jour ne suffisent pas. Ces seuils sont notre choix, pas un barème officiel.
- **Quatre états en mots** : acquis, en bonne voie, à renforcer, à découvrir. Pas de note, pas de pourcentage, aucune comparaison avec d'autres enfants. Les gestes et les comptines restent « pratiqués », jamais jugés.
- **Une révision de plus en plus espacée** pour ce qui est acquis, et un retour plus fréquent de ce qui fait hésiter.
- **Les bases d'abord** : quand une leçon résiste, celle qui la prépare revient aussi. Cet ordre entre les leçons est le nôtre ; il suit la progression des classes sans en être une copie.
- **Un répit après deux jeux difficiles**, pour que l'enfant ne termine pas découragé.
- **À lire avec recul** : Klémo voit quelques jeux sur un écran. Il ne sait pas si l'enfant était fatigué, aidé ou distrait, et il ne remplace ni le regard des parents ni celui de l'enseignant.

## Ce que la 0.28.0 ajoute

Le programme a été relu en entier pour les quatre classes, objectif par objectif, et chaque manque qui pouvait se travailler honnêtement sur un écran a reçu une leçon et des jeux.

- **49 savoir-faire de plus** : 7 commencent en petite section, 15 en moyenne section, 11 en grande section et 16 au CP.
- **Le CP a maintenant ses mathématiques, son temps et son monde** : dizaines, calculs, monnaie, centimètres, heure, tableaux, phrases, accords, France et planisphère. Avant, il n'y retrouvait que la grande section.
- **Le CP suit les programmes de la rentrée 2026** : l'histoire-géographie et les sciences y remplacent « Questionner le monde ».
- **Le tableau point par point est vérifié par un test** : une leçon citée dans la mauvaise classe, ou oubliée, fait échouer la compilation.
- **« Couvrir » veut dire « rencontrer »** : chaque point a au moins une leçon et quelques jeux. L'école, elle, y revient toute l'année, avec des objets, des livres et des échanges.

## Ce que la 0.33.0 change

- **Les mêmes savoir-faire, sans étagères** : chaque activité de la classe a sa carte à l'accueil. L'ordre reste celui du programme : le langage (lettres, syllabes à l'oreille ou écrites, mots), l'écriture, les nombres, les objets à manipuler, le monde.
- **Le nom, l'image et le geste ensemble** : dans l'abécédaire, l'enfant entend la lettre, la voit dans ses trois écritures et la trace sur la même page, sans rien ouvrir. Il écoute d'abord : le tracé attend que Léo ait nommé la lettre.
- **Pas de tracé de lettres en petite section** : l'écriture commence à 4 ans, comme dans les séances. L'abécédaire y montre et fait entendre les lettres.

## Ce que la 0.34.0 change

- **Une seule chose à faire à l'ouverture** : toucher la flèche verte. La séance qu'elle compose suit la classe et ce que l'enfant sait déjà ; choisir une activité reste possible, à un glissement du doigt.
- **Le mot-repère commence par la lettre**, comme sur les affiches des classes : E comme escargot, Q comme quille, U comme usine, W comme wagon, X comme xylophone, Y comme yaourt. L'enfant voit la lettre au début du mot, là où il la cherche.
  À savoir : c'est le nom de la lettre qui est présenté, pas son son. Le E d'escargot se dit « è », et le W de wagon se dit « v ».
- **Un mot cité s'entend tel quel** : « comme dans… avion », sans liaison. L'enfant qui écoute le début du mot n'entend plus un « z » qui n'y est pas.

## Limites

- **La petite section est l'âge où l'écran apporte le moins.** Le ministère le proscrit avant 3 ans et le déconseille de 3 à 6 ans, sauf usage exceptionnel avec un adulte. À 3 ans, manipuler, parler et bouger comptent bien plus que tout ce que Klémo peut proposer. Glisser une image du doigt n'est pas tenir un objet : une vraie boîte à formes, de vraies perles et un vrai tambour restent préférables.

- **Reconnaître n'est pas produire.** Presque tous les jeux demandent de toucher une image. Trouver une rime dans trois images est plus facile qu'en inventer une, ce que l'école demande aussi. L'écriture fait exception, avec l'ardoise magique et les exercices où l'on écrit.
- **Léo peut mal lire une lettre.** Il a appris sur des écritures d'adultes et des tracés déformés par calcul, pas sur des écritures d'enfants. Un adulte à côté reste le meilleur lecteur. Et le doigt sur un écran ne remplace ni le crayon ni le papier.

- **Le temps d'écran reste votre décision.** Même améliorée, l'application ne remplace ni les jeux, ni les livres, ni l'enseignant. À éviter : le matin avant l'école, pendant les repas, dans la chambre, avant de dormir.
- **Compter sur un écran ne remplace pas la manipulation**, que le programme place en premier : mettre la table ou distribuer des parts reste la meilleure leçon.
- **Le CP est couvert par de petites leçons, pas par un cours.** Klémo aide à reconnaître et à s'entrainer ; la lecture suivie, l'écriture cursive, les opérations posées et les vraies mesures restent en classe et sur le cahier.
- **Les solides sont dessinés en relief**, alors que le programme de maternelle préfère les vrais objets. C'est notre plus grand écart : proposez d'abord un vrai cube et une vraie boule.
- **Le son seul d'une consonne** (« mmm », « sss ») n'est pas dit : la voix du téléphone ne le produit pas de façon sûre. Un adulte peut le dire avec l'enfant.
- **La cursive ne se trace pas** dans l'application : elle s'apprend sur papier, avec l'enseignant.
- **Q** ne figure pas parmi les lettres du prénom travaillées dans les jeux ; il est dans l'abécédaire.
- Les phrases ajoutées dans cette version n'ont pas été écoutées sur un téléphone, et aucun enfant ne les a encore essayées.
- Cet audit ne remplace pas l'avis de l'enseignant, qui connaît la méthode de la classe et l'enfant.

## Sources

- [Programme de l'école maternelle](https://eduscol.education.gouv.fr/sites/default/files/document/programme-cycle-1-consolide-127565.pdf), BO n° 41 du 31 octobre 2024 et n° 19 du 7 mai 2026.
- [Guide « Pour préparer l'apprentissage de la lecture et de l'écriture à l'école maternelle »](https://eduscol.education.gouv.fr/sites/default/files/document/guide-pour-preparer-l-apprentissage-de-la-lecture-et-de-l-ecriture-l-ecole-maternelle-67698.pdf).
- [Ressource « Les activités phonologiques »](https://eduscol.education.gouv.fr/sites/default/files/document/ressc1section2partie2activitesphonologiques569598pdf-74055.pdf), maternelle.
- [« Bien grandir avec les écrans »](https://eduscol.education.gouv.fr/sites/default/files/document/flyerreperesnumerique-113379.pdf) et [la page du ministère](https://www.education.gouv.fr/bien-grandir-avec-les-ecrans-des-reperes-pour-chaque-age-451121).
- [Programme de français du cycle 2](https://www.education.gouv.fr/sites/default/files/document/Annexe%203%20%E2%80%93%20Programme%20de%20fran%C3%A7ais%20du%20cycle%202-403818.pdf).
- [Programme de mathématiques du cycle 2](https://www.education.gouv.fr/sites/default/files/document/Annexe%204%20%E2%80%93%20Programme%20de%20math%C3%A9matiques%20du%20cycle%202-403821.pdf).
- [Programme d'histoire et géographie du cycle 2](https://www.education.gouv.fr/sites/default/files/document/annexe-3-programme-d-histoire-geographie-cycle-2-516776.pdf), rentrée 2026.
- [Programme de sciences et technologie du cycle 2](https://www.education.gouv.fr/sites/default/files/document/bulletin-officiel-ndeg-24-du-11-juin-2026-519026.pdf), rentrée 2026.
- [Programme d'enseignement moral et civique](https://www.education.gouv.fr/sites/default/files/document/Bulletin%20officiel%20n%C2%B0%2024%20du%2013%20juin%202024-402177.pdf).
- [Guide « Pour enseigner la lecture et l'écriture au CP »](https://eduscol.education.gouv.fr/sites/default/files/document/guide-pour-enseigner-la-lecture-et-l-ecriture-au-cp-67854.pdf).

Ces règles sont vérifiées par `PedagogieTest`, `ProgrammeTest`, `SavoirFaireTest`, `PetiteSectionTest`, `LeconsDuProgrammeTest` et `ProgrammeOfficielTest`.

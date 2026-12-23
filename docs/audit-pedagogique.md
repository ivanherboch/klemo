# Audit pédagogique — Klémo et l'école française

Décembre 2026, version 0.16.0. L'application est comparée aux textes de l'Éducation nationale, pris sur ses sites officiels : programmes, guides pour les enseignants, ressources d'accompagnement et conseils aux familles sur les écrans.

## Verdict

**Depuis la 0.16.0, Klémo aborde tous les domaines de la maternelle qui se prêtent à un écran.** La 0.15.0 avait aligné la lecture sur la classe, mais il manquait les nombres, les formes, l'espace, le temps et le monde vivant. Les activités physiques, les activités artistiques et la matière restent hors de l'écran : elles demandent un corps, des mains et de vrais objets.

**Ce que la 0.15.0 avait corrigé.** Le premier audit (0.14.0) corrigeait la façon de dire les lettres, mais il laissait passer trois écarts plus importants :

1. **Klémo faisait surtout lire, alors que la maternelle fait surtout écouter.** Frapper, compter et réunir des syllabes à l'oral manquait complètement.
2. **Tout était proposé à tout le monde.** Un enfant de 4 ans voyait des syllabes et des mots à lire, qui sont un travail de CP.
3. **L'application se présentait comme un jeu à faire seul.** Le ministère déconseille les écrans entre 3 et 6 ans, sauf usage exceptionnel, avec un adulte.

Les deux premiers sont corrigés. Le troisième dépend de la famille : l'Espace parents donne maintenant le conseil du ministère, et les séances de maternelle sont plus courtes.

## Le programme de maternelle, domaine par domaine

| Domaine du programme | Dans Klémo | Hors de l'écran |
|---|---|---|
| **Le langage** (oral et écrit) | Lettres du prénom, abécédaire, jeux d'oreille, vocabulaire de l'imagier (« Où vois-tu un lama ? ») | Parler, raconter, écouter des histoires, écrire à la main |
| **Les premiers outils mathématiques** | Donner, compter, comparer, ajouter, enlever ; formes, longueurs, colliers à continuer | Manipuler de vrais objets, les solides, le poids |
| **Le temps et l'espace** | Le jour et la nuit, les saisons ; sur, sous, à côté, dans, devant, derrière | La journée, la semaine, les trajets, les plans |
| **Le vivant, la matière et les objets** | Les animaux, le corps et les cinq sens, à quoi servent les objets | Élever, planter, transvaser, mélanger, construire |
| **Les activités physiques** | Rien | Tout |
| **Les activités artistiques** | Rien | Tout |

L'Espace parents propose des idées pour la colonne de droite.

## Les nombres et le monde : ce que disent les textes, ce que fait Klémo

| Ce que disent les textes | Dans Klémo |
|---|---|
| « Constituer une collection d'un cardinal donné (jusqu'à six objets) » à 4 ans, « jusqu'à dix, voire au-delà » à 5 ans. [Programme, p. 40-41] | Jusqu'à 6 en moyenne section, jusqu'à 10 en grande section. |
| « Un jeton et encore un jeton, cela fait deux jetons », pour « éviter le numérotage ». [Programme, p. 37] | Quand l'enfant donne des pommes, Léo dit « une pomme… deux pommes… », jamais « un, deux, trois » en montrant chacune. |
| « Les représentations des nombres sont d'abord analogiques (constellations de points […]) et orales […] avant de prendre la forme de l'écriture chiffrée. » [Programme, p. 37] | Réponses en points de dé en moyenne section, en chiffres à partir de la grande section. |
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
| **Moyenne section** | « Nommer les lettres de son prénom et quelques lettres de mots connus » ; « à l'oral et sans support écrit, dénombrer les syllabes de mots familiers ». [Programme, p. 13] | Lettres du prénom et voyelles, jeux d'oreille, nombres jusqu'à 6 et formes, le monde. **Rien à lire.** |
| **Grande section** | Valeur sonore des lettres « hormis les occlusives » (`p`, `t`, `k`, `b`, `d`, `g`), intrus au début des mots, trois écritures. [Programme, p. 14] | La même chose, avec les sons qui durent, l'intrus, les premières syllabes écrites et les nombres jusqu'à 10. Pas de mots à lire. |
| **CP** | « Il ne donne à lire que des mots […] déchiffrables. » [Programme du cycle 2, p. 4] | Syllabes, puis mots, étape par étape. Les nombres et le monde y restent ceux de la grande section : une révision, pas le programme du CP. |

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
- Chaque lettre est montrée dans les trois écritures ; l'ardoise fait tracer des capitales. [Programme, p. 13 et 17]

## Ce qui était conforme et n'a pas changé

- Voyelles et consonnes longues d'abord ; `b`/`d`, `p`/`q`, `m`/`n`, `f`/`v` jamais opposées au début.
- Le vocabulaire, « prioritaire » en maternelle [Programme, p. 6] : l'imagier garde sa carte sur l'accueil, et son bouton vert lance des jeux de vocabulaire.
- Aucune note, aucun chrono, aucune comparaison ; la réponse est montrée après quelques essais.

## Ce que la 0.17.0 ajoute

- **La difficulté suit l'enfant, à l'intérieur de sa classe.** Un jeu simplifié ou plus difficile garde les limites des tableaux ci-dessus : jamais plus de 6 objets en moyenne section, jamais plus de 10 ensuite, jamais un mot à lire en maternelle.
- **L'enfant écoute la consigne en entier avant de répondre.**
- Les parents voient ce qui est acquis et ce qui est en cours. Ces mots décrivent seulement les jeux de Klémo : ils ne remplacent pas l'évaluation de l'enseignant.

## Limites

- **Le temps d'écran reste votre décision.** Même améliorée, l'application ne remplace ni les jeux, ni les livres, ni l'enseignant. À éviter : le matin avant l'école, pendant les repas, dans la chambre, avant de dormir.
- **Compter sur un écran ne remplace pas la manipulation**, que le programme place en premier : mettre la table ou distribuer des parts reste la meilleure leçon.
- **Les mathématiques et le « Questionner le monde » du CP** n'ont pas été étudiés : seul le programme de français du cycle 2 l'a été.
- **Le son seul d'une consonne** (« mmm », « sss ») n'est pas dit : la voix du téléphone ne le produit pas de façon sûre. Un adulte peut le dire avec l'enfant.
- **La cursive ne se trace pas** dans l'application : elle s'apprend sur papier, avec l'enseignant.
- **Q** ne figure pas parmi les lettres du prénom travaillées dans les jeux ; il est dans l'abécédaire.
- La voix de cette version n'a pas été écoutée sur un téléphone.
- Cet audit ne remplace pas l'avis de l'enseignant, qui connaît la méthode de la classe et l'enfant.

## Sources

- [Programme de l'école maternelle](https://eduscol.education.gouv.fr/sites/default/files/document/programme-cycle-1-consolide-127565.pdf), BO n° 41 du 31 octobre 2024 et n° 19 du 7 mai 2026.
- [Guide « Pour préparer l'apprentissage de la lecture et de l'écriture à l'école maternelle »](https://eduscol.education.gouv.fr/sites/default/files/document/guide-pour-preparer-l-apprentissage-de-la-lecture-et-de-l-ecriture-l-ecole-maternelle-67698.pdf).
- [Ressource « Les activités phonologiques »](https://eduscol.education.gouv.fr/sites/default/files/document/ressc1section2partie2activitesphonologiques569598pdf-74055.pdf), maternelle.
- [« Bien grandir avec les écrans »](https://eduscol.education.gouv.fr/sites/default/files/document/flyerreperesnumerique-113379.pdf) et [la page du ministère](https://www.education.gouv.fr/bien-grandir-avec-les-ecrans-des-reperes-pour-chaque-age-451121).
- [Programme de français du cycle 2](https://www.education.gouv.fr/sites/default/files/document/Annexe%203%20%E2%80%93%20Programme%20de%20fran%C3%A7ais%20du%20cycle%202-403818.pdf).
- [Guide « Pour enseigner la lecture et l'écriture au CP »](https://eduscol.education.gouv.fr/sites/default/files/document/guide-pour-enseigner-la-lecture-et-l-ecriture-au-cp-67854.pdf).

Ces règles sont vérifiées par `PedagogieTest` et `ProgrammeTest`.

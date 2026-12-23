# Audit pédagogique — Klémo et l'école française

Décembre 2026, version 0.15.0. L'application est comparée aux textes de l'Éducation nationale, pris sur ses sites officiels : programmes, guides pour les enseignants, ressources d'accompagnement et conseils aux familles sur les écrans.

## Verdict

**Le premier audit (0.14.0) corrigeait la façon de dire les lettres, mais il laissait passer trois écarts plus importants :**

1. **Klémo faisait surtout lire, alors que la maternelle fait surtout écouter.** Frapper, compter et réunir des syllabes à l'oral manquait complètement.
2. **Tout était proposé à tout le monde.** Un enfant de 4 ans voyait des syllabes et des mots à lire, qui sont un travail de CP.
3. **L'application se présentait comme un jeu à faire seul.** Le ministère déconseille les écrans entre 3 et 6 ans, sauf usage exceptionnel, avec un adulte.

Les deux premiers sont corrigés. Le troisième dépend de la famille : l'Espace parents donne maintenant le conseil du ministère, et les séances de maternelle sont plus courtes.

## Ce que Klémo propose selon la classe

La classe se choisit dans l'Espace parents. Changer de classe n'efface rien.

| Classe | Ce que disent les textes | Dans Klémo |
|---|---|---|
| **Moyenne section** | « Nommer les lettres de son prénom et quelques lettres de mots connus » ; « à l'oral et sans support écrit, dénombrer les syllabes de mots familiers ». [Programme, p. 13] | Lettres du prénom et voyelles, jeux d'oreille, imagier. **Rien à lire.** |
| **Grande section** | Valeur sonore des lettres « hormis les occlusives » (`p`, `t`, `k`, `b`, `d`, `g`), intrus au début des mots, trois écritures. [Programme, p. 14] | La même chose, avec les sons qui durent, l'intrus et les premières syllabes écrites. Pas de mots à lire. |
| **CP** | « Il ne donne à lire que des mots […] déchiffrables. » [Programme du cycle 2, p. 4] | Syllabes, puis mots, étape par étape. |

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
- Le vocabulaire, « prioritaire » en maternelle [Programme, p. 6] : l'imagier prend la plus grande carte de l'accueil en moyenne section.
- Aucune note, aucun chrono, aucune comparaison ; la réponse est montrée après quelques essais.

## Limites

- **Le temps d'écran reste votre décision.** Même améliorée, l'application ne remplace ni les jeux, ni les livres, ni l'enseignant. À éviter : le matin avant l'école, pendant les repas, dans la chambre, avant de dormir.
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

Ces règles sont vérifiées par `PedagogieTest`.

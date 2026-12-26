# Klémo

**Klémo** (« la clé des mots », prononcé `[klemo]`) est une application Android pour les enfants de 3 à 7 ans. Elle suit le programme de l'école française : lettres, sons et lecture, nombres et formes, découverte du monde, avec accompagnement vocal hors-ligne.

Elle reprend les principes d'ingénierie, d'accessibilité et le style « mode enfant » de **ChessDuck** (`ivanherboch/ChessNote`).

## État actuel : v0.39.0 — Au plus près de la classe

Les jeux d'oreille, les nombres et les formes, la découverte du monde, les 6 étapes de lecture, l'abécédaire et l'imagier sont jouables hors-ligne. Tout se comprend sans savoir lire, et se joue de préférence avec un adulte :
- **La même méthode qu'à l'école** : le contenu suit la classe de l'enfant et les programmes de la rentrée 2026, de la petite section au CP ([audit](docs/audit-pedagogique.md)).
- **113 savoir-faire en 7 domaines**, du langage aux nombres et à la découverte du monde, chacun avec sa petite leçon et ses jeux. [Le programme officiel, point par point](docs/programme-officiel.md), dit lequel travaille quoi, et ce qui reste hors de l'écran.
- **Un programme au choix des parents** : toute la classe, ou seulement certaines leçons.
- **Une difficulté qui suit l'enfant** : un jeu se simplifie quand il bloque, se corse quand il est facile, et ce qui a posé problème revient plus tard, avec sa base s'il le faut, sans dépasser la classe. Ce qui est acquis revient de moins en moins souvent.
- **Un tableau de bord pour les parents** : ce qui est acquis, en bonne voie, à renforcer ou à découvrir, le rythme de la semaine, et pour chaque compétence ce qui fait hésiter l'enfant ou ce qu'il confond. Un conseil à la fois, jamais appliqué sans leur accord.
- **Du nouveau à chaque séance** : une leçon jamais travaillée, avec sa petite explication, sans dépasser la classe.
- **Un temps de jeu limité, sans coupure** : Léo prévient, laisse finir le jeu commencé, puis dort jusqu'à ce que la lune rejoigne le soleil, et l'icône de l'application dort avec lui. Les durées se règlent.
- **Une boîte à jouets dans chaque classe** : encastrer, ranger, construire, enfiler des perles, puis partager, ordonner une histoire ou compléter la suite des nombres.
- **Écrire et dessiner au doigt** : une lettre, un nombre ou une forme dans les séances, son prénom sur l'ardoise magique. La cursive se trace aussi, sur les lignes du cahier, à partir de la grande section. Léo reconnaît les capitales, les minuscules et la cursive ([comment ça marche](docs/ardoise-magique.md)). Rien ne quitte l'appareil.
- **Une seule chose à toucher sur l'accueil** : une grande flèche verte, qui choisit pour l'enfant. Les activités (cinq à sept cartes selon la classe, chacune avec son nom, que Léo sait aussi dire) sont à un glissement du doigt, dans un sens ou dans l'autre, sans menu intermédiaire ni défilement.
- **Des dessins modelés en 3D** : Léo en peluche dans un paysage qui suit la saison, le jour et la nuit, et plus de 200 objets des exercices, faits pour se reconnaître au premier regard ([comment ils sont faits](scripts/dessins/README.md)).
- **Un pays par activité** : la plage des lettres, la jungle des mots, les cerisiers des nombres… Léo y avance d'un pas à chaque jeu, puis plus rien ne bouge pendant que l'enfant réfléchit.
- **On écoute avant de répondre** : les réponses s'ouvrent quand Léo a fini de parler.
- **On apprend avant de jouer** : de courtes leçons de syllabes et de mots, puis un jeu sur ce qui vient d'être vu.
- **Une voix choisie pour Léo** : Clara, une voix de synthèse enregistrée d'avance, dit toutes les phrases sans Internet ni installation. Un banc d'écoute permet de juger chaque lettre, syllabe et mot.
- **Léo parle et montre** : bonjour à l'ouverture, consigne redite en cas d'hésitation, main animée pour les gestes nouveaux.
- **Gaucher ou droitier** : chaque enfant a son réglage. Ce qu'il touche passe du côté de sa main, ce qu'il regarde reste visible ; on lit et on écrit toujours de gauche à droite.
- **Les gestes maladroits sont acceptés** : paume posée, doigt qui glisse, appuis répétés (Léo ne redit pas dix fois la même lettre).
- **Les réglages sont pour les parents** : un appui sur le cadenas, un nombre écrit en lettres à taper en chiffres, puis trois pages courtes (« Suivi », « Leçons », « Réglages »). Elles se referment dès que l'écran s'éteint.

Le détail de chaque version est dans [`docs/release-notes.md`](docs/release-notes.md).

## Historique : v0.3.0 — Tranche complète jouable de l'étape 1

La **porte 1 (« Premières clés » : `a, i, l, o, r, u, m, é, s` et `e` muet final)** est entièrement jouable hors-ligne, prête pour un essai avec un enfant :
- **Hub porte 1 & 9 exercices** : zéro texte d'interface, trousseau interactif des 9 sons, tracé de lettre guidé (glisser ou simple appui), **glisser-fusionner** les syllabes (`m → a`), écoute/choix et construction de syllabes et de mots, lecture anti-divulgation (`un mor se`) et intrus sonore.
- **Pédagogie bienveillante** : étayage en 3 essais (réessayer → moins de choix → réponse montrée + rappel plus tard), sans chrono ni vies ni classement, révision espacée (`SpacedReview` : clé gagnée après 3 jours, jamais reprise) et déblocage automatique de la porte 2.
- **Identité & visuels** : mascotte **Léo le renardeau**, icône **clé dorée 3D**, deux espaces (*6 portes* / *10 pièces*), et **121/167 photographies studio type Montessori** (10/10 pièces, 6/6 avatars, 12 tablettes couleur en bois, 7 thèmes complets) ; 46 mots restent temporairement en OpenMoji.
- **Données & espace parents** : profils Room v1, sauvegarde/restauration JSON atomique, cadenas **3 s** + question écrite jamais lue à voix haute, `VoiceLab` (206 éléments), et vérification **manuelle** des mises à jour.

## Téléchargement

- Dernière version : `https://github.com/ivanherboch/klemo/releases/latest/download/Klemo.apk`

## Compilation et tests

```bash
./gradlew :app:testDebugUnitTest      # 776 tests, 1 190 écrans dessinés et contrôlés
./gradlew :app:assembleRelease        # APK minifié (R8) et signé
```

Les clés de signature ne sont jamais versionnées (variables d'environnement `KLEMO_*` ou fichier local `keystore.properties`).

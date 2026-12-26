# Klémo — contexte pour une nouvelle session

Ce document résume tout ce qu'il faut savoir pour continuer à construire **Klémo** dans une nouvelle session.
Lis-le en entier avant toute modification et applique les conventions décrites ici.

---

## 1. Le projet en bref

- **Application Android francophone pour les 3 à 7 ans**, hors-ligne et avec voix : lettres et sons → syllabes → mots, jeux d'oreille,
  nombres et formes, découverte du monde, selon la classe de l'enfant.
- **Nom** : écrit **« Klémo »** avec son accent partout où une personne le lit ; `klemo` sans accent
  dans les noms techniques (paquet `com.ivanherboch.klemo`, dépôt `ivanherboch/klemo`,
  fichiers `Klemo-X.Y.Z.apk` et `Klemo.apk`).
- **Dépôt** : `https://github.com/ivanherboch/klemo` (public, branche par défaut `main`).
- **Version actuelle du code** : `0.39.0` (`versionCode = 49`), publiée en release GitHub `v0.39.0`.
- **Langue** : toute l'interface (« tu » pour l'enfant, « vous » pour les parents/développeur), la KDoc,
  les messages de commit et les notes de version sont **en français**.
- **Réutilisation depuis `ChessNote`** : uniquement le thème, les atomes UI, le bouton 3D `KlemoPillButton`,
  les feuilles, le retour haptique, `ContrastTest`, `IconGeneratorTool` et le workflow de release.
  Zéro référence aux échecs ni aux composants « Duck… ».

---

## 2. Feuille de route (§12 du cahier des charges)

1. **[LIVRÉ v0.1.0 — rapport 50/50 reçu]** Prototype voix testé sur Samsung SM-S926B (Android 17, API 37,
   `com.google.android.tts`, `fr-fr-x-frc-local`, vitesse `0,85×`). Corrections `spoken` intégrées.
   Reste à préciser quels clips Piper exacts devront être réenregistrés à la voix humaine.
2. **[VALIDÉ]** Progression Éduscol CP (6 étapes, `ou` en étape 2, `e` muet final en fin d'étape 1)
   et lexique de **150 mots thématiques + Klémo = 151 mots** (0 homophone vérifié via Piper).
3. **[CHOISI]** Léo le renardeau, icône clé dorée 3D inclinée sans texte, deux espaces simples
   (*Parcours des 6 portes* + *Maison des 10 pièces*).
4. **[LIVRÉ v0.2.0 / v0.2.1]** Squelette complet + refonte visuelle photo type Montessori (**121/167**
   approuvés par l'auteur : 10/10 pièces, 6/6 avatars, 12 tablettes couleur en bois, 7 thèmes complets).
5. **[LIVRÉ v0.3.0]** Tranche complète jouable de l'**étape 1**.
6. **[LIVRÉ v0.3.1]** Revue UI/UX complète 4–5 ans (12 points appliqués).
7. **[LIVRÉ v0.4.0]** **Abécédaire parlant et tactile complet (A–Z)** + **les 6 portes jouables (étapes 1 à 6)**.
8. **[LIVRÉ v0.4.1]** **Corrections systématiques de synthèse vocale** (35 sons TTS, syllabes 1–6, 71 tuiles de mots, `pull → pule`, `h → hache`, `Clémo`).
9. **[LIVRÉ v0.5.0]** **Grand menu graphique** + **menu `☰` avec mise à jour directe depuis GitHub Releases** (téléchargement avec barre de progression, vérification ZIP/APK, installeur Android).
10. **[LIVRÉ v0.6.0]** **Refonte ludique et ultra-simple de l'accueil enfant** : décor ensoleillé illustré (`SunnyMeadowBackdrop`), Léo libre en héros + bouton vert 3D Jouer, **4 grandes cartes-jouets 3D illustrées** (`menu_*.webp` : Lettres, Syllabes, Mots, Maison), bouton doré des 6 portes dans la barre haute, raccourci `▶` dans l'abécédaire et alerte volume muet douce.
11. **[LIVRÉ v0.7.0]** **Apprentissage par défaut en majuscules d'imprimerie (`A, B, C…`)** : ordre pédagogique `Majuscules → Script → Cursive`, 30 tracés scolaires capitales (`A..Z`, `É, È, Ê, Ç` + digrammes), ligne médiane douce, désactivation des repères anti-miroir en majuscules et ajustements typographiques adaptatifs.
12. **[LIVRÉ v0.8.0]** **Méthodes Éducation nationale (BO oct. 2024 Cycle 1 GS / Cycle 2 CP 2025–2026 & Guide Éduscol CP), monde 3D unifié et imagier 100 % photo Montessori (`167/167`)** : ordre étape 1 `a, l, i, m, o, r, u, é, s`, syllabes inverses `VC` + `our/oul/ouf`, micro-progression intra-étape (`StepGenerator`), consigne explicite sur `WordOddOneOut`, « doigt de lecture » et étayage 1re syllabe sur `WordMatchPicture`, toucher syllabique dans l'abécédaire/imagier, double graphie (`B b`) et voyelles/consonnes, mini-photos mot-repère sur les clés contextuelles, menu `☰` protégé par `ParentGateDialog`, `ui/ChildWorld.kt` unifié, `HouseSpace` zéro défilement, paysage 2 colonnes sans rognage, **78/78 tests** (31 captures Roborazzi).
13. **[LIVRÉ v0.8.1]** **Prononciation claire des consonnes, voix TTS unifiée `PlaybackMode.TTS_PLAIN` et 35 clips WAV régénérés** : `spokenName` sur les 26 lettres, `spoken` / `isSingleLetter` sur les 65 graphèmes, `scripts/gen_sound_clips.py` réécrit avec `voice.phonemize`.
14. **[LIVRÉ v0.9.0]** **Logo renardeau Pixar 3D, touches-syllabes 3D tactiles, Samsung Galaxy Tab S11+, Q/S et suppression des « 6 portes des clés »** : `ic_launcher_foreground.webp` (`512×512`) issu de `art/klemo_logo_pixar.jpg`, suppression complète de `StepHubScreen`/`ChildSpace.DOORS`/`SessionMode.REVIEW`/`DOOR_COLORS`, `Q → cul` & `S → ès` (+ `clip_son_s.wav` régénéré), `SyllableKeyButton` 3D avec onde visuelle de découverte et bouton « Lire syllabe par syllabe », `LocalIsTablet` + `PhotoChoicesGrid` anti-rognage sur Tab S11+ portrait/paysage, **87/87 tests** (52 captures Roborazzi).
15. **[LIVRÉ v0.10.0]** **Autonomie à 4–5 ans** : gestes pardonnés, mains guides, relances vocales limitées, cadenas parental à appui long, confirmation de sortie en images, `ChildZone`, confettis et effets sonores.
16. **[LIVRÉ v0.10.1]** **Refactoring complet, sans changement visible** : code rangé par domaine (`feature/exercise`, `home`, `parent`, `voicelab`), écrans découpés, composants communs dans `ui/`.
17. **[LIVRÉ v0.11.0]** **Abécédaire simplifié et voix corrigée** : une lettre et sa photo par page, flèches de l'imagier, 26 lettres derrière la touche « abc » ;
    5 mots dont la consonne finale était avalée, `r`, `s`, `os` et `y` selon le bilan d'écoute complet (206/206) sur SM-S926B.
18. **[LIVRÉ v0.12.0]** **Refonte graphique « papiers de couleur »** : une couleur par univers, aplats sans décor ni relief, Léo vectoriel animé, icône assortie,
    police Outfit, mosaïque de photos à la place de la maison ; variantes de prononciation à comparer dans le banc d'écoute.
19. **[LIVRÉ v0.13.0]** **Leçons de syllabes et de mots** (retour de l'enfant de l'auteur : ces deux modes interrogeaient avant d'apprendre) : 2 ou 3 éléments par leçon,
    un par page, puis un jeu à 2 choix sur ces seuls éléments ; leçons faites retenues par enfant ; noms des catégories de l'imagier pour les adultes.
20. **[LIVRÉ v0.14.0]** **Audit pédagogique** (`docs/audit-pedagogique.md`) : plus de nom de consonne avant une syllabe, « commence comme lapin », premiers mots transparents,
    trois écritures dans l'abécédaire, tracé toujours en capitales, cursive à boucles.
21. **[LIVRÉ v0.15.0]** **Second audit, à partir des textes officiels** : classe de l'enfant (`SchoolLevel`), jeux d'oreille (tambour, ronds, robot), lettres du prénom,
    mots déchiffrables à chaque étape, séances de maternelle plus courtes, conseils du ministère sur les écrans ; `sty`, `gne`, `gni`, `xi`, `xa` ne sont plus épelés.
22. **[LIVRÉ v0.16.0]** **Tous les domaines du programme de maternelle** : jeux de nombres et de formes (`NumberGames`), jeux du monde depuis l'imagier (`WorldGames`),
    séance guidée qui mélange les domaines ; prénom de l'enfant à la place de « Klémo » dans le menu ; idées hors écran dans l'Espace parents.
23. **[LIVRÉ v0.16.1]** **Corrections et fluidité, sans changement visible** : voix au démarrage et à la réouverture, changement d'enfant, banc d'écoute ;
    photos gardées en mémoire, animations lues au dessin, profil de démarrage ; code mort retiré.
24. **[LIVRÉ v0.17.0]** **Difficulté qui suit l'enfant** (choix de l'auteur parmi cinq propositions) : 19 savoir-faire suivis par enfant et par classe (`Skill.kt`),
    base Room v2, listes « acquis / en cours / à reprendre » dans l'Espace parents ; **les réponses attendent que Léo ait fini de parler**.
25. **[LIVRÉ v0.18.0]** **Tout le programme de maternelle qui se prête à un écran** : 57 savoir-faire en 7 domaines, chacun avec sa petite leçon (`Looks.kt`) et ses jeux ;
    **programme personnalisé** par enfant dans l'Espace parents (`ProgrammeCard.kt`) ; tableau savoir-faire ↔ page du programme dans l'audit.
26. **[LIVRÉ v0.19.0]** **La petite section** (objectifs « à aborder avant 4 ans ») : `SchoolLevel.PETITE`, 31 savoir-faire, deux gestes qui lui sont réservés (frapper les syllabes,
    tracer des traits et des cercles) ; `PetiteSectionTest` vérifie ses limites.
27. **[LIVRÉ v0.19.1]** **Des tracés fluides** (demande de l'auteur) : l'encre suit le doigt en continu (`StrokeTrack`, `Tracing`), courbes rondes, un calque par élément qui bouge.
28. **[LIVRÉ v0.20.0]** **L'ardoise magique** (choix de l'auteur parmi cinq propositions) : l'enfant écrit sans modèle, Léo lit la lettre ; un petit réseau de neurones entraîné pour Klémo
    (`docs/ardoise-magique.md`), 37 ko, sans bibliothèque ni réseau ; les lettres du prénom se rangent dans leurs cases.
29. **[LIVRÉ v0.20.1]** **Tests rapides** (demande de l'auteur), sans changement visible : les mêmes 430 tests en 35 s environ au lieu de 2 min 40, sur la même machine.
30. **[LIVRÉ v0.21.0]** **Écrire et dessiner dans les séances** (demande de l'auteur) : le lecteur reconnaît aussi le script, la cursive et les formes ; écrire une lettre, un nombre compté ou une forme
    devient un exercice des séances ; 62 savoir-faire, aucun écran ni bouton de plus à l'accueil.
31. **[LIVRÉ v0.22.0]** **Le grand rangement** (demandes de l'auteur : rendre l'ardoise visible, refaire les dessins, épurer l'application, qu'elle plaise à son fils) : quatre cartes à l'accueil dont l'ardoise,
    étagère des lettres, espace parents en trois onglets sans menu intermédiaire, relief commun à tous les dessins, Léo qui joue, paysage selon la saison et l'heure, bulles de fin de séance.
32. **[LIVRÉ v0.23.0]** **Une petite section qu'on fait avec ses mains** (demande de l'auteur : « un peu basique ») : boîte à jouets, bruits, albums, tracés avec un décor ; 64 savoir-faire, 33 en petite section.
    Les autres classes ne changent pas.
33. **[LIVRÉ v0.24.0]** **Une boîte à jouets pour chaque classe** (demande de l'auteur) : dix savoir-faire à faire avec les mains de la moyenne section au CP ; « Donne-moi » donne l'objet touché, et non le premier de la rangée.
34. **[LIVRÉ v0.25.0]** **Léo sait s'arrêter** (demandes de l'auteur : suivre ce qui est réussi ou non et le proposer aux parents, faire découvrir du nouveau, ne plus entendre « G, G, G, G », limiter le temps de jeu sans drame) :
    suivi et conseils, découverte à chaque séance, flèche verte seule, garde anti-répétition, pause de Léo.
35. **[LIVRÉ v0.26.0]** **L'icône dort aussi** (demande de l'auteur : pendant la pause, l'icône dort et ne se confond pas avec l'icône normale) : deux icônes, échangées en l'absence de l'enfant.
36. **[LIVRÉ v0.27.0]** **Le tableau de bord des parents** (demande de l'auteur : une analyse très complète des compétences, une interface simple comme un cockpit, un meilleur réglage des leçons) :
    journal des jeux, bilan et fiche par compétence, « acquis » sur trois jours, révisions espacées, marches d'en dessous, répit après deux jeux difficiles.
37. **[LIVRÉ v0.27.1]** **Une grande relecture** (demande de l'auteur : corriger les 21 défauts trouvés par une revue du code) : voix relancée, leçons jamais coupées, jours comptés à l'heure locale,
    sauvegardes sûres, Espace parents refermé derrière l'adulte. Chaque défaut a son test, sauf le cadre vide de la fête, vérifié sur ses captures (`JoursDeReussiteTest`, `RetourDansKlemoTest`, et les fichiers du domaine concerné).
38. **[LIVRÉ v0.27.2]** **Klémo plus léger** (demande de l'auteur : optimiser les performances), sans changement visible : mouvements lents à une trentaine d'images par seconde, dessins animés dans leur calque,
    lettre collée au doigt dans « glisser pour fusionner », démarrage préparé en arrière-plan sous l'écran de lancement, séances et tableau de bord calculés hors du fil de l'écran (`FluiditeTest`).
39. **[LIVRÉ v0.28.0]** **Le programme, point par point** (demande de l'auteur : couvrir de manière exhaustive les points du programme pour la PS, la MS, la GS et le CP) : 49 savoir-faire de plus (113), `docs/programme-officiel.md`
    relit chaque objectif et `ProgrammeOfficielTest` le vérifie ; le CP suit les programmes d'histoire-géographie et de sciences de la rentrée 2026.
40. **[LIVRÉ v0.29.0]** **Trois voix à comparer** (demande de l'auteur : une voix plus adaptée que la synthèse actuelle, trois propositions à tester dans le banc d'écoute) : page « Nouvelles voix », Estelle, Clara et Alice
    disent 25 échantillons enregistrés d'avance (`VoiceSamples.kt`, `assets/voix`, `VoiceSamplesTest`). L'auteur a choisi Alice.
41. **[LIVRÉ v0.30.0]** **Alice est la voix de Léo** (demandes de l'auteur : Alice partout ; pouvoir juger lettres, syllabes et mots dans le banc d'écoute et envoyer son avis ; corriger ce qu'elle prononce mal, comme « e ») :
    toutes les phrases sont enregistrées d'avance (`Recordings.kt`, `assets/voix`, `ToutEstEnregistreTest`), chaque son contrôlé par deux auditeurs automatiques, avec une orthographe qui se lit juste (`scripts/voix/`). Un prénom rare reste dit par l'appareil.
42. **[LIVRÉ v0.31.0]** **À la main de l'enfant** (demandes de l'auteur : choisir gaucher ou droitier pour chaque enfant et adapter l'ergonomie ; rendre moins pénible l'entrée de l'Espace parents) :
    `ChildProfile.leftHanded` (base v5), `ui/Handed.kt`, `MainGaucheTest` ; un appui sur le cadenas, puis un nombre écrit en lettres à taper (`ParentGate`), à la place des deux secondes d'appui et du questionnaire.
43. **[LIVRÉ v0.32.0]** **Clara est la voix de Léo** (demande de l'auteur, qui a changé d'avis après Alice) : tout est réenregistré et contrôlé avec Clara (Supertonic 3, voix `F2`), `assets/voix/leo.*` ;
    le nom de la voix n'est écrit qu'à un endroit (`Recordings.VOICE_NAME`), et le banc d'écoute repart de zéro avec lui.
44. **[LIVRÉ v0.33.0]** **Tout à une touche de l'accueil** (demande de l'auteur : une interface plus simple, sans fonctionnalité à plusieurs niveaux de clic) : une carte par activité, plus d'étagères des lettres ni des nombres ;
    la lettre se trace sur sa propre page et son jeu est en haut ; plus d'ardoise au bout de l'abécédaire. Repère : des touches de 2 cm au moins pour de jeunes enfants ([NN/g](https://www.nngroup.com/articles/children-ux-physical-development/)).
45. **[LIVRÉ v0.34.0]** **La flèche verte seule sur l'accueil** (demande de l'auteur : l'accueil de la 0.33.0 était « trop complexe », son fils ne touche presque que la flèche) : les cartes passent sur une deuxième page, à un glissement dans un sens ou dans l'autre ;
    fausses liaisons réenregistrées (« comme dans avion ») ; un mot-repère qui commence toujours par la lettre, avec cinq photos nouvelles.
46. **[LIVRÉ v0.35.0]** **L'accueil en 3D** (demande de l'auteur : les dessins vectoriels de l'accueil sont « un peu grossiers ») : Léo en peluche, un paysage par saison, de jour et de nuit, les objets des cartes et l'icône, modelés en 3D ;
    `scripts/dessins/`, `Renders.kt`, `CardArt.kt`, `PaysageTest`.
47. **[LIVRÉ v0.36.0]** **Les dessins des exercices en 3D** (demande de l'auteur : les rendre « plus clairs », le pinceau et son trait bleu étant « très difficile à comprendre ») : plus de 200 images `dessin_*.webp` (objets, scènes, humeurs, positions de la balle, rangements, fêtes, instruments) ;
    `ui/Drawings.kt` dit quelle image va à quel `Face`, `scripts/dessins/objets*.py` les fabriquent. Restent vectoriels : ce qui se compte, se mesure ou se lit (tableaux, dizaines, monnaie, règles, horloge, thermomètre, cartes, drapeaux), les panneaux de danger, les oui / non, le train et les boîtes peintes, les pages des albums.
48. **[LIVRÉ v0.37.0]** **Les écrans de jeu refaits** (demande de l'auteur : des « écrans de jeu moches » gâchaient les dessins 3D, mais « tout doit rester simple et non surchargé ») : un pays en 3D par activité (`ui/Land.kt`, `scripts/dessins/pays.py`), Léo les pieds sur la colline et toujours au même endroit,
    une marche de 700 ms d'un jeu au suivant (`Walk`), des cartes épaisses à l'ombre douce, des boutons bombés (`Modifier.glossy`), une barre de progression continue, la bonne carte qui bondit, et seulement la carte fausse qui dit non (`lastWrongId`).
49. **[LIVRÉ v0.38.0]** **Plus de clés à gagner** (demande de l'auteur : « Je ne comprends pas ce que c'est. Simplifie cela ») : fin de séance, abécédaire, imagier, Espace parents et phrases de Léo n'en parlent plus. Un son « acquis » (`SpacedReview.isMastered`, 3 jours de réussite)
    ne se montre qu'aux parents ; il règle toujours les révisions et l'ouverture de l'étape suivante. Ne pas réintroduire de récompense à gagner.
50. **[LIVRÉ v0.38.0]** **Des cartes d'activités qui disent leur nom** (demande de l'auteur : « écrire ce à quoi correspondent les catégories de jeu, et/ou modifier les cartes pour les rendre plus claires ») : le nom est écrit pour l'adulte et dit ce qu'on y fait (`HomeDoors.kt`) ; une oreille et « 1 2 3 »
    remplacent le tambour et le dé ; le haut-parleur nomme les cartes une à une (`ChildHomeViewModel.nameGames`, avec `SessionMode.spokenTitle`), l'anneau orange montrant celle dont Léo parle.
51. **[LIVRÉ v0.39.0]** **Audit complet face aux programmes de la rentrée 2026** (demande de l'auteur : « éviter que des instituteurs me disent que les leçons ne sont pas adaptées ») : 28 écarts corrigés, un tableau « avant / maintenant » dans `docs/audit-pedagogique.md`, une règle par test dans `AuditDesProgrammesTest`.
    La cursive se trace (`CursiveStrokes`, contrôlée par `scripts/lecteur/cursive.py`) : une fois sur deux en grande section, toujours au CP (`GameSetup.cursive`). Le son de F, L, M, N, R, S, Z se dit seul (`AlphabetContent.heldSounds`) ; V et J, mal prononcés par Clara, seulement dans un mot.

---

## 3. Architecture actuelle (`v0.39.0`)

### Règles pédagogiques (l'enfant est à l'école en France : ne jamais contredire la classe)
- Les sources et les raisons sont dans `docs/audit-pedagogique.md` ; `PedagogieTest` vérifie ces règles.
- **Nommer n'est pas lire** : le nom d'une consonne (`SpeechSequence.sayName`) ne sert qu'à la présenter ou à la tracer. Jamais avant une syllabe, ni après « commence par ».
- Une voyelle se dit seule (`saySound`) ; une consonne s'entend dans une syllabe, ou dans un mot-repère (« commence comme lapin »). À partir de la grande section, celles qui durent se disent aussi seules (`heldSounds` : « Elle fait : sss »). Une occlusive jamais : « be » n'est pas le son du B.
- **Avant d'ajouter une leçon, vérifier sa classe** dans les textes (liens dans l'audit) : le programme du CP est distinct de celui du CE1. Ni devise, ni Marianne, ni « de cinq en cinq » au CP ; pas de durées comparées avant la grande section ; aucun signe +, − ou = en maternelle.
- **Cursive** : un seul geste par lettre, départ sur la ligne ; points, barres et accents à la fin. En moyenne section, elle se lit sans se tracer. Les mots entiers restent sur papier.
- Dans un jeu d'écoute, une image est nommée sans article, à cause de la liaison (« un avion »).
- **Un mot cité ne se lie jamais à celui d'avant** : « comme dans… avion », pas « dans z-avion ». Dans `scripts/voix/liste.tsv`, une pause le sépare et les sons attendus n'ont pas de liaison, sinon le contrôle choisit la prise fautive.
- **Un mot-repère commence par sa lettre** (`ContentIntegrityTest`). Quand aucun mot du lexique ne convient, il va dans `WordCatalog.alphabetWords` : ni leçons, ni imagier.
- **La classe décide du contenu** (`SchoolLevel.modes`, `maxStep`) : aucun mot à lire en maternelle, aucune syllabe écrite avant la grande section. La classe est rangée dans les
  réglages (`school_levels`) ; `KlemoSettings.openStepOf` limite l'étape ouverte sans toucher à la progression enregistrée.
- **Jeux d'oreille** (`OralWords`) : rien d'écrit, le mot sans article, jamais de mot qui finit par un « e » muet (son nombre de syllabes dépend de l'accent), images connues.
- **Petite section** (`GameSetup.youngest`, `PetiteSectionTest`) : deux cartes, trois seulement en `HARD` ; quantités jusqu'à 3, voire 4 ; deux collections à comparer vont au moins du
  simple au double ; jour et nuit sans saisons ; frapper les syllabes sans les compter ; trois premières lettres du prénom ; séances plus courtes. Elle n'est jamais attribuée d'office :
  une famille qui n'a rien choisi reste en moyenne section (`suggestedFor`).
- **Petite section : manipuler d'abord, reconnaître ensuite** (`HandGames`, `JeuxDeMainsTest`). Un savoir-faire de `HandGames.SKILLS` se joue avec les mains la première fois, trois fois sur quatre ensuite, toujours dans
  `SessionMode.TOYS` ; sinon, sur des cartes. Chaque séance guidée a au moins un jeu où l'on pose, donne ou touche. Une pièce mal posée revient et Léo dit pourquoi : jamais de réponse montrée d'office, autant d'essais qu'il faut ;
  la bonne place s'allume après deux erreurs. Le train n'est jamais noté. Un bruit n'est jamais opposé à un bruit qui lui ressemble (`Noise.soundsLike`).
- **Nombres** (`NumberGames`) : jusqu'à 6 et en points de dé en moyenne section, jusqu'à 10 et en chiffres ensuite. Léo compte « une pomme, deux pommes », jamais
  « un, deux, trois » en montrant chaque objet. La photo d'une chose à compter n'en montre qu'une (ni citron, ni kiwi, ni olive : ils sont plusieurs sur la photo).
- **Monde** (`WorldGames`) : aucune mauvaise image ne doit pouvoir être défendue comme bonne réponse ; `Fact.from` et `ShortStory.from` donnent la première classe d'une question.
- **La difficulté suit l'enfant** (`Skill.kt`, `AdaptationTest`) : trois niveaux par savoir-faire. `NORMAL` est ce que la classe propose ; `EASY` et `HARD` restent dans son
  programme (mêmes quantités maximales, mêmes contenus). Plus facile dès que Léo a montré la réponse ou après 2 aides de suite ; plus difficile après 3 réussites
  du premier coup de suite. Ce qui est `EASY` depuis un autre jour revient une fois par séance (`SkillBook.pick`, `revisit`). Un nouveau jeu déclare son `Exercise.skill`.
- Les `id` de `Skill` et l'ordre de `Difficulty` sont enregistrés chez les familles : ne jamais les changer. Rien de cela ne se montre à l'enfant.
- **Un savoir-faire = une entrée de `Skill`** (domaine, première classe `from`, dernière classe `until` pour un geste que la suite remplace, geste ou non), une leçon dans `Looks.kt`, un jeu dans un fichier `…Games.kt`, une ligne dans
  `docs/programme-officiel.md` avec la page du programme (`ProgrammeOfficielTest`). `SavoirFaireTest` échoue s'il manque la leçon ou le jeu, si une classe dépasse ses limites ou si deux réponses sont justes ;
  `SavoirFaireScreenshotsTest` dessine chacun sur petit téléphone, téléphone couché et tablette.
- **Séance guidée** (`StepGenerator`, `SuiviTest`, `SavoirFaireTest`) : une nouveauté par séance (`discovery`), sa leçon puis son jeu, deux si l'enfant réussit très bien (`SkillBook.isThriving`) ; et, dans une autre place (`around`, `pending`), un savoir-faire
  à reprendre au plus, avec sa leçon. Quatre savoir-faire ou plus qui résistent (`isOverloaded`) : la reprise passe avant la nouveauté. Au CP, chaque séance choisit entre les lettres, les nombres et le monde, là où il reste du nouveau.
- **Acquis** (`SkillState.isAcquired`, `AdaptationTest`) : trois réussites de suite à `HARD`, et du premier coup sur trois jours différents (`successDays`). Une aide isolée ne l'enlève pas mais ramène la vérification au lendemain ;
  un jeu simplifié remet le compte à zéro. Ce qui est acquis revient selon `SpacedReview.INTERVAL_DAYS` (3, 7, 14, 30, 60 jours). `comesEasily` est moins exigeant : il dit seulement que la classe devient trop facile
  (conseil « classe suivante », deuxième nouveauté). Ne pas les confondre : avec « acquis », un enfant qui réussit tout attendait 51 jours en moyenne section au lieu de 37.
- **Ce qui revient** (`SkillBook.urgency`, `Skill.buildsOn`) : le temps écoulé rapporté au délai de chaque savoir-faire remplace « le plus ancien d'abord ». La marche d'en dessous passe devant quand la suivante résiste, et une nouveauté attend que la sienne tienne.
  Sur des enfants simulés (45 jours), l'ordre des leçons ne fait pas apprendre plus que celui de la 0.26.0 : l'écart est dans le bruit. Ce qui change nettement, c'est la fiabilité de « acquis » : en moyenne section, 0 à 0,3 compétence déclarée acquise à tort par enfant, au lieu de 0,7 à 1.
  Ni les hésitations redemandées ni le répit n'étaient dans cette simulation.
- **Journal des jeux** (`Journal.kt`, table `played_games`, `BilanTest`) : une ligne par exercice qui quitte l'écran, écrite par `StepSessionViewModel.writeInJournal`. Il garde les 20 000 derniers jeux (`MOST_GAMES`), comptés et non datés : une date mal réglée effacerait tout. `Exercise.item` nomme ce qu'il fallait reconnaître ; il reste nul quand le nom tromperait
  (« Quel animal vole ? »). `hesitationsOf` en tire ce qui fait hésiter, et `GameSetup.draw` le redemande une fois sur deux. Un nouveau jeu à reconnaissance passe par `draw` et s'ajoute à `NAMED`.
- **Jours et dates** (`SpacedReview.dayOf`, `JoursDeReussiteTest`) : un jour se compte toujours à l'heure de l'appareil, jamais par `ms / DAY_MS`. Un dernier jeu ou un dernier jour « à venir » vient d'une date corrigée depuis : il vaut aujourd'hui, et ne bloque rien.
- **Étape suivante** : elle ne s'ouvre qu'au moment où le dernier son est acquis (`unlockNextStepIfReady`), ou en changeant de classe (`ParentViewModel.changeLevel`). Ailleurs, l'étape choisie par les parents tient.
- **Répit** (`SessionEngine.advance`) : après deux jeux où il a fallu aider, un geste ou un savoir-faire acquis passe devant avec sa leçon ; sinon le jeu suivant est allégé, et le réussir ne compte pas (`easedId`).
- **Tableau de bord** (`ChildReport.kt`, `Cockpit.kt`, `SkillSheet.kt`, `CockpitScreenshotsTest`) : `reportOf` est pur et ne compare l'enfant qu'à lui-même. `ParentViewModel.report` est à part de `state`, que l'accueil de l'enfant suit aussi. Un état se lit toujours
  à sa couleur, à son signe et à son mot (vert, bleu, orange : palette vérifiée pour les daltoniens). Des nombres, jamais de note ni de pourcentage ; les gestes ne sont pas jugés ; l'enfant n'en voit rien.
- **Conseils** (`Guidance.kt`, `GuidanceCards.kt`) : `adviceFor` donne un conseil au plus, que seuls les parents appliquent, avec les bases pas encore acquises (`Focus.bases`). Le cadenas le signale une fois par sorte de conseil (`adviceSeen`).
- **La main de l'enfant** (`ui/Handed.kt`, `MainGaucheTest`) : `ChildProfile.leftHanded`, droitier d'office, choisi par les parents seulement ; `KlemoRoot` le donne à tous les écrans de l'enfant par `LocalLeftHanded`.
  Une ligne « ce qu'on regarde, ce qu'on touche » s'écrit toujours dans cet ordre, avec `forHand(...)` autour de son arrangement : elle se retourne pour un gaucher. `Tabletop` a son propre côté. **Jamais** `forHand` sur ce qui se lit
  (lettres, mots, nombres, réponses entre elles, pages, flèches), ni sur le modèle d'écriture : à droite, il inciterait un gaucher à commencer par la droite
  ([Éduscol, « Les enfants gauchers », 2015](https://eduscol.education.fr/document/13567/download)). Les écrans des parents ne changent pas.
- **Porte des parents** (`ParentGate.kt`, `ParentGateDialog.kt`, `ParentGateTest`) : « Tapez quarante-deux », deux touches, jamais dit à voix haute. Un seul essai de plus après une erreur, puis Léo dit que c'est pour les grands ;
  elle se referme après 20 s sans rien toucher, pour qu'un enfant n'y reste pas bloqué.
- **Temps de jeu** (`PlayTime.kt`, `feature/rest/`, `TempsDeJeuTest`) : compté par profil et gardé dans les réglages, seulement quand l'enfant joue. Un jeu ou une leçon commencés ne s'interrompent jamais ; `PlayTimeViewModel` décide entre deux.
  Toute nouvelle destination de l'enfant doit déclarer sa `PlayPlace` dans `KlemoRoot`, à chaque ouverture (`sessionNonce`). La pause ne promet rien et ne sonne pas quand elle finit.
- **Espace parents refermé** (`ParentDoor.kt`, `RetourDansKlemoTest`) : la question revient dès que l'écran s'est éteint, ou après 30 s dans une autre application. Ce que Klémo ouvre lui-même laisse dix minutes : tout passe par `KlemoActivity.startActivityForResult`, donc lancer
  un écran d'Android depuis le contexte de l'activité, jamais depuis `applicationContext`.
- **Écran redessiné** (`opening` dans `StepSessionViewModel.startSession` et `LessonViewModel.open`) : si Android recrée l'activité, la séance et la leçon continuent.
- **L'icône qui dort** (`feature/rest/LauncherIcon.kt`, `IconeQuiDortTest`) : deux `activity-alias` vers `KlemoActivity`, un seul allumé. **Ne jamais renommer `.MainActivity` ni `.SleepingLeo`** : les raccourcis des familles y sont attachés (`.MainActivity` était l'activité elle-même
  jusqu'à la 0.25.0). Android ferme la tâche lancée par une entrée qu'on éteint : l'échange se fait seulement une fois Klémo quitté, et pas avec un jeu, une page ou l'Espace parents ouverts (`busy`). Sans `DONT_KILL_APP`, exprès : avec, l'écran d'accueil n'est prévenu que dix
  secondes plus tard. L'alarme de fin est à dix minutes près, faute de l'autorisation des réveille-matin. Les écrans d'accueil tirés d'Android (Pixel, LineageOS, Lawnchair) retirent un raccourci dont l'entrée est éteinte : réglage éteint d'office chez eux (`DROPPING_HOMES`).
- **Programme personnalisé** (`CustomProgramme` dans `Prefs.kt`) : il ne change que le bouton « Jouer », ne propose que les savoir-faire de la classe et des classes d'avant,
  et, vide, laisse le programme de la classe. Il est compris dans la sauvegarde.
- **Questions à images** (`Quiz.kt`, `LanguageQuizzes.kt`, `SpaceTimeQuizzes.kt`, `WorldQuizzes.kt`) : une question, une bonne réponse, une phrase qui l'explique, un ou deux pièges, et la première classe où elle se pose (`from`). Trois questions au moins par savoir-faire et par classe
  (`LeconsDuProgrammeTest`). Les calculs, la monnaie, l'heure et les mesures sont fabriqués par `SchoolNumbers.kt` et `TimeGames.kt`, les phrases du CP par `ReadingGames.kt`.
- **Dessins** (`Sketch.kt`, `ui/Drawings.kt`, `ui/SignArt.kt`, `ui/SchoolArt.kt`, `ui/WorldArt.kt`) : ce qui n'a pas de photo a une image modelée en 3D (`Face.image`) ou, s'il se compte, se mesure ou se lit, se dessine avec la feuille `Square`.
  Un dessin montre une seule chose, entière, de la couleur qu'elle a en vrai, et se reconnaît à la taille d'une carte sur un petit téléphone. `DessinsTest` les dessine tous sur six planches et vérifie qu'aucun n'est vide ni pareil à un autre.
- Les activités physiques et artistiques, les solides à prendre en main, la langue parlée par l'enfant et la cursive à écrire restent hors de l'écran, avec des idées pour les parents (`OFF_SCREEN`).
- **L'accueil n'a qu'une chose à toucher : la flèche verte** (`HeroStage`, `HeroPlayButton`, demande de l'auteur). Ne rien ajouter à cette page. Les activités sont sur l'autre page (`ChildHomeScreen` : un `HorizontalPager` qui tourne en rond, si bien que
  les deux sens marchent) ; `ChildHomeState.atGames` s'en souvient tant que l'enfant joue, puis Klémo se rouvre toujours sur la flèche. Un petit doigt qui glisse en appuyant reste un appui (`ChildZone`, `AccueilTest`).
- **Chaque activité a sa carte, une seule touche l'ouvre** (`HomeDoors`, `AccueilTest`) : cinq cartes en petite section, six en moyenne, sept en grande section et au CP, toujours dans le même ordre, l'imagier en dernier. Jamais de page
  où il n'y a qu'à choisir une autre page (les étagères des lettres et des nombres ont été retirées pour cela), jamais deux cartes de la même couleur dans une classe, jamais de défilement. Un nouveau contenu entre dans la séance guidée ou dans une
  activité qui existe déjà ; sept cartes sont un maximum.
- **Deux touches au plus** pour ce qui se trouve dans une activité : une famille de l'imagier, le jeu des lettres ou du monde (bouton vert en haut), le choix parmi les 26 lettres. Un seul retour ramène de l'activité à l'accueil.
- **Une lettre, une page** (`LetterPage`) : on l'écoute, on la regarde et on la suit du doigt au même endroit, dès que Léo l'a nommée. En petite section, elle ne se trace pas encore (`ChildHomeState.writes`).
- **Ce que l'enfant touche est ce qui bouge**, jamais un autre objet pareil (`JeuxDeMainsEcranTest`, `usedTileIndices`). « Donne-moi » est un plateau comme les autres (`Board.Plate`), où un appui suffit.
- **La boîte à jouets** (`HandGames.skillsOf`) : huit savoir-faire en petite section, dix ensuite, tous vérifiés par `JeuxDeMainsTest` contre les limites de la classe. Dans les autres séances, un savoir-faire de cette liste se joue
  avec les mains la première fois, puis une fois sur deux (trois sur quatre en petite section) ; les cartes à choisir prennent le reste.
- Au CP, un mot à lire n'a que des lettres déjà apprises à cette étape.
- Le ministère déconseille les écrans de 3 à 6 ans sauf usage exceptionnel avec un adulte : ne jamais ajouter de récompense, de rappel ou d'enchaînement qui pousse à jouer plus.
  Klémo doit plaire par ce qu'on y fait : les tours de Léo et les bulles de fin de séance sont toujours les mêmes, ne se gagnent pas et ne se comptent pas.
- Léo écrit toujours en capitales, quelle que soit l'écriture choisie pour lire ; il lit aussi le script et la cursive de l'enfant.
- **Écrire dans les exercices** (`Exercise.WriteSign`, `WriteLayout.kt`, `EcritureTest`) : une lettre, un nombre qu'on vient de compter ou une forme, à partir de la moyenne section. Trois gestes jamais jugés,
  car Léo peut mal lire. Il écrit d'abord devant l'enfant (`shown`), puis : premier essai manqué, il remontre ; deuxième, son tracé reste sous le doigt ; troisième, il remercie et passe à la suite.
  Une lettre alterne avec son tracé en moyenne section ; ensuite, on ne suit le tracé que la première fois (`traceOrWrite`). `EcritureTest` vérifie qu'on écrit presque à chaque séance de sept minutes, et au moins une fois sur trois dans les plus courtes.
  Le nombre dix (deux chiffres), « ou », « é » et les autres sons à plusieurs signes ne s'écrivent pas là : le lecteur ne lit qu'un signe à la fois, et sans son accent.
- **L'ardoise magique** (`feature/slate/`, `InkReader`, `MagicSlate.kt`) : elle s'ouvre depuis l'accueil (son prénom, et une séance `SessionMode.WRITING`). Léo se tait plutôt que de se tromper et ne dit jamais « faux » ;
  il attend plus longtemps quand ce qu'il voit peut être le début de la lettre du prénom. En petite section, pas de prénom à copier. Rien de ce que l'enfant écrit n'est enregistré.
  Changer `LetterStrokes.kt` ou les seuils demande de repasser `ArdoiseMagiqueTest` et `scripts/lecteur/evaluate.py`.
- **Des signes qui s'écrivent pareil** (I, l et 1 ; S et 5 ; O et le disque ; carré et rectangle) : dans un exercice, le signe demandé l'emporte ; sur l'ardoise libre, Léo nomme les deux (`SlateReading.Sign.twin`).
- **L'encre suit le doigt** : `StrokeTrack` (pur Kotlin) projette le doigt sur le trait et avance en distance, jamais de repère en repère ; `Tracing` garde l'endroit atteint et l'encre
  qui le rejoint. Leur état ne se lit que dans le dessin, pour ne rien recomposer pendant le geste. `TraceFluideTest` vérifie que l'encre reste sous le doigt pour tout ce qui se trace.

### Règles graphiques (demande de l'auteur : joli, moderne, pas kitsch, enfantin)
- **Une couleur et un pays par univers** : `World.tile` (`Theme.kt`) pour la carte de l'accueil, `World.land()` (`Land.kt`) pour les écrans qu'elle ouvre. `ChildScreen(land = …)`.
- **Des jouets en bois peint** (`Relief.kt`, demande de l'auteur : « les formes sont trop basiques ») : une épaisseur (`Modifier.thick`, `DrawScope.piece`), une lumière venue d'en haut à gauche, des coins ronds.
  Tout ce que l'application dessine elle-même passe par ces outils et par la feuille `Square` : jamais de forme plate isolée, ni de dégradé inventé sur place.
- **Les pays des jeux** (`Land.kt`) : deux bandes en 3D qui bouclent, le lointain et la colline de Léo, sur un ciel dégradé. Sous les cartes, le sol est uni : jamais de décor derrière une réponse en portrait. Un écran rempli de cartes prend le pays de loin (`distant = true`). Tout reste ton sur ton, à la couleur de l'activité.
- **Le mouvement dit quelque chose, puis s'arrête** : le pays ne défile qu'entre deux jeux, et le décor ne bouge pas pendant que l'enfant réfléchit. Animations coupées, tout est à sa place d'emblée.
- **Léo ne change ni de taille ni de place** d'un jeu à l'autre (`leoSize`), sauf quand on le touche ou l'habille. La séance se lit en haut : une barre blanche qui se remplit de vert jusqu'à l'étoile.
- **Léo, l'accueil, l'icône et les objets des exercices sont modelés en 3D** (`scripts/dessins/`, qui explique comment les refaire), puis affichés en images par `Renders.kt` : Léo et l'accueil sont lus une seule fois, dès le démarrage, hors du fil de l'écran ; les 24 derniers dessins d'exercice restent en mémoire, et ceux de l'exercice suivant sont lus d'avance (`PreloadDrawings`). Les lettres s'écrivent toujours par-dessus, dans l'écriture de l'enfant.
- **Le paysage de l'accueil** (`HomeScenery.kt`) est à l'échelle de Léo, garde l'herbe sous ses pieds (`landscapeIn`) et suit `Outside` (saison, jour ou nuit) ; un test ou une capture lui donne toujours un `Outside` fixe.
- **Un contour signale un état**, jamais une décoration : vert = juste, orange = choisi ou à faire, pointillés = à remplir. `Modifier.card(ring = …)`, `Modifier.dashedSlot`.
- Une touche répond en s'écrasant (`Modifier.squish`). Le blanc est réservé aux cartes, sur un fond coloré.
- Une photo posée sur une couleur reçoit `Picture(paper = couleur)` : les photos ont toutes un fond blanc pur, elles s'y fondent.
  Celles de l'escargot, de la quille, de l'usine, du xylophone et du yaourt sont des images de synthèse (SDXL-Lightning, licence OpenRAIL++), faites hors ligne ; les quatre dernières partent d'un croquis dessiné pour Klémo. 320 × 320, WebP.
- Une carte de l'accueil montre ce qu'on trouve derrière, avec de vrais éléments de l'application ; `FitInside` l'ajuste d'un bloc à la place disponible, `FitEither` choisit d'abord entre une disposition couchée et une debout.
- Léo est assemblé dans `LeoDrawing.kt` (repère 240 × 240) à partir de douze calques ; les deux `ic_launcher_*foreground.webp` montrent la même peluche (`scripts/dessins/icone.py`). Les icônes monochromes d'Android 13 restent des tracés.

### Règles d'ergonomie 4–5 ans (à respecter pour tout nouvel écran enfant)
- Chaque écran enfant est placé dans `ChildZone` (`ui/ChildZone.kt`) : tolérance de glissement ×2,5 et taille de police plafonnée à 1,15.
- Aucune information uniquement écrite : une consigne est dite par Léo, et un geste nouveau est montré par `HandHint` (`ui/HandHint.kt`).
- Le vert est toujours « continuer » ; le bleu est secondaire (réécouter, revenir, recommencer).
- **Une page qui se tourne n'a que la flèche verte** (`NextButton`) ; revenir se fait en glissant le doigt. Elle s'ouvre quand Léo a nommé la page, ou après un délai de sécurité si Android ne dit jamais que la voix a fini.
- **Léo ne bégaie pas** (`voice/Echo.kt`, `RepetitionTest`) : toute touche qui fait parler passe par `Echo`. La même chose se dit trois fois au plus, puis Léo montre la suite, puis se tait jusqu'à huit secondes sans appui ; une phrase en cours n'est jamais relancée.
- Après une erreur, ce qui est juste reste en place ; aucune étape ne doit attendre un appui que l'enfant ne devinerait pas.
- Une seule chose à la fois : une page montre un élément à apprendre et quelques gros boutons ; les choix nombreux (26 lettres) restent derrière une touche.
- Apprendre avant d'interroger : un jeu de syllabes ou de mots suit toujours sa leçon et ne porte, au premier tour, que sur ce qu'elle vient de montrer, avec 2 choix
  et sans piège (`LessonsTest`). La difficulté ne monte qu'au tour suivant, quand toutes les leçons de l'étape sont faites.
- Un texte destiné à l'adulte (nom d'une catégorie) peut s'ajouter à une image, en petit ; l'enfant ne doit jamais en avoir besoin.
- **Écouter d'abord** : une consigne, une relance ou une aide se dit avec `speakSequence(listen = true)` ; `StepUiState.listening` est alors vrai et aucune réponse n'est
  acceptée. À l'écran, `LocalAnswersOpen` et `Modifier.answer` mettent les réponses en retrait : tout nouvel exercice doit s'en servir. Un son déclenché par l'enfant
  (`playAside`) ne le fait jamais attendre et ne coupe jamais une consigne.
- Les appuis en trop sont ignorés : `MISTAKE_LOCK_MS`, `NEW_EXERCISE_LOCK_MS` (`StepSessionViewModel`).
- **Poser une pièce** (`Tabletop`, `ArrangeLayout`) : on la glisse, ou on la touche puis on touche sa place ; lâchée ailleurs, elle revient sans que ce soit une erreur. Un seul doigt la tient, une case mesure au moins 48 dp.
- Rien de ce qui est réservé aux parents ne s'ouvre par un appui court. Un appui de l'enfant ne change jamais de profil.
- **Léo joue sur l'accueil et en fin de séance** (`PlayfulLeo`) ; pendant un exercice, le toucher redit la consigne.
- `HandHint`, `ConfettiBurst`, `PlayfulLeo` et `BubblePlay` respectent le réglage Android « Supprimer les animations ».
- Les tests `PetitsGestesEcranTest` et `PetitsGestesViewModelTest` rejouent ces gestes maladroits : les compléter avec chaque nouveau geste.


Paquet racine : `app/src/main/java/com/ivanherboch/klemo/`

- `KlemoApp.kt` — `AppContainer` (une instance de chaque service) et `KlemoViewModels.Factory`.
- `KlemoActivity.kt` — prépare la fenêtre (bord à bord, touches de volume, taille d'écran), puis appelle `KlemoRoot`.
- `KlemoRoot.kt` — aiguillage : premier lancement, zone enfant (accueil, abécédaire, leçons, ardoise, imagier, séance), espaces des parents
  derrière la question parentale ; barres Android, écran allumé, réglages des sons et vibrations.
- `content/` (pur Kotlin, aucune dépendance Android) :
  - `Progression.kt` (6 étapes, thèmes), `WordCatalog.kt` (151 mots, et 5 pour l'alphabet seulement), `PictureResources.kt` (photos), `AlphabetContent.kt` (A–Z), `ParentGate.kt`.
  - `Step1Content.kt`, `SyllableTables.kt`, `StepContent.kt` — syllabes vérifiées à la main et aperçus des cartes du menu ; `WordTileAudio.kt` — son de chaque tuile de mot.
  - `Lessons.kt` — leçons de syllabes et de mots des 6 étapes, écrites à la main (tables vérifiées par `LessonsTest`) ; un numéro de leçon qui dépasse le nombre
    de leçons de l'étape désigne le tour suivant, plus difficile.
  - `Exercise.kt` — les 22 types d'exercice et `SessionMode` ; `StepGenerator.kt` — composition des séances ; `SessionEngine.kt` — moteur pur (3 essais, tuiles, fin de séance).
  - `SchoolLevel.kt` — classe de l'enfant et lettres de son prénom ; `OralWords.kt` — mots des jeux d'oreille, par nombre de syllabes.
  - `Face.kt` — ce qu'une carte peut montrer (photo, objets, chiffre, forme, collier, scène, train, piste, chemin…).
  - Questions, un fichier par famille : `SpeechGames.kt`, `SoundGames.kt`, `LetterGames.kt`, `NumberGames.kt` (nombres, formes, tailles), `WorldGames.kt` (temps, espace, monde) ;
    `HandGames.kt` (boîte à jouets) avec `Boards.kt` (plateaux et pièces), `Noises.kt` (bruits), `Books.kt` (albums) ; `GameSetup.kt` — classe, difficulté et hasard communs à tous ; `Looks.kt` — la petite leçon de chaque savoir-faire.
  - `Skill.kt` — savoir-faire, difficulté, aisance et ce qui revient (`SkillState`, `Ease`, `SkillBook`) ; `Journal.kt` — les jeux joués et ce qui fait hésiter ; `ChildReport.kt` — le bilan ; `Guidance.kt` — le conseil aux parents ; `PlayTime.kt` — temps de jeu et pause (`PlayRule`, `PlayTime`).
  - `InkReader.kt` — réseau de neurones qui lit un tracé ; `MagicSlate.kt` — ce que Léo en dit (`SlateReading`), lettres du prénom à écrire.
  - `SpacedReview.kt` — révision espacée ; `LetterStrokes.kt` — tracés en capitales et chiffres de 1 à 9.
- `data/` — `KlemoDatabase.kt` (Room v4 ; schémas dans `app/schemas/`, migrations automatiques testées par `KlemoDatabaseTest`), `Repositories.kt`, `ActiveProfile.kt` (profils + enfant qui joue + réglages, toujours cohérents),
  `GraphemeProgressMapping.kt`, `SkillProgressMapping.kt`, `Prefs.kt`, `UserBackup.kt`, `AppUpdates.kt` (recherche et téléchargement de l'APK), `ApkInstaller.kt`.
- `voice/` — `Voice.kt` (interface), `Recordings.kt` (retrouver ou assembler ce qui est enregistré ; `VOICE_NAME`), `OggOpus.kt` (l'emballer pour Android), `AndroidVoice.kt` (le jouer ; voix de l'appareil pour un prénom rare), `SpokenContent.kt` (faire dire une lettre, une syllabe, un mot), `SpeechSequence.kt` (enchaîner plusieurs paroles), `Echo.kt` (ne pas bégayer),
  `VoiceCatalog.kt` (lettres, sons, syllabes et mots du banc d'écoute), `NoiseResources.kt` (8 bruits), `VoiceReview.kt`, `VoiceReviewStore.kt`.
- `feature/` — un dossier par domaine, avec son ViewModel, son écran et ses morceaux :
  - `exercise/` : `StepSessionViewModel.kt`, `ExerciseSpeech.kt` (ce que dit Léo), `StepExerciseScreen.kt` (cadre commun, `ExerciseActions`), puis un fichier par
    famille d'exercices : `ChoiceLayouts.kt`, `TraceLayout.kt`, `WriteLayout.kt` (écrire sans tracé à suivre), `SlideBlendLayout.kt`, `BuildLayout.kt`, `WordMatchLayout.kt`, `WrittenWordLayout.kt`, `EarLayouts.kt` (jeux d'oreille), `CardLayouts.kt` (cartes à choisir ou à regarder, objets à donner, train à réciter), `ArrangeLayout.kt` (glisser et poser ; géométrie pure dans `Tabletop.kt`), `LeoGames.kt` (toucher Léo, tourner un album) ; `LeoStage.kt`, `CelebrationContent.kt`, `LeaveSessionOverlay.kt`.
  - `home/` : `ChildHomeViewModel.kt` ; accueil (`ChildHomeScreen.kt` et `HomeActions`, `HomeTopBars.kt` ; `HeroStage.kt` : Léo et la flèche verte ; `HomeDoors.kt` : une carte par activité) ;
    abécédaire (`AlphabetScreen.kt` et `AlphabetActions`, `LetterPage.kt`, `AlphabetGrid.kt`) ; imagier (`HouseSpace.kt` : `ImagierScreen` et ses dix familles, `RoomBookScreen.kt`) ;
    `PageTurning.kt` (glisser et flèche verte, communs à l'abécédaire, à l'imagier et aux leçons).
  - `slate/` : `SlateViewModel.kt`, `SlateScreen.kt` (`SlateActions`) — l'ardoise magique ; `SlatePad.kt` (l'ardoise et le modèle de Léo) et `PatientReader.kt` (attendre que l'enfant ait fini, puis lire),
    partagés avec les exercices.
  - `lesson/` : `LessonViewModel.kt`, `LessonScreen.kt` (`LessonActions`), `LessonPages.kt` (page d'une syllabe ou d'un mot), `LessonGrid.kt` (touche du haut et choix d'une leçon).
  - `parent/` : `ParentViewModel.kt`, `ParentAreaScreen.kt` (`ParentAreaActions`, `ParentTab` : les trois onglets), `ParentAreaCards.kt` (une carte par rubrique, `Fold` pour les détails), `ProgrammeCard.kt` (choix des leçons), `GuidanceCards.kt` (conseil, listes, temps de jeu, pause en cours), `ProfileEditorSheet.kt`,
    `BackupFiles.kt` (lecture et écriture hors du fil de l'écran, taille limitée), `ParentDoor.kt` (l'absence de l'adulte), `FirstLaunchScreen.kt`, `ParentGateDialog.kt`, `GitHubUpdateBlock.kt` (`UpdateActions`).
  - `rest/` : `PlayTimeViewModel.kt` (compte le temps, prévient, endort Léo entre deux jeux ; `TimeLeft` pour les séances), `RestScreen.kt` (la lampe, la nuit, l'annonce), `LauncherIcon.kt` (l'icône du téléphone et son alarme).
  - `voicelab/` : `VoiceLabViewModel.kt`, `VoiceLabScreen.kt` (`VoiceLabActions`), `VoiceLabPanels.kt`, `VoiceItemCard.kt`, `ExportReportSheet.kt`.
- `ui/` — briques communes :
  - Fondations : `Theme.kt` (couleurs nommées, polices, tailles d'écran), `Adaptive.kt` (`adaptive(phone, tablet)`), `Animations.kt`, `AutoText.kt`, `Feedback.kt` (vibrations et bruitages).
  - Zone enfant : `ChildZone.kt`, `ChildScreen.kt` (cadre d'écran), `FitInside.kt`, `LeoMascot.kt` (humeurs, animations), `LeoPlay.kt` (ses tours) et `LeoDrawing.kt` (assemblage des calques), `Renders.kt` (images 3D en mémoire, `Drawing`), `Drawings.kt` (l'image de chaque `Face`), `HomeScenery.kt`, `Land.kt` (les pays des jeux et la marche de Léo), `CardArt.kt` (objets des cartes), `HandHint.kt`, `Confetti.kt`, `Bubbles.kt`,
    `ToyKey.kt` (touche, `Modifier.card`, `Modifier.dashedSlot`, `Modifier.squish`), `ToyButtons.kt` (`KlemoPillButton`, retour, réécouter, Jouer).
  - Ardoise magique : `SlateInk.kt` (encre libre, doigt et stylet), `SlateArt.kt` (couleurs, touche, gomme).
  - Dessin : `Relief.kt` (épaisseur, ombre, boutons bombés, feuille `Square`), `SceneArt.kt` (soleil, nuage, collines des plateaux), `SignArt.kt` (panneaux de danger, oui / non), `SchoolTools.kt` (couleurs et gestes communs), `NightArt.kt` (lampe, lit, chemin de la lune).
  - Apprentissage : `Photos.kt` (photos en mémoire), `SyllablePieces.kt` (deux morceaux qui se collent), `SyllableDots.kt` (ronds des syllabes), `FaceArt.kt` et `WorldArt.kt` (dessin de chaque `Face`), `BoardArt.kt` (plateaux et pièces), `BookArt.kt` (pages des albums), `LineScenery.kt` (décor des tracés), `Learning.kt` (dont `FittedLetter`, jamais coupée même en cursive), `WordText.kt` (mots et touches-syllabes), `Spotlight.kt` (syllabe éclairée), `LetterTracingCanvas.kt` (gestes) et `TracingDrawing.kt` (dessin).
  - Parents : `Buttons.kt`, `ParentControls.kt` (pastilles, champs, textes), `Sheets.kt`, `Avatar.kt`, `FrenchVoice.kt` (installer une voix sur l'appareil).
  - `icons/KlemoIcons.kt` est produit par `IconGeneratorTool` : ne pas le modifier à la main.

### Conventions de code (à garder)
- Un écran = une version sans état, testable, qui reçoit son état et une classe `…Actions` dont chaque geste a une valeur par défaut.
- Une taille qui dépend de l'appareil passe par `adaptive(…)` ; une couleur de la zone enfant a un nom dans `Theme.kt`.
- `ParcoursTest` traverse la vraie activité, du premier lancement au banc d'écoute : le compléter quand un écran s'ajoute.
  L'horloge d'Android y avance bien plus lentement que la vraie : avant d'attendre l'effet d'un délai de l'application, la faire avancer avec `ShadowLooper.idleMainLooper`.
- Avant d'écrire une carte, une touche ou une pastille, chercher dans `ui/` : elle existe sans doute déjà.

### Tests rapides (à garder)
- Une capture passe toujours par `capture` ou `shoot` (`Captures.kt`) : l'écran est composé, placé et dessiné en réduit, et le test échoue s'il plante ou reste vide.
  Les vraies images ne sont faites qu'avec `SHOT_DIR` ; les comparer à celles de la version précédente avant de publier un changement visuel.
- Un seul Android simulé pour tous (`robolectric.properties`, `robolectric.graphicsMode` dans `app/build.gradle.kts`) : ne pas fixer `sdk` ni `@GraphicsMode` dans un test.
- Les tests tournent dans plusieurs processus à la fois : aucun ne doit dépendre d'un autre, ni d'un fichier partagé.
- Une attente en temps réel est presque toujours une erreur : faire avancer l'horloge simulée.

### Fluidité et état (à garder)
- Une photo s'affiche avec `rememberPhoto` (jamais `painterResource`, qui la relit à chaque affichage) ; `PreloadPhotos` prépare celles de l'écran suivant, et
  `Exercise.photoWordIds` dit lesquelles : le compléter avec chaque nouvel exercice.
- La valeur d'une animation sans fin se lit dans `graphicsLayer { … }` ou dans le dessin d'un `Canvas`, jamais pendant la composition.
- Un dessin qui bouge passe par `LivelyCanvas` : dans un `Canvas` nu, c'est tout l'écran autour qui se redessine à chaque image.
- Un mouvement lent et sans fin (queue de Léo, bouton qui respire, point qui bat) suit `rememberCalmTime` et `sway`, pas `rememberInfiniteTransition` : une trentaine d'images par seconde lui suffisent,
  quand la tablette en affiche jusqu'à cent vingt. La main qui montre un geste, elle, garde toutes ses images.
- Ce que l'enfant déplace suit son doigt dans un `graphicsLayer`, sans ressort ni recomposition. `FluiditeTest` surveille ces trois règles.
- `AppContainer.warmUp` ouvre la base et charge le contenu sur un autre fil pendant que l'écran s'installe : deux objets de `content/` ou de `ui/` ne doivent jamais avoir besoin l'un de l'autre en se créant,
  sinon les deux fils s'attendraient pour toujours. L'écran de lancement reste jusqu'au premier écran, deux secondes au plus.
- Un calcul sur tout le journal (séance, bilan) se fait dans `work`, donné par `KlemoViewModels` ; dans les tests, il reste sur place.
- Un morceau d'écran reçoit seulement les valeurs qu'il montre, pas tout l'état : le menu n'a pas à se recomposer quand Léo parle.
- Un `state` de ViewModel garde sa dernière valeur quand plus personne ne le regarde : pour composer une séance, relire l'enfant à la source (`activeProfile.first()`).
- `AndroidVoice` : la voix de l'appareil ne démarre que pour ce qui n'est pas enregistré ; `offlineFrenchAvailable` vaut `null` tant qu'elle n'a pas répondu. Tout s'y passe sur le fil principal.
- Changer un mot d'une phrase de Léo la rend introuvable parmi les enregistrements : `ToutEstEnregistreTest` et les tests des écrans (`RecordedVoice.check`) disent laquelle enregistrer.
- `app/src/main/baseline-prof.txt` fait préparer le code de Klémo par Android, peu après l'installation.

### Ressources et scripts
- `scripts/slice_montessori_sheet.py` — découpe 3×3 des photos studio Montessori (`320×320` WebP) + `--check-all`.
- `scripts/gen_color_tablets.py` — 12 tablettes de couleur en bois Montessori (`320×320` WebP).
- `scripts/voix/` — la voix de Léo : liste des textes, enregistrement avec Clara, contrôle des sons, fabrication de `assets/voix`. **Toute phrase nouvelle doit y passer** : voir `scripts/voix/README.md`.
- `scripts/lecteur/` — entraînement, mesure et export du lecteur de l'ardoise magique (`res/raw/ink_reader.bin`, 47 ko). Sources et licences dans `docs/ardoise-magique.md`.
- `scripts/gen_ui_sounds.py` — 4 effets sonores synthétisés (`res/raw/fx_tap|success|retry|party.wav`).
- `scripts/gen_noises.py` — 8 bruits et instruments synthétisés (`res/raw/noise_*.wav`), sans enregistrement ni bibliothèque.
- `art/menu/`, `art/leo_reference.jpg`, `art/klemo_logo_pixar.jpg` — illustrations d'avant la 0.12.0, conservées mais plus embarquées.
  Leurs scripts de préparation (`prepare_mascot.py`, `prepare_menu_art.py`, `prepare_app_icon.py`) sont dans l'historique Git (tag `v0.11.0`).

---

## 4. Signature, compilation, tests et releases

- **Clé de signature** : clé RSA-4096 hors dépôt, la même depuis `v0.1.0`. Empreinte SHA-256 du certificat :
  `8ed728aa066ffa513044a48de9bfcca73d5abc28cf8bc36dbdea4da120e5cefa`. Avec une autre clé, Android refuse la mise à jour
  de l'application installée. Ne jamais versionner de `.jks`, `.keystore`, `keystore.properties` ou `local.properties`.
- **Secrets** : `KLEMO_KEYSTORE_BASE64`, `KLEMO_STORE_PASSWORD`, `KLEMO_KEY_ALIAS` et `KLEMO_KEY_PASSWORD` sont configurés sur GitHub
  et lisibles par GitHub Actions seulement. Une session Claude Code ne peut ni les lire, ni signer, ni pousser un tag : elle n'en a pas besoin.

### Publier une version (automatique)

Consigne de l'auteur (23/12/2026) : quand un changement de l'application est terminé et que les tests réussissent, toujours ouvrir la PR, la fusionner dans
`main` et publier l'APK, sans redemander. Jamais de push forcé ni de changement de signature.
Consigne du 24/12/2026 : en cas d'erreur, ne pas s'arrêter ; en trouver la cause, la corriger et continuer jusqu'à la publication, puis dire ce qui s'est passé.

1. Sur une branche : changer `versionCode` et `versionName` dans `app/build.gradle.kts`, ajouter la section `## Klémo X.Y.Z` en tête de
   `docs/release-notes.md`, et pousser.
2. Ouvrir une PR, attendre que le workflow `Tests` réussisse (il ne tourne que sur les PR et sur `main`), et la fusionner dans `main`.
3. `.github/workflows/release-tag.yml` démarre seul, parce que `app/build.gradle.kts` a changé : il vérifie les 4 secrets, teste, compile, signe,
   contrôle l'empreinte SHA-256, puis crée le tag et la release `vX.Y.Z` avec `Klemo-X.Y.Z.apk` et `Klemo.apk`.

- Si la release `vX.Y.Z` existe déjà, une fusion dans `main` ne recompile rien et n'écrase rien.
- Secret manquant, clé debug ou autre clé : le workflow échoue avec un message clair et rien n'est publié.
- Lancement manuel (onglet Actions → « Compiler et publier la release (tag) » → *Run workflow*) ou tag `vX.Y.Z` : même chaîne, mais les APK et les notes
  d'une release existante sont remplacés.
- `release.yml` (ancien mode : APK signé à la main et déposé dans `releases/`) reste en place, mais n'est plus nécessaire. Ne plus déposer d'APK dans `releases/`.

Commandes :
```bash
./gradlew --no-daemon :app:testDebugUnitTest   # 776 tests, 1 190 écrans dessinés et contrôlés
SHOT_DIR=/un/dossier ./gradlew :app:testDebugUnitTest   # la même chose, en enregistrant les 1 190 captures
./gradlew --no-daemon :app:assembleRelease     # APK minifié R8 (voix enregistrée, 4 effets et 18 bruits WAV, 463 WebP)
```

---

## 5. Suite et points à vérifier après v0.4.0

1. **Test réel avec un enfant** :
   - **Programmes v0.39.0** : un enseignant relit-il l'audit sans rien trouver à redire ? La cursive de Klémo ressemble-t-elle à celle de sa classe ? L'enfant arrive-t-il à suivre une lettre en cursive sans lever le doigt ? Comprend-il « Elle fait : sss » ? Reconnaît-il La Marseillaise, jouée par une boîte à musique calculée ?
   - **Cartes d'activités v0.38.0** : l'oreille et « 1 2 3 » lui parlent-ils ? Écoute-t-il Léo nommer les cartes jusqu'au bout, ou touche-t-il avant ?
   - **Écrans de jeu v0.37.0** : regarde-t-il d'abord les cartes, ou le décor ? La marche de Léo lui plaît-elle à la dixième fois ? Comprend-il que la barre du haut mène à l'étoile ? Le paysage défile-t-il sans à-coups sur un appareil modeste ?
   - **Dessins v0.36.0** : nomme-t-il chaque objet sans aide, surtout le pinceau, l'éponge, la lampe à huile et le bouchon de liège ? Reconnaît-il la peur et le dégoût ? Les images des exercices s'affichent-elles tout de suite sur un appareil modeste ?
   - **Dessins v0.35.0** : reconnaît-il toujours Léo, et l'aime-t-il en peluche ? Sur un appareil modeste, l'accueil s'ouvre-t-il et glisse-t-il sans à-coups ? La flèche verte ressort-elle bien sur l'herbe, surtout en été ?
   - **Accueil v0.34.0** : trouve-t-il les activités en glissant ? Glisse-t-il sans le vouloir en visant la flèche verte ? Sur la page d'une lettre, comprend-il qu'il peut tracer la lettre sur sa page, ou passe-t-il à la suivante sans la tracer ?
   - **Gaucher ou droitier v0.31.0** : pour un enfant gaucher, le bras laisse-t-il bien voir Léo et le modèle ? Retrouve-t-il la flèche de retour, passée à droite ?
   - **Porte des parents v0.31.0** : assez rapide pour vous ? L'enfant y va-t-il par jeu ? Au CP, un enfant qui lit « quarante-deux » peut entrer.
   - **Icône endormie v0.26.0** : sur Samsung (téléphone et tablette), le raccourci reste-t-il à sa place quand l'icône s'endort, puis se réveille ? Sinon, ajouter `com.sec.android.app.launcher` à `DROPPING_HOMES`. L'enfant comprend-il l'icône de nuit ?
   - **Pause v0.25.0** : comprend-il qu'il faut attendre, éteint-il la lampe volontiers, réclame-t-il ensuite ? Quinze minutes, est-ce trop court ou trop long ? Le chemin de la lune est-il compris sans aide ?
   - **Répétitions v0.25.0** : accepte-t-il que la flèche verte attende Léo, ou s'impatiente-t-il ? Sait-il revenir en arrière en glissant le doigt ?
   - **Tableau de bord v0.27.0** : après une dizaine de séances, les états, les hésitations et le conseil correspondent-ils à ce que vous voyez ? Trois jours pour « acquis », est-ce trop sévère ? Le répit après deux jeux difficiles se remarque-t-il ?
   - **Boîte à jouets v0.24.0** : le partage, l'escalier de crayons et la bande des nombres sont-ils compris sans aide ? Sur un petit téléphone, les cinq sièges du train et les perles d'un long collier sont-ils assez gros ?
   - **Boîte à jouets v0.23.0** : l'enfant glisse-t-il les pièces, ou touche-t-il la pièce puis sa place ? Les huit bruits, fabriqués par calcul et jamais écoutés par une personne, sont-ils reconnaissables sur le téléphone ?
     Tourne-t-il seul les pages d'un album ?
   - **Ardoise magique v0.20.0** : Léo lit-il l'écriture de l'enfant, combien de fois se tait-il ou se trompe-t-il, et sur quelles lettres ? Attend-il assez entre deux traits, ou trop ? La gomme est-elle comprise ?
   - **Tracés v0.19.1** : l'encre colle-t-elle au doigt sur le téléphone et sur la tablette, au doigt comme au stylet ? Un doigt qui s'écarte beaucoup se remet-il facilement sur le trait ?
   - **Gestes v0.10.0** : tracé avec la paume posée, main guide comprise ou non, délai de relance (12 s), volume des effets sonores.
   - **Abécédaire A–Z** : cartes mots-repères, tracés, et effet des deux petites écritures sous la lettre (gênantes ou non).
   - **Portes 2 à 6** : enchaînement des séances, niveau de difficulté, et célébration **« Klémo »** à la porte 3.
   - **Petite section v0.19.0** : à essayer avec un enfant de 3 ans, à deux. Le tambour et les traits sont-ils compris sans aide, deux images suffisent-elles, 5 minutes est-ce trop long ?
   - **Nouveaux jeux v0.18.0** : lesquels sont compris sans aide, lesquels lassent ; gauche et droite, chemins fléchés, objets cachés et syllabe enlevée sont les plus difficiles.
     Une leçon regardée avant le jeu aide-t-elle, ou l'enfant veut-il la passer ?
   - **Programme personnalisé v0.18.0** : retrouvez-vous facilement les leçons voulues, la séance vous paraît-elle assez variée avec deux ou trois leçons ?
   - **Attente de la voix v0.17.0** : l'enfant comprend-il que les cartes pâles attendent, les consignes longues (trois images nommées) l'impatientent-elles ?
   - **Difficulté v0.17.0** : après une dizaine de séances, les listes de l'Espace parents correspondent-elles à ce que vous voyez, les jeux simplifiés suffisent-ils ?
   - **Nombres et monde v0.16.0** : le jeu « donne-moi trois pommes » est-il compris sans aide, dix objets en vrac trop difficiles ou non, dessins des saisons reconnus ou non,
     prénom lisible et reconnu.
   - **Jeux d'oreille v0.15.0** : le tambour est-il compris sans aide, le robot assez lent, trois ronds trop difficiles ou non.
   - **Leçons v0.13.0** : longueur d'une leçon (2 ou 3 pages), envie de recommencer, passage au second tour (3 choix, lecture sans aide).
2. **Écoute sur téléphone** :
   - **v0.32.0** : bilan du banc d'écoute sur la voix Clara, surtout les lettres seules (« e », « o », « c », « q ») et les syllabes courtes. Un son jugé mauvais se refait seul (`scripts/voix/README.md`).
   - **v0.20.0** : « C'est la lettre … ! », « Maintenant, la lettre … ! », « Mais elle regarde de l'autre côté. »
   - **v0.19.0** : « Trace un rond, comme le soleil ! », « Où est la main ? », les quatre histoires du quotidien.
   - **v0.18.0** : syllabes dites seules (« commence pareil », syllabe enlevée), rimes, jours, mois et nombres récités, petites histoires.
   - **v0.16.0** : prénom épelé, « une pomme, deux pommes », questions sur le monde (liaisons, intonation).
   - **v0.15.0** : `stylo`, `montagne`, `taxi`, les syllabes du tambour et du robot (surtout « pa, pi, yon »).
   - **v0.14.0** : enchaînement « a », « ma », « comme dans maman » ; « Touche l'image qui commence comme lapin » ; lettres doubles (« deux aile »).
   - **v0.13.0** : lecture d'un mot syllabe par syllabe (rythme, pauses).
3. **Terminer les 46 derniers visuels Montessori (6 planches après réinitialisation du quota `generate_image`)** :
   - **Transports (17)** : `rue`, `rame`, `roue`, `velo`, `moto`, `bus`, `bateau`, `voiture`,
     `avion`, `camion`, `fusee`, `casque`, `luge`, `train`, `taxi`, `wagon`, `kayak`.
   - **Nature (16)** : `iris`, `ile`, `mare`, `lune`, `foret`, `sapin`, `etoile`, `tempete`,
     `vague`, `neige`, `rocher`, `montagne`, `soleil`, `feuille`, `herbe`, `foin`.
   - **Famille (13)** : `ami`, `mamie`, `papa`, `papi`, `bebe`, `frere`, `maman`, `tante`,
     `oncle`, `roi`, `soeur`, `garcon`, `fille`.
   - Retouche optionnelle : `pic_cou` ; puis retirer `OpenMoji-LICENSE.txt`, `fetch_pictures.py` et la mention OpenMoji.

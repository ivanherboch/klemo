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
- **Version actuelle du code** : `0.74.0` (`versionCode = 100`), publiée en release GitHub `v0.74.0`.
- **Langue** : toute l'interface (« tu » pour l'enfant, « vous » pour les parents/développeur), la KDoc,
  les messages de commit et les notes de version sont **en français**.

---

## 2. Ce que l'auteur a décidé (à ne pas remettre en cause)

L'historique de chaque version est dans `docs/release-notes.md` (0.29 et avant : `docs/release-notes-anciennes.md`) ; les raisons pédagogiques, dans `docs/audit-pedagogique.md`. Ce qui en reste vrai aujourd'hui :

- **Coller à l'école** : « éviter que des instituteurs me disent que les leçons ne sont pas adaptées ». Programmes de la petite section au CP, rentrée 2026.
- **Apprendre avant d'être interrogé** : une leçon, puis un jeu sur ce qu'elle vient de montrer. L'enfant de l'auteur trouvait les syllabes et les mots trop durs sans cela.
- **Rester simple** : « tout doit rester simple et non surchargé car c'est pour des jeunes enfants ». L'enfant n'utilise presque que la flèche verte : elle est seule sur l'accueil.
  Rien n'est caché derrière plusieurs touches, et les activités portent un nom écrit pour l'adulte.
- **Joli, moderne, pas kitsch, enfantin** : Léo, les paysages et les objets sont modelés en 3D. Les originaux dessinés par l'auteur restent dans `art/`.
- **Ni clé, ni récompense à gagner** (« Je ne comprends pas ce que c'est »). Un son « acquis » ne se montre qu'aux parents.
- **Écouter d'abord** : les réponses ne s'ouvrent qu'une fois la consigne finie.
- **Léo ne bégaie pas** : jamais « G, G, G, G, G… ».
- **S'arrêter sans drame** : le temps de jeu est limité, l'enfant est prévenu, et un jeu ou une leçon commencés ne s'interrompent jamais. L'icône du téléphone dort pendant la pause.
- **Une seule voix, Clara**, partout ; seul un prénom rare est dit par l'appareil. On dit « bâton vertical », jamais « bâton debout ».
- **Les parents voient tout** : suivi des compétences, conseils, choix des leçons, droitier ou gaucher ; on y entre vite (cadenas, puis un nombre à taper).
- **Ce que Léo dit et fait se voit** (demande de l'auteur, 0.43.0) : ses lèvres suivent le son prononcé, et quand on entend un instrument, il en joue. Une seule exception, la devinette de bruits : il écoute, pour ne pas donner la réponse.
- **L'accueil porte le prénom de l'enfant.**

---

## 3. Architecture actuelle

### Règles pédagogiques (l'enfant est à l'école en France : ne jamais contredire la classe)
- Les sources et les raisons sont dans `docs/audit-pedagogique.md` ; `PedagogieTest` vérifie ces règles.
- **Nommer n'est pas lire** : le nom d'une consonne (`SpeechSequence.sayName`) ne sert qu'à la présenter ou à la tracer. Jamais avant une syllabe, ni après « commence par ».
- Une voyelle se dit seule (`saySound`) ; une consonne s'entend dans une syllabe, ou dans un mot-repère (« commence comme lapin »). À partir de la grande section, celles qui durent se disent aussi seules (`heldSounds` : « Elle fait : sss »). Une occlusive jamais : « be » n'est pas le son du B.
- **Avant d'ajouter une leçon, vérifier sa classe** dans les textes (liens dans l'audit) : le programme du CP est distinct de celui du CE1. Ni devise, ni Marianne, ni « de cinq en cinq » au CP ; pas de durées comparées avant la grande section ; aucun signe +, − ou = en maternelle.
- **Cursive** : un seul geste par lettre ; les lettres à boucle partent de la ligne, les autres de leur sommet ; points, barres et accents à la fin. Hauteurs du cahier Séyès (`CursiveSeyesTest`, 0.56.0) : trois interlignes pour b, f, h, k, l, deux pour d et t, deux sous la ligne pour f, g, j, p, q, y, z ; le « o » finit par sa petite boucle. La police de lecture a les mêmes : `scripts/lecteur/police.py` raccourcit les « d », allonge les « t » et choisit ce « o ». En moyenne section, elle se lit sans se tracer. Les mots entiers restent sur papier.
- Dans un jeu d'écoute, une image est nommée sans article, à cause de la liaison (« un avion »).
- **Un mot cité ne se lie jamais à celui d'avant** : « comme dans… avion », pas « dans z-avion ». Dans `scripts/voix/liste.tsv`, une pause le sépare et les sons attendus n'ont pas de liaison, sinon le contrôle choisit la prise fautive.
- **Un mot-repère commence par sa lettre** (`ContentIntegrityTest`). Quand aucun mot du lexique ne convient, il va dans `WordCatalog.alphabetWords` : ni leçons, ni imagier.
- **La classe décide du contenu** (`SchoolLevel.modes`, `maxStep`) : aucun mot à lire en maternelle, aucune syllabe écrite avant la grande section. La classe est rangée dans les
  réglages (`school_levels`) ; `KlemoSettings.openStepOf` limite l'étape ouverte sans toucher à la progression enregistrée.
- **Jeux d'oreille** (`OralWords`) : rien d'écrit, le mot sans article, jamais de mot qui finit par un « e » muet (son nombre de syllabes dépend de l'accent), images connues.
- **Petite section** (`GameSetup.youngest`, `PetiteSectionTest`) : deux cartes, trois seulement en `HARD` ; quantités jusqu'à 3, voire 4 ; deux collections à comparer vont au moins du
  simple au double ; jour et nuit sans saisons ; frapper les syllabes sans les compter ; trois premières lettres du prénom ; une seule longueur de séance, la plus courte.
- **La classe se choisit toujours à la main** (0.55.0) : au premier lancement comme pour un nouveau profil, aucune n'est cochée, et « Commencer » attend qu'elle le soit. `suggestedFor` ne sert plus
  qu'aux profils d'avant la 0.17, qui n'en avaient pas : ils restent en moyenne section, pour ne pas changer sous les pieds d'un enfant.
- **Petite section : manipuler d'abord, reconnaître ensuite** (`HandGames`, `JeuxDeMainsTest`). Un savoir-faire de `HandGames.SKILLS` se joue avec les mains la première fois, trois fois sur quatre ensuite, toujours dans
  `SessionMode.TOYS` ; sinon, sur des cartes. Chaque séance guidée a au moins un jeu où l'on pose, donne ou touche. Une pièce mal posée revient et Léo dit pourquoi ;
  la bonne place s'allume après deux erreurs. Après quatre, Léo pose lui-même la pièce, doucement, et l'enfant finit (`PLACED_BY_LEO_AFTER`) : personne ne reste bloqué, et ce jeu-là reviendra. Le train n'est jamais noté. Un bruit n'est jamais opposé à un bruit qui lui ressemble (`Noise.soundsLike`).
- **Nombres** (`NumberGames`) : jusqu'à 6 et en points de dé en moyenne section, jusqu'à 10 et en chiffres ensuite. Léo compte « une pomme, deux pommes », jamais
  « un, deux, trois » en montrant chaque objet. La photo d'une chose à compter n'en montre qu'une (ni citron, ni kiwi, ni olive : ils sont plusieurs sur la photo).
- **Des barres au CP seulement** (`Face.Bars`, `SchoolNumbers.ask`, 0.58.0) : les objets en `EASY`, les barres en `NORMAL`, l'histoire seule en `HARD`. `PickCard.help` rend les objets dès la première erreur ; `PickCard.ending` montre la réponse (le pion avance, le carton s'ouvre).
  Aucun signe +, − ou =, aucune barre ni billet de cinquante euros avant le CP (`ToutesLesLeconsTest.signsAndBarsWaitForCp`).
- **Monde** (`WorldGames`) : aucune mauvaise image ne doit pouvoir être défendue comme bonne réponse ; `Fact.from` et `ShortStory.from` donnent la première classe d'une question.
- **La difficulté suit l'enfant** (`Skill.kt`, `AdaptationTest`) : trois niveaux par savoir-faire. `NORMAL` est ce que la classe propose ; `EASY` et `HARD` restent dans son
  programme (mêmes quantités maximales, mêmes contenus). Plus facile dès que Léo a montré la réponse ou après 2 aides de suite ; plus difficile après 3 réussites
  du premier coup de suite. Ce qui est `EASY` depuis un autre jour se réexplique avant de se rejouer, une fois par séance au plus (`SkillChoice.isExplained`).
- **Rien ne se gagne au hasard** (0.54.0) : trois cartes au moins à partir de la moyenne section, sauf en `EASY` ou quand la question n'a que deux réponses (`Exercise.isTwoSided` : gauche ou droite, plus ou moins, oui ou non). Réussir devant deux cartes dont l'une est la bonne ne rapproche pas de l'acquis
  (`SkillState.after(byChance)`, décidé dans `Player.practised`) : cela ramène seulement à trois cartes. Ne jamais remettre un nombre de cartes fixe dans un jeu. Quand une carte s'en va, celle que l'enfant n'a pas encore essayée reste.
- **Reprendre ce qui a été montré** : trois écrans plus loin, avec une autre question (`ExerciseSessionState.spares`) ; s'il n'y a plus trois écrans, à la séance suivante. En petite section, cette reprise vient en deuxième, jamais pour ouvrir la séance (`SkillBook.toResume`), et pas après deux échecs de suite.
- Les `id` de `Skill` et l'ordre de `Difficulty` sont enregistrés chez les familles : ne jamais les changer. Rien de cela ne se montre à l'enfant.
- **Un savoir-faire = une entrée de `Skill`** (domaine, première classe `from`, dernière classe `until` pour un geste que la suite remplace, geste ou non), une leçon dans `Looks.kt`, un jeu dans un fichier `…Games.kt`, une ligne dans
  `docs/programme-officiel.md` avec la page du programme (`ProgrammeOfficielTest`). `ToutesLesLeconsTest` et `SavoirFaireTest` échouent s'il manque la leçon ou le jeu, si une classe dépasse ses limites ou si deux réponses sont justes ;
  `SavoirFaireScreenshotsTest` dessine chacun sur petit téléphone, téléphone couché et tablette.
- **Séance guidée** (`SessionPlan.course`, `SkillChoice`, `EnseignantTest`) : elle suit ce que ferait un enseignant particulier, demande de l'auteur (0.41.0). Dans l'ordre : ce que l'enfant connaît (une lettre), ce dont il a le plus besoin,
  la nouveauté avec sa leçon, un tour de chaque domaine, d'autres reprises, puis la nouveauté une seconde fois, jamais deux jeux du même savoir-faire à la suite. Aucune place n'est réservée à ce qui est su : l'oreille prend le savoir-faire qui en a le plus besoin,
  et la syllabe ou le mot du CP ne gardent qu'un jeu quand ils se lisent bien, puis plus aucun après deux dans la journée (`READINGS_A_DAY`, 0.74.0 : ils revenaient 120 fois par mois, contre 14 pour les autres leçons). `missing` garantit le monde (sauf si autre chose presse) et, en petite section, un jeu de mains.
- **Sans redite** (`Exercise.asks`, `SoFar`, `SansRediteTest`) : l'auteur a trouvé des leçons « très répétitives » (la France posait quatre questions pour douze jeux). Une séance ne pose jamais deux fois la même question, comptines, jours et mois exceptés, qui se redisent une fois. `asks` est ce qui identifie une question ;
  `SkillGames.unasked` cherche d'abord des mots nouveaux, puis les mêmes mots sur une autre image, et rend `null` quand la leçon n'a plus rien. D'un jour à l'autre, `GameSetup.deck(skill, …)` et `draw` font tourner les questions dans un ordre fixe, à partir du nombre de jeux déjà faits (`ProgressDao.countGames`) :
  ne jamais tirer une question avec `random`. `deck(cards)` ne sert qu'au décor.
- **Dix séances le même jour** (0.50.0, `SansRediteTest`) : un vrai enfant en fait huit en dix minutes, et les délais se comptent en jours. Le même jour, `SkillBook.byNeed` départage donc par le temps écoulé depuis le dernier jeu, qui compte double pour ce qui n'est pas acquis ;
  un tour de domaine où rien n'attend laisse sa place (`SessionPlan.play`) ; `LatelyAsked`, gardé par `SessionOpening`, évite les questions des séances d'avant ; une fois Klémo fermé, il en reste 25 en petite section, 80 en moyenne section, 300 ensuite (`klemo_lately_asked`, 0.55.0), sous forme d'empreintes ; en petite section, l'album, la comptine, le tambour, les bruits et le wagon peuvent revenir tels quels une séance sur deux ; quand plus rien ne presse, `SkillChoice.next` tire au sort parmi les cinq qui attendent depuis le plus longtemps, sinon les jeux se suivent dans le même ordre à chaque tour, et une comptine (`RECITED`) ne se redit pas le même jour (0.67.0) ; quand tous les savoir-faire connus ont servi, chacun revient à son tour (`SoFar.byTurn`) ; trois lettres alternent (`StepGenerator.waiting`), et la séance ne s'ouvre plus par une lettre
  quand toutes ont eu leur tour (`LessonGames.isWaiting`). La syllabe et le mot du CP passent en revue leur leçon (`LessonGames.syllable`, `word`), et `Lessons.nearby` ouvre celles dont l'enfant a travaillé chaque lettre. Seuls la syllabe et le mot reviennent à chaque séance de CP : lire est son travail de tous les jours.
- **Leçon choisie par les parents** (`SessionPlan.programme`) : seule, elle prend la moitié de la séance, guère plus (six jeux au plus) ; ce que l'enfant connaît déjà fait le reste, d'abord dans le même domaine ; et il prend plus de la moitié de la séance quand tout a déjà été réussi le jour même. L'explication ne se redit pas après une réussite du jour. Une leçon a au moins dix choses différentes à demander en petite et en moyenne section, quelle que soit la façon dont elle les tire, et une liste au moins six ensuite (`SansRediteTest.everyLessonHasTenThingsToAsk`, `everyListOfQuestionsLastsASession`, 0.68.0). Trois exceptions, qui ne peuvent pas en avoir autant : le prénom, les lettres et le chemin.
- **Ce qui revient** (`SkillBook.need`, `byNeed`) : un seul ordre, `Need`. `RECALL` (la leçon de la dernière fois), `STRUGGLING` (ce qui bloque, sa marche d'en dessous d'abord), `WAVERING` (un acquis raté la dernière fois), `LEARNING`, `UNSEEN` (ce que la classe suppose connu,
  `SchoolLevel.familiar`), `UPKEEP`, `RESTED`. À besoin égal, le plus en retard sur son délai (`SkillState.restDays`) : 1 jour, 3 quand la leçon tient ou n'avance pas après huit jeux, puis `SpacedReview.INTERVAL_DAYS` (3, 7, 14, 30, 60 jours) une fois acquise.
- **Une nouveauté** (`SkillChoice.novelty`, `hasRoom`, `SuiviTest`) : seulement si moins de trois leçons sont en cours en petite section, six ensuite (`mostOpen` ; quatre jusqu'à la 0.73), et si 7 des 10 derniers jeux ont réussi du premier coup. À 9 sur 10 (`SkillBook.isThriving`, 0.68.0), deux leçons de plus peuvent être ouvertes. Une leçon « tient » (`holds`) après deux jours réussis : elle laisse sa place,
  et ce qui s'appuie sur elle (`buildsOn`) peut s'ouvrir. Une deuxième nouveauté dans la séance quand rien n'attend. Ce qui était acquis dans une classe d'avant (`acquiredBefore`) n'est pas réexpliqué.
- **Adouci quand il peine** (`SkillBook.isSoftened`, 0.68.0) : sous 7 réussites sur 10, une leçon où rien n'est encore gagné se joue un cran plus facile. La difficulté enregistrée ne bouge pas, et réussir un jeu adouci ne prouve rien : `SkillState.after(exercise, level, outcome, …)` le compte comme une chance. **Cette fonction est la seule façon de retenir un résultat**, dans l'application, les tests et le simulateur : un test qui appelait l'autre n'avait pas vu le défaut qui suit.
- **Lire avec la flèche verte** (`lessonToReview`, `LessonPath`, 0.68.0) : une leçon de syllabes ou de mots reste douce (deux cartes, Léo lit avec l'enfant) tant qu'une de ses cartes n'a pas été réussie du premier coup deux jours différents, d'après le journal (`daysAlone`). Avant, la flèche verte ne notait jamais une leçon comme faite : `SYLLABLE` et `WORD` ne pouvaient pas être acquis, et la suite du CP attendait. Ne pas appeler `finishLesson` pour cela : la porte « Syllabes » croirait les pages déjà vues. Au CP, le jeu de la lettre ouvre aussi la séance tant que `LETTER` est à travailler ou à revoir : il ne suivait que les lettres en attente, que la lecture des syllabes fait sans cesse patienter (`EnseignantTest.everythingCanBeAcquiredWithTheGreenArrowAlone`, huit enfants par classe).
- **Acquis** (`SkillState.isAcquired`, `AdaptationTest`) : trois réussites de suite à `HARD`, et du premier coup sur trois jours différents (`successDays`). Un faux pas, aide ou réponse montrée, ne l'enlève pas mais ramène la vérification au lendemain ; quatre sur les huit derniers jeux (`MISSES_TO_LOSE`, 0.74.0) remettent le compte à zéro. Avec deux de suite, chaque enfant simulé perdait 23 acquis par mois, qu'il savait encore plus de huit fois sur dix.
- **Solide** (`SkillState.isSolid`) : acquis, encore réussi du premier coup sept jours plus tard, et pas raté deux fois de suite depuis (0.74.0 ; avant, un seul faux pas le défaisait, et même l'enfant qui savait tout n'était presque jamais prêt). `adviceFor` ne propose la classe suivante que si **tous** les savoir-faire jugés sont solides et tous les gestes pratiqués. L'auteur l'a exigé : « l'enfant doit avoir acquis solidement
  toutes les compétences avant une telle proposition ». Ne pas assouplir davantage : il a accepté la 0.74.0 en sachant ce qu'elle change. Revenir à la classe d'avant demande d'avoir vu le tiers de la classe.
- **Confusions** (`List<GameTrace>.confusions`) : ce que l'enfant prend l'un pour l'autre n'est pas proposé ensemble (`GameSetup.pick`, `LessonGames.isConfusable`), sauf à `HARD`, où c'est au contraire ce qu'on lui fait distinguer.
- **Ce que la simulation dit, et ne dit pas** : des enfants simulés, qui oublient, sur 150 jours et avec le vrai générateur. L'enfant « moyen » qui joue une fois par jour sait à la fin 26 % du programme de moyenne section au lieu de 17 %, 19 au lieu de 9 en grande section, 20 au lieu de 6 au CP, 47 au lieu de 43 en petite section.
  La leçon nouvelle est revue à la séance suivante dans 82 à 100 % des cas, au lieu de 4 à 21 %. Le prix : à ce rythme, il n'a vu que les trois quarts du programme de grande section et du CP, au lieu de presque tout. L'oubli simulé est sévère, et les seuils (7 jours, 3 ou 4 leçons, 7 sur 10) sont nos choix : ces chiffres
  comparent deux règles, ils ne prédisent pas ce qu'un enfant retiendra.
- **Changer une règle de choix ou de difficulté** : l'essayer d'abord dans le simulateur (`scripts/simulateur/README.md`), vingt et un caractères d'enfants par classe, un mois ou une année, avant et après. Ce qu'un million de parties a montré, et les essais écartés ce jour-là, y sont aussi. Essayé et **écarté** : mettre la carte des niveaux dans l'application, choisir les leçons au repos avec elle, commencer au plus difficile, tirer la nouveauté dans tous les domaines à la fois, adoucir d'après elle un enfant qui ne peine pas.
- **Journal des jeux** (`Journal.kt`, table `played_games`, `BilanTest`) : une ligne par exercice qui quitte l'écran, écrite par `Player.leaves`. Il garde les 20 000 derniers jeux (`MOST_GAMES`), comptés et non datés : une date mal réglée effacerait tout. `Exercise.item` nomme ce qu'il fallait reconnaître ; il reste nul quand le nom tromperait
  (« Quel animal vole ? »). `hesitationsOf` en tire ce qui fait hésiter, et `GameSetup.draw` le redemande une fois sur deux. Un nouveau jeu à reconnaissance passe par `draw` et s'ajoute à `NAMED`.
- **Jours et dates** (`SpacedReview.dayOf`, `JoursDeReussiteTest`) : un jour se compte toujours à l'heure de l'appareil, jamais par `ms / DAY_MS`. Un dernier jeu ou un dernier jour « à venir » vient d'une date corrigée depuis : il vaut aujourd'hui, et ne bloque rien.
- **Étape suivante** : elle ne s'ouvre qu'au moment où le dernier son est acquis (`Player.openNextStep`), ou en changeant de classe (`ParentViewModel.changeLevel`). Ailleurs, l'étape choisie par les parents tient.
- **Répit** (`SessionEngine.advance`) : après deux jeux où il a fallu aider, un geste ou un savoir-faire acquis passe devant avec sa leçon ; sinon le jeu suivant est allégé, et le réussir ne compte pas (`easedId`).
- **Tableau de bord** (`ChildReport.kt`, `Cockpit.kt`, `SkillSheet.kt`, `CockpitScreenshotsTest`) : `reportOf` est pur et ne compare l'enfant qu'à lui-même. `ParentViewModel.report` est à part de `state`, que l'accueil de l'enfant suit aussi. Un état se lit toujours
  à sa couleur, à son signe et à son mot (vert, bleu, orange : palette vérifiée pour les daltoniens). Des nombres, jamais de note ni de pourcentage ; les gestes ne sont pas jugés ; l'enfant n'en voit rien.
- **Progrès et axes d'amélioration** (0.72.0, `Progress.kt`, `ProgresTest`, `docs/indicateurs-du-suivi.md`) : chaque indicateur y a sa source, son calcul et sa limite. `changeOf` ne dit qu'un changement par compétence, et seulement après trois réussites sur deux jours. `Step` : les cinq étapes d'une compétence, lues dans `SkillState` ;
  `DomainReport.position` : les trois mots de l'école, sur ce qui a été travaillé. Un nombre de réussites ne s'affiche jamais sans ce qu'il veut dire (`challenge`). Rien de nouveau n'est enregistré. Un nouvel indicateur s'ajoute au document avant l'écran, et en remplace un autre : la page est déjà longue.
- **« Aujourd'hui »** (`TodayCard`, 0.53.0) : en tête du suivi. Un moment de jeu s'arrête après dix minutes sans jouer (`momentsOf`) ; les pauses levées (`KlemoSettings.pausesLifted`) restent sur l'appareil, une semaine.
- **Idées à la maison** (`HomeIdea`, 0.53.0) : une par moment de la journée (`Skill.homePlace`) ; une vraie confusion remplace l'idée habituelle de sa compétence, dans la page, la fiche et le bilan envoyé.
- **Suivi en phrases** (`SkillGuides.kt`, `ReportWords.kt`, `ExplicationsTest`) : tout nouveau `Skill` doit avoir son `guide` (ce qu'on apprend, à quoi cela sert, une idée à la maison), sinon le code ne compile pas. `Skill.goalIn` et `Domain.goalIn` donnent le repère de la classe, `SchoolLevel.unseen` ce que les parents
  observent eux-mêmes, d'après les fiches du ministère. `nextStep` dit ce qui reste à travailler, d'abord la confusion ou l'hésitation. Ces phrases se passent de « il » et d'« elle », et ne disent jamais « de » ou « que » devant le prénom (« de Anna »). `bilanText` est le même bilan en texte, envoyé par le partage d'Android.
- **Conseils** (`Guidance.kt`, `GuidanceCards.kt`) : `adviceFor` donne un conseil au plus, que seuls les parents appliquent, avec les bases pas encore acquises (`Focus.bases`). `Focus` s'affiche dans la carte « Ce qui se travaille en ce moment », les autres dans leur propre carte. Le cadenas le signale une fois par sorte de conseil (`adviceSeen`).
- **La main de l'enfant** (`ui/Handed.kt`, `MainGaucheTest`) : `ChildProfile.leftHanded`, droitier d'office, choisi par les parents seulement ; `KlemoRoot` le donne à tous les écrans de l'enfant par `LocalLeftHanded`.
  Une ligne « ce qu'on regarde, ce qu'on touche » s'écrit toujours dans cet ordre, avec `forHand(...)` autour de son arrangement : elle se retourne pour un gaucher. `Tabletop` a son propre côté. **Jamais** `forHand` sur ce qui se lit
  (lettres, mots, nombres, réponses entre elles, pages, flèches, le mot et ses images à relier), ni sur le trait à repasser ou le modèle à recopier : à droite, il inciterait un gaucher à commencer par la droite
  ([Éduscol, « Les enfants gauchers », 2015](https://eduscol.education.fr/document/13567/download)). Seul le petit rappel de la lettre, qu'on regarde sans le suivre, va dans le coin que la main ne cache pas.
  Le retour reste en haut à gauche pour tout le monde (0.54.0). Les écrans des parents ne changent pas.
- **Confort de lecture** (`ui/Comfort.kt`, `ConfortEcranTest`, 0.54.0), par enfant, éteint d'office : lettres et mots espacés (`letterSpacing`, jamais en cursive), 300 ms de silence en plus entre les phrases (`Voice.breathMs`, jamais entre les syllabes d'un mot), et rien qui bouge
  pour faire joli (`rememberDecorEnabled`). Tout nouveau mouvement décoratif passe par `rememberDecorEnabled` ; ce qui montre un geste ou une réponse garde `rememberAnimationsEnabled`.
- **Porte des parents** (`ParentGate.kt`, `ParentGateDialog.kt`, `ParentGateTest`) : « Tapez quarante-deux », deux touches, jamais dit à voix haute. Un seul essai de plus après une erreur, puis Léo dit que c'est pour les grands ;
  elle se referme après 20 s sans rien toucher, pour qu'un enfant n'y reste pas bloqué. Après deux nombres faux, même en plusieurs fois, la question suivante a trois chiffres jusqu'à une bonne réponse (`ParentGate.first`, 0.71.0) :
  au hasard, un enfant qui insiste vingt fois passait plus d'une fois sur trois ; il lui reste moins d'une chance sur dix. Ce qui ne se rattrape pas, « Sans limite » et « Laisser rejouer maintenant » demandent un nombre à trois chiffres (`AdultCheck`, `longCodes`).
- **Supprimer un enfant** (`ProfilsSupprimesTest`, `ProfilsSupprimesEcranTest`) : il est seulement caché (`ChildProfile.deletedAt`) et attend 30 jours dans « Profils supprimés ». `ProfileRepository.profiles` ne donne jamais que les enfants présents.
  L'effacer pour de bon ne se peut que de là, derrière le nombre à trois chiffres. Entre appareils : [`synchronisation.md`](synchronisation.md).
- **Temps de jeu** (`PlayTime.kt`, `feature/rest/`, `TempsDeJeuTest`) : compté par profil et gardé dans son propre fichier (`klemo_play_times`), seulement quand l'enfant joue. Un jeu ou une leçon commencés ne s'interrompent jamais ; `PlayTimeViewModel` décide entre deux.
  Toute nouvelle destination de l'enfant doit déclarer sa `PlayPlace` dans `KlemoRoot`, à chaque ouverture (`sessionNonce`). La pause ne promet rien et ne sonne pas quand elle finit.
  Le choix parmi toutes les leçons est un `LESSON_MENU` : on s'y arrête comme sur l'accueil. Une leçon et les jeux qui la suivent sont `GAME` : **jamais coupés, même très en retard** (demande de l'auteur ; le plan d'action de décembre 2026 proposait l'inverse).
  - **Les durées suivent la classe** (`SchoolLevel.advisedPlay`, 0.55.0) tant que les parents n'ont rien choisi : 10 min de jeu, 3 h de pause, 20 min par jour en petite section ; 12 min, 1 h 30, 20 min en moyenne section ;
    12 min, 1 h, 20 min en grande section ; 15 min, 1 h, 25 min au CP. Elles viennent du plan d'action, pas d'un texte officiel. Des parents qui avaient choisi leurs durées les gardent, sans limite par jour (`KlemoSettings.playRuleOf`).
  - **Le total de la journée** (`PlayTime.todayMs`) repart à six heures du matin, se partage entre les appareils (`SharedChild.TODAY`), et une pause levée par les parents le remet à zéro.
    S'il reste moins de cinq minutes, Léo dort jusqu'au lendemain : il ne se réveille pas pour se recoucher.
  - **« C'est le dernier jeu »** s'annonce à 90 secondes de la fin en petite et en moyenne section, à deux minutes ensuite.
- **Une séance dure ce que les parents lisent** (`SessionLength`, `DureeDesSeancesTest`, 0.55.0) : environ 3 minutes en petite et en moyenne section (14 jeux), 4 ou 6 minutes ensuite (16 ou 26). Le test met bout à bout les
  phrases enregistrées et un temps de réponse tiré du premier historique réel. Le plan d'action espérait 3 à 6 minutes avec moins de jeux : un jeu ne dure qu'une douzaine de secondes. Changer la voix ou les phrases peut déplacer la durée ; le test le dira.
- **Espace parents refermé** (`ParentDoor.kt`, `RetourDansKlemoTest`) : la question revient dès que l'écran s'est éteint, ou après 30 s dans une autre application. Ce que Klémo ouvre lui-même laisse dix minutes : tout passe par `KlemoActivity.startActivityForResult`, donc lancer
  un écran d'Android depuis le contexte de l'activité, jamais depuis `applicationContext`.
- **Écran redessiné** (`opening` dans `StepSessionViewModel.startSession` et `LessonViewModel.open`) : si Android recrée l'activité, la séance et la leçon continuent.
- **L'icône qui dort** (`feature/rest/LauncherIcon.kt`, `IconeQuiDortTest`) : deux `activity-alias` vers `KlemoActivity`, un seul allumé. **Ne jamais renommer `.MainActivity` ni `.SleepingLeo`** : les raccourcis des familles y sont attachés (`.MainActivity` était l'activité elle-même
  jusqu'à la 0.25.0). Android ferme la tâche lancée par une entrée qu'on éteint : l'échange se fait seulement une fois Klémo quitté, et pas avec un jeu, une page ou l'Espace parents ouverts (`busy`). Sans `DONT_KILL_APP`, exprès : avec, l'écran d'accueil n'est prévenu que dix
  secondes plus tard. L'alarme de fin est à dix minutes près, faute de l'autorisation des réveille-matin. Les écrans d'accueil tirés d'Android (Pixel, LineageOS, Lawnchair) retirent un raccourci dont l'entrée est éteinte : réglage éteint d'office chez eux (`DROPPING_HOMES`).
- **Programme personnalisé** (`CustomProgramme` dans `Prefs.kt`) : il ne change que le bouton « Jouer », ne propose que les savoir-faire de la classe et des classes d'avant,
  et, vide, laisse le programme de la classe. Il est compris dans la sauvegarde.
- **Questions à images** (`Quiz.kt`, `LanguageQuizzes.kt`, `SpaceTimeQuizzes.kt`, `WorldQuizzes.kt`) : une question, une bonne réponse, une phrase qui l'explique, un ou deux pièges, et la première classe où elle se pose (`from`). Trois questions au moins par savoir-faire et par classe
  (`LeconsDuProgrammeTest`). En petite et moyenne section, une phrase courte et jamais « n'est pas » : le cône, les empreintes et l'intrus attendent la grande section. Les calculs, la monnaie, l'heure et les mesures sont fabriqués par `SchoolNumbers.kt` et `TimeGames.kt`, les phrases du CP par `ReadingGames.kt`.
- **Dessins** (`Sketch.kt`, `ui/Drawings.kt`, `ui/SignArt.kt`, `ui/SchoolArt.kt`, `ui/WorldArt.kt`) : ce qui n'a pas de photo a une image modelée en 3D (`Face.image`) ou, s'il se compte, se mesure ou se lit, se dessine avec la feuille `Square`.
  Un dessin montre une seule chose, entière, de la couleur qu'elle a en vrai, et se reconnaît à la taille d'une carte sur un petit téléphone. `DessinsTest` les dessine tous sur six planches et vérifie qu'aucun n'est vide ni pareil à un autre.
- **Le gobelet** (`HandGames.cup`, `Board.Cup`) : en petite section, « décomposer » commence par des billes que l'enfant cache lui-même, puis il dit « J'ai fini » comme pour l'assiette (0.67.0). Ce geste ne fait que préparer : il n'est pas noté (`Exercise.Arrange.skill`) ; la question qui suit
  porte sur les mêmes billes (`SkillGames.played`), et c'est elle qui compte. Une chose longue à comparer est un `LongThing` ; ce qui part quand chaque siège est pris, un `Ride`.
- Les activités physiques et artistiques, les solides à prendre en main, la langue parlée par l'enfant et la cursive à écrire restent hors de l'écran, avec des idées pour les parents (`OFF_SCREEN`).
- **L'accueil n'a qu'une chose à toucher : la flèche verte** (`HeroStage`, `HeroPlayButton`, demande de l'auteur). Ne rien ajouter à cette page. Les activités sont sur l'autre page (`ChildHomeScreen` : un `HorizontalPager` qui tourne en rond, si bien que
  les deux sens marchent) ; `ChildHomeState.atGames` s'en souvient tant que l'enfant joue, puis Klémo se rouvre toujours sur la flèche. Un petit doigt qui glisse en appuyant reste un appui (`ChildZone`, `AccueilTest`).
- **Chaque activité a sa carte, une seule touche l'ouvre** (`HomeDoors`, `AccueilTest`) : cinq cartes en petite section, six en moyenne, sept en grande section et au CP, toujours dans le même ordre, l'imagier en dernier. Jamais de page
  où il n'y a qu'à choisir une autre page (les étagères des lettres et des nombres ont été retirées pour cela), jamais deux cartes de la même couleur dans une classe, jamais de défilement. Un nouveau contenu entre dans la séance guidée ou dans une
  activité qui existe déjà ; sept cartes sont un maximum.
- **Deux touches au plus** pour ce qui se trouve dans une activité : une famille de l'imagier, le jeu des lettres ou du monde (bouton vert en haut), le choix parmi les 26 lettres. Un seul retour ramène de l'activité à l'accueil.
- **Une lettre, une page** (`LetterPage`) : on l'écoute, on la regarde et on la suit du doigt au même endroit, dès que Léo l'a nommée. En petite section, elle ne se trace pas encore (`ChildHomeState.writes`).
- **Ce que l'enfant touche est ce qui bouge**, jamais un autre objet pareil (`JeuxDeMainsEcranTest`, `usedTileIndices`). « Donne-moi » est un plateau comme les autres (`Board.Plate`), où un appui suffit.
- **Un jeu ne se gagne jamais en tapant jusqu'à ce que ça marche** (demande de l'auteur, 0.67.0) : dès qu'il faut un nombre juste, c'est à l'enfant de s'arrêter.
  Au tambour (`Drumming.kt`, `SessionEngine.beat` et `drumRests`), Léo conclut 900 ms après le dernier coup ; un coup de trop ou une rafale (moins de 250 ms entre deux coups) efface tout, et Léo refait le mot ; la troisième fois, il montre. S'il manque des coups, il attend. Le train de la comptine n'avance que quand la voix a fini. Le wagon fait exception : ses sièges se voient, et les remplir un à un est l'exercice.
- **Savoir s'arrêter** (`Board.isHandedOver`, `Board.counted`, `SessionEngine.handOver`, 0.51.0) : l'assiette et le gobelet se rendent quand l'enfant le décide. L'assiette a deux places de trop et rien ne dit que le compte y est ; ce qu'on y a mis se reprend. Seule la flèche verte la donne, jamais Léo, qu'on touche pour réentendre la consigne.
  Elle n'est là que s'il y a quelque chose à donner, et sa place est gardée d'avance. Le programme demande de « constituer une collection », donc de s'arrêter soi-même : ne pas remettre d'arrêt automatique.
- **La boîte à jouets** (`HandGames.skillsOf`) : huit savoir-faire en petite section, dix ensuite, tous vérifiés par `JeuxDeMainsTest` contre les limites de la classe. Dans les autres séances, un savoir-faire de cette liste se joue
  avec les mains la première fois, puis une fois sur deux (trois sur quatre en petite section) ; les cartes à choisir prennent le reste.
- **Tout ce que l'enfant lit seul est déchiffrable** (`Reading`, `DecodabiliteTest`, 0.57.0) : syllabes, mots, morceaux et phrases n'ont que des graphèmes et des lettres muettes appris. Le seul mot qui échappe à la règle est lu par Léo (`readAloud` : première fois, aisance faible, ou après une
  erreur) ; ne jamais s'en servir pour faire passer un mot trop difficile. Deux consonnes de suite (« bra ») attendent l'étape 5 (`BLEND_STEP`).
- **Le cahier de sons de la classe** (`ClassSounds`, `ClassSoundsFold`, `CahierDeSonsTest`) remplace les étapes quand il est coché et qu'il y a de quoi jouer (`Reading.of`). Quatre garde-fous : ensemble exact, sons confusables jamais opposés, minimum pour jouer avec le compte des mots lisibles, retour à l'étape d'une touche.
- **Une syllabe à glisser ne se dit jamais avant le geste** (`Exercise.SyllableSlideBlend`, 0.58.0) : la dire, ce serait lire à la place de l'enfant. Ce geste ne revient dans « Jouer » que si la syllabe résiste encore.
- **Les sons proches** (`CONFUSABLE_PAIRS`, `areClose`) ne s'opposent dans un jeu de lettres que lorsque l'enfant est très à l'aise (`HARD`). À l'oreille, `MINIMAL_PAIRS` les oppose dans de vrais mots : seulement des images que l'on nomme sans hésiter.
- **Une finale muette ne se dit jamais seule** (`WordEntry.endsSilent`, `WordTileAudio.piece`) : « ba, nane », et les deux morceaux s'éclairent. Un mot dont il ne reste qu'un morceau à dire se dit en entier.
- Le ministère déconseille les écrans de 3 à 6 ans sauf usage exceptionnel avec un adulte : ne jamais ajouter de récompense, de rappel ou d'enchaînement qui pousse à jouer plus.
  Klémo doit plaire par ce qu'on y fait : les tours de Léo et les bulles de fin de séance sont toujours les mêmes, ne se gagnent pas et ne se comptent pas.
- **La flèche verte est un pouf en peluche rempli d'eau** (`PlushArrow.kt`, `WaterBed.kt`, demandes de l'auteur, 0.69.0 à 0.71.0). **Rien n'y bouge sans cause physique** : le doigt, là où il se pose, et la gravité lue sur l'accéléromètre. La brise de la 0.69 (des ondulations calculées au sinus) a été jugée « bizarre et non naturelle », le pouf qui s'enfonçait tout seul aussi : ne remettre ni l'une ni l'autre. Au repos, l'image est fixe et rien ne se redessine.
  **L'eau** : une cuve ronde fermée par une toile. Son mouvement est la somme de 43 ondes simples (modes propres : fonctions de Bessel), chacune un pendule amorti dont la cadence suit la relation de dispersion des vagues, avec la gravité, la tension de la toile et la raideur de la peluche. Le volume est conservé par construction. Le doigt impose sa place à la toile et ne peut que pousser. Sans la raideur, un appui au bord faisait un pli de papier ; avec une force constante au lieu d'une place, la toile remontait sous le doigt.
  **Coller à l'appareil** (0.70.1) : le coussin fait 18 cm et non 60, donc l'eau bat deux fois par seconde et suit la main ; les trois axes comptent (de côté l'eau penche, vers le fond le coussin s'aplatit ou s'étire, `squash`) ; la peluche glisse avec l'eau (`glide`) au lieu de seulement monter et descendre ; toutes les mesures du capteur servent, cent par seconde. L'eau résiste de plus en plus en approchant du fond, et une eau rapide freine plus. Un durcissement sans limite de la toile faisait diverger le calcul : garder `TIGHTEST` et `HARDEST`, et `shakingItHardDoesNotBreakIt`.
  **À plat dans la main** : l'eau est au repos quand l'appareil est couché en arrière comme d'habitude, 41° au-dessus de l'horizontale pour un téléphone (Soltani et autres, 2018, quarante personnes assises ; 30° en marchant). C'est un repère **fixe**, demande de l'auteur : la 0.70.0 s'habituait à la main en vingt secondes, et l'eau revenait à plat alors que l'appareil penchait encore. **Une tablette n'a pas d'angle habituel** (0.73.1, `Level` dans `WaterBed.kt`) : à plat sur une table ou presque droite dans un étui, un repère fixe de 35° amassait l'eau d'un côté, et le pouf n'avait plus un angle naturel avec son sol. Son repère est l'inclinaison où elle est **posée** : mesurée à l'ouverture, puis seulement quand elle ne change plus de deux degrés pendant une seconde et demie. Tant qu'on la penche ou qu'on la balance, l'eau suit ; et de gauche à droite, le repère reste fixe.
  **L'accéléromètre** : aucune autorisation, écouté seulement quand la flèche est à l'écran et les animations permises, rien n'est retenu. À l'ouverture, l'eau est déjà posée là où elle doit être.
  **Ce que la main sent** (`Feedback.cushionDown`, `cushionUp`, `slosh`, 0.71.0) : un choc sourd quand le pouf s'enfonce, une touche légère quand il remonte, et une touche grave chaque fois que l'eau arrive au bout de sa course (`WaterBed.takeKnock`), d'autant plus forte
  qu'elle avait d'élan, toujours moins que l'appui. Rien quand on tient l'appareil, qu'on marche ou qu'on le penche doucement. Règles d'Android : des touches nettes plutôt qu'un bourdonnement, très discrètes si elles se répètent ; un moteur trop simple ne marque que les grands coups.
  L'accéléromètre n'est pas écouté pendant une vibration : l'eau répondrait à ses propres coups. Le réglage « Vibrations » des parents coupe tout.
  **L'image** : une seule (`plush.webp`), posée sur un filet de 48 cases que l'eau déplace et rééclaire. `plush_shape.bin`, écrit par `fleche.py`, dit quel point du pouf on voit à chaque nœud et vers où la toile y gonfle. Ces directions sont très lissées : sinon l'image se replie sur elle-même aux coutures (`itsPictureNeverFoldsOverItself`). Image et forme se refont ensemble, jamais l'une sans l'autre, et avec le même angle de vue (`SEEN` dans `fleche.py`, `VIEW` dans `WaterBed.kt`).
  **Posé dans l'herbe** (0.73.1, demande de l'auteur : il « flottait dans l'air » sur tablette) : la prairie est vue sous 25° à côté de Léo, sous 35° devant lui, alors que le pouf était dessiné vu sous 58°, devant les arbres. Il est maintenant vu sous 43° (plus couché, sa flèche ne se lirait plus), éclairé comme le décor, et l'herbe du paysage passe devant son bord : les brins découpent l'image au lieu d'y être peints, et prennent ainsi la couleur de chaque saison. `HeroLayout` le garde dans la pente, plus bas que les pieds de Léo (`itLiesInTheGrassOnEveryScreen`). Dans le décor, rien d'assez haut pour dépasser ne pousse à sa place, à côté de Léo ni devant lui (`build` dans `decor.py`).
  **Vu d'aussi bas**, l'eau qui monte se voit plus que celle qui se creuse : le dessin en montre la moitié (`SINKS`, `SWELLS`), et le doigt pèse sur tout le coussin (`FINGER_WEIGHT`). Sinon, le pouf aurait l'air de gonfler quand on appuie (`itNeverSeemsToSwellUnderTheFinger`), et son image se replierait quand on secoue l'appareil. L'appui se voit tout de suite, sans attendre le dixième de seconde qu'Android laisse à un bouton ; le jeu s'ouvre une demi-seconde après la touche.
  **Netteté** : la flèche occupe 760 pixels sur un téléphone courant, 1 045 sur la tablette et 1 060 sur un écran très fin. L'image en fait 1 200 ; à 720, elle était floue. Un poil plus fin qu'un pixel est effacé par le débruitage du rendu, et un blanc trop éclairé n'a plus de relief : d'où des poils plus gros et moins nombreux, en petites mèches de tons voisins, à la racine crème. Écartés par l'auteur : une touche épaisse, un anneau, des ondes autour, Léo qui appuie.
  **Le jeu ne s'ouvre qu'une fois l'appui vu** (demande de l'auteur, 0.69.2) : c'est la touche (`tapped`) qui lance l'écrasement, pas l'appui du doigt. Dans une page qui défile, Android n'annonce une touche brève qu'au moment où le doigt se lève : le pouf n'avait pas le temps de bouger. Il va au fond, remonte, et `onClick` part quand il rebondit au plus haut (`PlushMotion.seenMs`), un peu plus d'une demi-seconde après la touche. Attendre qu'il soit revenu à sa place (trois quarts de seconde) a été jugé un peu trop long (0.69.3). Retaper ne recommence rien.
- **À part elle, rien n'appelle l'enfant** (0.51.0) : la main ne la montre qu'une fois (`HOME_HINT_MS`), « arrêter » et « continuer » ont la même taille (`LeaveSessionOverlay`). La musique de fin suit `Fanfare` ;
  recommencer ne se propose qu'au CP, à quatre minutes au moins de la pause (`ExerciseSessionState.canGoOn`).
- **À deux** (`PlayTimeViewModel.playTogether`, 0.52.0) : un parent à côté de l'enfant l'indique dans l'Espace parents, jamais dans l'écran de l'enfant. L'imagier, les petits livres et les jeux d'oreille au CP (`onShared`) ne comptent alors pas dans le temps de jeu et ne s'arrêtent pas ;
  tout le reste compte. Léo attend 30 secondes au lieu de 12 avant de répéter. Rappel discret à 20 minutes, puis toutes les 10. Rien n'est enregistré : quitter Klémo ou changer d'enfant y met fin.
- **Changer d'enfant est réservé aux parents** (demande de l'auteur, 0.71.0) : appui long sur `NameTag`, s'il y a plusieurs enfants, puis le même nombre à deux chiffres que l'Espace parents (`Gate.WHO_PLAYS` dans `KlemoRoot`), et seulement alors les portraits
  (`PlayTimeViewModel.askWhoPlays`, `WhoPlaysOverlay`), qui se referment seuls. La question dit combien de temps il reste à l'enfant : c'est quand Léo a sommeil qu'il réclame le profil de l'autre. Un enfant en pause est montré, mais ne se choisit pas.
- **La pause ne se contourne pas par un autre profil** (`RetourDansKlemoTest.anotherProfileDoesNotSkipThePause`, 0.71.0). Dans l'Espace parents, regarder la page d'un enfant (`ParentViewModel.watch`) ne change plus qui joue : avant, lire le suivi de l'un pendant la pause de l'autre réveillait Léo en partant.
  Une seule action change qui joue, « Passer au profil de… » (`playAs`) ; pendant une pause, elle demande trois chiffres (`takeOverCheck`), comme « Laisser rejouer maintenant ». Ne jamais ajouter d'autre appel à `setActiveProfileId`. L'aide au développement parle toujours de l'enfant qui joue.
  Ce que Klémo ne peut pas savoir : quel enfant tient l'appareil, une fois un profil ouvert.
- **Réglages de chaque enfant** (`ChildSettings`, 0.52.0) : écriture, voix, durées. `activeProfileFlow` donne déjà les réglages de l'enfant qui joue ; ailleurs, passer par `KlemoSettings.forChild`. Un nouveau réglage par enfant s'ajoute à `ChildSettings`, à `SettingName` et à `CHILD_SETTINGS` (synchronisation).
- **L'atelier des lettres** (`InkWorkshop.kt`, 0.52.0) : ce que l'enfant y écrit ne vit que dans `remember`, jamais `rememberSaveable`, et le fichier ne contient que des images de 28 points, la lettre et l'écriture.
- Léo écrit en capitales, puis en cursive à partir de la grande section, quelle que soit l'écriture choisie pour lire ; il lit aussi le script et la cursive de l'enfant, et montre alors les trois écritures.
- **Une lettre à l'envers se cherche d'abord dans un miroir** (`InkReader.guess`, 0.56.0) pour les quinze lettres qui ont un sens : sinon un « b » était accepté pour un « d ». Les rapports (1,5, et 1,2 pour b, d, p, q) sont mesurés par `evaluate.py`.
- Léo lit au plus tard 2,4 secondes après le dernier trait ; trois points de craie le disent dès 0,4 seconde, et toucher Léo le fait lire aussitôt, sur l'ardoise comme dans les exercices.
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
- **Léo, l'accueil, l'icône et les objets des exercices sont modelés en 3D** (`scripts/dessins/`, qui explique comment les refaire), puis affichés en images par `Renders.kt` : Léo, l'accueil et la flèche en peluche sont lus une seule fois, dès le démarrage, hors du fil de l'écran ; les 24 derniers dessins d'exercice restent en mémoire, et ceux de l'exercice suivant sont lus d'avance (`PreloadDrawings`). Les lettres s'écrivent toujours par-dessus, dans l'écriture de l'enfant.
- **Le paysage de l'accueil** (`HomeScenery.kt`) est à l'échelle de Léo, garde l'herbe sous ses pieds (`landscapeIn`) et suit `Outside` (saison, jour ou nuit) ; un test ou une capture lui donne toujours un `Outside` fixe.
- **Un contour signale un état**, jamais une décoration : vert = juste, orange = choisi ou à faire, pointillés = à remplir. `Modifier.card(ring = …)`, `Modifier.dashedSlot`.
- **Une case de réponse est un `AnswerKey`** (`ChoiceLayouts.kt`), dans son cadre `Rim` (`FramedKey.kt`) : bleu = à toi, pâle et enfoncé = Léo parle, orange = il la nomme, vert = trouvé. Le même bleu pour toutes les cases d'une question, sinon il soufflerait une réponse.
  La coche est un coin du cadre (« un petit cercle vert vole au bord de la case, c'est moche ») : rien ne se pose à cheval sur un bord. Une carte qui se regarde seulement reste sans cadre.
- Une touche répond en s'écrasant (`Modifier.squish`). Le blanc est réservé aux cartes, sur un fond coloré.
- Une photo posée sur une couleur reçoit `Picture(paper = couleur)` : les photos ont toutes un fond blanc pur, elles s'y fondent.
  Celles de la quille et du xylophone sont des images de synthèse (SDXL-Lightning, licence OpenRAIL++), faites hors ligne ; celles de l'escargot, de l'usine et du yaourt sont modelées en 3D (`scripts/dessins/objets_mots.py`). 320 × 320, WebP.
- Une carte de l'accueil montre ce qu'on trouve derrière, avec de vrais éléments de l'application ; `FitInside` l'ajuste d'un bloc à la place disponible, `FitEither` choisit d'abord entre une disposition couchée et une debout.
- Léo est assemblé dans `LeoDrawing.kt` (repère 240 × 240) à partir de douze calques ; les deux `ic_launcher_*foreground.webp` montrent la même peluche (`scripts/dessins/icone.py`). Les icônes monochromes d'Android 13 restent des tracés.

### Règles d'ergonomie 4–5 ans (à respecter pour tout nouvel écran enfant)
- Chaque écran enfant est placé dans `ChildZone` (`ui/ChildZone.kt`) : tolérance de glissement ×2,5 et taille de police plafonnée à 1,15.
- Aucune information uniquement écrite : une consigne est dite par Léo, et un geste nouveau est montré par `HandHint` (`ui/HandHint.kt`).
- Le vert est toujours « continuer » ; le bleu est secondaire (réécouter, revenir, recommencer).
- **Une page qui se tourne n'a que la flèche verte** (`NextButton`) ; revenir se fait en glissant le doigt. Elle s'ouvre quand Léo a nommé la page, ou après un délai de sécurité si Android ne dit jamais que la voix a fini.
- **Léo ne bégaie pas** (`voice/Echo.kt`, `RepetitionTest`) : toute touche qui fait parler passe par `Talk.again`. La même chose se dit trois fois au plus, puis Léo montre la suite, puis se tait jusqu'à huit secondes sans appui ; une phrase en cours n'est jamais relancée.
- Après une erreur, ce qui est juste reste en place ; aucune étape ne doit attendre un appui que l'enfant ne devinerait pas.
- Une seule chose à la fois : une page montre un élément à apprendre et quelques gros boutons ; les choix nombreux (26 lettres) restent derrière une touche.
- Apprendre avant d'interroger : un jeu de syllabes ou de mots suit toujours sa leçon et ne porte, la première fois, que sur ce qu'elle vient de montrer, avec 2 choix
  et sans piège (`LessonsTest`). Refaite, elle devient plus difficile, elle seule (`LessonPath`).
- Un texte destiné à l'adulte (nom d'une catégorie) peut s'ajouter à une image, en petit ; l'enfant ne doit jamais en avoir besoin.
- **Écouter d'abord** : une consigne, une relance ou une aide se dit avec `speakSequence(listen = true)` ; `StepUiState.listening` est alors vrai et aucune réponse n'est
  acceptée. À l'écran, `LocalAnswersOpen` et `Modifier.answer` mettent les réponses en retrait : tout nouvel exercice doit s'en servir. Un son déclenché par l'enfant
  (`playAside`) ne le fait jamais attendre et ne coupe jamais une consigne.
- **L'écoute se voit** (`GameLeo`, `VoiceWaves`, `EcouteVivanteTest`, 0.54.0) : des ondes partent de Léo tant qu'il faut l'écouter, il fait un petit bond quand c'est à l'enfant. Une carte touchée trop tôt bouge à peine : ni réponse, ni erreur, ni voix coupée. En petite section, les cartes s'ouvrent
  600 ms après la question (`LOOK_FIRST_MS`), le temps de les regarder. Une image déjà nommée dans la séance ne l'est plus (`knowsPictures`).
- **Laisser réfléchir** (`Pace.pointing`) : à 7 secondes, une main montre Léo sans un bruit ; à 12 secondes seulement, il redit sa question (25 et 30 à deux). La main ne montre jamais une réponse.
- **Répondre sans attendre** (`KlemoSettings.isFast`, 0.54.0) : réglage des parents, éteint d'office, à partir de la grande section, retiré par le confort de lecture. Il ne vaut que pour un jeu à cartes déjà réussi et sans faux pas ; une nouveauté, une leçon ou une aide s'écoutent toujours en entier.
- Les appuis en trop sont ignorés : `MISTAKE_LOCK_MS`, `NEW_EXERCISE_LOCK_MS` (`Pace.lock`).
- **Poser une pièce** (`Tabletop`, `ArrangeLayout`) : on la glisse, ou on la touche puis on touche sa place ; la tolérance du doigt est celle de `ChildZone`, et une boîte attire ce qu'on lâche juste à côté ; lâchée ailleurs, elle revient sans que ce soit une erreur. Un seul doigt la tient, une case mesure au moins 48 dp.
- Rien de ce qui est réservé aux parents ne s'ouvre par un appui court. Changer de profil, comme entrer dans l'Espace parents, demande toujours un nombre.
- **Léo joue sur l'accueil et en fin de séance** (`PlayfulLeo`) ; pendant un exercice, le toucher redit la consigne.
- `HandHint`, `ConfettiBurst`, `PlayfulLeo` et `BubblePlay` respectent le réglage Android « Supprimer les animations ».
- Les tests `PetitsGestesEcranTest` et `PetitsGestesViewModelTest` rejouent ces gestes maladroits : les compléter avec chaque nouveau geste.

### Où se trouve quoi
Paquet racine : `app/src/main/java/com/ivanherboch/klemo/`

- `KlemoApp.kt` — `AppContainer` (une instance de chaque service) et `KlemoViewModels.Factory`.
- `KlemoActivity.kt` — prépare la fenêtre (bord à bord, touches de volume, taille d'écran), puis appelle `KlemoRoot`.
- `KlemoRoot.kt` — aiguillage : premier lancement, zone enfant (accueil, abécédaire, leçons, ardoise, imagier, séance), espaces des parents
  derrière la question parentale ; barres Android, écran allumé, réglages des sons et vibrations.
- `content/` (pur Kotlin, aucune dépendance Android) :
  - `Progression.kt` (12 étapes, thèmes), `Reading.kt` (ce que l'enfant sait lire, à son étape ou avec le cahier de sa classe), `WordCatalog.kt` (151 mots, et 5 pour l'alphabet seulement), `PictureResources.kt` (photos), `AlphabetContent.kt` (A–Z), `ParentGate.kt`.
  - `Step1Content.kt`, `SyllableTables.kt`, `StepContent.kt` — syllabes vérifiées à la main et aperçus des cartes du menu ; `WordTileAudio.kt` — son de chaque tuile de mot.
  - `Lessons.kt` — leçons de syllabes et de mots des 12 étapes, écrites à la main (tables vérifiées par `LessonsTest`). Le numéro d'une leçon est son rang, plus `ROUND` (100) à chaque fois qu'elle a été faite.
    `LessonsBefore057.kt` — les tables d'avant, figées : elles traduisent les leçons finies avant la 0.57.
  - **Six étapes d'avant, douze d'aujourd'hui** : la base est passée en version 7 (`SIX_STEPS_TO_TWELVE`). Une sauvegarde et la synchronisation écrivent toujours l'étape sur six (`unlockedUpToStep`, `SharedChild.STEP`) pour les anciennes versions, et la vraie à côté (`readingStep`, `SharedChild.STAGE`).
  - `Exercise.kt` — `SessionMode` et les 22 types d'exercice. Chacun y dit tout ce qui le définit : savoir-faire, bonne réponse, tuiles, photos, nom dans le journal, version allégée. Un nouveau type
    s'écrit là ; le compilateur réclame ensuite ses phrases (`ExerciseSpeech.kt`) et son écran (`ExerciseBody`). `SessionEngine.kt` — moteur pur (3 essais, tuiles, fin de séance).
  - Une séance se compose en quatre temps : `StepGenerator.kt` (l'entrée, et le nombre de jeux), `SessionPlan.kt` (le déroulé de chaque activité, et de la séance du jour de chaque classe), `SkillChoice.kt` (quel
    savoir-faire : nouveau, à reprendre ou à revoir), `SkillGames.kt` (son jeu et sa leçon). `LessonGames.kt` — les jeux tirés des leçons de lecture.
  - `SchoolLevel.kt` — classe de l'enfant et lettres de son prénom ; `OralWords.kt` — mots des jeux d'oreille, par nombre de syllabes.
  - `Face.kt` — ce qu'une carte peut montrer (photo, objets, chiffre, forme, collier, scène, train, piste, chemin…).
  - Questions, un fichier par famille : `SpeechGames.kt`, `SoundGames.kt`, `LetterGames.kt`, `NumberGames.kt` (nombres, formes, tailles), `WorldGames.kt` (temps, espace, monde) ;
    `HandGames.kt` (boîte à jouets) avec `Boards.kt` (plateaux et pièces), `Noises.kt` (bruits), `Books.kt` (albums) ; `GameSetup.kt` — classe, difficulté et hasard communs à tous ; `Looks.kt` — la petite leçon de chaque savoir-faire.
  - `Skill.kt` — savoir-faire, difficulté, aisance et ce qui revient (`SkillState`, `Ease`, `SkillBook`) ; `Journal.kt` — les jeux joués et ce qui fait hésiter ; `ChildReport.kt` — le bilan ; `Guidance.kt` — le conseil aux parents ; `PlayTime.kt` — temps de jeu et pause (`PlayRule`, `PlayTime`).
  - `InkReader.kt` — réseau de neurones qui lit un tracé ; `MagicSlate.kt` — ce que Léo en dit (`SlateReading`), lettres du prénom à écrire.
  - `SpacedReview.kt` — révision espacée ; `LetterStrokes.kt` — tracés en capitales et chiffres de 1 à 9.
- `data/sync/` — les mêmes progrès sur tous les appareils d'une famille, par le Google Drive des parents : fichiers, règles et déclaration chez Google dans [`synchronisation.md`](synchronisation.md). Depuis la 0.73.0, tout suit, réglages de l'application, questions déjà posées, avis des bancs (`SharedReviews`) et historique (`GameHistory.meet`, `PicturePacks`) compris ; seuls l'enfant qui joue et l'icône endormie restent à chaque appareil.
- `data/` — `KlemoDatabase.kt` (Room v6 ; schémas dans `app/schemas/`, migrations automatiques testées par `KlemoDatabaseTest`), `Repositories.kt`, `ActiveProfile.kt` (profils + enfant qui joue + réglages, toujours cohérents),
  `GraphemeProgressMapping.kt`, `SkillProgressMapping.kt`, `Prefs.kt`, `UserBackup.kt`, `GameHistory.kt` (l'historique des jeux et les images des derniers, provisoire), `PastGame.kt` (un jeu relu, et ce qui cache le prénom), `AppUpdates.kt` (recherche et téléchargement de l'APK), `ApkInstaller.kt`.
- `voice/` — `Voice.kt` (interface), `Recordings.kt` (retrouver ou assembler ce qui est enregistré ; `VOICE_NAME`), `OggOpus.kt` (l'emballer pour Android), `AndroidVoice.kt` (le jouer ; voix de l'appareil pour un prénom rare), `SpokenContent.kt` (le nom d'une lettre, un morceau de mot), `Talk.kt` (la parole d'un écran), `SpeechSequence.kt` (enchaîner plusieurs paroles), `Echo.kt` (ne pas bégayer),
  `VoiceCatalog.kt` (lettres, sons, syllabes et mots du banc d'écoute, rangés par enregistrement : `BenchSound`), `NoiseResources.kt` (le son de chaque bruit), `VoiceReport.kt` (les sons, dans le bilan).
- `review/` — juger, au banc d'écoute comme au banc des dessins : `Review.kt` (`Verdict`, `Flaw`, `ItemReview`, `Judgeable`, `ReviewCounts` ; `JudgedBench`, un banc et ses avis, et ce qu'il en écrit dans le bilan), `ReviewStore.kt` (une étagère par banc dans le même fichier).
- `feature/` — un dossier par domaine, avec son ViewModel, son écran et ses morceaux :
  - `exercise/` : `StepSessionViewModel.kt` (les réponses de l'enfant et ce qui s'ensuit), `SessionOpening.kt` (préparer la séance), `Pace.kt` (délais et relances), `SessionSlate.kt` (l'ardoise d'un exercice), `AskedSounds.kt` (les petits sons demandés), `Spoken.kt` (ce qui change quand Léo parle), `Attention.kt` (la consigne entendue et comment l'enfant vit l'exercice, pour l'historique), `ScreenPicture.kt` (l'image du jeu, pour les parents), `Player.kt` (l'enfant qui joue, ce qu'il sait et ce qu'il apprend), `ExerciseSpeech.kt` (ce que dit Léo), `StepExerciseScreen.kt` (cadre commun, `ExerciseActions`), puis un fichier par
    famille d'exercices : `ChoiceLayouts.kt`, `TraceLayout.kt`, `WriteLayout.kt` (écrire sans tracé à suivre), `SlideBlendLayout.kt`, `BuildLayout.kt`, `WordMatchLayout.kt`, `WrittenWordLayout.kt`, `EarLayouts.kt` (jeux d'oreille), `CardLayouts.kt` (cartes à choisir ou à regarder, objets à donner, train à réciter), `ArrangeLayout.kt` (glisser et poser ; géométrie pure dans `Tabletop.kt`), `LeoGames.kt` (toucher Léo, tourner un album) ; `LeoStage.kt`, `CelebrationContent.kt`, `LeaveSessionOverlay.kt`.
  - `home/` : `ChildHomeViewModel.kt` ; accueil (`ChildHomeScreen.kt` et `HomeActions`, `HomeTopBars.kt` ; `HeroStage.kt` : Léo et la flèche verte ; `HomeDoors.kt` : une carte par activité) ;
    abécédaire (`AlphabetScreen.kt` et `AlphabetActions`, `LetterPage.kt`, `AlphabetGrid.kt`) ; imagier (`HouseSpace.kt` : `ImagierScreen` et ses dix familles, `RoomBookScreen.kt`) ;
    `PageTurning.kt` (glisser et flèche verte, communs à l'abécédaire, à l'imagier et aux leçons).
  - `slate/` : `SlateViewModel.kt`, `SlateScreen.kt` (`SlateActions`) — l'ardoise magique ; `SlatePad.kt` (l'ardoise et le modèle de Léo) et `PatientReader.kt` (attendre que l'enfant ait fini, puis lire),
    partagés avec les exercices.
  - `lesson/` : `LessonViewModel.kt`, `LessonScreen.kt` (`LessonActions`), `LessonPages.kt` (page d'une syllabe ou d'un mot), `LessonGrid.kt` (touche du haut et choix d'une leçon).
  - `parent/` : `ParentViewModel.kt`, `ParentAreaScreen.kt` (`ParentAreaActions`, `ParentTab` : les trois onglets), `ParentAreaCards.kt` (une carte par rubrique, `Fold` pour les détails), `ProgrammeCard.kt` (choix des leçons), `GuidanceCards.kt` (conseil, listes, temps de jeu, pause en cours), `ProfileEditorSheet.kt`,
    `BackupFiles.kt` (lecture et écriture hors du fil de l'écran, taille limitée), `ParentDoor.kt` (l'absence de l'adulte), `FirstLaunchScreen.kt`, `ParentGateDialog.kt`, `GitHubUpdateBlock.kt` (`UpdateActions`), `SyncCard.kt` (`SyncActions`, « Est-ce le même enfant ? », la liste des appareils), `GoogleButton.kt` (le bouton de connexion aux règles de Google : logo tiré de son paquet officiel, `google_g`, à ne pas recolorer ; police `google_sans_medium`, réduite au français).
  - `rest/` : `PlayTimeViewModel.kt` (compte le temps, prévient, endort Léo entre deux jeux ; `TimeLeft` pour les séances), `RestScreen.kt` (la lampe, la nuit, l'annonce), `LauncherIcon.kt` (l'icône du téléphone et son alarme).
  - `voicelab/` : `VoiceLabViewModel.kt`, `VoiceLabScreen.kt` (`VoiceLabActions`), `SeriesBoard.kt` (la série à juger).
  - `drawinglab/` : `DrawingCatalog.kt` (tout ce qui se voit dans Klémo), `DrawingSamples.kt` (une carte et un plateau de chaque sorte), `DrawingLabViewModel.kt`, `DrawingLabScreen.kt` (`DrawingLabActions`), `DrawingSheet.kt` (la feuille à juger, un dessin en grand).
  - `pastgames/` : `PastGamesViewModel.kt`, `PastGamesScreen.kt` (`PastGamesActions`), `PastGamesReport.kt` (les jeux, dans le bilan, et ce que l'enfant a fait en mots) — le banc des jeux. Chaque carte se dit en mots dans `content/GameWords.kt` (`Face.inWords`).
  - `bench/` : ce que les trois bancs partagent — `BenchHeader.kt` (avancement, pouce rouge, pages), `BenchSearch.kt` (chercher, dire ce qui ne va pas).
  - `devtools/` : l'aide au développement — `DevToolsScreen.kt` (`DevToolsActions`, `DevTool` : le menu, et l'outil ouvert par-dessus), `DevToolsViewModel.kt`, `DevReport.kt` (le seul bilan), `ReportSheet.kt` (le partager, l'enregistrer, le copier, le lire), `InkWorkshop.kt` (« Aider Léo à mieux lire »).
- `ui/` — briques communes :
  - Fondations : `Theme.kt` (couleurs nommées, polices, tailles d'écran), `Adaptive.kt` (`adaptive(phone, tablet)`), `Animations.kt`, `AutoText.kt`, `Feedback.kt` (vibrations et bruitages).
  - Zone enfant : `ChildZone.kt`, `ChildScreen.kt` (cadre d'écran), `FitInside.kt`, `LeoMascot.kt` (humeurs, animations), `LeoPlay.kt` (ses tours), `LeoMouth.kt` (la bouche qui articule), `LeoMusic.kt` (ce qu'il joue, les notes), `LeoPaws.kt` (sa patte sur le grand tambour et l'ardoise, la vapeur du train) et `LeoDrawing.kt` (assemblage des calques), `Renders.kt` (images 3D en mémoire, `Drawing`), `Drawings.kt` (l'image de chaque `Face`), `HomeScenery.kt`, `Land.kt` (les pays des jeux et la marche de Léo), `CardArt.kt` (objets des cartes), `HeroPlayButton.kt` et `PlushArrow.kt` (la flèche verte), `HandHint.kt`, `Confetti.kt`, `Bubbles.kt`,
    `ToyKey.kt` (touche, `Modifier.card`, `Modifier.dashedSlot`, `Modifier.squish`), `FramedKey.kt` (cadre des cases de réponse, `Modifier.framed`), `ToyButtons.kt` (`KlemoPillButton`, retour, réécouter, Jouer).
  - Ardoise magique : `SlateInk.kt` (encre libre, doigt et stylet), `SlateArt.kt` (couleurs, touche, gomme).
  - Dessin : `Relief.kt` (épaisseur, ombre, boutons bombés, feuille `Square`), `SceneArt.kt` (soleil, nuage, collines des plateaux), `SignArt.kt` (panneaux de danger, oui / non), `SchoolTools.kt` (couleurs et gestes communs), `NightArt.kt` (la chambre de Léo : lampe, lit, fenêtre où la lune va vers le soleil ; ses images viennent de `scripts/dessins/objets_chambre.py`).
  - Apprentissage : `Photos.kt` (photos en mémoire), `SyllablePieces.kt` (deux morceaux qui se collent), `SyllableDots.kt` (ronds des syllabes), `FaceArt.kt` et `WorldArt.kt` (dessin de chaque `Face`), `BoardArt.kt` (plateaux et pièces), `BookArt.kt` (pages des albums), `LineScenery.kt` (décor des tracés), `Learning.kt` (dont `FittedLetter`, jamais coupée même en cursive), `WordText.kt` (mots et touches-syllabes), `Spotlight.kt` (syllabe éclairée), `LetterTracingCanvas.kt` (gestes) et `TracingDrawing.kt` (dessin).
  - Parents : `Buttons.kt`, `ParentControls.kt` (pastilles, champs, textes), `Sheets.kt`, `Avatar.kt` (images de profil, listées dans `PictureResources.kt`), `FrenchVoice.kt` (installer une voix sur l'appareil).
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
- `FamilyDevices.kt` simule les appareils d'une famille, chacun avec sa base, et leur dossier commun : tout nouveau progrès ou choix enregistré doit y voyager (`SynchroTest`).
  Un échange demandé en arrière-plan doit finir avant que le test change quoi que ce soit : `FamilyDevice.connect` l'attend.
- `AnciennesVersionsTest` garde chaque version lisible par les précédentes, depuis la 0.47 : s'il échoue, corriger l'application, jamais `Klemo047` ni les fichiers de `resources/synchro/`.
- Les faux enfants, progrès, réglages et la fausse voix sont dans `Fakes.kt`, communs à tous les tests ; `FakeVoice.heard` garde ce que Léo a dit.
- Une attente en temps réel est presque toujours une erreur : faire avancer l'horloge simulée. Une image se lit aussitôt avec `LocalPictureReading`.
- **`ToutesLesLeconsTest` joue une seule fois toutes les leçons** qu'un parent peut choisir (chaque classe, chaque savoir-faire, trois difficultés, soixante séances au moins), et toutes les règles s'y vérifient ensemble.
  Une règle qui vaut pour tous les jeux s'ajoute là (`Rule`), jamais dans un nouveau parcours : une règle de plus ne coûte presque rien, un parcours de plus coûte plusieurs secondes.
- `EnseignantTest` fait vivre chaque enfant simulé une seule fois (`Child.days`) et ses cinq règles lisent la même vie.
- Dans une boucle, le message d'une vérification s'écrit entre accolades (`Verifications.kt` : `assertTrue(ok) { "$jeu" }`) : décrire un jeu prend bien plus longtemps que le vérifier.
- Avant de retirer un test en double, glisser dans l'application l'erreur qu'il attrapait et voir un autre test échouer (fait pour dix-neuf erreurs, 0.69.4).
- `python3 scripts/temps-des-tests.py` dit quels tests prennent le plus de temps, après une suite complète.

### Fluidité et état (à garder)
- Une photo s'affiche avec `rememberPhoto` (jamais `painterResource`, qui la relit à chaque affichage) ; `PreloadPhotos` prépare celles de l'écran suivant, et
  `Exercise.photoWordIds` dit lesquelles : le compléter avec chaque nouvel exercice.
- La valeur d'une animation sans fin se lit dans `graphicsLayer { … }` ou dans le dessin d'un `Canvas`, jamais pendant la composition.
- Un dessin qui bouge passe par `LivelyCanvas` : dans un `Canvas` nu, c'est tout l'écran autour qui se redessine à chaque image.
- Un mouvement lent et sans fin (queue de Léo, nuages, point qui bat) suit `rememberCalmTime` et `sway`, pas `rememberInfiniteTransition` : une trentaine d'images par seconde lui suffisent,
  quand la tablette en affiche jusqu'à cent vingt. La main qui montre un geste, elle, garde toutes ses images.
- Ce que l'enfant déplace suit son doigt dans un `graphicsLayer`, sans ressort ni recomposition. `FluiditeTest` surveille ces trois règles.
- `AppContainer.warmUp` ouvre la base et charge le contenu sur un autre fil pendant que l'écran s'installe : deux objets de `content/` ou de `ui/` ne doivent jamais avoir besoin l'un de l'autre en se créant,
  sinon les deux fils s'attendraient pour toujours. L'écran de lancement reste jusqu'au premier écran, deux secondes au plus.
- **Un nouvel enregistrement doit s'additionner** : une table, une colonne ou un réglage par enfant ajouté sans règle dans `data/sync/` se perdrait à la première synchronisation.
- **Mettre à jour n'est jamais une condition pour partager** : ce qui est nouveau s'ajoute à côté de ce que les anciennes versions lisent ([la règle](synchronisation.md#deux-versions-différentes)).
- Un calcul sur tout le journal (séance, bilan) se fait dans `work`, donné par `KlemoViewModels` ; dans les tests, il reste sur place.
- Un morceau d'écran reçoit seulement les valeurs qu'il montre, pas tout l'état : le menu n'a pas à se recomposer quand Léo parle.
- **Ce qui change avec la voix est à part** (`Spoken.kt`) : pendant un jeu, `LocalAnswersOpen`, `LocalLeoSpeaks`, `LocalNamed`, `LocalReadSyllable` et `GameLeo` se lisent là où on s'en sert, jamais en paramètre d'un écran entier. Une phrase ne refait que Léo,
  une photo nommée que cette photo : `FluiditeTest` compte ce qui se refait.
- **Le temps de jeu** a son propre fichier (`klemo_play_times`) : il s'écrit toutes les quinze secondes, et tout ce qui suit `settings` se relirait sinon à chaque fois. Rien d'aussi fréquent dans les réglages.
- Un `state` de ViewModel garde sa dernière valeur quand plus personne ne le regarde : pour composer une séance, relire l'enfant à la source (`activeProfile.first()`).
- **Faire parler Léo** : chaque écran de l'enfant a son `Talk` (`voice/Talk.kt`), jamais son propre `Job` ni son propre `Echo`. `talk.say(texte)` pour une phrase, `talk.tell { say(…) ; pause() }` pour plusieurs, `talk.again(quoi) { … }` quand l'enfant touche,
  `onHush` pour ce qui s'éteint. C'est le texte lui-même qui retrouve l'enregistrement : aucun identifiant à inventer.
- **Au banc d'écoute, on ne touche que ce qui ne va pas** (demande de l'auteur, 0.44.0 : aller plus vite). Une série de 18 sons s'enchaîne sur un seul écran, un appui dit que les autres sont bons, et la suite démarre. Rien n'est validé sans avoir été entendu.
- **Sous chaque lettre et chaque son du banc, ce que Léo doit dire** (demande de l'auteur, 0.48.1) : `VoiceItem.expected` (« deux l », épelé ; « i grec », nom de la lettre ; « yeu », comme dans kayak). Une lettre se dit par son nom, deux consonnes s'épellent, les autres groupes de lettres se disent par leur son. Un nouveau son doit avoir le sien (`VoiceCatalogTest`).
  Un enregistrement ne se juge qu'une fois, même s'il sert à plusieurs écritures. Chaque avis garde l'empreinte du son jugé (`Voice.print`) : un son refait revient en premier, avec l'ancien reproche.
  « D'abord » vient de `assets/voix/douteux.txt`, écrit par `scripts/voix/douteux.py`.
- **Ce qui reste à revoir au banc** (demande de l'auteur, 0.61.0) : `ReviewCounts.left`, à écouter ou jugé mauvais. Le rond rouge du menu (`CountBadge`) et le banc comptent avec le même `Judged.of`. Le pouce rouge du haut ouvre la liste des mauvais, et le banc s'ouvre dessus quand il ne reste qu'eux.
- **Le banc des dessins** (demande de l'auteur, 0.62.0) marche comme le banc d'écoute : une feuille de 12, un appui sur ce qui ne va pas, un appui pour dire que le reste est bon. Un appui long montre le dessin en grand, et la feuille ne défile jamais.
  On juge ce que voit l'enfant, une carte ou un décor entier, avec le vrai code de dessin, jamais un morceau d'image. **Une image ajoutée à `res/drawable-nodpi` doit être dans un dessin de `DrawingCatalog`** (`BancDesDessinsTest`).
  L'empreinte vient des fichiers : une image refaite revient en premier. Un dessin tracé par le code n'a pas de fichier : augmenter son `take` quand on le refait. Les identifiants sont enregistrés avec les avis : ils ne changent jamais.
  Premier bilan de l'auteur (0.65.0) : 564 bons sur 584, 20 refaits. Ce qu'il a repris : **ce qui flotte ou se traverse** (la coquille posée sur l'escargot, l'abattant dans le réservoir, la langue des deux côtés de la lèvre, une onde qui touche la clochette), **une partie d'une autre couleur que le reste** (la queue du dinosaure), et **une chose posée sur rien** : une flaque ou des papiers par terre ne se comprennent que sur un vrai sol, qui remplit l'image.
  Un portrait suit son animal : refaire l'un, c'est refaire l'autre, sauf si l'auteur aime l'un des deux (le chaton et le portrait du chat).
- **L'écharpe et la chenille à comparer** sont des images dans les quatre couleurs de `Hue` (`longueur_*`), mises à la bonne longueur par `FaceArt.kt` : l'écharpe est très longue et on n'en montre que le bas ; la chenille ajoute des anneaux entre sa tête et le sol. Le ruban et le crayon, jugés bons, restent tracés.
- **Le banc des jeux** (demande de l'auteur, 0.63.0 ; refait en 0.66.0, car « Derniers jeux » ne disait ni à quoi il servait, ni quel était l'exercice) : Klémo montre d'abord ce qui a gêné l'enfant, avec l'image, la question, la bonne réponse et ce qu'il a touché ; ses parents disent si **le jeu** est mal fait, ou d'un appui qu'il est bien fait, et le suivant s'ouvre.
  `PastGame.isToCheck` choisit : Léo a dû montrer la réponse, deux erreurs, consigne redite deux fois, trois appuis avant la fin de la consigne, la même question trois fois dans la journée (`same`) ou déjà ratée. Une seule erreur est normale : elle n'y est pas. Sans image, on ne pourrait pas en juger : le jeu reste dans « Tous ».
  Les mots écrits pour la voix (« chemize », « lettre gé ») se relisent en bon français (`asWritten`), même dans les jeux d'avant. Un jeu joué avant la 0.63 n'a pas d'image ; sa question et sa réponse se lisent dans le champ `game`. Celui dont on ne sait rien ne se montre pas. Une carte nouvelle doit se dire en mots : `Face.inWords` est un `when` complet, et `BancDesJeuxTest` essaie tous les jeux des quatre classes.
  Tout vient de `GameHistory` : rien ne se garde sans l'interrupteur des parents.
  L'image est une vraie copie de l'écran (`PixelCopy`, hors du fil de l'écran), une seconde après la question puis une fois la réponse là ; l'enfant ne voit rien et rien n'attend. Elle peut montrer le prénom : elle ne quitte jamais l'appareil. **Ce que l'enfant écrit au doigt ne se garde jamais**, comme le promet `confidentialite.md` (`Exercise.isDrawn`).
  Ce que les parents disent d'un jeu est une ligne `says` de l'historique : elle part avec lui, s'efface avec lui, et `scripts/historique.py` la lit.
- **Un seul bilan, un seul menu** (demande de l'auteur, 0.64.0) : l'Espace parents n'a qu'un bouton, « Aide au développement ». Son écran tient en deux cartes : ce qui se juge (sons, dessins, jeux) avec « Envoyer le bilan » juste dessous ; puis ce qui aide davantage (l'historique, l'écriture).
  Le bouton d'envoi de chaque banc ouvre ce même bilan. **Un nouvel outil** s'ajoute à `DevTool`, une ligne dans une des deux cartes, et sa partie dans `DevReport` : jamais un autre fichier à envoyer.
  Aucun prénom n'y entre, même dans une remarque ou celui d'un frère ou d'une sœur (`AideAuDeveloppementTest`). L'historique n'y est que s'il est activé, sur la seule ligne qui commence par une accolade. « Copier » le laisse de côté : un presse-papiers trop plein fait planter Android.
  L'écriture garde son fichier à part, parce qu'il promet ni date ni appareil.
- **La vitesse de la voix** est dans les réglages, et seul `ChildHomeViewModel` la donne à la voix : ni l'Espace parents ni le banc d'écoute n'en ont une autre.
- **L'enfant qui joue** (`feature/exercise/Player.kt`) est fixé à l'ouverture de la séance : progrès, journal, leçon finie et étape suivante passent par lui, jamais par `state`.
- **Les lèvres et les gestes suivent `Voice.playing`** (`LocalPlaying`) : ce qui s'entend, et depuis combien de millisecondes, vitesse comprise. On ne le lit qu'en dessinant, jamais en composant. `Lips.kt` lit les lèvres de chaque enregistrement (`assets/voix/levres.bin`, un pas = un paquet Opus de 20 ms) ; un prénom dit par l'appareil est épelé des lèvres.
- **Un bruit nouveau** a son rythme dans `Rhythm.kt` (les temps du fichier son, vérifiés par `LeoParleTest`) et, si c'est un instrument, son `Sounding` et ses gestes dans `LeoMusic.kt`.
- `AndroidVoice` : la voix de l'appareil ne démarre que pour ce qui n'est pas enregistré ; `offlineFrenchAvailable` vaut `null` tant qu'elle n'a pas répondu. Tout s'y passe sur le fil principal.
- **Après une erreur**, Léo nomme la carte touchée (`seenAt`, `SeenCards.kt`) sans dire « non ». Une carte qui répond pour l'image (« oui », « fort », un bruit à deviner, deux côtés à comparer) ne se nomme pas : on croirait qu'elle est juste.
- **V, J et CH ne se disent jamais seuls** : la voix de synthèse les dit mal. Il faudrait enregistrer une personne ; en attendant, un mot-repère suffit. `ch` n'entre jamais dans `AlphabetContent.heldSounds` (`AuditDesProgrammesTest`).
- Changer un mot d'une phrase de Léo la rend introuvable parmi les enregistrements : `ToutesLesLeconsTest` (ce qu'il dit en jouant), `ToutEstEnregistreTest` (le reste) et les tests des écrans (`RecordedVoice.check`) disent laquelle enregistrer.
- `app/src/main/baseline-prof.txt` fait préparer le code de Klémo par Android, peu après l'installation.

### Ressources et scripts
- `scripts/slice_montessori_sheet.py` — découpe 3×3 des photos studio Montessori (`320×320` WebP) + `--check-all`.
- `scripts/gen_color_tablets.py` — 12 tablettes de couleur en bois Montessori (`320×320` WebP).
- `scripts/voix/` — la voix de Léo : liste des textes, enregistrement avec Clara, contrôle des sons, fabrication de `assets/voix`, puis `levres.py` pour les lèvres. **Toute phrase nouvelle doit y passer** : voir `scripts/voix/README.md`.
- `scripts/simulateur/` — des enfants virtuels jouent un mois ou une année avec les vraies règles de `content/`, pour comparer deux versions et repérer ce qui est trop dur, trop facile ou répétitif. Il refait à sa façon `SessionOpening.kt` et `Player.kt` : si l'un change, le changer aussi. **Aucune donnée d'un enfant réel dans le dépôt**.
- `scripts/lecteur/` — entraînement, mesure et export du lecteur de l'ardoise magique (`res/raw/ink_reader.bin`, 47 ko). Sources et licences dans `docs/ardoise-magique.md`.
- `scripts/gen_ui_sounds.py` — 4 effets sonores synthétisés (`res/raw/fx_tap|success|retry|party.wav`).
- `scripts/vrais_bruits.py` — les 12 bruits de tous les jours (tambour, clochette, maracas, xylophone, téléphone, horloge, train, voiture, et depuis la 0.68.0 chien, chat, vache et coq) et les nuances du tambour et de la trompette (`drum_*`, `trumpet_*`), coupés dans de vrais enregistrements **CC0** (sources dans le script) et mis à la même force. **L'auteur a jugé tous les sons du banc** sur la 0.59.0 : 412 bons sur 420, puis 427 sur 433 sur la 0.68.0. Maracas et klaxon recollés coup par coup ont été refusés ; un bruit se prend d'un seul tenant. Une trompette synthétique aussi (« pas naturel ») : ses notes sont maintenant celles d'un musicien, raccourcies en gardant leur vrai début et leur vraie fin. Un bruit refait change de `Noise.take` (`NoiseResources.kt`) : il revient en tête du banc.
- `scripts/gen_noises.py` — les 9 sons qui se comparent au bloc de bois et à la flûte (fort, doux, ordinaire, aigu, grave…) et les 3 airs, synthétisés (`res/raw/noise_*.wav`) : là, il faut qu'une seule chose change, et de combien. Onze décibels séparent « fort » de « doux ».
- `art/menu/`, `art/leo_reference.jpg`, `art/klemo_logo_pixar.jpg` — illustrations d'avant la 0.12.0, conservées mais plus embarquées.
  Leurs scripts de préparation (`prepare_mascot.py`, `prepare_menu_art.py`, `prepare_app_icon.py`) sont dans l'historique Git (tag `v0.11.0`).

### L'historique des jeux (0.49.0, provisoire ; dans le bilan depuis la 0.64.0)
- **Éteint d'office depuis la 0.52** (`KlemoSettings.keepsHistory`, propre à l'appareil) : les parents l'activent dans « Aide au développement ». Sans cela, aucun fichier ne s'écrit (`HistoriqueTest.nothingIsKeptUnlessParentsAsk`). Trente jours au plus, noms de fichiers au hasard, « Effacer » derrière la question des parents.
- **Pourquoi** : l'auteur trouve encore les parties trop répétitives. « L'historique sert à enregistrer les parties jouées et permettre, après analyse, d'améliorer l'expérience enfant et améliorer son apprentissage. »
  Il envoie le bilan dans une session : l'analyser d'abord, régler ensuite le choix des leçons.
- **Le lire** : `python3 scripts/historique.py klemo-bilan.txt` (ou un ancien `klemo-historique.txt`). C'est une sauvegarde sans prénom, plus `proposed` : une ligne par séance qui s'ouvre (`opens`, avec son plan et le `Need` de chaque jeu), par exercice quitté
  (`leaves`, avec la consigne entendue depuis la 0.63.0), par séance finie ou arrêtée (`ends`), par page visitée (`visited`) et par avis des parents sur un jeu (`says`). Le journal remonte à un an ; ces lignes, à la première ouverture de la 0.49.0.
- **Déjà trouvé et corrigé (0.49.0)**, avec des enfants simulés (`StepGenerator`, quatre séances par jour pendant trois semaines) : une fois toutes les lettres acquises, l'ordre ne changeait plus et la première ouvrait
  chaque séance. En moyenne section, la première lettre du prénom en ouvrait 51 sur 84 ; elle en ouvre 17, et les questions déjà posées le jour même passent de 13 à 6 % (`SansRediteTest.acquiredLettersTakeTurns`).
- **Premier historique réel, corrigé en 0.50.0** : en petite section, au rythme d'environ 120 jeux par jour. Tout le programme de la classe est vu dès le premier jour ; ensuite, tout était « au repos » et se tirait au hasard. Au même rythme, avec des enfants simulés :
  les savoir-faire déjà dans la séance d'avant passent de 30 % à 1 % en petite section et de 28 % à 2 % en moyenne et en grande section ; les questions déjà posées dans les dix minutes, de 9 %, 21 % et 19 % à 1 % au plus. Au CP, 47 % à 24 % (la syllabe et le mot, présents à chaque séance) et 38 % à 3 %.
  Les enfants réels n'ont encore été observés qu'en petite section ; l'auteur demande que ce qu'on y apprend serve à toutes les classes.
- **À regarder dans le prochain fichier**, sans y toucher avant : le temps entre la fin de la consigne et la réponse, et les appuis avant la fin (jeu trop facile, ou voix trop lente ?) ; si les séances, plus longues depuis la 0.55.0, vont au bout ;
  si les questions ajoutées en 0.68.0 suffisent : `scripts/simulateur/mesurer.py` donne, pour chaque leçon, le nombre de jeux par question.
- **Le retirer** quand il ne sert plus : la marche à suivre est en tête de `GameHistory.kt`. Le prénom n'y entre jamais (`HistoriqueTest`), et une écriture qui échoue ne se voit pas en plein jeu.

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

Commandes :
```bash
./gradlew --no-daemon :app:testDebugUnitTest   # 1 188 tests, 1 444 écrans dessinés et contrôlés
SHOT_DIR=/un/dossier ./gradlew :app:testDebugUnitTest   # la même chose, en enregistrant les 1 307 captures
./gradlew --no-daemon :app:assembleRelease     # APK minifié R8 (voix enregistrée, 4 effets et 20 bruits WAV, 497 WebP)
```

---

## 5. Ce qui reste à voir avec un enfant, sur de vrais appareils

Rien de cela ne se vérifie avec les tests.

1. **Avec un enfant**
   - Accueil : trouve-t-il les activités en glissant ? Glisse-t-il sans le vouloir en visant la flèche verte ? Écoute-t-il Léo nommer les cartes ?
   - Dessins : nomme-t-il chaque objet sans aide, surtout les toilettes, la cantine, la main et la plume, la lampe à huile et le bouchon de liège ? Reconnaît-il la colère, le dégoût et surtout la peur (redessinée sans dents ni larme : elle ne passera en petite section que si trois enfants de 3 à 4 ans la nomment sans être inquiets, `Emotion.FEAR.from`), l'oreille et « 1 2 3 » sur les cartes ?
   - Jeux : le tambour, le robot, « donne-moi trois pommes », le partage, l'escalier de crayons et la bande des nombres sont-ils compris sans aide ? Gauche et droite, chemins fléchés, objets cachés et syllabe enlevée sont les plus difficiles.
   - Leçons et séances : sont-elles trop longues ? Une leçon regardée avant le jeu l'aide-t-elle, ou veut-il la passer ? Les consignes à trois images l'impatientent-elles ?
   - Écrire : Léo lit-il son écriture ? Arrive-t-il à suivre une lettre en cursive sans lever le doigt ? L'encre colle-t-elle au doigt et au stylet ?
   - Pause : comprend-il qu'il faut attendre, éteint-il la lampe volontiers ? Quinze minutes, est-ce trop court ou trop long ?
   - Petite section : à essayer avec un enfant de 3 ans, à deux.
   - Gaucher : le bras laisse-t-il voir Léo et le modèle ? Retrouve-t-il la flèche de retour, passée à droite ?
2. **Avec les parents, ou un enseignant**
   - Après une dizaine de séances, le suivi et le conseil correspondent-ils à ce que vous voyez ? Trois jours pour « acquis », est-ce trop sévère ?
   - Un enseignant relit-il l'audit sans rien trouver à redire ? La cursive de Klémo ressemble-t-elle à celle de la classe ?
3. **Sur téléphone et tablette**
   - Voix : bilan du banc d'écoute, en commençant par « D'abord », où le contrôle automatique hésite (« poids », « queue », « foin », « gneau »…). Un son jugé mauvais se refait seul (`scripts/voix/README.md`).
   - Bruits : les dix-huit sont fabriqués par calcul et n'ont jamais été écoutés par une personne. Sont-ils reconnaissables ?
   - Synchronisation : la vraie connexion Google n'a jamais été essayée, faute de compte dans les tests. Une fois Klémo déclaré ([`synchronisation.md`](synchronisation.md)), relier les deux appareils, jouer sur l'un, ouvrir l'autre ; puis recommencer en mode avion. Avec l'historique activé, retrouver au « Banc des jeux » de l'un les images prises sur l'autre.
   - Fluidité sur un appareil modeste : ouverture de l'accueil, paysage qui défile entre deux jeux, images des exercices.
   - Icône endormie, sur Samsung : le raccourci reste-t-il à sa place ? Sinon, ajouter `com.sec.android.app.launcher` à `DROPPING_HOMES`.

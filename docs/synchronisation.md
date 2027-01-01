# La synchronisation entre appareils

Depuis la 0.47.0. Deux parties : la déclaration chez Google, à faire une fois par l'auteur, puis le fonctionnement, pour qui touche au code.

## 1. Déclarer Klémo chez Google (une seule fois)

Google refuse la connexion à une application qu'il ne connaît pas. La déclaration est gratuite, ne demande aucune carte bancaire et sert à tous ceux qui installent l'APK officiel. D'ici là, Klémo marche comme avant, et « Se connecter avec Google » répond que la synchronisation n'est pas encore ouverte.

Avant de commencer : créez une adresse Gmail réservée à Klémo, et faites tout avec ce compte. L'adresse d'assistance est visible de ceux qui se connectent, autant que ce ne soit pas la vôtre.

La console est peut-être en français chez vous ; les noms anglais sont entre parenthèses.

| | Page | À faire |
|---|---|---|
| 1 | [Nouveau projet](https://console.cloud.google.com/projectcreate) | Nom du projet : `Klemo`. « Créer » (*Create*). Vérifiez ensuite, en haut de chaque page, que le projet `Klemo` est bien choisi. |
| 2 | [Google Drive API](https://console.cloud.google.com/apis/library/drive.googleapis.com) | « Activer » (*Enable*). |
| 3 | [Google Auth Platform](https://console.cloud.google.com/auth/overview) | « Commencer » (*Get started*). Nom de l'application : `Klémo`. Adresse d'assistance : celle de Klémo. Audience : **Externe** (*External*). Coordonnées : la même adresse. Acceptez les conditions, « Créer ». |
| 4 | [Branding](https://console.cloud.google.com/auth/branding) | Page d'accueil (*Application home page*) : `https://github.com/ivanherboch/klemo`<br>Règles de confidentialité (*Privacy policy link*) : `https://github.com/ivanherboch/klemo/blob/main/docs/confidentialite.md`<br>Domaine autorisé (*Authorized domains*), s'il est demandé : `github.com`<br>**Pas de logo** : il déclencherait une vérification. « Enregistrer ». |
| 5 | [Accès aux données](https://console.cloud.google.com/auth/scopes) (*Data Access*) | « Ajouter ou supprimer des champs d'application » (*Add or remove scopes*). Dans la case du bas (*Manually add scopes*), collez `https://www.googleapis.com/auth/drive.appdata`, puis « Ajouter au tableau », « Mettre à jour » (*Update*), « Enregistrer ». Il doit se ranger parmi les champs **non sensibles**. |
| 6 | [Clients](https://console.cloud.google.com/auth/clients) | « Créer un client » (*Create client*). Type : **Android**. Nom : `Klémo Android`<br>Nom du package : `com.ivanherboch.klemo`<br>Empreinte SHA-1 : `DA:51:9C:F8:63:F1:FA:BC:89:80:51:04:AD:FF:E4:E1:E1:25:D2:B7`<br>« Créer ». L'identifiant affiché ensuite ne sert à rien : Klémo n'en a pas besoin. |
| 7 | [Audience](https://console.cloud.google.com/auth/audience) | « Publier l'application » (*Publish app*), puis confirmez. L'état devient « En production ». Sans cela, seuls des testeurs inscrits un par un peuvent se connecter, et il faut recommencer tous les sept jours. |

Rien de tout cela n'est secret, et rien n'est à renvoyer : l'empreinte SHA-1 est celle du certificat public, lisible dans chaque APK. Google peut mettre un peu de temps à prendre la déclaration en compte.

**Vérifier** : sur un appareil, Espace parents, « Réglages », « Synchronisation », « Se connecter avec Google ». Puis sur l'autre, le même bouton, au même endroit ou dès le premier lancement. Tant que la marque n'est pas vérifiée par Google, sa page peut montrer un nom de domaine à la place de « Klémo ».

| Ce que dit Klémo | Ce qu'il faut regarder |
|---|---|
| « La synchronisation n'est pas encore ouverte », détail « Google 10 » ou « 28444 » | L'étape 6 : nom du package et empreinte, au caractère près. |
| « La synchronisation n'est pas encore ouverte », détail « Drive 403 » | L'étape 2 : l'API Google Drive n'est pas activée dans ce projet. |
| « Google demande de nouveau votre accord », tous les sept jours | L'étape 7 : le projet est resté en test. |
| « La synchronisation n'a pas marché » | Le détail technique affiché dessous. Il ne contient rien de personnel. |

Tant que Google répond que Klémo n'est pas déclaré, l'application s'en souvient (`SyncLink.undeclared`) : au lieu du bouton de Google, elle écrit « Bientôt disponible » et propose « Vérifier de nouveau ». La déclaration faite, ce bouton suffit : rien à publier.

Google supprime un client que personne n'utilise pendant six mois.

## 2. Comment cela marche

- **Chaque appareil n'écrit que son propre fichier** (`klemo-….gz`) dans le dossier caché du compte des parents (`appDataFolder`), et lit ceux des autres. Personne n'efface donc le travail de personne, et les deux appareils n'ont pas besoin d'être allumés en même temps. Pas de serveur.
- **Quand** : à l'ouverture, en quittant Klémo, à la fin d'un jeu, en entrant et en sortant de l'Espace parents. Sans réseau, on réessaie toutes les minutes tant que Klémo est à l'écran. Rien ne tourne en arrière-plan.
- **Jamais sous un jeu** : pendant une séance, l'appareil envoie ce qu'il sait, mais ce qui arrive attend la fin. Si l'enfant commence pendant l'addition, elle s'annule tout entière et se refait après.
- **Un enfant se reconnaît à la date de création de son profil**, jamais à son prénom. Quand chaque appareil a un enfant que l'autre ne connaît pas, l'adulte répond à « Est-ce le même enfant ? » ; le profil le plus ancien reste, avec les progrès des deux.

### L'addition (`Shared.with`)

Le même résultat quel que soit l'ordre, et ajouter deux fois ne change rien. `SynchroTest` le vérifie en faisant jouer deux et trois appareils simulés, avec des jours sans réseau.

| Quoi | Règle |
|---|---|
| Journal des jeux | Tous les jeux des deux côtés, une fois chacun. |
| Savoir-faire | Si un journal contient l'autre, sa ligne est la bonne ; sinon les jeux manquants sont rejoués sur la plus ancienne. |
| Sons et mots | Le meilleur des deux ; un jour de réussite de plus si chacun a le sien. |
| Prénom, classe, main, programme, réglages | Le dernier choix des parents. Depuis la 0.52, écriture, voix et durées sont à chaque enfant ; ceux d'avant (`letter_style`…) restent pour les anciennes versions et pour un enfant sans choix. Un appareil qui rejoint la famille suit ses réglages. |
| Étape de lecture | Le dernier choix, ou la plus haute à la réunion ; elle avance si les deux moitiés sont finies. |
| Leçons faites | L'union des deux. |
| Effets sonores, vibrations, « Garder l'historique » | Depuis la 0.73, un choix de la famille : le dernier. |
| Dernier conseil lu | Le dernier, enfant par enfant. |
| Pauses levées par les parents | Celles des deux côtés, sur sept jours. |
| Questions déjà posées | Celles des deux côtés ; celles du dernier qui a joué restent les plus récentes. Une séance qui s'ouvre relit toujours la liste (`LatelyAsked.meet`). |
| Avis des bancs | Un choix par son ou par dessin (`review:…`) : le dernier l'emporte ; vide, il a été retiré (`SharedReviews`). |
| Historique des jeux | Toutes les lignes des deux côtés, une fois chacune, dans l'ordre du temps ; trente jours au plus (`GameHistory.meet`). |
| Pause de Léo | Elle suit l'enfant. Réveiller Léo le réveille partout ; une pause finie d'elle-même ne dit rien. |
| Enfant supprimé | Un choix daté, comme son prénom (`SharedChild.DELETED`) : caché partout pendant 30 jours, récupérable depuis n'importe quel appareil. |
| Enfant effacé | Trente jours passés, ou « Supprimer définitivement » : effacé partout, même si un autre appareil l'a récupéré sans réseau (`Shared.gone`). Seule une sauvegarde le ramène. |

`Shared.settled` applique ensuite ce que le temps décide : un enfant supprimé depuis trente jours s'efface, sauf s'il joue encore sur un appareil resté sur une ancienne version ; et si chaque appareil a supprimé l'enfant que l'autre gardait, le dernier supprimé revient. Klémo ne reste donc jamais sans enfant. Un appareil relié n'efface rien avant d'avoir échangé : un autre a peut-être récupéré l'enfant.

Une suppression faite avant de relier l'appareil ne regarde que lui : si la famille a toujours cet enfant, il revient.

Restent propres à chaque appareil :

- **L'enfant qui joue** : deux enfants peuvent jouer en même temps, chacun sur le sien.
- **L'icône endormie** : certains écrans d'accueil font disparaître une icône qui change (`homeDropsIcons`), et ce qui va à l'un ne va pas à l'autre.

### L'historique des jeux et ses images

Seulement si les parents l'ont activé ; éteint, rien n'entre dans le dossier commun.

- **Les lignes** voyagent dans le fichier de l'appareil, à côté du reste (`history`).
- **Les images** pèsent cinquante kilo-octets chacune : elles n'entrent pas dans un fichier renvoyé à chaque échange. L'appareil met celles d'une séance dans un paquet à part, `images-<son fichier>.<enfant>.<dernier jeu>`, envoyé une seule fois (`PicturePacks`). Elles passent en dernier : si le réseau lâche, les progrès sont déjà partis, et rien ne s'affiche.
- **Quatorze paquets par appareil au plus** : les versions d'avant la 0.73 ne voient que les cent premiers fichiers du dossier, et doivent toujours y trouver ceux des autres.
- **Le ménage** se fait depuis n'importe quel appareil : un paquet de plus de trente jours, d'un enfant effacé ou d'avant « Effacer l'historique » disparaît. « Retirer » un appareil retire aussi les siens.
- **« Effacer l'historique »** est daté (`Shared.HISTORY_CLEARED`) : un appareil resté sans réseau efface les siens au prochain échange, au lieu de tout ramener.

### Deux versions différentes

**La règle : depuis la 0.47, chaque version reste lisible par les précédentes, et lit leurs fichiers.** Une famille ne met pas tous ses appareils à jour le même jour. Mettre à jour est un conseil, jamais une condition pour partager.

- Ce qui est nouveau **s'ajoute à côté** de ce qui existe : un choix, une colonne ou une sorte de ligne en plus. Une ancienne version l'ignore ou le transmet sans l'abîmer.
- Ne jamais renommer, retirer ni changer le sens ou le type de ce qui est déjà écrit. Ne jamais jeter un identifiant ou un choix inconnu.
- `SyncFile.VERSION` et `UserBackup.VERSION` restent à 1 : les augmenter couperait les anciennes versions.
- `AnciennesVersionsTest` le vérifie avant chaque publication, et rien ne se publie s'il échoue. `Klemo047` y lit le fichier d'aujourd'hui comme le fait la vraie 0.47, et l'application relit des fichiers écrits par les versions passées (`app/src/test/resources/synchro/`).
- S'il échoue, corriger l'application, jamais `Klemo047` ni ces fichiers. Quand une version ajoute quelque chose au fichier, y garder aussi un fichier écrit par elle. Le dernier est celui de la 0.73.0.

En dernier recours, si un fichier restait quand même illisible, l'appareil en retard continuerait d'envoyer ses progrès, ne lirait plus ceux de la version plus récente, et demanderait la mise à jour. L'enfant, lui, jouerait comme d'habitude.

Un appareil plus récent dans le dossier fait apparaître « Nouvelle version de Klémo » sur les autres. Avant la 0.48.0, un enfant supprimé ailleurs reste visible, mais la suppression passe d'un appareil à l'autre ; il se cache après la mise à jour.

### Retirer un appareil

« Retirer » relit d'abord son fichier, puis l'efface du dossier avec ses images (`Sync.retire`). Sans réseau, ou si ce fichier vient d'une version trop récente, rien n'est retiré. Un appareil qui sert encore redépose son fichier à sa prochaine ouverture et revient dans la liste. Réinstaller Klémo fait un nouvel appareil : l'ancienne ligne se retire ainsi.

### Où c'est écrit

`data/sync/` : `Shared.kt` (l'addition), `Household.kt` (la base et les réglages de l'appareil), `SharedSettings.kt`, `SyncFile.kt` (le fichier), `PicturePacks.kt` (les images des derniers jeux), `SyncMemory.kt` (ce qui se retient d'une fois à l'autre), `DriveFolder.kt` (Google Drive), `GoogleAccess.kt` (l'accord des parents), `Sync.kt` (l'échange). L'écran est dans `feature/parent/SyncCard.kt`. L'importation d'une sauvegarde passe par la même addition.

La vraie connexion ne se teste pas sans compte Google : `DriveFolderTest` joue les demandes contre un serveur local, et `SynchroTest` remplace Google.

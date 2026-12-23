# Klémo — contexte pour une nouvelle session

Ce document résume tout ce qu'il faut savoir pour continuer à construire **Klémo** dans une nouvelle session.
Lis-le en entier avant toute modification et applique les conventions décrites ici.

---

## 1. Le projet en bref

- **Application Android francophone d'apprentissage de la lecture** (4 à 7 ans), hors-ligne :
  lettres et sons → syllabes → mots classés par thème (champs lexicaux), avec voix.
- **Nom** : écrit **« Klémo »** avec son accent partout où une personne le lit ; `klemo` sans accent
  dans les noms techniques (paquet `com.ivanherboch.klemo`, dépôt `ivanherboch/klemo`,
  fichiers `Klemo-X.Y.Z.apk` et `Klemo.apk`).
- **Dépôt** : `https://github.com/ivanherboch/klemo` (public, branche par défaut `main`).
- **Version actuelle** : `0.8.1` (`versionCode = 12`), publiée en release GitHub `v0.8.1`.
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

---

## 3. Architecture actuelle (`v0.8.0`)

Paquet racine : `app/src/main/java/com/ivanherboch/klemo/`

- `KlemoApp.kt` — `AppContainer` + `KlemoViewModels.Factory` (`ChildHomeViewModel`, `ParentViewModel`,
  `VoiceLabViewModel`, `StepSessionViewModel`).
- `MainActivity.kt` — navigation edge-to-edge entre `FirstLaunchScreen`, `ChildHomeScreen` (accueil ludique 4 cartes-jouets, portes, maison zéro défilement),
  `AppMenuSheet` (mise à jour GitHub + accès parents, protégé par `ParentGateDialog` via `GateDestination`), `AlphabetScreen`, `StepHubScreen` / `StepExerciseScreen`,
  `RoomBookScreen`, `ParentGateDialog`, `ParentAreaScreen` et `VoiceLabScreen`.
- `ui/ChildWorld.kt` — composants partagés du monde ensoleillé de Léo (`SunnyMeadowBackdrop`, `ChildRepeatButton`, `HeroLeoPlayStage`, `HeroPlayButton`, `PlayfulToyCard`, `SyllableWagonsBadge`, `WordCapsuleBadge`).
- `content/` (pur Kotlin, zéro dépendance Android) :
  - `Progression.kt` (étape 1 : `a, l, i, m, o, r, u, é, s`), `WordCatalog.kt` (`151` mots), `SpacedReview.kt`, `ParentGate.kt`, `PictureResources.kt` (`167/167` photos studio Montessori `320×320 RGB`, 0 OpenMoji).
  - `LetterStrokes.kt` — trajectoires normalisées **capitales bâton (`upperCharStrokes`)** et **script (`singleCharStrokes`)** pour les 26 lettres `a..z`, `é, è, ê, ç`,
    indices de barre anti-miroir minuscules (`b, d, p, q`, `null` en majuscules) et composition automatique des digrammes.
  - `AlphabetContent.kt` — les 26 lettres A–Z avec mot-repère photo Montessori, `step`, `mirrorCue`
    et `soundId = null` uniquement pour le `h` muet.
  - `StepContent.kt` — aperçus `StepPreview` (portes 1 à 6), syllabes CV + VC vérifiées (`Step1Content.vcSyllables` + `our/oul/ouf` étape 2) avec surcharges `spoken`,
    `TileAudio` et résolution audio explicite des tuiles de mots (`audioForWordTile`),
    helpers phonétiques (`soundIdOf`, `wordSoundIds`, `wordInitialSoundId`, `oddOneOutPools`),
    `StepGenerator` avec micro-progression intra-étape (`allowedStepGraphemes`, `selectProgressiveWords`, jalon obligatoire `"klemo"` en porte 3).
  - `Step1Exercises.kt` — 9 types `Exercise`, `20` syllabes CV (`VoiceCatalog`) + `8` syllabes VC (`vcSyllables`), délégation vers `LetterStrokes` et `StepGenerator`.
  - `SessionEngine.kt` — moteur pur de séance : étayage bienveillant 3 essais, tuiles, complétion interactive,
    et drapeau `celebratedKlemo`.
- `data/` — `KlemoDatabase.kt` (Room v1, schéma exporté), `Repositories.kt`, `Prefs.kt` (`LetterStyle` par défaut = `UPPERCASE`), `UserBackup.kt`,
  `AppUpdates.kt` (vérification + téléchargement sécurisé GitHub Releases + contrôle ZIP/APK), `ApkInstaller.kt` (`FileProvider` + permission d'installation).
- `voice/` — `Voice.kt`, `VoiceCatalog.kt` (206 éléments, 35 sons TTS phonétiques), `ClipResources.kt` (35 WAV), `AndroidVoice.kt` (clips + TTS hors-ligne + TalkBack 250 ms), `VoiceReview.kt`, `VoiceReviewStore.kt`.
- `feature/` :
  - `FirstLaunchScreen.kt`, `ChildHomeViewModel.kt` (`ChildSpace.MENU/DOORS/HOUSE`, `directMode`, `activeTargetStep`, `speakWordSyllable`),
    `ChildHomeScreen.kt` (monde ensoleillé partagé, 4 cartes-jouets 3D 2×2, `DoorsPillButton`, sous-écrans Portes et Maison zéro défilement).
  - `AppMenuSheet.kt` — menu `☰` avec `GitHubUpdateCardContent` réutilisable et accès Espace parents.
  - `AlphabetScreen.kt` — abécédaire parlant zéro défilement (A–Z), badge double graphie (`B b`), distinction voyelles/consonnes, syllabes cliquables, bouton vert `▶` et ardoise de tracé intégrée.
  - `RoomBookScreen.kt` — imagier parlant dans le monde de Léo, badge clé dorée, syllabes cliquables avec surbrillance brève.
  - `StepSessionViewModel.kt` — ViewModel unifié portes 1 à 6, `playGraphemeWithExample`, `playWordSyllable`, `WordOddOneOut` explicite, étayage 1re syllabe `WordMatchPicture`, célébration « Clémo », persistance `SpacedReview` et déblocage auto porte suivante.
  - `StepHubScreen.kt` — monde 3D unifié, trousseau adaptatif avec mini-photos mot-repère sur graphèmes contextuels/homographes, Léo libre + bouton vert 3D, 4 `PlayfulToyCard`.
  - `StepExerciseScreen.kt` — monde 3D unifié, relief tactile sur tuiles/choix, auto-fusion à 78 %, « doigt de lecture » sur `WordMatchPicture`, mot unifié résolu sur `BuildLayout`, paysage 2 colonnes sans rognage.
  - `ParentGateDialog.kt`, `ParentViewModel.kt` (état de téléchargement partagé), `ParentAreaScreen.kt` (aide pédagogique majuscules → script → cursive),
    `VoiceLabViewModel.kt`, `VoiceLabScreen.kt`.
- `ui/` :
  - `Theme.kt`, `WordText.kt` (`SyllableWordDisplay`), `LetterTracingCanvas.kt`
    (guide capitales/script issu de `LetterStrokes`, ligne médiane `0.49` en majuscules, barre menthe anti-miroir minuscules `b/d/p/q`, ligne de sous-sol `g/j/p/q/y/Ç`,
    flèche directionnelle, badge adaptatif, alternative par simple appui),
    `LeoMascot.kt`, `Common.kt`, `Sheets.kt`, `Feedback.kt`, `icons/KlemoIcons.kt` (16 icônes Material).

### Ressources et scripts
- `scripts/slice_montessori_sheet.py` — découpe 3×3 des photos studio Montessori (`320×320` WebP) + `--check-all`.
- `scripts/gen_color_tablets.py` — 12 tablettes de couleur en bois Montessori (`320×320` WebP).
- `scripts/gen_sound_clips.py` — 35 clips WAV (`fr_FR-siwis-medium`, CC BY 4.0). Voir `art/audio/CREDITS.txt`.
- `scripts/fetch_pictures.py` — ancien script OpenMoji (conservé pour les 46 mots transitoires restants).
- `scripts/prepare_mascot.py` — détourage transparent de `leo_mascot.webp`.
- `scripts/prepare_menu_art.py` — détourage BFS transparent des 4 illustrations du menu (`menu_letters`, `menu_syllables`, `menu_words`, `menu_house` en `384×384` WebP).

---

## 4. Signature, compilation, tests et releases

- **Signature prototype** : clé RSA-4096 temporaire hors dépôt (référencée par `keystore.properties`,
  ignoré par `.gitignore`, même empreinte SHA-256 depuis `v0.1.0`). Ne jamais versionner de `.jks`,
  `.keystore`, `keystore.properties` ou `local.properties`.
- **Passage à la clé définitive** : ajouter les 4 secrets GitHub Actions (`KLEMO_KEYSTORE_BASE64`,
  `KLEMO_STORE_PASSWORD`, `KLEMO_KEY_ALIAS`, `KLEMO_KEY_PASSWORD`) et pousser un tag `vX.Y.Z`
  (déclenche `.github/workflows/release-tag.yml`).

Commandes :
```bash
./gradlew --no-daemon :app:testDebugUnitTest   # 72 tests (dont 29 captures Roborazzi)
./gradlew --no-daemon :app:assembleRelease     # APK minifié R8 (35 WAV + 172 WebP)
```

---

## 5. Suite et points à vérifier après v0.4.0

1. **Test réel avec un enfant** :
   - **Abécédaire A–Z** : cartes mots-repères, tracés (notamment `b, d, p, q` avec repère menthe et `g, j, p, q, y` avec ligne de sous-sol).
   - **Portes 2 à 6** : enchaînement des séances, niveau de difficulté, et célébration **« Klémo »** à la porte 3.
2. **Écoute sur téléphone** :
   - Les **syllabes TTS** des portes 2 à 6 (`c/g` durs étape 3, `c:s/g:j` étape 5, voyelles nasales et digrammes étapes 4–6) et la phrase du `h` muet.
   - Les **35 clips Piper** (indiquer lesquels réenregistrer à la voix humaine).
3. **Terminer les 46 derniers visuels Montessori (6 planches après réinitialisation du quota `generate_image`)** :
   - **Transports (17)** : `rue`, `rame`, `roue`, `velo`, `moto`, `bus`, `bateau`, `voiture`,
     `avion`, `camion`, `fusee`, `casque`, `luge`, `train`, `taxi`, `wagon`, `kayak`.
   - **Nature (16)** : `iris`, `ile`, `mare`, `lune`, `foret`, `sapin`, `etoile`, `tempete`,
     `vague`, `neige`, `rocher`, `montagne`, `soleil`, `feuille`, `herbe`, `foin`.
   - **Famille (13)** : `ami`, `mamie`, `papa`, `papi`, `bebe`, `frere`, `maman`, `tante`,
     `oncle`, `roi`, `soeur`, `garcon`, `fille`.
   - Retouche optionnelle : `pic_cou` ; puis retirer `OpenMoji-LICENSE.txt`, `fetch_pictures.py` et la mention OpenMoji.

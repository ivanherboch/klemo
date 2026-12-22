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
- **Version actuelle** : `0.3.1` (`versionCode = 5`), publiée en release GitHub `v0.3.1`.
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
5. **[LIVRÉ v0.3.0]** Tranche complète jouable de l'**étape 1** (`a, i, l, o, r, u, m, é, s` + `e` muet final) :
   hub porte 1, 9 types d'exercices (lettres, tracé, syllabes, glisser-fusionner, mots, intrus), étayage
   non punitif en 3 essais, révision espacée (`SpacedReview`), déblocage auto porte 2, célébration.
6. **[LIVRÉ v0.3.1]** Revue UI/UX complète 4–5 ans (12 points appliqués) : accès direct 1 tap avec Léo,
   zéro défilement sur les 6 portes et le trousseau 5+4, barres visuelles/perles sans fractions, bouton retour
   discret, onglets actif/inactif différenciés par la forme et le relief, grandes icônes `34–42 dp`, pyramide
   2+1 pour 3 photos en portrait, visite guidée surlignée + consignes courtes, flèche directionnelle et appui
   ciblé dans le tracé, glissement fluide de syllabes, pause erreur 700 ms + glisser vers le haut + case active
   en construction, swipe imagier, badge sonore sur Léo, et attente complète de la voix avant d'enchaîner.

---

## 3. Architecture actuelle (`v0.3.1`)

Paquet racine : `app/src/main/java/com/ivanherboch/klemo/`

- `KlemoApp.kt` — `AppContainer` + `KlemoViewModels.Factory` (`ChildHomeViewModel`, `ParentViewModel`,
  `VoiceLabViewModel`, `Step1SessionViewModel`).
- `MainActivity.kt` — navigation edge-to-edge entre `FirstLaunchScreen`, `ChildHomeScreen`,
  `Step1HubScreen` / `Step1ExerciseScreen` (porte 1), `RoomBookScreen`, `ParentGateDialog`,
  `ParentAreaScreen` et `VoiceLabScreen`.
- `content/` (pur Kotlin, zéro dépendance Android) :
  - `Progression.kt`, `WordCatalog.kt`, `SpacedReview.kt`, `ParentGate.kt`, `PictureResources.kt`.
  - `Step1Exercises.kt` — 9 types `Exercise`, 20 syllabes CV avec corrections `spoken` (`lo → lot`,
    `mo → mot`, `ro → rot`, `so → seau`), pools phonémiques vérifiés, tracés script normalisés
    `strokesFor(gid)`, `Step1Generator` (5 modes × durées 5/7/10 min, priorité aux sons dus).
  - `SessionEngine.kt` — moteur pur de séance : étayage bienveillant 3 essais (`TRY_AGAIN` →
    `FEWER_CHOICES` → `SHOW_ANSWER` + replanification `_retry`), construction de tuiles, complétion interactive.
- `data/` — `KlemoDatabase.kt` (Room v1, schéma exporté), `Repositories.kt`, `Prefs.kt`, `UserBackup.kt`, `AppUpdates.kt`.
- `voice/` — `Voice.kt`, `VoiceCatalog.kt` (206 éléments), `ClipResources.kt` (35 WAV), `AndroidVoice.kt` (clips + TTS hors-ligne + TalkBack 250 ms), `VoiceReview.kt`, `VoiceReviewStore.kt`.
- `feature/` :
  - `FirstLaunchScreen.kt`, `ChildHomeViewModel.kt` (`openStep`, `closeStep`), `ChildHomeScreen.kt`.
  - `Step1SessionViewModel.kt` — enchaînement séquentiel TTS → `clip_son_*` (`awaitIdle()` + 180 ms),
    persistance `SpacedReview`, déblocage auto de la porte 2, lecture anti-divulgation pour `WordMatchPicture`.
  - `Step1HubScreen.kt` — zéro texte d'interface, trousseau interactif des 9 sons, Léo + Play, 4 cartes d'activités.
  - `Step1ExerciseScreen.kt` — zéro texte d'interface, zéro défilement, 9 exercices responsives avec alternatives
    par simple appui, écran de célébration.
  - `RoomBookScreen.kt`, `ParentGateDialog.kt`, `ParentViewModel.kt`, `ParentAreaScreen.kt`,
    `VoiceLabViewModel.kt`, `VoiceLabScreen.kt`.
- `ui/` :
  - `Theme.kt`, `WordText.kt` (`SyllableWordDisplay` avec `revealToTalkBack`), `LetterTracingCanvas.kt`
    (guide géométrique exact issu de `Step1Content.strokesFor`, glisser tolérance 48 dp + tap-only fallback),
    `LeoMascot.kt`, `Common.kt`, `Sheets.kt`, `Feedback.kt`, `icons/KlemoIcons.kt` (16 icônes Material).

### Ressources et scripts
- `scripts/slice_montessori_sheet.py` — découpe 3×3 des photos studio Montessori (`320×320` WebP) + `--check-all`.
- `scripts/gen_color_tablets.py` — 12 tablettes de couleur en bois Montessori (`320×320` WebP).
- `scripts/gen_sound_clips.py` — 35 clips WAV (`fr_FR-siwis-medium`, CC BY 4.0). Voir `art/audio/CREDITS.txt`.
- `scripts/fetch_pictures.py` — ancien script OpenMoji (conservé pour les 46 mots transitoires restants).
- `scripts/prepare_mascot.py` — détourage transparent de `leo_mascot.webp`.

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
./gradlew --no-daemon :app:testDebugUnitTest   # 53 tests (contenu, Room, Step 1, contrastes, 18 captures Roborazzi)
./gradlew --no-daemon :app:assembleRelease     # APK minifié R8 (3,7 Mo, 35 WAV + 168 WebP)
```

---

## 5. Suite et points à vérifier après v0.3.1

1. **Test réel avec un enfant** sur la **porte 1** : ergonomie des 9 exercices, durée de séance,
   ardoise de tracé tactile, glisser-fusionner (`m → a`), et écran de célébration.
2. **Écoute sur téléphone** :
   - Les **20 syllabes CV** de l'étape 1 (`lo → lot`, `mo → mot`, `ro → rot`, `so → seau`, etc.) et les consignes.
   - Les **35 clips Piper** (indiquer lesquels réenregistrer à la voix humaine).
3. **Terminer les 46 derniers visuels Montessori (6 planches après réinitialisation du quota `generate_image`)** :
   - **Transports (17)** : `rue`, `rame`, `roue`, `velo`, `moto`, `bus`, `bateau`, `voiture`,
     `avion`, `camion`, `fusee`, `casque`, `luge`, `train`, `taxi`, `wagon`, `kayak`.
   - **Nature (16)** : `iris`, `ile`, `mare`, `lune`, `foret`, `sapin`, `etoile`, `tempete`,
     `vague`, `neige`, `rocher`, `montagne`, `soleil`, `feuille`, `herbe`, `foin`.
   - **Famille (13)** : `ami`, `mamie`, `papa`, `papi`, `bebe`, `frere`, `maman`, `tante`,
     `oncle`, `roi`, `soeur`, `garcon`, `fille`.
   - Retouche optionnelle : `pic_cou` ; puis retirer `OpenMoji-LICENSE.txt`, `fetch_pictures.py` et la mention OpenMoji.
4. **Après retours du test enfant** : déployer les étapes 2 à 6 (avec `Klémo` célébré à l'étape 3 !).

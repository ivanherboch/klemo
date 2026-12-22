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
- **Version actuelle** : `0.2.1` (`versionCode = 3`), publiée en release GitHub `v0.2.1`.
- **Langue** : toute l'interface (« tu » pour l'enfant, « vous » pour les parents/développeur), la KDoc,
  les messages de commit et les notes de version sont **en français**.
- **Réutilisation depuis `ChessNote`** : uniquement le thème, les atomes UI, le bouton 3D `KlemoPillButton`,
  les feuilles, le retour haptique, `ContrastTest`, `IconGeneratorTool` et le workflow de release.
  Zéro référence aux échecs ni aux composants « Duck… ».

---

## 2. Feuille de route (§12 du cahier des charges)

1. **[LIVRÉ v0.1.0 — rapport 50/50 reçu]** Prototype voix testé sur Samsung SM-S926B (Android 17, API 37,
   `com.google.android.tts`, `fr-fr-x-frc-local`, vitesse `0,85×`). Corrections `spoken` intégrées
   (`lo → lot`, `che → cheu`, `klé → clé`, `Klémo → Clémo`, `os → osse`). Reste à préciser quels clips
   Piper exacts devront être réenregistrés à la voix humaine.
2. **[VALIDÉ]** Progression Éduscol CP (6 étapes, `ou` en étape 2, `e` muet final en fin d'étape 1)
   et lexique de **150 mots thématiques + Klémo = 151 mots** (0 homophone vérifié via Piper).
3. **[CHOISI]**
   - Mascotte : **Léo le renardeau** (`art/leo_reference.jpg` → `res/drawable-nodpi/leo_mascot.webp`).
   - Icône : **clé dorée 3D inclinée** sur fond bleu ciel radial, sans texte.
   - Métaphore : **deux espaces simples** (*Parcours des 6 portes* + *Maison des 10 pièces*).
4. **[LIVRÉ v0.2.0]** Squelette complet : thème final (`Fredoka` + `Playwrite France Moderne`), `Voice`
   (35 clips + TTS hors-ligne), 167 images WebP, tests de contenu, Room v1 (schéma exporté),
   accueil enfant, imagier parlant, espace parents protégé (appui long 3 s + question écrite),
   sauvegarde JSON atomique, `AppUpdates` manuel, workflow CI dual-mode.
5. **[À faire]** Tranche complète jouable de l'étape 1 (lettres, syllabes, mots, révision espacée)
   pour test avec un enfant.

---

## 3. Architecture actuelle (`v0.2.0`)

Paquet racine : `app/src/main/java/com/ivanherboch/klemo/`

- `KlemoApp.kt` — `AppContainer` (injection manuelle : `database`, `profiles`, `progress`, `settings`,
  `backup`, `updates`, `voice`, `reviewStore`, `feedback`, `release()`) et `KlemoViewModels.Factory`.
- `MainActivity.kt` — edge-to-edge, `SplashScreen`, navigation entre `FirstLaunchScreen`,
  `ChildHomeScreen`, `RoomBookScreen`, `ParentGateDialog`, `ParentAreaScreen` et `VoiceLabScreen`.
- `content/` :
  - `Progression.kt` — 6 étapes Éduscol, 10 `ThemeId`, `CONFUSABLE_PAIRS`, `mirrorCue` (`b/d/p/q`),
    `accentedVariantStep`, `silentLetterStep`.
  - `WordCatalog.kt` — 150 mots thématiques (12–17 par pièce) + `Klémo`, `isDecodableAt`,
    `wordsByTheme`, `wordsForStep`.
  - `SpacedReview.kt` — `MASTER_DAYS = 3`, `INTERVAL_DAYS = [1, 3, 7, 14, 30, 60]`, clés permanentes.
  - `ParentGate.kt` — 12 questions écrites uniquement à 4 choix uniques.
  - `PictureResources.kt` — maps explicites `PICTURE_RES`, `ROOM_RES`, `AVATAR_RES`, `AVATAR_IDS`
    (protège les 167 WebP contre `isShrinkResources`).
- `data/` :
  - `KlemoDatabase.kt` — Room v1 (`ChildProfile`, `GraphemeProgress`, `WordProgress`, FKs `CASCADE`,
    `exportSchema = true` → `app/schemas/com.ivanherboch.klemo.data.KlemoDatabase/1.json`).
  - `Repositories.kt` — `ProfileRepository`, `ProgressRepository` et implémentations Room.
  - `Prefs.kt` — `LetterStyle`, `KlemoSettings`, `SettingsRepository`, `Prefs` (`snapshot`/`restore`).
  - `UserBackup.kt` — `FORMAT = "klemo-backup"`, import en transaction atomique, `BackupFormatException`.
  - `AppUpdates.kt` — vérification manuelle sur l'API GitHub `ivanherboch/klemo` (préfère `Klemo-X.Y.Z.apk`).
- `voice/` :
  - `Voice.kt`, `VoiceCatalog.kt` (35 sons, 20 syllabes, 151 mots = 206 éléments), `VoiceReview.kt`,
    `ClipResources.kt` (map explicite des 35 `R.raw.clip_son_*`), `AndroidVoice.kt` (clips + TTS
    strictement hors-ligne + `speakInstruction` + TalkBack 250 ms + détection volume 0),
    `VoiceReviewStore.kt`.
- `feature/` :
  - `FirstLaunchScreen.kt` — création du premier profil + alerte voix française hors-ligne.
  - `ChildHomeViewModel.kt`, `ChildHomeScreen.kt` — 2 espaces (6 portes / 10 pièces), zéro texte
    d'interface hormis « Klémo », bouton `Réécouter` 64 dp, cadenas 3 s avec arc de progression.
  - `RoomBookScreen.kt` — imagier parlant carte par carte, badge clé dorée si mot déchiffrable.
  - `ParentGateDialog.kt` — question écrite uniquement (jamais lue à voix haute).
  - `ParentViewModel.kt`, `ParentAreaScreen.kt` — profils, progression en mots simples, déblocage
    manuel 1–6, aperçu `SyllableWordDisplay` en direct (`table`), vitesse TTS, lien vers `VoiceLab`,
    durée de session, sons/haptique, export/import JSON, mise à jour manuelle, à propos et licences.
  - `VoiceLabViewModel.kt`, `VoiceLabScreen.kt` — banc d'écoute développeur (206 éléments, retour arrière intégré).
- `ui/` :
  - `Theme.kt` — palette ciel Klémo, `Fredoka` + `PlaywriteFr`, `ROOM_COLORS` (×10), `DOOR_COLORS` (×6).
  - `WordText.kt` — `SyllableWordDisplay` (couleurs alternées, arcs Bézier en dp sous chaque syllabe
    contrainte à `IntrinsicSize.Max`, lettres muettes grisées et plus fines).
  - `LeoMascot.kt` — `LeoMood`, animations discrètes respectant `rememberAnimationsEnabled()`.
  - `Common.kt`, `Sheets.kt`, `Feedback.kt`, `icons/KlemoIcons.kt` (16 icônes Material vérifiées).

### Ressources et scripts
- `scripts/slice_montessori_sheet.py` — découpe une planche 3×3 de photographies studio Montessori
  sur fond blanc pur en WebP 320×320 (suppression de bordures grises, BFS blanc pur, planche de QA).
  Mode `--check-all` pour auditer les 167 images de `PictureResources.kt`.
- `scripts/gen_color_tablets.py` — génère les 12 tablettes de couleur en bois Montessori (`320×320` WebP)
  avec poignées en hêtre veiné, ombres studio douces, or métallisé et blanc satiné bien lisible.
- `scripts/gen_sound_clips.py` — génère les 35 clips WAV (22 050 Hz, mono 16 bits PCM, -3 dBFS) via
  Piper `fr_FR-siwis-medium` (CC BY 4.0). Voir `art/audio/CREDITS.txt`.
- `scripts/fetch_pictures.py` — ancien script OpenMoji conservé uniquement tant que 46 mots restent
  transitoires (`Transports`, `Nature`, membres de `Famille`). Voir `art/pictures/CREDITS.txt`.
- `scripts/prepare_mascot.py` — détourage BFS + suppression de halo de `art/leo_reference.jpg` →
  `app/src/main/res/drawable-nodpi/leo_mascot.webp` (384×384 transparent).
- `art/fonts/Fredoka-OFL.txt`, `art/fonts/PlaywriteFRModerne-OFL.txt`.

---

## 4. Signature, compilation, tests et releases

- **Signature prototype** : clé RSA-4096 temporaire hors dépôt (référencée par `keystore.properties`,
  ignoré par `.gitignore`, même empreinte SHA-256 que `v0.1.0`/`v0.2.0`). Ne jamais versionner de
  `.jks`, `.keystore`, `keystore.properties` ou `local.properties`.
- **Passage à la clé définitive** : ajouter ces 4 secrets dans GitHub Actions (*Settings → Secrets and
  variables → Actions*) et pousser un tag `vX.Y.Z` :
  - `KLEMO_KEYSTORE_BASE64` (contenu du `.jks` encodé en base64 sur une ligne)
  - `KLEMO_STORE_PASSWORD`
  - `KLEMO_KEY_ALIAS`
  - `KLEMO_KEY_PASSWORD`
- **Permission `INTERNET`** : déclarée uniquement pour la vérification **manuelle** des mises à jour
  dans l'espace parents (aucune télémétrie, aucune pub, aucun compte, aucun micro).

Commandes :
```bash
./gradlew --no-daemon :app:testDebugUnitTest   # 37 tests (contenu, Room, backup, contrastes, Roborazzi)
./gradlew --no-daemon :app:assembleRelease     # APK minifié R8 (3,6 Mo, 35 WAV + 168 WebP)
```

Release :
- Mode 1 (actuel) : pousser `releases/Klemo-X.Y.Z.apk` déclenche `.github/workflows/release.yml`
  qui publie `vX.Y.Z` avec `Klemo-X.Y.Z.apk` et `Klemo.apk`.
- Mode 2 (clé définitive) : pousser un tag `vX.Y.Z` déclenche `.github/workflows/release-tag.yml` avec les secrets `KLEMO_*`.
- Lien stable : `https://github.com/ivanherboch/klemo/releases/latest/download/Klemo.apk`.

---

## 5. Suite immédiate et points à vérifier après v0.2.1

1. **Valider la refonte photo Montessori (`121/167`)** sur téléphone : les 10 pièces, les 6 avatars,
   les 12 tablettes couleur, les 7 thèmes complets (`Animaux`, `Maison`, `Nourriture`, `Corps`,
   `Vêtements`, `École`, `Couleurs`), `Klémo`, `famille` et les poignées rondes sur les 6 portes.
2. **Terminer les 46 mots restants (6 planches après réinitialisation du quota `generate_image`)** :
   - **Transports (17)** : `rue`, `rame`, `roue`, `velo`, `moto`, `bus`, `bateau`, `voiture`,
     `avion`, `camion`, `fusee`, `casque`, `luge`, `train`, `taxi`, `wagon`, `kayak`.
   - **Nature (16)** : `iris`, `ile`, `mare`, `lune`, `foret`, `sapin`, `etoile`, `tempete`,
     `vague`, `neige`, `rocher`, `montagne`, `soleil`, `feuille`, `herbe`, `foin`.
   - **Famille (13)** : `ami`, `mamie`, `papa`, `papi`, `bebe`, `frere`, `maman`, `tante`,
     `oncle`, `roi`, `soeur`, `garcon`, `fille`.
   - Retouche optionnelle : `pic_cou` (légère trace rosée sur le cou) ; puis retirer
     `art/pictures/OpenMoji-LICENSE.txt`, `scripts/fetch_pictures.py` et la mention OpenMoji.
3. Écouter les **35 clips Piper** sur téléphone et préciser lesquels (y compris parmi ceux de `v0.1.0`)
   doivent être réenregistrés à la voix humaine.
4. Tester le **cadenas parental 3 s**, la **sauvegarde/restauration JSON**, **TalkBack** et le **volume à zéro**.
5. Passer à l'**étape 5** (tranche complète jouable de l'étape 1) une fois les visuels validés.


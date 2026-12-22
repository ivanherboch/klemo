# Klémo — contexte pour une nouvelle session

Ce document résume tout ce qu'il faut savoir pour continuer à construire **Klémo** dans une nouvelle session.
Lis-le en entier avant toute modification et applique les conventions décrites ici.

---

## 1. Le projet en bref

- **Application Android francophone d'apprentissage de la lecture** (4 à 7 ans), 100 % hors-ligne :
  lettres et sons → syllabes → mots classés par thème (champs lexicaux), avec voix.
- **Nom** : écrit **« Klémo »** avec son accent partout où une personne le lit ; `klemo` sans accent
  dans les noms techniques (paquet `com.ivanherboch.klemo`, dépôt `ivanherboch/klemo`,
  fichiers `Klemo-X.Y.Z.apk` et `Klemo.apk`).
- **Dépôt** : `https://github.com/ivanherboch/klemo` (public, branche par défaut `main`).
- **Version actuelle** : `0.1.0` (`versionCode = 1`), publiée en release GitHub `v0.1.0`.
- **Langue** : toute l'interface (« tu » pour l'enfant, « vous » pour les parents/développeur), la KDoc,
  les messages de commit et les notes de version sont **en français**.
- **Réutilisation depuis `ChessNote`** : uniquement le thème, les atomes UI, le bouton 3D `KlemoPillButton`
  (issu de `KidButton`), les feuilles, le retour haptique, `ContrastTest`, `IconGeneratorTool` et le workflow
  de release. Zéro référence aux échecs ni aux composants « Duck… ».

---

## 2. Feuille de route (§12 du cahier des charges)

1. **[LIVRÉ v0.1.0 — en attente d'écoute sur téléphone]** Prototype voix : écran développeur d'écoute,
   10 sons (clip Piper vs TTS texte vs SSML/IPA), 20 syllabes, 20 mots (dont « Klémo »).
2. **[À faire]** Proposer la progression complète (vérifiée par rapport au guide Éduscol CP) et la liste
   d'environ 150 mots sous forme de tableau. Attendre validation avant tout écran de jeu.
3. **[À faire]** Proposer 3 mascottes, 3 icônes et 3 variantes du principe « clés et pièces de la maison ».
   Attendre le choix avant de dessiner.
4. **[À faire]** Squelette complet : thème final, `Voice` définitive, tests de contenu, profils (Room +
   migrations testées), espace parents (appui long 3 s + question écrite), sauvegarde, `AppUpdates`,
   clé de signature définitive dans les secrets GitHub Actions.
5. **[À faire]** Tranche complète étape 1 (lettres, syllabes, mots, révision) pour test avec un enfant.

---

## 3. Architecture actuelle (`v0.1.0`)

Paquet racine : `app/src/main/java/com/ivanherboch/klemo/`

- `KlemoApp.kt` — `AppContainer` (injection manuelle : `voice`, `reviewStore`, `feedback`, `release()`)
  et `KlemoViewModels.Factory`.
- `MainActivity.kt` — edge-to-edge, `SplashScreen`, fournit `LocalIsTwoPane`, `LocalCompactHeight`,
  `LocalFeedback`, `KlemoTheme`, héberge `VoiceLabScreen`.
- `voice/` :
  - `Voice.kt` — types et interface purs Kotlin (`VoiceCategory`, `PlaybackMode`, `VoiceSource`, `VoiceItem`,
    `VoiceEngineInfo`, `Voice`, `Voice.buildSsml`).
  - `VoiceCatalog.kt` — 50 éléments purs Kotlin : 10 sons, 20 syllabes, 20 mots (dont `Klémo` → `spoken = "Clémo"`, `ipa = "klemo"`).
  - `VoiceReview.kt` — `Verdict`, `ItemReview`, `ReviewCounts`, `VoiceReport.formatMarkdown`.
  - `ClipResources.kt` — map explicite `CLIP_RES` vers `R.raw.clip_son_*` (protège les WAV contre `isShrinkResources`).
  - `AndroidVoice.kt` — clips via `MediaPlayer`, TTS strictement hors-ligne (voix `fr` locale),
    délai TalkBack de 250 ms + `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`, écoute `VOLUME_CHANGED_ACTION`,
    helper `openInstallFrenchVoice`.
  - `VoiceReviewStore.kt` — interface + implémentation `DataStoreVoiceReviewStore` (JSON dans `klemo_voice_lab`).
- `feature/` :
  - `VoiceLabViewModel.kt` — reçoit `Voice` et `VoiceReviewStore`, expose `StateFlow<VoiceLabState>`.
  - `VoiceLabScreen.kt` — écran développeur adaptatif (portrait, paysage compact, tablette deux colonnes,
    police 1,6×), comparaison directe Clip / TTS / IPA pour les sons, éditeur `spoken`, export partage/copie.
- `ui/` :
  - `Theme.kt` — palette ciel Klémo (`#EBF6FF`, `#FFFFFF`, `#1F3B57`, `#4A6785`, `#9CC9F0`, `#FF9F1C`, `#F59E0B`),
    police `Fredoka` (OFL), paires 3D (`KlemoBlue`, `KlemoOrange`, `KlemoCoral`, `KlemoGreen`).
  - `Common.kt` — atomes UI + `KlemoPillButton` (bordure basse 6 dp, respect de `ANIMATOR_DURATION_SCALE`).
  - `Sheets.kt` — `EmptyState`, `LoadingState`, `ConfirmDialog`, `KlemoSheet`.
  - `Feedback.kt` — vibrations uniquement.
  - `icons/KlemoIcons.kt` — 12 icônes Material étendues générées par `IconGeneratorTool` (vérifiées par `KlemoIconsTest`).

### Ressources et scripts
- `scripts/gen_sound_clips.py` — génère les 10 clips WAV (22 050 Hz, mono 16 bits PCM, -3 dBFS) avec
  Piper `fr_FR-siwis-medium` (CC BY 4.0) en mode phonèmes IPA bruts. Voir `art/audio/CREDITS.txt`.
- `art/fonts/Fredoka-OFL.txt` — licence OFL de la police Fredoka.
- Icône actuelle (`res/drawable/ic_launcher_foreground.xml`) : **provisoire** (clé dorée simple).

---

## 4. Signature, compilation, tests et releases

- **Signature prototype** : clé RSA-4096 temporaire créée hors dépôt (référencée par `keystore.properties`,
  ignoré par `.gitignore`). En l'absence de secrets `KLEMO_*`, `app/build.gradle.kts` se replie sur la
  signature debug pour que la CI et les compilations locales sans secret fonctionnent.
  À l'étape 4, basculer vers la clé définitive dans les secrets GitHub Actions.
- **Aucune permission `INTERNET`** à l'étape 1 (100 % hors-ligne). Seule `VIBRATE` est déclarée,
  plus les `<queries>` Android 11+ pour `TTS_SERVICE` et `INSTALL_TTS_DATA`.

Commandes :
```bash
./gradlew --no-daemon :app:testDebugUnitTest   # Tests JVM, contrastes, ViewModel, Roborazzi
./gradlew --no-daemon :app:assembleRelease     # APK minifié R8
```

Release :
- Pousser un APK `releases/Klemo-X.Y.Z.apk` déclenche `.github/workflows/release.yml`,
  qui publie la release `vX.Y.Z` avec `Klemo-X.Y.Z.apk` et la copie fixe `Klemo.apk`.
- Lien stable : `https://github.com/ivanherboch/klemo/releases/latest/download/Klemo.apk`.

---

## 5. Points à vérifier par l'auteur après v0.1.0

1. Écouter les **10 clips Piper** (`a`, `i`, `é`, `l`, `m`, `r`, `s`, `ch`, `p`, `ou`) sur téléphone :
   attention particulière à `clip_son_p` (variante minimale `/pə/`) et `clip_son_ch` (0,20 s).
2. Comparer **Clip / TTS / IPA** sur chaque son pour décider si les clips générés suffisent ou
   s'il faut enregistrer des sons humains.
3. Tester les **20 syllabes** et **20 mots** (notamment **Klémo**) avec la voix hors-ligne du téléphone.
4. Tester la cohabitation avec **TalkBack** actif et l'alerte de **volume multimédia à zéro**.
5. Exporter le bilan depuis l'écran « Exporter » et partager le rapport Markdown pour ajuster `spoken`
   et choisir la stratégie définitive (clips vs TTS) par catégorie.

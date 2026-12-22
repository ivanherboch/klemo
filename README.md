# Klémo

**Klémo** (« la clé des mots », prononcé `[klemo]`) est une application Android conçue pour apprendre à lire le français aux enfants de 4 à 7 ans : lettres et sons, syllabes, puis mots classés par thème, avec accompagnement vocal hors-ligne.

Elle reprend les principes d'ingénierie, d'accessibilité et le style « mode enfant » de **ChessDuck** (`ivanherboch/ChessNote`).

## État actuel : v0.1.0 — Prototype voix (étape 1)

Cette première version est un **banc d'écoute développeur** permettant de tester sur un vrai téléphone :
- **10 sons** (`a`, `i`, `é`, `l`, `m`, `r`, `s`, `ch`, `p`, `ou`) avec comparaison directe entre **clip embarqué** (Piper `fr_FR-siwis-medium`, phonèmes IPA bruts, CC BY 4.0), **TTS texte** et **TTS SSML/IPA** ;
- **20 syllabes** (`la`, `li`, …, `klé`, `pou`, `mon`, `pan`) ;
- **20 mots** dont **Klémo**, des mots à `e` muet et des digrammes (`ou`, `on`, `in`, `oi`, `eau`, `ai`, `ill`) ;
- réglage de la vitesse de parole (`0,70×` à `1,15×`), détection d'absence de voix française hors-ligne et de volume multimédia à zéro, cohabitation avec TalkBack ;
- édition du champ `spoken` et des remarques, notation `Bon` / `Mauvais` persistée localement (DataStore) et export Markdown (partage ou copie).

## Téléchargement

- Dernière version : `https://github.com/ivanherboch/klemo/releases/latest/download/Klemo.apk`

## Compilation et tests

```bash
./gradlew :app:testDebugUnitTest      # Tests unitaires, contrastes WCAG AA, ViewModel et captures Roborazzi
./gradlew :app:assembleRelease        # APK minifié (R8) et signé
```

Les clés de signature ne sont jamais versionnées (variables d'environnement `KLEMO_*` ou fichier local `keystore.properties`).

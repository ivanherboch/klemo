# Klémo

**Klémo** (« la clé des mots », prononcé `[klemo]`) est une application Android conçue pour apprendre à lire le français aux enfants de 4 à 7 ans : lettres et sons, syllabes, puis mots classés par thème, avec accompagnement vocal hors-ligne.

Elle reprend les principes d'ingénierie, d'accessibilité et le style « mode enfant » de **ChessDuck** (`ivanherboch/ChessNote`).

## État actuel : v0.3.0 — Tranche complète jouable de l'étape 1

La **porte 1 (« Premières clés » : `a, i, l, o, r, u, m, é, s` et `e` muet final)** est entièrement jouable hors-ligne, prête pour un essai avec un enfant :
- **Hub porte 1 & 9 exercices** : zéro texte d'interface, trousseau interactif des 9 sons, tracé de lettre guidé (glisser ou simple appui), **glisser-fusionner** les syllabes (`m → a`), écoute/choix et construction de syllabes et de mots, lecture anti-divulgation (`un mor se`) et intrus sonore.
- **Pédagogie bienveillante** : étayage en 3 essais (réessayer → moins de choix → réponse montrée + rappel plus tard), sans chrono ni vies ni classement, révision espacée (`SpacedReview` : clé gagnée après 3 jours, jamais reprise) et déblocage automatique de la porte 2.
- **Identité & visuels** : mascotte **Léo le renardeau**, icône **clé dorée 3D**, deux espaces (*6 portes* / *10 pièces*), et **121/167 photographies studio type Montessori** (10/10 pièces, 6/6 avatars, 12 tablettes couleur en bois, 7 thèmes complets) ; 46 mots restent temporairement en OpenMoji.
- **Données & espace parents** : profils Room v1, sauvegarde/restauration JSON atomique, cadenas **3 s** + question écrite jamais lue à voix haute, `VoiceLab` (206 éléments), et vérification **manuelle** des mises à jour.

## Téléchargement

- Dernière version : `https://github.com/ivanherboch/klemo/releases/latest/download/Klemo.apk`

## Compilation et tests

```bash
./gradlew :app:testDebugUnitTest      # 50 tests (contenu, Step 1, Room, sauvegarde, contrastes, 16 captures)
./gradlew :app:assembleRelease        # APK minifié (R8) et signé
```

Les clés de signature ne sont jamais versionnées (variables d'environnement `KLEMO_*` ou fichier local `keystore.properties`).

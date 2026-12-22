# Klémo

**Klémo** (« la clé des mots », prononcé `[klemo]`) est une application Android conçue pour apprendre à lire le français aux enfants de 4 à 7 ans : lettres et sons, syllabes, puis mots classés par thème, avec accompagnement vocal hors-ligne.

Elle reprend les principes d'ingénierie, d'accessibilité et le style « mode enfant » de **ChessDuck** (`ivanherboch/ChessNote`).

## État actuel : v0.2.1 — Visuels réalistes type Montessori

Cette version remplace la majorité des pictogrammes abstraits par des **photographies studio sur fond blanc pur** (style cartes Montessori) sur l'ensemble de l'application :
- **Identité** : mascotte **Léo le renardeau**, icône adaptative **clé dorée 3D** (sans texte) et deux espaces simples (*Parcours des 6 portes* avec poignées rondes et *Maison des 10 pièces*).
- **Visuels Montessori (121 / 167)** : **10/10 pièces**, **6/6 avatars photo**, **12 tablettes de couleur en bois**, et **100 %** de `Animaux`, `Maison`, `Nourriture`, `Corps`, `Vêtements`, `École`, `Couleurs`, `Klémo` et `famille` ; 46 mots (`Transports`, `Nature`, membres de `Famille`) restent temporairement en OpenMoji le temps de compléter les 6 dernières planches.
- **Progression & lexique** : 6 étapes vérifiées d'après le guide Éduscol CP, **150 mots classés en 10 thèmes** + **Klémo** (vérifiés sans homophones), écriture script / majuscules / cursive scolaire (`Playwrite France Moderne`) avec syllabation colorée, arcs courbes et lettres muettes grisées et plus fines.
- **Voix hors-ligne** : **35 clips audio** provisoires (Piper `fr_FR-siwis-medium`, CC BY 4.0) pour les sons purs, et TTS français hors-ligne (`0,85×`) pour les syllabes et les mots.
- **Accueil enfant & imagier parlant** : zéro texte d'interface (hormis « Klémo », les prénoms et le contenu d'apprentissage), gros bouton `Réécouter` (≥ 64 dp), compatibilité TalkBack et bandeau volume à zéro.
- **Données & espace parents** : profils et progression Room v1, sauvegarde/restauration JSON atomique, cadenas **appui long 3 s** + question écrite jamais lue à voix haute, déblocage manuel des étapes 1 à 6, accès au banc d'écoute développeur (`VoiceLab`, 206 éléments) et vérification **manuelle** des mises à jour (seule utilisation de la permission `INTERNET`).

## Téléchargement

- Dernière version : `https://github.com/ivanherboch/klemo/releases/latest/download/Klemo.apk`

## Compilation et tests

```bash
./gradlew :app:testDebugUnitTest      # 37 tests (contenu, Room, sauvegarde, contrastes WCAG AA, Roborazzi)
./gradlew :app:assembleRelease        # APK minifié (R8) et signé
```

Les clés de signature ne sont jamais versionnées (variables d'environnement `KLEMO_*` ou fichier local `keystore.properties`).

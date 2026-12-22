## Klémo 0.1.0 — Prototype voix

Première version de travail dédiée au test d'écoute sur téléphone (étape 1 de la feuille de route).

- Interface `Voice` combinant clips embarqués (`MediaPlayer`) et synthèse vocale Android strictement hors-ligne (voix française locale uniquement, avec avertissement si absente et bouton pour en installer une).
- Banc d'écoute développeur de 50 éléments : **10 sons** (`a`, `i`, `é`, `l`, `m`, `r`, `s`, `ch`, `p`, `ou`) avec comparaison **Clip / TTS / SSML-IPA**, **20 syllabes** et **20 mots** dont **Klémo**.
- 10 clips audio provisoires générés par Piper (`fr_FR-siwis-medium`, CC BY 4.0) en mode phonèmes IPA bruts (`scripts/gen_sound_clips.py`).
- Détection du volume multimédia à zéro et compatibilité TalkBack (la voix pédagogique reste active avec un court délai et un focus audio transitoire).
- Édition du texte prononcé (`spoken`), remarques, verdicts `Bon` / `Mauvais` sauvegardés en local (DataStore), réglage de vitesse (`0,70×` à `1,15×`), lecture séquentielle « Tout lire » et export Markdown.
- Style Klémo (palette ciel `#EBF6FF`, police Fredoka, boutons pilules 3D), contrastes WCAG AA vérifiés par test et captures adaptatives (téléphone portrait/paysage, grande police 1,6×, tablette).
- **À écouter par l'auteur** : les 10 clips générés (notamment `clip_son_p` en variante minimale `/pə/` et `clip_son_ch` de 0,20 s), les 20 syllabes et les 20 mots dont « Klémo », ainsi qu'un essai avec TalkBack actif et volume à zéro.
- **Icône provisoire** : simple clé dorée vectorielle avant les 3 propositions d'icônes de l'étape 3.

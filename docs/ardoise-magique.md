# L'ardoise magique : comment Léo lit une lettre

L'enfant écrit sur une ardoise vide. Léo reconnaît la lettre et la nomme. Tout se passe sur l'appareil : rien n'est enregistré, rien n'est envoyé.

## Le lecteur

- **Un petit réseau de neurones fait pour Klémo** : `app/src/main/res/raw/ink_reader.bin`, 37 ko. Aucune bibliothèque ajoutée : `InkReader.kt` refait le calcul en Kotlin.
- **Il lit une image**, pas l'ordre des traits. Le tracé est recadré dans une image de 28 × 28 points : écrire petit, ou dans un coin, ne change rien.
- **Il connaît 35 signes** (A à Z en capitales, 1 à 9), plus une réponse « ni lettre ni chiffre ».
- **Quatre lectures possibles** (`MagicSlate.kt`) : une lettre, un chiffre, un dessin, ou « je n'arrive pas à la lire ». Dans le doute, Léo ne devine pas : il montre comment la lettre s'écrit.
- **Il s'aide du prénom** : si la prochaine lettre est un L, un L maladroit lui suffit.
- **Une lettre à l'envers** est reconnue comme telle. Léo montre la sienne une fois, puis accepte.

## Ce qu'il a appris

| Source | Pour quoi faire | Licence |
| --- | --- | --- |
| Tracés de Klémo (`LetterStrokes.kt`) et 132 autres façons d'écrire ces lettres (`shapes.py`) | L'essentiel de l'entraînement. À chaque passage, les traits penchent, tremblent, dépassent ou s'arrêtent trop tôt, comme avec une petite main | Klémo |
| [UJI Pen Characters, version 2](https://archive.ics.uci.edu/dataset/177/uji+pen+characters+version+2), F. Prat et coll., UCI Machine Learning Repository | De vraies capitales et de vrais chiffres de 60 adultes | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| [Quick, Draw!](https://github.com/googlecreativelab/quickdraw-dataset), Google | Des dessins à ne pas prendre pour des lettres | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |

Le fichier `app/src/test/resources/ink_samples.txt` contient 142 tracés tirés de ces deux jeux de données, recadrés et rééchantillonnés, pour les tests.

## Ce qu'il sait faire

Mesuré avec `evaluate.py`, sur des tracés et des personnes que le lecteur n'avait jamais vus pendant son apprentissage. Les seuils de confiance, eux, ont été choisis d'après ces mesures.

| Tracés | Bien lus | Pris pour un autre signe | Léo se tait |
| --- | --- | --- | --- |
| Capitales d'adultes (780) | 88 % | 1 % | 11 % |
| Les mêmes, quand Léo attend cette lettre | 95 % | 0,5 % | 5 % |
| Chiffres d'adultes (240) | 82 % | 6 %, surtout des 5 lus « S » | 12 % |
| Lettres déformées comme par une petite main (1741) | 94 % | 0,3 % | 6 % |
| Les mêmes, quand Léo attend cette lettre | 99 % | 0,3 % | 1 % |
| Les mêmes, très déformées | 63 % | 2 % | 35 % |
| Dessins (2160) | | 1 % pris pour une lettre | |

- **Aucune écriture d'enfant n'a servi**, ni pour apprendre ni pour mesurer. Les lignes « petite main » sont des tracés déformés par calcul, à partir des mêmes modèles que l'entraînement : elles sont optimistes.
- Les capitales d'adultes mal lues sont presque toutes des capitales à boucles.
- Un signe isolé (« ? », « & », un « a » minuscule…) est pris pour une lettre dans 11 % des cas.
- Le zéro se lit « O », et le un sans son petit trait « I » : ils s'écrivent pareil.

## Refaire le lecteur

```bash
python3 -m venv lecteur && lecteur/bin/pip install numpy jax
# DOSSIER : ujipenchars2.txt (archive.ics.uci.edu) et qd/<sujet>.ndjson (storage.googleapis.com/quickdraw_dataset/full/simplified/),
# environ 1500 dessins par sujet : pomme, chat, maison, soleil, étoile, gribouillis…
lecteur/bin/python scripts/lecteur/data.py DOSSIER        # rassemble les tracés
lecteur/bin/python scripts/lecteur/train.py DOSSIER 6000  # apprend (environ 20 minutes sur 4 cœurs)
lecteur/bin/python scripts/lecteur/evaluate.py DOSSIER    # mesure, avec les règles de MagicSlate.kt
lecteur/bin/python scripts/lecteur/export.py DOSSIER      # écrit ink_reader.bin
lecteur/bin/python scripts/lecteur/samples.py DOSSIER     # écrit les tracés d'essai
```

`ArdoiseMagiqueTest` vérifie que `InkReader.kt` donne les mêmes réponses que le modèle d'origine.

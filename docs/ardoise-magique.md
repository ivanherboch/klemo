# L'ardoise magique : comment Léo lit ce que l'enfant écrit

L'enfant écrit ou dessine sur une ardoise vide. Léo reconnaît la lettre, le chiffre ou la forme, et la nomme. Tout se passe sur l'appareil : rien n'est enregistré, rien n'est envoyé.

## Où elle sert

- **L'ardoise magique**, depuis l'accueil à partir de la moyenne section : l'enfant écrit ou dessine ce qu'il veut, ou son prénom. Son bouton vert lance une séance d'écriture (`SessionMode.WRITING`).
- **Dans les séances**, à partir de la moyenne section : une lettre, un nombre qu'on vient de compter ou une forme (`Exercise.WriteSign`).
- **Le modèle de Léo suit la classe** : une capitale en moyenne section, une cursive sur la réglure du cahier (`CursiveStrokes.kt`) à partir de la grande section. L'initiale du prénom reste une capitale. L'enfant, lui, écrit comme il veut.

## Le lecteur

- **Un petit réseau de neurones fait pour Klémo** : `app/src/main/res/raw/ink_reader.bin`, 47 ko. Aucune bibliothèque ajoutée : `InkReader.kt` refait le calcul en Kotlin.
- **Il lit une image**, pas l'ordre des traits. Le tracé est recadré dans une image de 28 × 28 points : écrire petit, ou dans un coin, ne change rien.
- **Il connaît 37 signes** : les 26 lettres, les chiffres de 1 à 9, les formes à quatre côtés et le triangle. Il a aussi une réponse « ni lettre, ni chiffre, ni forme ».
- **Une lettre est la même dans toutes les écritures** : capitale, script ou cursive. Les accents sont ignorés.
- **Carré ou rectangle ?** Les côtés sont mesurés (`Ink.squareness`), même si la forme penche. Un carré un peu aplati est accepté quand Léo demande un carré.
- **Un disque se trace comme un O** : c'est la consigne qui décide.
- **Quand Léo hésite entre deux signes**, il nomme les deux (`MagicSlate.kt`) : « C'est la lettre S, ou bien le chiffre cinq : ils se ressemblent ! ». S'il ne reconnaît rien, il le dit et montre comment on écrit.
- **Il s'aide de ce qu'il attend** : la lettre demandée, ou la prochaine lettre du prénom. Un tracé maladroit lui suffit alors.
- **Une lettre à l'envers** est reconnue comme telle. Léo la cherche d'abord dans un miroir, pour les quinze lettres qui ont un sens (b, c, d, e, f, g, j, k, l, n, p, q, r, s, z) : sans cela, un « b » passait pour un « d ». Il montre la sienne une fois, puis accepte.
- **Il lit au plus tard 2,4 secondes après le dernier trait.** Trois points de craie, en bas de l'ardoise, disent qu'il va lire ; toucher Léo le fait lire tout de suite.

## Ce qu'il a appris

| Source | Pour quoi faire | Licence |
| --- | --- | --- |
| Tracés de Klémo (`LetterStrokes.kt`), 132 autres façons d'écrire ces lettres et des formes calculées (`shapes.py`) | L'essentiel de l'entraînement. À chaque passage, les traits penchent, tremblent, dépassent ou s'arrêtent trop tôt, comme avec une petite main | Klémo |
| 24 polices de [Google Fonts](https://fonts.google.com), dont les lettres sont ramenées à des traits de crayon (`glyphs.py`) | Le script et la cursive, y compris les modèles français de Playwrite. Aucune de ces polices n'est ajoutée à l'application | [SIL OFL 1.1](https://openfontlicense.org) |
| [UJI Pen Characters, version 2](https://archive.ics.uci.edu/dataset/177/uji+pen+characters+version+2), F. Prat et coll., UCI Machine Learning Repository | De vraies lettres et de vrais chiffres de 60 adultes | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| [Pen-Based Recognition of Handwritten Digits](https://archive.ics.uci.edu/dataset/81/pen+based+recognition+of+handwritten+digits), E. Alpaydin et F. Alimoglu, UCI Machine Learning Repository | De vrais chiffres de 30 adultes | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| [Quick, Draw!](https://github.com/googlecreativelab/quickdraw-dataset), Google | De vrais carrés, triangles et cercles, et des dessins à ne pas prendre pour des lettres | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |

Polices : Andika, Architects Daughter, Comic Neue, Coming Soon, Delius, Didact Gothic, Edu SA Beginner, Edu VIC WA NT Beginner, Gaegu, Handlee, Indie Flower, Kalam, Lexend, Neucha, Patrick Hand, Playwrite (Belgique, Espagne, France moderne et France traditionnelle), Poppins, Quicksand, Schoolbell, Short Stack et Sue Ellen Francisco.

Le fichier `app/src/test/resources/ink_samples.txt` contient 186 tracés tirés de ces jeux de données, recadrés et rééchantillonnés, pour les tests.

## Ce qu'il sait faire

Mesuré avec `evaluate.py`, sur des tracés que le lecteur n'avait jamais vus pendant son apprentissage ; pour les lettres et les chiffres, sur des personnes qu'il n'avait jamais vues non plus. Les seuils de confiance, eux, ont été choisis d'après ces mesures : elles sont donc un peu optimistes.

| Tracés | Bien lus, sans consigne | Dont deux signes nommés | Pris pour un autre | Bien lus, quand Léo attend ce signe |
| --- | --- | --- | --- | --- |
| Capitales d'adultes (780) | 95 % | 7 % | 2 % | 98 % |
| Minuscules d'adultes (780) | 92 % | 10 % | 3 % | 98 % |
| Chiffres d'adultes (240) | 94 % | 20 % | 5 % | 99 % |
| Carrés et rectangles (200) | 93 % | 1 % | 1 % | 96 % |
| Triangles (200) | 92 % | 2 % | 2 % | 98 % |
| Cercles (200) | 85 % | 0 % | 1 % | 94 % |
| Signes déformés comme par une petite main (2400) | 93 % | 10 % | 2 % | 99 % |
| Les mêmes, très déformés | 69 % | 14 % | 5 % | 94 % |
| Les mêmes, presque illisibles | 42 % | 12 % | 8 % | 75 % |

Dans les cas restants, Léo se tait.

- **Aucune écriture d'enfant n'a servi**, ni pour apprendre ni pour mesurer. Les lignes « petite main » sont des tracés déformés par calcul, à partir des mêmes modèles que l'entraînement : elles sont optimistes.
- **L'indulgence a un prix** : quand un autre signe est écrit à la place de celui qui est demandé, Léo l'accepte à tort dans 1 % des cas pour les capitales, 3 % pour les minuscules et jusqu'à 6 % pour des tracés presque illisibles.
- 4 % des dessins sont pris pour un signe ; un signe isolé que Léo ne connaît pas (« ? », « & »…) l'est dans 22 % des cas.
- Quand Léo attend une lettre, il voit qu'elle est à l'envers 9 fois sur 10 pour une capitale, 8 fois sur 10 pour une minuscule. Une lettre bien écrite n'est presque jamais dite à l'envers (moins de 1 fois sur 100, même tremblée).
- Il ne lit qu'un signe à la fois : ni « 10 », ni « ou ».

## Refaire le lecteur

```bash
python3 -m venv lecteur && lecteur/bin/pip install numpy jax scikit-image pillow
# DOSSIER contient :
#   ujipenchars2.txt et pendigits-orig.tra (archive.ics.uci.edu) ;
#   qd/<sujet>.ndjson (storage.googleapis.com/quickdraw_dataset/full/simplified/) : square, triangle, circle,
#   et environ 1500 dessins pour chaque autre sujet : pomme, chat, maison, soleil, étoile, gribouillis… ;
#   fonts/<police>.ttf (fonts.google.com).
lecteur/bin/python scripts/lecteur/data.py DOSSIER        # rassemble les tracés
lecteur/bin/python scripts/lecteur/train.py DOSSIER 7000  # apprend (environ 20 minutes sur 4 cœurs)
lecteur/bin/python scripts/lecteur/evaluate.py DOSSIER    # mesure, avec les règles de MagicSlate.kt
lecteur/bin/python scripts/lecteur/export.py DOSSIER      # écrit ink_reader.bin
lecteur/bin/python scripts/lecteur/samples.py DOSSIER     # écrit les tracés d'essai
```

`ArdoiseMagiqueTest` vérifie que `InkReader.kt` donne les mêmes réponses que le modèle d'origine.

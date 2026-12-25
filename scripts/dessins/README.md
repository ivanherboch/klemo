# Les dessins en 3D

Léo, le paysage de l'accueil, son ciel et les objets des cartes sont modelés en 3D par ces scripts, puis rendus en images.
L'application n'embarque que les images (`app/src/main/res/drawable-nodpi/`) : ni moteur 3D, ni autorisation de plus. Tout est fait hors ligne, sans aucune image venue d'ailleurs.

| Script | Ce qu'il fait |
|---|---|
| `atelier.py` | Les outils communs : formes douces, pelage, matières, lumière, rendu. |
| `leo.py` | Léo en peluche, en douze calques : queue, corps, tête, yeux, bouche, pyjama, bottes… |
| `decor.py` | Le paysage, pour les quatre saisons, le jour et la nuit. Le ciel reste transparent. |
| `ciel.py` | Soleil, lune, étoile, nuages. |
| `cartes.py` | Les objets des cartes d'activités, sans les lettres : l'application les écrit dans l'écriture de l'enfant. |
| `icone.py` | L'icône de l'application, éveillée et endormie. |
| `exporter.py` | Rogne et range les images dans l'application, et donne la place de chaque calque de Léo. |
| `pose.py` | Assemble les calques comme `LeoDrawing.kt`, pour juger une pose sans lancer l'application. |

## Installer

```bash
python3.13 -m venv env && env/bin/pip install bpy==5.3.1 numpy scipy scikit-image pillow
```

`bpy` est Blender sous forme de bibliothèque Python. Le rendu (Cycles) se fait sur le processeur : compter plusieurs minutes par grande image.

## Refaire les images

```bash
P=env/bin/python; R=../../app/src/main/res/drawable-nodpi
$P leo.py out/leo 1000 72                                   # côté en pixels, échantillons ; ajouter des noms de calques pour n'en refaire que certains
$P cartes.py out/cartes 56 1.25                             # échantillons, agrandissement ; puis, si l'on veut, des noms d'objets
for c in nuage1 nuage2 soleil lune etoile; do $P ciel.py $c out/ciel/$c.png 72; done
for m in jour nuit; do for s in printemps ete automne hiver; do $P decor.py out/decor/${s}_$m.png 1600 20 $s $m; done; done
$P exporter.py out $R                                       # imprime les lignes de LeoPiece à recopier dans LeoDrawing.kt
$P icone.py out/leo $R
```

Pour un essai rapide, baisser la taille et les échantillons (par exemple `leo.py essai 400 12`).

## À savoir avant de modifier

- **Léo garde son repère de 240 × 240** : les parties du corps à toucher (`LeoGames.kt`) et les livres s'y fient. `PaysageTest` vérifie que chaque calque garde ses proportions.
- **Le paysage est fait autour de Léo** : il se tient en (0, 0, 0) et mesure 2,4. Changer le cadrage de `decor.py` oblige à changer `FEET_ACROSS`, `FEET_DOWN` et `LEO_IN_LANDSCAPE` dans `HomeScenery.kt`.
- **Les paupières ne sont pas une image** : l'application recouvre les yeux avec la tête sans yeux. Bombées, elles donnent l'air endormi ; creusées, l'air fâché.
- Une face plate qui tombe pile sur la grille du modeleur se couvre de petites marches : la décaler d'un rien (voir `shape` dans `cartes.py`).

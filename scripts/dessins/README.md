# Les dessins en 3D

Léo, le paysage de l'accueil, son ciel, les pays des jeux, les objets des cartes et ceux des exercices sont modelés en 3D par ces scripts, puis rendus en images.
L'application n'embarque que les images (`app/src/main/res/drawable-nodpi/`) : ni moteur 3D, ni autorisation de plus. Tout est fait hors ligne ; les seules images reprises sont celles de l'application (photos de l'imagier dans les écrits, tête de Léo dans le miroir).

| Script | Ce qu'il fait |
|---|---|
| `atelier.py` | Les outils communs : formes douces, pelage, matières, lumière, rendu. |
| `leo.py` | Léo en peluche, en onze calques : queue, corps, tête, yeux, sourire, pyjama, bottes… La bouche qui parle est dessinée par l'application (`LeoMouth.kt`). |
| `musicien.py` | Léo musicien : son corps sans bras, puis un calque par patte avec ce qu'elle tient (trompette, flûte, baguettes, clochette, maracas, bloc de bois), la patte à l'oreille, et les deux longues pattes qui tapent sur le grand tambour ou tiennent la craie. |
| `decor.py` | Le paysage, pour les quatre saisons, le jour et la nuit. Le ciel reste transparent. |
| `ciel.py` | Soleil, lune, étoile, nuages. |
| `pays.py` | Les pays des jeux, un par activité : une longue bande qui boucle, en deux plans, le lointain (`loin`) et la colline de Léo (`pres`). |
| `exporter_pays.py` | Les range dans l'application (`pays_*.webp`) et donne la couleur du sol de chacun, à recopier dans `Land.kt`. |
| `cartes.py` | Les objets des cartes d'activités, sans les lettres : l'application les écrit dans l'écriture de l'enfant. |
| `fleche.py` | La flèche verte de l'accueil : un pouf en peluche, à neuf instants de l'appui puis sous le vent de gauche et de droite. Les mêmes poils dans chaque image ; ils suivent le pouf avec un temps de retard. `fleche.py ranger` écrit aussi le mouvement qui relie les images (`res/raw/plush_motion.bin`), lu par `PlushArrow.kt`. |
| `icone.py` | L'icône de l'application, éveillée et endormie. Le lit de l'icône endormie (`icon_pillow`, `icon_quilt`, `icon_z`) est dans `objets_chambre.py` ; il ne va pas dans l'application tel quel. |
| `exporter.py` | Rogne et range les images dans l'application, et donne la place de chaque calque de Léo. |
| `etabli.py` | De quoi modeler vite un objet d'exercice : boîtes, tubes, plaques, pâte, matières, cadrage, ombre au sol. |
| `objets.py` | Rend les objets d'exercice, rangés par famille dans `objets_outils`, `_choses`, `_nature`, `_betes`, `_gens`, `_ville`, `_ecrits`, `_bruits`, `_suites`, `_paysages`, `_humeurs`, `_rangements`, `_chambre` (la lampe, le lit, le doudou et la fenêtre de Léo), `_portraits` (images de profil : les mêmes personnages cadrés sur leur tête, à rendre en 320), `_mots` (des mots illustrés, à côté des photos de l'imagier, à rendre en 640), `_longueurs` (l'écharpe, à rendre en 1600, et les pièces de la chenille, en 256, dans les quatre couleurs de l'application). |
| `objets.sh` | Les rend tous, quatre à la fois, chacun à sa taille, et reprend là où il s'était arrêté. |
| `planche_objets.py` | Les montre côte à côte, pour vérifier qu'ils se reconnaissent et ne se confondent pas. |
| `exporter_objets.py` | Adoucit les bords et les range dans l'application, sous le nom `dessin_*.webp` ; les portraits, sous le nom `avatar_*.webp` ; les mots, sur fond blanc, sous le nom `pic_*.webp` ; les longueurs, rognées à leurs bords, sous le nom `longueur_*.webp`. |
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
$P musicien.py out/leo 1000 72                              # de même ; essai rapide : musicien.py essai 300 8
$P cartes.py out/cartes 56 1.25                             # échantillons, agrandissement ; puis, si l'on veut, des noms d'objets
for c in nuage1 nuage2 soleil lune etoile; do $P ciel.py $c out/ciel/$c.png 72; done
for m in jour nuit; do for s in printemps ete automne hiver; do $P decor.py out/decor/${s}_$m.png 1600 20 $s $m; done; done
$P exporter.py out $R                                       # imprime les lignes de LeoPiece à recopier dans LeoDrawing.kt
$P objets.py out/icone 1080 32 icon_pillow icon_quilt icon_z   # le lit de l'icône endormie
$P icone.py out/leo out/icone $R
```

La flèche de l'accueil, onze images, quatre à la fois. Celles qu'on voit au repos font 1 080 pixels : plus petites que leur place à l'écran, elles seraient floues. Celles de l'appui passent vite, 810 suffisent :

```bash
printf '%s\n' '1080 24 0' '1080 24 9' '1080 24 10' '810 24 '{1..8} | FILS=1 xargs -P 4 -I{} sh -c "$P fleche.py rendre out/fleche {}"   # côté en pixels, échantillons, numéro de l'image
$P fleche.py ranger out/fleche ../../app/src/main/res
```

Les objets des exercices, tous ou quelques-uns :

```bash
./objets.sh out/objets 400 24                                # côté en pixels, échantillons
$P objets.py out/objets 400 24 paintbrush sponge             # pour n'en refaire que certains
$P objets.py out/objets 160 24 note_red note_blue note_green # les notes qui s'envolent : toutes petites
$P planche_objets.py out/objets planche.png 200 12           # côté d'une vignette, colonnes
$P exporter_objets.py out/objets
```

Les pays des jeux :

```bash
for p in printemps ete automne hiver plage champignons jungle lavande cerisiers tournesols ballons doux; do
  $P pays.py out/pays $p loin 60 40; $P pays.py out/pays $p pres 110 40   # pixels par mètre de Léo, échantillons
done
$P exporter_pays.py out/pays                                 # imprime les couleurs de sol à recopier dans Land.kt
```

Pour un essai rapide, baisser la taille et les échantillons (par exemple `leo.py essai 400 12`).

## À savoir avant de modifier

- **Léo garde son repère de 240 × 240** : les parties du corps à toucher (`LeoGames.kt`) et les livres s'y fient. `PaysageTest` vérifie que chaque calque garde ses proportions.
- **Chaque patte du musicien tourne autour d'un coude** dont la place est dans `LeoMusic.kt`, et le bout des deux longues pattes est dans `LeoPaws.kt` : déplacer un bras oblige à les changer. `leo_plays_everything` (`LeoParleEcranTest`) montre tous les gestes.
- **Le paysage est fait autour de Léo** : il se tient en (0, 0, 0) et mesure 2,4. Changer le cadrage de `decor.py` oblige à changer `FEET_ACROSS`, `FEET_DOWN` et `LEO_IN_LANDSCAPE` dans `HomeScenery.kt`.
- **Un pays boucle** : sa bande fait 26 mètres de Léo et tout ce qui dépasse d'un bord doit réapparaître à l'autre (`loop`). Léo s'arrête tous les 3,25 mètres : rien ne pousse à ces endroits-là (`slot`). Changer ces nombres oblige à changer `LONG` et `STRIDE` dans `Land.kt`. `PaysTest` vérifie qu'il n'y a pas de couture et que le sol a la bonne couleur.
- **Les paupières ne sont pas une image** : l'application recouvre les yeux avec la tête sans yeux. Bombées, elles donnent l'air endormi ; creusées, l'air fâché.
- Une face plate qui tombe pile sur la grille du modeleur se couvre de petites marches : la décaler d'un rien (voir `shape` dans `cartes.py`).
- **Un objet d'exercice se comprend seul** : une seule chose, entière, vue comme on la voit en vrai, de sa vraie couleur, sans trait ni symbole ajouté. Le juger sur `planche_objets.py` à 90 pixels, la taille d'une petite carte.
- **Rien ne flotte et rien ne se traverse** : la coquille sort du dos de l'escargot, l'abattant se détache du réservoir, la langue sort sous la lèvre. À vérifier en grand, sous l'angle du dessin. Ce qui se voit par terre (une flaque, des papiers) a besoin d'un vrai sol, qui remplit l'image.
- Créer les matières dans la fonction de l'objet, jamais au chargement du module : la scène est vidée avant chaque rendu.
- `window=(x, z, largeur)` fixe le cadrage : les images d'une même suite (balle, plante, rangements) doivent garder le même, sinon l'objet bouge d'une image à l'autre.
- **Le lit est en deux images**, le fond et le devant, et l'application glisse Léo entre les deux (`leoInBed`, dans `BookArt.kt`). Un objet invisible y fait son ombre : s'il traverse l'oreiller, l'endroit devient noir.
- **La fenêtre est un cadre vide** : l'application dessine le ciel dans son trou. Changer `HOLE` ou `band` oblige à changer `GLASS` et `WINDOW_RATIO` dans `NightArt.kt` ; le rendu imprime la place des deux coins (`REPÈRE`).
- `band=(haut, bas)` ne garde que ces lignes de l'image, pour un objet tout en largeur.
- Le miroir a besoin de `out/leo` (voir `leo.py`), et les écrits des objets qu'ils montrent : ils se rendent en dernier.
- Les articulations du garçon sont recopiées à la main dans `JOINTS` (`SchoolArt.kt`), et les places de la balle dans `BoardArt.kt` : changer le cadrage oblige à les changer.

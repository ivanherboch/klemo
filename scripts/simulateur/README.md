# Le simulateur d'enfants

Vingt et un enfants virtuels par classe jouent à Klémo, un mois ou toute une année scolaire, par la flèche verte, avec les **vraies règles** de l'application : choix des leçons, difficulté, erreurs, temps de jeu, acquis. Le simulateur connaît ce que chacun sait vraiment, ce qu'aucun historique réel ne dit.

Il sert à **comparer deux versions des règles avant de les mettre entre les mains d'un enfant**, et à repérer ce qui est trop facile, trop dur, répétitif ou jamais proposé.

**Il ne prouve rien sur un enfant réel** : les caractères et la vitesse d'apprentissage sont des hypothèses. L'écart entre deux versions compte plus que les valeurs, et l'historique d'un vrai enfant a le dernier mot (`scripts/historique.py`).

## Faire un nouveau diagnostic

Il faut Java 17 ou plus. Python : `python3 -m venv env && env/bin/pip install numpy pandas scipy`, hors du dépôt.

```bash
./simuler.sh essai              # 1 008 enfants, un mois chacun : quelques minutes, sur quatre cœurs
./simuler.sh annee 12 jours=300 # les mêmes, une année scolaire : plus d'un million de parties, un quart d'heure
python mesurer.py essai         # par classe, par caractère, leçons jamais vues, leçons répétitives
python carte.py essai           # leçons les plus dures, questions suspectes
```

Comparer une modification à la version publiée (depuis la 0.68.0 ; les plus anciennes se préparaient autrement) :

```bash
VERSION=v0.68.0 ./simuler.sh avant
./simuler.sh apres
python mesurer.py avant apres   # « + » ou « - » : l'écart ne tient pas au hasard ; « = » : on ne peut rien dire
```

`./simuler.sh essai 4` tire trois fois moins d'enfants : assez pour un premier coup d'œil.

## Avant de croire un résultat

1. **Dans d'autres mondes.** `./simuler.sh essai 12 monde=lent` : on y apprend deux fois moins vite ; `monde=oubli` : on y oublie bien plus vite ; `monde=plat` : on y apprend autant d'un jeu trop facile que d'un jeu à sa portée ; `monde=masse` : on y apprend autant en répétant le même jour qu'un autre jour ; `monde=marches` : une leçon y reste dure tant que celle d'en dessous n'est pas sue ; `monde=ecole` : l'enfant progresse aussi à l'école. Une modification qui n'aide que dans un seul monde tient à une hypothèse, pas à l'application.
2. **Par caractère.** Une moyenne qui monte peut cacher un enfant fragile qui perd. `enfants=fragile,pose` n'en fait jouer que quelques-uns.
3. **Que rien ne soit impossible.** `./simuler.sh ideal 4 parfait` : un enfant qui ne se trompe jamais joue cinq mois. Une leçon qu'il n'acquiert pas, personne ne peut l'acquérir : c'est ainsi qu'on a vu, en 0.67.0, que les syllabes et les mots ne pouvaient pas l'être par la flèche verte.

## Ce que le million de parties a montré (règles de la 0.73.1)

960 enfants virtuels pendant 300 jours : 1 152 520 parties, 14,7 millions de jeux.

- **Un acquis se perd trop facilement.** Chaque enfant en perd environ 23 par mois ; plus de 8 fois sur 10, il savait encore. Un succès avant la date de révision ne prouve rien, mais un échec ce jour-là compte.
- **La classe suivante n'est presque jamais proposée**, même à l'enfant en avance qui sait tout : une étourderie suffit à défaire « solide », et il y en a toujours une quelque part.
- **Après trois mois, la moitié des jeux ou plus sont trop faciles** (50 % au CP, 57 % en petite section) : l'enfant qui joue tous les jours sait presque toute sa classe. Mieux choisir n'y change rien. Même un choix parfait, qui lirait dans sa tête, ne fait savoir que 1 à 2 % de la classe en plus à trois mois.
- **Au CP, « lire un mot » et « lire une syllabe » reviennent 120 fois par mois chacun**, contre 14 pour les autres leçons : leur place est réservée à chaque partie.

Essayé sur 336 enfants, puis les quatre premières règles ensemble sur 336 autres pendant un an, et sur 160 dans chacun des six mondes ci-dessus : le sens est partout le même. Les quatre premières règles sont dans l'application depuis la 0.74.0 :

| Essai | Effet |
|---|---|
| Ne perdre un acquis que raté 4 fois dans les 8 derniers jeux | acquis perdus à tort divisés par deux ; pas plus d'acquis à tort |
| « Solide » ne se défait plus à la première étourderie (dans l'application, deux de suite le défont encore) | leçons solides à un an : 81 % au lieu de 66 % ; l'enfant à qui on propose la classe suivante sait en moyenne 99 % de la sienne, et 90 % au pire |
| Deux leçons de plus en cours, sauf en petite section | un mois après : 88 % de la classe vue au lieu de 82 % |
| CP : deux mots et deux syllabes par jour, puis la place va aux autres | 46 fois par mois au lieu de 119, et aussi bien sus |
| Écarté, car sans effet ou nuisible | revoir plus souvent ce qui est fragile ; donner plus de poids au non-acquis ; monter de niveau après deux réussites ; raccourcir la partie quand rien n'est à revoir ; adoucir davantage ; plafonner chaque leçon par jour ; un réglage à part pour qui joue rarement |

## Lire les mesures

| Mesure | Ce que c'est | Repère |
|---|---|---|
| `reussi` | jeux réussis du premier coup, hasard compris | vers 0,75 à 0,80 |
| `trop_facile`, `trop_dur` | il savait à plus de 90 %, à moins de 40 % | le moins possible |
| `a_sa_portee` | il savait entre 50 et 90 % : c'est là qu'il apprend | le plus possible |
| `seances_dures` | quatre jeux sur dix ratés, ou plus | le moins possible |
| `revu_en_7_jours` | questions déjà posées dans la semaine | le moins possible, surtout en petite section |
| `lecons_vues` | part des leçons de la classe vues en un mois | |
| `acquis`, `vraiment_su` | ce que Klémo dit acquis, ce que l'enfant sait vraiment | `acquis` reste au-dessous : Klémo est prudent |
| `acquis_a_tort` | dit acquis, mais pas su | presque zéro, toujours |

## Les fichiers

- `Enfants.kt` : les vingt et un caractères, ce qu'ils savent, comment ils apprennent et oublient. Pour en essayer un autre, l'ajouter à `TRAITS`.
- `Simulateur.kt` : leurs journées, leurs séances, leurs réponses. Il prépare une séance comme `SessionOpening.kt` et retient un résultat comme `Player.kt` : **si l'un des deux change, le changer aussi ici**.
- `simuler.sh` : compile `content/` tel quel avec le simulateur, sans Android, et fait jouer tout le monde dans `sorties/` (jamais dans le dépôt).
- `mesurer.py`, `carte.py` : les mesures, et la carte des niveaux (modèle de Rasch, corrigé de la chance).

`durs=fichier.tsv` donne au simulateur la dureté mesurée de certaines leçons (une par ligne : l'identifiant du savoir-faire, une tabulation, des logits), par exemple d'après un historique réel. **Un tel fichier vient d'un enfant : il ne va jamais dans le dépôt.**

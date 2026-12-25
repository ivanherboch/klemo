# La voix de Léo

Tout ce que Léo dit est enregistré d'avance avec **Alice**, une voix de synthèse (Supertonic 3 de Supertone, voix `F1`, licence OpenRAIL-M).
L'application n'a donc besoin ni d'Internet, ni d'une voix installée sur l'appareil. Seul un prénom rare est encore dit par la voix de l'appareil.

- `app/src/main/assets/voix/alice.txt` : une ligne par texte, « texte, tabulation, taille en octets ». Une ligne sans taille se dit comme la précédente (« lea ! » comme « léa ! »).
- `app/src/main/assets/voix/alice.bin` : les sons bout à bout, en paquets Opus de 20 ms précédés de leur taille.
- `Recordings.kt` retrouve une phrase, ou l'assemble quand elle contient des nombres ; `OggOpus.kt` l'emballe pour Android.

## Une phrase change ou s'ajoute

`ToutEstEnregistreTest` et les tests des écrans disent quels textes manquent. Ajouter chacun à `liste.tsv`, puis refaire les étapes ci-dessous : seules les prises absentes sont enregistrées.

## Un son est mauvais (bilan du banc d'écoute)

1. Changer dans `liste.tsv` l'orthographe donnée à Alice (dernière colonne), sans toucher au texte de l'application. Elle lit « bille » comme « bil » : on lui écrit « biye ».
2. Refaire ce seul son avec `courts.py`, puis `ranger.py`.

## Les étapes

`KLEMO_VOIX` désigne le dossier de travail, hors du dépôt : il contient les modèles et les prises (plusieurs gigaoctets).

| Script | Rôle |
|---|---|
| `enregistrer.py` | Alice lit `liste.tsv`, plusieurs phrases à la fois |
| `courts.py` | Lettres, syllabes et mots courts : plusieurs orthographes et plusieurs prises de chacun, seuls ou dans une phrase dont on garde le mot |
| `oreilles.py` | Deux outils indépendants écrivent les sons qu'ils entendent ; une prise n'est juste que si les deux entendent ce qui est attendu |
| `phrases.py` | Même contrôle pour les phrases, et choix de la meilleure prise |
| `ranger.py` | Coupe les silences, égalise le volume, écrit `alice.txt` et `alice.bin` |

Contrôle : `Cnam-LMSSC/wav2vec2-french-phonemizer` (MIT) et `facebook/wav2vec2-lv-60-espeak-cv-ft` (Apache 2.0), utilisés hors de l'application.
Sons attendus : eSpeak NG, avec quelques corrections dans `courts.py`.

**À savoir** : ces outils repèrent un son faux, pas une intonation peu naturelle. L'oreille de l'auteur a le dernier mot.

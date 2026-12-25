# La voix de Léo

Tout ce que Léo dit est enregistré d'avance avec **Alice**, une voix de synthèse (Supertonic 3 de Supertone, voix `F1`, licence OpenRAIL-M).
L'application n'a donc besoin ni d'Internet, ni d'une voix installée. Seul un prénom rare est encore dit par la voix de l'appareil.

- `app/src/main/assets/voix/alice.txt` : une ligne par texte, « texte, tabulation, taille en octets ». Une ligne sans taille se dit comme la précédente (« lea! » comme « léa! »).
- `app/src/main/assets/voix/alice.bin` : les sons bout à bout, en paquets Opus de 20 ms précédés de leur taille.
- `Recordings.kt` retrouve une phrase, ou l'assemble quand elle contient des nombres ; `OggOpus.kt` l'emballe pour Android.
- `liste.tsv` : le texte de l'application (le dernier signe donne le ton), ce qu'Alice lit, les sons attendus (vide pour un prénom).

Alice lit mal certains mots : « bille » devient « bil », « M » devient « monsieur ». `liste.tsv` lui donne une orthographe qui se lit juste (« biye », « aime »),
**sans rien changer au texte de l'application**.

## Installer

```bash
python3 -m venv env && env/bin/pip install supertonic torch transformers huggingface_hub scipy soundfile   # et ffmpeg
```

Les modèles se téléchargent au premier lancement (environ 2 Go), hors du dépôt.

## Un son est jugé mauvais (bilan du banc d'écoute)

1. Dans `liste.tsv`, changer la deuxième colonne ; plusieurs essais se séparent par « | » : `bille.	biye|biie|bi-ye	bij`.
2. `python alice.py refaire "bille."` enregistre plusieurs prises de chaque essai, garde la plus juste et la range dans l'application.
3. `python alice.py ecouter "bille." bille.ogg` sort le son, pour l'écouter ou l'envoyer à l'auteur.

## Une phrase change ou s'ajoute

`ToutEstEnregistreTest` et les tests des écrans disent quels textes manquent. Ajouter chacun à `liste.tsv` (en minuscules, la dernière ponctuation collée), puis :

```bash
python alice.py manque   # ce qui reste à enregistrer
python alice.py faire
```

## Le contrôle

Deux outils indépendants écrivent les sons qu'ils entendent (`oreilles.py`) : `Cnam-LMSSC/wav2vec2-french-phonemizer` (MIT) et
`facebook/wav2vec2-lv-60-espeak-cv-ft` (Apache 2.0). Ils se trompent aussi : le premier entend toujours « kwatorze » et « y a-t-eil ».
Une prise n'est suspecte que si aucun des deux n'entend ce qui est attendu.

**À savoir** : ils repèrent un son faux, pas une intonation peu naturelle. L'oreille de l'auteur a le dernier mot.

# La voix de Léo

Tout ce que Léo dit est enregistré d'avance avec **Clara**, une voix de synthèse (Supertonic 3 de Supertone, voix `F2`, licence OpenRAIL-M).
L'application n'a donc besoin ni d'Internet, ni d'une voix installée. Seul un prénom rare est encore dit par la voix de l'appareil.

- `app/src/main/assets/voix/leo.txt` : une ligne par texte, « texte, tabulation, taille en octets ». Une ligne sans taille se dit comme la précédente (« lea! » comme « léa! »).
- `app/src/main/assets/voix/leo.bin` : les sons bout à bout, en paquets Opus de 20 ms précédés de leur taille.
- `app/src/main/assets/voix/levres.bin` : la forme des lèvres de Léo pendant chaque son, toutes les 20 ms, dans le même ordre.
- `Recordings.kt` retrouve une phrase, ou l'assemble quand elle contient des nombres ; `OggOpus.kt` l'emballe pour Android.
- `liste.tsv` : le texte de l'application (le dernier signe donne le ton), ce que Clara lit, les sons attendus (vide pour un prénom).

Clara lit mal certains mots : « bille » devient « bil », « M » devient « monsieur ». `liste.tsv` lui donne une orthographe qui se lit juste (« biye », « aime »),
**sans rien changer au texte de l'application**.

Clara parle vite : `VITESSE = 0.84` dans `voix.py` lui donne le rythme que les enfants connaissaient déjà (0.92 pour l'ancienne voix, à durée égale).

## Installer

```bash
python3 -m venv env && env/bin/pip install supertonic torch transformers huggingface_hub scipy soundfile   # et ffmpeg
```

Les modèles se téléchargent au premier lancement (environ 2 Go), hors du dépôt.

## Un son est jugé mauvais (bilan du banc d'écoute)

1. Dans `liste.tsv`, changer la deuxième colonne ; plusieurs essais se séparent par « | » : `bille.	biye|biie|bi-ye	bij`.
2. `python voix.py refaire "bille."` enregistre plusieurs prises de chaque essai, garde la plus juste et la range dans l'application.
3. `python voix.py ecouter "bille." bille.ogg` sort le son, pour l'écouter ou l'envoyer à l'auteur.

L'auteur n'a rien à noter : dans la nouvelle version, ce son revient tout seul en tête du banc d'écoute, dans « D'abord ».

## Ce que le banc d'écoute propose « D'abord »

Les auditeurs laissent passer une voyelle déformée : ils ne distinguent pas « o » de « ɔ », et ont accepté « luin » pour « loin », « meille » pour « mail », « reuse » pour « rose ». Pour un son jugé mauvais à l'oreille, faire beaucoup de prises, mesurer F1 et F2 (`praat-parselmouth`) et garder celle qui ressemble aux sons validés : « foin » pour « loin », « rail » pour « mail », « ose » pour « rose ». `voix.py poser` met la prise choisie à sa place.

`douteux.py` fait réécouter par les deux auditeurs les sons du banc, tels qu'ils sont dans l'application, et range ceux où ils hésitent dans `app/src/main/assets/voix/douteux.txt`.
À refaire quand plusieurs sons ont changé ; les trois parts se lancent en même temps.

```bash
BANC=/tmp/banc.txt ./gradlew :app:testDebugUnitTest --tests '*VoiceCatalogTest'
for i in 0 1 2; do python douteux.py ecouter /tmp/banc.txt notes $i 3 & done; wait
python douteux.py ranger /tmp/banc.txt notes
```

## Une phrase change ou s'ajoute

`ToutEstEnregistreTest` et les tests des écrans disent quels textes manquent. Ajouter chacun à `liste.tsv` (en minuscules, la dernière ponctuation collée), puis :

```bash
python voix.py manque   # ce qui reste à enregistrer
python voix.py faire
python levres.py faire && python levres.py ranger   # les lèvres des sons nouveaux ou refaits
```

## Les lèvres

`levres.py` fait écouter chaque son à l'auditeur français de `oreilles.py`, qui dit ce qu'il entend toutes les 20 ms : m, a, m, an. Chaque son du français a sa forme parmi quatorze (`LipShape` dans `Lips.kt`) :
lèvres fermées pour p, b, m, rondes pour o et ou, étirées pour i… Léo articule donc ce que Clara prononce vraiment, pas ce qui est écrit. `LeoMouth.kt` dessine la bouche et glisse d'une forme à l'autre.

**À refaire après tout nouvel enregistrement** (`faire`, `refaire`, `poser`) : `LeoParleTest` échoue tant qu'un son n'a pas ses lèvres. Seuls les sons nouveaux sont réécoutés, à condition de garder le dossier `KLEMO_LEVRES`.
`python levres.py voir "maman."` montre les lèvres d'un texte.

## Un son tenu

« Elle fait : sss » : Clara ne sait pas dire une consonne seule. Le son est pris au milieu d'un mot, prolongé, puis rangé tel quel : `python voix.py poser "sss," son.wav 0.45` (le dernier nombre est le volume).
Dans `liste.tsv`, sa deuxième colonne vaut « (son tenu) » : ne pas le refaire. V et J ne donnent rien de sûr ; ils ne se disent que dans un mot.

## Les liaisons

Un mot que Léo cite ne se lie pas à celui d'avant : « comme dans… avion », jamais « dans z-avion ». Un nom au singulier non plus : « en quel mois est-ce que ».

- Dans la deuxième colonne, « … » ou « : » pose une pause, que `voix.py` ramène à un quart de seconde ; un mot de même son mais sans liaison marche aussi (« dent » pour « dans », « moi » pour « mois »).
- Dans la troisième, les sons attendus n'ont pas de « z » : écrits avec, ils feraient choisir la prise fautive. Le contrôle écarte de lui-même un « z » en trop.
- Les liaisons normales restent : « un avion », « les oiseaux », « deux heures ».

## Le contrôle

Deux outils indépendants écrivent les sons qu'ils entendent (`oreilles.py`) : `Cnam-LMSSC/wav2vec2-french-phonemizer` (MIT) et
`facebook/wav2vec2-lv-60-espeak-cv-ft` (Apache 2.0). Ils se trompent aussi : le premier entend toujours « kwatorze » et « y a-t-eil ».
Une prise n'est suspecte que si aucun des deux n'entend ce qui est attendu. Le premier invente parfois une liaison là où il n'y a qu'un silence.

**À savoir** : ils repèrent un son faux, pas une intonation peu naturelle. L'oreille de l'auteur a le dernier mot.

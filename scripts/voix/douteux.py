"""Fait réécouter par les deux auditeurs les sons du banc d'écoute, tels qu'ils sont dans l'application, et range les plus douteux : l'auteur les juge en premier.

    BANC=/tmp/banc.txt ./gradlew :app:testDebugUnitTest --tests '*VoiceCatalogTest'     écrit la liste des sons du banc
    python douteux.py ecouter /tmp/banc.txt notes 0 3     le premier tiers ; lancer 0, 1 et 2 en même temps
    python douteux.py ranger /tmp/banc.txt notes          écrit app/src/main/assets/voix/douteux.txt, le plus douteux d'abord

Le doute d'un son : à quel point les auditeurs entendent autre chose que ce qui est attendu (voir `defaut` dans voix.py). S'ils sont d'accord entre eux
contre ce qui est attendu, le doute compte double : un auditeur seul se trompe souvent.
"""
import glob, json, os, subprocess, sys, tempfile
import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import voix

SORTIE = os.path.join(voix.VOIX, "douteux.txt")
SEUIL = 1.8


def entendre(octets):
    """Le son en 16 000 Hz."""
    with tempfile.NamedTemporaryFile(suffix=".ogg") as f:
        voix.ecrire_ogg(voix.deranger(octets), f.name)
        brut = subprocess.run(["ffmpeg", "-v", "error", "-i", f.name, "-f", "f32le", "-ac", "1", "-ar", "16000", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(brut, np.float32).copy()


def banc(fichier):
    """[(ce qui se dit, le nom de l'enregistrement)]"""
    return [l.split("\t") for l in open(fichier, encoding="utf-8").read().split("\n") if l]


def main():
    quoi = sys.argv[1]
    if quoi == "ecouter":
        import torch
        from oreilles import ecouter, sons
        torch.set_num_threads(1)
        fichier, notes, part, parts = sys.argv[2], sys.argv[3], int(sys.argv[4]), int(sys.argv[5])
        os.makedirs(notes, exist_ok=True)
        paquet, attendus = voix.lire_paquet(), {l[0]: l[2] for l in voix.liste()}
        egal = lambda w: w / np.sqrt((w ** 2).mean()) * 0.1
        avant, apres = (egal(entendre(paquet[next(k for k in paquet if k.startswith(debut) and k.endswith(".") and paquet[k] and len(k) < 28)])) for debut in ("écoute ", "regarde "))
        with open(os.path.join(notes, f"{part}.jsonl"), "w", encoding="utf-8") as f:
            for _, texte in banc(fichier)[part::parts]:
                voulus = sons(attendus[texte])
                f.write(json.dumps([texte, "".join(voulus), ecouter(entendre(paquet[texte]), voulus, avant, apres)], ensure_ascii=False) + "\n")
                f.flush()
    elif quoi == "ranger":
        doutes, dits = {}, {cle: dit for dit, cle in banc(sys.argv[2])}
        for fichier in glob.glob(os.path.join(sys.argv[3], "*.jsonl")):
            for ligne in open(fichier, encoding="utf-8"):
                texte, voulus, entendus = json.loads(ligne)
                doute = min(regret for regret, _ in entendus) * 2 + max(regret for regret, _ in entendus) * 0.5
                if len({mots for _, mots in entendus}) == 1 and entendus[0][1] != voulus:
                    doute *= 2
                doutes[dits[texte]] = (doute, voulus, entendus)
        ordre = sorted((t for t in doutes if doutes[t][0] >= SEUIL), key=lambda t: -doutes[t][0])
        for t in ordre:
            print(f"{doutes[t][0]:6.1f}  {t:18} attendu {doutes[t][1]:12} entendu {doutes[t][2]}")
        with open(SORTIE, "w", encoding="utf-8") as f:
            f.write("".join(t + "\n" for t in ordre))
        print(len(ordre), "douteux sur", len(doutes))


if __name__ == "__main__":
    main()

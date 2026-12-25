"""Deux auditeurs indépendants écrivent les sons qu'ils entendent dans une prise.

`ecouter(son, attendu)` rend, pour chacun, (regret, sons entendus). Un regret de 0 : ils entendent exactement ce qui est attendu.
Un son seul est difficile à juger : il est glissé entre deux vraies phrases de la même voix (« Écoute bien. », « Voilà. »).
"""
import json, os, unicodedata as U
import numpy as np, torch
from huggingface_hub import snapshot_download
from transformers import AutoModelForCTC

AUDITEURS = os.environ.get("KLEMO_OREILLES", "Cnam-LMSSC/wav2vec2-french-phonemizer,facebook/wav2vec2-lv-60-espeak-cv-ft").split(",")
# Ce que les deux modèles écrivent autrement mais qui s'entend pareil.
PAREIL = {"ɑ": "a", "ɐ": "a", "ə": "ø", "œ": "ø", "ɔ": "o", "ɹ": "r", "ɾ": "r", "ʁ": "r", "ɡ": "g", "ʊ": "u", "ɪ": "i", "ʀ": "r", "x": "r", "χ": "r"}
NASALES = {"a\u0303": "ɑ̃", "ɑ\u0303": "ɑ̃", "œ\u0303": "ɛ̃", "ɛ\u0303": "ɛ̃", "ɔ\u0303": "ɔ̃", "o\u0303": "ɔ̃"}


def classe(son):
    son = U.normalize("NFD", son.replace("ː", ""))
    return NASALES.get(son) or PAREIL.get(U.normalize("NFC", son), U.normalize("NFC", son))


def sons(texte):
    """« ʃɑ̃ » devient [« ʃ », « ɑ̃ »]."""
    out = []
    for c in U.normalize("NFD", texte.replace(" ", "")):
        if c == "\u0303" and out:
            out[-1] += c
        else:
            out.append(c)
    return [classe(x) for x in out]


class Oreille:
    def __init__(self, nom):
        dossier = nom if os.path.isdir(nom) else snapshot_download(nom, allow_patterns=["*.json", "*.safetensors", "pytorch_model.bin"])
        modele = AutoModelForCTC.from_pretrained(dossier).eval()
        self.modele = torch.ao.quantization.quantize_dynamic(modele, {torch.nn.Linear}, dtype=torch.qint8)
        vocab = json.load(open(os.path.join(dossier, "vocab.json")))
        vocab = vocab.get("fr-fr", vocab) if isinstance(next(iter(vocab.values())), dict) else vocab
        rien = vocab.get("[PAD]", vocab.get("<pad>"))
        groupes = {}
        for t, i in vocab.items():
            if (t.startswith("[") and t != "[PAD]") or t in ("<s>", "</s>", "<unk>"):
                continue
            groupes.setdefault("_" if i == rien or t == "|" else ("~" if t == "\u0303" else classe(t)), []).append(i)
        self.noms = ["_"] + [k for k in groupes if k != "_"]
        self.groupes = [groupes[k] for k in self.noms]
        self.numero = {k: i for i, k in enumerate(self.noms)}

    def probabilites(self, x):
        x = (x - x.mean()) / (x.std() + 1e-7)
        with torch.no_grad():
            l = self.modele(torch.tensor(x[None], dtype=torch.float32)).logits[0].log_softmax(-1)
        return torch.stack([torch.logsumexp(l[:, g], 1) for g in self.groupes], 1).log_softmax(1)

    def numeros(self, attendus):
        out = []
        for s in attendus:
            if s in self.numero:
                out.append(self.numero[s])
            elif s in ("ɑ̃", "ɛ̃", "ɔ̃"):
                out += [self.numero[classe(s[0])], self.numero["~"]]
            elif s == "ɲ":
                out += [self.numero["n"], self.numero["j"]]
        return out

    def cout(self, l, ids):
        if not ids:
            return -l[:, 0].sum().item()
        return torch.nn.functional.ctc_loss(l[:, None], torch.tensor([ids]), torch.tensor([len(l)]), torch.tensor([len(ids)]), blank=0, reduction="sum").item()

    def entendre(self, l):
        out, avant = [], -1
        for i in l.argmax(1).tolist():
            if i != avant and i:
                out.append(i)
            avant = i
        return out


_oreilles = None


def ecouter(son, attendu, avant, apres):
    """[son], [avant] et [apres] : 16 000 Hz, mono. [attendu] : liste de `sons`."""
    global _oreilles
    _oreilles = _oreilles or [Oreille(n) for n in AUDITEURS]
    fort = np.abs(son) > 0.02 * np.abs(son).max()
    son = son / np.sqrt((son[fort] ** 2).mean()) * 0.1
    blanc = np.zeros(3200, np.float32)
    x = np.concatenate([blanc, avant, blanc, son, blanc, apres, blanc]).astype(np.float32)
    debut = 6400 + len(avant)
    out = []
    for o in _oreilles:
        l = o.probabilites(x)[max(0, debut // 320 - 4):(debut + len(son)) // 320 + 5]
        entendu = o.entendre(l)
        voulu = o.cout(l, o.numeros(attendu))
        out.append((round(max(0.0, voulu - min(voulu, o.cout(l, entendu))), 2), "".join(o.noms[i] for i in entendu).replace("~", "\u0303")))
    return out

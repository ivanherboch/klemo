"""Rassemble tous les tracés en tableaux [échantillon, trait, point, xy].

    python scripts/lecteur/data.py DOSSIER

DOSSIER contient `ujipenchars2.txt` et `qd/*.ndjson` (voir docs/ardoise-magique.md) ; il reçoit `data.pkl`.
"""
import glob, json, pathlib, pickle, sys, unicodedata
import numpy as np
import shapes
REPO = pathlib.Path(__file__).resolve().parents[2]
K, N = 6, 32
CLASSES = list('ABCDEFGHIJKLMNOPQRSTUVWXYZ') + list('123456789') + ['']
CID = {c: i for i, c in enumerate(CLASSES)}; NONE = CID['']
MIRROR = [CID[c] for c in 'BCDEFGKNQRS']          # à l'envers, ce n'est plus une lettre
UJI_NOT = list('abdeghnqr') + list('!?"$%\'<>@&;=*#') + ['¿', '¡', '€', 'ñ', 'ª']

def resample(p):
    p = np.asarray(p, float); d = np.r_[0, np.cumsum(np.hypot(*np.diff(p, axis=0).T))] if len(p) > 1 else np.zeros(1)
    if d[-1] < 1e-6: return np.repeat(p[:1], N, 0)
    t = np.linspace(0, d[-1], N); return np.stack([np.interp(t, d, p[:, 0]), np.interp(t, d, p[:, 1])], 1)

def pack(strokes):
    """Un tracé, ramené à une boîte de côté 1 centrée en 0."""
    if len(strokes) > K: return None
    a = np.concatenate(strokes); lo, hi = a.min(0), a.max(0); s = max((hi-lo).max(), 1e-6); c = (lo+hi)/2
    X = np.zeros((K, N, 2), np.float32); M = np.zeros(K, np.float32)
    for i, st in enumerate(strokes): X[i] = resample((np.asarray(st)-c)/s); M[i] = 1
    return X, M

def uji(path):
    words = []; cur = None
    for l in open(path, encoding='utf-8', errors='replace'):
        w = l.split()
        if l.startswith('WORD'): cur = (w[1], w[2], []); words.append(cur)
        elif w and w[0] == 'POINTS': v = np.array(w[3:], float); cur[2].append(v.reshape(-1, 2))
    return words

def base(ch): return unicodedata.normalize('NFD', ch)[0]

def load(S):
    """Un quart des personnes, et 60 dessins par sujet, ne servent qu'à vérifier."""
    syn, real, val, none, noneval = [], [], [], [], []
    k = shapes.klemo(REPO/'app/src/main/java/com/ivanherboch/klemo/content/LetterStrokes.kt')
    for ch, st in k.items(): syn += [(CID[base(ch).upper()], pack(st), 3 if base(ch) == ch else 0.4)]
    for ch, forms in shapes.allographs().items():
        for st in forms: syn.append((CID[ch], pack(st), 4/len(forms)))
    words = uji(S+'/ujipenchars2.txt'); writers = sorted({w[1].rsplit('-', 1)[0].split('_', 1)[1] for w in words})
    rng = np.random.RandomState(7); held = set(rng.choice(writers, 15, replace=False))
    for ch, who, st in words:
        p = pack(st); wr = who.rsplit('-', 1)[0].split('_', 1)[1]
        if p is None: continue
        b = base(ch)
        if b in CID and b != '1' and ch != 'Ñ' and (b.isupper() or b.isdigit()): (val if wr in held else real).append((CID[b], p, 1.0 if ch == b else 0.3))
        elif ch in UJI_NOT: (noneval if wr in held else none).append((NONE, p, 1.0))
    qd, qv = [], []
    for f in sorted(glob.glob(S+'/qd/*.ndjson')):
        n = 0
        for l in open(f):
            try: d = json.loads(l)
            except ValueError: continue
            if not d['recognized'] or len(d['drawing']) > K: continue
            p = pack([np.array(s, float).T for s in d['drawing']]); n += 1
            (qv if n <= 60 else qd).append((NONE, p, 1.0))
            if n >= 1500: break
    nothing = [(NONE, pack(st), 1.0) for st in shapes.nothing()]
    def arr(l):
        l = [a for a in l if a[1] is not None]; return np.array([a[0] for a in l]), np.stack([a[1][0] for a in l]), np.stack([a[1][1] for a in l]), np.array([a[2] for a in l], np.float64)
    return dict(syn=arr(syn), real=arr(real), val=arr(val), none=arr(none), noneval=arr(noneval), qd=arr(qd), qv=arr(qv), nothing=arr(nothing), held=sorted(held))
if __name__ == '__main__':
    d = load(sys.argv[1]); pickle.dump(d, open(sys.argv[1]+'/data.pkl', 'wb')); print({k: (len(v[0]) if k != 'held' else v) for k, v in d.items()})

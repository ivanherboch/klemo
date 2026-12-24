"""Rassemble tous les tracés en tableaux [échantillon, trait, point, xy].

    python scripts/lecteur/data.py DOSSIER

DOSSIER contient `ujipenchars2.txt`, `pendigits-orig.tra`, `qd/*.ndjson` et `fonts/*.ttf` (voir docs/ardoise-magique.md) ; il reçoit `data.pkl`.
Une lettre n'a qu'une classe, qu'elle soit écrite en capitale, en script ou en cursive.
"""
import glob, json, pathlib, pickle, string, sys, unicodedata
import numpy as np
import glyphs, shapes
REPO = pathlib.Path(__file__).resolve().parents[2]
K, N = 6, 32
CLASSES = list(string.ascii_lowercase) + list('123456789') + ['carré', 'triangle', '']
CID = {c: i for i, c in enumerate(CLASSES)}; NONE = CID['']; SQUARE, TRIANGLE = CID['carré'], CID['triangle']
MIRROR = 'BCDEFGKNRSacehks'                       # à l'envers, ce n'est plus une lettre
UJI_NOT = list('!?"$%\'<>@&;=*#') + ['¿', '¡', '€']
SHAPES = {'square': SQUARE, 'triangle': TRIANGLE, 'circle': CID['o']}    # un cercle, un O et un zéro sont le même tracé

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

def pendigits(path):
    """Des chiffres écrits au stylet par 30 personnes."""
    out = []; pen = False
    for l in open(path, encoding='latin-1'):
        w = l.split()
        if l.startswith('.SEGMENT'): out.append((w[-1].strip('"'), []))
        elif l.startswith('.PEN_DOWN'): out[-1][1].append([]); pen = True
        elif l.startswith('.PEN_UP'): pen = False
        elif pen and len(w) == 2: out[-1][1][-1].append((float(w[0]), -float(w[1])))
    return [(c, [np.array(p) for p in st if p]) for c, st in out]

def base(ch): return unicodedata.normalize('NFD', ch)[0]

def load(S):
    """Un quart des personnes, et 60 dessins par sujet, ne servent qu'à vérifier. Un échantillon : classe, tracé, poids, comment il est écrit."""
    syn, real, val, none, noneval = [], [], [], [], []
    k = shapes.klemo(REPO/'app/src/main/java/com/ivanherboch/klemo/content/LetterStrokes.kt')
    for ch, st in k.items(): syn.append((CID[base(ch).lower()], pack(st), 3 if base(ch) == ch else .4, base(ch).upper()))
    for ch, forms in shapes.allographs().items():
        for st in forms: syn.append((CID[ch.lower()], pack(st), 4/len(forms), ch))
    fonts = sorted(glob.glob(S+'/fonts/*.ttf'))
    for f in fonts:
        for ch, st in glyphs.letters(f, string.ascii_letters + '123456789').items(): syn.append((CID[ch.lower()], pack(st), (6 if ch.islower() else 1.5)/len(fonts), ch))
    rng = np.random.RandomState(7)
    for c, make in ((SQUARE, shapes.quadrilateral), (TRIANGLE, shapes.triangle)): syn += [(c, pack(make(rng)), 1/600, '') for _ in range(600)]
    words = uji(S+'/ujipenchars2.txt'); writers = sorted({w[1].rsplit('-', 1)[0].split('_', 1)[1] for w in words}); held = set(np.random.RandomState(7).choice(writers, 15, replace=False))
    for ch, who, st in words:
        p = pack(st); test = who.rsplit('-', 1)[0].split('_', 1)[1] in held; b = base(ch); c = b.lower()
        if c in CID and b != '1' and ch not in 'ñÑ' and b.isascii(): (val if test else real).append((CID[c], p, 1. if ch == b else .3, b))
        elif ch in UJI_NOT: (noneval if test else none).append((NONE, p, 1., ''))
    digits = [(CID[c], pack(st), .25, c) for c, st in pendigits(S+'/pendigits-orig.tra') if c != '0']
    val += [d for i, d in enumerate(digits) if i % 25 == 0]; real += [d for i, d in enumerate(digits) if i % 25]
    qd, qv = [], []
    for f in sorted(glob.glob(S+'/qd/*.ndjson')):
        n = 0; what = pathlib.Path(f).stem; c = SHAPES.get(what, NONE)
        if what == 'diamond': continue                                                  # un carré penché, ou une pierre précieuse
        for l in open(f):
            try: d = json.loads(l)
            except ValueError: continue
            if not d['recognized'] or len(d['drawing']) > K: continue
            p = pack([np.array(s, float).T for s in d['drawing']]); n += 1; one = (c, p, 1. if c == NONE else .02 if c == CID['o'] else .05, '')
            if c == NONE: (qv if n <= 60 else qd).append(one)
            else: (val if n <= 200 else real).append(one)
            if n >= 1500: break
    nothing = [(NONE, pack(st), 1., '') for st in shapes.nothing()]
    def arr(l):
        l = [a for a in l if a[1] is not None]; return np.array([a[0] for a in l]), np.stack([a[1][0] for a in l]), np.stack([a[1][1] for a in l]), np.array([a[2] for a in l], np.float64), np.array([a[3] for a in l])
    return dict(syn=arr(syn), real=arr(real), val=arr(val), none=arr(none), noneval=arr(noneval), qd=arr(qd), qv=arr(qv), nothing=arr(nothing), held=sorted(held))
if __name__ == '__main__':
    d = load(sys.argv[1]); pickle.dump(d, open(sys.argv[1]+'/data.pkl', 'wb')); print({k: (len(v[0]) if k != 'held' else v) for k, v in d.items()})

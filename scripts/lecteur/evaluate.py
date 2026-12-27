"""Mesure ce que Léo lirait, avec les mêmes règles que `InkReader.guess` (MagicSlate.kt).

    python scripts/lecteur/evaluate.py DOSSIER [HOPED CLEAR CERTAIN TWIN TURNED_MORE TURNED_TWIN]
"""
import collections, pickle, sys, numpy as np, jax, jax.numpy as jnp
from data import *; import model as m
S = sys.argv[1]; HOPED, CLEAR, CERTAIN, TWIN, MORE, MORE_TWIN = [float(a) for a in sys.argv[2:8]] or (.05, .5, .85, .15, 1.5, 1.2)
d = pickle.load(open(S+'/data.pkl', 'rb')); p = pickle.load(open(S+'/params.pkl', 'rb')); rng = np.random.RandomState(11)
pairs = lambda s: {(CID[a[0]], CID[a[1]]) for a in s.split()}
SAME, TURNED = pairs('il li i1 l1 1i 1l s5 5s z2 2z g9 q9 9g 9q gq qg b6 6b'), pairs('bd db pq qp 9p 2s s2 sz zs 5s s5'); ONE_WAY = {CID[c] for c in 'bdpqszcefgknrjl'}; TWINS = {CID[c] for c in 'bdpq'}
f = jax.jit(lambda X, M: jax.nn.softmax(m.apply(p, m.raster(X, M, jnp.ones(len(X))))))
def run(X, M):
    n = -len(X) % 240; X, M = (np.concatenate([a, np.repeat(a[:1], n, 0)]) for a in (X, M))
    return np.concatenate([np.asarray(f(X[i:i+240], M[i:i+240])) for i in range(0, len(X), 240)])[:len(X)-n]
def scores(X, M): T = X.copy(); T[..., 0] *= -1; return run(X, M), run(T, M)
def guess(s, t, hoped=-1):
    """(signe lu, à l'envers ?, signe qui lui ressemble) ; NONE : un dessin ; None : Léo ne sait pas."""
    b, c = np.argsort(-s)[:2]
    if hoped in ONE_WAY and t[hoped] >= CLEAR and t[hoped] > s[hoped] * (MORE_TWIN if hoped in TWINS else MORE): return hoped, True, None
    if hoped >= 0 and (s[hoped] >= HOPED or (b, hoped) in SAME and s[b] >= CLEAR): return hoped, False, None
    if hoped >= 0 and t[hoped] >= CLEAR and (s[b] < CLEAR or (b, hoped) in TURNED): return hoped, True, None
    if b < NONE and c < NONE and s[c] >= TWIN and s[b]+s[c] >= CLEAR: return b, False, c
    if b < NONE and s[b] >= CLEAR: return b, False, None
    k = t.argmax()
    if (b == NONE or s[b] < .5) and t[k] >= CERTAIN and k in ONE_WAY: return k, True, None
    return (NONE if b == NONE else None), False, None
n = lambda i: '?' if i is None else CLASSES[i] or '-'
def table(name, y, s, t, hoped=None, wrong=True):
    g = [guess(*a) for a in zip(s, t, np.full(len(y), -1) if hoped is None else hoped)]
    ok = np.array([not a[1] and b in (a[0], a[2]) for a, b in zip(g, y)]); both = np.mean([a[2] is not None and b in (a[0], a[2]) for a, b in zip(g, y)]); quiet = np.array([a[0] in (None, NONE) for a in g])
    print(f'{name:42s} n={len(y):5d} | juste {ok.mean():.3f}' + (f' (dont deux noms {both:.3f})' if hoped is None else ' '*24) + f' | autre chose {(~ok & ~quiet).mean():.3f} | se tait {(quiet & ~ok).mean():.3f}')
    if wrong: print('    ', *[f'{k}:{v}' for k, v in collections.Counter(f'{n(a)}→{n(b[0])}{"*" if b[1] else ""}' for a, b, o, q in zip(y, g, ok, quiet) if not o and not q).most_common(14)])
def other(y): return np.array([rng.choice([k for k in (range(26) if a < 26 else range(26, 35) if a < 35 else (SQUARE, TRIANGLE, CID['o'])) if k != a]) for a in y])
def every(name, y, X, M, wrong=True):
    s, t = scores(X, M); table(name + ', libres', y, s, t, None, wrong); table('  … attendus', y, s, t, y, False)
    o = other(y); g = [guess(*a) for a in zip(s, t, o)]; print(f'       un autre signe est attendu : accepté à tort {np.mean([a[0] == b for a, b in zip(g, o)]):.3f}, dont à l\'envers {np.mean([a[0] == b and a[1] for a, b in zip(g, o)]):.3f}')
y, X, M, w, how = d['val']; plain = w > .3; big, small, digit = np.char.isupper(how), np.char.islower(how), np.char.isdigit(how)
for name, keep in (('Adultes, capitales', big & plain), ('Adultes, minuscules', small & plain), ('Adultes, lettres accentuées', (big | small) & ~plain), ('Adultes, chiffres', digit & plain), ('Carrés et rectangles', y == SQUARE), ('Triangles', y == TRIANGLE), ('Cercles', (y == CID['o']) & (how == ''))): every(name, y[keep], X[keep], M[keep])
ys, Xs, Ms, ws, hs = d['syn']; q = ws/np.bincount(ys, ws, minlength=len(CLASSES))[ys]; i = rng.choice(len(ys), 2400, p=q/q.sum())
for level in (1., 1.5, 2.):
    Xd = np.asarray(m.distort(jax.random.PRNGKey(int(level*10)), jnp.array(Xs[i]), jnp.array(Ms[i]), jnp.full(len(i), level))); every(f'Petite main (déformation {level})', ys[i], Xd, Ms[i], level > 1)
assert guess(*[np.eye(len(CLASSES))[CID['b']]*v for v in (.45, .60)], CID['b']) == (CID['b'], True, None)      # un « b » retourné n'est plus accepté pour un « b »
for title, forms in (("Capitales", 'BCDEFGJKLNPQRSZ'), ("Minuscules", 'bcdefgjkpqrsz')):
  flip = np.isin(how, list(forms)); T = X[flip].copy(); T[..., 0] *= -1; s, t = scores(T, M[flip]); g = [guess(*a) for a in zip(s, t, y[flip])]; print(title + ' à l\'envers, attendues : vues à l\'envers', round(np.mean([a[0] == b and a[1] for a, b in zip(g, y[flip])]), 3), '| acceptées sans le dire', round(np.mean([a[0] == b and not a[1] for a, b in zip(g, y[flip])]), 3), '| lues comme une autre', round(np.mean([a[0] not in (b, None, NONE) for a, b in zip(g, y[flip])]), 3))
for name, k in (('Dessins', 'qv'), ('Autres signes', 'noneval')):
    _, X, M = d[k][:3]; s, t = scores(X, M); h = rng.randint(0, NONE, len(X))
    print(f'{name:14s} pris pour un signe : libres {np.mean([guess(*a)[0] not in (None, NONE) for a in zip(s, t)]):.3f}, acceptés pour le signe attendu {np.mean([guess(*a)[0] == a[2] for a in zip(s, t, h)]):.3f}')

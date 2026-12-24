"""Mesure ce que Léo lirait, avec les mêmes règles que `InkReader.guess` (MagicSlate.kt).

    python scripts/lecteur/evaluate.py DOSSIER [HOPED CLEAR CERTAIN]
"""
import collections, pickle, sys, numpy as np, jax, jax.numpy as jnp
from data import *; import model as m
S = sys.argv[1]; HOPED, CLEAR, CERTAIN = [float(a) for a in sys.argv[2:5]] or (.15, .6, .85)
d = pickle.load(open(S+'/data.pkl', 'rb')); p = pickle.load(open(S+'/params.pkl', 'rb')); rng = np.random.RandomState(11)
f = jax.jit(lambda X, M: jax.nn.softmax(m.apply(p, m.raster(X, M, jnp.ones(len(X))))))
def run(X, M):
    n = -len(X) % 240; X, M = (np.concatenate([a, np.repeat(a[:1], n, 0)]) for a in (X, M))
    return np.concatenate([np.asarray(f(X[i:i+240], M[i:i+240])) for i in range(0, len(X), 240)])[:len(X)-n]
def scores(X, M): T = X.copy(); T[..., 0] *= -1; return run(X, M), run(T, M)
def guess(s, t, hoped=-1):
    """(signe lu, à l'envers ?) ; NONE : un dessin ; None : Léo ne sait pas."""
    b = s.argmax()
    if hoped >= 0 and s[hoped] >= HOPED: return hoped, False
    digit = 26 <= b < NONE
    if hoped >= 0 and t[hoped] >= CLEAR and (digit or s[b] < CLEAR): return hoped, True
    if b < NONE and s[b] >= CLEAR: return b, False
    k = t.argmax()
    if (b == NONE or s[b] < .5) and t[k] >= CERTAIN and k in MIRROR: return k, True
    return (NONE if b == NONE else None), False
def table(name, y, X, M, hoped):
    s, t = scores(X, M); g = [guess(*a) for a in zip(s, t, hoped)]; ok = np.array([a[0] == b and not a[1] for a, b in zip(g, y)]); quiet = np.array([a[0] in (None, NONE) for a in g])
    print(f'{name:44s} n={len(y):5d} | juste {ok.mean():.3f} | autre chose {(~ok & ~quiet).mean():.3f} | se tait {(quiet & ~ok).mean():.3f}'); return g
n = lambda i: '?' if i is None else CLASSES[i] or '-'
y, X, M, w = d['val']; free = lambda y: np.full(len(y), -1)
for name, keep in (('Adultes, lettres', (y < 26) & (w == 1)), ('Adultes, lettres accentuées', (y < 26) & (w < 1)), ('Adultes, chiffres', y >= 26)):
    g = table(name + ', libres', y[keep], X[keep], M[keep], free(y[keep]))
    print('   ', collections.Counter(f'{n(a)}→{n(b[0])}{"*" if b[1] else ""}' for a, b in zip(y[keep], g) if b[0] not in (a, None, NONE)).most_common(12))
    if 'lettres' in name: table(name + ', attendues', y[keep], X[keep], M[keep], y[keep])
ys, Xs, Ms, ws = d['syn']; keep = np.where(ys < NONE)[0]; q = ws/np.bincount(ys, ws, minlength=len(CLASSES))[ys]; i = rng.choice(len(ys), 2400, p=q/q.sum())
for level in (.5, 1., 1.5, 2.):
    Xd = np.asarray(m.distort(jax.random.PRNGKey(int(level*10)), jnp.array(Xs[i]), jnp.array(Ms[i]), jnp.full(len(i), level))); L = ys[i] < 26
    g = table(f'Petite main (déformation {level}), libres', ys[i][L], Xd[L], Ms[i][L], free(ys[i][L]))
    if level > 1: print('   ', collections.Counter(f'{n(a)}→{n(b[0])}{"*" if b[1] else ""}' for a, b in zip(ys[i][L], g) if b[0] not in (a, None, NONE)).most_common(12))
    table(f'Petite main (déformation {level}), attendues', ys[i][L], Xd[L], Ms[i][L], ys[i][L])
    o = (ys[i][L] + rng.randint(1, 26, L.sum())) % 26; g = [guess(*a) for a in zip(*scores(Xd[L], Ms[i][L]), o)]; print(f'    une autre lettre est attendue : acceptée à tort {np.mean([a[0] == b for a, b in zip(g, o)]):.3f}')
flip = np.isin(y, MIRROR) & (w == 1); T = X[flip].copy(); T[..., 0] *= -1; s, t = scores(T, M[flip])
print('À l\'envers, attendues : vues à l\'envers', round(np.mean([guess(*a) == (a[2], True) for a in zip(s, t, y[flip])]), 3), '| lues comme une autre', round(np.mean([a[2] != b[0] and b[0] not in (None, NONE) for a in zip(s, t, y[flip]) for b in [guess(*a)]]), 3))
for name, k in (('Dessins', 'qv'), ('Autres signes', 'noneval')):
    _, X, M, _ = d[k]; s, t = scores(X, M); h = rng.randint(0, 26, len(X))
    print(f'{name:14s} pris pour une lettre : libres {np.mean([guess(*a)[0] not in (None, NONE) for a in zip(s, t)]):.3f}, avec une lettre attendue {np.mean([guess(*a)[0] not in (None, NONE) for a in zip(s, t, h)]):.3f}')

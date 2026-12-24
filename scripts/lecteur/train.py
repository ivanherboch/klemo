"""Apprend à lire. Chaque signe est déformé au hasard, comme par une petite main, à chaque passage.

    python scripts/lecteur/train.py DOSSIER 7000

Lit `data.pkl`, écrit `params.pkl` tous les 500 pas.
"""
import sys, pickle, time, numpy as np, jax, jax.numpy as jnp
from jax import random
S = sys.argv[1]; STEPS = int(sys.argv[2])
from data import *; import model as m
d = pickle.load(open(S+'/data.pkl', 'rb')); rng = np.random.RandomState(1); B = 256
def probs(y, w):
    p = w / np.bincount(y, w, minlength=len(CLASSES))[y]; p = p * np.where(y >= 26, .7, 1); return p/p.sum()
P = {k: probs(d[k][0], d[k][3]) for k in ('syn', 'real')}; ONE_WAY = {k: np.isin(d[k][4], list(MIRROR)) for k in ('syn', 'real', 'val')}
def draw(k, n, only=None):
    p = P.get(k)
    if only is not None: p = p*only; p = p/p.sum()
    i = rng.choice(len(d[k][0]), n, p=p); return d[k][0][i], d[k][1][i].copy(), d[k][2][i]
def scribble(n):
    a = np.cumsum(np.cumsum(rng.randn(n, 3, N, 2), 2)*.3 + rng.randn(n, 3, N, 2)*rng.uniform(0, 2, (n, 1, 1, 1)), 2)
    a = a/np.abs(a).max((1, 2, 3), keepdims=True)/2; X = np.zeros((n, K, N, 2), np.float32); X[:, :3] = a; M = np.zeros((n, K), np.float32); q = rng.randint(1, 4, n)
    for j in range(3): M[:, j] = q > j
    return X, M
def pairs(n):
    """Deux lettres à la fois."""
    _, X1, M1 = draw('syn', n); _, X2, M2 = draw('syn', n); X = np.zeros_like(X1); M = np.zeros_like(M1); g = rng.uniform(.75, 1.05, n)
    X[:, :3] = X1[:, :3]; X[:, 3:] = X2[:, :3]; M[:, :3] = M1[:, :3]; M[:, 3:] = M2[:, :3]; X[:, 3:, :, 0] += g[:, None, None]
    return X, M
def batch():
    ns, nr = 112, 88; parts = [draw('syn', ns), draw('real', nr)]
    # à l'envers : plus une lettre
    k = 'syn' if rng.rand() < .5 else 'real'; y, X, M = draw(k, 14, ONE_WAY[k]); X[..., 0] *= -1; parts.append((np.full(14, NONE), X, M))
    parts.append(draw('qd', 16)); parts.append(draw('none', 6)); parts.append(draw('nothing', 8))
    X, M = scribble(6); parts.append((np.full(6, NONE), X, M)); X, M = pairs(6); parts.append((np.full(6, NONE), X, M))
    y, X, M = (np.concatenate([p[j] for p in parts]) for j in range(3))
    lv = rng.uniform(.3, 1.7, B).astype(np.float32); lv[ns:ns+nr] *= .7; return y, X, M, lv
p = m.init(random.PRNGKey(0)); mu = jax.tree.map(jnp.zeros_like, p); nu = jax.tree.map(jnp.zeros_like, p); ema = p
@jax.jit
def step(p, mu, nu, ema, key, i, y, X, M, lv):
    k1, k2, k3 = random.split(key, 3); x = m.raster(m.distort(k1, X, M, lv), M, random.uniform(k2, (B,), minval=.7, maxval=1.5))
    def loss(p):
        l = jax.nn.log_softmax(m.apply(p, x, k3)); t = jax.nn.one_hot(y, len(CLASSES))*.94 + .06/len(CLASSES); return -(t*l).sum(-1).mean()
    v, g = jax.value_and_grad(loss)(p); lr = 2.5e-3*jnp.minimum(1, i/300)*(.5+.5*jnp.cos(jnp.pi*i/STEPS))
    mu = jax.tree.map(lambda a, b: .9*a+.1*b, mu, g); nu = jax.tree.map(lambda a, b: .999*a+.001*b*b, nu, g)
    p = jax.tree.map(lambda w, a, b: w - lr*((a/(1-.9**i))/(jnp.sqrt(b/(1-.999**i))+1e-8) + 2e-4*w), p, mu, nu)
    return p, mu, nu, jax.tree.map(lambda a, b: .998*a+.002*b, ema, p), v
@jax.jit
def predict(p, X, M): return jax.nn.softmax(m.apply(p, m.raster(X, M, jnp.ones(len(X)))))
def run(p, X, M): return np.concatenate([np.asarray(predict(p, X[i:i+256], M[i:i+256])) for i in range(0, len(X), 256)])
def report(p, i, v):
    y, X, M, w, how = d['val']; a = run(p, X, M).argmax(1); w = w > .1; ok = a == y; big = np.char.isupper(how); small = np.char.islower(how); digit = np.char.isdigit(how); shape = how == ''
    flip = ONE_WAY['val']; Xf = X[flip].copy(); Xf[..., 0] *= -1; none = lambda X, M: np.mean(run(p, X, M).argmax(1) == NONE)
    print(f"{i:6d} perte {v:.3f} | capitales {ok[big & w].mean():.4f} | minuscules {ok[small & w].mean():.4f} | chiffres {ok[digit].mean():.4f} | formes {ok[shape].mean():.4f} | rejetés: dessins {none(*d['qv'][1:3]):.3f} signes {none(*d['noneval'][1:3]):.3f} miroirs {none(Xf, M[flip]):.3f} | {time.time()-t0:.0f}s", flush=True)
t0 = time.time(); key = random.PRNGKey(5)
for i in range(1, STEPS+1):
    key, k = random.split(key); p, mu, nu, ema, v = step(p, mu, nu, ema, k, float(i), *batch())
    if i % 500 == 0 or i == STEPS: report(ema, i, float(v)); pickle.dump(jax.tree.map(np.asarray, ema), open(S+'/params.pkl', 'wb'))

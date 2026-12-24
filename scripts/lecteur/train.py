"""Apprend à lire. Chaque lettre est déformée au hasard, comme par une petite main, à chaque passage.

    python scripts/lecteur/train.py DOSSIER 6000

Lit `data.pkl`, écrit `params.pkl` tous les 1000 pas.
"""
import sys, pickle, time, numpy as np, jax, jax.numpy as jnp
from jax import random
S = sys.argv[1]; STEPS = int(sys.argv[2])
from data import *; import model as m
d = pickle.load(open(S+'/data.pkl', 'rb')); rng = np.random.RandomState(1); B = 256
def probs(y, w):
    p = w / np.bincount(y, w, minlength=len(CLASSES))[y]; p = p * np.where(y >= 26, .45, 1); return p/p.sum()
P = {k: probs(d[k][0], d[k][3]) for k in ('syn', 'real')}
def draw(k, n): i = rng.choice(len(d[k][0]), n, p=P.get(k)); return d[k][0][i], d[k][1][i].copy(), d[k][2][i]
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
    ns, nr = 118, 70; parts = [draw('syn', ns), draw('real', nr)]
    # à l'envers : plus une lettre
    k = 'syn' if rng.rand() < .6 else 'real'; y, X, M = draw(k, 60); ok = np.isin(y, MIRROR); X = X[ok][:14]; X[..., 0] *= -1; M = M[ok][:14]; parts.append((np.full(len(X), NONE), X, M))
    parts.append(draw('qd', 16)); parts.append(draw('none', 8)); parts.append(draw('nothing', 14))
    X, M = scribble(8); parts.append((np.full(8, NONE), X, M)); X, M = pairs(8); parts.append((np.full(8, NONE), X, M))
    y, X, M = (np.concatenate([p[j] for p in parts]) for j in range(3)); n = B - len(y)
    if n > 0: e = draw('qd', n); y, X, M = np.concatenate([y, e[0]]), np.concatenate([X, e[1]]), np.concatenate([M, e[2]])
    lv = rng.uniform(.3, 1.5, B).astype(np.float32); lv[ns:ns+nr] *= .7; return y[:B], X[:B], M[:B], lv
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
    y, X, M, w = d['val']; pr = run(p, X, M); L = y < 26; a = pr.argmax(1)
    flip = np.isin(y, MIRROR); Xf = X[flip].copy(); Xf[..., 0] *= -1
    print(f"{i:6d} perte {v:.3f} | lettres {np.mean(a[L]==y[L]):.4f} | chiffres {np.mean(a[~L]==y[~L]):.4f} | rejetés: dessins {np.mean(run(p,*d['qv'][1:3]).argmax(1)==NONE):.3f} signes {np.mean(run(p,*d['noneval'][1:3]).argmax(1)==NONE):.3f} miroirs {np.mean(run(p,Xf,M[flip]).argmax(1)==NONE):.3f} | {time.time()-t0:.0f}s", flush=True)
t0 = time.time(); key = random.PRNGKey(5)
for i in range(1, STEPS+1):
    key, k = random.split(key); p, mu, nu, ema, v = step(p, mu, nu, ema, k, float(i), *batch())
    if i % 1000 == 0 or i == STEPS: report(ema, i, float(v)); pickle.dump(jax.tree.map(np.asarray, ema), open(S+'/params.pkl', 'wb'))

"""Tracés d'essai pour les tests de Klémo : le modèle ne s'y est pas entraîné.

    python scripts/lecteur/samples.py DOSSIER
"""
import pathlib, pickle, sys, numpy as np
S = sys.argv[1]; SAMPLES = pathlib.Path(__file__).resolve().parents[2]/'app/src/test/resources/ink_samples.txt'
from data import *; import model as m, jax, jax.numpy as jnp
d = pickle.load(open(S+'/data.pkl', 'rb')); p = pickle.load(open(S+'/params.pkl', 'rb')); rng = np.random.RandomState(3); out = []
def crumbs(X, M):
    """Comme l'application : sans les miettes."""
    e = (X.max(1)-X.min(1)).max(-1); return M*(e >= .07)
def write(sign, X, M):
    X = np.round((X+.5)*1000)/1000; x = X[None]; k = crumbs(X, M)[None]
    s = np.asarray(jax.nn.softmax(m.apply(p, m.raster(jnp.array(x, jnp.float32), jnp.array(k), jnp.ones(1)))))[0]
    top = np.argsort(-s)[:3]; out.append(f"{sign}|{' '.join(f'{i}:{s[i]:.3f}' for i in top)}|" + ';'.join(' '.join(f'{int(round(a*1000))},{int(round(b*1000))}' for a, b in X[j]) for j in range(K) if M[j]))
y, X, M, w, how = d['val']; pick = lambda keep, count: rng.choice(np.where(keep)[0], count, replace=False)
for c in string.ascii_uppercase + string.ascii_lowercase + '123456789':                          # une majuscule : écrite en capitale
    for j in pick((how == c) & (w > (.3 if c != '1' else 0)), 2): write(c, X[j], M[j])
for sign, c in (('□', SQUARE), ('△', TRIANGLE), ('○', CID['o'])):
    for j in pick((y == c) & (how == ''), 8): write(sign, X[j], M[j])
_, X, M = d['qv'][:3]
for j in rng.choice(len(X), 40, replace=False): write('-', X[j], M[j])
SAMPLES.write_text('\n'.join(out)+'\n'); print(len(out), 'tracés')

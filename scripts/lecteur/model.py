"""Le petit réseau de l'ardoise magique : l'image du tracé, cinq couches de filtres, une couche de décision. `InkReader.kt` refait le même calcul."""
import jax, jax.numpy as jnp
from jax import lax, random
from data import K, N, CLASSES
G, BOX = 28, 22.0
FILTERS = [(1, 16), (16, 16), 'pool', (16, 32), (32, 32), 'pool', (32, 48), 'pool']
def raster(X, M, r):
    """L'encre en image : 1 sur le trait, 0 au-delà ; la boîte du tracé tient dans BOX pixels."""
    m = M[:, :, None, None]; big = 1e9
    lo = jnp.min(jnp.where(m > 0, X, big), (1, 2)); hi = jnp.max(jnp.where(m > 0, X, -big), (1, 2))
    s = BOX / jnp.maximum((hi-lo).max(-1), 1e-3); c = (lo+hi)/2
    P = (X - c[:, None, None]) * s[:, None, None, None] + G/2
    A, B = P[:, :, :-1].reshape(len(X), -1, 2), P[:, :, 1:].reshape(len(X), -1, 2); mm = jnp.repeat(M, N-1, 1)
    g = jnp.arange(G) + .5; D = B - A; L = (D**2).sum(-1) + 1e-6
    dx = g[None, None, None, :] - A[:, :, 0, None, None]; dy = g[None, None, :, None] - A[:, :, 1, None, None]
    t = jnp.clip((dx*D[:, :, 0, None, None] + dy*D[:, :, 1, None, None]) / L[:, :, None, None], 0, 1)
    d2 = (dx - t*D[:, :, 0, None, None])**2 + (dy - t*D[:, :, 1, None, None])**2
    d2 = jnp.where(mm[:, :, None, None] > 0, d2, big).min(1)
    return jnp.clip(r[:, None, None] + .5 - jnp.sqrt(d2), 0, 1)[..., None]
def init(key):
    p = []; keys = random.split(key, 9); i = 0
    for f in FILTERS:
        if f == 'pool': continue
        p.append((random.normal(keys[i], (3, 3) + f) * (2/(9*f[0]))**.5, jnp.zeros(f[1]))); i += 1
    p.append((random.normal(keys[i], (3*3*48, len(CLASSES))) * .02, jnp.zeros(len(CLASSES)))); return p
def apply(p, x, key=None):
    i = 0
    for f in FILTERS:
        if f == 'pool': x = lax.reduce_window(x, -jnp.inf, lax.max, (1, 2, 2, 1), (1, 2, 2, 1), 'VALID'); continue
        x = jax.nn.relu(lax.conv_general_dilated(x, p[i][0], (1, 1), 'SAME', dimension_numbers=('NHWC', 'HWIO', 'NHWC')) + p[i][1]); i += 1
    x = x.reshape(len(x), -1)
    if key is not None: x = x * random.bernoulli(key, .75, x.shape) / .75
    return x @ p[i][0] + p[i][1]
def distort(key, X, M, level):
    """Une petite main : chaque trait bouge, penche, dépasse ou s'arrête trop tôt ; toute la lettre penche et tremble."""
    B = len(X); ks = random.split(key, 14); lv = level[:, None, None, None]
    n = lambda k, s: random.normal(k, s)
    # dépasse, ou s'arrête avant le bout
    u = jnp.linspace(0, 1, N)[None, None, :]; a = n(ks[0], (B, K, 1))*.05*level[:, None, None]; b = 1 + n(ks[1], (B, K, 1))*.06*level[:, None, None]
    t = (a + (b-a)*u) * (N-1); i0 = jnp.clip(jnp.floor(t), 0, N-2).astype(int); f = (t - i0)[..., None]
    X = jnp.take_along_axis(X, i0[..., None], 2)*(1-f) + jnp.take_along_axis(X, i0[..., None]+1, 2)*f
    c = X.mean(2, keepdims=True)
    # chaque trait
    th = n(ks[2], (B, K, 1))*.11*level[:, None, None]; co, si = jnp.cos(th), jnp.sin(th); s = jnp.exp(n(ks[3], (B, K, 1, 1))*.12*lv); R = (X-c)*s
    X = c + jnp.stack([R[..., 0]*co - R[..., 1]*si, R[..., 0]*si + R[..., 1]*co], -1) + n(ks[4], (B, K, 1, 2))*.035*lv
    # un trait droit se courbe
    chord = X[:, :, -1:] - X[:, :, :1]; normal = jnp.stack([-chord[..., 1], chord[..., 0]], -1)
    X = X + normal * (jnp.sin(jnp.pi*u)[..., None]) * n(ks[5], (B, K, 1, 1))*.07*lv
    # le tremblement
    fr = jnp.array([2., 4., 7.])[None, None, None, :, None]; ph = random.uniform(ks[6], (B, K, 1, 3, 2))*2*jnp.pi; am = n(ks[7], (B, K, 1, 3, 2))*jnp.array([.014, .010, .006])[None, None, None, :, None]
    X = X + (jnp.sin(fr*jnp.pi*u[..., None, None] + ph)*am).sum(3)*lv
    # la page entière se déforme
    wa = n(ks[8], (B, 1, 1, 2))*.05*lv; wp = random.uniform(ks[9], (B, 1, 1, 2))*2*jnp.pi; wf = 2+3*random.uniform(ks[10], (B, 1, 1, 2))
    X = X + wa*jnp.sin(wf*X[..., ::-1] + wp)
    th = n(ks[11], (B,))*.14*level; sh = n(ks[12], (B,))*.14*level; asp = jnp.exp(n(ks[13], (B,))*.22*level)
    x, y = X[..., 0]*asp[:, None, None], X[..., 1]; x = x + sh[:, None, None]*y; co, si = jnp.cos(th)[:, None, None], jnp.sin(th)[:, None, None]
    return jnp.stack([x*co - y*si, x*si + y*co], -1)

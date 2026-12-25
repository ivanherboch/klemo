"""Ce qui flotte dans le ciel de l'accueil : nuages, soleil, lune, étoile. Chacun sur fond transparent."""
import sys
import numpy as np
sys.path.insert(0, __file__.rsplit('/', 1)[0])
from atelier import *


def cloud(name, balls):
    """Un nuage de coton : des boules franches, posées sur un dessous rond et presque plat."""
    b = np.array(balls)

    def f(p):
        d = None
        for x, y, z, r in balls:
            e = ellipsoid(p, (x, y, z), (r, r, r))
            d = e if d is None else union(d, e, 0.05)
        q = p.copy()
        q[..., 2] = np.minimum(q[..., 2] * 2.6, q[..., 2])
        low = None
        for x, y, z, r in balls:
            e = ellipsoid(q, (x, y, 0.05), (r * 0.98, r * 0.9, 0.34))
            low = e if low is None else union(low, e, 0.12)
        return union(np.maximum(d, -p[..., 2]), low, 0.06)

    o = mesh_from_field(name, f, ((b[:, 0] - b[:, 3]).min() - 0.1, -1.2, -0.3), ((b[:, 0] + b[:, 3]).max() + 0.1, 1.2, (b[:, 2] + b[:, 3]).max() + 0.1), 0.025, scale=1)
    m = o.modifiers.new('lisse', 'SMOOTH')
    m.factor, m.iterations = 0.5, 6
    o.data.materials.append(material('nuage', srgb('FFFFFF'), rough=1, spec=0.0, sheen=0.5))


def day_light():
    world(srgb('FFFFFF'), srgb('B9D8F8'), 0.80)
    lamp((-3, -4, 6), (0, 0, 0.3), 2.5, 620, srgb('FFF9EF'))
    lamp((4, 3, 4), (0, 0, 0.4), 2, 420, srgb('FFEFD2'))


what, out, samples = sys.argv[1], sys.argv[2], int(sys.argv[3])
if what == 'nuage1':
    scene(700, 400, samples)
    cloud('nuage', [(-1.12, 0, 0.14, 0.30), (-0.72, 0.1, 0.32, 0.40), (-0.30, -0.12, 0.24, 0.42), (-0.12, 0.15, 0.66, 0.50), (0.36, -0.05, 0.52, 0.46), (0.74, 0.08, 0.30, 0.42), (0.56, -0.3, 0.16, 0.34), (1.14, 0, 0.12, 0.30)])
    day_light()
    ortho((0.05, 0.50), 3.3)
elif what == 'nuage2':
    scene(600, 340, samples)
    cloud('nuage', [(-0.88, 0, 0.12, 0.28), (-0.46, 0.05, 0.42, 0.42), (-0.08, -0.15, 0.22, 0.40), (0.14, 0.1, 0.52, 0.38), (0.50, -0.05, 0.24, 0.36), (0.84, 0, 0.10, 0.26)])
    day_light()
    ortho((-0.02, 0.38), 2.7)
elif what == 'soleil':
    scene(480, 480, samples)
    def sun(p):
        d = ellipsoid(p, (0, 0, 0), (0.62, 0.5, 0.62))
        a = np.arctan2(p[..., 2], p[..., 0])
        k = np.round(a / (np.pi / 6)) * (np.pi / 6)
        r = np.hypot(p[..., 0], p[..., 2])
        q = np.stack([r * np.cos(a - k), p[..., 1], r * np.sin(a - k)], -1)
        long = np.round(k / (np.pi / 6)).astype(int) % 2 == 0
        return np.minimum(d, np.where(long, round_cone(q, (0.80, 0, 0), (1.00, 0, 0), 0.105, 0.075), round_cone(q, (0.80, 0, 0), (0.90, 0, 0), 0.092, 0.075)))
    o = mesh_from_field('soleil', sun, (-1.12, -0.55, -1.12), (1.12, 0.55, 1.12), 0.018, scale=1)
    o.data.materials.append(material('soleil', srgb('FFDC4A'), rough=0.45, coat=0.25, emit=srgb('FFC62B'), power=0.22))
    world(srgb('FFFBEA'), srgb('FFD27A'), 0.85)
    lamp((-3.5, -3.5, 5), (0, 0, 0), 2.2, 560, srgb('FFF6E0'))
    ortho((0, 0), 2.3)
elif what == 'lune':
    scene(420, 420, samples)
    def moon(p):
        d = ellipsoid(p, (0, 0, 0), (0.9, 0.42, 0.9))
        return carve(d, ellipsoid(p, (-0.42, 0, 0.22), (0.76, 2.0, 0.76)), 0.12)
    o = mesh_from_field('lune', moon, (-1, -0.5, -1), (1, 0.5, 1), 0.018, scale=1)
    o.data.materials.append(material('lune', srgb('FFE9A6'), rough=0.5, coat=0.2, emit=srgb('FFD36E'), power=0.22))
    world(srgb('FFF8E4'), srgb('D9B9C8'), 0.85)
    lamp((-3, -3.5, 5), (0, 0, 0), 2, 420, srgb('FFF6E0'))
    ortho((0.08, -0.05), 2.1)
elif what == 'etoile':
    scene(120, 120, samples)
    def star(p):
        a = np.arctan2(p[..., 0], p[..., 2])
        k = np.round(a / (2 * np.pi / 5)) * (2 * np.pi / 5)
        r = np.hypot(p[..., 0], p[..., 2])
        q = np.stack([np.abs(r * np.sin(a - k)), p[..., 1] * 1.6, r * np.cos(a - k)], -1)
        return union(round_cone(q, (0, 0, 0.1), (0, 0, 0.72), 0.34, 0.10), ellipsoid(q, (0, 0, 0), (0.4, 0.4, 0.4)), 0.1)
    o = mesh_from_field('etoile', star, (-1, -0.5, -1), (1, 0.5, 1), 0.03, scale=1)
    o.data.materials.append(material('etoile', srgb('FFF3C4'), rough=0.5, coat=0.2, emit=srgb('FFE08A'), power=0.35))
    world(srgb('FFFFFF'), srgb('BFC8F5'), 0.8)
    lamp((-3, -5, 4), (0, 0, 0), 3, 160)
    ortho((0, -0.02), 1.95)
render(out)

"""Les suites d'images : histoires en étapes, places de la balle, instruments, plante, saisons et moments du jour."""
from functools import partial

from objets import *
from objets_betes import mix, flatly, spot
from objets_gens import head, hair_cap, HAIR
from objets_nature import ribbon
from objets_choses import dial
from objets_ecrits import tune


def each(count, prefix, **view):
    """Range une image par étape : `prefix_0`, `prefix_1`…"""
    def keep(f):
        for k in range(count):
            def one(k=k):
                f(k)
            one.__name__ = f'{prefix}_{k}'
            drawing(**{n: (v[k] if isinstance(v, list) else v) for n, v in view.items()})(one)
        return f
    return keep


# ---- Le bain ----

@each(3, 'bath', tilt=14, window=(0.0, 0.12, 3.15))
def bath(stage):
    """La baignoire : vide, l'eau qui coule, le bain plein de mousse."""
    m = metal('97A4BC', 0.2)
    def tub(p):
        q = p - np.array([0, 0, -0.42])
        z = np.clip(q[..., 2], -0.55, 0.45)
        w, d = 1.05 + 0.18 * (z + 0.55), 0.52 + 0.12 * (z + 0.55)
        plan = ((np.abs(q[..., 0]) / w) ** 3 + (np.abs(q[..., 1]) / d) ** 2.6) ** (1 / 2.8) - 1
        out = np.maximum(plan * 0.5, np.abs(q[..., 2] + 0.05) - 0.52)
        w, d = w - 0.13, d - 0.12
        inside = ((np.abs(q[..., 0]) / w) ** 3 + (np.abs(q[..., 1]) / d) ** 2.6) ** (1 / 2.8) - 1
        return np.maximum(out, -np.maximum(inside * 0.5, -0.42 - q[..., 2])) - 0.025
    clay(tub, (-1.45, -0.85, -1.15), (1.45, 0.85, 0.2), paint_mat('FFFFFF', rough=0.15, coat=1.0), step=0.024)
    rim = [(1.215 * np.sign(math.cos(t)) * abs(math.cos(t)) ** 0.72, 0.655 * np.sign(math.sin(t)) * abs(math.sin(t)) ** 0.80, 0.055) for t in np.linspace(0, 2 * math.pi, 60, endpoint=False)]
    pipe(rim, 0.075, paint_mat('8CC3F5', rough=0.2, coat=0.9), smooth=False, closed=True)
    for x in (-0.72, 0.72):
        for y in (-0.36, 0.36):
            orb((x, y, -1.08), (0.12, 0.12, 0.14), gold())
    # Le robinet, au bout à droite.
    pipe([(1.12, 0.30, 0.05), (1.12, 0.30, 0.92)], 0.075, m, n=10)
    pipe([(1.12, 0.30, 0.84), (0.98, 0.20, 0.98), (0.74, 0.05, 0.95), (0.68, 0.0, 0.72)], 0.075, m)
    cyl((1.12, 0.30, 0.90), (1.12, 0.30, 1.08), 0.085, m)
    for a in (0, 90):
        with placed((1.12, 0.30, 1.13), rot=(0, 0, a + 20)):
            pipe([(-0.17, 0, 0), (0.17, 0, 0)], 0.045, paint_mat(RED), n=10)
    if stage == 1:
        pipe([(0.68, 0.0, 0.70), (0.68, 0.0, -0.35)], [0.085, 0.10], paint_mat('4FA6F5', rough=0.05, coat=1.0), n=20)
        lathe([(0, 0), (1.0, 0)], paint_mat('6BB8F8', rough=0.05, coat=1.0), local=Matrix.Translation((0, 0, -0.12)) @ Matrix.Diagonal((1.06, 0.52, 1, 1)), r=0)
        from objets_outils import drop
        for x, z, k in ((0.42, 0.24, 0.10), (0.92, 0.36, 0.085), (0.34, 0.52, 0.07), (0.98, 0.10, 0.07)):
            orb((x, -0.12, z), k, paint_mat('4FA6F5', rough=0.05, coat=1.0), n=24)
    if stage == 2:
        rng = np.random.default_rng(4)
        foam = paint_mat('F4FAFF', rough=0.25, coat=0.6)
        for i in range(95):
            t, k = rng.uniform(0, 6.28), math.sqrt(rng.uniform())
            r = rng.uniform(0.12, 0.24)
            orb((1.02 * k * math.cos(t), 0.47 * k * math.sin(t), 0.10 + 0.22 * (1 - k) + rng.uniform(-0.03, 0.06)), r, foam, n=20)
        for x, y, z, r in ((-0.95, -0.55, 0.62, 0.09), (0.30, -0.4, 0.95, 0.075), (-0.10, -0.3, 1.18, 0.10), (-1.05, -0.2, 1.05, 0.06)):
            orb((x, y, z), r, paint_mat('CDE9FF', rough=0.05, coat=1.0), n=24)
        rubber_duck((-0.36, -0.12, 0.50), 0.44)


def rubber_duck(at, k):
    with placed(at, rot=(0, 0, -12), scale=k):
        def field(p):
            d = ellipsoid(p, (0.12, 0, -0.30), (0.78, 0.55, 0.44))
            d = union(d, round_cone(p, np.array([0.65, 0, -0.10]), np.array([0.98, 0, 0.22]), 0.24, 0.06), 0.10)
            return union(d, np.linalg.norm(p - np.array([-0.38, 0, 0.42]), axis=-1) - 0.45, 0.10)
        clay(field, (-1.0, -0.7, -0.85), (1.2, 0.7, 1.0), paint_mat('FFD02E', rough=0.2, coat=0.9), step=0.03)
        orb((-0.84, -0.03, 0.34), (0.20, 0.17, 0.075), paint_mat(ORANGE))
        eyes((-0.58, -0.37, 0.54), 0.0, 0.085)
        orb((0.26, -0.50, -0.22), (0.34, 0.09, 0.20), paint_mat('F5BC1B', rough=0.25), rot=(0, -14, 0))


# ---- La fleur ----

def soil_block():
    """Un carré de jardin coupé : l'herbe dessus, la terre devant."""
    box((0, 0, -0.80), (2.2, 1.3, 0.92), matte('A9744A'), 0.05)
    box((0, 0, -0.30), (2.24, 1.34, 0.16), matte('6CC25F'), 0.06)
    rng = np.random.default_rng(2)
    for i in range(26):
        orb((rng.uniform(-1.02, 1.02), -0.655, rng.uniform(-1.18, -0.46)), (rng.uniform(0.02, 0.05), 0.012, 0.025), matte('8A5A35' if i % 2 else 'C79264'), n=12)
    for i in range(40):
        x, y = rng.uniform(-1.05, 1.05), rng.uniform(-0.6, 0.6)
        if abs(x) > 0.12:
            pipe([(x, y, -0.24), (x + rng.normal(0, 0.03), y, -0.24 + rng.uniform(0.07, 0.14))], [0.02, 0.006], matte('4FA847'), n=10)


def petals(at, r, color, middle, count=8, tilt=0.0, m=None):
    with placed(at, rot=(-tilt, 0, 0)):
        for i in range(count):
            with placed(rot=(0, 360 * i / count, 0)):
                orb((0, 0, r * 0.62), (r * 0.27, r * 0.10, r * 0.42), m or paint_mat(color, rough=0.35))
        orb((0, -0.05 * r, 0), (r * 0.31, r * 0.16, r * 0.31), middle)


def stem_leaves(base, m, k=1.0):
    for s in (-1, 1):
        ribbon([(0, 0, base), (0.28 * s * k, -0.10, base + 0.24 * k), (0.66 * s * k, -0.14, base + 0.22 * k)], lambda u: 0.02 + 0.15 * k * math.sin(math.pi * u ** 0.75), m, t=0.03, across=(0, 1, 0.4), cup=0.25)


@each(3, 'flower', tilt=12, window=(0.0, 0.10, 3.0))
def flower(stage):
    """La graine en terre, la petite pousse, la fleur ouverte."""
    soil_block()
    y = -0.64
    root = matte('F5E6C8')
    if stage == 0:
        with placed((0, y - 0.03, -0.78), rot=(0, 18, 0)):
            orb((0, 0, 0), (0.17, 0.08, 0.23), paint_mat('F0C06A', rough=0.3))
            pipe([(0, -0.085, 0.16), (0.02, -0.095, 0.0), (0, -0.085, -0.15)], 0.012, matte('B98434'), n=10)
        ring((0, y - 0.02, -0.78), 0.30, 0.02, matte('7C4F2C'), axis=(0, 1, 0))
        return
    pipe([(0, y - 0.01, -0.36), (0.02, y - 0.02, -0.75), (-0.02, y - 0.02, -1.12)], [0.035, 0.026, 0.008], root, n=20)
    for s, z in ((-1, -0.52), (1, -0.62), (-1, -0.80), (1, -0.92)):
        pipe([(0, y - 0.02, z), (0.18 * s, y - 0.02, z - 0.10), (0.36 * s, y - 0.02, z - 0.14)], [0.020, 0.014, 0.005], root, n=16)
    g = paint_mat('3DAF55', rough=0.35)
    top = 0.34 if stage == 1 else 0.95
    with placed((0, y + 0.05, 0)):
        pipe([(0, 0, -0.34), (0.02, 0, 0.1), (0, 0, top)], 0.05, g)
        if stage == 1:
            for s in (-1, 1):
                ribbon([(0, 0, top - 0.02), (0.18 * s, -0.04, top + 0.24), (0.44 * s, -0.06, top + 0.26)], lambda u: 0.015 + 0.12 * math.sin(math.pi * u ** 0.75), g, t=0.03, across=(0, 1, 0.3), cup=0.25)
        else:
            stem_leaves(0.12, g)
            petals((0, -0.06, top), 0.62, RED, paint_mat('FFC933', rough=0.4))


PARTS = ('root', 'stem', 'leaf', 'flower')


@each(4, 'plant', tilt=10, floor=False)
def plant(part):
    """Une plante entière : une seule de ses parties est en couleurs."""
    faint = matte('D3D9E4')
    on = lambda k, m: m if PARTS[part] == k else faint
    root = on('root', matte('B5713D'))
    pipe([(0, 0, -0.38), (0.02, 0, -0.85), (-0.03, 0, -1.40)], [0.075, 0.055, 0.012], root, n=20)
    for s, z, l in ((-1, -0.50, 0.62), (1, -0.56, 0.66), (-1, -0.78, 0.46), (1, -0.86, 0.44), (-1, -1.05, 0.26), (1, -1.10, 0.24)):
        pipe([(0, 0, z), (0.45 * l * s, -0.03, z - 0.13), (l * s, -0.02, z - 0.34)], [0.045, 0.032, 0.008], root, n=20)
    pipe([(0, 0, -0.40), (0.02, 0, 0.1), (0, 0, 0.80)], 0.062, on('stem', paint_mat('3DAF55', rough=0.35)))
    stem_leaves(-0.10, on('leaf', paint_mat('3DAF55', rough=0.35)), 1.12)
    petals((0, -0.06, 0.92), 0.62, None, on('flower', paint_mat('FFC933', rough=0.4)), m=on('flower', paint_mat(RED, rough=0.35)))


@each(3, 'tree_part', tilt=8, floor=False, window=(0.0, 0.0, 3.3))
def tree_part(part):
    """Un arbre entier : seuls son tronc, ses branches ou son feuillage sont en couleurs."""
    faint = matte('D3D9E4')
    on = lambda k, m: m if part == k else faint
    trunk, twig, green = on(0, matte('8F5E38')), on(1, matte('A66A3C')), on(2, matte('3FA653'))
    lathe([(0, -1.50), (0.40, -1.50), (0.27, -1.32), (0.21, -0.90), (0.17, -0.30), (0.15, 0.10), (0, 0.16)], trunk, r=0.06)
    for line, r in ((((0, 0, 0.02), (-0.42, -0.05, 0.38), (-0.98, -0.05, 0.62)), 0.095), (((0, 0, 0.02), (0.42, -0.05, 0.42), (1.00, -0.05, 0.58)), 0.095), (((0, 0, 0.05), (-0.10, 0, 0.60), (-0.38, 0, 1.18)), 0.090),
                    (((0, 0, 0.05), (0.14, 0, 0.62), (0.42, 0, 1.14)), 0.090), (((-0.46, -0.05, 0.40), (-0.62, -0.05, 0.70), (-0.72, -0.05, 0.98)), 0.055), (((0.46, -0.05, 0.43), (0.66, -0.05, 0.72), (0.76, -0.05, 0.94)), 0.055)):
        pipe(line, [r, r * 0.75, r * 0.35], twig, n=24)
    for x, z, r in ((-1.10, 0.66, 0.30), (1.12, 0.62, 0.30), (-0.80, 1.08, 0.29), (0.84, 1.04, 0.29), (-0.40, 1.30, 0.29), (0.44, 1.27, 0.29), (0.02, 1.12, 0.24)):
        for k in range(7):
            t = 2 * math.pi * k / 7
            orb((x + 0.55 * r * math.cos(t), 0.10 + 0.05 * math.sin(3 * t), z + 0.55 * r * math.sin(t)), (r * 0.50, r * 0.38, r * 0.50), green, n=20)
        orb((x, 0.05, z), (r * 0.6, r * 0.45, r * 0.6), green, n=20)


# ---- La pomme ----

@each(3, 'apple', tilt=12, window=(0.0, 0.06, 2.55))
def apple(stage):
    """La pomme entière, croquée, puis son trognon."""
    def whole(p):
        r = np.hypot(p[..., 0], p[..., 1]) * (1 - 0.12 * np.clip(p[..., 2], -1, 1))
        return np.hypot(np.sqrt(r * r + 0.004) - 0.42, (p[..., 2] + 0.05) * 0.86) - 0.62
    red, flesh = 'E8372C', 'FFF0C9'
    if stage == 2:
        def field(p):
            r = np.hypot(p[..., 0], p[..., 1])
            z = p[..., 2]
            waist = 0.27 + 0.50 * np.abs(np.clip(z / 0.72, -1, 1)) ** 2.6 + 0.025 * np.sin(np.arctan2(p[..., 1], p[..., 0]) * 5 + z * 9)
            return np.maximum(whole(p), (r - waist) * 0.7)
    elif stage == 1:
        # Quatre coups de dents, à droite.
        teeth = [(0.90, -0.62, 0.34), (0.98, -0.60, 0.0), (0.90, -0.58, -0.32), (1.05, -0.15, 0.22), (1.05, -0.12, -0.18)]
        def field(p):
            d = whole(p)
            for c in teeth:
                d = np.maximum(d, -(np.linalg.norm(p - np.array(c), axis=-1) - 0.40))
            return d
    else:
        field = whole
    def tint(v):
        skin = whole(v) > -0.016
        c = flatly(flesh, len(v))
        c = mix(c, red, skin * 1.0)
        return mix(c, 'F4A53C', skin * spot(v, (-0.45, 0.62), (0.34, 0.20)) * 0.45)
    clay(field, (-1.25, -1.25, -1.05), (1.25, 1.25, 1.0), step=0.022, tint=tint, rough=0.18, coat=0.9 if stage < 2 else 0.5)
    pipe([(0, 0, 0.25), (0.02, 0, 0.68), (0.12, 0, 1.0)], [0.045, 0.05, 0.065], matte('7A4B2A'))
    if stage < 2:
        ribbon([(0.03, -0.02, 0.66), (0.30, -0.10, 0.98), (0.70, -0.14, 0.96)], lambda u: 0.015 + 0.16 * math.sin(math.pi * u ** 0.8), paint_mat('3DAF55', rough=0.3), t=0.03, across=(0, 1, 0.5), cup=0.25)
    else:
        for x, z, a in ((-0.09, -0.02, 14), (0.09, 0.04, -14)):
            orb((x, -0.275, z), (0.055, 0.035, 0.095), paint_mat('5A3219', rough=0.2, coat=0.8), rot=(0, a, 0), n=20)


# ---- La bougie ----

def halo_at(y):
    return (0.5, y, 0.19, 'FFDF7A')


@each(3, 'candle', tilt=14, window=(0.0, 0.16, 3.4), halo=[halo_at(0.225), halo_at(0.43), halo_at(0.62)], ground=(0, 0, 0.72, 0.72))
def candle(stage):
    """La bougie qui fond : grande, moyenne, presque finie."""
    top = (0.80, 0.08, -0.58)[stage]
    b = paint_mat('4F8FF0', rough=0.3)
    lathe([(0, -1.20), (0.70, -1.20), (0.88, -1.02), (0.84, -0.98), (0.62, -1.08), (0, -1.08)], b, r=0.03)
    ring((0.98, 0, -1.02), 0.15, 0.045, b, axis=(0, 1, 0))
    wax = paint_mat('9A7BF0', rough=0.35, sss=0.15)
    lathe([(0, -1.10), (0.34, -1.10), (0.34, top - 0.02), (0.29, top + 0.02), (0.22, top - 0.04), (0, top - 0.05)], wax, r=0.02)
    rng = np.random.default_rng(3)
    for i, t in enumerate((-100, -62, -140, -20, -165, 40)):
        a = math.radians(t)
        l = min(rng.uniform(0.18, 0.62) + 0.22 * stage, top + 1.0)
        x, y = 0.34 * math.cos(a), 0.34 * math.sin(a)
        pipe([(x * 0.9, y * 0.9, top + 0.01), (x, y, top - 0.06), (x, y, top - l)], [0.05, 0.052, 0.065], paint_mat('B9A2F8', rough=0.3, sss=0.15), n=14)
    if stage:
        # La cire coulée dans le bougeoir.
        orb((0, 0, -1.05), (0.44 + 0.08 * stage, 0.44 + 0.08 * stage, 0.05 + 0.02 * stage), paint_mat('B9A2F8', rough=0.3, sss=0.15))
    pipe([(0, 0, top - 0.06), (0.01, 0, top + 0.10)], 0.022, matte('33272B'), n=10)
    for m, k, y in ((light('FF8A1F'), 1.0, 0), (light('FFD23A', 1.0), 0.66, -0.10), (light('FFF6CF', 1.05), 0.34, -0.17)):
        lathe([tuple(p) for p in smooth_line([(0, 0), (0.12, 0.07), (0.165, 0.20), (0.10, 0.38), (0, 0.60)], 40)], m, local=Matrix.Translation((0, y, top + 0.05)) @ Matrix.Diagonal((k, k * 0.6, k, 1)), r=0)


# ---- Le jardin : arbres, maison, saisons, moments du jour ----

def crown(at, s, color, seed=1, rough=0.6):
    """Un feuillage : des boules fondues les unes dans les autres."""
    rng = np.random.default_rng(seed)
    lumps = [((0, 0, 0.15), 0.62), ((-0.55, 0.05, -0.12), 0.44), ((0.55, 0.05, -0.12), 0.44), ((-0.28, -0.12, 0.46), 0.40), ((0.32, -0.10, 0.44), 0.40), ((0, -0.25, -0.18), 0.46), ((0, 0, 0.72), 0.34)]
    def field(p):
        d = None
        for c, r in lumps:
            e = np.linalg.norm(p - np.array(c), axis=-1) - r
            d = e if d is None else union(d, e, 0.10)
        return d + 0.012 * np.sin(p[..., 0] * 15 + seed) * np.sin(p[..., 1] * 15) * np.sin(p[..., 2] * 15)
    with placed(at, scale=s):
        clay(field, (-1.15, -0.95, -0.75), (1.15, 0.85, 1.2), step=0.035, rough=rough, coat=0.1, tint=lambda v: blend(srgb(color[1]), srgb(color[0]), step(-0.45, 0.45, v[:, 2] - 0.15 * v[:, 0])))


GREENS = ('55B85A', '2F8F45')


def tree(at, s=1.0, color=GREENS, seed=1):
    x, y, z = at
    pipe([(x, y, z), (x + 0.02 * s, y, z + 0.5 * s), (x, y, z + 1.15 * s)], [0.15 * s, 0.11 * s, 0.10 * s], matte('8F5E38'))
    for k in (-1, 1):
        pipe([(x, y, z + 0.62 * s), (x + 0.30 * k * s, y, z + 0.98 * s)], [0.07 * s, 0.045 * s], matte('8F5E38'), n=10)
    if color:
        crown((x, y, z + 1.42 * s), 0.92 * s, color, seed)


def cottage(at, s=1.0, lit=False):
    """La petite maison au toit rouge."""
    with placed(at, scale=s):
        wall = matte('FFF1D6')
        box((0, 0, 0.42), (1.50, 1.0, 0.84), wall, 0.02)
        for y in (-0.5, 0.5):
            flat([(-0.75, 0), (0.75, 0), (0, 0.62)], 0.04, wall, (0, y * 0.95, 0.83), r=0.005)
        for k in (-1, 1):
            with placed((0.45 * k, 0, 1.12), rot=(0, 39.6 * k, 0)):
                box((0, 0, 0.03), (1.24, 1.24, 0.10), paint_mat('E8463A', rough=0.5), 0.025)
        box((0.48, 0.10, 1.34), (0.20, 0.20, 0.52), matte('B8553F'), 0.015)
        box((0.48, 0.10, 1.61), (0.26, 0.26, 0.07), matte('9C4433'), 0.015)
        box((0, -0.51, 0.31), (0.40, 0.05, 0.62), matte('8A4A26'), 0.02)
        orb((0.12, -0.55, 0.30), 0.028, gold(), n=14)
        pane = glow('FFD25A', 1.0) if lit else paint_mat('9FD6FA', rough=0.1, coat=0.9)
        for x in (-0.50, 0.50):
            box((x, -0.505, 0.48), (0.34, 0.04, 0.36), matte(WHITE), 0.01)
            box((x, -0.52, 0.48), (0.27, 0.04, 0.29), pane, 0.006)
            box((x, -0.54, 0.48), (0.025, 0.02, 0.29), matte(WHITE), 0.002)
            box((x, -0.54, 0.48), (0.27, 0.02, 0.025), matte(WHITE), 0.002)
        flat(disc_outline((0, 0), 0.11), 0.04, pane, (0, -0.505, 1.04), r=0.005)


def bouncy(at, r=0.33):
    """La balle rouge à bande blanche des exercices."""
    x, y, z = at
    with placed(at, rot=(16, -14, 0), scale=r):
        orb((0, 0, 0), 1.0, paint_mat(RED, rough=0.12, coat=1.0), n=64)
        lathe([(0.90, -0.24), (0.985, -0.22), (1.004, -0.19), (1.025, 0.0), (1.004, 0.19), (0.985, 0.22), (0.90, 0.24)], paint_mat(WHITE, rough=0.12, coat=1.0), r=0)


def lawn(rx=1.75, ry=0.85, z=-1.0):
    lathe([(0, -0.09), (1, -0.09), (0.97, 0), (0, 0.02)], matte('7FD070'), local=Matrix.Translation((0, 0, z)) @ Matrix.Diagonal((rx, ry, 1, 1)), r=0.02)


def dinner_table():
    w = wood('E3AE74', 'B9773F', along='X')
    box((-0.22, 0, 0.0), (2.1, 1.1, 0.15), w, 0.05)
    for x in (-1.10, 0.66):
        for y in (-0.42, 0.42):
            cyl((x, y, -1.0), (x, y, -0.05), 0.085, wood('D49A5E', 'A9683A'))


def place(name, **view):
    def keep(f):
        f.__name__ = name
        return drawing(**view)(f)
    return keep


LEGS = [(x, y, 0.12, 0.12) for x in (-1.10, 0.66) for y in (-0.42, 0.42)]
TABLE = dict(tilt=16, window=(0.10, -0.24, 3.0))
place('ball_on', ground=LEGS, **TABLE)(lambda: (dinner_table(), bouncy((-0.22, -0.05, 0.42), 0.36)))
place('ball_under', ground=LEGS + [(-0.22, -0.25, 0.28, 0.22)], **TABLE)(lambda: (dinner_table(), bouncy((-0.22, -0.25, -0.64), 0.36)))
place('ball_beside', ground=LEGS + [(1.22, -0.10, 0.28, 0.22)], **TABLE)(lambda: (dinner_table(), bouncy((1.22, -0.10, -0.64), 0.36)))

CARDBOARD, CARD_DARK, CARD_LIGHT = 'DDA468', 'A97442', 'EDBE86'


def open_carton(right=True):
    """Le carton ouvert : on voit dedans."""
    c, dark = matte(CARDBOARD), matte(CARD_DARK)
    for y in (-0.6, 0.6):
        box((0, y, -0.45), (1.8, 0.05, 1.1), c, 0.008)
    for x in (-0.9, 0.9):
        box((x, 0, -0.45), (0.05, 1.25, 1.1), c, 0.008)
    box((0, 0, -0.96), (1.75, 1.2, 0.05), dark, 0.005)
    box((0, 0.565, -0.40), (1.74, 0.02, 0.98), dark, 0.002)
    for x in (-0.865, 0.865):
        box((x, 0, -0.40), (0.02, 1.15, 0.98), dark, 0.002)
    for s in (-1, 1) if right else (-1,):
        with placed((0.92 * s, 0, 0.10), rot=(0, 34 * s, 0)):
            box((0.22 * s, 0, 0), (0.46, 1.16, 0.04), matte(CARD_LIGHT), 0.008)
    with placed((0, 0.62, 0.10), rot=(28, 0, 0)):
        box((0, 0.20, 0), (1.74, 0.42, 0.04), matte(CARD_LIGHT), 0.008)
    box((0.48, -0.63, -0.66), (0.42, 0.012, 0.26), matte('FFF6E6'), 0.003)


BOX = dict(tilt=30, window=(0.10, -0.30, 3.35))
UNDER_BOX = (0, 0, 0.98, 0.70)
place('ball_in', ground=UNDER_BOX, **BOX)(lambda: (open_carton(), bouncy((0, -0.02, -0.02), 0.43)))
place('ball_front', ground=[UNDER_BOX, (-0.30, -1.10, 0.30, 0.24)], **BOX)(lambda: (open_carton(), bouncy((-0.30, -1.10, -0.60), 0.40)))
place('ball_behind', ground=[UNDER_BOX, (1.10, 0.95, 0.40, 0.3)], **BOX)(lambda: (open_carton(right=False), bouncy((1.02, 1.02, -0.50), 0.50)))


def closed_box(at=(0, 0, 0), k=1.0):
    with placed(at, scale=k):
        box((0, 0, -0.06), (1.0, 0.8, 0.88), matte(CARDBOARD), 0.02)
        box((0, 0, 0.40), (1.08, 0.88, 0.22), matte(CARD_LIGHT), 0.025)
        box((0, -0.0, 0.40), (0.20, 0.895, 0.235), matte('FBE3BC'), 0.01)
        box((0, -0.405, 0.12), (0.20, 0.02, 0.40), matte('FBE3BC'), 0.004)
        box((0.28, -0.405, -0.28), (0.26, 0.015, 0.18), matte('FFF6E6'), 0.003)


# Les mêmes meubles sans la balle, pour les jeux où c'est l'enfant qui la pose.
place('carton_open', ground=UNDER_BOX, **BOX)(open_carton)


@drawing(floor=False, **BOX)
def carton_front():
    """La face avant toute seule : elle passe devant ce qu'on a mis dans le carton."""
    box((0, -0.6, -0.45), (1.8, 0.05, 1.1), matte(CARDBOARD), 0.008)
    box((0.48, -0.63, -0.66), (0.42, 0.012, 0.26), matte('FFF6E6'), 0.003)


place('table_alone', ground=LEGS, **TABLE)(dinner_table)
SIDES = dict(tilt=16, window=(0.0, -0.02, 2.62))


def beside(side):
    """Une grande balle à gauche (-1) ou à droite (1) de la boîte."""
    closed_box((-0.52 * side, 0, 0), 1.2)
    bouncy((0.68 * side, -0.05, -0.12), 0.47)


for name, side in (('ball_left', -1), ('ball_right', 1)):
    place(name, **SIDES, ground=[(-0.52 * side, 0, 0.6, 0.48), (0.68 * side, 0, 0.36, 0.28)])(partial(beside, side))


@drawing(tilt=16)
def carton_closed():
    closed_box()


@drawing(tilt=16)
def ball():
    bouncy((0, 0, 0), 1.0)


HEIGHT = dict(tilt=12, window=(0.0, 0.42, 3.35))
place('ball_high', **HEIGHT)(lambda: (lawn(1.45), tree((0, 0, -1.0), 1.05), bouncy((0.02, -0.62, 1.05), 0.36)))
place('ball_low', **HEIGHT)(lambda: (lawn(1.45), tree((0, 0, -1.0), 1.05), bouncy((0.62, -0.30, -0.64), 0.36)))

FAR = dict(tilt=16, window=(-0.02, -0.20, 3.95))
place('ball_near', **FAR)(lambda: (lawn(1.8, 1.0), cottage((-0.90, 0.1, -1.0), 0.98), bouncy((0.16, -0.20, -0.72), 0.29)))
place('ball_far', **FAR)(lambda: (lawn(1.8, 1.0), cottage((-0.90, 0.1, -1.0), 0.98), bouncy((1.42, -0.10, -0.72), 0.29)))


def two_trees():
    lawn(1.8, 0.95)
    tree((-1.10, 0.05, -1.0), 0.80), tree((0.45, 0.05, -1.0), 0.80, seed=3)


place('ball_between', **FAR)(lambda: (two_trees(), bouncy((-0.33, -0.15, -0.72), 0.29)))
place('ball_outside', **FAR)(lambda: (two_trees(), bouncy((1.42, -0.10, -0.72), 0.29)))


def meadow(color='7FD070', back='9ADB86', z=-1.0):
    """Le pré d'une vignette : deux collines qui débordent du cadre."""
    orb((-1.4, 2.6, z - 1.35), (3.4, 1.6, 1.95), matte(back), n=96)
    orb((1.6, 1.2, z - 2.05), (5.2, 2.2, 2.10), matte(color), n=96)
    box((0, -0.6, z - 0.75), (8, 4.0, 1.5), matte(color), 0.02)


def puff(at, k):
    """Un nuage blanc et rond."""
    with placed(at, scale=k):
        for x, z, r in ((-0.95, -0.10, 0.52), (-0.35, 0.18, 0.72), (0.38, 0.10, 0.64), (0.98, -0.12, 0.46), (0.0, -0.20, 0.55)):
            orb((x, 0, z), (r, r * 0.6, r), glow('FFFFFF', 0.55), n=32)


def sun(at, r=0.38, color='FFC52E'):
    orb(at, r, glow(color, 0.85))


def blossom(at, color, k=0.10):
    x, y, z = at
    pipe([(x, y, z - 0.20), (x, y, z)], 0.018, matte('3D9A48'), n=10)
    petals((x, y - 0.02, z), k * 1.5, color, paint_mat('FFD84A'), count=6, tilt=30)


VIEW = dict(tilt=8, floor=False, margin=0, window=(0.0, 0.28, 3.3))


@drawing(sky=('7CC4F5', 'DDF1FD'), halo=(0.80, 0.19, 0.26, 'FFE58A'), **VIEW)
def scene_day():
    meadow(), cottage((-0.05, 0.1, -1.0), 1.15), sun((1.02, 1.6, 1.12))
    puff((-0.90, 1.4, 1.25), 0.34)
    for x, c in ((-1.25, WHITE), (1.18, PINK), (0.86, YELLOW)):
        blossom((x, -0.75, -0.90), c)


def moon(at, r=0.40):
    """Un croissant de lune."""
    cx, k = 0.42, 0.82
    x = (1 - k * k + cx * cx) / (2 * cx)
    a, b = math.acos(x), math.acos((x - cx) / k)
    out = [(r * math.cos(t), r * math.sin(t)) for t in np.linspace(a, 2 * math.pi - a, 50)]
    inner = [(r * (cx + k * math.cos(t)), r * k * math.sin(t)) for t in np.linspace(2 * math.pi - b, b, 40)]
    flat(out + inner[1:-1], 0.10, glow('FFE9A0', 0.9), at, rot=(0, -28, 0), r=0.01)


@drawing(sky=('141C48', '3A4C8C'), bright=0.42, halo=(0.80, 0.19, 0.22, '5C70B8'), **VIEW)
def scene_night():
    meadow('4F9A6A', '3F7F62'), cottage((-0.05, 0.1, -1.0), 1.15, lit=True), moon((1.05, 1.5, 1.12))
    rng = np.random.default_rng(6)
    for x, z in ((-1.35, 1.6), (-0.9, 1.25), (-0.35, 1.62), (0.25, 1.45), (-1.30, 0.75), (1.45, 0.45), (0.62, 1.68), (-0.62, 0.95)):
        flat(star_outline((0, 0), rng.uniform(0.05, 0.085), 0.03, 5), 0.02, glow('FFF3C4', 1.1), (x, 1.5, z), r=0.003)


@drawing(sky=('8CCDF6', 'FFE9C2'), halo=(0.79, 0.50, 0.34, 'FFD97A'), **VIEW)
def scene_morning():
    """Le matin : le soleil se lève, le coq chante."""
    from objets_betes import rooster
    meadow(), sun((0.98, 3.4, 0.10), 0.48), cottage((-0.74, 0.3, -1.0), 0.86), puff((-0.55, 1.4, 1.35), 0.32)
    with placed((0.86, -0.55, -0.42), rot=(0, 0, 0), scale=0.50):
        rooster()


@drawing(sky=('6FBDF4', 'D6EEFC'), halo=(0.5, 0.13, 0.26, 'FFE58A'), **VIEW)
def scene_noon():
    """Midi : le soleil est tout en haut, l'assiette est servie."""
    from objets_choses import meal
    meadow(), sun((0.0, 1.6, 1.22), 0.36)
    puff((-1.15, 1.4, 1.15), 0.28), puff((1.15, 1.4, 1.02), 0.24)
    with placed((0.12, 0, -0.10), scale=0.92):
        dinner_table()
    with placed((-0.08, 0.05, 0.42), rot=(58, 0, 0), scale=0.62):
        meal()


@drawing(sky=('5B4A9E', 'FF9E6A'), bright=0.62, halo=(0.17, 0.50, 0.32, 'FFB45A'), **VIEW)
def scene_evening():
    """Le soir : le soleil se couche, les fenêtres s'allument."""
    sun((-1.10, 3.4, 0.05), 0.46, 'FF7A2E'), meadow('5FA863', '4C8A5A'), cottage((0.28, 0.1, -1.0), 1.12, lit=True)
    orb((1.0, 1.4, 1.42), (0.36, 0.14, 0.11), matte('E79AB8'))
    orb((1.18, 1.38, 1.50), (0.20, 0.13, 0.12), matte('E79AB8'))


@drawing(sky=('8CCDF6', 'E3F4FD'), **VIEW)
def scene_spring():
    """Le printemps : l'arbre en fleurs."""
    meadow(), puff((-1.10, 1.4, 1.35), 0.26), tree((0.05, 0.2, -1.05), 1.12, ('FFB3D0', 'F07FAE'))
    rng = np.random.default_rng(1)
    for i in range(34):
        t, h = rng.uniform(-2.9, -0.25), rng.uniform(-0.5, 0.95)
        r = 1.0 - 0.35 * max(0, h)
        petals((0.05 + r * 0.88 * math.cos(t), 0.2 - 0.62 * abs(math.sin(t)) - 0.12, 0.56 + h * 0.95), 0.075, 'FFE3EE', paint_mat('FFD84A'), count=5)
    for x, c in ((-1.30, RED), (-0.95, PURPLE), (0.80, YELLOW), (1.15, RED), (1.45, WHITE), (-0.55, WHITE)):
        blossom((x, -0.75, -0.88), c, 0.11)


@drawing(sky=('5FB6F3', 'CFEBFC'), halo=(0.82, 0.16, 0.26, 'FFE58A'), **VIEW)
def scene_summer():
    """L'été : l'arbre vert, ses cerises, le grand soleil."""
    meadow(), sun((1.12, 1.8, 1.12), 0.40), tree((-0.12, 0.2, -1.05), 1.12)
    for x, z in ((-0.75, 0.35), (-0.30, 0.10), (0.22, 0.42), (0.62, 0.22), (-0.38, 0.85), (0.20, 1.10), (-0.02, 0.62)):
        orb((x - 0.05, -0.78 + 0.25 * abs(x), z), 0.075, paint_mat(RED, rough=0.12, coat=1.0), n=20)


def fallen(at, color, k=0.14, turn=0.0, flat_=False):
    with placed(at, rot=(-70 if flat_ else -10, turn, 0), scale=k):
        ribbon([(0, 0, -1), (0, -0.1, 0), (0, 0, 1)], lambda u: 0.05 + 0.5 * math.sin(math.pi * u ** 0.85), matte(color), t=0.06, cup=0.3, n=20)


@drawing(sky=('A9C4D6', 'F3E4CB'), **VIEW)
def scene_autumn():
    """L'automne : les feuilles orange tombent."""
    meadow('D9A85A', 'E3BE7A'), puff((1.05, 1.4, 1.40), 0.26), tree((-0.05, 0.2, -1.05), 1.12, ('F5982F', 'D3641F'))
    c = ('E8622A', 'F5B52E', 'C8432A')
    for i, (x, z, t) in enumerate(((-1.30, 0.40, 40), (1.32, 0.20, -30), (1.05, -0.35, 60), (-1.10, -0.40, -50), (0.62, -0.62, 20), (-0.62, -0.60, 80))):
        fallen((x, -0.6, z), c[i % 3], turn=t)
    rng = np.random.default_rng(4)
    for i in range(20):
        fallen((rng.uniform(-1.5, 1.5), rng.uniform(-1.0, 0.0), -0.93), c[i % 3], 0.13, rng.uniform(0, 360), flat_=True)


@drawing(sky=('8FB1D3', 'DDE9F5'), **VIEW)
def scene_winter():
    """L'hiver : l'arbre nu, la neige."""
    meadow('F4F8FE', 'E3ECF8')
    bark, snow = matte('7C5233'), matte('FFFFFF')
    pipe([(0, 0.2, -1.1), (0.02, 0.2, 0.0), (0, 0.2, 1.25)], [0.17, 0.12, 0.04], bark)
    for a, b, r in (((0, 0.2, -0.20), (-0.82, 0.1, 0.62), 0.085), ((0.01, 0.2, 0.0), (0.86, 0.1, 0.80), 0.085), ((0, 0.2, 0.45), (-0.55, 0.15, 1.12), 0.065), ((0, 0.2, 0.55), (0.48, 0.15, 1.25), 0.06), ((-0.45, 0.15, 0.25), (-0.98, 0.1, 0.18), 0.045), ((0.48, 0.15, 0.44), (1.02, 0.1, 0.36), 0.045)):
        mid = tuple((np.array(a) + np.array(b)) / 2 + np.array([0, 0, -0.06]))
        pipe([a, mid, b], [r, r * 0.75, r * 0.35], bark, n=20)
        lift = lambda q, k=0.05: (q[0], q[1] - 0.02, q[2] + k)
        m2 = tuple((np.array(mid) + np.array(b)) / 2)
        pipe([lift(mid, r * 0.75), lift(m2, r * 0.6), lift(b, r * 0.4)], [r * 0.5, r * 0.62, r * 0.45], snow, n=20)
    orb((0, 0.0, -1.0), (0.45, 0.35, 0.12), snow)
    rng = np.random.default_rng(9)
    for i in range(34):
        orb((rng.uniform(-1.6, 1.6), rng.uniform(-0.9, 1.2), rng.uniform(-0.7, 1.9)), rng.uniform(0.03, 0.055), glow(WHITE, 0.8), n=14)


@each(3, 'snowman', sky=('6E9CCB', 'CFE0F1'), **VIEW)
def snowman(stage):
    """Le bonhomme de neige : une boule, deux boules, fini."""
    meadow('F4F8FE', 'DCE7F6')
    snow = matte('FFFFFF')
    for x, k in ((-1.25, 0.8), (1.28, 0.62)):
        for i in range(3):
            lathe([(0.42 * k * (1 - 0.24 * i), 0), (0, 0.62 * k)], matte('3F8F6A'), (x, 1.3, -0.82 + 0.36 * k * i), r=0)
            lathe([(0.24 * k * (1 - 0.24 * i), 0), (0, 0.36 * k)], snow, (x, 1.27, -0.55 + 0.36 * k * i + 0.0), r=0)
    orb((0, 0, -0.52), 0.62, snow)
    if stage >= 1:
        orb((0, 0, 0.36), 0.44, snow)
    if stage == 2:
        dark = matte('2B2F45')
        for s in (-1, 1):
            orb((0.15 * s, -0.40, 0.48), 0.05, paint_mat(BLACK, rough=0.2), n=16)
            pipe([(0.52 * s, -0.05, -0.32), (0.86 * s, -0.12, 0.0), (1.12 * s, -0.12, 0.28)], [0.045, 0.04, 0.03], matte('7C5233'), n=14)
            pipe([(0.98 * s, -0.12, 0.12), (1.16 * s, -0.12, 0.10)], [0.028, 0.016], matte('7C5233'), n=10)
        lathe([(0.085, 0), (0, 0.42)], paint_mat(ORANGE), (0, -0.40, 0.36), (0.18, -0.95, 0.32), r=0)
        for x, z in ((-0.17, 0.24), (-0.09, 0.195), (0.0, 0.18), (0.09, 0.195), (0.17, 0.24)):
            orb((x, -0.42, z), 0.026, paint_mat(BLACK, rough=0.2), n=12)
        lathe([(0, 0), (0.50, 0), (0.50, 0.06), (0.34, 0.07), (0.31, 0.46), (0, 0.46)], dark, (0, 0, 0.70), r=0.02)
        ring((0, 0, 0.83), 0.325, 0.05, RED)
        ring((0, 0, 0.0), 0.40, 0.095, RED, squash=0.95)
        pipe([(0.20, -0.42, -0.02), (0.26, -0.58, -0.22), (0.25, -0.66, -0.48)], [0.085, 0.09, 0.09], paint_mat(RED), n=14)
        for z in (-0.30, -0.55):
            orb((-0.02, -0.60, z), 0.05, paint_mat(BLACK, rough=0.2), n=16)


# ---- Les instruments ----

def drum_alone():
    """Le tambour sans ses baguettes : Léo les tient (musicien.py)."""
    lathe([(0, -0.62), (1.0, -0.62), (1.0, 0.62), (0, 0.62)], paint_mat('EE4B40', rough=0.3), r=0.02)
    for z in (-0.58, 0.58):
        lathe([(0.98, z - 0.10), (1.10, z - 0.10), (1.10, z + 0.10), (0.98, z + 0.10)], paint_mat('FFC533', rough=0.25, coat=0.6), r=0.04)
    lathe([(0, 0.60), (0.99, 0.60), (0.99, 0.665), (0, 0.675)], matte('FFFBF2'), r=0.01)
    n = 16
    P = [(1.04 * math.sin(2 * math.pi * i / n), -1.04 * math.cos(2 * math.pi * i / n), 0.42 if i % 2 else -0.42) for i in range(n + 1)]
    for a, b in zip(P, P[1:]):
        pipe([a, b], 0.032, matte('FFFDF8'), n=10)
    for q in P[:-1]:
        orb(q, 0.062, paint_mat('FFC533', rough=0.2, coat=0.6), n=16)


@drawing(tilt=30)
def drum():
    """Le tambour de la classe, ses deux baguettes croisées."""
    drum_alone()
    for s in (-1, 1):
        a, b = (1.30 * s, -0.50, 1.10), (-0.40 * s, 0.05 + 0.14 * s, 0.80 + 0.06 * s)
        pipe([a, b], [0.062, 0.048], wood('F4CB98', 'DDA665', along='X'), n=10)
        orb(b, (0.14, 0.12, 0.11), wood('F4CB98', 'DDA665'))


def bell_alone():
    lathe([tuple(p) for p in smooth_line([(0, 0.30), (0.24, 0.28), (0.36, 0.05), (0.42, -0.35), (0.56, -0.68), (0.76, -0.86)], 50)] + [(0.70, -0.88), (0.36, -0.40), (0, -0.2)], gold(), r=0)
    ring((0, 0, -0.86), 0.75, 0.055, gold())
    ring((0, 0, -0.42), 0.445, 0.022, gold())
    orb((0.10, -0.05, -0.93), 0.15, metal('B98B2E'))
    lathe([(0, 0.28), (0.09, 0.30), (0.12, 0.42), (0.10, 0.60), (0.15, 0.86), (0.12, 1.02), (0, 1.06)], paint_mat(RED), r=0.04)
    ring((0, 0, 0.33), 0.11, 0.04, gold())


@drawing(tilt=10, floor=False)
def handbell():
    """La clochette dorée, penchée comme quand on la sonne ; deux ondes de chaque côté, bien écartées d'elle."""
    with placed(rot=(0, 24, 0)):
        bell_alone()
    # Autour du bas de la cloche, là d'où part le son.
    for s in (-1, 1):
        for k in (0, 1):
            R = 1.16 + 0.24 * k
            pipe([(-0.36 + s * R * math.cos(t), -0.1, -0.72 + R * math.sin(t)) for t in np.linspace(-0.30, 0.42, 12)], 0.036, paint_mat(YELLOW), n=24)


def maraca(c, handle=0.95):
    orb((0, 0, 0.62), (0.40, 0.40, 0.48), paint_mat(c, rough=0.2, coat=0.9))
    pipe([(0, 0, 0.22), (0, 0, -handle)], [0.075, 0.095], wood('EBB982', 'B9773F'), n=14)
    orb((0, 0, -handle - 0.02), 0.12, wood('EBB982', 'B9773F'))
    ring((0, 0, 0.20), 0.105, 0.04, paint_mat(YELLOW))
    lathe([(0.30, 0.53), (0.405, 0.53), (0.418, 0.60), (0.418, 0.66), (0.405, 0.73), (0.30, 0.73)], paint_mat(YELLOW), r=0)
    for i in range(10):
        t = 2 * math.pi * i / 10
        for z, r in ((0.86, 0.352), (0.40, 0.362)):
            orb((r * math.cos(t), r * math.sin(t), z), 0.045, paint_mat(WHITE), n=14)


@drawing(tilt=10, floor=False)
def maracas():
    """Deux maracas croisées."""
    for s, c, y in ((1, BLUE, 0.10), (-1, RED, -0.10)):
        with placed((0, y, -0.2), rot=(0, 30 * s, 0)):
            maraca(c)


@drawing(tilt=42)
def xylophone():
    """Le xylophone : des lames de plus en plus courtes, et sa baguette."""
    colors = ('E8372C', 'F68B2C', 'FFC933', '2FA866', '2F74E6', '8A55CC')
    for s in (-1, 1):
        with placed((0, 0.42 * s, -0.10), rot=(0, 0, -7 * s)):
            box((0, 0, 0), (2.75, 0.17, 0.17), wood('D9A46C', 'A9683A', along='X'), 0.03)
    for i, c in enumerate(colors):
        h, x = 1.70 - 0.19 * i, -1.10 + 0.44 * i
        box((x, 0, 0.05), (0.36, h, 0.12), paint_mat(c, rough=0.2, coat=0.9), 0.04)
        for s in (-1, 1):
            orb((x, s * h * 0.36, 0.115), (0.05, 0.05, 0.025), metal(), n=16)
    a, b = (1.45, -0.95, 0.95), (0.10, -0.12, 0.34)
    pipe([a, b], [0.05, 0.042], wood('F4CB98', 'DDA665', along='X'), n=10)
    orb(b, 0.15, paint_mat(RED, rough=0.2, coat=0.9))


@drawing(tilt=6, floor=False)
def wall_clock():
    """L'horloge du mur : trois heures."""
    dial(0.92, 3, 0, numbers=False)
    ring((0, 0.0, 0), 1.0, 0.13, paint_mat(BLUE, rough=0.25, coat=0.8), axis=(0, 1, 0))
    cyl((0, 0.05, 0), (0, 0.22, 0), 1.02, paint_mat(BLUE))


@drawing(tilt=18)
def noise_box():
    """La boîte à bruits : fermée sur son secret, des notes s'en échappent."""
    b = paint_mat('2F74E6', rough=0.35)
    with placed(rot=(0, 0, -16)):
        box((0, 0, -0.45), (1.9, 1.5, 1.05), b, 0.05)
        box((0, 0, 0.055), (1.72, 1.32, 0.04), matte('1B2A55'), 0.005)
        with placed((-0.95, 0, 0.12), rot=(0, -22, 0)):
            box((0.98, 0, 0.06), (2.04, 1.64, 0.20), paint_mat('5B95F5', rough=0.35), 0.05)
        word('?', 1.0, paint_mat('FFD23E', rough=0.25, coat=0.8), (0, -0.78, -0.45), t=0.08, r=0.02)
        for x in (-0.62, 0.62):
            for z in (-0.78, -0.12):
                orb((x + 0.12 * (1 if x > 0 else -1), -0.75, z), (0.07, 0.03, 0.07), paint_mat('9DC2FB'), n=16)
    for x, z, k, c, y in ((1.28, 0.62, 0.95, RED, -0.5), (0.78, 1.18, 1.0, GREEN, -0.3), (1.40, 1.30, 0.85, YELLOW, -0.2)):
        tune((x, y, z), c, k)


def trumpet_alone():
    """Une trompette dorée : l'embouchure à l'origine, le pavillon au bout de l'axe x."""
    brass = paint_mat('FFC22E', rough=0.2, coat=0.7, metal=0.5, emit=srgb('FFB21E'), power=0.10)
    pipe([(0, 0, 0), (0.62, 0, 0)], 0.026, brass, n=20)
    lathe([(0, -0.02), (0.050, -0.02), (0.056, 0.02), (0.030, 0.07), (0.026, 0.10), (0, 0.10)], metal('E9EDF5'), (0.0, 0, 0), (1, 0, 0), r=0.006)
    flare = [(0.028, 0.0), (0.030, 0.07), (0.042, 0.14), (0.068, 0.20), (0.118, 0.250), (0.180, 0.275)]
    lathe(flare + [(r - 0.010, z + 0.004) for r, z in flare[::-1]], brass, (0.60, 0, 0), (1.6, 0, 0), r=0.004)
    ring((0.875, 0, 0), 0.179, 0.013, brass, axis=(1, 0, 0))
    # Le tube replié dessous, et les trois pistons.
    pipe([(0.60, 0, 0), (0.20, 0, 0), (0.12, 0, -0.03), (0.10, 0, -0.085), (0.12, 0, -0.14), (0.20, 0, -0.165), (0.56, 0, -0.165), (0.64, 0, -0.14), (0.66, 0, -0.085), (0.64, 0, -0.03), (0.60, 0, 0)], 0.022, brass, n=60)
    for i in range(3):
        x = 0.30 + 0.085 * i
        cyl((x, 0, -0.19), (x, 0, 0.05), 0.034, brass, bevel=0.008)
        cyl((x, 0, 0.05), (x, 0, 0.085), 0.010, metal('E9EDF5'), bevel=0.002)
        cyl((x, 0, 0.085), (x, 0, 0.105), 0.028, paint_mat(RED, rough=0.25, coat=0.8), bevel=0.006)


def recorder_alone():
    """Une flûte à bec : le bec à l'origine, la flûte vers le bas, les trous vers nous."""
    body, dark = wood('F7DDB0', 'E8BE84', along='Z', rough=0.35), wood('A9683A', '7F4A26', along='Z', rough=0.35)
    lathe([(0, 0.03), (0.018, 0.02), (0.030, -0.03), (0.036, -0.10), (0.036, -0.13), (0, -0.13)], dark, r=0.004)
    lathe([(0, -0.13), (0.036, -0.13), (0.034, -0.44), (0.030, -0.50), (0, -0.50)], body, r=0.004)
    for z in (-0.135, -0.42):
        ring((0, 0, z), 0.036, 0.009, paint_mat(CREAM))
    lathe([(0, -0.50), (0.032, -0.50), (0.036, -0.54), (0.050, -0.62), (0.050, -0.635), (0, -0.635)], dark, r=0.006)
    box((0, -0.034, -0.105), (0.030, 0.014, 0.024), matte('3A2418'), 0.003)
    for i in range(6):
        orb((0, -0.034, -0.20 - 0.044 * i), (0.0095, 0.006, 0.0095), matte('3A2418'), n=14)


def wood_block_alone():
    """Un bloc de bois fendu, qu'on frappe."""
    box((0, 0, 0), (0.52, 0.20, 0.16), wood('EDB878', 'C98A4B', along='X', rough=0.35), 0.03)
    box((0, -0.10, 0.03), (0.40, 0.012, 0.022), matte('5B341C'), 0.004)


@drawing(tilt=8, floor=False)
def trumpet():
    with placed((-1.15, 0.2, -0.32), rot=(0, 0, -24)), placed(rot=(0, -20, 0), scale=2.7):
        trumpet_alone()


@drawing(tilt=8, floor=False)
def recorder():
    with placed((-0.62, 0, 0.72), rot=(0, 0, 0)), placed(rot=(0, -42, 0), scale=(4.4, 4.4, 2.9)):
        recorder_alone()


@drawing(tilt=20)
def wood_block():
    """Le bloc de bois et son maillet."""
    with placed(rot=(0, 0, -14), scale=4.4):
        wood_block_alone()
    a, b = (1.25, -0.75, 1.30), (0.10, -0.05, 0.62)
    pipe([a, b], [0.07, 0.055], wood('F4CB98', 'DDA665', along='X'), n=10)
    orb(b, 0.24, paint_mat(RED, rough=0.25, coat=0.8))


@drawing(tilt=6, floor=False)
def note_red():
    """Les notes qui s'envolent de ce que Léo joue."""
    tune((0, 0, 0), RED)


@drawing(tilt=6, floor=False)
def note_blue():
    tune((0, 0, 0), BLUE, double=True)


@drawing(tilt=6, floor=False)
def note_green():
    tune((0, 0, 0), GREEN)


# ---- Le pantin des articulations ----

BODY = dict(shoulder=(-0.33, 0, -0.10), elbow=(-0.80, -0.06, -0.20), wrist=(-0.92, -0.14, 0.24), hip=(-0.20, 0, -0.98), knee=(-0.40, -0.30, -1.42), ankle=(-0.34, -0.06, -1.90))


@drawing(tilt=6, margin=0.012)
def boy():
    """Un garçon en short et en tee-shirt : ses coudes, ses genoux et ses chevilles se voient."""
    s = paint_mat(SKIN, rough=0.5, coat=0.1, sss=0.12)
    top, short = paint_mat('F6B12C', rough=0.6, coat=0.05), paint_mat('2F6FD6', rough=0.6, coat=0.05)
    B = {k: np.array(v) for k, v in BODY.items()}
    MARKS.update(BODY)
    flip = np.array([-1, 1, 1])
    right = dict(shoulder=B['shoulder'] * flip, elbow=np.array([0.56, 0.0, -0.52]), wrist=np.array([0.64, -0.08, -0.92]), hip=B['hip'] * flip, knee=np.array([0.24, -0.02, -1.46]), ankle=np.array([0.24, 0.0, -1.94]))
    for J in (B, right):
        pipe([tuple(J['shoulder']), tuple(J['elbow'])], [0.10, 0.092], s, n=14)
        pipe([tuple(J['elbow']), tuple(J['wrist'])], [0.092, 0.072], s, n=14)
        orb(tuple(J['elbow']), 0.10, s)
        h = J['wrist'] + (J['wrist'] - J['elbow']) * 0.34
        orb(tuple(h), (0.105, 0.075, 0.125), s)
        d = (J['wrist'] - J['elbow']) / np.linalg.norm(J['wrist'] - J['elbow'])
        side = np.cross(d, [0, 1, 0])
        for k in (-1.5, -0.5, 0.5, 1.5):
            pipe([tuple(h + side * 0.045 * k + d * 0.05), tuple(h + side * 0.058 * k + d * 0.20)], 0.028, s, n=10)
        pipe([tuple(h - side * 0.06), tuple(h - side * 0.16 + d * 0.07)], 0.03, s, n=10)
        pipe([tuple(J['shoulder']), tuple(J['shoulder'] + (J['elbow'] - J['shoulder']) * 0.52)], [0.155, 0.15], top, n=10)
        pipe([tuple(J['hip']), tuple(J['knee'])], [0.13, 0.115], s, n=14)
        pipe([tuple(J['knee']), tuple(J['ankle'])], [0.115, 0.082], s, n=14)
        orb(tuple(J['knee']), 0.122, s)
        pipe([tuple(J['hip'] + np.array([0, 0, 0.05])), tuple(J['hip'] + (J['knee'] - J['hip']) * 0.52)], [0.185, 0.18], short, n=10)
        orb(tuple(J['ankle'] + np.array([0, -0.10, -0.14])), (0.13, 0.24, 0.105), paint_mat(RED))
    clay(lambda p: np.maximum(ellipsoid(p, (0, 0, -0.44), (0.40, 0.27, 0.62)), -0.92 - p[..., 2]), (-0.55, -0.4, -1.05), (0.55, 0.4, 0.35), top, step=0.028)
    clay(lambda p: ellipsoid(p, (0, 0, -0.94), (0.375, 0.255, 0.20)), (-0.55, -0.4, -1.25), (0.55, 0.4, -0.6), short, step=0.028)
    pipe([(0, 0, 0.05), (0, 0, 0.25)], 0.11, s, n=10)
    c = (0, -0.02, 0.58)
    head(c, 0.42)
    for k in (-1, 1):
        orb((0.415 * k, 0.0, 0.55), (0.065, 0.05, 0.09), s)
    def hair(p):
        q = p - np.array(c)
        d = ellipsoid(q, (0, 0.03, 0.05), (0.455, 0.45, 0.45))
        d = np.maximum(d, -(q[..., 2] - 0.12 - 0.22 * np.clip(-q[..., 1], 0, 1) + 0.30 * np.clip(q[..., 1], 0, 1)))
        return d + 0.010 * np.sin(np.arctan2(q[..., 0], q[..., 1]) * 15)
    clay(hair, (-0.6, -0.6, 0.2), (0.6, 0.65, 1.25), matte(HAIR['brun']), step=0.022)
    for x, a in ((-0.02, 14), (0.10, 34)):
        pipe([(x, -0.05, 1.05), (x + 0.03, -0.08, 1.14), (x + 0.12, -0.10, 1.17)], [0.055, 0.04, 0.012], matte(HAIR['brun']), n=14)

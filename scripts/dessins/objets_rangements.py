"""Les endroits où l'enfant range : le panier, l'armoire, le garage, le pré et les bacs de tri.

Chacun est en deux images de même cadre : le fond, et ce qui passe devant les pièces rangées.
"""
from objets import *

ALONG = dict(window=(0.0, 0.0, 3.0), margin=0, floor=False)


def arc(z, r, start, stop, wave=0, n=90, beat=22):
    """Un brin d'osier autour du panier, qui passe devant un montant sur deux."""
    t = np.linspace(start, stop, n)
    k = r + 0.026 * np.cos(t * beat / 2 + math.pi * wave)
    return [(a * math.cos(b), a * math.sin(b), z) for a, b in zip(k, t)]


def wicker(front):
    """L'osier du panier : tout le tour, ou seulement la moitié de devant."""
    a, b = (math.pi, 2 * math.pi) if front else (0, 2 * math.pi)
    tones = [matte(c) for c in ('D9A05A', 'C98A45', 'E3B06C')]
    rows = 11
    for i in range(rows):
        k = i / (rows - 1)
        pipe(arc(-1.20 + 0.90 * k, 0.665 + 0.215 * k, a, b, i % 2), 0.056, tones[i % 3], smooth=False, n=90)
    for i in range(22):
        t = 2 * math.pi * i / 22 + 0.07
        if a <= t <= b:
            pipe([(0.655 * math.cos(t), 0.655 * math.sin(t), -1.24), (0.875 * math.cos(t), 0.875 * math.sin(t), -0.27)], 0.030, matte('A96F35'), n=8)
    # Le bord, une tresse épaisse.
    for s in (0, 1):
        t = np.linspace(a, b, 260)
        pipe([((0.90 + 0.045 * math.cos(22 * x + math.pi * s)) * math.cos(x), (0.90 + 0.045 * math.cos(22 * x + math.pi * s)) * math.sin(x), -0.25 + 0.045 * math.sin(22 * x + math.pi * s)) for x in t], 0.050, matte('B87B3F' if s else 'CB9150'), smooth=False, n=260)


@drawing(tilt=16, **ALONG)
def basket_back():
    """Le panier vu de l'intérieur, et son anse."""
    wicker(False)
    lathe([(0, -1.18), (0.62, -1.18), (0.83, -0.30), (0.80, -0.30), (0.58, -1.12), (0, -1.12)], matte('7A4C24'), r=0.01)
    t = np.linspace(0, math.pi, 60)
    for s in (0, 1):
        pipe([(0.88 * math.cos(a) + 0.03 * math.cos(16 * a + math.pi * s), 0.03 * math.sin(16 * a + math.pi * s), -0.30 + 1.42 * math.sin(a) ** 0.85) for a in t], 0.050, matte('B87B3F' if s else 'CB9150'), n=160)


@drawing(tilt=16, **ALONG)
def basket_front():
    wicker(True)


@drawing(tilt=9, **{**ALONG, 'window': (0.0, 0.0, 3.2)})
def wardrobe_back():
    """L'armoire ouverte : la tringle et ses cintres."""
    w, dark = wood('E3AE72', 'C48A4E'), matte('8B5A33')
    box((0, 0.42, 0.02), (1.66, 0.06, 2.44), dark, 0.01)
    for s in (-1, 1):
        box((0.80 * s, 0.10, 0.02), (0.09, 0.70, 2.44), w, 0.025)
        # Les portes, grandes ouvertes.
        with placed((0.845 * s, -0.24, 0.12), rot=(0, 0, 83 * s)):
            box((0.40 * s, 0, 0), (0.80, 0.06, 2.10), w, 0.025)
            box((0.40 * s, -0.035 * 1, 0), (0.56, 0.03, 1.82), wood('EDBE88', 'D39B60'), 0.02)
    box((0, 0.10, 1.25), (1.86, 0.80, 0.11), w, 0.035)
    box((0, 0.10, -1.22), (1.70, 0.72, 0.09), w, 0.02)
    box((0, 0.10, -0.80), (1.56, 0.62, 0.05), w, 0.01)
    cyl((-0.76, 0.05, 0.98), (0.76, 0.05, 0.98), 0.035, metal())
    for x, c in ((-0.40, 'F2B8C6'), (0.05, '8CC6F0'), (0.46, 'FFD87A')):
        pipe([(x + 0.02, 0.02, 0.90), (x - 0.035, 0.02, 0.985), (x + 0.03, 0.02, 1.04), (x + 0.05, 0.02, 0.98)], 0.014, metal(), n=16)
        pipe([(x, 0.02, 0.90), (x - 0.22, 0.02, 0.76), (x + 0.22, 0.02, 0.76), (x, 0.02, 0.90)], 0.026, paint_mat(c), smooth=False, n=60)


@drawing(tilt=9, **{**ALONG, 'window': (0.0, 0.0, 3.2)})
def wardrobe_front():
    """Les deux tiroirs du bas."""
    w = wood('EDBE88', 'D39B60', along='X')
    for s in (-1, 1):
        box((0.375 * s, -0.24, -1.00), (0.72, 0.10, 0.34), w, 0.035)
        orb((0.375 * s, -0.33, -1.00), 0.055, gold(), n=24)


@drawing(tilt=8, **ALONG)
def garage():
    """Le garage, son rideau levé et son enseigne."""
    wall, inside = matte('FBE9CB'), matte('5B6580')
    box((0, 0.55, -0.32), (1.80, 0.05, 1.90), inside, 0.01)
    for s in (-1, 1):
        box((0.89 * s, 0.15, -0.28), (0.13, 0.85, 1.96), wall, 0.02)
        box((0.78 * s, 0.30, -0.36), (0.05, 0.55, 1.78), matte('47506A'), 0.01)
    box((0, -0.22, 0.78), (1.90, 0.12, 0.24), wall, 0.02)
    flat([(-0.94, 0), (0.94, 0), (0, 0.50)], 0.12, wall, (0, -0.22, 0.86), r=0.015)
    for i in range(3):
        box((0, -0.16 + 0.03 * i, 0.60 - 0.115 * i), (1.66, 0.05, 0.10), matte('C4CEE0' if i % 2 else 'D7DEEC'), 0.03)
    r = paint_mat(RED, rough=0.4)
    for s in (-1, 1):
        box((0.52 * s, -0.10, 1.17), (1.24, 0.72, 0.10), r, 0.035, rot=(0, 27.5 * s, 0))
    # L'enseigne : une voiture dans un rond.
    flat(disc_outline((0, 0), 0.215), 0.04, paint_mat('2F6BE0'), (0, -0.30, 0.94), r=0.012)
    car = [(-0.15, -0.055), (0.15, -0.055), (0.15, 0.02), (0.095, 0.03), (0.055, 0.095), (-0.06, 0.095), (-0.10, 0.03), (-0.15, 0.015)]
    flat(car, 0.03, matte(WHITE), (0, -0.335, 0.935), r=0.006, corner=0.012)
    for x in (-0.08, 0.08):
        flat(disc_outline((0, 0), 0.036, 20), 0.03, matte(WHITE), (x, -0.335, 0.875), r=0.004)
    box((0, -0.15, -1.30), (2.6, 1.9, 0.08), matte('A9B3C9'), 0.02)
    for x in (-0.32, 0.32):
        box((x, -0.72, -1.255), (0.06, 0.5, 0.01), matte(WHITE), 0.002)


@drawing(tilt=8, **ALONG)
def fence():
    """La clôture blanche du pré, et quelques touffes d'herbe."""
    m = matte('FFFFFF')
    for z in (-0.80, -1.12):
        box((0, 0.05, z), (1.94, 0.05, 0.10), m, 0.02)
    for i in range(5):
        x = -0.80 + 0.40 * i
        flat([(-0.085, 0), (0.085, 0), (0.085, 0.66), (0, 0.77), (-0.085, 0.66)], 0.07, m, (x, -0.02, -1.38), r=0.02, corner=0.02)
    rng = np.random.default_rng(4)
    for i in range(46):
        x, h = rng.uniform(-0.88, 0.88), rng.uniform(0.09, 0.20)
        pipe([(x, -0.12 - rng.uniform(0, 0.1), -1.46), (x + rng.normal(0, 0.02), -0.14, -1.46 + h * 0.6), (x + rng.normal(0, 0.05), -0.12, -1.46 + h)], [0.020, 0.003], matte(('4FB35E', '69C872')[i % 2]), n=8)


BINS = {'yellow': ('FFC933', 'E9AE12'), 'green': ('35AE6E', '1F8D54'), 'brown': ('A5713F', '7F5228')}


def bins(color):
    light_, dark = BINS[color]

    def back():
        """Le bac ouvert : son couvercle levé, et l'intérieur."""
        m, d = paint_mat(light_, rough=0.35), paint_mat(dark, rough=0.4)
        with placed((0, 0.52, -0.30), rot=(-9, 0, 0)):
            box((0, 0, 0.52), (1.72, 0.09, 1.00), m, 0.05)
            box((0, -0.05, 0.52), (1.48, 0.05, 0.78), d, 0.04)
            cyl((-0.70, 0.02, -0.02), (0.70, 0.02, -0.02), 0.055, d)
        box((0, 0.45, -0.70), (1.60, 0.06, 0.76), matte(dark), 0.01)
        for s in (-1, 1):
            box((0.82 * s, 0, -0.58), (0.06, 0.92, 0.55), matte(dark), 0.01)
        box((0, 0, -1.00), (1.5, 0.9, 0.05), matte('3B3A40'), 0.0)
        for y, s in ((0.47, (1.86, 0.10, 0.10)),):
            box((0, y, -0.32), s, m, 0.035)
        for s in (-1, 1):
            box((0.89 * s, 0, -0.32), (0.10, 1.0, 0.10), m, 0.035)

    def front():
        """La paroi de devant, son rond blanc et ses roues."""
        m = paint_mat(light_, rough=0.35)
        flat([(-0.76, 0), (0.76, 0), (0.90, 1.0), (-0.90, 1.0)], 0.10, m, (0, -0.45, -1.32), r=0.03, corner=0.06)
        box((0, -0.47, -0.32), (1.88, 0.14, 0.13), m, 0.045)
        for s in (-1, 1):
            cyl((0.52 * s, -0.36, -1.27), (0.52 * s, -0.50, -1.27), 0.12, matte('2B3044'))
        flat(disc_outline((0, 0), 0.375), 0.05, matte(WHITE), (0, -0.52, -0.835), r=0.015)
    back.__name__, front.__name__ = f'bin_{color}_back', f'bin_{color}_front'
    drawing(tilt=20, **ALONG)(back), drawing(tilt=20, **ALONG)(front)


for color in BINS:
    bins(color)

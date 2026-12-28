"""Matières, aliments, eau et déchets."""
from objets import *
from objets_outils import WATER, drop, flame, light
from objets_choses import poly_distance


@drawing(tilt=24)
def cork():
    """Un bouchon de liège, piqué de petits trous."""
    rng = np.random.default_rng(4)
    dots = [(rng.uniform(0, 6.28), rng.uniform(-0.9, 0.9), rng.uniform(0.03, 0.08)) for _ in range(90)]
    tops = [(rng.uniform(-0.5, 0.5), rng.uniform(-0.5, 0.5), rng.uniform(0.03, 0.07)) for _ in range(30)]
    def one(m=None):
        def field(p):
            r = np.hypot(p[..., 0], p[..., 1])
            R = 0.60 - 0.05 * p[..., 2]
            q = np.stack([r - R, np.abs(p[..., 2]) - 1.0], -1) + 0.08
            return np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - 0.08 + 0.006 * np.sin(p[..., 0] * 31) * np.sin(p[..., 1] * 29) * np.sin(p[..., 2] * 27)
        def tint(v):
            a = np.arctan2(v[:, 1], v[:, 0])
            near = np.full(len(v), 9.0)
            side = np.abs(v[:, 2]) < 0.95
            for t, z, r in dots:
                k = np.abs((a - t + math.pi) % (2 * math.pi) - math.pi) * 0.6
                near = np.where(side, np.minimum(near, np.hypot(k, (v[:, 2] - z) * 1.7) - r), near)
            for x, y, r in tops:
                near = np.where(~side, np.minimum(near, np.hypot(v[:, 0] - x, v[:, 1] - y) - r), near)
            return blend(srgb('8F5A33'), srgb('DDAE78'), step(-0.03, 0.02, near)) * (0.96 + 0.05 * np.sin(v[:, 2:3] * 23))
        clay(field, (-0.75, -0.75, -1.1), (0.75, 0.75, 1.1), step=0.016, tint=tint, rough=0.9, coat=0)
    with placed((-0.45, 0.25, 0.0)):
        one()
    with placed((0.75, -0.55, -0.38), rot=(0, 90, 35)):
        one()


@drawing(tilt=24)
def sugar():
    """Un sucrier plein de morceaux de sucre, et un morceau devant, avec quelques grains."""
    blue = paint_mat('4C86EE', rough=0.2, coat=0.9)
    with placed((0.16, 0.45, 0)):
        # Un bol tout simple, son bord blanc.
        lathe([(0, -0.78), (0.40, -0.78), (0.42, -0.70), (0.66, -0.50), (0.84, -0.18), (0.88, 0.10), (0.80, 0.10), (0.76, -0.14), (0.60, -0.40), (0, -0.50)], blue, r=0.03)
        ring((0, 0, 0.11), 0.84, 0.052, paint_mat(WHITE, rough=0.2, coat=0.9))
        for c, a, b in (((-0.38, -0.30, 0.18), 24, 14), ((0.34, -0.32, 0.17), -30, 8), ((-0.02, 0.30, 0.20), 80, 0), ((-0.50, 0.22, 0.16), -50, 10), ((0.50, 0.24, 0.16), 40, -8), ((0.0, -0.08, 0.50), 10, -6), ((0.02, -0.42, 0.24), -4, 26)):
            sugar_lump(c, a, b)
    # Celui de devant, plus grand : c'est lui qu'on nomme.
    sugar_lump((-0.52, -0.78, -0.46), 28, 0, 1.55)
    rng = np.random.default_rng(9)
    grain = paint_mat(WHITE, rough=0.3)
    for i in range(34):
        orb((rng.uniform(-0.25, 0.95), rng.uniform(-1.15, -0.72), -0.765), rng.uniform(0.014, 0.024), grain, n=8)


def window_frame(w=2.1, h=2.1):
    m = wood('E2A867', 'BE7B42', along='X')
    v = wood('E2A867', 'BE7B42', along='Z')
    for s in (-1, 1):
        box((s * w / 2, 0, 0), (0.20, 0.26, h - 0.18), v, 0.03)
        box((0, 0, s * h / 2), (w + 0.20, 0.26, 0.20), m, 0.03)
    box((0, 0, 0), (0.12, 0.18, h - 0.2), v, 0.03)
    for s in (-1, 1):
        box((s * w / 4, 0, 0), (w / 2 - 0.13, 0.18, 0.12), m, 0.03)
    box((0, -0.12, -h / 2 - 0.13), (w + 0.45, 0.46, 0.11), m, 0.03)


@drawing(tilt=6, floor=False)
def window():
    """Une fenêtre : à travers la vitre, on voit le jardin."""
    path = scrap('jardin')
    im = Image.new('RGB', (900, 900))
    d = ImageDraw.Draw(im)
    for y in range(900):
        k = y / 900
        d.line((0, y, 900, y), fill=(round(120 + 90 * k), round(195 + 40 * k), 252))
    d.ellipse((640, 90, 790, 240), fill='#FFD54A')
    for x, y, r in ((150, 210, 60), (225, 180, 80), (310, 215, 58)):
        d.ellipse((x - r, y - r * 0.75, x + r, y + r * 0.75), fill='white')
    d.ellipse((-300, 610, 650, 1500), fill='#8BD27A')
    d.ellipse((250, 660, 1300, 1600), fill='#62B95C')
    d.rectangle((640, 560, 670, 760), fill='#8A5A33')
    for x, y, r in ((655, 500, 105), (590, 560, 75), (720, 560, 75)):
        d.ellipse((x - r, y - r, x + r, y + r), fill='#2F9A52')
    shine = Image.new('RGBA', im.size, (255, 255, 255, 0))
    e = ImageDraw.Draw(shine)
    for ox, oy in ((0, 0), (450, 0), (0, 450), (450, 450)):
        for a, b in ((60, 130), (170, 200)):
            e.polygon([(ox + a, oy + 400), (ox + b, oy + 400), (ox + b + 210, oy + 60), (ox + a + 210, oy + 60)], fill=(255, 255, 255, 88))
    Image.alpha_composite(im.convert('RGBA'), shine).convert('RGB').save(path)
    sheet(2.0, 2.0, picture(path, rough=0.12, coat=0.6), (0, 0.02, 0), t=0)
    window_frame()


@drawing(tilt=4, floor=False)
def balloon():
    m = paint_mat(RED, rough=0.08, coat=1.0, sss=0.08)
    prof = [(0, 1.15), (0.42, 1.06), (0.76, 0.76), (0.88, 0.32), (0.78, -0.12), (0.52, -0.52), (0.22, -0.82), (0.07, -0.94)]
    lathe([tuple(p) for p in smooth_line(prof, 60)], m, r=0)
    lathe([(0.06, -0.92), (0.09, -0.98), (0.17, -1.09), (0.15, -1.10), (0.0, -1.0)], m, r=0.02)
    pipe([(0, 0, -1.0), (0.09, 0, -1.3), (-0.08, 0, -1.65), (0.10, 0, -2.0), (0.02, 0, -2.25)], 0.02, matte('78849F'))
    orb((-0.36, -0.62, 0.72), (0.10, 0.05, 0.20), glow(WHITE, 0.9), rot=(-30, 26, 0))


@drawing(tilt=6, floor=False)
def pinwheel():
    """Un moulin à vent d'enfant : quatre ailes pliées, un bâton."""
    pipe([(0, 0.16, 0.1), (0, 0.16, -1.9)], 0.055, wood('F0C48A', 'D9A05E'), n=10)
    for i, c in enumerate((RED, YELLOW, GREEN, BLUE)):
        with placed(rot=(0, 90 * i + 8, 0)):
            # Une aile : un coin replié jusqu'au centre.
            n, k = 18, 12
            v, f = [], []
            for a in range(n + 1):
                for b in range(k + 1):
                    u, w = a / n, b / k
                    base = np.array([0, 0, 0]) * (1 - u) + np.array([0, 0, 1.12]) * u
                    edge = np.array([0, 0, 0]) * (1 - u) + np.array([0.98, 0, 0.86]) * u
                    p = base * (1 - w) + edge * w
                    p[1] = -0.40 * math.sin(math.pi * w) * u - 0.05 - 0.12 * w * u
                    v.append(p)
            for a in range(n):
                for b in range(k):
                    q = a * (k + 1) + b
                    f.append((q, q + 1, q + k + 2, q + k + 1))
            ob = mesh(v, f, paint_mat(c, rough=0.3), angle=180)
            s = ob.modifiers.new('e', 'SOLIDIFY')
            s.thickness = 0.02
            flat([(0, 0), (0.98, 0.86), (0.50, 0.30)], 0.02, paint_mat({RED: 'C92F27', YELLOW: 'E5A413', GREEN: '1F8D50', BLUE: '2A5CC0'}[c]), (0, -0.02, 0), r=0.005)
    orb((0, -0.24, 0), 0.13, paint_mat(WHITE))


@drawing(tilt=22, fine=True)
def ice_cube():
    """Deux glaçons qui commencent à fondre."""
    ice = glass('A6DBFA', 0.42, 0.98)
    clay(lambda p: np.maximum(ellipsoid(p, (0.05, -0.05, -0.62), (1.30, 0.95, 0.10)) - 0.03 * np.sin(p[..., 0] * 5) * np.sin(p[..., 1] * 6), -0.66 - p[..., 2]), (-1.5, -1.2, -0.75), (1.6, 1.1, -0.4), WATER(), step=0.03)
    for c, turn, s in (((-0.30, 0.12, -0.02), 24, 1.05), ((0.72, -0.38, -0.27), -20, 0.72)):
        with placed(c, rot=(0, 0, turn), scale=s):
            box((0, 0, 0), (1.12, 1.12, 1.12), ice, 0.12)
            for x, y, z, r in ((-0.2, -0.2, 0.1, 0.10), (0.15, 0.0, -0.15, 0.07), (0.1, -0.25, 0.25, 0.05), (-0.1, 0.1, -0.3, 0.06)):
                orb((x, y, z), r, glass('FFFFFF', 0.5, 1.0), n=20)
            box((-0.30, -0.575, 0.20), (0.10, 0.01, 0.50), glow(WHITE, 0.8), 0.004)
            box((-0.14, -0.575, 0.30), (0.05, 0.01, 0.28), glow(WHITE, 0.8), 0.004)


def puff(c, r, m):
    orb(c, r, m, n=32)


@drawing(tilt=16, fine=True)
def butter():
    """Une motte de beurre dans son assiette, avec une tranche déjà coupée."""
    lathe([(0, -0.62), (0.75, -0.62), (1.42, -0.46), (1.44, -0.40), (0.80, -0.54), (0, -0.54)], paint_mat('6FB1F2', rough=0.2, coat=0.8), r=0.03)
    m = paint_mat('FFDB5C', rough=0.42, coat=0.35, sss=0.12)
    with placed((0, 0, 0), rot=(0, 0, -24)):
        box((0.22, 0.05, -0.17), (1.28, 0.74, 0.72), m, 0.07)
        box((-0.62, 0.02, -0.20), (0.15, 0.72, 0.70), m, 0.045, rot=(0, -9, 0))
        box((-0.96, -0.02, -0.46), (0.68, 0.70, 0.14), m, 0.05, rot=(0, 3, 6))


@drawing(tilt=16, fine=True)
def salt():
    """Une salière en verre, couchée sur son petit tas de sel."""
    grain = paint_mat('FFFFFF', rough=0.7, coat=0.05)
    rng = np.random.default_rng(12)
    lathe([(0, -0.95), (0.46, -0.95), (0.52, -0.70), (0.44, 0.34), (0.36, 0.46), (0, 0.46)], glass('CFE6F7', 0.22, 0.75), (-0.42, 0.25, 0), r=0.05)
    lathe([(0, -0.88), (0.40, -0.88), (0.45, -0.66), (0.405, 0.02), (0, 0.06)], grain, (-0.42, 0.25, 0), r=0.03)
    lathe([(0.40, 0.42), (0.45, 0.44), (0.45, 0.66), (0.36, 0.86), (0.16, 0.95), (0, 0.96)], metal(), (-0.42, 0.25, 0), r=0.04)
    for x, y in ((0, -0.05), (0.13, -0.13), (-0.13, -0.13), (0.07, -0.26), (-0.07, -0.26)):
        orb((-0.42 + x, 0.25 + y, 0.955 - 0.9 * (x * x + y * y)), (0.035, 0.035, 0.02), matte('39405C'), n=14)
    def heap(p):
        r = np.hypot((p[..., 0] - 0.62) / 1.25, p[..., 1] + 0.42)
        g = 0.012 * np.sin(p[..., 0] * 61) * np.sin(p[..., 1] * 57) * np.sin(p[..., 2] * 59)
        return np.maximum((p[..., 2] + 0.44 + 0.95 * np.hypot(r, 0.10) - 0.10) * 0.68, -0.955 - p[..., 2]) + g
    clay(heap, (-0.3, -1.2, -1.0), (1.5, 0.35, -0.2), grain, step=0.018)
    for _ in range(46):
        t, r = rng.uniform(0, 6.28), rng.uniform(0.50, 0.86)
        orb((0.62 + 1.2 * r * math.cos(t), -0.42 + r * math.sin(t) * 0.8, -0.94), rng.uniform(0.014, 0.026), grain, n=8)


def cloud(m, c=(0, 0, 0), s=1.0):
    with placed(c, scale=s):
        blobs = [((-0.72, 0, 0), 0.42), ((-0.28, 0, 0.25), 0.54), ((0.32, 0.02, 0.20), 0.48), ((0.78, 0, -0.02), 0.38), ((0.05, -0.05, -0.05), 0.48)]
        def f(p):
            d = None
            for q, r in blobs:
                e = np.linalg.norm(p - np.array(q), axis=-1) - r
                d = e if d is None else union(d, e, 0.10)
            return union(d, ellipsoid(p, (0, 0, -0.24), (1.05, 0.36, 0.20)), 0.1)
        clay(f, (-1.3, -0.7, -0.6), (1.3, 0.7, 0.95), m, step=0.03)


@drawing(tilt=4, floor=False)
def rain():
    cloud(matte('9AA8C6'), (0.0, 0.0, 0.62), 1.15)
    for i, (x, z) in enumerate(((-0.90, -0.38), (-0.30, -0.36), (0.30, -0.38), (0.90, -0.36), (-0.62, -0.86), (0.0, -0.86), (0.62, -0.86), (-0.90, -1.34), (-0.30, -1.36), (0.30, -1.34), (0.90, -1.36))):
        with placed((x, 0, z), rot=(0, 10, 0)):
            drop((0, 0, 0), 0.14)


@drawing(tilt=10, fine=True)
def plastic_bottle():
    """Une bouteille d'eau en plastique, froissée de côtes, à moitié pleine."""
    prof = [(0, -1.25), (0.36, -1.25), (0.43, -1.15)]
    for i in range(4):
        z = -1.05 + 0.13 * i
        prof += [(0.44, z), (0.41, z + 0.065)]
    prof += [(0.44, -0.50), (0.42, -0.45), (0.42, 0.10), (0.44, 0.15), (0.43, 0.40), (0.32, 0.66), (0.17, 0.85), (0.16, 0.98)]
    lathe(prof, glass('8FCBF7', 0.30, 0.96), r=0.03)
    lathe([(0, -1.20), (0.37, -1.18), (0.395, -0.5), (0.40, 0.24), (0, 0.24)], glass('58AEF6', 0.55, 0.85), r=0.03)
    lathe([(0.435, -0.44), (0.435, 0.09)], paint_mat(BLUE, rough=0.4), r=0)
    drop((0, -0.42, -0.24), 0.13, paint_mat(WHITE))
    lathe([(0, 0.96), (0.20, 0.96), (0.20, 1.18), (0, 1.18)], paint_mat(RED), r=0.03)
    for i in range(20):
        t = 2 * math.pi * i / 20
        cyl((0.20 * math.cos(t), 0.20 * math.sin(t), 0.98), (0.20 * math.cos(t), 0.20 * math.sin(t), 1.14), 0.012, paint_mat('C92F27'), n=8, bevel=0)


@drawing(tilt=14, fine=True)
def jar():
    """Un bocal en verre, vide, avec son couvercle."""
    prof = [(0, -1.0), (0.62, -1.0), (0.74, -0.88), (0.74, 0.40), (0.62, 0.62), (0.58, 0.66), (0.58, 0.80)]
    lathe(prof, glass('9ADBD0', 0.22, 0.97), r=0.07)
    lathe([(0, -0.92), (0.58, -0.92), (0.66, -0.82), (0.66, 0.36), (0.52, 0.60)], glass('9ADBD0', 0.10, 0.75), r=0.07)
    lathe([(0, 0.68), (0.67, 0.68), (0.67, 0.92), (0, 0.92)], gold(), r=0.04)
    ring((0, 0, 0.70), 0.665, 0.03, gold())
    for x, z, h in ((-0.42, -0.15, 0.85), (-0.26, 0.10, 0.45)):
        with placed((x, -math.sqrt(0.745 ** 2 - x * x), z), rot=(0, 0, math.degrees(math.asin(x / 0.745)))):
            box((0, 0, 0), (0.07, 0.012, h), glow(WHITE, 0.9), 0.005)


@drawing(tilt=24)
def carton():
    """Une boîte en carton, ses rabats ouverts."""
    c, dark = matte('D9A469'), matte('B98247')
    with placed(rot=(0, 0, -24)):
        for s in (-1, 1):
            box((0.86 * s, 0, 0), (0.05, 1.40, 1.15), c, 0.01)
            box((0, 0.70 * s, 0), (1.72, 0.05, 1.15), c, 0.01)
        box((0, 0, -0.55), (1.72, 1.40, 0.05), dark, 0.01)
        for s in (-1, 1):
            with placed((0.88 * s, 0, 0.575), rot=(0, 118 * s if s > 0 else 0, 0)):
                pass
            with placed((0.88 * s, 0, 0.57), rot=(0, 28 * s, 0)):
                box((0.29 * s, 0, 0), (0.58, 1.38, 0.04), matte('E4B47C'), 0.01)
            with placed((0, 0.72 * s, 0.57), rot=(-34 * s, 0, 0)):
                box((0, 0.25 * s, 0), (1.70, 0.50, 0.04), matte('E4B47C'), 0.01)
        box((0, -0.730, -0.02), (0.30, 0.012, 1.10), matte('F0D6AE'), 0.002)
        for x in (0.44, 0.64):
            flat([(-0.03, -0.14), (0.03, -0.14), (0.03, 0.04), (0.085, 0.04), (0, 0.16), (-0.085, 0.04), (-0.03, 0.04)], 0.012, matte('8A5A33'), (x, -0.73, -0.30), r=0.002)


@drawing(tilt=30)
def peel():
    """Une peau de banane jetée par terre : quatre pans, la queue en l'air."""
    y, inner = paint_mat('FFCB2E', rough=0.45), matte('FFF1C4')
    for turn, out, w, curl in ((205, 1.10, 0.27, 0.30), (-25, 1.05, 0.29, 0.10), (95, 1.05, 0.26, 0.10), (-95, 1.15, 0.28, 0.16)):
        with placed(rot=(0, 0, turn)):
            line = [(0, -0.02, 0.62), (0, -0.16, 0.56), (0, -0.44, 0.20), (0, -0.78 * out, -0.20), (0, -1.12 * out, -0.24), (0, -1.36 * out, -0.24 + curl)]
            ribbon(line, lambda u: 0.08 + 0.95 * w * math.sin(math.pi * min(u * 0.80 + 0.14, 1)) ** 0.9, inner, t=0.055, cup=-0.32, back=y)
    pipe([(0, 0, 0.50), (0.02, 0, 0.78), (0.10, 0, 1.04)], [0.13, 0.085, 0.075], y)
    cyl((0.10, 0, 1.03), (0.13, 0, 1.13), 0.082, matte('6B4A26'))
    for x, z in ((0.10, 0.18), (-0.12, 0.32)):
        orb((x, -0.40, z), (0.045, 0.02, 0.07), matte('8A5A26'), rot=(35, 0, 0))


def tap(on):
    m = metal('97A4BC', 0.18)
    box((-0.98, 0.0, 0.35), (0.12, 0.62, 0.62), m, 0.05)
    pipe([(-0.95, 0, 0.35), (-0.3, 0, 0.35), (0.35, 0, 0.35), (0.62, 0, 0.22), (0.68, 0, -0.08)], [0.17, 0.17, 0.165, 0.16, 0.15], m)
    lathe([(0, 0), (0.20, 0), (0.20, 0.06), (0, 0.06)], m, (0.68, 0, -0.18), r=0.02)
    lathe([(0, 0), (0.18, 0), (0.12, 0.16), (0.07, 0.20), (0.07, 0.42), (0, 0.42)], m, (-0.18, 0, 0.46), r=0.03)
    with placed((-0.18, 0, 0.92), rot=(0, 0, 40 if on else 0)):
        for a in (0, 90):
            with placed(rot=(0, 0, a)):
                pipe([(-0.33, 0, 0), (0.33, 0, 0)], 0.06, paint_mat(GREEN if on else RED), n=10)
                for s in (-1, 1):
                    orb((0.35 * s, 0, 0), 0.10, paint_mat(GREEN if on else RED))
        orb((0, 0, 0.03), 0.13, paint_mat(GREEN if on else RED))
    # Le lavabo.
    lathe([(0, -1.12), (0.50, -1.12), (0.95, -0.72), (1.02, -0.70), (1.02, -0.62), (0.90, -0.64), (0.48, -1.02), (0, -1.02)], paint_mat('DDE8F8', rough=0.2, coat=0.8), (0.55, 0, 0), r=0.05)
    if on:
        pipe([(0.68, 0, -0.18), (0.68, 0, -0.5), (0.67, 0, -0.80)], [0.12, 0.105, 0.115], paint_mat('58AFF6', rough=0.05, coat=1.0))
        lathe([(0, -0.76), (0.82, -0.76)], paint_mat('58AFF6', rough=0.05, coat=1.0), (0.55, 0, 0), r=0)
        for a in range(0, 360, 45):
            t = math.radians(a)
            orb((0.68 + 0.26 * math.cos(t), 0.26 * math.sin(t), -0.68 + 0.04 * (a % 90 > 0)), 0.055, paint_mat('BFE4FD', rough=0.05, coat=1.0), n=16)


@drawing(tilt=16)
def tap_on():
    tap(True)


@drawing(tilt=16)
def tap_off():
    tap(False)


def paper_ball(c, r, seed, m=None):
    """Du papier froissé : une boule cabossée de plis francs."""
    import bmesh
    rng = np.random.default_rng(seed)
    bm = bmesh.new()
    bmesh.ops.create_icosphere(bm, subdivisions=5, radius=1.0)
    v = np.array([q.co for q in bm.verts])
    bump = np.zeros(len(v))
    for size, count in ((0.20, 16), (0.11, 30)):
        d = rng.normal(0, 1, (count, 3))
        d /= np.linalg.norm(d, axis=1, keepdims=True)
        # Chaque pli est une arête : l'écart entre les deux points les plus proches.
        near = np.sort(np.arccos(np.clip(v @ d.T, -1, 1)), axis=1)
        bump += size * np.clip((near[:, 1] - near[:, 0]) * 2.2, 0, 1)
    for q, k in zip(bm.verts, bump):
        q.co *= 1.12 - k
    me = bpy.data.meshes.new('papier')
    bm.to_mesh(me)
    bm.free()
    ob = bpy.data.objects.new('papier', me)
    bpy.context.collection.objects.link(ob)
    return add(ob, m or matte('F7F8FC'), Matrix.Translation(c) @ Matrix.Diagonal((r, r, r, 1)), angle=14)


@drawing(tilt=50, sky=('7DB85B', '7DB85B'), fine=True, margin=0, window=(0, 0, 3.0))
def litter():
    """L'herbe du parc salie : des feuilles froissées, des boules de papier et un emballage déchiré, jetés par terre. Le sol remplit l'image."""
    box((0, 0, -0.10), (5.0, 6.0, 0.2), matte('6DBB55'), 0.02)
    rng = np.random.default_rng(8)
    # Des touffes d'herbe et deux pâquerettes.
    v, f = [], []
    for i in range(5200):
        x, y = rng.uniform(-1.9, 1.9), rng.uniform(-2.4, 2.4)
        a, h = rng.uniform(0, math.pi), rng.uniform(0.07, 0.17)
        dx, dy, lx, ly = 0.013 * math.cos(a), 0.013 * math.sin(a), rng.normal(0, 0.035), rng.normal(0, 0.035)
        k = len(v)
        v += [(x - dx, y - dy, 0), (x + dx, y + dy, 0), (x + lx, y + ly, h)]
        f.append((k, k + 1, k + 2))
    ob = mesh(v, f, material('herbe', rough=0.7, attribute='teinte'), angle=180)
    tone = np.repeat(rng.uniform(0, 1, len(v) // 3), 3)
    paint(ob, lambda q: mix(mix(flatly('4E9F3F', len(q)), '9BD66B', tone), '3F8C38', step(0.05, 0.0, q[:, 2]) * 0.6))
    lines = lambda u, k: step(0.30, 0.16, np.abs(((k + 2) * 4.6) % 1 - 0.5)) * (np.abs(u) < 0.76) * (np.abs(k) < 0.86) * 0.9
    creased(1.35, 1.10, (-0.62, 0.72, 0.10), 22, 3, ('4F7FD8', lines), rough=0.13)
    paper_ball((0.80, 0.86, 0.38), 0.42, 1)
    paper_ball((-0.88, -0.74, 0.29), 0.33, 3)
    paper_ball((0.16, -0.02, 0.22), 0.25, 5, matte('FFE48C'))
    stripes = lambda u, k: step(0.05, 0.12, np.abs(((u + k * 0.4 + 3) * 2.6) % 1 - 0.5) - 0.13)
    creased(1.05, 0.78, (0.72, -0.88, 0.09), -28, 11, ('F0453F', stripes), rough=0.16, curl=0.42)


@drawing(tilt=16)
def bin():
    """Une poubelle : le papier froissé tombe dedans."""
    g, d = paint_mat('2FA866'), paint_mat('1F8D50')
    lathe([(0, -1.2), (0.60, -1.2), (0.76, 0.25), (0.68, 0.25), (0.52, -1.1), (0, -1.1)], g, r=0.04)
    for i in range(14):
        t = 2 * math.pi * i / 14
        pipe([(0.615 * math.cos(t), 0.615 * math.sin(t), -1.06), (0.735 * math.cos(t), 0.735 * math.sin(t), 0.08)], 0.028, d, n=10)
    ring((0, 0, 0.25), 0.75, 0.05, d)
    lathe([(0, 0.02), (0.68, 0.02)], matte('17442C'), r=0)
    paper_ball((-0.30, -0.10, 0.22), 0.24, 5)
    paper_ball((0.28, -0.05, 0.18), 0.22, 6, matte('FFE9A8'))
    paper_ball((0.10, -0.25, 0.82), 0.22, 7)
    for x in (-0.12, 0.10, 0.32):
        pipe([(x, -0.25, 1.10 + 0.04 * (x == 0.10)), (x, -0.25, 1.30 + 0.05 * (x == 0.10))], 0.022, matte('A9B4CA'), n=10)


# ---- Aliments ----

def straw(c, r, n=110, seed=1, low=0.0):
    """Une litière de paille."""
    rng = np.random.default_rng(seed)
    m = [matte('EBC05A'), matte('D9A73F'), matte('F5D684')]
    for i in range(n):
        t, k, z = rng.uniform(0, 6.28), r * (0.55 + 0.45 * rng.uniform()), low + rng.uniform(0, 0.22)
        a = t + math.pi / 2 + rng.normal(0, 0.35)
        x, y, h = c[0] + k * math.cos(t), c[1] + 0.8 * k * math.sin(t), rng.uniform(0.25, 0.48)
        pipe([(x - h * math.cos(a), y - h * math.sin(a), c[2] + z + rng.normal(0, 0.05)), (x, y, c[2] + z + 0.04), (x + h * math.cos(a), y + h * math.sin(a), c[2] + z + rng.normal(0, 0.05))], 0.026, m[i % 3], n=10, caps=False)


@drawing(tilt=16)
def egg():
    """Un œuf de poule, sur sa paille."""
    lathe([tuple(p) for p in smooth_line([(0, -0.80), (0.48, -0.68), (0.76, -0.14), (0.71, 0.40), (0.41, 0.90), (0, 1.10)], 60)], paint_mat('F3C79C', rough=0.45, coat=0.15, sss=0.1), (0, 0, 0.1), r=0)
    straw((0, 0, -0.72), 0.92, 150)


@drawing(tilt=14, fine=True)
def milk():
    """Une bouteille et un verre de lait, avec la vache sur l'étiquette."""
    white = paint_mat('FFFFFF', rough=0.25, coat=0.5)
    with placed((-0.32, 0.1, 0)):
        lathe([(0, -1.2), (0.50, -1.2), (0.56, -1.10), (0.56, 0.10), (0.44, 0.45), (0.26, 0.72), (0.24, 1.02), (0.30, 1.04), (0.30, 1.14)], glass('E3F1FD', 0.10, 0.85), r=0.05)
        lathe([(0, -1.14), (0.46, -1.13), (0.505, -1.06), (0.505, 0.08), (0.39, 0.42), (0.21, 0.70), (0.20, 0.86), (0, 0.86)], white, r=0.05)
        lathe([(0, 1.08), (0.33, 1.08), (0.33, 1.24), (0.27, 1.28), (0, 1.28)], RED, r=0.04)
        # La vache de l'étiquette.
        lathe([(0.572, -0.82), (0.572, -0.10)], paint_mat('6FB1F5', rough=0.5), r=0)
        with placed((0, -0.585, -0.46), scale=0.30):
            orb((0, 0, 0.18), (0.62, 0.20, 0.72), white)
            orb((0.32, -0.10, 0.42), (0.26, 0.14, 0.34), paint_mat('4A3A3A'))
            orb((0, -0.12, -0.42), (0.55, 0.20, 0.34), paint_mat('FFA9BF'))
            for s in (-1, 1):
                orb((0.80 * s, 0.05, 0.42), (0.30, 0.10, 0.17), white, rot=(0, 20 * s, 0))
                orb((0.24 * s, -0.24, 0.30), 0.09, paint_mat(BLACK))
                orb((0.20 * s, -0.32, -0.42), 0.08, paint_mat('B9566F'))
    with placed((0.80, -0.45, -0.52), scale=0.68):
        lathe([(0, -1.0), (0.46, -1.0), (0.62, 0.62), (0.58, 0.62), (0.43, -0.92), (0, -0.92)], glass('E3F1FD', 0.10, 0.9), r=0.03)
        lathe([(0, -0.90), (0.42, -0.90), (0.545, 0.36), (0, 0.36)], white, r=0.02)


@drawing(tilt=34)
def meat():
    """Un gros steak cru, son os et son gras, sur une planche."""
    box((0, 0, -0.30), (2.7, 1.9, 0.16), wood('E9B87C', 'CF9050', along='X'), 0.07)
    pts = smooth_line([(-1.02, 0.10), (-0.80, 0.62), (-0.10, 0.66), (0.62, 0.62), (1.05, 0.25), (0.92, -0.32), (0.40, -0.52), (-0.10, -0.60), (-0.72, -0.52)], 60, closed=True)
    pts = [tuple(p) for p in pts]
    def field(p):
        d = poly_distance(p[..., 0], p[..., 1], pts) + 0.10
        q = np.stack([d, np.abs(p[..., 2] + 0.05) - 0.10], -1)
        return np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - 0.10
    def tint(v):
        x, y = v[:, 0], v[:, 1]
        d = poly_distance(x, y, pts)
        c = blend(srgb('D8443E'), srgb('FFE3D2'), step(-0.19, -0.14, d + 0.02 * np.sin(x * 9) * np.sin(y * 7)))
        for a, b, r in ((( -0.05, 0.35), (0.55, 0.15), 0.028), ((0.15, -0.30), (0.70, -0.10), 0.024), ((0.10, 0.10), (0.35, -0.12), 0.02)):
            a, b = np.array(a), np.array(b)
            t = np.clip(((v[:, :2] - a) @ (b - a)) / ((b - a) @ (b - a)), 0, 1)
            k = np.linalg.norm(v[:, :2] - a - t[:, None] * (b - a), axis=1) + 0.012 * np.sin(x * 22)
            m = step(r + 0.02, r, k)[:, None]
            c = c * (1 - m) + np.array(srgb('FFD9C8')[:3]) * m
        return c
    clay(field, (-1.3, -0.9, -0.35), (1.3, 0.95, 0.25), step=0.018, tint=tint, rough=0.3, coat=0.4)
    cyl((-0.52, 0.10, -0.1), (-0.52, 0.10, 0.185), 0.22, paint_mat('FFF6E6', rough=0.4))
    cyl((-0.52, 0.10, 0.1), (-0.52, 0.10, 0.195), 0.10, paint_mat('E7B79A', rough=0.6))
    for x, y, t in ((1.05, -0.70, 20), (0.86, -0.78, 60), (1.12, -0.62, -20)):
        with placed((x, y, -0.20), rot=(-90, 0, t)):
            flat([(0, 0), (0.09, 0.14), (0, 0.32), (-0.09, 0.14)], 0.02, paint_mat(GREEN), r=0.005, corner=0.03)


@drawing(tilt=10, floor=False)
def carrot():
    with placed(rot=(0, 38, 0)):
        def field(p):
            z = p[..., 2]
            k = np.clip((z + 1.35) / 1.75, 0, 1)
            R = 0.42 * k ** 0.62
            top = np.linalg.norm(np.stack([np.hypot(p[..., 0], p[..., 1]) / 1.0, (z - 0.36) * 1.6], -1), axis=-1) - 0.42
            d = np.where(z > 0.36, top, np.hypot(p[..., 0], p[..., 1]) - R)
            a = np.arctan2(p[..., 1], p[..., 0])
            groove = 0
            for i, (h, t) in enumerate(((0.18, -1.6), (-0.10, -1.0), (-0.12, -2.3), (-0.42, -1.7), (-0.70, -1.2), (0.05, 0.3), (-0.3, 2.6), (0.30, -0.6), (0.24, -2.6))):
                da = np.abs((a - t + math.pi) % (2 * math.pi) - math.pi)
                groove = groove + 0.035 * np.exp(-((z - h) / 0.026) ** 2) * np.clip(1 - da / 0.55, 0, 1)
            return (d + groove) * 0.7
        clay(field, (-0.55, -0.55, -1.42), (0.55, 0.55, 0.75), paint_mat('FB8523', rough=0.35), step=0.018)
        rng = np.random.default_rng(3)
        for i in range(15):
            t, o = rng.uniform(0, 6.28), rng.uniform(0.12, 0.55)
            h = rng.uniform(0.75, 1.15)
            line = [(0, 0, 0.55), (0.35 * o * math.cos(t), 0.35 * o * math.sin(t), 0.55 + h * 0.5), (o * math.cos(t), o * math.sin(t), 0.55 + h)]
            g = paint_mat(['34AE5E', '27954C', '4CC073'][i % 3])
            pipe(line, [0.045, 0.035, 0.02], g, n=20)
            for q in smooth_line(line, 20)[8::2]:
                for s in (-1, 1):
                    orb(tuple(q + [0.055 * s, rng.normal(0, 0.03), 0.03]), (0.06, 0.03, 0.045), g, n=10)


@drawing(tilt=12, fine=True)
def honey():
    """Un pot de miel, sa cuillère qui coule et une abeille sur l'étiquette."""
    h = paint_mat('F7A51E', rough=0.06, coat=1.0, sss=0.15)
    lathe([(0, -1.0), (0.66, -1.0), (0.78, -0.86), (0.78, 0.38), (0.64, 0.56), (0.62, 0.72), (0.66, 0.74), (0.66, 0.80)], glass('FFD98A', 0.25, 0.9), r=0.06)
    lathe([(0, -0.94), (0.62, -0.94), (0.72, -0.82), (0.72, 0.34), (0.58, 0.54), (0.56, 0.64), (0, 0.64)], h, r=0.06)
    flat([(-0.46, -0.44), (0.46, -0.44), (0.46, 0.26), (-0.46, 0.26)], 0.05, paint_mat(CREAM, rough=0.6), (0, -0.78, -0.10), r=0.015, corner=0.08)
    with placed((0, -0.84, -0.18), scale=0.30):
        bee_body()
    # La cuillère à miel.
    with placed((0.12, 0, 0.95), rot=(0, 28, 0)):
        pipe([(0, 0, 0.10), (0, 0, 1.15)], 0.055, wood())
        for z, r in ((-0.30, 0.16), (-0.19, 0.22), (-0.08, 0.24), (0.03, 0.21), (0.13, 0.14)):
            lathe([(0, -0.035), (r, -0.035), (r, 0.035), (0, 0.035)], wood(), (0, 0, z), r=0.02)
        orb((0, 0, -0.12), (0.19, 0.19, 0.26), h)


def bee_body():
    """L'abeille, de profil, tournée vers la droite."""
    clay(lambda p: ellipsoid(p, (0, 0, 0), (0.80, 0.52, 0.55)), (-0.95, -0.65, -0.7), (0.95, 0.65, 0.7), step=0.03, rough=0.5,
         tint=lambda v: blend(srgb('FFC62E'), srgb('33272B'), ((np.abs(((v[:, 0] + 0.79) % 0.42) - 0.21) < 0.095) & (v[:, 0] < 0.42)).astype(float)))
    orb((0.80, 0, 0.12), 0.40, paint_mat('FFC62E', rough=0.5))
    for s in (-1, 1):
        orb((0.96, -0.24 - 0.10 * (s < 0), 0.18 - 0.02 * s) if s < 0 else (1.12, -0.18, 0.18), (0.075, 0.06, 0.10), paint_mat('2B2430', rough=0.1, coat=1.0))
        pipe([(0.88 + 0.12 * s, -0.10, 0.48), (0.95 + 0.20 * s, -0.12, 0.74), (1.10 + 0.22 * s, -0.12, 0.84)], [0.03, 0.03, 0.03], matte('33272B'))
        orb((1.10 + 0.22 * s, -0.12, 0.85), 0.065, matte('33272B'))
        with placed((-0.12 + 0.26 * s, -0.05 + 0.08 * s, 0.48), rot=(0, -26 + 34 * s, 0)):
            orb((0, 0, 0.44), (0.27, 0.05, 0.48), paint_mat('D5EDFD', rough=0.1, coat=0.8))
    lathe([(0.10, 0), (0, 0.24)], matte('33272B'), (-0.76, 0, 0), (-1.0, 0, -0.02), r=0)
    pipe([(0.98, -0.36, -0.06), (1.05, -0.36, -0.12), (1.13, -0.30, -0.06)], 0.022, matte('33272B'), n=14)


@drawing(tilt=8)
def wheat():
    """Une gerbe de blé mûr, nouée d'un ruban."""
    g = [matte('EDB744'), matte('E0A332'), matte('F6CB63')]
    rng = np.random.default_rng(2)
    for i, (x, y, lean, h) in enumerate(((-0.62, 0.1, -20, 0.95), (0.62, 0.1, 20, 0.95), (-0.36, -0.1, -11, 1.12), (0.36, -0.1, 11, 1.12), (0, -0.2, 0, 1.28), (-0.2, 0.2, -5, 1.05), (0.2, 0.2, 5, 1.05))):
        base, knot, top = (-0.45 * x, 0.6 * y, -1.35), (0.10 * x, 0.2 * y, -0.55), (x, y, h - 0.62)
        pipe([base, knot, top], 0.032, g[1], n=20)
        with placed(top, rot=(0, lean, 0)):
            for k in range(8):
                z = 0.10 * k
                for a in (0, 90, 180, 270):
                    t = math.radians(a + 45 * (k % 2))
                    with placed((0.075 * math.cos(t), 0.075 * math.sin(t), z), rot=(-28 * math.sin(t), 28 * math.cos(t), 0)):
                        orb((0, 0, 0.07), (0.055, 0.045, 0.105), g[k % 3], n=14)
                        pipe([(0, 0, 0.14), (0.02 * math.cos(t), 0.02 * math.sin(t), 0.40)], [0.010, 0.003], g[2], n=10, caps=False)
            orb((0, 0, 0.86), (0.06, 0.05, 0.12), g[2], n=14)
    lathe([(0.0, -0.09), (0.15, -0.09), (0.15, 0.09), (0.0, 0.09)], RED, (0, 0, -0.55), r=0.03)
    for s in (-1, 1):
        orb((0.17 * s, -0.16, -0.52), (0.15, 0.05, 0.10), RED, rot=(0, -18 * s, 0))
        flat([(0, 0), (0.11 * s, -0.36), (0.22 * s, -0.31)], 0.03, RED, (0.01, -0.17, -0.55), r=0.01)


def trunk(a, b, r):
    """Une bûche : écorce autour, cernes au bout."""
    bark = matte('7D5331')
    cyl(a, b, r, bark, bevel=0.02, n=40)
    d = (Vector(b) - Vector(a)).normalized()
    for i in range(16):
        t = 2 * math.pi * i / 16
        q = d.to_track_quat('Z', 'Y') @ Vector((r * math.cos(t), r * math.sin(t), 0))
        pipe([tuple(Vector(a) + q), tuple(Vector(b) + q)], 0.03, matte('6B4527' if i % 2 else '8C5F3A'), n=10, caps=False)
    end = Vector(a)
    cyl(tuple(end - d * 0.012), tuple(end), r * 0.90, matte('F0C98E'), bevel=0)
    for k in (0.68, 0.46, 0.25):
        ring(tuple(end - d * 0.014), r * k, 0.014, matte('C98F4F'), axis=tuple(d))
    orb(tuple(end - d * 0.012), r * 0.06, matte('C98F4F'), n=12)


@drawing(tilt=16)
def log():
    """Trois bûches empilées."""
    with placed(rot=(0, 0, -62)):
        for x, z in ((-0.42, -0.42), (0.42, -0.42), (0, 0.30)):
            trunk((x, -0.95, z), (x, 0.95, z), 0.41)


@drawing(tilt=16)
def wool():
    """Une pelote de laine rouge et ses deux aiguilles."""
    rng = np.random.default_rng(12)
    orb((0, 0, 0), 0.86, matte('C73A33'))
    for i in range(46):
        n = rng.normal(0, 1, 3)
        n /= np.linalg.norm(n)
        u = np.cross(n, [0.3, 0.5, 0.8]); u /= np.linalg.norm(u)
        w = np.cross(n, u)
        off = rng.uniform(-0.55, 0.55)
        R = math.sqrt(0.90 ** 2 - off ** 2)
        pipe([tuple(n * off + R * (math.cos(t) * u + math.sin(t) * w)) for t in np.linspace(0, 2 * math.pi, 26, endpoint=False)], 0.055, matte(['F0483E', 'E23E35', 'F6655B'][i % 3]), closed=True, n=70)
    pipe([(0.55, -0.55, -0.62), (0.95, -0.62, -0.85), (1.35, -0.45, -0.86), (1.55, -0.1, -0.86), (1.30, 0.10, -0.86)], 0.05, matte('F0483E'))
    for s in (-1, 1):
        with placed((0.10 * s, 0.10, 0.2), rot=(0, 34 * s, 0)):
            pipe([(0, 0, 0.3), (0, 0, 1.45)], 0.05, metal('97A4BC'), n=10)
            orb((0, 0, 1.50), 0.13, paint_mat(YELLOW))


@drawing(tilt=26)
def dough():
    """Un saladier de pâte, et la cuillère en bois qui mélange."""
    lathe([(0, -0.85), (0.42, -0.85), (0.44, -0.78), (0.80, -0.55), (1.12, 0.05), (1.18, 0.06), (1.18, 0.13), (1.06, 0.12), (0.72, -0.45), (0, -0.66)], paint_mat('4C86EE'), r=0.04)
    for z, r in ((-0.30, 0.955), (-0.18, 1.02)):
        ring((0, 0, z), r, 0.028, paint_mat(WHITE))
    def field(p):
        x, y, z = p[..., 0], p[..., 1], p[..., 2]
        r, a = np.hypot(x, y), np.arctan2(y, x)
        swirl = 0.055 * np.sin(a * 2 + r * 9) * np.clip(r / 0.3, 0, 1)
        return np.maximum((z - 0.02 - swirl * np.clip((1.0 - r) / 0.3, 0, 1) - 0.12 * np.exp(-(r / 0.5) ** 2)) * 0.8, r - 1.0 - 0.45 * np.minimum(z, 0))
    clay(field, (-1.15, -1.15, -0.35), (1.15, 1.15, 0.35), paint_mat('F8DD9A', rough=0.35, coat=0.3, sss=0.1), step=0.022)
    with placed((0.20, 0.05, 0.10), rot=(10, 36, 0)):
        orb((0, 0, 0.02), (0.24, 0.10, 0.32), wood('E2A867', 'C07E45'))
        pipe([(0, 0, 0.2), (0, 0, 1.75)], [0.065, 0.075], wood('E2A867', 'C07E45'))


@drawing(tilt=18)
def ingredients():
    """La farine, le beurre et les œufs."""
    flour = matte('F2E3C6')
    with placed((-0.52, 0.30, 0.05), rot=(0, 0, 8)):
        box((0, 0, 0), (1.05, 0.62, 1.75), flour, 0.06)
        box((0, 0, 0.93), (1.0, 0.34, 0.26), flour, 0.05, taper=(1, 0.3))
        box((0, -0.315, -0.12), (0.92, 0.02, 1.05), matte(BLUE), 0.008)
        with placed((0, -0.34, -0.50), scale=0.52):
            pipe([(0, 0, -0.15), (0, 0, 0.45)], 0.03, matte('FFDB73'), n=10)
            for k in range(6):
                for s in (-1, 1):
                    orb((0.13 * s, 0, 0.42 + 0.17 * k), (0.085, 0.05, 0.15), matte('FFDB73'), rot=(0, 28 * s, 0), n=16)
            orb((0, 0, 1.50), (0.08, 0.05, 0.16), matte('FFDB73'), n=16)
    with placed((0.78, 0.02, -0.66), rot=(0, 0, -16)):
        box((0, 0, -0.14), (1.25, 0.72, 0.05), paint_mat('DDE8F8'), 0.02)
        box((-0.02, 0, 0.06), (0.98, 0.46, 0.36), paint_mat('FFDC62', rough=0.35), 0.04)
        box((-0.60, 0, 0.04), (0.10, 0.45, 0.35), paint_mat('FFDC62', rough=0.35), 0.03, rot=(0, -24, 0))
    for x, y, t in ((-0.35, -0.62, -20), (0.12, -0.80, 30), (0.52, -0.62, 80)):
        with placed((x, y, -0.60), rot=(0, 68, t)):
            lathe([tuple(p) for p in smooth_line([(0, -0.24), (0.16, -0.19), (0.225, -0.03), (0.20, 0.13), (0.11, 0.27), (0, 0.33)], 40)], paint_mat('F3C79C', rough=0.45, coat=0.15), r=0)


def sugar_lump(c, turn, lean=0.0, k=1.0):
    """Un morceau de sucre : blanc, les bords doux, tout en petits grains."""
    with placed(c, rot=(lean, 0, turn), scale=k):
        def field(p):
            q = np.abs(p) - np.array([0.30, 0.215, 0.20]) + 0.045
            d = np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - 0.045
            cell = np.floor(p / 0.026).astype(int)
            g = ((cell[..., 0] * 73856093 ^ cell[..., 1] * 19349663 ^ cell[..., 2] * 83492791) & 1023) / 1023
            return d + 0.009 * g
        clay(field, (-0.36, -0.28, -0.26), (0.36, 0.28, 0.26), paint_mat('FFFFFF', rough=0.45, coat=0.2, sss=0.25), step=0.0085)


def creased(w, h, at, turn, seed, ink=None, rough=0.10, curl=0.22):
    """Une feuille froissée puis à moitié rouverte, posée au sol : des plis francs, les coins qui se relèvent. `ink(u, v)` : ce qui y est écrit."""
    rng = np.random.default_rng(seed)
    n = 110
    u, k = (g.reshape(-1) for g in np.meshgrid(np.linspace(-1, 1, n), np.linspace(-1, 1, n)))
    x, y = u * w / 2, k * h / 2
    z = np.zeros(len(x))
    for i in range(11):
        a, off = rng.uniform(0, math.pi), rng.uniform(-0.45, 0.45)
        z += rough * rng.choice((-1, 1)) * np.abs(x * math.cos(a) + y * math.sin(a) - off)
    z = z - z.min() * 0.6 + curl * (np.maximum(np.abs(u) - 0.35, 0) ** 2 + np.maximum(np.abs(k) - 0.35, 0) ** 2)
    v = np.column_stack([x * 0.94, y * 0.94, z])
    f = [(j * n + i, j * n + i + 1, (j + 1) * n + i + 1, (j + 1) * n + i) for j in range(n - 1) for i in range(n - 1)]
    m = material('feuille', rough=0.8, attribute='teinte')
    m.use_backface_culling = False
    with placed(at, rot=(0, 0, turn)):
        ob = mesh(v.tolist(), f, m, angle=12)
    paint(ob, lambda _: flatly('FFFFFF', len(v)) if ink is None else mix(flatly('FFFFFF', len(v)), ink[0], ink[1](u, k)))
    e = ob.modifiers.new('epaisseur', 'SOLIDIFY')
    e.thickness = 0.012
    return ob

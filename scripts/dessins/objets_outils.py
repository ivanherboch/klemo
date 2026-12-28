"""Les outils, ce qui sert aux expériences, et les dangers."""
from objets import *
from scipy.spatial import cKDTree

WATER = lambda: paint_mat('58AFF6', rough=0.08, coat=1.0)


def drop(c, r, m=None, tip=2.1):
    """Une goutte, pointe en haut."""
    lathe([(0, -r), (r * 0.62, -r * 0.8), (r, 0), (r * 0.72, r * 0.72), (r * 0.25, r * 1.5), (0, r * tip)], m or WATER(), c, r=r * 0.5, n=32)


def flame(c, h, turn=0):
    """Une flamme : l'orange dehors, le jaune au cœur."""
    with placed(c, rot=(0, turn, 0)):
        lathe([(0, 0), (0.24, 0.08), (0.30, 0.30), (0.20, 0.60), (0.08, 0.86), (0, 1.0)], light('FF7A12'), local=Matrix.Diagonal((h, h * 0.8, h, 1)), r=0.2)
        lathe([(0, 0), (0.15, 0.06), (0.19, 0.22), (0.12, 0.42), (0, 0.62)], light('FFD23A', 1.0), local=Matrix.Translation((0, -0.16 * h, 0.03 * h)) @ Matrix.Diagonal((h, h * 0.7, h, 1)), r=0.12)


@drawing(tilt=8, floor=False)
def paintbrush():
    """Un gros pinceau de maternelle, et le trait de peinture bleue qu'il vient de tracer."""
    wet = paint_mat(BLUE, rough=0.12, coat=1.0)
    # Le trait est à plat sur la feuille : large, un peu irrégulier, il finit sous les poils.
    line = [(-0.80 + 0.085 * i, -1.16 + 0.11 * math.sin(i * 0.62)) for i in range(24)]
    clay(lambda p: np.min([ellipsoid(p, (x, 0.22, z), (0.15, 0.05, 0.155 - 0.0035 * i + 0.012 * math.sin(i * 2.3))) for i, (x, z) in enumerate(line)], axis=0), (-1.1, 0.0, -1.5), (1.5, 0.4, -0.8), wet, step=0.02)
    with placed(rot=(0, 40, 0)):
        lathe([(0, 1.42), (0.07, 1.4), (0.105, 1.25), (0.09, 0.95), (0.165, 0.45), (0.15, 0.1), (0.13, 0.0), (0, 0)], RED, r=0.08)
        lathe([(0.0, 0.04), (0.155, 0.04), (0.18, -0.30), (0, -0.30)], metal(), r=0.01)
        for z in (-0.03, -0.09, -0.24):
            ring((0, 0, z), 0.158 - z * 0.075, 0.014, metal(STEEL_DARK))
        lathe([(0.165, -0.28), (0.21, -0.42), (0.235, -0.56), (0.22, -0.66)], matte('E9C08A'), r=0.05)
        for i in range(26):
            c, s = math.cos(2 * math.pi * i / 26), math.sin(2 * math.pi * i / 26)
            pipe([(0.163 * c, 0.163 * s, -0.3), (0.218 * c, 0.218 * s, -0.46), (0.236 * c, 0.236 * s, -0.62)], 0.017, matte('D9A565'), n=12, caps=False)
        lathe([(0, -0.52), (0.245, -0.55), (0.252, -0.68), (0.205, -0.88), (0.11, -1.06), (0.0, -1.18)], paint_mat(BLUE, rough=0.15, coat=1.0), r=0.12)


@drawing(tilt=8, floor=False)
def scissors():
    for s in (-1, 1):
        with placed((0, 0.05 * s, 0.1), rot=(0, 15 * s, 0)):
            flat([(-0.11, -0.22), (0.11, -0.22), (0.13, 0.15), (0.02 * s + 0.02, 1.32), (0.02 * s - 0.02, 1.32), (-0.13, 0.15)], 0.07, metal('B4BFD3', 0.2), r=0.02, corner=0.05)
            pipe([(0, 0, -0.12), (-0.05 * s, 0, -0.42), (-0.12 * s, 0, -0.62)], [0.1, 0.1, 0.09], RED)
            with placed((-0.16 * s, 0, -0.98), rot=(0, 8 * s, 0)):
                pipe([(0.27 * math.cos(t), 0, 0.38 * math.sin(t)) for t in np.linspace(0, 2 * math.pi, 16, endpoint=False)], 0.092, RED, closed=True, n=96)
    cyl((0, -0.16, 0.1), (0, 0.16, 0.1), 0.085, gold())


@drawing(tilt=10, floor=False)
def hammer():
    """Un marteau à clous : la tête ronde d'un côté, l'arrache-clou de l'autre."""
    with placed(rot=(0, 33, 0)):
        lathe([(0, -1.25), (0.13, -1.24), (0.15, -1.1), (0.125, -0.6), (0.10, 0.2), (0.085, 0.85), (0, 0.85)], wood(), r=0.06)
        lathe([(0, -1.27), (0.142, -1.26), (0.163, -1.1), (0.142, -0.62), (0, -0.62)], RED, r=0.05)
        box((0, 0, 0.78), (0.34, 0.30, 0.30), metal('8F9BB3', 0.3), 0.06)
        cyl((-0.12, 0, 0.78), (-0.44, 0, 0.78), 0.105, metal('8F9BB3', 0.3))
        cyl((-0.40, 0, 0.78), (-0.66, 0, 0.78), 0.19, metal('AEB9CC', 0.2), bevel=0.04)
        for s in (-1, 1):
            pipe([(0.12, 0.07 * s, 0.80), (0.42, 0.08 * s, 0.80), (0.66, 0.10 * s, 0.68), (0.80, 0.12 * s, 0.46)], [0.125, 0.105, 0.07, 0.025], metal('8F9BB3', 0.3))


@drawing(tilt=8)
def broom():
    with placed(rot=(0, 16, 0)):
        lathe([(0, 0.1), (0.055, 0.1), (0.055, 1.95), (0, 2.0)], wood('E2A867', 'C07E45'), r=0.04)
        flat([(-0.17, 0.42), (0.17, 0.42), (0.36, 0.0), (-0.36, 0.0)], 0.34, RED, r=0.08, corner=0.06)
        rng = np.random.default_rng(3)
        for i in range(150):
            u, v = rng.uniform(-1, 1), rng.uniform(-1, 1)
            top, low = (0.30 * u, 0.10 * v, 0.06), (0.60 * u + rng.normal(0, 0.02), 0.20 * v, -0.80 + rng.uniform(-0.05, 0.05) + 0.17 * u)
            mid = (0.40 * u, 0.15 * v, -0.25)
            pipe([top, mid, low], [0.028, 0.026, 0.014], matte(['EDBB4E', 'E0A63A', 'F4CB69'][i % 3]), n=10, caps=False)
        box((0, 0, -0.16), (0.80, 0.33, 0.05), RED, 0.02)


@drawing(tilt=30, fine=True)
def sponge():
    """L'éponge de la cuisine : jaune et pleine de petits trous, le côté vert qui gratte, un peu de mousse. Sans le vert, on la prenait pour du fromage."""
    rng = np.random.default_rng(5)
    holes = []
    for _ in range(80):
        holes.append((np.array([rng.uniform(-1.05, 1.05), -0.70, rng.uniform(-0.36, 0.20)]), rng.uniform(0.018, 0.052)))
    for _ in range(34):
        holes.append((np.array([1.16, rng.uniform(-0.6, 0.6), rng.uniform(-0.36, 0.20)]), rng.uniform(0.018, 0.052)))
    spots, radii = np.array([c for c, _ in holes]), np.array([r for _, r in holes])

    def slab(p, z, h, grow=0.0, r=0.10):
        # Un pavé aux coins ronds, un peu creusé là où la main le tient.
        side = 0.70 - 0.085 * np.exp(-(p[..., 0] / 0.42) ** 2) + grow
        q = np.abs(p - np.array([0, 0, z])) - np.stack([np.full(p.shape[:-1], 1.16 + grow), side, np.full(p.shape[:-1], h)], -1) + r
        return np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - r

    def soft(p):
        d = slab(p, -0.08, 0.36)
        near = np.abs(d) < 0.12
        k = np.zeros(d.shape)
        if near.any():
            gap, who = cKDTree(spots).query(p[near], k=4)
            k[near] = np.max(radii[who] - gap, axis=-1)
        return np.maximum(d, np.where(near, k, -1))

    def tint(v):
        gap, who = cKDTree(spots).query(v, k=4)
        k = np.max(radii[who] - gap, axis=-1)
        return mix(flatly('FFD23A', len(v)), 'D99A12', step(-0.012, 0.004, k) * 0.85)
    with placed(rot=(0, 0, -24)):
        clay(soft, (-1.3, -0.85, -0.55), (1.3, 0.85, 0.35), step=0.016, tint=tint, rough=0.7, coat=0)

        def scour(p):
            g = np.sin(p[..., 0] * 61 + 3 * np.sin(p[..., 1] * 37)) * np.sin(p[..., 1] * 67 + 3 * np.sin(p[..., 0] * 41))
            return slab(p, 0.375, 0.115, 0.012, 0.05) - 0.010 * g

        def fibres(v):
            g = np.sin(v[:, 0] * 61 + 3 * np.sin(v[:, 1] * 37)) * np.sin(v[:, 1] * 67 + 3 * np.sin(v[:, 0] * 41))
            return mix(flatly('1F8A4C', len(v)), '35B56B', step(-0.5, 0.8, g))
        clay(scour, (-1.3, -0.85, 0.2), (1.3, 0.85, 0.55), step=0.014, tint=fibres, rough=0.9, coat=0)
        # La mousse, sur un coin et à ses pieds.
        foam = paint_mat('FFFFFF', rough=0.12, coat=1.0, sss=0.2)
        for x, y, z, r in ((-0.98, -0.52, 0.52, 0.19), (-0.72, -0.62, 0.50, 0.14), (-1.14, -0.30, 0.48, 0.15), (-0.80, -0.38, 0.60, 0.15), (-1.16, -0.62, 0.36, 0.14), (-0.55, -0.56, 0.52, 0.085), (-0.96, -0.74, 0.34, 0.10), (-1.20, -0.76, -0.30, 0.15), (-0.98, -0.88, -0.34, 0.11), (-1.36, -0.62, -0.36, 0.10), (-0.80, -0.90, -0.38, 0.07)):
            orb((x, y, z), r, foam)
        for x, y, z, r in ((-0.60, -0.80, 0.86, 0.11), (-1.30, -0.50, 0.92, 0.075)):
            orb((x, y, z), r, glass('9AD8FF', 0.30, 0.95))


@drawing(tilt=16)
def watering_can():
    g = paint_mat('27A862')
    lathe([(0, -0.7), (0.62, -0.7), (0.56, 0.42), (0, 0.42)], g, r=0.07)
    ring((0, 0, 0.42), 0.555, 0.045, paint_mat('1F8D50'))
    lathe([(0, 0.40), (0.50, 0.40), (0.50, 0.43), (0, 0.43)], WATER(), r=0.0)
    for z in (-0.52, 0.12):
        ring((0, 0, z), 0.60 - (z + 0.7) * 0.054, 0.028, paint_mat(YELLOW))
    pipe([(-0.45, 0, 0.42), (-0.42, 0, 0.92), (0.02, 0, 1.10), (0.44, 0, 0.86), (0.46, 0, 0.42)], 0.062, paint_mat('1F8D50'))
    pipe([(-0.54, 0, 0.30), (-0.98, 0, 0.22), (-1.02, 0, -0.26), (-0.60, 0, -0.42)], 0.062, paint_mat('1F8D50'))
    pipe([(0.50, 0, -0.45), (0.85, 0, -0.12), (1.12, 0, 0.42)], [0.15, 0.11, 0.075], g)
    lathe([(0, 0), (0.07, 0), (0.24, 0.20), (0.24, 0.25), (0, 0.25)], paint_mat(YELLOW), (1.10, 0, 0.38), (1.42, 0, 0.62), r=0.02)
    for x, z, r in ((1.42, 0.18, 0.062), (1.60, 0.30, 0.058), (1.46, -0.12, 0.058), (1.66, 0.0, 0.066), (1.52, -0.42, 0.06), (1.72, -0.30, 0.055)):
        drop((x, 0, z), r)


@drawing(tilt=16)
def shovel():
    """La pelle de la plage, debout devant son petit tas de sable : on voit toute la partie qui creuse."""
    with placed((-0.12, -0.35, 0.18), rot=(-8, 24, 0)):
        def field(p):
            x, y, z = p[..., 0], p[..., 1], p[..., 2]
            w = 0.46 - 0.10 * np.clip(-z / 0.9, 0, 1) ** 3
            q = np.stack([np.abs(x) - w + 0.12, np.abs(z + 0.48) - 0.52 + 0.12], -1)
            d2 = np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - 0.12
            bowl = np.abs(y + 0.62 * x * x + 0.10 * (z + 0.48) ** 2 - 0.02) - 0.045
            return np.maximum(d2, bowl) - 0.02
        clay(field, (-0.7, -0.5, -1.15), (0.7, 0.3, 0.2), paint_mat(RED), step=0.02)
        pipe([(0, 0.02, -0.25), (0, 0.03, 0.1), (0, 0.03, 1.0)], [0.075, 0.085, 0.075], RED)
        pipe([(0, 0.03, 0.98), (-0.24, 0.03, 1.16), (-0.24, 0.03, 1.42), (0, 0.03, 1.50), (0.24, 0.03, 1.42), (0.24, 0.03, 1.16)], 0.07, paint_mat(YELLOW), closed=True)
    sand = lambda p: ellipsoid(p, (0.42, 0.45, -1.0), (0.82, 0.55, 0.62)) + 0.018 * np.sin(p[..., 0] * 13) * np.sin(p[..., 1] * 15 + p[..., 2] * 11)
    clay(lambda p: np.maximum(sand(p), -1.0 - p[..., 2]), (-1.3, -0.9, -1.1), (1.3, 0.9, -0.3), matte('F0CB85'), step=0.03)


@drawing(tilt=10, floor=False)
def nail():
    with placed(rot=(0, 34, 0)):
        m = paint_mat('8C99B3', rough=0.36, coat=0.15, metal=0.35)
        lathe([(0, 1.32), (0.36, 1.32), (0.36, 1.21), (0.125, 1.15), (0.12, -0.75), (0, -1.15)], m, r=0.03)
        for z in (1.0, 0.92, 0.84):
            ring((0, 0, z), 0.122, 0.014, metal(STEEL_DARK))


@drawing(tilt=8, floor=False)
def magnet():
    """Un aimant en fer à cheval ; deux trombones y sont collés."""
    out = [(0.88 * math.cos(t), 0.30 + 0.88 * math.sin(t)) for t in np.linspace(0, math.pi, 30)]
    inn = [(0.42 * math.cos(t), 0.30 + 0.42 * math.sin(t)) for t in np.linspace(math.pi, 0, 24)]
    flat(out + [(-0.88, -0.45), (-0.42, -0.45)] + inn + [(0.42, -0.45), (0.88, -0.45)], 0.42, RED, r=0.06)
    for s in (-1, 1):
        box((0.65 * s, 0, -0.62), (0.46, 0.42, 0.36), metal('B4BED1', 0.2), 0.05)
    for x, turn, c in ((-0.66, 8, BLUE), (0.60, -12, YELLOW)):
        with placed((x, -0.05, -1.10), rot=(0, turn, 0), scale=1.05):
            pipe([(0.09, 0, -0.14), (0.09, 0, 0.18), (0, 0, 0.28), (-0.09, 0, 0.18), (-0.09, 0, -0.22), (0.0, 0, -0.31), (0.14, 0, -0.22), (0.14, 0, 0.12)], 0.026, paint_mat(c), n=50)


@drawing(tilt=10, floor=False)
def spoon():
    m = metal('AEB9CE', 0.16)
    with placed(rot=(0, 36, 0)):
        def field(p):
            q = p - np.array([0, 0, 0.75])
            # L'ovale du cuilleron, creusé vers nous.
            r = np.sqrt((q[..., 0] / 0.40) ** 2 + (q[..., 2] / 0.56) ** 2)
            d = (r - 1) * 0.40
            dish = np.abs(q[..., 1] - 0.20 * (1 - r * r)) - 0.028
            return np.maximum(d, dish) - 0.018
        clay(field, (-0.55, -0.25, 0.05), (0.55, 0.4, 1.45), m, step=0.016)
        with placed(scale=(1, 0.5, 1)):
            pipe([(0, 0.02, 0.26), (0, 0.10, 0.0), (0, 0.06, -0.6), (0, -0.02, -1.25)], [0.10, 0.072, 0.09, 0.15], m)


@drawing(tilt=8, floor=False)
def key():
    g = gold()
    with placed(rot=(0, 52, 0)):
        for a in (90, 210, 330):
            c = (0.30 * math.cos(math.radians(a)), 0.86 + 0.30 * math.sin(math.radians(a)))
            pipe([(c[0] + 0.25 * math.cos(t), 0, c[1] + 0.25 * math.sin(t)) for t in np.linspace(0, 2 * math.pi, 14, endpoint=False)], 0.092, g, closed=True, n=70)
        lathe([(0, 0.50), (0.17, 0.48), (0.17, 0.36), (0.10, 0.32), (0.10, -1.25), (0, -1.28)], g, r=0.04)
        ring((0, 0, 0.22), 0.11, 0.035, g)
        flat([(0.05, -0.62), (0.50, -0.62), (0.50, -0.80), (0.34, -0.80), (0.34, -0.90), (0.50, -0.90), (0.50, -1.12), (0.05, -1.12)], 0.15, g, r=0.03, corner=0.02)


@drawing(tilt=8, floor=False)
def knife():
    with placed(rot=(0, 38, 0)):
        blade = [(-0.20, -0.12), (0.20, -0.12), (0.22, 0.25), (0.20, 0.75), (0.08, 1.2), (-0.17, 1.55), (-0.20, 1.2), (-0.20, 0.5)]
        flat(blade, 0.055, metal('AAB6CC', 0.16), r=0.02, corner=0.05)
        flat([(0.10, 0.0), (0.21, 0.0), (0.225, 0.25), (0.205, 0.75), (0.085, 1.19), (0.0, 1.32), (0.09, 0.72)], 0.062, paint_mat('DDE5F1', rough=0.12), r=0.01, corner=0.05)
        box((0, 0, -0.17), (0.44, 0.19, 0.11), metal(STEEL_DARK), 0.03)
        flat([(-0.19, -0.20), (0.18, -0.20), (0.15, -0.70), (0.21, -1.15), (0.10, -1.24), (-0.13, -1.22), (-0.17, -0.7)], 0.20, paint_mat('33384A', rough=0.4), r=0.07, corner=0.08)
        for z in (-0.38, -0.69, -1.0):
            cyl((0, -0.12, z), (0, 0.12, z), 0.045, metal())


@drawing(tilt=16)
def medicine():
    """Un flacon à croix rouge, des comprimés et une gélule."""
    lathe([(0, -0.8), (0.56, -0.8), (0.56, 0.42), (0.44, 0.58), (0, 0.58)], paint_mat('F5882B', rough=0.12, coat=1.0), r=0.09)
    lathe([(0, 0.52), (0.52, 0.52), (0.52, 0.95), (0, 0.95)], paint_mat(WHITE), r=0.05)
    for i in range(30):
        t = 2 * math.pi * i / 30
        cyl((0.52 * math.cos(t), 0.52 * math.sin(t), 0.58), (0.52 * math.cos(t), 0.52 * math.sin(t), 0.89), 0.022, paint_mat('EEF1F6'), n=10, bevel=0.005)
    lathe([(0.572, -0.55), (0.572, 0.25)], paint_mat(WHITE, rough=0.6), r=0)
    for w, h in ((0.13, 0.44), (0.44, 0.13)):
        box((0, -0.585 - 0.004 * (w > h), -0.15), (w, 0.06, h), RED, 0.015)
    with placed((0.98, -0.45, -0.62), rot=(0, 0, 24)):
        for s, c in ((-1, RED), (1, WHITE)):
            cyl((0, 0, 0), (0.24 * s, 0, 0), 0.17, paint_mat(c, rough=0.15, coat=0.9), bevel=0)
            orb((0.24 * s, 0, 0), 0.17, paint_mat(c, rough=0.15, coat=0.9))
    for x, y, c in ((0.62, -0.85, WHITE), (1.08, -0.98, 'FFC9D8')):
        with placed((x, y, -0.73)):
            lathe([(0, -0.07), (0.20, -0.07), (0.20, 0.05), (0, 0.09)], paint_mat(c, rough=0.6), r=0.05)
            box((0, 0, 0.082), (0.30, 0.018, 0.02), matte('C9CEDA'), 0.004)


@drawing(tilt=22)
def matches():
    """La boîte entrouverte, ses allumettes, et une qui brûle."""
    with placed(rot=(0, 0, -20)):
        box((-0.10, 0, -0.45), (1.35, 0.85, 0.36), BLUE, 0.02)
        box((-0.10, -0.43, -0.45), (1.25, 0.03, 0.24), matte('6B4636'), 0.005)
        box((0.40, 0, -0.45), (1.34, 0.76, 0.27), paint_mat(CREAM, rough=0.7), 0.02)
        flame((-0.14, -0.10, -0.272), 0.02)
        for i in range(6):
            y = -0.29 + 0.115 * i
            box((0.62, y, -0.27), (0.75, 0.055, 0.055), wood('F7DCAE', 'E8BE84', along='X'), 0.008)
            orb((0.98, y, -0.27), (0.075, 0.05, 0.05), RED)
        flat(disc_outline((0, 0), 0.24), 0.02, YELLOW, (-0.30, -0.02, -0.262), (90, 0, 0), r=0.005)
        flat(star_outline((0, 0), 0.17, 0.08), 0.03, RED, (-0.30, -0.02, -0.25), (90, 0, 0), r=0.005)
    with placed((-0.62, -0.62, -0.50), rot=(0, 24, 0)):
        box((0, 0, 0.42), (0.085, 0.085, 1.10), wood('F7DCAE', 'E8BE84'), 0.012)
        orb((0, 0, 1.0), (0.075, 0.075, 0.12), matte('4A3A3A'))
    flame((-0.16, -0.62, 0.36), 0.95)


@drawing(tilt=6, floor=False)
def socket():
    with placed(rot=(4, 0, -16)):
        ob = box((0, 0, 0), (2.1, 0.22, 2.1), paint_mat(WHITE, rough=0.3), 0.10)
        cut(ob, cyl((0, -0.4, 0), (0, 0.02, 0), 0.72, WHITE, bevel=0))
        cyl((0, 0.0, 0), (0, 0.05, 0), 0.72, paint_mat('E7EBF3', rough=0.4), bevel=0)
        ring((0, -0.11, 0), 0.74, 0.035, paint_mat('D5DCE9'), axis=(0, 1, 0))
        for s in (-1, 1):
            cyl((0.31 * s, -0.012, 0), (0.31 * s, 0.03, 0), 0.115, paint_mat('23273A', rough=0.6), bevel=0)
            ring((0.31 * s, -0.01, 0), 0.12, 0.022, paint_mat('C3CBDB'), axis=(0, 1, 0))
        cyl((0, 0.04, 0.42), (0, -0.20, 0.42), 0.062, metal('B9C1CF'))
    # Un éclair : il y a du courant.
    with placed((0.86, -0.42, 0.78), rot=(0, 6, 0), scale=0.62):
        flat([(0.10, 0.62), (-0.42, -0.10), (-0.05, -0.06), (-0.18, -0.66), (0.42, 0.14), (0.05, 0.10), (0.34, 0.62)], 0.16, YELLOW, r=0.015)

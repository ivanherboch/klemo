"""Les personnages des contes et les enfants."""
from objets import *
from objets_betes import cone, mirror, mix, flatly, spot, smile, muzzle_mouth, sitting, HEAD
from objets_nature import ribbon

HAIR = {'blond': 'F7C443', 'brun': '6B4226', 'gris': 'B7BDCB', 'roux': 'D9692B', 'noir': '35304A'}


def head(c, r=0.42, skin=SKIN, brow=None, gap=None, eye=None, cheeks='FF9E9E', mouth='sourire', nose=True, look='2B2430', open_=True):
    """Une tête ronde, son petit nez et ses joues."""
    x, y, z = c
    s = paint_mat(skin, rough=0.5, coat=0.1, sss=0.12)
    orb(c, (r, r * 0.92, r * 0.98), s)
    if open_:
        eyes((x, y - r * 0.86, z + 0.02), gap or r * 0.86, eye or r * 0.155, m=look)
    if nose:
        orb((x, y - r * 0.95, z - r * 0.17), r * 0.10, paint_mat(SKIN_DARK if skin == SKIN else skin, rough=0.5))
    if cheeks:
        for k in (-1, 1):
            orb((x + k * r * 0.60, y - r * 0.70, z - r * 0.26), (r * 0.18, r * 0.07, r * 0.12), matte(cheeks), rot=(0, 0, 40 * k))
    if mouth == 'sourire':
        smile((x, y - r * 0.92, z - r * 0.42), r * 0.27, r * 0.14, m='C2394A', r=r * 0.045, y=r * 0.06)
    if brow:
        for k in (-1, 1):
            pipe([(x + k * r * 0.18, y - r * 0.90, z + r * (0.30 - brow[1])), (x + k * r * 0.66, y - r * 0.70, z + r * (0.30 + brow[1]))], r * 0.055, matte(brow[0]), n=10)


def dress(m, top=-0.02, low=-1.2, wide=0.72, waist=0.26, trim=None):
    lathe([(0, low), (wide, low), (wide * 1.02, low + 0.06), (waist * 1.5, top - 0.42), (waist, top - 0.16), (waist * 1.05, top), (0, top + 0.05)], m, r=0.07)
    if trim:
        ring((0, 0, low + 0.07), wide * 0.99, 0.045, trim)


def arm(side, m, elbow, hand, r=0.105, shoulder=(0.24, 0, -0.12), skin=SKIN, palm=0.105):
    a = (side * shoulder[0], shoulder[1], shoulder[2])
    e, h = (side * elbow[0], elbow[1], elbow[2]), (side * hand[0], hand[1], hand[2])
    pipe([a, e, h], [r, r * 0.95, r * 0.9], m, n=24)
    orb((h[0] + (h[0] - e[0]) * 0.18, h[1] + (h[1] - e[1]) * 0.18, h[2] + (h[2] - e[2]) * 0.18), palm, paint_mat(skin, rough=0.5, coat=0.1, sss=0.12))
    return h


def hair_cap(c, r, color, fringe=0.30, long=0.0, back=1.0, part=0.0):
    """Une chevelure en coque, coupée au-dessus du visage ; `long` : jusqu'où elle descend derrière."""
    c = np.array(c)
    def f(p):
        q = p - c
        shell = ellipsoid(q, (0, 0.03 * r, 0.03 * r), (r * 1.10, r * 1.06, r * 1.10))
        if long:
            shell = union(shell, round_cone(q * np.array([1, 1.25, 1]), (0, 0.36 * r, 0), (0, 0.42 * r, -long), r * 1.02, r * 0.86) / 1.1, 0.08)
        # Le visage : on enlève un ovale devant.
        gap = ellipsoid(q, (part * r, -1.05 * r, -0.42 * r), (r * 0.80, r * 1.0, r * (1.02 - fringe)))
        d = carve(shell, gap, 0.04 * r)
        strands = 0.012 * r * np.sin(np.arctan2(q[..., 0], q[..., 1]) * 17) + 0.006 * r * np.sin(q[..., 0] * 40 / r)
        return d + strands
    lo = c - np.array([1.35 * r, 1.4 * r, (1.4 * r) + long * 1.05])
    return clay(f, lo, c + np.array([1.35, 1.7, 1.4]) * r, matte(color), step=0.02 * r / 0.42)


@drawing(tilt=6)
def princess():
    pink = paint_mat('FF7FAE', rough=0.4)
    dress(pink, wide=0.80, trim=paint_mat('FFD0E0'))
    for i in range(9):
        t = math.radians(-170 + 20 * i)
        orb((0.69 * math.cos(t), 0.69 * math.sin(t), -0.86), 0.055, paint_mat('FFF3B8', rough=0.2))
    ring((0, 0, -0.20), 0.27, 0.04, gold())
    for s in (-1, 1):
        orb((0.25 * s, 0, -0.08), (0.16, 0.15, 0.14), paint_mat('FFA9C8', rough=0.4))
        arm(s, paint_mat(SKIN, rough=0.5, sss=0.12), (0.48, -0.10, -0.34), (0.60, -0.26, -0.56), r=0.075, palm=0.085)
    head((0, -0.02, 0.38), 0.44)
    hair_cap((0, -0.02, 0.38), 0.44, HAIR['blond'], fringe=0.34, long=0.62)
    with placed((0, 0.02, 0.80)):
        lathe([(0.27, -0.06), (0.30, 0.10), (0.26, 0.10), (0.24, -0.06)], gold(), r=0.01)
        for i in range(7):
            t = 2 * math.pi * i / 7 - math.pi / 2
            x, y = 0.28 * math.cos(t), 0.28 * math.sin(t)
            lathe([(0.10, 0), (0, 0.26)], gold(), (x, y, 0.06), r=0)
            orb((x * 1.03, y * 1.03, 0.34), 0.045, paint_mat([RED, BLUE][i % 2], rough=0.15, coat=1.0))


@drawing(tilt=6)
def witch():
    """La sorcière : chapeau pointu, nez crochu, balai."""
    dark = paint_mat('6A45A8', rough=0.5)
    dress(dark, wide=0.74, trim=paint_mat('4B2F80'))
    for x, y, z, t in ((-0.35, -0.60, -0.95, 12), (0.10, -0.62, -0.80, -18), (0.42, -0.50, -1.0, 8)):
        box((x, y, z), (0.20, 0.05, 0.18), matte('8A62CC'), 0.02, rot=(-22, t, 0))
    ring((0, 0, -0.20), 0.27, 0.045, matte('33274D'))
    s = 'CFE0A0'
    h = arm(1, dark, (0.52, -0.16, -0.24), (0.72, -0.36, -0.16), skin=s)
    arm(-1, dark, (0.50, -0.12, -0.34), (0.60, -0.30, -0.58), skin=s)
    c = (0, -0.02, 0.36)
    head(c, 0.42, skin=s, brow=('5A5470', 0.13), cheeks='E89A8A', mouth=None, nose=False)
    pipe([(0, -0.38, 0.36), (0.02, -0.54, 0.31), (0.0, -0.62, 0.20)], [0.075, 0.065, 0.025], paint_mat('BCD088', rough=0.5))
    orb((0.045, -0.56, 0.33), 0.022, matte('7A5A3A'))
    smile((0.0, -0.375, 0.13), 0.13, -0.04, m='5A2A3A', r=0.02, y=0.03)
    hair_cap(c, 0.42, 'C5C9D6', fringe=0.38, long=0.50)
    hat = paint_mat('33274D', rough=0.6)
    lathe([(0, 0.0), (0.72, -0.04), (0.74, 0.0), (0.40, 0.07), (0.36, 0.12), (0, 0.12)], hat, (0, 0.02, 0.62), r=0.02)
    pipe([(0, 0.02, 0.66), (0.0, 0.03, 0.98), (0.06, 0.04, 1.28), (0.26, 0.04, 1.42)], [0.38, 0.25, 0.12, 0.03], hat)
    ring((0, 0.02, 0.77), 0.355, 0.05, paint_mat(ORANGE))
    box((0, -0.40, 0.77), (0.16, 0.05, 0.14), gold(), 0.02)
    # Le balai, tenu droit.
    x, y = 0.76, -0.42
    pipe([(x, y, -0.55), (x, y, 0.95)], 0.04, wood('D9A05E', '9A6233'), n=10)
    rng = np.random.default_rng(2)
    for i in range(60):
        u, v = rng.uniform(-1, 1), rng.uniform(-1, 1)
        pipe([(x + 0.05 * u, y + 0.05 * v, -0.52), (x + 0.15 * u, y + 0.13 * v, -0.80), (x + 0.21 * u, y + 0.17 * v, -1.18)], [0.02, 0.022, 0.012], matte(['EDBB4E', 'DDA236'][i % 2]), n=10, caps=False)
    ring((x, y, -0.58), 0.07, 0.03, RED)


@drawing(tilt=6)
def fairy():
    """La fée : des ailes et une baguette magique."""
    for s in (-1, 1):
        for a, l, w in ((-52, 1.15, 0.36), (-112, 0.80, 0.27)):
            with placed((0.10 * s, 0.24, -0.10), rot=(0, -a * s, 0)):
                ribbon([(0, 0, 0), (0, 0.10, 0.5 * l), (0, 0.16, l)], lambda u, w=w: 0.03 + w * math.sin(math.pi * min(1, 0.06 + 0.92 * u ** 0.8)), paint_mat('BFE6FF', rough=0.15, coat=0.8), t=0.03, cup=-0.12)
                ribbon([(0, -0.03, 0.08), (0, 0.06, 0.5 * l), (0, 0.11, 0.86 * l)], lambda u, w=w: 0.01 + 0.62 * w * math.sin(math.pi * min(1, 0.06 + 0.92 * u ** 0.8)), paint_mat('E6F6FF', rough=0.15, coat=0.8), t=0.03, cup=-0.12)
    blue = paint_mat('5DB8F5', rough=0.4)
    for i in range(10):
        t = 2 * math.pi * i / 10
        with placed((0, 0, -0.18), rot=(0, 0, math.degrees(t))):
            ribbon([(0, -0.20, 0), (0, -0.42, -0.36), (0, -0.66, -0.78)], lambda u: 0.10 + 0.17 * math.sin(math.pi * min(1, u * 0.86)), paint_mat('5DB8F5' if i % 2 else '8CCFFB', rough=0.4), t=0.03, cup=-0.2)
    lathe([(0, -0.40), (0.30, -0.40), (0.25, -0.16), (0.27, 0.0), (0, 0.04)], blue, r=0.04)
    for s in (-1, 1):
        pipe([(0.14 * s, 0, -0.6), (0.14 * s, -0.02, -1.16)], 0.08, paint_mat(SKIN, rough=0.5, sss=0.12), n=10)
        orb((0.14 * s, -0.08, -1.18), (0.105, 0.17, 0.08), blue)
    arm(-1, paint_mat(SKIN, rough=0.5, sss=0.12), (0.46, -0.10, -0.36), (0.60, -0.26, -0.52), r=0.072, palm=0.085)
    h = arm(1, paint_mat(SKIN, rough=0.5, sss=0.12), (0.48, -0.16, -0.16), (0.72, -0.34, 0.10), r=0.072, palm=0.085)
    head((0, -0.02, 0.38), 0.43)
    hair_cap((0, -0.02, 0.38), 0.43, HAIR['brun'], fringe=0.34, long=0.30)
    for i in range(9):
        t = 2 * math.pi * i / 9
        orb((0.36 * math.cos(t), 0.02 + 0.33 * math.sin(t), 0.70), 0.065, paint_mat(['FF8FB1', 'FFE27A'][i % 2]))
    pipe([(0.72, -0.40, 0.02), (0.98, -0.44, 0.66)], 0.03, wood('F0C48A', 'D9A05E'), n=10)
    flat(star_outline((0, 0), 0.30, 0.14, 5, 12), 0.13, paint_mat('FFC933', rough=0.2, coat=0.8), (1.03, -0.44, 0.84), r=0.05)
    for x, z, k in ((0.72, 1.12, 0.075), (1.36, 1.10, 0.09), (1.34, 0.56, 0.06), (1.10, 1.28, 0.05)):
        flat(star_outline((x, z), k, k * 0.35, 4), 0.04, glow('FFC93A', 0.9), (0, -0.44, 0), r=0.008)


@drawing(tilt=6)
def ogre():
    """L'ogre : énorme, barbu, la bouche grande ouverte, un gourdin."""
    green, skin = paint_mat('7F9A3E', rough=0.6), 'F3B98C'
    clay(lambda p: ellipsoid(p, (0, 0, -0.42), (0.95, 0.74, 0.74)), (-1.1, -0.9, -1.3), (1.1, 0.9, 0.5), green, step=0.03)
    ring((0, 0, -0.58), 0.90, 0.085, matte('8A5A33'), squash=1.2)
    box((0, -0.80, -0.58), (0.30, 0.12, 0.26), gold(), 0.03)
    for s in (-1, 1):
        cyl((0.40 * s, -0.05, -0.9), (0.40 * s, -0.05, -1.30), 0.24, matte('6B4A2C'), bevel=0.05)
        orb((0.42 * s, -0.22, -1.36), (0.27, 0.36, 0.17), matte('4A3324'))
    arm(-1, green, (1.10, -0.20, -0.20), (1.14, -0.46, -0.58), r=0.22, shoulder=(0.72, 0, -0.05), skin=skin, palm=0.23)
    arm(1, green, (1.14, -0.20, -0.10), (1.18, -0.46, 0.22), r=0.22, shoulder=(0.72, 0, -0.05), skin=skin, palm=0.23)
    club, cr = curve([(1.20, -0.52, -0.15), (1.20, -0.52, 0.4), (1.26, -0.50, 0.95), (1.32, -0.48, 1.35)], [0.085, 0.11, 0.22, 0.24], 24)
    clay(lambda p: tube(p, club, cr) + 0.012 * np.sin(p[..., 2] * 14) * np.sin(p[..., 0] * 17), (0.9, -0.95, -0.4), (1.75, -0.1, 1.75), matte('9A6233'), step=0.025)
    c = np.array([0, -0.12, 0.62])
    orb(tuple(c), (0.60, 0.52, 0.56), paint_mat(skin, rough=0.5, sss=0.1))
    for s in (-1, 1):
        orb(tuple(c + (0.60 * s, 0.02, 0.04)), (0.12, 0.08, 0.16), paint_mat(skin, rough=0.5))
    # La barbe, trouée par la bouche.
    def beard(p):
        q = p - c
        d = ellipsoid(q, (0, -0.02, -0.26), (0.64, 0.56, 0.44))
        d = np.maximum(d, q[..., 2] - 0.02 - 0.26 * np.abs(q[..., 0]))
        d = carve(d, ellipsoid(q, (0, -0.56, -0.19), (0.30, 0.30, 0.15)), 0.02)
        return d + 0.016 * np.sin(q[..., 0] * 26) * np.sin(q[..., 2] * 9)
    clay(beard, c - 0.9, c + 0.75, matte('8A4A22'), step=0.024)
    orb(tuple(c + (0, -0.32, -0.19)), (0.29, 0.20, 0.145), matte('6B1F2A'))
    for x, z, k in ((-0.17, 0.085, 1), (0.02, 0.10, 1), (0.19, 0.08, 1), (-0.08, -0.105, -1), (0.12, -0.10, -1)):
        box(tuple(c + (x, -0.50, -0.19 + z * 0.92)), (0.085, 0.06, 0.09), paint_mat('FFF8E2'), 0.02)
    orb(tuple(c + (0, -0.58, 0.04)), (0.16, 0.14, 0.13), paint_mat('E89A72', rough=0.5))
    eyes(tuple(c + (0, -0.46, 0.20)), 0.44, 0.085)
    for s in (-1, 1):
        pipe([tuple(c + (0.08 * s, -0.53, 0.28)), tuple(c + (0.40 * s, -0.40, 0.42))], 0.055, matte('5E3216'), n=10)
    for a in range(-60, 61, 20):
        t = math.radians(a)
        pipe([tuple(c + (0.40 * math.sin(t), 0.02, 0.44 * math.cos(t) + 0.03)), tuple(c + (0.62 * math.sin(t), 0.04, 0.70 * math.cos(t) + 0.04))], [0.13, 0.03], matte('8A4A22'), n=10)


@drawing(tilt=8)
def dragon():
    """Le dragon : ailes, écailles, et le feu qui sort."""
    g = 'E2503F'
    g = '3FAE5E'
    for s in (-1, 1):
        with placed((0.20 * s + 0.15, 0.32, 0.0), rot=(0, 0, 16 * s)):
            wing = [(0, 0), (0.34 * s, 0.72), (0.98 * s, 1.02), (1.06 * s, 0.62), (1.18 * s, 0.32), (0.86 * s, 0.24), (0.76 * s, -0.04), (0.48 * s, 0.06), (0.30 * s, -0.16)]
            flat(wing, 0.05, paint_mat('F6B53A', rough=0.4), r=0.015, corner=0.03)
            for q in ((0.98 * s, 1.02), (1.18 * s, 0.32), (0.76 * s, -0.04)):
                pipe([(0, 0, 0), (0.34 * s, -0.02, 0.72), (q[0], -0.02, q[1])] if q[1] > 0.9 else [(0.34 * s, -0.02, 0.72), (q[0], -0.02, q[1])], 0.045, paint_mat('2F8F4A'), n=14)
    neck, nr = curve([(0.10, 0.05, -0.30), (-0.10, -0.05, 0.25), (-0.16, -0.12, 0.62)], [0.42, 0.28, 0.24], 24)
    tail, tr = curve([(0.35, 0.25, -0.72), (0.95, 0.25, -0.88), (1.32, 0.0, -0.80), (1.42, -0.25, -0.42)], [0.36, 0.20, 0.12, 0.06], 30)
    H = np.array([-0.26, -0.18, 0.80])

    def field(p):
        d = ellipsoid(p, (0.12, 0.08, -0.50), (0.56, 0.50, 0.60))
        d = union(d, tube(p, neck, nr), 0.10)
        d = union(d, tube(p, tail, tr), 0.10)
        d = union(d, ellipsoid(p, H, (0.40, 0.36, 0.34)), 0.08)
        d = union(d, ellipsoid(p, H + (-0.32, -0.12, -0.10), (0.32, 0.24, 0.19)), 0.08)
        for x, y in ((-0.28, -0.34), (0.45, -0.36)):
            d = union(d, ellipsoid(p, (x, y, -1.0), (0.20, 0.30, 0.13)), 0.05)
            d = union(d, cone(p, (x + 0.02, y * 0.7, -0.62), (x, y * 0.9, -0.95), 0.22, 0.15), 0.06)
        for s in (-1, 1):
            d = union(d, cone(p, (0.08 + 0.36 * s, -0.26, -0.22), (-0.06 + 0.42 * s, -0.58, -0.32), 0.10, 0.09), 0.04)
        return d

    def tint(v):
        c = flatly(g, len(v))
        belly = spot(v, (0.0, -0.45), (0.30, 0.52), 0.02) * (v[:, 1] < -0.22) * (v[:, 2] < 0.15)
        c = mix(c, 'F9E08A', belly)
        return mix(c, 'E3C25F', belly * step(0.022, 0.012, np.abs(((v[:, 2] + 2) % 0.15) - 0.075)))
    clay(field, (-1.1, -0.95, -1.2), (1.6, 0.8, 1.4), step=0.022, tint=tint, rough=0.4, coat=0.3)
    flat([(-0.02, -0.12), (0.10, 0.18), (0.18, -0.10)], 0.08, paint_mat(YELLOW), (1.34, -0.26, -0.37), r=0.02)
    for x, y, z, a in ((0.02, -0.02, 1.08, 34), (0.13, 0.02, 0.74, 72), (0.15, 0.06, 0.42, 72), (0.40, 0.22, 0.08, 52), (0.64, 0.30, -0.30, 48)):
        lathe([(0.12, -0.05), (0, 0.26)], paint_mat(YELLOW), local=Matrix.Translation((x, y, z)) @ euler((0, a, 0)) @ Matrix.Diagonal((1, 0.6, 1, 1)), r=0)
    for s in (-1, 1):
        pipe([tuple(H + (0.12, 0.05 + 0.18 * s, 0.26)), tuple(H + (0.28, 0.06 + 0.20 * s, 0.48)), tuple(H + (0.42, 0.06 + 0.2 * s, 0.56))], [0.07, 0.05, 0.02], paint_mat(CREAM), n=14)
    orb(tuple(H + (-0.13, -0.33, 0.10)), (0.115, 0.06, 0.125), paint_mat(WHITE, rough=0.2, coat=0.8))
    orb(tuple(H + (-0.17, -0.38, 0.10)), (0.06, 0.035, 0.075), paint_mat(BLACK, rough=0.1, coat=1.0))
    orb(tuple(H + (-0.19, -0.41, 0.13)), 0.018, glow(WHITE, 1.2))
    pipe([tuple(H + (-0.02, -0.36, 0.27)), tuple(H + (-0.24, -0.35, 0.20))], 0.035, paint_mat('2F8F4A'), n=10)
    orb(tuple(H + (-0.56, -0.24, 0.02)), 0.035, matte('22613A'))
    smile(tuple(H + (-0.42, -0.35, -0.17)), 0.17, 0.02, m='22613A', y=0.02)
    with placed(tuple(H + (-0.60, -0.14, -0.12)), rot=(0, -96, 0)):
        for m, k in ((light('FF7A12'), 1.0), (light('FFD23A', 1.0), 0.62)):
            lathe([(0, 0), (0.10, 0.04), (0.24, 0.32), (0.20, 0.55), (0.06, 0.82), (0, 0.92)], m, local=Matrix.Translation((0, -0.12 * (1 - k) * 3, 0)) @ Matrix.Diagonal((k, k * 0.8, k * 0.95, 1)), r=0.08)


def canine(main, dark, light_, ears_dark, smile_wicked):
    def ears(q):
        return cone(q, (0.36, 0.04, 0.80), (0.52, 0.02, 1.30), 0.20, 0.03, 2.2)

    def tint(v):
        c = flatly(main, len(v))
        c = mix(c, light_, spot(v, (0, 0.14), (0.30, 0.26)) * (v[:, 1] < -0.42))
        for s in (-1, 1):
            c = mix(c, light_, spot(v, (0.40 * s, 0.20), (0.24, 0.20)) * (v[:, 1] < -0.10) * (v[:, 2] > -0.02))
        c = mix(c, light_, spot(v, (0, -0.42), (0.28, 0.44)) * (v[:, 1] < -0.2))
        c = mix(c, dark, step(-0.78, -0.84, v[:, 2]))
        q = mirror(v)
        c = mix(c, ears_dark, step(1.08, 1.14, v[:, 2]))
        c = mix(c, ears_dark, step(0.02, -0.01, cone(q, (0.38, -0.06, 0.86), (0.50, -0.06, 1.14), 0.10, 0.02)) * (v[:, 1] < 0))
        # La queue, au bout clair.
        far = (v[:, 0] > 0.55) & (v[:, 1] > -0.25) & (v[:, 2] < 0.10)
        return mix(c, light_, far * step(-0.30, -0.18, v[:, 2]))
    tail, wide = curve([(0.30, 0.45, -0.90), (0.80, 0.30, -0.92), (1.05, 0.15, -0.50), (0.98, 0.12, 0.05)], [0.12, 0.22, 0.25, 0.05], 30)
    return tint, ears, (lambda p: tube(p, tail, wide))


@drawing(tilt=8)
def wolf():
    """Le grand méchant loup : gris, sourcils froncés, des crocs."""
    with placed(rot=(0, 0, 14)):
        tint, ears, tail = canine('7C869F', '5C6580', 'E6EAF3', '4B536C', True)
        sitting(tint, ears, muzzle=(0.27, 0.36, 0.19), extra=tail)
        eyes(tuple(HEAD + (0, -0.50, 0.10)), 0.46, 0.095, m='F2B21E')
        for s in (-1, 1):
            orb((0.23 * s, -0.615, 0.525), (0.034, 0.03, 0.055), paint_mat(BLACK, rough=0.1, coat=1.0))
            pipe([(0.09 * s, -0.625, 0.60), (0.36 * s, -0.52, 0.74)], 0.042, matte('3A4158'), n=10)
        orb((0, -0.92, 0.36), (0.11, 0.065, 0.08), paint_mat(BLACK, rough=0.1, coat=1.0))
        # Un sourire tout en dents.
        orb((0, -0.80, 0.14), (0.21, 0.09, 0.062), matte('6B1F2A'))
        for x, z, k in ((-0.15, 0.165, -1), (-0.05, 0.175, -1), (0.05, 0.175, -1), (0.15, 0.165, -1)):
            lathe([(0.036, 0), (0, 0.085)], paint_mat(WHITE), (x, -0.885 + 0.35 * abs(x), z), (x, -0.885 + 0.35 * abs(x), z - 0.1), r=0)


@drawing(tilt=8)
def fox():
    """Le renard des contes : malin, un sourcil levé."""
    with placed(rot=(0, 0, 14)):
        tint, ears, tail = canine('F0772A', '5A3328', 'FFF6EA', '5A3328', False)
        sitting(tint, ears, muzzle=(0.22, 0.32, 0.16), extra=tail, belly=(0.44, 0.40, 0.62))
        for s in (-1, 1):
            orb((0.23 * s, -0.54, 0.47), (0.10, 0.055, 0.075), paint_mat(WHITE, rough=0.2, coat=0.8), rot=(0, 14 * s, 0))
            orb((0.21 * s + 0.02, -0.585, 0.465), (0.05, 0.03, 0.062), paint_mat(BLACK, rough=0.1, coat=1.0))
            orb((0.21 * s, -0.612, 0.49), 0.016, glow(WHITE, 1.2))
        pipe([(-0.34, -0.51, 0.57), (-0.22, -0.56, 0.60), (-0.12, -0.565, 0.57)], 0.03, matte('8A3B14'), n=14)
        pipe([(0.12, -0.55, 0.62), (0.23, -0.52, 0.70), (0.35, -0.47, 0.66)], 0.03, matte('8A3B14'), n=14)
        orb((0, -0.88, 0.34), (0.085, 0.055, 0.065), paint_mat(BLACK, rough=0.1, coat=1.0))
        pipe([(-0.04, -0.80, 0.17), (0.08, -0.78, 0.15), (0.20, -0.66, 0.24)], 0.02, matte('5A2A1A'), n=16)


@drawing(tilt=0, sky=('F7C9A4', 'F7C9A4'), margin=0, window=(0, 0.12, 2.62), fine=True)
def two_eyes():
    """Les deux yeux d'un enfant, vus de tout près : le front, les sourcils et le haut du nez les entourent, comme sur un vrai visage."""
    R, gap = 0.47, 0.66

    def slit(x, z):
        # L'ouverture en amande : ronde en haut, plus plate en bas.
        u = np.clip(x / 0.50, -1, 1)
        high = 0.315 * np.sqrt(np.clip(1 - u ** 2, 0, 1)) ** 1.05
        low = -0.235 * np.sqrt(np.clip(1 - u ** 2, 0, 1)) ** 1.15
        return np.maximum(np.maximum(z - high, low - z), np.abs(x) - 0.50) * 0.85

    def skin(p):
        q = mirror(p)
        d = ellipsoid(p, (0, 1.60, -0.10), (2.5, 2.0, 2.6))
        d = union(d, ellipsoid(q, (gap, 0.02, 0.0), (0.66, 0.40, 0.50)), 0.10)
        # Le nez, qui commence entre les yeux.
        d = union(d, tube(p, *curve([(0, -0.30, 0.10), (0, -0.42, -0.36), (0, -0.58, -0.74), (0, -0.64, -0.90)], [0.09, 0.12, 0.19, 0.23], 20)), 0.24)
        d = union(d, ellipsoid(q, (0.19, -0.44, -0.94), (0.14, 0.15, 0.12)), 0.10)
        d = carve(d, np.maximum(slit(q[..., 0] - gap, p[..., 2]), p[..., 1] - 0.15), 0.035)
        return d

    def tint(v):
        c = flatly(SKIN, len(v))
        c = mix(c, 'FF9E9E', step(1.0, 0.1, np.hypot((np.abs(v[:, 0]) - 0.98) / 0.52, (v[:, 2] + 0.92) / 0.36)) * 0.55)
        # Un trait doux au ras de l'œil, plus marqué en haut.
        near = slit(np.abs(v[:, 0]) - gap, v[:, 2])
        return mix(c, '6B3F2A', step(0.055, 0.015, near) * step(-0.02, 0.10, v[:, 2]) * 0.95)
    clay(skin, (-1.75, -1.1, -1.65), (1.75, 0.7, 1.65), step=0.018, tint=tint, rough=0.5, coat=0.1, sss=0.12)
    for k in (-1, 1):
        orb((gap * k, 0.08, 0.02), (0.56, 0.40, 0.50), paint_mat('FFFFFF', rough=0.12, coat=1.0))
        x = gap * k
        front = lambda r, y, m: orb((x, y, 0.03), (r, 0.05, r), m)
        front(0.285, -0.290, paint_mat('5B3420', rough=0.1, coat=1.0)), front(0.250, -0.305, paint_mat('9A5F36', rough=0.1, coat=1.0)), front(0.155, -0.330, paint_mat('17131A', rough=0.08, coat=1.0))
        orb((x - 0.085, -0.375, 0.125), (0.062, 0.03, 0.062), glow(WHITE, 1.3), n=20), orb((x + 0.085, -0.365, -0.07), (0.030, 0.02, 0.030), glow(WHITE, 1.0), n=16)
        # Des cils courts, couchés vers l'extérieur.
        for u in (0.40, 0.62, 0.82):
            z = 0.315 * math.sqrt(1 - u * u) + 0.02
            a = np.array([x + k * u * 0.50, -0.335 + 0.10 * u, z])
            pipe([tuple(a), tuple(a + (k * 0.05, -0.05, 0.035)), tuple(a + (k * 0.115, -0.07, 0.09))], [0.022, 0.018, 0.006], matte('4A2B1D'), n=12)
        brow = [(x - k * 0.40, -0.44, 0.60), (x - k * 0.12, -0.45, 0.73), (x + k * 0.20, -0.40, 0.74), (x + k * 0.50, -0.26, 0.60)]
        pipe(brow, [0.045, 0.062, 0.052, 0.02], matte('9A6540'), n=30)
    # La frange, peignée sur le côté.
    hair = paint_mat('8B5530', rough=0.45, coat=0.2)
    for i in range(9):
        x = -1.75 + 0.42 * i
        pipe([(x - 0.30, -0.10 - 0.02 * i, 1.85), (x, -0.42 - 0.02 * i, 1.50), (x + 0.26, -0.52 - 0.02 * i, 1.24), (x + 0.44, -0.50 - 0.02 * i, 1.12)], [0.30, 0.27, 0.17, 0.05], hair, n=28)


def kid(shirt, shorts, hair, arms, skin=SKIN, legs=True, long=0.0, shoes=RED, walk=0.0, face_=True, sleeves=0.45):
    """Un enfant debout ; `arms` : (coude, main) à gauche puis à droite de l'image."""
    s = paint_mat(skin, rough=0.5, coat=0.1, sss=0.12)
    top = paint_mat(shirt, rough=0.6, coat=0.05)
    for k, step_ in ((-1, walk), (1, -walk)) if legs else ():
        pipe([(0.17 * k, 0, -0.62), (0.18 * k + 0.6 * step_, -0.01, -0.95), (0.18 * k + step_, 0, -1.28)], [0.12, 0.105, 0.095], s, n=16)
        pipe([(0.16 * k, 0, -0.55), (0.18 * k + 0.45 * step_, 0, -0.86)], [0.175, 0.165], paint_mat(shorts, rough=0.6, coat=0.05), n=10)
        orb((0.18 * k + step_ * 1.1, -0.08, -1.34), (0.13, 0.21, 0.10), paint_mat(shoes))
    clay(lambda p: np.maximum(ellipsoid(p, (0, 0, -0.34), (0.37, 0.27, 0.50)), -0.60 - p[..., 2]), (-0.5, -0.4, -0.75), (0.5, 0.4, 0.3), top, step=0.025)
    if legs:
        clay(lambda p: ellipsoid(p, (0, 0, -0.62), (0.335, 0.245, 0.17)), (-0.5, -0.4, -0.9), (0.5, 0.4, -0.3), paint_mat(shorts, rough=0.6, coat=0.05), step=0.025)
    for k, (e, h) in zip((-1, 1), arms):
        a = np.array([0.26 * k, 0, -0.10])
        e, h = np.array(e, float), np.array(h, float)
        pipe([tuple(a), tuple(e), tuple(h)], [0.095, 0.08, 0.07], s, n=24)
        pipe([tuple(a), tuple(a + (e - a) * (sleeves + 0.35))], [0.135, 0.125], top, n=10)
        orb(tuple(h + (h - e) * 0.10), 0.095, s)
    if face_:
        head((0, -0.02, 0.44), 0.43, skin=skin)
        hair_cap((0, -0.02, 0.44), 0.43, HAIR[hair], fringe=0.30, long=long)


@drawing(tilt=6)
def raised_hand():
    """Une élève à sa table, qui lève la main pour parler."""
    kid(BLUE, NIGHT, 'brun', [((-0.50, -0.20, -0.36), (-0.34, -0.50, -0.52)), ((0.52, 0.02, 0.30), (0.60, -0.02, 0.92))], long=0.26, legs=False)
    s = paint_mat(SKIN, rough=0.5, coat=0.1, sss=0.12)
    orb((0.61, -0.03, 1.06), (0.12, 0.07, 0.13), s)
    for i, (x, a, l) in enumerate(((-0.085, -9, 0.17), (-0.03, -3, 0.20), (0.03, 3, 0.19), (0.085, 10, 0.15))):
        t = math.radians(a)
        pipe([(0.61 + x, -0.03, 1.14), (0.61 + x + l * math.sin(t), -0.03, 1.14 + l * math.cos(t))], 0.034, s, n=10)
    pipe([(0.52, -0.05, 1.02), (0.42, -0.08, 1.12)], 0.036, s, n=10)
    box((0, -0.62, -0.66), (1.85, 0.80, 0.10), wood('F0C48A', 'DDA665', along='X'), 0.03)
    box((0, -0.60, -0.90), (1.65, 0.62, 0.42), paint_mat('F6B23A', rough=0.5), 0.03)
    with placed((-0.30, -0.70, -0.60), rot=(0, 0, 8)):
        box((0, 0, 0), (0.60, 0.42, 0.04), paint_mat(WHITE), 0.01)
        box((0, 0, 0.022), (0.02, 0.42, 0.01), matte('C9CEDA'), 0.002)
    pipe([(0.32, -0.80, -0.58), (0.62, -0.62, -0.58)], 0.032, paint_mat(YELLOW), n=10)


@drawing(tilt=10, floor=False)
def skin():
    """Le toucher : une main ouverte, et une plume douce qui lui caresse la paume."""
    s = paint_mat(SKIN, rough=0.5, coat=0.1, sss=0.12)
    fingers = [((-0.40, 0.18), (-0.58, 0.86), 0.125), ((-0.15, 0.28), (-0.20, 1.10), 0.135), ((0.12, 0.28), (0.18, 1.06), 0.135), ((0.36, 0.18), (0.52, 0.82), 0.120), ((0.42, -0.42), (0.98, 0.10), 0.145)]

    def field(p):
        d = np.linalg.norm(np.maximum(np.abs(p - np.array([0, 0, -0.22])) - np.array([0.32, 0.05, 0.36]), 0), axis=-1) - 0.20
        d = union(d, round_cone(p, (0, 0, -0.6), (0, 0, -1.35), 0.33, 0.30), 0.16)
        for (x, z), (u, w), r in fingers:
            d = union(d, round_cone(p, (x, 0, z), (u, -0.05, w), r * 1.06, r * 0.92), 0.075)
        return d
    clay(field, (-1.0, -0.6, -1.5), (1.4, 0.5, 1.5), s, step=0.022)
    # Les plis de la paume.
    for line in (((-0.30, -0.06), (0.0, 0.04), (0.33, 0.0)), ((-0.26, -0.22), (0.02, -0.18), (0.24, -0.44)), ((0.30, -0.10), (0.10, -0.32), (0.12, -0.62))):
        pipe([(x, -0.245, z) for x, z in line], 0.012, matte('E08F72'), n=14)
    # La plume, tenue par personne : elle se pose en travers.
    with placed((-0.10, -0.52, -0.25), rot=(-12, -52, 0)):
        pipe([(0, 0, -1.02), (0.02, 0, -0.2), (0.06, 0, 0.92)], [0.030, 0.026, 0.010], matte('F2F5FB'))
        for side in (-1, 1):
            for i in range(34):
                k = i / 33
                z = -0.62 + 1.5 * k
                long = 0.34 * math.sin(math.pi * min(1, 0.16 + 0.84 * k)) ** 0.7 + 0.03
                pipe([(0.03, 0, z), (0.03 + side * long * 0.6, -0.02, z + 0.13), (0.03 + side * long, 0.0, z + 0.26)], [0.030, 0.034, 0.012], matte('6FC3F2' if i % 2 else '8CD2F7'), n=10)

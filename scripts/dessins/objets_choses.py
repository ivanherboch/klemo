"""Les objets de la maison, et ceux d'autrefois."""
from objets import *
from objets_outils import WATER, drop, flame

LEO = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out/leo')


def leo_face(side=640, crop=(0.10, 0.02, 0.90, 0.70)):
    """La tête de Léo, prise dans ses calques, sur un fond de miroir."""
    path = scrap('leo')
    im = None
    for n in ('tete', 'yeux', 'sourire'):
        layer = Image.open(f'{LEO}/{n}.png').convert('RGBA')
        im = layer if im is None else Image.alpha_composite(im, layer)
    w, h = im.size
    im = im.crop([round(k * s) for k, s in zip(crop, (w, h, w, h))])
    back = Image.new('RGBA', (side, side), (186, 224, 250, 255))
    k = min(side / im.width, side / im.height) * 0.86
    im = im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS)
    back.alpha_composite(im, ((side - im.width) // 2, side - im.height - round(side * 0.04)))
    # Deux reflets en biais : c'est du verre poli.
    shine = Image.new('RGBA', back.size, (255, 255, 255, 0))
    d = ImageDraw.Draw(shine)
    for a, b in ((0.10, 0.20), (0.24, 0.28)):
        d.polygon([(side * a, side * 0.62), (side * b, side * 0.62), (side * (b + 0.45), 0), (side * (a + 0.45), 0)], fill=(255, 255, 255, 96))
    Image.alpha_composite(back, shine).convert('RGB').save(path)
    return path


@drawing(tilt=6, floor=False)
def mirror():
    """Un miroir à main, où Léo se regarde : ce n'est pas une loupe."""
    with placed(rot=(0, 12, 0)):
        g = paint_mat('FF7FA8')
        lathe([(0, 0.10), (0.90, 0.10), (1.02, 0.02), (1.02, -0.06), (0, -0.10)], g, (0, 0, 0.45), (0, 1, 0.45), r=0.05)
        ring((0, -0.07, 0.45), 0.90, 0.105, g, axis=(0, 1, 0))
        for i in range(18):
            t = 2 * math.pi * i / 18
            orb((1.0 * math.cos(t), -0.10, 0.45 + 1.0 * math.sin(t)), 0.075, paint_mat('FFD0DF'))
        face = picture(leo_face(), rough=0.12, coat=0.9)
        disc = mesh([(0, 0, 0)] + [(0.86 * math.cos(2 * math.pi * i / 90), 0, 0.86 * math.sin(2 * math.pi * i / 90)) for i in range(90)], [(0, 1 + i, 1 + (i + 1) % 90) for i in range(90)], face, Matrix.Translation((0, -0.115, 0.45)), angle=180)
        uv = disc.data.uv_layers.new(name='uv')
        v, _ = arrays(disc)
        for l in disc.data.loops:
            x, _, z = v[l.vertex_index]
            uv.data[l.index].uv = (0.5 + x / 1.76, 0.5 + z / 1.76)
        lathe([(0, 0.0), (0.13, 0.0), (0.10, -0.25), (0.17, -0.75), (0.15, -1.0), (0, -1.06)], g, (0, 0, -0.52), r=0.08)
        orb((0, 0, -0.56), (0.19, 0.13, 0.13), paint_mat('FFD0DF'))


@drawing(tilt=8, floor=False)
def ice_cream():
    """Un cornet, deux boules, une cerise."""
    def cone(p):
        x, y, z = p[..., 0], p[..., 1], p[..., 2]
        r = np.hypot(x, y)
        R = np.clip((z + 1.45) / 1.45, 0, 1) * 0.60 + 0.03
        a = np.arctan2(x, -y)
        k = np.minimum(np.abs(np.sin((a * 3.2 + z * 4.4))), np.abs(np.sin((a * 3.2 - z * 4.4))))
        return np.maximum(np.maximum((r - R) * 0.9 + 0.035 * np.exp(-(k / 0.22) ** 2), z), -1.46 - z)
    clay(cone, (-0.75, -0.75, -1.6), (0.75, 0.75, 0.1), matte('EDB165'), step=0.018)
    ring((0, 0, 0.0), 0.60, 0.07, matte('E3A253'))

    def scoop(c, r, m):
        rng = np.random.default_rng(int(c[2] * 100))
        k = rng.uniform(0, 6, 6)
        def f(p):
            q = p - np.array(c)
            a = np.arctan2(q[..., 0], q[..., 1])
            d = np.linalg.norm(q, axis=-1) - r - 0.018 * np.sin(q[..., 0] * 9 + k[0]) * np.sin(q[..., 2] * 8 + k[1]) * np.sin(q[..., 1] * 9 + k[2])
            skirt = np.hypot(np.hypot(q[..., 0], q[..., 1]) - r * 0.90, q[..., 2] + r * 0.42) - 0.10 - 0.035 * np.sin(a * 7 + k[3])
            return np.maximum(union(d, skirt, 0.08), -r * 0.66 - q[..., 2])
        clay(f, np.array(c) - r - 0.25, np.array(c) + r + 0.25, m, step=0.022)
    scoop((0, 0, 0.36), 0.60, matte('FF9DBB', sss=0.1))
    scoop((0, 0, 1.10), 0.50, matte('7A4A2C'))
    orb((0.02, -0.02, 1.70), 0.15, paint_mat('E0243A', rough=0.1, coat=1.0))
    pipe([(0.02, -0.02, 1.82), (0.08, 0, 1.98), (0.20, 0, 2.08)], 0.02, matte('5B8C3A'))
    # Un biscuit planté dedans.
    with placed((0.50, 0.10, 1.35), rot=(0, 24, 0)):
        box((0, 0, 0.12), (0.22, 0.09, 0.85), matte('EDB165'), 0.02)
        for z in (-0.1, 0.1, 0.3, 0.5):
            box((0, -0.047, z), (0.22, 0.01, 0.025), matte('C98A3E'), 0.003)


@drawing(tilt=56, ground=(0, -0.05, 0.62, 0.98))
def computer_mouse():
    """La souris de l'ordinateur, vue de dessus : ses deux boutons, sa molette et son fil."""
    with placed(rot=(0, 0, 10)):
        def field(p):
            q = p - np.array([0, 0, -0.30])
            n = 2.5
            d = ((np.abs(q[..., 0]) / 0.62) ** n + (np.abs(q[..., 1]) / 1.0) ** n + (np.abs(q[..., 2]) / 0.50) ** 2.0) ** (1 / n) - 1
            d = np.maximum(d * 0.5, -q[..., 2])
            y = q[..., 1]
            seam = np.minimum(np.where(y > 0.10, np.abs(q[..., 0]), 9), np.abs(y - 0.10)) - 0.016
            return np.maximum(d, -np.maximum(seam, -d - 0.05))

        def tint(v):
            y = v[:, 1]
            return blend(srgb('DCE3F0'), srgb('5C8DF0'), step(0.09, 0.11, y) * step(-0.32, -0.28, v[:, 2]))
        clay(field, (-0.75, -1.1, -0.4), (0.75, 1.1, 0.3), step=0.014, tint=tint, rough=0.25, coat=0.6)
        cyl((-0.055, 0.50, 0.10), (0.055, 0.50, 0.10), 0.16, paint_mat('2B345E', rough=0.5))
        for i in range(12):
            t = 2 * math.pi * i / 12
            box((0, 0.50 + 0.162 * math.cos(t), 0.10 + 0.162 * math.sin(t)), (0.10, 0.02, 0.02), paint_mat('5A6690'), 0.004)
        pipe([(0, 0.92, -0.20), (0.0, 1.25, -0.24), (0.22, 1.55, -0.26), (0.62, 1.60, -0.26), (0.92, 1.36, -0.26)], 0.055, paint_mat('4A5578'))


@drawing(tilt=10)
def coin():
    """Une pièce d'un euro : or autour, argent au milieu."""
    with placed(rot=(0, 0, -20)):
        lathe([(0, -0.09), (1.0, -0.09), (1.0, 0.09), (0, 0.09)], gold(), (0, 0.0, 0), (0, 1, 0), r=0.03)
        for i in range(60):
            t = 2 * math.pi * i / 60
            box((1.0 * math.cos(t), 0, 1.0 * math.sin(t)), (0.03, 0.17, 0.05), gold(), 0.01, rot=(0, -math.degrees(t), 0))
        ring((0, -0.09, 0), 0.95, 0.045, gold(), axis=(0, 1, 0))
        cyl((0, -0.105, 0), (0, 0.0, 0), 0.68, metal('BCC6D8', 0.25))
        ring((0, -0.10, 0), 0.69, 0.025, gold(), axis=(0, 1, 0))
        for i in range(12):
            t = 2 * math.pi * i / 12
            flat(star_outline((0.82 * math.sin(t), 0.82 * math.cos(t)), 0.062, 0.027), 0.05, paint_mat('FFDB73', rough=0.3), (0, -0.10, 0), r=0.004)
        word('1', 1.05, metal('66728E', 0.35), (-0.20, -0.12, -0.01), t=0.05, r=0.012)
        word('€', 0.62, metal('66728E', 0.35), (0.24, -0.12, -0.02), t=0.05, r=0.01)


def jigsaw(c, s, tabs, hole=1.0):
    """Le contour d'une pièce de puzzle ; `tabs` : haut, droite, bas, gauche (1 bosse, -1 creux, 0 droit)."""
    pts = []
    for k, tab in enumerate(tabs):
        a = -math.pi / 2 * k
        rot = lambda x, z: (c[0] + (x * math.cos(a) - z * math.sin(a)) * s, c[1] + (x * math.sin(a) + z * math.cos(a)) * s)
        side = [(-0.5, 0.5)]
        if tab:
            r, z0 = 0.125, 0.5 + tab * 0.105
            ang = np.linspace(-0.72, math.pi + 0.72, 24)
            side += [(-r * math.cos(t) * hole, z0 + tab * r * math.sin(t) * hole) for t in ang]
        pts += [rot(x, z) for x, z in side]
    return pts


@drawing(tilt=8, floor=False)
def puzzle_piece():
    """Le puzzle presque fini, et la pièce qui manque."""
    with placed(rot=(0, -8, 0)):
        flat(jigsaw((0, 0), 1.0, (1, 1, -1, -1)), 0.22, BLUE, r=0.022)


@drawing(tilt=38, ground=(0, 0, 1.0, 1.0))
def meal():
    """Une grande assiette bien pleine, sa fourchette et son couteau."""
    lathe([(0, -0.06), (0.55, -0.06), (1.02, 0.08), (1.02, 0.12), (0.62, 0.0), (0, 0.0)], paint_mat('7FB2F0'), r=0.02)
    lathe([(0, 0.0), (0.60, 0.003), (0.66, 0.03)], paint_mat(WHITE), r=0.02)
    clay(lambda p: ellipsoid(p, (-0.22, 0.20, 0.12), (0.40, 0.27, 0.15)) - 0.02 * np.sin(p[..., 0] * 9) * np.sin(p[..., 1] * 8), (-0.8, -0.3, -0.1), (0.4, 0.7, 0.4), paint_mat('8A4A26', rough=0.35), step=0.02)
    for k in (-0.40, -0.24, -0.08):
        pipe([(k, 0.02, 0.215), (k + 0.10, 0.36, 0.23)], 0.016, matte('5A2C14'))
    rng = np.random.default_rng(2)
    for i in range(24):
        a, r = rng.uniform(0, 6.28), 0.24 * math.sqrt(rng.uniform(0, 1))
        orb((-0.14 + r * math.cos(a), -0.32 + 0.75 * r * math.sin(a), 0.07 + (0.10 if r < 0.13 else 0)), 0.068, paint_mat('4DB04A'))
    for i in range(11):
        a, r = rng.uniform(0, 6.28), 0.20 * math.sqrt(rng.uniform(0, 1))
        with placed((0.36 + r * math.cos(a), -0.02 + r * math.sin(a), 0.07 + 0.06 * (i % 3)), rot=(rng.uniform(-40, 40), rng.uniform(-40, 40), 0)):
            cyl((0, 0, -0.03), (0, 0, 0.03), 0.10, paint_mat('F98A24'))
    clay(lambda p: ellipsoid(p, (0.28, 0.42, 0.14), (0.27, 0.20, 0.17)) - 0.02 * np.sin(p[..., 0] * 14) * np.sin(p[..., 1] * 13), (-0.1, 0.1, -0.1), (0.7, 0.8, 0.45), matte('F9DE8C'), step=0.02)
    m = metal('A3AFC6', 0.2)
    with placed((-1.28, 0, 0.02)):
        pipe([(0, -0.85, 0), (0, -0.2, 0.03), (0, 0.30, 0)], [0.055, 0.035, 0.045], m)
        box((0, 0.38, 0), (0.26, 0.16, 0.04), m, 0.02)
        for x in (-0.10, -0.033, 0.033, 0.10):
            box((x, 0.60, 0), (0.036, 0.40, 0.035), m, 0.012)
    with placed((1.30, 0, 0.02)):
        pipe([(0, -0.85, 0), (0, -0.1, 0)], [0.06, 0.05], m)
        flat([(-0.06, -0.12), (0.06, -0.12), (0.11, 0.3), (0.08, 0.75), (-0.04, 0.88), (-0.06, 0.4)], 0.035, m, rot=(-90, 0, 0), r=0.01, corner=0.03)


@drawing(tilt=34)
def rope():
    """Une corde enroulée : trois brins qui tournent, et un bout qui dépasse."""
    path = []
    for i in range(3 * 40):
        t = 2 * math.pi * i / 40
        path.append((0.82 * math.cos(t), 0.70 * math.sin(t), -0.3 + 0.235 * i / 40))
    path += [(1.0, 0.1, 0.42), (1.18, -0.30, 0.28), (1.30, -0.70, -0.10), (1.10, -1.00, -0.28), (0.62, -1.10, -0.3)]
    line = np.array(smooth_line(path[::4] + path[-5:], 520))
    d = np.gradient(line, axis=0)
    d /= np.linalg.norm(d, axis=1, keepdims=True)
    side = np.cross(d, [0, 0, 1.0])
    side /= np.maximum(np.linalg.norm(side, axis=1, keepdims=True), 1e-6)
    up = np.cross(side, d)
    run = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(line, axis=0), axis=1))])
    for k, c in enumerate(('E9BE7F', 'DBA862', 'F2CD95')):
        a = run * 11 + 2 * math.pi * k / 3
        q = line + 0.062 * (np.cos(a)[:, None] * side + np.sin(a)[:, None] * up)
        pipe([tuple(x) for x in q], 0.068, matte(c), smooth=False)
    end = line[-1]
    ring(tuple(line[-14]), 0.10, 0.045, RED, axis=tuple(d[-14]))


@drawing(tilt=12)
def plant_pot():
    lathe([(0, -1.0), (0.46, -1.0), (0.62, -0.28), (0.72, -0.28), (0.72, -0.05), (0.60, -0.05), (0.60, -0.12), (0, -0.12)], matte('D9693A'), r=0.035)
    lathe([(0, -0.10), (0.60, -0.10)], matte('5B3B27'), r=0)
    greens = ['34AE5E', '27954C', '4CC073']
    for i, (turn, out, high, w) in enumerate(((180, 0.55, 1.05, 0.30), (128, 0.72, 0.78, 0.28), (-128, 0.72, 0.78, 0.28), (90, 0.95, 0.60, 0.27), (-90, 0.95, 0.60, 0.27), (52, 0.90, 0.42, 0.25), (-52, 0.90, 0.42, 0.25), (150, 0.18, 1.30, 0.24), (0, 0.62, 0.70, 0.27))):
        with placed((0, 0, -0.12), rot=(0, 0, turn)):
            line = [(0, 0, 0), (0, -0.16 * out, 0.42 * high), (0, -0.55 * out, 0.92 * high), (0, -1.0 * out, 1.05 * high)]
            shape = lambda u: 0.035 if u < 0.22 else 0.02 + w * math.sin(math.pi * ((u - 0.22) / 0.78) ** 0.8) ** 0.85
            ribbon(line, shape, paint_mat(greens[i % 3], rough=0.3), t=0.03, cup=0.35)
            pipe([(x, y, z + 0.018) for x, y, z in line], [0.03, 0.026, 0.018, 0.008], matte('1F7F41'))


def tumbler(full):
    # Vide, on voit au travers : seuls les bords et un reflet le dessinent.
    lathe([(0, -1.0), (0.50, -1.0), (0.70, 0.95), (0.655, 0.95), (0.47, -0.90), (0, -0.90)], glass('A9D8F8', *((0.22, 0.95) if full else (0.03, 0.62))), r=0.03)
    if not full:
        ring((0, 0, -0.96), 0.49, 0.035, glass('8CC6F0', 0.55, 1.0))
        for x, z, h in ((-0.38, 0.12, 1.05), (-0.22, 0.38, 0.42)):
            y = -math.sqrt((0.60 + 0.105 * z) ** 2 - x * x) - 0.01
            box((x, y, z), (0.07, 0.012, h), glow(WHITE, 0.95), 0.005, rot=(-6, -5, math.degrees(math.asin(x / 0.61))))
    ring((0, 0, 0.95), 0.678, 0.03, glass('8CC6F0', 0.7, 1.0))
    if full:
        lathe([(0, -0.88), (0.462, -0.88), (0.632, 0.72), (0, 0.72)], paint_mat('4FA6F5', rough=0.05, coat=1.0, sss=0.0), r=0.02)
        lathe([(0, 0.722), (0.63, 0.722)], paint_mat('8CCBFB', rough=0.05, coat=1.0), r=0)


@drawing(tilt=14, fine=True)
def glass_full():
    tumbler(True)


@drawing(tilt=14, fine=True)
def glass_empty():
    tumbler(False)


def doorway(is_open):
    """Une porte dans son mur : ouverte, on voit dehors."""
    wall = paint_mat('FBE7C8', rough=0.8, coat=0)
    for x in (-1.02, 1.02):
        box((x, 0.1, -0.06), (0.44, 0.26, 2.36), wall, 0.02)
    box((0, 0.1, 1.24), (2.48, 0.26, 0.23), wall, 0.02)
    w = paint_mat('B0713C', rough=0.45)
    for x in (-0.76, 0.76):
        box((x, -0.02, -0.11), (0.15, 0.36, 2.22), w, 0.02)
    box((0, -0.02, 1.08), (1.70, 0.36, 0.15), w, 0.02)
    box((0, -0.12, -1.24), (2.5, 0.75, 0.09), matte('C9CED9'), 0.03)
    if is_open:
        sky = sheet(1.5, 2.3, matte('A9DCFB'), (0, 0.24, -0.06), t=0)
        box((0, 0.20, -0.86), (1.5, 0.05, 0.75), matte('63BE63'), 0.02)
        orb((0.42, 0.20, 0.66), (0.20, 0.03, 0.20), glow('FFD23E', 1.1))
        orb((0.25, 0.19, -0.18), (0.27, 0.05, 0.30), matte('3FA45A'))
        box((0.25, 0.20, -0.52), (0.08, 0.04, 0.3), matte('8A5A33'), 0.01)
    with placed((-0.67, -0.03, -0.09), rot=(0, 0, -72 if is_open else 0)):
        with placed((0.67, 0, 0)):
            box((0, 0, 0), (1.34, 0.12, 2.2), RED, 0.025)
            for x in (-0.31, 0.31):
                for z, h in ((0.52, 0.80), (-0.54, 0.74)):
                    box((x, -0.065, z), (0.46, 0.05, h), paint_mat('D93A31'), 0.03)
                    box((x, -0.085, z), (0.34, 0.05, h - 0.12), RED, 0.03)
            for s in (-1, 1):
                orb((0.55, 0.13 * s, -0.04), 0.085, gold())
                cyl((0.55, 0.05 * s, -0.04), (0.55, 0.10 * s, -0.04), 0.10, gold())


@drawing(tilt=8, floor=False)
def door_open():
    doorway(True)


@drawing(tilt=8, floor=False)
def door_shut():
    doorway(False)


def bedside_lamp(on):
    lathe([(0, -1.0), (0.52, -1.0), (0.50, -0.88), (0.16, -0.80), (0.20, -0.55), (0.24, -0.35), (0.10, -0.10), (0.06, 0.25), (0, 0.25)], paint_mat(BLUE), r=0.06)
    shade = glow('FFC93A', 0.62) if on else matte('B9BED0')
    lathe([(0.80, 0.10), (0.48, 0.98), (0.46, 0.98), (0.78, 0.10)], shade, r=0)
    orb((0, 0, 0.42), 0.20, glow('FFF3B8', 1.6) if on else glass('DDE3EE', 0.4, 0.95))
    for z, r in ((0.10, 0.79), (0.98, 0.47)):
        ring((0, 0, z), r, 0.028, glow('FFB21E', 0.6) if on else matte('8F96AE'))
    if on:
        for a in (-62, -31, 0, 31, 62):
            x, z = math.sin(math.radians(a)), math.cos(math.radians(a))
            pipe([(1.02 * x, 0, 0.42 + 0.86 * z), (1.30 * x, 0, 0.42 + 1.12 * z)], 0.045, glow('FFC02B', 0.9))


@drawing(tilt=8, halo=(0.5, 0.40, 0.52, 'FFE27A'), ground=(0, 0, 0.5, 0.5))
def lamp_on():
    bedside_lamp(True)


@drawing(tilt=8, ground=(0, 0, 0.5, 0.5))
def lamp_off():
    bedside_lamp(False)
    # La même place que la lampe allumée : seul l'éclairage change.
    for x in (-1.15, 1.15):
        o = orb((x, 0, 0.9), 0.001, WHITE)
    orb((0, 0, 1.55), 0.001, WHITE)


# ---- Suite : vêtements, temps, autrefois ----

def poly_distance(x, z, pts):
    """Distance signée à un polygone (négative dedans)."""
    pts = np.array(pts, float)
    best, inside = None, np.zeros(x.shape, bool)
    for a, b in zip(pts, np.roll(pts, -1, 0)):
        e = b - a
        px, pz = x - a[0], z - a[1]
        t = np.clip((px * e[0] + pz * e[1]) / (e @ e), 0, 1)
        d = np.hypot(px - t * e[0], pz - t * e[1])
        best = d if best is None else np.minimum(best, d)
        cross = ((a[1] > z) != (b[1] > z)) & (x < (b[0] - a[0]) * (z - a[1]) / (b[1] - a[1] + 1e-12) + a[0])
        inside ^= cross
    return np.where(inside, -best, best)


def tshirt(dirty):
    half = [(0.0, 0.86), (0.30, 0.98), (0.62, 0.90), (1.22, 0.42), (0.98, 0.06), (0.66, 0.24), (0.68, -0.40), (0.70, -1.0), (0.0, -1.03)]
    pts = half + [(-x, z) for x, z in half[-2:0:-1]]
    spots = [((-0.18, 0.18), 0.30), ((0.36, -0.55), 0.24), ((-0.50, -0.70), 0.15), ((0.42, 0.42), 0.12), ((-0.02, -0.36), 0.09), ((0.95, 0.38), 0.12), ((-0.86, 0.36), 0.10), ((0.10, -0.86), 0.08)]

    def blot(x, z):
        d = np.full(x.shape, 9.0)
        for i, ((a, b), r) in enumerate(spots):
            t = np.arctan2(z - b, x - a)
            d = np.minimum(d, np.hypot(x - a, z - b) - r * (1 + 0.13 * np.sin(t * 2 + i * 2) + 0.10 * np.sin(t * 3 + i) + 0.06 * np.sin(t * 7 + 3 * i)))
        return d

    def field(p):
        x, y, z = p[..., 0], p[..., 1], p[..., 2]
        d = poly_distance(x, z, pts) + 0.03
        neck = np.hypot(x / 1.15, (z - 0.98) / 0.9) - 0.26
        d = np.maximum(d, -neck)
        thick = 0.05 + 0.30 * np.sqrt(np.clip(-d, 0, 0.35))
        # Quelques plis, à la taille et sous les bras.
        fold = 0.018 * np.sin(x * 9 + z * 5) * np.sin(z * 4 + 1) * np.clip(-d / 0.2, 0, 1)
        out = np.maximum(d, np.abs(y) - thick - fold)
        if dirty:
            out = out - 0.035 * step(0.03, -0.05, blot(x, z)) * (y < 0)
        return out * 0.7

    def tint(v):
        x, z = v[:, 0], v[:, 2]
        base, line = (srgb('CFC9B8'), srgb('6F86AE')) if dirty else (srgb('FFFFFF'), srgb('3E78E6'))
        c = blend(base, line, ((np.abs(((z + 0.98) % 0.36) - 0.18) < 0.085) & (np.abs(x) < 0.72) & (z < 0.28)).astype(float))
        if dirty:
            mud = (step(0.03, 0.0, blot(x, z)) * (v[:, 1] < 0.02))[:, None]
            c = c * (1 - mud) + np.array(srgb('7A4A26')[:3]) * mud
        return c
    clay(field, (-1.35, -0.42, -1.15), (1.35, 0.42, 1.1), step=0.02, tint=tint, rough=0.85, coat=0.0)
    pipe([(-0.31, 0, 0.96), (-0.26, -0.10, 0.82), (0, -0.17, 0.715), (0.26, -0.10, 0.82), (0.31, 0, 0.96)], 0.055, matte('6F86AE' if dirty else BLUE))
    if not dirty:
        for x, z, s in ((-1.05, -0.35, 0.20), (1.02, -0.50, 0.24), (1.18, -0.05, 0.13)):
            flat(star_outline((x, z), s, s * 0.32, 4), 0.06, glow('FFC93A', 0.9), r=0.01)


@drawing(tilt=6, floor=False)
def shirt_clean():
    tshirt(False)


@drawing(tilt=6, floor=False)
def shirt_dirty():
    tshirt(True)


@drawing(tilt=12, fine=True)
def hourglass():
    w = wood('E3A766', 'BE7B42', along='X')
    for z in (-1.0, 1.0):
        lathe([(0, -0.09), (0.72, -0.09), (0.72, 0.09), (0, 0.09)], w, (0, 0, z), r=0.05)
    for i in range(3):
        t = 2 * math.pi * (i + 0.25) / 3
        pipe([(0.60 * math.cos(t), 0.60 * math.sin(t), z) for z in (-0.95, 0.95)], 0.05, wood('D3945A', 'A9683A'), caps=False)
    prof = [(0.44, -0.91), (0.50, -0.70), (0.46, -0.42), (0.20, -0.14), (0.055, 0.0), (0.20, 0.14), (0.46, 0.42), (0.50, 0.70), (0.44, 0.91)]
    lathe([tuple(p) for p in smooth_line(prof, 60)], glass('A9D8F8', 0.15, 0.95), r=0)
    sand = matte('F2B33D')
    lathe([(0, -0.90), (0.42, -0.90), (0.47, -0.70), (0.44, -0.58), (0.0, -0.24)], sand, r=0.04)
    lathe([(0, 0.03), (0.04, 0.05), (0.17, 0.15), (0.36, 0.34), (0.40, 0.42), (0, 0.33)], sand, r=0.03)
    cyl((0, 0, -0.5), (0, 0, 0.1), 0.018, sand, bevel=0)


def dial(r, hour, minute, numbers=True, y=0.0, hand=NIGHT):
    """Un cadran face à nous, ses nombres et ses aiguilles."""
    cyl((0, y, 0), (0, y + 0.05, 0), r, paint_mat(WHITE, rough=0.5), bevel=0.01)
    for i in range(12):
        t = math.radians(30 * i)
        x, z = math.sin(t), math.cos(t)
        if numbers:
            word(str(i or 12), 0.27 * r, matte(NIGHT), (0.76 * r * x, y - 0.01, 0.76 * r * z), t=0.012, r=0.002)
        else:
            box((0.80 * r * x, y - 0.005, 0.80 * r * z), (0.05 * r, 0.02, (0.20 if i % 3 == 0 else 0.11) * r), matte(NIGHT), 0.004, rot=(0, 30 * i, 0))
    for turn, long, wide, c, up in ((30 * hour + minute / 2, 0.44, 0.10, RED, 0.035), (6 * minute, 0.64, 0.075, hand, 0.055)):
        with placed((0, y - up, 0), rot=(0, turn, 0)):
            pipe([(0, 0, -0.06 * r), (0, 0, long * r)], 0.5 * wide * r, paint_mat(c), n=10)
    cyl((0, y - 0.10, 0), (0, y, 0), 0.085 * r, paint_mat(hand))


@drawing(tilt=8, floor=False)
def watch():
    """Une montre, bracelet ouvert."""
    with placed(rot=(0, 14, 0)):
        for s in (-1, 1):
            flat([(-0.27, 0.45 * s), (0.27, 0.45 * s), (0.21, 1.50 * s), (0.12, 1.62 * s), (-0.12, 1.62 * s), (-0.21, 1.50 * s)], 0.10, RED, (0, 0.06, 0), r=0.04, corner=0.06)
            for z in ((0.85, 1.05, 1.25, 1.42) if s < 0 else ()):
                cyl((0, -0.01, s * z), (0, 0.02, s * z), 0.035, matte('8E1F1B'), bevel=0)
        with placed((0, -0.01, 1.60)):
            pipe([(-0.24, 0, -0.12), (0.24, 0, -0.12), (0.24, 0, 0.12), (-0.24, 0, 0.12)], 0.045, metal(), closed=True, smooth=False)
            pipe([(0, -0.03, -0.12), (0, -0.05, 0.14)], 0.03, metal(), n=10)
        box((0, 0.02, -0.98), (0.50, 0.17, 0.10), RED, 0.04)
        lathe([(0, 0.10), (0.66, 0.10), (0.72, 0.0), (0.68, -0.14), (0.60, -0.16)], metal('94A1BA', 0.25), (0, 0, 0), (0, 1, 0), r=0.04)
        cyl((0.70, 0, 0), (0.84, 0, 0), 0.085, metal('94A1BA', 0.25))
        dial(0.61, 10, 0, y=-0.10)


@drawing(tilt=8)
def alarm_clock():
    lathe([(0, 0.34), (0.80, 0.34), (0.95, 0.18), (0.95, -0.18), (0.86, -0.24), (0.80, -0.20)], RED, (0, 0, 0), (0, 1, 0), r=0.06)
    dial(0.82, 7, 0, y=-0.17)
    for s in (-1, 1):
        with placed((0.60 * s, 0, 0.92), rot=(0, 34 * s, 0)):
            lathe([(0, 0.30), (0.18, 0.27), (0.36, 0.12), (0.41, -0.04), (0.38, -0.05), (0, -0.02)], gold(), r=0.06)
            orb((0, 0, 0.32), 0.055, RED)
            cyl((0, 0, -0.16), (0, 0, 0.0), 0.05, metal())
        pipe([(0.55 * s, 0, -0.70), (0.80 * s, 0, -1.10)], [0.085, 0.06], RED)
        # Il sonne !
        for k, r in ((0, 0.62), (1, 0.80)):
            t = [math.radians(a) for a in (28, 45, 62)]
            pipe([(s * (0.60 + r * math.cos(a)), 0, 0.92 + r * math.sin(a)) for a in t], 0.035, paint_mat(YELLOW))
    cyl((0, 0, 0.92), (0, 0, 1.22), 0.04, metal())
    box((0, 0, 1.25), (0.32, 0.14, 0.12), metal(STEEL_DARK), 0.05)
    pipe([(-0.20, 0, 1.36), (-0.12, 0, 1.52), (0.12, 0, 1.52), (0.20, 0, 1.36)], 0.045, RED)


def spoked(c, r, m, hub, n=10, w=0.055):
    ring(c, r, w, m, axis=(0, 1, 0))
    for i in range(n):
        t = 2 * math.pi * i / n
        pipe([c, (c[0] + r * math.cos(t), c[1], c[2] + r * math.sin(t))], w * 0.5, m, n=10, caps=False)
    cyl((c[0], c[1] - 0.09, c[2]), (c[0], c[1] + 0.09, c[2]), r * 0.17, hub)


@drawing(tilt=8)
def carriage():
    """Un carrosse de conte : tout rond, doré, avec sa couronne et ses grandes roues."""
    body = paint_mat('F9C22F', rough=0.25, coat=0.7)
    trim = paint_mat('B0379A', rough=0.3)
    clay(lambda p: np.maximum(ellipsoid(p, (0, 0, 0.12), (1.0, 0.62, 0.80)), -0.52 - p[..., 2]), (-1.1, -0.75, -0.7), (1.1, 0.75, 1.0), body, step=0.022)
    for t in (-0.62, 0.62):
        pipe([(t * k, -math.sqrt(max(0, 1 - (t * k) ** 2 - ((z - 0.12) / 0.8) ** 2)) * 0.62 - 0.005, z) for z, k in ((-0.45, 0.92), (-0.2, 1.0), (0.12, 1.04), (0.45, 0.92), (0.72, 0.62), (0.88, 0.3))], 0.035, trim)
    flat([(-0.27, -0.46), (0.27, -0.46), (0.27, 0.50), (0.14, 0.66), (-0.14, 0.66), (-0.27, 0.50)], 0.10, paint_mat('B0379A', rough=0.3), (0, -0.60, 0), r=0.03, corner=0.06)
    for x, w in ((0, 0.34), (-0.76, 0.24), (0.76, 0.24)):
        with placed((x, -0.655 if x == 0 else -0.40, 0.32), rot=(0, 0, 46 * (1 if x > 0 else -1) if x else 0)):
            flat([(-w / 2, -0.17), (w / 2, -0.17), (w / 2, 0.14), (0, 0.24), (-w / 2, 0.14)], 0.05, paint_mat('AEE0FF', rough=0.08, coat=1.0), r=0.015, corner=0.03)
    orb((0.18, -0.66, -0.02), 0.04, gold())
    lathe([(0, 0), (0.30, 0), (0.34, 0.12), (0, 0.12)], gold(), (0, 0, 0.86), r=0.03)
    for i in range(7):
        t = 2 * math.pi * i / 7 - math.pi / 2
        x, y = 0.30 * math.cos(t), 0.30 * math.sin(t)
        lathe([(0.075, 0), (0, 0.24)], gold(), (x, y, 0.96), r=0)
        orb((x, y, 1.22), 0.055, paint_mat([RED, BLUE, GREEN][i % 3]))
    pipe([(-1.05, 0, -0.50), (-0.5, 0, -0.62), (0.5, 0, -0.62), (1.05, 0, -0.50)], 0.06, trim)
    pipe([(1.0, 0, -0.55), (1.45, 0, -0.60)], 0.045, trim)
    for x, r in ((-0.78, 0.46), (0.80, 0.38)):
        for y in (-0.55, 0.55):
            spoked((x, y, -1.15 + r), r, trim, gold())
    for s in (-1, 1):
        pipe([(0.98 * s, -0.10, 0.10), (1.18 * s, -0.10, 0.16), (1.18 * s, -0.10, 0.28)], 0.025, gold())
        orb((1.18 * s, -0.10, 0.38), (0.085, 0.085, 0.11), glow('FFE07A', 1.0))


@drawing(tilt=18)
def old_phone():
    """Le téléphone à cadran de papi et mamie."""
    m = paint_mat('2D3654', rough=0.18, coat=1.0)
    def body(p):
        x, y, z = p[..., 0], p[..., 1], p[..., 2]
        k = np.clip((z + 0.8) / 1.1, 0, 1)
        q = np.stack([np.abs(x) - (0.95 - 0.40 * k), np.abs(y - 0.25 * k) - (0.70 - 0.42 * k)], -1) + 0.2
        d = np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - 0.2
        return np.maximum(d, np.abs(z + 0.25) - 0.55) * 0.8 - 0.05
    clay(body, (-1.2, -1.0, -1.0), (1.2, 1.1, 0.5), m, step=0.024)
    for s in (-1, 1):
        box((0.36 * s, 0.25, 0.42), (0.12, 0.34, 0.26), m, 0.04)
    pipe([(-0.80, 0.25, 0.58), (-0.40, 0.25, 0.70), (0.40, 0.25, 0.70), (0.80, 0.25, 0.58)], [0.14, 0.12, 0.12, 0.14], m)
    for s in (-1, 1):
        lathe([(0, 0), (0.24, 0), (0.27, 0.12), (0.17, 0.28), (0, 0.30)], m, (0.86 * s, 0.25, 0.32), r=0.05)
    # Le cadran, posé sur la pente.
    with placed((0, -0.50, -0.16), rot=(-24, 0, 0)):
        cyl((0, 0.05, 0), (0, -0.04, 0), 0.46, paint_mat(WHITE))
        for i in range(10):
            t = math.radians(60 + 30 * i)
            x, z = 0.33 * math.cos(t), 0.33 * math.sin(t)
            word(str((i + 1) % 10), 0.15, matte(NIGHT), (x, -0.045, z), t=0.008, r=0.001)
            ring((x, -0.06, z), 0.085, 0.018, metal(), axis=(0, 1, 0))
        ring((0, -0.05, 0), 0.45, 0.03, metal(), axis=(0, 1, 0))
        cyl((0, -0.02, 0), (0, -0.075, 0), 0.17, paint_mat(YELLOW))
    t = np.linspace(0, 1, 160)
    pipe([(-0.95 - 0.28 * math.sin(math.pi * k) + 0.055 * math.cos(110 * k), 0.10 - 0.4 * k + 0.055 * math.sin(110 * k), 0.42 - 1.12 * k + 0.10 * (k * k)) for k in t], 0.024, m, smooth=False)


def screen(path, lines):
    im = Image.new('RGB', (540, 1040), lines['fond'])
    lines['trace'](ImageDraw.Draw(im), im)
    im.save(path)
    return path


def handset(draw_screen, back='2B345E'):
    path = scrap('ecran')
    draw_screen(path)
    flat([(-0.58, -1.08), (0.58, -1.08), (0.58, 1.08), (-0.58, 1.08)], 0.16, back, r=0.05, corner=0.14)
    sheet(1.02, 1.96, picture(path, rough=0.15, coat=0.6), (0, -0.088, 0), t=0)
    box((0, -0.092, 0.93), (0.22, 0.01, 0.03), matte('10152B'), 0.004)


@drawing(tilt=8, floor=False)
def smartphone():
    def trace(path):
        im = Image.new('RGB', (540, 1040), '#8FD0FB')
        d = ImageDraw.Draw(im)
        d.ellipse((-200, 640, 460, 1300), fill='#6CC46C')
        d.ellipse((220, 700, 900, 1400), fill='#4FAE5C')
        d.ellipse((380, 60, 480, 160), fill='#FFD54A')
        for i, c in enumerate(('#F0483E', '#FFC02B', '#2FAE68', '#3E78E6', '#8A55CC', '#F68B2C', '#FF8FB1', '#FFFFFF', '#2B345E')):
            x, y = 48 + 156 * (i % 3), 210 + 170 * (i // 3)
            d.rounded_rectangle((x, y, x + 128, y + 128), 30, fill=c)
            if i % 3 == 0:
                d.ellipse((x + 36, y + 36, x + 92, y + 92), fill='white')
            elif i % 3 == 1:
                d.polygon([(x + 44, y + 34), (x + 96, y + 64), (x + 44, y + 94)], fill='white' if i != 7 else '#F0483E')
            else:
                d.rounded_rectangle((x + 34, y + 40, x + 94, y + 88), 10, fill='white')
        im.save(path)
    with placed(rot=(0, 0, -16)):
        handset(trace)


@drawing(tilt=8, floor=False)
def emergency_call():
    """Le 112 à l'écran, et le bouton vert pour appeler."""
    from PIL import ImageFont
    def trace(path):
        im = Image.new('RGB', (540, 1040), '#FFFFFF')
        d = ImageDraw.Draw(im)
        f = ImageFont.truetype(FONT, 300)
        try:
            f.set_variation_by_axes([800])
        except Exception:
            pass
        d.text((270, 300), '112', font=f, fill='#E53935', anchor='mm')
        d.ellipse((130, 570, 410, 850), fill='#27A862')
        # Le combiné : un arc épais et deux bouts.
        layer = Image.new('RGBA', (280, 280), (0, 0, 0, 0))
        e = ImageDraw.Draw(layer)
        e.arc((40, -10, 240, 190), 25, 155, fill='white', width=40)
        e.rounded_rectangle((32, 104, 96, 164), 18, fill='white')
        e.rounded_rectangle((184, 104, 248, 164), 18, fill='white')
        im.paste(layer.rotate(-45 + 90, center=(140, 140)), (130, 570), layer.rotate(-45 + 90, center=(140, 140)))
        im.save(path)
    with placed(rot=(0, 0, -16)):
        handset(trace)


@drawing(tilt=10, fine=True, halo=(0.46, 0.36, 0.46, 'FFE27A'))
def oil_lamp():
    """La lampe à huile de l'ancien temps : un réservoir de laiton, une mèche, un verre."""
    b = paint_mat('D79A3A', rough=0.22, coat=0.6, metal=0.5)
    lathe([(0, -1.15), (0.55, -1.15), (0.50, -1.02), (0.22, -0.92), (0.22, -0.84), (0.60, -0.62), (0.62, -0.42), (0.30, -0.22), (0.24, -0.12), (0.34, -0.08), (0.34, 0.02), (0, 0.02)], b, r=0.05)
    pipe([(0.55, 0, -0.42), (0.95, 0, -0.32), (0.98, 0, -0.68), (0.55, 0, -0.66)], 0.055, b)
    cyl((-0.34, 0, -0.03), (-0.50, 0, -0.03), 0.075, b)
    lathe([tuple(p) for p in smooth_line([(0.30, 0.02), (0.44, 0.30), (0.40, 0.58), (0.25, 0.86), (0.22, 1.22)], 40)], glass('CDE8FA', 0.16, 0.95), r=0)
    ring((0, 0, 1.22), 0.22, 0.022, glass('A9D8F8', 0.7, 1.0))
    flame((0, 0, 0.06), 0.62)


@drawing(tilt=10)
def quill():
    """Une plume d'oie qui sort de son encrier."""
    lathe([(0, -1.0), (0.46, -1.0), (0.50, -0.90), (0.50, -0.50), (0.44, -0.40), (0.24, -0.34), (0.24, -0.20), (0.30, -0.18), (0.30, -0.10), (0.20, -0.10), (0.20, -0.30)], paint_mat('2B3C86', rough=0.08, coat=1.0), (-0.45, 0, 0), r=0.05)
    lathe([(0, -0.30), (0.20, -0.30)], paint_mat('141B3E', rough=0.05, coat=1.0), (-0.45, 0, 0.06), r=0)
    flat(disc_outline((0, 0), 0.26, r2=0.17), 0.02, matte(CREAM), (-0.45, -0.50, -0.70), r=0.005)
    stem = [(-0.40, 0, -0.30), (-0.10, 0, 0.25), (0.35, 0, 0.90), (0.95, 0, 1.45)]
    pipe(stem, [0.028, 0.032, 0.026, 0.01], matte('F3E6C8'))
    line = smooth_line(stem, 90)
    for side in (-1, 1):
        for i in range(16, len(line) - 1):
            p, q = line[i], line[min(i + 1, len(line) - 1)]
            d = (q - p) / np.linalg.norm(q - p)
            k = (i - 16) / (len(line) - 17)
            w = 0.36 * math.sin(math.pi * min(1, 0.10 + 0.90 * k) ** 0.75) + 0.02
            if side > 0 and 0.42 < k < 0.47:
                w *= 0.35
            n = np.array([d[2], 0, -d[0]]) * side
            tip = p + (d * 0.75 + n * 0.85) * w
            mid = p + (d * 0.25 + n * 0.55) * w
            pipe([tuple(p), tuple(mid + [0, -0.02, 0]), tuple(tip)], [0.020, 0.024, 0.008], matte('6FA8F5' if i % 5 else '4F86E0'), n=10, caps=False)


@drawing(tilt=16)
def castle():
    """Un château fort : quatre tours crénelées, le pont-levis, les douves."""
    stone, dark = matte('BFC6D6'), matte('97A1B8')
    lathe([(0, 0), (1.75, 0), (1.75, 0.06), (0, 0.06)], paint_mat('63B4F6', rough=0.12, coat=0.9), (0, 0, -1.02), r=0.02)
    lathe([(0, 0.02), (1.48, 0.02), (1.36, 0.16), (0, 0.16)], matte('7CC86E'), (0, 0, -1.02), r=0.04)

    def merlons(points, s, m=stone):
        for x, y, z in points:
            box((x, y, z), s, m, 0.015)

    def tower(x, y, r, top):
        cyl((x, y, -0.95), (x, y, top), r, stone, bevel=0.01)
        lathe([(0, 0), (r + 0.06, 0), (r + 0.06, 0.14), (0, 0.14)], stone, (x, y, top - 0.06), r=0.015)
        for i in range(8):
            t = 2 * math.pi * (i + 0.5) / 8
            box((x + r * math.cos(t), y + r * math.sin(t), top + 0.16), (0.12, 0.17, 0.18), stone, 0.015, rot=(0, 0, math.degrees(t)))
        rng = np.random.default_rng(int(x * 10 + 50))
        for i in range(9):
            t, z = rng.uniform(-2.6, -0.5), rng.uniform(-0.7, top - 0.25)
            box((x + r * math.cos(t), y + r * math.sin(t), z), (0.03, 0.17, 0.08), dark, 0.01, rot=(0, 0, math.degrees(t)))
        flat([(-0.05, -0.12), (0.05, -0.12), (0.05, 0.08), (0, 0.15), (-0.05, 0.08)], 0.04, matte('3A4263'), (x, y - r - 0.005, top - 0.38), r=0.005)
    for x, y, top in ((-0.92, 0.55, 0.55), (0.92, 0.55, 0.55)):
        tower(x, y, 0.27, top)
    box((0, 0.45, -0.20), (0.92, 0.72, 1.5), stone, 0.02)
    merlons([(x, 0.10, 0.62) for x in (-0.38, -0.13, 0.13, 0.38)], (0.15, 0.12, 0.20))
    box((0, -0.42, -0.52), (1.7, 0.20, 0.86), stone, 0.02)
    merlons([(x, -0.42, -0.02) for x in (-0.55, -0.28, 0, 0.28, 0.55)], (0.15, 0.18, 0.18))
    for x in (-0.92, 0.92):
        tower(x, -0.42, 0.31, 0.22)
    arch = [(-0.26, -0.95), (0.26, -0.95), (0.26, -0.55)] + [(0.26 * math.cos(t), -0.55 + 0.26 * math.sin(t)) for t in np.linspace(0, math.pi, 14)] + [(-0.26, -0.55)]
    flat([(x * 1.22, -0.95 + (z + 0.95) * 1.12) for x, z in arch], 0.06, dark, (0, -0.52, 0), r=0.01)
    flat(arch, 0.06, matte('7A4A26'), (0, -0.545, 0), r=0.01)
    for x in (-0.16, 0, 0.16):
        pipe([(x, -0.59, -0.92), (x, -0.59, -0.34 if x == 0 else -0.42)], 0.016, matte('3A4263'), n=10)
    box((0, -1.05, -0.92), (0.52, 1.0, 0.05), wood('C98C50', '9A6233', along='Y'), 0.01)
    for x, y, z, c in ((-0.92, -0.42, 0.40, RED), (0.92, -0.42, 0.40, RED), (0, 0.45, 0.62, BLUE)):
        cyl((x, y, z), (x, y, z + 0.62), 0.018, matte('8A5A33'), bevel=0)
        flat([(0.0, 0.62), (0.40, 0.48), (0.0, 0.34)], 0.03, paint_mat(c), (x + 0.01, y, z), r=0.008)


@drawing(tilt=12)
def cup():
    """Un gobelet en plastique, posé à l'envers : on peut cacher des billes dessous."""
    m = paint_mat('3E8BEF', rough=0.3, coat=0.7)
    lathe([(0, 0.98), (0.62, 0.98), (0.66, 0.90), (0.90, -0.80), (0.98, -0.84), (0.98, -0.98), (0.88, -0.98), (0.88, -0.90), (0, -0.90)], m, r=0.04)
    # Deux cannelures et le fond, en creux, comme sur un vrai gobelet.
    for z in (0.30, 0.12):
        ring((0, 0, z), 0.755 - (z - 0.12) * 0.14, 0.026, paint_mat('6BB0FA', rough=0.3, coat=0.7))
    ring((0, 0, 0.985), 0.50, 0.03, paint_mat('2F74D0', rough=0.35))

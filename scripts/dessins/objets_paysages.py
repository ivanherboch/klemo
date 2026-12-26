"""Les quatre paysages : la mer, la montagne, la campagne et la ville."""
from objets import *
from objets_suites import VIEW, puff, sun, meadow, tree, cottage, rubber_duck, blossom
from objets_ville import win


@drawing(sky=('7CC4F5', 'DDF1FD'), halo=(0.80, 0.19, 0.26, 'FFE58A'), **VIEW)
def land_sea():
    """La mer : les vagues, un voilier, la plage et son étoile de mer."""
    sun((1.02, 5, 0.72), 0.36), puff((-0.95, 5, 0.85), 0.32)
    def water(p):
        z = 0.05 * np.sin(p[..., 1] * 5.2 + 0.7 * np.sin(p[..., 0] * 2.1)) * np.clip((3.6 - p[..., 1]) / 3, 0.15, 1)
        return (p[..., 2] + 0.50 - z) * 0.8
    clay(water, (-3.2, -1.2, -0.75), (3.2, 4.6, -0.35), paint_mat('2F93E6', rough=0.12, coat=1.0), step=0.05)
    for x, y, k in ((-1.15, 0.4, 1), (0.95, 0.9, 0.8), (0.10, -0.3, 1.1), (-0.5, 1.7, 0.7), (1.35, -0.2, 0.8)):
        pipe([(x - 0.26 * k, y, -0.47), (x - 0.13 * k, y, -0.40), (x, y, -0.47), (x + 0.13 * k, y, -0.40), (x + 0.26 * k, y, -0.47)], 0.026, matte('EAF6FF'), n=30)
    # La plage, devant.
    clay(lambda p: ellipsoid(p, (0.6, -1.7, -1.15), (3.9, 1.35, 0.62)), (-3.4, -3.0, -1.8), (4.4, -0.2, -0.4), matte('F6D99A'), step=0.05)
    pipe([(-2.2, -0.98, -0.70), (-0.9, -0.58, -0.545), (0.6, -0.42, -0.51), (2.2, -0.62, -0.55)], 0.055, matte('FFFFFF'))
    with placed((-0.35, 0.9, -0.30), rot=(0, 0, 0), scale=1.0):
        boat = lambda p: np.maximum(ellipsoid(p, (0, 0, 0.12), (0.66, 0.24, 0.40)), p[..., 2] - 0.10)
        clay(boat, (-0.8, -0.35, -0.4), (0.8, 0.35, 0.2), paint_mat(RED), step=0.022)
        box((0, 0, 0.11), (1.16, 0.34, 0.05), wood('E9B87C', 'C98C50', along='X'), 0.02)
        cyl((-0.05, 0, 0.1), (-0.05, 0, 1.22), 0.03, wood('D9A05E', '9A6233'))
        flat([(0.0, 0.20), (0.62, 0.20), (0.0, 1.16)], 0.03, matte('FFFFFF'), (0, 0, 0), r=0.008, corner=0.04)
        flat([(-0.11, 0.20), (-0.52, 0.20), (-0.11, 0.98)], 0.03, matte('FFD23E'), (0, 0, 0), r=0.008, corner=0.04)
        flat([(0, 0), (0.24, -0.07), (0, -0.14)], 0.02, matte(RED), (-0.03, 0, 1.24), r=0.003)
    with placed((0.62, -1.55, -0.50), rot=(-58, 10, 0)):
        flat(star_outline((0, 0), 0.21, 0.10, 5, 8), 0.09, paint_mat('F2785C', rough=0.5), r=0.035)
    for x, y, c in ((-0.32, -1.55, 'FFD5E2'), (-0.05, -1.75, 'FFFFFF')):
        orb((x, y, -0.55), (0.085, 0.06, 0.05), paint_mat(c, rough=0.3))
    with placed((1.12, -2.05, -0.60), scale=0.62):
        lathe([(0, 0), (0.17, 0), (0.24, 0.40), (0.20, 0.40), (0.16, 0.05), (0, 0.05)], paint_mat(BLUE), r=0.02)
        pipe([(-0.22, 0, 0.38), (0, 0, 0.62), (0.22, 0, 0.38)], 0.022, paint_mat(YELLOW))


@drawing(sky=('7CC4F5', 'E3F3FD'), **VIEW)
def land_mountain():
    """La montagne : des sommets enneigés, une forêt de sapins."""
    puff((1.05, 6, 1.0), 0.24)
    def peaks(p):
        d = None
        for x, y, h, w in ((-0.55, 3.4, 2.35, 1.45), (0.95, 4.2, 1.95, 1.35), (-1.75, 4.2, 1.45, 1.1)):
            q = np.maximum(np.abs(p[..., 0] - x) * 0.92 + 0.34 * np.abs(p[..., 1] - y), np.abs(p[..., 1] - y) * 0.9 + 0.3 * np.abs(p[..., 0] - x))
            q = q + 0.07 * np.sin(p[..., 2] * 5 + p[..., 0] * 6) + 0.05 * np.sin(p[..., 0] * 11 - p[..., 2] * 7)
            e = (q / w + (p[..., 2] + 1.0) / h - 1) * 0.55
            d = e if d is None else np.minimum(d, e)
        return d
    def tint(v):
        line = 0.42 + 0.14 * np.sin(v[:, 0] * 9) + 0.07 * np.sin(v[:, 0] * 21)
        return blend(srgb('8093B5'), srgb('FFFFFF'), step(line - 0.03, line + 0.03, v[:, 2]))
    clay(peaks, (-2.9, 1.8, -1.0), (2.6, 5.8, 1.5), step=0.045, tint=tint, rough=0.8, coat=0)
    meadow('6CC07A', '58AD6C')
    for x, y, k in ((-1.30, 0.6, 0.95), (-0.82, -0.2, 1.10), (1.25, 0.5, 1.0), (0.78, -0.35, 1.12), (-1.42, -0.5, 1.2), (1.45, -0.55, 0.95), (0.30, 0.7, 0.7)):
        cyl((x, y, -1.05), (x, y, -0.75), 0.06 * k, matte('8A5A33'))
        for i in range(3):
            lathe([(0.36 * k * (1 - 0.24 * i), 0), (0.30 * k * (1 - 0.24 * i), 0.02), (0, 0.50 * k)], matte('2F8F58' if i % 2 else '37A065'), (x, y, -0.84 + 0.29 * k * i), r=0.01)


@drawing(sky=('7CC4F5', 'DDF1FD'), halo=(0.17, 0.17, 0.24, 'FFE58A'), **VIEW)
def land_country():
    """La campagne : la ferme, l'arbre, les champs en sillons, une botte de paille."""
    sun((-1.10, 4, 0.84), 0.32), puff((0.85, 4, 0.92), 0.30)
    meadow(), cottage((0.50, 1.3, -1.0), 0.92), tree((-0.80, 1.0, -1.0), 0.80)
    box((0, -1.4, -0.985), (5, 2.3, 0.06), matte('E9BE4C'), 0.02)
    for i in range(-7, 8):
        pipe([(i * 0.42, -2.55, -0.95), (i * 0.34, -1.4, -0.95), (i * 0.28, -0.28, -0.95)], 0.075, matte('F6D670'), n=12)
    with placed((1.06, -0.72, -0.62), rot=(0, 0, 18)):
        cyl((0, -0.24, 0), (0, 0.24, 0), 0.31, matte('EEC050'))
        for r in (0.24, 0.16, 0.08):
            ring((0, -0.245, 0), r, 0.018, matte('C9922C'), axis=(0, 1, 0))
    for k in range(6):
        x = -1.75 + 0.42 * k
        if x < 0.4:
            box((x, 0.0, -0.76), (0.08, 0.05, 0.42), wood('E3B27A', 'B87B3F'), 0.012)
    for z in (-0.68, -0.84):
        box((-0.72, 0.0, z), (2.2, 0.04, 0.06), wood('E3B27A', 'B87B3F', along='X'), 0.012)


@drawing(sky=('7CC4F5', 'E3F3FD'), **VIEW)
def land_city():
    """La ville : des immeubles, la rue, une voiture et un feu."""
    puff((1.15, 5, 0.95), 0.22), puff((-1.18, 5, 0.75), 0.24)
    box((0, 0.6, -1.06), (6, 2.6, 0.14), matte('CFD6E4'), 0.02)
    box((0, -1.45, -1.09), (6, 1.7, 0.12), matte('5F6883'), 0.02)
    for i in range(-3, 4):
        box((i * 0.72, -1.35, -1.025), (0.40, 0.09, 0.01), matte(WHITE), 0.002)
    for x, w, h, c, y in ((-1.28, 0.72, 1.45, 'F2936B', 0.9), (-0.48, 0.74, 2.25, '7D9BD8', 1.2), (0.36, 0.76, 1.25, 'F7CF5E', 0.7), (1.20, 0.74, 1.85, '7CC79C', 1.0)):
        box((x, y, -1.0 + h / 2), (w, 0.7, h), matte(c), 0.02)
        box((x, y, -1.0 + h + 0.03), (w + 0.07, 0.77, 0.08), matte('F4F6FB'), 0.02)
        rows = int((h - 0.45) / 0.30)
        for r in range(rows):
            for s in (-1, 1):
                win(x + 0.17 * s, -1.0 + 0.62 + 0.30 * r, y - 0.36, 0.17, 0.18)
        box((x, y - 0.36, -0.78), (0.20, 0.05, 0.40), matte('5E3A24'), 0.01)
    with placed((0.35, -1.30, -0.80), scale=0.62):
        r = paint_mat(RED, rough=0.2, coat=0.9)
        box((0, 0, 0), (1.35, 0.60, 0.30), r, 0.11)
        box((0.02, 0, 0.25), (0.74, 0.52, 0.32), paint_mat('BFE4FB', rough=0.08, coat=1.0), 0.09, taper=(0.74, 0.86))
        box((0.02, 0, 0.42), (0.56, 0.46, 0.05), r, 0.02)
        box((0.02, -0.255, 0.25), (0.05, 0.03, 0.30), r, 0.008)
        for x in (-0.42, 0.42):
            for y in (-0.27, 0.27):
                cyl((x, y - 0.05, -0.13), (x, y + 0.05, -0.13), 0.155, matte('2B3044'))
                cyl((x, y - 0.06, -0.13), (x, y, -0.13), 0.075, metal())
        orb((-0.67, -0.19, 0.03), 0.055, glow('FFE99A', 1.0), n=16)
    for x in (-0.90, 0.80):
        tree((x, -0.15, -1.0), 0.34)


@drawing(tilt=12)
def duck():
    """Le canard du bain."""
    rubber_duck((0, 0, 0), 1.0)


@drawing(tilt=10)
def little_house():
    cottage((0, 0, 0))


@drawing(sky=('8CCBF5', 'E3F3FD'), **VIEW)
def glacier():
    """Un glacier : un fleuve de glace, plein de crevasses, qui descend entre deux montagnes jusqu'à un lac."""
    def rock(p):
        d = None
        for x, y, h, w in ((-1.75, 2.6, 2.6, 1.25), (1.75, 2.8, 2.35, 1.25), (0.1, 6.0, 2.35, 1.5)):
            q = np.maximum(np.abs(p[..., 0] - x) * 0.92 + 0.34 * np.abs(p[..., 1] - y), np.abs(p[..., 1] - y) * 0.9 + 0.3 * np.abs(p[..., 0] - x))
            q = q + 0.07 * np.sin(p[..., 2] * 5 + p[..., 0] * 6) + 0.05 * np.sin(p[..., 0] * 11 - p[..., 2] * 7)
            e = (q / w + (p[..., 2] + 1.0) / h - 1) * 0.55
            d = e if d is None else np.minimum(d, e)
        return d
    snow = lambda v: blend(srgb('6F82A6'), srgb('FFFFFF'), step(0.42, 0.50, v[:, 2] - 0.12 * np.sin(v[:, 0] * 9)))
    clay(rock, (-3.2, 1.0, -1.0), (3.2, 7.4, 1.65), step=0.05, tint=snow, rough=0.8, coat=0)
    def ice(p):
        # La langue de glace : large et haute en bas, elle remonte vers le fond.
        y = p[..., 1]
        top = -0.50 + 0.17 * np.clip(y, 0, 5) + 0.05 * np.sin(p[..., 0] * 9 + 1.5 * np.sin(y * 2)) + 0.07 * np.abs(np.sin(y * 4.2 + 0.7 * np.sin(p[..., 0] * 3)))
        wide = 1.15 - 0.16 * np.clip(y, 0, 5) + 0.05 * np.sin(y * 3)
        d = np.maximum((p[..., 2] - top) * 0.7, (np.abs(p[..., 0] - 0.10 * np.sin(y * 1.1)) - wide) * 0.8)
        return np.maximum(d, -0.05 - y + 0.08 * np.sin(p[..., 0] * 13) * np.sin(p[..., 2] * 9))
    clay(ice, (-1.5, -0.4, -1.1), (1.5, 5.6, 1.2), step=0.035, rough=0.18, coat=0.8, tint=lambda v: blend(srgb('4FB0EE'), srgb('F4FBFF'), step(-0.10, 0.09, v[:, 2] + 0.50 - 0.17 * np.clip(v[:, 1], 0, 5) - 0.06)))
    box((0, -1.9, -1.02), (6.4, 3.6, 0.10), paint_mat('2F86D8', rough=0.06, coat=1.0), 0.02)
    for x, y, s, t in ((-0.80, -0.95, 0.30, 20), (0.62, -0.72, 0.24, -30), (0.10, -1.55, 0.20, 50), (1.20, -1.45, 0.16, 10)):
        with placed((x, y, -0.95), rot=(8, -10, t), scale=s):
            box((0, 0, 0.18), (1.5, 1.1, 0.75), paint_mat('E3F5FF', rough=0.15, coat=0.9), 0.12, taper=(0.72, 0.70))

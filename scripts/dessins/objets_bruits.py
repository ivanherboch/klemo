"""Les nuances d'un son, montrées par quelqu'un qu'on connaît."""
from objets import *
from objets_betes import cone, mirror, mix, flatly, spot, smile, crawler
from objets_gens import kid, head, hair_cap, HAIR
from objets_ecrits import tune
from objets_nature import ribbon


def waves(side, color, count, big=0.17, r=0.055, at=(0, 0, 0.44), first=0.72):
    """Le son qui se répand : des arcs, de plus en plus grands."""
    for i in range(count):
        R = first + big * i * 1.5
        pts = [(at[0] + side * R * math.cos(t), at[1], at[2] + R * math.sin(t)) for t in np.linspace(-0.55, 0.55, 14)]
        pipe(pts, r, paint_mat(color, rough=0.25, coat=0.7))


def closed_eyes(c, r, up=1):
    """Des yeux fermés : deux petits arcs."""
    x, y, z = c
    for k in (-1, 1):
        q = [(x + k * r * 0.43 + d * r * 0.17, y - r * 0.89 + abs(d) * 0.01, z + 0.02 + up * r * 0.09 * (1 - d * d)) for d in (-1, -0.5, 0, 0.5, 1)]
        pipe(q, r * 0.05, matte('2B2430'), n=16)


C = (0, -0.02, 0.44)


@drawing(tilt=6)
def loud():
    """Fort : l'enfant se bouche les oreilles, le son est partout."""
    kid(YELLOW, BLUE, 'brun', [((-0.72, -0.06, 0.02), (-0.47, -0.10, 0.36)), ((0.72, -0.06, 0.02), (0.47, -0.10, 0.36))], face_=False)
    head(C, 0.43, mouth=None, open_=False)
    hair_cap(C, 0.43, HAIR['brun'], fringe=0.34)
    for k in (-1, 1):
        # Les yeux plissés : « > < ».
        x, y, z = k * 0.19, -0.415, 0.47
        pipe([(x + k * 0.07, y + 0.03, z + 0.06), (x - k * 0.05, y, z), (x + k * 0.07, y + 0.03, z - 0.06)], 0.022, matte('2B2430'), smooth=False)
        waves(k, RED, 3)
        orb((0.45 * k, -0.12, 0.42), (0.10, 0.12, 0.15), paint_mat(SKIN, rough=0.5, sss=0.12))
    orb((0, -0.405, 0.22), (0.10, 0.04, 0.085), matte('7A1F2B'))


@drawing(tilt=6)
def soft():
    """Doux : un doigt sur la bouche, chut."""
    kid(YELLOW, BLUE, 'brun', [((-0.44, -0.06, -0.40), (-0.42, -0.14, -0.66)), ((0.50, -0.30, -0.22), (0.10, -0.60, 0.06))], face_=False)
    head(C, 0.43, mouth=None, open_=False)
    hair_cap(C, 0.43, HAIR['brun'], fringe=0.34)
    closed_eyes(C, 0.43)
    s = paint_mat(SKIN, rough=0.5, coat=0.1, sss=0.12)
    orb((0, -0.44, 0.24), (0.075, 0.035, 0.05), paint_mat('E8657A', rough=0.4))
    pipe([(0.06, -0.62, 0.08), (0.01, -0.58, 0.18), (0.0, -0.55, 0.36)], [0.055, 0.05, 0.042], s, n=14)
    waves(1, SKY, 1, r=0.045)


@drawing(tilt=8)
def high():
    """Aigu : un tout petit oiseau siffle, les notes s'envolent."""
    pipe([(-1.0, 0, -1.02), (-0.2, 0, -0.95), (0.6, 0, -0.98), (1.15, 0, -0.86)], [0.075, 0.07, 0.06, 0.045], matte('8A5A33'))
    for x, a in ((0.95, 30), (-0.92, -150)):
        with placed((x, -0.03, -0.92), rot=(0, a, 0)):
            ribbon([(0, 0, 0), (0, -0.05, 0.18), (0, -0.02, 0.36)], lambda u: 0.01 + 0.10 * math.sin(math.pi * u ** 0.8), paint_mat(GREEN, rough=0.35), t=0.02, cup=0.3)
    with placed((-0.10, 0, -0.42), scale=0.72):
        blue = 'F9C22B'
        ribbon([(0.40, 0, -0.20), (0.75, 0, -0.36), (1.02, 0, -0.44)], [0.12, 0.13, 0.10], paint_mat('2F8FE0', rough=0.4), t=0.09, across=(0, 1, 0))
        def field(p):
            d = ellipsoid(p, (0.05, 0, -0.18), (0.55, 0.44, 0.46))
            return union(d, ellipsoid(p, (-0.24, -0.03, 0.34), (0.38, 0.36, 0.36)), 0.12)
        clay(field, (-0.8, -0.6, -0.8), (0.8, 0.6, 0.9), step=0.022, tint=lambda v: mix(flatly('5DB8F5', len(v)), 'FFF6EA', spot(v, (-0.20, -0.30), (0.34, 0.36)) * (v[:, 1] < 0)), rough=0.5, coat=0.15)
        clay(lambda p: ellipsoid(p, (0.24, -0.42, -0.16), (0.32, 0.09, 0.20)), (-0.2, -0.6, -0.5), (0.7, -0.2, 0.2), paint_mat('2F8FE0', rough=0.5), step=0.02)
        # Le bec grand ouvert.
        for a, k in ((24, 1), (-26, 0.85)):
            t = math.radians(180 - a)
            b = (-0.50 + 0.30 * k * math.cos(t), -0.12, 0.36 + 0.30 * k * math.sin(t))
            lathe([(0.13, 0), (0, 0.32 * k)], paint_mat(ORANGE), (-0.50, -0.10, 0.36), b, r=0)
        eyes((-0.27, -0.375, 0.46), 0.0, 0.062)
        for x in (-0.02, 0.20):
            pipe([(x, -0.10, -0.55), (x, -0.14, -0.76)], 0.032, paint_mat(ORANGE), n=10)
    for x, z, k, c in ((-0.86, 0.12, 0.62, RED), (-0.60, 0.62, 0.58, PURPLE), (-0.18, 0.95, 0.52, GREEN)):
        tune((x, -0.2, z), c, k)


@drawing(tilt=8)
def low():
    """Grave : un gros ours chante de sa grosse voix."""
    b, light_ = '8A5A38', 'E8C79C'
    def field(p):
        q = mirror(p)
        d = ellipsoid(q, (0, 0.05, -0.55), (0.82, 0.64, 0.72))
        d = union(d, ellipsoid(q, (0.42, -0.10, -1.08), (0.30, 0.46, 0.24)), 0.08)
        d = union(d, cone(q, (0.62, -0.05, -0.20), (0.86, -0.36, -0.60), 0.22, 0.19), 0.06)
        h = ellipsoid(q, (0, -0.10, 0.45), (0.66, 0.56, 0.56))
        h = union(h, ellipsoid(q, (0.46, 0.0, 0.92), (0.21, 0.13, 0.21)), 0.04)
        h = union(h, ellipsoid(q, (0, -0.58, 0.30), (0.32, 0.24, 0.27)), 0.07)
        h = carve(h, ellipsoid(q, (0, -0.86, 0.17), (0.19, 0.30, 0.13)), 0.03)
        return union(d, h, 0.08)
    def tint(v):
        c = flatly(b, len(v))
        c = mix(c, light_, spot(v, (0, -0.55), (0.46, 0.50)) * (v[:, 1] < -0.2) * (v[:, 2] < -0.08))
        c = mix(c, light_, spot(v, (0, 0.30), (0.33, 0.28)) * (v[:, 1] < -0.56))
        for s in (-1, 1):
            c = mix(c, light_, spot(v, (0.46 * s, 0.93), (0.13, 0.13)) * (v[:, 1] < -0.04))
        return mix(c, '7A1F2B', spot(v, (0, 0.17), (0.17, 0.115)) * (v[:, 1] < -0.50))
    with placed(rot=(0, 0, 12)):
        clay(field, (-1.2, -0.95, -1.4), (1.2, 0.85, 1.3), step=0.026, tint=tint, rough=0.6, coat=0.1)
        eyes((0, -0.62, 0.60), 0.50, 0.075)
        orb((0, -0.82, 0.44), (0.13, 0.075, 0.09), paint_mat(BLACK, rough=0.12, coat=1.0))
    for x, z, k, c in ((-1.18, -0.05, 1.25, BLUE), (1.28, -0.35, 1.15, PURPLE)):
        tune((x, -0.55, z), c, k)


@drawing(tilt=8)
def quick():
    """Rapide : le lapin file, la poussière derrière lui."""
    fur, white = 'C9A27C', 'FFF8EE'
    def field(p):
        d = ellipsoid(p, (0.18, 0, 0.0), (0.72, 0.36, 0.36))
        d = union(d, ellipsoid(p, (0.58, 0, 0.02), (0.42, 0.38, 0.40)), 0.10)
        d = union(d, cone(p, (-0.35, 0, 0.10), (-0.66, -0.02, 0.36), 0.27, 0.24), 0.10)
        d = union(d, ellipsoid(p, (-0.78, -0.04, 0.42), (0.36, 0.29, 0.29)), 0.06)
        for y, k in ((-0.13, 0), (0.12, 0.08)):
            d = union(d, cone(p, (-0.62, y, 0.62), (0.12 + k, y * 1.7, 0.92 + k), 0.10, 0.075, 1.4), 0.04)
            # Les pattes tendues, devant et derrière.
            d = union(d, cone(p, (-0.30, y * 1.6, -0.18), (-0.96 + k, y * 1.6, -0.52), 0.13, 0.095), 0.05)
            d = union(d, cone(p, (0.72, y * 1.9, -0.12), (1.22 + k, y * 1.9, -0.58), 0.19, 0.10), 0.05)
        return d
    def tint(v):
        c = flatly(fur, len(v))
        c = mix(c, white, step(-0.12, -0.24, v[:, 2]) * (np.abs(v[:, 0] - 0.1) < 0.6))
        c = mix(c, white, spot(v, (-1.02, 0.32), (0.17, 0.14)))
        for e in ((-0.62, 0.62), ):
            a = np.array([0.74, 0.30]) / math.hypot(0.74, 0.30)
            q = v[:, [0, 2]] - np.array(e)
            u, w = q @ a, np.abs(q @ np.array([-a[1], a[0]]))
            c = mix(c, 'FFA9BF', (u > 0.12) * (u < 0.74) * step(0.062, 0.045, w) * (v[:, 1] < -0.16))
        return c
    with placed((0, 0, 0.0), rot=(0, 6, 0)):
        clay(field, (-1.35, -0.65, -0.85), (1.6, 0.65, 1.2), step=0.022, tint=tint, rough=0.55, coat=0.1)
        orb((1.0, 0, 0.18), 0.17, matte(white))
        eyes((-0.86, -0.315, 0.50), 0.0, 0.072)
        orb((-1.12, -0.10, 0.46), (0.05, 0.06, 0.045), paint_mat('F2718B', rough=0.2))
        smile((-1.02, -0.245, 0.29), 0.06, 0.03, y=0.02)
        orb((-0.72, -0.315, 0.34), (0.065, 0.03, 0.045), matte('FF9E9E'))
    dust = matte('E3E8F3')
    for x, z, r in ((1.48, -0.72, 0.20), (1.78, -0.68, 0.15), (1.98, -0.78, 0.10), (1.60, -0.55, 0.13)):
        orb((x, 0, z), r, dust, n=24)
    for z, a, b in ((0.52, 1.30, 2.05), (0.24, 1.42, 2.25), (-0.06, 1.52, 2.05)):
        pipe([(a, 0, z), (b, 0, z)], [0.038, 0.014], paint_mat(SKY), n=10)


@drawing(tilt=10)
def slow():
    """Lent : la tortue avance tranquillement."""
    skin = paint_mat('8CC152', rough=0.45)
    def field(p):
        d = ellipsoid(p, (0.10, 0, -0.42), (0.95, 0.66, 0.24))
        for x, y in ((-0.50, -0.46), (0.66, -0.46), (-0.40, 0.42), (0.72, 0.42)):
            d = union(d, cone(p, (x, y, -0.48), (x - 0.06, y * 1.1, -0.86), 0.20, 0.17), 0.05)
        d = union(d, cone(p, (-0.72, -0.05, -0.36), (-1.10, -0.12, 0.10), 0.19, 0.18), 0.08)
        d = union(d, ellipsoid(p, (-1.26, -0.14, 0.26), (0.33, 0.27, 0.27)), 0.05)
        d = union(d, cone(p, (0.95, 0, -0.48), (1.32, 0, -0.58), 0.12, 0.03), 0.05)
        return np.maximum(d, -0.98 - p[..., 2])
    clay(field, (-1.7, -0.8, -1.05), (1.45, 0.8, 0.65), skin, step=0.022)
    # La carapace et ses écailles.
    clay(lambda p: np.maximum(ellipsoid(p, (0.12, 0, -0.38), (1.0, 0.72, 0.86)), -0.40 - p[..., 2]), (-1.0, -0.85, -0.5), (1.25, 0.85, 0.6), paint_mat('A8693A', rough=0.4), step=0.022)
    ring((0.12, 0, -0.38), 0.98, 0.085, paint_mat('D9A24F'), squash=0.735)
    for a, b in ((0, 90), (-62, 52), (62, 52), (-20, 44), (20, 44), (-42, 18), (0, 14), (42, 18)):
        # Chaque écaille est posée sur la carapace, à sa place.
        ta, tb = math.radians(a - 90), math.radians(b)
        n = Vector((math.cos(tb) * math.cos(ta) / 1.0, math.cos(tb) * math.sin(ta) / 0.72, math.sin(tb) / 0.86)).normalized()
        c = (0.12 + 1.0 * math.cos(tb) * math.cos(ta), 0.72 * math.cos(tb) * math.sin(ta), -0.38 + 0.86 * math.sin(tb))
        add(cyl((0, 0, -0.03), (0, 0, 0.035), 0.19, None, bevel=0.02, n=6), paint_mat('C98545', rough=0.4), Matrix.Translation(c) @ n.to_track_quat('Z', 'Y').to_matrix().to_4x4())
    eyes((-1.32, -0.385, 0.34), 0.0, 0.066)
    pipe([(-1.42, -0.37, 0.415), (-1.32, -0.40, 0.42), (-1.22, -0.385, 0.40)], 0.028, paint_mat('6FA13C'), n=12)
    smile((-1.42, -0.36, 0.16), 0.11, 0.05, m='4A7D1E', y=0.03)
    orb((-1.20, -0.385, 0.20), (0.055, 0.03, 0.04), matte('F2A07C'))


@drawing(tilt=12, margin=0.20)
def brief():
    """Court : une toute petite chenille."""
    crawler(2)


@drawing(tilt=12)
def held():
    """Long : une très longue chenille."""
    crawler(9)

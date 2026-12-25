"""Léo le renardeau, en peluche. Repère de 240 × 240 vu de face, le même que `LeoDrawing.kt` ; ici x va vers la droite, z vers le haut, -y vers nous."""
import sys, time
import numpy as np
sys.path.insert(0, __file__.rsplit('/', 1)[0])
from atelier import *

ORANGE, DEEP, CREAM, DARK, PINK = [np.array(srgb(h)[:3]) for h in ('FC9C3C', 'EF7A22', 'FFFCF3', '453040', 'FFC0AC')]


def noise(p, f=0.09):
    """Un petit tremblé, pour que les couleurs se mêlent comme sur un vrai pelage."""
    return (np.sin(p[:, 0] * f * 100 * 1.7 + 1.3) + np.sin(p[:, 2] * f * 100 * 2.1) + np.sin((p[:, 0] + p[:, 2]) * f * 100 * 3.1)) / 3


def build():
    # ---- Tête ----
    def head(p):
        q = p.copy()
        q[..., 0] = np.abs(q[..., 0])
        d = ellipsoid(q, (0, 0, 146), (69, 57, 53))
        d = union(d, ellipsoid(q, (40, -8, 123), (34, 42, 26)), 18)
        d = union(d, ellipsoid(q, (0, -46, 115), (25, 24, 16)), 14)
        d = union(d, ellipsoid(q, (0, -30, 104), (30, 24, 15)), 16)
        # De quoi loger les yeux.
        return carve(d, ellipsoid(q, (33, -58, 142), (15, 10, 17)), 8)

    def ear(p):
        q = p.copy()
        q[..., 0] = np.abs(q[..., 0])
        q[..., 1] = (q[..., 1] - 4) * 1.7
        d = round_cone(q, (38, 0, 178), (55, 0, 213), 25, 7)
        return carve(d, round_cone(q, (41, -26, 180), (54, -20, 207), 19, 4), 6)

    m_fur = material('poil', rough=0.62, attribute='teinte', spec=0.25, sheen=0.35)
    m_skin = material('peau', rough=0.8, attribute='teinte', spec=0.1)

    def face_color(p, n=None):
        x, y, z = np.abs(p[:, 0]) * 100, p[:, 1] * 100, p[:, 2] * 100
        w = noise(p) * 1.8
        # Le masque clair : il part du museau, passe sous les yeux et remonte aux joues.
        edge = 121 + 17 * step(12, 70, x) + 3 * np.sin(x * 0.07)
        cream = step(edge + 2.5, edge - 2.5, z + w) * step(26, 8, y)
        stripe = step(9, 15, x + w * 0.6 + (z - 118) * 0.25)
        cream = np.where(z > 122, cream * stripe, cream)
        base = blend(ORANGE, DEEP, step(10, 60, y) * 0.7 + step(176, 108, z) * 0.22)
        blush = np.exp(-(((x - 52) / 13) ** 2 + ((z - 117) / 10) ** 2)) * step(0, -20, y)
        c = base * (1 - cream[:, None]) + CREAM * cream[:, None]
        return c * (1 - 0.62 * blush[:, None]) + np.array(srgb('FF8A72')[:3]) * 0.62 * blush[:, None]

    def ear_color(p, n=None):
        x, y, z = np.abs(p[:, 0]) * 100, p[:, 1] * 100, p[:, 2] * 100
        w = noise(p) * 2
        c = blend(ORANGE, DARK, step(201, 206, z + w))
        inside = step(1.5, 4.5, 3.2 - y) * np.exp(-(np.abs((x - 38) - (z - 178) * 0.45) / (15 - 0.24 * np.clip(z - 178, 0, 40))) ** 4) * step(214, 206, z)
        warm = blend(CREAM, PINK, step(176, 200, z))
        return c * (1 - inside[:, None]) + warm * inside[:, None]

    h = mesh_from_field('tete_peau', head, (-92, -84, 78), (92, 64, 206), 2.0)
    e = mesh_from_field('oreilles_peau', ear, (-84, -22, 150), (84, 26, 224), 1.6)
    for o, c in ((h, face_color), (e, ear_color)):
        paint(o, c)
        o.data.materials.append(m_skin)

    nose = np.array([0, -0.72, 1.20])

    def face_comb(p, n):
        out = p - nose
        out[:, 2] -= 0.35 * step(0.2, 0.7, np.abs(p[:, 0]))
        return unit(out) + np.array([0, 0.25, 0.0])

    def face_len(p, n):
        x, y, z = np.abs(p[:, 0]) * 100, p[:, 1] * 100, p[:, 2] * 100
        l = 3.4 + 7.5 * step(46, 72, x) * step(150, 118, z) + 1.2 * step(20, 60, x)
        l = np.where((z < 124) & (x < 24) & (y < -40), 1.7, l)
        near_eye = np.hypot(x - 33, (z - 142) * 0.85)
        return 0.01 * l * (0.35 + 0.65 * step(13, 22, near_eye))

    front = lambda c, n: np.where(c[:, 1] > 0.3, 0.25, 1.0)
    fur('tete_poil', h, 150_000, face_len, face_color, face_comb, m_fur, stand=0.38, weight=front, root=0.0042)
    fur('oreilles_poil', e, 46_000, lambda p, n: 0.01 * (3.0 + 5.0 * step(3, 0, p[:, 1] * 100) * step(205, 180, p[:, 2] * 100)), ear_color,
        lambda p, n: np.column_stack([np.sign(p[:, 0]) * 0.35, np.zeros(len(p)), np.ones(len(p))]), m_fur, stand=0.35)

    # La mèche du front.
    def tuft(p):
        a, ra = curve([(-3, -26, 190), (-7, -34, 203), (2, -36, 212)], [7, 5, 0.6], 16)
        b, rb = curve([(4, -26, 190), (8, -33, 200), (17, -33, 205)], [6, 4.4, 0.6], 16)
        return union(tube(p, a, ra), tube(p, b, rb), 4)

    t = mesh_from_field('meche_peau', tuft, (-24, -50, 176), (30, -10, 218), 1.2)
    paint(t, lambda p: np.tile(ORANGE, (len(p), 1)))
    t.data.materials.append(m_skin)
    fur('meche_poil', t, 9_000, lambda p, n: np.full(len(p), 0.045), lambda p, n: blend(ORANGE, DEEP, step(1.92, 1.85, p[:, 2]) * 0.4),
        lambda p, n: np.tile([0.25, -0.1, 1.0], (len(p), 1)), m_fur, stand=0.25)

    # ---- Truffe, yeux, bouche ----
    m_nose = material('truffe', srgb('35232E'), rough=0.28, coat=0.6)
    ball('tete_truffe', (0, -0.725, 1.235), (0.098, 0.07, 0.072), m_nose)
    m_eye = material('oeil', rough=0.06, coat=1.0, attribute='teinte')
    m_shine = material('eclat', (1, 1, 1, 1), emit=(1, 1, 1, 1), power=2.2)
    black, brown, amber = [np.array(srgb(h)[:3]) for h in ('21131C', '6E3517', 'C8742F')]
    for s in (-1, 1):
        o = ball(f'yeux_globe{s}', (0, 0, 0), 1, m_eye)

        def iris(v):
            away = np.hypot(v[:, 0], v[:, 2] + 0.10)
            low = step(0.35, -0.75, v[:, 2])
            ring = step(0.40, 0.58, away) * step(0.93, 0.78, away) * low
            c = blend(black, brown, step(0.34, 0.5, away) * step(0.96, 0.82, away) * low)
            return blend(black, black, ring) * 0 + c * (1 - 0.75 * ring[:, None]) + amber * 0.75 * ring[:, None]

        paint(o, iris)
        o.scale, o.location, o.rotation_euler = (0.142, 0.095, 0.172), (0.33 * s, -0.50, 1.425), (0.05, 0, 0.18 * s)
        ball(f'yeux_eclat{s}', (0.33 * s - 0.045, -0.602, 1.492), (0.044, 0.02, 0.048), m_shine)
        ball(f'yeux_eclat_bis{s}', (0.33 * s + 0.052, -0.605, 1.358), (0.020, 0.012, 0.020), m_shine)

    def strokes(name, lines, mat, radius):
        o = mesh_from_field(name, lambda p: np.minimum.reduce([tube(p, *curve(l, [radius * k for k in w], 24)) for l, w in lines]),
                            np.min([np.min(l, 0) for l, _ in lines], 0) - radius - 2, np.max([np.max(l, 0) for l, _ in lines], 0) + radius + 2, 0.6)
        o.data.materials.append(mat)
        return o

    m_line = material('trait', srgb('35232E'), rough=0.55)
    strokes('gai_yeux', [([(s * 33 - 12, -52, 137), (s * 33 - 6, -58, 145.5), (s * 33 + 6, -58, 145.5), (s * 33 + 12, -52, 137)], [0.7, 1, 1, 0.7]) for s in (-1, 1)], m_line, 2.6)
    strokes('dort_yeux', [([(s * 33 - 13, -53, 143), (s * 33 - 6, -60, 135.5), (s * 33 + 6, -60, 135.5), (s * 33 + 13, -53, 143)], [0.7, 1, 1, 0.7]) for s in (-1, 1)], m_line, 2.3)
    strokes('sourire', [([(-13, -67, 107), (-8, -70, 101.5), (0, -72, 107.5)], [0.6, 1, 0.9]), ([(13, -67, 107), (8, -70, 101.5), (0, -72, 107.5)], [0.6, 1, 0.9]), ([(0, -73, 107.5), (0, -75, 116)], [0.9, 0.7])], m_line, 1.7)
    m_mouth = material('bouche', srgb('5A1F2C'), rough=0.6)
    m_tongue = material('langue', srgb('F27C7C'), rough=0.35, sss=0.3)
    ball('bavarde_fond', (0, -0.665, 1.005), (0.125, 0.045, 0.085), m_mouth)
    ball('bavarde_langue', (0, -0.695, 0.965), (0.078, 0.03, 0.042), m_tongue)

    # ---- Corps ----
    def body(p):
        q = p.copy()
        q[..., 0] = np.abs(q[..., 0])
        d = union(ellipsoid(q, (0, 4, 46), (40, 34, 33)), ellipsoid(q, (0, 0, 76), (29, 26, 27)), 18)
        return union(d, ellipsoid(q, (27, -8, 30), (18, 24, 20)), 10)

    def body_color(p, n=None):
        x, y, z = p[:, 0] * 100, p[:, 1] * 100, p[:, 2] * 100
        w = noise(p) * 1.6
        bib = step(1.06, 0.92, np.hypot((x + w) / 24, (z - 50) / 36)) * step(-4, -14, y)
        c = blend(ORANGE, DEEP, step(80, 20, z) * 0.45 + step(0, 40, y) * 0.3)
        return c * (1 - bib[:, None]) + CREAM * bib[:, None]

    b = mesh_from_field('corps_peau', body, (-60, -50, 4), (60, 50, 110), 2.0)
    paint(b, body_color)
    b.data.materials.append(m_skin)
    down = lambda p, n: np.column_stack([p[:, 0] * 0.4, np.zeros(len(p)), -np.ones(len(p))])
    fur('corps_poil', b, 75_000, lambda p, n: 0.01 * (3.4 + 3.6 * step(30, 5, np.abs(p[:, 0]) * 100) * step(20, 70, p[:, 2] * 100)), body_color, down, m_fur, stand=0.35, weight=front)

    # ---- Pyjama ----
    m_cloth = material('pyjama', rough=0.85, attribute='teinte', sheen=0.8, spec=0.15)

    def cotton(p, dots):
        at = p * 100
        c = np.tile(np.array(srgb('4C86EE')[:3]), (len(p), 1))
        for x, z in dots:
            on = step(4.2, 3.4, np.hypot(at[:, 0] - x, at[:, 2] - z)) * step(6, -2, at[:, 1])
            c = c * (1 - on[:, None]) + on[:, None]
        return c

    DOTS = [(-26, 64), (26, 64), (-31, 42), (31, 42), (-19, 52), (19, 52), (-12, 34), (12, 34), (-24, 26), (24, 26), (0, 66), (0, 46), (0, 24)]
    j = mesh_from_field('pyjama_corps', lambda p: body(p) - 2.6, (-64, -54, 2), (64, 54, 112), 0.9)
    paint(j, lambda p: cotton(p, DOTS))
    j.data.materials.append(m_cloth)

    # ---- Pattes ----
    def limb(name, points, radii, dark_from, count, both=True):
        """Une patte, et sa jumelle de l'autre côté ; le bout est sombre, comme une moufle."""
        line, rad = curve(points, radii, 24)
        end = np.array(points[-1], float)
        start = np.array(points[0], float)
        total = np.linalg.norm(end - start)

        def field(p):
            q = p.copy()
            q[..., 0] = np.abs(q[..., 0])
            return tube(q, line, rad)

        def color(p, n=None):
            q = p * 100
            q = np.column_stack([np.abs(q[:, 0]), q[:, 1], q[:, 2]])
            far = np.linalg.norm(q - end, axis=1) / total + noise(p) * 0.03
            if dark_from < 0:
                return np.tile(DARK, (len(p), 1))
            return blend(DARK, blend(ORANGE, DEEP, np.full(len(p), 0.35))[0], step(dark_from - 0.05, dark_from + 0.05, far))

        pts = np.abs(np.array(line))
        reach = max(rad) + 3
        lo = np.array([-pts[:, 0].max() - reach, np.array(line)[:, 1].min() - reach, np.array(line)[:, 2].min() - reach])
        hi = np.array([pts[:, 0].max() + reach, np.array(line)[:, 1].max() + reach, np.array(line)[:, 2].max() + reach])
        o = mesh_from_field(name + '_peau', field, lo, hi, 1.5)
        paint(o, color)
        o.data.materials.append(m_skin)
        way = unit((end - start)[None])[0]
        fur(name + '_poil', o, count, lambda p, n: np.full(len(p), 0.034), color, lambda p, n: np.column_stack([np.sign(p[:, 0]) * way[0], np.full(len(p), way[1]), np.full(len(p), way[2])]), m_fur, stand=0.35)

    line_d, rad_d = curve([(30, -8, 78), (43, -16, 64), (44, -23, 55)], [12.5, 13, 12.5], 24)

    def sleeve(p):
        q = p.copy()
        q[..., 0] = np.abs(q[..., 0])
        cuff = round_cone(q, (42.5, -23.5, 55.5), (42.4, -25, 53), 13.2, 13.2)
        return union(tube(q, line_d, rad_d), cuff, 1.5)

    j = mesh_from_field('pyjama_manches', sleeve, (-62, -44, 34), (62, 12, 96), 0.9)
    paint(j, lambda p: cotton(p, [(-46, 72), (46, 72), (-36, 62), (36, 62), (-52, 58), (52, 58)]))
    j.data.materials.append(m_cloth)

    limb('brasbas', [(30, -8, 78), (43, -16, 64), (42, -26, 52)], [10, 10.5, 10.5], 0.42, 26_000)
    limb('brashaut', [(28, -4, 72), (62, -14, 66), (89, -20, 92)], [10, 10, 11.5], 0.36, 30_000)
    limb('mainspyjama', [(43, -22, 57), (42, -26, 50)], [9.5, 10.5], -1, 10_000)

    def feet(p):
        q = p.copy()
        q[..., 0] = np.abs(q[..., 0])
        d = ellipsoid(q, (21, -28, 16.5), (16.5, 21, 11))
        for dx in (-8, 0, 8):
            d = union(d, ellipsoid(q, (21 + dx, -46, 14), (5.2, 6, 7)), 2.2)
        return np.maximum(d, 7 - q[..., 2])

    f = mesh_from_field('pieds_peau', feet, (-46, -60, 0), (46, 0, 32), 1.3)
    paint(f, lambda p: np.tile(DARK, (len(p), 1)))
    f.data.materials.append(m_skin)
    fur('pieds_poil', f, 30_000, lambda p, n: np.full(len(p), 0.022), lambda p, n: blend(DARK, DARK * 1.9, step(0.1, 0.26, p[:, 2])), lambda p, n: np.tile([0, -1.0, -0.3], (len(p), 1)), m_fur, stand=0.4)

    # ---- Bottes ----
    def boots(p):
        q = p.copy()
        q[..., 0] = np.abs(q[..., 0])
        # La tige, le pied rond devant, puis le bourrelet du haut.
        shaft = round_cone(q, (20, -24, 16), (20.5, -21, 33), 13.5, 13.5)
        shaft = np.maximum(shaft, q[..., 2] - 38)
        d = union(shaft, ellipsoid(q, (21, -33, 15), (18, 23, 11.5)), 7)
        rim = np.hypot(np.hypot(q[..., 0] - 20.5, q[..., 1] + 21) - 12.6, q[..., 2] - 37.5) - 2.7
        d = union(d, rim, 0.8)
        return np.maximum(d, 4.5 - q[..., 2])

    def rubber(p):
        z = p[:, 2] * 100
        c = np.tile(np.array(srgb('FFCB2E')[:3]), (len(p), 1))
        sole = step(9.0, 8.3, z)[:, None]
        band = (step(29.4, 30, z) * step(33.6, 33, z))[:, None]
        c = c * (1 - sole) + np.array(srgb('E39A12')[:3]) * sole
        return c * (1 - band) + band

    bo = mesh_from_field('bottes', boots, (-48, -64, 2), (48, 12, 46), 0.9)
    paint(bo, rubber)
    bo.data.materials.append(material('caoutchouc', rough=0.22, coat=0.6, attribute='teinte'))

    # ---- Queue ----
    line, rad = curve([(24, 26, 26), (48, 26, 25), (71, 24, 38), (82, 22, 65), (76, 20, 92), (64, 18, 113)], [8, 14, 20, 21, 15, 1.5], 50)
    way = np.gradient(np.array(line), axis=0)

    def tail_t(p):
        q = p * 100
        d = np.linalg.norm(q[:, None, :] - np.array(line)[None], axis=2)
        return d.argmin(1)

    def tail_color(p, n=None):
        i = np.concatenate([tail_t(c) for c in np.array_split(p, max(1, len(p) // 20000))]) / (len(line) - 1)
        c = blend(DEEP, ORANGE, step(0.1, 0.5, i))
        white = step(0.70, 0.75, i + noise(p) * 0.025)[:, None]
        return c * (1 - white) + CREAM * white

    q = mesh_from_field('queue_peau', lambda p: tube(p, line, rad), (10, -4, 0), (112, 52, 124), 2.0)
    paint(q, tail_color)
    q.data.materials.append(m_skin)
    fur('queue_poil', q, 80_000, lambda p, n: np.full(len(p), 0.085), tail_color, lambda p, n: unit(way[tail_t(p)]) if len(p) < 30000 else np.concatenate([unit(way[tail_t(c)]) for c in np.array_split(p, 8)]), m_fur, stand=0.32, wild=0.22)

    # ---- Collier et clé ----
    m_blue = material('collier', srgb('2F62D9'), rough=0.45, sheen=0.3)
    m_gold = material('or', srgb('FFC531'), rough=0.22, metal=0.85, coat=0.5, emit=srgb('FFB21E'), power=0.12)

    def collar(p):
        q = p.copy()
        q[..., 2] = q[..., 2] - 87 - 0.10 * q[..., 1]
        ring = np.hypot(q[..., 0] / 1.10, q[..., 1]) - 29
        return np.hypot(np.maximum(np.abs(ring) - 1.5, 0), np.maximum(np.abs(q[..., 2]) - 4.0, 0)) - 2.6

    c = mesh_from_field('collier', collar, (-42, -42, 74), (42, 42, 102), 1.2)
    c.data.materials.append(m_blue)

    def key(p):
        a = np.hypot(np.hypot(p[..., 0], p[..., 2] - 69) - 8.4, p[..., 1] + 40) - 2.7
        a = np.minimum(a, round_cone(p, (0, -40, 60), (0, -40, 43), 2.6, 2.6))
        for z, l in ((50, 7), (43.5, 7)):
            a = union(a, round_cone(p, (0, -40, z), (l, -40, z), 2.3, 2.3), 1.5)
        return a

    k = mesh_from_field('cle', key, (-14, -46, 38), (14, -34, 82), 0.6)
    k.data.materials.append(m_gold)
    ball('cle_anneau', (0, -0.355, 0.80), (0.035, 0.03, 0.035), m_gold)


def lights():
    world(srgb('F1F5FF'), srgb('FFF0DE'), 0.85)
    lamp((-2.6, -4.2, 4.6), (0, 0, 1.2), 2.6, 270, srgb('FFF6EA'))
    lamp((3.0, -4.4, 1.6), (0, 0, 1.0), 3.6, 80, srgb('FFEDE0')).visible_glossy = False
    lamp((1.8, 3.6, 3.6), (0, 0, 1.3), 2.0, 260, srgb('FFEFD8'))
    lamp((-2.8, 3.0, 2.4), (0, 0, 1.2), 1.6, 130, srgb('E6F0FF'))


# Chaque calque : ce que la caméra voit, puis ce qui n'existe pas du tout (ni ombre ni reflet) dans cette prise.
FACES = ['yeux_', 'gai_', 'dort_', 'sourire', 'bavarde_']
HEAD = ['tete_', 'oreilles_', 'meche_']
DRESS = ['pyjama_', 'mainspyjama', 'bottes']
LAYERS = {
    'queue': (['queue_'], FACES + DRESS + ['brashaut']),
    'corps': (['corps_', 'pieds_', 'brasbas', 'collier', 'cle'], FACES + DRESS + ['brashaut']),
    'corps_fete': (['corps_', 'pieds_', 'brashaut', 'collier', 'cle'], FACES + DRESS + ['brasbas']),
    'corps_pyjama': (['pyjama_', 'mainspyjama', 'pieds_', 'collier', 'cle'], FACES + ['bottes', 'corps_', 'brashaut', 'brasbas']),
    'bottes': (['bottes'], FACES + ['pyjama_', 'mainspyjama', 'pieds_', 'brashaut', 'corps_', 'brasbas']),
    'tete': (HEAD, ['gai_', 'dort_', 'bavarde_'] + DRESS + ['brashaut']),
    'tete_paupieres': (HEAD, FACES + DRESS + ['brashaut']),
    'yeux': (['yeux_'], ['gai_', 'dort_', 'bavarde_'] + DRESS + ['brashaut']),
    'yeux_rient': (['gai_'], ['yeux_', 'dort_', 'bavarde_'] + DRESS + ['brashaut']),
    'yeux_dorment': (['dort_'], ['yeux_', 'gai_', 'bavarde_'] + DRESS + ['brashaut']),
    'sourire': (['sourire'], ['gai_', 'dort_', 'bavarde_'] + DRESS + ['brashaut']),
    'bouche': (['bavarde_'], ['gai_', 'dort_', 'sourire'] + DRESS + ['brashaut']),
}

if __name__ == '__main__':
    out, side, samples, names = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4:] or list(LAYERS)
    scene(side, side, samples)
    build()
    lights()
    ortho((0, 1.2), 2.4)
    for name in names:
        shown, gone = LAYERS[name]
        for o in bpy.data.objects:
            o.hide_render = any(o.name.startswith(g) for g in gone)
        t0 = time.time()
        render(f'{out}/{name}.png', shown)
        print(name, round(time.time() - t0, 1), flush=True)

"""Les pays des jeux : pays.py dossier pays plan [pixels par mètre, échantillons].

Chaque pays est une longue bande que l'application fait défiler, en deux plans : `loin`, les collines pâles, et `pres`, la colline où marche Léo.
Léo mesure 2,4 et pose les pieds à la hauteur 0. Le ciel reste transparent ; en bas, le sol se fond dans une couleur unie que l'application prolonge.
Rien de vif ni de net : ce décor est derrière des cartes à toucher. La bande boucle sans couture, et Léo s'arrête tous les 3,25, toujours entre deux choses.
"""
import os
import sys
import time

sys.path.insert(0, __file__.rsplit('/', 1)[0])
import atelier
import decor
from decor import *

LONG = 26.0
TURN = 2 * np.pi / LONG  # ce qui varie le long de la bande fait un nombre entier de tours
STEP = LONG / 8
PLANS = {'pres': (-2.3, 3.7), 'loin': (-0.6, 3.0)}
TILT = 11

LANDS = {
    'printemps': dict(near=('B4DE8E', '9CCF7C'), far=('CDEBB4', 'BFE6CF'), woods=('B0DF9A', '94CF90')),
    'ete': dict(near=('A6D67E', '8AC468'), far=('BFE6A2', 'B3E0C0'), woods=('9AD68A', '7CC488')),
    'automne': dict(near=('E6DA9C', 'D6C480'), far=('F0DFAE', 'EAD3B4'), woods=('F3C27E', 'E5A272')),
    'hiver': dict(near=('D5E5F8', 'BDD4F0'), far=('E0EBFA', 'CFDFF4'), woods=('EEF5FD', 'CFE0F2')),
    'plage': dict(near=('F9E0A6', 'F2CE86'), far=('8ED3EE', '6FC0E6'), woods=('A8DDA0', '86CB92')),
    'champignons': dict(near=('FBD0BA', 'F5BBA2'), far=('FBD6C6', 'F6C3B8'), woods=('FFB79E', 'F0907A')),
    'jungle': dict(near=('AEDAC6', '92CAB3'), far=('C6E9DF', 'B2E0D6'), woods=('93D3BC', '6FBFA6')),
    'lavande': dict(near=('D3C6F3', 'BEADE9'), far=('DED3F8', 'CFC2F3'), woods=('C6B5F0', 'A894E0')),
    'cerisiers': dict(near=('FACDE0', 'F3B5D0'), far=('FBD5E6', 'F6C4DC'), woods=('FFD3E4', 'F9A9CB')),
    'tournesols': dict(near=('CBE08A', 'B3D06C'), far=('DDEFB0', 'CCE7AE'), woods=('BFE08C', '9ACB72')),
    'doux': dict(near=('E2E2E2', 'D2D2D2'), far=('F0F0F0', 'E8E8E8'), woods=('ECECEC', 'D4D4D4')),
    'ballons': dict(near=('B0D2F5', '94C0EE'), far=('C4DFFA', 'B3D2F6'), woods=('A9D3F5', '84B8EA')),
}


def near_height(x, y):
    """La colline de Léo : une crête douce juste derrière lui, puis le sol qui descend vers nous."""
    crest = 0.10 * np.sin(x * 3 * TURN + 0.6) + 0.06 * np.sin(x * 7 * TURN + 2)
    return crest - 0.10 * np.maximum(-y, 0) - 0.13 * np.maximum(y - 1.6, 0) ** 2


def far_height(x, y):
    return 0.10 + 0.24 * np.sin(x * 2 * TURN + 0.4) + 0.10 * np.sin(x * 4 * TURN + 1.7) - 0.05 * (y - 3) ** 2


def farther_height(x, y):
    return 0.20 + 0.34 * np.sin(x * 2 * TURN + 2.6) + 0.10 * np.sin(x * 5 * TURN) - 0.05 * (y - 7) ** 2


def rand(a, b):
    return float(atelier.RNG.uniform(a, b))


def surface(name, h, y0, y1, colors, rough=0.95):
    xs, ys = np.linspace(0, LONG, 261), np.arange(y0, y1, 0.10)
    X, Y = np.meshgrid(xs, ys, indexing='ij')
    n, m = X.shape
    i = np.arange((n - 1) * (m - 1))
    a = i // (m - 1) * m + i % (m - 1)
    me = bpy.data.meshes.new(name)
    me.from_pydata(np.stack([X, Y, h(X, Y)], -1).reshape(-1, 3).tolist(), [], np.stack([a, a + m, a + m + 1, a + 1], 1).tolist())
    me.polygons.foreach_set('use_smooth', np.ones(len(me.polygons), bool))
    ob = bpy.data.objects.new(name, me)
    bpy.context.collection.objects.link(ob)

    def color(v):
        x, y = v[:, 0], v[:, 1]
        w = 0.5 + 0.28 * np.sin(x * 3 * TURN + 0.8 * np.sin(y * 0.6)) + 0.22 * np.sin(y * 0.9 + x * TURN + 1)
        return blend(C(colors[1]), C(colors[0]), w)
    paint(ob, color)
    ob.data.materials.append(material(name, rough=rough, attribute='teinte', spec=0.08))
    return ob


def clay_of(name, f, lo, hi, step_, color, rough=0.6, **kind):
    ob = mesh_from_field(name, f, lo, hi, step_, scale=1)
    ob.data.materials.append(material(name, srgb(color), rough=rough, **kind))
    return ob


def ground_at(x, y):
    return float(decor.height(np.array(x), np.array(y)))


def tree(x, y, s, crown, leaf, trunk='A97B5A', tall=1.0, fruit=None):
    """Un arbre rond, au tronc court : trois boules de feuilles."""
    z = ground_at(x, y) - 0.05
    bark(f'arbre{x:.1f}', [([(x, y, z), (x + 0.04 * s, y, z + 0.6 * s * tall), (x, y, z + 1.25 * s * tall)], [0.16 * s, 0.11 * s, 0.08 * s])], trunk)
    c = z + 1.45 * s * tall
    blobs = [(x, y, c + 0.25 * s, 0.72 * s), (x + 0.55 * s, y - 0.1, c - 0.02 * s, 0.50 * s), (x - 0.55 * s, y - 0.1, c, 0.52 * s), (x + 0.1 * s, y - 0.3 * s, c - 0.12 * s, 0.50 * s)]
    foliage(f'arbre{x:.1f}_feuilles', blobs, int(15_000 * s), 0.062, shades(crown, c - 0.5 * s, c + 0.8 * s), leaf)
    inside = material('ombre', srgb(crown[1]), rough=1)
    for b in blobs:
        ball('coeur', b[:3], b[3] * 0.86, inside)
    if fruit:
        m = material('fruit', srgb(fruit), rough=0.35, coat=0.4)
        for a, b in ((0.5, 0.05), (-0.45, 0.3), (0.05, -0.2), (0.15, 0.6), (-0.7, -0.15)):
            ball('fruit', (x + a * s, y - 0.72 * s, c + b * s), 0.085 * s, m)


def shrub(x, y, r, colors, leaf, flower=None):
    z = ground_at(x, y)
    b = [(x, y, z + r * 0.45, r * 0.8), (x + r * 0.7, y - r * 0.1, z + r * 0.3, r * 0.58), (x - r * 0.7, y - r * 0.1, z + r * 0.28, r * 0.56)]
    foliage(f'buisson{x:.1f}', b, 7_000, r * 0.11, shades(colors, z, z + r * 1.3), leaf)
    m = material('ombre', srgb(colors[1]), rough=1)
    for q in b:
        ball('coeur', q[:3], q[3] * 0.84, m)
    if flower:
        for _ in range(12):
            q = b[atelier.RNG.integers(len(b))]
            d = unit(np.array([atelier.RNG.normal(0, 0.8), -1.0, abs(atelier.RNG.normal(0.3, 0.5))])[None])[0]
            put_flower(flower, np.array(q[:3]) + d * q[3] * 1.02, d, r * 0.18)


def stalk(points, radii, color):
    line, rad = curve(points, radii, 10)
    cu = bpy.data.curves.new('tige', 'CURVE')
    cu.dimensions, cu.bevel_depth, cu.use_fill_caps = '3D', 1.0, True
    sp = cu.splines.new('POLY')
    sp.points.add(len(line) - 1)
    for q, v, r in zip(sp.points, line, rad):
        q.co, q.radius = (*v, 1), float(np.ravel(r)[0])
    o = bpy.data.objects.new('tige', cu)
    bpy.context.collection.objects.link(o)
    cu.materials.append(material('tige', srgb(color), rough=0.7))


def flowers(spots, kinds, stem='6FB455'):
    """De petites touffes de fleurs, au ras de la crête."""
    for x, y in spots:
        for _ in range(3):
            a, b = x + rand(-0.32, 0.32), y + rand(-0.25, 0.25)
            z, (me, size, tall) = ground_at(a, b), kinds[atelier.RNG.integers(len(kinds))]
            h = tall * rand(0.8, 1.2)
            stalk([(a, b, z - 0.03), (a, b, z + h * 0.5), (a + rand(-0.04, 0.04), b, z + h)], [0.014, 0.012, 0.010], stem)
            put_flower(me, (a, b, z + h), (rand(-0.3, 0.3), -0.9, 0.7), size)


def bloom(*a, **k):
    me = blossom_mesh(*a, **k)
    me.materials.append(material('petale', rough=0.5, attribute='teinte', spec=0.3, sheen=0.3))
    return me


def blade(name, base, tip, width, color, sag=0.3, fold=0.12, n=14):
    """Une grande feuille souple, de `base` à `tip`, qui retombe."""
    a, b = np.array(base, float), np.array(tip, float)
    side = unit(np.cross(b - a, [0, 1, 0.2])[None])[0]
    v = []
    for i in range(n + 1):
        t = i / n
        c = a + (b - a) * t + np.array([0, 0, sag * 4 * t * (1 - t)])
        w = width * np.sin(np.pi * min(1, 0.12 + 0.88 * t)) ** 0.8 * (1 - 0.25 * t)
        v += [c - side * w + [0, 0, -fold * w], c, c + side * w + [0, 0, -fold * w]]
    f = [q for i in range(n) for q in ((3 * i, 3 * i + 1, 3 * i + 4, 3 * i + 3), (3 * i + 1, 3 * i + 2, 3 * i + 5, 3 * i + 4))]
    me = bpy.data.meshes.new(name)
    me.from_pydata([tuple(map(float, q)) for q in v], [], f)
    me.polygons.foreach_set('use_smooth', np.ones(len(me.polygons), bool))
    ob = bpy.data.objects.new(name, me)
    bpy.context.collection.objects.link(ob)
    th = ob.modifiers.new('e', 'SOLIDIFY')
    th.thickness = 0.02
    me.materials.append(material(name, srgb(color), rough=0.55, spec=0.3))


def palm(x, y, s, green=('8BD089', '63B877')):
    z = ground_at(x, y) - 0.05
    top = (x + 0.45 * s, y, z + 2.1 * s)
    bark(f'palmier{x:.1f}', [([(x, y, z), (x + 0.08 * s, y, z + 0.9 * s), top], [0.15 * s, 0.10 * s, 0.09 * s])], 'C79A68')
    for i, a in enumerate(np.linspace(-0.25, np.pi + 0.25, 7)):
        blade('palme', top, (top[0] + 1.05 * s * math.cos(a), y - 0.25 + 0.12 * (i % 2), top[2] - 0.28 * s + 0.62 * s * math.sin(a)), 0.15 * s, green[i % 2], sag=0.22 * s)
    for a in (-0.09, 0.08):
        ball('coco', (top[0] + a * s, y - 0.12, top[2] - 0.10 * s), 0.095 * s, material('coco', srgb('9A6B45'), rough=0.6))


def toadstool(x, y, s, cap='F4796B', foot='FFF1DE'):
    z = ground_at(x, y)
    clay_of('pied', lambda p: round_cone(p, (x, y, z), (x, y, z + 0.75 * s), 0.20 * s, 0.15 * s), (x - 0.3 * s, y - 0.3 * s, z - 0.25 * s), (x + 0.3 * s, y + 0.3 * s, z + 0.95 * s), 0.03 * s, foot, sss=0.2)
    c = z + 0.78 * s
    hat = mesh_from_field('chapeau', lambda p: np.maximum(ellipsoid(p, (x, y, c), (0.62 * s, 0.62 * s, 0.48 * s)), c - 0.02 * s - p[..., 2]) - 0.05 * s, (x - 0.72 * s, y - 0.72 * s, c - 0.12 * s), (x + 0.72 * s, y + 0.72 * s, c + 0.6 * s), 0.018 * s, scale=1)

    def dots(v):
        q = (v - np.array([x, y, c])) / s
        col = np.tile(C(cap), (len(v), 1))
        for a, b, r in ((0, 0.30, 0.10), (-0.32, 0.17, 0.085), (0.33, 0.19, 0.09), (-0.13, 0.08, 0.05), (0.14, 0.07, 0.05)):
            on = np.clip((r - np.hypot(q[:, 0] - a, q[:, 2] - b)) / 0.02 + 0.5, 0, 1) * (q[:, 1] < 0.05)
            col = col * (1 - on[:, None]) + np.array(C('FFF6EA')) * on[:, None]
        return col
    paint(hat, dots)
    hat.data.materials.append(material('chapeau', rough=0.45, coat=0.2, attribute='teinte'))


def balloon(x, y, z, s, colors):
    """Une montgolfière rayée."""
    env = mesh_from_field('ballon', lambda p: union(ellipsoid(p, (x, y, z), (0.62 * s, 0.62 * s, 0.66 * s)), round_cone(p, (x, y, z - 0.2 * s), (x, y, z - 0.82 * s), 0.42 * s, 0.15 * s), 0.15 * s), (x - 0.8 * s, y - 0.8 * s, z - 1.1 * s), (x + 0.8 * s, y + 0.8 * s, z + 0.8 * s), 0.025 * s, scale=1)

    def stripes(v):
        k = np.floor((np.arctan2(v[:, 0] - x, -(v[:, 1] - y)) / (2 * np.pi) * 10) + 0.5).astype(int) % 2
        return np.where(k[:, None] == 0, C(colors[0]), C(colors[1]))
    paint(env, stripes)
    env.data.materials.append(material('toile', rough=0.55, attribute='teinte', sheen=0.2))
    clay_of('nacelle', lambda p: np.max(np.abs(p - np.array([x, y, z - 1.32 * s])) - np.array([0.13, 0.13, 0.10]) * s, -1) - 0.03 * s, (x - 0.25 * s, y - 0.25 * s, z - 1.55 * s), (x + 0.25 * s, y + 0.25 * s, z - 1.1 * s), 0.02 * s, 'C98F55')
    for a in (-1, 1):
        stalk([(x + 0.13 * a * s, y - 0.1, z - 1.22 * s), (x + 0.135 * a * s, y - 0.1, z - 1.05 * s), (x + 0.14 * a * s, y - 0.1, z - 0.88 * s)], [0.012 * s] * 3, '9A6B45')


# ---- Ce qui pousse dans chaque pays : (près, loin) ----

def along(first, last, count, jitter=0.35):
    return [x + rand(-jitter, jitter) for x in np.linspace(first, last, count)]


def slot(k, shift=0.0):
    """Le milieu entre deux arrêts de Léo : c'est là que poussent les choses."""
    return STEP * (k + 0.5) + shift


def grove(leaf, crowns, trunk='A97B5A', fruit=None):
    """Quelques arbres bien espacés : jamais plus de deux à la fois autour de Léo."""
    for i, (k, s) in enumerate(((0, 1.12), (2, 0.92), (3, 1.18), (5, 0.95), (6, 1.12))):
        tree(slot(k), 1.7, s, crowns[i % len(crowns)], leaf, trunk, fruit=fruit)


CREST = [(slot(1, 0.75), 0.7), (slot(2, 1.25), 0.7), (slot(4, -0.8), 0.7), (slot(5, 1.3), 0.7), (slot(7, 1.2), 0.6)]


def near_things(name, p, leaf):
    daisy, pink, sunny = bloom('marguerite', 11, 'FFFFFF', 'FFC22E', 0.5, 0.17), bloom('rose', 5, 'FF9CC2', 'FFD35A', 0.48, 0.36), bloom('bouton', 6, 'FFC93A', 'E8902A', 0.46, 0.3)
    if name == 'printemps':
        grove(leaf, [('FFDCE8', 'FBAECB', 'FFF3F7'), ('BFE79A', '95D084')])
        flowers(CREST, [(daisy, 0.12, 0.2), (pink, 0.11, 0.17)])
        shrub(slot(1), 1.3, 0.52, ('B7E58C', '86CB72'), leaf, pink)
        shrub(slot(4, 0.2), 1.3, 0.48, ('B7E58C', '86CB72'), leaf, daisy)
    elif name == 'ete':
        grove(leaf, [('BDEB8E', '7FCD72', 'DDF6AE'), ('A6DC86', '74C070')], fruit='F0463C')
        flowers(CREST, [(daisy, 0.12, 0.2), (bloom('coquelicot', 5, 'F4573F', '43303A', 0.5, 0.46, cup=0.5), 0.12, 0.22)])
        shrub(slot(1), 1.3, 0.52, ('9EDB7C', '66BD62'), leaf, daisy)
        shrub(slot(4, 0.2), 1.3, 0.48, ('9EDB7C', '66BD62'), leaf, pink)
    elif name == 'automne':
        grove(leaf, [('FFDC72', 'F5B145', 'FFECA6'), ('F7B06C', 'DE7F50', 'FFD08A')], trunk='94694E')
        for x, s in ((slot(1, 0.55), 0.62), (slot(1, 1.05), 0.40), (slot(4, -0.5), 0.60), (slot(4, 0.05), 0.42), (slot(5, 1.1), 0.36)):
            toadstool(x, 0.8, s, cap='E9452F')
        shrub(slot(1, -0.5), 1.3, 0.48, ('F2A763', 'D9774C'), leaf)
        shrub(slot(4, 0.9), 1.3, 0.40, ('F2A763', 'D9774C'), leaf)
    elif name == 'hiver':
        for x, h in ((slot(0), 2.7), (slot(1, -0.45), 2.0), (slot(1, 0.55), 1.4), (slot(3), 2.9), (slot(4, 0.5), 1.7), (slot(5), 2.3), (slot(6), 2.6)):
            fir(f'sapin{x}', x, 1.7, h, leaf, True, ('7DC0A0', '58A486'), n=16_000)
        snowman(slot(2), 0.9)
        snowman(slot(4, -0.5), 0.9)
    elif name == 'plage':
        for x, s in ((slot(0, -0.3), 1.15), (slot(3, -0.3), 1.2), (slot(6, -0.7), 1.1), (slot(6, 0.5), 0.8)):
            palm(x, 1.6, s)
        for x, c in ((slot(1), ('F4796B', 'FFF6EA')), (slot(4), ('5E9BF0', 'FFF6EA'))):
            parasol(x, 1.4, 1.0, c)
        castle(slot(2), 1.0, 0.8)
        castle(slot(5), 1.0, 0.8)
        for x in (slot(0, 1.0), slot(3, 1.1), slot(6, 1.35)):
            shell(x, 0.6, 0.22, 'FF9C86')
    elif name == 'champignons':
        for x, s, c in ((slot(0, -0.2), 1.6, 'F4796B'), (slot(0, 0.95), 0.8, 'FFB05C'), (slot(1), 1.15, 'FFB05C'), (slot(3, -0.2), 1.7, 'F4796B'), (slot(3, 1.0), 0.8, 'F9A0A8'), (slot(4), 1.25, 'FFB05C'), (slot(6, -0.2), 1.6, 'F4796B'), (slot(6, 0.95), 0.8, 'F9A0A8')):
            toadstool(x, 1.5, s, cap=c)
        flowers(CREST, [(daisy, 0.11, 0.18)], stem='C98A6E')
        shrub(slot(2), 1.3, 0.50, ('FFB79E', 'F0907A'), leaf, daisy)
        shrub(slot(5), 1.3, 0.50, ('FFB79E', 'F0907A'), leaf, daisy)
    elif name == 'jungle':
        for x, s in ((slot(0, -0.3), 1.15), (slot(3, -0.3), 1.2), (slot(6, -0.3), 1.1)):
            palm(x, 1.7, s, ('6CCBA9', '4DB293'))
        for x, s in ((slot(1), 1.05), (slot(2, -0.4), 0.7), (slot(2, 0.6), 0.9), (slot(4), 1.05), (slot(5, 0.3), 0.85), (slot(6, 0.95), 0.55)):
            for i, a in enumerate(np.linspace(0.25, np.pi - 0.25, 6)):
                z = ground_at(x, 1.2)
                blade('feuille', (x, 1.2, z - 0.05), (x + 1.0 * s * math.cos(a), 1.0 - 0.1 * (i % 2), z + 1.15 * s * math.sin(a)), 0.24 * s, ('67C9A9', '4FB796', '8ADAB4')[i % 3], sag=0.10 * s)
    elif name == 'lavande':
        for x, h in ((slot(0, -0.35), 2.6), (slot(0, 0.65), 1.8), (slot(3), 2.7), (slot(6, -0.35), 2.5), (slot(6, 0.65), 1.7)):
            cypress(x, 1.7, h, leaf, ('B4DCC2', '8FC6A8'))
        tufts = [lavender_mesh(0.62) for _ in range(3)]
        for k in range(8):
            for shift in (-0.95, 0.0, 0.95) if k in (1, 2, 4, 5) else (-1.15, 1.2) if k != 7 else ():
                lavender(slot(k, shift + rand(-0.08, 0.08)), 1.1 + rand(-0.15, 0.15), tufts[int(atelier.RNG.integers(3))])
    elif name == 'cerisiers':
        grove(leaf, [('FFDCE8', 'FBAECB', 'FFF3F7'), ('FFC4DA', 'F7A0C4', 'FFE4EE')])
        flowers(CREST, [(daisy, 0.12, 0.18), (pink, 0.11, 0.16)], stem='8FBF7A')
        shrub(slot(1), 1.3, 0.52, ('FFD0E1', 'F7A9CA'), leaf, daisy)
        shrub(slot(4, 0.2), 1.3, 0.48, ('FFD0E1', 'F7A9CA'), leaf, daisy)
    elif name == 'tournesols':
        big = bloom('tournesol', 13, 'FFC52E', '8A5A33', 0.5, 0.2, cup=0.1)
        for x, h in ((slot(0, -0.7), 1.5), (slot(0), 1.95), (slot(0, 0.75), 1.45), (slot(3, -0.4), 1.9), (slot(3, 0.4), 1.5), (slot(5, -0.7), 1.45), (slot(5), 1.9), (slot(5, 0.75), 1.5)):
            sunflower(x, 1.3, h, big)
        for x, s in ((slot(1), 1.0), (slot(4), 1.12), (slot(6), 0.95)):
            tree(x, 1.7, s, ('C4E88C', '95CC68', 'E2F6B4'), leaf)
        shrub(slot(2), 1.3, 0.5, ('C4E88C', '95CC68'), leaf, daisy)
        flowers(CREST, [(daisy, 0.12, 0.2), (sunny, 0.10, 0.16)])
    elif name == 'ballons':
        for k, s in ((0, 1.1), (3, 1.15), (6, 1.05)):
            tree(slot(k), 1.7, s, ('CFE6FB', 'A3CBF2', 'EAF5FF'), leaf, trunk='9A93BE')
        for x, h, c in ((slot(1, -0.45), 1.5, 'FFC940'), (slot(1, 0.5), 1.15, 'FF9C86'), (slot(4, -0.45), 1.15, 'B9A6F3'), (slot(4, 0.5), 1.5, 'FFC940')):
            pinwheel(x, 1.2, h, c)
        shrub(slot(2), 1.3, 0.5, ('CFE6FB', 'A3CBF2'), leaf, daisy)
        shrub(slot(5), 1.3, 0.5, ('CFE6FB', 'A3CBF2'), leaf, pink)
        flowers(CREST, [(daisy, 0.12, 0.18)], stem='6F9FD0')
    elif name == 'doux':
        for k, s in ((0, 1.1), (2, 0.9), (3, 1.15), (5, 0.95), (6, 1.05)):
            tree(slot(k), 1.7, s, ('F4F4F4', 'C9C9C9', 'FFFFFF'), leaf, trunk='A8A8A8')
        for k in (1, 4, 7):
            shrub(slot(k), 1.3, 0.52, ('F0F0F0', 'C4C4C4'), leaf)
        return
    house(slot(7), 1.9, name == 'hiver', False)


def castle(x, y, s):
    """Un petit château de sable."""
    z = ground_at(x, y) - 0.05
    sand = material('sable', srgb('F0C983'), rough=0.95)
    for dx, h, r in ((-0.42, 0.62, 0.22), (0.42, 0.62, 0.22), (0.0, 0.92, 0.27)):
        clay_of('tour', lambda p, dx=dx, h=h, r=r: round_cone(p, (x + dx * s, y, z), (x + dx * s, y, z + h * s), r * 1.12 * s, r * 0.92 * s), (x + (dx - 0.4) * s, y - 0.4 * s, z - 0.2), (x + (dx + 0.4) * s, y + 0.4 * s, z + (h + 0.4) * s), 0.03 * s, 'F2CD88', rough=0.95)
    top = z + 1.14 * s
    stalk([(x, y, top), (x, y, top + 0.18 * s), (x, y, top + 0.36 * s)], [0.018 * s] * 3, '9A6B45')
    me = bpy.data.meshes.new('fanion')
    me.from_pydata([(x, y, top + 0.36 * s), (x, y, top + 0.16 * s), (x + 0.26 * s, y, top + 0.26 * s)], [], [(0, 1, 2)])
    ob = bpy.data.objects.new('fanion', me)
    bpy.context.collection.objects.link(ob)
    me.materials.append(material('fanion', srgb('F4796B'), rough=0.7))


def parasol(x, y, s, colors):
    z = ground_at(x, y)
    stalk([(x, y, z - 0.1), (x + 0.06 * s, y, z + 0.8 * s), (x + 0.12 * s, y, z + 1.7 * s)], [0.035 * s] * 3, 'FFF6EA')
    c = np.array([x + 0.12 * s, y, z + 1.25 * s])
    top = mesh_from_field('toile', lambda p: np.maximum(np.abs(ellipsoid(p, c, (0.95 * s, 0.95 * s, 0.62 * s))) - 0.03 * s, c[2] + 0.10 * s - p[..., 2]), c + np.array([-1.05, -1.05, 0]) * s, c + np.array([1.05, 1.05, 0.75]) * s, 0.02 * s, scale=1)

    def stripes(v):
        k = np.floor(np.arctan2(v[:, 0] - c[0], -(v[:, 1] - c[1])) / (2 * np.pi) * 12 + 0.5).astype(int) % 2
        return np.where(k[:, None] == 0, C(colors[0]), C(colors[1]))
    paint(top, stripes)
    top.data.materials.append(material('toile', rough=0.7, attribute='teinte'))


def shell(x, y, r, color):
    """Une étoile de mer posée sur le sable."""
    z = ground_at(x, y)
    for k in range(5):
        a = 2 * np.pi * k / 5 + 0.3
        b = np.array([x + r * math.cos(a), y + r * math.sin(a), z + 0.03])
        clay_of('etoile', lambda p, b=b: round_cone(p, (x, y, z + 0.05), tuple(b), r * 0.36, r * 0.14), (x - 1.4 * r, y - 1.4 * r, z - 0.1), (x + 1.4 * r, y + 1.4 * r, z + 0.2), 0.025, color)


def cypress(x, y, h, leaf, colors):
    z = ground_at(x, y)
    blobs = [(x, y, z + h * t, h * r) for t, r in ((0.16, 0.13), (0.30, 0.15), (0.46, 0.14), (0.62, 0.115), (0.77, 0.085), (0.90, 0.05))]
    foliage(f'cypres{x:.1f}', blobs, 11_000, 0.055, shades(colors, z, z + h), leaf)
    m = material('ombre', srgb(colors[1]), rough=1)
    for b in blobs:
        ball('coeur', b[:3], b[3] * 0.86, m)


def lavender_mesh(s):
    """Une touffe de lavande : des épis en éventail, d'une seule pièce, pour la recopier."""
    v, f, c = [], [], []
    u, w = np.meshgrid(np.linspace(0, np.pi, 6), np.linspace(0, 2 * np.pi, 8, endpoint=False), indexing='ij')
    ball_ = np.stack([np.sin(u) * np.cos(w), np.sin(u) * np.sin(w), np.cos(u)], -1).reshape(-1, 3)
    quads = [(8 * i + j, 8 * i + (j + 1) % 8, 8 * i + 8 + (j + 1) % 8, 8 * i + 8 + j) for i in range(5) for j in range(8)]

    def put(center, size, color):
        k = len(v)
        v.extend((ball_ * size + center).tolist())
        f.extend([tuple(k + i for i in q) for q in quads])
        c.extend([C(color)] * len(ball_))
    for i, a in enumerate(np.linspace(-0.75, 0.75, 9)):
        tip = np.array([s * 0.75 * math.sin(a), rand(-0.12, 0.12), s * (0.62 + 0.36 * math.cos(a) + rand(-0.06, 0.06))])
        for t in np.linspace(0, 1, 44):
            put(tip * t, 0.013, '8DBE8A')
        for k in range(5):
            put(tip * (0.92 + 0.055 * k), 0.052 - 0.006 * k, '8E6FE0' if (i + k) % 2 else 'AB90F0')
    me = bpy.data.meshes.new('lavande')
    me.from_pydata(v, [], f)
    me.polygons.foreach_set('use_smooth', np.ones(len(f), bool))
    me.attributes.new('teinte', 'FLOAT_COLOR', 'POINT').data.foreach_set('color', np.column_stack([np.array(c), np.ones(len(c))]).ravel())
    me.materials.append(material('lavande', rough=0.8, attribute='teinte'))
    return me


def lavender(x, y, me):
    o = bpy.data.objects.new('lavande', me)
    o.location, o.scale = (x, y, ground_at(x, y) - 0.03), [rand(0.88, 1.12)] * 3
    bpy.context.collection.objects.link(o)


def sunflower(x, y, h, me):
    z = ground_at(x, y)
    stalk([(x, y, z - 0.05), (x + 0.04, y, z + h * 0.5), (x, y, z + h)], [0.035, 0.032, 0.028], '7DBB52')
    for a, k in ((1, 0.35), (-1, 0.5)):
        blade('feuille', (x, y, z + h * k), (x + 0.42 * a, y - 0.1, z + h * k + 0.16), 0.13, '8CCB5E', sag=0.06)
    put_flower(me, (x, y - 0.04, z + h), (rand(-0.15, 0.15), -1, 0.18), 0.42)


def pinwheel(x, y, h, color):
    """Un moulin à vent en papier."""
    z = ground_at(x, y)
    stalk([(x, y, z - 0.05), (x, y, z + h * 0.5), (x, y, z + h)], [0.026] * 3, 'FFFFFF')
    c = np.array([x, y - 0.06, z + h])
    for k in range(4):
        a = np.pi / 2 * k + 0.35
        r, n = np.array([math.cos(a), 0, math.sin(a)]), np.array([-math.sin(a), 0, math.cos(a)])
        for side, tone in ((0, color), (1, 'FFFFFF')):
            q = [c, c + r * 0.46, c + r * 0.34 + n * 0.30 - np.array([0, 0.10, 0])] if side == 0 else [c - np.array([0, 0.012, 0]), c + r * 0.34 + n * 0.30 - np.array([0, 0.112, 0]), c + n * 0.13 + r * 0.05 - np.array([0, 0.10, 0])]
            me = bpy.data.meshes.new('aile')
            me.from_pydata([tuple(map(float, v)) for v in q], [], [(0, 1, 2)])
            ob = bpy.data.objects.new('aile', me)
            bpy.context.collection.objects.link(ob)
            me.materials.append(material('aile', srgb(tone), rough=0.6))
    ball('moyeu', tuple(c - np.array([0, 0.12, 0])), 0.05, material('moyeu', srgb('FF9C86'), rough=0.4))


def far_things(name, p, leaf):
    snow = name == 'hiver'
    if name == 'plage':
        island(6.4, 4.4, leaf)
        island(17.5, 4.4, leaf)
        for x in (1.6, 11.8, 22.4):
            boat(x, 3.4)
        return
    pale = tuple('%02X%02X%02X' % tuple(int(round((0.45 * a + 0.55 * b) * 255)) for a, b in zip(C_hex(w), C_hex(f))) for w, f in zip(p['woods'], p['far']))
    for x in along(0.6, 24.2, 11, 0.7):
        y = 3 + rand(-0.6, 0.6)
        r = rand(0.32, 0.50)
        if snow or atelier.RNG.random() < 0.25:
            fir(f'loin{x:.1f}', x, y, r * 3.0, leaf, snow, pale if not snow else ('A9D0C4', '8DBBB0'), n=2_600)
        else:
            z = ground_at(x, y)
            blobs = [(x, y, z + r * 0.9, r), (x + r * 0.8, y, z + r * 0.55, r * 0.7)]
            foliage(f'loin{x:.1f}', blobs, 2_200, r * 0.15, shades(pale, z, z + 2 * r), leaf)
            for b in blobs:
                ball('coeur', b[:3], b[3] * 0.88, material('ombre', srgb(pale[1]), rough=1))
    if name == 'ballons':
        for x, z, s, c in ((3.4, 2.0, 0.62, ('FF9C86', 'FFF1E8')), (10.6, 1.75, 0.5, ('FFC940', 'FFF6DD')), (17.8, 2.0, 0.62, ('B9A6F3', 'F4EFFF')), (24.2, 1.8, 0.5, ('8CD6B4', 'F0FBF5'))):
            balloon(x, 2.0, z, s, c)


def C_hex(h):
    return [int(h[k:k + 2], 16) / 255 for k in (0, 2, 4)]


def island(x, y, leaf):
    clay_of('ile', lambda p: ellipsoid(p, (x, y, -0.05), (1.5, 0.6, 0.36)), (x - 1.6, y - 0.7, -0.5), (x + 1.6, y + 0.7, 0.45), 0.05, 'F6DDA0')
    decor.height, keep = (lambda a, b: np.full(np.shape(a), 0.24)), decor.height
    palm(x - 0.3, y, 0.62)
    palm(x + 0.5, y, 0.46)
    decor.height = keep


def boat(x, y):
    z = 0.02
    clay_of('coque', lambda p: np.maximum(ellipsoid(p, (x, y, z + 0.18), (0.40, 0.18, 0.24)), p[..., 2] - z - 0.16), (x - 0.5, y - 0.3, z - 0.15), (x + 0.5, y + 0.3, z + 0.25), 0.02, 'F4796B')
    for a, w, h, t in ((0.03, 0.34, 0.75, 'FFFDF6'), (-0.03, -0.24, 0.58, 'FFD873')):
        me = bpy.data.meshes.new('voile')
        me.from_pydata([(x + a, y, z + 0.22), (x + a + w, y, z + 0.22), (x + a, y, z + 0.22 + h)], [], [(0, 1, 2)])
        ob = bpy.data.objects.new('voile', me)
        bpy.context.collection.objects.link(ob)
        me.materials.append(material('voile', srgb(t), rough=0.8))


def sea(x, y):
    return 0.0 * x


def view(plan, per):
    low, high = PLANS[plan]
    a = math.radians(TILT)
    ca = bpy.data.cameras.new('camera')
    ca.type, ca.ortho_scale, ca.clip_end, ca.sensor_fit = 'ORTHO', LONG, 400, 'HORIZONTAL'
    o = bpy.data.objects.new('camera', ca)
    middle_ = (low + high) / 2
    up, back = np.array([0, math.sin(a), math.cos(a)]), np.array([0, -math.cos(a), math.sin(a)])
    o.location = np.array([LONG / 2, 0, 0]) + up * middle_ + back * 60
    o.rotation_euler = (math.pi / 2 - a, 0, 0)
    bpy.context.collection.objects.link(o)
    bpy.context.scene.camera = o


def loop():
    """Pose à gauche et à droite une copie de toute la scène : ce qui sort d'un bord rentre par l'autre, ombres comprises."""
    all_ = bpy.data.collections.new('monde')
    for o in list(bpy.context.scene.collection.all_objects):
        for c in o.users_collection:
            c.objects.unlink(o)
        all_.objects.link(o)
    bpy.context.scene.collection.children.link(all_)
    for side in (-1, 1):
        e = bpy.data.objects.new('copie', None)
        e.instance_type, e.instance_collection, e.location = 'COLLECTION', all_, (side * LONG, 0, 0)
        bpy.context.scene.collection.objects.link(e)


def main():
    out, name, plan = sys.argv[1:4]
    per, samples = int(sys.argv[4]) if len(sys.argv) > 4 else 90, int(sys.argv[5]) if len(sys.argv) > 5 else 20
    low, high = PLANS[plan]
    t0 = time.time()
    sc = scene(round(LONG * per), round((high - low) * per), samples)
    sc.render.threads = int(os.environ.get('FILS', 4))
    atelier.RNG = np.random.default_rng(7)
    p = LANDS[name]
    decor.GLOW = 0.22 if name == 'hiver' else 0.12
    leaf = leaf_material()
    if plan == 'pres':
        decor.height = near_height
        surface('sol', near_height, -26, 4, p['near'])
        near_things(name, p, leaf)
    elif name == 'plage':
        decor.height = sea
        surface('mer', sea, -5, 5.5, p['far'], rough=0.35)
        far_things(name, p, leaf)
    else:
        decor.height = far_height
        surface('loin2', farther_height, 4, 10, [('%02X%02X%02X' % tuple(int(round((0.55 * a + 0.45) * 255)) for a in C_hex(h))) for h in p['far']])
        surface('loin', far_height, -4, 6, p['far'])
        far_things(name, p, leaf)
    loop()
    lights('hiver' if name == 'hiver' else 'automne' if name in ('automne', 'champignons', 'plage') else 'printemps', False)
    view(plan, per)
    render(f'{out}/{name}_{plan}.png')
    print(name, plan, round(time.time() - t0, 1), 's', flush=True)


if __name__ == '__main__':
    main()

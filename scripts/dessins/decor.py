"""Le paysage de l'accueil : quatre saisons, le jour et la nuit. Léo se tient en (0, 0, 0) et mesure 2,4 ; le ciel reste transparent."""
import sys, time
import numpy as np
sys.path.insert(0, __file__.rsplit('/', 1)[0])
import atelier
from atelier import *
from mathutils import Vector, Euler
from bpy_extras.object_utils import world_to_camera_view

C = lambda h: np.array(srgb(h)[:3])
SEASONS = {
    'printemps': dict(near=('CDEFA0', 'ACDF84'), mid=('D3F0B0', 'BDE5A0'), far=('CFEDBE', 'CFE9E2'), crown=('FFDCE8', 'FBAECB', 'FFF3F7'), bush=('B7E58C', '86CB72'), woods=('B0DF9A', '94CF90'), trunk='A97B5A'),
    'ete': dict(near=('BFE88A', '98D56C'), mid=('C8EC9E', 'ABDD8C'), far=('C4E8B4', 'C2E3DC'), crown=('BDEB8E', '7FCD72', 'DDF6AE'), bush=('9EDB7C', '66BD62'), woods=('9AD68A', '7CC488'), trunk='9C6F50'),
    'automne': dict(near=('E2E29A', 'C6CD80'), mid=('EFE6AC', 'E0D392'), far=('F3E8CC', 'E8E0D6'), crown=('FFDC72', 'F5B145', 'FFECA6'), bush=('F2A763', 'D9774C'), woods=('F3C27E', 'E5A272'), trunk='94694E'),
    'hiver': dict(near=('F3F8FF', 'E1ECFC'), mid=('EFF5FE', 'DCE8FA'), far=('E4EDFB', 'D3E1F5'), crown=None, bush=('7FBF8E', '5D9F7C'), woods=('EEF5FD', 'CFE0F2'), trunk='8F6D5A'),
}


def near(x, y):
    front = -(0.10 * np.abs(y) + 0.066 * y ** 2)
    return np.where(y < 0, front, -0.10 * y ** 2) - 0.018 * x ** 2 + 0.06 * np.sin(x * 1.3 + 0.5) * np.sin(y * 0.9)


def middle(x, y):
    return 0.16 + 0.34 * np.sin(x * 0.42 - 0.75) - 0.045 * (y - 10) ** 2


def far(x, y):
    return 0.52 + 0.30 * np.sin(x * 0.33 + 1.9) + 0.12 * np.sin(x * 0.8) - 0.016 * (y - 24) ** 2


def farther(x, y):
    return 0.55 + 0.35 * np.sin(x * 0.26 - 0.4) - 0.01 * (y - 40) ** 2


def height(x, y):
    a = near(x, y)
    for h, k in ((middle, 0.35), (far, 0.5), (farther, 0.6)):
        b = h(x, y)
        t = np.clip(0.5 + 0.5 * (b - a) / k, 0, 1)
        a = a + (b - a) * t + k * t * (1 - t)
    return a


def ground(p, snow):
    xs, ys = np.arange(-14, 18, 0.12), np.concatenate([np.arange(-9, 6, 0.10), np.arange(6, 48, 0.25)])
    X, Y = np.meshgrid(xs, ys, indexing='ij')
    Z = height(X, Y)
    n, m = X.shape
    i = np.arange((n - 1) * (m - 1))
    a = i // (m - 1) * m + i % (m - 1)
    me = bpy.data.meshes.new('sol')
    me.from_pydata(np.stack([X, Y, Z], -1).reshape(-1, 3).tolist(), [], np.stack([a, a + m, a + m + 1, a + 1], 1).tolist())
    me.polygons.foreach_set('use_smooth', np.ones(len(me.polygons), bool))
    ob = bpy.data.objects.new('sol', me)
    bpy.context.collection.objects.link(ob)
    paint(ob, lambda v: soil(p, v))
    ob.data.materials.append(material('sol', rough=0.9 if not snow else 0.6, attribute='teinte', spec=0.1, sss=0.25 if snow else 0, sss_scale=0.15))
    return ob


def soil(p, v, n=None):
    """La couleur du sol : trois plans, de plus en plus pâles vers l'horizon."""
    x, y = v[:, 0], v[:, 1]
    w = 0.5 + 0.25 * np.sin(x * 1.1 + 0.6 * np.sin(y * 0.8)) + 0.25 * np.sin(y * 1.4 + x * 0.35 + 1)
    c = blend(C(p['near'][1]), C(p['near'][0]), w)
    m = blend(C(p['mid'][1]), C(p['mid'][0]), w)
    f = blend(C(p['far'][0]), C(p['far'][1]), step(20, 40, y))
    t = step(3.2, 5.6, y)[:, None]
    c = c * (1 - t) + m * t
    t = step(13.5, 17, y)[:, None]
    return c * (1 - t) + f * t


GLOW = 0.0


def leaf_material():
    m = material('feuille', rough=0.55, attribute='teinte', spec=0.25)
    nt = m.node_tree
    b, out = nt.nodes['Principled BSDF'], nt.nodes['Material Output']
    at = next(n for n in nt.nodes if n.type == 'ATTRIBUTE')
    tr, mix = nt.nodes.new('ShaderNodeBsdfTranslucent'), nt.nodes.new('ShaderNodeMixShader')
    mix.inputs[0].default_value = 0.35
    nt.links.new(at.outputs['Color'], tr.inputs['Color'])
    nt.links.new(b.outputs[0], mix.inputs[1])
    nt.links.new(tr.outputs[0], mix.inputs[2])
    nt.links.new(mix.outputs[0], out.inputs[0])
    # Un soupçon de lumière propre : le cœur du feuillage, ou la neige qu'il porte, ne vire pas au gris.
    nt.links.new(at.outputs['Color'], b.inputs['Emission Color'])
    b.inputs['Emission Strength'].default_value = GLOW
    return m


def foliage(name, blobs, count, size, color, mat, droop=0.0, wide=0.72):
    """Un feuillage : des milliers de petites feuilles bombées sur des boules. `color(position, normale)`."""
    blobs = np.array(blobs, float)
    r = blobs[:, 3]
    who = atelier.RNG.choice(len(blobs), count, p=r ** 2 / (r ** 2).sum())
    n = unit(atelier.RNG.normal(size=(count, 3)))
    pos = blobs[who, :3] + n * (r[who] * (0.86 + 0.20 * atelier.RNG.random(count)))[:, None]
    # Une feuille enfouie dans la boule voisine ne se verrait pas.
    keep = np.ones(count, bool)
    for i, b in enumerate(blobs):
        keep &= (who == i) | (np.linalg.norm(pos - b[:3], axis=1) > b[3] * 0.80)
    n, pos = n[keep], pos[keep]
    k = len(pos)
    face = unit(n + atelier.RNG.normal(0, 0.38, (k, 3)))
    down = unit(np.array([0, 0, -1.0 - droop]) + atelier.RNG.normal(0, 0.5, (k, 3)))
    u = unit(down - (down * face).sum(1, keepdims=True) * face)
    v = np.cross(face, u)
    s = (size * (0.7 + 0.6 * atelier.RNG.random(k)))[:, None]
    shape = [(-1, 0, 0), (-0.45, 0.8, 0.16), (0.35, 0.75, 0.10), (1, 0, -0.28), (0.35, -0.75, 0.10), (-0.45, -0.8, 0.16)]
    verts = np.stack([pos + s * (a * u + b * wide * v + c * face) for a, b, c in shape], 1).reshape(-1, 3)
    i = np.arange(k)[:, None] * 6
    faces = np.concatenate([i + np.array([[0, 1, 2, 3]]), i + np.array([[0, 3, 4, 5]])])
    me = bpy.data.meshes.new(name)
    me.from_pydata(verts.tolist(), [], faces.tolist())
    col = np.clip(color(pos, n) * (0.94 + 0.12 * atelier.RNG.random((k, 1))), 0, 1)
    at = me.attributes.new('teinte', 'FLOAT_COLOR', 'POINT')
    at.data.foreach_set('color', np.repeat(np.column_stack([col, np.ones(k)]), 6, axis=0).reshape(-1).astype(np.float32))
    ob = bpy.data.objects.new(name, me)
    bpy.context.collection.objects.link(ob)
    me.materials.append(mat)
    return ob


def shades(colors, lo, hi, mix=0.3):
    """Du sombre (dessous) au clair (dessus), avec quelques feuilles d'une troisième teinte."""
    a = [C(c) for c in colors]
    def f(p, n):
        t = step(lo, hi, p[:, 2]) * 0.6 + (0.5 + 0.5 * n[:, 2]) * 0.4
        c = blend(a[1], a[0], t)
        if len(a) > 2:
            on = (atelier.RNG.random(len(p)) < mix * t)[:, None]
            c = np.where(on, a[2], c)
        return c
    return f


def bark(name, lines, color, snow=False):
    fields = [curve(pts, rad, 18) for pts, rad in lines]
    lo = np.min([np.min(np.array(l) - np.array(r)[:, None], 0) for l, r in fields], 0) - 0.05
    hi = np.max([np.max(np.array(l) + np.array(r)[:, None], 0) for l, r in fields], 0) + 0.05

    def f(p):
        d = None
        for l, r in fields:
            e = tube(p, l, r)
            d = e if d is None else union(d, e, 0.06)
        return d + 0.010 * np.sin(p[..., 0] * 38 + 2 * np.sin(p[..., 2] * 5)) * np.sin(p[..., 1] * 31)

    ob = mesh_from_field(name, f, lo, hi, 0.035, scale=1)
    base = C(color)
    def col(v):
        c = blend(base * 0.72, base * 1.15, 0.5 + 0.5 * np.sin(v[:, 0] * 40 + 2 * np.sin(v[:, 2] * 5)))
        return c
    paint(ob, col)
    ob.data.materials.append(material('ecorce', rough=0.85, attribute='teinte', spec=0.1))
    if snow:
        me = ob.data
        nn = np.empty(len(me.vertices) * 3, np.float32)
        me.vertex_normals.foreach_get('vector', nn)
        up = step(0.25, 0.6, nn.reshape(-1, 3)[:, 2])[:, None]
        v, _ = arrays(ob)
        c = col(v) * (1 - up) + up
        ob.data.attributes['teinte'].data.foreach_set('color', np.column_stack([np.clip(c, 0, 1), np.ones(len(c))]).reshape(-1).astype(np.float32))
    return ob


def big_tree(p, leaf, snow):
    x, y = -1.95, 2.3
    z = float(height(np.array(x), np.array(y))) - 0.1
    trunk = [([(x, y, z), (x + 0.05, y, z + 0.7), (x - 0.02, y, z + 1.4), (x, y, z + 2.1)], [0.27, 0.17, 0.15, 0.08]),
             ([(x, y, z + 0.95), (x + 0.35, y - 0.1, z + 1.35), (x + 0.62, y - 0.1, z + 1.8)], [0.10, 0.08, 0.04]),
             ([(x, y, z + 1.05), (x - 0.35, y - 0.1, z + 1.38), (x - 0.65, y, z + 1.8)], [0.10, 0.08, 0.04])]
    for a in (-1, -0.3, 0.6, 1.2):
        trunk.append(([(x, y, z + 0.22), (x + 0.22 * a, y - 0.16, z + 0.06), (x + 0.42 * a, y - 0.3, z - 0.02)], [0.12, 0.08, 0.03]))
    if p['crown'] is None:
        fir('arbre', x - 0.02, y, 3.75, leaf, True, ('6DB894', '4C9A7B'), n=26_000)
        return
    bark('arbre', trunk, p['trunk'])
    cz = z + 2.15
    blobs = [(0, 0, 0.25, 0.86), (0.72, -0.15, -0.12, 0.62), (-0.75, -0.1, -0.10, 0.66), (0.42, -0.35, 0.55, 0.60), (-0.42, -0.35, 0.62, 0.60),
             (0, -0.55, -0.2, 0.62), (0.98, 0.2, 0.28, 0.46), (-1.05, 0.2, 0.30, 0.46), (0.05, -0.1, 0.95, 0.52)]
    blobs = [(x + 0.86 * a, y + 0.86 * b, cz + 0.86 * c, 0.86 * r) for a, b, c, r in blobs]
    foliage('arbre_feuilles', blobs, 62_000, 0.060, shades(p['crown'], cz - 0.7, cz + 0.9), leaf)
    inside = material('ombre', srgb(p['crown'][1]), rough=1)
    for i, b in enumerate(blobs):
        ball(f'arbre_coeur{i}', b[:3], b[3] * 0.84, inside)
    if p is SEASONS['ete']:
        red = material('pomme', srgb('F0463C'), rough=0.25, coat=0.5)
        for a, b, d in ((0.62, -0.42, -0.72), (-0.52, 0.05, -0.92), (0.2, 0.55, -0.9), (-0.95, -0.25, -0.68), (0.95, 0.12, -0.6), (0.02, -0.35, -1.12)):
            ball('pomme', (x + a, y + d, cz + b), (0.105, 0.105, 0.10), red)


def round_tree(name, x, y, r, p, leaf, count=8000):
    z = float(height(np.array(x), np.array(y))) - 0.05
    bark(name, [([(x, y, z), (x, y, z + r * 0.8), (x, y, z + r * 1.4)], [r * 0.16, r * 0.12, r * 0.08])], p['trunk'])
    b = [(x, y, z + r * 1.75, r), (x + r * 0.55, y - r * 0.2, z + r * 1.4, r * 0.62), (x - r * 0.55, y - r * 0.2, z + r * 1.45, r * 0.6)]
    foliage(name + '_feuilles', b, count, r * 0.085, shades(p['woods'], z + r * 0.8, z + r * 2.7), leaf)
    m = material('ombre', srgb(p['woods'][1]), rough=1)
    for q in b:
        ball(name + '_coeur', q[:3], q[3] * 0.86, m)


def fir(name, x, y, h, leaf, snow, tint=('7FBFA0', '5FA488'), n=5200):
    """Un sapin : des étages d'aiguilles qui retombent."""
    z = float(height(np.array(x), np.array(y))) - 0.05
    bark(name, [([(x, y, z), (x, y, z + h * 0.2), (x, y, z + h * 0.4)], [h * 0.05, h * 0.045, h * 0.03])], '7D5B49')
    tier = atelier.RNG.integers(0, 5, n)
    t = atelier.RNG.random(n) ** 0.7
    a = atelier.RNG.random(n) * 2 * np.pi
    top = 0.36 + tier * 0.155
    rad = h * (0.33 - tier * 0.055) * t
    zz = z + h * (top + 0.13 - 0.22 * t ** 1.3)
    out = np.column_stack([np.cos(a), np.sin(a), np.zeros(n)])
    pos = np.column_stack([x + rad * out[:, 0], y + rad * out[:, 1], zz])
    u = unit(out + np.array([0, 0, -0.75]) + atelier.RNG.normal(0, 0.22, (n, 3)))
    f = unit(np.cross(u, np.column_stack([-out[:, 1], out[:, 0], np.zeros(n)])))
    f = np.where(f[:, 2:3] < 0, -f, f)
    v = np.cross(f, u)
    s = h * 0.052 * (5200 / n) ** 0.4 * (0.7 + 0.6 * atelier.RNG.random(n))[:, None]
    shape = [(-1, 0), (-0.2, 0.42), (1, 0), (-0.2, -0.42)]
    verts = np.stack([pos + s * (i * u + j * v) for i, j in shape], 1).reshape(-1, 3)
    me = bpy.data.meshes.new(name)
    me.from_pydata(verts.tolist(), [], (np.arange(n)[:, None] * 4 + np.arange(4)[None]).tolist())
    c = blend(C(tint[1]), C(tint[0]), t * 0.7 + 0.3 * atelier.RNG.random(n))
    if snow:
        drift = 0.5 + 0.28 * np.sin(a * 3 + tier * 2.1) + 0.22 * np.sin(a * 7 + tier * 1.3 + 1)
        on = ((t > 0.62 - 0.55 * drift) & (t < 0.80 + 0.14 * drift) & (atelier.RNG.random(n) < 0.93))[:, None]
        c = np.where(on, C('F7FBFF'), c)
    at = me.attributes.new('teinte', 'FLOAT_COLOR', 'POINT')
    at.data.foreach_set('color', np.repeat(np.column_stack([c, np.ones(n)]), 4, axis=0).reshape(-1).astype(np.float32))
    ob = bpy.data.objects.new(name + '_aiguilles', me)
    bpy.context.collection.objects.link(ob)
    me.materials.append(leaf)


def bush(name, x, y, r, p, leaf, flowers=None):
    z = float(height(np.array(x), np.array(y)))
    b = [(x, y, z + r * 0.55, r * 0.8), (x + r * 0.7, y - r * 0.1, z + r * 0.38, r * 0.58), (x - r * 0.7, y - r * 0.1, z + r * 0.36, r * 0.56), (x + r * 0.1, y - r * 0.5, z + r * 0.28, r * 0.5)]
    green = shades(p['bush'], z, z + r * 1.3)
    snowy = p['crown'] is None
    foliage(name, b, 11_000, r * 0.095, (lambda q, n: np.where((n[:, 2] + 0.25 * np.sin(q[:, 0] * 14) * np.sin(q[:, 1] * 11) > 0.42)[:, None], C('FAFCFF'), green(q, n))) if snowy else green, leaf)
    if snowy:
        red = material('baie', srgb('EE4038'), rough=0.25, coat=0.5)
        for _ in range(22):
            q = b[atelier.RNG.integers(len(b))]
            d = unit(np.array([atelier.RNG.normal(0, 0.8), -1.0, atelier.RNG.normal(0.1, 0.35)])[None])[0]
            ball('baie', np.array(q[:3]) + d * q[3] * 1.03, r * 0.062, red)
    m = material('ombre', srgb(p['bush'][1]), rough=1)
    for q in b:
        ball(name + '_coeur', q[:3], q[3] * 0.84, m)
    if flowers:
        for _ in range(16):
            q = b[atelier.RNG.integers(len(b))]
            d = unit(np.array([atelier.RNG.normal(0, 0.8), -1.0, abs(atelier.RNG.normal(0.3, 0.5))])[None])[0]
            flowers(np.array(q[:3]) + d * q[3] * 1.02, d, r * 0.17)


# ---- Fleurs ----

def blossom_mesh(name, petals, color, heart, length=0.5, width=0.27, cup=0.22):
    """Une corolle ouverte vers +z, de rayon 1."""
    parts_v, parts_f, parts_c, o = [], [], [], 0
    def add(v, f, c):
        nonlocal o
        parts_v.append(v); parts_f.extend([tuple(i + o for i in q) for q in f]); parts_c.append(np.tile(c, (len(v), 1))); o += len(v)
    th, ph = np.meshgrid(np.linspace(0, np.pi, 9), np.linspace(0, 2 * np.pi, 13)[:-1], indexing='ij')
    s = np.stack([np.sin(th) * np.cos(ph), np.sin(th) * np.sin(ph), np.cos(th)], -1).reshape(-1, 3)
    f = [(i * 12 + j, (i + 1) * 12 + j, (i + 1) * 12 + (j + 1) % 12, i * 12 + (j + 1) % 12) for i in range(8) for j in range(12)]
    for k in range(petals):
        a = 2 * np.pi * k / petals
        v = s * np.array([length, width, 0.055]) + np.array([0.52, 0, 0])
        v[:, 2] += cup * v[:, 0] ** 2 - 0.10 * (v[:, 1] / width) ** 2 * 0.4
        add(v @ np.array([[np.cos(a), np.sin(a), 0], [-np.sin(a), np.cos(a), 0], [0, 0, 1]]), f, C(color))
    add(s * np.array([0.25, 0.25, 0.16]) + np.array([0, 0, 0.05]), f, C(heart))
    me = bpy.data.meshes.new(name)
    me.from_pydata(np.concatenate(parts_v).tolist(), [], parts_f)
    me.polygons.foreach_set('use_smooth', np.ones(len(me.polygons), bool))
    at = me.attributes.new('teinte', 'FLOAT_COLOR', 'POINT')
    c = np.concatenate(parts_c)
    at.data.foreach_set('color', np.column_stack([c, np.ones(len(c))]).reshape(-1).astype(np.float32))
    return me


def put_flower(me, at, facing, size):
    o = bpy.data.objects.new('fleur', me)
    o.location, o.scale = at, (size,) * 3
    o.rotation_euler = Vector(facing).to_track_quat('Z', 'Y').to_euler()
    bpy.context.collection.objects.link(o)


def meadow(p, leaf, specs, count):
    """Des fleurs dans l'herbe, plus nombreuses sur les bords : devant Léo, il y a la flèche verte."""
    stem = material('tige', srgb('5EA845'), rough=0.7)
    made, tries = [], 0
    while len(made) < count and tries < 4000:
        tries += 1
        x, y = atelier.RNG.uniform(-3.4, 6.2), atelier.RNG.uniform(-7.4, 1.0)
        if abs(x) < 1.25 and y < 0.4 or abs(x - 2.6) < 1.1 and -2.6 < y < 0:
            if atelier.RNG.random() < 0.93:
                continue
        if any(np.hypot(x - a, y - b) < 0.42 for a, b in made):
            continue
        made.append((x, y))
        z = float(height(np.array(x), np.array(y)))
        me, size, tall = specs[atelier.RNG.integers(len(specs))]
        h = tall * atelier.RNG.uniform(0.8, 1.25)
        lean = atelier.RNG.normal(0, 0.05, 2)
        top = np.array([x + lean[0], y + lean[1], z + h])
        line, rad = curve([(x, y, z - 0.03), (x + lean[0] * 0.3, y, z + h * 0.5), tuple(top)], [0.013, 0.012, 0.010], 8)
        cu = bpy.data.curves.new('tige', 'CURVE')
        cu.dimensions, cu.bevel_depth = '3D', 0.012
        sp = cu.splines.new('POLY')
        sp.points.add(len(line) - 1)
        for q, v in zip(sp.points, line):
            q.co = (*v, 1)
        o = bpy.data.objects.new('tige', cu)
        bpy.context.collection.objects.link(o)
        cu.materials.append(stem)
        put_flower(me, top, (atelier.RNG.normal(0, 0.25), -0.9, 0.75), size * atelier.RNG.uniform(0.85, 1.2))


def house(x, y, snow, night):
    """La maison de Léo, au loin : murs crème, toit rond, porte bleue, fenêtre éclairée."""
    z = float(height(np.array(x), np.array(y))) - 0.12
    o = np.array([x, y, z])
    def rbox(p, c, h, r):
        q = np.abs(p - np.array(c)) - np.array(h) + r
        return np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - r
    walls = mesh_from_field('maison_murs', lambda p: rbox(p - o, (0, 0, 0.55), (0.78, 0.6, 0.6), 0.12), o + (-0.9, -0.75, -0.1), o + (0.9, 0.75, 1.3), 0.04, scale=1)
    walls.data.materials.append(material('murs', srgb('FFF1D8'), rough=0.8))
    def roof(p):
        q = p - o - np.array([0, 0, 1.08])
        a = np.abs(q[..., 0])
        d = np.abs(q[..., 2] - 0.72 + a * 0.78 + 0.10 * np.sin(a * 4)) * 0.78 - 0.085
        d = np.maximum(d, np.abs(q[..., 1]) - 0.78)
        return np.maximum(d, a - 1.08) - 0.03
    r = mesh_from_field('maison_toit', roof, o + (-1.2, -0.9, 0.8), o + (1.2, 0.9, 2.1), 0.04, scale=1)
    r.data.materials.append(material('toit', srgb('F7FBFF' if snow else 'E8633F'), rough=0.7))
    gable = mesh_from_field('maison_pignon', lambda p: np.maximum(np.maximum((p - o)[..., 2] - 1.72 + np.abs((p - o)[..., 0]) * 0.78, np.abs((p - o)[..., 1]) - 0.56), 0.9 - (p - o)[..., 2]), o + (-1, -0.7, 0.85), o + (1, 0.7, 1.85), 0.04, scale=1)
    gable.data.materials.append(material('murs', srgb('FFF1D8'), rough=0.8))
    ch = mesh_from_field('maison_cheminee', lambda p: rbox(p - o, (0.55, 0.1, 1.75), (0.13, 0.13, 0.35), 0.03), o + (0.3, -0.2, 1.3), o + (0.8, 0.4, 2.2), 0.03, scale=1)
    ch.data.materials.append(material('brique', srgb('C9785A'), rough=0.8))
    door = mesh_from_field('maison_porte', lambda p: np.maximum(np.minimum(np.hypot((p - o)[..., 0] + 0.28, (p - o)[..., 2] - 0.52) - 0.21, np.maximum(np.abs((p - o)[..., 0] + 0.28) - 0.21, np.abs((p - o)[..., 2] - 0.26) - 0.27)), np.abs((p - o)[..., 1] + 0.6) - 0.05), o + (-0.6, -0.7, -0.1), o + (0, -0.5, 0.8), 0.02, scale=1)
    door.data.materials.append(material('porte', srgb('3F74E0'), rough=0.5))
    glow = material('vitre', srgb('FFE9A8') if night else srgb('BFE4FA'), rough=0.2, emit=srgb('FFC860') if night else None, power=9 if night else 1)
    frame = material('cadre', srgb('FFFFFF'), rough=0.6)
    for cx, cz, rr in ((0.34, 0.62, 0.17), (0.0, 1.32, 0.13)):
        ball('maison_cadre', o + (cx, -0.60, cz), (rr + 0.045, 0.04, rr + 0.045), frame)
        ball('maison_vitre', o + (cx, -0.625, cz), (rr, 0.035, rr), glow)
    if night:
        li = bpy.data.lights.new('lueur', 'POINT')
        li.energy, li.color, li.shadow_soft_size = 14, (1, 0.72, 0.35), 0.3
        lo = bpy.data.objects.new('lueur', li)
        lo.location = o + (0.3, -1.3, 0.6)
        bpy.context.collection.objects.link(lo)


def mushroom(x, y, s):
    z = float(height(np.array(x), np.array(y)))
    ball('champignon', (x, y, z + 0.10 * s), (0.055 * s, 0.055 * s, 0.13 * s), material('pied', srgb('FFF3DF'), rough=0.7))
    cap = mesh_from_field('chapeau', lambda p: np.maximum(ellipsoid(p, (x, y, z + 0.18 * s), (0.17 * s, 0.17 * s, 0.13 * s)), z + 0.17 * s - p[..., 2]) - 0.008 * s, (x - 0.2 * s, y - 0.2 * s, z), (x + 0.2 * s, y + 0.2 * s, z + 0.36 * s), 0.012 * s, scale=1)
    def dots(v):
        q = (v - np.array([x, y, z + 0.18 * s])) / s
        c = np.tile(C('E9452F'), (len(v), 1))
        for a, b, r in ((0, 0.10, 0.034), (-0.09, 0.05, 0.026), (0.09, 0.055, 0.028), (-0.045, 0.02, 0.018), (0.05, 0.015, 0.018)):
            on = (np.hypot(q[:, 0] - a, q[:, 2] - b) < r) & (q[:, 1] < 0.05)
            c[on] = 1
        return c
    paint(cap, dots)
    cap.data.materials.append(material('chapeau', rough=0.35, coat=0.3, attribute='teinte'))


def fallen(p, count):
    """Des feuilles mortes, posées dans l'herbe."""
    m = leaf_material()
    n = count
    x, y = atelier.RNG.uniform(-3.4, 6.2, n), atelier.RNG.uniform(-7.4, 1.6, n)
    keep = ~((np.abs(x) < 1.2) & (y < 0) & (atelier.RNG.random(n) < 0.75))
    x, y = x[keep], y[keep]
    n = len(x)
    pos = np.column_stack([x, y, height(x, y) + 0.07])
    f = unit(np.column_stack([atelier.RNG.normal(0, 0.35, n), atelier.RNG.normal(-0.35, 0.3, n), np.ones(n)]))
    u = unit(np.cross(f, unit(atelier.RNG.normal(size=(n, 3)))))
    v = np.cross(f, u)
    s = atelier.RNG.uniform(0.07, 0.12, n)[:, None]
    shape = [(-1.3, 0, 0.1), (-0.6, 0.75, 0.2), (0.3, 0.7, 0.12), (1.1, 0, 0), (0.3, -0.7, 0.12), (-0.6, -0.75, 0.2)]
    verts = np.stack([pos + s * (a * u + b * v + c * f) for a, b, c in shape], 1).reshape(-1, 3)
    i = np.arange(n)[:, None] * 6
    me = bpy.data.meshes.new('feuilles_mortes')
    me.from_pydata(verts.tolist(), [], np.concatenate([i + np.array([[0, 1, 2, 3]]), i + np.array([[0, 3, 4, 5]])]).tolist())
    pal = np.array([C(h) for h in ('E8662A', 'FFB03A', 'C8432B', 'FFD056')])
    c = pal[atelier.RNG.integers(4, size=n)]
    at = me.attributes.new('teinte', 'FLOAT_COLOR', 'POINT')
    at.data.foreach_set('color', np.repeat(np.column_stack([c, np.ones(n)]), 6, axis=0).reshape(-1).astype(np.float32))
    ob = bpy.data.objects.new('feuilles_mortes', me)
    bpy.context.collection.objects.link(ob)
    me.materials.append(m)


def snowman(x, y):
    z = float(height(np.array(x), np.array(y)))
    white, coal = material('neige', srgb('FCFDFF'), rough=0.6, sss=0.3, sss_scale=0.1), material('charbon', srgb('2D2733'), rough=0.4)
    ball('bonhomme', (x, y, z + 0.32), (0.42, 0.40, 0.38), white)
    ball('bonhomme', (x, y, z + 0.86), (0.29, 0.28, 0.27), white)
    for s in (-1, 1):
        ball('oeil', (x + 0.09 * s, y - 0.255, z + 0.93), 0.028, coal)
    for dz in (0.30, 0.44):
        ball('bouton', (x, y - 0.40, z + dz), 0.032, coal)
    nose = mesh_from_field('nez', lambda p: round_cone(p, (x, y - 0.26, z + 0.86), (x + 0.03, y - 0.46, z + 0.84), 0.04, 0.012), (x - 0.1, y - 0.5, z + 0.75), (x + 0.12, y - 0.2, z + 0.95), 0.012, scale=1)
    nose.data.materials.append(material('carotte', srgb('FF8A2B'), rough=0.5))
    scarf = mesh_from_field('echarpe', lambda p: union(np.hypot(np.hypot(p[..., 0] - x, p[..., 1] - y) - 0.23, p[..., 2] - z - 0.66) - 0.065, round_cone(p, (x + 0.12, y - 0.24, z + 0.62), (x + 0.17, y - 0.40, z + 0.36), 0.06, 0.07), 0.03), (x - 0.35, y - 0.55, z + 0.25), (x + 0.35, y + 0.35, z + 0.8), 0.02, scale=1)
    scarf.data.materials.append(material('laine', srgb('E8453C'), rough=0.9, sheen=0.6))


def build(season, night):
    """Le pouf de la flèche se pose à côté de Léo ou devant lui (`HeroLayout`) : rien d'assez haut pour dépasser ne pousse en |x| < 1,25 ni en |x - 2,45| < 1,25, de y = 0 à y = -3."""
    global GLOW
    p = SEASONS[season]
    snow = season == 'hiver'
    GLOW = 0.02 if night else 0.22 if snow else 0.10
    leaf = leaf_material()
    g = ground(p, snow)
    m = material('herbe', rough=0.6, attribute='teinte', spec=0.2)
    seen = lambda c, n: (c[:, 0] > -3.6) * (c[:, 0] < 6.4) * (c[:, 1] > -8.2) * (c[:, 1] < 3.4)
    if not snow:
        up = lambda q, n: np.column_stack([0.25 * np.sin(q[:, 0] * 2.1), np.full(len(q), -0.25), np.ones(len(q))])
        light = lambda q, n: np.clip(soil(p, q) * (0.97 + 0.18 * atelier.RNG.random((len(q), 1)) ** 2), 0, 1)
        clump = lambda q, n: 0.060 + 0.020 * np.sin(q[:, 0] * 5.3 + np.sin(q[:, 1] * 3)) * np.sin(q[:, 1] * 4.7)
        fur('herbe', g, 420_000, clump, light, up, m, stand=0.45, root=0.0080, tip=0.0015, wild=0.30, weight=seen, points=4, bend=0.5)
        tufts = lambda q, n: seen(q, n) * (np.sin(q[:, 0] * 2.7 + 1.1) * np.sin(q[:, 1] * 2.3 + 0.7) > 0.72)
        fur('touffes', g, 8_000, lambda q, n: np.full(len(q), 0.17), light, up, m, stand=0.5, root=0.012, tip=0.0015, wild=0.24, weight=tufts, points=5, bend=0.7)
        back = lambda c, n: (c[:, 0] > -7) * (c[:, 0] < 9) * (c[:, 1] > 5) * (c[:, 1] < 14)
        fur('herbe_loin', g, 120_000, lambda q, n: np.full(len(q), 0.06), light, up, m, stand=0.5, root=0.012, tip=0.003, wild=0.3, weight=back, points=3)
    big_tree(p, leaf, snow)
    for i, (x, y, r) in enumerate(((1.9, 9.5, 0.62), (2.9, 11.0, 0.78), (7.6, 10.4, 0.8), (-4.6, 9.8, 0.72), (0.2, 11.0, 0.6), (4.1, 11.5, 0.7))):
        if snow:
            fir(f'bois{i}', x, y, r * 3.0, leaf, True)
        else:
            round_tree(f'bois{i}', x, y, r, p, leaf)
    for i, (x, y, h) in enumerate(((1.1, 10.8, 1.7), (-3.4, 10.6, 2.0), (6.7, 11.6, 2.2), (-1.4, 12, 1.6), (8.6, 12, 2.2), (3.5, 12.2, 1.9))):
        fir(f'sapin{i}', x, y, h, leaf, snow, ('97CDA8', '74B595') if season != 'automne' else ('B4C08E', '92A77C'))
    # Au loin, une lisière pâle.
    for i in range(22):
        x = -11 + 1.25 * i + atelier.RNG.normal(0, 0.3)
        y = 23.5 + atelier.RNG.normal(0, 0.5)
        r = atelier.RNG.uniform(0.40, 0.62)
        z = float(height(np.array(x), np.array(y)))
        pale = tuple('%02X%02X%02X' % tuple(int(round((0.40 * a + 0.60 * b) * 255)) for a, b in zip([int(h[k:k + 2], 16) / 255 for k in (0, 2, 4)], [int(p['far'][1][k:k + 2], 16) / 255 for k in (0, 2, 4)])) for h in p['woods'])
        foliage(f'lisiere{i}', [(x, y, z + r * 0.8, r), (x + r * 0.8, y, z + r * 0.5, r * 0.7)], 1_500, r * 0.17, shades(pale, z, z + 2 * r), leaf)
        ball(f'lisiere_coeur{i}', (x, y, z + r * 0.8), r * 0.88, material('ombre', srgb(pale[1]), rough=1))
        ball(f'lisiere_coeur{i}', (x + r * 0.8, y, z + r * 0.5), r * 0.62, material('ombre', srgb(pale[1]), rough=1))
    house(5.2, 9.0, snow, night)

    fm = material('petale', rough=0.5, attribute='teinte', spec=0.3, sheen=0.3)
    def fl(*a, **k):
        me = blossom_mesh(*a, **k)
        me.materials.append(fm)
        return me
    daisy, pink, violet = fl('marguerite', 11, 'FFFFFF', 'FFC22E', 0.5, 0.17), fl('rose', 5, 'FF9CC2', 'FFD35A', 0.48, 0.36), fl('violette', 5, 'B493F2', 'FFD35A', 0.48, 0.34)
    poppy, sun, blue = fl('coquelicot', 5, 'F4573F', '43303A', 0.5, 0.46, cup=0.5), fl('bouton', 6, 'FFC93A', 'E8902A', 0.46, 0.3), fl('bleuet', 7, '6E9BF5', 'FFE48A', 0.48, 0.24)
    white = lambda at, d, s: put_flower(daisy, at, d, s)
    if season == 'printemps':
        meadow(p, leaf, [(daisy, 0.135, 0.24), (pink, 0.12, 0.2), (violet, 0.115, 0.17), (sun, 0.10, 0.15)], 74)
        bush('buisson', 2.05, 1.0, 0.62, p, leaf, lambda at, d, s: put_flower(pink, at, d, s * 1.0))
        bush('buisson2', -3.05, 0.4, 0.5, p, leaf, white)
        bush('buisson3', 5.4, 1.2, 0.8, p, leaf, white)
    elif season == 'ete':
        meadow(p, leaf, [(daisy, 0.14, 0.27), (poppy, 0.13, 0.26), (blue, 0.115, 0.24), (sun, 0.11, 0.18)], 74)
        bush('buisson', 2.05, 1.0, 0.62, p, leaf, white)
        bush('buisson2', -3.05, 0.4, 0.5, p, leaf, lambda at, d, s: put_flower(poppy, at, d, s))
        bush('buisson3', 5.4, 1.2, 0.8, p, leaf, lambda at, d, s: put_flower(blue, at, d, s))
    elif season == 'automne':
        fallen(p, 420)
        for x, y, s in ((-1.5, -0.9, 1.25), (-1.72, -1.15, 0.85), (3.9, -0.5, 1.4), (4.2, -0.8, 1.0), (-1.45, -5.2, 1.3), (1.5, -4.2, 1.1)):
            mushroom(x, y, s)
        bush('buisson', 2.15, 1.0, 0.62, p, leaf)
        bush('buisson3', 5.4, 1.2, 0.8, p, leaf)
    else:
        snowman(4.25, 0.5)
        fir('sapin_pres', 6.0, 1.6, 2.3, leaf, True, n=12_000)
        fir('sapin_pres2', -3.35, 0.7, 1.5, leaf, True, n=9_000)
        bush('buisson', 1.85, 0.9, 0.50, p, leaf)
        bush('buisson2', 4.0, -2.7, 0.36, p, leaf)
        bush('buisson3', -1.62, -1.35, 0.34, p, leaf)
        for i, (x, y, h) in enumerate(((-1.45, -4.4, 0.70), (-1.95, -0.6, 0.7), (1.62, -5.4, 0.6), (5.0, -1.4, 0.7))):
            fir(f'pousse{i}', x, y, h, leaf, True, n=4_000)
    if night and not snow:
        fire = material('luciole', srgb('FFF3B0'), emit=srgb('FFE36A'), power=26)
        for x, y, z in ((-1.35, -0.6, 0.75), (1.5, -0.8, 0.5), (-1.1, -3.2, 0.5), (1.3, -4.0, 0.6), (3.2, -0.4, 1.0), (4.4, 0.2, 0.7), (-2.7, 0.2, 1.1), (2.4, -2.2, 0.5)):
            ball('luciole', (x, y, float(height(np.array(x), np.array(y))) + z), 0.026, fire)


def sun_light(direction, power, color, angle):
    li = bpy.data.lights.new('soleil', 'SUN')
    li.energy, li.color, li.angle = power, color[:3], angle
    o = bpy.data.objects.new('soleil', li)
    o.rotation_euler = Vector(direction).to_track_quat('-Z', 'Y').to_euler()
    bpy.context.collection.objects.link(o)


def lights(season, night):
    if night:
        dark = season != 'hiver'
        world(srgb('5F70BC'), srgb('7F8BC8'), 1.05 if dark else 0.50)
        sun_light((-0.75, -0.55, -0.9), 2.6 if dark else 1.6, srgb('CBD8FF'), 0.12)
        sun_light((0.6, 0.9, -0.8), 1.0 if dark else 0.5, srgb('B4C1F5'), 0.6)
        return
    warm = {'automne': 'FFE3B8', 'hiver': 'FFF3E2'}.get(season, 'FFF1D0')
    world(srgb('DCEBFF'), srgb('FFF8EC'), 0.92 if season != 'hiver' else 0.74)
    # Le soleil, derrière à droite, dessine les bords ; une grande lumière douce vient de devant, à gauche, comme sur Léo.
    sun_light((-0.70, -0.50, -0.95), 2.3 if season != 'hiver' else 1.5, srgb(warm), 0.16)
    sun_light((0.55, 0.95, -0.85), 1.7 if season != 'hiver' else 1.1, srgb('FFF8EE'), 0.7)


# Ce que montre l'image, au plan de Léo.
LEFT, RIGHT, BOTTOM, TOP, AWAY = -3.0, 5.6, -4.7, 4.2, 30.0


def camera():
    cx, cz = (LEFT + RIGHT) / 2, (BOTTOM + TOP) / 2
    ca = bpy.data.cameras.new('camera')
    ca.type, ca.sensor_fit, ca.sensor_width = 'PERSP', 'HORIZONTAL', 36
    ca.lens = 36 * AWAY / (RIGHT - LEFT)
    o = bpy.data.objects.new('camera', ca)
    # L'œil est plus haut que la scène, mais regarde droit : l'objectif est décalé, les arbres restent d'aplomb.
    up = 3.0
    o.location, o.rotation_euler = (cx, -AWAY, up), (np.pi / 2, 0, 0)
    ca.shift_y = (cz - up) / (RIGHT - LEFT)
    # Le lointain est à peine flou : Léo et la flèche se détachent.
    ca.dof.use_dof, ca.dof.focus_distance, ca.dof.aperture_fstop = True, AWAY - 0.5, 0.8
    bpy.context.collection.objects.link(o)
    bpy.context.scene.camera = o


if __name__ == '__main__':
    out, width, samples, season, night = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4], sys.argv[5] == 'nuit'
    t0 = time.time()
    scene(width, round(width * (TOP - BOTTOM) / (RIGHT - LEFT)), samples)
    build(season, night)
    lights(season, night)
    camera()
    bpy.context.view_layer.update()
    print('pieds de Léo', tuple(round(v, 4) for v in world_to_camera_view(bpy.context.scene, bpy.context.scene.camera, Vector((0, 0, 0)))), 'construit', round(time.time() - t0, 1), flush=True)
    render(out)
    print('rendu', round(time.time() - t0, 1), flush=True)

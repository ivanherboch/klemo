"""L'établi : de quoi modeler vite un objet des exercices, l'éclairer, le cadrer et poser son ombre.

Le monde : x vers la droite, z vers le haut, y vers le fond ; la caméra regarde vers +y. Les angles sont en degrés.
Chaque forme se place dans le repère courant, que `placed(...)` déplace, tourne et agrandit.
"""
import math
import os
import sys
import tempfile
from contextlib import contextmanager

import bpy
import numpy as np
from mathutils import Euler, Matrix, Vector
from mathutils.geometry import tessellate_polygon

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from atelier import *

APP = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../app/src/main')
RES = os.path.join(APP, 'res')
FONT = os.path.join(RES, 'font/outfit.ttf')


def scrap(name):
    """Le chemin d'une image de passage, propre à ce rendu."""
    return os.path.join(tempfile.gettempdir(), f'klemo_{os.getpid()}_{name}.png')

# Les couleurs de Klémo.
RED, BLUE, YELLOW, GREEN = 'F0483E', '3E78E6', 'FFC02B', '2FAE68'
ORANGE, PURPLE, PINK, SKY = 'F68B2C', '8A55CC', 'FF8FB1', '8CCBFA'
WHITE, CREAM, PAPER = 'FFFFFF', 'FFF6E6', 'FBFAF6'
WOOD, WOOD_DARK, WOOD_LIGHT = 'D99A5B', 'A9683A', 'F3CD9B'
STEEL, STEEL_DARK, NIGHT, BLACK = 'A9B4CA', '78849F', '2B345E', '24262F'
SKIN, SKIN_DARK = 'FFD2AE', 'F0B48A'

STACK = [Matrix.Identity(4)]


def euler(rot):
    return Euler([math.radians(a) for a in rot]).to_matrix().to_4x4()


@contextmanager
def placed(at=(0, 0, 0), rot=(0, 0, 0), scale=1.0):
    s = scale if hasattr(scale, '__len__') else (scale,) * 3
    STACK.append(STACK[-1] @ Matrix.Translation(at) @ euler(rot) @ Matrix.Diagonal((*s, 1)))
    yield
    STACK.pop()


# ---- Matières ----

MATS = {}


def paint_mat(color, rough=0.38, coat=0.35, metal=0.0, **more):
    if not isinstance(color, str):
        return color
    key = (color, rough, coat, metal, tuple(sorted(more.items())))
    if key not in MATS:
        MATS[key] = material(color, srgb(color), rough=rough, coat=coat, metal=metal, **more)
    return MATS[key]


def matte(color, **more):
    return paint_mat(color, rough=0.75, coat=0.0, **more)


def metal(color=STEEL, rough=0.28):
    # Un métal de jouet : à peine métallique, sinon il refléterait un studio vide et serait gris sale.
    return paint_mat(color, rough=rough, coat=0.5, metal=0.45)


def gold():
    return paint_mat('F7B92E', rough=0.25, coat=0.5, metal=0.4)


def glow(color, power=1.0):
    return paint_mat(color, rough=0.6, coat=0.0, emit=srgb(color), power=power)


def light(color, power=0.9):
    """Une couleur qui ne prend ni ombre ni lumière : le feu."""
    key = ('feu', color, power)
    if key not in MATS:
        MATS[key] = material('feu', (0, 0, 0, 1), rough=1.0, spec=0.0, emit=srgb(color), power=power)
    return MATS[key]


def wood(light=WOOD_LIGHT, dark=WOOD, scale=1.0, along='Z', rough=0.5):
    """Du bois veiné, dans le sens `along` de l'objet."""
    key = ('bois', light, dark, scale, along)
    if key in MATS:
        return MATS[key]
    m = material('bois', srgb(light), rough=rough, coat=0.25)
    nt = m.node_tree
    b = nt.nodes['Principled BSDF']
    co, mp, no, wa, ramp = (nt.nodes.new('ShaderNode' + n) for n in ('TexCoord', 'Mapping', 'TexNoise', 'TexWave', 'ValToRGB'))
    k = [7.0 * scale] * 3
    k['XYZ'.index(along)] = 0.8 * scale
    mp.inputs['Scale'].default_value = k
    nt.links.new(co.outputs['Object'], mp.inputs[0])
    nt.links.new(mp.outputs[0], no.inputs['Vector'])
    no.inputs['Scale'].default_value = 1.0
    no.inputs['Detail'].default_value = 3
    ramp.color_ramp.elements[0].position, ramp.color_ramp.elements[1].position = 0.32, 0.68
    ramp.color_ramp.elements[0].color, ramp.color_ramp.elements[1].color = srgb(dark), srgb(light)
    nt.links.new(no.outputs[0], ramp.inputs[0])
    nt.links.new(ramp.outputs[0], b.inputs['Base Color'])
    nt.nodes.remove(wa)
    MATS[key] = m
    return m


def glass(color='BFE3FB', low=0.16, high=0.85):
    """Du verre : clair de face, plus dense sur les bords. La carte blanche se voit à travers."""
    key = ('verre', color, low, high)
    if key in MATS:
        return MATS[key]
    m = material('verre', srgb(color), rough=0.08, coat=1.0)
    nt = m.node_tree
    b = nt.nodes['Principled BSDF']
    lw, mr = nt.nodes.new('ShaderNodeLayerWeight'), nt.nodes.new('ShaderNodeMapRange')
    lw.inputs['Blend'].default_value = 0.35
    mr.inputs[3].default_value, mr.inputs[4].default_value = low, high
    nt.links.new(lw.outputs['Facing'], mr.inputs[0])
    nt.links.new(mr.outputs[0], b.inputs['Alpha'])
    MATS[key] = m
    return m


def picture(path, rough=0.7, coat=0.0):
    """Une image collée : page, étiquette, couverture."""
    m = material(path, rough=rough, coat=coat, spec=0.25)
    t = m.node_tree.nodes.new('ShaderNodeTexImage')
    t.image = bpy.data.images.load(path)
    t.extension = 'CLIP'
    m.node_tree.links.new(t.outputs['Color'], m.node_tree.nodes['Principled BSDF'].inputs['Base Color'])
    return m


# ---- Formes ----

def add(ob, m, local=None, angle=38):
    ob.matrix_world = STACK[-1] @ (local or Matrix.Identity(4))
    if m is not None:
        ob.data.materials.append(paint_mat(m))
    if ob.type == 'MESH' and angle is not None:
        me = ob.data
        me.polygons.foreach_set('use_smooth', np.ones(len(me.polygons), bool))
        me.set_sharp_from_angle(angle=math.radians(angle))
    return ob


def mesh(verts, faces, m, local=None, angle=38):
    me = bpy.data.meshes.new('forme')
    me.from_pydata([tuple(v) for v in verts], [], faces)
    me.update()
    ob = bpy.data.objects.new('forme', me)
    bpy.context.collection.objects.link(ob)
    return add(ob, m, local, angle)


def soften(ob, r, segments=4, limit=35):
    if r > 0:
        b = ob.modifiers.new('arrondi', 'BEVEL')
        b.width, b.segments, b.limit_method, b.angle_limit = r, segments, 'ANGLE', math.radians(limit)
        b.harden_normals = False
        ob.data.polygons.foreach_set('use_smooth', np.ones(len(ob.data.polygons), bool))
        w = ob.modifiers.new('normales', 'WEIGHTED_NORMAL')
        w.keep_sharp = True
    return ob


def box(c, s, m, r=0.04, rot=(0, 0, 0), taper=None):
    """Un bloc de centre `c` et de côtés `s`. `taper` : (kx, ky) échelle du dessus."""
    x, y, z = (k / 2 for k in s)
    kx, ky = taper or (1, 1)
    v = [(-x, -y, -z), (x, -y, -z), (x, y, -z), (-x, y, -z), (-x * kx, -y * ky, z), (x * kx, -y * ky, z), (x * kx, y * ky, z), (-x * kx, y * ky, z)]
    f = [(0, 3, 2, 1), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)]
    ob = mesh(v, f, m, Matrix.Translation(c) @ euler(rot), angle=None)
    return soften(ob, min(r, min(s) * 0.49))


def rounded(profile, r, n=5):
    """Adoucit les angles d'un profil ou d'un contour ouvert."""
    p = [np.array(q, float) for q in profile]
    out = [p[0]]
    for a, b, c in zip(p, p[1:], p[2:]):
        la, lc = np.linalg.norm(a - b), np.linalg.norm(c - b)
        k = min(r, la * 0.48, lc * 0.48)
        s, e = b + (a - b) / max(la, 1e-9) * k, b + (c - b) / max(lc, 1e-9) * k
        for t in np.linspace(0, 1, n + 1):
            out.append((1 - t) ** 2 * s + 2 * t * (1 - t) * b + t * t * e)
    return [tuple(q) for q in out + [p[-1]]]


def lathe(profile, m, a=(0, 0, 0), b=None, n=72, r=0.03, local=None, turn=360):
    """Tourne le profil [(rayon, hauteur)…] autour de l'axe a→b (vers le haut par défaut)."""
    prof = rounded(profile, r) if r else profile
    full = turn >= 360
    k = n if full else max(int(n * turn / 360), 2)
    v, f = [], []
    for i in range(k if full else k + 1):
        t = math.radians(turn) * i / k
        v += [(q * math.cos(t), q * math.sin(t), h) for q, h in prof]
    c, w = len(prof), (k if full else k + 1)
    for i in range(k):
        for j in range(c - 1):
            p, q = i * c, ((i + 1) % w) * c
            f.append((p + j, q + j, q + j + 1, p + j + 1))
    loc = Matrix.Translation(a)
    if b is not None:
        d = Vector(b) - Vector(a)
        loc = loc @ d.to_track_quat('Z', 'Y').to_matrix().to_4x4()
    ob = mesh(v, f, m, local or loc, angle=50)
    import bmesh
    bm = bmesh.new()
    bm.from_mesh(ob.data)
    bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-5)
    bm.to_mesh(ob.data)
    bm.free()
    ob.data.polygons.foreach_set('use_smooth', np.ones(len(ob.data.polygons), bool))
    ob.data.set_sharp_from_angle(angle=math.radians(50))
    return ob


def cyl(a, b, r, m, r2=None, bevel=0.025, n=64):
    h = (Vector(b) - Vector(a)).length
    r2 = r if r2 is None else r2
    return lathe([(0, 0), (r, 0), (r2, h), (0, h)], m, a, b, n, bevel)


def ring(c, big, small, m, axis=(0, 0, 1), squash=1.0):
    t = np.linspace(0, 2 * math.pi, 25)
    prof = [(big + small * math.cos(k), small * squash * math.sin(k)) for k in t]
    return lathe(prof, m, c, tuple(Vector(c) + Vector(axis)), r=0)


def orb(c, r, m, rot=(0, 0, 0), n=48):
    """Une boule, ou un œuf si `r` a trois rayons."""
    s = r if hasattr(r, '__len__') else (r,) * 3
    bpy.ops.mesh.primitive_uv_sphere_add(segments=n, ring_count=n // 2)
    ob = bpy.context.object
    return add(ob, m, Matrix.Translation(c) @ euler(rot) @ Matrix.Diagonal((*s, 1)), angle=180)


def smooth_line(points, n=60, closed=False):
    pts = [np.array(p, float) for p in points]
    if len(pts) == 2:
        return [pts[0] + (pts[1] - pts[0]) * t for t in np.linspace(0, 1, max(n // 10, 2))]
    ext = [pts[-1]] + pts + pts[:2] if closed else [2 * pts[0] - pts[1]] + pts + [2 * pts[-1] - pts[-2]]
    seg = len(ext) - 3
    out = []
    for i in range(1, len(ext) - 2):
        p0, p1, p2, p3 = ext[i - 1:i + 3]
        for t in np.linspace(0, 1, max(n // seg, 4), endpoint=False):
            out.append(0.5 * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (3 * p1 - p0 - 3 * p2 + p3) * t ** 3))
    return out if closed else out + [pts[-1]]


def pipe(points, r, m, smooth=True, closed=False, caps=True, n=60):
    """Un boudin qui suit les points ; `r` : une épaisseur, ou une par point."""
    rs = list(r) if hasattr(r, '__len__') else [r] * len(points)
    q = [(*p, k) for p, k in zip(points, rs)]
    line = smooth_line(q, n, closed) if smooth else [np.array(p, float) for p in q]
    cu = bpy.data.curves.new('boudin', 'CURVE')
    cu.dimensions, cu.bevel_depth, cu.bevel_resolution = '3D', 1.0, 8
    s = cu.splines.new('POLY')
    s.points.add(len(line) - 1)
    for p, l in zip(s.points, line):
        p.co, p.radius = (l[0], l[1], l[2], 1), max(l[3], 0.001)
    s.use_cyclic_u = closed
    s.use_smooth = True
    cu.use_fill_caps = not caps
    ob = bpy.data.objects.new('boudin', cu)
    bpy.context.collection.objects.link(ob)
    add(ob, m)
    if caps and not closed:
        orb(line[0][:3], max(line[0][3], 0.001), m, n=32)
        orb(line[-1][:3], max(line[-1][3], 0.001), m, n=32)
    return ob


def flat(points, t, m, at=(0, 0, 0), rot=(0, 0, 0), r=0.03, holes=(), smooth=False, n=80, corner=0.0):
    """Une plaque épaisse, de contour [(x, z)…], face à la caméra, centrée en y. `corner` : rayon des coins ; `holes` : des contours évidés."""
    def outline(ps):
        if smooth:
            return [tuple(p) for p in smooth_line(ps, n, closed=True)]
        if corner:
            ps = list(ps)
            a = ((ps[0][0] + ps[-1][0]) / 2, (ps[0][1] + ps[-1][1]) / 2)
            return rounded([a] + ps + [a], corner)[:-1]
        return ps
    cu = bpy.data.curves.new('plaque', 'CURVE')
    cu.dimensions, cu.fill_mode = '2D', 'BOTH'
    r = min(r, t * 0.49)
    cu.extrude, cu.bevel_depth, cu.bevel_resolution = t / 2 - r, r, 4
    cu.offset = -r
    for ps in [points, *holes]:
        ps = outline(ps)
        s = cu.splines.new('POLY')
        s.points.add(len(ps) - 1)
        for p, (x, z) in zip(s.points, ps):
            p.co = (x, z, 0, 1)
        s.use_cyclic_u = True
    ob = bpy.data.objects.new('plaque', cu)
    bpy.context.collection.objects.link(ob)
    return add(ob, m, Matrix.Translation(at) @ euler(rot) @ Matrix.Rotation(math.pi / 2, 4, 'X'))


def disc_outline(c, r, n=48, r2=None):
    return [(c[0] + r * math.cos(2 * math.pi * i / n), c[1] + (r2 or r) * math.sin(2 * math.pi * i / n)) for i in range(n)]


def star_outline(c, big, small, points=5, turn=0):
    return [(c[0] + (big if i % 2 == 0 else small) * math.sin(math.pi * i / points + math.radians(turn)), c[1] + (big if i % 2 == 0 else small) * math.cos(math.pi * i / points + math.radians(turn))) for i in range(2 * points)]


def heart_outline(c, s, n=60):
    t = np.linspace(0, 2 * math.pi, n, endpoint=False)
    return [(c[0] + s * 16 * math.sin(k) ** 3 / 17, c[1] + s * (13 * math.cos(k) - 5 * math.cos(2 * k) - 2 * math.cos(3 * k) - math.cos(4 * k)) / 17) for k in t]


def word(s, size, m, at=(0, 0, 0), rot=(0, 0, 0), t=0.03, r=0.006):
    """Un mot en relief, centré, face à la caméra."""
    cu = bpy.data.curves.new('mot', 'FONT')
    cu.body, cu.size = s, size
    cu.font = bpy.data.fonts.load(os.path.abspath(FONT), check_existing=True)
    cu.align_x, cu.align_y = 'CENTER', 'CENTER'
    cu.extrude, cu.bevel_depth, cu.offset = t / 2, r, 0.012 * size
    ob = bpy.data.objects.new('mot', cu)
    bpy.context.collection.objects.link(ob)
    return add(ob, m, Matrix.Translation(at) @ euler(rot) @ Matrix.Rotation(math.pi / 2, 4, 'X'))


def sheet(w, h, m, at=(0, 0, 0), rot=(0, 0, 0), bend=0.0, t=0.012, n=24, back=None):
    """Une feuille image, face à la caméra ; `bend` : flèche de sa courbure."""
    v, f, uv = [], [], []
    for j in range(2):
        for i in range(n + 1):
            u = i / n
            v.append(((u - 0.5) * w, bend * (4 * (u - 0.5) ** 2 - 1), (j - 0.5) * h))
    for i in range(n):
        f.append((i, i + 1, n + 2 + i, n + 1 + i))
        uv += [(i / n, 0), ((i + 1) / n, 0), ((i + 1) / n, 1), (i / n, 1)]
    ob = mesh(v, f, m, Matrix.Translation(at) @ euler(rot), angle=180)
    layer = ob.data.uv_layers.new(name='uv')
    layer.data.foreach_set('uv', np.array(uv, np.float32).reshape(-1))
    if t:
        s = ob.modifiers.new('epaisseur', 'SOLIDIFY')
        s.thickness, s.offset = t, 1
        if back is not None:
            ob.data.materials.append(paint_mat(back))
            s.material_offset, s.material_offset_rim = 1, 1
    return ob


def ribbon(line, widths, m, t=0.03, cup=0.0, across=(1, 0, 0), n=40, k=10, back=None):
    """Un ruban souple qui suit une ligne : feuille, pétale, peau. `cup` : creux de sa largeur ; `back` : la couleur de l'envers."""
    p = np.array(smooth_line(line, n))
    w = np.interp(np.linspace(0, 1, len(p)), np.linspace(0, 1, len(widths)), widths) if not callable(widths) else np.array([widths(u) for u in np.linspace(0, 1, len(p))])
    d = np.gradient(p, axis=0)
    d /= np.maximum(np.linalg.norm(d, axis=1, keepdims=True), 1e-9)
    side = np.array(across, float) - (d @ np.array(across, float))[:, None] * d
    side /= np.maximum(np.linalg.norm(side, axis=1, keepdims=True), 1e-9)
    up = np.cross(side, d)
    v, f = [], []
    for i in range(len(p)):
        for j in range(k + 1):
            u = 2 * j / k - 1
            v.append(p[i] + side[i] * u * w[i] + up[i] * cup * w[i] * u * u)
    for i in range(len(p) - 1):
        for j in range(k):
            a = i * (k + 1) + j
            f.append((a, a + 1, a + k + 2, a + k + 1))
    ob = mesh(v, f, m, angle=180)
    s = ob.modifiers.new('epaisseur', 'SOLIDIFY')
    s.thickness, s.offset = t, 0
    if back is not None:
        ob.data.materials.append(paint_mat(back))
        s.material_offset = 1
    return ob


def clay(field, lo, hi, m=None, step=0.025, tint=None, rough=0.42, coat=0.3, **more):
    """Une forme molle, donnée par son champ de distance ; `tint` : une couleur par point."""
    ob = mesh_from_field('argile', field, np.array(lo, float) - 0.37 * step, hi, step * 0.93, scale=1)
    if tint is not None:
        paint(ob, tint)
        m = material('argile', rough=rough, coat=coat, attribute='teinte', **more)
    return add(ob, m, angle=180)


def mix(c, color, k):
    """Les couleurs `c`, une par point, tirées vers `color` selon `k`."""
    k = np.clip(k, 0, 1)[:, None]
    return c * (1 - k) + np.array(srgb(color)[:3]) * k


def flatly(color, n):
    """La même couleur pour `n` points."""
    return np.tile(np.array(srgb(color)[:3]), (n, 1))


def cut(ob, tool):
    """Creuse `ob` avec `tool`, qui disparaît."""
    b = ob.modifiers.new('trou', 'BOOLEAN')
    b.object, b.operation, b.solver = tool, 'DIFFERENCE', 'EXACT'
    tool.hide_render = True
    tool.display_type = 'WIRE'
    TOOLS.append(tool)
    return ob


TOOLS = []


def eyes(c, gap, r, look=(0.0, 0.0), m='2B2430', white=False, forward=(0, -1, 0)):
    """Deux yeux ronds avec leur reflet, autour de `c`."""
    for s in (-1, 1):
        x = c[0] + s * gap / 2
        if white:
            orb((x, c[1], c[2]), (r, r * 0.55, r), paint_mat(WHITE, rough=0.2, coat=0.8))
            orb((x + look[0] * r, c[1] - r * 0.42, c[2] + look[1] * r), (r * 0.55, r * 0.3, r * 0.58), paint_mat(m, rough=0.12, coat=1.0))
            orb((x + look[0] * r - r * 0.16, c[1] - r * 0.7, c[2] + look[1] * r + r * 0.22), r * 0.14, glow(WHITE, 1.2))
        else:
            orb((x, c[1], c[2]), (r, r * 0.6, r * 1.12), paint_mat(m, rough=0.12, coat=1.0))
            orb((x - r * 0.3, c[1] - r * 0.52, c[2] + r * 0.42), r * 0.27, glow(WHITE, 1.2))


# ---- Lumière, cadre et rendu ----

# Des points dont on veut la place dans l'image finale : nom → (x, y, z).
MARKS = {}


def corners():
    """Tous les sommets, tels qu'ils seront rendus ; pas les poils, qui les suivent."""
    dg = bpy.context.evaluated_depsgraph_get()
    out = []
    for o in bpy.context.scene.objects:
        if o.type in ('MESH', 'CURVE', 'FONT') and not o.hide_render:
            e = o.evaluated_get(dg)
            me = e.to_mesh()
            if me and len(me.vertices):
                v = np.empty(len(me.vertices) * 3, np.float32)
                me.vertices.foreach_get('co', v)
                w = np.array(e.matrix_world)
                out.append(v.reshape(-1, 3) @ w[:3, :3].T + w[:3, 3])
            e.to_mesh_clear()
    return np.concatenate(out)


def shoot(path, size=400, samples=40, tilt=14, margin=0.05, bright=1.0, fine=False, persp=False, ground=None, exposure=0.0, window=None, ambient=0.80, daylight=None):
    """Éclaire et cadre ce qui est sur l'établi, puis le rend dans un carré transparent. Rend les contours, en pixels, de ce qui touche le sol.

    `window` : (x, z, largeur) fixe le cadre, pour que toutes les images d'une suite aient le même ; `ground` : les ovales (x, y, rx, ry) posés au sol ;
    `ambient` : la part de lumière qui vient de partout. Moins il y en a, plus on voit le relief. `daylight` : allume une autre lumière que les trois lampes de l'établi.
    """
    sc = bpy.context.scene
    bpy.context.view_layer.update()
    p = corners()
    mid, radius = (p.min(0) + p.max(0)) / 2, np.linalg.norm(p.max(0) - p.min(0)) / 2
    if window:
        mid, radius = np.array([window[0], 0, window[1]], float), window[2] * 0.72
    k = radius / 1.5
    a = math.radians(tilt)
    right, up, back = np.array([1, 0, 0]), np.array([0, math.sin(a), math.cos(a)]), np.array([0, -math.cos(a), math.sin(a)])
    world(srgb('FAFCFF'), srgb('FFF3E4'), ambient * bright)
    def light_at(d, width, power, color, shine=True):
        at = mid + (right * d[0] + up * d[1] + back * d[2]) * k
        o = lamp(tuple(at), tuple(mid), width * k, power * k * k * bright, srgb(color))
        o.visible_glossy = shine
    if daylight:
        daylight()
    else:
        light_at((-3.0, 4.2, 4.2), 2.6, 330, 'FFF7EC')
        light_at((3.4, 0.6, 4.6), 3.4, 85, 'FFEEE2', False)
        light_at((2.4, 3.8, -3.4), 2.0, 210, 'FFF0DA')
    u, v = (p - mid) @ right, (p - mid) @ up
    cu, cv = (u.min() + u.max()) / 2, (v.min() + v.max()) / 2
    span = max(np.ptp(u), np.ptp(v)) / (1 - 2 * margin)
    if window:
        cu, cv, span = 0.0, 0.0, window[2]
    ca = bpy.data.cameras.new('camera')
    ca.type, ca.ortho_scale, ca.clip_end = 'ORTHO', span, 500
    o = bpy.data.objects.new('camera', ca)
    o.location = mid + right * cu + up * cv + back * 40 * k
    o.rotation_euler = (math.pi / 2 - a, 0, 0)
    if persp:
        # De plus près : ce qui est devant paraît plus grand.
        ca.type, dist = 'PERSP', persp * span
        o.location = mid + right * cu + up * cv + back * dist
        depth = dist - (p - mid) @ back
        half = max(np.abs((u - cu) / depth).max(), np.abs((v - cv) / depth).max()) / (1 - 2 * margin)
        ca.angle = 2 * math.atan(half)
    bpy.context.collection.objects.link(o)
    sc.camera = o
    sc.render.resolution_x = sc.render.resolution_y = size
    # La transparence n'est pas débruitée : le verre demande plus d'échantillons.
    sc.cycles.samples = samples * 4 if fine else samples
    sc.cycles.adaptive_threshold = 0.006 if fine else 0.02
    sc.view_settings.exposure = exposure
    sc.render.filepath = path
    bpy.ops.render.render(write_still=True)
    low = p[:, 2].min()
    if ground is None:
        bases = [p[p[:, 2] < low + 0.07 * max(np.ptp(p[:, 2]), 0.3)]]
    else:
        ring_ = np.linspace(0, 6.28, 40)
        bases = [np.array([(x + rx * math.cos(t), y + ry * math.sin(t), low) for t in ring_]) for x, y, rx, ry in ([ground] if np.ndim(ground) == 1 else ground)]
    f = size / span
    spot = lambda q: np.column_stack([((q - mid) @ right - cu) * f + size / 2, size / 2 - ((q - mid) @ up - cv) * f])
    for name, q in MARKS.items():
        print('REPÈRE', name, np.round(spot(np.array([q], float))[0] / size, 4), flush=True)
    from scipy.spatial import ConvexHull
    out = []
    for base in bases:
        if len(base) >= 3:
            foot = spot(np.column_stack([base[:, :2], np.full(len(base), low)]))
            foot = foot + np.random.default_rng(0).normal(0, 0.01, foot.shape)
            out.append(foot[ConvexHull(foot).vertices])
    return out

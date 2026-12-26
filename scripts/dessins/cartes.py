"""Les objets des cartes d'activités, sur fond transparent. Les lettres n'y sont pas : l'application les écrit, dans l'écriture de l'enfant."""
import math, sys
import numpy as np
sys.path.insert(0, __file__.rsplit('/', 1)[0])
from atelier import *

C = lambda h: np.array(srgb(h)[:3])


def rbox(p, c, h, r):
    q = np.abs(p - np.array(c)) - np.array(h) + r
    return np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - r


def shape(name, field, lo, hi, step, color, rough=0.4, coat=0.35, tint=None, **more):
    # Décalée et un peu plus fine, la grille ne tombe jamais pile sur une face plate, ce qui y creuserait de petites marches.
    o = mesh_from_field(name, field, np.array(lo, float) - 0.37 * step, hi, step * 0.93, scale=1)
    if tint is not None:
        paint(o, tint)
        o.data.materials.append(material(name, rough=rough, coat=coat, attribute='teinte', **more))
    else:
        o.data.materials.append(material(name, srgb(color), rough=rough, coat=coat, **more))
    return o


def grain(v, light, dark, along=0, f=9.0):
    """Des veines de bois qui suivent l'axe `along`."""
    a, b = [i for i in range(3) if i != along]
    w = np.sin(v[:, b] * f * 2.3 + 1.6 * np.sin(v[:, along] * 1.3 + v[:, a] * 2) + 0.7 * np.sin(v[:, b] * f * 5.1))
    return blend(C(light), C(dark), 0.5 + 0.5 * w)


def studio(tilt=12, scale=2.4, center=(0, 0), fill=1.0):
    world(srgb('FAFCFF'), srgb('FFF6EA'), 0.88)
    lamp((-2.8, -4.4, 5.0), (0, 0, 0), 2.6, 300, srgb('FFF7EC'))
    lamp((3.2, -4.4, 1.4), (0, 0, 0), 3.4, 90 * fill, srgb('FFEEE2')).visible_glossy = False
    lamp((2.2, 3.4, 3.8), (0, 0, 0), 2.0, 220, srgb('FFF0DA'))
    ca = bpy.data.cameras.new('camera')
    ca.type, ca.ortho_scale = 'ORTHO', scale
    o = bpy.data.objects.new('camera', ca)
    a = math.radians(tilt)
    o.location = (center[0], -20 * math.cos(a), 20 * math.sin(a) + center[1])
    o.rotation_euler = (math.pi / 2 - a, 0, 0)
    bpy.context.collection.objects.link(o)
    bpy.context.scene.camera = o


def cube(color, frame):
    """Un cube d'enfant : bois peint, une face lisse dans son cadre."""
    def f(p):
        d = rbox(p, (0, 0, 0), (1, 1, 1), 0.26)
        q = np.maximum(np.abs(p[..., 0]), np.abs(p[..., 2]))
        r = np.linalg.norm(np.maximum(np.abs(p[..., [0, 2]]) - 0.50, 0), axis=-1) - 0.28
        groove = np.maximum(np.abs(r) - 0.022, np.abs(p[..., 1] + 1.0) - 0.035)
        return carve(d, groove, 0.03)
    def tint(v):
        r = np.linalg.norm(np.maximum(np.abs(v[:, [0, 2]]) - 0.50, 0), axis=-1) - 0.28
        inside = step(0.03, -0.01, r) * step(-0.90, -0.96, v[:, 1])
        return blend(C(frame), C(color), inside)
    shape('cube', f, (-1.1,) * 3, (1.1,) * 3, 0.022, None, tint=tint)


def puzzle():
    """Deux morceaux qui s'emboîtent : la consonne, puis la voyelle."""
    def plate(p, cx, w, h, r):
        q = np.abs(np.stack([p[..., 0] - cx, p[..., 2]], -1)) - np.array([w, h]) + r
        return np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - r
    disc = lambda p, x, r: np.hypot(p[..., 0] - x, p[..., 2]) - r
    def thick(d, p, r=0.09):
        w = np.stack([d + r, np.abs(p[..., 1]) - 0.24 + r], -1)
        return np.minimum(w.max(-1), 0) + np.linalg.norm(np.maximum(w, 0), axis=-1) - r
    left = lambda p: thick(union(plate(p, -0.84, 0.80, 0.86, 0.26), disc(p, 0.13, 0.235), 0.07), p)
    right = lambda p: thick(carve(plate(p, 0.84, 0.80, 0.86, 0.26), disc(p, 0.13, 0.275), 0.05), p)
    shape('gauche', left, (-1.75, -0.35, -1), (0.5, 0.35, 1), 0.016, 'FFFFFF')
    shape('droite', right, (-0.1, -0.35, -1), (1.75, 0.35, 1), 0.016, '4C86EE')


def slate():
    outer = lambda p: rbox(p, (0, 0, 0), (1.36, 0.13, 1.06), 0.10)
    def frame(p):
        q = p.copy()
        flat = np.linalg.norm(np.maximum(np.abs(q[..., [0, 2]]) - np.array([1.36, 1.06]) + 0.26, 0), axis=-1) - 0.26
        d = np.maximum(flat, np.abs(q[..., 1]) - 0.11) - 0.04
        inner = np.linalg.norm(np.maximum(np.abs(q[..., [0, 2]]) - np.array([1.12, 0.82]) + 0.10, 0), axis=-1) - 0.10
        return np.maximum(d, -np.maximum(inner, q[..., 1] - 0.02))
    shape('cadre', frame, (-1.5, -0.3, -1.2), (1.5, 0.3, 1.2), 0.022, None, rough=0.5, tint=lambda v: grain(v, 'E9B06F', 'CF8B4B', 0, 7))
    shape('ardoise', lambda p: np.maximum(np.maximum(np.abs(p[..., 0]) - 1.2, np.abs(p[..., 2]) - 0.9), np.abs(p[..., 1] - 0.02) - 0.03), (-1.3, -0.1, -1), (1.3, 0.1, 1), 0.03, '2F3A6E', rough=0.75, coat=0.0)
    # Le crayon, posé en travers du coin.
    a, b = np.array([1.62, -0.34, -0.42]), np.array([0.98, -0.34, -1.14])
    axis = unit((b - a)[None])[0]
    def pencil(p):
        t = (p - a) @ axis
        r = np.linalg.norm(p - a - t[..., None] * axis, axis=-1)
        long = np.linalg.norm(b - a)
        body = np.maximum(r - 0.125, np.maximum(-t, t - long + 0.26))
        point = np.maximum(np.maximum(r - 0.125 * np.clip((long + 0.03 - t) / 0.29, 0, 1), long - 0.27 - t), t - long)
        return np.minimum(body, point) - 0.012
    def tint(v):
        t = (v - a) @ axis
        long = np.linalg.norm(b - a)
        c = np.tile(C('F0483E'), (len(v), 1))
        c = blend(c[0], C('FFE1B5'), step(long - 0.27, long - 0.25, t))
        c = np.where((t > long - 0.08)[:, None], C('F0483E'), c)
        c = np.where((t < 0.15)[:, None], C('FFB7CB'), c)
        return np.where(((t >= 0.15) & (t < 0.22))[:, None], C('E9EDF5'), c)
    shape('crayon', pencil, np.minimum(a, b) - 0.25, np.maximum(a, b) + 0.25, 0.014, None, tint=tint)


def digits():
    """« 1 2 3 » en gros chiffres de bois arrondis, tracés comme à l'école."""
    def stroke(points, r):
        return tube_of(*curve([(x, 0, z) for x, z in points], [r] * len(points), n=60))
    def tube_of(points, radii):
        P = np.array(points)
        def f(p):
            # Un boudin un peu aplati : sa face se lit bien, ses bords restent doux.
            q = p * np.array([1, 0.72, 1])
            d = None
            for a, b, r in zip(P, P[1:], radii):
                e = round_cone(q, a, b, r, r)
                d = e if d is None else np.minimum(d, e)
            return d
        return f
    both = lambda f, g: lambda p: union(f(p), g(p), 0.05)
    r = 0.20
    one = both(stroke([(-0.34, 0.42), (-0.16, 0.56), (0.10, 0.80)], r), stroke([(0.10, 0.80), (0.10, 0.0), (0.10, -0.80)], r))
    two = both(stroke([(-0.42, 0.44), (-0.26, 0.72), (0.04, 0.82), (0.36, 0.66), (0.42, 0.34), (0.24, 0.00), (-0.12, -0.42), (-0.44, -0.80)], r), stroke([(-0.44, -0.80), (0.0, -0.80), (0.48, -0.80)], r))
    three = both(stroke([(-0.40, 0.60), (-0.18, 0.79), (0.10, 0.81), (0.36, 0.62), (0.34, 0.28), (0.12, 0.08), (-0.08, 0.05)], r),
                 stroke([(-0.08, 0.05), (0.18, 0.02), (0.42, -0.18), (0.44, -0.50), (0.20, -0.78), (-0.14, -0.82), (-0.44, -0.62)], r))
    for f, x, z, turn, color in ((one, -1.36, 0.0, 6, 'F2604F'), (two, -0.10, 0.0, -2, '3F78E8'), (three, 1.36, 0.0, 4, '27A05A')):
        o = shape('chiffre', f, (-0.85, -0.42, -1.15), (0.85, 0.42, 1.15), 0.017, color, rough=0.32, coat=0.5)
        o.location, o.rotation_euler = (x, 0, z), (0, math.radians(turn), math.radians(-10))


def triangle():
    """Un triangle de bois aux coins ronds : trois points écartés d'un rayon, puis une tranche adoucie."""
    pts = np.array([(-0.74, -0.58), (0.74, -0.58), (0.0, 0.66)])
    def f(p):
        inside, away = None, None
        for a, b in zip(pts, np.roll(pts, -1, 0)):
            e = b - a
            n = np.array([e[1], -e[0]]) / np.linalg.norm(e)
            x, z = p[..., 0] - a[0], p[..., 2] - a[1]
            s = x * n[0] + z * n[1]
            t = np.clip((x * e[0] + z * e[1]) / (e @ e), 0, 1)
            r = np.hypot(x - t * e[0], z - t * e[1])
            inside = s if inside is None else np.maximum(inside, s)
            away = r if away is None else np.minimum(away, r)
        d = np.where(inside > 0, away, -away) - 0.24
        w = np.stack([d + 0.12, np.abs(p[..., 1]) - 0.36 + 0.12], -1)
        return np.minimum(w.max(-1), 0) + np.linalg.norm(np.maximum(w, 0), axis=-1) - 0.12
    o = shape('triangle', f, (-1.3, -0.5, -1.1), (1.3, 0.5, 1.2), 0.02, 'FFC02B')
    o.rotation_euler = (0, 0, math.radians(-14))


def square():
    o = shape('carre', lambda p: rbox(p, (0, 0, 0), (0.853, 0.353, 0.853), 0.2), (-1,) * 3, (1,) * 3, 0.0171, '27A05A')
    o.rotation_euler = (0, 0, math.radians(-14))


def chest():
    """Le coffre à jouets, qui déborde : un ballon, un cube, un ourson, une étoile."""
    def box(p):
        d = rbox(p, (0, 0, -0.45), (1.30, 0.66, 0.62), 0.12)
        return np.maximum(d, -rbox(p, (0, 0, 0.2), (1.14, 0.50, 1.1), 0.08))
    def tint(v):
        plank = np.abs(((v[:, 2] + 1.07) % 0.41) - 0.0) < 0.022
        c = grain(v, 'EDB878', 'D9975A', 0, 6)
        return np.where((plank & (np.abs(v[:, 1]) > 0.6))[:, None], C('A9683A'), c)
    shape('coffre', box, (-1.5, -0.8, -1.2), (1.5, 0.8, 0.4), 0.022, None, rough=0.5, tint=tint)
    band = lambda p: np.maximum(rbox(p, (0, 0, 0.12), (1.37, 0.73, 0.10), 0.07), -rbox(p, (0, 0, 0.2), (1.12, 0.48, 1.1), 0.08))
    shape('bord', band, (-1.5, -0.8, -0.1), (1.5, 0.8, 0.35), 0.02, None, rough=0.45, tint=lambda v: grain(v, 'F6C78A', 'E5A867', 0, 7))
    def star(p):
        x, z = p[..., 0], p[..., 2] + 0.50
        a = np.arctan2(x, z)
        k = np.round(a / (2 * np.pi / 5)) * (2 * np.pi / 5)
        r = np.hypot(x, z)
        q = np.stack([np.abs(r * np.sin(a - k)), (p[..., 1] + 0.68) * 1.2, r * np.cos(a - k)], -1)
        return union(round_cone(q, (0, 0, 0.02), (0, 0, 0.27), 0.14, 0.045), np.linalg.norm(q, axis=-1) - 0.13, 0.05)
    shape('etoile', star, (-0.5, -0.95, -1), (0.5, -0.5, 0.0), 0.014, 'FFFDF6')
    ball_c, ball_r = np.array([-0.02, -0.12, 0.56]), 0.52
    def stripes(v):
        q = unit(v - ball_c)
        t = q[:, 0] * 0.35 + q[:, 2] * 0.94
        c = blend(C('FFFDF8'), C('F0483E'), step(0.23, 0.25, np.abs(t)))
        cap = step(0.855, 0.87, t)[:, None]
        return c * (1 - cap) + C('FFC533') * cap
    shape('ballon', lambda p: np.linalg.norm(p - ball_c, axis=-1) - ball_r, ball_c - 0.6, ball_c + 0.6, 0.009, None, rough=0.25, coat=0.6, tint=stripes)
    o = shape('cube', lambda p: rbox(p, (0, 0, 0), (0.36, 0.36, 0.36), 0.09), (-0.45,) * 3, (0.45,) * 3, 0.016, '27A05A')
    o.location, o.rotation_euler = (0.80, 0.02, 0.46), (0.12, 0.30, -0.5)
    # L'ourson
    bx = np.array([-0.80, 0.0, 0.46])
    def bear(p):
        q = p - bx
        q = np.stack([np.abs(q[..., 0]), q[..., 1], q[..., 2]], -1)
        d = ellipsoid(q, (0, 0, 0.10), (0.34, 0.31, 0.31))
        d = union(d, np.linalg.norm(q - np.array([0.26, 0.02, 0.37]), axis=-1) - 0.125, 0.04)
        d = union(d, ellipsoid(q, (0, -0.27, 0.02), (0.15, 0.10, 0.11)), 0.03)
        return union(d, ellipsoid(q, (0, 0, -0.36), (0.28, 0.24, 0.26)), 0.05)
    def bear_tint(v):
        q = v - bx
        x = np.abs(q[:, 0])
        light = (np.hypot(x, q[:, 2] - 0.02) < 0.155) & (q[:, 1] < -0.22) | (np.hypot(x - 0.26, q[:, 2] - 0.37) < 0.07) & (q[:, 1] < 0)
        return np.where(light[:, None], C('F7DDB9'), C('B9794B'))
    m = material('ourson', rough=0.75, attribute='teinte', sheen=0.4)
    b = mesh_from_field('ourson', bear, bx - 0.75, bx + 0.6, 0.02, scale=1)
    paint(b, bear_tint)
    b.data.materials.append(m)
    fur('ourson_poil', b, 30_000, lambda p, n: np.full(len(p), 0.035), lambda p, n: bear_tint(p), lambda p, n: np.tile([0, -0.2, -1.0], (len(p), 1)), m, stand=0.5, root=0.006, tip=0.002)
    dark = material('noir', srgb('35232E'), rough=0.2, coat=0.6)
    for s in (-1, 1):
        ball('oeil', bx + (0.115 * s, -0.295, 0.15), 0.036, dark)
    ball('truffe', bx + (0, -0.375, 0.055), (0.05, 0.035, 0.036), dark)


def drum():
    R = 1.0
    body = lambda p: np.maximum(np.hypot(p[..., 0], p[..., 1]) - R, np.abs(p[..., 2]) - 0.62)
    shape('caisse', body, (-1.1, -1.1, -0.7), (1.1, 1.1, 0.7), 0.018, 'EE4B40', rough=0.3)
    for z in (-0.60, 0.60):
        shape('cercle', lambda p, z=z: np.hypot(np.maximum(np.abs(np.hypot(p[..., 0], p[..., 1]) - R - 0.03) - 0.03, 0), np.maximum(np.abs(p[..., 2] - z) - 0.085, 0)) - 0.035, (-1.2, -1.2, z - 0.2), (1.2, 1.2, z + 0.2), 0.02, 'FFC533', rough=0.25, coat=0.6)
    shape('peau', lambda p: np.maximum(np.hypot(p[..., 0], p[..., 1]) - 0.99, np.abs(p[..., 2] - 0.62) - 0.03) - 0.01, (-1.1, -1.1, 0.5), (1.1, 1.1, 0.7), 0.02, 'FFFBF2', rough=0.6, coat=0.0)
    white, gold = material('corde', srgb('FFFDF8'), rough=0.6), material('perle', srgb('FFC533'), rough=0.2, coat=0.6)
    n = 16
    P = [np.array([(R + 0.03) * math.sin(2 * math.pi * i / n), -(R + 0.03) * math.cos(2 * math.pi * i / n), 0.47 if i % 2 else -0.47]) for i in range(n + 1)]
    for a, b in zip(P, P[1:]):
        o = mesh_from_field('corde', lambda p: round_cone(p, a, b, 0.032, 0.032), np.minimum(a, b) - 0.06, np.maximum(a, b) + 0.06, 0.016, scale=1)
        o.data.materials.append(white)
    for q in P[:-1]:
        ball('perle', q, 0.062, gold)
    # Deux baguettes croisées, posées sur la peau.
    wood = material('baguette', srgb('F0C089'), rough=0.45, coat=0.3)
    for s in (-1, 1):
        a, b = np.array([1.25 * s, -0.55, 1.02]), np.array([-0.38 * s, 0.10 + 0.12 * s, 0.76 + 0.05 * s])
        o = mesh_from_field('baguette', lambda p: np.minimum(round_cone(p, a, b, 0.062, 0.048), ellipsoid(p, b, (0.14, 0.12, 0.11))), np.minimum(a, b) - 0.2, np.maximum(a, b) + 0.2, 0.016, scale=1)
        o.data.materials.append(wood)


def disc():
    o = shape('rond', lambda p: np.linalg.norm(np.maximum(np.stack([np.hypot(p[..., 0], p[..., 2]) - 0.76, np.abs(p[..., 1]) - 0.22], -1), 0), axis=-1) - 0.13, (-1, -0.45, -1), (1, 0.45, 1), 0.018, '4C86EE')
    o.rotation_euler = (0, 0, math.radians(-14))


def ear():
    """Une oreille, et le son qui y entre : trois arcs de plus en plus grands."""
    skin, deep = 'FFC9A3', 'EE9F78'
    line = lambda pts, rad: curve([(x, y, z) for x, y, z in pts], rad, n=70)
    # Le pavillon : un ovale plus large en haut, le lobe en bas, puis le creux et ses deux plis.
    rim = line([(-0.30, -0.10, 0.30), (-0.28, -0.14, 0.74), (0.06, -0.16, 1.02), (0.46, -0.16, 0.90), (0.66, -0.14, 0.46), (0.54, -0.12, -0.02), (0.30, -0.12, -0.42), (0.14, -0.12, -0.74), (-0.14, -0.10, -0.86)],
               [0.11, 0.14, 0.155, 0.16, 0.155, 0.145, 0.14, 0.16, 0.17])
    fold = line([(0.10, -0.10, 0.66), (0.34, -0.12, 0.46), (0.30, -0.13, 0.10), (0.08, -0.12, -0.20), (-0.10, -0.10, -0.38)], [0.06, 0.085, 0.09, 0.085, 0.07])
    flap = line([(-0.34, -0.08, 0.22), (-0.24, -0.14, 0.02), (-0.30, -0.10, -0.20)], [0.09, 0.12, 0.09])
    hole = lambda p: ellipsoid(p, (-0.02, -0.20, 0.06), (0.20, 0.24, 0.24))
    def f(p):
        plate = union(ellipsoid(p, (0.14, 0.02, 0.42), (0.52, 0.16, 0.62)), ellipsoid(p, (-0.02, 0.02, -0.48), (0.34, 0.15, 0.44)), 0.22)
        d = union(plate, tube(p, *rim), 0.07)
        d = union(d, tube(p, *fold), 0.06)
        d = carve(d, hole(p), 0.08)
        return union(d, tube(p, *flap), 0.07)
    def tint(v):
        near = np.minimum(np.minimum(tube(v, *rim), tube(v, *fold)), tube(v, *flap))
        return blend(C(skin), C(deep), 0.85 * step(0.02, 0.16, near) * step(0.05, -0.05, v[:, 1]))
    o = shape('oreille', f, (-0.65, -0.45, -1.2), (0.95, 0.35, 1.3), 0.017, None, tint=tint, rough=0.5, coat=0.12, sss=0.08)
    o.location = (0.62, 0, 0)
    # Le son arrive de la gauche.
    for k, (r, color) in enumerate(((0.46, 'FFC533'), (0.84, 'F2604F'), (1.22, '4C86EE'))):
        a = np.radians(np.linspace(180 - 38, 180 + 38, 24))
        pts = [(0.24 + r * math.cos(t), -0.05, 0.05 + r * math.sin(t)) for t in a]
        shape('son', lambda p: tube(p, pts, [0.085] * len(pts)), (-1.25, -0.25, -1.1), (0.5, 0.2, 1.2), 0.017, color, rough=0.3, coat=0.5)


OBJECTS = {
    'cube_blanc': (320, 320, lambda: cube('FFFFFF', 'F6E3C6'), dict(tilt=13, scale=2.42)),
    'cube_bleu': (260, 260, lambda: cube('4C86EE', '3D74DB'), dict(tilt=13, scale=2.42)),
    'cube_corail': (260, 260, lambda: cube('F2604F', 'DE4A3C'), dict(tilt=13, scale=2.42)),
    'syllabe': (560, 308, puzzle, dict(tilt=10, scale=3.4)),
    'ardoise': (560, 400, slate, dict(tilt=8, scale=3.5, center=(0.12, -0.06))),
    'chiffres': (620, 330, digits, dict(tilt=10, scale=4.15)),
    'triangle': (260, 260, triangle, dict(tilt=14, scale=2.5, center=(0, 0.05))),
    'carre': (240, 240, square, dict(tilt=14, scale=2.3)),
    'coffre': (560, 480, chest, dict(tilt=13, scale=3.05, center=(0, 0.0))),
    'tambour': (560, 480, drum, dict(tilt=24, scale=2.95, center=(0, 0.16))),
    'rond': (240, 240, disc, dict(tilt=14, scale=2.3)),
    'oreille': (520, 440, ear, dict(tilt=6, scale=2.75, center=(0.13, 0.06))),
}
if __name__ == '__main__':
    out, samples, zoom, names = sys.argv[1], int(sys.argv[2]), float(sys.argv[3]), sys.argv[4:] or list(OBJECTS)
    for name in names:
        w, h, make, view = OBJECTS[name]
        scene(round(w * zoom), round(h * zoom), samples)
        make()
        studio(**view)
        render(f'{out}/{name}.png')
        print(name, flush=True)

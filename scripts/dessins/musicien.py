"""Léo musicien : son corps sans bras, puis chaque instrument dans ses pattes, un calque par morceau qui bouge.

    python musicien.py out/leo 1000 72 [calques]      comme leo.py ; ensuite exporter.py
    python musicien.py out/leo 300 8 [calques]        un essai rapide : presque sans poils

Même repère que leo.py : 240 × 240 vu de face, x vers la droite, z vers le haut, -y vers nous. La tête et le corps cachent ce qui passe derrière eux.
"""
import math, sys, time
import numpy as np
sys.path.insert(0, __file__.rsplit('/', 1)[0])
from objets_suites import *
import leo

SIDE, SAMPLES = int(sys.argv[2]), int(sys.argv[3])
THICK = 1.0 if SIDE > 500 else 0.12
GROUPS = {}


class group:
    """Tout ce qui se modèle ici porte ce nom de calque."""
    def __init__(self, name):
        self.name = name

    def __enter__(self):
        self.before = set(bpy.data.objects)

    def __exit__(self, *_):
        GROUPS.setdefault(self.name, []).extend(o for o in bpy.data.objects if o not in self.before)


def arm(points, radii, count=20_000, mitten=17.0):
    """Une patte, de l'épaule à la moufle sombre."""
    line, rad = curve(points, radii, 24)
    line = np.array(line)
    end = np.array(points[-1], float)
    way = np.gradient(line, axis=0)
    reach = max(rad) + 3
    # La moufle : ce qui est près du bout, compté le long de la patte.
    along = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(line, axis=0), axis=1))])

    def where(p):
        return np.concatenate([np.linalg.norm(c[:, None] * 100 - line[None], axis=2).argmin(1) for c in np.array_split(p, max(1, len(p) // 20000))])

    def color(p, n=None):
        left = along[-1] - along[where(p)] + noise(p) * 1.2
        return blend(leo.DARK, blend(leo.ORANGE, leo.DEEP, np.full(len(p), 0.35))[0], step(mitten - 1.5, mitten + 1.5, left))

    name = f'patte{len(bpy.data.objects)}'
    o = mesh_from_field(name + '_peau', lambda p: tube(p, line, rad), line.min(0) - reach, line.max(0) + reach, 1.5)
    paint(o, color)
    o.data.materials.append(bpy.data.materials['peau'])
    fur(name + '_poil', o, int(count * THICK), lambda p, n: np.full(len(p), 0.034), color, lambda p, n: unit(way[where(p)]), bpy.data.materials['poil'], stand=0.35)


noise = leo.noise


def low_arm(s):
    """La patte au repos, comme dans `corps`."""
    arm([(30 * s, -8, 78), (43 * s, -16, 64), (42 * s, -26, 52)], [10, 10.5, 10.5])


def stick(a, b, r=(0.024, 0.02), knob=0.055, color=None):
    pipe([a, b], list(r), wood('F4CB98', 'DDA665', along='X'), n=10)
    orb(b, knob, paint_mat(color, rough=0.25, coat=0.8) if color else wood('F4CB98', 'DDA665'))


def aim(at, to, turn=0):
    """Place un objet dont l'axe est x : de [at] vers [to]."""
    d = np.array(to, float) - np.array(at, float)
    yaw, pitch = math.degrees(math.atan2(d[1], d[0])), math.degrees(math.atan2(d[2], math.hypot(d[0], d[1])))
    return placed(tuple(np.array(at) / 100), rot=(0, 0, yaw)), placed(rot=(0, -pitch, 0)), placed(rot=(turn, 0, 0))


def build():
    leo.build()
    with group('bras_gauche'):
        low_arm(-1)
    # ---- Trompette ----
    with group('trompette'):
        a, b, c = aim((-1, -78, 104), (66, -122, 100))
        with a, b, c, placed(scale=1.28):
            trumpet_alone()
        arm([(29, -8, 72), (58, -46, 64), (44, -96, 76)], [10, 10, 10.5])
        arm([(-29, -8, 72), (-40, -52, 66), (3, -88, 77)], [10, 10, 10])
    # ---- Flûte ----
    with group('flute'):
        with placed((0, -0.79, 1.055), rot=(-22, 0, 0), scale=(1.45, 1.45, 1.2)):
            recorder_alone()
        arm([(29, -8, 76), (46, -46, 74), (13, -96, 82)], [10, 10, 9.5])
        arm([(-29, -8, 70), (-46, -46, 60), (-12, -108, 60)], [10, 10, 9.5])
    # ---- Tambour ----
    with group('tambour'):
        with placed((0, -0.70, 0.37), rot=(24, 0, 0), scale=(0.35, 0.35, 0.24)):
            drum_alone()
    for s, n in ((-1, 'baguette_g'), (1, 'baguette_d')):
        with group(n):
            arm([(29 * s, -8, 76), (52 * s, -34, 72), (52 * s, -66, 74)], [10, 10, 10])
            stick((0.57 * s, -0.70, 0.83), (0.12 * s, -0.84, 0.61), r=(0.028, 0.023), knob=0.062)
    # ---- Clochette ----
    with group('clochette'):
        arm([(29, -8, 74), (58, -22, 76), (82, -36, 98)], [10, 10, 11])
        with placed((0.83, -0.40, 0.78), rot=(0, 0, 0), scale=0.24):
            bell_alone()
    # ---- Maracas ----
    for s, n, c in ((-1, 'maraca_g', RED), (1, 'maraca_d', BLUE)):
        with group(n):
            arm([(29 * s, -8, 74), (56 * s, -26, 66), (74 * s, -42, 76)], [10, 10, 10.5])
            with placed((0.74 * s, -0.47, 0.79), rot=(0, 24 * s, 0), scale=0.35):
                maraca(c, handle=0.62)
    # ---- Bloc de bois ----
    with group('bloc'):
        with placed((-0.14, -0.74, 0.62), rot=(16, 0, 8)):
            wood_block_alone()
        arm([(-29, -8, 74), (-54, -40, 58), (-36, -84, 52)], [10, 10, 10])
    with group('maillet'):
        arm([(29, -8, 76), (56, -34, 76), (58, -62, 88)], [10, 10, 10.5])
        stick((0.63, -0.66, 0.96), (0.06, -0.80, 0.80), knob=0.075, color=RED)
    # ---- La patte à l'oreille ----
    with group('ecoute'):
        arm([(29, -8, 72), (84, -10, 86), (76, -12, 158)], [10, 11, 13])
    # ---- Une patte seule, vue de près : elle tape sur le grand tambour, ou écrit à la craie. Le bras est long : son épaule reste hors de l'image ----
    with group('patte'):
        arm([(92, -20, 24), (58, -24, 104), (-20, -28, 172), (-58, -30, 196), (-86, -30, 214)], [22, 20, 16, 14, 19], count=60_000, mitten=36)
    with group('patte_craie'):
        arm([(92, -20, 24), (64, -24, 92), (-6, -28, 154), (-46, -30, 178), (-74, -30, 196)], [22, 20, 16, 14, 19], count=60_000, mitten=36)
        cyl((-0.78, -0.46, 2.00), (-1.08, -0.56, 2.30), 0.052, matte('FFFFFF'), r2=0.045, bevel=0.012)


ALONE = ['patte', 'patte_craie']
LAYERS = ['corps_seul', 'bras_gauche', 'trompette', 'flute', 'tambour', 'baguette_g', 'baguette_d', 'clochette', 'maraca_g', 'maraca_d', 'bloc', 'maillet', 'ecoute'] + ALONE

if __name__ == '__main__':
    out, names = sys.argv[1], sys.argv[4:] or LAYERS
    scene(SIDE, SIDE, SAMPLES)
    if THICK < 1:
        plain = leo.fur
        leo.fur = lambda name, ob, count, *a, **k: plain(name, ob, max(200, int(count * THICK)), *a, **k)
    build()
    leo.lights()
    ortho((0, 1.2), 2.4)
    mine = {o for g in GROUPS.values() for o in g}
    head = ('tete_', 'oreilles_', 'meche_')
    trunk = ('corps_', 'pieds_', 'collier', 'cle')
    for name in names:
        t0 = time.time()
        shown = set(GROUPS.get(name, []))
        for o in bpy.data.objects:
            if o.type not in ('MESH', 'CURVES', 'CURVE', 'FONT'):
                continue
            of_leo = o not in mine and o.name.startswith(head + trunk)
            o.is_holdout = False
            if name == 'corps_seul':
                # Le corps nu, sous l'ombre de la tête.
                o.hide_render, seen = not of_leo, o.name.startswith(trunk)
            elif name in ALONE:
                o.hide_render, seen = o not in shown, True
            else:
                # Léo est là pour faire de l'ombre et cacher les épaules, mais il ne se voit pas.
                o.hide_render, seen = not (of_leo or o in shown), True
                o.is_holdout = of_leo
            o.visible_camera = seen
        bpy.context.scene.render.filepath = f'{out}/{name}.png'
        bpy.ops.render.render(write_still=True)
        print(name, round(time.time() - t0, 1), flush=True)

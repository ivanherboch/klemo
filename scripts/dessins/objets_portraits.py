"""Les images de profil des enfants : les personnages de la bibliothèque, cadrés sur leur tête, et quelques copains de plus."""
import objets_betes as betes
import objets_gens as gens
from objets import *
from objets_betes import HEAD, cone, flatly, mirror, mix, muzzle_mouth, sitting, smile, spot
from objets_betes import face as muzzle_face

FACE_ON = (0, 0, 14)


def portrait(name, x, z, width, tilt=6, **more):
    """Range un portrait sous le nom `avatar_…` : son cadre est centré en (x, z) et large de `width`."""
    def keep(f):
        f.__name__ = f'avatar_{name}'
        return drawing(tilt=tilt, floor=False, window=(x, z, width), **more)(f)
    return keep


# Ceux que l'application montre déjà en entier.

portrait('chat', 0, 0.46, 2.3)(lambda: betes.kitten())
portrait('chien', 0, 0.34, 2.1)(lambda: betes.puppy())
portrait('vache', -0.55, 0.38, 1.95)(lambda: betes.calf())
portrait('cochon', -0.55, 0.40, 1.7)(lambda: betes.piglet())
portrait('poussin', 0.16, 0.36, 1.75)(lambda: betes.chick())
portrait('dinosaure', -1.0, 1.02, 1.6)(lambda: betes.dinosaur())
portrait('fee', 0, 0.36, 1.6)(lambda: gens.fairy())
portrait('princesse', 0, 0.46, 1.75)(lambda: gens.princess())


@portrait('mouton', -0.53, 0.40, 1.85)
def _():
    betes.lamb()
    # De près, le museau se voit : il est de la couleur du visage, sous le nez et la bouche.
    orb((-0.55, -0.62, 0.26), (0.20, 0.205, 0.18), matte('F6D3B8'))


# Les autres, dans la même pâte : une grosse tête et de petits yeux brillants.

@portrait('renard', 0, 0.46, 2.3)
def _():
    with placed(rot=FACE_ON):
        tint, ears, _tail = gens.canine('F0772A', '5A3328', 'FFF6EA', '5A3328', False)
        sitting(tint, ears, muzzle=(0.22, 0.30, 0.16), belly=(0.44, 0.40, 0.62))
        eyes(tuple(HEAD + (0, -0.52, 0.06)), 0.48, 0.09)
        orb((0, -0.86, 0.34), (0.085, 0.055, 0.065), paint_mat(BLACK, rough=0.1, coat=1.0))
        muzzle_mouth((0, -0.80, 0.18), 0.10, 0.05, m='5A2A1A')
        for s in (-1, 1):
            orb(tuple(HEAD + (0.42 * s, -0.40, -0.12)), (0.10, 0.045, 0.07), matte('FF9E8A'), rot=(0, 0, 40 * s))


@portrait('lapin', 0, 0.62, 2.3)
def _():
    with placed(rot=FACE_ON):
        def ears(q):
            return cone(q, (0.20, 0.06, 0.85), (0.34, 0.10, 1.50), 0.13, 0.15, 2.0)

        def tint(v):
            c = flatly('E9D3BA', len(v))
            c = mix(c, 'FFFFFF', spot(v, (0, 0.20), (0.26, 0.20)) * (v[:, 1] < -0.4))
            c = mix(c, 'FFFFFF', spot(v, (0, -0.45), (0.26, 0.38)) * (v[:, 1] < -0.2))
            return mix(c, 'FFB0C2', step(0.02, -0.01, cone(mirror(v), (0.22, -0.02, 0.92), (0.33, -0.02, 1.46), 0.07, 0.085, 1.0)) * (v[:, 1] < 0.04))
        sitting(tint, ears, muzzle=(0.22, 0.16, 0.15), hi=(1.3, 0.9, 1.8))
        muzzle_face(nose='F07C9A', nose_r=(0.065, 0.04, 0.045), nose_y=-0.66)
        for s in (-1, 1):
            orb((0.035 * s, -0.655, 0.165), (0.036, 0.025, 0.055), paint_mat(WHITE, rough=0.2, coat=0.8))
        muzzle_mouth((0, -0.675, 0.23), 0.09, 0.05)


def bear(fur, light_, ear, eye=0.085, patches=None):
    """Une tête d'ours : oreilles rondes, museau clair."""
    def ears(q):
        return ellipsoid(q, (0.47, 0.04, 0.88), (0.22, 0.13, 0.22))

    def tint(v):
        c = flatly(fur, len(v))
        c = mix(c, light_, spot(v, (0, 0.24), (0.27, 0.20)) * (v[:, 1] < -0.4))
        q = mirror(v)
        c = mix(c, ear, step(0.04, 0.0, ellipsoid(q, (0.47, 0.04, 0.88), (0.22, 0.13, 0.22))) * (q[:, 2] > 0.80) if patches else spot(q, (0.47, 0.89), (0.13, 0.13)) * (v[:, 1] < 0.02))
        if patches:
            a = math.radians(32)
            dx, dz = q[:, 0] - 0.265, q[:, 2] - 0.46
            u, w = dx * math.cos(a) - dz * math.sin(a), dx * math.sin(a) + dz * math.cos(a)
            c = mix(c, patches, step(1.12, 0.94, np.hypot(u / 0.145, w / 0.19)) * (v[:, 1] < -0.2))
            c = mix(c, patches, step(-0.06, -0.12, v[:, 2]) * ((np.abs(v[:, 0]) > 0.30) | (v[:, 2] < -0.55)))
        return c
    sitting(tint, ears, muzzle=(0.27, 0.22, 0.19))
    muzzle_face(eye=eye, nose_r=(0.105, 0.06, 0.07))
    muzzle_mouth((0, -0.755, 0.21), 0.10, 0.05)


@portrait('ours', 0, 0.40, 2.0)
def _():
    with placed(rot=FACE_ON):
        bear('A66A3C', 'F3DDB8', 'E3B487')


@portrait('panda', 0, 0.40, 2.0)
def _():
    with placed(rot=FACE_ON):
        bear('FFFFFF', 'FFFFFF', '34384C', eye=0.08, patches='4C5268')
        for s in (-1, 1):
            orb((0.25 * s - 0.028, -0.632, 0.52), 0.027, glow(WHITE, 1.2))


@portrait('koala', 0, 0.40, 2.25)
def _():
    with placed(rot=FACE_ON):
        def ears(q):
            return ellipsoid(q, (0.72, 0.04, 0.72), (0.34, 0.15, 0.33))

        def tint(v):
            c = flatly('A7B0C3', len(v))
            c = mix(c, 'FBEFF2', spot(mirror(v), (0.74, 0.72), (0.21, 0.21), 0.05) * (v[:, 1] < 0.0) * (np.abs(v[:, 0]) > 0.52))
            return mix(c, 'FFFFFF', spot(v, (0, -0.45), (0.28, 0.40)) * (v[:, 1] < -0.2))
        sitting(tint, ears, muzzle=(0.24, 0.12, 0.17))
        eyes(tuple(HEAD + (0, -0.53, 0.06)), 0.54, 0.08)
        orb((0, -0.68, 0.38), (0.125, 0.085, 0.19), paint_mat('34384C', rough=0.2, coat=0.9))
        smile((0, -0.625, 0.12), 0.09, 0.04)
        for s in (-1, 1):
            orb(tuple(HEAD + (0.42 * s, -0.40, -0.14)), (0.10, 0.045, 0.07), matte('FFA9B8'), rot=(0, 0, 40 * s))


@portrait('lion', 0, 0.40, 2.35)
def _():
    with placed(rot=FACE_ON):
        def mane(q):
            t = np.arctan2(q[..., 2] - 0.42, q[..., 0])
            return ellipsoid(q, HEAD + (0, 0.20, 0.0), (0.93, 0.42, 0.93)) + 0.045 * np.cos(14 * t)

        def ears(q):
            return np.minimum(mane(q), ellipsoid(q, (0.50, -0.14, 0.94), (0.17, 0.11, 0.17)))

        def tint(v):
            q = mirror(v)
            c = flatly('F9C763', len(v))
            hair = (np.hypot(q[:, 0] / 0.665, (q[:, 2] - 0.42) / 0.575) > 1.0) & (q[:, 2] > -0.52) & (ellipsoid(q, (0.50, -0.14, 0.94), (0.17, 0.11, 0.17)) > 0.03)
            c = mix(c, 'C8652A', hair * 1.0)
            c = mix(c, 'FFF3DC', spot(v, (0, 0.23), (0.26, 0.19)) * (v[:, 1] < -0.4))
            return mix(c, 'F3A27A', spot(q, (0.50, 0.95), (0.10, 0.10)) * (v[:, 1] < -0.18))
        sitting(tint, ears, lo=(-1.3, -1.05, -1.2), hi=(1.3, 0.9, 1.6))
        muzzle_face(nose='8A3F2C', nose_r=(0.10, 0.055, 0.065), cheeks='FF9A7A')
        muzzle_mouth((0, -0.755, 0.21), 0.10, 0.05)


@portrait('grenouille', 0, 0.36, 2.0)
def _():
    with placed(rot=FACE_ON):
        def ears(q):
            return ellipsoid(q, (0.36, -0.12, 0.88), (0.24, 0.22, 0.24))

        def tint(v):
            c = flatly('6CC551', len(v))
            c = mix(c, 'E8F6B8', step(0.24, 0.14, v[:, 2]) * (v[:, 1] < -0.25) * (np.abs(v[:, 0]) < 0.52))
            return mix(c, 'E8F6B8', spot(v, (0, -0.45), (0.34, 0.48)) * (v[:, 1] < -0.2))
        sitting(tint, ears, muzzle=None, head=(0.76, 0.56, 0.50))
        eyes((0, -0.27, 0.92), 0.72, 0.15, look=(0.05, -0.05), white=True)
        pipe([(-0.44, -0.44, 0.34), (-0.22, -0.60, 0.22), (0, -0.635, 0.19), (0.22, -0.60, 0.22), (0.44, -0.44, 0.34)], 0.02, matte('2F6B33'), n=30)
        for s in (-1, 1):
            orb((0.055 * s, -0.625, 0.46), (0.02, 0.012, 0.014), matte('2F6B33'))
            orb((0.55 * s, -0.40, 0.42), (0.10, 0.045, 0.065), matte('FF9E9E'), rot=(0, 0, 48 * s))


@portrait('licorne', 0, 0.58, 2.2)
def _():
    with placed(rot=FACE_ON):
        def ears(q):
            return cone(q, (0.40, 0.06, 0.82), (0.54, 0.02, 1.14), 0.14, 0.03, 1.8)

        def tint(v):
            c = flatly('FFFFFF', len(v))
            c = mix(c, 'FFD3E2', spot(v, (0, 0.13), (0.34, 0.21), 0.03) * (v[:, 1] < -0.42))
            return mix(c, 'FFB0C9', step(0.02, -0.01, cone(mirror(v), (0.42, -0.04, 0.88), (0.52, -0.04, 1.06), 0.06, 0.02, 1.0)) * (v[:, 1] < 0.02))
        sitting(tint, ears, muzzle=(0.33, 0.24, 0.22), head=(0.62, 0.55, 0.60))
        eyes(tuple(HEAD + (0, -0.50, 0.10)), 0.56, 0.095)
        for s in (-1, 1):
            orb((0.12 * s, -0.765, 0.22), (0.032, 0.018, 0.026), matte('D9789A'))
            orb(tuple(HEAD + (0.45 * s, -0.36, -0.10)), (0.10, 0.045, 0.07), matte('FF9EBB'), rot=(0, 0, 44 * s))
        smile((0, -0.77, 0.10), 0.12, 0.05, m='B9566F')
        # La corne torsadée, puis une mèche de trois couleurs.
        base, tip = np.array([0, -0.40, 0.92]), np.array([0, -0.62, 1.58])
        lathe([(0.125, 0), (0.012, float(np.linalg.norm(tip - base))), (0, float(np.linalg.norm(tip - base)))], gold(), tuple(base), tuple(tip), r=0.005)
        for i in range(6):
            k = 0.08 + 0.15 * i
            ring(tuple(base + (tip - base) * k), 0.125 * (1 - k) + 0.006, 0.014, gold(), axis=tuple(tip - base + np.array([0.12, 0, 0])))
        for color, path in (
            ('B58CF0', [(0.06, -0.16, 1.06), (0.42, -0.26, 1.02), (0.70, -0.24, 0.72), (0.74, -0.16, 0.38)]),
            ('FF8FB8', [(0.02, -0.28, 1.04), (0.34, -0.40, 0.92), (0.58, -0.40, 0.72), (0.66, -0.34, 0.50)]),
            ('6FC4F5', [(0.04, 0.02, 1.08), (0.46, -0.06, 1.10), (0.80, -0.06, 0.74), (0.84, 0.0, 0.22), (0.72, 0.0, -0.10)]),
            ('FF8FB8', [(-0.04, -0.22, 1.05), (-0.24, -0.34, 1.00), (-0.40, -0.38, 0.84)]),
        ):
            n = 40
            pipe(path, [0.13 * math.sin(math.pi * min(1.0, 0.18 + 0.80 * i / (n - 1))) + 0.012 for i in range(n)], paint_mat(color, rough=0.35, coat=0.5), n=n)


@portrait('astronaute', 0, 0.30, 1.75)
def _():
    white = paint_mat('F7F9FF', rough=0.3, coat=0.6)
    skin = paint_mat(SKIN, rough=0.5, sss=0.12)
    with placed(rot=(0, 0, 8)):
        gens.head((0, -0.06, 0.38), 0.44, skin=SKIN)
        gens.hair_cap((0, -0.06, 0.38), 0.44, '6B4226', fringe=0.34)

        def shell(p):
            q = p - np.array([0, 0.02, 0.38])
            return carve(ellipsoid(q, (0, 0, 0), (0.70, 0.66, 0.68)), ellipsoid(q, (0, -0.52, -0.02), (0.53, 0.86, 0.48)), 0.03)
        clay(shell, (-0.8, -0.8, -0.4), (0.8, 0.8, 1.15), white, step=0.018)
        t = np.linspace(0, 2 * math.pi, 60)
        rim = [(0.515 * math.cos(a), -0.02 - 0.42 * math.cos(math.asin(min(1, 0.80 * abs(math.cos(a))))) ** 1.0 - 0.02, 0.36 + 0.465 * math.sin(a)) for a in t]
        pipe(rim, 0.045, paint_mat(BLUE, rough=0.25, coat=0.8), smooth=False)
        clay(lambda p: ellipsoid(mirror(p), (0, 0.06, -0.86), (0.74, 0.50, 0.62)), (-1, -0.8, -1.3), (1, 0.8, -0.1), white, step=0.022)
        ring((0, 0.0, -0.28), 0.46, 0.075, paint_mat(ORANGE, rough=0.3, coat=0.6))
        for s in (-1, 1):
            cyl((0.64 * s, 0.02, 0.38), (0.78 * s, 0.02, 0.38), 0.17, paint_mat(RED, rough=0.3, coat=0.6))
        flat(star_outline((0, 0), 0.13, 0.06, 5), 0.05, gold(), (0, -0.46, -0.62), r=0.015)


@portrait('souris', 0, 0.42, 2.3)
def _():
    with placed(rot=FACE_ON):
        def ears(q):
            return ellipsoid(q, (0.64, 0.06, 0.90), (0.36, 0.12, 0.36))

        def tint(v):
            c = flatly('B3BBCF', len(v))
            c = mix(c, 'FFB0C4', spot(mirror(v), (0.66, 0.90), (0.24, 0.24), 0.02) * (v[:, 1] < 0.02) * (v[:, 2] > 0.62))
            c = mix(c, 'EEF1F8', spot(v, (0, 0.21), (0.24, 0.19)) * (v[:, 1] < -0.4))
            return mix(c, 'EEF1F8', spot(v, (0, -0.45), (0.28, 0.42)) * (v[:, 1] < -0.2))
        sitting(tint, ears, muzzle=(0.20, 0.30, 0.15), head=(0.62, 0.55, 0.52))
        muzzle_face(nose='FF7FA0', nose_r=(0.08, 0.06, 0.065), nose_y=-0.86, eye=0.09)
        muzzle_mouth((0, -0.80, 0.21), 0.08, 0.045)
        for s in (-1, 1):
            for k in (-1, 0, 1):
                pipe([(0.15 * s, -0.74, 0.27 + 0.03 * k), (0.62 * s, -0.74, 0.27 + 0.10 * k)], [0.009, 0.005], matte('6B7390'), n=10)


@portrait('dragon', 0, 0.44, 2.3)
def _():
    """Le même que celui des contes, de face et tout rouge : on ne le prend ni pour la grenouille ni pour le dinosaure."""
    with placed(rot=FACE_ON):
        for s in (-1, 1):
            wing = [(0.30 * s, -0.55), (0.62 * s, 0.10), (1.08 * s, 0.52), (1.10 * s, 0.16), (1.22 * s, -0.12), (0.96 * s, -0.20), (0.88 * s, -0.48), (0.62 * s, -0.40)]
            flat(wing, 0.06, paint_mat('FFC24A', rough=0.4), (0, 0.42, 0.02), r=0.018, corner=0.04)
            for a, b in (((0.30, -0.55), (0.62, 0.10)), ((0.62, 0.10), (1.08, 0.52)), ((0.62, 0.10), (1.22, -0.12)), ((0.62, 0.10), (0.88, -0.48))):
                pipe([(a[0] * s, 0.38, a[1] + 0.02), (b[0] * s, 0.38, b[1] + 0.02)], 0.042, paint_mat('C93F35'), smooth=False, n=8)

        def ears(q):
            return cone(q, (0.55, 0.02, 0.62), (0.86, 0.04, 0.80), 0.10, 0.03, 1.8)

        def tint(v):
            c = flatly('EE5E4B', len(v))
            belly = spot(v, (0, -0.45), (0.32, 0.52)) * (v[:, 1] < -0.2) * (v[:, 2] < 0.0)
            c = mix(c, 'FFE19A', belly)
            return mix(c, 'F0BE62', belly * step(0.022, 0.012, np.abs(((v[:, 2] + 2) % 0.16) - 0.08)))
        sitting(tint, ears, muzzle=(0.38, 0.30, 0.21), head=(0.64, 0.56, 0.54))
        eyes(tuple(HEAD + (0, -0.47, 0.17)), 0.52, 0.115, look=(0, -0.05), white=True)
        for s in (-1, 1):
            pipe([(0.30 * s, -0.06, 0.88), (0.42 * s, -0.04, 1.12), (0.40 * s, -0.08, 1.32)], [0.10, 0.075, 0.02], paint_mat(CREAM), n=16)
            orb((0.13 * s, -0.835, 0.34), (0.04, 0.025, 0.032), matte('9E2F2A'))
            orb((0.50 * s, -0.44, 0.27), (0.10, 0.045, 0.065), matte('FFA08A'), rot=(0, 0, 44 * s))
            lathe([(0.035, 0), (0, 0.085)], paint_mat(WHITE), (0.17 * s, -0.80, 0.165), (0.17 * s, -0.80, 0.08), r=0)
        pipe([(-0.27, -0.70, 0.22), (-0.14, -0.80, 0.165), (0, -0.83, 0.15), (0.14, -0.80, 0.165), (0.27, -0.70, 0.22)], 0.018, matte('8E2B26'), n=24)
        for y, z, k in ((-0.30, 0.93, 0.8), (-0.05, 0.99, 1.0)):
            lathe([(0.11 * k, -0.05), (0, 0.24 * k)], paint_mat('FFC24A'), local=Matrix.Translation((0, y, z)) @ Matrix.Diagonal((0.6, 1, 1, 1)), r=0)

"""Les animaux : des figurines de vinyle, grosse tête et petits yeux brillants."""
from objets import *
from objets_nature import bee_body, straw, ribbon


def cone(p, a, b, ra, rb, thin=1.0):
    """Un cône arrondi, aplati en profondeur si `thin` dépasse 1."""
    k = np.array([1, thin, 1.0])
    return round_cone(p * k, np.array(a) * k, np.array(b) * k, ra, rb) / (1 + 0.25 * (thin - 1))


def mirror(p):
    return np.stack([np.abs(p[..., 0]), p[..., 1], p[..., 2]], -1)


def spot(v, c, r, soft=0.03):
    """1 dans l'ovale de centre `c` et de rayons `r`, vu de face."""
    return step(1 + soft / min(r), 1 - soft / min(r), np.hypot((v[:, 0] - c[0]) / r[0], (v[:, 2] - c[1]) / r[1]))


def smile(c, w, drop=0.05, m='2B2430', r=0.018, y=0.0):
    pipe([(c[0] - w, c[1] + y, c[2]), (c[0], c[1], c[2] - drop), (c[0] + w, c[1] + y, c[2])], r, matte(m), n=16)


def muzzle_mouth(c, w=0.10, d=0.07, m='2B2430', r=0.017):
    """La bouche en « w » des chiens et des chats."""
    x, y, z = c
    pipe([(x, y, z + 0.07), (x, y, z)], r, matte(m), n=10)
    for s in (-1, 1):
        pipe([(x, y, z), (x + s * w * 0.5, y + 0.01, z - d), (x + s * w, y + 0.04, z - d * 0.3)], r, matte(m), n=14)


HEAD = np.array([0, -0.06, 0.42])


def sitting(tint, ears, muzzle=(0.27, 0.22, 0.19), extra=None, legs=0.13, belly=(0.50, 0.44, 0.62), head=(0.66, 0.56, 0.56), lo=(-1.3, -1.05, -1.2), hi=(1.3, 0.9, 1.6), step_=0.022, **more):
    """Un petit assis, face à nous. `ears`, `extra` : des champs en plus, dans le repère replié (x ≥ 0) ou entier."""
    def field(p):
        q = mirror(p)
        d = ellipsoid(q, (0, 0.10, -0.52), belly)
        d = union(d, ellipsoid(q, (0.36, 0.02, -0.82), (0.26, 0.36, 0.26)), 0.08)
        d = union(d, cone(q, (0.20, -0.24, -0.45), (0.21, -0.36, -0.98), legs, legs * 0.95), 0.06)
        d = union(d, ellipsoid(q, (0.22, -0.46, -1.02), (legs * 1.15, legs * 1.45, 0.11)), 0.04)
        d = union(d, ellipsoid(q, (0.46, -0.34, -1.02), (0.15, 0.24, 0.12)), 0.04)
        h = ellipsoid(q, HEAD, head)
        if muzzle:
            h = union(h, ellipsoid(q, HEAD + (0, -0.50, -0.16), muzzle), 0.07)
        h = union(h, ears(q), 0.05)
        d = union(d, h, 0.07)
        if extra:
            d = union(d, extra(p), 0.05)
        return d
    return clay(field, lo, hi, step=step_, tint=tint, **{'rough': 0.5, 'coat': 0.2, **more})


def face(eye=0.085, gap=0.50, z=0.06, nose='2B2430', nose_r=(0.085, 0.05, 0.062), y=-0.52, m='2B2430', cheeks='FF9E9E', nose_y=-0.74):
    eyes(tuple(HEAD + (0, y, z)), gap, eye, m=m)
    orb(tuple(HEAD + (0, nose_y, -0.08)), nose_r, paint_mat(nose, rough=0.15, coat=0.9))
    if cheeks:
        for s in (-1, 1):
            orb(tuple(HEAD + (0.42 * s, -0.40, -0.12)), (0.10, 0.045, 0.07), matte(cheeks), rot=(0, 0, 40 * s))


@drawing(tilt=8)
def puppy():
    with placed(rot=(0, 0, 14)):
        def ears(q):
            return cone(q, (0.52, 0.0, 0.80), (0.74, -0.06, 0.24), 0.17, 0.21, 2.0)

        def tint(v):
            c = flatly('E3AE6E', len(v))
            c = mix(c, 'FFF6EA', spot(v, (0, 0.16), (0.24, 0.42)) * (v[:, 1] < -0.3) * (v[:, 2] > 0.02))
            c = mix(c, 'FFF6EA', spot(v, (0, -0.55), (0.26, 0.36)) * (v[:, 1] < -0.2))
            c = mix(c, 'FFF6EA', step(-0.88, -0.93, v[:, 2]))
            c = mix(c, '9A5F34', step(0.02, -0.02, ears(mirror(v)) - 0.015))
            return mix(c, '9A5F34', spot(v, (0.27, 0.52), (0.19, 0.22)) * (v[:, 1] < -0.2))
        sitting(tint, ears, extra=lambda p: cone(p, (0.42, 0.40, -0.75), (0.82, 0.42, -0.25), 0.11, 0.06))
        face(nose_r=(0.10, 0.06, 0.075))
        muzzle_mouth((0, -0.755, 0.21))
        orb((0, -0.735, 0.09), (0.065, 0.03, 0.10), paint_mat('F2718B', rough=0.3))
        ring((0, 0.0, 0.0), 0.43, 0.05, RED, axis=(0, 0.15, 1))
        orb((0, -0.47, -0.10), 0.085, gold())


@drawing(tilt=8)
def kitten():
    with placed(rot=(0, 0, 14)):
        def ears(q):
            return cone(q, (0.40, 0.04, 0.80), (0.56, 0.02, 1.22), 0.21, 0.035, 2.2)

        def tint(v):
            c = flatly('A3ABC2', len(v))
            x, z = v[:, 0], v[:, 2]
            for k in (-0.16, 0, 0.16):
                c = mix(c, '5F6884', spot(v, (k, 0.86), (0.045, 0.17), 0.012) * (v[:, 1] < 0.1))
            c = mix(c, '5F6884', step(0.05, 0.02, np.abs(((z + 1.1) % 0.24) - 0.12)) * (z < -0.05) * (np.abs(x) > 0.27))
            c = mix(c, 'FFFFFF', spot(v, (0, 0.20), (0.24, 0.16)) * (v[:, 1] < -0.4))
            c = mix(c, 'FFFFFF', spot(v, (0, -0.45), (0.24, 0.36)) * (v[:, 1] < -0.2))
            c = mix(c, 'FFFFFF', step(-0.90, -0.95, z))
            inner = cone(mirror(v), (0.42, -0.06, 0.84), (0.55, -0.06, 1.10), 0.11, 0.02, 1.0)
            return mix(c, 'FFA9BF', step(0.02, -0.01, inner) * (v[:, 1] < 0.0))
        tail, wide = curve([(0.35, 0.45, -0.85), (0.80, 0.35, -0.85), (0.98, 0.25, -0.40), (0.88, 0.25, 0.02)], [0.10, 0.10, 0.09, 0.08], 24)
        sitting(tint, ears, muzzle=(0.23, 0.16, 0.15), extra=lambda p: tube(p, tail, wide))
        eyes(tuple(HEAD + (0, -0.50, 0.05)), 0.52, 0.12, m='5FBF4A')
        for s in (-1, 1):
            orb((0.26 * s, -0.635, 0.475), (0.035, 0.03, 0.085), paint_mat(BLACK, rough=0.1, coat=1.0))
        orb((0, -0.72, 0.36), (0.06, 0.04, 0.042), paint_mat('F07C9A', rough=0.3))
        muzzle_mouth((0, -0.71, 0.22), 0.09, 0.05)
        for s in (-1, 1):
            for k in (-1, 0, 1):
                pipe([(0.18 * s, -0.66, 0.26 + 0.035 * k), (0.80 * s, -0.62, 0.28 + 0.10 * k)], [0.009, 0.005], matte('4B546E'), n=10)


def standing(tint, ears, body=(0.78, 0.44, 0.44), muzzle=(0.24, 0.22, 0.20), extra=None, wool=0.0, leg=0.115, foot=None, head=(0.42, 0.38, 0.44), at=(-0.55, -0.38, 0.42), short=0.0, **more):
    """Un petit debout, de trois quarts : le corps part vers la droite, la tête nous regarde."""
    H = np.array(at)
    rng = np.random.default_rng(4)
    puffs = rng.normal(0, 1, (170, 3))
    puffs /= np.linalg.norm(puffs, axis=1, keepdims=True)

    def field(p):
        d = ellipsoid(p, (0.20, 0.08, -0.22), body)
        if wool:
            near = None
            for u in puffs:
                e = np.linalg.norm(p - np.array([0.20, 0.08, -0.22]) - u * np.array(body), axis=-1) - wool
                near = e if near is None else np.minimum(near, e)
            d = union(d, near, 0.03)
        for x, y in ((-0.30, -0.18), (-0.18, 0.30), (0.62, -0.18), (0.72, 0.30)):
            d = union(d, cone(p, (x, y, -0.45), (x, y, -1.02 + short), leg * 1.1, leg), 0.05)
        q = p - H
        q = mirror(q)
        h = union(ellipsoid(q, (0, 0, 0), head), ellipsoid(q, (0, -0.24, -0.16), muzzle), 0.08) if muzzle else ellipsoid(q, (0, 0, 0), head)
        h = union(h, ears(q), 0.04)
        h = np.minimum(h, 9)
        neck = cone(p, (-0.25, 0.0, -0.10), tuple(H + (0.05, 0.12, -0.10)), 0.30, 0.26)
        d = union(union(d, neck, 0.10), h, 0.05)
        if extra:
            d = union(d, extra(p), 0.04)
        return d
    clay(field, (-1.55, -1.0, -1.18), (1.35, 0.75, 1.35), step=0.022, tint=lambda v: tint(v, v - H), **{'rough': 0.55, 'coat': 0.15, **more})
    return H


@drawing(tilt=8)
def calf():
    """Un veau : taches brunes, mufle rose, deux petites bosses à la place des cornes."""
    def ears(q):
        return np.minimum(cone(q, (0.36, 0.06, 0.16), (0.72, 0.04, 0.10), 0.09, 0.13, 2.2), cone(q, (0.17, 0.02, 0.38), (0.20, 0.02, 0.48), 0.065, 0.05))

    def tint(v, h):
        c = flatly('FFFDF8', len(v))
        far = (h[:, 0] > 0.75) | (h[:, 2] < -0.45)
        for a, r in (((0.55, -0.02), (0.36, 0.30)), ((0.02, -0.45), (0.20, 0.17)), ((0.88, -0.40), (0.16, 0.20))):
            c = mix(c, '7B4A2C', spot(v, a, r, 0.02) * far)
        near = ~far * 1.0
        c = mix(c, '7B4A2C', spot(h, (0.23, 0.14), (0.22, 0.30), 0.02) * near * (h[:, 1] < 0.25))
        c = mix(c, '7B4A2C', (h[:, 0] < -0.40) * near * (h[:, 2] > -0.1))
        c = mix(c, 'FFB2C4', spot(h, (0, -0.20), (0.27, 0.19), 0.02) * (h[:, 1] < -0.18))
        c = mix(c, 'F4DDB0', (h[:, 2] > 0.42) * (np.abs(h[:, 0]) < 0.32) * 1.0 * near)
        return mix(c, '4A3A3A', step(-0.93, -0.96, v[:, 2]))
    H = standing(tint, ears, muzzle=(0.28, 0.20, 0.20), extra=lambda p: np.minimum(cone(p, (0.95, 0.12, -0.05), (1.12, 0.16, -0.55), 0.045, 0.035), np.linalg.norm(p - np.array([1.13, 0.16, -0.62]), axis=-1) - 0.10))
    eyes(tuple(H + (0, -0.36, 0.06)), 0.36, 0.068)
    for s in (-1, 1):
        orb(tuple(H + (0.10 * s, -0.445, -0.13)), (0.038, 0.02, 0.03), matte('B9566F'))
    smile(tuple(H + (0, -0.445, -0.24)), 0.09, 0.035, m='B9566F')


def fleece_face(H, skin_m):
    eyes(tuple(H + (0, -0.36, 0.03)), 0.33, 0.066)
    orb(tuple(H + (0, -0.47, -0.10)), (0.06, 0.035, 0.04), paint_mat(skin_m, rough=0.3))
    muzzle_mouth(tuple(H + (0, -0.46, -0.21)), 0.07, 0.04)


@drawing(tilt=8)
def lamb():
    def ears(q):
        return cone(q, (0.34, 0.06, 0.12), (0.66, 0.02, -0.02), 0.075, 0.11, 2.2)

    def tint(v, h):
        c = flatly('FFFDF6', len(v))
        mask = (ellipsoid(mirror(h), (0, 0, 0), (0.42, 0.38, 0.44)) < 0.05) & (h[:, 1] < 0.12) & (h[:, 2] < 0.24)
        c = mix(c, 'F6D3B8', (mask | (ears(mirror(h)) < 0.03) & (np.abs(h[:, 0]) > 0.38)) * 1.0)
        return mix(c, 'F6D3B8', step(-0.70, -0.76, v[:, 2]))
    H = standing(tint, ears, wool=0.13, muzzle=(0.19, 0.20, 0.17), extra=lambda p: np.min([np.linalg.norm(p - np.array([-0.55 + x, -0.38 + y, 0.42 + z]), axis=-1) - 0.15 for x, y, z in ((0, -0.18, 0.38), (-0.2, -0.10, 0.36), (0.2, -0.10, 0.36), (-0.1, 0.05, 0.46), (0.1, 0.05, 0.46), (0.32, 0.05, 0.28), (-0.32, 0.05, 0.28))], axis=0), rough=0.85, coat=0)
    fleece_face(H, 'E08A9A')


@drawing(tilt=8)
def ram():
    """Le bélier : les grandes cornes enroulées."""
    def ears(q):
        return cone(q, (0.34, 0.06, -0.02), (0.58, 0.02, -0.14), 0.065, 0.08, 2.2)

    def tint(v, h):
        c = flatly('E9DFC8', len(v))
        mask = (ellipsoid(mirror(h), (0, 0, 0), (0.42, 0.38, 0.44)) < 0.05) & (h[:, 1] < 0.12) & (h[:, 2] < 0.26)
        c = mix(c, '6B5548', (mask | (ears(mirror(h)) < 0.03) & (np.abs(h[:, 0]) > 0.38)) * 1.0)
        return mix(c, '6B5548', step(-0.70, -0.76, v[:, 2]))
    H = standing(tint, ears, wool=0.14, body=(0.84, 0.50, 0.50), muzzle=(0.20, 0.24, 0.20), extra=lambda p: np.min([np.linalg.norm(p - np.array([-0.55 + x, -0.38 + y, 0.42 + z]), axis=-1) - 0.15 for x, y, z in ((0, -0.18, 0.38), (-0.16, -0.05, 0.42), (0.16, -0.05, 0.42), (0, 0.05, 0.48))], axis=0), rough=0.85, coat=0)
    eyes(tuple(H + (0, -0.36, 0.05)), 0.33, 0.066)
    orb(tuple(H + (0, -0.49, -0.08)), (0.07, 0.035, 0.045), paint_mat('3A2C28', rough=0.3))
    muzzle_mouth(tuple(H + (0, -0.48, -0.20)), 0.07, 0.04)
    for s in (-1, 1):
        pts, rs = [], []
        for i in range(40):
            t = math.radians(100 - 13.5 * i)
            r = 0.34 * (1 - i / 62)
            pts.append(tuple(H + (s * (0.50 + r * math.cos(t)), -0.05 - 0.006 * i, 0.14 + r * math.sin(t))))
            rs.append(0.13 * (1 - i / 48))
        pipe(pts, rs, paint_mat('DDA94F', rough=0.5), smooth=False)
        for i in range(1, 34, 3):
            d = np.array(pts[i + 1]) - np.array(pts[i])
            ring(pts[i], rs[i] * 0.97, 0.014, matte('A87530'), axis=tuple(d))


@drawing(tilt=8)
def piglet():
    pink, dark = 'FFB3C6', 'F08BA6'

    def ears(q):
        return cone(q, (0.24, 0.02, 0.32), (0.40, -0.10, 0.60), 0.13, 0.03, 2.2)

    def tint(v, h):
        c = flatly(pink, len(v))
        c = mix(c, dark, step(0.02, -0.02, cone(mirror(h), (0.27, -0.10, 0.36), (0.38, -0.16, 0.54), 0.07, 0.02)) * 1.0)
        return mix(c, 'B9566F', step(-0.79, -0.83, v[:, 2]))
    H = standing(tint, ears, short=0.16, leg=0.13, body=(0.78, 0.50, 0.47), muzzle=None, head=(0.46, 0.40, 0.42), rough=0.4, coat=0.4)
    cyl(tuple(H + (0, -0.30, -0.08)), tuple(H + (0, -0.50, -0.09)), 0.20, paint_mat(dark), bevel=0.05)
    for s in (-1, 1):
        orb(tuple(H + (0.075 * s, -0.505, -0.08)), (0.035, 0.015, 0.055), matte('9C3F58'))
        orb(tuple(H + (0.30 * s, -0.30, -0.10)), (0.085, 0.04, 0.06), matte(dark), rot=(0, 0, 40 * s))
    eyes(tuple(H + (0, -0.36, 0.09)), 0.36, 0.066)
    smile(tuple(H + (0, -0.385, -0.31)), 0.10, 0.03, m='B9566F')
    t = np.linspace(0, 2 * math.pi * 1.6, 40)
    pipe([(0.88 + 0.045 * k, 0.05 + 0.09 * math.sin(k), -0.06 + 0.10 * math.cos(k)) for k in t], 0.040, paint_mat(dark), smooth=False)


@drawing(tilt=8)
def chick():
    """Le poussin, à côté de sa coquille."""
    with placed((0.22, 0, 0)):
        chick_alone()
    # Une demi-coquille, cassée en dents de scie.
    shell = matte('F6D2AC')
    n = 22
    v, f = [], []
    for j in range(9):
        for i in range(n):
            t = 2 * math.pi * i / n
            k = math.radians(-90 + (82 + (12 if i % 2 else -6)) * j / 8)
            v.append((0.42 * math.cos(k) * math.cos(t), 0.42 * math.cos(k) * math.sin(t), 0.46 * math.sin(k)))
    for j in range(8):
        for i in range(n):
            f.append((j * n + i, j * n + (i + 1) % n, (j + 1) * n + (i + 1) % n, (j + 1) * n + i))
    with placed((-0.98, -0.30, -0.72), rot=(-24, 18, 0)):
        ob = mesh(v, f, shell, angle=180)
        s = ob.modifiers.new('e', 'SOLIDIFY')
        s.thickness = 0.03


@drawing(tilt=8)
def rooster():
    """Le coq : crête rouge, queue en panache, bien droit."""
    white, red = paint_mat('F6EFE2', rough=0.6), paint_mat(RED)
    for i, (c, out, high) in enumerate((('2456B8', 0.62, 1.05), ('2FAE68', 0.88, 0.92), ('8A55CC', 1.02, 0.66), ('F0483E', 1.05, 0.40), ('F68B2C', 0.98, 0.14), ('2FAE68', 0.70, 0.78))):
        ribbon([(0.45, 0.02 * i, -0.25), (0.45 + 0.45 * out, 0.02 * i, 0.10 + 0.62 * high), (0.45 + 0.92 * out, 0.02 * i, 0.05 + 0.66 * high), (0.45 + 1.10 * out, 0.02 * i, -0.28 + 0.36 * high)], lambda u: 0.03 + 0.12 * math.sin(math.pi * min(1, u * 0.95 + 0.05)), paint_mat(c, rough=0.35), t=0.05, across=(0.4, 0.2, -1), cup=0.3)
    def field(p):
        d = ellipsoid(p, (0.05, 0, -0.28), (0.66, 0.42, 0.46))
        d = union(d, cone(p, (-0.28, 0, -0.10), (-0.46, 0, 0.55), 0.34, 0.20), 0.12)
        d = union(d, np.linalg.norm(p - np.array([-0.48, 0, 0.66]), axis=-1) - 0.255, 0.05)
        return union(d, cone(p, (0.45, 0, -0.18), (0.72, 0, 0.12), 0.22, 0.08), 0.08)
    def tint(v):
        c = flatly('F6EFE2', len(v))
        c = mix(c, 'E8842E', step(-0.02, 0.10, v[:, 2] + 0.35 * v[:, 0] + 0.05 * np.sin(np.arctan2(v[:, 1], v[:, 0] + 0.4) * 9) + 0.05))
        return mix(c, 'D8621E', step(0.40, 0.50, v[:, 2]))
    clay(field, (-1.0, -0.6, -0.9), (1.0, 0.6, 1.1), step=0.02, tint=tint, rough=0.55, coat=0.15)
    flat([(-0.12, -0.10), (0.42, 0.10), (0.50, -0.06), (0.36, -0.10), (0.46, -0.22), (0.28, -0.22), (0.32, -0.34), (0.0, -0.36), (-0.22, -0.26)], 0.10, paint_mat('B4531B', rough=0.5), (0.08, -0.40, -0.12), r=0.04, corner=0.05)
    flat([(-0.26, 0.0), (-0.30, 0.20), (-0.19, 0.14), (-0.12, 0.34), (-0.02, 0.17), (0.08, 0.32), (0.13, 0.12), (0.25, 0.16), (0.20, -0.06)], 0.11, red, (-0.46, 0, 0.86), r=0.045, corner=0.05)
    lathe([(0.115, 0), (0, 0.30)], paint_mat('FFB92B'), (-0.68, 0, 0.62), (-1.0, 0, 0.56), r=0)
    for y in (-0.07, 0.07):
        orb((-0.70, y, 0.42), (0.075, 0.05, 0.13), red)
    eyes((-0.60, -0.215, 0.72), 0.0, 0.052)
    for x in (-0.12, 0.22):
        pipe([(x, -0.10 + x * 0.3, -0.62), (x, -0.10 + x * 0.3, -1.10)], 0.045, paint_mat('FFB92B'), n=10)
        for a in (-150, -90, -210):
            t = math.radians(a)
            pipe([(x, -0.10 + x * 0.3, -1.12), (x + 0.24 * math.cos(t), -0.10 + x * 0.3 + 0.14 * math.sin(t), -1.13)], [0.045, 0.03], paint_mat('FFB92B'), n=10)


@drawing(tilt=20)
def snake():
    """Le serpent, enroulé sur lui-même, la tête dressée."""
    pts, rs = [], []
    for i in range(95):
        t = 2 * math.pi * i / 38
        r = 1.02 - 0.0062 * i
        pts.append((r * math.cos(t), 0.72 * r * math.sin(t), -0.62 + 0.0068 * i))
        rs.append(min(0.02 + 0.014 * i, 0.235))
    pts += [(0.05, -0.42, 0.18), (-0.28, -0.20, 0.55), (-0.22, -0.05, 0.98), (0.12, -0.22, 1.25)]
    rs += [0.22, 0.20, 0.185, 0.19]
    keep = pts[:95:3] + pts[95:]
    line = np.array(smooth_line([(*p, r) for p, r in zip(keep, rs[:95:3] + rs[95:])], 420))
    g = paint_mat('54B948', rough=0.25, coat=0.7)
    pipe([tuple(p[:3]) for p in line], [p[3] for p in line], g, smooth=False)
    for i in range(24, len(line) - 26, 13):
        p, r = line[i], line[i][3]
        d = line[i + 1][:3] - line[i - 1][:3]
        d /= np.linalg.norm(d)
        up = np.array([0, -0.35, 1.0]) - d * (np.array([0, -0.35, 1.0]) @ d)
        up /= np.linalg.norm(up)
        q = Vector(d).to_track_quat('X', 'Z')
        side = np.cross(up, d)
        rot = Matrix([[d[k], side[k], up[k]] for k in range(3)]).to_4x4()
        add(orb((0, 0, 0), 1, None, n=20), paint_mat('FFD23E', rough=0.3), Matrix.Translation(tuple(p[:3] + up * r * 0.86)) @ rot @ Matrix.Diagonal((0.085, 0.13, 0.055, 1)), angle=180)
    with placed((0.20, -0.32, 1.28), rot=(12, 0, 22)):
        clay(lambda p: union(ellipsoid(p, (0, 0, 0), (0.30, 0.34, 0.24)), ellipsoid(p, (0, -0.26, -0.05), (0.21, 0.22, 0.15)), 0.08), (-0.45, -0.65, -0.4), (0.45, 0.5, 0.4), g, step=0.018)
        eyes((0, -0.22, 0.14), 0.34, 0.075, white=True)
        smile((0, -0.47, -0.08), 0.12, 0.04, y=0.10)
        pipe([(0, -0.46, -0.10), (0, -0.66, -0.14)], 0.02, paint_mat(RED), n=10)
        for s in (-1, 1):
            pipe([(0, -0.66, -0.14), (0.06 * s, -0.78, -0.12)], 0.016, paint_mat(RED), n=10)


@drawing(tilt=10)
def snail():
    """L'escargot et sa coquille en spirale."""
    skin = paint_mat('E9C48C', rough=0.45, sss=0.1)
    def body(p):
        d = cone(p, (0.95, 0, -0.78), (-0.65, 0, -0.72), 0.10, 0.24)
        d = union(d, cone(p, (-0.62, 0, -0.68), (-0.95, 0, -0.10), 0.24, 0.26), 0.15)
        return np.maximum(d, -0.92 - p[..., 2])
    clay(body, (-1.4, -0.5, -1.0), (1.2, 0.5, 0.5), skin, step=0.022)
    orb((0.20, 0.06, -0.05), (0.74, 0.44, 0.74), paint_mat('D9803C', rough=0.3))
    pts, rs = [], []
    for i in range(100):
        t = math.radians(-40 - 10.5 * i)
        k = 1 - i / 104
        r = 0.66 * k
        pts.append((0.20 + r * math.cos(t), -0.06 - 0.36 * (1 - k * k) ** 0.6, -0.05 + r * math.sin(t)))
        rs.append(0.155 * k ** 0.75 + 0.02)
    pipe(pts, rs, paint_mat('C4632A', rough=0.3), smooth=False)
    for s in (-1, 1):
        a = (-0.98 + 0.09 * s, -0.08, 0.08)
        b = (-1.10 + 0.24 * s, -0.12, 0.62)
        pipe([a, b], [0.06, 0.045], skin, n=10)
        orb(b, 0.115, paint_mat(WHITE, rough=0.2, coat=0.8))
        orb((b[0] - 0.02, b[1] - 0.085, b[2]), 0.062, paint_mat(BLACK, rough=0.1, coat=1.0))
    smile((-1.02, -0.27, -0.10), 0.10, 0.05, y=0.02)
    orb((-0.84, -0.24, -0.12), (0.06, 0.03, 0.045), matte('F2A07C'))


@drawing(tilt=8, floor=False)
def bee():
    bee_body()


@drawing(tilt=26)
def nest():
    """Un nid de brindilles et trois œufs bleus."""
    rng = np.random.default_rng(7)
    m = [matte(c) for c in ('A8743F', '8C5C2F', 'C79557', '74491F')]
    lathe([(0, -0.62), (0.55, -0.60), (1.0, -0.15), (1.02, 0.02), (0.80, 0.02), (0.45, -0.34), (0, -0.40)], m[1], r=0.08)
    for i in range(210):
        t, h = rng.uniform(0, 6.28), rng.uniform(-0.45, 0.16)
        r = 0.98 - 0.45 * max(0, -h) ** 1.3 + rng.normal(0, 0.035) - (0.14 if h > 0.05 else 0)
        w = rng.uniform(0.28, 0.55)
        tilt = rng.normal(0, 0.16)
        pipe([((r + 0.02) * math.cos(t + k), (r + 0.02) * math.sin(t + k), h + tilt * (k / w)) for k in (-w, 0, w)], rng.uniform(0.022, 0.04), m[i % 4], n=10, caps=False)
    for x, y, a in ((-0.34, -0.05, 20), (0.34, -0.08, -24), (0.0, 0.30, 0)):
        with placed((x, y, 0.14), rot=(-16, a, 0)):
            lathe([tuple(p) for p in smooth_line([(0, -0.36), (0.24, -0.28), (0.33, -0.02), (0.28, 0.20), (0.15, 0.38), (0, 0.45)], 40)], paint_mat('8FD3F2', rough=0.3), r=0)


@drawing(tilt=10)
def hive():
    """Une ruche en paille, et ses abeilles."""
    a, b = matte('F0B93C'), matte('DB9E27')
    z = -1.0
    for i, r in enumerate((0.80, 0.90, 0.95, 0.95, 0.90, 0.80, 0.65, 0.45, 0.22)):
        ring((0, 0, z), r, 0.145, a if i % 2 else b, squash=0.95)
        orb((0, 0, z), (r, r, 0.12), a if i % 2 else b, n=24)
        z += 0.235
    flat(disc_outline((0, 0), 0.25), 0.05, matte('4A2E16'), (0, -1.12, -0.58), rot=(0, 0, 0), r=0.02)
    ring((0, -1.13, -0.58), 0.25, 0.045, matte('A8743F'), axis=(0, 1, 0))
    box((0, 0, -1.22), (2.2, 1.7, 0.12), wood('D9A05E', 'A9683A', along='X'), 0.03)
    for c, s, turn in (((-1.12, -0.6, 0.62), 0.25, 10), ((1.08, -0.6, 0.35), 0.28, -8), ((0.72, -0.7, 1.10), 0.22, 14)):
        with placed(c, rot=(0, turn, 0 if c[0] < 0 else 180), scale=s):
            bee_body()


@drawing(tilt=14)
def kennel():
    """La niche du chien : son toit rouge, son os, sa gamelle."""
    w = wood('E9B87C', 'C98C50', along='X')
    with placed(rot=(0, 0, -20)):
        hole = [(-0.36, -1.0), (0.36, -1.0), (0.36, -0.30)] + [(0.36 * math.cos(t), -0.30 + 0.36 * math.sin(t)) for t in np.linspace(0.1, math.pi - 0.1, 14)] + [(-0.36, -0.30)]
        front = [(-0.80, -0.98), (0.80, -0.98), (0.80, 0.18), (0, 0.98), (-0.80, 0.18)]
        flat(front, 0.12, w, (0, -0.80, 0), r=0.02, holes=[[(x, max(z, -0.93)) for x, z in hole]])
        flat(front, 0.10, w, (0, 0.80, 0), r=0.02)
        for s in (-1, 1):
            box((0.78 * s, 0, -0.40), (0.09, 1.55, 1.15), wood('E9B87C', 'C98C50', along='Y'), 0.02)
            with placed((0.50 * s, -0.02, 0.62), rot=(0, 45 * s, 0)):
                box((0, 0, 0), (1.46, 2.04, 0.12), RED, 0.04)
                for k in (-0.45, -0.05, 0.35):
                    box((k, -0.0, 0.06), (0.03, 2.05, 0.03), matte('C92F27'), 0.008)
        box((0, 0.1, -0.94), (1.5, 1.5, 0.06), matte('6B4A2C'), 0.01)
        box((0, 0.70, -0.4), (1.5, 0.04, 1.1), matte('5A3C22'), 0.01)
        ring_pts = [(x * 1.12, z) for x, z in hole[2:]]
        pipe([(x, -0.87, z) for x, z in [(0.38, -0.95)] + hole[2:] + [(-0.38, -0.95)]], 0.045, matte('A9683A'), smooth=False)
        with placed((0, -0.89, 0.42), scale=0.75):
            pipe([(-0.20, 0, 0), (0.20, 0, 0)], 0.07, paint_mat(WHITE), n=10)
            for s in (-1, 1):
                for t in (-1, 1):
                    orb((0.24 * s, 0, 0.065 * t), 0.09, paint_mat(WHITE))
    lathe([(0, 0), (0.36, 0), (0.28, 0.20), (0.22, 0.20), (0.20, 0.12), (0, 0.12)], paint_mat(BLUE), (0.92, -1.05, -0.98), r=0.03)
    for x, y in ((0, 0), (0.09, 0.04), (-0.08, 0.05), (0.02, -0.08), (0.05, 0.10), (-0.10, -0.05)):
        orb((0.92 + x, -1.05 + y, -0.82), 0.065, matte('8A5A33'), n=16)


def crawler(count):
    """Une chenille de `count` boules, la tête à gauche."""
    for i in range(count):
        x, z = -0.55 + 0.42 * i, -0.36 + 0.13 * math.sin(i * 1.25 + 0.6)
        orb((x, 0, z), 0.385 - 0.012 * i * 5 / max(count, 5), paint_mat('FFD23E' if i % 2 else '8ED03C', rough=0.3))
        for y in (-0.16, 0.16):
            pipe([(x, y, z - 0.25), (x, y * 1.2, -0.96)], [0.06, 0.07], matte('4A7D1E'), n=10)
    orb((-1.02, -0.05, 0.10), 0.50, paint_mat('8ED03C', rough=0.3))
    eyes((-1.02, -0.47, 0.20), 0.36, 0.085)
    smile((-1.02, -0.555, 0.0), 0.15, 0.09, r=0.022, y=0.03)
    for s in (-1, 1):
        orb((-1.02 + 0.32 * s, -0.40, 0.0), (0.085, 0.04, 0.06), matte('FF9E7A'), rot=(0, 0, 35 * s))
        pipe([(-1.02 + 0.16 * s, -0.05, 0.52), (-1.02 + 0.20 * s, -0.05, 0.78), (-1.02 + 0.32 * s, -0.05, 0.95)], 0.035, matte('33272B'), n=16)
        orb((-1.02 + 0.32 * s, -0.05, 0.97), 0.095, paint_mat(RED))


@drawing(tilt=12)
def caterpillar():
    """La chenille : une file de boules, et une bonne tête."""
    crawler(6)


@drawing(tilt=6, floor=False)
def chrysalis():
    """La chrysalide, pendue sous sa branche."""
    pipe([(-1.15, 0, 1.0), (-0.3, 0, 1.10), (0.5, 0, 1.06), (1.15, 0, 1.20)], [0.10, 0.09, 0.08, 0.06], matte('8A5A33'))
    for x, a, s in ((-0.80, 200, 1.0), (0.78, 158, 1.0), (0.95, 40, 0.75)):
        with placed((x, -0.05, 1.05), rot=(0, a, 0), scale=s):
            ribbon([(0, 0, 0), (0, -0.10, 0.35), (0, -0.04, 0.72)], lambda u: 0.02 + 0.21 * math.sin(math.pi * u ** 0.8), paint_mat(GREEN, rough=0.35), t=0.03, cup=0.3)
            pipe([(0, 0.01, 0), (0, -0.115, 0.35), (0, -0.05, 0.66)], [0.02, 0.016, 0.008], matte('1F7F41'))
    pipe([(0, 0, 1.05), (0, 0, 0.86)], 0.035, matte('F3E6C8'), n=10)
    def field(p):
        z = (p[..., 2] + 0.25) / 1.12
        R = 0.44 * np.sqrt(np.clip(1 - z * z, 0, 1)) * (1 - 0.22 * z)
        rib = 0.035 * np.abs(np.sin(p[..., 2] * 8.5 + 0.5 * np.abs(p[..., 0]))) ** 0.6 * (p[..., 2] < 0.35)
        r = np.hypot(p[..., 0], p[..., 1])
        d = np.maximum(r - R - rib, np.abs(z) * 1.12 - 1.12)
        wing = np.abs(p[..., 0]) - 0.02
        return (d + 0.02 * np.exp(-(wing / 0.03) ** 2) * (p[..., 2] > 0.1)) * 0.7
    def tint(v):
        c = blend(srgb('A9C94A'), srgb('6E9A2E'), step(-0.2, -1.3, v[:, 2]))
        for i in range(5):
            for s in (-1, 1):
                c = mix(c, 'FFD23E', spot(v, (0.17 * s, 0.28 - 0.22 * i), (0.04, 0.04), 0.01) * (v[:, 1] < 0))
        return c
    clay(field, (-0.62, -0.62, -1.45), (0.62, 0.62, 0.95), step=0.02, tint=tint, rough=0.3, coat=0.5)


@drawing(tilt=10)
def mouse():
    """La souris grise et son bout de fromage."""
    with placed(rot=(0, 0, -16)):
        def ears(q):
            return cone(q, (0.0, 0.02, 0.0), (0.0, 0.02, 0.02), 0.27, 0.27, 2.6)
        def field(p):
            d = ellipsoid(p, (0.35, 0.05, -0.45), (0.80, 0.52, 0.56))
            d = union(d, cone(p, (-0.35, -0.10, -0.30), (-0.98, -0.16, -0.42), 0.40, 0.10), 0.12)
            for e in ((-0.28, -0.32, 0.22), (-0.10, 0.20, 0.32)):
                q = p - np.array(e)
                d = union(d, ellipsoid(q, (0, 0, 0), (0.30, 0.10, 0.31)), 0.03)
            for x, y in ((-0.35, -0.36), (0.55, -0.42), (0.6, 0.35)):
                d = union(d, cone(p, (x + 0.10, y * 0.75, -0.62), (x + 0.04, y, -0.90), 0.13, 0.085), 0.05)
                d = union(d, ellipsoid(p, (x - 0.04, y - 0.03, -0.95), (0.19, 0.11, 0.075)), 0.03)
            return np.maximum(d, -1.02 - p[..., 2])
        def tint(v):
            c = flatly('A9B1C6', len(v))
            for e in ((-0.28, -0.32, 0.22), (-0.10, 0.20, 0.32)):
                c = mix(c, 'FFA9BF', spot(v, (e[0], e[2]), (0.20, 0.21)) * (np.abs(v[:, 1] - e[1]) < 0.14) * (v[:, 1] < e[1]))
            c = mix(c, 'FFA9BF', step(-0.86, -0.90, v[:, 2]))
            return mix(c, 'D8DDEA', step(-0.55, -0.75, v[:, 2]) * (v[:, 2] > -0.88))
        clay(field, (-1.25, -0.75, -1.1), (1.35, 0.75, 0.8), step=0.02, tint=tint, rough=0.55, coat=0.15)
        orb((-1.08, -0.17, -0.42), 0.095, paint_mat('FF7FA0', rough=0.2, coat=0.8))
        orb((-0.68, -0.40, -0.20), (0.075, 0.05, 0.085), paint_mat(BLACK, rough=0.1, coat=1.0))
        orb((-0.705, -0.445, -0.165), 0.022, glow(WHITE, 1.2))
        for k in (-1, 0, 1):
            pipe([(-0.90, -0.30, -0.44), (-0.80 + 0.05 * k, -0.66, -0.42 + 0.13 * k)], [0.010, 0.006], matte('59617A'), n=10)
        pipe([(1.05, 0.1, -0.70), (1.42, 0.0, -0.90), (1.62, -0.35, -0.80), (1.45, -0.55, -0.45), (1.60, -0.60, -0.15)], [0.075, 0.06, 0.05, 0.042, 0.03], paint_mat('FFA9BF'))
        with placed((-1.40, -0.42, -1.02), rot=(0, 0, 28)):
            ob = flat([(-0.42, 0), (0.42, 0), (0.42, 0.48)], 0.42, paint_mat('FFCB3A', rough=0.4), (0, 0, 0), r=0.03)
            for x, z, r in ((0.05, 0.12, 0.06), (0.26, 0.27, 0.075), (0.30, 0.09, 0.045)):
                orb((x, -0.205, z), (r, 0.02, r), matte('E09A1E'))


@drawing(tilt=8)
def dinosaur(look=-38):
    """Un dinosaure au long cou, d'une seule couleur du museau au bout de la queue ; il tourne la tête vers nous."""
    H = (-0.92, -0.16, 1.10)
    neck, nr = curve([(-0.38, 0, -0.15), (-0.74, -0.02, 0.25), (-0.86, -0.08, 0.68), (-0.88, -0.10, 1.02)], [0.44, 0.29, 0.215, 0.20], 30)
    tail, tr = curve([(0.55, 0, -0.38), (1.08, 0.02, -0.58), (1.50, -0.06, -0.72), (1.82, -0.18, -0.50)], [0.44, 0.25, 0.14, 0.06], 30)

    def head(p):
        q = turned(p, H, look)
        d = ellipsoid(q, (0, 0.02, 0.06), (0.40, 0.40, 0.36))
        return union(d, ellipsoid(q, (0, -0.33, -0.08), (0.31, 0.27, 0.22)), 0.12)

    def field(p):
        d = ellipsoid(p, (0.08, 0, -0.34), (0.80, 0.58, 0.56))
        d = union(d, tube(p, neck, nr), 0.12)
        d = union(d, tube(p, tail, tr), 0.14)
        for x, y in ((-0.36, -0.34), (-0.26, 0.32), (0.50, -0.34), (0.60, 0.32)):
            d = union(d, cone(p, (x, y, -0.55), (x, y - 0.02, -1.00), 0.215, 0.20), 0.07)
        return np.maximum(union(d, head(p), 0.08), -1.12 - p[..., 2])

    def tint(v):
        c = flatly('62C46A', len(v))
        near = v[:, 1] < 0
        for x, z, r in ((-0.18, 0.02, 0.12), (0.20, 0.06, 0.14), (0.55, -0.12, 0.11), (0.02, -0.26, 0.07), (0.92, -0.46, 0.075), (-0.62, 0.20, 0.085), (-0.80, 0.56, 0.065), (0.36, -0.24, 0.06)):
            c = mix(c, '3FA453', spot(v, (x, z), (r, r), 0.02) * near)
        for x, y in ((-0.36, -0.36), (0.50, -0.36), (-0.26, 0.30), (0.60, 0.30)):
            for k in (-1, 0, 1):
                c = mix(c, 'FFF1D0', step(1.05, 0.95, np.linalg.norm((v - np.array([x + 0.125 * k, y - 0.19 + 0.03 * abs(k), -1.10])) / np.array([0.055, 0.09, 0.085]), axis=1)))
        return c
    clay(field, (-1.6, -0.95, -1.2), (2.05, 0.80, 1.65), step=0.022, tint=tint, rough=0.45, coat=0.25)
    with placed(H, rot=(0, 0, look)):
        eyes((0, -0.325, 0.15), 0.38, 0.082)
        for s in (-1, 1):
            orb((0.085 * s, -0.575, -0.02), (0.022, 0.014, 0.018), matte('2F7F40'))
            orb((0.285 * s, -0.36, -0.03), (0.075, 0.04, 0.05), matte('FF9E8A'), rot=(0, 0, 42 * s))
        pipe([(-0.20, -0.50, -0.115), (-0.10, -0.575, -0.165), (0, -0.595, -0.178), (0.10, -0.575, -0.165), (0.20, -0.50, -0.115)], 0.018, matte('2B2430'), n=24)
    # Des plaques rondes, de la nuque au bas du dos.
    plate = paint_mat('FFB938', rough=0.35, coat=0.4)
    for x, z, a, k in ((-0.66, 1.06, 62, 0.62), (-0.60, 0.72, 74, 0.80), (-0.42, 0.38, 48, 0.95), (-0.10, 0.23, 14, 1.10), (0.26, 0.20, 0, 1.10), (0.60, 0.06, -26, 0.95), (0.92, -0.24, -38, 0.75)):
        with placed((x, 0.02, z), rot=(0, a, 0), scale=k):
            flat([(-0.15, -0.10), (0.15, -0.10), (0.10, 0.12), (0, 0.24), (-0.10, 0.12)], 0.12, plate, r=0.045, corner=0.10)


def beak(at, k=1.0):
    """Un petit bec rond, pointé vers nous et entrouvert."""
    orange = paint_mat('FF8A1F', rough=0.3, coat=0.6)
    x, y, z = at
    clay(lambda p: round_cone(p * np.array([0.80, 1, 1.25]), np.array([x * 0.80, y, z * 1.25]), np.array([x * 0.80, y - 0.17 * k, (z - 0.03 * k) * 1.25]), 0.115 * k, 0.045 * k), (x - 0.3, y - 0.45, z - 0.3), (x + 0.3, y + 0.2, z + 0.3), orange, step=0.012)
    orb((x, y - 0.055 * k, z - 0.095 * k), (0.085 * k, 0.095 * k, 0.045 * k), paint_mat('E56A12', rough=0.3, coat=0.6))


def chick_alone(turn=18):
    """Le poussin : une grosse tête sur un petit corps rond, deux ailes, un bec bien visible."""
    with placed(rot=(0, 0, turn)):
        def field(p):
            q = mirror(p)
            d = ellipsoid(q, (0, 0.08, -0.56), (0.62, 0.60, 0.46))
            d = union(d, ellipsoid(q, (0, -0.04, 0.22), (0.68, 0.60, 0.58)), 0.14)
            d = union(d, cone(q, (0.55, 0.02, -0.40), (0.76, -0.04, -0.60), 0.17, 0.10, 1.7), 0.05)
            d = union(d, cone(p, (0, 0.55, -0.52), (0, 0.82, -0.30), 0.17, 0.05), 0.06)
            # La houppette : deux mèches rondes qui retombent du même côté.
            for path, r in (([(0, 0, 0.74), (0.02, -0.02, 0.92), (0.12, -0.05, 1.02), (0.22, -0.08, 0.99)], 0.075), ([(-0.05, 0.02, 0.74), (-0.09, 0.0, 0.88), (-0.06, -0.03, 0.97), (0.01, -0.06, 0.98)], 0.06)):
                d = union(d, tube(p, *curve(path, [r, r * 0.95, r * 0.75, r * 0.45], 18)), 0.05)
            return d

        def tint(v):
            c = flatly('FFCF33', len(v))
            return mix(c, 'FFE88A', spot(v, (0, -0.60), (0.40, 0.34), 0.10) * (v[:, 1] < -0.1))
        clay(field, (-1.1, -0.8, -1.1), (1.1, 1.0, 1.25), step=0.02, tint=tint, rough=0.62, coat=0.08)
        eyes((0, -0.56, 0.30), 0.56, 0.105)
        beak((0, -0.60, 0.16))
        for s in (-1, 1):
            orb((0.44 * s, -0.505, 0.10), (0.115, 0.045, 0.075), matte('FF9F6B'), rot=(0, 0, 40 * s))
            pipe([(0.22 * s, 0.02, -0.95), (0.22 * s, -0.02, -1.12)], 0.055, paint_mat('FF8A1F'), n=10)
            for a in (-34, 0, 34):
                t = math.radians(a)
                pipe([(0.22 * s, 0.0, -1.14), (0.22 * s + 0.24 * math.sin(t), -0.24 * math.cos(t), -1.16)], [0.055, 0.042], paint_mat('FF8A1F'), n=10)


def turned(p, at, turn):
    """Les points `p`, vus depuis un repère posé en `at` et tourné de `turn` degrés, comme `placed`."""
    a = math.radians(turn)
    q = p - np.array(at)
    return np.stack([q[..., 0] * math.cos(a) + q[..., 1] * math.sin(a), -q[..., 0] * math.sin(a) + q[..., 1] * math.cos(a), q[..., 2]], -1)

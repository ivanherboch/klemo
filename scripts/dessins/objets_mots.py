"""Des mots illustrés, à côté des photos : plus vrais que les objets des exercices. Rendus sur fond blanc, ils deviennent `pic_*` (voir `exporter_objets.py`)."""
from objets import *


def grainy(light, dark, scale=20.0, bump=0.3, rough=0.55, coat=0.0, detail=4.0, spread=(0.35, 0.65)):
    """Une matière qui n'est jamais tout à fait unie : deux tons mêlés, et un léger relief."""
    m = material('grain', srgb(light), rough=rough, coat=coat)
    nt = m.node_tree
    b = nt.nodes['Principled BSDF']
    co, no, ramp, bu = (nt.nodes.new('ShaderNode' + n) for n in ('TexCoord', 'TexNoise', 'ValToRGB', 'Bump'))
    no.inputs['Scale'].default_value, no.inputs['Detail'].default_value = scale, detail
    for e, k, c in zip(ramp.color_ramp.elements, spread, (dark, light)):
        e.position, e.color = k, srgb(c)
    bu.inputs['Strength'].default_value, bu.inputs['Distance'].default_value = bump, 0.02
    nt.links.new(co.outputs['Object'], no.inputs['Vector'])
    nt.links.new(no.outputs[0], ramp.inputs[0])
    nt.links.new(ramp.outputs[0], b.inputs['Base Color'])
    nt.links.new(no.outputs[0], bu.inputs['Height'])
    nt.links.new(bu.outputs[0], b.inputs['Normal'])
    return m


def bricks(one='B5533A', two='9A4230', joint='D8C9BC', scale=1.0, round_=0.0):
    """Un mur de briques, sur les faces droites comme autour d'une cheminée de rayon `round_`."""
    m = material('briques', srgb(one), rough=0.85)
    nt = m.node_tree
    b = nt.nodes['Principled BSDF']
    co, sp, jo, br, bu = (nt.nodes.new('ShaderNode' + n) for n in ('TexCoord', 'SeparateXYZ', 'CombineXYZ', 'TexBrick', 'Bump'))
    nt.links.new(co.outputs['Object'], sp.inputs[0])
    if round_:
        at, mu = nt.nodes.new('ShaderNodeMath'), nt.nodes.new('ShaderNodeMath')
        at.operation, mu.operation = 'ARCTAN2', 'MULTIPLY'
        mu.inputs[1].default_value = round_
        nt.links.new(sp.outputs[1], at.inputs[0]), nt.links.new(sp.outputs[0], at.inputs[1])
        nt.links.new(at.outputs[0], mu.inputs[0]), nt.links.new(mu.outputs[0], jo.inputs[0])
    else:
        ad = nt.nodes.new('ShaderNodeMath')
        ad.operation = 'ADD'
        nt.links.new(sp.outputs[0], ad.inputs[0]), nt.links.new(sp.outputs[1], ad.inputs[1])
        nt.links.new(ad.outputs[0], jo.inputs[0])
    nt.links.new(sp.outputs[2], jo.inputs[1])
    nt.links.new(jo.outputs[0], br.inputs['Vector'])
    for k, c in (('Color1', one), ('Color2', two), ('Mortar', joint)):
        br.inputs[k].default_value = srgb(c)
    br.inputs['Scale'].default_value, br.inputs['Mortar Size'].default_value = scale, 0.010
    br.inputs['Brick Width'].default_value, br.inputs['Row Height'].default_value = 0.17, 0.075
    bu.inputs['Strength'].default_value, bu.inputs['Distance'].default_value, bu.invert = 0.35, 0.02, True
    nt.links.new(br.outputs['Color'], b.inputs['Base Color'])
    nt.links.new(br.outputs['Fac'], bu.inputs['Height']), nt.links.new(bu.outputs[0], b.inputs['Normal'])
    return m


@drawing(tilt=9, fine=True)
def mot_escargot():
    """L'escargot, de profil : la coquille en spirale, dont le bas s'enfonce dans le dos, le corps qui s'étire, les cornes avec les yeux au bout."""
    skin = grainy('E3CDA6', 'C6A67A', 30, 0.45, 0.30, 0.5)

    def body(p):
        x = p[..., 0]
        # Le pied : long, bas, pointu à l'arrière ; puis le cou et la tête, relevés.
        d = tube(p, *curve([(-1.20, 0, -0.82), (-0.84, 0, -0.74), (-0.20, 0, -0.62), (0.42, 0, -0.60), (0.80, 0, -0.50), (1.02, 0, -0.26), (1.13, 0, -0.06)], [0.03, 0.14, 0.24, 0.27, 0.25, 0.215, 0.20], 42))
        d = union(d, ellipsoid(p, (1.18, 0, -0.03), (0.25, 0.22, 0.21)), 0.08)
        # Le dos remonte autour de la coquille : elle en sort, elle n'est pas posée dessus.
        d = union(d, ellipsoid(p, (-0.06, 0, -0.60), (0.74, 0.40, 0.26)), 0.10)
        d = union(d, ellipsoid(p, (0.26, 0, -0.58), (0.46, 0.50, 0.30)), 0.10)
        frill = 0.026 * np.sin(x * 21 + 1.5 * np.sin(x * 5)) * step(-0.62, -0.80, p[..., 2])
        d = union(d, ellipsoid(p, (-0.20, 0, -0.84), (1.02, 0.38, 0.09)) - frill, 0.09)
        return np.maximum(d, -0.90 - p[..., 2])
    clay(body, (-1.5, -0.5, -1.0), (1.6, 0.5, 0.35), skin, step=0.018)
    for s in (-1, 1):
        root, tip = (1.20 + 0.03 * s, 0.09 * s, 0.06), (1.42 + 0.17 * s, 0.22 * s, 0.72 - 0.07 * s)
        pipe([root, (1.28 + 0.09 * s, 0.13 * s, 0.36), tip], [0.072, 0.050, 0.042], skin, n=24)
        orb(tip, 0.075, skin)
        orb((tip[0] + 0.020, tip[1] - 0.045, tip[2] + 0.022), 0.052, paint_mat('241A14', rough=0.15, coat=1.0))
        pipe([(1.33, 0.09 * s, -0.09), (1.435, 0.13 * s, -0.17)], [0.040, 0.026], skin, n=10)
    # La coquille : un tube qui s'enroule et grossit, du sommet jusqu'à l'ouverture.
    turns, m, n = 3.5, 520, 72
    grow = 2.25
    s = np.linspace(0, turns, m)[:, None]
    a = np.linspace(0, 2 * math.pi, n, endpoint=False)[None, :]
    R = 0.755 * grow ** -s
    t = np.radians(-52) + 2 * math.pi * s
    r = R * 0.445
    out = R + r * np.cos(a)
    x, z = out * np.cos(t), out * np.sin(t)
    y = -(1 - grow ** -s) * 0.38 + r * 1.12 * np.sin(a)
    v = np.stack([x, y, z], -1).reshape(-1, 3)
    f = [(i * n + j, i * n + (j + 1) % n, (i + 1) * n + (j + 1) % n, (i + 1) * n + j) for i in range(m - 1) for j in range(n)] + [tuple(range(n))]
    shell = material('coquille', rough=0.22, coat=0.8, attribute='teinte')
    with placed((-0.18, -0.02, 0.10)):
        ob = mesh(v.tolist(), f, shell, angle=180)
    # Le sommet, tout rond, ferme la spirale.
    with placed((-0.18, -0.02, 0.10)):
        orb((0, -0.375, 0), 0.034, paint_mat('D9A552', rough=0.22, coat=0.8))
    rng = np.random.default_rng(3)
    ridge = np.convolve(rng.normal(0, 1, m + 8), np.ones(5) / 5, 'same')[4:m + 4]
    side = np.broadcast_to(a, (m, n)).reshape(-1)
    age = np.repeat(ridge, n)

    def bands(_):
        c = mix(flatly('F1D08A', len(v)), 'D9A552', 0.5 + 0.5 * age)
        # Vu de face, le tube montre son flanc : a = -90° ; les bandes suivent la spirale.
        d = np.degrees(np.angle(np.exp(1j * (side + math.pi / 2))))
        for at, wide in ((30, 15), (-16, 9)):
            c = mix(c, '6E3B1E', step(wide + 4, wide - 3, np.abs(d - at)) * (0.92 - 0.10 * age))
        return c
    paint(ob, bands)


@drawing(tilt=20, fine=True, persp=4.6, margin=0.03)
def mot_usine():
    """L'usine : un grand bâtiment de briques, son toit en dents de scie, deux hautes cheminées qui fument."""
    wall, stack = bricks(scale=1.0), bricks('BC5A40', 'A34A35', scale=1.0, round_=0.24)
    slate, frame, pane = grainy('8D98A8', '748091', 9, 0.15), paint_mat('EDF1F6', rough=0.4), paint_mat('5FA6DC', rough=0.05, coat=1.0)
    with placed(rot=(0, 0, 32)):
        box((0.10, 0.02, -0.98), (4.05, 3.05, 0.09), grainy('B4BAC4', '9CA3AF', 14, 0.3), 0.02)
        box((0, 0.10, -0.38), (3.10, 1.90, 1.12), wall, 0.008)
        box((0, 0.10, 0.20), (3.20, 2.00, 0.09), grainy('E2D8CC', 'CDC1B3', 12, 0.1), 0.015)
        # Le toit : des vitres droites d'un côté, une pente de l'autre.
        for i in range(4):
            x = -1.55 + 0.775 * i
            v = [(x, -0.85, 0.24), (x + 0.775, -0.85, 0.24), (x, -0.85, 0.80), (x, 1.05, 0.24), (x + 0.775, 1.05, 0.24), (x, 1.05, 0.80)]
            mesh(v, [(0, 1, 2), (3, 5, 4), (0, 3, 4, 1)], wall, angle=30)
            mesh([v[2], v[1], v[4], v[5]], [(0, 1, 2, 3)], slate, angle=30).modifiers.new('e', 'SOLIDIFY').thickness = 0.05
            box((x - 0.012, 0.10, 0.53), (0.05, 1.86, 0.50), frame, 0.008)
            for k in range(5):
                box((x - 0.042, -0.64 + 0.37 * k, 0.53), (0.02, 0.31, 0.40), pane, 0.004)
        # Les fenêtres et la grande porte, devant ; des fenêtres sur le côté.
        for x in (-1.20, -0.62, 0.95, 1.33):
            w = 0.40 if x < 0.9 else 0.28
            box((x, -0.865, -0.22), (w + 0.07, 0.05, 0.53), frame, 0.008), box((x, -0.895, -0.22), (w, 0.02, 0.46), pane, 0.004)
            box((x, -0.908, -0.22), (0.028, 0.02, 0.46), frame, 0.004), box((x, -0.908, -0.22), (w, 0.02, 0.028), frame, 0.004)
        for y in (-0.45, 0.10, 0.65):
            box((-1.565, y, -0.22), (0.05, 0.41, 0.53), frame, 0.008), box((-1.595, y, -0.22), (0.02, 0.34, 0.46), pane, 0.004)
            box((-1.608, y, -0.22), (0.02, 0.028, 0.46), frame, 0.004), box((-1.608, y, -0.22), (0.02, 0.34, 0.028), frame, 0.004)
        box((0.20, -0.87, -0.49), (0.86, 0.06, 0.90), frame, 0.01)
        for k in range(8):
            box((0.20, -0.905, -0.86 + 0.103 * k), (0.76, 0.035, 0.096), paint_mat('2F6FB5', rough=0.35), 0.012)
        # Les cheminées, derrière, et leur fumée.
        for x, y, h in ((0.62, 1.42, 2.55), (1.36, 1.42, 2.15)):
            with placed((x, y, 0)):
                lathe([(0, -0.95), (0.30, -0.95), (0.20, h), (0.14, h), (0.14, h - 0.2), (0, h - 0.2)], stack, r=0)
                lathe([(0.222, h - 0.62), (0.232, h - 0.62), (0.226, h - 0.42), (0.216, h - 0.42)], paint_mat('F2F2F2', rough=0.6), r=0)
                ring((0, 0, h - 0.02), 0.205, 0.035, grainy('E2D8CC', 'CDC1B3', 12, 0.1))
            rng = np.random.default_rng(int(h * 100))
            blobs = [(np.array([x + 0.10 * k + 0.045 * k * k + rng.normal(0, 0.03), y + rng.normal(0, 0.05), h + 0.04 + 0.23 * k]), 0.155 + 0.062 * k) for k in range(5)]
            blobs += [(c + rng.normal(0, 0.6, 3) * r, r * 0.62) for c, r in blobs for _ in range(3)]

            def smoke(p):
                d = None
                for c, r in blobs:
                    e = np.linalg.norm(p - c, axis=-1) - r
                    d = e if d is None else union(d, e, 0.07)
                return d
            clay(smoke, (x - 0.5, y - 0.8, h - 0.25), (x + 2.0, y + 0.8, h + 1.9), matte('D3D9E1', sss=0.3), step=0.035)


@drawing(tilt=26, fine=True)
def mot_yaourt():
    """Le yaourt : un pot ouvert, l'opercule relevé, la crème bien blanche et la cuillère plantée dedans."""
    plastic = paint_mat('FBFCFE', rough=0.25, coat=0.6, sss=0.15)
    lathe([(0, -0.95), (0.47, -0.95), (0.50, -0.90), (0.665, 0.32), (0.75, 0.33), (0.76, 0.37), (0.74, 0.40), (0.63, 0.39), (0.60, 0.25), (0, 0.25)], plastic, r=0.02, n=128)

    def cream(p):
        x, y, z = p[..., 0], p[..., 1], p[..., 2]
        r, a = np.hypot(x, y), np.arctan2(y, x)
        top = 0.28 + 0.060 * np.exp(-(r / 0.30) ** 2) + 0.034 * np.cos(a - r * 9.0) * np.clip(1 - r / 0.62, 0, 1) ** 0.5
        return np.maximum(z - top, r - 0.625) * 0.8
    clay(cream, (-0.7, -0.7, 0.10), (0.7, 0.7, 0.48), paint_mat('FFFDF8', rough=0.18, coat=0.7, sss=0.35), step=0.014)
    # L'étiquette : rose, un liseré rouge, une fraise.
    wide = lambda z: 0.50 + (z + 0.90) / 1.22 * 0.165
    band = lambda lo, hi, out, m: lathe([(wide(lo) + out - 0.01, lo), (wide(lo) + out, lo), (wide(hi) + out, hi), (wide(hi) + out - 0.01, hi)], m, r=0, n=128)
    band(-0.78, 0.18, 0.006, paint_mat('FFC3D3', rough=0.35, coat=0.4))
    for lo in (-0.80, 0.15):
        band(lo, lo + 0.055, 0.010, paint_mat('E5395A', rough=0.35, coat=0.4))
    with placed((0, -wide(-0.30) - 0.01, -0.30), rot=(-7.7, 0, 0)):
        def berry(p):
            q = p * np.array([1, 2.6, 1])
            return union(ellipsoid(q, (0, 0, 0.05), (0.235, 0.16, 0.175)), ellipsoid(q, (0, 0, -0.10), (0.125, 0.12, 0.16)), 0.09) * 0.5
        clay(berry, (-0.35, -0.12, -0.35), (0.35, 0.12, 0.32), paint_mat('E3263A', rough=0.2, coat=0.8), step=0.010)
        for x, z in ((-0.12, 0.10), (0.0, 0.12), (0.12, 0.10), (-0.07, 0.0), (0.06, 0.0), (-0.14, -0.01), (0.14, 0.0), (0.0, -0.09), (-0.07, -0.13), (0.07, -0.12), (0.0, -0.19)):
            orb((x, -0.062 + 0.9 * (x * x + z * z) * 0.6, z), (0.012, 0.010, 0.020), paint_mat('FFD977'), n=12)
        for a in (-70, -35, 0, 35, 70):
            with placed((0, -0.060, 0.185), rot=(0, a * 1.3, 0)):
                flat([(-0.055, 0), (0, -0.02), (0.055, 0), (0.040, 0.10), (0, 0.18), (-0.040, 0.10)], 0.030, paint_mat('3FA84C', rough=0.4), r=0.008, corner=0.02)
    # L'opercule d'aluminium, décollé et recourbé vers l'arrière.
    foil = grainy('E3E8EF', 'C7CFDA', 5, 0.25, 0.24)
    foil.node_tree.nodes['Principled BSDF'].inputs['Metallic'].default_value = 0.75
    ribbon([(0, 0.62, 0.40), (0, 0.80, 0.56), (0, 0.92, 0.86), (0, 0.90, 1.22), (0, 0.74, 1.52), (0, 0.50, 1.66)], lambda u: 0.70 * math.sqrt(max(0.02, 1 - (2 * u - 0.86) ** 2 / 1.31)), foil, t=0.012, cup=-0.10)
    # La cuillère, le manche vers la droite.
    steel = metal('A9B4C4', 0.18)
    # Un manche plat, étroit en bas, large et rond au bout.
    ribbon([(0.12, -0.14, 0.10), (0.34, -0.14, 0.52), (0.60, -0.10, 0.98), (0.88, -0.02, 1.44)], lambda u: (0.052 + 0.085 * u ** 2.2) * math.sqrt(max(0.03, 1 - max(0, (u - 0.90) / 0.10) ** 2)), steel, t=0.045, cup=0.12, across=(0.86, 0, -0.51))

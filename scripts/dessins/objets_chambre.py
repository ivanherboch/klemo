"""La chambre de Léo, sur l'écran où il s'endort : sa lampe, son lit, son doudou, sa fenêtre et les collines qu'on y voit la nuit."""
from etabli import *
from objets import drawing


# ---- La lampe ----

def veil(color, inside, power):
    """Un tissu fin : la lumière du dedans le traverse. `inside` : la couleur de cette lumière, plus vive près de l'ampoule."""
    m = material('voile', srgb(color), rough=0.9, sheen=0.4)
    if not power:
        return m
    nt = m.node_tree
    b = nt.nodes['Principled BSDF']
    co, sep, ramp = (nt.nodes.new('ShaderNode' + n) for n in ('NewGeometry', 'SeparateXYZ', 'ValToRGB'))
    nt.links.new(co.outputs['Position'], sep.inputs[0])
    span = nt.nodes.new('ShaderNodeMapRange')
    span.inputs[1].default_value, span.inputs[2].default_value = 0.75, 2.05
    nt.links.new(sep.outputs['Z'], span.inputs[0])
    nt.links.new(span.outputs[0], ramp.inputs[0])
    ramp.color_ramp.elements[0].color, ramp.color_ramp.elements[1].color = srgb(inside[0]), srgb(inside[1])
    nt.links.new(ramp.outputs[0], b.inputs['Emission Color'])
    b.inputs['Emission Strength'].default_value = power
    return m


def night_lamp(on):
    """La lampe de chevet de Léo, sur sa petite table : un abat-jour en tissu à pompons, un pied à pois comme son pyjama, et un cordon pour l'éteindre."""
    # La table : un plateau rond et trois pieds.
    lathe([(0, -0.16), (1.12, -0.16), (1.12, 0.0), (0, 0.0)], wood(along='X'), r=0.07)
    lathe([(0, -0.30), (0.86, -0.30), (0.90, -0.15), (0, -0.15)], wood(WOOD, WOOD_DARK, along='X'), r=0.04)
    for a in (-90, 30, 150):
        x, y = math.cos(math.radians(a)), math.sin(math.radians(a))
        pipe([(0.62 * x, 0.62 * y, -0.26), (0.80 * x, 0.80 * y, -0.86)], [0.10, 0.065], wood(WOOD, WOOD_DARK), smooth=False)
    # Le pied : une boule de faïence bleue à pois blancs, entre deux bagues de bois.
    lathe([(0, 0.0), (0.40, 0.0), (0.38, 0.10), (0, 0.10)], wood(WOOD, WOOD_DARK), r=0.04)
    c, r = np.array((0, 0, 0.46)), 0.41
    orb(tuple(c), (r, r, r * 0.95), paint_mat(BLUE, rough=0.28, coat=0.6))
    for up, turn in ((8, -62), (8, -20), (8, 22), (8, 64), (42, -42), (42, 0), (42, 42), (-28, -42), (-28, 0), (-28, 42)):
        u, w = math.radians(up), math.radians(turn - 90)
        d = np.array((math.cos(u) * math.cos(w), math.cos(u) * math.sin(w), math.sin(u) * 0.95))
        with placed(tuple(c + d * r * 0.985), (0, 90 - up, turn - 90)):
            orb((0, 0, 0), (0.062, 0.062, 0.02), paint_mat(WHITE))
    lathe([(0, 0.80), (0.17, 0.80), (0.15, 0.90), (0, 0.90)], wood(WOOD, WOOD_DARK), r=0.03)
    cyl((0, 0, 0.88), (0, 0, 1.2), 0.05, gold())
    # L'abat-jour, comme une cloche.
    cloth = veil('8F6A1C', ('FFEE9C', 'FFC033'), 0.86) if on else veil('D9D3EA', None, 0)
    lathe([(0.98, 0.94), (0.90, 1.18), (0.78, 1.48), (0.62, 1.76), (0.40, 1.93), (0.14, 1.98), (0, 1.98)], cloth, r=0.12)
    if on:
        orb((0, 0, 1.12), 0.22, glow('FFF6CC', 2.2))
        warm = bpy.data.lights.new('ampoule', 'POINT')
        warm.energy, warm.color, warm.shadow_soft_size = 26, srgb('FFC25A')[:3], 0.2
        o = bpy.data.objects.new('ampoule', warm)
        o.location = (0, 0, 0.98)
        bpy.context.collection.objects.link(o)
    trim = glow('FFE9B8', 0.30) if on else matte('F3F0FA')
    ring((0, 0, 0.94), 0.98, 0.034, trim)
    for i in range(26):
        a = 2 * math.pi * (i + 0.5) / 26
        orb((0.985 * math.cos(a), 0.985 * math.sin(a), 0.855), 0.075, trim, n=24)
    # Trois étoiles cousues, et un bouton doré tout en haut.
    star = glow('FFFDF0', 0.75) if on else matte('FBFAFF')
    for turn, z, size, lean in ((0, 1.40, 0.19, 24), (-46, 1.24, 0.13, 20), (47, 1.26, 0.13, 20)):
        a = math.radians(turn)
        out = {1.40: 0.825, 1.24: 0.885, 1.26: 0.875}[z]
        with placed((out * math.sin(a), -out * math.cos(a), z), (0, 0, turn)):
            flat(star_outline((0, 0), size, size * 0.52), 0.05, star, rot=(-lean, 0, 0), r=0.022, corner=size * 0.16)
    orb((0, 0, 2.03), 0.085, gold())
    # Le cordon : on tire, et la lampe s'éteint.
    pipe([(0.56, -0.62, 1.0), (0.57, -0.64, 0.52)], 0.016, matte('FFF6E6'), smooth=False)
    orb((0.57, -0.64, 0.44), 0.085, paint_mat(RED, rough=0.3, coat=0.6))


@drawing(tilt=8, window=(0, 0.52, 3.30), ground=(0, 0, 0.85, 0.85))
def night_lamp_on():
    night_lamp(True)


@drawing(tilt=8, window=(0, 0.52, 3.30), ground=(0, 0, 0.85, 0.85))
def night_lamp_off():
    night_lamp(False)


# ---- Les tissus ----

def rbox(p, c, h, r):
    q = np.abs(p - np.array(c)) - np.array(h) + r
    return np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - r


def plush(name, ob, count, length, color, comb=(0, -0.2, -1.0), stand=0.55, shine=0.0, **more):
    """Des poils de peluche ; `shine` : un soupçon de lumière propre, pour qu'un poil blanc ne vire pas au gris."""
    m = material('peluche', rough=0.9, sheen=0.3, attribute='teinte')
    c = np.array(srgb(color)[:3])
    if shine:
        b = m.node_tree.nodes['Principled BSDF']
        b.inputs['Emission Color'].default_value, b.inputs['Emission Strength'].default_value = srgb(color), shine
    return fur(name, ob, count, lambda p, n: np.full(len(p), length), lambda p, n: np.tile(c, (len(p), 1)), lambda p, n: np.tile(np.array(comb, float), (len(p), 1)), m, stand=stand, root=0.006, tip=0.0012, **more)


COVER, COVER_STARS, SHEET, TOY, TOY_LIGHT = '4FB58A', 'FFF4D6', 'FFFBF3', 'CFDCFC', 'FFFFFF'


# ---- Le doudou ----

def toy_head(at):
    """La tête du lapin en peluche."""
    head = clay(lambda p: union(ellipsoid(p, at, (0.37, 0.31, 0.33)), ellipsoid(p, at + (0, -0.10, -0.12), (0.27, 0.27, 0.2)), 0.1), at - 0.6, at + 0.6, matte(TOY), step=0.03)
    ears = clay(lambda p: np.minimum(tube(p, [tuple(at + (-0.15, 0.02, 0.2)), tuple(at + (-0.20, 0.05, 0.52)), tuple(at + (-0.22, 0.02, 0.80))], [0.09, 0.125, 0.085]), tube(p, [tuple(at + (0.15, 0.02, 0.2)), tuple(at + (0.23, 0.03, 0.52)), tuple(at + (0.36, -0.02, 0.74))], [0.09, 0.125, 0.085])), at + (-0.5, -0.3, 0), at + (0.65, 0.35, 1.05), matte(TOY), step=0.03)
    for ob, n in ((head, 60_000), (ears, 40_000)):
        plush('lapin', ob, n, 0.045, TOY, stand=0.6, wild=0.35)
    for pts in ([at + (-0.18, -0.09, 0.33), at + (-0.20, -0.09, 0.52), at + (-0.215, -0.085, 0.76)], [at + (0.18, -0.09, 0.33), at + (0.235, -0.105, 0.52), at + (0.35, -0.115, 0.71)]):
        pipe([tuple(p) for p in pts], [0.045, 0.07, 0.04], matte('FFB9CC'))
    orb(tuple(at + (0, -0.335, -0.10)), (0.17, 0.10, 0.125), matte(TOY_LIGHT, sheen=0.4))
    eyes(tuple(at + (0, -0.335, 0.06)), 0.28, 0.062)
    orb(tuple(at + (0, -0.445, -0.055)), (0.05, 0.035, 0.035), paint_mat('FF8FB1'))
    for s in (-1, 1):
        orb(tuple(at + (0.235 * s, -0.27, -0.06)), (0.065, 0.03, 0.045), matte('FFB9CC'))


def paw(ends, radii):
    a, b = (np.array(e, float) for e in ends)
    ob = clay(lambda p: tube(p, [tuple(a), tuple(b)], radii), np.minimum(a, b) - 0.3, np.maximum(a, b) + 0.3, matte(TOY), step=0.03)
    plush('patte', ob, 14_000, 0.04, TOY, stand=0.6, wild=0.35)


@drawing(tilt=8, ground=(0, -0.1, 0.5, 0.35))
def night_toy():
    """Le même lapin, assis."""
    at = np.array((0.0, 0.0, 1.12))
    toy_head(at)
    body = clay(lambda p: ellipsoid(p, (0, 0.03, 0.44), (0.36, 0.31, 0.44)), (-0.6, -0.5, -0.1), (0.6, 0.6, 1.0), matte(TOY), step=0.03)
    plush('ventre', body, 50_000, 0.045, TOY, stand=0.6, wild=0.35)
    orb((0, -0.17, 0.42), (0.21, 0.16, 0.27), matte(TOY_LIGHT, sheen=0.4))
    for s in (-1, 1):
        paw(((0.30 * s, -0.12, 0.66), (0.37 * s, -0.30, 0.42)), (0.10, 0.12))
        paw(((0.22 * s, -0.20, 0.13), (0.30 * s, -0.52, 0.12)), (0.14, 0.14))


# ---- Le lit ----

def pillow(a, h):
    """Un oreiller bien gonflé, aux coins pincés, avec son liseré. `a`, `h` : la moitié de sa largeur et de sa hauteur."""
    def puffy(p):
        q = (np.abs(p[..., 0] / a) ** 2.8 + np.abs(p[..., 2] / h) ** 2.8) ** (1 / 2.8)
        thick = 0.34 * np.sqrt(np.clip(1 - q ** 2.4, 0, 1))
        return np.where(q < 1, np.abs(p[..., 1]) - thick - 0.02, 0.04 + (q - 1) * 0.5)
    clay(puffy, (-a - 0.18, -0.5, -h - 0.18), (a + 0.18, 0.5, h + 0.18), matte('FFFFFF', sheen=0.3), step=0.022)
    round_ = lambda v: np.sign(v) * abs(v) ** (2 / 2.8)
    pipe([(a * round_(math.cos(t)), 0, h * round_(math.sin(t))) for t in np.linspace(0, 2 * math.pi, 90, endpoint=False)], 0.05, matte('C9B8F0'), closed=True, smooth=False)


def bed_back():
    """La tête de lit, le matelas et l'oreiller : ce qui est derrière Léo."""
    top = [(1.62 * math.cos(a), 1.98 + 0.52 * math.sin(a)) for a in np.linspace(0, math.pi, 40)]
    flat([(1.62, 0.45), *top, (-1.62, 0.45)], 0.16, wood(along='X'), at=(0, 1.60, 0), r=0.06)
    inner = [(1.34 * math.cos(a), 1.94 + 0.36 * math.sin(a)) for a in np.linspace(0, math.pi, 40)]
    flat([(1.34, 0.6), *inner, (-1.34, 0.6)], 0.08, wood('FFE0B4', 'F0C48C', along='X'), at=(0, 1.50, 0), r=0.035)
    for s in (-1, 1):
        cyl((1.70 * s, 1.58, 0.05), (1.70 * s, 1.58, 2.10), 0.115, wood(WOOD, WOOD_DARK), bevel=0.04)
        orb((1.70 * s, 1.58, 2.22), 0.17, wood(WOOD, WOOD_DARK))
    box((0, 0.1, 0.72), (3.3, 2.8, 0.5), matte('FBF7FF'), 0.14)
    with placed((-0.08, 1.12, 1.70), (-16, 0, 0)):
        pillow(1.22, 0.62)


def bed_front():
    """La couette, son revers en mouton, le doudou et les pieds : ce qui est devant Léo."""
    cell = 0.60
    def quilt(p):
        # Une couette piquée : un coussin par carreau, qui suit le dessus puis la retombée.
        down = np.maximum(p[..., 1], -1.60) + np.minimum(p[..., 2], 1.16)
        puff = np.abs(np.cos(math.pi * p[..., 0] / cell)) * np.abs(np.cos(math.pi * (down - 0.28) / cell))
        return rbox(p, (0, -0.30, 0.66), (1.74, 1.30, 0.50), 0.36) - 0.11 * puff ** 0.55
    clay(quilt, (-2.0, -1.85, 0.0), (2.0, 1.2, 1.4), matte(COVER, sheen=0.35), step=0.02)
    star = matte(COVER_STARS, sheen=0.2)
    for x in (-2 * cell, 0, 2 * cell):
        flat(star_outline((0, 0), 0.20, 0.11), 0.06, star, at=(x, -1.715, 0.67), r=0.014, corner=0.05)
    fold = clay(lambda p: rbox(p, (0, 0.72, 1.16), (1.84, 0.40, 0.19), 0.19) - 0.02 * np.sin(p[..., 0] * 5.0) * np.sin(p[..., 1] * 6 + 1), (-2.05, 0.1, 0.8), (2.05, 1.35, 1.5), matte(SHEET), step=0.03)
    plush('mouton', fold, 90_000, 0.055, SHEET, stand=0.75, wild=0.5, shine=0.22)
    for s in (-1, 1):
        lathe([(0, 0), (0.11, 0), (0.15, 0.12), (0.13, 0.34), (0, 0.34)], wood(WOOD, WOOD_DARK), a=(1.45 * s, -1.35, -0.02), r=0.04)
    at = np.array((1.17, 0.98, 1.63))
    toy_head(at)
    for s in (-1, 1):
        paw((at + (0.27 * s, -0.30, -0.36), at + (0.21 * s, -0.62, -0.25)), (0.11, 0.125))


def leo_there(y):
    """La place de Léo : on ne le voit pas, mais son ombre tombe sur l'oreiller, puis sur la couette. Il ne doit rien traverser : ce serait noir."""
    head = orb((-0.12, y, 1.90), (0.62, 0.24, 0.50), matte('CFC4E2'))
    head.visible_camera = False


BED = dict(tilt=12, window=(0, 1.50, 4.0))


@drawing(floor=False, **BED)
def night_bed_back():
    bed_back()
    leo_there(0.40)


@drawing(ground=(0, -0.1, 1.75, 1.35), **BED)
def night_bed_front():
    bed_front()
    leo_there(1.05)


# ---- La fenêtre ----

# Le trou de la fenêtre, où l'application dessine le ciel : demi-largeur, bas, haut.
HOLE = (1.70, -0.80, 0.86)


def curtain(s):
    """Un rideau retenu par une embrasse : il tombe de la tringle, se serre, puis s'évase."""
    n, m = 90, 60
    at = lambda t, ks: float(np.interp(t, *zip(*ks)))
    v = []
    for j in range(m + 1):
        t = j / m
        z = 1.10 - 2.02 * t
        inside = at(t, [(0, 0.70), (0.2, 0.65), (0.4, 0.52), (0.56, 0.33), (0.66, 0.30), (0.8, 0.36), (1, 0.43)])
        edge = at(t, [(0, 0.0), (0.56, 0.03), (0.66, 0.03), (1, 0.0)])
        deep = at(t, [(0, 0.055), (0.5, 0.05), (0.6, 0.035), (0.7, 0.04), (1, 0.065)])
        for i in range(n + 1):
            u = i / n
            x = 1.98 - edge - u * (inside - edge)
            v.append((s * x, -0.30 - deep * math.sin(u * 2 * math.pi * 4.5) - 0.05 * math.sin(math.pi * u), z))
    f = [(a, a + 1, a + n + 2, a + n + 1) for j in range(m) for a in range(j * (n + 1), j * (n + 1) + n)]
    ob = mesh(v, f, matte('B79BEA', sheen=0.4), angle=180)
    thick = ob.modifiers.new('ourlet', 'SOLIDIFY')
    thick.thickness = 0.03
    # L'embrasse, avec sa petite étoile.
    z = 1.10 - 2.02 * 0.62
    pipe([(s * 1.97, -0.30, z + 0.05), (s * 1.80, -0.44, z), (s * 1.61, -0.38, z + 0.03)], 0.045, matte('FFF1CF'))
    flat(star_outline((0, 0), 0.13, 0.07), 0.05, paint_mat('FFC93A'), at=(s * 1.79, -0.50, z), r=0.02, corner=0.02)


@drawing(tilt=0, window=(0, 0.06, 4.40), floor=False, band=(0.235, 0.765))
def night_window():
    x, low, high = HOLE
    out = 0.17
    paint = paint_mat('FFF9EE', rough=0.5, coat=0.25)
    flat([(-x - out, low - out), (x + out, low - out), (x + out, high + out), (-x - out, high + out)], 0.26, paint, r=0.06, corner=0.24, holes=[[(-x, low), (x, low), (x, high), (-x, high)]])
    box((0, -0.10, low - out - 0.02), (2 * (x + out) + 0.30, 0.50, 0.14), wood(along='X'), 0.06)
    cyl((-2.06, -0.32, 1.10), (2.06, -0.32, 1.10), 0.045, wood(WOOD, WOOD_DARK, along='X'))
    for s in (-1, 1):
        orb((2.07 * s, -0.32, 1.10), 0.095, gold())
        curtain(s)
    MARKS['trou haut gauche'], MARKS['trou bas droite'] = (-x, 0, high), (x, 0, low)


@drawing(tilt=0, window=(0, 0, 4.0), floor=False, band=(0.49, 0.74), exposure=-0.55)
def night_hills():
    """Des collines rondes sous la lune, des sapins, et une petite maison où une fenêtre est restée allumée."""
    import decor
    ridge = lambda c, w, top: (lambda x: top - ((x - c) / w) ** 2)
    hills = [(6.0, ridge(1.15, 2.6, -0.26), '7E95D6'), (6.0, ridge(-1.35, 2.3, -0.30), '7E95D6'), (3.0, ridge(0.1, 3.0, -0.48), '5F9FB0'), (0.0, ridge(-0.9, 3.4, -0.66), '4F9C86'), (0.0, ridge(1.6, 3.0, -0.72), '4F9C86')]
    for y, h, color in hills:
        clay(lambda p: np.maximum((p[..., 2] - h(p[..., 0]) + 0.05 * (p[..., 1] - y) ** 2) * 0.8, np.abs(p[..., 1] - y) - 1.4), (-2.4, y - 1.5, -1.6), (2.4, y + 1.5, -0.1), matte(color), step=0.045)
    leaf = decor.leaf_material()
    ground = {'z': 0.0}
    decor.height = lambda x, y: np.array(ground['z'])
    for k, (x, y, z, h) in enumerate(((-1.62, 0.0, -0.74, 0.62), (-1.28, 0.2, -0.69, 0.46), (0.45, 2.6, -0.50, 0.36), (0.72, 2.6, -0.52, 0.46), (-0.05, 2.6, -0.49, 0.30), (1.72, -0.1, -0.74, 0.44))):
        ground['z'] = z
        decor.fir(f'sapin{k}', x, y, h, leaf, False, tint=('5FA9A6', '3B7F8C'), n=2600)
    ground['z'] = 0.12
    before = set(bpy.context.scene.objects)
    decor.house(0, 0, False, True)
    small = Matrix.Translation((-0.62, -0.2, -0.70)) @ Matrix.Diagonal((0.27, 0.27, 0.27, 1))
    for o in set(bpy.context.scene.objects) - before:
        if o.type == 'LIGHT':
            o.data.energy = 0.6
        o.matrix_world = small @ o.matrix_basis
        if o.name.startswith('maison_vitre'):
            o.data.materials[0] = glow('FFC64A', 1.1)


# ---- L'icône du téléphone, pendant la pause : assemblée par `icone.py` ----

@drawing(tilt=0, window=(0, 0, 3.0), floor=False)
def icon_pillow():
    """L'oreiller vu de face, avec l'ombre de la tête."""
    pillow(1.20, 0.74)
    head = orb((0, -1.0, -0.08), (0.80, 0.24, 0.52), matte('CFC4E2'))
    head.visible_camera = False


@drawing(tilt=6, window=(0, -1.0, 4.32), floor=False)
def icon_quilt():
    """Le bord de la couette en gros plan. Il dépasse de tous les côtés : certains lanceurs font glisser l'icône."""
    cell = 0.70
    def quilt(p):
        puff = np.abs(np.cos(math.pi * p[..., 0] / cell)) * np.abs(np.cos(math.pi * (p[..., 2] + 0.40) / cell))
        return rbox(p, (0, 0, -1.70), (2.9, 0.42, 1.65), 0.36) - 0.12 * puff ** 0.55
    clay(quilt, (-2.4, -0.7, -3.3), (2.4, 0.7, 0.1), matte(COVER, sheen=0.35), step=0.02)
    for x in (-2 * cell, 0, 2 * cell):
        flat(star_outline((0, 0), 0.19, 0.107), 0.07, matte(COVER_STARS, sheen=0.2), at=(x, -0.54, -0.37), r=0.016, corner=0.05)
    fold = clay(lambda p: rbox(p, (0, -0.30, 0.0), (2.9, 0.24, 0.115), 0.115) - 0.02 * np.sin(p[..., 0] * 5.0) * np.sin(p[..., 1] * 6 + 1), (-2.4, -0.8, -0.4), (2.4, 0.4, 0.4), matte(SHEET), step=0.03)
    plush('mouton', fold, 90_000, 0.05, SHEET, stand=0.75, wild=0.5, shine=0.22)


@drawing(tilt=0, floor=False)
def icon_z():
    """Un « Z » dodu."""
    a, b, c, d = (-0.36, 0, 0.42), (0.36, 0, 0.42), (-0.36, 0, -0.42), (0.36, 0, -0.42)
    bar = lambda p, u, v: round_cone(p, u, v, 0.15, 0.15)
    clay(lambda p: union(union(bar(p, a, b), bar(p, b, c), 0.03), bar(p, c, d), 0.03), (-0.6, -0.25, -0.65), (0.6, 0.25, 0.65), paint_mat('FFD257', rough=0.35, coat=0.5, emit=srgb('FFC23A'), power=0.18), step=0.015)

"""La flèche verte de l'accueil : un pouf en peluche, rendu à quelques instants de son appui et sous la brise.

Les règles de l'animation 3D qu'il suit :
- écraser et étirer : tout le pouf s'aplatit d'un bloc et ses flancs se bombent d'autant, comme s'il gardait son volume. Rien ne s'enfonce dans rien ;
- répondre tout de suite : c'est un doigt qui l'enfonce, il part donc d'un coup, sans prendre son élan ;
- ralentir et dépasser : c'est un ressort, il remonte plus haut que son repos, puis se calme ;
- suivre avec retard : la pointe des poils reste en arrière de leur racine, puis la dépasse.

L'application (`ui/PlushArrow.kt`) passe d'une image à l'autre en les déformant l'une vers l'autre, poil sur poil. Le mouvement et ces déformations sont écrits ici, une
seule fois, dans `res/raw/plush_motion.bin`.

Usage :
    fleche.py rendre dossier taille échantillons [numéros d'images…]
    fleche.py apercu dossier taille échantillons pas_en_ms [part du tour, nombre de parts]
    fleche.py ranger dossier dossier_res
"""
import os, struct, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from etabli import *
from scipy.ndimage import gaussian_filter, median_filter, shift, uniform_filter
from scipy.spatial import cKDTree

# La pointe des poils, et leur racine plus soutenue : c'est elle qui donne de la profondeur au pelage.
CREAM, GREEN = ('EBD7B8', 'FFFCF4'), ('0B7A3C', '2FC464')
# Le cadre des images, sa hauteur, et de combien le pouf est couché : on en voit le dessus et le flanc.
WINDOW, MIDDLE, LEAN, TILT, BRIGHT, AMBIENT = 2.76, 0.24, 46, 14, 1.34, 0.68

# ---- Le mouvement ----

# (jusqu'à, vers quel écrasement, battements par seconde, amortissement) : ce que fait le doigt, et le ressort qui répond. Le doigt arrive avec son élan.
PHASES = [(360, 1.0, 3.3, 0.62), (1_220, 0.0, 2.5, 0.36)]
PUSH = 10.4
HELD_MS, END_MS = PHASES[0][0], PHASES[1][0]


def spring():
    """De combien le pouf est écrasé à chaque milliseconde : 1 au fond, 0 au repos, moins que 0 quand il s'étire."""
    p, v, out = 0.0, PUSH, []
    for ms in range(END_MS + 1):
        out.append(p)
        _, goal, hertz, damping = next(f for f in PHASES if ms < f[0] or f is PHASES[-1])
        w = 2 * math.pi * hertz
        v += (w * w * (goal - p) - 2 * damping * w * v) * 1e-3
        p += v * 1e-3
    # Tout à fait calme à la fin : la suite recommence sans à-coup.
    return np.array(out) * (1 - step(END_MS - 300, END_MS, np.arange(END_MS + 1)))


def drag(p, hertz, damping=0.28):
    """L'écart entre la pointe d'un poil et sa racine : il tient à elle par un petit ressort, et la suit donc avec retard."""
    push = np.convolve(np.gradient(np.gradient(p, 1e-3), 1e-3), np.ones(31) / 31, 'same')
    w = 2 * math.pi * hertz
    e, v, out = 0.0, -PUSH, []
    for a in push:
        out.append(e)
        v += (-a - w * w * e - 2 * damping * w * v) * 1e-3
        e += v * 1e-3
    return np.array(out) * (1 - step(END_MS - 250, END_MS, np.arange(len(p))))


PRESS = spring()
# Des mèches plus ou moins raides, qui ne se balancent pas toutes ensemble.
DRAGS = np.stack([drag(PRESS, h) for h in np.linspace(5.5, 8.5, 8)])


def moments():
    """Les instants à dessiner : le repos, chaque fois que le pouf change de sens, et assez d'images entre deux pour que ses poils se suivent."""
    turns = [0] + [k for k in range(1, END_MS) if (PRESS[k] - PRESS[k - 1]) * (PRESS[k + 1] - PRESS[k]) < 0 and abs(PRESS[k]) > 0.02] + [HELD_MS, END_MS]
    turns = sorted(set(turns))
    out = []
    for a, b in zip(turns, turns[1:]):
        cuts = max(1, int(round(abs(PRESS[b] - PRESS[a]) / 0.42)))
        goals = PRESS[a] + (PRESS[b] - PRESS[a]) * np.arange(cuts) / cuts
        out += [a] + [a + int(np.argmin(np.abs(PRESS[a:b] - g))) for g in goals[1:]]
    # Deux instants presque confondus n'en font qu'un, et le dernier frémissement ne se voit pas.
    return [ms for k, ms in enumerate(out) if ms == 0 or (ms - out[k - 1] > 15 and not (ms > HELD_MS and abs(PRESS[ms]) < 0.05))]


MOMENTS = moments()
# Après elles, deux images au repos : tous les poils penchés à gauche, puis à droite. La brise est faite des trois.
WINDS = [-1, 1]
FRAMES = [(ms, 0) for ms in MOMENTS] + [(0, wind) for wind in WINDS]


# ---- Les formes, au repos : x à droite, z vers le haut du dessin, et -y en s'éloignant du sol ----

def disc(p, r):
    return np.hypot(p[..., 0], p[..., 2]) - r


def puff(d, h, big, thick):
    """Un coussin : le contour `d`, gonflé de `thick` de chaque côté, le bord arrondi sur `big`."""
    return np.hypot(np.maximum(d + big, 0), h * big / thick) - big


def play(p, k=0.86, r=0.13, x=-0.03, melt=0.10, tall=1.14):
    """La distance au triangle « jouer » : ses trois côtés fondent l'un dans l'autre. Un peu haut, parce que le pouf couché le raccourcit."""
    pts = np.array([(-0.30, 0.43 * tall), (0.47, 0.0), (-0.30, -0.43 * tall)]) * k + np.array([x, 0])
    total = 0
    for a, b in zip(pts, np.roll(pts, -1, 0)):
        e = b - a
        n = np.array([-e[1], e[0]]) / np.linalg.norm(e)
        total = total + np.exp(np.clip(((p[..., 0] - a[0]) * n[0] + (p[..., 2] - a[1]) * n[1] - r) / melt, -40, 40))
    return melt * np.log(total)


def dome(p):
    """La hauteur du dessus vert : la flèche en épouse la courbe."""
    r = np.hypot(p[..., 0], p[..., 2])
    return 0.32 + 0.50 * np.sqrt(np.clip(1 - (np.maximum(r - 0.12, 0) / 0.74) ** 2, 0, 1))


def press(v, p):
    """Le pouf écrasé de `p` : sa hauteur baisse, au milieu surtout, et ses flancs se bombent. Une seule déformation pour toutes ses pièces : elles ne se quittent jamais."""
    r, h = np.hypot(v[:, 0], v[:, 2]), -v[:, 1]
    middle = 1 - 0.18 * step(0.45, 1.05, r)
    belly = 0.80 + 0.20 * np.sin(np.pi * np.clip(h / 0.8, 0, 1))
    wide = 1 + 0.12 * p * belly
    return np.column_stack([v[:, 0] * wide, -h * (1 - 0.52 * p * middle), v[:, 2] * wide])


# ---- Le pelage ----

def hair_material():
    """Un poil laisse passer la lumière : c'est ce qui garde le blanc propre, sans ombre noire entre les poils."""
    m = bpy.data.materials.get('poil')
    if m:
        return m
    m = bpy.data.materials.new('poil')
    m.use_nodes = True
    nt = m.node_tree
    nt.nodes.clear()
    out, hair, tint = nt.nodes.new('ShaderNodeOutputMaterial'), nt.nodes.new('ShaderNodeBsdfHairPrincipled'), nt.nodes.new('ShaderNodeAttribute')
    hair.parametrization = 'COLOR'
    tint.attribute_name = 'teinte'
    hair.inputs['Roughness'].default_value = 0.45
    hair.inputs['Radial Roughness'].default_value = 0.70
    hair.inputs['Random Roughness'].default_value = 0.20
    nt.links.new(tint.outputs['Color'], hair.inputs['Color'])
    nt.links.new(hair.outputs[0], out.inputs[0])
    return m


class Plush:
    """Une pièce du pouf et ses poils, tirés une seule fois : d'une image à l'autre, ce sont les mêmes."""
    def __init__(self, field, colors, count, length, step_=0.02, flat=0.45, clump=24, points=5):
        root, tip = [np.array(srgb(c)[:3]) for c in colors]
        self.ob = clay(field, (-1.35, -1.15, -1.35), (1.35, 0.35, 1.35), matte(colors[1]), step=step_)
        self.rest = arrays(self.ob)[0].astype(np.float64)
        count = int(count * float(os.environ.get('POILS', 1)))
        pos, nor = scatter(self.ob, count)
        if (nor * unit(pos - pos.mean(0))).sum(1).mean() < 0:
            nor = -nor
        # Pas de poils sous le pouf, il est posé dessus.
        keep = pos[:, 1] < -0.03
        pos, nor = pos[keep].astype(np.float64), nor[keep]
        n = len(pos)
        flow = np.column_stack([pos[:, 0], np.full(n, 0.12), pos[:, 2] - 0.15])
        flow = unit(flow - (flow * nor).sum(1, keepdims=True) * nor)
        size = length * (0.8 + 0.4 * RNG.random(n))
        own = pos + size[:, None] * unit(nor * (1 - flat) + flow * flat + RNG.normal(0, 0.20, (n, 3)))
        # Des mèches : les poils voisins se rejoignent un peu vers la pointe.
        lead = RNG.choice(n, max(int(n / clump), 1), replace=False)
        near = cKDTree(pos[lead]).query(pos)[1]
        ends = pos[lead] + length * unit(nor[lead] * (1 - flat) + flow[lead] * flat + RNG.normal(0, 0.16, (len(lead), 3)))
        self.pos, self.size = pos, size
        self.tip = own + (ends[near] - own) * (0.40 + 0.36 * RNG.random(n))[:, None]
        self.mid = pos + 0.5 * (own - pos) + nor * size[:, None] * 0.10
        self.stiff = RNG.integers(0, len(DRAGS), len(lead))[near]
        self.supple = 0.75 + 0.5 * RNG.random(n)
        self.ts = np.linspace(0, 1, points)
        cu = bpy.data.hair_curves.new('poil')
        cu.add_curves([points] * n)
        # Plus fin qu'un pixel, un poil s'efface : tout le pelage paraît flou.
        cu.points.foreach_set('radius', np.tile(0.0045 + (0.0012 - 0.0045) * self.ts ** 1.6, n).astype(np.float32))
        tone = (0.85 + 0.20 * RNG.random(len(lead)))[near] * (0.85 + 0.20 * RNG.random(n))
        k = (self.ts ** 0.8)[None, :, None]
        col = np.clip((root * (1 - k) + tip * k) * tone[:, None, None], 0, 0.97)
        cu.attributes.new('teinte', 'FLOAT_COLOR', 'POINT').data.foreach_set('color', np.concatenate([col, np.ones((n, points, 1))], 2).reshape(-1).astype(np.float32))
        cu.materials.append(hair_material())
        self.hair = cu
        o = bpy.data.objects.new('poil', cu)
        bpy.context.collection.objects.link(o)
        self.objects = [self.ob, o]

    def show(self, ms, wind=0):
        """Place la pièce et chacun de ses poils à l'instant `ms` de l'appui, sous un vent de `wind` : -1 vers la gauche, 1 vers la droite."""
        p = PRESS[ms]
        me = self.ob.data
        me.vertices.foreach_set('co', press(self.rest, p).reshape(-1).astype(np.float32))
        me.update()
        root = press(self.pos, p)
        # Là où va la racine quand le pouf s'écrase ; le mouvement part du milieu et gagne les bords.
        way = (press(self.pos, p + 0.05) - press(self.pos, p - 0.05)) / 0.1
        late = np.clip(ms - 45 * np.hypot(self.pos[:, 0], self.pos[:, 2]), 0, END_MS).astype(int)
        lag = way * (DRAGS[self.stiff, late] * self.supple)[:, None] + np.array([0.62 * wind, 0, 0.11 * wind]) * (self.size * self.supple)[:, None]
        far = np.linalg.norm(lag, axis=1, keepdims=True)
        most = 0.85 * self.size[:, None]
        lag = lag / np.maximum(far, 1e-9) * most * np.tanh(far / most)
        # Un poil se couche, il ne raccourcit pas.
        tip = root + unit(unit(press(self.tip, p) - root) * self.size[:, None] + lag) * np.linalg.norm(self.tip - self.pos, axis=1, keepdims=True)
        mid = root + unit(press(self.mid, p) - root) * np.linalg.norm(self.mid - self.pos, axis=1, keepdims=True) + 0.22 * lag
        co = np.stack([(1 - t) ** 2 * root + 2 * t * (1 - t) * mid + t * t * tip for t in self.ts], axis=1)
        self.hair.points.foreach_set('position', co.reshape(-1).astype(np.float32))
        self.hair.update_tag()


def build():
    ring_ = Plush(lambda p: puff(np.abs(disc(p, 0.80)) - 0.25, -p[..., 1] - 0.30, 0.25, 0.30), CREAM, 204_000, 0.075)
    pad = Plush(lambda p: puff(disc(p, 0.86), -p[..., 1] - 0.32, 0.74, 0.50), GREEN, 204_000, 0.075)
    arrow = Plush(lambda p: puff(play(p), -p[..., 1] - dome(p) - 0.03, 0.17, 0.13), CREAM, 120_000, 0.050, step_=0.014, flat=0.35)
    # Le sol n'est pas dessiné : il ne garde que l'ombre.
    bpy.ops.mesh.primitive_plane_add(size=12, rotation=(math.pi / 2, 0, 0))
    ground = bpy.context.object
    ground.is_shadow_catcher = True
    bpy.context.view_layer.update()
    for o in [o for part in (ring_, pad, arrow) for o in part.objects] + [ground]:
        o.matrix_world = euler((-LEAN, 0, 0)) @ o.matrix_world
    return ring_, pad, arrow


def studio(size, samples):
    sc = scene(size, size, samples)
    sc.render.threads = int(os.environ.get('FILS', 4))
    sc.render.use_persistent_data = True
    sc.cycles.max_bounces = sc.cycles.transmission_bounces = 12
    sc.cycles_curves.shape = 'RIBBONS'
    return build()


def take(parts, path, size, samples, ms, wind, first):
    for part in parts:
        part.show(ms, wind)
    if first:
        shoot(path, size=size, samples=samples, tilt=TILT, window=(0, MIDDLE, WINDOW), bright=BRIGHT, ambient=AMBIENT)
    else:
        bpy.context.scene.render.filepath = path
        bpy.ops.render.render(write_still=True)
    print('IMAGE', os.path.basename(path), ms, 'ms, écrasé de', round(float(PRESS[ms]), 3), flush=True)


# ---- D'une image à l'autre ----

# Un filet tendu sur l'image, dont chaque nœud suit le point du pouf qui est dessous.
MESH = 32
# La force de l'ombre, et de combien les poils sont affûtés.
SHADE, SHARPEN = 0.70, 0.60


def spots(q):
    """Où tombent des points du pouf sur l'image, de 0 à 1, et leur profondeur : la plus grande est devant. Le même cadre que `shoot`."""
    a = math.radians(TILT)
    q = q @ np.array(euler((-LEAN, 0, 0)).to_3x3()).T - np.array([0, 0, MIDDLE])
    return np.column_stack([0.5 + q[:, 0] / WINDOW, 0.5 - (q[:, 1] * math.sin(a) + q[:, 2] * math.cos(a)) / WINDOW]), -q[:, 1] * math.cos(a) + q[:, 2] * math.sin(a)


def drift(rest, p, then):
    """De combien glisse chaque nœud du filet quand le pouf passe de l'écrasement `p` à `then`. Autour de lui, l'ombre suit, de moins en moins."""
    here, depth = spots(press(rest, p))
    move = spots(press(rest, then))[0] - here
    u, v = np.meshgrid(np.linspace(0, 1, MESH + 1), np.linspace(0, 1, MESH + 1))
    nodes = np.column_stack([u.ravel(), v.ravel()])
    tree = cKDTree(here)
    out = np.zeros((len(nodes), 2))
    far, near = tree.query(nodes)
    for k, close in enumerate(tree.query_ball_point(nodes, 0.018)):
        if close:
            close = np.array(close)
            front = close[depth[close] > depth[close].max() - 0.10]
            out[k] = move[front].mean(0)
        else:
            out[k] = move[near[k]] * math.exp(-max(far[k] - 0.03, 0) / 0.06)
    return gaussian_filter(out.reshape(MESH + 1, MESH + 1, 2), (0.6, 0.6, 0))


def breeze(source):
    """Vers où le vent couche chaque touffe, à gauche puis à droite : le glissement qui, autour de chaque nœud du filet, superpose le mieux l'image du repos et la sienne."""
    from PIL import Image
    calm, *blown = [np.asarray(Image.open(os.path.join(source, f'fleche_{k:02d}.png')).convert('RGBA')).astype(np.float32) for k in (0, len(MOMENTS), len(MOMENTS) + 1)]
    side = len(calm)
    wide = lambda part: int(part * side) | 1
    detail = lambda i: i[..., :3].mean(-1) - uniform_filter(i[..., :3].mean(-1), wide(0.057))
    at = np.round(np.linspace(0, side - 1, MESH + 1)).astype(int)
    inside = (calm[..., 3] > 250)[np.ix_(at, at)]
    out = []
    for wind, image in zip(WINDS, blown):
        slides = [(x, y) for x in range(-3, wide(0.017)) for y in range(-5, 6)]
        gaps = np.stack([uniform_filter(np.abs(shift(detail(calm), (y, x * wind), order=0) - detail(image)), wide(0.10))[np.ix_(at, at)] for x, y in slides])
        best = np.array(slides, float)[gaps.argmin(0)] * [wind, 1]
        # Une touffe suit ses voisines ; hors du pouf, rien ne bouge.
        best = np.dstack([median_filter(best[..., k], 5) for k in (0, 1)]) * inside[..., None]
        share = gaussian_filter(inside.astype(float), 1.5)[..., None]
        best = gaussian_filter(best, (1.5, 1.5, 0)) / np.maximum(share, 0.3)
        print('BRISE', wind, 'glisse en moyenne de', np.round(best[inside].mean(0), 1), 'pixels ; écart restant', round(float((gaps.min(0) / gaps[slides.index((0, 0))])[inside].mean()), 2))
        out.append(best / side)
    return out


def pack(source, res):
    """Range les images dans l'application, et écrit à côté le mouvement qui les relie."""
    from PIL import Image
    for k in range(len(FRAMES)):
        a = np.asarray(Image.open(os.path.join(source, f'fleche_{k:02d}.png')).convert('RGBA')).astype(np.float32) / 255
        # L'ombre, noire et transparente, est adoucie, et s'éteint avant le bord du cadre : coupée net, elle y dessinerait un carré.
        shade = 1 - step(0.02, 0.12, a[..., :3].max(-1))
        # Chaque poil est un peu détaché de ses voisins, comme on affûte une photo. Le vide et l'ombre ne comptent pas : ils cerneraient le pouf d'un trait clair.
        solid, blur = (a[..., 3] * (1 - shade))[..., None], len(a) * 0.0015
        around = gaussian_filter(a[..., :3] * solid, (blur, blur, 0)) / np.maximum(gaussian_filter(solid, (blur, blur, 0)), 1e-3)
        a[..., :3] = np.clip(a[..., :3] + SHARPEN * (a[..., :3] - around) * (solid > 0.02), 0, 1)
        x, y = np.meshgrid(np.linspace(0, 1, a.shape[1]), np.linspace(0, 1, a.shape[0]))
        edge = step(0.0, 0.11, np.minimum(np.minimum(x, 1 - x), np.minimum(y, 1 - y)))
        # Les images de la brise se posent sur celle du repos : elles n'ont pas d'ombre, il y en aurait deux.
        a[..., 3] *= 1 - shade * (1 - SHADE * edge * (k < len(MOMENTS)))
        Image.fromarray((a * 255 + 0.5).astype(np.uint8)).save(os.path.join(res, 'drawable-nodpi', f'plush_{k:02d}.webp'), quality=86, method=6)
    os.environ['POILS'] = '0.001'
    parts = studio(64, 1)
    rest = np.concatenate([part.rest[part.rest[:, 1] < -0.01] for part in parts])
    deep = PRESS[MOMENTS]
    n = len(MOMENTS)
    shorts = lambda a, k: struct.pack(f'>{np.size(a)}h', *np.clip(np.round(np.ravel(a) * k), -32767, 32767).astype(int))
    with open(os.path.join(res, 'raw', 'plush_motion.bin'), 'wb') as f:
        f.write(shorts([MESH, n, HELD_MS, END_MS], 1) + shorts(MOMENTS, 1) + shorts(PRESS[::10], 10_000))
        for k in range(n):
            f.write(shorts(drift(rest, deep[k], deep[(k + 1) % n]), 30_000) + shorts(drift(rest, deep[k], deep[k - 1]), 30_000))
        for field in breeze(source):
            f.write(shorts(field, 30_000))
    print('RANGÉ', len(FRAMES), 'images, aux instants', MOMENTS)


def main():
    what, out = sys.argv[1:3]
    if what == 'ranger':
        return pack(out, sys.argv[3])
    os.makedirs(out, exist_ok=True)
    size, samples = int(sys.argv[3]), int(sys.argv[4])
    if what == 'rendre':
        wanted = [(f'fleche_{k:02d}.png', *FRAMES[k]) for k in ([int(a) for a in sys.argv[5:]] or range(len(FRAMES)))]
    else:
        part, parts_ = [int(a) for a in sys.argv[6:8]] or (0, 1)
        wanted = [(f'apercu_{ms:04d}.png', ms, 0) for ms in range(0, END_MS, int(sys.argv[5]))][part::parts_]
    parts = studio(size, samples)
    for n, (name, ms, wind) in enumerate(wanted):
        take(parts, os.path.join(out, name), size, samples, ms, wind, n == 0)


if __name__ == '__main__':
    main()

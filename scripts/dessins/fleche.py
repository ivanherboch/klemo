"""La flèche verte de l'accueil : un pouf en peluche rempli d'eau, comme un matelas à eau.

Il n'y a qu'une image, au repos. L'eau se calcule dans l'application (`ui/WaterBed.kt`), qui déplace et rééclaire l'image (`ui/PlushArrow.kt`). Il lui faut
pour cela la forme du pouf : `res/raw/plush_shape.bin` dit, pour chaque nœud d'un filet tendu sur l'image, quel point du pouf on y voit et vers où il est tourné.

Il est posé dans la prairie de `decor.py`, à côté de Léo ou devant lui : il est vu sous l'angle de la pente et éclairé par le même soleil, et l'herbe passe devant son bord.
Vu de plus haut que le sol qui le porte, il aurait l'air de flotter devant le paysage.

Usage :
    fleche.py rendre image.png taille échantillons
    fleche.py ranger image.png dossier_res
"""
import os, struct, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from etabli import *
from mathutils import Matrix, Vector
from scipy.ndimage import gaussian_filter, gaussian_filter1d
from scipy.spatial import cKDTree
from decor import sun_light

# La pointe des poils, et leur racine plus soutenue : c'est elle qui donne de la profondeur au pelage.
CREAM, GREEN = ('EBD7B8', 'FFFCF4'), ('075D2B', '21994A')
# Le cadre des images, sa hauteur, et l'inclinaison de l'œil.
WINDOW, MIDDLE, TILT, BRIGHT, AMBIENT = 2.76, 0.24, 14, 1.34, 0.60
# Sous quel angle on voit le dessus du pouf, et le sol. La prairie est vue sous 25° à côté de Léo, et sous 35° devant lui. Le pouf se relève un peu plus : couché autant
# qu'elle, sa flèche ne se lirait pas. Cela ne se voit pas, c'est derrière lui qu'il est plus épais. Changer `SEEN` oblige à changer `VIEW` dans `WaterBed.kt`.
SEEN, SLOPE = 43, 30
LEAN, FLOOR = 90 + TILT - SEEN, 90 + TILT - SLOPE
# De combien il s'enfonce dans l'herbe.
SUNK = 0.10

# ---- Les formes, au repos : x à droite, z vers le haut du dessin, et -y en s'éloignant du sol ----

def disc(p, r):
    return np.hypot(p[..., 0], p[..., 2]) - r


def puff(d, h, big, thick):
    """Un coussin : le contour `d`, gonflé de `thick` de chaque côté, le bord arrondi sur `big`."""
    return np.hypot(np.maximum(d + big, 0), h * big / thick) - big


def play(p, k=0.80, r=0.13, x=-0.03, melt=0.10, tall=1.2, down=0.11):
    """La distance au triangle « jouer » : ses trois côtés fondent l'un dans l'autre. Un peu haut, parce que le pouf couché le raccourcit, et un peu bas sur le vert : son
    épaisseur, vue de biais, le fait paraître plus haut qu'il n'est."""
    p = p + np.array([0, 0, down])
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
    """Une pièce du pouf et ses poils."""
    def __init__(self, field, colors, count, length, step_=0.02, flat=0.45, clump=24, points=5):
        dark, pale = [np.array(srgb(c)[:3]) for c in colors]
        self.ob = clay(field, (-1.35, -1.15, -1.35), (1.35, 0.35, 1.35), matte(colors[1]), step=step_)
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
        tip = own + (ends[near] - own) * (0.40 + 0.36 * RNG.random(n))[:, None]
        mid = pos + 0.5 * (own - pos) + nor * size[:, None] * 0.10
        ts = np.linspace(0, 1, points)
        cu = bpy.data.hair_curves.new('poil')
        cu.add_curves([points] * n)
        # Plus fin qu'un pixel, un poil s'efface : tout le pelage paraît flou.
        cu.points.foreach_set('radius', np.tile(0.0045 + (0.0012 - 0.0045) * ts ** 1.6, n).astype(np.float32))
        tone = (0.85 + 0.20 * RNG.random(len(lead)))[near] * (0.85 + 0.20 * RNG.random(n))
        k = (ts ** 0.8)[None, :, None]
        col = np.clip((dark * (1 - k) + pale * k) * tone[:, None, None], 0, 0.97)
        cu.attributes.new('teinte', 'FLOAT_COLOR', 'POINT').data.foreach_set('color', np.concatenate([col, np.ones((n, points, 1))], 2).reshape(-1).astype(np.float32))
        cu.materials.append(hair_material())
        co = np.stack([(1 - t) ** 2 * pos + 2 * t * (1 - t) * mid + t * t * tip for t in ts], axis=1)
        cu.points.foreach_set('position', co.reshape(-1).astype(np.float32))
        o = bpy.data.objects.new('poil', cu)
        bpy.context.collection.objects.link(o)
        self.objects = [self.ob, o]


def build():
    ring_ = Plush(lambda p: puff(np.abs(disc(p, 0.80)) - 0.25, -p[..., 1] - 0.30, 0.25, 0.30), CREAM, 204_000, 0.075)
    pad = Plush(lambda p: puff(disc(p, 0.86), -p[..., 1] - 0.32, 0.74, 0.50), GREEN, 204_000, 0.075)
    arrow = Plush(lambda p: puff(play(p), -p[..., 1] - dome(p) - 0.03, 0.17, 0.13), CREAM, 120_000, 0.050, step_=0.014, flat=0.35)
    # Le sol n'est pas dessiné : il ne garde que l'ombre.
    bpy.ops.mesh.primitive_plane_add(size=12, rotation=(math.pi / 2, 0, 0))
    ground = bpy.context.object
    ground.is_shadow_catcher = True
    bpy.context.view_layer.update()
    for o in [o for part in (ring_, pad, arrow) for o in part.objects]:
        o.matrix_world = euler((-LEAN, 0, 0)) @ o.matrix_world
    # Il passe sous le bord de devant, puis s'en va derrière, à sa propre pente.
    ground.matrix_world = Matrix.Translation(euler((-LEAN, 0, 0)) @ Vector((0, -SUNK, -0.98))) @ euler((-FLOOR, 0, 0)) @ ground.matrix_world
    return ring_, pad, arrow


def daylight():
    """La lumière de la prairie, un peu plus vive (`lights`, dans `decor.py`) : le soleil derrière à droite, et la grande lumière douce devant à gauche."""
    sun_light((-0.70, -0.50, -0.95), 4.2, srgb('FFF1D0'), 0.25)
    sun_light((0.55, 0.95, -0.85), 2.4, srgb('FFF8EE'), 0.7)


def studio(size, samples):
    sc = scene(size, size, samples)
    sc.render.threads = int(os.environ.get('FILS', 4))
    sc.render.use_persistent_data = True
    sc.cycles.max_bounces = sc.cycles.transmission_bounces = 12
    sc.cycles_curves.shape = 'RIBBONS'
    return build()


# ---- La forme, pour l'application ----

# Le nombre de cases du filet, de chaque côté.
MESH = 48
# La force de l'ombre, celle qui reste au pied de l'herbe et à sa pointe, et de combien les poils sont affûtés.
SHADE, ROOT, TIP, SHARPEN = 0.85, 0.34, 0.04, 0.60


def turned(q):
    """Un point ou une direction du pouf, dans le repère de l'image : vers la droite, vers le haut, vers nous."""
    a = math.radians(TILT)
    q = q @ np.array(euler((-LEAN, 0, 0)).to_3x3()).T
    return np.column_stack([q[:, 0], q[:, 1] * math.sin(a) + q[:, 2] * math.cos(a), -q[:, 1] * math.cos(a) + q[:, 2] * math.sin(a)])


def shape(parts):
    """Pour chaque nœud du filet : où est le point du pouf qu'on y voit (à droite, vers le haut du dessin, hauteur), vers où il est tourné, et de combien il suit l'eau.

    La flèche blanche est cousue sur le dessus : elle suit la toile qui est sous elle. Autour du pouf, l'ombre suit le bord, de moins en moins.
    """
    pos, nor = [], []
    for part in parts:
        v, t = arrays(part.ob)
        face = np.cross(v[t[:, 1]] - v[t[:, 0]], v[t[:, 2]] - v[t[:, 0]])
        n = np.zeros_like(v)
        for c in range(3):
            np.add.at(n, t[:, c], face)
        n = unit(n)
        pos.append(v), nor.append(n if (n * unit(v - v.mean(0))).sum(1).mean() > 0 else -n)
    pos, nor = np.concatenate(pos).astype(float), np.concatenate(nor).astype(float)
    seen = turned(nor)[:, 2] > 0.02
    pos, nor = pos[seen], nor[seen]
    at = turned(pos)
    here, depth = np.column_stack([0.5 + at[:, 0] / WINDOW, 0.5 - (at[:, 1] - MIDDLE * math.cos(math.radians(TILT))) / WINDOW]), at[:, 2]
    u, v = np.meshgrid(np.linspace(0, 1, MESH + 1), np.linspace(0, 1, MESH + 1))
    nodes = np.column_stack([u.ravel(), v.ravel()])
    tree = cKDTree(here)
    far, near = tree.query(nodes)
    out = np.zeros((len(nodes), 7))
    for k, close in enumerate(tree.query_ball_point(nodes, 0.014)):
        front = near[k:k + 1]
        if close:
            close = np.array(close)
            front = close[depth[close] > depth[close].max() - 0.10]
        x, y, z = pos[front].mean(0)
        n = unit(nor[front].mean(0))
        # Posé dans l'herbe, le bas du pouf ne bouge pas. Autour, l'image s'étire sur une bonne largeur : sinon le bord, en gonflant, passerait par-dessus elle.
        out[k] = [x, z, -y, n[0], n[2], -n[1], step(0.0, 0.42, -y) * math.exp(-max(far[k] - 0.02, 0) / 0.16)]
    out = out.reshape(MESH + 1, MESH + 1, 7)
    # Une toile gonflée est lisse : suivre chaque pli entre la flèche, le vert et le bord replierait l'image sur elle-même.
    for what, width in ((slice(0, 3), 2), (slice(3, 6), 6), (slice(6, 7), 3)):
        out[..., what] = gaussian_filter(out[..., what], (width, width, 0))
    return out.reshape(-1, 7)


def grass(solid, count=900, tall=0.075):
    """Les brins d'herbe qui passent devant le bas du pouf : pour chaque point de l'image, ce qu'ils en cachent, et sa hauteur depuis leur pied, de 0 à 1.

    Ils ne sont pas peints : ils découpent le pouf, et c'est l'herbe du paysage qui paraît entre eux, verte, jaune ou enneigée.
    """
    from PIL import Image, ImageDraw
    n, fine = len(solid), 4
    seen = solid > 0.5
    columns = np.where(seen.any(0))[0]
    foot = gaussian_filter1d(np.array([np.where(seen[:, c])[0].max() for c in columns]).astype(float), n * 0.01)
    rng = np.random.default_rng(3)
    page = Image.new('L', (n * fine, n * fine))
    draw = ImageDraw.Draw(page)
    for x in rng.uniform(columns[0] + 0.02 * n, columns[-1] - 0.02 * n, count):
        y = np.interp(x, columns, foot)
        # Sur les côtés, le bord remonte et s'éloigne de l'herbe de devant.
        h = tall * n * rng.uniform(0.45, 1.25) * (0.8 + 0.3 * np.sin(41 * x / n) * np.sin(17 * x / n + 1)) * step(0, 1, 1 - (foot.max() - y) / (0.30 * n))
        if h < 0.008 * n:
            continue
        t = np.linspace(0, 1, 8)
        middle = x + rng.normal(0, 0.35) * h * t + rng.normal(0, 0.25) * h * t ** 2
        half = n * rng.uniform(0.0040, 0.0075) * (1 - t ** 1.6)
        down = y + 0.012 * n - h * t
        draw.polygon([(fine * a, fine * b) for a, b in list(zip(middle - half, down)) + list(zip(middle + half, down))[::-1]], fill=255)
    hidden = np.asarray(page.resize((n, n), Image.BOX)).astype(np.float32) / 255
    line = np.interp(np.arange(n), columns, foot)[None, :]
    return hidden * (solid > 0.02), np.clip((line - np.arange(n)[:, None]) / (tall * n), 0, 1)


def pack(source, res):
    """Range l'image dans l'application, et écrit à côté la forme du pouf."""
    from PIL import Image
    a = np.asarray(Image.open(source).convert('RGBA')).astype(np.float32) / 255
    # L'ombre, noire et transparente, est adoucie, et s'éteint avant le bord du cadre : coupée net, elle y dessinerait un carré.
    shade = 1 - step(0.02, 0.12, a[..., :3].max(-1))
    # Chaque poil est un peu détaché de ses voisins, comme on affûte une photo. Le vide et l'ombre ne comptent pas : ils cerneraient le pouf d'un trait clair.
    solid, blur = (a[..., 3] * (1 - shade))[..., None], len(a) * 0.0015
    around = gaussian_filter(a[..., :3] * solid, (blur, blur, 0)) / np.maximum(gaussian_filter(solid, (blur, blur, 0)), 1e-3)
    a[..., :3] = np.clip(a[..., :3] + SHARPEN * (a[..., :3] - around) * (solid > 0.02), 0, 1)
    x, y = np.meshgrid(np.linspace(0, 1, a.shape[1]), np.linspace(0, 1, a.shape[0]))
    edge = step(0.0, 0.11, np.minimum(np.minimum(x, 1 - x), np.minimum(y, 1 - y)))
    a[..., 3] *= 1 - shade * (1 - SHADE * edge)
    # Entre les brins, il reste un peu d'ombre à leur pied.
    hidden, up = grass(solid[..., 0])
    kept = a[..., 3] * (1 - hidden)
    alpha = kept + hidden * (ROOT * (1 - up) + TIP * up)
    a[..., :3] *= (kept / np.maximum(alpha, 1e-4))[..., None]
    a[..., 3] = alpha
    Image.fromarray((a * 255 + 0.5).astype(np.uint8)).save(os.path.join(res, 'drawable-nodpi', 'plush.webp'), quality=90, method=6)
    os.environ['POILS'] = '0.001'
    nodes = shape(studio(64, 1)[:2])
    with open(os.path.join(res, 'raw', 'plush_shape.bin'), 'wb') as f:
        f.write(struct.pack('>h', MESH) + np.clip(np.round(nodes * 10_000), -32767, 32767).astype('>i2').tobytes())
    print('RANGÉ', nodes.shape, 'de', nodes.min(0).round(2), 'à', nodes.max(0).round(2))


def main():
    what, picture = sys.argv[1:3]
    if what == 'ranger':
        return pack(picture, sys.argv[3])
    size, samples = int(sys.argv[3]), int(sys.argv[4])
    studio(size, samples)
    shoot(picture, size=size, samples=samples, tilt=TILT, window=(0, MIDDLE, WINDOW), bright=BRIGHT, ambient=AMBIENT, daylight=daylight)


if __name__ == '__main__':
    main()

"""La flèche verte de l'accueil : un bouton en peluche, rendu image par image pour que son pelage bouge pour de vrai.

L'image 0 est au repos ; les suivantes, aux instants PUSH_MS, forment l'appui : le coussin s'enfonce, ses poils se couchent, puis il remonte et ils se redressent avec un
temps de retard. L'application les enchaîne en fondu et ajoute la brise elle-même (`ui/PlushArrow.kt`), où les mêmes instants et le même ressort sont recopiés.

Usage : fleche.py dossier taille échantillons [numéros d'images…], puis fleche.py ranger dossier dossier_des_images
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from etabli import *

CREAM, CREAM_UNDER, GREEN_FUR, GREEN_UNDER = 'FFFEFA', 'FFF8EA', '46D273', '35B264'
WINDOW, LEAN = 2.44, 24

# ---- Le mouvement ----

# Les instants de l'appui, en millisecondes : serrés quand le poil fouette, plus larges quand il se calme.
PUSH_MS = [60, 120, 180, 250, 340, 375, 410, 450, 510, 580, 660, 760]
RELEASED_MS, END_MS = 330, 1_000


def presses(ms):
    """De combien le coussin est enfoncé à chaque milliseconde : il descend sous un doigt invisible, puis remonte comme un ressort."""
    down, wave, damping = 200, 2 * math.pi * 3.0, 0.40
    t = np.arange(ms) / 1000
    ease = np.clip(t * 1000 / down, 0, 1)
    p = ease * ease * (3 - 2 * ease)
    s = np.clip(t - RELEASED_MS / 1000, 0, None)
    free = wave * math.sqrt(1 - damping ** 2)
    back = np.exp(-damping * wave * s) * (np.cos(free * s) + damping * wave / free * np.sin(free * s))
    # Le ressort s'éteint tout à fait à la fin : la suite recommence sans à-coup.
    calm = 1 - step(END_MS / 1000 - 0.25, END_MS / 1000, t)
    return np.where(t * 1000 < RELEASED_MS, p, back * calm)


def lag(p, hertz, damping=0.20):
    """Les poils suivent avec retard : leur pointe reste en arrière quand le coussin part, puis dépasse quand il s'arrête. De -1 (couchés) à 1 (dressés)."""
    push = np.gradient(np.gradient(p, 1e-3), 1e-3)
    push = np.convolve(push, np.ones(25) / 25, 'same')
    w = 2 * math.pi * hertz
    q, v, out = 0.0, 0.0, []
    for a in push:
        v += (0.011 * w * a * 0.5 - w * w * q - 2 * damping * w * v) * 1e-3
        q += v * 1e-3
        out.append(q)
    out = np.array(out)
    return out * (1 - step(END_MS - 220, END_MS, np.arange(len(p))))


PRESS = presses(END_MS + 1)
# Des poils plus ou moins raides, qui ne se balancent pas tous ensemble.
STIFF = np.linspace(3.4, 5.4, 9)
SWINGS = np.stack([lag(PRESS, h) for h in STIFF])
SWINGS /= np.abs(SWINGS).max()


# ---- Les formes, au repos ----

def disc(p, r):
    return np.hypot(p[..., 0], p[..., 2]) - r


def puff(d, y, big, thick):
    """Un coussin : le contour `d`, gonflé de `thick` de chaque côté, le bord arrondi sur `big`."""
    return np.hypot(np.maximum(d + big, 0), y * big / thick) - big


def play(p, k=0.92, r=0.12, x=-0.02, melt=0.10):
    """La distance au triangle « jouer » : ses trois côtés fondent l'un dans l'autre, il se gonfle donc sans arête."""
    pts = np.array([(-0.30, 0.43), (0.45, 0.0), (-0.30, -0.43)]) * k + np.array([x, 0])
    total = 0
    for a, b in zip(pts, np.roll(pts, -1, 0)):
        e = b - a
        n = np.array([-e[1], e[0]]) / np.linalg.norm(e)
        total = total + np.exp(np.clip(((p[..., 0] - a[0]) * n[0] + (p[..., 2] - a[1]) * n[1] - r) / melt, -40, 40))
    return melt * np.log(total)


def sink(v, p):
    """Le coussin et sa flèche s'enfoncent dans leur collier, le milieu plus que les bords."""
    r2 = (v[:, 0] ** 2 + v[:, 2] ** 2) / 0.84 ** 2
    out = v.copy()
    out[:, 1] += 0.31 * p * (1 - 0.40 * np.clip(r2, 0, 1))
    out[:, [0, 2]] *= 1 + 0.025 * p
    return out


def swell(v, p):
    """Le collier se gonfle un peu quand le coussin le pousse."""
    r = np.hypot(v[:, 0], v[:, 2])
    out = v.copy()
    out[:, [0, 2]] *= ((0.86 + (r - 0.86) * (1 + 0.10 * p)) * (1 + 0.012 * p) / np.maximum(r, 1e-6))[:, None]
    out[:, 1] *= 1 + 0.10 * p
    return out


def outward(p):
    return np.column_stack([p[:, 0] * 0.9, np.full(len(p), -0.1), p[:, 2] * 0.9 - 0.12])


def downward(p):
    return np.column_stack([p[:, 0] * 0.3, np.full(len(p), -0.2), p[:, 2] * 0.2 - 0.5])


# ---- Le pelage ----

class Plush:
    """Un coussin et ses poils. Les racines et le caractère de chaque poil sont tirés une fois : d'une image à l'autre, ce sont les mêmes."""
    def __init__(self, field, color, under, count, length, comb, bend, step_=0.018, supple=1.0, points=5):
        self.ob = clay(field, (-1.35, -1.0, -1.35), (1.35, 0.5, 1.35), matte(under), step=step_)
        self.rest = arrays(self.ob)[0].astype(np.float64)
        self.move, self.points, self.supple = bend, points, supple
        pos, nor = scatter(self.ob, count)
        if (nor * unit(pos - pos.mean(0))).sum(1).mean() < 0:
            nor = -nor
        self.pos, self.nor = pos.astype(np.float64), nor
        self.size = length * (0.75 + 0.5 * RNG.random(count))
        self.wild = RNG.normal(0, 0.30, (count, 3))
        self.mood = RNG.random(count)
        flow = comb(self.pos)
        self.flow = flow - (flow * nor).sum(1, keepdims=True) * nor
        cu = bpy.data.hair_curves.new('poil')
        cu.add_curves([points] * count)
        ts = np.linspace(0, 1, points)
        cu.points.foreach_set('radius', np.tile(0.0058 + (0.0016 - 0.0058) * ts ** 1.4, count).astype(np.float32))
        at = cu.attributes.new('teinte', 'FLOAT_COLOR', 'CURVE')
        col = np.clip(np.array(srgb(color)[:3]) * (0.9 + 0.2 * RNG.random((count, 1))), 0, 1)
        at.data.foreach_set('color', np.column_stack([col, np.ones(count)]).reshape(-1).astype(np.float32))
        m = bpy.data.materials.get('poil') or material('poil', rough=0.8, sheen=0.5, attribute='teinte', spec=0.2)
        cu.materials.append(m)
        self.hair = cu
        o = bpy.data.objects.new('poil', cu)
        bpy.context.collection.objects.link(o)
        self.objects = [self.ob, o]

    def show(self, ms):
        """Place le coussin et chaque poil, à l'instant `ms` de l'appui."""
        me = self.ob.data
        me.vertices.foreach_set('co', self.move(self.rest, PRESS[ms]).reshape(-1).astype(np.float32))
        me.update()
        x, z = self.pos[:, 0], self.pos[:, 2]
        # Le mouvement part du milieu et gagne les bords.
        late = np.clip(ms - 70 * np.hypot(x, z) - 25 * self.mood, 0, END_MS).astype(int)
        swing = SWINGS[(self.mood * 8.999).astype(int), late] * self.supple
        flow = unit(self.flow)
        stand = np.clip(0.56 + 0.42 * swing, 0.06, 0.97)[:, None]
        start = unit(self.nor * stand + flow * (1 - stand) + self.wild * (0.55 + 0.45 * stand))
        root = self.move(self.pos, PRESS[ms])
        co = np.stack([root + self.size[:, None] * (start * t + flow * 0.5 * (1 - stand) * t * t - np.array([0, 0, 0.10]) * t * t) for t in np.linspace(0, 1, self.points)], axis=1)
        self.hair.points.foreach_set('position', co.reshape(-1).astype(np.float32))
        self.hair.update_tag()


def build():
    ring_ = Plush(lambda p: puff(np.abs(disc(p, 0.86)) - 0.18, p[..., 1], 0.18, 0.27), CREAM, CREAM_UNDER, 110_000, 0.062, outward, swell, supple=0.8)
    pad = Plush(lambda p: puff(disc(p, 0.84), p[..., 1] + 0.06, 0.80, 0.52), GREEN_FUR, GREEN_UNDER, 140_000, 0.070, outward, sink)
    arrow = Plush(lambda p: puff(play(p), p[..., 1] + 0.50, 0.34, 0.26), CREAM, CREAM_UNDER, 70_000, 0.046, downward, sink, step_=0.014, supple=0.8)
    turn = euler((-LEAN, 0, 0))
    for part in (ring_, pad, arrow):
        for o in part.objects:
            o.matrix_world = turn @ o.matrix_world
    return ring_, pad, arrow


FRAMES = [0] + PUSH_MS


def pack(source, out):
    """Range les images dans l'application, `plush_00.webp` et suivantes. Les poils crème sont éclaircis : entre eux, l'ombre les fait paraître gris de loin."""
    from PIL import Image
    for k in range(len(FRAMES)):
        a = np.asarray(Image.open(os.path.join(source, f'fleche_{k:02d}.png')).convert('RGBA')).astype(np.float32) / 255
        rgb = a[..., :3]
        pale = 1 - np.clip((rgb.max(-1) - rgb.min(-1)) / np.maximum(rgb.max(-1), 1e-3) / 0.35, 0, 1)
        light = (1 - (1 - rgb) ** 1.6) * np.array([1.0, 0.992, 0.965], np.float32)
        a = np.dstack([rgb + (light - rgb) * pale[..., None], a[..., 3:]])
        Image.fromarray((np.clip(a, 0, 1) * 255 + 0.5).astype(np.uint8)).save(os.path.join(out, f'plush_{k:02d}.webp'), quality=84, method=4)


def main():
    if sys.argv[1] == 'ranger':
        return pack(*sys.argv[2:4])
    out, size, samples, wanted = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), [int(a) for a in sys.argv[4:]] or range(len(FRAMES))
    os.makedirs(out, exist_ok=True)
    sc = scene(size, size, samples)
    sc.render.threads = int(os.environ.get('FILS', 4))
    sc.render.use_persistent_data = True
    parts = build()
    ready = False
    for k in wanted:
        ms = FRAMES[k]
        for part in parts:
            part.show(ms)
        path = os.path.join(out, f'fleche_{k:02d}.png')
        if ready:
            sc.render.filepath = path
            bpy.ops.render.render(write_still=True)
        else:
            shoot(path, size=size, samples=samples, tilt=14, window=(0, 0, WINDOW), bright=1.28)
            ready = True
        print('IMAGE', k, 'appui', round(float(PRESS[ms]), 3), flush=True)


if __name__ == '__main__':
    main()

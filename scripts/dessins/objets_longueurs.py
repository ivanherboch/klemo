"""De quoi comparer des longueurs : l'écharpe et la chenille, dans les quatre couleurs de l'application (`Hue`), que `FaceArt.kt` met à la bonne longueur."""
from objets import *

HUES = {'red': 'E64A3F', 'blue': '2F6BE0', 'yellow': 'FFC633', 'green': '33AB6D'}
FEET = '7A4A33'


def scarf(tint):
    """Une longue écharpe tricotée, dix fois plus longue que large, avec ses rayures et ses franges. L'application n'en montre que le bas."""
    r = bpy.context.scene.render
    # On ne calcule que la bande où elle se trouve.
    r.use_border, r.use_crop_to_border = True, True
    r.border_min_x, r.border_max_x, r.border_min_y, r.border_max_y = 0.445, 0.555, 0, 1
    N, M, foot = 8, 8.6, -4.32
    wool, white = tint, 'FFF8EC'

    def stitch(x, z):
        # Des mailles en V, par colonnes.
        u = (x + 0.5) * N
        lean = np.abs(u % 1 - 0.5) * 2
        return u % 1, z * M + 0.62 * lean

    def field(p):
        col, row = stitch(p[..., 0], p[..., 2])
        loop = np.sqrt(np.clip(np.abs(np.sin(math.pi * row)), 0, 1)) * np.sqrt(np.clip(1 - (np.abs(np.abs(col - 0.5) - 0.25) / 0.27) ** 2, 0, 1))
        q = np.stack([np.abs(p[..., 0]) - 0.485, np.abs(p[..., 1]) - 0.05, foot - p[..., 2]], -1) + 0.045
        d = np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - 0.045
        return (d - 0.055 * loop) * 0.75

    def color(v):
        _, row = stitch(v[:, 0], v[:, 2])
        k = np.floor(row) % 9
        c = np.where(((k >= 3) & (k <= 4) | (k == 6))[:, None], flatly(white, len(v)), flatly(wool, len(v)))
        # Le creux des mailles est plus sombre.
        return mix(c, '20305A', step(0.02, -0.055, -v[:, 1] - 0.095) * 0.30)
    clay(field, (-0.58, -0.16, -4.45), (0.58, 0.16, 5.05), step=0.0125, tint=color, rough=0.95, coat=0, sheen=0.4)
    rng = np.random.default_rng(2)
    for i in range(8):
        x = -0.43 + 0.123 * i
        m = matte(white if i % 2 else wool, sheen=0.4)
        orb((x, -0.06, foot + 0.01), (0.056, 0.06, 0.062), m, n=20)
        for k in (-1, 0, 1):
            end = x + 0.032 * k + rng.uniform(-0.012, 0.012)
            pipe([(x, -0.05, foot), (x + 0.026 * k, -0.07 + 0.02 * abs(k), foot - 0.28), (end, -0.05, -4.985 + 0.02 * rng.uniform(0, 1))], [0.030, 0.034, 0.022], m, n=16)


def ring_of(tint):
    """Un anneau de la chenille, ses deux petites pattes sur les côtés."""
    for s in (-1, 1):
        orb((0.485 * s, -0.05, -0.10), (0.115, 0.10, 0.095), paint_mat(FEET, rough=0.35))
    orb((0, 0, 0), (0.50, 0.46, 0.43), paint_mat(tint, rough=0.3))


def head_of(tint):
    """La tête, de face : de grands yeux, un sourire, deux antennes."""
    orb((0, 0, 0), (0.60, 0.55, 0.57), paint_mat(tint, rough=0.3))
    eyes((0, -0.485, 0.09), 0.46, 0.115)
    for s in (-1, 1):
        orb((0.40 * s, -0.41, -0.11), (0.095, 0.04, 0.065), matte('FF9E8A'), rot=(0, 0, 38 * s))
        pipe([(0.17 * s, 0, 0.50), (0.22 * s, 0, 0.72), (0.36 * s, 0, 0.88)], 0.040, matte(FEET), n=16)
        orb((0.37 * s, 0, 0.90), 0.105, paint_mat('FFC633' if tint != HUES['yellow'] else 'E64A3F'))
    pipe([(0.17 * math.sin(t), -0.565 + 0.05 * abs(math.sin(t)), -0.07 - 0.13 * math.cos(t)) for t in np.linspace(-1.25, 1.25, 14)], 0.026, matte('2B2430'), n=26)


def series():
    views = {'scarf': (scarf, (0, 0, 10.0)), 'ring': (ring_of, (0, -0.02, 1.26)), 'head': (head_of, (0, 0.22, 1.72))}
    for hue, tint in {**HUES, 'cream': 'FFE6B0'}.items():
        for name, (make, window) in views.items():
            if hue != 'cream' or name == 'ring':
                def one(make=make, tint=tint):
                    make(tint)
                one.__name__ = f'longueur_{name}_{hue}'
                drawing(tilt=0, floor=False, margin=0, window=window)(one)


series()

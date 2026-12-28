"""Les six émotions : le même visage rond, dont seuls les yeux, les sourcils et la bouche changent. Trois d'entre elles se voient aussi sur le visage d'une petite fille."""
from objets import *

INKY = '22304F'


def on(x, y, lift=0.0):
    """Le point du visage qui se voit en (x, y), en parts de l'image, de face."""
    X, Z = (x - 0.5) / 0.44, (0.485 - y) / 0.44
    return X, -0.80 * math.sqrt(max(0.02, 1 - X * X - Z * Z)) - lift, Z


def stroke(points, w, color=INKY, lift=0.0, n=26):
    """Un trait bombé qui épouse le visage, le long d'une courbe passant par `points`."""
    p = np.array(points, float)
    t = np.linspace(0, 1, len(p))
    fit = np.polyfit(t, p, min(3, len(p) - 1))
    path = [on(*(np.polyval(fit[:, i], s) for i in (0, 1)), lift) for s in np.linspace(0, 1, n)]
    pipe(path, w / 0.44 / 2, paint_mat(color, rough=0.25), n=n)


def oval(x, y, w, h, color, lift=0.0, deep=0.05, rough=0.2):
    """Un bouton ovale posé sur le visage, tourné comme lui."""
    c = np.array(on(x, y, lift))
    out = c / np.array([1, 0.64, 1])
    out /= np.linalg.norm(out)
    with placed(tuple(c), rot=(math.degrees(math.asin(-out[2])), 0, math.degrees(math.atan2(out[0], -out[1])))):
        orb((0, 0, 0), (w / 0.88, deep, h / 0.88), paint_mat(color, rough=rough), n=40)


def head(skin='FFCB3D', cheeks='FF9A5C'):
    """Le visage rond. Il ne change de couleur que là où l'on en change en vrai : on devient rouge de colère, vert de dégoût."""
    clay(lambda p: ellipsoid(p, (0, 0, 0), (1, 0.8, 1)), (-1.1, -0.9, -1.1), (1.1, 0.9, 1.1), paint_mat(skin, rough=0.35, coat=0.5), step=0.03)
    for x in (0.2, 0.8):
        oval(x, 0.585, 0.14, 0.09, cheeks, deep=0.02, rough=0.6)


def girl(skin=SKIN, cheeks='FF9E9E'):
    """La petite fille : le même visage, avec un nez, des oreilles et deux macarons."""
    clay(lambda p: ellipsoid(p, (0, 0, 0), (1, 0.8, 1)), (-1.1, -0.9, -1.1), (1.1, 0.9, 1.1), paint_mat(skin, rough=0.5, coat=0.1, sss=0.12), step=0.03)
    for x in (0.23, 0.77):
        oval(x, 0.60, 0.13, 0.085, cheeks, deep=0.02, rough=0.6)
    oval(0.5, 0.535, 0.062, 0.05, SKIN_DARK, deep=0.06, rough=0.5)

    for k in (-1, 1):
        orb((0.99 * k, 0.02, -0.06), (0.13, 0.10, 0.17), paint_mat(skin, rough=0.5, coat=0.1, sss=0.12))

    def hair(p):
        shell = ellipsoid(p, (0, 0.05, 0.05), (1.09, 0.95, 1.10))
        shell = carve(shell, ellipsoid(p, (0, -1.0, -0.36), (1.07, 1.04, 1.22)), 0.05)
        # Rien sous les oreilles : le menton reste dégagé.
        shell = carve(shell, p[..., 2] - 0.06, 0.06)
        return shell + 0.008 * np.sin(p[..., 0] * 20)
    clay(hair, (-1.25, -1.15, -0.2), (1.25, 1.15, 1.30), matte('6B4226'), step=0.025)
    for k in (-1, 1):
        orb((0.80 * k, 0.10, 1.10), (0.36, 0.34, 0.34), matte('6B4226'))
        ring((0.64 * k, 0.09, 0.88), 0.24, 0.07, paint_mat('F0506E', rough=0.4), axis=(0.6 * k, 0, 0.8))

def eyes(w=0.1, h=0.14, white=False, y=0.42):
    for x in (0.34, 0.66):
        if white:
            oval(x, y - 0.01, 0.225, 0.235, 'FFFFFF', deep=0.05)
        oval(x, y, w, h, INKY, lift=0.05 if white else 0.0, deep=0.05)
        oval(x + 0.018, y - 0.032, 0.036, 0.036, 'FFFFFF', lift=0.10 if white else 0.05, deep=0.02)


def tear(x, y, k):
    """Une grosse larme : ronde en bas, pointue en haut."""
    X, Y, Z = on(x, y, 0.05)
    low, top = (X, Y, Z), (X, Y + 0.05, Z + 0.32 * k)
    clay(lambda p: union(round_cone(p, low, top, 0.118 * k, 0.012), ellipsoid(p, low, (0.13 * k, 0.09, 0.13 * k)), 0.06), (X - 0.25, Y - 0.2, Z - 0.25), (X + 0.25, Y + 0.25, Z + 0.45), paint_mat('3F9FF0', rough=0.08, coat=1.0), step=0.016)
    orb((X - 0.035 * k, Y - 0.105, Z + 0.03 * k), (0.022 * k, 0.012, 0.035 * k), paint_mat('FFFFFF'), n=16)


def mouth_shape(points, color, lift, deep=0.05):
    """Une bouche pleine : le contour, en parts de l'image, posé sur le visage."""
    p = np.array(points, float)
    X, Z = (p[:, 0] - 0.5) / 0.44, (0.485 - p[:, 1]) / 0.44
    mid = np.array(on(p[:, 0].mean(), p[:, 1].mean(), lift))
    slope = math.degrees(math.atan2(-mid[2] * 0.64, math.sqrt(max(0.05, 1 - mid[2] ** 2)) * 0.8))
    with placed((mid[0], mid[1], mid[2]), rot=(slope, 0, 0)):
        flat([(a - mid[0], (b - mid[2]) / math.cos(math.radians(slope))) for a, b in zip(X, Z)], deep, paint_mat(color, rough=0.35), r=0.012)


@drawing(tilt=3, margin=0.04)
def mood_joy():
    """Joyeux : les yeux rient, la bouche est grande ouverte."""
    head(), joyful()


def joyful():
    for x in (0.34, 0.66):
        stroke([(x - 0.08, 0.44), (x, 0.355), (x + 0.08, 0.44)], 0.05)
    t = np.linspace(0, math.pi, 30)
    lip = [(0.5 - 0.225 * math.cos(a), 0.585 + 0.235 * math.sin(a) ** 0.8) for a in t] + [(x, 0.585 + 0.022 * (1 - ((x - 0.5) / 0.225) ** 2)) for x in np.linspace(0.72, 0.28, 12)]
    mouth_shape(lip, '5B2333', 0.0, 0.09)
    mouth_shape([(0.5 + 0.12 * math.cos(a), 0.765 + 0.05 * math.sin(a)) for a in np.linspace(0, 6.283, 30)[:-1]], 'F2706F', 0.03, 0.09)
    mouth_shape([(0.31, 0.60), (0.40, 0.618), (0.5, 0.624), (0.60, 0.618), (0.69, 0.60), (0.675, 0.645), (0.5, 0.665), (0.325, 0.645)], 'FFFFFF', 0.03, 0.09)


@drawing(tilt=3, margin=0.04)
def mood_sadness():
    """Triste : les sourcils et la bouche tombent, une larme coule."""
    head(), sorrowful()


def sorrowful(high=0.0):
    eyes()
    for s in (-1, 1):
        stroke([(0.5 + s * (0.28 - high), 0.325 + high * 0.3), (0.5 + s * (0.19 - high * 0.5), 0.27 + high * 0.5), (0.5 + s * 0.09, 0.235 + high * 0.5)], 0.042)
    stroke([(0.36, 0.755), (0.5, 0.665), (0.64, 0.755)], 0.05)
    tear(0.27, 0.62, 1.0)


@drawing(tilt=3, margin=0.04)
def mood_anger():
    """En colère : les sourcils se froncent, la bouche se serre. Il en devient tout rouge."""
    head('F07B5F', 'D9543F'), furious()


def furious(out=0.31):
    """[out] : jusqu'où vont les sourcils, à partir du milieu. Sous une frange, ils s'arrêtent avant les cheveux."""
    eyes(0.1, 0.125, y=0.435)
    k = (out - 0.07) / 0.24
    for s in (-1, 1):
        stroke([(0.5 + s * out, 0.365 - 0.12 * k), (0.5 + s * (0.07 + 0.12 * k), 0.365 - 0.065 * k), (0.5 + s * 0.07, 0.365)], 0.07, lift=0.03)
    stroke([(0.34, 0.75), (0.5, 0.675), (0.66, 0.75)], 0.058)


@drawing(tilt=3, margin=0.04)
def mood_fear():
    """Il a peur : tout pâle, les sourcils qui se serrent, un petit « oh ! », et les mains sur les joues. Ni dents, ni larme : un enfant de trois ans doit pouvoir le regarder."""
    head('FFE29A', 'F9B98A'), eyes(0.075, 0.085, white=True, y=0.44)
    stroke([(0.19, 0.285), (0.30, 0.235), (0.43, 0.165)], 0.040), stroke([(0.81, 0.285), (0.70, 0.235), (0.57, 0.165)], 0.040)
    oval(0.5, 0.735, 0.125, 0.165, INKY, deep=0.045)
    oval(0.5, 0.739, 0.092, 0.130, '7A2C3E', lift=0.03, deep=0.03)
    skin = paint_mat('FFD775', rough=0.4, coat=0.4)
    for s in (-1, 1):
        # Une main ronde, les doigts vers les yeux.
        orb((0.70 * s, -0.70, -0.62), (0.21, 0.13, 0.20), skin)
        for k, (dx, dz, tilt) in enumerate(((-0.13, 0.13, -20), (-0.02, 0.19, -4), (0.09, 0.15, 12))):
            a = math.radians(tilt)
            x, z = 0.70 + dx, -0.62 + dz
            pipe([(x * s, -0.76, z - 0.06), ((x + 0.13 * math.sin(a)) * s, -0.74, z + 0.13 * math.cos(a))], 0.062, skin, n=10)


@drawing(tilt=3, margin=0.04)
def mood_surprise():
    """Surpris : les sourcils se lèvent, la bouche fait un rond."""
    head(), eyes(0.095, 0.105, white=True)
    for x in (0.33, 0.67):
        stroke([(x - 0.095, 0.225), (x, 0.145), (x + 0.095, 0.225)], 0.040)
    oval(0.5, 0.725, 0.185, 0.21, INKY, deep=0.045)
    oval(0.5, 0.728, 0.145, 0.17, '7A2C3E', lift=0.03, deep=0.03)


@drawing(tilt=3, margin=0.04)
def mood_disgust():
    """Dégoûté : il plisse les yeux et le nez, et tire la langue, qui sort par-dessous la lèvre. Il en devient tout vert."""
    head('A3BF62', '88A548')
    for s in (-1, 1):
        stroke([(0.5 + s * 0.24, 0.40), (0.5 + s * 0.16, 0.445), (0.5 + s * 0.075, 0.43)], 0.05)
        stroke([(0.5 + s * 0.28, 0.285), (0.5 + s * 0.18, 0.305), (0.5 + s * 0.07, 0.365)], 0.046, lift=0.02)
        stroke([(0.5 + s * 0.028, 0.47), (0.5 + s * 0.05, 0.505), (0.5 + s * 0.052, 0.545)], 0.022, '6C8A2C')
    lip = [(0.30, 0.715), (0.41, 0.645), (0.57, 0.695), (0.71, 0.645)]
    a, b = np.array(on(0.575, 0.70, -0.02)), np.array(on(0.58, 0.815, 0.0))
    # Rien ne dépasse au-dessus de la bouche : la langue est coupée au ras de la lèvre, qui passe devant.
    edge = np.polyfit(*np.array(lip).T, 3)

    def tongue(p):
        x = p[..., 0] * 0.44 + 0.5
        return np.maximum(round_cone(p, a, b, 0.150, 0.170), (p[..., 2] - (0.485 - np.polyval(edge, x)) / 0.44) * 0.8)
    clay(tongue, a - 0.3 - [0, 0, 0.35], a + 0.3, paint_mat('F2606A', rough=0.3), step=0.014)
    stroke([(0.577, 0.745), (0.579, 0.785), (0.58, 0.825)], 0.016, 'C9404F', lift=0.165)
    stroke(lip, 0.055, lift=0.13)


GIRL = dict(tilt=3, margin=0.03)


@drawing(**GIRL)
def mood_girl_joy():
    girl(), joyful()


@drawing(**GIRL)
def mood_girl_sadness():
    girl(), sorrowful(high=0.04)


@drawing(**GIRL)
def mood_girl_anger():
    """En colère, elle rougit, mais reste de la couleur d'une peau."""
    girl('F39A7F', 'E0523F'), furious(out=0.255)

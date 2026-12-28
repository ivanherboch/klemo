"""Le quartier, la rue, ce qu'on voit d'en haut, la Terre et les solides."""
from objets import *
from objets_nature import cloud, drop, WATER
from objets_gens import kid
from objets_betes import cone

GLASS = 'A9DBFA'


def cushion(p, c, half, r=0.07):
    """Un coussin : un pavé très arrondi, un peu bombé."""
    q = np.abs(p - np.array(c)) - (np.array(half) - r)
    return np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - r


def tarmac(w=2.9, d=1.9, z=-1.0, grass='86CE78'):
    box((0, 0, z - 0.05), (w, d, 0.10), matte(grass), 0.05)


def win(x, z, y, w=0.26, h=0.30, frame=WHITE):
    box((x, y, z), (w + 0.09, 0.05, h + 0.09), matte(frame), 0.012)
    box((x, y - 0.02, z), (w, 0.04, h), paint_mat(GLASS, rough=0.12, coat=0.9), 0.008)
    box((x, y - 0.035, z), (0.022, 0.03, h), matte(frame), 0.004)


def door(x, z, y, w=0.40, h=0.62, c='8A4A26', knob=True):
    box((x, y, z + h / 2), (w + 0.10, 0.06, h + 0.05), matte(WHITE), 0.012)
    box((x, y - 0.03, z + h / 2 - 0.01), (w, 0.05, h - 0.02), paint_mat(c), 0.012)
    if knob:
        orb((x + w * 0.32, y - 0.07, z + h * 0.45), 0.028, gold())
    box((x, y - 0.12, z - 0.02), (w + 0.22, 0.26, 0.06), matte('C9CED9'), 0.012)


def gable(w, h, d, m, at, over=0.0):
    """Un toit à deux pentes, le pignon face à nous."""
    flat([(-w / 2, 0), (w / 2, 0), (0, h)], d, m, at, r=0.025)


def flag_pole(x, y, z, h=0.55, s=1.0):
    cyl((x, y, z), (x, y, z + h), 0.02 * s, metal(), bevel=0)
    for i, c in enumerate(('2456B8', 'FFFFFF', 'E53935')):
        box((x + (0.09 + 0.13 * i) * s, y, z + h - 0.13 * s), (0.13 * s, 0.025, 0.26 * s), matte(c), 0.004)


def bush(x, y, r=0.17, c='3FA45A'):
    orb((x, y, -1.0 + r * 0.8), (r, r, r), matte(c), n=24)
    orb((x + r * 0.9, y - 0.03, -1.0 + r * 0.55), (r * 0.75,) * 3, matte('55B86C'), n=24)


@drawing(tilt=12)
def town_hall():
    """La mairie : colonnes, horloge, drapeau français."""
    with placed(rot=(0, 0, -14)):
        tarmac()
        w = matte('FBE9C6')
        box((0, 0.05, -0.45), (2.3, 1.05, 1.10), w, 0.02)
        box((0, 0.05, 0.13), (2.42, 1.17, 0.10), matte(WHITE), 0.02)
        box((0, 0.05, 0.25), (2.2, 0.95, 0.20), matte('6C7FA6'), 0.03, taper=(0.86, 0.7))
        box((0, -0.10, -0.38), (1.0, 1.05, 1.24), w, 0.02)
        gable(1.22, 0.42, 1.12, matte('6C7FA6'), (0, -0.12, 0.24))
        flat([(-0.42, 0.06), (0.42, 0.06), (0, 0.33)], 0.05, matte(WHITE), (0, -0.70, 0.24), r=0.01)
        for x in (-0.42, -0.15, 0.15, 0.42):
            cyl((x, -0.70, -0.98), (x, -0.70, 0.18), 0.055, paint_mat(WHITE, rough=0.6))
        box((0, -0.68, 0.20), (1.08, 0.20, 0.10), matte(WHITE), 0.015)
        word('MAIRIE', 0.20, matte('2B345E'), (0, -0.80, 0.20), t=0.02, r=0.003)
        door(0, -0.98, -0.64, 0.34, 0.66, '2F5DB8')
        box((0, 0.05, 0.72), (0.40, 0.40, 0.42), w, 0.02)
        lathe([(0, 0.0), (0.34, 0.0), (0, 0.36)], matte('6C7FA6'), local=Matrix.Translation((0, 0.05, 0.92)) @ euler((0, 0, 45)), n=4, r=0)
        with placed((0, -0.17, 0.72), scale=0.155):
            from objets_choses import dial
            dial(1.0, 10, 10, numbers=False)
            ring((0, 0, 0), 1.0, 0.10, matte('6C7FA6'), axis=(0, 1, 0))
        flag_pole(0, 0.05, 1.24, 0.52)
        for x in (-0.84, 0.84):
            for z in (-0.20, -0.66):
                win(x, z, -0.49)
        bush(-1.05, -0.72), bush(1.0, -0.72)


@drawing(tilt=12)
def school():
    """L'école : la cloche, la cour, des enfants au tableau noir de la façade."""
    with placed(rot=(0, 0, -14)):
        tarmac()
        w = matte('FFD98C')
        box((0, 0.08, -0.45), (2.4, 1.0, 1.10), w, 0.02)
        for s in (-1, 1):
            with placed((0, 0.08, 0.10)):
                pass
        box((0, 0.08, 0.20), (2.55, 1.15, 0.26), paint_mat(RED, rough=0.5), 0.03, taper=(0.84, 0.55))
        box((0, -0.12, -0.28), (0.92, 0.95, 1.44), w, 0.02)
        gable(1.12, 0.46, 1.06, paint_mat(RED, rough=0.5), (0, -0.13, 0.42))
        cyl((0, -0.68, 0.62), (0, -0.60, 0.62), 0.125, matte(WHITE))
        lathe([(0, 0.09), (0.035, 0.08), (0.055, 0.0), (0.085, -0.05), (0, -0.05)], gold(), (0, -0.70, 0.62), r=0.01)
        orb((0, -0.70, 0.555), 0.02, gold())
        box((0, -0.62, 0.24), (0.84, 0.06, 0.26), matte('2F6B4F'), 0.02)
        word('ÉCOLE', 0.19, matte(WHITE), (0, -0.66, 0.235), t=0.015, r=0.002)
        door(0, -0.98, -0.60, 0.44, 0.70, '3E78E6')
        for x in (-0.82, 0.82):
            for z in (-0.18, -0.64):
                win(x, z, -0.43, 0.38, 0.28)
        # La cour : un ballon, un crayon-poteau.
        orb((0.62, -0.78, -0.87), 0.13, paint_mat(YELLOW))
        ring((0.62, -0.78, -0.87), 0.128, 0.012, RED, axis=(0.3, 0, 1))
        for x, c in ((-1.24, BLUE), (1.26, RED)):
            cyl((x, -0.80, -1.0), (x, -0.80, -0.42), 0.075, paint_mat(c), n=6, bevel=0)
            lathe([(0.075, 0), (0.02, 0.13), (0, 0.13)], matte('F7DCAE'), (x, -0.80, -0.42), r=0, n=6)
            lathe([(0.026, 0.115), (0, 0.17)], paint_mat(c), (x, -0.80, -0.42), r=0, n=8)


@drawing(tilt=12)
def hospital():
    """L'hôpital : la croix rouge, le grand H, l'ambulance."""
    with placed(rot=(0, 0, -14)):
        tarmac(grass='D5DBE8')
        w = matte('F4F8FD')
        box((-0.25, 0.25, 0.0), (1.55, 0.95, 2.0), w, 0.02)
        box((-0.25, 0.25, 1.03), (1.66, 1.06, 0.09), matte('7FB6E8'), 0.02)
        box((0.80, 0.25, -0.45), (0.95, 0.9, 1.10), w, 0.02)
        box((0.80, 0.25, 0.13), (1.04, 1.0, 0.08), matte('7FB6E8'), 0.02)
        for x in (-0.80, -0.25, 0.30):
            for z in ((0.24, -0.20) if x != -0.25 else (-0.20,)):
                win(x, z, -0.24, 0.26, 0.24, 'C9DCF0')
        for x in (0.62, 1.0):
            win(x, -0.18, -0.22, 0.22, 0.24, 'C9DCF0')
        box((-0.25, -0.25, 0.62), (0.62, 0.08, 0.62), paint_mat(BLUE), 0.05)
        word('H', 0.62, matte(WHITE), (-0.25, -0.31, 0.62), t=0.03, r=0.004)
        door(-0.25, -0.98, -0.25, 0.50, 0.56, '7FB6E8', knob=False)
        box((-0.25, -0.42, -0.36), (0.85, 0.42, 0.06), paint_mat(RED), 0.02)
        # L'ambulance.
        with placed((0.62, -0.72, -0.80), rot=(0, 0, 0), scale=0.92):
            box((0.12, 0, 0.20), (0.74, 0.40, 0.52), paint_mat(WHITE), 0.05)
            box((-0.36, 0, 0.08), (0.32, 0.38, 0.30), paint_mat(WHITE), 0.06)
            box((-0.40, -0.01, 0.20), (0.22, 0.39, 0.13), paint_mat(GLASS, rough=0.1), 0.03)
            box((0.0, -0.205, 0.02), (1.02, 0.02, 0.07), matte(RED), 0.004)
            for a, b in ((0.26, 0.085), (0.085, 0.26)):
                box((0.20, -0.21 - 0.003 * (a > b), 0.27), (a, 0.03, b), matte(RED), 0.006)
            orb((-0.12, 0, 0.50), (0.075, 0.075, 0.06), glow('3E8BFF', 0.9))
            for x in (-0.32, 0.30):
                cyl((x, -0.22, -0.10), (x, -0.12, -0.10), 0.11, matte('33384A'))
                cyl((x, -0.23, -0.10), (x, -0.20, -0.10), 0.05, metal())


@drawing(tilt=12)
def pharmacy():
    """La pharmacie : la grande croix verte qui brille."""
    with placed(rot=(0, 0, -14)):
        tarmac(grass='D5DBE8')
        box((0, 0.1, -0.42), (2.2, 1.0, 1.16), matte('F3FAF4'), 0.02)
        box((0, 0.1, 0.20), (2.32, 1.12, 0.12), matte('2FA866'), 0.02)
        box((0, -0.44, 0.02), (2.2, 0.10, 0.24), matte('2FA866'), 0.02)
        word('PHARMACIE', 0.20, matte(WHITE), (0, -0.50, 0.015), t=0.015, r=0.002)
        door(0, -0.98, -0.42, 0.44, 0.70, '2FA866')
        for s in (-1, 1):
            box((0.68 * s, -0.40, -0.52), (0.66, 0.06, 0.66), matte(WHITE), 0.015)
            box((0.68 * s, -0.42, -0.52), (0.56, 0.05, 0.56), paint_mat('CDEBFA', rough=0.1, coat=0.8), 0.01)
            for i, (x, c) in enumerate(((-0.16, ORANGE), (0.0, BLUE), (0.16, RED))):
                cyl((0.68 * s + x, -0.47, -0.78), (0.68 * s + x, -0.47, -0.55), 0.055, paint_mat(c))
                cyl((0.68 * s + x, -0.47, -0.55), (0.68 * s + x, -0.47, -0.49), 0.045, paint_mat(WHITE))
        cross = [(-0.18, -0.52), (0.18, -0.52), (0.18, -0.18), (0.52, -0.18), (0.52, 0.18), (0.18, 0.18), (0.18, 0.52), (-0.18, 0.52), (-0.18, 0.18), (-0.52, 0.18), (-0.52, -0.18), (-0.18, -0.18)]
        flat(cross, 0.20, glow('1FAE55', 0.35), (0, -0.05, 0.86), r=0.03)
        flat([(x * 0.72, z * 0.72) for x, z in cross], 0.05, glow('B7F5C9', 0.9), (0, -0.155, 0.86), r=0.01)
        cyl((0, -0.05, 0.22), (0, -0.05, 0.42), 0.05, metal())


@drawing(tilt=12)
def bakery():
    """La boulangerie : un store rayé, du pain en vitrine et une grosse baguette."""
    with placed(rot=(0, 0, -14)):
        tarmac(grass='D5DBE8')
        box((0, 0.1, -0.40), (2.2, 1.0, 1.20), matte('FBE3BE'), 0.02)
        box((0, 0.1, 0.25), (2.32, 1.12, 0.12), matte('A9683A'), 0.02)
        n = 10
        for i in range(n):
            x = -1.0 + 2.0 * (i + 0.5) / n
            with placed((x, -0.60, -0.10), rot=(28, 0, 0)):
                box((0, 0, 0), (2.0 / n, 0.50, 0.05), matte(RED if i % 2 == 0 else WHITE), 0.004)
            cyl((x, -0.81, -0.235), (x, -0.81, -0.195), 1.0 / n, matte(RED if i % 2 == 0 else WHITE), bevel=0, n=24)
        door(0.66, -0.98, -0.42, 0.46, 0.66, '8A4A26')
        box((-0.32, -0.40, -0.58), (1.22, 0.06, 0.62), matte('8A5A33'), 0.015)
        box((-0.32, -0.42, -0.56), (1.12, 0.05, 0.52), matte('FFF3D8'), 0.01)
        box((-0.32, -0.50, -0.80), (1.12, 0.18, 0.05), matte('A9683A'), 0.01)
        for i, x in enumerate((-0.72, -0.44, -0.16, 0.10)):
            if i % 2 == 0:
                orb((x, -0.52, -0.70), (0.14, 0.09, 0.09), matte('D98C3F'), n=24)
                for k in (-0.05, 0.03):
                    pipe([(x + k - 0.02, -0.60, -0.66), (x + k + 0.03, -0.58, -0.62)], 0.012, matte('F7DCA8'), n=10)
            else:
                pipe([(x - 0.12, -0.54, -0.74), (x - 0.07, -0.56, -0.66), (x + 0.05, -0.56, -0.65), (x + 0.12, -0.54, -0.74)], [0.03, 0.065, 0.065, 0.03], matte('E8A040'), n=20)
        with placed((0, 0.0, 0.62), rot=(0, 14, 0)):
            pipe([(-0.85, 0, 0), (-0.4, 0, 0.02), (0.4, 0, 0.02), (0.85, 0, 0)], [0.10, 0.20, 0.20, 0.10], matte('D98C3F'))
            for x in (-0.50, -0.20, 0.10, 0.40):
                pipe([(x - 0.06, -0.17, 0.10), (x + 0.03, -0.16, 0.17), (x + 0.12, -0.08, 0.21)], [0.02, 0.035, 0.015], matte('F9E2B4'), n=14)


@drawing(tilt=12)
def library():
    """La bibliothèque : de grands livres font la façade."""
    with placed(rot=(0, 0, -14)):
        tarmac()
        box((0, 0.15, -0.38), (2.3, 0.95, 1.24), matte('EFE6F7'), 0.02)
        box((0, 0.15, 0.30), (2.42, 1.08, 0.13), matte('7A55B8'), 0.02)
        books = ((-0.98, 0.26, 0.98, RED), (-0.70, 0.22, 1.10, YELLOW), (-0.44, 0.24, 0.90, BLUE), (0.46, 0.24, 1.06, GREEN), (0.72, 0.22, 0.92, ORANGE), (0.98, 0.24, 1.10, PINK))
        for x, w, h, c in books:
            box((x, -0.38, -0.98 + h / 2), (w, 0.22, h), paint_mat(c, rough=0.5), 0.03)
            for z in (0.16, 0.86):
                box((x, -0.495, -0.98 + h * z), (w * 0.98, 0.012, 0.035), matte(WHITE), 0.003)
        door(0, -0.98, -0.36, 0.46, 0.74, '5E3E96')
        # Un livre ouvert sur le toit.
        with placed((0, -0.12, 0.42), scale=1.05):
            for s in (-1, 1):
                with placed(rot=(0, 0, 26 * s)):
                    box((0.36 * s, 0, 0.30), (0.74, 0.05, 0.62), paint_mat('2F6FD6'), 0.02)
                    box((0.345 * s, -0.045, 0.31), (0.66, 0.05, 0.54), matte('FFFDF6'), 0.02)
                    for k in range(4):
                        box((0.36 * s, -0.075, 0.47 - 0.11 * k), (0.46 if k % 2 else 0.52, 0.01, 0.03), matte('9AA5BE'), 0.002)
        bush(-1.18, -0.72, 0.13), bush(1.12, -0.74, 0.13)


@drawing(tilt=12)
def post_office():
    """La poste : jaune, sa boîte aux lettres et une grande enveloppe."""
    y = paint_mat('FFCB2E', rough=0.5)
    with placed(rot=(0, 0, -14)):
        tarmac(grass='D5DBE8')
        box((0, 0.12, -0.42), (2.2, 1.0, 1.16), matte('FFF3D0'), 0.02)
        box((0, 0.12, 0.22), (2.34, 1.14, 0.16), y, 0.03)
        box((0, -0.42, -0.01), (2.2, 0.10, 0.24), y, 0.02)
        word('LA POSTE', 0.21, matte('26418F'), (0, -0.48, -0.015), t=0.015, r=0.002)
        door(0.12, -0.98, -0.40, 0.46, 0.68, '26418F')
        win(0.78, -0.50, -0.40, 0.42, 0.42)
        win(-0.46, -0.50, -0.40, 0.30, 0.42)
        with placed((0, -0.05, 0.72), rot=(0, -6, 0)):
            box((0, 0, 0), (1.22, 0.10, 0.80), matte(WHITE), 0.03)
            pipe([(-0.56, -0.06, 0.35), (0, -0.075, -0.05), (0.56, -0.06, 0.35)], 0.022, matte('9AA5BE'), smooth=False)
            for s in (-1, 1):
                pipe([(0.56 * s, -0.06, -0.35), (0.14 * s, -0.065, 0.03)], 0.014, matte('C9CEDA'), n=10)
            flat(heart_outline((0, -0.06), 0.15), 0.06, paint_mat(RED), (0, -0.09, 0), r=0.02)
        with placed((-1.02, -0.72, -1.0)):
            cyl((0, 0, 0), (0, 0, 0.30), 0.05, metal(STEEL_DARK))
            box((0, 0, 0.55), (0.40, 0.32, 0.58), y, 0.06)
            box((0, -0.165, 0.68), (0.26, 0.02, 0.05), matte('26314F'), 0.005)
            box((0, -0.165, 0.45), (0.24, 0.015, 0.22), matte(WHITE), 0.01)


def fire_engine():
    r = paint_mat('E6352B', rough=0.3)
    box((0.22, 0, 0.12), (1.10, 0.52, 0.50), r, 0.05)
    box((-0.50, 0, 0.12), (0.46, 0.50, 0.50), r, 0.07)
    box((-0.56, -0.01, 0.24), (0.36, 0.52, 0.18), paint_mat(GLASS, rough=0.1, coat=0.8), 0.03)
    box((-0.735, 0, 0.23), (0.02, 0.40, 0.19), paint_mat(GLASS, rough=0.1, coat=0.8), 0.008)
    box((0.02, -0.265, 0.02), (1.42, 0.02, 0.06), matte(WHITE), 0.004)
    for x in (0.02, 0.34, 0.62):
        box((x, -0.262, 0.20), (0.22, 0.02, 0.18), metal(), 0.01)
    orb((-0.48, 0, 0.42), (0.10, 0.10, 0.08), glow('3E8BFF', 0.9))
    for y in (-0.13, 0.13):
        pipe([(-0.24, y, 0.45), (0.86, y, 0.56)], 0.028, metal('C3CBDB'), n=10)
    for i in range(8):
        x = -0.18 + 0.14 * i
        pipe([(x, -0.13, 0.455 + 0.1 * (x + 0.24)), (x, 0.13, 0.455 + 0.1 * (x + 0.24))], 0.018, metal('C3CBDB'), n=10)
    for x in (-0.45, 0.22, 0.56):
        for y in (-0.24, 0.24):
            cyl((x, y - 0.05, -0.16), (x, y + 0.05, -0.16), 0.145, matte('33384A'))
            cyl((x, y - 0.06, -0.16), (x, y, -0.16), 0.065, metal('C3CBDB'))
    orb((-0.74, -0.17, 0.0), 0.05, glow('FFE07A', 1.0), n=16)


@drawing(tilt=12)
def fire_station():
    """La caserne : la grande porte, et le camion rouge qui sort."""
    with placed(rot=(0, 0, -14)):
        tarmac(w=3.0, d=2.3, grass='C9CFDC')
        w = matte('F6D7C6')
        for x, l in ((-1.02, 0.36), (1.02, 0.36)):
            box((x, 0.40, -0.35), (l, 1.0, 1.30), w, 0.02)
        box((0, 0.85, -0.35), (2.0, 0.10, 1.30), matte('7A4A44'), 0.02)
        box((0, 0.40, 0.46), (2.40, 1.0, 0.44), w, 0.02)
        box((0, 0.40, 0.73), (2.52, 1.12, 0.12), paint_mat(RED), 0.03)
        box((0, -0.12, 0.40), (1.60, 0.08, 0.26), paint_mat(RED), 0.02)
        word('POMPIERS', 0.21, matte(WHITE), (0, -0.17, 0.395), t=0.015, r=0.002)
        box((0, -0.07, 0.20), (1.72, 0.12, 0.10), matte(WHITE), 0.01)
        with placed((0.02, -0.42, -0.70), rot=(0, 0, 16), scale=1.08):
            fire_engine()
        # La tour et sa sirène.
        box((0.86, 0.55, 1.05), (0.46, 0.46, 0.60), w, 0.02)
        lathe([(0, 0), (0.40, 0), (0, 0.30)], paint_mat(RED), local=Matrix.Translation((0.86, 0.55, 1.35)) @ euler((0, 0, 45)), n=4, r=0)
        box((0.86, 0.31, 1.05), (0.22, 0.03, 0.26), matte('5A3A36'), 0.02)
        lathe([(0, 0.08), (0.04, 0.07), (0.06, 0), (0.085, -0.05), (0, -0.05)], gold(), (0.86, 0.28, 1.05), r=0.01)


@drawing(tilt=34)
def pool():
    """La piscine : l'eau, les couloirs, l'échelle, la bouée et un plongeoir."""
    with placed(rot=(0, 0, -18)):
        box((0, 0, -0.18), (2.9, 2.1, 0.26), matte('F0E2C8'), 0.05)
        for i in range(14):
            for s in (-1, 1):
                box((-1.26 + 0.194 * i, 0.93 * s, -0.045), (0.17, 0.17, 0.02), matte('FFFFFF' if i % 2 else '9FD0F2'), 0.004)
        box((0, 0, -0.07), (2.45, 1.62, 0.06), paint_mat('35A6EF', rough=0.05, coat=1.0), 0.02)
        for y in (-0.27, 0.27):
            for i in range(20):
                orb((-1.15 + 0.121 * i, y, -0.02), 0.055, paint_mat(RED if i % 2 else WHITE), n=14)
        for x, y in ((-0.8, 0.02), (0.1, -0.02), (0.9, 0.04), (-0.4, -0.55), (0.75, 0.56)):
            pipe([(x - 0.13, y, -0.035), (x - 0.04, y + 0.05, -0.035), (x + 0.05, y, -0.035), (x + 0.14, y + 0.05, -0.035)], 0.012, matte('D3EEFF'), n=20)
        with placed((-0.70, 0.54, 0.02)):
            for i in range(8):
                t0 = 2 * math.pi * i / 8
                pipe([(0.21 * math.cos(t0 + k), 0.21 * math.sin(t0 + k), 0) for k in np.linspace(0, math.pi / 4, 5)], 0.085, paint_mat(RED if i % 2 else WHITE), n=12, caps=False)
        for y in (-0.62, -0.92):
            pipe([(1.02, y, -0.25), (1.02, y, 0.30), (1.15, y, 0.46), (1.32, y, 0.36), (1.34, y, -0.05)], 0.038, metal('B4BFD3'), n=30)
        for z in (-0.02, 0.16):
            pipe([(1.02, -0.62, z), (1.02, -0.92, z)], 0.032, metal('B4BFD3'), n=10)
        with placed((-1.30, -0.50, -0.05)):
            box((-0.02, 0, 0.18), (0.22, 0.34, 0.36), matte(WHITE), 0.02)
            box((0.30, 0, 0.39), (0.95, 0.30, 0.06), paint_mat(BLUE), 0.02)


def traffic_light(lit):
    m = paint_mat('2B3350', rough=0.4)
    cyl((0, 0.1, -1.55), (0, 0.1, -0.7), 0.075, metal(STEEL_DARK))
    lathe([(0, 0), (0.30, 0), (0.26, 0.08), (0.09, 0.12), (0, 0.12)], m, (0, 0.1, -1.60), r=0.02)
    box((0, 0, 0.15), (0.78, 0.46, 1.98), m, 0.14)
    for z, on, off, k in ((0.78, 'FF3B2F', '6B2A2A', 0), (0.15, 'FFB21E', '6B5226', 1), (-0.48, '2FE06B', '1F5A38', 2)):
        cyl((0, -0.20, z), (0, -0.27, z), 0.285, matte('171C30'))
        c = on if k == lit else off
        orb((0, -0.24, z), (0.245, 0.11, 0.245), glow(c, 0.55) if k == lit else paint_mat(c, rough=0.3, coat=0.6))
        hood = [(0.29 * math.cos(t), 0.29 * math.sin(t)) for t in np.linspace(math.radians(8), math.radians(172), 24)]
        flat(hood + [(0.25 * x / 0.29, 0.25 * y / 0.29) for x, y in reversed(hood)], 0.26, m, (0, -0.36, z), r=0.01)
        if k == lit:
            orb((-0.08, -0.345, z + 0.09), (0.05, 0.02, 0.035), glow(WHITE, 1.0), n=16)


@drawing(tilt=8, halo=(0.5, 0.20, 0.36, 'FF8A80'))
def red_light():
    traffic_light(0)


@drawing(tilt=8, halo=(0.5, 0.59, 0.36, '8CF0AC'))
def green_light():
    traffic_light(2)


@drawing(tilt=36)
def crosswalk():
    """Le passage piéton : les bandes blanches sur la route, le panneau bleu, un enfant qui traverse."""
    with placed(rot=(0, 0, 24)):
        box((0, 0, -1.06), (3.0, 2.3, 0.12), matte('6B738A'), 0.03)
        for s in (-1, 1):
            box((0, 1.32 * s, -1.02), (3.0, 0.36, 0.20), matte('D5DBE8'), 0.03)
        for i in range(5):
            box((-0.02, -0.84 + 0.42 * i, -0.995), (1.35, 0.24, 0.02), matte(WHITE), 0.004)
        for x in (-1.2, 1.2):
            box((x, 0, -0.995), (0.46, 0.09, 0.02), matte(WHITE), 0.004)
        with placed((0.02, -0.10, -0.28), rot=(0, 0, -58), scale=0.50):
            kid(YELLOW, BLUE, 'brun', [((-0.50, 0.02, -0.40), (-0.55, -0.20, -0.62)), ((0.50, 0.06, -0.40), (0.56, 0.24, -0.60))], walk=0.20)
            box((0, 0.36, -0.22), (0.50, 0.22, 0.56), paint_mat(RED), 0.08)
    with placed((1.22, 1.05, -0.2), scale=1.0):
        cyl((0, 0, -0.85), (0, 0, 0.75), 0.04, metal())
        with placed((0, -0.05, 1.0)):
            box((0, 0, 0), (0.78, 0.05, 0.78), paint_mat('2563C9'), 0.04)
            flat([(-0.29, -0.24), (0.29, -0.24), (0, 0.30)], 0.03, matte(WHITE), (0, -0.03, 0), r=0.004)
            orb((0.0, -0.055, 0.13), (0.045, 0.012, 0.045), matte('171C30'), n=14)
            for a, b in (((0, 0.08), (0, -0.05)), ((0, -0.05), (-0.09, -0.20)), ((0, -0.05), (0.09, -0.20)), ((0, 0.05), (-0.10, -0.03)), ((0, 0.05), (0.10, -0.03))):
                pipe([(a[0], -0.052, a[1]), (b[0], -0.052, b[1])], 0.018, matte('171C30'), n=10)


# ---- Vu d'en haut : la caméra est au plafond ----

TOP = dict(tilt=89.9, floor=False)


def underfoot(w, h, d=0.10):
    """L'ombre au sol, sous un meuble vu d'en haut."""
    flat([(-w / 2, -h / 2), (w / 2, -h / 2), (w / 2, h / 2), (-w / 2, h / 2)], 0.01, matte('DDE1EC'), (d, -d, -1.2), (-90, 0, 0), r=0.003, corner=0.12)


@drawing(**TOP)
def table_from_above():
    """La table vue du plafond : le plateau, et le couvert posé dessus."""
    for i in range(5):
        box((0, -0.52 + 0.26 * i, 0), (2.4, 0.25, 0.12), wood('D9A46C', 'B0723F', along='X'), 0.02)
    lathe([(0, 0.07), (0.30, 0.07), (0.42, 0.11), (0.42, 0.13), (0.28, 0.09), (0, 0.09)], paint_mat(WHITE), (0, -0.12, 0), r=0.01)
    ring((0, -0.12, 0.125), 0.40, 0.018, paint_mat(BLUE))
    m = metal('97A4BC', 0.2)
    with placed((-0.60, -0.12, 0.09)):
        pipe([(0, -0.32, 0), (0, 0.10, 0)], [0.032, 0.022], m, n=10)
        box((0, 0.14, 0), (0.15, 0.08, 0.03), m, 0.01)
        for x in (-0.057, -0.019, 0.019, 0.057):
            box((x, 0.27, 0), (0.021, 0.22, 0.025), m, 0.006)
    with placed((0.60, -0.12, 0.09)):
        pipe([(0, -0.32, 0), (0, 0.02, 0)], 0.032, m, n=10)
        flat([(-0.035, 0.0), (0.035, 0.0), (0.055, 0.2), (0.03, 0.40), (-0.035, 0.42)], 0.025, m, rot=(-90, 0, 0), r=0.006, corner=0.015)
    lathe([(0, 0.08), (0.12, 0.08), (0.15, 0.40), (0.125, 0.40), (0.10, 0.12), (0, 0.12)], paint_mat('9BD2F7', rough=0.1, coat=1.0), (0.48, 0.40, 0), r=0.01)
    # Le bouquet, au milieu du bord.
    for x, y, c in ((-0.62, 0.40, RED), (-0.50, 0.48, YELLOW), (-0.74, 0.47, PINK)):
        for k in range(6):
            t = math.pi * k / 3
            orb((x + 0.055 * math.cos(t), y + 0.055 * math.sin(t), 0.42), (0.045, 0.045, 0.03), paint_mat(c), n=14)
        orb((x, y, 0.45), 0.035, paint_mat('FFF1B8' if c != YELLOW else ORANGE), n=14)
    lathe([(0, 0.08), (0.20, 0.08), (0.20, 0.30), (0, 0.30)], paint_mat(GREEN), (-0.62, 0.44, 0), r=0.03)


@drawing(**TOP)
def bed_from_above():
    """Le lit vu du plafond : l'oreiller, la couverture et l'ourson."""
    w = wood('D9A46C', 'B0723F', along='X')
    box((0, 0, -0.1), (1.45, 2.30, 0.20), w, 0.05)
    box((0, 1.12, 0.10), (1.60, 0.12, 0.70), w, 0.04)
    box((0, -1.12, 0.0), (1.60, 0.10, 0.40), w, 0.04)
    box((0, 0.02, 0.10), (1.28, 2.10, 0.22), matte(WHITE), 0.08)
    clay(lambda p: ellipsoid(p, (0, 0.70, 0.22), (0.62, 0.34, 0.20)) + 0.10 * np.maximum(0, np.abs(p[..., 0]) - 0.5), (-0.75, 0.25, 0.0), (0.75, 1.15, 0.55), matte('E3EDFB'), step=0.02)
    clay(lambda p: np.maximum(np.maximum(np.abs(p[..., 0]) - 0.70, np.abs(p[..., 1] + 0.42) - 0.66) , np.abs(p[..., 2] - 0.24 - 0.02 * np.sin(p[..., 0] * 7 + p[..., 1] * 3) * np.sin(p[..., 1] * 6)) - 0.06) - 0.02, (-0.8, -1.2, 0.05), (0.8, 0.35, 0.45), matte(BLUE), step=0.02)
    box((0, 0.20, 0.33), (1.44, 0.26, 0.05), matte('BFD6FA'), 0.02)
    for x, y in ((-0.42, -0.10), (0.38, -0.22), (-0.10, -0.45), (-0.46, -0.72), (0.40, -0.80), (0.12, 0.0)):
        flat(star_outline((x, y), 0.10, 0.045), 0.02, matte('FFE27A'), (0, 0, 0.345), (-90, 0, 0), r=0.003)
    with placed((0.30, 0.62, 0.42), scale=0.42):
        b = matte('B9794B')
        orb((0, 0, 0), (0.36, 0.34, 0.26), b)
        for s in (-1, 1):
            orb((0.28 * s, 0.28, 0), 0.13, b)
            orb((0.12 * s, 0.05, 0.25), 0.035, paint_mat(BLACK))
            orb((0.34 * s, -0.42, -0.05), (0.13, 0.20, 0.12), b)
        orb((0, -0.10, 0.22), (0.15, 0.12, 0.10), matte('F7DDB9'))
        orb((0, -0.06, 0.32), 0.04, paint_mat(BLACK))
        orb((0, -0.50, -0.05), (0.30, 0.34, 0.22), b)


@drawing(**TOP)
def chair_from_above():
    """La chaise vue du plafond : l'assise, le dossier en haut, les quatre pieds qui dépassent."""
    w = wood('D9A46C', 'B0723F', along='X')
    for x in (-1, 1):
        for y in (-1, 1):
            cyl((0.62 * x, 0.55 * y, -0.1), (0.86 * x, 0.84 * y, -1.3), 0.10, wood('C98C50', '9A6233'), r2=0.085)
    box((0, 0, 0), (1.55, 1.40, 0.14), w, 0.10)
    clay(lambda p: cushion(p, (0, -0.04, 0.10), (0.64, 0.56, 0.10), 0.09), (-0.75, -0.7, -0.1), (0.75, 0.65, 0.3), matte(RED), step=0.02)
    for x, y in ((-0.26, -0.24), (0.26, -0.24), (-0.26, 0.18), (0.26, 0.18)):
        orb((x, y, 0.185), 0.045, matte('C92F27'), n=14)
    for x in (-0.58, -0.20, 0.20, 0.58):
        pipe([(x, 0.62, 0.05), (x, 0.74, 0.60), (x, 0.80, 1.0)], 0.055, w, n=14)
    pipe([(-0.78, 0.76, 1.05), (-0.3, 0.86, 1.05), (0.3, 0.86, 1.05), (0.78, 0.76, 1.05)], 0.115, w)


@drawing(**TOP)
def car_from_above():
    """La voiture vue d'un toit : capot, pare-brise, toit, phares."""
    r = paint_mat(RED, rough=0.2, coat=0.9)
    for x in (-1, 1):
        for y in (-0.78, 0.72):
            box((0.66 * x, y, -0.25), (0.22, 0.46, 0.44), matte('2B3044'), 0.06)
    def body(p):
        x, y, z = np.abs(p[..., 0]), p[..., 1], p[..., 2]
        w = 0.70 - 0.10 * np.clip((np.abs(y) - 0.7) / 0.6, 0, 1) ** 2
        q = np.stack([x - w, np.abs(y) - 1.32, np.abs(z + 0.12) - 0.26], -1) + 0.20
        return np.linalg.norm(np.maximum(q, 0), axis=-1) + np.minimum(q.max(-1), 0) - 0.20
    clay(body, (-0.85, -1.5, -0.6), (0.85, 1.5, 0.3), r, step=0.022)
    box((0, -0.12, 0.26), (1.14, 1.40, 0.34), paint_mat('9FD6FA', rough=0.06, coat=1.0), 0.10, taper=(0.80, 0.66))
    box((0, -0.12, 0.45), (0.92, 0.92, 0.07), r, 0.06)
    for s in (-1, 1):
        pipe([(0.55 * s, 0.56, 0.10), (0.455 * s, 0.33, 0.42)], 0.035, r, n=10)
        pipe([(0.55 * s, -0.80, 0.10), (0.455 * s, -0.57, 0.42)], 0.035, r, n=10)
        orb((0.44 * s, 1.24, -0.03), (0.15, 0.10, 0.10), glow('FFF0A8', 0.9))
        orb((0.44 * s, -1.26, -0.03), (0.14, 0.07, 0.09), paint_mat('A3161B'))
        orb((0.78 * s, 0.42, 0.05), (0.14, 0.09, 0.09), r)
    for s in (-1, 1):
        pipe([(0.24 * s, 0.62, 0.155), (0.30 * s, 1.18, 0.12)], 0.014, matte('C92F27'), n=10)


@drawing(**TOP)
def house_from_above():
    """La maison vue par un oiseau : les deux pentes du toit, la cheminée, le jardin et l'allée."""
    box((0, 0, -1.2), (2.9, 2.9, 0.08), matte('86CE78'), 0.03)
    box((0.10, -1.05, -1.15), (0.40, 0.80, 0.03), matte('E8D3AE'), 0.01)
    rng = np.random.default_rng(1)
    for s, c, d in ((1, 'E8574B', 'C4392F'), (-1, 'D4453A', 'A92E26')):
        with placed((0, 0.10 + 0.43 * s, 0.0), rot=(-32 * s, 0, 0)):
            box((0, 0, 0), (2.10, 1.02, 0.08), matte(c), 0.01)
            for j in range(5):
                for i in range(12):
                    x = -0.96 + 0.175 * i + (0.0875 if j % 2 else 0)
                    if x < 1.0:
                        y = (0.42 - 0.20 * j) * s
                        cyl((x, y, 0.035), (x, y, 0.062), 0.088, matte(c if (i + j) % 3 else d), bevel=0.005, n=20)
    pipe([(-1.06, 0.10, 0.33), (1.06, 0.10, 0.33)], 0.075, matte('F07B6E'), n=10)
    box((0.60, 0.42, 0.35), (0.34, 0.30, 0.65), matte('B8735A'), 0.02)
    box((0.60, 0.42, 0.68), (0.20, 0.16, 0.03), matte('2B2430'), 0.005)
    for x, y, r in ((-1.16, 1.12, 0.26), (1.14, -1.10, 0.28), (-1.12, -1.12, 0.22)):
        orb((x, y, -0.8), (r, r, r), matte('2F9A52'))
        for k in range(6):
            t = math.pi * k / 3
            orb((x + 0.62 * r * math.cos(t), y + 0.62 * r * math.sin(t), -0.72), r * 0.42, matte('43B065'), n=18)
    for x, y, c in ((-0.45, -1.12, RED), (-0.30, -1.22, YELLOW), (-0.62, -1.24, PINK), (0.55, -1.20, YELLOW)):
        for k in range(5):
            t = 2 * math.pi * k / 5
            orb((x + 0.045 * math.cos(t), y + 0.045 * math.sin(t), -1.08), 0.035, paint_mat(c), n=12)
        orb((x, y, -1.05), 0.03, paint_mat(WHITE), n=12)


@drawing(**TOP)
def sofa_from_above():
    """Le canapé du plan de la chambre."""
    g, d = matte('2FA866'), matte('1F8D50')
    box((0, 0, 0), (2.4, 1.2, 0.3), d, 0.12)
    box((0, 0.48, 0.30), (2.4, 0.30, 0.60), g, 0.12)
    for s in (-1, 1):
        box((1.06 * s, -0.05, 0.22), (0.30, 1.16, 0.45), g, 0.12)
        box((0.45 * s, -0.10, 0.22), (0.86, 0.82, 0.26), matte('43BC78'), 0.10)
    box((-0.62, 0.16, 0.45), (0.42, 0.40, 0.18), matte(YELLOW), 0.09, rot=(0, 0, 24))


# ---- La Terre, la France, s'orienter ----

@drawing(tilt=58)
def compass():
    """La boussole : l'aiguille rouge montre le nord."""
    g = gold()
    lathe([(0, -0.18), (0.95, -0.18), (1.10, -0.08), (1.12, 0.10), (1.02, 0.14), (0.94, 0.08), (0, 0.06)], g, r=0.03)
    lathe([(0, 0.09), (0.93, 0.09)], matte('FFFDF6'), r=0)
    for i in range(24):
        t = 2 * math.pi * i / 24
        box((0.87 * math.cos(t), 0.87 * math.sin(t), 0.095), (0.09 if i % 6 else 0.13, 0.03, 0.01), matte(NIGHT), 0.002, rot=(0, 0, math.degrees(t)))
    for s, x, y, c in (('N', 0, 0.64, 'D8322A'), ('S', 0, -0.64, NIGHT), ('E', 0.64, 0, NIGHT), ('O', -0.64, 0, NIGHT)):
        word(s, 0.34, matte(c), (x, y, 0.105), (-90, 0, 0), t=0.012, r=0.002)
    flat([(-0.13, 0), (0.13, 0), (0, 0.52)], 0.05, paint_mat(RED), (0, 0, 0.17), (-90, 0, 0), r=0.01)
    flat([(-0.13, 0), (0.13, 0), (0, -0.52)], 0.05, metal('97A4BC'), (0, 0, 0.17), (-90, 0, 0), r=0.01)
    cyl((0, 0, 0.08), (0, 0, 0.25), 0.075, g)
    ring((0, 1.26, 0.0), 0.17, 0.045, g)
    cyl((0, 1.05, 0.0), (0, 1.16, 0.0), 0.09, g)


@drawing(tilt=14)
def earth():
    """La Terre : les vrais contours des continents, l'Europe et l'Afrique face à nous."""
    path = scrap('terre')
    draw_planisphere(path)
    bpy.ops.mesh.primitive_uv_sphere_add(segments=128, ring_count=64, radius=1.0)
    ob = bpy.context.object
    m = picture(path, rough=0.35, coat=0.5)
    m.node_tree.nodes['Image Texture'].extension = 'REPEAT'
    # La couture de la carte est à l'arrière : la longitude 10° regarde la caméra.
    add(ob, m, euler((14, 0, -100)), angle=180)
    white = matte(WHITE)
    for x, y, z, s in ((-0.58, -0.86, 0.36, 0.20), (0.62, -0.88, -0.30, 0.22), (0.20, -0.86, 0.72, 0.15)):
        for k, r in ((-0.55, 0.62), (0, 0.85), (0.6, 0.60)):
            orb((x + k * s, y, z + (0.12 * s if k == 0 else 0)), (r * s, r * s * 0.6, r * s * 0.7), white, n=20)


def draw_planisphere(path):
    import re
    src = open(os.path.join(APP, 'java/com/ivanherboch/klemo/ui/SchoolArt.kt')).read()
    src = src[src.index('private val LANDS'):src.index('/** Le planisphère')]
    land = Image.new('L', (2048, 1024), 0)
    d = ImageDraw.Draw(land)
    for body in re.findall(r'listOf\(((?:\s*-?\d+ to -?\d+,?)+)', src):
        pts = [((int(a) + 180) / 360 * 2048, (90 - int(b)) / 180 * 1024) for a, b in re.findall(r'(-?\d+) to (-?\d+)', body)]
        if len(pts) > 2:
            d.polygon(pts, fill=255)
    # Des côtes arrondies, plutôt que des angles.
    land = land.filter(ImageFilter.GaussianBlur(9)).point(lambda k: 255 if k > 118 else 0).filter(ImageFilter.GaussianBlur(1.5))
    im = Image.composite(Image.new('RGB', land.size, '#5CBF5F'), Image.new('RGB', land.size, '#3E9BEA'), land)
    d = ImageDraw.Draw(im)
    d.rectangle((0, 960, 2048, 1024), fill='#FFFFFF')
    d.rectangle((0, 0, 2048, 28), fill='#FFFFFF')
    im.filter(ImageFilter.GaussianBlur(1.5)).save(path)


# ---- Les solides, et ce qui leur ressemble ----

def pips(face_, spots, m, r=0.155):
    for a, b in spots:
        c = {'front': (a, -1.0, b), 'top': (a, b, 1.0), 'side': (1.0, a, b)}[face_]
        s = {'front': (r, 0.02, r), 'top': (r, r, 0.02), 'side': (0.02, r, r)}[face_]
        orb(c, s, m, n=24)


@drawing(tilt=22)
def die():
    with placed(rot=(0, 0, -26)):
        box((0, 0, 0), (2, 2, 2), paint_mat(WHITE, rough=0.25, coat=0.7), 0.26)
        m = paint_mat('24357A', rough=0.3)
        pips('front', ((-0.48, -0.48), (0.48, 0.48), (0, 0), (-0.48, 0.48), (0.48, -0.48)), m, 0.19)
        pips('top', ((-0.40, -0.40), (0.40, 0.40)), m, 0.19)
        orb((1.0, 0, 0), (0.02, 0.26, 0.26), paint_mat(RED), n=24)


@drawing(tilt=20)
def gift():
    """Un cadeau et son gros nœud. C'est un cube : aussi haut que large."""
    with placed(rot=(0, 0, -26)):
        box((0, 0, -0.50), (1.72, 1.72, 1.46), BLUE, 0.03)
        box((0, 0, 0.32), (1.82, 1.82, 0.34), paint_mat('5B90F2'), 0.03)
        y = paint_mat(YELLOW, rough=0.3)
        box((0, 0, -0.50), (0.34, 1.75, 1.47), y, 0.01)
        box((0, 0, -0.50), (1.75, 0.34, 1.47), y, 0.01)
        box((0, 0, 0.325), (0.34, 1.85, 0.35), y, 0.01)
        box((0, 0, 0.327), (1.85, 0.34, 0.35), y, 0.01)
    for s in (-1, 1):
        ribbon_ = [(0, -0.05, 0.52), (0.30 * s, -0.12, 0.98), (0.80 * s, -0.10, 1.02), (0.72 * s, -0.05, 0.66), (0, -0.05, 0.54)]
        from objets_nature import ribbon
        ribbon(ribbon_, [0.08, 0.17, 0.20, 0.17, 0.08], paint_mat(YELLOW, rough=0.3), t=0.04, across=(0, 1, 0))
        ribbon([(0, -0.10, 0.54), (0.30 * s, -0.45, 0.60), (0.55 * s, -0.75, 0.53)], [0.07, 0.13, 0.15], paint_mat('F2A91B', rough=0.3), t=0.03, across=(1, 0, 0))
    orb((0, -0.12, 0.60), (0.17, 0.15, 0.14), paint_mat(YELLOW, rough=0.3))


@drawing(tilt=20)
def can():
    """Une boîte de conserve de tomates."""
    m = metal('B4BFD3', 0.2)
    lathe([(0, -1.0), (0.74, -1.0), (0.77, -0.95), (0.74, -0.90), (0.74, 0.90), (0.77, 0.95), (0.74, 1.0), (0.68, 1.0), (0.68, 0.94), (0, 0.94)], m, r=0.02)
    for r in (0.55, 0.40):
        ring((0, 0, 0.94), r, 0.018, m)
    lathe([(0.752, -0.72), (0.752, 0.72)], paint_mat(GREEN, rough=0.45), r=0)
    for z in (-0.70, 0.70):
        ring((0, 0, z), 0.752, 0.022, paint_mat(YELLOW))
    with placed((0, -0.70, 0.02)):
        clay(lambda p: ellipsoid(p, (0, 0, 0), (0.44, 0.22, 0.40)) + 0.02 * np.cos(np.arctan2(p[..., 0], p[..., 1]) * 6), (-0.6, -0.4, -0.55), (0.6, 0.4, 0.55), paint_mat(RED, rough=0.12, coat=1.0), step=0.02)
        for i in range(6):
            with placed((0, -0.10, 0.36), rot=(0, 60 * i + 8, 0)):
                orb((0, 0, 0.13), (0.055, 0.04, 0.16), paint_mat('1F7F41'), n=16)
        cyl((0, -0.10, 0.36), (0.03, -0.12, 0.52), 0.04, paint_mat('1F7F41'))


@drawing(tilt=14)
def party_hat():
    lathe([(0.82, -1.0), (0, 1.15)], paint_mat(PURPLE, rough=0.35), r=0)
    ring((0, 0, -1.0), 0.82, 0.055, paint_mat(YELLOW))
    rng = np.random.default_rng(5)
    for i, (t, z) in enumerate(((-90, -0.55), (-130, -0.72), (-50, -0.70), (-112, -0.15), (-66, -0.12), (-150, -0.30), (-30, -0.32), (-90, 0.28), (-140, 0.15), (-44, 0.12), (-108, 0.62), (-60, 0.55))):
        a, r = math.radians(t), 0.82 * (1.15 - z) / 2.15
        n = Vector((math.cos(a), math.sin(a), 0.38)).normalized()
        add(orb((0, 0, 0), 1, None, n=20), paint_mat([YELLOW, PINK, SKY, WHITE][i % 4], rough=0.3), Matrix.Translation((r * math.cos(a), r * math.sin(a), z)) @ n.to_track_quat('Z', 'Y').to_matrix().to_4x4() @ Matrix.Diagonal((0.105, 0.105, 0.02, 1)), angle=180)
    rng = np.random.default_rng(3)
    for i in range(90):
        d = rng.normal(0, 1, 3)
        d /= np.linalg.norm(d)
        pipe([(0, 0, 1.18), tuple(np.array([0, 0, 1.18]) + d * 0.27)], [0.03, 0.022], matte(YELLOW if i % 2 else 'FFDB73'), n=10)


@drawing(tilt=24)
def brick():
    """Une brique de mur, avec ses trous."""
    m = matte('C8623F')
    with placed(rot=(0, 0, -26)):
        ob = box((0, 0, 0), (2.3, 1.1, 0.75), m, 0.035)
        for x in (-0.68, 0, 0.68):
            cut(ob, cyl((x, 0, -0.1), (x, 0, 0.6), 0.22, matte('9A4528'), bevel=0))
            cyl((x, 0, 0.05), (x, 0, 0.27), 0.215, matte('6E2F1B'), bevel=0)
        rng = np.random.default_rng(6)
        for i in range(60):
            f = i % 3
            c = (rng.uniform(-1.1, 1.1), -0.551, rng.uniform(-0.32, 0.32)) if f else (1.151, rng.uniform(-0.5, 0.5), rng.uniform(-0.32, 0.32))
            orb(c, (0.03, 0.006, 0.02) if f else (0.006, 0.03, 0.02), matte('A94E30' if i % 2 else 'DB8462'), n=10)


@drawing(tilt=18)
def pyramid():
    """Une pyramide d'Égypte, dans le sable, avec un palmier."""
    lathe([(0, 0), (1.95, 0), (1.85, 0.07), (0, 0.10)], matte('F3D28C'), (0, 0, -1.0), r=0.03)
    n = 9
    with placed((0, 0.1, 0), rot=(0, 0, 28)):
        for i in range(n):
            w = 2.15 * (1 - i / n)
            v = 2.15 * (1 - (i + 1) / n)
            z = -0.93 + 1.75 * i / n
            k = (v + 0.02) / w if i < n - 1 else 0.02
            box((0, 0, z + 0.875 / n), (w, w, 1.75 / n - 0.012), matte('EBBE62' if i % 2 else 'E2B04F'), 0.004, taper=(k, k))
    with placed((1.38, -0.55, -0.95)):
        pipe([(0, 0, 0), (0.05, 0, 0.35), (0.0, 0, 0.72)], [0.07, 0.055, 0.05], matte('A9744A'))
        from objets_nature import ribbon
        for i in range(7):
            t = 2 * math.pi * i / 7
            c, s = math.cos(t), math.sin(t)
            ribbon([(0, 0, 0.72), (0.22 * c, 0.22 * s, 0.86), (0.44 * c, 0.44 * s, 0.66)], [0.02, 0.09, 0.015], paint_mat('2F9A52'), t=0.02, across=(-s, c, 0), cup=-0.3)


SOLID = dict(rough=0.35, coat=0.4)


@drawing(tilt=24)
def solid_cube():
    with placed(rot=(0, 0, -30)):
        box((0, 0, 0), (1.7, 1.7, 1.7), paint_mat(RED, **SOLID), 0.03)


@drawing(tilt=20)
def solid_sphere():
    orb((0, 0, 0), 1.0, paint_mat(BLUE, rough=0.2, coat=0.7), n=96)


@drawing(tilt=22)
def solid_cylinder():
    cyl((0, 0, -0.95), (0, 0, 0.95), 0.72, paint_mat(GREEN, **SOLID), bevel=0.03, n=96)


@drawing(tilt=16)
def solid_cone():
    lathe([(0, -1.0), (0.88, -1.0), (0, 1.05)], paint_mat(ORANGE, **SOLID), r=0.03, n=96)


@drawing(tilt=24)
def solid_box():
    with placed(rot=(0, 0, -26)):
        box((0, 0, 0), (2.4, 1.15, 1.0), paint_mat(PURPLE, **SOLID), 0.03)


@drawing(tilt=24, fine=True)
def toilet():
    """Les toilettes, vues de côté : le réservoir et son bouton, l'abattant levé bien devant lui, le siège, l'eau au fond, et le papier."""
    white = paint_mat('F4F8FF', rough=0.12, coat=1.0)
    blue = paint_mat('3E8BEF', rough=0.25, coat=0.8)
    t = np.linspace(0, 2 * math.pi, 60, endpoint=False)
    egg = lambda a, b: [(a * math.cos(k), b * math.sin(k) * (1.0 if math.sin(k) < 0 else 0.86)) for k in t]
    with placed(rot=(0, 0, 34)):
        # Le réservoir, son couvercle et le bouton de la chasse d'eau.
        box((0, 1.26, 0.62), (1.22, 0.42, 1.24), white, 0.11, taper=(1.06, 1.06))
        box((0, 1.26, 1.29), (1.40, 0.56, 0.13), white, 0.055)
        cyl((0, 1.24, 1.34), (0, 1.24, 1.42), 0.17, metal('AEBBD0', 0.18))
        cyl((0, 1.24, 1.40), (0, 1.24, 1.445), 0.10, metal('D5DDEA', 0.18))

        def bowl(p):
            z = np.clip((p[..., 2] + 1.05) / 1.05, 0, 1)
            wide = 0.36 - 0.10 * np.sin(math.pi * np.clip(z / 0.75, 0, 1)) + 0.21 * z ** 3
            y = p[..., 1] + 0.14 + 0.14 * z
            deep = wide * (1.36 + 0.06 * z)
            d = (np.hypot(p[..., 0] / wide, y / deep) - 1) * wide * 0.8
            d = np.maximum(d, np.maximum(p[..., 2] - 0.0, -1.05 - p[..., 2]))
            d = union(d, np.max(np.stack([np.abs(p[..., 0]) - 0.24, np.abs(p[..., 1] - 0.74) - 0.70, np.abs(p[..., 2] + 0.55) - 0.48]), 0), 0.10)
            return carve(d, ellipsoid(p, (0, -0.30, 0.02), (0.41, 0.60, 0.44)), 0.05)
        clay(bowl, (-0.8, -1.3, -1.2), (0.8, 1.6, 0.15), white, step=0.022)
        with placed((0, -0.30, -0.20)):
            lathe([(0, 0), (0.345, 0), (0.345, -0.02), (0, -0.02)], paint_mat('5DB4F5', rough=0.05, coat=1.0), local=Matrix.Diagonal((1, 1.45, 1, 1)), r=0)
        # Le siège, posé sur la cuvette.
        flat(egg(0.60, 0.86), 0.10, blue, (0, -0.26, 0.055), rot=(-90, 0, 0), r=0.045, holes=[egg(0.37, 0.60)])
        # L'abattant, relevé contre le réservoir.
        flat([(x, z + 0.60) for x, z in egg(0.55, 0.62)], 0.12, paint_mat('5B9FF5', rough=0.25, coat=0.8), (0, 0.45, 0.08), rot=(3, 0, 0), r=0.045)
        for s in (-1, 1):
            cyl((0.22 * s - 0.07, 0.44, 0.10), (0.22 * s + 0.07, 0.44, 0.10), 0.055, metal('C5CFDF', 0.25))
    # Le papier, sur son pied.
    steel, roll = metal('B4BFD3', 0.25), matte('FFFFFF')
    with placed((1.42, 0.10, 0)):
        lathe([(0, -1.05), (0.30, -1.05), (0.30, -0.99), (0, -0.96)], steel, r=0.02)
        pipe([(0, 0, -1.0), (0, 0, 0.42), (0, -0.10, 0.52), (0, -0.20, 0.52)], 0.032, steel)
        with placed((0, -0.12, 0.16), rot=(0, 0, 12)):
            lathe([(0.10, -0.25), (0.31, -0.25), (0.31, 0.25), (0.10, 0.25)], roll, a=(0, 0, 0), b=(1, 0, 0), r=0.02)
            lathe([(0.075, -0.255), (0.10, -0.255), (0.10, 0.255), (0.075, 0.255), (0.075, -0.255)], matte('C79B6A'), a=(0, 0, 0), b=(1, 0, 0), r=0)
            ribbon([(0, -0.30, 0.05), (0, -0.325, -0.15), (0, -0.33, -0.40), (0, -0.36, -0.62)], lambda u: 0.245, roll, t=0.012)


@drawing(tilt=22)
def canteen():
    """La cantine : une longue table, une assiette pour chacun, et les petits bancs."""
    top = wood('F3CF97', 'DDA665', along='X')
    box((0, 0, 0), (2.9, 1.15, 0.10), top, 0.04)
    for x in (-1.25, 1.25):
        for y in (-0.42, 0.42):
            box((x, y, -0.46), (0.11, 0.11, 0.86), paint_mat(GREEN), 0.03)
    for x in (-0.95, 0.0, 0.95):
        with placed((x, -0.18, 0.06)):
            lathe([(0, 0.0), (0.26, 0.0), (0.40, 0.05), (0.40, 0.07), (0.26, 0.025), (0, 0.025)], paint_mat(WHITE, rough=0.2, coat=0.8), r=0.01)
            orb((-0.10, 0.04, 0.07), (0.15, 0.12, 0.08), paint_mat('8A4A26'))
            for i in range(9):
                a = i * 2.4
                r = 0.032 * math.sqrt(i)
                orb((0.12 + r * math.cos(a), -0.08 + r * math.sin(a), 0.07), 0.034, paint_mat('4DB04A'))
            for i in range(5):
                orb((0.14 + 0.05 * math.cos(i * 1.3), 0.13 + 0.05 * math.sin(i * 1.3), 0.075), 0.045, paint_mat('F98A24'))
        lathe([(0, 0.06), (0.085, 0.06), (0.105, 0.32), (0.09, 0.32), (0.075, 0.09), (0, 0.09)], paint_mat(YELLOW if x else RED), a=(x + 0.40, 0.33, 0), b=(x + 0.40, 0.33, 1), r=0.01)
    # Le pichet d'eau.
    lathe([(0, 0.06), (0.17, 0.06), (0.19, 0.35), (0.13, 0.62), (0.15, 0.68), (0, 0.68)], paint_mat('7FC4F8', rough=0.08, coat=1.0), a=(-0.42, 0.34, 0), b=(-0.42, 0.34, 1), r=0.02)
    pipe([(-0.58, 0.34, 0.55), (-0.74, 0.34, 0.50), (-0.74, 0.34, 0.26), (-0.60, 0.34, 0.20)], 0.028, paint_mat('7FC4F8', rough=0.08, coat=1.0))
    box((0, -1.0, -0.42), (2.5, 0.34, 0.09), paint_mat('F6B23A', rough=0.4), 0.03)
    for x in (-1.0, 1.0):
        box((x, -1.0, -0.68), (0.11, 0.26, 0.44), paint_mat(GREEN), 0.03)

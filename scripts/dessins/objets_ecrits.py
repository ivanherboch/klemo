"""Les écrits : de vraies pages, avec leurs images, leurs titres et leurs lignes."""
from objets import *
from PIL import ImageFont

RENDERED = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else '.'
INK = '#2B345E'
SOFT_INK = '#9AA5C4'


class Page:
    """Une page dessinée à plat, avant d'être posée sur du papier."""

    def __init__(self, w, h, color='#FFFFFF'):
        self.im = Image.new('RGB', (w, h), color)
        self.d = ImageDraw.Draw(self.im)
        self.w, self.h = w, h

    def font(self, size, weight=700, hand=False, serif=False):
        if serif:
            return ImageFont.truetype('/usr/share/fonts/truetype/freefont/FreeSerifBold.ttf', size)
        f = ImageFont.truetype(f'{RES}/font/{"playwrite_fr_trad" if hand else "outfit"}.ttf', size)
        try:
            f.set_variation_by_axes([400 if hand else weight])
        except OSError:
            pass
        return f

    def text(self, x, y, s, size, color=INK, anchor='mm', **kind):
        self.d.text((x, y), s, font=self.font(size, **kind), fill=color, anchor=anchor)

    def lines(self, x, y, w, n, gap, thick=9, color=SOFT_INK, last=0.6):
        for i in range(n):
            self.d.rounded_rectangle((x, y + i * gap, x + w * (last if i == n - 1 else 1), y + i * gap + thick), thick / 2, fill=color)

    def image(self, name, x, y, w, h=None, round_=0, gray=False):
        """Une image de l'application, photo ou objet modelé, dans son cadre."""
        h = h or w
        for path in (f'{RES}/drawable-nodpi/pic_{name}.webp', f'{RENDERED}/{name}.png', f'{RES}/drawable-nodpi/dessin_{name}.webp'):
            if os.path.exists(path):
                break
        im = Image.open(path).convert('RGBA')
        k = max(w / im.width, h / im.height) if round_ else min(w / im.width, h / im.height)
        im = im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS)
        if round_:
            a, b = (im.width - w) // 2, (im.height - h) // 2
            im = im.crop((a, b, a + w, b + h))
            mask = Image.new('L', im.size, 0)
            ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), round_, fill=255)
            back = Image.new('RGBA', im.size, '#FFFFFF')
            im = Image.alpha_composite(back, im)
            im.putalpha(mask)
        if gray:
            a = im.getchannel('A')
            im = im.convert('L').convert('RGBA')
            im.putalpha(a)
        self.im.paste(im, (round(x + (w - im.width) / 2), round(y + (h - im.height) / 2)), im)

    def paper(self, name, rough=0.75, coat=0.0):
        path = scrap(name)
        self.im.save(path)
        return picture(path, rough=rough, coat=coat)


def leaf(w, h, m, at=(0, 0, 0), rot=(0, 0, 0), curl=0.0, corner=(1, -1), R=0.13, bend=0.0, back='F2F4FA', n=40):
    """Une feuille debout ; un coin se retrousse vers nous sur la longueur `curl`."""
    dx, dz = np.array(corner, float) / math.sqrt(2)
    far = (w / 2) * abs(dx) + (h / 2) * abs(dz) - curl
    v, f, uv = [], [], []
    for j in range(n + 1):
        for i in range(n + 1):
            x, z = (i / n - 0.5) * w, (j / n - 0.5) * h
            y = bend * (4 * (i / n - 0.5) ** 2 - 1)
            s = x * dx + z * dz - far
            if curl and s > 0:
                a = s / R
                k = far + R * math.sin(a) - (s + far)
                x, z, y = x + k * dx, z + k * dz, y - R * (1 - math.cos(a))
            v.append((x, y, z))
    q = lambda i, j: (i / n, j / n)
    for j in range(n):
        for i in range(n):
            f.append((j * (n + 1) + i, j * (n + 1) + i + 1, (j + 1) * (n + 1) + i + 1, (j + 1) * (n + 1) + i))
            uv += [q(i, j), q(i + 1, j), q(i + 1, j + 1), q(i, j + 1)]
    ob = mesh(v, f, m, Matrix.Translation(at) @ euler(rot), angle=180)
    ob.data.uv_layers.new(name='uv').data.foreach_set('uv', np.array(uv, np.float32).reshape(-1))
    s = ob.modifiers.new('epaisseur', 'SOLIDIFY')
    s.thickness, s.offset = 0.012, 1
    ob.data.materials.append(matte(back))
    s.material_offset, s.material_offset_rim = 1, 1
    return ob


def pencil(a, b, r=0.055, color='FFC933'):
    """Un crayon, de la gomme `a` à la pointe `b`."""
    a, b = np.array(a, float), np.array(b, float)
    d = (b - a) / np.linalg.norm(b - a)
    at = lambda k: tuple(b - d * k)
    cyl(at(0.24), tuple(a + d * 0.12), r, paint_mat(color), n=6, bevel=0)
    lathe([(r, 0), (r * 0.3, 0.17), (0, 0.17)], matte('F7DCAE'), at(0.24), at(0), r=0, n=6)
    lathe([(r * 0.36, 0), (0, 0.09)], matte('2B345E'), at(0.09), at(0), r=0, n=12)
    cyl(tuple(a + d * 0.05), tuple(a + d * 0.13), r * 1.05, metal(), n=24, bevel=0)
    cyl(tuple(a), tuple(a + d * 0.06), r, paint_mat('FF8FB1'), n=24)


def ruled(w=800, h=1080):
    p = Page(w, h, '#FFFFFF')
    for i in range(24):
        y = 90 + i * 42
        p.d.line((0, y, w, y), fill='#A9C3EE' if i % 1 == 0 else '#D8E3F7', width=4)
    p.d.line((130, 0, 130, h), fill='#F08A8A', width=5)
    return p


@drawing(tilt=12)
def paper_sheet():
    """Une feuille de papier : ses lignes, sa marge rouge, son coin qui rebique."""
    m = ruled().paper('feuille')
    leaf(1.55, 2.05, m, (0.10, 0.10, 0.03), (-6, 0, -20))
    leaf(1.55, 2.05, m, (-0.06, -0.04, 0), (-6, 0, -12), curl=0.62, R=0.16)


@drawing(tilt=12)
def recipe():
    """Une recette : le gâteau en photo, les ingrédients, les étapes 1, 2, 3."""
    p = Page(800, 1080, '#FFFDF7')
    p.d.rectangle((0, 0, 800, 128), fill='#F2603F')
    p.text(400, 66, 'Gâteau', 92, '#FFFFFF')
    p.image('gateau', 60, 160, 680, 400, round_=36)
    for i, n in enumerate(('egg', 'milk', 'farine', 'sugar')):
        p.d.rounded_rectangle((60 + 175 * i, 590, 215 + 175 * i, 745), 30, fill='#EEF3FC')
        p.image(n, 72 + 175 * i, 602, 131, 131)
    for i, c in enumerate(('#F2603F', '#2F74E6', '#2FA866')):
        y = 800 + 88 * i
        p.d.ellipse((60, y, 124, y + 64), fill=c)
        p.text(92, y + 32, str(i + 1), 46, '#FFFFFF')
        p.lines(150, y + 12, 590 if i % 2 == 0 else 510, 2, 26, thick=12, last=0.72)
    leaf(1.60, 2.15, p.paper('recette'), (-0.10, 0, 0), (-6, 0, -12), curl=0.26, R=0.12)
    # Le fouet du pâtissier.
    m = metal('97A4BC', 0.2)
    with placed((0.92, -0.32, -0.30), rot=(0, 12, 0), scale=0.92):
        cyl((0, 0, -0.80), (0, 0, -0.12), 0.075, paint_mat(RED))
        for k in range(5):
            t = math.pi * k / 5
            c, s = math.cos(t), math.sin(t)
            pipe([(0.04 * c, 0.04 * s, -0.12), (0.17 * c, 0.17 * s, 0.35), (0.20 * c, 0.20 * s, 0.62), (0, 0, 0.86), (-0.20 * c, -0.20 * s, 0.62), (-0.17 * c, -0.17 * s, 0.35), (-0.04 * c, -0.04 * s, -0.12)], 0.016, m, n=40)


@drawing(tilt=12)
def letter():
    """Une lettre : la feuille écrite à la main sort de son enveloppe."""
    p = Page(900, 900, '#FFFEFA')
    for i, s in enumerate(('Chère mamie,', 'je pense à toi.', 'Gros bisous')):
        p.text(90, 140 + 150 * i, s, 74, '#2F5DB8', anchor='lm', hand=True)
    with placed(rot=(0, 0, -12)):
        leaf(1.70, 1.62, p.paper('lettre'), (0, 0.02, 0.50), (-2, 0, 0))
        back = matte('BFD6F5')
        box((0, 0.10, -0.42), (2.2, 0.04, 1.42), back, 0.02)
        flat([(-1.09, 0), (1.09, 0), (0, 0.98)], 0.03, matte('D3E3F9'), (0, 0.12, 0.27), r=0.008, corner=0.06)
        flat([(-1.10, 0.29), (0, -0.52), (1.10, 0.29), (1.10, -1.13), (-1.10, -1.13)], 0.05, matte('F3F8FF'), (0, -0.06, 0), r=0.012, corner=0.03)
        for s in (-1, 1):
            pipe([(1.08 * s, -0.10, -1.10), (0.16 * s, -0.10, -0.50)], 0.012, matte('B9CDEB'), n=10)
        flat([(-1.10, 0.0), (0, 0.72), (1.10, 0.0)], 0.03, matte('FFFFFF'), (0, -0.11, -1.13), r=0.01, corner=0.05)
        flat(heart_outline((0, 0), 0.20), 0.09, paint_mat(RED), (0, -0.15, -0.46), r=0.012)


@drawing(tilt=12)
def menu():
    """Le menu du restaurant, ouvert : les plats en photo et leur prix."""
    def side(title, dishes, name):
        p = Page(700, 1080, '#FFFDF7')
        p.text(350, 90, title, 96, '#B3261E')
        p.d.line((190, 160, 510, 160), fill='#E9B34A', width=8)
        for i, (n, price) in enumerate(dishes):
            y = 200 + 290 * i
            p.image(n, 40, y, 400, 250, round_=34)
            p.text(565, y + 125, price, 86, INK)
        return p.paper(name)
    for s, m in ((-1, side('MENU', (('meal', '9 €'), ('meat', '8 €'), ('fromage', '4 €')), 'menu1')), (1, side('Desserts', (('gateau', '5 €'), ('fraise', '3 €'), ('compote', '2 €')), 'menu2'))):
        with placed(rot=(0, 0, 24 * s)):
            box((0.66 * s, 0.03, 0), (1.32, 0.06, 2.05), paint_mat('B3261E', rough=0.5), 0.02)
            sheet(1.20, 1.88, m, (0.67 * s, -0.012, 0), t=0.015)


@drawing(tilt=8)
def poster():
    """Une affiche de fête, punaisée sur un panneau."""
    p = Page(800, 1080, '#FFD23E')
    for i in range(16):
        t0, t1 = math.radians(22.5 * i), math.radians(22.5 * i + 11.25)
        p.d.polygon([(400, 640)] + [(400 + 1200 * math.cos(t), 640 + 1200 * math.sin(t)) for t in (t0, t1)], fill='#FFDE6B')
    p.text(400, 130, 'FÊTE', 230, '#D8322A', weight=800)
    p.text(400, 275, "DE L'ÉCOLE", 100, '#2B49A8', weight=800)
    p.image('balloon', 30, 340, 330, 430)
    p.image('party_hat', 430, 330, 330, 430)
    p.image('gift', 215, 520, 380, 380)
    p.d.rounded_rectangle((70, 912, 730, 1040), 40, fill='#D8322A')
    p.text(400, 976, 'Samedi 20 juin', 78, '#FFFFFF')
    with placed(rot=(0, 0, -10)):
        box((0, 0.08, 0), (1.98, 0.12, 2.52), wood('D9A46C', 'B0723F'), 0.04)
        box((0, 0.03, 0), (1.80, 0.08, 2.34), matte('C99A66'), 0.01)
        sheet(1.60, 2.16, p.paper('affiche'), (0, -0.03, 0), t=0.012)
        for x in (-0.72, 0.72):
            orb((x, -0.09, 0.99), 0.065, paint_mat(BLUE, rough=0.2, coat=1.0))
        for x in (-0.72, 0.72):
            orb((x, -0.09, -1.0), 0.065, paint_mat(BLUE, rough=0.2, coat=1.0))


@drawing(tilt=12)
def shopping_list():
    """La liste de courses : une case à cocher devant chaque chose à acheter."""
    p = Page(720, 1080, '#FFFFFF')
    items = (('pomme', 'pommes'), ('pain', 'pain'), ('milk', 'lait'), ('egg', 'œufs'), ('carrot', 'carottes'))
    for i, (n, s) in enumerate(items):
        y = 130 + 188 * i
        p.d.rounded_rectangle((44, y + 36, 128, y + 120), 18, outline='#6B7AA8', width=9)
        if i < 2:
            p.d.line((58, y + 78, 84, y + 104, 138, y + 24), fill='#1E9E55', width=18, joint='curve')
        p.image(n, 165, y + 4, 150)
        p.text(345, y + 78, s, 66, '#2F5DB8', anchor='lm', hand=True)
        p.d.line((30, y + 172, 690, y + 172), fill='#D9E2F4', width=5)
    with placed(rot=(-6, 0, -12)):
        box((0, 0.07, 0), (1.50, 0.10, 2.20), matte('FFC933'), 0.03)
        leaf(1.44, 2.16, p.paper('courses'), (0, 0, 0), curl=0.22, R=0.10)
        for i in range(9):
            x = -0.60 + 0.15 * i
            ring((x, 0.03, 1.09), 0.085, 0.017, metal('8C99B3'), axis=(1, 0, 0))
    pencil((1.02, -0.30, -0.98), (0.80, -0.34, 0.25), 0.06, RED)


@drawing(tilt=10)
def song_sheet():
    """Une chanson : les notes sur leurs portées, les paroles dessous."""
    score('Frère Jacques', (('Frè', 're', 'Jac', 'ques'), ('dor', 'mez', 'vous')), ((0, 1, 2, 0), (2, 3, 4)))


@drawing(tilt=10)
def anthem():
    """L'hymne national : les deux premières mesures de La Marseillaise, en sol."""
    score('La Marseillaise', (('Al', 'lons', 'en', 'fants'), ('de', 'la', 'Pa', 'tri', 'e')), ((1, 1, 1, 4), (4, 5, 5, 8, 6)))


def score(title, words, pitch):
    """Une feuille de musique. [pitch] : la hauteur de chaque note, en degrés au-dessus du do."""
    p = Page(1000, 1080, '#FFFEFA')
    p.text(500, 95, title, 96, '#6A3FB5')
    for k in range(2):
        top = 230 + 410 * k
        for i in range(5):
            p.d.line((50, top + 36 * i, 950, top + 36 * i), fill='#6B7AA8', width=5)
        for i, (w, n) in enumerate(zip(words[k], pitch[k])):
            x, y = (235 if len(words[k]) < 5 else 150) + {3: 260, 4: 205, 5: 178}[len(words[k])] * i, top + 180 - 18 * n
            note = Image.new('RGBA', (90, 70), (0, 0, 0, 0))
            ImageDraw.Draw(note).ellipse((6, 8, 84, 62), fill=INK)
            note = note.rotate(18, resample=Image.BICUBIC)
            p.im.paste(note, (x - 45, y - 35), note)
            if n < 6:
                p.d.line((x + 34, y - 6, x + 34, y - 132), fill=INK, width=10)
            else:  # à partir du si, la hampe descend
                p.d.line((x - 34, y + 6, x - 34, y + 132), fill=INK, width=10)
            if n == 0:
                p.d.line((x - 62, y, x + 62, y), fill='#6B7AA8', width=5)
            p.text(x, top + 262, w, 62, '#D8322A')
    leaf(1.90, 2.05, p.paper(title), (0, 0, 0), (-5, 0, -10), curl=0.24, R=0.12)
    for x, z, c, k in ((-1.12, 0.52, RED, 1.0), (1.10, 0.30, BLUE, 1.15), (1.16, -0.62, GREEN, 0.9)):
        tune((x, -0.35, z), c, k)


def tune(at, color, scale=1.0, double=False):
    """Une note de musique en relief."""
    with placed(at, scale=scale):
        m = paint_mat(color, rough=0.2, coat=0.9)
        heads = (-0.17, 0.17) if double else (0,)
        for x in heads:
            orb((x, 0, -0.22), (0.135, 0.09, 0.10), m, rot=(0, -20, 0))
            pipe([(x + 0.115, 0, -0.20), (x + 0.115, 0, 0.26)], 0.028, m, n=10)
        if double:
            pipe([(-0.055, 0, 0.26), (0.285, 0, 0.26)], 0.05, m, n=10)
        else:
            pipe([(0.115, 0, 0.26), (0.19, 0, 0.14), (0.27, 0, 0.06), (0.25, 0, -0.06)], [0.03, 0.045, 0.035, 0.012], m, n=20)


@drawing(tilt=14)
def calendar():
    """Le calendrier : le mois, les jours en colonnes, un jour entouré."""
    p = Page(900, 1000, '#FFFFFF')
    p.d.rectangle((0, 0, 900, 215), fill='#E53935')
    p.text(450, 122, 'JUIN', 150, '#FFFFFF')
    for i, s in enumerate('LMMJVSD'):
        p.text(102 + 116 * i, 278, s, 62, '#E53935' if i > 4 else '#6B7AA8')
    for d in range(30):
        x, y = 102 + 116 * (d % 7), 382 + 128 * (d // 7)
        if d % 7 > 4:
            p.d.rounded_rectangle((x - 50, y - 54, x + 50, y + 54), 20, fill='#FFECEA')
        p.text(x, y, str(d + 1), 62, INK)
        if d == 19:
            p.d.ellipse((x - 62, y - 62, x + 62, y + 62), outline='#2F74E6', width=13)
    with placed(rot=(0, 0, -18)):
        w = paint_mat('FFFFFF', rough=0.5)
        with placed((0, 0, 0), rot=(-15, 0, 0)):
            box((0, 0.04, -0.02), (2.0, 0.07, 2.24), matte('D5DEEE'), 0.02)
            sheet(1.94, 2.16, p.paper('calendrier'), (0, -0.012, 0), t=0.02)
            for i in range(12):
                x = -0.83 + 0.151 * i
                ring((x, 0.03, 1.09), 0.095, 0.02, metal('6F7D99'), axis=(1, 0, 0))
        with placed((0, 0.60, 0.0), rot=(15, 0, 0)):
            box((0, 0.0, -0.02), (2.0, 0.07, 2.24), matte('C3CDE2'), 0.02)


@drawing(tilt=12)
def newspaper():
    """Le journal : son gros titre, sa photo en gris, ses colonnes."""
    def sheet_of(front):
        p = Page(860, 1080, '#F1EFE8')
        if front:
            p.text(430, 92, 'LE JOURNAL', 128, '#22283F', serif=True)
            p.d.rectangle((40, 170, 820, 180), fill='#22283F')
            p.d.rectangle((40, 188, 820, 192), fill='#22283F')
            p.text(430, 262, 'Il a neigé !', 100, '#22283F', serif=True)
            p.image('montagne', 40, 330, 500, 360, round_=4, gray=True)
            p.lines(570, 336, 250, 11, 33, thick=13, color='#8A8E9C')
        for i in range(3):
            p.lines(40 + 270 * i, 730 if front else 60, 240, 10 if front else 30, 33, thick=13, color='#8A8E9C')
        return p.paper('journal%d' % front)
    inner, front = sheet_of(0), sheet_of(1)
    for i, (x, turn) in enumerate(((0.12, -20), (0.05, -16))):
        leaf(1.72, 2.16, inner, (x, 0.12 - 0.05 * i, 0.03 - 0.015 * i), (-6, 0, turn), back='E6E3DA')
    leaf(1.72, 2.16, front, (-0.04, 0, 0), (-6, 0, -12), curl=0.62, R=0.20, back='E6E3DA')


def volume(cover, color, spine, title=None, w=1.62, h=2.12, d=0.36):
    """Un gros livre debout : la couverture, le dos arrondi, la tranche des pages."""
    with placed(rot=(0, 0, 24)):
        c = paint_mat(color, rough=0.45)
        box((0.03, 0, 0), (w - 0.10, d - 0.07, h - 0.10), matte('FFF9EA'), 0.01)
        for i in range(5):
            y = -d / 2 + 0.07 + i * (d - 0.14) / 4
            box((w / 2 - 0.018, y, 0), (0.012, 0.012, h - 0.12), matte('E3D8BF'), 0.002)
        for y in (-d / 2, d / 2):
            box((0, y, 0), (w, 0.05, h), c, 0.02)
        with placed((-w / 2 + 0.01, 0, 0)):
            lathe([(0, -h / 2), (d / 2 + 0.024, -h / 2), (d / 2 + 0.024, h / 2), (0, h / 2)], paint_mat(spine, rough=0.45), local=Matrix.Diagonal((0.55, 1, 1, 1)), r=0.02)
        for z in (-0.72, 0.72):
            with placed((-w / 2 + 0.01, 0, z)):
                lathe([(0, -0.03), (d / 2 + 0.034, -0.03), (d / 2 + 0.034, 0.03), (0, 0.03)], gold(), local=Matrix.Diagonal((0.56, 1, 1, 1)), r=0.006)
        sheet(w - 0.14, h - 0.12, cover, (0.035, -d / 2 - 0.030, 0), t=0.006)
        # Un signet.
        flat([(0, 0), (0.12, 0), (0.12, -0.34), (0.06, -0.27), (0, -0.34)], 0.015, matte('E53935' if color != RED else 'FFC933'), (0.32, 0.02, -h / 2 + 0.06), r=0.003)


@drawing(tilt=14)
def encyclopedia():
    """Un livre sur les animaux : de vraies photos sur la couverture."""
    p = Page(800, 1080, '#1F9A57')
    p.d.rounded_rectangle((50, 50, 750, 250), 36, fill='#FFFFFF')
    p.text(400, 112, 'LES', 66, '#1F7F45')
    p.text(400, 190, 'ANIMAUX', 122, '#1F7F45', weight=800)
    for i, n in enumerate(('girafe', 'zebre', 'koala', 'papillon')):
        x, y = 50 + 360 * (i % 2), 290 + 380 * (i // 2)
        p.d.rounded_rectangle((x - 8, y - 8, x + 348, y + 368), 40, fill='#FFFFFF')
        p.image(n, x, y, 340, 360, round_=34)
    volume(p.paper('animaux', rough=0.35, coat=0.4), '1F9A57', '17743F')


@drawing(tilt=14)
def story_book():
    """Un livre d'histoires : le château, la princesse et le dragon sous la lune."""
    p = Page(800, 1080, '#5B3AA8')
    for i in range(1080):
        k = i / 1080
        p.d.line((0, i, 800, i), fill=tuple(round(a + (b - a) * k) for a, b in zip((62, 40, 130), (142, 92, 214))))
    p.d.rounded_rectangle((28, 28, 772, 1052), 40, outline='#FFD76A', width=10)
    rng = np.random.default_rng(8)
    for i in range(34):
        x, y, r = rng.uniform(60, 740), rng.uniform(210, 620), rng.uniform(3, 8)
        p.d.ellipse((x - r, y - r, x + r, y + r), fill='#FFE9A8')
    p.d.ellipse((560, 230, 720, 390), fill='#FFE08A')
    p.d.ellipse((610, 210, 750, 350), fill='#5A389E')
    p.text(400, 122, 'Il était', 92, '#FFE08A', hand=True)
    p.text(400, 252, 'une fois', 92, '#FFE08A', hand=True)
    p.image('castle', 130, 330, 540, 500)
    p.d.polygon([(38, 800), (300, 750), (762, 800), (762, 1010), (730, 1042), (70, 1042), (38, 1010)], fill='#3FA45A')
    p.image('princess', 60, 640, 310, 390)
    p.image('dragon', 380, 660, 370, 370)
    volume(p.paper('contes', rough=0.35, coat=0.4), '5B3AA8', '472C88')

"""L'icône de l'application, éveillée et endormie, avec la tête en peluche de Léo. Usage : icone.py calques_de_leo literie dossier_des_images

`literie` : le dossier où `objets.py` a rendu `icon_pillow`, `icon_quilt` et `icon_z`.
"""
import sys
from PIL import Image, ImageChops, ImageDraw, ImageFilter

leo, bedding, res = sys.argv[1:4]
SIDE, OVER = 648, 3          # 108 dp en 6 pixels par dp ; dessiné trois fois plus grand, puis réduit
K = SIDE * OVER / 108

def head(names, scale, dx, dy):
    """La tête, dans le repère de 108 de l'icône : même échelle et même place que l'ancien dessin vectoriel."""
    sheet = None
    for n in names:
        im = Image.open(f'{leo}/{n}.png').convert('RGBA')
        sheet = im if sheet is None else Image.alpha_composite(sheet, im)
    side = round(240 * scale * K)
    out = Image.new('RGBA', (SIDE * OVER,) * 2)
    out.alpha_composite(sheet.resize((side, side), Image.LANCZOS), (round(dx * K), round(dy * K)))
    return out

def put(path, width, x, y):
    """Une image en 3D, de `width` unités de large, centrée en (x, y)."""
    im = Image.open(path).convert('RGBA')
    side = round(width * K)
    out = Image.new('RGBA', (SIDE * OVER,) * 2)
    out.paste(im.resize((side, round(im.height * side / im.width)), Image.LANCZOS), (round(x * K - side / 2), round(y * K - im.height * side / im.width / 2)))
    return out

def halo(color, radius, x, y, strength, blur):
    """Une lueur ronde."""
    mask = Image.new('L', (SIDE * OVER,) * 2)
    ImageDraw.Draw(mask).ellipse([(c + s * radius) * K for s in (-1, 1) for c in (x, y)], round(255 * strength))
    out = Image.new('RGBA', mask.size, color); out.putalpha(mask.filter(ImageFilter.GaussianBlur(blur * K)))
    return out

def within(im, *shapes):
    """Ce que `im` a de commun avec ces formes : une ombre ne tombe que sur quelque chose."""
    on = shapes[0].getchannel('A')
    for s in shapes[1:]: on = ImageChops.lighter(on, s.getchannel('A'))
    out = im.copy(); out.putalpha(ImageChops.multiply(im.getchannel('A'), on))
    return out

def shadow(im, blur, down, strength):
    alpha = ImageChops.offset(im.getchannel('A'), 0, round(down * K)).filter(ImageFilter.GaussianBlur(blur * K)).point(lambda a: round(a * strength))
    dark = Image.new('RGBA', im.size, '#20264A'); dark.putalpha(alpha)
    return dark

def save(im, name): im.resize((SIDE, SIDE), Image.LANCZOS).save(f'{res}/{name}.webp', quality=92, alpha_quality=95, method=6)

awake = head(['queue', 'corps', 'tete', 'yeux', 'sourire'], 0.325, 15.0, 22.6)     # en buste : le bas du corps passe sous le bord de l'icône
save(Image.alpha_composite(shadow(awake, 1.4, 1.2, 0.28), awake), 'ic_launcher_foreground')

# Endormi, dans le lit de sa chambre : la lune, l'oreiller, la tête penchée, la couette et deux « z ». Le ciel est dans `ic_launcher_asleep_background.xml`.
# Un masque rond ne garde que 33 unités autour de (54, 54) : la lune et les « z » se serrent au-dessus de la tête, dans l'ordre où l'œil les lit.
moon = put(f'{res}/ciel_lune.webp', 14.5, 42.5, 27.8)
pillow = put(f'{bedding}/icon_pillow.png', 79, 54, 61)
face = head(['tete_paupieres', 'yeux_dorment', 'sourire'], 0.31, 15.3, 28.6).rotate(7, Image.BICUBIC, center=(52.5 * K, 65.8 * K))
quilt = put(f'{bedding}/icon_quilt.png', 108, 54, 100.2)
im = Image.alpha_composite(halo('#FFF0BF', 9, 42.5, 27.8, 0.42, 3.2), moon)
for layer in (pillow, within(shadow(face, 2.0, 1.2, 0.40), pillow), face, within(shadow(quilt, 1.6, -1.0, 0.35), pillow, face), quilt): im = Image.alpha_composite(im, layer)
for x, y, width in ((59.8, 29.4, 8.4), (67.6, 25.6, 6.0)):
    z = put(f'{bedding}/icon_z.png', width, x, y).rotate(-8, Image.BICUBIC, center=(x * K, y * K))
    for layer in (shadow(z, 0.6, 0.6, 0.45), z): im = Image.alpha_composite(im, layer)
save(im, 'ic_launcher_asleep_foreground')

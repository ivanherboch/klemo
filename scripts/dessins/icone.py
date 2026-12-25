"""L'icône de l'application, éveillée et endormie, avec la tête en peluche de Léo. Usage : icone.py calques_de_leo dossier_des_images"""
import re, sys
from PIL import Image, ImageChops, ImageDraw, ImageFilter

leo, res = sys.argv[1], sys.argv[2]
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

def points(d):
    """Un tracé absolu ou relatif fait de droites et de courbes de Bézier, en listes de points."""
    out, x, y = [], 0, 0
    for op, args in re.findall(r'([MLCHVlhvz])([^A-Za-z]*)', d):
        n = [float(v) for v in re.findall(r'-?\d*\.?\d+', args)]
        if op == 'M': x, y = n; out.append([(x, y)])
        elif op in 'Ll':
            for i in range(0, len(n), 2):
                x, y = (n[i], n[i + 1]) if op == 'L' else (x + n[i], y + n[i + 1]); out[-1].append((x, y))
        elif op == 'h': x += n[0]; out[-1].append((x, y))
        elif op == 'v': y += n[0]; out[-1].append((x, y))
        elif op == 'C':
            for i in range(0, len(n), 6):
                a, b, c = (x, y), n[i:i + 2], n[i + 2:i + 4]; e = n[i + 4:i + 6]
                for t in (s / 40 for s in range(1, 41)):
                    u = 1 - t; out[-1].append(tuple(u**3 * a[j] + 3 * u * u * t * b[j] + 3 * u * t * t * c[j] + t**3 * e[j] for j in (0, 1)))
                x, y = e
    return [[(px * K, py * K) for px, py in line] for line in out]

def stroke(im, d, color, width):
    pen = ImageDraw.Draw(im); w = width * K
    for line in points(d):
        pen.line(line, color, round(w), joint='curve')
        for px, py in line: pen.ellipse((px - w / 2, py - w / 2, px + w / 2, py + w / 2), color)

def shape(d, top, bottom):
    """Une forme pleine, éclairée d'en haut."""
    lines = points(d); ys = [p[1] for l in lines for p in l]
    mask = Image.new('L', (SIDE * OVER,) * 2); ImageDraw.Draw(mask).polygon(lines[0], 255)
    y0, y1 = max(min(ys), 0), min(max(ys), SIDE * OVER)
    ramp = Image.linear_gradient('L').resize((SIDE * OVER, max(round(y1 - y0), 1)))
    shade = Image.new('L', mask.size, 0); shade.paste(ramp, (0, round(y0))); shade.paste(255, (0, round(y1), SIDE * OVER, SIDE * OVER))
    full = Image.composite(Image.new('RGBA', mask.size, bottom), Image.new('RGBA', mask.size, top), shade); full.putalpha(mask)
    return full

def shadow(im, blur, down, strength):
    alpha = ImageChops.offset(im.getchannel('A'), 0, round(down * K)).filter(ImageFilter.GaussianBlur(blur * K)).point(lambda a: round(a * strength))
    dark = Image.new('RGBA', im.size, '#20264A'); dark.putalpha(alpha)
    return dark

def save(im, name): im.resize((SIDE, SIDE), Image.LANCZOS).save(f'{res}/{name}.webp', quality=92, alpha_quality=95, method=6)

awake = head(['queue', 'corps', 'tete', 'yeux', 'sourire'], 0.325, 15.0, 22.6)     # en buste : le bas du corps passe sous le bord de l'icône
save(Image.alpha_composite(shadow(awake, 1.4, 1.2, 0.28), awake), 'ic_launcher_foreground')

# L'oreiller, les fleurs de la couverture et « Zz ».
pillow = 'M21,68C21,59 34,54.5 54,54.5C74,54.5 87,59 87,68C87,78 74,81 54,81C34,81 21,78 21,68Z'
flowers = ''.join(f'M{x},{y}L{x + dx:.1f},{y + dy:.1f}' for x, y in [(41.0, 84.5), (54.0, 85.8), (67.0, 84.5), (28.0, 85.8), (80.0, 85.8)] for dx, dy in [(0, -2.2), (2.1, -0.7), (1.3, 1.8), (-1.3, 1.8), (-2.1, -0.7)])
zz = 'M54.5,34.6h4.6l-4.6,5.8h4.6M62.6,23.4h7.8l-7.8,9.2h7.8'
bed = shape(pillow, '#FFFFFF', '#D5DEF6')
sleeper = head(['tete_paupieres', 'yeux_dorment', 'sourire'], 0.275, 21.0, 33.5)
cover = shape('M0,74h108v34h-108z', '#35B577', '#1F8A54')
fold = shape('M0,72.6h108v6h-108z', '#A8E3C3', '#79C59D')
im = Image.alpha_composite(bed, ImageChops.multiply(shadow(sleeper, 1.6, 1.0, 0.35), Image.merge('RGBA', [Image.new('L', bed.size, 255)] * 3 + [bed.getchannel('A')])))
for layer in (sleeper, shadow(fold, 1.2, -0.6, 0.35), cover, shadow(fold, 0.8, 0.9, 0.30), fold): im = Image.alpha_composite(im, layer)
stroke(im, flowers, '#FFFFFF', 1.6); stroke(im, zz, '#FFD75E', 2.7)
save(im, 'ic_launcher_asleep_foreground')
